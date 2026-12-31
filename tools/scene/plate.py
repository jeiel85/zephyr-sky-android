"""단색(#FF00FF)으로 비워 받은 풍경 그림을 오려 앱에 넣는다.
쓰는 법: python tools/scene/plate.py <그림 폴더> <이름>... (이름.png, 있으면 이름_night.png와 이름_snow.png도)"""
import sys, pathlib, numpy as np
from PIL import Image, ImageFilter
OUT = pathlib.Path(__file__).resolve().parents[2] / 'app/src/main/assets/scene'
def read(p, size=(1024, 1536)): return np.asarray(Image.open(p).convert('RGB').resize(size, Image.LANCZOS)).astype(np.float32)
def matte(c):
    m = np.minimum(c[..., 0], c[..., 2]) - c[..., 1]
    a = np.clip((190 - m) / 105, 0, 1)
    # 가장자리에 남는 분홍을 반 화소쯤 깎는다
    im = Image.fromarray((a * 255).astype(np.uint8)).filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(0.7))
    return np.minimum(a, np.asarray(im).astype(np.float32) / 255)
def clean(c, a):
    k = np.array([255, 0, 255], np.float32)
    f = np.where(a[..., None] > 0.05, (c - (1 - a[..., None]) * k) / np.maximum(a[..., None], 0.05), c)
    # 비침: 가장자리에서만 분홍 기운을 초록 쪽 값에 맞춘다
    near = np.asarray(Image.fromarray((a * 255).astype(np.uint8)).filter(ImageFilter.MinFilter(9))).astype(np.float32) / 255
    lim = f[..., 1] * 1.12 + 10
    for ch in (0, 2): f[..., ch] = np.where(near < 0.98, np.minimum(f[..., ch], lim if ch == 2 else np.maximum(lim, f[..., 1] + (f[..., 0] - f[..., 2]).clip(0))), f[..., ch])
    f = np.clip(f, 0, 255)
    # 빈 곳의 색을 이웃 색으로 채워, 줄여 읽을 때 분홍이 번지지 않게 한다
    solid = np.dstack([f * (a[..., None] > 0.6), (a > 0.6) * 255.0]).astype(np.uint8)
    fill = np.zeros_like(f); got = np.zeros(a.shape, np.float32)
    for r in (3, 9, 27, 80):
        b = np.asarray(Image.fromarray(solid, 'RGBA').filter(ImageFilter.GaussianBlur(r))).astype(np.float32)
        w = b[..., 3:] / 255; use = (got == 0) & (w[..., 0] > 0.02)
        fill[use] = (b[..., :3] / np.maximum(w, 1e-3))[use]; got[use] = 1
    return np.where(a[..., None] > 0.6, f, np.clip(fill, 0, 255))
def save(rgb, a, name, q): Image.fromarray(np.dstack([rgb, a * 255]).astype(np.uint8), 'RGBA').save(OUT / name, quality=q, method=6, exact=True)
src = pathlib.Path(sys.argv[1])
for n in sys.argv[2:]:
    if n.startswith('far_'):
        c = read(src / f'{n}.png', (1536, 1024)); a = matte(c); save(clean(c, a), a, f'{n}.webp', 88); print(n); continue
    c = read(src / f'{n}.png'); a = matte(c); rgb = clean(c, a); save(rgb, a, f'{n}.webp', 90)
    for kind in ('snow', 'bare'):
        s = src / f'{n}_{kind}.png'
        if s.exists():
            c2 = read(s); a2 = matte(c2); save(clean(c2, a2), a2, f'{n}_{kind}.webp', 88)
    l = src / f'{n}_night.png'
    if l.exists():
        d = read(l); ad = matte(d); lum = d.max(-1)
        warm = np.clip((lum - 72) / 150, 0, 1) ** 1.25 * (ad > 0.9)
        # 불빛을 받은 붉은 잎은 겨울에 남으면 안 된다. 가까운 데의 붉은 것은 불빛이 아니라 잎이다
        z = src / f'{n}_depth.png'
        if z.exists():
            near = np.asarray(Image.open(z).convert('L').resize((1024, 1536), Image.LANCZOS)).astype(np.float32) / 255
            red = np.clip((d[..., 0] / np.maximum(d[..., 1], 1) - 2.0) / 0.8, 0, 1) * (near > 0.45)
            warm = warm * (1 - np.asarray(Image.fromarray((red * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(2))) / 255.0)
        Image.fromarray((d * warm[..., None]).clip(0, 255).astype(np.uint8)).resize((768, 1152), Image.LANCZOS).save(OUT / f'{n}_light.webp', quality=84, method=6)
    z = src / f'{n}_depth.png'
    if z.exists():
        g = np.asarray(Image.open(z).convert('L').resize((512, 768), Image.LANCZOS)).astype(np.float32)
        full = np.asarray(Image.fromarray((a * 255).astype(np.uint8)).resize((512, 768), Image.LANCZOS)).astype(np.float32) / 255
        # 빈 곳은 이웃의 깊이로 메워, 가장자리에 검은 테가 끼지 않게 한다
        m = full > 0.9; near = np.where(m, g, 0); w = m.astype(np.float32) * 255
        for r in (2, 8, 30):
            b = np.asarray(Image.fromarray(near.astype(np.uint8)).filter(ImageFilter.GaussianBlur(r))).astype(np.float32); k = np.asarray(Image.fromarray(w.astype(np.uint8)).filter(ImageFilter.GaussianBlur(r))).astype(np.float32)
            fill = np.where((~m) & (k > 6), b * 255 / np.maximum(k, 1), 0); near = np.where(m, g, np.maximum(near * (near > 0), fill * (near == 0))); m = m | (k > 6); w = m.astype(np.float32) * 255; g = near
        Image.fromarray(near.clip(0, 255).astype(np.uint8)).convert('RGB').save(OUT / f'{n}_depth.webp', quality=80, method=6)
    print(n, [f'{p.name} {p.stat().st_size//1024}KB' for p in sorted(OUT.glob(n + '*'))])
