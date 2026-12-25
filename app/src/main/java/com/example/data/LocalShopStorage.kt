package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class LocalSavedLog(
    val dayNumber: Long,
    val revenue: Long,
    val expense: Long,
    val netProfit: Long,
    val customersServed: Long,
    val highlight: String
) {
    fun toDailyLog(): DailyLog = DailyLog(
        id = "local_day_$dayNumber",
        userId = "local",
        dayNumber = dayNumber,
        revenue = revenue,
        expense = expense,
        netProfit = netProfit,
        customersServed = customersServed,
        highlight = highlight
    )
}

class LocalShopStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var skipLoginScreen: Boolean
        get() = prefs.getBoolean(KEY_SKIP_LOGIN, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SKIP_LOGIN, value).apply()
        }

    fun hasSavedShop(): Boolean = prefs.getBoolean(KEY_HAS_SAVE, false)

    fun saveGameState(state: GameState) {
        prefs.edit()
            .putBoolean(KEY_HAS_SAVE, true)
            .putString(KEY_SHOP_NAME, state.shopName)
            .putLong(KEY_CASH, state.cash)
            .putLong(KEY_TOTAL_REVENUE, state.totalRevenue)
            .putInt(KEY_DAY, state.day)
            .putInt(KEY_REPUTATION, state.reputation)
            .putInt(KEY_CUSTOMERS_SERVED, state.totalCustomersServed)
            .putLong(KEY_HIGH_SCORE, state.highScoreRevenue)
            .putString(KEY_BOOTHS_DATA, serializeBooths(state.booths))
            .putString(KEY_INVENTORY_DATA, serializeInventory(state))
            .apply()
    }

    fun loadGameState(): GameState? {
        if (!hasSavedShop()) return null
        val boothsRaw = prefs.getString(KEY_BOOTHS_DATA, "").orEmpty()
        val invRaw = prefs.getString(KEY_INVENTORY_DATA, "").orEmpty()
        val booths = deserializeBooths(boothsRaw)
        val (snacks, consoles, upgrades) = deserializeInventory(invRaw)
        val starter = GameState()
        return starter.copy(
            shopName = prefs.getString(KEY_SHOP_NAME, "Rental PS Nusantara").orEmpty().ifBlank { "Rental PS Nusantara" },
            cash = prefs.getLong(KEY_CASH, starter.cash).coerceAtLeast(0L),
            totalRevenue = prefs.getLong(KEY_TOTAL_REVENUE, starter.totalRevenue).coerceAtLeast(0L),
            day = prefs.getInt(KEY_DAY, 1).coerceAtLeast(1),
            reputation = prefs.getInt(KEY_REPUTATION, 135).coerceIn(0, 500),
            totalCustomersServed = prefs.getInt(KEY_CUSTOMERS_SERVED, 0).coerceAtLeast(0),
            highScoreRevenue = prefs.getLong(KEY_HIGH_SCORE, 0L).coerceAtLeast(0L),
            booths = booths,
            snackStock = if (snacks.values.sum() == 0 && invRaw.isBlank()) starter.snackStock else snacks,
            consoleStock = consoles,
            upgrades = upgrades
        )
    }

    fun addLocalLog(summary: DaySummary) {
        val current = loadLocalLogs().toMutableList()
        current.add(
            0,
            LocalSavedLog(
                dayNumber = summary.dayNumber.toLong(),
                revenue = summary.revenue,
                expense = summary.expense,
                netProfit = summary.netProfit,
                customersServed = summary.customersServed.toLong(),
                highlight = summary.highlight
            )
        )
        val arr = JSONArray()
        current.take(30).forEach { log ->
            arr.put(
                JSONObject().apply {
                    put("dayNumber", log.dayNumber)
                    put("revenue", log.revenue)
                    put("expense", log.expense)
                    put("netProfit", log.netProfit)
                    put("customersServed", log.customersServed)
                    put("highlight", log.highlight)
                }
            )
        }
        prefs.edit().putString(KEY_LOCAL_LOGS, arr.toString()).apply()
    }

    fun loadLocalLogs(): List<LocalSavedLog> {
        val raw = prefs.getString(KEY_LOCAL_LOGS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                LocalSavedLog(
                    dayNumber = obj.optLong("dayNumber", 1L),
                    revenue = obj.optLong("revenue", 0L),
                    expense = obj.optLong("expense", 0L),
                    netProfit = obj.optLong("netProfit", 0L),
                    customersServed = obj.optLong("customersServed", 0L),
                    highlight = obj.optString("highlight", "Hari operasional selesai.")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val PREFS_NAME = "bos_rental_ps_local_save"
        private const val KEY_SKIP_LOGIN = "skip_login_screen"
        private const val KEY_HAS_SAVE = "has_save"
        private const val KEY_SHOP_NAME = "shop_name"
        private const val KEY_CASH = "cash"
        private const val KEY_TOTAL_REVENUE = "total_revenue"
        private const val KEY_DAY = "day"
        private const val KEY_REPUTATION = "reputation"
        private const val KEY_CUSTOMERS_SERVED = "customers_served"
        private const val KEY_HIGH_SCORE = "high_score"
        private const val KEY_BOOTHS_DATA = "booths_data"
        private const val KEY_INVENTORY_DATA = "inventory_data"
        private const val KEY_LOCAL_LOGS = "local_logs"
    }
}
