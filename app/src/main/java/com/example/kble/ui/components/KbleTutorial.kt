package com.example.kble.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.kble.R
import com.example.kble.ui.theme.*
import kotlinx.coroutines.launch

data class TutorialSlide(
    val titre: String,
    val description: String,
    @DrawableRes val imageRes: Int? = null,
    val emojiFallback: String = "🏎️"
)

/**
 * Petit bouton "?" à placer dans un Box avec Modifier.align(Alignment.BottomEnd).
 */
@Composable
fun KbleHelpButton(
    slides: List<TutorialSlide>,
    modifier: Modifier = Modifier
) {
    var afficherTuto by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .padding(16.dp)
            .size(48.dp)
            .clip(CircleShape)
            .background(KblePurple)
            .border(2.dp, Color(0xFFC27CFF), CircleShape)
            .clickable { afficherTuto = true },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "?",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }

    if (afficherTuto) {
        KbleTutorialDialog(
            slides = slides,
            onDismiss = { afficherTuto = false }
        )
    }
}

@Composable
fun KbleTutorialDialog(
    slides: List<TutorialSlide>,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val estPremierePage = pagerState.currentPage == 0
    val estDernierePage = pagerState.currentPage == slides.lastIndex

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Carte principale
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KbleSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, KbleMint.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 1. Zone supérieure : Image + flèches gauche/droite
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .background(KbleCardBg)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val slide = slides[page]
                            if (slide.imageRes != null) {
                                Image(
                                    painter = painterResource(id = slide.imageRes),
                                    contentDescription = slide.titre,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp)
                                )
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(slide.emojiFallback, fontSize = 56.sp)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Étape ${page + 1} / ${slides.size}",
                                        color = KbleMintLight,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        // Flèche gauche "<"
                        if (!estPremierePage) {
                            Text(
                                text = "‹",
                                color = Color.White,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 16.dp)
                            )
                        }

                        // Flèche droite ">"
                        if (!estDernierePage) {
                            Text(
                                text = "›",
                                color = Color.White,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 16.dp)
                            )
                        }
                    }

                    // 2. Zone texte explicatif
                    val slideActuelle = slides[pagerState.currentPage]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = slideActuelle.titre,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = KbleMint,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = slideActuelle.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.heightIn(min = 64.dp)
                        )

                        Spacer(Modifier.height(18.dp))

                        // 3. Boutons Retour / Suivant / OK
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                        ) {
                            if (!estPremierePage) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Retour", color = Color.White)
                                }
                            }

                            Button(
                                onClick = {
                                    if (estDernierePage) {
                                        onDismiss()
                                    } else {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = KbleMint),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (estDernierePage) "OK" else "Suivant",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 4. Indicateurs de slides (petits points sous la carte)
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(slides.size) { index ->
                    val actif = index == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .size(if (actif) 9.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (actif) KbleMint else Color.White.copy(alpha = 0.4f))
                    )
                }
            }
        }
    }
}

/** Contenu des 3 tutoriels prêts à l'emploi */
object KbleTutorials {
    val creationCircuit = listOf(
        TutorialSlide(
            titre = "1. Nomme et lance le scan",
            description = "Saisis le nom du circuit, place-toi sur la ligne de départ, puis appuie sur « Démarrer scan ».",
            imageRes = R.drawable.circuit_1,
            emojiFallback = "🏁"
        ),
        TutorialSlide(
            titre = "2. Enregistre chaque balise",
            description = "Marche le long du tracé. Dès que tu es en face d'une balise BLE, touche son nom dans la liste pour enregistrer sa position et son seuil RSSI.",
            imageRes = R.drawable.circuit_2,
            emojiFallback = "📡"
        ),
        TutorialSlide(
            titre = "3. Sauvegarde le circuit",
            description = "Une fois toutes les portes validées dans l'ordre du tour, appuie sur « Valider & Envoyer » pour enregistrer le circuit.",
            imageRes = R.drawable.circuit_3,
            emojiFallback = "✅"
        )
    )

    val hostKarts = listOf(
        TutorialSlide(
            titre = "1. Choisis le circuit et la taille ArUco",
            description = "Sélectionne le circuit calibré et indique la largeur réelle (en cm) des marqueurs ArUco collés à l'arrière des karts.",
            imageRes = R.drawable.host_1,
            emojiFallback = "🗺️"
        ),
        TutorialSlide(
            titre = "2. Scanne chaque kart",
            description = "Appuie sur « Scanner un kart » et vise le marqueur ArUco d'un kart. Dès qu'il est détecté, clique sur « + Ajouter Kart » pour l'associer.",
            imageRes = R.drawable.host_2,
            emojiFallback = "📷"
        ),
        TutorialSlide(
            titre = "3. Crée le lobby",
            description = "Répète l'opération pour tous les karts, puis crée la course et partage le code à 6 caractères aux pilotes.",
            imageRes = R.drawable.host_3,
            emojiFallback = "🚀"
        )
    )

    val rejoindreKart = listOf(
        TutorialSlide(
            titre = "1. Rejoins la course",
            description = "Entre le code affiché sur l'écran de l'organisateur (et ton pseudo si tu es invité), puis appuie sur « Rejoindre une course ».",
            imageRes = R.drawable.join_1,
            emojiFallback = "🔑"
        ),
        TutorialSlide(
            titre = "2. Choisis ton numéro de kart",
            description = "Dans le lobby, sélectionne le numéro correspondant au kart dans lequel tu t'installes. Les karts déjà pris sont grisés.",
            imageRes = R.drawable.join_2,
            emojiFallback = "🏎️"
        ),
        TutorialSlide(
            titre = "3. Fixe ton téléphone",
            description = "Place ton téléphone face à la piste (caméra arrière dégagée) et attends que l'organisateur lance le départ !",
            imageRes = R.drawable.join_3,
            emojiFallback = "📱"
        )
    )
}