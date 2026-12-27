import React, { useEffect, useState } from 'react';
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
import { AppPalette } from '../theme/colors';
import {
  EXPENSE_CATEGORIES,
  EntryType,
  INCOME_CATEGORIES,
  LedgerCategoryCode,
  parseAmountToCents,
} from '../types/ledger';
import { useLedger } from '../context/LedgerContext';

interface Props {
  visible: boolean;
  initialType: EntryType;
  palette: AppPalette;
  onClose: () => void;
}

export function EntryModal({ visible, initialType, palette, onClose }: Props) {
  const { snapshot, recordTransaction } = useLedger();
  const [txType, setTxType] = useState<EntryType>(initialType);
  const [title, setTitle] = useState('');
  const [amount, setAmount] = useState('');
  const [note, setNote] = useState('');
  const [category, setCategory] = useState<LedgerCategoryCode>('FOOD');
  const [sourceId, setSourceId] = useState('');
  const [destId, setDestId] = useState('');
  const [localError, setLocalError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!visible) return;
    setTxType(initialType);
    setTitle('');
    setAmount('');
    setNote('');
    setLocalError(null);
    setCategory(initialType === 'INCOME' ? 'SALARY' : initialType === 'TRANSFER' ? 'TRANSFER' : 'FOOD');
    setSourceId(snapshot.accounts[0]?.id ?? '');
    setDestId(snapshot.accounts[1]?.id ?? snapshot.accounts[0]?.id ?? '');
  }, [visible, initialType, snapshot.accounts]);

  const categories = txType === 'INCOME' ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;

  const handleSave = async () => {
    const cents = parseAmountToCents(amount);
    if (!cents || cents <= 0) {
      setLocalError('Enter a valid amount greater than zero.');
      return;
    }
    const source = snapshot.accounts.find((a) => a.id === sourceId);
    if (!source) {
      setLocalError('Create a virtual account first in Wallets.');
      return;
    }
    const dest = txType === 'TRANSFER' ? snapshot.accounts.find((a) => a.id === destId) ?? null : null;
    if (txType === 'TRANSFER' && (!dest || dest.id === source.id)) {
      setLocalError('Select two different accounts for an internal move.');
      return;
    }
    if (!title.trim()) {
      setLocalError('Please enter a short title.');
      return;
    }

    setSaving(true);
    setLocalError(null);
    try {
      await recordTransaction(source, dest, title, category, txType, cents, note);
      onClose();
    } catch (err) {
      setLocalError(err instanceof Error ? err.message : 'Unable to save entry.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal visible={visible} animationType="slide" transparent onRequestClose={onClose}>
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        style={styles.backdrop}
      >
        <View style={[styles.sheet, { backgroundColor: palette.background }]}>
          <View style={styles.header}>
            <Text style={[styles.title, { color: palette.text }]}>
              {txType === 'TRANSFER' ? 'Move Funds' : 'Add Entry'}
            </Text>
            <TouchableOpacity onPress={onClose} style={styles.closeBtn}>
              <Ionicons name="close" size={24} color={palette.text} />
            </TouchableOpacity>
          </View>

          <ScrollView contentContainerStyle={styles.body} showsVerticalScrollIndicator={false}>
            {/* Type tabs */}
            <View style={[styles.seg, { backgroundColor: palette.surfaceVariant }]}>
              {(['EXPENSE', 'INCOME', 'TRANSFER'] as EntryType[]).map((t) => {
                const active = txType === t;
                return (
                  <TouchableOpacity
                    key={t}
                    onPress={() => {
                      setTxType(t);
                      setCategory(t === 'INCOME' ? 'SALARY' : t === 'TRANSFER' ? 'TRANSFER' : 'FOOD');
                    }}
                    style={[styles.segBtn, active && { backgroundColor: palette.card }]}
                  >
                    <Text style={[styles.segText, { color: active ? palette.text : palette.textMuted }]}>
                      {t === 'EXPENSE' ? 'Expense' : t === 'INCOME' ? 'Income' : 'Move'}
                    </Text>
                  </TouchableOpacity>
                );
              })}
            </View>

            <TextInput
              value={title}
              onChangeText={setTitle}
              placeholder={txType === 'TRANSFER' ? 'e.g. Monthly Reserve Move' : 'e.g. Groceries'}
              placeholderTextColor={palette.textMuted}
              style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]}
            />
            <TextInput
              value={amount}
              onChangeText={setAmount}
              placeholder="Amount (e.g. 42.50)"
              placeholderTextColor={palette.textMuted}
              keyboardType="decimal-pad"
              style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]}
            />

            <Text style={[styles.label, { color: palette.textMuted }]}>
              {txType === 'TRANSFER' ? 'FROM ACCOUNT' : 'ACCOUNT'}
            </Text>
            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chips}>
              {snapshot.accounts.map((a) => {
                const active = sourceId === a.id;
                return (
                  <TouchableOpacity
                    key={a.id}
                    onPress={() => setSourceId(a.id)}
                    style={[
                      styles.chip,
                      {
                        backgroundColor: active ? palette.primary : palette.card,
                        borderColor: active ? palette.primary : palette.outline,
                      },
                    ]}
                  >
                    <Text style={[styles.chipText, { color: active ? palette.onPrimary : palette.text }]}>
                      {a.name}
                    </Text>
                  </TouchableOpacity>
                );
              })}
            </ScrollView>

            {txType === 'TRANSFER' ? (
              <>
                <Text style={[styles.label, { color: palette.textMuted }]}>TO ACCOUNT</Text>
                <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chips}>
                  {snapshot.accounts.map((a) => {
                    const active = destId === a.id;
                    return (
                      <TouchableOpacity
                        key={a.id}
                        onPress={() => setDestId(a.id)}
                        style={[
                          styles.chip,
                          {
                            backgroundColor: active ? palette.primary : palette.card,
                            borderColor: active ? palette.primary : palette.outline,
                          },
                        ]}
                      >
                        <Text style={[styles.chipText, { color: active ? palette.onPrimary : palette.text }]}>
                          {a.name}
                        </Text>
                      </TouchableOpacity>
                    );
                  })}
                </ScrollView>
              </>
            ) : (
              <>
                <Text style={[styles.label, { color: palette.textMuted }]}>CATEGORY</Text>
                <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chips}>
                  {categories.map((c) => {
                    const active = category === c.code;
                    return (
                      <TouchableOpacity
                        key={c.code}
                        onPress={() => setCategory(c.code)}
                        style={[
                          styles.chip,
                          {
                            backgroundColor: active ? palette.primary : palette.card,
                            borderColor: active ? palette.primary : palette.outline,
                          },
                        ]}
                      >
                        <Text style={[styles.chipText, { color: active ? palette.onPrimary : palette.text }]}>
                          {c.label}
                        </Text>
                      </TouchableOpacity>
                    );
                  })}
                </ScrollView>
              </>
            )}

            <TextInput
              value={note}
              onChangeText={setNote}
              placeholder="Optional note"
              placeholderTextColor={palette.textMuted}
              style={[styles.input, { backgroundColor: palette.card, borderColor: palette.outline, color: palette.text }]}
            />

            {localError ? <Text style={[styles.err, { color: palette.negative }]}>{localError}</Text> : null}

            <TouchableOpacity
              onPress={handleSave}
              disabled={saving}
              style={[styles.saveBtn, { backgroundColor: palette.primary }]}
            >
              <Text style={[styles.saveText, { color: palette.onPrimary }]}>
                {saving ? 'Saving...' : txType === 'TRANSFER' ? 'Move Funds' : 'Save Entry'}
              </Text>
            </TouchableOpacity>
          </ScrollView>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

