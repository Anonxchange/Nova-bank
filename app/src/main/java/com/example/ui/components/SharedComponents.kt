package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.EntryType
import com.example.data.LedgerCategory
import com.example.data.LedgerTransaction
import com.example.data.formatMoney
import com.example.data.formatShortTime
import com.example.ui.theme.CategoryPalette
import com.example.ui.theme.NegativeTerracotta
import com.example.ui.theme.PositiveEmerald

fun categoryIcon(category: LedgerCategory): ImageVector = when (category) {
    LedgerCategory.SALARY -> Icons.Rounded.Payments
    LedgerCategory.FREELANCE -> Icons.Rounded.LaptopMac
    LedgerCategory.HOUSING -> Icons.Rounded.Home
    LedgerCategory.FOOD -> Icons.Rounded.LocalCafe
    LedgerCategory.TRANSPORT -> Icons.Rounded.DirectionsCar
    LedgerCategory.UTILITIES -> Icons.Rounded.Bolt
    LedgerCategory.ENTERTAINMENT -> Icons.Rounded.Movie
    LedgerCategory.HEALTH -> Icons.Rounded.Favorite
    LedgerCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    LedgerCategory.TRANSFER -> Icons.Rounded.SwapHoriz
    LedgerCategory.OTHER -> Icons.Rounded.ReceiptLong
}

fun categoryColor(category: LedgerCategory): Color = when (category) {
    LedgerCategory.SALARY -> PositiveEmerald
    LedgerCategory.FREELANCE -> Color(0xFF287C6A)
    LedgerCategory.HOUSING -> CategoryPalette[0]
    LedgerCategory.FOOD -> CategoryPalette[1]
    LedgerCategory.TRANSPORT -> CategoryPalette[2]
    LedgerCategory.UTILITIES -> CategoryPalette[3]
    LedgerCategory.ENTERTAINMENT -> CategoryPalette[4]
    LedgerCategory.HEALTH -> CategoryPalette[5]
    LedgerCategory.SHOPPING -> CategoryPalette[6]
    LedgerCategory.TRANSFER -> Color(0xFF3E6357)
    LedgerCategory.OTHER -> CategoryPalette[7]
}

fun goalIcon(iconKey: String): ImageVector = when (iconKey.uppercase()) {
    "SHIELD" -> Icons.Rounded.Shield
    "FLIGHT" -> Icons.Rounded.Flight
    "HOME" -> Icons.Rounded.Home
    "STAR" -> Icons.Rounded.Star
    else -> Icons.Rounded.AccountBalanceWallet
}

fun parseHexColor(hex: String, fallback: Color): Color = runCatching {
    val clean = hex.removePrefix("#")
    Color(android.graphics.Color.parseColor("#$clean"))
}.getOrDefault(fallback)

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (actionLabel != null && onActionClick != null) {
            Surface(
                onClick = onActionClick,
                color = Color.Transparent,
                shape = RoundedCornerShape(10.dp),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionRow(
    tx: LedgerTransaction,
    currencyCode: String,
    hideBalances: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val type = EntryType.fromCode(tx.txType)
    val category = LedgerCategory.fromCode(tx.category)
    val tint = categoryColor(category)
    val signedAmount = when (type) {
        EntryType.INCOME -> tx.amountCents
        EntryType.EXPENSE -> -tx.amountCents
        EntryType.TRANSFER -> tx.amountCents
    }
    val amountColor = when (type) {
        EntryType.INCOME -> PositiveEmerald
        EntryType.EXPENSE -> MaterialTheme.colorScheme.onSurface
        EntryType.TRANSFER -> MaterialTheme.colorScheme.primary
    }
    val amountText = when (type) {
        EntryType.TRANSFER -> formatMoney(tx.amountCents, currencyCode, hideBalances)
        else -> formatMoney(signedAmount, currencyCode, hideBalances, showPlus = true)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = category.label,
                tint = tint,
                modifier = Modifier.size(21.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = if (type == EntryType.TRANSFER && !tx.toAccountName.isNullOrBlank()) {
                "${tx.accountName} → ${tx.toAccountName}"
            } else {
                "${category.label} · ${tx.accountName}"
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleMedium,
                color = amountColor,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = formatShortTime(tx.entryDateEpochMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SpendingDonutChart(
    breakdown: List<Pair<LedgerCategory, Long>>,
    totalCents: Long,
    currencyCode: String,
    hideBalances: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeWidth = 18.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
            val topLeft = Offset(inset, inset)
            if (totalCents <= 0L || breakdown.isEmpty()) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            } else {
                var startAngle = -90f
                val gap = if (breakdown.size > 1) 3.5f else 0f
                breakdown.forEach { (cat, value) ->
                    val fraction = (value.toFloat() / totalCents.toFloat()).coerceIn(0f, 1f)
                    val sweep = (fraction * 360f - gap).coerceAtLeast(2f)
                    drawArc(
                        color = categoryColor(cat),
                        startAngle = startAngle + gap / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    startAngle += fraction * 360f
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "SPENT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatMoney(totalCents, currencyCode, hideBalances),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun CircularGoalRing(
    progress: Float,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 58.dp,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = 5.5.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = (progress.coerceIn(0f, 1f)) * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun EmptyLedgerState(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    onClick = onAction,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetStatusColor(spent: Long, limit: Long): Color = when {
    limit <= 0L -> MaterialTheme.colorScheme.primary
    spent > limit -> NegativeTerracotta
    spent >= (limit * 0.85f).toLong() -> Color(0xFFB57614)
    else -> PositiveEmerald
}
