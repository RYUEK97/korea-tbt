package epp;

import com.hkmc.cluster.NavigationCluster;

/** The enlarged picture of a motorway fork by the phone's lanes. Made-up lanes only. Run by KorTest. */
final class ForkTest {
    static final class Cluster extends NavigationCluster {
        final StringBuilder big = new StringBuilder();

        @Override public void updateCluDataNew_14(int a, int b, int c, int d, int e) {
            big.append(a).append(' ').append(b).append(c == 65535 && d == 0 && e == 0 ? ";" : " ?;");
        }
    }

    static final String GONE = "0 65535;";
    static Cluster c;
    static long now = 5000000000000L; // after all the other tests

    static void is(String what, Object got, Object want) {
        KorTest.is("fork, " + what, got, want);
    }

    /** CarPlay's lanes, left to right: + on the route, * preferred, - not; then its arrows' angles, the first one the route's */
    static byte[] frame(String lanes) {
        String[] l = lanes.length() == 0 ? new String[0] : lanes.split(" ");
        byte[] f = new byte[81];
        f[0] = (byte) 0xf1;
        f[1] = (byte) l.length;
        for (int i = 0; i < Math.min(8, l.length); i++) {
            String[] s = l[i].substring(1).split(",");
            int[] a = new int[s.length];
            for (int j = 0; j < a.length; j++) a[j] = Integer.parseInt(s[j]);
            char on = l[i].charAt(0);
            int[] v = KorLane.lane(on == '*' ? 2 : on == '+' ? 1 : 0, a, new int[] {on == '-' ? 1000 : a[0]});
            f[3 + i] = (byte) v[0];
            for (int j = 0; j < 3; j++) f[19 + 3 * i + j] = (byte) v[1 + j];
        }
        return f;
    }

