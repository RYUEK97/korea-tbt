package epp;

import android.os.Handler;

import com.hkmc.cluster.NavigationCluster;

import java.util.Arrays;

/** Made-up turns only: no drive, no place. Run by tests/aa/t.sh. */
public final class KorTest {
    static final class Cluster extends NavigationCluster {
        int pic, side, err, combi, unit, bar, barErr, blanks, frames;
        float dir, dist;
        String name;
        byte[] list;
        int[] sub;
        StringBuilder on = new StringBuilder();
        float compass = -1, compassErr;

        @Override public void updateTPCrossroadName(CrossroadName n) { name = n.name; }
        @Override public void updateTBTInfo(int type, int sideStreet, float direction, float distance, int distanceError, int combiSideStreet,
                int u, int b, int barError) {
            frames++;
            pic = type; side = sideStreet; dir = direction; dist = distance; err = distanceError; combi = combiSideStreet; unit = u; bar = b; barErr = barError;
        }
        @Override public void responseNaviAliveStatus(boolean b) { on.append(b ? "on " : "off "); }
        @Override public void updateOperationStatus(int s) { on.append(s).append(' '); }
        @Override public void updateTBTSubInfo(float d, int de, int u, int h, int m, int tt, int tf, float cp, int ce, int est) { compass = cp; compassErr = ce; }
        @Override public void updateTPTurnListNew(byte[] b) { if (b.length == 2) blanks++; else list = b; }
        @Override public void updateTBTSubInfo2C(int a, int b, int c, int d, int e, int f, int g, int h, int i) { sub = new int[] {a, b, c, d, e, f, g, h, i}; }
    }

    static Cluster c = new Cluster();
    static long now = 1000000;
    static int failed, checks;

    static void is(String what, Object got, Object want) {
        checks++;
        if (String.valueOf(got).equals(String.valueOf(want))) return;
        failed++;
        System.out.println("FAIL " + what + ": " + got + ", not " + want);
    }

    static Object[] t(int index, int type, int exit, int between, String desc, String road, int... angles) {
        return new Object[] {index, type, 0, 0, exit, exit != 0, between, desc, road, angles.length == 0 ? null : angles};
    }

    static void say(int state, int trip, int m, Object[]... turns) {
        now += 1000;
        String road = turns.length == 0 ? null : (String) turns[0][8], n = KorTurn.name(road);
        if (n != null) c.name = n;
        KorTurn.route(state, trip, m, m > 0 ? m + "m" : "");
        for (int i = 0; i < turns.length; i++) {
            Object[] r = turns[i];
            KorTurn.row(i, (Integer) r[0], (Integer) r[1], (Integer) r[2], (Integer) r[3], (Integer) r[4], (Boolean) r[5], (Integer) r[6], (String) r[7],
                    (String) r[8], (int[]) r[9]);
        }
        KorTurn.show(c, 0, false, now);
    }

    static void fresh() {
        KorTurn.end(now += 60000);
        c = new Cluster();
        now += 60000;
    }

    /** one turn: its far picture at 5 km, then the near one at 200 m */
    static String both(Object[] turn, int state) {
        fresh();
        say(state, 20000, 5000, turn);
        String far = c.pic + "";
        say(state, 15200, 200, turn);
        return far + "/" + c.pic + " s" + c.side + " d" + c.dir + " b" + c.bar;
    }

    static String both(int type, int exit, String desc, String road, int... angles) {
        return both(t(3, type, exit, 0, desc, road, angles), 1);
    }

