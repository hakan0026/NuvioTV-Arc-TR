package com.nuvio.tv.core.health;

/** A bounded, candidate-specific cooldown. Permission and unverified state are never bypassed. */
public final class ArcCandidateHealth {
    public enum State { WORKING, TEMPORARY, UNSUPPORTED, PERMISSION, UNVERIFIED }
    public static final long COOLDOWN_MS=15*60*1000L;
    public static final class Record {
        public final State state; public final int failures; public final long until;
        public Record(State state,int failures,long until) {
            this.state=state; this.failures=Math.max(0,Math.min(2,failures)); this.until=Math.max(0,until);
        }
    }
    public static Record empty() { return new Record(State.UNVERIFIED,0,0); }
    public static Record failure(Record previous, State state,long now) {
        if (state==State.PERMISSION) return new Record(state,0,0);
        if (state!=State.TEMPORARY && state!=State.UNSUPPORTED) return previous;
        int count = previous.state==state ? Math.min(2,previous.failures+1) : 1;
        return new Record(state,count,count>=2 ? now+COOLDOWN_MS : 0);
    }
    public static boolean canAuto(Record record,long now,boolean authorized) {
        return authorized && record.state!=State.PERMISSION && !(record.until>now);
    }
    public static Record success() { return new Record(State.WORKING,0,0); }
    public static Record reset() { return empty(); }
    /** Classify an observed, fatal error only. Unknown and unrelated errors are not charged. */
    public static State classify(int code,Integer http) {
        if (http!=null) {
            if (http==401 || http==403) return State.PERMISSION;
            if (http==429 || http>=500 && http<=599) return State.TEMPORARY;
            return State.UNVERIFIED;
        }
        if (code==3001 || code==3002 || code==3003 || code==3004 || code==4004 || code==4005)
            return State.UNSUPPORTED;
        if (code==2001 || code==2002 || code==1003) return State.TEMPORARY;
        return State.UNVERIFIED;
    }
}
