package com.example.ui

import android.app.Activity
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.DrawerValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.ai.PlantDoctorRepository
import com.example.data.local.AgriProDatabase
import com.example.data.local.ExperimentRepository
import com.example.data.local.FertilizerCalculationRepository
import com.example.data.local.ThemePreference
import com.example.data.local.ThemePreferencesRepository
import com.example.reminders.RemindersDialog
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cloud
import com.example.ui.calendar.AgriCalendarDialog
import com.example.ui.calculator.CalculatorViewModel
import com.example.ui.encyclopedia.EncyclopediaScreen
import com.example.ui.encyclopedia.EncyclopediaViewModel
import com.example.ui.farm.SmartFarmScreen
import com.example.ui.fertilizer.FertilizerCalculatorViewModel
import com.example.ui.calculator.UnifiedAgronomyScreen
import com.example.ui.notebook.NotebookScreen
import com.example.ui.notebook.NotebookViewModel
import com.example.ui.plantdoctor.PlantDoctorScreen
import com.example.ui.plantdoctor.PlantDoctorViewModel
import com.example.ui.live.AgroLiveScreen
import com.example.ui.live.AgroLiveViewModel
import com.example.ui.weather.AgriWeatherScreen
import com.example.ui.theme.AgriProTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

sealed class AgriDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    data object PlantDoctor : AgriDestination(
        route = "plant_doctor",
        labelRes = R.string.nav_plant_doctor,
        selectedIcon = Icons.Filled.Biotech,
        unselectedIcon = Icons.Outlined.Biotech,
        testTag = "nav_plant_doctor"
    )

    data object FertilizerCalculator : AgriDestination(
        route = "fertilizer_calculator",
        labelRes = R.string.nav_fertilizer_calculator,
        selectedIcon = Icons.Filled.Grass,
        unselectedIcon = Icons.Outlined.Grass,
        testTag = "nav_fertilizer_calculator"
    )

    data object Calculator : AgriDestination(
        route = "calculator",
        labelRes = R.string.nav_calculator,
        selectedIcon = Icons.Filled.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
        testTag = "nav_calculator"
    )

    data object Encyclopedia : AgriDestination(
        route = "encyclopedia",
        labelRes = R.string.nav_encyclopedia,
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_encyclopedia"
    )

    data object Notebook : AgriDestination(
        route = "notebook",
        labelRes = R.string.nav_notebook,
        selectedIcon = Icons.Filled.Science,
        unselectedIcon = Icons.Outlined.Science,
        testTag = "nav_notebook"
    )
}

private val destinations = listOf(
    AgriDestination.Calculator,
    AgriDestination.PlantDoctor,
    AgriDestination.Encyclopedia,
    AgriDestination.Notebook
)

