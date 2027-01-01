// SPDX-License-Identifier: GPL-3.0-only
package org.arc.localprobe;

import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.Tracks;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.FileDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.MergingMediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * Isolated adapter for the generated main.mp4 + prepared.wav fixture only.
 * Not a production controller. Use a dedicated ExoPlayer on its application thread.
 * No network, extension, language override, or media-provider integration.
 *
 * A rejected preflight does not mutate the player. A post-merge fault restores
 * the main source, which may buffer; gapless recovery is NOT promised.
 */
@UnstableApi
public final class Media3MergedFixture implements AutoCloseable {
    public enum Result { ORIGINAL, PREPARING, SELECTION_REQUESTED, MERGED, PREFLIGHT_REJECTED, ROLLBACK, MAIN_ERROR }
    private final ExoPlayer player;
    private final File root;
    private final File video;
    private long lastReadyPosition;
    private boolean requestedPlay, merged, pendingTrack, closed;
    private Result result = Result.ORIGINAL;
    private int lastErrorCode;
    private String lastErrorName = "";

    public Media3MergedFixture(ExoPlayer dedicatedPlayer, File generatedFixtureDirectory) throws IOException {
        player = dedicatedPlayer;
        root = generatedFixtureDirectory.getCanonicalFile();
        video = fixture("main.mp4");
        player.addListener(listener);
    }

    public Result result() { return result; }
    public enum Variant {
        ALIGNED("prepared.wav"), LATE_150_MS("manual.wav"), EARLY_150_MS("manual-early.wav");
        private final String name;
        Variant(String name) { this.name = name; }
    }
    public int errorCode() { return lastErrorCode; }
    public String errorName() { return lastErrorName; }

    private File fixture(String fixedName) throws IOException {
        File f = new File(root, fixedName).getCanonicalFile();
        if (!root.equals(f.getParentFile()) || !f.isFile()) throw new IOException("fixture missing or outside root");
        return f;
    }

    private static MediaSource fileSource(File file) {
        // A FileDataSource, not DefaultDataSource: no network protocols.
        return new ProgressiveMediaSource.Factory(FileDataSource::new)
                .createMediaSource(MediaItem.fromUri(Uri.fromFile(file)));
    }

    // Header/track/sample sanity check, not proof of complete decoder support.
    private static long inspectPrepared(File file) throws IOException {
        MediaExtractor ex = new MediaExtractor();
        try {
            ex.setDataSource(file.getCanonicalPath());
            if (ex.getTrackCount() != 1) throw new IOException("expected one synthetic audio track");
            MediaFormat fmt = ex.getTrackFormat(0);
            String mime = fmt.getString(MediaFormat.KEY_MIME);
            if (mime == null || !mime.startsWith("audio/") || !fmt.containsKey(MediaFormat.KEY_DURATION))
                throw new IOException("invalid audio track");
            long durationUs = fmt.getLong(MediaFormat.KEY_DURATION);
            ex.selectTrack(0);
            if (durationUs <= 0 || ex.readSampleData(ByteBuffer.allocate(65536), 0) <= 0)
                throw new IOException("no readable audio sample");
            return durationUs / 1000L;
        } finally {
            ex.release();
        }
    }

    private void replace(MediaSource source, long position) {
        player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_AUDIO).build());
        player.setMediaSource(source, position);
        player.prepare();
        player.setPlayWhenReady(requestedPlay);
    }

    public void startOriginal(boolean play) {
        requestedPlay = play; lastReadyPosition = 0;
        merged = false; pendingTrack = false; result = Result.ORIGINAL;
        replace(fileSource(video), 0);
    }

    /** Attach only a locally generated, aligned fixture of the same duration. */
    public boolean attachPrepared() { return attachPrepared(Variant.ALIGNED); }

    public boolean attachPrepared(Variant variant) {
        if (closed || merged || player.getPlaybackState() != Player.STATE_READY) return false;
        final File prepared;
        try {
            prepared = fixture(variant.name);
            long duration = player.getDuration();
            if (duration <= 0 || Math.abs(inspectPrepared(prepared) - duration) > 100)
                throw new IOException("duration mismatch");
        } catch (IOException | RuntimeException invalid) {
            result = Result.PREFLIGHT_REJECTED;
            return false; // Current media source, tracks and playWhenReady are untouched.
        }
        lastReadyPosition = player.getCurrentPosition();
        requestedPlay = player.getPlayWhenReady();
        try {
            // Both generated inputs have the same origin. Never shorten the main timeline.
            MediaSource combined = new MergingMediaSource(false, false, fileSource(video), fileSource(prepared));
            merged = true; pendingTrack = true; result = Result.PREPARING;
            replace(combined, lastReadyPosition);
            return true;
        } catch (RuntimeException badMerge) {
            merged = true;
            rollback();
            return false;
        }
    }

    public void seek(long positionMs) {
        if (positionMs < 0) throw new IllegalArgumentException("negative position");
        long duration = player.getDuration();
        lastReadyPosition = duration > 0 ? Math.min(positionMs, duration) : positionMs;
        player.seekTo(lastReadyPosition);
    }

    public void pause() { samplePosition(); requestedPlay = false; player.pause(); }
    public void resume() { requestedPlay = true; player.play(); }

    /** Called by a dedicated fixture harness's timer to preserve recovery position. */
    public void samplePosition() {
        if (player.getPlaybackState() == Player.STATE_READY) lastReadyPosition = player.getCurrentPosition();
    }

    private void chooseFixtureTrack(Tracks tracks) {
        if (!merged) return;
        for (Tracks.Group group : tracks.getGroups()) {
            if (group.getType() != C.TRACK_TYPE_AUDIO || !group.getMediaTrackGroup().id.startsWith("1:")) continue;
            for (int i = 0; i < group.length; i++) {
                if (!group.isTrackSupported(i)) continue;
                if (group.isTrackSelected(i)) {
                    pendingTrack = false;
                    result = Result.MERGED; // track selected, not proof of audible output
                    return;
                }
                if (!pendingTrack) return;
                pendingTrack = false;
                result = Result.SELECTION_REQUESTED;
                player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
                        .setOverrideForType(new TrackSelectionOverride(group.getMediaTrackGroup(), i)).build());
                return;
            }
        }
    }

    private void rollback() {
        if (!merged) return;
        merged = false; pendingTrack = false; result = Result.ROLLBACK;
        try {
            replace(fileSource(video), lastReadyPosition);
        } catch (RuntimeException failedOriginalPreparation) {
            result = Result.MAIN_ERROR;
        }
    }

    private final Player.Listener listener = new Player.Listener() {
        @Override public void onTracksChanged(Tracks tracks) { chooseFixtureTrack(tracks); }
        @Override public void onPlaybackStateChanged(int state) {
            if (state == Player.STATE_READY) {
                samplePosition();
                chooseFixtureTrack(player.getCurrentTracks());
                if (merged && pendingTrack) rollback();
            }
        }
        @Override public void onPlayerError(PlaybackException error) {
            lastErrorCode = error.errorCode;
            lastErrorName = error.getErrorCodeName();
            // A merged error cannot always be attributed to one child. Do not call it "external".
            if (merged) rollback();
            else result = Result.MAIN_ERROR; // no retry loop
        }
    };

    @Override public void close() {
        if (closed) return;
        player.removeListener(listener);
        closed = true;
    }
}
