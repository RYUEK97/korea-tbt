package epp;

import android.util.Log;

import java.io.IOException;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for Korea TBT on 2026-12-26.
 * Changed 2026-12-26: the road into the turn, the turn after it and the phone's steps. It went over a local socket to a map reader of its own; now (0.0.1) by KorNavi
 * to the one CarPlay asks. Which next turns are asked about (MapAsk.next) and that a
 * distance of the turn before tells no road are askNext and road of the K7 edition's KorTbt (2026-12, AGPL-3.0).
 */

/**
 * What the car's own map says of the turn ahead (epp/MapRead in the stock navigation's process, through KorNavi). KorTurn asks with each update and never
 * waits: the question goes out on a thread of its own, and the answer counts from the next update on. An answer to an earlier turn's
 * question is thrown away. When nobody answers, KorTurn goes by the phone alone.
 */
final class KorMap {
    private static final String TAG = "EPP-TBT";
    private static final long EVERY_MS = 900L, RETRY_MS = 10000L, KEEP_MS = 10000L;
    /**
     * 1.0.3 (approval 287): the first questions without an answer, SOON times at most, are followed by the next one after SOON_MS, not RETRY_MS: the
     * map reader is still getting ready. An answer lets them count anew; where nobody ever answers it is RETRY_MS for good after them
     */
    private static final long SOON_MS = 4000L;
    private static final int SOON = 2;
    /**
     * 1.0.3 (approval 286): so long after the phone's distance has changed a turn without a picture of the map's is asked about again without a new
     * one: the map confirms what it finds in a second look. No longer: a moving car would be asked about by a distance that is too old, and
     * one that stands gets no other answer
     */
    private static final long AGAIN_MS = 2500L;
    /** this near, a found one stays although the map finds it no more */
    private static final int STAY_M = 500;
    private static final int WAIT_MS = 3000;
    /** a step of the phone's distance is of use for so long */
    private static final long STEP_MS = 1500L;

    /**
     * far 0: the phone's far picture stays; near 0: the phone's near one; road and arrow: the enlarged picture's numbers, 0 for none.
     * ahead: read while the turn before it was still ahead
     */
    static final class Found {
        final int far, near, streets, dir, road, arrow;
        boolean ahead;

        private Found(int far, int near, int streets, int dir, int road, int arrow) {
            this.far = far;
            this.near = near;
            this.streets = streets;
            this.dir = dir;
            this.road = road;
            this.arrow = arrow;
        }

        /** the six numbers from i on, null when nothing was found */
        static Found of(int[] a, int i) {
            return a[i] == 0 && a[i + 1] == 0 ? null : new Found(a[i], a[i + 1], a[i + 2], a[i + 3], a[i + 4], a[i + 5]);
        }

        /** a plain turn's way onto a motorway and its junction are found each by itself: what this answer lacks stays as it was */
        Found with(Found old) {
            if (old == null) return this;
            boolean near = this.near == 0 && way(far) && old.near == KorRules.NEAR_TURN, far = this.far == 0 && way(old.far);
            Found f = near || far ? new Found(far ? old.far : this.far, near ? old.near : this.near, near ? old.streets : streets, near ? old.dir : dir,
                    road, arrow) : this;
            f.ahead = old.ahead;
            return f;
        }
    }

    /** the far pictures of the way onto a motorway */
    static boolean way(int far) {
        return far >= 160 && far <= 162;
    }

    interface Link {
        /** the answer to a line, or null when none is expected */
        String send(String line) throws IOException;
    }

    /** the tests put made-up answers here, and then nothing runs on another thread */
    static Link test;

    private static int key = -1, turn;
    private static Found found;
    private static long foundAt, nextAt = Long.MIN_VALUE;
    /** the engine's road type and link type of the road into the turn, or null */
    private static int[] road;
    /** the turn after it, with its way from the turn ahead, and what was found for it */
    private static int nextKey = -1, nextBetween;
    private static Found nextFound;
    /** the line to be sent, the time it was asked and the next turn it asks about; one is on its way */
    private static String line;
    private static long lineAt;
    private static int lineNext;
    private static boolean bye, running, asked;
    /** since when the turn ahead is asked about without any answer; -1: not asked, or answered */
    private static long openAt = -1;
    private static boolean heard;
    /** the last question had no answer at all; how many in a row */
    private static boolean nobody;
    private static int silent;
    /** an answer that is not shown yet */
    private static boolean news;
    /** the turn ahead is asked about and has no picture yet; the phone's last distance to it and since when it is that */
    private static boolean open;
    private static int openM = -1;
    private static long openMAt;
    /** so long the picture by the phone's lanes waits for the map's answer, as on CarPlay (approval 156) */
    private static final long ANSWER_MS = 5000L;
    /** km/h with that line */
    private static volatile int speed;

