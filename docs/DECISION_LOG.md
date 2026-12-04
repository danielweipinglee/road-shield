# Road Shield — Decision Log

## DEC-001 — Opt-In Community Sharing for My Spots (Founder Approved 2026-12-03)
- **Decision**: Users creating or editing a My Spot (經常出沒點 / awareness hot spot) with optional notes/comments can explicitly choose whether to keep it **Private (default)** or **Share anonymously with other Road Shield drivers** so drivers can help one another.
- **Guardrails Preserved**:
  1. **Private by default**: `sharing_visibility` defaults to `"private"`. Sharing is strictly opt-in per spot and revocable at any time.
  2. **Privacy-by-design**: Shared spots strip user identifiers and never upload raw GPS driving traces. Users are warned not to share personal home/work addresses or PII in comments.
  3. **Safety & Legal Framing**: Community-shared spots represent *historical awareness / caution zones* (never live real-time police tracking or verified fixed cameras). Audio and UI clearly distinguish:
     - `verified_camera` — Authoritative verified enforcement camera
     - `my_spot` — Personal saved awareness location
     - `community_spot` — Opt-in community-shared awareness spot
  4. **User Control**: Drivers can toggle "Receive Community Awareness Spots" on/off in Settings, and moderation/spam filtering applies before community spots are distributed in regional bundles.

## DEC-002 — Free Low-Key Launch Without Monetization UI (Founder Approved 2026-12-04)
- **Decision**: Remove all subscription/Premium paywall UI and My Spots free-tier caps during the initial low-key launch. Offer all verified camera alerts, unlimited My Spots, voice selection, and opt-in sharing 100% free with zero ads to prioritize user trust, reputation, and organic growth.
- **Reversibility**: Subscription architecture (RevenueCat + entitlement gating) remains documented for future activation once strong retention and user feedback validate monetization.

## DEC-003 — Personalized Community Pool, 100m Deduplication & 1-Tap Quick-Mark (Founder Approved 2026-12-04)
- **Decision**:
  1. **Default share & include with per-spot control**: New My Spots default to anonymized community sharing ON (user can toggle any individual spot Private), and Community Awareness Spots are included on both Map and Audio alerts by default (user can toggle off globally OR mute/hide any individual community spot).
  2. **100m Pool Deduplication**: Spots within 100 meters merge/confirm into a single awareness zone instead of creating duplicate pins or double alerts.
  3. **Safety-First 1-Tap Quick-Mark**: Both the full-screen Drive UI and the draggable Floating Mini-Gauge expose a single-tap `+` button that saves the driver's live GPS location with zero typing and a brief voice confirmation (*"Spot saved"*).


