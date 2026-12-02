# Open-Model Research Notes for Ramayana LLM

**Purpose:** record what we studied, what is reusable, and what is not transferable. This is a methods reference, not a proposal to import pretrained weights.

## Decision summary

Use a small, project-owned training pipeline informed by:
- **OLMo-core:** configuration-driven training, reusable trainer components, explicit run configuration, checkpoint/resume discipline.
- **Pythia:** fixed data order for controlled experiments, frequent early checkpoints, and evaluation of learning across checkpoints.
- **SmolLM:** data curation, explicit pretraining/fine-tuning/evaluation stages, public configs and data-pipeline code, measured ablations.
- **TinyStories:** narrow-domain proof-of-concept experiments and the importance of matching a small model to a carefully constructed task/data distribution.

No pretrained weights, tokenizer vocabularies, or outside factual corpus are to be imported into the Ramayana model. Source code and engineering patterns may be studied subject to their licenses; this project's implementation should remain understandable and appropriately licensed.

## 1. OLMo-core — training-system reference

Repository: https://github.com/allenai/OLMo-core

Official README: https://github.com/allenai/OLMo-core/blob/main/README.md

Official training scripts guide: https://github.com/allenai/OLMo-core/blob/main/src/scripts/official/README.md

### Observed methods

OLMo-core provides reusable model/training building blocks and official scripts whose configuration can be overridden from the command line. Its public docs describe checkpoint-based continuation and training scripts intended for large multi-GPU environments.

### Adapt for this project

- Keep model and training hyperparameters in versioned config files.
- Make each run reconstructible from config + code revision + dataset manifest + tokenizer hash + seed.
- Separate training loop, optimizer, scheduler, logging, checkpointing, and evaluation hooks.
- Support resume from our own checkpoint with optimizer/scheduler state when available.
- Provide a dry-run/config-print command before expensive training.

### Do not adopt yet

- Distributed, cluster, Beaker, multi-node, specialized accelerator, or fused-kernel infrastructure.
- Their production-scale official training recipes.
- Their model weights or tokenizer.

### Ramayana implementation

Start with ordinary PyTorch and a single-process Windows-compatible trainer. Design clean interfaces so a later accelerator/distributed backend can be added without rewriting data or evaluation.

## 2. Pythia — controlled-learning reference

Repository: https://github.com/EleutherAI/pythia

Paper: https://arxiv.org/abs/2304.01373

### Observed methods

Pythia was designed to study learning dynamics. Its models used the same data in the same order; the project released many checkpoints during training and documented data/configuration for reproducibility. The corpus and compute scale were enormous compared with this project, so the transferable part is experimental control, not token volume.

### Adapt for this project

- Freeze and hash a training-token stream for each experiment.
- Save an initialization checkpoint and early checkpoints at fixed token counts.
- Run the same baseline config with a fixed seed before doing ablations.
- Evaluate the same fixed benchmark at selected checkpoints.
- Compare experiments by changing one factor at a time.
- Store the exact command, config, source-manifest hash, tokenizer hash, environment, and checkpoint checksum.

### Important caution

Checkpoint frequency should be practical for our hardware and storage. We do not need 154 checkpoints for every run. Save early checkpoints densely enough to observe learning, then use wider intervals. Keep only a configurable number of local checkpoints and mark promoted checkpoints separately.

## 3. SmolLM — data and staged-training reference

Repository: https://github.com/huggingface/smollm

Text training docs: https://github.com/huggingface/smollm/tree/main/text

### Observed methods

The repository exposes pretraining, fine-tuning/post-training, evaluation, and data-curation resources, including configurations and pipelines. SmolLM2/3 training scale is far beyond our corpus and local compute.

### Adapt for this project

- Treat data curation and data mixture as explicit experiments.
- Report corpus composition by source, edition, language, content type, and duplicate group.
- Separate base language-model pretraining from Ramayana QA/task training.
- Use ablations to test whether adding translations, commentary, structured QA, or a language/script changes outcomes.
- Keep validation/test examples out of tokenizer fitting and training-data generation.

### Do not adopt blindly

- Massive token counts, broad web mixtures, multilingual coverage claims, long-context settings, or distributed Nanotron infrastructure.
- Assume a recipe tuned on trillions of general-purpose tokens will work on a small scripture corpus.

## 4. TinyStories — narrow-domain experiment reference

Repository: https://github.com/roneneldan/TinyStories

Paper: https://arxiv.org/abs/2305.07759

### Observed methods

TinyStories studies small language models on a constrained story domain and shows that carefully designed narrow data can support coherent generation. Its synthetic story dataset was generated with larger models; its results do not demonstrate robust reasoning or factual scripture QA.

### Adapt for this project

- Make a small, self-contained proof-of-pipeline dataset before full corpus training.
- Test whether the model can overfit a tiny fixture (implementation correctness) and then generalize to held-out narrative units (actual evaluation).
- Use task-specific examples, but ground and review them against approved Ramayana sources.
- Treat fluent generation as a weak qualitative signal, never as evidence of factual understanding.

### Do not adopt

- Unreviewed synthetic QA or story data as factual scripture.
- TinyStories capability claims as a prediction of Ramayana model performance.

## 5. Synthesis: our design

| Research source | Reusable principle | Ramayana implementation |
|---|---|---|
| OLMo-core | Explicit, configurable training system | YAML configs, run manifest, resume/checkpoint hooks |
| Pythia | Controlled learning dynamics | fixed token order, checkpoint evaluations, reproducible ablations |
| SmolLM | Data quality and staged training | source-aware data reports, pretrain then task-train |
| TinyStories | Narrow-domain proof of concept | tiny corpus experiment plus held-out narrative QA |

## 6. Reference-reading checklist

When the project changes substantially, revisit the official repositories and verify current implementation details before copying code:
- OLMo-core trainer/config/checkpoint interfaces
- Pythia checkpoint schedule and reproducibility docs
- SmolLM data curation and training configs
- TinyStories paper's dataset construction and stated task scope

This document records method-level conclusions. It is not a claim that the repositories' complete codebases have been ported or executed here.
