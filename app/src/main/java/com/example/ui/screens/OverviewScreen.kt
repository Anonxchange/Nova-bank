package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AccountKind
import com.example.data.EntryType
import com.example.data.LedgerTransaction
import com.example.data.PlanningAccount
import com.example.data.formatMoney
import com.example.ui.LedgerSnapshot
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpendingDonutChart
import com.example.ui.components.TransactionRow
import com.example.ui.components.categoryColor
import com.example.ui.components.parseHexColor
import com.example.ui.theme.GoldAccentSoft
import com.example.ui.theme.MintInkOnHero
import com.example.ui.theme.MutedMintOnHero

@Composable
fun OverviewScreen(
    snapshot: LedgerSnapshot,
    userName: String,
    currencyCode: String,
    hideBalances: Boolean,
    onToggleHideBalances: () -> Unit,
    onOpenAddEntry: (EntryType, String?) -> Unit,
    onOpenNewGoal: () -> Unit,
    onOpenAddBill: () -> Unit,
    onOpenActivityTab: () -> Unit,
    onOpenWalletsTab: () -> Unit,
    onTransactionClick: (LedgerTransaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstName = remember(userName) {
        userName.trim().split(" ").firstOrNull().takeUnless { it.isNullOrBlank() } ?: "Planner"
    }
    val topCategories = remember(snapshot.spendingByCategory) {
        snapshot.spendingByCategory.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }
    }
    val cardTexturePreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_card_texture_1798366875670)
    } else null

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Top Greeting Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome back, $firstName",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Your monthly cashflow plan at a glance",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = stringResource(R.string.badge_planning_ledger),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Hero Balance Card with full-bleed emerald silk texture
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF0A2E24)),
                ) {
                    AsyncImage(
                        model = R.drawable.img_card_texture_1798366875670,
                        contentDescription = null,
                        placeholder = cardTexturePreview,
                        error = cardTexturePreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xD807261E),
                                        Color(0xB80D3A2F),
                                        Color(0xD0061B15),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = "TOTAL PLANNED BALANCE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldAccentSoft,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = formatMoney(snapshot.totalBalanceCents, currencyCode, hideBalances),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MintInkOnHero,
                                )
                            }
                            IconButton(
                                onClick = onToggleHideBalances,
                                modifier = Modifier.testTag("toggle_balance_visibility"),
                            ) {
                                Icon(
                                    imageVector = if (hideBalances) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (hideBalances) "Show balances" else "Hide balances",
                                    tint = MintInkOnHero,
                                )
                            }
                        }

                        // Income vs Spending Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HeroMetricPill(
                                label = "This month in",
                                amount = formatMoney(snapshot.monthlyIncomeCents, currencyCode, hideBalances, showPlus = true),
                                icon = Icons.Rounded.ArrowDownward,
                                tint = Color(0xFF7DE2B8),
                                modifier = Modifier.weight(1f),
                            )
                            HeroMetricPill(
                                label = "This month out",
                                amount = formatMoney(-snapshot.monthlyExpenseCents, currencyCode, hideBalances),
                                icon = Icons.Rounded.ArrowUpward,
                                tint = Color(0xFFF6B2A8),
                                modifier = Modifier.weight(1f),
                            )
                        }

                        // Quick Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            QuickActionPill(
                                icon = Icons.Rounded.Add,
                                label = "Add",
                                testTag = "quick_add_entry",
                                onClick = { onOpenAddEntry(EntryType.EXPENSE, null) },
                            )
                            QuickActionPill(
                                icon = Icons.Rounded.SwapHoriz,
                                label = "Move",
                                testTag = "quick_move_funds",
                                onClick = { onOpenAddEntry(EntryType.TRANSFER, null) },
                            )
                            QuickActionPill(
                                icon = Icons.Rounded.Savings,
                                label = "Goal",
                                testTag = "quick_new_goal",
                                onClick = onOpenNewGoal,
                            )
                            QuickActionPill(
                                icon = Icons.Rounded.EventRepeat,
                                label = "Bill",
                                testTag = "quick_add_bill",
                                onClick = onOpenAddBill,
                            )
                        }
                    }
                }
            }

            // Virtual Planning Accounts Horizontal Carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.section_virtual_accounts),
                        actionLabel = "Manage",
                        onActionClick = onOpenWalletsTab,
                    )
                    if (snapshot.accounts.isEmpty()) {
                        EmptyLedgerState(
                            icon = Icons.Rounded.Add,
                            title = "No planning accounts yet",
                            body = "Head to Wallets to add a virtual spending account or reserve envelope.",
                            actionLabel = "Open Wallets",
                            onAction = onOpenWalletsTab,
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(snapshot.accounts, key = { it.id }) { account ->
                                CompactAccountCard(
                                    account = account,
                                    currencyCode = currencyCode,
                                    hideBalances = hideBalances,
                                    onClick = { onOpenAddEntry(EntryType.EXPENSE, account.id) },
                                )
                            }
                        }
                    }
                }
            }

            // Spending Pulse Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.section_spending_pulse),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            SpendingDonutChart(
                                breakdown = topCategories,
                                totalCents = snapshot.monthlyExpenseCents,
                                currencyCode = currencyCode,
                                hideBalances = hideBalances,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (topCategories.isEmpty()) {
                                    Text(
                                        text = "No expenses logged this month yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    topCategories.forEach { (cat, amount) ->
                                        val share = if (snapshot.monthlyExpenseCents > 0L) {
                                            ((amount * 100) / snapshot.monthlyExpenseCents).toInt()
                                        } else 0
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(categoryColor(cat))
                                            )
                                            Text(
                                                text = cat.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "$share%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Activity Preview
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.section_recent_activity),
                        actionLabel = "See All",
                        onActionClick = onOpenActivityTab,
                    )
                    if (snapshot.transactions.isEmpty()) {
                        EmptyLedgerState(
                            icon = Icons.Rounded.ReceiptLong,
                            title = stringResource(R.string.empty_transactions_title),
                            body = stringResource(R.string.empty_transactions_body),
                            actionLabel = stringResource(R.string.action_add_entry),
                            onAction = { onOpenAddEntry(EntryType.EXPENSE, null) },
                        )
                    } else {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(24.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                snapshot.transactions.take(5).forEachIndexed { idx, tx ->
                                    TransactionRow(
                                        tx = tx,
                                        currencyCode = currencyCode,
                                        hideBalances = hideBalances,
                                        onClick = { onTransactionClick(tx) },
                                    )
                                    if (idx < minOf(snapshot.transactions.size, 5) - 1) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    amount: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MutedMintOnHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MintInkOnHero,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MintInkOnHero.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MintInkOnHero,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MintInkOnHero,
        )
    }
}

@Composable
private fun CompactAccountCard(
    account: PlanningAccount,
    currencyCode: String,
    hideBalances: Boolean,
    onClick: () -> Unit,
) {
    val accent = parseHexColor(account.accentHex, MaterialTheme.colorScheme.primary)
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        modifier = Modifier.width(184.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                if (account.paused) {
                    Icon(
                        imageVector = Icons.Rounded.PauseCircleOutline,
                        contentDescription = "Paused",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text(
                        text = "PLAN ${account.codeSuffix}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = AccountKind.fromCode(account.accountType).label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = formatMoney(account.balanceCents, currencyCode, hideBalances),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
