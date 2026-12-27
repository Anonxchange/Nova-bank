export type CurrencyCode = 'USD' | 'EUR' | 'GBP' | 'CAD' | 'AUD';
export type ThemeMode = 'SYSTEM' | 'LIGHT' | 'DARK';
export type AccountKind = 'CHECKING' | 'SAVINGS' | 'ENVELOPE' | 'RESERVE';
export type EntryType = 'INCOME' | 'EXPENSE' | 'TRANSFER';
export type LedgerCategoryCode =
  | 'SALARY'
  | 'FREELANCE'
  | 'HOUSING'
  | 'FOOD'
  | 'TRANSPORT'
  | 'UTILITIES'
  | 'ENTERTAINMENT'
  | 'HEALTH'
  | 'SHOPPING'
  | 'TRANSFER'
  | 'OTHER';

export const CURRENCY_OPTIONS: { code: CurrencyCode; symbol: string; label: string }[] = [
  { code: 'USD', symbol: '$', label: 'US Dollar' },
  { code: 'EUR', symbol: '€', label: 'Euro' },
  { code: 'GBP', symbol: '£', label: 'British Pound' },
  { code: 'CAD', symbol: 'CA$', label: 'Canadian Dollar' },
  { code: 'AUD', symbol: 'A$', label: 'Australian Dollar' },
];

export const ACCOUNT_KINDS: { code: AccountKind; label: string }[] = [
  { code: 'CHECKING', label: 'Everyday' },
  { code: 'SAVINGS', label: 'Savings' },
  { code: 'ENVELOPE', label: 'Envelope' },
  { code: 'RESERVE', label: 'Reserve' },
];

export const EXPENSE_CATEGORIES: { code: LedgerCategoryCode; label: string }[] = [
  { code: 'HOUSING', label: 'Housing' },
  { code: 'FOOD', label: 'Dining & Food' },
  { code: 'TRANSPORT', label: 'Transport' },
  { code: 'UTILITIES', label: 'Utilities' },
  { code: 'ENTERTAINMENT', label: 'Leisure' },
  { code: 'HEALTH', label: 'Health' },
  { code: 'SHOPPING', label: 'Shopping' },
  { code: 'OTHER', label: 'Other' },
];

export const INCOME_CATEGORIES: { code: LedgerCategoryCode; label: string }[] = [
  { code: 'SALARY', label: 'Salary' },
  { code: 'FREELANCE', label: 'Freelance' },
  { code: 'OTHER', label: 'Other' },
];

export const CATEGORY_LABELS: Record<string, string> = {
  SALARY: 'Salary',
  FREELANCE: 'Freelance',
  HOUSING: 'Housing',
  FOOD: 'Dining & Food',
  TRANSPORT: 'Transport',
  UTILITIES: 'Utilities',
  ENTERTAINMENT: 'Leisure',
  HEALTH: 'Health',
  SHOPPING: 'Shopping',
  TRANSFER: 'Transfer',
  OTHER: 'Other',
};

export interface UserProfile {
  id: string;
  userId: string;
  displayName: string;
  currencyCode: CurrencyCode;
  themeMode: ThemeMode;
  hideBalances: boolean;
  sampleSeeded: boolean;
}

export interface PlanningAccount {
  id: string;
  userId: string;
  name: string;
  accountType: AccountKind;
  codeSuffix: string;
  balanceCents: number;
  monthlyLimitCents: number;
  paused: boolean;
  accentHex: string;
}

export interface LedgerTransaction {
  id: string;
  userId: string;
  accountId: string;
  accountName: string;
  toAccountId?: string | null;
  toAccountName?: string | null;
  title: string;
  category: LedgerCategoryCode;
  txType: EntryType;
  amountCents: number;
  note: string;
  entryDateEpochMs: number;
}

export interface CategoryBudget {
  id: string;
  userId: string;
  category: LedgerCategoryCode;
  limitCents: number;
  monthKey: string;
}

export interface SavingsGoal {
  id: string;
  userId: string;
  name: string;
  targetCents: number;
  savedCents: number;
  targetDateLabel: string;
  iconKey: string;
}

export interface RecurringBill {
  id: string;
  userId: string;
  name: string;
  amountCents: number;
  dueDay: number;
  category: LedgerCategoryCode;
  paidMonthKey: string;
  autopayNote: string;
}

export interface LedgerSnapshot {
  profile: UserProfile | null;
  accounts: PlanningAccount[];
  transactions: LedgerTransaction[];
  budgets: CategoryBudget[];
  goals: SavingsGoal[];
  bills: RecurringBill[];
  totalBalanceCents: number;
  monthlyIncomeCents: number;
  monthlyExpenseCents: number;
  spendingByCategory: Record<string, number>;
}

export function currentMonthKey(epochMs: number = Date.now()): string {
  const d = new Date(epochMs);
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  return `${year}-${month}`;
}

export function formatMoney(
  cents: number,
  currencyCode: string = 'USD',
  masked: boolean = false,
  showPlus: boolean = false,
): string {
  if (masked) return '••••••';
  const value = Math.abs(cents) / 100;
  let formatted: string;
  try {
    formatted = new Intl.NumberFormat('en-US', {
      style: 'currency',
      currency: currencyCode,
    }).format(value);
  } catch {
    formatted = `$${value.toFixed(2)}`;
  }
  if (cents < 0) return `-${formatted}`;
  if (showPlus && cents > 0) return `+${formatted}`;
  return formatted;
}

export function parseAmountToCents(raw: string): number | null {
  const cleaned = raw.trim().replace(/[,\$€£]/g, '');
  if (!cleaned) return null;
  const parsed = Number(cleaned);
  if (!Number.isFinite(parsed)) return null;
  return Math.round(parsed * 100);
}

export function formatDayHeader(epochMs: number): string {
  const target = new Date(epochMs);
  const today = new Date();
  const yesterday = new Date();
  yesterday.setDate(today.getDate() - 1);

  const sameDay = (a: Date, b: Date) =>
    a.getFullYear() === b.getFullYear() &&
    a.getMonth() === b.getMonth() &&
    a.getDate() === b.getDate();

  if (sameDay(target, today)) return 'Today';
  if (sameDay(target, yesterday)) return 'Yesterday';
  return target.toLocaleDateString('en-US', {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
  });
}

export function formatShortTime(epochMs: number): string {
  return new Date(epochMs).toLocaleString('en-US', {
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

export function accountKindLabel(kind: string): string {
  return ACCOUNT_KINDS.find((k) => k.code === kind)?.label ?? 'Everyday';
}
