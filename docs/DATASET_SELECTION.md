# Dataset selection for the first Ramayana LM corpus

**Decision:** use three repositories as source candidates, but do not treat them as three independent corpora. The first training mix should be built from source-verified records from Venkatreddy and Ashutosh; the Vishvasa repository is an edition/recension audit source and remains excluded from training until its rights are confirmed.

## Selected repositories

### 1. Primary text and verse alignment — Venkatreddy
- Repository: https://github.com/svenkatreddy/Ramayana_Book
- Branch: `master`
- Role: primary Sanskrit text and stable Kanda/Sarga/verse alignment; use English translation records where source-level permission is verified; Telugu is sparse.
- README reports 23,334 Sanskrit verses, 23,075 English verse translations, 13,030 Hindi verses, and 322 Telugu verses.
- Provenance stated by repository: Sanskrit Wikisource, English compiled from the Ashutosh dataset/IIT Kanpur/Gyaandweep, Telugu Wikisource (CC BY-SA).
- Critical caveat: English is not independent from the Ashutosh dataset. Deduplicate and preserve per-language provenance.

### 2. Structured verse, transliteration and explanation — Ashutosh-Vijay
- Repository: https://github.com/Ashutosh-Vijay/Valmiki_Ramayan_Dataset
- Branch: `main`
- Role: structured Sanskrit shloka, IAST transliteration, English translation, explanation and comments.
- README reports 23,291 records and describes a JSON dataset; it also acknowledges merged shlokas, missing translations, and that manual verification is still pending.
- The repository advertises MIT, but the README names underlying sources (M.N. Dutt, IIT Kanpur and Gyaandweep). Review rights at the text/translation level; a repository license does not automatically relicense upstream content.

### 3. Recension comparison and quality audit — Vishvasa
- Repository: https://github.com/vishvAsa/rAmAyaNam
- Branch: `content`
- Role: compare textual variants and detect edition/recension conflicts; do not merge into the primary stream.
- The repository contains Valmiki text paths including Audichya and Dravida readings. GitHub repository metadata does not show a declared license.
- **Training status: blocked pending permission/license review.** Keep it out of the first training corpus until this is resolved.

## Important exclusion: Lakshay dataset fork/derivative

https://github.com/lakshaykumar-smartdata/Valmiki_Ramayan_Dataset reports 23,291 records and explicitly credits Ashutosh-Vijay as its source. It is useful for schema/partition cross-checking, but adding it as another training source would largely duplicate the same text and falsely inflate corpus size. It is not counted as an independent source.

## First training policy

1. Download sources locally; never commit the raw source repositories or their text dumps.
2. Keep every record's source repository, source path, edition/recension, language and verse reference.
3. Build one canonical Sanskrit stream first. Add English or Telugu as separate language-tagged records only after source-level rights and quality review.
4. Deduplicate exact and normalized verse text across repositories. Prefer the Venkatreddy verse key for alignment; preserve alternate variants as separate edition records, not duplicates.
5. Split train/validation by Kanda/Sarga or narrative unit. Never random-split adjacent verses.
6. Exclude missing, malformed, OCR-corrupt, or merged verse records from the first clean run; log them for manual review.
7. Do not create QA/explanations from unverified text and then treat those generations as ground truth.

## First experiment recommendation

Start with a **Sanskrit-only, source-clean causal-LM run** on the verified Venkatreddy Sanskrit records, after rights review. Use Ashutosh as a cross-check and optional separate English/transliteration ablation—not as a second full copy of the same Sanskrit verses. Keep Vishvasa in the audit set until licensed. The corpus is small; this is a pipeline and learning-dynamics experiment, not a claim that a small model will memorize the epic accurately.

## What is not done by this selection

This document selects and governs sources. It does not claim that source files have been downloaded, normalized, approved, or that training has run. The next executable gate is source acquisition → record inspection → rights/provenance review → canonical corpus generation → token count → hardware smoke test → first random-init training run.
