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
