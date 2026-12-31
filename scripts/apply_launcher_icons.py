"""art/icon-1024.png에서 런처 아이콘(적응형·옛 모양·단색)과 스토어·웹 아이콘을 만든다.
쓰는 법: python scripts/apply_launcher_icons.py"""
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / 'app/src/main/res'
art = Image.open(ROOT / 'art/icon-1024.png').convert('RGB')
# 적응형: 108dp 가운데 72dp만 보인다. 나무가 원 안에 다 들도록 줄이고, 가려지는 바깥은 가장자리 색을 늘여 채운다
N, K = 648, 0.80
small = art.resize((round(N * K),) * 2, Image.LANCZOS); m = (N - small.width) // 2
wide = Image.fromarray(np.pad(np.asarray(small), ((m, N - m - small.height), (m, N - m - small.width), (0, 0)), mode='edge')).filter(ImageFilter.GaussianBlur(9))
soft = Image.new('L', small.size, 0); ImageDraw.Draw(soft).rectangle((6, 6, small.width - 7, small.height - 7), fill=255); soft = soft.filter(ImageFilter.GaussianBlur(4))
wide.paste(small, (m, m), soft); wide.save(RES / 'drawable-nodpi/ic_launcher_art.webp', quality=92, method=6)
# 단색: 나무만. 짙은 초록과 붉은 갈색을 골라낸다
a = np.asarray(wide.filter(ImageFilter.GaussianBlur(1.2))).astype(np.float32); r, g, b = a[..., 0], a[..., 1], a[..., 2]
yy, xx = np.mgrid[0:N, 0:N] / N
tree = (((g > b * 1.15) & (g < 135) & (r < 120)) | ((r > b * 1.7) & (r < 215) & (g < 135)) | (a.max(-1) < 70)) & (yy < 0.775)
hill = yy > 0.79 + 0.55 * (xx - 0.46) ** 2
mask = Image.fromarray(((tree | hill) * 255).astype(np.uint8)).filter(ImageFilter.MedianFilter(9)).filter(ImageFilter.GaussianBlur(1.6)).point(lambda v: min(255, max(0, (v - 90) * 3)))
mono = Image.new('RGBA', (N, N), (255, 255, 255, 0)); mono.putalpha(mask); mono.save(RES / 'drawable-nodpi/ic_launcher_art_mono.webp', quality=90, method=6)
# 옛 런처와 스토어
face = art.crop([round(1024 * v) for v in (0.055, 0.075, 0.945, 0.965)])
for d, s in {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}.items():
    for name, r in (('ic_launcher', 0.22), ('ic_launcher_round', 0.5)):
        cut = Image.new('L', (s * 4,) * 2, 0); ImageDraw.Draw(cut).rounded_rectangle((0, 0, s * 4 - 1, s * 4 - 1), r * s * 4, fill=255)
        i = face.resize((s, s), Image.LANCZOS).convert('RGBA'); i.putalpha(cut.resize((s, s), Image.LANCZOS)); i.save(RES / f'mipmap-{d}/{name}.webp', quality=95, method=6)
big = face.resize((512, 512), Image.LANCZOS)
for p in ('art/icon-512.png', 'play_store/assets/icon_512.png', 'website/assets/icon_512.png'): big.save(ROOT / p, optimize=True)
big.resize((64, 64), Image.LANCZOS).save(ROOT / 'website/favicon.png', optimize=True)
