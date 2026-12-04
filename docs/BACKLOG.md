# Road Shield — Prioritized Backlog & Release Quality Gates

*Last updated: 2026-12-03*

## Prioritized Backlog

### Phase 0–1: Foundation & Feasibility (Active)
- [x] **RS-001**: Initialize monorepo, `AGENTS.md`, Founding Charter, and persistent documentation.
- [x] **RS-002**: Research SF Bay Area authoritative camera data sources, licensing (ODbL isolation), and US competitors.
- [x] **RS-003**: Define canonical JSON schemas (`camera`, `my_spot`, `release_manifest`) and shared geospatial test fixtures.
- [x] **RS-004**: Implement deterministic geospatial Alert Engine + GPS route replay test harness (Python reference + Kotlin parity).
- [x] **RS-005**: Configure local Android SDK / JDK environment and run `testDebugUnitTest assembleDebug` *(Verified locally: 4/4 JUnit tests pass + 16 MB `app-debug.apk` built on AGP 9.5.3 + Gradle 9.9.3 + Android Studio JBR 25 + SDK 37)*.
- [ ] **RS-006**: Perform USPTO TESS trademark clearance search for "Road Shield" *(Requires founder decision before domain/store registration)*.

### Phase 2: Android Functional Vertical Slice (Active)
- [x] **RS-010**: Scaffold Android Kotlin + Jetpack Compose project (`apps/android/`) with Room database and Material 3 dark automotive design system.
- [x] **RS-011**: Implement `DrivingSessionForegroundService` (`foregroundServiceType="location"`) and location permission flow.
- [x] **RS-012**: Implement `AudioAlertManager` with `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` and TTS voice alerts distinguishing verified cameras vs. personal My Spots.
- [x] **RS-013**: Implement 4-screen Compose UI (Drive, Camera Map, My Spots with 5-spot free-tier tracking, Settings) + built-in synthetic GPS route simulator for offline testing.
- [ ] **RS-014**: Device validation on physical Pixel hardware: 5+ real-world background driving sessions alongside Google Maps + Spotify.

### Phase 3: Verified Camera Data Platform (Started)
- [x] **RS-020**: Implement deterministic Bay Area ingestion/normalization/validation pipeline skeleton + versioned release bundler with SHA-256 integrity checks (`data-platform/`).
- [ ] **RS-021**: Connect live DataSF Socrata API (`sfmta-ab645-speed`, `sfmta-redlight`) and OakDOT/Fremont structured parsers; verify 100% source lineage.
- [ ] **RS-022**: Provision Supabase (PostgreSQL + PostGIS) and Cloudflare R2 staging bucket *(Requires founder approval for external accounts)*.
- [ ] **RS-023**: Build lightweight Next.js Admin Moderation UI for camera review, duplicate resolution, and release sign-off.
- [ ] **RS-024**: Implement incremental client bundle sync with atomic SQLite swap and rollback.

### Phase 4–5: Commercial Android MVP & Closed Beta
- [ ] **RS-030**: Integrate MapLibre GL Native with decoupled vector tiles on Camera Map & My Spots screens.
- [ ] **RS-031**: Integrate RevenueCat + Google Play Billing (\$2.99/mo, \$24.99/yr, 14-day free trial) with transparent disclosures & downgrade preservation.
- [ ] **RS-032**: Implement optional encrypted cloud backup for Premium My Spots + full account/data deletion.
- [ ] **RS-033**: Recruit 100 Bay Area beta drivers; measure D7/D30 retention, false/missed alert rates, battery drain, and trial conversion.

### Phase 6–7: iOS & Commercial Launch
- [ ] **RS-040**: Build native Swift + SwiftUI iOS client sharing `shared/schemas/` and `shared/geospatial-fixtures/`.
- [ ] **RS-041**: Legal review of Privacy Policy, Terms of Service, California CCPA/CPRA disclosures, and data attribution notices.
- [ ] **RS-042**: Satisfy all 6 Commercial Release Quality Gates (A–F) and obtain explicit Founder Launch Approval.

## Commercial Release Quality Gates (Non-Negotiable)
- **Gate A (Data Readiness)**: ≥ 90% SF/Oakland/SJ/Fremont active cameras verified with traceable sources, documented commercial rights, removal workflow, and visible freshness timestamps.
- **Gate B (Camera Alert Reliability)**: < 2% false-positive rate and < 1% missed-alert rate in simulation + real Bay Area drives; ≥ 99% background delivery alongside Google Maps.
- **Gate C (My Spots Reliability)**: Local persistence, distinct voice alerts, duplicate suppression, offline operation, and verified privacy/backup controls.
- **Gate D (Commercial Readiness)**: Sandbox-verified Play/App Store billing, trial eligibility, restore purchases, renewal/expiration preservation, and support workflows.
- **Gate E (Security & Compliance)**: Zero critical vulnerabilities, verified data/account deletion, legal review completed, Play/App Store FGS/background declarations approved.
- **Gate F (Founder Approval)**: Release candidate, test evidence, cost actuals, and risk sign-off approved by Founder.
