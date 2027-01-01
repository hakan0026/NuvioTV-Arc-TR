"""Standalone metadata index for an authorized personal media collection.
No playback, streaming, provider discovery or account integration.
"""
import argparse
import collections
import contextlib
import fcntl
import gzip
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import tempfile
import unicodedata

PROPERTIES = {'movie': 'P4947', 'tv': 'P4983', 'season': 'P12558', 'episode': 'P12559'}
QID = re.compile(r'Q[1-9][0-9]*\Z')
IMDB = re.compile(r'tt[0-9]{7,9}\Z')
NUM = re.compile(r'[1-9][0-9]{0,10}\Z')

class Invalid(ValueError):
    pass


def norm(text):
    text = unicodedata.normalize('NFKD', text.casefold().replace('ı', 'i'))
    return ' '.join(''.join(c if c.isalnum() else ' ' for c in text
                           if not unicodedata.combining(c)).split())


def validate_id(value, pattern):
    if not isinstance(value, str) or not pattern.fullmatch(value):
        raise Invalid('invalid identifier')
    if pattern is IMDB and (int(value[2:]) == 0 or value != f'tt{int(value[2:]):07d}'):
        raise Invalid('noncanonical IMDb ID')
    return value


def statements(entity, prop):
    rows = entity.get('claims', {}).get(prop, [])
    rows = [r for r in rows if r.get('rank') != 'deprecated']
    preferred = [r for r in rows if r.get('rank') == 'preferred']
    return preferred or rows


def values(entity, prop):
    return [r['mainsnak']['datavalue']['value'] for r in statements(entity, prop)
            if r.get('mainsnak', {}).get('snaktype') == 'value']


def single(items):
    result = set(items)
    if len(result) != 1:
        raise Invalid('missing or conflicting value')
    return result.pop()


def parent_ordinal(entity, prop):
    pairs = []
    for row in statements(entity, prop):
        snak = row.get('mainsnak', {})
        if snak.get('snaktype') != 'value':
            continue
        parent = validate_id(snak['datavalue']['value']['id'], QID)
        for q in row.get('qualifiers', {}).get('P1545', []):
            if q.get('snaktype') == 'value':
                ordinal = q['datavalue']['value']
                if isinstance(ordinal, str) and re.fullmatch(r'0|[1-9][0-9]{0,3}', ordinal):
                    pairs.append((parent, int(ordinal)))
    return single(pairs)


def names_of(entity):
    names = collections.defaultdict(set)
    def add(role, val):
        if isinstance(val, str) and len(val) <= 300 and norm(val) and not any(c in val for c in '\r\n\t'):
            names[role].add(val)
    for p in values(entity, 'P1476'):
        add('work_title', p['text'])
    for lang in ('tr', 'en', 'mul'):
        add('tr' if lang == 'tr' else 'label', entity.get('labels', {}).get(lang, {}).get('value'))
        for alias in entity.get('aliases', {}).get(lang, []):
            add('tr_alias' if lang == 'tr' else 'alias', alias.get('value'))
    # A Turkish article sitelink is an alternative name, not proof of a localized release title.
    add('tr_sitelink', entity.get('sitelinks', {}).get('trwiki', {}).get('title'))
    return {k: sorted(v) for k, v in sorted(names.items())}


def make_record(entity):
    qid = validate_id(entity['id'], QID)
    kinds = [kind for kind, prop in PROPERTIES.items() if values(entity, prop)]
    kind = single(kinds)
    tmdb = validate_id(single(values(entity, PROPERTIES[kind])), NUM)
    imdb = validate_id(single(values(entity, 'P345')), IMDB)
    record = {'qid': qid, 'kind': kind, 'imdb': imdb, 'tmdb': tmdb, 'names': names_of(entity)}
    if kind in ('movie', 'tv'):
        years = []
        for date in values(entity, 'P577'):
            m = re.match(r'\+([0-9]{4})-', date.get('time', ''))
            if m and date.get('precision', 0) >= 9 and 1870 <= int(m[1]) <= 2100:
                years.append(int(m[1]))
        if not years or not record['names']:
            raise Invalid('year or title missing')
        record['year'] = min(years)  # earliest stated publication, not production year
    elif kind == 'season':
        record['series'], record['season_number'] = parent_ordinal(entity, 'P179')
    else:
        record['season'], record['episode_number'] = parent_ordinal(entity, 'P4908')
        record['series'] = single([validate_id(v['id'], QID) for v in values(entity, 'P179')])
    return record


