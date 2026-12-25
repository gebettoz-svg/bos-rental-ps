package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BOOTH_3_4_REQUIRED_LEVEL
import com.example.data.BOOTH_3_4_REQUIRED_REVENUE
import com.example.data.Booth
import com.example.data.ConsoleType
import com.example.data.GameState
import com.example.data.boothUnlockCost
import com.example.data.formatRupiah
import com.example.data.formatRupiahShort
import com.example.ui.components.BoothSceneIllustration
import com.example.ui.components.ConsoleAccentColor
import com.example.ui.components.ConsoleBadge
import com.example.ui.components.TopHudRow
import com.example.ui.theme.ColorTokens
import com.example.ui.theme.LoungeBorder
import com.example.ui.theme.LoungeSurface
import com.example.ui.theme.LoungeSurfaceElevated
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.GameViewModel

@Composable
fun KonsolTempatScreen(
    state: GameState,
    viewModel: GameViewModel
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header art card showing VIP Rental Place
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_room_vip),
                    contentDescription = "Ruang VIP Rental PS",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0f to MidnightBg.copy(alpha = 0.92f),
                                0.6f to MidnightBg.copy(alpha = 0.45f),
                                1f to Color.Transparent
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Konsol & Tempat",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Beli unit PS2–PS5, buka bilik baru,\ndan upgrade ke Ruang VIP!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0)
                    )
                }
            }
        }

        item {
            TopHudRow(
                cash = state.cash,
                day = state.day,
                starRating = state.starRating,
                level = state.shopLevel
            )
        }

        // Segmented pill toggle
        item {
            Surface(
                color = LoungeSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, LoungeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubTabPill(
                        label = "Tempat & Bilik (${state.activeBoothCount}/8)",
                        selected = selectedSubTab == 0,
                        modifier = Modifier.weight(1f).testTag("subtab_tempat"),
                        onClick = { selectedSubTab = 0 }
                    )
                    SubTabPill(
                        label = "Katalog Konsol PS",
                        selected = selectedSubTab == 1,
                        modifier = Modifier.weight(1f).testTag("subtab_konsol"),
                        onClick = { selectedSubTab = 1 }
                    )
                }
            }
        }

        if (selectedSubTab == 0) {
            items(state.booths, key = { it.id }) { booth ->
                BoothManagementCard(
                    booth = booth,
                    cash = state.cash,
                    shopLevel = state.shopLevel,
                    earnedRevenue = state.earnedRevenue,
                    meetsMilestone = state.isBoothRequirementMet(booth.id),
                    consoleStock = state.consoleStock,
                    onUnlock = { viewModel.unlockBooth(booth.id) },
                    onUpgradeRoom = { viewModel.upgradeBoothRoom(booth.id) },
                    onUpgradeTv = { viewModel.upgradeBoothTv(booth.id) },
                    onAddControllers = { viewModel.addControllers(booth.id) },
                    onInstallConsole = { console -> viewModel.installConsoleOnBooth(booth.id, console) }
                )
            }
        } else {
            // Warehouse stock summary
            item {
                Surface(
                    color = LoungeSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Stok Gudang Konsol Siap Pasang",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ConsoleType.entries.forEach { c ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ConsoleBadge(c)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${state.consoleStock[c] ?: 0} unit",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if ((state.consoleStock[c] ?: 0) > 0) NeonEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(ConsoleType.entries) { type ->
                ConsoleCatalogCard(
                    type = type,
                    stock = state.consoleStock[type] ?: 0,
                    canAfford = state.cash >= type.buyPrice,
                    onBuy = { viewModel.buyConsole(type) }
                )
            }
        }
    }
}

