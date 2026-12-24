#!/usr/bin/env python3


import argparse
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import _source  # noqa: E402

PATTERNS = [
    ("AppPlayerView.STATE_", re.compile(r"AppPlayerView\s*\.\s*STATE_")),
    ("currentPlayState", re.compile(r"\bcurrentPlayState\b")),
    ("curPlayState", re.compile(r"\bcurPlayState\b")),
    ("fromLegacy|toLegacy", re.compile(r"\b(?:fromLegacy|toLegacy)\b")),
    ("OnStateChangeListener", re.compile(r"\bOnStateChangeListener\b")),
]


def main():
    parser = argparse.ArgumentParser(description="PlayState 单一真源门")
    parser.add_argument("--detail", action="store_true", help="逐条打印命中行")
    args = parser.parse_args()

    hits = 0
    for path in _source.iter_source_files():
        projection = _source.code_projection(path.read_text(encoding="utf-8", errors="replace"))
        for lineno, line in enumerate(projection.splitlines(), 1):
            for name, pattern in PATTERNS:
                if pattern.search(line):
                    hits += 1
                    if args.detail:
                        print(f"  {_source.rel(path)}:{lineno}  [{name}]  {line.strip()}")

    print(f"playstate_gate: hits={hits}")
    if hits:
        print("FAIL")
        return 1
    print("PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
