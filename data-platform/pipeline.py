"""Road Shield Bay Area Camera Data Pipeline CLI.

Orchestrates deterministic ingestion -> normalization -> validation -> SHA-256
release bundling for San Francisco Bay Area authoritative municipal sources.
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent
sys.path.insert(0, str(ROOT))

from distribution.bundle_builder import build_release_bundle
from ingestion.datasf_ingestor import (
    fetch_socrata_json,
    normalize_sfmta_redlight_rows,
    normalize_sfmta_speed_rows,
)


def run_pipeline(
    redlight_url: str | None,
    speed_url: str | None,
    output_path: Path,
    release_version: str,
) -> dict:
    app_token = os.environ.get("DATASF_APP_TOKEN")
    now_iso = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    records: list[dict] = []

    if redlight_url:
        rl_rows = fetch_socrata_json(redlight_url, app_token=app_token)
        records.extend(normalize_sfmta_redlight_rows(rl_rows, redlight_url, checked_at=now_iso))

    if speed_url:
        spd_rows = fetch_socrata_json(speed_url, app_token=app_token)
        records.extend(normalize_sfmta_speed_rows(spd_rows, speed_url, checked_at=now_iso))

    bundle, report = build_release_bundle(
        records=records,
        region="us-ca-bay-area",
        release_version=release_version,
        generated_at=now_iso,
    )

    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_text(json.dumps(bundle, indent=2), encoding="utf-8")
    return {
        "output": str(output_path),
        "published_count": report.published_count,
        "rejected_synthetic": report.rejected_synthetic,
        "rejected_missing_lineage": report.rejected_missing_lineage,
        "rejected_non_active": report.rejected_non_active,
        "rejected_prohibited_license": report.rejected_prohibited_license,
        "deduplicated_count": report.deduplicated_count,
        "sha256": bundle["sha256"],
    }


def main() -> None:
    parser = argparse.ArgumentParser(description="Road Shield Bay Area camera release pipeline")
    parser.add_argument("--redlight-url", default=None, help="DataSF Socrata JSON endpoint for red-light cameras")
    parser.add_argument("--speed-url", default=None, help="DataSF Socrata JSON endpoint for AB 645 speed cameras")
    parser.add_argument("--version", default="dev-local", help="Release version identifier")
    parser.add_argument(
        "--output",
        default=str(ROOT / "distribution" / "out" / "bay_area_release.json"),
        help="Output bundle path",
    )
    args = parser.parse_args()
    summary = run_pipeline(args.redlight_url, args.speed_url, Path(args.output), args.version)
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
