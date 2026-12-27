package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountKind
import com.example.data.CategoryBudget
import com.example.data.EntryType
import com.example.data.LedgerCategory
import com.example.data.LedgerRepository
import com.example.data.LedgerTransaction
import com.example.data.PlanningAccount
import com.example.data.RecurringBill
import com.example.data.SavingsGoal
import com.example.data.UserProfile
import com.example.data.currentMonthKey
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class LedgerSnapshot(
    val profile: UserProfile?,
    val accounts: List<PlanningAccount>,
    val transactions: List<LedgerTransaction>,
    val budgets: List<CategoryBudget>,
    val goals: List<SavingsGoal>,
    val bills: List<RecurringBill>,
) {
    val totalBalanceCents: Long get() = accounts.sumOf { it.balanceCents }
    val activeMonthKey: String get() = currentMonthKey()

    val monthlyIncomeCents: Long
        get() = transactions
            .filter { it.txType == EntryType.INCOME.code && currentMonthKey(it.entryDateEpochMs) == activeMonthKey }
            .sumOf { it.amountCents }

    val monthlyExpenseCents: Long
        get() = transactions
            .filter { it.txType == EntryType.EXPENSE.code && currentMonthKey(it.entryDateEpochMs) == activeMonthKey }
            .sumOf { it.amountCents }

    val spendingByCategory: Map<LedgerCategory, Long>
        get() = transactions
            .filter { it.txType == EntryType.EXPENSE.code && currentMonthKey(it.entryDateEpochMs) == activeMonthKey }
            .groupBy { LedgerCategory.fromCode(it.category) }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }
}

