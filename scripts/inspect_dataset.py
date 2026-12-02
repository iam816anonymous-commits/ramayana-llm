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
    parser.add_argument("root", nargs="?", default="data/raw/repos",
                        help="directory containing cloned source repositories")
    args = parser.parse_args()
    root = Path(args.root)
    if not root.exists():
        parser.error(f"directory not found: {root}")

    files = list(root.rglob("*.json"))
    record_count = 0
    key_counts: Counter[str] = Counter()
    file_errors: list[str] = []
    total_bytes = 0
    for path in files:
        total_bytes += path.stat().st_size
        try:
            payload = json.loads(path.read_text(encoding="utf-8-sig"))
        except (OSError, UnicodeError, json.JSONDecodeError) as exc:
            file_errors.append(f"{path}: {exc}")
            continue
        for item in walk(payload):
            present = {key for key, value in item.items()
                       if key.lower() in TEXT_KEYS and isinstance(value, str) and value.strip()}
            if present:
                record_count += 1
                key_counts.update(present)

    print(f"JSON files: {len(files)}")
    print(f"Total JSON size: {total_bytes / (1024 * 1024):.2f} MiB")
    print(f"Records with recognized text fields: {record_count}")
    print("Recognized field frequency:")
    for key, count in key_counts.most_common():
        print(f"  {key}: {count}")
    print(f"Unreadable/invalid JSON files: {len(file_errors)}")
    for error in file_errors[:20]:
        print(f"  {error}")
    return 1 if file_errors else 0


if __name__ == "__main__":
    raise SystemExit(main())
