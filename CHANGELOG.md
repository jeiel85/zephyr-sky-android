# CHANGELOG.md

## Unreleased

## v3.0.0 - 2026-12-31

앱을 처음부터 다시 만들었습니다. 정보를 늘어놓던 화면을 없애고, 화면 전체를 그 순간의 하늘로 바꿨습니다.

### Added
- 살아 있는 풍경 네 곳(골짜기 마을, 바닷가, 도시, 강가). 부피 구름, 해와 달의 자리와 달의 모양, 노을, 별, 비·눈·안개·번개·바람, 비 갠 뒤 무지개, 유리에 맺히는 빗방울, 미세먼지에 뿌연 공기, 쌓였다 녹는 눈, 밤에 켜지는 창문, 네 철의 나무를 예보에 맞춰 그립니다.
- 시간 돌리기: 화면을 밀면 어제부터 열흘 뒤까지 하늘과 숫자가 함께 바뀝니다. 재생 단추는 하루를 이어서 보여 줍니다.
- 한 문장 날씨: 언제 비가 오고 그치는지, 어제와 얼마나 다른지, 미세먼지가 나쁜지 가운데 지금 가장 필요한 한 가지를 말합니다.
- 나갈 때와 들어올 때의 날씨와 옷차림, 10일 예보, 자외선, 달의 모양.
- 여러 장소 저장, 장소마다 풍경 고르기, 홈 화면 위젯, 지금 보는 하늘을 그림으로 보내기.
- 알림 세 가지(아침 날씨, 비나 눈이 오기 전, 내일 크게 달라질 때). 모두 꺼진 채로 시작합니다.
- 받아 둔 예보를 보관해 연결이 끊겨도 보여 줍니다.

### Changed
- 국내 장소는 앱에 든 시·군·구와 주요 동네 목록에서 찾습니다. 목록에 없거나 따로 부탁했을 때만 이름을 밖으로 보냅니다.
- 미세먼지 등급을 유럽 AQI 대신 환경부 기준(좋음·보통·나쁨·매우 나쁨)으로 표시합니다.
- 현재 위치의 좌표를 소수 둘째 자리(약 1km)로 줄여 보냅니다.
- 앱 아이콘과 스토어 그림을 새 풍경에 맞춰 바꿨습니다.

### Fixed
- 도시 이름을 찾으면 엉뚱한 곳의 날씨가 나오던 문제(예: 수원이 전북 고창, 강릉·천안이 북한 지역)를 고쳤습니다.
- 앱이 닫혀 있는 동안 알림이 갱신되지 않던 문제를 고쳤습니다.
- 날씨를 받지 못하면 설정을 열 수 없던 문제를 고쳤습니다.

### Removed
- 늘 떠 있던 현재 기온 알림, 라이트·다크 테마 전환(풍경이 시간대를 따릅니다), 기압·구름량 숫자.
- 쓰지 않던 의존성(Retrofit, Moshi, Room, Firebase BOM, Secrets 플러그인, material-icons-extended)과 `.env.example`, Flutter 때의 `test/*.dart`, 목업을 그리던 `scripts/generate_assets.py`.

### Security
- 받아 둔 예보와 장소 목록도 Android 백업과 기기 간 전송에서 뺐습니다.

### Build / CI
- `versionCode 208 → 300`, `versionName "2.0.8" → "3.0.0"`. Gradle 래퍼 9.5.1.
- 디버그 빌드의 패키지명을 `com.jeiel.zephyr_sky.debug`로 나눠 배포판 옆에 설치할 수 있습니다.
- CI 에뮬레이터 스모크에 KVM 권한 설정을 넣었습니다.
- OpenGL ES 3.0이 필요합니다.

## v2.0.8 - 2026-12-26

### Added
- 상세 정보에 구름량·일출·일몰 줄을 추가했습니다. 일출·일몰은 조회한 지역의 시간대로 표시하고, 값이 없으면 "-"로 표시합니다.
- 대기질 카드에 유럽 AQI 수치를 표시합니다.
- 위치 권한을 거부했을 때 안내 문구와 "앱 설정 열기" 버튼을 표시합니다. 알림 권한이 없거나 기기 설정에서 이 앱의 알림이 꺼져 있을 때도 안내와 "알림 설정 열기" 버튼을 표시합니다.

