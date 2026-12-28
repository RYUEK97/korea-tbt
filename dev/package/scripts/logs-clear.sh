#!/system/bin/sh
# 설정 화면의 "기록 모두 지우기" 단추 (0.4.0, 승인 246): 주행 기록과 시스템 로그
r=0
sh "${0%/*}/../svc/record.sh" clear || r=1
sh "${0%/*}/../svc/syslog.sh" clear || r=1
[ "$r" = 0 ] || print -r -- "지우지 못한 파일이 있습니다"
exit $r
