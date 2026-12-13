package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Tune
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
import com.example.data.local.ProjectType
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagwatErrorCard
import com.example.ui.components.TagwatLoadingCard
import com.example.ui.theme.TagwatCyan
import com.example.ui.theme.TagwatPurple
import com.example.ui.viewmodel.EditingAssistantState
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.TextAiState

private val EDITING_PLATFORMS = listOf("YouTube", "YouTube Shorts", "Instagram Reels", "Cinematic Film", "Commercial Ad")
private val EDITING_VIBES = listOf("High-Energy Viral", "Moody Cyberpunk", "Warm Documentary", "Fast Anime AMV", "Luxury Minimal")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditingAssistantScreen(
    studioViewModel: StudioViewModel,
    language: AppLanguage,
    onSaveProject: (title: String, type: String, summary: String, content: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val state by studioViewModel.editingState.collectAsStateWithLifecycle()

    var concept by rememberSaveable { mutableStateOf("") }
    var duration by rememberSaveable { mutableStateOf("60 seconds") }
    var platform by rememberSaveable { mutableStateOf(EDITING_PLATFORMS.first()) }
    var vibe by rememberSaveable { mutableStateOf(EDITING_VIBES.first()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
            SectionHeader(
                title = strings.navEditing,
                subtitle = "Transitions, VFX, camera effects, timing, music, SFX, subtitles & color grading",
                icon = Icons.Rounded.Tune
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                ChipSelectorRow("Platform", EDITING_PLATFORMS, platform) { platform = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Editing Vibe", EDITING_VIBES, vibe) { vibe = it }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Video Duration") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = concept,
                    onValueChange = { concept = it },
                    label = { Text("Describe your video footage or story") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("editing_concept_input")
                )
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = "Generate Editing Blueprint",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = { studioViewModel.generateEditingPlan(concept, duration, platform, vibe, language) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "generate_editing_button"
                )
            }

            Spacer(Modifier.height(16.dp))
            when (val s = state) {
                is EditingAssistantState.Idle -> Unit
                is EditingAssistantState.Loading -> TagwatLoadingCard(message = strings.loadingThinking)
                is EditingAssistantState.Error -> TagwatErrorCard(message = s.message)
                is EditingAssistantState.Success -> {
                    val plan = s.plan
                    val combined = """
                        Transitions: ${plan.transitionSuggestions}
                        Cinematic Effects: ${plan.cinematicEffects}
                        Camera Effects: ${plan.cameraEffects}
                        Scene Timing: ${plan.sceneTiming}
                        Music: ${plan.musicSuggestions}
                        Sound Effects: ${plan.soundEffects}
                        Captions & Subtitles: ${plan.captionsAndSubtitles}
                        Color Grading: ${plan.colorGrading}
                        Editing Instructions: ${plan.editingInstructions}
                    """.trimIndent()

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Post-Production Blueprint", style = MaterialTheme.typography.titleLarge, color = TagwatCyan, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        EditingBlock("Transition Suggestions", plan.transitionSuggestions)
                        EditingBlock("Cinematic Effects", plan.cinematicEffects)
                        EditingBlock("Camera Effects", plan.cameraEffects)
                        EditingBlock("Scene Timing & Pacing", plan.sceneTiming)
                        EditingBlock("Music Suggestions", plan.musicSuggestions)
                        EditingBlock("Sound Effects (SFX)", plan.soundEffects)
                        EditingBlock("Captions & Timed Subtitles", plan.captionsAndSubtitles)
                        EditingBlock("Color Grading & LUTs", plan.colorGrading)
                        EditingBlock("Step-by-Step Editing Instructions", plan.editingInstructions)

                        Spacer(Modifier.height(12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                clipboard.setText(AnnotatedString(combined))
                                onShowMessage(strings.copiedToast)
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.copy)
                            }
                            OutlinedButton(onClick = {
                                onSaveProject(
                                    concept.take(48).ifBlank { "$platform Edit Plan" },
                                    ProjectType.EDITING.label,
                                    plan.transitionSuggestions.take(160),
                                    combined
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

@Composable
private fun EditingBlock(title: String, body: String) {
    if (body.isBlank()) return
    Column(modifier = Modifier.padding(vertical = 5.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = TagwatPurple)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}

private val YOUTUBE_TOOLS = listOf(
    "Video Titles", "Video Descriptions", "Tags", "Hashtags", "Thumbnail Prompts",
    "Channel Descriptions", "Video Ideas", "Shorts Scripts", "SEO Suggestions", "Content Calendars"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubeStudioScreen(
    studioViewModel: StudioViewModel,
    language: AppLanguage,
    onSendToImageStudio: (String) -> Unit,
    onSaveProject: (title: String, type: String, summary: String, content: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val state by studioViewModel.youtubeState.collectAsStateWithLifecycle()

    var toolType by rememberSaveable { mutableStateOf(YOUTUBE_TOOLS.first()) }
    var topic by rememberSaveable { mutableStateOf("") }
    var niche by rememberSaveable { mutableStateOf("AI & Tech Storytelling") }
    var audience by rememberSaveable { mutableStateOf("Creators & Gen-Z Tech Audience") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
            SectionHeader(
                title = strings.navYouTube,
                subtitle = "Viral titles, SEO descriptions, tags, thumbnails, Shorts scripts & content calendars",
                icon = Icons.Rounded.PlayCircle
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                ChipSelectorRow("YouTube Tool", YOUTUBE_TOOLS, toolType) { toolType = it }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Video or Channel Topic") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("youtube_topic_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = niche, onValueChange = { niche = it }, label = { Text("Channel Niche") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = audience, onValueChange = { audience = it }, label = { Text("Target Audience") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = "Generate $toolType",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = {
                        studioViewModel.generateYouTubeContent(toolType, topic, niche, audience, language, strings.loadingThinking)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "generate_youtube_button"
                )
            }

            Spacer(Modifier.height(16.dp))
            when (val s = state) {
                is TextAiState.Idle -> Unit
                is TextAiState.Loading -> TagwatLoadingCard(message = s.label)
                is TextAiState.Streaming -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Generating $toolType...", style = MaterialTheme.typography.titleMedium, color = TagwatCyan)
                        Spacer(Modifier.height(8.dp))
                        Text(s.text, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                is TextAiState.Error -> TagwatErrorCard(message = s.message)
                is TextAiState.Success -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(toolType, style = MaterialTheme.typography.titleLarge, color = TagwatCyan, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(s.text, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                clipboard.setText(AnnotatedString(s.text))
                                onShowMessage(strings.copiedToast)
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.copy)
                            }
                            if (toolType == "Thumbnail Prompts") {
                                OutlinedButton(onClick = { onSendToImageStudio(s.text.take(500)) }) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Generate Thumbnail")
                                }
                            }
                            OutlinedButton(onClick = {
                                onSaveProject(
                                    topic.take(48).ifBlank { toolType },
                                    ProjectType.YOUTUBE.label,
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
