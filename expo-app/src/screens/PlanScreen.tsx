import React, { useState } from 'react';
import { ScrollView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { SafeAreaView } from 'react-native-safe-area-context';
import { AppPalette } from '../theme/colors';
import { CATEGORY_LABELS, currentMonthKey, formatMoney } from '../types/ledger';
import { useLedger } from '../context/LedgerContext';
import { GoalRing } from '../components/GoalRing';

export function PlanScreen({
  palette,
  onCreateGoal,
  onCreateBill,
}: {
  palette: AppPalette;
  onCreateGoal: () => void;
  onCreateBill: () => void;
}) {
  const { snapshot, contributeGoal, deleteGoal, toggleBillPaid, deleteBill } = useLedger();
  const [tab, setTab] = useState<'goals' | 'bills'>('goals');
  const currency = snapshot.profile?.currencyCode ?? 'USD';
  const masked = snapshot.profile?.hideBalances ?? false;
  const monthKey = currentMonthKey();

  const totalBills = snapshot.bills.reduce((s, b) => s + b.amountCents, 0);
  const paidBills = snapshot.bills.filter((b) => b.paidMonthKey === monthKey).length;

  return (
    <SafeAreaView style={[styles.safe, { backgroundColor: palette.background }]} edges={['top']}>
      <View style={styles.header}>
        <View style={{ flex: 1 }}>
          <Text style={[styles.title, { color: palette.text }]}>Goals & Bills</Text>
          <Text style={[styles.sub, { color: palette.textMuted }]}>
            {tab === 'goals' ? 'Track milestones and steady progress' : 'Monthly reminders & check-offs'}
          </Text>
        </View>
        <TouchableOpacity
          onPress={tab === 'goals' ? onCreateGoal : onCreateBill}
          style={[styles.btn, { backgroundColor: palette.primaryContainer }]}
        >
          <Ionicons name="add" size={18} color={palette.onPrimaryContainer} />
          <Text style={[styles.btnText, { color: palette.onPrimaryContainer }]}>
            {tab === 'goals' ? 'Goal' : 'Bill'}
          </Text>
        </TouchableOpacity>
      </View>

      <View style={[styles.segmentWrap, { backgroundColor: palette.surfaceVariant }]}>
        {(['goals', 'bills'] as const).map((k) => {
          const active = tab === k;
          return (
            <TouchableOpacity
              key={k}
              onPress={() => setTab(k)}
              style={[styles.segmentBtn, active && { backgroundColor: palette.card }]}
            >
              <Text style={[styles.segmentText, { color: active ? palette.text : palette.textMuted }]}>
                {k === 'goals' ? 'Savings Goals' : 'Recurring Bills'}
              </Text>
            </TouchableOpacity>
          );
        })}
      </View>

      <ScrollView contentContainerStyle={styles.content} showsVerticalScrollIndicator={false}>
        {tab === 'goals' ? (
          snapshot.goals.length === 0 ? (
            <View style={styles.empty}>
              <Ionicons name="flag-outline" size={40} color={palette.textMuted} />
              <Text style={[styles.emptyTitle, { color: palette.text }]}>No savings goals yet</Text>
              <Text style={[styles.emptyBody, { color: palette.textMuted }]}>
                Set a target for an emergency cushion, trip, or big purchase.
              </Text>
            </View>
          ) : (
            snapshot.goals.map((g) => {
              const progress = g.targetCents > 0 ? g.savedCents / g.targetCents : 0;
              return (
                <View
                  key={g.id}
                  style={[styles.card, { backgroundColor: palette.card, borderColor: palette.outlineVariant }]}
                >
                  <View style={styles.goalRow}>
                    <GoalRing progress={progress} palette={palette} />
                    <View style={{ flex: 1, gap: 3 }}>
                      <Text style={[styles.cardTitle, { color: palette.text }]}>{g.name}</Text>
                      <Text style={[styles.cardSub, { color: palette.textMuted }]}>
                        {formatMoney(g.savedCents, currency, masked)} of {formatMoney(g.targetCents, currency, masked)}
                      </Text>
                      {g.targetDateLabel ? (
                        <Text style={[styles.tag, { color: palette.primary }]}>Target: {g.targetDateLabel}</Text>
                      ) : null}
                    </View>
                    <TouchableOpacity onPress={() => deleteGoal(g.id)} style={styles.iconBtn}>
                      <Ionicons name="trash-outline" size={18} color={palette.textMuted} />
                    </TouchableOpacity>
                  </View>
                  <TouchableOpacity
                    onPress={() => contributeGoal(g.id, 10000)}
                    style={[styles.contributeBtn, { backgroundColor: palette.primaryContainer }]}
                  >
                    <Ionicons name="add-circle-outline" size={18} color={palette.onPrimaryContainer} />
                    <Text style={[styles.contributeText, { color: palette.onPrimaryContainer }]}>
                      Add {formatMoney(10000, currency, false)} progress
                    </Text>
                  </TouchableOpacity>
                </View>
              );
            })
          )
        ) : (
          <>
            {snapshot.bills.length > 0 && (
              <View style={[styles.summaryBanner, { backgroundColor: palette.primaryContainer }]}>
                <View>
                  <Text style={[styles.summaryEyebrow, { color: palette.onPrimaryContainer }]}>
                    THIS MONTH'S BILLS
                  </Text>
                  <Text style={[styles.summaryAmt, { color: palette.onPrimaryContainer }]}>
                    {formatMoney(totalBills, currency, masked)}
                  </Text>
                </View>
                <Text style={[styles.summaryCount, { color: palette.onPrimaryContainer }]}>
                  {paidBills} / {snapshot.bills.length} paid
                </Text>
              </View>
            )}
            {snapshot.bills.length === 0 ? (
              <View style={styles.empty}>
                <Ionicons name="calendar-outline" size={40} color={palette.textMuted} />
                <Text style={[styles.emptyTitle, { color: palette.text }]}>No recurring bills yet</Text>
                <Text style={[styles.emptyBody, { color: palette.textMuted }]}>
                  Add monthly reminders so nothing sneaks up on your plan.
                </Text>
              </View>
            ) : (
              snapshot.bills.map((bill) => {
                const paid = bill.paidMonthKey === monthKey;
                return (
                  <View
                    key={bill.id}
                    style={[styles.card, styles.billRow, { backgroundColor: palette.card, borderColor: palette.outlineVariant }]}
                  >
                    <TouchableOpacity onPress={() => toggleBillPaid(bill, !paid)} style={styles.checkBtn}>
                      <Ionicons
                        name={paid ? 'checkmark-circle' : 'ellipse-outline'}
                        size={26}
                        color={paid ? palette.positive : palette.textMuted}
                      />
                    </TouchableOpacity>
                    <View style={{ flex: 1 }}>
                      <Text style={[styles.cardTitle, { color: palette.text }]}>{bill.name}</Text>
                      <Text style={[styles.cardSub, { color: palette.textMuted }]}>
                        Due day {bill.dueDay} · {CATEGORY_LABELS[bill.category] ?? bill.category}
                      </Text>
                    </View>
                    <Text style={[styles.billAmt, { color: palette.text }]}>
                      {formatMoney(bill.amountCents, currency, masked)}
                    </Text>
                    <TouchableOpacity onPress={() => deleteBill(bill.id)} style={styles.iconBtn}>
                      <Ionicons name="trash-outline" size={18} color={palette.textMuted} />
                    </TouchableOpacity>
                  </View>
                );
              })
            )}
          </>
        )}
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe: { flex: 1 },
  header: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 20, paddingTop: 14, gap: 12 },
  title: { fontSize: 26, fontWeight: '700', letterSpacing: -0.4 },
  sub: { fontSize: 13, marginTop: 2 },
  btn: { flexDirection: 'row', alignItems: 'center', gap: 6, height: 44, paddingHorizontal: 14, borderRadius: 14 },
  btnText: { fontSize: 13, fontWeight: '700' },
  segmentWrap: { flexDirection: 'row', marginHorizontal: 20, marginTop: 14, borderRadius: 14, padding: 4 },
  segmentBtn: { flex: 1, height: 38, borderRadius: 10, alignItems: 'center', justifyContent: 'center' },
  segmentText: { fontSize: 13, fontWeight: '700' },
  content: { padding: 20, gap: 12, paddingBottom: 40 },
  card: { borderRadius: 20, borderWidth: 1, padding: 16, gap: 12 },
  goalRow: { flexDirection: 'row', alignItems: 'center', gap: 14 },
  cardTitle: { fontSize: 15, fontWeight: '700' },
  cardSub: { fontSize: 12 },
  tag: { fontSize: 11, fontWeight: '700' },
  iconBtn: { width: 40, height: 40, alignItems: 'center', justifyContent: 'center' },
  contributeBtn: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8, height: 44, borderRadius: 12 },
  contributeText: { fontSize: 13, fontWeight: '700' },
  summaryBanner: { borderRadius: 18, padding: 16, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  summaryEyebrow: { fontSize: 10, fontWeight: '700', letterSpacing: 0.8 },
  summaryAmt: { fontSize: 22, fontWeight: '800', marginTop: 4 },
  summaryCount: { fontSize: 13, fontWeight: '700' },
  billRow: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  checkBtn: { width: 44, height: 44, alignItems: 'center', justifyContent: 'center' },
  billAmt: { fontSize: 14, fontWeight: '700' },
  empty: { alignItems: 'center', paddingVertical: 60, gap: 10, paddingHorizontal: 24 },
  emptyTitle: { fontSize: 17, fontWeight: '700' },
  emptyBody: { fontSize: 13, textAlign: 'center', lineHeight: 19 },
});