    private KorMap() {}

    /** the turn goes on under a new number, and so do those after it */
    static synchronized void same(int k) {
        if (key < 0) return;
        if (nextKey >= 0) nextKey += k - key;
        key = k;
    }

    /**
     * What is known of turn k. type 0: only the road into it is asked for. own: metres are the phone's for this turn, not counted from the turn
     * before; the road into the turn is told only then, else it could be the road into the turn just passed. way: the turn after it is a
     * motorway's. next: that turn, null when the map has nothing to say of it.
     */
    static synchronized Found at(int k, KorTurn.Row r, int type, int metres, boolean own, int kmh, boolean way, KorTurn.Row next, long now) {
        if (k != key) {
            // read ahead: only for the very turn that was announced
            found = nextFound != null && k == nextKey && r.between == nextBetween ? nextFound : null;
            if (found != null) found.ahead = true;
            foundAt = now;
            key = k;
            turn = turn % 1000000 + 1;
            road = null;
            stepM = -1;
            steps = stepSent = 0;
            nextKey = -1;
            nextFound = null;
            openAt = -1;
            // 0.4.2 (approval 264): a new turn is asked about at once, also in the long wait after no answer; with nobody there nothing waits for it
            heard = nobody;
            nextAt = now;
            openM = -1;
        }
        if (metres != openM) {
            openM = metres;
            openMAt = now;
        }
        if (next == null || next.key() != nextKey || next.between != nextBetween) {
            nextKey = next == null ? -1 : next.key();
            nextBetween = next == null ? 0 : next.between;
            nextFound = null;
        }
        if (found != null && metres > STAY_M && now - foundAt > KEEP_MS) found = null;
        if (own) step(metres, now);
        if (!MapAsk.asks(type, r.side, r.junction, metres, way)) return found;
        open = type != 0 && found == null;
        if (line != null) {
            // 0.3.0 (approval 213): the question before is still open. This turn's comes right after it: it waits for its answer from now on
            // (until 0.1.1 the lanes' own picture came up, went, and the map's came)
            if (openAt < 0 && !heard) openAt = now;
            return found;
        }
        // the way to a turn far ahead is known best as the phone's distance has just changed
        int at = steps != stepSent && metres > MapAsk.NEAR_M ? stepped(kmh, now) : -1;
        if (now < nextAt && !(at > 0 && soon(now))) return found;
        nextAt = now + EVERY_MS;
        boolean n = next != null && MapAsk.next(next.type, metres, next.between);
        line = "2 " + turn + " " + type + " " + r.side + " " + r.junction + " " + r.exit + " " + (KorTurn.known(r) ? 1 : 0) + " " + metres
                + " " + (own ? 1 : 0) + " " + (at > 0 ? steps + " " + at : "0 -1") + " " + (way ? 1 : 0)
                + (n ? " " + next.type + " " + next.exit + " " + (KorTurn.known(next) ? 1 : 0) + " " + next.between : " 0 0 0 0");
        if (at > 0) stepSent = steps;
        speed = kmh;
        lineAt = now;
        lineNext = n ? nextKey : -1;
        asked = true;
        KorNavi.road(turn, r.road);
        if (openAt < 0 && !heard) openAt = now;
        go();
        return found;
    }

    // ---- without a word from the phone (approval 286)

    /** KorAa shows the turn now: what is known goes out with it */
    static synchronized void shown() {
        news = open = false;
    }

    /** the turn is to be shown again: there is an answer, or it is time for the next question */
    static synchronized boolean due(long now) {
        return news || again(now) && now >= nextAt;
    }

    /** due() may come true soon */
    static synchronized boolean busy(long now) {
        return line != null || news || again(now);
    }

    private static boolean again(long now) {
        return open && !nobody && line == null && now - openMAt <= AGAIN_MS;
    }

    /** nothing but the usual wait is in the way: not the long one after no answer */
    private static boolean soon(long now) {
        return nextAt != Long.MIN_VALUE && nextAt - now <= EVERY_MS;
    }

    /** {road type, link type} of the road into turn k, or null */
    static synchronized int[] road(int k) {
        return k == key ? road : null;
    }

    /** what was read ahead of the turn after turn k, or null */
    static synchronized Found next(KorTurn.Row r) {
        return r.key() == nextKey && r.between == nextBetween ? nextFound : null;
    }

