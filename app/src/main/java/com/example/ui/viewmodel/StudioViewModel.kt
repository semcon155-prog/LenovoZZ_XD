package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.data.ai.EditingPlanResult
import com.example.data.ai.GeminiAiService
import com.example.data.ai.StructuredPromptResult
import com.example.data.ai.VideoSceneItem
import com.example.data.video.VideoGenerationEvent
import com.example.data.video.VideoGenerationService
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "StudioViewModel"

sealed interface TextAiState {
    data object Idle : TextAiState
    data class Loading(val label: String) : TextAiState
    data class Streaming(val text: String) : TextAiState
    data class Success(val text: String) : TextAiState
    data class Error(val message: String) : TextAiState
}

sealed interface PromptStudioState {
    data object Idle : PromptStudioState
    data object Loading : PromptStudioState
    data class Success(val result: StructuredPromptResult) : PromptStudioState
    data class Error(val message: String) : PromptStudioState
}

sealed interface ImageStudioState {
    data object Idle : ImageStudioState
    data object Loading : ImageStudioState
    data class Success(val bitmap: Bitmap, val usedPrompt: String, val savedPath: String? = null) : ImageStudioState
    data class Error(val message: String) : ImageStudioState
}

sealed interface SceneBuilderState {
    data object Idle : SceneBuilderState
    data object Loading : SceneBuilderState
    data class Success(val scenes: List<VideoSceneItem>) : SceneBuilderState
    data class Error(val message: String) : SceneBuilderState
}

sealed interface EditingAssistantState {
    data object Idle : EditingAssistantState
    data object Loading : EditingAssistantState
    data class Success(val plan: EditingPlanResult) : EditingAssistantState
    data class Error(val message: String) : EditingAssistantState
}

sealed interface VideoStudioState {
    data object Idle : VideoStudioState
    data class Running(val status: String, val progress: Float?) : VideoStudioState
    data class NotConfigured(val instructions: String) : VideoStudioState
    data class Success(val videoFile: File, val remoteUrl: String) : VideoStudioState
    data class Error(val message: String) : VideoStudioState
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val aiService = GeminiAiService()
    private val videoService = VideoGenerationService(application)

    // AI Prompt Generator
    private val _promptState = MutableStateFlow<PromptStudioState>(PromptStudioState.Idle)
    val promptState: StateFlow<PromptStudioState> = _promptState.asStateFlow()

    // AI Video Generator
    private val _videoBlueprintState = MutableStateFlow<TextAiState>(TextAiState.Idle)
    val videoBlueprintState: StateFlow<TextAiState> = _videoBlueprintState.asStateFlow()

    private val _videoState = MutableStateFlow<VideoStudioState>(VideoStudioState.Idle)
    val videoState: StateFlow<VideoStudioState> = _videoState.asStateFlow()

    val isVideoApiConfigured: Boolean
        get() = videoService.isConfigured()

    private val _videoPrefillPrompt = MutableStateFlow("")
    val videoPrefillPrompt: StateFlow<String> = _videoPrefillPrompt.asStateFlow()

    // AI Image Studio
    private val _imageState = MutableStateFlow<ImageStudioState>(ImageStudioState.Idle)
    val imageState: StateFlow<ImageStudioState> = _imageState.asStateFlow()

    private val _imagePrefillPrompt = MutableStateFlow("")
    val imagePrefillPrompt: StateFlow<String> = _imagePrefillPrompt.asStateFlow()

    // AI Story Generator
    private val _storyState = MutableStateFlow<TextAiState>(TextAiState.Idle)
    val storyState: StateFlow<TextAiState> = _storyState.asStateFlow()

    // Story-to-Video Scene Builder
    private val _sceneBuilderState = MutableStateFlow<SceneBuilderState>(SceneBuilderState.Idle)
    val sceneBuilderState: StateFlow<SceneBuilderState> = _sceneBuilderState.asStateFlow()

    private val _sceneSourceStory = MutableStateFlow("")
    val sceneSourceStory: StateFlow<String> = _sceneSourceStory.asStateFlow()

    // AI Script Writer
    private val _scriptState = MutableStateFlow<TextAiState>(TextAiState.Idle)
    val scriptState: StateFlow<TextAiState> = _scriptState.asStateFlow()

    // AI Character Creator
    private val _characterPromptState = MutableStateFlow<TextAiState>(TextAiState.Idle)
    val characterPromptState: StateFlow<TextAiState> = _characterPromptState.asStateFlow()

