# Road Shield — Founding Charter & Product Requirements (v1.0)

- **Project Status**: New commercial product (Phase 0–2 active)
- **Business Model**: Consumer freemium subscription mobile application
- **Initial Market**: United States
- **Initial Launch Geography**: San Francisco Bay Area
- **Initial Platform**: Android (Kotlin + Jetpack Compose), followed by iOS (Swift + SwiftUI)

## 1. Product Vision & Positioning
- **Name**: Road Shield (subject to trademark and brand availability verification)
- **Tagline**: *Drive smarter. Stay aware.*
- **Positioning**: Your personal driving awareness companion. No destination required. No need to change navigation apps.
- **Inspiration**: Taiwan's 神盾測速照相, adapted for the US regulatory, legal, and commuter landscape.
- **Safety Stance**: Promotes safe and lawful driving. Never positioned as a guarantee against citations, a substitute for observing traffic laws, or a tool for obstructing law enforcement.

## 2. Strict Product Scope
### Included Core Capabilities
1. **Capability A — Intelligent Camera Alerts**: Continuously maintained, verified geospatial database of supported automated traffic enforcement infrastructure (fixed speed, red-light, combined, school-zone, work-zone, stop-sign, average-speed, bus-lane). Lightweight user correction submissions are permitted and routed through verification.
2. **Capability B — My Spots (經常出沒點)**: Private, persistent, user-defined geographic awareness locations that automatically trigger audio reminders during future driving sessions.

### Explicitly Excluded from Initial Product
Turn-by-turn navigation, route planning, traffic congestion reporting, accident reporting, general-purpose live incident reporting, public real-time police reporting/tracking, social networking, public user profiles, community chat, advertising networks, vehicle diagnostics/OBD, unnecessary AI assistants, and unrelated gamification.

## 3. Commercial Model (Initial Hypotheses)
- **Free Tier (\$0)**: All verified fixed-camera alerts, automatic camera database updates, background voice alerts, offline detection, up to **5 My Spots**, basic alert settings, camera correction submissions, zero ads.
- **Premium Tier (\$2.99/mo or \$24.99/yr, 14-day free trial)**: Unlimited My Spots, advanced warning distance customization, advanced voice/audio profiles, optional encrypted cloud backup, cross-device sync, personalized driving profiles, zero ads.
- **Core Trust Rule**: Never degrade camera database accuracy, freshness, or safety functionality to push upgrades. On subscription expiration, preserve existing My Spots and allow export/deletion.

## 4. Functional Requirements Summary
### 4.1 Camera Record & Lifecycle
- Every camera record must preserve: stable ID, lat/lon, accuracy, category, operational status, country/state/county/municipality, road/intersection, travel direction & approach geometry, posted speed limit (only when sourced), activation/deactivation dates, operating schedule, source IDs & URLs, licensing metadata, verification timestamps, confidence classification, version, and change history.
- Lifecycle states: `discovered`, `pending_verification`, `announced_planned`, `verified_active`, `temporarily_inactive`, `relocated`, `decommissioned`, `removed`, `disputed`, `stale_uncertain`.
- Planned cameras MUST NOT alert as active. Removed cameras MUST be withdrawn from active alert bundles.

### 4.2 Freshness Service Objectives (Initial Targets)
- 100% of published camera records have traceable source lineage.
- ≥ 99% successful scheduled ingestion runs.
- Verified critical changes distributed within 24 hours of detection.
- Source failures surfaced within one scheduled monitoring interval.

### 4.3 My Spots Privacy, Opt-In Sharing & UX
- Low-friction save while parked (save current location, map pick, or search; optional default name, category, and awareness comment/note).
- **Private by default with explicit per-spot opt-in sharing (Founder Amendment DEC-001)**: Users can choose whether to keep a My Spot private (local-only) or share it anonymously with other Road Shield drivers so drivers can help one another. Shared spots strip user identity, require moderation/spam checks, and can be revoked anytime.
- Distinct voice reminders clearly separating all three sources:
  - Verified camera: *"Verified speed camera ahead..."*
  - Private My Spot: *"Approaching your saved awareness location: <name>. Drive safely."*
  - Opt-in Community Spot: *"Community awareness spot ahead: <name>. Drive safely."* (never presented as confirmed live police or a verified fixed camera).
- Optional encrypted cloud backup for Premium users' private spots.

### 4.4 Location, Background & Audio Engine
- Deterministic, local-first geospatial matching (zero network/LLM dependency during driving).
- Suppress false alerts from opposite-direction traffic, parallel roads, overpasses, GPS drift, stationary state, and duplicate records.
- Reliable background execution alongside Google Maps / Apple Maps / Waze using OS-sanctioned foreground services (Android) and background location modes (iOS) with transient audio ducking.

### 4.5 Four-Screen Automotive UX
1. **Drive**: Driving session status, GPS status, current speed estimate, DB sync status, glanceable active alert banner, Start/End session controls.
2. **Camera Map**: Verified cameras, category filters, coverage & freshness indicators, camera details with source attribution, lightweight correction submission.
3. **My Spots**: Saved-location list & map toggle, quick add/edit/enable/disable/delete, free-tier usage indicator (e.g., `3 of 5`), optional upgrade prompt.
4. **Settings**: Alert/voice/audio settings, background status & permissions, DB update status, privacy & backup, subscription management, restore purchases, account/data deletion.
