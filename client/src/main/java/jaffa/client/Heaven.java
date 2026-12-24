package jaffa.client;

import static org.lwjgl.opengl.GL33C.*;
import jaffa.core.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** Draws the sky, tells the land how it is lit, and lets rain, snow and dust fly. What there is to show comes from {@link Sky}. */
final class Heaven {
    /** How the sky looks at one moment. @param bands colours from the horizon up @param sun colour of the light outside @param glow share of twilight @param stars how bright */
    record Look(float[][] bands, float[] sun, double glow, double stars) {}
    // From the horizon up. Day comes from the land instead, see Biome.
    private static final float[][] DAWN = rgb(0xF7C48A, 0xE79A9C, 0xA08CC2, 0x5470B4), DUSK = rgb(0xF4A552, 0xDD7458, 0x91608F, 0x3D3667), NIGHT = rgb(0x222A46, 0x182038, 0x0F152B, 0x080B1A);
    private static final float[] DAWN_SUN = {.86f, .74f, .70f}, DUSK_SUN = {.90f, .70f, .56f}, NIGHT_SUN = {.46f, .56f, .78f};
    private static final float TILT = .34f, BOX = 32, TALL = 22;

    /** @param clouds 0 for a clear sky to 1 for a closed one */
    static Look look(double time, double clouds, float[] high, float[] low) {
        double[] s = Sky.shares(time); boolean morning = time < Sky.DAY / 2.0; float[][] bands = new float[4][3], glow = morning ? DAWN : DUSK; float[] sun = new float[3], warm = morning ? DAWN_SUN : DUSK_SUN;
        for (int c = 0; c < 3; c++) {
            sun[c] = (float) (s[0] + s[1] * warm[c] + s[2] * NIGHT_SUN[c]);
            for (int b = 0; b < 4; b++) { double up = new double[]{0, .3, .72, 1}[b]; bands[b][c] = (float) (s[0] * (low[c] + (high[c] - low[c]) * up) + s[1] * glow[b][c] + s[2] * NIGHT[b][c]); }
        }
        // Clouds take the colour out and some of the light away.
        for (float[] b : bands) grey(b, clouds * .75, 1 - clouds * .3);
        grey(sun, clouds * .7, 1 - clouds * .25);
        return new Look(bands, sun, s[1] * (1 - clouds), Math.max(0, s[2] - .15) / .85 * (1 - clouds));
    }
    private static void grey(float[] c, double much, double dark) { double g = brightness(c); for (int i = 0; i < 3; i++) c[i] = (float) ((c[i] + (g - c[i]) * much) * dark); }
    static double brightness(float[] c) { return c[0] * .3 + c[1] * .59 + c[2] * .11; }
    /** Where the sun stands, seen from the ground: up in the east (x), over the south (z), down in the west. */
    static float[] sunAt(double time) { double a = (time / Sky.DAY - .25) * 2 * Math.PI, n = Math.sqrt(1 + TILT * TILT); return new float[]{(float) Math.cos(a), (float) (Math.sin(a) / n), (float) (Math.sin(a) * TILT / n)}; }

    private final Shader shader = new Shader("screen.vert", "sky.frag");
    private final int lamps = lamps(), vao = glGenVertexArrays(), vbo = glGenBuffers();
    private Sky sky; private Look look; private float[] rain = new float[4], front = new float[4], sun; private double clouds, clock; private float eye;

