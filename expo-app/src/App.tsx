import React, { useState } from 'react';
import { ActivityIndicator, useColorScheme, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { NavigationContainer } from '@react-navigation/native';
import { createBottomTabNavigator } from '@react-navigation/bottom-tabs';
import { Ionicons } from '@expo/vector-icons';
import { DarkPalette, LightPalette } from './theme/colors';
import { AuthProvider, useAuth } from './context/AuthContext';
import { LedgerProvider, useLedger } from './context/LedgerContext';
import { EntryType } from './types/ledger';
import { LandingScreen } from './screens/LandingScreen';
import { AuthScreen } from './screens/AuthScreen';
import { OverviewScreen } from './screens/OverviewScreen';
import { ActivityScreen } from './screens/ActivityScreen';
import { WalletsScreen } from './screens/WalletsScreen';
import { PlanScreen } from './screens/PlanScreen';
import { ProfileScreen } from './screens/ProfileScreen';
import { EntryModal } from './components/EntryModal';
import {
  NewAccountModal,
  NewBillModal,
  NewBudgetModal,
  NewGoalModal,
} from './components/QuickModals';

const Tab = createBottomTabNavigator();

function AuthenticatedApp() {
  const { user } = useAuth();
  const { snapshot } = useLedger();
  const systemScheme = useColorScheme();
  const themeMode = snapshot.profile?.themeMode ?? 'SYSTEM';
  const useDark = themeMode === 'DARK' || (themeMode === 'SYSTEM' && systemScheme === 'dark');
  const palette = useDark ? DarkPalette : LightPalette;

  const [entryVisible, setEntryVisible] = useState(false);
  const [entryType, setEntryType] = useState<EntryType>('EXPENSE');
  const [accountVisible, setAccountVisible] = useState(false);
  const [budgetVisible, setBudgetVisible] = useState(false);
  const [goalVisible, setGoalVisible] = useState(false);
  const [billVisible, setBillVisible] = useState(false);

  const openEntry = (type: EntryType) => {
    setEntryType(type);
    setEntryVisible(true);
  };

  return (
    <>
      <StatusBar style={useDark ? 'light' : 'dark'} />
      <NavigationContainer>
        <Tab.Navigator
          screenOptions={({ route }) => ({
            headerShown: false,
            tabBarActiveTintColor: palette.primary,
            tabBarInactiveTintColor: palette.textMuted,
            tabBarStyle: {
              backgroundColor: palette.surface,
              borderTopColor: palette.outlineVariant,
              height: 66,
              paddingBottom: 10,
              paddingTop: 6,
            },
            tabBarIcon: ({ color, size, focused }) => {
              const map: Record<string, [keyof typeof Ionicons.glyphMap, keyof typeof Ionicons.glyphMap]> = {
                Overview: ['home', 'home-outline'],
                Activity: ['receipt', 'receipt-outline'],
                Wallets: ['wallet', 'wallet-outline'],
                Plan: ['flag', 'flag-outline'],
                Profile: ['person', 'person-outline'],
              };
              const pair = map[route.name] ?? ['ellipse', 'ellipse-outline'];
              return <Ionicons name={focused ? pair[0] : pair[1]} size={size} color={color} />;
            },
          })}
        >
          <Tab.Screen name="Overview">
            {({ navigation }) => (
              <OverviewScreen
                palette={palette}
                userName={user?.displayName ?? 'Planner'}
                onOpenEntry={openEntry}
                onOpenGoal={() => setGoalVisible(true)}
                onOpenBill={() => setBillVisible(true)}
                onOpenActivity={() => navigation.navigate('Activity')}
                onOpenWallets={() => navigation.navigate('Wallets')}
              />
            )}
          </Tab.Screen>
          <Tab.Screen name="Activity">
            {() => <ActivityScreen palette={palette} onOpenAdd={() => openEntry('EXPENSE')} />}
          </Tab.Screen>
          <Tab.Screen name="Wallets">
            {() => (
              <WalletsScreen
                palette={palette}
                onOpenNewAccount={() => setAccountVisible(true)}
                onOpenNewBudget={() => setBudgetVisible(true)}
              />
            )}
          </Tab.Screen>
          <Tab.Screen name="Plan">
            {() => (
              <PlanScreen
                palette={palette}
                onCreateGoal={() => setGoalVisible(true)}
                onCreateBill={() => setBillVisible(true)}
              />
            )}
          </Tab.Screen>
          <Tab.Screen name="Profile">
            {() => <ProfileScreen palette={palette} />}
          </Tab.Screen>
        </Tab.Navigator>
      </NavigationContainer>

      <EntryModal
        visible={entryVisible}
        initialType={entryType}
        palette={palette}
        onClose={() => setEntryVisible(false)}
      />
      <NewAccountModal visible={accountVisible} palette={palette} onClose={() => setAccountVisible(false)} />
      <NewBudgetModal visible={budgetVisible} palette={palette} onClose={() => setBudgetVisible(false)} />
      <NewGoalModal visible={goalVisible} palette={palette} onClose={() => setGoalVisible(false)} />
      <NewBillModal visible={billVisible} palette={palette} onClose={() => setBillVisible(false)} />
    </>
  );
}

function RootRouter() {
  const { user, initializing } = useAuth();
  const [showAuth, setShowAuth] = useState(false);

  if (initializing) {
    return (
      <View style={{ flex: 1, backgroundColor: '#061510', alignItems: 'center', justifyContent: 'center' }}>
        <StatusBar style="light" />
        <ActivityIndicator size="large" color="#E8C97E" />
      </View>
    );
  }

  if (!user) {
    return (
      <>
        <StatusBar style="light" />
        {showAuth ? (
          <AuthScreen onBack={() => setShowAuth(false)} />
        ) : (
          <LandingScreen onOpenLogin={() => setShowAuth(true)} />
        )}
      </>
    );
  }

  return (
    <LedgerProvider>
      <AuthenticatedApp />
    </LedgerProvider>
  );
}

export default function App() {
  return (
    <SafeAreaProvider>
      <AuthProvider>
        <RootRouter />
      </AuthProvider>
    </SafeAreaProvider>
  );
}
