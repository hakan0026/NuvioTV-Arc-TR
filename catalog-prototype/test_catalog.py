import copy
import gzip
import json
from pathlib import Path
import tempfile
import unittest

from catalog import Invalid, current, lookup, make_record, norm, publish, sha, validate, verify_snapshot


def claim(value, qualifiers=None, rank='normal'):
    row = {'rank': rank, 'mainsnak': {'snaktype': 'value', 'datavalue': {'value': value}}}
    if qualifiers:
        row['qualifiers'] = {'P1545': [{'snaktype': 'value', 'datavalue': {'value': str(qualifiers)}}]}
    return row


def item(qid, imdb, tmdb, title, year, *, kind='movie', turkish=None, sitelink=None):
    prop = {'movie':'P4947', 'tv':'P4983', 'season':'P12558', 'episode':'P12559'}[kind]
    entity = {'id': qid, 'claims': {'P345':[claim(imdb)], prop:[claim(str(tmdb))],
              'P1476':[claim({'text':title, 'language':'en'})],
              'P577':[claim({'time':f'+{year}-01-01T00:00:00Z','precision':9})]},
              'labels':{'en':{'value':title}}}
    if turkish:
        entity['labels']['tr'] = {'value':turkish}
    if sitelink:
        entity['sitelinks'] = {'trwiki':{'title':sitelink}}
    return entity


# Minimal metadata fixture transcribed from the four cited Wikidata pages.
# These are not raw API responses; Turkish sitelinks are not certified release titles.
REAL = [item('Q374172','tt0012349',10098,'The Kid',1921,sitelink='The Kid (film, 1921)'),
        item('Q171048','tt0114709',862,'Toy Story',1995,sitelink='Oyuncak Hikâyesi'),
        item('Q156401','tt0120630',7443,'Chicken Run',2000,sitelink='Tavuklar Firarda'),
        item('Q113877606','tt22022452',1022789,'Inside Out 2',2024,sitelink='Ters Yüz 2')]


def synthetic_tv():
    tv = item('Q99990001','tt99990001',800,'Test Series',2020,kind='tv',turkish='Örnek Dizi')
    season = item('Q99990002','tt99990002',900,'Test Season',2020,kind='season')
    season['claims']['P179'] = [claim({'id':tv['id']},1)]
    episode = item('Q99990003','tt99990003',901,'Test Episode',2020,kind='episode')
    episode['claims']['P179'] = [claim({'id':tv['id']})]
    episode['claims']['P4908'] = [claim({'id':season['id']},2)]
    return [tv, season, episode]


class CatalogTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)/'snapshots'
        self.source = Path(self.temp.name)/'wikidata.json.gz'
        self.approved = {e['id'] for e in REAL}

    def build(self, values=None, approved=None):
        self.source.write_bytes(gzip.compress(('[\n'+',\n'.join(json.dumps(e) for e in (REAL if values is None else values))+'\n]\n').encode()))
        return publish(self.source, sha(self.source), self.approved if approved is None else approved, self.root, 'fixture-v1')

    def test_real_dates_and_names(self):
        report = self.build()
        rows, _ = verify_snapshot(current(self.root))
        self.assertEqual(report['counts'], {'movie':4,'tv':0,'season':0,'episode':0})
        for name, year, qid in [('The Kid',1921,'Q374172'),('Oyuncak Hikayesi',1995,'Q171048'),
                                ('Tavuklar Firarda',2000,'Q156401'),('Ters Yüz 2',2024,'Q113877606')]:
            self.assertEqual(lookup(rows,'movie',year,name), ('unique',qid))
            self.assertTrue((current(self.root)/f'{year}.gz').exists())
        self.assertEqual(report['tr_label_or_alias'],0)
        self.assertEqual(report['tr_sitelink'],4)
        self.assertEqual(lookup(rows,'movie',1980,'The Kid'),('missing',None))
        self.assertFalse((current(self.root)/'1980.gz').exists())

    def test_scope(self):
        self.assertEqual(self.build(REAL+synthetic_tv())['counts']['tv'],0)

    def test_tv_chain(self):
        data=synthetic_tv()
        report=self.build(data,{r['id'] for r in data})
        self.assertEqual(report['counts'], {'movie':0,'tv':1,'season':1,'episode':1})
        rows,_=verify_snapshot(current(self.root))
        self.assertEqual(lookup(rows,'tv',2020,'ornek dizi'),('unique','Q99990001'))
        self.assertEqual(lookup(rows,'movie',2020,'ornek dizi'),('missing',None))

    def test_wrong_episode_parent(self):
        data=synthetic_tv()
        data[2]['claims']['P179']=[claim({'id':'Q99999999'})]
        with self.assertRaises(Invalid): self.build(data,{r['id'] for r in data})

    def test_episode_number_conflict(self):
        data=synthetic_tv()
        dup=copy.deepcopy(data[-1]); dup['id']='Q99990004';dup['claims']['P345']=[claim('tt99990004')];dup['claims']['P12559']=[claim('902')]
        data.append(dup)
        with self.assertRaises(Invalid): self.build(data,{r['id'] for r in data})

    def test_duplicate_id_rejected(self):
        data=copy.deepcopy(REAL)
        data[1]['claims']['P345']=data[0]['claims']['P345']
        with self.assertRaises(Invalid): self.build(data)

    def test_typed_tmdb(self):
        data=synthetic_tv(); data[0]['claims']['P4983']=[claim('862')]
        self.assertEqual(len(validate([make_record(e) for e in REAL+data])),7)

    def test_remake_and_ambiguity(self):
        data=[item('Q99990001','tt99990001',1,'Same Name',1980),item('Q99990002','tt99990002',2,'Same Name',2020)]
        rows=validate([make_record(e) for e in data])
        self.assertEqual(lookup(rows,'movie',1980,'Same Name'),('unique','Q99990001'))
        data.append(item('Q99990003','tt99990003',3,'Same Name',2020))
        rows=validate([make_record(e) for e in data])
        self.assertEqual(lookup(rows,'movie',2020,'Same Name'),('ambiguous',None))

    def test_turkish_alias(self):
        data=copy.deepcopy(REAL[1]); data['aliases']={'tr':[{'value':'Işık, Çığ ve Öykü'}]}
        row=make_record(data)
        self.assertEqual(lookup([row],'movie',1995,'ISIK CIG VE OYKU'),('unique',row['qid']))
        self.assertEqual(norm('İŞIK'), norm('ışık'))

    def test_preserve_on_partial(self):
        self.build(); before=current(self.root)
        with self.assertRaises(Invalid): self.build(REAL[:-1])
        self.assertEqual(current(self.root),before)
        with self.assertRaises(Invalid): self.build(REAL[:-1],{e['id'] for e in REAL[:-1]})
        self.assertEqual(current(self.root),before)

    def test_preserve_on_corruption(self):
        self.build(); before=current(self.root)
        self.source.write_bytes(gzip.compress(b'[\n{'))
        with self.assertRaises(Invalid): publish(self.source,sha(self.source),self.approved,self.root,'bad')
        with self.assertRaises(Invalid): publish(self.source,'0'*64,self.approved,self.root,'bad')
        self.assertEqual(current(self.root),before)

    def test_preserve_on_changed_id_or_names(self):
        self.build(); before=current(self.root)
        changed=copy.deepcopy(REAL);changed[0]['claims']['P4947']=[claim('999')]
        with self.assertRaises(Invalid): self.build(changed)
        changed=copy.deepcopy(REAL);del changed[1]['sitelinks']
        with self.assertRaises(Invalid): self.build(changed)
        self.assertEqual(current(self.root),before)

    def test_update_adds_and_retains(self):
        self.build();before=current(self.root)
        updated=copy.deepcopy(REAL);updated[1]['aliases']={'tr':[{'value':'Oyuncak Hikayesi'}]}
        report=self.build(updated)
        self.assertEqual(report['tr_label_or_alias'],1)
        self.assertNotEqual(current(self.root),before)
        self.assertTrue(before.exists())
        self.assertEqual(self.build(updated),report)

    def test_missing_conflicting_fields(self):
        e=copy.deepcopy(REAL[0]);e['claims']['P345'].append(claim('tt9999999'))
        with self.assertRaises(Invalid): make_record(e)
        e=copy.deepcopy(REAL[0]);del e['claims']['P577']
        with self.assertRaises(Invalid): make_record(e)

    def test_snapshot_tamper(self):
        self.build();p=current(self.root);(p/'2000.gz').write_bytes(b'wrong')
        with self.assertRaises(Invalid): verify_snapshot(p)

    def test_missing_source(self):
        self.build();before=current(self.root);self.source.unlink()
        with self.assertRaises(OSError): publish(self.source,'0'*64,self.approved,self.root,'missing')
        self.assertEqual(current(self.root),before)

if __name__=='__main__': unittest.main()
