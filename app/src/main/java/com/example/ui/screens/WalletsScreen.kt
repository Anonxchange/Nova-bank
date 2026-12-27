package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountKind
import com.example.data.CategoryBudget
import com.example.data.LedgerCategory
import com.example.data.PlanningAccount
import com.example.data.formatMoney
import com.example.ui.LedgerSnapshot
import com.example.ui.components.BudgetStatusColor
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.parseHexColor

@Composable
fun WalletsScreen(
    snapshot: LedgerSnapshot,
    currencyCode: String,
    hideBalances: Boolean,
    onCreateAccount: () -> Unit,
    onMoveFunds: () -> Unit,
    onTogglePaused: (PlanningAccount) -> Unit,
    onDeleteAccount: (PlanningAccount) -> Unit,
    onAddBudget: () -> Unit,
    onEditBudget: (CategoryBudget) -> Unit,
    onDeleteBudget: (CategoryBudget) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Wallets & Budgets",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Organize virtual planning envelopes and monthly category limits.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onCreateAccount,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wallet_new_account_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Account")
                        }
                        OutlinedButton(
                            onClick = onMoveFunds,
                            enabled = snapshot.accounts.size >= 2,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wallet_move_funds_button"),
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Move Funds")
                        }
                    }
                }
            }

            if (snapshot.accounts.isEmpty()) {
                item {
                    EmptyLedgerState(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "No virtual accounts yet",
                        body = "Add your first spending, savings, or cash envelope to start planning.",
                        actionLabel = "Create Account",
                        onAction = onCreateAccount,
                    )
                }
            } else {
                items(snapshot.accounts, key = { it.id }) { account ->
                    AccountManagementCard(
                        account = account,
                        currencyCode = currencyCode,
                        hideBalances = hideBalances,
                        onTogglePaused = { onTogglePaused(account) },
                        onDelete = { onDeleteAccount(account) },
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(
                    title = stringResource(R.string.section_monthly_budgets),
                    actionLabel = "+ Add Limit",
                    onActionClick = onAddBudget,
                )
            }

            if (snapshot.budgets.isEmpty()) {
                item {
                    EmptyLedgerState(
                        icon = Icons.Rounded.Add,
                        title = "No category budgets set",
                        body = "Set monthly spending caps to track food, housing, transit, and leisure.",
                        actionLabel = "Add Budget Limit",
                        onAction = onAddBudget,
                    )
                }
            } else {
                items(snapshot.budgets, key = { it.id }) { budget ->
                    val cat = LedgerCategory.fromCode(budget.category)
                    val spent = snapshot.spendingByCategory[cat] ?: 0L
                    BudgetProgressCard(
                        budget = budget,
                        spentCents = spent,
                        currencyCode = currencyCode,
                        hideBalances = hideBalances,
                        onEdit = { onEditBudget(budget) },
                        onDelete = { onDeleteBudget(budget) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(84.dp)) }
        }
    }
}

@Composable
private fun AccountManagementCard(
    account: PlanningAccount,
    currencyCode: String,
    hideBalances: Boolean,
    onTogglePaused: () -> Unit,
    onDelete: () -> Unit,
) {
    val accent = parseHexColor(account.accentHex, MaterialTheme.colorScheme.primary)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = account.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (account.paused) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = "PAUSED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "${AccountKind.fromCode(account.accountType).label} · PLAN •••• ${account.codeSuffix}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = formatMoney(account.balanceCents, currencyCode, hideBalances),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (account.monthlyLimitCents > 0L) {
                val ratio = (account.balanceCents.coerceAtLeast(0L).toFloat() / account.monthlyLimitCents.toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { ratio },
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                    )
                    Text(
                        text = "Target / Cap: ${formatMoney(account.monthlyLimitCents, currencyCode, hideBalances)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onTogglePaused) {
                    Icon(
                        imageVector = if (account.paused) Icons.Rounded.PlayCircleOutline else Icons.Rounded.PauseCircleOutline,
                        contentDescription = if (account.paused) "Resume account" else "Pause account",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete account",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetProgressCard(
    budget: CategoryBudget,
    spentCents: Long,
    currencyCode: String,
    hideBalances: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val category = LedgerCategory.fromCode(budget.category)
    val ratio = if (budget.limitCents > 0L) (spentCents.toFloat() / budget.limitCents.toFloat()).coerceIn(0f, 1f) else 0f
    val statusColor = BudgetStatusColor(spentCents, budget.limitCents)
    val remaining = budget.limitCents - spentCents

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(categoryColor(category).copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        tint = categoryColor(category),
                        modifier = Modifier.size(19.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (remaining >= 0L) {
                            "${formatMoney(remaining, currencyCode, hideBalances)} remaining"
                        } else {
                            "${formatMoney(-remaining, currencyCode, hideBalances)} over plan"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit budget", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete budget", tint = MaterialTheme.colorScheme.error)
                }
            }

            LinearProgressIndicator(
                progress = { ratio },
                color = statusColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxWidth().height(8.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Spent ${formatMoney(spentCents, currencyCode, hideBalances)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Limit ${formatMoney(budget.limitCents, currencyCode, hideBalances)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
