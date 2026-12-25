package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.Booth
import com.example.data.BoothState
import com.example.data.ConsoleType
import com.example.data.GameState
import com.example.data.RoomType
import com.example.data.TvType
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.WarmAmber
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val SHIRT_COLORS = listOf(
    Color(0xFF38BDF8), // Cyan jersey
    Color(0xFFFBBF24), // Amber tee
    Color(0xFF34D399), // Emerald hoodie
    Color(0xFFA78BFA), // Violet shirt
    Color(0xFFFB7185), // Coral tee
    Color(0xFFF97316)  // Orange jersey
)

private val SKIN_COLORS = listOf(
    Color(0xFFF5C191),
    Color(0xFFE0A574),
    Color(0xFFFAD1A5),
    Color(0xFFC98B5A)
)

private val HAIR_COLORS = listOf(
    Color(0xFF1E1B18),
    Color(0xFF2D241E),
    Color(0xFF111827),
    Color(0xFF3F2B1D)
)

private val CHEER_WORDS = listOf("GOL!!", "GAS!", "GG!", "SERU!", "AYO!", "MANTAP!", "MABAR!")

@Composable
fun BoothSceneIllustration(
    booth: Booth,
    modifier: Modifier = Modifier,
    showSpeechBubbles: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "booth_live_${booth.id}")
    // Smooth continuous clock phase 0..2*PI over 4 seconds for varied character loops
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    // Fast jitter clock for controller thumb tapping & ball movement
    val fastPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fastPhase"
    )

    val bubbleTextPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#0B1220")
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val offsetSeed = booth.id * 1.17f

        // 1. Room Backdrop
        val (bgTop, bgBottom, accent) = when (booth.roomType) {
            RoomType.LESEHAN -> Triple(Color(0xFF242B47), Color(0xFF15192B), WarmAmber)
            RoomType.SOFA_REGULER -> Triple(Color(0xFF1D2E4E), Color(0xFF11182B), NeonCyan)
            RoomType.BILIK_AC -> Triple(Color(0xFF12344A), Color(0xFF0D1B2A), Color(0xFF67E8F9))
            RoomType.VIP_PRIVAT -> Triple(Color(0xFF2E1E4E), Color(0xFF120F24), WarmAmber)
            RoomType.ARENA_TURNAMEN -> Triple(Color(0xFF1D2852), Color(0xFF0A0F1E), ElectricViolet)
        }

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(bgTop, bgBottom)),
            cornerRadius = CornerRadius(16f, 16f)
        )

        if (!booth.unlocked) {
            drawRoundRect(
                color = Color(0x66000000),
                cornerRadius = CornerRadius(16f, 16f)
            )
            return@Canvas
        }

        // Subtle wall paneling stripes for cozy warung room depth
        val floorY = h * 0.62f
        val panelCount = 5
        for (i in 1 until panelCount) {
            val px = w * (i.toFloat() / panelCount)
            drawLine(
                color = Color(0x10FFFFFF),
                start = Offset(px, 0f),
                end = Offset(px, floorY),
                strokeWidth = 1.5f
            )
        }

        // Floor surface
        drawRect(
            color = when (booth.roomType) {
                RoomType.LESEHAN -> Color(0xFF332620)
                RoomType.VIP_PRIVAT -> Color(0xFF201A36)
                else -> Color(0xFF1E2942)
            },
            topLeft = Offset(0f, floorY),
            size = Size(w, h - floorY)
        )
        drawLine(
            color = Color(0x30FFFFFF),
            start = Offset(0f, floorY),
            end = Offset(w, floorY),
            strokeWidth = 2f
        )

        // Room props (AC breeze, LED neon, rug, sofa)
        drawRoomDecorations(booth.roomType, w, h, floorY, phase, fastPhase)

        // 2. Wooden TV Stand & TV
        val standW = w * 0.62f
        val standX = (w - standW) / 2f
        val standY = floorY - h * 0.09f
        drawRoundRect(
            color = Color(0xFF4A3428),
            topLeft = Offset(standX, standY),
            size = Size(standW, h * 0.11f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = Color(0xFF6B4C3B),
            topLeft = Offset(standX, standY),
            size = Size(standW, h * 0.03f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        val (tvW, tvH) = when (booth.tvType) {
            TvType.TABUNG -> Pair(w * 0.30f, h * 0.27f)
            TvType.LED_32 -> Pair(w * 0.40f, h * 0.29f)
            TvType.SMART_4K -> Pair(w * 0.50f, h * 0.32f)
            TvType.OLED_55 -> Pair(w * 0.58f, h * 0.35f)
        }
        val tvX = (w - tvW) / 2f
        val tvY = standY - tvH - h * 0.025f

        // Dynamic TV screen glow projecting onto room
        if (booth.state == BoothState.MAIN || booth.state == BoothState.SELESAI) {
            val glowColor = if (booth.state == BoothState.SELESAI) WarmAmber else accent
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.28f + 0.12f * sin(phase + offsetSeed)), Color.Transparent),
                    center = Offset(w * 0.5f, tvY + tvH * 0.55f),
                    radius = tvW * 1.15f
                ),
                radius = tvW * 1.15f,
                center = Offset(w * 0.5f, tvY + tvH * 0.55f)
            )
        }

        // TV bezel
        drawRoundRect(
            color = if (booth.tvType == TvType.TABUNG) Color(0xFF475569) else Color(0xFF0F172A),
            topLeft = Offset(tvX, tvY),
            size = Size(tvW, tvH),
            cornerRadius = CornerRadius(if (booth.tvType == TvType.TABUNG) 10f else 5f, if (booth.tvType == TvType.TABUNG) 10f else 5f)
        )

        // TV Animated Screen Content
        val pad = 3.5f
        val sLeft = tvX + pad
        val sTop = tvY + pad
        val sW = tvW - pad * 2
        val sH = tvH - pad * 2
        drawAnimatedTvScreen(
            booth = booth,
            sLeft = sLeft,
            sTop = sTop,
            sW = sW,
            sH = sH,
            phase = phase + offsetSeed,
            fastPhase = fastPhase + offsetSeed
        )

        // 3. PS Console on stand
        drawConsoleUnit(booth.consoleType, standX + standW * 0.74f, standY, booth.state, fastPhase)

        // 4. Snack prop on floor/table if snack was ordered!
        if (booth.state == BoothState.MAIN && booth.snacksSoldCount > 0) {
            drawSnackProps(w * 0.14f, floorY + h * 0.06f, h, fastPhase)
        }

        // 5. ANIMATED CUSTOMERS (Warung Life Simulator style!)
        when (booth.state) {
            BoothState.MAIN -> {
                val playerCount = if (booth.controllers >= 4) 3 else 2
                val positions = when (playerCount) {
                    3 -> listOf(0.24f, 0.50f, 0.76f)
                    else -> listOf(0.34f, 0.66f)
                }
                positions.forEachIndexed { idx, fracX ->
                    val charSeed = booth.id * 3 + idx
                    val isCelebrating = sin(phase + offsetSeed + idx * 2.1f) > 0.76f
                    val leanX = sin(fastPhase + charSeed * 1.4f) * (w * 0.022f)
                    val bobY = -abs(sin(fastPhase * 1.2f + charSeed)) * (h * 0.032f) -
                        (if (isCelebrating) h * 0.045f else 0f)

                    drawPlayingCustomer(
                        centerX = w * fracX + leanX,
                        seatY = floorY + h * 0.25f + bobY,
                        unitScale = h / 110f,
                        shirtColor = SHIRT_COLORS[charSeed % SHIRT_COLORS.size],
                        skinColor = SKIN_COLORS[charSeed % SKIN_COLORS.size],
                        hairColor = HAIR_COLORS[charSeed % HAIR_COLORS.size],
                        hasCap = (charSeed % 3 == 0),
                        isCelebrating = isCelebrating,
                        controllerShake = sin(fastPhase * 2.6f + charSeed) * 2.5f
                    )

                    if (showSpeechBubbles && isCelebrating) {
                        val word = CHEER_WORDS[(charSeed + ((phase / 3.14f).toInt())) % CHEER_WORDS.size]
                        drawMiniSpeechBubble(
                            text = word,
                            cx = w * fracX + leanX,
                            cy = floorY - h * 0.02f + bobY,
                            scale = h / 110f,
                            bgColor = if (idx == 0) WarmAmber else NeonCyan,
                            textPaint = bubbleTextPaint
                        )
                    }
                }
            }

            BoothState.SELESAI -> {
                // Happy customer waving hand ready to pay!
                val wave = sin(fastPhase * 1.7f + offsetSeed)
                val jump = -abs(sin(fastPhase + offsetSeed)) * (h * 0.03f)
                drawStandingCustomer(
                    centerX = w * 0.42f,
                    feetY = floorY + h * 0.30f + jump,
                    unitScale = h / 108f,
                    shirtColor = SHIRT_COLORS[booth.id % SHIRT_COLORS.size],
                    skinColor = SKIN_COLORS[booth.id % SKIN_COLORS.size],
                    hairColor = HAIR_COLORS[booth.id % HAIR_COLORS.size],
                    waveAmount = wave,
                    isHappy = true
                )
                // Floating golden coin sparkles
                val coinY = floorY + h * 0.02f - abs(sin(phase + offsetSeed)) * h * 0.14f
                drawCircle(color = WarmAmber, radius = h * 0.055f, center = Offset(w * 0.66f, coinY))
                drawCircle(color = Color(0xFFFEF08A), radius = h * 0.032f, center = Offset(w * 0.66f, coinY))

                if (showSpeechBubbles) {
                    drawMiniSpeechBubble(
                        text = "BAYAR!",
                        cx = w * 0.42f,
                        cy = floorY - h * 0.06f + jump,
                        scale = h / 110f,
                        bgColor = WarmAmber,
                        textPaint = bubbleTextPaint
                    )
                }
            }

            BoothState.ERROR -> {
                // Smoke puffs rising from console
                val cX = standX + standW * 0.74f
                for (i in 0..2) {
                    val t = ((phase / (2f * PI.toFloat())) + i * 0.33f) % 1f
                    drawCircle(
                        color = Color(0xFFCBD5E1).copy(alpha = (1f - t) * 0.55f),
                        radius = (5f + t * 11f) * (h / 100f),
                        center = Offset(cX + sin(t * 6f + i) * 8f, standY - t * h * 0.35f)
                    )
                }
                // Frustrated character jumping slightly
                val frustJump = -abs(sin(fastPhase * 1.4f)) * (h * 0.025f)
                drawStandingCustomer(
                    centerX = w * 0.35f,
                    feetY = floorY + h * 0.29f + frustJump,
                    unitScale = h / 112f,
                    shirtColor = CoralAlert,
                    skinColor = SKIN_COLORS[booth.id % SKIN_COLORS.size],
                    hairColor = HAIR_COLORS[booth.id % HAIR_COLORS.size],
                    waveAmount = sin(fastPhase * 3f),
                    isHappy = false
                )
                if (showSpeechBubbles) {
                    drawMiniSpeechBubble(
                        text = "ERROR!",
                        cx = w * 0.35f,
                        cy = floorY - h * 0.05f + frustJump,
                        scale = h / 110f,
                        bgColor = CoralAlert,
                        textPaint = bubbleTextPaint
                    )
                }
            }

            BoothState.KOSONG -> {
                // Empty cozy seat waiting for customers
                val blink = if (sin(fastPhase * 0.8f + offsetSeed) > 0f) 0.9f else 0.2f
                drawCircle(
                    color = NeonCyan.copy(alpha = blink),
                    radius = 2.6f,
                    center = Offset(tvX + tvW - 7f, tvY + tvH - 6f)
                )
            }
        }
    }
}

