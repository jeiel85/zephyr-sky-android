// 하늘 위에 해·달·별, 먼 산, 물, 그림을 얹고 비와 눈을 내린다.
in vec2 vUv;
flat in vec3 vZen; flat in vec3 vMid; flat in vec3 vHor; flat in vec3 vKey; flat in vec3 vAmb; flat in float vDay;
uniform sampler2D uSky;
uniform sampler2D uPlate;    // 풍경 그림. a가 0인 곳으로 하늘과 물이 보인다
uniform sampler2D uBarePlate; // 잎이 진 겨울
uniform sampler2D uSnowPlate; // 눈이 쌓인 겨울
uniform sampler2D uLights;   // 밤에 켜지는 불빛
uniform sampler2D uDepth;    // 가까울수록 1. 안개와 비가 거리만큼 가린다
uniform vec4 uFit;           // 그림 자리: 가로 배율, 세로 배율, 가로 밀기, 세로 밀기
uniform float uWater;        // 0 없음, 1 바다, 2 강
uniform sampler2D uFar;      // 먼 산이나 강 건너
uniform vec4 uFarFit;        // 가로 배율, 세로 배율, 지평선이 놓일 그림 높이. 가로 배율이 0이면 그리지 않는다
uniform float uTilt;         // 기울임(-1~1)
uniform float uBow;          // 무지개
uniform float uShow;         // 풍경이 드러난 정도. 장소를 바꿀 때 안개 속으로 사라졌다 나온다
uniform vec4 uPine[3];       // 늘 푸른 나무의 자리(가운데, 반지름)
uniform vec4 uMeteor;        // 별똥별: 떨어지는 자리, 지나간 정도, 밝기
uniform float uQuiet;        // 글씨가 놓일 위쪽을 눌러 준다
out vec4 outColor;

/** 잎이 진 정도. 0 여름·가을, 1 한겨울. */
float bareness() { return uLeaf <= 1.0 ? 0.0 : uLeaf <= 2.0 ? uLeaf - 1.0 : 3.0 - uLeaf; }
vec4 skyAt(vec2 uv, float lod) { vec4 s = textureLod(uSky, uv, lod); return vec4(unpack(s.rgb), s.a); }
float hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
vec2 hash2(vec2 p) { float n = hash(p); return vec2(n, hash(p + n + 7.7)); }
float n2(vec2 x) {
    vec2 p = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return textureLod(uNoise, (p + f + 0.5) / 256.0, 0.0).x;
}
float fbm(vec2 p) { return n2(p) * 0.5 + n2(p * 2.03 + 11.0) * 0.25 + n2(p * 4.1 + 5.0) * 0.125 + n2(p * 8.3 + 2.0) * 0.0625; }

vec3 stars(vec2 uv, float seen) {
    float asp = uRes.x / uRes.y;
    vec2 p = vec2(uv.x * asp, uv.y);
    vec3 c = vec3(0.0);
    for (int i = 0; i < 3; i++) {
        float k = 26.0 + float(i) * 23.0;
        vec2 g = p * k, id = floor(g), f = fract(g) - 0.5;
        vec2 r = hash2(id + float(i) * 31.0);
        float on = step(0.72 - float(i) * 0.05, r.x);
        vec2 at = (hash2(id + 3.0) - 0.5) * 0.7;
        float size = mix(0.016, 0.050, pow(r.y, 14.0)) * (k / 34.0);
        float tw = 0.72 + 0.28 * sin(uTime * (1.0 + r.y * 2.4) + r.x * 40.0);
        float d = length(f - at);
        float s = smoothstep(size, 0.0, d) + 0.05 * pow(r.y, 6.0) / (d * 30.0 + 0.6);
        c += on * s * tw * mix(vec3(0.72, 0.82, 1.0), vec3(1.0, 0.88, 0.74), step(0.7, r.y)) * mix(0.16, 1.7, pow(r.y, 7.0));
    }
    // 은하수
    vec2 q = mat2(0.80, 0.60, -0.60, 0.80) * (p - vec2(asp * 0.5, 0.78));
    float band = exp(-q.y * q.y * 46.0) * (0.35 + 0.9 * fbm(q * 7.0 + 4.0)) * (0.55 + 0.7 * n2(q * 60.0));
    float dust = smoothstep(0.42, 0.66, fbm(q * vec2(5.0, 11.0) + 20.0)) * exp(-q.y * q.y * 160.0);
    float glare = uMoonUp * sin(uMoon * 3.14159);
    c += band * (1.0 - dust * 0.80) * vec3(0.15, 0.18, 0.30) * 0.34 * (1.0 - glare * 0.95);
    if (uMeteor.w > 0.0) {
        vec2 dir = normalize(vec2(-0.86, -0.50)), d = p - vec2(uMeteor.x * asp, uMeteor.y) - dir * uMeteor.z * 0.62;
        float along = dot(d, -dir), off = abs(dot(d, vec2(-dir.y, dir.x)));
        c += vec3(0.85, 0.93, 1.0) * uMeteor.w * smoothstep(0.0, 0.004, along) * exp(-along * 21.0) * smoothstep(0.0013, 0.0, off) * 1.7;
    }
    return c * seen;
}

