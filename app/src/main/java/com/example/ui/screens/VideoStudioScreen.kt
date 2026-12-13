package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.ProjectType
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagwatErrorCard
import com.example.ui.components.TagwatLoadingCard
import com.example.ui.theme.TagwatCyan
import com.example.ui.theme.TagwatWarning
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.TextAiState
import com.example.ui.viewmodel.VideoStudioState
import java.io.File

private val VIDEO_MODES = listOf("Text to Video", "Image to Video", "Text to Animation", "Image to Animation")
private val VIDEO_STYLES = listOf(
    "Cinematic", "Anime", "Cartoon", "3D Animation", "Realistic",
    "Nature", "Fantasy", "Product Video", "YouTube Shorts", "Instagram Reels", "Story Video"
)
private val VIDEO_DURATIONS = listOf("5s", "10s", "15s", "30s", "60s")
private val VIDEO_RATIOS = listOf("16:9", "9:16", "1:1")
private val CAMERA_ANGLES = listOf("Wide Shot", "Close-Up", "Low Angle", "Aerial Drone", "Over-the-Shoulder", "POV")
private val CAMERA_MOVES = listOf("Slow Dolly In", "Pan Left/Right", "Orbit 360", "Handheld Dynamic", "Static Tripod", "Crane Up")
private val LIGHTING_MODES = listOf("Golden Hour", "Cyberpunk Neon", "Dramatic Chiaroscuro", "Soft Studio", "Moonlit Mist")
private val RESOLUTIONS = listOf("720p HD", "1080p Full HD", "4K Cinema")
private val AUDIO_MODES = listOf("Ambient + SFX", "Cinematic Score", "Dialogue / Narration", "Silent")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoStudioScreen(
    userId: String,
    studioViewModel: StudioViewModel,
    language: AppLanguage,
    onExportVideo: (File, String) -> Unit,
    onSaveProject: (title: String, type: String, summary: String, content: String, mediaPath: String?) -> Unit,
    onSendToImageStudio: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val videoState by studioViewModel.videoState.collectAsStateWithLifecycle()
    val blueprintState by studioViewModel.videoBlueprintState.collectAsStateWithLifecycle()
    val prefill by studioViewModel.videoPrefillPrompt.collectAsStateWithLifecycle()

    var mode by rememberSaveable { mutableStateOf(VIDEO_MODES.first()) }
    var style by rememberSaveable { mutableStateOf(VIDEO_STYLES.first()) }
    var duration by rememberSaveable { mutableStateOf("5s") }
    var aspectRatio by rememberSaveable { mutableStateOf("16:9") }
    var cameraAngle by rememberSaveable { mutableStateOf(CAMERA_ANGLES.first()) }
    var cameraMove by rememberSaveable { mutableStateOf(CAMERA_MOVES.first()) }
    var lighting by rememberSaveable { mutableStateOf(LIGHTING_MODES.first()) }
    var resolution by rememberSaveable { mutableStateOf("1080p Full HD") }
    var audioSetting by rememberSaveable { mutableStateOf(AUDIO_MODES.first()) }
    var description by rememberSaveable { mutableStateOf("") }
    var referenceBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(prefill) {
        if (prefill.isNotBlank()) {
            description = prefill
            studioViewModel.setVideoPrefillPrompt("")
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            referenceBitmap = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.getOrNull()
        }
    }

    val durationSec = duration.removeSuffix("s").toIntOrNull() ?: 5

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 940.dp).fillMaxWidth()) {
            SectionHeader(
                title = strings.navVideo,
                subtitle = "Runway ML Video API synthesis + Gemini Shot-by-Shot Production Blueprint",
                icon = Icons.Rounded.Videocam
            )

            if (!studioViewModel.isVideoApiConfigured) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TagwatWarning.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, TagwatWarning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = TagwatWarning)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "External Video API Setup Required for MP4 Rendering",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TagwatWarning
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "To render downloadable MP4 videos via Runway API, add RUNWAY_API_KEY in the Google AI Studio Secrets panel. Gemini Video Blueprint & Keyframe Image Studio work right now without extra keys.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                ChipSelectorRow("Creation Mode", VIDEO_MODES, mode) { mode = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Visual Style", VIDEO_STYLES, style) { style = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Aspect Ratio", VIDEO_RATIOS, aspectRatio) { aspectRatio = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Duration", VIDEO_DURATIONS, duration) { duration = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Camera Angle", CAMERA_ANGLES, cameraAngle) { cameraAngle = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Camera Movement", CAMERA_MOVES, cameraMove) { cameraMove = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Lighting", LIGHTING_MODES, lighting) { lighting = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Resolution", RESOLUTIONS, resolution) { resolution = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Audio Direction", AUDIO_MODES, audioSetting) { audioSetting = it }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Video description & action") },
                    placeholder = { Text("Describe the scene, subject motion, environment, and mood...") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_description_input")
                )

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (referenceBitmap == null) "Pick Reference Image" else "Change Image")
                    }
                    if (referenceBitmap != null) {
                        OutlinedButton(onClick = { referenceBitmap = null }) {
                            Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Remove")
                        }
                    }
                }

                referenceBitmap?.let { bmp ->
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected Video Reference Frame",
                        modifier = Modifier
                            .height(120.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GradientButton(
                        text = "Generate Video",
                        icon = Icons.Rounded.Videocam,
                        onClick = {
                            studioViewModel.generateRealVideo(
                                userId = userId,
                                description = description,
                                style = style,
                                cameraAngle = cameraAngle,
                                cameraMovement = cameraMove,
                                lighting = lighting,
                                aspectRatio = aspectRatio,
                                durationSeconds = durationSec,
                                referenceBitmap = referenceBitmap
                            )
                        },
                        testTag = "generate_video_button"
                    )
                    OutlinedButton(
                        onClick = {
                            studioViewModel.generateVideoBlueprint(
                                mode = mode,
                                description = description,
                                style = style,
                                duration = duration,
                                aspectRatio = aspectRatio,
                                cameraAngle = cameraAngle,
                                cameraMovement = cameraMove,
                                lighting = lighting,
                                resolution = resolution,
                                audioSetting = audioSetting,
                                referenceImage = referenceBitmap,
                                language = language,
                                loadingLabel = strings.loadingThinking
                            )
                        },
                        modifier = Modifier.testTag("generate_video_blueprint_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Shot Blueprint")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            when (val vs = videoState) {
                is VideoStudioState.Idle -> Unit
                is VideoStudioState.Running -> {
                    TagwatLoadingCard(message = vs.status, progressFraction = vs.progress)
                }
                is VideoStudioState.NotConfigured -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Video API Setup Instructions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TagwatWarning
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = vs.instructions,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = {
                            onSendToImageStudio("$style, $description, $cameraAngle, $lighting")
                        }) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Render Reference Frame in AI Images")
                        }
                    }
                }
                is VideoStudioState.Error -> {
                    TagwatErrorCard(
                        message = vs.message,
                        onRetry = {
                            studioViewModel.generateRealVideo(
                                userId, description, style, cameraAngle,
                                cameraMove, lighting, aspectRatio, durationSec, referenceBitmap
                            )
                        }
                    )
                }
                is VideoStudioState.Success -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Generated Video Preview",
                            style = MaterialTheme.typography.titleLarge,
                            color = TagwatCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(Uri.fromFile(vs.videoFile))
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = {
                                onExportVideo(vs.videoFile, description.take(28).ifBlank { "tagwat_video" })
                            }) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download Video")
                            }
                            OutlinedButton(onClick = {
                                onSaveProject(
                                    description.take(48).ifBlank { "$style Video" },
                                    ProjectType.VIDEO.label,
                                    "$mode • $style • $duration",
                                    "Prompt: $description\nRemote URL: ${vs.remoteUrl}",
                                    vs.videoFile.absolutePath
                                )
                            }) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.saveProject)
                            }
                            OutlinedButton(onClick = {
                                studioViewModel.generateRealVideo(
                                    userId, description, style, cameraAngle,
                                    cameraMove, lighting, aspectRatio, durationSec, referenceBitmap
                                )
                            }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Regenerate Video")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            when (val bs = blueprintState) {
                is TextAiState.Idle -> Unit
                is TextAiState.Loading -> TagwatLoadingCard(message = bs.label)
                is TextAiState.Streaming -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("AI Shot Blueprint (Streaming...)", style = MaterialTheme.typography.titleMedium, color = TagwatCyan)
                        Spacer(Modifier.height(8.dp))
                        Text(bs.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is TextAiState.Error -> TagwatErrorCard(message = bs.message)
                is TextAiState.Success -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Gemini Production Video Blueprint",
                            style = MaterialTheme.typography.titleLarge,
                            color = TagwatCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(bs.text, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                clipboard.setText(AnnotatedString(bs.text))
                                onShowMessage(strings.copiedToast)
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.copy)
                            }
                            OutlinedButton(onClick = {
                                onSaveProject(
                                    description.take(48).ifBlank { "$style Video Plan" },
                                    ProjectType.VIDEO.label,
                                    bs.text.take(160),
                                    bs.text,
                                    null
                                )
                            }) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.saveProject)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
