package com.example.repositorioesucar.navigation

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object RegisterDocente : Screen("register_docente")
    object StudentHome : Screen("student_home")
    object Materiales : Screen("materiales/{asignaturaId}") {
        fun createRoute(asignaturaId: Int) = "materiales/$asignaturaId"
    }
    object Profile : Screen("profile")
    object DocenteHome : Screen("docente_home")
    object DocenteCurso : Screen("docente_curso/{asignaturaId}") {
        fun createRoute(asignaturaId: Int) = "docente_curso/$asignaturaId"
    }
}
