package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.ExportStudioScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImporterScreen
import com.example.ui.screens.MainEditorScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TemplateLibraryScreen
import com.example.ui.theme.Obsidian
import com.example.ui.theme.ScreenFrameTheme
import com.example.ui.viewmodel.AppHubViewModel
import com.example.ui.viewmodel.EditorViewModel
import com.example.ui.viewmodel.ExportViewModel

object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val IMPORTER = "importer"
    const val TEMPLATES = "templates"
    const val SETTINGS = "settings"
    const val EDITOR = "editor/{projectId}"
    const val EXPORT = "export/{projectId}"

    fun editor(projectId: String) = "editor/$projectId"
    fun export(projectId: String) = "export/$projectId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Obsidian.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Obsidian.toArgb())
        )
        setContent {
            ScreenFrameTheme {
                ScreenFrameRoot()
            }
        }
    }
}

@Composable
private fun ScreenFrameRoot() {
    val hubViewModel: AppHubViewModel = viewModel()
    val projects by hubViewModel.projects.collectAsStateWithLifecycle()
    val prefs by hubViewModel.userPreferences.collectAsStateWithLifecycle()
    val initialOnboardingDone by hubViewModel.initialOnboardingDone.collectAsStateWithLifecycle()
    val isBusy by hubViewModel.isBusy.collectAsStateWithLifecycle()
    val cacheBytes by hubViewModel.cacheSizeBytes.collectAsStateWithLifecycle()
    val statusMsg by hubViewModel.statusMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMsg) {
        statusMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            hubViewModel.clearStatusMessage()
        }
    }

    val loadedDone = initialOnboardingDone
    if (loadedDone == null) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    val startDestination = remember {
        if (loadedDone) Routes.HOME else Routes.ONBOARDING
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = startDestination
            ) {
                composable(Routes.ONBOARDING) {
                    OnboardingScreen(
                        useFullGlass = prefs.useFullGlassBlur,
                        onFinish = {
                            hubViewModel.completeOnboarding()
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.HOME) {
                    HomeScreen(
                        projects = projects,
                        useFullGlass = prefs.useFullGlassBlur,
                        onNewBlankProject = {
                            hubViewModel.createBlankProject(prefs.defaultCanvasPreset) { newId ->
                                navController.navigate(Routes.editor(newId))
                            }
                        },
                        onOpenImporter = { navController.navigate(Routes.IMPORTER) },
                        onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenProject = { id -> navController.navigate(Routes.editor(id)) },
                        onDuplicateProject = { id -> hubViewModel.duplicateProject(id) },
                        onRenameProject = { id, newName -> hubViewModel.renameProject(id, newName) },
                        onDeleteProject = { id -> hubViewModel.deleteProject(id) }
                    )
                }

                composable(Routes.IMPORTER) {
                    ImporterScreen(
                        defaultPreset = prefs.defaultCanvasPreset,
                        useFullGlass = prefs.useFullGlassBlur,
                        isBusy = isBusy,
                        onBack = { navController.popBackStack() },
                        onCreateProject = { uris, preset, name ->
                            hubViewModel.createFromImportedUris(uris, preset, name) { newId ->
                                navController.navigate(Routes.editor(newId)) {
                                    popUpTo(Routes.IMPORTER) { inclusive = true }
                                }
                            }
                        }
                    )
                }

                composable(Routes.TEMPLATES) {
                    TemplateLibraryScreen(
                        useFullGlass = prefs.useFullGlassBlur,
                        onBack = { navController.popBackStack() },
                        onUseTemplate = { templateId, uris ->
                            hubViewModel.createFromTemplate(templateId, uris) { newId ->
                                navController.navigate(Routes.editor(newId)) {
                                    popUpTo(Routes.TEMPLATES) { inclusive = true }
                                }
                            }
                        }
                    )
                }

                composable(
                    route = Routes.EDITOR,
                    arguments = listOf(navArgument("projectId") { type = NavType.StringType })
                ) { entry ->
                    val projectId = entry.arguments?.getString("projectId") ?: return@composable
                    val editorViewModel: EditorViewModel = viewModel()
                    MainEditorScreen(
                        projectId = projectId,
                        viewModel = editorViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateExport = { id -> navController.navigate(Routes.export(id)) }
                    )
                }

                composable(
                    route = Routes.EXPORT,
                    arguments = listOf(navArgument("projectId") { type = NavType.StringType })
                ) { entry ->
                    val projectId = entry.arguments?.getString("projectId") ?: return@composable
                    val exportViewModel: ExportViewModel = viewModel()
                    ExportStudioScreen(
                        projectId = projectId,
                        useFullGlass = prefs.useFullGlassBlur,
                        viewModel = exportViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.SETTINGS) {
                    LaunchedEffect(Unit) { hubViewModel.refreshCacheSize() }
                    SettingsScreen(
                        preferences = prefs,
                        cacheSizeBytes = cacheBytes,
                        onBack = { navController.popBackStack() },
                        onToggleFullGlass = { hubViewModel.setFullGlassBlur(it) },
                        onToggleSnapToGuides = { hubViewModel.setSnapToGuides(it) },
                        onSelectDefaultFormat = { hubViewModel.setDefaultExportFormat(it) },
                        onChangeDefaultQuality = { hubViewModel.setDefaultExportQuality(it) },
                        onSelectDefaultPreset = { hubViewModel.setDefaultCanvasPreset(it) },
                        onReplayOnboarding = {
                            hubViewModel.replayOnboarding()
                            navController.navigate(Routes.ONBOARDING) {
                                popUpTo(Routes.HOME) { inclusive = true }
                            }
                        },
                        onCleanUnusedCache = { hubViewModel.clearUnusedCache() }
                    )
                }
            }
        }
    }
}
