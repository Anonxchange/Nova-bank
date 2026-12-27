import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';
import {
  AccountKind,
  CategoryBudget,
  CurrencyCode,
  EntryType,
  LedgerCategoryCode,
  LedgerSnapshot,
  LedgerTransaction,
  PlanningAccount,
  RecurringBill,
  SavingsGoal,
  ThemeMode,
  UserProfile,
  currentMonthKey,
} from '../types/ledger';
import * as repo from '../services/ledgerRepository';
import { useAuth } from './AuthContext';

interface LedgerContextValue {
  snapshot: LedgerSnapshot;
  loading: boolean;
  error: string | null;
  clearError: () => void;
  toggleHideBalances: () => Promise<void>;
  setCurrency: (code: CurrencyCode) => Promise<void>;
  setThemeMode: (mode: ThemeMode) => Promise<void>;
  seedSamples: () => Promise<void>;
  clearAllData: () => Promise<void>;
  createAccount: (
    name: string,
    type: AccountKind,
    balanceCents: number,
    monthlyLimitCents: number,
    accentHex: string,
  ) => Promise<void>;
  toggleAccountPaused: (accountId: string, paused: boolean) => Promise<void>;
  deleteAccount: (accountId: string) => Promise<void>;
  recordTransaction: (
    sourceAccount: PlanningAccount,
    destinationAccount: PlanningAccount | null,
    title: string,
    category: LedgerCategoryCode,
    txType: EntryType,
    amountCents: number,
    note: string,
  ) => Promise<void>;
  deleteTransaction: (tx: LedgerTransaction) => Promise<void>;
  upsertBudget: (category: LedgerCategoryCode, limitCents: number, existingId?: string) => Promise<void>;
  deleteBudget: (budgetId: string) => Promise<void>;
  createGoal: (
    name: string,
    targetCents: number,
    savedCents: number,
    targetDateLabel: string,
    iconKey: string,
  ) => Promise<void>;
  contributeGoal: (goalId: string, deltaCents: number) => Promise<void>;
  deleteGoal: (goalId: string) => Promise<void>;
  createBill: (
    name: string,
    amountCents: number,
    dueDay: number,
    category: LedgerCategoryCode,
    autopayNote: string,
  ) => Promise<void>;
  toggleBillPaid: (bill: RecurringBill, markPaid: boolean) => Promise<void>;
  deleteBill: (billId: string) => Promise<void>;
}

const LedgerContext = createContext<LedgerContextValue | null>(null);

export function LedgerProvider({ children }: { children: React.ReactNode }) {
  const { user } = useAuth();
  const uid = user?.uid ?? null;

  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [accounts, setAccounts] = useState<PlanningAccount[]>([]);
  const [transactions, setTransactions] = useState<LedgerTransaction[]>([]);
  const [budgets, setBudgets] = useState<CategoryBudget[]>([]);
  const [goals, setGoals] = useState<SavingsGoal[]>([]);
  const [bills, setBills] = useState<RecurringBill[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!uid) {
      setProfile(null);
      setAccounts([]);
      setTransactions([]);
      setBudgets([]);
      setGoals([]);
      setBills([]);
      setLoading(false);
      return;
    }

    setLoading(true);
    const onErr = (err: Error) => {
      setError(err.message);
      setLoading(false);
    };

    const unsubs = [
      repo.subscribeProfile(uid, (p) => {
        setProfile(p);
        setLoading(false);
      }, onErr),
      repo.subscribeAccounts(uid, setAccounts, onErr),
      repo.subscribeTransactions(uid, setTransactions, onErr),
      repo.subscribeBudgets(uid, setBudgets, onErr),
      repo.subscribeGoals(uid, setGoals, onErr),
      repo.subscribeBills(uid, setBills, onErr),
    ];

    return () => unsubs.forEach((u) => u());
  }, [uid]);

  const snapshot = useMemo<LedgerSnapshot>(() => {
    const month = currentMonthKey();
    let monthlyIncomeCents = 0;
    let monthlyExpenseCents = 0;
    const spendingByCategory: Record<string, number> = {};

    for (const tx of transactions) {
      if (currentMonthKey(tx.entryDateEpochMs) !== month) continue;
      if (tx.txType === 'INCOME') monthlyIncomeCents += tx.amountCents;
      if (tx.txType === 'EXPENSE') {
        monthlyExpenseCents += tx.amountCents;
        spendingByCategory[tx.category] = (spendingByCategory[tx.category] ?? 0) + tx.amountCents;
      }
    }

    const totalBalanceCents = accounts.reduce((sum, a) => sum + (a.balanceCents || 0), 0);

    return {
      profile,
      accounts,
      transactions,
      budgets,
      goals,
      bills,
      totalBalanceCents,
      monthlyIncomeCents,
      monthlyExpenseCents,
      spendingByCategory,
    };
  }, [profile, accounts, transactions, budgets, goals, bills]);

  const run = async (fn: (id: string) => Promise<void>) => {
    if (!uid) return;
    try {
      setError(null);
      await fn(uid);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong.');
      throw err;
    }
  };

  const accountsById = useMemo(
    () => Object.fromEntries(accounts.map((a) => [a.id, a])),
    [accounts],
  );

  return (
    <LedgerContext.Provider
      value={{
        snapshot,
        loading,
        error,
        clearError: () => setError(null),
        toggleHideBalances: () => run((id) => repo.updatePreferences(id, { hideBalances: !(profile?.hideBalances ?? false) })),
        setCurrency: (currencyCode) => run((id) => repo.updatePreferences(id, { currencyCode })),
        setThemeMode: (themeMode) => run((id) => repo.updatePreferences(id, { themeMode })),
        seedSamples: () => run((id) => repo.seedSampleLedger(id)),
        clearAllData: () => run((id) => repo.clearAllLedgerData(id)),
        createAccount: (name, type, bal, lim, hex) => run((id) => repo.createAccount(id, name, type, bal, lim, hex)),
        toggleAccountPaused: (accountId, paused) => run((id) => repo.toggleAccountPaused(id, accountId, paused)),
        deleteAccount: (accountId) => run((id) => repo.deleteAccount(id, accountId)),
        recordTransaction: (src, dst, title, cat, type, cents, note) =>
          run((id) => repo.recordTransaction(id, src, dst, title, cat, type, cents, note)),
        deleteTransaction: (tx) => run((id) => repo.deleteTransaction(id, tx, accountsById)),
        upsertBudget: (cat, lim, existingId) => run((id) => repo.upsertBudget(id, cat, lim, existingId)),
        deleteBudget: (budgetId) => run((id) => repo.deleteBudget(id, budgetId)),
        createGoal: (name, target, saved, label, icon) => run((id) => repo.createGoal(id, name, target, saved, label, icon)),
        contributeGoal: (goalId, delta) => run((id) => repo.contributeToGoal(id, goalId, delta)),
        deleteGoal: (goalId) => run((id) => repo.deleteGoal(id, goalId)),
        createBill: (name, amt, due, cat, note) => run((id) => repo.createBill(id, name, amt, due, cat, note)),
        toggleBillPaid: (bill, markPaid) =>
          run((id) => repo.toggleBillPaid(id, bill, markPaid, accounts.find((a) => !a.paused))),
        deleteBill: (billId) => run((id) => repo.deleteBill(id, billId)),
      }}
    >
      {children}
    </LedgerContext.Provider>
  );
}

export function useLedger(): LedgerContextValue {
  const ctx = useContext(LedgerContext);
  if (!ctx) throw new Error('useLedger must be used within LedgerProvider');
  return ctx;
}
