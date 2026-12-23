# BECOMÉ

### Become the person you envision.

BECOMÉ is a personal growth and life-management Android application designed to help people organise their lives, build meaningful habits, manage finances, improve wellbeing and stay intentional about their goals.

More than a productivity app, BECOMÉ brings personal development, planning, wellness, financial awareness and self-reflection into one cohesive experience.

---

## Overview

BECOMÉ helps users turn their ambitions into practical daily actions through a personalised dashboard, intelligent planning tools and progress tracking.

The application combines a premium Material 3 interface with Firebase-powered data management and Android device integrations.

## Features

### Personal Growth & Goals
- Personal vision board and yearly planning.
- Goal creation and progress tracking.
- Habit building and daily routines.
- Personal development tracking.
- Annual reviews and archived yearly progress.
- Start My 2027 onboarding experience.

### Productivity & Planning
- Daily priorities and task management.
- Interactive planner.
- Focus timer and productivity sessions.
- Quick Add functionality.
- Reminders and scheduled notifications.
- Android Calendar integration.

### Wellness & Fitness
- Automatic step tracking using supported Android sensors.
- Daily step targets and progress.
- Weekly and monthly activity trends.
- Sleep and wellness tracking.
- Personal wellness goals.

### Finance & M-Pesa
- Personal finance dashboard using KES.
- M-Pesa transaction confirmation sharing.
- Transaction parsing and categorisation.
- Duplicate transaction detection.
- PDF and CSV statement imports for reconciliation.
- Budget management.
- Savings goals.
- Bills and debt tracking.
- Spending analytics and financial insights.

**M-Pesa integration note:** BECOMÉ does not currently provide a direct live personal M-Pesa wallet connection. Transactions can be captured through supported confirmation-sharing workflows and statement imports.

### AI Personal Coach
- Personalised growth guidance.
- Goal-oriented insights.
- Brain Dump organisation.
- Productivity and reflection support.
- Weekly and monthly progress summaries.

### Security & Privacy
- Google Sign-In.
- Firebase Authentication.
- Per-user Firestore data isolation.
- Biometric app lock.
- Privacy PIN fallback.
- Private notification previews.
- Secure financial data handling.
- No M-Pesa PIN or OTP collection.
- No unrestricted SMS-reading permissions.

### Personalisation
- Seven coordinated Material 3 palettes:
  - Midnight
  - Lavender
  - Sage
  - Rose
  - Ocean
  - Burgundy
  - Minimal
- Light, Dark and System appearance modes.
- Persistent theme preferences.
- Customisable notification settings.

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Kotlin | Primary application language |
| Jetpack Compose | Android UI |
| Material 3 | Design system |
| Firebase Authentication | User authentication |
| Cloud Firestore | Cloud data storage |
| Firebase AI Logic | AI-powered features |
| DataStore | Local preferences |
| Android Sensor APIs | Step tracking |
| Android AlarmManager | Scheduled reminders |
| WorkManager | Background tasks where appropriate |
| Android Calendar Intents | Calendar integration |
| PdfBox | PDF statement parsing |

---

## Project Structure

The Android project follows a modular organisation separating user interface, application logic, data management and platform integrations.

Key application areas include:

- `HomeDashboardScreen.kt` — Main dashboard.
- `BecomeViewModel.kt` — Application state and business logic.
- `BecomeNotifications.kt` — Notification and reminder scheduling.
- `FinanceModels.kt` — Financial data models.
- `MpesaStatementParser.kt` — M-Pesa statement parsing.
- `FinanceIntelligence.kt` — Financial categorisation and insights.
- `StartMy2027Screen.kt` — Yearly planning experience.
- `YearPlanningHelper.kt` — Year calculations and planning logic.

---

## Getting Started

### Requirements

- Android Studio.
- JDK compatible with the project's Gradle configuration.
- Android SDK configured for the project.
- A Firebase project for backend functionality.
- A configured Android emulator or physical Android device.

### Installation

1. Clone the repository:

   ```bash
   git clone YOUR_REPOSITORY_URL
   ```

2. Open the project in Android Studio.

3. Configure Firebase using your own authorised `google-services.json`.

4. Verify your Firebase project configuration and Android package name.

5. Sync Gradle.

6. Build and run the application.

### Build Debug APK

```bash
./gradlew assembleDebug
```

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

The APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Run Tests

```bash
./gradlew testDebugUnitTest
```

### Run Android Lint

```bash
./gradlew lintDebug
```

---

## Firebase Configuration

BECOMÉ uses Firebase for authentication and cloud data management.

Before running the project:

1. Create or configure a Firebase project.
2. Register the Android application using the correct package name.
3. Add the appropriate `google-services.json`.
4. Enable the required Firebase Authentication providers.
5. Configure Cloud Firestore.
6. Deploy and verify the appropriate Firestore security rules.
7. Configure Firebase App Check for production.

Never commit private credentials, service-account keys or signing secrets.

---

## Security

Security and privacy are important design principles of BECOMÉ.

- Financial information is protected by authenticated user ownership.
- Firestore rules enforce per-user data isolation.
- Biometric authentication protects access to the application.
- Sensitive information is not intentionally exposed through application logs.
- M-Pesa PINs and OTPs are never requested.
- Integrations use supported Android APIs and explicit permissions.

Users should review connected integrations and permissions through the application settings and Android system settings.

---

## Testing & Quality Assurance

The latest reported automated verification included:

| Check | Result |
|---|---|
| Unit and Robolectric tests | 74 passed |
| Failed tests | 0 |
| Android Lint errors | 0 |
| Debug compilation | Successful |
| Debug APK assembly | Successful |
| Release Kotlin compilation | Successful |
| R8 shrinking | Successful |
| Compose mapping checks | Successful |
| Release lint checks | Successful |

Physical-device testing is still required for hardware sensors, biometrics, notification delivery, reboot recovery and other Android system integrations.

Release APK packaging requires the appropriate upload signing keystore.

---

## Release Signing

Release signing credentials must be configured securely outside source control.

The existing build configuration expects:

- `KEYSTORE_PATH`
- `STORE_PASSWORD`
- `KEY_PASSWORD`

The upload key must be backed up securely.

**Never commit `.jks`, `.keystore`, passwords, private signing material or encoded signing keys to GitHub.**

---

## Roadmap

Future improvements may include:

- Further refinement of automatic financial transaction capture.
- Expanded financial intelligence.
- Improved wellness integrations.
- Enhanced personalisation.
- More advanced AI coaching.
- Additional productivity analytics.
- Continued performance and accessibility improvements.

---

## Privacy & Responsible Use

BECOMÉ is designed to help users organise their personal lives and understand their progress.

It does not guarantee financial outcomes, replace professional medical advice or make financial transactions on behalf of users.

Third-party services and integrations remain subject to their respective terms, permissions and availability.

---

## Project Status

**Development:** Active

**Platform:** Android

**Application:** BECOMÉ

**Primary Currency:** KES

**Design:** Material 3

---

## License

All rights reserved unless a license is explicitly provided in this repository.

Do not redistribute, modify or commercially exploit this software without the appropriate permission.

---

### BECOMÉ

*Become the person you envision.*
