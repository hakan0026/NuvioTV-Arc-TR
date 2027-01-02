"""Fail closed on pilot identity, signature, native inventory and real DEX. No downloading."""
import hashlib, json, os, pathlib, re, shutil, struct, subprocess, zipfile

PACKAGE = "com.nuvio.tv.test.arc.tv.syncpilot"
ABIS = {"arm64-v8a": (2, 183), "armeabi-v7a": (1, 40)}
LIBS = set("""libaml_fel.so libandroidx.graphics.path.so libasskt.so libavcodec.so
libavdevice.so libavfilter.so libavformat.so libavutil.so libc++_shared.so libconscrypt_jni.so
libdatastore_shared_counter.so libdav1dJNI.so libdovi_bridge.so libffmpegJNI.so
libmedia3_exoplayer_jni.so libmediainfo.so libmpv.so libnuvio_engine.so libnuvio_usenet.so
libnuviothumb.so libonnxruntime.so libplayer.so libquickjs.so libsherpa-onnx-jni.so
libswresample.so libswscale.so""".split())
CLASSES = {
    "com.nuvio.tv.ui.screens.player." + name for name in (
        "ArcTvLocalAudioSession", "ArcTvLocalAudioPolicy", "ArcTvLocalAudioPolicy$Session",
        "AuthorizedLocalMergedSource", "ArcLocalAudioMeasure", "ArcTvLocalAudioActionsKt",
        "ArcLocalAudioLibrary", "ArcAuthorizedDocumentPolicy", "PlayerRuntimeController",
        "ArcDubLab", "ArcDubClock", "ArcDubMix", "ArcSyncBudget", "ArcSyncBudget$Phase",
        "ArcSyncBudget$End", "ArcSyncDiagnostics", "ArcTvReviewUi")
} | {
    "com.nuvio.tv.core.plugin.ArcReviewedSourcePolicy", "com.nuvio.tv.core.plugin.PluginManager",
    "com.nuvio.tv.core.health.ArcCandidateHealth", "com.nuvio.tv.data.repository.ArcCanonicalMetadata",
    "com.nuvio.tv.data.repository.LocalSeriesLibraryMetadata", "com.nuvio.tv.ui.navigation.ArcTvNavigationPolicy",
    "com.nuvio.tv.ArcExoReport", "com.nuvio.tv.core.auth.AuthManager", "com.nuvio.tv.ui.lists.ArcShelfSync",
    "androidx.media3.exoplayer.ExoPlayer", "androidx.media3.exoplayer.source.MergingMediaSource"
}
DEBUG_ASSETS = {"assets/arc_dub_test.wav", "assets/arc_local_merge/fixtures.zip"}
DIAGNOSTIC_ASSETS = {"assets/format-check/clips.zip", *("assets/sync_test/" + n + ".bin" for n in ("dolby","dts","pcm","truehd"))}

def require(ok, message):
    if not ok:
        raise ValueError(message)

def select(root):
    metas = list(root.rglob("output-metadata.json"))
    require(len(metas) == 1, "Expected only one TV release variant")
    meta = metas[0]
    doc = json.loads(meta.read_text())
    require(doc["variantName"] == "fullTvRelease" and doc["applicationId"] == PACKAGE, "Wrong variant or package")
    selected = {}
    for item in doc["elements"]:
        filters = item["filters"]
        require(len(filters) == 1 and filters[0]["filterType"] == "ABI", "Non-ABI or universal output")
        abi = filters[0]["value"]
        require(abi in ABIS and abi not in selected, "Unexpected or duplicate ABI")
        filename = item["outputFile"]
        require(pathlib.Path(filename).name == filename and filename.endswith(".apk"), "Unexpected APK path")
        selected[abi] = meta.parent / filename
    require(set(selected) == set(ABIS), "Both ARM variants are required")
    return selected

def dex_classes(d):
    require(d[:4] == b"dex\n" and len(d) >= 112, "Invalid DEX")
    ss, so, ts, to = struct.unpack_from("<4I", d, 0x38)
    cs, co = struct.unpack_from("<2I", d, 0x60)
    require(so+4*ss<=len(d) and to+4*ts<=len(d) and co+32*cs<=len(d), "Invalid DEX table")
    u32 = lambda p: struct.unpack_from("<I", d, p)[0]
    for i in range(cs):
        ti = u32(co+32*i)
        require(ti < ts,"Invalid DEX type")
        si = u32(to+4*ti)
        require(si < ss,"Invalid DEX string")
        p = u32(so+4*si)
        require(p<len(d),"Invalid DEX string offset")
        while d[p]&128:
            p+=1
        p+=1
        yield d[p:d.index(b"\0",p)]

