package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.util.Consumer
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.billing.PawMatesBillingManager
import com.example.data.model.DogPark
import com.example.data.model.PetMatch
import com.example.data.repository.PawMatesRepository
import com.example.data.repository.attemptAutoSignIn
import com.example.data.repository.signOut
import com.example.notifications.PawMatesNotificationHelper
import com.example.ui.screens.ActivityTrackerScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.MyPetScreen
import com.example.ui.screens.ParkMeetupsScreen
import com.example.ui.screens.ScheduleMeetupSheet
import com.example.ui.theme.PawMatesTheme
import com.example.ui.viewmodel.PawMatesViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object PawMatesRoutes {
    const val DISCOVER = "discover"
    const val MATCHES = "matches"
    const val MEETUPS = "meetups"
    const val ACTIVITY = "activity"
    const val MY_PET = "my_pet"
    const val CHAT_PATTERN = "chat/{roomId}"

    fun chatRoute(roomId: String): String = "chat/$roomId"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.ai.configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            PawMatesTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingNotificationRoute by remember {
        mutableStateOf(
            activity?.intent?.getStringExtra(PawMatesNotificationHelper.EXTRA_TARGET_ROUTE)
        )
    }

    DisposableEffect(activity) {
        val intentListener = Consumer<Intent> { newIntent ->
            val route = newIntent.getStringExtra(PawMatesNotificationHelper.EXTRA_TARGET_ROUTE)
            if (!route.isNullOrBlank()) {
                pendingNotificationRoute = route
            }
        }
        activity?.addOnNewIntentListener(intentListener)
        onDispose {
            activity?.removeOnNewIntentListener(intentListener)
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Pet Owner"
        val email = user.email ?: ""
        key(uid) {
            AuthenticatedShell(
                currentUserId = uid,
                userDisplayName = displayName,
                userEmail = email,
                pendingNotificationRoute = pendingNotificationRoute,
                onConsumeNotificationRoute = {
                    pendingNotificationRoute = null
                    activity?.intent?.removeExtra(PawMatesNotificationHelper.EXTRA_TARGET_ROUTE)
                },
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    pendingNotificationRoute: String?,
    onConsumeNotificationRoute: () -> Unit,
    onSignOut: () -> Unit
) {
    val viewModel: PawMatesViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PawMatesViewModel(
                    repository = PawMatesRepository(db),
                    currentUserId = currentUserId,
                    ownerDisplayName = userDisplayName,
                    appContext = app.applicationContext
                )
            }
        }
    )

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val billingManager = remember(context.applicationContext) {
        PawMatesBillingManager(context.applicationContext)
    }

    DisposableEffect(billingManager, lifecycleOwner) {
        billingManager.startConnection()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                billingManager.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            billingManager.destroy()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: PawMatesRoutes.DISCOVER
    val snackbarHostState = remember { SnackbarHostState() }

    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val matchRoomsState by viewModel.matchRoomsState.collectAsStateWithLifecycle()
    val meetupsState by viewModel.meetupsState.collectAsStateWithLifecycle()
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
    val nearbyParks by viewModel.nearbyParks.collectAsStateWithLifecycle()

    val isInChat = currentRoute.startsWith("chat/")
    val matchCount = (matchRoomsState as? UiState.Success)?.data?.size
        ?: (matchesState as? UiState.Success)?.data?.size
        ?: 0
    val activeMeetupCount = (meetupsState as? UiState.Success)?.data?.count { it.status == "scheduled" } ?: 0

    var showMeetupSheet by remember { mutableStateOf(false) }
    var meetupInitialMatch by remember { mutableStateOf<PetMatch?>(null) }
    var meetupInitialPark by remember { mutableStateOf<DogPark?>(null) }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(navBackStackEntry) {
        val activeRoom = if (navBackStackEntry?.destination?.route == PawMatesRoutes.CHAT_PATTERN) {
            navBackStackEntry?.arguments?.getString("roomId")
        } else {
            null
        }
        viewModel.setActiveChatRoomId(activeRoom)
    }

    val destinations = remember {
        listOf(
            NavDestinationItem(
                route = PawMatesRoutes.DISCOVER,
                label = "Discover",
                selectedIcon = Icons.Rounded.Explore,
                unselectedIcon = Icons.Outlined.Explore,
                testTag = "nav_discover"
            ),
            NavDestinationItem(
                route = PawMatesRoutes.MATCHES,
                label = "Matches",
                selectedIcon = Icons.Rounded.Favorite,
                unselectedIcon = Icons.Outlined.FavoriteBorder,
                testTag = "nav_matches"
            ),
            NavDestinationItem(
                route = PawMatesRoutes.MEETUPS,
                label = "Meetups",
                selectedIcon = Icons.Rounded.Park,
                unselectedIcon = Icons.Outlined.Park,
                testTag = "nav_meetups"
            ),
            NavDestinationItem(
                route = PawMatesRoutes.ACTIVITY,
                label = "Activity",
                selectedIcon = Icons.Rounded.BarChart,
                unselectedIcon = Icons.Outlined.BarChart,
                testTag = "nav_activity"
            ),
            NavDestinationItem(
                route = PawMatesRoutes.MY_PET,
                label = "My Pet",
                selectedIcon = Icons.Rounded.Pets,
                unselectedIcon = Icons.Outlined.Pets,
                testTag = "nav_my_pet"
            )
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingNotificationRoute) {
        val targetRoute = pendingNotificationRoute ?: return@LaunchedEffect
        when {
            targetRoute == PawMatesRoutes.MATCHES -> navigateToTab(PawMatesRoutes.MATCHES)
            targetRoute.startsWith("chat/") -> {
                navController.navigate(targetRoute) {
                    launchSingleTop = true
                }
            }
        }
        onConsumeNotificationRoute()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isWideScreen && !isInChat) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    DestinationBadgeIcon(
                                        dest = dest,
                                        selected = selected,
                                        matchCount = matchCount,
                                        meetupCount = activeMeetupCount
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (isWideScreen && !isInChat) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    DestinationBadgeIcon(
                                        dest = dest,
                                        selected = selected,
                                        matchCount = matchCount,
                                        meetupCount = activeMeetupCount
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = PawMatesRoutes.DISCOVER
                    ) {
                        composable(PawMatesRoutes.DISCOVER) {
                            DiscoverScreen(
                                viewModel = viewModel,
                                onOpenChat = { roomId ->
                                    navController.navigate(PawMatesRoutes.chatRoute(roomId))
                                },
                                onOpenScheduleMeetup = { match, park ->
                                    meetupInitialMatch = match
                                    meetupInitialPark = park
                                    showMeetupSheet = true
                                },
                                onOpenMyPet = { navigateToTab(PawMatesRoutes.MY_PET) }
                            )
                        }
                        composable(PawMatesRoutes.MATCHES) {
                            MatchesScreen(
                                viewModel = viewModel,
                                onNavigateDiscover = { navigateToTab(PawMatesRoutes.DISCOVER) },
                                onOpenChat = { roomId ->
                                    navController.navigate(PawMatesRoutes.chatRoute(roomId))
                                },
                                onScheduleMeetupForMatch = { match ->
                                    meetupInitialMatch = match
                                    meetupInitialPark = nearbyParks.firstOrNull()
                                    showMeetupSheet = true
                                }
                            )
                        }
                        composable(PawMatesRoutes.MEETUPS) {
                            ParkMeetupsScreen(
                                viewModel = viewModel,
                                onOpenNewMeetupSheet = {
                                    val roomMatch = (matchRoomsState as? UiState.Success)?.data
                                        ?.firstOrNull { it.mutualConfirmed }
                                        ?.toPetMatch(currentUserId)
                                        ?: (matchRoomsState as? UiState.Success)?.data?.firstOrNull()
                                            ?.toPetMatch(currentUserId)
                                    meetupInitialMatch = roomMatch
                                        ?: (matchesState as? UiState.Success)?.data?.firstOrNull()
                                    meetupInitialPark = nearbyParks.firstOrNull()
                                    showMeetupSheet = true
                                }
                            )
                        }
                        composable(PawMatesRoutes.ACTIVITY) {
                            ActivityTrackerScreen(
                                viewModel = viewModel
                            )
                        }
                        composable(PawMatesRoutes.MY_PET) {
                            MyPetScreen(
                                viewModel = viewModel,
                                userDisplayName = userDisplayName,
                                userEmail = userEmail,
                                onSignOut = onSignOut,
                                billingManager = billingManager
                            )
                        }
                        composable(
                            route = PawMatesRoutes.CHAT_PATTERN,
                            arguments = listOf(navArgument("roomId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val roomId = backStackEntry.arguments?.getString("roomId").orEmpty()
                            ChatScreen(
                                roomId = roomId,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onPlanMeetup = { match ->
                                    meetupInitialMatch = match
                                    meetupInitialPark = nearbyParks.firstOrNull()
                                    showMeetupSheet = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMeetupSheet) {
        val roomMatches = (matchRoomsState as? UiState.Success)?.data
            ?.map { it.toPetMatch(currentUserId) }
            .orEmpty()
        val availableMatches = roomMatches.ifEmpty {
            (matchesState as? UiState.Success)?.data.orEmpty()
        }
        ScheduleMeetupSheet(
            centerLocation = currentLocation,
            availableMatches = availableMatches,
            nearbyParks = nearbyParks,
            initialMatch = meetupInitialMatch,
            initialPark = meetupInitialPark,
            onDismiss = { showMeetupSheet = false },
            onConfirmSchedule = { match, park, scheduledAtMillis, activity, checkedSafetyIds, notes ->
                viewModel.scheduleParkMeetup(
                    match = match,
                    park = park,
                    scheduledAtMillis = scheduledAtMillis,
                    activity = activity,
                    checkedSafetyIds = checkedSafetyIds,
                    notes = notes
                ) { ok ->
                    showMeetupSheet = false
                    if (ok && !isInChat) {
                        navigateToTab(PawMatesRoutes.MEETUPS)
                    }
                }
            }
        )
    }
}

@Composable
private fun DestinationBadgeIcon(
    dest: NavDestinationItem,
    selected: Boolean,
    matchCount: Int,
    meetupCount: Int
) {
    val badgeNum = when (dest.route) {
        PawMatesRoutes.MATCHES -> matchCount
        PawMatesRoutes.MEETUPS -> meetupCount
        else -> 0
    }
    BadgedBox(
        badge = {
            if (badgeNum > 0) {
                Badge { Text("$badgeNum") }
            }
        }
    ) {
        Icon(
            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = dest.label
        )
    }
}
