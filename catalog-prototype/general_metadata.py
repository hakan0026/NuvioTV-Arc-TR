"""Independent CC0 bibliographic catalog, never a media access or playback index."""
import argparse
import collections
import json
from pathlib import Path
import tempfile
import urllib.request

from catalog import Invalid, QID, current, make_record, publish, sha, validate, validate_id, verify_snapshot
from refresh import AcquireFailure, NoRedirect, retrieve, MAX_ITEMS


def build(plan, root, opener=None):
    # A bounded, revision-pinned bibliographic batch, not a personal media rights list.
    if not isinstance(plan, dict) or set(plan) != {'scope', 'items'} or plan['scope'] != 'cc0-bibliographic':
        raise Invalid('bibliographic scope required')
    items = plan['items']
    if not isinstance(items, list) or not 1 <= len(items) <= MAX_ITEMS:
        raise Invalid('invalid batch size')
    revisions = {}
    for item in items:
        if not isinstance(item, dict) or set(item) != {'qid', 'revision'}:
            raise Invalid('invalid item')
        qid = validate_id(item['qid'], QID)
        rev = item['revision']
        if type(rev) is not int or rev <= 0 or qid in revisions:
            raise Invalid('invalid or duplicate revision')
        revisions[qid] = rev
    # A dedicated output directory is mandatory and must not be inside the Android project assets.
    root = Path(root).resolve()
    if root.name != 'bibliographic-snapshots' or 'assets' in root.parts or 'app' in root.parts:
        raise Invalid('separate bibliographic-snapshots directory required')
    opener = opener or urllib.request.build_opener(NoRedirect())
    rows, events = [], []
    for qid, rev in sorted(revisions.items()):
        try:
            item, event = retrieve(qid, rev, opener)
            rows.append(item)
            events.append(event)
        except AcquireFailure as exc:
            return {'status': 'failed', 'published': False, 'downloads': events + [exc.report]}
    try:
        # Fail closed, including incomplete year/identity/parent metadata.
        records = validate([make_record(item) for item in rows])
        by_kind = collections.Counter(r['kind'] for r in records)
        years = collections.defaultdict(collections.Counter)
        for r in records:
            if 'year' in r:
                years[r['year']][r['kind']] += 1
        metrics = {'year_counts': {str(y): {'movie': c['movie'], 'tv': c['tv']} for y, c in sorted(years.items())},
                   'tr_label_records': sum(bool(r['names'].get('tr')) for r in records),
                   'tr_alias_records': sum(bool(r['names'].get('tr_alias')) for r in records),
                   'tr_alias_values': sum(len(r['names'].get('tr_alias', [])) for r in records),
                   'other_alias_values': sum(len(r['names'].get('alias', [])) for r in records),
                   'identity_counts': {k: by_kind[k] for k in ('movie','tv','season','episode')}}
        if current(root):
            verify_snapshot(current(root))
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory) / 'entities.json'
            source.write_text('[\n' + ',\n'.join(json.dumps(e, ensure_ascii=False, sort_keys=True) for e in rows) + '\n]\n', encoding='utf-8')
            digest = sha(source)
            manifest = publish(source, digest, set(revisions), root, 'cc0-bibliographic:' + digest)
    except (OSError, ValueError, KeyError, TypeError, EOFError, AttributeError) as exc:
        return {'status': 'failed', 'published': False, 'downloads': events, 'error_category': type(exc).__name__,
                'reason': str(exc) if isinstance(exc, Invalid) else 'validation or filesystem failure'}
    return {'status': 'published', 'published': True, 'downloads': events, 'metrics': metrics, 'catalog': manifest}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--plan', type=Path, required=True)
    p.add_argument('--output', type=Path, required=True)
    a = p.parse_args()
    try:
        report = build(json.loads(a.plan.read_text(encoding='utf-8')), a.output)
    except (OSError, ValueError, KeyError, TypeError) as exc:
        report = {'status':'failed','published':False,'error_category':type(exc).__name__}
    print(json.dumps(report, ensure_ascii=False, indent=2))
    return 0 if report['published'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
