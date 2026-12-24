#!/usr/bin/env python3


import argparse
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import _graph  # noqa: E402

SECTION = "scc_full"
INCLUDE_FQN = True
KEYS = ("mutual", "clusters", "cyclic_nodes", "largest", "pairs")


def main():
    parser = argparse.ArgumentParser(description="包循环门（含 FQN 口径）")
    parser.add_argument("--detail", action="store_true", help="打印互导对、环簇与最大 SCC")
    parser.add_argument("--update", action="store_true", help="下调基线")
    parser.add_argument("--accept-new", action="store_true", help="基线缺失时允许首冻")
    args = parser.parse_args()

    summary = _graph.summarize(INCLUDE_FQN)
    print(
        f"scc_full: packages={summary['packages']} edges={summary['edges']} "
        f"nested={summary['nested']} mutual={summary['mutual']} "
        f"clusters={summary['clusters']} cyclic={summary['cyclic_nodes']} "
        f"largest={summary['largest']}"
    )

    if args.detail:
        print("  largest_scc: " + ", ".join(summary["largest_members"]))
        for source, target in summary["pairs"]:
            print(f"  pair: {source} <-> {target}")
        for members in summary["cluster_members"]:
            print("  cluster: " + ", ".join(members))

    result = _graph.enforce(SECTION, summary, args.accept_new)
    if result is False:
        return 1

    if args.update:
        _graph.save_section(SECTION, {key: summary[key] for key in KEYS})
        print(f"BASELINE UPDATED: {SECTION}")
        return 0

    if result is None:
        print(f"FAIL 缺少基线 {SECTION}，首冻请加 --update --accept-new")
        return 1

    print("PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