### Changed
- 현재 기온 알림의 기본값을 꺼짐으로 바꿨습니다. 알림 권한은 앱을 열 때가 아니라 스위치를 켤 때만 요청합니다. 이전 버전에서 스위치를 한 번도 바꾸지 않은 사용자는 업데이트 후 알림이 꺼진 상태가 됩니다.
- 현재 기온 알림의 설명을 실제 동작에 맞췄습니다(앱을 열거나 새로고침했을 때의 기온을 알림창에 고정하며, 앱이 닫혀 있는 동안에는 갱신되지 않음). 알림 본문에 기준 시각을 표시하고 전용 단색 아이콘을 씁니다.
- 상세 카드 라벨(HUMIDITY, WIND SPEED, REAL FEEL, PRESSURE)과 대기질 카드 제목을 한글로 바꿨습니다.
- 대기질 등급 설명에서 앱에 없는 "경보"를 말하던 문구를 평이한 안내로 바꿨습니다.

### Fixed
- 헤더의 날짜·시각과 시간별 예보의 시각을 기기 시간대가 아니라 조회한 지역의 시간대로 표시합니다.
- 일출·일몰 값이 응답에 없을 때 06:00/18:00으로 채우던 것을 없앴습니다.
- 도시 검색이 성공했을 때만 마지막 도시로 저장합니다. 없는 도시를 검색하면 그 이름이 저장돼 다음 실행이 오류 화면으로 시작했습니다. 검색이 일시적인 오류로 실패한 뒤 새로고침으로 성공한 경우에도 저장합니다.
- 오류 화면에 예외 원문(예: `Unable to resolve host ...`)을 그대로 보여 주던 것을 네트워크 오류·서버 오류·도시 없음·위치 확인 불가에 맞는 한글 안내로 바꿨습니다.
- 저장된 설정을 ViewModel이 만들어질 때 한 번만 읽습니다. 화면을 돌릴 때마다 설정을 다시 읽고 날씨를 다시 조회하던 것, 시작할 때 기본 도시 "서울"을 먼저 조회한 뒤 저장된 도시를 다시 조회하던 것, 첫 화면이 기본 테마로 잠깐 보이던 것을 고쳤습니다.
- 알림 권한을 방금 허용했을 때 다음 날씨 갱신을 기다리지 않고 바로 알림을 표시합니다. 알림을 끄거나 권한이 없어지면 남아 있던 알림을 지웁니다.

### Removed
- 설정의 "실시간 날씨 속보/경보 수신" 스위치를 삭제했습니다. 값만 저장되고 아무 동작도 하지 않았습니다.
- "발송 테스트" 버튼 3개와 하드코딩된 폭우·폭설·미세먼지 예시 경보 알림을 삭제했습니다. 실제 날씨와 무관한 경보를 보냈습니다.
- 쓰이지 않게 된 알림 채널 `weather_alerts`를 앱 시작 시 삭제합니다.

### Security
- `android:allowBackup`을 `false`로 바꾸고 백업·기기 간 전송 규칙에서 SharedPreferences를 제외했습니다. 마지막 도시와 현재 위치 좌표가 클라우드 백업에 들어가지 않습니다. 기기를 바꾸면 설정은 옮겨지지 않습니다.

### Documentation
- `PLAY_STORE.md`를 현재 앱 기준으로 다시 썼습니다. 예전 Flutter 판의 기능 목록(자외선 지수, 16일 예보, 위젯, 즐겨찾기, 경보 알림)을 지웠습니다.
- `play_store/listing/PLAY_CONSOLE_INTAKE.md`의 스토어 문구와 데이터 안전 항목을 실제 권한·데이터 흐름(대략적인 위치를 Open-Meteo로 전송)에 맞췄습니다.
- 개인정보 처리방침(`PRIVACY_POLICY.md`, `website/privacy-policy.html`)에서 "날씨 경보 알림"을 지우고 백업 제외를 적었습니다.

### Build / CI
- `versionCode 207 → 208`, `versionName "2.0.7" → "2.0.8"`로 bump 했습니다.

### Verification
- 로컬 Gradle 빌드와 에뮬레이터·기기 실행은 하지 않았습니다.
- PR #69의 GitHub Actions `Android CI`에서 단위 테스트(`./gradlew test`)와 디버그 빌드(`./gradlew assembleDebug`)가 통과했습니다.
- `Android CI`의 에뮬레이터 앱 실행 스모크는 main에서도 2026-11-27부터 실패하고 있어(러너의 에뮬레이터가 하드웨어 가속 없이 실행돼 부팅하지 못함) 앱 실행 확인으로 쓰지 못했습니다.
- 권한 요청 흐름, 알림 모양, 설정 화면 이동, 새로 추가한 화면 요소의 배치는 실제 기기에서 확인하지 않았습니다.

