package com.example.kble.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kble.network.KbleSupabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import io.github.jan.supabase.storage.storage

@Serializable
data class ProfilDb(
    val id: String,
    val pseudo: String,
    @kotlinx.serialization.SerialName("avatar_url") val avatarUrl: String? = null
)

data class AuthUiState(
    val estConnecte: Boolean = false,
    val modeInvite: Boolean = false,
    val profil: ProfilDb? = null,
    val chargement: Boolean = false,
    val erreur: String? = null
) {
    val accesAutorise: Boolean get() = estConnecte || modeInvite
}

class AuthViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()

    init {
        observerSession()
    }

    private fun observerSession() {
        viewModelScope.launch {
            KbleSupabase.client.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val userId = status.session.user?.id ?: return@collect
                        chargerProfil(userId)
                    }
                    is SessionStatus.NotAuthenticated -> {
                        _uiState.update { it.copy(estConnecte = false, profil = null, chargement = false) }
                    }
                    else -> {}
                }
            }
        }
    }

    private suspend fun chargerProfil(userId: String) {
        try {
            val profil = KbleSupabase.client.from("profiles")
                .select { filter { eq("id", userId) } }
                .decodeSingleOrNull<ProfilDb>()
            _uiState.update {
                it.copy(estConnecte = true, modeInvite = false, profil = profil, chargement = false)
            }
        } catch (e: Exception) {
            _uiState.update { it.copy(estConnecte = true, modeInvite = false, chargement = false) }
        }
    }

    fun continuerEnInvite() {
        _uiState.update { it.copy(modeInvite = true, erreur = null) }
    }

    fun inscrire(email: String, motDePasse: String, pseudo: String) {
        val emailPropre = email.trim()
        val pseudoPropre = pseudo.trim()

        // Validation stricte des 3 champs obligatoires
        when {
            pseudoPropre.length < 3 -> {
                _uiState.update { it.copy(erreur = "Le pseudo est obligatoire (3 caractères minimum).") }
                return
            }
            emailPropre.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(emailPropre).matches() -> {
                _uiState.update { it.copy(erreur = "Veuillez entrer une adresse email valide.") }
                return
            }
            motDePasse.length < 6 -> {
                _uiState.update { it.copy(erreur = "Le mot de passe doit contenir au moins 6 caractères.") }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(chargement = true, erreur = null) }
            try {
                KbleSupabase.client.auth.signUpWith(Email) {
                    this.email = emailPropre
                    this.password = motDePasse
                }
                val userId = KbleSupabase.client.auth.currentUserOrNull()?.id
                    ?: throw Exception("Compte créé, mais session introuvable (vérifiez la config email).")

                val profil = ProfilDb(id = userId, pseudo = pseudoPropre)
                KbleSupabase.client.from("profiles").insert(profil)

                _uiState.update {
                    it.copy(estConnecte = true, modeInvite = false, profil = profil, chargement = false)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(chargement = false, erreur = e.message ?: "Erreur lors de l'inscription")
                }
            }
        }
    }

    fun connecter(email: String, motDePasse: String) {
        if (email.isBlank() || motDePasse.isBlank()) {
            _uiState.update { it.copy(erreur = "Veuillez remplir l'email et le mot de passe.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(chargement = true, erreur = null) }
            try {
                KbleSupabase.client.auth.signInWith(Email) {
                    this.email = email.trim()
                    this.password = motDePasse
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(chargement = false, erreur = "Email ou mot de passe incorrect.") }
            }
        }
    }

    fun deconnecter() {
        viewModelScope.launch {
            if (_uiState.value.estConnecte) {
                KbleSupabase.client.auth.signOut()
            }
            _uiState.update { AuthUiState() } // Retourne sur l'écran de connexion (même pour un invité)
        }
    }

    fun mettreAJourPseudo(nouveauPseudo: String, onSuccess: () -> Unit = {}) {
        val profil = _uiState.value.profil ?: return
        val propre = nouveauPseudo.trim()
        if (propre.length < 3) {
            _uiState.update { it.copy(erreur = "3 caractères minimum pour le pseudo.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(chargement = true, erreur = null) }
            try {
                KbleSupabase.client.from("profiles").update({
                    set("pseudo", propre)
                }) {
                    filter { eq("id", profil.id) }
                }
                _uiState.update {
                    it.copy(profil = profil.copy(pseudo = propre), chargement = false)
                }
                onSuccess()
            } catch (e: Exception) {
                _uiState.update { it.copy(chargement = false, erreur = "Ce pseudo est peut-être déjà pris.") }
            }
        }
    }

    fun uploaderAvatar(bytes: ByteArray) {
        val profil = _uiState.value.profil ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(chargement = true, erreur = null) }
            try {
                val chemin = "${profil.id}.jpg"
                val bucket = KbleSupabase.client.storage.from("avatars")
                bucket.upload(chemin, bytes) { upsert = true }

                // Ajout d'un timestamp pour forcer Coil à recharger l'image si elle est remplacée
                val urlPublique = "${bucket.publicUrl(chemin)}?t=${System.currentTimeMillis()}"

                KbleSupabase.client.from("profiles").update({
                    set("avatar_url", urlPublique)
                }) {
                    filter { eq("id", profil.id) }
                }

                _uiState.update {
                    it.copy(profil = profil.copy(avatarUrl = urlPublique), chargement = false)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(chargement = false, erreur = "Erreur upload photo : ${e.message}") }
            }
        }
    }
}