"""Validate the local Python environment without downloading any model or dataset."""

from __future__ import annotations

import importlib
import platform
import sys


def main() -> int:
    print(f"Python: {sys.version.split()[0]}")
    print(f"Platform: {platform.platform()}")

    missing: list[str] = []
    for module_name in ("pydantic", "yaml"):
        try:
            module = importlib.import_module(module_name)
            version = getattr(module, "__version__", "installed")
            print(f"{module_name}: {version}")
        except ImportError:
            missing.append(module_name)

    if missing:
        print("Missing required packages: " + ", ".join(missing))
        print('Install with: pip install -e ".[dev]"')
        return 1

    print("Environment check passed. No corpus or model weights were downloaded.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
