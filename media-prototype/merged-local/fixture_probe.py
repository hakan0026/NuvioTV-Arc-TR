#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Offline, synthetic-file-only experiment; not an Android playback test."""
import array
import hashlib
import json
import math
import pathlib
import random
import statistics
import subprocess
import sys
import tempfile
import wave

SR = 48000
DURATION = 12
EVENTS = (.8, 1.9, 3.4, 5.2, 7.0, 9.1, 10.5)
CHECKS = []

def cmd(*args, binary=False):
    p = subprocess.run(args, stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True)
    return p.stdout if binary else p.stdout.decode()

def ff(*args):
    return cmd("ffmpeg", "-nostdin", "-hide_banner", "-loglevel", "error", "-y", *map(str, args))

def info(path):
    return json.loads(cmd("ffprobe", "-v", "error", "-show_streams", "-show_format", "-of", "json", str(path)))

def check(name, ok):
    if not ok:
        raise AssertionError(name)
    CHECKS.append(name)
    print("PASS", name, flush=True)

def samples(path, track=0):
    data = cmd("ffmpeg", "-nostdin", "-v", "error", "-i", str(path), "-map", f"0:a:{track}",
               "-ac", "1", "-ar", str(SR), "-f", "s16le", "-", binary=True)
    s = array.array("h")
    s.frombytes(data)
    if sys.byteorder != "little":
        s.byteswap()
    return s

def synth(path, events, duration, channels=2):
    """Short deterministic non-musical noise bursts; no external media."""
    size = round(duration * SR)
    values = array.array("h", [0]) * (size * channels)
    rng = random.Random(37)
    for t in events:
        start = round(t * SR)
        for n in range(round(.11 * SR)):
            if start+n >= size:
                break
            env = min(1., n/480, (.11 * SR - n)/480)
            v = round(rng.uniform(-12000, 12000) * env)
            for c in range(channels):
                values[(start+n)*channels+c] = v
    if sys.byteorder != "little":
        values.byteswap()
    with wave.open(str(path), "wb") as out:
        out.setnchannels(channels); out.setsampwidth(2); out.setframerate(SR)
        out.writeframes(values.tobytes())

def peaks(s):
    step = SR//100
    active = []
    for i in range(0, len(s)-step+1, step):
        block = s[i:i+step]
        active.append(sum(int(x)*int(x) for x in block)/step > 180000)
    result = []
    i = 0
    while i < len(active):
        if not active[i]:
            i += 1; continue
        start = i
        while i < len(active) and active[i]: i += 1
        if i-start >= 5: result.append(start/100)
    return result

def estimate(original, external):
    """Fixture-only event match. Do not assume this generalizes to speech/film."""
    if len(original) != len(external) or len(original) < 5:
        return None
    a, b = statistics.mean(original), statistics.mean(external)
    den = sum((x-a)**2 for x in original)
    if den <= 0:
        return None
    speed = sum((x-a)*(y-b) for x,y in zip(original, external))/den
    delay = b-speed*a
    residual = max(abs(y-(delay+speed*x)) for x,y in zip(original,external))
    if not (.95 <= speed <= 1.05 and abs(delay) <= 1 and residual <= .025):
        return None
    return delay, speed, residual

def prepare(source, out, delay, speed, manual=0):
    """Render an aligned local fixture; preserve pitch via FFmpeg atempo.
    Positive manual delay means audio sounds later; duration matches picture.
    """
    if not all(math.isfinite(x) for x in (delay,speed,manual)) or not (.95 <= speed <= 1.05 and abs(delay) <= 1 and abs(manual) <= .5):
        raise ValueError("outside synthetic fixture budget")
    filters = []
    if delay >= 0: filters += [f"atrim=start={delay:.6f}", "asetpts=PTS-STARTPTS"]
    filters.append(f"atempo={speed:.8f}")
    # Apply speed first. A separate PCM pass makes the manual offset independent
    # of filter buffering/timestamps and exact to a sample.
    filters += ["apad", f"atrim=duration={DURATION}", "asetpts=PTS-STARTPTS"]
    with tempfile.TemporaryDirectory(prefix="arc-aligned-") as tmp:
        base = pathlib.Path(tmp)/"aligned.wav"
        ff("-i", source, "-af", ",".join(filters), "-c:a", "pcm_s16le", base)
        shift = manual + max(0., -delay/speed)
        with wave.open(str(base), "rb") as inp:
            params=inp.getparams()
            frames=inp.readframes(inp.getnframes())
        width=params.nchannels*params.sampwidth
        n=round(shift*params.framerate)
        if n>0: frames=b"\x00"*(width*n)+frames
        if n<0: frames=frames[width*(-n):]
        target=round(DURATION*params.framerate)*width
        frames=(frames+b"\x00"*max(0,target-len(frames)))[:target]
        with wave.open(str(out),"wb") as sink:
            sink.setparams(params)
            sink.writeframes(frames)

