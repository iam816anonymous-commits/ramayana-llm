# Architecture Decision Records

## ADR-001: Train the language model from random initialization

**Status:** Accepted

**Decision:** Build a small decoder-only Transformer with randomly initialized weights. Do not load pretrained foundation-model weights.

**Reason:** The project goal is to own the model architecture and learned parameters for this narrow application.

**Consequences:** Training data quantity and quality, compute, tokenizer design, and evaluation become critical risks. The model is expected to be limited; retrieval remains essential.

## ADR-002: Separate model from knowledge engine

**Status:** Accepted

**Decision:** Keep the Transformer, source corpus, retrieval, graph, evidence assembly, and API as distinct modules.

**Reason:** A small trained model cannot be relied on to memorize every source fact. Exact scripture retrieval must work independently of model generation.

**Consequences:** More explicit interfaces and data contracts, but improved testability, provenance, and replacement of individual components.

## ADR-003: Source editions retain independent identities

**Status:** Accepted

**Decision:** Every source record is edition-qualified. Cross-edition mappings are explicit records.

**Reason:** Recensions and editions can have different verse counts, arrangement, and readings.

**Consequences:** Queries and citations must specify source/edition; data ingestion cannot collapse records by Kanda/Sarga/verse alone.

## ADR-004: Windows-native development; Docker not required

**Status:** Accepted

**Decision:** Document a Python virtual environment workflow and local inference setup. Docker is optional, not required.

**Reason:** The project's developer environment is Windows-first and should avoid avoidable container setup friction.

**Consequences:** CI must still run in a clean Linux environment, but local scripts must remain portable.

## ADR-005: Retrieval before answer generation

**Status:** Accepted

**Decision:** The answer pipeline retrieves evidence first. The model sees a bounded evidence packet and cannot invent citation IDs.

**Reason:** Grounding and traceability are more important than free-form fluency.

**Consequences:** Build and evaluate retrieval baselines before enabling model-generated answers.

## ADR-006: Small baseline before scale

**Status:** Accepted

**Decision:** Begin with a tiny correct model and scale only after data, tokenizer, memory use, and learning curves are measured.

**Reason:** Model scale cannot compensate for small or poorly curated data and limited compute.

**Consequences:** Early outputs may be weak. This is intentional; the first goal is a reproducible training system, not a demo that overclaims capability.


## ADR-007: Borrow methods from open research models, not their weights

**Status:** Accepted

**Decision:** Use OLMo-core for training-system design, Pythia for controlled learning/checkpoint experiments, SmolLM for data-centric staged training, and TinyStories for narrow-domain proof-of-pipeline experiments. Do not import their pretrained weights or tokenizer artifacts.

**Reason:** These projects expose complementary methods; none is a direct recipe for a small scripture-only model.

**Consequences:** Our first implementation remains a simple single-process PyTorch system. Cluster/distributed infrastructure is deferred until measured bottlenecks justify it.

## ADR-008: Benchmark before scale

**Status:** Accepted

**Decision:** Build a reviewed Ramayana benchmark and profile the approved corpus/hardware before choosing final model size, context length, token budget, batch size, or training duration.

**Reason:** Small corpus size and unknown compute make early scale choices speculative.

**Consequences:** Initial YAML values are explicitly smoke-test placeholders. No parameter-count target is a commitment until measurements exist.

## ADR-009: Separate pretraining from task training

**Status:** Accepted

**Decision:** Run causal next-token pretraining first, then a distinct evidence-conditioned task-training stage using reviewed Ramayana QA/explanation examples.

**Reason:** Text continuation and reliable question answering are different objectives.

**Consequences:** Keep datasets, configs, checkpoints, and evaluation results stage-specific. Compare against retrieval-only and deterministic baselines.

## ADR-010: Continual learning is a gated release, not online weight mutation

**Status:** Accepted

**Decision:** New approved source material is incorporated through a versioned training/review/release cycle with replay and regression evaluation. User chats and feedback do not directly update weights.

**Reason:** Uncontrolled online updates can introduce unsupported claims and cause catastrophic forgetting.

**Consequences:** Maintain prior checkpoints, corpus/index versions, and a rollback path.
