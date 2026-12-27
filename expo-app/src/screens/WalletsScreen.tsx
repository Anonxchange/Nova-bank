import React from 'react';
import { Alert, ScrollView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { SafeAreaView } from 'react-native-safe-area-context';
import { AppPalette, CATEGORY_COLORS } from '../theme/colors';
import { CATEGORY_LABELS, accountKindLabel, formatMoney } from '../types/ledger';
import { useLedger } from '../context/LedgerContext';

export function WalletsScreen({
  palette,
  onOpenNewAccount,
  onOpenNewBudget,
}: {
  palette: AppPalette;
  onOpenNewAccount: () => void;
  onOpenNewBudget: () => void;
}) {
  const { snapshot, toggleAccountPaused, deleteAccount, deleteBudget } = useLedger();
  const currency = snapshot.profile?.currencyCode ?? 'USD';
  const masked = snapshot.profile?.hideBalances ?? false;

  return (
    <SafeAreaView style={[styles.safe, { backgroundColor: palette.background }]} edges={['top']}>
      <ScrollView contentContainerStyle={styles.content} showsVerticalScrollIndicator={false}>
        <View style={styles.header}>
          <View style={{ flex: 1 }}>
            <Text style={[styles.title, { color: palette.text }]}>Wallets</Text>
            <Text style={[styles.sub, { color: palette.textMuted }]}>
              Virtual accounts & monthly category caps
            </Text>
          </View>
          <TouchableOpacity
            onPress={onOpenNewAccount}
            style={[styles.btn, { backgroundColor: palette.primaryContainer }]}
          >
            <Ionicons name="add" size={18} color={palette.onPrimaryContainer} />
            <Text style={[styles.btnText, { color: palette.onPrimaryContainer }]}>Account</Text>
          </TouchableOpacity>
        </View>

        {snapshot.accounts.map((acc) => (
          <View
            key={acc.id}
            style={[styles.accountCard, { backgroundColor: palette.card, borderColor: palette.outlineVariant }]}
          >
            <View style={styles.accTop}>
              <View style={[styles.swatch, { backgroundColor: acc.accentHex || '#0B3B2E' }]}>
                <Ionicons name="wallet" size={20} color="#E8F7F1" />
              </View>
              <View style={{ flex: 1 }}>
                <Text style={[styles.accName, { color: palette.text }]}>{acc.name}</Text>
                <Text style={[styles.accMeta, { color: palette.textMuted }]}>
                  {accountKindLabel(acc.accountType)} · •••• {acc.codeSuffix}
                  {acc.paused ? ' · Paused' : ''}
                </Text>
              </View>
              <Text style={[styles.accBal, { color: palette.text }]}>
                {formatMoney(acc.balanceCents, currency, masked)}
              </Text>
            </View>
            <View style={styles.accActions}>
              <TouchableOpacity
                onPress={() => toggleAccountPaused(acc.id, !acc.paused)}
                style={[styles.actionChip, { backgroundColor: palette.surfaceVariant }]}
              >
                <Ionicons
                  name={acc.paused ? 'play-outline' : 'pause-outline'}
                  size={15}
                  color={palette.text}
                />
                <Text style={[styles.actionText, { color: palette.text }]}>
                  {acc.paused ? 'Resume' : 'Pause'}
                </Text>
              </TouchableOpacity>
              <TouchableOpacity
                onPress={() =>
                  Alert.alert('Delete Account?', `Remove "${acc.name}"?`, [
                    { text: 'Cancel', style: 'cancel' },
                    { text: 'Delete', style: 'destructive', onPress: () => deleteAccount(acc.id) },
                  ])
                }
                style={[styles.actionChip, { backgroundColor: palette.negativeContainer }]}
              >
                <Ionicons name="trash-outline" size={15} color={palette.negative} />
                <Text style={[styles.actionText, { color: palette.negative }]}>Delete</Text>
              </TouchableOpacity>
            </View>
          </View>
        ))}

        {/* Monthly Budgets */}
        <View style={[styles.header, { marginTop: 12 }]}>
          <Text style={[styles.sectionTitle, { color: palette.text }]}>Monthly Budgets</Text>
          <TouchableOpacity onPress={onOpenNewBudget}>
            <Text style={{ color: palette.primary, fontWeight: '700', fontSize: 13 }}>+ Set Budget</Text>
          </TouchableOpacity>
        </View>

        {snapshot.budgets.length === 0 ? (
          <View style={[styles.accountCard, { backgroundColor: palette.card, borderColor: palette.outlineVariant }]}>
            <Text style={{ color: palette.textMuted, fontSize: 13 }}>
              No monthly budgets yet. Tap + Set Budget to add a spending target.
            </Text>
          </View>
        ) : (
          snapshot.budgets.map((b) => {
            const spent = snapshot.spendingByCategory[b.category] ?? 0;
            const ratio = b.limitCents > 0 ? Math.min(1, spent / b.limitCents) : 0;
            const over = spent > b.limitCents;
            return (
              <View
                key={b.id}
                style={[styles.accountCard, { backgroundColor: palette.card, borderColor: palette.outlineVariant }]}
              >
                <View style={styles.budgetTop}>
                  <View style={[styles.catDot, { backgroundColor: CATEGORY_COLORS[b.category] ?? palette.primary }]} />
                  <Text style={[styles.accName, { color: palette.text, flex: 1 }]}>
                    {CATEGORY_LABELS[b.category] ?? b.category}
                  </Text>
                  <TouchableOpacity
                    onPress={() => deleteBudget(b.id)}
                    hitSlop={{ top: 10, bottom: 10, left: 10, right: 10 }}
                  >
                    <Ionicons name="trash-outline" size={16} color={palette.textMuted} />
                  </TouchableOpacity>
                </View>
                <View style={[styles.track, { backgroundColor: palette.outlineVariant }]}>
                  <View
                    style={[
                      styles.fill,
                      {
                        width: `${ratio * 100}%`,
                        backgroundColor: over ? palette.negative : CATEGORY_COLORS[b.category] ?? palette.primary,
                      },
                    ]}
                  />
                </View>
                <Text style={[styles.budgetSub, { color: over ? palette.negative : palette.textMuted }]}>
                  {formatMoney(spent, currency, masked)} spent of {formatMoney(b.limitCents, currency, masked)}
                </Text>
              </View>
            );
          })
        )}
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe: { flex: 1 },
  content: { padding: 20, gap: 14, paddingBottom: 40 },
  header: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12 },
  title: { fontSize: 26, fontWeight: '700', letterSpacing: -0.4 },
  sub: { fontSize: 13, marginTop: 2 },
  btn: { flexDirection: 'row', alignItems: 'center', gap: 6, height: 44, paddingHorizontal: 14, borderRadius: 14 },
  btnText: { fontSize: 13, fontWeight: '700' },
  sectionTitle: { fontSize: 18, fontWeight: '700' },
  accountCard: { borderRadius: 20, borderWidth: 1, padding: 16, gap: 12 },
  accTop: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  swatch: { width: 44, height: 44, borderRadius: 14, alignItems: 'center', justifyContent: 'center' },
  accName: { fontSize: 15, fontWeight: '700' },
  accMeta: { fontSize: 12, marginTop: 2 },
  accBal: { fontSize: 16, fontWeight: '800' },
  accActions: { flexDirection: 'row', gap: 10 },
  actionChip: { flexDirection: 'row', alignItems: 'center', gap: 6, paddingVertical: 8, paddingHorizontal: 14, borderRadius: 12 },
  actionText: { fontSize: 12, fontWeight: '600' },
  budgetTop: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  catDot: { width: 10, height: 10, borderRadius: 5 },
  track: { height: 8, borderRadius: 4, overflow: 'hidden' },
  fill: { height: '100%', borderRadius: 4 },
  budgetSub: { fontSize: 12, fontWeight: '500' },
});
