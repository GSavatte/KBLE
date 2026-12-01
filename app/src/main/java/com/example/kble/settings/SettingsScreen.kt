package com.example.kble.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.kble.auth.AuthViewModel
import com.example.kble.ui.components.*
import com.example.kble.ui.theme.*

@Composable
fun SettingsScreen(
    authViewModel: AuthViewModel,
    onRetour: () -> Unit
) {
    val state by authViewModel.uiState.collectAsState()
    val context = LocalContext.current
    var pseudoTexte by remember(state.profil?.pseudo) {
        mutableStateOf(state.profil?.pseudo ?: "")
    }
    var messageSucces by remember { mutableStateOf<String?>(null) }

    // Sélecteur d'image natif Android (aucune permission requise)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            val bytes = context.contentResolver.openInputStream(it)?.use { stream -> stream.readBytes() }
            if (bytes != null) {
                authViewModel.uploaderAvatar(bytes)
            }
        }
    }

    KbleBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "PARAMÈTRES",
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFEAE8F6)
            )
            Spacer(Modifier.height(24.dp))

            if (state.estConnecte && state.profil != null) {
                // Avatar cliquable (photo Supabase ou fallback PixelPilotAvatar)
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(KbleCardBg)
                        .border(2.dp, KbleMint, CircleShape)
                        .clickable {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (state.profil?.avatarUrl != null) {
                        AsyncImage(
                            model = state.profil?.avatarUrl,
                            contentDescription = "Photo de profil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        PixelPilotAvatar(Modifier.fillMaxSize())
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Appuie sur la photo pour la modifier",
                    style = MaterialTheme.typography.bodySmall,
                    color = KbleTextMuted
                )

                Spacer(Modifier.height(24.dp))

                OutlinedTextField(
                    value = pseudoTexte,
                    onValueChange = { pseudoTexte = it; messageSucces = null },
                    label = { Text("Pseudo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))

                KblePixelButton(
                    text = if (state.chargement) "Enregistrement..." else "Enregistrer le pseudo",
                    mainColor = KbleMint,
                    highlightColor = Color(0xFF6AFFD0),
                    shadowColor = Color(0xFF047552),
                    onClick = {
                        if (!state.chargement) {
                            authViewModel.mettreAJourPseudo(pseudoTexte) {
                                messageSucces = "Pseudo mis à jour !"
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                messageSucces?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = KbleMint, style = MaterialTheme.typography.bodySmall)
                }
                state.erreur?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            } else {
                Text(
                    text = "Tu es actuellement en mode invité.\nConnecte-toi pour personnaliser ton profil et ta photo.",
                    color = KbleTextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(32.dp))

            KblePixelButton(
                text = if (state.estConnecte) "Se déconnecter" else "Se connecter / S'inscrire",
                mainColor = KbleMagenta,
                highlightColor = Color(0xFFFF88C8),
                shadowColor = Color(0xFF8C1457),
                onClick = { authViewModel.deconnecter() },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onRetour) {
                Text("← Retour à l'accueil", color = Color.White)
            }
        }
    }
}