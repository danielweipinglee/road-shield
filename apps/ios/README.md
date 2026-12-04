# Road Shield — Native iOS & CarPlay Client (`apps/ios/`)

## Architecture Parity
- Shares the exact `AlertEngine` v2 algorithm (`Sources/Engine/AlertEngine.swift`), `shared/schemas/`, `shared/geospatial-fixtures/`, and `data-platform/distribution/bay_area_verified_bundle.json`.
- **Background Location (`DrivingSessionManager.swift`)**: Uses `UIBackgroundModes: location`, `allowsBackgroundLocationUpdates = true`, `pausesLocationUpdatesAutomatically = false`, and two-stage adaptive accuracy (`Eco` vs. `Precision` within 1.5 km) to prevent thermal throttling alongside Apple Maps / Google Maps.
- **CarPlay & Audio Coexistence (`AudioAlertManager.swift`)**: Uses `AVAudioSession` (`.playback`, `.spokenAudio`, `[.duckOthers, .interruptSpokenAudioAndMixWithOthers]`) with immediate `.notifyOthersOnDeactivation`, which plays voice alerts cleanly over CarPlay speakers on Day 1.

## CarPlay Screen Entitlement Roadmap
1. Enroll in Apple Developer Program (\$99/yr — requires Founder approval).
2. Request **`com.apple.developer.carplay-driving-task`** (Driving Task category, purpose-built for lightweight driving awareness companions without full turn-by-turn navigation).
3. Add `CPTemplateApplicationSceneDelegate` displaying active camera alerts & quick My Spot saving on the CarPlay dashboard once Apple approves the entitlement.
