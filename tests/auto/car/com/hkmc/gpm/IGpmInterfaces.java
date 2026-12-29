package com.hkmc.gpm; public interface IGpmInterfaces { int getGpmStatus();
 class Stub implements android.os.IBinder { public String getInterfaceDescriptor() { return "com.hkmc.gpm.IGpmInterfaces"; } public static IGpmInterfaces asInterface(android.os.IBinder b) { return new Proxy(); } }
 class Proxy implements IGpmInterfaces { public int getGpmStatus() { return Integer.parseInt(fake.Car.get("gpm", "0")); } } }
