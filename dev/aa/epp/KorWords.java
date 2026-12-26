package epp;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md.
 *
 * Written for the K7 edition of this package in 2026-12, taken over on 2026-12-26. The words for underpasses, overpasses and toll
 * gates come from Korea Projection (StockTbt.java), "TG" and the fees shown in place of a toll gate's name from HMG Phone
 * Projection TBT 1.0.12 (ch0iiih, FacilityGlyphs.java and FacilityContext.java); both AGPL-3.0.
 * Changed 2026-12-27 (approval 152): "going up" onto an overpass and the side named after a structure (the latter from the CarPlay module of
 * DL3-Suite, lunenk, AGPL-3.0), so that the same words give the same picture as on CarPlay (epp/KorTbt).
 */

/** What the phone's words say of a turn beyond its type: underpass, overpass, toll gate, rest area, stopover. */
final class KorWords {
    private KorWords() {}

    private static final String STRUCTURE = "(?:지하차도|지하도로|고가차도|고가도로)";
    private static final String[] BESIDE = {"옆길", "측도"}, ENTER = {"진입", "이용", "통과", "올라"};
    private static final String SIDE_OF = ".*" + STRUCTURE;
    /** beside one of these a structure's name may be a place or lie elsewhere */
    private static final String[] NOT = {"옆길", "측도", "아래", "밑", "하부", "진입하지", "하지마", "금지", "지나", "나와", "통과후", "방면",
            "사거리", "삼거리", "오거리", "교차로", "입구", "앞"};

    /** the structure and right after it what to do there; not "entry road", "after the entry", "do not enter", "before the entry" */
    private static final Pattern SAID = Pattern.compile("(?:(지하차도|지하도로)|고가차도|고가도로)(?:으로|로|를|을|에)?(?:(진입|이용|통과|올라)|옆|측도)"
            + "(?!로|하지|금지|불가|후|한후|한뒤|한다음|해|하여|전|지점)");
    private static final Pattern AROUND = Pattern.compile(STRUCTURE + "(?:으로|로|를|을|에)?"
            + "(?:(?:진입|이용|통과)(?:로|후|한후|한뒤|한다음|해|하여|전|지점)|옆)");
    private static final Pattern TG = Pattern.compile(".*[^A-Za-z]TG(?:$|[\\s()/,].*)");
    private static final Pattern FEE = Pattern.compile("[₩]?[0-9][0-9,]*(?:원|KRW)?(?:/L)?");

    /**
     * An underpass or overpass: {far picture, near picture, direction in 7.5-degree steps}, or null. The numbers are the Korean stock
     * navigation's: to the left into it, to the right the road beside it.
     */
    static int[] facility(int type, String text) {
        int[] s = said(type, text);
        return s != null ? s : named(type, text);
    }

    /** the words say outright what to do at the structure; only the one they act on counts, not one in a place's name before it */
    private static int[] said(int type, String words) {
        String text = words.replace(" ", "");
        Matcher m = SAID.matcher(text);
        // "beside the overpass, into the underpass": going in counts before passing beside
        int from = -1;
        while (m.find()) {
            if (from < 0) from = m.start();
            if (m.group(2) != null) {
                from = m.start();
                break;
            }
        }
        if (from < 0 || !m.find(from)) return null;
        boolean under = m.group(1) != null, enter = m.group(2) != null;
        boolean left = type == 1 || type == 13 || type == 20 || type == 49 || type == 52;
        boolean right = type == 2 || type == 14 || type == 21 || type == 50 || type == 53;
        if (!left && !right) {
            if (!ahead(type) && type != 51) return null;
            int at = text.lastIndexOf("방면", m.start());
            String near = text.substring(Math.max(0, at), m.start()) + text.substring(m.end(), Math.min(text.length(), m.end() + 6));
            boolean l = near.contains("왼쪽") || near.contains("좌측"), r = near.contains("오른쪽") || near.contains("우측");
            left = l && !r;
            right = r && !l;
            if (!enter && !left && !right) return null;
        }
        return way(under, enter, enter ? !right : left);
    }

    private static int[] way(boolean under, boolean enter, boolean left) {
        if (enter) return under ? (left ? new int[] {91, 46, 36} : new int[] {90, 45, 12}) : left ? new int[] {88, 44, 36} : new int[] {87, 43, 12};
        return under ? (left ? new int[] {85, 45, 36} : new int[] {84, 46, 12}) : left ? new int[] {82, 43, 36} : new int[] {81, 44, 12};
    }

    /** a structure's name, with or without what to do there */
    private static int[] named(int type, String words) {
        String text = words.replace(" ", "");
        // "before the underpass entry", "entry road", or beside it with no side known: not the way in
        if (AROUND.matcher(text).find()) return null;
        boolean under = KorRules.has(text, KorRules.UNDERPASS_WORDS), over = KorRules.has(text, KorRules.OVERPASS_WORDS);
        if (under == over) return null;
        boolean beside = KorRules.has(text, BESIDE), enter = KorRules.has(text, ENTER);
        for (String n : NOT)
            if (text.contains(n) && !(beside && KorRules.has(n, BESIDE))) return null;
        boolean left = type == 1 || type == 13 || type == 20 || type == 49, straight = type == 3 || type == 5;
        boolean right = type == 2 || type == 14 || type == 21 || type == 50;
        // "underpass, right side": the road beside it, whatever the arrow
        if (!enter) {
            boolean l = text.matches(SIDE_OF + "(?:좌측|왼쪽).*"), g = text.matches(SIDE_OF + "(?:우측|오른쪽).*");
            if (l && g) return null;
            if (l || g) {
                beside = true;
                left = l;
                right = g;
                straight = false;
            }
        }
        if (!left && !right && !straight) return null;
        // a plain turn at a crossing named after the structure, or a stopover there: a place's name, not the way
        if (!beside && !enter && (type == 1 || type == 20 || straight && text.contains("경유지"))) return null;
        if (!beside && !enter && right) {
            if (type != 14 && type != 50) return null;
            beside = true;
        }
        if (!beside) return way(under, true, !right);
        return straight ? null : way(under, false, left);
    }

    /** iAP2 kinds that go straight on: none given, straight, follow the road */
    static boolean ahead(int type) {
        return type == 0 || type == 3 || type == 5;
    }

    /** a motorway's or urban expressway's name (the words are the K7 edition's motorwayNext, 2026-12) */
    static boolean motorway(String text) {
        return KorWay.named(text);
    }

    static boolean toll(String text) {
        return KorRules.toll(text) || !KorRules.has(text, KorRules.TOLL_NOT_WORDS) && TG.matcher(text).matches();
    }

    /** a fee or a fuel price that a map app shows in turn with the name */
    static boolean fee(String s) {
        return FEE.matcher(s.replaceAll("\\s+", "")).matches();
    }

    static boolean rest(int type, String text) {
        if (!ahead(type) && type != 13 && type != 14) return false;
        String t = text.replace(" ", "");
        return (t.contains("휴게소") || t.contains("졸음쉼터")) && !toll(text);
    }

    static boolean stopover(int type, String text) {
        return (type == 10 || type == 12) && text.contains("경유지");
    }
}
