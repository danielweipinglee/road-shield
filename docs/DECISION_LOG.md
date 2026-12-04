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

