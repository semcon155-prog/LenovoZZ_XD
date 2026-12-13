package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor
import com.example.data.local.ProjectType
import com.example.data.local.UserEntity
import com.example.ui.components.BrandedSplashScreen
import com.example.ui.components.TagwatAmbientBackground
import com.example.ui.components.TagwatLogoBadge
import com.example.ui.navigation.AppDestination
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CharacterCreatorScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EditingAssistantScreen
import com.example.ui.screens.ImageStudioScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.PromptStudioScreen
import com.example.ui.screens.SavedPromptsScreen
import com.example.ui.screens.SceneBuilderScreen
import com.example.ui.screens.ScriptWriterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoryGeneratorScreen
import com.example.ui.screens.VideoStudioScreen
import com.example.ui.screens.YouTubeStudioScreen
import com.example.ui.theme.AppAppearance
import com.example.ui.theme.TagwatCyan
import com.example.ui.theme.TagwatPurple
import com.example.ui.theme.TagwatTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.SessionState
import com.example.ui.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

@Composable
fun TagwatRootApp(authViewModel: AuthViewModel = viewModel()) {
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val authLoading by authViewModel.authLoading.collectAsStateWithLifecycle()
    val authError by authViewModel.authError.collectAsStateWithLifecycle()

    val activeUser = currentUser ?: (sessionState as? SessionState.Authenticated)?.user
    val appearance = AppAppearance.fromKey(activeUser?.appearanceKey)
    val language = AppLanguage.fromCode(activeUser?.languageCode)
    val strings = stringsFor(language)

    CompositionLocalProvider(LocalAppStrings provides strings) {
        TagwatTheme(appearance = appearance) {
            when (val state = sessionState) {
                is SessionState.Initializing -> {
                    BrandedSplashScreen()
                }
                is SessionState.Unauthenticated -> {
                    AuthScreen(
                        initialShowRegister = state.showRegisterFirst,
                        lastUsername = state.lastUsername,
                        isLoading = authLoading,
                        errorMessage = authError,
                        onRegister = authViewModel::register,
                        onLogin = authViewModel::login,
                        onClearError = authViewModel::clearAuthError
                    )
                }
                is SessionState.Authenticated -> {
                    val user = activeUser ?: state.user
                    androidx.compose.runtime.key(user.id) {
                        val studioViewModel: StudioViewModel = viewModel(key = "studio_${user.id}")
                        AuthenticatedWorkspace(
                            user = user,
                            language = language,
                            appearance = appearance,
                            authViewModel = authViewModel,
                            studioViewModel = studioViewModel
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedWorkspace(
    user: UserEntity,
    language: AppLanguage,
    appearance: AppAppearance,
    authViewModel: AuthViewModel,
    studioViewModel: StudioViewModel
) {
    val strings = LocalAppStrings.current
    val projects by authViewModel.projects.collectAsStateWithLifecycle()
    val folders by authViewModel.folders.collectAsStateWithLifecycle()
    val savedPrompts by authViewModel.savedPrompts.collectAsStateWithLifecycle()
    val characters by authViewModel.characters.collectAsStateWithLifecycle()
    val statusBanner by authViewModel.statusBanner.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            authViewModel.clearBanner()
        }
    }

    BackHandler(enabled = currentDestination != AppDestination.HOME) {
        currentDestination = AppDestination.HOME
    }

    val bottomDestinations = listOf(
        AppDestination.HOME,
        AppDestination.AI_VIDEO,
        AppDestination.AI_PROMPTS,
        AppDestination.AI_IMAGES,
        AppDestination.MY_PROJECTS
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 720.dp

        val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
            TagwatAmbientBackground(modifier = contentModifier) {
                when (currentDestination) {
                    AppDestination.HOME -> DashboardScreen(
                        username = user.username,
                        projectCount = projects.size,
                        promptCount = savedPrompts.size,
                        characterCount = characters.size,
                        onNavigate = { currentDestination = it }
                    )
                    AppDestination.AI_VIDEO -> VideoStudioScreen(
                        userId = user.id,
                        studioViewModel = studioViewModel,
                        language = language,
                        onExportVideo = authViewModel::exportVideoToGallery,
                        onSaveProject = { title, type, summary, content, mediaPath ->
                            authViewModel.saveProject(title, type, summary, content, mediaPath = mediaPath)
                        },
                        onSendToImageStudio = { prompt ->
                            studioViewModel.setImagePrefillPrompt(prompt)
                            currentDestination = AppDestination.AI_IMAGES
                        },
                        onShowMessage = authViewModel::showBanner
                    )
                    AppDestination.AI_PROMPTS -> PromptStudioScreen(
                        studioViewModel = studioViewModel,
                        characters = characters,
                        language = language,
                        onSavePrompt = { title, category, prompt, neg ->
                            authViewModel.savePrompt(title, category, prompt, neg)
                        },
                        onSaveProject = { title, type, summary, content ->
                            authViewModel.saveProject(title, type, summary, content)
                        },
                        onSendToImages = { prompt ->
                            studioViewModel.setImagePrefillPrompt(prompt)
                            currentDestination = AppDestination.AI_IMAGES
                        },
                        onSendToVideo = { prompt ->
                            studioViewModel.setVideoPrefillPrompt(prompt)
                            currentDestination = AppDestination.AI_VIDEO
                        },
                        onShowMessage = authViewModel::showBanner
                    )
                    AppDestination.AI_IMAGES -> ImageStudioScreen(
                        studioViewModel = studioViewModel,
                        onSaveImageInternal = { bmp -> authViewModel.saveImageForUser(bmp) },
                        onExportImage = authViewModel::exportImageToGallery,
                        onSaveProject = { title, type, summary, content, mediaPath ->
                            authViewModel.saveProject(title, type, summary, content, mediaPath = mediaPath)
                        }
                    )
                    AppDestination.AI_STORIES -> StoryGeneratorScreen(
                        studioViewModel = studioViewModel,
                        characters = characters,
                        appLanguage = language,
                        onConvertStoryToScenes = { story ->
                            studioViewModel.setSceneSourceStory(story)
                            currentDestination = AppDestination.SCENE_BUILDER
                        },
                        onSaveProject = { title, type, summary, content ->
                            authViewModel.saveProject(title, type, summary, content)
                        },
                        onShowMessage = authViewModel::showBanner
                    )
                    AppDestination.SCENE_BUILDER -> SceneBuilderScreen(
                        studioViewModel = studioViewModel,
                        language = language,
                        onSendToImageStudio = { prompt ->
                            studioViewModel.setImagePrefillPrompt(prompt)
                            currentDestination = AppDestination.AI_IMAGES
                        },
                        onSendToVideoStudio = { prompt ->
                            studioViewModel.setVideoPrefillPrompt(prompt)
                            currentDestination = AppDestination.AI_VIDEO
                        },
                        onSaveProject = { title, type, summary, content ->
                            authViewModel.saveProject(title, type, summary, content)
                        },
                        onShowMessage = authViewModel::showBanner
                    )
                    AppDestination.CHARACTERS -> CharacterCreatorScreen(
                        studioViewModel = studioViewModel,
                        characters = characters,
                        language = language,
                        onSaveCharacter = { n, a, h, c, ap, p, e, b, ac, rp ->
                            authViewModel.saveCharacter(n, a, h, c, ap, p, e, b, ac, rp)
                        },
                        onDeleteCharacter = authViewModel::deleteCharacter,
                        onSendToImageStudio = { prompt ->
                            studioViewModel.setImagePrefillPrompt(prompt)
                            currentDestination = AppDestination.AI_IMAGES
                        },
                        onShowMessage = authViewModel::showBanner
                    )
                    AppDestination.SCRIPT_WRITER -> ScriptWriterScreen(
                        studioViewModel = studioViewModel,
                        characters = characters,
                        language = language,
                        onSaveProject = { title, type, summary, content ->
                            authViewModel.saveProject(title, type, summary, content)
                        },
                        onShowMessage = authViewModel::showBanner
                    )
                    AppDestination.EDITING_ASSISTANT -> EditingAssistantScreen(
                        studioViewModel = studioViewModel,
                        language = language,
                        onSaveProject = { title, type, summary, content ->
                            authViewModel.saveProject(title, type, summary, content)
                        },
                        onShowMessage = authViewModel::showBanner
                    )
                    AppDestination.YOUTUBE_STUDIO -> YouTubeStudioScreen(
                        studioViewModel = studioViewModel,
                        language = language,
                        onSendToImageStudio = { prompt ->
                            studioViewModel.setImagePrefillPrompt(prompt)
                            currentDestination = AppDestination.AI_IMAGES
                        },
                        onSaveProject = { title, type, summary, content ->
                            authViewModel.saveProject(title, type, summary, content)
                        },
                        onShowMessage = authViewModel::showBanner
                    )
                    AppDestination.MY_PROJECTS -> ProjectsScreen(
                        projects = projects,
                        folders = folders,
                        onCreateProject = { title, type, content, folderId ->
                            authViewModel.saveProject(title, type, content.take(160), content, folderId = folderId)
                        },
                        onRenameProject = authViewModel::renameProject,
                        onMoveToFolder = authViewModel::moveProjectToFolder,
                        onDeleteProject = authViewModel::deleteProject,
                        onCreateFolder = authViewModel::createFolder,
                        onDeleteFolder = authViewModel::deleteFolder,
                        onReopenInStudio = { proj ->
                            when (proj.type) {
                                ProjectType.IMAGE.label -> {
                                    studioViewModel.setImagePrefillPrompt(proj.content)
                                    currentDestination = AppDestination.AI_IMAGES
                                }
                                ProjectType.VIDEO.label -> {
                                    studioViewModel.setVideoPrefillPrompt(proj.content)
                                    currentDestination = AppDestination.AI_VIDEO
                                }
                                ProjectType.STORY.label -> {
                                    studioViewModel.setSceneSourceStory(proj.content)
                                    currentDestination = AppDestination.SCENE_BUILDER
                                }
                                ProjectType.PROMPT.label -> currentDestination = AppDestination.AI_PROMPTS
                                ProjectType.SCRIPT.label -> currentDestination = AppDestination.SCRIPT_WRITER
                                ProjectType.YOUTUBE.label -> currentDestination = AppDestination.YOUTUBE_STUDIO
                                ProjectType.EDITING.label -> currentDestination = AppDestination.EDITING_ASSISTANT
                                else -> currentDestination = AppDestination.HOME
                            }
                        },
                        onShowMessage = authViewModel::showBanner
                    )
                    AppDestination.SAVED_PROMPTS -> SavedPromptsScreen(
                        prompts = savedPrompts,
                        onSavePrompt = { id, title, cat, text, neg ->
                            authViewModel.savePrompt(title, cat, text, neg, existingId = id)
                        },
                        onToggleFavorite = authViewModel::togglePromptFavorite,
                        onDeletePrompt = authViewModel::deletePrompt,
                        onSendToImages = { prompt ->
                            studioViewModel.setImagePrefillPrompt(prompt)
                            currentDestination = AppDestination.AI_IMAGES
                        },
                        onShowMessage = authViewModel::showBanner
                    )
                    AppDestination.SETTINGS -> SettingsScreen(
                        user = user,
                        projectCount = projects.size,
                        currentLanguage = language,
                        currentAppearance = appearance,
                        onLanguageChange = authViewModel::updateLanguage,
                        onAppearanceChange = authViewModel::updateAppearance,
                        onChangePassword = authViewModel::changePassword,
                        onDeleteAccount = authViewModel::deleteAccount,
                        onOpenProjects = { currentDestination = AppDestination.MY_PROJECTS },
                        onLogout = authViewModel::logout,
                        onShowMessage = authViewModel::showBanner
                    )
                }
            }
        }

        if (isWideScreen) {
            // Tablet / Desktop Responsive Sidebar + Workspace
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .width(248.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surface)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                            TagwatLogoBadge(height = 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("TAGWAT AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("@${user.username}", style = MaterialTheme.typography.labelSmall, color = TagwatCyan)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(8.dp))
                        AppDestination.entries.forEach { dest ->
                            NavigationDrawerItem(
                                label = { Text(dest.title(strings)) },
                                selected = currentDestination == dest,
                                onClick = { currentDestination = dest },
                                icon = { Icon(dest.icon, contentDescription = null) },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = TagwatPurple.copy(alpha = 0.22f),
                                    selectedIconColor = TagwatCyan,
                                    selectedTextColor = TagwatCyan
                                ),
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                    mainContent(Modifier.weight(1f).fillMaxHeight())
                }
            }
        } else {
            // Mobile Adaptive Drawer + TopAppBar + Quick BottomBar
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                TagwatLogoBadge(height = 40.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("TAGWAT AI SOFT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("@${user.username}", style = MaterialTheme.typography.labelSmall, color = TagwatCyan)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(6.dp))
                            AppDestination.entries.forEach { dest ->
                                NavigationDrawerItem(
                                    label = { Text(dest.title(strings)) },
                                    selected = currentDestination == dest,
                                    onClick = {
                                        currentDestination = dest
                                        scope.launch { drawerState.close() }
                                    },
                                    icon = { Icon(dest.icon, contentDescription = null) },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = TagwatPurple.copy(alpha = 0.22f),
                                        selectedIconColor = TagwatCyan,
                                        selectedTextColor = TagwatCyan
                                    ),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            ) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TagwatLogoBadge(height = 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = currentDestination.title(strings),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("nav_drawer_button")
                                ) {
                                    Icon(Icons.Rounded.Menu, contentDescription = "Open Studio Menu")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                        ) {
                            bottomDestinations.forEach { dest ->
                                NavigationBarItem(
                                    selected = currentDestination == dest,
                                    onClick = { currentDestination = dest },
                                    icon = { Icon(dest.icon, contentDescription = dest.title(strings)) },
                                    label = {
                                        Text(
                                            text = dest.title(strings),
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = TagwatCyan,
                                        selectedTextColor = TagwatCyan,
                                        indicatorColor = TagwatPurple.copy(alpha = 0.25f)
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        mainContent(Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
