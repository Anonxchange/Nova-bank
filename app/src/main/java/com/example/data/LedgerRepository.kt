package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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
import kotlin.random.Random

class LedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your ledger.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Signed-in session changed. Please try again.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun accountsCol(uid: String) = userDoc(uid).collection("accounts")
    private fun transactionsCol(uid: String) = userDoc(uid).collection("transactions")
    private fun budgetsCol(uid: String) = userDoc(uid).collection("budgets")
    private fun goalsCol(uid: String) = userDoc(uid).collection("goals")
    private fun billsCol(uid: String) = userDoc(uid).collection("bills")

    // --- Real-Time Streams ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid); throw error }
        )
    }

    fun observeAccounts(userId: String): Flow<List<PlanningAccount>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/accounts"
        emitAll(
            accountsCol(uid)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PlanningAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeTransactions(userId: String): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            transactionsCol(uid)
                .orderBy("entryDateEpochMs", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeBudgets(userId: String): Flow<List<CategoryBudget>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/budgets"
        emitAll(
            budgetsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CategoryBudget::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeGoals(userId: String): Flow<List<SavingsGoal>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/goals"
        emitAll(
            goalsCol(uid)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SavingsGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeBills(userId: String): Flow<List<RecurringBill>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/bills"
        emitAll(
            billsCol(uid)
                .orderBy("dueDay", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RecurringBill::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- Profile & Seeding ---

    suspend fun ensureProfileAndSeed(userId: String, displayName: String): Result<Unit> = runSafe(OperationType.WRITE, "users/$userId") {
        val uid = requireUserId(userId)
        val safeName = displayName.trim().take(80).ifEmpty { "Planner" }
        val profileRef = userDoc(uid)
        val snap = profileRef.get().await()
        if (!snap.exists()) {
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "currencyCode" to "USD",
                "themeMode" to "SYSTEM",
                "hideBalances" to false,
                "sampleSeeded" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            profileRef.set(payload).await()
            seedSampleLedgerInternal(uid)
        }
    }

    suspend fun updatePreferences(
        userId: String,
        currencyCode: String? = null,
        themeMode: String? = null,
        hideBalances: Boolean? = null,
    ): Result<Unit> = runSafe(OperationType.UPDATE, "users/$userId") {
        val uid = requireUserId(userId)
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (currencyCode != null) updates["currencyCode"] = CurrencyOption.fromCode(currencyCode).code
        if (themeMode != null) updates["themeMode"] = ThemeModeOption.fromCode(themeMode).code
        if (hideBalances != null) updates["hideBalances"] = hideBalances
        userDoc(uid).update(updates).await()
    }

    suspend fun seedSampleLedger(userId: String): Result<Unit> = runSafe(OperationType.WRITE, "users/$userId") {
        val uid = requireUserId(userId)
        seedSampleLedgerInternal(uid)
        userDoc(uid).update(
            mapOf(
                "sampleSeeded" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun clearAllLedgerData(userId: String): Result<Unit> = runSafe(OperationType.DELETE, "users/$userId") {
        val uid = requireUserId(userId)
        val collections = listOf(accountsCol(uid), transactionsCol(uid), budgetsCol(uid), goalsCol(uid), billsCol(uid))
        val batch = db.batch()
        var ops = 0
        for (col in collections) {
            val docs = col.get().await().documents
            for (doc in docs) {
                batch.delete(doc.reference)
                ops++
            }
        }
        if (ops > 0) batch.commit().await()
        userDoc(uid).update(
            mapOf(
                "sampleSeeded" to false,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    private suspend fun seedSampleLedgerInternal(uid: String) {
        val batch = db.batch()
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val month = currentMonthKey(now)

        val chkRef = accountsCol(uid).document("sample_checking")
        val savRef = accountsCol(uid).document("sample_reserve")
        val envRef = accountsCol(uid).document("sample_everyday")
        val trvRef = accountsCol(uid).document("sample_travel")

        batch.set(
            chkRef,
            mapOf(
                "userId" to uid,
                "name" to "Main Spending",
                "accountType" to "CHECKING",
                "codeSuffix" to "1042",
                "balanceCents" to 428550L,
                "monthlyLimitCents" to 400000L,
                "paused" to false,
                "accentHex" to "#0B3B2E",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.set(
            savRef,
            mapOf(
                "userId" to uid,
                "name" to "High-Yield Reserve",
                "accountType" to "RESERVE",
                "codeSuffix" to "4820",
                "balanceCents" to 1245000L,
                "monthlyLimitCents" to 1500000L,
                "paused" to false,
                "accentHex" to "#157347",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.set(
            envRef,
            mapOf(
                "userId" to uid,
                "name" to "Dining Envelope",
                "accountType" to "ENVELOPE",
                "codeSuffix" to "2078",
                "balanceCents" to 41220L,
                "monthlyLimitCents" to 65000L,
                "paused" to false,
                "accentHex" to "#9C7628",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.set(
            trvRef,
            mapOf(
                "userId" to uid,
                "name" to "Travel Fund",
                "accountType" to "SAVINGS",
                "codeSuffix" to "6193",
                "balanceCents" to 218000L,
                "monthlyLimitCents" to 350000L,
                "paused" to false,
                "accentHex" to "#3B7A8C",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )

        val sampleTx = listOf(
            mapOf(
                "id" to "sample_tx_1",
                "accountId" to "sample_checking",
                "accountName" to "Main Spending",
                "title" to "Monthly Salary Plan",
                "category" to "SALARY",
                "txType" to "INCOME",
                "amountCents" to 465000L,
                "note" to "Sample recurring paycheck entry",
                "entryDateEpochMs" to (now - 1 * day),
            ),
            mapOf(
                "id" to "sample_tx_2",
                "accountId" to "sample_everyday",
                "accountName" to "Dining Envelope",
                "title" to "Whole Foods Market",
                "category" to "FOOD",
                "txType" to "EXPENSE",
                "amountCents" to 9480L,
                "note" to "Groceries for the week",
                "entryDateEpochMs" to (now - 4 * 3_600_000L),
            ),
            mapOf(
                "id" to "sample_tx_3",
                "accountId" to "sample_checking",
                "accountName" to "Main Spending",
                "title" to "Apartment Rent",
                "category" to "HOUSING",
                "txType" to "EXPENSE",
                "amountCents" to 165000L,
                "note" to "Monthly housing budget",
                "entryDateEpochMs" to (now - 3 * day),
            ),
            mapOf(
                "id" to "sample_tx_4",
                "accountId" to "sample_checking",
                "accountName" to "Main Spending",
                "toAccountId" to "sample_reserve",
                "toAccountName" to "High-Yield Reserve",
                "title" to "Reserve Auto-Plan Move",
                "category" to "TRANSFER",
                "txType" to "TRANSFER",
                "amountCents" to 60000L,
                "note" to "Virtual allocation to reserve",
                "entryDateEpochMs" to (now - 2 * day),
            ),
            mapOf(
                "id" to "sample_tx_5",
                "accountId" to "sample_everyday",
                "accountName" to "Dining Envelope",
                "title" to "Artisan Coffee Roasters",
                "category" to "FOOD",
                "txType" to "EXPENSE",
                "amountCents" to 1450L,
                "note" to "Morning latte and pastry",
                "entryDateEpochMs" to (now - 1 * 3_600_000L),
            ),
            mapOf(
                "id" to "sample_tx_6",
                "accountId" to "sample_checking",
                "accountName" to "Main Spending",
                "title" to "Metro Transit Pass",
                "category" to "TRANSPORT",
                "txType" to "EXPENSE",
                "amountCents" to 8500L,
                "note" to "Monthly commute card",
                "entryDateEpochMs" to (now - 5 * day),
            ),
            mapOf(
                "id" to "sample_tx_7",
                "accountId" to "sample_checking",
                "accountName" to "Main Spending",
                "title" to "City Electric & Gas",
                "category" to "UTILITIES",
                "txType" to "EXPENSE",
                "amountCents" to 11240L,
                "note" to "Winter utility estimate",
                "entryDateEpochMs" to (now - 6 * day),
            ),
            mapOf(
                "id" to "sample_tx_8",
                "accountId" to "sample_checking",
                "accountName" to "Main Spending",
                "title" to "Design Consulting Side Project",
                "category" to "FREELANCE",
                "txType" to "INCOME",
                "amountCents" to 72000L,
                "note" to "Sample freelance milestone",
                "entryDateEpochMs" to (now - 7 * day),
            ),
            mapOf(
                "id" to "sample_tx_9",
                "accountId" to "sample_checking",
                "accountName" to "Main Spending",
                "title" to "Pharmacy & Wellness",
                "category" to "HEALTH",
                "txType" to "EXPENSE",
                "amountCents" to 4800L,
                "note" to "",
                "entryDateEpochMs" to (now - 8 * day),
            ),
            mapOf(
                "id" to "sample_tx_10",
                "accountId" to "sample_checking",
                "accountName" to "Main Spending",
                "title" to "Weekend Cinema & Dinner",
                "category" to "ENTERTAINMENT",
                "txType" to "EXPENSE",
                "amountCents" to 6400L,
                "note" to "",
                "entryDateEpochMs" to (now - 9 * day),
            ),
        )

        for (tx in sampleTx) {
            val id = tx["id"] as String
            val data = HashMap<String, Any>(tx).apply {
                remove("id")
                put("userId", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(transactionsCol(uid).document(id), data)
        }

        val sampleBudgets = listOf(
            Triple("sample_b_food", "FOOD", 65000L),
            Triple("sample_b_housing", "HOUSING", 175000L),
            Triple("sample_b_utilities", "UTILITIES", 22000L),
            Triple("sample_b_transport", "TRANSPORT", 18000L),
            Triple("sample_b_ent", "ENTERTAINMENT", 20000L),
        )
        for ((id, category, limitCents) in sampleBudgets) {
            batch.set(
                budgetsCol(uid).document(id),
                mapOf(
                    "userId" to uid,
                    "category" to category,
                    "limitCents" to limitCents,
                    "monthKey" to month,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }

        val sampleGoals = listOf(
            mapOf("id" to "sample_g_emergency", "name" to "Emergency Cushion", "targetCents" to 1500000L, "savedCents" to 1245000L, "targetDateLabel" to "Mar 2027", "iconKey" to "SHIELD"),
            mapOf("id" to "sample_g_kyoto", "name" to "Autumn Kyoto Trip", "targetCents" to 420000L, "savedCents" to 218000L, "targetDateLabel" to "Oct 2027", "iconKey" to "FLIGHT"),
            mapOf("id" to "sample_g_home", "name" to "Studio Desk Upgrade", "targetCents" to 180000L, "savedCents" to 112000L, "targetDateLabel" to "May 2027", "iconKey" to "HOME"),
        )
        for (goal in sampleGoals) {
            val id = goal["id"] as String
            val data = HashMap<String, Any>(goal).apply {
                remove("id")
                put("userId", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(goalsCol(uid).document(id), data)
        }

        val sampleBills = listOf(
            mapOf("id" to "sample_bill_rent", "name" to "Apartment Rent", "amountCents" to 165000L, "dueDay" to 1L, "category" to "HOUSING", "paidMonthKey" to month, "autopayNote" to "Tracked monthly"),
            mapOf("id" to "sample_bill_fiber", "name" to "Fiber Internet", "amountCents" to 6500L, "dueDay" to 14L, "category" to "UTILITIES", "paidMonthKey" to "", "autopayNote" to "Due mid-month"),
            mapOf("id" to "sample_bill_phone", "name" to "Mobile Wireless Plan", "amountCents" to 4500L, "dueDay" to 22L, "category" to "UTILITIES", "paidMonthKey" to "", "autopayNote" to "Reminder enabled"),
            mapOf("id" to "sample_bill_gym", "name" to "Community Fitness Club", "amountCents" to 5200L, "dueDay" to 28L, "category" to "HEALTH", "paidMonthKey" to "", "autopayNote" to "Monthly renewal"),
        )
        for (bill in sampleBills) {
            val id = bill["id"] as String
            val data = HashMap<String, Any>(bill).apply {
                remove("id")
                put("userId", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(billsCol(uid).document(id), data)
        }

        batch.commit().await()
    }

    // --- Accounts ---

    suspend fun createAccount(
        userId: String,
        name: String,
        accountType: AccountKind,
        initialBalanceCents: Long,
        monthlyLimitCents: Long,
        accentHex: String,
    ): Result<Unit> = runSafe(OperationType.CREATE, "users/$userId/accounts") {
        val uid = requireUserId(userId)
        val cleanName = name.trim().take(50)
        require(cleanName.isNotEmpty()) { "Account name is required." }
        require(initialBalanceCents in -100_000_000_000L..100_000_000_000L) { "Starting balance is out of bounds." }
        val suffix = Random.nextInt(1000, 9999).toString()
        val hex = if (accentHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) accentHex else "#0B3B2E"
        accountsCol(uid).document().set(
            mapOf(
                "userId" to uid,
                "name" to cleanName,
                "accountType" to accountType.code,
                "codeSuffix" to suffix,
                "balanceCents" to initialBalanceCents,
                "monthlyLimitCents" to monthlyLimitCents.coerceIn(0L, 100_000_000_000L),
                "paused" to false,
                "accentHex" to hex,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun toggleAccountPaused(userId: String, accountId: String, paused: Boolean): Result<Unit> =
        runSafe(OperationType.UPDATE, "users/$userId/accounts/$accountId") {
            val uid = requireUserId(userId)
            require(accountId.isNotBlank()) { "Account ID required." }
            accountsCol(uid).document(accountId).update(
                mapOf(
                    "paused" to paused,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteAccount(userId: String, accountId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/$userId/accounts/$accountId") {
            val uid = requireUserId(userId)
            require(accountId.isNotBlank()) { "Account ID required." }
            accountsCol(uid).document(accountId).delete().await()
        }

    // --- Transactions & Virtual Transfers ---

    suspend fun recordTransaction(
        userId: String,
        sourceAccount: PlanningAccount,
        destinationAccount: PlanningAccount?,
        title: String,
        category: LedgerCategory,
        txType: EntryType,
        amountCents: Long,
        note: String,
        entryDateEpochMs: Long = System.currentTimeMillis(),
    ): Result<Unit> = runSafe(OperationType.WRITE, "users/$userId/transactions") {
        val uid = requireUserId(userId)
        val cleanTitle = title.trim().take(80)
        val cleanNote = note.trim().take(240)
        require(cleanTitle.isNotEmpty()) { "Title is required." }
        require(amountCents in 1L..100_000_000_000L) { "Amount must be greater than zero." }
        require(!sourceAccount.paused || txType == EntryType.INCOME) { "This planning account is paused." }
        if (txType == EntryType.TRANSFER) {
            require(destinationAccount != null && destinationAccount.id != sourceAccount.id) {
                "Pick two distinct planning accounts for an internal move."
            }
        }

        val batch = db.batch()
        val txRef = transactionsCol(uid).document()
        val safeCategory = if (txType == EntryType.TRANSFER) LedgerCategory.TRANSFER else category
        val payload = mutableMapOf<String, Any>(
            "userId" to uid,
            "accountId" to sourceAccount.id,
            "accountName" to sourceAccount.name.take(50),
            "title" to cleanTitle,
            "category" to safeCategory.code,
            "txType" to txType.code,
            "amountCents" to amountCents,
            "note" to cleanNote,
            "entryDateEpochMs" to entryDateEpochMs.coerceIn(946684800000L, 4102444800000L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )

        when (txType) {
            EntryType.INCOME -> {
                batch.update(
                    accountsCol(uid).document(sourceAccount.id),
                    mapOf(
                        "balanceCents" to FieldValue.increment(amountCents),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            EntryType.EXPENSE -> {
                batch.update(
                    accountsCol(uid).document(sourceAccount.id),
                    mapOf(
                        "balanceCents" to FieldValue.increment(-amountCents),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            EntryType.TRANSFER -> {
                val dest = checkNotNull(destinationAccount)
                payload["toAccountId"] = dest.id
                payload["toAccountName"] = dest.name.take(50)
                batch.update(
                    accountsCol(uid).document(sourceAccount.id),
                    mapOf(
                        "balanceCents" to FieldValue.increment(-amountCents),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.update(
                    accountsCol(uid).document(dest.id),
                    mapOf(
                        "balanceCents" to FieldValue.increment(amountCents),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
        }

        batch.set(txRef, payload)
        batch.commit().await()
    }

    suspend fun deleteTransaction(
        userId: String,
        tx: LedgerTransaction,
        accountsById: Map<String, PlanningAccount>,
    ): Result<Unit> = runSafe(OperationType.DELETE, "users/$userId/transactions/${tx.id}") {
        val uid = requireUserId(userId)
        require(tx.id.isNotBlank()) { "Transaction ID required." }
        val batch = db.batch()
        batch.delete(transactionsCol(uid).document(tx.id))
        val type = EntryType.fromCode(tx.txType)
        if (accountsById.containsKey(tx.accountId)) {
            val delta = when (type) {
                EntryType.INCOME -> -tx.amountCents
                EntryType.EXPENSE -> tx.amountCents
                EntryType.TRANSFER -> tx.amountCents
            }
            batch.update(
                accountsCol(uid).document(tx.accountId),
                mapOf(
                    "balanceCents" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }
        val toId = tx.toAccountId
        if (type == EntryType.TRANSFER && !toId.isNullOrBlank() && accountsById.containsKey(toId)) {
            batch.update(
                accountsCol(uid).document(toId),
                mapOf(
                    "balanceCents" to FieldValue.increment(-tx.amountCents),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }
        batch.commit().await()
    }

    // --- Budgets ---

    suspend fun upsertBudget(
        userId: String,
        category: LedgerCategory,
        limitCents: Long,
        existingBudgetId: String? = null,
    ): Result<Unit> = runSafe(OperationType.WRITE, "users/$userId/budgets") {
        val uid = requireUserId(userId)
        require(category.isExpenseCategory) { "Select an expense category for budgets." }
        require(limitCents in 100L..100_000_000_000L) { "Budget limit must be at least 1.00." }
        val month = currentMonthKey()
        if (!existingBudgetId.isNullOrBlank()) {
            budgetsCol(uid).document(existingBudgetId).update(
                mapOf(
                    "limitCents" to limitCents,
                    "monthKey" to month,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            val docId = "budget_${category.code.lowercase()}_$month"
            val docRef = budgetsCol(uid).document(docId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "limitCents" to limitCents,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.code,
                        "limitCents" to limitCents,
                        "monthKey" to month,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }
    }

    suspend fun deleteBudget(userId: String, budgetId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/$userId/budgets/$budgetId") {
            val uid = requireUserId(userId)
            budgetsCol(uid).document(budgetId).delete().await()
        }

    // --- Goals ---

    suspend fun createGoal(
        userId: String,
        name: String,
        targetCents: Long,
        savedCents: Long,
        targetDateLabel: String,
        iconKey: String,
    ): Result<Unit> = runSafe(OperationType.CREATE, "users/$userId/goals") {
        val uid = requireUserId(userId)
        val cleanName = name.trim().take(60)
        require(cleanName.isNotEmpty()) { "Goal name is required." }
        require(targetCents in 100L..100_000_000_000L) { "Target must be at least 1.00." }
        goalsCol(uid).document().set(
            mapOf(
                "userId" to uid,
                "name" to cleanName,
                "targetCents" to targetCents,
                "savedCents" to savedCents.coerceIn(0L, 100_000_000_000L),
                "targetDateLabel" to targetDateLabel.trim().take(40),
                "iconKey" to iconKey.trim().take(24).ifEmpty { "SHIELD" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun contributeToGoal(userId: String, goalId: String, deltaCents: Long): Result<Unit> =
        runSafe(OperationType.UPDATE, "users/$userId/goals/$goalId") {
            val uid = requireUserId(userId)
            require(deltaCents in 1L..100_000_000_000L) { "Contribution must be positive." }
            goalsCol(uid).document(goalId).update(
                mapOf(
                    "savedCents" to FieldValue.increment(deltaCents),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteGoal(userId: String, goalId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/$userId/goals/$goalId") {
            val uid = requireUserId(userId)
            goalsCol(uid).document(goalId).delete().await()
        }

    // --- Bills ---

    suspend fun createBill(
        userId: String,
        name: String,
        amountCents: Long,
        dueDay: Long,
        category: LedgerCategory,
        autopayNote: String,
    ): Result<Unit> = runSafe(OperationType.CREATE, "users/$userId/bills") {
        val uid = requireUserId(userId)
        val cleanName = name.trim().take(60)
        require(cleanName.isNotEmpty()) { "Bill name is required." }
        require(category.isExpenseCategory) { "Select an expense category." }
        require(amountCents in 1L..100_000_000_000L) { "Bill amount must be positive." }
        require(dueDay in 1L..31L) { "Due day must be between 1 and 31." }
        billsCol(uid).document().set(
            mapOf(
                "userId" to uid,
                "name" to cleanName,
                "amountCents" to amountCents,
                "dueDay" to dueDay,
                "category" to category.code,
                "paidMonthKey" to "",
                "autopayNote" to autopayNote.trim().take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun toggleBillPaid(
        userId: String,
        bill: RecurringBill,
        markPaid: Boolean,
        chargeAccount: PlanningAccount? = null,
    ): Result<Unit> = runSafe(OperationType.UPDATE, "users/$userId/bills/${bill.id}") {
        val uid = requireUserId(userId)
        val month = if (markPaid) currentMonthKey() else ""
        val batch = db.batch()
        batch.update(
            billsCol(uid).document(bill.id),
            mapOf(
                "paidMonthKey" to month,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        if (markPaid && chargeAccount != null && !chargeAccount.paused) {
            val txRef = transactionsCol(uid).document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "accountId" to chargeAccount.id,
                    "accountName" to chargeAccount.name.take(50),
                    "title" to bill.name.take(80),
                    "category" to LedgerCategory.fromCode(bill.category).code,
                    "txType" to EntryType.EXPENSE.code,
                    "amountCents" to bill.amountCents,
                    "note" to "Marked paid from Recurring Bills",
                    "entryDateEpochMs" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                accountsCol(uid).document(chargeAccount.id),
                mapOf(
                    "balanceCents" to FieldValue.increment(-bill.amountCents),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }
        batch.commit().await()
    }

    suspend fun deleteBill(userId: String, billId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "users/$userId/bills/$billId") {
            val uid = requireUserId(userId)
            billsCol(uid).document(billId).delete().await()
        }

    private suspend inline fun runSafe(
        op: OperationType,
        path: String,
        block: () -> Unit,
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
