package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameSfx
import com.example.data.BOOTH_3_4_REQUIRED_LEVEL
import com.example.data.BOOTH_3_4_REQUIRED_REVENUE
import com.example.data.Booth
import com.example.data.BoothState
import com.example.data.ConsoleType
import com.example.data.CustomerOrder
import com.example.data.DailyLog
import com.example.data.DaySummary
import com.example.data.GameState
import com.example.data.LocalShopStorage
import com.example.data.MAX_RENTAL_MINUTES
import com.example.data.MIN_RENTAL_MINUTES
import com.example.data.PRICE_PER_FIVE_MINUTES
import com.example.data.SECONDS_PER_MINUTE
import com.example.data.SHOP_CLOSE_MINUTE
import com.example.data.SHOP_OPEN_MINUTE
import com.example.data.ShopRepository
import com.example.data.ShopUpgradeType
import com.example.data.SnackType
import com.example.data.boothUnlockCost
import com.example.data.calcRentalCost
import com.example.data.defaultBooths
import com.example.data.deserializeBooths
import com.example.data.deserializeInventory
import com.example.data.formatClockTime
import com.example.data.formatRupiah
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val EXTEND_MINUTES = 5
private const val MAX_QUEUE_SIZE = 5
private const val TICK_INTERVAL_MS = 200L
private const val SUB_TICKS_PER_SECOND = 5
private const val GAME_SECONDS_PER_SUB_TICK = 3 // 3 * 5 = 15 game-seconds per real second (5 mnt = 20 dtk, 10 mnt = 40 dtk)
private const val CLOCK_MINUTES_PER_REAL_SECOND = 4 // 08:00-21:00 (780 mnt) ~= 3 mnt 15 dtk nyata per hari

sealed interface LogsUiState {
    data object Loading : LogsUiState
    data class Success(val logs: List<DailyLog>) : LogsUiState
    data class Error(val message: String) : LogsUiState
}

