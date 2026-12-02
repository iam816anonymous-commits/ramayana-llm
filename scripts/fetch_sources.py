"""Clone selected Ramayana source repositories into ignored local data/raw/repos.

This script acquires source files for inspection only. It does not approve licenses,
normalize data, or start model training.
"""
from __future__ import annotations

import argparse
import json
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
REGISTRY = ROOT / "data" / "manifests" / "source_registry.json"
DEST = ROOT / "data" / "raw" / "repos"


def run(command: list[str], cwd: Path | None = None) -> None:
    subprocess.run(command, cwd=cwd, check=True)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--include-review-pending", action="store_true",
                        help="also clone audit sources whose training is blocked")
    parser.add_argument("--source", action="append", default=[],
                        help="source id to clone; may be repeated")
    args = parser.parse_args()

    registry = json.loads(REGISTRY.read_text(encoding="utf-8"))
    selected = args.source or [
        item["id"] for item in registry["sources"]
        if item["training_candidate"] or args.include_review_pending
    ]
    by_id = {item["id"]: item for item in registry["sources"]}
    unknown = sorted(set(selected) - set(by_id))
    if unknown:
        parser.error(f"unknown source id(s): {', '.join(unknown)}")

    DEST.mkdir(parents=True, exist_ok=True)
    for source_id in selected:
        source = by_id[source_id]
        if not source["training_candidate"] and not args.include_review_pending:
            raise SystemExit(
                f"{source_id} is audit-only/rights-blocked; pass "
                "--include-review-pending only to inspect it, never to train."
            )
        target = DEST / source_id
        if target.exists() and (target / ".git").exists():
            print(f"[skip] already cloned: {target}")
            continue
        target.parent.mkdir(parents=True, exist_ok=True)
        run(["git", "clone", "--depth", "1", "--filter=blob:none", "--sparse",
             "--branch", source["ref"], source["clone_url"], str(target)])
        run(["git", "sparse-checkout", "set", *source["sparse_paths"]], cwd=target)
        print(f"[cloned] {source_id} -> {target}")
        print(f"  review status: {source['status']}")
    print("Sources cloned for inspection only. Rights approval and data validation are separate gates.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
