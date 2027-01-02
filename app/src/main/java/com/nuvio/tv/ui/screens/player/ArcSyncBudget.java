package com.nuvio.tv.ui.screens.player;

/** Main-thread operation state; timestamps are elapsedRealtime, never media positions.
 * No completion after the absolute deadline, no implicit restart on seek/pause. */
public final class ArcSyncBudget {
    public static final long LIMIT_MS = 60_000L;
    public static final long TARGET_MIN_MS = 5_000L, TARGET_MAX_MS = 15_000L;
    public static final int MAX_ATTEMPTS = 3;
    public enum Phase { PREPARATION, BUFFER, ANALYSIS, APPLY }
    public enum End { RUNNING, SUCCESS, NO_MATCH, TIMEOUT, MANUAL, CANCELLED }
    private final long start;
    private long last;
    private final long[] times = new long[Phase.values().length];
    private Phase phase = Phase.PREPARATION;
    private End end = End.RUNNING;
    private int attempts;

    public ArcSyncBudget(long now) { start = last = now; }
    public long deadline() { return start + LIMIT_MS; }
    public boolean running(long now) {
        if (end == End.RUNNING && now >= deadline()) finish(End.TIMEOUT, deadline());
        return end == End.RUNNING;
    }
    private void accrue(long now) {
        long at = Math.max(last, Math.min(now, deadline()));
        times[phase.ordinal()] += at - last;
        last = at;
    }
    public void phase(Phase next, long now) {
        if (running(now) && phase != next) { accrue(now); phase = next; }
    }
    public boolean beginAnalysis(long now) {
        if (!running(now) || attempts >= MAX_ATTEMPTS || phase == Phase.ANALYSIS) return false;
        attempts++;
        phase(Phase.ANALYSIS, now);
        return true;
    }
    public void miss(long now) {
        if (!running(now)) return;
        if (attempts >= MAX_ATTEMPTS) finish(End.NO_MATCH, now);
        else phase(Phase.BUFFER, now);
    }
    public void finish(End outcome, long now) {
        if (end != End.RUNNING || outcome == End.RUNNING) return;
        accrue(now);
        end = now >= deadline() ? End.TIMEOUT : outcome;
    }
    public End end() { return end; }
    public int attempts() { return attempts; }
    public long elapsed(long now) { return end == End.RUNNING ? Math.max(0, Math.min(now, deadline()) - start) : last-start; }
    public long time(Phase p, long now) {
        return times[p.ordinal()] + (end == End.RUNNING && p == phase ? Math.max(0, Math.min(now, deadline())-last) : 0);
    }
    public long remaining(long now) { return running(now) ? Math.max(0, deadline()-now) : 0; }
    public String report(long now) {
        running(now);
        return "İşlem süresi: " + elapsed(now) + " ms · hazırlık: " + time(Phase.PREPARATION,now)
            + " ms · tampon/örnek: " + time(Phase.BUFFER,now) + " ms · analiz: " + time(Phase.ANALYSIS,now)
            + " ms · uygulama: " + time(Phase.APPLY,now) + " ms · deneme: " + attempts + " · " + end;
    }
}
