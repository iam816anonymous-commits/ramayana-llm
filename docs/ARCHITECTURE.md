# System Architecture

## 1. Architectural rule

Separate **language modeling** from **canonical knowledge**.

The model produces language. The knowledge system stores and retrieves source-grounded facts. The answer orchestrator connects them and validates citations. The model is never the source of truth for scripture text or reference numbering.

## 2. Logical components

### A. Source registry
Records each edition and text asset:
- stable source and edition identifiers
- title, editor/translator, language, publication/version metadata
- acquisition location and date
- license/permission status
- allowed use: local processing, training, redistribution, quotation
- checksum and ingestion notes

### B. Ingestion pipeline
Adapters parse source formats into canonical records. Every transformation is versioned. The raw source is immutable; processed records are reproducible outputs.

### C. Tokenizer
A project-trained tokenizer maps permitted text to token IDs. It must support the scripts actually present in the approved corpus. It must be reversible enough for generation and must not modify the canonical stored verse.

### D. Language model
A small decoder-only Transformer is randomly initialized and trained with causal next-token prediction. Its config records dimensions, layer count, heads, context length, vocabulary size, dropout, and seed.

No external pretrained weights are permitted. PyTorch and other ordinary software dependencies are allowed.

### E. Knowledge store
Stores exact canonical records, metadata, aliases, source references, and explicit cross-edition mapping records. Exact lookup must work without loading the model.

### F. Retrieval
First implementation order:
1. exact source reference lookup
2. exact text/metadata filtering
3. lexical search
4. optional graph expansion
5. optional dense/vector retrieval after a relevant evaluation set exists

Do not introduce vector search just because it is fashionable. Demonstrate a retrieval failure that lexical retrieval cannot adequately solve, then compare approaches on the same query set.

### G. Entity and event graph
Entities, events, places, journeys, and relations are structured claims, not free-floating truths. Each claim requires:
- stable ID
- normalized label and aliases
- relation/event type
- source and verse references
- evidence span or explanation
- confidence/review status
- edition scope

Distinguish explicit textual statements from inferred links and later traditions. Keep conflicting claims instead of silently selecting one.

### H. Evidence assembler
Builds a bounded evidence packet. Each item includes record ID, edition, exact verse reference, text snippet, content type, and retrieval reason/score.

The model receives evidence plus the question. It does not receive a prompt that implies unsupported facts.

### I. Answer generator and validator
The model returns a structured draft. A deterministic validator:
- parses the response schema
- checks every cited ID exists in the evidence packet
- checks source/edition/reference consistency
- rejects nonexistent citations
- verifies evidence is not empty
- applies abstention policy

Citation validation alone does not prove semantic entailment. Semantic claim support requires a reviewed evaluation set and should be described as such.

### J. API boundary
FastAPI exposes a stable contract. Android does not import Python modules or internal data structures. The API version is explicit.

## 3. Data flow

```text
Question + app context
    |
    v
Request validation
    |
    v
Source/edition scope resolver
    |
    v
Exact lookup + lexical retrieval + graph evidence
    |
    v
Evidence packet builder
    |
    v
Own randomly initialized and trained model
    |
    v
Structured response parser
    |
    v
Citation/reference validator
    |
    +---- evidence insufficient ----> abstain
    |
    v
Answer + citations + model/index versions
```

## 4. Runtime modes

### Development mode
- Local Windows machine
- Python virtual environment
- local source files and indexes
- small model/checkpoint
- API bound to localhost

### Later server mode
- same versioned API
- model and index versioned independently
- no change to Android contract required

### Later offline Android mode
- export/convert model to a mobile runtime
- package model asset separately
- preserve citation and evidence logic on device where feasible
- benchmark target memory, latency, storage, and quality before release

## 5. Module responsibilities

| Package | Responsibility |
|---|---|
| config | typed config loading and validation |
| data | source manifests, parsers, records, validation, splits |
| tokenizer | training, encode/decode, artifacts |
| model | Transformer modules and initialization |
| training | pretraining, task training, checkpoints |
| evaluation | language-model and grounded-answer metrics |
| knowledge | source store, search, graph, evidence packets |
| inference | request orchestration, decoding, validation, abstention |
| api | HTTP schemas, endpoints, error mapping |

## 6. Versioning

Version independently:
- source edition and source file checksums
- parser and normalization pipeline
- canonical schema
- tokenizer artifact
- model config and weights
- task dataset
- knowledge index
- API contract

A response must identify the model and knowledge-index versions used. A model checkpoint without its tokenizer, data manifest, config, and code revision is not a reproducible artifact.


## 7. Research-informed training and experiment subsystem

Training is organized as explicit stages, not one opaque script:

```
approved records
   -> corpus profile + split manifests
   -> tokenizer experiment
   -> fixed token stream + data fingerprint
   -> random-init model + config
   -> causal pretraining
   -> checkpoint evaluation
   -> reviewed evidence-conditioned task training
   -> grounded QA evaluation
   -> promoted model artifact
```

### Run manifest

Each run should persist:
- run ID, timestamp, git revision, exact command
- model/training config and config hash
- source manifest and split hashes
- tokenizer artifact/version/hash
- fixed data-order seed and model random seed
- PyTorch, Python, OS, hardware, precision
- tokens seen, steps, train/validation metrics, throughput and peak memory
- checkpoint paths/hashes and evaluation report

### Checkpoint lifecycle

Save initialization and configurable early checkpoints, then widen intervals. Retain a rolling set plus manually promoted checkpoints. For resumable training, save optimizer/scheduler state, RNG states, data cursor/order, and model config alongside weights. Evaluate the same development probes at selected checkpoints to observe learning progress.

### Stage boundary

Pretraining teaches next-token distribution over the approved corpus. Task training teaches answer formats and evidence-conditioned behavior. Do not merge these stages into one dataset without a controlled experiment and separate evaluation.

### Local implementation boundary

Initial implementation: ordinary PyTorch, one process, Windows virtual environment, no Docker requirement. OLMo-core/Nanotron/distributed features are references, not dependencies. Add complexity only after profiling proves the local trainer is a bottleneck.
