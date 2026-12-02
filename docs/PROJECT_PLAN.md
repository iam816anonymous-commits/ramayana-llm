# Ramayana LLM — Project Plan

## 1. Product definition

Build a narrow, source-grounded AI system for studying the Ramayana. It consists of a small language model trained from random initialization and a separate knowledge engine that retrieves approved source material.

The intended product behavior is not "the model knows the Ramayana." It is:

1. Identify the user's question and the requested source/edition scope.
2. Retrieve relevant source records and graph facts.
3. Assemble a bounded evidence packet.
4. Generate an answer using the project's own trained model, or a deterministic template when the model is not sufficiently capable.
5. Attach precise edition and verse references.
6. Return "insufficient evidence" when sources do not support the answer.

## 2. Fixed constraints

- No pretrained LLM or pretrained model weights.
- Train model parameters from random initialization.
- Train tokenizer only on approved project text (or use a documented deterministic baseline during early development).
- No unapproved external knowledge in the canonical answer path.
- Preserve the identity and numbering of each source edition.
- Keep source text, translations, commentary, interpretation, and generated explanations as distinct content classes.
- Windows-native workflow; Docker is not required.
- Ramayana Map integration happens through a stable API contract, not direct sharing of internal modules.

## 3. Phase roadmap and exit gates

### Phase 0 — Foundation and source governance

**Objective:** Establish an auditable project before ingesting or training on large data.

Deliverables:
- Repository structure and developer setup.
- Source registry schema.
- Source/license/provenance checklist.
- Record schema with source-local references.
- Data split policy and contamination policy.
- Model experiment log template.
- Architecture and API decision records.

Acceptance gates:
- Every intended source has an owner, edition identity, acquisition URL/location, license/permission status, and redistribution policy.
- No corpus file is committed without rights review.
- A sample record can be traced back to an exact source location.
- Source editions are not silently merged.

### Phase 1 — Data ingestion and quality pipeline

**Objective:** Parse approved sources into clean, traceable records.

Deliverables:
- Parsers for each approved input format.
- Canonical JSONL record format.
- Validation for missing text, duplicate IDs, broken ordering, invalid Kanda/Sarga/verse keys, and encoding corruption.
- Normalization that preserves original text and records every transformation.
- Corpus reports by source, Kanda, Sarga, language, and content type.
- Deterministic train/validation/test manifest generation.

Core data record fields:
- record_id
- source_id
- edition_id
- work_id
- kanda_id / kanda_label
- sarga_id / sarga_label
- verse_id / verse_label
- language
- content_type (moolam, transliteration, translation, commentary, metadata)
- text_original
- text_normalized
- provenance
- rights_status
- parser_version
- checksum

Acceptance gates:
- All records validate against a versioned schema.
- Counts reconcile with the input source inventory; discrepancies are explained.
- No cross-edition numbering collisions.
- Train/validation/test are reproducible and do not leak adjacent overlapping chunks across splits.
- A human can inspect a randomly sampled record and locate its source.

### Phase 2 — Tokenizer research

**Objective:** Build the project's own tokenizer without borrowing pretrained vocabulary or weights.

Experiments:
- Unicode normalization policy for Sanskrit/Devanagari, Telugu, and Latin scripts.
- Compare character/byte-level baseline with a trained subword tokenizer.
- Measure vocabulary size, unknown/byte fallback behavior, fertility (tokens per character/word), reversibility, and per-language coverage.
- Ensure verse punctuation, diacritics, avagraha, danda, numerals, and source markers are handled deliberately.

Acceptance gates:
- Round-trip tests pass for supported scripts.
- No lossy normalization of canonical text.
- Vocabulary and tokenizer configuration are versioned and checksummed.
- Tokenizer is trained only on permitted training corpus content; held-out evaluation data is excluded.

### Phase 3 — Model architecture and baseline

**Objective:** Implement a correct, testable Transformer trained from random initialization.

Start with:
- Decoder-only causal Transformer.
- Token embeddings and positional strategy documented in config.
- Causal self-attention.
- Feed-forward blocks.
- Residual connections and normalization.
- Causal language-model objective.
- Padding/sequence masking where needed.
- Checkpoint save/load and deterministic seed handling.

Experiment sizes:
- Character/byte baseline for debugging.
- Small subword baseline around 5M–15M parameters, subject to hardware measurements.
- Treat 10M–30M as an experimental range, not a requirement.

