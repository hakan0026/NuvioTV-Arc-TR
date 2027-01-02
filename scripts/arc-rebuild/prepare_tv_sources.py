#!/usr/bin/env python3
"""Generate the already approved common Android sources for TV only.

The old pinned recipe stays untouched for the backup. Never execute its build,
publication or provider tasks; exclude the handheld test pad and touch hooks.
"""
import argparse
import hashlib
import os
from pathlib import Path
import re
import subprocess
import tempfile

RECIPE = Path(".github/workflows/dublaj-denetim.yml")
EXPECTED = "d7d0cb5dd3529f4d4697d0eb22ef80a32ccebbde"
NAMES = (
    "Prepare local properties",
    "Telefon için dokunma desteği ve ekran kumandası ekle",
    "Ses eşleştirme ve ölçüm",
    "Kumanda, liste eşitleme, kimlik ve ses denetimleri",
    "Senkron ilk ölçüm tekrar aralığı",
    "Kişisel sunucu ses adayları ve süre göstergesi",
    "Arama zaman sınırı ve iptal denetimi",
    "Android metadata validation and diagnostics",
)


def replace_once(text, old, new):
    if text.count(old) != 1:
        raise ValueError("Unexpected legacy source-generation anchor")
    return text.replace(old, new, 1)


def cut_between(text, start, end, replacement=""):
    if text.count(start) != 1 or text.count(end) != 1:
        raise ValueError("Unexpected TV/mobile split anchor")
    first = text.index(start)
    last = text.index(end, first + len(start))
    return text[:first] + replacement + text[last:]


def tv_only(script):
    # Keep the common list/auth/audio hooks, not the former phone label, landscape
    # injection, synthetic screen remote or touch input for the phone test.
    script = cut_between(script, 'gradle = Path("app/build.gradle.kts")\n',
                         "activity=src/'MainActivity.kt'\n",
                         'src = Path("app/src/main/java/com/nuvio/tv")\n')
    script = cut_between(script, 'inject("PlayerScreen", "import androidx.compose.ui.Modifier\\n",',
                         'inject("PlayerScreen", "    val isRtl = isRtlLayout()\\n",')
    script = cut_between(script, 'change(player / "PlayerScreen.kt", """        duration = playbackTimeline.duration,',
                         "hooks = [\n")
    # ArcDevice and ArcExoReport are shared by account and diagnostics.
    # The PhoneTestPad class remains in the immutable historical recipe, not TV.
    script = replace_once(script,
                         "cat > app/src/main/java/com/nuvio/tv/PhoneTestPad.kt <<'KOTLIN'",
                         "cat > app/src/main/java/com/nuvio/tv/ArcLegacyDeviceReport.kt <<'KOTLIN'")
    marker = "internal object PhoneTestPad {\n"
    if script.count(marker) != 1:
        raise ValueError("Unexpected phone-only class")
    start = script.index(marker)
    end = script.index("\nKOTLIN", start)
    script = script[:start] + script[end+1:]
    forbidden = ("PhoneTestPad", "phone_test_title", "phoneCanHold", "onBarTap =",
                 ".pointerInput(duration, warming", "SCREEN_ORIENTATION_SENSOR_LANDSCAPE")
    if any(value in script for value in forbidden):
        raise ValueError("Phone-only UI leaked into TV generation")
    if "internal object ArcExoReport" not in script or "internal object ArcDevice" not in script:
        raise ValueError("Shared account/diagnostics helper missing")
    return script


def source_steps():
    raw = RECIPE.read_bytes()
    actual = hashlib.sha1(b"blob " + str(len(raw)).encode() + b"\0" + raw).hexdigest()
    if actual != EXPECTED:
        raise ValueError("Legacy recipe changed; review its source preparation before reuse")
    sections = re.split(r"(?m)^      - name: (.+)\n", raw.decode())
    entries = dict(zip(sections[1::2], sections[2::2]))
    for name in NAMES:
        block = entries[name].split("        run: |\n", 1)[1]
        lines = []
        for line in block.splitlines():
            if line and not line.startswith("          "):
                break
            lines.append(line[10:] if line else "")
        script = "\n".join(lines) + "\n"
        if not lines:
            raise ValueError("Empty source step")
        yield name, tv_only(script) if name == NAMES[1] else script


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check-only", action="store_true")
    args = parser.parse_args()
    steps = list(source_steps())
    with tempfile.TemporaryDirectory() as tmp:
        path = Path(tmp)
        # In compile-only jobs none of the catalog refresh network I/O is necessary.
        (path / "sitecustomize.py").write_text(
            "import urllib.request\n"
            "def _offline(*a,**k):\n"
            "    raise OSError('TV compile only: catalog refresh disabled')\n"
            "urllib.request.urlopen = _offline\n",
            encoding="utf-8",
        )
        env = dict(os.environ, LOCAL_PROPERTIES_BASE64="", LOCAL_DEV_PROPERTIES_BASE64="")
        env["PYTHONPATH"] = tmp + (os.pathsep + env["PYTHONPATH"] if env.get("PYTHONPATH") else "")
        for name, script in steps:
            file = path / "prepare.sh"
            file.write_text(script, encoding="utf-8")
            subprocess.run(["bash", "-n", str(file)], check=True)
            # Check each embedded Python program without executing it.
            for match in re.finditer(r"<<'([A-Z0-9_]+)'[^\n]*\n(.*?)\n\1(?:\n|$)", script, re.S):
                if match.group(1).startswith("PY"):
                    compile(match.group(2), "<legacy-source-step>", "exec")
            if not args.check_only:
                print("Generating pinned common source step:", name, flush=True)
                subprocess.run(["bash", "-e", "-o", "pipefail", str(file)], env=env, check=True)
    if not args.check_only:
        # The explicit local-document route is isolated from the retained dual-player/provider UI.
        player_dir = Path("app/src/main/java/com/nuvio/tv/ui/screens/player")
        panel = player_dir / "AudioSelectionOverlay.kt"
        panel.write_text(replace_once(panel.read_text(encoding="utf-8"),
            'if (!editorOpen) PanelActionRow("Dublaj listem", { dubOpen = true })',
            'if (!editorOpen && !labController.arcLocalAudio.local()) PanelActionRow("Dublaj listem", { dubOpen = true })'),
            encoding="utf-8")
        init = player_dir / "PlayerRuntimeControllerInitialization.kt"
        init.write_text(replace_once(init.read_text(encoding="utf-8"),
            'if (_exoPlayer === this@apply) arcDubLab.playing(this@apply)',
            'if (_exoPlayer === this@apply && !arcLocalAudio.local()) arcDubLab.playing(this@apply)'),
            encoding="utf-8")
        from patch_tv_sync import patch
        patch(player_dir)
        from patch_source_safety import patch as patch_safety
        patch_safety(Path.cwd())
        # Pure developer beep fixture: keep only in Debug, with Debug-only controls.
        demo = Path("app/src/main/assets/arc_dub_test.wav")
        if not demo.is_file():
            raise ValueError("Expected generated debug audio fixture")
        debug = Path("app/src/debug/assets/arc_dub_test.wav")
        debug.parent.mkdir(parents=True, exist_ok=True)
        if debug.exists():
            raise ValueError("Unexpected duplicate debug audio fixture")
        demo.replace(debug)
    print("TV source preparation contract passed (no APK packaging)")


if __name__ == "__main__":
    main()
