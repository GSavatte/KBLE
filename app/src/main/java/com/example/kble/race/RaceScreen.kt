package com.example.kble.race

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kble.diagnostic.CircuitDb
import com.example.kble.ui.components.*
import com.example.kble.ui.theme.*
import com.example.kble.vision.ArucoAnalyzer
import com.example.kble.vision.DetectionAruco
import java.util.concurrent.Executors
import com.example.kble.ui.components.KbleHelpButton
import com.example.kble.ui.components.KbleTutorials

@Composable
fun RaceScreen(
    viewModel: CourseViewModel = viewModel(),
    mode: ModeCourse = ModeCourse.JOIN,
    defaultPseudo: String = "",
    onRetour: () -> Unit,
    authState: com.example.kble.auth.AuthUiState
) {
    val state by viewModel.uiState.collectAsState()
    when (state.ecran) {
        EcranCourse.ACCUEIL -> if (mode == ModeCourse.HOST) {
            OrganiserCourseScreen(authState, viewModel, onRetour)
        } else {
            RejoindreCourseScreen(authState, viewModel, defaultPseudo, onRetour)
        }
        EcranCourse.LOBBY     -> LobbyScreen(viewModel, onRetour)
        EcranCourse.COURSE    -> CourseEnCoursScreen(viewModel, onRetour)
        EcranCourse.RESULTATS -> ResultatsScreen(viewModel, onRetour)
    }
}

