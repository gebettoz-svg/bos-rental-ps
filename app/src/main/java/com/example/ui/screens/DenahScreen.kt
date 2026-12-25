package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BOOTH_3_4_REQUIRED_LEVEL
import com.example.data.BOOTH_3_4_REQUIRED_REVENUE
import com.example.data.Booth
import com.example.data.BoothState
import com.example.data.CustomerOrder
import com.example.data.DaySummary
import com.example.data.GameState
import com.example.data.MAX_RENTAL_MINUTES
import com.example.data.MIN_RENTAL_MINUTES
import com.example.data.PRICE_PER_FIVE_MINUTES
import com.example.data.SnackType
import com.example.data.boothUnlockCost
import com.example.data.calcRentalCost
import com.example.data.formatRupiah
import com.example.data.formatRupiahShort
import com.example.data.formatTimer
import com.example.ui.components.BoothSceneIllustration
import com.example.ui.components.ConsoleBadge
import com.example.ui.components.ShopClockCard
import com.example.ui.components.ShopLifeDiorama
import com.example.ui.components.StatusPill
import com.example.ui.components.TopHudRow
import com.example.ui.components.WarungSnackCornerCard
import com.example.ui.theme.ColorTokens
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.LoungeBorder
import com.example.ui.theme.LoungeSurface
import com.example.ui.theme.LoungeSurfaceElevated
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.GameViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DenahScreen(
    state: GameState,
    cloudError: String?,
    viewModel: GameViewModel,
    onOpenBangBudi: () -> Unit,
    onOpenKonsolTempat: () -> Unit,
    onOpenKantin: () -> Unit = {},
    bgmEnabled: Boolean = true,
    sfxEnabled: Boolean = true,
    onToggleBgm: () -> Unit = {},
    onToggleSfx: () -> Unit = {}
) {
    var activeBoothId by remember { mutableStateOf<Int?>(null) }
    val activeBooth = state.booths.firstOrNull { it.id == activeBoothId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_toko),
                    contentDescription = "Suasana dalam toko rental PS",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.35f to MidnightBg.copy(alpha = 0.55f),
                                1f to MidnightBg.copy(alpha = 0.92f)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MidnightBg.copy(alpha = 0.72f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (bgmEnabled) NeonCyan.copy(alpha = 0.6f) else LoungeBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onToggleBgm)
                            .testTag("toggle_bgm_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (bgmEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                                contentDescription = if (bgmEnabled) "Matikan musik latar" else "Nyalakan musik latar",
                                tint = if (bgmEnabled) NeonCyan else Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        color = MidnightBg.copy(alpha = 0.72f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (sfxEnabled) WarmAmber.copy(alpha = 0.6f) else LoungeBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onToggleSfx)
                            .testTag("toggle_sfx_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (sfxEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = if (sfxEnabled) "Matikan efek suara" else "Nyalakan efek suara",
                                tint = if (sfxEnabled) WarmAmber else Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.shopName,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Omzet hari ini: ${formatRupiah(state.dayRevenue)} · ${state.activeBoothCount}/8 bilik aktif",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                    Surface(
                        color = NeonCyan,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clickable(onClick = onOpenBangBudi)
                            .testTag("quick_bang_budi_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Tanya suara Bang Budi",
                                tint = MidnightBg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Tanya Budi",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MidnightBg
                            )
                        }
                    }
                }
            }
        }

        // Live Shop Operating Hours Clock (08:00 - 21:00 auto-close)
        item {
            ShopClockCard(state = state)
        }

        // HUD metrics
        item {
            TopHudRow(
                cash = state.cash,
                day = state.day,
                starRating = state.starRating,
                level = state.shopLevel
            )
        }

        // Optional cloud warning banner
        if (cloudError != null) {
            item {
                Surface(
                    color = ColorTokens.CoralContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = cloudError,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralAlert,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.dismissCloudError() }) {
                            Text("Tutup", color = CoralAlert)
                        }
                    }
                }
            }
        }

        // Customer Queue
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Antrean Tamu (${state.queue.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.selectedQueueId != null) {
                        Text(
                            text = "Antre diprioritaskan →",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmAmber
                        )
                    } else {
                        Text(
                            text = "Ketuk tamu → masuk bilik",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.queue.isEmpty()) {
                    Surface(
                        color = LoungeSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, LoungeBorder.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Tamu baru sedang menuju ke tokomu. Rapikan bilik atau restock kantin dulu!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.queue, key = { it.id }) { order ->
                            CustomerQueueCard(
                                order = order,
                                selected = state.selectedQueueId == order.id,
                                onClick = { viewModel.onQueueCustomerClicked(order.id) }
                            )
                        }
                    }
                }
            }
        }

        // Live "Warung Life Simulator" Animated Customer Diorama
        item {
            val activePlayers = state.booths.count { it.unlocked && it.state == BoothState.MAIN }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Suasana Langsung Rental PS",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    StatusPill(
                        text = if (activePlayers > 0) "$activePlayers bilik mabar!" else "Siap ramai",
                        color = if (activePlayers > 0) NeonEmerald else NeonCyan,
                        containerColor = if (activePlayers > 0) ColorTokens.EmeraldContainer else LoungeSurfaceElevated
                    )
                }
                Surface(
                    color = LoungeSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, LoungeBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ShopLifeDiorama(
                        state = state,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(108.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }
            }
        }

        // Warung Jajan (Makanan & Minuman Ringan) interactive stall
        item {
            WarungSnackCornerCard(
                state = state,
                onSellSnack = { snack -> viewModel.sellSnackWalkIn(snack) },
                onOpenKantin = onOpenKantin
            )
        }

        // Section Header for Booth Floor
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Denah Tempat & Bilik PS",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = onOpenKonsolTempat,
                    modifier = Modifier.testTag("manage_consoles_button")
                ) {
                    Text("Atur Konsol", color = NeonCyan)
                }
            }
        }

        // Milestone progress card for unlocking Bilik 3 & 4
        if (state.booths.any { (it.id == 3 || it.id == 4) && !it.unlocked }) {
            item {
                val lvProgress = (state.shopLevel.toFloat() / BOOTH_3_4_REQUIRED_LEVEL).coerceIn(0f, 1f)
                val revProgress = (state.earnedRevenue.toFloat() / BOOTH_3_4_REQUIRED_REVENUE).coerceIn(0f, 1f)
                Surface(
                    color = LoungeSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booth_34_milestone_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = WarmAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Target Buka Bilik 3 & 4",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "Otomatis Terbuka",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Level ${state.shopLevel} / $BOOTH_3_4_REQUIRED_LEVEL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.shopLevel >= BOOTH_3_4_REQUIRED_LEVEL) NeonEmerald else Color(0xFFE2E8F0)
                                )
                                LinearProgressIndicator(
                                    progress = { lvProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = if (state.shopLevel >= BOOTH_3_4_REQUIRED_LEVEL) NeonEmerald else NeonCyan,
                                    trackColor = Color(0xFF28324F)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${formatRupiahShort(state.earnedRevenue)} / ${formatRupiahShort(BOOTH_3_4_REQUIRED_REVENUE)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.earnedRevenue >= BOOTH_3_4_REQUIRED_REVENUE) NeonEmerald else WarmAmber
                                )
                                LinearProgressIndicator(
                                    progress = { revProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = if (state.earnedRevenue >= BOOTH_3_4_REQUIRED_REVENUE) NeonEmerald else WarmAmber,
                                    trackColor = Color(0xFF28324F)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2-Column Booth Grid
        val rows = state.booths.chunked(2)
        items(rows.size) { rowIdx ->
            val pair = rows[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { booth ->
                    BoothCard(
                        booth = booth,
                        shopLevel = state.shopLevel,
                        earnedRevenue = state.earnedRevenue,
                        hasSelectedCustomer = state.selectedQueueId != null,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            when {
                                !booth.unlocked -> onOpenKonsolTempat()
                                booth.state == BoothState.SELESAI -> viewModel.collectPayment(booth.id)
                                booth.state == BoothState.KOSONG && state.selectedQueueId != null -> {
                                    viewModel.seatCustomerInBooth(booth.id)
                                }
                                else -> activeBoothId = booth.id
                            }
                        }
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // Close Day Action Card
        item {
            Surface(
                color = LoungeSurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.NightsStay,
                                contentDescription = null,
                                tint = WarmAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Tutup Hari ke-${state.day}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Bayar listrik ${formatRupiah(state.dailyElectricityBill)} & simpan rekap ke cloud",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { viewModel.closeCurrentDay() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarmAmber,
                            contentColor = MidnightBg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("close_day_button")
                    ) {
                        Text("Tutup Toko", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    // Booth Action Bottom Sheet
    if (activeBooth != null) {
        ModalBottomSheet(
            onDismissRequest = { activeBoothId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = LoungeSurface
        ) {
            BoothActionSheet(
                booth = activeBooth,
                state = state,
                onSeatCustomer = { minutes ->
                    viewModel.seatCustomerInBooth(activeBooth.id, selectedMinutes = minutes)
                    activeBoothId = null
                },
                onExtendFiveMin = {
                    viewModel.extendBoothFiveMinutes(activeBooth.id)
                },
                onCollect = {
                    viewModel.collectPayment(activeBooth.id)
                    activeBoothId = null
                },
                onService = {
                    viewModel.serviceBooth(activeBooth.id)
                },
                onSellSnack = { snack ->
                    viewModel.sellSnackToBooth(activeBooth.id, snack)
                },
                onOpenUpgrade = {
                    activeBoothId = null
                    onOpenKonsolTempat()
                }
            )
        }
    }

        // Day Summary Dialog
    val summary = state.lastDaySummary
    if (state.isDayClosed && summary != null) {
        DaySummaryDialog(
            summary = summary,
            autoClosed = state.isAutoClosedToday,
            onNextDay = { viewModel.startNextDay() }
        )
    }
}

@Composable
private fun CustomerQueueCard(
    order: CustomerOrder,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick)
            .testTag("queue_customer_${order.id}"),
        color = if (selected) ColorTokens.AmberContainer else LoungeSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) WarmAmber else LoungeBorder.copy(alpha = 0.7f)
        )
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                ConsoleBadge(order.desiredConsole)
            }
            Text(
                text = "${order.gameTitle} · ${order.minutes} mnt",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatRupiah(calcRentalCost(order.minutes))} · Auto bayar",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = NeonCyan
            )
            if (order.lastSnackBought.isNotBlank()) {
                Text(
                    text = "Jajan: ${order.lastSnackBought}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = WarmAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            LinearProgressIndicator(
                progress = { order.patienceFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (order.patienceFraction > 0.35f) NeonEmerald else CoralAlert,
                trackColor = Color(0xFF28324F)
            )
        }
    }
}

@Composable
private fun BoothCard(
    booth: Booth,
    shopLevel: Int,
    earnedRevenue: Long,
    hasSelectedCustomer: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isMilestoneBooth = booth.id == 3 || booth.id == 4
    val borderColor = when {
        !booth.unlocked -> LoungeBorder.copy(alpha = 0.45f)
        booth.state == BoothState.SELESAI -> WarmAmber
        booth.state == BoothState.ERROR -> CoralAlert
        booth.state == BoothState.KOSONG && hasSelectedCustomer -> NeonCyan
        booth.state == BoothState.MAIN -> NeonEmerald.copy(alpha = 0.8f)
        else -> LoungeBorder
    }

    val (statusColor, statusBg, statusText) = when {
        !booth.unlocked -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, LoungeSurfaceElevated, "Terkunci")
        booth.state == BoothState.KOSONG -> Triple(NeonCyan, Color(0xFF102A3E), "Kosong")
        booth.state == BoothState.MAIN -> Triple(NeonEmerald, ColorTokens.EmeraldContainer, formatTimer(booth.remainingSec))
        booth.state == BoothState.SELESAI -> Triple(WarmAmber, ColorTokens.AmberContainer, "Tagih!")
        else -> Triple(CoralAlert, ColorTokens.CoralContainer, "Rusak")
    }

    Surface(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("booth_card_${booth.id}"),
        color = LoungeSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (booth.state == BoothState.SELESAI || hasSelectedCustomer && booth.unlocked && booth.state == BoothState.KOSONG) 2.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = booth.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (booth.unlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(
                    text = statusText,
                    color = statusColor,
                    containerColor = statusBg,
                    icon = if (booth.state == BoothState.MAIN) Icons.Rounded.Timer else null
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                BoothSceneIllustration(booth = booth, modifier = Modifier.fillMaxSize())
                if (!booth.unlocked) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Bilik terkunci",
                            tint = WarmAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (isMilestoneBooth) {
                                "Lv $BOOTH_3_4_REQUIRED_LEVEL · ${formatRupiahShort(BOOTH_3_4_REQUIRED_REVENUE)}"
                            } else {
                                formatRupiahShort(boothUnlockCost(booth.id))
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = WarmAmber
                        )
                    }
                } else {
                    ConsoleBadge(
                        type = booth.consoleType,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    )
                    Surface(
                        color = Color(0xBB0E1322),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = booth.roomType.shortName,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (booth.unlocked) {
                if (booth.state == BoothState.MAIN) {
                    LinearProgressIndicator(
                        progress = { booth.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        color = NeonEmerald,
                        trackColor = Color(0xFF28324F)
                    )
                    Text(
                        text = "${booth.customerName} · ${formatRupiah(booth.billAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (booth.state == BoothState.SELESAI) {
                    Text(
                        text = "Tagih ${formatRupiah(booth.billAmount)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmAmber,
                        maxLines = 1
                    )
                } else if (booth.state == BoothState.ERROR) {
                    Text(
                        text = "Ketuk untuk servis konsol",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralAlert,
                        maxLines = 1
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rp 2rb/5m",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = NeonCyan
                        )
                        Text(
                            text = "${booth.tvType.shortName} · ${booth.controllers}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    text = if (isMilestoneBooth) {
                        "Lv $shopLevel/$BOOTH_3_4_REQUIRED_LEVEL · ${formatRupiahShort(earnedRevenue)}/${formatRupiahShort(BOOTH_3_4_REQUIRED_REVENUE)}"
                    } else {
                        booth.roomType.label
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isMilestoneBooth) WarmAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BoothActionSheet(
    booth: Booth,
    state: GameState,
    onSeatCustomer: (Int) -> Unit,
    onExtendFiveMin: () -> Unit,
    onCollect: () -> Unit,
    onService: () -> Unit,
    onSellSnack: (SnackType) -> Unit,
    onOpenUpgrade: () -> Unit
) {
    val targetOrder = remember(state.selectedQueueId, state.queue, booth.id) {
        if (state.selectedQueueId != null) {
            state.queue.firstOrNull { it.id == state.selectedQueueId }
        } else {
            state.queue.maxByOrNull { o ->
                var score = 0
                if (booth.consoleType.tier >= o.desiredConsole.tier) score += 3
                if (booth.roomType.tier >= o.minRoomTier) score += 2
                if (booth.controllers >= o.minControllers) score += 1
                score
            }
        }
    }
    var selectedMinutes by remember(booth.id, targetOrder?.id) {
        mutableIntStateOf((targetOrder?.minutes ?: MIN_RENTAL_MINUTES).coerceIn(MIN_RENTAL_MINUTES, MAX_RENTAL_MINUTES))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${booth.name} · ${booth.roomType.label}",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = "${booth.consoleType.label} • ${booth.tvType.label} • ${booth.controllers} Stik",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ConsoleBadge(booth.consoleType)
        }

        // Zoomed-in Live Animated Booth Scene inside Action Sheet!
        BoothSceneIllustration(
            booth = booth,
            showSpeechBubbles = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(16.dp))
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                color = LoungeSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("Tarif Tetap", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${formatRupiah(PRICE_PER_FIVE_MINUTES)} / 5 mnt", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                }
            }
            Surface(
                color = LoungeSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("Kondisi Mesin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${booth.health}%",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (booth.health >= 50) NeonEmerald else CoralAlert
                    )
                }
            }
        }

        when (booth.state) {
            BoothState.KOSONG -> {
                if (targetOrder != null) {
                    Text(
                        text = "Tamu berikutnya: ${targetOrder.name} (${targetOrder.gameTitle}) · pilih waktu main:",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0)
                    )
                } else {
                    Text(
                        text = "Pilih durasi main (otomatis bayar saat selesai):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items((MIN_RENTAL_MINUTES..MAX_RENTAL_MINUTES).toList()) { mins ->
                        val isSelected = selectedMinutes == mins
                        Surface(
                            color = if (isSelected) NeonCyan else LoungeSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) NeonCyan else LoungeBorder
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { selectedMinutes = mins }
                                .testTag("duration_chip_$mins")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$mins mnt",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MidnightBg else Color.White
                                )
                                Text(
                                    text = formatRupiah(calcRentalCost(mins)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MidnightBg.copy(alpha = 0.85f) else WarmAmber
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = { onSeatCustomer(selectedMinutes) },
                    enabled = state.queue.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = MidnightBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("seat_customer_button")
                ) {
                    Icon(Icons.Rounded.SportsEsports, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.queue.isNotEmpty()) {
                            "Mulai $selectedMinutes mnt · ${formatRupiah(calcRentalCost(selectedMinutes))}"
                        } else {
                            "Menunggu Tamu di Antrean"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            BoothState.MAIN -> {
                Surface(
                    color = ColorTokens.EmeraldContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${booth.customerName} main ${booth.gameTitle}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("Sisa: ${formatTimer(booth.remainingSec)} · Otomatis bayar", style = MaterialTheme.typography.labelMedium, color = NeonEmerald)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(formatRupiah(booth.billAmount), style = MaterialTheme.typography.titleMedium, color = WarmAmber)
                    }
                }
                Button(
                    onClick = onExtendFiveMin,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = MidnightBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("extend_five_min_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Tambah +5 Menit (+${formatRupiah(PRICE_PER_FIVE_MINUTES)})")
                }

                // Snack quick-sell bar
                Text("Antar Snack & Minuman:", style = MaterialTheme.typography.titleSmall, color = Color.White)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SnackType.entries) { snack ->
                        val qty = state.snackStock[snack] ?: 0
                        Surface(
                            color = if (qty > 0) LoungeSurfaceElevated else Color(0xFF1A1F2E),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (qty > 0) WarmAmber.copy(alpha = 0.5f) else LoungeBorder),
                            modifier = Modifier.clickable(enabled = qty > 0) { onSellSnack(snack) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.Fastfood,
                                    contentDescription = snack.label,
                                    tint = if (qty > 0) WarmAmber else Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(snack.label, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                Text(
                                    text = "${formatRupiahShort(state.snackSellPrice(snack))} · Stok $qty",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (qty > 0) NeonCyan else CoralAlert
                                )
                            }
                        }
                    }
                }
            }
            BoothState.SELESAI -> {
                Button(
                    onClick = onCollect,
                    colors = ButtonDefaults.buttonColors(containerColor = WarmAmber, contentColor = MidnightBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Tagih Pembayaran ${formatRupiah(booth.billAmount)}", style = MaterialTheme.typography.labelLarge)
                }
            }
            BoothState.ERROR -> {
                Text(
                    "Konsol panas / stik error! Segera servis agar pelanggan senang.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoralAlert
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onService,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (booth.state == BoothState.ERROR) "Servis (18rb)" else "Bersihkan (10rb)", maxLines = 1)
            }
            OutlinedButton(
                onClick = onOpenUpgrade,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("Upgrade Bilik", color = NeonCyan, maxLines = 1)
            }
        }
    }
}

@Composable
private fun DaySummaryDialog(
    summary: DaySummary,
    autoClosed: Boolean,
    onNextDay: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        containerColor = LoungeSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ColorTokens.AmberContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, tint = WarmAmber)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    if (autoClosed) "Tutup 21:00 · Hari ${summary.dayNumber}" else "Rekap Hari ke-${summary.dayNumber}",
                    color = Color.White
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(summary.highlight, color = NeonCyan, style = MaterialTheme.typography.bodyMedium)
                SummaryRow("Pendapatan Kotor", formatRupiah(summary.revenue), NeonEmerald)
                SummaryRow("Tagihan Listrik", "-${formatRupiah(summary.expense)}", CoralAlert)
                SummaryRow(
                    "Laba Bersih",
                    formatRupiah(summary.netProfit),
                    if (summary.netProfit >= 0) WarmAmber else CoralAlert
                )
                SummaryRow("Pelanggan Dilayani", "${summary.customersServed} orang", Color.White)
                SummaryRow("Snack Terjual", "${summary.snacksSold} item", Color.White)
            }
        },
        confirmButton = {
            Button(
                onClick = onNextDay,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = MidnightBg),
                modifier = Modifier.testTag("start_next_day_button")
            ) {
                Text("Buka Jam 08:00")
            }
        }
    )
}

@Composable
private fun SummaryRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = valueColor)
    }
}
