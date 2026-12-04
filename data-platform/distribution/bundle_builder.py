"""Deterministic Camera Data Validation & Versioned Release Bundler.

Enforces Road Shield's non-negotiable data quality gates:
1. Never publishes synthetic records into production release bundles.
2. Enforces 100% traceable source lineage (source_id, source_url, license_id).
3. Excludes non-active lifecycle states (announced_planned, removed, decommissioned, etc.).
4. Deduplicates nearby identical-category cameras (< 25m same bearing).
5. Produces a deterministic SHA-256 checksummed release manifest for offline client sync.
"""

from __future__ import annotations

import hashlib
import json
from dataclasses import dataclass
from typing import Any

from validation.alert_engine import angle_diff_deg, haversine_meters

REQUIRED_LINEAGE_FIELDS = (
    "id",
    "latitude",
    "longitude",
    "category",
    "operational_status",
    "source_id",
    "source_url",
    "license_id",
    "last_source_check_at",
)

PROHIBITED_LICENSES = {"osm-odbl-blended", "scraped-proprietary"}


@dataclass(frozen=True)
class ValidationReport:
    total_input: int
    published_count: int
    rejected_synthetic: int
    rejected_missing_lineage: int
    rejected_non_active: int
    rejected_prohibited_license: int
    deduplicated_count: int


def build_release_bundle(
    records: list[dict[str, Any]],
    region: str,
    release_version: str,
    generated_at: str,
) -> tuple[dict[str, Any], ValidationReport]:
    published: list[dict[str, Any]] = []
    rejected_synthetic = 0
    rejected_missing_lineage = 0
    rejected_non_active = 0
    rejected_prohibited_license = 0
    deduplicated_count = 0

    for rec in records:
        if rec.get("is_synthetic", True):
            rejected_synthetic += 1
            continue

        if any(rec.get(field) in (None, "") for field in REQUIRED_LINEAGE_FIELDS):
            rejected_missing_lineage += 1
            continue

        if str(rec.get("license_id", "")).lower() in PROHIBITED_LICENSES:
            rejected_prohibited_license += 1
            continue

        if rec.get("operational_status") != "verified_active":
            rejected_non_active += 1
            continue

        if _is_duplicate(rec, published):
            deduplicated_count += 1
            continue

        published.append(rec)

    published.sort(key=lambda r: r["id"])
    payload_bytes = json.dumps(published, sort_keys=True, separators=(",", ":")).encode("utf-8")
    sha256 = hashlib.sha256(payload_bytes).hexdigest()

    bundle = {
        "schema_version": "1.0",
        "region": region,
        "release_version": release_version,
        "generated_at": generated_at,
        "record_count": len(published),
        "sha256": sha256,
        "cameras": published,
    }
    report = ValidationReport(
        total_input=len(records),
        published_count=len(published),
        rejected_synthetic=rejected_synthetic,
        rejected_missing_lineage=rejected_missing_lineage,
        rejected_non_active=rejected_non_active,
        rejected_prohibited_license=rejected_prohibited_license,
        deduplicated_count=deduplicated_count,
    )
    return bundle, report


def _is_duplicate(candidate: dict[str, Any], existing: list[dict[str, Any]]) -> bool:
    for item in existing:
        if item["category"] != candidate["category"]:
            continue
        dist = haversine_meters(
            float(candidate["latitude"]),
            float(candidate["longitude"]),
            float(item["latitude"]),
            float(item["longitude"]),
        )
        if dist < 25.0:
            b1 = candidate.get("enforced_bearing_deg")
            b2 = item.get("enforced_bearing_deg")
            if b1 is None or b2 is None or angle_diff_deg(float(b1), float(b2)) <= 30.0:
                return True
    return False
