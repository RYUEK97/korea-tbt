package epp;

import java.util.Arrays;

/** Made-up Android Auto turns only: no drive, no place. Run by tests/aa/t.sh. */
public final class KorAaTest {
    private static final int LEFT = 1, RIGHT = 2, NONE = 3;

    static KorTest.Cluster c = new KorTest.Cluster();
    static long now = 1000000;
    static int trip = 20000, point;

    static void is(String what, Object got, Object want) {
        KorTest.is("AA " + what, got, want);
    }

    static void fresh() {
        KorAa.status(2, now += 60000);
        KorAa.status(1, now += 60000);
        c = new KorTest.Cluster();
        trip = 20000;
        point = 0;
    }

    static void show() {
        KorAa.show(c, trip, point, false, false, now);
    }

    static void turn(int event, int side, int angle, int number, String text) {
        now += 10;
        KorAa.turn(text, side, event, angle, number, now);
        show();
    }

    static void turn(int event, int side, String text) {
        turn(event, side, -1, -1, text);
    }

    static void go(int metres) {
        now += 1000;
        KorAa.distance(metres, now);
        show();
    }

    static String both(int event, int side, int angle, int number, String text) {
        fresh();
        turn(event, side, angle, number, text);
        go(5000);
        String far = c.pic + "";
        now += 60000; go(200);
        return far + "/" + c.pic + " s" + c.side + " d" + c.dir + " b" + c.bar;
    }

    static String both(int event, int side, String text) {
        return both(event, side, -1, -1, text);
    }

    /** the same turn as CarPlay gives it */
    static void same(String what, String aa, int type, int exit, String text) {
        is(what + ", as CarPlay's", aa, KorTest.both(type, exit, "", text));
    }

    static void run() throws Exception {
        pictures();
        near();
        names();
        cameras();
        camerasAnywhere();
        unit();
        reroute();
        ends();
        saids();
        quiet();
        ahead();
        exits();
        asks();
        again();
        words();
        every();
        KorAa.status(2, now += 60000);
    }

    static void pictures() {
        is("right", both(4, RIGHT, "a"), "67/13 s16 d90.0 b50");
        is("left", both(4, LEFT, "a"), "70/13 s2048 d270.0 b50");
        is("slight right", both(3, RIGHT, "a"), "66/13 s4 d45.0 b50");
        is("sharp left", both(5, LEFT, "a"), "69/13 s512 d225.0 b50");
        is("U-turn, no side", both(6, NONE, "a"), "72/31 s0 d270.0 b50");
        is("U-turn right", both(6, RIGHT, "a"), "73/31 s0 d90.0 b50");
        is("on-ramp right", both(7, RIGHT, "a"), "161/13 s3 d22.5 b50");
        is("on-ramp left", both(7, LEFT, "a"), "162/13 s16385 d337.5 b50");
        is("on-ramp", both(7, NONE, "a"), "160/13 s3 d22.5 b50");
        is("off-ramp right", both(8, RIGHT, "a"), "164/17 s0 d90.0 b10");
        is("off-ramp left", both(8, LEFT, "a"), "165/18 s0 d270.0 b10");
        is("off-ramp", both(8, NONE, "a"), "163/17 s0 d90.0 b10");
        is("fork right", both(9, RIGHT, "a"), "66/13 s3 d22.5 b50");
        is("fork left", both(9, LEFT, "a"), "71/13 s16386 d337.5 b50");
        is("fork without a side: no picture", both(9, NONE, "a").startsWith("0/0 "), true);
        is("merge", both(10, NONE, "a"), "65/13 s1 d0.0 b50");
        is("merge to a toll gate's road", both(10, NONE, "가나톨게이트"), "65/13 s1 d0.0 b50");
        is("straight", both(14, NONE, "a"), "65/13 s1 d0.0 b50");
        is("name change", both(2, NONE, "a"), "65/13 s1 d0.0 b50");
        is("roundabout, 3 o'clock", both(13, LEFT, 90, 1, "a"), "99/32 s16 d90.0 b50");
        is("roundabout, 12 o'clock", both(13, LEFT, 180, 2, "a"), "96/32 s1 d0.0 b50");
        is("roundabout, half past 10", both(13, LEFT, 210, 2, "a"), "107/32 s8192 d315.0 b50");
        is("roundabout, back", both(13, LEFT, 0, 4, "a").startsWith("102/32 "), true);
        is("roundabout, first exit, no angle", both(13, LEFT, -1, 1, "a"), "99/32 s16 d90.0 b50");
        is("roundabout, nothing known", both(13, LEFT, -1, -1, "a").startsWith("96/"), true);
        is("clockwise roundabout", both(13, RIGHT, 90, 1, "a").startsWith("201/"), true);
        is("out of the roundabout", both(12, LEFT, "a"), "66/13 s2 d22.5 b50");
        is("ferry", both(16, NONE, "a").startsWith("176/176 "), true);
        is("toll gate", both(14, NONE, "가나톨게이트"), "178/178 s0 d-7.5 b10");
        is("into the underpass", both(9, LEFT, "왼쪽 지하차도 진입"), "91/46 s0 d270.0 b50");
        same("right", both(4, RIGHT, "a"), 2, 90, "a");
        same("fork left", both(9, LEFT, "a"), 13, -10, "a");
        same("off-ramp right", both(8, RIGHT, "a"), 23, 0, "a");
        same("toll gate", both(14, NONE, "가나TG"), 5, 0, "가나TG");
        same("rest area", both(14, NONE, "가나휴게소"), 3, 0, "가나휴게소");
        same("overpass", both(3, RIGHT, "가나고가차도"), 50, 0, "가나고가차도");
        same("roundabout", both(13, LEFT, 90, 1, "a"), 28, 90, "a");
        is("destination right", both(19, RIGHT, "a").substring(0, 7), "113/113");
        is("destination left", both(19, LEFT, "a").substring(0, 7), "114/114");
        is("destination", both(19, NONE, "a").substring(0, 7), "112/112");
        go(31);
        is("31 m: not there", c.pic, 112);
        go(30);
        is("30 m: arrived", c.pic + " " + c.blanks, "3 2");
        go(60);
        is("a little back: still", c.pic, 3);
        go(400);
        is("far out again", c.pic, 112);
    }

