# Changelog

All notable changes to Road Shield will be documented in this file.

## [Unreleased] - 2026-12-03
### Added
- Initialized `road-shield` monorepo with `AGENTS.md`, Founding Charter (`docs/PRODUCT_REQUIREMENTS.md`), Market Research (`docs/MARKET_RESEARCH.md`), Bay Area Data Source Registry (`docs/DATA_SOURCE_REGISTRY.md`), Architecture & Cost Model (`docs/ARCHITECTURE.md`), and Prioritized Backlog (`docs/BACKLOG.md`).
- Defined canonical cross-platform schemas (`shared/schemas/`), alert engine specification (`shared/specifications/alert_engine_spec.md`), design tokens (`shared/design-tokens/tokens.json`), and shared synthetic geospatial test fixtures (`shared/geospatial-fixtures/`).
- Built deterministic Python reference Alert Engine, GPS route replay simulator, and verified Bay Area camera data ingestion/validation/release pipeline (`data-platform/`) with automated test suite (`tests/`).
- Built Android Kotlin + Jetpack Compose vertical slice (`apps/android/`) implementing both Intelligent Camera Alerts and My Spots (經常出沒點) with Room persistence, `DrivingSessionForegroundService`, `AudioAlertManager` (transient ducking), 4-screen automotive UI, and synthetic GPS replay.
