import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  increment,
  limit,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  writeBatch,
} from 'firebase/firestore';
import {
  AccountKind,
  CategoryBudget,
  CurrencyCode,
  EntryType,
  LedgerCategoryCode,
  LedgerTransaction,
  PlanningAccount,
  RecurringBill,
  SavingsGoal,
  ThemeMode,
  UserProfile,
  currentMonthKey,
} from '../types/ledger';
import { firebaseAuth, firestoreDb } from './firebase';

function requireUid(expected?: string): string {
  const uid = firebaseAuth.currentUser?.uid;
  if (!uid) throw new Error('Please sign in with Google to access your ledger.');
  if (expected && uid !== expected) throw new Error('Signed-in session changed.');
  return uid;
}

const userDoc = (uid: string) => doc(firestoreDb, 'users', uid);
const accountsCol = (uid: string) => collection(firestoreDb, 'users', uid, 'accounts');
const transactionsCol = (uid: string) => collection(firestoreDb, 'users', uid, 'transactions');
const budgetsCol = (uid: string) => collection(firestoreDb, 'users', uid, 'budgets');
const goalsCol = (uid: string) => collection(firestoreDb, 'users', uid, 'goals');
const billsCol = (uid: string) => collection(firestoreDb, 'users', uid, 'bills');

// --- Real-time listeners ---

export function subscribeProfile(
  uid: string,
  onData: (profile: UserProfile | null) => void,
  onError: (err: Error) => void,
) {
  return onSnapshot(
    userDoc(uid),
    (snap) => {
      if (!snap.exists()) {
        onData(null);
        return;
      }
      onData({ id: snap.id, ...(snap.data() as Omit<UserProfile, 'id'>) });
    },
    (err) => onError(err),
  );
}

export function subscribeAccounts(
  uid: string,
  onData: (items: PlanningAccount[]) => void,
  onError: (err: Error) => void,
) {
  const q = query(accountsCol(uid), orderBy('createdAt', 'asc'));
  return onSnapshot(
    q,
    (snap) => {
      onData(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<PlanningAccount, 'id'>) })));
    },
    (err) => onError(err),
  );
}

export function subscribeTransactions(
  uid: string,
  onData: (items: LedgerTransaction[]) => void,
  onError: (err: Error) => void,
) {
  const q = query(transactionsCol(uid), orderBy('entryDateEpochMs', 'desc'), limit(200));
  return onSnapshot(
    q,
    (snap) => {
      onData(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<LedgerTransaction, 'id'>) })));
    },
    (err) => onError(err),
  );
}

export function subscribeBudgets(
  uid: string,
  onData: (items: CategoryBudget[]) => void,
  onError: (err: Error) => void,
) {
  return onSnapshot(
    budgetsCol(uid),
    (snap) => {
      onData(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<CategoryBudget, 'id'>) })));
    },
    (err) => onError(err),
  );
}

export function subscribeGoals(
  uid: string,
  onData: (items: SavingsGoal[]) => void,
  onError: (err: Error) => void,
) {
  const q = query(goalsCol(uid), orderBy('createdAt', 'asc'));
  return onSnapshot(
    q,
    (snap) => {
      onData(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<SavingsGoal, 'id'>) })));
    },
    (err) => onError(err),
  );
}

export function subscribeBills(
  uid: string,
  onData: (items: RecurringBill[]) => void,
  onError: (err: Error) => void,
) {
  const q = query(billsCol(uid), orderBy('dueDay', 'asc'));
  return onSnapshot(
    q,
    (snap) => {
      onData(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<RecurringBill, 'id'>) })));
    },
    (err) => onError(err),
  );
}

// --- Profile & Sample Seed ---

