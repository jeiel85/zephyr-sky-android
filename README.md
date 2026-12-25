# Zephyr Sky

<p align="center">
  <img src="website/assets/feature_1024x500.png" alt="Zephyr Sky feature graphic" width="900">
</p>

**Zephyr Sky**는 도시명 검색 또는 선택형 현재 위치로 실시간 날씨, 시간별 예보, 대기질 정보를 정제된 그라데이션 UI에 담아 보여주는 Android 날씨 앱입니다. Kotlin, Jetpack Compose, Material 3 기반으로 작성되었고, Open-Meteo의 무료 API를 사용합니다.

공개 페이지: <https://jeiel85.github.io/zephyr-sky-android/>
개인정보 처리방침: <https://jeiel85.github.io/zephyr-sky-android/privacy-policy.html>
최신 릴리즈: <https://github.com/jeiel85/zephyr-sky-android/releases/latest>

## 앱 정체성

Zephyr Sky는 과도한 정보와 광고를 걷어낸 **미니멀 날씨 도구**를 지향합니다. 다크 톤의 별빛 배경, 부드러운 날씨 애니메이션, 큰 현재 기온, 짧은 시간별 예보, 대기질 리포트를 중심에 두어 오늘의 외출 판단을 빠르게 돕습니다.

## 주요 기능

- 도시명 검색 및 선택형 현재 위치 기반 현재 날씨 조회
- Open-Meteo Forecast / Geocoding / Air Quality API 연동
- 현재 기온, 체감 온도, 습도, 바람, 구름량, 일출/일몰 표시
- 3시간 간격 시간별 예보 카드
- PM10, PM2.5, 유럽 AQI 기반 대기질 리포트
- 섭씨/화씨 전환
- 라이트, 다크, 시스템 자동 테마
- 선택형 현재 기온 알림(앱을 열거나 새로고침할 때의 기온을 알림창에 고정, 백그라운드 갱신 없음)
- 마지막 도시 또는 현재 위치 좌표와 앱 설정의 로컬 저장

## 개인정보와 권한

현재 빌드는 사용자가 현재 위치 버튼을 누를 때만 대략적인 위치 권한을, 현재 기온 알림을 켤 때만 알림 권한을 요청합니다. 카메라, 연락처, 마이크, 광고 ID는 사용하지 않습니다.

앱 권한:

- `INTERNET`: Open-Meteo API 조회
- `ACCESS_NETWORK_STATE`: 네트워크 상태 확인
- `ACCESS_COARSE_LOCATION`: 사용자가 선택한 경우 현재 위치 기반 날씨 조회
- `POST_NOTIFICATIONS`: 사용자가 켠 경우 현재 기온 알림 표시

사용자가 입력한 도시명은 날씨 조회를 위해 Open-Meteo Geocoding API로 전송됩니다. 현재 위치 선택 시 기기에서 확인한 대략적인 좌표를 Open-Meteo Forecast / Air Quality API 조회에 사용합니다. 마지막 도시 또는 위치 좌표, 테마, 단위, 알림 설정은 기기 내부 SharedPreferences에 저장되며, Android 백업과 기기 간 전송 대상에서 제외됩니다.

## 기술 스택

| 영역 | 사용 기술 |
|---|---|
| Platform | Android Native |
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Architecture | MVVM |
| Network | Retrofit, OkHttp, Moshi |
| Weather Data | Open-Meteo Forecast, Geocoding, Air Quality |
| Local Settings | SharedPreferences |
| Test | JUnit 4, Robolectric, Roborazzi |
| Build | Gradle Kotlin DSL, Version Catalogs |
| CI/CD | GitHub Actions |

## 저장소 구조

```text
app/                         Android 앱 소스
app/src/main/java/...        Kotlin + Compose UI / Repository / API 모델
app/src/main/res/            Android 리소스와 런처 아이콘
art/                         런처 아이콘 원본 그림 (1024 px, 512 px)
website/                     GitHub Pages 랜딩 페이지와 개인정보 처리방침
play_store/assets/           Play Store 아이콘, 피처 그래픽, 스크린샷
play_store/listing/          Play Console 등록용 입력 문서
docs/releases/               GitHub Release 본문용 릴리즈 노트
scripts/                     릴리즈/스토어 보조 스크립트
```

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

- `play-release.yml`은 환경 `play`(브랜치 `main`·태그 `v*`만 허용)를 쓰므로 실행마다 jeiel85가 Actions 화면에서 승인해야 진행됩니다.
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

그래픽 에셋은 필요할 때 아래 스크립트로 재생성할 수 있습니다.

```powershell
python scripts/generate_assets.py
```
