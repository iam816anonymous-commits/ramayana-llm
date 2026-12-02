# Dataset workspace

This directory is organized for reproducible source ingestion.

- `manifests/source_registry.json`: selected source repositories, provenance, source roles and review status.
- `manifests/`: source and edition manifests (metadata only).
- `raw/repos/`: local source clones; ignored by Git.
- `interim/`: temporary parser outputs; ignored.
- `processed/`: canonical records and split manifests; ignored.
- `fixtures/`: tiny synthetic examples used by automated tests.

Read [Dataset Selection](../docs/DATASET_SELECTION.md) before acquiring sources. The selected repositories are not three independent corpora: Venkatreddy documents English content sourced from the Ashutosh dataset, and the Lakshay repository says it derives from Ashutosh. Deduplicate exact/normalized verse records and preserve provenance.

A source is not approved merely because a manifest exists. Check source-level rights separately for local processing, model training, quotation, commercial use and redistribution. The Ashutosh repository advertises MIT, but its README identifies upstream texts/translations; do not assume that its repository license grants rights to every upstream item. The Vishvasa repository is audit-only until its license/permission is established.

Never commit full source editions, translations, raw source clones, generated corpora or model weights.
