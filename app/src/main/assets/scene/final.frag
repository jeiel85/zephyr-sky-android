// 다 그린 장면을 화면에 옮긴다. 자세히 볼 때는 뒤로 물러나 흐려지고, 비가 세차면 유리에 빗방울이 맺힌다.
in vec2 vUv;
uniform sampler2D uImage;
uniform float uVeil;    // 0 또렷함, 1 뒤로 물러남
uniform float uWet;     // 유리에 맺힌 빗방울
out vec4 outColor;

vec3 hash3(vec2 p) { vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973)); q += dot(q, q.yxz + 33.33); return fract((q.xxy + q.yzz) * q.zyx); }

/** 흘러내리는 방울과 그 자취. xy는 빛이 꺾이는 방향, z는 닦인 자리. */
vec3 slide(vec2 uv, float t) {
    vec2 grid = vec2(7.0, 1.6), p = uv * grid;
    float col = floor(p.x);
    vec3 r = hash3(vec2(col, 3.0));
    p.y += t * (0.10 + 0.16 * r.x) + r.y * 7.0;
    vec2 id = vec2(col, floor(p.y)), f = fract(p) - 0.5;
    vec3 k = hash3(id + 17.0);
    if (k.x > 0.55) return vec3(0.0);
    float wob = (sin(uv.y * 23.0 + k.y * 6.0) + sin(uv.y * 9.0)) * 0.10;
    float x = (k.z - 0.5) * 0.55 + wob * (0.5 - abs(k.z - 0.5));
    float tt = fract(t * (0.35 + 0.3 * k.y) + k.z);
    float y = -(smoothstep(0.0, 0.82, tt) * smoothstep(1.0, 0.82, tt) - 0.5) * 0.86;
    vec2 d = (f - vec2(x, -y)) / grid.xy * grid.xx;
    float drop = smoothstep(0.17, 0.02, length(d));
    float tail = smoothstep(0.075, 0.0, abs(f.x - x)) * smoothstep(-0.02, 0.06, f.y + y) * smoothstep(0.55, 0.0, f.y + y);
    return vec3(d * drop * 1.0, max(drop, tail * 0.75));
}

vec3 beads(vec2 uv, float k, float t) {
    vec2 p = uv * k, id = floor(p), f = fract(p) - 0.5;
    vec3 r = hash3(id);
    vec2 d = f - (r.xy - 0.5) * 0.6;
    float life = fract(t * 0.06 + r.z), grow = smoothstep(0.0, 0.08, life) * smoothstep(1.0, 0.55, life);
    float drop = smoothstep(0.24 * grow * (0.35 + r.x), 0.0, length(d)) * step(r.y, 0.38 * uWet + 0.10);
    return vec3(d * drop, drop);
}

vec3 soft(vec2 uv, float lod) {
    if (lod < 0.05) return textureLod(uImage, uv, 0.0).rgb;
    vec2 e = exp2(lod) / uRes * 0.75;
    vec3 c = textureLod(uImage, uv, lod).rgb * 0.28;
    for (int i = 0; i < 8; i++) { float a = float(i) * 0.7854; c += textureLod(uImage, uv + vec2(cos(a), sin(a)) * e * (i % 2 == 0 ? 1.0 : 1.6), lod).rgb * 0.09; }
    return c;
}

void main() {
    vec2 uv = vUv;
    float lod = uVeil * 5.2;
    if (uWet > 0.0) {
        vec2 q = vec2(uv.x * uRes.x / uRes.y, uv.y) * 2.1;
        vec3 a = slide(q, uTime), b = slide(q * 1.6 + 5.3, uTime * 1.1), c = beads(q, 16.0, uTime) + beads(q + 7.7, 27.0, uTime);
        vec2 bend = a.xy + b.xy * 0.7 + c.xy * 0.30;
        float clear = clamp(a.z + b.z + c.z, 0.0, 1.0);
        // 젖은 유리는 아주 조금 흐리고, 방울 속만 또렷하다
        lod = max(lod, uWet * 1.5 * (1.0 - clear));
        uv = clamp(uv - bend * 0.55 * uWet * (1.0 - uVeil), 0.002, 0.998);
        vec3 col = soft(uv, lod);
        col += clamp(dot(bend, vec2(-1.6, 3.2)), -0.10, 0.22) * uWet * (1.0 - uVeil);
        outColor = vec4(col * mix(1.0, 0.52, uVeil), 1.0);
        return;
    }
    outColor = vec4(soft(uv, lod) * mix(1.0, 0.52, uVeil), 1.0);
}
