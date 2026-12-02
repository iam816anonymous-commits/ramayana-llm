# Evaluation Plan

## 1. Evaluation principles

- Separate language modeling quality from factual answer quality.
- A lower training loss does not prove Ramayana understanding.
- Use locked test manifests.
- Report dataset version, code revision, tokenizer, model config, checkpoint, hardware, and exact command for every result.
- Do not claim semantic support based only on citation existence.

## 2. Test suites

### A. Data integrity
- schema-valid record percentage
- duplicate record IDs
- duplicate text with source distinction retained
- broken reference keys
- missing provenance
- normalization changes and round-trip checks
- source count reconciliation

### B. Tokenizer
- encode/decode round trip by language/script
- unknown/fallback rate
- average tokens per character and word
- handling of danda, punctuation, diacritics, avagraha, numerals
- coverage by source and content type

### C. Model implementation
- output tensor shapes
- causal mask correctness
- future-token leakage test
- loss matches a small hand-computed fixture
- backward pass finite
- checkpoint save/load equivalence
- random initialization reproducibility
- tiny synthetic overfit test

### D. Pretraining
- train and validation loss curves
- validation perplexity where meaningful
- tokens/sec and peak RAM/VRAM
- overfit gap
- sample quality by script and source
- duplicate/memorization analysis

### E. Retrieval
Create a reviewed query set covering:
- exact verse reference lookup
- phrase/term search
- character aliases
- place aliases
- event/relationship questions
- cross-edition questions
- ambiguous references
- questions with no supporting evidence

Measure recall@k, precision@k, MRR, and exact-reference resolution accuracy. Record the human relevance judgment for each retrieved record.

### F. Grounded QA
For each question, reviewers record:
- acceptable answer facts
- mandatory citations
- supporting source records
- contradictions/ambiguity
- whether the correct response is abstention

Measure:
- citation validity
- claim-level support rate
- unsupported-claim rate
- answer completeness
- abstention precision and recall
- edition attribution accuracy
- contradictory-evidence disclosure

### G. Robustness
- prompt injection in retrieved text
- irrelevant evidence
- missing evidence
- contradictory sources
- malformed reference
- unsupported language request
- excessively long input
- user attempts to induce invented verses
- cross-edition numbering collision

## 3. Baselines

Before using the Transformer for answers, evaluate:
1. exact lookup
2. lexical retrieval + extractive answer
3. retrieval + deterministic answer templates

The learned model must improve a relevant measured outcome without increasing unsupported claims. If it does not, keep deterministic answering as the production default.

## 4. Test set governance

- Build a question set manually from approved sources.
- Split by Kanda/Sarga or narrative unit to reduce leakage.
- Keep the locked test file outside routine training generation.
- Version the annotation guide and reviewer decisions.
- Preserve disagreements rather than forcing a false single answer.

## 5. Release gate

No model checkpoint should be described as ready for Ramayana Map until:
- all model correctness tests pass
- data and source manifest are reproducible
- locked retrieval and QA evaluation reports exist
- citation validation passes
- unsupported-question behavior is tested
- resource usage is benchmarked on intended deployment hardware
