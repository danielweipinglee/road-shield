"""Deterministic local-first geospatial Alert Engine (Reference Implementation).

Mirrors `shared/specifications/alert_engine_spec.md` and `AlertEngine.kt`.
Zero network calls, zero LLM calls.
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


@dataclass(frozen=True)
class GpsFix:
    lat: float
    lon: float
    speed_mps: float
    bearing_deg: float
    accuracy_m: float
    timestamp_ms: int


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


@dataclass(frozen=True)
class MySpotRecord:
    id: str
    name: str
    latitude: float
    longitude: float
    category: str
    alert_radius_meters: int = 400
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


class AlertEngine:
    """Stateful deterministic evaluator with duplicate cooldown suppression."""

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
    ) -> list[AlertEvent]:
        if fix.accuracy_m > MAX_GPS_ACCURACY_M or fix.speed_mps < MIN_MOVING_SPEED_MPS:
            return []

        alerts: list[AlertEvent] = []

        # 1. Verified active enforcement cameras
        camera_alert_dist = min(900.0, max(350.0, fix.speed_mps * 18.0))
        for cam in cameras:
            if cam.operational_status != "verified_active":
                continue
            if self._in_cooldown(cam.id, fix.timestamp_ms):
                continue

            dist = haversine_meters(fix.lat, fix.lon, cam.latitude, cam.longitude)
            if dist > camera_alert_dist:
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

            self._last_alerted[cam.id] = fix.timestamp_ms
            alerts.append(
                AlertEvent(
                    target_id=cam.id,
                    source_type="verified_camera",
                    title=self._camera_title(cam),
                    voice_prompt=self._camera_voice_prompt(cam),
                    distance_meters=round(dist, 1),
                )
            )

        # 2. Private personal My Spots (經常出沒點) & opt-in community-shared spots
        for spot in my_spots:
            if not spot.enabled:
                continue
            if spot.is_community_contributed and not include_community_spots:
                continue
            if self._in_cooldown(spot.id, fix.timestamp_ms):
                continue

            dist = haversine_meters(fix.lat, fix.lon, spot.latitude, spot.longitude)
            if dist > float(spot.alert_radius_meters):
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

    def _in_cooldown(self, target_id: str, now_ms: int) -> bool:
        prev = self._last_alerted.get(target_id)
        return prev is not None and (now_ms - prev) < self._cooldown_ms

    @staticmethod
    def _camera_title(cam: CameraRecord) -> str:
        label = cam.category.replace("_", " ").title()
        return f"Verified {label} Camera"

    @staticmethod
    def _camera_voice_prompt(cam: CameraRecord) -> str:
        if cam.category in ("fixed_speed", "school_zone_speed", "work_zone_speed"):
            if cam.posted_speed_limit_mph:
                return f"Verified speed camera ahead, {cam.posted_speed_limit_mph} miles per hour."
            return "Verified speed camera ahead."
        if cam.category == "red_light":
            return "Verified red light camera ahead."
        if cam.category == "combined_red_light_speed":
            return "Verified red light and speed camera ahead."
        return "Verified traffic enforcement camera ahead."
