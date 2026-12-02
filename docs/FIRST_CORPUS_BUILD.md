# First corpus: Venkatreddy Sanskrit only

The first corpus uses only \`svenkatreddy/Ramayana_Book\` Sanskrit files.
Ashutosh-Vijay and Vishvasa remain registered in the source registry but are
not fetched or parsed by this workflow. Vishvasa remains review-only.

## Steps

1. \`python -m pip install -e ".[dev]"\`
2. \`python scripts/fetch_sources.py\` (fetches Venkatreddy only)
3. \`python scripts/inspect_dataset.py data/raw/repos/venkatreddy_ramayana_book\`
4. \`python scripts/build_corpus.py\`
5. \`python -m pytest tests/test_build_corpus.py -q\`

Generated local ignored files: processed \`records.jsonl\`, \`summary.json\`,
and \`data/manifests/train.jsonl\` / \`validation.jsonl\`. Records preserve
source/edition, Kanda/Sarga/verse, source file, original array index and hash.
The deterministic split assigns whole Kanda/Sarga groups to one split.
Deduplication uses NFC and whitespace only; punctuation is retained.

This is corpus preparation, not training approval. Source-level rights review is
still required. Do not commit raw source text, generated JSONL, manifests with
text, or model weights.
