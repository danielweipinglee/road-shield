"""Tests for Road Shield camera data validation and release bundling gates."""

import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "data-platform"))

from distribution.bundle_builder import build_release_bundle


def _base_record(**overrides):
    rec = {
        "id": "us-ca-sf-001",
        "latitude": 37.78100,
        "longitude": -122.46000,
        "category": "fixed_speed",
        "operational_status": "verified_active",
        "source_id": "sfmta-ab645-speed",
        "source_url": "https://data.sf.gov/resource/example",
        "license_id": "public-municipal-open-data",
        "last_source_check_at": "2026-12-03T16:00:00Z",
        "enforced_bearing_deg": 90.0,
        "is_synthetic": False,
    }
    rec.update(overrides)
    return rec


class TestReleaseBundleBuilder(unittest.TestCase):
    def test_enforces_synthetic_lineage_lifecycle_license_and_dedupe_gates(self) -> None:
        records = [
            _base_record(id="us-ca-sf-001"),
            # Duplicate within 10m same bearing -> must dedupe
            _base_record(id="us-ca-sf-001-dup", latitude=37.78105, longitude=-122.46000),
            # Synthetic -> must reject
            _base_record(id="syn-001", is_synthetic=True),
            # Missing source_url -> must reject
            _base_record(id="us-ca-sf-nolineage", source_url=""),
            # Planned camera -> must exclude from active bundle
            _base_record(id="us-ca-sf-planned", operational_status="announced_planned"),
            # Removed camera -> must exclude from active bundle
            _base_record(id="us-ca-sm-removed", operational_status="removed"),
            # ODbL blended -> must reject per ADR-003
            _base_record(id="us-ca-osm-tainted", license_id="osm-odbl-blended"),
        ]

        bundle, report = build_release_bundle(
            records=records,
            region="us-ca-bay-area",
            release_version="2026.12.03-r1",
            generated_at="2026-12-03T16:30:00Z",
        )

        self.assertEqual(report.published_count, 1)
        self.assertEqual(report.deduplicated_count, 1)
        self.assertEqual(report.rejected_synthetic, 1)
        self.assertEqual(report.rejected_missing_lineage, 1)
        self.assertEqual(report.rejected_non_active, 2)
        self.assertEqual(report.rejected_prohibited_license, 1)
        self.assertEqual(bundle["record_count"], 1)
        self.assertEqual(bundle["cameras"][0]["id"], "us-ca-sf-001")
        self.assertEqual(len(bundle["sha256"]), 64)


if __name__ == "__main__":
    unittest.main()
