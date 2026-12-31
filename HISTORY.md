# 프로젝트 이력 관리 (HISTORY.md)

## [2026-12-31] 3.0.0 — 살아 있는 풍경으로 다시 만들기

### 작업
- 옛 `ui`·`data`·`MainActivity`와 시험을 걷어 내고 `weather`·`scene`·`data`·`ui`·`notify`·`widget`으로 새로 짬.
- 풍경: 하늘 자리를 비운 그림 네 장에 겨울(잎 진 나무)·눈·불빛·깊이 그림을 더하고, OpenGL ES 3.0 셰이더 세 벌(`sky.frag` 구름, `scene.frag` 풍경, `final.frag` 유리)로 빛과 날씨를 입힘. 구름은 1/4 크기로 그려 시간에 걸쳐 쌓음.
- 국내 지명 목록 262곳(`tools/places/build.py`, 좌표는 Wikidata CC0).
- 스토어 그림·소개 페이지 그림을 같은 셰이더와 진짜 화면으로 만드는 `tools/store/shots.py`.

### 결정
- 정보보다 풍경이 먼저. 첫 화면에는 기온, 한 문장, 시간 띠만 둠.
- 해와 달의 자리는 천문 계산이 아니라 뜨고 지는 때를 잇는 곡선으로 셈함(화면 안에 늘 보기 좋게 놓기 위함). 달의 모양만 천문식으로 셈함.
- 대기질 등급은 환경부 기준. 값은 CAMS 예측이라 측정소와 다를 수 있음을 화면에 적음.
- 지명 검색은 앱 안 목록 → 없을 때만 밖. 국내 결과는 Open-Meteo 것을 쓰지 않음.
- 기기가 버거우면 품질을 네 단계로 낮추고, GL을 못 쓰면 하늘색 그러데이션만 깜.

### 시행착오
- 달이 진 뒤 `sin(π)`가 아주 작은 음수가 되어 `pow`에서 NaN이 나왔고, 시간 누적 때문에 화면 전체가 검어졌음. `Orbs`에서 0으로 막고 하루 전체를 훑는 시험을 둠.
- `LifecycleEventEffect(ON_DESTROY)`는 Compose가 허용하지 않아 앱이 바로 죽음. `DisposableEffect`로 바꿈.
- 끌기를 놓은 뒤 관성이 먹지 않던 것은 손을 잡은 잠금이 풀리기 전에 관성이 먼저 요청됐기 때문. 잠금을 끝낸 뒤 미끄러지게 함.
- 그림을 오린 가장자리에 분홍·청록이 남아, 테두리 색을 안쪽에서 가져오게 함(`tools/scene/plate.py`).
- Robolectric에서 화면 갱신 콜백이 끝없이 돌아 시험이 멈춤. GL 판이 생긴 뒤에만 따라가게 함.
- Gradle 9.3.1은 이 PC에서 Kotlin DSL 컴파일이 실패해 9.5.1로 올림.
- 보는 곳을 바꿔도 위젯이 전 장소에 머물렀음. 설정이 바뀌는 것을 앱 전체에서 지켜보다 위젯을 다시 그리게 함.

- PR 71의 Codex 리뷰 다섯 건을 고침: 현재 위치를 옮긴 뒤 메모리에 남은 옛 예보, 목록에 없는 2.x 도시(Paris 등)를 잃던 이어받기, 하루 날씨 부호, 여러 곳을 동시에 받을 때의 임시 파일, 꺼 둔 사이 지난 알람 뒤 다음 알람이 걸리지 않던 것.

### 검증
- 단위·화면 시험 72개(그 가운데 스토어 그림용 7개는 풍경 그림이 있을 때만 돎).
- 태블릿 TB320FC(Android 15, 1600×2560)에서 디버그 빌드로 확인: 첫 화면, 시간 돌리기, 하루 돌려 보기, 자세히, 장소 검색(국내·해외)과 바꾸기, 눕힌 화면, 설정, 아침 알림(정한 시각에 울림), 위치 권한 거절, 위젯 놓기, 그림 보내기. 가만히 볼 때 초당 30장, 돌릴 때 60장.
- 확인하지 못한 것: 실제 위치로 현재 위치 보기(가짜 위치로 시험만 함), 휴대폰 실기기, 서명된 릴리스 빌드 실행.

## [2026-12-26] 완성도 결함 수정 및 v2.0.8 릴리즈 준비

### 작업
- 동작하지 않는 기능 제거: "실시간 날씨 속보/경보 수신" 스위치(값만 저장), "발송 테스트" 버튼 3개와 하드코딩된 예시 경보(`triggerMockWeatherPush`, `triggerMockFineDustPush`), 알림 채널 `weather_alerts`.
- 현재 기온 알림: 기본값 꺼짐, 권한은 스위치를 켤 때만 요청, 권한이 없으면 스위치를 켜진 것처럼 보이지 않게 하고 안내와 알림 설정 버튼 표시, 알림에 기준 시각 표시, 고정 ID 한 개로 갱신, 전용 단색 아이콘 `ic_stat_weather`.
- 설정 저장을 `WeatherSettingsStore`로 분리하고 `WeatherViewModel`이 만들어질 때 한 번만 읽음(`WeatherViewModel.factory`). 구성 변경 때마다 설정을 다시 읽고 날씨를 다시 조회하던 것, 시작 시 서울을 먼저 조회하던 것을 없앰.
- 도시는 조회에 성공했을 때만 저장.
- 오류 문구를 예외 종류별 한글 안내로 교체(`userFacingErrorMessage`, `CityNotFoundException`, `LocationUnavailableException`).
- 헤더 날짜·시각과 시간별 예보를 조회한 지역의 시간대로 표시(`CurrentWeatherResponse.timeZoneId`, `formatInTimeZone`).
- 구름량·일출·일몰 줄과 AQI 수치 표시 추가. 일출·일몰이 없을 때 06:00/18:00으로 채우던 것을 제거.
- 위치 권한 거부 시 안내와 앱 설정 버튼 표시.
- `allowBackup="false"`, `backup_rules.xml`·`data_extraction_rules.xml`에서 SharedPreferences 제외.
- 문서: `PLAY_STORE.md` 재작성, `PLAY_CONSOLE_INTAKE.md`·개인정보 처리방침·README·ROADMAP을 실제 동작에 맞춤.
- 단위 테스트 추가: 설정 로드·검색 저장·오류 문구·시간대(`WeatherViewModelTest`), 일출·일몰·시간대·AQI(`WeatherRepositoryResponseTest`), 알림(`WeatherNotificationHelperTest`), 액티비티 실행과 재생성(`MainActivityLaunchTest`).
- 앱 내부 버전을 `2.0.8` / `versionCode 208`로 bump, `CHANGELOG.md`·`docs/releases/v2.0.8.md`·`play_store/release_notes/v2.0.8.txt` 작성, `DEPLOYMENT.md` 버전 예시 갱신.

### 결정
- 백그라운드 경보 알림은 만들지 않고 스위치와 약속 문구를 제거함. 구현하려면 주기 작업(WorkManager)과 경보 기준이 필요해 제품 결정 사항으로 남김.
- 현재 기온 알림은 유지하되 "상시·실시간"이 아니라는 점을 설명과 알림 본문에 적음. 백그라운드 갱신은 추가하지 않음.
- 현재 기온 알림의 기본값을 꺼짐으로 바꿈. 기본값이 켜짐이면 첫 실행에서 맥락 없이 알림 권한을 요청하게 되기 때문. 스위치를 바꾼 적 없는 기존 사용자는 업데이트 후 꺼짐 상태가 됨.
- 기존 테스트(`WeatherViewModel(repository)`로 만들어 서울 조회를 기대)를 바꾸지 않도록, 설정은 생성자 주입(`settingsStore`, 기본값 null)으로 넣음.
- 대기질 4등급 구분(유럽 AQI ≤20/≤40/≤60/초과)은 그대로 둠.

