"""Independent synthetic tests; no Android runtime or media access."""
import gzip
import json
from pathlib import Path
import tempfile
import unittest

from catalog import Invalid, lookup, sha, write_json
from schema_audit import audit, comparison_normalize, inspect_records


def entry(qid="Q1", year=1902, imdb="tt0000001", tmdb="1", name="Çığ Öyküsü"):
    return {"qid": qid, "year": year, "kind": "movie", "imdb": imdb,
            "tmdb": tmdb, "names": {"tr": [name], "tr_alias": ["Eski Öykü"]}}


class AuditTests(unittest.TestCase):
    def fixture(self, parent, records=None):
        records = records if records is not None else [entry()]
        stage = parent / "stage"
        stage.mkdir()
        write_json(stage / "records.json", records)
        (stage / "1902.gz").write_bytes(gzip.compress(b"movie\tcig oykusu\tQ1\n"))
        manifest = {"counts": {"movie": len(records), "tv": 0, "season": 0, "episode": 0},
                    "year_rows": {"1902": 1}, "files": {p.name: sha(p) for p in stage.iterdir()}}
        write_json(stage / "manifest.json", manifest)
        digest = sha(stage / "manifest.json")
        folder = parent / digest
        stage.rename(folder)
        return folder, digest

    def test_turkish_normalization(self):
        self.assertEqual(comparison_normalize("Çığ Öyküsü İŞ"), "cig oykusu is")

    def test_old_title_and_alias(self):
        rec = entry()
        self.assertEqual(lookup([rec], "movie", 1902, "Eski Öykü"), ("unique", "Q1"))
        self.assertEqual(inspect_records([rec])["tr_alias_records"], 1)

    def test_same_name_different_year(self):
        records = [entry(), entry("Q2", 2000, "tt0000002", "2")]
        self.assertEqual(lookup(records, "movie", 1902, "Çığ Öyküsü"), ("unique", "Q1"))
        self.assertEqual(lookup(records, "movie", 2000, "Çığ Öyküsü"), ("unique", "Q2"))

    def test_same_name_same_year(self):
        records = [entry(), entry("Q2", 1902, "tt0000002", "2")]
        self.assertEqual(lookup(records, "movie", 1902, "Çığ Öyküsü"), ("ambiguous", None))

    def test_missing_year_file(self):
        with tempfile.TemporaryDirectory() as d:
            folder, digest = self.fixture(Path(d))
            (folder / "1902.gz").unlink()
            self.assertEqual(audit(folder, digest)["status"], "unavailable")

    def test_corrupt_year_file(self):
        with tempfile.TemporaryDirectory() as d:
            folder, digest = self.fixture(Path(d))
            (folder / "1902.gz").write_bytes(b"not valid gzip")
            self.assertEqual(audit(folder, digest)["status"], "unavailable")

    def test_manifest_mismatch(self):
        with tempfile.TemporaryDirectory() as d:
            folder, digest = self.fixture(Path(d))
            (folder / "manifest.json").write_text("{}")
            self.assertEqual(audit(folder, digest)["status"], "unavailable")

    def test_valid_snapshot(self):
        with tempfile.TemporaryDirectory() as d:
            folder, digest = self.fixture(Path(d))
            before = {p.name: sha(p) for p in folder.iterdir()}
            self.assertEqual(audit(folder, digest)["status"], "verified")
            self.assertEqual(before, {p.name: sha(p) for p in folder.iterdir()})

    def test_conflicting_id(self):
        with tempfile.TemporaryDirectory() as d:
            folder, digest = self.fixture(Path(d), [entry(), entry("Q2", 1902)])
            self.assertEqual(audit(folder, digest)["status"], "unavailable")

    def test_invalid_year(self):
        with self.assertRaises(Invalid):
            inspect_records([entry(year=0)])


if __name__ == "__main__":
    unittest.main()
