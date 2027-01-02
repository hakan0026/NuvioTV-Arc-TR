"""New static/synthetic packaging contract only; does not build an APK."""
import importlib.util
import json
import pathlib
import tempfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
# Support the isolated development fixture as well as the checked-in tests/arc-rebuild path.
script = ROOT / "scripts/arc-rebuild/verify_tv_release.py"
gradle = ROOT / "app/build.gradle.kts"
workflow = ROOT / ".github/workflows/arc-rebuild-tv-test.yml"
rule_file = ROOT / "app/proguard-arc-tv-release.pro"
if not script.exists():
    root = pathlib.Path(__file__).parent
    script,gradle,workflow,rule_file=(root/n for n in ("verify_tv_release.py","build.gradle.kts","arc-rebuild-tv-test.yml","proguard-arc-tv-release.pro"))
spec=importlib.util.spec_from_file_location("tvrelease",script)
v=importlib.util.module_from_spec(spec);spec.loader.exec_module(v)
count=0
def check(ok):
    global count
    assert ok
    count+=1
def rejected(fn):
    try:fn()
    except ValueError:check(True)
    else:raise AssertionError("Expected refusal")
def item(abi):
    return {"filters":[{"filterType":"ABI","value":abi}],"outputFile":abi+".apk"}
with tempfile.TemporaryDirectory() as d:
    root=pathlib.Path(d); meta=root/"output-metadata.json"
    def write(items,variant="fullTvRelease",package=v.PACKAGE):
        meta.write_text(json.dumps({"variantName":variant,"applicationId":package,"elements":items}))
    pair=[item("arm64-v8a"),item("armeabi-v7a")]
    write(pair);check(set(v.select(root))==set(v.ABIS))
    write(pair[:1]);rejected(lambda:v.select(root))
    write(pair+[{"filters":[],"outputFile":"universal.apk"}]);rejected(lambda:v.select(root))
    write(pair+[item("x86")]);rejected(lambda:v.select(root))
    write(pair,variant="fullTvDebug");rejected(lambda:v.select(root))
    write(pair,package="wrong");rejected(lambda:v.select(root))
    write([item("arm64-v8a"),item("arm64-v8a")]);rejected(lambda:v.select(root))
    pair[0]["outputFile"]="../escape.apk";write(pair);rejected(lambda:v.select(root))
check(len(v.LIBS)==26)
check(len(v.DEBUG_ASSETS)==2 and len(v.DIAGNOSTIC_ASSETS)==5)
g=gradle.read_text(); w=workflow.read_text(); rules=rule_file.read_text()
for marker in (
    'isMinifyEnabled = true','isShrinkResources = true',
    'isUniversalApk = !arcTvPilotRelease','"fullTvRelease" else "fullTvDebug"',
    'signingConfigs.getByName("arcTvTest")','include("armeabi-v7a", "arm64-v8a")',
    'arcTvPilotRelease || (!useDebugReleaseSigning && !buildingAppBundle)',
    'DOVI_ENABLE_REAL_LINK','FEATURE_IN_APP_UPDATES_ENABLED',
):
    check(marker in g)
check("syncpilot-build-request.txt" in w and "workflow_dispatch:" in w)
check(":app:assembleFullTvRelease" in w and ":app:minifyFullTvReleaseWithR8" in w)
check("Verify both signed TV Release APKs" in w and "Upload verified ARM64 TV release" in w)
check(w.index("Verify both signed TV Release APKs")<w.index("Upload verified ARM64 TV release"))
for name in v.CLASSES:
    if name.startswith("com.nuvio.tv."):check("-keep,allowoptimization class "+name+" { *; }" in rules)
print(f"TV release static and synthetic split contract: {count}/{count} PASS")
