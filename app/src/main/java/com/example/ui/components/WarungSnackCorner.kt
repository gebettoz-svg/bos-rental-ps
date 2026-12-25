package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RamenDining
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GameState
import com.example.data.SHOP_CLOSE_MINUTE
import com.example.data.SHOP_OPEN_MINUTE
import com.example.data.SnackType
import com.example.data.formatClockTime
import com.example.data.formatRupiah
import com.example.ui.theme.ColorTokens
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.LoungeBorder
import com.example.ui.theme.LoungeSurface
import com.example.ui.theme.LoungeSurfaceElevated
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.WarmAmber
import kotlin.math.sin

@Composable
fun ShopClockCard(
    state: GameState,
    modifier: Modifier = Modifier
) {
    val accent = when {
        state.isDayClosed || state.isNearClosing -> CoralAlert
        state.currentClockMinutes >= 15 * 60 -> WarmAmber
        else -> NeonCyan
    }
    val container = when {
        state.isDayClosed || state.isNearClosing -> ColorTokens.CoralContainer
        state.currentClockMinutes >= 15 * 60 -> ColorTokens.AmberContainer.copy(alpha = 0.72f)
        else -> LoungeSurfaceElevated
    }
    val icon = when {
        state.isDayClosed || state.currentClockMinutes >= 18 * 60 -> Icons.Rounded.NightsStay
        state.currentClockMinutes >= 15 * 60 -> Icons.Rounded.WbTwilight
        else -> Icons.Rounded.WbSunny
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("shop_clock_card"),
        color = container,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "Jam operasional toko",
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = formatClockTime(state.currentClockMinutes),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = Color.White
                    )
                    StatusPill(
                        text = state.shopTimeLabel,
                        color = accent,
                        containerColor = MidnightBg.copy(alpha = 0.55f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${formatClockTime(SHOP_OPEN_MINUTE)}–${formatClockTime(SHOP_CLOSE_MINUTE)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFE2E8F0)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { state.clockProgressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = accent,
                trackColor = Color(0xFF28324F)
            )

            Text(
                text = if (state.isNearClosing) {
                    "Sebentar lagi tutup otomatis pukul 21:00!"
                } else {
                    "Buka 08:00 pagi · Tutup otomatis jam 21:00 malam"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (state.isNearClosing) CoralAlert else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WarungSnackCornerCard(
    state: GameState,
    onSellSnack: (SnackType) -> Unit,
    onOpenKantin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("warung_snack_corner_card"),
        color = LoungeSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = "Warung makanan dan minuman ringan",
                        tint = WarmAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Warung Jajan & Minuman",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Terjual ${state.daySnacksSold} item · +${formatRupiah(state.daySnackRevenue)} hari ini",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonEmerald
                        )
                    }
                }
                TextButton(
                    onClick = onOpenKantin,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("warung_restock_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddShoppingCart,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Kulakan", color = NeonCyan)
                }
            }

            // Animated mini warung illustration
            WarungStallIllustration(
                isOpen = !state.isDayClosed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(14.dp))
            )

            Text(
                text = "Makanan Rp 3.000 · Minuman Rp 2.000 · Tamu antre aktif jajan",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(SnackType.entries) { snack ->
                    val qty = state.snackStock[snack] ?: 0
                    val price = state.snackSellPrice(snack)
                    val snackIcon = when (snack) {
                        SnackType.MIE -> Icons.Rounded.RamenDining
                        SnackType.ESTEH -> Icons.Rounded.LocalCafe
                        SnackType.KOPI -> Icons.Rounded.Coffee
                        SnackType.KERIPIK -> Icons.Rounded.Fastfood
                        SnackType.ENERGI -> Icons.Rounded.LocalCafe
                    }
                    Surface(
                        color = if (qty > 0 && !state.isDayClosed) LoungeSurfaceElevated else Color(0xFF1A1F2E),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (qty > 0 && !state.isDayClosed) WarmAmber.copy(alpha = 0.5f) else LoungeBorder
                        ),
                        modifier = Modifier
                            .width(126.dp)
                            .clickable(enabled = qty > 0 && !state.isDayClosed) { onSellSnack(snack) }
                            .testTag("sell_walkin_${snack.name}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = snackIcon,
                                    contentDescription = snack.label,
                                    tint = if (qty > 0) WarmAmber else Color.Gray,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = snack.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (qty > 0) Color.White else Color.Gray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Stok: $qty",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (qty > 2) NeonCyan else CoralAlert
                            )
                            Button(
                                onClick = { onSellSnack(snack) },
                                enabled = qty > 0 && !state.isDayClosed,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonEmerald,
                                    contentColor = MidnightBg
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = if (qty > 0) "Jual ${formatRupiah(price)}" else "Habis",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WarungStallIllustration(
    isOpen: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "warung_stall")
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "bob"
    )
    val steam by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "steam"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Warm interior backdrop
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF1A1F36), Color(0xFF231F35), Color(0xFF171828))
            )
        )

        // Glowing showcase drink fridge on left
        val fridgeW = w * 0.14f
        drawRoundRect(
            color = Color(0xFF0E3A54),
            topLeft = Offset(w * 0.04f, h * 0.18f),
            size = Size(fridgeW, h * 0.72f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = if (isOpen) NeonCyan.copy(alpha = 0.65f) else Color(0xFF334155),
            topLeft = Offset(w * 0.055f, h * 0.24f),
            size = Size(fridgeW - w * 0.03f, h * 0.56f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        // Little drink bottles inside fridge
        for (row in 0..1) {
            for (col in 0..2) {
                drawRoundRect(
                    color = listOf(WarmAmber, NeonEmerald, CoralAlert)[(row + col) % 3],
                    topLeft = Offset(
                        w * 0.068f + col * (fridgeW * 0.24f),
                        h * 0.34f + row * (h * 0.22f)
                    ),
                    size = Size(fridgeW * 0.16f, h * 0.14f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }

        // Animated shopkeeper waving behind counter
        val keeperX = w * 0.52f
        val keeperBob = sin(bob) * 2.5f
        // Body
        drawRoundRect(
            color = Color(0xFF0EA5E9),
            topLeft = Offset(keeperX - 13f, h * 0.43f + keeperBob),
            size = Size(26f, 28f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        // Head
        drawCircle(
            color = Color(0xFFF3C6A5),
            radius = 10f,
            center = Offset(keeperX, h * 0.32f + keeperBob)
        )
        // Cap
        drawRoundRect(
            color = WarmAmber,
            topLeft = Offset(keeperX - 11f, h * 0.20f + keeperBob),
            size = Size(22f, 9f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Waving arm
        if (isOpen) {
            val waveY = h * 0.38f + sin(bob * 2f) * 5f
            drawLine(
                color = Color(0xFFF3C6A5),
                start = Offset(keeperX + 12f, h * 0.48f + keeperBob),
                end = Offset(keeperX + 22f, waveY),
                strokeWidth = 5f
            )
        }

        // Striped awning at top
        val stripeCount = 10
        val stripeW = w / stripeCount
        for (i in 0 until stripeCount) {
            drawRect(
                color = if (i % 2 == 0) WarmAmber else Color(0xFF28324F),
                topLeft = Offset(i * stripeW, 0f),
                size = Size(stripeW, h * 0.14f)
            )
        }

        // Counter table
        drawRoundRect(
            color = Color(0xFF6B4423),
            topLeft = Offset(w * 0.20f, h * 0.62f),
            size = Size(w * 0.76f, h * 0.34f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRect(
            color = WarmAmber.copy(alpha = 0.7f),
            topLeft = Offset(w * 0.20f, h * 0.62f),
            size = Size(w * 0.76f, 5f)
        )

        // Steaming Mie Instan pot on counter
        val potX = w * 0.34f
        drawRoundRect(
            color = Color(0xFF94A3B8),
            topLeft = Offset(potX - 14f, h * 0.48f),
            size = Size(28f, 16f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        if (isOpen) {
            for (s in 0..2) {
                val p = (steam + s * 0.33f) % 1f
                drawCircle(
                    color = Color.White.copy(alpha = (1f - p) * 0.45f),
                    radius = 4f + p * 3f,
                    center = Offset(potX - 6f + s * 6f, h * 0.46f - p * 22f)
                )
            }
        }

        // Snack jars on right side of counter
        val jarColors = listOf(CoralAlert, NeonEmerald, WarmAmber)
        jarColors.forEachIndexed { idx, col ->
            val jx = w * 0.68f + idx * (w * 0.085f)
            drawRoundRect(
                color = col.copy(alpha = 0.9f),
                topLeft = Offset(jx, h * 0.47f),
                size = Size(w * 0.06f, h * 0.16f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRect(
                color = Color(0xFFE2E8F0),
                topLeft = Offset(jx, h * 0.44f),
                size = Size(w * 0.06f, h * 0.04f)
            )
        }
    }
}
