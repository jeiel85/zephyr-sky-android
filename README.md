# Zephyr Sky

<p align="center">
  <img src="website/assets/feature_1024x500.png" alt="Zephyr Sky feature graphic" width="900">
</p>

**Zephyr Sky**는 화면 전체가 그 순간의 하늘인 Android 날씨 앱입니다. 해와 달의 높이, 구름의 두께, 비와 눈의 세기, 바람, 미세먼지, 쌓인 눈까지 예보대로 그려지고, 손가락으로 밀면 어제부터 열흘 뒤까지 시간이 흐릅니다. 광고와 계정, 분석 도구가 없습니다.

공개 페이지: <https://jeiel85.github.io/zephyr-sky-android/>
개인정보 처리방침: <https://jeiel85.github.io/zephyr-sky-android/privacy-policy.html>
최신 릴리즈: <https://github.com/jeiel85/zephyr-sky-android/releases/latest>

## 주요 기능

- **살아 있는 풍경**: 골짜기 마을, 바닷가, 도시, 강가 네 곳. 부피 구름, 노을, 별과 달의 모양, 비·눈·안개·번개, 비 갠 뒤 무지개, 밤에 켜지는 창문, 네 철의 나무
- **시간 돌리기**: 화면을 밀면 예보를 따라 하루가 흐릅니다. 재생 단추는 하루를 이어서 보여 줍니다.
- **한 문장 날씨**: "오후 4시쯤부터 비가 와요"처럼 지금 알아야 할 것 한 가지를 먼저 말합니다.
- **자세히 보기**: 나갈 때와 들어올 때의 날씨와 옷차림, 10일 예보, 미세먼지(환경부 등급 기준), 바람·습도·자외선, 해와 달
- **장소**: 국내 시·군·구와 주요 동네는 앱에 든 목록에서 찾고, 해외 도시는 Open-Meteo 지명 검색으로 찾습니다. 여러 곳을 저장하고 곳마다 풍경을 고를 수 있습니다.
- **위젯**: 앱과 같은 풍경을 지금 날씨로 그린 홈 화면 위젯
- **알림(선택)**: 아침 날씨, 비나 눈이 오기 전, 내일 크게 달라질 때. 모두 꺼진 채로 시작합니다.
- **보내기**: 지금 보는 하늘을 그림 한 장으로 공유

## 개인정보와 권한

| 권한 | 쓰는 때 |
|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | 예보를 받을 때 |
| `ACCESS_COARSE_LOCATION` | "현재 위치"를 눌렀을 때만 묻습니다. 좌표는 소수 둘째 자리(약 1km)로 줄여 보냅니다. |
| `POST_NOTIFICATIONS` | 알림을 켤 때만 묻습니다. |
| `RECEIVE_BOOT_COMPLETED` | 켜 둔 알림을 휴대폰을 다시 켠 뒤에도 이어 갑니다. |

날씨와 대기질은 좌표를, 해외 도시 검색은 입력한 이름을 Open-Meteo에 보냅니다. 장소 목록과 설정, 받아 둔 예보는 기기 안에만 있고 백업에서 뺍니다. 자세한 내용은 [개인정보 처리방침](PRIVACY_POLICY.md)에 있습니다.

## 구조

MVVM으로 나눕니다. 화면 하나와 저장소 몇 개뿐이라 유스케이스나 DI 층은 두지 않았고, 날씨 계산과 장면 계산은 안드로이드 화면 없이 시험할 수 있게 떼어 냈습니다.

| 폴더 (`app/src/main/java/com/jeiel/zephyr_sky/`) | 책임 |
|---|---|
| `weather/` | 예보 읽기, 해와 달의 자리, 날씨를 말로 옮기기. 순수 계산 |
| `scene/` | 예보를 장면 값(`SceneState`)으로 바꾸고 OpenGL ES 3.0으로 그리기 |
| `data/` | 장소 목록·검색, 예보 받기와 보관, 설정, 현재 위치 |
| `ui/` | Compose 화면(첫 화면, 자세히, 장소, 설정)과 시간 다이얼 |
| `notify/`, `widget/` | 알림 글과 예약, 홈 화면 위젯 |
| `SkyViewModel.kt`, `MainActivity.kt`, `Share.kt` | 상태와 흐름, 화면 이어 붙이기, 그림 보내기 |

```text
app/src/main/assets/scene/   셰이더와 풍경 그림
app/src/main/assets/places.tsv  국내 지명 목록
tools/scene/                 풍경 그림 오리기(plate.py), PC에서 셰이더 미리 보기(preview.py)
tools/places/                지명 목록 만들기
website/                     GitHub Pages 소개 페이지와 개인정보 처리방침
play_store/                  스토어 그림, 문구, 출시 노트
docs/releases/               GitHub 릴리스 노트
```

기기 성능에 따라 그리는 품질을 네 단계로 낮추며, 가만히 볼 때는 초당 30장, 손가락으로 돌릴 때는 60장으로 그립니다.

