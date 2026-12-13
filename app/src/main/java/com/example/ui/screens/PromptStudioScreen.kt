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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.ui.viewmodel.PromptStudioState
import com.example.ui.viewmodel.StudioViewModel

private val PROMPT_CATEGORIES = listOf(
    "AI Videos", "AI Images", "Anime", "Ghibli-inspired Scenes", "Cinematic Scenes",
    "3D Animation", "Realistic Photography", "Fantasy Worlds", "Character Design",
    "Background Design", "Product Photography", "YouTube Thumbnails",
    "Advertisements", "Game Environments", "Social Media Content"
)

private val PROMPT_LENGTHS = listOf("Short", "Medium", "Detailed")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PromptStudioScreen(
    studioViewModel: StudioViewModel,
    characters: List<CharacterEntity>,
    language: AppLanguage,
    onSavePrompt: (title: String, category: String, prompt: String, negative: String) -> Unit,
    onSaveProject: (title: String, type: String, summary: String, content: String) -> Unit,
    onSendToImages: (String) -> Unit,
    onSendToVideo: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val state by studioViewModel.promptState.collectAsStateWithLifecycle()

    var idea by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(PROMPT_CATEGORIES.first()) }
    var lengthMode by rememberSaveable { mutableStateOf("Detailed") }
    var selectedCharacterName by rememberSaveable { mutableStateOf("None") }
    var isEditingMaster by rememberSaveable { mutableStateOf(false) }
    var editableMasterText by rememberSaveable { mutableStateOf("") }

    val selectedCharContext = characters.firstOrNull { it.name == selectedCharacterName }?.let {
        "Character ${it.name}: ${it.appearance}, hair: ${it.hairstyle}, outfit: ${it.clothing}, accessories: ${it.accessories}. ${it.referencePrompt}"
    }.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
            SectionHeader(
                title = strings.navPrompts,
                subtitle = "13-component structured prompt engineer powered by Gemini AI",
                icon = Icons.Rounded.AutoAwesome
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                ChipSelectorRow(
                    label = "Category",
                    options = PROMPT_CATEGORIES,
                    selected = category,
                    onSelected = { category = it }
                )
                Spacer(Modifier.height(12.dp))
                ChipSelectorRow(
                    label = "Prompt Detail Level",
                    options = PROMPT_LENGTHS,
                    selected = lengthMode,
                    onSelected = { lengthMode = it }
                )
                if (characters.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    ChipSelectorRow(
                        label = "Inject Saved Character",
                        options = listOf("None") + characters.map { it.name },
                        selected = selectedCharacterName,
                        onSelected = { selectedCharacterName = it }
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = idea,
                    onValueChange = { idea = it },
                    label = { Text("Describe your scene, subject, or concept") },
                    placeholder = { Text("e.g., A lone cyberpunk samurai standing under neon rain in Tokyo") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prompt_idea_input")
                )
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GradientButton(
                        text = "Generate Prompt",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            isEditingMaster = false
                            studioViewModel.generatePrompt(idea, category, lengthMode, selectedCharContext, language)
                        },
                        testTag = "generate_prompt_button"
                    )
                    OutlinedButton(
                        onClick = {
                            val currentText = (state as? PromptStudioState.Success)?.result?.masterPrompt ?: idea
                            isEditingMaster = false
                            studioViewModel.enhancePrompt(currentText, category, language)
                        },
                        modifier = Modifier.testTag("enhance_prompt_button")
                    ) {
                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.enhance)
                    }
                    OutlinedButton(
                        onClick = {
                            idea = ""
                            editableMasterText = ""
                            isEditingMaster = false
                            studioViewModel.clearPrompt()
                        },
                        modifier = Modifier.testTag("clear_prompt_button")
                    ) {
                        Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.clear)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            when (val s = state) {
                is PromptStudioState.Idle -> Unit
                is PromptStudioState.Loading -> {
                    TagwatLoadingCard(message = strings.loadingPrompt)
                }
                is PromptStudioState.Error -> {
                    TagwatErrorCard(
                        message = s.message,
                        onRetry = {
                            studioViewModel.generatePrompt(idea, category, lengthMode, selectedCharContext, language)
                        }
                    )
                }
                is PromptStudioState.Success -> {
                    val res = s.result
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Master Ready-to-Use Prompt",
                                style = MaterialTheme.typography.titleLarge,
                                color = TagwatCyan,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = {
                                    if (isEditingMaster) {
                                        studioViewModel.updateEditedMasterPrompt(editableMasterText)
                                        isEditingMaster = false
                                    } else {
                                        editableMasterText = res.masterPrompt
                                        isEditingMaster = true
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEditingMaster) "Done" else "Edit Prompt")
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        if (isEditingMaster) {
                            OutlinedTextField(
                                value = editableMasterText,
                                onValueChange = { editableMasterText = it },
                                minLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = res.masterPrompt,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (res.negativePrompt.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Negative Prompt",
                                style = MaterialTheme.typography.labelLarge,
                                color = TagwatPurple
                            )
                            Text(
                                text = res.negativePrompt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(res.masterPrompt))
                                    onShowMessage(strings.copiedToast)
                                },
                                modifier = Modifier.testTag("copy_prompt_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Prompt")
                            }
                            OutlinedButton(
                                onClick = {
                                    isEditingMaster = false
                                    studioViewModel.generatePrompt(idea, category, lengthMode, selectedCharContext, language)
                                }
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Regenerate")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSavePrompt(
                                        idea.take(48).ifBlank { "$category Prompt" },
                                        category,
                                        res.masterPrompt,
                                        res.negativePrompt
                                    )
                                    onSaveProject(
                                        idea.take(48).ifBlank { "$category Prompt" },
                                        ProjectType.PROMPT.label,
                                        res.masterPrompt.take(160),
                                        res.masterPrompt
                                    )
                                },
                                modifier = Modifier.testTag("save_prompt_button")
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Prompt")
                            }
                            OutlinedButton(onClick = { onSendToImages(res.masterPrompt) }) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Create Image")
                            }
                            OutlinedButton(onClick = { onSendToVideo(res.masterPrompt) }) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Create Video")
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "13-Layer Prompt Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        PromptField("1. Main Subject", res.mainSubject)
                        PromptField("2. Character Appearance", res.characterAppearance)
                        PromptField("3. Environment", res.environment)
                        PromptField("4. Background", res.background)
                        PromptField("5. Camera Angle", res.cameraAngle)
                        PromptField("6. Camera Movement", res.cameraMovement)
                        PromptField("7. Lighting", res.lighting)
                        PromptField("8. Visual Style", res.visualStyle)
                        PromptField("9. Atmosphere", res.atmosphere)
                        PromptField("10. Actions", res.actions)
                        PromptField("11. Composition", res.composition)
                        PromptField("12. Quality Instructions", res.qualityInstructions)
                        PromptField("13. Negative Prompt", res.negativePrompt)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PromptField(label: String, value: String) {
    if (value.isBlank()) return
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TagwatCyan
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
