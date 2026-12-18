package com.socialbazar.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.LoginPromptSheet
import com.socialbazar.app.ui.components.SocialBazarBottomBar
import com.socialbazar.app.ui.screens.*

@Composable
fun SocialBazarNavHost(repository: BazarRepository) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var showLoginSheet by remember { mutableStateOf(false) }

    val showBottomBar = currentRoute in NavRoutes.bottomBarRoutes

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                SocialBazarBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { target ->
                        navController.navigate(target) {
                            popUpTo(NavRoutes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavRoutes.SPLASH,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavRoutes.SPLASH) {
                SplashScreen(
                    onFinished = {
                        navController.navigate(NavRoutes.ONBOARDING) {
                            popUpTo(NavRoutes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }
            composable(NavRoutes.ONBOARDING) {
                OnboardingScreen(
                    onFinish = {
                        navController.navigate(NavRoutes.AUTH) {
                            popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }
            composable(NavRoutes.AUTH) {
                AuthScreen(
                    repository = repository,
                    onAuthenticated = {
                        navController.navigate(NavRoutes.HOME) {
                            popUpTo(NavRoutes.AUTH) { inclusive = true }
                        }
                    },
                    onContinueAsGuest = {
                        navController.navigate(NavRoutes.HOME) {
                            popUpTo(NavRoutes.AUTH) { inclusive = true }
                        }
                    }
                )
            }
            composable(NavRoutes.HOME) {
                HomeScreen(
                    repository = repository,
                    onOpenAllPages = { cat -> navController.navigate(NavRoutes.allPages(cat)) },
                    onOpenAllCategories = { navController.navigate(NavRoutes.ALL_CATEGORIES) },
                    onOpenSearch = { navController.navigate(NavRoutes.SEARCH) },
                    onOpenPageDetail = { id -> navController.navigate(NavRoutes.pageDetail(id)) },
                    onOpenSubmitPage = {
                        if (repository.isGuest()) showLoginSheet = true
                        else navController.navigate(NavRoutes.SUBMIT_PAGE)
                    },
                    onOpenAlerts = {
                        if (repository.isGuest()) showLoginSheet = true
                        else navController.navigate(NavRoutes.ALERTS)
                    },
                    onRequireLogin = { showLoginSheet = true }
                )
            }
            composable(NavRoutes.SEARCH) {
                SearchScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onOpenPageDetail = { id -> navController.navigate(NavRoutes.pageDetail(id)) }
                )
            }
            composable(
                route = NavRoutes.ALL_PAGES_WITH_CAT,
                arguments = listOf(navArgument("category") { type = NavType.StringType; nullable = true; defaultValue = null })
            ) { entry ->
                AllPagesScreen(
                    repository = repository,
                    initialCategory = entry.arguments?.getString("category"),
                    onBack = { navController.popBackStack() },
                    onOpenPageDetail = { id -> navController.navigate(NavRoutes.pageDetail(id)) },
                    onRequireLogin = { showLoginSheet = true }
                )
            }
            composable(NavRoutes.TRENDING) {
                TrendingScreen(
                    repository = repository,
                    onOpenPageDetail = { id -> navController.navigate(NavRoutes.pageDetail(id)) },
                    onRequireLogin = { showLoginSheet = true }
                )
            }
            composable(NavRoutes.FAVORITES) {
                FavoritesScreen(
                    repository = repository,
                    onOpenPageDetail = { id -> navController.navigate(NavRoutes.pageDetail(id)) },
                    onExplorePages = { navController.navigate(NavRoutes.ALL_PAGES) },
                    onRequireLogin = { showLoginSheet = true }
                )
            }
            composable(NavRoutes.PROFILE) {
                ProfileScreen(
                    repository = repository,
                    onOpenSubmitPage = { navController.navigate(NavRoutes.SUBMIT_PAGE) },
                    onRequireLogin = { showLoginSheet = true },
                    onSignedOut = {
                        navController.navigate(NavRoutes.AUTH) {
                            popUpTo(NavRoutes.HOME) { inclusive = true }
                        }
                    }
                )
            }
            composable(
                route = NavRoutes.PAGE_DETAIL,
                arguments = listOf(navArgument("pageId") { type = NavType.StringType })
            ) { entry ->
                val pageId = entry.arguments?.getString("pageId") ?: ""
                PageDetailScreen(
                    pageId = pageId,
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onWriteReview = { id -> navController.navigate(NavRoutes.writeReview(id)) },
                    onRequireLogin = { showLoginSheet = true }
                )
            }
            composable(NavRoutes.SUBMIT_PAGE) {
                SubmitPageScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onViewExistingPage = { id -> navController.navigate(NavRoutes.pageDetail(id)) },
                    onSubmitted = { navController.popBackStack() }
                )
            }
            composable(
                route = NavRoutes.WRITE_REVIEW,
                arguments = listOf(navArgument("pageId") { type = NavType.StringType })
            ) { entry ->
                val pageId = entry.arguments?.getString("pageId") ?: ""
                WriteReviewScreen(
                    pageId = pageId,
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onSubmitted = { navController.popBackStack() }
                )
            }
            composable(NavRoutes.ALERTS) {
                AlertsScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onOpenPageDetail = { id -> navController.navigate(NavRoutes.pageDetail(id)) }
                )
            }
        }
    }

    if (showLoginSheet) {
        LoginPromptSheet(
            onSignInClick = {
                showLoginSheet = false
                navController.navigate(NavRoutes.AUTH)
            },
            onDismiss = { showLoginSheet = false }
        )
    }
}
