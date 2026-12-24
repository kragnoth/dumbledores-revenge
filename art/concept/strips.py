#!/usr/bin/env python3
"""Shared surfaces for things that have real shape: quiet, no painted frames, rivets or shadows. Usage: strips.py
Two dots are a sixteenth of a block. In a strip u runs along and repeats, v picks the band."""
import concept as K
from concept import N, P, T, HERE, np, paint, rgb, xx, yy, disc
from PIL import Image, ImageDraw
I, B, C, G, F = K.I, K.B, K.C, K.G, K.F
def surface(r, seed, base=2, up=3, down=1, marks=5, long=(7, 13), flat=(2, 3)):
    """One colour with a few broad painted strokes, lighter and darker by one step."""
    a = np.full((N, N), base); rng = np.random.default_rng(seed)
    for k in range(marks):
        x, y, w, h = rng.integers(N), rng.integers(N), rng.integers(*long), rng.integers(*flat); v = up if k % 2 else down
        for t in range(h): a[(y+t) % N, [(x + q + 2*t) % N for q in range(w)]] = v
    return paint(a, r)
def mixed(r, k): return [tuple(int(a + (b - a)*k) for a, b in zip(r[2], c)) for c in r]   # a calmer ramp around its middle
def band(img, y, h, r, seed, base=2, lines=()):
    """Fills a band; its marks run lengthwise and meet at the seam."""
    a = np.full((h, N), base); rng = np.random.default_rng(seed)
    for k in range(max(2, h//2)): x, w = rng.integers(N), rng.integers(5, 12); a[rng.integers(h), [(x + q) % N for q in range(w)]] = base + (1 if k % 2 else -1)
    for l, v in lines: a[l] = v
    img[y:y+h] = paint(np.clip(a, 0, 4), r)
def metal():
    img = np.zeros((N, N, 3), np.uint8); band(img, 0, 8, mixed(I, .7), 3, 3); band(img, 8, 8, mixed(B, .8), 4); band(img, 16, 8, mixed(C, .7), 5); band(img, 24, 4, mixed(P["teal paint"], .8), 6, 3); band(img, 28, 4, I, 7, 1); return img
def soft():
    img = np.zeros((N, N, 3), np.uint8); band(img, 0, 8, P["board"], 8); band(img, 8, 8, P["ship"], 9, 1); band(img, 16, 8, mixed(P["red paint"], .7), 10)
    r = P["rope"]; img[24:28] = paint(np.where((xx + yy) % 4 == 0, 0, np.where((xx + yy) % 4 == 1, 1, np.where((xx + yy) % 4 == 2, 3, 2)))[24:28], r); band(img, 28, 4, P["leather"], 11); return img
def gauge(hot):
    """The dial alone, a face with one fat needle; its brass rim is a shape. Cold it points left, hot right into the red."""
    f = np.zeros((16, 16, 3), np.uint8); f[:] = F[2]; y, x = np.mgrid[:16, :16]; dx, dy = x - 7.5, y - 7.5; d = np.hypot(dx, dy); g = np.degrees(np.arctan2(-dy, dx))
    f[(d > 5) & (g > -35) & (g < 50)] = P["red paint"][2]
    for a in (90, 135, 180): q = np.radians(a); f[(abs(dx - 6*np.cos(q)) < 1) & (abs(dy + 6*np.sin(q)) < 1)] = I[1]
    q = np.radians(25 if hot else 155); t = dx*np.cos(q) - dy*np.sin(q); f[(t > -3.4) & (t < 6) & (abs(dx*np.sin(q) + dy*np.cos(q)) < 1)] = I[0]; f[d < 1.6] = B[2]; f[d > 7.9] = B[1]; return f
def odds():
    img = np.zeros((N, N, 3), np.uint8); img[:16, :16] = gauge(False); img[:16, 16:] = gauge(True)
    b = P["frostbrick"]; img[16:, :16] = b[2]
    for y, r in enumerate(("....##", "....##", "....##", "....##", "##..##", "##..##", "######", ".####.")):
        for x, c in enumerate(r):
            if c == "#": img[20 + y, 5 + x] = b[4]
    y, x = np.mgrid[:16, :16]; d = np.hypot(x - 7.5, y - 9); img[16:, 16:] = np.array(G)[np.where(d < 3.4, 4, np.where(d < 6.6, 3, np.where(d < 9.5, 2, 1)))]; return img
def hearth(n):
    c = P["coal"]; img = np.zeros((N, N, 3), np.uint8); i, dx, dy, gap = T.cells(26, 4, 2); lean = dx + dy; a = np.where(lean < -1.2, 2, 1); a[T.borders(i)] = 0; coal = paint(a, c); coal[(a == 2) & (i % 5 == 0)] = c[3]
    img[:8] = coal[:8]; ember = np.where(gap < 1.1, 3, np.where(lean < -1, 1, 0)); k = (i + n) % 4; ember = np.where((ember == 3) & (k == 0), 4, np.where((ember == 3) & (k == 2), 2, ember)); img[8:16] = paint(ember, G)[8:16]
    for x in range(N): # tongues of fire that close at the seam
        h = 7.5 + 3*np.sin(2*np.pi*(x*3/32 + n/4)) + 1.6*np.sin(2*np.pi*(x*5/32 - n/4))
        for t in range(16): img[31 - t, x] = G[4] if t < h*.4 else G[3] if t < h*.8 else G[2] if t < h*1.15 else G[1] if t < h*1.45 else G[0] if t < h*1.65 else K.SOOT[0]
    return img
def canvas():
    """Sailcloth alone; seam, rope and folds that hang are shapes."""
    f = np.sin(2*np.pi*(xx + .6*np.sin(2*np.pi*yy/32))/16); return paint(np.where(f > .5, 3, np.where(f < -.8, 1, 2)), P["canvas"])
def brick(sign=False):
    r = [tuple(min(255, int(v*1.16 + 6)) for v in c) for c in P["frostbrick"]]; b = np.zeros((N, N), int); tone = (2, 1, 2, 3, 2, 2, 1, 2)
    for k in range(8):
        row, x0 = k//2, k % 2*16 + (8 if k//2 % 2 else 0); v = tone[k]
        for y in range(7):
            for x in range(15): b[row*8 + y, (x0 + x) % N] = v + 1 if y == 0 or x == 0 else v - 1 if y == 6 or x == 14 else v
    return paint(np.clip(b, 0, 4), r)
def ingot():
    was = P["iron"]; P["iron"] = [rgb(c) for c in "#141A28 #3C4C62 #7389A0 #A9BECB #EAF4F6".split()]
    try: return K.cold(lambda: T.ingot("iron"))
    finally: P["iron"] = was
def crusher():
    """Until its rollers are shapes: brass at the bearings only."""
    img = K.crusher()
    for x in (1, 28):
        for y in (1, 28): K.rivet(img, x, y, I)
    img[28:30, 7:25] = I[2]; return img
def shaft(): return surface(mixed(I, .8), 31, 3, 4, 2, 6, (9, 16), (1, 3)).transpose(1, 0, 2)
def build():
    d = {"iron_plate": surface(mixed(I, .55), 21), "casing": surface(mixed(P["teal paint"], .55), 22), "strips_metal": metal(), "strips_soft": soft(), "odds": odds(), **T.turns("hearth", hearth),
        "canvas": canvas(), "ice": K.ice(), "ship_planks": K.ship(), "nation_brick": brick(), "shaft": shaft(), "crusher": crusher(), "item_iron_ingot": ingot()}
    (HERE / "strips").mkdir(exist_ok=True)
    for k, v in d.items(): T.keep(np.asarray(v), HERE / "strips" / f"{k}.png")
    return d
LABELS = {"strips_metal": ((0, "iron edge"), (8, "brass"), (16, "copper"), (24, "teal edge"), (28, "black iron")), "strips_soft": ((0, "barrel stave"), (8, "dark beam"), (16, "red enamel"), (24, "rope"), (28, "leather")),
    "odds": ((0, "gauge: cold, hot"), (16, "sign, window glass")), "hearth": ((0, "coal"), (8, "embers"), (16, "flames"))}
def sheet(d):
    S = 6; W, H = 32*S + 110, 32*S + 34; names = [k for k in d if "_f" not in k]; out = Image.new("RGB", (4*W + 14, -(-len(names)//4)*H + 14), "#8E98B8"); g = ImageDraw.Draw(out)
    for n, k in enumerate(names):
        x, y = 14 + n % 4*W, 8 + n//4*H; g.text((x, y), k, fill="#0B0D10", font_size=15); im = Image.fromarray(np.asarray(d[k])).convert("RGBA").resize((32*S, 32*S), 0); out.paste(im, (x, y + 20), im)
        for at, s in LABELS.get(k, ()): g.text((x + 32*S + 4, y + 21 + at*S), s.replace(", window", ",\nwindow").replace(": ", ":\n"), fill="#0B0D10", font_size=13)
        if k not in LABELS and im.getextrema()[3][0] == 255:
            t = im.resize((32, 32), 0)
            for i in range(9): out.paste(t, (x + 32*S + 5 + i % 3*32, y + 20 + i//3*32))
    out.save(HERE / "strips.png")
if __name__ == "__main__": d = build(); sheet(d)