## v2.0.7 - 2026-12-25

### Changed
- 런처 아이콘을 새 그림(짙은 남색 바탕의 초승달·구름·바람)으로 바꿨습니다. 적응형 아이콘, Android 13 이상의 테마 아이콘, 구형 런처용 비트맵을 모두 같은 그림으로 맞췄습니다.
- GitHub Pages 랜딩 페이지와 개인정보 처리방침 페이지에 쓰는 아이콘(`website/assets/icon_512.png`)을 새 그림으로 바꿨습니다.

### Fixed
- 오늘의 최고/최저 기온을 현재 기온 ±2℃로 지어내던 것을 Open-Meteo 일별 최고/최저(`temperature_2m_max/min`) 값으로 바꿨습니다.
- 미세먼지 등급 색상이 `Color.parseColor`가 읽지 못하는 형식이라 등급과 무관하게 기본 파란색만 나오던 문제를 고쳤습니다.
- 대기질 값이 없을 때 PM 0·"좋음"으로 표시하거나 PM10 농도를 AQI로 대신 쓰던 것을 "정보 없음" 표시로 바꿨습니다. 대기질 서버만 실패하면 날씨 화면 전체가 오류가 되던 것도 대기질 칸만 "정보 없음"이 되도록 했습니다.
- 시간별 예보 배열의 `null` 값을 0℃·맑음으로 채우거나 크래시가 날 수 있던 것을, 값이 없는 슬롯을 건너뛰도록 했습니다. 모든 슬롯이 과거일 때 지난 시간을 예보로 보여 주던 것도 고쳤습니다.
- 앞선 날씨 요청(앱 시작 시 기본 도시 "서울" 등)이 늦게 끝나면 새로 고른 도시의 결과를 덮어쓰던 경쟁 상태를 고쳤습니다. 새 요청이 시작되면 이전 요청을 취소합니다.

### Removed
- 새 아이콘으로 바뀌면서 쓰지 않게 된 옛 적응형 아이콘 벡터 `ic_launcher_background.xml`, `ic_launcher_foreground.xml`을 삭제했습니다.

### Security
- 키스토어를 두는 로컬 폴더 `.keystore/`를 `.gitignore`에 추가했습니다. 이 폴더에서 git이 추적하던 파일은 없습니다.

### Build / CI
- 버전 태그를 push하면 GitHub Actions(`play-release.yml`)가 Play용 AAB를 빌드해 업로드 키 지문을 확인한 뒤 Play 비공개 테스트(alpha) 트랙에 올리도록 했습니다. 실행은 GitHub 환경 `play`의 승인을 거칩니다.
- GitHub Release에는 서명 APK만 올리고 AAB는 올리지 않도록 `release.yml`을 바꿨습니다.
- `versionCode 206 → 207`, `versionName "2.0.6" → "2.0.7"`로 bump 했습니다.

### Verification
- 로컬 Gradle 빌드와 에뮬레이터 실행은 하지 않았습니다. PR의 GitHub Actions `Android CI`(단위 테스트, 디버그 빌드, 에뮬레이터 앱 실행 스모크)로 확인합니다.
- 아이콘은 적응형 레이어를 원형·둥근 사각형·사각형으로 잘라 본 미리보기와 테마 아이콘에 색을 입힌 미리보기로 확인했습니다. 실기기 런처에서는 확인하지 않았습니다.

## v2.0.6 - 2026-05-27

### Changed
- 앱 상단 브랜드 문구와 테스트 알림 제목에 남아 있던 이전 `Skyline Weather`/`skyline` 표기를 `Zephyr Sky`로 정렬했습니다.
- 내부 설정 저장소 이름을 `zephyr_sky_prefs`로 전환하고, 기존 `skyline_weather_prefs` 값은 새 저장소로 복사해 사용자 설정이 유지되도록 했습니다.

### Documentation
- 배포/Play Store 문서의 예전 `zephyr-sky` Pages URL을 현재 `zephyr-sky-android` URL로 정렬했습니다.
- ROADMAP의 이전 에디토리얼 저널/Gemini/CameraX 중심 설명을 현재 Zephyr Sky 미니멀 날씨 앱 기준으로 갱신했습니다.

