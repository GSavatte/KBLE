package com.example.kble.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private fun DrawScope.drawPixelGrid(grid: List<String>, palette: Map<Char, Color>) {
    val rows = grid.size
    val cols = grid.first().length
    val pw = size.width / cols
    val ph = size.height / rows
    grid.forEachIndexed { y, row ->
        row.forEachIndexed { x, ch ->
            palette[ch]?.let { color ->
                drawRect(color, Offset(x * pw, y * ph), Size(pw + 0.5f, ph + 0.5f))
            }
        }
    }
}

@Composable
fun PixelGoogleButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(48.dp)
            .background(Color.White)
            .border(2.dp, Color(0xFFD0CFD8))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(34.dp)) {
            val grid = listOf(
                "....RRRRRR....",
                "..RRRRRRRRRR..",
                ".RRRR....RRRR.",
                ".RRR........R.",
                "YYYY..........",
                "YYYY..........",
                "YYYY....BBBBBB",
                "YYYY....BBBBBB",
                ".GGG......BBB.",
                ".GGGG....BBBB.",
                "..GGGGGGGGGG..",
                "....GGGGGG...."
            )
            drawPixelGrid(
                grid,
                mapOf(
                    'R' to Color(0xFFEA4335),
                    'Y' to Color(0xFFFBBC05),
                    'G' to Color(0xFF34A853),
                    'B' to Color(0xFF4285F4)
                )
            )
        }
    }
}

@Composable
fun PixelSteeringWheelIcon(size: Dp = 36.dp) {
    Canvas(Modifier.size(size)) {
        val grid = listOf(
            "....KKKKKK....",
            "..KKOOOOOOKK..",
            ".KOOYYYYYYOOK.",
            ".KOYKKKKKKYOK.",
            "KOYK......KYOK",
            "KOYKKKKKKKKYOK",
            "KOYOOOOOOOOYOK",
            "KOYKKOOOOOKYOK",
            ".KOYK.KK.KYOK.",
            ".KOOY.KK.YOOK.",
            "..KKOOOOOOKK..",
            "....KKKKKK...."
        )
        drawPixelGrid(
            grid,
            mapOf('K' to Color(0xFF4A2400), 'O' to Color(0xFFFF8C00), 'Y' to Color(0xFFFFD84D))
        )
    }
}

@Composable
fun PixelCheckeredFlagIcon(size: Dp = 36.dp) {
    Canvas(Modifier.size(size)) {
        val grid = listOf(
            "..KKWWKKWWKK..",
            "..WWKKWWKKWW..",
            "..KKWWKKWWKK..",
            "..WWKKWWKKWW..",
            "..KKWWKKWWKK..",
            "..PP..........",
            "..PP..........",
            "..PP..........",
            "..PP..........",
            "..PP.........."
        )
        drawPixelGrid(
            grid,
            mapOf('K' to Color(0xFF14141C), 'W' to Color.White, 'P' to Color(0xFF6B204A))
        )
    }
}

@Composable
fun PixelTrophyIcon(size: Dp = 30.dp) {
    Canvas(Modifier.size(size)) {
        val grid = listOf(
            "..KKKKKKKK..",
            "KKYYYYYYYYKK",
            "KYKKYYYYKKYK",
            "KYKKYYYYKKYK",
            ".KKYYYYYYKK.",
            "...KKYYKK...",
            "....KYYK....",
            "....KYYK....",
            "..KKOOOOOKK.",
            ".KKKKKKKKKK."
        )
        drawPixelGrid(
            grid,
            mapOf('K' to Color(0xFF3D2600), 'Y' to Color(0xFFFFD83B), 'O' to Color(0xFFD98A00))
        )
    }
}

@Composable
fun PixelGearIcon(size: Dp = 30.dp) {
    Canvas(Modifier.size(size)) {
        val grid = listOf(
            "....KKKK....",
            ".KK.KPPK.KK.",
            "KPPKKPPKKPPK",
            ".KPPPPPPPPK.",
            "KKPPKKKKPPKK",
            "KPPPK..KPPPK",
            "KPPPK..KPPPK",
            "KKPPKKKKPPKK",
            ".KPPPPPPPPK.",
            "KPPKKPPKKPPK",
            ".KK.KPPK.KK.",
            "....KKKK...."
        )
        drawPixelGrid(
            grid,
            mapOf('K' to Color(0xFF21073B), 'P' to Color(0xFFB85CFF))
        )
    }
}

@Composable
fun PixelLightningIcon(size: Dp = 18.dp) {
    Canvas(Modifier.size(size)) {
        val grid = listOf(
            "....YYY.",
            "...YYY..",
            "..YYY...",
            ".YYYYYY.",
            "...YYY..",
            "..YYY...",
            ".YYY....",
            "YY......"
        )
        drawPixelGrid(grid, mapOf('Y' to Color(0xFFFFE600)))
    }
}

@Composable
fun PixelF1CarIcon(mirrored: Boolean = false, size: Dp = 28.dp) {
    Canvas(Modifier.size(size)) {
        val raw = listOf(
            "............",
            "............",
            ".KK......KK.",
            ".KK.RRRR.KK.",
            "RRRRRRRRRRRR",
            ".KKRRRRRRKK.",
            "............"
        )
        val grid = if (mirrored) raw.map { it.reversed() } else raw
        drawPixelGrid(grid, mapOf('R' to Color(0xFFFF2438), 'K' to Color(0xFF15151C)))
    }
}

@Composable
fun PixelPilotAvatar(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(Color(0xFFE01868)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) {
            // Fond cyber rose/rouge en diagonale
            drawRect(Color(0xFF1A0816))
            drawLine(Color(0xFFFF2E8B), Offset(0f, size.height * 0.8f), Offset(size.width, 0f), strokeWidth = 10f)
            drawLine(Color(0xFF70FF9C), Offset(0f, size.height), Offset(size.width * 0.7f, 0f), strokeWidth = 4f)
        }
        Canvas(Modifier.size(72.dp)) {
            val grid = listOf(
                "....KKKKKK....",
                "..KKWWWWWWKK..",
                ".KWWBBBBBBWWK.",
                ".KWBBBBBBBBWK.",
                "KWWBCCCCCCBWWK",
                "KWWBCCCCCCBWWK",
                "KWWBBBBBBBBWWK",
                ".KWKKKKKKKKWK.",
                ".KWRRRRRRRRWK.",
                "..KRRRRRRRRK..",
                ".KKRRRRRRRRKK.",
                "KRRRRWWWWWRRRK"
            )
            drawPixelGrid(
                grid,
                mapOf(
                    'K' to Color(0xFF12121A),
                    'W' to Color.White,
                    'B' to Color(0xFF1E2B48),
                    'C' to Color(0xFF3AD8FF),
                    'R' to Color(0xFFE8254A)
                )
            )
        }
    }
}
