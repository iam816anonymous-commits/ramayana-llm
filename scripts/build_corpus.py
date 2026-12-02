"""Build the first Sanskrit corpus from Venkatreddy source files only."""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import unicodedata
from pathlib import Path
from typing import Any, Iterator

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "data/raw/repos/venkatreddy_ramayana_book/san"
OUTPUT = ROOT / "data/processed/first_corpus"
MANIFESTS = ROOT / "data/manifests"
SOURCE_ID = "venkatreddy_ramayana_book"
EDITION_ID = "venkatreddy_sanskrit_wikisource_aligned"

# Real-world Venkatreddy Sanskrit data uses:
#   - double danda + hyphen: ॥१-१-१॥
#   - double danda + extra danda: ॥१-३-१।॥
#   - two single dandas + dot + spaces: ।। २.८९.१ ।।
#   - missing trailing danda: ॥ २.९०.१
#   - occasional mid-string marker followed by trailing fragment: ।। ५.३४.१९।।मि त्वां...
MARKER_END = re.compile(
    r"(?:॥|।।|\|\||।)\s*([0-9०-९]+)\s*[-.:]\s*([0-9०-९]+)\s*[-.:]\s*([0-9०-९]+)\s*[।॥|.\s]*$"
)
MARKER_ANY = re.compile(
    r"(?:॥|।।|\|\||।)\s*([0-9०-९]+)\s*[-.:]\s*([0-9०-९]+)\s*[-.:]\s*([0-9०-९]+)\s*(?:॥|।।|\|\||।)"
)
SPACE = re.compile(r"\s+")
DIGITS_SPLIT = re.compile(r"(\d+)")

KANDA_ALIASES = {
    "yuddha_kanda": "yuddhakanda",
    "bala_kanda": "balakanda",
    "ayodhya_kanda": "ayodhyakanda",
    "aranya_kanda": "aranyakanda",
    "kishkindha_kanda": "kishkindhakanda",
    "sundara_kanda": "sundarakanda",
    "uttara_kanda": "uttarakanda",
}


def clean(text: str) -> str:
    return SPACE.sub(" ", unicodedata.normalize("NFC", text)).strip()


def digest(text: str) -> str:
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def parse_indic_int(token: str) -> int:
    ascii_digits = "".join(
        str(ord(ch) - ord("०")) if "०" <= ch <= "९" else ch
        for ch in token
    )
    return int(ascii_digits)


def normalize_kanda(raw_kanda: str) -> str:
    lowered = str(raw_kanda).strip().lower()
    return KANDA_ALIASES.get(lowered, lowered)


def natural_sort_key(path: Path) -> tuple[Any, ...]:
    parts: list[Any] = []
    for part in path.parts:
        subparts = [int(p) if p.isdigit() else p.lower() for p in DIGITS_SPLIT.split(part)]
        parts.extend(subparts)
    return tuple(parts)


def select_source_files(root: Path) -> list[Path]:
    """Select canonical source JSON files, avoiding SUMMARY.json and *_all.json double-counting."""
    all_json = [p for p in root.rglob("*.json") if p.name.lower() != "summary.json"]
    chapter_files = [p for p in all_json if p.parent != root and p.name.lower().startswith("chapter")]
    if chapter_files:
        # When per-chapter files exist, skip top-level *_all.json aggregates to avoid 2x duplication
        selected = [
            p for p in all_json
            if not (p.parent == root and p.name.lower().endswith("_all.json"))
        ]
    else:
        selected = all_json
    return sorted(selected, key=lambda p: natural_sort_key(p.relative_to(root)))


def iter_records(root: Path) -> Iterator[dict[str, Any]]:
    if not root.is_dir():
        raise FileNotFoundError(f"Sanskrit source directory missing: {root}. Run fetch_sources.py first.")
    for path in select_source_files(root):
        try:
            data = json.loads(path.read_text(encoding="utf-8-sig"))
        except (OSError, UnicodeError, json.JSONDecodeError) as exc:
            raise ValueError(f"Invalid source JSON {path}: {exc}") from exc
        if not isinstance(data, dict):
            continue
        for raw_kanda, container in data.items():
            if not isinstance(container, dict):
                continue
            chapters = container.get("chapters")
            if not isinstance(chapters, list):
                continue
            kanda_sanskrit_name = container.get("sanskrit_name")
            if not isinstance(kanda_sanskrit_name, str) or not kanda_sanskrit_name.strip():
                kanda_sanskrit_name = None
            kanda_norm = normalize_kanda(raw_kanda)

            for chapter in chapters:
                if not isinstance(chapter, dict) or not isinstance(chapter.get("chapter_number"), int):
                    continue
                chapter_num = chapter["chapter_number"]
                slokas = chapter.get("slokas")
                if not isinstance(slokas, list):
                    continue
                for index, raw in enumerate(slokas, 1):
                    if not isinstance(raw, str) or not raw.strip():
                        continue
                    text_original = raw
                    text = clean(raw)
                    marker = MARKER_END.search(text) or MARKER_ANY.search(text)
                    marker_kanda = marker.group(1) if marker else None
                    marker_sarga = parse_indic_int(marker.group(2)) if marker else None
                    marker_verse = parse_indic_int(marker.group(3)) if marker else None
                    yield {
                        "source_id": SOURCE_ID,
                        "edition_id": EDITION_ID,
                        "language": "sa",
                        "content_type": "moolam",
                        "kanda": kanda_norm,
                        "source_kanda_key": str(raw_kanda),
                        "kanda_sanskrit_name": kanda_sanskrit_name,
                        "sarga": marker_sarga if marker_sarga is not None else chapter_num,
                        "verse": marker_verse if marker_verse is not None else index,
                        "verse_index": index,
                        "marker_found": marker is not None,
                        "marker_raw": marker.group(0).strip() if marker else None,
                        "source_kanda_number": marker_kanda,
                        "source_chapter_number": chapter_num,
                        "sarga_marker_mismatch": (
                            marker_sarga is not None and marker_sarga != chapter_num
                        ),
                        "source_file": path.relative_to(root).as_posix(),
                        "text_original": text_original,
                        "text_original_sha256": digest(text_original),
                        "text": text,
                        "text_sha256": digest(text),
                        "rights_status": "source_level_rights_review_required",
                    }


