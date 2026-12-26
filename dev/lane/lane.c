/* Korea TBT. AGPL-3.0, see LICENSE and NOTICE.md. Written 2026-12-26 for Korea TBT.
 *
 * LivePatch exec tool: CarPlay's lanes reach the apps.
 *
 *   lp-lane <in> <out>    0 written, 10 left as it is (another car's library or patched already: the reason is printed and the
 *                         rest of the package still installs), 1 a file error
 *
 * The car's libiap2session.so has a handler for the phone's lane message, but two mistakes keep it from working:
 *   - its table of handlers (iAP2CtlHandleMsgFuncList) has LaneGuidanceInformation under 0x5202, the number of
 *     RouteGuidanceManeuverUpdate one line above. The library's list of messages it tells the phone about (iAP2CtlRouteGuidanceMsgs)
 *     has 0x5200 to 0x5204, and 0x5204 is the only one that arrives and has no handler.
 *   - iAP2ControlLaneInformationGroup, called for each lane, is empty.
 * This changes the number, sends that function to dev/lane/group.c, and puts the code in the unused bytes between the end of the
 * library's code segment and the next one (zeros, in the same page of the file), which the segment is made to cover.
 * That these two places need mending is known from HMG Phone Projection TBT (ch0iiih, AGPL-3.0, src/LaneDispatchPatch.java), whose module
 * does it in memory; both were checked again in the K7's own file. None of its code is here.
 *
 * Only a file whose SHA-256 is known is changed. Offsets are of the file; for the code they are the addresses as well.
 */
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "group.h"

static const struct car {
    const char *sha, *name;
    uint32_t id, stub, segment, end, next; /* the number, the empty function, the code's program header, its end, the next one */
} CARS[] = {
    {"910d59d4c1e892f0955e6033bbb45f6caf1ea24aa404d2371ef4178d5c1617e2", "K7 V039 260902", 0x30c80, 0x22cd0, 0x74, 0x2e334, 0x2ecb8},
};

static uint32_t ror(uint32_t v, int n) { return v >> n | v << (32 - n); }

static void sha256(const uint8_t *f, uint32_t len, char *hex) {
    static const uint32_t K[64] = {
        0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5, 0xd807aa98, 0x12835b01, 0x243185be,
        0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174, 0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa,
        0x5cb0a9dc, 0x76f988da, 0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967, 0x27b70a85,
        0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85, 0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3,
        0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070, 0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f,
        0x682e6ff3, 0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
    };
    uint32_t h[8] = {0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a, 0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19};
    uint32_t w[64], v[8], at, i, a, b, end = (len + 8) / 64 * 64 + 64;
    for (at = 0; at < end; at += 64) {
        for (i = 0; i < 64; i++) {
            uint32_t p = at + i, c = p < len ? f[p] : p == len ? 128 : p >= end - 8 ? (uint8_t)((uint64_t)len * 8 >> 8 * (end - 1 - p)) : 0;
            w[i / 4] = w[i / 4] << 8 | c;
        }
        for (i = 16; i < 64; i++)
            w[i] = w[i - 16] + w[i - 7] + (ror(w[i - 15], 7) ^ ror(w[i - 15], 18) ^ w[i - 15] >> 3) +
                   (ror(w[i - 2], 17) ^ ror(w[i - 2], 19) ^ w[i - 2] >> 10);
        memcpy(v, h, sizeof(v));
        for (i = 0; i < 64; i++) {
            a = v[7] + (ror(v[4], 6) ^ ror(v[4], 11) ^ ror(v[4], 25)) + ((v[4] & v[5]) ^ (~v[4] & v[6])) + K[i] + w[i];
            b = (ror(v[0], 2) ^ ror(v[0], 13) ^ ror(v[0], 22)) + ((v[0] & v[1]) ^ (v[0] & v[2]) ^ (v[1] & v[2]));
            memmove(v + 1, v, 7 * sizeof(*v));
            v[4] += a;
            v[0] = a + b;
        }
        for (i = 0; i < 8; i++) h[i] += v[i];
    }
    for (i = 0; i < 8; i++) sprintf(hex + 8 * i, "%08x", (unsigned)h[i]);
}

static __attribute__((noreturn)) void no(const char *why) {
    printf("lp-lane: %s, left as it is\n", why);
    exit(10);
}
static __attribute__((noreturn)) void die(const char *why) {
    printf("lp-lane: %s\n", why);
    exit(1);
}

int main(int argc, char **argv) {
    const struct car *c = 0;
    const uint32_t code = sizeof(GROUP);
    uint8_t *f;
    uint32_t i, off, v[2];
    char sha[65];
    long n;
    FILE *h;

    if (argc != 3) die("usage: lp-lane <in> <out>");
    h = fopen(argv[1], "rb");
    if (!h || fseek(h, 0, SEEK_END) || (n = ftell(h)) < 0 || fseek(h, 0, SEEK_SET)) die("cannot read the file");
    if (n == 0 || n > 16 << 20) no("not the expected library");
    f = malloc((size_t)n);
    if (!f || fread(f, 1, (size_t)n, h) != (size_t)n) die("cannot read the file");
    fclose(h);

    sha256(f, (uint32_t)n, sha);
    for (i = 0; i < sizeof(CARS) / sizeof(*CARS); i++)
        if (!strcmp(sha, CARS[i].sha)) c = &CARS[i];
    if (!c) no("a library this version does not know: CarPlay lanes stay off");

    /* the hash says what these are; checked all the same, a wrong line above must not pass */
    if (memcmp(f + c->id, "\x02\x52\0\0", 4) || memcmp(f + c->id - 24, "\x02\x52\0\0", 4)) no("the table of handlers is not as expected");
    if (memcmp(f + c->stub, "\x00\x20\x70\x47", 4)) no("the lane function is not empty");
    memcpy(v, f + c->segment + 16, 8);
    if (v[0] != c->end || v[1] != c->end || code > c->next - c->end) no("the code segment is not as expected");
    for (i = c->end; i < c->next; i++)
        if (f[i]) no("the bytes after the code are in use");

    f[c->id] = 4;
    off = (c->end - (c->stub + 4)) >> 1; /* b.w, forward: the top bits are 0, so J1 and J2 are 1 */
    if (c->end & 3 || off >> 21) no("the code is too far");
    f[c->stub] = (uint8_t)(off >> 11);
    f[c->stub + 1] = (uint8_t)(0xf0 | (off >> 19 & 3));
    f[c->stub + 2] = (uint8_t)off;
    f[c->stub + 3] = (uint8_t)(0xb8 | (off >> 8 & 7));
    memcpy(f + c->end, GROUP, code);
    v[0] = v[1] = c->end + code;
    memcpy(f + c->segment + 16, v, 8);

    h = fopen(argv[2], "wb");
    if (!h || fwrite(f, 1, (size_t)n, h) != (size_t)n || fclose(h)) {
        remove(argv[2]);
        die("cannot write the output (disk full?)");
    }
    printf("lp-lane: CarPlay lanes on (%s)\n", c->name);
    return 0;
}