@Composable
private fun SubTabPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        color = if (selected) NeonCyan else Color.Transparent,
        shape = RoundedCornerShape(10.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (selected) MidnightBg else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BoothManagementCard(
    booth: Booth,
    cash: Long,
    shopLevel: Int,
    earnedRevenue: Long,
    meetsMilestone: Boolean,
    consoleStock: Map<ConsoleType, Int>,
    onUnlock: () -> Unit,
    onUpgradeRoom: () -> Unit,
    onUpgradeTv: () -> Unit,
    onAddControllers: () -> Unit,
    onInstallConsole: (ConsoleType) -> Unit
) {
    val isMilestoneBooth = booth.id == 3 || booth.id == 4
    val unlockCost = boothUnlockCost(booth.id)
    val nextRoom = booth.roomType.nextTier()
    val nextTv = booth.tvType.nextTier()

    Surface(
        color = LoungeSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, if (booth.unlocked) LoungeBorder else WarmAmber.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BoothSceneIllustration(
                    booth = booth,
                    modifier = Modifier
                        .width(104.dp)
                        .height(74.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = booth.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        ConsoleBadge(booth.consoleType)
                    }
                    Text(
                        text = booth.roomType.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                    Text(
                        text = "${booth.tvType.label} • ${booth.controllers} Stik",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tarif tetap: Rp 2.000 / 5 mnt",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = WarmAmber
                    )
                }
            }

            if (!booth.unlocked) {
                if (isMilestoneBooth) {
                    Text(
                        text = "Syarat buka otomatis: Lv $shopLevel/$BOOTH_3_4_REQUIRED_LEVEL & Penghasilan ${formatRupiah(earnedRevenue)}/${formatRupiah(BOOTH_3_4_REQUIRED_REVENUE)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (meetsMilestone) NeonEmerald else WarmAmber
                    )
                }
                Button(
                    onClick = onUnlock,
                    enabled = if (isMilestoneBooth) meetsMilestone else cash >= unlockCost,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMilestoneBooth && meetsMilestone) NeonEmerald else WarmAmber,
                        contentColor = MidnightBg
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unlock_booth_${booth.id}")
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isMilestoneBooth && meetsMilestone -> "Buka ${booth.name} Gratis!"
                            isMilestoneBooth -> "Butuh Lv $BOOTH_3_4_REQUIRED_LEVEL & ${formatRupiahShort(BOOTH_3_4_REQUIRED_REVENUE)}"
                            else -> "Buka Tempat Baru · ${formatRupiah(unlockCost)}"
                        }
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onUpgradeRoom,
                        enabled = nextRoom != null && cash >= (nextRoom.upgradeCost),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Chair, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = nextRoom?.shortName ?: "MAX",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = nextRoom?.let { formatRupiahShort(it.upgradeCost) } ?: "Terbaik",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (nextRoom != null) WarmAmber else NeonEmerald
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onUpgradeTv,
                        enabled = nextTv != null && cash >= (nextTv.upgradeCost),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Tv, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = nextTv?.shortName ?: "MAX",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = nextTv?.let { formatRupiahShort(it.upgradeCost) } ?: "OLED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (nextTv != null) NeonCyan else NeonEmerald
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onAddControllers,
                        enabled = booth.controllers < 4 && cash >= 45_000L,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Gamepad, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (booth.controllers >= 4) "4 Stik" else "+2 Stik",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = if (booth.controllers >= 4) "Lengkap" else "Rp 45rb",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (booth.controllers >= 4) NeonEmerald else WarmAmber
                            )
                        }
                    }
                }

                // Swap console from warehouse stock
                val availableToSwap = ConsoleType.entries.filter { (consoleStock[it] ?: 0) > 0 && it != booth.consoleType }
                if (availableToSwap.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableToSwap) { targetConsole ->
                            Surface(
                                color = ColorTokens.EmeraldContainer,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clickable { onInstallConsole(targetConsole) }
                                    .testTag("swap_console_${booth.id}_${targetConsole.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.SportsEsports,
                                        contentDescription = null,
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Pasang ${targetConsole.shortName} (Stok ${consoleStock[targetConsole]})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NeonEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleCatalogCard(
    type: ConsoleType,
    stock: Int,
    canAfford: Boolean,
    onBuy: () -> Unit
) {
    val accent = ConsoleAccentColor(type)
    Surface(
        color = LoungeSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = type.label,
                                tint = accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = type.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = type.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ConsoleBadge(type)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpecBox("Tarif Tetap", "Rp 2rb/5m", NeonEmerald, Modifier.weight(1f))
                SpecBox("Listrik/Hari", formatRupiahShort(type.electricityPerDay), WarmAmber, Modifier.weight(1f))
                SpecBox("Stok Gudang", "$stock unit", NeonCyan, Modifier.weight(1f))
            }

            Button(
                onClick = onBuy,
                enabled = canAfford,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = MidnightBg
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("buy_console_${type.name}")
            ) {
                Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Beli ${type.shortName} · ${formatRupiah(type.buyPrice)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun SpecBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = LoungeSurfaceElevated,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (label.contains("Listrik")) {
                    Icon(Icons.Rounded.ElectricBolt, contentDescription = null, tint = valueColor, modifier = Modifier.size(11.dp))
                }
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = valueColor)
        }
    }
}
