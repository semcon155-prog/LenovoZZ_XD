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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.TextAiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterCreatorScreen(
    studioViewModel: StudioViewModel,
    characters: List<CharacterEntity>,
    language: AppLanguage,
    onSaveCharacter: (
        name: String, ageRange: String, hairstyle: String, clothing: String,
        appearance: String, personality: String, expressions: String,
        bodyPosture: String, accessories: String, referencePrompt: String
    ) -> Unit,
    onDeleteCharacter: (String) -> Unit,
    onSendToImageStudio: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val promptState by studioViewModel.characterPromptState.collectAsStateWithLifecycle()

    var name by rememberSaveable { mutableStateOf("") }
    var ageRange by rememberSaveable { mutableStateOf("Young Adult (22-26)") }
    var hairstyle by rememberSaveable { mutableStateOf("") }
    var clothing by rememberSaveable { mutableStateOf("") }
    var appearance by rememberSaveable { mutableStateOf("") }
    var personality by rememberSaveable { mutableStateOf("") }
    var expressions by rememberSaveable { mutableStateOf("") }
    var bodyPosture by rememberSaveable { mutableStateOf("") }
    var accessories by rememberSaveable { mutableStateOf("") }
    var referencePrompt by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
            SectionHeader(
                title = strings.navCharacters,
                subtitle = "Create reusable, visually consistent characters for stories, scripts & videos",
                icon = Icons.Rounded.Face
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Character Name *") }, modifier = Modifier.fillMaxWidth().testTag("char_name_input"))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = ageRange, onValueChange = { ageRange = it }, label = { Text("Age Range") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = hairstyle, onValueChange = { hairstyle = it }, label = { Text("Hairstyle & Color") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = clothing, onValueChange = { clothing = it }, label = { Text("Clothing / Outfit") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = appearance, onValueChange = { appearance = it }, label = { Text("Physical Appearance & Face") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = personality, onValueChange = { personality = it }, label = { Text("Personality Traits") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = expressions, onValueChange = { expressions = it }, label = { Text("Signature Expressions") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = bodyPosture, onValueChange = { bodyPosture = it }, label = { Text("Body Posture & Stance") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = accessories, onValueChange = { accessories = it }, label = { Text("Accessories & Props") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = referencePrompt,
                    onValueChange = { referencePrompt = it },
                    label = { Text("Character Reference Prompt") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GradientButton(
                        text = "AI Generate Reference Prompt",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            studioViewModel.generateCharacterReferencePrompt(
                                name, ageRange, hairstyle, clothing, appearance,
                                personality, expressions, bodyPosture, accessories,
                                language, strings.loadingPrompt
                            ) { generated ->
                                referencePrompt = generated
                            }
                        },
                        testTag = "generate_char_prompt_button"
                    )
                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                onShowMessage("Please enter a character name.")
                            } else {
                                onSaveCharacter(
                                    name, ageRange, hairstyle, clothing, appearance,
                                    personality, expressions, bodyPosture, accessories,
                                    referencePrompt.ifBlank {
                                        "$name ($ageRange), $appearance, $hairstyle, wearing $clothing, $accessories, $expressions, $bodyPosture"
                                    }
                                )
                            }
                        },
                        modifier = Modifier.testTag("save_character_button")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Character")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            when (val ps = promptState) {
                is TextAiState.Loading -> TagwatLoadingCard(message = ps.label)
                is TextAiState.Error -> TagwatErrorCard(message = ps.message)
                else -> Unit
            }

            if (characters.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Saved Character Roster (${characters.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = TagwatCyan,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                characters.forEach { ch ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ch.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(ch.ageRange, style = MaterialTheme.typography.labelMedium, color = TagwatCyan)
                            }
                            IconButton(onClick = { onDeleteCharacter(ch.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete ${ch.name}", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (ch.referencePrompt.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(ch.referencePrompt, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                clipboard.setText(AnnotatedString(ch.referencePrompt))
                                onShowMessage(strings.copiedToast)
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.copy)
                            }
                            OutlinedButton(onClick = { onSendToImageStudio(ch.referencePrompt) }) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Render Portrait")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private val SCRIPT_FORMATS = listOf(
    "YouTube Videos", "Short Films", "Animated Films", "Reels", "Shorts",
    "Advertisements", "Movie Scenes", "Educational Videos", "Documentary Videos"
)
private val SCRIPT_TONES = listOf("Cinematic", "Energetic & Hooky", "Emotional", "Humorous", "Suspenseful", "Informative")
private val SCRIPT_DURATIONS = listOf("30 seconds", "60 seconds", "3 minutes", "8 minutes", "15 minutes")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScriptWriterScreen(
    studioViewModel: StudioViewModel,
    characters: List<CharacterEntity>,
    language: AppLanguage,
    onSaveProject: (title: String, type: String, summary: String, content: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val state by studioViewModel.scriptState.collectAsStateWithLifecycle()

    var format by rememberSaveable { mutableStateOf(SCRIPT_FORMATS.first()) }
    var tone by rememberSaveable { mutableStateOf(SCRIPT_TONES.first()) }
    var duration by rememberSaveable { mutableStateOf(SCRIPT_DURATIONS[2]) }
    var topic by rememberSaveable { mutableStateOf("") }
    var selectedChar by rememberSaveable { mutableStateOf("None") }

    val charContext = characters.firstOrNull { it.name == selectedChar }?.let {
        "Character ${it.name}: ${it.personality}, ${it.appearance}, ${it.referencePrompt}"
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
                title = strings.navScripts,
                subtitle = "Production scripts with scene directions, dialogue, narration & visual cues",
                icon = Icons.Rounded.Description
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                ChipSelectorRow("Script Format", SCRIPT_FORMATS, format) { format = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Tone", SCRIPT_TONES, tone) { tone = it }
                Spacer(Modifier.height(10.dp))
                ChipSelectorRow("Target Duration", SCRIPT_DURATIONS, duration) { duration = it }
                if (characters.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    ChipSelectorRow("Include Character", listOf("None") + characters.map { it.name }, selectedChar) { selectedChar = it }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Script Topic / Storyline") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("script_topic_input")
                )
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = "Generate Script",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = {
                        studioViewModel.generateScript(
                            format, topic, tone, duration, charContext, language, strings.loadingThinking
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "generate_script_button"
                )
            }

            Spacer(Modifier.height(16.dp))
            when (val s = state) {
                is TextAiState.Idle -> Unit
                is TextAiState.Loading -> TagwatLoadingCard(message = s.label)
                is TextAiState.Streaming -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Writing Script...", style = MaterialTheme.typography.titleMedium, color = TagwatCyan)
                        Spacer(Modifier.height(8.dp))
                        Text(s.text, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                is TextAiState.Error -> TagwatErrorCard(message = s.message)
                is TextAiState.Success -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("$format Script", style = MaterialTheme.typography.titleLarge, color = TagwatCyan, fontWeight = FontWeight.Bold)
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
                            OutlinedButton(onClick = {
                                onSaveProject(
                                    topic.take(48).ifBlank { "$format Script" },
                                    ProjectType.SCRIPT.label,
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
