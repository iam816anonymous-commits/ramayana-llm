package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Dataset
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainViewModel
import com.example.ui.components.VerseDetailBottomSheet
import com.example.ui.navigation.AppDestination
import com.example.ui.screens.CorpusScreen
import com.example.ui.screens.ModelLabScreen
import com.example.ui.screens.SourceDetailBottomSheet
import com.example.ui.screens.SourcesScreen
import com.example.ui.screens.WorkbenchScreen
import com.example.ui.theme.RamayanaTheme

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as RamayanaApplication

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val useNavRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app.repository))

            RamayanaTheme {
                RamayanaAppShell(
                    viewModel = vm,
                    useNavRail = useNavRail
                )
            }
        }
    }
}

private data class TopLevelNavItem(
    val route: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelNavItem(
        route = AppDestination.Workbench,
        labelRes = R.string.nav_workbench,
        selectedIcon = Icons.Filled.AutoStories,
        unselectedIcon = Icons.Outlined.AutoStories,
        testTag = "nav_workbench"
    ),
    TopLevelNavItem(
        route = AppDestination.Corpus,
        labelRes = R.string.nav_corpus,
        selectedIcon = Icons.Filled.Dataset,
        unselectedIcon = Icons.Outlined.Dataset,
        testTag = "nav_corpus"
    ),
    TopLevelNavItem(
        route = AppDestination.Sources,
        labelRes = R.string.nav_sources,
        selectedIcon = Icons.Filled.VerifiedUser,
        unselectedIcon = Icons.Outlined.VerifiedUser,
        testTag = "nav_sources"
    ),
    TopLevelNavItem(
        route = AppDestination.ModelLab,
        labelRes = R.string.nav_lab,
        selectedIcon = Icons.Filled.Memory,
        unselectedIcon = Icons.Outlined.Memory,
        testTag = "nav_lab"
    )
)

@Composable
private fun RamayanaAppShell(
    viewModel: MainViewModel,
    useNavRail: Boolean
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    val navigateTo: (AppDestination) -> Unit = { dest ->
        navController.navigate(dest) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!useNavRail) {
                NavigationBar {
                    topLevelDestinations.forEach { item ->
                        val selected = currentDestination?.hasRoute(item.route::class) == true
                        val label = stringResource(id = item.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTo(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useNavRail) {
                NavigationRail {
                    topLevelDestinations.forEach { item ->
                        val selected = currentDestination?.hasRoute(item.route::class) == true
                        val label = stringResource(id = item.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = AppDestination.Workbench
                ) {
                    composable<AppDestination.Workbench> {
                        WorkbenchScreen(
                            state = state,
                            onModeChange = viewModel::setWorkbenchMode,
                            onQuestionChange = viewModel::updateQuestionInput,
                            onSubmitQuestion = viewModel::submitQuestion,
                            onRunSampleQuestion = viewModel::runSampleQuestion,
                            onToggleSource = viewModel::toggleSourceSelection,
                            onToggleActiveContext = viewModel::toggleIncludeActiveContext,
                            onLookupKandaChange = viewModel::updateLookupKanda,
                            onLookupSargaChange = viewModel::updateLookupSarga,
                            onLookupVerseChange = viewModel::updateLookupVerse,
                            onSubmitLookup = viewModel::submitExactLookup,
                            onSearchChange = viewModel::updateSearchInput,
                            onSubmitSearch = viewModel::submitSearch,
                            onOpenVerseByRecordId = viewModel::openVerseByRecordId,
                            onOpenVerseDetail = { viewModel.openVerseDetail(it) }
                        )
                    }
                    composable<AppDestination.Corpus> {
                        CorpusScreen(
                            state = state,
                            onValidationPercentChange = viewModel::updateValidationPercent,
                            onRebuildFixture = viewModel::rebuildFixtureCorpus,
                            onImportLocalJson = viewModel::importLocalJson,
                            onClearCorpus = viewModel::clearLocalCorpus,
                            onSplitFilterChange = viewModel::setSplitFilter,
                            onCorpusQueryChange = viewModel::updateCorpusFilterQuery,
                            onOpenVerseDetail = { viewModel.openVerseDetail(it) }
                        )
                    }
                    composable<AppDestination.Sources> {
                        SourcesScreen(
                            state = state,
                            onOpenSourceDetail = { viewModel.openSourceDetail(it) }
                        )
                    }
                    composable<AppDestination.ModelLab> {
                        ModelLabScreen(
                            state = state,
                            onUpdateModelConfig = viewModel::updateModelConfig,
                            onResetModelConfig = viewModel::resetModelConfigToBaseline,
                            onApiHostChange = viewModel::updateApiHost,
                            onApiPortChange = viewModel::updateApiPort,
                            onProbeRemoteHealth = viewModel::probeRemoteHealth
                        )
                    }
                }
            }
        }
    }

    state.inspectedVerseDetail?.let { verse ->
        VerseDetailBottomSheet(
            verse = verse,
            isActiveContext = state.activeContextVerse?.recordId == verse.recordId,
            onSetActiveContext = {
                viewModel.setActiveContextVerse(it)
                viewModel.openVerseDetail(null)
            },
            onDismiss = { viewModel.openVerseDetail(null) }
        )
    }

    state.inspectedSourceDetail?.let { source ->
        SourceDetailBottomSheet(
            source = source,
            onDismiss = { viewModel.openSourceDetail(null) }
        )
    }
}
