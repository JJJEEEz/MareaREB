package com.example.reb

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.reb.data.local.AppDatabase
import com.example.reb.data.remote.SupabaseClientProvider
import com.example.reb.data.repository.ProfileRepository
import com.example.reb.data.repository.SecurityPlanRepository
import com.example.reb.data.repository.TrackerRepository
import com.example.reb.ui.auth.AuthScreen
import com.example.reb.ui.auth.AuthViewModel
import com.example.reb.ui.dashboard.DashboardScreen
import com.example.reb.ui.profile.ProfileScreen
import com.example.reb.ui.profile.ProfileViewModel
import com.example.reb.ui.security.SecurityPlanScreen
import com.example.reb.ui.security.SecurityPlanViewModel
import com.example.reb.ui.theme.REBTheme
import com.example.reb.ui.tracker.DailyTrackerScreen
import com.example.reb.ui.tracker.TrackerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val pendingNavigationTab = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (intent?.getStringExtra("NAVIGATE_TO") == "SECURITY_PLAN") {
            pendingNavigationTab.value = 2
        }

        val db = AppDatabase.getDatabase(applicationContext)
        val supabase = SupabaseClientProvider.client

        val trackerRepo = TrackerRepository(db.dailyRecordDao(), db.medicationDao(), db.medicationLogDao(), supabase)
        val securityRepo = SecurityPlanRepository(db.securityPlanDao(), db.emergencyContactDao(), supabase)
        val profileRepo = ProfileRepository(db.userProfileDao(), supabase)

        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(TrackerViewModel::class.java) -> TrackerViewModel(trackerRepo) as T
                    modelClass.isAssignableFrom(SecurityPlanViewModel::class.java) -> SecurityPlanViewModel(securityRepo) as T
                    modelClass.isAssignableFrom(ProfileViewModel::class.java) -> ProfileViewModel(profileRepo) as T
                    modelClass.isAssignableFrom(AuthViewModel::class.java) -> AuthViewModel() as T
                    else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }
        val viewModelProvider = ViewModelProvider(this, factory)
        val trackerViewModel = viewModelProvider[TrackerViewModel::class.java]
        val securityViewModel = viewModelProvider[SecurityPlanViewModel::class.java]
        val profileViewModel = viewModelProvider[ProfileViewModel::class.java]
        val authViewModel = viewModelProvider[AuthViewModel::class.java]
        authViewModelRef = authViewModel
        authViewModel.handleDeepLink(intent)

        setContent {
            REBTheme {
                val authState by authViewModel.uiState.collectAsState()
                var activeUserId by remember { mutableStateOf<String?>(null) }
                var isInitialLoading by remember { mutableStateOf(true) }

                val sharedPrefs = remember { applicationContext.getSharedPreferences("reb_user_session", android.content.Context.MODE_PRIVATE) }

                LaunchedEffect(authState.currentUserId, authState.isAuthenticated, authState.isGuest, authState.isCheckingSession) {
                    if (authState.isCheckingSession) return@LaunchedEffect

                    if (authState.isAuthenticated) {
                        isInitialLoading = true
                        val currentUserId = authState.currentUserId ?: if (authState.isGuest) "guest" else null
                        if (currentUserId != null) {
                            val lastUserId = sharedPrefs.getString("last_user_id", null)
                            // Only clear local tables if actively switching between two distinct registered user accounts
                            if (lastUserId != null && lastUserId != currentUserId && lastUserId != "guest") {
                                withContext(Dispatchers.IO) {
                                    db.clearAllTables()
                                }
                            }
                            trackerViewModel.setActiveUser(currentUserId)
                            if (!authState.isGuest) {
                                coroutineScope {
                                    launch { profileRepo.syncUnsyncedData() }
                                    launch { securityRepo.syncUnsyncedData() }
                                    launch { trackerRepo.syncUnsyncedData() }
                                }
                                coroutineScope {
                                    launch { profileRepo.fetchFromRemote() }
                                    launch { securityRepo.fetchFromRemote() }
                                    launch { trackerRepo.fetchFromRemote() }
                                }
                                if (authState.isNewRegistration && authState.name.isNotBlank() && profileRepo.getUserProfileOnce() == null) {
                                    profileRepo.saveUserProfile(
                                        com.example.reb.data.local.entity.UserProfile(
                                            id = 1,
                                            patientName = authState.name.trim(),
                                            patientPhone = "",
                                            doctorName = "",
                                            therapistName = "",
                                            pharmacyName = ""
                                        )
                                    )
                                }
                            }
                            // Wait until the initial Room database state is fully loaded in memory for both tracker and profile
                            trackerViewModel.uiState.filter { it.isInitialLoaded }.first()
                            profileViewModel.uiState.filter { it.isInitialLoaded }.first()
                            sharedPrefs.edit().putString("last_user_id", currentUserId).apply()
                        }
                        isInitialLoading = false
                    } else {
                        trackerViewModel.setActiveUser("guest")
                        val lastUserId = sharedPrefs.getString("last_user_id", null)
                        if (lastUserId != null && lastUserId != "guest") {
                            withContext(Dispatchers.IO) {
                                db.clearAllTables()
                            }
                            sharedPrefs.edit().remove("last_user_id").apply()
                        }
                        isInitialLoading = false
                    }
                }

                val isShowingLoading = authState.isCheckingSession || authState.isLoading || (authState.isAuthenticated && isInitialLoading)

                if (isShowingLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            com.example.reb.ui.common.GlowingFishLoader(size = 170.dp, showNativeGlow = true)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Cargando santuario...",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else if (!authState.isAuthenticated) {
                    AuthScreen(
                        viewModel = authViewModel,
                        onAuthSuccess = { /* Handled reactively */ }
                    )
                } else {

                    val initialTab = when {
                        pendingNavigationTab.value != null -> pendingNavigationTab.value!!
                        authState.isNewRegistration -> 3
                        else -> 0
                    }
                    var selectedTab by remember { mutableIntStateOf(initialTab) }
                    LaunchedEffect(pendingNavigationTab.value) {
                        pendingNavigationTab.value?.let { targetTab ->
                            selectedTab = targetTab
                            pendingNavigationTab.value = null
                        }
                    }
                    var showGuideModal by remember { mutableStateOf(false) }
                    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                    val scope = rememberCoroutineScope()

                    if (showGuideModal) {
                        com.example.reb.ui.guide.MoodGuideModal(
                            onDismissRequest = { showGuideModal = false }
                        )
                    }

                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Menú Principal",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (authState.isGuest) "Modo Invitado (Local)" else (authState.name.ifEmpty { " " }),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider()
                                Spacer(modifier = Modifier.height(8.dp))
                                NavigationDrawerItem(
                                    label = { Text("Dashboard") },
                                    selected = selectedTab == 1,
                                    icon = { Icon(Icons.Default.BarChart, contentDescription = "Dashboard") },
                                    onClick = {
                                        selectedTab = 1
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                                NavigationDrawerItem(
                                    label = { Text("Configuración") },
                                    selected = selectedTab == 3,
                                    icon = { Icon(Icons.Default.Settings, contentDescription = "Configuración") },
                                    onClick = {
                                        selectedTab = 3
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                                NavigationDrawerItem(
                                    label = { Text("Guía del Ánimo") },
                                    selected = false,
                                    icon = { Icon(Icons.Default.MenuBook, contentDescription = "Guía del Ánimo") },
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        showGuideModal = true
                                    },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                
                                // Composite marine animation: ocean bed + shoal of fish + animated crab
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(135.dp)
                                        .clipToBounds(),
                                    contentAlignment = androidx.compose.ui.Alignment.BottomStart
                                ) {
                                    // 1. Background layer: Ocean bed
                                    val oceanComp by com.airbnb.lottie.compose.rememberLottieComposition(
                                        com.airbnb.lottie.compose.LottieCompositionSpec.RawRes(R.raw.ocean_bed)
                                    )
                                    com.airbnb.lottie.compose.LottieAnimation(
                                        composition = oceanComp,
                                        iterations = com.airbnb.lottie.compose.LottieConstants.IterateForever,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(135.dp),
                                        contentScale = androidx.compose.ui.layout.ContentScale.FillBounds
                                    )

                                    // 2. Midground layer: Shoal of fish swimming horizontally
                                    val fishComp by com.airbnb.lottie.compose.rememberLottieComposition(
                                        com.airbnb.lottie.compose.LottieCompositionSpec.RawRes(R.raw.shoal_of_fish)
                                    )
                                    com.airbnb.lottie.compose.LottieAnimation(
                                        composition = fishComp,
                                        iterations = com.airbnb.lottie.compose.LottieConstants.IterateForever,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(95.dp)
                                            .align(androidx.compose.ui.Alignment.TopCenter)
                                            .offset(y = 5.dp),
                                        contentScale = androidx.compose.ui.layout.ContentScale.FillWidth
                                    )

                                    // 3. Foreground layer: Walking crab walking across the divider line
                                    val crabWidth = 56.dp
                                    val maxTravel = (maxWidth - crabWidth).coerceAtLeast(0.dp)
                                    val infiniteTransition = rememberInfiniteTransition(label = "crabWalk")
                                    val progress by infiniteTransition.animateFloat(
                                        initialValue = 0f,
                                        targetValue = 1f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "crabPosition"
                                    )

                                    val crabComp by com.airbnb.lottie.compose.rememberLottieComposition(
                                        com.airbnb.lottie.compose.LottieCompositionSpec.RawRes(R.raw.dancing_crab)
                                    )
                                    com.airbnb.lottie.compose.LottieAnimation(
                                        composition = crabComp,
                                        iterations = com.airbnb.lottie.compose.LottieConstants.IterateForever,
                                        modifier = Modifier
                                            .offset(x = maxTravel * progress, y = 18.dp)
                                            .size(crabWidth)
                                    )
                                }
                                
                                HorizontalDivider()
                                NavigationDrawerItem(
                                    label = { Text("Cerrar sesión") },
                                    selected = false,
                                    icon = { Icon(Icons.Default.ExitToApp, contentDescription = "Cerrar sesión") },
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        authViewModel.logout(
                                            onBeforeSignOut = {
                                                if (!authState.isGuest) {
                                                    profileRepo.syncUnsyncedData()
                                                    securityRepo.syncUnsyncedData()
                                                    trackerRepo.syncUnsyncedData()
                                                }
                                            }
                                        )
                                    },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    ) {
                        Scaffold(
                            floatingActionButton = {
                                if (selectedTab != 1 && selectedTab != 3) {
                                    FloatingActionButton(
                                        onClick = { showGuideModal = true },
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        shape = androidx.compose.foundation.shape.CircleShape,
                                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.MenuBook,
                                            contentDescription = "Guía Clínica del Ánimo"
                                        )
                                    }
                                }
                            },
                            bottomBar = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clipToBounds(),
                                    contentAlignment = androidx.compose.ui.Alignment.BottomCenter
                                ) {
                                    val flowComp by com.airbnb.lottie.compose.rememberLottieComposition(
                                        com.airbnb.lottie.compose.LottieCompositionSpec.RawRes(R.raw.water_flow)
                                    )
                                    com.airbnb.lottie.compose.LottieAnimation(
                                        composition = flowComp,
                                        iterations = com.airbnb.lottie.compose.LottieConstants.IterateForever,
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clipToBounds(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.FillBounds
                                    )
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                        tonalElevation = 0.dp
                                    ) {
                                        NavigationBarItem(
                                            selected = selectedTab == 0,
                                            onClick = { selectedTab = 0 },
                                            icon = { Icon(Icons.Default.EditCalendar, contentDescription = "Registro") },
                                            label = { Text("Registro", fontWeight = FontWeight.SemiBold) }
                                        )
                                        NavigationBarItem(
                                            selected = selectedTab == 2,
                                            onClick = { selectedTab = 2 },
                                            icon = { Icon(Icons.Default.Security, contentDescription = "Seguridad") },
                                            label = { Text("Seguridad", fontWeight = FontWeight.SemiBold) }
                                        )
                                        NavigationBarItem(
                                            selected = drawerState.isOpen,
                                            onClick = {
                                                scope.launch {
                                                    if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                                }
                                            },
                                            icon = { Icon(Icons.Default.Menu, contentDescription = "Menú") },
                                            label = { Text("Menú", fontWeight = FontWeight.SemiBold) }
                                        )
                                    }
                                }
                            }
                        ) { padding ->
                            when (selectedTab) {
                                0 -> DailyTrackerScreen(profileViewModel = profileViewModel, viewModel = trackerViewModel, modifier = Modifier.padding(padding))
                                1 -> DashboardScreen(
                                    viewModel = trackerViewModel,
                                    profileViewModel = profileViewModel,
                                    onOpenGuide = { showGuideModal = true },
                                    modifier = Modifier.padding(padding)
                                )
                                2 -> SecurityPlanScreen(viewModel = securityViewModel, modifier = Modifier.padding(padding))
                                3 -> ProfileScreen(
                                    profileViewModel = profileViewModel, 
                                    securityViewModel = securityViewModel,
                                    onOpenGuide = { showGuideModal = true },
                                    modifier = Modifier.padding(padding)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private var authViewModelRef: AuthViewModel? = null

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getStringExtra("NAVIGATE_TO") == "SECURITY_PLAN") {
            pendingNavigationTab.value = 2
        }
        authViewModelRef?.handleDeepLink(intent)
    }
}