    static void near() {
        fresh();
        turn(4, RIGHT, "a");
        is("no distance yet", c.pic + " " + c.err, "0 -1");
        go(1240);
        is("far: km, no name, no bar", c.pic + " " + c.dist + " " + c.unit + " " + c.bar + " [" + c.name + "]", "67 1.2 1 0 []");
        fresh();
        turn(4, RIGHT, "a");
        go(355);
        is("355 m", c.pic, 67);
        go(349);
        is("349 m", c.pic + " " + c.bar + " [" + c.name + "]", "13 90 [a]");
        go(389);
        is("a little back", c.pic, 13);
        go(20);
        turn(4, LEFT, "b");
        is("the next turn never gets the last one's metres", c.pic + " " + c.dist + " " + c.err + " [" + c.name + "]", "70 0.0 -3 []");
        go(200);
        is("then its own", c.pic + " " + c.dir + " " + c.dist + " [" + c.name + "]", "13 270.0 200.0 [b]");
        // a second turn just like the first, no event between
        fresh();
        turn(4, RIGHT, "a");
        go(15);
        go(10);
        go(395);
        is("a jump: held once", c.dist, 10.0f);
        go(390);
        is("the next one like it is far again", c.pic + " " + c.dist, "67 400.0");
    }

    static void names() {
        fresh();
        turn(9, LEFT, "a");
        go(300);
        for (int i = 0; i < 6; i++) {
            turn(2, NONE, "b");
            is("fork and name change by turns, " + i, c.pic, 13);
            go(290 - 20 * i);
            is("the fork stays, with the other name, " + i, c.pic + " " + c.dir + " [" + c.name + "]", "13 337.5 [b]");
            now += 1000;
            turn(9, LEFT, "a");
            is("the fork again, " + i, c.pic + " [" + c.name + "]", "13 [a]");
        }
        // 0.4.0 (approval 249): the same road's name with a farther distance for a moment, well before the turn
        fresh();
        turn(4, LEFT, "a");
        go(300);
        go(250);
        turn(2, NONE, "a");
        go(620);
        is("249 the same name, farther: the turn stays", c.pic + " " + c.dist, "13 250.0");
        now += 1500;
        go(600);
        is("249 and still", c.pic + " " + c.dist, "13 250.0");
        turn(4, LEFT, "a");
        go(210);
        is("249 the turn again, with its own distance", c.pic + " " + c.dist, "13 210.0");
        turn(2, NONE, "a");
        go(620);
        now += 3000;
        go(560);
        is("249 for 3 s: it is what is ahead", c.pic + " " + c.dist, "65 600.0");
        fresh();
        turn(4, LEFT, "a");
        go(250);
        turn(2, NONE, "b");
        go(620);
        is("267 another name, farther, well before the turn: it stays too", c.pic + " " + c.dist, "13 250.0");
        fresh();
        turn(4, LEFT, "a");
        go(250);
        go(35);
        turn(2, NONE, "a");
        go(620);
        is("249 35 m before the turn: it stays", c.pic + " d" + c.dir + " " + c.dist, "13 d270.0 35.0");
        now += 3000;
        go(610);
        is("249 and for 3 s at most", c.pic + "", "65");
        fresh();
        turn(4, LEFT, "a");
        go(250);
        go(35);
        turn(2, NONE, "a");
        go(620);
        turn(4, RIGHT, "b");
        go(610);
        is("249 held, and the next turn comes: at once", c.pic + "", "67");
        // 1.1.2 (approval 334): the farther distance comes up to a second before the notice
        fresh();
        turn(6, LEFT, "a");
        go(280);
        go(250);
        go(620);
        is("334 a U-turn, a farther distance without a word: it waits", c.pic + " " + c.dist, "31 250.0");
        turn(2, NONE, "b");
        go(610);
        is("334 the notice comes after it: the U-turn stays, going down as the other distance does", c.pic + " " + c.dist, "31 240.0");
        turn(6, LEFT, "a");
        go(210);
        is("334 the U-turn's own distance again", c.pic + " " + c.dist, "31 210.0");
        fresh();
        turn(6, LEFT, "a");
        go(280);
        go(250);
        go(620);
        go(610);
        go(600);
        go(590);
        is("334 no notice for 1.5 s: the farther distance is the turn's", c.dist + "", "600.0");
        // 1.2.0 (approval 354): the same 1.2 km again and again in slow traffic, then the other point's distance
        fresh();
        turn(4, LEFT, "a");
        for (int i = 0; i < 25; i++) go(1200);
        go(300);
        is("354 1.2 km for 25 s, a much lower distance for a moment: it waits", c.pic + " " + c.dist, "70 1.2");
        go(1200);
        is("354 and the turn's own again", c.pic + " " + c.dist, "70 1.2");
        fresh();
        turn(4, LEFT, "a");
        for (int i = 0; i < 25; i++) go(800);
        go(300);
        is("354 800 m for 25 s: as before, the lower one counts", c.pic + " " + c.dist, "13 300.0");
        // 1.2.0 (approval 355): a tunnel ahead by its name alone, and a camera's farther distance a second before its notice
        fresh();
        turn(2, NONE, "가나터널 진입");
        go(900);
        go(800);
        String was = c.dist + "";
        go(3900);
        is("355 a name alone is ahead, a farther distance without a word: it waits", c.dist + "", was);
        int n = index();
        turn(2, NONE, "구간단속 시작");
        go(3800);
        is("355 the camera's notice after it: the name's own distance stays", c.dist < 1000 && c.unit == 0, true);
        turn(2, NONE, "가나터널 진입");
        go(700);
        is("355 the same name again: the same point, not a new turn", index() + " " + c.dist, n + " 700.0");
        fresh();
        turn(2, NONE, "가나터널 진입");
        go(400);
        go(3900);
        now += 2000;
        go(3800);
        go(3790);
        is("355 the farther one stays: it is the next one's", c.dist + " " + c.unit, "3.8 1");
        // 1.2.0 (approval 363): the metres of a name change were another point's
        fresh();
        turn(9, LEFT, "a");
        go(1100);
        go(1000);
        n = index();
        turn(2, NONE, "b");
        go(956);
        turn(9, LEFT, "c");
        go(1000);
        is("363 the fork's own distance, with another name, after a name change's: the same fork", index() + " " + c.pic, n + " 71");
        fresh();
        turn(9, LEFT, "a");
        go(1000);
        n = index();
        turn(2, NONE, "b");
        go(956);
        turn(9, LEFT, "c");
        go(2000);
        is("363 farther than before the name change: another one", index() > n, true);
        // 1.1.2 (approval 335): the fee in place of the toll gate's name while its notice waits
        fresh();
        turn(4, LEFT, "a");
        go(250);
        turn(2, NONE, "가나톨게이트");
        turn(2, NONE, "800원");
        go(620);
        now += 3000;
        go(560);
        is("335 the toll gate, by its name", c.pic + " [" + c.name + "]", "178 [가나톨게이트]");
        fresh();
        turn(4, LEFT, "a");
        go(250);
        turn(2, NONE, "b");
        turn(2, NONE, "800원");
        go(620);
        now += 3000;
        go(560);
        is("335 a fee after another name: as before", c.pic + "", "65");
        fresh();
        turn(4, LEFT, "a");
        go(250);
        go(30);
        turn(2, NONE, "a");
        go(620);
        is("249 at the turn: at once, as before", c.pic + " " + c.dist, "65 600.0");
        fresh();
        turn(4, LEFT, "a");
        go(250);
        turn(4, RIGHT, "a");
        go(620);
        is("249 another turn, not a name change: at once", c.pic + " " + c.dist, "67 600.0");
        fresh();
        turn(4, RIGHT, "a");
        go(12);
        turn(2, NONE, "b");
        is("a name change after the turn waits for a distance", c.pic, 13);
        go(900);
        is("farther: the turn is over", c.pic + " " + c.dist, "65 900.0");
        fresh();
        turn(4, RIGHT, "a");
        go(12);
        turn(2, NONE, "b");
        is("nothing due yet", KorAa.due(now + 1900), false);
        is("due after 2 s", KorAa.due(now + 2000), true);
        now += 2000;
        show();
        is("no distance: the name change", c.pic, 65);
        fresh();
        turn(4, RIGHT, "a");
        go(300);
        turn(2, NONE, "b");
        go(290);
        now += 8000;
        show();
        is("held 8 s at most", c.pic, 65);
        // low distances in between
        fresh();
        turn(9, LEFT, "a");
        go(5000);
        turn(2, NONE, "b");
        go(200);
        is("a low distance in between is not used", c.pic + " " + c.dist, "71 5.0");
        go(4980);
        is("and the next is", c.pic + " " + c.dist, "71 5.0");
        go(200);
        go(190);
        go(180);
        go(170);
        is("unless it goes on", c.pic + " " + c.dist, "13 170.0");
        // 1.0.1 (approval 277): a speed camera's distance a second before its message, under 1,000 m too
        fresh();
        turn(9, RIGHT, "a");
        go(993);
        go(968);
        String[] want = {c.pic + "", "" + c.dist};
        go(239);
        is("277 a camera's distance before its message: not used", c.pic + " " + c.dist, want[0] + " " + want[1]);
        turn(2, NONE, "b");
        go(213);
        // 1.0.3 (approval 284): the camera's 26 m less are the turn's too
        is("277 and its message: the turn stays, its distance goes on", c.pic + " " + c.dist, want[0] + " 900.0");
        go(893);
        is("277 the turn's own again", c.pic + " " + c.dist, want[0] + " 900.0");
        turn(9, RIGHT, "a");
        go(868);
        turn(2, NONE, "b");
        go(139);
        go(113);
        is("277 the second time", c.pic + " " + c.dist, want[0] + " 800.0");
        turn(9, RIGHT, "a");
        go(798);
        is("277 and on", c.pic + " " + c.dist, want[0] + " 800.0");
        fresh();
        turn(4, RIGHT, "a");
        go(600);
        go(200);
        go(190);
        go(180);
        is("277 a new way at 600 m, the same kind of turn: 3 s at most", c.pic + " " + c.dist, "67 600.0");
        go(170);
        is("277 then its distance", c.pic + " " + c.dist, "13 170.0");
        fresh();
        turn(4, RIGHT, "a");
        go(290);
        go(100);
        is("277 under 300 m: at once, as before", c.pic + " " + c.dist, "13 100.0");
        // the same kind of turn with another name
        fresh();
        turn(4, RIGHT, "a");
        go(300);
        turn(4, RIGHT, "b");
        is("another name waits", c.pic + " [" + c.name + "]", "13 [a]");
        go(290);
        is("no farther: the same turn", c.pic + " [" + c.name + "]", "13 [b]");
        go(15);
        turn(4, RIGHT, "c");
        go(320);
        is("farther: the next one", c.pic + " " + c.dist + " [" + c.name + "]", "13 300.0 [c]");
        go(170); // 1.0.1 (approval 277): 320 to 15 m in a second would wait
        go(15);
        turn(4, RIGHT, "d");
        now += 2000;
        show();
        is("no distance: the next one, far", c.pic + " " + c.err, "67 -3");
        // a name that would change the picture is left out
        fresh();
        turn(9, LEFT, "왼쪽 지하차도 진입");
        go(300);
        turn(2, NONE, "시청 앞");
        go(290);
        is("the underpass stays", c.pic + " [" + c.name + "]", "46 [왼쪽 지하차도 진입]");
    }

