package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Currency
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class CurrencyOption(val code: String, val symbol: String, val label: String) {
    USD("USD", "$", "US Dollar"),
    EUR("EUR", "€", "Euro"),
    GBP("GBP", "£", "British Pound"),
    CAD("CAD", "CA$", "Canadian Dollar"),
    AUD("AUD", "A$", "Australian Dollar");

    companion object {
        fun fromCode(raw: String): CurrencyOption =
            entries.firstOrNull { it.code == raw } ?: USD
    }
}

enum class ThemeModeOption(val code: String, val label: String) {
    SYSTEM("SYSTEM", "System"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark");

    companion object {
        fun fromCode(raw: String): ThemeModeOption =
            entries.firstOrNull { it.code == raw } ?: SYSTEM
    }
}

enum class AccountKind(val code: String, val label: String) {
    CHECKING("CHECKING", "Everyday"),
    SAVINGS("SAVINGS", "Savings"),
    ENVELOPE("ENVELOPE", "Envelope"),
    RESERVE("RESERVE", "Reserve");

    companion object {
        fun fromCode(raw: String): AccountKind =
            entries.firstOrNull { it.code == raw } ?: CHECKING
    }
}

enum class EntryType(val code: String, val label: String) {
    INCOME("INCOME", "Income"),
    EXPENSE("EXPENSE", "Expense"),
    TRANSFER("TRANSFER", "Transfer");

    companion object {
        fun fromCode(raw: String): EntryType =
            entries.firstOrNull { it.code == raw } ?: EXPENSE
    }
}

enum class LedgerCategory(
    val code: String,
    val label: String,
    val isExpenseCategory: Boolean,
) {
    SALARY("SALARY", "Salary", false),
    FREELANCE("FREELANCE", "Freelance", false),
    HOUSING("HOUSING", "Housing", true),
    FOOD("FOOD", "Dining & Food", true),
    TRANSPORT("TRANSPORT", "Transport", true),
    UTILITIES("UTILITIES", "Utilities", true),
    ENTERTAINMENT("ENTERTAINMENT", "Leisure", true),
    HEALTH("HEALTH", "Health", true),
    SHOPPING("SHOPPING", "Shopping", true),
    TRANSFER("TRANSFER", "Transfer", false),
    OTHER("OTHER", "Other", true);

    companion object {
        val expenseOptions: List<LedgerCategory> = entries.filter { it.isExpenseCategory }
        val incomeOptions: List<LedgerCategory> = listOf(SALARY, FREELANCE, OTHER)

        fun fromCode(raw: String): LedgerCategory =
            entries.firstOrNull { it.code == raw } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Planner",
    val currencyCode: String = "USD",
    val themeMode: String = "SYSTEM",
    val hideBalances: Boolean = false,
    val sampleSeeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlanningAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val accountType: String = "CHECKING",
    val codeSuffix: String = "1001",
    val balanceCents: Long = 0L,
    val monthlyLimitCents: Long = 0L,
    val paused: Boolean = false,
    val accentHex: String = "#0B3B2E",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val accountName: String = "",
    val toAccountId: String? = null,
    val toAccountName: String? = null,
    val title: String = "",
    val category: String = "OTHER",
    val txType: String = "EXPENSE",
    val amountCents: Long = 0L,
    val note: String = "",
    val entryDateEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CategoryBudget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "FOOD",
    val limitCents: Long = 10000L,
    val monthKey: String = currentMonthKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavingsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val targetCents: Long = 100000L,
    val savedCents: Long = 0L,
    val targetDateLabel: String = "",
    val iconKey: String = "SHIELD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RecurringBill(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val amountCents: Long = 0L,
    val dueDay: Long = 1L,
    val category: String = "UTILITIES",
    val paidMonthKey: String = "",
    val autopayNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

fun currentMonthKey(epochMs: Long = System.currentTimeMillis()): String {
    val formatter = SimpleDateFormat("yyyy-MM", Locale.US)
    return formatter.format(Date(epochMs))
}

fun formatMoney(
    cents: Long,
    currencyCode: String = "USD",
    masked: Boolean = false,
    showPlus: Boolean = false,
): String {
    if (masked) return "••••••"
    val format = NumberFormat.getCurrencyInstance(Locale.US)
    runCatching { format.currency = Currency.getInstance(currencyCode) }
    val value = abs(cents) / 100.0
    val formatted = format.format(value)
    return when {
        cents < 0 -> "-$formatted"
        showPlus && cents > 0 -> "+$formatted"
        else -> formatted
    }
}

fun parseAmountToCents(raw: String): Long? {
    val cleaned = raw.trim().replace(",", "").replace("$", "").replace("€", "").replace("£", "")
    if (cleaned.isEmpty()) return null
    val parsed = cleaned.toDoubleOrNull() ?: return null
    if (!parsed.isFinite()) return null
    return Math.round(parsed * 100.0)
}

fun formatDayHeader(epochMs: Long): String {
    val target = Calendar.getInstance().apply { timeInMillis = epochMs }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return when {
        sameDay(target, today) -> "Today"
        sameDay(target, yesterday) -> "Yesterday"
        else -> SimpleDateFormat("EEE, MMM d", Locale.US).format(Date(epochMs))
    }
}

fun formatShortTime(epochMs: Long): String =
    SimpleDateFormat("MMM d · h:mm a", Locale.US).format(Date(epochMs))

private fun sameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