vec3 sun(vec2 uv, float clear) {
    vec2 d = (uv - uSunAt) * vec2(uRes.x / uRes.y, 1.0);
    float r = length(d);
    float up = smoothstep(-3.0, 1.0, uAlt);
    float big = mix(0.034, 0.022, smoothstep(0.0, 25.0, uAlt));
    float high = smoothstep(4.0, 24.0, uAlt);
    float disc = mix(smoothstep(big, big * 0.88, r), exp(-r * r / (big * big * 0.55)), high);
    vec3 c = vKey * disc * mix(4.0, 9.0, high) * clear * clear;
    c += vKey * exp(-r * 15.0) * 0.9 * high * clear;
    c += vKey * (0.052 / (r * 5.5 + 0.10)) * exp(-r * 4.2) * (0.35 + 0.65 * clear);
    // 옅은 빛살
    float a = atan(d.y, d.x);
    float ray = n2(vec2(a * 5.0 + 10.0, uTime * 0.05)) * n2(vec2(a * 11.0 + 40.0, 3.0 - uTime * 0.03));
    c += vKey * ray * exp(-r * 5.0) * 0.16 * clear;
    return c * up;
}

vec3 moon(vec2 uv, float clear, float night) {
    vec2 d = (uv - uMoonAt) * vec2(uRes.x / uRes.y, 1.0) / 0.029;
    float r = length(d);
    float glow = 0.30 * (0.35 + 0.65 * sin(uMoon * 3.14159));
    vec3 c = vec3(0.62, 0.74, 1.0) * glow * (exp(-r * 0.62) * 0.55 + exp(-r * 0.16) * 0.10) * (0.3 + 0.7 * clear);
    if (r < 1.02) {
        float z = sqrt(max(0.0, 1.0 - r * r));
        vec3 n = vec3(d, z);
        float ph = uMoon * 6.28318;
        vec3 l = vec3(sin(ph), 0.12, -cos(ph));
        float lit = smoothstep(-0.05, 0.22, dot(n, normalize(l)));
        vec2 s = d * (1.0 + 0.35 * r * r);
        float sea = smoothstep(0.42, 0.62, fbm(s * 1.5 + 31.0)) * 0.36 + (fbm(s * 5.0) - 0.45) * 0.30;
        vec3 face = vec3(1.0, 0.965, 0.89) * (1.0 - sea) * (0.72 + 0.28 * z) * 1.15;
        c = mix(c, face * lit * mix(0.45, 1.0, night) + c * 0.6 * (1.0 - lit) + vec3(0.010, 0.013, 0.02) * (1.0 - lit), smoothstep(1.02, 0.97, r) * clear);
    }
    return c * uMoonUp;
}

vec3 above(vec2 uv, float blur) {
    vec4 s = skyAt(uv, blur);
    float night = 1.0 - smoothstep(-13.0, -4.0, uAlt);
    vec3 c = s.rgb;
    float clear = smoothstep(0.12, 0.92, s.a);
    c += stars(uv, night * clear * clear * smoothstep(uHorizon - 0.02, uHorizon + 0.22, uv.y));
    c += moon(uv, clear, night) + sun(uv, clear);
    if (uBow > 0.0) {
        vec2 d = (uv - vec2(1.0 - uSunAt.x, uHorizon - 0.16)) * vec2(uRes.x / uRes.y, 1.0);
        float k = (length(d) - 0.405) / 0.040;
        vec3 band = clamp(vec3(1.0) - abs(vec3(k - 0.86, k - 0.50, k - 0.14)) * vec3(2.6, 2.7, 2.6), 0.0, 1.0);
        float two = (length(d) - 0.505) / 0.052;
        vec3 weak = clamp(vec3(1.0) - abs(vec3(two - 0.14, two - 0.50, two - 0.86)) * 2.6, 0.0, 1.0);
        c += (band * 0.50 + weak * 0.10) * uBow * vKey * 0.42 * smoothstep(uHorizon - 0.02, uHorizon + 0.16, uv.y);
    }
    return c;
}

