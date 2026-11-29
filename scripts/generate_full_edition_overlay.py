#!/usr/bin/env python3
"""Create a text-only, hash-verified overlay for the NexusTech WIP project."""
import argparse
import base64
import hashlib
import json
import os
import stat
import sys
import zipfile
from pathlib import Path, PurePosixPath

FORMAT = "nexustech-full-edition-overlay-v1"
IGNORED_PARTS = {".git", ".gradle", "build", "evidence", "run", "logs", "__pycache__"}
MAX_FILES = 50000
MAX_UNCOMPRESSED = 2 * 1024 * 1024 * 1024


def fail(message):
    raise SystemExit(f"ERROR: {message}")


def safe_relpath(raw):
    if not isinstance(raw, str) or not raw or "\\" in raw or "\x00" in raw:
        fail(f"unsafe path: {raw!r}")
    p = PurePosixPath(raw)
    if p.is_absolute() or any(part in ("", ".", "..") for part in p.parts):
        fail(f"unsafe path: {raw!r}")
    if p.parts and (":" in p.parts[0] or p.parts[0].startswith("~")):
        fail(f"unsafe path: {raw!r}")
    normalized = p.as_posix()
    if normalized != raw:
        fail(f"non-canonical path: {raw!r}")
    return normalized


def archive_files(zf):
    infos = zf.infolist()
    if len(infos) > MAX_FILES:
        fail(f"base ZIP contains too many entries ({len(infos)})")
    seen, files, total = set(), {}, 0
    for info in infos:
        name = info.filename[:-1] if info.is_dir() and info.filename.endswith("/") else info.filename
        if not name:
            continue
        name = safe_relpath(name)
        if name in seen:
            fail(f"duplicate ZIP path: {name}")
        seen.add(name)
        mode = info.external_attr >> 16
        file_type = stat.S_IFMT(mode)
        if stat.S_ISLNK(mode) or (file_type and file_type not in (stat.S_IFREG, stat.S_IFDIR)):
            fail(f"unsupported non-regular ZIP entry: {name}")
        if info.is_dir():
            continue
        if info.flag_bits & 1:
            fail(f"encrypted ZIP entry is unsupported: {name}")
        total += info.file_size
        if total > MAX_UNCOMPRESSED:
            fail("base ZIP exceeds uncompressed size limit")
        executable = bool(mode & 0o111)
        files[name] = (hashlib.sha256(zf.read(info)).hexdigest(), info.file_size, 0o755 if executable else 0o644)
    return files


def ignored(rel):
    return any(part in IGNORED_PARTS for part in PurePosixPath(rel).parts)


def tree_files(root):
    result = {}
    for current, dirs, filenames in os.walk(root, followlinks=False):
        dirs[:] = sorted(d for d in dirs if d not in IGNORED_PARTS)
        for dirname in dirs:
            dpath = Path(current) / dirname
            if dpath.is_symlink():
                fail(f"symlink in source tree is not allowed: {dpath}")
        for filename in sorted(filenames):
            path = Path(current) / filename
            rel = path.relative_to(root).as_posix()
            if ignored(rel):
                continue
            if path.is_symlink() or not path.is_file():
                fail(f"non-regular source file is not allowed: {rel}")
            safe_relpath(rel)
            data = path.read_bytes()
            mode = 0o755 if path.stat().st_mode & 0o111 else 0o644
            result[rel] = (data, hashlib.sha256(data).hexdigest(), mode)
            if len(result) > MAX_FILES:
                fail(f"source tree contains too many files ({len(result)})")
    return result


def inventory_digest(files):
    h = hashlib.sha256()
    for rel in sorted(files):
        data, digest, mode = files[rel]
        h.update(rel.encode("utf-8")); h.update(b"\0")
        h.update(str(len(data)).encode("ascii")); h.update(b"\0")
        h.update(digest.encode("ascii")); h.update(b"\0")
        h.update(oct(mode).encode("ascii")); h.update(b"\n")
    return h.hexdigest()


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--base-zip", required=True, type=Path)
    ap.add_argument("--full-project", required=True, type=Path)
    ap.add_argument("--output", required=True, type=Path)
    args = ap.parse_args()
    base_path, source, output = args.base_zip.resolve(), args.full_project.resolve(), args.output
    if not base_path.is_file() or not zipfile.is_zipfile(base_path):
        fail(f"base ZIP is missing or invalid: {base_path}")
    if not source.is_dir():
        fail(f"full project directory is missing: {source}")
    if output.exists():
        fail(f"refusing to overwrite existing output: {output}")

    try:
        with zipfile.ZipFile(base_path) as zf:
            base = archive_files(zf)
    except (zipfile.BadZipFile, OSError, RuntimeError) as exc:
        fail(f"cannot read base ZIP: {exc}")
    current = tree_files(source)
    if sum(len(value[0]) for value in current.values()) > MAX_UNCOMPRESSED:
        fail("source tree exceeds uncompressed size limit")
    removed = sorted(set(base) - set(current))
    if removed:
        fail("source is missing base files; removals are forbidden (first: " + ", ".join(removed[:10]) + ")")

    entries = []
    for rel in sorted(current):
        data, digest, mode = current[rel]
        if rel in base and base[rel] == (digest, len(data), mode):
            continue
        entries.append({"path": rel, "size": len(data), "sha256": digest,
                        "mode": mode, "data_b64": base64.b64encode(data).decode("ascii")})
    envelope = {
        "format": FORMAT,
        "status": "WIP - unpublished; generated from current full-edition source",
        "base_zip": {"name": base_path.name, "sha256": hashlib.sha256(base_path.read_bytes()).hexdigest()},
        "expected_project": {"file_count": len(current), "inventory_sha256": inventory_digest(current)},
        "entry_count": len(entries),
        "entries": entries,
    }
    payload = (json.dumps(envelope, ensure_ascii=False, sort_keys=True, separators=(",", ":")) + "\n").encode("utf-8")
    output.parent.mkdir(parents=True, exist_ok=True)
    try:
        with output.open("xb") as stream:
            stream.write(payload)
    except FileExistsError:
        fail(f"refusing to overwrite existing output: {output}")
    except OSError as exc:
        fail(f"cannot write output: {exc}")
    print(f"Overlay generated (WIP): {len(entries)} changed/new files; {len(payload)} text bytes; base SHA-256 {envelope['base_zip']['sha256']}")
    print(f"Output: {output}")
    print("No deletions are represented; ignored cache/build/evidence directories are excluded.")


if __name__ == "__main__":
    main()
