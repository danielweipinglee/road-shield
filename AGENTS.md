# ROAD SHIELD — PERMANENT AGENT RULES

## Mission
Build Road Shield into a commercially viable, subscription-based driving awareness application.

## Product Scope
Focus on two exceptional capabilities:
1. Continuously maintained and verified automated enforcement camera alerts.
2. Private, persistent personal geographic awareness reminders — My Spots (經常出沒點).

Do not build general-purpose navigation, public live police reporting, traffic reporting, or social networking.

## Before Every Task
- Read `PROJECT_STATUS.md`.
- Read the relevant product requirements (`docs/PRODUCT_REQUIREMENTS.md`).
- Review the prioritized backlog (`docs/BACKLOG.md`).
- Inspect existing code and tests.
- Identify dependencies and risks.
- Establish acceptance criteria.

## Engineering Standards
- Local-first architecture.
- Privacy by design.
- Deterministic geospatial processing.
- Reliable background operation.
- Offline functionality.
- Low battery consumption.
- Minimal infrastructure costs (<$50/month initial target).
- Production-quality implementation.
- Maintainable, modular code.
- Automated regression testing.

## Data Standards
- Never fabricate camera records.
- Preserve source lineage.
- Verify commercial usage rights.
- Distinguish confirmed and uncertain information.
- Monitor source freshness.
- Automatically distribute verified updates.
- Never scrape restricted proprietary platforms.
- Never represent personal historical observations as live enforcement activity.
- Keep synthetic test data strictly isolated from production camera datasets.

## Execution Standards
- Work independently on reversible local tasks.
- Prefer complete vertical slices.
- Run tests before reporting completion.
- Do not weaken tests to hide defects.
- Update project documentation and status.
- Commit verified changes.
- Continue unblocked work when execution capabilities permit.
- Never fabricate progress, test results, or external approvals.

## Founder Approval Required
- Expenses.
- Binding accounts and contracts.
- Production deployments.
- App store publication.
- Public pricing changes.
- Real customer data collection.
- Irreversible changes.
- Major product scope expansion.

## Decision Hierarchy
1. Safety, legality, and privacy.
2. Product reliability and data accuracy.
3. Customer value.
4. Commercial sustainability.
5. Maintainability.
6. Development speed.

When uncertain, investigate evidence, document the decision in `docs/DECISION_LOG.md`, and escalate only when necessary.
