#!/system/bin/sh
# 설정 화면의 "시스템 로그 지우기" 단추
sh "${0%/*}/../svc/syslog.sh" clear || { print -r -- "지우지 못한 파일이 있습니다"; exit 1; }
exit 0
