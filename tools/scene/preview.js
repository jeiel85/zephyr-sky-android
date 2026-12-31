const hex = m => { const p = document.createElement('pre'); p.textContent = m; document.body.appendChild(p); };
const load = u => new Promise((ok, no) => { const i = new Image(); i.onload = () => ok(i); i.onerror = no; i.src = u; });
(async () => {
  const pics = {}; for (const k in IMG) pics[k] = await load(IMG[k]);
  const cv = document.createElement('canvas'); cv.width = W; cv.height = H;
  const gl = cv.getContext('webgl2', { preserveDrawingBuffer: true, antialias: false }); gl.getExtension('EXT_color_buffer_float'); gl.getExtension('OES_texture_float_linear');
  const head = '#version 300 es\nprecision highp float;precision highp int;precision highp sampler2D;\n';
  const make = f => { const p = gl.createProgram(); for (const [t, s] of [[gl.VERTEX_SHADER, SRC['quad.vert']], [gl.FRAGMENT_SHADER, SRC[f]]]) { const o = gl.createShader(t); gl.shaderSource(o, head + SRC['common.glsl'] + s); gl.compileShader(o); if (!gl.getShaderParameter(o, gl.COMPILE_STATUS)) hex(f + '\n' + gl.getShaderInfoLog(o)); gl.attachShader(p, o); } gl.linkProgram(p); if (!gl.getProgramParameter(p, gl.LINK_STATUS)) hex(gl.getProgramInfoLog(p)); return p; };
  const sky = make('sky.frag'), scn = make('scene.frag'), fin = make('final.frag');
  const b = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, b); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
  const tex = (img, rep) => { const t = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, t); gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, !rep); gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, !rep); gl.pixelStorei(gl.UNPACK_COLORSPACE_CONVERSION_WEBGL, gl.NONE); if (img) gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, img); else gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, 1, 1, 0, gl.RGBA, gl.UNSIGNED_BYTE, new Uint8Array(4)); gl.generateMipmap(gl.TEXTURE_2D); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR); const e = rep ? gl.REPEAT : gl.CLAMP_TO_EDGE; gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, e); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, e); return t; };
  const T = { none: tex(null) }; for (const k in pics) T[k] = tex(pics[k], k === 'noise');
  const sw = Math.round(W * SCALE), sh = Math.round(H * SCALE);
  const buf = () => { const t = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, t); gl.texStorage2D(gl.TEXTURE_2D, 7, gl.RGBA16F, sw, sh); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE); const f = gl.createFramebuffer(); gl.bindFramebuffer(gl.FRAMEBUFFER, f); gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, t, 0); return { t, f }; };
  let one = buf(), two = buf();
  for (const s of SHOTS) {
    const sc = SCENES[s.scene || 'valley'], day = s.day ?? 0.5;            // day: 0 해돋이, 1 해넘이, 그 밖은 밤
    const asp = W / H, tall = 1.5 * asp;                                    // 그림이 차지하는 높이
    const wide = Math.min(1, Math.max(0, (asp - 0.75) / 0.75)); sc.sink = Math.max(0, sc.horizon * tall * 1.04 - (0.50 - 0.13 * wide));   // SceneSpec.kt의 Framing과 같은 셈
    const fitX = 1 / 1.04, hor = sc.horizon * tall * 1.04 - sc.sink;
    const arc = Math.sin(Math.PI * day), alt = s.alt ?? (day >= 0 && day <= 1 ? arc * 58 : -Math.min(18, Math.abs(day < 0 ? day : day - 1) * 90));
    const u = { uRes: [W, H], uTime: s.t ?? 40, uDrift: s.drift ?? 12, uHorizon: hor, uSunAt: [0.10 + 0.80 * day, hor + (0.86 - hor) * (alt > 0 ? Math.pow(arc, 0.8) : alt / 40)], uMoonAt: [s.mx ?? 0.7, s.my ?? 0.74], uAlt: alt, uMoon: s.moon ?? 0.42, uMoonUp: s.moonup ?? (alt < -3 ? 1 : 0), uCloud: s.cloud ?? 0.3, uStorm: s.storm ?? 0, uRain: s.rain ?? 0, uSnow: s.snow ?? 0, uFog: s.fog ?? 0, uWind: s.wind ?? 0.2, uFlash: s.flash ?? 0, uWhite: s.white ?? 0, uLeaf: s.leaf ?? 0, uFit: [fitX, 1 / (tall * 1.04), 0, (sc.sink || 0) / (tall * 1.04)], uWater: sc.water || 0, uFarFit: sc.far ? [1 / sc.farZoom, (W && H) ? H / W * 1.5 / sc.farZoom : 0, 1 - sc.farBase + (sc.water ? 0 : 0.26 * wide), 0] : [0, 0, 0, 0], uTilt: 0, uBow: s.bow ?? 0, uQuiet: s.quiet ?? 0.6, uShow: s.show ?? 1, uDust: s.dust ?? 0, uMeteor: [0.8, 0.95, s.meteor ?? 0, s.meteor ? 1 : 0], uVeil: s.veil ?? 0, uWet: s.wet ?? 0 };
    const pines = new Float32Array(12); (sc.pines || []).forEach((p, i) => pines.set(p, i * 4));
    const set = p => { gl.useProgram(p); for (const k in u) { const l = gl.getUniformLocation(p, k); if (l) Array.isArray(u[k]) ? gl['uniform' + u[k].length + 'fv'](l, u[k]) : gl.uniform1f(l, u[k]); } };
    const bind = (p, list) => list.forEach(([n, t], i) => { gl.activeTexture(gl.TEXTURE0 + i); gl.bindTexture(gl.TEXTURE_2D, t); gl.uniform1i(gl.getUniformLocation(p, n), i); });
    const buf8 = window.big ||= (() => { const t = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, t); gl.texStorage2D(gl.TEXTURE_2D, 9, gl.RGBA8, W, H); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR); for (const k of [gl.TEXTURE_WRAP_S, gl.TEXTURE_WRAP_T]) gl.texParameteri(gl.TEXTURE_2D, k, gl.CLAMP_TO_EDGE); const f = gl.createFramebuffer(); gl.bindFramebuffer(gl.FRAMEBUFFER, f); gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, t, 0); return { t, f }; })();
    const N = 24;
    for (let i = 0; i < N; i++) { set(sky); gl.bindFramebuffer(gl.FRAMEBUFFER, two.f); gl.viewport(0, 0, sw, sh); bind(sky, [['uNoise', T.noise], ['uPrev', one.t]]); gl.uniform1f(gl.getUniformLocation(sky, 'uBlend'), i ? i / (i + 1) : 0); gl.uniform1i(gl.getUniformLocation(sky, 'uFrame'), i); gl.uniform1i(gl.getUniformLocation(sky, 'uSteps'), 26); gl.drawArrays(gl.TRIANGLES, 0, 3); [one, two] = [two, one]; }
    gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, one.t); gl.generateMipmap(gl.TEXTURE_2D);
    gl.bindFramebuffer(gl.FRAMEBUFFER, buf8.f); gl.viewport(0, 0, W, H); set(scn); gl.uniform4fv(gl.getUniformLocation(scn, 'uPine'), pines); const n = s.scene || 'valley';
    bind(scn, [['uNoise', T.noise], ['uSky', one.t], ['uPlate', T[n] || T.none], ['uBarePlate', T[n + '_bare'] || T.none], ['uSnowPlate', T[n + '_snow'] || T.none], ['uLights', T[n + '_light'] || T.none], ['uDepth', T[n + '_depth'] || T.none], ['uFar', T[sc.far] || T.none]]); gl.drawArrays(gl.TRIANGLES, 0, 3);
    gl.bindFramebuffer(gl.FRAMEBUFFER, null); set(fin); bind(fin, [['uImage', buf8.t]]); gl.generateMipmap(gl.TEXTURE_2D); gl.drawArrays(gl.TRIANGLES, 0, 3);
    const c = document.createElement('canvas'); c.width = W; c.height = H; c.getContext('2d').drawImage(cv, 0, 0); document.body.appendChild(c);
  }
})().catch(e => hex(String(e.stack || e)));
