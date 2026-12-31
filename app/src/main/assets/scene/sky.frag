// 낮은 해상도로 하늘과 구름을 그린다. a에는 구름이 가리고 남은 정도를 적어 해·달·별이 구름 뒤로 숨게 한다.
in vec2 vUv;
flat in vec3 vZen; flat in vec3 vMid; flat in vec3 vHor; flat in vec3 vKey; flat in vec3 vAmb; flat in float vDay;
uniform sampler2D uPrev;
uniform float uBlend;     // 앞 장면을 얼마나 남길지
uniform int uFrame;
uniform int uSteps;       // 구름을 몇 걸음에 나눠 볼지. 기기가 버거우면 줄인다
out vec4 outColor;

float noise(vec3 x) {
    vec3 p = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    vec2 uv = p.xy + vec2(37.0, 239.0) * p.z + f.xy;
    vec2 rg = textureLod(uNoise, (uv + 0.5) / 256.0, 0.0).yx;
    return mix(rg.x, rg.y, f.z);
}

float shape(vec3 p, bool fine) {
    vec3 q = p * 1.35 + vec3(uDrift * 0.10, uTime * 0.004, 0.0);
    float n = noise(q) * 0.50 + noise(q * 2.03 + 3.1) * 0.25;
    q = q * 4.1 + vec3(uDrift * 0.05, 0.0, 1.7);
    n += noise(q) * 0.135;
    if (fine) n += noise(q * 2.07) * 0.082 + noise(q * 4.3) * 0.050 + noise(q * 9.1) * 0.018;
    else n += 0.075;
    return n;
}

const float LOW = 1.35;

float density(vec3 p, bool fine) {
    float thick = mix(1.15, 1.9, uStorm);
    float big = noise(vec3(p.xz * 0.30 + vec2(uDrift * 0.02, 4.0), 9.0));
    // 밑면의 높이를 자리마다 달리해 한 줄로 잘리지 않게 한다
    float h = (p.y - LOW - (noise(vec3(p.xz * 0.85, 21.0)) * 0.30 + big * 0.22)) / (thick - 0.42);
    if (h < 0.0 || h > 1.0) return 0.0;
    float cover = mix(0.66, 0.27, pow(uCloud, 0.9)) - (big - 0.5) * 0.34 * (1.0 - uCloud * 0.75);
    // 바닥은 평평하게, 위는 둥글게 부푼다
    float body = smoothstep(0.0, 0.22, h) * (1.0 - smoothstep(0.25, 1.0, h) * 0.32) - smoothstep(0.55, 1.0, h) * 0.14;
    return clamp((shape(p, fine) * body - cover) * 10.0, 0.0, 1.0);
}

vec3 dome(vec2 uv) {
    float h = clamp((uv.y - uHorizon) / (1.0 - uHorizon), 0.0, 1.0);
    vec3 c = mix(vHor, vMid, smoothstep(0.0, 0.42, h));
    c = mix(c, vZen, smoothstep(0.22, 1.0, h));
    // 해 쪽 지평선이 더 달아오른다
    vec2 d = (uv - uSunAt) * vec2(uRes.x / uRes.y, 1.0);
    float low = smoothstep(24.0, -1.0, uAlt) * smoothstep(-13.0, -2.0, uAlt);
    float near = exp(-dot(d, d) * 5.0) * 0.75 + exp(-length(d) * 9.0) * 0.8;
    c += vKey * near * low * 0.34 * (1.0 - 0.75 * smoothstep(0.7, 1.0, uCloud));
    c += vKey * exp(-length(d) * 5.5) * 0.10 * smoothstep(-2.0, 12.0, uAlt) * (1.0 - smoothstep(0.7, 1.0, uCloud));
    return c;
}