export async function ensureProfileAndSeed(uid: string, displayName: string): Promise<void> {
  const safeUid = requireUid(uid);
  const ref = userDoc(safeUid);
  const snap = await getDoc(ref);
  if (!snap.exists()) {
    await setDoc(ref, {
      userId: safeUid,
      displayName: displayName.trim().slice(0, 80) || 'Planner',
      currencyCode: 'USD',
      themeMode: 'SYSTEM',
      hideBalances: false,
      sampleSeeded: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    await seedSampleLedgerInternal(safeUid);
  }
}

export async function updatePreferences(
  uid: string,
  patch: Partial<{ currencyCode: CurrencyCode; themeMode: ThemeMode; hideBalances: boolean }>,
): Promise<void> {
  const safeUid = requireUid(uid);
  await updateDoc(userDoc(safeUid), {
    ...patch,
    updatedAt: serverTimestamp(),
  });
}

export async function seedSampleLedger(uid: string): Promise<void> {
  const safeUid = requireUid(uid);
  await seedSampleLedgerInternal(safeUid);
  await updateDoc(userDoc(safeUid), {
    sampleSeeded: true,
    updatedAt: serverTimestamp(),
  });
}

export async function clearAllLedgerData(uid: string): Promise<void> {
  const safeUid = requireUid(uid);
  const cols = [accountsCol(safeUid), transactionsCol(safeUid), budgetsCol(safeUid), goalsCol(safeUid), billsCol(safeUid)];
  const batch = writeBatch(firestoreDb);
  let count = 0;
  for (const c of cols) {
    const docs = await getDocs(c);
    docs.forEach((d) => {
      batch.delete(d.ref);
      count++;
    });
  }
  if (count > 0) await batch.commit();
  await updateDoc(userDoc(safeUid), {
    sampleSeeded: false,
    updatedAt: serverTimestamp(),
  });
}

async function seedSampleLedgerInternal(uid: string): Promise<void> {
  const batch = writeBatch(firestoreDb);
  const now = Date.now();
  const day = 86_400_000;
  const month = currentMonthKey(now);

  const accounts = [
    { id: 'sample_checking', name: 'Main Spending', accountType: 'CHECKING', codeSuffix: '1042', balanceCents: 428550, monthlyLimitCents: 400000, accentHex: '#0B3B2E' },
    { id: 'sample_reserve', name: 'High-Yield Reserve', accountType: 'RESERVE', codeSuffix: '4820', balanceCents: 1245000, monthlyLimitCents: 1500000, accentHex: '#157347' },
    { id: 'sample_everyday', name: 'Dining Envelope', accountType: 'ENVELOPE', codeSuffix: '2078', balanceCents: 41220, monthlyLimitCents: 65000, accentHex: '#9C7628' },
    { id: 'sample_travel', name: 'Travel Fund', accountType: 'SAVINGS', codeSuffix: '6193', balanceCents: 218000, monthlyLimitCents: 350000, accentHex: '#3B7A8C' },
  ];
  for (const a of accounts) {
    const { id, ...rest } = a;
    batch.set(doc(accountsCol(uid), id), {
      ...rest,
      userId: uid,
      paused: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }

  const txs = [
    { id: 'sample_tx_1', accountId: 'sample_checking', accountName: 'Main Spending', title: 'Monthly Salary Plan', category: 'SALARY', txType: 'INCOME', amountCents: 465000, note: 'Sample recurring paycheck entry', entryDateEpochMs: now - 1 * day },
    { id: 'sample_tx_2', accountId: 'sample_everyday', accountName: 'Dining Envelope', title: 'Whole Foods Market', category: 'FOOD', txType: 'EXPENSE', amountCents: 9480, note: 'Groceries for the week', entryDateEpochMs: now - 4 * 3_600_000 },
    { id: 'sample_tx_3', accountId: 'sample_checking', accountName: 'Main Spending', title: 'Apartment Rent', category: 'HOUSING', txType: 'EXPENSE', amountCents: 165000, note: 'Monthly housing budget', entryDateEpochMs: now - 3 * day },
    { id: 'sample_tx_4', accountId: 'sample_checking', accountName: 'Main Spending', toAccountId: 'sample_reserve', toAccountName: 'High-Yield Reserve', title: 'Reserve Auto-Plan Move', category: 'TRANSFER', txType: 'TRANSFER', amountCents: 60000, note: 'Virtual allocation to reserve', entryDateEpochMs: now - 2 * day },
    { id: 'sample_tx_5', accountId: 'sample_everyday', accountName: 'Dining Envelope', title: 'Artisan Coffee Roasters', category: 'FOOD', txType: 'EXPENSE', amountCents: 1450, note: 'Morning latte and pastry', entryDateEpochMs: now - 1 * 3_600_000 },
    { id: 'sample_tx_6', accountId: 'sample_checking', accountName: 'Main Spending', title: 'Metro Transit Pass', category: 'TRANSPORT', txType: 'EXPENSE', amountCents: 8500, note: 'Monthly commute card', entryDateEpochMs: now - 5 * day },
    { id: 'sample_tx_7', accountId: 'sample_checking', accountName: 'Main Spending', title: 'City Electric & Gas', category: 'UTILITIES', txType: 'EXPENSE', amountCents: 11240, note: 'Winter utility estimate', entryDateEpochMs: now - 6 * day },
    { id: 'sample_tx_8', accountId: 'sample_checking', accountName: 'Main Spending', title: 'Design Consulting Side Project', category: 'FREELANCE', txType: 'INCOME', amountCents: 72000, note: 'Sample freelance milestone', entryDateEpochMs: now - 7 * day },
    { id: 'sample_tx_9', accountId: 'sample_checking', accountName: 'Main Spending', title: 'Pharmacy & Wellness', category: 'HEALTH', txType: 'EXPENSE', amountCents: 4800, note: '', entryDateEpochMs: now - 8 * day },
    { id: 'sample_tx_10', accountId: 'sample_checking', accountName: 'Main Spending', title: 'Weekend Cinema & Dinner', category: 'ENTERTAINMENT', txType: 'EXPENSE', amountCents: 6400, note: '', entryDateEpochMs: now - 9 * day },
  ];
  for (const t of txs) {
    const { id, ...rest } = t;
    batch.set(doc(transactionsCol(uid), id), {
      ...rest,
      userId: uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }

  const budgets = [
    { id: 'sample_b_food', category: 'FOOD', limitCents: 65000 },
    { id: 'sample_b_housing', category: 'HOUSING', limitCents: 175000 },
    { id: 'sample_b_utilities', category: 'UTILITIES', limitCents: 22000 },
    { id: 'sample_b_transport', category: 'TRANSPORT', limitCents: 18000 },
    { id: 'sample_b_ent', category: 'ENTERTAINMENT', limitCents: 20000 },
  ];
  for (const b of budgets) {
    batch.set(doc(budgetsCol(uid), b.id), {
      userId: uid,
      category: b.category,
      limitCents: b.limitCents,
      monthKey: month,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }

  const goals = [
    { id: 'sample_g_emergency', name: 'Emergency Cushion', targetCents: 1500000, savedCents: 1245000, targetDateLabel: 'Mar 2027', iconKey: 'SHIELD' },
    { id: 'sample_g_kyoto', name: 'Autumn Kyoto Trip', targetCents: 420000, savedCents: 218000, targetDateLabel: 'Oct 2027', iconKey: 'FLIGHT' },
    { id: 'sample_g_home', name: 'Studio Desk Upgrade', targetCents: 180000, savedCents: 112000, targetDateLabel: 'May 2027', iconKey: 'HOME' },
  ];
  for (const g of goals) {
    const { id, ...rest } = g;
    batch.set(doc(goalsCol(uid), id), {
      ...rest,
      userId: uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }

  const bills = [
    { id: 'sample_bill_rent', name: 'Apartment Rent', amountCents: 165000, dueDay: 1, category: 'HOUSING', paidMonthKey: month, autopayNote: 'Tracked monthly' },
    { id: 'sample_bill_fiber', name: 'Fiber Internet', amountCents: 6500, dueDay: 14, category: 'UTILITIES', paidMonthKey: '', autopayNote: 'Due mid-month' },
    { id: 'sample_bill_phone', name: 'Mobile Wireless Plan', amountCents: 4500, dueDay: 22, category: 'UTILITIES', paidMonthKey: '', autopayNote: 'Reminder enabled' },
    { id: 'sample_bill_gym', name: 'Community Fitness Club', amountCents: 5200, dueDay: 28, category: 'HEALTH', paidMonthKey: '', autopayNote: 'Monthly renewal' },
  ];
  for (const b of bills) {
    const { id, ...rest } = b;
    batch.set(doc(billsCol(uid), id), {
      ...rest,
      userId: uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }

  await batch.commit();
}

// --- Accounts ---

export async function createAccount(
  uid: string,
  name: string,
  accountType: AccountKind,
  initialBalanceCents: number,
  monthlyLimitCents: number,
  accentHex: string,
): Promise<void> {
  const safeUid = requireUid(uid);
  const cleanName = name.trim().slice(0, 50);
  if (!cleanName) throw new Error('Account name is required.');
  const suffix = String(Math.floor(1000 + Math.random() * 9000));
  await setDoc(doc(accountsCol(safeUid)), {
    userId: safeUid,
    name: cleanName,
    accountType,
    codeSuffix: suffix,
    balanceCents: Math.round(initialBalanceCents),
    monthlyLimitCents: Math.max(0, Math.round(monthlyLimitCents)),
    paused: false,
    accentHex: /^#[0-9A-Fa-f]{6}$/.test(accentHex) ? accentHex : '#0B3B2E',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function toggleAccountPaused(uid: string, accountId: string, paused: boolean): Promise<void> {
  const safeUid = requireUid(uid);
  await updateDoc(doc(accountsCol(safeUid), accountId), {
    paused,
    updatedAt: serverTimestamp(),
  });
}

export async function deleteAccount(uid: string, accountId: string): Promise<void> {
  const safeUid = requireUid(uid);
  await deleteDoc(doc(accountsCol(safeUid), accountId));
}

// --- Transactions ---

export async function recordTransaction(
  uid: string,
  sourceAccount: PlanningAccount,
  destinationAccount: PlanningAccount | null,
  title: string,
  category: LedgerCategoryCode,
  txType: EntryType,
  amountCents: number,
  note: string,
): Promise<void> {
  const safeUid = requireUid(uid);
  const cleanTitle = title.trim().slice(0, 80);
  if (!cleanTitle) throw new Error('Title is required.');
  if (amountCents <= 0) throw new Error('Amount must be greater than zero.');
  if (sourceAccount.paused && txType !== 'INCOME') throw new Error('This planning account is paused.');
  if (txType === 'TRANSFER' && (!destinationAccount || destinationAccount.id === sourceAccount.id)) {
    throw new Error('Pick two distinct planning accounts for an internal move.');
  }

  const batch = writeBatch(firestoreDb);
  const txRef = doc(transactionsCol(safeUid));
  const payload: Record<string, unknown> = {
    userId: safeUid,
    accountId: sourceAccount.id,
    accountName: sourceAccount.name.slice(0, 50),
    title: cleanTitle,
    category: txType === 'TRANSFER' ? 'TRANSFER' : category,
    txType,
    amountCents: Math.round(amountCents),
    note: note.trim().slice(0, 240),
    entryDateEpochMs: Date.now(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  if (txType === 'INCOME') {
    batch.update(doc(accountsCol(safeUid), sourceAccount.id), {
      balanceCents: increment(amountCents),
      updatedAt: serverTimestamp(),
    });
  } else if (txType === 'EXPENSE') {
    batch.update(doc(accountsCol(safeUid), sourceAccount.id), {
      balanceCents: increment(-amountCents),
      updatedAt: serverTimestamp(),
    });
  } else if (destinationAccount) {
    payload.toAccountId = destinationAccount.id;
    payload.toAccountName = destinationAccount.name.slice(0, 50);
    batch.update(doc(accountsCol(safeUid), sourceAccount.id), {
      balanceCents: increment(-amountCents),
      updatedAt: serverTimestamp(),
    });
    batch.update(doc(accountsCol(safeUid), destinationAccount.id), {
      balanceCents: increment(amountCents),
      updatedAt: serverTimestamp(),
    });
  }

  batch.set(txRef, payload);
  await batch.commit();
}

export async function deleteTransaction(
  uid: string,
  tx: LedgerTransaction,
  accountsById: Record<string, PlanningAccount>,
): Promise<void> {
  const safeUid = requireUid(uid);
  const batch = writeBatch(firestoreDb);
  batch.delete(doc(transactionsCol(safeUid), tx.id));
  if (accountsById[tx.accountId]) {
    const delta = tx.txType === 'INCOME' ? -tx.amountCents : tx.amountCents;
    batch.update(doc(accountsCol(safeUid), tx.accountId), {
      balanceCents: increment(delta),
      updatedAt: serverTimestamp(),
    });
  }
  if (tx.txType === 'TRANSFER' && tx.toAccountId && accountsById[tx.toAccountId]) {
    batch.update(doc(accountsCol(safeUid), tx.toAccountId), {
      balanceCents: increment(-tx.amountCents),
      updatedAt: serverTimestamp(),
    });
  }
  await batch.commit();
}

// --- Budgets ---

export async function upsertBudget(
  uid: string,
  category: LedgerCategoryCode,
  limitCents: number,
  existingBudgetId?: string,
): Promise<void> {
  const safeUid = requireUid(uid);
  if (limitCents < 100) throw new Error('Budget limit must be at least 1.00.');
  const month = currentMonthKey();
  if (existingBudgetId) {
    await updateDoc(doc(budgetsCol(safeUid), existingBudgetId), {
      limitCents: Math.round(limitCents),
      monthKey: month,
      updatedAt: serverTimestamp(),
    });
    return;
  }
  const id = `budget_${category.toLowerCase()}_${month}`;
  const ref = doc(budgetsCol(safeUid), id);
  const snap = await getDoc(ref);
  if (snap.exists()) {
    await updateDoc(ref, { limitCents: Math.round(limitCents), updatedAt: serverTimestamp() });
  } else {
    await setDoc(ref, {
      userId: safeUid,
      category,
      limitCents: Math.round(limitCents),
      monthKey: month,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
}

export async function deleteBudget(uid: string, budgetId: string): Promise<void> {
  const safeUid = requireUid(uid);
  await deleteDoc(doc(budgetsCol(safeUid), budgetId));
}

// --- Goals ---

export async function createGoal(
  uid: string,
  name: string,
  targetCents: number,
  savedCents: number,
  targetDateLabel: string,
  iconKey: string,
): Promise<void> {
  const safeUid = requireUid(uid);
  const cleanName = name.trim().slice(0, 60);
  if (!cleanName) throw new Error('Goal name is required.');
  await setDoc(doc(goalsCol(safeUid)), {
    userId: safeUid,
    name: cleanName,
    targetCents: Math.max(100, Math.round(targetCents)),
    savedCents: Math.max(0, Math.round(savedCents)),
    targetDateLabel: targetDateLabel.trim().slice(0, 40),
    iconKey: iconKey || 'SHIELD',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function contributeToGoal(uid: string, goalId: string, deltaCents: number): Promise<void> {
  const safeUid = requireUid(uid);
  await updateDoc(doc(goalsCol(safeUid), goalId), {
    savedCents: increment(Math.round(deltaCents)),
    updatedAt: serverTimestamp(),
  });
}

export async function deleteGoal(uid: string, goalId: string): Promise<void> {
  const safeUid = requireUid(uid);
  await deleteDoc(doc(goalsCol(safeUid), goalId));
}

// --- Bills ---

export async function createBill(
  uid: string,
  name: string,
  amountCents: number,
  dueDay: number,
  category: LedgerCategoryCode,
  autopayNote: string,
): Promise<void> {
  const safeUid = requireUid(uid);
  const cleanName = name.trim().slice(0, 60);
  if (!cleanName) throw new Error('Bill name is required.');
  await setDoc(doc(billsCol(safeUid)), {
    userId: safeUid,
    name: cleanName,
    amountCents: Math.max(1, Math.round(amountCents)),
    dueDay: Math.min(31, Math.max(1, Math.round(dueDay))),
    category,
    paidMonthKey: '',
    autopayNote: autopayNote.trim().slice(0, 60),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function toggleBillPaid(
  uid: string,
  bill: RecurringBill,
  markPaid: boolean,
  chargeAccount?: PlanningAccount,
): Promise<void> {
  const safeUid = requireUid(uid);
  const month = markPaid ? currentMonthKey() : '';
  const batch = writeBatch(firestoreDb);
  batch.update(doc(billsCol(safeUid), bill.id), {
    paidMonthKey: month,
    updatedAt: serverTimestamp(),
  });
  if (markPaid && chargeAccount && !chargeAccount.paused) {
    batch.set(doc(transactionsCol(safeUid)), {
      userId: safeUid,
      accountId: chargeAccount.id,
      accountName: chargeAccount.name.slice(0, 50),
      title: bill.name.slice(0, 80),
      category: bill.category,
      txType: 'EXPENSE',
      amountCents: bill.amountCents,
      note: 'Marked paid from Recurring Bills',
      entryDateEpochMs: Date.now(),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    batch.update(doc(accountsCol(safeUid), chargeAccount.id), {
      balanceCents: increment(-bill.amountCents),
      updatedAt: serverTimestamp(),
    });
  }
  await batch.commit();
}

export async function deleteBill(uid: string, billId: string): Promise<void> {
  const safeUid = requireUid(uid);
  await deleteDoc(doc(billsCol(safeUid), billId));
}