### 풍경 고치기

`tools/scene/preview.py`는 앱과 같은 셰이더를 헤드리스 Chrome으로 그립니다.

```powershell
python tools/scene/preview.py out.png 432x960 scene:coast,day:0.95,cloud:0.4 scene:city,day:1.25,snow:0.6,white:1
```

풍경 그림은 하늘 자리를 `#FF00FF`로 비워 그린 뒤 `python tools/scene/plate.py <그림 폴더> <이름>`으로 오려 넣습니다.

## 로컬 실행

Android Studio에서 이 저장소를 열고 Android SDK 경로가 잡혀 있는지 확인합니다. 환경변수가 없다면 `local.properties`에 SDK 경로를 지정할 수 있습니다.

```properties
sdk.dir=C:\\Users\\<USER>\\AppData\\Local\\Android\\Sdk
```

명령줄에서 실행할 수 있는 기본 검증:

```powershell
.\gradlew.bat test
.\gradlew.bat lint
.\gradlew.bat assembleDebug
```

릴리즈 빌드에는 업로드 키스토어와 관련 환경변수가 필요합니다. 자세한 절차는 [DEPLOYMENT.md](DEPLOYMENT.md)를 참고하세요.

## 릴리스

버전 태그 `vX.Y.Z`를 push하면 GitHub Actions 워크플로 두 개가 같은 태그로 함께 돌며, 하는 일은 겹치지 않습니다.

| 워크플로 | 하는 일 | 비밀값 |
|---|---|---|
| `.github/workflows/release.yml` | 시험 → 서명 APK로 GitHub Release 생성(AAB는 릴리스에 올리지 않음) | 저장소 Secrets `RELEASE_*` |
| `.github/workflows/play-release.yml` | 시험 → AAB 빌드 → 업로드 키 SHA-256 확인 → Play 비공개 테스트(`alpha`) 트랙에 업로드 → 트랙 상태 출력 | GitHub 환경 `play`의 Secrets |

- `play-release.yml`은 환경 `play`(브랜치 `main`·태그 `v*`만 허용)를 씁니다. 이 환경에는 필수 검토자가 없어 **태그를 밀면 승인 없이 바로 Play 비공개 테스트에 올라갑니다.**
- 출시 노트는 `play_store/release_notes/vX.Y.Z.txt`의 `<ko-KR>`·`<en-US>` 절(언어당 500자 이내)을 씁니다. 파일이 없거나 태그 버전이 `app/build.gradle.kts`의 `versionName`과 다르면 올리기 전에 멈춥니다. versionCode는 `app/build.gradle.kts`의 값을 그대로 씁니다.
- Actions 화면에서 `Play release`를 손으로 돌릴 수도 있습니다(`version` 입력). `dry_run`을 켜면 빌드·서명 확인·트랙 조회까지만 하고 올리지 않습니다.
- **Play 업로드는 이 워크플로가 맡습니다.** 같은 버전을 로컬(`scripts/export-play-store-release.ps1`로 만든 파일을 Play Console에 직접 올리기, 또는 `play-publish` 스킬)로 또 올리지 않습니다. 같은 versionCode는 Play가 거부하므로 두 번째 업로드는 실패합니다. CI가 실패했을 때만 로컬 업로드로 대신합니다.
- `tools/play-publish.ps1`은 전역 `play-publish` 스킬 스크립트의 복사본입니다(리눅스용 keytool 경로만 다름). 고칠 때는 원본과 함께 맞춥니다.

## GitHub Pages

랜딩 페이지는 `website/` 디렉터리에서 관리하며, `.github/workflows/pages.yml`이 GitHub Pages로 배포합니다.

```text
https://jeiel85.github.io/zephyr-sky-android/
```

Play Store 개인정보 처리방침 URL:

```text
https://jeiel85.github.io/zephyr-sky-android/privacy-policy.html
```

## Play Store 준비물

Play Console 등록용 초안과 그래픽 에셋은 아래 위치에 있습니다.

- 앱 아이콘: `play_store/assets/icon_512.png` (512 x 512)
- 피처 그래픽: `play_store/assets/feature_1024x500.png` (1024 x 500)
- 스크린샷: `play_store/assets/screenshots/*.png` (1080 x 1920)
- 등록 입력 문서: `play_store/listing/PLAY_CONSOLE_INTAKE.md`
- 개인정보 처리방침: `PRIVACY_POLICY.md`, `website/privacy-policy.html`

스토어 그림은 실제 앱 화면과 같은 셰이더로 만듭니다.

```powershell
python tools/store/shots.py
```

## 자료와 라이선스

- 날씨·대기질·해외 지명: [Open-Meteo](https://open-meteo.com) (CC BY 4.0, 무료 API는 비상업용)
- 글꼴: Pretendard (SIL OFL 1.1, `app/src/main/assets/licenses/`)
- 소스 코드: 저장소의 `LICENSE`를 따릅니다.
