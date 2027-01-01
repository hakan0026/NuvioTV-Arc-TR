# Isolated local-media timeline experiment

Scope: generated, non-musical synthetic noise bursts and test-pattern video only.
These files are not imported by the existing app or its Gradle configuration. No
streaming resources, network URLs, addon changes, copied reference code, APK or
build workflow. Original implementation under the repository's GPLv3 license.
The third-party reference overlay does not have a verified reuse license; no
source from it is incorporated.

## Reproduce offline evidence

Python 3.10+, FFmpeg with libx264/AAC/AC3/E-AC3/FLAC encoders, ffprobe:

```sh
python3 fixture_probe.py
# Or keep only generated synthetic files in a new/empty directory:
python3 fixture_probe.py /tmp/arc-local-fixtures
```

The script creates 12 seconds of test-pattern video, deterministic non-musical
noise markers, shifted audio and progressively encoded fixtures. It estimates
fixture-event offset/speed, renders time-adjusted audio (pitch-preserving
atempo plus an independent exact-sample manual shift), pads/trims to the video
duration and muxes a Matroska validation artifact with original and adjusted
audio. This is actual local media generation/decoding/muxing, **not** a
Media3 merge or a realtime lip-sync performance test. The event estimator is
limited to known synthetic markers, not a general dialogue matcher.

Results in RESULTS.txt were recorded on 2027-01-02. The transport checks labeled
model are state-contract tests only. No actual device or audio hardware was
tested. No files from the reference app or actual works were played. The
generated files are not committed.

## Standalone Android Media3 adapter

`android/` is an independent Android **library** project, with Media3 1.8.0,
AGP 8.13.2, Android SDK 36, Java 17. It is not referenced by the application's
Gradle settings, dependencies, source generation or tests. It has no Android
Internet permission, no URL resolver, and FileDataSource permits only local
progressive media. The adapter permits only fixed generated fixture names
in a canonical fixture directory. It deliberately does not handle online HLS,
encrypted media, provider integrations or production Turkish verification.

`Media3MergedFixture` uses one caller-owned dedicated ExoPlayer:
- startOriginal/attachPrepared: header/sample/duration preflight before
  switching; rejected preflight leaves player state and media untouched.
- MergingMediaSource(false, false, video, prepared audio): common timeline
  without clipping video duration to a short external source.
- Variant ALIGNED, LATE_150_MS and EARLY_150_MS correspond to prepared local
  files (not live delay processing). A supported audio track belonging to
  child 1 is selected; selection requested and selection reported are
  separate states, not audible-output confirmation.
- seek/pause/resume and samplePosition (a harness should poll while ready)
  preserve the requested transport position/state. On a merged player error,
  capture Media3 code/name only, without URI, credentials or error-message
  text; restore the original source once at the last sampled position.
  This may rebuffer. An error after attachment cannot always be isolated to
  the external child; do not label an unknown merged fault as external-only.
  close removes the listener; the caller releases its own dedicated player.

This adapter has **not** been Java/Android-compiled or executed here. Android SDK,
Gradle, emulator and device are not installed in the execution environment.
When explicitly approved, with a suitable SDK and Gradle, only the library
compile can be attempted (no APK):

```sh
gradle -p android compileDebugJavaWithJavac
```

The following actual Android tests remain mandatory before any integration:
1. Verify known local tracks and selection, initial first decoded/audio output
   and stable video timeline; compare the same 12-second generated fixture on
   current and merged models, including forward/back seek, pause/resume, manual
   variants, repeat reattachment and lifecycle release.
2. Reject missing/malformed/short fixture before source replacement; measure
   video frames, sound and stall duration. Trigger a genuine post-attach
   failure with a controlled defective local fixture, record actual Media3
   error code/name/phase and recovery position. Do not assume invalid media
   always raises 3003. Test one-child period incompatibility separately.
3. Verify original audio/video continue during failure; if a post-merge
   source error requires reprepare, measure the interruption rather than
   claiming it is gapless. Confirm subtitle/track selection and decoder
   hardware, including stereo, 5.1 and 7.1, on phone and TV. Audio format
   decoding in FFmpeg alone does not prove Media3 hardware/passthrough support.
4. Evaluate real-time processing, CPU/RAM, high-bitrate media, sustained sync,
   and user language validation only on authorized test clips. No actual
   personal media was supplied. No production code is modified by this test.

## Interpretation

Android's MergingMediaSource requires equal period counts; clipDurations=true
would align duration to the shortest source. The isolated adapter disables
clipping and preflights the generated matching-duration audio. It is an
experimental candidate, not proof that one-player playback is safer or faster
than the app's existing two-player error-isolation path. Preflight can reject
most invalid fixtures without touching main playback; after merging, a source
failure may require rebuilding the original media and cause interruption.

References: Android Media3 API documentation:
https://developer.android.com/reference/androidx/media3/exoplayer/source/MergingMediaSource
https://developer.android.com/reference/androidx/media3/common/PlaybackException
