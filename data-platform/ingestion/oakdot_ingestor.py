"""Deterministic OakDOT AB 645 Speed Safety Camera directory normalizer.

Records without verified geocoded coordinates are strictly assigned
`operational_status = "pending_verification"` so unverified coordinates
never leak into production driver alerts.
"""

from __future__ import annotations

import re
from datetime import datetime, timezone
from typing import Any, Optional

from ingestion.datasf_ingestor import stable_camera_id

OAKDOT_SOURCE_URL = "https://www.oaklandca.gov/resources/speed-safety-cameras-pilot-program"
OAKDOT_LICENSE_ID = "public-municipal-record-oakland"

# Example official directory line: "MLK Jr. Way – from 42nd to 43rd St (30 MPH)"
CORRIDOR_PATTERN = re.compile(
    r"^(?P<road>.+?)\s*[–—-]\s*(?P<segment>.+?)\s*\((?P<mph>\d{2})\s*MPH\)\s*$",
    re.IGNORECASE,
)


def parse_oakdot_corridor_lines(
    lines: list[str],
    verified_coords: Optional[dict[str, tuple[float, float]]] = None,
    checked_at: Optional[str] = None,
) -> list[dict[str, Any]]:
    """Parse OakDOT official corridor lines into canonical camera records."""
    now_iso = checked_at or datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    coords_map = verified_coords or {}
    records: list[dict[str, Any]] = []

    for raw in lines:
        m = CORRIDOR_PATTERN.match(raw.strip())
        if not m:
            continue
        road = m.group("road").strip()
        segment = m.group("segment").strip()
        mph = int(m.group("mph"))
        key = f"{road} | {segment}"
        cam_id = stable_camera_id("us-ca-oak-spd", key)

        coord = coords_map.get(key)
        has_coords = coord is not None
        records.append(
            {
                "id": cam_id,
                "latitude": round(coord[0], 6) if has_coords else 0.0,
                "longitude": round(coord[1], 6) if has_coords else 0.0,
                "geo_accuracy_meters": 15.0 if has_coords else None,
                "category": "fixed_speed",
                "operational_status": "verified_active" if has_coords else "pending_verification",
                "country_code": "US",
                "state_code": "CA",
                "county": "Alameda",
                "municipality": "Oakland",
                "road_name": road,
                "intersection": f"{road} ({segment})",
                "enforced_bearing_deg": None,
                "bidirectional": True,
                "posted_speed_limit_mph": mph,
                "source_id": "oakdot-ab645-speed",
                "source_url": OAKDOT_SOURCE_URL,
                "license_id": OAKDOT_LICENSE_ID,
                "last_source_check_at": now_iso,
                "last_verified_at": now_iso if has_coords else None,
                "confidence": "high" if has_coords else "medium",
                "record_version": 1,
                "review_status": "admin_approved" if has_coords else "pending_review",
                "is_synthetic": False,
            }
        )

    return records
