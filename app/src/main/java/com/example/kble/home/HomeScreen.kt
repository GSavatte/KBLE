package com.example.kble.home
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun HomeScreen(
    authState: com.example.kble.auth.AuthUiState,
    onDeconnexion: () -> Unit,
    onRejoindreCourse: () -> Unit,
    onDiagnostic: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (authState.estConnecte) "👤 Connecté : ${authState.profil?.pseudo ?: "..."}"
            else "👤 Mode invité",
            style = MaterialTheme.typography.labelLarge
        )
        TextButton(onClick = onDeconnexion) {
            Text(if (authState.estConnecte) "Se déconnecter" else "Se connecter / S'inscrire")
        }
        Text("Bienvenue sur KBLE")

        Button(onClick = onRejoindreCourse) {
            Text("Rejoindre une course")
        }
        Button(onClick = onDiagnostic) {
            Text("Tests des balises")
        }
    }
}