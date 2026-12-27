import React, { useState } from 'react';
import {
  KeyboardAvoidingView,
  Modal,
  Platform,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  TouchableOpacity,
  View,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { ACCOUNT_ACCENTS, AppPalette } from '../theme/colors';
import {
  ACCOUNT_KINDS,
  AccountKind,
  EXPENSE_CATEGORIES,
  LedgerCategoryCode,
  parseAmountToCents,
} from '../types/ledger';
import { useLedger } from '../context/LedgerContext';

function SheetShell({
  visible,
  title,
  palette,
  onClose,
  children,
}: {
  visible: boolean;
  title: string;
  palette: AppPalette;
  onClose: () => void;
  children: React.ReactNode;
}) {
  return (
    <Modal visible={visible} animationType="slide" transparent onRequestClose={onClose}>
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        style={styles.backdrop}
      >
        <View style={[styles.sheet, { backgroundColor: palette.background }]}>
          <View style={styles.header}>
            <Text style={[styles.title, { color: palette.text }]}>{title}</Text>
            <TouchableOpacity onPress={onClose} style={styles.closeBtn}>
              <Ionicons name="close" size={24} color={palette.text} />
            </TouchableOpacity>
          </View>
          <ScrollView contentContainerStyle={styles.body} showsVerticalScrollIndicator={false}>
            {children}
          </ScrollView>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

export function NewAccountModal({
  visible,
  palette,
  onClose,
}: {
  visible: boolean;
  palette: AppPalette;
  onClose: () => void;
}) {
  const { createAccount } = useLedger();
  const [name, setName] = useState('');
  const [kind, setKind] = useState<AccountKind>('CHECKING');
  const [balance, setBalance] = useState('');
  const [accent, setAccent] = useState(ACCOUNT_ACCENTS[0]);
  const [err, setErr] = useState<string | null>(null);

  const save = async () => {
    const cents = parseAmountToCents(balance || '0') ?? 0;
    if (!name.trim()) {
      setErr('Account name is required.');
      return;
    }
    try {
      await createAccount(name, kind, cents, 0, accent);
      setName('');
      setBalance('');
      setErr(null);
      onClose();
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Unable to create account.');
    }
  };

  return (
    <SheetShell visible={visible} title="New Virtual Account" palette={palette} onClose={onClose}>
      <TextInput
        value={name}
        onChangeText={setName}
        placeholder="Account name (e.g. Groceries)"
        placeholderTextColor={palette.textMuted}
        style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]}
      />
      <TextInput
        value={balance}
        onChangeText={setBalance}
        placeholder="Starting virtual balance"
        placeholderTextColor={palette.textMuted}
        keyboardType="decimal-pad"
        style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]}
      />
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chips}>
        {ACCOUNT_KINDS.map((k) => {
          const active = kind === k.code;
          return (
            <TouchableOpacity
              key={k.code}
              onPress={() => setKind(k.code)}
              style={[styles.chip, { backgroundColor: active ? palette.primary : palette.card, borderColor: active ? palette.primary : palette.outline }]}
            >
              <Text style={{ color: active ? palette.onPrimary : palette.text, fontWeight: '600', fontSize: 13 }}>{k.label}</Text>
            </TouchableOpacity>
          );
        })}
      </ScrollView>
      <View style={styles.swatchRow}>
        {ACCOUNT_ACCENTS.map((hex) => (
          <TouchableOpacity
            key={hex}
            onPress={() => setAccent(hex)}
            style={[
              styles.swatch,
              { backgroundColor: hex, borderColor: accent === hex ? '#E8C97E' : 'transparent' },
            ]}
          />
        ))}
      </View>
      {err ? <Text style={{ color: palette.negative, fontSize: 13 }}>{err}</Text> : null}
      <TouchableOpacity onPress={save} style={[styles.saveBtn, { backgroundColor: palette.primary }]}>
        <Text style={{ color: palette.onPrimary, fontSize: 15, fontWeight: '700' }}>Create Account</Text>
      </TouchableOpacity>
    </SheetShell>
  );
}