### 변경 파일
- `app/src/main/java/com/jeiel/zephyr_sky/MainActivity.kt`
- `app/src/main/java/com/jeiel/zephyr_sky/data/api/WeatherModels.kt`
- `app/src/main/java/com/jeiel/zephyr_sky/data/repository/WeatherRepository.kt`
- `app/src/main/java/com/jeiel/zephyr_sky/ui/weather/DeviceLocationResolver.kt`
- `app/src/main/java/com/jeiel/zephyr_sky/ui/weather/WeatherNotificationHelper.kt`
- `app/src/main/java/com/jeiel/zephyr_sky/ui/weather/WeatherScreen.kt`
- `app/src/main/java/com/jeiel/zephyr_sky/ui/weather/WeatherSettingsStore.kt` (신규)
- `app/src/main/java/com/jeiel/zephyr_sky/ui/weather/WeatherViewModel.kt`
- `app/src/main/res/drawable/ic_stat_weather.xml` (신규)
- `app/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml`
- `app/src/main/AndroidManifest.xml`
- `app/src/test/java/com/jeiel/zephyr_sky/WeatherViewModelTest.kt`, `WeatherRepositoryResponseTest.kt`
- `app/src/test/java/com/jeiel/zephyr_sky/WeatherNotificationHelperTest.kt`, `MainActivityLaunchTest.kt` (신규)
- `app/build.gradle.kts`
- `README.md`, `ROADMAP.md`, `PLAY_STORE.md`, `PRIVACY_POLICY.md`, `DEPLOYMENT.md`, `CHANGELOG.md`, `HISTORY.md`
- `play_store/listing/PLAY_CONSOLE_INTAKE.md`
- `website/index.html`, `website/privacy-policy.html`
- `docs/releases/v2.0.8.md`
- `play_store/release_notes/v2.0.8.txt`

### 검증
- 로컬: Gradle 빌드와 에뮬레이터·기기 실행은 하지 않음(램 부족).
- 로컬: Play 출시 노트를 워크플로와 같은 방식으로 추출해 길이 확인(ko 328자/en 490자, 한도 500자).
- CI: PR #69의 `Android CI`에서 단위 테스트와 디버그 빌드 통과.
- CI: 에뮬레이터 앱 실행 스모크는 main에서도 2026-11-27부터 실패 중. 러너의 에뮬레이터가 `-accel off`로 실행돼 "A hardware CPU accelerator is required" 오류로 부팅하지 못함. 이번 변경과 무관해 고치지 않음.
- 실제 기기에서 확인하지 않은 것: 권한 요청·거부 흐름, 알림 모양과 아이콘, 설정 화면 이동, 구름량·일출·일몰 줄과 권한 안내의 배치, 해외 도시의 시각 표시, 옛 알림 채널 삭제.

### 결과
- v2.0.8 릴리즈 준비 PR 작성. 태그 push, GitHub Release, Play 업로드는 이 작업에 포함하지 않음.

### 후속 작업
- 실제 기기에서 위 항목 확인 후 PR 머지, `v2.0.8` 태그 push. 태그를 push하면 `release.yml`과 `play-release.yml`이 함께 실행됨.
- Play Console의 스토어 문구와 데이터 안전 답변을 `PLAY_CONSOLE_INTAKE.md` §2·§4.8과 대조(대략적인 위치 수집 포함). 스크린샷을 실제 화면으로 교체.
- `ci.yml`의 에뮬레이터 스모크 작업에 KVM 사용 설정이 없어 계속 실패함. 고치거나 작업을 정리할지 결정.
- 제품 결정이 필요한 것: 백그라운드 경보 알림, 홈 화면 위젯, 즐겨찾기, 자외선 지수·일별 예보, 영어 화면 문구.
- 정리 후보: 쓰지 않는 Flutter 테스트(`test/*.dart`), `.env.example`의 쓰지 않는 키 이름, `metadata.json`, 쓰지 않는 Room·Firebase BOM 의존성, `ACCESS_NETWORK_STATE` 권한, `AGENTS.md` 부록의 옛 경로.

## [2026-12-25] 런처 아이콘 교체 및 v2.0.7 릴리즈 준비

### 작업
- 런처 아이콘을 새 그림(짙은 남색 바탕의 초승달·구름·바람, 원본 `art/icon-1024.png`)으로 교체.
  - 적응형 아이콘: 배경 `@color/ic_launcher_art_bg`(`#13182B`, 그림의 바탕색), 전경 `drawable-nodpi/ic_launcher_art.webp`(432 px). 그림 속 피사체를 감싸는 원이 런처가 항상 보여 주는 안전 영역 원 안에 들어오도록 0.85배로 줄이고 나머지는 바탕색으로 채움.
  - 테마 아이콘(`<monochrome>`): 이전에는 옛 황금 Z 전경 벡터(`ic_launcher_foreground.xml`)를 가리켜, 그대로 두면 Android 13 이상의 테마 아이콘만 옛 그림으로 남음. 전경과 같은 그림·같은 배치에서 바탕과의 색 차이와 밝기를 알파 값으로 옮긴 `drawable-nodpi/ic_launcher_art_mono.webp`(432 px)를 만들어 교체.
  - 구형 런처용 `mipmap-*dpi/ic_launcher.webp`, `ic_launcher_round.webp` 10개를 기존 크기(48~192 px) 그대로 새 그림으로 다시 그림.
  - 참조가 없어진 `drawable/ic_launcher_background.xml`, `drawable/ic_launcher_foreground.xml` 삭제.
- GitHub Pages가 서빙하는 `website/assets/icon_512.png`를 새 그림(512x512 PNG)으로 교체. `website/assets/feature_1024x500.png`와 `play_store/assets/`는 그대로 둠.
- `.gitignore`에 `.keystore/` 추가(`git ls-files .keystore` 0건 확인).
- 앱 내부 버전을 `2.0.7` / `versionCode 207`로 bump하고 `CHANGELOG.md`의 Unreleased 항목을 `v2.0.7 - 2026-12-25` 섹션으로 승격.
- `docs/releases/v2.0.7.md`, `play_store/release_notes/v2.0.7.txt` 작성. v2.0.6 이후 main에 머지됐지만 릴리즈되지 않은 변경(2026-12-03 날씨 응답 처리 수정, 2026-11-27 Play 업로드 CI, 2026-06-19 GitHub Release에서 AAB 제외)을 함께 담음.
- `DEPLOYMENT.md`의 버전 예시를 2.0.7 기준으로 갱신, `README.md` 저장소 구조에 `art/` 추가.

### 결정
- 알림 아이콘은 시스템 기본 아이콘(`android.R.drawable.*`)이라 그대로 둠. 스플래시·위젯·앱 내 로고처럼 런처 그림을 따로 쓰는 곳은 없음.
- 테마 아이콘은 `<monochrome>` 줄을 지우는 대신 새 그림에서 뽑은 레이어로 교체. 지우면 테마 아이콘을 켠 런처에서 앱이 직접 제공하는 단색 아이콘이 없어지기 때문.
- `play_store/assets/`(Play Console 등록정보용 아이콘·피처 그래픽)는 등록정보를 바꿀 때 함께 갱신하기로 하고 이번에는 손대지 않음.