class GameViewModel(
    private val repository: ShopRepository?,
    private val localStorage: LocalShopStorage
) : ViewModel() {

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private val _sfxEvent = MutableSharedFlow<GameSfx>(extraBufferCapacity = 10)
    val sfxEvent: SharedFlow<GameSfx> = _sfxEvent.asSharedFlow()

    private val _cloudError = MutableStateFlow<String?>(null)
    val cloudError: StateFlow<String?> = _cloudError.asStateFlow()

    private val _localLogsState = MutableStateFlow<LogsUiState>(
        LogsUiState.Success(localStorage.loadLocalLogs().map { it.toDailyLog() })
    )

    val dailyLogsState: StateFlow<LogsUiState> = if (repository != null) {
        repository.observeDailyLogs()
            .map<List<DailyLog>, LogsUiState> { LogsUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(LogsUiState.Error(root.localizedMessage ?: "Gagal memuat riwayat harian."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = LogsUiState.Loading
            )
    } else {
        _localLogsState.asStateFlow()
    }

    private var saveJob: Job? = null
    private var hasCreatedRemoteDoc = false
    private var spawnCounter = 12
    private var queueSnackCooldown = 4
    private val customerNames = listOf(
        "Rizky", "Dika", "Nadia", "Bima", "Farhan", "Putri",
        "Rama", "Siti", "Fajar", "Aji", "Dewi", "Teguh", "Bagas", "Rina"
    )
    private val gameTitles = listOf(
        "Bola Mania 26", "Balap Jalanan", "Petarung Ninja",
        "Kota Aksi", "Juara Liga", "Mabar Kart"
    )

    init {
        loadInitialState()
        startGameLoop()
    }

    private fun loadInitialState() {
        val localSaved = localStorage.loadGameState()
        if (repository == null) {
            val loaded = localSaved ?: GameState(booths = defaultBooths())
            _gameState.value = applyAutoMilestoneUnlocks(
                loaded.copy(
                    queue = listOf(
                        generateCustomer(loaded.booths, loaded.day, loaded.upgrades),
                        generateCustomer(loaded.booths, loaded.day, loaded.upgrades)
                    ),
                    isLoadedFromCloud = false,
                    isSyncing = false
                )
            ).first
            return
        }

        viewModelScope.launch {
            _gameState.update { it.copy(isSyncing = true) }
            val result = repository.loadShopSave()
            result.onSuccess { save ->
                if (save != null) {
                    hasCreatedRemoteDoc = true
                    val booths = deserializeBooths(save.boothsData)
                    val (snacks, consoles, upgrades) = deserializeInventory(save.inventoryData)
                    val cloudState = applyAutoMilestoneUnlocks(
                        _gameState.value.copy(
                            shopName = save.shopName.ifBlank { "Rental PS Nusantara" },
                            cash = save.cash.coerceAtLeast(0L),
                            totalRevenue = save.totalRevenue.coerceAtLeast(0L),
                            day = save.day.toInt().coerceAtLeast(1),
                            reputation = save.reputation.toInt().coerceIn(0, 500),
                            totalCustomersServed = save.totalCustomersServed.toInt().coerceAtLeast(0),
                            highScoreRevenue = save.highScoreRevenue.coerceAtLeast(0L),
                            booths = booths,
                            snackStock = if (snacks.isEmpty()) _gameState.value.snackStock else snacks,
                            consoleStock = consoles,
                            upgrades = upgrades,
                            queue = listOf(generateCustomer(booths, save.day.toInt(), upgrades)),
                            isLoadedFromCloud = true,
                            isSyncing = false
                        )
                    ).first
                    _gameState.value = cloudState
                    localStorage.saveGameState(cloudState)
                    _cloudError.value = null
                } else {
                    // Seamless migration: if player already played locally, push that save to cloud!
                    val starter = applyAutoMilestoneUnlocks(
                        (localSaved ?: GameState(booths = defaultBooths())).copy(
                            queue = listOf(
                                generateCustomer((localSaved?.booths ?: defaultBooths()), localSaved?.day ?: 1, localSaved?.upgrades ?: emptySet()),
                                generateCustomer((localSaved?.booths ?: defaultBooths()), localSaved?.day ?: 1, localSaved?.upgrades ?: emptySet())
                            ),
                            isLoadedFromCloud = true,
                            isSyncing = false
                        )
                    ).first
                    _gameState.value = starter
                    localStorage.saveGameState(starter)
                    val createRes = repository.saveShopState(starter, isInitialCreate = true)
                    if (createRes.isSuccess) {
                        hasCreatedRemoteDoc = true
                    } else {
                        _cloudError.value = "Belum bisa membuat simpanan cloud. Progres tetap aman di perangkat."
                    }
                }
            }.onFailure { err ->
                val fallback = localSaved ?: _gameState.value
                _gameState.value = applyAutoMilestoneUnlocks(
                    fallback.copy(
                        queue = if (fallback.queue.isEmpty()) listOf(generateCustomer(fallback.booths, fallback.day, fallback.upgrades)) else fallback.queue,
                        isLoadedFromCloud = false,
                        isSyncing = false
                    )
                ).first
                _cloudError.value = err.localizedMessage ?: "Gagal memuat progres cloud, memakai simpanan lokal."
            }
        }
    }

    private fun startGameLoop() {
        viewModelScope.launch {
            var subTick = 0
            while (true) {
                delay(TICK_INTERVAL_MS)
                subTick = (subTick + 1) % SUB_TICKS_PER_SECOND
                tickStep(tickRealSecond = subTick == 0)
            }
        }
    }

    private fun tickStep(tickRealSecond: Boolean) {
        val current = _gameState.value
        if (current.isDayClosed) return

        var shouldSpawn = false
        var autoPaidCash = 0L
        var autoPaidCustomers = 0
        var autoPaidRepGain = 0
        val autoPayToasts = mutableListOf<String>()
        val wearFactor = if (ShopUpgradeType.STIK_CADANGAN in current.upgrades) 0.55f else 1.0f

        val updatedBooths = current.booths.map { booth ->
            if (booth.unlocked && booth.state == BoothState.MAIN) {
                val nextRem = (booth.remainingSec - GAME_SECONDS_PER_SUB_TICK).coerceAtLeast(0)
                if (nextRem == 0) {
                    val earned = booth.billAmount
                    val wear = (booth.consoleType.wearPerSession * wearFactor).toInt().coerceAtLeast(3)
                    val nextHealth = (booth.health - wear).coerceAtLeast(0)
                    val nextBoothState = if (nextHealth <= 12) BoothState.ERROR else BoothState.KOSONG
                    val repGain = if (booth.health >= 50) 8 else 3
                    autoPaidCash += earned
                    autoPaidCustomers += 1
                    autoPaidRepGain += repGain
                    val msg = if (nextBoothState == BoothState.ERROR) {
                        "${booth.customerName} otomatis bayar ${formatRupiah(earned)}! ${booth.name} butuh servis."
                    } else {
                        "${booth.customerName} selesai main & otomatis bayar ${formatRupiah(earned)} di ${booth.name}!"
                    }
                    autoPayToasts.add(msg)
                    booth.copy(
                        state = nextBoothState,
                        health = nextHealth,
                        customerName = "",
                        remainingSec = 0,
                        totalDurationSec = 0,
                        billAmount = 0L,
                        snacksSoldCount = 0,
                        rentedMinutes = 0,
                        gameTitle = ""
                    )
                } else {
                    booth.copy(remainingSec = nextRem)
                }
            } else {
                booth
            }
        }

        val updatedQueue = if (tickRealSecond) {
            current.queue.mapNotNull { order ->
                val nextPatience = order.patienceSec - 1
                if (nextPatience <= 0) null else order.copy(patienceSec = nextPatience)
            }
        } else {
            current.queue
        }

        val leftCount = current.queue.size - updatedQueue.size
        val nextRep = (current.reputation + autoPaidRepGain - leftCount * 2).coerceIn(0, 500)

        if (tickRealSecond) {
            spawnCounter -= 1
            val spawnInterval = buildSpawnInterval(current)
            if (spawnCounter <= 0 && updatedQueue.size < MAX_QUEUE_SIZE) {
                shouldSpawn = true
                spawnCounter = spawnInterval
            }
        }

        val finalQueue = if (shouldSpawn) {
            updatedQueue + generateCustomer(updatedBooths, current.day, current.upgrades)
        } else {
            updatedQueue
        }

        var queueAfterSnacks = finalQueue
        var stockAfterQueueSnacks = current.snackStock
        var queueSnackCash = 0L
        var queueSnackCount = 0
        var queueSnackRep = 0
        var queueSnackToast: String? = null

        if (tickRealSecond && finalQueue.isNotEmpty()) {
            queueSnackCooldown -= 1
            if (queueSnackCooldown <= 0) {
                val hasFridge = ShopUpgradeType.KULKAS_MINI in current.upgrades
                queueSnackCooldown = if (hasFridge) Random.nextInt(3, 6) else Random.nextInt(5, 8)
                val availableSnacks = SnackType.entries.filter { (current.snackStock[it] ?: 0) > 0 }
                if (availableSnacks.isNotEmpty()) {
                    val chosenSnack = availableSnacks.random()
                    val buyerIdx = finalQueue.indices.random()
                    val buyer = finalQueue[buyerIdx]
                    val price = current.snackSellPrice(chosenSnack)
                    stockAfterQueueSnacks = current.snackStock.toMutableMap().apply {
                        put(chosenSnack, (get(chosenSnack) ?: 1) - 1)
                    }
                    val updatedBuyer = buyer.copy(
                        patienceSec = (buyer.patienceSec + 8).coerceAtMost(buyer.maxPatienceSec),
                        lastSnackBought = chosenSnack.label
                    )
                    queueAfterSnacks = finalQueue.toMutableList().apply { set(buyerIdx, updatedBuyer) }
                    queueSnackCash = price
                    queueSnackCount = 1
                    queueSnackRep = chosenSnack.moodBonus
                    queueSnackToast = "${buyer.name} beli ${chosenSnack.label} sambil antre (+${formatRupiah(price)})!"
                }
            }
        }

        val nextSelected = if (queueAfterSnacks.any { it.id == current.selectedQueueId }) {
            current.selectedQueueId
        } else {
            null
        }

        val nextClockMinutes = if (tickRealSecond) {
            (current.currentClockMinutes + CLOCK_MINUTES_PER_REAL_SECOND).coerceAtMost(SHOP_CLOSE_MINUTE)
        } else {
            current.currentClockMinutes
        }
        val justEnteredLastHour = tickRealSecond &&
            current.currentClockMinutes < 20 * 60 && nextClockMinutes >= 20 * 60
        val shouldAutoClose = tickRealSecond && nextClockMinutes >= SHOP_CLOSE_MINUTE

        val totalTickCash = autoPaidCash + queueSnackCash
        val updatedStateRaw = current.copy(
            cash = current.cash + totalTickCash,
            totalRevenue = current.totalRevenue + totalTickCash,
            dayRevenue = current.dayRevenue + totalTickCash,
            dayCustomers = current.dayCustomers + autoPaidCustomers,
            totalCustomersServed = current.totalCustomersServed + autoPaidCustomers,
            daySnacksSold = current.daySnacksSold + queueSnackCount,
            daySnackRevenue = current.daySnackRevenue + queueSnackCash,
            snackStock = stockAfterQueueSnacks,
            currentClockMinutes = nextClockMinutes,
            booths = updatedBooths,
            queue = queueAfterSnacks,
            reputation = (nextRep + queueSnackRep).coerceIn(0, 500),
            selectedQueueId = nextSelected
        )
        val (finalState, newlyUnlockedIds) = applyAutoMilestoneUnlocks(updatedStateRaw)
        _gameState.value = finalState

        if (autoPaidCustomers > 0) {
            autoPayToasts.forEach { emitToast(it) }
            emitSfx(GameSfx.CASH)
        }
        if (queueSnackToast != null) {
            emitToast(queueSnackToast)
            if (autoPaidCustomers == 0) emitSfx(GameSfx.CASH)
        }
        if (newlyUnlockedIds.isNotEmpty()) {
            val label = newlyUnlockedIds.joinToString(" & ") { "Bilik $it" }
            emitToast("Level ${finalState.shopLevel} & penghasilan ${formatRupiah(BOOTH_3_4_REQUIRED_REVENUE)} tercapai! $label resmi terbuka!")
            emitSfx(GameSfx.LEVEL_UP)
        }
        if (justEnteredLastHour) {
            emitToast("Sudah jam 20:00 malam! Toko akan tutup otomatis pukul 21:00.")
            emitSfx(GameSfx.CLOSING_BELL)
        }
        if (autoPaidCustomers > 0 || queueSnackCount > 0 || newlyUnlockedIds.isNotEmpty()) {
            scheduleSave()
        }
        if (shouldAutoClose) {
            closeCurrentDay(autoClosed = true)
        } else if (finalState.selectedQueueId != null && finalState.booths.any { it.unlocked && it.state == BoothState.KOSONG }) {
            onQueueCustomerClicked(finalState.selectedQueueId)
        }
    }

    private fun buildSpawnInterval(state: GameState): Int {
        var base = 14
        if (ShopUpgradeType.WIFI_KENCANG in state.upgrades) base -= 3
        if (ShopUpgradeType.NEON_SIGN in state.upgrades) base -= 2
        if (state.activeBoothCount >= 5) base -= 2
        return base.coerceAtLeast(6)
    }

    private fun generateCustomer(
        booths: List<Booth>,
        day: Int,
        upgrades: Set<ShopUpgradeType>
    ): CustomerOrder {
        val unlocked = booths.filter { it.unlocked }
        val maxConsoleTier = unlocked.maxOfOrNull { it.consoleType.tier } ?: 1
        val maxRoomTier = unlocked.maxOfOrNull { it.roomType.tier } ?: 1
        val hasNeon = ShopUpgradeType.NEON_SIGN in upgrades

        val consolePool = ConsoleType.entries.filter { it.tier <= (maxConsoleTier + if (hasNeon) 1 else 0).coerceAtMost(4) }
        val chosenConsole = if (Random.nextFloat() < 0.72f && unlocked.isNotEmpty()) {
            unlocked.random().consoleType
        } else {
            consolePool.random()
        }
        val desiredRoomTier = if (Random.nextFloat() < 0.45f) maxRoomTier.coerceAtMost(3) else 1
        val minCtrl = if (Random.nextFloat() < 0.35f) 4 else 2
        val minutes = Random.nextInt(MIN_RENTAL_MINUTES, MAX_RENTAL_MINUTES + 1)
        val patience = if (ShopUpgradeType.WIFI_KENCANG in upgrades) 100 else 80

        return CustomerOrder(
            id = "cust_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}",
            name = customerNames.random(),
            desiredConsole = chosenConsole,
            minRoomTier = desiredRoomTier,
            minControllers = minCtrl,
            minutes = minutes,
            gameTitle = gameTitles.random(),
            budgetBonus = 0L,
            patienceSec = patience,
            maxPatienceSec = patience
        )
    }

    fun selectQueueCustomer(customerId: String?) {
        _gameState.update {
            it.copy(selectedQueueId = if (it.selectedQueueId == customerId) null else customerId)
        }
    }

    fun onQueueCustomerClicked(customerId: String) {
        val state = _gameState.value
        val order = state.queue.firstOrNull { it.id == customerId } ?: return
        if (state.isDayClosed) {
            emitToast("Toko sedang tutup. Buka hari baru dulu ya Bos!")
            return
        }

        val emptyBooths = state.booths.filter { it.unlocked && it.state == BoothState.KOSONG }
        if (emptyBooths.isNotEmpty()) {
            val bestBooth = emptyBooths.maxWithOrNull(
                compareBy<Booth>(
                    { booth ->
                        var score = 0
                        if (booth.consoleType.tier >= order.desiredConsole.tier) score += 3
                        if (booth.roomType.tier >= order.minRoomTier) score += 2
                        if (booth.controllers >= order.minControllers) score += 1
                        score
                    },
                    { -it.id }
                )
            )
            if (bestBooth != null) {
                seatCustomerInBooth(
                    boothId = bestBooth.id,
                    explicitCustomerId = order.id,
                    selectedMinutes = order.minutes
                )
                return
            }
        }

        val isDeselecting = state.selectedQueueId == customerId
        _gameState.update {
            it.copy(selectedQueueId = if (isDeselecting) null else customerId)
        }
        if (!isDeselecting) {
            val hasBrokenOnly = state.booths.any { it.unlocked && it.state == BoothState.ERROR } &&
                state.booths.none { it.unlocked && it.state == BoothState.MAIN }
            val msg = if (hasBrokenOnly) {
                "Bilik kosong sedang rusak! Servis dulu agar ${order.name} bisa langsung main."
            } else {
                "Semua bilik masih terisi. ${order.name} siap masuk begitu ada bilik kosong!"
            }
            emitToast(msg)
        }
    }

    fun seatCustomerInBooth(
        boothId: Int,
        explicitCustomerId: String? = null,
        selectedMinutes: Int? = null
    ) {
        val state = _gameState.value
        val booth = state.booths.firstOrNull { it.id == boothId } ?: return
        if (!booth.unlocked) {
            emitToast("Bilik ini belum dibuka. Buka dulu di menu Konsol & Tempat!")
            return
        }
        if (booth.state == BoothState.ERROR) {
            emitToast("${booth.name} sedang rusak/panas! Servis dulu ya Bos.")
            return
        }
        if (booth.state != BoothState.KOSONG) {
            emitToast("${booth.name} masih dipakai.")
            return
        }

        val targetId = explicitCustomerId ?: state.selectedQueueId
        val order = if (targetId != null) {
            state.queue.firstOrNull { it.id == targetId }
        } else {
            state.queue.maxByOrNull { o ->
                var score = 0
                if (booth.consoleType.tier >= o.desiredConsole.tier) score += 3
                if (booth.roomType.tier >= o.minRoomTier) score += 2
                if (booth.controllers >= o.minControllers) score += 1
                score
            }
        }

        if (order == null) {
            emitToast("Belum ada tamu di antrean, tunggu sebentar ya Bos!")
            return
        }

        val chosenMinutes = (selectedMinutes ?: order.minutes).coerceIn(MIN_RENTAL_MINUTES, MAX_RENTAL_MINUTES)
        val totalBill = calcRentalCost(chosenMinutes)
        val totalDuration = chosenMinutes * SECONDS_PER_MINUTE

        val updatedBooths = state.booths.map {
            if (it.id == boothId) {
                it.copy(
                    state = BoothState.MAIN,
                    customerName = order.name,
                    remainingSec = totalDuration,
                    totalDurationSec = totalDuration,
                    billAmount = totalBill,
                    rentedMinutes = chosenMinutes,
                    snacksSoldCount = 0,
                    gameTitle = order.gameTitle
                )
            } else it
        }

        _gameState.update {
            it.copy(
                booths = updatedBooths,
                queue = it.queue.filterNot { q -> q.id == order.id },
                selectedQueueId = null
            )
        }
        emitSfx(GameSfx.SEAT)
        emitToast("${order.name} main ${order.gameTitle} di ${booth.name} ($chosenMinutes mnt · ${formatRupiah(totalBill)})!")
    }

    fun extendBoothFiveMinutes(boothId: Int) {
        val state = _gameState.value
        val booth = state.booths.firstOrNull { it.id == boothId } ?: return
        if (booth.state != BoothState.MAIN && booth.state != BoothState.SELESAI) return
        val extraSec = EXTEND_MINUTES * SECONDS_PER_MINUTE
        val extraFee = PRICE_PER_FIVE_MINUTES
        val updatedBooths = state.booths.map {
            if (it.id == boothId) {
                it.copy(
                    state = BoothState.MAIN,
                    remainingSec = it.remainingSec + extraSec,
                    totalDurationSec = it.totalDurationSec + extraSec,
                    billAmount = it.billAmount + extraFee,
                    rentedMinutes = it.rentedMinutes + EXTEND_MINUTES
                )
            } else it
        }
        _gameState.update { it.copy(booths = updatedBooths) }
        emitSfx(GameSfx.TAP)
        emitToast("${booth.name} tambah +5 menit (+${formatRupiah(extraFee)})!")
    }

    fun sellSnackToBooth(boothId: Int, snack: SnackType) {
        val state = _gameState.value
        val currentStock = state.snackStock[snack] ?: 0
        if (currentStock <= 0) {
            emitSfx(GameSfx.ERROR)
            emitToast("Stok ${snack.label} habis! Restock dulu di tab Kantin.")
            return
        }
        val booth = state.booths.firstOrNull { it.id == boothId } ?: return
        if (booth.state != BoothState.MAIN && booth.state != BoothState.SELESAI) {
            emitSfx(GameSfx.ERROR)
            emitToast("Snack hanya bisa dipesan untuk bilik yang sedang dipakai.")
            return
        }
        val price = state.snackSellPrice(snack)
        val updatedStock = state.snackStock.toMutableMap().apply { put(snack, currentStock - 1) }
        val updatedBooths = state.booths.map {
            if (it.id == boothId) {
                it.copy(
                    billAmount = it.billAmount + price,
                    snacksSoldCount = it.snacksSoldCount + 1
                )
            } else it
        }
        _gameState.update {
            it.copy(
                snackStock = updatedStock,
                booths = updatedBooths,
                daySnacksSold = it.daySnacksSold + 1,
                daySnackRevenue = it.daySnackRevenue + price,
                reputation = (it.reputation + snack.moodBonus).coerceAtMost(500)
            )
        }
        emitSfx(GameSfx.SNACK)
        emitToast("${snack.label} diantar ke ${booth.name} (+${formatRupiah(price)})!")
    }

    fun sellSnackWalkIn(snack: SnackType) {
        val state = _gameState.value
        if (state.isDayClosed) {
            emitSfx(GameSfx.ERROR)
            emitToast("Toko sedang tutup. Buka hari baru dulu ya Bos!")
            return
        }
        val currentStock = state.snackStock[snack] ?: 0
        if (currentStock <= 0) {
            emitSfx(GameSfx.ERROR)
            emitToast("Stok ${snack.label} habis! Kulakan dulu di tab Kantin.")
            return
        }
        val price = state.snackSellPrice(snack)
        val updatedStock = state.snackStock.toMutableMap().apply { put(snack, currentStock - 1) }
        val (newState, newlyUnlockedIds) = applyAutoMilestoneUnlocks(
            state.copy(
                cash = state.cash + price,
                totalRevenue = state.totalRevenue + price,
                dayRevenue = state.dayRevenue + price,
                daySnacksSold = state.daySnacksSold + 1,
                daySnackRevenue = state.daySnackRevenue + price,
                snackStock = updatedStock,
                reputation = (state.reputation + snack.moodBonus).coerceAtMost(500)
            )
        )
        _gameState.value = newState
        emitSfx(GameSfx.CASH)
        emitToast("Terjual 1 ${snack.label} di Warung Jajan (+${formatRupiah(price)})!")
        if (newlyUnlockedIds.isNotEmpty()) {
            val label = newlyUnlockedIds.joinToString(" & ") { "Bilik $it" }
            emitSfx(GameSfx.LEVEL_UP)
            emitToast("Level ${newState.shopLevel} & penghasilan ${formatRupiah(BOOTH_3_4_REQUIRED_REVENUE)} tercapai! $label resmi terbuka!")
        }
        scheduleSave()
    }

    fun collectPayment(boothId: Int) {
        val state = _gameState.value
        val booth = state.booths.firstOrNull { it.id == boothId } ?: return
        if (booth.state != BoothState.SELESAI) return

        val earned = booth.billAmount
        val wearFactor = if (ShopUpgradeType.STIK_CADANGAN in state.upgrades) 0.55f else 1.0f
        val wear = (booth.consoleType.wearPerSession * wearFactor).toInt().coerceAtLeast(3)
        val nextHealth = (booth.health - wear).coerceAtLeast(0)
        val nextBoothState = if (nextHealth <= 12) BoothState.ERROR else BoothState.KOSONG
        val repGain = if (booth.health >= 50) 8 else 3

        val updatedBooths = state.booths.map {
            if (it.id == boothId) {
                it.copy(
                    state = nextBoothState,
                    health = nextHealth,
                    customerName = "",
                    remainingSec = 0,
                    totalDurationSec = 0,
                    billAmount = 0L,
                    snacksSoldCount = 0,
                    rentedMinutes = 0,
                    gameTitle = ""
                )
            } else it
        }

        val (newState, newlyUnlockedIds) = applyAutoMilestoneUnlocks(
            state.copy(
                cash = state.cash + earned,
                totalRevenue = state.totalRevenue + earned,
                dayRevenue = state.dayRevenue + earned,
                dayCustomers = state.dayCustomers + 1,
                totalCustomersServed = state.totalCustomersServed + 1,
                reputation = (state.reputation + repGain).coerceAtMost(500),
                booths = updatedBooths
            )
        )
        _gameState.value = newState
        emitSfx(GameSfx.CASH)
        if (nextBoothState == BoothState.ERROR) {
            emitToast("Tagihan ${formatRupiah(earned)} diterima! Tapi ${booth.name} butuh servis.")
        } else {
            emitToast("Mantap! Terima ${formatRupiah(earned)} dari ${booth.name}.")
        }
        if (newlyUnlockedIds.isNotEmpty()) {
            val label = newlyUnlockedIds.joinToString(" & ") { "Bilik $it" }
            emitSfx(GameSfx.LEVEL_UP)
            emitToast("Level ${newState.shopLevel} & penghasilan ${formatRupiah(BOOTH_3_4_REQUIRED_REVENUE)} tercapai! $label resmi terbuka!")
        }
        scheduleSave()
    }

    fun serviceBooth(boothId: Int) {
        val state = _gameState.value
        val booth = state.booths.firstOrNull { it.id == boothId } ?: return
        val cost = if (booth.state == BoothState.ERROR) 18_000L else 10_000L
        if (booth.health >= 98 && booth.state != BoothState.ERROR) {
            emitSfx(GameSfx.ERROR)
            emitToast("${booth.name} masih mulus banget, belum perlu servis!")
            return
        }
        if (state.cash < cost) {
            emitSfx(GameSfx.ERROR)
            emitToast("Kas kurang! Butuh ${formatRupiah(cost)} buat servis.")
            return
        }
        val updatedBooths = state.booths.map {
            if (it.id == boothId) {
                it.copy(
                    health = 100,
                    state = if (it.state == BoothState.ERROR) BoothState.KOSONG else it.state
                )
            } else it
        }
        _gameState.update { it.copy(cash = it.cash - cost, booths = updatedBooths) }
        emitSfx(GameSfx.UPGRADE)
        emitToast("${booth.name} sudah diservis & bersih mengilap! (-${formatRupiah(cost)})")
        scheduleSave()
    }

    fun unlockBooth(boothId: Int) {
        val state = _gameState.value
        val booth = state.booths.firstOrNull { it.id == boothId } ?: return
        if (booth.unlocked) return
        if (booth.id in listOf(3, 4) && !state.isBooth34UnlockedByMilestone) {
            emitSfx(GameSfx.ERROR)
            emitToast(
                "${booth.name} terbuka di Lv $BOOTH_3_4_REQUIRED_LEVEL & penghasilan ${formatRupiah(BOOTH_3_4_REQUIRED_REVENUE)} " +
                    "(kini Lv ${state.shopLevel}, ${formatRupiah(state.earnedRevenue)})."
            )
            return
        }
        val cost = boothUnlockCost(booth.id)
        if (state.cash < cost) {
            emitSfx(GameSfx.ERROR)
            emitToast("Kas belum cukup! Butuh ${formatRupiah(cost)} untuk buka ${booth.name}.")
            return
        }
        val updatedBooths = state.booths.map {
            if (it.id == boothId) it.copy(unlocked = true, state = BoothState.KOSONG, health = 100) else it
        }
        _gameState.update {
            it.copy(
                cash = it.cash - cost,
                reputation = (it.reputation + 18).coerceAtMost(500),
                booths = updatedBooths
            )
        }
        emitSfx(GameSfx.LEVEL_UP)
        emitToast("Selamat! ${booth.name} (${booth.roomType.label}) resmi dibuka!")
        scheduleSave()
    }

    private fun applyAutoMilestoneUnlocks(state: GameState): Pair<GameState, List<Int>> {
        if (!state.isBooth34UnlockedByMilestone) return state to emptyList()
        val newlyUnlocked = mutableListOf<Int>()
        val updatedBooths = state.booths.map { booth ->
            if (!booth.unlocked && (booth.id == 3 || booth.id == 4)) {
                newlyUnlocked.add(booth.id)
                booth.copy(unlocked = true, state = BoothState.KOSONG, health = 100)
            } else {
                booth
            }
        }
        if (newlyUnlocked.isEmpty()) return state to emptyList()
        return state.copy(
            booths = updatedBooths,
            reputation = (state.reputation + newlyUnlocked.size * 15).coerceAtMost(500)
        ) to newlyUnlocked
    }

    fun upgradeBoothRoom(boothId: Int) {
        val state = _gameState.value
        val booth = state.booths.firstOrNull { it.id == boothId } ?: return
        val next = booth.roomType.nextTier() ?: run {
            emitToast("Tempat ${booth.name} sudah tipe maksimal!")
            return
        }
        if (state.cash < next.upgradeCost) {
            emitToast("Kas kurang! Butuh ${formatRupiah(next.upgradeCost)} untuk ${next.label}.")
            return
        }
        val updatedBooths = state.booths.map {
            if (it.id == boothId) it.copy(roomType = next) else it
        }
        _gameState.update {
            it.copy(
                cash = it.cash - next.upgradeCost,
                reputation = (it.reputation + 15).coerceAtMost(500),
                booths = updatedBooths
            )
        }
        emitToast("${booth.name} naik kelas ke ${next.label}!")
        scheduleSave()
    }

    fun upgradeBoothTv(boothId: Int) {
        val state = _gameState.value
        val booth = state.booths.firstOrNull { it.id == boothId } ?: return
        val next = booth.tvType.nextTier() ?: run {
            emitToast("TV di ${booth.name} sudah OLED 55\" terbaik!")
            return
        }
        if (state.cash < next.upgradeCost) {
            emitToast("Kas kurang! Butuh ${formatRupiah(next.upgradeCost)} untuk ${next.label}.")
            return
        }
        val updatedBooths = state.booths.map {
            if (it.id == boothId) it.copy(tvType = next) else it
        }
        _gameState.update {
            it.copy(
                cash = it.cash - next.upgradeCost,
                reputation = (it.reputation + 10).coerceAtMost(500),
                booths = updatedBooths
            )
        }
        emitToast("TV ${booth.name} diupgrade ke ${next.label}!")
        scheduleSave()
    }

    fun addControllers(boothId: Int) {
        val state = _gameState.value
        val booth = state.booths.firstOrNull { it.id == boothId } ?: return
        if (booth.controllers >= 4) {
            emitToast("${booth.name} sudah punya 4 stik mabar!")
            return
        }
        val cost = 45_000L
        if (state.cash < cost) {
            emitToast("Kas kurang! Butuh ${formatRupiah(cost)} buat tambah 2 stik.")
            return
        }
        val updatedBooths = state.booths.map {
            if (it.id == boothId) it.copy(controllers = 4) else it
        }
        _gameState.update { it.copy(cash = it.cash - cost, booths = updatedBooths) }
        emitToast("${booth.name} sekarang punya 4 stik mabar!")
        scheduleSave()
    }

    fun buyConsole(type: ConsoleType) {
        val state = _gameState.value
        if (state.cash < type.buyPrice) {
            emitToast("Kas kurang! Butuh ${formatRupiah(type.buyPrice)} buat beli ${type.shortName}.")
            return
        }
        val nextStock = state.consoleStock.toMutableMap().apply {
            put(type, (get(type) ?: 0) + 1)
        }
        _gameState.update {
            it.copy(
                cash = it.cash - type.buyPrice,
                consoleStock = nextStock,
                reputation = (it.reputation + type.tier * 4).coerceAtMost(500)
            )
        }
        emitToast("Berhasil beli 1 unit ${type.label}! Pasang ke bilik sekarang.")
        scheduleSave()
    }

    fun installConsoleOnBooth(boothId: Int, newConsole: ConsoleType) {
        val state = _gameState.value
        val booth = state.booths.firstOrNull { it.id == boothId } ?: return
        if (!booth.unlocked) {
            emitToast("Buka ${booth.name} terlebih dahulu!")
            return
        }
        if (booth.state == BoothState.MAIN || booth.state == BoothState.SELESAI) {
            emitToast("Tunggu sesi di ${booth.name} selesai dulu sebelum ganti konsol.")
            return
        }
        if (booth.consoleType == newConsole) {
            emitToast("${booth.name} sudah terpasang ${newConsole.shortName}.")
            return
        }
        val stockCount = state.consoleStock[newConsole] ?: 0
        if (stockCount <= 0) {
            emitToast("Stok ${newConsole.shortName} kosong! Beli dulu di Katalog Konsol.")
            return
        }
        val nextStock = state.consoleStock.toMutableMap().apply {
            put(newConsole, stockCount - 1)
            put(booth.consoleType, (get(booth.consoleType) ?: 0) + 1)
        }
        val updatedBooths = state.booths.map {
            if (it.id == boothId) it.copy(consoleType = newConsole, health = 100, state = BoothState.KOSONG) else it
        }
        _gameState.update {
            it.copy(
                booths = updatedBooths,
                consoleStock = nextStock,
                reputation = (it.reputation + 8).coerceAtMost(500)
            )
        }
        emitSfx(GameSfx.UPGRADE)
        emitToast("${newConsole.shortName} dipasang di ${booth.name}! ${booth.consoleType.shortName} masuk gudang.")
        scheduleSave()
    }

    fun restockSnack(snack: SnackType) {
        val state = _gameState.value
        if (state.cash < snack.buyPackCost) {
            emitSfx(GameSfx.ERROR)
            emitToast("Kas kurang! Butuh ${formatRupiah(snack.buyPackCost)} untuk kulakan ${snack.label}.")
            return
        }
        val nextStock = state.snackStock.toMutableMap().apply {
            put(snack, (get(snack) ?: 0) + snack.packQty)
        }
        _gameState.update { it.copy(cash = it.cash - snack.buyPackCost, snackStock = nextStock) }
        emitSfx(GameSfx.SNACK)
        emitToast("+${snack.packQty} ${snack.label} masuk stok kantin!")
        scheduleSave()
    }

    fun buyShopUpgrade(upgrade: ShopUpgradeType) {
        val state = _gameState.value
        if (upgrade in state.upgrades) return
        if (state.cash < upgrade.cost) {
            emitSfx(GameSfx.ERROR)
            emitToast("Kas kurang! Butuh ${formatRupiah(upgrade.cost)} untuk ${upgrade.label}.")
            return
        }
        _gameState.update {
            it.copy(
                cash = it.cash - upgrade.cost,
                upgrades = it.upgrades + upgrade,
                reputation = (it.reputation + 22).coerceAtMost(500)
            )
        }
        emitSfx(GameSfx.UPGRADE)
        emitToast("${upgrade.label} aktif di toko Bos!")
        scheduleSave()
    }

    fun renameShop(newName: String) {
        val clean = newName.trim().take(40)
        if (clean.length < 2) {
            emitToast("Nama toko minimal 2 karakter.")
            return
        }
        _gameState.update { it.copy(shopName = clean) }
        emitToast("Nama toko diubah menjadi $clean!")
        scheduleSave()
    }

    fun closeCurrentDay(autoClosed: Boolean = false) {
        val state = _gameState.value
        if (state.isDayClosed) return
        val activePendingBooths = state.booths.filter {
            it.state == BoothState.SELESAI || it.state == BoothState.MAIN
        }
        val activePendingBill = activePendingBooths.sumOf { it.billAmount }
        val grossRevenue = state.dayRevenue + activePendingBill
        val electricity = state.dailyElectricityBill
        val cashAfterBilling = (state.cash + activePendingBill - electricity).coerceAtLeast(0L)
        val netProfit = grossRevenue - electricity
        val highlight = when {
            autoClosed && netProfit >= 60_000L -> "Tutup otomatis pukul 21:00! Hari lancar jaya & ramai."
            autoClosed -> "Tutup otomatis pukul 21:00! Sampai jumpa besok jam 08:00."
            netProfit >= 150_000L -> "Cuan gede! Toko viral dan penuh sesak."
            netProfit >= 60_000L -> "Hari lancar jaya, pelanggan betah mabar!"
            netProfit >= 0L -> "Untung tipis, yuk upgrade bilik & snack!"
            else -> "Tagihan listrik lumayan berat, tambah tamu besok."
        }
        val summary = DaySummary(
            dayNumber = state.day,
            revenue = grossRevenue,
            expense = electricity,
            netProfit = netProfit,
            customersServed = state.dayCustomers + activePendingBooths.size,
            snacksSold = state.daySnacksSold,
            highlight = highlight
        )

        val resetBooths = state.booths.map {
            it.copy(
                state = if (it.health <= 10) BoothState.ERROR else BoothState.KOSONG,
                customerName = "",
                remainingSec = 0,
                totalDurationSec = 0,
                billAmount = 0L,
                snacksSoldCount = 0,
                rentedMinutes = 0,
                gameTitle = ""
            )
        }

        val (nextState, newlyUnlockedIds) = applyAutoMilestoneUnlocks(
            state.copy(
                cash = cashAfterBilling,
                totalRevenue = state.totalRevenue + activePendingBill,
                day = state.day + 1,
                dayRevenue = 0L,
                dayCustomers = 0,
                daySnacksSold = 0,
                daySnackRevenue = 0L,
                currentClockMinutes = SHOP_CLOSE_MINUTE,
                isAutoClosedToday = autoClosed,
                highScoreRevenue = maxOf(state.highScoreRevenue, grossRevenue),
                booths = resetBooths,
                queue = listOf(generateCustomer(resetBooths, state.day + 1, state.upgrades)),
                isDayClosed = true,
                lastDaySummary = summary
            )
        )
        _gameState.value = nextState
        emitSfx(GameSfx.CLOSING_BELL)
        if (autoClosed) {
            emitToast("Sudah pukul 21:00 malam! Toko tutup otomatis & rekap tersimpan.")
        }
        if (newlyUnlockedIds.isNotEmpty()) {
            val label = newlyUnlockedIds.joinToString(" & ") { "Bilik $it" }
            emitSfx(GameSfx.LEVEL_UP)
            emitToast("Level ${nextState.shopLevel} & penghasilan ${formatRupiah(BOOTH_3_4_REQUIRED_REVENUE)} tercapai! $label resmi terbuka!")
        }

        localStorage.saveGameState(nextState)
        localStorage.addLocalLog(summary)
        _localLogsState.value = LogsUiState.Success(localStorage.loadLocalLogs().map { it.toDailyLog() })

        val repo = repository ?: return
        viewModelScope.launch {
            val logRes = repo.addDailyLog(summary)
            val saveRes = repo.saveShopState(nextState, isInitialCreate = !hasCreatedRemoteDoc)
            if (saveRes.isSuccess) hasCreatedRemoteDoc = true
            if (logRes.isFailure || saveRes.isFailure) {
                _cloudError.value = "Progres hari ini belum tersinkron ke cloud."
            } else {
                _cloudError.value = null
            }
        }
    }

    fun startNextDay() {
        _gameState.update {
            it.copy(
                isDayClosed = false,
                isAutoClosedToday = false,
                currentClockMinutes = SHOP_OPEN_MINUTE,
                daySnackRevenue = 0L,
                lastDaySummary = null,
                queue = listOf(
                    generateCustomer(it.booths, it.day, it.upgrades),
                    generateCustomer(it.booths, it.day, it.upgrades)
                )
            )
        }
        emitSfx(GameSfx.SEAT)
        emitToast("Jam ${formatClockTime(SHOP_OPEN_MINUTE)} pagi! Hari ke-${_gameState.value.day} resmi dibuka!")
    }

    fun dismissCloudError() {
        _cloudError.value = null
    }

    fun syncNow() {
        localStorage.saveGameState(_gameState.value)
        val repo = repository
        if (repo == null) {
            emitToast("Progres tersimpan di perangkat! Masuk Google untuk backup cloud.")
            return
        }
        viewModelScope.launch {
            _gameState.update { it.copy(isSyncing = true) }
            val res = repo.saveShopState(_gameState.value, isInitialCreate = !hasCreatedRemoteDoc)
            _gameState.update { it.copy(isSyncing = false) }
            if (res.isSuccess) {
                hasCreatedRemoteDoc = true
                _cloudError.value = null
                emitToast("Progres tersimpan di cloud!")
            } else {
                _cloudError.value = res.exceptionOrNull()?.localizedMessage ?: "Gagal simpan ke cloud."
            }
        }
    }

    private fun scheduleSave() {
        localStorage.saveGameState(_gameState.value)
        val repo = repository ?: return
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(1500L)
            val res = repo.saveShopState(_gameState.value, isInitialCreate = !hasCreatedRemoteDoc)
            if (res.isSuccess) {
                hasCreatedRemoteDoc = true
                _cloudError.value = null
            } else {
                _cloudError.value = "Gagal sinkronisasi otomatis ke cloud."
            }
        }
    }

    private fun emitToast(msg: String) {
        _toastEvent.tryEmit(msg)
    }

    private fun emitSfx(sfx: GameSfx) {
        _sfxEvent.tryEmit(sfx)
    }
}
