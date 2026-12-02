"""Inspect local downloaded JSON corpus files without printing scripture text."""
from __future__ import annotations

import argparse
import json
from collections import Counter
from pathlib import Path
from typing import Any

TEXT_KEYS = {
    "shloka_text", "sanskrit", "verse", "text", "transliteration",
    "translation", "english_translation", "explanation", "meaning", "comments",
}


def walk(value: Any):
    if isinstance(value, dict):
        yield value
        for child in value.values():
            yield from walk(child)
    elif isinstance(value, list):
        for child in value:
            yield from walk(child)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "root",
        nargs="?",
        default="data/raw/repos",
        help="directory containing cloned source repositories",
    )
    args = parser.parse_args()
    root = Path(args.root)
    if not root.exists():
        parser.error(f"directory not found: {root}")

    files = sorted(root.rglob("*.json"))
    record_count = 0
    sloka_entries = 0
    empty_sloka_entries = 0
    chapter_files = 0
    aggregate_files = 0
    summary_files = 0
    key_counts: Counter[str] = Counter()
    file_errors: list[str] = []
    total_bytes = 0

    for path in files:
        total_bytes += path.stat().st_size
        name = path.name.lower()
        if name == "summary.json":
            summary_files += 1
        elif name.endswith("_all.json"):
            aggregate_files += 1
        elif name.startswith("chapter") and name.endswith(".json"):
            chapter_files += 1

        try:
            payload = json.loads(path.read_text(encoding="utf-8-sig"))
        except (OSError, UnicodeError, json.JSONDecodeError) as exc:
            file_errors.append(f"{path}: {exc}")
            continue

        for item in walk(payload):
            present = {
                key
                for key, value in item.items()
                if key.lower() in TEXT_KEYS and isinstance(value, str) and value.strip()
            }
            if present:
                record_count += 1
                key_counts.update(present)

            slokas = item.get("slokas")
            if isinstance(slokas, list):
                non_empty = sum(1 for s in slokas if isinstance(s, str) and s.strip())
                empty = len(slokas) - non_empty
                sloka_entries += non_empty
                empty_sloka_entries += empty
                if non_empty:
                    key_counts["slokas[]"] += non_empty

    print(f"JSON files: {len(files)} (chapter={chapter_files}, aggregate_all={aggregate_files}, summary={summary_files})")
    print(f"Total JSON size: {total_bytes / (1024 * 1024):.2f} MiB")
    print(f"Records with scalar text fields: {record_count}")
    print(f"Sloka list entries (non-empty): {sloka_entries} (empty/non-str: {empty_sloka_entries})")
    print("Recognized field frequency:")
    for key, count in key_counts.most_common():
        print(f"  {key}: {count}")
    print(f"Unreadable/invalid JSON files: {len(file_errors)}")
    for error in file_errors[:20]:
        print(f"  {error}")
    return 1 if file_errors else 0


if __name__ == "__main__":
    raise SystemExit(main())