    Heaven() {
        glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glEnableVertexAttribArray(0); glVertexAttribPointer(0, 3, GL_FLOAT, false, 28, 0); glEnableVertexAttribArray(1); glVertexAttribPointer(1, 4, GL_FLOAT, false, 28, 12);
    }
    private static int lamps() {
        int id = glGenTextures(); glBindTexture(GL_TEXTURE_2D_ARRAY, id); glTexImage3D(GL_TEXTURE_2D_ARRAY, 0, GL_RGBA8, 32, 32, 2, 0, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, (int[]) null);
        String[] names = {"sun", "moon"};
        for (int i = 0; i < 2; i++) try (InputStream in = Heaven.class.getResourceAsStream("/textures/" + names[i] + ".png")) {
            BufferedImage img = ImageIO.read(in); glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, i, 32, 32, 1, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, img.getRGB(0, 0, 32, 32, null, 0, 32));
        } catch (IOException e) { throw new UncheckedIOException(e); }
        glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        return id;
    }

    /** Firelight on the sky, from the horizon up. */
    private static final float[][] FLASH = rgb(0xFFD57C, 0xFFB866, 0xF79A55, 0xDC7446);
    /** A flash lights everything up for a moment. Blue goes first and comes back last, else the sky would turn grey on the way. */
    static Look lit(Look l, double flash) {
        if (flash <= 0) return l; float k = (float) flash; float[][] b = new float[4][3]; float[] s = new float[3], hot = {1.25f, 1.1f, .85f};
        for (int c = 0; c < 3; c++) { float much = c == 2 ? 1 - (1 - k) * (1 - k) * (1 - k) : k; s[c] = l.sun[c] + (hot[c] - l.sun[c]) * k; for (int i = 0; i < 4; i++) b[i][c] = l.bands[i][c] + (FLASH[i][c] - l.bands[i][c]) * much; }
        return new Look(b, s, l.glow, l.stars * (1 - k));
    }
    /** Moves the sky on. High and low are the colours of a day sky over this land. */
    void update(ClientWorld cw, double x, double y, double z, float[] high, float[] low, double dt) {
        sky = cw.sky; sky.run(dt); clock += dt; eye = (float) y;
        clouds = sky.clouds(x, z); look = lit(look(sky.time, clouds, high, low), cw.stars.flash()); sun = sunAt(sky.time);
        Sky.Storm s = sky.storm; if (s == null) { rain[3] = 0; return; }
        float[] c = colour(Sky.falls(biome(cw.world, (int) Math.floor(x), (int) Math.floor(z)))); double[] day = Sky.shares(sky.time); float k = rain[3] == 0 || dt == 0 ? 1 : (float) (1 - Math.exp(-dt * .7));
        for (int i = 0; i < 3; i++) { float to = c[i] * (float) (day[0] + day[1] * (i == 2 ? .72 : .66) + day[2] * (i == 2 ? .34 : .24)); rain[i] += (to - rain[i]) * k; }
        rain[3] = Math.max(1e-3f, (float) sky.strength); front = new float[]{(float) s.dx(), (float) s.dz(), (float) s.behind(x, z), (float) s.length()};
    }
    private static float[] colour(Sky.Falls f) { return rgb(f == Sky.Falls.RAIN ? 0x4A5562 : f == Sky.Falls.SNOW ? 0xA9B4C2 : 0xB79A6C)[0]; }
    private static Biome biome(World w, int x, int z) { Chunk c = w.chunkAt(x, z); return c == null ? Biome.PLAINS : Biome.of(c.biomes[(z & 15) << 4 | x & 15]); }

    private Shader common(Shader s, float[] inside) {
        for (int i = 0; i < 4; i++) s.set("uBand[" + i + "]", look.bands[i]);
        s.set("uSunDir", sun).set("uGlow", (float) look.glow).set("uRain", rain[0], rain[1], rain[2], rain[3]).set("uFront", front[0], front[1], front[2], front[3]).set("uEyeY", eye).set("uUnder", inside != null);
        if (inside != null) s.set("uFogColour", inside[0] * dim(), inside[1] * dim(), inside[2] * dim());
        return s;
    }
    /** Colours of the sky, the hour and the rain, for something drawn into the haze. */
    Shader tint(Shader s) { return common(s, null); }
    private float dim() { return (float) Math.max(.35, brightness(look.sun)); }
    /** Fills the picture with sky, or with one colour for someone in water. */
    void sky(Matrix4f viewProj, float[] inside, int emptyVao) {
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D_ARRAY, lamps); double n = Math.sqrt(1 + TILT * TILT);
        common(shader.use(), inside).set("uInvViewProj", new Matrix4f(viewProj).invert()).set("uAcross", 0, (float) (-TILT / n), (float) (1 / n)).set("uStars", (float) look.stars).set("uClear", (float) (1 - clouds)).set("uTurned", (float) (sky.time / Sky.DAY * 2 * Math.PI));
        glBindVertexArray(emptyVao); glDrawArrays(GL_TRIANGLES, 0, 3);
    }
    /** Lights the land. The meshes stay as they are; only this changes over the day. */
    void light(Shader world, float[] inside) { common(world, inside).set("uSun", look.sun).set("uFlat", (float) clouds).set("uCool", cool(sky.time, clouds)); sides(world, shades(sky.time, clouds)); }
    /** A colour out here, in the light there is now. */
    float[] lit(float[] c) { return new float[]{c[0] * look.sun[0], c[1] * look.sun[1], c[2] * look.sun[2]}; }
    /** For things shown on the screen itself, which are always in plain light. */
    static void indoors(Shader world) { world.set("uSun", 1, 1, 1).set("uFlat", 0).set("uRain", 0, 0, 0, 0).set("uCool", 0); sides(world, Mesher.SHADE); }

    private static double smooth(double from, double to, double v) { double t = Math.max(0, Math.min(1, (v - from) / (to - from))); return t * t * (3 - 2 * t); }
    /** Shade of the six faces, in the order of the {@link Mesher}: the sun's side is light, and at night a little the moon's. It moves with the clock and never jumps. */
    static float[] shades(double time, double clouds) {
        float[] s = sunAt(time); double much = (smooth(-.12, .1, s[1]) - .35 * smooth(.05, .35, -s[1])) * (1 - clouds), x = s[0] * much, z = s[2] * much;
        return new float[]{1, .5f, side(.79, z), side(.79, -z), side(.65, x), side(.65, -x)};
    }
    private static float side(double base, double to) { return (float) (base + to * (to > 0 ? .24 : .13)); }
    /** Shade is bluest by day; the light of night is blue as it is. */
    static float cool(double time, double clouds) { return (float) ((1 - .65 * Sky.shares(time)[2]) * (1 - .7 * clouds)); }
    private static final String[] SIDES = java.util.stream.IntStream.range(0, 16).mapToObj(i -> "uSide[" + i + "]").toArray(String[]::new);
    /** Meshes hold the shade of {@link Mesher#SHADE}; the shader changes it by these factors. Slopes, from 8 on, look up and a little to one side. */
    static float factor(float[] now, int look) { return look < 6 ? now[look] / Mesher.SHADE[look] : look > 7 && look < 12 ? 1 + .4f * (now[look - 6] - now[look - 6 ^ 1]) : 1; }
    private static void sides(Shader world, float[] now) { for (int i = 0; i < 16; i++) world.set(SIDES[i], factor(now, i)); turning(world, now); }
    /** The same for parts that turn. */
    static void turning(Shader world, float[] now) { world.set("uPlus", now[4], now[0], now[2]).set("uMinus", now[5], now[1], now[3]); }

    // ---- rain, snow and dust ----

    private float[] data = new float[7 * 6 * 1024]; private int used;
    private final Map<Long, Integer> floors = new HashMap<>(); private double floorsAt = -9;
    private int floor(World w, int x, int z) { return floors.computeIfAbsent(Chunk.key(x, z), k -> Sky.floor(w, x, z)); }
    private static double speck(int i, int n) { long h = (i * 0x9E3779B97F4A7C15L) ^ (n * 0xC2B2AE3D27D4EB4FL); h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L; h = (h ^ h >>> 27) * 0x94D049BB133111EBL; return ((h ^ h >>> 31) >>> 11) * 0x1p-53; }
    /** The place nearest to the eye among those a box apart, so that falling things stay put in the world while the player walks. */
    private static double near(double p, double eye, double box) { double d = (p - eye) / box; return eye + (d - Math.floor(d) - .5) * box; }

    /** Streaks fly only where nothing is above them, so they come in through a hole in a roof. */
    void fall(World w, Shader flat, Matrix4f viewProj, double ex, double ey, double ez) {
        double hard = sky.rain(ex, ez); if (hard <= .01) return;
        if (clock - floorsAt > .4) { floors.clear(); floorsAt = clock; }
        used = 0; Sky.Storm s = sky.storm; int px = (int) Math.floor(ex), pz = (int) Math.floor(ez); EnumSet<Sky.Falls> about = EnumSet.noneOf(Sky.Falls.class);
        for (int dz = -16; dz <= 16; dz += 8) for (int dx = -16; dx <= 16; dx += 8) about.add(Sky.falls(biome(w, px + dx, pz + dz)));
        double lit = Math.max(.45, brightness(look.sun));
        for (Sky.Falls kind : about) {
            boolean snow = kind == Sky.Falls.SNOW, dust = kind == Sky.Falls.WIND;
            double wind = snow ? 1.6 : dust ? 17 : 5.5, down = snow ? 2.6 : dust ? .7 : 24, vx = s.dx() * wind, vz = s.dz() * wind, v = Math.sqrt(wind * wind + down * down);
            double length = snow ? .12 : dust ? .7 : .95, wide = snow ? .06 : dust ? .02 : .016; float[] c = snow ? new float[]{.95f, .97f, 1} : dust ? new float[]{.88f, .76f, .54f} : new float[]{.72f, .80f, .92f};
            int n = (int) ((snow ? 900 : dust ? 450 : 1000) * hard);
            for (int i = 0; i < n; i++) {
                double sway = snow ? Math.sin(clock * 1.3 + i) * .35 : 0, x = near(speck(i, 1) * BOX + vx * clock + sway, ex, BOX), y = near(speck(i, 2) * TALL - down * clock, ey, TALL), z = near(speck(i, 3) * BOX + vz * clock, ez, BOX);
                int cx = (int) Math.floor(x), cz = (int) Math.floor(z); if (y < floor(w, cx, cz) || Sky.falls(biome(w, cx, cz)) != kind) continue;
                double rx = x - ex, ry = y - ey, rz = z - ez, far = Math.sqrt(rx * rx + ry * ry + rz * rz); if (far < 2) continue;
                // A thin card along the way it flies, turned to the eye.
                double ax = vx / v, ay = -down / v, az = vz / v, bx = ay * rz - az * ry, by = az * rx - ax * rz, bz = ax * ry - ay * rx, b = Math.sqrt(bx * bx + by * by + bz * bz); if (b < 1e-4) continue;
                double k = wide / b * (.6 + far * .08), alpha = (snow ? .95 : dust ? .5 : .5) * Math.min(1, (BOX / 2 - Math.min(far, BOX / 2)) / 4);
                card(rx - bx * k, ry - by * k, rz - bz * k, 2 * bx * k, 2 * by * k, 2 * bz * k, -ax * length, -ay * length, -az * length, c, lit, alpha);
            }
        }
        if (about.contains(Sky.Falls.RAIN)) splashes(w, ex, ey, ez, hard, lit);
        if (used == 0) return;
        flat.use().set("uMatrix", viewProj); glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, Arrays.copyOf(data, used), GL_STREAM_DRAW); glDrawArrays(GL_TRIANGLES, 0, used / 7);
    }
    /** Square rings that widen on water, and small drops that jump from the ground. */
    private void splashes(World w, double ex, double ey, double ez, double hard, double lit) {
        float[] c = {.80f, .88f, .97f};
        for (int i = 0; i < 260 * hard; i++) {
            double t = clock / .55 + speck(i, 4); int round = (int) Math.floor(t); double age = t - round, x = near(speck(i, round * 2 + 5) * 24, ex, 24), z = near(speck(i, round * 2 + 6) * 24, ez, 24);
            int cx = (int) Math.floor(x), cz = (int) Math.floor(z), y = floor(w, cx, cz); if (y <= 0 || y >= Chunk.HEIGHT || Math.abs(y - ey) > 16 || Sky.falls(biome(w, cx, cz)) != Sky.Falls.RAIN) continue;
            Block on = w.get(cx, y - 1, cz); double rx = x - ex, rz = z - ez;
            if (on.fluid() == Block.WATER) {
                double r = .06 + age * .3, edge = .035, ry = y - 1 + on.surface() + .015 - ey, a = (1 - age) * .75;
                card(rx - r, ry, rz - r, 2 * r, 0, 0, 0, 0, edge, c, lit, a); card(rx - r, ry, rz + r - edge, 2 * r, 0, 0, 0, 0, edge, c, lit, a);
                card(rx - r, ry, rz - r, edge, 0, 0, 0, 0, 2 * r, c, lit, a); card(rx + r - edge, ry, rz - r, edge, 0, 0, 0, 0, 2 * r, c, lit, a);
            } else if (!on.liquid() && age < .5 && w.shape(cx, y - 1, cz) == 0) {
                double h = age * (1 - age * 2) * .9, len = Math.hypot(rx, rz) + 1e-6, sx = -rz / len, sz = rx / len, e = .028;
                for (int side = -1; side <= 1; side += 2) { double o = side * (.05 + age * .3); card(rx + sx * o, y + h - ey, rz + sz * o, sx * e, 0, sz * e, 0, e, 0, c, lit, .7); }
            }
        }
    }
    /** A four-sided card from a corner and two edges, relative to the eye. */
    private void card(double x, double y, double z, double ux, double uy, double uz, double vx, double vy, double vz, float[] c, double lit, double alpha) {
        if (used + 42 > data.length) data = Arrays.copyOf(data, data.length * 2);
        for (int k : new int[]{0, 1, 3, 0, 3, 2}) {
            int u = k & 1, v = k >> 1; data[used++] = (float) (x + ux * u + vx * v); data[used++] = (float) (y + uy * u + vy * v); data[used++] = (float) (z + uz * u + vz * v);
            for (float p : c) data[used++] = (float) (p * lit); data[used++] = (float) alpha;
        }
    }
    private static float[][] rgb(int... all) { float[][] out = new float[all.length][]; for (int i = 0; i < all.length; i++) out[i] = new float[]{(all[i] >> 16 & 255) / 255f, (all[i] >> 8 & 255) / 255f, (all[i] & 255) / 255f}; return out; }
}
