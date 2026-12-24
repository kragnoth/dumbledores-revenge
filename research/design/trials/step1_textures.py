#!/usr/bin/env python3
"""The blocks of step 1 (research/design/BLOCKS_AND_ITEMS.md), 32x32, drawn with the helpers of tools/draw_textures.py.
To take over: move the ramps into R, the functions beside the others, and add **step1() to the table in build().
No outside image is read."""
from draw_textures import *
R.update({k: [rgb(c) for c in v.split()] for k, v in {
 "ashlar": "#7C6C4C #A89876 #C6B697 #D8CAAC #EADFC6", "cobblebrick": "#443E3E #6A6261 #868080 #A09997 #BCB4B0", "fenbrick": "#3B221A #60392A #7C4C38 #925F48 #AC7A5E",
 "dunebrick": "#8E6426 #C09A52 #D9BC7C #E8D29C #F6E8C2", "frostbrick": "#363C44 #59626B #7A848C #959FA5 #B8C1C5", "shingle": "#2B130E #4C231A #71392A #8D4C36 #AA654A",
 "vinebrick": "#2F382C #53604A #70805F #8A9A76 #A9B791", "glimmerbrick": "#8D8894 #B9B5BF #D9D6DB #EAE8EC #FBFAFC", "violet": "#3A2A5C #5E4888 #7F68AC #A48FCB #D0C2EA",
 "moss": "#1E2C0E #324617 #465F20 #5C7829 #7A963C", "chalk": "#A9AAA6 #CACBC5 #E0E1DB #ECEDE8 #F9F9F6", "flint": "#2E3134 #4A4E52 #6B7074 #8E9497", "pumice": "#6A6560 #8F8A84 #ABA6A0 #BFBAB4 #D6D2CC",
 "petrified": "#5B4A44 #8A7467 #AE9B88 #C6B7A3 #DED3C0", "saltrock": "#B98D86 #D6B0A7 #E8CCC4 #F3E1DB #FFF8F5", "clay": "#66707C #838E9A #98A3AE #A9B3BC #C2CAD0", "peat": "#140E09 #251B12 #372A1C #4C3A28 #6C563C",
 "wetsand": "#8A7446 #A78E5A #BBA26C #CAB280 #E4D2A6", "blacksand": "#151518 #232327 #313136 #414147 #5E5E66", "ash": "#5F5C5A #7E7A77 #969290 #A8A4A1 #C0BCB8", "cracked": "#4E3620 #8F6C44 #AE8757 #C29C6A #D9B888",
 "litter": "#24180C #3B2914 #523A1E #6B4E2A #856538", "rust": "#4E1F0A #7E3812 #A85420 #C8742F #E09A50", "ochre": "#5C3F0C #8E661A #B98A2A #D4A840 #EAC868",
 "ice": "#6FA3CC #93C0E0 #AED3EC #C6E2F4 #EFFAFF", "blueice": "#2B63A8 #4283C4 #5A9CD8 #7DB6E6 #C4E4FA", "path": "#543A1E #7C5C34 #977446 #AC8957 #C6A574",
 "pinebark": "#2A1B14 #4A3126 #684839 #83604C #A17C64", "willowbark": "#2B2A1E #4A4833 #656248 #7E7A5C #9E9A7A", "junglebark": "#352A1A #5C4C30 #7C6A46 #968358 #B5A276", "palmbark": "#4B3820 #7A6038 #9C7F50 #B6996A #D2B98C", "charbark": "#0E0D0E #1A191B #272628 #39383B #5C5B60",
 "willow_leaf": "#26330F #3D4D19 #566A27 #6F8438 #92A555", "jungle_leaf": "#0F2A0C #1C4214 #2B5A1C #3E7429 #5C933E", "palm_leaf": "#22380E #375516 #4D7120 #678B30 #8CAC4C",
 "redwood_plank": "#3A1910 #642F20 #87452F #A05A40 #BC775A", "pine_plank": "#6A4E2C #9C7A4A #BF9B66 #D2B27E #E6CB9C", "willow_plank": "#4A4830 #6F6C48 #8F8B62 #A5A178 #C0BC96", "jungle_plank": "#4E2414 #84452A #AC6540 #C17E56 #D89C74",
 "silverwood_plank": "#6E7C8C #97A6B4 #B9C6D0 #D0DAE1 #EDF2F5", "greatwood_plank": "#271B12 #423020 #5D4630 #745A40 #907456", "charred_plank": "#0F0D0D #1D1B1B #2C2929 #3D3939 #5A5555", "charred_wood": "#141212 #231F1E #332D2B #453D3A #5E5450",
 "silverore": "#4C6078 #8FA6BE #CBDCEA #FFFFFF", "gold": "#7A4A08 #D0921A #F7CC3A #FFF3A8", "sulphur": "#7E7410 #BDB41E #E8E44A #FCFBB4", "salt": "#A07C78 #DCC4BE #F6EAE6 #FFFFFF", "jade": "#0E4A34 #1F7E58 #45AE80 #A5E4C2", "crystal": "#5A6EA0 #A6BCE4 #DCE8FC #FFFFFF", "lode": "#1C1E26 #343845 #525868 #A04038",
 "dungeon": "#1E2026 #363A42 #4B5059 #5F656E #7E858D", "iron_dark": "#16171A #2B2D32 #43474D #5F646B #8E949B", "ember": "#6E1A06 #C24410 #F08424 #FFC24E #FFF0B0", "ashen": "#26222A #433D47 #5C5560 #746C78 #968D99", "heart": "#38060E #700E1C #A81C2C #D63C40 #FF8A74",
 "clay_pot": "#4A2114 #7E3E26 #A65A38 #C27850 #DE9E74", "stew": "#4A2008 #7C3C10 #A65A1C #C67C30 #E2A655", "castiron": "#101113 #212327 #34373C #4C5056 #777D84"}.items()})

# ---------------------------------------------------------------- masonry
def course(a, x0, y0, w, h, worn=0):
    """One dressed stone with its joint on the right and below: light edge above and left, dark edge right and below."""
    for y in range(h):
        for x in range(w):
            v = 2
            if y == h - 1 or x == w - 1: v = 0
            elif y == 0: v = 4 if x < w*.55 else 3
            elif x == 0: v = 3
            elif y == h - 2 or x == w - 2: v = 1
            a[(y0 + y) % N, (x0 + x) % N] = v
def bricks(rows, tone=None):
    """rows: (height, first x, widths). tone changes the plane of a whole stone."""
    a = np.full((N, N), 2); y = 0; k = 0
    for h, x, widths in rows:
        for w in widths:
            course(a, x, y, w, h)
            if tone and tone[k % len(tone)]:
                for yy in range(y + 1, y + h - 2):
                    for xx in range(x + 1, x + w - 2): a[yy % N, xx % N] = 2 + tone[k % len(tone)]
            x += w; k += 1
        y += h
    return a
def chisel(a, marks):
    for x, y, ln, v in marks:
        for t in range(ln): a[(y + (t > ln*.6)) % N, (x + t) % N] = v
    return a
def brick_field():
    """Long pale ashlar, three marks of the mason's comb."""
    return ramped(chisel(bricks([(8, 0, (16, 16)), (8, 8, (16, 16)), (8, 0, (16, 16)), (8, 8, (16, 16))]), [(4, 3, 6, 3), (22, 4, 5, 1), (13, 11, 6, 1), (29, 12, 5, 3), (3, 20, 5, 1), (20, 19, 6, 3), (12, 28, 6, 3), (29, 27, 5, 1)]), "ashlar")