export function NewBudgetModal({
  visible,
  palette,
  onClose,
}: {
  visible: boolean;
  palette: AppPalette;
  onClose: () => void;
}) {
  const { upsertBudget } = useLedger();
  const [category, setCategory] = useState<LedgerCategoryCode>('FOOD');
  const [limit, setLimit] = useState('');
  const [err, setErr] = useState<string | null>(null);

  const save = async () => {
    const cents = parseAmountToCents(limit);
    if (!cents || cents < 100) {
      setErr('Enter a monthly limit of at least 1.00.');
      return;
    }
    try {
      await upsertBudget(category, cents);
      setLimit('');
      setErr(null);
      onClose();
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Unable to save budget.');
    }
  };

  return (
    <SheetShell visible={visible} title="Set Monthly Budget" palette={palette} onClose={onClose}>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chips}>
        {EXPENSE_CATEGORIES.map((c) => {
          const active = category === c.code;
          return (
            <TouchableOpacity
              key={c.code}
              onPress={() => setCategory(c.code)}
              style={[styles.chip, { backgroundColor: active ? palette.primary : palette.card, borderColor: active ? palette.primary : palette.outline }]}
            >
              <Text style={{ color: active ? palette.onPrimary : palette.text, fontWeight: '600', fontSize: 13 }}>{c.label}</Text>
            </TouchableOpacity>
          );
        })}
      </ScrollView>
      <TextInput
        value={limit}
        onChangeText={setLimit}
        placeholder="Monthly limit (e.g. 500)"
        placeholderTextColor={palette.textMuted}
        keyboardType="decimal-pad"
        style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]}
      />
      {err ? <Text style={{ color: palette.negative, fontSize: 13 }}>{err}</Text> : null}
      <TouchableOpacity onPress={save} style={[styles.saveBtn, { backgroundColor: palette.primary }]}>
        <Text style={{ color: palette.onPrimary, fontSize: 15, fontWeight: '700' }}>Save Budget</Text>
      </TouchableOpacity>
    </SheetShell>
  );
}

export function NewGoalModal({
  visible,
  palette,
  onClose,
}: {
  visible: boolean;
  palette: AppPalette;
  onClose: () => void;
}) {
  const { createGoal } = useLedger();
  const [name, setName] = useState('');
  const [target, setTarget] = useState('');
  const [saved, setSaved] = useState('');
  const [label, setLabel] = useState('');
  const [err, setErr] = useState<string | null>(null);

  const save = async () => {
    const targetCents = parseAmountToCents(target);
    if (!name.trim() || !targetCents || targetCents < 100) {
      setErr('Enter a goal name and valid target.');
      return;
    }
    try {
      await createGoal(name, targetCents, parseAmountToCents(saved || '0') ?? 0, label, 'SHIELD');
      setName('');
      setTarget('');
      setSaved('');
      setLabel('');
      setErr(null);
      onClose();
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Unable to save goal.');
    }
  };

  return (
    <SheetShell visible={visible} title="New Savings Goal" palette={palette} onClose={onClose}>
      <TextInput value={name} onChangeText={setName} placeholder="Goal name" placeholderTextColor={palette.textMuted} style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]} />
      <TextInput value={target} onChangeText={setTarget} placeholder="Target amount" placeholderTextColor={palette.textMuted} keyboardType="decimal-pad" style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]} />
      <TextInput value={saved} onChangeText={setSaved} placeholder="Already saved (optional)" placeholderTextColor={palette.textMuted} keyboardType="decimal-pad" style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]} />
      <TextInput value={label} onChangeText={setLabel} placeholder="Target date (e.g. Oct 2027)" placeholderTextColor={palette.textMuted} style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]} />
      {err ? <Text style={{ color: palette.negative, fontSize: 13 }}>{err}</Text> : null}
      <TouchableOpacity onPress={save} style={[styles.saveBtn, { backgroundColor: palette.primary }]}>
        <Text style={{ color: palette.onPrimary, fontSize: 15, fontWeight: '700' }}>Create Goal</Text>
      </TouchableOpacity>
    </SheetShell>
  );
}

