package epp;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md.
 *
 * Written for the K7 edition of this package in 2026-12, taken over on 2026-12-26. The words come from Korea Projection (StockTbt.java) and
 * HMG Phone Projection TBT 1.0.12 (ch0iiih, FacilityGlyphs.java), the side named after a structure from the CarPlay module of DL3-Suite
 * (lunenk); all AGPL-3.0. 0.3.0 (approval 197): one file for CarPlay (epp/KorTbt) and Android Auto (epp/KorTurn), until 0.1.1 each had its own.
 */

/**
 * An underpass or overpass in the phone's words: {far picture, near picture, direction in 7.5-degree steps}. The triples are the engine's
 * (RGIconIDToClusterDispType, SetCaseUnderPass, SetCaseOverPass). K7 stock drives had only four of them: 91/46 and 88/44 to the left (into it,
 * 12 of 12), 84/46 and 81/44 to the right (the road beside it, 5 of 5); a keep right or slight right with just the name takes the latter.
 */
final class KorStruct {
    private KorStruct() {}

    private static final String[] UNDER = {"지하차도", "지하도로"}, OVER = {"고가차도", "고가도로"};
    private static final String STRUCTURE = "(?:지하차도|지하도로|고가차도|고가도로)", SIDE_OF = ".*" + STRUCTURE;
    private static final String[] BESIDE = {"옆길", "측도"}, ENTER = {"진입", "이용", "통과", "올라"};
    /** beside one of these a structure's name may be a place or lie elsewhere */
    private static final String[] NOT = {"옆길", "측도", "아래", "밑", "하부", "진입하지", "하지마", "금지", "지나", "나와", "통과후", "방면",
            "사거리", "삼거리", "오거리", "교차로", "입구", "앞"};

    /** the structure and right after it what to do there; not "entry road", "after the entry", "do not enter", "before the entry" */
    private static final Pattern SAID = Pattern.compile("(?:(지하차도|지하도로)|고가차도|고가도로)(?:으로|로|를|을|에)?(?:(진입|이용|통과|올라)|옆|측도)"
            + "(?!로|하지|금지|불가|후|한후|한뒤|한다음|해|하여|전|지점)");
    private static final Pattern AROUND = Pattern.compile(STRUCTURE + "(?:으로|로|를|을|에)?"
            + "(?:(?:진입|이용|통과)(?:로|후|한후|한뒤|한다음|해|하여|전|지점)|옆)");

    private static boolean has(String text, String[] words) {
        for (String w : words) if (text.contains(w)) return true;
        return false;
    }

    static boolean under(String text) {
        return has(text, UNDER);
    }

    static boolean over(String text) {
        return has(text, OVER);
    }

    /** by the words, or null. On CarPlay the car's map goes before a mere name (named), not before said() */
    static int[] facility(int type, String words) {
        int[] s = said(type, words);
        return s != null ? s : named(type, words);
    }

    /**
     * The phone's own words for this turn, or null: "'나래교' 방면으로 왼쪽 고가차도 진입", "지하차도 옆 도로". Only the structure the words act on counts, not
     * one in a place's name before it. The side is the turn's, for a straight one the words' own.
     */
    static int[] said(int type, String words) {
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
            if (type != 0 && type != 3 && type != 5 && type != 51) return null;
            int at = text.lastIndexOf("방면", m.start());
            String near = text.substring(Math.max(0, at), m.start()) + text.substring(m.end(), Math.min(text.length(), m.end() + 6));
            boolean l = near.contains("왼쪽") || near.contains("좌측"), r = near.contains("오른쪽") || near.contains("우측");
            left = l && !r;
            right = r && !l;
            if (!enter && !left && !right) return null;
        }
        return way(under, enter, enter ? !right : left);
    }

    /** into the structure or the road beside it, to the left or the right */
    private static int[] way(boolean under, boolean enter, boolean left) {
        if (enter) return under ? (left ? new int[] {91, 46, 36} : new int[] {90, 45, 12}) : left ? new int[] {88, 44, 36} : new int[] {87, 43, 12};
        return under ? (left ? new int[] {85, 45, 36} : new int[] {84, 46, 12}) : left ? new int[] {82, 43, 36} : new int[] {81, 44, 12};
    }

    /** a structure in the words, with or without what to do there */
    static int[] named(int type, String words) {
        String text = words.replace(" ", "");
        // "before the underpass entry", "entry road", or beside it with no side known: not the way in
        if (AROUND.matcher(text).find()) return null;
        boolean under = has(text, UNDER), over = has(text, OVER);
        if (under == over) return null;
        boolean beside = has(text, BESIDE), enter = has(text, ENTER);
        for (String n : NOT)
            if (text.contains(n) && !(beside && has(n, BESIDE))) return null;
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
}
