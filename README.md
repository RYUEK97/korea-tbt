<p align="center"><img src="dev/package/files/icon.png" width="128" alt="Korea TBT 아이콘"></p>

# Korea TBT

카플레이와 안드로이드 오토의 길안내를 현대, 기아, 제네시스 Gen5W의 **계기판과 HUD에 순정 내비처럼** 보여 주는 [NEMESIS](https://github.com/xwtk/hmg_nemesis) 패키지입니다.

> [!WARNING]
> **0.0.2는 시험판이고, 이 판은 아직 어떤 차에서도 확인하지 않았습니다.** 바탕이 된 개인용 판을 K7 한 대에서 썼습니다. 안드로이드 오토는 PC 시험만 했습니다. 순정 앱의 동작을 바꾸는 패키지이며, 설치와 사용의 책임은 설치하는 분에게 있습니다.

[설치](docs/install.md) · [설정](docs/settings.md) · [기록과 개인정보](docs/privacy.md) · [바뀐 내용](CHANGELOG.md) · [빌드](docs/build.md) · [참여하기](CONTRIBUTING.md)

## 하는 일

```mermaid
flowchart LR
    P["폰의 내비 앱"] -->|"카플레이 · 안드로이드 오토"| K["Korea TBT<br>(헤드유닛)"]
    M["차에 있는 순정 지도<br>(읽기만 함)"] -->|"옆길 · 지하차도 · 고가"| K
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
| 등록한 폰만 무선 연결 (내 폰만 카플레이) | 됨 | 안 됨 |

표의 "됨"은 PC 시험까지 마쳤다는 뜻입니다. 차에서 확인한 범위는 아래 "확인한 차"에 있습니다.

고속도로 갈림 확대 그림은 차 지도가 갈림을 모르면 폰의 차로 안내로 고릅니다. 이때는 실제 갈림의 모양이 아니라 비슷한 대표 그림입니다.

폰을 차에 연결하는 일은 맡지 않습니다. 연결은 `projection.carplay-aa`와 `wireless.projection`이 합니다.

## 확인한 차

| 차 | 헤드유닛 펌웨어 | 카플레이 | 안드로이드 오토 | 차 지도 |
| --- | --- | --- | --- | --- |
| 기아 K7 프리미어 (국내형) | V039 260902 | 바탕이 된 판(1.8.0까지)을 차에서 확인, 0.0.2는 확인 전 | 확인 전 | 바탕이 된 판을 차에서 확인 |

다른 차에도 설치할 수 있지만 시험용입니다. 써 보셨다면 [차에서 써 본 결과](../../issues/new?template=car-report.yml)를 남겨 주세요. 확인되면 이 표에 넣습니다.

차가 확인한 것과 다르면 이렇게 됩니다.

| 다른 것 | 결과 |
| --- | --- |
| 순정 앱에서 고칠 자리 | **설치가 멈추고 아무것도 바뀌지 않습니다** |
| 지도 엔진 파일 | 차 지도 없이 폰의 정보만으로 안내합니다 |
| 아이폰 연결 라이브러리 (`libiap2session.so`) | 카플레이 차로 안내만 빠집니다 |

## 빠른 설치

NEMESIS 1.18.0 이상과 `projection.carplay-aa`가 필요합니다.

1. Turn-by-Turn, K7 TBT, Enhanced Phone Projection 3.x가 있으면 먼저 지우고 헤드유닛을 다시 켭니다.
2. [Releases](../../releases)에서 USB 설치 zip을 받아 USB 맨 위에 풀고 NEMESIS에서 설치합니다.
3. 헤드유닛을 다시 켭니다.

자세한 순서, 지우는 법, 문제가 생겼을 때 할 일은 [설치 안내](docs/install.md)에 있습니다.

## 알려진 한계

- 네이버 지도로 가장 많이 시험했습니다. 카카오내비와 TMAP은 실제 주행 기록으로 시험하지 못했습니다.
- 갈림 바로 뒤에 지하차도 갈림이 또 있으면 1 km 밖에서 틀린 지하차도 그림이 나올 수 있습니다. 1 km 안쪽에서 바로잡힙니다.
- 회전이 바뀐 뒤에도 폰이 지난 회전의 거리를 2초 넘게 보내면, 잠시 그 거리가 새 회전의 거리로 나올 수 있습니다.
- 차 지도가 없는 차에서 고속도로 갈림 그림이 뜰 때 차로 글자가 1초쯤 함께 남을 수 있습니다.
- 거리 보정과 회전 각도 보내기는 AR HUD가 있는 차에서 확인하지 않았습니다.

## 기록과 개인정보

주행 기록과 시스템 로그는 **꺼진 채로 시작하고, 어디로도 저절로 보내지 않습니다.** 켜면 지나간 길이 남으니 받은 파일을 공개된 곳에 올리지 마세요. 자세한 내용은 [기록과 개인정보](docs/privacy.md)에 있습니다.

## 라이선스와 출처

[AGPL-3.0](LICENSE)입니다. xwtk, StopDragon과 VysseCodes, seogaemo, ch0iiih, BeegSchmooze, Open-HMG, lunenk의 프로젝트에서 코드를 가져왔습니다. 무엇을 어디서 가져왔는지는 [NOTICE.md](NOTICE.md)에 있습니다.

현대자동차, 기아, 제네시스, Apple, Google과 관계가 없는 비공식 패키지입니다.

<details>
<summary>English summary</summary>

Korea TBT is a [NEMESIS](https://github.com/xwtk/hmg_nemesis) package for Korean-market Hyundai, Kia and Genesis Gen5W head units. It shows CarPlay and Android Auto turn-by-turn guidance on the instrument cluster and the HUD the way the built-in navigation does. Version 0.0.2 is a test release: this build has not been checked in any car yet, and Android Auto has only been tested on a PC. Use it at your own risk. Licensed under AGPL-3.0; see [NOTICE.md](NOTICE.md) for the projects it builds on.

</details>
