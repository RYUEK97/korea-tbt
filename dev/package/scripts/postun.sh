#!/system/bin/sh
# The switches go; what was chosen (the tbt lines in /data/nemesis/epp/settings) stays, so that it comes back with the package.
for k in tbt tbt_units tbt_offset tbt_map tbt_side tbt_lane_words tbt_lane_ahead tbt_angle tbt_one tbt_record; do rm -f /data/nemesis/epp/switches/$k; done
# the page's optimised copy (app_process makes it)
rm -f /data/dalvik-cache/*k7logs.jar@classes.dex
# The drive records, the system log and the registered phone are deleted when the package is removed, never when it is updated. NEMESIS runs this script from a copy
# named postun-<id>.sh for a removal, and the old version's own from its folder, with the new one in stage/, for an update.
case "$0" in
    */postun-korea.tbt.sh|postun-korea.tbt.sh)
        [ -e /data/nemesis/stage/korea.tbt ] || rm -rf /data/nemesis/tbt-record /data/nemesis/tbt-syslog /data/nemesis/epp/tbt-one /data/nemesis/epp/tbt-one-all ;;
esac
exit 0
