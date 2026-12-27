# 설치, 지우기, 문제 해결

> [!CAUTION]
> **베타버전입니다. 0.3.0은 아직 어떤 차에서도 테스트하지 못했습니다.** 아래의 [지우기, 되돌리기](#지우기-되돌리기)를 먼저 읽고 설치하세요.

## 필요한 것

- 현대, 기아, 제네시스의 Gen5W 헤드유닛. 확인한 차는 [README](../README.md#확인한-차)에 있습니다.
- NEMESIS 1.18.0 이상
- Wireless CarPlay and Improved Android Auto (`projection.carplay-aa`) 1.0.0 이상. 1.0.27로 시험했습니다
- Enable Wireless Features (`wireless.projection`) 2.0.10 이상. `projection.carplay-aa` 1.0.27이 요구합니다
- 설치용 USB

## 함께 쓸 수 없는 패키지

설치하기 전에 지우고 헤드유닛을 다시 켭니다.

- Turn-by-Turn (`projection.turn-by-turn`)
- K7 TBT (`k7.tbt`)
- Enhanced Phone Projection 3.x (`enhanced.projection`)

Turn-by-Turn을 필요로 하는 패키지(예: EPP 4.1.4)가 있으면 그것부터 지웁니다.

## HMG-API를 쓰는 차

Korea TBT에는 [HMG-API](https://github.com/Open-HMG/HMG-API)가 필요 없습니다. **HMG-API 1.1.0은 함께 설치하지 않는 것을 권합니다.** 아래는 HMG-API 1.1.0과 `projection.carplay-aa` 1.0.27을 소스와 PC 모의 실행으로 확인한 내용이고, 차에서는 확인하지 않았습니다.

- HMG-API 본체와 Korea TBT는 직접 충돌하지 않습니다. 고치는 파일이 겹치지 않고, HMG-API는 카플레이와 안드로이드 오토 앱이 순정이 아니면 그 앱을 다루는 기능을 스스로 끕니다.
- `projection.carplay-aa`가 먼저 있으면 HMG-API의 설치가 중간에 멈춥니다. NEMESIS가 `/system/lib`를 읽기 전용으로 두기 때문입니다([HMG-API #477](https://github.com/Open-HMG/HMG-API/issues/477)).
- HMG-API를 먼저 설치한 차에서는, `projection.carplay-aa`를 설치한 뒤 HMG-API를 지울 때 같은 이유로 중간에 멈춥니다.
- HMG-API의 모듈 가운데 Wireless CarPlay + Android Auto(`hmgapi.wireless-carplay-aa`)와 Phone Projection TBT(`hmgapi.wired-carplay-tbt-lx2pe`)는 하는 일이 겹치므로 함께 쓰지 마세요. NEMESIS가 뒤의 것은 막아 주지 않습니다.
- HMG-API는 [NEMESIS와 함께 쓰는 지원을 곧 끝낸다](https://github.com/Open-HMG/HMG-API/discussions/444)고 밝혔습니다. 1.1.0은 NEMESIS 1.17.1까지만 확인된 버전이고, Korea TBT에는 1.18.0 이상이 필요합니다.

## 설치

1. [Releases](../../../releases)에서 `Korea-TBT-<버전>-USB.zip`을 받습니다.
2. 압축을 USB 맨 위에 풉니다. USB를 열었을 때 `NEMESIS.data`와 `packages` 폴더가 바로 보여야 합니다. `source` 폴더는 이 판의 소스이고 설치에는 쓰이지 않습니다.
3. USB를 차에 꽂고 NEMESIS에서 설치합니다.
4. 헤드유닛을 다시 켭니다.
5. NEMESIS Manager의 Korea TBT에서 [설정](settings.md)을 확인합니다.

## 업데이트

USB로 같은 순서대로 다시 설치하면 됩니다. 설정, 주행 기록, 등록한 폰은 남습니다.

무선으로도 할 수 있습니다. 차의 [무선 받기 화면](privacy.md#무선-받기-화면)에 받은 USB 설치 zip을 그대로 올리면 차 화면에 설치를 묻는 창이 뜹니다. 60초 안에 Yes를 누르면 설치합니다. 길안내 중에는 되지 않습니다.

## 지우기, 되돌리기

- NEMESIS Manager에서 Korea TBT를 지우고 헤드유닛을 다시 켜면 순정 앱으로 돌아갑니다. 순정 파일을 직접 고치지 않습니다.
- 주행 기록, 시스템 로그, 등록한 폰은 함께 지워집니다. 필요하면 먼저 받아 두세요.
- 설정 값(`/data/nemesis/epp/settings`의 `tbt`로 시작하는 줄)은 다시 설치할 때 쓰도록 남습니다.
- 전에 쓰던 패키지로 돌아가려면 Korea TBT를 먼저 지우고 헤드유닛을 다시 켠 뒤 설치합니다.

## 문제가 생겼을 때

운전 중에는 만지지 말고 차를 세운 뒤에 하세요.

| 증상 | 할 일 |
| --- | --- |
| 설치가 `no override for ...`로 멈춤 | 차의 순정 앱이 확인한 것과 다릅니다. 바뀐 것은 없습니다. 그 줄을 [Issues](../../../issues/new?template=car-report.yml)에 적어 주세요 |
| 설치가 `preinstall failed rc=2`로 멈춤 | 시스템을 직접 고치는 옛 패키지가 남아 있습니다. 그것을 먼저 지웁니다 |
| 설치가 `preinstall failed rc=3`으로 멈춤 | 순정 앱 파일을 찾지 못했거나 형식이 다릅니다. 차종과 펌웨어를 Issues에 적어 주세요 |
| 안내가 이상함 | 설정에서 "차 지도의 교차로 모양"을 끄고 시동을 다시 겁니다. 그래도 같으면 "길안내 표시"를 끕니다 |
| 계기판 나침반이 이상함 | 설정에서 "회전 각도 보내기 (AR HUD용)"를 끕니다 |
| 차 지도의 옆길이 갑자기 안 나옴 | 내비 앱이 갑자기 종료되면 저절로 꺼집니다. "차 지도의 교차로 모양"을 끄고 재시동한 뒤, 켜고 한 번 더 재시동합니다 |
| 다른 폰이 카플레이에 붙지 않음 | "내 폰만 카플레이"가 켜져 있고 다른 폰이 등록된 상태입니다. 끄고 연결한 뒤 새 폰을 등록합니다 |
| 카플레이의 갈림길 확대 그림만 이상함 | 차의 셸에서 `setprop persist.epp.junction.off 1`을 실행하고 시동을 다시 겁니다. 되돌리기는 `0`입니다. 안드로이드 오토에는 듣지 않습니다 |
