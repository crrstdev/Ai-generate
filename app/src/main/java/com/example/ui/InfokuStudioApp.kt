package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.feature.models.AiModelsScreen
import com.example.ui.navigation.StudioRoute
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ImageGeneratorScreen
import com.example.ui.screens.ProjectLibraryScreen
import com.example.ui.screens.PromptGeneratorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StoryboardEditorScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.screens.VoiceGeneratorScreen
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateMuted
import com.example.ui.viewmodel.StudioViewModel

private data class NavTabItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: StudioRoute,
    val testTag: String,
)

@Composable
fun InfokuStudioApp(viewModel: StudioViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val projects by viewModel.allProjects.collectAsStateWithLifecycle()
    val exports by viewModel.allExports.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val activeScenes by viewModel.activeScenes.collectAsStateWithLifecycle()
    val metrics by viewModel.deviceMetrics.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
    val voiceGenState by viewModel.voiceGenState.collectAsStateWithLifecycle()
    val exportProgress by viewModel.exportProgress.collectAsStateWithLifecycle()
    val ttsReady by viewModel.ttsReady.collectAsStateWithLifecycle()
    val ttsVoices by viewModel.ttsVoices.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val ollamaProbe by viewModel.ollamaProbe.collectAsStateWithLifecycle()
    val isProbingOllama by viewModel.isProbingOllama.collectAsStateWithLifecycle()
    val modelAssets by viewModel.modelAssets.collectAsStateWithLifecycle()
    val modelDownloadProgress by viewModel.modelDownloadProgress.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    val isSplash = currentDest?.hasRoute<StudioRoute.Splash>() == true
    val isInStudioWorkspace = currentDest?.hasRoute<StudioRoute.StoryboardEditor>() == true ||
        currentDest?.hasRoute<StudioRoute.ImageGenerator>() == true ||
        currentDest?.hasRoute<StudioRoute.VideoEditor>() == true ||
        currentDest?.hasRoute<StudioRoute.VoiceGenerator>() == true

    val navTabs = remember {
        listOf(
            NavTabItem("Home", Icons.Rounded.Home, Icons.Outlined.Home, StudioRoute.Dashboard, "nav_dashboard"),
            NavTabItem("Create", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, StudioRoute.PromptGenerator(), "nav_prompt"),
            NavTabItem("Projects", Icons.Rounded.FolderCopy, Icons.Outlined.FolderCopy, StudioRoute.ProjectLibrary, "nav_library"),
            NavTabItem("AI Models", Icons.Rounded.Memory, Icons.Outlined.Memory, StudioRoute.AiModels, "nav_ai_models"),
            NavTabItem("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, StudioRoute.Settings, "nav_settings"),
        )
    }

    fun isTabSelected(tab: NavTabItem): Boolean {
        return when (tab.route) {
            is StudioRoute.Dashboard -> currentDest?.hasRoute<StudioRoute.Dashboard>() == true
            is StudioRoute.PromptGenerator -> currentDest?.hasRoute<StudioRoute.PromptGenerator>() == true
            is StudioRoute.ProjectLibrary -> currentDest?.hasRoute<StudioRoute.ProjectLibrary>() == true
            is StudioRoute.AiModels -> currentDest?.hasRoute<StudioRoute.AiModels>() == true
            is StudioRoute.Settings -> currentDest?.hasRoute<StudioRoute.Settings>() == true
            else -> false
        }
    }

    fun navigateTopTab(route: StudioRoute) {
        navController.navigate(route) {
            popUpTo<StudioRoute.Dashboard> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        val useRail = maxWidth >= 720.dp && !isSplash

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    navTabs.forEach { tab ->
                        val selected = isTabSelected(tab)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.route) },
                            icon = {
                                Icon(
                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }

            Scaffold(
                containerColor = ObsidianBg,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!isSplash && !useRail) {
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            navTabs.forEach { tab ->
                                val selected = isTabSelected(tab)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ElectricBlue,
                                        selectedTextColor = ElectricBlue,
                                        indicatorColor = NeonPurple.copy(alpha = 0.24f),
                                        unselectedIconColor = SlateMuted,
                                        unselectedTextColor = SlateMuted,
                                    ),
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .then(if (!isSplash) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier),
                ) {
                    // Quick workspace switcher strip across Storyboard / Image / Video Editor / Voice TTS
                    if (isInStudioWorkspace) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianElevated)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = currentDest?.hasRoute<StudioRoute.StoryboardEditor>() == true,
                                onClick = {
                                    navController.navigate(StudioRoute.StoryboardEditor(activeProject?.id)) {
                                        launchSingleTop = true
                                    }
                                },
                                label = { Text("Storyboard") },
                                modifier = Modifier.weight(1f),
                            )
                            FilterChip(
                                selected = currentDest?.hasRoute<StudioRoute.ImageGenerator>() == true,
                                onClick = {
                                    navController.navigate(StudioRoute.ImageGenerator(activeProject?.id, null)) {
                                        launchSingleTop = true
                                    }
                                },
                                label = { Text("Gambar") },
                                modifier = Modifier.weight(1f),
                            )
                            FilterChip(
                                selected = currentDest?.hasRoute<StudioRoute.VideoEditor>() == true,
                                onClick = {
                                    navController.navigate(StudioRoute.VideoEditor(activeProject?.id)) {
                                        launchSingleTop = true
                                    }
                                },
                                label = { Text("Video") },
                                modifier = Modifier.weight(1f),
                            )
                            FilterChip(
                                selected = currentDest?.hasRoute<StudioRoute.VoiceGenerator>() == true,
                                onClick = {
                                    navController.navigate(StudioRoute.VoiceGenerator(activeProject?.id, null)) {
                                        launchSingleTop = true
                                    }
                                },
                                label = { Text("Suara") },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = StudioRoute.Splash,
                        ) {
                            composable<StudioRoute.Splash> {
                                SplashScreen(
                                    onFinished = {
                                        navController.navigate(StudioRoute.Dashboard) {
                                            popUpTo<StudioRoute.Splash> { inclusive = true }
                                        }
                                    },
                                )
                            }

                            composable<StudioRoute.Dashboard> {
                                LaunchedEffect(Unit) { viewModel.refreshTelemetry() }
                                DashboardScreen(
                                    projects = projects,
                                    metrics = metrics,
                                    settings = settings,
                                    onCreateFromPrompt = { tplId ->
                                        navController.navigate(StudioRoute.PromptGenerator(tplId))
                                    },
                                    onOpenStoryboard = { projId ->
                                        if (projId != null) viewModel.selectProject(projId)
                                        navController.navigate(StudioRoute.StoryboardEditor(projId))
                                    },
                                    onOpenImageGen = {
                                        navController.navigate(StudioRoute.ImageGenerator(activeProject?.id, null))
                                    },
                                    onOpenVideoEditor = { projId ->
                                        if (projId != null) viewModel.selectProject(projId)
                                        navController.navigate(StudioRoute.VideoEditor(projId))
                                    },
                                    onOpenVoiceGen = {
                                        navController.navigate(StudioRoute.VoiceGenerator(activeProject?.id, null))
                                    },
                                    onOpenLibrary = {
                                        navigateTopTab(StudioRoute.ProjectLibrary)
                                    },
                                    onOpenSettings = {
                                        navigateTopTab(StudioRoute.Settings)
                                    },
                                )
                            }

                            composable<StudioRoute.PromptGenerator> { entry ->
                                val route = entry.toRoute<StudioRoute.PromptGenerator>()
                                PromptGeneratorScreen(
                                    initialTemplateId = route.templateId,
                                    settings = settings,
                                    ttsVoices = ttsVoices,
                                    generationState = generationState,
                                    onSelectAiMode = { mode ->
                                        viewModel.updateAppSettings { it.copy(aiProviderMode = mode) }
                                    },
                                    onGenerate = { prompt, tplId, aspect, count, lang, voiceName, offline, startUri, endUri ->
                                        viewModel.generateFullVideoProject(
                                            prompt = prompt,
                                            templateId = tplId,
                                            aspectRatio = aspect,
                                            sceneCount = count,
                                            languageCode = lang,
                                            voiceName = voiceName,
                                            forceOfflineImages = offline,
                                            startFrameUri = startUri,
                                            endFrameUri = endUri,
                                            onCompleted = { createdId ->
                                                viewModel.resetGenerationState()
                                                navController.navigate(StudioRoute.StoryboardEditor(createdId))
                                            },
                                        )
                                    },
                                )
                            }

                            composable<StudioRoute.StoryboardEditor> { entry ->
                                val route = entry.toRoute<StudioRoute.StoryboardEditor>()
                                LaunchedEffect(route.projectId) {
                                    route.projectId?.let { viewModel.selectProject(it) }
                                }
                                StoryboardEditorScreen(
                                    project = activeProject,
                                    scenes = activeScenes,
                                    onUpdateScene = { viewModel.updateScene(it) },
                                    onMoveScene = { from, to -> viewModel.moveScene(from, to) },
                                    onDuplicateScene = { viewModel.duplicateScene(it) },
                                    onDeleteScene = { viewModel.deleteScene(it) },
                                    onAddScene = { viewModel.addNewScene() },
                                    onRegenerateImage = { viewModel.regenerateSceneImage(it) },
                                    onPickImageForScene = { scene, uri -> viewModel.assignPhotoPickerImageToScene(scene, uri) },
                                    onOpenVoiceForScene = { scene ->
                                        navController.navigate(StudioRoute.VoiceGenerator(scene.projectId, scene.id))
                                    },
                                    onOpenImageGenForScene = { scene ->
                                        navController.navigate(StudioRoute.ImageGenerator(scene.projectId, scene.id))
                                    },
                                    onOpenVideoEditor = {
                                        navController.navigate(StudioRoute.VideoEditor(activeProject?.id))
                                    },
                                    onGoCreatePrompt = {
                                        navController.navigate(StudioRoute.PromptGenerator())
                                    },
                                )
                            }

                            composable<StudioRoute.ImageGenerator> { entry ->
                                val route = entry.toRoute<StudioRoute.ImageGenerator>()
                                LaunchedEffect(route.projectId) {
                                    route.projectId?.let { viewModel.selectProject(it) }
                                }
                                ImageGeneratorScreen(
                                    scenes = activeScenes,
                                    initialSceneId = route.sceneId,
                                    uiState = imageGenState,
                                    onGenerateImage = { prompt, tplId, aspect, offline, sceneId ->
                                        viewModel.generateStandaloneImage(prompt, tplId, aspect, offline, sceneId)
                                    },
                                )
                            }

                            composable<StudioRoute.VideoEditor> { entry ->
                                val route = entry.toRoute<StudioRoute.VideoEditor>()
                                LaunchedEffect(route.projectId) {
                                    route.projectId?.let { viewModel.selectProject(it) }
                                }
                                VideoEditorScreen(
                                    project = activeProject,
                                    scenes = activeScenes,
                                    exportProgress = exportProgress,
                                    onUpdateProject = { viewModel.updateProjectSettings(it) },
                                    onUpdateScene = { viewModel.updateScene(it) },
                                    onExportMp4 = { viewModel.exportActiveProjectToMp4() },
                                    onCancelExport = { viewModel.cancelExport() },
                                    onGoCreatePrompt = { navController.navigate(StudioRoute.PromptGenerator()) },
                                )
                            }

                            composable<StudioRoute.VoiceGenerator> { entry ->
                                val route = entry.toRoute<StudioRoute.VoiceGenerator>()
                                LaunchedEffect(route.projectId) {
                                    route.projectId?.let { viewModel.selectProject(it) }
                                }
                                VoiceGeneratorScreen(
                                    scenes = activeScenes,
                                    initialSceneId = route.sceneId,
                                    ttsReady = ttsReady,
                                    voices = ttsVoices,
                                    isSpeaking = isSpeaking,
                                    uiState = voiceGenState,
                                    onSpeakPreview = { txt, voice, p, r -> viewModel.speakPreview(txt, voice, p, r) },
                                    onStopSpeaking = { viewModel.stopSpeaking() },
                                    onSynthesize = { txt, voice, p, r, scene ->
                                        viewModel.synthesizeVoiceForText(txt, voice, p, r, scene)
                                    },
                                )
                            }

                            composable<StudioRoute.ProjectLibrary> {
                                ProjectLibraryScreen(
                                    projects = projects,
                                    exports = exports,
                                    onOpenStoryboard = { id ->
                                        viewModel.selectProject(id)
                                        navController.navigate(StudioRoute.StoryboardEditor(id))
                                    },
                                    onOpenVideoEditor = { id ->
                                        viewModel.selectProject(id)
                                        navController.navigate(StudioRoute.VideoEditor(id))
                                    },
                                    onDuplicateProject = { viewModel.duplicateProject(it) },
                                    onDeleteProject = { viewModel.deleteProject(it) },
                                    onDeleteExport = { viewModel.deleteExport(it) },
                                    onCreateNew = { navController.navigate(StudioRoute.PromptGenerator()) },
                                )
                            }

                            composable<StudioRoute.AiModels> {
                                LaunchedEffect(Unit) { viewModel.refreshTelemetry() }
                                AiModelsScreen(
                                    settings = settings,
                                    metrics = metrics,
                                    modelAssets = modelAssets,
                                    downloadProgress = modelDownloadProgress,
                                    ollamaProbe = ollamaProbe,
                                    isProbingOllama = isProbingOllama,
                                    onProbeOllama = { viewModel.probeOllama(it) },
                                    onDownloadModel = { viewModel.downloadModel(it) },
                                    onCancelDownload = { viewModel.cancelModelDownload(it) },
                                    onDeleteModel = { viewModel.deleteModel(it) },
                                )
                            }

                            composable<StudioRoute.Settings> {
                                LaunchedEffect(Unit) { viewModel.refreshTelemetry() }
                                SettingsScreen(
                                    settings = settings,
                                    metrics = metrics,
                                    ollamaProbe = ollamaProbe,
                                    isProbingOllama = isProbingOllama,
                                    downloadedModelsCount = modelAssets.count { it.status == "READY" },
                                    onUpdateSettings = { viewModel.updateAppSettings(it) },
                                    onProbeOllama = { viewModel.probeOllama(it) },
                                    onOpenAiModels = { navigateTopTab(StudioRoute.AiModels) },
                                    onClearCache = { viewModel.clearCacheNow() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
