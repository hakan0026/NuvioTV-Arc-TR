"""Controlled refresh for a person's authorized metadata collection only.
No stream discovery, media downloads, Android changes or scheduling side effects.
"""
import argparse
import hashlib
import http.client
import json
from pathlib import Path
import tempfile
import urllib.error
import urllib.parse
import urllib.request

from catalog import Invalid, QID, publish, sha, validate_id

MAX_BYTES = 4 * 1024 * 1024
MAX_ITEMS = 50


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


class AcquireFailure(Invalid):
    def __init__(self, report):
        super().__init__('source acquisition failed')
        self.report = report


def plan_items(plan):
    # QIDs must explicitly describe the authorized collection; no automatic discovery.
    if not isinstance(plan, dict) or set(plan) != {'scope', 'items'} or plan['scope'] != 'authorized-personal-collection':
        raise Invalid('explicit collection scope required')
    rows = plan['items']
    if not isinstance(rows, list) or not 1 <= len(rows) <= MAX_ITEMS:
        raise Invalid('invalid collection size')
    result = {}
    for r in rows:
        if not isinstance(r, dict) or set(r) != {'qid', 'revision'}:
            raise Invalid('invalid revision plan')
        qid = validate_id(r['qid'], QID)
        revision = r['revision']
        if type(revision) is not int or revision <= 0 or qid in result:
            raise Invalid('invalid or duplicate revision')
        result[qid] = revision
    return result


def retrieve(qid, revision, opener):
    # Only the official metadata entity API; no custom URL, no redirects.
    url = 'https://www.wikidata.org/wiki/Special:EntityData/' + qid + '.json?' + urllib.parse.urlencode({'revision': revision})
    req = urllib.request.Request(url, headers={'User-Agent': 'PersonalCatalogValidator/1.0 (https://github.com/hakan0026/NuvioTV-Arc-TR)', 'Accept': 'application/json'})
    event = {'qid': qid, 'revision': revision, 'status': 'failed', 'http': None, 'bytes': 0, 'content_type': None}
    try:
        with opener.open(req, timeout=20) as response:
            event['http'] = response.status
            event['content_type'] = response.headers.get_content_type()
            if response.status != 200 or event['content_type'] != 'application/json':
                raise Invalid('unexpected response')
            encoding = response.headers.get('Content-Encoding', 'identity')
            if encoding.lower() != 'identity':
                raise Invalid('unexpected content encoding')
            raw = response.read(MAX_BYTES + 1)
            event['bytes'] = len(raw)
            if not raw or len(raw) > MAX_BYTES:
                raise Invalid('invalid response size')
            length = response.headers.get('Content-Length')
            if length is not None and int(length) != len(raw):
                raise Invalid('incomplete response')
        payload = json.loads(raw)
        e = payload['entities'][qid]
        if e.get('id') != qid or e.get('lastrevid') != revision or e.get('type') != 'item' or 'missing' in e or 'redirects' in payload:
            raise Invalid('entity or revision mismatch')
        event.update(status='downloaded', sha256=hashlib.sha256(raw).hexdigest())
        return e, event
    except urllib.error.HTTPError as e:
        event['http'] = e.code
        event['error_category'] = 'HTTPError'
    except (OSError, ValueError, TypeError, KeyError, EOFError, AttributeError, http.client.HTTPException) as e:
        event['error_category'] = type(e).__name__
    raise AcquireFailure(event)


def refresh(plan, output, opener=None):
    approved = plan_items(plan)
    opener = opener or urllib.request.build_opener(NoRedirect())
    events, rows = [], []
    for qid, revision in sorted(approved.items()):
        try:
            entity, event = retrieve(qid, revision, opener)
            events.append(event)
            rows.append(entity)
        except AcquireFailure as e:
            events.append(e.report)
            return {'status': 'failed', 'downloads': events, 'published': False}
    # No existing snapshot is modified until every download passes and publication validates.
    try:
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory) / 'entities.json'
            source.write_text('[\n' + ',\n'.join(json.dumps(e, ensure_ascii=False, sort_keys=True) for e in rows) + '\n]\n', encoding='utf-8')
            digest = sha(source)
            result = publish(source, digest, set(approved), output, 'entity-revisions:' + digest)
    except (OSError, ValueError, TypeError, KeyError, EOFError, AttributeError, http.client.HTTPException) as e:
        return {'status': 'failed', 'downloads': events, 'published': False, 'error_category': type(e).__name__}
    return {'status': 'published', 'downloads': events, 'published': True, 'catalog': result}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--plan', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    try:
        result = refresh(json.loads(args.plan.read_text(encoding='utf-8')), args.output)
    except (OSError, ValueError, TypeError, KeyError) as e:
        result = {'status': 'failed', 'published': False, 'error_category': type(e).__name__}
    print(json.dumps(result, ensure_ascii=False, indent=2))
    return 0 if result['published'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
