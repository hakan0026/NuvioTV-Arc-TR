package com.nuvio.tv.ui.screens.player;

import java.util.Locale;

/** Only explicit, readable document candidates with compatible metadata are eligible. */
public final class ArcLocalMergePolicy {
    private ArcLocalMergePolicy() {}
    public enum Reason {
        READY, NOT_AUTHORIZED_DOCUMENT, SAME_DOCUMENT, UNSUPPORTED_MEDIA, DRM,
        INVALID_TRACKS, UNVERIFIED_LANGUAGE, INCOMPATIBLE_DURATION, UNSUPPORTED_CODEC,
        STALE_SESSION, PREFLIGHT_FAILED
    }

    public static Reason evaluate(boolean authorized, boolean sameDocument, boolean drm,
                                  int videoTracks, int originalAudioTracks, int externalVideos,
                                  int externalAudios, String language, long videoUs, long audioUs,
                                  boolean externalDecoder, boolean progressive) {
        if (!authorized) return Reason.NOT_AUTHORIZED_DOCUMENT;
        if (sameDocument) return Reason.SAME_DOCUMENT;
        if (drm) return Reason.DRM;
        if (!progressive) return Reason.UNSUPPORTED_MEDIA;
        // Keep an independently usable original audio track; never accept a video as a sidecar.
        if (videoTracks != 1 || originalAudioTracks < 1 || externalVideos != 0 || externalAudios != 1)
            return Reason.INVALID_TRACKS;
        String lang = language == null ? "" : language.trim().toLowerCase(Locale.ROOT);
        if (!lang.matches("tr(?:-[a-z]{2}|-[0-9]{3})?") && !lang.equals("tur") && !lang.equals("turkish"))
            return Reason.UNVERIFIED_LANGUAGE;
        if (videoUs <= 0 || audioUs <= 0 || Math.abs(videoUs - audioUs) > 250_000L)
            return Reason.INCOMPATIBLE_DURATION;
        if (!externalDecoder) return Reason.UNSUPPORTED_CODEC;
        return Reason.READY;
    }
}
