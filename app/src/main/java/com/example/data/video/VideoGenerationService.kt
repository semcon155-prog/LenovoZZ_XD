package com.example.data.video

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class RunwayTextToVideoRequest(
    val model: String = "veo3.1",
    val promptText: String,
    val ratio: String,
    val duration: Int
)

@JsonClass(generateAdapter = true)
data class RunwayImageToVideoRequest(
    val model: String = "gen4_turbo",
    val promptImage: String,
    val promptText: String,
    val ratio: String,
    val duration: Int
)

@JsonClass(generateAdapter = true)
data class RunwayTaskCreated(
    val id: String
)

@JsonClass(generateAdapter = true)
data class RunwayTaskStatus(
    val id: String,
    val status: String,
    val progress: Double? = null,
    val output: List<String>? = null,
    val failure: String? = null,
    val failureCode: String? = null
)

interface RunwayApi {
    @POST("v1/text_to_video")
    suspend fun createTextToVideo(
        @Header("Authorization") auth: String,
        @Header("X-Runway-Version") version: String = "2024-11-06",
        @Body request: RunwayTextToVideoRequest
    ): Response<RunwayTaskCreated>

    @POST("v1/image_to_video")
    suspend fun createImageToVideo(
        @Header("Authorization") auth: String,
        @Header("X-Runway-Version") version: String = "2024-11-06",
        @Body request: RunwayImageToVideoRequest
    ): Response<RunwayTaskCreated>

    @GET("v1/tasks/{id}")
    suspend fun getTaskStatus(
        @Header("Authorization") auth: String,
        @Header("X-Runway-Version") version: String = "2024-11-06",
        @Path("id") taskId: String
    ): Response<RunwayTaskStatus>
}

sealed interface VideoGenerationEvent {
    data object ApiNotConfigured : VideoGenerationEvent
    data class StatusUpdate(val message: String, val progressFraction: Float?) : VideoGenerationEvent
    data class Completed(val localVideoFile: File, val remoteUrl: String) : VideoGenerationEvent
    data class Failed(val errorMessage: String) : VideoGenerationEvent
}

class VideoGenerationService(private val context: Context) {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                })
            }
        }
        .build()

    private val api: RunwayApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.dev.runwayml.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RunwayApi::class.java)
    }

    fun isConfigured(): Boolean {
        val key = BuildConfig.RUNWAY_API_KEY
        return key.isNotBlank() && key != "YOUR_RUNWAY_API_KEY"
    }

    fun generateVideo(
        userId: String,
        prompt: String,
        aspectRatio: String,
        durationSeconds: Int,
        referenceImage: Bitmap?
    ): Flow<VideoGenerationEvent> = flow {
        if (!isConfigured()) {
            emit(VideoGenerationEvent.ApiNotConfigured)
            return@flow
        }

        val authHeader = "Bearer ${BuildConfig.RUNWAY_API_KEY}"
        val runwayRatio = when (aspectRatio) {
            "9:16" -> "720:1280"
            "1:1" -> "960:960"
            else -> "1280:720"
        }
        val safeDuration = if (durationSeconds >= 8) 10 else 5

        emit(VideoGenerationEvent.StatusUpdate("Submitting job to Runway Video API...", null))

        val createResp = try {
            if (referenceImage != null) {
                val dataUri = bitmapToDataUri(referenceImage)
                api.createImageToVideo(
                    auth = authHeader,
                    request = RunwayImageToVideoRequest(
                        promptImage = dataUri,
                        promptText = prompt.take(1000),
                        ratio = runwayRatio,
                        duration = safeDuration
                    )
                )
            } else {
                api.createTextToVideo(
                    auth = authHeader,
                    request = RunwayTextToVideoRequest(
                        promptText = prompt.take(1000),
                        ratio = runwayRatio,
                        duration = safeDuration
                    )
                )
            }
        } catch (e: Exception) {
            emit(VideoGenerationEvent.Failed("Network error connecting to video API: ${e.localizedMessage ?: "Unknown error"}"))
            return@flow
        }

        if (!createResp.isSuccessful) {
            val errBody = createResp.errorBody()?.string().orEmpty()
            emit(
                VideoGenerationEvent.Failed(
                    "Video API returned HTTP ${createResp.code()}: ${errBody.ifBlank { createResp.message() }}"
                )
            )
            return@flow
        }

        val taskId = createResp.body()?.id
        if (taskId.isNullOrBlank()) {
            emit(VideoGenerationEvent.Failed("Video API did not return a task ID."))
            return@flow
        }

        // Poll real Runway task status
        var attempts = 0
        while (attempts < 90) {
            delay(4_000L)
            attempts++

            val statusResp = try {
                api.getTaskStatus(auth = authHeader, taskId = taskId)
            } catch (e: Exception) {
                emit(VideoGenerationEvent.Failed("Lost connection while checking video status: ${e.localizedMessage}"))
                return@flow
            }

            if (!statusResp.isSuccessful) {
                emit(VideoGenerationEvent.Failed("Status check failed (HTTP ${statusResp.code()})."))
                return@flow
            }

            val body = statusResp.body()
            if (body == null) {
                emit(VideoGenerationEvent.Failed("Empty status response from video API."))
                return@flow
            }

            when (body.status.uppercase()) {
                "PENDING", "THROTTLED" -> {
                    emit(VideoGenerationEvent.StatusUpdate("Queued in video render farm (${body.status})...", body.progress?.toFloat()))
                }
                "RUNNING" -> {
                    val pct = body.progress?.toFloat()
                    val label = if (pct != null) "Creating your video (${(pct * 100).toInt()}%)..." else "Creating your video..."
                    emit(VideoGenerationEvent.StatusUpdate(label, pct))
                }
                "SUCCEEDED" -> {
                    val url = body.output?.firstOrNull()
                    if (url.isNullOrBlank()) {
                        emit(VideoGenerationEvent.Failed("Render succeeded but no output URL was returned."))
                        return@flow
                    }
                    emit(VideoGenerationEvent.StatusUpdate("Downloading rendered MP4...", 0.98f))
                    val downloaded = downloadMp4(userId, url)
                    if (downloaded != null) {
                        emit(VideoGenerationEvent.Completed(downloaded, url))
                    } else {
                        emit(VideoGenerationEvent.Failed("Failed to download generated video file."))
                    }
                    return@flow
                }
                "FAILED", "CANCELLED" -> {
                    emit(
                        VideoGenerationEvent.Failed(
                            body.failure ?: "Video generation failed (${body.failureCode ?: body.status})."
                        )
                    )
                    return@flow
                }
                else -> {
                    emit(VideoGenerationEvent.StatusUpdate("Video status: ${body.status}", body.progress?.toFloat()))
                }
            }
        }

        emit(VideoGenerationEvent.Failed("Video generation timed out after 6 minutes."))
    }.flowOn(Dispatchers.IO)

    private fun bitmapToDataUri(bitmap: Bitmap): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos)
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    private fun downloadMp4(userId: String, url: String): File? {
        return try {
            val req = Request.Builder().url(url).build()
            val resp = okHttp.newCall(req).execute()
            if (!resp.isSuccessful) return null
            val dir = File(context.filesDir, "users/$userId/videos").apply { mkdirs() }
            val outFile = File(dir, "tagwat_vid_${System.currentTimeMillis()}.mp4")
            resp.body?.byteStream()?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
            outFile
        } catch (_: Exception) {
            null
        }
    }
}
