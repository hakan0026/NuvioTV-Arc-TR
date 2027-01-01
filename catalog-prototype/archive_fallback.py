"""Read-only recovery check for standalone bibliographic backup archives.

Selects the first intact, explicitly pinned backup. Never modifies app assets,
writes a lookup index, downloads media, or activates a catalog in a running app.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import zipfile

from catalog import Invalid, sha

DIGEST = re.compile(r"[a-f0-9]{64}\Z")
MAX_FILE = 100 * 1024 * 1024


def verify_archive(path, expected_sha):
    path = Path(path)
    if not DIGEST.fullmatch(expected_sha) or sha(path) != expected_sha:
        raise Invalid("archive digest mismatch")
    with zipfile.ZipFile(path) as archive:
        infos = archive.infolist()
        if len({i.filename for i in infos}) != len(infos):
            raise Invalid("duplicate archive member")
        if any(i.file_size > MAX_FILE for i in infos):
            raise Invalid("archive member exceeds size limit")
        pointer = archive.read("snapshots/CURRENT").decode("ascii").strip()
        if not DIGEST.fullmatch(pointer):
            raise Invalid("invalid snapshot pointer")
        prefix = "snapshots/" + pointer + "/"
        payload = archive.read(prefix + "manifest.json")
        if hashlib.sha256(payload).hexdigest() != pointer:
            raise Invalid("manifest digest mismatch")
        manifest = json.loads(payload)
        files = manifest["files"]
        if not isinstance(files, dict) or "records.json" not in files:
            raise Invalid("records receipt missing")
        years = manifest["year_rows"]
        if any(y + ".gz" not in files for y in years):
            raise Invalid("year receipt missing")
        for name, digest in files.items():
            if not isinstance(name, str) or Path(name).name != name or not DIGEST.fullmatch(digest):
                raise Invalid("invalid file receipt")
            if hashlib.sha256(archive.read(prefix + name)).hexdigest() != digest:
                raise Invalid("snapshot member digest mismatch")
        counts = manifest["counts"]
        records = json.loads(archive.read(prefix + "records.json"))
        if sum(counts.values()) != len(records):
            raise Invalid("record count mismatch")
    return {"snapshot": pointer, "counts": counts, "year_files": len(years)}


def select_backup(candidates):
    """Check caller-pinned candidates in order; do not alter any files."""
    failures = []
    for path, digest in candidates:
        try:
            checked = verify_archive(path, digest)
            return {"status": "verified_backup", "archive": Path(path).name,
                    "fallback_used": bool(failures), "failures": failures, **checked}
        except (OSError, ValueError, KeyError, TypeError, AttributeError,
                UnicodeError, zipfile.BadZipFile, RuntimeError):
            failures.append(Path(path).name)
    return {"status": "unavailable", "failures": failures}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--candidate", nargs=2, action="append", required=True,
                        metavar=("ZIP", "SHA256"))
    args = parser.parse_args()
    result = select_backup(args.candidate)
    print(json.dumps(result, indent=2))
    raise SystemExit(0 if result["status"] == "verified_backup" else 1)