// منحنى حركة حريري فائق السلاسة (Ultra-Smooth Quintic Easing)
private val UltraSmoothEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgriProApp() {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var showReminders by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(true) }

    val themePrefsRepo = remember { ThemePreferencesRepository(context) }
    val themePref by themePrefsRepo.themePreference.collectAsStateWithLifecycle(
        initialValue = ThemePreference.SYSTEM
    )
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themePref) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> systemDark
    }

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDarkTheme
                controller.isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    val database = remember { AgriProDatabase.getInstance(context) }
    val experimentRepo = remember {
        ExperimentRepository(
            database = database,
            experimentDao = database.experimentDao(),
            measurementDao = database.measurementDao(),
            diagnosisHistoryDao = database.diagnosisHistoryDao(),
            pesticideNoteDao = database.pesticideNoteDao(),
            customAgrochemicalDao = database.customAgrochemicalDao(),
            prefsRepo = themePrefsRepo
        )
    }
    val fertilizerCalcRepo = remember {
        FertilizerCalculationRepository(database.fertilizerCalculationDao())
    }
    val aiRepo = remember { PlantDoctorRepository() }

    val agroLiveViewModel: AgroLiveViewModel = viewModel()
    val plantDoctorViewModel: PlantDoctorViewModel = viewModel(
        factory = PlantDoctorViewModel.Factory(aiRepo, experimentRepo)
    )
    val fertilizerCalculatorViewModel: FertilizerCalculatorViewModel = viewModel(
        factory = FertilizerCalculatorViewModel.Factory(fertilizerCalcRepo)
    )
    val calculatorViewModel: CalculatorViewModel = viewModel(
        factory = CalculatorViewModel.Factory(themePrefsRepo)
    )
    val encyclopediaViewModel: EncyclopediaViewModel = viewModel(
        factory = EncyclopediaViewModel.Factory(experimentRepo)
    )
    val notebookViewModel: NotebookViewModel = viewModel(
        factory = NotebookViewModel.Factory(experimentRepo)
    )

    CompositionLocalProvider(LocalLayoutDirection provides if (com.example.LocaleHelper.getLanguage(context) == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr) {
        AgriProTheme(darkTheme = useDarkTheme) {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route ?: AgriDestination.PlantDoctor.route
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 680.dp

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = true,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "AgroPro",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                                Text(
                                    text = agroText("إدارة المزرعة"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                                destinations.forEach { dest ->
                                    val label = stringResource(dest.labelRes)
                                    NavigationDrawerItem(
                                        label = { Text(label) },
                                        selected = currentRoute == dest.route || (currentRoute == AgriDestination.FertilizerCalculator.route && dest.route == AgriDestination.Calculator.route),
                                        icon = {
                                            Icon(
                                                imageVector = if (currentRoute == dest.route || (currentRoute == AgriDestination.FertilizerCalculator.route && dest.route == AgriDestination.Calculator.route)) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            scope.launch {
                                                drawerState.close()
                                                navController.navigate(dest.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                NavigationDrawerItem(
                                    label = { Text(agroText("مزرعتي الذكية")) },
                                    selected = currentRoute == "smart_farm",
                                    icon = { Icon(Icons.Default.Eco, contentDescription = null) },
                                    onClick = {
                                        scope.launch {
                                            drawerState.close()
                                            navController.navigate("smart_farm") {
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                NavigationDrawerItem(
                                    label = { Text(agroText("الطقس الزراعي")) },
                                    selected = currentRoute == "agri_weather",
                                    icon = { Icon(Icons.Default.Cloud, contentDescription = null) },
                                    onClick = {
                                        scope.launch {
                                            drawerState.close()
                                            navController.navigate("agri_weather") {
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                                Text(
                                    text = agroText("التخطيط والتنبيهات"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                                NavigationDrawerItem(
                                    label = { Text(agroText("التقويم الزراعي")) },
                                    selected = false,
                                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                                    onClick = {
                                        scope.launch {
                                            drawerState.close()
                                            showCalendar = true
                                        }
                                    }
                                )
                                NavigationDrawerItem(
                                    label = { Text(agroText("التنبيهات والتذكيرات")) },
                                    selected = false,
                                    icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                                    onClick = {
                                        scope.launch {
                                            drawerState.close()
                                            showReminders = true
                                        }
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                                Text(
                                    text = agroText("التخصيص"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                                NavigationDrawerItem(
                                    label = { Text(if (useDarkTheme) "التبديل إلى الوضع النهاري" else "التبديل إلى الوضع الليلي") },
                                    selected = false,
                                    icon = {
                                        Icon(
                                            if (useDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        scope.launch {
                                            drawerState.close()
                                            val next = if (useDarkTheme) ThemePreference.LIGHT else ThemePreference.DARK
                                            themePrefsRepo.setThemePreference(next)
                                        }
                                    }
                                )

                                NavigationDrawerItem(
                                    label = { Text(stringResource(R.string.settings_title)) },
                                    selected = false,
                                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    onClick = {
                                        scope.launch {
                                            drawerState.close()
                                            showSettings = true
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                ) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        if (currentRoute != "agro_live") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 2.dp,
                            shadowElevation = 2.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                            CenterAlignedTopAppBar(
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = Color.Transparent
                                ),
                                title = {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = "AgroPro",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.3.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = agroText("الزراعة الذكية"),
                                            style = MaterialTheme.typography.labelSmall,
                                            letterSpacing = 1.1.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                navigationIcon = {
                                    ColorOsIconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = agroText("فتح القائمة الرئيسية"),
                                        modifier = Modifier.size(48.dp).testTag("top_menu_button")
                                    )
                                },
                                actions = {
                                    ColorOsIconButton(
                                        onClick = { showReminders = true },
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = agroText("التنبيهات والتذكيرات"),
                                        modifier = Modifier.testTag("top_notifications_button")
                                    )
                                    ColorOsIconButton(
                                        onClick = { showCalendar = true },
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = agroText("التقويم الزراعي"),
                                        modifier = Modifier.testTag("top_calendar_button")
                                    )
                                }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                            }
                        }
                        }
                    },
                    bottomBar = {
                        if (!useNavigationRail && currentRoute != "agro_live") {
                            AgroBottomNavigationBar(
                                destinations = destinations,
                                currentRoute = currentRoute,
                                onSelectDestination = { dest ->
                                    if (currentRoute != dest.route) {
                                        navController.navigate(dest.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                onSelectSmartFarm = {
                                    if (currentRoute != "smart_farm") {
                                        navController.navigate("smart_farm") {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = innerPadding.calculateTopPadding(),
                                bottom = innerPadding.calculateBottomPadding()
                            )
                    ) {
                        if (useNavigationRail && currentRoute != "agro_live") {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                destinations.forEach { dest ->
                                    val selected = currentRoute == dest.route || (currentRoute == AgriDestination.FertilizerCalculator.route && dest.route == AgriDestination.Calculator.route)
                                    val label = stringResource(dest.labelRes)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = AgriDestination.PlantDoctor.route,
                            modifier = Modifier.weight(1f),
                            enterTransition = {
                                val fromIndex = destinations.indexOfFirst { it.route == initialState.destination.route }
                                val toIndex = destinations.indexOfFirst { it.route == targetState.destination.route }
                                val direction = if (toIndex >= fromIndex) -1 else 1
                                slideInHorizontally(
                                    animationSpec = tween(durationMillis = 420, easing = UltraSmoothEasing),
                                    initialOffsetX = { fullWidth -> direction * (fullWidth / 10) }
                                ) + fadeIn(
                                    animationSpec = tween(durationMillis = 360, easing = UltraSmoothEasing)
                                ) + scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = tween(durationMillis = 420, easing = UltraSmoothEasing)
                                )
                            },
                            exitTransition = {
                                val fromIndex = destinations.indexOfFirst { it.route == initialState.destination.route }
                                val toIndex = destinations.indexOfFirst { it.route == targetState.destination.route }
                                val direction = if (toIndex >= fromIndex) 1 else -1
                                slideOutHorizontally(
                                    animationSpec = tween(durationMillis = 380, easing = UltraSmoothEasing),
                                    targetOffsetX = { fullWidth -> direction * (fullWidth / 12) }
                                ) + fadeOut(
                                    animationSpec = tween(durationMillis = 300, easing = UltraSmoothEasing)
                                ) + scaleOut(
                                    targetScale = 0.992f,
                                    animationSpec = tween(durationMillis = 380, easing = UltraSmoothEasing)
                                )
                            },
                            popEnterTransition = {
                                val fromIndex = destinations.indexOfFirst { it.route == initialState.destination.route }
                                val toIndex = destinations.indexOfFirst { it.route == targetState.destination.route }
                                val direction = if (toIndex >= fromIndex) -1 else 1
                                slideInHorizontally(
                                    animationSpec = tween(durationMillis = 420, easing = UltraSmoothEasing),
                                    initialOffsetX = { fullWidth -> direction * (fullWidth / 10) }
                                ) + fadeIn(
                                    animationSpec = tween(durationMillis = 360, easing = UltraSmoothEasing)
                                ) + scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = tween(durationMillis = 420, easing = UltraSmoothEasing)
                                )
                            },
                            popExitTransition = {
                                val fromIndex = destinations.indexOfFirst { it.route == initialState.destination.route }
                                val toIndex = destinations.indexOfFirst { it.route == targetState.destination.route }
                                val direction = if (toIndex >= fromIndex) 1 else -1
                                slideOutHorizontally(
                                    animationSpec = tween(durationMillis = 380, easing = UltraSmoothEasing),
                                    targetOffsetX = { fullWidth -> direction * (fullWidth / 12) }
                                ) + fadeOut(
                                    animationSpec = tween(durationMillis = 300, easing = UltraSmoothEasing)
                                ) + scaleOut(
                                    targetScale = 0.992f,
                                    animationSpec = tween(durationMillis = 380, easing = UltraSmoothEasing)
                                )
                            }
                        ) {
                            composable(AgriDestination.PlantDoctor.route) {
                                PlantDoctorScreen(
                                    viewModel = plantDoctorViewModel,
                                    onOpenLiveAssistant = { navController.navigate("agro_live") },
                                    onOpenInNpkCalculator = { cropNameAr, diseaseNameAr ->
                                        fertilizerCalculatorViewModel.applyDiagnosisContext(cropNameAr, diseaseNameAr)
                                        navController.navigate(AgriDestination.FertilizerCalculator.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },

                                )
                            }
                            composable("agro_live") {
                                AgroLiveScreen(
                                    viewModel = agroLiveViewModel,
                                    onClose = { navController.popBackStack() }
                                )
                            }
                            composable("agri_weather") {
                                AgriWeatherScreen()
                            }
                            composable("smart_farm") {
                                SmartFarmScreen(farmDao = database.smartFarmDao(), farmNdviDao = database.farmNdviDao())
                            }
                            composable(AgriDestination.FertilizerCalculator.route) {
                                UnifiedAgronomyScreen(
                                    calculatorViewModel = calculatorViewModel,
                                    fertilizerViewModel = fertilizerCalculatorViewModel,
                                    initialNpkMode = true
                                )
                            }
                            composable(AgriDestination.Calculator.route) {
                                UnifiedAgronomyScreen(
                                    calculatorViewModel = calculatorViewModel,
                                    fertilizerViewModel = fertilizerCalculatorViewModel
                                )
                            }
                            composable(AgriDestination.Encyclopedia.route) {
                                EncyclopediaScreen(viewModel = encyclopediaViewModel)
                            }
                            composable(AgriDestination.Notebook.route) {
                                NotebookScreen(viewModel = notebookViewModel)
                            }
                        }
                    }
                }

                if (showReminders) {
                    RemindersDialog(onDismiss = { showReminders = false })
                }
                if (showCalendar) {
                    AgriCalendarDialog(onDismiss = { showCalendar = false })
                }
                if (showSettings) {
                    AgroProSettingsDialog(
                        themePreference = themePref,
                        onThemeChange = { themePrefsRepo.setThemePreference(it) },
                        onLanguageChange = { language ->
                            com.example.LocaleHelper.setLocale(context, language)
                            (context as? Activity)?.recreate()
                        },
                        onDismiss = { showSettings = false }
                    )
                }
                }
                if (showSplash) {
                    AgroProSplash(onFinished = { showSplash = false })
                }
            }
        }
    }
}



@Composable
private fun AgroProSplash(onFinished: () -> Unit) {
    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        contentVisible = true
        delay(1900)
        contentVisible = false
        delay(420)
        onFinished()
    }
    val contentAlpha by animateFloatAsState(if (contentVisible) 1f else 0f, tween(420, easing = UltraSmoothEasing), label = "SplashContentAlpha")
    val contentScale by animateFloatAsState(if (contentVisible) 1f else 0.82f, tween(720, easing = UltraSmoothEasing), label = "SplashContentScale")
    Box(modifier = Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF8A6849), Color(0xFF493729), Color(0xFF211A14)))), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.graphicsLayer {
            alpha = contentAlpha
            scaleX = contentScale
            scaleY = contentScale
        }) {
            Image(painter = painterResource(id = R.drawable.agripro_brand_mark), contentDescription = "AgroPro", modifier = Modifier.size(164.dp))
            Spacer(modifier = Modifier.height(18.dp))
            Text(text = "AgroPro", color = Color(0xFFF5EBDD), fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "SMART AGRICULTURE", color = Color(0xFFD5B38C), fontSize = 11.sp, letterSpacing = 3.sp)
        }
    }
}

@Composable
private fun AgroBottomNavigationBar(
    destinations: List<AgriDestination>,
    currentRoute: String,
    onSelectDestination: (AgriDestination) -> Unit,
    onSelectSmartFarm: () -> Unit
) {
    val barShape = RoundedCornerShape(28.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .height(88.dp)
            .clip(barShape),
        shape = barShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f)),
        tonalElevation = 2.dp,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEachIndexed { index, dest ->
                val selected = currentRoute == dest.route || (currentRoute == AgriDestination.FertilizerCalculator.route && dest.route == AgriDestination.Calculator.route)
                val label = stringResource(dest.labelRes)
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.92f else 1f,
                    animationSpec = tween(durationMillis = if (pressed) 100 else 220, easing = UltraSmoothEasing),
                    label = "QuickAccessPressScale"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 220),
                    label = "QuickAccessContentColor"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectDestination(dest) }
                        )
                        .testTag(dest.testTag)
                        .graphicsLayer { scaleX = scale; scaleY = scale },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (selected) 42.dp else 36.dp)
                            .clip(RoundedCornerShape(if (selected) 15.dp else 12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = label,
                            tint = contentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = label,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = contentColor
                    )
                }
            }

            val smartFarmSelected = currentRoute == "smart_farm"
            val smartFarmInteraction = remember { MutableInteractionSource() }
            val smartFarmPressed by smartFarmInteraction.collectIsPressedAsState()
            val smartFarmScale by animateFloatAsState(
                targetValue = if (smartFarmPressed) 0.92f else 1f,
                animationSpec = tween(durationMillis = if (smartFarmPressed) 100 else 220, easing = UltraSmoothEasing),
                label = "SmartFarmPressScale"
            )
            val smartFarmColor by animateColorAsState(
                targetValue = if (smartFarmSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(durationMillis = 220),
                label = "SmartFarmContentColor"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(
                        interactionSource = smartFarmInteraction,
                        indication = null,
                        onClick = onSelectSmartFarm
                    )
                    .testTag("nav_smart_farm")
                    .graphicsLayer { scaleX = smartFarmScale; scaleY = smartFarmScale },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (smartFarmSelected) MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Eco,
                        contentDescription = agroText("المزرعة"),
                        tint = smartFarmColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = agroText("المزرعة"),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = if (smartFarmSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = smartFarmColor
                )
            }
        }
    }
}

@Composable
private fun ColorOsIconButton(
    onClick: () -> Unit,
    imageVector: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(
            durationMillis = if (pressed) 100 else 220,
            easing = UltraSmoothEasing
        ),
        label = "ColorOSIconButtonPress"
    )
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(46.dp)
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                spotColor = Color.Black.copy(alpha = 0.12f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.58f),
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.34f)
                    )
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.38f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        interactionSource = interactionSource
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary
        )
    }
}
