import React, { useRef, useState } from 'react';
import {
  Dimensions,
  FlatList,
  NativeScrollEvent,
  NativeSyntheticEvent,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
} from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { SafeAreaView } from 'react-native-safe-area-context';
import { NovaLogoMark } from '../components/NovaLogoMark';

const { width: SCREEN_WIDTH } = Dimensions.get('window');

interface Slide {
  key: string;
  icon: keyof typeof Ionicons.glyphMap;
  chip: string;
  headline: string;
  subtitle: string;
}

const SLIDES: Slide[] = [
  {
    key: 'wallets',
    icon: 'wallet-outline',
    chip: 'Smart Wallets',
    headline: 'Money clarity,\nreimagined.',
    subtitle: 'Organize virtual wallets, budgets, and daily spending in one calm mobile space.',
  },
  {
    key: 'insights',
    icon: 'analytics-outline',
    chip: 'Live Insights',
    headline: 'Know every\ndollar moved.',
    subtitle: 'See monthly cashflow, category limits, and balances update the moment you log.',
  },
  {
    key: 'sync',
    icon: 'shield-checkmark-outline',
    chip: 'Private Sync',
    headline: 'Goals and bills,\nalways on track.',
    subtitle: 'Track savings rings and bill reminders backed privately by Google Sign-In.',
  },
];

