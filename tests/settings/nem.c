/* 1.8.3 (approval 130): NEMESIS 1.18.0's own native/setting.c on the host, for this package alone (tests/settings/t.sh), as its
 * tests/setting_host_test.c does. The tree is under the folder R (compiled in).
 *   nem setting ...   the command     nem sync      a new version of the package is in: the values file made or taken over
 *   nem begin         the install is over: nothing waits for a restart
 *   nem goes <id> <version>           whether NEMESIS would let that package stand beside this one: "ok" or "conflict" */
#include "native/nemesis.h"
#include <stdarg.h>
#undef NEMESIS_APPS
#undef SETTINGS_DIR
#undef NEMESIS_PATH
#define NEMESIS_APPS R "/apps"
#define SETTINGS_DIR R "/settings"
#define NEMESIS_PATH getenv("PATH")
#define SETTING_SH R "/bin/sh"
#define SETTING_AM R "/am"
#define TELL_SEC 10
#define READ_SEC 5
#define RUN_SEC 60
static int t_boot_token(char *out, size_t cap) { return read_file(R "/boot", out, cap) > 0 ? 0 : -1; }
static int t_framework_up(void) { return 1; }
static int t_log_msg(const char *fmt, ...) {
    va_list ap;
    FILE *f = fopen(R "/log", "a");
    if (!f) return -1;
    va_start(ap, fmt);
    vfprintf(f, fmt, ap);
    va_end(ap);
    fputc('\n', f);
    return fclose(f);
}
static uid_t t_geteuid(void) { return 0; }
#define boot_token t_boot_token
#define framework_up t_framework_up
#define log_msg t_log_msg
#define geteuid t_geteuid
#include "native/setting.c"
#undef log_msg
#define ID "korea.tbt"
int pkg_find(const char *id, pkg_rec *out) { (void)out; return strcmp(id, ID) ? -1 : 0; }
int pkg_app_is(unsigned long uid, const char *id) { (void)uid; (void)id; return 0; }
int queue_running(const char *id) { (void)id; return is_file(R "/busy"); }
void svc_restart_running(const char *id) { (void)id; }
int storage_up(void) { return 0; }
int main(int argc, char **argv) {
    ini_file ini;
    char err[256] = "", spec[64];
    const char *op = argc > 1 ? argv[1] : "", *deps;
    if (!strcmp(op, "setting")) return cmd_setting(argc - 2, argv + 2);
    if (ini_load(&ini, NEMESIS_APPS "/" ID "/NEMESIS.data") != 0) return 1;
    if (settings_check(&ini, err, sizeof(err)) != 0) return printf("%s\n", err), 1;
    if (!strcmp(op, "sync")) return settings_sync(ID, &ini), 0;
    if (!strcmp(op, "begin")) return settings_begin(ID), 0;
    if (!strcmp(op, "goes") && argc == 4) {
        deps = ini_get(&ini, "nemesis", "depends");
        puts(meta_conflict_spec(deps, argv[2], spec, sizeof(spec)) && dep_spec_match(spec, argv[3]) ? "conflict" : "ok");
        return 0;
    }
    return 1;
}