def brick_wood():
    """Round field stones laid in rows."""
    a = np.zeros((N, N), int); k = 0
    for y0, h, x, widths in ((0, 11, 0, (12, 9, 11)), (11, 10, 5, (9, 12, 11)), (21, 11, 1, (10, 13, 9))):
        for w in widths:
            t = (2, 3, 2, 2, 1, 2, 3, 2, 2)[k]; cx, cy = x + (w-1)/2 - .5, y0 + (h-1)/2 - .5; rx, ry = (w-1)/2, (h-1)/2
            for yy in range(y0, y0 + h - 1):
                for xx in range(x, x + w - 1):
                    u, v = (xx - cx)/rx, (yy - cy)/ry
                    if abs(u)**3 + abs(v)**3 > 1.02: continue
                    l = -(u*.8 + v); a[yy % N, xx % N] = min(4, t + 1) if l > 1.05 else 1 if l < -.95 else t
            x += w; k += 1
    return ramped(a, "cobblebrick")
def brick_fen():
    """Thin fired bricks, uneven in height and tone."""
    return ramped(bricks([(5, 0, (12, 11, 9)), (6, 5, (11, 10, 11)), (5, 1, (10, 12, 10)), (5, 7, (11, 11, 10)), (6, 2, (12, 9, 11)), (5, 8, (10, 11, 11))], (0, 1, 0, 0, 0, -1, 1, 0, 0, 0, -1, 0, 0, 1, 0, 0, 0, 1)), "fenbrick")
def brick_dune():
    """Two broad courses with a carved zigzag band between them."""
    a = bricks([(11, 0, (32,)), (10, 0, (32,)), (11, 16, (32,))])
    a[11:21] = 2; a[11] = 4; a[12] = 1; a[19] = 1; a[20] = 0
    for x in range(N):
        t = x % 16; z = 13 + (t if t < 8 else 15 - t)*5//7; a[z:19, x] = 1; a[z, x] = 0; a[min(18, z + 1), x] = 3
    return ramped(chisel(a, [(5, 4, 8, 1), (19, 6, 7, 3), (3, 25, 7, 3), (22, 27, 6, 1)]), "dunebrick")
