package com.example.kble.race

import android.Manifest
import android.bluetooth.le.ScanResult
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kble.diagnostic.BaliseBleTrack
import com.example.kble.diagnostic.CircuitDb
import com.example.kble.network.KbleSupabase
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.FilterOperation
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.selectAsFlow
import io.github.jan.supabase.realtime.selectSingleValueAsFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import com.example.kble.diagnostic.KartDb
import com.example.kble.vision.DetectionAruco

/**
 * ViewModel de gestion des courses et des lobbys avec Supabase Realtime et fallback local.
 */
@OptIn(SupabaseExperimental::class)
class CourseViewModel : ViewModel() {

    private var lecturesConsecutivesValides = 0

    fun chargerCircuits() {
        if (!KbleSupabase.isConfigured) return
        viewModelScope.launch {
            try {
                val circuits = KbleSupabase.client
                    .from("circuits")
                    .select()
                    .decodeList<CircuitDb>()
                _uiState.update { it.copy(circuitsDisponibles = circuits) }
            } catch (e: Exception) {
                Log.e("KBLE_RACE", "Erreur chargement circuits", e)
            }
        }
    }
    private val _uiState = MutableStateFlow(CourseUiState())
    val uiState = _uiState.asStateFlow()

    init {
        chargerCircuits()
    }

    private var timerJob: Job? = null
    private var realtimeJobs = mutableListOf<Job>()

    val isOnline: Boolean get() = KbleSupabase.isConfigured

    private val historiqueLissage = mutableMapOf<String, Double>()
    private val alphaEma = 0.6
    private var dernierPassageMs = 0L
    private val cooldownPassageMs = 3000L

    private var dernierArucoDepassementId: Int? = null
    private var framesConfirmationDepassement = 0
    private var dernierDepassementMs = 0L

    // ========== Actions Lobby ==========

    fun creerCourse(
        nomJoueur: String,
        circuit: CircuitDb? = null,
        nbTours: Int = 3,
        tailleArucoCm: Double = 15.0,
        kartsConfigures: List<Pair<Int, Int>> = emptyList(), // (numeroKart, arucoId)
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val hote = Joueur(nom = nomJoueur)
        val course = Course(
            circuitId = circuit?.id,
            nomCircuit = circuit?.nomCircuit ?: "Circuit UQAC",
            hote = nomJoueur,
            joueurs = listOf(hote),
            nombreToursTotal = nbTours,
            portesParTour = circuit?.nombrePortes?.takeIf { it > 0 } ?: 4,
            tailleArucoCm = tailleArucoCm
        )
        val hoteAvecCourse = hote.copy(courseId = course.id)
        val kartsDb = kartsConfigures.map { (num, aruco) ->
            KartDb(courseId = course.id, numeroKart = num, arucoId = aruco)
        }

        if (!KbleSupabase.isConfigured) {
            _uiState.update {
                it.copy(
                    course = course.copy(joueurs = listOf(hoteAvecCourse)),
                    joueurLocal = hoteAvecCourse,
                    kartsDeLaCourse = kartsDb,
                    ecran = EcranCourse.LOBBY,
                    messageInfo = "Lobby local (Supabase hors-ligne)"
                )
            }
            onComplete(true, null)
            return
        }

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(chargement = true, erreur = null) }
                KbleSupabase.client.from("courses").insert(course)
                if (kartsDb.isNotEmpty()) {
                    KbleSupabase.client.from("karts").insert(kartsDb)
                }
                KbleSupabase.client.from("joueurs").insert(hoteAvecCourse)

