package com.hkmc.cluster;

/** Only the signatures of the head unit's cluster API that epp/KorTurn calls; the car has its own. */
public class NavigationCluster {
    public static class CrossroadName {
        public String name;
    }

    public void updateTPCrossroadName(CrossroadName name) {}

    public void updateTBTInfo(int type, int sideStreet, float direction, float distance, int distanceError, int combiSideStreet, int unit,
            int bar, int barError) {}

    public void updateTPTurnListNew(byte[] list) {}

    public void updateTBTSubInfo2C(int unit, int tenths, int whole, int unit2, int tenths2, int whole2, int unit3, int tenths3, int whole3) {}

    public void responseNaviAliveStatus(boolean on) {}

    public void updateOperationStatus(int status) {}

    public void updateTBTSubInfo(float distance, int distanceError, int unit, int hours, int minutes, int timeType, int timeFormat, float compass,
            int compassError, int estPoint) {}

    public void updateCluDataNew_14(int display, int direction, int direction1, int lane, int color) {}
}