/** 먼 공기는 하늘보다 덜 파랗다. */
vec3 dull(vec3 c) { return mix(c, vec3(dot(c, vec3(0.3, 0.55, 0.15))) * vec3(0.98, 1.0, 1.05), 0.34); }

vec3 leaves(vec3 a, vec2 puv) {
    float green = clamp((a.g - max(a.r * 0.94, a.b * 1.15)) * 7.0, 0.0, 1.0);
    if (uLeaf <= 0.0 || green <= 0.0) return a;
    float lum = dot(a, vec3(0.3, 0.6, 0.1));
    float pick = fbm(puv * vec2(15.0, 21.0));
    vec3 fall = mix(vec3(1.75, 0.42, 0.13), vec3(1.75, 1.02, 0.18), smoothstep(0.32, 0.58, pick)) * lum * 1.35;
    vec3 bare = vec3(1.12, 0.96, 0.76) * lum * 0.86;
    vec3 to = uLeaf <= 1.0 ? mix(a, fall, uLeaf) : uLeaf <= 2.0 ? mix(fall, bare, uLeaf - 1.0) : mix(bare, a, uLeaf - 2.0);
    for (int i = 0; i < 3; i++) if (uPine[i].z > 0.0) green *= smoothstep(0.82, 1.12, length((puv - uPine[i].xy) / uPine[i].zw));
    return mix(a, to, green);
}

/** 먼 산과 강 건너. 그림의 붉은기 없는 값에 공기를 겹겹이 입힌다. 멀고 높을수록 하늘빛에 잠긴다. */
vec3 ridges(vec2 uv, vec3 c, float blur) {
    vec2 p = vec2((uv.x - 0.5) * uFarFit.x + 0.5 + uTilt * 0.004, (uv.y - uHorizon) * uFarFit.y + uFarFit.z);
    if (p.y <= 0.0 || p.y >= 1.0) return c;
    vec4 t = textureLod(uFar, p, blur);
    if (t.a < 0.004) return c;
    vec3 a = leaves(pow(t.rgb / max(t.a, 0.02), vec3(2.2)), p * 2.0);
    float lum = dot(a, vec3(0.3, 0.6, 0.1));
    a = mix(a, mix(a, lum * vec3(1.16, 0.98, 0.84), 0.72), bareness());
    vec2 d = (uv - uSunAt) * vec2(uRes.x / uRes.y, 1.0);
    float side = exp(-length(d) * 1.8), day = smoothstep(-4.0, 6.0, uAlt);
    a = mix(a, vec3(0.70, 0.77, 0.86) * (0.35 + lum * 2.6), uWhite * smoothstep(0.02, 0.16, lum + 0.05));
    vec3 lit = a * (vAmb * 1.55 + vKey * mix(0.08, 0.62, day) * (0.55 + side));
    // 공기의 빛깔은 그 뒤 하늘에서 가져온다. 그래야 먹구름 아래의 산이 하늘보다 밝아지지 않는다
    vec3 air = dull(skyAt(vec2(uv.x, uHorizon + 0.16), 4.0).rgb) * 0.80 + vAmb * 0.06 + vKey * side * 0.04 * day;
    // 그림에서 푸르고 옅은 곳일수록 멀다
    float far = clamp(smoothstep(-0.02, 0.06, a.b - a.r) * 0.35 + smoothstep(0.0, 0.22, uv.y - uHorizon) * 0.42 + 0.10, 0.0, 0.85);
    far += smoothstep(0.045, 0.0, uv.y - uHorizon) * 0.28 + uFog * 0.75 + uRain * 0.30 + uSnow * 0.28;
    // 비가 그친 산허리에 걸린 안개
    float belt = fbm(vec2(uv.x * 3.2 - uDrift * 0.03, uv.y * 11.0)) ;
    far += smoothstep(0.46, 0.70, belt) * (0.16 + 0.5 * uFog + 0.35 * uRain) * smoothstep(0.24, 0.03, uv.y - uHorizon);
    return mix(c, mix(lit, air, clamp(far + uDust * 0.45, 0.0, 0.98)), t.a * uShow);
}

