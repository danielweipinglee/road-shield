# Road Shield — Project Status

*Last updated: 2026-12-03 | Repository: `/Users/daniel_lee/.gemini/antigravity/scratch/road-shield`*

## 1. Current Phase
- **Phase 0 (Feasibility & Business Validation)**: Initial research complete; customer interviews and USPTO trademark search pending.
- **Phase 1 (Engineering Foundation)**: Complete for local monorepo, shared schemas, design tokens, and geospatial test harness.
- **Phase 2 (Android Functional Vertical Slice)**: Code implemented; awaiting local JDK 17+ and Android SDK 35 installation for Gradle build and device validation.
- **Phase 3 (Verified Camera Data Platform)**: Core validation, lineage, licensing, and SHA-256 release bundler implemented and verified locally; live municipal source ingestors next.

## 2. Feature & Component Status Matrix

| Component | Classification | Notes / Evidence |
| :--- | :--- | :--- |
| Monorepo, `AGENTS.md`, Founding Charter, Backlog | **Verified locally** | Persisted in repository root and `docs/`. |
| Bay Area Data Source Registry & ODbL Licensing Analysis | **Verified locally** | Documented in `docs/DATA_SOURCE_REGISTRY.md` (SFMTA, OakDOT, San José, Fremont, Newark, Millbrae; decommissioned San Mateo & Menlo Park tracked). |
| Market Research, Competitor Analysis & Cost Model | **Verified locally** | Documented in `docs/MARKET_RESEARCH.md` and `docs/ARCHITECTURE.md` (< \$50/mo infra up to ~5k MAU). |
| Shared Schemas, Alert Spec & Synthetic Fixtures | **Verified locally** | `shared/schemas/`, `shared/specifications/alert_engine_spec.md`, `shared/geospatial-fixtures/`. |
| Python Reference Alert Engine & Route Replay Harness | **Verified locally** | 6/6 synthetic Bay Area scenarios + voice prompt distinction passed via `unittest`. |
| Camera Data Validation & SHA-256 Release Bundler | **Verified locally** | Rejects synthetic, missing-lineage, planned/removed, and ODbL-blended records; deduplicates <25m. |
| Android Kotlin + Compose Vertical Slice (`apps/android/`) | **Implemented but untested** | Complete 4-screen UI, Room My Spots DB, `AlertEngine.kt`, `DrivingSessionForegroundService` (API 35), `AudioAlertManager` (transient ducking), and `AlertEngineTest.kt`. Blocked from Gradle compile/test until JDK 17+ and Android SDK are installed on this host. |
| Live Bay Area Municipal Ingestors (DataSF, OakDOT) | **Planned** | Next unblocked engineering task (Phase 3). |
| Production Cloud Infra (Supabase, Cloudflare R2, RevenueCat) | **Externally blocked** | Requires explicit Founder approval before creating accounts or incurring expenses. |
| iOS Client (`apps/ios/`) | **Planned** | Scheduled for Phase 6 after Android beta validation. |

## 3. Actual Test Results
- **Command**: `python3 -m unittest discover -s tests -v`
- **Result**: **PASS** (`Ran 3 tests in 0.001s — OK`)
  - `test_all_shared_geospatial_scenarios`: PASS (6/6 subtests: approach + cooldown, opposite-direction rejection, parallel frontage-road cross-track rejection, planned/removed exclusion, enabled My Spot trigger, stationary & poor-GPS suppression)
  - `test_voice_prompts_distinguish_cameras_and_my_spots`: PASS
  - `test_enforces_synthetic_lineage_lifecycle_license_and_dedupe_gates`: PASS
- **Android Gradle Build / JUnit**: **Not executed** (local host lacks JDK 17+ and Android SDK / `ANDROID_HOME`).

## 4. Key Technical & Commercial Decisions
- **ADR-001**: Native Android (Kotlin/Compose) first, then native iOS (Swift/SwiftUI) for reliable background location and audio ducking.
- **ADR-002**: Local-first alert engine + static Cloudflare R2 CDN bundles (zero continuous GPS upload, offline-capable, < \$50/mo infra).
- **ADR-003**: Primary reliance on municipal public open data; **do not blend OSM camera nodes** into Road Shield's database to prevent ODbL Share-Alike taint.
- **ADR-004**: RevenueCat recommended for subscription management (\$0 up to \$2,500 MTR).

## 5. Current Blockers & Known Limitations
1. **Android Toolchain Missing Locally**: Neither JDK 17+ nor Android SDK (`ANDROID_HOME`) is installed on this Mac yet, so `./gradlew testDebugUnitTest assembleDebug` cannot be run until installed.
2. **Real-Device Background Validation Pending**: Must be validated on a physical Pixel device running Google Maps + Spotify/podcasts before claiming background reliability.
3. **Willingness-to-Pay Unvalidated**: Free tier includes all verified cameras + 5 My Spots with zero ads; conversion rate must be validated in Phase 5 beta.

## 6. Estimated Operating Costs
- **Current monthly spend**: **\$0/month** (100% local development).
- **Projected launch (100–1,000 MAU)**: **\$0–\$25/month** (Supabase free/Pro + Cloudflare R2 free + GitHub Actions free + RevenueCat free tier).
- **Break-even at \$50/mo infra**: ~23 paying subscribers (at \$2.19 net blended ARPU after 15% store commission).

## 7. Next Highest-Priority Tasks
1. Install JDK 17+ and Android SDK (or open `apps/android/` in Android Studio) and run `./gradlew testDebugUnitTest assembleDebug` + physical Pixel background audio/GPS test.
2. Implement live deterministic ingestors for **DataSF** (`sfmta-ab645-speed`, `sfmta-redlight`) and **OakDOT** (`oakdot-ab645-speed`) with schema/freshness checks.
3. Conduct USPTO TESS trademark check for "Road Shield" and 15–20 Bay Area commuter discovery interviews.

## 8. Founder Approvals Required
- [ ] **Local Android Toolchain**: Approve installing JDK 17 + Android CLI/SDK locally (or confirm you will build in Android Studio).
- [ ] **Trademark & Brand**: Confirm trademark clearance for "Road Shield" before domain or store registration.
- [ ] **External Accounts (when ready for Phase 3/4)**: Approve creating private GitHub remote, Supabase, Cloudflare R2, Google Play Console (\$25), and RevenueCat accounts.