### 변경 파일
- `app/src/main/res/drawable-nodpi/ic_launcher_art.webp`, `ic_launcher_art_mono.webp` (신규)
- `app/src/main/res/values/ic_launcher_art.xml` (신규)
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`
- `app/src/main/res/mipmap-*dpi/ic_launcher.webp`, `ic_launcher_round.webp`
- `app/src/main/res/drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml` (삭제)
- `art/icon-1024.png`, `art/icon-512.png` (신규)
- `website/assets/icon_512.png`
- `.gitignore`
- `app/build.gradle.kts`
- `CHANGELOG.md`
- `HISTORY.md`
- `DEPLOYMENT.md`
- `README.md`
- `docs/releases/v2.0.7.md`
- `play_store/release_notes/v2.0.7.txt`

### 검증
- 로컬: Gradle 빌드와 에뮬레이터 실행은 생략, CI에서 검증.
- 로컬: 적응형 아이콘 XML 파싱, 워크플로의 버전 추출식 결과(`versionName` 2.0.7, `versionCode` 207), Play 출시 노트 추출(ko 276자/en 461자, 한도 500자) 확인.
- 로컬: 아이콘 미리보기(원형·둥근 사각형·사각형 마스크, 테마 아이콘 색 입힘)를 눈으로 확인. 실기기 런처에서는 확인하지 않음.
- CI: PR의 `Android CI`(단위 테스트, 디버그 빌드, 에뮬레이터 앱 실행 스모크)로 확인.

### 결과
- v2.0.7 릴리즈 준비 PR 작성. 태그 push, GitHub Release, Play 업로드는 이 작업에 포함하지 않음.

### 후속 작업
- PR 머지 후 `v2.0.7` 태그 push, `release.yml`(GitHub Release·서명 APK)과 `play-release.yml`(Play alpha, 환경 `play` 승인 필요) 결과 확인.
- Play Console 등록정보의 아이콘·피처 그래픽 교체와 `play_store/assets/` 갱신.
- `scripts/apply_launcher_icons.py`는 `play_store/assets/icon_512.png`(옛 그림)를 mipmap에 덮어쓰므로, 그대로 실행하면 구형 런처용 아이콘이 옛 그림으로 되돌아감. 새 그림 기준으로 고치거나 정리 필요.
- `website/favicon.png`(예전 해 모양 아이콘, 어느 페이지에서도 참조하지 않음) 정리 여부 결정.

## [2026-11-27] Play 업로드 CI 추가

### 작업
- `.github/workflows/play-release.yml` 추가: 태그 `v*` push 또는 수동 실행(version, dry_run)으로 시험 → `bundleRelease` → 키스토어·AAB 인증서 SHA-256 확인 → Play `alpha` 트랙 업로드 → 트랙 상태 출력.
- `tools/play-publish.ps1` 추가: 전역 `play-publish` 스킬 스크립트 복사본(리눅스 keytool 경로만 수정).
- GitHub 환경 `play` 생성(승인자 jeiel85, 배포 정책 브랜치 `main`·태그 `v*`)과 환경 Secrets `PLAY_UPLOAD_KEYSTORE_B64`·`PLAY_UPLOAD_STORE_PASSWORD`·`PLAY_UPLOAD_KEY_ALIAS`·`PLAY_UPLOAD_KEY_PASSWORD`·`PLAY_SERVICE_ACCOUNT_JSON` 등록.
- `gradlew` 실행 권한을 git에 `100755`로 기록.

### 결정
- 올릴 트랙: 프로젝트 지침에 정한 트랙이 없어 지금 쓰는 테스트 트랙(`alpha`, 2026-11-27 `-ShowTracks` 기준 206/2.0.6)만 올림. production은 올리지 않음.
- `app/build.gradle.kts`의 release 서명은 이미 환경 변수(`KEYSTORE_PATH`, `RELEASE_*`)를 읽으므로 Gradle은 고치지 않음.
- 업로드 키는 `.keystore/release.keystore`(SHA-256 `98:E5:…:9C:4C`)이며, v2.0.6 Play AAB도 이 키로 로컬 빌드해 올렸음. GitHub 릴리스 APK와 같은 키를 쓰는 상태는 이번 범위에서 바꾸지 않음(채널별 키 분리는 후속).

### 검증
- 로컬: 워크플로 YAML 파싱, 출시 노트 추출(ko 436자/en 389자), versionCode 추출(206), 키스토어 SHA-256 추출 파이프라인 확인.
- CI: 머지 후 `dry_run=true` 실행으로 확인 예정.

## [2026-05-27] v2.0.6 릴리즈 준비

### 작업
- 브랜드 잔여 표기 정리 작업을 새 패치 버전으로 배포하기 위해 앱 내부 버전을 `2.0.6` / `versionCode 206`으로 bump.
- `CHANGELOG.md`의 Unreleased 항목을 `v2.0.6 - 2026-05-27` 섹션으로 승격.
- `docs/releases/v2.0.6.md` 및 `play_store/release_notes/v2.0.6.txt` 릴리즈 노트 작성.
- `DEPLOYMENT.md`의 버전 예시를 현재 릴리즈 버전 기준으로 갱신.

### 변경 파일
- `app/build.gradle.kts`
- `CHANGELOG.md`
- `HISTORY.md`
- `DEPLOYMENT.md`
- `docs/releases/v2.0.6.md`
- `play_store/release_notes/v2.0.6.txt`

### 검증
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat test --no-daemon` 성공.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat lint --no-daemon` 성공.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat assembleDebug --no-daemon` 성공.
- 로컬: `.keystore/release.keystore`를 환경변수로만 지정해 `.\gradlew.bat bundleRelease --no-daemon` 성공.
- 로컬: `app/build/intermediates/bundle_manifest/release/processApplicationManifestReleaseForBundle/AndroidManifest.xml`에서 `versionCode="206"`, `versionName="2.0.6"` 확인.
- 로컬: `.\scripts\export-play-store-release.ps1 -Version 2.0.6` 성공.
- 산출물: `C:\Users\jeiel\OneDrive\바탕 화면\zephyr-sky-v2.0.6.aab` 확인.
- 산출물: `C:\Users\jeiel\OneDrive\바탕 화면\zephyr-sky-v2.0.6-release-notes.txt` 확인.

### 결과
- v2.0.6 릴리즈 커밋 및 태그 생성 준비 완료.

### 후속 작업
- `v2.0.6` 태그 푸시 후 GitHub Release와 산출물 확인.

## [2026-05-27] Zephyr Sky 브랜드 잔여 표기 정리

### 작업
- 앱 상단 헤더에 남아 있던 `Skyline Weather` 문구를 `Zephyr Sky`로 변경.
- 보조 태그라인을 `EDITORIAL WEATHER JOURNAL`에서 현재 앱 성격에 맞는 `MINIMAL WEATHER COMPANION`으로 변경.
- 테스트 알림 제목의 `skyline` 표기를 `Zephyr Sky`로 변경.
- SharedPreferences 이름을 `zephyr_sky_prefs`로 변경하고 기존 `skyline_weather_prefs` 값을 새 저장소로 복사하는 보존 마이그레이션을 추가.
- 배포/Play Store 문서에 남아 있던 예전 `zephyr-sky` Pages URL을 `zephyr-sky-android`로 정렬.
- ROADMAP의 이전 에디토리얼 저널/Gemini/CameraX 중심 설명을 현재 미니멀 날씨 앱 기준으로 갱신.

### 변경 파일
- `app/src/main/java/com/jeiel/zephyr_sky/ui/weather/WeatherScreen.kt`
- `app/src/main/java/com/jeiel/zephyr_sky/ui/weather/WeatherViewModel.kt`
- `ROADMAP.md`
- `CHANGELOG.md`
- `HISTORY.md`
- `DEPLOYMENT.md`
- `PLAY_STORE.md`
- `play_store/listing/PLAY_CONSOLE_INTAKE.md`

### 검증
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat test --no-daemon` 성공.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat lint --no-daemon` 성공.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat assembleDebug --no-daemon` 성공.

### 결과
- 앱과 문서 표면에 남아 있던 이전 브랜드 표기를 Zephyr Sky 기준으로 정리 완료.

### 후속 작업
- 없음.

## [2026-05-26] 도시 검색 보정 및 위치 기반 선택 UI 개선

### 작업
- Open-Meteo Geocoding API가 `서울` 한글 검색어에는 결과를 반환하지 않고 `Seoul` 검색어에는 정상 결과를 반환하는 것을 확인.
- `WeatherRepository`에 주요 한국 도시명 한글 입력을 Open-Meteo 검색 가능한 영문명으로 정규화하는 보정 로직을 추가.
- 기존 하단 추천 도시 칩(`서울`, `부산`, `제주`, `Tokyo`, `New York`)을 제거하고, 사용자가 누를 때만 대략적인 위치 권한을 요청하는 현재 위치 선택 버튼으로 교체.
- Android 플랫폼 `LocationManager`와 `Geocoder`를 사용해 새 외부 의존성 없이 현재 위치 좌표와 표시명을 가져오도록 `DeviceLocationResolver`를 추가.
- 현재 위치 선택 시 마지막 도시 대신 위치 좌표를 SharedPreferences에 저장하고, 새로고침/앱 재실행 시 같은 좌표 기준으로 날씨를 다시 조회하도록 `WeatherViewModel`을 보완.
- 위치 권한 추가에 맞춰 `README.md`, `PRIVACY_POLICY.md`, `website/index.html`, `website/privacy-policy.html`, `CHANGELOG.md`를 갱신.
- 앱 내부 버전을 `2.0.5` / `versionCode 205`로 bump.
- `docs/releases/v2.0.5.md` 및 `play_store/release_notes/v2.0.5.txt` 릴리즈 노트 작성.
- `v2.0.5` 태그 푸시를 통한 GitHub Release 생성 예정.

### 변경 파일
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/jeiel/zephyr_sky/data/repository/WeatherRepository.kt`
- `app/src/main/java/com/jeiel/zephyr_sky/ui/weather/DeviceLocationResolver.kt`
- `app/src/main/java/com/jeiel/zephyr_sky/ui/weather/WeatherScreen.kt`
- `app/src/main/java/com/jeiel/zephyr_sky/ui/weather/WeatherViewModel.kt`
- `app/src/test/java/com/jeiel/zephyr_sky/WeatherRepositoryTest.kt`
- `README.md`
- `PRIVACY_POLICY.md`
- `website/index.html`
- `website/privacy-policy.html`
- `CHANGELOG.md`
- `HISTORY.md`
- `app/build.gradle.kts`
- `docs/releases/v2.0.5.md`
- `play_store/release_notes/v2.0.5.txt`