vec3 water(vec2 uv, vec3 behind) {
    float asp = uRes.x / uRes.y;
    float depth = max(uHorizon - uv.y, 0.0);
    float z = 0.055 / (depth + 0.006);
    vec2 w = vec2((uv.x - 0.5) * asp * z * 5.0, z * 5.0);
    float sea = step(uWater, 1.5);
    float t = uTime * mix(0.35, 0.9, sea);
    float rough = mix(0.10, 0.34, sea) * (0.45 + abs(uWind) * 1.1 + uRain * 0.5);
    float a = n2(w * vec2(0.55, 1.5) + vec2(t * 0.5 + uDrift * 0.2, t)) + 0.55 * n2(w * vec2(1.3, 3.4) - vec2(t * 0.7, t * 1.3)) + 0.3 * n2(w * vec2(3.1, 7.7) + vec2(t, -t * 1.7));
    a = (a - 0.92) * rough;
    vec2 m = vec2(uv.x + a * 0.075 * (0.25 + depth * 4.0), uHorizon + depth * mix(0.95, 1.25, sea) + a * 0.16 * (0.15 + depth * 5.0));
    m.y = clamp(m.y, uHorizon + 0.002, 0.995);
    vec3 r = above(m, 1.0);
    if (uFarFit.x > 0.0) r = ridges(m, r, 1.5);
    float fres = mix(0.34, 0.90, exp(-depth * mix(6.0, 7.0, sea)));
    vec3 deep = mix(vec3(0.030, 0.105, 0.115), vec3(0.018, 0.115, 0.165), sea) * (vAmb * 1.6 + vKey * 0.36);
    vec3 c = mix(deep, r, fres);
    // 물에 떠 있거나 물가에 선 것이 비친다
    for (int i = 0; i < 4; i++) {
        float up = 0.007 + float(i) * 0.011;
        vec2 at = vec2((uv.x + a * 0.05 - 0.5) * uFit.x + 0.5 + uFit.z + uTilt * 0.012, (uv.y + up * (1.0 + a)) * uFit.y + uFit.w);
        vec4 near = mix(textureLod(uPlate, at, 1.5), textureLod(uBarePlate, at, 1.5), bareness());
        c = mix(c, pow(near.rgb / max(near.a, 0.02), vec3(2.2)) * (vAmb * 0.9 + vKey * 0.16), near.a * (0.42 - float(i) * 0.09));
    }
    // 윤슬. 해가 낮을수록 길게 늘어선다
    vec2 lamp = mix(uMoonAt, uSunAt, smoothstep(-7.0, -2.0, uAlt));
    float path = exp(-pow((uv.x - lamp.x) * asp / (0.030 + depth * 0.42), 2.0));
    float spark = smoothstep(0.60, 0.92, n2(w * vec2(2.3, 8.0) + vec2(t * 1.6, -t * 2.2)) * 0.6 + n2(w * vec2(5.3, 17.0) - vec2(t * 2.0, t)) * 0.45);
    float bright = mix(0.35 * uMoonUp * sin(uMoon * 3.14159), 1.0, smoothstep(-7.0, -2.0, uAlt)) * (1.0 - smoothstep(0.55, 0.95, uCloud));
    c += vKey * path * (spark * 1.5 + 0.06) * bright * mix(0.55, 1.0, sea) * smoothstep(0.0, 0.02, depth);
    if (sea > 0.5) {
        float swell = n2(vec2(w.x * 0.35 + uDrift * 0.1, w.y * 1.15 - t * 0.55));
        // 물마루를 따라 가늘고 잘게 끊긴다. 바람이 자면 거의 없다
        float rage = clamp(abs(uWind) * 1.3 + uStorm * 0.6, 0.0, 1.0);
        float crest = smoothstep(mix(0.018, 0.075, rage), 0.0, abs(swell + 0.09 * n2(w * vec2(1.7, 3.1)) - 0.66));
        float torn = smoothstep(mix(0.66, 0.42, rage), 0.86, n2(w * vec2(2.6, 7.0) + vec2(t * 0.8, 0.0)) * 0.6 + n2(w * vec2(7.3, 17.0)) * 0.5);
        float foam = crest * torn * smoothstep(0.02, 0.12, depth) * mix(0.25, 1.4, rage);
        c = mix(c, vec3(0.86, 0.92, 0.95) * (vAmb * 1.25 + vKey * 0.35), foam * 0.55);
    }
    // 수평선은 공기에 녹는다
    c = mix(behind, c, smoothstep(0.0, 0.012, depth) * 0.75 + 0.25);
    return mix(c, mix(vHor, vAmb, 0.4), clamp(exp(-depth * 26.0) * 0.55 + uFog * 0.75 * exp(-depth * 3.0), 0.0, 1.0));
}

