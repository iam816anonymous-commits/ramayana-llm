# Model Card — Ramayana LLM

## Status

**Planned / not yet trained.**

There is currently no released checkpoint and no measured capability claim associated with this repository.

## Intended use

A narrowly scoped research assistant for navigating and explaining approved Ramayana source material with verse-level evidence. The intended system combines a project-trained small language model with deterministic retrieval and citation validation.

## Out-of-scope use

- General-purpose assistant tasks
- Medical, legal, financial, or safety-critical advice
- Claims of historical proof or theological authority
- Replacing primary-text study or scholarly judgment
- Answering from sources that have not been approved for this project

## Training approach

- Decoder-only Transformer.
- Random initialization.
- Tokenizer trained by this project on approved corpus data.
- Causal next-token pretraining.
- Later evidence-conditioned task training using reviewed examples.
- No pretrained foundation-model weights.

## Data

To be completed before the first training run:
- exact source editions
- rights and license status
- languages/scripts and record counts
- normalization details
- train/validation/test split methodology
- deduplication and contamination analysis
- source-manifest hashes

## Evaluation

To be measured:
- token-level validation loss/perplexity
- script and tokenizer round-trip integrity
- exact-reference retrieval accuracy
- retrieval precision/recall on a reviewed query set
- answer citation validity
- evidence-supported claim rate on human-reviewed questions
- abstention precision/recall for unsupported questions
- latency, RAM and storage on declared hardware

## Known limitations

A small model trained from scratch on a corpus of limited size is likely to have weak general language competence and poor memorization/reasoning reliability. Fluent text is not evidence of factual correctness. Retrieval and source validation are mandatory parts of the design.

## Ethical and cultural considerations

The Ramayana exists in multiple textual traditions, recensions, translations, and interpretive traditions. This project must clearly identify which edition supports a statement and must not present one source as the only tradition. Disputed or inferred claims must be labeled.

## Update policy

Update this card whenever a model checkpoint is released or when training data, architecture, intended use, evaluation, or known limitations materially change.

## Research-informed development policy

The training process follows the method-level lessons recorded in [Research Reference Models](RESEARCH_REFERENCE_MODELS.md) and [Experiment Design](EXPERIMENT_DESIGN.md): explicit configuration, reproducible data order, selected checkpoint evaluation, data-centric ablations, and distinct pretraining/task-training stages.

New source material is not learned through automatic online updates. It enters through source approval, validation, reviewed task-data creation, training with replay, and regression evaluation. Prior model versions remain available for rollback.

All initial configuration values are smoke-test placeholders. Model size and training duration are not finalized until corpus and hardware profiling are complete.
