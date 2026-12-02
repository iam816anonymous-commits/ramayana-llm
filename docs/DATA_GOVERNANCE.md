# Data Governance and Source Policy

## 1. Purpose

The Ramayana AI system must only use sources that have been explicitly approved for their intended use. The presence of a file on GitHub or the public internet does not prove that it can be redistributed or used for model training.

## 2. Source classes

Keep separate:
- primary Sanskrit text
- transliteration
- translation
- commentary
- scholarly metadata
- later retellings/adaptations
- project-authored annotations
- model-generated content

Never label a translation or commentary as the original Sanskrit text.

## 3. Required source manifest

Each source manifest must record:
- `source_id`
- `edition_id`
- title and work
- editor/translator/author, where known
- language and script
- publisher/repository/maintainer
- exact acquisition URL or physical source description
- acquisition date
- license identifier and license URL, if any
- evidence of permission where applicable
- allowed actions: read, local processing, model training, public quotation, redistribution
- attribution requirements
- source version/revision
- file checksums
- notes about known omissions or transformations
- approval state: pending, approved, restricted, rejected

Use `pending` unless rights have been verified.

## 4. Rights rules

- Do not commit complete copyrighted editions or translations without permission.
- Do not assume that an ancient underlying work makes a modern edition, translation, typesetting, or digital transcription public domain.
- Do not distribute source text simply because it was accessible online.
- Maintain local raw data outside Git by default.
- Commit only tiny synthetic test fixtures or clearly licensed small samples.
- If the license allows local use but not redistribution, record that restriction and keep the content out of public artifacts.
- Training permission and redistribution permission are separate fields.

## 5. Edition identity and numbering

Every verse is identified within a specific edition. Never use a bare tuple such as `kanda=2,sarga=15,verse=4` as a globally unique key.

Use a stable composite reference:
`source_id + edition_id + kanda_id + sarga_id + verse_id`

Cross-edition alignment must be an explicit mapping record with:
- from_record_id
- to_record_id
- mapping_type (exact, partial, thematic, uncertain)
- reviewer/status
- evidence and notes

Do not silently overwrite one edition's count or numbering with another's.

## 6. Text integrity

- Preserve `text_original` exactly as parsed.
- Store `text_normalized` separately.
- Record normalization steps and version.
- Never discard diacritics or punctuation without an explicit documented transform.
- Keep verse labels and source page/line references separately from text.
- Use checksums for raw files and canonical records.

## 7. Data splits and contamination

- Split by narrative units and source groups, not arbitrary overlapping chunks.
- Avoid placing adjacent verses from the same passage into train and test where that makes evaluation trivial.
- Keep a locked test manifest.
- Do not use validation/test text to train the tokenizer.
- Keep QA evaluation examples separate from generated training examples.
- Document any intentional overlap and why it is needed.

## 8. Provenance on answers

Every factual answer must carry citations to retrieved records. Each citation resolves to:
- source and edition
- Kanda/Sarga/verse reference
- content type/language
- exact stored text or evidence span

Generated prose must be visibly distinct from quoted source text.

## 9. Manifest example

```yaml
source_id: example_source
edition_id: example_edition
work_id: valmiki_ramayana
title: Example source title
language: sa
script: devanagari
acquired_from: https://example.org/source
acquired_on: YYYY-MM-DD
license:
  identifier: unknown
  url: null
permissions:
  local_processing: false
  model_training: false
  public_quotation: false
  redistribution: false
attribution: null
checksum_sha256: null
status: pending
notes: Replace this example only after rights review.
```

This is a schema example, not an approved source.
