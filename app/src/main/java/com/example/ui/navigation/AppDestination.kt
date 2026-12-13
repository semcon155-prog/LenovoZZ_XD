package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.i18n.AppStrings

enum class AppDestination(val icon: ImageVector) {
    HOME(Icons.Rounded.Home),
    AI_VIDEO(Icons.Rounded.Videocam),
    AI_PROMPTS(Icons.Rounded.AutoAwesome),
    AI_IMAGES(Icons.Rounded.Image),
    AI_STORIES(Icons.Rounded.AutoStories),
    SCENE_BUILDER(Icons.Rounded.MovieCreation),
    CHARACTERS(Icons.Rounded.Face),
    SCRIPT_WRITER(Icons.Rounded.Description),
    EDITING_ASSISTANT(Icons.Rounded.Tune),
    YOUTUBE_STUDIO(Icons.Rounded.PlayCircle),
    MY_PROJECTS(Icons.Rounded.FolderSpecial),
    SAVED_PROMPTS(Icons.Rounded.Bookmark),
    SETTINGS(Icons.Rounded.Settings);

    fun title(strings: AppStrings): String = when (this) {
        HOME -> strings.navHome
        AI_VIDEO -> strings.navVideo
        AI_PROMPTS -> strings.navPrompts
        AI_IMAGES -> strings.navImages
        AI_STORIES -> strings.navStories
        SCENE_BUILDER -> "Scene Builder"
        CHARACTERS -> strings.navCharacters
        SCRIPT_WRITER -> strings.navScripts
        EDITING_ASSISTANT -> strings.navEditing
        YOUTUBE_STUDIO -> strings.navYouTube
        MY_PROJECTS -> strings.navProjects
        SAVED_PROMPTS -> strings.navSavedPrompts
        SETTINGS -> strings.navSettings
    }
}
