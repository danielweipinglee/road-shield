"""Tests for DataSF (SFMTA) and OakDOT Bay Area municipal camera ingestors."""

import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "data-platform"))

from distribution.bundle_builder import build_release_bundle
from ingestion.datasf_ingestor import normalize_sfmta_redlight_rows, normalize_sfmta_speed_rows
from ingestion.oakdot_ingestor import parse_oakdot_corridor_lines


class TestBayAreaIngestors(unittest.TestCase):
    def test_datasf_redlight_and_speed_normalization_and_bundling(self) -> None:
        redlight_rows = [
            {
                "intersection": "Geary Blvd at Gough St",
                "direction": "EB",
                "latitude": "37.78521",
                "longitude": "-122.42410",
            },
            # Duplicate monthly citation row for same camera -> must dedupe
            {
                "intersection": "Geary Blvd at Gough St",
                "direction": "EB",
                "latitude": "37.78521",
                "longitude": "-122.42410",
            },
        ]
        speed_rows = [
            {
                "corridor": "Fulton St (2nd Ave to Arguello Blvd)",
                "direction": "WB",
                "latitude": 37.77310,
                "longitude": -122.45900,
                "speed_limit": 30,
            },
            # Missing coordinates -> must stay pending_verification and NOT publish
            {
                "corridor": "Ungeocoded Corridor",
                "direction": "NB",
                "speed_limit": 25,
            },
        ]

        rl = normalize_sfmta_redlight_rows(redlight_rows, "https://data.sf.gov/resource/rl-example.json")
        spd = normalize_sfmta_speed_rows(speed_rows, "https://data.sf.gov/resource/spd-example.json")

        self.assertEqual(len(rl), 1)
        self.assertEqual(rl[0]["enforced_bearing_deg"], 90.0)
        self.assertEqual(len(spd), 2)
        self.assertEqual(spd[0]["operational_status"], "verified_active")
        self.assertEqual(spd[1]["operational_status"], "pending_verification")

        bundle, report = build_release_bundle(
            records=rl + spd,
            region="us-ca-bay-area",
            release_version="2026.12.03-bayarea-test",
            generated_at="2026-12-03T18:55:00Z",
        )
        self.assertEqual(report.published_count, 2)
        self.assertEqual(report.rejected_non_active, 1)
        self.assertEqual(bundle["record_count"], 2)

    def test_oakdot_corridor_parser_gates_ungeocoded_records(self) -> None:
        lines = [
            "MLK Jr. Way – from 42nd to 43rd St (30 MPH)",
            "Broadway – from 26th to 27th St (20 MPH)",
        ]
        verified_coords = {
            "MLK Jr. Way | from 42nd to 43rd St": (37.83120, -122.26890),
        }
        records = parse_oakdot_corridor_lines(lines, verified_coords=verified_coords)
        self.assertEqual(len(records), 2)
        self.assertEqual(records[0]["operational_status"], "verified_active")
        self.assertEqual(records[0]["posted_speed_limit_mph"], 30)
        self.assertEqual(records[1]["operational_status"], "pending_verification")
        self.assertEqual(records[1]["posted_speed_limit_mph"], 20)


if __name__ == "__main__":
    unittest.main()
