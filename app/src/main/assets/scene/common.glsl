uniform vec2 uRes;
uniform float uTime;      // 초. 바람에 밀리는 것은 uDrift를 쓴다
uniform float uDrift;     // 바람을 쌓은 거리
uniform float uHorizon;   // 지평선 높이(0~1)
uniform vec2 uSunAt;      // 화면 위 해(0~1, 가로세로)
uniform vec2 uMoonAt;
uniform float uAlt;       // 해 높이(도)
uniform float uMoon;      // 달 모양. 0 그믐, 0.5 보름, 1 다시 그믐
uniform float uMoonUp;    // 달이 떠 있는 정도
uniform float uCloud;
uniform float uStorm;     // 비구름의 어두움
uniform float uRain;
uniform float uSnow;
uniform float uFog;
uniform float uWind;      // -1~1
uniform float uFlash;     // 번개
uniform float uWhite;     // 쌓인 눈
uniform float uLeaf;      // 잎 색. 0 봄여름, 1 가을, 2 겨울
uniform sampler2D uNoise;

uniform float uDust;         // 미세먼지. 공기를 누렇게 흐린다

// 밝은 값을 그대로 담지 못하는 기기에서는 눌러 담았다가 편다
#ifdef PACKED
vec3 pack(vec3 c) { return sqrt(clamp(c / 6.0, 0.0, 1.0)); }
vec3 unpack(vec3 c) { return c * c * 6.0; }
#else
vec3 pack(vec3 c) { return c; }
vec3 unpack(vec3 c) { return c; }
#endif