Acceptance gates:
- Unit tests for tensor shapes, causal masking, loss, gradients, and checkpoint round-trip.
- A test proves future tokens cannot influence earlier-position logits.
- Parameter count and peak memory are reported.
- Model initialization is demonstrably random; no pretrained checkpoint is loaded.
- Tiny synthetic corpus can be overfit deliberately (debugging test).

### Phase 4 — Pretraining experiments

**Objective:** Learn source-specific token sequences and basic language regularities.

Experiments:
- Next-token prediction on carefully constructed training sequences.
- Compare sequence lengths, batch sizes, learning rates, optimizer, warmup, and regularization.
- Track train and validation loss, token throughput, hardware, wall-clock time, and checkpoint hashes.
- Keep a small reproducible baseline before changing multiple variables.

Critical limitation:
A corpus of tens of thousands of verses is small for training a useful general language model from scratch. Repeated epochs can overfit and produce fluent-looking but poorly grounded outputs. Pretraining does not itself establish reliable factual recall or reasoning.

Acceptance gates:
- Validation loss improves over a documented baseline.
- No train/test leakage.
- Checkpoints include exact data-manifest and tokenizer hashes.
- Samples are inspected for memorization and malformed script behavior.
- Model is not promoted to answering user questions solely because training loss fell.

### Phase 5 — Scripture knowledge engine

**Objective:** Make source evidence accessible independent of model memory.

Components:
- Exact verse/reference resolver.
- Edition-aware corpus store.
- Lexical search (baseline).
- Optional vector index after evaluation.
- Entity registry and alias handling.
- Relationship/event records with source citations.
- Evidence packet builder with per-record provenance.
- Cross-edition mapping as explicit reviewed links, never implicit joins.

Acceptance gates:
- Exact Kanda/Sarga/verse retrieval is deterministic.
- Search results expose edition and source references.
- Conflicting source records remain visible as conflicts.
- Entity/event graph facts require evidence links.
- Retrieval quality is measured on a hand-reviewed query set.

### Phase 6 — Task-specific supervised training

**Objective:** Teach the own model bounded response formats and evidence-conditioned answering.

Training examples should be generated from approved source records and reviewed:
- verse explanation grounded in a supplied verse
- character/place identification from explicit evidence
- comparison of two supplied passages
- timeline/event summary from cited records
- structured answer with citation fields
- insufficient-evidence / conflicting-evidence response

Do not create synthetic answers that introduce facts absent from the evidence. Keep the evidence packet in the input at inference time.

Acceptance gates:
- Every training example includes source IDs and references.
- Human-reviewed gold set exists.
- Answer generation is tested with missing, irrelevant, and contradictory evidence.
- The model cannot pass evaluation by copying memorized answers without using supplied evidence.

### Phase 7 — Answer orchestration and abstention

**Objective:** Make the end-to-end system reliable and inspectable.

Pipeline:
1. Parse question and optional app context.
2. Apply allowed-source and edition filters.
3. Retrieve candidate records and graph evidence.
4. Rerank with deterministic criteria initially.
5. Build a size-bounded evidence packet.
6. Ask the own model to produce a structured draft.
7. Validate cited references against retrieved records.
8. Reject unsupported citations and unsupported claims where detectable.
9. Return answer, citations, confidence signals, and abstention status.

Confidence must not be a fabricated single probability. Report measurable signals such as retrieval score, evidence coverage, source agreement, and validation outcomes.

Acceptance gates:
- Unsupported questions abstain.
- Every citation resolves to a retrieved source record.
- No fabricated verse numbers.
- Contradictions are disclosed.
- Output schema validates.

### Phase 8 — API and local application

**Objective:** Expose capabilities without binding the engine to Android internals.

Initial endpoints:
- GET /v1/health
- GET /v1/sources
- GET /v1/verses/{source_id}/{kanda}/{sarga}/{verse}
- POST /v1/search
- POST /v1/answer
- POST /v1/explain-verse

Acceptance gates:
- OpenAPI schema is checked into docs or generated in CI.
- Requests/responses are versioned.
- API has timeouts, input limits, and structured errors.
- Integration tests use a tiny synthetic fixture corpus.
- No model weights are needed to run health and exact retrieval tests.

### Phase 9 — Ramayana Map integration

**Objective:** Connect the Android app through a stable interface.

The app should send:
- user question
- active source/edition ID
- active verse reference, if any
- language preference
- optional selected character/place context

The API returns:
- answer text
- answer language
- citations (source, edition, Kanda, Sarga, verse)
- evidence snippets
- abstention state/reason
- model version
- knowledge-index version

