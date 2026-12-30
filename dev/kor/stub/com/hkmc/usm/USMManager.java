package com.hkmc.usm;

import android.content.Context;

/** Only the signatures that epp/KorTbt calls; the car has its own. */
public class USMManager {
    public USMManager(Context context) {}

    /** for the tests: what the car answers, and how often it was asked */
    public static int unit, asked;

    public int getDistanceSpeedUnit() {
        asked++;
        return unit;
    }
}