### Build / CI
- `versionCode 205 → 206`, `versionName "2.0.5" → "2.0.6"`로 bump 했습니다.

### Verification
- 로컬 `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat test --no-daemon` 성공.
- 로컬 `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat lint --no-daemon` 성공.
- 로컬 `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat assembleDebug --no-daemon` 성공.

## v2.0.5 - 2026-05-26

### Added
- 추천 도시 칩을 제거하고, 사용자가 직접 권한을 허용했을 때 현재 위치 기반으로 날씨를 선택하는 버튼을 추가했습니다.
- 현재 위치 선택 시 마지막 위치 좌표를 기기 내부에 저장해 다음 실행과 새로고침에서 같은 위치 기준으로 조회하도록 했습니다.

### Fixed
- Open-Meteo Geocoding API가 `서울` 같은 한글 도시 검색어를 직접 찾지 못하는 문제를 보정하기 위해 주요 한국 도시명을 영문 검색어로 정규화했습니다.

### Documentation
- GitHub Pages 랜딩 페이지를 Zephyr Sky 브랜드 정체성, 현재 Android 빌드 기능, Play Store 준비 에셋을 보여주는 구조로 개편했습니다.
- README를 현재 v2.0.3 코드 기준의 권한, 데이터 처리, 기술 스택, GitHub Pages/Play Store 안내로 정리했습니다.
- 개인정보 처리방침 웹/마크다운 문서를 현재 빌드의 도시 검색, Open-Meteo 연동, 선택 알림, 로컬 설정 저장 기준으로 갱신했습니다.
- README, GitHub Pages, 개인정보 처리방침을 선택형 위치 권한과 현재 위치 기반 조회 동작에 맞춰 갱신했습니다.

### Verification
- 로컬 `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat test` 성공.
- 로컬 `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat lint` 성공.
- 로컬 `ANDROID_HOME=C:\Users\jeiel\AppData\Local\Android\Sdk` 지정 후 `.\gradlew.bat assembleDebug` 성공.

### Build / CI
- `versionCode 204 → 205`, `versionName "2.0.4" → "2.0.5"`로 bump 했습니다.
- GitHub Pages 배포용 `website/assets/`에 Play Store 아이콘, 피처 그래픽, 대표 스크린샷을 포함했습니다.

## v2.0.4 - 2026-05-25

### Added
- **브랜드 아이콘의 실제 앱 이식**: `play_store/assets/icon_512.png`에 저장된 최신 밤하늘 & 황금빛 Z 브랜드 디자인의 런처 아이콘을 실제 앱 리소스(`mipmap-*`)로 LANCZOS 방식을 통해 자동 리사이징 적용 및 이식했습니다.
- **적응형 아이콘(Adaptive Icon) 현대화**: API 26 이상 기기를 위하여 `ic_launcher_background.xml`과 `ic_launcher_foreground.xml`을 어두운 밤하늘 딥네이비 테마 및 입체적인 링 형상, 황금 Z 기호 및 은은한 초승달/별빛 벡터 패스로 리디자인했습니다.
- **아이콘 변환 자동화 유틸리티**: 512px 원본에서 Android mipmap 크기별 webp 아이콘을 추출해주는 `scripts/apply_launcher_icons.py` 파이썬 자동화 스크립트를 추가했습니다.

### Changed
- `versionCode 203 → 204`, `versionName "2.0.3" → "2.0.4"`로 bump 했습니다.
- `scripts/generate_assets.py` 실행을 통해 플레이스토어 등록용 피처 그래픽 및 스크린샷 3종을 최신 브랜드 정체성과 일치하도록 완전 갱신했습니다.

## v2.0.3 - 2026-05-23

### Added
- 실 날씨 데이터 연동: Open-Meteo Forecast / Geocoding / Air Quality API를 사용해 mock 데이터를 모두 실 응답으로 대체했습니다. API 키는 필요하지 않습니다.
- WMO 날씨코드(0~99)를 기존 conditionId 체계(Clear/Clouds/Rain/Snow/Thunderstorm/Atmosphere)로 매핑하는 헬퍼를 추가했습니다.
- `INTERNET`, `ACCESS_NETWORK_STATE` 권한을 매니페스트에 선언했습니다.

