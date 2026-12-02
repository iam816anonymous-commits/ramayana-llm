"""Build the first Sanskrit corpus from Venkatreddy source files only."""
from __future__ import annotations
import argparse, hashlib, json, re, unicodedata
from pathlib import Path
from typing import Any, Iterator

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "data/raw/repos/venkatreddy_ramayana_book/san"
OUTPUT = ROOT / "data/processed/first_corpus"
MANIFESTS = ROOT / "data/manifests"
SOURCE_ID = "venkatreddy_ramayana_book"
EDITION_ID = "venkatreddy_sanskrit_wikisource_aligned"
MARKER = re.compile(r"॥\s*([0-9०-९]+)-([0-9०-९]+)-([0-9०-९]+)\s*॥\s*$")
SPACE = re.compile(r"\s+")

def clean(text: str) -> str:
    return SPACE.sub(" ", unicodedata.normalize("NFC", text)).strip()

def digest(text: str) -> str:
    return hashlib.sha256(text.encode("utf-8")).hexdigest()

def iter_records(root: Path) -> Iterator[dict[str, Any]]:
    if not root.is_dir():
        raise FileNotFoundError(f"Sanskrit source directory missing: {root}. Run fetch_sources.py first.")
    for path in sorted(root.rglob("*.json")):
        try:
            data = json.loads(path.read_text(encoding="utf-8-sig"))
        except (OSError, UnicodeError, json.JSONDecodeError) as exc:
            raise ValueError(f"Invalid source JSON {path}: {exc}") from exc
        if not isinstance(data, dict):
            continue
        for kanda, container in data.items():
            chapters = container.get("chapters") if isinstance(container, dict) else None
            if not isinstance(chapters, list):
                continue
            for chapter in chapters:
                if not isinstance(chapter, dict) or not isinstance(chapter.get("chapter_number"), int):
                    continue
                sarga = chapter["chapter_number"]
                slokas = chapter.get("slokas")
                if not isinstance(slokas, list):
                    continue
                for index, raw in enumerate(slokas, 1):
                    if not isinstance(raw, str) or not raw.strip():
                        continue
                    text = clean(raw)
                    marker = MARKER.search(text)
                    marker_kanda = marker.group(1) if marker else None
                    marker_sarga = int(marker.group(2)) if marker else sarga
                    verse = int(marker.group(3)) if marker else index
                    yield {
                        "source_id": SOURCE_ID, "edition_id": EDITION_ID, "language": "sa",
                        "kanda": str(kanda).lower(), "sarga": marker_sarga,
                        "verse": verse, "verse_index": index,
                        "source_kanda_number": marker_kanda,
                        "source_chapter_number": sarga,
                        "source_file": path.relative_to(root).as_posix(),
                        "text": text, "text_sha256": digest(text),
                    }

def split_for_sarga(kanda: str, sarga: int, validation_percent: int) -> str:
    if not 0 <= validation_percent <= 100:
        raise ValueError("validation_percent must be 0..100")
    if validation_percent == 0: return "train"
    if validation_percent == 100: return "validation"
    raw = hashlib.sha256(f"{kanda}:{sarga}".encode()).digest()
    return "validation" if int.from_bytes(raw[:4], "big") % 100 < validation_percent else "train"

def write_jsonl(path: Path, rows: list[dict[str, Any]]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="\n") as out:
        for row in rows: out.write(json.dumps(row, ensure_ascii=False, sort_keys=True) + "\n")

def build(source: Path, output: Path, validation_percent: int = 5) -> dict[str, int]:
    canonical: dict[str, dict[str, Any]] = {}
    train: list[dict[str, Any]] = []
    valid: list[dict[str, Any]] = []
    removed = 0
    provenance_fields = (
        "source_id", "edition_id", "kanda", "sarga", "verse",
        "verse_index", "source_kanda_number", "source_chapter_number", "source_file",
    )
    for row in iter_records(source):
        key = clean(row["text"])
        if key in canonical:
            canonical[key]["duplicate_provenance"].append(
                {field: row[field] for field in provenance_fields}
            )
            removed += 1
            continue
        row["duplicate_provenance"] = []
        canonical[key] = row
        row["split"] = split_for_sarga(row["kanda"], row["sarga"], validation_percent)
        (valid if row["split"] == "validation" else train).append(row)
    if not train:
        raise ValueError("No training records parsed; inspect source schema.")
    write_jsonl(output / "records.jsonl", train + valid)
    write_jsonl(MANIFESTS / "train.jsonl", train)
    write_jsonl(MANIFESTS / "validation.jsonl", valid)
    summary = {
        "source_id": SOURCE_ID, "edition_id": EDITION_ID,
        "records_total": len(train) + len(valid), "train_records": len(train),
        "validation_records": len(valid), "duplicates_removed": removed,
        "validation_percent_target": validation_percent,
        "training_approved": False,
        "note": "Rights review is required before any training.",
    }
    output.mkdir(parents=True, exist_ok=True)
    (output / "summary.json").write_text(json.dumps(summary, ensure_ascii=False, indent=2)+"\n", encoding="utf-8")
    return {"records_total": len(train)+len(valid), "train_records": len(train),
            "validation_records": len(valid), "duplicates_removed": removed}

def main() -> int:
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--source", type=Path, default=SOURCE)
    p.add_argument("--output", type=Path, default=OUTPUT)
    p.add_argument("--validation-percent", type=int, default=5)
    args = p.parse_args()
    if not 0 <= args.validation_percent <= 100: p.error("validation percent must be 0..100")
    print(json.dumps(build(args.source, args.output, args.validation_percent), indent=2))
    print("Corpus built locally; training remains blocked pending rights review.")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
