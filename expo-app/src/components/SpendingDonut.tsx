import React from 'react';
import { View, Text, StyleSheet } from 'react-native';
import Svg, { Circle } from 'react-native-svg';
import { AppPalette, CATEGORY_COLORS } from '../theme/colors';
import { formatMoney } from '../types/ledger';

interface SpendingDonutProps {
  items: [string, number][];
  totalCents: number;
  currencyCode: string;
  hideBalances: boolean;
  palette: AppPalette;
  size?: number;
}

export function SpendingDonut({
  items,
  totalCents,
  currencyCode,
  hideBalances,
  palette,
  size = 132,
}: SpendingDonutProps) {
  const strokeWidth = 14;
  const radius = (size - strokeWidth) / 2;
  const circumference = 2 * Math.PI * radius;

  let cumulativeOffset = 0;

  return (
    <View style={[styles.wrap, { width: size, height: size }]}>
      <Svg width={size} height={size}>
        <Circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          stroke={palette.outlineVariant}
          strokeWidth={strokeWidth}
          fill="none"
        />
        {totalCents > 0 &&
          items.map(([cat, amount]) => {
            const fraction = amount / totalCents;
            const dash = fraction * circumference;
            const offset = -cumulativeOffset;
            cumulativeOffset += dash;
            return (
              <Circle
                key={cat}
                cx={size / 2}
                cy={size / 2}
                r={radius}
                stroke={CATEGORY_COLORS[cat] ?? palette.primary}
                strokeWidth={strokeWidth}
                strokeDasharray={`${Math.max(dash - 2, 0)} ${circumference}`}
                strokeDashoffset={offset}
                strokeLinecap="round"
                fill="none"
                rotation={-90}
                origin={`${size / 2}, ${size / 2}`}
              />
            );
          })}
      </Svg>
      <View style={styles.center}>
        <Text style={[styles.label, { color: palette.textMuted }]}>SPENT</Text>
        <Text style={[styles.value, { color: palette.text }]} numberOfLines={1} adjustsFontSizeToFit>
          {formatMoney(totalCents, currencyCode, hideBalances)}
        </Text>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: {
    alignItems: 'center',
    justifyContent: 'center',
  },
  center: {
    position: 'absolute',
    alignItems: 'center',
    paddingHorizontal: 18,
  },
  label: {
    fontSize: 10,
    fontWeight: '700',
    letterSpacing: 0.8,
  },
  value: {
    fontSize: 15,
    fontWeight: '700',
    marginTop: 2,
  },
});