### Changed
- `WeatherRepository`의 `getCurrentWeather`/`getForecast`/`getFineDust`가 실제 네트워크 호출 기반으로 동작합니다. 도시명은 Open-Meteo Geocoding으로 위경도를 조회해 풀어냅니다.
- `versionCode 202 → 203`, `versionName "2.0.2" → "2.0.3"`로 bump 했습니다.

### Verification
- `./gradlew bundleRelease`를 키스토어 환경변수와 함께 실행하여 v2.0.3 서명 AAB 산출을 확인했습니다.

## v2.0.2 - 2026-05-22

### Fixed
- Android 패키지 식별자를 템플릿 값 `com.example`에서 `com.jeiel.zephyr_sky`로 정렬했습니다. Android Native 리뉴얼 전 v1.x 빌드와 동일한 식별자로 복귀해 Play Store 업데이트 경로를 유지합니다.

### Refactor
- `app/src/main`, `app/src/test`, `app/src/androidTest`의 14개 Kotlin 소스 파일을 `com/example/`에서 `com/jeiel/zephyr_sky/`로 이동하고 패키지/임포트 선언을 일괄 갱신했습니다.
- `app/build.gradle.kts`의 `namespace`와 `applicationId`, 그리고 versionCode/versionName 기본값을 v2.0.2 기준으로 정렬했습니다.

### Build / CI
- GitHub Actions `Android CI`의 에뮬레이터 스모크 테스트가 `com.jeiel.zephyr_sky/.MainActivity`를 실행하도록 갱신했습니다.

### Verification
- 로컬 `./gradlew test`는 Android SDK 경로를 명령 환경변수로 지정해 성공했습니다.
- 로컬 `./gradlew assembleDebug --no-configuration-cache`는 Android SDK 경로를 명령 환경변수로 지정해 성공했습니다.

## v2.0.1 - 2026-05-22

### Fixed
- Android 앱 런처 및 Activity 표시명이 템플릿 값 `Weather`로 보이던 문제를 `Zephyr Sky`로 정렬했습니다.

### Build / CI
- GitHub Actions CI를 Flutter 명령에서 Gradle Kotlin DSL 기반 `./gradlew test`, `./gradlew assembleDebug` 흐름으로 전환했습니다.
- 태그 릴리즈 워크플로우를 Gradle 기반 `assembleRelease` 및 `bundleRelease` 산출물 업로드 방식으로 전환했습니다.
- Gradle 프로젝트명을 `Zephyr Sky`로 변경하고, 릴리즈 서명 환경변수 처리를 GitHub Secrets 기반으로 정렬했습니다.
- `debug.keystore`가 없는 로컬/CI 환경에서도 Android 기본 debug signing으로 디버그 APK를 빌드할 수 있도록 보완했습니다.
- GitHub Actions `Android CI`에서 테스트, 디버그 빌드, 에뮬레이터 앱 실행 검증 성공을 확인했습니다.

### Documentation
- `DEPLOYMENT.md`를 Kotlin/Compose Android Native 빌드, 서명, 버전, 산출물 경로 기준으로 갱신했습니다.
- `README.md`의 로컬 빌드 안내를 Android SDK 경로 설정 기준으로 갱신했습니다.
- Nightseed Survivor 방식과 동일하게 GitHub Release용 수기 릴리즈 노트와 Play Console용 다국어 릴리즈 노트 파일을 분리 관리하도록 추가했습니다.
- 리뉴얼 이전 GitHub Issues 백로그를 모두 닫고, 리뉴얼 이후 기준으로 새 이슈를 시작할 수 있도록 정리했습니다.

### Verification
- 로컬 `test`는 Android SDK 경로를 명령 환경변수로 지정해 성공했습니다.
- 로컬 `assembleDebug --no-configuration-cache`는 Android SDK 경로를 명령 환경변수로 지정해 성공했습니다.
- GitHub Actions `Android CI` 런 `26274383792`에서 테스트, 디버그 빌드, 에뮬레이터 앱 실행 스모크 테스트 성공을 확인했습니다.

## v2.0.0 - 2026-05-22

### Changed
- **프레임워크 전면 개편**: 기존 Flutter 기반의 앱 구조를 완전히 갈아엎고 **Kotlin & Jetpack Compose 기반 Android 네이티브 에디토리얼 날씨 저널 앱**으로 아키텍처 및 코드를 완전 전환.
- **아키텍처 및 디자인 패턴**: Clean Architecture 및 Jetpack MVVM (ViewModel, StateFlow) 패턴을 채택하여 비즈니스 로직과 UI 분리.

