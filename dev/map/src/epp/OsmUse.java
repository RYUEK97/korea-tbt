package epp;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 0.4.0 (approvals 242, 245): when OsmFork is asked about the turn ahead, and which of its answers counts. A car whose own map is read asks it only once
 * that map has given no answer at all WAIT_MS after the first question about the turn, and no more once it has given one. An answer counts when two
 * lookups in a row found the same fork with the same picture, and stands for the rest of the turn (the car passes OpenStreetMap's
 * point before the phone's) until two others in a row say otherwise. The fork of a turn that was driven to its end is not the next turn's too (approval
 * 253): with a second fork close behind, the car's place still stands before the first one as the phone goes on. No clock and no reading of its own: a test and a replayed drive use it as the car does.
 */
final class OsmUse {
    static final long WAIT_MS = 3000L;

    private int id;
    private long since;
    private boolean told;
    private OsmFork.Fork last, held;
    /** the turn now: its kind and the least metres it had */
    private int type;
    private double least;
    /** the fork of the turn before, whether it is left out for the one now, and that turn's kind and last metres */
    private long before;
    private boolean out;
    private int beforeType;
    private double beforeM;
    /** a turn left with no more metres than this was driven to its end; its fork stood no more than BEYOND behind the phone's point */
    private static final double DONE = 60, BEYOND = 15, SAME = 10;
    /** a turn of the same kind with the old one's metres: the old one under a new number, or a new one without its own distance yet */
    private static final long OWN_MS = 1500L;

    /** engine: the car's own map is read; answered: it has an answer for this turn */
    boolean asks(int turn, int type, int junction, double metres, boolean engine, boolean answered, long now) {
        if (turn != id) {
            if (held != null) {
                before = least <= DONE && held.metres <= BEYOND ? held.node : 0;
                beforeType = this.type;
                beforeM = least;
            }
            out = false;
            this.type = type;
            least = metres;
            id = turn;
            since = now;
            told = false;
            last = held = null;
        }
        least = Math.min(least, metres);
        if (answered) told = true;
        if (before != 0 && !out) {
            if (type != beforeType || metres > beforeM + SAME) {
                out = true;
                if (held != null && held.node == before) last = held = null;
            } else if (now - since < OWN_MS) return false;
        }
        return soon(type, junction, metres) && (!engine || now - since >= WAIT_MS);
    }

    /** 1.1.0 (approval 317): asks() said no for now, but may say yes about this turn within WAIT_MS: the roads can be read for it meanwhile */
    boolean soon(int type, int junction, double metres) {
        return !told && junction == 0 && GuideFork.grade(type) && metres <= OsmFork.MOST;
    }

    /** the answer that counts now, nothing looked up */
    OsmFork.Fork held() {
        return held;
    }

    /** the point of the fork the lookup leaves out, 0 none */
    long passed() {
        return out ? before : 0;
    }

    /** what the lookup asks() called for has found (null nothing); the answer that counts, or null */
    OsmFork.Fork take(OsmFork.Fork f) {
        if (f != null && f.same(last)) held = f;
        last = f;
        return held;
    }
}
