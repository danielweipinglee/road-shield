# Road Shield — Authoritative Data Source Registry (San Francisco Bay Area)

*Last updated: 2026-12-03 | Scope: Initial Launch Geography (SF Bay Area)*

## 1. Licensing & Legal Architecture Decision (CRITICAL)
1. **Municipal Public Records / Open Data (Primary Strategy)**: Government-published camera locations (DataSF, OakDOT, San José DOT, Fremont PD, Newark, Millbrae) are authoritative public-safety disclosures. Commercial redistribution is generally permitted under municipal open-data licenses (e.g., Public Domain / ODC-PDDL / CC0-equivalent) with attribution. **Action before production**: Archive exact Terms of Use snapshots for each portal.
2. **OpenStreetMap (`highway=speed_camera`, `enforcement=maxspeed`) — ODbL Isolation Rule**:
   - Under **ODbL 1.0**, commercial use is permitted, attribution (`© OpenStreetMap contributors`) is mandatory, and closed-source app code is unaffected.
   - **However**, blending OSM camera nodes into our proprietary camera table creates a **Derivative Database**, triggering ODbL Share-Alike obligations for the blended database.
   - **Decision (ADR-003)**: Do **NOT** blend OSM camera nodes into Road Shield's authoritative municipal camera dataset. Treat municipal records + verified user corrections as an independent proprietary dataset. Use OSM-derived vector tiles ONLY as a decoupled map display layer (Collective Database) via MapLibre + self-hosted Protomaps/PMTiles or commercial tile provider (never `tile.openstreetmap.org`).
3. **Prohibited Sources**: Never scrape Google Maps, Waze, Radarbot, SCDB, or any proprietary competitor database without an explicit commercial license.

## 2. San Francisco Bay Area Authoritative Source Registry

| Source ID | Jurisdiction / Owner | Enforcement Categories | Access Method & Format | Expected Update Cadence | Commercial Rights / Attribution | Status & Coverage Notes |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `sfmta-ab645-speed` | San Francisco Municipal Transportation Agency (SFMTA) / DataSF | Fixed speed cameras (AB 645), School-zone speed | DataSF (`data.sf.gov`) "Automated Speed Enforcement Citations" (Socrata JSON/CSV/OData) + `sfmta.com/speedcameras` | Every 6 hours (API) / Daily (web) | Public municipal open data; attribute SFMTA / DataSF | **Active**. 33 corridors (~56 directional cameras). Triggers at ≥ 11 mph over posted limit. |
| `sfmta-redlight` | SFMTA / DataSF | Red-light cameras | DataSF (`data.sf.gov`) "Map of Total Red Light Camera Citations" (Geocoded JSON/CSV/OData) | Daily | Public municipal open data; attribute SFMTA / DataSF | **Active**. Geocoded intersections + travel direction (e.g., Divisadero@Oak, Geary@Gough, Masonic@Fell). |
| `oakdot-ab645-speed` | City of Oakland (OakDOT) | Fixed speed cameras (AB 645), School-zone speed | Official directory page (`oaklandca.gov/resources/speed-safety-cameras-pilot-program`) (HTML table + structured parser) | Daily (change detection) | Public municipal record; attribute City of Oakland / OakDOT | **Active**. 18 corridors (35 directional setups) with cross-streets and posted speed limits. |
| `sanjose-ab645-speed` | City of San José DOT | Fixed speed cameras (AB 645) & Red-light cameras | Official Speed Safety Camera Pilot Program map / ArcGIS FeatureServer (`sanjoseca.gov`) | Daily | Public municipal record; attribute City of San José DOT | **Active / Rolling out**. Up to 33 authorized AB 645 speed systems + legacy red-light intersections. |
| `fremont-pd-redlight` | Fremont Police Department | Red-light cameras | Official intersection list (`fremontpolice.gov`) (HTML structured parser) | Daily | Public municipal record; attribute Fremont PD | **Active**. ~12 documented intersections (Auto Mall Pkwy, Mowry Ave, Decoto Rd, Mission Blvd, etc.). |
| `newark-pd-redlight` | City of Newark | Red-light cameras | Official program page (`newarkca.gov`) | Weekly | Public municipal record; attribute City of Newark | **Active**. ~3 intersections (Mowry@Cedar, Newark@Jarvis, Cherry@Mowry). |
| `millbrae-redlight` | City of Millbrae | Red-light cameras | Official program page (`millbrae.ca.us`) | Weekly | Public municipal record; attribute City of Millbrae | **Active**. Major gateway approaches (Millbrae Ave). |
| `bayarea-decommissioned` | Cities of San Mateo & Menlo Park | Red-light cameras (**Decommissioned**) | Municipal council records (`cityofsanmateo.org`, Menlo Park) | Quarterly audit | Public record | **Decommissioned (2019)**. Explicitly tracked as `removed` to prevent false alerts common in stale competitor databases. |

## 3. Data Freshness Service Objectives (SLOs)
- **Lineage**: 100% of published camera records carry `source_id`, `source_url`, `license_id`, `last_source_check_at`, and `last_verified_at`.
- **Ingestion Reliability**: ≥ 99% scheduled ingestion success rate.
- **Propagation Latency**: Verified additions, relocations, or removals distributed to client release bundles within **24 hours** of detection.
- **Outage Detection**: Source HTTP failures, schema drift, or zero-row anomalies alert administrators within **1 scheduled polling interval**.
- **Lifecycle Safety**: `announced_planned`, `decommissioned`, `removed`, and `disputed` records are **excluded** from active alert triggers in client bundles.
