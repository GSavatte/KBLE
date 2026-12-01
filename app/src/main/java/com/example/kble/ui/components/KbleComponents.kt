package com.example.kble.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kble.R
import com.example.kble.ui.theme.*

/** Fond sombre KBLE avec halos teal (bas-gauche) et violet (droite) fidèle aux maquettes */
@Composable
fun KbleBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KbleBgDark)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(KbleGlowTeal.copy(alpha = 0.75f), Color.Transparent),
                    center = Offset(size.width * 0.1f, size.height * 0.88f),
                    radius = size.width * 0.85f
                ),
                center = Offset(size.width * 0.1f, size.height * 0.88f),
                radius = size.width * 0.85f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(KbleGlowPurple.copy(alpha = 0.65f), Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height * 0.55f),
                    radius = size.width * 0.8f
                ),
                center = Offset(size.width * 0.9f, size.height * 0.55f),
                radius = size.width * 0.8f
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            content = content
        )
    }
}

/** Logo KBLE (image res/drawable/kble_logo_1024.png) */
@Composable
fun KbleLogo(modifier: Modifier = Modifier, height: Dp = 110.dp) {
    Image(
        painter = painterResource(id = R.drawable.kble_logo_1024),
        contentDescription = "KBLE Logo",
        modifier = modifier.height(height),
        contentScale = ContentScale.Fit
    )
}

/** Champ texte sombre arrondi fidèle aux écrans Connexion / Inscription */
@Composable
fun KbleTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    readOnly: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(KbleInputBg)
            .border(1.5.dp, KbleInputBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge.copy(color = Color(0xFF8C8994))
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    readOnly = readOnly,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    cursorBrush = SolidColor(KbleMint),
                    visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            trailing?.invoke()
        }
    }
}

/** Bouton contour dégradé arrondi (Bienvenue, Connexion, Inscription) */
@Composable
fun KbleOutlineButton(
    text: String,
    onClick: () -> Unit,
    borderBrush: Brush,
    fillBrush: Brush,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(if (enabled) fillBrush else SolidColor(Color(0xFF22222A)))
            .border(2.dp, if (enabled) borderBrush else SolidColor(Color.Gray), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                textAlign = TextAlign.Center
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(12.dp))
                trailingIcon()
            }
        }
    }
}

/** Bouton arcade pixel-art avec relief 3D et ombre sur le texte (écran Accueil) */
@Composable
fun KblePixelButton(
    text: String,
    mainColor: Color,
    highlightColor: Color,
    shadowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    fontSize: TextUnit = 20.sp,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    topRightBadge: (@Composable () -> Unit)? = null
) {
    val activeMain = if (enabled) mainColor else Color(0xFF3E3D48)
    val activeHighlight = if (enabled) highlightColor else Color(0xFF555462)
    val activeShadow = if (enabled) shadowColor else Color(0xFF222129)

    Box(
        modifier = modifier
            .height(height + 10.dp)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        // Corps principal pixelisé avec bordure haute claire et ombre basse foncée
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(activeShadow)
                .padding(bottom = 5.dp, start = 2.dp, end = 2.dp, top = 2.dp)
                .background(activeMain)
        ) {
            // Reflet pixel en haut
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(activeHighlight)
            )
            // Contenu
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (leadingIcon != null) Arrangement.Start else Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(Modifier.width(14.dp))
                }
                PixelOutlinedText(
                    text = text,
                    fontSize = fontSize,
                    modifier = Modifier.weight(1f, fill = leadingIcon != null),
                    textAlign = if (leadingIcon != null) TextAlign.Start else TextAlign.Center
                )
            }
        }
        if (topRightBadge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = (-4).dp)
            ) {
                topRightBadge()
            }
        }
    }
}

/** Texte blanc avec ombre portée noire pour un rendu pixel net lisible sur fond coloré */
@Composable
fun PixelOutlinedText(
    text: String,
    fontSize: TextUnit = 20.sp,
    color: Color = Color.White,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        val style = TextStyle(
            fontFamily = PixelFont,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            lineHeight = fontSize * 1.1f
        )
        Text(
            text = text,
            style = style.copy(color = Color.Black),
            textAlign = textAlign,
            modifier = Modifier.offset(x = 2.dp, y = 2.dp)
        )
        Text(
            text = text,
            style = style.copy(color = color),
            textAlign = textAlign
        )
    }
}
