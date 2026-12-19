package com.mianyupro.client.core.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mianyupro.client.feature.auth.LoginScreen
import com.mianyupro.client.feature.auth.RegisterScreen
import com.mianyupro.client.feature.auth.ResetPasswordScreen

@Composable
fun AppNav(
    startLoggedIn: Boolean,
    deepLink: DeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = if (startLoggedIn) Routes.HOME else Routes.LOGIN,
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoggedIn = {},
                onRegister = { navController.navigate(Routes.REGISTER) },
                onResetPassword = { navController.navigate(Routes.RESET_PASSWORD) },
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                onDone = { navController.popBackStack(Routes.LOGIN, false) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.RESET_PASSWORD) {
            ResetPasswordScreen(
                onDone = { navController.popBackStack(Routes.LOGIN, false) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.HOME) {
            AppShell(deepLink = deepLink, onDeepLinkConsumed = onDeepLinkConsumed)
        }
    }
}
