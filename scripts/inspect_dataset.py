"""Inspect canonical JSONL dataset records after the ingestion pipeline exists.

This command intentionally fails closed until a schema-backed reader is implemented.
"""

from __future__ import annotations

import argparse
from pathlib import Path


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("path", type=Path, help="Path to a JSONL dataset generated locally")
    args = parser.parse_args()

    if not args.path.is_file():
        parser.error(f"Dataset file does not exist: {args.path}")

    raise NotImplementedError(
        "Dataset inspection will be implemented with the canonical record schema in Phase 1."
    )


if __name__ == "__main__":
    raise SystemExit(main())
