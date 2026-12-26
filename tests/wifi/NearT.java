import java.net.InetAddress;
/** K7Logs.near: only addresses of the hotspot's own network are answered */
public class NearT {
    public static void main(String[] a) throws Exception {
        InetAddress car = InetAddress.getByName("192.168.0.1");
        boolean ok = true;
        K7Logs.prefix = 24;
        ok &= K7Logs.near(InetAddress.getByName("192.168.0.57"), car);
        ok &= !K7Logs.near(InetAddress.getByName("192.168.1.57"), car);
        ok &= !K7Logs.near(InetAddress.getByName("10.0.0.2"), car);
        K7Logs.prefix = 16;
        ok &= K7Logs.near(InetAddress.getByName("192.168.1.57"), car);
        ok &= !K7Logs.near(InetAddress.getByName("::1"), car);
        ok &= K7Logs.name("20261222-102507") && K7Logs.name("20261222-102507-1") && !K7Logs.name("../x") && !K7Logs.name("a/b") && !K7Logs.name("") && !K7Logs.name(".got");
        ok &= K7Logs.shown("20261222-102507").equals("12-22 10:25") && K7Logs.shown("20261222-102507-1").equals("12-22 10:25-1") && K7Logs.shown("run").equals("run");
        System.out.println(ok ? "near ok" : "near WRONG");
        System.exit(ok ? 0 : 1);
    }
}
