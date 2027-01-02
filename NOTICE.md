# Korea TBT 출처와 라이선스 (NOTICE)

Korea TBT는 **GNU AGPL-3.0**으로 배포합니다. 전문은 `LICENSE`에 있습니다. 보증은 없습니다(AGPL-3.0 제15조, 제16조).

이 패키지는 기아 K7 한 대에 쓰려고 만든 개인용 수정판(K7 TBT, 1.8.3까지, 같은 소유자, AGPL-3.0)을 고쳐 공개용으로 옮긴 것입니다. 소스의 주석에 나오는 `1.5.x`부터 `1.8.3`까지의 버전과 승인 번호(approval)는 그 개인용 판의 것입니다. 주석과 시험에 나오는 지명과 시각은 지어낸 것으로 바꿨습니다.

## 코드를 가져온 프로젝트

아래 프로젝트의 코드를 가져와 고쳤습니다. 각 부분의 저작권은 원저작자에게 있습니다. 자세한 원본 파일과 고친 내용, 날짜는 각 파일의 머리말에 있습니다.

| 프로젝트 | 만든 이 | 기준 버전 | 라이선스 | 가져온 것 |
| --- | --- | --- | --- | --- |
| [projection.turn-by-turn](https://github.com/xwtk/projection.turn-by-turn) | xwtk와 기여자 | 1.3.3 (`3ac605b`) | AGPL-3.0 | 패키지의 바탕: 순정 앱 패치(`files/porter/`의 `HKMC_DiPO`, `HKMC_Navi_ExSL`, `Iap2ServerApp`), 설정을 읽는 `epp/Gate`, `scripts/post.sh`의 스위치. 빌드할 때 원본을 받아 `dev/edit2.py`, `dev/navi.py`, `dev/make.py`가 고칩니다 |
| 같은 프로젝트 | | 1.4.6 (`465fd88`) | AGPL-3.0 | V040 순정 앱 하나의 바뀐 이름 목록(`dev/package/files/porter/overrides/Iap2ServerApp/hyundai_kor_v040.names`, 고치지 않음). 안드로이드 오토: `dev/aa/HKMC_GPM.base.delta`(2026-12-26과 27에 고침), `dev/aa/gate/Gate.java`(2026-12-27에 고침), `dev/aa/ar/ArHud.java`, `dev/aa/nav/Nav.java`, 각도가 없는 회전교차로 처리(`dev/aa/epp/KorAa.java`) |
| [NEMESIS](https://github.com/xwtk/hmg_nemesis) | xwtk와 기여자 | 위 1.3.3에 든 판 | AGPL-3.0 | 패치 도구 `bin/livepatch` (고치지 않음) |
| [projection.carplay-aa](https://github.com/xwtk/projection.carplay-aa) | xwtk와 기여자 | 위 1.3.3에 든 판 | AGPL-3.0 | 안드로이드 오토의 길안내 메시지를 살리는 `bin/lp-lib` (고치지 않음) |
| [HMG-API, korea-build](https://github.com/StopDragon/HMG-API/tree/korea-build) (Korea Projection) | VysseCodes, StopDragon | 모드 2.4.11 (`85263cc`) | AGPL-3.0 | 한국식 그림 번호, 방향, 옆길 규칙과 지하차도·고가차도·요금소 낱말: `dev/kor/head.java`와 빌드할 때 `dev/kor/gen.py`가 원본(`StockTbt`, `CpTurnsFit`)에서 옮기는 함수들, `dev/aa/epp/KorRules.java`, `KorNear.java`, `KorWords.java`, `dev/kor/src/epp/KorStruct.java`. 안드로이드 오토 안내 해석(`dev/aa/epp/KorAa.java`, 원본 `AaTurnsFit.java`). 순정 내비의 카메라 프레임에 폰의 거리 막대를 넣는 방식(`dev/stk/src/epp/Stock.java`, 원본 `PhoneBar`, `TrapBar`) |
| [HMG-Seogaemo](https://github.com/seogaemo/hmg-seogaemo) | seogaemo | `0e4b9bd` | AGPL-3.0 | 차로 한 칸의 화살표 그림(`dev/kor/src/epp/KorLane.java`), 폰의 차로로 고속도로 갈림 확대 그림을 고르는 규칙과 그림 번호(`dev/kor/src/epp/KorFork.java`, 원본 `CpJunctions.java.src`) |
| [HMG Phone Projection TBT](https://github.com/ch0iiih/HMG_Phone_Projection_TBT) | ch0iiih | 1.0.12 (`7364f62`) | AGPL-3.0 | 차의 지도를 읽는 네이티브 코드(`dev/map/native/`의 `stock_graph_*.c`, `map_jni.c`, `libdl.c`)와 교차로 모양 계산(`dev/map/src/epp/`에서 머리말에 적은 13개 파일), 조회 순서와 엔진 파일을 SHA-256으로 확인하는 방식(`MapRead.java`). 요금소 이름 "TG"와 요금 표시 구분, 지하차도·고가차도 그림(`dev/kor/head.java`, `dev/kor/src/epp/KorStruct.java`, `dev/aa/epp/KorWords.java`), 카메라 프레임의 요금소 칸(`Stock.java`). 강조 각도에만 있는 차로 화살표 처리(`KorLane.java`). 아이폰 차로 메시지의 한 차로를 앱이 읽는 꼴로 바꾸는 코드(`dev/lane/group.c`)와 메시지 번호를 바로잡는 방식(`dev/lane/lane.c`, 코드는 새로 씀) |
| [Lambda-Carplay-AA-Bridge](https://github.com/BeegSchmooze/Lambda-Carplay-AA-Bridge) | BeegSchmooze | ch0iiih 1.0.12를 거쳐 들어옴 | GPL-3.0 | 도로 각도를 구간으로 나누는 계산(`dev/map/src/epp/PhoneJunction.java`, 원본 `LeafiaCpTurn.java`) |
| [hmgapi-wireless-cp-aa](https://github.com/Open-HMG/hmgapi-wireless-cp-aa) | Open-HMG | `3d8cae6` (`feat/navi-side-streets` 가지, `native/navigraph`) | AGPL-3.0 | 도로 위 차 위치를 읽는 방법(`dev/map/native/guide_codes.c`의 `place`) |
| [DL3-Suite](https://github.com/lunenk/DL3-Suite)의 CarPlay 모듈 | lunenk | 1.1.0 | 모듈의 `mod.json`에 AGPL-3.0으로 적혀 있음(저장소에 LICENSE 파일은 없음) | 지하차도·고가차도 옆길을 가리키는 낱말 묶음(`dev/kor/src/epp/KorStruct.java`의 `SIDE_OF`) |

GPL-3.0 코드는 GPL-3.0 제13조와 AGPL-3.0 제13조에 따라 AGPL-3.0 코드와 함께 배포합니다. GPL-3.0으로 받은 부분에는 GPL-3.0이 그대로 적용되며, 전문은 `LICENSES/GPL-3.0.txt`에 둡니다.

## 지도 자료

설치 파일의 `files/osm.map`(저장소에서는 `dev/package/files/osm.map`)은 고가와 지하차도 갈림길을 고르는 데 쓰는 큰 도로 지도입니다(0.4.0부터 1.2.2까지). **1.3.0 beta부터는 들어 있지 않고**, 읽는 코드와 만드는 도구만 남아 있습니다. 아래는 그 지도가 든 버전에 대한 것입니다.

- 지도 자료 © [OpenStreetMap](https://www.openstreetmap.org/copyright) 기여자. [BBBike](https://data.bbbike.org/osm/pbf/region/asia/)의 한국 추출본(2026-12-27까지의 편집)에서 tertiary 등급 이상 도로와 그 연결로의 모양, 등급, 다리와 지하차도, 일방통행, 자동차전용 여부, 이름이 같은지 비교하는 숫자만 뽑았습니다.
- 이 파일은 원본 데이터베이스에서 파생된 데이터베이스이며 [Open Database License 1.0](https://opendatacommons.org/licenses/odbl/1-0/)을 따릅니다. 전문은 `LICENSES/ODbL-1.0.txt`에 있습니다. 파일을 고쳐 배포하면 같은 라이선스로 공개해야 합니다.
- 만드는 프로그램은 `dev/osm/make.py`이고, 파일 형식도 거기에 적었습니다. 프로그램은 나머지 소스처럼 AGPL-3.0입니다.
- 0.4.1부터 자동차전용도로 표시를 국토교통부의 2025년 도로업무편람(2024년 말 지정 현황)과 견주어 고쳤습니다. 고친 길의 OpenStreetMap 번호는 `dev/osm/motorroad.txt`에 있고, 번호만 담았습니다.

## 코드 없이 참고만 한 것

- [Danpung](https://github.com/WSLE816/Danpung) (WSLE816, GPL-3.0-or-later): 코드는 들어 있지 않습니다. 안드로이드 오토에서 목적지까지 남은 거리로 다음 회전 거리를 이어 세는 방식을 참고했습니다.

## 새로 쓴 부분

- `dev/kor/head.java`의 거리와 그림을 바꾸는 규칙, `KorLanes.java`(차로를 글자로 알리는 부분), `KorSet.java`(두 앱이 함께 쓰는 설정), `KorWay.java`(고속도로 위인지 판단), `KorOne*.java`(등록한 폰만 연결), `dev/aa/epp/KorTurn.java`, `KorNavi.java`, `KorMap.java`, `MapAsk.java`.
- `dev/map/src/epp/GuideFork.java`, `StockStreets.java`, `MapRead.java`의 나머지, `dev/map/native/guide_codes.c`: 순정 지도로 지하차도·고가차도·고속도로 출구를 구분하는 부분과 순정식 옆길 판정. 순정 내비 엔진의 동작을 분석한 뒤 새로 쓴 코드이며 엔진의 명령은 들어 있지 않습니다. `GuideFork`의 `marks`는 HMG Phone Projection TBT의 규칙을 따랐습니다.
- `dev/map/src/epp/OsmFork.java`, `OsmUse.java`, `dev/osm/make.py`: OpenStreetMap 지도로 고가와 지하차도 갈림길을 고르는 부분.
- `dev/lane/lane.c`, `build.py`: 아이폰 차로 메시지를 살리는 패치 도구. K7 V039의 `libiap2session.so`를 분석해 새로 썼습니다. 순정 라이브러리의 명령은 옮기지 않았고, 확인에 쓰는 해시와 위치, 빈 함수의 4바이트만 있습니다.
- `dev/wifi/`(무선 받기 화면, 시스템 로그 가리기), `dev/package/svc/`, `dev/package/scripts/settings.sh`, `tests/`, 아이콘.

## 제조사 자료

- `files/porter/fp/`와 `ref/`는 패치할 위치를 찾기 위한 순정 앱의 지문입니다. 클래스와 함수 이름, 호출 목록, 해시만 있고 함수의 명령은 들어 있지 않습니다.
- projection.turn-by-turn 1.3.3의 `files/porter/overrides/`에 있는 순정 함수 본문은 넣지 않습니다. 새로 넣는 줄과 위치, 해시만 담은 패치로 바꿨고, 0.4.0부터는 그 함수(`postMessage`)를 아예 고치지 않습니다(`dev/navi.py`). 이 폴더에 있는 `.names` 파일은 클래스와 함수의 이름만 적은 목록입니다.
- 순정 지도 엔진 파일과 순정 지도 데이터는 들어 있지 않으며, 차에 설치된 엔진을 읽기만 합니다.

## 관계없음

Korea TBT는 현대자동차, 기아, 제네시스, Apple, Google, 네이버, 티맵모빌리티, 카카오모빌리티와 관계가 없으며 승인이나 후원을 받지 않았습니다. 이름과 상표는 각 회사의 것입니다.
