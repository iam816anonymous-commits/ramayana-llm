"""Fetch selected Ramayana repositories; default is active Venkatreddy only."""
from __future__ import annotations
import argparse, json, subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
REGISTRY = ROOT / "data/manifests/source_registry.json"
DEST = ROOT / "data/raw/repos"
ACTIVE = ["venkatreddy_ramayana_book"]

def run(command: list[str], cwd: Path | None = None) -> None:
    subprocess.run(command, cwd=cwd, check=True)

def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--include-review-pending", action="store_true",
                        help="permit inactive sources for inspection only")
    parser.add_argument("--source", action="append", default=[])
    args = parser.parse_args()
    registry = json.loads(REGISTRY.read_text(encoding="utf-8"))
    by_id = {s["id"]: s for s in registry["sources"]}
    selected = args.source or ACTIVE
    unknown = sorted(set(selected) - set(by_id))
    if unknown:
        parser.error("unknown source id(s): " + ", ".join(unknown))
    for source_id in selected:
        source = by_id[source_id]
        if source_id != "venkatreddy_ramayana_book" and not args.include_review_pending:
            raise SystemExit(f"{source_id} is retained but inactive; use --include-review-pending for inspection only.")
        target = DEST / source_id
        if target.exists() and (target / ".git").exists():
            print(f"[skip] already cloned: {target}")
            continue
        target.parent.mkdir(parents=True, exist_ok=True)
        run(["git", "clone", "--depth", "1", "--filter=blob:none", "--sparse",
             "--branch", source["ref"], source["clone_url"], str(target)])
        run(["git", "sparse-checkout", "set", *source["sparse_paths"]], cwd=target)
        print(f"[cloned] {source_id}; registry status: {source['status']}")
    print("Fetch complete. Corpus builder uses Venkatreddy Sanskrit only.")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
