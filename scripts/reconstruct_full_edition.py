#!/usr/bin/env python3
"""Reconstruct a full project from its base ZIP and text-only overlay."""
import argparse
import base64
import hashlib
import json
import os
import stat
import sys
import tempfile
import zipfile
from pathlib import Path, PurePosixPath

FORMAT = "nexustech-full-edition-overlay-v1"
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


def inventory_digest(root):
    files = []
    for current, dirs, names in os.walk(root, followlinks=False):
        dirs.sort(); names.sort()
        for d in dirs:
            if (Path(current) / d).is_symlink():
                fail(f"symlink in reconstructed tree: {Path(current) / d}")
        for name in names:
            path = Path(current) / name
            if path.is_symlink() or not path.is_file():
                fail(f"non-regular reconstructed file: {path}")
            rel = path.relative_to(root).as_posix()
            data = path.read_bytes()
            mode = 0o755 if path.stat().st_mode & 0o111 else 0o644
            files.append((rel, len(data), hashlib.sha256(data).hexdigest(), mode))
            if len(files) > MAX_FILES:
                fail("reconstructed project exceeds file-count limit")
    h = hashlib.sha256()
    for rel, size, digest, mode in sorted(files):
        h.update(rel.encode("utf-8")); h.update(b"\0")
        h.update(str(size).encode("ascii")); h.update(b"\0")
        h.update(digest.encode("ascii")); h.update(b"\0")
        h.update(oct(mode).encode("ascii")); h.update(b"\n")
    return len(files), h.hexdigest()


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--base-zip", required=True, type=Path)
    ap.add_argument("--overlay", required=True, type=Path)
    ap.add_argument("--output-directory", required=True, type=Path)
    args = ap.parse_args()
    base = args.base_zip.resolve()
    overlay_path = args.overlay.resolve()
    destination = args.output_directory.absolute()
    parent = destination.parent.resolve()
    destination = parent / destination.name
    if not base.is_file() or not zipfile.is_zipfile(base):
        fail(f"base ZIP is missing or invalid: {base}")
    if not overlay_path.is_file():
        fail(f"overlay file is missing: {overlay_path}")
    if destination.exists():
        fail(f"refusing to overwrite existing destination: {destination}")
    try:
        document = json.loads(overlay_path.read_text(encoding="utf-8"))
    except (OSError, UnicodeError, json.JSONDecodeError) as exc:
        fail(f"overlay is not valid UTF-8 JSON: {exc}")
    if not isinstance(document, dict) or document.get("format") != FORMAT:
        fail("unsupported overlay format")
    if not str(document.get("status", "")).startswith("WIP"):
        fail("overlay must be explicitly marked WIP")
    base_meta = document.get("base_zip")
    actual_base_hash = hashlib.sha256(base.read_bytes()).hexdigest()
    if not isinstance(base_meta, dict) or base_meta.get("sha256") != actual_base_hash:
        fail("base ZIP SHA-256 does not match overlay")
    entries = document.get("entries")
    if not isinstance(entries, list) or document.get("entry_count") != len(entries) or len(entries) > MAX_FILES:
        fail("overlay entry count is invalid")
    expected = document.get("expected_project")
    if not isinstance(expected, dict) or isinstance(expected.get("file_count"), bool) or not isinstance(expected.get("file_count"), int) or not isinstance(expected.get("inventory_sha256"), str):
        fail("overlay project manifest is invalid")

    # Validate all paths and payloads before creating any output.
    parsed, seen = [], set()
    for item in entries:
        if not isinstance(item, dict):
            fail("overlay entry is not an object")
        rel = safe_relpath(item.get("path"))
        if rel in seen:
            fail(f"duplicate overlay path: {rel}")
        seen.add(rel)
        try:
            raw = base64.b64decode(item.get("data_b64", ""), validate=True)
        except (ValueError, TypeError) as exc:
            fail(f"invalid base64 payload for {rel}: {exc}")
        if isinstance(item.get("size"), bool) or not isinstance(item.get("size"), int) or item["size"] != len(raw):
            fail(f"size mismatch for {rel}")
        if not isinstance(item.get("sha256"), str) or hashlib.sha256(raw).hexdigest() != item["sha256"]:
            fail(f"SHA-256 mismatch for {rel}")
        mode = item.get("mode")
        if mode not in (0o644, 0o755):
            fail(f"unsupported file mode for {rel}")
        parsed.append((rel, raw, mode))
    if sum(len(raw) for _rel, raw, _mode in parsed) > MAX_UNCOMPRESSED:
        fail("overlay exceeds uncompressed size limit")

    parent.mkdir(parents=True, exist_ok=True)
    stage = Path(tempfile.mkdtemp(prefix=".nexus-reconstruct-", dir=str(parent)))
    try:
        try:
            with zipfile.ZipFile(base) as zf:
                infos = zf.infolist()
                if len(infos) > MAX_FILES:
                    fail(f"base ZIP contains too many entries ({len(infos)})")
                seen_zip, total = set(), 0
                for info in infos:
                    name = info.filename[:-1] if info.is_dir() and info.filename.endswith("/") else info.filename
                    if not name:
                        continue
                    rel = safe_relpath(name)
                    if rel in seen_zip:
                        fail(f"duplicate ZIP path: {rel}")
                    seen_zip.add(rel)
                    mode = info.external_attr >> 16
                    file_type = stat.S_IFMT(mode)
                    if stat.S_ISLNK(mode) or (file_type and file_type not in (stat.S_IFREG, stat.S_IFDIR)):
                        fail(f"unsupported non-regular ZIP entry: {rel}")
                    if info.is_dir():
                        (stage / rel).mkdir(parents=True, exist_ok=True)
                        continue
                    if info.flag_bits & 1:
                        fail(f"encrypted ZIP entry is unsupported: {rel}")
                    total += info.file_size
                    if total > MAX_UNCOMPRESSED:
                        fail("base ZIP exceeds uncompressed size limit")
                    target = stage / rel
                    target.parent.mkdir(parents=True, exist_ok=True)
                    data = zf.read(info)
                    with target.open("xb") as stream:
                        stream.write(data)
                    executable = bool(mode & 0o111)
                    target.chmod(0o755 if executable else 0o644)
        except (zipfile.BadZipFile, OSError, RuntimeError) as exc:
            fail(f"cannot safely extract base ZIP: {exc}")

        for rel, raw, mode in parsed:
            target = stage / rel
            # Parent components must remain real directories within the fresh stage.
            if target.is_symlink() or any((stage / p).is_symlink() for p in PurePosixPath(rel).parents if str(p) != "."):
                fail(f"overlay path traverses a symlink: {rel}")
            target.parent.mkdir(parents=True, exist_ok=True)
            if target.exists() and not target.is_file():
                fail(f"overlay would overwrite a non-file: {rel}")
            with target.open("wb") as stream:
                stream.write(raw)
            target.chmod(mode)

        count, digest = inventory_digest(stage)
        if count != expected["file_count"] or digest != expected["inventory_sha256"]:
            fail(f"reconstructed project manifest mismatch (files={count}, sha256={digest})")
        # Atomic publication into a previously absent destination; never replace/delete existing data.
        stage.rename(destination)
    except BaseException:
        # Leave any diagnostic stage in place rather than deleting files automatically.
        raise
    print(f"Reconstruction validated: {count} files; inventory SHA-256 {digest}")
    print(f"Project: {destination}")
    print("WIP only; no publication or release performed.")


if __name__ == "__main__":
    main()
