# Dataset workspace

This directory is organized for a reproducible source-ingestion pipeline.

- `manifests/`: source and edition manifests (metadata only).
- `raw/`: local immutable source files; ignored by Git by default.
- `interim/`: temporary parser outputs; ignored.
- `processed/`: canonical records and split manifests; ignored.
- `fixtures/`: tiny synthetic examples used by automated tests.

Never put full source editions or translations here until their usage and redistribution rights have been reviewed. See [../../docs/DATA_GOVERNANCE.md](../docs/DATA_GOVERNANCE.md).

A source is not approved merely because a manifest exists. Use an explicit approval state and document whether local processing, model training, quotation, and redistribution are allowed independently.