    // AI Editing Assistant
    private val _editingState = MutableStateFlow<EditingAssistantState>(EditingAssistantState.Idle)
    val editingState: StateFlow<EditingAssistantState> = _editingState.asStateFlow()

    // YouTube Creator Studio
    private val _youtubeState = MutableStateFlow<TextAiState>(TextAiState.Idle)
    val youtubeState: StateFlow<TextAiState> = _youtubeState.asStateFlow()

    fun setImagePrefillPrompt(prompt: String) {
        _imagePrefillPrompt.value = prompt
    }

    fun setVideoPrefillPrompt(prompt: String) {
        _videoPrefillPrompt.value = prompt
    }

    fun setSceneSourceStory(story: String) {
        _sceneSourceStory.value = story
    }

    // --- Prompt Generator ---
    fun generatePrompt(
        idea: String,
        category: String,
        lengthMode: String,
        characterContext: String,
        language: AppLanguage
    ) {
        if (idea.isBlank()) {
            _promptState.value = PromptStudioState.Error("Please describe your prompt idea first.")
            return
        }
        viewModelScope.launch {
            _promptState.value = PromptStudioState.Loading
            try {
                val res = aiService.generateStructuredPrompt(
                    idea = idea,
                    category = category,
                    lengthMode = lengthMode,
                    characterContext = characterContext,
                    language = language
                )
                _promptState.value = PromptStudioState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _promptState.value = PromptStudioState.Error("Prompt generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prompt generation failed", e)
                _promptState.value = PromptStudioState.Error(formatAiError(e))
            }
        }
    }

    fun enhancePrompt(existingPrompt: String, category: String, language: AppLanguage) {
        if (existingPrompt.isBlank()) {
            _promptState.value = PromptStudioState.Error("Generate or enter a prompt before enhancing.")
            return
        }
        viewModelScope.launch {
            _promptState.value = PromptStudioState.Loading
            try {
                val res = aiService.enhancePrompt(existingPrompt, category, language)
                _promptState.value = PromptStudioState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _promptState.value = PromptStudioState.Error("Enhancement timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prompt enhancement failed", e)
                _promptState.value = PromptStudioState.Error(formatAiError(e))
            }
        }
    }

    fun updateEditedMasterPrompt(newMasterPrompt: String) {
        val current = _promptState.value
        if (current is PromptStudioState.Success) {
            _promptState.value = PromptStudioState.Success(current.result.copy(masterPrompt = newMasterPrompt))
        } else {
            _promptState.value = PromptStudioState.Success(StructuredPromptResult(masterPrompt = newMasterPrompt))
        }
    }

    fun clearPrompt() {
        _promptState.value = PromptStudioState.Idle
    }

    // --- Story Generator ---
    fun generateStory(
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
        loadingLabel: String
    ) {
        viewModelScope.launch {
            _storyState.value = TextAiState.Loading(loadingLabel)
            try {
                val result = aiService.generateStory(
                    title = title,
                    category = category,
                    genre = genre,
                    duration = duration,
                    sceneCount = sceneCount,
                    characterCount = characterCount,
                    includeDialogue = includeDialogue,
                    characterContext = characterContext,
                    premise = premise,
                    language = language,
                    onPartialText = { partial ->
                        _storyState.value = TextAiState.Streaming(partial)
                    }
                )
                _storyState.value = TextAiState.Success(result)
                _sceneSourceStory.value = result
            } catch (e: TimeoutCancellationException) {
                _storyState.value = TextAiState.Error("Story generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Story generation failed", e)
                _storyState.value = TextAiState.Error(formatAiError(e))
            }
        }
    }

    // --- Story-to-Video Scene Builder ---
    fun buildScenesFromStory(
        storyText: String,
        sceneCount: Int,
        visualStyle: String,
        language: AppLanguage
    ) {
        if (storyText.isBlank()) {
            _sceneBuilderState.value = SceneBuilderState.Error("Paste or generate a story first.")
            return
        }
        viewModelScope.launch {
            _sceneBuilderState.value = SceneBuilderState.Loading
            try {
                val scenes = aiService.convertStoryToScenes(storyText, sceneCount, visualStyle, language)
                _sceneBuilderState.value = SceneBuilderState.Success(scenes)
            } catch (e: TimeoutCancellationException) {
                _sceneBuilderState.value = SceneBuilderState.Error("Scene breakdown timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene builder failed", e)
                _sceneBuilderState.value = SceneBuilderState.Error(formatAiError(e))
            }
        }
    }