export function LandingScreen({ onOpenLogin }: { onOpenLogin: () => void }) {
  const [activeIndex, setActiveIndex] = useState(0);
  const listRef = useRef<FlatList<Slide>>(null);

  const onMomentumEnd = (e: NativeScrollEvent) => {
    const idx = Math.round(e.contentOffset.x / SCREEN_WIDTH);
    setActiveIndex(Math.max(0, Math.min(SLIDES.length - 1, idx)));
  };

  return (
    <LinearGradient
      colors={['#0F3D2F', '#09261E', '#04100C']}
      locations={[0, 0.55, 1]}
      style={styles.container}
    >
      {/* Decorative soft editorial glow orbs */}
      <View style={styles.orbTop} />
      <View style={styles.orbGold} />

      <SafeAreaView style={styles.safeArea}>
        {/* Floating minimal brand header */}
        <View style={styles.header}>
          <View style={styles.brandRow}>
            <NovaLogoMark size={34} />
            <Text style={styles.brandName}>Nova Bank</Text>
          </View>
          <View style={styles.badge}>
            <Text style={styles.badgeText}>PLANNING</Text>
          </View>
        </View>

        {/* Visual center hero glass emblem */}
        <View style={styles.heroVisual}>
          <View style={styles.glassRingOuter}>
            <View style={styles.glassRingInner}>
              <Ionicons
                name={SLIDES[activeIndex].icon}
                size={52}
                color="#E8C97E"
              />
            </View>
          </View>
        </View>

        {/* Bottom Figma-style swipeable stack */}
        <View style={styles.bottomStack}>
          <FlatList
            ref={listRef}
            data={SLIDES}
            keyExtractor={(s) => s.key}
            horizontal
            pagingEnabled
            showsHorizontalScrollIndicator={false}
            onMomentumScrollEnd={(e: NativeSyntheticEvent<NativeScrollEvent>) =>
              onMomentumEnd(e.nativeEvent)
            }
            renderItem={({ item }) => (
              <View style={[styles.slide, { width: SCREEN_WIDTH }]}>
                <View style={styles.chip}>
                  <Ionicons name={item.icon} size={14} color="#E8C97E" />
                  <Text style={styles.chipText}>{item.chip}</Text>
                </View>
                <Text style={styles.headline}>{item.headline}</Text>
                <Text style={styles.subtitle}>{item.subtitle}</Text>
              </View>
            )}
          />

          <View style={styles.dotsRow}>
            {SLIDES.map((s, idx) => (
              <View
                key={s.key}
                style={[styles.dot, idx === activeIndex ? styles.dotActive : styles.dotInactive]}
              />
            ))}
          </View>

          <View style={styles.ctaGroup}>
            <TouchableOpacity
              activeOpacity={0.88}
              onPress={onOpenLogin}
              style={styles.primaryCta}
              accessibilityRole="button"
              accessibilityLabel="Get Started"
            >
              <Text style={styles.primaryCtaText}>Get Started</Text>
              <Ionicons name="arrow-forward" size={18} color="#061A14" />
            </TouchableOpacity>

            <TouchableOpacity
              activeOpacity={0.85}
              onPress={onOpenLogin}
              style={styles.secondaryCta}
              accessibilityRole="button"
              accessibilityLabel="Log in"
            >
              <Text style={styles.secondaryCtaText}>Log in</Text>
            </TouchableOpacity>

            <Text style={styles.footnote}>
              Personal planning ledger · No real bank links
            </Text>
          </View>
        </View>
      </SafeAreaView>
    </LinearGradient>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  orbTop: {
    position: 'absolute',
    top: -60,
    right: -40,
    width: 260,
    height: 260,
    borderRadius: 130,
    backgroundColor: 'rgba(122, 214, 177, 0.12)',
  },
  orbGold: {
    position: 'absolute',
    top: 190,
    left: -70,
    width: 210,
    height: 210,
    borderRadius: 105,
    backgroundColor: 'rgba(232, 201, 126, 0.09)',
  },
  safeArea: {
    flex: 1,
    justifyContent: 'space-between',
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 24,
    paddingTop: 12,
  },
  brandRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
  },
  brandName: {
    color: '#E8F7F1',
    fontSize: 20,
    fontWeight: '700',
    letterSpacing: -0.3,
  },
  badge: {
    backgroundColor: 'rgba(0,0,0,0.32)',
    borderColor: 'rgba(255,255,255,0.20)',
    borderWidth: 1,
    borderRadius: 999,
    paddingHorizontal: 12,
    paddingVertical: 6,
  },
  badgeText: {
    color: '#E8C97E',
    fontSize: 10,
    fontWeight: '700',
    letterSpacing: 1,
  },
  heroVisual: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
  glassRingOuter: {
    width: 176,
    height: 176,
    borderRadius: 88,
    borderWidth: 1,
    borderColor: 'rgba(232, 201, 126, 0.28)',
    backgroundColor: 'rgba(255, 255, 255, 0.04)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  glassRingInner: {
    width: 122,
    height: 122,
    borderRadius: 61,
    borderWidth: 1,
    borderColor: 'rgba(255, 255, 255, 0.16)',
    backgroundColor: 'rgba(11, 59, 46, 0.55)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  bottomStack: {
    paddingBottom: 18,
  },
  slide: {
    paddingHorizontal: 24,
    gap: 12,
  },
  chip: {
    alignSelf: 'flex-start',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: 'rgba(255,255,255,0.12)',
    borderColor: 'rgba(255,255,255,0.18)',
    borderWidth: 1,
    borderRadius: 999,
    paddingHorizontal: 12,
    paddingVertical: 6,
  },
  chipText: {
    color: '#E8F7F1',
    fontSize: 12,
    fontWeight: '600',
  },
  headline: {
    color: '#E8F7F1',
    fontSize: 38,
    lineHeight: 42,
    fontWeight: '800',
    letterSpacing: -1.1,
  },
  subtitle: {
    color: 'rgba(178, 209, 198, 0.92)',
    fontSize: 15,
    lineHeight: 22,
  },
  dotsRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
    paddingHorizontal: 24,
    marginTop: 18,
    marginBottom: 22,
  },
  dot: {
    height: 7,
    borderRadius: 4,
  },
  dotActive: {
    width: 28,
    backgroundColor: '#E8C97E',
  },
  dotInactive: {
    width: 7,
    backgroundColor: 'rgba(255,255,255,0.3)',
  },
  ctaGroup: {
    paddingHorizontal: 24,
    gap: 11,
  },
  primaryCta: {
    height: 56,
    borderRadius: 999,
    backgroundColor: '#ECF8F3',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
  },
  primaryCtaText: {
    color: '#061A14',
    fontSize: 15,
    fontWeight: '700',
  },
  secondaryCta: {
    height: 54,
    borderRadius: 999,
    backgroundColor: 'rgba(255,255,255,0.10)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.24)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  secondaryCtaText: {
    color: '#E8F7F1',
    fontSize: 15,
    fontWeight: '600',
  },
  footnote: {
    color: 'rgba(178, 209, 198, 0.65)',
    fontSize: 12,
    textAlign: 'center',
    marginTop: 6,
  },
});