float streaks(vec2 uv, float scale, float speed, float seed) {
    vec2 p = vec2(uv.x * uRes.x / uRes.y, uv.y);
    p.x += p.y * uWind * 0.32;
    p *= vec2(scale, scale * 0.16);
    float col = floor(p.x);
    p.y += uTime * speed + hash(vec2(col, seed)) * 19.0;
    vec2 id = vec2(col, floor(p.y));
    vec2 f = fract(p);
    float on = step(1.0 - 0.62 * uRain, hash(id + seed));
    float x = abs(f.x - 0.2 - 0.6 * hash(id + seed + 3.0));
    float cut = 0.35 + 0.45 * hash(id + seed + 8.0);
    float len = smoothstep(0.0, cut, f.y) * smoothstep(cut + 0.10, cut + 0.04, f.y);
    return on * smoothstep(0.075, 0.0, x) * len;
}

float flakes(vec2 uv, float scale, float speed, float seed, float soft) {
    vec2 p = vec2(uv.x * uRes.x / uRes.y, uv.y) * scale;
    p.x += uv.y * uWind * scale * 0.35 + uDrift * 0.06 * scale + sin(uv.y * 5.0 + uTime * 0.35 + seed) * 0.35;
    p.y += uTime * speed;
    vec2 id = floor(p), f = fract(p) - 0.5;
    vec2 r = hash2(id + seed);
    vec2 at = (r - 0.5) * 0.6 + vec2(sin(uTime * (0.5 + r.x) + r.y * 6.3), 0.0) * 0.12;
    float size = mix(0.05, 0.15, r.y);
    return step(1.0 - 0.80 * uSnow, r.x) * smoothstep(size, size * (1.0 - soft), length(f - at));
}

vec3 tone(vec3 c) {
    c *= 0.86;
    c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14);
    return pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2));
}

