import React, { useMemo } from 'react';
import { ScrollView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { SafeAreaView } from 'react-native-safe-area-context';
import { AppPalette, CATEGORY_COLORS } from '../theme/colors';
import {
  CATEGORY_LABELS,
  EntryType,
  accountKindLabel,
  formatMoney,
  formatShortTime,
} from '../types/ledger';
import { useLedger } from '../context/LedgerContext';
import { SpendingDonut } from '../components/SpendingDonut';

interface Props {
  palette: AppPalette;
  userName: string;
  onOpenEntry: (type: EntryType) => void;
  onOpenGoal: () => void;
  onOpenBill: () => void;
  onOpenActivity: () => void;
  onOpenWallets: () => void;
}

export function OverviewScreen({
  palette,
  userName,
  onOpenEntry,
  onOpenGoal,
  onOpenBill,
  onOpenActivity,
  onOpenWallets,
}: Props) {
  const { snapshot, toggleHideBalances } = useLedger();
  const currency = snapshot.profile?.currencyCode ?? 'USD';
  const masked = snapshot.profile?.hideBalances ?? false;
  const firstName = userName.trim().split(' ')[0] || 'Planner';

  const topCategories = useMemo(
    () =>
      Object.entries(snapshot.spendingByCategory)
        .sort((a, b) => b[1] - a[1])
        .slice(0, 5),
    [snapshot.spendingByCategory],
  );

  return (
    <SafeAreaView style={[styles.safe, { backgroundColor: palette.background }]} edges={['top']}>
      <ScrollView contentContainerStyle={styles.content} showsVerticalScrollIndicator={false}>
        {/* Header */}
        <View style={styles.headerRow}>
          <View style={{ flex: 1 }}>
            <Text style={[styles.greeting, { color: palette.text }]} numberOfLines={1}>
              Welcome back, {firstName}
            </Text>
            <Text style={[styles.subtitle, { color: palette.textMuted }]}>
              Your monthly cashflow plan at a glance
            </Text>
          </View>
          <View style={[styles.pillBadge, { backgroundColor: palette.primaryContainer }]}>
            <Text style={[styles.pillBadgeText, { color: palette.onPrimaryContainer }]}>
              Planning
            </Text>
          </View>
        </View>

        {/* Emerald Hero Balance Card */}
        <LinearGradient
          colors={['#07261E', '#0D3A2F', '#061B15']}
          start={{ x: 0, y: 0 }}
          end={{ x: 1, y: 1 }}
          style={styles.heroCard}
        >
          <View style={styles.heroTop}>
            <View style={{ flex: 1 }}>
              <Text style={styles.heroEyebrow}>TOTAL PLANNED BALANCE</Text>
              <Text style={styles.heroBalance} adjustsFontSizeToFit numberOfLines={1}>
                {formatMoney(snapshot.totalBalanceCents, currency, masked)}
              </Text>
            </View>
            <TouchableOpacity
              onPress={toggleHideBalances}
              style={styles.eyeBtn}
              accessibilityLabel={masked ? 'Show balances' : 'Hide balances'}
            >
              <Ionicons
                name={masked ? 'eye-outline' : 'eye-off-outline'}
                size={22}
                color="#E8F7F1"
              />
            </TouchableOpacity>
          </View>

          <View style={styles.metricsRow}>
            <View style={styles.metricPill}>
              <Ionicons name="arrow-down" size={16} color="#7DE2B8" />
              <View style={{ flex: 1 }}>
                <Text style={styles.metricLabel}>This month in</Text>
                <Text style={[styles.metricValue, { color: '#7DE2B8' }]} numberOfLines={1}>
                  {formatMoney(snapshot.monthlyIncomeCents, currency, masked, true)}
                </Text>
              </View>
            </View>
            <View style={styles.metricPill}>
              <Ionicons name="arrow-up" size={16} color="#F6B2A8" />
              <View style={{ flex: 1 }}>
                <Text style={styles.metricLabel}>This month out</Text>
                <Text style={[styles.metricValue, { color: '#F6B2A8' }]} numberOfLines={1}>
                  {formatMoney(-snapshot.monthlyExpenseCents, currency, masked)}
                </Text>
              </View>
            </View>
          </View>

          <View style={styles.quickRow}>
            <QuickAction icon="add" label="Add" onPress={() => onOpenEntry('EXPENSE')} />
            <QuickAction icon="swap-horizontal" label="Move" onPress={() => onOpenEntry('TRANSFER')} />
            <QuickAction icon="flag-outline" label="Goal" onPress={onOpenGoal} />
            <QuickAction icon="calendar-outline" label="Bill" onPress={onOpenBill} />
          </View>
        </LinearGradient>

        {/* Virtual Wallets Strip */}
        <SectionHeader
          title="Virtual Accounts"
          action="Manage"
          onAction={onOpenWallets}
          palette={palette}
        />
        {snapshot.accounts.length === 0 ? (
          <View style={[styles.card, { backgroundColor: palette.card, borderColor: palette.outlineVariant }]}>
            <Text style={{ color: palette.textMuted, fontSize: 13 }}>
              No virtual accounts yet. Open Wallets to create your first envelope.
            </Text>
          </View>
        ) : (
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={styles.walletsStrip}
          >
            {snapshot.accounts.map((acc) => (
              <TouchableOpacity
                key={acc.id}
                onPress={onOpenWallets}
                activeOpacity={0.85}
                style={[styles.walletTile, { backgroundColor: acc.accentHex || '#0B3B2E' }]}
              >
                <View style={styles.walletTop}>
                  <Text style={styles.walletKind}>{accountKindLabel(acc.accountType).toUpperCase()}</Text>
                  {acc.paused && <Ionicons name="pause-circle" size={16} color="#E8C97E" />}
                </View>
                <Text style={styles.walletName} numberOfLines={1}>{acc.name}</Text>
                <Text style={styles.walletBalance} numberOfLines={1}>
                  {formatMoney(acc.balanceCents, currency, masked)}
                </Text>
                <Text style={styles.walletSuffix}>•••• {acc.codeSuffix}</Text>
              </TouchableOpacity>
            ))}
          </ScrollView>
        )}

        {/* Spending Pulse Donut */}
        <SectionHeader title="Spending Pulse" palette={palette} />
        <View style={[styles.card, styles.donutRow, { backgroundColor: palette.card, borderColor: palette.outlineVariant }]}>
          <SpendingDonut
            items={topCategories}
            totalCents={snapshot.monthlyExpenseCents}
            currencyCode={currency}
            hideBalances={masked}
            palette={palette}
          />
          <View style={styles.legend}>
            {topCategories.length === 0 ? (
              <Text style={{ color: palette.textMuted, fontSize: 13 }}>
                Log an expense to see your category breakdown.
              </Text>
            ) : (
              topCategories.map(([cat, amount]) => (
                <View key={cat} style={styles.legendRow}>
                  <View style={[styles.legendDot, { backgroundColor: CATEGORY_COLORS[cat] ?? palette.primary }]} />
                  <Text style={[styles.legendLabel, { color: palette.text }]} numberOfLines={1}>
                    {CATEGORY_LABELS[cat] ?? cat}
                  </Text>
                  <Text style={[styles.legendValue, { color: palette.textMuted }]}>
                    {formatMoney(amount, currency, masked)}
                  </Text>
                </View>
              ))
            )}
          </View>
        </View>

        {/* Recent Activity */}
        <SectionHeader
          title="Recent Activity"
          action="See all"
          onAction={onOpenActivity}
          palette={palette}
        />
        <View style={[styles.card, { backgroundColor: palette.card, borderColor: palette.outlineVariant, paddingVertical: 6 }]}>
          {snapshot.transactions.length === 0 ? (
            <Text style={{ color: palette.textMuted, fontSize: 13, paddingVertical: 14 }}>
              No entries yet. Tap Add above to record your first entry.
            </Text>
          ) : (
            snapshot.transactions.slice(0, 5).map((tx, idx) => {
              const isIncome = tx.txType === 'INCOME';
              const isTransfer = tx.txType === 'TRANSFER';
              const amountText = isTransfer
                ? formatMoney(tx.amountCents, currency, masked)
                : formatMoney(isIncome ? tx.amountCents : -tx.amountCents, currency, masked, isIncome);
              const amountColor = isIncome
                ? palette.positive
                : isTransfer
                ? palette.text
                : palette.negative;

              return (
                <View
                  key={tx.id}
                  style={[
                    styles.txRow,
                    idx > 0 && { borderTopWidth: 1, borderTopColor: palette.outlineVariant },
                  ]}
                >
                  <View style={[styles.txIcon, { backgroundColor: `${CATEGORY_COLORS[tx.category] ?? palette.primary}20` }]}>
                    <Ionicons
                      name={isIncome ? 'arrow-down' : isTransfer ? 'swap-horizontal' : 'receipt-outline'}
                      size={18}
                      color={CATEGORY_COLORS[tx.category] ?? palette.primary}
                    />
                  </View>
                  <View style={{ flex: 1 }}>
                    <Text style={[styles.txTitle, { color: palette.text }]} numberOfLines={1}>{tx.title}</Text>
                    <Text style={[styles.txMeta, { color: palette.textMuted }]} numberOfLines={1}>
                      {tx.accountName} · {formatShortTime(tx.entryDateEpochMs)}
                    </Text>
                  </View>
                  <Text style={[styles.txAmount, { color: amountColor }]}>{amountText}</Text>
                </View>
              );
            })
          )}
        </View>
      </ScrollView>
    </SafeAreaView>
  );
}

function QuickAction({
  icon,
  label,
  onPress,
}: {
  icon: keyof typeof Ionicons.glyphMap;
  label: string;
  onPress: () => void;
}) {
  return (
    <TouchableOpacity onPress={onPress} style={styles.quickBtn} activeOpacity={0.8}>
      <View style={styles.quickCircle}>
        <Ionicons name={icon} size={20} color="#E8F7F1" />
      </View>
      <Text style={styles.quickLabel}>{label}</Text>
    </TouchableOpacity>
  );
}

function SectionHeader({
  title,
  action,
  onAction,
  palette,
}: {
  title: string;
  action?: string;
  onAction?: () => void;
  palette: AppPalette;
}) {
  return (
    <View style={styles.sectionHeader}>
      <Text style={[styles.sectionTitle, { color: palette.text }]}>{title}</Text>
      {action && onAction ? (
        <TouchableOpacity onPress={onAction} hitSlop={{ top: 10, bottom: 10, left: 10, right: 10 }}>
          <Text style={[styles.sectionAction, { color: palette.primary }]}>{action}</Text>
        </TouchableOpacity>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  safe: { flex: 1 },
  content: { padding: 20, gap: 18, paddingBottom: 40 },
  headerRow: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  greeting: { fontSize: 22, fontWeight: '700', letterSpacing: -0.4 },
  subtitle: { fontSize: 13, marginTop: 2 },
  pillBadge: { borderRadius: 999, paddingHorizontal: 12, paddingVertical: 6 },
  pillBadgeText: { fontSize: 11, fontWeight: '700' },
  heroCard: { borderRadius: 28, padding: 22, gap: 18 },
  heroTop: { flexDirection: 'row', alignItems: 'flex-start', justifyContent: 'space-between' },
  heroEyebrow: { color: '#E8C97E', fontSize: 10, fontWeight: '700', letterSpacing: 1 },
  heroBalance: { color: '#E8F7F1', fontSize: 34, fontWeight: '800', marginTop: 6, letterSpacing: -0.8 },
  eyeBtn: { width: 48, height: 48, borderRadius: 24, alignItems: 'center', justifyContent: 'center' },
  metricsRow: { flexDirection: 'row', gap: 10 },
  metricPill: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    padding: 12,
    borderRadius: 16,
    backgroundColor: 'rgba(255,255,255,0.09)',
  },
  metricLabel: { color: '#B2D1C6', fontSize: 11 },
  metricValue: { fontSize: 14, fontWeight: '700', marginTop: 2 },
  quickRow: { flexDirection: 'row', justifyContent: 'space-between', marginTop: 4 },
  quickBtn: { alignItems: 'center', gap: 6, minWidth: 56 },
  quickCircle: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: 'rgba(255,255,255,0.14)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.18)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  quickLabel: { color: '#E8F7F1', fontSize: 12, fontWeight: '600' },
  sectionHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginTop: 4 },
  sectionTitle: { fontSize: 17, fontWeight: '700' },
  sectionAction: { fontSize: 13, fontWeight: '600' },
  walletsStrip: { gap: 12 },
  walletTile: { width: 172, borderRadius: 22, padding: 16, gap: 6 },
  walletTop: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  walletKind: { color: '#E8C97E', fontSize: 10, fontWeight: '700', letterSpacing: 0.8 },
  walletName: { color: '#E8F7F1', fontSize: 15, fontWeight: '700', marginTop: 4 },
  walletBalance: { color: '#FFFFFF', fontSize: 20, fontWeight: '800', marginTop: 2 },
  walletSuffix: { color: 'rgba(232,247,241,0.72)', fontSize: 11, marginTop: 4 },
  card: { borderRadius: 22, borderWidth: 1, padding: 16 },
  donutRow: { flexDirection: 'row', alignItems: 'center', gap: 16 },
  legend: { flex: 1, gap: 8 },
  legendRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  legendDot: { width: 8, height: 8, borderRadius: 4 },
  legendLabel: { flex: 1, fontSize: 12, fontWeight: '600' },
  legendValue: { fontSize: 12, fontWeight: '600' },
  txRow: { flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 12 },
  txIcon: { width: 40, height: 40, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  txTitle: { fontSize: 14, fontWeight: '600' },
  txMeta: { fontSize: 11, marginTop: 2 },
  txAmount: { fontSize: 14, fontWeight: '700' },
});
