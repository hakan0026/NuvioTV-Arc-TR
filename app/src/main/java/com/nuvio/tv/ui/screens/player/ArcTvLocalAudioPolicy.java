package com.nuvio.tv.ui.screens.player;

/** Session-only policy, independent of Android and Media3. */
public final class ArcTvLocalAudioPolicy {
    public static final int BIN_MS = 20;
    public static final int LIMIT_MS = 3000;
    private ArcTvLocalAudioPolicy() {}

    public static final class Session {
        private long generation;
        private boolean requested, active, manual;
        private int delayMs;

        public long request(int savedDelayMs, boolean savedManual) {
            generation++;
            requested = true;
            active = false;
            manual = savedManual;
            delayMs = clamp(savedDelayMs);
            return generation;
        }
        public long generation() { return generation; }
        public boolean current(long token) { return requested && token == generation; }
        public boolean requested() { return requested; }
        public boolean active() { return active; }
        public boolean manual() { return manual; }
        public int delayMs() { return delayMs; }

        public boolean confirm(long token, int available, int selected) {
            if (!current(token) || available != 1 || selected != 1) return false;
            active = true;
            return true;
        }
        public boolean manual(long token, int ms) {
            if (!current(token) || !active || Math.abs((long) ms) > LIMIT_MS) return false;
            manual = true;
            delayMs = ms;
            return true;
        }
        public boolean allowAuto(long token) {
            if (!current(token) || !active) return false;
            manual = false;
            return true;
        }
        public boolean measured(long token, Integer ms) {
            if (!current(token) || !active || manual || ms == null ||
                Math.abs((long) ms) > LIMIT_MS) return false;
            delayMs = ms;
            return true;
        }
        public boolean stop(long token) {
            if (!current(token)) return false;
            generation++;
            requested = active = manual = false;
            delayMs = 0;
            return true;
        }
    }

    public static long resumePosition(long pos, long duration) {
        return duration > 0 ? Math.max(0, Math.min(pos, duration-1)) : Math.max(0,pos);
    }

    public static String failureSource(boolean merged, String provenChild, String rendererMime) {
        if (!merged) return "video";
        if ("video".equals(provenChild) || "harici ses".equals(provenChild)) return provenChild;
        if (rendererMime != null && rendererMime.startsWith("video/")) return "video";
        if (rendererMime != null && rendererMime.startsWith("audio/")) return "harici ses";
        return "birleşik kaynak";
    }

    public static int clamp(int ms) { return Math.max(-LIMIT_MS, Math.min(LIMIT_MS, ms)); }

    /** A positive lag means external sound occurs later; delay the original video-relative sound
     *  by the opposite amount. Require two independently matching windows and a unique peak.
     *  Content with unrelated dialogue/effects is deliberately allowed to return no estimate. */
    public static Integer estimate(double[] original, double[] external) {
        if (original == null || external == null || original.length != external.length ||
            original.length < 700) return null;
        for (int i = 0; i < original.length; i++)
            if (!Double.isFinite(original[i]) || !Double.isFinite(external[i])) return null;
        int margin = LIMIT_MS / BIN_MS;
        int mid = original.length / 2;
        Integer a = peak(original, external, margin, mid);
        Integer b = peak(original, external, mid, original.length-margin);
        if (a == null || b == null || Math.abs(a-b) > 2) return null;
        return -(a+b)*BIN_MS/2;
    }

    private static Integer peak(double[] a, double[] b, int start, int end) {
        if (end-start < 150) return null;
        int max = LIMIT_MS/BIN_MS;
        double[] scores = new double[2*max+1];
        double best = Double.NEGATIVE_INFINITY;
        int lag = 0;
        for (int k = -max; k <= max; k++) {
            double s = correlation(a, b, start, end, k);
            scores[k+max] = s;
            if (s > best) { best = s; lag = k; }
        }
        double competitor = Double.NEGATIVE_INFINITY;
        for (int k = -max; k <= max; k++)
            if (Math.abs(k-lag)>3) competitor = Math.max(competitor, scores[k+max]);
        return best >= .80 && best-competitor >= .10 ? lag : null;
    }

    private static double correlation(double[] a, double[] b, int start, int end, int lag) {
        double x=0,y=0,xx=0,yy=0,xy=0;
        int n=end-start;
        for (int i=start; i<end; i++) {
            double u=a[i],v=b[i+lag];
            x+=u; y+=v; xx+=u*u; yy+=v*v; xy+=u*v;
        }
        double vx=xx-x*x/n, vy=yy-y*y/n;
        if (vx<1e-6 || vy<1e-6) return -1;
        return (xy-x*y/n)/Math.sqrt(vx*vy);
    }
}
