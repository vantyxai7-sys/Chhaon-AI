# Chhaon Global (छाँव)

**Grow Greener. Live Cooler. Together.**

Chhaon Global is a native Android environmental community platform built with Kotlin and Jetpack Compose. It empowers citizens, volunteers, and local communities to map urban heat islands and shade gaps, prioritize planting sites transparently, register digital Tree Passports, track sapling care, coordinate planting drives, and get real-time guidance from **Chhaon Copilot** powered by Firebase AI Logic.

---

## Repository Description

> Global environmental community Android app (Kotlin & Jetpack Compose) for mapping urban heat islands and shade gaps, deterministic priority scoring, Tree Passports, care tracking, community planting drives, and real-time Gemini AI voice & grounded search/maps assistance.

---

## Key Features

### Interactive Urban Heat Island & Shade Gap Map
- **Real-Data Thermal Plumes**: Multi-stop radial urban heat-island contours and hotspot cluster badges computed directly from submitted shade-gap reports (weighted by priority score, sun exposure, and existing shade).
- **Canopy Cooling Halos**: Soft cooling zones drawn around registered trees, scaled by canopy width, so communities can compare heat exposure against existing shade.
- **Layer Toggles & Filters**: Filter by priority (`High`, `Medium`, `Low`), `Shade Gaps`, `Trees`, or `Projects`, and toggle individual layers (`Heat Islands`, `Canopy Cooling`, pins).
- **Smooth Controls & Real GPS**: Pinch-to-zoom, pan, `+`/`−` zoom buttons, dynamic distance scale bar, foreground GPS centering, and one-tap **Open in Google Maps** navigation on every pin, report, and tree passport.
- **List Mode & AI Heat Discovery**: Switch between the interactive map and searchable list view, or launch Chhaon Copilot with Google Maps grounding to explore nearby nurseries and unshaded corridors.

### Shade-Gap Reporting & Deterministic Priority Engine (`IN-v1.0`)
- Submit public or private shade-gap reports with zero-permission Android Photo Picker support and privacy reminders.
- Official priority scores are deterministic and transparent (**never** altered by AI):
  - **Exposure** (40 / 28 / 12) + **Sun** (30 / 20 / 8) + **Existing Shade** (30 / 16 / 4) = max **100**
  - Water availability is tracked separately as **Planting Readiness**, never inflating environmental need.
- Save offline drafts locally using **Room (SQLite)** and publish once back online.

### Tree Passports, Care Logs & Community Projects
- Register trees with unique Tree IDs, species metadata, dimensions (Metric / Imperial), and health badges.
- Record append-only care logs (watering, mulching, pruning, inspections) tied to parent tree passports.
- Create and join local community planting projects; verified planted counts start honestly at `0`.

### Chhaon Copilot (Firebase AI Logic + App Check)
- **Assistant Modes**: Switch between **Quick** (`gemini-3.5-flash-lite`), **Balanced** (`gemini-4-hydrogen`), and **Deep** (`gemini-4-hydrogen`) modes with split-timeout failover.
- **Google Search Grounding**: Toggle live web search for up-to-date seasonal planting and climate guidance with clickable source chips.
- **Google Maps Grounding**: Toggle real-world location grounding for nearby nurseries, parks, and forestry offices with clickable Maps links.
- **Real-Time Live Voice Conversations**: Hands-free two-way field voice conversations powered by `gemini-4-live`, with runtime microphone permission rationale, live animated status indicator, and chat transcripts saved on hang-up.
- **No Client-Side API Key**: All Gemini calls authenticate through Firebase App Check attestation.