const styles = StyleSheet.create({
  backdrop: { flex: 1, backgroundColor: 'rgba(0,0,0,0.45)', justifyContent: 'flex-end' },
  sheet: { borderTopLeftRadius: 28, borderTopRightRadius: 28, maxHeight: '88%', paddingBottom: 24 },
  header: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', padding: 20, paddingBottom: 8 },
  title: { fontSize: 20, fontWeight: '700' },
  closeBtn: { width: 44, height: 44, alignItems: 'center', justifyContent: 'center' },
  body: { paddingHorizontal: 20, gap: 12, paddingBottom: 16 },
  seg: { flexDirection: 'row', borderRadius: 14, padding: 4 },
  segBtn: { flex: 1, height: 38, borderRadius: 10, alignItems: 'center', justifyContent: 'center' },
  segText: { fontSize: 13, fontWeight: '700' },
  label: { fontSize: 11, fontWeight: '700', letterSpacing: 0.8, marginTop: 4 },
  input: { height: 50, borderRadius: 14, borderWidth: 1, paddingHorizontal: 14, fontSize: 15 },
  chips: { gap: 8 },
  chip: { height: 38, paddingHorizontal: 14, borderRadius: 999, borderWidth: 1, justifyContent: 'center' },
  chipText: { fontSize: 13, fontWeight: '600' },
  err: { fontSize: 13, fontWeight: '600' },
  saveBtn: { height: 52, borderRadius: 16, alignItems: 'center', justifyContent: 'center', marginTop: 6 },
  saveText: { fontSize: 15, fontWeight: '700' },
});