### Added
- **Gemini AI 에디토리얼 저널 생성**: Google Firebase AI SDK를 연동하여 실시간 기상 상태에 기반한 고유의 에디토리얼 기사와 일기 본문을 생성하는 AI 저널 비서 구축.
- **Room Database 로컬 저장소**: 작성한 날씨 저널 및 사진 메타데이터를 기기에 영속화하여 오프라인에서도 조회할 수 있는 영속성 레이어 확보.
- **CameraX 미디어 통합**: 날씨를 직접 포착해 저널 기록에 시각적으로 풍부한 사진을 촬영 및 저장하는 기능을 내장.
- **Roborazzi 비주얼 회귀 테스트**: JUnit 4, Robolectric 및 Roborazzi를 통한 UI 스크린샷 렌더링 검증 테스트 자동화 마련.
- **Gradle 버전 카탈로그 & Gradle Wrapper**: Gradle 8.10.2 및 `libs.versions.toml` 카탈로그를 활용한 현대적인 빌드 의존성 체계 확보.

### Removed
- **Flutter 프레임워크 리소스 제거**: `lib/`, `ios/`, `web/`, `windows/`, `macos/`, `linux/`, `pubspec.yaml` 등 기존 하이브리드 리소스 전면 폐기.

---

## v1.3.1 - 2026-05-05

### Build / CI
- GitHub Actions Android 에뮬레이터 스모크 테스트의 실행 대상을 디버그 빌드 패키지(`com.jeiel.zephyr_sky.debug`)와 실제 `MainActivity` 컴포넌트 기준으로 보정해 액티비티 탐색 실패를 방지.

## v1.3.0 - 2026-05-04

### Added
- **다국어 지원 (한국어/영어):** 앱 전체를 한국어와 영어로 사용할 수 있도록 지원
- 언어 설정 기능 추가 (설정 화면에서 한국어/영어 전환 가능)
- ARB 파일 기반 지역화 시스템 구축 (100+ 개 문자열 키)
- 모든 UI 문자열을 지역화 키로 교체 (하드코딩 제거)
- **오프라인 모드 지원:** 네트워크 불가 시에도 캐시된 날씨 정보 표시
- 네트워크 상태 감지 및 오프라인 배너 UI 추가
- 캐시 만료 정책 (30분) 및 Stale-while-revalidate 패턴 적용
- API 실패 시 캐시 데이터 폴리백
- 검색 화면 오프라인 상태 대응

### Changed
- SettingsScreen에 언어 선택 메뉴 추가
- main.dart에 locale 초기화 및 AppLocalizations 통합
- WeatherRepository에 캐시 타임스탬프 및 만료 체크 추가

---

## v1.2.2 - 2026-05-04

### Fixed
- Dart 예약어(`Importance.default`, `Priority.default`) 충돌로 인한 빌드 오류 수정
- 상태바 알림 표시 안 됨 및 권한 처리 로직 수정
- `settingsProvider` import 누락 및 `geocoding` 3.0.0 호환성 수정
- AndroidX 호환성 및 Java 21 빌드 환경 최적화
- Proguard 규칙 보완으로 릴리즈 빌드 실패 해결

### Changed
- 주간 예보 접기/펼치기 기능 추가
- UV 지수 표시 복구 및 역지오코딩 기반 위치명 표시
- 내비게이션 뎁스 유지 및 상태바 알림 설정 로직 보완

### Build / CI
- AAB 빌드 추가 및 GitHub Release에 APK/AAB 동시 업로드
- 태그 푸시 전 버전 검증 스크립트 추가
- `DEPLOYMENT.md` 배포 절차 보완

### Documentation
- Play Store 출시 가이드(`PLAY_STORE.md`) 추가
- 키스토어 생성 스크립트 및 빌드 최적화 문서 작성

---

## v1.2.0 - 2026-04-22

### Changed
- 모든 텍스트에 그림자(Shadow) 적용 및 반투명 배경 카드 농도 조절로 그라데이션 위 시인성 대폭 강화
- 상세 기상 정보(AQI, 기압, 시정 등)를 그리드 형태로 변경하여 시각적 혼잡도 감소
- 하단 액션 버튼을 상단 우측 햄버거 메뉴(Drawer)로 통합하여 메인 화면 공간 확보
- 스크롤 다운 새로고침(Pull-to-Refresh) 전면 적용
- 시간별 예보 영역에 스크롤 가능 여부 시각적 힌트 추가
- 주간 예보 데이터를 핵심 정보 위주로 컴팩트하게 구성
- 자외선(UV), 대기질(AQI) 등 색상 지표 위젯의 가용성 및 대비 보완
- 차트 내 텍스트 시인성 및 가독성 개선

