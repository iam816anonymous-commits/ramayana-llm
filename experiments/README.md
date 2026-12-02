# Experiments

One directory per experiment. Do not commit large checkpoints or raw datasets.

Each experiment should record:
- experiment ID and date
- git commit SHA
- data manifest and checksum
- tokenizer version and checksum
- model config
- random seed
- optimizer and scheduler
- batch size and sequence length
- hardware / operating system / PyTorch version
- training command
- train and validation curves
- peak RAM/VRAM and throughput
- checkpoint location and checksum
- evaluation results and known failure cases

Separate measured results from hypotheses. Keep checkpoints outside Git or in a suitable artifact store with documented retention.


## Research-informed experiment discipline

See [Research Reference Models](../docs/RESEARCH_REFERENCE_MODELS.md) and [Experiment Design](../docs/EXPERIMENT_DESIGN.md).

Use a controlled, Pythia-inspired process without copying Pythia's scale:
- Freeze data order and record its seed/hash.
- Save an initialization checkpoint and configurable early checkpoints.
- Evaluate the same validation and development benchmark at selected checkpoints.
- Run one-factor ablations; label hypotheses separately from measured results.
- Retain a small rolling checkpoint set plus promoted checkpoints.

Use the YAML templates in `configs/model/` and `configs/training/` as smoke-test starting points only. They are not tuned production recipes. Replace paths and tokenizer metadata after the data pipeline exists; choose model size and hyperparameters only after corpus and hardware profiling.
