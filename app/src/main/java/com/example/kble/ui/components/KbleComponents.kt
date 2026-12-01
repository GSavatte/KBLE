package com.example.kble.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kble.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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

/** Logo KBLE vectoriel (soleil vert à pointes, drapeaux à damiers, lettrage incliné blanc/contour) */
@Composable
fun KbleLogo(modifier: Modifier = Modifier, height: Dp = 110.dp) {
    Canvas(modifier = modifier.height(height).aspectRatio(1.9f)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.46f

        // 1. Halo vert hérissé
        val spikes = 22
        val outerR = h * 0.44f
        val innerR = h * 0.34f
        val burstPath = Path().apply {
            for (i in 0 until spikes * 2) {
                val r = if (i % 2 == 0) outerR else innerR
                val a = (i * PI / spikes).toFloat()
                val x = cx + cos(a) * r
                val y = cy + sin(a) * r
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(burstPath, color = Color(0xFF6B9324))

        // 2. Deux drapeaux à damiers croisés
        fun drawFlag(leftSide: Boolean) {
            val dir = if (leftSide) -1f else 1f
            val cols = 5
            val rows = 3
            val fw = w * 0.18f
            val fh = h * 0.19f
            val startX = cx + dir * w * 0.11f - (if (leftSide) fw else 0f)
            val startY = h * 0.10f
            drawRect(Color(0xFF10222E), Offset(startX - 3f, startY - 3f), Size(fw + 6f, fh + 6f))
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val col = if ((r + c) % 2 == 0) Color.White else Color(0xFF151924)
                    val wave = sin((c + 0.5) * 0.9).toFloat() * 4f * dir
                    drawRect(
                        color = col,
                        topLeft = Offset(startX + c * (fw / cols), startY + r * (fh / rows) + wave),
                        size = Size(fw / cols + 1f, fh / rows + 1f)
                    )
                }
            }
        }
        drawFlag(leftSide = true)
        drawFlag(leftSide = false)

        // 3. Bannière sombre derrière KBLE
        val bannerPath = Path().apply {
            moveTo(w * 0.08f, h * 0.40f)
            lineTo(w * 0.94f, h * 0.36f)
            lineTo(w * 0.89f, h * 0.82f)
            lineTo(w * 0.04f, h * 0.85f)
            close()
        }
        drawPath(bannerPath, Color(0xFF0E2233), style = Fill)
        drawPath(bannerPath, Color(0xFF70A228), style = Stroke(width = 5f))

        // 4. Texte KBLE incliné blanc avec contour sombre
        drawContext.canvas.nativeCanvas.apply {
            save()
            skew(-0.18f, 0f)
            val textSizePx = h * 0.44f
            val tx = cx + h * 0.11f
            val ty = h * 0.75f
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = textSizePx
                typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                style = Paint.Style.STROKE
                strokeWidth = h * 0.08f
                color = android.graphics.Color.parseColor("#0D1B2A")
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = textSizePx
                typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                style = Paint.Style.FILL
                color = android.graphics.Color.WHITE
            }
            drawText("KBLE", tx, ty, strokePaint)
            drawText("KBLE", tx, ty, fillPaint)
            restore()
        }
    }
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
