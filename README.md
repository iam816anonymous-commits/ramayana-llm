# Ramayana AI (Android)

An Android (Kotlin + Jetpack Compose) rewrite of **Ramayana LLM** — a source-grounded Ramayana corpus workbench, exact verse lookup tool, lexical retrieval engine, and citation-validated Q&A client with strict abstention.

> **Core constraint:** No pretrained foundation-model weights are bundled or invoked. Retrieval is authoritative, editions remain strictly separated, and unsupported questions explicitly abstain.

## Features

- **Workbench (Grounded Q&A, Exact Lookup & Lexical Search):**
  - Source/edition scope filters (`venkatreddy_ramayana_book`, `ashutosh_valmiki_dataset`, and blocked audit-only `vishvasa_ramayanam`).
  - Optional active reader verse context (explicitly opt-in, never silently treated as evidence).
  - Citation-validated deterministic answering with `EVIDENCE_INSUFFICIENT` / `SOURCE_NOT_ALLOWED` abstention and verbatim quoted citations.
  - Exact Kanda / Sarga / Verse reference resolver (`GET /v1/verses/{source_id}/{kanda}/{sarga}/{verse}` contract).
- **Corpus Builder & Dataset Inspector:**
  - Kotlin port of the corpus ingestion pipeline: Unicode NFC normalization, whitespace collapsing, Devanagari/ASCII `॥k-s-v॥` coordinate parsing, SHA-256 checksums, duplicate provenance retention, and deterministic Kanda/Sarga train/validation splitting.
  - Supports rebuilding the bundled synthetic fixture corpus (`fixture-v1`) or importing local Venkatreddy-schema JSON files via Android's zero-permission Document Picker (`OpenDocument`), persisted locally with Room.
- **Source Registry & Governance:**
  - Inspects `source_registry.json` entries, reported verse counts, deduplication groups, rights/license statuses, and excluded derivative warnings (`lakshaykumar-smartdata/Valmiki_Ramayan_Dataset`).
- **Model Lab & API Contract:**
  - Interactive parameter & memory estimator for `configs/model/tiny-baseline.yaml` (`ramayana_tiny_baseline`, `pretrained_weights: null`).
  - Training smoke specs (`pretrain-smoke.yaml`, `task-training.yaml`), M0–M10 roadmap, ADR-001..ADR-010, and an optional `/v1/health` server probe configured via `.env` (`RAMAYANA_API_HOST`, `RAMAYANA_API_PORT`).

## Building

```bash
gradle assembleDebug
gradle :app:testDebugUnitTest
```

## License

See [LICENSE](LICENSE). The repository software license does not grant rights to third-party scripture editions or translations.