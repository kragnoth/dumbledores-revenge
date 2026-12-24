#!/usr/bin/env python3
"""A sample of the cold steam and iron look, beside the present pictures. Changes nothing in the game.
Shapes of the land come from tools/draw_textures.py in other colours; what people built is drawn here. Usage: concept.py"""
import pathlib, sys
sys.dont_write_bytecode = True; HERE = pathlib.Path(__file__).resolve().parent; sys.path.insert(0, str(HERE.parent.parent / "tools"))
import numpy as np
from PIL import Image, ImageDraw
import draw_textures as T
from draw_textures import N, R, rgb, area, clear, paint, ramped
# Every ramp runs from a cool, bluish dark over a strong middle to a warm light.
PALETTE = {
 # the land: cool shade, colour that stays alive
 "grass": "#1B3428 #2B4D2A #44682C #5E8338 #93AE66", "leaf": "#142A26 #223F20 #33561F #4A6E2A #7C9A54", "dirt": "#2C2230 #4E3430 #74503A #966C4A #BC946A",
 "stone": "#454D62 #606B7E #7F8A98 #9AA5AE #C4CED0", "cobble": "#363D52 #566076 #76818F #95A0A9 #C2CCCE", "snow": "#6F93CC #A6C6EC #D2E5F6 #EAF4FB #FFFFFF", "ice": "#0F7080 #25A3AA #5FCBC8 #A6E8DE #F4FFFC",
 "water": "#0A4458 #0F6472 #178A8E #7CDCD0",
 "bark": "#241E2C #453634 #6B5240 #8E7254 #B39A76", "wood": "#5A3A38 #8E5E3E #BE8A52 #D6AA70 #EED09C", "coal": "#0E0F18 #1E222E #343C4E #90A6BC", "ironore": "#38182A #8A3C28 #CC7E4C #F6C898",
 # what people made
 "board": "#2A2024 #64402A #A06C30 #CA9240 #EFC676", "ship": "#1E1A2A #43303A #6E4638 #966549 #BF9068", "canvas": "#6A6680 #A39A98 #D3C4A4 #E9DFC4 #FBF6E6", "rope": "#4A3A40 #8E6E4A #C4A068 #E8CE98",
 "iron": "#141A28 #2C3A4E #4C6076 #7D94A6 #C2D3DA", "brass": "#3A2230 #7A4A22 #BC842C #E8B84E #FFEBA6", "copper": "#3E1A24 #84382A #C8623A #EC9660 #FFD0A0", "red paint": "#3A1624 #74242A #AE3A2E #D0583C #EE8E66", "teal paint": "#12303E #1E5260 #2F7A80 #56A39E #9AD0C2",
 "glow": "#6A1A10 #C2400E #F47A1C #FFB840 #FFEDB4", "frostbrick": "#1C2338 #324360 #4A6284 #6C88A6 #A6C0D0", "frost": "#9AB2CC #CDDFEB #F4FAFC", "soot": "#0C0D16 #1C1E2A", "leather": "#241820 #4C2C28 #744430 #986242 #BE8C62",
 "crust": "#44202A #7C421F #B4712E #DCA048 #F8DC9C"}
P = {k: [rgb(c) for c in v.split()] for k, v in PALETTE.items()}
for k, v in P.items(): R["cold_" + k] = v
I, B, C, G, F, SOOT = P["iron"], P["brass"], P["copper"], P["glow"], P["frost"], P["soot"]
yy, xx = np.mgrid[:N, :N]
WERE = {k: R[k] for k in ("stone", "dirt", "grass", "leaf", "bark", "wood", "crust", "steel", "wrought")}
def cold(f):
    """Calls a drawing of the game with the cold colours."""
    for k in WERE: R[k] = P.get(k, P["iron"])
    try: return f()
    finally: R.update(WERE)

# ---- parts of machines ----
def rivet(img, x, y, r=I): img[y:y+2, x:x+2] = r[3]; img[y, x] = r[4]; img[min(y+2, N-1), x:x+2] = r[0]; img[y+1, min(x+2, N-1)] = r[0]
def plate(img, x0, y0, x1, y1, r=I, v=2):
    """A sheet with a lit upper and left edge."""
    img[y0:y1, x0:x1] = r[v]; img[y1-1, x0:x1] = img[y0:y1, x1-1] = r[max(0, v-2)]; img[y0, x0:x1] = img[y0:y1, x0] = r[min(4, v+1)]
