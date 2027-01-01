"""Synthetic archive recovery tests; no app integration."""
import hashlib
import json
from pathlib import Path
import tempfile
import unittest
import zipfile

from archive_fallback import select_backup
from catalog import sha


class BackupTests(unittest.TestCase):
    def make(self, directory, name, corrupt=False):
        records = b'[{"kind":"movie"}]'
        year = b"test year file"
        manifest = json.dumps({"counts":{"movie":1},"year_rows":{"2000":1},
            "files":{"records.json":hashlib.sha256(records).hexdigest(),
                     "2000.gz":hashlib.sha256(year).hexdigest()}}).encode()
        pointer = hashlib.sha256(manifest).hexdigest()
        prefix = "snapshots/" + pointer + "/"
        path = directory / name
        with zipfile.ZipFile(path, "w") as z:
            z.writestr("snapshots/CURRENT", pointer)
            z.writestr(prefix+"manifest.json", manifest)
            z.writestr(prefix+"records.json", records)
            z.writestr(prefix+"2000.gz", b"corrupt" if corrupt else year)
        return path, sha(path)

    def test_valid_preferred(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            a, b = self.make(root,"a.zip"), self.make(root,"b.zip")
            self.assertEqual(select_backup([a,b])["archive"], "a.zip")

    def test_missing_preferred(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            b = self.make(root,"b.zip")
            r = select_backup([(root/"missing.zip","0"*64),b])
            self.assertTrue(r["fallback_used"])
            self.assertEqual(r["archive"],"b.zip")

    def test_wrong_archive_digest(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            a,b = self.make(root,"a.zip"),self.make(root,"b.zip")
            self.assertEqual(select_backup([(a[0],"0"*64),b])["archive"],"b.zip")

    def test_bad_member_with_pinned_zip(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            a,b = self.make(root,"a.zip",True),self.make(root,"b.zip")
            self.assertEqual(select_backup([a,b])["archive"],"b.zip")

    def test_none_available(self):
        with tempfile.TemporaryDirectory() as d:
            a = self.make(Path(d),"a.zip",True)
            self.assertEqual(select_backup([a])["status"],"unavailable")

    def test_inputs_unchanged(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            a,b = self.make(root,"a.zip",True),self.make(root,"b.zip")
            before = {f.name:sha(f) for f in root.iterdir()}
            select_backup([a,b])
            self.assertEqual(before,{f.name:sha(f) for f in root.iterdir()})


if __name__ == "__main__":
    unittest.main()