def split_for_sarga(kanda: str, sarga: int, validation_percent: int) -> str:
    if not 0 <= validation_percent <= 100:
        raise ValueError("validation_percent must be 0..100")
    if validation_percent == 0:
        return "train"
    if validation_percent == 100:
        return "validation"
    raw = hashlib.sha256(f"{kanda}:{sarga}".encode()).digest()
    return "validation" if int.from_bytes(raw[:4], "big") % 100 < validation_percent else "train"


def write_jsonl(path: Path, rows: list[dict[str, Any]]) -> str:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="\n") as out:
        for row in rows:
            out.write(json.dumps(row, ensure_ascii=False, sort_keys=True) + "\n")
    return hashlib.sha256(path.read_bytes()).hexdigest()


def build(source: Path, output: Path, validation_percent: int = 5) -> dict[str, Any]:
    canonical: dict[str, dict[str, Any]] = {}
    train: list[dict[str, Any]] = []
    valid: list[dict[str, Any]] = []
    removed = 0
    total_raw_records = 0
    marker_found_count = 0
    sarga_mismatch_count = 0

    provenance_fields = (
        "source_id", "edition_id", "kanda", "source_kanda_key", "sarga", "verse",
        "verse_index", "source_kanda_number", "source_chapter_number", "source_file",
    )

    source_files_parsed = len(select_source_files(source)) if source.is_dir() else 0

    for row in iter_records(source):
        total_raw_records += 1
        if row["marker_found"]:
            marker_found_count += 1
        if row["sarga_marker_mismatch"]:
            sarga_mismatch_count += 1

        key = clean(row["text"])
        if key in canonical:
            canonical[key]["duplicate_provenance"].append(
                {field: row[field] for field in provenance_fields}
            )
            removed += 1
            continue
        row["duplicate_provenance"] = []
        canonical[key] = row
        # Split deterministically by canonical edition unit (kanda, source_chapter_number)
        row["split"] = split_for_sarga(row["kanda"], row["source_chapter_number"], validation_percent)
        (valid if row["split"] == "validation" else train).append(row)

    if not train and not valid:
        raise ValueError("No training records parsed; inspect source schema.")

    # Leakage verification invariants
    train_texts = {r["text"] for r in train}
    val_texts = {r["text"] for r in valid}
    assert train_texts.isdisjoint(val_texts), "Duplicate verse text leaked across train/validation split!"

    train_units = {(r["kanda"], r["source_chapter_number"]) for r in train}
    val_units = {(r["kanda"], r["source_chapter_number"]) for r in valid}
    assert train_units.isdisjoint(val_units), "Chapter/Sarga unit leaked across train/validation split!"

    records_sha = write_jsonl(output / "records.jsonl", train + valid)
    train_sha = write_jsonl(MANIFESTS / "train.jsonl", train)
    val_sha = write_jsonl(MANIFESTS / "validation.jsonl", valid)

    summary: dict[str, Any] = {
        "source_id": SOURCE_ID,
        "edition_id": EDITION_ID,
        "source_files_parsed": source_files_parsed,
        "raw_records_parsed": total_raw_records,
        "records_total": len(train) + len(valid),
        "train_records": len(train),
        "validation_records": len(valid),
        "duplicates_removed": removed,
        "records_with_3part_marker": marker_found_count,
        "records_without_3part_marker": total_raw_records - marker_found_count,
        "sarga_marker_mismatches": sarga_mismatch_count,
        "validation_percent_target": validation_percent,
        "split_unit": "kanda:source_chapter_number",
        "artifacts_sha256": {
            "records.jsonl": records_sha,
            "train.jsonl": train_sha,
            "validation.jsonl": val_sha,
        },
        "training_approved": False,
        "rights_review_required": True,
        "note": (
            "Rights review is required before any training. Upstream repository has no declared "
            "LICENSE file and combines Sanskrit Wikisource with 3 IIT Kanpur critical-edition chapters."
        ),
    }
    output.mkdir(parents=True, exist_ok=True)
    (output / "summary.json").write_text(
        json.dumps(summary, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    return summary


def main() -> int:
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--source", type=Path, default=SOURCE)
    p.add_argument("--output", type=Path, default=OUTPUT)
    p.add_argument("--validation-percent", type=int, default=5)
    args = p.parse_args()
    if not 0 <= args.validation_percent <= 100:
        p.error("validation percent must be 0..100")
    print(json.dumps(build(args.source, args.output, args.validation_percent), ensure_ascii=False, indent=2))
    print("Corpus built locally; training remains blocked pending rights review.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
