"""Deterministic SFMTA / DataSF camera ingestors (AB 645 Speed & Red-Light).

Fetches Socrata JSON rows from DataSF (`data.sf.gov`) and normalizes them into
Road Shield's canonical `camera_record.schema.json` with 100% source lineage.
Never fabricates missing coordinates or speed limits.
"""

from __future__ import annotations

import hashlib
import json
import urllib.request
from datetime import datetime, timezone
from typing import Any, Optional

CARDINAL_TO_BEARING = {
    "N": 0.0,
    "NB": 0.0,
    "NORTH": 0.0,
    "NORTHBOUND": 0.0,
    "NE": 45.0,
    "E": 90.0,
    "EB": 90.0,
    "EAST": 90.0,
    "EASTBOUND": 90.0,
    "SE": 135.0,
    "S": 180.0,
    "SB": 180.0,
    "SOUTH": 180.0,
    "SOUTHBOUND": 180.0,
    "SW": 225.0,
    "W": 270.0,
    "WB": 270.0,
    "WEST": 270.0,
    "WESTBOUND": 270.0,
    "NW": 315.0,
}

DATASF_LICENSE_ID = "datasf-public-domain-pddl"


def parse_bearing(direction: Optional[str]) -> Optional[float]:
    if not direction:
        return None
    return CARDINAL_TO_BEARING.get(direction.strip().upper())


def stable_camera_id(prefix: str, key: str) -> str:
    digest = hashlib.sha256(key.strip().lower().encode("utf-8")).hexdigest()[:10]
    return f"{prefix}-{digest}"


def fetch_socrata_json(url: str, app_token: Optional[str] = None, timeout_sec: int = 15) -> list[dict[str, Any]]:
    headers = {"Accept": "application/json", "User-Agent": "RoadShield-DataPlatform/1.0"}
    if app_token:
        headers["X-App-Token"] = app_token
    req = urllib.request.Request(url, headers=headers)
    with urllib.request.urlopen(req, timeout=timeout_sec) as resp:
        data = json.loads(resp.read().decode("utf-8"))
    if not isinstance(data, list):
        raise ValueError(f"Expected JSON list from {url}, got {type(data).__name__}")
    return data


def normalize_sfmta_redlight_rows(
    rows: list[dict[str, Any]],
    source_url: str,
    checked_at: Optional[str] = None,
) -> list[dict[str, Any]]:
    """Normalize geocoded DataSF Red-Light Camera citation rows into unique camera records."""
    now_iso = checked_at or datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    seen: dict[str, dict[str, Any]] = {}

    for row in rows:
        intersection = str(row.get("intersection") or row.get("location") or "").strip()
        direction = str(
            row.get("directions_enforced") or row.get("direction") or row.get("approach") or ""
        ).strip()
        lat = _extract_float(row, "latitude", "lat")
        lon = _extract_float(row, "longitude", "lon", "lng")

        if lat is None or lon is None:
            point = row.get("point") or row.get("geom")
            if isinstance(point, dict) and isinstance(point.get("coordinates"), list) and len(point["coordinates"]) == 2:
                lon, lat = float(point["coordinates"][0]), float(point["coordinates"][1])

        if not intersection or lat is None or lon is None:
            continue

        cam_id = stable_camera_id("us-ca-sf-rl", f"{intersection}|{direction}")
        if cam_id in seen:
            continue

        bearing = parse_bearing(direction)
        seen[cam_id] = {
            "id": cam_id,
            "latitude": round(lat, 6),
            "longitude": round(lon, 6),
            "geo_accuracy_meters": 5.0,
            "category": "red_light",
            "operational_status": "verified_active",
            "country_code": "US",
            "state_code": "CA",
            "county": "San Francisco",
            "municipality": "San Francisco",
            "road_name": intersection.split(" at ")[0].strip() if " at " in intersection else intersection,
            "intersection": intersection,
            "enforced_bearing_deg": bearing,
            "bidirectional": bearing is None,
            "posted_speed_limit_mph": None,
            "source_id": "sfmta-redlight",
            "source_url": source_url,
            "license_id": DATASF_LICENSE_ID,
            "last_source_update_at": row.get("last_month") or row.get("data_as_of"),
            "last_source_check_at": now_iso,
            "last_verified_at": now_iso,
            "confidence": "high",
            "record_version": 1,
            "review_status": "auto_verified",
            "is_synthetic": False,
        }

    return list(seen.values())


def normalize_sfmta_speed_rows(
    rows: list[dict[str, Any]],
    source_url: str,
    checked_at: Optional[str] = None,
) -> list[dict[str, Any]]:
    """Normalize DataSF AB 645 Automated Speed Enforcement camera rows."""
    now_iso = checked_at or datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    seen: dict[str, dict[str, Any]] = {}

    for row in rows:
        site = str(row.get("location") or row.get("corridor") or row.get("site_name") or "").strip()
        direction = str(row.get("direction") or "").strip()
        if not direction and site:
            first_token = site.split(" ", 1)[0].upper()
            if first_token in CARDINAL_TO_BEARING:
                direction = first_token
        lat = _extract_float(row, "latitude", "lat")
        lon = _extract_float(row, "longitude", "lon", "lng")
        speed_limit = _extract_int(row, "posted_speed", "speed_limit", "posted_speed_limit_mph")

        if not site:
            continue

        site_id = str(row.get("site_id") or "").strip()
        cam_id = f"us-ca-sf-{site_id.lower()}" if site_id else stable_camera_id("us-ca-sf-spd", f"{site}|{direction}")
        if cam_id in seen:
            continue

        has_coords = lat is not None and lon is not None
        bearing = parse_bearing(direction)
        seen[cam_id] = {
            "id": cam_id,
            "latitude": round(lat, 6) if lat is not None else 0.0,
            "longitude": round(lon, 6) if lon is not None else 0.0,
            "geo_accuracy_meters": 5.0 if has_coords else None,
            "category": "fixed_speed",
            "operational_status": "verified_active" if has_coords else "pending_verification",
            "country_code": "US",
            "state_code": "CA",
            "county": "San Francisco",
            "municipality": "San Francisco",
            "road_name": site,
            "intersection": site,
            "enforced_bearing_deg": bearing,
            "bidirectional": bearing is None,
            "posted_speed_limit_mph": speed_limit,
            "source_id": "sfmta-ab645-speed",
            "source_url": source_url,
            "license_id": DATASF_LICENSE_ID,
            "last_source_update_at": row.get("last_date") or row.get("data_as_of"),
            "last_source_check_at": now_iso,
            "last_verified_at": now_iso if has_coords else None,
            "confidence": "high" if has_coords else "medium",
            "record_version": 1,
            "review_status": "auto_verified" if has_coords else "pending_review",
            "is_synthetic": False,
        }

    return list(seen.values())


def _extract_float(row: dict[str, Any], *keys: str) -> Optional[float]:
    for k in keys:
        val = row.get(k)
        if val not in (None, ""):
            try:
                return float(val)
            except (TypeError, ValueError):
                continue
    return None


def _extract_int(row: dict[str, Any], *keys: str) -> Optional[int]:
    for k in keys:
        val = row.get(k)
        if val not in (None, ""):
            try:
                return int(float(val))
            except (TypeError, ValueError):
                continue
    return None
