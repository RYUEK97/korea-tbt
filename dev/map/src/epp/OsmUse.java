package epp;

/**
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 *
 * 0.4.0 (approvals 242, 245): when OsmFork is asked about the turn ahead, and which of its answers counts. A car whose own map is read asks it only once
 * that map has given no answer at all WAIT_MS after the first question about the turn, and no more once it has given one. An answer counts when two
 * lookups in a row found the same fork with the same picture, and stands for the rest of the turn (the car passes OpenStreetMap's
 * point before the phone's) until two others in a row say otherwise. No clock and no reading of its own: a test and a replayed drive use it as the car does.
 */
final class OsmUse {
    static final long WAIT_MS = 3000L;

    private int id;
    private long since;
    private boolean told;
    private OsmFork.Fork last, held;

    /** engine: the car's own map is read; answered: it has an answer for this turn */
    boolean asks(int turn, int type, int junction, double metres, boolean engine, boolean answered, long now) {
        if (turn != id) {
            id = turn;
            since = now;
            told = false;
            last = held = null;
        }
        if (answered) told = true;
        return !told && junction == 0 && GuideFork.grade(type) && metres <= OsmFork.MOST && (!engine || now - since >= WAIT_MS);
    }

    /** what the lookup asks() called for has found (null nothing); the answer that counts, or null */
    OsmFork.Fork take(OsmFork.Fork f) {
        if (f != null && f.same(last)) held = f;
        last = f;
        return held;
    }
}