class ClearLedgerViewModel(
    private val repository: LedgerRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfileAndSeed(currentUserId, userDisplayName)
                .onFailure { _statusMessage.value = friendlyError(it) }
        }
    }

    private fun <T> Flow<T>.unwrapFirestoreErrors(label: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load $label"))
            }

    private val profileFlow = repository.observeProfile(currentUserId).unwrapFirestoreErrors("profile")
    private val accountsFlow = repository.observeAccounts(currentUserId).unwrapFirestoreErrors("accounts")
    private val transactionsFlow = repository.observeTransactions(currentUserId).unwrapFirestoreErrors("transactions")
    private val budgetsFlow = repository.observeBudgets(currentUserId).unwrapFirestoreErrors("budgets")
    private val goalsFlow = repository.observeGoals(currentUserId).unwrapFirestoreErrors("goals")
    private val billsFlow = repository.observeBills(currentUserId).unwrapFirestoreErrors("bills")

    val uiState: StateFlow<UiState<LedgerSnapshot>> = combine(
        profileFlow,
        accountsFlow,
        transactionsFlow,
        budgetsFlow,
        goalsFlow,
        billsFlow,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val profile = values[0] as UiState<UserProfile?>
        @Suppress("UNCHECKED_CAST")
        val accounts = values[1] as UiState<List<PlanningAccount>>
        @Suppress("UNCHECKED_CAST")
        val transactions = values[2] as UiState<List<LedgerTransaction>>
        @Suppress("UNCHECKED_CAST")
        val budgets = values[3] as UiState<List<CategoryBudget>>
        @Suppress("UNCHECKED_CAST")
        val goals = values[4] as UiState<List<SavingsGoal>>
        @Suppress("UNCHECKED_CAST")
        val bills = values[5] as UiState<List<RecurringBill>>

        val firstError = listOf(profile, accounts, transactions, budgets, goals, bills)
            .filterIsInstance<UiState.Error>()
            .firstOrNull()
        if (firstError != null) {
            firstError
        } else if (
            profile is UiState.Success &&
            accounts is UiState.Success &&
            transactions is UiState.Success &&
            budgets is UiState.Success &&
            goals is UiState.Success &&
            bills is UiState.Success
        ) {
            UiState.Success(
                LedgerSnapshot(
                    profile = profile.data,
                    accounts = accounts.data,
                    transactions = transactions.data,
                    budgets = budgets.data,
                    goals = goals.data,
                    bills = bills.data,
                )
            )
        } else {
            UiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
    )

    fun clearMessage() {
        _statusMessage.value = null
    }

    private fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    private fun friendlyError(error: Throwable): String {
        val raw = error.message.orEmpty()
        return when {
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "Access denied while syncing. Please sign in again."
            raw.contains("Quota exceeded", ignoreCase = true) ->
                "Cloud database quota reached for today. Please try again tomorrow."
            raw.isNotBlank() -> raw
            else -> "Something went wrong. Please try again."
        }
    }

    private fun launchAction(successMessage: String? = null, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            block()
                .onSuccess { if (successMessage != null) showMessage(successMessage) }
                .onFailure { showMessage(friendlyError(it)) }
            _isBusy.value = false
        }
    }

    fun toggleHideBalances(currentHidden: Boolean) {
        launchAction {
            repository.updatePreferences(currentUserId, hideBalances = !currentHidden)
        }
    }

    fun updateCurrency(currencyCode: String) {
        launchAction("Currency updated to $currencyCode") {
            repository.updatePreferences(currentUserId, currencyCode = currencyCode)
        }
    }

    fun updateThemeMode(themeMode: String) {
        launchAction("Theme updated") {
            repository.updatePreferences(currentUserId, themeMode = themeMode)
        }
    }

    fun recordTransaction(
        sourceAccount: PlanningAccount,
        destinationAccount: PlanningAccount?,
        title: String,
        category: LedgerCategory,
        txType: EntryType,
        amountCents: Long,
        note: String,
    ) {
        val msg = when (txType) {
            EntryType.INCOME -> "Income recorded"
            EntryType.EXPENSE -> "Expense recorded"
            EntryType.TRANSFER -> "Funds moved between planning accounts"
        }
        launchAction(msg) {
            repository.recordTransaction(
                userId = currentUserId,
                sourceAccount = sourceAccount,
                destinationAccount = destinationAccount,
                title = title,
                category = category,
                txType = txType,
                amountCents = amountCents,
                note = note,
            )
        }
    }

    fun deleteTransaction(tx: LedgerTransaction, accounts: List<PlanningAccount>) {
        launchAction("Entry removed & balance adjusted") {
            repository.deleteTransaction(currentUserId, tx, accounts.associateBy { it.id })
        }
    }

    fun createAccount(
        name: String,
        accountType: AccountKind,
        initialBalanceCents: Long,
        monthlyLimitCents: Long,
        accentHex: String,
    ) {
        launchAction("Planning account added") {
            repository.createAccount(currentUserId, name, accountType, initialBalanceCents, monthlyLimitCents, accentHex)
        }
    }

    fun toggleAccountPaused(account: PlanningAccount) {
        val next = !account.paused
        launchAction(if (next) "${account.name} paused" else "${account.name} active") {
            repository.toggleAccountPaused(currentUserId, account.id, next)
        }
    }

    fun deleteAccount(account: PlanningAccount) {
        launchAction("${account.name} removed") {
            repository.deleteAccount(currentUserId, account.id)
        }
    }

    fun upsertBudget(category: LedgerCategory, limitCents: Long, existingBudgetId: String? = null) {
        launchAction("${category.label} budget saved") {
            repository.upsertBudget(currentUserId, category, limitCents, existingBudgetId)
        }
    }

    fun deleteBudget(budget: CategoryBudget) {
        launchAction("Budget removed") {
            repository.deleteBudget(currentUserId, budget.id)
        }
    }

    fun createGoal(
        name: String,
        targetCents: Long,
        savedCents: Long,
        targetDateLabel: String,
        iconKey: String,
    ) {
        launchAction("Savings goal created") {
            repository.createGoal(currentUserId, name, targetCents, savedCents, targetDateLabel, iconKey)
        }
    }

    fun contributeToGoal(goal: SavingsGoal, deltaCents: Long) {
        launchAction("Added to ${goal.name}") {
            repository.contributeToGoal(currentUserId, goal.id, deltaCents)
        }
    }

    fun deleteGoal(goal: SavingsGoal) {
        launchAction("Goal removed") {
            repository.deleteGoal(currentUserId, goal.id)
        }
    }

    fun createBill(
        name: String,
        amountCents: Long,
        dueDay: Long,
        category: LedgerCategory,
        autopayNote: String,
    ) {
        launchAction("Recurring bill added") {
            repository.createBill(currentUserId, name, amountCents, dueDay, category, autopayNote)
        }
    }

    fun toggleBillPaid(bill: RecurringBill, markPaid: Boolean, chargeAccount: PlanningAccount? = null) {
        launchAction(if (markPaid) "${bill.name} marked paid" else "${bill.name} marked unpaid") {
            repository.toggleBillPaid(currentUserId, bill, markPaid, chargeAccount)
        }
    }

    fun deleteBill(bill: RecurringBill) {
        launchAction("Bill removed") {
            repository.deleteBill(currentUserId, bill.id)
        }
    }

    fun restoreSampleData() {
        launchAction("Sample planning data restored") {
            repository.seedSampleLedger(currentUserId)
        }
    }

    fun clearAllData() {
        launchAction("All ledger entries cleared") {
            repository.clearAllLedgerData(currentUserId)
        }
    }

    private companion object {
        const val TAG = "ClearLedgerVM"
    }
}
