package com.example.fittrack.navigation

import com.example.fittrack.ui.components.FitTrackButton
import com.example.fittrack.ui.components.FitTrackTextButton

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Scaffold
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.fittrack.R
import com.example.fittrack.data.repository.FitTrackContainer
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.fittrack.ui.exercises.ExerciseCatalogContent
import com.example.fittrack.ui.exercises.ExerciseCatalogScreen
import com.example.fittrack.ui.exercises.ExerciseViewModel
import com.example.fittrack.ui.home.*
import com.example.fittrack.ui.plans.*
import com.example.fittrack.ui.history.*
import com.example.fittrack.ui.workout.*
import com.example.fittrack.ui.settings.SettingsScreen
import com.example.fittrack.ui.settings.SettingsUiState
import com.example.fittrack.ui.settings.SettingsViewModel
import com.example.fittrack.ui.components.FitTrackAppBar
import kotlinx.coroutines.launch

@Composable
fun FitTrackNavGraph(settings: SettingsUiState, settingsViewModel: SettingsViewModel) {
    val navController = rememberNavController()
    val focusManager = LocalFocusManager.current
    val repository = FitTrackContainer.repository
    val storedData by repository.data.collectAsStateWithLifecycle()
    val workoutViewModel: WorkoutViewModel = viewModel(factory = WorkoutViewModelFactory(repository))
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val conflictMessage = stringResource(R.string.workout_conflict)
    val invalidMessage = stringResource(R.string.invalid_plan)
    val emptyMessage = stringResource(R.string.empty_plan_hint)
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: Routes.HOME
    val title = stringResource(when (route) {
        Routes.SETTINGS -> R.string.settings
        Routes.PLANS -> R.string.workout_plans
        Routes.CREATE_PLAN -> R.string.create_plan
        Routes.EDIT_PLAN -> R.string.edit_plan
        Routes.PLAN_DETAIL -> R.string.workout
        Routes.EXERCISE_CATALOG, Routes.EXERCISE_LIBRARY -> R.string.exercise_catalog_title
        Routes.HISTORY -> R.string.workout_history
        Routes.EXERCISE_PROGRESS -> R.string.exercise_progress
        Routes.WORKOUT -> R.string.active_workout
        else -> R.string.app_name
    })

    fun openWorkout(planId: String) {
        val data = repository.data.value
        val plan = data.plans.find { it.id == planId }
        val active = data.activeSession
        val message = when {
            plan == null -> invalidMessage
            active != null && active.planId != planId -> conflictMessage
            active == null && plan.exercises.isEmpty() -> emptyMessage
            !workoutViewModel.startWorkout(planId) -> invalidMessage
            else -> null
        }
        if (message != null) {
            scope.launch { snackbar.showSnackbar(message) }
        } else {
            navController.navigate(Routes.workout(planId)) { launchSingleTop = true }
        }
    }

    val tabs = listOf(
        Triple(Routes.HOME, "Home", Icons.Outlined.Home),
        Triple(Routes.PLANS, "Plans", Icons.Outlined.CalendarMonth),
        Triple(Routes.HISTORY, "History", Icons.Outlined.BarChart),
        Triple(Routes.SETTINGS, "Settings", Icons.Outlined.Tune)
    )
    val isTopLevel = tabs.any { it.first == route }
    fun selectTab(destination: String) {
        focusManager.clearFocus()
        navController.navigate(destination) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val goBack: () -> Unit = { navController.popBackStack() }
    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = { FitTrackAppBar(title, if (isTopLevel) null else goBack) },
        bottomBar = {
            if (isTopLevel) NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
                tabs.forEach { (destination, label, icon) ->
                    NavigationBarItem(selected = route == destination, onClick = { selectTab(destination) },
                        modifier = Modifier.testTag("tab_$destination"),
                        icon = { Icon(icon, null) }, label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.tertiary,
                            selectedTextColor = MaterialTheme.colorScheme.tertiary,
                            indicatorColor = MaterialTheme.colorScheme.surfaceContainer))
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        if (storedData.isLoading || storedData.storageError) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (storedData.isLoading) CircularProgressIndicator()
                else Column {
                    Text(stringResource(R.string.storage_load_failed))
                    FitTrackButton(onClick = FitTrackContainer::retryStorage) { Text(stringResource(R.string.retry_storage)) }
                }
            }
            return@Scaffold
        }
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            enterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 24 } },
            exitTransition = { fadeOut(tween(140)) },
            popEnterTransition = { fadeIn(tween(180)) },
            popExitTransition = { fadeOut(tween(140)) + slideOutHorizontally(tween(180)) { it / 24 } },
            modifier = Modifier.padding(padding).consumeWindowInsets(padding)
        ) {
            composable(Routes.HOME) {
                val homeViewModel: HomeViewModel = viewModel()
                val data by homeViewModel.data.collectAsStateWithLifecycle()
                val lifecycle = LocalLifecycleOwner.current.lifecycle
                var today by remember { mutableIntStateOf(homeViewModel.currentTrainingDay()) }
                LaunchedEffect(lifecycle) {
                    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        while (true) {
                            today = homeViewModel.currentTrainingDay()
                            delay(30_000)
                        }
                    }
                }
                HomeScreen(
                    uiState = homeViewModel.dashboard(data, today),
                    onOpenPlans = {
                        selectTab(Routes.PLANS)
                    },
                    onOpenHistory = {
                        selectTab(Routes.HISTORY)
                    },
                    onResumeWorkout = { openWorkout(it) },
                    onOpenSettings = {
                        selectTab(Routes.SETTINGS)
                    }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    uiState = settings,
                    onSelectTheme = settingsViewModel::selectTheme,
                    onReminderEnabledChange = settingsViewModel::setReminderEnabled,
                    onReminderTimeChange = settingsViewModel::setReminderTime,
                    onSendTestReminder = settingsViewModel::sendTestReminder
                )
            }
            composable(Routes.PLANS) {
                val plansViewModel: PlansViewModel = viewModel()
                PlansScreen(
                    viewModel = plansViewModel,
                    onOpenPlan = { navController.navigate(Routes.planDetail(it)) { launchSingleTop = true } },
                    onCreatePlan = { navController.navigate(Routes.CREATE_PLAN) { launchSingleTop = true } }
                )
            }
            composable(Routes.CREATE_PLAN) {
                val plansViewModel: PlansViewModel = viewModel()
                PlanFormScreen(
                    viewModel = plansViewModel,
                    onSaved = { id ->
                        navController.navigate(Routes.planDetail(id)) {
                            popUpTo(Routes.CREATE_PLAN) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(
                route = Routes.PLAN_DETAIL,
                arguments = listOf(navArgument(Routes.PLAN_ID) { type = NavType.StringType })
            ) { entry ->
                val plansViewModel: PlansViewModel = viewModel()
                val planId = entry.arguments?.getString(Routes.PLAN_ID).orEmpty()
                PlanDetailScreen(
                    viewModel = plansViewModel,
                    planId = planId,
                    onStartWorkout = { openWorkout(planId) },
                    onOpenExerciseCatalog = {
                        navController.navigate(Routes.exerciseCatalog(planId)) { launchSingleTop = true }
                    },
                    onEditPlan = { navController.navigate(Routes.editPlan(planId)) },
                    onDeleted = goBack
                )
            }
            composable(
                route = Routes.EXERCISE_CATALOG,
                arguments = listOf(navArgument(Routes.PLAN_ID) { type = NavType.StringType })
            ) { entry ->
                val planId = entry.arguments?.getString(Routes.PLAN_ID).orEmpty()
                val plansViewModel: PlansViewModel = viewModel()
                val workoutData by plansViewModel.data.collectAsStateWithLifecycle()
                if (workoutData.plans.none { it.id == planId }) {
                    Text(stringResource(R.string.invalid_plan), modifier = Modifier.padding(20.dp))
                } else {
                    val catalogViewModel: ExerciseViewModel = viewModel(factory = ExerciseViewModel.Factory)
                    val catalogState by catalogViewModel.state.collectAsStateWithLifecycle()
                    val catalogAction by plansViewModel.action.collectAsStateWithLifecycle()
                    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
                    ExerciseCatalogScreen(
                        state = catalogState,
                        onSearch = catalogViewModel::search,
                        onSelectMuscle = catalogViewModel::selectMuscle,
                        onLoadMore = catalogViewModel::loadMore,
                        onRetry = catalogViewModel::retry,
                        onSelectExercise = { selectedId = it.id }
                    )
                    val results = catalogState.content as? ExerciseCatalogContent.Success
                    val selected = results?.exercises?.firstOrNull { it.id == selectedId }
                    if (selected != null) {
                        AddExerciseDialog(
                            exercises = listOf(selected.toWorkoutExercise()),
                            action = catalogAction,
                            onDismiss = { selectedId = null },
                            allowSelection = false,
                            onSave = { _, sets, reps, weight ->
                                plansViewModel.addCatalogExercise(planId, selected, sets, reps, weight) {
                                    selectedId = null
                                    goBack()
                                }
                            }
                        )
                    }
                }
            }
            composable(
                route = Routes.EDIT_PLAN,
                arguments = listOf(navArgument(Routes.PLAN_ID) { type = NavType.StringType })
            ) { entry ->
                val plansViewModel: PlansViewModel = viewModel()
                val planId = entry.arguments?.getString(Routes.PLAN_ID).orEmpty()
                val data by plansViewModel.data.collectAsStateWithLifecycle()
                val plan = data.plans.find { it.id == planId }
                if (plan == null) {
                    Text(stringResource(R.string.invalid_plan), modifier = Modifier.padding(20.dp))
                } else {
                    PlanFormScreen(plansViewModel, onSaved = { goBack() }, plan = plan)
                }
            }
            composable(Routes.HISTORY) {
                val historyViewModel: HistoryViewModel = viewModel()
                HistoryScreen(historyViewModel, openExercise = {
                    navController.navigate(Routes.exerciseProgress(it)) { launchSingleTop = true }
                }, onOpenCatalog = { navController.navigate(Routes.EXERCISE_LIBRARY) })
            }
            composable(Routes.EXERCISE_LIBRARY) {
                val catalogViewModel: ExerciseViewModel = viewModel(factory = ExerciseViewModel.Factory)
                val state by catalogViewModel.state.collectAsStateWithLifecycle()
                var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
                ExerciseCatalogScreen(state, catalogViewModel::search, catalogViewModel::selectMuscle,
                    catalogViewModel::loadMore, catalogViewModel::retry,
                    onSelectExercise = { selectedId = it.id }, selectionMode = false)
                val selected = (state.content as? ExerciseCatalogContent.Success)?.exercises?.find { it.id == selectedId }
                if (selected != null) AlertDialog(onDismissRequest = { selectedId = null },
                    title = { Text(selected.name) }, text = {
                        Text(listOfNotNull(selected.muscleGroup, selected.equipment.joinToString().ifEmpty { null }).joinToString("\n"))
                    }, confirmButton = { FitTrackTextButton(onClick = { selectedId = null }) { Text("Close") } })
            }
            composable(Routes.EXERCISE_PROGRESS,
                arguments = listOf(navArgument(Routes.EXERCISE_ID) { type = NavType.StringType })) { entry ->
                val historyViewModel: HistoryViewModel = viewModel()
                ExerciseProgressScreen(entry.arguments?.getString(Routes.EXERCISE_ID).orEmpty(), historyViewModel)
            }
            composable(
                route = Routes.WORKOUT,
                arguments = listOf(navArgument(Routes.PLAN_ID) { type = NavType.StringType })
            ) { entry ->
                val planId = entry.arguments?.getString(Routes.PLAN_ID)
                val data by repository.data.collectAsStateWithLifecycle()
                if (planId.isNullOrBlank() || data.plans.none { it.id == planId }) {
                    Text(stringResource(R.string.invalid_plan), modifier = Modifier.padding(20.dp))
                } else {
                    WorkoutScreen(
                        planId = planId,
                        viewModel = workoutViewModel,
                        onFinished = { navController.popBackStack(Routes.HOME, inclusive = false) }
                    )
                }
            }
        }
    }
}