### Fixed
- 설정 화면의 버전 표기 오류 수정 (1.1.0 → 1.2.0)

---

## v1.1.0 - 2026-04-22

### Added
- AQI(대기질 지수) 실시간 표시 및 등급 안내
- UV Index(자외선 지수) 및 위험 등급 안내
- 48시간 시간별 예보 (기존 24시간에서 확장)
- 16일 일별 예보 (기존 7일에서 확장)
- 강수 확률 시간별/일별 표시
- 일출/일몰 시간 정보
- 상세 기상 정보 (기압, 시정, 이슬점, 구름량)
- 날씨 경고 시스템 (강한 바람, 한파, 고온, 자외선, 대기질)
- 설정 화면 (다크 모드, °C/°F 단위 토글, 알림, 즐겨찾기)
- fl_chart 기반 기온 추이 선 그래프 및 강수 확률 막대 그래프
- 안드로이드 홈 스크린 위젯 (home_widget)
- 야외 활동 지수 (0-100 점수, 진행 바, 권장 메시지)
- 단위 테스트 10개 케이스 추가

### Documentation
- 상위 날씨 앱 분석 기반 개발 로드맵(ROADMAP.md) 작성
- README.md 전체 한국어 정리 및 기술 스택 대폭 강화

---

## v1.0.8 - 2026-04-21

### Build / CI
- 릴리즈 키스토어 서명 설정 추가 (GitHub Secrets 기반)
- AAB 빌드 제거, APK 중심 릴리즈로 단순화

### Documentation
- 배포 가이드(DEPLOYMENT.md) 업데이트 (릴리즈 서명, 태그 빌드 흐름)
- 버전 관리 체계 및 빌드번호 덮어쓰기 동작 명시

---

## v1.0.6 - 2026-04-21

### Fixed
- SDK 환경 최적화 및 pubspec.lock 초기화

### Build / CI
- AAB 빌드 제거, APK로 릴리즈 변경

---

## v1.0.5 - 2026-04-21

### Fixed
- R8(난독화) 빌드 에러 해결 — `proguard-rules.pro`에 보존 규칙 추가

### Build / CI
- GitHub Actions 릴리즈 테스트 자동화 추가

---

## v1.0.4 - 2026-04-21

### Build / CI
- GitHub Actions 빌드 결과물 경로 인식 오류 수정
- 빌드 결과물 확인(Check Build Artifacts) 단계 추가

---

## v1.0.3 - 2026-04-21

### Fixed
- Android 패키지명 불일치(`com.example.open_weather` vs `com.jeiel.zephyr_sky`)로 인한 런타임 크래시 해결
- `MainActivity.kt`를 올바른 경로로 이동 및 패키지 선언 수정
- `AndroidManifest.xml`에 `POST_NOTIFICATIONS`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` 권한 추가
- R8(난독화) 설정 추가 — Flutter 프레임워크 및 플러그인 클래스 보존

---

## v1.0.2 - 2026-04-21

### Changed
- Open Weather → Zephyr Sky 브랜드 리브랜딩 (앱 이름, 패키지명, 라벨 전면 교체)
- 브랜드 소개 랜딩 페이지(website/) 리뉴얼

### Fixed
- 앱 실행 프리즈(Freeze) 현상 수정 — `main.dart` 초기화 로직에 `try-catch` 안전 장치 추가
- `NotificationService` 초기화 시 안드로이드 알림 권한 요청 로직 보완

---

## v1.0.1 - 2026-04-21

### Security
- 보안 감사 결과 반영

---

## v1.0.0 - 2026-04-20

### Added
- Flutter 프로젝트 초기화 및 Clean Architecture 구조 수립
- 현재 위치 기반 날씨 정보 조회
- 전 세계 도시 검색
- 시간별 예보 (24시간) 및 일별 예보 (7일)
- 날씨 아이콘/설명 동적 표시
- 동적 그라데이션 UI
- 마지막 위치 저장 및 복원
- 날씨 캐싱
- 상태바 알림
- `LocaleDataException` 해결 — `initializeDateFormatting('ko_KR', null)` 추가
