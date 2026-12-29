package fake; import java.io.*; /** a made-up car: each value is a file in the folder k7.car */
public final class Car {
    public static String get(String n, String std) { try (BufferedReader r = new BufferedReader(new FileReader(new File(System.getProperty("k7.car"), n)))) { String l = r.readLine(); return l == null ? std : l; } catch (IOException e) { return std; } }
    public static boolean is(String n, boolean std) { return get(n, std ? "1" : "0").equals("1"); }
    public static boolean gone(String n) { return get(n, "0").equals("gone"); }
    public static Object context() { return new Impl(); }
    public static class Dipo { public int getDiPOConnectStatus() { return Integer.parseInt(get("dipo", "0")); } }
}
class Impl extends android.content.Context { public Object getSystemService(String n) { return n.equals("activity") ? new android.app.ActivityManager() : n.equals("dipo") ? new Car.Dipo() : null; } }
