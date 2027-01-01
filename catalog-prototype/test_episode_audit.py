import copy
import unittest

from catalog import Invalid, lookup, make_record, validate
from episode_audit import episode_audit
from test_catalog import claim, item


def fixtures():
    movie = item('Q99991001','tt99991001',800,'Mystery Valley',2020,kind='movie',turkish='Gizemli Vadi')
    tv = item('Q99991002','tt99991002',800,'Mystery Valley',2020,kind='tv',turkish='Gizemli Vadi')
    tv['aliases'] = {'tr':[{'value':'Gizemli Vâdi: Işık'}]}
    # Animation is a genre, not a TMDB identity namespace.
    movie['claims']['P136'] = [claim({'id':'Q202866'})]
    tv['claims']['P136'] = [claim({'id':'Q202866'})]
    season1 = item('Q99991003','tt99991003',800,'S1',2020,kind='season')
    season2 = item('Q99991004','tt99991004',801,'S2',2020,kind='season')
    season0 = item('Q99991008','tt99991008',802,'Specials',2020,kind='season')
    for season, number in [(season1,1),(season2,2),(season0,0)]:
        season['claims']['P179'] = [claim({'id':tv['id']},str(number))]
    records = [movie,tv,season1,season2,season0]
    for qid, imdb, tmdb, season, number in [
        ('Q99991005','tt99991005',800,season1,1),
        ('Q99991006','tt99991006',805,season2,5),
        ('Q99991007','tt99991007',806,season2,1),
        ('Q99991009','tt99991009',807,season0,1),
    ]:
        ep = item(qid,imdb,tmdb,'Episode',2020,kind='episode')
        ep['claims']['P179'] = [claim({'id':tv['id']})]
        ep['claims']['P4908'] = [claim({'id':season['id']},number)]
        records.append(ep)
    return validate([make_record(e) for e in records])


class EpisodeAuditTest(unittest.TestCase):
    def setUp(self):
        self.rows = fixtures()

    def match(self, **overrides):
        args = dict(title='Gizemli Vadi',year=2020,season_number=1,episode_number=1)
        args.update(overrides)
        return episode_audit(self.rows,**args)

    def test_animation_movie_vs_series(self):
        self.assertEqual(lookup(self.rows,'movie',2020,'Mystery Valley'),('unique','Q99991001'))
        self.assertEqual(lookup(self.rows,'tv',2020,'Mystery Valley'),('unique','Q99991002'))

    def test_turkish_original_and_alias(self):
        for title in ('Mystery Valley','Gizemli Vadi','gizemli vadi: isik'):
            with self.subTest(title=title):
                self.assertEqual(self.match(title=title)['episode_qid'],'Q99991005')

    def test_typed_numeric_overlap(self):
        result=self.match(series_tmdb='800',episode_tmdb='800')
        self.assertEqual(result['series_qid'],'Q99991002')
        self.assertEqual(result['episode_qid'],'Q99991005')
        self.assertNotEqual(result['series_imdb'],result['episode_imdb'])

    def test_series_and_episode_imdb_separate(self):
        self.assertEqual(self.match(series_imdb='tt99991005')['status'],'IDENTITY_NOT_FOUND')
        self.assertEqual(self.match(episode_imdb='tt99991002')['status'],'EPISODE_MISMATCH')

    def test_seasons_do_not_mix(self):
        self.assertEqual(self.match(season_number=2,episode_number=5)['episode_qid'],'Q99991006')
        self.assertEqual(self.match(season_number=2,episode_number=1)['episode_qid'],'Q99991007')
        self.assertEqual(self.match(season_number=1,episode_number=5)['status'],'EPISODE_MISMATCH')

    def test_specials_and_invalid_positions(self):
        self.assertEqual(self.match(season_number=0,episode_number=1)['episode_qid'],'Q99991009')
        for season, episode in [(-1,1),(1,0),(True,1),(1,1.5),(10000,1),(1,10000)]:
            with self.subTest(season=season,episode=episode):
                self.assertEqual(self.match(season_number=season,episode_number=episode)['status'],'EPISODE_MISMATCH')

    def test_wrong_episode_id(self):
        self.assertEqual(self.match(episode_tmdb='805')['status'],'EPISODE_MISMATCH')

    def test_diagnostic_states(self):
        self.assertEqual(self.match(title='Nonexistent')['status'],'IDENTITY_NOT_FOUND')
        self.assertEqual(self.match(season_number=4)['status'],'EPISODE_MISMATCH')
        self.assertEqual(self.match()['status'],'AUDIO_NOT_CHECKED')
        self.assertEqual(self.match(local_audio=False)['status'],'NO_SUITABLE_AUDIO')
        self.assertEqual(self.match(local_audio=True)['status'],'MATCHED_AUDIO_AVAILABLE')
        self.assertEqual(self.match(title='Nonexistent',local_audio=False)['status'],'IDENTITY_NOT_FOUND')
        self.assertEqual(self.match(season_number=4,local_audio=False)['status'],'EPISODE_MISMATCH')

    def test_ambiguity(self):
        other=copy.deepcopy(next(r for r in self.rows if r['kind']=='tv'))
        other.update(qid='Q99991999',imdb='tt99991999',tmdb='999')
        self.rows.append(other)
        self.assertEqual(self.match()['status'],'IDENTITY_AMBIGUOUS')
        self.assertEqual(self.match(series_tmdb='800')['episode_qid'],'Q99991005')

    def test_direct_record_validation(self):
        for kind, field, invalid in [('season','season_number',-1),('season','season_number',True),
                                    ('episode','episode_number',0),('episode','episode_number',1.5),
                                    ('episode','episode_number',True),('season','season_number',10000),
                                    ('tv','kind','animation'),('tv','tmdb','tmdb:800')]:
            with self.subTest(kind=kind,field=field,value=invalid):
                rows=copy.deepcopy(self.rows)
                next(r for r in rows if r['kind']==kind)[field]=invalid
                with self.assertRaises(Invalid): validate(rows)

    def test_read_only(self):
        before=copy.deepcopy(self.rows)
        self.match(local_audio=False)
        self.assertEqual(self.rows,before)


if __name__ == '__main__':
    unittest.main()
