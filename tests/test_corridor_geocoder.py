"""Tests for the autonomous corridor-to-midpoint & target-heading pipeline."""

import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "data-platform"))

from normalization.corridor_geocoder import CorridorSpec, bearing_to_cardinal, midpoint, resolve_corridor_to_cameras


class TestCorridorGeocoder(unittest.TestCase):
    def test_computes_midpoint_and_bidirectional_headings(self) -> None:
        # Synthetic Geary Blvd & 7th Ave -> Geary Blvd & 8th Ave (westbound ~270 deg)
        fake_coords = {
            ("Geary Blvd", "7th Ave"): (37.78050, -122.46500),
            ("Geary Blvd", "8th Ave"): (37.78050, -122.46620),
        }

        def stub_geocoder(road: str, cross: str, city: str, state: str):
            return fake_coords.get((road, cross))

        spec = CorridorSpec(
            road="Geary Blvd",
            cross_street_1="7th Ave",
            cross_street_2="8th Ave",
            city="San Francisco",
            state="CA",
            county="San Francisco",
            category="fixed_speed",
            posted_speed_limit_mph=30,
            bidirectional=True,
            source_id="sfmta-ab645-speed",
            source_url="https://www.sfmta.com/speedcameras",
            license_id="public-municipal-open-data",
        )

        cameras = resolve_corridor_to_cameras(spec, geocoder=stub_geocoder, checked_at="2026-12-04T08:40:00Z")
        self.assertEqual(len(cameras), 2)
        self.assertAlmostEqual(cameras[0]["latitude"], 37.78050, places=4)
        self.assertAlmostEqual(cameras[0]["longitude"], -122.46560, places=4)
        self.assertEqual(bearing_to_cardinal(cameras[0]["enforced_bearing_deg"]), "WB")
        self.assertEqual(bearing_to_cardinal(cameras[1]["enforced_bearing_deg"]), "EB")
        self.assertEqual(cameras[0]["geo_accuracy_meters"], 20.0)
        self.assertFalse(cameras[0]["is_synthetic"])

    def test_returns_empty_if_intersection_unmatched(self) -> None:
        spec = CorridorSpec(
            road="Unknown Rd",
            cross_street_1="A St",
            cross_street_2="B St",
            city="Oakland",
            state="CA",
            county="Alameda",
            category="fixed_speed",
            posted_speed_limit_mph=30,
            bidirectional=False,
            source_id="oakdot-ab645-speed",
            source_url="https://www.oaklandca.gov/resources/speed-safety-cameras-pilot-program",
            license_id="public-municipal-record-oakland",
        )
        self.assertEqual(resolve_corridor_to_cameras(spec, geocoder=lambda *_: None), [])


if __name__ == "__main__":
    unittest.main()
