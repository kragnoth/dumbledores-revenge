#!/usr/bin/env python3
"""Makes every sound of the game from noise, ringing tones and envelopes; no recording is read.
Usage: make_sounds.py          writes art/sounds/*.wav (mono, 16 bit, 22050 Hz)
       make_sounds.py --check  makes them again and compares with the files, without writing
Same numbers in, same sounds out: every random choice comes from a seed made of the sound's name."""
import pathlib, sys, wave, zlib
import numpy as np
RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "art/sounds"
LOOPS = ("fuse", "cog", "water", "lava", "rain", "rain_water", "rain_inside", "rain_roof", "wind", "sand_wind", "crickets")

# Building stones. Times in seconds, pitches in Hz.
def count(seconds): return int(seconds * RATE)
def clock(seconds): return np.arange(count(seconds)) / RATE
def band(x, low, high):
    """Keeps what lies between two pitches, with soft edges. Works on the sound as a ring, so loops stay seamless."""
    f = np.fft.rfftfreq(len(x), 1 / RATE) + 1e-9
    return np.fft.irfft(np.fft.rfft(x) / np.sqrt(1 + (low / f) ** 4) / np.sqrt(1 + (f / high) ** 6), len(x))
def noise(rng, seconds, low, high):
    x = band(rng.standard_normal(count(seconds)), low, high); return x / np.abs(x).max()
def fade(seconds, decay, attack=.001):
    t = clock(seconds); return np.minimum(1, t / attack) * np.exp(-t / decay)
def swell(seconds, peak, rise, fall):
    """Grows until peak, then dies away."""
    t = clock(seconds); return np.where(t < peak, np.exp(-((t - peak) / rise) ** 2), np.exp(-((t - peak) / fall) ** 2))
def ring(rng, seconds, pitches, decay):
    """What a struck thing hums: higher pitches die sooner."""
    t = clock(seconds); return sum(np.sin(2 * np.pi * f * t + rng.uniform(0, .6)) * np.exp(-t / (decay * (pitches[0] / f) ** .5)) / (1 + i * .5) for i, f in enumerate(pitches))
def thump(seconds, start, end, decay):
    """A low knock that sinks in pitch: the weight of a blow."""
    t = clock(seconds); f = end + (start - end) * np.exp(-t / .03); return np.sin(2 * np.pi * np.cumsum(f) / RATE) * fade(seconds, decay, .002)
def put(x, piece, at, loud=1.0, around=False):
    """Adds a piece, letting its last eighth run out so that nothing is cut off with a click."""
    i, end = count(at), len(piece) // 8; piece = piece.copy(); piece[-end:] *= np.linspace(1, 0, end)
    if around: np.add.at(x, (i + np.arange(len(piece))) % len(x), piece * loud)
    elif i < len(x): n = min(len(piece), len(x) - i); x[i:i+n] += piece[:n] * loud