def sha(path):
    with open(path, 'rb') as f:
        return hashlib.file_digest(f, 'sha256').hexdigest()


def entities(path):
    """Official line-oriented JSON array dump, uncompressed or gzip. No partial array accepted."""
    opener = gzip.open if str(path).endswith('.gz') else open
    with opener(path, 'rt', encoding='utf-8') as stream:
        if stream.readline().strip() != '[':
            raise Invalid('expected Wikidata JSON array')
        pending = None
        for line in stream:
            line = line.strip()
            if line == ']':
                if pending is not None:
                    if pending.endswith(','):
                        raise Invalid('trailing comma')
                    yield json.loads(pending)
                if any(l.strip() for l in stream):
                    raise Invalid('trailing data')
                return
            if not line:
                continue
            if pending is not None:
                if not pending.endswith(','):
                    raise Invalid('missing array separator')
                yield json.loads(pending[:-1])
            pending = line
        raise Invalid('truncated array')


def validate(records):
    by_id, imdbs, tmdbs, positions = {}, {}, {}, {}
    for r in records:
        q, kind = r['qid'], r['kind']
        if kind not in PROPERTIES:
            raise Invalid('invalid metadata kind')
        validate_id(q, QID)
        validate_id(r['imdb'], IMDB)
        validate_id(r['tmdb'], NUM)
        for mapping, key in ((by_id, q), (imdbs, r['imdb']), (tmdbs, (kind, r['tmdb']))):
            if key in mapping and mapping[key] != r:
                raise Invalid('conflicting identifiers')
            mapping[key] = r
    for r in by_id.values():
        kind = r['kind']
        if kind not in ('season', 'episode'):
            continue
        if by_id.get(r['series'], {}).get('kind') != 'tv':
            raise Invalid('series parent missing')
        if kind == 'season':
            number = r.get('season_number')
            if type(number) is not int or not 0 <= number <= 9999:
                raise Invalid('invalid season number')
            key = ('season', r['series'], number)
        else:
            season = by_id.get(r['season'], {})
            number = r.get('episode_number')
            if type(number) is not int or not 1 <= number <= 9999:
                raise Invalid('invalid episode number')
            if season.get('kind') != 'season' or season.get('series') != r['series']:
                raise Invalid('episode parent mismatch')
            key = ('episode', r['season'], number)
        if key in positions and positions[key] != r['qid']:
            raise Invalid('conflicting season/episode position')
        positions[key] = r['qid']
    return sorted(by_id.values(), key=lambda r: r['qid'])


def read_selected(path, approved):
    records = []
    for e in entities(path):
        if not isinstance(e, dict):
            raise Invalid('invalid entity')
        if e.get('id') in approved:
            records.append(make_record(e))
    records = validate(records)
    if {r['qid'] for r in records} != approved:
        raise Invalid('approved collection incomplete')
    return records


def year_index(records):
    index = collections.defaultdict(set)
    for r in records:
        if r['kind'] in ('movie', 'tv'):
            for names in r['names'].values():
                for title in names:
                    index[(r['kind'], r['year'], norm(title))].add(r['qid'])
    return index


def lookup(records, kind, year, title):
    candidates = year_index(records).get((kind, year, norm(title)), set())
    return ('unique', next(iter(candidates))) if len(candidates) == 1 else ('ambiguous' if candidates else 'missing', None)


def write_json(path, obj):
    path.write_text(json.dumps(obj, ensure_ascii=False, sort_keys=True, indent=2) + '\n', encoding='utf-8')


def verify_snapshot(folder):
    manifest = json.loads((folder/'manifest.json').read_text(encoding='utf-8'))
    for name, digest in manifest['files'].items():
        if Path(name).name != name or sha(folder/name) != digest:
            raise Invalid('snapshot checksum mismatch')
    records = validate(json.loads((folder/'records.json').read_text(encoding='utf-8')))
    if 'records.json' not in manifest['files'] or not records:
        raise Invalid('missing records')
    return records, manifest


def current(root):
    pointer = root/'CURRENT'
    if not pointer.exists():
        return None
    name = pointer.read_text().strip()
    if not re.fullmatch(r'[a-f0-9]{64}', name):
        raise Invalid('invalid snapshot pointer')
    return root/name