    private static String seen() {
        return c.pic + " " + c.dist + " [" + c.name + "]";
    }

    /** 1.0.99 (approval 295): the car is asked for its distance unit once in 5 s */
    static void unit() {
        now += 60000;
        int a = com.hkmc.usm.USMManager.asked;
        String s = "";
        for (int i = 0; i < 20; i++) s += KorAa.unit(null, now + i * 250);
        is("295 20 ticks of 0.25 s: the car is asked once", com.hkmc.usm.USMManager.asked - a + " " + s, "1 00000000000000000000");
        com.hkmc.usm.USMManager.unit = 1;
        is("295 miles set in the car: the old answer until 5 s are over, then the new one",
                KorAa.unit(null, now + 4999) + " " + KorAa.unit(null, now + 5000) + " " + KorAa.unit(null, now + 9999) + " " + (com.hkmc.usm.USMManager.asked - a), "0 1 1 2");
        com.hkmc.usm.USMManager.unit = 0;
        now += 60000;
        is("295 and back", KorAa.unit(null, now), 0);
    }

    /** 1.0.99 (approvals 298, 305): a camera's notice is no turn whatever is ahead, and does not take an ended guidance up again */
    static void camerasAnywhere() {
        fresh();
        turn(19, NONE, "a");
        go(300);
        go(280);
        String was = c.pic + " [" + c.name + "]";
        turn(2, NONE, "신호과속단속");
        is("298 before the destination: nothing changes", seen(), was.replace(" [", " 280.0 ["));
        go(120);
        go(100);
        is("298 its distances are not the destination's", c.pic + " [" + c.name + "] " + (c.dist > 200 && c.dist <= 280), was + " true");
        turn(19, NONE, "a");
        go(180);
        is("298 the destination again, its own distance", seen(), was.replace(" [", " 180.0 ["));
        fresh();
        turn(11, LEFT, 90, 1, "r");
        go(300);
        was = seen();
        turn(2, NONE, "후면단속");
        go(120);
        is("298 before a roundabout: its picture and name stay", c.pic + " [" + c.name + "]", was.replace(" 300.0", ""));
        fresh();
        turn(4, RIGHT, "a");
        go(200);
        go(60);
        go(10);
        go(900);
        turn(2, NONE, "신호과속단속");
        go(300);
        go(250);
        is("298 just after a turn: no straight picture, no camera's name, not its 250 m", (c.pic != 65) + " " + c.name.contains("단속") + " " + (c.dist == 250), "true false false");
        turn(4, LEFT, "b");
        go(700);
        is("298 the next turn as ever (its far picture, which has no name)", seen(), "70 700.0 []");
        go(600);
        is("298 and its own distances", seen(), "70 600.0 []");
        fresh();
        int none = c.pic;
        turn(2, NONE, "신호과속단속");
        go(300);
        go(250);
        is("298 the first thing of a guidance: nothing is shown for it", c.pic + " [" + c.name + "]", none + " [" + new KorTest.Cluster().name + "]");
        turn(4, RIGHT, "a");
        go(400);
        is("298 the turn after it as ever", seen(), "67 400.0 []");
        go(200);
        is("298 and its near picture", seen(), "13 200.0 [a]");
        fresh();
        turn(4, RIGHT, "a");
        go(250);
        turn(2, NONE, "b");
        go(240);
        now += 4000;
        show();
        turn(2, NONE, "박스형");
        go(100);
        is("298 a road's name is up as the turn: the camera's does not take its place", c.name.equals("박스형") + " " + (c.dist == 100), "false false");
        try {
            car(true);
            close(37);
            turn(2, NONE, "후면단속");
            go(150);
            go(140);
            is("298 at the destination: approval 281's finish as before", drive(300, 8, true) > 0 ? c.pic : -1, 3);
            is("305 the camera's notice after that end: the guidance is not taken up again", KorAa.back("후면단속", NONE, 2, -1, -1), false);
            is("305 another turn is, as before, and a road's name", KorAa.back("b", RIGHT, 4, -1, -1) + " " + KorAa.back("b", NONE, 2, -1, -1), "true true");
            car(false);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /** 1.0.3 (approvals 282, 284): a camera's notice by its name, and the turn's distance going on meanwhile */
    static void cameras() {
        for (String w : new String[] {"후면단속", "신호과속단속", "박스형", "이동식"}) is("282 a camera: " + w, KorAa.camera(w), true);
        for (String w : new String[] {"", "a", "박스형 창고", "이동식당"}) is("282 no camera: " + w, KorAa.camera(w), false);
        fresh();
        turn(4, RIGHT, "a");
        go(280);
        go(260);
        go(240);
        turn(2, NONE, "후면단속");
        is("282 the notice itself: nothing changes", seen(), "13 240.0 [a]");
        go(230); // 10 m before the turn's: too near to be told by its distance
        is("284 its first distance: on by the car's own speed", seen(), "13 220.0 [a]");
        go(210);
        is("284 and by the notice's", seen(), "13 200.0 [a]");
        go(210);
        is("284 the car stands", seen(), "13 200.0 [a]");
        go(900);
        go(870);
        is("282 whatever it says", c.pic + " [" + c.name + "]", "13 [a]");
        turn(4, RIGHT, "a");
        go(150);
        is("282 the turn again, its own distance", seen(), "13 150.0 [a]");
        turn(2, NONE, "박스형");
        now += 10000;
        show();
        is("282 no distance for 10 s: the turn stays", seen(), "13 150.0 [a]");
        now += 10000;
        show();
        is("282 for 20 s at most", c.pic, 65);
        fresh();
        turn(4, RIGHT, "a");
        go(250);
        turn(2, NONE, "후면단속");
        go(100);
        turn(4, LEFT, "b");
        go(400);
        is("282 another turn meanwhile: at once", c.pic + " " + c.dist, "70 400.0");
        fresh();
        turn(4, RIGHT, "a");
        go(250);
        turn(2, NONE, "후면단속");
        go(100);
        turn(2, NONE, "b");
        go(90);
        is("282 another point's name while its distances come: not the turn's", c.name, "a");
        now += 2000;
        show();
        is("282 after 1.5 s without them, as before", c.name, "b");
        // standing before the notice: no speed
        fresh();
        turn(4, RIGHT, "a");
        go(250);
        go(250);
        turn(2, NONE, "후면단속");
        go(100);
        is("284 no speed known: it stands", c.dist, 250.0f);
        for (int m = 90; m > 0; m -= 10) go(m);
        is("284 less by the notice", c.dist, 160.0f);
        fresh();
        turn(4, RIGHT, "a");
        go(60);
        go(50);
        go(40);
        turn(2, NONE, "후면단속");
        for (int m = 300; m > 200; m -= 10) go(m);
        is("284 never under 10 m", c.dist, 10.0f);
        KorAa.status(4, now += 1000);
        KorAa.status(1, now += 1000);
        turn(4, LEFT, "b");
        is("284 a new way: nothing left of it", c.err, -3);
    }

    static void reroute() {
        fresh();
        turn(4, RIGHT, "a");
        go(200);
        KorAa.status(3, now += 100);
        is("rerouting: shown without a message", KorAa.due(now), true);
        show();
        is("the stock's picture for it", c.pic + " " + c.side + " " + c.err + " " + c.unit + " " + c.bar + " [" + c.name + "] " + c.blanks, "10 0 -3 15 0 [] 2");
        is("once", KorAa.due(now), false);
        go(190);
        is("the old route's distance", c.pic, 10);
        KorAa.status(1, now += 1000);
        show();
        is("over, nothing new yet", c.pic, 10);
        turn(4, LEFT, "b");
        is("the new route's turn, no old metres", c.pic + " " + c.err, "70 -1");
        go(700);
        is("and its distance", c.pic + " " + c.dist, "70 700.0");
        KorAa.status(3, now += 100);
        turn(4, RIGHT, "c");
        is("a turn while rerouting", c.pic, 10);
        KorAa.status(1, now += 100);
        show();
        is("comes at the end of it", c.pic, 67);
        go(500);
        KorAa.status(3, now += 100);
        KorAa.status(1, now += 100);
        go(480);
        is("the same turn goes on with a new distance", c.pic + " " + c.dist, "67 500.0");
        KorAa.status(3, now += 100);
        KorAa.status(1, now += 100);
        show();
        is("3 s", KorAa.due(now + 2900) + " " + KorAa.due(now + 3000), "false true");
        now += 3000;
        show();
        is("nothing came: the turn without a distance", c.pic + " " + c.err, "67 -1");
        // 1.1.0 (approval 316): a camera's notice is not the new route's first turn, nor its distance the new route's
        for (int k = 0; k < 3; k++) {
            String w = "316 a camera's notice " + (k == 0 ? "while rerouting" : k == 1 ? "just after it" : "just after it, with its distances") + ": ";
            fresh();
            turn(4, RIGHT, "a");
            go(200);
            KorAa.status(3, now += 100);
            show();
            if (k == 0) turn(2, NONE, "신호과속단속");
            is(w + "the search goes on", c.pic, 10);
            KorAa.status(1, now += 1000);
            show();
            if (k > 0) turn(2, NONE, "신호과속단속");
            if (k == 2) {
                go(400);
                go(390);
            }
            is(w + "still, nothing new has come", c.pic + " [" + c.name + "]", "10 []");
            if (k == 1) {
                is(w + "3 s from the end of the search, as without one", KorAa.due(now + 2950) + " " + KorAa.due(now + 3000), "false true");
                now += 3000;
                show();
                is(w + "then the turn without a distance, not the camera", c.pic + " " + c.err + " " + c.name.contains("단속"), "67 -1 false");
            }
            turn(4, LEFT, "b");
            go(700);
            is(w + "the new route's turn at once", c.pic + " " + c.dist, "70 700.0");
        }
        fresh();
        turn(4, RIGHT, "a");
        go(200);
        KorAa.status(3, now += 100);
        turn(2, NONE, "b");
        KorAa.status(1, now += 100);
        show();
        is("316 another road's name while rerouting: news, as before", c.pic != 10, true);
    }

    /** approval 280: a turn whose name goes back and forth keeps what one of them said */
    static void saids() {
        String[][] two = {{"가나 고가차도", "가나IC", "14"}, {"가나 지하차도", "다라", "14"}, {"가나톨게이트", "다라", "14"}, {"가나휴게소", "다라", "14"}, {"가나 고가차도", "다라IC", "9"}};
        for (String[] t : two) {
            int event = Integer.parseInt(t[2]), side = event == 9 ? LEFT : NONE;
            for (int first = 0; first < 2; first++) {
                fresh();
                turn(event, side, t[first]);
                go(330);
                String before = c.pic + "";
                turn(event, side, t[1 - first]);
                go(320);
                String then = c.pic + " " + c.side + " " + c.dir, name = c.name;
                StringBuilder s = new StringBuilder();
                for (int i = 0; i < 4; i++) {
                    turn(event, side, t[(first + i) % 2]);
                    go(310 - 10 * i);
                    if (!then.equals(c.pic + " " + c.side + " " + c.dir)) s.append(c.pic).append(' ');
                }
                is(t[0] + " and " + t[1] + ", " + first + ": the picture stays", s, "");
                if (first == 0) is("from the first on", then.split(" ")[0], before);
                else is("the name that says it still counts later", before.equals(then.split(" ")[0]), t[0].equals("가나휴게소"));
                turn(4, RIGHT, "마바");
                go(200);
                is("not for the next turn", c.pic + " " + c.side, "13 16");
            }
        }
        fresh();
        turn(9, LEFT, "가나고가차도");
        go(300);
        turn(9, LEFT, "왼쪽 지하차도 진입");
        go(290);
        String way = c.pic + "";
        turn(9, LEFT, "가나고가차도");
        go(280);
        is("the words of the way count for more than a name, and stay", way + " " + c.pic, "46 46");
        fresh();
        turn(14, NONE, "가나 고가차도");
        go(300);
        turn(14, NONE, "가나IC");
        go(20);
        go(900);
        go(1000);
        go(600);
        go(600);
        go(600);
        go(600);
        go(310);
        is("nor for the next straight on", c.pic + " " + c.side, "13 1");
    }

    /** a car: its positions and the app's tick */
    static final java.util.List<android.content.BroadcastReceiver> cars = new java.util.ArrayList<android.content.BroadcastReceiver>();
    static double lat;

    static void car(boolean there) throws Exception {
        java.lang.reflect.Field f = KorNavi.class.getDeclaredField("context");
        f.setAccessible(true);
        KorNavi.track(false);
        f.set(null, !there ? null : new android.content.Context() {
            @Override public android.content.Intent registerReceiver(android.content.BroadcastReceiver r, android.content.IntentFilter i) {
                cars.add(r);
                return null;
            }

            @Override public void unregisterReceiver(android.content.BroadcastReceiver r) {
                if (!cars.remove(r)) throw new IllegalArgumentException();
            }
        });
    }

    /** so many seconds at so many metres a second; the second in which the guidance is ended, or -1 */
    static int drive(int seconds, double mps, boolean placed) {
        for (int i = 1; i <= seconds; i++) {
            now += 1000;
            lat += mps / 111320.0;
            android.content.Intent p = new android.content.Intent("");
            p.putExtra("com.hkmc.telematics.gis.extra.LAT", lat).putExtra("com.hkmc.telematics.gis.extra.LON", 1.0);
            if (placed) for (android.content.BroadcastReceiver r : cars.toArray(new android.content.BroadcastReceiver[0])) r.onReceive(null, p);
            if (KorAa.finished(now)) {
                KorAa.status(2, now);
                KorTurn.over(c, now);
                return i;
            }
        }
        return -1;
    }

    static void close(int metres) {
        fresh();
        lat = 10;
        turn(19, NONE, "a");
        go(80);
        is("80 m: no position asked for", cars.size(), 0);
        go(metres);
    }

    /** approval 281: the phone goes quiet just before the destination */
    static void quiet() {
        try {
            car(true);
            close(37);
            is("close: listened to, and the tick goes on", cars.size() + " " + KorAa.waits(), "1 true");
            is("the car goes on: arrived after 10 s", drive(300, 8, true) + " " + c.pic, "10 3");
            is("nobody listens any more", cars.size() + " " + KorAa.waits(), "0 false");
            is("the same distance again is nothing", KorAa.back(37) + " " + KorAa.back("a", NONE, 19, -1, -1), "false false");
            is("another one is, and another turn", KorAa.back(30) + " " + KorAa.back("b", RIGHT, 4, -1, -1), "true true");
            KorAa.status(1, now);
            KorAa.distance(33, now);
            show();
            is("the phone goes on: its picture again", c.pic + " " + c.dist, "112 33.0");
            KorAa.status(2, now += 100);
            is("the phone's own end: nothing to go on with", KorAa.back(20), false);
            close(37);
            is("slowly", drive(300, 2, true), 22);
            close(37);
            is("at a light: nothing for 2 min", drive(119, 0.02, true) + " " + c.pic + " " + drive(5, 0, true) + " " + c.pic, "-1 112 1 3");
            close(37);
            drive(60, 0, true);
            go(30);
            is("the light is green", c.pic + " " + drive(9, 5, true) + " " + drive(9, 5, true), "3 -1 1");
            close(50);
            is("50 m", drive(300, 8, true), 10);
            close(51);
            is("51 m", drive(300, 8, true) + " " + cars.size(), "-1 0");
            close(37);
            is("no position: 2 min", drive(300, 8, false), 120);
            close(20);
            is("arrived as the phone said, and quiet: the flag goes as well", c.pic + " " + drive(300, 8, true), "3 10");
            close(37);
            turn(4, RIGHT, "b");
            is("another turn", drive(300, 8, true) + " " + cars.size(), "-1 0");
            close(37);
            KorAa.status(3, now += 100);
            is("another way is looked for", drive(300, 8, true) + " " + cars.size(), "-1 0");
            point = 1;
            close(37);
            point = 1;
            go(35);
            is("a stopover", drive(300, 8, true) + " " + cars.size(), "-1 0");
            fresh();
            turn(4, RIGHT, "a");
            go(37);
            is("a plain turn", drive(300, 8, true) + " " + cars.size(), "-1 0");
            car(false);
            close(37);
            is("no context yet: 2 min", drive(300, 8, true), 120);
            car(false);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    static void ends() {
        fresh();
        turn(4, RIGHT, "a");
        go(200);
        KorAa.status(2, now += 100);
        c = new KorTest.Cluster();
        show();
        turn(4, RIGHT, "a");
        go(100);
        is("nothing after the end", c.pic + " " + c.name, "0 null");
        KorAa.status(2, now += 100);
        KorAa.status(1, now += 60000);
        turn(4, RIGHT, "a");
        go(200);
        is("a new guidance at the same distance", c.pic + " " + c.dist, "13 200.0");
        fresh();
        turn(19, NONE, "a");
        trip = 400;
        go(400);
        trip = 25;
        go(25);
        is("at the destination", c.pic + " " + c.side + " " + c.err + " [" + c.name + "]", "3 65535 -3 []");
        KorAa.status(2, now += 100);
        is("the flag stays after the end", KorTurn.over(c, now) + " " + c.pic, "true 3");
        show();
        is("no message changes it", c.pic, 3);
        KorAa.status(1, now += 100);
        turn(4, RIGHT, "b"); // the way left is still the old one
        go(100);
        is("a new guidance takes it down", c.pic + " [" + c.name + "]", "13 [b]");
        fresh();
        turn(4, RIGHT, "a");
        go(20);
        KorAa.status(2, now += 100);
        is("ended on the way", KorTurn.over(c, now) + " " + c.pic, "false 8");
        fresh();
        KorAa.status(3, now += 100);
        show();
        is("rerouting before any turn", c.pic, 10);
    }

    static void ahead() {
        fresh();
        point = 1;
        turn(19, NONE, "a");
        go(700);
        is("a stopover", c.pic, 115);
        go(20);
        is("is not the destination", c.pic, 115);
        point = 0;
        go(10);
        is("the next stop's flag in its last metres", c.pic, 115);
        turn(19, RIGHT, "b");
        go(900);
        is("then the destination", c.pic, 113);
        point = 2;
        show();
        is("the second stopover", c.pic, 118);

        fresh();
        turn(4, RIGHT, "a");
        KorAa.ahead(0, "b", LEFT, -1, 4 | 255 << 8);
        KorAa.ahead(1, "c", RIGHT, -1, 8 | 255 << 8);
        KorAa.aheadEnd(2);
        go(1240);
        is("HUD: this and the next two", Arrays.toString(Arrays.copyOf(c.list, 7)), "[-14, 3, 67, 70, -92, 97, 0]");
        is("only this one's distance", Arrays.toString(c.sub), "[1, 2, 1, 15, 15, 65535, 15, 15, 65535]");
        turn(4, LEFT, "b");
        go(800);
        is("the next one's turn: the list moves up", Arrays.toString(Arrays.copyOf(c.list, 5)), "[-14, 2, 70, -92, 0]");
        turn(4, RIGHT, "x");
        go(800);
        is("another turn than announced", Arrays.toString(Arrays.copyOf(c.list, 5)), "[-14, 1, 67, 0, 0]");
        fresh();
        turn(8, RIGHT, "a");
        KorAa.ahead(0, "b", RIGHT, -1, 4 | 255 << 8);
        KorAa.aheadEnd(1);
        go(200);
        is("an exit: no combined picture without the distance between", c.pic, 17);
    }

    /** 0.4.2 (approval 265): a roundabout without an angle whose exit number alone changes */
    static void exits() {
        String[] from = new String[5];
        for (int n = 1; n <= 4; n++) {
            fresh();
            turn(13, LEFT, -1, n, "a");
            go(200);
            from[n] = c.pic + " " + c.dir;
        }
        is("a roundabout's exits differ without an angle", from[1].equals(from[2]), false);
        fresh();
        turn(13, LEFT, -1, 1, "a");
        go(200);
        int k = index();
        turn(13, LEFT, -1, 2, "a");
        is("exit 1 became 2: the picture at once", c.pic + " " + c.dir, from[2]);
        is("the same turn, its distance kept", index() + " " + c.dist, k + " 200.0");
        go(190);
        is("and stays", c.pic + " " + c.dir, from[2]);
        turn(13, LEFT, -1, -1, "a");
        go(180);
        is("a message without the number changes nothing", c.pic + " " + c.dir, from[2]);
        fresh();
        turn(13, LEFT, -1, -1, "a");
        go(200);
        turn(13, LEFT, -1, 3, "a");
        is("the number came later", c.pic + " " + c.dir, from[3]);
        fresh();
        turn(13, LEFT, -1, 1, "");
        go(200);
        go(20);
        turn(13, LEFT, -1, 2, "");
        go(400);
        go(300);
        go(200);
        is("the next roundabout, both nameless", c.pic + " " + c.dir, from[2]);
        fresh();
        turn(13, LEFT, 90, 1, "a");
        go(200);
        String with = c.pic + " " + c.dir;
        turn(13, LEFT, 180, 2, "a");
        go(190);
        is("with an angle: as before, another turn", c.pic + " " + c.dir, both13(180, 2));
        is("and the first by its angle", with, both13(90, 1));
    }

    private static int index() {
        try {
            java.lang.reflect.Field f = KorAa.class.getDeclaredField("index");
            f.setAccessible(true);
            return f.getInt(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static String both13(int angle, int number) {
        int p = c.pic;
        float d = c.dir;
        fresh();
        turn(13, LEFT, angle, number, "a");
        go(200);
        String s = c.pic + " " + c.dir;
        c.pic = p;
        c.dir = d;
        return s;
    }

    /** 0.4.2 (approval 264): a new turn is asked about at once, also in the wait after no answer, and nothing waits where nobody answers */
    static void asks() {
        KorMap.Link was = KorMap.test;
        for (int mode = 0; mode < 2; mode++) {
            final java.util.List<Long> at = new java.util.ArrayList<Long>();
            final long[] t = {now += 1000000};
            final boolean none = mode == 0;
            KorMap.end();
            KorMap.test = new KorMap.Link() {
                public String send(String l) {
                    if (l.equals("9")) return null;
                    at.add(t[0]);
                    return none ? null : "2 " + l.split(" ")[1] + " 0 0 0 0 0 0 -1 -1 0 0 0 0 0 0";
                }
            };
            long t0 = t[0];
            boolean waits = false;
            for (int i = 0; i < 12; i++) {
                t[0] = t0 + i * 1000L;
                KorTurn.Row r = new KorTurn.Row();
                r.index = i < 3 ? 1 : 2;
                r.type = 13;
                KorMap.at(r.key(), r, 13, 600 - 20 * i, true, 72, false, null, t[0]);
                if (i > 2) waits |= KorMap.waits(r.key(), t[0]);
            }
            StringBuilder b = new StringBuilder();
            for (long x : at) b.append((x - t0) / 1000).append(' ');
            is(none ? "nobody answers: asked at the turn and at the next one, then the long wait" : "\"nothing here\" is an answer: asked each second", b.toString(),
                    none ? "0 3 " : "0 1 2 3 4 5 6 7 8 9 10 11 ");
            is("nothing waits for it", waits, false);
        }
        KorMap.end();
        KorMap.test = was;
        now += 1000000;
    }

    /** 1.0.3 (approvals 286, 287): the map's answer is shown, and the next question asked, without a word from the phone */
    static void again() throws Exception {
        KorMap.Link was = KorMap.test;
        final java.util.List<Long> at = new java.util.ArrayList<Long>();
        final String[] say = {null};
        KorMap.test = new KorMap.Link() {
            public String send(String l) {
                if (l.equals("9")) return null;
                at.add(now);
                return say[0] == null ? null : "2 " + l.split(" ")[1] + say[0];
            }
        };
        final String nothing = " 0 0 0 0 0 0 -1 -1 0 0 0 0 0 0", shape = " 0 13 16 12 0 0 -1 -1 0 0 0 0 0 0";
        KorAa.status(2, now += 60000);
        KorMap.end();
        // the map confirms in its second look; the phone says one distance and no more
        say[0] = nothing;
        LateTest.field("silent", 0);
        fresh();
        LateTest.field("running", true); // the answer is on its way until work()
        turn(4, RIGHT, "a");
        go(200);
        at.clear();
        is("286 asked: ask again soon, nothing to show yet", KorAa.waits() + " " + KorAa.due(now), "true false");
        now += 500;
        LateTest.work();
        is("286 the answer is there: shown at once", KorAa.due(now), true);
        LateTest.field("running", true);
        show();
        is("286 then nothing until the next question", KorAa.due(now) + " " + KorAa.due(now + 399) + " " + KorAa.due(now + 400), "false false true");
        now += 400;
        show();
        say[0] = shape;
        now += 500;
        LateTest.work();
        is("286 the second answer too", KorAa.due(now), true);
        show();
        is("286 with the side street", c.side, 16);
        now += 1000;
        is("286 found: no more questions, no more ticks for it", KorAa.due(now) + " " + KorMap.busy(now), "false false");
        // the car stands, the map finds nothing: it is not asked for ever
        say[0] = nothing;
        fresh();
        turn(4, LEFT, "b");
        go(200);
        at.clear();
        int shows = 0;
        for (int i = 0; i < 240; i++) {
            now += 250;
            if (!KorAa.due(now)) continue;
            show();
            shows++;
        }
        is("286 a minute's stand: two or three questions more, then quiet", at.size() >= 2 && at.size() <= 3 && shows <= 8 && !KorMap.busy(now), true);
        // nobody there
        for (int i = 0; i < 2; i++) {
            say[0] = i == 0 ? null : nothing;
            KorAa.status(2, now += 60000);
            KorMap.end();
            LateTest.field("silent", 0);
            fresh();
            turn(4, RIGHT, "a");
            long t0 = now;
            at.clear();
            for (int k = 0; k < 30; k++) go(600 - 5 * k);
            StringBuilder b = new StringBuilder();
            for (long x : at) b.append((x - t0) / 1000).append(' ');
            if (i == 0) is("287 nobody answers: twice after 4 s, then every 10 s", b.toString(), "1 5 9 19 29 ");
            else is("287 an answer: each second", at.size() >= 29, true);
        }
        KorAa.status(2, now += 60000);
        KorMap.end();
        KorMap.test = was;
        now += 1000000;
    }

    /** 0.4.2 (approval 268), log only: the words the lanes would give, as CarPlay's; b: the arrows are on the route */
    static void words() {
        int b = KorLane.BLUE, w = 1;
        is("no lanes", said(1), "");
        KorFork.auto(ForkTest.auto(b, 7, b, 7, w, 1, w, 1));
        is("left, the two on the left", said(1), "\uc88c\ud68c\uc804 1,2\ucc28\ub85c");
        is("the same lanes, but a right turn", said(2), "null");
        KorFork.auto(ForkTest.auto(w, 7, b, 1, b, 1, w, 3));
        is("straight on before a turn", said(1), "\uc804\ubc29\uad50\ucc28\ub85c 2,3\ucc28\ub85c");
        KorFork.auto(ForkTest.auto(w, 7, w, 1, w, 3));
        is("no route among them", said(1), "");
        KorFork.auto(ForkTest.auto(b, 1, b, 1));
        is("all of them", said(1), "");
        KorFork.auto(null);
        is("none again", said(1), "");
    }

    private static String said(int type) {
        return "" + KorFork.words(type);
    }

    /** any input: nothing thrown, all within what the cluster takes */
    static void every() {
        java.util.Random x = new java.util.Random(2);
        String[] w = {null, "", "a", "b", "지하차도 진입", "가나톨게이트", "휴게소", "경유지", "2,200원"};
        int bad = 0;
        for (int i = 0; i < 300000; i++) {
            now += x.nextInt(1500);
            int k = x.nextInt(20);
            if (k == 0 && x.nextInt(10) == 0) {
                KorAa.status(x.nextInt(5), now);
                KorTurn.over(c, now);
            }
            else if (k < 7) KorAa.turn(w[x.nextInt(w.length)], x.nextInt(5), x.nextInt(4) == 0 ? 2 : x.nextInt(24) - 1, x.nextInt(800) - 400, x.nextInt(8) - 1, now);
            else if (k == 7) KorAa.ahead(x.nextInt(5) - 1, w[x.nextInt(w.length)], x.nextInt(4), x.nextInt(362) - 1, x.nextInt(65536));
            else if (k == 8) KorAa.aheadEnd(x.nextInt(5));
            else KorAa.distance(x.nextInt(3) == 0 ? x.nextInt(3000) - 10 : x.nextInt(60), now);
            KorAa.due(now);
            KorAa.waits();
            KorAa.show(c, x.nextInt(20000) - 1, x.nextInt(5), x.nextInt(9) == 0, x.nextInt(9) == 0, now);
            boolean ok = c.pic >= 0 && c.pic < 256 && c.side >= 0 && c.side <= 0xffff && c.dir >= -7.5f && c.dir < 360f && c.dist >= 0f && c.bar >= 0
                    && c.bar <= 100 && c.bar % 10 == 0;
            if (!ok) bad++;
        }
        is("any input", bad, 0);
    }
}
