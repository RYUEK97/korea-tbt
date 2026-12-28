package epp;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package.
 */

/**
 * 0.4.0 (approval 237): motor-vehicle-only roads that the car's map has as general ones (road type 5, link 2), by the names the driver registered on
 * the wireless page (K7Logs, one name a line). A turn at the end of such a road counts as an urban expressway's: its near picture comes up from 550 m,
 * not 350 m. Only for the road that leads into the turn; what the map says of the car's own road stays as it is. The names stay in the car and in no line of the log.
 */
final class KorRoads {
    static String file = "/data/nemesis/epp/tbt-roads";
    private static final int GENERAL = 5, MAIN = 2, CITY = 1, MOST = 20, KEPT = 32;

    /** a road's name in the car's map, null when it can't be read now */
    interface Names {
        String of(long parcel, long link);
    }

    private static Set<String> names;
    /** what was found out of a road already: each name is read once */
    private static final Map<String, Boolean> KNOWN = new LinkedHashMap<String, Boolean>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> e) {
            return size() > KEPT;
        }
    };

    private KorRoads() {
    }

    /** read once, as the settings are: a change counts after a restart */
    private static Set<String> names() {
        if (names != null) return names;
        Set<String> s = new HashSet<String>();
        try {
            if (new File(file).length() < 16384) {
                BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
                try {
                    for (String l; s.size() < MOST && (l = r.readLine()) != null;) if (bare(l).length() > 0) s.add(bare(l));
                } finally {
                    r.close();
                }
            }
        } catch (Exception e) {
            // no file: none registered
        }
        return names = s;
    }

    private static String bare(String s) {
        return s.replaceAll("\\s+", "");
    }

    /** the road type to go by for a road of this type and link type: CITY for a registered one, else its own. On the lookups' thread */
    static int type(int type, int link, long parcel, long id, Names of) {
        if (type != GENERAL || link != MAIN || names().isEmpty()) return type;
        String k = parcel + ":" + id;
        Boolean is = KNOWN.get(k);
        if (is == null) {
            String n = of.of(parcel, id);
            if (n == null) return type;
            is = Boolean.valueOf(names().contains(bare(n)));
            KNOWN.put(k, is);
        }
        return is ? CITY : type;
    }

    /** for the tests: as after a start */
    static void again() {
        names = null;
        KNOWN.clear();
    }
}
