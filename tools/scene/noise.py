"""셰이더가 쓰는 256x256 잡음 그림을 만든다. G는 R을 (37, 239)만큼 민 것이라 한 번 읽어 두 층을 섞을 수 있다."""
import sys, numpy as np
from PIL import Image
r = np.random.default_rng(20261231).integers(0, 256, (256, 256), dtype=np.uint8)
yy, xx = np.mgrid[0:256, 0:256]
g = r[(yy - 239) % 256, (xx - 37) % 256]
# 흩뿌림용: 이웃과 값이 겹치지 않게 낮은 주파수를 덜어 낸 잡음
b = np.random.default_rng(7).random((256, 256))
for _ in range(6):
    f = np.fft.fft2(b); fy, fx = np.meshgrid(np.fft.fftfreq(256), np.fft.fftfreq(256), indexing='ij')
    b = np.real(np.fft.ifft2(f * (1 - np.exp(-(fx**2 + fy**2) / 0.045))))
    b = np.argsort(np.argsort(b.ravel())).reshape(256, 256) / 65535.0
Image.fromarray(np.dstack([g, r, (b * 255).astype(np.uint8)])).save(sys.argv[1])