export function NewBillModal({
  visible,
  palette,
  onClose,
}: {
  visible: boolean;
  palette: AppPalette;
  onClose: () => void;
}) {
  const { createBill } = useLedger();
  const [name, setName] = useState('');
  const [amount, setAmount] = useState('');
  const [dueDay, setDueDay] = useState('15');
  const [category, setCategory] = useState<LedgerCategoryCode>('UTILITIES');
  const [err, setErr] = useState<string | null>(null);

  const save = async () => {
    const cents = parseAmountToCents(amount);
    const day = Number(dueDay);
    if (!name.trim() || !cents || cents <= 0 || !Number.isFinite(day) || day < 1 || day > 31) {
      setErr('Enter a valid name, amount, and due day (1-31).');
      return;
    }
    try {
      await createBill(name, cents, day, category, 'Reminder enabled');
      setName('');
      setAmount('');
      setDueDay('15');
      setErr(null);
      onClose();
    } catch (e) {
      setErr(e instanceof Error ? e.message : 'Unable to save bill.');
    }
  };

  return (
    <SheetShell visible={visible} title="Add Recurring Bill" palette={palette} onClose={onClose}>
      <TextInput value={name} onChangeText={setName} placeholder="Bill name (e.g. Fiber Internet)" placeholderTextColor={palette.textMuted} style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]} />
      <TextInput value={amount} onChangeText={setAmount} placeholder="Monthly amount" placeholderTextColor={palette.textMuted} keyboardType="decimal-pad" style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]} />
      <TextInput value={dueDay} onChangeText={setDueDay} placeholder="Due day of month (1-31)" placeholderTextColor={palette.textMuted} keyboardType="number-pad" style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]} />
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chips}>
        {EXPENSE_CATEGORIES.map((c) => {
          const active = category === c.code;
          return (
            <TouchableOpacity
              key={c.code}
              onPress={() => setCategory(c.code)}
              style={[styles.chip, { backgroundColor: active ? palette.primary : palette.card, borderColor: active ? palette.primary : palette.outline }]}
            >
              <Text style={{ color: active ? palette.onPrimary : palette.text, fontWeight: '600', fontSize: 13 }}>{c.label}</Text>
            </TouchableOpacity>
          );
        })}
      </ScrollView>
      {err ? <Text style={{ color: palette.negative, fontSize: 13 }}>{err}</Text> : null}
      <TouchableOpacity onPress={save} style={[styles.saveBtn, { backgroundColor: palette.primary }]}>
        <Text style={{ color: palette.onPrimary, fontSize: 15, fontWeight: '700' }}>Save Bill</Text>
      </TouchableOpacity>
    </SheetShell>
  );
}

const styles = StyleSheet.create({
  backdrop: { flex: 1, backgroundColor: 'rgba(0,0,0,0.45)', justifyContent: 'flex-end' },
  sheet: { borderTopLeftRadius: 28, borderTopRightRadius: 28, maxHeight: '88%', paddingBottom: 24 },
  header: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', padding: 20, paddingBottom: 8 },
  title: { fontSize: 20, fontWeight: '700' },
  closeBtn: { width: 44, height: 44, alignItems: 'center', justifyContent: 'center' },
  body: { paddingHorizontal: 20, gap: 12, paddingBottom: 16 },
  input: { height: 50, borderRadius: 14, borderWidth: 1, paddingHorizontal: 14, fontSize: 15 },
  chips: { gap: 8 },
  chip: { height: 38, paddingHorizontal: 14, borderRadius: 999, borderWidth: 1, justifyContent: 'center' },
  swatchRow: { flexDirection: 'row', gap: 12, marginTop: 4 },
  swatch: { width: 32, height: 32, borderRadius: 16, borderWidth: 3 },
  saveBtn: { height: 52, borderRadius: 16, alignItems: 'center', justifyContent: 'center', marginTop: 6 },
});
