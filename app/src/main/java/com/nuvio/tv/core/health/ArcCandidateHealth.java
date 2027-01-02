package com.nuvio.tv.core.health;

/** A bounded, candidate-specific cooldown. Permission and unverified state are never bypassed. */
public final class ArcCandidateHealth {
    public enum State { WORKING, TEMPORARY, UNSUPPORTED, PERMISSION, UNVERIFIED }
    public enum FailureKind {
        HTTP_PERMISSION, HTTP_NOT_FOUND, HTTP_RATE_LIMIT, HTTP_SERVER, HTTP_OTHER,
        CONTAINER_MALFORMED, MANIFEST_MALFORMED, CONTAINER_UNSUPPORTED, MANIFEST_UNSUPPORTED,
        DECODER_FAILURE, DECODER_EXCEEDS_CAPABILITY, DECODER_UNSUPPORTED, NETWORK, TIMEOUT, UNKNOWN
    }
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
    /** Media3 parser codes describe container/manifest, not codec or HTTP availability. */
    public static FailureKind failureKind(int code, Integer http) {
        if (http != null) {
            if (http == 401 || http == 403) return FailureKind.HTTP_PERMISSION;
            if (http == 404) return FailureKind.HTTP_NOT_FOUND;
            if (http == 429) return FailureKind.HTTP_RATE_LIMIT;
            if (http >= 500 && http <= 599) return FailureKind.HTTP_SERVER;
            return FailureKind.HTTP_OTHER;
        }
        switch (code) {
            case 3001: return FailureKind.CONTAINER_MALFORMED;
            case 3002: return FailureKind.MANIFEST_MALFORMED;
            case 3003: return FailureKind.CONTAINER_UNSUPPORTED;
            case 3004: return FailureKind.MANIFEST_UNSUPPORTED;
            case 4004: return FailureKind.DECODER_FAILURE;
            case 4005: return FailureKind.DECODER_EXCEEDS_CAPABILITY;
            case 4006: return FailureKind.DECODER_UNSUPPORTED;
            case 2001: return FailureKind.NETWORK;
            case 1003: case 2002: return FailureKind.TIMEOUT;
            default: return FailureKind.UNKNOWN;
        }
    }
    /** Preserve the existing bounded candidate health policy; never charge unknown/unrelated errors. */
    public static State classify(int code,Integer http) {
        switch (failureKind(code,http)) {
            case HTTP_PERMISSION: return State.PERMISSION;
            case HTTP_RATE_LIMIT: case HTTP_SERVER: case NETWORK: case TIMEOUT: return State.TEMPORARY;
            case CONTAINER_MALFORMED: case MANIFEST_MALFORMED: case CONTAINER_UNSUPPORTED:
            case MANIFEST_UNSUPPORTED: case DECODER_FAILURE: case DECODER_EXCEEDS_CAPABILITY: case DECODER_UNSUPPORTED: return State.UNSUPPORTED;
            default: return State.UNVERIFIED;
        }
    }
}
