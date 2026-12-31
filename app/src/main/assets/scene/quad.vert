// 화면을 덮는 삼각형 하나. 하늘 색은 화면 전체에 하나씩이라 여기서 한 번만 정해 넘긴다.
layout(location = 0) in vec2 aPos;
out vec2 vUv;
flat out vec3 vZen;   // 머리 위
flat out vec3 vMid;   // 가운데
flat out vec3 vHor;   // 지평선
flat out vec3 vKey;   // 해나 달이 비추는 빛
flat out vec3 vAmb;   // 하늘이 두루 비추는 빛
flat out float vDay;  // 0 밤, 1 낮

vec3 hex(int c) { return pow(vec3((c >> 16) & 255, (c >> 8) & 255, c & 255) / 255.0, vec3(2.2)); }

void main() {
    gl_Position = vec4(aPos, 0.0, 1.0);
    vUv = aPos * 0.5 + 0.5;
    // 해 높이(도)마다 정한 하늘빛
    float at[8] = float[8](-18.0, -11.0, -6.0, -2.0, 2.0, 8.0, 20.0, 55.0);
    int zen[8] = int[8](0x040817, 0x081233, 0x142258, 0x1E3474, 0x24488F, 0x2462AE, 0x1E63BA, 0x1457AE);
    int mid[8] = int[8](0x0A1430, 0x16245A, 0x3E3D86, 0x8A4C8E, 0xBC788C, 0x8F97BE, 0x62A2DA, 0x4093D8);
    int hor[8] = int[8](0x16264A, 0x303A74, 0xA35A80, 0xE8623E, 0xFB8A3C, 0xFFB865, 0xD9DEDB, 0xB4DAF0);
    int key[8] = int[8](0x5E78B4, 0x5A6CB0, 0x8A5C8C, 0xFF5E2C, 0xFF8A44, 0xFFB264, 0xFFE2B4, 0xFFF3DC);
    float pow_[8] = float[8](0.20, 0.20, 0.30, 0.85, 1.55, 2.1, 2.6, 2.9);
    float a = clamp(uAlt, -18.0, 55.0);
    int i = 0;
    for (int k = 0; k < 7; k++) if (a >= at[k]) i = k;
    float f = smoothstep(0.0, 1.0, clamp((a - at[i]) / (at[i + 1] - at[i]), 0.0, 1.0));
    vZen = mix(hex(zen[i]), hex(zen[i + 1]), f);
    vMid = mix(hex(mid[i]), hex(mid[i + 1]), f);
    vHor = mix(hex(hor[i]), hex(hor[i + 1]), f);
    vKey = mix(hex(key[i]), hex(key[i + 1]), f) * mix(pow_[i], pow_[i + 1], f);
    vDay = smoothstep(-8.0, 8.0, uAlt);
    // 두꺼운 구름은 색을 걷고 하늘을 고르게 만든다. 노을은 구름 아래로 조금 남긴다.
    float over = max(smoothstep(0.50, 1.0, uCloud), max(uRain, uSnow) * 0.80);
    float lum = dot(vMid, vec3(0.25, 0.6, 0.15));
    vec3 grey = mix(vec3(0.80, 0.92, 1.10), vec3(0.62, 0.86, 1.12), uStorm) * lum * mix(1.05, 0.50, uStorm);
    vec3 glow = vHor * 0.35;
    vZen = mix(vZen, grey * 0.82, over * 0.92);
    vMid = mix(vMid, grey * 1.05, over * 0.88);
    vHor = mix(vHor, grey * 1.30 + glow * (1.0 - uStorm), over * 0.82);
    vKey *= mix(1.0, 0.24, over);
    // 해가 낮으면 그늘은 머리 위의 푸른빛만 받는다. 그래야 따뜻한 빛과 맞선다.
    float low = smoothstep(16.0, 1.0, uAlt) * smoothstep(-14.0, -3.0, uAlt) * (1.0 - over);
    vAmb = mix(vZen * 0.45 + vMid * 0.75 + vHor * 0.35, vZen * 1.15 + vMid * 0.34 + vHor * 0.05 + vec3(0.020, 0.026, 0.050), low) + vec3(0.010, 0.013, 0.022);
    // 달빛. 어두워도 풍경의 결은 보이게 한다
    float night = 1.0 - smoothstep(-13.0, -4.0, uAlt), moon = uMoonUp * sin(uMoon * 3.14159) * (1.0 - over * 0.8);
    vAmb += night * vec3(0.026, 0.044, 0.092) * (0.85 + 0.9 * moon);
    vKey *= mix(1.0, 0.35 + 1.5 * moon, night);
}
