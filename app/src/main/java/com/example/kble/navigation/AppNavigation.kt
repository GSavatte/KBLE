package com.example.kble.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.kble.auth.AuthScreen
import com.example.kble.auth.AuthViewModel
import com.example.kble.diagnostic.DiagnosticScreen
import com.example.kble.home.HomeScreen
import com.example.kble.race.ModeCourse
import com.example.kble.race.RaceScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    val authState by authViewModel.uiState.collectAsState()

    // Tant que l'utilisateur n'est ni connecté ni en mode invité, on affiche l'écran d'auth
    if (!authState.accesAutorise) {
        AuthScreen(vm = authViewModel)
        return
    }

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        // Route 1 : Accueil
        composable("home") {
            HomeScreen(
                authState = authState,
                onDeconnexion = { authViewModel.deconnecter() },
                onOrganiserCourse = {
                    navController.navigate("race_host")
                },
                onRejoindreCourse = {
                    navController.navigate("race_join")
                },
                onDiagnostic = {
                    navController.navigate("diagnostic")
                },
                onParametres = { navController.navigate("settings") }
            )
        }

        // Route 2A : Organiser une course (HOST)
        composable("race_host") {
            RaceScreen(
                mode = ModeCourse.HOST,
                authState = authState,
                defaultPseudo = authState.profil?.pseudo ?: "",
                onRetour = {
                    navController.popBackStack()
                }
            )
        }

        // Route 2B : Rejoindre une course (JOIN)
        composable("race_join") {
            RaceScreen(
                mode = ModeCourse.JOIN,
                authState = authState,
                defaultPseudo = authState.profil?.pseudo ?: "",
                onRetour = {
                    navController.popBackStack()
                }
            )
        }

        // Route 3 : Diagnostic / Admin
        composable("diagnostic") {
            DiagnosticScreen(
                onRetour = { navController.popBackStack() }
            )
        }

        composable("settings") {
            com.example.kble.settings.SettingsScreen(
                authViewModel = authViewModel,
                onRetour = { navController.popBackStack() }
            )
        }
    }
}