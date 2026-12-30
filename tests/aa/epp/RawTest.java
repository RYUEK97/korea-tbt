package epp;

import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/** 0.1.1 (approvals 187, 191): what Android Auto gave, in the record. Made-up names. Run by tests/aa/t.sh. */
final class RawTest {
    private static final List<String> got = new ArrayList<String>();

    /** the lines "aa ..." since the last call, but the guidance's own */
    private static String lines() {
        StringBuilder b = new StringBuilder();
        for (String s : Log.lines) if (s.startsWith("EPP-TBT: aa ") && !s.contains("aa guidance")) b.append(s.substring(12)).append(" | ");
        Log.lines.clear();
        return b.toString();
    }

    private static void is(String what, String want) {
        KorTest.is("raw " + what, lines(), want);
    }

    static void run() {
        Log.lines = got;
        KorTest.Cluster c = new KorTest.Cluster();
        KorRaw.on = false;
        long now = 90000000L;
        KorAa.status(2, now);
        KorAa.status(1, now += 1000);
        KorAa.turn("가상로", 1, 4, -1, -1, now += 10);
        KorAa.ahead(0, "나상로", 2, -1, 4 | 255 << 8);
        KorAa.aheadEnd(1);
        KorAa.aheadMetres(0, 300);
        KorAa.distance(500, now += 10);
        KorAa.show(c, 9000, 0, false, false, now += 10);
        is("recorder off: nothing", "");
        KorAa.status(2, now += 1000);

        KorRaw.on = true;
        lines();
        KorAa.status(1, now += 1000);
        KorAa.turn("가상로", 1, 4, -1, 2, now += 10);
        is("a turn as it came", "status 1 | turn event 4 side 1 angle -1 number 2 road name \"가상로\" | ");
        KorAa.distance(500, now += 10);
        KorAa.show(c, 9000, 0, false, false, now += 10);
        is("distance, trip, the name sent (none beside a far picture)", "distance 500 | trip 9000 point 0 | sent road name \"가상로\" | sent road name \"\" | ");
        KorAa.distance(500, now += 1000);
        KorAa.turn("가상로", 1, 4, -1, 2, now += 10);
        KorAa.show(c, 9000, 0, false, false, now += 10);
        is("the same again: told short", "distance 500 | turn again | ");
        KorAa.distance(260, now += 1000); // not under half: that would wait since 1.0.1 (approval 277)
        KorAa.show(c, 8700, 0, false, false, now += 10);
        is("the near picture: the name", "distance 260 | trip 8700 point 0 | sent road name \"가상로\" | ");
        // 1.0.99 (approval 289): the seconds to the turn beside its metres, when the phone gave them just before
        KorAa.seconds(21);
        KorAa.distance(250, now += 1000);
        KorAa.distance(240, now += 1000);
        KorAa.seconds(0);
        KorAa.distance(230, now += 1000);
        is("289 the seconds with the distance they came with, once", "distance 250 s 21 | distance 240 | distance 230 s 0 | ");
        KorAa.ahead(0, "나상로", 2, 90, 4 | 1 << 8);
        KorAa.ahead(1, "비밀집", 3, -1, 19 | 255 << 8);
        KorAa.aheadEnd(2);
        KorAa.aheadMetres(0, 300);
        KorAa.aheadMetres(0, 300);
        KorAa.aheadMetres(7, 300);
        is("the turns after it; a destination's name hidden", "ahead 0 event 4 side 2 angle 90 number 1 road name \"나상로\" | ahead 1 event 19 side 3 angle -1 number -1 road name hidden 3 | "
                + "ahead end 2 | ahead 0 distance 300 | ");
        KorAa.ahead(0, "나상로", 2, 90, 4 | 1 << 8);
        KorAa.aheadEnd(2);
        is("the same list: nothing", "");
        KorAa.turn("비밀집", 3, 19, -1, -1, now += 1000);
        KorAa.distance(20, now += 10);
        KorAa.show(c, 20, 0, true, true, now += 10);
        String s = lines();
        KorTest.is("raw the arrival: the name nowhere", s.contains("비밀") || !s.contains("turn event 19 side 3 angle -1 number -1 road name hidden 3 | ") || !s.contains("trip 20 point 0 au miles"), false);
        KorAa.turn("한\n줄 \"둘\"", 1, 4, -1, -1, now += 10);
        is("one line, one pair of quotes", "turn event 4 side 1 angle -1 number -1 road name \"한 줄 '둘'\" | ");
        KorAa.turn(null, 1, 4, -1, -1, now += 10);
        is("no text", "turn event 4 side 1 angle -1 number -1 road name none | ");
        KorAa.status(3, now += 10);
        is("rerouting", "status 3 | ");
        KorAa.status(2, now += 10);
        KorAa.status(1, now += 10);
        KorAa.turn("비밀집", 1, 4, -1, -1, now += 10);
        is("a new guidance: a road of that name is a road", "status 2 | status 1 | turn event 4 side 1 angle -1 number -1 road name \"비밀집\" | ");
        // what the app calls: the name it sends itself is told too, a start's hidden
        KorAa.turn("출발집", 3, 1, -1, -1);
        s = lines();
        KorTest.is("raw a start through the app's call", s, "turn event 1 side 3 angle -1 number -1 road name hidden 3 | sent road name hidden 3 | ");
        KorAa.status(2, now += 10);
        KorRaw.on = false;

        // 191: where an exception came from
        lines();
        KorTurn.show(new com.hkmc.cluster.NavigationCluster() {
            @Override public void updateTPCrossroadName(CrossroadName n) { }
        }, 0, false, now += 1000);
        KorAa.status(1, now += 1000);
        KorAa.turn("가상로", 1, 4, -1, -1, now += 10);
        KorAa.distance(200, now += 10);
        try {
            KorAa.show(new com.hkmc.cluster.NavigationCluster() {
                @Override public void updateTBTInfo(int type, int sideStreet, float direction, float distance, int distanceError, int combiSideStreet, int u, int b, int e) {
                    throw new IllegalStateException("x");
                }
            }, 9000, 0, false, false, now += 10);
            KorTest.is("raw thrown on", false, true);
        } catch (IllegalStateException e) {
            String at = KorErr.at(e);
            KorTest.is("raw the place: the innermost first, three of ours", at.matches(" at RawTest\\.java:\\d+ < KorTurn\\.java:\\d+ < KorTurn\\.java:\\d+"), true);
        }
        KorTest.is("raw an index's message holds numbers", KorErr.of(new ArrayIndexOutOfBoundsException("length=3; index=5")).startsWith("ArrayIndexOutOfBoundsException (length=3; index=5) at RawTest.java:"), true);
        KorTest.is("raw any other message stays out", KorErr.of(new IllegalStateException("비밀")).contains("비밀"), false);
        KorAa.status(2, now += 1000);
        Log.lines = null;
    }
}
