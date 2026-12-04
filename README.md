# Road Shield

**Drive smarter. Stay aware.**

Road Shield is a local-first, privacy-respecting driving awareness companion for the United States (launching in the San Francisco Bay Area) that works alongside existing navigation apps (Google Maps, Apple Maps, Waze) without requiring a destination or route.

## Core Capabilities
1. **Intelligent Camera Alerts**: Continuously maintained, verified database of automated traffic enforcement cameras (fixed speed cameras, red-light cameras, school-zone cameras, etc.) with source lineage and offline execution.
2. **My Spots (經常出沒點)**: Private, persistent, user-defined geographic awareness locations that automatically trigger audio reminders during future driving sessions.

## Repository Structure
```text
road-shield/
├── AGENTS.md                   # Permanent agent operating rules
├── PROJECT_STATUS.md           # Live milestone, test evidence, risks & next actions
├── README.md                   # Project overview and setup
├── CHANGELOG.md                # Release and milestone history
├── .env.example                # Environment variable template (never commit secrets)
├── apps/
│   ├── android/                # Android app (Kotlin, Jetpack Compose, Room, FGS)
│   ├── ios/                    # iOS app (Swift, SwiftUI — Phase 6)
│   ├── admin/                  # Admin data moderation portal (Phase 3)
│   └── web/                    # Marketing landing page & privacy policy (Phase 7)
├── backend/                    # Backend services & camera release distribution
├── data-platform/
│   ├── ingestion/              # Deterministic source ingestors (DataSF, OakDOT, etc.)
│   ├── normalization/          # Schema normalization & geospatial validation
│   ├── validation/             # Quality gates, deduplication, lineage checks
│   ├── sources/                # Source registry manifests
│   └── distribution/           # Versioned SQLite/JSON release packager
├── shared/
│   ├── schemas/                # Canonical JSON schemas (camera, my_spot, release)
│   ├── specifications/         # Alert engine & audio coexistence specs
│   ├── geospatial-fixtures/    # Shared synthetic GPS routes & expected alert outcomes
│   └── design-tokens/          # Cross-platform dark automotive design tokens
├── infrastructure/             # IaC, CI/CD configs (GitHub Actions)
├── tests/                      # Cross-cutting simulation & pipeline tests
└── docs/                       # Charter, research, architecture, ADRs, backlog, cost model
```

## Quick Start (Local Verification)

### 1. Run Geospatial Alert Engine & Data Platform Tests (Python 3.11+)
```bash
python3 -m unittest discover -s tests -v
```

### 2. Build & Test Android App (Requires JDK 17+ and Android SDK 35)
```bash
cd apps/android
./gradlew testDebugUnitTest assembleDebug
```
*(See `PROJECT_STATUS.md` for current local environment status and Android SDK setup notes.)*

## Key Documentation
- [AGENTS.md](AGENTS.md) — Permanent rules for all contributors and AI agents
- [PROJECT_STATUS.md](PROJECT_STATUS.md) — Current execution state, test evidence, and blockers
- [docs/PRODUCT_REQUIREMENTS.md](docs/PRODUCT_REQUIREMENTS.md) — Founding Charter & PRD v1.0
- [docs/MARKET_RESEARCH.md](docs/MARKET_RESEARCH.md) — Competitor analysis, WTP validation & top 5 risks
- [docs/DATA_SOURCE_REGISTRY.md](docs/DATA_SOURCE_REGISTRY.md) — Bay Area authoritative sources & licensing
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — Local-first architecture, cost model & ADRs
- [docs/BACKLOG.md](docs/BACKLOG.md) — Prioritized backlog & commercial release quality gates
