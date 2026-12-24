#!/usr/bin/env python3


import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import _source  # noqa: E402

BASELINE = Path(__file__).resolve().parent / "cycles_baseline.json"
PACKAGE_RE = re.compile(r"^\s*package\s+([\w.]+)", re.M)
IMPORT_RE = re.compile(r"^\s*import\s+(?:static\s+)?([\w.]+|\*)", re.M)
FQN_RE = re.compile(r"\b((?:com\.github|com\.undcover)(?:\.[A-Za-z_]\w*)+)")
SCOPE_PREFIXES = ("com.github.", "com.undcover.")


def in_scope(package):
    return package.startswith(SCOPE_PREFIXES)


def package_of(path, text):
    match = PACKAGE_RE.search(text)
    if match:
        return match.group(1)
    return ".".join(path.relative_to(_source.REPO_ROOT).parts[:-1])


def collect_packages():
    packages = {}
    for path in _source.iter_source_files():
        text = path.read_text(encoding="utf-8", errors="replace")
        packages.setdefault(package_of(path, text), []).append(path)
    return packages


def resolve_package(name, known):
    
    parts = name.split(".")
    while parts:
        candidate = ".".join(parts)
        if candidate in known:
            return candidate
        parts.pop()
    return None


def is_nested(first, second):
    
    return first.startswith(second + ".") or second.startswith(first + ".")


def build_graph(include_fqn=False):
    packages = collect_packages()
    known = {pkg for pkg in packages if in_scope(pkg)}
    edges = set()
    nested_pairs = set()
    for pkg, files in packages.items():
        if pkg not in known:
            continue
        for path in files:
            text = path.read_text(encoding="utf-8", errors="replace")
            import_part = "\n".join(
                line for line in text.splitlines() if line.lstrip().startswith("import ")
            )
            targets = set(IMPORT_RE.findall(import_part))
            if include_fqn:
                targets.update(FQN_RE.findall(_source.code_projection(text)))
            for target in targets:
                resolved = resolve_package(target.rstrip(".*"), known)
                if not resolved or resolved == pkg:
                    continue
                if is_nested(pkg, resolved):
                    nested_pairs.add((pkg, resolved))
                    continue
                edges.add((pkg, resolved))
    return known, edges, nested_pairs


def tarjan(nodes, edges):
    adjacency = {node: [] for node in nodes}
    for source, target in edges:
        adjacency[source].append(target)
    index = {}
    low = {}
    on_stack = {}
    stack = []
    result = []
    counter = [0]

    def visit(node):

        work = [(node, 0)]
        while work:
            current, child_index = work.pop()
            if child_index == 0:
                index[current] = low[current] = counter[0]
                counter[0] += 1
                stack.append(current)
                on_stack[current] = True
            recurse = False
            children = adjacency[current]
            while child_index < len(children):
                child = children[child_index]
                child_index += 1
                if child not in index:
                    work.append((current, child_index))
                    work.append((child, 0))
                    recurse = True
                    break
                if on_stack.get(child):
                    low[current] = min(low[current], index[child])
            if recurse:
                continue
            if low[current] == index[current]:
                component = []
                while True:
                    item = stack.pop()
                    on_stack[item] = False
                    component.append(item)
                    if item == current:
                        break
                result.append(component)
            if work:
                parent = work[-1][0]
                low[parent] = min(low[parent], low[current])

    for node in nodes:
        if node not in index:
            visit(node)
    return result


def summarize(include_fqn=False):
    nodes, edges, nested_pairs = build_graph(include_fqn)
    components = tarjan(nodes, edges)
    clusters = [sorted(c) for c in components if len(c) >= 2]
    cyclic_nodes = sum(len(c) for c in clusters)
    largest = max((len(c) for c in components), default=0)
    largest_members = sorted(max(components, key=len)) if components else []
    mutual = 0
    pairs = []
    for source, target in edges:
        if (target, source) in edges and source < target:
            mutual += 1
            pairs.append([source, target])
    return {
        "packages": len(nodes),
        "edges": len(edges),
        "nested": len(nested_pairs),
        "mutual": mutual,
        "pairs": sorted(pairs),
        "clusters": len(clusters),
        "cyclic_nodes": cyclic_nodes,
        "largest": largest,
        "largest_members": largest_members,
        "cluster_members": clusters,
    }


def load_baseline():
    if not BASELINE.is_file():
        return {}
    return json.loads(BASELINE.read_text(encoding="utf-8"))


def save_section(section, values):
    data = load_baseline()
    data[section] = values
    BASELINE.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")


def enforce(section, current, accept_new=False):
    
    data = load_baseline()
    base = data.get(section)
    if base is None:
        if accept_new:
            return None
        print(f"FAIL 缺少基线 {section}，首冻请加 --update --accept-new")
        return False
    grow = [key for key in ("cyclic_nodes", "largest") if current[key] > base.get(key, 0)]
    if grow:
        detail = ", ".join(f"{k} {base.get(k, 0)}→{current[k]}" for k in grow)
        print(f"FAIL 环只允许缩小，不允许新增/扩大：{detail}")
        return False
    known_pairs = {tuple(pair) for pair in base.get("pairs", [])}
    new_pairs = [pair for pair in current["pairs"] if tuple(pair) not in known_pairs]
    if new_pairs:
        print("FAIL 新增互导对：")
        for source, target in new_pairs:
            print(f"  {source} <-> {target}")
        return False
    return True
