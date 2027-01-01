import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.Comparator;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
 * Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written for this package, 2026-12-26 (approval 136).
 */

/**
 * The system log of svc/syslog.sh: the lines of the programs that matter for a phone's link and its directions, of the others only their crashes,
 * and in all of them what could tell a person, a phone or a place masked before anything is written. Before it starts it masks made-up lines
 * of its own; when one comes through (another Java in the car, say) nothing is written at all.
 *
 *   KorMask check <folder>       0 fine, 3 the masking does not work here, 4 less than 200 MB left in the folder
 *   KorMask run <file> <mark>    reads the log until it is stopped and adds it to the file; mark is among logcat's arguments, to find it by
 */
public final class KorMask {
    static final long ROOM = Long.getLong("k7.room", 200L << 20).longValue();
    private static final int LONGEST = 4000;
    static final String GONE = "***";

    /** whose lines are kept: the whole tag, or its beginning where it ends with * */
    private static final String[] TAGS = {"CarPlay_*", "TccCarPlay*", "CarPlayService*", "DiPO*", "Dipo*", "Iap2*", "iAP2*", "NavigationCluster*", "Cluster*",
            "BTCM*", "PhoneProjection*", "AAProjection*", "ActivityManager", "AndroidRuntime", "dalvikvm", "Wifi*", "hostapd*", "HMG-API*", "EPP*", "NEMESIS*"};
    /** a crash of any program */
    private static final String[] CRASH = {"AndroidRuntime", "DEBUG", "libc"};

    static boolean kept(String level, String tag) {
        for (String t : TAGS) if (t.endsWith("*") ? tag.startsWith(t.substring(0, t.length() - 1)) : tag.equals(t)) return true;
        for (String t : CRASH) if (tag.equals(t)) return tag.equals("DEBUG") || level.equals("E") || level.equals("F");
        return false;
    }

    /** "12-26 18:00:00.123  1234  1250 I Tag     : text" */
    private static final Pattern LINE = Pattern.compile("^(\\d\\d-\\d\\d \\d\\d:\\d\\d:\\d\\d\\.\\d+ +\\d+ +\\d+ ([VDIWEFA]) )(.*?) *: ?(.*)$");

    /** false: surely a line that is not kept, by its program's name alone. A line not as logcat writes it goes to the pattern */
    private static boolean maybe(String l) {
        int i = 0, n = l.length();
        for (int part = 0; part < 4; part++) { // date, time, process, thread
            while (i < n && l.charAt(i) != ' ') i++;
            while (i < n && l.charAt(i) == ' ') i++;
        }
        if (i + 2 >= n || l.charAt(i + 1) != ' ') return true;
        for (i += 2; i < n && l.charAt(i) == ' ';) i++;
        for (String t : TAGS) if (l.startsWith(t.endsWith("*") ? t.substring(0, t.length() - 1) : t, i)) return true;
        for (String t : CRASH) if (l.startsWith(t, i)) return true;
        return false;
    }

