"""Read-only inspection of a standalone bibliographic snapshot.

Reports aggregate field compatibility, not a converted media index.
Does not read or modify app assets, call providers, or resolve media URLs.
"""
import argparse
import collections
import json
from pathlib import Path
import unicodedata

from catalog import Invalid, IMDB, NUM, QID, norm, sha, validate_id, verify_snapshot


def comparison_normalize(value):
    """Compare normalization behavior; no production lookup output."""
    value = unicodedata.normalize("NFD", value).lower().replace("ı", "i")
    return " ".join("".join(c if c.isalnum() else " " for c in value
                           if not unicodedata.category(c).startswith("M")).split())


def inspect_records(records):
    counts = collections.Counter()
    for record in records:
        counts["records"] += 1
        kind = record["kind"]
        counts[kind] += 1
        validate_id(record["qid"], QID)
        imdb = validate_id(record["imdb"], IMDB)
        tmdb = validate_id(record["tmdb"], NUM)
        counts["uint32_id_values"] += int(0 < int(imdb[2:]) <= 0xffffffff
                                         and 0 < int(tmdb) <= 0xffffffff)
        if kind not in ("movie", "tv"):
            continue
        year = record["year"]
        if type(year) is not int or not 1870 <= year <= 2100:
            raise Invalid("invalid year")
        counts["valid_year"] += 1
        for role, names in record["names"].items():
            if not isinstance(names, list):
                raise Invalid("invalid names")
            if names and role in ("tr", "tr_alias"):
                counts[role + "_records"] += 1
            for name in names:
                if not isinstance(name, str) or not name.strip() or any(c in name for c in "\r\n\t"):
                    raise Invalid("invalid name")
                counts["name_values"] += 1
                counts["normalization_diff"] += int(norm(name) != comparison_normalize(name))
    return dict(counts)


def audit(folder, expected_manifest_sha):
    """Reject absent/changed metadata rather than claiming validation succeeded."""
    try:
        folder = Path(folder)
        if folder.name != expected_manifest_sha or sha(folder / "manifest.json") != expected_manifest_sha:
            raise Invalid("manifest digest mismatch")
        records, manifest = verify_snapshot(folder)
        # All declared year files must be present and included in checksums.
        years = {str(r["year"]) for r in records if r["kind"] in ("movie", "tv")}
        declared = set(manifest["year_rows"])
        for year in declared:
            if year + ".gz" not in manifest["files"]:
                raise Invalid("missing declared year checksum")
        result = inspect_records(records)
        if any(result.get(k, 0) != v for k, v in manifest["counts"].items()):
            raise Invalid("manifest count mismatch")
        return {"status": "verified", "metrics": result,
                "declared_year_files": len(declared),
                "years_without_file": sorted(years - declared),
                "scope": "standalone read-only audit; no Android runtime integration"}
    except (OSError, ValueError, KeyError, TypeError, AttributeError):
        return {"status": "unavailable", "scope": "standalone read-only audit"}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("snapshot", type=Path)
    parser.add_argument("manifest_sha")
    args = parser.parse_args()
    result = audit(args.snapshot, args.manifest_sha)
    print(json.dumps(result, ensure_ascii=False, indent=2))
    raise SystemExit(0 if result["status"] == "verified" else 1)
