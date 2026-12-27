package epp;

import java.util.regex.Pattern;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md.
 *
 * Written for the K7 edition of this package in 2026-12, taken over on 2026-12-26. The words for toll gates come from Korea Projection
 * (StockTbt.java), "TG" and the fees shown in place of a toll gate's name from HMG Phone Projection TBT 1.0.12 (ch0iiih, FacilityGlyphs.java
 * and FacilityContext.java); both AGPL-3.0. 0.3.0 (approval 197): the words for underpasses and overpasses are in epp/KorStruct, one file with
 * CarPlay's.
 */

/** What the phone's words say of a turn beyond its type: toll gate, rest area, stopover (an underpass or overpass: epp/KorStruct). */
final class KorWords {
    private KorWords() {}

    private static final Pattern TG = Pattern.compile(".*[^A-Za-z]TG(?:$|[\\s()/,].*)");
    private static final Pattern FEE = Pattern.compile("[₩]?[0-9][0-9,]*(?:원|KRW)?(?:/L)?");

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
