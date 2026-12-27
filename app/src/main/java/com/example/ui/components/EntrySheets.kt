package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AccountKind
import com.example.data.EntryType
import com.example.data.LedgerCategory
import com.example.data.PlanningAccount
import com.example.data.SavingsGoal
import com.example.data.parseAmountToCents

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(
    accounts: List<PlanningAccount>,
    initialType: EntryType = EntryType.EXPENSE,
    initialSourceId: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        source: PlanningAccount,
        dest: PlanningAccount?,
        title: String,
        category: LedgerCategory,
        type: EntryType,
        amountCents: Long,
        note: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var txType by remember { mutableStateOf(initialType) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedCategory by remember {
        mutableStateOf(
            when (initialType) {
                EntryType.INCOME -> LedgerCategory.SALARY
                EntryType.EXPENSE -> LedgerCategory.FOOD
                EntryType.TRANSFER -> LedgerCategory.TRANSFER
            }
        )
    }
    var sourceId by remember { mutableStateOf(initialSourceId ?: accounts.firstOrNull()?.id.orEmpty()) }
    var destId by remember {
        mutableStateOf(accounts.firstOrNull { it.id != sourceId }?.id.orEmpty())
    }
    var formError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = when (txType) {
                    EntryType.INCOME -> "Log Planned Income"
                    EntryType.EXPENSE -> "Log Planned Expense"
                    EntryType.TRANSFER -> "Move Virtual Funds"
                },
                style = MaterialTheme.typography.headlineMedium,
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                EntryType.entries.forEachIndexed { idx, option ->
                    SegmentedButton(
                        selected = txType == option,
                        onClick = {
                            txType = option
                            selectedCategory = when (option) {
                                EntryType.INCOME -> LedgerCategory.SALARY
                                EntryType.EXPENSE -> LedgerCategory.FOOD
                                EntryType.TRANSFER -> LedgerCategory.TRANSFER
                            }
                            if (option == EntryType.TRANSFER && destId == sourceId) {
                                destId = accounts.firstOrNull { it.id != sourceId }?.id.orEmpty()
                            }
                            formError = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = EntryType.entries.size),
                    ) {
                        Text(option.label)
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80); formError = null },
                label = { Text(if (txType == EntryType.TRANSFER) "Memo / Reason" else "Merchant or Description") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_title_input"),
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; formError = null },
                label = { Text("Amount") },
                placeholder = { Text("0.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input"),
            )

            if (accounts.isEmpty()) {
                Text(
                    text = "Create a virtual planning account first in Wallets.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Text(
                    text = if (txType == EntryType.TRANSFER) "From Account" else "Account",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    accounts.forEach { acct ->
                        FilterChip(
                            selected = sourceId == acct.id,
                            onClick = {
                                sourceId = acct.id
                                if (destId == acct.id) {
                                    destId = accounts.firstOrNull { it.id != acct.id }?.id.orEmpty()
                                }
                            },
                            label = { Text(acct.name) },
                        )
                    }
                }

                if (txType == EntryType.TRANSFER) {
                    Text("To Account", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        accounts.filter { it.id != sourceId }.forEach { acct ->
                            FilterChip(
                                selected = destId == acct.id,
                                onClick = { destId = acct.id },
                                label = { Text(acct.name) },
                            )
                        }
                    }
                }
            }

            if (txType != EntryType.TRANSFER) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                val catList = if (txType == EntryType.INCOME) LedgerCategory.incomeOptions else LedgerCategory.expenseOptions
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    catList.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(240) },
                label = { Text("Note (optional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            if (formError != null) {
                Text(
                    text = formError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val cents = parseAmountToCents(amountText)
                    val src = accounts.firstOrNull { it.id == sourceId }
                    val dst = accounts.firstOrNull { it.id == destId }
                    when {
                        src == null -> formError = "Select a planning account."
                        src.paused && txType != EntryType.INCOME -> formError = "${src.name} is paused."
                        title.isBlank() -> formError = "Enter a short title."
                        cents == null || cents <= 0L -> formError = "Enter a valid positive amount."
                        txType == EntryType.TRANSFER && (dst == null || dst.id == src.id) ->
                            formError = "Pick a different destination account."
                        else -> {
                            onSubmit(src, dst, title, selectedCategory, txType, cents, note)
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("tx_submit_button"),
            ) {
                Text(if (txType == EntryType.TRANSFER) "Move Funds" else "Save Entry")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAccountSheet(
    onDismiss: () -> Unit,
    onSubmit: (name: String, kind: AccountKind, balanceCents: Long, limitCents: Long, accentHex: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(AccountKind.CHECKING) }
    var balanceText by remember { mutableStateOf("") }
    var limitText by remember { mutableStateOf("") }
    val accents = listOf("#0B3B2E", "#157347", "#9C7628", "#3B7A8C", "#5C6FA3", "#8C5B7A")
    var selectedHex by remember { mutableStateOf(accents.first()) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("New Virtual Account", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "For personal planning only — no real bank credentials required.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(50); error = null },
                label = { Text("Account Name") },
                placeholder = { Text("e.g. Weekend Envelope") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("account_name_input"),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AccountKind.entries.forEach { option ->
                    FilterChip(
                        selected = kind == option,
                        onClick = { kind = option },
                        label = { Text(option.label) },
                    )
                }
            }
            OutlinedTextField(
                value = balanceText,
                onValueChange = { balanceText = it; error = null },
                label = { Text("Starting Planned Balance") },
                placeholder = { Text("0.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = limitText,
                onValueChange = { limitText = it },
                label = { Text("Monthly Target / Cap (optional)") },
                placeholder = { Text("1000.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                accents.forEach { hex ->
                    val col = parseHexColor(hex, MaterialTheme.colorScheme.primary)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { selectedHex = hex },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(col)
                                .then(
                                    if (selectedHex == hex) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                    else Modifier
                                )
                        )
                    }
                }
            }
            if (error != null) Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    val bal = if (balanceText.isBlank()) 0L else parseAmountToCents(balanceText)
                    val lim = if (limitText.isBlank()) 0L else (parseAmountToCents(limitText) ?: 0L)
                    when {
                        name.isBlank() -> error = "Enter a name for this account."
                        bal == null -> error = "Enter a valid starting balance."
                        else -> {
                            onSubmit(name, kind, bal, lim.coerceAtLeast(0L), selectedHex)
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_account_submit"),
            ) { Text("Create Account") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetSheet(
    initialCategory: LedgerCategory = LedgerCategory.FOOD,
    initialLimitCents: Long? = null,
    existingBudgetId: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (category: LedgerCategory, limitCents: Long, existingBudgetId: String?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(initialCategory) }
    var limitText by remember { mutableStateOf(if (initialLimitCents != null) "%.2f".format(initialLimitCents / 100.0) else "") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(if (existingBudgetId != null) "Update Budget Limit" else "Set Monthly Budget", style = MaterialTheme.typography.headlineMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LedgerCategory.expenseOptions.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { if (existingBudgetId == null) category = cat },
                        enabled = existingBudgetId == null || category == cat,
                        label = { Text(cat.label) },
                    )
                }
            }
            OutlinedTextField(
                value = limitText,
                onValueChange = { limitText = it; error = null },
                label = { Text("Monthly Spending Cap") },
                placeholder = { Text("500.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("budget_limit_input"),
            )
            if (error != null) Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    val cents = parseAmountToCents(limitText)
                    if (cents == null || cents < 100L) error = "Enter a cap of at least 1.00."
                    else {
                        onSubmit(category, cents, existingBudgetId)
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("budget_submit_button"),
            ) { Text("Save Budget") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateGoalSheet(
    onDismiss: () -> Unit,
    onSubmit: (name: String, targetCents: Long, savedCents: Long, targetDate: String, iconKey: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var savedText by remember { mutableStateOf("0") }
    var dateLabel by remember { mutableStateOf("") }
    val icons = listOf("SHIELD" to "Safety", "FLIGHT" to "Travel", "HOME" to "Home", "STAR" to "Milestone")
    var iconKey by remember { mutableStateOf("SHIELD") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("New Savings Goal", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60); error = null },
                label = { Text("Goal Name") },
                placeholder = { Text("e.g. Summer Road Trip") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("goal_name_input"),
            )
            OutlinedTextField(
                value = targetText,
                onValueChange = { targetText = it; error = null },
                label = { Text("Target Amount") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = savedText,
                onValueChange = { savedText = it },
                label = { Text("Already Set Aside") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = dateLabel,
                onValueChange = { dateLabel = it.take(40) },
                label = { Text("Target Date (optional)") },
                placeholder = { Text("e.g. Oct 2027") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                icons.forEach { (key, label) ->
                    FilterChip(
                        selected = iconKey == key,
                        onClick = { iconKey = key },
                        label = { Text(label) },
                    )
                }
            }
            if (error != null) Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    val target = parseAmountToCents(targetText)
                    val saved = if (savedText.isBlank()) 0L else (parseAmountToCents(savedText) ?: 0L)
                    when {
                        name.isBlank() -> error = "Enter a goal name."
                        target == null || target < 100L -> error = "Target must be at least 1.00."
                        else -> {
                            onSubmit(name, target, saved.coerceAtLeast(0L), dateLabel, iconKey)
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("goal_submit_button"),
            ) { Text("Create Goal") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContributeGoalSheet(
    goal: SavingsGoal,
    onDismiss: () -> Unit,
    onContribute: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Add to ${goal.name}", style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(25L, 100L, 250L).forEach { quick ->
                    FilterChip(
                        selected = amountText == quick.toString(),
                        onClick = { amountText = quick.toString(); error = null },
                        label = { Text("+$quick") },
                    )
                }
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; error = null },
                label = { Text("Amount to Add") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            if (error != null) Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    val cents = parseAmountToCents(amountText)
                    if (cents == null || cents <= 0L) error = "Enter a positive amount."
                    else {
                        onContribute(cents)
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Record Contribution") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBillSheet(
    onDismiss: () -> Unit,
    onSubmit: (name: String, amountCents: Long, dueDay: Long, category: LedgerCategory, note: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var dueDayText by remember { mutableStateOf("15") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(LedgerCategory.UTILITIES) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Add Recurring Bill", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60); error = null },
                label = { Text("Bill Name") },
                placeholder = { Text("e.g. Streaming Bundle") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("bill_name_input"),
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; error = null },
                label = { Text("Monthly Amount") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = dueDayText,
                onValueChange = { dueDayText = it.filter(Char::isDigit).take(2); error = null },
                label = { Text("Due Day of Month (1–31)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LedgerCategory.expenseOptions.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(60) },
                label = { Text("Reminder Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (error != null) Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = {
                    val cents = parseAmountToCents(amountText)
                    val due = dueDayText.toLongOrNull() ?: 0L
                    when {
                        name.isBlank() -> error = "Enter a bill name."
                        cents == null || cents <= 0L -> error = "Enter a valid positive amount."
                        due !in 1L..31L -> error = "Due day must be 1 to 31."
                        else -> {
                            onSubmit(name, cents, due, category, note)
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("bill_submit_button"),
            ) { Text("Save Bill Reminder") }
        }
    }
}