def disc(img, cx, cy, r, c): img[(xx - cx)**2 + (yy - cy)**2 < r*r] = c
def gauge(img, cx, cy, up):
    """A brass dial; the needle tells hot from cold."""
    disc(img, cx, cy, 4.6, B[0]); disc(img, cx, cy, 4, B[2]); img[((xx - cx)**2 + (yy - cy)**2 < 16) & (xx + yy < cx + cy - 1)] = B[4]; disc(img, cx, cy, 2.9, F[2])
    for t in range(3): img[round(cy - t*.8), round(cx + t*(.9 if up else -.9))] = G[1] if up else I[0]
def soot(img, m, by=.62): img[m] = (img[m]*by).astype(np.uint8)
def frame(v=1, w=4, r=I, inner=None):
    """A plate in a heavy frame, a rivet in every corner."""
    img = np.zeros((N, N, 3), np.uint8); q = inner or r; plate(img, 0, 0, N, N, r, 2); img[w:N-w, w:N-w] = q[v]; img[w, w:N-w] = img[w:N-w, w] = q[0]; img[N-w-1, w:N-w] = img[w:N-w, N-w-1] = q[min(4, v+1)]
    for x in (1, N-3):
        for y in (1, N-3): rivet(img, x, y, B)
    return img

# ---- the land ----
def rime(img, a, seed, n):
    """A few light ridges wear frost, in short runs."""
    img = img.copy(); rng = np.random.default_rng(seed); y, x = np.nonzero(a == 4)
    for k in rng.permutation(len(x))[:n]:
        for t in range(3):
            if a[(y[k]+t) % N, x[k]] >= 3: img[(y[k]+t) % N, x[k], :3] = F[1 if t else 0]
    return img
def coal(): return cold(lambda: T.ore(T.stone(), P["coal"], [(4,3,8,0),(17,1,6,2),(25,9,7,1),(12,13,8,3),(1,18,6,0),(20,21,8,2),(8,26,7,1)], [(14,8),(29,20)]))
def ironore():
    was = T.ORE["iron"]; T.ORE["iron"] = (PALETTE["ironore"], was[1])
    try: return cold(lambda: T.vein("iron"))
    finally: T.ORE["iron"] = was
def ice():
    """Large floes: a dark crack, a white broken edge, one painted sweep of light."""
    i, dx, dy, gap = T.cells(4, 11, 2); a = np.full((N, N), 2); a[abs(dx*.5 + dy + 1) < 2.2] = 3; a[(dx + dy > 9)] = 1; b = T.borders(i); a[T.moved(b, 1, 1) & ~b] = 4; a[b] = 0; return paint(a, P["ice"])
