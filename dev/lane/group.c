/* Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md.
 *
 * One lane of CarPlay's lane message (iAP2 0x5204, LaneGuidanceInformation), for the car's libiap2session.so.
 *
 * Adapted from HMG Phone Projection TBT (ch0iiih, AGPL-3.0, 1.0.12 7364f62, native/iap2/lane-notify-check.c, lane_append_group).
 * Changed 2026-12-26 for Korea TBT: no log and no second check of the whole message; a lane never takes more room than the car's
 * own length count gave it, so it cannot push out a later one; the lane's length is written as the car's library writes it (with
 * its own 8 bytes); a lane without any field is left out, so that those after it move up by one (never
 * seen in a record); one whose fields cannot be read keeps its place; status and highlight go first.
 *
 * The library parses 0x5204 itself (iAP2ControlLaneGuidanceInformation). For each lane it writes the item header {2, 13, 1} and calls
 * iAP2ControlLaneInformationGroup, which in the car is empty ("return 0"), so the app would read the next bytes as the lane. bin/lp-lane
 * sends that call here. The form of the packet is what the library's iAP2SessionPacketParseParamListNew and iAP2SessionPacketSetNotifyData write
 * for the messages that work: {u32 length, u32 items}, then for each item {u8 id, u8 type, u32 count, values}, all little-endian.
 *
 * Built by build.py into group.h: one function, no data, no calls, so it runs from wherever it is put.
 */
typedef unsigned char u8;
typedef unsigned int u32;

struct packet {
    u32 one, room, used; /* room and used count from bytes */
    u8 *bytes;           /* {u32 length, u32 items, item...} */
};

enum { POSITION, STATUS, ANGLES, ROUTE, KNOWN }; /* the lane's fields, as in the library's iAP2LaneInformationGroupList */
enum { MOST = 8 };                              /* values kept of one field */

static inline __attribute__((always_inline)) u32 le(const u8 *p) { return p[0] | p[1] << 8 | p[2] << 16 | (u32)p[3] << 24; }
static inline __attribute__((always_inline)) void set(u8 *p, u32 v) {
    p[0] = (u8)v;
    p[1] = (u8)(v >> 8);
    p[2] = (u8)(v >> 16);
    p[3] = (u8)(v >> 24);
}

__attribute__((section(".text.lane"))) int lane_group(void *session, struct packet *p, int none, const u8 *wire, int length) {
    int value[KNOWN][MOST];
    u32 count[KNOWN], room = 8, items = 0, i, k;
    u8 *head, *group, *out;

    (void)session;
    (void)none;
    if (!p || !p->bytes || p->used < 14 || p->used > p->room) return 0;
    group = p->bytes + p->used;
    head = group - 6;
    if (head[0] != 2 || head[1] != 13 || le(head + 2) != 1) return 0; /* no room even for the header: nothing was written */
    for (i = 0; i < KNOWN; i++) count[i] = 0;

    while (wire && length >= 4) {
        int size = wire[0] << 8 | wire[1], id = wire[2] << 8 | wire[3];
        if (size < 4 || size > length) break;
        if (id < KNOWN) {
            room += 10; /* what the library's own count allows for the field: header and one value */
            if (id == STATUS) {
                if (size > 4) value[id][0] = wire[4], count[id] = 1;
            } else {
                /* angles are signed; an app may send several in one field or repeat the field */
                for (k = 4; (int)k + 1 < size && count[id] < MOST; k += 2) {
                    int v = wire[k] << 8 | wire[k + 1];
                    value[id][count[id]++] = v >= 0x8000 && id != POSITION ? v - 0x10000 : v;
                }
            }
        }
        wire += size;
        length -= size;
    }

    if (room > p->room - p->used) room = p->room - p->used;
    if (room < 18) { /* a lane without fields: take its header back */
        set(p->bytes + 4, le(p->bytes + 4) - 1);
        p->used -= 6;
        return 0;
    }
    if (!(count[POSITION] | count[STATUS] | count[ANGLES] | count[ROUTE])) value[STATUS][0] = 0, count[STATUS] = 1;

    out = group + 8;
    room -= 8;
    for (i = 0; i < KNOWN; i++) {
        /* status, route, angles, position: the display can do without the last ones */
        u32 id = i == 0 ? STATUS : i == 1 ? ROUTE : i == 2 ? ANGLES : POSITION, n = count[id];
        if (room < 10 || !n) continue;
        if (n > (room - 6) / 4) n = (room - 6) / 4;
        out[0] = (u8)id;
        out[1] = id == STATUS ? 8 : 5;
        set(out + 2, n);
        out += 6;
        for (k = 0; k < n; k++, out += 4) set(out, (u32)value[id][k]);
        room -= 6 + 4 * n;
        items++;
    }
    set(group, (u32)(out - group));
    set(group + 4, items);
    p->used = (u32)(out - p->bytes);
    return 0;
}