private fun DrawScope.drawRoomDecorations(
    roomType: RoomType,
    w: Float,
    h: Float,
    floorY: Float,
    phase: Float,
    fastPhase: Float
) {
    val pulse = (sin(phase) + 1f) / 2f
    when (roomType) {
        RoomType.LESEHAN -> {
            // Warm woven floor carpet
            drawRoundRect(
                color = Color(0x8892400E),
                topLeft = Offset(w * 0.10f, floorY + h * 0.04f),
                size = Size(w * 0.80f, h * 0.28f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = Color(0x66FBBF24),
                topLeft = Offset(w * 0.14f, floorY + h * 0.07f),
                size = Size(w * 0.72f, h * 0.22f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 2f)
            )
        }
        RoomType.SOFA_REGULER -> {
            // Cozy backrest sofa
            drawRoundRect(
                color = Color(0xFF334155),
                topLeft = Offset(w * 0.18f, floorY + h * 0.06f),
                size = Size(w * 0.64f, h * 0.24f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = Color(0xFF475569),
                topLeft = Offset(w * 0.22f, floorY + h * 0.10f),
                size = Size(w * 0.56f, h * 0.15f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
        RoomType.BILIK_AC -> {
            // AC unit blowing cool breeze streaks
            drawRoundRect(
                color = Color(0xFFE2E8F0),
                topLeft = Offset(w * 0.06f, h * 0.08f),
                size = Size(w * 0.26f, h * 0.11f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            val breezeShift = (fastPhase / (2f * PI.toFloat())) * h * 0.08f
            for (i in 0..2) {
                val bx = w * (0.10f + i * 0.07f)
                drawLine(
                    color = Color(0x9967E8F9),
                    start = Offset(bx, h * 0.21f + breezeShift * 0.5f),
                    end = Offset(bx - 3f, h * 0.28f + breezeShift),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )
            }
            // Sofa
            drawRoundRect(
                color = Color(0xFF1E3A5F),
                topLeft = Offset(w * 0.18f, floorY + h * 0.06f),
                size = Size(w * 0.64f, h * 0.24f),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
        RoomType.VIP_PRIVAT -> {
            drawLine(
                color = WarmAmber.copy(alpha = 0.65f + 0.35f * pulse),
                start = Offset(w * 0.05f, h * 0.07f),
                end = Offset(w * 0.95f, h * 0.07f),
                strokeWidth = 3.5f
            )
            drawLine(
                color = NeonCyan.copy(alpha = 0.75f),
                start = Offset(w * 0.04f, floorY),
                end = Offset(w * 0.96f, floorY),
                strokeWidth = 2.5f
            )
            drawRoundRect(
                color = Color(0xFF1F2937),
                topLeft = Offset(w * 0.15f, floorY + h * 0.05f),
                size = Size(w * 0.70f, h * 0.26f),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
        RoomType.ARENA_TURNAMEN -> {
            drawLine(
                color = ElectricViolet.copy(alpha = 0.85f),
                start = Offset(w * 0.06f, floorY),
                end = Offset(w * 0.16f, h * 0.07f),
                strokeWidth = 3.5f
            )
            drawLine(
                color = NeonCyan.copy(alpha = 0.85f),
                start = Offset(w * 0.94f, floorY),
                end = Offset(w * 0.84f, h * 0.07f),
                strokeWidth = 3.5f
            )
            drawLine(
                color = WarmAmber.copy(alpha = 0.7f + 0.3f * pulse),
                start = Offset(w * 0.16f, h * 0.07f),
                end = Offset(w * 0.84f, h * 0.07f),
                strokeWidth = 3.5f
            )
        }
    }
}

private fun DrawScope.drawAnimatedTvScreen(
    booth: Booth,
    sLeft: Float,
    sTop: Float,
    sW: Float,
    sH: Float,
    phase: Float,
    fastPhase: Float
) {
    when (booth.state) {
        BoothState.KOSONG -> {
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A))),
                topLeft = Offset(sLeft, sTop),
                size = Size(sW, sH),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
        BoothState.MAIN -> {
            val isRacing = booth.gameTitle.contains("Balap", true) || booth.gameTitle.contains("Kart", true)
            if (isRacing) {
                // Animated racing track perspective
                drawRect(color = Color(0xFF0C4A6E), topLeft = Offset(sLeft, sTop), size = Size(sW, sH * 0.45f))
                drawRect(color = Color(0xFF334155), topLeft = Offset(sLeft, sTop + sH * 0.45f), size = Size(sW, sH * 0.55f))
                val shift = sin(phase * 1.3f) * (sW * 0.14f)
                val roadPath = Path().apply {
                    moveTo(sLeft + sW * 0.42f + shift, sTop + sH * 0.45f)
                    lineTo(sLeft + sW * 0.58f + shift, sTop + sH * 0.45f)
                    lineTo(sLeft + sW * 0.88f, sTop + sH)
                    lineTo(sLeft + sW * 0.12f, sTop + sH)
                    close()
                }
                drawPath(roadPath, Color(0xFF1E293B))
                drawCircle(
                    color = WarmAmber,
                    radius = sH * 0.10f,
                    center = Offset(sLeft + sW * 0.5f + shift * 0.5f, sTop + sH * 0.78f)
                )
            } else {
                // Animated football/mabar arena pitch
                drawRect(color = Color(0xFF065F46), topLeft = Offset(sLeft, sTop), size = Size(sW, sH))
                drawLine(
                    color = Color(0x88FFFFFF),
                    start = Offset(sLeft + sW * 0.5f, sTop),
                    end = Offset(sLeft + sW * 0.5f, sTop + sH),
                    strokeWidth = 1.5f
                )
                drawCircle(
                    color = Color(0x66FFFFFF),
                    radius = sH * 0.22f,
                    center = Offset(sLeft + sW * 0.5f, sTop + sH * 0.5f),
                    style = Stroke(width = 1.5f)
                )
                // Moving ball & mini dots
                val bx = sLeft + sW * (0.5f + 0.35f * sin(fastPhase))
                val by = sTop + sH * (0.5f + 0.28f * cos(phase * 1.8f))
                drawCircle(color = Color.White, radius = sH * 0.09f, center = Offset(bx, by))
                drawCircle(
                    color = NeonCyan,
                    radius = sH * 0.09f,
                    center = Offset(sLeft + sW * (0.3f + 0.15f * cos(phase)), sTop + sH * 0.45f)
                )
                drawCircle(
                    color = WarmAmber,
                    radius = sH * 0.09f,
                    center = Offset(sLeft + sW * (0.7f - 0.15f * sin(phase)), sTop + sH * 0.55f)
                )
            }
        }
        BoothState.SELESAI -> {
            drawRect(
                brush = Brush.linearGradient(listOf(WarmAmber, Color(0xFFFDE68A))),
                topLeft = Offset(sLeft, sTop),
                size = Size(sW, sH)
            )
        }
        BoothState.ERROR -> {
            drawRect(
                brush = Brush.linearGradient(listOf(CoralAlert, Color(0xFF7F1D1D))),
                topLeft = Offset(sLeft, sTop),
                size = Size(sW, sH)
            )
            drawLine(
                color = Color.White,
                start = Offset(sLeft + sW * 0.3f, sTop + sH * 0.2f),
                end = Offset(sLeft + sW * 0.7f, sTop + sH * 0.8f),
                strokeWidth = 3f
            )
            drawLine(
                color = Color.White,
                start = Offset(sLeft + sW * 0.7f, sTop + sH * 0.2f),
                end = Offset(sLeft + sW * 0.3f, sTop + sH * 0.8f),
                strokeWidth = 3f
            )
        }
    }
}

private fun DrawScope.drawConsoleUnit(
    type: ConsoleType,
    cX: Float,
    cY: Float,
    state: BoothState,
    fastPhase: Float
) {
    val ledOn = state == BoothState.MAIN || state == BoothState.SELESAI
    val ledColor = when (state) {
        BoothState.ERROR -> CoralAlert
        BoothState.SELESAI -> WarmAmber
        else -> NeonCyan
    }
    when (type) {
        ConsoleType.PS2 -> {
            drawRoundRect(
                color = Color(0xFF0F172A),
                topLeft = Offset(cX - 15f, cY - 8f),
                size = Size(28f, 9f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRect(color = if (ledOn) ledColor else Color(0xFF334155), topLeft = Offset(cX + 6f, cY - 5f), size = Size(4f, 3f))
        }
        ConsoleType.PS3 -> {
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(cX - 16f, cY - 12f),
                size = Size(30f, 12f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawLine(color = Color(0xFFCBD5E1), start = Offset(cX - 12f, cY - 6f), end = Offset(cX + 10f, cY - 6f), strokeWidth = 1.5f)
        }
        ConsoleType.PS4 -> {
            val path = Path().apply {
                moveTo(cX - 15f, cY)
                lineTo(cX - 11f, cY - 12f)
                lineTo(cX + 16f, cY - 12f)
                lineTo(cX + 12f, cY)
                close()
            }
            drawPath(path, Color(0xFF0F172A))
            drawLine(
                color = if (ledOn) ledColor.copy(alpha = 0.7f + 0.3f * sin(fastPhase)) else Color(0xFF475569),
                start = Offset(cX - 11f, cY - 6f),
                end = Offset(cX + 13f, cY - 6f),
                strokeWidth = 2f
            )
        }
        ConsoleType.PS5 -> {
            drawRoundRect(color = Color(0xFF0F172A), topLeft = Offset(cX - 6f, cY - 24f), size = Size(12f, 24f), cornerRadius = CornerRadius(4f, 4f))
            drawRoundRect(color = Color(0xFFF8FAFC), topLeft = Offset(cX - 10f, cY - 27f), size = Size(6f, 27f), cornerRadius = CornerRadius(3f, 3f))
            drawRoundRect(color = Color(0xFFF8FAFC), topLeft = Offset(cX + 5f, cY - 27f), size = Size(6f, 27f), cornerRadius = CornerRadius(3f, 3f))
            drawLine(color = ledColor, start = Offset(cX - 3f, cY - 23f), end = Offset(cX - 3f, cY - 7f), strokeWidth = 2f)
        }
    }
}

private fun DrawScope.drawSnackProps(x: Float, y: Float, h: Float, fastPhase: Float) {
    val s = (h / 110f).coerceIn(0.65f, 1.8f)
    // Mie Instan bowl
    drawRoundRect(
        color = Color(0xFFDC2626),
        topLeft = Offset(x - 8f * s, y),
        size = Size(16f * s, 9f * s),
        cornerRadius = CornerRadius(5f * s, 5f * s)
    )
    drawRect(color = WarmAmber, topLeft = Offset(x - 6f * s, y - 2f * s), size = Size(12f * s, 3f * s))
    // Tiny steam wiggle
    drawLine(
        color = Color(0x99FFFFFF),
        start = Offset(x, y - 4f * s),
        end = Offset(x + sin(fastPhase) * 3f * s, y - 12f * s),
        strokeWidth = 1.5f * s,
        cap = StrokeCap.Round
    )
    // Es Teh glass
    drawRoundRect(
        color = Color(0xFFD97706),
        topLeft = Offset(x + 12f * s, y - 4f * s),
        size = Size(8f * s, 12f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
    drawLine(
        color = Color(0xFFEF4444),
        start = Offset(x + 16f * s, y - 4f * s),
        end = Offset(x + 19f * s, y - 11f * s),
        strokeWidth = 1.5f * s
    )
}

private fun DrawScope.drawPlayingCustomer(
    centerX: Float,
    seatY: Float,
    unitScale: Float,
    shirtColor: Color,
    skinColor: Color,
    hairColor: Color,
    hasCap: Boolean,
    isCelebrating: Boolean,
    controllerShake: Float
) {
    val s = unitScale.coerceIn(0.75f, 1.8f)

    // Soft ground shadow
    drawOval(
        color = Color(0x44000000),
        topLeft = Offset(centerX - 13f * s, seatY - 3f * s),
        size = Size(26f * s, 6f * s)
    )

    // Torso (seen slightly from behind/3-quarter playing toward TV!)
    drawRoundRect(
        color = shirtColor,
        topLeft = Offset(centerX - 10f * s, seatY - 19f * s),
        size = Size(20f * s, 19f * s),
        cornerRadius = CornerRadius(8f * s, 8f * s)
    )

    // Arms (either raised cheering or gripping moving controller!)
    if (isCelebrating) {
        drawLine(
            color = shirtColor,
            start = Offset(centerX - 9f * s, seatY - 15f * s),
            end = Offset(centerX - 17f * s, seatY - 29f * s),
            strokeWidth = 5f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = shirtColor,
            start = Offset(centerX + 9f * s, seatY - 15f * s),
            end = Offset(centerX + 17f * s, seatY - 29f * s),
            strokeWidth = 5f * s,
            cap = StrokeCap.Round
        )
        drawCircle(color = skinColor, radius = 3.2f * s, center = Offset(centerX - 17f * s, seatY - 30f * s))
        drawCircle(color = skinColor, radius = 3.2f * s, center = Offset(centerX + 17f * s, seatY - 30f * s))
    } else {
        // Gripping wireless controller & actively wiggling
        val cy = seatY - 11f * s + controllerShake * 0.4f * s
        drawLine(
            color = shirtColor,
            start = Offset(centerX - 9f * s, seatY - 15f * s),
            end = Offset(centerX - 6f * s + controllerShake * 0.4f, cy),
            strokeWidth = 4.6f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = shirtColor,
            start = Offset(centerX + 9f * s, seatY - 15f * s),
            end = Offset(centerX + 6f * s + controllerShake * 0.4f, cy),
            strokeWidth = 4.6f * s,
            cap = StrokeCap.Round
        )
        // Controller body
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(centerX - 7f * s + controllerShake * 0.4f, cy - 3f * s),
            size = Size(14f * s, 6f * s),
            cornerRadius = CornerRadius(3f * s, 3f * s)
        )
        drawCircle(
            color = NeonCyan,
            radius = 1.6f * s,
            center = Offset(centerX + controllerShake * 0.4f, cy)
        )
    }

    // Head
    val headCenter = Offset(centerX, seatY - 27f * s)
    drawCircle(color = skinColor, radius = 8.5f * s, center = headCenter)
    // Hair / cap (back view facing TV)
    drawArc(
        color = hairColor,
        startAngle = 155f,
        sweepAngle = 230f,
        useCenter = true,
        topLeft = Offset(headCenter.x - 8.8f * s, headCenter.y - 8.8f * s),
        size = Size(17.6f * s, 17.6f * s)
    )
    if (hasCap) {
        drawRoundRect(
            color = WarmAmber,
            topLeft = Offset(headCenter.x - 8.5f * s, headCenter.y - 9.5f * s),
            size = Size(17f * s, 5.5f * s),
            cornerRadius = CornerRadius(4f * s, 4f * s)
        )
    }
}

private fun DrawScope.drawStandingCustomer(
    centerX: Float,
    feetY: Float,
    unitScale: Float,
    shirtColor: Color,
    skinColor: Color,
    hairColor: Color,
    waveAmount: Float,
    isHappy: Boolean
) {
    val s = unitScale.coerceIn(0.75f, 1.8f)

    // Shadow
    drawOval(
        color = Color(0x44000000),
        topLeft = Offset(centerX - 11f * s, feetY - 2f * s),
        size = Size(22f * s, 5f * s)
    )

    // Legs
    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(centerX - 4f * s, feetY - 12f * s),
        end = Offset(centerX - 4f * s, feetY),
        strokeWidth = 4.5f * s,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(centerX + 4f * s, feetY - 12f * s),
        end = Offset(centerX + 4f * s, feetY),
        strokeWidth = 4.5f * s,
        cap = StrokeCap.Round
    )

    // Torso
    drawRoundRect(
        color = shirtColor,
        topLeft = Offset(centerX - 9f * s, feetY - 28f * s),
        size = Size(18f * s, 17f * s),
        cornerRadius = CornerRadius(7f * s, 7f * s)
    )

    // Waving arm
    drawLine(
        color = shirtColor,
        start = Offset(centerX + 8f * s, feetY - 24f * s),
        end = Offset(centerX + (15f + waveAmount * 4f) * s, feetY - (34f + abs(waveAmount) * 3f) * s),
        strokeWidth = 4.2f * s,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = skinColor,
        radius = 3f * s,
        center = Offset(centerX + (15f + waveAmount * 4f) * s, feetY - (35f + abs(waveAmount) * 3f) * s)
    )

    // Head facing front
    val hc = Offset(centerX, feetY - 36f * s)
    drawCircle(color = skinColor, radius = 8f * s, center = hc)
    drawArc(
        color = hairColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(hc.x - 8.2f * s, hc.y - 8.2f * s),
        size = Size(16.4f * s, 14f * s)
    )
    // Eyes
    drawCircle(color = Color(0xFF0F172A), radius = 1.2f * s, center = Offset(hc.x - 3f * s, hc.y))
    drawCircle(color = Color(0xFF0F172A), radius = 1.2f * s, center = Offset(hc.x + 3f * s, hc.y))
    // Mouth
    drawLine(
        color = if (isHappy) Color(0xFF0F172A) else Color(0xFF7F1D1D),
        start = Offset(hc.x - 2.5f * s, hc.y + (if (isHappy) 3f else 4f) * s),
        end = Offset(hc.x + 2.5f * s, hc.y + (if (isHappy) 3f else 3f) * s),
        strokeWidth = 1.4f * s,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawMiniSpeechBubble(
    text: String,
    cx: Float,
    cy: Float,
    scale: Float,
    bgColor: Color,
    textPaint: Paint
) {
    val s = scale.coerceIn(0.75f, 1.5f)
    val bw = (text.length * 6.5f + 12f) * s
    val bh = 15f * s
    val safeX = cx.coerceIn(bw / 2f + 4f, size.width - bw / 2f - 4f)
    val safeY = cy.coerceIn(bh + 4f, size.height - 20f)
    drawRoundRect(
        color = bgColor,
        topLeft = Offset(safeX - bw / 2f, safeY - bh),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(7f * s, 7f * s)
    )
    textPaint.textSize = 9.5f * s
    drawContext.canvas.nativeCanvas.drawText(
        text,
        safeX,
        safeY - bh * 0.25f,
        textPaint
    )
}

/**
 * Live side-scroll "Warung Life Simulator" diorama strip showing customers walking
 * in and out of the Indonesian PS rental shop, Bang Budi behind the cashier counter,
 * and miniature glowing booths syncing directly with active game state.
 */
@Composable
fun ShopLifeDiorama(
    state: GameState,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "shop_diorama")
    val walkCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "walkCycle"
    )
    val stepPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stepPhase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val floorY = h * 0.68f

        // Cozy evening warung interior wall
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF1A223A), Color(0xFF12182B))),
            cornerRadius = CornerRadius(18f, 18f)
        )

        // Warm hanging pendant lamps across the shop
        val lampCount = 4
        for (i in 0 until lampCount) {
            val lx = w * ((i + 0.5f) / lampCount)
            drawLine(
                color = Color(0xFF475569),
                start = Offset(lx, 0f),
                end = Offset(lx, h * 0.16f),
                strokeWidth = 2f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WarmAmber.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(lx, h * 0.22f),
                    radius = h * 0.34f
                ),
                radius = h * 0.34f,
                center = Offset(lx, h * 0.22f)
            )
            drawCircle(color = WarmAmber, radius = 4.5f, center = Offset(lx, h * 0.18f))
        }

        // Tiled Indonesian shop floor
        drawRect(
            color = Color(0xFF27324F),
            topLeft = Offset(0f, floorY),
            size = Size(w, h - floorY)
        )
        drawLine(color = NeonCyan.copy(alpha = 0.35f), start = Offset(0f, floorY), end = Offset(w, floorY), strokeWidth = 2f)

        // Row of mini booths reflecting REAL game state
        val unlocked = state.booths.filter { it.unlocked }
        val startX = w * 0.25f
        val availW = w * 0.70f
        val slotW = availW / unlocked.size.coerceAtLeast(1)
        unlocked.forEachIndexed { idx, booth ->
            val bx = startX + idx * slotW + slotW * 0.12f
            val bw = (slotW * 0.74f).coerceAtMost(56f)
            val tvColor = when (booth.state) {
                BoothState.MAIN -> NeonEmerald
                BoothState.SELESAI -> WarmAmber
                BoothState.ERROR -> CoralAlert
                BoothState.KOSONG -> Color(0xFF334155)
            }
            // Mini TV
            drawRoundRect(
                color = Color(0xFF0F172A),
                topLeft = Offset(bx, floorY - h * 0.34f),
                size = Size(bw, h * 0.20f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = tvColor.copy(alpha = if (booth.state == BoothState.MAIN) 0.75f + 0.25f * sin(stepPhase + idx) else 0.85f),
                topLeft = Offset(bx + 2.5f, floorY - h * 0.32f),
                size = Size(bw - 5f, h * 0.16f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            // Mini seated bouncing customer if occupied!
            if (booth.state == BoothState.MAIN) {
                val bounce = -abs(sin(stepPhase + idx * 1.3f)) * 4f
                drawCircle(
                    color = SHIRT_COLORS[idx % SHIRT_COLORS.size],
                    radius = 6f,
                    center = Offset(bx + bw * 0.5f, floorY - 8f + bounce)
                )
                drawCircle(
                    color = SKIN_COLORS[idx % SKIN_COLORS.size],
                    radius = 4.5f,
                    center = Offset(bx + bw * 0.5f, floorY - 16f + bounce)
                )
            }
        }

        // Left side: Cashier & Snack Counter with Bang Budi waving!
        val counterX = w * 0.04f
        val counterW = w * 0.15f
        val budiWave = sin(stepPhase * 0.7f)
        // Bang Budi head & shirt
        drawRoundRect(
            color = Color(0xFF1D4ED8),
            topLeft = Offset(counterX + counterW * 0.25f, floorY - 34f),
            size = Size(16f, 18f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawCircle(
            color = Color(0xFFF5C191),
            radius = 7f,
            center = Offset(counterX + counterW * 0.25f + 8f, floorY - 40f)
        )
        drawLine(
            color = Color(0xFF1D4ED8),
            start = Offset(counterX + counterW * 0.25f + 15f, floorY - 28f),
            end = Offset(counterX + counterW * 0.25f + 22f + budiWave * 3f, floorY - 36f),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round
        )
        // Counter desk
        drawRoundRect(
            color = Color(0xFF78350F),
            topLeft = Offset(counterX, floorY - 20f),
            size = Size(counterW, 20f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        drawRoundRect(
            color = WarmAmber.copy(alpha = 0.7f),
            topLeft = Offset(counterX, floorY - 20f),
            size = Size(counterW, 4f),
            cornerRadius = CornerRadius(3f, 3f)
        )

        // Walking customers strolling across the shop floor!
        val walkers = (state.queue.size + 1).coerceIn(1, 3)
        for (i in 0 until walkers) {
            val offsetT = (walkCycle + i * 0.34f) % 1f
            val goingRight = i % 2 == 0
            val progress = if (goingRight) offsetT else (1f - offsetT)
            val wx = w * 0.16f + progress * (w * 0.78f)
            val stride = sin(stepPhase + i * 2f) * 6f
            val bob = -abs(sin(stepPhase + i * 2f)) * 2.5f
            val fy = floorY + h * 0.16f + (i % 2) * 5f + bob

            // Shadow
            drawOval(color = Color(0x44000000), topLeft = Offset(wx - 9f, fy - 2f), size = Size(18f, 4f))
            // Walking legs
            drawLine(color = Color(0xFF0F172A), start = Offset(wx, fy - 11f), end = Offset(wx - stride, fy), strokeWidth = 3.5f, cap = StrokeCap.Round)
            drawLine(color = Color(0xFF0F172A), start = Offset(wx, fy - 11f), end = Offset(wx + stride, fy), strokeWidth = 3.5f, cap = StrokeCap.Round)
            // Body
            drawRoundRect(
                color = SHIRT_COLORS[(i + 2) % SHIRT_COLORS.size],
                topLeft = Offset(wx - 6.5f, fy - 24f),
                size = Size(13f, 14f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            // Swinging arm
            drawLine(
                color = SHIRT_COLORS[(i + 2) % SHIRT_COLORS.size],
                start = Offset(wx, fy - 21f),
                end = Offset(wx + stride * 0.7f, fy - 13f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            // Head
            drawCircle(color = SKIN_COLORS[(i + 1) % SKIN_COLORS.size], radius = 6f, center = Offset(wx, fy - 30f))
            drawArc(
                color = HAIR_COLORS[i % HAIR_COLORS.size],
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(wx - 6.2f, fy - 36.2f),
                size = Size(12.4f, 11f)
            )
        }
    }
}
