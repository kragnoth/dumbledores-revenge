#!/usr/bin/env python3
"""Draws the original 32x32 block textures (rules: research/art/STYLE_GUIDE.md) and preview sheets.
Everything is computed from shapes and palettes here; no outside image is read. Usage: draw_textures.py"""
import math, pathlib, re
import numpy as np
from PIL import Image, ImageDraw
N = 32
ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT, PRE = ROOT / "art/textures/blocks", ROOT / "art/preview"
rgb = lambda h: tuple(int(h[i:i+2], 16) for i in (1, 3, 5))
R = {k: [rgb(c) for c in v.split()] for k, v in {
 "grass": "#26390F #3A5518 #4A6A20 #5B7D2E #739443", "dirt": "#3E2614 #5A3A20 #74492A #8C5C36 #A87446",
 "stone": "#5F5956 #7A736F #8E8783 #9F9893 #B5AEA8", "cobble": "#4F4644 #736866 #8F8482 #A59A97 #BFB5B2",
 "sand": "#C9B074 #DECB90 #ECDCA4 #F4E8BC #FDF7E0", "bark": "#33230F #54401F #745A30 #927442 #B08F58",
 "wood": "#6E4E25 #96713A #B98F4F #CDA765 #DEBE82", "leaf": "#182609 #273B11 #38521B #4B6A28 #67863C",
 "plank": "#59401C #83622F #A57F41 #BB9552 #D2AF6C", "coal": "#14110F #262324 #3A3638 #6B6668",
  "snow": "#8FA9CC #BFD0E4 #DAE4EF #EAF0F6 #FCFDFF", "sandstone": "#C79B3B #D7B872 #E2D39A #EBE1BA #F4EFD9", "marble": "#A39D8F #C3BFB6 #DAD8D2 #ECECE8 #F8F8F7",
 "basalt": "#131314 #1D1D1F #2A2A2C #38383B #46464A", "cactus": "#213B16 #345F22 #528430 #65A23B #78BD49", "tuft": "#1D2B0E #2E4315 #48601E #5C7A26 #6F942E",
 "dandelion": "#8A6A09 #C08E0C #E2BA16 #F2D640 #FAEE9C", "rose": "#5E0E10 #9C171B #C82C1E #E03E2F #E55F52", "indigo": "#3A1F63 #5B3099 #7A44C0 #9560D0 #B083E0",
 "redwood": "#301712 #4A241C #6A3B28 #854A32 #9F593C", "redwood_leaf": "#1B2614 #2A3B1F #41542C #526B38 #648144", "pine_leaf": "#101A12 #1B2B1D #2A4029 #3A5438 #50704B",
 "slime_grass": "#17382C #27594A #34735F #478B75 #6BA892", "slime_dirt": "#1B2A33 #2B414A #3C5861 #52717A #728F96", "slime_leaf": "#132F38 #21505A #357079 #529099 #83B4B5",
 "slime": "#1F5C55 #35877B #55AE9E #84CDBC #C4EEDF", "roof": "#2A1812 #45271B #633A27 #7F4D34 #9C6646", "screen": "#8C8069 #B5A98E #D8CDB2 #E8DFC9 #F6F0E0",
 "gear": "#33241A #55402C #7A5C3D #9A7850 #B8956A", "wheel": "#2A1C14 #45301F #63462C #7E5C3A #9A744B", "steel": "#2E3134 #54595C #7D8385 #A3A9A8 #C9CDC9", "brass": "#4A3010 #7C5418 #B0812A #D6AB48 #F0D58A",
 "copper": "#4A1608 #9A3A1C #D2623A #F08E62 #FFC9A2", "tin": "#4A4F4C #8C948C #C3CABC #E6EBDA #FFFFF4", "bronze": "#34130A #7E3614 #B85C1E #E8963A #FFE092", "diamond": "#125A66 #2C98A6 #5CCBD4 #9BE8EA #E6FFFF",
 "flame": "#A8300B #E8641A #F9A02C #FFD65A #FFF6C4", "bedding": "#4A0C10 #7E161B #B3262A #D2413F #EC7468", "sheet": "#7C7768 #B9B3A2 #DDD8C8 #F0ECE0 #FFFFFF", "shorn": "#8A6A5C #B89383 #D6B4A2 #E6CBBB #F4E2D6", "meat": "#3F190D #6E301A #9A4C2A #BF6C40 #E0996A", "apple": "#4E0B10 #8E1519 #C42625 #E04A3C #F79A84",
 "coalitem": "#0D0D0F #1D1D21 #2F3036 #474950 #7B7F88", "crushed": "#4A3226 #7A543F #A67A5F #C9A48A #E8D2C0",
 "obsidian": "#0E0A16 #1A1228 #281E3E #3A2C56 #503E74", "silver": "#718699 #9AAAB7 #B8C5CC #D0D8DD #E7ECEE", "silver_leaf": "#213B48 #3A667D #4A8CA0 #5EA1B5 #9CC4D4",
 "great": "#211913 #34271D #4A3C2A #5F4C36 #745D42", "great_leaf": "#1B2610 #2A3B19 #415424 #546B2E #668338", "amber": "#8C5209 #CF790E #F3B946 #FFE09A",
 "air": "#9C940E #C3BA12 #E0D42A #F2E878 #FFFBDA", "fire": "#5E1A06 #A8300B #F06420 #F5996C #FFD9B8", "aqua": "#0C3F80 #1172E6 #3AA1F0 #86C5F6 #DCF0FF", "earth": "#205A1B #33912C #4EB838 #80D36F #D2F5C6",
 "shimmer": "#72AAC4 #A4C9D9 #C8E2E8 #E5F1F4 #FFFFFF", "blood": "#3A0508 #5E0A0E #7E1115 #A01B1D #D0423A",
 "shale": "#3F3A36 #574F49 #6E655D #857A70 #9C9084", "limestone": "#8F8167 #AFA082 #C6B697 #D6C8AB #E6DBC2", "claystone": "#6B3E29 #8A5338 #A3694A #B87E5B #CC9672", "belt": "#141416 #232327 #323237 #45454C #62626B",
 "cabbage": "#4F7A3A #7FA85A #A6C97C #C6E09C #E4F0C4", "cabbage_out": "#1F4030 #356048 #4E8060 #6E9F78 #9AC09A", "pumpkin": "#7A3208 #B8560E #DD7A1C #F09A34 #FBC06A", "vine": "#1E3A12 #33581C #4B7828 #66953A #8AB456", "tomato": "#6E0F0C #A81D14 #D0321F #E8583A #F79A78", "bean": "#1D3F1A #2F5E26 #467E34 #629C46 #8ABD66", "pod": "#2C5218 #4C7F24 #78AB38 #9CCB56 #C8E68A", "vineleaf": "#26401A #3E5E26 #587C34 #759A46 #9CBA68", "ripe": "#5A6A1E #A8B03A #D8D860 #F2F0A0", "grape": "#140C34 #33246A #4E3A96 #7058B8 #A894DC", "slat": "#3E2E20 #6B5239 #8C7050 #AA8D68 #C6AC86",
 "tilled": "#3A2413 #52341D #6B4327 #825533 #9A6A43", "mud": "#21140C #332013 #452C1B #573A25 #6D4B31", "wheat": "#6E4A12 #A8761F #D3A033 #E6BE52 #F4DB86", "barley": "#7A6636 #A8925A #CDB97E #E0D09C #F2E8C2", "shoot": "#22400F #37601A #4F8026 #6A9C36 #8AB850", "crust": "#4E2810 #7A431B #A8662B #C98A42 #E8C07C",
 "glove": "#3A2415 #56381F #74502E #8E6740 #AD8658", "linen": "#6F6A58 #9A937B #BDB59A #D2CBB2 #E6E0CC",
 "wooden": "#5A3E1C #96713A #B98F4F #CDA765 #DEBE82", "chipped": "#2F2C2A #5C5652 #827B76 #A19A94 #BDB6AF", "wrought": "#161B24 #465364 #8193A6 #BACAD8 #F6FBFF", "gem": "#0A3E4C #1F8798 #4FCBD6 #A4F0F0 #FFFFFF",
 "redwood_end": "#5A2618 #8A4630 #AE6844 #C28460 #D6A27C", "silver_end": "#77766C #A3A194 #C9C7B8 #DDDBCE #F1EFE6", "great_end": "#3A2616 #64452A #87633E #A27E52 #BE9A6C",
 "frame": "#23272B #4A5157 #757E84 #A0A9AC #D2D9D9",
 "ash": "#4A2E14 #7A5226 #96683A #AE8250 #C49A66", "oak": "#33200F #5C3A1C #7A5028 #966838 #B08048", "dusk": "#22182C #44304E #5E4568 #7A5E84 #97799E", "cord": "#4F4534 #B7A684 #E6DAB8",
 "wool": "#A79C8C #C9C0B0 #E2DBCD #F1ECE2 #FFFFFF",
 "cloud": "#B9C6DA #CBD6E6 #DDE5F0 #EEF3F9 #FFFFFF",
 "meteor": "#1A1210 #33231E #4E382F #6B5042 #8A6B58"}.items()}
paint = lambda idx, ramp: np.array(ramp, np.uint8)[idx]
wrapd = lambda d: (d + N/2) % N - N/2

def cells(n, seed, relax=2, stretch=1.0):
    """Toroidal Voronoi cells: straight-sided angular polygons that wrap at every edge."""
    rng = np.random.default_rng(seed); p = rng.random((n, 2)) * N
    yy, xx = np.mgrid[:N, :N] + 0.5
    for k in range(relax + 1):
        dx = wrapd(xx[..., None] - p[:, 0]); dy = wrapd(yy[..., None] - p[:, 1]) * stretch
        d = np.hypot(dx, dy); i = d.argmin(-1)
        if k < relax:
            for c in range(n):
                m = i == c
                if m.any(): p[c] = (p[c] + 0.8*np.array([dx[..., c][m].mean(), dy[..., c][m].mean()/stretch])) % N
    s = np.sort(d, -1); take = lambda a: np.take_along_axis(a, i[..., None], -1)[..., 0]
    return i, take(dx), take(dy), s[..., 1] - s[..., 0]

def borders(i): return (i != np.roll(i, -1, 1)) | (i != np.roll(i, -1, 0))
def junctions(i):
    q = np.stack([i, np.roll(i, -1, 1), np.roll(i, -1, 0), np.roll(i, (-1, -1), (0, 1))], -1)
    return np.array([[len(set(c)) >= 3 for c in r] for r in q])

def dirt():
    i, dx, dy, gap = cells(8, 21, 1)
    a = np.full((N, N), 2); lean = dx + dy*1.2
    a[lean < -3.5] = 3; a[lean > 4] = 1
    b = borders(i); ul = np.roll(b, (1, 1), (0, 1)) & ~b & (lean < -5)
    a[ul & (i % 2 == 0)] = 4
    a[b] = 0; a[np.roll(junctions(i), 1, 1)] = 0
    return a
def stone():
    i, dx, dy, gap = cells(7, 5, 1, 1.35)
    a = np.full((N, N), 2); lean = dx + dy*1.3
    a[lean < -5] = 3
    b = borders(i); keep = (np.add.outer(np.arange(N)*3, np.arange(N)*2) % 23) > 3
    a[b & keep] = 1
    a[np.roll(b, (1, 1), (0, 1)) & ~b & (lean < -7) & (i % 2 == 0)] = 4
    a[junctions(i) & (i % 2 == 1)] = 0
    return a
