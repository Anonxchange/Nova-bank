import React from 'react';
import { Alert, ScrollView, StyleSheet, Switch, Text, TouchableOpacity, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { SafeAreaView } from 'react-native-safe-area-context';
import { AppPalette } from '../theme/colors';
import { CURRENCY_OPTIONS, ThemeMode } from '../types/ledger';
import { useAuth } from '../context/AuthContext';
import { useLedger } from '../context/LedgerContext';

const THEME_MODES: { key: ThemeMode; label: string }[] = [
  { key: 'SYSTEM', label: 'System' },
  { key: 'LIGHT', label: 'Light' },
  { key: 'DARK', label: 'Dark' },
];

export function ProfileScreen({ palette }: { palette: AppPalette }) {
  const { user, signOut } = useAuth();
  const { snapshot, setCurrency, setThemeMode, toggleHideBalances, seedSamples, clearAllData } =
    useLedger();

  const currency = snapshot.profile?.currencyCode ?? 'USD';
  const themeMode = snapshot.profile?.themeMode ?? 'SYSTEM';
  const hideBalances = snapshot.profile?.hideBalances ?? false;

  return (
    <SafeAreaView style={[styles.safe, { backgroundColor: palette.background }]} edges={['top']}>
      <ScrollView contentContainerStyle={styles.content} showsVerticalScrollIndicator={false}>
        <Text style={[styles.title, { color: palette.text }]}>Profile</Text>

        {/* Account card */}
        <View style={[styles.card, styles.userRow, { backgroundColor: palette.card, borderColor: palette.outlineVariant }]}>
          <View style={[styles.avatar, { backgroundColor: palette.primary }]}>
            <Text style={[styles.avatarText, { color: palette.onPrimary }]}>
              {(user?.displayName ?? 'P').slice(0, 1).toUpperCase()}
            </Text>
          </View>
          <View style={{ flex: 1 }}>
            <Text style={[styles.userName, { color: palette.text }]}>
              {user?.displayName ?? 'Planner'}
            </Text>
            <Text style={[styles.userEmail, { color: palette.textMuted }]}>
              {user?.email ?? 'Google Account'}
            </Text>
          </View>
        </View>

        {/* Currency */}
        <Text style={[styles.sectionLabel, { color: palette.textMuted }]}>CURRENCY</Text>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chipRow}>
          {CURRENCY_OPTIONS.map((opt) => {
            const active = currency === opt.code;
            return (
              <TouchableOpacity
                key={opt.code}
                onPress={() => setCurrency(opt.code)}
                style={[
                  styles.chip,
                  {
                    backgroundColor: active ? palette.primary : palette.card,
                    borderColor: active ? palette.primary : palette.outline,
                  },
                ]}
              >
                <Text style={[styles.chipText, { color: active ? palette.onPrimary : palette.text }]}>
                  {opt.symbol} {opt.code}
                </Text>
              </TouchableOpacity>
            );
          })}
        </ScrollView>

        {/* Appearance */}
        <Text style={[styles.sectionLabel, { color: palette.textMuted }]}>APPEARANCE</Text>
        <View style={[styles.segmentWrap, { backgroundColor: palette.surfaceVariant }]}>
          {THEME_MODES.map((m) => {
            const active = themeMode === m.key;
            return (
              <TouchableOpacity
                key={m.key}
                onPress={() => setThemeMode(m.key)}
                style={[styles.segmentBtn, active && { backgroundColor: palette.card }]}
              >
                <Text style={[styles.segmentText, { color: active ? palette.text : palette.textMuted }]}>
                  {m.label}
                </Text>
              </TouchableOpacity>
            );
          })}
        </View>

        {/* Privacy */}
        <View style={[styles.card, styles.switchRow, { backgroundColor: palette.card, borderColor: palette.outlineVariant }]}>
          <View style={{ flex: 1 }}>
            <Text style={[styles.rowTitle, { color: palette.text }]}>Hide balances</Text>
            <Text style={[styles.rowSub, { color: palette.textMuted }]}>
              Mask amounts across Overview, Wallets, and Plan
            </Text>
          </View>
          <Switch value={hideBalances} onValueChange={toggleHideBalances} />
        </View>

        {/* Sample data */}
        <Text style={[styles.sectionLabel, { color: palette.textMuted }]}>DATA MANAGEMENT</Text>
        <View style={[styles.card, { backgroundColor: palette.card, borderColor: palette.outlineVariant, gap: 10 }]}>
          <TouchableOpacity
            onPress={() => seedSamples()}
            style={[styles.actionBtn, { backgroundColor: palette.primaryContainer }]}
          >
            <Ionicons name="sparkles-outline" size={18} color={palette.onPrimaryContainer} />
            <Text style={[styles.actionBtnText, { color: palette.onPrimaryContainer }]}>
              Restore Sample Data
            </Text>
          </TouchableOpacity>
          <TouchableOpacity
            onPress={() =>
              Alert.alert('Clear All Data?', 'Delete all accounts, entries, budgets, goals, and bills?', [
                { text: 'Cancel', style: 'cancel' },
                { text: 'Clear All', style: 'destructive', onPress: () => clearAllData() },
              ])
            }
            style={[styles.actionBtn, { backgroundColor: palette.negativeContainer }]}
          >
            <Ionicons name="trash-outline" size={18} color={palette.negative} />
            <Text style={[styles.actionBtnText, { color: palette.negative }]}>Clear Ledger Data</Text>
          </TouchableOpacity>
        </View>

        {/* Sign out */}
        <TouchableOpacity
          onPress={signOut}
          style={[styles.signOutBtn, { borderColor: palette.outline, backgroundColor: palette.card }]}
        >
          <Ionicons name="log-out-outline" size={18} color={palette.negative} />
          <Text style={[styles.signOutText, { color: palette.negative }]}>Sign Out</Text>
        </TouchableOpacity>

        <Text style={[styles.footerNote, { color: palette.textMuted }]}>
          Nova Bank · Personal planning ledger only. No live bank links, real transfers, or credential storage.
        </Text>
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe: { flex: 1 },
  content: { padding: 20, gap: 14, paddingBottom: 40 },
  title: { fontSize: 26, fontWeight: '700', letterSpacing: -0.4 },
  card: { borderRadius: 20, borderWidth: 1, padding: 16 },
  userRow: { flexDirection: 'row', alignItems: 'center', gap: 14 },
  avatar: { width: 52, height: 52, borderRadius: 26, alignItems: 'center', justifyContent: 'center' },
  avatarText: { fontSize: 22, fontWeight: '800' },
  userName: { fontSize: 17, fontWeight: '700' },
  userEmail: { fontSize: 13, marginTop: 2 },
  sectionLabel: { fontSize: 11, fontWeight: '700', letterSpacing: 0.9, marginTop: 6, paddingLeft: 4 },
  chipRow: { gap: 8 },
  chip: { paddingHorizontal: 14, height: 40, borderRadius: 999, borderWidth: 1, justifyContent: 'center' },
  chipText: { fontSize: 13, fontWeight: '600' },
  segmentWrap: { flexDirection: 'row', borderRadius: 14, padding: 4 },
  segmentBtn: { flex: 1, height: 40, borderRadius: 10, alignItems: 'center', justifyContent: 'center' },
  segmentText: { fontSize: 13, fontWeight: '700' },
  switchRow: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  rowTitle: { fontSize: 15, fontWeight: '600' },
  rowSub: { fontSize: 12, marginTop: 2 },
  actionBtn: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8, height: 48, borderRadius: 14 },
  actionBtnText: { fontSize: 14, fontWeight: '700' },
  signOutBtn: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8, height: 52, borderRadius: 16, borderWidth: 1, marginTop: 6 },
  signOutText: { fontSize: 15, fontWeight: '700' },
  footerNote: { fontSize: 12, textAlign: 'center', lineHeight: 17, marginTop: 8 },
});
