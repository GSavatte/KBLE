package com.example.kble.diagnostic

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kble.ui.components.KbleBackground
import com.example.kble.ui.components.KblePixelButton
import com.example.kble.ui.components.KbleTextField
import com.example.kble.ui.theme.*
import androidx.compose.ui.Alignment
import com.example.kble.ui.components.KbleHelpButton
import com.example.kble.ui.components.KbleTutorials

@Composable
fun DiagnosticScreen(
    viewModel: BleViewModel = viewModel(),
    onRetour: () -> Unit
) {
    val context = LocalContext.current
    val distance by viewModel.distanceActuelle.collectAsState()
    val balisesBrutes by viewModel.balisesBrutes.collectAsState()
    val balisesValidees by viewModel.balisesValidees.collectAsState()

    val balisesTrieesParProximite = balisesBrutes.entries.sortedByDescending { it.value }

    val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val scanner = bluetoothManager.adapter?.bluetoothLeScanner

    var enCoursDeCalibration by remember { mutableStateOf(false) }
    var nomCircuit by remember { mutableStateOf("Circuit UQAC") }

    val getRequiredPermissions = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACTIVITY_RECOGNITION
            )
        } else {
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACTIVITY_RECOGNITION
            )
        }
    }

    val hasPermissions = {
        getRequiredPermissions().all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val canScan = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions[Manifest.permission.BLUETOOTH_SCAN] == true &&
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        } else {
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        }
        val canTrackActivity = permissions[Manifest.permission.ACTIVITY_RECOGNITION] == true

        if (canScan && canTrackActivity) {
            enCoursDeCalibration = true
            viewModel.demarrerCalibration(scanner)
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.arreterCapteurs(scanner) }
    }

    KbleBackground {
        Column(modifier = Modifier.padding(18.dp).fillMaxSize()) {
            Text("CRÉER UN CIRCUIT", style = MaterialTheme.typography.headlineMedium, color = KbleMint)
            Spacer(modifier = Modifier.height(12.dp))

            Text("Nom du circuit", style = MaterialTheme.typography.titleSmall, color = KbleMintLight)
            Spacer(modifier = Modifier.height(6.dp))
            KbleTextField(
                value = nomCircuit,
                onValueChange = { nomCircuit = it },
                placeholder = "Ex : Circuit UQAC"
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Distance parcourue : ${String.format("%.1f", distance)} m",
                style = MaterialTheme.typography.titleLarge,
                color = KbleYellow
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KblePixelButton(
                    text = if (enCoursDeCalibration) "Valider & Envoyer" else "Démarrer scan",
                    mainColor = if (enCoursDeCalibration) KbleOrange else KbleMint,
                    highlightColor = if (enCoursDeCalibration) Color(0xFFFFD64D) else Color(0xFF6AFFD0),
                    shadowColor = if (enCoursDeCalibration) Color(0xFF8C4E00) else Color(0xFF047552),
                    fontSize = 15.sp,
                    height = 52.dp,
                    onClick = {
                        if (!enCoursDeCalibration) {
                            if (hasPermissions()) {
                                enCoursDeCalibration = true
                                viewModel.demarrerCalibration(scanner)
                            } else {
                                permissionLauncher.launch(getRequiredPermissions())
                            }
                        } else {
                            enCoursDeCalibration = false
                            viewModel.fermerEtSauvegarderCircuit(
                                scanner = scanner,
                                nomCircuit = nomCircuit.trim().ifBlank { "Circuit UQAC" }
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                KblePixelButton(
                    text = "Retour",
                    mainColor = KblePurple,
                    highlightColor = Color(0xFFC27CFF),
                    shadowColor = Color(0xFF4D118A),
                    fontSize = 15.sp,
                    height = 52.dp,
                    onClick = onRetour,
                    modifier = Modifier.width(110.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (enCoursDeCalibration) {
                Text("📡 Capteurs à proximité (touchez en face) :", style = MaterialTheme.typography.labelLarge, color = Color.White)
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(modifier = Modifier.height(200.dp)) {
                    items(balisesTrieesParProximite) { (nom, rssi) ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .border(1.dp, KbleMint, RoundedCornerShape(10.dp))
                                .clickable { viewModel.enregistrerBaliseActuelle(nom, rssi) },
                            colors = CardDefaults.cardColors(containerColor = KbleSurface)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = nom, color = Color.White)
                                Text(text = "$rssi dBm", color = KbleMint)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            Text("✅ Balises validées (${balisesValidees.size}) :", style = MaterialTheme.typography.labelLarge, color = KbleMintLight)
            Spacer(modifier = Modifier.height(6.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                items(balisesValidees) { balise ->
                    Text(
                        "• ${balise.nom} à ${String.format("%.1f", balise.distanceMetres)}m (Seuil: ${balise.seuilRssiCalibration} dBm)",
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = Color.White
                    )
                }
            }
        }
        KbleHelpButton(
            slides = KbleTutorials.creationCircuit,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}