    fun updateSceneItem(updated: VideoSceneItem) {
        val current = _sceneBuilderState.value
        if (current is SceneBuilderState.Success) {
            val newList = current.scenes.map { if (it.sceneNumber == updated.sceneNumber) updated else it }
            _sceneBuilderState.value = SceneBuilderState.Success(newList)
        }
    }

    // --- Script Writer ---
    fun generateScript(
        format: String,
        topic: String,
        tone: String,
        duration: String,
        characterContext: String,
        language: AppLanguage,
        loadingLabel: String
    ) {
        if (topic.isBlank()) {
            _scriptState.value = TextAiState.Error("Please enter your script topic or concept.")
            return
        }
        viewModelScope.launch {
            _scriptState.value = TextAiState.Loading(loadingLabel)
            try {
                val result = aiService.generateScript(
                    format = format,
                    topic = topic,
                    tone = tone,
                    duration = duration,
                    characterContext = characterContext,
                    language = language,
                    onPartialText = { partial ->
                        _scriptState.value = TextAiState.Streaming(partial)
                    }
                )
                _scriptState.value = TextAiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _scriptState.value = TextAiState.Error("Script generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script generation failed", e)
                _scriptState.value = TextAiState.Error(formatAiError(e))
            }
        }
    }

    // --- Character Creator ---
    fun generateCharacterReferencePrompt(
        name: String,
        ageRange: String,
        hairstyle: String,
        clothing: String,
        appearance: String,
        personality: String,
        expressions: String,
        bodyPosture: String,
        accessories: String,
        language: AppLanguage,
        loadingLabel: String,
        onGenerated: (String) -> Unit
    ) {
        if (name.isBlank()) {
            _characterPromptState.value = TextAiState.Error("Please enter a character name first.")
            return
        }
        viewModelScope.launch {
            _characterPromptState.value = TextAiState.Loading(loadingLabel)
            try {
                val result = aiService.generateCharacterSheet(
                    name, ageRange, hairstyle, clothing, appearance,
                    personality, expressions, bodyPosture, accessories, language
                )
                _characterPromptState.value = TextAiState.Success(result)
                onGenerated(result)
            } catch (e: TimeoutCancellationException) {
                _characterPromptState.value = TextAiState.Error("Character prompt timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Character prompt failed", e)
                _characterPromptState.value = TextAiState.Error(formatAiError(e))
            }
        }
    }

    // --- Editing Assistant ---
    fun generateEditingPlan(
        concept: String,
        duration: String,
        platform: String,
        vibe: String,
        language: AppLanguage
    ) {
        if (concept.isBlank()) {
            _editingState.value = EditingAssistantState.Error("Describe your video footage or concept first.")
            return
        }
        viewModelScope.launch {
            _editingState.value = EditingAssistantState.Loading
            try {
                val plan = aiService.generateEditingPlan(concept, duration, platform, vibe, language)
                _editingState.value = EditingAssistantState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                _editingState.value = EditingAssistantState.Error("Editing assistant timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Editing plan failed", e)
                _editingState.value = EditingAssistantState.Error(formatAiError(e))
            }
        }
    }

