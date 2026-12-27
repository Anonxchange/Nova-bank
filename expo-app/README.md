# Nova Bank (React Native + Expo)

Cross-platform **React Native + Expo (TypeScript)** port of **Nova Bank**, sharing the exact same Firebase Firestore project, named database ID, and personal-planning schema as the native Android app in the parent directory.

> **Note:** AI Studio's preview emulator only runs the native Android (Kotlin + Jetpack Compose) project in the root folder. This `expo-app/` folder is completely standalone so you can run it on **Android, iOS, and Web** with Expo, and build both **APK/AAB** and **iOS** binaries via EAS Build.

## 1. Install & Configure

```bash
cd expo-app
npm install
cp .env.example .env
```

Fill in `.env` with your Firebase **Web App** config (`coral-shoreline-475419-s9`) and your Google OAuth Client IDs (Web, Android, iOS) from Google Cloud Console.

Make sure your Firebase Firestore database ID stays set to:
```
EXPO_PUBLIC_FIRESTORE_DATABASE_ID=ai-studio-android-reactnat-0b9e2e9e-bd4d-4b84-9937-4bcd7f9bc483
```

## 2. Run Locally

```bash
npx expo start
```

Press `a` for Android, `i` for iOS Simulator (macOS), or scan the QR code with **Expo Go**.

## 3. Build an Installable Android APK (No Android Studio Needed)

```bash
npm install -g eas-cli
eas login
npm run build:android:apk
```

EAS builds the raw `.apk` in the cloud and gives you a direct download link!

## 4. Build for Google Play (.aab) and Apple App Store (.ipa)

```bash
# Android App Bundle for Play Console
npm run build:android:aab

# iOS build (requires Apple Developer Program membership)
npm run build:ios

# Both at once
npm run build:all
```

## Optional: Reuse the Android Visual Assets

The generated images from the Android app live at:
- `../app/src/main/res/drawable/img_landing_person_1798367886833.jpg`
- `../app/src/main/res/drawable/img_auth_hero_1798366838737.jpg`
- `../app/src/main/res/drawable/img_card_texture_1798366875670.jpg`
- `../app/src/main/res/drawable/ic_clearledger_mark_1798366835939.jpg`

You can copy those into `expo-app/assets/` and swap them into `LandingScreen.tsx`, `AuthScreen.tsx`, `OverviewScreen.tsx`, and `app.json` (`icon`, `android.adaptiveIcon.foregroundImage`).

## Store Review Heads-Up

- **App Store (iOS):** Apple requires **Sign in with Apple** whenever an app offers a third-party sign-in like Google Sign-In.
- **Financial branding:** Both Google Play and Apple scrutinize the word **"Bank"**—keep the positioning focused on personal budgeting/planning (or rename the listing before submitting).
