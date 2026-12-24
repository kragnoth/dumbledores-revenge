package jaffa.core;

import java.util.Random;

/** Seeded 3D gradient noise, roughly in -1..1. */
final class Noise {
    private final int[] p = new int[512];

    Noise(long seed) {
        Random r = new Random(seed);
        for (int i = 0; i < 256; i++) p[i] = i;
        for (int i = 255; i > 0; i--) { int j = r.nextInt(i + 1), t = p[i]; p[i] = p[j]; p[j] = t; }
        System.arraycopy(p, 0, p, 256, 256);
    }

    double at(double x, double y, double z) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
        x -= xi; y -= yi; z -= zi; xi &= 255; yi &= 255; zi &= 255;
        double u = fade(x), v = fade(y), w = fade(z);
        int a = p[xi] + yi, aa = p[a] + zi, ab = p[a + 1] + zi, b = p[xi + 1] + yi, ba = p[b] + zi, bb = p[b + 1] + zi;
        return lerp(w, lerp(v, lerp(u, grad(p[aa], x, y, z), grad(p[ba], x - 1, y, z)),
                               lerp(u, grad(p[ab], x, y - 1, z), grad(p[bb], x - 1, y - 1, z))),
                       lerp(v, lerp(u, grad(p[aa + 1], x, y, z - 1), grad(p[ba + 1], x - 1, y, z - 1)),
                               lerp(u, grad(p[ab + 1], x, y - 1, z - 1), grad(p[bb + 1], x - 1, y - 1, z - 1))));
    }

    double fractal(double x, double z, int octaves) {
        double sum = 0, amp = 1, total = 0;
        for (int i = 0; i < octaves; i++) { sum += amp * at(x, i * 17.3, z); total += amp; amp /= 2; x *= 2; z *= 2; }
        return sum / total;
    }

    private static double fade(double t) { return t * t * t * (t * (t * 6 - 15) + 10); }
    private static double lerp(double t, double a, double b) { return a + t * (b - a); }
    private static double grad(int h, double x, double y, double z) {
        h &= 15;
        double u = h < 8 ? x : y, v = h < 4 ? y : h == 12 || h == 14 ? x : z;
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }
}
