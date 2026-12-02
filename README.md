# Ramayana LLM

A research and engineering project to build a compact, Ramayana-specific language model **from random initialization**, with a source-grounded knowledge system and a future integration path for the Ramayana Map Android application.

> **Core constraint:** No pretrained foundation-model weights. The tokenizer, model parameters, training pipeline, checkpoints, evaluation suite, and inference stack are developed for this project. Third-party software libraries may be used; they are not pretrained AI models.

## Project goals

- Train a small decoder-only Transformer from randomly initialized parameters.
- Build a reproducible tokenizer and dataset pipeline from explicitly approved Ramayana source editions.
- Preserve edition identity, Kanda/Sarga/verse numbering, original text, translations, and provenance.
- Answer narrow scripture questions using retrieval-backed evidence rather than expecting a small model to memorize the entire corpus.
- Abstain when available evidence does not support an answer.
- Provide deterministic, inspectable outputs with verse-level citations.
- Expose a versioned API for eventual Ramayana Map integration.
- Keep research, data preparation, and inference possible on Windows without requiring Docker.

## Non-goals

- Recreating GPT-scale general intelligence.
- Claiming historical or theological certainty where sources disagree.
- Mixing editions or silently harmonizing their numbering.
- Training on scraped, unapproved, or provenance-free text.
- Treating generated model text as scripture.
- Requiring a cloud service for the eventual offline reading experience.

## Architecture at a glance

```text
Approved source editions
        |
        v
Source registry + license/provenance manifest
        |
        v
Parsing -> normalization -> validation -> canonical records
        |                                  |
        v                                  v
Language-model corpus                 Knowledge corpus
        |                                  |
        v                                  v
Tokenizer -> Transformer           Exact/lexical retrieval
        |                           + semantic retrieval (later)
        v                           + entity/event graph
Pretraining + task training                |
        |                                  |
        +---------------+------------------+
                        v
                Evidence assembler
                        |
                Answering / abstention
                        |
                 Versioned API
                        |
                 Ramayana Map app
```

The model and knowledge engine are separate components. A small model trained on a limited corpus should not be expected to retain every fact. Retrieval is the authoritative path to source evidence; the model is a controlled language-generation component.

## Repository map

See [docs/PROJECT_PLAN.md](docs/PROJECT_PLAN.md) for the complete roadmap and [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for component boundaries.

```text
ramayana-llm/
├── README.md
├── LICENSE
├── pyproject.toml
├── .gitignore
├── .env.example
├── configs/
│   ├── model/
│   ├── training/
│   └── data/
├── docs/
│   ├── PROJECT_PLAN.md
│   ├── ARCHITECTURE.md
│   ├── DATA_GOVERNANCE.md
│   ├── MODEL_CARD.md
│   ├── EVALUATION_PLAN.md
│   ├── API_CONTRACT.md
│   └── DECISIONS.md
├── data/
│   ├── README.md
│   ├── manifests/
│   ├── raw/                 # ignored; never commit source dumps by default
│   ├── interim/             # ignored generated files
│   ├── processed/           # ignored generated files
│   └── fixtures/            # tiny synthetic test fixtures only
├── scripts/
│   ├── validate_environment.py
│   └── inspect_dataset.py
├── src/ramayana_ai/
│   ├── __init__.py
│   ├── config/
│   ├── data/
│   ├── tokenizer/
│   ├── model/
│   ├── training/
│   ├── evaluation/
│   ├── knowledge/
│   ├── inference/
│   └── api/
├── tests/
│   ├── unit/
│   ├── integration/
│   └── fixtures/
├── experiments/
│   └── README.md
├── checkpoints/             # ignored; model weights are not source code
└── .github/workflows/
    └── ci.yml
```

## Development principles

1. **Source fidelity:** every scripture record has a source ID and stable source-local reference.
2. **No silent merging:** editions remain distinct; cross-edition links are explicit mappings.
3. **Reproducibility:** configs, seeds, code revision, data-manifest hash, tokenizer version, and checkpoint metadata travel with every run.
4. **Leakage control:** evaluation questions and answer targets are split by narrative unit/source grouping, not random overlapping chunks.
5. **Evidence first:** exact verse lookup and retrieval happen before answer generation.
6. **Abstention is a feature:** unsupported questions should return a clear insufficient-evidence result.
7. **Small experiments first:** establish data quality and baselines before increasing model size.
8. **No fabricated metrics:** report measured results only, with the evaluation set and command recorded.
9. **Windows-first developer experience:** use Python virtual environments and documented PowerShell commands; Docker is not required.
10. **Privacy and safety:** never commit API keys, private user data, raw copyrighted dumps, or large model weights.

## Initial technical direction

- Language: Python 3.11 or 3.12 initially; pin and test the selected version before expanding support.
- ML framework: PyTorch.
- First model: decoder-only Transformer, randomly initialized.
- Initial model scale: configurable small baseline, approximately 10M parameters; do not lock the project to a larger model until hardware and corpus measurements justify it.
- Tokenizer: train from approved corpus only; compare a compact subword tokenizer against a character/byte baseline.
- Initial context length: configurable, begin conservatively (e.g. 512 tokens).
- Retrieval: exact reference lookup first; lexical retrieval next; vector retrieval only after a meaningful evaluation set exists.
- API: FastAPI, versioned under `/v1`.
- Persistence: portable files for experiments; choose production storage only after corpus size and query patterns are measured.

These are starting hypotheses, not measured performance claims. See the project plan for gates before each expansion.

## Quick start

Use PowerShell on Windows:

```powershell
py -3.12 -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install --upgrade pip
pip install -e ".[dev]"
python scripts/validate_environment.py
pytest
```

The project scaffold intentionally does not download model weights or source corpora. Dataset ingestion and training are added only after the source registry and data contract are validated.

## Data policy

Do not commit full source texts until their licenses and redistribution permissions have been checked. Keep source manifests, checksums, acquisition notes, parser versions, and permitted local paths. See [DATA_GOVERNANCE.md](docs/DATA_GOVERNANCE.md).

## Status

**Phase 0 — project foundation.** This repository currently contains the planning and engineering scaffold. No model has been trained, no corpus has been ingested, and no capability or accuracy claim is made yet.

## License

The repository's software license does not grant rights to third-party scripture editions or translations. See [LICENSE](LICENSE) and the data governance policy.


## Research and training plan

The open-model study and reusable methods are documented in:
- [Research reference models](docs/RESEARCH_REFERENCE_MODELS.md) — OLMo-core, Pythia, SmolLM, TinyStories; what to borrow and what not to copy.
- [Experiment design](docs/EXPERIMENT_DESIGN.md) — corpus stages, controlled training, checkpoint policy, ablations, promotion gates.
- [Updated project plan](docs/PROJECT_PLAN.md) — phase and milestone roadmap.

Starter configs are in `configs/model/` and `configs/training/`. They are **smoke-test placeholders**, not tuned recipes. Final model scale and training hyperparameters remain undecided until the approved corpus and hardware are measured.

The training strategy is: **random initialization → reproducible causal pretraining → reviewed evidence-conditioned task training → benchmarked release → gated continual updates**. User conversations do not directly update model weights.


## Dataset selection

The selected source repositories and duplicate/rights policy are documented in [Dataset Selection](docs/DATASET_SELECTION.md) and tracked in [source_registry.json](data/manifests/source_registry.json). To clone source files for local inspection (not training approval):

```powershell
python scripts/fetch_sources.py
python scripts/inspect_dataset.py
```

The source acquisition step does not start training. Do not train or redistribute text until its source-level rights status is approved.