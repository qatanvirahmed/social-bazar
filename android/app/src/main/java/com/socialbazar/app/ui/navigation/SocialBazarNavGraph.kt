package com.socialbazar.app.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.facebook.CallbackManager
import com.socialbazar.app.R
import com.socialbazar.app.data.repository.AuthRepository
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.LoginPromptModal
import com.socialbazar.app.ui.screens.AlertsScreen
import com.socialbazar.app.ui.screens.AllPagesScreen
import com.socialbazar.app.ui.screens.AuthScreen
import com.socialbazar.app.ui.screens.FavoritesScreen
import com.socialbazar.app.ui.screens.HomeScreen
import com.socialbazar.app.ui.screens.OnboardingScreen
import com.socialbazar.app.ui.screens.PageDetailScreen
import com.socialbazar.app.ui.screens.ProfileScreen
import com.socialbazar.app.ui.screens.SplashScreen
import com.socialbazar.app.ui.screens.SubmitPageScreen
import com.socialbazar.app.ui.screens.WriteReviewScreen
import com.socialbazar.app.ui.theme.BrandOrange
import com.socialbazar.app.ui.theme.BrandOrangeContainer
import com.socialbazar.app.ui.theme.SurfaceWhite
import com.socialbazar.app.ui.theme.TextMuted

private data class BottomNavItem(
    val route: String,
    val labelRes: Int,
    val iconRes: Int,
    val requiresAuth: Boolean = false
)

private val bottomItems = listOf(
    BottomNavItem(Routes.HOME, R.string.nav_home, R.drawable.ic_home),
    BottomNavItem(Routes.TRENDING, R.string.nav_trending, R.drawable.ic_trending),
    BottomNavItem(Routes.ALERTS, R.string.nav_alerts, R.drawable.ic_alerts, requiresAuth = true),
    BottomNavItem(Routes.FAVORITES, R.string.nav_favorites, R.drawable.ic_favorite_border, requiresAuth = true),
    BottomNavItem(Routes.PROFILE, R.string.nav_profile, R.drawable.ic_profile)
)

@Composable
fun SocialBazarNavGraph(facebookCallbackManager: CallbackManager) {
    val navController = rememberNavController()
    val authRepo = remember { AuthRepository() }
    val bazarRepo = remember { BazarRepository() }
    var showLoginModal by remember { mutableStateOf(false) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomItems.any { it.route == currentRoute } || currentRoute == Routes.ALL_PAGES

    fun requireAuthOrExecute(action: () -> Unit) {
        if (authRepo.isSignedIn) {
            action()
        } else {
            showLoginModal = true
        }
    }

    if (showLoginModal) {
        LoginPromptModal(
            onDismiss = { showLoginModal = false },
            onGoToLogin = {
                showLoginModal = false
                navController.navigate(Routes.AUTH)
            }
        )
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = SurfaceWhite) {
                    bottomItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (item.requiresAuth && !authRepo.isSignedIn) {
                                    showLoginModal = true
                                } else {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    painter = painterResource(item.iconRes),
                                    contentDescription = stringResource(item.labelRes),
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = { Text(stringResource(item.labelRes)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandOrange,
                                selectedTextColor = BrandOrange,
                                indicatorColor = BrandOrangeContainer,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onFinished = {
                        navController.navigate(Routes.ONBOARDING) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }
            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    onFinish = {
                        navController.navigate(Routes.AUTH) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }
            composable(Routes.AUTH) {
                AuthScreen(
                    authRepository = authRepo,
                    facebookCallbackManager = facebookCallbackManager,
                    onAuthSuccess = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.AUTH) { inclusive = true }
                        }
                    },
                    onGuestSkip = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.AUTH) { inclusive = true }
                        }
                    }
                )
            }
            composable(Routes.HOME) {
                HomeScreen(
                    repository = bazarRepo,
                    onPageClick = { id -> navController.navigate(Routes.pageDetail(id)) },
                    onSeeAllClick = { navController.navigate(Routes.ALL_PAGES) },
                    onSubmitPageClick = { requireAuthOrExecute { navController.navigate(Routes.SUBMIT_PAGE) } }
                )
            }
            composable(Routes.TRENDING) {
                AllPagesScreen(
                    repository = bazarRepo,
                    onPageClick = { id -> navController.navigate(Routes.pageDetail(id)) },
                    isTrendingDefault = true
                )
            }
            composable(Routes.ALL_PAGES) {
                AllPagesScreen(
                    repository = bazarRepo,
                    onPageClick = { id -> navController.navigate(Routes.pageDetail(id)) },
                    isTrendingDefault = false
                )
            }
            composable(Routes.ALERTS) {
                AlertsScreen(
                    authRepository = authRepo,
                    bazarRepository = bazarRepo,
                    onRequireLogin = { showLoginModal = true }
                )
            }
            composable(Routes.FAVORITES) {
                FavoritesScreen(
                    authRepository = authRepo,
                    bazarRepository = bazarRepo,
                    onPageClick = { id -> navController.navigate(Routes.pageDetail(id)) },
                    onRequireLogin = { showLoginModal = true }
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    authRepository = authRepo,
                    bazarRepository = bazarRepo,
                    onNavigateToAuth = {
                        navController.navigate(Routes.AUTH) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onRequireLogin = { showLoginModal = true }
                )
            }
            composable(
                route = Routes.PAGE_DETAIL,
                arguments = listOf(navArgument("pageId") { type = NavType.StringType })
            ) { entry ->
                val pageId = entry.arguments?.getString("pageId") ?: return@composable
                PageDetailScreen(
                    pageId = pageId,
                    authRepository = authRepo,
                    bazarRepository = bazarRepo,
                    onBack = { navController.popBackStack() },
                    onWriteReview = { name ->
                        requireAuthOrExecute {
                            navController.navigate(Routes.writeReview(pageId, name))
                        }
                    },
                    onRequireLogin = { showLoginModal = true }
                )
            }
            composable(Routes.SUBMIT_PAGE) {
                SubmitPageScreen(
                    authRepository = authRepo,
                    bazarRepository = bazarRepo,
                    onBack = { navController.popBackStack() },
                    onViewExistingPage = { existingId ->
                        navController.navigate(Routes.pageDetail(existingId))
                    }
                )
            }
            composable(
                route = Routes.WRITE_REVIEW,
                arguments = listOf(
                    navArgument("pageId") { type = NavType.StringType },
                    navArgument("pageName") { type = NavType.StringType }
                )
            ) { entry ->
                val pageId = entry.arguments?.getString("pageId") ?: return@composable
                val pageName = Uri.decode(entry.arguments?.getString("pageName") ?: "")
                WriteReviewScreen(
                    pageId = pageId,
                    pageName = pageName,
                    authRepository = authRepo,
                    bazarRepository = bazarRepo,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
