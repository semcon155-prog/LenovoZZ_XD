package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.TagwatLogoBadge
import com.example.ui.navigation.AppDestination
import com.example.ui.theme.TagwatBlue
import com.example.ui.theme.TagwatCyan
import com.example.ui.theme.TagwatPurple
import com.example.ui.theme.TagwatSuccess

private data class StudioTile(
    val destination: AppDestination,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    username: String,
    projectCount: Int,
    promptCount: Int,
    characterCount: Int,
    onNavigate: (AppDestination) -> Unit
) {
    val strings = LocalAppStrings.current

    val tiles = listOf(
        StudioTile(AppDestination.AI_VIDEO, strings.navVideo, "Text/Image to Video, Cinema, Reels & Shorts", Icons.Rounded.Videocam, TagwatPurple),
        StudioTile(AppDestination.AI_PROMPTS, strings.navPrompts, "13-layer cinematic & anime prompt engine", Icons.Rounded.AutoAwesome, TagwatCyan),
        StudioTile(AppDestination.AI_IMAGES, strings.navImages, "Nano Banana AI art, thumbnails & posters", Icons.Rounded.Image, TagwatBlue),
        StudioTile(AppDestination.AI_STORIES, strings.navStories, "Multi-scene stories in English & Hindi", Icons.Rounded.AutoStories, Color(0xFFEC4899)),
        StudioTile(AppDestination.SCENE_BUILDER, "Scene Builder", "Convert stories into consistent video scenes", Icons.Rounded.MovieCreation, Color(0xFF14B8A6)),
        StudioTile(AppDestination.CHARACTERS, strings.navCharacters, "Consistent visual & personality sheets", Icons.Rounded.Face, Color(0xFFF59E0B)),
        StudioTile(AppDestination.SCRIPT_WRITER, strings.navScripts, "YouTube, films, ads & documentary scripts", Icons.Rounded.Description, TagwatPurple),
        StudioTile(AppDestination.EDITING_ASSISTANT, strings.navEditing, "Cuts, VFX, LUTs, SFX & timed subtitles", Icons.Rounded.Tune, TagwatCyan),
        StudioTile(AppDestination.YOUTUBE_STUDIO, strings.navYouTube, "Titles, SEO, tags, ideas & content calendar", Icons.Rounded.PlayCircle, Color(0xFFEF4444)),
        StudioTile(AppDestination.MY_PROJECTS, strings.navProjects, "Folders, saved assets & project library", Icons.Rounded.FolderSpecial, TagwatSuccess),
        StudioTile(AppDestination.SAVED_PROMPTS, strings.navSavedPrompts, "Searchable prompt vault & favorites", Icons.Rounded.Bookmark, TagwatBlue),
        StudioTile(AppDestination.SETTINGS, strings.navSettings, "Theme, language, password & account", Icons.Rounded.Settings, Color(0xFF94A3B8))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 1040.dp).fillMaxWidth()) {
            // Hero Banner
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.welcomeBack} $username",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.studioSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "IMAGINE IT. PROMPT IT. CREATE IT.",
                            style = MaterialTheme.typography.labelMedium,
                            color = TagwatCyan
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    TagwatLogoBadge(height = 52.dp)
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatPill(
                        label = strings.quickStatsProjects,
                        value = projectCount.toString(),
                        accent = TagwatPurple,
                        modifier = Modifier.weight(1f)
                    )
                    StatPill(
                        label = strings.quickStatsPrompts,
                        value = promptCount.toString(),
                        accent = TagwatCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatPill(
                        label = strings.quickStatsCharacters,
                        value = characterCount.toString(),
                        accent = TagwatBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Creative Studios",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 3
            ) {
                tiles.forEach { tile ->
                    GlassCard(
                        onClick = { onNavigate(tile.destination) },
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 160.dp)
                            .testTag("dashboard_card_${tile.destination.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(
                                    brush = Brush.linearGradient(
                                        listOf(tile.accent.copy(alpha = 0.28f), tile.accent.copy(alpha = 0.08f))
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .border(1.dp, tile.accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.title,
                                tint = tile.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = tile.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tile.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            minLines = 2,
                            maxLines = 2
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(accent.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
