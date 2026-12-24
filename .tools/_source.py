#!/usr/bin/env python3


import re
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[1]

SOURCE_EXTS = (".kt", ".java")
TEST_SRC_DIRS = {
    "test",
    "androidTest",
    "androidUnitTest",
    "commonTest",
    "jvmTest",
    "jvmSharedTest",
    "desktopTest",
}
SKIP_DIR_NAMES = {"build", ".gradle", ".git", ".kotlin", "node_modules"}


def scan_roots():
    
    roots = [REPO_ROOT / "app" / "src" / "main", REPO_ROOT / "app" / "src" / "python"]
    shared = REPO_ROOT / "shared"
    if shared.is_dir():
        for module in sorted(shared.iterdir()):
            src = module / "src"
            if not src.is_dir():
                continue
            for src_set in sorted(src.iterdir()):
                if src_set.is_dir() and src_set.name.endswith("Main"):
                    roots.append(src_set)
    return [r for r in roots if r.is_dir()]


def is_test_path(path):
    return any(part in TEST_SRC_DIRS for part in Path(path).parts)


def iter_source_files(roots=None):
    
    seen = set()
    for root in roots or scan_roots():
        for path in sorted(root.rglob("*")):
            if path.suffix not in SOURCE_EXTS or not path.is_file():
                continue
            parts = set(path.parts)
            if parts & SKIP_DIR_NAMES or is_test_path(path):
                continue
            if path in seen:
                continue
            seen.add(path)
            yield path


def rel(path):
    return Path(path).resolve().relative_to(REPO_ROOT).as_posix()


def _scan(text):
    
    out = []
    literals = []
    i = 0
    n = len(text)
    line = 1
    while i < n:
        ch = text[i]
        nxt = text[i + 1] if i + 1 < n else ""

        if ch == "/" and nxt == "/":
            while i < n and text[i] != "\n":
                out.append(" ")
                i += 1
            continue

        if ch == "/" and nxt == "*":
            out.append("  ")
            i += 2
            while i < n and not (text[i] == "*" and i + 1 < n and text[i + 1] == "/"):
                if text[i] == "\n":
                    out.append("\n")
                    line += 1
                else:
                    out.append(" ")
                i += 1
            if i < n:
                out.append("  ")
                i += 2
            continue

        if ch == '"' and text.startswith('"""', i):
            start_line = line
            start = i
            out.append("   ")
            i += 3
            while i < n and not text.startswith('"""', i):
                if text[i] == "\n":
                    out.append("\n")
                    line += 1
                else:
                    out.append(" ")
                i += 1
            if i < n:
                out.append("   ")
                i += 3
            literals.append({"line": start_line, "end": line, "value": text[start:i], "kind": "raw"})
            continue

        if ch in "\"'":
            quote = ch
            start_line = line
            start = i
            out.append(" ")
            i += 1
            while i < n:
                c = text[i]
                if c == "\\" and i + 1 < n:
                    out.append("  ")
                    i += 2
                    continue
                if c == quote:
                    out.append(" ")
                    i += 1
                    break
                if c == "\n":
                    out.append("\n")
                    line += 1
                else:
                    out.append(" ")
                i += 1
            kind = "char" if quote == "'" else "str"
            literals.append({"line": start_line, "end": line, "value": text[start:i], "kind": kind})
            continue

        if ch == "\n":
            line += 1
        out.append(ch)
        i += 1

    return "".join(out), literals


def code_projection(text):
    
    return _scan(text)[0]


def string_literals(text):
    
    return _scan(text)[1]


CJK_RE = re.compile(r"[\u3400-\u4dbf\u4e00-\u9fff\uf900-\ufaff]")


def has_cjk(value):
    return CJK_RE.search(value) is not None
