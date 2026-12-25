# Play Store 등록 가이드

Play Console 스토어 등록정보에 넣을 문구와 준비물을 정리한 문서입니다. 여기 적힌 기능은 **현재 Android(Kotlin/Jetpack Compose) 앱에 실제로 있는 것만** 적습니다. 예전 Flutter 판(v1.2.x)의 기능 목록은 2026-12-26에 지웠습니다.

- 최초 등록 때 쓴 항목별 입력 시트(콘텐츠 등급, 데이터 안전 등): [`play_store/listing/PLAY_CONSOLE_INTAKE.md`](play_store/listing/PLAY_CONSOLE_INTAKE.md)
- 빌드·서명·릴리즈 절차: [`DEPLOYMENT.md`](DEPLOYMENT.md), [`README.md`](README.md)의 "릴리스"

## 앱 기본 정보

| 항목 | 내용 |
|------|------|
| **앱 이름** | Zephyr Sky |
| **패키지명** | `com.jeiel.zephyr_sky` |
| **현재 버전** | `app/build.gradle.kts`의 `versionName` / `versionCode` |
| **카테고리** | 날씨 |
| **콘텐츠 등급** | 전체 이용가 |
| **가격** | 무료, 광고·인앱 결제 없음 |

## 스토어에 적으면 안 되는 것

아래 기능은 앱에 **없습니다.** 스토어 문구, 스크린샷 설명, 태그에 넣지 않습니다.

- 자외선(UV) 지수, 강수 확률, 시정, 이슬점
- 일별(주간) 예보, 48시간 예보, 기온·강수 그래프, 야외 활동 지수
- 즐겨찾기(여러 지역 저장)
- 홈 화면 위젯
- 날씨 경보 알림(강풍·한파·폭염·자외선·대기질), 앱이 닫혀 있을 때 갱신되는 알림

만들기로 정하면 구현한 뒤에 이 문서와 스토어 문구에 추가합니다.

## 스토어 등록정보 문구

### 한국어 (기본)

#### 간단한 설명 (80자 이내)
```
아름다운 그라데이션과 미니멀한 디자인의 날씨 앱
```

#### 자세한 설명
```
Zephyr Sky — 잔잔한 다크 톤의 미니멀 날씨 앱

지금 날씨와 오늘 하루의 흐름을 한 화면에서 확인합니다.

주요 기능
- 도시 이름으로 날씨 검색 (서울, 부산, 제주, Tokyo, New York 등)
- 버튼을 누르면 현재 위치의 날씨 조회 (선택)
- 현재 기온과 오늘의 최고·최저 기온
- 3시간 간격 시간별 예보
- 체감 온도, 습도, 바람, 기압, 구름량, 일출·일몰 시각
- 미세먼지(PM10)·초미세먼지(PM2.5)와 유럽 AQI 기준 대기질 등급
- 다크 / 라이트 / 시스템 테마, 섭씨·화씨 전환
- 현재 기온 알림 (선택): 앱을 열거나 새로고침했을 때의 기온을 알림창에 고정해 둡니다. 앱이 닫혀 있는 동안에는 갱신되지 않습니다.

개인정보
- 위치 권한은 현재 위치 버튼을 누를 때만, 알림 권한은 현재 기온 알림을 켤 때만 요청합니다.
- 도시 이름과 대략적인 좌표는 날씨 조회를 위해 Open-Meteo에만 전송합니다.
- 마지막 도시·좌표와 설정은 기기 안에만 저장하며 백업 대상에서 제외합니다.
- 광고와 분석 도구가 없습니다.

날씨 데이터: Open-Meteo (https://open-meteo.com)
```

### English

#### Short description (80 chars max)
```
A calm, minimal weather app with gradient skies
```

#### Full description
```
Zephyr Sky — a calm, minimal weather app

See the current weather and how the day unfolds on a single screen.

Features
- Search weather by city name (Seoul, Busan, Jeju, Tokyo, New York and more)
- Weather for your current location when you tap the location button (optional)
- Current temperature with today's high and low
- Hourly forecast in 3-hour steps
- Feels-like temperature, humidity, wind, pressure, cloud cover, sunrise and sunset
- PM10 and PM2.5 with an air quality grade based on the European AQI
- Dark / light / system theme, Celsius and Fahrenheit
- Current temperature notification (optional): pins the temperature from the last time you opened or refreshed the app. It is not updated while the app is closed.

Privacy
- Location permission is requested only when you tap the location button, and notification permission only when you turn the notification on.
- City names and approximate coordinates are sent only to Open-Meteo to fetch weather.
- Your last city, coordinates and settings stay on the device and are excluded from backup.
- No ads and no analytics.

Weather data: Open-Meteo (https://open-meteo.com)
```

> 앱 화면의 문구는 한국어와 영어가 섞여 있고 영어 전용 번역은 없습니다. 영어 등록정보를 올릴지는 그 점을 고려해 정합니다.

## 태그

```
날씨, 기상, 예보, 미니멀, 대기질, 미세먼지, 다크모드
weather, forecast, minimal, air quality, hourly, dark mode
```

## 그래픽 에셋

| 에셋 | 파일 | 상태 |
|------|------|------|
| 앱 아이콘 512×512 | `play_store/assets/icon_512.png` | **예전 그림** — v2.0.7에서 바꾼 런처 아이콘(`website/assets/icon_512.png`)과 다른 파일입니다. 스토어 아이콘을 바꿀 때 함께 교체합니다. |
| 피처 그래픽 1024×500 | `play_store/assets/feature_1024x500.png` | 준비됨 |
| 폰 스크린샷 1080×1920 | `play_store/assets/screenshots/*.png` | **목업** — `scripts/generate_assets.py`가 그린 그림이며 실제 앱 화면과 다릅니다. 실제 기기 캡처로 교체해야 합니다. |

스크린샷으로 쓸 수 있는 실제 화면: 현재 날씨(기온·최고/최저), 시간별 예보, 상세 정보(습도·풍속·체감·기압·구름량·일출/일몰), 대기질 카드, 도시 검색, 테마·알림 설정.

## 개인정보 처리방침

```
https://jeiel85.github.io/zephyr-sky-android/privacy-policy.html
```

- HTML: `website/privacy-policy.html`
- Markdown: `PRIVACY_POLICY.md`

앱의 권한이나 데이터 흐름이 바뀌면 두 파일과 Play Console의 데이터 안전 답변을 함께 고칩니다. 데이터 안전 항목의 코드 기준 정리는 `PLAY_CONSOLE_INTAKE.md` §4.8에 있습니다.

## 올리기 전 확인

- [ ] `./gradlew test`, `./gradlew assembleDebug` 통과 (CI `Android CI`)
- [ ] 스토어 문구가 위 "스토어에 적으면 안 되는 것"에 걸리지 않음
- [ ] 스크린샷이 실제 앱 화면임
- [ ] 데이터 안전 답변이 `PLAY_CONSOLE_INTAKE.md` §4.8과 같음(대략적인 위치 수집 포함)
- [ ] `play_store/release_notes/vX.Y.Z.txt`가 언어당 500자 이내
- [ ] 위치 권한 거부·알림 권한 거부 상태에서 앱이 안내를 보여 주는지 실제 기기에서 확인
