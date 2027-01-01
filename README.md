# ⚠️ 차 몇 대에서만 달려 봤습니다

> [!CAUTION]
> **이 브랜치는 시험판 1.3.0 beta입니다. 정식 버전은 1.2.2입니다.** 1.3.0 beta와 1.2.2는 PC 시험만 마쳤고, 아직 차에서 달려 보지 못했습니다. 1.2.1은 기아 K7 프리미어에서 카플레이로 네 번(안내 65개), 쏘나타 하이브리드에서 안드로이드 오토로 한 번(안내 63개), 1.2.0은 기아 K7 프리미어에서 카플레이로 한 번(100분쯤), 쏘나타 하이브리드에서 안드로이드 오토로 한 번(27분쯤), 1.1.3은 기아 K7 프리미어에서 카플레이로 한 번(20분쯤), 쏘나타 하이브리드에서 안드로이드 오토로 한 번(25분쯤), 1.1.2는 K7에서 한 번(2분쯤) 달려 봤습니다. 1.1.1은 같은 차에서 두 번(20분쯤, 5분쯤), 1.1.0은 니로 플러그인 하이브리드와 쏘나타 하이브리드에서 안드로이드 오토로 한 번씩 달려 봤습니다. 1.0.99, 1.0.3, 1.0.2는 기아 K7 프리미어에서 카플레이로 짧게 한 번씩(1.0.99는 안내가 나온 시간이 1분쯤, 나머지는 10분쯤), 1.0.1은 안드로이드 오토로 한 번(25분쯤) 달려 봤고, 0.4.2는 기아 K7 프리미어(카플레이)와 니로 플러그인 하이브리드(안드로이드 오토)에서 한 번씩, 1.0.3은 니로에서 한 번(30분쯤) 더 달려 봤고, 쏘렌토 하이브리드에서 카플레이로 5분쯤 달려 본 제보가 있습니다. [차종별 확인표](docs/cars.md)
>
> - 틀린 안내가 나오거나, 계기판·HUD·순정 내비가 이상하게 동작할 수 있습니다.
> - 안내가 표지판이나 실제 도로와 다르면 **반드시 표지판과 도로를 따르세요.**
> - 순정 앱의 동작을 바꾸는 패키지입니다. 되돌리는 법을 [먼저 읽고](docs/install.md#지우기-되돌리기) 설치하세요. 설치와 사용의 책임은 설치하는 분에게 있습니다.
>
> 바탕이 된 개인용 버전은 기아 K7 프리미어 한 대에서만 테스트했습니다.
>
> **This branch is the trial version 1.3.0 beta; the regular version is 1.2.2.** Both have only been tested on a PC, not in a car yet. Guidance may be wrong. Always follow the road and its signs. Use at your own risk.

> [!IMPORTANT]
> **설치하기 전에 아래 세 가지가 차에 있어야 합니다.**
>
> | 필요한 것 | 버전 |
> | --- | --- |
> | [NEMESIS](https://github.com/xwtk/hmg_nemesis) | **1.18.0 이상** |
> | [Wireless CarPlay and Improved Android Auto](https://github.com/xwtk/projection.carplay-aa) (`projection.carplay-aa`) | 1.0.0 이상 (1.0.27로 시험) |
> | [Enable Wireless Features](https://github.com/xwtk/wireless.projection) (`wireless.projection`) | 2.0.10 이상 (위 패키지 1.0.27이 요구) |
>
> **함께 쓸 수 없어 먼저 지워야 하는 것:** Turn-by-Turn (`projection.turn-by-turn`), K7 TBT (`k7.tbt`), Enhanced Phone Projection (`enhanced.projection`), ccNC Gen5W LivePatch (`ccnc.gen5w-livepatch`), 내 폰만 카플레이 (`korea.onephone`. 이 기능은 1.2.0부터 Korea TBT에 들어 있습니다)
>
> **HMG-API 1.1.0은 함께 설치하지 않는 것을 권합니다.** Korea TBT와 직접 충돌하지는 않지만, 위의 `projection.carplay-aa`가 있으면 HMG-API의 설치나 제거가 중간에 멈출 수 있습니다. [자세한 내용](docs/install.md#hmg-api를-쓰는-차)

<p align="center"><img src="dev/package/files/icon.png" width="128" alt="Korea TBT 아이콘"></p>

# Korea TBT

카플레이와 안드로이드 오토의 길안내를 현대, 기아, 제네시스 Gen5W의 **계기판과 HUD에 순정 내비에 가깝게** 보여 주는 [NEMESIS](https://github.com/xwtk/hmg_nemesis) 패키지입니다.

[설치](docs/install.md) · [차종별 확인표](docs/cars.md) · [설정](docs/settings.md) · [기록과 개인정보](docs/privacy.md) · [바뀐 내용](CHANGELOG.md) · [빌드](docs/build.md) · [참여하기](CONTRIBUTING.md)

## 하는 일

```mermaid
flowchart LR
    P["폰의 내비 앱"] -->|"카플레이 · 안드로이드 오토"| K["Korea TBT<br>(헤드유닛)"]
    M["차에 있는 순정 지도<br>(읽기만 함)"] -->|"옆길 · 지하차도 · 고가"| K
    O["패키지에 든 OpenStreetMap 지도"] -->|"차 지도를 못 읽을 때<br>지하차도 · 고가"| K
    K --> C["계기판"]
    K --> H["HUD"]
```

| 기능 | 카플레이 | 안드로이드 오토 |
| --- | --- | --- |
| 다음 회전 그림, 거리와 거리 막대 | 됨 | 됨 |
| 지하차도, 고가차도, 요금소, 휴게소 그림 | 됨 | 됨 |
| 교차로의 옆길 | 됨 | 차 지도를 읽을 수 있을 때만 |
| 고속도로 갈림과 출구의 확대 그림 | 됨 | 됨 |
| 차로 안내를 글자로 (예: 좌회전 2,3차로) | 됨 | 안 됨 |
| 차 지도를 읽을 수 없는 차에서 지하차도, 고가차도 그림 (OpenStreetMap) | 됨 | 됨 |
| 등록한 폰만 무선 연결 (내 폰만 카플레이, 처음에는 꺼짐) | 됨 | 안 됨 |
| 폰이 연결되면 폰 화면을 자동으로 열기 (폰 프로젝션 자동 전환, 처음에는 꺼짐, 차에서 확인 전) | 됨 | 됨 |

표의 "됨"은 PC 시험까지 마쳤다는 뜻입니다. 차에서 확인한 범위는 아래 "확인한 차"에 있습니다.

고속도로 갈림 확대 그림은 차 지도가 갈림을 모르면 폰의 차로 안내로 고릅니다. 이때는 실제 갈림의 모양이 아니라 비슷한 대표 그림입니다.

> [!NOTE]
> 카플레이가 연결된 뒤에 길안내를 시작해야 계기판과 HUD에 안내가 나옵니다. 연결하기 전에 이미 시작했다면 안내를 껐다가 다시 켜세요. 폰은 그 전에 시작한 안내의 내용을 차에 보내지 않습니다.

폰을 차에 연결하는 일은 맡지 않습니다. 연결은 `projection.carplay-aa`와 `wireless.projection`이 합니다.

## 확인한 차

| 차 | 헤드유닛 펌웨어 | 카플레이 | 안드로이드 오토 | 차 지도 |
| --- | --- | --- | --- | --- |
| 기아 K7 프리미어 (국내형) | V039 260902 | 0.3.3 네 번, 0.3.4 두 번, 0.4.0, 0.4.2, 1.0.2, 1.0.3, 1.0.99 한 번씩, 1.1.1 두 번, 1.1.2, 1.1.3, 1.2.0 한 번씩, 1.2.1 네 번 주행 | 확인 전 | 읽힘 |
| 기아 니로 플러그인 하이브리드 (국내형) | V039 260902 | 확인 전 | 0.3.3 세 번, 0.4.2, 1.0.3, 1.1.0 한 번씩 주행 | 읽힘 |
| 현대 쏘나타 하이브리드 (DN8, 국내형) | V040 261103 | 확인 전 | 1.1.0 세 번, 1.1.3, 1.2.0, 1.2.1 한 번씩 주행 | 1.2.0부터 읽힘 |
| 기아 쏘렌토 하이브리드 (MQ4, 2022년식) | V040 | 0.4.2 한 번 주행 (제보) | 확인 전 | 모름 |
| 차종을 확인하지 못한 차 | V039 | 확인 전 | 1.0.1 한 번 주행 | 읽힘 |

기능마다 어디까지 확인했는지와 설치가 멈춘 차는 [차종별 확인표](docs/cars.md)에 있습니다. V040 펌웨어에서 0.3.4의 설치가 멈춘 차가 있어 0.4.0에서 고쳤습니다. 그 뒤 V040의 쏘렌토 하이브리드에서 0.4.2가 설치되고 안내가 나왔다는 제보를 받았습니다 ([#22](https://github.com/RYUEK97/korea-tbt/issues/22)).

다른 차에도 설치할 수 있지만 시험용입니다. 써 보셨다면 [차에서 써 본 결과](../../issues/new?template=car-report.yml)를 남겨 주세요. 설치가 멈춘 결과도 좋습니다.

차가 확인한 것과 다르면 이렇게 됩니다.

| 다른 것 | 결과 |
| --- | --- |
| 순정 앱에서 고칠 자리 | **설치가 멈추고 아무것도 바뀌지 않습니다** |
| 지도 엔진 파일 (K7의 것과 쏘나타 DN8 V040의 것만 읽음) | 차 지도 없이 폰의 정보로 안내합니다. 지하차도와 고가 그림은 패키지에 든 OpenStreetMap 지도로 고릅니다. 교차로의 옆길은 나오지 않습니다 |
| 아이폰 연결 라이브러리 (`libiap2session.so`) | 카플레이 차로 안내만 빠집니다 |

## 빠른 설치

NEMESIS 1.18.0 이상, `projection.carplay-aa`, `wireless.projection`이 필요합니다.

1. Turn-by-Turn, K7 TBT, Enhanced Phone Projection, ccNC Gen5W LivePatch, 내 폰만 카플레이(`korea.onephone`)가 있으면 먼저 지우고 헤드유닛을 다시 켭니다.
2. [Releases](../../releases)에서 USB 설치 zip을 받아 USB 맨 위에 풀고 NEMESIS에서 설치합니다.
3. 헤드유닛을 다시 켭니다.

자세한 순서, 지우는 법, 문제가 생겼을 때 할 일은 [설치 안내](docs/install.md)에 있습니다.

## 설정 화면

NEMESIS Manager의 Korea TBT에서 바꿉니다.

| 화면 | 설정 |
| --- | --- |
| 첫 화면 | 길안내 표시, 거리 보정, 차로를 글자로 보여 주기, 폰 프로젝션 자동 전환 |
| 내 폰만 카플레이 | 켜고 끄기, 등록된 폰, 지금 연결된 폰을 등록, 등록 해제 |
| 교차로와 회전 그림 | 차 지도의 교차로 모양, 고가와 지하차도 보충 지도, 회전 각도 보내기 (AR HUD용) |
| 화면 크기 | 카플레이, 안드로이드 오토 (지원하는 차에서만) |
| 문제 기록 | 문제 기록, 기록 모두 지우기 |

설정마다 하는 일은 [설정 안내](docs/settings.md)에 있습니다.

## 알려진 한계

- 네이버 지도로 가장 많이 시험했습니다. TMAP은 카플레이와 안드로이드 오토로 한 번씩, 카카오내비는 카플레이로 한 번 달려 본 기록이 전부입니다. 카카오내비는 안드로이드 오토로 시험하지 못했습니다.
- 갈림 바로 뒤에 지하차도 갈림이 또 있으면 1 km 밖에서 틀린 지하차도 그림이 나올 수 있습니다. 1 km 안쪽에서 바로잡힙니다.
- 회전이 바뀐 뒤에도 폰이 지난 회전의 거리를 2초 넘게 보내면, 잠시 그 거리가 새 회전의 거리로 나올 수 있습니다.
- OpenStreetMap 지도로 고르는 그림은 PC에서 대구의 주행 기록으로만 견줘 봤습니다. 도로를 나가는 연결로에서는 일부러 고르지 않습니다. 지도는 2026-12-27의 것이고 그 뒤에 바뀐 길은 모릅니다.
- 쏘나타 DN8(V040)은 설치한 뒤 첫 안내 때 차 지도를 바르게 읽는지 한 번 확인합니다. 그동안과 확인하지 못했을 때는 보충 지도(OpenStreetMap)를 씁니다. 차로, 도로 이름, 회전교차로의 기록용 조회는 이 차에서 하지 않습니다.
- 거리 보정과 회전 각도 보내기는 AR HUD가 있는 차에서 확인하지 않았습니다.

## 기록과 개인정보

주행 기록과 시스템 로그(설정의 "문제 기록")는 **꺼진 채로 시작하고, 어디로도 저절로 보내지 않습니다.** 켜면 지나간 길이 남으니 받은 파일을 공개된 곳에 올리지 마세요. 자세한 내용은 [기록과 개인정보](docs/privacy.md)에 있습니다.

## 만든 방법

이 패키지는 **바이브코딩**으로 만들었습니다. 만든 이(RYUEK)가 방향을 정하고 하나하나 승인하면, AI([Claude](https://claude.com/claude-code))가 코드와 시험, 문서를 썼습니다. 바탕이 된 개인용 판은 실제 주행으로 확인하며 고쳤습니다.

다른 프로젝트에서 가져온 코드는 아래 감사의 말과 [NOTICE.md](NOTICE.md)에 따로 적었습니다. 코드에서 이상한 곳을 보시면 [Issues](../../issues)에 알려 주세요.

## 감사의 말

Korea TBT는 먼저 길을 열어 주신 분들 덕분에 만들 수 있었습니다. 오랜 시간 연구하고 만든 것을 소스까지 공개해 주신 모든 개발자와 기여자 여러분께 진심으로 감사드립니다.

- **xwtk**와 기여자 여러분: 이 패키지가 돌아가는 바탕인 [NEMESIS](https://github.com/xwtk/hmg_nemesis), 출발점이 된 [projection.turn-by-turn](https://github.com/xwtk/projection.turn-by-turn), 폰과 차를 이어 주는 [projection.carplay-aa](https://github.com/xwtk/projection.carplay-aa)
- **VysseCodes**, **StopDragon**: 한국 길에 맞는 그림과 옆길 규칙을 만들어 주신 [HMG-API korea-build](https://github.com/StopDragon/HMG-API/tree/korea-build) (Korea Projection)
- **ch0iiih**: 차에 있는 지도로 교차로 모양을 읽는 길을 열어 주신 [HMG Phone Projection TBT](https://github.com/ch0iiih/HMG_Phone_Projection_TBT)
- **seogaemo**: 차로 화살표와 고속도로 갈림 그림의 규칙을 정리해 주신 [HMG-Seogaemo](https://github.com/seogaemo/hmg-seogaemo)
- **BeegSchmooze**: 도로 각도를 나누는 계산을 만들어 주신 [Lambda-Carplay-AA-Bridge](https://github.com/BeegSchmooze/Lambda-Carplay-AA-Bridge)
- **Open-HMG**: 도로 위 차 위치를 읽는 방법을 알려 주신 [hmgapi-wireless-cp-aa](https://github.com/Open-HMG/hmgapi-wireless-cp-aa)
- **lunenk**: 지하차도와 고가차도 옆길을 가리키는 낱말을 모아 주신 [DL3-Suite](https://github.com/lunenk/DL3-Suite)
- **WSLE816**: 코드를 가져오지는 않았지만 남은 거리를 이어 세는 방식을 배운 [Danpung](https://github.com/WSLE816/Danpung)

차에서 직접 달려 보고 기록을 보내 주신 **JJHAHA** 님, **푸푸빠따삐** 님께도 감사드립니다.

이 패키지에 문제가 있으면 위 프로젝트가 아니라 [이 저장소의 Issues](../../issues)에 알려 주세요.

## 라이선스와 출처

[AGPL-3.0](LICENSE)입니다. 설치 파일에 든 지도 자료는 © [OpenStreetMap](https://www.openstreetmap.org/copyright) 기여자이며 [ODbL 1.0](LICENSES/ODbL-1.0.txt)을 따릅니다. 어떤 파일을 어느 버전에서 가져와 무엇을 고쳤는지는 [NOTICE.md](NOTICE.md)에 적었습니다.

현대자동차, 기아, 제네시스, Apple, Google과 관계가 없는 비공식 패키지입니다.

<details>
<summary>English summary</summary>

Korea TBT is a [NEMESIS](https://github.com/xwtk/hmg_nemesis) package for Korean-market Hyundai, Kia and Genesis Gen5W head units. It shows CarPlay and Android Auto turn-by-turn guidance on the instrument cluster and the HUD the way the built-in navigation does. **Version 1.2.0 has passed the tests on a PC and has not been driven yet. 1.1.3 has been driven once each in a Kia K7 Premier (CarPlay) and a Hyundai Sonata Hybrid (Android Auto), 1.1.2 once for two minutes and 1.1.1 twice in the K7, 1.1.0 once in a Kia Niro Plug-in Hybrid and three times in the Sonata (Android Auto). 1.0.2, 1.0.3 and 1.0.99 have been driven once each in a Kia K7 Premier (CarPlay, short drives) and 1.0.1 once with Android Auto. 0.4.2 has been driven once each in the K7 and a Kia Niro Plug-in Hybrid (Android Auto), and one owner reports a drive of about five minutes in a Kia Sorento Hybrid.** Start the guidance after CarPlay has connected: one started before does not reach the car. It cannot be installed together with ccNC Gen5W LivePatch or `korea.onephone`, whose function is part of 1.2.0. The install of 0.3.4 stopped on a car with firmware V040; 0.4.0 has a fix for that, and 0.4.2 is reported to install and work on a Sorento Hybrid with V040; see the [car list](docs/cars.md) (Korean). Guidance may be wrong, so always follow the road and its signs. It was made by vibe coding: the owner directs and approves, and an AI (Claude) writes the code. Use it at your own risk. Installing HMG-API 1.1.0 alongside it is not recommended: with `projection.carplay-aa` 1.0.27 present, installing or uninstalling HMG-API can stop halfway ([#477](https://github.com/Open-HMG/HMG-API/issues/477)). Licensed under AGPL-3.0; the map data in the install file is © OpenStreetMap contributors, under the ODbL. See [NOTICE.md](NOTICE.md) for the projects it builds on.

</details>
