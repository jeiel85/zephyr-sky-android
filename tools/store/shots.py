"""스토어와 소개 페이지에 쓸 그림을 앱의 셰이더와 앱의 화면으로 만든다.
쓰는 법: python tools/store/shots.py [scenes|sheets|all]
  scenes  풍경을 그린다(헤드리스 Chrome). 이어서 gradlew :app:testDebugUnitTest --tests '*StoreShotsTest*'가 화면을 얹는다
  sheets  얹은 화면과 아이콘·대표 그림을 play_store/와 website/에 넣는다"""
import pathlib, subprocess, sys
from concurrent.futures import ThreadPoolExecutor
from PIL import Image, ImageDraw, ImageFilter, ImageFont
ROOT = pathlib.Path(__file__).resolve().parents[2]
B = ROOT / 'app/build/store'; S = ROOT / 'play_store/assets'; W = ROOT / 'website/assets'
PHONE = {  # day: 해돋이 0, 해넘이 1
    '1-sunset': 'scene:coast,day:0.955,cloud:0.36,leaf:0,wind:0.15',
    '2-rain': 'scene:city,day:0.88,cloud:1,rain:0.72,storm:0.1,leaf:0,wind:0.29,wet:0.6',
    '3-snow': 'scene:valley,day:1.1,cloud:0.95,snow:0.75,white:1,leaf:2,wind:0.14',
    '4-morning': 'scene:river,day:0.05,cloud:0.28,fog:0.12,leaf:0.9,wind:0.1',
    '5-night': 'scene:city,day:1.2,cloud:0.18,leaf:0.2,moon:0.62,wind:0.1',
    '6-days': 'scene:coast,day:0.24,cloud:0.6,leaf:0,veil:1',
    '7-places': 'scene:city,day:0.24,cloud:0.3,leaf:0,veil:1',
}
WIDE = {
    'dawn': 'scene:river,day:0.04,cloud:0.3,leaf:0,wind:0.1', 'noon': 'scene:coast,day:0.42,cloud:0.36,leaf:0,wind:0.2', 'dusk': 'scene:coast,day:0.96,cloud:0.4,leaf:0,wind:0.1',
    'night': 'scene:city,day:1.2,cloud:0.2,leaf:0,moon:0.45,wind:0.1', 'rain': 'scene:city,day:0.8,cloud:1,rain:0.7,storm:0.15,leaf:0,wind:0.3', 'snow': 'scene:valley,day:0.8,cloud:0.95,snow:0.7,white:1,leaf:2,wind:0.15',
}
def draw(out, size, spec):
    subprocess.run([sys.executable, str(ROOT / 'tools/scene/preview.py'), str(out), size, spec], check=True); print(out.name)
def scenes():
    B.mkdir(parents=True, exist_ok=True)
    jobs = [(B / f'{n}.scene.png', '1080x2160', s) for n, s in PHONE.items()] + [(B / f'wide-{n}.png', '1600x900', s) for n, s in WIDE.items()] + [(B / 'feature.png', '2048x1000', 'scene:coast,day:0.955,cloud:0.42,leaf:0,wind:0.1'), (B / 'widget.png', '1440x864', 'scene:coast,day:0.955,cloud:0.36,leaf:0,wind:0.1')]
    with ThreadPoolExecutor(2) as p: list(p.map(lambda j: draw(*j), jobs))
def sheets():
    (S / 'screenshots').mkdir(parents=True, exist_ok=True)
    for old in (S / 'screenshots').glob('0*.png'): old.unlink()
    for n in PHONE: Image.open(B / f'{n}.png').convert('RGB').save(S / 'screenshots' / f'{n}.png', optimize=True)
    f = Image.open(B / 'feature.png').convert('RGB').resize((1024, 500), Image.LANCZOS)
    shade = Image.new('L', (1024, 500), 0); ImageDraw.Draw(shade).ellipse((-160, 90, 620, 420), fill=88); shade = shade.filter(ImageFilter.GaussianBlur(80))
    f = Image.composite(Image.new('RGB', f.size, (18, 26, 48)), f, shade); d = ImageDraw.Draw(f); font = ROOT / 'app/src/main/res/font'
    d.text((64, 186), 'Zephyr Sky', (255, 255, 255), ImageFont.truetype(str(font / 'sans_bold.ttf'), 76)); d.text((68, 282), '화면이 곧 하늘인 날씨 앱', (255, 255, 255), ImageFont.truetype(str(font / 'sans_regular.ttf'), 30))
    f.save(S / 'feature_1024x500.png', optimize=True); f.save(W / 'feature_1024x500.png', optimize=True)
    w = Image.open(B / 'widget.png').convert('RGB').resize((800, 480), Image.LANCZOS); shade = Image.new('L', w.size, 0); ImageDraw.Draw(shade).ellipse((-200, -120, 420, 300), fill=80); shade = shade.filter(ImageFilter.GaussianBlur(70))
    w = Image.composite(Image.new('RGB', w.size, (18, 32, 56)), w, shade); d = ImageDraw.Draw(w); t = lambda f, s: ImageFont.truetype(str(font / f), s)
    d.text((44, 34), '해운대', (255, 255, 255), t('sans_bold.ttf', 32)); d.text((38, 62), '23°', (255, 255, 255), t('digits_light.ttf', 136)); d.text((44, 214), '해 질 때까지 맑아요', (255, 255, 255), t('sans_bold.ttf', 34)); d.text((44, 262), '15° / 24°', (255, 255, 255), t('sans_regular.ttf', 28))
    cut = Image.new('L', (1600, 960), 0); ImageDraw.Draw(cut).rounded_rectangle((0, 0, 1599, 959), 96, fill=255); w.putalpha(cut.resize(w.size, Image.LANCZOS)); w.save(ROOT / 'app/src/main/res/drawable-nodpi/widget_preview.webp', quality=88, method=6)
    for n in WIDE: Image.open(B / f'wide-{n}.png').convert('RGB').save(W / f'sky-{n}.jpg', quality=82, optimize=True, progressive=True)
    for n in ('1-sunset', '2-rain', '3-snow', '4-morning', '5-night', '6-days'): Image.open(B / f'{n}.png').convert('RGB').resize((540, 1080), Image.LANCZOS).save(W / f'screen-{n}.jpg', quality=84, optimize=True, progressive=True)
what = sys.argv[1] if len(sys.argv) > 1 else 'all'
if what in ('scenes', 'all'): scenes()
if what == 'all': subprocess.run([str(ROOT / ('gradlew.bat' if sys.platform == 'win32' else 'gradlew')), ':app:testDebugUnitTest', '--tests', '*StoreShotsTest*', '--rerun'], cwd=ROOT, check=True)
if what in ('sheets', 'all'): sheets()