Integration requirements:
- The reader's currently selected verse can be passed as context, not silently treated as the answer.
- The app can open a cited verse directly.
- Network failure leaves scripture reading and map features usable.
- Do not upload private reading history by default.
- Offline AI is a later deployment track, not a prerequisite for the first integration.

### Phase 10 — Optimization and offline deployment

Only after quality gates pass:
- profile inference latency and peak RAM
- test quantization methods
- export a mobile runtime artifact
- compare quantized quality against server/reference output
- package downloadable model assets separately from the APK
- implement model/version compatibility checks and resumable downloads
- verify offline citations and exact lookup

Acceptance gates:
- measured RAM, storage, latency, and answer quality are documented on target devices.
- model artifacts are signed or checksummed.
- app handles interrupted/corrupt downloads.
- the model is not advertised as offline-capable until tested on actual devices.

## 4. Milestone sequence

| Milestone | Scope | Must be true before proceeding |
|---|---|---|
| M0 | Foundation | governance + schemas + setup |
| M1 | Data | reproducible, validated corpus |
| M2 | Tokenizer | reversible, language-aware tokenizer |
| M3 | Model | tested random-init Transformer |
| M4 | Pretraining | measured baseline without leakage |
| M5 | Knowledge | exact and lexical retrieval |
| M6 | Task behavior | grounded QA training set |
| M7 | Answer engine | citations + abstention |
| M8 | API | stable, tested contract |
| M9 | App integration | Android client + graceful failure |
| M10 | Offline | measured mobile deployment |

## 5. What not to do

- Do not start by building a chat UI.
- Do not train before resolving corpus rights, edition identity, and data quality.
- Do not start with a 100M+ parameter model.
- Do not use random chunk splitting that leaks adjacent verses into test data.
- Do not assume embeddings are needed before lexical/exact retrieval is evaluated.
- Do not let the LLM invent entities, events, routes, locations, or verse references.
- Do not combine Valmiki Ramayana editions as if they were one canonical numbering system.
- Do not claim "trained from scratch" if any pretrained weights are loaded.
- Do not publish benchmark numbers without a reproducible test set and hardware details.

## 6. Current status

All phases are planned. The repository scaffold is not proof that data ingestion, model implementation, training, or integration is complete. Update this section only when deliverables are implemented and acceptance gates have been run.


## 7. Research-informed training strategy (added 2026-12-02)

The open-model study is documented in [RESEARCH_REFERENCE_MODELS.md](RESEARCH_REFERENCE_MODELS.md). The operational experiment protocol is [EXPERIMENT_DESIGN.md](EXPERIMENT_DESIGN.md).

### Method choices

- **OLMo-core-inspired:** explicit configs, modular trainer, checkpoint/resume, logging and callbacks; no cluster infrastructure initially.
- **Pythia-inspired:** fixed data order, reproducible seeds, initialization/early checkpoints, evaluation across training.
- **SmolLM-inspired:** source-aware data reports, staged pretraining/task training, controlled data-mixture ablations.
- **TinyStories-inspired:** narrow-domain proof-of-pipeline experiment; no inference that tiny models will perform robust scripture reasoning.

### Updated milestone order

1. Finish source/rights inventory and corpus profile.
2. Build a reviewed, locked benchmark before model scaling.
3. Build tokenizer comparisons and choose from measured script coverage/token fertility.
4. Implement and test tiny random-init Transformer.
5. Run a short, reproducible pretraining smoke test using the config templates.
6. Profile and select the first real baseline size from measured corpus/hardware.
7. Pretrain with fixed token stream and checkpoint evaluations.
8. Train on reviewed, evidence-conditioned task examples.
9. Compare learned answer generation with exact/lexical retrieval and deterministic answer baselines.
10. Enable controlled continual update only after old/new benchmark regression checks.

### Explicit scale rule

The existing 5M–15M and approximately 10M figures are exploratory ranges only. They are not approved production model sizes. Final architecture, context, token budget, batch size, and training duration remain **TBD after corpus and hardware measurement**.

### Experiment artifacts

Every run must include config, git SHA, source-manifest hash, tokenizer hash, data-order seed, random seed, environment/hardware, command, training curves, checkpoint metadata, benchmark report, and failure notes. A checkpoint without these artifacts is not reproducible.

### Continuous learning policy

Do not update weights from a live user conversation. New source material must be rights-reviewed, parsed, validated, represented in the knowledge store, converted into reviewed training examples, trained with replay, and evaluated against locked previous knowledge before a new version is promoted.
