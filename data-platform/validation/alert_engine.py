"""Deterministic local-first geospatial Alert Engine v2 (Reference Implementation).

Features:
- Spatial grid index (~5 km cells) for O(1) candidate lookup (anti-overheating).
- Two-stage adaptive GPS distance hint (`nearest_candidate_meters`).
- Configurable speed alert threshold (default +8 mph over posted limit, optional quiet mode).
- Dynamic speed-based warning distances for Speed Cameras, Red-Light Cameras, and My Spots.
- California right-turn-on-red voice reminder for red-light cameras.
- Opt-in community-shared spots with distinct voice & opt-out toggle.
"""

from __future__ import annotations

import math
from dataclasses import dataclass
from typing import Iterable, Optional

EARTH_RADIUS_M = 6_371_000.0
MAX_GPS_ACCURACY_M = 35.0
MIN_MOVING_SPEED_MPS = 2.2
MAX_APPROACH_ANGLE_DEG = 35.0
MAX_CAMERA_CROSS_TRACK_M = 35.0
MAX_MY_SPOT_CROSS_TRACK_M = 75.0
MAX_DIRECTION_DIFF_DEG = 40.0
COOLDOWN_MS = 90_000
GRID_CELL_DEG = 0.05  # ~5.5 km latitude cells
APPROACH_HIGH_PRECISION_RADIUS_M = 1_500.0


@dataclass(frozen=True)
class GpsFix:
    lat: float
    lon: float
    speed_mps: float
    bearing_deg: float
    accuracy_m: float
    timestamp_ms: int

    @property
    def speed_mph(self) -> float:
        return self.speed_mps * 2.23694


@dataclass(frozen=True)
class CameraRecord:
    id: str
    latitude: float
    longitude: float
    category: str
    operational_status: str
    enforced_bearing_deg: Optional[float] = None
    bidirectional: bool = False
    posted_speed_limit_mph: Optional[int] = None
    road_name: Optional[str] = None
    enforces_right_turn_on_red: bool = False


@dataclass(frozen=True)
class MySpotRecord:
    id: str
    name: str
    latitude: float
    longitude: float
    category: str
    alert_radius_meters: int = 400
    use_dynamic_distance: bool = True
    enforced_bearing_deg: Optional[float] = None
    enabled: bool = True
    custom_voice_prompt: Optional[str] = None
    comment: Optional[str] = None
    sharing_visibility: str = "private"  # "private" | "shared_community"
    is_community_contributed: bool = False


@dataclass(frozen=True)
class AlertEvent:
    target_id: str
    source_type: str  # "verified_camera" | "my_spot" | "community_spot"
    title: str
    voice_prompt: str
    distance_meters: float
    is_speed_escalated: bool = False


def haversine_meters(lat1: float, lon1: float, lat2: float, lon2: float) -> float:
    phi1, phi2 = math.radians(lat1), math.radians(lat2)
    d_phi = math.radians(lat2 - lat1)
    d_lambda = math.radians(lon2 - lon1)
    a = math.sin(d_phi / 2.0) ** 2 + math.cos(phi1) * math.cos(phi2) * math.sin(d_lambda / 2.0) ** 2
    return 2.0 * EARTH_RADIUS_M * math.atan2(math.sqrt(a), math.sqrt(1.0 - a))


def initial_bearing_deg(lat1: float, lon1: float, lat2: float, lon2: float) -> float:
    phi1, phi2 = math.radians(lat1), math.radians(lat2)
    d_lambda = math.radians(lon2 - lon1)
    x = math.sin(d_lambda) * math.cos(phi2)
    y = math.cos(phi1) * math.sin(phi2) - math.sin(phi1) * math.cos(phi2) * math.cos(d_lambda)
    return (math.degrees(math.atan2(x, y)) + 360.0) % 360.0


def angle_diff_deg(a: float, b: float) -> float:
    diff = abs((a - b) % 360.0)
    return 360.0 - diff if diff > 180.0 else diff


