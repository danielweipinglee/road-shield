# Road Shield — Project Status

*Last updated: 2026-12-03 (Cycle 4 — Road-Test Ready Build) | Repository: `/Users/daniel_lee/.gemini/antigravity/scratch/road-shield`*

## 1. Current Phase
- **Phase 0 (Feasibility & Business Validation)**: Initial research complete; customer interviews and USPTO trademark search pending.
- **Phase 1 (Engineering Foundation)**: **Complete & Verified locally + GitHub CI connected (`danielweipinglee/road-shield`)**.
- **Phase 2 (Android Functional Vertical Slice)**: **Verified locally**.
- **Phase 3 (Verified Camera Data Platform)**: **Live DataSF SFMTA ingestion verified locally** — **74 verified, GIS-geocoded (±5m), direction-specific San Francisco cameras** (56 AB 645 speed cameras from `d5uh-bk84` + 19 red-light cameras from `uzmr-g2uc`, 1 duplicate removed) packaged into a SHA-256 checksummed offline Android bundle (`bay_area_cameras.json`). Next: add OakDOT, Fremont PD, and San José DOT geocoded records.
- **Phase 4 (Commercial Android MVP Core UX)**: Interactive MapLibre Camera Map, real live GPS My Spots saving, opt-in community sharing UI (`DEC-001`), and functional Settings (audio ducking test, community spots toggle, warning lead time `12s/18s/25s`) **Verified locally**. Ready for real Pixel road testing!

## 2. Feature & Component Status Matrix

| Component | Classification | Notes / Evidence |
| :--- | :--- | :--- |
| Live SFMTA / DataSF Camera Bundle (74 SF Cameras) | **Verified locally** | Pulled live from `data.sf.gov` (`d5uh-bk84` & `uzmr-g2uc`), ±5m official GIS coordinates, exact speed limits & bearings, SHA-256 `152ea6bd6d4b…`. |
| Interactive MapLibre Camera Map (`CameraMapView.kt`) | **Verified locally** | MapLibre GL 11.8.0 + OpenFreeMap dark vector basemap (decoupled Collective Database per ADR-003), Map/List toggle, category filters, OSM attribution. |
| Real GPS My Spots + Opt-In Community Sharing | **Verified locally** | Pre-fills live GPS from `FusedLocationProviderClient` / active driving session, editable coordinates, safety comment, private-by-default opt-in sharing switch. |
| Settings Audio Ducking Test & Alert Controls | **Verified locally** | `UserSettingsStore` (`SharedPreferences`) wired to `AlertEngine` (`12s/18s/25s` lead time, community spots toggle, voice toggle) + live TTS ducking test button. |
| Deterministic Alert Engine & Data Gates (Python + Kotlin) | **Verified locally** | 6/6 Python `unittest` + 4/4 Kotlin JUnit passing. |
| Android Debug APK (`app-debug.apk`) | **Verified locally** | `gradle testDebugUnitTest assembleDebug` — `BUILD SUCCESSFUL` (45 tasks). Ready for Pixel road test (`RS-014`). |
| East Bay & South Bay Expansion (OakDOT, Fremont, San José) | **Planned** | Next Phase 3 data expansion milestone. |
| Cloud Sync, Community Moderation & RevenueCat Billing | **Externally blocked** | Requires explicit Founder approval to provision Supabase, Cloudflare R2, and RevenueCat. |

## 3. Actual Test Results
- **Python Suite (`python3 -m unittest discover -s tests -v`)**: **PASS (`Ran 6 tests in 0.001s — OK`)**
- **Android Build & JUnit (`gradle testDebugUnitTest assembleDebug --no-daemon`)**: **BUILD SUCCESSFUL in 3m 8s (45 tasks, 0 failures)**
- **Live DataSF Bundle Validation**: `total_input=75, published_count=74, deduplicated_count=1, rejected_synthetic=0, rejected_missing_lineage=0`

## 4. Coordinate Precision Summary
- **SFMTA AB 645 Speed Cameras (`d5uh-bk84`)**: Official SFMTA GIS coordinates to 14 decimal places (**±5 m precision**), with official `posted_speed` and cardinal direction (`EB`/`WB`/`NB`/`SB`).
- **SFMTA Red-Light Cameras (`uzmr-g2uc`)**: Official SFMTA GeoJSON intersection coordinates to 9 decimal places (**±5 m precision**), with official `directions_enforced`.
- **Upcoming East/South Bay Sources (OakDOT, Fremont PD, San José)**: Intersection-centroid geocoding (**±10–25 m precision**), explicitly tagged with `geo_accuracy_meters` and `confidence` so uncertainty is never hidden.

## 5. Next Highest-Priority Tasks
1. **Pixel Road Test (`RS-014`)**: Install `app-debug.apk` on your Pixel, test **Test Voice Alert (Audio Ducking)** over Spotify/podcasts, inspect the 74 SF cameras on the MapLibre map, save a real GPS My Spot, and run a real San Francisco drive alongside Google Maps.
2. **Expand Verified Bay Area Coverage**: Add verified geocoded coordinates for OakDOT (18 corridors), Fremont PD (12 intersections), Newark (3), Millbrae, and San José DOT.
3. **Phase 4 Backend & Monetization (when founder approves)**: Provision Supabase + Cloudflare R2 + RevenueCat.