                _uiState.update {
                    it.copy(
                        course = course.copy(joueurs = listOf(hoteAvecCourse)),
                        joueurLocal = hoteAvecCourse,
                        kartsDeLaCourse = kartsDb,
                        ecran = EcranCourse.LOBBY,
                        chargement = false
                    )
                }
                observerCourseRealtime(course.id, hoteAvecCourse.id)
                chargerBalisesDuCircuit(course.circuitId)
                chargerKartsDeLaCourse(course.id)
                onComplete(true, null)
            } catch (e: Exception) {
                Log.e("KBLE_RACE", "Erreur création course Supabase", e)
                _uiState.update { it.copy(chargement = false, erreur = e.message ?: "Erreur réseau") }
                onComplete(false, e.message)
            }
        }
    }

    fun rejoindreCourse(codeCourse: String, nomJoueur: String, onComplete: (Boolean, String?) -> Unit = { _, _ -> }) {
        val code = codeCourse.trim().uppercase()

        if (!KbleSupabase.isConfigured) {
            //fallback mode local
            val c = _uiState.value.course
            if (c == null || c.id != code || c.etat != EtatCourse.LOBBY) {
                onComplete(false, "Course introuvable ou déjà lancée")
                return
            }
            if (c.joueurs.size >= c.maxJoueurs || c.joueurs.any { it.nom == nomJoueur }) {
                onComplete(false, "Course complète ou pseudo déjà utilisé")
                return
            }
            val joueur = Joueur(nom = nomJoueur, courseId = code)
            _uiState.update { it.copy(course = c.copy(joueurs = c.joueurs + joueur), joueurLocal = joueur, ecran = EcranCourse.LOBBY) }
            onComplete(true, null)
            return
        }

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(chargement = true, erreur = null) }
                // 1. Recherche de la course
                val courses = KbleSupabase.client.from("courses").select {
                    filter { eq("id", code) }
                }.decodeList<Course>()

                if (courses.isEmpty()) {
                    _uiState.update { it.copy(chargement = false, erreur = "Code de course invalide") }
                    onComplete(false, "Code de course invalide")
                    return@launch
                }
                val course = courses.first()
                if (course.etat != EtatCourse.LOBBY) {
                    _uiState.update { it.copy(chargement = false, erreur = "La course est déjà lancée") }
                    onComplete(false, "La course est déjà lancée")
                    return@launch
                }

                // 2. Vérification des joueurs existants
                val joueurs = KbleSupabase.client.from("joueurs").select {
                    filter { eq("course_id", code) }
                }.decodeList<Joueur>()

                if (joueurs.size >= course.maxJoueurs) {
                    _uiState.update { it.copy(chargement = false, erreur = "La course est complète") }
                    onComplete(false, "La course est complète")
                    return@launch
                }
                if (joueurs.any { it.nom.equals(nomJoueur, ignoreCase = true) }) {
                    _uiState.update { it.copy(chargement = false, erreur = "Ce pseudo est déjà utilisé") }
                    onComplete(false, "Ce pseudo est déjà utilisé")
                    return@launch
                }

                // 3. Rejoindre
                val joueur = Joueur(nom = nomJoueur, courseId = code)
                KbleSupabase.client.from("joueurs").insert(joueur)

                val courseAvecJoueurs = course.copy(joueurs = joueurs + joueur)
                _uiState.update {
                    it.copy(course = courseAvecJoueurs, joueurLocal = joueur, ecran = EcranCourse.LOBBY, chargement = false)
                }
                observerCourseRealtime(code, joueur.id)
                chargerBalisesDuCircuit(course.circuitId)
                chargerKartsDeLaCourse(code)
                onComplete(true, null)
            } catch (e: Exception) {
                Log.e("KBLE_RACE", "Erreur rejoindre course Supabase", e)
                _uiState.update { it.copy(chargement = false, erreur = e.message ?: "Erreur de connexion") }
                onComplete(false, e.message)
            }
        }
    }

    /** Écoute réactive Realtime des changements dans Supabase (lobby, départ, positions) */
    private fun observerCourseRealtime(codeCourse: String, joueurId: String) {
        realtimeJobs.forEach { it.cancel() }
        realtimeJobs.clear()

        // 1. Écoute de l'état de la course (lancement, fin)
        val jobCourse = viewModelScope.launch {
            try {
                KbleSupabase.client.from("courses")
                    .selectSingleValueAsFlow(primaryKey = Course::id) {
                        eq("id", codeCourse)
                    }
                    .catch { e -> Log.e("KBLE_REALTIME", "Erreur flux course", e) }
                    .collect { courseMaj: Course ->
                        val etatPrecedent = _uiState.value.course?.etat
                        _uiState.update { s ->
                            val c = s.course?.copy(
                                etat = courseMaj.etat,
                                timestampDepart = courseMaj.timestampDepart
                            ) ?: courseMaj
                            val nouvelEcran = when (courseMaj.etat) {
                                EtatCourse.LOBBY -> EcranCourse.LOBBY
                                EtatCourse.EN_COURS -> if (s.ecran == EcranCourse.LOBBY) EcranCourse.COURSE else s.ecran
                                EtatCourse.TERMINEE -> EcranCourse.RESULTATS
                            }
                            s.copy(course = c, ecran = nouvelEcran)
                        }
                        if (etatPrecedent == EtatCourse.LOBBY && courseMaj.etat == EtatCourse.EN_COURS) {
                            demarrerChrono()
                        }
                    }
            } catch (e: Exception) {
                Log.e("KBLE_REALTIME", "Erreur écoute course", e)
            }
        }

        // 2. Écoute des joueurs (nouveaux inscrits, portes franchies, classement)
        val jobJoueurs = viewModelScope.launch {
            try {
                KbleSupabase.client.from("joueurs")
                    .selectAsFlow(
                        primaryKey = Joueur::id,
                        filter = FilterOperation("course_id", FilterOperator.EQ, codeCourse)
                    )
                    .catch { e -> Log.e("KBLE_REALTIME", "Erreur flux joueurs", e) }
                    .collect { listeJoueurs ->
                        val joueursClasses = classerJoueurs(listeJoueurs)
                        val moi = joueursClasses.firstOrNull { it.id == joueurId }
                        val tousOntFini = joueursClasses.isNotEmpty() && joueursClasses.all { it.aFini }

                        _uiState.update { s ->
                            s.copy(
                                course = s.course?.copy(joueurs = joueursClasses),
                                joueurLocal = moi ?: s.joueurLocal,
                                ecran = if (tousOntFini) EcranCourse.RESULTATS else s.ecran
                            )
                        }
                        if (tousOntFini) timerJob?.cancel()
                    }
            } catch (e: Exception) {
                Log.e("KBLE_REALTIME", "Erreur écoute joueurs", e)
            }
        }

        realtimeJobs.add(jobCourse)
        realtimeJobs.add(jobJoueurs)
    }

    fun lancerCourse() {
        val c = _uiState.value.course ?: return
        val local = _uiState.value.joueurLocal ?: return
        if (c.etat != EtatCourse.LOBBY || local.nom != c.hote) return

        val depart = System.currentTimeMillis()

        if (!KbleSupabase.isConfigured) {
            val joueurs = c.joueurs.mapIndexed { i, j -> j.copy(position = i + 1, tourActuel = 1) }
            _uiState.update {
                it.copy(
                    course = c.copy(etat = EtatCourse.EN_COURS, joueurs = joueurs, timestampDepart = depart),
                    joueurLocal = joueurs.first { j -> j.id == it.joueurLocal?.id },
                    ecran = EcranCourse.COURSE
                )
            }
            demarrerChrono()
            return
        }

        viewModelScope.launch {
            try {
                KbleSupabase.client.from("courses").update(
                    {
                        set("etat", EtatCourse.EN_COURS.name)
                        set("timestamp_depart", depart)
                    }
                ) {
                    filter { eq("id", c.id) }
                }
                //début de course --> chaque joueur est au premier tour
                c.joueurs.forEachIndexed { i, j ->
                    KbleSupabase.client.from("joueurs").update(
                        {
                            set("position", i + 1)
                            set("tour_actuel", 1)
                        }
                    ) {
                        filter { eq("id", j.id) }
                    }
                }
                demarrerChrono()
            } catch (e: Exception) {
                Log.e("KBLE_RACE", "Erreur lancement course Supabase", e)
            }
        }
    }

    private fun demarrerChrono() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(100)
                val s = _uiState.value
                val c = s.course ?: break
                if (c.etat != EtatCourse.EN_COURS) break
                val now = System.currentTimeMillis()
                val joueurMAJ = s.joueurLocal?.let { j ->
                    if (!j.aFini) j.copy(tempsMs = now - c.timestampDepart) else j
                } ?: break
                _uiState.update { it.copy(joueurLocal = joueurMAJ) }
            }
        }
    }

    fun enregistrerPassagePorte() {
        val s = _uiState.value
        val c = s.course ?: return
        val local = s.joueurLocal ?: return
        if (c.etat != EtatCourse.EN_COURS || local.aFini) return

        val now = System.currentTimeMillis()
        val nouvellePorte = local.dernierePorte + 1
        val nouveauTour = (nouvellePorte / c.portesParTour) + 1
        val aFini = nouvellePorte >= c.nombreToursTotal * c.portesParTour
        val temps = now - c.timestampDepart

        if (!KbleSupabase.isConfigured) {
            val joueursMAJ = c.joueurs.map { j ->
                if (j.id == local.id) {
                    j.copy(dernierePorte = nouvellePorte, tourActuel = if (aFini) c.nombreToursTotal else nouveauTour.coerceAtMost(c.nombreToursTotal), tempsMs = temps, aFini = aFini)
                } else j
            }
            val joueursClasses = classerJoueurs(joueursMAJ)
            val courseTerminee = joueursClasses.all { it.aFini }
            _uiState.update {
                it.copy(
                    course = c.copy(joueurs = joueursClasses, etat = if (courseTerminee) EtatCourse.TERMINEE else EtatCourse.EN_COURS),
                    joueurLocal = joueursClasses.first { j -> j.id == local.id },
                    ecran = if (courseTerminee) EcranCourse.RESULTATS else EcranCourse.COURSE
                )
            }
            if (courseTerminee) timerJob?.cancel()
            return
        }

        viewModelScope.launch {
            try {
                KbleSupabase.client.from("joueurs").update(
                    {
                        set("derniere_porte", nouvellePorte)
                        set("tour_actuel", if (aFini) c.nombreToursTotal else nouveauTour.coerceAtMost(c.nombreToursTotal))
                        set("temps_ms", temps)
                        set("a_fini", aFini)
                        set("rang_secteur", 0)
                    }
                ) {
                    filter { eq("id", local.id) }
                }
            } catch (e: Exception) {
                Log.e("KBLE_RACE", "Erreur mise à jour porte Supabase", e)
            }
        }
    }

    fun simulerAdversaire() {
        val c = _uiState.value.course ?: return
        val local = _uiState.value.joueurLocal ?: return
        if (c.etat != EtatCourse.EN_COURS) return

        val adversaires = c.joueurs.filter { it.id != local.id && !it.aFini }
        if (adversaires.isEmpty()) return

        val cible = adversaires[Random.nextInt(adversaires.size)]
        val now = System.currentTimeMillis()
        val nouvellePorte = cible.dernierePorte + 1
        val nouveauTour = (nouvellePorte / c.portesParTour) + 1
        val aFini = nouvellePorte >= c.nombreToursTotal * c.portesParTour
        val temps = now - c.timestampDepart

        if (!KbleSupabase.isConfigured) {
            val joueursMAJ = c.joueurs.map { j ->
                if (j.id == cible.id) {
                    j.copy(dernierePorte = nouvellePorte, tourActuel = if (aFini) c.nombreToursTotal else nouveauTour.coerceAtMost(c.nombreToursTotal), tempsMs = temps, aFini = aFini)
                } else j
            }
            val joueursClasses = classerJoueurs(joueursMAJ)
            val courseTerminee = joueursClasses.all { it.aFini }
            _uiState.update {
                it.copy(
                    course = c.copy(joueurs = joueursClasses, etat = if (courseTerminee) EtatCourse.TERMINEE else EtatCourse.EN_COURS),
                    joueurLocal = joueursClasses.first { j -> j.id == local.id },
                    ecran = if (courseTerminee) EcranCourse.RESULTATS else EcranCourse.COURSE
                )
            }
            if (courseTerminee) timerJob?.cancel()
            return
        }

        viewModelScope.launch {
            try {
                KbleSupabase.client.from("joueurs").update(
                    {
                        set("derniere_porte", nouvellePorte)
                        set("tour_actuel", if (aFini) c.nombreToursTotal else nouveauTour.coerceAtMost(c.nombreToursTotal))
                        set("temps_ms", temps)
                        set("a_fini", aFini)
                    }
                ) {
                    filter { eq("id", cible.id) }
                }
            } catch (e: Exception) {
                Log.e("KBLE_RACE", "Erreur simulation Supabase", e)
            }
        }
    }

    fun quitterCourse() {
        val s = _uiState.value
        val local = s.joueurLocal
        val c = s.course

        timerJob?.cancel()
        realtimeJobs.forEach { it.cancel() }
        realtimeJobs.clear()

        if (KbleSupabase.isConfigured && local != null) {
            viewModelScope.launch {
                try {
                    KbleSupabase.client.from("joueurs").delete {
                        filter { eq("id", local.id) }
                    }
                    if (c != null && c.hote == local.nom && c.etat == EtatCourse.LOBBY) {
                        KbleSupabase.client.from("courses").delete {
                            filter { eq("id", c.id) }
                        }
                    }
                } catch (e: Exception) {
                    Log.e("KBLE_RACE", "Erreur suppression joueur Supabase", e)
                }
            }
        }

        _uiState.update { CourseUiState() }
    }

    private fun chargerBalisesDuCircuit(circuitId: String?) {
        Log.d("KBLE_RACE", "Tentative chargement balises pour circuitId=$circuitId")
        if (circuitId == null || !KbleSupabase.isConfigured) return

        viewModelScope.launch {
            try {
                val balises = KbleSupabase.client
                    .from("balises_circuit")
                    .select { filter { eq("circuit_id", circuitId) } }
                    .decodeList<BaliseBleTrack>()
                    .sortedBy { it.ordrePorte }

                _uiState.update { it.copy(balisesDuCircuit = balises) }
                Log.d("KBLE_RACE", "✅ ${balises.size} balises chargées : ${balises.map { it.nom }}")
            } catch (e: Exception) {
                Log.e("KBLE_RACE", "❌ Erreur chargement balises", e)
            }
        }
    }

    private fun classerJoueurs(joueurs: List<Joueur>): List<Joueur> =
        joueurs.sortedWith(compareByDescending<Joueur> { it.tourActuel }
            .thenByDescending { it.dernierePorte }
            .thenBy { it.rangSecteur }
            .thenBy { it.tempsMs })
            .mapIndexed { i, j -> j.copy(position = i + 1) }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        realtimeJobs.forEach { it.cancel() }
    }

    private val focalePixels = 600.0 // À calibrer une fois : largeurPx * 1.0m / 0.15m

    private fun chargerKartsDeLaCourse(codeCourse: String) {
        if (!KbleSupabase.isConfigured) return
        viewModelScope.launch {
            try {
                val karts = KbleSupabase.client
                    .from("karts")
                    .select { filter { eq("course_id", codeCourse) } }
                    .decodeList<KartDb>()
                    .sortedBy { it.numeroKart }
                _uiState.update { it.copy(kartsDeLaCourse = karts) }
            } catch (e: Exception) {
                Log.e("KBLE_RACE", "Erreur chargement karts", e)
            }
        }
    }

    fun choisirKart(numeroKart: Int) {
        val local = _uiState.value.joueurLocal ?: return
        val course = _uiState.value.course ?: return
        // Empêche de prendre un kart déjà choisi par un autre joueur
        if (course.joueurs.any { it.numeroKart == numeroKart && it.id != local.id }) return

        if (!KbleSupabase.isConfigured) {
            val joueursMaj = course.joueurs.map {
                if (it.id == local.id) it.copy(numeroKart = numeroKart) else it
            }
            _uiState.update {
                it.copy(
                    course = course.copy(joueurs = joueursMaj),
                    joueurLocal = local.copy(numeroKart = numeroKart)
                )
            }
            return
        }

        viewModelScope.launch {
            try {
                KbleSupabase.client.from("joueurs").update({
                    set("numero_kart", numeroKart)
                }) {
                    filter { eq("id", local.id) }
                }
            } catch (e: Exception) {
                Log.e("KBLE_RACE", "Erreur choix kart", e)
            }
        }
    }

    fun onArucoDetectes(detections: List<DetectionAruco>) {
        val state = _uiState.value
        val course = state.course ?: return
        val moi = state.joueurLocal ?: return

        val tailleMetres = course.tailleArucoCm / 100.0
        var adversairePlusProche: Pair<Joueur, Double>? = null

        val plusProche = detections
            .mapNotNull { det ->
                val kart = state.kartsDeLaCourse.firstOrNull { it.arucoId == det.arucoId } ?: return@mapNotNull null
                val joueur = course.joueurs.firstOrNull { it.numeroKart == kart.numeroKart && it.id != moi.id }
                val distance = (tailleMetres * focalePixels) / det.largeurPx

                if (joueur != null && (adversairePlusProche == null || distance < adversairePlusProche!!.second)) {
                    adversairePlusProche = joueur to distance
                }

                val nomAffiche = joueur?.nom ?: "Kart #${kart.numeroKart} (libre)"
                EcartAdversaire(nomAffiche, kart.numeroKart, distance)
            }
            .minByOrNull { it.distanceMetres }

        _uiState.update { it.copy(adversaireDevant = plusProche) }

        // Vérification de dépassement en direct
        adversairePlusProche?.let { (adversaire, distance) ->
            verifierDepassementAruco(moi, adversaire, distance)
        } ?: run {
            framesConfirmationDepassement = 0
            dernierArucoDepassementId = null
        }
    }

    private fun verifierDepassementAruco(moi: Joueur, adversaire: Joueur, distanceMetres: Double) {
        val course = _uiState.value.course ?: return
        val moiDansCourse = course.joueurs.firstOrNull { it.id == moi.id } ?: return

        Log.d(
            "KBLE_VISION",
            "Check dépassement | moi=${moiDansCourse.nom}(pos=${moiDansCourse.position}, T${moiDansCourse.tourActuel}, P${moiDansCourse.dernierePorte}, rang=${moiDansCourse.rangSecteur}) " +
                    "vs adv=${adversaire.nom}(pos=${adversaire.position}, T${adversaire.tourActuel}, P${adversaire.dernierePorte}, rang=${adversaire.rangSecteur}) | dist=${"%.2f".format(distanceMetres)}m"
        )

        // 1. Garde-fous : même tour, même porte, distance réaliste (< 4m)
        if (moiDansCourse.aFini || adversaire.aFini) return
        if (moiDansCourse.tourActuel != adversaire.tourActuel || moiDansCourse.dernierePorte != adversaire.dernierePorte) return
        if (distanceMetres > 4.0) return

        // Vérifie si je suis actuellement classé devant l'adversaire (sans utiliser le chrono local)
        if (moiDansCourse.position >= adversaire.position) return

        // 2. Confirmation sur 2 détections consécutives (~200ms)
        if (dernierArucoDepassementId == adversaire.numeroKart) {
            framesConfirmationDepassement++
        } else {
            dernierArucoDepassementId = adversaire.numeroKart
            framesConfirmationDepassement = 1
        }
        if (framesConfirmationDepassement < 2) return

        // 3. Cooldown de 1.5s pour ne pas spammer Supabase
        val now = System.currentTimeMillis()
        if (now - dernierDepassementMs < 1500L) return
        dernierDepassementMs = now
        framesConfirmationDepassement = 0

        val nouveauRang = adversaire.rangSecteur + 1
        Log.d(
            "KBLE_VISION",
            "Dépassement détecté ! ${adversaire.nom} passe devant ${moiDansCourse.nom} (${"%.2f".format(distanceMetres)}m) -> rangSecteur=$nouveauRang"
        )

        // 4. Mise à jour locale immédiate (avec re-classement) + synchro Supabase
        val joueursMaj = classerJoueurs(
            course.joueurs.map {
                if (it.id == moiDansCourse.id) it.copy(rangSecteur = nouveauRang) else it
            }
        )
        _uiState.update {
            it.copy(
                course = course.copy(joueurs = joueursMaj),
                joueurLocal = moi.copy(
                    rangSecteur = nouveauRang,
                    position = joueursMaj.firstOrNull { j -> j.id == moi.id }?.position ?: moi.position
                )
            )
        }

        if (KbleSupabase.isConfigured) {
            viewModelScope.launch {
                try {
                    KbleSupabase.client.from("joueurs").update({
                        set("rang_secteur", nouveauRang)
                    }) {
                        filter { eq("id", moiDansCourse.id) }
                    }
                } catch (e: Exception) {
                    Log.e("KBLE_VISION", "Erreur synchro dépassement", e)
                }
            }
        }
    }

    private val raceScanCallback = object : android.bluetooth.le.ScanCallback() {
        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val state = _uiState.value
            val course = state.course ?: return
            val local = state.joueurLocal ?: return
            val balises = state.balisesDuCircuit

            if (course.etat != EtatCourse.EN_COURS || local.aFini || balises.isEmpty()) {
                Log.d("KBLE_RACE_BLE", "Ignoré : etat=${course.etat}, aFini=${local.aFini}, nbBalises=${balises.size}")
                return
            }

            val nomAppareil = result.scanRecord?.deviceName ?: result.device.name ?: return
            val indexAttendu = local.dernierePorte % balises.size
            val baliseAttendue = balises[indexAttendu]

            if (!nomAppareil.equals(baliseAttendue.nom, ignoreCase = true)) return

            val rssiBrut = result.rssi
            val ancienneValeur = historiqueLissage[nomAppareil] ?: -100.0
            val rssiLisse = (alphaEma * rssiBrut) + ((1.0 - alphaEma) * ancienneValeur)
            historiqueLissage[nomAppareil] = rssiLisse
            val rssiFinal = Math.round(rssiLisse).toInt()

            Log.d("KBLE_RACE_BLE", "Vu ${baliseAttendue.nom} | Brut=$rssiBrut | Lissé=$rssiFinal | Seuil=${baliseAttendue.seuilRssiCalibration}")

            val maintenant = System.currentTimeMillis()
            if (rssiFinal >= baliseAttendue.seuilRssiCalibration) {
                lecturesConsecutivesValides++
                val maintenant = System.currentTimeMillis()
                if (lecturesConsecutivesValides >= 2 && (maintenant - dernierPassageMs) > cooldownPassageMs) {
                    dernierPassageMs = maintenant
                    lecturesConsecutivesValides = 0
                    historiqueLissage.remove(nomAppareil)
                    Log.w("KBLE_RACE_BLE", "🏁 PASSAGE VALIDÉ !")
                    enregistrerPassagePorte()
                }
            } else {
                lecturesConsecutivesValides = 0
            }
        }
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun demarrerScanCourse(scanner: android.bluetooth.le.BluetoothLeScanner?) {
        historiqueLissage.clear()
        val settings = android.bluetooth.le.ScanSettings.Builder()
            .setScanMode(android.bluetooth.le.ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        scanner?.startScan(null, settings, raceScanCallback)
        Log.d("KBLE_RACE", "Scanner BLE de course démarré")
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun arreterScanCourse(scanner: android.bluetooth.le.BluetoothLeScanner?) {
        scanner?.stopScan(raceScanCallback)
        Log.d("KBLE_RACE", "Scanner BLE de course arrêté")
    }
}

/** Écrans du flux de course */
enum class EcranCourse { ACCUEIL, LOBBY, COURSE, RESULTATS }

data class EcartAdversaire(
    val nomJoueur: String,
    val numeroKart: Int,
    val distanceMetres: Double
)

/** État complet de l'UI course */
data class CourseUiState(
    val course: Course? = null,
    val joueurLocal: Joueur? = null,
    val ecran: EcranCourse = EcranCourse.ACCUEIL,
    val circuitsDisponibles: List<CircuitDb> = emptyList(),
    val balisesDuCircuit: List<BaliseBleTrack> = emptyList(),
    val kartsDeLaCourse: List<KartDb> = emptyList(),
    val adversaireDevant: EcartAdversaire? = null,
    val chargement: Boolean = false,
    val erreur: String? = null,
    val messageInfo: String? = null
)