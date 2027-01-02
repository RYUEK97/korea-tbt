#!/system/bin/sh
# The switches go; what was chosen (the tbt lines in /data/nemesis/epp/settings) stays, so that it comes back with the package.
for k in tbt tbt_offset tbt_map tbt_osm tbt_lane_words tbt_lane_ahead tbt_angle tbt_auto tbt_one tbt_record; do rm -f /data/nemesis/epp/switches/$k; done
# the page's optimised copy (app_process makes it)
rm -f /data/dalvik-cache/*k7logs.jar@classes.dex
# The drive records, the system log, the map of the forks, the registered phone (approval 366), the note of the phone that has the link and what older versions left of the registered roads are deleted when the package is removed, never when it is updated. NEMESIS runs this script from a copy
# named postun-<id>.sh for a removal, and the old version's own from its folder, with the new one in stage/, for an update.
case "$0" in
    */postun-korea.tbt.sh|postun-korea.tbt.sh)
        [ -e /data/nemesis/stage/korea.tbt ] || rm -rf /data/nemesis/tbt-record /data/nemesis/tbt-syslog /data/nemesis/epp/tbt-one /data/nemesis/epp/tbt-one.new /data/nemesis/epp/tbt-one-all /data/nemesis/epp/tbt-roads /data/nemesis/epp/osm.map \
            /data/data/com.daudio.app.dipo/files/tbt-now /data/data/com.daudio.app.dipo/files/tbt-now.new \
            /data/data/com.mnsoft.navi/files/epp_engine.sum /data/data/com.mnsoft.navi/files/epp_engine.sum.new \
            /data/data/com.mnsoft.navi/files/epp_engine.txt /data/data/com.mnsoft.navi/files/epp_map.state /data/data/com.mnsoft.navi/files/epp_v040.state /data/data/com.mnsoft.navi/app_epp_map ;;
        # the last six are in the car's navigation: the engine file's kept check sum (1.0.99, approval 292), how a car's engine differs, whether the
        # app died in a lookup, that a V040's engine passed its check (1.2.0, approval 357), and the map helper (1.1.0, approval 307)
esac
exit 0
