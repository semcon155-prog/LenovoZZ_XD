package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class StructuredPromptResult(
    val mainSubject: String = "",
    val characterAppearance: String = "",
    val environment: String = "",
    val background: String = "",
    val cameraAngle: String = "",
    val cameraMovement: String = "",
    val lighting: String = "",
    val visualStyle: String = "",
    val atmosphere: String = "",
    val actions: String = "",
    val composition: String = "",
    val qualityInstructions: String = "",
    val negativePrompt: String = "",
    val masterPrompt: String = ""
)

data class VideoSceneItem(
    val sceneNumber: Int,
    val sceneTitle: String,
    val sceneDescription: String,
    val imagePrompt: String,
    val videoPrompt: String,
    val characterActions: String,
    val cameraAngle: String,
    val cameraMovement: String,
    val environment: String,
    val lighting: String,
    val soundEffects: String
)

data class EditingPlanResult(
    val transitionSuggestions: String = "",
    val cinematicEffects: String = "",
    val cameraEffects: String = "",
    val sceneTiming: String = "",
    val musicSuggestions: String = "",
    val soundEffects: String = "",
    val captionsAndSubtitles: String = "",
    val editingInstructions: String = "",
    val colorGrading: String = ""
)

class GeminiAiService {

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstructionText?.let { text ->
            content { text(text) }
        }
    )

    private val primaryTextModel by lazy {
        createTextModel(
            modelName = PRIMARY_MODEL,
            level = ThinkingLevel.LOW,
            systemInstructionText = "You are TAGWAT AI, an expert creative director for AI video, image prompts, storytelling, character design, scripts, and YouTube growth."
        )
    }

    private val fallbackTextModel by lazy {
        createTextModel(
            modelName = FALLBACK_MODEL,
            level = ThinkingLevel.MINIMAL,
            systemInstructionText = "You are TAGWAT AI, an expert creative director for AI video, image prompts, storytelling, character design, scripts, and YouTube growth."
        )
    }

    private val promptSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "mainSubject" to Schema.string("Core main subject"),
                "characterAppearance" to Schema.string("Detailed character appearance or 'N/A' if none"),
                "environment" to Schema.string("Primary setting and world environment"),
                "background" to Schema.string("Background depth, architecture, or sky elements"),
                "cameraAngle" to Schema.string("Specific camera angle and framing"),
                "cameraMovement" to Schema.string("Camera movement or lens motion"),
                "lighting" to Schema.string("Lighting setup, color temperature, shadows"),
                "visualStyle" to Schema.string("Artistic or cinematic visual style"),
                "atmosphere" to Schema.string("Mood, weather, particles, emotional atmosphere"),
                "actions" to Schema.string("Dynamic motion or subject action"),
                "composition" to Schema.string("Rule of thirds, depth of field, focal length"),
                "qualityInstructions" to Schema.string("Resolution, detail, texture, rendering fidelity"),
                "negativePrompt" to Schema.string("Artifacts and unwanted elements to exclude"),
                "masterPrompt" to Schema.string("Cohesive single ready-to-paste AI prompt combining all elements")
            )
        )
    }

    private val primaryPromptJsonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = promptSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackPromptJsonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = promptSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val scenesSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "scenes" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "sceneNumber" to Schema.integer("1-based scene number"),
                            "sceneTitle" to Schema.string("Short dramatic scene title"),
                            "sceneDescription" to Schema.string("Full narrative description of what happens"),
                            "imagePrompt" to Schema.string("Detailed text-to-image prompt preserving character & location consistency"),
                            "videoPrompt" to Schema.string("Detailed text-to-video motion prompt preserving character & location consistency"),
                            "characterActions" to Schema.string("Specific character expressions, poses, and movement"),
                            "cameraAngle" to Schema.string("Camera shot type and angle"),
                            "cameraMovement" to Schema.string("Camera motion e.g. slow dolly in, drone sweep"),
                            "environment" to Schema.string("Consistent environment and props"),
                            "lighting" to Schema.string("Consistent lighting and color palette"),
                            "soundEffects" to Schema.string("Ambient audio, SFX, and foley cues")
                        )
                    ),
                    description = "Ordered list of video production scenes"
                )
            )
        )
    }

    private val primaryScenesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scenesSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackScenesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scenesSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val editingSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "transitionSuggestions" to Schema.string("Recommended transitions between cuts"),
                "cinematicEffects" to Schema.string("VFX, glow, motion blur, film grain, overlays"),
                "cameraEffects" to Schema.string("Speed ramps, shakes, rack focus, digital zooms"),
                "sceneTiming" to Schema.string("Beat-by-beat pacing and cut timestamps"),
                "musicSuggestions" to Schema.string("BPM, genre, instrumentation, mood arc"),
                "soundEffects" to Schema.string("Whooshes, risers, impacts, ambient SFX"),
                "captionsAndSubtitles" to Schema.string("Timed subtitle script and kinetic caption style"),
                "editingInstructions" to Schema.string("Step-by-step timeline assembly guide"),
                "colorGrading" to Schema.string("LUT style, shadows/highlights, contrast, tint")
            )
        )
    }

    private val primaryEditingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = editingSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackEditingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = editingSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryTextModel,
        fallback: GenerativeModel = fallbackTextModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamText(
        prompt: String,
        onPartialText: (String) -> Unit
    ): String {
        val result = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (result.isBlank()) {
            throw IllegalStateException("TAGWAT AI returned an empty response. Please try again.")
        }
        return result
    }

    suspend fun generateStructuredPrompt(
        idea: String,
        category: String,
        lengthMode: String,
        characterContext: String,
        language: AppLanguage
    ): StructuredPromptResult {
        val lengthGuidance = when (lengthMode) {
            "Short" -> "Keep each field crisp (1 concise phrase) and masterPrompt ~35-50 words."
            "Medium" -> "Give balanced cinematic detail per field and masterPrompt ~75-110 words."
            else -> "Provide ultra-rich, production-grade detail per field and masterPrompt ~140-200 words."
        }
        val prompt = """
            Generate an advanced AI creative prompt for category: "$category".
            User Idea: "$idea"
            ${if (characterContext.isNotBlank()) "Must preserve this exact character consistency:\n$characterContext\n" else ""}
            Detail Level: $lengthMode ($lengthGuidance)
            Output Language: ${language.aiInstruction} (Note: keep masterPrompt technical quality tags clear and effective).
            Fill every required field thoroughly, including negativePrompt and a ready-to-use masterPrompt.
        """.trimIndent()

        val jsonString = runWithFallback(primaryPromptJsonModel, fallbackPromptJsonModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) {
            throw IllegalStateException("Empty prompt JSON returned.")
        }
        val json = JSONObject(jsonString)
        return StructuredPromptResult(
            mainSubject = json.optString("mainSubject"),
            characterAppearance = json.optString("characterAppearance"),
            environment = json.optString("environment"),
            background = json.optString("background"),
            cameraAngle = json.optString("cameraAngle"),
            cameraMovement = json.optString("cameraMovement"),
            lighting = json.optString("lighting"),
            visualStyle = json.optString("visualStyle"),
            atmosphere = json.optString("atmosphere"),
            actions = json.optString("actions"),
            composition = json.optString("composition"),
            qualityInstructions = json.optString("qualityInstructions"),
            negativePrompt = json.optString("negativePrompt"),
            masterPrompt = json.optString("masterPrompt")
        )
    }

    suspend fun enhancePrompt(
        existingPrompt: String,
        category: String,
        language: AppLanguage
    ): StructuredPromptResult {
        val prompt = """
            Take this existing prompt and dramatically elevate its cinematic, lighting, camera, and visual clarity for "$category".
            Existing Prompt:
            "$existingPrompt"
            Output Language: ${language.aiInstruction}.
            Populate all 13 structured components, negativePrompt, and an upgraded masterPrompt.
        """.trimIndent()

        val jsonString = runWithFallback(primaryPromptJsonModel, fallbackPromptJsonModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        return StructuredPromptResult(
            mainSubject = json.optString("mainSubject"),
            characterAppearance = json.optString("characterAppearance"),
            environment = json.optString("environment"),
            background = json.optString("background"),
            cameraAngle = json.optString("cameraAngle"),
            cameraMovement = json.optString("cameraMovement"),
            lighting = json.optString("lighting"),
            visualStyle = json.optString("visualStyle"),
            atmosphere = json.optString("atmosphere"),
            actions = json.optString("actions"),
            composition = json.optString("composition"),
            qualityInstructions = json.optString("qualityInstructions"),
            negativePrompt = json.optString("negativePrompt"),
            masterPrompt = json.optString("masterPrompt")
        )
    }

    suspend fun generateStory(
        title: String,
        category: String,
        genre: String,
        duration: String,
        sceneCount: Int,
        characterCount: Int,
        includeDialogue: Boolean,
        characterContext: String,
        premise: String,
        language: AppLanguage,
        onPartialText: (String) -> Unit
    ): String {
        val prompt = """
            Write a complete, emotionally engaging story in ${language.aiInstruction}.
            Title: ${title.ifBlank { "Create a compelling original title" }}
            Category: $category | Genre: $genre
            Target Pacing/Duration: $duration
            Structure: Exactly $sceneCount clearly numbered scenes.
            Characters: $characterCount distinct characters with consistent appearance, names, and personality throughout every scene.
            ${if (characterContext.isNotBlank()) "Use these saved characters:\n$characterContext\n" else ""}
            Dialogue Mode: ${if (includeDialogue) "Include rich, expressive character dialogue." else "No spoken dialogue — use vivid narrative prose and visual storytelling."}
            Premise / Plot Idea: ${premise.ifBlank { "An unforgettable original story fitting the $category and $genre theme." }}
            
            Begin with:
            1. Title & Character Sheet (consistent visual description for each character)
            2. Scene-by-scene narrative clearly labeled Scene 1 through Scene $sceneCount.
        """.trimIndent()
        return streamText(prompt, onPartialText)
    }

    suspend fun convertStoryToScenes(
        storyText: String,
        sceneCount: Int,
        visualStyle: String,
        language: AppLanguage
    ): List<VideoSceneItem> {
        val prompt = """
            Convert the following story into $sceneCount cohesive AI video production scenes.
            CRITICAL: Maintain strict character appearance and location visual consistency across every scene's imagePrompt and videoPrompt!
            Visual Style: $visualStyle
            Output Language for descriptions/titles: ${language.aiInstruction} (keep imagePrompt and videoPrompt clear and production-ready).
            
            Story:
            $storyText
        """.trimIndent()

        val jsonString = runWithFallback(primaryScenesModel, fallbackScenesModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonString)
        val arr = root.optJSONArray("scenes")
            ?: throw IllegalStateException("Could not parse scene breakdown.")
        val list = mutableListOf<VideoSceneItem>()
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            list.add(
                VideoSceneItem(
                    sceneNumber = item.optInt("sceneNumber", i + 1),
                    sceneTitle = item.optString("sceneTitle", "Scene ${i + 1}"),
                    sceneDescription = item.optString("sceneDescription"),
                    imagePrompt = item.optString("imagePrompt"),
                    videoPrompt = item.optString("videoPrompt"),
                    characterActions = item.optString("characterActions"),
                    cameraAngle = item.optString("cameraAngle"),
                    cameraMovement = item.optString("cameraMovement"),
                    environment = item.optString("environment"),
                    lighting = item.optString("lighting"),
                    soundEffects = item.optString("soundEffects")
                )
            )
        }
        return list
    }

    suspend fun generateScript(
        format: String,
        topic: String,
        tone: String,
        duration: String,
        characterContext: String,
        language: AppLanguage,
        onPartialText: (String) -> Unit
    ): String {
        val prompt = """
            Write a complete, production-ready script in ${language.aiInstruction}.
            Format: $format
            Topic / Concept: $topic
            Tone: $tone
            Target Duration: $duration
            ${if (characterContext.isNotBlank()) "Characters to feature:\n$characterContext\n" else ""}
            Include clear formatting with:
            - Hook / Opening
            - Scene Headings (INT./EXT., Location, Time)
            - Visual Directions & Camera Cues [VISUAL: ...]
            - Narration / Voiceover [VO: ...]
            - Character Dialogue
            - Outro / Call to Action (where appropriate)
        """.trimIndent()
        return streamText(prompt, onPartialText)
    }

    suspend fun generateCharacterSheet(
        name: String,
        ageRange: String,
        hairstyle: String,
        clothing: String,
        appearance: String,
        personality: String,
        expressions: String,
        bodyPosture: String,
        accessories: String,
        language: AppLanguage
    ): String {
        val prompt = """
            Create a master AI Character Consistency Reference Prompt (for image & video generation) and concise character bio in ${language.aiInstruction}.
            Character Details:
            - Name: $name
            - Age Range: $ageRange
            - Hairstyle: $hairstyle
            - Clothing: $clothing
            - Appearance: $appearance
            - Personality: $personality
            - Signature Expressions: $expressions
            - Body Posture: $bodyPosture
            - Accessories: $accessories
            
            Output a crisp, reusable Character Reference Prompt block that can be pasted into any image or video generator to keep this character 100% visually consistent across scenes.
        """.trimIndent()
        return streamText(prompt) {}
    }

    suspend fun generateEditingPlan(
        projectConcept: String,
        duration: String,
        platform: String,
        vibe: String,
        language: AppLanguage
    ): EditingPlanResult {
        val prompt = """
            Create a complete professional video editing blueprint in ${language.aiInstruction}.
            Video Concept: $projectConcept
            Duration: $duration
            Target Platform: $platform
            Mood / Vibe: $vibe
            Provide actionable transition suggestions, VFX/cinematic effects, camera effects, timestamped scene timing, music BPM/genre suggestions, sound effects cues, timed captions/subtitles, step-by-step editing instructions, and color grading recipe.
        """.trimIndent()

        val jsonString = runWithFallback(primaryEditingModel, fallbackEditingModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        return EditingPlanResult(
            transitionSuggestions = json.optString("transitionSuggestions"),
            cinematicEffects = json.optString("cinematicEffects"),
            cameraEffects = json.optString("cameraEffects"),
            sceneTiming = json.optString("sceneTiming"),
            musicSuggestions = json.optString("musicSuggestions"),
            soundEffects = json.optString("soundEffects"),
            captionsAndSubtitles = json.optString("captionsAndSubtitles"),
            editingInstructions = json.optString("editingInstructions"),
            colorGrading = json.optString("colorGrading")
        )
    }

    suspend fun generateYouTubeContent(
        toolType: String,
        topic: String,
        niche: String,
        targetAudience: String,
        language: AppLanguage,
        onPartialText: (String) -> Unit
    ): String {
        val prompt = """
            You are an elite YouTube Growth Strategist & SEO Expert.
            Generate output for: "$toolType" in ${language.aiInstruction}.
            Video / Channel Topic: $topic
            Niche: $niche
            Target Audience: $targetAudience
            
            Provide high-CTR, algorithm-optimized, ready-to-publish results tailored specifically to "$toolType". Include concrete examples, keywords, hooks, and actionable structure.
        """.trimIndent()
        return streamText(prompt, onPartialText)
    }

    suspend fun generateVideoBlueprint(
        mode: String,
        description: String,
        style: String,
        duration: String,
        aspectRatio: String,
        cameraAngle: String,
        cameraMovement: String,
        lighting: String,
        resolution: String,
        audioSetting: String,
        referenceImage: Bitmap?,
        language: AppLanguage,
        onPartialText: (String) -> Unit
    ): String {
        val textPart = """
            Create an AI Video Production Blueprint & Optimized Video-Model Prompt in ${language.aiInstruction}.
            Mode: $mode | Style: $style | Duration: $duration | Aspect Ratio: $aspectRatio | Resolution: $resolution
            Camera Angle: $cameraAngle | Camera Movement: $cameraMovement | Lighting: $lighting | Audio: $audioSetting
            User Description: $description
            
            Include:
            1. Optimized Master Video Generation Prompt (motion-focused, camera-aware)
            2. Second-by-Second Shot Breakdown
            3. Audio & Soundscape Direction
            4. Reference Keyframe Image Prompt
        """.trimIndent()

        return runWithFallback { model ->
            val buffer = StringBuilder()
            val stream = if (referenceImage != null) {
                model.generateContentStream(
                    content {
                        image(referenceImage)
                        text(textPart)
                    }
                )
            } else {
                model.generateContentStream(textPart)
            }
            stream.collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateImage(
        prompt: String,
        aspectRatioLabel: String,
        referenceBitmap: Bitmap? = null
    ): Bitmap {
        val aspectRatio = when (aspectRatioLabel) {
            "16:9" -> AspectRatio.LANDSCAPE_16x9
            "9:16" -> AspectRatio.PORTRAIT_9x16
            else -> AspectRatio.SQUARE_1x1
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectRatio)
                .build()
        }
        val model = Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = config
        )

        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (referenceBitmap != null) {
                model.generateContent(
                    content {
                        image(referenceBitmap)
                        text(prompt)
                    }
                )
            } else {
                model.generateContent(prompt)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
                ?: throw IllegalStateException("No image was returned by the model. Please refine your prompt and try again.")
        }
    }
}
