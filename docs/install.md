# 설치, 지우기, 문제 해결

> [!CAUTION]
> **1.0.0은 PC 시험을 마쳤고, 1.0.0으로 달린 결과는 아직 없습니다.** 0.4.2는 기아 쏘렌토 하이브리드 한 대에서 5분쯤 달려 본 제보가 있고, 0.4.0은 기아 K7 프리미어 한 대에서 카플레이로 한 번, 5분쯤 달려 봤습니다. 아래의 [지우기, 되돌리기](#지우기-되돌리기)를 먼저 읽고 설치하세요.

## 필요한 것

- 현대, 기아, 제네시스의 Gen5W 헤드유닛. 확인한 차는 [차종별 확인표](cars.md)에 있습니다.
- NEMESIS 1.18.0 이상
- Wireless CarPlay and Improved Android Auto (`projection.carplay-aa`) 1.0.0 이상. 1.0.27로 시험했습니다
- Enable Wireless Features (`wireless.projection`) 2.0.10 이상. `projection.carplay-aa` 1.0.27이 요구합니다
- 설치용 USB

## 함께 쓸 수 없는 패키지

설치하기 전에 지우고 헤드유닛을 다시 켭니다.

- Turn-by-Turn (`projection.turn-by-turn`)
- K7 TBT (`k7.tbt`)
- Enhanced Phone Projection (`enhanced.projection`)
- ccNC Gen5W LivePatch (`ccnc.gen5w-livepatch`, 1.1.25에서 확인)

앞의 세 가지는 남아 있으면 NEMESIS가 설치를 막습니다. ccNC Gen5W LivePatch는 미리 막지 못하고, 몇 분 뒤 `Conflicts with ccNC Gen5W LivePatch: ...`로 멈춥니다. 둘이 순정 내비 앱의 같은 곳을 고치기 때문입니다. 지우면 그 패키지가 바꾸던 화면(음량 표시 등)은 순정으로 돌아갑니다. ccNC의 다른 패키지와 함께 쓸 수 있는지는 확인하지 못했습니다.

Enhanced Phone Projection처럼 Turn-by-Turn을 필요로 하는 패키지는 Turn-by-Turn보다 먼저 지웁니다.

## HMG-API를 쓰는 차

Korea TBT에는 [HMG-API](https://github.com/Open-HMG/HMG-API)가 필요 없습니다. **HMG-API 1.1.0은 함께 설치하지 않는 것을 권합니다.** 아래는 HMG-API 1.1.0과 `projection.carplay-aa` 1.0.27을 소스와 PC 모의 실행으로 확인한 내용이고, 차에서는 확인하지 않았습니다.

- HMG-API 본체와 Korea TBT는 직접 충돌하지 않습니다. 고치는 파일이 겹치지 않고, HMG-API는 카플레이와 안드로이드 오토 앱이 순정이 아니면 그 앱을 다루는 기능을 스스로 끕니다.
- `projection.carplay-aa`가 먼저 있으면 HMG-API의 설치가 중간에 멈춥니다. NEMESIS가 `/system/lib`를 읽기 전용으로 두기 때문입니다([HMG-API #477](https://github.com/Open-HMG/HMG-API/issues/477)).
- HMG-API를 먼저 설치한 차에서는, `projection.carplay-aa`를 설치한 뒤 HMG-API를 지울 때 같은 이유로 중간에 멈춥니다.
- HMG-API의 모듈 가운데 Wireless CarPlay + Android Auto(`hmgapi.wireless-carplay-aa`)와 Phone Projection TBT(`hmgapi.wired-carplay-tbt-lx2pe`)는 하는 일이 겹치므로 함께 쓰지 마세요. NEMESIS가 뒤의 것은 막아 주지 않습니다.
- HMG-API는 [NEMESIS와 함께 쓰는 지원을 곧 끝낸다](https://github.com/Open-HMG/HMG-API/discussions/444)고 밝혔습니다. 1.1.0은 NEMESIS 1.17.1까지만 확인된 버전이고, Korea TBT에는 1.18.0 이상이 필요합니다.

## 설치

1. [Releases](../../../releases)에서 `Korea-TBT-<버전>-USB.zip`을 받습니다. 0.4.0부터 지도 자료가 들어 있어 크기가 12 MB쯤입니다.
2. 압축을 USB 맨 위에 풉니다. USB를 열었을 때 `NEMESIS.data`와 `packages` 폴더가 바로 보여야 합니다. `source` 폴더는 이 판의 소스이고 설치에는 쓰이지 않습니다.
3. USB를 차에 꽂고 NEMESIS에서 설치합니다.
4. 헤드유닛을 다시 켭니다.
5. NEMESIS Manager의 Korea TBT에서 [설정](settings.md)을 확인합니다.

## 업데이트

USB로 같은 순서대로 다시 설치하면 됩니다. 설정, 주행 기록, 등록한 폰은 남습니다. 0.3.4에서 시스템 로그만 켜 두었다면 0.4.0에서는 꺼집니다.

무선으로도 할 수 있습니다. 차의 [무선 받기 화면](privacy.md#무선-받기-화면)에 받은 USB 설치 zip을 그대로 올리면 차 화면에 설치를 묻는 창이 뜹니다. 60초 안에 Yes를 누르면 설치합니다. 길안내 중이면 되지 않고, 묻는 동안 안내가 시작되면 취소됩니다. 주차한 상태에서 하세요. **Yes를 누른 뒤에는 설치가 끝나고 다시 시작될 때까지 P단에 두세요.** P단에서 빼도 설치는 멈추지 않습니다.

## 지우기, 되돌리기

- NEMESIS Manager에서 Korea TBT를 지우고 헤드유닛을 다시 켜면 순정 앱으로 돌아갑니다. 순정 파일을 직접 고치지 않습니다.
- 주행 기록, 시스템 로그, 등록한 폰은 함께 지워집니다. 필요하면 먼저 받아 두세요.
- 설정 값(`/data/nemesis/epp/settings`의 `tbt`로 시작하는 줄)은 다시 설치할 때 쓰도록 남습니다.
- 전에 쓰던 패키지로 돌아가려면 Korea TBT를 먼저 지우고 헤드유닛을 다시 켠 뒤 설치합니다.

## 설치가 멈췄을 때

설치가 아래처럼 멈추면 차의 앱은 바뀌지 않습니다. 업데이트하다 멈추면 전에 쓰던 버전이 남습니다.

| 화면이나 로그에 나온 말 | 뜻 | 할 일 |
| --- | --- | --- |
| `Conflicts with <패키지 이름>: ...` | 그 패키지가 순정 앱의 같은 곳을 이미 고쳤습니다. 차가 맞지 않는다는 뜻이 아닙니다 | 이름이 나온 패키지를 지우고 헤드유닛을 다시 켠 뒤 설치합니다. 둘 중 하나만 쓸 수 있습니다. [목록](#함께-쓸-수-없는-패키지)에 없는 패키지라면 알려 주세요 |
| `no override for ...` | 이 차의 순정 앱이 확인한 차와 다릅니다. 다른 패키지를 지워도 해결되지 않습니다 | `NativeCall.postMessage`로 멈췄다면 0.4.0 이상으로 다시 설치해 보세요. 0.3.4까지 고치던 자리를 0.4.0에서 고치지 않게 바꿨습니다. 다른 이름이 나오면 그 버전은 설치할 수 없습니다. 아래의 로그를 알려 주시면 지원할 때 씁니다 |
| `override templates for this build in ...` | 원인이 아니라 뒤따라 나오는 안내입니다. **원인은 그 윗줄에 있습니다** | 아래의 로그에서 원인을 찾습니다 |
| `preinstall failed rc=2` | 시스템을 직접 고치는 옛 패키지가 남아 있습니다 | 그것을 먼저 지웁니다 |
| `preinstall failed rc=3` | 순정 앱 파일을 찾지 못했거나 형식이 다릅니다 | 차종과 펌웨어를 알려 주세요 |
| 필요한 패키지가 없거나 버전이 낮다는 말 | [필요한 것](#필요한-것)이 빠졌습니다 | `wireless.projection`, `projection.carplay-aa`, Korea TBT 순서로 설치합니다 |

### 보낼 로그 꺼내기

화면의 마지막 줄만으로는 원인을 알 수 없을 때가 많습니다. 파일 하나면 됩니다.

1. 설치가 멈춘 뒤 USB를 꽂고 NEMESIS Manager의 **Logs**에서 **Copy to USB**를 누릅니다.
2. "Copied"가 나오면 USB를 빼서 PC에 꽂습니다.
3. `NEMESIS-logs` 폴더의 **`livepatch-korea.tbt.log`**를 메모장으로 엽니다.
4. `FAIL`이 있는 줄과 그 위아래를 복사해 [차에서 써 본 결과](../../../issues/new?template=car-report.yml)에 붙여 넣습니다. 차종과 펌웨어 버전도 적어 주세요.

`preinstall failed`로 멈췄으면 이 파일이 없을 수 있습니다. 그때는 화면에 나온 말만 적어 주세요.

> [!CAUTION]
> **`NEMESIS-logs` 폴더를 통째로 올리지 마세요.** 다른 패키지의 기록까지 들어 있어 개인정보가 섞일 수 있습니다. `overrides` 폴더에는 순정 앱의 코드가 들어 있을 수 있으니 역시 올리지 마세요.

## 문제가 생겼을 때

운전 중에는 만지지 말고 차를 세운 뒤에 하세요.

| 증상 | 할 일 |
| --- | --- |
| 카플레이는 연결됐는데 안내가 안 나옴 | 카플레이가 연결된 **뒤에** 길안내를 시작해야 합니다. 먼저 시작했다면 폰에서 안내를 껐다가 다시 켭니다. 폰은 먼저 시작한 안내의 내용을 차에 보내지 않습니다 |
| HUD에 "경로 탐색 중입니다"가 나옴 | 고장이 아닙니다. 안내는 시작됐는데 폰이 첫 거리를 3초 넘게 보내지 않으면 나옵니다. 출발하기 전에 나올 수 있고, 조금 달려 거리가 오면 회전 그림으로 바뀝니다 |
| 안내가 이상함 | 없는 지하차도나 고가가 나오면 설정에서 "고가와 지하차도 보충 지도"를, 옆길이 틀리면 "차 지도의 교차로 모양"을 끄고 시동을 다시 겁니다. 그래도 같으면 "길안내 표시"를 끕니다 |
| 계기판 나침반이 이상함 | 설정에서 "회전 각도 보내기 (AR HUD용)"를 끕니다 |
| 차 지도의 옆길이 갑자기 안 나옴 | 내비 앱이 종료되면 저절로 꺼집니다. 먼저 재시동합니다. 그래도 같으면 지도를 읽다가 종료된 것이니 "차 지도의 교차로 모양"을 끄고 재시동한 뒤, 켜고 한 번 더 재시동합니다 |
| 다른 폰이 카플레이에 붙지 않음 | "내 폰만 카플레이"가 켜져 있고 다른 폰이 등록된 상태입니다. 끄고 연결한 뒤 새 폰을 등록합니다 |
| 카플레이의 갈림길 확대 그림만 이상함 | 차의 셸에서 `setprop persist.epp.junction.off 1`을 실행하고 시동을 다시 겁니다. 되돌리기는 `0`입니다. 안드로이드 오토에는 듣지 않습니다 |

## 알리기

| 알릴 것 | 양식 | 적을 것 |
| --- | --- | --- |
| 설치가 됐는지, 멈췄는지 | [차에서 써 본 결과](../../../issues/new?template=car-report.yml) | 차종, 펌웨어, 멈췄다면 [로그의 `FAIL` 줄](#보낼-로그-꺼내기) |
| 틀린 그림이나 거리 | [문제 알리기](../../../issues/new?template=problem.yml) | 내비 앱, 시각, 나와야 했던 것과 나온 것 |
| 안드로이드 오토로 달린 결과 | [안드로이드 오토 테스트 결과](../../../issues/new?template=android-auto-test.yml) | [테스트 안내](android-auto-test.md)의 항목 |

틀린 그림은 그때의 **주행 기록**이 있어야 원인을 찾을 수 있는 경우가 많습니다. 같은 곳을 다시 지날 일이 있으면 NEMESIS Manager의 Korea TBT에서 "문제 기록"을 누르고 "문제 기록"을 켠 뒤, 시동을 다시 걸고 달려 주세요. 주행 기록과 시스템 로그가 함께 남습니다. 다 쓰면 끄세요. 저절로 꺼지지 않습니다. [남는 내용](privacy.md#주행-기록)을 먼저 읽어 주세요.

**주행 기록과 시스템 로그는 Issues에 올리지 마세요.** 다닌 길이 들어 있고 누구나 볼 수 있습니다. "주행 기록 있음"이라고만 적어 주시면, 필요할 때 받는 방법을 따로 알려 드립니다.
