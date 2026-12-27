export interface AppPalette {
  isDark: boolean;
  primary: string;
  onPrimary: string;
  primaryContainer: string;
  onPrimaryContainer: string;
  secondary: string;
  secondaryContainer: string;
  onSecondaryContainer: string;
  tertiary: string;
  tertiaryContainer: string;
  background: string;
  surface: string;
  surfaceVariant: string;
  card: string;
  cardHigh: string;
  text: string;
  textMuted: string;
  outline: string;
  outlineVariant: string;
  positive: string;
  positiveContainer: string;
  negative: string;
  negativeContainer: string;
  warning: string;
  warningContainer: string;
  heroStart: string;
  heroEnd: string;
  goldSoft: string;
  mintInkOnHero: string;
  mutedMintOnHero: string;
}

export const LightPalette: AppPalette = {
  isDark: false,
  primary: '#0B3B2E',
  onPrimary: '#FFFFFF',
  primaryContainer: '#D5EBE2',
  onPrimaryContainer: '#07291F',
  secondary: '#3E6357',
  secondaryContainer: '#E2EEE9',
  onSecondaryContainer: '#1A312A',
  tertiary: '#9C7628',
  tertiaryContainer: '#F7EBD0',
  background: '#F6F7F4',
  surface: '#FFFFFF',
  surfaceVariant: '#E9EEEB',
  card: '#FFFFFF',
  cardHigh: '#E3EAE5',
  text: '#111C18',
  textMuted: '#53655F',
  outline: '#CFD9D4',
  outlineVariant: '#E1E8E4',
  positive: '#157347',
  positiveContainer: '#DDF3E6',
  negative: '#B43E32',
  negativeContainer: '#FAE5E2',
  warning: '#9F6A0C',
  warningContainer: '#FBF0D5',
  heroStart: '#072820',
  heroEnd: '#0F4033',
  goldSoft: '#E8C97E',
  mintInkOnHero: '#E8F7F1',
  mutedMintOnHero: '#B2D1C6',
};

export const DarkPalette: AppPalette = {
  isDark: true,
  primary: '#7AD6B1',
  onPrimary: '#003828',
  primaryContainer: '#144A3A',
  onPrimaryContainer: '#C5F2DF',
  secondary: '#A9CFC0',
  secondaryContainer: '#1F3830',
  onSecondaryContainer: '#C5F2DF',
  tertiary: '#E8C97E',
  tertiaryContainer: '#533E0E',
  background: '#091411',
  surface: '#0E1D19',
  surfaceVariant: '#132621',
  card: '#132621',
  cardHigh: '#1A322B',
  text: '#E6EFEA',
  textMuted: '#99B0A7',
  outline: '#2B463D',
  outlineVariant: '#1E352E',
  positive: '#56C995',
  positiveContainer: '#12382A',
  negative: '#F08E84',
  negativeContainer: '#3E1C18',
  warning: '#E8C97E',
  warningContainer: '#433210',
  heroStart: '#072820',
  heroEnd: '#0F4033',
  goldSoft: '#E8C97E',
  mintInkOnHero: '#E8F7F1',
  mutedMintOnHero: '#B2D1C6',
};

export const CATEGORY_COLORS: Record<string, string> = {
  HOUSING: '#0B6E54',
  FOOD: '#C79F4D',
  TRANSPORT: '#3B7A8C',
  UTILITIES: '#9E5A47',
  ENTERTAINMENT: '#5C6FA3',
  HEALTH: '#6B8E55',
  SHOPPING: '#8C5B7A',
  SALARY: '#157347',
  FREELANCE: '#0B6E54',
  TRANSFER: '#3E6357',
  OTHER: '#5E716B',
};

export const ACCOUNT_ACCENTS = [
  '#0B3B2E',
  '#157347',
  '#9C7628',
  '#3B7A8C',
  '#5C6FA3',
  '#8C5B7A',
];
