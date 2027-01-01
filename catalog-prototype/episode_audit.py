"""Read-only episode metadata audit for an explicitly provided local collection.
No network, source search, playback, access or Android asset integration.
"""
from catalog import Invalid, validate, norm, validate_id, IMDB, NUM


def episode_audit(records, *, title=None, year=None, series_imdb=None, series_tmdb=None,
                  season_number=None, episode_number=None, episode_imdb=None,
                  episode_tmdb=None, local_audio=None):
    """IDs are explicitly typed by argument; numeric TMDB values may overlap across kinds.
    local_audio is a user-provided observation for an already matched local episode
    (True, False or None); this function does not search or inspect media.
    """
    rows = validate(records)
    if local_audio is not None and type(local_audio) is not bool:
        raise Invalid('invalid local audio observation')
    if (title is None) != (year is None):
        raise Invalid('title and year must be supplied together')
    if title is None and series_imdb is None and series_tmdb is None:
        return {'status': 'IDENTITY_NOT_FOUND'}
    for value, pattern in ((series_imdb, IMDB), (series_tmdb, NUM),
                           (episode_imdb, IMDB), (episode_tmdb, NUM)):
        if value is not None:
            validate_id(value, pattern)
    candidates = [r for r in rows if r['kind'] == 'tv']
    if title is not None:
        if not isinstance(title, str) or not norm(title) or type(year) is not int:
            raise Invalid('invalid title or year')
        candidates = [r for r in candidates if r['year'] == year and
                      any(norm(n) == norm(title) for names in r['names'].values() for n in names)]
    if series_imdb is not None:
        candidates = [r for r in candidates if r['imdb'] == series_imdb]
    if series_tmdb is not None:
        candidates = [r for r in candidates if r['tmdb'] == series_tmdb]
    if not candidates:
        return {'status': 'IDENTITY_NOT_FOUND'}
    if len(candidates) != 1:
        return {'status': 'IDENTITY_AMBIGUOUS'}
    series = candidates[0]
    result = {'status': 'EPISODE_MISMATCH', 'series_qid': series['qid']}
    if (type(season_number) is not int or not 0 <= season_number <= 9999 or
            type(episode_number) is not int or not 1 <= episode_number <= 9999):
        return result
    seasons = [r for r in rows if r['kind'] == 'season' and r['series'] == series['qid']
               and r['season_number'] == season_number]
    if len(seasons) != 1:
        return result
    season = seasons[0]
    episodes = [r for r in rows if r['kind'] == 'episode' and r['series'] == series['qid']
                and r['season'] == season['qid'] and r['episode_number'] == episode_number]
    if episode_imdb is not None:
        episodes = [r for r in episodes if r['imdb'] == episode_imdb]
    if episode_tmdb is not None:
        episodes = [r for r in episodes if r['tmdb'] == episode_tmdb]
    if len(episodes) != 1:
        return result
    episode = episodes[0]
    return {
        'status': ('AUDIO_NOT_CHECKED' if local_audio is None else
                   'MATCHED_AUDIO_AVAILABLE' if local_audio else 'NO_SUITABLE_AUDIO'),
        'series_qid': series['qid'], 'season_qid': season['qid'], 'episode_qid': episode['qid'],
        'series_tmdb': series['tmdb'], 'episode_tmdb': episode['tmdb'],
        'series_imdb': series['imdb'], 'episode_imdb': episode['imdb'],
        'season_number': season_number, 'episode_number': episode_number
    }
