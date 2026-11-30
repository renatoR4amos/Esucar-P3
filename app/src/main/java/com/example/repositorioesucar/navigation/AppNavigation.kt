package com.example.repositorioesucar.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.repositorioesucar.data.local.SessionManager
import com.example.repositorioesucar.ui.screens.*

@Composable
fun AppNavigation(navController: NavHostController) {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }

    // Determina el destino inicial de forma segura según la sesión activa
    val destinoInicial = remember {
        val sesion = sessionManager.obtenerSesion()
        when {
            sesion == null -> Screen.Login.route
            sesion.esDocente() -> Screen.DocenteHome.route
            else -> Screen.StudentHome.route
        }
    }

    fun cerrarSesionSegura() {
        sessionManager.cerrarSesion()
        navController.navigate(Screen.Login.route) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = destinoInicial
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onNavigateToRegisterDocente = { navController.navigate(Screen.RegisterDocente.route) },
                onLoginSuccess = { sesion ->
                    val destino = if (sesion.esDocente()) Screen.DocenteHome.route else Screen.StudentHome.route
                    navController.navigate(destino) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.RegisterDocente.route) {
            RegisterScreen(
                onNavigateBack = { navController.popBackStack() },
                onRegisterSuccess = { navController.popBackStack() }
            )
        }

        // Rutas protegidas para ESTUDIANTE
        composable(Screen.StudentHome.route) {
            val sesion = sessionManager.obtenerSesion()
            if (sesion == null || sesion.esDocente()) {
                LaunchedEffect(Unit) { cerrarSesionSegura() }
            } else {
                HomeScreen(
                    onNavigateToMateriales = { id -> navController.navigate(Screen.Materiales.createRoute(id)) },
                    onNavigateToProfile = { navController.navigate(Screen.Profile.route) }
                )
            }
        }

        composable(
            route = Screen.Materiales.route,
            arguments = listOf(navArgument("asignaturaId") { type = NavType.IntType })
        ) { backStackEntry ->
            val sesion = sessionManager.obtenerSesion()
            if (sesion == null || sesion.esDocente()) {
                LaunchedEffect(Unit) { cerrarSesionSegura() }
            } else {
                val asigId = backStackEntry.arguments?.getInt("asignaturaId") ?: 1
                MaterialesScreen(
                    asignaturaId = asigId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        composable(Screen.Profile.route) {
            if (!sessionManager.estaAutenticado()) {
                LaunchedEffect(Unit) { cerrarSesionSegura() }
            } else {
                ProfileScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onLogout = { cerrarSesionSegura() }
                )
            }
        }

        // Rutas protegidas para DOCENTE
        composable(Screen.DocenteHome.route) {
            val sesion = sessionManager.obtenerSesion()
            if (sesion == null || !sesion.esDocente()) {
                LaunchedEffect(Unit) { cerrarSesionSegura() }
            } else {
                DocenteHomeScreen(
                    onNavigateToCurso = { id -> navController.navigate(Screen.DocenteCurso.createRoute(id)) },
                    onLogout = { cerrarSesionSegura() }
                )
            }
        }

        composable(
            route = Screen.DocenteCurso.route,
            arguments = listOf(navArgument("asignaturaId") { type = NavType.IntType })
        ) { backStackEntry ->
            val sesion = sessionManager.obtenerSesion()
            if (sesion == null || !sesion.esDocente()) {
                LaunchedEffect(Unit) { cerrarSesionSegura() }
            } else {
                val asigId = backStackEntry.arguments?.getInt("asignaturaId") ?: 1
                DocenteCursoScreen(
                    asignaturaId = asigId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
