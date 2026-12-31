"""New acquisition tests only; existing catalog tests not repeated here."""
import copy
from email.message import Message
import io
from http.client import IncompleteRead
import json
from pathlib import Path
import tempfile
import unittest
from urllib.error import HTTPError, URLError

from catalog import current, Invalid, verify_snapshot
from refresh import refresh, plan_items, NoRedirect
from test_catalog import REAL


class Response(io.BytesIO):
    def __init__(self, raw, mime='application/json', length=None):
        super().__init__(raw)
        self.status = 200
        self.headers = Message()
        self.headers['Content-Type'] = mime
        self.headers['Content-Length'] = str(len(raw) if length is None else length)


class Fake:
    def __init__(self, rows, fault=None):
        self.rows = {e['id']: e for e in rows}
        self.fault = fault
        self.calls = []

    def open(self, req, timeout):
        self.calls.append(req.full_url)
        qid = req.full_url.split('/')[-1].split('.')[0]
        if self.fault:
            f = self.fault(qid)
            if f is not None:
                return f
        row = copy.deepcopy(self.rows[qid])
        row.update(type='item', lastrevid=123)
        return Response(json.dumps({'entities': {qid: row}}).encode())


class RefreshTest(unittest.TestCase):
    def setUp(self):
        d = tempfile.TemporaryDirectory()
        self.addCleanup(d.cleanup)
        self.root = Path(d.name)
        self.rows = copy.deepcopy(REAL)
        self.plan = {'scope': 'authorized-personal-collection', 'items': [{'qid': e['id'], 'revision': 123} for e in self.rows]}

    def test_success(self):
        f = Fake(self.rows)
        result = refresh(self.plan, self.root, f)
        self.assertTrue(result['published'])
        self.assertEqual(result['catalog']['counts']['movie'], 4)
        self.assertEqual(len(f.calls), 4)
        self.assertTrue(all(x.startswith('https://www.wikidata.org/wiki/Special:EntityData/') and x.endswith('.json?revision=123') for x in f.calls))
        self.assertTrue(all(x['status'] == 'downloaded' and x['http'] == 200 and x['bytes'] > 0 for x in result['downloads']))
        verify_snapshot(current(self.root))

    def test_reject_scope(self):
        for plan in ({}, {'scope':'authorized-personal-collection','items':[]}, {'scope':'authorized-personal-collection','items':[{'qid':'https://other.test','revision':123}]}, {'scope':'authorized-personal-collection','items':self.plan['items']*2}):
            with self.assertRaises(Invalid): plan_items(plan)

    def assert_preserved(self, fault, category, http=None):
        self.assertTrue(refresh(self.plan,self.root,Fake(self.rows))['published'])
        before = current(self.root)
        result = refresh(self.plan,self.root,Fake(self.rows,fault))
        self.assertFalse(result['published'])
        self.assertEqual(result['downloads'][-1]['error_category'],category)
        self.assertEqual(result['downloads'][-1]['http'], http)
        self.assertEqual(current(self.root),before)
        verify_snapshot(before)

    def test_http_302(self):
        def fault(qid): raise HTTPError('https://www.wikidata.org',302,'redirect',{},None)
        self.assert_preserved(fault,'HTTPError',302)
        self.assertIsNone(NoRedirect().redirect_request(None,None,302,'',{},'https://invalid.test'))

    def test_timeout(self):
        def fault(qid): raise URLError('timeout')
        self.assert_preserved(fault,'URLError')

    def test_wrong_type(self):
        self.assert_preserved(lambda q: Response(b'<html>', 'text/html'),'Invalid',200)

    def test_bad_revision(self):
        def fault(q):
            e=copy.deepcopy(next(r for r in self.rows if r['id']==q)); e.update(type='item',lastrevid=124)
            return Response(json.dumps({'entities':{q:e}}).encode())
        self.assert_preserved(fault,'Invalid',200)

    def test_partial_response(self):
        self.assert_preserved(lambda q: Response(b'{}',length=100),'Invalid',200)

    def test_incomplete_read(self):
        def fault(q): raise IncompleteRead(b'partial', 200)
        self.assert_preserved(fault,'IncompleteRead')

    def test_bad_body(self):
        self.assert_preserved(lambda q: Response(b'{'),'JSONDecodeError',200)

    def test_failed_second_download(self):
        self.assertTrue(refresh(self.plan,self.root,Fake(self.rows))['published'])
        before=current(self.root)
        second=sorted(r['id'] for r in self.rows)[1]
        def fault(q):
            if q == second: raise HTTPError('https://www.wikidata.org',503,'unavailable',{},None)
        result=refresh(self.plan,self.root,Fake(self.rows,fault))
        self.assertFalse(result['published'])
        self.assertEqual([r['status'] for r in result['downloads']],['downloaded','failed'])
        self.assertEqual(current(self.root),before)

    def test_valid_download_but_conflict(self):
        self.assertTrue(refresh(self.plan,self.root,Fake(self.rows))['published'])
        before=current(self.root)
        rows=copy.deepcopy(self.rows);rows[0]['claims']['P345']=rows[1]['claims']['P345']
        result=refresh(self.plan,self.root,Fake(rows))
        self.assertFalse(result['published'])
        self.assertTrue(all(r['status']=='downloaded' for r in result['downloads']))
        self.assertEqual(current(self.root),before)


if __name__ == '__main__': unittest.main()