### Additional Modules & Accessibility
- **Tree Guide**: Filterable initial native species catalogue (`Small`, `Medium`, `Large`) with bookmarking.
- **Insights & Learning Centre**: Live environmental summaries and stewardship guides.
- **Notifications, Themes & Localization**: In-app notifications, Light / Dark / System themes, and English / Hindi (`हिन्दी`) support with bundled **Plus Jakarta Sans** and **Mukta** typography.
- **Adaptive Layout**: Edge-to-edge UI using `NavigationBar` on phones and `NavigationRail` on tablets/foldables, with `48.dp` minimum touch targets and screen-reader labels.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language & UI** | Kotlin, Jetpack Compose, Material Design 3 |
| **Architecture** | MVVM (`ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`) |
| **Authentication** | Firebase Auth + Google Sign-In via Jetpack Credential Manager |
| **Cloud Database** | Cloud Firestore with zero-trust security rules (`firestore.rules`) |
| **Local Storage** | Room (SQLite) for offline report drafts + DataStore Preferences |
| **AI & Voice** | Firebase AI Logic (`Firebase.ai`), App Check, Google Search/Maps Grounding, Gemini Live (`gemini-4-live`) |
| **Media & Fonts** | Coil, Android Photo Picker, bundled Google Fonts (`Plus Jakarta Sans`, `Mukta`) |

---

## Project Structure

```text
├── app/
│   ├── build.gradle.kts              # Module build config (applicationId: com.aistudio.chhaon.krmvtz)
│   └── src/main/
│       ├── AndroidManifest.xml       # Permissions & app configuration
│       ├── java/com/example/
│       │   ├── MainActivity.kt       # App Check init, auth gate, adaptive shell & navigation
│       │   ├── core/                 # AppCheckInit, AuthHelper, PreferencesManager, Strings
│       │   ├── data/
│       │   │   ├── ai/               # ChhaonCopilotService (modes, Search/Maps grounding, Live API)
│       │   │   ├── local/            # Room database & OfflineDraftDao
│       │   │   └── remote/           # ChhaonRepository (Firestore real-time streams & writes)
│       │   ├── domain/               # Models, PriorityEngine (IN-v1.0), ReferenceCatalog
│       │   └── ui/
│       │       ├── components/       # Shared badges, dialogs, Maps/URL intent helpers
│       │       ├── screens/          # Home, Explore (Heat Map), HeatMapModel, Copilot, Forms, TreePassport, Activity, Profile
│       │       ├── theme/            # Color, Typography, Theme (Light/Dark/System)
│       │       └── viewmodel/        # ChhaonViewModel, CopilotViewModel
│       └── res/                      # Drawables, adaptive launcher icon, bundled fonts, strings
├── firebase-blueprint.json           # Firestore schema blueprint
├── firestore.rules                   # Zero-trust Firestore security rules
├── firestore.test.js                 # Local Firestore emulator security rule tests
└── gradle/libs.versions.toml         # Version catalog
```

---

## Getting the Downloadable APK

1. **From Google AI Studio (Recommended)**: Open the project **Settings** menu and choose **Export APK / AAB** to generate a downloadable Android package.
2. **Attach to GitHub Releases**: Once synced to GitHub, upload the exported `.apk` file as an asset under your repository's **Releases** tab so visitors can download and install it directly without bloating the Git repository history.
3. **Build Locally with Gradle**:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   The compiled debug APK will be located at:
   `app/build/outputs/apk/debug/app-debug.apk`

> **Note:** Keystores (`debug.keystore`, `my-upload-key.jks`), `.env`, and `local.properties` are intentionally excluded via `.gitignore` for security.

---

## Permissions & Privacy

- `INTERNET` & `ACCESS_NETWORK_STATE` — Cloud Firestore sync and Firebase AI Logic.
- `ACCESS_COARSE_LOCATION` & `ACCESS_FINE_LOCATION` (runtime, foreground only) — Optional GPS centering for the map and shade-gap reports.
- `RECORD_AUDIO` (runtime, user-triggered only) — Optional two-way Gemini Live voice conversations inside Chhaon Copilot.
- Zero broad storage permissions: media selection uses the zero-permission Android Photo Picker.

---

## Setup Notes

1. Configure your own Firebase project (Auth with Google Sign-In, Firestore, AI Logic, and App Check) and place your `google-services.json` under `app/`.
2. Set `firestore_database_id` and `recaptcha_site_key` in `app/src/main/res/values/firebase_applet_config.xml`.
3. Deploy security rules with:
   ```bash
   firebase deploy --only firestore:rules
   ```
4. No `GEMINI_API_KEY` is required when using Firebase AI Logic with App Check.
