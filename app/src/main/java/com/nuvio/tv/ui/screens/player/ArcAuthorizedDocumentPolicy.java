package com.nuvio.tv.ui.screens.player;

import java.util.Objects;

/** Pure local-document consent policy. A stored preference is never an OS permission. */
public final class ArcAuthorizedDocumentPolicy {
    public static final int MAX_DOCUMENTS = 24;
    private ArcAuthorizedDocumentPolicy() {}

    public static boolean sameProfile(int selectedProfile, int activeProfile) {
        return selectedProfile >= 0 && selectedProfile == activeProfile;
    }

    public static boolean reusable(int selectedProfile, int activeProfile,
                                   boolean readableDocument, boolean persistedRead,
                                   boolean supportedAudio, String savedStamp, String actualStamp) {
        return sameProfile(selectedProfile, activeProfile) && readableDocument && persistedRead &&
            supportedAudio && stamp(savedStamp) && Objects.equals(savedStamp, actualStamp);
    }

    public static boolean stamp(String value) {
        return value != null && value.matches("[1-9][0-9]{0,18}:[1-9][0-9]{0,18}");
    }
}
