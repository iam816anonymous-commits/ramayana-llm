# Ramayana LLM — Experiment Design and Training Strategy

**Status:** design proposal; no model has been trained yet.

## 1. Objective

Train a Ramayana-specialized decoder-only language model from random initialization. It should learn approved Ramayana text and task behavior, then answer within that domain. The system's verified factual record remains the edition-aware knowledge store; the model must not be trusted to reproduce exact verses or references from weights alone.

## 2. Experiment-first rule

Do not choose a final parameter count, token budget, context length, batch size, or training duration until we have:
1. a rights-cleared corpus inventory,
2. measured token counts for each tokenizer candidate,
3. a fixed held-out benchmark,
4. a hardware profile and short throughput/memory test.

All numeric values in starter configs are placeholders for smoke tests, not recommended production hyperparameters.

## 3. Data stages

### D0 — canonical source records
Approved text and metadata only. Keep original text immutable, source and edition IDs explicit, and source-local references stable.

### D1 — language-model stream
Build sequences from approved training records. Preserve source boundaries and content-type tags in the manifest. Avoid random overlapping chunks across train/test.

### D2 — reviewed task examples
Examples may include verse explanation, explicit character facts, event order, passage comparison, source attribution, and insufficient-evidence responses. Each factual target must point to reviewed source evidence.

### D3 — evidence-conditioned examples
For answer training, include the evidence packet in the input. Include hard negatives: irrelevant passage, incomplete evidence, conflicting edition evidence, and unsupported question. Do not teach the model that a citation string alone makes a claim true.

## 4. Split policy

- Split by Sarga/narrative unit and source group, not random adjacent verse chunks.
- Keep a locked QA test set separate from synthetic/generated training QA.
- Fit tokenizer only on training text.
- Record overlap/near-duplicate checks.
- If exact verse retrieval needs all verses available, evaluate retrieval separately from generation and explicitly disclose any retrieval corpus overlap; do not call it a language-model generalization test.

## 5. Training stages

### Stage A — implementation smoke tests
Tiny synthetic fixtures only. Prove causal masking, loss, gradients, deterministic initialization, save/load, and that a tiny dataset can be overfit. This stage is not a capability benchmark.

### Stage B — base pretraining
Causal next-token prediction on approved training text. Keep a simple baseline and record:
- tokens seen, steps, epochs
- train/validation loss and perplexity where meaningful
- optimizer/scheduler, learning rate, gradient clipping
- tokens/sec, elapsed time, peak RAM/VRAM
- checkpoint hashes and sample outputs by script/content type

Stop or change direction if validation loss plateaus while train loss continues improving sharply. Repeatedly cycling a tiny corpus is not a substitute for more diverse, rights-cleared training signal.

### Stage C — Ramayana task training
Train on reviewed task examples after the base model passes pretraining checks. Keep pretraining and task datasets/version IDs distinct. Compare:
1. base model,
2. base + task training,
3. retrieval + deterministic/extractive baseline,
4. retrieval + own model.

The learned model should only be promoted if it improves measured answer quality without increasing unsupported claims.

### Stage D — controlled continual updates
New approved material is added through a release cycle, not online weight updates after every user turn:
1. validate source and rights;
2. update corpus/graph and create reviewed tasks;
3. train from a selected prior checkpoint with replay examples;
4. evaluate new and old benchmark slices;
5. publish a new version only if regression gates pass.

Keep old checkpoints and corpus/index versions for rollback. User feedback may become a review candidate, never automatic training truth.

## 6. Checkpoint policy

- Save step 0/initialization for reproducibility.
- During the first short run, save checkpoints at configurable early token/step intervals.
- Evaluate selected checkpoints on validation loss and a small capability probe set.
- Use larger intervals after early learning stabilizes.
- Retain a small rolling set plus explicitly promoted checkpoints.
- Save model, optimizer, scheduler, scaler (if used), RNG state, tokenizer ID/hash, config, data cursor/order, git SHA, and manifest hashes where feasible.
- A checkpoint without matching config/tokenizer/data provenance is not a releasable artifact.

## 7. Ablation sequence

Run one controlled comparison at a time:
1. byte/character tokenizer vs project-trained subword tokenizer;
2. raw source text only vs source text with clearly separated approved translation;
3. corpus composition by source/language/content type;
4. model width/depth/parameter count after memory profiling;
5. context length after measuring actual passage lengths;
6. pretraining only vs pretraining + reviewed task training;
7. retrieval baseline vs retrieval + learned generator.

Do not simultaneously change data, model size, tokenizer, and optimizer; attribution would be impossible.

## 8. Benchmark categories

Use a human-reviewed benchmark with slices for:
- text/reference retrieval
- character/alias/relationship
- event and chronology
- passage explanation
- comparison
- edition attribution/conflict
- supported vs unsupported questions
- Telugu/English (and other scripts only if corpus and evaluation support them)

Track exact-reference accuracy, retrieval Recall@k/precision/MRR, answer completeness, claim support, unsupported-claim rate, citation validity, edition accuracy, and abstention precision/recall.

## 9. Promotion gate

A checkpoint is eligible for internal QA only if:
- model correctness tests pass;
- data and tokenizer versions are reproducible;
- validation results are documented;
- benchmark results are reported with sample size and uncertainty/limitations;
- citations resolve;
- unsupported questions are tested;
- no unacceptable regression occurs on earlier benchmark slices.

Do not set arbitrary quality targets as achieved metrics. Targets must be declared before evaluation and results reported honestly.

## 10. Local developer strategy

Start with CPU/small GPU-compatible smoke tests and a single-process PyTorch trainer. Keep Windows + venv as supported workflow; Docker is not required. Do not introduce OLMo-core/Nanotron/distributed dependencies for the first implementation. Borrow their design principles and add infrastructure only when a measured bottleneck requires it.