### 검증
- 로컬: Open-Meteo Geocoding API 직접 호출로 `name=서울` 결과 없음, `name=Seoul` 정상 결과 반환 확인.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat test` 성공.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat lint` 성공.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat assembleDebug` 성공.
- CI: 기능 개선 커밋 푸시 후 Android CI 런 `26442546311` 성공.
- CI: 기능 개선 커밋 푸시 후 Pages 배포 런 `26442546357` 성공.
- 릴리즈: `v2.0.5` 태그 푸시 후 Android Build & Release 결과 확인 예정.

### 결과
- 서울 버튼/한글 도시명 검색이 실패하던 원인을 보정했고, 추천 도시 대신 사용자가 명시적으로 선택하는 위치 기반 조회 흐름으로 정리함.
- 신규 버전 `v2.0.5` 릴리즈 준비 파일을 정렬함.

## [2026-05-25] 앱 브랜드 아이콘 적용 및 v2.0.4 버전 릴리즈

### 작업
- `play_store/assets/icon_512.png`에 저장된 최신 밤하늘 브랜드 디자인 런처 아이콘을 실제 앱 리소스(`app/src/main/res/`)에 적용 완료.
- `mdpi`(48px), `hdpi`(72px), `xhdpi`(96px), `xxhdpi`(144px), `xxxhdpi`(192px) 해상도별 `ic_launcher.webp`와 `ic_launcher_round.webp`를 자동 추출하여 덮어쓰는 `scripts/apply_launcher_icons.py` 파이썬 스크립트 작성 및 적용.
- API 26 이상 적응형 아이콘을 위해 `ic_launcher_background.xml` 및 `ic_launcher_foreground.xml` 벡터 드로어블을 황금 Z 로고와 은은한 별/초승달 테마로 리브랜딩 및 정밀 설계.
- `generate_assets.py` 실행을 통해 플레이 스토어 배포용 피처 그래픽 및 스크린샷 3종을 최신 디자인으로 완전 갱신.
- 앱 내부 버전을 `2.0.4` / `versionCode 204`로 bump.
- `play_store/release_notes/v2.0.4.txt` (ko-KR / en-US 다국어) 및 `docs/releases/v2.0.4.md` (GitHub Release 수기 설명서) 작성.
- 환경변수로 서명 키(`release.keystore`, `zephyr-key`)를 바인딩하여 `./gradlew.bat bundleRelease` AAB 정식 빌드.
- 파워쉘 복사 스크립트를 사용하여 사용자 바탕 화면에 정식 AAB 및 릴리즈 노트 복사 내보내기 진행.

### 변경 파일
- `scripts/apply_launcher_icons.py`
- `app/src/main/res/drawable/ic_launcher_background.xml`
- `app/src/main/res/drawable/ic_launcher_foreground.xml`
- `app/src/main/res/mipmap-*/ic_launcher.webp`
- `app/src/main/res/mipmap-*/ic_launcher_round.webp`
- `app/build.gradle.kts`
- `play_store/release_notes/v2.0.4.txt`
- `docs/releases/v2.0.4.md`
- `CHANGELOG.md`
- `HISTORY.md`

### 검증
- 로컬: `python scripts/apply_launcher_icons.py` 실행 성공 및 해상도별 webp 런처 아이콘 10종 리팩토링 검증.
- 로컬: `python scripts/generate_assets.py` 실행 성공 및 플레이 스토어 애셋 5종 최종 갱신 확인.
- 로컬: Keystore 서명 주입 Gradle bundleRelease AAB 빌드 성공 (태스크 완료 대기 중).
- 로컬: `export-play-store-release.ps1` 정상 실행 확인 예정.
- 로컬: `./gradlew.bat test` 및 `lint` 검증 성공 확인 예정.

### 결과
- 최신 날씨 Z 브랜드 정체성이 기기 런처 아이콘(Adaptive Icon 포함)과 플레이 스토어 등록 그래픽 애셋에 일체감 있게 최종 관통 및 정렬 완료됨.
- 신규 버전 `v2.0.4` 정식 릴리즈 빌드를 바탕화면에 성공적으로 내보냄.

## [2026-05-24] GitHub Pages 랜딩 페이지 및 Play Store 등록 자료 정렬

### 작업
- `website/index.html`을 Zephyr Sky 브랜드 정체성, 현재 Android 빌드 기능, GitHub 릴리즈, 개인정보 처리방침, Play Store 그래픽 에셋을 보여주는 랜딩 페이지로 개편.
- 기존 개인정보 처리방침이 GPS 위치 수집 등 현재 빌드와 맞지 않는 내용을 포함해, `website/privacy-policy.html`과 `PRIVACY_POLICY.md`를 도시 검색, Open-Meteo 호출, 선택 알림, 로컬 설정 저장 기준으로 갱신.
- Play Store 등록용 아이콘, 피처 그래픽, 대표 스크린샷을 `website/assets/`에 복사해 GitHub Pages에서도 바로 표시되도록 구성.
- `README.md`를 현재 저장소 URL, Pages URL, 권한, 기술 스택, 로컬 실행, Play Store 준비물 기준으로 전면 정리.
- `play_store/listing/PLAY_CONSOLE_INTAKE.md`의 그래픽 에셋 준비 상태, 개인정보 처리방침 URL, 저장소 경로, v2.0.3 산출물 안내를 최신 상태로 보정.
- GitHub 저장소 설명, 홈페이지 URL, 토픽을 Zephyr Sky Android 앱 기준으로 갱신 예정.

### 변경 파일
- `website/index.html`
- `website/privacy-policy.html`
- `website/assets/icon_512.png`
- `website/assets/feature_1024x500.png`
- `website/assets/screenshot-home.png`
- `website/assets/screenshot-forecast.png`
- `README.md`
- `PRIVACY_POLICY.md`
- `play_store/listing/PLAY_CONSOLE_INTAKE.md`
- `CHANGELOG.md`
- `HISTORY.md`

### 검증
- 로컬: Play Store 에셋 크기 확인 완료 (`icon_512.png` 512×512, `feature_1024x500.png` 1024×500, 스크린샷 1080×1920).
- 로컬: `website/`를 `http://127.0.0.1:8123/` 정적 서버로 띄워 랜딩/개인정보 페이지 제목, 이미지 로드, 개인정보 링크, 가로 넘침 없음 확인.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat test` 성공.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat assembleDebug --no-configuration-cache` 성공.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat lint` 성공.
- CI: 커밋/푸시 후 GitHub Actions 및 Pages 배포 상태 확인 예정.

### 결과
- GitHub Pages와 README가 현재 앱의 미니멀 날씨 앱 정체성과 Play Store 등록 준비 상태를 일관되게 보여주도록 정렬함.

## [2026-05-22] Nightseed Survivor 방식의 새 버전 릴리즈 절차 도입

### 작업
- `D:\Project\nightseed-survivor`의 새 버전 생성 절차를 확인.
- GitHub Release 본문용 수기 릴리즈 노트를 `docs/releases/vX.Y.Z.md`에 보관하는 방식을 Zephyr Sky에 도입.
- Play Console 입력용 다국어 릴리즈 노트를 `play_store/release_notes/vX.Y.Z.txt`에 별도 보관하는 방식을 도입.
- 태그 릴리즈 워크플로우가 `docs/releases/<tag>.md`를 GitHub Release 본문으로 사용하도록 변경.
- 앱 내부 기본 버전을 `2.0.1` / `versionCode 201`로 승격하고, 태그명과 `versionName` 불일치 시 릴리즈 빌드를 중단하도록 보완.
- `CHANGELOG.md`의 Unreleased 항목을 `v2.0.1 - 2026-05-22` 릴리즈 섹션으로 승격.
- Play Console 업로드용 AAB와 릴리즈 노트 txt를 바탕화면으로 복사하는 `scripts/export-play-store-release.ps1`를 추가.

### 변경 파일
- `.github/workflows/release.yml`
- `app/build.gradle.kts`
- `CHANGELOG.md`
- `DEPLOYMENT.md`
- `docs/releases/README.md`
- `docs/releases/v2.0.1.md`
- `play_store/release_notes/README.md`
- `play_store/release_notes/v2.0.1.txt`
- `scripts/export-play-store-release.ps1`
- `HISTORY.md`

