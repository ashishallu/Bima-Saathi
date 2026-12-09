# Bima Saathi

**Multilingual Rural Insurance Guidance & Automated Claim Support Android App**  
*Built for Prashanti Balamandira Trust*

Bima Saathi empowers rural families and NGO field helpers to understand insurance policies in plain local language, compare government-subsidized schemes in real time, request policy records directly from insurers via email, calculate eligible claim payouts, and generate executive-grade bilingual claim packets—all without complicated insurance jargon.

---

## Key Features

### 1. Multilingual Voice Helpline (6 Indian Languages)
- Supports **English**, **Hindi (हिन्दी)**, **Telugu (తెలుగు)**, **Tamil (தமிழ்)**, **Kannada (ಕನ್ನಡ)**, and **Marathi (मराठी)** with bundled regional Noto Sans scripts for crisp typography.
- Real-time conversational voice agent powered by **Firebase AI Logic (Gemini)** with live policy showcase cards translated directly into the user's selected language.
- Explains crop (PMFBY, RWBCIS), livestock, health (Ayushman Bharat PM-JAY, Arogyasri), life (PMJJBY), and accident (PMSBY) schemes in simple, everyday terms.
- Guided, one-question-at-a-time claim intake flow designed for stress-free voice communication.

### 2. Automated Insurer Email & Coverage Verification Workflow
- Automatically sends a structured policy and coverage request email via **Gmail API (OAuth 2.0)** from the NGO desk account once claim intake details are confirmed.
- Polls and parses insurer email replies and attachments automatically using Gemini multimodal analysis to extract:
  - Total coverage, used coverage, remaining balance, and **estimated claimable amount**
  - Co-pay rules, sub-limits, waiting periods, and exclusions
  - Required claim documents checklist
- Stores all retrieved insurer email attachments and policy records permanently in local storage and **Firebase Firestore**.

### 3. Executive Bilingual Claim Packet PDF Generator
- Generates clean, print-ready **Claim Preparation Packet PDFs** with:
  - Deep emerald & gold official header and 4-column coverage KPI summary strip
  - Plain-language claim eligibility explanation and policy exclusion notes
  - Structured claim overview, event answers, and color-coded verified vs. required document checklists
  - Claimant & NGO helper signature blocks
- Automatically generates **English-only** packets when English is selected, or **Bilingual packets (English official dossier + full regional-language claimant guide)** when Hindi, Telugu, Tamil, Kannada, or Marathi is selected.
- Supports direct viewing, printing, and sharing from the app's **Recent Documents** and **Documents Vault**.

### 4. Flagship Dark Liquid Glass UI & AI Chatbot
- Designed with a cohesive **Dark Frosted Liquid Glass** aesthetic featuring smoked glass surfaces, specular bevel borders, luminous ambient depth, and a floating glass bottom dock.
- Built-in **AI Policy & Document Assistant** capable of answering insurance questions and scanning uploaded policy photos (via Android Photo Picker) to extract and save structured policy details.

### 5. Durable Persistence & Cloud Sync
- Zero dummy/mock records—works purely on real user profiles, real cases, and retrieved insurer documents.
- Local offline-capable workspace backed by **Jetpack DataStore** and app-scoped document storage.
- Optional **Firebase Firestore** cloud backup with **Google Sign-In (Jetpack Credential Manager)** and strict owner-scoped Firestore security rules (`firestore.rules`).

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3, Edge-to-Edge WindowInsets
- **Architecture:** MVVM with `ViewModel`, `StateFlow`, and Kotlin Coroutines
- **AI & Voice:** Firebase AI Logic (`firebase-ai`), Android `SpeechRecognizer` / `TextToSpeech`
- **Cloud & Auth:** Firebase Firestore, Firebase Authentication, Firebase App Check, Jetpack Credential Manager (Google Sign-In)
- **Email Integration:** Google Play Services Auth (`AuthorizationClient`) + Gmail REST API via OkHttp
- **PDF & Imaging:** Android `PdfDocument` + `StaticLayout`, Coil Compose
- **Local Storage:** AndroidX DataStore Preferences, `FileProvider`

---

## Project Structure

```text
├── app/
│   ├── build.gradle.kts
│   └── src/main/java/com/example/
│       ├── MainActivity.kt               # Edge-to-edge host & screen routing
│       ├── ai/                           # Gemini AI services, live voice helpline & policy lookup
│       ├── data/
│       │   ├── firebase/                 # App Check, Google Sign-In & Firestore cloud sync
│       │   ├── gmail/                    # Gmail OAuth2 & insurer email request/reply polling
│       │   ├── model/                    # Domain models (Cases, Policies, Documents, Languages)
│       │   ├── repository/               # Local workspace persistence & state management
│       │   └── seed/                     # Official scheme checklists & 6-language UI localization
│       ├── domain/                       # Helpline conversation engine & state machine
│       ├── pdf/                          # Bilingual executive Claim Packet PDF generator
│       └── ui/
│           ├── components/               # Dark Liquid Glass UI primitives & ambient canvas
│           ├── screens/                  # Home, Voice Call, Chatbot, Vault, Profile, Onboarding
│           ├── theme/                    # Obsidian Liquid Glass palette & Indic font typography
│           └── BimaSaathiViewModel.kt    # Central reactive UI state & orchestration
├── firestore.rules                       # Owner-scoped Firebase Firestore security rules
├── firestore.test.js                     # Firestore security rules test suite
├── firebase-blueprint.json               # Firestore schema blueprint
└── build.gradle.kts
```

---

## Getting Started

### Prerequisites
- **Android Studio** (Ladybug or newer) with JDK 11+
- **Android SDK** (`minSdk 24`, `compileSdk 36`, `targetSdk 36`)
- A **Firebase project** with Firestore, Authentication (Google Sign-In), App Check, and Firebase AI Logic enabled
- Google Cloud OAuth 2.0 credentials configured for Gmail scopes (`gmail.send`, `gmail.readonly`)

### Setup & Build
1. Clone the repository:
   ```bash
   git clone <your-repo-url>
   cd <your-repo-directory>
   ```
2. Place your Firebase configuration file at `app/google-services.json`.
3. Copy `.env.example` to `.env` if you use any custom environment properties.
4. Build the debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
5. Compile unit tests:
   ```bash
   ./gradlew :app:compileDebugUnitTestKotlin
   ```

---

## Security & Privacy

- **No hardcoded secrets:** Credentials and tokens are managed through Firebase configuration, OAuth 2.0 consent, and environment configuration.
- **Zero-trust Firestore rules:** All cloud collections (`users/{uid}/families`, `policies`, `cases`, `documents`, `tasks`, `sms`, `audit_logs`) strictly enforce authenticated owner-only access (`request.auth.uid == userId`).
- **Privacy-first media access:** Uses the zero-permission Android Photo Picker (`PickVisualMedia`) instead of broad storage permissions, and masks Aadhaar numbers in UI and generated documents.

---

## License

This project was created for **Prashanti Balamandira Trust** to advance rural insurance literacy and claim accessibility.
