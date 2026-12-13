package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.ai.VideoSceneItem
import com.example.data.local.CharacterEntity
import com.example.data.local.ProjectType
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagwatErrorCard
import com.example.ui.components.TagwatLoadingCard
import com.example.ui.theme.TagwatCyan
import com.example.ui.theme.TagwatPurple
import com.example.ui.viewmodel.SceneBuilderState
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.TextAiState

private val STORY_CATEGORIES = listOf(
    "Fantasy", "Adventure", "Horror", "Mystery", "Family", "Fairy Tales",
    "Emotional Stories", "Comedy", "Magical Stories", "Animation Stories", "ASMR Stories"
)

private val STORY_DURATIONS = listOf("Short (1-2 min)", "Medium (3-5 min)", "Long (8-10 min)")
private val SCENE_COUNTS = listOf("3", "5", "7", "10")
private val CHAR_COUNTS = listOf("1", "2", "3", "4", "5")
private val STORYBOARD_STYLES = listOf("Cinematic", "Anime", "3D Pixar Style", "Ghibli", "Realistic", "Dark Fantasy")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryGeneratorScreen(
    studioViewModel: StudioViewModel,
    characters: List<CharacterEntity>,
    appLanguage: AppLanguage,
    onConvertStoryToScenes: (String) -> Unit,
    onSaveProject: (title: String, type: String, summary: String, content: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val state by studioViewModel.storyState.collectAsStateWithLifecycle()

    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(STORY_CATEGORIES.first()) }
    var genre by rememberSaveable { mutableStateOf("Epic Drama") }
    var duration by rememberSaveable { mutableStateOf(STORY_DURATIONS[1]) }
    var sceneCountStr by rememberSaveable { mutableStateOf("5") }
    var charCountStr by rememberSaveable { mutableStateOf("2") }
    var storyLang by rememberSaveable { mutableStateOf(appLanguage) }
    var includeDialogue by rememberSaveable { mutableStateOf(true) }
    var premise by rememberSaveable { mutableStateOf("") }
    var selectedChar by rememberSaveable { mutableStateOf("None") }

    val charContext = characters.firstOrNull { it.name == selectedChar }?.let {
        "Name: ${it.name}, Age: ${it.ageRange}, Appearance: ${it.appearance}, Hair: ${it.hairstyle}, Outfit: ${it.clothing}, Personality: ${it.personality}"
    }.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
            SectionHeader(
                title = strings.navStories,
                subtitle = "Generate multi-scene stories with consistent characters in English & Hindi",
                icon = Icons.Rounded.AutoStories
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Story Title (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Story Category", STORY_CATEGORIES, category) { category = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow(
                    "Story Language",
                    AppLanguage.entries.map { it.displayName },
                    storyLang.displayName
                ) { chosen ->
                    storyLang = AppLanguage.entries.first { it.displayName == chosen }
                }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Duration", STORY_DURATIONS, duration) { duration = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Number of Scenes", SCENE_COUNTS, sceneCountStr) { sceneCountStr = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Number of Characters", CHAR_COUNTS, charCountStr) { charCountStr = it }

                if (characters.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    ChipSelectorRow(
                        "Featured Saved Character",
                        listOf("None") + characters.map { it.name },
                        selectedChar
                    ) { selectedChar = it }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Sub-Genre / Tone") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (includeDialogue) "Dialogue Mode: With Character Dialogue" else "Dialogue Mode: Narration Only (No Dialogue)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(checked = includeDialogue, onCheckedChange = { includeDialogue = it })
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = premise,
                    onValueChange = { premise = it },
                    label = { Text("Story Premise / Plot Idea") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_premise_input")
                )
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = "Generate Story",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = {
                        studioViewModel.generateStory(
                            title = title,
                            category = category,
                            genre = genre,
                            duration = duration,
                            sceneCount = sceneCountStr.toIntOrNull() ?: 5,
                            characterCount = charCountStr.toIntOrNull() ?: 2,
                            includeDialogue = includeDialogue,
                            characterContext = charContext,
                            premise = premise,
                            language = storyLang,
                            loadingLabel = strings.loadingThinking
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "generate_story_button"
                )
            }

            Spacer(Modifier.height(16.dp))
            when (val s = state) {
                is TextAiState.Idle -> Unit
                is TextAiState.Loading -> TagwatLoadingCard(message = s.label)
                is TextAiState.Streaming -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Writing Story...", style = MaterialTheme.typography.titleMedium, color = TagwatCyan)
                        Spacer(Modifier.height(8.dp))
                        Text(s.text, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                is TextAiState.Error -> TagwatErrorCard(message = s.message)
                is TextAiState.Success -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = title.ifBlank { "$category Story" },
                            style = MaterialTheme.typography.titleLarge,
                            color = TagwatCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(s.text, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GradientButton(
                                text = "Convert Story to Video Scenes",
                                icon = Icons.Rounded.MovieCreation,
                                onClick = { onConvertStoryToScenes(s.text) },
                                testTag = "convert_story_scenes_button"
                            )
                            Button(onClick = {
                                clipboard.setText(AnnotatedString(s.text))
                                onShowMessage(strings.copiedToast)
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.copy)
                            }
                            OutlinedButton(onClick = {
                                onSaveProject(
                                    title.ifBlank { "$category Story" },
                                    ProjectType.STORY.label,
                                    s.text.take(160),
                                    s.text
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SceneBuilderScreen(
    studioViewModel: StudioViewModel,
    language: AppLanguage,
    onSendToImageStudio: (String) -> Unit,
    onSendToVideoStudio: (String) -> Unit,
    onSaveProject: (title: String, type: String, summary: String, content: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val state by studioViewModel.sceneBuilderState.collectAsStateWithLifecycle()
    val sourceStory by studioViewModel.sceneSourceStory.collectAsStateWithLifecycle()

    var storyInput by rememberSaveable { mutableStateOf("") }
    var sceneCountStr by rememberSaveable { mutableStateOf("5") }
    var visualStyle by rememberSaveable { mutableStateOf(STORYBOARD_STYLES.first()) }
    var editingSceneNumber by remember { mutableIntStateOf(-1) }

    LaunchedEffect(sourceStory) {
        if (sourceStory.isNotBlank() && storyInput.isBlank()) {
            storyInput = sourceStory
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 940.dp).fillMaxWidth()) {
            SectionHeader(
                title = "Story-to-Video Scene Builder",
                subtitle = "Break any story into consistent video scenes with image, video, camera & SFX prompts",
                icon = Icons.Rounded.MovieCreation
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                ChipSelectorRow("Visual Style", STORYBOARD_STYLES, visualStyle) { visualStyle = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Scene Count", SCENE_COUNTS, sceneCountStr) { sceneCountStr = it }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = storyInput,
                    onValueChange = { storyInput = it },
                    label = { Text("Story text to convert into video scenes") },
                    minLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scene_builder_story_input")
                )
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = "Build Consistent Video Scenes",
                    icon = Icons.Rounded.MovieCreation,
                    onClick = {
                        studioViewModel.buildScenesFromStory(
                            storyText = storyInput,
                            sceneCount = sceneCountStr.toIntOrNull() ?: 5,
                            visualStyle = visualStyle,
                            language = language
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "build_scenes_button"
                )
            }

            Spacer(Modifier.height(16.dp))
            when (val s = state) {
                is SceneBuilderState.Idle -> Unit
                is SceneBuilderState.Loading -> TagwatLoadingCard(message = "Breaking story into consistent scenes...")
                is SceneBuilderState.Error -> TagwatErrorCard(message = s.message)
                is SceneBuilderState.Success -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${s.scenes.size} Production Scenes Ready",
                            style = MaterialTheme.typography.titleLarge,
                            color = TagwatCyan,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(onClick = {
                            val combined = s.scenes.joinToString("\n\n---\n\n") { sc ->
                                "Scene ${sc.sceneNumber}: ${sc.sceneTitle}\n${sc.sceneDescription}\nImage Prompt: ${sc.imagePrompt}\nVideo Prompt: ${sc.videoPrompt}\nCamera: ${sc.cameraAngle} / ${sc.cameraMovement}\nLighting: ${sc.lighting}\nSFX: ${sc.soundEffects}"
                            }
                            onSaveProject(
                                "Storyboard (${s.scenes.size} Scenes)",
                                ProjectType.STORYBOARD.label,
                                s.scenes.firstOrNull()?.sceneTitle.orEmpty(),
                                combined
                            )
                        }) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save All Scenes")
                        }
                    }

                    s.scenes.forEach { scene ->
                        val isEditing = editingSceneNumber == scene.sceneNumber
                        SceneCard(
                            scene = scene,
                            isEditing = isEditing,
                            onToggleEdit = {
                                editingSceneNumber = if (isEditing) -1 else scene.sceneNumber
                            },
                            onSaveEdit = { updated ->
                                studioViewModel.updateSceneItem(updated)
                                editingSceneNumber = -1
                            },
                            onCopyPrompt = { text ->
                                clipboard.setText(AnnotatedString(text))
                                onShowMessage(strings.copiedToast)
                            },
                            onSendToImages = onSendToImageStudio,
                            onSendToVideo = onSendToVideoStudio
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SceneCard(
    scene: VideoSceneItem,
    isEditing: Boolean,
    onToggleEdit: () -> Unit,
    onSaveEdit: (VideoSceneItem) -> Unit,
    onCopyPrompt: (String) -> Unit,
    onSendToImages: (String) -> Unit,
    onSendToVideo: (String) -> Unit
) {
    var title by remember(scene) { mutableStateOf(scene.sceneTitle) }
    var desc by remember(scene) { mutableStateOf(scene.sceneDescription) }
    var imgPrompt by remember(scene) { mutableStateOf(scene.imagePrompt) }
    var vidPrompt by remember(scene) { mutableStateOf(scene.videoPrompt) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Scene ${scene.sceneNumber}: ${scene.sceneTitle}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TagwatCyan,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = onToggleEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isEditing) "Cancel" else "Edit")
            }
        }

        if (isEditing) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Scene Title") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = imgPrompt, onValueChange = { imgPrompt = it }, label = { Text("Image Prompt") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = vidPrompt, onValueChange = { vidPrompt = it }, label = { Text("Video Prompt") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                onSaveEdit(scene.copy(sceneTitle = title, sceneDescription = desc, imagePrompt = imgPrompt, videoPrompt = vidPrompt))
            }) {
                Text("Save Scene Changes")
            }
        } else {
            Spacer(Modifier.height(6.dp))
            Text(scene.sceneDescription, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            SceneMeta("Character Actions", scene.characterActions)
            SceneMeta("Camera Angle & Move", "${scene.cameraAngle} • ${scene.cameraMovement}")
            SceneMeta("Environment & Lighting", "${scene.environment} • ${scene.lighting}")
            SceneMeta("Sound Effects", scene.soundEffects)
            SceneMeta("Image Prompt", scene.imagePrompt)
            SceneMeta("Video Prompt", scene.videoPrompt)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onCopyPrompt(scene.videoPrompt) }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy Video Prompt")
                }
                OutlinedButton(onClick = { onSendToImages(scene.imagePrompt) }) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Render Keyframe")
                }
                OutlinedButton(onClick = { onSendToVideo(scene.videoPrompt) }) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Send to Video")
                }
            }
        }
    }
}

@Composable
private fun SceneMeta(label: String, value: String) {
    if (value.isBlank()) return
    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TagwatPurple)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
