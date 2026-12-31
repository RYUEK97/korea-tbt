package epp;

/** The two read-only calls into the loaded map engine (dev/map/native/map_jni.c). Loaded by MapRead alone, after its checks. */
final class MapLib {
    private MapLib() {}

    /** {status, parcel, link, direction, over, under, n, ...}: the road the car is on; ranges: the engine's code in memory */
    static native long[] query(long[] ranges);

    /** the roads that meet at the end of a road */
    static native long[] queryGeometry(long[] road);

    /** {status, parcel, link, direction, metres along the road, its length}: the engine's own place of the car */
    static native long[] place();

    /**
     * 1.7.1 (approvals 60, 62), for the record: {status, matched lon, matched lat, raw lon, raw lat, raw speed in 0.1 km/h}, coordinates in
     * 1/360000 degree: the engine's place of the car on its road and the receiver's position with the speed the stock's guidance uses
     */
    static native long[] where();

    /** a road with the stock's guidance codes at its end, going in the given direction (dev/map/native/guide_codes.c) */
    static native long[] road(long parcel, long link, int direction);

    /** {status, road type, class, rank, speed category, lanes, link type} of a road: road type and link type give the distance of the near picture, the others are for the record */
    static native long[] kind(long parcel, long link);

    /** {status, kind, road picture, arrow picture, records}: the stock's enlarged picture of going from the first road to the second */
    static native long[] picture(long parcel, long link, int direction, long toParcel, long toLink);

    /** 1.6.3 test, read only: {status, lanes (-1 none), guide records, of type 1, 2, 3, 4} of going from the first road onto the second at its end */
    static native long[] lanes(long parcel, long link, int direction, long toParcel, long toLink);

    /**
     * 1.8.0 (approval 112), read only: {status, the road's own id, link type, underpass, nation (-1 not known), n, then for each road the engine's
     * CEntityLink::Spawn gives at its end (itself too): parcel, link, id, begins here (1; also the direction to go on along it), may be
     * entered from here, link type, complex, and the node x, y and its next point x, y}
     */
    static native long[] outs(long parcel, long link, int direction);

    /** 1.2.0 (approval 357): {status, 1 the V040 engine f85b0704, 1 its Spawn is where the car's record has it}; looks names up, runs nothing of the engine */
    static native long[] begin(long[] ranges);

    /** 1.2.0 (approval 357): {junctions whose roads came as they must, at a square's edge, not so, how the last was not, how many roads it had, and should} */
    static native long[] checks();

    /** 0.3.0 (approval 219), read only: {status (-50 the road has no name), the engine's language number, then one 16-bit letter each}: a road's name */
    static native long[] name(long parcel, long link);
}
