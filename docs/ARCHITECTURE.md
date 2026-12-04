# Road Shield — Technical Architecture, ADRs & Cost Model

*Last updated: 2026-12-03 | Target Initial Infrastructure Cost: < \$50/month*

## 1. Architectural Thesis: Server Curates Intelligence, Phone Runs Driving Loop
- **Zero real-time GPS upload**: During driving sessions, 100% of geospatial matching, heading validation, duplicate suppression, and audio alerting runs **locally on the device** against an embedded SQLite/Room database.
- **Static CDN Camera Releases**: The data platform compiles verified cameras into compact, versioned, SHA-256 checksummed regional bundles (JSON/SQLite delta manifests) served from **Cloudflare R2 + CDN** (zero egress fees). Even 100,000 users checking for daily updates generates near-zero API load.
- **Strict Data Isolation**: Public camera bundles are completely decoupled from private user `My Spots`. My Spots are stored locally by default; optional Premium encrypted cloud backup uses row-level security (Supabase/Postgres) with client-side encryption keys.

```text
[Authoritative Sources] -> [Python Data Platform (GitHub Actions / Cron)]
                                |  (Deterministic ingest, validate, dedupe, diff)
                                v
                   [PostgreSQL + PostGIS (Supabase)] <-- [Admin Review UI]
                                |  (Approved versioned release)
                                v
                  [Cloudflare R2 + CDN (Static Bundles)]
                                |  (HTTPS incremental sync on launch/periodic)
                                v
    +-------------------------------------------------------+
    |  Mobile Client (Android Kotlin / iOS Swift — Offline) |
    |  - Local SQLite/Room (Verified Cameras + My Spots)    |
    |  - Foreground Location Service (OS-sanctioned)        |
    |  - Deterministic Alert Engine (Haversine + Bearing)   |
    |  - Audio Coexistence Manager (Transient Ducking)      |
    +-------------------------------------------------------+
```

## 2. Platform Background & Audio Coexistence Design

### Android (API 34 / 35+ — Priority Platform)
- **Foreground Service**: `DrivingSessionForegroundService` declared with `android:foregroundServiceType="location"` (`FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_LOCATION` permissions). Started while the app is in foreground when the user taps **Start Driving Session**. Persistent low-distraction notification shows active protection status and allows one-tap stop.
- **Background Location Policy**: Does **not** require `ACCESS_BACKGROUND_LOCATION` for manual foreground-started driving sessions (reducing Play Store rejection risk). `ACCESS_BACKGROUND_LOCATION` will only be requested in a later phase if optional Bluetooth auto-start is added.
- **Google Play FGS Compliance**: Submit FGS declaration + unlisted YouTube demo video showing user-initiated driving session and persistent notification.
- **Audio Coexistence**: Request audio focus via `AudioFocusRequest` (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`, `AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE`, `CONTENT_TYPE_SPEECH`) immediately before `TextToSpeech.speak()` and abandon focus immediately in `UtteranceProgressListener.onDone()` / `onError()`. Background music/podcasts duck smoothly; Google Maps voice guidance coexists cleanly.

### iOS (Phase 6 — Swift + SwiftUI)
- **Background Location**: `UIBackgroundModes: location`, `CLLocationManager.allowsBackgroundLocationUpdates = true`, `pausesLocationUpdatesAutomatically = false` configured while in foreground.
- **Audio Coexistence**: `AVAudioSession` category `.playback`, mode `.spokenAudio`, options `[.duckOthers, .interruptSpokenAudioAndMixWithOthers]`. Activate immediately before `AVSpeechSynthesizer` utterance; deactivate with `.notifyOthersOnDeactivation` on completion delegate.

## 3. Architecture Decision Records (ADRs)

- **ADR-001 — Native Android (Kotlin/Compose) & Native iOS (Swift/SwiftUI) over Cross-Platform**: Background location lifecycle, Android 14/15 FGS types, iOS `AVAudioSession` ducking, and battery profiling are core product differentiators. Native SDKs eliminate bridge fragility and OS-upgrade lag. Cross-platform parity is maintained via `shared/schemas/`, `shared/geospatial-fixtures/`, and `shared/design-tokens/`.
- **ADR-002 — Local-First Alert Engine + Static CDN Bundle Distribution**: Eliminates continuous GPS network traffic, guarantees 100% offline reliability (tunnels, rural highways), protects user privacy, and keeps server infrastructure < \$50/mo up to 10,000+ MAU.
- **ADR-003 — Municipal Open Data Primary + ODbL Collective Database Separation**: Never blend OSM camera nodes into Road Shield's proprietary camera dataset (avoids ODbL Share-Alike taint). Use MapLibre with self-hosted Protomaps (PMTiles on R2) or commercial OSM vector tiles strictly as a separate visual basemap layer.
- **ADR-004 — RevenueCat for Cross-Platform Subscription Entitlements**: Free up to \$2,500 MTR (Monthly Tracked Revenue), handles Apple/Google receipt validation, trial eligibility, grace periods, and cross-device entitlement sync cleanly.

## 4. Infrastructure & Unit Economics Cost Model

### Estimated Monthly Infrastructure Costs by Scale (USD/month)
| Component | 100 MAU | 1,000 MAU | 10,000 MAU | 100,000 MAU | 1,000,000 MAU |
| :--- | :---: | :---: | :---: | :---: | :---: |
| Supabase (Postgres/PostGIS + Auth + RLS) | \$0 (Free) | \$0–\$25 | \$25 (Pro) | \$75 | \$350 |
| Cloudflare R2 + CDN (Camera bundles + PMTiles) | \$0 (Free) | \$0 (Free) | \$5 | \$35 | \$250 |
| Data Ingestion (GitHub Actions / Scheduled Workers) | \$0 (Free) | \$0 (Free) | \$5 | \$15 | \$40 |
| Sentry (Error monitoring) | \$0 (Free) | \$0 (Free) | \$26 | \$80 | \$250 |
| Privacy-First Analytics (PostHog / TelemetryDeck) | \$0 (Free) | \$0 (Free) | \$0–\$20 | \$75 | \$350 |
| RevenueCat (Subscriptions — free < \$2.5k MTR, then 1%) | \$0 | \$0 | \$0–\$15 | \$130 | \$1,300 |
| **Total Monthly Infrastructure** | **\$0** | **\$0–\$25** | **\$61–\$96** | **\$410** | **\$2,540** |
| **Infra Cost per Active User** | **\$0.00** | **\$0.025** | **\$0.008** | **\$0.004** | **\$0.0025** |

*Note: Excludes fixed annual Apple Developer (\$99/yr), Google Play (\$25 one-time), domain/email, legal review, and optional paid data licenses.*

### Subscription Unit Economics (Blended ARPU Hypothesis)
- Assumptions: Monthly \$2.99 (60% mix), Annual \$24.99 = \$2.08/mo (40% mix) -> **Blended Gross ARPU = \$2.63/mo**.
- App Store Small Business Program commission (15%, under \$1M/yr): **Net ARPU ≈ \$2.23/mo** (after ~2% refund allowance: **\$2.19/mo**).
- **Break-even subscribers** at \$50/mo infra: **23 paying subscribers** (~460 MAU at 5% conversion, or ~770 MAU at 3% conversion).
- At **25,000 MAU** (5% conversion = 1,250 subscribers, 15% commission, \$250/mo infra): Gross MRR = **\$3,284**, Net Contribution ≈ **\$2,541/mo** (**\$30,494/yr**).
