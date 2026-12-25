package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DailyLog
import com.example.data.GameState
import com.example.data.ShopUpgradeType
import com.example.data.SnackType
import com.example.data.formatRupiah
import com.example.data.formatRupiahShort
import com.example.ui.components.TopHudRow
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
import com.example.viewmodel.LogsUiState

@Composable
fun KantinRiwayatScreen(
    state: GameState,
    logsState: LogsUiState,
    userEmail: String?,
    isSignedIn: Boolean,
    viewModel: GameViewModel,
    onSignInGoogle: () -> Unit,
    onSignOut: () -> Unit,
    bgmEnabled: Boolean = true,
    sfxEnabled: Boolean = true,
    onToggleBgm: () -> Unit = {},
    onToggleSfx: () -> Unit = {}
) {
    var showRenameDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kantin & Toko",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Kulakan snack, fasilitas & rekap harian cloud",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { viewModel.syncNow() },
                    modifier = Modifier.testTag("sync_cloud_button")
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = "Simpan ke cloud", tint = NeonCyan)
                }
            }
        }

        item {
            TopHudRow(cash = state.cash, day = state.day, starRating = state.starRating, level = state.shopLevel)
        }

        // Kantin Snack Stock
        item {
            Text(
                text = "Warung Snack & Minuman",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }

        items(SnackType.entries) { snack ->
            val stock = state.snackStock[snack] ?: 0
            Surface(
                color = LoungeSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, LoungeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = ColorTokens.AmberContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Fastfood, contentDescription = snack.label, tint = WarmAmber)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snack.label, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            text = "${if (snack.isFood) "Makanan" else "Minuman"} · Stok: $stock · Jual ${formatRupiah(state.snackSellPrice(snack))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (stock > 2) NeonCyan else CoralAlert
                        )
                        Text(
                            text = snack.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { viewModel.restockSnack(snack) },
                        enabled = state.cash >= snack.buyPackCost,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarmAmber,
                            contentColor = MidnightBg
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.height(48.dp).testTag("restock_${snack.name}")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("+${snack.packQty}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Text(formatRupiahShort(snack.buyPackCost), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Shop Upgrades
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Upgrade Fasilitas Toko",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }

        items(ShopUpgradeType.entries) { upgrade ->
            val owned = upgrade in state.upgrades
            Surface(
                color = LoungeSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (owned) NeonEmerald.copy(alpha = 0.5f) else LoungeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = if (owned) ColorTokens.EmeraldContainer else LoungeSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (owned) Icons.Rounded.CheckCircle else Icons.Rounded.Upgrade,
                                contentDescription = upgrade.label,
                                tint = if (owned) NeonEmerald else NeonCyan
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(upgrade.label, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(upgrade.benefit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (owned) {
                        Text(
                            text = "Aktif",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = NeonEmerald
                        )
                    } else {
                        Button(
                            onClick = { viewModel.buyShopUpgrade(upgrade) },
                            enabled = state.cash >= upgrade.cost,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = MidnightBg),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("buy_upgrade_${upgrade.name}")
                        ) {
                            Text(formatRupiahShort(upgrade.cost), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }

        // Daily Logs History (Cloud Firestore)
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isSignedIn) "Riwayat Harian (Cloud)" else "Riwayat Harian (Lokal)",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
        }

        when (logsState) {
            is LogsUiState.Loading -> item {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonCyan)
                }
            }
            is LogsUiState.Error -> item {
                Surface(
                    color = ColorTokens.CoralContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = logsState.message,
                        color = CoralAlert,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            is LogsUiState.Success -> {
                if (logsState.logs.isEmpty()) {
                    item {
                        Surface(
                            color = LoungeSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, LoungeBorder.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Belum ada riwayat harian. Ketuk 'Tutup Toko' di tab Denah setelah melayani pelanggan!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(logsState.logs, key = { it.id.ifBlank { "day_${it.dayNumber}" } }) { log ->
                        DailyLogCard(log)
                    }
                }
            }
        }

        // Shop profile & logout
        item {
            Spacer(Modifier.height(6.dp))
            Surface(
                color = LoungeSurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, LoungeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = WarmAmber)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(state.shopName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(
                                    text = if (isSignedIn) (userEmail ?: "Cloud Google terhubung") else "Mode Lokal · Tersimpan di HP",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSignedIn) NeonEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { showRenameDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Ubah nama toko", tint = NeonCyan)
                        }
                    }
                    Text(
                        text = "Rekor omzet harian: ${formatRupiah(state.highScoreRevenue)} · Total tamu: ${state.totalCustomersServed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonEmerald
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onToggleBgm,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (bgmEnabled) NeonCyan else LoungeBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_toggle_bgm")
                        ) {
                            Icon(
                                imageVector = if (bgmEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                                contentDescription = null,
                                tint = if (bgmEnabled) NeonCyan else Color(0xFF94A3B8),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (bgmEnabled) "Musik: ON" else "Musik: OFF",
                                color = if (bgmEnabled) NeonCyan else Color(0xFF94A3B8),
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = onToggleSfx,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (sfxEnabled) WarmAmber else LoungeBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_toggle_sfx")
                        ) {
                            Icon(
                                imageVector = if (sfxEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = if (sfxEnabled) WarmAmber else Color(0xFF94A3B8),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (sfxEnabled) "SFX: ON" else "SFX: OFF",
                                color = if (sfxEnabled) WarmAmber else Color(0xFF94A3B8),
                                maxLines = 1
                            )
                        }
                    }
                    if (isSignedIn) {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Keluar Akun Google", color = CoralAlert)
                        }
                    } else {
                        Button(
                            onClick = onSignInGoogle,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = MidnightBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("link_google_button")
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Backup Cloud dengan Google", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        var nameInput by remember { mutableStateOf(state.shopName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = LoungeSurface,
            title = { Text("Ubah Nama Toko", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 40) nameInput = it },
                    label = { Text("Nama Rental PS") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameShop(nameInput)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = MidnightBg)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun DailyLogCard(log: DailyLog) {
    Surface(
        color = LoungeSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, LoungeBorder.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hari ke-${log.dayNumber} · ${log.customersServed} tamu",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
                Text(
                    text = log.highlight,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatRupiah(log.netProfit),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (log.netProfit >= 0) NeonEmerald else CoralAlert
                )
                Text(
                    text = "Kotor ${formatRupiahShort(log.revenue)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