def grid_cell(lat: float, lon: float) -> tuple[int, int]:
    return (math.floor(lat / GRID_CELL_DEG), math.floor(lon / GRID_CELL_DEG))


def query_nearby_cells(lat: float, lon: float, index: dict[tuple[int, int], list]) -> list:
    cx, cy = grid_cell(lat, lon)
    out: list = []
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            bucket = index.get((cx + dx, cy + dy))
            if bucket:
                out.extend(bucket)
    return out


class AlertEngine:
    """Stateful deterministic evaluator with spatial grid indexing and cooldown suppression."""

    def __init__(self, cooldown_ms: int = COOLDOWN_MS) -> None:
        self._cooldown_ms = cooldown_ms
        self._last_alerted: dict[str, int] = {}

    def reset(self) -> None:
        self._last_alerted.clear()

    def evaluate(
        self,
        fix: GpsFix,
        cameras: Iterable[CameraRecord],
        my_spots: Iterable[MySpotRecord],
        include_community_spots: bool = True,
        warning_lead_seconds: int = 18,
        speed_threshold_offset_mph: int = 8,
        only_alert_when_over_speed_threshold: bool = False,
    ) -> list[AlertEvent]:
        if fix.accuracy_m > MAX_GPS_ACCURACY_M or fix.speed_mps < MIN_MOVING_SPEED_MPS:
            return []

        cam_index: dict[tuple[int, int], list[CameraRecord]] = {}
        for c in cameras:
            if c.operational_status == "verified_active":
                cam_index.setdefault(grid_cell(c.latitude, c.longitude), []).append(c)

        spot_index: dict[tuple[int, int], list[MySpotRecord]] = {}
        for s in my_spots:
            if s.enabled and (include_community_spots or not s.is_community_contributed):
                spot_index.setdefault(grid_cell(s.latitude, s.longitude), []).append(s)

        alerts: list[AlertEvent] = []

        # 1. Verified active enforcement cameras (spatially filtered)
        for cam in query_nearby_cells(fix.lat, fix.lon, cam_index):
            if self._in_cooldown(cam.id, fix.timestamp_ms):
                continue

            if cam.category == "red_light":
                alert_dist = min(500.0, max(200.0, fix.speed_mps * warning_lead_seconds))
            else:
                alert_dist = min(900.0, max(350.0, fix.speed_mps * warning_lead_seconds))

            dist = haversine_meters(fix.lat, fix.lon, cam.latitude, cam.longitude)
            if dist > alert_dist:
                continue

            bearing_to_cam = initial_bearing_deg(fix.lat, fix.lon, cam.latitude, cam.longitude)
            approach_angle = angle_diff_deg(fix.bearing_deg, bearing_to_cam)
            if approach_angle > MAX_APPROACH_ANGLE_DEG:
                continue

            cross_track = dist * math.sin(math.radians(approach_angle))
            if cross_track > MAX_CAMERA_CROSS_TRACK_M:
                continue

            if cam.enforced_bearing_deg is not None and not cam.bidirectional:
                if angle_diff_deg(fix.bearing_deg, cam.enforced_bearing_deg) > MAX_DIRECTION_DIFF_DEG:
                    continue

            is_speed_cam = cam.category in ("fixed_speed", "school_zone_speed", "work_zone_speed", "combined_red_light_speed")
            is_escalated = False
            if is_speed_cam and cam.posted_speed_limit_mph is not None:
                trigger_mph = cam.posted_speed_limit_mph + speed_threshold_offset_mph
                is_escalated = fix.speed_mph >= trigger_mph
                if only_alert_when_over_speed_threshold and not is_escalated:
                    continue

            self._last_alerted[cam.id] = fix.timestamp_ms
            alerts.append(
                AlertEvent(
                    target_id=cam.id,
                    source_type="verified_camera",
                    title=self._camera_title(cam),
                    voice_prompt=self._camera_voice_prompt(cam, is_escalated),
                    distance_meters=round(dist, 1),
                    is_speed_escalated=is_escalated,
                )
            )

        # 2. Private personal My Spots & opt-in community spots (spatially filtered)
        for spot in query_nearby_cells(fix.lat, fix.lon, spot_index):
            if self._in_cooldown(spot.id, fix.timestamp_ms):
                continue

            if spot.use_dynamic_distance:
                dynamic_dist = min(900.0, max(250.0, fix.speed_mps * warning_lead_seconds))
                alert_dist = max(float(spot.alert_radius_meters), dynamic_dist)
            else:
                alert_dist = float(spot.alert_radius_meters)

            dist = haversine_meters(fix.lat, fix.lon, spot.latitude, spot.longitude)
            if dist > alert_dist:
                continue

            bearing_to_spot = initial_bearing_deg(fix.lat, fix.lon, spot.latitude, spot.longitude)
            approach_angle = angle_diff_deg(fix.bearing_deg, bearing_to_spot)
            if approach_angle > MAX_APPROACH_ANGLE_DEG:
                continue

            cross_track = dist * math.sin(math.radians(approach_angle))
            if cross_track > MAX_MY_SPOT_CROSS_TRACK_M:
                continue

            if spot.enforced_bearing_deg is not None:
                if angle_diff_deg(fix.bearing_deg, spot.enforced_bearing_deg) > MAX_DIRECTION_DIFF_DEG:
                    continue

            self._last_alerted[spot.id] = fix.timestamp_ms
            if spot.is_community_contributed:
                source_type = "community_spot"
                title = f"Community Spot: {spot.name}"
                voice = f"Community awareness spot ahead: {spot.name}. Drive safely."
            else:
                source_type = "my_spot"
                title = f"My Spot: {spot.name}"
                voice = spot.custom_voice_prompt or f"Approaching your saved awareness location: {spot.name}. Drive safely."
            alerts.append(
                AlertEvent(
                    target_id=spot.id,
                    source_type=source_type,
                    title=title,
                    voice_prompt=voice,
                    distance_meters=round(dist, 1),
                )
            )

        alerts.sort(key=lambda a: a.distance_meters)
        return alerts

    def needs_high_precision_gps(
        self,
        lat: float,
        lon: float,
        cameras: Iterable[CameraRecord],
        my_spots: Iterable[MySpotRecord],
    ) -> bool:
        """Two-stage adaptive GPS hint: True only when within 1.5 km of an active target."""
        for c in cameras:
            if c.operational_status == "verified_active":
                if haversine_meters(lat, lon, c.latitude, c.longitude) <= APPROACH_HIGH_PRECISION_RADIUS_M:
                    return True
        for s in my_spots:
            if s.enabled:
                if haversine_meters(lat, lon, s.latitude, s.longitude) <= APPROACH_HIGH_PRECISION_RADIUS_M:
                    return True
        return False

    def _in_cooldown(self, target_id: str, now_ms: int) -> bool:
        prev = self._last_alerted.get(target_id)
        return prev is not None and (now_ms - prev) < self._cooldown_ms

    @staticmethod
    def _camera_title(cam: CameraRecord) -> str:
        label = cam.category.replace("_", " ").title()
        return f"Verified {label} Camera"

    @staticmethod
    def _camera_voice_prompt(cam: CameraRecord, is_escalated: bool) -> str:
        if cam.category in ("fixed_speed", "school_zone_speed", "work_zone_speed"):
            if cam.posted_speed_limit_mph:
                if is_escalated:
                    return f"Caution, verified speed camera ahead, {cam.posted_speed_limit_mph} miles per hour. Slow down."
                return f"Verified speed camera ahead, {cam.posted_speed_limit_mph} miles per hour."
            return "Verified speed camera ahead."
        if cam.category == "red_light":
            if cam.enforces_right_turn_on_red:
                return "Verified red light camera ahead. Full stop required on right turn."
            return "Verified red light camera ahead."
        if cam.category == "combined_red_light_speed":
            return "Verified red light and speed camera ahead."
        if cam.category == "express_lane_hov":
            return "Express lane enforcement zone ahead."
        return "Verified traffic enforcement camera ahead."