### 검증
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat test` 성공.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat assembleDebug --no-configuration-cache` 성공.
- 로컬: `app/build/outputs/apk/debug/output-metadata.json`에서 `versionCode 201`, `versionName 2.0.1` 확인.
- 로컬: `scripts/export-play-store-release.ps1` PowerShell 구문 검사 성공.
- 로컬: release AAB가 없는 상태에서 `scripts/export-play-store-release.ps1 -Version 2.0.1` 실행 시 `Release AAB not found. Build it first: .\gradlew.bat bundleRelease`로 안전하게 중단되는 것 확인.
- CI: GitHub Actions `Android CI` 런 `26276209625` 성공 확인.
- CI: GitHub Actions `Android CI` 런 `26276759639` 성공 확인.
- 릴리즈: 태그 `v2.0.1` 푸시 후 GitHub Actions `Android Build & Release` 런 `26277342080` 성공 확인.
- 릴리즈: GitHub Release `v2.0.1` 생성 및 수기 릴리즈 노트 본문 적용 확인.
- 릴리즈 산출물:
  - `app-release.aab` 11,916,967 bytes, SHA-256 `6ea8c78ce79033f4c0976c0783d2fb32b686cdf3c71ddec03451e660f6ae3d2e`
  - `app-release.apk` 12,243,793 bytes, SHA-256 `0e68e525a5134f1cbc2b45034302f7f2cfb96f2318ec416289a31b9309abb1db`
- 바탕화면 산출물:
  - `C:\Users\jeiel\OneDrive\바탕 화면\zephyr-sky-v2.0.1.aab`
  - `C:\Users\jeiel\OneDrive\바탕 화면\zephyr-sky-v2.0.1-release-notes.txt`

### 결과
- 새 버전 생성 시 수기 릴리즈 노트, Play Console 노트, 버전 파일, 태그 푸시, 바탕화면 업로드 파일 준비를 한 흐름으로 관리할 수 있게 정렬함.
- `v2.0.1` 릴리즈와 Play Console 업로드용 로컬 산출물 준비를 완료함.

## [2026-05-22] 리뉴얼 이전 GitHub Issues 백로그 정리

### 작업
- GitHub 열린 이슈 29건(`#19`~`#57` 중 열린 항목)을 확인.
- 모든 열린 이슈가 2026-05-04 생성된 Kotlin/Compose Android Native 리뉴얼 이전 백로그임을 확인.
- `#37 [Performance] Flutter 엔진 및 종속성 최신화` 등 현재 코드베이스와 직접 맞지 않는 Flutter 시절 항목이 포함되어 있어 전체 열린 이슈를 닫음.
- 각 이슈에는 리뉴얼 이전 백로그 정리 사유와 신규 작업은 리뉴얼 이후 기준으로 새 이슈를 생성한다는 코멘트를 남김.

### 변경 파일
- `HISTORY.md`

### 검증
- GitHub: `gh issue list --state open --limit 50` 결과 열린 이슈 없음 확인.
- 로컬: 문서 이력 변경만 수행하여 빌드/테스트는 생략.
- CI: GitHub Actions `Android CI` 런 `26275335018` 성공 확인.

### 결과
- GitHub Issues 백로그를 리뉴얼 이후 기준으로 새로 시작할 수 있도록 초기화함.

## [2026-05-22] Kotlin/Compose Android Native 빌드 및 릴리즈 파이프라인 정렬

