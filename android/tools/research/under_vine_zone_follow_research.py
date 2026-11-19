"""Research (2026-11-13): follow the under-vine zone by aligning per-row appearance profiles (greenness, brightness, dark, vertical edges) to the frame where the lines were drawn; shift + scale search. Checked against the drip pipe where visible.

Usage: python tools/research/under_vine_zone_follow_research.py <video> <reference seconds> <top share> <bottom share> <out.json>
"""
import cv2, numpy as np, sys, json
video, ref_t, top, bot = sys.argv[1], float(sys.argv[2]), float(sys.argv[3]), float(sys.argv[4])
W, H = 135, 240
def frame_at(c, t):
    c.set(cv2.CAP_PROP_POS_MSEC, t * 1000); ok, f = c.read(); return f if ok else None
def profile(f):
    s = cv2.resize(f, (W, H), interpolation=cv2.INTER_AREA).astype(np.float32)
    b, g, r = s[..., 0], s[..., 1], s[..., 2]
    exg = (2 * g - r - b) / (r + g + b + 1)          # greenness
    bright = (r + g + b) / 3 / 255
    dark = (bright < 0.22).astype(np.float32)         # pipe / shadow
    gy = np.abs(cv2.Sobel(bright, cv2.CV_32F, 0, 1, ksize=3))
    feats = np.stack([exg.mean(1), bright.mean(1), dark.mean(1), gy.mean(1)], 1)
    feats = cv2.GaussianBlur(feats, (1, 9), 0)
    return (feats - feats.mean(0)) / (feats.std(0) + 1e-6)
def align(ref, cur):
    best = (-9, 0, 1)
    ys = np.arange(H)
    for k in np.linspace(0.88, 1.12, 13):
        for d in range(-int(0.25 * H), int(0.25 * H) + 1):
            src = (ys - d) / k + (1 - 1 / k) * H / 2  # cur row y corresponds to ref row src (scale about centre)
            m = (src >= 0) & (src <= H - 1)
            if m.sum() < 0.6 * H: continue
            rr = np.stack([np.interp(src[m], ys, ref[:, j]) for j in range(ref.shape[1])], 1)
            cc = cur[m]
            sc = (rr * cc).mean() / (rr.std() * cc.std() + 1e-6)
            if sc > best[0]: best = (sc, d, k)
    return best
def pipe_y(f):
    g = cv2.cvtColor(cv2.resize(f, (270, 480)), cv2.COLOR_BGR2GRAY)[:240]
    frac = (g < 55).mean(1); y = int(np.argmax(frac))
    return y / 480 if frac[y] > 0.4 else None
c = cv2.VideoCapture(video); c.set(cv2.CAP_PROP_ORIENTATION_AUTO, 1)
dur = c.get(cv2.CAP_PROP_FRAME_COUNT) / c.get(cv2.CAP_PROP_FPS)
ref = profile(frame_at(c, ref_t)); ref_pipe = pipe_y(frame_at(c, ref_t))
rows = []
for t in np.arange(1, dur - 1, 1.0):
    f = frame_at(c, t)
    if f is None: break
    sc, d, k = align(ref, profile(f))
    mv = lambda y: ((y * H - H / 2) * k + H / 2 + d) / H     # where a reference row lands now
    rows.append(dict(t=float(t), score=float(sc), shift=d / H, scale=float(k), top=mv(top), bot=mv(bot), pipe=pipe_y(f)))
json.dump(dict(ref_t=ref_t, ref_pipe=ref_pipe, rows=rows), open(sys.argv[5], 'w'), indent=1)
