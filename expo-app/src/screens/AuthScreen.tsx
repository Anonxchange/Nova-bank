import React from 'react';
import {
  ActivityIndicator,
  ScrollView,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
} from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { SafeAreaView } from 'react-native-safe-area-context';
import { GoogleMark } from '../components/GoogleMark';
import { NovaLogoMark } from '../components/NovaLogoMark';
import { useAuth } from '../context/AuthContext';

export function AuthScreen({ onBack }: { onBack: () => void }) {
  const { signingIn, authError, signInWithGoogle } = useAuth();

  return (
    <LinearGradient colors={['#051A14', '#0A3126', '#061B15']} style={styles.root}>
      <SafeAreaView style={styles.safeTop} edges={['top']}>
        <View style={styles.topZone}>
          <View style={styles.topBar}>
            <TouchableOpacity
              onPress={onBack}
              style={styles.backBtn}
              accessibilityRole="button"
              accessibilityLabel="Back to home"
            >
              <Ionicons name="arrow-back" size={20} color="#E8F7F1" />
            </TouchableOpacity>
            <View style={styles.brandRow}>
              <NovaLogoMark size={30} />
              <Text style={styles.brandName}>Nova Bank</Text>
            </View>
          </View>

          <View style={styles.heroCopy}>
            <Text style={styles.eyebrow}>WELCOME BACK</Text>
            <Text style={styles.heroTitle}>{'Sign in to\nyour ledger.'}</Text>
            <Text style={styles.heroSub}>
              One-tap encrypted access via your Google account.
            </Text>
          </View>
        </View>
      </SafeAreaView>

      {/* Elevated ivory Figma-style bottom sheet */}
      <View style={styles.sheet}>
        <ScrollView
          contentContainerStyle={styles.sheetContent}
          showsVerticalScrollIndicator={false}
        >
          <View style={styles.handle} />

          <View style={styles.headingBlock}>
            <Text style={styles.sheetTitle}>Secure sign-in</Text>
            <Text style={styles.sheetSub}>
              Continue with Google to sync your wallets, budgets, goals, and bills across Android and iOS.
            </Text>
          </View>

          {authError ? (
            <View style={styles.errorBox}>
              <Ionicons name="alert-circle-outline" size={20} color="#B43E32" />
              <Text style={styles.errorText}>{authError}</Text>
            </View>
          ) : null}

          <TouchableOpacity
            onPress={signInWithGoogle}
            disabled={signingIn}
            activeOpacity={0.85}
            style={styles.googleBtn}
            accessibilityRole="button"
            accessibilityLabel="Continue with Google"
          >
            {signingIn ? (
              <>
                <ActivityIndicator color="#0B3B2E" size="small" />
                <Text style={styles.googleBtnText}>Signing in...</Text>
              </>
            ) : (
              <>
                <GoogleMark size={22} />
                <Text style={styles.googleBtnText}>Continue with Google</Text>
              </>
            )}
          </TouchableOpacity>

          <View style={styles.dividerRow}>
            <View style={styles.dividerLine} />
            <Text style={styles.dividerLabel}>BUILT-IN PROTECTION</Text>
            <View style={styles.dividerLine} />
          </View>

          <View style={styles.assuranceRow}>
            <AssuranceTile icon="shield-outline" label={'Private\nIsolation'} />
            <AssuranceTile icon="cloud-done-outline" label={'Instant\nCloud Sync'} />
            <AssuranceTile icon="lock-closed-outline" label={'No Bank\nPasswords'} />
          </View>

          <View style={styles.noticeBox}>
            <Ionicons name="shield-checkmark" size={18} color="#07291F" />
            <Text style={styles.noticeText}>
              Authenticated via Google OAuth & Firebase Auth. Nova Bank tracks simulated virtual balances for personal planning only — no real bank links or transfers.
            </Text>
          </View>

          <TouchableOpacity onPress={onBack} style={styles.backLink}>
            <Text style={styles.backLinkText}>Back to Welcome</Text>
          </TouchableOpacity>
        </ScrollView>
      </View>
    </LinearGradient>
  );
}

