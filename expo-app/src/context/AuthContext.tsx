import React, { createContext, useContext, useEffect, useState } from 'react';
import {
  GoogleAuthProvider,
  User,
  onAuthStateChanged,
  signInWithCredential,
  signOut as firebaseSignOut,
} from 'firebase/auth';
import * as Google from 'expo-auth-session/providers/google';
import * as WebBrowser from 'expo-web-browser';
import { firebaseAuth, isFirebaseConfigured } from '../services/firebase';
import { ensureProfileAndSeed } from '../services/ledgerRepository';

WebBrowser.maybeCompleteAuthSession();

interface AuthContextValue {
  user: User | null;
  initializing: boolean;
  signingIn: boolean;
  authError: string | null;
  clearError: () => void;
  signInWithGoogle: () => Promise<void>;
  signOut: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [initializing, setInitializing] = useState(true);
  const [signingIn, setSigningIn] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);

  const [request, response, promptAsync] = Google.useIdTokenAuthRequest({
    clientId: process.env.EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID,
    iosClientId: process.env.EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID,
    androidClientId: process.env.EXPO_PUBLIC_GOOGLE_ANDROID_CLIENT_ID,
  });

  useEffect(() => {
    const unsub = onAuthStateChanged(firebaseAuth, async (nextUser) => {
      setUser(nextUser);
      if (nextUser) {
        try {
          await ensureProfileAndSeed(nextUser.uid, nextUser.displayName ?? 'Planner');
        } catch (err) {
          console.warn('Profile seed warning:', err);
        }
      }
      setInitializing(false);
    });
    return unsub;
  }, []);

  useEffect(() => {
    if (!response) return;
    if (response.type === 'success') {
      const idToken = response.params?.id_token;
      if (!idToken) {
        setAuthError('Google sign-in did not return an ID token.');
        setSigningIn(false);
        return;
      }
      const credential = GoogleAuthProvider.credential(idToken);
      signInWithCredential(firebaseAuth, credential)
        .catch((err: Error) => setAuthError(err.message))
        .finally(() => setSigningIn(false));
    } else if (response.type === 'error') {
      setAuthError(response.error?.message ?? 'Google sign-in failed.');
      setSigningIn(false);
    } else {
      setSigningIn(false);
    }
  }, [response]);

  const signInWithGoogle = async () => {
    setAuthError(null);
    if (!isFirebaseConfigured) {
      setAuthError(
        'Missing Firebase config. Copy .env.example to .env and add your EXPO_PUBLIC_FIREBASE_* and Google OAuth client IDs.',
      );
      return;
    }
    if (!request) {
      setAuthError('Google OAuth is not ready yet. Check your EXPO_PUBLIC_GOOGLE_* client IDs in .env.');
      return;
    }
    setSigningIn(true);
    try {
      await promptAsync();
    } catch (err) {
      setAuthError(err instanceof Error ? err.message : 'Unable to start Google sign-in.');
      setSigningIn(false);
    }
  };

  const signOut = async () => {
    await firebaseSignOut(firebaseAuth);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        initializing,
        signingIn,
        authError,
        clearError: () => setAuthError(null),
        signInWithGoogle,
        signOut,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