    public static void main(String[] a) throws Exception {
        // no map: the phone alone
        KorMap.test = new KorMap.Link() {
            @Override public String send(String line) {
                return null;
            }
        };
        pictures();
        words();
        distance();
        change();
        reroute();
        ends();
        arrives();
        lists();
        lanes();
        every();
        settings();
        small();
        KorAaTest.run();
        ForkTest.run();
        NaviTest.run();
        RawTest.run();
        LateTest.run();
        System.out.println(checks + " checks, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    /** approval 179: places where a fault put in on purpose had gone unseen */
    static void small() throws Exception {
        StringBuilder s = new StringBuilder();
        for (int a : new int[] {12, 13, 34, 35, 90, 167, 168, 169, 180, 191, 192, 193, 270, 325, 347, 348, 360, 450, -90, -270, 720})
            s.append(a).append(':').append(KorRules.streetBit(a)).append(' ');
        is("the side street's place", s, "12:0 13:1 34:1 35:2 90:4 167:7 168:7 169:-1 180:-1 191:-1 192:8 193:8 270:11 325:13 347:14 348:0 360:0 450:4 -90:11 -270:4 720:0 ");
        is("a way out to the back has no place of its own", KorNear.sideBits(new int[] {90, 270}, -1) + " " + KorNear.sideBits(new int[] {90}, 11)
                + " " + KorNear.sideBits(null, 15), (1 << 4 | 1 << 11) + " " + (1 << 4 | 1 << 11) + " " + (1 << 15));
        // a plain turn's way onto a motorway and its junction are found each by itself
        KorMap.Found way = KorMap.Found.of(new int[] {161, 0, 0, 0, 0, 0}, 0), near = KorMap.Found.of(new int[] {0, 13, 16, 12, 0, 0}, 0);
        KorMap.Found under = KorMap.Found.of(new int[] {90, 45, 0, 12, 7, 8}, 0);
        KorMap.Found[][] two = {{way, near}, {near, way}, {way, null}, {near, near}, {under, way}, {way, under}, {near, under}};
        s = new StringBuilder();
        for (KorMap.Found[] t : two) {
            KorMap.Found f = t[0].with(t[1]);
            s.append(f.far).append('/').append(f.near).append('/').append(f.streets).append('/').append(f.dir).append('/').append(f.road).append(' ');
        }
        is("what the map's new answer lacks stays", s, "161/13/16/12/0 161/13/16/12/0 161/0/0/0/0 0/13/16/12/0 90/45/0/12/7 161/0/0/0/0 0/13/16/12/0 ");
        // the metres between two turns: a number that can be one
        java.lang.reflect.Method m = KorTurn.class.getDeclaredMethod("standIn", int.class, KorTurn.Row.class, int.class, long.class);
        m.setAccessible(true);
        s = new StringBuilder();
        for (int between : new int[] {0, 1, 500, 99999, 100000}) {
            fresh();
            KorTurn.route(1, 0, 10, "10m");
            KorTurn.row(0, 5, 2, 0, 0, 90, true, 0, "", "a", null);
            KorTurn.Row r = new KorTurn.Row();
            r.type = 2;
            r.between = between;
            s.append(between).append(':').append(m.invoke(null, 900 + between, r, 10, now)).append(' ');
        }
        is("the metres between two turns stand in", s, "0:0 1:1 500:500 99999:99999 100000:0 ");
        // the way to the destination up again by more than 50 m: another route, and the metres do not go down with it any more
        s = new StringBuilder();
        for (int more : new int[] {50, 51}) {
            KorTurn.Row r = new KorTurn.Row();
            r.type = 2;
            r.between = 500;
            int k = 77000 + more;
            KorTurn.route(1, 5555, 10, "10m");
            m.invoke(null, k, r, 10, now);
            KorTurn.route(1, 5535, 10, "10m");
            m.invoke(null, k, r, 10, now + 1000);
            KorTurn.route(1, 5535 + more, 10, "10m");
            m.invoke(null, k, r, 10, now + 2000);
            KorTurn.route(1, 5515, 10, "10m");
            s.append(more).append(':').append(m.invoke(null, k, r, 10, now + 3000)).append(' ');
        }
        is("up again by 50 m, by 51 m", s, "50:460 51:480 ");
    }

    /** the distance the user shifts, and the turn's angle as the compass (approvals 159, 160) */
    static void settings() {
        Object[] turn = t(3, 2, 90, 0, "", "a");
        int[] by = {-20, -10, 10, 20};
        String[] at200 = {"180.0 50 [0, 0, 180", "190.0 50 [0, 0, 190", "210.0 60 [0, 0, 210", "220.0 60 [0, 0, 220"};
        for (int i = 0; i < by.length; i++) {
            KorSet.shift = by[i];
            is("shifted by " + by[i], both(turn, 1).split("/")[0] + " " + c.dist + " " + c.bar + " " + Arrays.toString(Arrays.copyOf(c.sub, 3)).replace("]", ""),
                    "67 " + at200[i]);
        }
        KorSet.shift = -20;
        fresh();
        say(1, 20000, 5000, turn);
        say(1, 15200, 360, turn);
        is("the picture comes up by the phone's own distance", c.pic + " " + c.dist, "67 300.0");
        say(1, 15200, 12, turn);
        is("never below 1 m", c.pic + " " + c.dist + " " + c.bar, "13 1.0 10");
        KorSet.shift = 0;
        String s = both(turn, 1);
        ArHud.subInfo(c, 1f, 0, 1, 0, 0, 0, 0, 0f, -1, 0);
        is("the angle goes out as the compass", c.compass + " " + c.compassErr, "90.0 0.0");
        KorSet.angle = false;
        ArHud.subInfo(c, 1f, 0, 1, 0, 0, 0, 0, 0f, -1, 0);
        is("switched off", c.compass + " " + c.compassErr, "0.0 -1.0");
        KorSet.angle = true;
        fresh();
        say(1, 20000, 5000, turn);
        ArHud.subInfo(c, 1f, 0, 1, 0, 0, 0, 0, 0f, -1, 0);
        is("no compass beside a far picture", c.compass + " " + c.compassErr, "0.0 -1.0");
        both(3, 0, "", "서울톨게이트");
        ArHud.subInfo(c, 1f, 0, 1, 0, 0, 0, 0, 0f, -1, 0);
        is("nor at a toll gate", c.compass + " " + c.compassErr, "0.0 -1.0");
        KorTurn.end(now += 10);
        ArHud.subInfo(c, 1f, 0, 1, 0, 0, 0, 0, 0f, -1, 0);
        is("nor after the end", c.compass + " " + c.compassErr, "0.0 -1.0");
    }

    static void pictures() {
        is("right 90", both(2, 90, "", "a"), "67/13 s16 d90.0 b50");
        is("left 90, crossroad", both(1, -90, "", "a", 0, 90, 180), "70/13 s2065 d270.0 b50");
        is("no angle", both(2, 0, "", "a"), "67/13 s16 d90.0 b50");
        is("slight right", both(2, 45, "", "a"), "66/13 s4 d45.0 b50");
        is("sharp left", both(1, -135, "", "a"), "69/13 s512 d225.0 b50");
        is("U-turn", both(4, 0, "", "a"), "72/31 s0 d270.0 b50");
        is("keep left", both(13, -10, "", "a"), "71/13 s16386 d337.5 b50");
        is("keep right", both(14, 10, "", "a"), "66/13 s3 d22.5 b50");
        is("on-ramp", both(9, 0, "", "a"), "160/13 s3 d22.5 b50");
        is("on-ramp left", both(9, -20, "", "a"), "162/13 s16385 d337.5 b50");
        is("off-ramp right", both(23, 0, "", "a"), "164/17 s0 d90.0 b10");
        is("motorway to the left", both(52, 0, "", "a"), "71/13 s16386 d337.5 b10");
        is("roundabout 3 o'clock", both(30, 90, "", "a"), "99/32 s16 d90.0 b50");
        Object[] twelve = t(3, 28, 0, 0, "", "a");
        twelve[5] = true;
        is("roundabout 12 o'clock", both(twelve, 1), "96/32 s1 d0.0 b50");
        is("round it", both(19, 0, "", "a"), "102/32 s256 d202.5 b50");
        is("out of it", both(7, 0, "", "a"), "66/13 s2 d22.5 b50");
        is("destination", both(12, 0, "", "a"), "112/112 s0 d0.0 b0");
        is("arrived", both(t(3, 12, 0, 0, "", "a"), 2), "3/3 s65535 d-7.5 b0");
        Object[] uk = t(3, 30, 90, 0, "", "a");
        uk[2] = 1;
        is("driving on the left", both(uk, 1).startsWith("195/"), true);
    }

    static void words() {
        is("into the underpass", both(13, 0, "왼쪽 지하차도 진입", ""), "91/46 s0 d270.0 b50");
        is("into the underpass, as Naver Map says it", both(3, 0, "지하차도로 진입", ""), "91/46 s0 d270.0 b50");
        is("onto the overpass, as Naver Map says it", both(3, 0, "고가도로로 진입", ""), "88/44 s0 d270.0 b50");
        is("onto the overpass, to the right", both(14, 0, "고가도로로 진입", ""), "87/43 s0 d90.0 b50");
        is("beside the underpass", both(14, 0, "지하차도 옆 도로", ""), "84/46 s0 d90.0 b50");
        is("onto the overpass", both(3, 0, "고가차도 진입", ""), "88/44 s0 d270.0 b50");
        is("beside the overpass", both(14, 0, "", "가나고가차도"), "81/44 s0 d90.0 b50");
        is("up onto the overpass, as other maps say it", both(14, 0, "고가차도로 올라 직진", ""), "87/43 s0 d90.0 b50");
        is("the side named after it", both(3, 0, "가나지하차도 우측", ""), "84/46 s0 d90.0 b50");
        is("the left side", both(14, 0, "", "가나고가도로 왼쪽 도로"), "82/43 s0 d270.0 b50");
        is("both sides named", both(3, 0, "", "가나지하차도 왼쪽 다라지하차도 오른쪽"), "65/13 s1 d0.0 b50");
        is("a crossing named after it", both(1, -90, "", "가나지하차도사거리"), "70/13 s2048 d270.0 b50");
        is("after the underpass", both(14, 0, "지하차도 진입 후 오른쪽", ""), "66/13 s3 d22.5 b50");
        is("toll gate", both(5, 0, "", "가나톨게이트"), "178/178 s0 d-7.5 b10");
        is("TG", both(5, 0, "", "가나TG"), "178/178 s0 d-7.5 b10");
        is("rest area", both(14, 0, "", "가나휴게소"), "183/13 s3 d45.0 b50");
        fresh();
        say(1, 20000, 900, t(3, 5, 0, 0, "", "가나톨게이트"));
        say(1, 19900, 800, t(3, 5, 0, 0, "", "2,200원"));
        is("the fee in place of the name", c.pic + " " + c.bar, "178 70");
        say(1, 19700, 600, t(3, 5, 0, 0, "", "다라로"));
        is("then another name: the gate stays till it is passed (approval 280; until 1.0.1 a plain straight)", c.pic, 178);
    }

    static void distance() {
        fresh();
        Object[] r = t(3, 2, 90, 0, "", "a");
        say(1, 20000, 1240, r);
        is("km", c.dist + " " + c.unit + " " + c.err, "1.2 1 0");
        is("far: no direction, no name", c.dir + " " + c.combi + " " + c.barErr + " [" + c.name + "]", "-7.5 15 -1 []");
        say(1, 19700, 960, r);
        is("950 m on", c.dist + " " + c.unit, "1.0 1");
        say(1, 19690, 949, r);
        is("hundreds", c.dist + " " + c.unit, "900.0 0");
        fresh();
        say(1, 20000, 355, r);
        is("355 m: still far", c.pic, 67);
        say(1, 19994, 349, r);
        is("349 m: near, with its name", c.pic + " " + c.bar + " [" + c.name + "]", "13 90 [a]");
        say(1, 20034, 389, r);
        is("a little back: stays", c.pic + " " + c.bar, "13 100");
        say(1, 19700, 37, r);
        is("the phone's own metres below 300 m (255)", c.dist + " " + c.bar, "37.0 10");
        say(1, 19700, 6, r);
        is("the last metres too", c.dist + "", "6.0");
        is("299 m and 300 m, 349 m, 350 m", KorTurn.shown(299) + " " + KorTurn.shown(300) + " " + KorTurn.shown(349) + " " + KorTurn.shown(350), "299 300 300 400");
        is("speed: 40, 60, 80, wide 80", KorTurn.grown(350, false, 40) + " " + KorTurn.grown(350, false, 60) + " " + KorTurn.grown(350, false, 80) + " "
                + KorTurn.grown(1050, true, 80), "350 370 390 1126");
        is("miles", Arrays.toString(KorTurn.distance(1609, true)) + Arrays.toString(KorTurn.distance(100, true)), "[1.0, 2.0][320.0, 3.0]");
    }

    static void change() {
        fresh();
        Object[] a = t(3, 2, 90, 0, "", "a"), b = t(4, 1, -90, 800, "", "b"), near = t(4, 1, -90, 250, "", "b");
        say(1, 10000, 300, a, b);
        say(1, 9705, 5, a, b);
        say(1, 9703, 5, b);
        is("the old metres beside the new turn: the way between", c.pic + " " + c.dist, "70 800.0");
        say(1, 9643, 5, b);
        is("it counts down by the way left", c.dist + "", "700.0");
        say(1, 9603, 700, b);
        is("then its own", c.pic + " " + c.dist, "70 700.0");
        fresh();
        say(1, 9715, 15, a, near);
        say(1, 9705, 5, a, near);
        say(1, 9700, 5, near);
        is("close after the last: near at once", c.pic + " " + c.bar + " " + c.dist, "13 70 250.0");
        for (int i = 0; i < 6; i++) say(1, 9700, 5, near);
        is("standing at a light: it stays", c.pic + " " + c.bar, "13 70");
        fresh();
        say(1, 10000, 300, a);
        say(1, 9950, 250, a);
        say(1, 9950, 900, a);
        is("the next turn's distance with the old number: held once", c.pic + " " + c.dist, "13 250.0");
        fresh();
        Object[] same = t(5, 2, 90, 255, "", "a");
        say(1, 10000, 300, a);
        say(1, 9950, 250, same);
        is("the same turn under a new number", c.pic + " " + c.dist, "13 250.0");
        say(1, 9900, 200, t(0, 1, -90, 0, "", "x"));
        is("the route's first turn for a moment", c.pic + " " + c.dir + " [" + c.name + "]", "13 90.0 [a]");
        say(1, 9900, 0, same);
        is("0 m for a moment", c.pic + " " + c.dist, "13 250.0");
    }

    static void reroute() {
        fresh();
        Object[] a = t(3, 2, 90, 0, "", "a"), b = t(1, 1, -90, 0, "", "b");
        say(1, 10000, 500, a);
        say(KorTurn.REROUTING_AA, 10000, 500, a);
        is("the phone looks for a route", c.pic + " " + c.side + " " + c.err + " " + c.unit + " " + c.combi + " [" + c.name + "]", "10 0 -3 15 0 []");
        is("no arrow in the HUD, once", c.blanks, 2);
        say(1, 12000, 500, b);
        is("the new route's turn", c.pic, 70);
        KorTurn.end(now += 100);
        say(1, 12000, 0, b);
        is("ended on the way, a new route comes back", c.pic, 9);
        say(1, 12000, 700, b);
        is("and its turn", c.pic, 70);
        fresh();
        say(1, 12000, 0, b);
        is("before the first distance", c.pic, 0);
        for (int i = 0; i < 4; i++) say(1, 12000, 0, b);
        is("3 s on", c.pic, 9);
        say(1, 12000, 600, b);
        is("a distance", c.pic + " " + c.dist, "70 600.0");
    }

    static void ends() {
        fresh();
        Object[] a = t(3, 2, 90, 0, "", "a");
        say(1, 10000, 120, a);
        KorTurn.end(now += 10);
        c = new Cluster();
        say(1, 10000, 120, a);
        is("the last update once more after the end: no turn", c.pic + "", "9");
        fresh();
        say(1, 500, 120, a);
        KorTurn.end(now += 10);
        c = new Cluster();
        say(1, 500, 120, a);
        is("near the destination: nothing", c.pic, 0);
        fresh();
        say(1, 5000, 40, t(3, 12, 0, 0, "", "경유지"), t(4, 12, 0, 700, "", "경유지"));
        is("stopovers", c.pic + " " + c.list[3], "115 118");
        say(1, 4300, 680, t(4, 12, 0, 700, "", "경유지"));
        is("the second", c.pic, 118);
        // 0.3.1 (approval 222): the stopover once more with 0 m: the one after it keeps its number, in the list too, and so does a third
        for (int third = 0; third < 2; third++) {
            fresh();
            Object[] s1 = t(3, 12, 0, 0, "", "경유지"), s2 = t(4, 12, 0, 700, "", "경유지"), s3 = t(5, 12, 0, 900, "", "경유지");
            Object[][] l = third == 0 ? new Object[][] {s1, s2} : new Object[][] {s1, s2, s3};
            say(1, 5000, 40, l);
            String before = c.pic + " " + Arrays.toString(c.list);
            for (int i = 0; i < 3; i++) {
                say(1, 5000, 0, l);
                is("a stopover repeated at 0 m, " + l.length + " rows", c.pic + " " + Arrays.toString(c.list), before);
            }
            say(1, 4300, 680, s2);
            is("the second after 0 m", c.pic, 118);
        }
    }

    /** e/u.clearRoute */
    static boolean clear() {
        KorTurn.end(now += 10);
        c.name = "";
        return KorTurn.over(c, now);
    }

    static final String FLAG = "3 65535 -7.5 0.0 -3 15 15 0 -1 []", NOTHING = "8 0 0.0 0.0 -1 0 0 0 -1 []";

    static String all() {
        return c.pic + " " + c.side + " " + c.dir + " " + c.dist + " " + c.err + " " + c.combi + " " + c.unit + " " + c.bar + " " + c.barErr + " [" + c.name + "]";
    }

    static void arrives() {
        Object[] d = t(9, 12, 0, 0, "목적지", "a"), n = t(1, 2, 90, 0, "", "b");
        fresh();
        say(1, 300, 280, d);
        say(1, 22, 20, d);
        is("before the end the destination's picture", c.pic, 112);
        is("the flag comes up", clear() + " " + all(), "true " + FLAG);
        int frames = c.frames;
        say(1, 22, 20, d);
        is("the last update once more: the flag stays", c.frames - frames + " " + all(), "0 " + FLAG);
        is("the second end does not begin it anew", clear() + " " + (c.frames - frames) + " " + all(), "false 0 " + FLAG);
        KorTurn.flagEnd(c, flags());
        is("then nothing", all(), NOTHING);
        frames = c.frames;
        KorTurn.flagEnd(c, flags());
        is("once", c.frames - frames, 0);
        is("another end: no flag again", clear() + " " + all(), "false " + NOTHING);

        fresh();
        say(1, 22, 0, d);
        is("a route that never had a distance", clear() + " " + c.pic, "false 8");
        fresh();
        say(1, 300, 280, d);
        say(1, 61, 58, d);
        is("ended by the driver 61 m before", clear() + " " + all(), "false " + NOTHING);
        fresh();
        say(1, 300, 280, d);
        say(1, 60, 58, d);
        is("60 m", clear(), true);
        fresh();
        say(1, 30, 28, d);
        say(1, 0, 5, d);
        is("the way left goes to 0", clear(), true);
        fresh();
        say(1, 5000, 20, d);
        is("a stopover's last metres", clear(), false);
        fresh();
        say(2, 0, 0, d);
        is("the phone says so itself", all(), FLAG);
        is("and ends", clear() + " " + all(), "true " + FLAG);

        // a new guidance while the flag stands
        int old = flags();
        say(1, 5000, 200, n);
        is("a new guidance takes it down", c.pic + " [" + c.name + "]", "13 [b]");
        KorTurn.flagEnd(c, old);
        is("the old flag's time does not touch it", c.pic, 13);
        say(1, 20, 10, d);
        is("the next flag", clear(), true);
        KorTurn.flagEnd(c, old);
        is("nor the next flag", c.pic, 3);
        KorTurn.lower(); // as KorAa does
        say(KorTurn.REROUTING_AA, 0, 0);
        KorTurn.flagEnd(c, flags());
        is("a search takes it down", c.pic == 3 || c.pic == 8, false);

        fresh();
        say(1, 22, 20, d);
        clear();
        now += KorTurn.FLAG_MS;
        say(1, 22, 20, d);
        is("its time is over, by an update", c.pic + " [" + c.name + "]", "0 []");

        fresh();
        say(1, 300, 280, d);
        say(1, 22, 20, d);
        KorTurn.end(System.nanoTime() / 1000000L);
        Handler.posted = null;
        KorTurn.over(c);
        is("as the app calls it", Handler.delay + " " + c.pic, "10000 3");
        // the app says "navigation off" now, which wipes the flag: it goes out once more (approval 151)
        c.on.setLength(0);
        c.blanks = 0;
        KorTurn.again(c);
        is("the flag again, with the navigation on", c.on + all() + " " + Arrays.toString(Arrays.copyOf(c.list, 5)), "on 1 " + FLAG.replace("[]", "[a]")
                + " [-14, 1, 3, 0, 0]");
        Handler.posted.run();
        is("and after its time", c.pic, 8);
        is("the navigation off", c.on + "" + c.blanks + " [" + c.name + "]", "on 1 off 1 2 []");
        KorTurn.again(c);
        is("no flag, nothing again", c.on, "on 1 off 1 ");
        Handler.posted = null;
        KorTurn.end(System.nanoTime() / 1000000L);
        KorTurn.over(c);
        is("nothing is posted without a flag", Handler.posted, null);
    }

    /** the number of the flag that came up last */
    static int flags() {
        try {
            java.lang.reflect.Field f = KorTurn.class.getDeclaredField("flags");
            f.setAccessible(true);
            return f.getInt(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void lists() {
        fresh();
        say(1, 10000, 1240, t(3, 2, 90, 0, "", "a"), t(4, 1, -90, 260, "", "b"), t(5, 23, 0, 3300, "", "c"));
        is("list", Arrays.toString(Arrays.copyOf(c.list, 7)), "[-14, 3, 67, 70, -92, 97, 0]");
        is("distances", Arrays.toString(c.sub), "[1, 2, 1, 0, 0, 260, 1, 3, 3]");
        say(1, 10000, 1240, t(3, 2, 90, 0, "", "a"));
        is("one turn", Arrays.toString(Arrays.copyOf(c.list, 5)) + Arrays.toString(c.sub), "[-14, 1, 67, 0, 0][1, 2, 1, 15, 15, 65535, 15, 15, 65535]");
        fresh();
        say(1, 10000, 200, t(3, 23, 0, 0, "", "a"), t(4, 2, 90, 200, "", "b"));
        is("an exit and a right turn after it", c.pic + " " + c.dir, "19 90.0");
    }

    static void lanes() {
        is("straight, good", Arrays.toString(KorLane.lane(1, new int[] {0}, new int[] {0})), "[1, 1, 0, 0]");
        is("not good", Arrays.toString(KorLane.lane(0, new int[] {0, 90}, new int[] {1000})), "[15, 16, 18, 0]");
        is("one arrow of two", Arrays.toString(KorLane.lane(1, new int[] {0, 90}, new int[] {90})), "[7, 16, 18, 0]");
        is("preferred", Arrays.toString(KorLane.lane(2, new int[] {-90, 0}, new int[] {-90})), "[11, 9, 12, 0]");
        is("the arrow only in the highlight", Arrays.toString(KorLane.lane(1, new int[] {-90}, new int[] {0})), "[13, 9, 12, 0]");
        is("no angles", Arrays.toString(KorLane.lane(1, null, null)), "[1, 0, 0, 0]");
    }

    /** any input: nothing thrown, all within what the cluster takes */
    static void every() {
        java.util.Random x = new java.util.Random(1);
        String[] w = {"", "a", "지하차도 진입", "가나톨게이트", "휴게소", "경유지", "2,200원"};
        int bad = 0;
        for (int i = 0; i < 300000; i++) {
            if (x.nextInt(500) == 0) KorTurn.end(now);
            if (x.nextInt(500) == 0) clear();
            Object[][] rows = new Object[x.nextInt(4)][];
            for (int k = 0; k < rows.length; k++) {
                rows[k] = t(x.nextInt(6) + k, x.nextInt(60), x.nextInt(4) == 0 ? 0 : x.nextInt(361) - 180, x.nextInt(1500), w[x.nextInt(w.length)], w[x.nextInt(w.length)],
                        x.nextInt(400) - 200, x.nextInt(361) - 180);
                rows[k][2] = x.nextInt(8) == 0 ? 1 : 0;
                rows[k][3] = x.nextInt(8) == 0 ? 1 : 0;
            }
            say(x.nextInt(10) == 0 ? x.nextInt(7) : 1, x.nextInt(20000), x.nextInt(5) == 0 ? 0 : x.nextInt(2000), rows);
            boolean ok = c.pic >= 0 && c.pic < 256 && c.side >= 0 && c.side <= 0xffff && c.dir >= -7.5f && c.dir < 360f && c.dist >= 0f && c.bar >= 0
                    && c.bar <= 100 && c.bar % 10 == 0 && (c.pic >= 64 || c.pic == 0 || c.pic == 3 || c.pic == 8 || c.pic == 9 || c.bar > 0);
            if (!ok) bad++;
        }
        is("any input", bad, 0);
    }
}