    // ---- the phone's steps

    /** the phone's last distance, the steps counted, the last one told to the map, and the way to the turn as it came (-1 not known) */
    private static int stepM = -1, steps, stepSent, stepAtM;
    private static long stepAt;

    /**
     * From 1 km on Naver Map rounds to the nearest 100 m, so the car is 50 m before the value shown as it changes. Nearer, its metres are exact,
     * and passing a hundred is a step. A jump leaves a number out: GuideFork wants two steps in a row.
     */
    private static void step(int m, long now) {
        int before = stepM;
        stepM = m;
        if (before < 0 || m == before) return;
        boolean rough = m % 100 == 0 && before % 100 == 0;
        if (m > before || rough && before - m != 100 || !rough && m >= 1000) {
            steps += 2;
            stepAtM = -1;
        } else if (rough || m / 100 != before / 100) {
            steps++;
            stepAtM = rough ? m + 50 : m;
        } else return;
        stepAt = now;
    }

    /** the way to the turn now, the car having gone on since the step; -1 when that is too long ago */
    private static int stepped(int kmh, long now) {
        long age = now - stepAt;
        return stepAtM < 0 || age > (kmh > 0 ? STEP_MS : STEP_MS / 3) ? -1 : (int) (stepAtM - kmh * age / 3600);
    }

    /** the map has something on turn k */
    static synchronized boolean knows(int k, int type) {
        // 1.2.2 (approvals 376 and 377): the side street of a keep or a straight on is no picture of the map's own
        return k == key && found != null && !(found.near == KorRules.NEAR_TURN && (found.dir == 45 || found.dir == 3 || found.dir == 0
                || type == 13 || type == 14 || type == 52 || type == 53)); // 1.2.2 (approval 384)
    }

    /** turn k is asked about and nothing has come back yet: the lanes' own picture could give way to the map's in a moment */
    static synchronized boolean waits(int k, long now) {
        return k == key && !heard && openAt >= 0 && now - openAt <= ANSWER_MS;
    }

    /** no guidance any more */
    static synchronized void end() {
        key = nextKey = -1;
        news = open = false;
        found = nextFound = null;
        road = null;
        if (!asked) return;
        asked = false;
        bye = true;
        go();
    }

    private static void go() {
        if (running) return;
        running = true;
        if (test != null) {
            work();
            return;
        }
        Thread t = new Thread("korea-tbt-map") {
            @Override public void run() {
                work();
            }
        };
        t.setDaemon(true);
        t.start();
    }

    /** sends what is there, then ends: a thread that waits for the next second would only cost memory in two apps */
    private static void work() {
        while (true) {
            String l;
            long at;
            synchronized (KorMap.class) {
                l = line != null ? line : bye ? "9" : null;
                at = lineAt;
                if (l == null) {
                    running = false;
                    return;
                }
                if (line == null) bye = false;
            }
            String a = null;
            try {
                a = test != null ? test.send(l) : l.equals("9") ? null : KorNavi.map(l, speed, WAIT_MS);
            } catch (Exception e) {
                // nobody there: another engine, switched off, or not up yet
            }
            synchronized (KorMap.class) {
                if (l.equals("9")) continue;
                line = null;
                nobody = !take(a, at);
                if (nobody) {
                    nextAt = at + (silent < SOON ? SOON_MS : RETRY_MS);
                    if (silent < SOON) silent++;
                    news |= !heard && key >= 0;
                    heard = true; // nobody there: nothing to wait for
                } else silent = 0;
            }
        }
    }

    private static String told;

    /** false: not an answer */
    private static boolean take(String a, long at) {
        String[] f = a == null ? new String[0] : a.split(" ");
        if (f.length != 16 || !f[0].equals("2")) return false;
        int[] v = new int[16];
        try {
            for (int i = 0; i < 16; i++) v[i] = Integer.parseInt(f[i]);
        } catch (NumberFormatException e) {
            return false;
        }
        if (v[1] != turn || key < 0) return true;
        news |= !heard || !a.equals(told);
        heard = true;
        if (!a.equals(told)) Log.i(TAG, "map: " + a);
        told = a;
        if (v[8] >= 0) road = new int[] {v[8], v[9]};
        Found n = Found.of(v, 2);
        if (n != null) {
            found = n.with(found);
            foundAt = at;
        }
        n = lineNext >= 0 && lineNext == nextKey ? Found.of(v, 10) : null;
        if (n != null) nextFound = n;
        return true;
    }
}