void main() {
    float asp = uRes.x / uRes.y;
    vec3 sky = dome(vUv);
    vec3 col = vec3(0.0);
    float left = 1.0;
    vec2 q = vec2((vUv.x - 0.5) * asp, vUv.y - uHorizon) * 1.9;
    vec3 rd = normalize(vec3(q.x, max(q.y, 0.002) + 0.035, 1.0));
    vec2 s = vec2((uSunAt.x - 0.5) * asp, uSunAt.y - uHorizon) * 1.9;
    vec2 m = vec2((uMoonAt.x - 0.5) * asp, uMoonAt.y - uHorizon) * 1.9;
    float night = 1.0 - smoothstep(-9.0, -3.0, uAlt);
    vec2 lamp = mix(s, m, night * step(0.01, uMoonUp));
    vec3 to = normalize(vec3(lamp.x, max(lamp.y, 0.02), 1.0));
    // 해를 마주 보면 구름이 온통 그늘지므로, 빛은 조금 앞쪽 위에서도 오게 한다
    vec3 light = normalize(vec3(to.x * 1.5, 0.42 + max(lamp.y, 0.0) * 0.7, -0.10));

    // 높은 새털구름
    if (rd.y > 0.03) {
        vec2 c = rd.xz / rd.y * 2.6;
        vec2 w = vec2(uDrift * 0.03, 0.0);
        float a = noise(vec3(c * vec2(0.35, 1.1) + w, 2.0)) * 0.55 + noise(vec3(c * vec2(0.9, 3.0) + w * 2.0, 5.0)) * 0.3 + noise(vec3(c * vec2(2.2, 7.0) + w * 3.0, 7.0)) * 0.15;
        float veil = smoothstep(0.50, 0.92, a) * smoothstep(0.05, 0.28, rd.y) * smoothstep(0.02, 0.35, uCloud) * (1.0 - smoothstep(0.75, 1.0, uCloud));
        sky = mix(sky, sky * 0.75 + vKey * 0.26 + vAmb * 0.22, veil * 0.55);
    }

    float thick = mix(1.15, 1.9, uStorm);
    float t0 = LOW / rd.y, t1 = (LOW + thick) / rd.y;
    if (uCloud > 0.02 && t0 < 34.0) {
        t1 = min(t1, t0 + 6.5);
        float dt = (t1 - t0) / float(uSteps);
        float jit = fract(texture(uNoise, gl_FragCoord.xy / 256.0).b + float(uFrame % 64) * 0.61803);   // 프레임마다 고르게 옮겨 몇 장만 섞어도 잡티가 사라진다
        float t = t0 + dt * jit;
        float mu = dot(rd, to);
        // 해 둘레의 은빛 테두리
        float phase = 0.55 + 1.5 * pow(max(mu, 0.0), 22.0) + 0.5 * pow(max(mu, 0.0), 5.0);
        vec3 shade = mix(vAmb * 0.44, vAmb * 0.30, uStorm);
        // 하늘을 덮은 구름도 결이 있어야 한다. 아랫배를 물결치듯 어둡고 밝게 나눈다
        vec2 b = (rd * t0).xz;
        float belly = noise(vec3(b * vec2(0.55, 0.95) + vec2(uDrift * 0.05, 0.0), 13.0)) * 0.55 + noise(vec3(b * vec2(1.3, 2.3) + vec2(uDrift * 0.08, 3.0), 17.0)) * 0.30 + noise(vec3(b * vec2(3.1, 5.2) + vec2(uDrift * 0.10, 7.0), 19.0)) * 0.15;
        float deck = smoothstep(0.62, 0.98, uCloud);
        float roll = mix(1.0, 0.48 + 1.05 * smoothstep(0.28, 0.72, belly), deck * 0.85);
        for (int i = 0; i < uSteps; i++) {
            vec3 p = rd * t;
            float d = density(p, true);
            if (d > 0.005) {
                float sun = density(p + light * 0.09, true) * 0.55 + density(p + light * 0.24, false) * 0.8 + density(p + light * 0.55, false) * 0.8;
                float beer = exp(-sun * mix(1.9, 2.8, uStorm));
                float powder = 1.0 - exp(-d * 3.2);
                float h = clamp((p.y - LOW) / thick, 0.0, 1.0);
                vec3 lit = vKey * beer * phase * mix(0.70, 1.0, powder) * 0.50 + shade * mix(0.62, 1.55, h) + vHor * 0.07 * (1.0 - h);
                lit *= roll;
                lit += vec3(0.75, 0.85, 1.0) * uFlash * 1.6 * exp(-length(p.xz - vec2(1.5, 5.0)) * 0.22) * (0.4 + d);
                float haze = 1.0 - exp(-max(t - 2.5, 0.0) * 0.050);
                lit = mix(lit, sky, haze);
                float a = 1.0 - exp(-d * dt * 11.0);
                col += lit * a * left;
                left *= 1.0 - a;
                if (left < 0.015) { left = 0.0; break; }
            }
            t += dt;
        }
        // 온통 흐린 날에는 틈으로 하늘이 새지 않는다
        col += shade * 1.5 * roll * left * deck * deck; left *= 1.0 - deck * deck;
        float far = smoothstep(34.0, 15.0, t0);
        col = mix(sky * (1.0 - left), col, far);
    }
    vec3 result = sky * left + col;
    result += vec3(0.55, 0.65, 0.9) * uFlash * 0.12;
    // 안개는 하늘 아래부터 지운다
    vec3 mist = mix(vHor, vAmb, 0.45);
    float f = uFog * (1.0 - smoothstep(0.1, 1.0, (vUv.y - uHorizon) / (1.0 - uHorizon)) * 0.55);
    result = mix(result, mist, f);
    left *= 1.0 - f;
    // 먼지 낀 날은 하늘이 낮게 누렇다
    result = mix(result, dot(result, vec3(0.33)) * vec3(1.06, 0.98, 0.80), uDust * (0.62 - 0.30 * smoothstep(uHorizon, 1.0, vUv.y)));
    left *= 1.0 - uDust * 0.6;
    outColor = mix(vec4(pack(result), left), texture(uPrev, vUv), uBlend);
}