void main() {
    vec2 uv = vUv;
    vec3 c = above(uv, 0.0);
    if (uFarFit.x > 0.0) c = ridges(uv, c, 0.0);
    if (uWater > 0.0 && uv.y < uHorizon) c = mix(c, water(uv, c), uShow);

    // 멀리 내리는 비와 눈은 그림 뒤에 있다
    vec3 drop = vAmb * 1.5 + vKey * 0.35 + vec3(0.03);
    if (uRain > 0.0) c = mix(c, mix(vHor, vAmb, 0.5), uRain * 0.22 * smoothstep(uHorizon + 0.5, uHorizon, uv.y));
    if (uSnow > 0.0) c = mix(c, vec3(0.92, 0.95, 1.0) * drop, clamp(flakes(uv, 34.0, 1.6, 1.0, 1.0) * 0.45 + flakes(uv, 24.0, 1.5, 5.0, 0.9) * 0.55, 0.0, 1.0));

    vec2 puv = vec2((uv.x - 0.5) * uFit.x + 0.5 + uFit.z + uTilt * 0.012, uv.y * uFit.y + uFit.w);
    if (puv.y < 1.0) {
        // 바람에 잎과 풀이 흔들린다
        vec3 look = textureLod(uPlate, puv, 3.0).rgb;
        float soft = clamp((look.g - look.r) * 5.0 + 0.15, 0.0, 1.0);
        float gust = n2(vec2(puv.x * 3.0 - uDrift * 0.35, uTime * 0.25)) - 0.42;
        puv.x += (gust * 0.0065 + sin(uTime * 1.7 + puv.y * 22.0 + puv.x * 14.0) * 0.0011) * soft * (0.35 + abs(uWind) * 1.6);
        vec4 p = texture(uPlate, puv);
        vec4 sn = texture(uSnowPlate, puv);
        // 잎이 지고 나는 동안은 두 그림을 섞는다
        float bare = bareness();
        vec4 br = texture(uBarePlate, puv);
        float cover = mix(mix(p.a, br.a, bare), sn.a, uWhite);
        if (cover > 0.003) {
            vec3 a = pow(p.rgb / max(p.a, 0.02), vec3(2.2));
            if (uLeaf <= 2.0 && bare < 1.0) a = leaves(a, puv);
            a = mix(a, pow(br.rgb / max(br.a, 0.02), vec3(2.2)), bare);
            a = mix(a, pow(sn.rgb / max(sn.a, 0.02), vec3(2.2)), uWhite * mix(1.0, step(0.03, sn.a), step(uWhite, 0.99)));
            float far = 1.0 - smoothstep(0.12, 0.92, textureLod(uDepth, puv, 0.0).r);
            float day = smoothstep(-4.0, 6.0, uAlt), night = 1.0 - smoothstep(-13.0, -4.0, uAlt);
            vec2 d = (uv - mix(uSunAt, uMoonAt, night)) * vec2(uRes.x / uRes.y, 1.0);
            float side = exp(-length(d) * 1.6);
            // 그림의 밝은 면은 빛을, 어두운 면은 그늘을 받은 것으로 보고 두 빛을 나눠 준다
            float face = smoothstep(0.10, 0.62, dot(p.rgb / max(p.a, 0.02), vec3(0.3, 0.6, 0.1)));
            vec3 lit = a * (vAmb * mix(1.75, 1.35, face) + vKey * max(mix(0.08, 0.60, day), night * 0.55) * mix(0.30, 1.0, face) * (0.50 + 1.0 * side));
            // 비에 젖으면 어둡고 진해진다
            lit *= 1.0 - 0.20 * uRain * (1.0 - far);
            float wrap = 1.0 - mix(textureLod(uPlate, puv, 4.6).a, textureLod(uSnowPlate, puv, 4.6).a, uWhite);
            vec3 back = skyAt(vec2(uv.x, max(uv.y, uHorizon + 0.02)), 4.0).rgb;
            lit += (back * 0.42 + vKey * side * 0.30 * day) * wrap * wrap * (0.35 + a);
            vec3 haze = dull(skyAt(vec2(uv.x, uHorizon + 0.14), 4.0).rgb) * 0.80 + vAmb * 0.08;
            lit = mix(lit, haze, clamp(far * (0.13 + uRain * 0.42 + uSnow * 0.40 + uDust * 0.75) + uFog * mix(0.16, 1.05, sqrt(far)), 0.0, 0.97));
            // 창과 등에 켜지는 불
            float on = smoothstep(3.0, -7.0, uAlt) + 0.5 * uStorm * smoothstep(0.8, 1.0, uCloud);
            vec3 lamp = pow(textureLod(uLights, puv, 0.0).rgb, vec3(2.2)) * 3.2;
            lamp += pow(textureLod(uLights, puv, 2.5).rgb, vec3(2.0)) * 1.4 + pow(textureLod(uLights, puv, 5.0).rgb, vec3(1.7)) * 1.1;
            // 불빛 그림은 여름에 그렸다. 잎이 지거나 눈에 덮인 자리의 빛은 거둔다
            vec3 was = pow(textureLod(uPlate, puv, 2.5).rgb, vec3(2.2));
            lamp *= 1.0 - 0.88 * max(bare, uWhite) * clamp((was.g - max(was.r * 0.94, was.b * 1.15)) * 9.0, 0.0, 1.0);
            lit += lamp * clamp(on, 0.0, 1.0);
            lit += vec3(0.5, 0.6, 0.85) * a * uFlash * 1.5;
            c = mix(c, lit, cover * uShow);
        }
    }

    // 앞쪽의 비와 눈
    if (uRain > 0.0) {
        float r = streaks(uv, 96.0, 15.0, 1.0) * 0.26 + streaks(uv, 62.0, 11.0, 4.0) * 0.34 + streaks(uv, 38.0, 8.0, 9.0) * 0.42 + streaks(uv, 20.0, 5.6, 15.0) * 0.26;
        c += drop * r * (0.30 + 0.34 * uRain);
        c = mix(c, vAmb * 1.0 + vHor * 0.12, uRain * 0.16 * smoothstep(0.30, 0.0, uv.y));
    }
    if (uSnow > 0.0) {
        float s = flakes(uv, 15.0, 1.25, 11.0, 0.85) * 0.75 + flakes(uv, 9.0, 1.0, 17.0, 0.9) * 0.62 + flakes(uv, 5.0, 0.8, 23.0, 1.0) * 0.40;
        c = mix(c, vec3(1.0) * drop * 1.12, clamp(s, 0.0, 1.0));
    }
    c = mix(c, c * 0.72, uQuiet * smoothstep(0.55, 1.0, uv.y) * smoothstep(0.10, 0.45, dot(c, vec3(0.33))));
    vec2 v = uv - 0.5;
    c *= 1.0 - dot(v, v) * 0.34;
    vec3 o = tone(c);
    o += (texture(uNoise, gl_FragCoord.xy / 256.0).b - 0.5) / 160.0;
    outColor = vec4(o, 1.0);
}