def field(kind, seed):
    """Stone and dirt over two by two blocks, so that walls show no grid. The game picks the quarter by the place of the block, see Textures.field."""
    M = 64; n, sx = {"stone": (26, 1.35), "dirt": (32, 1.)}[kind]; rng = np.random.default_rng(seed); p = rng.random((n, 2))*M; yy, xx = np.mgrid[:M, :M] + .5; w = lambda d: (d + M/2) % M - M/2
    for k in range(5):
        dx = w(xx[..., None] - p[:, 0]); dy = w(yy[..., None] - p[:, 1])*sx; i = np.hypot(dx, dy).argmin(-1)
        if k < 4:
            for c in range(n):
                m = i == c
                if m.any(): p[c] = (p[c] + .8*np.array([dx[..., c][m].mean(), dy[..., c][m].mean()/sx])) % M
    dx = np.take_along_axis(dx, i[..., None], -1)[..., 0]; dy = np.take_along_axis(dy, i[..., None], -1)[..., 0]
    b = borders(i); j = junctions(i); a = np.full((M, M), 2)
    if kind == "stone":
        lean = dx + dy*1.3; a[lean < -5] = 3; keep = (xx*3 + yy*2).astype(int) % 23 > 3; a[b & keep] = 1; a[np.roll(b, (1, 1), (0, 1)) & ~b & (lean < -7) & (i % 2 == 0)] = 4; a[j & (i % 2 == 1)] = 0
    else:
        lean = dx + dy*1.2; a[lean < -3.5] = 3; a[lean > 4] = 1; a[np.roll(b, (1, 1), (0, 1)) & ~b & (lean < -5) & (i % 2 == 0)] = 4; a[b] = 0; a[np.roll(j, 1, 1)] = 0
    a = paint(a, R[kind]); return {f"{kind}_{k}": a[k//2*N:k//2*N + N, k % 2*N:k % 2*N + N] for k in range(4)}
def cobble():
    i, dx, dy, gap = cells(15, 8, 1)
    tone = np.array([2, 3, 2, 1, 2, 2, 3, 2, 1, 2, 2, 3, 2, 1, 2])[i]
    b = borders(i); a = tone.copy()
    a[(np.roll(b, 1, 0) | np.roll(b, 1, 1)) & (dx + dy < -1)] = np.minimum(tone + 1, 4)[(np.roll(b, 1, 0) | np.roll(b, 1, 1)) & (dx + dy < -1)]
    lr = (np.roll(b, -1, 0) | np.roll(b, -1, 1)) & (dx + dy > 2); a[lr] = 1
    a[b] = 0; a[np.roll(junctions(i), 1, 0)] = 0
    return a
def sand():
    a = np.full((N, N), 2)
    for k in range(4):
        for x in range(N):
            y = 8*k + 4 + 2.3*math.sin(2*math.pi*(x/16) + k*0.9) + 0.8*math.sin(2*math.pi*x/32 + k*2)
            y = round(y); a[y % N, x] = 1; a[(y-1) % N, x] = 3
            if math.sin(2*math.pi*x/16 + k*0.9) < -0.8: a[(y-2) % N, x] = 4 if k % 2 else 3
            if (x + 11*k) % 32 in (3, 4, 5): a[y % N, x] = 0
    return a
def stroke(a, x, y, ang, ln, val, w=1, bend=0.0):
    for t in range(ln):
        for j in range(w): a[round(y) % N, (round(x)+j) % N] = val
        x += math.cos(ang); y += math.sin(ang); ang += bend
def grass_top():
    a = np.full((N, N), 2); rng = np.random.default_rng(12)
    spots = [(x*8 + 4*(y % 2) + rng.integers(-2, 3), y*8 + rng.integers(-2, 3)) for y in range(4) for x in range(4)]
    for k, (x, y) in enumerate(spots):
        ang = -math.pi/3 + rng.uniform(-.45, .45); ln = int(rng.integers(4, 7))
        stroke(a, x, y+3, ang, ln, 1 if k % 2 else 3, 1 + (k % 3 == 0), 0.08)
        if k in (2, 6, 8, 12, 14): a[(y-1) % N, (x+2) % N] = 4
    for x, y in ((5, 20), (22, 9), (28, 27)): a[y, x] = a[(y+1) % N, x] = 0
    return a
def grass_side(base):
    img = paint(base, R["dirt"]).copy(); g = R["grass"]; over = np.zeros((N, N, 4), np.uint8)
    centres = [1, 6, 10, 15, 19, 24, 28]; lens = [13, 10, 14, 11, 13, 10, 12]
    edge = np.zeros(N, int)
    for x in range(N):
        edge[x] = max(8, max(round(L - 1.9*abs(wrapd(x - c))) for c, L in zip(centres, lens)))
    top = grass_top()
    for x in range(N):
        for y in range(edge[x] + 1):
            v = top[y, x]
            if y > 5: v = 3 if any(wrapd(x - c) == -1 for c in centres) else 1 if any(wrapd(x - c) == 1 for c in centres) else 2
            if y == edge[x]: v = 0
            over[y, x] = (*g[v], 255)
        img[edge[x] + 1, x] = R["dirt"][0]
        over[edge[x] + 1, x] = (*R["dirt"][0], 255)
    m = over[..., 3] > 0; img[m] = over[m][:, :3]
    return img, over
def log_side():
    a = np.full((N, N), 2); gx = [0, 6, 11, 17, 22, 27]
    f = lambda g, y: round(g + 1.1*math.sin(2*math.pi*y/N + g) + 0.5*math.sin(4*math.pi*y/N + 2*g)) 
    for y in range(N):
        xs = [f(g, y) for g in gx]
        for k, x in enumerate(xs):
            a[y, (x+1) % N] = 3; a[y, (x+2) % N] = 3 if (y + 5*k) % 32 < 18 else 2
            a[y, (x-1) % N] = 1
            if (y + 7*k) % 32 < 9: a[y, (x+1) % N] = 4
        for k, x in enumerate(xs):
            t = (y + 11*k) % 32
            a[y, x % N] = 0 if t < 27 else 1
            if t < 11: a[y, (x-1) % N] = 0
    for x, y in ((8, 6), (19, 20), (29, 13)):
        for t in range(4): a[(y+t) % N, (x + t//2) % N] = 0
    return a
def log_end(bark="bark", wood="wood"):
    """Five-sided year rings, light and dark in turn, with a rim of bark lit from the upper left."""
    b, w = R[bark], R[wood]; img = np.zeros((N, N, 3), np.uint8); s = 2*math.pi/5
    for y in range(N):
        for x in range(N):
            e = min(x, y, N-1-x, N-1-y)
            if e < 3: c = b[0] if e == 2 or (x*5 + y*3) % 17 == 0 else b[3] if (x + y < N and e == 0) else b[2] if x + y < N else b[1]
            else:
                X, Y = x - 14.5, y - 16.5; g = math.atan2(Y, X) + math.pi/2; r = math.hypot(X, Y)*(.55 + .45*math.cos((g + s/2) % s - s/2)/math.cos(math.pi/5)); n = int(r//3.4)
                c = w[4] if min(x, y) == 3 and x + y < 26 else w[1] if max(x, y) == 28 or r < 1.8 or r % 3.4 < 1 and n else w[3 if n % 2 else 2]
            img[y, x] = c
    for x, y, dx, dy, k in ((27, 8, -1, .4, 9), (9, 28, .35, -1, 6)):
        for _ in range(k): img[round(y), round(x)] = w[0]; x += dx; y += dy
    return img
def leaves(ramp="leaf"):
    a = np.full((N, N), -1); rng = np.random.default_rng(33)
    pos = [(x*8 + 4*(y % 2) + rng.integers(-1, 2), y*6.4 + rng.integers(-1, 2)) for y in range(5) for x in range(4)]
    for k, (cx, cy) in enumerate(pos):
        if k == 13: continue
        th = math.pi/2 + rng.uniform(-.7, .7); ux, uy = math.cos(th), math.sin(th); L, W = rng.uniform(4.9, 5.8), rng.uniform(3.2, 3.8)
        for y in range(N):
            for x in range(N):
                dx, dy = wrapd(x - cx), wrapd(y - cy); t = dx*ux + dy*uy; s = -dx*uy + dy*ux
                if abs(t) > L: continue
                w = W * (1 - ((t + 1)/(L + 1))**2 if t > -1 else 1 - ((t+1)/(L-1))**2*0.8)
                if abs(s) <= w:
                    lit = s > 0
                    v = 3 if lit else 1
                    if abs(s) < .5: v = 2
                    if not lit and abs(s) > w - 1: v = 0
                    if lit and abs(s) > w - 1 and -2 < t < 1: v = 4
                    if t > L - 1: v = 0
                    a[y, x] = v
    img = np.zeros((N, N, 4), np.uint8); m = a >= 0
    img[m, :3] = paint(a[m], R[ramp]); img[m, 3] = 255
    return img
# Leaves by kind of tree, as steps of a ramp; -1 is a gap.
def leaf_canvas(): return np.full((N, N), -1)
def put(a, x, y, v): a[round(y) % N, round(x) % N] = v
def deep(a, seed, share=.2, fill=0):
    """Fills most gaps with the darkest step, as leaves further in; a few whole gaps stay open."""
    i, dx, dy, gap = cells(12, seed, 1); d = np.hypot(dx, dy); d[(a >= 0)] = 99; d[i % 3 == 2] += 30
    k = np.sort(d.ravel())[int(N*N*share)]; a[(a < 0) & (d > k)] = fill; return a
def pine():
    a = leaf_canvas()   # tiers of needles that hang from short twigs
    for k, (x0, y0) in enumerate(((4, 1), (20, 3), (12, 9), (28, 11), (4, 17), (20, 19), (12, 25), (28, 27))):
        for q in range(-7, 8):
            top = y0 + abs(q)*.45; ln = 7 - abs(q)*.35 - (q % 4 > 1)*2
            for t in range(round(ln)): put(a, x0 + q, top + t, 3 if q % 4 < 2 and t < 3 else 2 if q % 4 < 2 else 1)
            put(a, x0 + q, top, 4 if q < 0 and q % 4 < 2 else 2)
    return deep(a, 4, fill=1)
def redwood():
    a = leaf_canvas()   # flat feathers: a rib with leaflets on both sides
    for k, (x0, y0) in enumerate(((2, 2), (18, 0), (10, 11), (26, 10), (2, 20), (18, 18), (10, 28), (26, 27))):
        d = 1 if k % 2 else -1
        for t in range(-6, 7):
            cx, cy = x0 + d*t, y0 + t*.55
            for q in range(1, 5 - abs(t)//3):
                put(a, cx - d*q*.3, cy - q, (3 if q < 3 else 4) if t % 3 else 1); put(a, cx - d*q*.3, cy + q, (2 if q < 3 else 1) if t % 3 else 0)
            put(a, cx, cy, 1)
    return deep(a, 9, fill=1)
def silver():
    a = leaf_canvas()   # round coins
    yy, xx = np.mgrid[:N, :N]
    for k, (x0, y0, r) in enumerate(((4, 3, 4.2), (13, 1, 3.4), (22, 4, 4.4), (30, 9, 3.4), (9, 10, 4.2), (17, 12, 3.4), (25, 14, 4.2), (2, 16, 3.6), (11, 19, 4.4), (20, 21, 4), (29, 22, 4.2), (5, 25, 3.8), (14, 28, 3.6), (24, 29, 3.6))):
        dx, dy = wrapd(xx-x0), wrapd(yy-y0); d = np.hypot(dx, dy); m = d < r
        a[m] = np.where(d > r-1.1, np.where(dx+dy > 1, 0, 3), np.where(dx < 0, 3, 2))[m]; a[m & (abs(dx - dy*.35) < .6) & (dy > -r*.4)] = 1; a[m & (abs(dx) < .8) & (dy > r - 1.6)] = 0
    return deep(a, 6)
def great():
    a = leaf_canvas(); yy, xx = np.mgrid[:N, :N]   # few, very large leaves with ribs
    for k, (x0, y0, th) in enumerate(((7, 6, 1.1), (23, 4, 2.0), (15, 15, 1.4), (31, 17, 1.8), (6, 25, 1.9), (22, 27, 1.2))):
        dx, dy = wrapd(xx-x0), wrapd(yy-y0); t = dx*math.cos(th) + dy*math.sin(th); s = -dx*math.sin(th) + dy*math.cos(th); w = 5.2*np.sqrt(np.clip(1 - (t/8.6)**2, 0, 1)); m = (abs(s) < w) & (abs(t) < 8.6)
        v = np.where(s > 0, 3, 2); v[(abs(s) < .6)] = 1; v[((t - abs(s)*.8) % 4 < .9) & (abs(s) >= .6)] = 1; v[(s > 0) & (s > w - 1.3)] = 4; v[(s < 0) & (s < -w + 1.3)] = 0; a[m] = v[m]
    return deep(a, 3)
def crown(a, ramp): return np.dstack([paint(np.maximum(a, 0), R[ramp]), np.where(a < 0, 0, 255).astype(np.uint8)])
def planks():
    """Three broad boards; only two have a joint, so it reads as timber and not brickwork."""
    a = np.zeros((N, N), int)
    for y, h, joint, knot in ((0, 11, 25, 9), (11, 11, None, 21), (22, 10, 11, None)):
        a[y] = 4; a[y+1:y+h-2] = 2; a[y+h-2] = 1; a[y+h-1] = 0
        for j, (x0, ln, v) in enumerate(((3, 13, 1), (18, 11, 3), (9, 15, 1))):
            for t in range(ln): a[y + 2 + 2*j + (3 < t < 8), (x0 + y + t) % N] = v
        if knot is not None:
            for r, row in enumerate((".111.", "12021", "12001", ".111.")):
                for q, v in enumerate(row):
                    if v != ".": a[y+3+r, (knot+q) % N] = int(v)
        if joint is not None:
            a[y:y+h-1, joint] = 0; a[y+1:y+h-2, (joint+1) % N] = 3; a[y+1:y+h-2, joint-1] = 1
            for yy in (y+3, y+h-4): a[yy, (joint+3) % N] = a[yy, joint-3] = 0
    return a
PENT = {8: ("...00...", "..0220..", ".022110.", "02221110", "02211110", ".021110.", ".021110.", "..0000.."),
        7: ("...0...", "..020..", ".02210.", "0221110", ".02110.", ".02110.", ".00000."),
        6: ("..00..", ".0220.", "022110", "021110", ".0110.", ".0000.")}
def ore(base, ramp, nodules, chips):
    """Hand-placed pentagon stamps (x, y, size, quarter turns), set into the unchanged stone tile."""
    img = paint(base, R["stone"]).copy(); lay = np.full((N, N), -1); shadow = np.zeros((N, N), bool)
    for x0, y0, size, turn in nodules:
        st = np.rot90(np.array([[-1 if c == "." else int(c) for c in r] for r in PENT[size]]), turn)
        body = [(y, x) for y in range(size) for x in range(size) if st[y, x] > 0]
        my = sum(y for y, _ in body)/len(body); mx = sum(x for _, x in body)/len(body)
        for y in range(size):
            for x in range(size):
                if st[y, x] < 0: continue
                v = 0
                if st[y, x]: v = 2 if (x-mx) + (y-my) < 0 else 1
                lay[(y0+y) % N, (x0+x) % N] = v; shadow[(y0+y+1) % N, (x0+x+1) % N] = True
        gy, gx = min(body, key=sum)
        lay[(y0+gy) % N, (x0+gx) % N] = 3
        if (gy, gx+1) in body: lay[(y0+gy) % N, (x0+gx+1) % N] = 3
    for x, y in chips:
        lay[y, x] = lay[y, x+1] = 2; lay[y+1, x] = 1; lay[y+1, x+1] = 0
        shadow[(y+2) % N, x+1] = shadow[(y+2) % N, (x+2) % N] = True
    img[shadow & (lay < 0)] = R["stone"][1]
    m = lay >= 0; img[m] = paint(lay[m], ramp)
    return img

ORE = {"copper": ("#4A1608 #A8441E #E0703C #FFB88A", [[(-2,6),(4,3),(11,5),(16,10),(22,10),(28,6),(34,7),(34,12),(28,12),(23,16),(18,16),(18,22),(14,28),(9,27),(12,20),(12,14),(8,10),(-2,11)], [(23,21),(28,20),(29,25),(25,27)], [(2,20),(6,20),(6,24),(3,24)]]),
       "tin": ("#343B40 #929D9E #E2EAE2 #FFFFFF", [[(4,14),(12,3),(15,4),(7,16)], [(13,15),(16,12),(24,18),(22,21)], [(21,10),(29,2),(31,4),(24,12)], [(3,23),(5,20),(14,26),(12,29)], [(22,31),(28,22),(31,23),(25,33)]]),
       "diamond": ("#0A3E4C #2A9FB0 #7DE6EA #FFFFFF", [[(4,9),(8,3),(12,9),(12,14),(8,18),(4,14)], [(19,20),(23,14),(27,20),(27,25),(23,29),(19,25)], [(21,5),(24,2),(27,5),(27,8),(24,11),(21,8)], [(7,25),(10,22),(13,25),(13,27),(10,30),(7,27)]]),
       "iron": ("#3E1F14 #8E4A2C #D8AC86 #F6DEC0", [[(3,5),(12,3),(15,6),(13,10),(4,11)], [(18,12),(27,11),(30,14),(28,18),(19,19)], [(4,20),(14,20),(16,24),(13,27),(5,27)], [(22,26),(29,25),(30,29),(24,31)], [(22,2),(27,2),(27,5),(23,6)]])}
def vein(name):
    """An ore with a form of its own, readable without colour: copper runs, tin crosses, diamond stands, iron lies."""
    img = paint(stone(), R["stone"]).copy(); r = [rgb(c) for c in ORE[name][0].split()]; big = lambda pts: [(x+N, y+N) for x, y in pts]
    fold = lambda m: m.reshape(3, N, 3, N).any((0, 2))
    def mask(pts): m = Image.new("1", (3*N, 3*N)); ImageDraw.Draw(m).polygon(big(pts), fill=1); return fold(np.array(m))
    yy, xx = np.mgrid[:N, :N]
    for pts in ORE[name][1]:
        m = mask(pts); inner = m & np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1)
        sh = np.roll(m, (1, 1), (0, 1)) & ~m; img[sh] = R["stone"][0]; cx, cy = np.mean(pts, 0); lean = wrapd(xx - cx) + wrapd(yy - cy)
        img[m] = r[0]
        if name == "iron": img[inner] = r[2]; img[inner & (wrapd(yy - cy) < -.5)] = r[1]; img[inner & ~np.roll(inner, 1, 1) & (wrapd(yy - cy) >= 0)] = r[3]
        elif name == "diamond": q = wrapd(xx - cx); img[inner] = r[1]; img[inner & (q < 1)] = r[2]; img[inner & (q < -1.5)] = r[1]; img[inner & (wrapd(yy - cy) + abs(q) < -3)] = r[3]
        elif name == "copper": lit = inner & ~np.roll(inner, 1, 0); img[inner] = r[2]; img[inner & ~np.roll(inner, -1, 0)] = r[1]; img[lit & ((xx + yy//2) % 9 < 5)] = r[3]
        else: img[inner] = r[2]; img[inner & (~np.roll(inner, -1, 1))] = r[1]; img[inner & ~np.roll(inner, 1, 1) & (lean < 0)] = r[3]
    return img
# Things that move keep their shape; only the colours take turns, in four steps. The game swaps them in place, see Textures.animate.
def turns(name, f): return {name + (f"_f{n}" if n else ""): f(n) for n in range(4)}
def water(n=0):
    a = water_index(); a[(a == 3) & ((np.arange(N)[:, None]//8 + n) % 4 == 3)] = 2
    return paint(a, [rgb(c) for c in "#234F86 #2C6199 #3873AC #6FA6D0".split()])
def water_index():
    a = np.full((N, N), 1)
    for k in range(4):
        for x in range(N):
            y = 8*k + 3 + 1.8*math.sin(2*math.pi*x/32 + k*1.7) + math.sin(2*math.pi*x/16 + k); y = round(y)
            for j in range(3): a[(y+j) % N, x] = 2
            a[(y+5) % N, x] = 0 if (x + 9*k + 5) % 32 < 14 else 1
            if (x + 13*k + 4) % 32 < 9: a[y % N, x] = 3
    return np.roll(a, 8, 1) # the widest step of the waves inside, not at the seam
def bedrock():
    i, dx, dy, _ = cells(9, 41, 1); pal = [rgb(c) for c in "#121113 #2A282C #3D3A40 #57535B #77727C".split()]
    a = np.array([2, 1, 2, 3, 1, 2, 2, 1, 3])[i]; a[dx + dy < -5] += 1; a[borders(i)] = 0
    return paint(a, pal)
TPAL = [rgb(c) for c in "#3A0D0B #7E1C16 #B52D22 #D64A37 #F07A5E #1A1614 #E9E2D2 #C3B9A5".split()]
def tnt_side():
    a = np.zeros((N, N), int)
    for x in range(N): a[:, x] = (0, 4, 3, 2, 2, 2, 1, 1)[x % 8]
    a[0] = 0; a[1, :] = np.where(a[1] == 0, 0, 4); a[-1] = 0; a[-2, :] = np.where(a[-2] == 0, 0, 1)
    a[10:22] = 6; a[10] = a[21] = 0; a[20] = 7
    for x0, g in ((4, ("111111", "111111", "001100", "001100", "001100", "001100", "001100")),
                  (12, ("1100011", "1110011", "1111011", "1101111", "1100111", "1100011", "1100011")),
                  (21, ("111111", "111111", "001100", "001100", "001100", "001100", "001100"))):
        for y, r in enumerate(g):
            for x, c in enumerate(r):
                if c == "1": a[12+y, x0+x] = 5
    return paint(a, TPAL)
def tnt_end(fuse):
    a = np.zeros((N, N), int)
    for y in range(N):
        for x in range(N):
            dx, dy = x % 8 - 3.5, y % 8 - 3.5; r = math.hypot(dx, dy)
            a[y, x] = 0 if r > 3.9 else 1 if dx + dy > 3 else 4 if dx + dy < -3.5 else 2
            if r < 1.2: a[y, x] = 7 if fuse else 1
    if fuse:
        for t, (x, y) in enumerate(((15,15),(16,15),(16,14),(17,13),(18,13),(19,12),(19,11),(20,10))): a[y, x] = a[y+1, x] = 6 if t < 6 else 5
    return paint(a, TPAL)

def ramped(idx, name): return paint(idx, R[name])
def snowy_side(d):
    img, over = grass_side(d); m = over[..., 3] > 0; g = R["grass"]
    for a, b in zip(g, R["snow"]): img[m & (over[..., :3] == a).all(-1)] = b
    return img
def sandstone(side):
    a = np.full((N, N), 2)
    if not side: # a top without a rim: two broad drifts and three ticks
        x = np.arange(N); yy = np.arange(N)[:, None]
        for y0, h, k in ((8, 2.6, 0), (23, 3.2, 2.2)): a[abs(wrapd(yy - y0 - 2*np.sin(2*np.pi*x/32 + k) - np.sin(2*np.pi*x/16 + 2*k))) < h + np.sin(2*np.pi*x/32 + 1 + k)] = 3
        for x0, y in ((20, 14), (3, 17), (12, 30)): a[y, x0:x0+4] = 1
        return a
    a[0:6] = 3; a[0] = 4; a[6] = 0; a[28:] = 1; a[27] = 0
    for y0, k in ((13, 0), (20, 2)):
        for x in range(N):
            y = y0 + round(1.4*math.sin(2*math.pi*x/32 + k) + .7*math.sin(2*math.pi*x/16)); a[y, x] = 1; a[y+1, x] = 3
    return a
def marble(s):
    a = np.maximum(s, 1)
    for k, (y0, sl) in enumerate(((4, 1), (15, 1), (25, 1))):
        for x in range(N): y = round(y0 + sl*x + 2*math.sin(2*math.pi*x/16 + k)) % N; a[y, x] = 0 if (x + 7*k) % 32 < 20 else 1
    return a
def lava(n=0):
    pal = [rgb(c) for c in "#5C1F03 #7E410C #AA4815 #F0A83C #FFD878".split()]; i, dx, dy, gap = cells(9, 17, 1); a = np.where(dx + dy < 0, 1, 0)
    a[gap < 3.2] = 2; a[gap < 2.1] = 3; a[gap < .9] = 4; k = (i + n) % 4; a = np.where((a > 1) & (a < 4) & (k == 0), a + 1, np.where((a > 2) & (k == 2), a - 1, a))
    return paint(a, pal)
def oil():
    pal = [rgb(c) for c in "#09080A #0E0D0F #17151A #2B2730 #4A4458".split()]; a = np.full((N, N), 1)
    for x in range(N):
        for y0, k in ((5, 0), (21, 2)):
            y = y0 + 2.5*math.sin(2*math.pi*x/32 + k)
            for j in range(4): a[round(y+j) % N, x] = 2
            if (x + 10*k) % 32 < 17: a[round(y+1) % N, x] = 3
            if (x + 10*k) % 32 in range(4, 11): a[round(y) % N, x] = 4
            a[round(y+9) % N, x] = 0
    return paint(a, pal)
def cactus(top):
    a = np.full((N, N), 2)
    if top:
        for y in range(N):
            for x in range(N):
                r = max(abs(x-15.5), abs(y-15.5)); a[y, x] = 0 if r > 15 else 1 if r > 13 else 0 if 8 < math.hypot(x-15.5, y-15.5) < 9.2 else 3 if math.hypot(x-15.5, y-15.5) <= 8 else 2
        return ramped(a, "cactus")
    for x in range(N): a[:, x] = (0, 3, 4, 3, 2, 2, 1, 1)[x % 8]
    img = ramped(a, "cactus")
    for k in range(4):
        for y in range(3 + 5*(k % 2), N, 10): img[y, 8*k+3] = img[y, 8*k+5] = img[y+1, 8*k+4] = (240, 232, 196)
    return img
def clear(): return np.zeros((N, N, 4), np.uint8)
def dot(img, x, y, c):
    if 0 <= round(x) < N and 0 <= round(y) < N: img[round(y), round(x)] = (*c, 255)
def blade(img, x, y, ang, ln, ramp, w=3):
    """One pointed leaf: light on its left half, dark on its right."""
    for t in range(ln * 2):
        k = t / (ln * 2); ww = w * (1 - k); cx = x + math.cos(ang)*t/2; cy = y - math.sin(ang)*t/2 + 3*k*k*abs(math.cos(ang))*1.6
        for j in np.arange(-ww/2, ww/2 + .01, .5): dot(img, cx + j, cy, ramp[3 if j < 0 else 1] if ww > 1 else ramp[2])
def tuft(ramp):
    img = clear()
    for d, ln in ((20, 14), (160, 14), (38, 16), (142, 16), (58, 19), (120, 20), (75, 24), (103, 22), (90, 18)): blade(img, 16, 31, math.radians(d), ln, ramp)
    return img
def flower(name, heads):
    img = clear(); g = R["grass"]; p = R[name]
    for d in (35, 60, 120, 145): blade(img, 16, 31, math.radians(d), 10, g)
    for x, y in heads:
        for t in range(31 - y): dot(img, 16 + (x-16)*min(1, t/14), 31 - t, g[2])
        if name == "dandelion":   # a round disc with a flat middle
            blob(img, x, y, 3.6, 3.6, p); [dot(img, x + a, y + b, p[1]) for a in (-1, 0, 1) for b in (-1, 0, 1)]
        elif name == "rose":      # a bud with one curl
            blob(img, x, y, 3.4, 3.8, p); [dot(img, x + a, y + b, p[0]) for a, b in ((-1, -1), (0, -1), (1, 0), (1, 1), (0, 2))]; dot(img, x - 2, y + 3, g[2]); dot(img, x + 2, y + 3, g[1])
        else:                     # a spike of three bells
            for n, w in enumerate((1, 2, 3)):
                for q in range(-w, w + 1):
                    for t in range(3): dot(img, x + q, y - 4 + n*3 + t, p[1] if t == 2 and abs(q) == w else p[4] if q < 0 and t == 0 else p[3] if q < 0 else p[2] if q < w else p[1])
    return img
def dead_bush():
    img = clear(); b = R["bark"]
    for d, ln in ((60, 18), (88, 24), (118, 19), (35, 12), (150, 13)):
        for t in range(ln):
            x, y = 16 + math.cos(math.radians(d))*t, 31 - math.sin(math.radians(d))*t; dot(img, x, y, b[3]); dot(img, x+1, y, b[1])
            if t in (ln//2, ln*3//4):
                for q in range(5): dot(img, x + (q if d < 90 else -q)*.8, y - q*.8, b[2])
    return img
def lily():
    img = clear(); r = [rgb(c) for c in "#162C14 #23441F #38612C #467A37 #549343".split()]
    for y in range(N):
        for x in range(N):
            dx, dy = x-15.5, y-15.5; d = math.hypot(dx, dy); a = math.degrees(math.atan2(dy, dx)) % 360
            if d > 14.2 or (a < 32 and d > 2): continue
            v = 0 if d > 13.2 else 4 if d > 12 and dx + dy < 0 else 1 if min((a - 16) % 45, 45 - (a - 16) % 45) * d < 38 else 3 if dx + dy < -4 else 2
            img[y, x] = (*r[v], 255)
    return img
def vines():
    img = clear(); r = [rgb(c) for c in "#17240D #243714 #384F1C #496624 #5A7E2D".split()]
    for k, x0 in enumerate((3, 9, 15, 22, 28)):
        for y in range(N):
            x = x0 + 1.3*math.sin(2*math.pi*y/32*(1 + k % 2) + k*2); img[y, round(x) % N] = (*r[1], 255)
            if (y + 5*k) % 8 == 0:
                s = 1 if (y//8 + k) % 2 else -1
                for t in range(5):
                    for j in range(-1, 2):
                        if t in (0, 4) and j: continue
                        img[(y + t//2 + j) % N, round(x + s*(t+1)) % N] = (*r[4 if j < 0 else 3 if j == 0 else 1], 255)
    return img
def planar(x): return paint(planks(), R[x])
def roof():
    a = np.zeros((N, N), int)
    for y in range(N):
        for x in range(N):
            r, q = y // 8, y % 8; xx = (x + 4*(r % 2)) % 8; e = abs(xx - 3.5)
            a[y, x] = 0 if q == 7 or (q > 4 and e > 9.5 - q - .1) or xx == 7 else 4 if q == 0 and xx < 4 else 3 if xx < 3 else 2 if xx < 5 else 1
    return a
def screen():
    a = np.full((N, N), 3); a[(np.arange(N) % 8) == 0] = 1; a[:, (np.arange(N) % 8) == 0] = 1
    for y in range(N):
        for x in range(N):
            if y % 8 and x % 8 and (x % 8) + (y % 8) > 10: a[y, x] = 2
            if y % 8 == 1 and x % 8 and a[y, x] == 3: a[y, x] = 4
    a[0] = a[-1] = 0; a[:, 0] = a[:, -1] = 0
    return a
def slime_block():
    a = np.full((N, N), 2)
    for cx, cy, r in ((8, 8, 6), (23, 10, 5), (14, 22, 6), (28, 25, 4)):
        for y in range(N):
            for x in range(N):
                dx, dy = wrapd(x-cx), wrapd(y-cy); d = math.hypot(dx, dy)
                if d < r: a[y, x] = 3 if dx + dy < 0 else 2
                if r - 1 <= d < r: a[y, x] = 1
                if d < 1.6 and dx + dy < 1: a[y, x] = 4
    a[0] = a[:, 0] = 4; a[-1] = a[:, -1] = 0
    return a
def meteor(c):
    img = ramped(c, "meteor"); hot = [rgb(x) for x in ("#FF8A2A", "#FFD070")]; i, dx, dy, gap = cells(15, 8, 1)
    img[(c == 0) & (i % 3 == 0)] = hot[0]; img[(c == 0) & (i % 7 == 3)] = hot[1]
    return img

def crystals(name):
    img = clear(); r = R[name]
    for x0, lean, ln, w in ((6, -.35, 13, 5), (26, .4, 14, 5), (11, -.15, 21, 6), (21, .15, 19, 6), (16, 0, 27, 7)):
        for t in range(ln):
            tip = ln - t; ww = min(w, tip*1.1); cx = x0 + lean*t; y = 31 - t
            for j in range(math.floor(-ww/2), math.ceil(ww/2) + 1):
                k = j/(ww/2 + .01)
                if abs(k) > 1.25: continue
                dot(img, cx + j, y, r[0] if abs(k) > .85 else r[3] if k < -.2 else r[2] if k < .35 else r[1])
            if tip < 3: dot(img, cx, y, r[4])
        dot(img, x0 + lean*ln*.5 - 1, 31 - ln//2, r[4]); dot(img, x0 + lean*ln*.5 - 1, 30 - ln//2, r[4])
    return img
def shimmerleaf():
    img = clear(); p = R["shimmer"]; g = R["grass"]
    for d, ln in ((50, 13), (130, 13), (90, 20)):
        for t in range(ln): dot(img, 16 + math.cos(math.radians(d))*t, 31 - math.sin(math.radians(d))*t, g[3])
        ex, ey = 16 + math.cos(math.radians(d))*ln, 31 - math.sin(math.radians(d))*ln
        for a in (d - 55, d, d + 55): blade(img, ex, ey, math.radians(a), 8, p, 4)
        dot(img, ex, ey, p[4]); dot(img, ex + 1, ey, p[4])
    return img
def rune(n=0):
    img = paint(np.where(sandstone(False) == 2, 2, sandstone(False)), R["stone"]).copy(); b = R["blood"]; hot = (4, 4, 3, 3)[n]; dim = (2, 3, 2, 1)[n]
    for x in range(5, 27): img[5, x] = img[26, x] = img[x, 5] = img[x, 26] = R["stone"][0]
    for x, y in [(16, y) for y in range(9, 23)] + [(16 + s*k, 12 + k) for k in range(5) for s in (-1, 1)] + [(16 + s*k, 22 - k//2) for k in range(6) for s in (-1, 1)]:
        img[y, x] = b[hot]; img[y + 1, x] = b[dim]
    return img
def machine(ramp, frame, hole=None):
    """Timber panel in a bolted metal frame, optionally with a dark opening for a shaft."""
    img = planar(ramp).copy(); f = R[frame]
    for k in range(4):
        v = (3, 2, 2, 0)[k]
        for x in range(k, N - k):
            img[k, x] = f[v]; img[x, k] = f[v]; img[N-1-k, x] = f[max(0, v-1)]; img[x, N-1-k] = f[max(0, v-1)]
    for y in (1, 28):
        for x in (1, 28): img[y:y+2, x:x+2] = f[4]; img[y+2, x+1:x+3] = f[0]
    if hole:
        yy, xx = np.mgrid[:N, :N]; d = np.maximum(np.maximum(abs(xx-15.5), abs(yy-15.5)), (abs(xx-15.5) + abs(yy-15.5))*.72)
        img[d < 11] = R[hole][1]; img[d < 10] = R[hole][3]; img[(d < 10) & (xx + yy > 33)] = R[hole][2]; img[d < 8] = rgb("#14110F")
    return img
def shaft():
    a = np.full((N, N), 2)
    for x in range(N): a[:, x] = (1, 2, 3, 3, 2, 2, 1, 1)[x % 8]
    for x, y, ln in ((3, 4, 9), (12, 18, 8), (19, 7, 6), (28, 21, 9), (21, 25, 5)): a[[(y + t) % N for t in range(ln)], x] = 4
    return paint(a, R["steel"])
def chain():
    img = machine("gear", "stone").copy(); s = R["stone"]
    for x in (9, 19):
        for y in range(4, 28):
            p = y % 8
            if p < 5: img[y, x] = img[y, x+4] = s[3 if p else 4]; img[y, x+1:x+4] = s[1] if p in (0, 4) else rgb("#14110F")
            else: img[y, x+1:x+4] = s[2]; img[y, x+2] = s[4]
    return img
def funnel():
    """Three steps down into a hole."""
    img = machine("frame", "brass").copy(); f = R["frame"]
    for k, v in ((5, 2), (8, 1), (11, 0)): img[k:N-k, k:N-k] = f[v]; img[k, k:N-k] = img[k:N-k, k] = f[0]; img[N-1-k, k:N-k] = img[k:N-k, N-1-k] = f[v+1]
    img[13:19, 13:19] = rgb("#0B0908"); return img
def motor():
    """Six turns of copper wire between two steel plates."""
    f = R["frame"]; c = R["copper"]; img = machine("frame", "brass").copy(); img[4:28, 4:28] = f[1]; img[5:27, 6:26] = f[0]
    for n in range(6):
        for q in range(3): img[7 + 3*n + q, 8:24] = c[3 - q]
    for x in (5, 24): img[5:27, x:x+3] = f[2]; img[5:27, x] = f[4]; img[5:27, x+2] = f[0]
    return img
def crusher():
    """Seen from any side: two toothed rollers in a steel frame."""
    s = R["frame"]; img = np.zeros((N, N, 3), np.uint8); img[:] = s[2]; br = R["brass"]
    for k in range(3): img[k, k:N-k] = img[k:N-k, k] = s[(4, 3, 0)[k]]; img[N-1-k, k:N-k] = img[k:N-k, N-1-k] = s[(0, 1, 0)[k]]
    img[5:27, 5:27] = rgb("#14110F")
    yy, xx = np.mgrid[:N, :N]
    for x0, sh in ((9.5, 0), (21.5, 2)):      # two rollers whose teeth mesh in the middle
        for y in range(5, 27):
            tooth = (y + sh) % 4 < 2; w = 5 if tooth else 3
            for x in range(N):
                d = x - x0
                if abs(d) <= w and 5 <= x < 27: img[y, x] = s[4] if d < -w + 2 else s[3] if d < -.5 else s[2] if d < w - 1.5 else s[1]
            if not tooth and (y + sh) % 4 == 3:
                for x in range(N):
                    if abs(x - x0) <= 3 and 5 <= x < 27: img[y, x] = s[0]
    img[5, 5:27] = s[0]
    for y in (3, 28): img[y, 12:20] = br[3 if y == 3 else 1]
    return img
def crafter():
    """A worktop with nine dents, and a hammer mark in the middle one."""
    img = machine("gear", "brass").copy(); g = R["gear"]; b = R["brass"]; img[5:27, 5:27] = g[2]
    for y in (6, 13, 20):
        for x in (6, 13, 20): img[y:y+6, x:x+6] = g[0]; img[y+5, x:x+6] = img[y:y+6, x+5] = g[4]; img[y+1:y+5, x+1:x+5] = rgb("#1B1714")
    img[14:16, 14:18] = b[3]; img[14, 14:18] = b[4]; img[16:18, 15:17] = b[1]; return img
def lump(ramp, seed, n=6):
    """A pile of facets: broad light planes on the upper left, dark ones below."""
    rnd = np.random.default_rng(seed); img = clear(); q4 = R[ramp]; r = [np.append(c, 255) for c in q4]; yy, xx = np.mgrid[:N, :N]
    for cx, cy, s in sorted(((8 + rnd.random()*15, 11 + rnd.random()*12, 4.5 + rnd.random()*3) for _ in range(n)), key=lambda q: q[1]):
        dx, dy = xx - cx, yy - cy; m = (abs(dx) + abs(dy)*.9 < s*1.25) & (abs(dx) < s) & (abs(dy) < s)
        e = m & ~(np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1))
        img[m] = r[2]; img[m & (dx + dy < -s*.35)] = r[3]; img[m & (dx + dy > s*.45)] = r[1]; img[e] = r[0]
        dot(img, cx - s*.4, cy - s*.4, q4[4]); dot(img, cx - s*.4 + 1, cy - s*.4, q4[4])
    return img
def poly(img, pts, c): 
    m = Image.new("1", (N, N)); ImageDraw.Draw(m).polygon(pts, fill=1); m = np.array(m); img[m, :3] = c; img[m, 3] = 255; return m
def outline(img, c):
    m = img[..., 3] > 0; g = np.zeros_like(m)
    for ax, d in ((0, 1), (0, -1), (1, 1), (1, -1)): g |= np.roll(m, d, ax)
    g &= ~m; img[g, :3] = c; img[g, 3] = 255; return img
def bar(img, r, x, y, l, w, h):
    """A cast bar: bright top, middle front, dark end. (x, y) is the left corner of the top."""
    poly(img, [(x, y), (x+w, y-w//2), (x+w+l, y-w//2+l//4), (x+l, y+l//4)], r[3])
    poly(img, [(x, y+1), (x+l, y+l//4+1), (x+l-1, y+l//4+h), (x+1, y+h)], r[2])
    poly(img, [(x+l+1, y+l//4), (x+l+w, y-w//2+l//4+1), (x+l+w, y-w//2+l//4+h-1), (x+l+1, y+l//4+h)], r[1])
    for k in range(l+1):
        e = y + round(k*(l//4)/l); img[e, x+k] = (*r[4], 255)
        for q, c in ((e-1, 3), (e+1, 2)):
            if 1 < k < l and not img[q, x+k, 3]: img[q, x+k] = (*r[c], 255)
def ingot(metal):
    """Every metal is cast in its own form."""
    img = clear(); r = R["wrought" if metal == "iron" else metal]
    if metal == "iron":            # one long heavy bar with a stamp
        bar(img, r, 2, 13, 17, 10, 9); poly(img, [(11, 12), (15, 10), (18, 11), (14, 13)], r[2])
    elif metal == "tin":           # two thin sticks
        for x, y in ((3, 19), (5, 8)):
            one = np.zeros_like(img); bar(one, r, x, y, 17, 6, 5); outline(one, r[0]); m = one[..., 3] > 0; img[m] = one[m]
        return img
    elif metal == "copper":        # a round cake, as copper was cast in a pit
        yy, xx = np.mgrid[:N, :N]; low = ((xx-15.5)/13)**2 + ((yy-18)/8.5)**2 < 1; up = ((xx-15.5)/13)**2 + ((yy-14)/7.5)**2 < 1; dip = ((xx-15.5)/7)**2 + ((yy-13.5)/3.4)**2 < 1
        img[low | up, 3] = 255; img[low, :3] = r[1]; img[low & (xx < 18), :3] = r[2]; img[up, :3] = r[3]; img[up & (xx + 2*yy > 47), :3] = r[2]; img[dip, :3] = r[2]; img[dip & (yy < 13), :3] = r[1]
        img[up & ~np.roll(up, 1, 0) & (xx > 6) & (xx < 17), :3] = r[4]; img[up & ~np.roll(up, 2, 0) & (xx > 6) & (xx < 12), :3] = r[4]
    else:                          # three short bars in a heap
        for x, y in ((1, 19), (15, 20), (8, 9)):
            one = np.zeros_like(img); bar(one, r, x, y, 9, 6, 7); outline(one, r[0]); m = one[..., 3] > 0; img[m] = one[m]
        return img
    return outline(img, r[0])
def plate():
    img = clear(); q4 = R["wrought"]; r = [np.append(c, 255) for c in q4]
    for y in range(4, 28):
        for x in range(4, 28): img[y, x] = r[3] if x + y < 26 else r[2]
    for k in range(4, 28): img[4, k] = img[k, 4] = r[4]; img[27, k] = img[k, 27] = r[0]; img[26, k] = r[1]; img[k, 26] = r[1]
    for y, x in ((7, 7), (7, 23), (23, 7), (23, 23)): img[y:y+2, x:x+2] = r[1]; img[y, x] = r[4]
    for t in range(9): dot(img, 11 + t, 19 - t, q4[4])
    return img
# Things drawn from outlines: a mask, then light from the upper left and a closed dark contour.
def area(*points):
    m = Image.new("1", (N, N)); ImageDraw.Draw(m).polygon(points, fill=1); return np.array(m)
def oval(x0, y0, x1, y1):
    m = Image.new("1", (N, N)); ImageDraw.Draw(m).ellipse((x0, y0, x1, y1), fill=1); return np.array(m)
def moved(m, dx, dy):
    o = np.zeros_like(m); o[max(0, dy):N+min(0, dy), max(0, dx):N+min(0, dx)] = m[max(0, -dy):N+min(0, -dy), max(0, -dx):N+min(0, -dx)]; return o
def solid(img, m, ramp, depth=2, edge=0):
    r = [np.append(c, 255) for c in R[ramp]]; inner = m & moved(m, 1, 0) & moved(m, -1, 0) & moved(m, 0, 1) & moved(m, 0, -1)
    img[m] = r[2]; img[m & ~moved(m, -depth-1, -depth-1)] = r[1]; img[inner & ~moved(m, depth+1, depth+1)] = r[3]
    shine = inner & ~(moved(inner, 1, 0) & moved(inner, 0, 1)); y, x = np.nonzero(shine)
    if len(x): k = x + y; low = k.min(); keep = k < low + 7; img[y[keep], x[keep]] = r[4]
    img[m & ~inner] = r[edge]; return img
def torch():
    img = clear(); solid(img, area((14, 13), (17, 13), (17, 31), (14, 31)), "wood", 1); solid(img, area((13, 11), (18, 11), (18, 14), (13, 14)), "coalitem", 1); flame(img, 15.5, 12, 11); return img
def flame(img, x, base, height, around=True):
    """A pointed tongue in flat bands, the hottest inside."""
    for k, (v, size) in enumerate(((0, 1), (1, .84), (2, .66), (3, .46), (4, .26))):
        if not around and k == 0: continue
        for i in range(round(height * size)):
            u = i / (height * size); w = height * .4 * size * math.sin(math.pi * min(1, .28 + .72 * u)) ** .8; c = x + math.sin(u * 2.6) * height * .07 * u
            for j in np.arange(-w, w + .01, .5): dot(img, c + j, base - i, R["flame"][v])
def lantern():
    img = clear(); ring = oval(11, 0, 20, 9) & ~oval(13, 2, 18, 7); solid(img, ring, "steel", 1); solid(img, area((9, 7), (22, 7), (25, 12), (6, 12)), "steel", 1)
    glass = area((8, 13), (23, 13), (23, 26), (8, 26)); img[glass] = (*rgb("#5E3A12"), 255); img[area((10, 13), (21, 13), (21, 26), (10, 26))] = (*rgb("#A8691C"), 255); flame(img, 15.5, 25, 12, False)
    for x in (7, 23): solid(img, area((x, 12), (x+1, 12), (x+1, 26), (x, 26)), "steel", 1)
    solid(img, area((6, 26), (25, 26), (26, 31), (5, 31)), "steel", 1); return img
def furnace(lit, n=0):
    img = paint(cobble(), R["cobble"]).copy(); f = R["cobble"]
    for k in range(3):
        v = (4, 2, 0)[k]; img[k, k:N-k] = img[k:N-k, k] = f[v]; img[N-1-k, k:N-k] = img[k:N-k, N-1-k] = f[max(0, v-1)]
    dark = rgb("#14110F"); arch = area((9, 16), (22, 16), (25, 19), (25, 28), (6, 28), (6, 19)); rim = arch | moved(arch, 1, 0) | moved(arch, -1, 0) | moved(arch, 0, -1) | moved(arch, 0, 1); rim |= moved(rim, 0, -1)
    img[rim] = f[3]; img[moved(rim, -1, -1) & rim & ~moved(rim, 1, 1)] = f[4]; img[arch] = dark; img[6:11, 7:25] = f[3]; img[7:10, 8:24] = dark
    if lit:
        a = np.dstack([img, np.full((N, N), 255, np.uint8)])
        for x, h in ((10, 8), (21, 9), (15.5, 11)): flame(a, x, 27, h)
        old = a.copy(); fl = R["flame"]
        for v in range(5): # tongues of fire flare up and sink, one after the other
            for x0, k in ((0, 0), (13, 1), (18, 2)):
                x1 = {0: 13, 13: 18, 18: N}[x0]; m = (old[:, x0:x1, :3] == fl[v]).all(-1); a[:, x0:x1, :3][m] = fl[min(4, max(0, v + (0, 1, 0, -1)[(k + n) % 4]))]
        img[arch] = a[arch][:, :3]; img[8, 9:23] = R["flame"][1]; img[8, 12:20] = R["flame"][3]; img[28, 6:26] = R["flame"][0]
    for x in (11, 15, 16, 20): img[17:28, x] = f[0]
    return img
def door():
    """Half a block wide and two high: the middle sixteen columns are the whole door."""
    img = clear(); w = [np.append(c, 255) for c in R["plank"]]; s = [np.append(c, 255) for c in R["steel"]]
    img[:, 8:24] = w[2]
    for x in (12, 16, 20): img[:, x] = w[0]; img[:, x+1 if x < 20 else x+1] = w[3]
    for x, y, n in ((10, 13, 5), (14, 22, 4), (18, 12, 4), (22, 23, 5)): img[y:y+n, x] = w[1]
    img[:, 8] = img[0, 8:24] = w[0]; img[:, 23] = img[31, 8:24] = w[0]; img[1, 9:23] = img[1:31, 9] = w[4]; img[30, 9:23] = img[2:31, 22] = w[1]
    img[4:10, 12:20] = w[0]; img[5:9, 13:19] = (*rgb("#14110F"), 255)
    for x in (14, 17): img[5:9, x] = s[2]
    for y in (12, 25): img[y:y+3, 9:20] = s[2]; img[y, 9:20] = s[4]; img[y+2, 9:20] = s[0]; img[y+1, 11] = img[y+1, 17] = s[0]
    img[17:21, 19:22] = s[0]; img[17:20, 19:21] = s[3]; img[17, 19] = s[4]; return img
def ladder():
    img = clear()
    for y in (2, 10, 18, 26): solid(img, area((4, y), (27, y), (27, y+3), (4, y+3)), "wood", 1)
    w = [np.append(c, 255) for c in R["wood"]]
    for x in (4, 23):
        for k, v in enumerate((0, 4, 2, 1, 0)): img[:, x+k] = w[v]
        for y in (3, 11, 19, 27): img[y:y+2, x+2] = w[0]
    return img
def bed():
    img = clear(); solid(img, area((1, 22), (30, 22), (30, 27), (1, 27)), "wood", 1)
    for x in (1, 27): solid(img, area((x, 22), (x+3, 22), (x+3, 31), (x, 31)), "wood", 1)
    solid(img, area((0, 7), (3, 7), (3, 31), (0, 31)), "wood", 1); solid(img, area((28, 14), (31, 14), (31, 31), (28, 31)), "wood", 1)
    solid(img, area((4, 16), (27, 16), (27, 23), (4, 23)), "sheet", 1); solid(img, area((4, 12), (11, 11), (13, 14), (13, 18), (4, 18)), "sheet", 2)
    solid(img, area((13, 14), (24, 13), (28, 15), (28, 25), (13, 25)), "bedding", 2); img[15:25, 13:16] = np.append(R["sheet"][3], 255); img[15:25, 15] = np.append(R["sheet"][1], 255); img[14:25, 13] = np.append(R["bedding"][0], 255)
    for ramp, a, b in (("sheet", 0, 1), ("sheet", 4, 3), ("bedding", 4, 3)): img[(img[..., :3] == R[ramp][a]).all(-1) & (img[..., 3] > 0)] = np.append(R[ramp][b], 255) # twelve colours at most
    return img
def glass():
    img = clear(); r = [np.append(rgb(c), 255) for c in "#5F8C9C #8FBCC9 #B7DBE3 #D9F0F4 #FFFFFF".split()]
    img[0] = img[:, 0] = r[3]; img[31] = img[:, 31] = r[1]; img[1, 1:31] = img[1:31, 1] = r[2]; img[30, 1:31] = img[1:31, 30] = r[0]
    for start, n, v in ((13, 7, 4), (14, 6, 4), (17, 9, 3), (41, 6, 3), (42, 6, 4)):
        for k in range(n): x = (start - n) // 2 + k + (start % 2); y = start - x; img[y, x] = r[v] if 2 <= x < 30 and 2 <= y < 30 else img[y, x]
    return img
def bucket(fill=None):
    img = clear(); arc = oval(5, 1, 26, 22) & ~oval(7, 3, 24, 20); arc[11:] = False; solid(img, arc, "steel", 1)
    solid(img, area((4, 11), (27, 11), (23, 30), (8, 30)), "steel", 4); s = [np.append(c, 255) for c in R["steel"]]
    img[21, 7:25] = s[0]; img[22, 7:25] = s[3]; img[oval(3, 7, 28, 15)] = s[0]; img[oval(4, 8, 27, 14)] = s[4]; inside = oval(6, 9, 25, 13); img[inside] = (*rgb("#1B1D20"), 255)
    if fill: r = [np.append(rgb(c), 255) for c in fill.split()]; img[inside] = r[1]; img[10, 9:17] = r[2]; img[11, 14:23] = r[2]; img[10, 10:13] = r[3]; img[inside & ~moved(inside, 0, 1)] = r[0]
    return img
def stroke3(img, x, y, n, light, dark):
    for k in range(n): dot(img, x + k * .7, y + k, light); dot(img, x + 1 + k * .7, y + k, light); dot(img, x + 2 + k * .7, y + k, dark)
def apple():
    img = clear(); solid(img, oval(4, 9, 19, 29) | oval(12, 9, 27, 29), "apple", 4); r = R["apple"]
    for x in range(13, 19): dot(img, x, 10 + (x in (14, 17)) + 2 * (x in (15, 16)), r[0])
    for y, x in ((14, 8), (15, 8), (14, 9), (13, 9), (16, 7)): dot(img, x, y, r[4])
    for y in range(3, 12): dot(img, 16 + (y < 6), y, R["wood"][0]); dot(img, 17 + (y < 6), y, R["wood"][1])
    solid(img, area((18, 7), (21, 3), (27, 3), (25, 7), (21, 9)), "cactus", 1); return img
def cooked_meat():
    img = clear(); bone = area((17, 19), (20, 16), (27, 23), (24, 26)) | oval(22, 24, 27, 29) | oval(25, 20, 30, 25); solid(img, bone, "sheet", 1)
    solid(img, oval(2, 2, 20, 18) | area((10, 17), (18, 8), (23, 17), (18, 22)), "meat", 4)
    for x, y, n in ((8, 9, 6), (12, 7, 6), (15, 12, 5)): stroke3(img, x, y, n, R["meat"][1], R["meat"][0])
    return img
def armour(kind):
    img = clear(); s = [np.append(c, 255) for c in R["wrought"]]; dark = (*rgb("#14110F"), 255)
    if kind == "helmet":
        solid(img, area((5, 12), (9, 6), (15, 4), (16, 4), (22, 6), (26, 12), (26, 27), (20, 27), (20, 19), (11, 19), (11, 27), (5, 27)), "wrought", 2); img[13:15, 6:26] = s[0]; img[15, 6:26] = s[4]; img[5:19, 15] = s[4]; img[5:19, 16] = s[1]
        for x in (8, 22): img[22:24, x:x+2] = s[0]; img[22, x] = s[4]
    elif kind == "chestplate":
        solid(img, area((3, 6), (10, 3), (12, 8), (19, 8), (21, 3), (28, 6), (30, 14), (24, 16), (24, 28), (7, 28), (7, 16), (1, 14)), "wrought", 2); img[9:22, 15] = s[4]; img[9:22, 16] = s[0]; img[21, 8:24] = s[0]; img[22, 8:24] = s[4]
        for x in (8, 23): img[8:20, x] = s[0]
        for x in (4, 26): img[8:10, x:x+2] = s[0]; img[8, x] = s[4]
    elif kind == "leggings":
        solid(img, area((6, 3), (25, 3), (27, 29), (18, 29), (16, 13), (15, 13), (13, 29), (4, 29)), "wrought", 2); img[6, 7:25] = s[0]; img[7, 7:25] = s[4]; img[3:7, 14:18] = [np.append(c, 255) for c in (R["brass"][3],)][0]; img[4:6, 15:17] = dark
        for a, b in ((5, 14), (18, 27)): img[18, a:b] = s[0]; img[19, a:b] = s[4]
    else:
        for x in (2, 17): solid(img, area((x+3, 5), (x+11, 5), (x+11, 20), (x+12, 22), (x+12, 27), (x, 27), (x, 22), (x+3, 19)), "wrought", 2); img[9, x+4:x+11] = s[0]; img[10, x+4:x+11] = s[4]; img[25, x+1:x+12] = s[0]
    return img
def pan():
    """Black iron seen a little from above, with a worn bright rim and a long handle."""
    img = clear(); r = [np.append(rgb(c), 255) for c in "#17181B #2B2D31 #3E4146 #5C6066 #A9AFB2".split()]; w = [np.append(c, 255) for c in R["wood"]]
    for k in range(13):
        for d in (-1, 0, 1): dot(img, 19 + k, 12 - k*.8 + d, w[3 - d - 1 if d else 2][:3])
    yy, xx = np.mgrid[:N, :N]; e = ((xx - 12)/11.5)**2 + ((yy - 19)/8.5)**2; i = ((xx - 12)/9.2)**2 + ((yy - 18.4)/6.2)**2
    img[e <= 1] = r[1]; img[(e <= 1) & (yy > 23)] = r[0]; img[(e <= 1) & (e > .82) & (yy < 22)] = r[4]; img[i <= 1] = r[2]; img[(i <= 1) & (xx - yy > -3)] = r[3]; img[(i <= 1) & (i > .8) & (yy < 16)] = r[0]
    return img
def pot():
    """A round copper-brown belly with two ears and a lid."""
    img = clear(); c = [np.append(rgb(k), 255) for k in "#3A1D10 #6A361C #94522B #BD7541 #E0A66E".split()]; yy, xx = np.mgrid[:N, :N]
    for x0 in (3, 28): ear = (((xx - x0)/3.2)**2 + ((yy - 17)/3)**2 <= 1) & (((xx - x0)/1.3)**2 + ((yy - 17)/1.2)**2 > 1); img[ear] = c[1]
    b = (((xx - 15.5)/12)**2 + ((yy - 17)/11)**2 <= 1) & (yy > 12) & (yy < 28); img[b] = c[2]; img[b & (xx < 12)] = c[3]; img[b & (xx > 21)] = c[1]; img[b & (xx > 6) & (xx < 9) & (yy > 14) & (yy < 22)] = c[4]; img[b & (yy > 25)] = c[0]
    l = (((xx - 15.5)/11)**2 + ((yy - 12)/5)**2 <= 1) & (yy < 13); img[l] = c[3]; img[l & (xx > 18)] = c[2]; img[l & (yy == 12)] = c[0]; img[5:8, 14:18] = c[1]; img[5, 14:18] = c[4]
    return img
def cookware(ramp):
    """Hammered sheet metal: small dents in rows."""
    c = [rgb(k) for k in ramp.split()]; yy, xx = np.mgrid[:N, :N]; d = (xx + (yy//4 % 2)*3) % 6; e = yy % 4; i = np.full((N, N), 2); i[(d < 2) & (e == 1)] = 3; i[(d < 2) & (e == 2)] = 1
    return np.array(c, np.uint8)[i]
def food():
    """Lumps in light grey; the game gives them the colour of the dish."""
    i = np.full((N, N), 1); yy, xx = np.mgrid[:N, :N]
    for cy, cx, q in ((5, 6, 4), (6, 20, 5), (15, 13, 5), (16, 27, 4), (24, 5, 5), (26, 20, 5)):
        r = ((yy - cy + 16) % 32 - 16)**2 + ((xx - cx + 16) % 32 - 16)**2; i[r <= q*q] = 2; i[(r <= q*q) & (r > (q-1)**2) & (yy > cy)] = 0; i[(r <= (q-2)**2) & (yy < cy)] = 3
    return np.array([rgb(k) for k in "#8A8A8A #B8B8B8 #D8D8D8 #F8F8F8".split()], np.uint8)[i]
def bowl(food):
    """A wooden bowl, and in it the food in four tones."""
    img = clear(); w = [np.append(c, 255) for c in R["wood"]]; f = [np.append(rgb(c), 255) for c in food.split()]; yy, xx = np.mgrid[:N, :N]
    b = (((xx - 15.5)/13.5)**2 + ((yy - 14)/13)**2 <= 1) & (yy >= 14); img[b] = w[2]; img[b & (xx < 10)] = w[3]; img[b & (xx > 22)] = w[1]; img[b & (yy > 24)] = w[0]
    rim = ((xx - 15.5)/13.5)**2 + ((yy - 14)/5)**2; img[rim <= 1] = w[4]; s = ((xx - 15.5)/11.5)**2 + ((yy - 14)/3.7)**2 <= 1; img[s] = f[1]; img[s & ((xx*3 + yy*5) % 11 < 3)] = f[2]; img[s & ((xx*5 + yy*7) % 17 < 2)] = f[3]; img[s & (yy < 12)] = f[0]
    return img
def baked(golden):
    img = apple().copy(); m = img[..., 3] > 0; yy, xx = np.mgrid[:N, :N]; r = [rgb(c) for c in ("#6B3A12 #A8641C #D9982E #F6CC58 #FFF0A8" if golden else "#40200F #6B3A1E #8F5630 #B27A48 #D0A274").split()]
    lum = img[..., :3].astype(int).sum(-1); q = np.digitize(lum, np.quantile(lum[m], (.15, .4, .7, .92))); img[m, :3] = np.array(r, np.uint8)[q[m]]; return img
def spyglass():
    """Three brass tubes, each narrower than the last, with a dark leather grip; lies across the picture, wide end at the upper right."""
    yy, xx = np.mgrid[:N, :N]; s = ((xx - 15.5) - (yy - 15.5))/2**.5; t = ((xx - 15.5) + (yy - 15.5))/2**.5; img = clear(); a = abs(t)
    for lo, hi, w, ramp in ((-18, -8, 2.6, "brass"), (-9, 3, 3.8, "wheel"), (2, 17, 5, "brass"), (14, 18, 6, "brass"), (-19, -16, 3.6, "brass"), (1, 4, 5.6, "brass")):
        r = [np.append(c, 255) for c in R[ramp]]; m = (s > lo) & (s < hi) & (a < w)
        img[m] = r[2]; img[m & (t < -w*.3)] = r[3]; img[m & (t < -w*.55) & (t > -w*.8)] = r[4]; img[m & (t > w*.45)] = r[1]
        img[m & ~(np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1))] = r[0]
    glass = (s > 16) & (s < 18) & (a < 4.4); img[glass] = np.append(rgb("#8FC7DC"), 255); img[glass & (t < -1)] = np.append(rgb("#D8F0F6"), 255)
    return img
def diamond():
    """A cut stone seen from the side: a flat table, a belt of small facets, a point."""
    img = clear(); solid(img, area((9, 6), (22, 6), (29, 13), (16, 28), (15, 28), (2, 13)), "diamond", 3); r = [np.append(c, 255) for c in R["diamond"]]
    img[area((10, 7), (15, 7), (11, 12), (4, 12))] = r[3]; img[area((16, 7), (21, 7), (20, 12), (12, 12))] = r[4]; img[area((22, 7), (27, 12), (21, 12))] = r[2]
    img[area((4, 14), (10, 14), (14, 26))] = r[3]; img[area((11, 14), (20, 14), (15, 26))] = r[2]; img[area((21, 14), (27, 14), (17, 26))] = r[1]; img[13, 3:29] = r[0]
    for a, b in ((10, 15), (21, 16)):
        for y in range(14, 27): img[y, round(a + (b - a) * (y - 14) / 13)] = r[0]
    for y, x in ((9, 15), (8, 16), (17, 8), (18, 8)): img[y, x] = (255, 255, 255, 255)
    return img
# Hides. They tile, 32 dots to a block, so one hide fits every box of a body.
def shag():
    """Long hair in overlapping locks, each with a pointed end."""
    a = np.full((N, N), 1)
    for row in range(4):
        for k in range(5):
            x0 = k * 6.4 + (row % 2) * 3.2; ln = 11 + (k * 3 + row) % 3; y0 = row * 8 + (k * 5 + row * 2) % 3
            for t in range(ln):
                w = 3.4 * min(1, (ln - t) / 6); c = x0 + math.sin(t * .35 + k) * .8
                for j in np.arange(-w, w + .1, .5): a[int(y0 + t) % N, int(c + j) % N] = 0 if abs(j) > w - .5 and t > 3 else 3 if j < -w * .2 else 2 if j < w * .5 else 1
            for t in range(2, 6): a[int(y0 + t) % N, int(x0 - 1) % N] = 4 if (k + row) % 3 == 0 else 3
    return a
def curls():
    """Tight curls: small round tufts, lit from the upper left."""
    i, dx, dy, gap = cells(40, 31, 3); a = np.full((N, N), 3); lean = dx + dy; r = np.hypot(dx, dy)
    a[lean > 1] = 2; a[borders(i) & (lean > .5)] = 1; a[junctions(i) & (i % 3 == 0)] = 0; a[(np.hypot(dx + 1, dy + 1) < 1.1) & (i % 2 == 0)] = 4; a[(r < .8) & (i % 2 == 1)] = 2; return a
def shorn():
    """Bare skin with the tracks of the shears."""
    a = np.full((N, N), 2)
    for y in range(0, N, 8):
        for x in range(N):
            q = round(y + 1.4 * math.sin(2 * math.pi * x / 32 + y)); a[q % N, x] = 1; a[(q + 1) % N, x] = 3
            if (x + y * 3) % 16 in (3, 4, 5): a[q % N, x] = 0
    return a
def pig():
    """Smooth skin with a few folds and bristles."""
    a = np.full((N, N), 2); i, dx, dy, gap = cells(6, 44, 1); a[(np.hypot(dx + 2, dy + 3) < 3.2) & (i % 2 == 0)] = 3
    for x, y in ((4, 6), (13, 3), (24, 8), (8, 17), (19, 14), (29, 20), (3, 27), (15, 25), (25, 29)): a[y, x] = a[(y+1) % N, x] = 1; a[y, (x-1) % N] = 4
    for x, y, n in ((2, 1, 5), (10, 12, 4), (21, 2, 4), (28, 13, 5), (16, 21, 4), (6, 23, 3)): # bristles, leaning back
        for t in range(n): a[(y + t) % N, (x + t//2) % N] = 1
    return a
def feathers():
    """Rounded feathers like roof tiles, every second row shifted."""
    a = np.full((N, N), 2)
    for y in range(N):
        for x in range(N):
            row = (y + 4) // 8; dx = (x + 4 * (row % 2)) % 8 - 3.5; t = (y + 4) % 8; edge = 7.2 - dx * dx * .32
            a[y, x] = 0 if abs(t - edge) < .8 else 1 if t > edge else 4 if t == 1 and abs(dx) < 1 else 3 if dx < -.5 else 2
    return a
def spots(a, skin, patch):
    """Large patches of another colour, straight-sided like everything here."""
    i, dx, dy, gap = cells(7, 63, 1); dark = i % 3 == 0; img = paint(a, ramp(skin)).copy(); img[dark] = paint(a, ramp(patch))[dark]; img[dark & borders(i)] = ramp(patch)[0]; return img
ramp = lambda c: [rgb(h) for h in c.split()]
# Four coats of each animal, the usual one first.
COATS = (("cow", shag, ("#3A1A0C #5E2E14 #86451E #AB622E #CF8A4A", "#0F0D10 #1E1A1E #302A2E #463E42 #655A5C", "#7A6444 #A88F66 #CDB68A #E2D0AA #F4E9CC", "#33291F #54452F #766346 #96825F #B7A27C")),
 ("sheep", curls, ("#8C8371 #B5AC98 #D8D0BD #ECE6D7 #FBF8EF", "#55544F #787770 #9B9A92 #B9B8AF #D6D5CC", "#3A2A1E #57412F #775B43 #967659 #B79676", "#1E1B1D #312D30 #474247 #5E585D #7C757A")),
 ("pig", pig, ("#7E3F3C #B26A62 #D48D82 #E6AA9E #F5CDC3", "#7E3F3C #B26A62 #D48D82 #E6AA9E #F5CDC3", "#26201F #3B3231 #524645 #6B5C5A #8A7874", "#5A2A12 #8A481F #B4652F #CF8546 #E8AC70")),
 ("chicken", feathers, ("#7A5A34 #B08A54 #DDBE88 #F0DDB4 #FCF3DC", "#8E8C88 #BDBBB6 #E2E0DB #F3F2EE #FFFFFF", "#14141C #22242F #343845 #4A505F #6B7384", "#4A1E0E #743216 #A04C22 #C26A34 #E29858")))
def hide_parts():
    """Sixteen plain squares for the small things: eyes, horns, hooves, snouts and beaks."""
    img = np.zeros((N, N, 3), np.uint8); c = "#14110F #D9C79A #2B211B #C4756C #F0A02C #C62A24 #2E2622 #FFFFFF #E2B23A #7E3F3C #8C2B26 #E8A79C #CF8A4A #9A8676 #7A675A #8A7874".split()
    for k, v in enumerate(c):
        y, x = k // 4 * 8, k % 4 * 8; r = np.array(rgb(v), float); img[y:y+8, x:x+8] = r; img[y:y+2, x:x+8] = img[y:y+8, x:x+2] = np.minimum(255, r * 1.14 + 8); img[y+6:y+8, x:x+8] = img[y:y+8, x+6:x+8] = r * .8
    img[1:4, 1:4] = 235 # the glint in an eye
    return img
TIERS = {"wooden": ("wooden", "ash"), "stone": ("chipped", "ash"), "bronze": ("bronze", "oak"), "iron": ("wrought", "oak"), "diamond": ("gem", "dusk")}
# Bites out of a stone edge, as (s, t).
BITES = {"pickaxe": ((14.8, -4), (13.4, 5)), "axe": ((14.6, -8), (3.5, -7)), "sword": ((12, -3.6), (4, 3.6), (0, -3.6)), "shovel": ((14.5, -5), (9, 5), (18, 2)), "hammer": ((14, -5), (5, 4), (5, -9), (14, 9)), "hoe": ((14.4, -3), (6, -10))}
def tool(kind, tier):
    """Lies across the picture, handle at the lower left. s runs along the handle, t across it. Each tier has its own colours, outline, joint and head."""
    yy, xx = np.mgrid[:N, :N]; s = ((xx - 15.5) - (yy - 15.5))/2**.5; t = ((xx - 15.5) + (yy - 15.5))/2**.5; a = abs(t); img = clear()
    head, hand = ([np.append(c, 255) for c in R[q]] for q in TIERS[tier]); cord = [np.append(c, 255) for c in R["cord"]]
    raw = tier in ("wooden", "stone"); pick = lambda *v: v[list(TIERS).index(tier)]; mid = 0; blade = np.zeros((N, N), bool)
    if kind == "pickaxe":
        reach, thick, bend = pick((11.5, 2.6, 19), (12, 3.3, 18), (12.5, 3.3, 12), (14, 3.2, 17), (14, 3.6, 15)); top, joint = 11, 6
        m = (abs(s - (11 - t*t/bend)) < thick - a*(.05 if tier == "wooden" else .13)) & (a < reach)
    elif kind == "axe":
        w, reach = pick((.22, 9), (.3, 9.5), (.55, 11), (.42, 11), (.6, 12)); top, joint, mid = 13, 3, -4
        m = (t > -reach) & (t < (3 if raw else 4.5)) & (abs(s - 8) < np.where(t < 0, 2.8 + a*w, 3 - .35*np.maximum(t, 0)))
        if tier in ("bronze", "diamond"): m &= (s - 8)**2 + (t + 1)**2 < (reach + 1)**2 - 4
    elif kind == "sword":
        w, tip = pick((3.4, 17), (3.4, 18), (3.3, 20), (2.7, 21), (3, 21)); top, joint = -6, -9.5
        blade = (s > -6) & (s < tip) & (a < np.minimum(w + (tier == "bronze")*.7*np.sin((s + 2)*.28), (tip + .5 - s)*(.55 if tier == "bronze" else 1.3 if raw else .9)))
        m = blade | (s > -8.5) & (s < -5.5) & (a < (4.2 if raw else 6.5))
    elif kind == "shovel":
        w, tip, point = pick((4, 17, 3), (4.7, 18.5, 1.2), (5.2, 18.5, 0), (4.9, 20, .8), (5.6, 20, 1)); top, joint = 8, 4.6
        m = (s > 6) & ((a/w)**2 + (np.maximum(s - 11.5, 0)/(tip - 11.5))**2 < 1 if not point else a < np.minimum(w, (tip - s)*point))
    elif kind == "hammer":
        w, h = pick((8.5, 4.4), (8.8, 4.6), (9, 3.4), (9.5, 4.2), (10, 4.6)); top, joint, mid = 12, 3.4, -3
        m = (a < w) & (abs(s - 9.5) < (h + (a > 5.5)*1.3 if tier == "bronze" else h)) & (abs(s - 9.5) + a < w + h - pick(2.2, 1.2, 1, .1, 3))
    elif kind == "hoe":
        w = pick(8.8, 9.5, 11, 11, 11); top, joint = 13, 6.6; m = (s > 9.2) & (s < 13.5) & (t > 1.5 - w) & (t < 2.5) | (s > (7 if raw else 5.5)) & (s < 13.5) & (t > -w) & (t < 3.4 - w)
    else: top, joint = 0, -1; m = (s >= 0) & (s < 17 - (t + 4)*.35) & (a < np.where(s > 9, 1.8 + (s - 9)*.32, 1.8))
    if tier == "stone":
        for cs, ct in BITES[kind]: m &= abs(s - cs) + abs(t - ct) > 1.9
    def part(m, r, mid):
        e = m & ~(np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1))
        img[m] = r[2]; img[m & (t < mid)] = r[3]; img[m & (t > mid + 1.6)] = r[1]; img[e] = r[0]; img[m & ~e & np.roll(e, 1, 0) & (t < mid)] = r[4]; return e
    part((a < (3.4 - (s > -4)*.9 if kind == "chisel" else 1.7)) & (s > -18) & (s < top), hand, -.4); e = part(m, head, mid)
    if not raw: img[blade & ~e & (a < .8) & (s < 15) & (s > -3)] = head[1]
    if tier == "iron" and kind != "chisel": img[m & ~e & (abs((s + t*.4) % 9 - 4.5) < .8) & (t < mid)] = head[4]
    j = (a < 2.6) & (abs(s - joint) < (2.6 if raw else 1.7)) # a cord in turns, or a ferrule of the head's metal
    if raw: img[j] = np.array(cord)[np.where(np.floor(s*1.42) % 2 == 0, 2, 1)][j]; img[j & (t > 1.4)] = cord[0]
    else: img[j] = np.array(head)[np.where(t < -.8, 4, np.where(t < 1, 2, 0))][j]
    return img
def stick():
    yy, xx = np.mgrid[:N, :N]; s = xx - yy; t = abs(xx + yy - 31); img = clear(); r = [np.append(c, 255) for c in R["wood"]]; m = (t < 4) & (abs(s) < 21)
    img[m] = r[2]; img[m & (xx + yy < 31)] = r[3]; img[m & (t > 2)] = r[0]; return img
def wool():
    img = clear(); p = R["wool"]; yy, xx = np.mgrid[:N, :N]; m = np.zeros((N, N), int)
    for cx, cy, r in ((10, 13, 6), (18, 10, 6), (23, 17, 6), (15, 20, 7), (8, 20, 4)):
        d = np.hypot(xx - cx, yy - cy); a = (xx - cx) + (yy - cy); in_ = d <= r; m[in_] = np.where(d > r - 1.2, 1, np.where(a < -r*.5, 5, np.where(a > r*.5, 2, 3)))[in_]
    for k in range(1, 6): img[m == k] = np.append(p[k - 1], 255)
    e = (m > 0) & ~((np.roll(m, 1, 0) > 0) & (np.roll(m, -1, 0) > 0) & (np.roll(m, 1, 1) > 0) & (np.roll(m, -1, 1) > 0)); img[e] = np.append(p[0], 255); return img
def shears():
    img = clear(); q = R["steel"]; b = R["bark"]
    for side in (-1, 1):
        for t in range(18):
            w = 2 if t > 4 else 1
            for k in range(-w, w + 1): dot(img, 16 + side*(5.5 - t*.36) + k, 3 + t, q[0] if abs(k) == w else q[4] if k == -1 else q[2])
        for a in range(0, 360, 6):
            for r, c in ((5, 0), (4, 3), (3, 1)): dot(img, 16 - side*5.5 + r*math.cos(math.radians(a))*.85, 25 + r*math.sin(math.radians(a)), b[c])
    dot(img, 15, 18, q[4]); dot(img, 16, 18, q[0]); return img
def cloud():
    """Round lumps lit from the upper left, no outline; where three of them meet one looks through. Tiles on every side."""
    i, dx, dy, gap = cells(11, 88, 2); d = np.hypot(dx, dy); lean = dx + dy
    a = np.where(lean < -4, 4, np.where(lean > 5.5, 1, np.where(lean > 2, 2, 3))); a[(gap < 1.1) & (lean > 0)] = 1
    img = ramped(a, "cloud"); j = junctions(i); hole = (j | np.roll(j, 1, 0)) & (d > 4.5); alpha = np.where(hole, 0, 255).astype(np.uint8)
    return np.dstack([img, alpha])
def raft():
    """Seen from above and the side: five logs with their rings at the front, two planks across."""
    img = clear(); b, w, p = R["bark"], R["wood"], R["plank"]
    for i in range(5):
        for t in range(20):
            for k in range(5): dot(img, 2 + i*4 + t*.42 + k*.9, 25 - t, b[0] if k == 0 else b[3] if k == 1 else b[2] if k < 4 else b[1])
        for dy in range(4):
            for dx in range(4): dot(img, 2 + i*4 + dx, 26 + dy, w[0] if dx == 3 or dy == 3 else w[4] if dx == 1 and dy == 1 else w[2])
    for y0 in (11, 20):
        off = (25 - y0)*.42
        for x in range(0, 23):
            for dy in range(3): dot(img, 1 + off + x, y0 + dy, p[0] if dy == 2 or x in (0, 22) else p[4] if dy == 0 else p[2])
    return img
def gravel():
    i, dx, dy, _ = cells(34, 63, 2); a = np.where(dx + dy < -1.5, 3, np.where(dx + dy > 1.8, 1, 2)) + (i % 6 == 0) - (i % 5 == 1); a[borders(i)] = 0; return np.clip(a, 0, 4)
def obsidian():
    i, dx, dy, _ = cells(8, 72, 1, .8); a = np.where(dx + dy < -4, 3, np.where(dx + dy > 4, 1, 2)); b = borders(i); a[b] = 0
    img = ramped(a, "obsidian"); img[np.roll(b, 1, 1) & ~b & (dx + dy < -2) & (i % 2 == 0)] = rgb("#5A3F8C")
    return img

def strata(cuts, seed):
    """Uneven beds of rock: a light upper lip, a dark undercut, and a few cracks. Tiles sideways and up."""
    a = np.full((N, N), 2); rnd = np.random.default_rng(seed)
    for k, y0 in enumerate(cuts):
        for x in range(N):
            y = round(y0 + 1.3*math.sin(2*math.pi*(x/32 + k*.37)) + .8*math.sin(2*math.pi*(2*x/32 + k*.61)))
            a[y % N, x] = 0; a[(y+1) % N, x] = 4 if (x + 9*k) % 32 < 13 else 3; a[(y+2) % N, x] = 3; a[(y-1) % N, x] = 1
        for _ in range(2):
            x, h = rnd.integers(N), (cuts[(k+1) % len(cuts)] - y0) % N
            for t in range(3, max(4, h - 2)): a[(y0 + t) % N, (x + t//3) % N] = 1
    return a
def belt():
    a = np.full((N, N), 2)
    for y in range(N): a[y] = (4, 3, 2, 2, 2, 2, 1, 0)[y % 8]
    a[:, :3] = 1; a[:, 3] = 0; a[:, -3:] = 1; a[:, -4] = 0
    return a
def spring(arrow):
    """A dark iron plate with a yellow and black edge."""
    yy, xx = np.mgrid[:N, :N]; s = R["steel"]; img = np.zeros((N, N, 3), np.uint8); rim = np.minimum(np.minimum(xx, yy), np.minimum(N-1-xx, N-1-yy)); img[:] = s[1]
    img[(xx + yy) < 26] = rgb("#666C6F"); edge = rim < 4; stripe = np.where(((xx + yy) // 4 % 2 == 0)[..., None], rgb("#E2B52E"), rgb("#1B1A18")); img[edge] = stripe[edge]; img[rim == 4] = s[0]
    if arrow: m = (np.abs(yy - 15.5) < 2.2) & (xx > 8) & (xx < 17) | (np.abs(yy - 15.5) < (24 - xx) * .85) & (xx > 15) & (xx < 25)
    else: d = np.maximum(np.maximum(abs(xx-15.5), abs(yy-15.5)), (abs(xx-15.5) + abs(yy-15.5))*.72); m = (d < 8) & (d > 4.5)
    img[moved(m, 1, 1)] = s[0]; img[m] = rgb("#E2B52E"); return img
def spring_rim():
    yy, xx = np.mgrid[:N, :N]; return np.where(((xx + yy) // 4 % 2 == 0)[..., None], rgb("#C99B22"), rgb("#1B1A18")).astype(np.uint8)
def peg_drum():
    """Staves of oak, running along the drum."""
    a = np.full((N, N), 2)
    for y in range(0, N, 8): a[y] = 0; a[y+1] = 3; a[y+7] = 1; a[y+4, (y*3) % 20:(y*3) % 20 + 9] = 1; a[y+3, (y*5 + 12) % 22:(y*5 + 12) % 22 + 7] = 3
    a[1, 4:9] = a[17, 18:23] = 4; return a
def peg_brass():
    img = np.zeros((N, N, 3), np.uint8); b = R["brass"]; img[:] = b[2]; img[:15] = b[3]; img[:, :14] = b[3]; img[12:16, 12:16] = b[4]; img[18:] = b[1]; return img
def chest(side):
    img = machine("plank", "steel").copy(); s = R["steel"]
    if side:
        img[11, 4:28] = R["plank"][0]; img[12, 4:28] = R["plank"][4]
        img[8:17, 13:19] = s[2]; img[8, 13:19] = s[4]; img[16, 13:19] = s[0]; img[8:17, 18] = s[1]; img[11:14, 15:17] = rgb("#14110F")
    else: img[4:28, 8:10] = img[4:28, 22:24] = s[2]; img[4:28, 10] = img[4:28, 24] = s[0]
    return img

# Drawings that stand alone, so tiling checks do not apply.
LOOSE = {"hide_parts", "hide_pig_1", "peg", "chime", "hot_meteor", "spring_plate", "spring_top", "spring_rim", "furnace_front", "furnace_front_lit", "belt", "funnel", "chest_top", "chest_side", "crusher", "crafter", "casing", "casing_hole", "chain", "shaft", "cog", "wheel_wood", "motor", "motor_hole", "log_end", "silverwood_end", "greatwood_end", "rune", "meteor", "redwood_end", "grass_side", "snowy_grass_side", "slimy_grass_side", "tnt_side", "tnt_top", "tnt_bottom", "sandstone_side", "sandstone_top", "cactus_side", "cactus_top", "screen_wall", "congealed_slime", "roof_tile"}

def columns():
    """Basalt stands in upright columns, lit on the left."""
    i, dx, dy, gap = cells(9, 12, 2, .35); b = borders(i); a = np.array([2, 3, 2, 1, 2, 3, 2, 1, 2])[i]; a[dx > 2.5] -= 1; a[np.roll(b, 1, 1) & ~b & (dx < 0)] = 4; a[b] = 0; return np.clip(a, 0, 4)
def hot_meteor(c, n=0):
    """Our meteor stone while it glows: the same dark chips, with a third of the cracks alight. Lava is mostly bright, this is mostly dark."""
    img = ramped(np.maximum(c - 1, 0), "meteor"); i, dx, dy, gap = cells(15, 8, 1); f = [rgb(x) for x in "#C23A0C #FF7A1E #FFC24A #FFF0B0".split()]
    lit = i % 3 == 0; k = np.array([0, 1, 0, -1])[(i//3 + n) % 4]
    for w, v in ((2.2, 0), (1.5, 1), (.8, 2)): m = lit & (gap < w); img[m] = np.array(f)[np.clip(v + k, 0, 3)][m]
    return img
def star_trail():
    """Head at the right, a tail in broken steps to the left. It is stretched a lot."""
    img = np.zeros((N, N, 4), np.uint8); p = [rgb(x) for x in "#FFFFFF #EAF4FF #BCD8FF #8AB0F0".split()]; y, x = np.mgrid[:N, :N]; d = np.abs(y - 15.5); w = np.minimum(1 + 9*(x/31)**2.2, 3.2 + (31 - x)*1.6)
    for k, (part, c) in enumerate(((1, 3), (.7, 2), (.45, 1), (.25, 0))): m = (d < w*part) & (x >= k*5); img[m] = (*p[c], 255)
    img[(x < 14) & ((x*3 + (y//2)*5) % 7 < 2)] = 0
    m = np.maximum(np.abs(x - 28.5), d) < 3.2; img[m] = (*p[0], 255)
    return img
def smoke(k):
    """Four stages of one puff: tight and dark, then wide, pale and torn."""
    img = np.zeros((N, N, 4), np.uint8); p = [rgb(x) for x in ("#2A2724 #3F3B37 #57524D #6E6862".split(), "#3B3835 #54504C #6E6964 #867F79".split(), "#5A5652 #746F6A #8D8781 #A39D96".split(), "#77726D #918B85 #A8A29B #BBB5AE".split())[k]]
    blobs = [(16, 18, 9), (9, 15, 6), (23, 15, 6.5), (15, 9, 6.5), (21, 23, 5.5), (10, 23, 5)]; y, x = np.mgrid[:N, :N]; tone = np.full((N, N), -1); s = (.72, .88, 1, 1)[k]
    for n, (bx, by, r) in enumerate(blobs):
        dx, dy = x - (16 + (bx - 16)*s), y - (16 + (by - 16)*s); m = np.maximum(np.maximum(np.abs(dx), np.abs(dy)), (np.abs(dx) + np.abs(dy))*.74) < r*s*(1, 1, 1, .8)[k]
        tone[m] = np.where(dx + dy*1.4 < -r*.35, 3, np.where(dx + dy < r*.5, 2, 1))[m]
        tone[m & (np.abs(dx) + np.abs(dy) > r*s*1.25)] = 0
    for t in range(4): img[tone == t] = (*p[t], 255)
    if k > 1: i, dx, dy, gap = cells(46, 21, 1); img[(i % (6 if k == 2 else 3) == 0)] = 0
    return img

def lamp(ramp, blots, rim):
    """Sun or moon: a full square with a chipped inner face and a few angular blots, (x, y, half size, colour)."""
    p = np.array([rgb(c) for c in ramp.split()], np.uint8); a = np.zeros((N, N), int); y, x = np.mgrid[:N, :N]; d = np.maximum(np.abs(x - 15.5), np.abs(y - 15.5)); k = np.abs(x - 15.5) + np.abs(y - 15.5)
    for i, (box, cut) in enumerate(rim): a[(d < box) & (k < cut)] = i + 1
    for bx, by, r, c in blots: a[(np.abs(x - bx) + np.abs(y - by) * 1.3 < r * 1.6) & (np.abs(x - bx) < r) & (np.abs(y - by) < r)] = c
    return np.dstack([p[a], np.full((N, N), 255, np.uint8)])

def cloth(ramp, seams):
    """Woven cloth or leather: soft patches, a stitched seam and folds."""
    rng = np.random.default_rng(5); i = np.full((N, N), 2); yy, xx = np.mgrid[:N, :N]
    for _ in range(9): stroke(i, rng.integers(N), rng.integers(N), rng.uniform(-.3, .3), int(rng.integers(5, 10)), int(rng.choice([1, 3])), 2)
    for y in seams: i[y] = 0; i[(y + 1) % N][::3] = 4
    i[(yy % 8 == 5) & (rng.random((N, N)) < .3)] = 1
    return paint(i, R[ramp])
def cracks(stage):
    """Dark lines that run out from the middle and fork; each stage keeps the lines of the one before."""
    rng = np.random.default_rng(12); img = clear(); arms = 7
    for k in range(arms):
        ang = 2*math.pi*k/arms + rng.uniform(-.3, .3); x = y = 15.5; far = [7, 10, 13, 17, 21][stage - 1]
        for step in range(21):
            ang += rng.uniform(-.42, .42); x += math.cos(ang); y += math.sin(ang); fork = step > 3 and rng.random() < .2; turn = rng.choice([-1, 1])
            if step < far and (k % 2 == 0 or stage > 1) and 0 <= x < N and 0 <= y < N:
                img[int(y), int(x)] = (22, 18, 18, 255)
                if 3 < step < far - 9 and int(x) + 1 < N: img[int(y), int(x) + 1] = (40, 34, 33, 255)
                if fork:
                    for j in range(1, max(1, (far - step)//2) + 1):
                        a, b = int(x + j*math.cos(ang + turn)), int(y + j*math.sin(ang + turn))
                        if 0 <= a < N and 0 <= b < N: img[b, a] = (22, 18, 18, 255)
    return img
def farmland(wet):
    """Furrows across the block: a lit ridge, a shaded side and a dark trench, broken up by clods."""
    rng = np.random.default_rng(17); i = np.zeros((N, N), int); row = [3, 3, 2, 2, 1, 0, 0, 1]
    for y in range(N):
        for x in range(N): i[y, x] = row[(y + (1 if math.sin(x*2*math.pi/16) > .6 else 0)) % 8]
    for _ in range(26):
        x, y = int(rng.integers(N)), int(rng.integers(4))*8 + int(rng.integers(0, 4)); i[y % N, x] = 4 if y % 8 < 2 else 1; i[y % N, (x+1) % N] = 3; i[(y+1) % N, x] = 1
    return paint(i, R["mud" if wet else "tilled"])
def crop(kind, left):
    """A clump of stalks. left counts the steps to ripe: green shoots, taller, ears forming, golden."""
    rng = np.random.default_rng(3); img = clear(); g = R["shoot"]; p = R[kind] if left == 0 else R["shoot"] if left > 1 else [(a.astype(int)+b)//2 for a, b in zip(np.array(R["shoot"]), np.array(R[kind]))]
    tall = {3: 9, 2: 16, 1: 23, 0: 25 if kind == "wheat" else 23}[left]
    for n, x in enumerate((2, 6, 10, 14, 18, 22, 26, 29)):
        h = tall - int(rng.integers(0, 4)); lean = rng.uniform(-1.6, 1.6)
        for t in range(h): c = x + lean*(t/h)**2; dot(img, c, 31 - t, p[1 if n % 2 else 3]); dot(img, c + 1, 31 - t, p[0 if t < 3 else 1 if n % 2 else 2])
        if left > 0 or n % 3 == 0: blade(img, x, 31 - h//4, math.radians(60 if n % 2 else 120), max(4, h//3), g if left else p, 2)
        if left > 1: continue
        top = 31 - h; cx = x + lean
        if kind == "wheat":
            for t in range(8):
                for d in range(-1, 2):
                    if d == 0 or 0 < t < 7: dot(img, cx + d + .5, top + t, p[0] if d == 1 and t % 2 else p[4] if d < 0 else p[3] if d == 0 else p[2])
        else: # barley nods, with long whiskers
            side = 1 if lean > 0 else -1
            for t in range(8):
                for d in (0, 1): dot(img, cx + side*t*.45 + d, top + t*.8, p[4 if d == 0 and t % 2 == 0 else 2 if d else 3])
                if t % 2 == 0:
                    for q in range(1, 5): dot(img, cx + side*(t*.45 + q*.7), top + t*.8 + 2 + q, p[3 if q < 3 else 4])
    return img
def blob(img, cx, cy, rx, ry, p, ribs=0):
    """A rounded thing lit from the top left, with a dark rim."""
    for y in range(math.floor(cy - ry), math.ceil(cy + ry) + 1):
        for x in range(math.floor(cx - rx), math.ceil(cx + rx) + 1):
            u = (x - cx)/rx; v = (y - cy)/ry; e = u*u + v*v
            if e > 1: continue
            l = -(u + v*1.2); c = 0 if e > .8 and l < .7 else 4 if l > .85 else 3 if l > .2 else 2 if l > -.7 else 1
            if ribs and c > 0 and abs((u/max(.25, math.sqrt(1 - v*v)) * ribs/2) % 1 - .5) > .36: c = max(0, c - 1)
            dot(img, x, y, p[c])
def leaf(img, x, y, r, p, k):
    """A leaf of a climber: a rounded triangle with a light vein."""
    side = 1 if k % 2 else -1
    for dy in range(-r, r + 1):
        w = round(r*(1 - ((dy + 1)/(r + 1))**2)**.5) if abs(dy + 1) <= r + 1 else 0
        for dx in range(-w, w + 1): dot(img, x + dx, y + dy, p[0] if dy > 0 and abs(dx) >= w - (dy == r) else p[4] if dx + dy < -r else p[3] if dx*side < 0 else p[1] if dx*side > r*.5 else p[2])
def climber(kind, left):
    """Fills the card from below: a shoot, half way, full with flowers, full with fruit."""
    rng = np.random.default_rng({"beans": 5, "tomato": 8, "grapes": 13}[kind]); img = clear(); p = R[{"beans": "bean", "tomato": "vine", "grapes": "vineleaf"}[kind]]; top = {3: 20, 2: 10, 1: -2, 0: -2}[left]; size = 3 if kind == "grapes" else 2
    for x0, ph in ((7, 0), (16, 2), (25, 4)):
        for y in range(31, max(0, top + 2) - 1, -1): dot(img, x0 + 2.2*math.sin(y*.42 + ph), y, p[1]); dot(img, x0 + 1 + 2.2*math.sin(y*.42 + ph), y, p[0])
    k = 0
    for y in range(30, top, -5):
        for x in range(2 + (y//5 % 2)*3, 32, 7):
            k += 1; lx, ly = int(x + rng.integers(-1, 2)), int(y + rng.integers(-1, 2))
            if rng.random() < (.86 if left < 2 else .7): leaf(img, lx, ly, size + (k % 3 == 0), p, k)
    spots = [(6, 8), (18, 5), (27, 11), (11, 18), (22, 20), (5, 26), (28, 27)]
    if left == 1:
        c = {"beans": "#F2E8EC", "tomato": "#F3D94A", "grapes": "#C9D98A"}[kind]
        for x, y in spots: [dot(img, x + a, y + b, rgb(c)) for a, b in ((0, 0), (1, 0), (0, 1), (-1, 0), (0, -1))]; dot(img, x, y, rgb("#C98A2A"))
    if left == 0:
        fruit = clear()
        for n, (x, y) in enumerate(spots):
            if kind == "tomato":
                blob(fruit, x, y, 3.5, 3.5, R["tomato"]); [dot(fruit, x - 2 + q, y - 2 + t, R["tomato"][4]) for q in (0, 1) for t in (0, 1)]
            elif kind == "beans":
                for t in range(9): bx = x + round(1.4*math.sin(t*.4)); [dot(fruit, bx + q, y - 4 + t, R["ripe"][3 - q - (t == 8)]) for q in range(3)]
            elif n not in (1, 4):
                for a, b in ((-2, 0), (1, 0), (-1, 2), (2, 2), (-1, 4), (1, 4), (0, 6)): blob(fruit, x + a, y + b, 1.6, 1.6, R["grape"])
        m = fruit[..., 3] > 0; bed = m.copy()
        for d in ((0, 1), (0, -1), (1, 0), (-1, 0)): bed |= moved(m, *d)
        img[bed] = (*p[0], 255); img[m] = fruit[m]
        if kind == "tomato":
            for x, y in spots: dot(img, x, y - 4, p[3]); dot(img, x + 1, y - 4, p[2])
    return img
def cabbage(left):
    img = clear(); p = R["cabbage"]; o = R["cabbage_out"]
    if left == 3: leaf(img, 13, 27, 3, o, 0); leaf(img, 19, 28, 3, o, 1); return img
    r = {2: 7, 1: 9, 0: 10}[left]
    for d in (-1, 1): blob(img, 16 + d*r*.75, 31 - r*.55, r*.62, r*.6, o)
    if left == 2: blob(img, 16, 26, 5, 5, o); blob(img, 16, 25, 3, 3, p); return img
    blob(img, 16, 31 - r*.8, r*.82, r*.8, p); 
    for a in (-.5, 0, .5):
        for t in range(int(r*1.2)): dot(img, 16 + a*t*.8, 31 - t, p[4])
    for d in (-1, 1): blob(img, 16 + d*r*.8, 31 - r*.28, r*.42, r*.34, o)
    return img
def pumpkin(left):
    img = clear(); v = R["vine"]
    for x in range(3, 29): dot(img, x, 30 + round(math.sin(x*.6)), v[1])
    for k, x in enumerate(((13, 19) if left == 3 else (5, 11, 20, 27))): leaf(img, x, 27 - (k % 2)*2, 3, v, k)
    if left == 1: blob(img, 16, 26, 5, 4.6, R["cabbage_out"], 4)
    if left == 0:
        blob(img, 16, 23, 10.5, 8, R["pumpkin"], 5)
        for t in range(4): dot(img, 16 + t*.5, 15 - t, v[1]); dot(img, 17 + t*.5, 15 - t, v[3])
        leaf(img, 6, 28, 3, v, 0); leaf(img, 27, 28, 3, v, 1)
    return img
def trellis():
    """Two uprights and slats with a cord wound round each crossing. Joins up in every direction."""
    img = clear(); p = R["slat"]
    for y in (4, 15, 26):
        for x in range(N): dot(img, x, y, p[3 if (x*7 + y) % 5 else 4]); dot(img, x, y + 1, p[2]); dot(img, x, y + 2, p[0])
    for x in (3, 14, 25):
        for y in range(N): dot(img, x, y, p[4 if (y*5 + x) % 7 == 0 else 3]); dot(img, x + 1, y, p[2]); dot(img, x + 2, y, p[1]); dot(img, x + 3, y, p[0])
        for y in (4, 15, 26): [dot(img, x + a, y + b, p[4 if (a + b) % 2 else 1]) for a in range(4) for b in range(3) if abs(a - 1.5 - (b - 1)) < 1.6]
    return img
def produce(kind):
    img = clear(); v = R["vine"]
    if kind == "cabbage": blob(img, 16, 17, 11, 10.5, R["cabbage_out"]); blob(img, 16, 16, 8.5, 8, R["cabbage"]); [dot(img, 16 + a*t*.7, 23 - t, R["cabbage"][4]) for a in (-.6, 0, .6) for t in range(13)]
    elif kind == "pumpkin": blob(img, 16, 18, 13, 10, R["pumpkin"], 5); [dot(img, 16 + t*.5 + q, 9 - t, v[1 + q]) for t in range(5) for q in range(3)]
    elif kind == "tomato": blob(img, 16, 18, 10, 9, R["tomato"]); [dot(img, 16 + d*t, 9 + t*.5, v[3 if d < 0 else 1]) for d in (-1.2, -.5, .5, 1.2) for t in range(5)]; [dot(img, 16, 9 - t, v[2]) for t in range(4)]
    elif kind == "beans":
        for n, (x, y) in enumerate(((7, 20), (11, 24), (15, 27))):
            for t in range(18):
                w = 2.4 if 2 < t < 15 else 1; cx = x + t*.8; cy = y - t*.9 + 3*math.sin(t*.18)
                for q in np.arange(-w, w + .1, .5): dot(img, cx + q*.7, cy + q*.7, R["pod"][0 if abs(q) > w - .6 else 4 if q < -.5 else 3 if t % 4 < 2 else 2])
    else:
        for n, (x, y) in enumerate(((9, 12), (15, 11), (21, 12), (12, 16), (18, 16), (23, 16), (15, 20), (20, 20), (17, 24))): blob(img, x, y, 3.4, 3.4, R["grape"])
        [dot(img, 16 + q, 9 - t, R["slat"][1 + q]) for t in range(5) for q in range(2)]; leaf(img, 22, 6, 4, R["vineleaf"], 1)
    return img
def sheaf(kind):
    """Cut stalks tied in the middle, across the picture like the tools."""
    img = clear(); p = R[kind]
    for k, off in enumerate((-6, -3.5, -1, 1.5, 4, 6)):
        for t in range(26):
            f = (t - 9)/16; x = 5 + t*.82 + off*.7*f*abs(f)**.2*.9; y = 27 - t*.82 + off*.7*f*abs(f)**.2*.9; dot(img, x, y, p[1 + k % 3]); dot(img, x + 1, y, p[0 if k == 5 else 2])
            if t > 17: dot(img, x - 1, y, p[4]); dot(img, x, y - 1, p[3 + t % 2]); dot(img, x + 1, y + 1, p[1])
            if kind == "barley" and t > 21: dot(img, x + 3, y - 2, p[4])
    for d in range(-3, 4): dot(img, 12.5 + d*.8, 19.5 + d*.8, R["bark"][1]); dot(img, 13.3 + d*.8, 18.7 + d*.8, R["bark"][3])
    return img
def seeds(kind):
    img = clear(); p = R[kind]
    for x, y, a in ((9, 20, 0), (16, 25, 1), (23, 19, 0), (13, 11, 1), (21, 9, 0)):
        for dy in range(-5, 6):
            for dx in range(-5, 6):
                u = (dx + dy)*.7 if a else (dx - dy)*.7; v = (dx - dy)*.7 if a else (dx + dy)*.7; e = u*u/17 + v*v/7
                if e <= 1: dot(img, x + dx, y + dy, p[0] if e > .7 else p[1] if abs(v) < .5 else p[4] if dx + dy < 0 else p[2])
    return img
def bread():
    img = clear(); p = R["crust"]
    for y in range(N):
        for x in range(N):
            u = ((x - 15.5) - (y - 15.5))*.707; v = ((x - 15.5) + (y - 15.5))*.707; e = (u/14)**2 + (v/7)**2
            if e > 1: continue
            cut = min(abs(u - v*.5 - c) for c in (-7, 0, 7)); dot(img, x, y, p[0] if e > .84 else p[4] if cut < 1 and v < 3 else p[1] if v > 3 or 1 <= cut < 1.8 else p[3] if v < -2 else p[2])
    return img
def keep(a, path):
    """Writes only what looks different, so that another version of the PNG writer does not touch every file."""
    a = np.asarray(a); old = np.asarray(Image.open(path)) if path.exists() else None
    if old is None or old.shape != a.shape or (old != a).any(): Image.fromarray(a).save(path)
def build():
    d, s = dirt(), stone(); side, over = grass_side(d)
    t = {"grass_top": paint(grass_top(), R["grass"]), "grass_side_overlay": over, **field("dirt", 6), **field("stone", 14),
     "cobblestone": paint(cobble(), R["cobble"]), "sand": paint(sand(), R["sand"]), "log_side": paint(log_side(), R["bark"]), "log_end": log_end(),
     "leaves": leaves(), "planks": paint(planks(), R["plank"]),
     "coal_ore": ore(s, R["coal"], [(4,3,8,0),(17,1,6,2),(25,9,7,1),(12,13,8,3),(1,18,6,0),(20,21,8,2),(8,26,7,1)], [(14,8),(29,20)]),
     "iron_ore": vein("iron"),
     **turns("water", water), "bedrock": bedrock(), "tnt_side": tnt_side(), "tnt_top": tnt_end(True), "tnt_bottom": tnt_end(False),
     "snow": ramped(np.where(sand() == 2, 3, np.minimum(sand() + 1, 4)), "snow"), "snowy_grass_side": snowy_side(d), "sandstone_side": ramped(sandstone(True), "sandstone"), "sandstone_top": ramped(sandstone(False), "sandstone"),
     "marble": ramped(marble(s), "marble"), "basalt": ramped(columns(), "basalt"), **turns("lava", lava), "oil": oil(), "cactus_side": cactus(False), "cactus_top": cactus(True),
     "tall_grass": tuft(R["tuft"]), "dandelion": flower("dandelion", [(8, 14), (15, 8), (22, 12), (26, 19)]), "rose": flower("rose", [(7, 17), (13, 9), (20, 14), (26, 10)]),
     "indigo": flower("indigo", [(9, 11), (17, 6), (24, 13), (15, 17)]), "dead_bush": dead_bush(), "lily_pad": lily(), "vines": vines(),
     "redwood_side": ramped(log_side(), "redwood"), "redwood_end": log_end("redwood", "redwood_end"), "redwood_leaves": crown(redwood(), "redwood_leaf"), "pine_leaves": crown(pine(), "pine_leaf"),
     "slimy_grass_top": ramped(grass_top(), "slime_grass"), "slime_dirt": ramped(d, "slime_dirt"), "slimy_leaves": leaves("slime_leaf"), "congealed_slime": ramped(slime_block(), "slime"),
     "slimy_tuft": tuft(R["slime_leaf"]), "roof_tile": ramped(roof(), "roof"), "screen_wall": ramped(screen(), "screen"), "meteor": meteor(cobble()),
     "obsidian": obsidian(), "silverwood_side": ramped(log_side(), "silver"), "silverwood_end": log_end("silver", "silver_end"), "silverwood_leaves": crown(silver(), "silver_leaf"),
     "greatwood_side": ramped(log_side(), "great"), "greatwood_end": log_end("great", "great_end"), "greatwood_leaves": crown(great(), "great_leaf"), "shimmerleaf": shimmerleaf(),
     "shale": ramped(strata((2, 7, 15, 20, 28), 3), "shale"), "limestone": ramped(strata((4, 14, 19, 29), 8), "limestone"), "claystone": ramped(strata((1, 10, 16, 25), 5), "claystone"),
     "belt": ramped(belt(), "belt"), "funnel": funnel(), "spring_plate": spring(True), "spring_top": spring(False), "spring_rim": spring_rim(), "peg_drum": ramped(peg_drum(), "great"), "chime": planar("wheel"), "peg": peg_brass(), "chest_top": chest(False), "chest_side": chest(True),
     "casing": machine("gear", "stone"), "casing_hole": machine("gear", "stone", "stone"), "chain": chain(), "shaft": shaft(), "cog": planar("gear"), "wheel_wood": planar("wheel"), "motor": motor(), "crusher": crusher(), "crafter": crafter(), **{f"item_{n}_{k}": tool(k, n) for n in TIERS for k in ("pickaxe", "axe", "shovel", "sword", "hammer")}, **{f"item_{n}_hoe": tool("hoe", n) for n in ("wooden", "stone", "iron")}, "item_stick": stick(), "item_chisel": tool("chisel", "iron"), "gravel": paint(gravel(), [rgb(c) for c in "#4A423B #6B6158 #85796D #A09385 #BDB1A2".split()]), "item_coal": lump("coalitem", 5), "item_crushed_iron": lump("crushed", 9, 9), "item_iron_ingot": ingot("iron"), "item_iron_plate": plate(),
     "torch": torch(), "lantern": lantern(), "furnace_front": furnace(False), **turns("furnace_front_lit", lambda n: furnace(True, n)), "door": door(), "ladder": ladder(), "bed": bed(), "glass": glass(),
     "item_bucket": bucket(), "item_bucket_water": bucket("#234F86 #2C6199 #3873AC #6FA6D0"), "item_bucket_lava": bucket("#8E2A08 #D8560C #F79A24 #FFE07A"), "item_apple": apple(), "item_cooked_meat": cooked_meat(), **{f"item_iron_{k}": armour(k) for k in ("helmet", "chestplate", "leggings", "boots")},
     **{f"{k}_ore": vein(k) for k in ("copper", "tin", "diamond")},
     **{f"item_{k}_lump": lump(k, seed) for k, seed in (("copper", 9), ("tin", 5), ("bronze", 2), ("diamond", 30))}, **{f"item_{k}_ingot": ingot(k) for k in ("copper", "tin", "bronze")}, "item_diamond": diamond(), "cook_iron": cookware("#17181B #2B2D31 #3E4146 #5C6066 #A9AFB2"), "cook_copper": cookware("#3A1D10 #6A361C #94522B #BD7541 #E0A66E"), "cook_food": food(), "item_hearty_stew": bowl("#3F2210 #6E3F1C #94592A #6F942E"), "item_fried_greens": bowl("#3A4A18 #5E7424 #86963A #B0702C"), "item_golden_greens": bowl("#7A6A18 #B09A2A #DCC04A #FFE98A"), "item_pan": pan(), "item_pot": pot(), "item_baked_apple": baked(False), "item_golden_baked_apple": baked(True), "item_jam": bowl("#5E0F22 #9C1F38 #C9405A #F08A98"), "item_porridge": bowl("#A88B58 #D3B984 #E9D7AC #FBF3DA"), "item_soup": bowl("#6E3512 #A85A20 #CF8A3C #8FA33A"), "item_odd_broth": bowl("#3B2454 #5E3C82 #8560AE #B7D06A"), "item_spyglass": spyglass(), 
     **{f"hide_{n}_{i}": paint(f(), ramp(c)) for n, f, coats in COATS for i, c in enumerate(coats)}, "hide_pig_1": spots(pig(), "#7E3F3C #B26A62 #D48D82 #E6AA9E #F5CDC3", "#1E1614 #33272A #473A3C #5C4C4D #77645F"), "hide_shorn": ramped(shorn(), "shorn"), "hide_parts": hide_parts(), "motor_hole": machine("wheel", "brass", "brass"),
     "farmland": farmland(False), "farmland_wet": farmland(True), **{f"{k}_crop_{i}": crop(k, i) for k in ("wheat", "barley") for i in range(4)}, **{f"item_{k}": sheaf(k) for k in ("wheat", "barley")}, **{f"item_{k}_seeds": seeds(k) for k in ("wheat", "barley")}, "item_bread": bread(), "item_wool": wool(), "item_shears": shears(), "item_raft": raft(), "cloud": cloud(), "trellis": trellis(), **{f"crop_cabbage_{i}": cabbage(i) for i in range(4)}, **{f"crop_pumpkin_{i}": pumpkin(i) for i in range(4)}, **{f"crop_{k}_{i}": climber(k, i) for k in ("beans", "tomato", "grapes") for i in range(4)}, **{f"item_{k}": produce(k) for k in ("cabbage", "pumpkin", "beans", "tomato", "grapes")},
     "glove": cloth("glove", (6, 24)), "sleeve": cloth("linen", (3, 27)), **{f"cracks_{i}": cracks(i) for i in range(1, 6)},
     "air_crystal": crystals("air"), "fire_crystal": crystals("fire"), "water_crystal": crystals("aqua"), "earth_crystal": crystals("earth"),
     "amber_stone": ore(s, R["amber"], [(5,5,7,0),(19,9,8,2),(9,20,8,1),(24,23,6,3)], [(15,3),(28,17)]), **turns("rune", rune), **turns("hot_meteor", lambda n: hot_meteor(cobble(), n)), "star_trail": star_trail(), **{f"smoke_{k}": smoke(k) for k in range(4)}, "sun": lamp("#EE9A2E #F8C24A #FFE38A #FFF7D6", [], [(14, 26), (10, 18), (6, 10)]),
     "moon": lamp("#8E9BB8 #B9C4DA #DCE4F0 #7F8CAB #A3AFC9", [(11, 11, 5, 4), (10, 10, 3, 3), (21, 18, 6, 4), (22, 17, 4, 3), (12, 23, 3, 4), (23, 7, 2, 4)], [(14, 27), (12.5, 22)]), "blood": paint(np.array([1, 2, 3, 4])[water_index()], R["blood"])}
    side = ramped(d, "slime_dirt").copy(); m = over[..., 3] > 0; col = over[..., :3].copy()
    for a, b in zip(R["grass"] + R["dirt"], R["slime_grass"] + R["slime_dirt"]): col[(over[..., :3] == a).all(-1)] = b
    side[m] = col[m]; t["slimy_grass_side"] = side
    OUT.mkdir(parents=True, exist_ok=True); PRE.mkdir(parents=True, exist_ok=True)
    LOOSE.update(k for k, v in t.items() if v.shape[-1] == 4 and k not in ("leaves", "redwood_leaves", "pine_leaves", "slimy_leaves", "silverwood_leaves", "greatwood_leaves"))
    for k, v in t.items(): keep(v, OUT / f"{k}.png")
    return {k: Image.fromarray(v).convert("RGBA") for k, v in t.items()}

def joined(t, k): im = Image.new("RGBA", (2*N, 2*N)); [im.paste(t[f"{k}_{i}"], (i % 2*N, i//2*N)) for i in range(4)]; return im
FIELDS = ("dirt", "stone"); GLOWING = ("lava", "hot_meteor", "furnace_front_lit")
def lab(c):
    """CIE Lab, where equal steps look equal."""
    c = np.asarray(c, float)/255; c = np.where(c > .04045, ((c + .055)/1.055)**2.4, c/12.92)
    x = c @ np.array([[.4124, .3576, .1805], [.2126, .7152, .0722], [.0193, .1192, .9505]]).T / np.array([.9505, 1, 1.089]); f = np.where(x > .008856, np.cbrt(x), 7.787*x + 16/116)
    return np.stack([116*f[..., 1] - 16, 500*(f[..., 0] - f[..., 1]), 200*(f[..., 1] - f[..., 2])], -1)
def rules(t):
    """The rules of the style guide, 1.10, that numbers can judge. Yields picture and fault."""
    a = {k: np.asarray(v.convert("RGBA")).astype(int) for k, v in t.items()}; L = {k: lab(v[..., :3]) for k, v in a.items()}; on = {k: v[..., 3] > 0 for k, v in a.items()}
    def apart(p, q): # in colour and in lightness; a dot that only one of the two fills counts as far apart
        both, any_, d = on[p] & on[q], on[p] | on[q], L[p] - L[q]; return np.where(both, np.sqrt((d*d).sum(-1)), 60)[any_].mean(), np.where(both, abs(d[..., 0]), 50)[any_].mean()
    kin = [[f"item_{n}_{k}" for n in TIERS] for k in ("pickaxe", "axe", "shovel", "sword", "hammer")] + [[f"item_{k}_ingot" for k in ("iron", "tin", "copper", "bronze")]]
    for g in kin:
        for i, p in enumerate(g):
            for q in g[:i]:
                c, l = apart(p, q)
                if c < 18 or l < 8.5: yield p, f"too much like {q}: {c:.1f}, {l:.1f}"
            m = on[p]; e = m & ~(np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1)); dark = np.percentile(L[p][..., 0][e], 25)
            if dark > 36: yield p, f"outline too light: {dark:.0f}"
    ores = [k + "_ore" for k in ("iron", "tin", "copper", "diamond", "coal")]
    for i, p in enumerate(ores):
        for q in ores[:i]:
            if apart(p, q)[1] < 12: yield p, f"too much like {q} in grey"
    for k, v in a.items():
        o = on[k].copy(); c = v[..., 0]*65536 + v[..., 1]*256 + v[..., 2] + on[k]*2**25
        for d in range(9):
            if d != 4: o &= c != np.roll(c, (d//3 - 1, d % 3 - 1), (0, 1))
        lone, most = o.sum()/on[k].sum(), .05 if on[k].all() or k.endswith("leaves") else .1
        if lone > most: yield k, f"{lone:.0%} lone dots"
        if not (k in GROUND or k.endswith("leaves")): continue
        l = L[k][on[k]]; chroma = np.hypot(l[:, 1], l[:, 2]).mean()
        if chroma > 45: yield k, f"too gaudy: {chroma:.0f}"
        if not 10 < l[:, 0].mean() < 95: yield k, f"lightness {l[:, 0].mean():.0f}"
        if k.endswith("leaves"): continue
        y, x = np.mgrid[:N, :N]; mid = (np.minimum(x, y) > 3) & (np.maximum(x, y) < 28); tilt = L[k][..., 0][mid & (x + y < 31)].mean() - L[k][..., 0][mid & (x + y > 31)].mean()
        if abs(tilt) > 3 and k[:-2] not in FIELDS: yield k, f"one half lighter by {tilt:.1f}"
    for k in FIELDS:
        l = lab(np.asarray(joined(t, k))[..., :3])[..., 0]; l = l - l.mean(); again = max((l*np.roll(l, N, i)).mean()/l.var() for i in (0, 1))
        if again > .2: yield k + "_0", f"repeats: {again:.2f}"
    for k, v in R.items():
        step = np.diff(lab(np.array(v))[:, 0]).min()
        if step < 3.9: yield "ramp " + k, f"steps too small: {step:.1f}"
GROUND = ("grass_top", "slimy_grass_top", "slime_dirt", "cobblestone", "sand", "gravel", "snow", "sandstone_top", "marble", "basalt", "shale", "limestone", "claystone", "obsidian", "meteor", "log_end", "redwood_end", "silverwood_end", "greatwood_end", *(f"{k}_{i}" for k in FIELDS for i in range(4)))
def check(t):
    bad = 0; quarter = {f"{k}_{i}" for k in FIELDS for i in range(4)}
    for k, im in {**{k: v for k, v in t.items() if k not in quarter}, **{k: joined(t, k) for k in FIELDS}}.items():
        a = np.asarray(im).astype(float); lum = a[..., :3] @ [.299, .587, .114]; o = a[..., 3] > 0; errs = []
        n = len(set(map(tuple, np.asarray(im)[o])))
        if im.size != ((2*N, 2*N) if k in FIELDS else (N, N)): errs.append("size")
        if n > 12 and k != "hide_parts": errs.append(f"{n} colours")
        across, down = np.abs(np.diff(lum, axis=1)), np.abs(np.diff(lum, axis=0)); inner = max(2*across.mean() + 4, across.mean(0).max()), max(2*down.mean() + 4, down.mean(1).max()) # no seam is worse than the inside
        seam = np.abs(lum[:, 0]-lum[:, -1]).mean(), np.abs(lum[0]-lum[-1]).mean()
        quad = [lum[y:y+16, x:x+16][o[y:y+16, x:x+16]].mean()/2.55 for y in (0, 16) for x in (0, 16)] if k not in FIELDS else [np.asarray(t[f"{k}_{i}"]).astype(float)[..., :3].dot([.299, .587, .114]).mean()/2.55 for i in range(4)]; spread = (max(quad)-min(quad))/2
        if k not in LOOSE:
            if seam[0] > inner[0]: errs.append("left/right seam")
            if seam[1] > inner[1] and k != "planks": errs.append("top/bottom seam")
            if spread > 4 and re.sub(r"_f\d$", "", k) not in GLOWING: errs.append(f"uneven +/-{spread:.1f}")
        if not set(np.unique(a[..., 3])) <= {0, 255}: errs.append("soft alpha")
        gap = 1 - o.mean()
        if k.endswith("leaves") and not .15 <= gap <= .25: errs.append(f"gaps {gap:.0%}")
        bad += bool(errs); print(f"{k:12} colours {n:2}  quadrants +/-{spread:.1f}  gaps {gap:.0%}  {'; '.join(errs) or 'ok'}")
    for k, e in rules(t): bad += 1; print(f"{k:12} {e}")
    print("ALL OK" if not bad else f"{bad} need work")

def sheet(t):
    S, P = 192, 16; W = 4*(S+P)+P; rows = -(-len(t)//4); im = Image.new("RGB", (W, rows*(S+P+22)+P), "#20242B"); d = ImageDraw.Draw(im)
    for n, (k, v) in enumerate(t.items()):
        x, y = P + n % 4*(S+P), P + n//4*(S+P+22); big = v.resize((S, S), 0); im.paste(big, (x, y), big); d.text((x, y+S+4), k, fill="white", font_size=15)
    im.save(PRE / "closeup.png")
    im = Image.new("RGB", (4*272+16, rows*294+16), "#20242B"); d = ImageDraw.Draw(im)
    for n, (k, v) in enumerate(t.items()):
        x, y = 16 + n % 4*272, 16 + n//4*294
        for j in range(16):
            q = t[f"{k[:-2]}_{j % 2 + j//4 % 2*2}"] if k[:-2] in FIELDS else v
            im.paste(q.resize((64, 64), 0), (x + j % 4*64, y + j//4*64), q.resize((64, 64), 0))
        d.text((x, y+260), k + " 4x4", fill="white", font_size=15)
    im.save(PRE / "tiled.png")

def scene(t):
    """Isometric voxel diorama using only the test-set blocks."""
    G = 13; w = {}
    def h(x, z): return 5 + (x + z < 9) + (x + z < 5) - (x + z > 17) 
    for x in range(G):
        for z in range(G):
            H = h(x, z); beach = x + z > 17
            for y in range(H + 1):
                w[x, y, z] = ("sand" if beach else "grass") if y == H else ("sand" if beach else "dirt") if y >= H-1 else "stone"
    for p in ((12,1,3),(12,2,4),(12,1,4),(5,2,12),(4,2,12),(4,1,12),(12,3,1)): w[p] = "coal_ore"
    for p in ((12,2,8),(12,1,8),(9,1,12),(1,3,12),(2,3,12),(12,1,0)): w[p] = "iron_ore"
    def tree(x, z, ht):
        b = h(x, z)
        for dy in range(ht-2, ht+2):
            r = 2 if dy < ht else 1
            for i in range(-r, r+1):
                for j in range(-r, r+1):
                    if abs(i) == r and abs(j) == r and (dy == ht+1 or (i+j+dy) % 2): continue
                    if (x+i, z+j) in [(a, c) for a in range(G) for c in range(G)]: w.setdefault((x+i, b+1+dy, z+j), "leaves")
        for dy in range(ht): w[x, b+1+dy, z] = "log"
    tree(3, 3, 5); tree(8, 2, 4)
    for x in range(3, 6):
        for z in range(8, 11): w[x, h(x, z), z] = "cobblestone"
    for p in ((3,6,8),(4,6,8),(5,6,8),(3,6,9),(3,7,8)): w[p] = "cobblestone"
    for p in ((9,6,6),(10,6,6),(10,6,5),(10,7,5)): w[p] = "planks"
    w[7, 6, 8] = "log"
    for k in range(4): t[f"grass_{k}"] = Image.alpha_composite(t[f"dirt_{k}"], t["grass_side_overlay"])
    f = {"grass": ("grass_top", "grass"), "log": ("log_end", "log_side")}
    u = 32; W, H = G*u*2 + 80, G*u + 14*36 + 60; im = Image.new("RGBA", (W, H))
    px = im.load()
    for y in range(H):
        k = y/H; c = tuple(round(a + (b-a)*k) for a, b in zip(rgb("#74A8F1"), rgb("#B4CFF6")))
        for x in range(W): px[x, y] = (*c, 255)
    cache = {}
    def face(tex, kind, shade):
        if (tex, kind, shade) not in cache:
            s = t[tex].resize((128, 128), 0); a = np.asarray(s).astype(float).copy(); a[..., :3] *= shade; s = Image.fromarray(a.astype(np.uint8))
            k = 128/u; v = 36*2; 
            if kind == "top": size, m = (2*u, u), (k/2, k, -u*k/2, -k/2, k, u*k/2)
            elif kind == "left": size, m = (u, 36 + u//2), (k, 0, 0, -128/36*.5, 128/36, 0)
            else: size, m = (u, 36 + u//2), (k, 0, 0, 128/36*.5, 128/36, -128/36*u/2)
            q = s.transform((size[0]*2, size[1]*2), Image.AFFINE, (m[0]/2, m[1]/2, m[2], m[3]/2, m[4]/2, m[5]), 0)
            cache[tex, kind, shade] = q.resize(size, Image.BOX)
        return cache[tex, kind, shade]
    clear = lambda p, me: p not in w or (w[p] == "leaves" and me != "leaves")
    def ao(x, y, z):
        return .78 if any((x, y+j, z) in w for j in range(1, 9)) else 1
    for x, y, z in sorted(w, key=lambda p: (p[0]+p[2], p[1])):
        n = w[x, y, z]; tp, sd = f.get(n, (n, n)); cx = W//2 + (x - z)*u; cy = H - 60 - G*u + (x + z)*u//2 - y*36 + 30
        q = lambda c, r: f"{sd}_{c % 2 + r % 2*2}" if sd in ("grass", *FIELDS) else sd
        top = f"{tp}_{x % 2 + z % 2*2}" if tp in FIELDS else tp
        if clear((x, y+1, z), n): im.alpha_composite(face(top, "top", 1.0*ao(x, y, z)), (cx - u, cy - u//2)) if cy >= u//2 else None
        if clear((x, y, z+1), n): im.alpha_composite(face(q(x, -y), "left", .82), (cx - u, cy))
        if clear((x+1, y, z), n): im.alpha_composite(face(q(-z, -y), "right", .64), (cx, cy))
    im.convert("RGB").save(PRE / "landscape.png")
if __name__ == "__main__":
    t = build(); check(t); sheet(t); scene(t)
