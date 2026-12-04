"""Automated geospatial replay tests driven by shared/geospatial-fixtures/."""

import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "data-platform"))

from validation.alert_engine import AlertEngine, CameraRecord, GpsFix, MySpotRecord


class TestGeospatialAlertEngine(unittest.TestCase):
    def setUp(self) -> None:
        fixture_path = ROOT / "shared" / "geospatial-fixtures" / "synthetic_bay_area_scenarios.json"
        with fixture_path.open("r", encoding="utf-8") as f:
            self.data = json.load(f)

        self.cameras = [
            CameraRecord(
                id=c["id"],
                latitude=c["latitude"],
                longitude=c["longitude"],
                category=c["category"],
                operational_status=c["operational_status"],
                enforced_bearing_deg=c.get("enforced_bearing_deg"),
                bidirectional=c.get("bidirectional", False),
                posted_speed_limit_mph=c.get("posted_speed_limit_mph"),
                road_name=c.get("road_name"),
            )
            for c in self.data["cameras"]
        ]
        self.my_spots = [
            MySpotRecord(
                id=s["id"],
                name=s["name"],
                latitude=s["latitude"],
                longitude=s["longitude"],
                category=s["category"],
                alert_radius_meters=s["alert_radius_meters"],
                enforced_bearing_deg=s.get("enforced_bearing_deg"),
                enabled=s["enabled"],
                comment=s.get("comment"),
                sharing_visibility=s.get("sharing_visibility", "private"),
                is_community_contributed=s.get("is_community_contributed", False),
            )
            for s in self.data["my_spots"]
        ]

    def test_all_shared_geospatial_scenarios(self) -> None:
        for scenario in self.data["scenarios"]:
            with self.subTest(scenario=scenario["name"]):
                engine = AlertEngine()
                fired_ids: list[str] = []
                for raw_fix in scenario["fixes"]:
                    fix = GpsFix(**raw_fix)
                    events = engine.evaluate(fix, self.cameras, self.my_spots)
                    fired_ids.extend(e.target_id for e in events)
                self.assertEqual(fired_ids, scenario["expected_alert_ids"])

    def test_voice_prompts_distinguish_cameras_and_my_spots(self) -> None:
        engine = AlertEngine()
        cam_fix = GpsFix(37.78100, -122.46350, 15.0, 90.0, 5.0, 100000)
        cam_events = engine.evaluate(cam_fix, self.cameras, self.my_spots)
        self.assertEqual(len(cam_events), 1)
        self.assertEqual(cam_events[0].source_type, "verified_camera")
        self.assertIn("Verified speed camera ahead", cam_events[0].voice_prompt)

        spot_fix = GpsFix(37.78100, -122.44350, 13.0, 90.0, 5.0, 200000)
        spot_events = engine.evaluate(spot_fix, self.cameras, self.my_spots)
        self.assertEqual(len(spot_events), 1)
        self.assertEqual(spot_events[0].source_type, "my_spot")
        self.assertIn("Approaching your saved awareness location", spot_events[0].voice_prompt)
        self.assertNotIn("police", spot_events[0].voice_prompt.lower())

    def test_opt_in_community_spot_respects_user_toggle(self) -> None:
        fix = GpsFix(37.78100, -122.43300, 13.0, 90.0, 6.0, 300000)

        engine_off = AlertEngine()
        self.assertEqual(engine_off.evaluate(fix, self.cameras, self.my_spots, include_community_spots=False), [])

        engine_on = AlertEngine()
        events = engine_on.evaluate(fix, self.cameras, self.my_spots, include_community_spots=True)
        self.assertEqual(len(events), 1)
        self.assertEqual(events[0].target_id, "syn-community-002")
        self.assertEqual(events[0].source_type, "community_spot")
        self.assertIn("Community awareness spot ahead", events[0].voice_prompt)


if __name__ == "__main__":
    unittest.main()
