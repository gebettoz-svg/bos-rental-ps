package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ShopRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    suspend fun loadShopSave(): Result<ShopSave?> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login."))
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(
                    snap.toObject(ShopSave::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveShopState(state: GameState, isInitialCreate: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val safeShopName = state.shopName.trim().take(40).ifBlank { "Rental PS Nusantara" }
            val safeCash = state.cash.coerceIn(0L, 999_999_999L)
            val safeRevenue = state.totalRevenue.coerceIn(0L, 9_999_999_999L)
            val safeDay = state.day.toLong().coerceIn(1L, 99_999L)
            val safeRep = state.reputation.toLong().coerceIn(0L, 500L)
            val safeServed = state.totalCustomersServed.toLong().coerceIn(0L, 9_999_999L)
            val safeHighScore = state.highScoreRevenue.coerceIn(0L, 999_999_999L)
            val safeActiveCount = state.activeBoothCount.toLong().coerceIn(1L, 8L)
            val boothsStr = serializeBooths(state.booths).take(16_000)
            val invStr = serializeInventory(state).take(8_000)

            val mutablePayload = mutableMapOf<String, Any>(
                "shopName" to safeShopName,
                "cash" to safeCash,
                "totalRevenue" to safeRevenue,
                "day" to safeDay,
                "reputation" to safeRep,
                "totalCustomersServed" to safeServed,
                "highScoreRevenue" to safeHighScore,
                "activeBoothCount" to safeActiveCount,
                "boothsData" to boothsStr,
                "inventoryData" to invStr,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isInitialCreate) {
                val createPayload = mutablePayload.apply {
                    put("userId", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            } else {
                val snapshot = docRef.get().await()
                if (snapshot.exists()) {
                    docRef.update(mutablePayload).await()
                } else {
                    val createPayload = mutablePayload.apply {
                        put("userId", uid)
                        put("createdAt", FieldValue.serverTimestamp())
                    }
                    docRef.set(createPayload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isInitialCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeDailyLogs(): Flow<List<DailyLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/logs"
        emitAll(
            db.collection("users").document(uid).collection("logs")
                .orderBy("dayNumber", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addDailyLog(summary: DaySummary): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/logs"
        return try {
            val uid = requireUserId()
            val logId = "day_${summary.dayNumber}_${System.currentTimeMillis() % 100000}"
            val docRef = db.collection("users").document(uid).collection("logs").document(logId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "dayNumber" to summary.dayNumber.toLong().coerceIn(1L, 99_999L),
                "revenue" to summary.revenue.coerceIn(0L, 999_999_999L),
                "expense" to summary.expense.coerceIn(0L, 999_999_999L),
                "netProfit" to summary.netProfit.coerceIn(-999_999_999L, 999_999_999L),
                "customersServed" to summary.customersServed.toLong().coerceIn(0L, 9_999L),
                "highlight" to summary.highlight.take(160).ifBlank { "Hari operasional selesai." },
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