@Composable
private fun NetworkBadge(isOnline: Boolean) {
    Surface(
        color = if (isOnline) Color(0xFF10332B) else Color(0xFF2B2318),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.border(
            1.dp,
            if (isOnline) KbleMint else KbleOrange,
            RoundedCornerShape(8.dp)
        )
    ) {
        Text(
            text = if (isOnline) "Supabase connecté" else "Mode local",
            color = if (isOnline) KbleMintLight else KbleOrange,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

// ═══════════════ Écran 1A : Chemin HOST (Organiser une course) ═══════════════

private val circuitsLocauxParDefaut = listOf(
    CircuitDb(id = null, nomCircuit = "Circuit UQAC", longueurTotaleMetres = 120.0, nombrePortes = 4),
    CircuitDb(id = null, nomCircuit = "Circuit Grand Prix", longueurTotaleMetres = 220.0, nombrePortes = 6),
    CircuitDb(id = null, nomCircuit = "Circuit Sprint", longueurTotaleMetres = 80.0, nombrePortes = 3)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrganiserCourseScreen(
    authState: com.example.kble.auth.AuthUiState,
    vm: CourseViewModel,
    onRetour: () -> Unit
) {
    val state by vm.uiState.collectAsState()
    val circuitsAffichables = state.circuitsDisponibles.ifEmpty { circuitsLocauxParDefaut }
    var menuOuvert by remember { mutableStateOf(false) }
    var circuitSelectionne by remember { mutableStateOf<CircuitDb?>(null) }
    var tailleArucoTexte by remember { mutableStateOf("15") }
    val kartsConfigures = remember { mutableStateListOf<Pair<Int, Int>>() }
    var scanKartEnCours by remember { mutableStateOf(false) }
    var dernierArucoVu by remember { mutableStateOf<Int?>(null) }

    CameraArucoScanner(actif = scanKartEnCours) { detections ->
        detections.firstOrNull()?.let { dernierArucoVu = it.arucoId }
    }

    LaunchedEffect(Unit) {
        vm.chargerCircuits()
    }

    LaunchedEffect(circuitsAffichables) {
        if (circuitSelectionne == null || circuitSelectionne !in circuitsAffichables) {
            circuitSelectionne = circuitsAffichables.firstOrNull()
        }
    }

    KbleBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KbleLogo(height = 70.dp)
            Spacer(Modifier.height(8.dp))
            Text("ORGANISER UNE COURSE", style = MaterialTheme.typography.headlineMedium, color = KbleOrange)
            Spacer(Modifier.height(8.dp))
            NetworkBadge(vm.isOnline)
            Spacer(Modifier.height(20.dp))

            // Choix du circuit (menu déroulant toujours disponible)
            Text("Choix du circuit", style = MaterialTheme.typography.titleSmall, color = KbleMintLight, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            ExposedDropdownMenuBox(
                expanded = menuOuvert,
                onExpandedChange = { menuOuvert = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = circuitSelectionne?.let { "${it.nomCircuit} (${it.nombrePortes} portes)" } ?: "Choisir un circuit",
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOuvert) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = KbleInputBg,
                        unfocusedContainerColor = KbleInputBg,
                        focusedBorderColor = KbleMint,
                        unfocusedBorderColor = KbleInputBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedTrailingIconColor = KbleMintLight,
                        unfocusedTrailingIconColor = KbleTextMuted
                    ),
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = menuOuvert,
                    onDismissRequest = { menuOuvert = false },
                    modifier = Modifier.background(KbleSurface)
                ) {
                    circuitsAffichables.forEach { circuit ->
                        DropdownMenuItem(
                            text = { Text("${circuit.nomCircuit} · ${"%.0f".format(circuit.longueurTotaleMetres)}m (${circuit.nombrePortes} portes)", color = Color.White) },
                            onClick = {
                                circuitSelectionne = circuit
                                menuOuvert = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Taille des marqueurs ArUco (cm)", style = MaterialTheme.typography.titleSmall, color = KbleMintLight, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            KbleTextField(
                value = tailleArucoTexte,
                onValueChange = { tailleArucoTexte = it },
                placeholder = "Ex : 15"
            )

            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KbleOutlineButton(
                    text = if (scanKartEnCours) "Arrêter scan" else "Scanner kart",
                    onClick = { scanKartEnCours = !scanKartEnCours },
                    borderBrush = SolidColor(KbleTealBorder),
                    fillBrush = SolidColor(KbleTealFill),
                    modifier = Modifier.weight(1f)
                )
                if (scanKartEnCours && dernierArucoVu != null) {
                    val idVu = dernierArucoVu!!
                    val dejaAjoute = kartsConfigures.any { it.second == idVu }
                    KbleOutlineButton(
                        text = if (dejaAjoute) "#$idVu pris" else "+ Kart #${kartsConfigures.size + 1}",
                        onClick = {
                            val prochainNum = (kartsConfigures.maxOfOrNull { it.first } ?: 0) + 1
                            kartsConfigures.add(prochainNum to idVu)
                            dernierArucoVu = null
                        },
                        enabled = !dejaAjoute,
                        borderBrush = SolidColor(KbleMint),
                        fillBrush = SolidColor(Color(0xFF10332B)),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (kartsConfigures.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    kartsConfigures.forEach { (num, aruco) ->
                        Text("🏎️ Kart #$num → ArUco #$aruco", style = MaterialTheme.typography.bodySmall, color = KbleMintLight)
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            KblePixelButton(
                text = if (state.chargement) "Création..." else "Créer la course",
                mainColor = KbleOrange,
                highlightColor = Color(0xFFFFD64D),
                shadowColor = Color(0xFF8C4E00),
                enabled = !state.chargement,
                onClick = {
                    scanKartEnCours = false
                    vm.creerCourse(
                        circuit = circuitSelectionne,
                        tailleArucoCm = tailleArucoTexte.toDoubleOrNull() ?: 15.0,
                        kartsConfigures = kartsConfigures.toList()
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )

            state.erreur?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onRetour) { Text("← Retour à l'accueil", color = KbleTextMuted) }
        }
        KbleHelpButton(
            slides = KbleTutorials.hostKarts,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

// ═══════════════ Écran 1B : Chemin JOUEUR (Rejoindre une course) ═══════════════

@Composable
private fun RejoindreCourseScreen(authState: com.example.kble.auth.AuthUiState,vm: CourseViewModel, defaultPseudo: String, onRetour: () -> Unit) {
    val state by vm.uiState.collectAsState()
    var nom by remember { mutableStateOf(defaultPseudo) }
    var code by remember { mutableStateOf("") }
    var erreurLocale by remember { mutableStateOf<String?>(null) }
    var afficherScannerQr by remember { mutableStateOf(false) }

    if (afficherScannerQr) {
        QrCodeScannerDialog(
            onCodeDetecte = { codeScanne ->
                code = codeScanne
                afficherScannerQr = false
                erreurLocale = null
            },
            onFermer = { afficherScannerQr = false }
        )
    }

    KbleBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KbleLogo(height = 85.dp)
            Spacer(Modifier.height(10.dp))
            Text("REJOINDRE UNE COURSE", style = MaterialTheme.typography.headlineMedium, color = KbleMagenta)
            Spacer(Modifier.height(8.dp))
            NetworkBadge(vm.isOnline)
            Spacer(Modifier.height(26.dp))

            Text("Votre pseudo", style = MaterialTheme.typography.titleSmall, color = KbleMintLight, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            KbleTextField(
                value = nom,
                onValueChange = { nom = it },
                placeholder = "Ex : Loulou"
            )

            Spacer(Modifier.height(16.dp))
            Text("Code de la course", style = MaterialTheme.typography.titleSmall, color = KbleMintLight, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            KbleTextField(
                value = code,
                onValueChange = { code = it.uppercase() },
                placeholder = "Ex : AB3X9K"
            )

            Spacer(Modifier.height(12.dp))
            KbleOutlineButton(
                text = "Scanner un QR Code",
                onClick = { afficherScannerQr = true },
                borderBrush = SolidColor(KbleTealBorder),
                fillBrush = SolidColor(KbleTealFill)
            )

            Spacer(Modifier.height(22.dp))
            KblePixelButton(
                text = if (state.chargement) "Connexion..." else "Rejoindre la course",
                mainColor = KbleMagenta,
                highlightColor = Color(0xFFFF88C8),
                shadowColor = Color(0xFF8C1457),
                enabled = !state.chargement,
                fontSize = 18.sp,
                leadingIcon = { PixelCheckeredFlagIcon(34.dp) },
                onClick = {
                    if (nom.isBlank()) { erreurLocale = "Entrez un pseudo"; return@KblePixelButton }
                    if (code.isBlank()) { erreurLocale = "Entrez un code"; return@KblePixelButton }
                    erreurLocale = null
                    vm.rejoindreCourse(code.trim(), nom.trim())
                },
                modifier = Modifier.fillMaxWidth()
            )

            val messageErreur = erreurLocale ?: state.erreur
            messageErreur?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(20.dp))
            TextButton(onClick = onRetour) { Text("← Retour à l'accueil", color = KbleTextMuted) }
        }
        KbleHelpButton(
            slides = KbleTutorials.rejoindreKart,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

// ═══════════════ Écran 2 : Lobby ═══════════════

@Composable
private fun LobbyScreen(vm: CourseViewModel, onRetour: () -> Unit) {
    val state by vm.uiState.collectAsState()
    val course = state.course ?: return
    val moi = state.joueurLocal
    var afficherQrDialog by remember { mutableStateOf(false) }

    if (afficherQrDialog) {
        val qrBitmap = remember(course.id) { genererQrBitmap(course.id) }
        AlertDialog(
            onDismissRequest = { afficherQrDialog = false },
            containerColor = KbleSurface,
            title = { Text("Rejoindre le lobby", color = Color.White) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Code du lobby", style = MaterialTheme.typography.labelMedium, color = KbleMintLight)
                    Text(course.id, style = MaterialTheme.typography.headlineLarge, color = Color.White, letterSpacing = 4.sp)
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(10.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "QR Code du lobby ${course.id}",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { afficherQrDialog = false }) {
                    Text("Fermer", color = KbleMint)
                }
            }
        )
    }

    KbleBackground {
        Column(
            Modifier.fillMaxSize().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("LOBBY", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(Modifier.height(10.dp))

            val cardShape = RoundedCornerShape(14.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(KbleCardBg)
                    .border(2.dp, Brush.horizontalGradient(listOf(KblePink, KbleMint)), cardShape)
                    .padding(16.dp)
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Code d'accès", style = MaterialTheme.typography.labelMedium, color = KbleMintLight)
                    Text(course.id, style = MaterialTheme.typography.headlineLarge, color = Color.White, letterSpacing = 3.sp)
                    Text("${course.nomCircuit} · ${course.nombreToursTotal} tours · ${course.portesParTour} portes/tour", style = MaterialTheme.typography.bodySmall, color = KbleTextMuted)
                    if (vm.isOnline) {
                        Spacer(Modifier.height(4.dp))
                        Text("Synchronisation temps réel active", style = MaterialTheme.typography.labelSmall, color = KbleMint)
                    }
                    if (state.estAdmin) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = { afficherQrDialog = true }) {
                            Text("Afficher le QR Code", color = KbleMintLight)
                        }
                    }
                }
            }

            if (!state.estAdmin && moi != null && state.kartsDeLaCourse.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("Choisis ton numéro de kart :", style = MaterialTheme.typography.titleSmall, color = KbleMintLight)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.kartsDeLaCourse.forEach { kart ->
                        val prisParAutre = course.joueurs.any { it.numeroKart == kart.numeroKart && it.id != moi.id }
                        val selectionne = moi.numeroKart == kart.numeroKart
                        FilterChip(
                            selected = selectionne,
                            enabled = !prisParAutre,
                            onClick = { vm.choisirKart(kart.numeroKart) },
                            label = { Text("Kart #${kart.numeroKart}") }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Joueurs connectés (${course.joueurs.size}/${course.maxJoueurs})", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                itemsIndexed(course.joueurs) { i, joueur ->
                    val estMoi = joueur.id == state.joueurLocal?.id
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(1.dp, if (estMoi) KbleMint else KbleInputBorder.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        colors = CardDefaults.cardColors(containerColor = if (estMoi) Color(0xFF112C29) else KbleSurface)
                    ) {
                        Row(Modifier.padding(12.dp).fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("${i + 1}. ${joueur.nom} ${if (estMoi) "(vous)" else ""}", fontWeight = if (estMoi) FontWeight.Bold else FontWeight.Normal, color = Color.White)
                            if (joueur.nom == course.hote) Text("Hôte", style = MaterialTheme.typography.labelSmall, color = KbleOrange)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            if (state.estAdmin) {
                KblePixelButton(
                    text = "Lancer la course !",
                    mainColor = KbleMint,
                    highlightColor = Color(0xFF6AFFD0),
                    shadowColor = Color(0xFF047552),
                    enabled = course.joueurs.isNotEmpty(),
                    onClick = { vm.lancerCourse() },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Card(
                    Modifier.fillMaxWidth().border(1.dp, KbleInputBorder, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = KbleSurface)
                ) {
                    Row(Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = KbleMint)
                        Spacer(Modifier.width(12.dp))
                        Text("En attente du départ par l'hôte…", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton({ vm.quitterCourse(); onRetour() }) { Text("Quitter le lobby", color = KbleTextMuted) }
        }
        KbleHelpButton(
            slides = KbleTutorials.rejoindreKart,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

// ═══════════════ Écran 3 : Course + classement live ═══════════════

@Composable
private fun CourseEnCoursScreen(vm: CourseViewModel, onRetour: () -> Unit) {
    val state by vm.uiState.collectAsState()
    if (state.estAdmin) {
        EcranAdminCourse(state = state, vm = vm, onRetour = onRetour)
        return
    }
    val course = state.course ?: return
    val moi = state.joueurLocal ?: return
    val totalPortes = course.nombreToursTotal * course.portesParTour

    val context = LocalContext.current
    val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val scanner = bluetoothManager.adapter?.bluetoothLeScanner

    val permissionsRequises = remember {
        buildList {
            add(Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }.toTypedArray()
    }

    var permissionsOk by remember {
        mutableStateOf(
            permissionsRequises.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val multiPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results -> permissionsOk = results.values.all { it } }

    LaunchedEffect(Unit) {
        if (!permissionsOk) multiPermLauncher.launch(permissionsRequises)
    }

    DisposableEffect(permissionsOk) {
        if (permissionsOk) vm.demarrerScanCourse(scanner)
        onDispose { vm.arreterScanCourse(scanner) }
    }

    CameraArucoScanner(actif = permissionsOk && !moi.aFini) { detections ->
        vm.onArucoDetectes(detections)
    }

    val prochaineBalise = if (state.balisesDuCircuit.isNotEmpty() && !moi.aFini) {
        state.balisesDuCircuit[moi.dernierePorte % state.balisesDuCircuit.size]
    } else null

    KbleBackground {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Card(
                Modifier.fillMaxWidth().border(2.dp, KbleMint, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = KbleCardBg)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Position : ${moi.position}/${course.joueurs.size}", style = MaterialTheme.typography.headlineLarge, color = KbleMint)
                    Text("Tour ${moi.tourActuel}/${course.nombreToursTotal} · Porte ${moi.dernierePorte}/$totalPortes", color = Color.White)
                    Text("Chrono : ${"%.1f".format(moi.tempsMs / 1000.0)}s", style = MaterialTheme.typography.bodyLarge, color = KbleYellow)
                    prochaineBalise?.let {
                        Spacer(Modifier.height(4.dp))
                        Text("Prochaine balise : ${it.nom} (${it.seuilRssiCalibration} dBm)", style = MaterialTheme.typography.labelMedium, color = KbleTextMuted)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            state.adversaireDevant?.let { ecart ->
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, KbleOrange, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2118))
                ) {
                    Text(
                        text = "🏎️ ${ecart.nomJoueur} (Kart #${ecart.numeroKart}) devant à ${"%.2f".format(ecart.distanceMetres)} m",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = KbleOrange
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                KblePixelButton(
                    text = if (moi.aFini) "Arrivé !" else "Valider porte",
                    mainColor = KbleMint,
                    highlightColor = Color(0xFF6AFFD0),
                    shadowColor = Color(0xFF047552),
                    enabled = !moi.aFini,
                    fontSize = 16.sp,
                    height = 52.dp,
                    onClick = { vm.enregistrerPassagePorte() },
                    modifier = Modifier.weight(1f)
                )
                if (!vm.isOnline && course.joueurs.size > 1) {
                    KblePixelButton(
                        text = "Simulation",
                        mainColor = KbleBlue,
                        highlightColor = Color(0xFF66CEFF),
                        shadowColor = Color(0xFF00539E),
                        fontSize = 16.sp,
                        height = 52.dp,
                        onClick = { vm.simulerAdversaire() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Classement en direct", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(Modifier.height(8.dp))

            LazyColumn(Modifier.weight(1f)) {
                val classement = course.joueurs.sortedBy { it.position }
                itemsIndexed(classement) { _, joueur ->
                    val estMoi = joueur.id == moi.id
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .border(1.dp, if (estMoi) KbleMagenta else KbleInputBorder.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                        colors = CardDefaults.cardColors(containerColor = if (estMoi) Color(0xFF2E1428) else KbleSurface)
                    ) {
                        Row(Modifier.padding(12.dp).fillMaxWidth(), Arrangement.SpaceBetween) {
                            val medaille = when (joueur.position) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> "  " }
                            Text("$medaille ${joueur.nom}", fontWeight = if (estMoi) FontWeight.Bold else FontWeight.Normal, color = Color.White)
                            Text(
                                if (joueur.aFini) "Terminé (${"%.1f".format(joueur.tempsMs / 1000.0)}s)"
                                else "T${joueur.tourActuel} P${joueur.dernierePorte}",
                                color = KbleMintLight
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton({ vm.quitterCourse(); onRetour() }) { Text("Abandonner la course", color = KblePink) }
        }
    }
}

@Composable
private fun EcranAdminCourse(state: CourseUiState, vm: CourseViewModel, onRetour: () -> Unit) {
    val course = state.course ?: return

    KbleBackground {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("🏁 Direction de course — ${course.nomCircuit}", style = MaterialTheme.typography.titleLarge, color = KbleOrange)
            Text("Code : ${course.id} • ${course.nombreToursTotal} tours", style = MaterialTheme.typography.bodyMedium, color = KbleTextMuted)
            Spacer(Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth().height(160.dp).border(1.dp, KbleInputBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = KbleCardBg)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Carte du circuit (à venir)", color = KbleTextMuted)
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Classement en direct", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(Modifier.height(8.dp))

            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(course.joueurs) { _, joueur ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).border(1.dp, KbleInputBorder.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                        colors = CardDefaults.cardColors(containerColor = KbleSurface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${joueur.position}  ${joueur.nom}" + (joueur.numeroKart?.let { " (Kart #$it)" } ?: ""),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = if (joueur.aFini) "🏁 Fini" else "Tour ${joueur.tourActuel}/${course.nombreToursTotal} • P${joueur.dernierePorte}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KbleMintLight
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            KbleOutlineButton(
                text = "Quitter la vue admin",
                onClick = { vm.quitterCourse(); onRetour() },
                borderBrush = SolidColor(KblePink),
                fillBrush = SolidColor(Color(0xFF2E1428))
            )
        }
        KbleHelpButton(
            slides = KbleTutorials.hostKarts,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

// ═══════════════ Écran 4 : Résultats / Podium ═══════════════

@Composable
private fun ResultatsScreen(vm: CourseViewModel, onRetour: () -> Unit) {
    val state by vm.uiState.collectAsState()
    val course = state.course ?: return
    val classement = course.joueurs.sortedBy { it.position }

    KbleBackground {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("COURSE TERMINÉE !", style = MaterialTheme.typography.headlineMedium, color = KbleYellow)
            Spacer(Modifier.height(6.dp))
            Text(course.nomCircuit, style = MaterialTheme.typography.bodyMedium, color = KbleTextMuted)
            Spacer(Modifier.height(24.dp))

            classement.take(3).forEach { joueur ->
                val medaille = when (joueur.position) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> "" }
                Card(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .border(1.5.dp, if (joueur.position == 1) KbleYellow else KbleInputBorder, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = if (joueur.position == 1) Color(0xFF2B2410) else KbleSurface)
                ) {
                    Row(Modifier.padding(16.dp).fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("$medaille ${joueur.nom}", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("${"%.1f".format(joueur.tempsMs / 1000.0)}s", style = MaterialTheme.typography.titleMedium, color = KbleMintLight)
                    }
                }
            }

            if (classement.size > 3) {
                Spacer(Modifier.height(16.dp))
                classement.drop(3).forEach { joueur ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 16.dp), Arrangement.SpaceBetween) {
                        Text("${joueur.position}. ${joueur.nom}", color = Color.White)
                        Text("${"%.1f".format(joueur.tempsMs / 1000.0)}s", color = KbleTextMuted)
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            KblePixelButton(
                text = "Nouvelle course",
                mainColor = KbleMint,
                highlightColor = Color(0xFF6AFFD0),
                shadowColor = Color(0xFF047552),
                onClick = { vm.quitterCourse() },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { vm.quitterCourse(); onRetour() }) { Text("← Retour à l'accueil", color = KbleTextMuted) }
        }
    }
}

@Composable
private fun CameraArucoScanner(
    actif: Boolean,
    onDetections: (List<DetectionAruco>) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPerm = granted }

    LaunchedEffect(actif) {
        if (actif && !hasCameraPerm) {
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(actif, hasCameraPerm) {
        if (!actif || !hasCameraPerm) return@DisposableEffect onDispose {}

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = Executors.newSingleThreadExecutor()
        var cameraProvider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            cameraProvider = cameraProviderFuture.get()
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { it.setAnalyzer(executor, ArucoAnalyzer(onDetections)) }
            try {
                cameraProvider?.unbindAll()
                cameraProvider?.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, analysis)
            } catch (e: Exception) {
                android.util.Log.e("KBLE_VISION", "Erreur démarrage caméra", e)
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            cameraProvider?.unbindAll()
            executor.shutdown()
        }
    }
}