def publish(source, expected_sha, approved, root, source_version):
    """Fail closed: new snapshot must preserve ALL previous records and name variants."""
    root.mkdir(parents=True, exist_ok=True)
    with (root/'.lock').open('a') as lock:
        fcntl.flock(lock, fcntl.LOCK_EX)
        if not approved or not source_version or not re.fullmatch(r'[a-f0-9]{64}', expected_sha):
            raise Invalid('missing approved scope, release or checksum')
        if sha(source) != expected_sha:
            raise Invalid('source checksum mismatch')
        rows = read_selected(source, approved)
        if sha(source) != expected_sha:
            raise Invalid('source changed during processing')
        previous = current(root)
        if previous:
            old, _ = verify_snapshot(previous)
            incoming = {r['qid']: r for r in rows}
            for old_record in old:
                new_record = incoming.get(old_record['qid'])
                if not new_record or {k:v for k,v in old_record.items() if k != 'names'} != {k:v for k,v in new_record.items() if k != 'names'}:
                    raise Invalid('existing record changed or missing; review required')
                if any(not set(v).issubset(new_record['names'].get(k, [])) for k,v in old_record['names'].items()):
                    raise Invalid('existing names missing; review required')
        stage = Path(tempfile.mkdtemp(prefix='.stage-', dir=root))
        try:
            write_json(stage/'records.json', rows)
            index = year_index(rows)
            by_year = collections.defaultdict(list)
            for (kind, year, name), ids in sorted(index.items()):
                if len(ids) == 1:
                    by_year[year].append(f'{kind}\t{name}\t{next(iter(ids))}\n')
            for year, lines in by_year.items():
                (stage/f'{year}.gz').write_bytes(gzip.compress(''.join(lines).encode(), mtime=0))
            counts = collections.Counter(r['kind'] for r in rows)
            report = {'source': 'Wikidata CC0', 'source_version': source_version, 'source_sha256': expected_sha,
                      'source_bytes': source.stat().st_size, 'counts': {k: counts[k] for k in PROPERTIES},
                      'tr_label_or_alias': sum(bool(r['names'].get('tr') or r['names'].get('tr_alias')) for r in rows),
                      'tr_sitelink': sum(bool(r['names'].get('tr_sitelink')) for r in rows),
                      'work_title_claim': sum(bool(r['names'].get('work_title')) for r in rows),
                      'unique_name_year_keys': sum(len(v) == 1 for v in index.values()),
                      'ambiguous_name_year_keys': sum(len(v) > 1 for v in index.values()),
                      'year_rows': {str(y): len(v) for y,v in sorted(by_year.items())},
                      'files': {f.name: sha(f) for f in sorted(stage.iterdir())}}
            write_json(stage/'manifest.json', report)
            verify_snapshot(stage)
            snapshot = root/sha(stage/'manifest.json')
            if snapshot.exists():
                verify_snapshot(snapshot)
            else:
                stage.rename(snapshot)
            temp = root/'.CURRENT.new'
            temp.write_text(snapshot.name + '\n', encoding='utf-8')
            os.replace(temp, root/'CURRENT')
            return report
        finally:
            if stage.exists():
                shutil.rmtree(stage)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--source', type=Path, required=True)
    p.add_argument('--sha256', required=True)
    p.add_argument('--version', required=True)
    p.add_argument('--approved', type=Path, required=True, help='JSON array of user-authorized collection QIDs')
    p.add_argument('--output', type=Path, required=True)
    args = p.parse_args()
    try:
        scope = json.loads(args.approved.read_text(encoding='utf-8'))
        if not isinstance(scope, list) or not scope:
            raise Invalid('approved scope must be a nonempty array')
        approved = {validate_id(v, QID) for v in scope}
        result = publish(args.source, args.sha256, approved, args.output, args.version)
    except (OSError, ValueError, KeyError, TypeError, EOFError) as exc:
        print(json.dumps({'status': 'failed', 'error_category': type(exc).__name__,
                          'message': str(exc) if isinstance(exc, Invalid) else 'input or filesystem failure',
                          'previous_snapshot_untouched': True}))
        return 1
    print(json.dumps({'status': 'published', **result}, ensure_ascii=False, indent=2))
    return 0

if __name__ == '__main__':
    raise SystemExit(main())