def finish(x, loud, loop=False):
    """Sets the loudness of the loudest twentieth of a second, rounds off peaks, and roughens it a little like an old console."""
    x = band(x, 25, 7500); n = min(len(x), count(.05)); power = np.convolve(x ** 2, np.ones(n) / n, "valid").max()
    x = .88 * np.tanh(x * loud / np.sqrt(power) / .88)
    if not loop:
        up, down = 22, min(len(x) // 4, count(.02)); x[:up] *= np.linspace(0, 1, up); x[-down:] *= np.linspace(1, 0, down)
    return (np.round(x * 1024) * 32).astype("<i2")

# name: ringing pitches, how long they ring, noise from, to, how long, knock pitch, and how much of ring, noise, knock
MATERIAL = {
    "stone": ((1450, 2310, 3720), .014, 700, 4200, .022, 150, .55, 1.0, .7),
    "wood":  ((310, 545, 890, 1480), .036, 250, 2300, .016, 120, 1.0, .5, .8),
    "earth": ((160, 240), .02, 90, 1100, .040, 85, .25, 1.0, 1.0),
    "sand":  ((900,), .004, 1300, 6000, .055, 95, .05, 1.0, .35),
    "leaves": ((2400,), .004, 1900, 7200, .060, 200, .04, 1.0, .06),
    "metal": ((620, 1010, 1675, 2790, 4130), .115, 1500, 6000, .010, 140, 1.0, .5, .5),
    "glass": ((2150, 3240, 4870, 6100), .050, 3000, 7400, .012, 260, .9, .7, .15),
}
def blow(rng, m, seconds, size=1.0, dull=0.0):
    """One hit. Bigger means lower, longer and with more knock; dull takes the edge off."""
    p, r, lo, hi, n, k, a, b, c = MATERIAL[m]; low = size ** -.45 * rng.uniform(.95, 1.05)
    x = a * (1 - dull * .6) * ring(rng, seconds, [f * low for f in p], r * size ** .5) + b * noise(rng, seconds, lo * low, hi * low * (1 - dull * .6)) * fade(seconds, n * size ** .6, .001 + dull * .006)
    return x + c * size ** .7 * thump(seconds, k * 1.7 * low, k * low * .7, .035 * size ** .5)
def bits(rng, x, m, n, first, last, loud):
    """Small pieces of a material that fall after a blow, fewer and softer as time goes on."""
    for i in range(n):
        at = first + (last - first) * (i + rng.random()) / n; put(x, blow(rng, m, .09, rng.uniform(.12, .4)), at, loud * rng.uniform(.4, 1) * (1 - .7 * (at - first) / (last - first)))
def dig(m, rng): return blow(rng, m, .16, .7), .13
def broken(m, rng):
    x = np.zeros(count(.5 if m != "metal" else .6)); put(x, blow(rng, m, .35, 1.5), 0)
    bits(rng, x, m, {"glass": 22, "sand": 16, "earth": 11, "leaves": 14}.get(m, 9), .03, .4, .55); return x, .24
def place(m, rng):
    x = np.zeros(count(.26)); put(x, blow(rng, m, .24, 1.25, .35), 0); put(x, blow(rng, m, .12, .4, .5), .035, .3); return x, .19
def step(m, rng):
    x = np.zeros(count(.2)); put(x, blow(rng, m, .16, .8, .75), 0); put(x, blow(rng, m, .12, .35, .6), rng.uniform(.045, .07), .45); return x, .085

def land_soft(rng): return thump(.22, 130, 58, .05) + .35 * noise(rng, .22, 150, 1400) * fade(.22, .03), .15
def land_hard(rng):
    x = thump(.5, 170, 42, .11) + .6 * noise(rng, .5, 90, 2200) * fade(.5, .05); bits(rng, x, "earth", 6, .05, .3, .3); return x, .32
def land_sand(rng): return noise(rng, .5, 700, 5200) * fade(.5, .1, .003) + .9 * thump(.5, 120, 48, .07) + .35 * noise(rng, .5, 2200, 6500) * swell(.5, .09, .05, .16), .25
def tree_creak(rng):
    """Dry wood that slips in small jerks, quicker and quicker: the warning before a tree goes."""
    x = np.zeros(count(1.3)); at = 0.0
    while at < 1.1:
        u = at / 1.1; put(x, ring(rng, .07, [f * (1 + .35 * u) * rng.uniform(.97, 1.03) for f in (240, 610, 1130)], .012) * fade(.07, .02), at, .35 + .65 * u); at += (.034 - .022 * u) * rng.uniform(.75, 1.25)
    for at in (.55, .92, 1.08): put(x, blow(rng, "wood", .16, .6), at, .9)
    return x, .2
def trunk_crash(rng):
    x = np.zeros(count(1.5)); put(x, thump(1.0, 150, 34, .2), 0, 1.6); put(x, blow(rng, "wood", .5, 3.2), 0, 1.2); put(x, noise(rng, .8, 80, 1500) * fade(.8, .14), 0, .8)
    for at, s in ((.09, 2.0), (.21, 1.4), (.38, 1.0), (.6, .8)): put(x, blow(rng, "wood", .3, s), at, .5 * s ** .5)
    bits(rng, x, "wood", 12, .1, 1.1, .35); put(x, noise(rng, 1.3, 1800, 6500) * swell(1.3, .14, .08, .38), .05, .28); return x, .38
def leaves_rush(rng):
    x = noise(rng, 1.6, 1500, 6800) * swell(1.6, .85, .42, .3)
    for _ in range(60): at = rng.triangular(0, .9, 1.5); put(x, blow(rng, "leaves", .08, rng.uniform(.2, .8)), at, .28)
    return x, .17
def whoosh(rng, seconds, peak, low, high):
    """Air: a narrow band of noise that slides up, then down."""
    t = clock(seconds); n = len(t); x = np.zeros(n); u = np.exp(-((t - peak) / (seconds * .28)) ** 2)
    for i in range(6): a, b = low * (high / low) ** (i / 6), low * (high / low) ** ((i + 1) / 6); x += noise(rng, seconds, a, b) * np.exp(-((u - (i + .5) / 6) * 3.2) ** 2)
    return x * swell(seconds, peak, peak * .55, (seconds - peak) * .5)
def swing_light(rng): return whoosh(rng, .17, .05, 900, 4200), .09
def swing_heavy(rng): return whoosh(rng, .34, .13, 260, 1900) + .25 * thump(.34, 95, 60, .12) * swell(.34, .12, .06, .1), .15
def chirp(seconds, a, b, decay):
    t = clock(seconds); f = a * (b / a) ** (t / seconds); w = np.sin(2 * np.pi * np.cumsum(f) / RATE); return (w + .25 * np.sign(w)) * fade(seconds, decay, .002)
def pickup(rng):
    x = np.zeros(count(.13)); put(x, chirp(.06, 430, 760, .03), 0); put(x, chirp(.08, 760, 1180, .025), .035, .7); return x, .11
def click(rng): return blow(rng, "wood", .06, .25) + .5 * chirp(.06, 1250, 900, .009), .1
def chest_open(rng):
    x = np.zeros(count(.55)); put(x, blow(rng, "metal", .2, .35), 0, .6); at = .06
    while at < .36: put(x, ring(rng, .05, [f * (1 + at) for f in (330, 790, 1370)], .01) * fade(.05, .015), at, .32); at += rng.uniform(.014, .024)
    put(x, blow(rng, "wood", .18, 1.1, .3), .37, .8); return x, .17
def chest_close(rng):
    x = np.zeros(count(.4)); put(x, blow(rng, "wood", .3, 1.9), 0); put(x, blow(rng, "wood", .15, .8), .045, .45); put(x, blow(rng, "metal", .2, .3), .07, .4); return x, .22
def explosion(rng):
    x = np.zeros(count(2.2)); put(x, noise(rng, .06, 300, 7000) * fade(.06, .012), 0, 1.3); put(x, thump(1.6, 190, 27, .34), 0, 1.7); put(x, noise(rng, 2.0, 40, 900) * fade(2.0, .38, .004), 0, 1.5); put(x, noise(rng, 1.2, 500, 3600) * fade(1.2, .13, .002), 0, .8)
    bits(rng, x, "stone", 26, .18, 1.7, .35); bits(rng, x, "earth", 14, .2, 1.8, .4); return x, .48
def press(rng):
    x = np.zeros(count(.75)); put(x, noise(rng, .24, 1700, 6000) * swell(.24, .15, .09, .04), 0, .3); put(x, blow(rng, "metal", .5, 2.4), .19); put(x, thump(.4, 150, 45, .09), .19, 1.1); put(x, noise(rng, .25, 2200, 6500) * fade(.25, .06, .01), .3, .22); return x, .26
def fuse(rng):
    x = noise(rng, 1.0, 2300, 7000) * (.65 + .35 * np.sin(2 * np.pi * (7 * clock(1.0) + .4 * np.sin(2 * np.pi * 3 * clock(1.0)))))
    for _ in range(45): put(x, noise(rng, .012, 2500, 7000) * fade(.012, .003), rng.random(), rng.uniform(.5, 1.6), True)
    return x, .11
def cog(rng):
    """One second holds four teeth: play it faster for faster shafts."""
    x = .1 * noise(rng, 1.0, 70, 420)
    for i in range(4): put(x, blow(rng, "wood", .2, (1.1, .75)[i % 2], .2), i / 4, (1, .7)[i % 2], True); put(x, blow(rng, "metal", .1, .35, .4), i / 4 + .02, .13, True)
    return x, .12
def water(rng):
    x = .5 * noise(rng, 3.0, 250, 1500) * (1 + .3 * np.sin(2 * np.pi * clock(3.0) / 1.5)) + .16 * noise(rng, 3.0, 1500, 5200)
    for _ in range(110): f = rng.uniform(380, 1250); put(x, chirp(.05, f, f * rng.uniform(1.25, 1.9), .014), rng.random() * 3, rng.uniform(.05, .28), True)
    return x, .09
def lava(rng):
    x = .55 * noise(rng, 4.0, 35, 210) * (1 + .4 * np.sin(2 * np.pi * clock(4.0) / 2))
    for _ in range(15): f = rng.uniform(62, 130); put(x, chirp(.17, f, f * rng.uniform(1.5, 2.3), .05), rng.random() * 4, rng.uniform(.4, 1), True); put(x, noise(rng, .05, 500, 2600) * fade(.05, .01), rng.random() * 4, .14, True)
    return x, .11

def voice(rng, seconds, pitch, mouth, wobble=(0, 0), rough=0.0):
    """A throat: a buzz whose pitch follows a curve, through a mouth that opens and closes. mouth lists (time 0 to 1, pitches it lets through)."""
    t = clock(seconds); u = t / seconds; f = np.interp(u, *zip(*pitch)) * (1 + wobble[1] * np.sin(2 * np.pi * wobble[0] * t)); f = f * (1 + rough * band(rng.standard_normal(len(t)), 5, 60) * 3)
    turn = np.cumsum(f) / RATE; buzz = 2 * (turn % 1) - 1 + .15 * rng.standard_normal(len(t)); x = np.zeros(len(t)); times = [m[0] for m in mouth]
    for i, (_, holes) in enumerate(mouth):
        share = np.interp(u, times, [float(j == i) for j in range(len(mouth))]); x += share * sum(band(buzz, h * .85, h * 1.18) / (k + 1) ** .7 for k, h in enumerate(holes))
    return x
def shaped(x, points):
    """Loudness over time, from 0 to 1."""
    return x * np.interp(np.linspace(0, 1, len(x)), *zip(*points))
def cow_call(rng, i):
    n, p = (1.25, .8, 1.6)[i], (105, 122, 96)[i]
    x = voice(rng, n, ((0, p * .86), (.25, p), (.7, p * 1.08 if i < 2 else p * 1.3), (1, p * .74)), ((0, (230, 900)), (.25, (300, 800, 2200)), (.55, (560, 920, 2300)), (1, (300, 700))), (5, .012), .02)
    return shaped(x, ((0, .1), (.1, .6), (.45, 1), (.8, .8), (1, 0))), .2
def sheep_call(rng, i):
    n, p = (.75, .5, .95)[i], (295, 340, 262)[i]; x = voice(rng, n, ((0, p * .9), (.15, p * 1.06), (1, p * .82)), ((0, (420, 1500)), (.15, (720, 1750, 2700)), (1, (600, 1600, 2500))), ((11, 9, 12)[i], .05), .015)
    return shaped(x * (.62 + .38 * np.sin(2 * np.pi * (11, 9, 12)[i] * clock(n))), ((0, .1), (.08, 1), (.6, .8), (1, 0))), .17
def pig_call(rng, i):
    n = (.42, .6, .75)[i]; x = np.zeros(count(n))
    for k in range(i + 1 if i < 2 else 2): put(x, shaped(voice(rng, .2, ((0, 92), (.4, 128), (1, 80)), ((0, (380, 1100)), (1, (620, 1500, 2600))), (31, .3), .06), ((0, .2), (.15, 1), (1, 0))), k * .21, 1 - k * .15)
    if i == 2: put(x, shaped(voice(rng, .32, ((0, 420), (.5, 880), (1, 560)), ((0, (900, 2100)), (1, (1300, 2900))), (24, .05), .02), ((0, 0), (.2, 1), (1, 0))), .42, .7)
    else: put(x, noise(rng, .13, 700, 3200) * fade(.13, .04, .02), n - .16, .4)
    return x, .17
def chicken_call(rng, i):
    x = np.zeros(count((.42, .8, 1.05)[i])); notes = ((0, .19), (0, .2, .34, .56), (0, .19, .36))[i]
    for k, at in enumerate(notes): p = 520 * (1 + .06 * k) * rng.uniform(.97, 1.03); put(x, shaped(voice(rng, .1, ((0, p * .8), (.3, p), (1, p * .7)), ((0, (900, 1900)), (1, (700, 1500))), (0, 0), .02), ((0, .1), (.12, 1), (.5, .5), (1, 0))), at)
    if i == 2: put(x, shaped(voice(rng, .46, ((0, 560), (.25, 900), (1, 640)), ((0, (1000, 2100)), (.4, (1400, 2700)), (1, (1000, 2000))), (17, .03), .02), ((0, .1), (.15, 1), (.7, .7), (1, 0))), .55, 1.1)
    return x, .14
def hoof(rng, i): return blow(rng, "earth", .13, .55, .3) + .5 * blow(rng, "wood", .13, .35, .5), .09

def spring(rng, i):
    """A clack, then a tight coil that wobbles as it settles; stronger springs start higher and swing longer."""
    n = .55 + .15 * i; t = clock(n); f = (150 + 45 * i) * (1 + .5 * np.exp(-t / .05) + .16 * np.exp(-t / (.16 + .05 * i)) * np.sin(2 * np.pi * (13 + i) * t)); p = 2 * np.pi * np.cumsum(f) / RATE
    x = (np.sin(p) + .5 * np.sin(2.76 * p) * np.exp(-t / .12) + .3 * np.sin(5.4 * p) * np.exp(-t / .06)) * fade(n, .12 + .04 * i, .002) * (.7 + .3 * np.cos(2 * np.pi * (13 + i) * t)); put(x, blow(rng, "metal", .1, .8), 0, .35); return x, .16 + .015 * i
# Five notes that fit together in any order: C D E G A.
NOTES = (523.25, 587.33, 659.26, 783.99, 880.0)
def chime_wood(rng, f): return ring(rng, .5, [f / 2, f * 2, f * 5.02], .11) + .25 * noise(rng, .5, 700, 3000) * fade(.5, .006), .16
def chime_stone(rng, f): return ring(rng, .22, [f, f * 2.76, f * 4.1], .028) + .5 * noise(rng, .22, 1800, 6000) * fade(.22, .005), .14
def chime_metal(rng, f): return ring(rng, 1.4, [f, f * 2, f * 2.99, f * 4.17, f * 5.43], .42) * fade(1.4, 1.2, .001) + .12 * noise(rng, 1.4, 3000, 7000) * fade(1.4, .004), .13
def chime_glass(rng, f): return ring(rng, 1.0, [f * 2, f * 4.02, f * 6.4], .28), .11
def chime_slime(rng, f):
    t = clock(.5); bend = f / 2 * (1 + .55 * np.exp(-t / .035) + .05 * np.sin(2 * np.pi * 11 * t) * np.exp(-t / .2)); w = np.sin(2 * np.pi * np.cumsum(bend) / RATE)
    return (w + .3 * np.sin(2 * np.pi * np.cumsum(bend * 2) / RATE)) * fade(.5, .13, .004), .17

def drops(rng, x, n, seconds, low, high, long, loud):
    """Single drops over a rush of them, going round the seam of a loop."""
    for _ in range(n): f = rng.uniform(low, high); put(x, noise(rng, .03, f, f * 1.7) * fade(.03, long, .0008), rng.random() * seconds, loud * rng.uniform(.3, 1), True)
def swelling(rng, seconds, least, waves=(1, 2, 3)):
    """Slow gusts that end as they began."""
    t = clock(seconds) / seconds; g = sum(np.sin(2 * np.pi * (k * t + rng.random())) / k for k in waves); g = (g - g.min()) / (g.max() - g.min()); return least + (1 - least) * g
def rain(rng): x = (noise(rng, 5.0, 700, 6500) + .35 * noise(rng, 5.0, 150, 700)) * swelling(rng, 5.0, .85); drops(rng, x, 420, 5.0, 1200, 4200, .004, .8); return x, .11
def rain_water(rng):
    x = noise(rng, 5.0, 1800, 7300) * swelling(rng, 5.0, .85)
    for _ in range(260): f = rng.uniform(900, 2600); put(x, chirp(.035, f, f * rng.uniform(1.3, 1.8), .008), rng.random() * 5, rng.uniform(.1, .5), True)
    return x, .1
def rain_inside(rng): return band(noise(rng, 5.0, 90, 620), 60, 520) * swelling(rng, 5.0, .85), .1
def rain_roof(rng): x = .25 * noise(rng, 4.0, 250, 1500); drops(rng, x, 330, 4.0, 380, 1300, .009, 1.1); return x, .1
def wind(rng):
    x = np.zeros(count(6.0))
    for a, b, least in ((90, 260, .3), (220, 520, .1), (480, 900, 0)): x += noise(rng, 6.0, a, b) * swelling(rng, 6.0, least) / (1 + a / 400)
    return x, .11
def sand_wind(rng): return .8 * noise(rng, 6.0, 140, 600) * swelling(rng, 6.0, .3) + .7 * noise(rng, 6.0, 2200, 6800) * swelling(rng, 6.0, .15) ** 1.5, .12
def crickets(rng):
    x = .02 * noise(rng, 6.0, 1500, 5000)
    for pitch, every, start, loud in ((4150, 1.0, .1, 1), (3720, 1.5, .55, .6), (4480, .75, .3, .35)):
        for i in range(round(6 / every)):
            for k in range(4): t = clock(.032); put(x, np.sin(2 * np.pi * pitch * t) * np.sin(np.pi * t / .032) ** 2, start + i * every + k * .046 + rng.uniform(-.012, .012), loud * rng.uniform(.8, 1), True)
    return x, .07
def rolling(rng, n, knocks, top, first):
    """Thunder: many low knocks that run into each other."""
    x = np.zeros(count(n))
    for k in range(knocks): at = first + (n - 1.6) * rng.random() ** 1.4; put(x, noise(rng, 1.3, 25, top * rng.uniform(.6, 1)) * fade(1.3, rng.uniform(.18, .4), .05), at, rng.uniform(.4, 1) * (1 - .6 * at / n))
    return x * np.interp(np.linspace(0, 1, len(x)), (0, .05, .5, 1), (0 if first else 1, 1, .7, 0))
def thunder_near(rng):
    x = rolling(rng, 4.5, 16, 420, 0); put(x, noise(rng, .5, 300, 6000) * fade(.5, .05), 0, 2.2); put(x, thump(1.4, 120, 30, .35), .01, 2.4)
    for _ in range(9): put(x, noise(rng, .12, 500, 5000) * fade(.12, .02), rng.random() * .5, rng.uniform(.3, 1)); 
    return x, .42
def thunder_far1(rng): return rolling(rng, 4.6, 13, 190, .1), .2
def thunder_far2(rng): return rolling(rng, 3.8, 9, 150, .15), .18
def bird(rng, i):
    x = np.zeros(count((.75, .55, 1.0)[i])); notes = (((0, 2900, 3600), (.13, 3500, 2700), (.27, 2900, 3700), (.41, 3300, 2500)), ((0, 4300, 3600), (.1, 4300, 3600), (.2, 4300, 3500), (.3, 4200, 3300)), ((0, 2300, 2500), (.3, 2900, 2700), (.56, 2300, 1900)))[i]
    for at, a, b in notes: n = (.1, .07, .22)[i]; t = clock(n); f = a * (b / a) ** (t / n); put(x, np.sin(2 * np.pi * np.cumsum(f * (1 + .01 * np.sin(2 * np.pi * 30 * t))) / RATE) * np.sin(np.pi * t / n) ** .8, at, rng.uniform(.8, 1))
    return x, .08

ALONE = (rain, rain_water, rain_inside, rain_roof, wind, sand_wind, crickets, thunder_near, thunder_far1, thunder_far2, land_soft, land_hard, land_sand, tree_creak, trunk_crash, leaves_rush, swing_light, swing_heavy, pickup, click, chest_open, chest_close, explosion, press, fuse, cog, water, lava)
def build():
    made = {f.__name__: f for f in ALONE}
    for m in MATERIAL:
        for kind, f in (("dig", dig), ("break", broken), ("place", place), ("step1", step), ("step2", step), ("step3", step)): made[f"{m}_{kind}"] = lambda rng, m=m, f=f: f(m, rng)
    for i in range(4): made[f"spring_{i + 1}"] = lambda rng, i=i: spring(rng, i)
    for i in range(3): made[f"bird_{i + 1}"] = lambda rng, i=i: bird(rng, i)
    for f in (chime_wood, chime_stone, chime_metal, chime_glass, chime_slime):
        for i, pitch in enumerate(NOTES): made[f"{f.__name__}_{i + 1}"] = lambda rng, f=f, pitch=pitch: f(rng, pitch)
    for i in range(3):
        for f in (cow_call, sheep_call, pig_call, chicken_call): made[f"{f.__name__}{i + 1}"] = lambda rng, f=f, i=i: f(rng, i)
        made[f"hoof_{i + 1}"] = lambda rng, i=i: hoof(rng, i)
    return {name: finish(*f(np.random.default_rng(zlib.crc32(name.encode()))), name in LOOPS) for name, f in sorted(made.items())}
def read(path):
    with wave.open(str(path)) as w: return np.frombuffer(w.readframes(w.getnframes()), "<i2")
def main():
    made = build(); files = {p.stem for p in OUT.glob("*.wav")}
    if "--check" in sys.argv:
        # One rounding step of difference is allowed: other processors may add up in another order.
        bad = sorted(files ^ made.keys()) + [n for n in made if n in files and (len(made[n]) != len(read(OUT / f"{n}.wav")) or np.abs(made[n].astype(int) - read(OUT / f"{n}.wav")).max() > 32)]
        print("different: " + ", ".join(bad) if bad else f"{len(made)} sounds are as this script makes them"); return bool(bad)
    OUT.mkdir(parents=True, exist_ok=True)
    for name, x in made.items():
        with wave.open(str(OUT / f"{name}.wav"), "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes(x.tobytes())
    print(f"{len(made)} sounds, {sum(map(len, made.values())) / RATE:.1f} s"); return 0
if __name__ == "__main__": sys.exit(main())
