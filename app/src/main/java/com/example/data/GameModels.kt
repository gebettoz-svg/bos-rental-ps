package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

fun formatRupiah(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
    return "Rp ${nf.format(amount)}"
}

fun formatRupiahShort(amount: Long): String {
    return when {
        amount >= 1_000_000L -> {
            val jt = amount / 1_000_000.0
            if (jt % 1.0 == 0.0) "Rp ${jt.toInt()}jt" else String.format(Locale.US, "Rp %.1fjt", jt)
        }
        amount >= 1_000L -> "Rp ${amount / 1_000L}rb"
        else -> "Rp $amount"
    }
}

fun formatTimer(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val mins = s / 60
    val secs = s % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

const val PRICE_PER_FIVE_MINUTES = 2_000L
const val MIN_RENTAL_MINUTES = 5
const val MAX_RENTAL_MINUTES = 10
const val SECONDS_PER_MINUTE = 60
const val STARTING_CASH = 350_000L
const val BOOTH_3_4_REQUIRED_LEVEL = 3
const val BOOTH_3_4_REQUIRED_REVENUE = 25_000L
const val SHOP_OPEN_MINUTE = 8 * 60   // 08:00 pagi
const val SHOP_CLOSE_MINUTE = 21 * 60 // 21:00 malam

fun formatClockTime(totalMinutesFromMidnight: Int): String {
    val clamped = totalMinutesFromMidnight.coerceIn(SHOP_OPEN_MINUTE, SHOP_CLOSE_MINUTE)
    val hh = clamped / 60
    val mm = clamped % 60
    return String.format(Locale.US, "%02d:%02d", hh, mm)
}

fun calcRentalCost(minutes: Int): Long {
    val safeMinutes = minutes.coerceAtLeast(1)
    return (safeMinutes * PRICE_PER_FIVE_MINUTES) / 5L
}

enum class ConsoleType(
    val label: String,
    val shortName: String,
    val tier: Int,
    val buyPrice: Long,
    val hourlyRate: Long,
    val electricityPerDay: Long,
    val wearPerSession: Int,
    val tagline: String
) {
    PS2(
        label = "PlayStation 2 Slim",
        shortName = "PS2",
        tier = 1,
        buyPrice = 120_000L,
        hourlyRate = 3_000L,
        electricityPerDay = 3_000L,
        wearPerSession = 7,
        tagline = "Legendaris hemat listrik, favorit bola klasik"
    ),
    PS3(
        label = "PlayStation 3 Super Slim",
        shortName = "PS3",
        tier = 2,
        buyPrice = 280_000L,
        hourlyRate = 5_000L,
        electricityPerDay = 5_000L,
        wearPerSession = 9,
        tagline = "Larang sepih, cocok buat mabar bola & balap"
    ),
    PS4(
        label = "PlayStation 4 Pro",
        shortName = "PS4",
        tier = 3,
        buyPrice = 550_000L,
        hourlyRate = 8_500L,
        electricityPerDay = 8_000L,
        wearPerSession = 11,
        tagline = "Grafis tajam & ramai pelanggan malam"
    ),
    PS5(
        label = "PlayStation 5",
        shortName = "PS5",
        tier = 4,
        buyPrice = 1_100_000L,
        hourlyRate = 15_000L,
        electricityPerDay = 12_000L,
        wearPerSession = 12,
        tagline = "Primadona VIP, bikin toko hits & antrean ramai"
    )
}

enum class RoomType(
    val label: String,
    val shortName: String,
    val tier: Int,
    val upgradeCost: Long,
    val rateMultiplier: Double,
    val electricBonus: Long,
    val comfortDesc: String
) {
    LESEHAN(
        label = "Bilik Lesehan",
        shortName = "Lesehan",
        tier = 1,
        upgradeCost = 0L,
        rateMultiplier = 1.0,
        electricBonus = 0L,
        comfortDesc = "Karpet hangat & bantal lantai santai"
    ),
    SOFA_REGULER(
        label = "Bilik Sofa Reguler",
        shortName = "Sofa",
        tier = 2,
        upgradeCost = 90_000L,
        rateMultiplier = 1.2,
        electricBonus = 1_500L,
        comfortDesc = "Sofa empuk & meja snack mini (+reputasi)"
    ),
    BILIK_AC(
        label = "Bilik AC Premium",
        shortName = "Bilik AC",
        tier = 3,
        upgradeCost = 220_000L,
        rateMultiplier = 1.4,
        electricBonus = 4_000L,
        comfortDesc = "Ruangan ber-AC sejuk anti gerah (+reputasi)"
    ),
    VIP_PRIVAT(
        label = "Ruang VIP Privat",
        shortName = "VIP",
        tier = 4,
        upgradeCost = 480_000L,
        rateMultiplier = 1.75,
        electricBonus = 6_500L,
        comfortDesc = "Sofa kulit, kedap suara & LED neon (+reputasi)"
    ),
    ARENA_TURNAMEN(
        label = "Arena Turnamen",
        shortName = "Arena",
        tier = 5,
        upgradeCost = 900_000L,
        rateMultiplier = 2.15,
        electricBonus = 9_500L,
        comfortDesc = "Layar besar & kursi pro e-sport (+reputasi)"
    );

    fun nextTier(): RoomType? = entries.firstOrNull { it.tier == tier + 1 }
}

enum class TvType(
    val label: String,
    val shortName: String,
    val tier: Int,
    val upgradeCost: Long,
    val bonusPerHour: Long
) {
    TABUNG("TV Tabung 21\"", "Tabung", 1, 0L, 0L),
    LED_32("TV LED 32\"", "LED 32\"", 2, 75_000L, 1_000L),
    SMART_4K("Smart TV 4K 43\"", "4K 43\"", 3, 180_000L, 2_500L),
    OLED_55("OLED Gaming 55\"", "OLED 55\"", 4, 380_000L, 5_000L);

    fun nextTier(): TvType? = entries.firstOrNull { it.tier == tier + 1 }
}

enum class BoothState(val label: String) {
    KOSONG("Kosong"),
    MAIN("Dipakai"),
    SELESAI("Tagih!"),
    ERROR("Rusak")
}

data class Booth(
    val id: Int,
    val name: String,
    val unlocked: Boolean,
    val roomType: RoomType,
    val consoleType: ConsoleType,
    val tvType: TvType,
    val controllers: Int = 2,
    val health: Int = 100,
    val state: BoothState = BoothState.KOSONG,
    val customerName: String = "",
    val remainingSec: Int = 0,
    val totalDurationSec: Int = 0,
    val billAmount: Long = 0L,
    val snacksSoldCount: Int = 0,
    val rentedMinutes: Int = 0,
    val gameTitle: String = ""
) {
    val fiveMinRate: Long
        get() = PRICE_PER_FIVE_MINUTES

    val dailyElectricity: Long
        get() = consoleType.electricityPerDay + roomType.electricBonus

    val progressFraction: Float
        get() = if (totalDurationSec <= 0) 0f else (1f - (remainingSec.toFloat() / totalDurationSec)).coerceIn(0f, 1f)
}

enum class SnackType(
    val label: String,
    val buyPackCost: Long,
    val packQty: Int,
    val sellPrice: Long,
    val moodBonus: Int,
    val isFood: Boolean,
    val description: String
) {
    MIE("Mie Instan", 9_000L, 6, 3_000L, 4, true, "Makanan favorit anak rental"),
    ESTEH("Es Teh Manis", 8_000L, 8, 2_000L, 3, false, "Minuman segar pelepas dahaga"),
    KOPI("Kopi Sachet", 8_000L, 8, 2_000L, 3, false, "Minuman hangat teman mabar"),
    KERIPIK("Keripik Pedas", 9_000L, 6, 3_000L, 2, true, "Makanan ringan renyah"),
    ENERGI("Minuman Energi", 6_000L, 6, 2_000L, 5, false, "Minuman dingin bikin fokus")
}

enum class ShopUpgradeType(
    val label: String,
    val cost: Long,
    val benefit: String
) {
    AC_INVERTER("AC Sentral Inverter", 180_000L, "Tagihan listrik turun 20% setiap hari"),
    WIFI_KENCANG("Wi-Fi Fiber Kencang", 140_000L, "Tamu makin cepat datang & lebih sabar menunggu"),
    NEON_SIGN("Papan Neon Rental PS", 110_000L, "Reputasi naik & peluang tamu VIP lebih tinggi"),
    STIK_CADANGAN("Paket Stik Pro Cadangan", 160_000L, "Konsol & stik lebih awet dari kerusakan"),
    KULKAS_MINI("Showcase Minuman Dingin", 125_000L, "Tamu antre makin sering beli makanan & minuman")
}

data class CustomerOrder(
    val id: String,
    val name: String,
    val desiredConsole: ConsoleType,
    val minRoomTier: Int,
    val minControllers: Int,
    val minutes: Int,
    val gameTitle: String,
    val budgetBonus: Long = 0L,
    val patienceSec: Int = 55,
    val maxPatienceSec: Int = 55,
    val lastSnackBought: String = ""
) {
    val patienceFraction: Float
        get() = (patienceSec.toFloat() / maxPatienceSec.coerceAtLeast(1)).coerceIn(0f, 1f)
}

data class GameState(
    val shopName: String = "Rental PS Nusantara",
    val cash: Long = 350_000L,
    val totalRevenue: Long = 350_000L,
    val day: Int = 1,
    val dayRevenue: Long = 0L,
    val dayCustomers: Int = 0,
    val daySnacksSold: Int = 0,
    val daySnackRevenue: Long = 0L,
    val currentClockMinutes: Int = SHOP_OPEN_MINUTE,
    val isAutoClosedToday: Boolean = false,
    val reputation: Int = 135, // 0..500 -> displayed as 1.0..5.0 stars
    val totalCustomersServed: Int = 0,
    val highScoreRevenue: Long = 0L,
    val booths: List<Booth> = defaultBooths(),
    val consoleStock: Map<ConsoleType, Int> = mapOf(
        ConsoleType.PS2 to 1,
        ConsoleType.PS3 to 0,
        ConsoleType.PS4 to 0,
        ConsoleType.PS5 to 0
    ),
    val snackStock: Map<SnackType, Int> = mapOf(
        SnackType.MIE to 6,
        SnackType.ESTEH to 8,
        SnackType.KOPI to 6,
        SnackType.KERIPIK to 4,
        SnackType.ENERGI to 3
    ),
    val upgrades: Set<ShopUpgradeType> = emptySet(),
    val queue: List<CustomerOrder> = emptyList(),
    val isDayClosed: Boolean = false,
    val lastDaySummary: DaySummary? = null,
    val isLoadedFromCloud: Boolean = false,
    val isSyncing: Boolean = false,
    val selectedQueueId: String? = null
) {
    val starRating: Double
        get() = (1.0 + (reputation.coerceIn(0, 500) / 125.0)).coerceIn(1.0, 5.0)

    val clockProgressFraction: Float
        get() = ((currentClockMinutes - SHOP_OPEN_MINUTE).toFloat() / (SHOP_CLOSE_MINUTE - SHOP_OPEN_MINUTE)).coerceIn(0f, 1f)

    val isNearClosing: Boolean
        get() = currentClockMinutes >= 20 * 60 && !isDayClosed

    val shopTimeLabel: String
        get() = when {
            isDayClosed || currentClockMinutes >= SHOP_CLOSE_MINUTE -> "Tutup"
            currentClockMinutes >= 20 * 60 -> "Hampir Tutup"
            currentClockMinutes >= 18 * 60 -> "Malam"
            currentClockMinutes >= 15 * 60 -> "Sore"
            currentClockMinutes >= 11 * 60 -> "Siang"
            else -> "Pagi"
        }

    val earnedRevenue: Long
        get() = maxOf(0L, totalRevenue - STARTING_CASH, dayRevenue)

    val shopLevel: Int
        get() = when {
            totalCustomersServed >= 25 || day >= 10 -> 6
            totalCustomersServed >= 16 || day >= 7 -> 5
            totalCustomersServed >= 10 || day >= 5 -> 4
            totalCustomersServed >= 5 || day >= 3 -> 3
            totalCustomersServed >= 2 || day >= 2 -> 2
            else -> 1
        }

    val isBooth34UnlockedByMilestone: Boolean
        get() = shopLevel >= BOOTH_3_4_REQUIRED_LEVEL && earnedRevenue >= BOOTH_3_4_REQUIRED_REVENUE

    fun isBoothRequirementMet(boothNumber: Int): Boolean = when (boothNumber) {
        3, 4 -> isBooth34UnlockedByMilestone
        else -> true
    }

    val activeBoothCount: Int
        get() = booths.count { it.unlocked }

    val dailyElectricityBill: Long
        get() {
            val raw = booths.filter { it.unlocked }.sumOf { it.dailyElectricity }
            return if (ShopUpgradeType.AC_INVERTER in upgrades) (raw * 80L) / 100L else raw
        }

    fun snackSellPrice(type: SnackType): Long = type.sellPrice

    fun buildShopContextForAi(): String {
        val unlocked = booths.filter { it.unlocked }
        val active = unlocked.count { it.state == BoothState.MAIN }
        val waitingPay = unlocked.count { it.state == BoothState.SELESAI }
        val broken = unlocked.count { it.state == BoothState.ERROR }
        val consoleSummary = unlocked.groupBy { it.consoleType.shortName }
            .entries.joinToString(", ") { "${it.value.size}x ${it.key}" }
        val roomSummary = unlocked.groupBy { it.roomType.shortName }
            .entries.joinToString(", ") { "${it.value.size}x ${it.key}" }
        val snackSummary = SnackType.entries.joinToString(", ") { "${it.label}: ${snackStock[it] ?: 0}" }
        return """
            Nama toko: $shopName
            Jam operasional: ${formatClockTime(currentClockMinutes)} (Buka 08:00, tutup otomatis 21:00)
            Level toko: Lv $shopLevel | Penghasilan murni: ${formatRupiah(earnedRevenue)}
            Tarif tetap: ${formatRupiah(PRICE_PER_FIVE_MINUTES)} / 5 menit (pelanggan pilih 5-10 menit, otomatis bayar saat selesai)
            Hari ke-$day | Kas: ${formatRupiah(cash)} | Pendapatan hari ini: ${formatRupiah(dayRevenue)} | Total omzet: ${formatRupiah(totalRevenue)}
            Rating: ${String.format(Locale.US, "%.1f", starRating)} bintang | Pelanggan hari ini: $dayCustomers | Antrean: ${queue.size} orang
            Bilik aktif: ${unlocked.size} dari 8 (Main: $active, Siap Tagih: $waitingPay, Rusak: $broken)
            Konsol terpasang: $consoleSummary | Gudang konsol: ${ConsoleType.entries.joinToString(", ") { "${it.shortName}=${consoleStock[it] ?: 0}" }}
            Tipe tempat: $roomSummary
            Listrik harian: ${formatRupiah(dailyElectricityBill)}
            Stok kantin: $snackSummary
            Fasilitas terbeli: ${if (upgrades.isEmpty()) "belum ada" else upgrades.joinToString(", ") { it.label }}
        """.trimIndent()
    }
}

data class DaySummary(
    val dayNumber: Int,
    val revenue: Long,
    val expense: Long,
    val netProfit: Long,
    val customersServed: Int,
    val snacksSold: Int,
    val highlight: String
)

fun boothUnlockCost(boothNumber: Int): Long = when (boothNumber) {
    1, 2, 3, 4 -> 0L
    5 -> 420_000L
    6 -> 650_000L
    7 -> 950_000L
    8 -> 1_350_000L
    else -> 1_500_000L
}

fun defaultBooths(): List<Booth> = listOf(
    Booth(1, "Bilik 1", unlocked = true, roomType = RoomType.LESEHAN, consoleType = ConsoleType.PS2, tvType = TvType.TABUNG, controllers = 2, health = 96),
    Booth(2, "Bilik 2", unlocked = true, roomType = RoomType.LESEHAN, consoleType = ConsoleType.PS3, tvType = TvType.LED_32, controllers = 2, health = 92),
    Booth(3, "Bilik 3", unlocked = false, roomType = RoomType.SOFA_REGULER, consoleType = ConsoleType.PS3, tvType = TvType.LED_32, controllers = 2, health = 100),
    Booth(4, "Bilik 4", unlocked = false, roomType = RoomType.SOFA_REGULER, consoleType = ConsoleType.PS4, tvType = TvType.LED_32, controllers = 2, health = 100),
    Booth(5, "Bilik 5", unlocked = false, roomType = RoomType.BILIK_AC, consoleType = ConsoleType.PS4, tvType = TvType.SMART_4K, controllers = 4, health = 100),
    Booth(6, "Bilik 6", unlocked = false, roomType = RoomType.VIP_PRIVAT, consoleType = ConsoleType.PS4, tvType = TvType.SMART_4K, controllers = 4, health = 100),
    Booth(7, "Bilik 7", unlocked = false, roomType = RoomType.VIP_PRIVAT, consoleType = ConsoleType.PS5, tvType = TvType.OLED_55, controllers = 4, health = 100),
    Booth(8, "Bilik 8", unlocked = false, roomType = RoomType.ARENA_TURNAMEN, consoleType = ConsoleType.PS5, tvType = TvType.OLED_55, controllers = 4, health = 100)
)

// Compact Firestore serialization (well under rules size limits)
fun serializeBooths(booths: List<Booth>): String {
    return booths.joinToString(";") { b ->
        "${b.id}|${if (b.unlocked) 1 else 0}|${b.consoleType.name}|${b.roomType.name}|${b.tvType.name}|${b.controllers}|${b.health}"
    }
}

fun deserializeBooths(raw: String): List<Booth> {
    if (raw.isBlank()) return defaultBooths()
    val defaults = defaultBooths().associateBy { it.id }.toMutableMap()
    raw.split(";").forEach { entry ->
        val parts = entry.split("|")
        if (parts.size >= 7) {
            val id = parts[0].toIntOrNull() ?: return@forEach
            val base = defaults[id] ?: return@forEach
            val unlocked = parts[1] == "1"
            val console = ConsoleType.entries.firstOrNull { it.name == parts[2] } ?: base.consoleType
            val room = RoomType.entries.firstOrNull { it.name == parts[3] } ?: base.roomType
            val tv = TvType.entries.firstOrNull { it.name == parts[4] } ?: base.tvType
            val controllers = (parts[5].toIntOrNull() ?: 2).coerceIn(2, 4)
            val health = (parts[6].toIntOrNull() ?: 100).coerceIn(0, 100)
            defaults[id] = base.copy(
                unlocked = unlocked,
                consoleType = console,
                roomType = room,
                tvType = tv,
                controllers = controllers,
                health = health,
                state = if (health <= 0) BoothState.ERROR else BoothState.KOSONG
            )
        }
    }
    return defaults.values.sortedBy { it.id }
}

fun serializeInventory(state: GameState): String {
    val snacks = SnackType.entries.joinToString(",") { "${it.name}:${state.snackStock[it] ?: 0}" }
    val consoles = ConsoleType.entries.joinToString(",") { "${it.name}:${state.consoleStock[it] ?: 0}" }
    val upgrades = state.upgrades.joinToString(",") { it.name }
    return "S=$snacks|C=$consoles|U=$upgrades"
}

fun deserializeInventory(raw: String): Triple<Map<SnackType, Int>, Map<ConsoleType, Int>, Set<ShopUpgradeType>> {
    val snacks = SnackType.entries.associateWith { 0 }.toMutableMap()
    val consoles = ConsoleType.entries.associateWith { 0 }.toMutableMap()
    val upgrades = mutableSetOf<ShopUpgradeType>()
    if (raw.isBlank()) return Triple(snacks, consoles, upgrades)
    raw.split("|").forEach { segment ->
        when {
            segment.startsWith("S=") -> segment.removePrefix("S=").split(",").forEach { pair ->
                val kv = pair.split(":")
                if (kv.size == 2) {
                    val key = SnackType.entries.firstOrNull { it.name == kv[0] }
                    val qty = kv[1].toIntOrNull()
                    if (key != null && qty != null) snacks[key] = qty.coerceAtLeast(0)
                }
            }
            segment.startsWith("C=") -> segment.removePrefix("C=").split(",").forEach { pair ->
                val kv = pair.split(":")
                if (kv.size == 2) {
                    val key = ConsoleType.entries.firstOrNull { it.name == kv[0] }
                    val qty = kv[1].toIntOrNull()
                    if (key != null && qty != null) consoles[key] = qty.coerceAtLeast(0)
                }
            }
            segment.startsWith("U=") -> segment.removePrefix("U=").split(",").forEach { name ->
                ShopUpgradeType.entries.firstOrNull { it.name == name }?.let { upgrades.add(it) }
            }
        }
    }
    return Triple(snacks, consoles, upgrades)
}

@Keep
@IgnoreExtraProperties
data class ShopSave(
    val userId: String = "",
    val shopName: String = "Rental PS Nusantara",
    val cash: Long = 350_000L,
    val totalRevenue: Long = 350_000L,
    val day: Long = 1L,
    val reputation: Long = 135L,
    val totalCustomersServed: Long = 0L,
    val highScoreRevenue: Long = 0L,
    val activeBoothCount: Long = 2L,
    val boothsData: String = "",
    val inventoryData: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayNumber: Long = 1L,
    val revenue: Long = 0L,
    val expense: Long = 0L,
    val netProfit: Long = 0L,
    val customersServed: Long = 0L,
    val highlight: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
