"""앱이 쓰는 셰이더와 그림을 PC 그래픽카드로 그려 한 장에 늘어놓는다.
쓰는 법: python tools/scene/preview.py 나올파일.png [칸너비x칸높이] 이름:값,이름:값 ..."""
import base64, json, math, pathlib, subprocess, sys, tempfile
ROOT = pathlib.Path(__file__).resolve().parents[2]
A = ROOT / 'app/src/main/assets/scene'
CHROME = r'C:\Program Files\Google\Chrome\Application\chrome.exe'
def data(p): return 'data:image/%s;base64,' % p.suffix[1:] + base64.b64encode(p.read_bytes()).decode()
def main():
    out = pathlib.Path(sys.argv[1]).resolve(); args = sys.argv[2:]
    w, h = 405, 900
    if args and 'x' in args[0] and ':' not in args[0]: w, h = map(int, args.pop(0).split('x'))
    shots = []
    for s in args:
        d = dict(kv.split(':') for kv in s.split(',')); shots.append({k: (v if k in ('scene', 'name') else float(v)) for k, v in d.items()})
    names = sorted({s.get('scene', 'valley') for s in shots}); img = {'noise': data(A / 'noise.png')}
    for n in names:
        for kind in ('', '_bare', '_snow', '_light', '_depth'):
            f = A / f'{n}{kind}.webp'
            if f.exists(): img[n + kind] = data(f)
    for f in A.glob('far_*.webp'): img[f.stem] = data(f)
    scenes = json.loads((A / 'scenes.json').read_text(encoding='utf8'))
    js = (ROOT / 'tools/scene/preview.js').read_text(encoding='utf8')
    cols = min(len(shots), 5); rows = math.ceil(len(shots) / cols)
    src = {k: (A / k).read_text(encoding='utf8') for k in ('quad.vert', 'common.glsl', 'sky.frag', 'scene.frag', 'final.frag')}
    html = f'<style>*{{margin:0}}body{{background:#000;width:{cols*w}px;font-size:0}}pre{{color:#f66;font:14px monospace;white-space:pre-wrap}}</style><body><script>const SRC={json.dumps(src)},IMG={json.dumps(img)},SCENES={json.dumps(scenes)},SHOTS={json.dumps(shots)},W={w},H={h},SCALE={270/w if w>500 else 0.5};{js}</script>'
    with tempfile.TemporaryDirectory() as t:
        p = pathlib.Path(t) / 'p.html'; p.write_text(html, encoding='utf8')
        r = subprocess.run([CHROME, '--headless=new', '--use-angle=d3d11', '--ignore-gpu-blocklist', '--force-high-performance-gpu', '--hide-scrollbars', '--no-first-run', f'--user-data-dir={t}/u', f'--window-size={cols*w},{rows*h}', '--virtual-time-budget=30000', '--timeout=60000', f'--screenshot={out}', p.as_uri()], capture_output=True, text=True, timeout=150)
        if not out.exists(): print(r.stderr[-2000:]); sys.exit(1)
main()
