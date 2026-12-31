# 빌드와 시험

순정 앱이나 지도 파일은 빌드에 필요하지 않고, 이 저장소에도 없습니다.

## 빌드

필요한 것: JDK 11 이상, `dalvik-exchange`, `baksmali` 2.5.2, 파이썬 3과 `pip install ziglang==0.17.1`

```sh
git clone https://github.com/xwtk/projection.turn-by-turn dev/up/projection.turn-by-turn
git -C dev/up/projection.turn-by-turn checkout 3ac605be282e84f62e78479180fdc38b03783630
git clone -b korea-build https://github.com/StopDragon/HMG-API dev/up/HMG-API
git -C dev/up/HMG-API checkout 85263cc4db685c7142b178c8a94ae8a4f9abdee1
bash dev/build.sh          # dev/pkg/ 가 패키지 폴더
```

설치 파일 안의 소스 zip에는 크기 때문에 지도 자료 `dev/package/files/osm.map`이 빠져 있습니다. 설치 파일의 `packages/korea.tbt.zip` 안에 있는 `files/osm.map`을 그 자리에 복사하거나, `dev/osm/make.py`로 다시 만드세요(OpenStreetMap의 `.osm.pbf` 파일과 `pip install osmium`이 필요). 저장소를 그대로 받았다면 이미 들어 있습니다.

설치용 zip은 NEMESIS 저장소의 도구로 만듭니다: `python3 tools/make_nemesis_package.py dev/pkg -o korea.tbt.zip`

`dev/lane/lp-lane`은 `dev/lane/build.py`로 다시 만들 수 있습니다(Android NDK r21e).

## 폴더

| 폴더 | 내용 |
| --- | --- |
| `dev/kor/` | 카플레이 표시 (`head.java`에서 `gen.py`가 `KorTbt.java`를 만듦), 차로, 등록한 폰 |
| `dev/aa/` | 안드로이드 오토 표시 |
| `dev/map/`, `dev/stk/` | 차 지도 읽기, 순정 내비 쪽 코드 |
| `dev/osm/` | OpenStreetMap에서 고가와 지하차도 지도를 만드는 도구, 자동차전용도로 표시를 고친 길 번호 |
| `dev/lane/` | 카플레이 차로 메시지를 살리는 도구 |
| `dev/wifi/` | 무선 받기 화면, 시스템 로그 가리기, 폰 화면 자동 전환 |
| `dev/package/` | 패키지에 그대로 들어가는 파일 |
| `tests/` | 차 없이 하는 시험. 지명과 시각은 지어낸 것입니다 |

## 시험

| 시험 | 내용 |
| --- | --- |
| `tests/unit/` | 카플레이 표시 규칙 |
| `tests/aa/` | 안드로이드 오토 표시 규칙. `GoldAa`는 지어낸 긴 주행 120개의 결과를 `gold.txt`와 견줌 |
| `tests/sim/` | 지어낸 길과 지도로 하는 모의 주행. `Gold`는 지어낸 긴 주행 120개를 `gold.txt`와 견줌. 뜻한 변화면 새 결과를 옮겨 적음. `Odd`는 순정 앱이 부르는 함수에 이상한 값을 마구 넣어, 순정 앱으로 새는 오류가 없고 메모리가 늘지 않는지 봄(`tests/aa/`에서도 돎) |
| `tests/work/` | 차 지도를 읽는 일꾼 스레드의 쉬는 시간 |
| `tests/replay/` | 주행 기록 재생. 기록 파일은 저장소에 없습니다 |
| `tests/settings/` | NEMESIS Manager 설정 화면 |
| `tests/rec/` | 주행 기록기 |
| `tests/wifi/` | 무선 받기 화면, 시스템 로그 가리기. `pack.sh`는 로그를 묶는 도중 전원이 꺼진 경우 |
| `tests/auto/` | 폰 프로젝션 자동 전환 |

각 시험은 실패하면 0이 아닌 값으로 끝납니다. 필요한 환경 변수는 각 스크립트의 머리말에 있습니다.