def check_contents(apk, abi):
    with zipfile.ZipFile(apk) as z:
        files=z.namelist()
        require(len(files)==len(set(files)) and z.testzip() is None,"Invalid APK archive")
        require(not DEBUG_ASSETS.intersection(files),"Debug test media in release")
        require(DIAGNOSTIC_ASSETS.issubset(files),"User-facing diagnostic media missing")
        native=[f for f in files if f.startswith("lib/") and f.endswith(".so")]
        require(all(f.startswith("lib/"+abi+"/") for f in native),"Non-target native ABI")
        require(LIBS.issubset({pathlib.PurePosixPath(f).name for f in native}),"Required native library missing")
        for f in native:
            with z.open(f) as so: h=so.read(20)
            cls,machine=ABIS[abi]
            require(len(h)==20 and h[:4]==b"\x7fELF" and h[4]==cls and h[5]==1 and struct.unpack_from("<H",h,18)[0]==machine,"ELF architecture mismatch")
        dexes=[f for f in files if re.fullmatch(r"classes(?:[0-9]+)?\.dex", f)]
        require(bool(dexes),"No DEX")
        defs=set()
        for f in dexes:defs.update(dex_classes(z.read(f)))
        missing={name for name in CLASSES if ("L"+name.replace(".","/")+";").encode() not in defs}
        require(not missing,"Required DEX classes missing: "+", ".join(sorted(missing)))
        require(not any(x.startswith(b"Lcom/nuvio/tv/PhoneTestPad") for x in defs),"Phone-only class in TV APK")
        groups={}
        for entry in z.infolist():
            k="native" if entry.filename.startswith("lib/") else "DEX" if entry.filename in dexes else "assets" if entry.filename.startswith("assets/") else "resources/other"
            groups[k]=groups.get(k,0)+entry.compress_size
        print(f"{abi}: {len(native)} ELF libraries; {len(CLASSES)}/{len(CLASSES)} DEX definitions; {len(dexes)} DEX; compressed bytes {groups}")
        return groups

def output(cmd):
    return subprocess.run(cmd,check=True,text=True,stdout=subprocess.PIPE,stderr=subprocess.PIPE).stdout

def inspect(apk,abi,version,pin,bt):
    require(apk.is_file(),"APK missing")
    badging=output([str(bt/"aapt"),"dump","badging",str(apk)])
    require(f"package: name='{PACKAGE}'" in badging and f"versionCode='{version}'" in badging,"Package/version mismatch")
    for mark in ("application-label:'Arc-TV Test'","leanback-launchable-activity:","uses-feature: name='android.software.leanback'","uses-feature-not-required: name='android.hardware.touchscreen'"):
        require(mark in badging,"TV manifest requirement missing")
    require("application-debuggable" not in badging,"Debuggable release")
    native=re.findall(r"native-code: (.+)",badging)
    require(len(native)==1 and re.findall(r"'([^']+)'",native[0])==[abi],"Manifest ABI mismatch")
    manifest=output([str(bt/"aapt"),"dump","xmltree",str(apk),"AndroidManifest.xml"])
    require(re.search(r"android:allowBackup.*(?:0x0$|=\"false\")",manifest,re.M) and "android.intent.category.LEANBACK_LAUNCHER" in manifest,"Backup/launcher check failed")
    certs=output([str(bt/"apksigner"),"verify","--verbose","--print-certs",str(apk)])
    actual=set(x.lower() for x in re.findall(r"certificate SHA-256 digest:\s*([0-9a-fA-F]{64})",certs))
    require(actual=={pin},"Permanent signer mismatch")
    require(re.search(r"Verified using v[23] scheme.*:\s*true",certs),"v2/v3 verification missing")
    check_contents(apk,abi)
    size=apk.stat().st_size
    with apk.open("rb") as f: sha=hashlib.file_digest(f,"sha256").hexdigest()
    print(f"{abi} versionCode={version} signer={pin} size={size} bytes sha256={sha}")
    return size

def main():
    version=int(os.environ["ARC_TV_TEST_VERSION_CODE"])
    require(version>1570,"Version must increase")
    pin=pathlib.Path("scripts/arc-rebuild/syncpilot-signer.sha256").read_text().strip().lower()
    require(re.fullmatch(r"[0-9a-f]{64}",pin),"Invalid certificate pin")
    tools=sorted(pathlib.Path(os.environ["ANDROID_HOME"],"build-tools").glob("*/aapt"),key=lambda p:tuple(int(x) for x in re.findall(r"\d+",p.parent.name)))
    require(bool(tools),"Missing Android build tools")
    selected=select(pathlib.Path("app/build/outputs/apk"))
    sizes={abi:inspect(apk,abi,version,pin,tools[-1].parent) for abi,apk in selected.items()}
    # Preserve the 115 MB optimization goal; temporary user-approved publication limit is 120 MB.
    if any(v>115_000_000 for v in sizes.values()):
        print("Optimization target (115 MB) exceeded; further size optimization remains pending.")
    require(all(v<=120_000_000 for v in sizes.values()),"Size acceptance limit (120 MB) exceeded; review measurements before publishing")
    out=pathlib.Path("verified-tv-release")
    out.mkdir(exist_ok=False)
    for abi,apk in selected.items(): shutil.copyfile(apk,out/f"Arc-TV-Test-{abi}.apk")
    print("Both signed ARM TV release APKs verified.")

if __name__=="__main__":main()
