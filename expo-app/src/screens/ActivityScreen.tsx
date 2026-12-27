import React, { useMemo, useState } from 'react';
import {
  Alert,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  TouchableOpacity,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { SafeAreaView } from 'react-native-safe-area-context';
import { AppPalette, CATEGORY_COLORS } from '../theme/colors';
import {
  CATEGORY_LABELS,
  EntryType,
  LedgerTransaction,
  formatDayHeader,
  formatMoney,
  formatShortTime,
} from '../types/ledger';
import { useLedger } from '../context/LedgerContext';

const FILTERS: { key: 'ALL' | EntryType; label: string }[] = [
  { key: 'ALL', label: 'All' },
  { key: 'INCOME', label: 'Income' },
  { key: 'EXPENSE', label: 'Expenses' },
  { key: 'TRANSFER', label: 'Moves' },
];

export function ActivityScreen({
  palette,
  onOpenAdd,
}: {
  palette: AppPalette;
  onOpenAdd: () => void;
}) {
  const { snapshot, deleteTransaction } = useLedger();
  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState<'ALL' | EntryType>('ALL');
  const currency = snapshot.profile?.currencyCode ?? 'USD';
  const masked = snapshot.profile?.hideBalances ?? false;

  const grouped = useMemo(() => {
    const q = search.trim().toLowerCase();
    const items = snapshot.transactions.filter((tx) => {
      if (filter !== 'ALL' && tx.txType !== filter) return false;
      if (!q) return true;
      return (
        tx.title.toLowerCase().includes(q) ||
        tx.accountName.toLowerCase().includes(q) ||
        (CATEGORY_LABELS[tx.category] ?? '').toLowerCase().includes(q)
      );
    });

    const map = new Map<string, LedgerTransaction[]>();
    for (const tx of items) {
      const label = formatDayHeader(tx.entryDateEpochMs);
      if (!map.has(label)) map.set(label, []);
      map.get(label)!.push(tx);
    }
    return Array.from(map.entries());
  }, [snapshot.transactions, search, filter]);

  const confirmDelete = (tx: LedgerTransaction) => {
    Alert.alert(
      'Delete Entry?',
      `Remove "${tx.title}" and reverse its effect on the virtual account balance?`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Delete',
          style: 'destructive',
          onPress: () => deleteTransaction(tx).catch(() => {}),
        },
      ],
    );
  };

  return (
    <SafeAreaView style={[styles.safe, { backgroundColor: palette.background }]} edges={['top']}>
      <View style={styles.header}>
        <Text style={[styles.title, { color: palette.text }]}>Activity</Text>
        <TouchableOpacity
          onPress={onOpenAdd}
          style={[styles.addBtn, { backgroundColor: palette.primaryContainer }]}
        >
          <Ionicons name="add" size={18} color={palette.onPrimaryContainer} />
          <Text style={[styles.addBtnText, { color: palette.onPrimaryContainer }]}>Add Entry</Text>
        </TouchableOpacity>
      </View>

      <View style={[styles.searchBox, { backgroundColor: palette.card, borderColor: palette.outline }]}>
        <Ionicons name="search" size={18} color={palette.textMuted} />
        <TextInput
          value={search}
          onChangeText={setSearch}
          placeholder="Search entries, accounts, categories..."
          placeholderTextColor={palette.textMuted}
          style={[styles.searchInput, { color: palette.text }]}
        />
      </View>

      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chips}>
        {FILTERS.map((f) => {
          const active = filter === f.key;
          return (
            <TouchableOpacity
              key={f.key}
              onPress={() => setFilter(f.key)}
              style={[
                styles.chip,
                {
                  backgroundColor: active ? palette.primary : palette.card,
                  borderColor: active ? palette.primary : palette.outline,
                },
              ]}
            >
              <Text style={[styles.chipText, { color: active ? palette.onPrimary : palette.text }]}>
                {f.label}
              </Text>
            </TouchableOpacity>
          );
        })}
      </ScrollView>

      <ScrollView contentContainerStyle={styles.list} showsVerticalScrollIndicator={false}>
        {grouped.length === 0 ? (
          <View style={styles.empty}>
            <Ionicons name="receipt-outline" size={40} color={palette.textMuted} />
            <Text style={[styles.emptyTitle, { color: palette.text }]}>No entries match yet</Text>
            <Text style={[styles.emptyBody, { color: palette.textMuted }]}>
              Adjust your filter or tap Add Entry to record income, expenses, or internal moves.
            </Text>
          </View>
        ) : (
          grouped.map(([day, items]) => (
            <View key={day} style={styles.group}>
              <Text style={[styles.dayHeader, { color: palette.textMuted }]}>{day.toUpperCase()}</Text>
              <View style={[styles.groupCard, { backgroundColor: palette.card, borderColor: palette.outlineVariant }]}>
                {items.map((tx, idx) => {
                  const isIncome = tx.txType === 'INCOME';
                  const isTransfer = tx.txType === 'TRANSFER';
                  const color = isIncome ? palette.positive : isTransfer ? palette.text : palette.negative;
                  return (
                    <View
                      key={tx.id}
                      style={[
                        styles.row,
                        idx > 0 && { borderTopWidth: 1, borderTopColor: palette.outlineVariant },
                      ]}
                    >
                      <View style={[styles.iconBox, { backgroundColor: `${CATEGORY_COLORS[tx.category] ?? palette.primary}20` }]}>
                        <Ionicons
                          name={isIncome ? 'arrow-down' : isTransfer ? 'swap-horizontal' : 'receipt-outline'}
                          size={18}
                          color={CATEGORY_COLORS[tx.category] ?? palette.primary}
                        />
                      </View>
                      <View style={{ flex: 1 }}>
                        <Text style={[styles.txTitle, { color: palette.text }]} numberOfLines={1}>{tx.title}</Text>
                        <Text style={[styles.txMeta, { color: palette.textMuted }]} numberOfLines={1}>
                          {isTransfer && tx.toAccountName
                            ? `${tx.accountName} → ${tx.toAccountName}`
                            : `${tx.accountName} · ${CATEGORY_LABELS[tx.category] ?? tx.category}`}
                        </Text>
                        <Text style={[styles.txTime, { color: palette.textMuted }]}>
                          {formatShortTime(tx.entryDateEpochMs)}
                        </Text>
                      </View>
                      <View style={styles.rightCol}>
                        <Text style={[styles.amount, { color }]}>
                          {isTransfer
                            ? formatMoney(tx.amountCents, currency, masked)
                            : formatMoney(isIncome ? tx.amountCents : -tx.amountCents, currency, masked, isIncome)}
                        </Text>
                        <TouchableOpacity
                          onPress={() => confirmDelete(tx)}
                          style={styles.delBtn}
                          accessibilityLabel={`Delete ${tx.title}`}
                        >
                          <Ionicons name="trash-outline" size={16} color={palette.textMuted} />
                        </TouchableOpacity>
                      </View>
                    </View>
                  );
                })}
              </View>
            </View>
          ))
        )}
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe: { flex: 1 },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 20,
    paddingTop: 14,
  },
  title: { fontSize: 26, fontWeight: '700', letterSpacing: -0.4 },
  addBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    height: 44,
    paddingHorizontal: 14,
    borderRadius: 14,
  },
  addBtnText: { fontSize: 13, fontWeight: '700' },
  searchBox: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    marginHorizontal: 20,
    marginTop: 14,
    paddingHorizontal: 14,
    height: 48,
    borderRadius: 16,
    borderWidth: 1,
  },
  searchInput: { flex: 1, fontSize: 14 },
  chips: { paddingHorizontal: 20, paddingVertical: 12, gap: 8 },
  chip: {
    height: 38,
    paddingHorizontal: 16,
    borderRadius: 999,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
  chipText: { fontSize: 13, fontWeight: '600' },
  list: { paddingHorizontal: 20, paddingBottom: 40, gap: 16 },
  group: { gap: 8 },
  dayHeader: { fontSize: 11, fontWeight: '700', letterSpacing: 0.8, paddingLeft: 4 },
  groupCard: { borderRadius: 20, borderWidth: 1, paddingHorizontal: 14 },
  row: { flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 12 },
  iconBox: { width: 40, height: 40, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  txTitle: { fontSize: 14, fontWeight: '600' },
  txMeta: { fontSize: 12, marginTop: 2 },
  txTime: { fontSize: 10, marginTop: 2 },
  rightCol: { alignItems: 'flex-end', gap: 4 },
  amount: { fontSize: 14, fontWeight: '700' },
  delBtn: { padding: 6 },
  empty: { alignItems: 'center', paddingVertical: 60, gap: 10, paddingHorizontal: 24 },
  emptyTitle: { fontSize: 17, fontWeight: '700' },
  emptyBody: { fontSize: 13, textAlign: 'center', lineHeight: 19 },
});
