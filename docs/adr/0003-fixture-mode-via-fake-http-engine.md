---
status: accepted
---

# Fixture mode runs the real OpenSea adapter on a fake HTTP engine

End-to-end, screenshot and adapter tests need deterministic data, but the app has only one vendor (ADR-0001). Fixture mode is therefore not a second vendor: it runs the real OpenSea adapter on a Ktor engine that serves recorded OpenSea responses for the three sample wallets plus hand-made edge cases. A launch argument (`--vendor=fixture`) selects it, so one binary serves both manual use and Maestro.

## Consequences

- Fixtures are real OpenSea JSON, recorded by `scripts/record-fixtures.sh` with the API key stripped, and committed. They ship as compose resources (a few hundred KB).
- The mapping code under test in fixture mode is the production mapping code.
- A missing `opensea.apiKey` fails the app build tasks only; library modules and their tests build without it.