    // --- YouTube Studio ---
    fun generateYouTubeContent(
        toolType: String,
        topic: String,
        niche: String,
        audience: String,
        language: AppLanguage,
        loadingLabel: String
    ) {
        if (topic.isBlank()) {
            _youtubeState.value = TextAiState.Error("Please enter your video or channel topic.")
            return
        }
        viewModelScope.launch {
            _youtubeState.value = TextAiState.Loading(loadingLabel)
            try {
                val result = aiService.generateYouTubeContent(
                    toolType = toolType,
                    topic = topic,
                    niche = niche,
                    targetAudience = audience,
                    language = language,
                    onPartialText = { partial ->
                        _youtubeState.value = TextAiState.Streaming(partial)
                    }
                )
                _youtubeState.value = TextAiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _youtubeState.value = TextAiState.Error("YouTube Studio generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "YouTube Studio failed", e)
                _youtubeState.value = TextAiState.Error(formatAiError(e))
            }
        }
    }

    // --- AI Image Studio ---
    fun generateImage(
        prompt: String,
        stylePrefix: String,
        aspectRatio: String,
        referenceBitmap: Bitmap?,
        onSaveInternal: suspend (Bitmap) -> String?
    ) {
        if (prompt.isBlank()) {
            _imageState.value = ImageStudioState.Error("Please enter an image prompt.")
            return
        }
        val fullPrompt = if (stylePrefix.isBlank()) prompt else "$stylePrefix style: $prompt"
        viewModelScope.launch {
            _imageState.value = ImageStudioState.Loading
            try {
                val bitmap = aiService.generateImage(fullPrompt, aspectRatio, referenceBitmap)
                val savedPath = onSaveInternal(bitmap)
                _imageState.value = ImageStudioState.Success(bitmap, fullPrompt, savedPath)
            } catch (e: TimeoutCancellationException) {
                _imageState.value = ImageStudioState.Error("Image generation timed out after 60s. Please try again.")
            } catch (e: QuotaExceededException) {
                _imageState.value = ImageStudioState.Error(
                    "Image generation quota exceeded or requires Firebase Blaze plan. Please verify billing/quota in Firebase."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageState.value = ImageStudioState.Error(formatAiError(e))
            }
        }
    }

    // --- AI Video Studio ---
    fun generateVideoBlueprint(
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
        loadingLabel: String
    ) {
        if (description.isBlank()) {
            _videoBlueprintState.value = TextAiState.Error("Please describe your video scene first.")
            return
        }
        viewModelScope.launch {
            _videoBlueprintState.value = TextAiState.Loading(loadingLabel)
            try {
                val blueprint = aiService.generateVideoBlueprint(
                    mode, description, style, duration, aspectRatio,
                    cameraAngle, cameraMovement, lighting, resolution, audioSetting,
                    referenceImage, language
                ) { partial ->
                    _videoBlueprintState.value = TextAiState.Streaming(partial)
                }
                _videoBlueprintState.value = TextAiState.Success(blueprint)
            } catch (e: TimeoutCancellationException) {
                _videoBlueprintState.value = TextAiState.Error("Blueprint generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video blueprint failed", e)
                _videoBlueprintState.value = TextAiState.Error(formatAiError(e))
            }
        }
    }

    fun generateRealVideo(
        userId: String,
        description: String,
        style: String,
        cameraAngle: String,
        cameraMovement: String,
        lighting: String,
        aspectRatio: String,
        durationSeconds: Int,
        referenceBitmap: Bitmap?
    ) {
        if (description.isBlank()) {
            _videoState.value = VideoStudioState.Error("Please enter a video description first.")
            return
        }
        val composedPrompt = "$style style. $description. Camera angle: $cameraAngle. Camera movement: $cameraMovement. Lighting: $lighting."
        viewModelScope.launch {
            videoService.generateVideo(
                userId = userId,
                prompt = composedPrompt,
                aspectRatio = aspectRatio,
                durationSeconds = durationSeconds,
                referenceImage = referenceBitmap
            ).collect { event ->
                when (event) {
                    is VideoGenerationEvent.ApiNotConfigured -> {
                        _videoState.value = VideoStudioState.NotConfigured(
                            "External AI Video Generation requires a Runway API key (RUNWAY_API_KEY).\n\n" +
                                "To enable real MP4 video rendering:\n" +
                                "1. Open the Secrets panel in Google AI Studio.\n" +
                                "2. Add RUNWAY_API_KEY with your Runway ML API key.\n" +
                                "3. Rebuild and tap Generate Video again.\n\n" +
                                "Meanwhile, you can use 'Generate AI Video Blueprint' (Gemini) or render Reference Keyframes in AI Image Studio!"
                        )
                    }
                    is VideoGenerationEvent.StatusUpdate -> {
                        _videoState.value = VideoStudioState.Running(event.message, event.progressFraction)
                    }
                    is VideoGenerationEvent.Completed -> {
                        _videoState.value = VideoStudioState.Success(event.localVideoFile, event.remoteUrl)
                    }
                    is VideoGenerationEvent.Failed -> {
                        _videoState.value = VideoStudioState.Error(event.errorMessage)
                    }
                }
            }
        }
    }

    private fun formatAiError(e: Exception): String {
        val raw = e.localizedMessage ?: "AI request failed."
        return when {
            raw.contains("App Check", ignoreCase = true) || raw.contains("403") ->
                "App Check attestation error (403): $raw"
            raw.contains("network", ignoreCase = true) || raw.contains("Unable to resolve host", ignoreCase = true) ->
                "No internet connection. Please check your network and try again."
            else -> raw
        }
    }
}
