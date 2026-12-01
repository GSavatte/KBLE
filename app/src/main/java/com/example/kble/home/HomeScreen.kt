package com.example.kble.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kble.ui.components.*
import com.example.kble.ui.theme.*

@Composable
fun HomeScreen(
    authState: com.example.kble.auth.AuthUiState,
    onDeconnexion: () -> Unit,
    pilotName: String = "Loulou",
    onDiagnostic: () -> Unit,
    onOrganiserCourse: () -> Unit,
    onRejoindreCourse: () -> Unit,
) {
    var modalInfo by remember { mutableStateOf<String?>(null) }

    KbleBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KbleLogo(height = 76.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (authState.estConnecte) "👤 Connecté : ${authState.profil?.pseudo ?: "..."}"
                else "👤 Mode invité",
                style = MaterialTheme.typography.labelLarge
            )
            TextButton(onClick = onDeconnexion) {
                Text(if (authState.estConnecte) "Se déconnecter" else "Se connecter / S'inscrire")
            }
            Text(
                text = "ACCUEIL",
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = Color(0xFFEAE8F6),
                    letterSpacing = 2.sp
                )
            )
            Spacer(Modifier.height(14.dp))

            // Carte Pilote fidèle à la maquette
            PilotCard(pilotName = pilotName)

            Spacer(Modifier.height(24.dp))

            // 1. Créer un circuit -> Calibration / DiagnosticScreen
            KblePixelButton(
                text = "Créer un circuit",
                mainColor = KbleMint,
                highlightColor = Color(0xFF6AFFD0),
                shadowColor = Color(0xFF047552),
                onClick = onDiagnostic,
                leadingIcon = { PixelSteeringWheelIcon(38.dp) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            // 2. Organiser une course -> Chemin Host
            KblePixelButton(
                text = "Organiser une\ncourse",
                mainColor = KbleOrange,
                highlightColor = Color(0xFFFFD64D),
                shadowColor = Color(0xFF8C4E00),
                onClick = onOrganiserCourse,
                leadingIcon = { PixelSteeringWheelIcon(38.dp) },
                height = 72.dp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            // 3. Rejoindre une course -> Chemin Joueur
            KblePixelButton(
                text = "Rejoindre une course",
                mainColor = KbleMagenta,
                highlightColor = Color(0xFFFF88C8),
                shadowColor = Color(0xFF8C1457),
                onClick = onRejoindreCourse,
                leadingIcon = { PixelCheckeredFlagIcon(36.dp) },
                fontSize = 18.sp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))

            // 4. Stats & Paramètres (UI factice pour le moment)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KblePixelButton(
                    text = "Stats",
                    mainColor = KbleBlue,
                    highlightColor = Color(0xFF66CEFF),
                    shadowColor = Color(0xFF00539E),
                    onClick = { modalInfo = "stats" },
                    fontSize = 20.sp,
                    height = 60.dp,
                    topRightBadge = { PixelTrophyIcon(32.dp) },
                    modifier = Modifier.weight(1f)
                )
                KblePixelButton(
                    text = "Paramètres",
                    mainColor = KblePurple,
                    highlightColor = Color(0xFFC27CFF),
                    shadowColor = Color(0xFF4D118A),
                    onClick = { modalInfo = "params" },
                    fontSize = 16.sp,
                    height = 60.dp,
                    topRightBadge = { PixelGearIcon(32.dp) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    modalInfo?.let { type ->
        val estStats = type == "stats"
        AlertDialog(
            onDismissRequest = { modalInfo = null },
            containerColor = KbleSurface,
            title = {
                Text(
                    text = if (estStats) "Statistiques" else "Paramètres",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (estStats)
                        "Les statistiques détaillées des courses et classements seront bientôt disponibles."
                    else
                        "Les paramètres du compte et du karting seront bientôt disponibles.",
                    color = KbleTextMuted
                )
            },
            confirmButton = {
                if (!estStats) {
                    TextButton(onClick = {
                        modalInfo = null
                        onDeconnexion()
                    }) {
                        Text("Se déconnecter", color = KblePink)
                    }
                }
                TextButton(onClick = { modalInfo = null }) {
                    Text("Fermer", color = KbleMint)
                }
            }
        )
    }
}

@Composable
private fun PilotCard(pilotName: String) {
    val cardShape = RoundedCornerShape(14.dp)
    val borderBrush = Brush.horizontalGradient(listOf(KblePink, Color(0xFF9C8CFF), KbleMintLight))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(cardShape)
            .background(KbleCardBg)
            .border(2.dp, borderBrush, cardShape)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Portrait du pilote
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .fillMaxHeight()
                    .padding(10.dp)
                    .border(2.dp, Color.White)
            ) {
                PixelPilotAvatar(Modifier.fillMaxSize())
            }

            // Séparateur vertical cuivré
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .fillMaxHeight()
                    .background(Color(0xFFC47E4A))
            )

            // Infos pilote
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                PilotInfoRow(label = "Pilote :", value = pilotName)
                HorizontalDivider(color = Color.White.copy(alpha = 0.7f), thickness = 1.dp)
                PilotInfoRow(label = "Numéro favori :", value = "#67")
                HorizontalDivider(color = Color.White.copy(alpha = 0.7f), thickness = 1.dp)
                PilotInfoRow(label = "Victoires :", value = "12")
            }
        }
    }
}

@Composable
private fun PilotInfoRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                color = KbleMintLight,
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}
