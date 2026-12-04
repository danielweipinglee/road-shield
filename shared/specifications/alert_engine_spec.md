# Road Shield — Deterministic Geospatial Alert Engine Specification (v1.0)

Both the Python reference implementation (`data-platform/validation/alert_engine.py`), Android Kotlin engine (`apps/android/.../AlertEngine.kt`), and future iOS Swift engine MUST implement this exact specification and pass 100% of `shared/geospatial-fixtures/synthetic_bay_area_scenarios.json`.

## 1. Inputs
- **GPS Fix**: `(lat, lon, speed_mps, bearing_deg, accuracy_m, timestamp_ms)`
- **Verified Cameras**: Local records filtered strictly to `operational_status == "verified_active"`.
- **My Spots**: Local private records filtered strictly to `enabled == true`.

## 2. Pre-Filtering (Noise & Stationary Suppression)
1. **Poor GPS accuracy**: Ignore fix if `accuracy_m > 35.0`.
2. **Stationary / walking / GPS drift**: Ignore fix if `speed_mps < 2.2` (~5 mph).

## 3. Alert Trigger Criteria
For each candidate target (Camera or My Spot):
1. **Distance Threshold**:
   - Compute Haversine distance `d` (meters) from vehicle to target.
   - Camera alert distance: `max(350m, speed_mps * 18s)` capped at `900m` (speed-adaptive warning window ~18 seconds ahead).
   - My Spot alert distance: `spot.alert_radius_meters` (default `400m`).
   - Reject if `d > alert_distance`.
2. **Forward Approach Cone (Approaching vs. Passed)**:
   - Compute initial bearing `b_to_target` from vehicle to target.
   - Compute angular difference `approach_angle = angle_diff(vehicle.bearing_deg, b_to_target)`.
   - Reject if `approach_angle > 35°` (prevents alerting after passing or on perpendicular cross streets).
3. **Cross-Track Lateral Offset (Parallel Road Rejection)**:
   - Compute approximate perpendicular cross-track distance: `cross_track = d * sin(radians(approach_angle))`.
   - For **Cameras**: reject if `cross_track > 35.0m` (eliminates parallel frontage roads / adjacent highway lanes).
   - For **My Spots**: reject if `cross_track > 75.0m` (personal awareness zones are slightly wider by design).
4. **Enforced Travel Direction (Opposite-Direction Rejection)**:
   - If target has `enforced_bearing_deg != null` and `bidirectional == false`:
     - Compute `dir_diff = angle_diff(vehicle.bearing_deg, enforced_bearing_deg)`.
     - Reject if `dir_diff > 40°` (eliminates opposite-direction traffic alerts).
5. **Duplicate Cooldown Suppression**:
   - Maintain `last_alerted_at[target_id]`.
   - Suppress alert if `(fix.timestamp_ms - last_alerted_at[target_id]) < 90_000 ms` (90 seconds).

## 4. Distinct Voice Output Contract
- **Verified Camera**: `"Verified fixed speed camera ahead, 35 miles per hour."` (or `"Verified red light camera ahead."`).
- **Private My Spot**: `"Approaching your saved awareness location: <name>. Drive safely."` (never claims live enforcement).
- **Opt-In Community Spot**: `"Community awareness spot ahead: <name>. Drive safely."` (only evaluated when user has enabled `include_community_spots`; never claims live police or verified fixed camera).