def water(n):
    a = T.water_index(); a[(a == 3) & ((yy//8 + n) % 4 == 3)] = 2; return paint(a, P["water"])

# ---- wood, rope and cloth ----
def planks():
    img = paint(T.planks(), P["board"]).copy()
    for x, y in ((21, 3), (28, 3), (7, 25), (14, 25)): img[y:y+2, x:x+2] = I[1]; img[y, x] = I[4]
    return img
def ship():
    """Narrow strakes, tarred between them, held by square iron nails."""
    s = P["ship"]; a = np.full((N, N), 2); 
    for k in range(4): y = k*8; a[y] = 3; a[y+6] = 1; a[y+7] = 0; a[y+3, [(x + 11*k) % N for x in range(3, 14)]] = 1; a[y+2, [(x + 11*k) % N for x in range(17, 27)]] = 3
    img = paint(a, s).copy(); img[[1, 2, 3, 4, 5, 6], 20] = img[[17, 18, 19, 20, 21, 22], 6] = s[0]
    for k in range(4):
        for x in ((16, 23), (4, 27), (2, 9), (13, 29))[k]: y = k*8 + 2; img[y:y+3, x:x+3] = I[1]; img[y, x:x+2] = img[y+1, x] = I[3]; img[y+2, x:x+3] = I[0]
    return img
def canvas():
    """Sailcloth: slack folds, one seam with rope stitches."""
    c = P["canvas"]; f = np.sin(2*np.pi*(xx*2 + yy)/32 + .8*np.sin(2*np.pi*yy/32)); a = np.where(f > .55, 3, np.where(f < -.7, 1, 2)); img = paint(a, c).copy(); img[23] = c[1]; img[24] = c[4]
    for x in range(1, N, 8): img[21:27, x:x+2] = P["rope"][2]; img[21:27, x+2] = P["rope"][0]; img[21, x:x+2] = P["rope"][3]
    return img
def barrel(end):
    b, img = P["board"], np.zeros((N, N, 3), np.uint8)
    if end:
        img[:] = b[1]; d = np.hypot(xx - 15.5, yy - 15.5); img[:] = SOOT[1]; img[d < 16] = I[1]; img[(d < 16) & (xx + yy < 29)] = I[3]; img[d < 13.5] = b[0]; m = d < 12.5; img[m] = np.array(b)[np.where(xx % 6 == 1, 0, np.where(xx % 6 == 2, 3, 2))][m]; img[14:18, 14:18] = b[0]; img[15:17, 15:17] = b[1]; return img
    for x in range(N): img[:, x] = b[(0, 3, 3, 2, 2, 2, 2, 1)[x % 8]]
    img[0] = b[4]; img[1] = b[1]; img[31] = b[0]
    for y in (5, 22): img[y:y+5] = I[2]; img[y] = I[3]; img[y+4] = I[0]; [rivet(img, x, y+1) for x in (3, 19)]
    return img
def brick():
    """Frost nation: long blue bricks, and one in eight carries the white hook."""
    b = P["frostbrick"]; img = np.zeros((N, N, 3), np.uint8); img[:] = b[0]; tone = (2, 1, 2, 3, 2, 2, 1, 2); k = 0
    for row in range(4):
        for col in range(2):
            x0 = col*16 + (8 if row % 2 else 0); v = tone[k]; k += 1
            for y in range(7):
                for x in range(15): img[row*8 + y, (x0 + x) % N] = b[v+1] if y == 0 or x == 0 else b[v-1] if y == 6 or x == 14 else b[v]
    for y, r in enumerate(("...11", "....1", "1...1", "1...1", ".111.")):
        for x, c in enumerate(r):
            if c == "1": img[9 + y, 12 + x] = b[4]; img[10 + y, 13 + x] = np.where((img[10 + y, 13 + x] == b[4]).all(), b[4], b[1])
    return img
def chest(side):
    img = paint(T.planks(), P["board"]).copy(); W = 4
    for a, b in ((0, W), (N-W, N)): plate(img, a, 0, b, N); plate(img, 0, a, N, b)
    if side:
        plate(img, 4, 11, 28, 14, I, 1); img[11, 4:28] = I[0]
        for x in (6, 23): plate(img, x, 4, x+3, 28); rivet(img, x, 6); rivet(img, x, 22)
        plate(img, 12, 8, 20, 18, B, 2); img[7, 12:20] = img[18, 12:20] = B[0]; img[11:13, 15:17] = SOOT[0]; img[13:16, 15] = SOOT[0]; img[8, 13:16] = B[4]
    else:
        for x in (7, 22): plate(img, x, 4, x+3, 28); [rivet(img, x, y) for y in (7, 15, 22)]
    for x in (1, 28):
        for y in (1, 28): rivet(img, x, y, B)
    return img

# ---- fire ----
def fire(img, m, foot, n, tall):
    for y, x in zip(*np.nonzero(m)): h = tall*(1 + .3*np.sin(x*.9 + n*np.pi/2) + .2*np.sin(x*2.1 - n*np.pi/2)); up = foot - y; img[y, x] = G[4] if up < h*.35 else G[3] if up < h*.75 else G[2] if up < h*1.15 else G[1] if up < h*1.5 else G[0]
def furnace(lit, n=0):
    """A boiler front: a wide fire door with bars, a dial, a copper pipe with brass collars."""
    img = frame(1, 3); arch = area((10, 16), (21, 16), (25, 20), (25, 28), (6, 28), (6, 20)); rim = arch.copy()
    for _ in range(2): rim |= T.moved(rim, 1, 0) | T.moved(rim, -1, 0) | T.moved(rim, 0, 1) | T.moved(rim, 0, -1)
    rim[30:] = False; img[rim] = I[2]; img[rim & ~T.moved(rim, 1, 1)] = I[4]; img[rim & ~T.moved(rim, -1, -1)] = I[0]
    img[4:8, 17:29] = C[2]; img[4, 17:29] = C[4]; img[7, 17:26] = C[0]; img[5:13, 25:29] = C[2]; img[8:13, 25] = C[4]; img[5:13, 28] = C[0]; img[4:8, 19:21] = B[3]; img[7, 19:21] = B[0]; img[11:13, 24:30] = B[3]; img[13, 24:30] = B[0]
    gauge(img, 10, 9, lit); img[arch] = SOOT[0]
    if lit: fire(img, arch, 28, n, 7); glow = rim & ~arch & (yy > 17) & (yy < 29); img[glow & (T.moved(arch, 1, 0) | T.moved(arch, -1, 0))] = G[1]; img[29, 7:25] = G[2]
    else: img[26:28, 9:22] = P["coal"][2]; img[26, 11:20:3] = P["coal"][3]; img[28, 6:26] = SOOT[1]
    for x in (11, 15, 19): img[17:29, x+0] = I[2]; img[17:29, x+1] = I[0]
    img[22, 6:26] = I[1]; return img
def stove():
    """A house stove in red enamel: small window, brass rail, a kettle's ring on top. Friendlier than the furnace."""
    r = P["red paint"]; img = np.zeros((N, N, 3), np.uint8); plate(img, 0, 0, N, N, r, 2); plate(img, 0, 0, N, 5, I, 2); img[5] = I[0]; plate(img, 0, 27, N, N, I, 1); img[26] = r[0]; img[28:, 6:26] = SOOT[0]
    img[7:9, 3:29] = B[3]; img[7, 3:29] = B[4]; img[9, 3:29] = r[0]
    for x in (4, 26): img[7:11, x:x+2] = B[1]
    plate(img, 6, 12, 26, 25, r, 3); img[11, 6:26] = img[25, 6:26] = r[0]; img[12:25, 5] = img[12:25, 26] = r[0]
    w = area((10, 14), (21, 14), (23, 16), (23, 22), (8, 22), (8, 16)); q = w | T.moved(w, 1, 0) | T.moved(w, -1, 0) | T.moved(w, 0, 1) | T.moved(w, 0, -1); img[q] = B[2]; img[q & ~T.moved(q, 1, 1)] = B[4]; fire(img, w, 22, 1, 5); img[14:23, 15] = I[0]; img[18, 8:24] = I[0]; return img

# ---- machines ----
def press():
    """Teal posts, a brass ram with its dial, and hot metal on the block."""
    t = P["teal paint"]; img = frame(0, 3); img[3:29, 3:29] = SOOT[1]
    for x in (4, 23): plate(img, x, 3, x+5, 29, t); img[3:29, x+1] = t[3]
    plate(img, 3, 3, 29, 10, t); plate(img, 13, 10, 19, 15, B, 2); img[10:15, 14] = B[4]; img[11, 13:19] = img[13, 13:19] = B[1]
    plate(img, 9, 15, 23, 19); img[19, 9:23] = I[0]; plate(img, 9, 24, 23, 29); img[24, 9:22] = I[4]; img[22:24, 11:21] = G[2]; img[22, 12:20] = G[4]; gauge(img, 15.5, 6.5, True); return img
def crusher():
    """Two toothed rollers with brass bearings, broken stone below."""
    old = R["frame"], R["brass"]; R["frame"], R["brass"] = I, B
    try: img = T.crusher().copy()
    finally: R["frame"], R["brass"] = old
    for x in (1, 28):
        for y in (1, 28): rivet(img, x, y, B)
    for x in (9, 21):
        for y in (2, 28): img[y:y+2, x-2:x+3] = B[3 if y == 2 else 1]
    for x, w in ((6, 4), (11, 3), (15, 5), (21, 4)): img[25:27, x:x+w] = P["stone"][2]; img[25, x:x+w-1] = P["stone"][4]
    return img
def casing(hole):
    """Two sheets of painted iron that overlap, riveted along the seam."""
    t = P["teal paint"]; img = frame(2, 4, I, t)
    if hole:
        d = np.hypot(xx - 15.5, yy - 15.5); img[d < 11.5] = B[0]; img[d < 10.8] = B[2]; img[(d < 10.8) & (xx + yy < 28)] = B[3]; img[(d < 10.8) & (xx + yy > 38)] = B[1]; img[d < 8.3] = B[0]; img[d < 7.6] = SOOT[0]
        for x, y in ((8, 8), (22, 8), (8, 22), (22, 22)): img[y:y+2, x:x+2] = B[4]; img[y+1, x+1] = B[0]
        return img
    img[17, 5:27] = t[0]; img[18, 5:27] = t[4]; img[5, 5:27] = t[3]
    for x in (6, 12, 18, 24): rivet(img, x, 13)
    for x, y, w in ((6, 26, 7), (20, 25, 6)): img[y-1:y+1, x:x+w] = I[2]; img[y-1, x:x+w] = I[3]   # paint worn off to the iron
    return img
def cogmetal():
    """What cogs are cut from: brass with turning marks and a little green."""
    a = np.full((N, N), 2)
    for y, v in ((0, 3), (1, 3), (7, 1), (8, 3), (15, 1), (16, 3), (23, 1), (24, 3), (31, 1)): a[y] = v
    img = paint(a, B).copy()
    for x, y in ((8, 13), (24, 21), (15, 5)): img[y:y+2, x:x+4] = P["teal paint"][3]
    return img
def shaft():
    """Turned iron: one bright line, and brass collars."""
    v = np.tile(np.array([1, 2, 3, 4, 3, 2, 2, 1, 0, 1, 2, 3, 3, 2, 1, 0]*2), (N, 1)); img = paint(v, I).copy()
    for y in (5, 21): img[y:y+4] = paint(v[y:y+4], B); img[y+4] = I[0]
    return img
def lantern():
    was = R["steel"]; R["steel"] = B
    try: img = T.lantern().copy()
    finally: R["steel"] = was
    m = img[..., 3] > 0; cage = (yy == 19) & (xx > 6) & (xx < 25) & m; img[cage, :3] = B[1]; img[27:31, 8:24, :3][m[27:31, 8:24]] = P["red paint"][2]; img[27, 8:24, :3] = P["red paint"][4]; return img
def door():
    """Boards behind iron sheets, a round window with light in it, a brass wheel."""
    img = T.door().copy(); m = img[..., 3] > 0
    for a, b in zip(R["plank"], P["board"]): img[(img[..., :3] == a).all(-1) & m, :3] = b
    q = img[..., :3].copy()
    for y0, y1 in ((0, 13), (24, 32)): plate(q, 8, y0, 24, y1)
    for x in (9, 21):
        for y in (1, 10, 25, 28): rivet(q, x, y)
    disc(q, 15.5, 6, 5, B[0]); disc(q, 15.5, 6, 4.4, B[3]); q[((xx-15.5)**2 + (yy-6)**2 < 19) & (xx + yy > 23)] = B[1]; disc(q, 15.5, 6, 3, G[2]); q[4:6, 14:16] = G[4]
    disc(q, 19.5, 18, 3.4, B[0]); disc(q, 19.5, 18, 2.8, B[3]); q[17:20, 19:21] = P["board"][0]
    q[:, 8] = q[0, 8:24] = I[0]; q[:, 23] = q[31, 8:24] = I[0]; img[m, :3] = q[m]; return img
def tool(kind):
    was = T.TIERS["iron"]; T.TIERS["iron"] = ("wrought", "cold_leather")
    try: img = cold(lambda: T.tool(kind, "iron")).copy()
    finally: T.TIERS["iron"] = was
    s = ((xx - 15.5) - (yy - 15.5))/2**.5; t = ((xx - 15.5) + (yy - 15.5))/2**.5; m = img[..., 3] > 0; j = m & (abs(t) < 2.6) & (abs(s - (6 if kind == "pickaxe" else 3.4)) < 1.7)
    img[j, :3] = np.array(B)[np.where(t < -.8, 4, np.where(t < 1, 2, 0))][j]; q = m & (s < -8) & (np.floor(s*.71) % 2 == 0); img[q, :3] = P["rope"][2]; img[q & (t > .6), :3] = P["rope"][1]   # rope round the grip
    if kind == "hammer": q = m & (abs(t - 4) < 1.2) & (abs(s - 9.5) < 4.2) | m & (abs(t + 4) < 1.2) & (abs(s - 9.5) < 4.2); img[q, :3] = np.array(B)[np.where(t < 0, 3, 1)][q]
    return img

def build():
    a, bark = T.grass_top(), T.log_side(); crown = cold(T.leaves).copy()
    d = {"grass_top": paint(a, P["grass"]), "grass_side_overlay": cold(lambda: T.grass_side(T.dirt())[1]), **cold(lambda: {**T.field("dirt", 6), **T.field("stone", 14)}),
        "cobblestone": paint(T.cobble(), P["cobble"]), "snow": ramped(np.where(T.sand() == 2, 3, np.minimum(T.sand() + 1, 4)), "cold_snow"), "ice": ice(), **T.turns("water", water), "coal_ore": coal(), "iron_ore": ironore(),
        "planks": planks(), "ship_planks": ship(), "log_side": rime(paint(bark, P["bark"]), bark, 5, 7), "log_end": cold(T.log_end), "leaves": crown, "canvas": canvas(), "barrel_side": barrel(False), "barrel_end": barrel(True), "nation_brick": brick(),
        "chest_top": chest(False), "chest_side": chest(True), "furnace_front": furnace(False), "furnace_front_lit": furnace(True), **{f"furnace_front_lit_f{n}": furnace(True, n) for n in (1, 2, 3)}, "stove": stove(),
        "press": press(), "crusher": crusher(), "casing": casing(False), "casing_hole": casing(True), "cog": cogmetal(), "shaft": shaft(), "lantern": lantern(), "door": door(),
        "item_iron_pickaxe": tool("pickaxe"), "item_iron_hammer": tool("hammer"), "item_iron_ingot": cold(lambda: T.ingot("iron")), "item_bread": cold(T.bread)}
    (HERE / "textures").mkdir(exist_ok=True)
    for k, v in d.items(): T.keep(np.asarray(v), HERE / "textures" / f"{k}.png")
    return d

# ---- the sheet: present on the left, new on the right ----
PAIRS = [("grass, top", "grass_top"), ("grass, side", "side"), ("dirt", "dirt"), ("stone", "stone"), ("cobblestone", "cobblestone"), ("snow", "snow"), ("coal ore", "coal_ore"), ("iron ore", "iron_ore"), ("log, side", "log_side"), ("log, end", "log_end"), ("leaves", "leaves"), ("planks", "planks"),
 ("chest", "chest_side"), ("furnace, cold", "furnace_front"), ("furnace, lit", "furnace_front_lit"), ("press (now a plain hole)", "press"), ("crusher", "crusher"), ("casing", "casing"), ("casing, shaft hole", "casing_hole"), ("cog (its metal)", "cog"), ("shaft", "shaft"), ("lantern", "lantern"), ("door", "door"),
 ("iron pickaxe", "item_iron_pickaxe"), ("iron hammer", "item_iron_hammer"), ("iron ingot", "item_iron_ingot"), ("bread", "item_bread"), ("water", "water"), ("ice (new)", "ice"), ("ship's planks (new)", "ship_planks"), ("canvas (new)", "canvas"), ("barrel (new)", "barrel_side"), ("barrel, end (new)", "barrel_end"), ("stove (new)", "stove"), ("Frost nation's brick (new)", "nation_brick")]
def sheet():
    def get(folder, k):
        im = lambda n: Image.open(folder / f"{n}.png").convert("RGBA") if (folder / f"{n}.png").exists() else None
        if k in ("stone", "dirt"): w = Image.new("RGBA", (64, 64)); [w.paste(im(f"{k}_{i}"), (i % 2*32, i//2*32)) for i in range(4)]; return w
        if k == "side": return Image.alpha_composite(im("dirt_0"), im("grass_side_overlay"))
        return im("casing_hole") if k == "press" and folder == T.OUT else im(k)
    cols, big = 4, 128; W, H = 2*big + 34, big + 30; rows = -(-len(PAIRS)//cols); top = 40; half = -(-len(P)//2)
    out = Image.new("RGB", (cols*W + 14, top + rows*H + 20 + half*30), "#8E98B8"); d = ImageDraw.Draw(out); d.text((14, 10), "A first concept: left as it is now, right as it could be", fill="#0B0D10", font_size=18)
    for n, (name, k) in enumerate(PAIRS):
        x, y = 14 + n % cols*W, top + n//cols*H; d.text((x, y), name, fill="#0B0D10", font_size=13)
        for j, im in enumerate((get(T.OUT, k), get(HERE / "textures", k))):
            if im: im = im.resize((big, big), 0); out.paste(im, (x + j*(big + 6), y + 18), im)
    y = top + rows*H + 10
    for n, (k, v) in enumerate(P.items()):
        x, q = 14 + n//half*(cols*W//2), y + n % half*30; d.text((x, q + 5), k, fill="#0B0D10", font_size=14)
        for j, c in enumerate(v): d.rectangle((x + 90 + j*88, q, x + 174 + j*88, q + 25), fill=c); d.text((x + 100 + j*88, q + 5), "#%02X%02X%02X" % c, fill="#FFFFFF" if sum(c) < 380 else "#0B0D10", font_size=13)
    out.save(HERE / "sheet.png")
if __name__ == "__main__": build(); sheet()