    /** lanes with CarPlay's marks, where every arrow but a grey one is on the route: the picture is the same class's in both apps */
    static void carplay(byte[] f) {
        int[] l = new int[f[1] >= 8 ? 0 : f[1]];
        for (int i = 0; i < l.length; i++) l[i] = KorFork.lane(f[3 + i], f[19 + 3 * i], f[19 + 3 * i + 1], f[19 + 3 * i + 2], false);
        try {
            java.lang.reflect.Field last = KorFork.class.getDeclaredField("lanes");
            last.setAccessible(true);
            last.set(null, l);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Android Auto's lanes: a mark for the whole lane (2 on the route) and a picture for each arrow */
    static byte[] auto(int... markAndPicture) {
        byte[] f = new byte[81];
        f[0] = (byte) 0xf1;
        f[1] = (byte) (markAndPicture.length / 2);
        for (int i = 0; i < f[1]; i++) {
            f[3 + i] = (byte) markAndPicture[2 * i];
            f[19 + 3 * i] = (byte) markAndPicture[2 * i + 1];
        }
        return f;
    }

    static void fresh() {
        KorTurn.end(now += 60000);
        carplay(frame(""));
        c = new Cluster();
        now += 60000;
    }

    static void say(int index, int type, String text, int m, int next, int between) {
        now += 1000;
        KorTurn.name("");
        KorTurn.route(1, 20000, m, m + "m");
        KorTurn.row(0, index, type, 0, 0, 0, false, 0, text, "", null);
        if (next > 0) KorTurn.row(1, index + 1, next, 0, 0, 0, false, between, "", "", null);
        KorTurn.show(c, 0, false, now);
    }

    static String at200(int type, String lanes) {
        return at200(type, lanes, 0, 0);
    }

    /** what the turn ahead is called: a keep has the picture only on a motorway (KorWay) */
    static String road = "고속도로";

    static String at200(int type, String lanes, int next, int between) {
        fresh();
        return next200(3, type, lanes, next, between);
    }

    static String next200(int index, int type, String lanes, int next, int between) {
        carplay(frame(lanes));
        say(index, type, road, 5000, next, between);
        is("nothing from far", c.big, "");
        say(index, type, road, 200, next, between);
        say(index, type, road, 190, next, between);
        return c.big.toString();
    }

    static String prev() {
        try {
            java.lang.reflect.Field f = KorTurn.class.getDeclaredField("prev");
            f.setAccessible(true);
            KorTurn.Shot x = (KorTurn.Shot) f.get(null);
            return x.pic + " " + x.streets;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    static String said() {
        try {
            java.lang.reflect.Field l = KorFork.class.getDeclaredField("logged");
            l.setAccessible(true);
            return (String) l.get(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    static void run() {
        KorMap.test = new KorMap.Link() {
            @Override public String send(String line) {
                return null;
            }
        };
        String right = "10193 10194;", past = "10193 10195;";
        is("an exit to the right", at200(23, "-0 -0 *90"), right);
        is("good is as preferred", at200(23, "-0 -0 +90"), right);
        is("a slight arrow", at200(23, "-0 -0 *45"), right);
        is("another motorway to the right", at200(53, "-0 -0 -0 -0 *90"), right);
        is("the side from the lanes", at200(8, "-0 -0 *90"), right);
        is("of two lanes", at200(23, "-0 *90"), "10046 10047;");
        is("two lanes leave", at200(23, "-0 -0 *90 *90"), "10320 10322;");
        is("two lanes leave, one goes on", at200(23, "-0 *90 *90"), "");
        is("three lanes leave", at200(23, "-0 -0 *90 *90 *90"), "");
        is("an exit to the left", at200(22, "*-90 -0 -0"), "10016 10018;");
        is("an exit to the left of two lanes", at200(22, "*-90 -0"), "");
        is("two exits in a row", at200(23, "-0 -0 *90", 53, 250), "10168 10170;");
        is("the second far off", at200(23, "-0 -0 *90", 53, 900), right);
        is("a plain turn after it", at200(23, "-0 -0 *90", 2, 250), right);
        is("keep right, to the exit", at200(14, "-0 -0 *90"), right);
        is("keep left, past the exit", at200(13, "*0 *0 -90"), past);
        is("keep left, past it on two lanes", at200(13, "*0 -90"), "10046 10048;");
        is("keep left, past two lanes that leave", at200(13, "*0 *0 -90 -90"), "10320 10323;");
        is("keep right, past an exit to the left", at200(14, "--90 *0 *0"), "10016 10017;");
        is("keep right, past it on two lanes", at200(14, "--90 *0"), "10001 10002;");
        is("the arrow on the route is not the one to the side", at200(13, "*0 *0,90"), "");

        is("no lanes", at200(23, ""), "");
        is("one lane", at200(23, "*90"), "");
        is("no arrow to a side", at200(14, "-0 -0 *0"), "");
        is("a lane to turn back in", at200(14, "-180 -0 -0 *90"), "");
        is("a sharp turn", at200(14, "-0 -0 *135"), "");
        is("the route on both", at200(23, "-0 *0 *90"), "");
        is("no route", at200(23, "-0 -0 -90"), "");
        is("the exit is on the other side", at200(22, "-0 -0 *90"), "");
        is("exits on both sides", at200(8, "*-90 -0 -0 *90"), "");
        is("a plain turn", at200(2, "-0 -0 *90"), "");
        is("eight lanes: there may be more", at200(23, "-0 -0 -0 -0 -0 -0 -0 *90"), "");
        is("seven", at200(23, "-0 -0 -0 -0 -0 -0 *90"), right);

        // how long it stands
        at200(14, "-0 -0 *90");
        carplay(frame("*0 *0 -90"));
        say(3, 14, road, 25, 0, 0);
        is("the next turn's lanes in the last metres", c.big, right);
        say(4, 13, road, 340, 0, 0);
        is("the next turn has its own arrow on the same road", c.big, right + past);
        say(5, 2, "", 900, 0, 0);
        is("and it goes", c.big, right + past + GONE);
        at200(14, "-0 -0 *90");
        carplay(frame(""));
        say(3, 14, road, 150, 0, 0);
        is("no lanes any more", c.big, right + GONE);
        at200(14, "-0 -0 *90");
        KorTurn.end(now);
        is("the end", c.big, right + GONE);
        fresh();
        carplay(frame("-0 -0 *90"));
        say(3, 23, "", 1000, 0, 0);
        is("an exit from 1050 m", c.big, right);
        fresh();
        carplay(frame("-0 -0 *90"));
        say(3, 14, "고가차도 옆길", 200, 0, 0);
        is("the phone's overpass is no plain fork", c.big, "");

        // Android Auto
        fresh();
        KorFork.auto(auto(1, 1, 1, 1, 2, 3));
        say(3, 23, "", 210, 0, 0);
        is("Android Auto's lanes", c.big, right);
        fresh();
        KorFork.auto(auto(1, 1, 1, 1, 1, 3));
        say(3, 23, "", 220, 0, 0);
        is("Android Auto's lanes without a route", c.big, "");
        // the record's line of them (approval 184)
        is("the lanes' line", said(), "lanes auto 3 1:1,0,0 1:1,0,0 1:3,0,0");
        KorFork.auto(auto());
        is("no lanes any more", said(), "lanes auto 0");
        KorFork.dropped("09" + "01");
        is("more than eight: not shown, but told", said(), "lanes auto not shown 0901");
        KorFork.auto(null);
        is("nothing", said(), "lanes auto 0");

        town();
        map();
    }

    /** a turn passed: its last metres, and what comes after it is another turn */
    static void pass(int index, int type, String text) {
        say(index, type, text, 900, 0, 0);
        say(index, type, text, 40, 0, 0);
    }

    /** keeps in town and on motorways, without a map (approval 150) */
    static void town() {
        String keep = "-0 -0 *90", right = "10193 10194;";
        road = "수성교";
        is("a keep in town", at200(14, keep), "");
        is("an exit is always a motorway's", at200(23, keep), right);
        is("a motorway's exit after it", at200(14, keep, 23, 2800), right);
        is("another motorway after it", at200(14, keep, 53, 2800), right);
        is("a plain turn after it", at200(14, keep, 2, 500), "");
        fresh();
        pass(1, 3, "대구톨게이트");
        is("after a toll gate", next200(2, 14, keep, 0, 0), right);
        fresh();
        pass(1, 3, "대구톨게이트");
        pass(2, 13, "부산");
        is("and the keep after that", next200(3, 14, keep, 0, 0), right);
        fresh();
        pass(1, 3, "대구톨게이트");
        pass(2, 2, "우회전");
        is("a plain turn ends the motorway", next200(3, 14, keep, 0, 0), "");
        fresh();
        pass(1, 23, "동대구");
        pass(2, 3, "동대구톨게이트");
        is("so does the toll gate behind an exit", next200(3, 14, keep, 0, 0), "");
        fresh();
        pass(1, 23, "서변");
        carplay(frame(keep));
        say(2, 14, road, 1500, 0, 0);
        say(2, 14, road, 200, 0, 0);
        is("a keep on the exit's ramp", c.big, right);
        fresh();
        pass(1, 23, "서변");
        is("a keep long after the exit", next200(2, 14, keep, 0, 0), "");
        fresh();
        say(1, 3, "대구톨게이트", 900, 0, 0);
        is("a toll gate given up on the way", next200(2, 14, keep, 0, 0), "");
        fresh();
        pass(1, 3, "대구톨게이트");
        KorTurn.end(now += 10);
        is("another guidance knows nothing of it", next200(2, 14, keep, 0, 0), "");
        fresh();
        pass(1, 12, "경유지");
        is("a stopover tells nothing", next200(2, 14, keep, 0, 0), "");
        is("the next one a toll gate, near", KorWay.motorway(-1, 3, true, 1500), true);
        is("the next one a toll gate, far", KorWay.motorway(-1, 3, true, 2500), false);
        is("the next one a toll gate, the phone does not say how far", KorWay.motorway(-1, 3, true, -1), false);
        road = "고속도로";
    }

    /** the car's map goes first; far, near, streets, direction, road picture, arrow picture as it answers them */
    static void map() {
        final String[] found = {" 164 17 0 12 12001 12002"};
        KorMap.test = new KorMap.Link() {
            @Override public String send(String line) {
                return line.equals("9") || found[0] == null ? null : "2 " + line.split(" ")[1] + found[0] + " -1 -1 0 0 0 0 0 0";
            }
        };
        is("the map's picture", at200(14, "-0 -0 *90"), "12001 12002;");
        found[0] = " 164 17 0 12 0 0";
        is("the map knows the exit and has no picture", at200(14, "-0 -0 *90"), "");
        found[0] = " 0 0 0 0 0 0";
        is("the map finds nothing", at200(14, "-0 -0 *90"), "10193 10194;");
        fresh();
        carplay(frame("-0 -0 *90"));
        say(3, 14, road, 330, 0, 0);
        found[0] = " 164 17 0 12 12001 12002";
        say(3, 14, road, 310, 0, 0);
        say(3, 14, road, 290, 0, 0);
        is("the map finds it late", c.big, "10193 10194;12001 12002;");
        // the kind of the road into the turn: the map knows better than the names
        final String[] kind = {"5 1"};
        final int[] other = {0};
        KorMap.test = new KorMap.Link() {
            @Override public String send(String line) {
                return line.equals("9") ? null : "2 " + (Integer.parseInt(line.split(" ")[1]) + other[0]) + " 0 0 0 0 0 0 " + kind[0] + " 0 0 0 0 0 0";
            }
        };
        is("the map says a road in town", at200(14, "-0 -0 *90"), "");
        kind[0] = "0 5";
        road = "수성교";
        is("the map says a motorway", at200(14, "-0 -0 *90"), "10193 10194;");
        // no answer yet: not before 5 s after the first question (approval 156); lateness is told by an answer that is not this turn's
        other[0] = 7;
        is("the map has not answered", at200(23, "-0 -0 *90"), "");
        for (int m = 180; m > 140; m -= 10) say(3, 23, road, m, 0, 0);
        is("5 s without an answer", c.big, "10193 10194;");
        other[0] = 0;
        is("an exit the map knows nothing of", at200(23, "-0 -0 *90"), "10193 10194;");
        // 1.2.2 (approval 376): a keep left whose other way goes straight on: its side street, and the lanes' enlarged picture stays
        final String[] side = {" 0 13 16385 45 0 0"};
        KorMap.test = new KorMap.Link() {
            @Override public String send(String line) {
                return line.equals("9") ? null : "2 " + line.split(" ")[1] + side[0] + " 0 5 0 0 0 0 0 0";
            }
        };
        is("the other way straight on: the lanes' picture stays", at200(13, "*0 *0 -90"), "10193 10195;");
        is("and the side street goes straight on", prev(), "13 16385");
        side[0] = " 0 0 0 0 0 0";
        at200(13, "*0 *0 -90");
        is("else as it was", prev(), "13 16386");
        road = "고속도로";
        fresh();
    }
}
