package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.sports.feature.auth.AuthUiState
import com.example.sports.feature.auth.AuthViewModel
import com.example.sports.feature.auth.LoginScreen
import com.example.sports.feature.details.SportDetailsScreen
import com.example.sports.feature.details.SportDetailsViewModel
import com.example.sports.feature.home.HomeScreen
import com.example.sports.feature.home.HomeViewModel
import com.example.sports.feature.profile.ProfileScreen
import com.example.sports.feature.record.RecordScreen
import com.example.sports.feature.record.RecordViewModel
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppEntry()
            }
        }
    }
}

// Navigation screen routes
object NavRoutes {
    const val AUTH = "auth_screen"
    const val DASHBOARD = "dashboard_screen"
    const val RECORD = "record_screen"
    const val PROFILE = "profile_screen"
    const val SPORT_DETAILS = "details_screen/{recordId}"
    
    fun detailsWithId(id: Int) = "details_screen/$id"
}

@Composable
fun MainAppEntry() {
    val navController = rememberNavController()

    // Setup Shared ViewModels using standard Compose lifecycle handlers
    val authViewModel: AuthViewModel = viewModel()
    val homeViewModel: HomeViewModel = viewModel()
    val recordViewModel: RecordViewModel = viewModel()
    val detailsViewModel: SportDetailsViewModel = viewModel()

    val authState by authViewModel.uiState.collectAsState()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    // Synchronize navigation on Auth state modifications
    LaunchedEffect(authState) {
        if (authState is AuthUiState.Unauthenticated) {
            navController.navigate(NavRoutes.AUTH) {
                popUpTo(0) { inclusive = true }
            }
        } else if (authState is AuthUiState.Authenticated) {
            // Success logged in. Clear stacks and load Dashboard
            navController.navigate(NavRoutes.DASHBOARD) {
                popUpTo(NavRoutes.AUTH) { inclusive = true }
            }
        }
    }

    // Determine bottom-bar display constraints dynamically
    val shouldShowBottomBar = when (currentRoute) {
        NavRoutes.DASHBOARD, NavRoutes.PROFILE -> true
        else -> false
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(SportDarkBg),
        containerColor = SportDarkBg,
        bottomBar = {
            if (shouldShowBottomBar) {
                BottomNavigationBar(
                    currentRoute = currentRoute ?: "",
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SportDarkBg)
        ) {
            NavHost(
                navController = navController,
                startDestination = if (authState is AuthUiState.Authenticated) NavRoutes.DASHBOARD else NavRoutes.AUTH,
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. Authenticate entry screen
                composable(NavRoutes.AUTH) {
                    LoginScreen(
                        viewModel = authViewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // 2. Primary Dashboard list Feed
                composable(NavRoutes.DASHBOARD) {
                    HomeScreen(
                        homeViewModel = homeViewModel,
                        authViewModel = authViewModel,
                        onStartRecording = { sport ->
                            // Trigger GPS Session inside the State machine directly and navigate
                            recordViewModel.startSession(sport)
                            navController.navigate(NavRoutes.RECORD)
                        },
                        onViewDetail = { id ->
                            navController.navigate(NavRoutes.detailsWithId(id))
                        },
                        onNavigateToProfile = {
                            navController.navigate(NavRoutes.PROFILE)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = if (shouldShowBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
                    )
                }

                // 3. Real-Time Tracking Recorder full bleed
                composable(NavRoutes.RECORD) {
                    RecordScreen(
                        recordViewModel = recordViewModel,
                        authViewModel = authViewModel,
                        onNavigateBackToHome = {
                            navController.navigate(NavRoutes.DASHBOARD) {
                                popUpTo(NavRoutes.RECORD) { inclusive = true }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // 4. Detail analyses page
                composable(
                    route = NavRoutes.SPORT_DETAILS,
                    arguments = listOf(navArgument("recordId") { type = NavType.IntType })
                ) { backStackEntry ->
                    val recordId = backStackEntry.arguments?.getInt("recordId") ?: 0
                    SportDetailsScreen(
                        recordId = recordId,
                        detailsViewModel = detailsViewModel,
                        authViewModel = authViewModel,
                        onNavigateBack = {
                            navController.popBackStack()
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // 5. My Profile Dashboard screen
                composable(NavRoutes.PROFILE) {
                    ProfileScreen(
                        authViewModel = authViewModel,
                        homeViewModel = homeViewModel,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = if (shouldShowBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    NavigationBar(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        containerColor = SportCardBg,
        tonalElevation = 8.dp
    ) {
        // Option 1: Home Dashboard Feed
        NavigationBarItem(
            selected = currentRoute == NavRoutes.DASHBOARD,
            onClick = { onNavigate(NavRoutes.DASHBOARD) },
            label = { Text("首页") },
            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Home", modifier = Modifier.size(20.dp)) },
            colors = customNavigationItemColors(),
            modifier = Modifier.testTag("nav_home_tab")
        )

        // Option 3: Quick Start Record Trigger
        NavigationBarItem(
            selected = currentRoute == NavRoutes.RECORD,
            onClick = { onNavigate(NavRoutes.RECORD) },
            label = { Text("记录") },
            icon = { Icon(Icons.Default.DirectionsBike, contentDescription = "Record", modifier = Modifier.size(20.dp)) },
            colors = customNavigationItemColors(),
            modifier = Modifier.testTag("nav_record_tab")
        )

        // Option 4: Personal Settings profile
        NavigationBarItem(
            selected = currentRoute == NavRoutes.PROFILE,
            onClick = { onNavigate(NavRoutes.PROFILE) },
            label = { Text("我的") },
            icon = { Icon(Icons.Default.AccountCircle, contentDescription = "Profile", modifier = Modifier.size(20.dp)) },
            colors = customNavigationItemColors(),
            modifier = Modifier.testTag("nav_profile_tab")
        )
    }
}

@Composable
fun customNavigationItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = SportPrimary,
    selectedTextColor = SportPrimary,
    indicatorColor = SportDivider.copy(alpha = 0.5f),
    unselectedIconColor = SportTextSub,
    unselectedTextColor = SportTextSub
)
