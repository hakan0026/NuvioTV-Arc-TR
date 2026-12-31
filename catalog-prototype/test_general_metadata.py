import copy
from pathlib import Path
import tempfile
import unittest
from catalog import current, Invalid
from general_metadata import build
from test_catalog import REAL, synthetic_tv
from test_refresh import Fake

class GeneralTests(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory(); self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)/'bibliographic-snapshots'
        self.rows = copy.deepcopy(REAL) + synthetic_tv()
        self.plan = {'scope':'cc0-bibliographic','items':[{'qid':e['id'],'revision':123} for e in self.rows]}
    def test_separate_scope(self):
        wrong = dict(self.plan, scope='authorized-personal-collection')
        with self.assertRaises(Invalid): build(wrong,self.root,Fake(self.rows))
        with self.assertRaises(Invalid): build(self.plan,self.root.parent/'app'/'bibliographic-snapshots',Fake(self.rows))
    def test_metrics_and_preservation(self):
        result = build(self.plan,self.root,Fake(self.rows))
        self.assertTrue(result['published'])
        self.assertEqual(result['metrics']['identity_counts'],{'movie':4,'tv':1,'season':1,'episode':1})
        self.assertEqual(result['metrics']['year_counts']['2000'],{'movie':1,'tv':0})
        self.assertEqual(result['metrics']['year_counts']['2020'],{'movie':0,'tv':1})
        before = current(self.root)
        # Missing parent, even if it has valid network response, is rejected.
        rows = copy.deepcopy(self.rows); rows[-1]['claims']['P179'][0]['mainsnak']['datavalue']['value']['id']='Q99999999'
        self.assertFalse(build(self.plan,self.root,Fake(rows))['published'])
        self.assertEqual(current(self.root),before)
    def test_missing_previous_record(self):
        self.assertTrue(build(self.plan,self.root,Fake(self.rows))['published'])
        before=current(self.root)
        self.assertFalse(build(dict(self.plan,items=self.plan['items'][:-1]),self.root,Fake(self.rows))['published'])
        self.assertEqual(current(self.root),before)

if __name__=='__main__': unittest.main()
