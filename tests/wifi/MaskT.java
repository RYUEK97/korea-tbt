import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/**
 * The system log's masking (dev/wifi/KorMask.java) on very many lines, all made up: what stands for a person, a phone or a place must not come
 * through, and lines without such a thing must come through as they are.  usage: MaskT <lines> <seed>
 */
public final class MaskT {
    static Random r;
    static final String ABC = "abcdefghijklmnopqrstuvwxyz", HEX = "0123456789abcdef", CAPS = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    static final String[] SYLLABLES = "가 나 다 라 마 바 사 아 자 차 카 타 파 하 거 너 더 러 머 버".split(" ");
    static final String[] FAMILY = {"Avelorn", "Bexhilda", "Corvandel", "Dunmarrow", "Eskeldine", "Farrowick", "Gildermoth", "Havencroft"};
    /** what must not be in the line that comes out */
    static List<String> secret;

    static String of(String from, int n) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < n; i++) s.append(from.charAt(r.nextInt(from.length())));
        return s.toString();
    }

    static String s(String x) {
        secret.add(x);
        return x;
    }

    static String pick(String... x) {
        return x[r.nextInt(x.length)];
    }

    static String mac() {
        String sep = pick(":", "-", "_"), x = of(HEX, 2);
        for (int i = 0; i < 5; i++) x += sep + of(HEX, 2);
        return s(r.nextBoolean() ? x : x.toUpperCase());
    }

    static String hangul(int n) {
        StringBuilder x = new StringBuilder();
        for (int i = 0; i < n; i++) x.append(pick(SYLLABLES));
        return s(x.toString());
    }

    static String place() {
        return s((r.nextInt(9) + 1) + "" + r.nextInt(10) + "." + of("123456789", 6));
    }

    static String phone() {
        String a = of("123456789", 4), b = of("123456789", 4);
        switch (r.nextInt(4)) {
            case 0: return "010-" + s(a) + "-" + s(b);
            case 1: return "+82 10 " + s(a) + " " + s(b);
            case 2: return "010 " + s(a) + " " + s(b);
            default: return "010" + s(a + b);
        }
    }

    /** the phones' and networks' own names: said once with their key, and masked from then on wherever they come */
    static final List<String> met = new ArrayList<String>();

    static String own() {
        String n;
        if (met.size() < 60 && r.nextInt(50) == 0) {
            // 0.3.1 (approval 224): of one letter too
            n = r.nextInt(8) == 0 ? pick("j", "k", "J", "K", "X") : r.nextInt(3) == 0 ? pick("x", "q", "z") + of(ABC, 6) : r.nextInt(2) == 0 ? "Net" + of(ABC, 5) + of("123456789", 3) : of(ABC, 4) + "." + pick("q", "z") + of(ABC, 5);
            met.add(n);
        } else if (met.isEmpty()) return own();
        else n = met.get(r.nextInt(met.size()));
        return s(n);
    }

    static final String[] KIND = {"hardware address", "address without marks", "udid", "serial", "imei", "place", "place in whole numbers", "telephone", "mail", "link", "Hangul name", "road",
            "destination", "song", "whose phone", "key", "own name with its key", "own name again", "bytes", "escaped", "quoted", "IPv6", "account", "mail or link with a key's name in it", "map engine", "nothing in it", "Android Auto's words", "name in the network", "name cut short", "song without a mark", "source that is no map app"};

    /** level, tag and text of a line of this kind */
    static String text(int k) {
        switch (k) {
            case 0: return "connect to " + mac() + " state " + r.nextInt(9);
            case 1: return "peer " + s(of(HEX, 12)) + " lost";
            case 2: return "id " + s(of(HEX, 8) + "-" + of(HEX, 4) + "-" + of(HEX, 4) + "-" + of(HEX, 4) + "-" + of(HEX, 12)) + " and " + s("0000" + of("0123456789", 4) + "-" + of("0123456789ABCDEF", 16));
            case 3: return pick("serial ", "sn ", "device ") + s(of(CAPS, 3) + of("123456789", 3) + of(CAPS + "123456789", 6)) + " found";
            case 4: return "modem " + s("35" + of("0123456789", 13)) + " ready";
            case 5: return "position " + place() + ", " + place() + " heading " + r.nextInt(360);
            case 6: return "raw " + s(of("123456789", 9)) + "/" + s(of("123456789", 8)) + " ok";
            case 7: return pick("call ", "number=", "from ") + phone();
            case 8: return "mail " + s(of(ABC, 7) + "." + of(ABC, 4)) + "@" + s(of(ABC, 8)) + ".com sent";
            case 9: return "open https://" + s(of(ABC, 9)) + ".net/" + s(of(ABC, 7) + "?" + of(HEX, 6));
            case 10: return "contact " + hangul(3) + " " + hangul(4);
            case 11: return pick("mCurrentRoadName ", "roadName=", "mCurrentRoadName => ") + s(pick(FAMILY)) + "-ro " + s(of("123456789", 3));
            case 12: return pick("destinationName: ", "mDestinationAddress = ") + s(pick(FAMILY)) + " tower, floor " + s(of("123456789", 3));
            case 13: return pick("title=", "mArtist: ", "albumName = ") + s(pick(FAMILY) + " " + of(ABC, 5));
            case 14: return "hello " + s(pick(FAMILY)) + pick("'s ", "\u2019s ") + s(pick("iPhone", "Galaxy", "iPad"));
            case 15: return pick("linkKey: ", "psk=", "passphrase = ", "password:") + s(of(ABC + HEX, 10));
            case 16: return pick("deviceName=", "ssid: ", "remote_name = ", "phoneName: ") + own() + pick(", state ", " state ", " state=") + r.nextInt(9); // 0.3.2 (approval 227): also without a comma
            case 17: return met.isEmpty() ? "nothing" : "joined " + s(met.get(r.nextInt(met.size()))) + " again";
            case 18: {
                StringBuilder x = new StringBuilder();
                for (int i = 0; i < 10; i++) x.append(i == 0 ? "" : " ").append(of(HEX, 2));
                return "rx " + s(x.toString());
            }
            case 19: return "json " + s("\\uac" + of(HEX, 2) + "\\ub0" + of(HEX, 2));
            case 20: return "text \"" + s(pick(FAMILY) + " " + of("123456789", 2)) + "\" shown";
            case 21: return "neighbour fe80::" + s(of("123456789", 3) + ":" + of(HEX, 4) + ":" + of(HEX, 4) + ":" + of(HEX, 4)) + " up";
            case 22: return pick("account=", "userAccount: ") + s(pick(FAMILY) + "_" + of("123456789", 2));
            // approval 182: the masking goes from such a word to the end of the line; what stands before it must go as well
            case 23: {
                String w = pick("psk", "password", "passphrase", "linkkey", "passkey", "pincode"), host = s(of(ABC, 6));
                switch (r.nextInt(4)) {
                    case 0: return "mail " + s(of(ABC, 7) + "." + of(ABC, 4)) + "@" + w + host + ".com sent";
                    case 1: return "mail " + s(of(ABC, 7)) + "@" + s(of(ABC, 5)) + "-" + w + "." + host + ".net";
                    case 2: return "mail " + s(of(ABC, 7)) + "." + w + s(of(ABC, 4)) + "@" + host + ".com sent";
                    default: return "open https://" + s(of(ABC, 9)) + ".net/" + w + host;
                }
            }
            // 0.1.1 (approval 187): what Android Auto gave (epp/KorRaw)
            case 26: return pick("aa turn event 4 side 1 angle -1 number -1 road name ", "aa ahead 1 event 4 side 2 angle -1 number 3 road name ", "aa sent road name ")
                    + "\"" + s(pick(FAMILY)) + " " + hangul(3) + "\"";
            // 0.3.4 (approvals 232, 233); few names, as each is learnt
            case 27: return pick("resolved to: ", "connecting to ") + s(pick(FAMILY)) + pick("s-iPhone", "-Galaxy", "-iPhone-7") + ".local." + pick(" port: 50175", "%10 on port 50175", "");
            case 28: return "disconnection to (" + s(pick(FAMILY).substring(0, 4)) + "****, 0A:1B:2C:**:**:**;) Only Audio";
            case 29: return pick("onMediaReceiveTitle() ", "onMediaReceiveArtist() ", "analyze Media String : Title is ", "Artist is ", "Composer is ") + s(pick(FAMILY) + " " + of(ABC, 5)) + pick("", " SourceType");
            // 1.0.0 (approval 276): a name that is no map app's, also one with such a name in it
            case 30: return "[ u ] onRouteGuidanceUpdate => mSourceName " + s(hangul(3)) + pick("", " \uc9c0\ub3c4", " TMAP");
            default: return null;
        }
    }

    static final String[] TAG = {"I TccCarPlay", "D BTCMService", "W Iap2Service", "D WifiStateMachine", "I ActivityManager", "E AndroidRuntime", "I CarPlay_Main", "D DiPOService"};

    static String plain() {
        switch (r.nextInt(8)) {
            case 0: return "turn " + r.nextInt(99) + " type " + r.nextInt(54) + " side 0 junction 0 exit " + (r.nextInt(360) - 180) + " state 1 -> 70 / 13 streets 9 dir 24 bar 90 remain " + r.nextInt(9999);
            // a package that begins with "psk" is taken for the key's name: more is masked than need be, nothing less
            case 1: return "\tat com.x" + of(ABC, 4) + ".x" + of(ABC, 3) + ".C$D.run(C.java:" + r.nextInt(999) + ")";
            case 2: return "START u0 {act=android.intent.action.MAIN cmp=com.a.b/.C} from pid " + r.nextInt(9999);
            case 3: return "state changed " + r.nextInt(9) + " to " + r.nextInt(9) + " after " + r.nextInt(99999) + " ms";
            case 4: return "lanes index " + r.nextInt(500) + " count 3 status 1,2,0 way 3,40,10";
            // 0.1.1 (approvals 188, 190, 191): where an exception came from, the junctions a lookup came to
            case 5: return "error in turn " + r.nextInt(99) + " type 9 state 1: NullPointerException at KorTbt.java:" + r.nextInt(3000) + " < KorWay.java:" + r.nextInt(300);
            case 6: return "missed turn " + r.nextInt(99) + " type 9 m 480 target-distance-not-found to 570 nodes " + r.nextInt(300) + "/3 " + r.nextInt(600) + "/4g";
            case 7: if (r.nextBoolean()) return "[ u ] onRouteGuidanceUpdate => mSourceName " + pick("TMAP", "NAVER Map", "Maps");
            default: return "onServiceConnected ComponentInfo{com.a.b/com.a.b.Service}";
        }
    }

    public static void main(String[] a) {
        int n = Integer.parseInt(a[0]), through = 0, changed = 0, dropped = 0, met2 = 0;
        r = new Random(Long.parseLong(a[1]));
        Map<String, Integer> kinds = new TreeMap<String, Integer>();
        for (int i = 0; i < n; i++) {
            secret = new ArrayList<String>();
            int k = r.nextInt(KIND.length);
            String t = text(k);
            boolean clean = t == null, engine = k == 24;
            if (clean) t = engine ? "stopped: other map engine " + of(HEX, 64) : plain();
            String tag = engine ? "W EPP-MAP" : pick(TAG), head = String.format("12-%02d %02d:%02d:%02d.%03d %5d %5d ", 1 + r.nextInt(28), r.nextInt(24), r.nextInt(60), r.nextInt(60), r.nextInt(1000), r.nextInt(30000), r.nextInt(30000));
            String got = KorMask.line(head + tag + ": " + t);
            if (got == null) {
                if (dropped++ < 5) System.out.println("WRONG not kept: " + tag + ": " + t);
                continue;
            }
            String body = got.substring(got.indexOf(": ") + 2);
            // 1.0.3 (approval 288): the same text again comes out of the memory: the same, but for names that it has taught meanwhile
            String more = KorMask.line(head + tag + ": " + t), twice = KorMask.line(head + tag + ": " + t);
            if (more == null || !more.equals(twice)) {
                if (changed++ < 10) System.out.println("WRONG not the same twice: " + more + " / " + twice);
                continue;
            }
            body += "\n" + more.substring(more.indexOf(": ") + 2);
            for (String x : secret) {
                met2++;
                // one letter: as a word of its own, others have it in them
                if (x.length() == 1 ? !java.util.regex.Pattern.compile("(?<!\\w)" + x + "(?!\\w)").matcher(body).find() : !body.contains(x)) continue;
                if (through++ < 20) System.out.println("WRONG " + KIND[k] + ": \"" + x + "\" came through: " + t + " -> " + body);
                kinds.merge(KIND[k], 1, Integer::sum);
            }
            if (clean && !got.equals(head + tag + ": " + t) && changed++ < 10) System.out.println("WRONG changed: " + t + " -> " + body);
        }
        System.out.println((through + changed + dropped == 0 ? "ok" : "WRONG") + " mask, seed " + a[1] + ": " + n + " lines, " + met2 + " made-up items, came through " + through + " " + (kinds.isEmpty() ? "" : kinds)
                + ", lines without any changed " + changed + ", not kept " + dropped);
        System.exit(through + changed + dropped == 0 ? 0 : 1);
    }
}