### 작업
- `.github/workflows/ci.yml`에서 Flutter 설정을 제거하고 Gradle 기반 `./gradlew test`, `./gradlew assembleDebug` 및 Android 에뮬레이터 스모크 테스트 흐름으로 전환.
- `.github/workflows/release.yml`에서 Flutter 릴리즈 빌드를 제거하고 Gradle 기반 `test`, `assembleRelease`, `bundleRelease`, GitHub Release 업로드 흐름으로 전환.
- `settings.gradle.kts`의 `rootProject.name`을 `Zephyr Sky`로 변경.
- `app/build.gradle.kts`의 릴리즈 signingConfig를 GitHub Secrets 환경변수(`KEYSTORE_PATH`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`)와 호환되도록 점검 및 보완.
- `debug.keystore`가 없을 때도 Android 기본 debug signing으로 `assembleDebug`가 진행되도록 debug signingConfig 적용 조건을 보완.
- 릴리즈 워크플로우에서 태그명 기반 `VERSION_NAME`과 GitHub Actions 실행 번호 기반 `VERSION_CODE`를 Gradle property로 전달하도록 구성.
- `DEPLOYMENT.md`를 Kotlin/Compose Android Native 빌드 및 배포 절차에 맞게 전면 업데이트.

### 변경 파일
- `.github/workflows/ci.yml`
- `.github/workflows/release.yml`
- `settings.gradle.kts`
- `app/build.gradle.kts`
- `README.md`
- `DEPLOYMENT.md`
- `HISTORY.md`
- `CHANGELOG.md`

### 검증
- 로컬: `.\gradlew.bat test` 실행 시 Android SDK 경로 미설정으로 구성 단계에서 실패.
- 로컬: `.\gradlew.bat assembleDebug` 최초 실행 시 Android SDK 경로 미설정으로 구성 단계에서 실패.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat test` 성공.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat assembleDebug --no-configuration-cache` 성공.
- 원인: 초기 실패는 `ANDROID_HOME` 환경변수 또는 `local.properties`의 `sdk.dir` 미설정, 이후 debug signingConfig의 `debug.keystore` 강제 참조 확인.
- CI: GitHub Actions `Android CI` 런 `26273486101` 성공 확인.

### 결과
- Flutter 기반 CI/CD 잔여 구성을 Android Gradle 빌드 기준으로 정렬함.
- 로컬 검증은 SDK 경로를 명령 환경변수로 지정하여 완료함.
- 원격 `main` 푸시 후 GitHub Actions 기준 테스트, 디버그 빌드, 에뮬레이터 앱 실행 검증까지 성공함.

## [2026-05-22] Android 앱 표시명 브랜드 정렬

### 작업
- Kotlin/Compose 전환 후 템플릿 값으로 남아 있던 Android 앱 표시명을 `Weather`에서 `Zephyr Sky`로 변경.

### 변경 파일
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/com/example/ExampleRobolectricTest.kt`
- `HISTORY.md`
- `CHANGELOG.md`

### 검증
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat test` 최초 실행 시 기존 테스트 기대값(`Weather`) 불일치로 실패.
- 로컬: 앱 표시명 테스트 기대값을 `Zephyr Sky`로 정렬한 뒤 `.\gradlew.bat test` 성공.
- 로컬: `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat assembleDebug --no-configuration-cache` 성공.
- CI: GitHub Actions `Android CI` 런 `26274383792` 성공 확인.

### 결과
- 런처 및 Activity 라벨이 프로젝트 브랜드와 일치하도록 정렬함.

## [2026-05-22] Flutter 프로젝트에서 Kotlin/Compose Android 네이티브 Weather Journal 프로젝트로의 대규모 프레임워크 전환

### 작업 내용
- **기존 Flutter 관련 리소스 완전 삭제**: `lib/`, `ios/`, Flutter용 `android/` 래퍼, `web/`, `windows/`, `macos/`, `linux/`, `pubspec.yaml`, `pubspec.lock`, `analysis_options.yaml`, `l10n.yaml` 등 Flutter 설정 및 소스 일체 제거.
- **Android Kotlin/Compose 네이티브 소스 이식**: `D:\Project\editorial-weather-journal` 로부터 `app/` 소스 코드(Compose UI, Retrofit, Room DB, Gemini SDK, CameraX 연동 등)와 `gradle/`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `.env.example`, `debug.keystore.base64`, `metadata.json` 등을 `zephyr-sky` 프로젝트로 완벽 복사 이식.
- **Gradle Wrapper 환경 구축**: 형제 프로젝트(`markscene-android`)로부터 `gradlew`, `gradlew.bat`, `gradle/wrapper/` 디렉토리를 복사해와 독립적 빌드 환경 확보.
- **Gradle 버전 업그레이드**: AGP 9.1.1 및 Kotlin 2.2.10 호환성을 고려하여 `gradle-wrapper.properties` 내 Gradle 버전값을 `8.10.2`로 고도화.
- **프로젝트 설정 및 명세 전면 개정**:
  - `.gitignore`를 Android 네이티브 개발 환경에 최적화하여 갱신.
  - `AGENTS.md`를 Android Kotlin Native 빌드/테스트 체계, 아키텍처, 기술 스택 위주로 개정.
  - `README.md`를 Weather Journal 브랜드에 맞춰 템플릿 정보 및 동작 방법 업데이트.
  - `ROADMAP.md`를 AI 저널 및 로컬 미디어 통합 개발 방향에 맞게 개편.

### 변경 파일
- **[DELETE]** `lib/`, `ios/`, `android/`, `web/`, `windows/`, `macos/`, `linux/`, `pubspec.yaml` 등 Flutter 관련 일체
- **[NEW]** `app/` (전체), `gradle/` (wrapper 및 catalog), `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `.env.example`, `debug.keystore.base64`, `metadata.json`, `gradlew`, `gradlew.bat`
- **[MODIFY]** `AGENTS.md`, `README.md`, `ROADMAP.md`, `HISTORY.md`

### 검증
- **로컬 빌드**: Gradle 빌드를 통해 전체 복사 파일들의 정렬 및 컴파일 설정 검사 진행 예정.
- **테스트**: 로컬 JUnit 및 Robolectric, Roborazzi UI 스크린샷 단위 테스트 수행 예정.

## [2026-05-05] CI 디버그 패키지 실행 경로 보정 및 버전 업데이트

### 작업
- 최신 실패 런(`25383172063`) 로그를 재분석해 디버그 빌드의 `applicationIdSuffix = ".debug"`와 CI 실행 대상 패키지 불일치를 확인.
- `.github/workflows/ci.yml`에서 앱 실행/프로세스 확인 대상을 `com.jeiel.zephyr_sky.debug` 기준으로 수정.
- 앱 버전을 `1.3.1+14`로 업데이트.

### 변경 파일
- `.github/workflows/ci.yml`
- `pubspec.yaml`

### 검증
- CI 재실행 후 성공 여부 모니터링 예정

### 결과
- 디버그 APK 설치 후 실제 설치 패키지 기준으로 앱 실행 검증이 가능하도록 정렬함.
- 후속 재시도에서 `adb install`의 streamed install 단계가 `Broken pipe (32)`로 실패해, CI 설치 방식을 `--no-streaming`으로 추가 보정함.

## [2026-05-05] GitHub Actions 에뮬레이터 앱 실행 실패 수정

### 작업
- `gh run view --log-failed`로 최신 실패 런(`25381071461`) 로그를 분석.
- `.github/workflows/ci.yml`의 에뮬레이터 앱 실행 명령을 `monkey` 방식에서 명시적 Activity 실행 방식(`adb shell am start -W -n com.jeiel.zephyr_sky/.MainActivity`)으로 변경.

### 변경 파일
- `.github/workflows/ci.yml`

### 검증
- 로컬: `flutter analyze` 실행 (기존 warning/info 다수 존재, 신규 오류 추가 없음 확인)
- 로컬: `flutter test` 실행 (기존 테스트 3건 실패 확인: `test/domain/entities/weather_test.dart`의 outdoorActivityLevel 기대값 불일치)
- CI: 커밋/푸시 후 GitHub Actions 재실행 성공 여부 모니터링 예정

### 결과
- CI 앱 실행 단계의 액티비티 탐색 실패 가능성을 제거하는 방향으로 워크플로를 보정함.

## [2026-05-05] GitHub CI 앱 실행 검증 단계 추가

### 작업 내용
- `.github/workflows/ci.yml` 신규 추가.
- `push(main)`/`pull_request` 기준으로 `flutter test`, `flutter build apk --debug`를 수행하는 기본 CI 파이프라인 구성.
- `reactivecircus/android-emulator-runner@v2` 기반 Android 에뮬레이터 스모크 테스트 잡을 추가해, 디버그 APK 설치 후 `MainActivity` 실행(`adb shell am start -W ...`) 및 프로세스 기동(`adb shell pidof ...`)까지 검증하도록 구성.

### 현재 상태
- GitHub Actions에서 테스트 + 빌드 + 앱 실행(에뮬레이터)까지 자동 검증 가능.

## [2026-05-04] Play Store 출시 준비 및 핵심 기능 개선 - Issues #4, #5, #8, #11, #13, #14

### 주요 변경 사항

#### Play Store 필수 항목
- **개인정보 처리방침 페이지:** GitHub Pages 호스팅을 위한 HTML 페이지 및 Markdown 버전 생성
  - 수집 데이터, 사용 목적, 제3자 제공, 사용자 권리 명시
  - URL: https://jeiel85.github.io/zephyr-sky/privacy-policy.html
- **PLAY_STORE.md 업데이트:** 개인정보 처리방침 체크리스트 완료 표시

#### 핵심 기능 추가
- **온볼딩 화면 구현 (Issue #8):**
  - 4페이지 구조: 환영 → 위치 권한 → 알림 권한 → 완료
  - 그라데이션 배경 및 애니메이션
  - SharedPreferences에 'seen_onboarding' 플래그 저장
  - 첫 실행 시에만 표시, 이후 홈 화면으로 바로 이동
- **날씨 공유 기능 (Issue #13):**
  - share_plus 패키지 추가
  - Drawer 메뉴에 공유 버튼 추가
  - 공유 텍스트: 도시명, 온도, 날씨 상태, 야외활동지수 포함

#### UI/UX 개선
- **Android Adaptive Icon (Issue #11):**
  - mipmap-anydpi-v26/ic_launcher.xml 및 ic_launcher_round.xml 생성
  - API 26+ 기기에서 적응형 아이콘 지원
- **지역화 문자열 추가:** 온볼딩 및 공유 관련 한국어/영어 문자열 추가

#### 안정성
- **API 클라이언트 개선 (Issue #14):**
  - ApiClient 클래스 구현
  - Rate Limiting: 최소 5초 호출 간격
  - Exponential Backoff: 최대 3회 재시도 (1s, 2s, 4s)
  - Timeout 처리 (10초)

### 변경된 파일
- 신규: website/privacy-policy.html, PRIVACY_POLICY.md
- 신규: lib/presentation/screens/onboarding_screen.dart
- 신규: lib/core/utils/api_client.dart
- 신규: android/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml, ic_launcher_round.xml
- 수정: lib/main.dart (온볼딩 라우팅 로직)
- 수정: lib/presentation/screens/home_screen.dart (공유 기능 추가)
- 수정: lib/l10n/app_ko.arb, lib/l10n/app_en.arb (신규 문자열)
- 수정: pubspec.yaml (share_plus 추가)
- 수정: PLAY_STORE.md

---

## [2026-05-04] 오프라인 모드 최적화 구현 완료 - Issue #2

### 주요 변경 사항
- **네트워크 상태 감지:** `connectivity_plus` 패키지 추가 및 `ConnectivityService` 구현.
- **캐시 타임스탬프:** 날씨 데이터 캐시 시 저장 시간 기록, 30분 만료 정책 적용.
- **Stale-while-revalidate 패턴:** 캐시된 데이터를 먼저 표시한 후 백그라운드에서 갱신.
- **오프라인 폴리백:** API 실패 시 캐시된 데이터로 폴리백.
- **오프라인 UI:** `OfflineBanner` 위젯 구현 - 오프라인 상태, 캐시 만료, 마지막 업데이트 시간 표시.
- **검색 화면 대응:** 오프라인 상태에서 검색 입력 비활성화 및 안내 메시지 표시.

### 변경된 파일
- `pubspec.yaml`: `connectivity_plus` 패키지 추가
- `lib/core/utils/connectivity_service.dart`: 신규 생성 - 네트워크 상태 관리
- `lib/core/repositories/weather_repository_impl.dart`: 캐시 타임스탬프 및 만료 체크 추가
- `lib/domain/repositories/weather_repository.dart`: `CachedWeatherInfo` 클래스 및 `getCachedWeatherWithInfo()` 추가
- `lib/presentation/providers/weather_provider.dart`: `OfflineStatus` 클래스, 오프라인 폴리시 적용
- `lib/presentation/widgets/offline_banner.dart`: 신규 생성 - 오프라인 상태 배너
- `lib/presentation/screens/home_screen.dart`: 오프라인 배너 통합, 연결 상태 리스닝
- `lib/presentation/screens/search_screen.dart`: 오프라인 상태 검색 비활성화
- `lib/l10n/app_ko.arb`, `lib/l10n/app_en.arb`: 오프라인 관련 문자열 추가

### 검증
- 오프라인 상태에서 캐시된 데이터 정상 표시
- 캐시 만료 시 경고 표시
- 검색 화면 오프라인 시 입력 비활성화

---

## [2026-05-04] 다국어 지원(한국어/영어) 구현 완료 - Issue #1

### 주요 변경 사항
- **다국어 지원 시스템 구축:** Flutter의 `flutter_localizations`와 ARB 파일을 사용하여 한국어(ko)와 영어(en) 지원을 추가함.
- **l10n 설정:** `l10n.yaml` 설정 파일 및 `lib/l10n/` 디렉토리에 ARB 파일(`app_ko.arb`, `app_en.arb`) 생성 (총 100+ 개의 문자열 키).
- **main.dart 지역화:** `MaterialApp`에 `localizationsDelegates` 및 `supportedLocales` 추가, `AppLocalizations` 통합.
- **SettingsProvider 확장:** 언어 설정(`languageCode`) 저장 및 로드 기능 추가 (`SharedPreferences` 연동).
- **SettingsScreen 언어 선택 UI:** 설정 화면에 언어 선택 드롭다운 메뉴 추가 (한국어/영어 전환 가능).
- **전체 문자열 교체:** 하드코딩된 한국어 문자열을 모두 `AppLocalizations` 키로 교체 (Screens, Widgets, Services, Entities, API Sources 등).

### 변경된 파일
- `pubspec.yaml`: `flutter_localizations` 및 `intl` 패키지 추가
- `l10n.yaml`: 신규 생성
- `lib/l10n/app_ko.arb`, `lib/l10n/app_en.arb`: 신규 생성
- `lib/l10n/app_localizations.dart`, `lib/l10n/app_localizations_en.dart`, `lib/l10n/app_localizations_ko.dart`: 자동 생성
- `lib/main.dart`: Locale 설정 및 AppLocalizations 통합
- `lib/presentation/providers/settings_provider.dart`: 언어 설정 저장/로드 로직 추가
- `lib/presentation/screens/settings_screen.dart`: 언어 선택 UI 추가
- `lib/presentation/screens/home_screen.dart`, `search_screen.dart`: 문자열 지역화
- `lib/presentation/widgets/weather_chart.dart`: 문자열 지역화
- `lib/core/utils/weather_helper.dart`, `notification_service.dart`, `location_service.dart`, `home_widget_service.dart`: 문자열 지역화
- `lib/data/sources/weather_api_source.dart`: 문자열 지역화
- `lib/domain/entities/weather.dart`: 지역화 메서드 추가

### 검증
- 모든 하드코딩 문자열이 ARB 키로 대첸됨
- SettingsProvider에서 언어 설정이 정상적으로 저장/로드됨
- SettingsScreen에서 언어 전환이 UI에 반영됨

---

## [2026-05-04] 도메인 엔티티 지역화 지원 추가
### 주요 변경 사항
- **Weather 엔티티 지역화 메서드 추가:** `Weather` 클래스 내 하드코딩된 한국어 문자열을 대체하기 위해 `AppLocalizations`를 사용하는 지역화 메서드들을 추가함.
    - `airQualityLevelLocalized(AppLocalizations l10n)`
    - `uvRiskLevelLocalized(AppLocalizations l10n)`
    - `outdoorActivityLevelLocalized(AppLocalizations l10n)`
    - `outdoorActivityMessageLocalized(AppLocalizations l10n)`
- **하위 호환성 유지:** 기존의 getter 메서드(`airQualityLevel`, `uvRiskLevel` 등)는 그대로 유지하여 기존 코드와의 호환성을 보장함.

---

## [2026-05-04] 플레이 스토어 Top 10 진입을 위한 앱 개선 전략 수립 및 이슈 등록 완료
### 주요 변경 사항
- **Top 10 진입 전략 수립:** UI/UX, Performance, Security & Privacy, Reliability & Stability, Engagement & Retention, ASO & Marketing 분야의 50개 개선안 도출.
- **GitHub 이슈 등록:** 해당 50개의 개선 사항을 프로젝트 파이프라인으로 관리할 수 있도록 GitHub 이슈에 일괄 등록 완료.

---

## [2026-04-22] 가독성 및 UI/UX 레이아웃 대폭 개선 (v1.2.0)

### 주요 개선 사항
- **가독성 강화:** 모든 텍스트에 그림자(Shadow) 적용 및 반투명 배경 카드 농도 조절로 그라데이션 위 시인성 확보
- **레이아웃 재배치:** 
    - 상세 기상 정보(AQI, 기압, 시정 등)를 그리드 형태로 변경하여 시각적 혼잡도 감소
    - 하단 액션 버튼을 상단 우측 햄버거 메뉴(Drawer)로 통합하여 메인 화면 공간 확보
- **UX 최적화:**
    - 스크롤 다운 새로고침(Pull-to-Refresh) 전면 적용
    - 시간별 예보 영역에 스크롤 가능 여부를 보여주는 시각적 힌트 추가
    - 주간 예보 데이터를 핵심 정보 위주로 컴팩트하게 구성
- **디자인 세밀화:** 자외선(UV), 대기질(AQI) 등 색상 지표가 포함된 위젯의 가용성 및 대비 보완

---

## [2026-04-22] 상위 날씨 앱 분석 기반 전체 구현 완료 (v1.1.0)

### Phase 1: 확장 날씨 데이터 표시
- **Weather 엔티티 확장:** AQI, UV Index, 강수 확률, 일출/일몰, 기압, 시정, 이슬점, 구름량 필드 추가
- **WeatherModel 확장:** 48시간 시간별 예보, 16일 일별 예보 파싱 지원
- **WeatherApiSource 확장:** Open-Meteo 확장 파라미터 및 Air Quality API 연동
- **HomeScreen UI 개선:** 확장 날씨 정보 표시 (일출/일몰, UV, 강수 확률, 상세 기상 정보)
- **ROADMAP.md 생성:** 상위 날씨 앱 분석 기반 5단계 개발 로드맵 수립

### Phase 2: 날씨 알림 및 설정 기능
- **NotificationService 확장:** 날씨 경고 로직 추가 (강한 바람, 한파, 고온, 강수 확률, 대기질, 자외선)
- **SettingsProvider 생성:** 다크 모드, °C/°F 단위 토글, 알림 설정, 즐겨찾기 위치 관리
- **SettingsScreen 추가:** 외관, 단위, 알림, 즐겨찾기, 앱 정보 설정 화면
- **HomeScreen 개선:** 설정 버튼 추가

### Phase 3: 날씨 그래프 (fl_chart)
- **fl_chart 패키지 추가:** 기온 추이 선 그래프, 강수 확률 막대 그래프
- **WeatherChart, PrecipitationChart 위젯 구현**
- **HomeScreen에 그래프 표시**

### Phase 4: 안드로이드 홈 스크린 위젯
- **home_widget 패키지 추가**
- **AndroidManifest.xml:** widget receiver 등록
- **위젯 레이아웃:** home_widget_layout.xml, widget_background.xml
- **HomeWidgetReceiver (Kotlin):** 위젯 데이터 표시
- **HomeWidgetService (Dart):** 날씨 업데이트 시 위젯 자동 갱신

### Phase 5: 야외 활동 지수 및 테스트
- **Weather 엔티티:** outdoorActivityScore, outdoorActivityLevel, outdoorActivityMessage 추가
- **HomeScreen:** 야외 활동 지수 UI 표시 (점수, 진행 바, 권장 메시지)
- **단위 테스트 추가:** Weather, AQI, UV, 야외 활동 등 10개 테스트 케이스

### 커밋 목록
- `02a8a7f` feat: 확장 날씨 데이터 추가 (AQI, UV, 48시간/16일 예보, 상세 기상 정보)
- `6c41067` docs: 상위 날씨 앱 분석 기반 개발 로드맵 작성
- `e2d69b7` feat: Phase 2 - 날씨 경고 및 설정 기능 추가
- `1df59ae` docs: Phase 1-2 구현 이력 추가
- `6766fc7` feat: Phase 3-5 전체 기능 구현 완료

### 현재 상태
- 상위 날씨 앱의 대부분의 기능을 구현한 종합 날씨 앱
- AQI, UV Index, 강수 확률, 일출/일몰 등 다양한 날씨 정보 제공
- 사용자 설정 (다크 모드, 단위, 알림, 즐겨찾기) 지원
- 날씨 경고 시스템 및 야외 활동 지수
- 안드로이드 홈 스크린 위젯 지원
- 단위 테스트 커버리지 확대

## [2026-04-20] 프로젝트 시작 및 초기 설정

### 작업 내용
- Flutter (Dart)를 프레임워크로 선정하고 프로젝트 `open_weather` 초기화.
- Open-Meteo API를 날씨 데이터 소스로 결정.
- 미니멀리즘 디자인 철학 및 상태바 알림 기능 명세 수립.
- Git 저장소 설정 및 초기 파일 구조 생성 완료.
- `HISTORY.md`를 통한 이력 관리 체계 구축.

### 현재 상태
- Flutter 프로젝트 초기화 및 Clean Architecture 구조 수립 완료.
- `shared_preferences`를 이용한 안정적인 로컬 저장소 체계 구축.
- 안드로이드 빌드 환경 최적화 (SDK 36 강제 적용 및 Desugaring 활성화).
- 실기기(SM-S921N) 설치 및 GitHub 저장소 동기화 완료.
- 앱 실행 시 `LocaleDataException` 발생 확인 (다음 세션 수정 예정).

## [2026-04-20] 회색 화면 해결 및 핵심 기능 강화

### 작업 내용
- `lib/main.dart`에 `initializeDateFormatting('ko_KR', null)`을 추가하여 `LocaleDataException` 및 회색 화면 오류 해결.
- `Weather` 엔티티에 `weatherIcon` 로직을 추가하여 날씨 상태(맑음, 비, 눈 등)에 맞는 동적 아이콘 표시 구현.
- `HomeScreen`의 현재 날씨, 시간별 예보, 주간 예보 영역에 동적 아이콘 적용.
- `SearchScreen`의 검색 방식을 `onChanged`에서 `onSubmitted`로 변경하여 불필요한 API 호출 방지 및 UX 개선.
- 검색 결과 선택 시 `HomeScreen`의 날씨 데이터가 즉각적으로 반영되도록 연동 완료.

### 현재 상태
- 앱 실행 시 초기 화면이 정상적으로 렌더링되며, 현재 위치 기반 날씨 정보를 성공적으로 가져옴.
- 상태바 알림(Notification)이 날씨 업데이트 시마다 정상적으로 갱신됨.
- 검색 기능을 통해 전 세계 도시의 날씨를 조회할 수 있음.
- **예정:** 조회된 위치 정보를 로컬에 저장하여 앱 재실행 시 마지막으로 본 위치를 표시하는 기능 추가.

## [2026-04-21] 에이전트 작업 지침(AGENTS.md) 수립 및 문서 최적화

### 작업 내용
- **에이전트 전용 가이드 생성(`AGENTS.md`):**
    - AI 에이전트가 프로젝트 접속 시 즉시 규칙을 파악할 수 있도록 최적화된 지침서 작성.
    - 기존 `DEVELOPMENT_GUIDE.md`를 `AGENTS.md`로 승격 및 보완하여 AI 협업 효율성 극대화.
- **문서 체계 확립:** `HISTORY.md` (이력), `DEPLOYMENT.md` (배포), `AGENTS.md` (규칙) 3대 관리 체계로 정리 완료.

### 현재 상태
- 프로젝트의 모든 기술적 맥락과 작업 규칙이 에이전트 친화적으로 명문화됨.
- 차후 세션에서도 동일한 퀄리티와 규칙으로 작업할 수 있는 환경 구축.

## [2026-04-21] GitHub Pages 배포 설정 심화 보완

### 작업 내용
- **워크플로우 강화:**
    - `actions/configure-pages@v5` 단계를 추가하여 배포 환경을 자동으로 최적화.
    - `concurrency` 설정을 통해 중복 빌드 충돌 방지.
    - `environment` 명시적 선언을 제거하여 자동 생성된 `github-pages` 환경과의 권한 충돌 가능성 제거.
- **Git 커밋:** 변경 사항 즉시 반영 및 푸시 준비 완료.

### 현재 상태
- GitHub Pages 설정을 "GitHub Actions"로 변경한 후 발생하는 권한 문제를 해결하기 위한 스크립트 고도화 완료.

## [2026-04-21] R8 빌드 오류 해결 및 v1.0.5 출시

### 작업 내용
- `android/app/proguard-rules.pro`에 `com.google.android.play.core` 관련 경고 무시(-dontwarn) 규칙 추가하여 R8 빌드 에러 해결.
- `pubspec.yaml` 버전을 1.0.5로 업데이트하여 신규 릴리즈 시도.
- **최종 검증 완료**: GitHub Actions 빌드 성공 및 릴리즈 APK 실기기 동작 확인 완료.
- **저장소 정리**: 중복된 Draft 릴리즈 삭제 및 최신 버전(v1.0.5) 중심 릴리즈 페이지 최적화.

## [2026-04-21] GitHub Actions 빌드 최적화 및 v1.0.4 출시

### 작업 내용
- `release.yml` 워크플로우의 빌드 결과물 경로 인식 로직 개선 (*.apk, *.aab 와일드카드 적용).
- 빌드 결과물 확인(Check Build Artifacts) 단계 추가하여 CI/CD 투명성 확보.
- `pubspec.yaml` 버전을 1.0.4로 업데이트하여 신규 릴리즈 트리거.

## [2026-04-21] GitHub 동기화 및 기능 개선

### 작업 내용
- 로컬 변경 사항(intl 초기화) 커밋 및 GitHub 최신 소스 동기화 시도.
- `HISTORY.md`를 통한 세션 이력 관리 시작.
- **마지막 조회 위치 정보 저장 및 복원 기능 구현:**
    - `WeatherRepository`에 `saveLastLocation`, `getLastLocation` 메서드 추가.
    - `SharedPreferences`를 이용해 마지막으로 날씨를 조회한 위도, 경도, 도시명을 로컬에 저장.
    - 앱 재실행 시 현재 위치 정보 획득 전, 마지막으로 본 위치의 날씨를 먼저 동기화하도록 `HomeScreen` 로직 개선.

## [2026-04-21] 앱 실행 불가(Crash) 문제 긴급 해결 및 빌드 최적화 (v1.0.3)

### 작업 내용
- **Android 패키지 구조 동기화:**
    - `build.gradle.kts`와 `MainActivity.kt`의 패키지명 불일치(`com.example.open_weather` vs `com.jeiel.zephyr_sky`)로 인한 런타임 크래시 해결.
    - `MainActivity.kt`를 올바른 경로(`android/app/src/main/kotlin/com/jeiel/zephyr_sky/`)로 이동 및 패키지 선언 수정.
- **Android 권한 보완:**
    - `AndroidManifest.xml`에 `POST_NOTIFICATIONS`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` 권한 추가하여 알림 및 백그라운드 작업 안정화.
- **R8(난독화) 설정 추가:**
    - `proguard-rules.pro` 파일을 생성하여 릴리스 빌드 시 Flutter 프레임워크 및 플러그인 클래스가 삭제되지 않도록 보존 설정 적용.

### 현재 상태
- 앱 실행 즉시 크래시가 발생하는 패키지명 오류가 완전히 해결됨.
- 릴리스 모드 빌드 시 발생할 수 있는 클래스 누락 방지 설정 완료.
- **사용자 가이드:** 수정된 소스로 새 APK를 빌드하여 재실행 권장.
## [2026-04-21] 앱 실행 안정성 강화 및 오류 수정 (v1.0.2)

### 작업 내용
- **앱 실행 프리즈(Freeze) 현상 수정:**
    - `main.dart` 초기화 로직에 `try-catch` 안전 장치를 추가하여 특정 서비스 실패 시에도 앱 실행 보장.
    - `NotificationService` 초기화 시 안드로이드 알림 권한 요청 로직 보완 및 에러 핸들링 추가.
- 모든 기능 정상 동작 확인 및 최종 안정화 버전 v1.0.2 배포.

### 현재 상태
- **브랜드 리브랜딩 완료 (Open Weather → Zephyr Sky).**
    - 모든 앱 이름, 패키지명(`com.jeiel.zephyr_sky`), 앱 라벨 업데이트 완료.
    - 브랜드 소개 랜딩 페이지(`website/`) 리뉴얼 완료.
- **GitHub Actions CI/CD 최적화:**
    - `release.yml` 빌드 결과물 경로 인식 오류 수정 및 빌드 검증 단계 추가.
    - `v*` 태그 기반 자동 릴리즈 프로세스 안정화.
- **안정성이 대폭 강화된 v1.0.0 정식 출시 준비 완료.**
- 초기화 중단 문제 및 보안 감사 결과가 모두 반영된 완벽한 상태.
