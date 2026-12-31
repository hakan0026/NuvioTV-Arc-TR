"""Verify test APK publication prerequisites without building or downloading media."""
import copy
import pathlib
import unittest
import yaml

WORKFLOW = pathlib.Path('.github/workflows/dublaj-denetim.yml')
ORDER = [
    'Prepare DEX and run Android lint',
    'Build fullDebug APK',
    'Telefon ve TV APK dosyasını kontrol et',
    'Telefon ve TV APK dosyasını yükle',
]


def violations(doc):
    job = doc['jobs']['telefon']
    steps = job['steps']
    caller = doc['jobs'].get('contract', {})
    if (job.get('needs') != 'contract' or 'if' in job or
            caller.get('uses') != './.github/workflows/arc-release-contract.yml' or
            'if' in caller or caller.get('continue-on-error', False) is not False):
        return ['Android build must require successful contract check']
    names = [s.get('name') for s in steps]
    errors = []
    if any(names.count(name) != 1 for name in ORDER):
        return ['Required steps missing or duplicated']
    if [names.index(name) for name in ORDER] != sorted(names.index(name) for name in ORDER):
        errors.append('Verification must precede upload')
    if job.get('continue-on-error', False) is not False:
        errors.append('Job ignores failures')
    selected = [steps[names.index(name)] for name in ORDER]
    for step in selected:
        if step.get('continue-on-error', False) is not False or 'if' in step:
            errors.append('Required step may bypass failure: ' + step['name'])
    for step, markers in zip(selected[:3], [
        ('testFullDebugUnitTest', 'ArcDubWaitTest', 'ArcShelfSyncTest', 'lintVitalFullDebug', 'mergeDexFullDebug'),
        (':app:assembleFullDebug',),
        ('test -s', 'unzip -tq', 'dump badging', 'com.nuvio.tv.test.denetim', 'launchable-activity:', 'arm64-v8a', 'armeabi-v7a', 'cp "$apk" Arc-Denetim.apk'),
    ]):
        if any(marker not in step.get('run', '') for marker in markers):
            errors.append('Missing check in ' + step['name'])
    upload = selected[-1]
    if not upload.get('uses', '').startswith('actions/upload-artifact@'):
        errors.append('Unexpected upload action')
    if upload.get('with', {}).get('path') != 'Arc-Denetim.apk' or upload.get('with', {}).get('if-no-files-found') != 'error':
        errors.append('Upload must require the verified APK')
    return errors


class ReleaseContractTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.doc = yaml.safe_load(WORKFLOW.read_text(encoding='utf-8'))

    def test_current_contract(self):
        self.assertEqual([], violations(self.doc))

    def mutate(self, action):
        doc = copy.deepcopy(self.doc)
        action(doc['jobs']['telefon']['steps'])
        self.assertTrue(violations(doc))

    def test_missing_dependency(self):
        doc = copy.deepcopy(self.doc)
        doc['jobs']['telefon'].pop('needs', None)
        self.assertTrue(violations(doc))

    def test_bypassed_dependency(self):
        doc = copy.deepcopy(self.doc)
        doc['jobs']['telefon']['if'] = 'always()'
        self.assertTrue(violations(doc))

    def test_missing_verification(self):
        self.mutate(lambda s: s.pop(-2))

    def test_upload_before_verification(self):
        self.mutate(lambda s: s.insert(-1, s.pop()))

    def test_ignored_failure(self):
        self.mutate(lambda s: s[-2].update({'continue-on-error': True}))

    def test_unconditional_upload(self):
        self.mutate(lambda s: s[-1].update({'if': '${{ always() }}'}))

    def test_wrong_apk(self):
        self.mutate(lambda s: s[-1]['with'].update(path='other.apk'))

    def test_missing_tests(self):
        self.mutate(lambda s: s[-4].update(run='echo skipped'))


if __name__ == '__main__':
    unittest.main(verbosity=2)