def channel_check(path, expected, codec):
    s = next(x for x in info(path)["streams"] if x["codec_type"]=="audio")
    ff("-i", path, "-map", "0:a:0", "-f", "null", "-")
    check(f"{codec} {expected}ch real decoder", s["channels"]==expected and s["codec_name"]==codec)

class Session:
    """Deterministic transport contract; not Android or decoder state."""
    def __init__(self):
        self.position=0.; self.playing=False; self.external=False
    def tick(self, seconds): 
        if self.playing: self.position=min(DURATION,self.position+seconds)
    def seek(self, seconds): self.position=max(0.,min(DURATION,seconds))
    def attach(self, validated):
        if validated: self.external=True
    def fallback(self): self.external=False

def run(root):
    root.mkdir(parents=True,exist_ok=True)
    orig=root/"original.wav"; shifted=root/"shifted.wav"; main=root/"main.mp4"
    aligned=root/"prepared.wav"; manual=root/"manual.wav"; early=root/"manual-early.wav"; merged=root/"one-timeline.mkv"
    synth(orig,EVENTS,DURATION)
    synth(shifted,[.3+1.04*t for t in EVENTS],DURATION*1.04+.5)
    ff("-f","lavfi","-i",f"testsrc2=size=320x180:rate=25:duration={DURATION}","-i",orig,
       "-map","0:v","-map","1:a","-c:v","libx264","-preset","ultrafast","-pix_fmt","yuv420p",
       "-c:a","aac","-t",DURATION,main)
    original=peaks(samples(main)); external=peaks(samples(shifted))
    fit=estimate(original,external)
    check("real PCM fixed offset + drift estimated", fit is not None and abs(fit[0]-.3)<.025 and abs(fit[1]-1.04)<.004)
    check("missing/ambiguous event series rejected", estimate(original,external[:-1]) is None and estimate([1]*5,[1]*5) is None)
    check("inconsistent timing rejected", estimate(original,[v+(.2 if i==2 else 0) for i,v in enumerate(external)]) is None)
    fixed=root/"fixed.wav"
    synth(fixed,[.22+t for t in EVENTS],DURATION+.5)
    fixed_fit=estimate(original,peaks(samples(fixed)))
    check("pure fixed offset independent of drift",fixed_fit is not None and abs(fixed_fit[0]-.22)<.025 and abs(fixed_fit[1]-1)<.004)
    prepare(shifted,aligned,fit[0],fit[1])
    prepare(shifted,manual,fit[0],fit[1],.15)
    prepare(shifted,early,fit[0],fit[1],-.15)
    def compare(path,offset):
        seen=peaks(samples(path))
        return len(seen)==len(original) and max(abs(y-x-offset) for x,y in zip(original,seen))<.08
    check("real decoded aligned events within 80 ms",compare(aligned,0))
    check("manual +150 ms changes real audio events",compare(manual,.15))
    check("manual -150 ms changes real audio events",compare(early,-.15))
    check("prepared exact common duration", all(abs(float(info(p)["format"]["duration"])-DURATION)<.002 for p in (aligned,manual,early)))
    # Matroska mux is a separate offline evidence test, not the Media3 merge operation.
    ff("-i",main,"-i",aligned,"-map","0:v:0","-map","0:a:0","-map","1:a:0","-c","copy",merged)
    streams=info(merged)["streams"]
    check("shared timestamp container has video and two audio tracks", [s["codec_type"] for s in streams]==["video","audio","audio"])
    check("merged external events on common timeline",len(peaks(samples(merged,1)))==len(original) and max(abs(a-b) for a,b in zip(peaks(samples(merged,1)),original))<.08)
    check("single shared container duration preserved",abs(float(info(merged)["format"]["duration"])-DURATION)<.06)
    def video_hash(path, start=None):
        args=[] if start is None else ["-ss",str(start)]
        tail=[] if start is None else ["-t","1"]
        return cmd("ffmpeg","-nostdin","-v","error",*args,"-i",str(path),*tail,"-map","0:v:0","-f","framemd5","-")
    def payload(h): return [l.rsplit(",",1)[-1].strip() for l in h.splitlines() if l and not l.startswith("#")]
    baseline=payload(video_hash(main))
    check("all decoded video frames unchanged by offline merge",baseline==payload(video_hash(merged)) and len(baseline)==300)
    for pos in (8,2,6):
        h=payload(video_hash(merged,pos))
        check(f"real file forward/back seek decode at {pos}s",len(h)>=23 and h[0] in baseline and abs(baseline.index(h[0])-round(pos*25))<=2 and h==baseline[baseline.index(h[0]):baseline.index(h[0])+len(h)])
        ff("-ss",pos,"-i",merged,"-t","1","-map","0:a:1","-f","null","-")
    session=Session(); session.playing=True; session.tick(3); session.attach(True)
    check("attach preserves current position/state (model)",session.position==3 and session.playing)
    session.seek(9); session.seek(2); session.playing=False; session.tick(4)
    check("forward/back seek and pause freeze (model)",session.position==2)
    session.playing=True; session.tick(1)
    check("resume from paused position (model)",session.position==3)
    session.fallback()
    check("post-attach failure restores original state (model, no gap claim)",not session.external and session.position==3 and session.playing)
    before=hashlib.sha256(main.read_bytes()).hexdigest()
    short=root/"short.wav"
    synth(short,[.8,1.9],3)
    check("short candidate detected before merge",abs(float(info(short)["format"]["duration"])-DURATION)>.1)
    try:
        prepare(shifted, root/"unsafe.wav", 0, 1.4)
        refused=False
    except ValueError: refused=True
    check("out-of-budget speed rejected before output",refused and not (root/"unsafe.wav").exists())
    bad=root/"malformed.m4a"; bad.write_bytes(b"synthetic invalid container; not audio")
    try:
        samples(bad); valid=True
    except subprocess.CalledProcessError:
        valid=False
    check("invalid format rejected by real decoder (not Android 3003)",not valid)
    session.attach(valid); session.tick(1)
    check("preflight failure leaves original playing (model)",not session.external and session.position==4 and session.playing)
    check("original media unchanged and decodes after rejection",hashlib.sha256(main.read_bytes()).hexdigest()==before and payload(video_hash(main))==baseline)
    stereo=root/"stereo.m4a"; multi=root/"surround51.ac3"; eac=root/"surround51.eac3"; eight=root/"surround71.flac"
    ff("-i",aligned,"-c:a","aac",stereo)
    ff("-i",aligned,"-af","pan=5.1|FL=c0|FR=c1|FC=c0|LFE=c0|BL=c0|BR=c1","-c:a","ac3",multi)
    ff("-i",aligned,"-af","pan=5.1|FL=c0|FR=c1|FC=c0|LFE=c0|BL=c0|BR=c1","-c:a","eac3",eac)
    ff("-i",aligned,"-af","pan=7.1|FL=c0|FR=c1|FC=c0|LFE=c0|BL=c0|BR=c1|SL=c0|SR=c1","-c:a","flac",eight)
    for p,n,c in [(stereo,2,"aac"),(multi,6,"ac3"),(eac,6,"eac3"),(eight,8,"flac")]: channel_check(p,n,c)
    for label,p,offset in [("auto",aligned,0),("manual late",manual,.15),("manual early",early,-.15)]:
        max_err=1000*max(abs(y-x-offset) for x,y in zip(original,peaks(samples(p))))
        print(f"MAX_EVENT_ERROR {label}: {max_err:.1f}ms (10ms bins)")
    print(f"FIT delay={fit[0]:.6f}s speed={fit[1]:.8f} residual={fit[2]*1000:.1f}ms")
    print(f"TOTAL {len(CHECKS)}; Media3 Android runtime NOT executed")

if __name__ == "__main__":
    # Explicit fixture directory is optional; never read external or remote media.
    if len(sys.argv)>1:
        path=pathlib.Path(sys.argv[1])
        if path.exists() and any(path.iterdir()): raise SystemExit("fixture directory must be new or empty")
        run(path)
    else:
        with tempfile.TemporaryDirectory(prefix="arc-local-fixture-") as tmp: run(pathlib.Path(tmp))