def brick_frost():
    """Heavy blocks held by iron cramps."""
    a = bricks([(16, 0, (16, 16)), (16, 8, (16, 16))])
    for x0, y0 in ((0, 0), (16, 0), (8, 16), (24, 16)):
        for t in range(11): a[(y0+3) % N, (x0+2+t) % N] = 3; a[(y0+12) % N, (x0+2+t) % N] = 1; a[(y0+3+t*9//10) % N, (x0+12) % N] = 1
    img = ramped(a, "frostbrick"); s = R["iron_dark"]
    for x0, y0 in ((15, 7), (31, 7), (7, 23), (23, 23)):
        for dx in range(-4, 5):
            w = 2 if abs(dx) > 2 else 1
            for dy in range(-w, w + 1): img[y0 + dy, (x0 + dx) % N] = s[4 if dy == -w and dx < 1 else 0 if dy == w else 2]
    return img
def brick_giant():
    """Redwood shingles with rounded tips; each row lies in the shadow of the one above."""
    a = np.zeros((N, N), int)
    for r in (3, 2, 1, 0, -1):
        for c in range(4):
            x0, y0 = c*8 + 4*(r % 2), r*8; t = (0, 1, 0, 0, -1, 0, 0, 1, 0, 0, 1, 0, 0, -1, 0, 0)[(r % 4)*4 + c]
            for y in range(8 if r < 0 else 0, 12):
                w = (3.6, 3.6, 2.6, 1.6)[max(0, y - 8)]
                for x in range(8):
                    d = abs(x - 3.5)
                    if d > w: continue
                    e = x == 7 or y == 11 or (y > 8 and d > w - 1)
                    v = 0 if e else 1 if y < 5 else 4 if (y == 9 and x < 5) or (x == 0 and y > 5) else 3 if x < 3 else 1 if x == 6 else 2
                    if v == 2: v += t
                    a[(y0 + y) % N, (x0 + x) % N] = v
    return ramped(a, "shingle")
def brick_vine():
    """Stones with many corners, fitted without mortar, moss in the joints."""
    g = ["00001111", "00001111", "00221133", "02222333", "42225533", "44665557", "44666577", "40661177"]
    i = np.array([[int(g[y//4][x//4]) for x in range(N)] for y in range(N)]); i = np.roll(i, (2, 1), (0, 1)); a = np.full((N, N), 2)
    r, d = i != np.roll(i, -1, 1), i != np.roll(i, -1, 0); l, u = i != np.roll(i, 1, 1), i != np.roll(i, 1, 0)
    a[np.isin(i, (1, 6))] = 3; a[np.isin(i, (3,))] = 1
    a[np.roll(r | d, -1, 1) | np.roll(d, -1, 0)] = 1; a[l] = 3; a[u] = 4; a[r | d] = 0
    img = ramped(a, "vinebrick"); m = R["moss"]
    for x, y, ln in ((4, 9, 9), (21, 14, 8), (13, 26, 8), (28, 29, 6)):
        ys = [q for q in range(y - 4, y + 5) if a[q % N, x % N] == 0]
        if ys:
            for t in range(ln):
                if a[ys[0] % N, (x + t) % N] == 0:
                    for q in range(1 + (t*5 + x) % 3): img[(ys[0] + q) % N, (x + t) % N] = m[3 if q == 0 else 1]
    return img
def brick_glimmer():
    """Polished marble squares with a violet stone at every corner."""
    a = bricks([(16, 0, (16, 16)), (16, 0, (16, 16))])
    for x0, y0 in ((0, 0), (16, 0), (0, 16), (16, 16)):
        for t in range(7): a[y0 + 11 - t, x0 + 3 + t] = 3; a[y0 + 12 - t, x0 + 3 + t] = 3 if (x0 + y0) % 32 else 1
    img = ramped(a, "glimmerbrick"); v = R["violet"]
    for cx, cy in ((15, 15), (31, 15), (15, 31), (31, 31)):
        for dy in range(-4, 5):
            for dx in range(-4, 5):
                e = abs(dx) + abs(dy)
                if e <= 4: img[(cy + dy) % N, (cx + dx) % N] = v[0] if e == 4 else v[4] if dx + dy == -3 else v[3] if dx + dy < 0 else v[1] if dx + dy > 1 else v[2]
    return img

def sign_mask(kind):
    """The eight signs, large enough to read on one block: 24x24 inside a 32x32 tile."""
    im = Image.new("1", (N, N)); d = ImageDraw.Draw(im); yy, xx = np.mgrid[:N, :N]; r = np.hypot(xx - 15.5, yy - 15.5)
    if kind == "wheat":
        m = (abs(xx - 15.5) < 1) & (yy > 8) & (yy < 28); m |= (abs(xx - 15.5)/2.2 + abs(yy - 7)/4.2) < 1.05
        for y in (11, 17, 23):
            for q in (-1, 1): u, v = (xx - 15.5)*q - 4.6, yy - y + 1.5; m |= ((u*.75 - v*.66)/4.2)**2 + ((u*.66 + v*.75)/1.9)**2 < 1
        return m
    elif kind == "leaf":
        d.polygon(((15, 4), (16, 4), (20, 11), (27, 10), (24, 18), (17, 23), (17, 27), (14, 27), (14, 23), (7, 18), (4, 10), (11, 11)), fill=1); d.line((15, 12, 15, 22), fill=0)
        for q in (-1, 1): d.line((15.5 + q*1, 20, 15.5 + q*6, 15), fill=0)
    elif kind == "eel":
        m = np.zeros((N, N), bool)
        for t in range(140):
            u = t/139; x = 5.5 + 19*u; y = 16 + 6.4*math.sin(u*2*math.pi*1.25 + 2.6); w = 1 + 1.9*min(1, u*2.5) + (.9 if .86 < u < .98 else 0); m |= np.hypot(xx - x, yy - y) < w
        m[np.hypot(xx - 23.5, yy - (16 + 6.4*math.sin(.95*2*math.pi*1.25 + 2.6)) + .8) < .9] = False; return m
    elif kind == "sun":
        m = (np.hypot(xx - 15.5, yy - 20) < 7.4) & (yy < 20)
        for a in (180, 216, 252, 288, 324, 360):
            c, q = math.cos(math.radians(a)), math.sin(math.radians(a)); u, v = (xx - 15.5)*c + (yy - 20)*q, -(xx - 15.5)*q + (yy - 20)*c; m |= (u > 9) & (u < 14) & (abs(v) < 1.3) & (yy < 21) & (xx > 3) & (xx < 28)
        m[22:25, 5:27] = True; return m
    elif kind == "hook":
        q = np.hypot(xx - 14.5, yy - 19); m = (q < 8.6) & (q > 5) & (yy > 18); m |= (xx > 18) & (xx < 23) & (yy > 8) & (yy < 20); im = Image.fromarray(m); d = ImageDraw.Draw(im)
        d.polygon(((7, 12), (13, 19), (6, 21)), fill=1); m = np.array(im); e = np.hypot(xx - 20.5, yy - 7); m |= (e < 4) & (e > 1.5); return m
    elif kind == "ring": return ((r < 12) & (r > 8.4)) | (r < 4.4)
    elif kind == "stair": return (yy < 28) & (xx > 3) & (yy > 3) & (xx < 10 + (yy - 4)//6*6) & (xx < 28)
    else:
        m = np.hypot(xx - 15.5, (yy - 25.5)) < 16.2; m &= np.hypot(xx - 15.5, yy - 5.5) < 16.2; k = np.hypot(xx - 15.5, yy - 25.5) < 13.8; k &= np.hypot(xx - 15.5, yy - 5.5) < 13.8
        return (m & ~k) | ((r < 4.6) & (r > 1.7))
    return np.array(im)
def sign_brick(ramp, kind, colour):
    """A framed stone with the sign of the nation let into it in its colour."""
    a = np.full((N, N), 2); a[0] = a[:, 0] = 4; a[1] = a[:, 1] = 3; a[31] = a[:, 31] = 0; a[30, 1:31] = a[1:31, 30] = 1
    a[3:29, 3:29] = 3; a[3, 3:29] = a[3:29, 3] = 0; a[28, 4:29] = a[4:29, 28] = 4
    img = ramped(a, ramp); m = sign_mask(kind)
    c = np.array(rgb(colour), float); img[m] = c; img[m & ~moved(m, 1, 1)] = c*.55; img[m & ~moved(m, -1, -1)] = np.minimum(255, c*1.12 + 22)
    return img

# ---------------------------------------------------------------- rock and ground
def flat(img): return img[..., :3]
def mossy(img, seed, amount=.4):
    """Flat cushions of moss with a lit upper edge; some hang down in short threads."""
    img = img.copy(); rng = np.random.default_rng(seed); yy, xx = np.mgrid[:N, :N]; f = np.zeros((N, N))
    for k in range(1, 4):
        for l in range(-3, 4):
            if k*k + l*l <= 11: f += rng.uniform(.6, 1)*np.cos(2*math.pi*(k*xx + l*yy)/N + rng.uniform(0, 7))/math.hypot(k, l)**.5
    m = f > np.quantile(f, 1 - amount); up = m & ~np.roll(m, 1, 0); dn = m & ~np.roll(m, -1, 0)
    for y, x in zip(*np.nonzero(dn)):
        if (x*7 + seed) % 5 < 2:
            for t in range(1, 2 + (x*3) % 3): m[(y + t) % N, x] = True
    up, dn = m & ~np.roll(m, 1, 0), m & ~np.roll(m, -1, 0); a = np.full((N, N), 2); i, dx, dy, gap = cells(16, seed + 5, 1)
    a[dx + dy < -1.5] = 3; a[(gap < 1.2) & (dx + dy > 0)] = 1; a[np.roll(up, 1, 0)] = 3; a[up] = 4; a[dn] = 0; a[m & ~np.roll(m, -1, 1) & ~up] = 1
    img[m] = paint(a[m], R["moss"]); return img
def chalk():
    a = strata((9, 25), 4); a[a == 0] = 1; a[a == 4] = 3
    img = ramped(a, "chalk"); f = R["flint"]
    for x, y, w in ((3, 14, 6), (14, 17, 5), (24, 14, 6), (9, 30, 5), (19, 1, 6), (29, 31, 4)):
        for dy in range(4):
            for dx in range(w):
                if dy in (0, 3) and dx in (0, w-1): continue
                img[(y+dy) % N, (x+dx) % N] = f[0] if dy == 3 or dx == w-1 else f[3] if dy == 0 and dx < 3 else f[2] if dx < w//2 else f[1]
    return img
def pumice():
    a = np.full((N, N), 2); i, dx, dy, _ = cells(6, 71, 1); a[dx + dy < -4] = 3; yy, xx = np.mgrid[:N, :N]
    for x, y, r in ((4, 5, 3), (14, 3, 2), (23, 7, 3.6), (30, 15, 2), (10, 13, 3.4), (18, 16, 2.2), (3, 21, 2.2), (25, 22, 3), (13, 25, 3.2), (6, 30, 2), (20, 30, 2.2), (30, 28, 1.6)):
        u, v = wrapd(xx - x), wrapd(yy - y); d = np.hypot(u, v*1.15); a[(d <= r + 1) & (u + v > 1)] = 4; a[d <= r] = 1; a[(d <= r) & (u + v < r*.1)] = 0
    return ramped(a, "pumice")
def petrified():
    img = ramped(log_side(), "petrified"); r = R["rust"]; o = R["ochre"]; base = log_side()
    for y0, h, p in ((3, 4, r), (15, 3, r), (24, 3, r)):
        for x in range(N):
            y = y0 + round(1.5*math.sin(2*math.pi*x/32 + y0))
            for q in range(h): v = base[(y+q) % N, x]; img[(y+q) % N, x] = p[max(1, v)] if v else p[0]
    return img
def salt_rock():
    """Cubes grown into one another."""
    a = np.full((N, N), 1); rng = np.random.default_rng(6)
    for x0, y0, s in ((1, 2, 11), (17, 0, 10), (9, 9, 10), (24, 9, 12), (0, 17, 11), (14, 18, 12), (26, 23, 9), (6, 26, 9), (20, 27, 7)):
        for y in range(s):
            for x in range(s):
                v = 0 if y == s-1 or x == s-1 else 4 if y == 0 else 3 if y < s*.38 and x < s - 2 - 0 else 1 if x > s*.68 else 2
                if x == 0 and v: v = 3
                a[(y0+y) % N, (x0+x) % N] = v
    return ramped(a, "saltrock")
def clay():
    """Smooth and even; only the long marks of a spade."""
    a = np.full((N, N), 2)
    for k, (x0, y0, ln) in enumerate(((1, 3, 19), (18, 11, 17), (4, 19, 18), (20, 27, 18))):
        for t in range(ln):
            y = y0 + t//5; e = t in (0, ln - 1)
            for q, v in ((0, 1), (1, 3), (2, 3), (3, 3)):
                if not e or q in (1, 2): a[(y + q) % N, (x0 + t) % N] = v
            if 2 < t < 8: a[(y + 1) % N, (x0 + t) % N] = 4
            if ln - 7 < t < ln - 1: a[y % N, (x0 + t) % N] = 0
            if not e: a[(y + 4) % N, (x0 + t) % N] = 1
    return ramped(a, "clay")
def mud_ground():
    """Soft wet lumps that shine on top."""
    i, dx, dy, gap = cells(6, 90, 2); a = np.full((N, N), 2); a[dx + dy*1.4 < -3] = 3; a[(gap < 2.6) & (dy > 0)] = 1; a[gap < 1] = 0; img = ramped(a, "mud")
    for k in range(6):
        ys, xs = np.nonzero((i == k) & (abs(dx + 1) < .6) & (abs(dy + 2.4) < .6))
        if len(xs):
            for t in range(-3, 4 - k % 3): y, x = (ys[0] + (abs(t) > 2)) % N, (xs[0] + t) % N; img[y, x] = rgb("#A09484" if abs(t) < 2 else "#7A6654"); img[(y + 1) % N, x] = R["mud"][4]
    return img
def peat():
    a = np.full((N, N), 2); rng = np.random.default_rng(14)
    for y in (0, 11, 21): a[y] = 0; a[y+1] = 3
    for k in range(26): stroke(a, rng.integers(N), rng.integers(N), rng.uniform(-.35, .35), int(rng.integers(4, 9)), (1, 3, 1, 4)[k % 4] if k < 24 else 4, 1, rng.uniform(-.1, .1))
    return ramped(a, "peat")
def wet_sand():
    a = sand(); img = ramped(a, "wetsand"); w = [rgb("#C9D3CE"), rgb("#8FA3A4")]
    for x, y, ln in ((3, 8, 9), (19, 15, 10), (8, 24, 9), (24, 31, 7)):
        for t in range(ln): img[y % N, (x+t) % N] = w[0 if 1 < t < ln - 3 else 1]; img[(y+1) % N, (x+t) % N] = w[1] if 0 < t < ln - 1 else img[(y+1) % N, (x+t) % N]
    return img
def black_sand():
    img = ramped(sand(), "blacksand")
    for x, y in ((6, 6), (21, 3), (13, 13), (28, 18), (4, 22), (17, 27)): img[y, x] = rgb("#A6A6B4")
    return img
def ash_ground():
    a = np.full((N, N), 2); i, dx, dy, gap = cells(7, 33, 2); a[dy < -2.5] = 3; a[(dy > 3) & (gap > 1)] = 1; a[(gap < .9) & (dy > 1)] = 0; img = ramped(a, "ash"); c = R["charbark"]
    for x, y, ln in ((4, 7, 5), (20, 4, 4), (12, 17, 6), (26, 21, 5), (6, 27, 4)):
        for t in range(ln): img[(y - t//2) % N, (x+t) % N] = c[2]; img[(y - t//2 + 1) % N, (x+t) % N] = c[0]
        img[(y - 1) % N, (x+1) % N] = c[4]
    return img
def cracked_ground():
    i, dx, dy, gap = cells(9, 52, 2); a = np.full((N, N), 2); a[dx + dy < -3] = 3; a[gap < 3] = np.where(dx + dy < 0, 4, 1)[gap < 3]; a[gap < 1.7] = 0
    return ramped(a, "cracked")
def forest_floor():
    img = ramped(np.where(dirt() == 4, 3, dirt()), "litter"); k = 0
    for x, y, d in ((5, 4, 30), (15, 2, 120), (26, 6, 200), (10, 11, 260), (21, 13, 40), (30, 17, 140), (3, 19, 100), (14, 21, 330), (24, 24, 230), (8, 28, 20), (18, 30, 170), (29, 28, 70)):
        p = R[("rust", "ochre", "litter", "ochre", "rust")[k % 5]]; k += 1; c, s = math.cos(math.radians(d)), math.sin(math.radians(d))
        for yy in range(-6, 7):
            for xx in range(-6, 7):
                t, q = xx*c + yy*s, -xx*s + yy*c; w = 2.9*(1 - (t/5.2)**2)
                if abs(t) <= 5.2 and abs(q) <= w: img[(y+yy) % N, (x+xx) % N] = R["litter"][0] if abs(q) > w - .8 and (xx + yy) > 0 else p[1] if abs(q) < .55 else p[4 if k % 3 == 0 else 3] if (xx + yy) < 0 else p[2]
    return img
def moss_block():
    i, dx, dy, gap = cells(9, 27, 2); d = np.hypot(dx, dy); a = np.where(dx + dy*1.3 < -2.5, 3, np.where(dx + dy*1.3 > 3, 1, 2)); a[(dx + dy < -5) & (gap > 1.4) & ((dx*2 + dy).astype(int) % 2 == 0)] = 4; a[(gap < 1.1) & (dy > 0)] = 0
    rng = np.random.default_rng(3)
    for _ in range(16): x, y = rng.integers(0, N, 2); a[y, x] = 4; a[(y+1) % N, x] = 1
    return ramped(a, "moss")
def ice(deep=False):
    a = np.full((N, N), 2); yy, xx = np.mgrid[:N, :N]
    if deep:
        i, dx, dy, gap = cells(6, 44, 2); a = np.where(dx + dy < -4, 3, np.where(dx + dy > 5, 1, 2)); a[borders(i)] = 1; a[np.roll(borders(i), 1, 1) & (dx + dy < 0)] = 4; a[junctions(i)] = 0
        return ramped(a, "blueice")
    q = (xx + yy) % 32; a[(q > 3) & (q < 10)] = 3; a[(q > 20) & (q < 23)] = 3; a[(q > 25) & (q < 30)] = 1
    for x, y, m in ((3, 20, (1, -1, 1, 1, -1, 1, 1, 1)), (18, 6, (1, 1, 0, 1, 1, 1, 0, 1)), (22, 28, (0, -1, -1, 0, -1, -1, 0))):
        for s in m: a[y % N, x % N] = 0; a[y % N, (x+1) % N] = 0; a[(y-1) % N, (x+1) % N] = 4; x += 2; y += s
    return ramped(a, "ice")
def path():
    a = np.where(dirt() == 0, 1, np.where(dirt() == 4, 3, 2)); img = ramped(a, "path"); s = R["cobble"]
    for x, y, w, h in ((3, 4, 7, 5), (18, 2, 6, 4), (12, 13, 8, 5), (26, 12, 7, 5), (2, 20, 6, 4), (18, 23, 8, 5), (9, 28, 5, 4)):
        for v in range(h):
            for u in range(w):
                if (u in (0, w-1)) and v in (0, h-1): continue
                img[(y+v) % N, (x+u) % N] = s[1] if v == h-1 or u == w-1 else s[4] if v == 0 and u < w-2 else s[3] if u < w//2 else s[2]
        for u in range(1, w): img[(y+h) % N, (x+u) % N] = R["path"][0]
    return img

# ---------------------------------------------------------------- wood
def bark_pine():
    """Long scales that overlap."""
    a = np.zeros((N, N), int); k = 0
    for c in range(4):
        for r in range(3):
            y0 = r*32//3 + (5, 0, 7, 3)[c]; h = 32//3 + (r == 2)*2 + 1; t = (0, 1, 0, 0, -1, 0, 1, 0, 0, 0, 0, -1)[k]; k += 1
            for y in range(h):
                e = 1 if y == 0 or y == h-2 else 0
                for x in range(e, 7 - e): a[(y0+y) % N, (c*8+x) % N] = 0 if y == h-1 else 3 if x == e or y == 0 else 1 if x >= 5 - e or y == h-2 else 2 + t
            a[(y0+1) % N, c*8+1] = a[(y0+2) % N, c*8+1] = 4
    return ramped(a, "pinebark")
def bark_willow():
    """Ridges that cross and part again."""
    a = np.full((N, N), 1); f = [lambda y, k=k: k*8 + 3.4*math.sin(2*math.pi*y/32 + k*math.pi) for k in range(4)]
    for y in range(N):
        for k in range(4):
            x = round(f[k](y)) + 3
            for j, v in enumerate((0, 4 if (y + 9*k) % 16 < 5 else 3, 3, 2, 2, 1, 0)): a[y, (x + j - 3) % N] = v
    return ramped(a, "willowbark")
def bark_jungle():
    """Smooth, with rings and a little moss."""
    a = np.full((N, N), 2)
    for x0, v, w in ((1, 1, 2), (6, 3, 3), (13, 1, 1), (17, 3, 2), (22, 1, 2), (27, 3, 3)):
        for y in range(N):
            for j in range(w): a[y, (x0 + j + round(1.2*math.sin(2*math.pi*y/32 + x0))) % N] = v
    for y0, k in ((5, 0), (16, 2), (26, 4)):
        for x in range(N):
            y = y0 + round(1.2*math.sin(2*math.pi*x/32 + k)); a[y % N, x] = 0 if (x + 5*k) % 16 < 12 else 1; a[(y+1) % N, x] = 4 if (x + 3*k) % 16 < 6 else 3
    img = ramped(a, "junglebark"); m = R["moss"]
    for x, y, h in ((3, 6, 5), (4, 6, 7), (5, 6, 4), (18, 17, 6), (19, 17, 8), (20, 17, 5), (21, 17, 3), (11, 27, 4), (12, 27, 6), (28, 27, 4), (29, 27, 5)):
        for t in range(h): img[(y+t) % N, x] = m[4 if t == 0 else 0 if t == h-1 else 2]
    return img
def bark_palm():
    """Rings left by old leaves, in teeth."""
    a = np.full((N, N), 2)
    for k in range(4):
        for x in range(N):
            t = (x + 4*(k % 2)) % 8; y = 8*k + abs(t - 3.5)*.8
            for q in range(8): a[(round(y) + q) % N, x] = (4 if t < 4 else 3, 3, 3 if t < 4 else 2, 2, 2 if t < 5 else 1, 1, 1, 0)[q]
    return ramped(a, "palmbark")
def palm_end():
    """No rings: the wood of a palm is a bundle of threads."""
    img = log_end("palmbark", "pine_plank"); p = R["pine_plank"]; img[4:28, 4:28] = p[2]; img[3, 3:29] = img[3:29, 3] = p[4]; img[28, 4:29] = img[4:29, 28] = p[1]
    for y in range(6, 27, 4):
        for x in range(6 + (y//4 % 2)*2, 27, 4): img[y, x:x+2] = p[0]; img[y+1, x:x+2] = p[3]
    return img
def bark_charred():
    """Burnt wood breaks into small squares."""
    a = np.zeros((N, N), int); k = 0
    for c, (x0, w) in enumerate(((0, 8), (8, 9), (17, 7), (24, 8))):
        for r in range(4):
            y0 = r*8 + (0, 4, 1, 6)[c]; k += 1
            for y in range(7):
                for x in range(w-1): a[(y0+y) % N, (x0+x) % N] = 4 if y == 0 and x < 3 + k % 3 else 3 if y == 0 or x == 0 else 1 if y == 6 or x == w-2 else 2
    img = ramped(a, "charbark"); e = [rgb("#8A2A0C"), rgb("#D8601C")]
    for x, y in ((7, 9), (7, 10), (7, 11), (16, 22), (16, 23), (23, 5), (23, 6), (23, 7)): img[y, x] = e[y % 2]
    return img
def leaves_willow():
    """Narrow leaves in hanging strands."""
    a = np.full((N, N), -1)
    for k in range(5):
        g = lambda y: k*6.4 + 3 + 1.4*math.sin(2*math.pi*y/32 + k*1.9)
        for y in range(N): a[y, round(g(y)) % N] = 0
        for j in range(4):
            for s in (-1, 1):
                y0 = j*8 + (k % 2)*4 + (s > 0)*4; x0 = g(y0)
                for t in range(10):
                    w = (1, 1, 2, 2, 2, 2, 1, 1, 0, 0)[t]; x = x0 + s*min(3.4, .6 + t*.6)
                    for q in range(w + 1): a[(y0 + t) % N, round(x + q - w/2) % N] = 0 if t > 8 else 4 if q == 0 and t < 5 else 3 if q == 0 else 1 if q == w and w > 1 else 2
    img = np.zeros((N, N, 4), np.uint8); m = a >= 0; img[m, :3] = paint(a[m], R["willow_leaf"]); img[m, 3] = 255; return img
def leaves_jungle():
    """Few and very broad leaves with a clear rib."""
    a = np.full((N, N), -1); yy, xx = np.mgrid[:N, :N]
    for k, (cx, cy, d) in enumerate(((5, 3, 70), (20, 1, 115), (12, 10, 95), (28, 11, 60), (2, 17, 120), (19, 18, 75), (10, 25, 60), (27, 26, 110))):
        c, s = math.cos(math.radians(d)), math.sin(math.radians(d)); dx, dy = wrapd(xx - cx), wrapd(yy - cy); t, q = dx*c + dy*s, -dx*s + dy*c; L = 7.7
        w = 4.7*np.sqrt(np.clip(1 - (np.where(t < -2, (t + 2)/(L - 2), (t + 2)/(L + 2)))**2, 0, 1)); m = (abs(t) < L) & (abs(q) <= w); v = np.where(q > 0, 3, 1)
        v[(q > 0) & ((t + q*.8) % 4 < 1)] = 2; v[(q <= 0) & ((t - q*.8) % 4 < 1)] = 2; v[abs(q) < .6] = 4; v[(abs(q) > w - 1) & (q <= 0)] = 0; v[t > L - 1.4] = 0
        a[m] = v[m]
    img = np.zeros((N, N, 4), np.uint8); m = a >= 0; img[m, :3] = paint(a[m], R["jungle_leaf"]); img[m, 3] = 255; return img
def leaves_palm():
    """Long feathered fronds, a dark layer behind a light one."""
    a = np.full((N, N), -1); put = lambda x, y, v: a.__setitem__((round(y) % N, round(x) % N), v)
    for layer, fronds in enumerate((((6, 0), (22, 16)), ((-2, 8), (14, 24)))):
        for cx, cy in fronds:
            for t in range(32):
                x, y = cx + t, cy + 3*math.sin(2*math.pi*t/32)
                for side in (-1, 1):
                    if t % 4 == 3 or (not layer and t % 8 > 5): continue
                    for q in np.arange(0, 7.5 if layer else 5.2, .5):
                        v = (0 if q > 7 else 1) if t % 4 == 2 else (3 if side < 0 else 2) if t % 4 == 1 else (4 if side < 0 and 2 < q < 6 else 3 if side < 0 else 2)
                        put(x + q*.62, y + side*q*.8, max(0, v - 2) if not layer else v)
                put(x, y, 1 if not layer else 4)
    img = np.zeros((N, N, 4), np.uint8); m = a >= 0; img[m, :3] = paint(a[m], R["palm_leaf"]); img[m, 3] = 255; return img
# ---------------------------------------------------------------- ores
SHARD = {6: "....0. ...020 ..0220 .02210 02110. 000...".split(), 7: ".....0. ....020 ...0220 ..02210 .02210. 02110.. 000....".split()}
NUGGET = {6: ".000.. 022200 022210 022110 001110 ..000.".split(), 7: ".000... 0222000 0222220 0222110 0021110 .011110 ..0000.".split()}
CRUST = {6: "...00. .0020. 022020 022110 021110 000000".split(), 7: "..0..0. .020020 .020020 0220210 0221110 0211110 0000000".split()}
CUBES = {6: "0000.. 0220.. 022000 001210 ..0110 ..0000".split(), 7: "00000.. 02220.. 0221000 0210210 0002210 ..01110 ..00000".split()}
LOZENGE = {6: "..00.. .0210. .0210. 022110 .0210. ..00..".split(), 7: "...0... ..020.. .02210. .02110. .02110. ..010.. ...0...".split()}
SPIRE = {6: "..0... .020.. .02010 .02010 .02010 .00000".split(), 7: "..0.... .020.0. .020010 0220110 0210110 0210110 0000000".split()}
BAR = {6: "000000 022210 021110 011130 001100 .0000.".split(), 7: ".00000. 0222110 0211110 0211110 0111130 0111330 .00000.".split()}
def step1_ore(ramp, stamp, spots=SPOTS): return ore(stone(), R[ramp], [(x, y, s, 0) for x, y, s, _ in spots], [(14, 9), (29, 18)], False, stamp)

# ---------------------------------------------------------------- dungeon
def dungeon_brick(): return bricks([(11, 0, (20, 12)), (10, 7, (13, 19)), (11, 3, (17, 15))], (0, -1, 0, 1, 0, 0))
def crackle(a, runs):
    a = a.copy()
    for x, y, m in runs:
        for s in m: a[y % N, x % N] = 0; x += s; y += 1
    return a
def bars(img, xs, ramp="iron_dark", y0=0, y1=N, w=4):
    for x in xs:
        for j in range(w): img[y0:y1, x + j] = np.append(R[ramp][(3, 4, 2, 0)[j] if w == 4 else (4, 2, 0)[j]], 255)
    return img
def gate():
    """Heavy timbers held by iron bands."""
    img = clear(); r = [np.append(c, 255) for c in R["iron_dark"]]; w = [np.append(c, 255) for c in R["greatwood_plank"]]
    for x in (1, 9, 17, 25):
        for j, v in enumerate((3, 4, 2, 2, 1, 0)): img[:, x+j] = w[v]
        for y in (10, 25): img[y:y+4, x+2+(x % 3 > 0)] = w[1]
    for y in (3, 18):
        img[y] = r[4]; img[y+1:y+4] = r[2]; img[y+4] = r[1]; img[y+5] = r[0]
        for x in (3, 11, 19, 27): img[y+1:y+3, x:x+2] = r[4]; img[y+3, x:x+3] = r[0]
    return img
def dungeon_bars():
    img = clear(); r = [np.append(c, 255) for c in R["iron_dark"]]; bars(img, (3, 11, 19, 27), w=3)
    for y in (2, 27): img[y] = r[4]; img[y+1] = r[2]; img[y+2] = r[0]
    return img
def spikes():
    img = clear(); r = [np.append(c, 255) for c in R["steel"]]; b = R["blood"]
    for x0, h in ((4, 20), (20, 20), (12, 27), (28, 25)):
        for t in range(h):
            w = 3.6*(1 - t/h); y = 31 - t
            for x in range(math.ceil(x0 - w), math.floor(x0 + w) + 1):
                if x < N: img[y, x] = r[0] if x > x0 + w - 1 else r[4] if x < x0 - w*.35 else r[3] if x <= x0 else r[1]
        for t in range(5): dot(img, x0, 31 - h + 2 + t, b[3 if t < 3 else 2])
    img[29:] = r[1]; img[29] = r[3]; img[31] = r[0]; return img
def pressure_plate():
    a = np.full((N, N), 2); a[0] = a[:, 0] = 3; a[31] = a[:, 31] = 0; a[4:28, 4:28] = 3; a[3, 3:29] = a[3:29, 3] = 0; a[28, 3:29] = a[3:29, 28] = 0; a[4, 4:28] = a[4:28, 4] = 4; a[27, 5:28] = a[5:28, 27] = 1
    a[9:23, 9:23] = 2; a[9, 9:23] = a[9:23, 9] = 1; a[22, 9:23] = a[9:23, 22] = 4
    return ramped(a, "dungeon")
def dart_stone():
    img = ramped(dungeon_brick(), "dungeon"); r = R["dungeon"]; yy, xx = np.mgrid[:N, :N]; d = np.maximum(np.maximum(abs(xx-15.5), abs(yy-15.5)), (abs(xx-15.5) + abs(yy-15.5))*.7)
    img[d < 10] = r[0]; img[d < 9] = r[3]; img[(d < 9) & (xx + yy > 33)] = r[2]; img[(d < 9) & (d > 7.9) & (xx + yy < 30)] = r[4]
    for x, y in ((12, 12), (19, 12), (12, 19), (19, 19)):
        img[y-2:y+3, x-2:x+3] = rgb("#0C0C0F"); img[y+3, x-1:x+3] = r[4]; img[y, x] = R["steel"][4]; img[y+1, x] = img[y, x+1] = R["steel"][2]
    return img
def framed(ramp, rim=3):
    a = np.full((N, N), 2)
    for k in range(rim): v = (4, 3, 0)[min(k, 2) if k < rim - 1 else 2]; a[k, k:N-k] = a[k:N-k, k] = v; a[N-1-k, k:N-k] = a[k:N-k, N-1-k] = (0, 1, 3)[k if k < 2 else 2]
    return ramped(a, ramp)
def key_stand():
    """A plinth with a keyhole; the key is put in and the gate opens."""
    img = framed("dungeon"); b = R["brass"]; yy, xx = np.mgrid[:N, :N]
    m = (np.hypot(xx - 15.5, yy - 15.5) < 10.4); img[m] = b[2]; img[m & ~moved(m, 1, 1)] = b[4]; img[m & ~moved(m, -1, -1)] = b[0]; ring_ = (np.hypot(xx-15.5, yy-15.5) < 8) & (np.hypot(xx-15.5, yy-15.5) > 6.8); img[ring_] = b[1]
    hole = (np.hypot(xx - 15.5, yy - 12.5) < 3.4) | ((yy > 13) & (yy < 22) & (abs(xx - 15.5) < 1 + (yy - 13)*.28)); img[hole] = rgb("#120E0A"); img[moved(hole, 1, 1) & ~hole] = b[3]
    return img
def marking_bench():
    """Stone table top with a chisel, a punch and half a mark."""
    img = framed("greatwood_plank"); s = R["dungeon"]; img[5:27, 5:27] = s[3]; img[5, 5:27] = img[5:27, 5] = s[0]; img[26, 6:27] = img[6:27, 26] = s[4]
    for k, (x, y) in enumerate([(9 + t, 9) for t in range(8)] + [(9, 9 + t) for t in range(8)] + [(9 + t, 9 + t) for t in range(6)]): img[y, x] = s[0]; img[y+1, x+1] = s[4] if (y+1, x+1) not in () and img[y+1, x+1][0] != s[0][0] else img[y+1, x+1]
    st, w = R["steel"], R["greatwood_plank"]
    for t in range(15):
        x, y = 23 - t, 11 + t; p = w if t < 6 else st
        for j, v in ((-1, 4), (0, 3), (1, 1)): img[min(25, y + max(0, j)), x + min(0, j) + (j == 1)] = p[v]
    img[20:25, 20:25] = st[0]; img[20:24, 20:24] = st[3]; img[20, 20:24] = st[4]
    return img
def altar(top):
    img = ramped(np.where(framed("ashen")[..., 0] >= 0, 2, 2), "ashen"); img = framed("ashen"); r = R["ashen"]; e = R["ember"]; yy, xx = np.mgrid[:N, :N]
    if top:
        d = np.hypot(xx - 15.5, yy - 15.5); img[d < 11] = r[0]; img[d < 10] = r[1]
        i, dx, dy, gap = cells(9, 12, 1); m = d < 9; img[m] = R["charbark"][2]; img[m & (dx + dy < 0)] = R["charbark"][3]; img[m & (gap < 1.6)] = e[1]; img[m & (gap < .8)] = e[3]
    else:
        img[6:9, 3:29] = r[3]; img[9, 3:29] = r[0]
        for x0 in (6, 13, 20):
            img[12:27, x0:x0+6] = r[0]; img[13:27, x0+1:x0+6] = r[1]
            for y in range(15, 27): w = (y - 14)*.18; [img.__setitem__((y, x), e[1 if y < 19 else 2 if y < 24 else 3]) for x in range(x0 + 1, x0 + 6) if abs(x - x0 - 3) <= w]
    return img
def dungeon_heart():
    """A red stone in an iron cage: break it and the dungeon goes quiet."""
    img = framed("iron_dark"); h = R["heart"]; img[3:29, 3:29] = rgb("#14060A")
    yy, xx = np.mgrid[:N, :N]; u, v = xx - 15.5, yy - 14.5; m = ((np.hypot(abs(u) - 5, v + 3) < 5.9) | ((v > -2) & (abs(u) + v*1.02 < 11.6) & (v < 12)))
    img[m] = h[2]; img[m & ((u + v < -3))] = h[3]; img[m & (u + v > 6)] = h[1]; img[m & (abs(u + 5) + abs(v + 5) < 2.6)] = h[4]
    for pts in (((15, 9), (13, 13), (16, 17), (14, 22)), ((13, 13), (8, 15)), ((16, 17), (22, 15))):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            for t in np.linspace(0, 1, 12): img[round(y0 + (y1-y0)*t), round(x0 + (x1-x0)*t)] = h[0]
    img[m & ~(moved(m, 1, 0) & moved(m, -1, 0) & moved(m, 0, 1) & moved(m, 0, -1))] = h[0]
    r = R["iron_dark"]
    for k in (7, 23): img[3:29, k] = r[4]; img[3:29, k+1] = r[2]; img[3:29, k+2] = r[0]
    return img
def brazier():
    img = clear()
    for x0, x1 in ((10, 6), (21, 25), (15, 15)):
        for t in range(12): x = x0 + (x1 - x0)*t/11; [dot(img, x + j, 20 + t, R["iron_dark"][v]) for j, v in ((0, 3), (1, 2), (2, 0))]
    for x, h in ((9, 11), (22, 12), (15.5, 17)): flame(img, x, 15, h)
    solid(img, area((3, 13), (28, 13), (24, 21), (7, 21)), "iron_dark", 1); img[13, 4:28] = np.append(R["iron_dark"][4], 255)
    for x in (8, 15, 22): img[16:18, x:x+2] = np.append(R["ember"][3], 255); img[18, x:x+2] = np.append(R["ember"][1], 255)
    return img

# ---------------------------------------------------------------- kitchen: seen as things, not as full blocks
def pan():
    img = clear(); m = area((21, 21), (24, 18), (31, 26), (28, 29)); solid(img, m, "wood", 1); solid(img, oval(1, 3, 25, 25), "castiron", 1); y, x = np.mgrid[:N, :N]
    m = oval(4, 6, 22, 22); img[m] = np.append(R["castiron"][0], 255); m = oval(5, 8, 22, 22); img[m] = np.append(R["castiron"][2], 255)
    for cx, cy in ((10, 12), (17, 12), (13, 18)): blob(img, cx, cy, 3.8, 3.4, R["tomato"])
    return img
def lidded(ramp, food=None, handles=True):
    img = clear(); body = area((5, 13), (26, 13), (27, 23), (23, 29), (8, 29), (4, 23))
    if handles: solid(img, (oval(0, 14, 7, 21) & ~oval(2, 16, 5, 19)) | (oval(24, 14, 31, 21) & ~oval(26, 16, 29, 19)), ramp, 1)
    solid(img, body, ramp, 3); solid(img, oval(4, 8, 27, 17), ramp, 1); m = oval(6, 9, 25, 15); img[m] = np.append(R[food][2] if food else R[ramp][0], 255)
    return img
def pot():
    img = lidded("clay_pot"); solid(img, area((4, 12), (9, 7), (22, 7), (27, 12), (26, 15), (5, 15)), "clay_pot", 2); solid(img, oval(12, 2, 19, 8), "clay_pot", 1); return img
def kettle():
    img = lidded("castiron", "stew"); s = R["stew"]
    for x, y, c in ((9, 11, "pumpkin"), (14, 13, "vine"), (17, 10, "tomato"), (21, 12, "pumpkin")):
        for dy in range(2):
            for dx in range(3): dot(img, x + dx, y + dy, R[c][3 - dy*2])
    for x in (12, 20): dot(img, x, 13, s[4]); dot(img, x + 1, 13, s[4])
    arc = oval(4, -2, 27, 24) & ~oval(6, 0, 25, 22); arc[11:] = False; solid(img, arc, "iron_dark", 1); return img
def pie(fill):
    """From above; a slice is out."""
    img = clear(); y, x = np.mgrid[:N, :N]; d = np.hypot(x - 15.5, y - 15.5); ang = np.degrees(np.arctan2(y - 15.5, x - 15.5)) % 360; whole = (d < 14.6) & ~((ang > 20) & (ang < 68) & (d > 1)); c = R["crust"]; f = R[fill]; put = lambda m, col: img.__setitem__(m, (*col, 255))
    put(whole, c[2]); wave = 12.4 + .9*np.sin(np.radians(ang*12)); put(whole & (d > wave) & (x + y < 31), c[4]); put(whole & (d > wave) & (x + y >= 31), c[3]); put(whole & (d <= 11.6), c[1]); inside = whole & (d < 10.8); put(inside, f[2]); put(inside & (x + y < 24), f[3])
    if fill == "apple":
        for q in (x + y, x - y): put(inside & (q % 8 < 3), c[3]); put(inside & (q % 8 == 2), c[1])
        for q in (x + y,): put(inside & (q % 8 == 0), c[4])
    else:
        put(inside & (d > 5) & (d < 6.2) & (ang % 60 < 40), f[1]); m = d < 3.4; put(m & whole, R["sheet"][3]); put(m & whole & (x + y < 29), R["sheet"][4])
    put(whole & (~(moved(whole, 1, 0) & moved(whole, -1, 0) & moved(whole, 0, 1) & moved(whole, 0, -1))), c[0]); return img
def harvest_board():
    img = clear(); solid(img, area((3, 6), (28, 6), (30, 8), (30, 25), (28, 27), (3, 27), (1, 25), (1, 8)), "greatwood_plank", 1); w = R["greatwood_plank"]
    for y in (13, 20): img[y, 3:29] = np.append(w[1], 255)
    blob(img, 10, 12, 7, 4.2, R["crust"]); [dot(img, x + q, 14 - q*1.4, R["crust"][0 if j else 4]) for x in (6, 10, 14) for j in (0, 1) for q in range(-1 + j, 4)]
    for x, y in ((21, 10), (25, 10), (23, 13), (20, 14), (26, 14), (23, 17)): blob(img, x, y, 2.6, 2.6, R["grape"])
    blob(img, 9, 21, 4.5, 4, R["tomato"]); solid(img, area((15, 24), (26, 24), (26, 20), (17, 18)), "ochre", 1); [dot(img, x, y, R["ochre"][0]) for x, y in ((19, 21), (22, 22), (24, 21))]
    return img

def fewer(img, most=12):
    """Joins the two nearest colours, the rarer into the commoner, until no more than twelve are left."""
    img = img.copy(); o = img[..., 3] > 0 if img.shape[-1] == 4 else np.ones((N, N), bool)
    while True:
        c, n = np.unique(img[o][:, :3], axis=0, return_counts=True)
        if len(c) <= most: return img
        d = ((c[:, None].astype(int) - c[None])**2).sum(-1) + np.eye(len(c), dtype=int)*10**9; a, b = np.unravel_index(d.argmin(), d.shape)
        if n[a] > n[b]: a, b = b, a
        img[o & (img[..., :3] == c[a]).all(-1), :3] = c[b]
NATIONS = (("field", brick_field, "ashlar", "wheat", "#963A28"), ("wood", brick_wood, "cobblebrick", "leaf", "#305028"), ("fen", brick_fen, "fenbrick", "eel", "#1E201E"), ("dune", brick_dune, "dunebrick", "sun", "#223E7A"),
 ("frost", brick_frost, "frostbrick", "hook", "#2C4468"), ("giantwood", brick_giant, "shingle", "ring", "#E0A050"), ("vine", brick_vine, "vinebrick", "stair", "#ECC848"), ("glimmer", brick_glimmer, "glimmerbrick", "eye", "#624A8C"))
STEP1_LOOSE = set("gate dungeon_bars spikes pressure_plate dart_stone key_stand marking_bench altar_top altar_side dungeon_heart brazier pan pot stew_kettle apple_pie pumpkin_pie harvest_board".split()) | {f"{n[0]}_sign_brick" for n in NATIONS}
# These have a joint, a groove or a rim exactly on the edge of the tile, like planks and log ends already in the game; looked at 2x2.
STEP1_LOOSE |= {f"{n[0]}_brick" for n in NATIONS} | {f"{k}_end" for k in "pine willow jungle palm charred".split()} | {f"{k}_planks" for k in "redwood pine willow jungle silverwood greatwood charred".split()} | set("mud pine_side willow_side charred_side dungeon_brick mossy_dungeon_brick".split())
def step1():
    t = {f"{n}_brick": f() for n, f, *_ in NATIONS}; t.update({f"{n}_sign_brick": sign_brick(ramp, s, c) for n, _, ramp, s, c in NATIONS}); db = dungeon_brick(); ov = ramped(db, "dungeon")
    t.update(mossy_stone=mossy(ramped(stone(), "stone"), 2), mossy_cobblestone=mossy(ramped(cobble(), "cobble"), 9), chalk=chalk(), pumice=pumice(), petrified_wood=petrified(), salt_rock=salt_rock(), clay=clay(), mud=mud_ground(), peat=peat(), wet_sand=wet_sand(), black_sand=black_sand(),
     ash=ash_ground(), cracked_ground=cracked_ground(), forest_floor=fewer(forest_floor()), moss=moss_block(), ice=ice(), blue_ice=ice(True), path=path(),
     pine_side=bark_pine(), pine_end=log_end("pinebark", "pine_plank"), willow_side=bark_willow(), willow_end=log_end("willowbark", "willow_plank"), jungle_side=bark_jungle(), jungle_end=log_end("junglebark", "jungle_plank"), palm_side=bark_palm(), palm_end=palm_end(), charred_side=bark_charred(), charred_end=log_end("charbark", "charred_wood"),
     willow_leaves=leaves_willow(), jungle_leaves=leaves_jungle(), palm_leaves=leaves_palm(), **{f"{k}_planks": planar(f"{k}_plank") for k in "redwood pine willow jungle silverwood greatwood charred".split()},
     silver_ore=step1_ore("silverore", SHARD), gold_ore=step1_ore("gold", NUGGET), sulphur_ore=step1_ore("sulphur", CRUST), salt_ore=step1_ore("salt", CUBES), amber_ore=ore(stone(), R["amber"], [(5,5,7,0),(19,9,8,2),(9,20,8,1),(24,23,6,3)], [(15,3),(28,17)], False), jade_ore=step1_ore("jade", LOZENGE), crystal_ore=step1_ore("crystal", SPIRE), lodestone=step1_ore("lode", BAR),
     dungeon_brick=ov, mossy_dungeon_brick=mossy(ov, 21, .33), gate=gate(), brazier=brazier(), dungeon_bars=dungeon_bars(), spikes=spikes(), pressure_plate=pressure_plate(), dart_stone=dart_stone(), key_stand=key_stand(), marking_bench=marking_bench(), altar_top=altar(True), altar_side=altar(False), dungeon_heart=dungeon_heart(),
     pan=fewer(pan()), pot=pot(), stew_kettle=fewer(kettle()), apple_pie=pie("apple"), pumpkin_pie=pie("pumpkin"), harvest_board=fewer(harvest_board()))
    return t
if __name__ == "__main__":
    LOOSE.update(STEP1_LOOSE); t = step1(); out = pathlib.Path(__file__).parent / "blocks"; out.mkdir(exist_ok=True)
    for k, v in t.items(): Image.fromarray(v).save(out / f"{k}.png")
    t = {k: Image.fromarray(v).convert("RGBA") for k, v in t.items()}; check(t)
    C = 8; S = 128; rows = -(-len(t)//C); im = Image.new("RGB", (C*(S + 12) + 12, rows*(S + 30) + 12), "#20242B"); d = ImageDraw.Draw(im); gr = Image.new("RGB", im.size, "#20242B")
    for n, (k, v) in enumerate(t.items()):
        x, y = 12 + n % C*(S + 12), 12 + n//C*(S + 30)
        if v.getpixel((0, 0))[3] == 0 and k not in ("gate", "dungeon_bars", "spikes") and "leaves" not in k or k in ("key_stand", "marking_bench", "altar_top", "altar_side", "dungeon_heart", "pressure_plate", "dart_stone") or "sign" in k: b = v.resize((S, S), 0); im.paste(b, (x, y), b)
        else:
            b = v.resize((64, 64), 0)
            for j in range(4): im.paste(b, (x + j % 2*64, y + j//2*64), b)
        d.text((x, y + S + 2), k, fill="white", font_size=13)
    im.save(pathlib.Path(__file__).parent / "step1_sheet.png")
