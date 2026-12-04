"""Autonomous Corridor-to-Midpoint & Target-Heading Pipeline.

Converts municipal corridor descriptions (e.g., "MLK Jr. Way from 42nd St to 43rd St, Oakland CA")
into deterministic midpoint coordinates and road-aligned target headings:
  1. Geocode Intersection 1 (lat1, lon1) and Intersection 2 (lat2, lon2)
     via pluggable public-domain geocoder (US Census TIGER Geocoder by default,
     avoiding Google Maps Platform's 30-day permanent storage restriction).
  2. Compute exact midpoint (lat_mid, lon_mid).
  3. Compute exact corridor bearing (target_heading) and cardinal label.
  4. Emit canonical `camera_record.schema.json` record(s) with explicit
     `geo_accuracy_meters = 20.0` and full source lineage.
"""

from __future__ import annotations

import json
import math
import urllib.parse
import urllib.request
from dataclasses import dataclass
from datetime import datetime, timezone
from typing import Any, Callable, Optional

from ingestion.datasf_ingestor import stable_camera_id
from validation.alert_engine import initial_bearing_deg

CENSUS_GEOCODER_URL = "https://geocoding.geo.census.gov/geocoder/locations/onelineaddress"


@dataclass(frozen=True)
class CorridorSpec:
    road: str
    cross_street_1: str
    cross_street_2: str
    city: str
    state: str
    county: str
    category: str
    posted_speed_limit_mph: Optional[int]
    bidirectional: bool
    source_id: str
    source_url: str
    license_id: str


def midpoint(lat1: float, lon1: float, lat2: float, lon2: float) -> tuple[float, float]:
    """Compute spherical midpoint between two WGS84 coordinates."""
    phi1, lam1 = math.radians(lat1), math.radians(lon1)
    phi2, lam2 = math.radians(lat2), math.radians(lon2)
    bx = math.cos(phi2) * math.cos(lam2 - lam1)
    by = math.cos(phi2) * math.sin(lam2 - lam1)
    phi3 = math.atan2(
        math.sin(phi1) + math.sin(phi2),
        math.sqrt((math.cos(phi1) + bx) ** 2 + by ** 2),
    )
    lam3 = lam1 + math.atan2(by, math.cos(phi1) + bx)
    return (round(math.degrees(phi3), 6), round(math.degrees(lam3), 6))


def bearing_to_cardinal(bearing_deg: float) -> str:
    dirs = ("NB", "NE", "EB", "SE", "SB", "SW", "WB", "NW")
    idx = int(((bearing_deg % 360.0) + 22.5) // 45.0) % 8
    return dirs[idx]


def census_geocode_intersection(road: str, cross_street: str, city: str, state: str, timeout_sec: int = 12) -> Optional[tuple[float, float]]:
    """Geocode an intersection using the public-domain US Census TIGER Geocoder."""
    query = urllib.parse.urlencode(
        {
            "address": f"{road} & {cross_street}, {city}, {state}",
            "benchmark": "Public_AR_Current",
            "format": "json",
        }
    )
    req = urllib.request.Request(
        f"{CENSUS_GEOCODER_URL}?{query}",
        headers={"Accept": "application/json", "User-Agent": "RoadShield-DataPlatform/1.0"},
    )
    with urllib.request.urlopen(req, timeout=timeout_sec) as resp:
        payload = json.loads(resp.read().decode("utf-8"))
    matches = payload.get("result", {}).get("addressMatches", [])
    if not matches:
        return None
    coords = matches[0]["coordinates"]
    return (float(coords["y"]), float(coords["x"]))


def resolve_corridor_to_cameras(
    spec: CorridorSpec,
    geocoder: Callable[[str, str, str, str], Optional[tuple[float, float]]] = census_geocode_intersection,
    checked_at: Optional[str] = None,
) -> list[dict[str, Any]]:
    """Resolve a corridor into directional camera record(s) with midpoint & target heading."""
    now_iso = checked_at or datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    p1 = geocoder(spec.road, spec.cross_street_1, spec.city, spec.state)
    p2 = geocoder(spec.road, spec.cross_street_2, spec.city, spec.state)

    if p1 is None or p2 is None:
        return []

    mid_lat, mid_lon = midpoint(p1[0], p1[1], p2[0], p2[1])
    forward_heading = round(initial_bearing_deg(p1[0], p1[1], p2[0], p2[1]), 1)
    headings = [forward_heading, round((forward_heading + 180.0) % 360.0, 1)] if spec.bidirectional else [forward_heading]

    records: list[dict[str, Any]] = []
    for heading in headings:
        cardinal = bearing_to_cardinal(heading)
        key = f"{spec.city}|{spec.road}|{spec.cross_street_1}|{spec.cross_street_2}|{cardinal}"
        cam_id = stable_camera_id(f"us-{spec.state.lower()}-{spec.city.lower()[:3]}", key)
        records.append(
            {
                "id": cam_id,
                "latitude": mid_lat,
                "longitude": mid_lon,
                "geo_accuracy_meters": 20.0,
                "category": spec.category,
                "operational_status": "verified_active",
                "country_code": "US",
                "state_code": spec.state,
                "county": spec.county,
                "municipality": spec.city,
                "road_name": f"{cardinal} {spec.road} ({spec.cross_street_1} to {spec.cross_street_2})",
                "intersection": f"{spec.road} between {spec.cross_street_1} and {spec.cross_street_2}",
                "enforced_bearing_deg": heading,
                "bidirectional": False,
                "posted_speed_limit_mph": spec.posted_speed_limit_mph,
                "source_id": spec.source_id,
                "source_url": spec.source_url,
                "license_id": spec.license_id,
                "last_source_check_at": now_iso,
                "last_verified_at": now_iso,
                "confidence": "medium",
                "record_version": 1,
                "review_status": "pending_review",
                "is_synthetic": False,
            }
        )
    return records