function AssuranceTile({ icon, label }: { icon: keyof typeof Ionicons.glyphMap; label: string }) {
  return (
    <View style={styles.tile}>
      <View style={styles.tileIconWrap}>
        <Ionicons name={icon} size={18} color="#0B3B2E" />
      </View>
      <Text style={styles.tileLabel}>{label}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  safeTop: {},
  topZone: {
    paddingHorizontal: 24,
    paddingTop: 12,
    paddingBottom: 28,
  },
  topBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  backBtn: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: 'rgba(255,255,255,0.12)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.20)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  brandRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  brandName: {
    color: '#E8F7F1',
    fontSize: 16,
    fontWeight: '700',
  },
  heroCopy: {
    marginTop: 28,
    gap: 8,
  },
  eyebrow: {
    color: '#E8C97E',
    fontSize: 11,
    fontWeight: '700',
    letterSpacing: 1.2,
  },
  heroTitle: {
    color: '#E8F7F1',
    fontSize: 36,
    lineHeight: 40,
    fontWeight: '800',
    letterSpacing: -1,
  },
  heroSub: {
    color: '#B2D1C6',
    fontSize: 14,
  },
  sheet: {
    flex: 1,
    backgroundColor: '#F6F7F4',
    borderTopLeftRadius: 32,
    borderTopRightRadius: 32,
    overflow: 'hidden',
  },
  sheetContent: {
    paddingHorizontal: 24,
    paddingTop: 14,
    paddingBottom: 36,
    gap: 18,
  },
  handle: {
    width: 40,
    height: 4,
    borderRadius: 2,
    backgroundColor: '#CAD4CF',
    alignSelf: 'center',
  },
  headingBlock: {
    gap: 4,
    marginTop: 4,
  },
  sheetTitle: {
    fontSize: 24,
    fontWeight: '700',
    color: '#111C18',
    letterSpacing: -0.4,
  },
  sheetSub: {
    fontSize: 14,
    lineHeight: 20,
    color: '#53655F',
  },
  errorBox: {
    flexDirection: 'row',
    gap: 10,
    padding: 14,
    borderRadius: 16,
    backgroundColor: '#FAE5E2',
    alignItems: 'center',
  },
  errorText: {
    flex: 1,
    color: '#6B1E17',
    fontSize: 13,
    lineHeight: 18,
  },
  googleBtn: {
    height: 58,
    borderRadius: 18,
    backgroundColor: '#FFFFFF',
    borderWidth: 1.2,
    borderColor: '#D5DFDA',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 12,
    shadowColor: '#000',
    shadowOpacity: 0.05,
    shadowRadius: 8,
    shadowOffset: { width: 0, height: 2 },
    elevation: 2,
  },
  googleBtnText: {
    color: '#111C18',
    fontSize: 16,
    fontWeight: '600',
  },
  dividerRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  dividerLine: {
    flex: 1,
    height: 1,
    backgroundColor: '#DCE4E0',
  },
  dividerLabel: {
    color: '#6B7D77',
    fontSize: 10,
    fontWeight: '700',
    letterSpacing: 0.8,
  },
  assuranceRow: {
    flexDirection: 'row',
    gap: 10,
  },
  tile: {
    flex: 1,
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    borderWidth: 1,
    borderColor: '#E3EAE6',
    paddingVertical: 14,
    paddingHorizontal: 8,
    alignItems: 'center',
    gap: 8,
  },
  tileIconWrap: {
    width: 34,
    height: 34,
    borderRadius: 17,
    backgroundColor: '#D5EBE2',
    alignItems: 'center',
    justifyContent: 'center',
  },
  tileLabel: {
    fontSize: 11,
    lineHeight: 14,
    fontWeight: '600',
    color: '#1F2D28',
    textAlign: 'center',
  },
  noticeBox: {
    flexDirection: 'row',
    gap: 10,
    padding: 14,
    borderRadius: 18,
    backgroundColor: 'rgba(213, 235, 226, 0.72)',
  },
  noticeText: {
    flex: 1,
    fontSize: 12,
    lineHeight: 17,
    color: '#07291F',
  },
  backLink: {
    alignSelf: 'center',
    paddingVertical: 12,
    paddingHorizontal: 20,
    marginTop: 4,
  },
  backLinkText: {
    color: '#0B3B2E',
    fontSize: 14,
    fontWeight: '600',
  },
});
