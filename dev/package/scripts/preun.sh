#!/system/bin/sh
# The service manager ends only the shell of a service; this ends what the recorder and the system log left running. An update runs this too, so
# nothing is deleted here (postun.sh).
sh svc/record.sh stop
sh svc/syslog.sh stop
exit 0