    /** what masking made of a text before: the stock apps write the same ones again and again. Only those that taught no name, and none from before a new name */
    private static final int KNOWN = 512;
    private static final java.util.LinkedHashMap<String, String> DONE = new java.util.LinkedHashMap<String, String>(1024, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<String, String> e) {
            return size() > KNOWN;
        }
    };
    private static int doneNames = -1;

    private static String masked(String s) {
        if (NAMES.size() != doneNames) {
            DONE.clear();
            doneNames = NAMES.size();
        }
        String d = DONE.get(s);
        if (d != null) return d;
        d = mask(s);
        if (NAMES.size() == doneNames) DONE.put(s, d);
        return d;
    }

    /** the line as it is written, null when it is not kept */
    static String line(String l) {
        if (l.length() > LONGEST) l = l.substring(0, LONGEST);
        if (!maybe(l)) return null;
        Matcher m = LINE.matcher(l);
        if (!m.find()) return null;
        String tag = m.group(3).trim();
        if (tag.equals("EPP-MAP") && ENGINE.matcher(m.group(4)).matches()) return m.group(1) + tag + ": " + m.group(4);
        if (tag.startsWith("CarPlay_") && MAP_APP.matcher(m.group(4)).matches()) return m.group(1) + tag + ": " + m.group(4).trim();
        return kept(m.group(2), tag) ? m.group(1) + masked(tag) + ": " + masked(m.group(4)) : null;
    }

    /** 0.1.0 (approval 183): epp/MapRead's line of a map engine it does not know: the file's SHA-256 is the same in every car with that engine */
    private static final Pattern ENGINE = Pattern.compile("stopped: other map engine [0-9a-f]{64}");

    /** 1.0.0 (approval 276): which map app the phone's guidance comes from, only when it is one of these and nothing else stands there; any other name is masked */
    private static final Pattern MAP_APP = Pattern.compile("(?i)\\[ \\w{1,3} \\] onRouteGuidanceUpdate => mSourceName "
            + "(?:\ub124\uc774\ubc84 ?\uc9c0\ub3c4|naver ?map|tmap|t map|\ud2f0\ub9f5|t ?\ub9f5|\uce74\uce74\uc624 ?\ub0b4\ube44|kakao ?navi|(?:\uc560\ud50c |apple )?(?:\uc9c0\ub3c4|maps)) *");

    private static final String HEX = "[0-9A-Fa-f]";
    /** a package, class or file name is no person's */
    private static final Pattern CODE = Pattern.compile("[A-Za-z_][\\w$]*(?:[./][\\w$-]+)+|[a-z]{1,8}|null|true|false|-?\\d{1,4}|");
    /** what a value is called: the rest of the line is masked */
    private static final Pattern REST = Pattern.compile("(?i)((?:link ?_?key|pass ?_?key|pin ?_?code|password|passphrase|\\bpsk|\\w*road ?_?name|\\w*destination ?_?(?:name|address)|"
            + "\\w*crossroad ?_?name|\\w*instruction ?_?text|\\w*maneuver ?_?description|\\w*message ?_?body)\\s*(?:=>|[:=])?\\s*"
            + "|\\w*(?:street|title|artist|album|genre|composer|contact|caller)\\w*\\s*(?:=>|[:=])\\s*"
            // 0.3.4 (approval 233): the stock app also writes "onMediaReceiveTitle() Some Song" and "Title is Some Song"
            + "|\\w*(?:title|artist|album|genre|composer)\\w*(?:\\(\\)\\s*(?:=>|[:=])?\\s*|\\s+is\\s+))\\S.*$");
    /** the same, up to the next comma or bracket */
    private static final Pattern VALUE = Pattern.compile("(?i)(\\b\\w*(?:name|ssid|serial(?: ?number)?|imei|imsi|iccid|msisdn|phone ?number|\\bnumber|account|address|addr|udid|uuid|identifier|deviceid|\\bdat|\\btel|\\burl|\\buri)"
            + "\\s*(?:=>|[:=])\\s*)([^,;\\[\\]{}()]+)");
    private static final Pattern QUOTED = Pattern.compile("\"([^\"]*)\"");
    private static final Pattern[] PLAIN = {
        Pattern.compile("(?:https?|tel|sms|smsto|mailto|geo|content)://?\\S*|\\b(?:tel|sms|smsto|mailto|geo):\\S+"),
        Pattern.compile("[\\w.+-]+@[\\w-]+\\.[A-Za-z]{2,}\\S*"),
        // hardware addresses, with any mark between or none; IPv6 addresses are made from them
        Pattern.compile("\\b" + HEX + "{2}(?:[:_-]" + HEX + "{2}){5,}\\b"),
        Pattern.compile("(?i)\\b" + HEX + "{0,4}(?::" + HEX + "{0,4}){4,7}\\b"),
        // bytes one by one: names travel so as well
        Pattern.compile("\\b(?:0x)?" + HEX + "{2}(?:[ ,]+(?:0x)?" + HEX + "{2}){7,}\\b"),
        Pattern.compile("\\b" + HEX + "{8}-" + HEX + "{4}-" + HEX + "{4}-" + HEX + "{4}-" + HEX + "{12}\\b|\\b" + HEX + "{8}-" + HEX + "{16}\\b"),
        Pattern.compile("\\b" + HEX + "{12,}\\b"),
        // 0.4.0 (approval 234): "0x" before it, as the stock writes the phone's address; without the zeros it begins with it is shorter
        Pattern.compile("\\b0[xX]" + HEX + "{9,}\\b"),
        // serial numbers: capitals and digits together
        Pattern.compile("\\b(?=[A-Z0-9]*[0-9])(?=[A-Z0-9]*[A-Z])[A-Z0-9]{8,}\\b"),
        // "Somebody's iPhone"
        Pattern.compile("[^\\s,;:=\\[\\]{}()]+['\u2019]s(?: +\\w+){1,3}"),
        // places
        Pattern.compile("-?\\d{1,3}\\.\\d{4,}(?:[Ee]-?\\d+)?"),
        // telephone numbers, and any long number: places in whole numbers, IMEI
        Pattern.compile("\\+?\\d{1,3}[ -]?\\(?\\d{2,4}\\)?[ -]\\d{3,4}[ -]\\d{4}\\b|\\b0\\d{1,2}[ -]\\d{3,4}[ -]\\d{4}\\b"),
        Pattern.compile("(?<![\\w.])[+-]?\\d{7,}(?!\\w)"),
        Pattern.compile("(?:\\\\u" + HEX + "{4})+"),
        // Hangul and whatever else is not ASCII, with the words and numbers between
        Pattern.compile("[^\\x00-\\x7F](?:[^,;:=\\[\\]{}()\"|]*[^\\x00-\\x7F])?\\d*"),
    };

    /** names met on the way (the phone's, a network's), masked wherever they come again; the longest first, so that one in another does not break it up */
    private static final Set<String> NAMES = new TreeSet<String>(new Comparator<String>() {
        @Override
        public int compare(String a, String b) {
            return a.length() != b.length() ? b.length() - a.length() : a.compareTo(b);
        }
    });
    private static final Pattern WHOSE = Pattern.compile("(?i)\\b\\w*(?:device|phone|friendly|remote|local|bt|host|user|accessory) ?_?name\\s*(?:=>|[:=])\\s*$|\\bssid\\s*(?:=>|[:=])\\s*$");

    private static final Pattern NAMED = Pattern.compile("(?i)name\\s*(?:=>|[:=])\\s*$");

    /** a person's item without a name in it (0.0.2, approval 153: anything else in one is masked, also "minsu" or "kim.phone", which look like code) */
    private static final Pattern NO_NAME = Pattern.compile("(?i)null|true|false|\\**");
    /** names that say nothing of a person and stand in many other lines: masked in their place, not looked for elsewhere */
    private static final Pattern COMMON = Pattern.compile("(?i)[*x?.\\d-]+|iphone|ipad|unknown|none|kia|hyundai|genesis|carplay|bluetooth|android|localhost|default|"
            + "wlan\\d*|phone|device|user|root|system|null|true|false");

    static void name(String n) {
        n = n.trim();
        if (n.startsWith("\"") && n.endsWith("\"") && n.length() > 1) n = n.substring(1, n.length() - 1);
        // 0.3.0 (approval 210): two letters are a name too, and a name of an XML file has its marks written out
        String plain = n.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&#39;", "'").replace("&amp;", "&");
        if (!plain.equals(n)) name(plain);
        // 0.3.1 (approval 224): and so is a single letter, "x" as well; a single mark or digit is not
        boolean letter = n.length() == 1 && Character.isLetter(n.charAt(0));
        if (!letter && (n.length() < 2 || n.length() > 64 || n.contains(GONE) || COMMON.matcher(n).matches()) || NAMES.size() >= 128) return;
        NAMES.add(n);
    }

    /** a name wherever it stands; a short one, or one that could be a word of a program's, only by itself, not as a part of another word */
    private static String without(String s, String n) {
        if (!s.contains(n)) return s;
        return n.length() < 3 || CODE.matcher(n).matches()
                ? s.replaceAll("(?<![\\w.])" + Pattern.quote(n) + "(?!\\w|\\.\\w)", Matcher.quoteReplacement(GONE)) : s.replace(n, GONE);
    }

    /** after a comma: another value of the line, not more of the name before it */
    private static final Pattern FIELD = Pattern.compile("\\s*(?:[A-Za-z_][\\w. ]*(?:=>|[:=])|[a-z]+ \\w*\\d\\w*\\s*(?:[,;)\\]}]|$)).*");

    /**
     * 0.3.2 (approval 227): without a comma another value of the line looks like more of the name ("minsu state 2", "minsu state=2"). The words before
     * it are learnt as well as the whole, which may be the name after all
     */
    private static final Pattern MORE = Pattern.compile("^(.*?\\S)\\s+(?:[A-Za-z_]\\w* ?(?:=>|[:=])|[a-z]+ -?\\w*\\d\\w*(?:\\s|$))");

    private static void names(String n) {
        Matcher m = MORE.matcher(n);
        if (m.find()) name(m.group(1));
        name(n);
    }

    /** 0.3.0 (approval 210): the end of a name that begins at from: past commas and brackets that are its own ("iPhone (Minsu)", "Kim, Minsu") */
    private static int nameEnd(String s, int from) {
        int outer = 0, inner = 0;
        for (int i = 0; i < from; i++) {
            char c = s.charAt(i);
            if (c == '(' || c == '[' || c == '{') outer++;
            else if (outer > 0 && (c == ')' || c == ']' || c == '}')) outer--;
        }
        int i = from;
        if (i < s.length() && s.charAt(i) == '"' && s.indexOf('"', i + 1) > 0) i = s.indexOf('"', i + 1);
        for (; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(' || c == '[' || c == '{') inner++;
            else if (c == ')' || c == ']' || c == '}') {
                if (inner > 0) inner--;
                else if (outer > 0) return i;
            } else if ((c == ',' || c == ';') && inner == 0 && FIELD.matcher(s.substring(i + 1)).matches()) return i;
        }
        return i;
    }

    /**
     * REST masks from a value's name to the end of the line. 0.1.0 (approval 182): the name may be a piece of a link or a mail address ("psk..."
     * as its host), and what stands before it there is a person's as well: then all of the link or address goes, not only what comes after
     */
    private static String rest(String s) {
        Matcher m = REST.matcher(s);
        if (!m.find()) return s;
        int from = m.start();
        String key = m.group(1);
        for (int i = 0; i < 2; i++) // links and mail addresses
            for (Matcher w = PLAIN[i].matcher(s); w.find() && w.start() < m.start();)
                if (w.end() > m.start() && w.start() < from) {
                    from = w.start();
                    key = "";
                }
        return s.substring(0, from) + key + GONE;
    }

    /** 0.3.4 (approval 232): the phone's name in the network, made of its own with "-" for blanks: "Minsu-iPhone.local." */
    private static final Pattern HOST = Pattern.compile("(?i)([^\\s,;:=\\[\\]{}()\"/]+)\\.local(?!\\.?\\w)");
    /** 0.3.4 (approval 232): the stock Bluetooth program's own shortening, the first four letters of the name: "(Mins****, " */
    private static final Pattern SHORT = Pattern.compile("\\([^*]{1,8}\\*{3,}");

    static String mask(String s) {
        s = SHORT.matcher(s).replaceAll(Matcher.quoteReplacement("(" + GONE));
        Matcher h = HOST.matcher(s);
        StringBuffer host = new StringBuffer();
        while (h.find()) {
            name(h.group(1));
            h.appendReplacement(host, Matcher.quoteReplacement(GONE + ".local"));
        }
        s = h.appendTail(host).toString();
        // 0.3.0 (approval 210): the names known already first, as long as they are whole
        for (String n : NAMES) s = without(s, n);
        Matcher m = VALUE.matcher(s);
        StringBuffer b = new StringBuffer();
        int at = 0;
        while (m.find(at)) {
            String v = m.group(2).trim();
            boolean whose = WHOSE.matcher(m.group(1)).find(), code = (whose ? NO_NAME : CODE).matcher(v).matches();
            int end = m.end();
            if (!code && (whose || NAMED.matcher(m.group(1)).find())) end = Math.max(end, nameEnd(s, m.start(2)));
            if (!code && whose) names(s.substring(m.start(2), end));
            b.append(s, at, m.start()).append(code ? m.group() : m.group(1) + GONE);
            at = end;
        }
        s = b.append(s, at, s.length()).toString();
        s = rest(s);
        m = QUOTED.matcher(s);
        b = new StringBuffer();
        while (m.find()) m.appendReplacement(b, Matcher.quoteReplacement(CODE.matcher(m.group(1)).matches() ? m.group() : "\"" + GONE + "\""));
        s = m.appendTail(b).toString();
        for (String n : NAMES) s = without(s, n);
        for (Pattern p : PLAIN) s = p.matcher(s).replaceAll(Matcher.quoteReplacement(GONE));
        return s;
    }

    /** made-up lines: {the line, what must not come through, what must} */
    private static final String[][] TEST = {
        {"I TccCarPlay: connected 0A:1B:2C:3D:4E:5F name=Hong's iPhone", "0A:1B|4E:5F|Hong|iPhone", "connected"},
        {"D TccCarPlay: peer 0a1b2c3d4e5f id 00001234-000A1B2C3D4E5F60", "0a1b2c3d4e5f|000A1B2C", "peer"},
        // 0.4.0 (approval 234): the same with "0x"; 32-bit values stay
        {"I TccCarPlay: session started: C=0x1a2b3c4d D=0x0A1B2C3D4E5F E=0xb2C3D4E5F7", "0A1B|4E5F|C3D4", "session started: C=0x1a2b3c4d D=*** E=***"},
        {"D BTCMService: linkKey: 00112233445566778899aabbccddeeff ok", "0011|ddeeff| ok", "linkKey"},
        {"I EPP-MAP: track 37.123456 127.654321 h 90 kmh 42", "37.12|127.65", "h 90 kmh 42"},
        {"I CarPlay_: [ u ] onRouteGuidanceUpdate => mCurrentRoadName \uac00\ub098\ub85c 12", "\uac00|\ub098|12", "mCurrentRoadName"},
        // 1.0.0 (approval 276): the map apps' own names alone
        {"I CarPlay_: [ u ] onRouteGuidanceUpdate => mSourceName \ub124\uc774\ubc84\uc9c0\ub3c4", GONE, "mSourceName \ub124\uc774\ubc84\uc9c0\ub3c4"},
        {"I CarPlay_: [ u ] onRouteGuidanceUpdate => mSourceName \ubbfc\uc218 \uc9c0\ub3c4", "\ubbfc\uc218|\uc9c0\ub3c4", "mSourceName"},
        {"I EPP-STOCK: name \"Sample-daero 5\"", "Sample|5\"", "name"},
        {"W Iap2Service: call from 010-1234-5678 or +82 10 1234 5678 or 01012345678", "1234|5678", "call from"},
        {"D Wifi: ssid: MyHomeNet, psk=secret99 channel 36", "MyHome|secret99|36", "ssid"},
        {"D Wifi: joined MyHomeNet again", "MyHome", "joined *** again"},
        {"D BTCMService: deviceName=minsu state 2", "minsu", "deviceName"},
        // 0.3.1 (approval 225): "minsu" stands first in its line; until 0.3.0 it was looked for with a space before it, which no line has there
        {"D BTCMService: deviceName=minsu, state 2", "minsu", "deviceName=***, state 2"},
        {"D BTCMService: minsu connected, com.minsu.app stays", "minsu connected", "*** connected, com.minsu.app stays"},
        // 0.3.2 (approval 227): the same after a value without a comma
        {"D BTCMService: friendlyName=jisoo state 2", "jisoo", "friendlyName=***"},
        {"D BTCMService: jisoo in state 2, com.jisoo.app stays", "jisoo in", "*** in state 2, com.jisoo.app stays"},
        {"D BTCMService: remote_name=Han Areum rssi=-50", "Han|Areum", "remote_name=***"},
        {"D BTCMService: linked Han Areum now", "Han|Areum", "linked *** now"},
        {"D Wifi: ssid: myhome, hidden=false", "myhome", "hidden=false"},
        {"D BTCMService: remote_name = kim.phone, class 5a", "kim|phone", "class 5a"},
        {"D BTCMService: friendlyName: null, name=audio", GONE, "friendlyName: null, name=audio"},
        // 0.3.0 (approval 210): a name with brackets, a comma, "&" or of two letters, in its own place and again
        {"D BTCMService: deviceName=iPhone (Sujin) state 2", "Sujin|iPhone", "deviceName=***"},
        {"D BTCMService: friendlyName=Kim, Sujin, class 5a", "Kim|Sujin", "friendlyName=***, class 5a"},
        {"D BTCMService: [deviceName=Phone[Jiho]] state=2", "Jiho|Phone", "[deviceName=***] state=2"},
        {"D BTCMService: remote_name=Tom &amp; Jane", "Tom|Jane", "remote_name=***"},
        {"D BTCMService: linked Tom & Jane now", "Tom|Jane", "linked *** now"},
        {"D BTCMService: friendlyName=QX, state 2", "QX", "friendlyName=***, state 2"},
        {"D BTCMService: linked QX now, com.b.QXtra stays", "QX now", "linked *** now, com.b.QXtra stays"},
        // 0.3.1 (approval 224): a name of one letter, only by itself
        {"D BTCMService: friendlyName=J, state 2", "J", "friendlyName=***, state 2"},
        {"D BTCMService: linked J now, com.b.J and Jx stay", "J now", "linked *** now, com.b.J and Jx stay"},
        // 0.3.4 (approval 232): the name in the network, then again; the stock's own shortening
        {"I TccCarPlay: resolved to: Sora-iPhone-7.local. port: 50175", "Sora|iPhone", "resolved to: ***.local. port: 50175"},
        {"I TccCarPlay: connecting to Jiwoos-Phone.local.%10 on port 50175", "Jiwoo|Phone", "connecting to ***.local.%10 on port 50175"},
        {"I TccCarPlay: linked Sora-iPhone-7 now, com.a.local.B stays", "Sora|iPhone", "linked *** now, com.a.local.B stays"},
        {"D BTCMStateMachine: disconnection to (Sora****, 0A:1B:2C:**:**:**;) Only Audio", "Sora", "disconnection to (***, "},
        {"D BTCMStateMachine: disconnection to (Bo R****, 0A:1B:2C:**:**:**;) Only Call", "Bo|R*", "disconnection to (***, "},
        // 0.3.4 (approval 233): a song without ":" or "="
        {"D CarPlay_: [ DipoService ] onMediaReceiveTitle() Paper Boats SourceType", "Paper|Boats", "onMediaReceiveTitle() ***"},
        {"D CarPlay_: [ DipoService ] onMediaReceiveArtist() The Lanterns", "The|Lanterns", "onMediaReceiveArtist() ***"},
        {"I CarPlay_: [ s ] =====*** analyze Media String  : Title is Paper Boats", "Paper|Boats", "Title is ***"},
        {"I CarPlay_: [ s ] =====*** analyze Media String  : Composer is Ann Lee", "Ann|Lee", "Composer is ***"},
        {"I Iap2Service: serial F2LXK1ABCD12 imei 351234567890123", "F2LX|3512", "serial"},
        {"I ActivityManager: START u0 {act=android.intent.action.VIEW dat=tel:01012345678 cmp=com.a.b/.C}", "0101|tel:", "act=android.intent.action.VIEW"},
        {"I Iap2Service: mail minsu.kim@pskhome.com sent", "minsu|kim|home", "mail ***"},
        {"I EPP-MAP: stopped: other map engine 00112233445566778899aabbccddeeff00112233445566778899aabbccddeeff", GONE,
                "stopped: other map engine 00112233445566778899aabbccddeeff00112233445566778899aabbccddeeff"},
        {"I EPP-TBT: turn 13 type 2 side 0 junction 0 exit 0 state 1 -> 70 / 13 streets 9 dir 24 bar 90 remain 300", GONE, "turn 13 type 2 side 0 junction 0 exit 0 state 1 -> 70 / 13 streets 9 dir 24 bar 90 remain 300"},
        {"E AndroidRuntime: \tat com.a.b.C$D.run(C.java:123)", GONE, "at com.a.b.C$D.run(C.java:123)"},
    };

    static boolean works() {
        try {
            for (String[] t : TEST) {
                String l = line("12-26 18:00:00.123  1234  1250 " + t[0]);
                if (l == null || !l.startsWith("12-26 18:00:00.123  1234  1250 ") || !l.contains(t[2])) return false;
                l = l.substring(l.indexOf(": ") + 2);
                for (String bad : t[1].split("\\|")) if (l.contains(bad)) return false;
            }
            return line("12-26 18:00:00.123  1234  1250 I ContactsProvider: x") == null && line("--------- beginning of /dev/log/main") == null;
        } catch (Throwable e) {
            return false;
        } finally {
            NAMES.clear();
            DONE.clear();
        }
    }

    /** the names that this car knows already: the phones it is paired with, its own networks. Only for masking; none is written anywhere */
    private static void known() {
        Pattern p = Pattern.compile("Tag=\"(?:Name|Alias|name)\"[^>]*>([^<]+)<|^\\s*(?:Name|Alias|ssid|SSID)\\s*=\\s*(.+)$");
        for (String f : new String[] {"/data/misc/bluedroid/bt_config.xml", "/data/misc/bluedroid/bt_config.conf", "/data/misc/wifi/hostapd.conf",
                "/data/misc/wifi/wpa_supplicant.conf"}) {
            try {
                BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
                try {
                    for (String l; (l = r.readLine()) != null;)
                        for (Matcher m = p.matcher(l); m.find();) name(m.group(1) != null ? m.group(1) : m.group(2));
                } finally {
                    r.close();
                }
            } catch (IOException e) {
                // not in this car
            }
        }
    }

    public static void main(String[] a) throws Exception {
        // 0.4.1 (approval 257): the room alone, for the drive record (svc/record.sh), whether the masking works or not
        if (a.length == 2 && a[0].equals("room")) System.exit(new File(a[1]).getUsableSpace() < ROOM ? 4 : 0);
        // 1.2.1 (approval 369): whether the packed file is the whole log (svc/syslog.sh's pack(): the car's cmp and gzip -t can't tell)
        if (a.length == 3 && a[0].equals("same")) System.exit(same(new File(a[1]), new File(a[2])) ? 0 : 1);
        if (!works()) System.exit(3);
        if (a.length == 2 && a[0].equals("check")) System.exit(new File(a[1]).getUsableSpace() < ROOM ? 4 : 0);
        if (a.length != 3 || !a[0].equals("run")) System.exit(1);
        known();
        head(new File(a[1]), System.getenv("K7_HEAD"));
        Process p = new ProcessBuilder("logcat", "-v", "threadtime", "-b", "main", "-b", "system", "*:V", a[2] + ":S").redirectErrorStream(true).start();
        p.getOutputStream().close();
        try {
            copy(p.getInputStream(), new File(a[1]));
        } finally {
            p.destroy();
        }
        System.exit(0);
    }

    /** 0.1.0 (approval 183): the first line of a new file, as it is: the unit's product and firmware (svc/syslog.sh), which tell the kind of car only */
    static void head(File to, String l) throws IOException {
        if (l == null || to.length() > 0) return;
        BufferedWriter w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(to, true), "UTF-8"));
        try {
            w.write(l + "\n");
        } finally {
            w.close();
        }
    }

    static boolean same(File gz, File log) {
        InputStream p = null;
        java.io.DataInputStream q = null;
        try {
            p = new java.util.zip.GZIPInputStream(new java.io.FileInputStream(gz), 65536);
            q = new java.io.DataInputStream(new java.io.FileInputStream(log));
            byte[] x = new byte[65536], y = new byte[65536];
            for (int n; (n = p.read(x)) >= 0;) {
                q.readFully(y, 0, n);
                for (int i = 0; i < n; i++) if (x[i] != y[i]) return false;
            }
            return q.read() < 0;
        } catch (IOException e) {
            return false;
        } finally {
            try {
                if (p != null) p.close();
                if (q != null) q.close();
            } catch (IOException e) {
                // read only
            }
        }
    }

    static void copy(InputStream in, File to) throws IOException {
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        BufferedWriter w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(to, true), "UTF-8"));
        try {
            for (String l; (l = r.readLine()) != null;) {
                String m = line(l);
                if (m != null) {
                    w.write(m);
                    w.write('\n');
                }
                // written out as soon as there is nothing more to read
                if (!r.ready()) w.flush();
            }
        } finally {
            w.close();
        }
    }
}
