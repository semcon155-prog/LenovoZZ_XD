package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.rememberAsyncImagePainter
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.FolderEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectType
import com.example.data.local.SavedPromptEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.TagwatCyan
import com.example.ui.theme.TagwatPurple
import com.example.ui.theme.TagwatWarning
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectsScreen(
    projects: List<ProjectEntity>,
    folders: List<FolderEntity>,
    onCreateProject: (title: String, type: String, content: String, folderId: String?) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onMoveToFolder: (String, String?) -> Unit,
    onDeleteProject: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onReopenInStudio: (ProjectEntity) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var renamingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var viewingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var movingProject by remember { mutableStateOf<ProjectEntity?>(null) }

    val filtered = projects.filter { p ->
        val matchesFolder = selectedFolderId == null || p.folderId == selectedFolderId
        val matchesQuery = searchQuery.isBlank() ||
            p.title.contains(searchQuery, ignoreCase = true) ||
            p.type.contains(searchQuery, ignoreCase = true) ||
            p.content.contains(searchQuery, ignoreCase = true)
        matchesFolder && matchesQuery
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
                title = strings.navProjects,
                subtitle = "Private, user-isolated library of your prompts, images, videos, stories & scripts",
                icon = Icons.Rounded.FolderSpecial
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search projects...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showCreateProjectDialog = true }, modifier = Modifier.testTag("new_project_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Project")
                    }
                    OutlinedButton(onClick = { showCreateFolderDialog = true }, modifier = Modifier.testTag("new_folder_button")) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Folder")
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedFolderId == null,
                        onClick = { selectedFolderId = null },
                        label = { Text("All (${projects.size})") }
                    )
                    folders.forEach { folder ->
                        FilterChip(
                            selected = selectedFolderId == folder.id,
                            onClick = { selectedFolderId = folder.id },
                            label = { Text(folder.name) },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        if (selectedFolderId == folder.id) selectedFolderId = null
                                        onDeleteFolder(folder.id)
                                    },
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete folder", modifier = Modifier.size(14.dp))
                                }
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            if (filtered.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No projects yet in this view. Create content in any studio and tap 'Save Project', or create one above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                filtered.forEach { project ->
                    GlassCard(
                        onClick = { viewingProject = project },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(project.type.uppercase(), style = MaterialTheme.typography.labelMedium, color = TagwatCyan)
                                Text(project.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Row {
                                IconButton(onClick = { renamingProject = project }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename project")
                                }
                                IconButton(onClick = { movingProject = project }) {
                                    Icon(Icons.Rounded.DriveFileMove, contentDescription = "Move to folder")
                                }
                                IconButton(onClick = { onDeleteProject(project.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        if (project.summary.isNotBlank()) {
                            Text(
                                text = project.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        val mediaPath = project.mediaPath
                        if (!mediaPath.isNullOrBlank() && mediaPath.endsWith(".png") && File(mediaPath).exists()) {
                            Spacer(Modifier.height(8.dp))
                            Image(
                                painter = rememberAsyncImagePainter(File(mediaPath)),
                                contentDescription = project.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewingProject = project }) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open")
                            }
                            OutlinedButton(onClick = { onReopenInStudio(project) }) {
                                Text("Reopen in Studio")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCreateFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create Folder") },
            text = {
                OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text("Folder Name") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    if (folderName.isNotBlank()) {
                        onCreateFolder(folderName)
                        showCreateFolderDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateFolderDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showCreateProjectDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateProjectDialog = false },
            title = { Text("Create Project Note") },
            text = {
                Column {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Notes / Idea") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onCreateProject(title, ProjectType.PROMPT.label, content, selectedFolderId)
                        showCreateProjectDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showCreateProjectDialog = false }) { Text(strings.cancel) } }
        )
    }

    renamingProject?.let { proj ->
        var newTitle by remember(proj) { mutableStateOf(proj.title) }
        AlertDialog(
            onDismissRequest = { renamingProject = null },
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("New Title") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    onRenameProject(proj.id, newTitle)
                    renamingProject = null
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { renamingProject = null }) { Text(strings.cancel) } }
        )
    }

    movingProject?.let { proj ->
        AlertDialog(
            onDismissRequest = { movingProject = null },
            title = { Text("Move to Folder") },
            text = {
                Column {
                    TextButton(onClick = {
                        onMoveToFolder(proj.id, null)
                        movingProject = null
                    }) { Text("No Folder (Root)") }
                    folders.forEach { f ->
                        TextButton(onClick = {
                            onMoveToFolder(proj.id, f.id)
                            movingProject = null
                        }) { Text(f.name) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { movingProject = null }) { Text(strings.cancel) } }
        )
    }

    viewingProject?.let { proj ->
        AlertDialog(
            onDismissRequest = { viewingProject = null },
            title = { Text(proj.title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(proj.type, style = MaterialTheme.typography.labelMedium, color = TagwatCyan)
                    Spacer(Modifier.height(8.dp))
                    val mediaPath = proj.mediaPath
                    if (!mediaPath.isNullOrBlank() && File(mediaPath).exists()) {
                        if (mediaPath.endsWith(".mp4")) {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        setMediaController(MediaController(ctx).apply { setAnchorView(this) })
                                        setVideoURI(Uri.fromFile(File(mediaPath)))
                                        start()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(200.dp)
                            )
                        } else {
                            Image(
                                painter = rememberAsyncImagePainter(File(mediaPath)),
                                contentDescription = proj.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().height(200.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(proj.content, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(AnnotatedString(proj.content))
                    onShowMessage(strings.copiedToast)
                }) { Text(strings.copy) }
            },
            dismissButton = { TextButton(onClick = { viewingProject = null }) { Text("Close") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedPromptsScreen(
    prompts: List<SavedPromptEntity>,
    onSavePrompt: (id: String, title: String, category: String, promptText: String, negativePrompt: String) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onDeletePrompt: (String) -> Unit,
    onSendToImages: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var editingPrompt by remember { mutableStateOf<SavedPromptEntity?>(null) }

    val categories = listOf("All") + prompts.map { it.category }.distinct()
    val filtered = prompts.filter { p ->
        val matchesFav = !favoritesOnly || p.isFavorite
        val matchesCat = selectedCategory == "All" || p.category == selectedCategory
        val matchesQuery = searchQuery.isBlank() ||
            p.title.contains(searchQuery, ignoreCase = true) ||
            p.promptText.contains(searchQuery, ignoreCase = true) ||
            p.category.contains(searchQuery, ignoreCase = true)
        matchesFav && matchesCat && matchesQuery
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
                title = strings.navSavedPrompts,
                subtitle = "Search, favorite, edit, copy, and reuse your best AI prompts",
                icon = Icons.Rounded.Bookmark
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search saved prompts...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = { Text("Favorites Only") },
                        leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            if (filtered.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No saved prompts match your filter yet. Generate and save a prompt in AI Prompts!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                filtered.forEach { item ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.category.uppercase(), style = MaterialTheme.typography.labelMedium, color = TagwatPurple)
                                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Row {
                                IconButton(onClick = { onToggleFavorite(item.id, !item.isFavorite) }) {
                                    Icon(
                                        imageVector = if (item.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = "Favorite",
                                        tint = if (item.isFavorite) TagwatWarning else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editingPrompt = item }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit prompt")
                                }
                                IconButton(onClick = { onDeletePrompt(item.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete prompt", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(item.promptText, style = MaterialTheme.typography.bodyMedium)
                        if (item.negativePrompt.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Negative: ${item.negativePrompt}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                clipboard.setText(AnnotatedString(item.promptText))
                                onShowMessage(strings.copiedToast)
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.copy)
                            }
                            OutlinedButton(onClick = { onSendToImages(item.promptText) }) {
                                Text("Generate Image")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    editingPrompt?.let { p ->
        var editTitle by remember(p) { mutableStateOf(p.title) }
        var editText by remember(p) { mutableStateOf(p.promptText) }
        var editNeg by remember(p) { mutableStateOf(p.negativePrompt) }
        AlertDialog(
            onDismissRequest = { editingPrompt = null },
            title = { Text("Edit Saved Prompt") },
            text = {
                Column {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("Title") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = editText, onValueChange = { editText = it }, label = { Text("Prompt") }, minLines = 3)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = editNeg, onValueChange = { editNeg = it }, label = { Text("Negative Prompt") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSavePrompt(p.id, editTitle, p.category, editText, editNeg)
                    editingPrompt = null
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { editingPrompt = null }) { Text(strings.cancel) } }
        )
    }
}
