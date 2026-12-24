package jaffa.client;

import jaffa.core.*;
import java.util.*;
import java.util.Random;
import java.util.function.IntConsumer;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/** What is seen of falling stars: the streak, the flash, the late thud, smoke over the spot and sparks from hot stone. */
final class FallingStars {
    /** Blocks a second that the thud travels. */
    static final double SOUND = 75;
    private static final double FLIGHT = Stars.FLIGHT / (double) Rules.TICKS_PER_SECOND, SMOKE = Stars.SMOKE / (double) Rules.TICKS_PER_SECOND, HIGH = 330, WIDE = 420, SMOKE_TOP = 64;
    private static final int PUFFS = 38;
    static final class Seen { double x, y, z, from, age, sinceHit = 99; boolean landed, thudded; }
    interface Sparks { void at(double x, double y, double z); }

    final Map<Integer, Seen> seen = new HashMap<>(); private double sparkWait; private final Random random = new Random();

    void hear(ToClient.Star m) {
        Seen s = seen.get(m.id()); boolean fresh = s == null; if (fresh) { s = new Seen(); seen.put(m.id(), s); }
        s.x = m.x() + .5; s.y = m.y() + 1; s.z = m.z() + .5; s.from = m.from(); s.age = m.age();
        // Who joins later sees the smoke, but not the hit.
        if (m.landed() && !s.landed) { s.landed = true; boolean late = m.age() > FLIGHT + 1; s.sinceHit = late ? 99 : 0; s.thudded = late; }
    }
    /** Runs on, and returns how hard the ground shakes from a thud that arrives just now, or 0. */
    double run(double dt, double x, double z) {
        double shake = 0;
        for (Iterator<Seen> it = seen.values().iterator(); it.hasNext(); ) {
            Seen s = it.next(); s.age += dt; s.sinceHit += dt; double far = Math.sqrt((s.x - x) * (s.x - x) + (s.z - z) * (s.z - z));
            if (s.landed && !s.thudded && s.sinceHit >= far / SOUND) { s.thudded = true; shake = Math.max(shake, .55 * Math.max(0, 1 - far / 600)); }
            if (s.landed ? s.age > FLIGHT + SMOKE : s.age > FLIGHT + 1) it.remove(); // one that never landed burnt up
        }
        return shake;
    }
    /** Size of a puff that high up: thin between the stones, and small near the eye, so that whoever stands in the crater sees them. */
    static double puff(double up, double far) { return (.7 + 2.6 * Math.min(1, up / 10) + up * .12) * Math.max(.15, Math.min(1, (far - 1) / 9)); }
    /** How bright the flash of a hit is, 0 to 1. */
    double flash() { double f = 0; for (Seen s : seen.values()) if (s.sinceHit < 1.2) f = Math.max(f, Math.pow(1 - s.sinceHit / 1.2, 2)); return f; }
    /** Where the head of the streak is, seen from the ground it falls to; it comes in flat and fast. */
    static double[] head(Seen s) { double k = Math.max(0, 1 - s.age / FLIGHT); return new double[]{s.x + Math.cos(s.from) * WIDE * k, s.y + HIGH * k * (.55 + .45 * k), s.z + Math.sin(s.from) * WIDE * k}; }

    /** Hot stones close by throw a spark now and then. */
    void sparks(World w, double x, double y, double z, double dt, Sparks out) {
        if ((sparkWait -= dt) > 0) return; sparkWait = .12;
        for (Seen s : seen.values()) {
            if (!s.landed || Math.abs(s.x - x) > 40 || Math.abs(s.z - z) > 40) continue;
            int bx = (int) Math.floor(s.x) + random.nextInt(3) - 1, bz = (int) Math.floor(s.z) + random.nextInt(3) - 1;
            for (int by = (int) s.y + 1; by > s.y - 7; by--) { Block b = w.get(bx, by, bz); if (b == Block.AIR) continue; if (b == Block.HOT_METEOR) out.at(bx + .5, by + 1, bz + .5); break; }
        }
    }

    /**
     * Draws streaks and smoke with the pictures in Textures.STARS, as cards that face the eye. No mesh is made for them.
     * They show from further off than the land does, so the shader's fog is set far away; the caller puts it back.
     */
    void draw(Shader world, IntConsumer card, double ex, double ey, double ez, double reach) {
        if (seen.isEmpty()) return;
        world.set("uFog", 1e5f, 2e5f);
        for (Seen s : seen.values()) {
            if (!s.landed && s.age < FLIGHT) {
                double[] h = head(s); Seen before = new Seen(); before.x = s.x; before.y = s.y; before.z = s.z; before.from = s.from; before.age = s.age - .05; double[] b = head(before);
                Vector3f at = new Vector3f((float) (h[0] - ex), (float) (h[1] - ey), (float) (h[2] - ez)), back = new Vector3f((float) (b[0] - h[0]), (float) (b[1] - h[1]), (float) (b[2] - h[2])).normalize();
                float far = at.length(), near = (float) Math.min(1, reach * 1.6 / far); at.mul(near); float tail = (float) (300 * near * Math.min(1, s.age)), wide = 17 * near;
                // The picture's right end is the head, and its front looks at the eye.
                Vector3f ahead = new Vector3f(back).negate(), side = new Vector3f(ahead).cross(at).normalize(), face = new Vector3f(ahead).cross(side); if (!side.isFinite()) continue;
                world.set("uLit", 1, 1).set("uFlash", .55f).set("uScale", 1).set("uTurn", new Matrix3f(ahead.mul(tail), side.mul(wide), face)).set("uOffset", at.x + back.x * tail / 2, at.y + back.y * tail / 2, at.z + back.z * tail / 2); card.accept(0);
            }
            if (s.landed) {
                world.set("uFlash", 0); double left = Math.min(1, (FLIGHT + SMOKE - s.age) / 60), grown = Math.min(SMOKE_TOP, s.sinceHit > 90 ? SMOKE_TOP : s.sinceHit * 3.2);
                for (int i = 0; i < PUFFS; i++) {
                    double way = (i / (double) PUFFS + s.age * .035) % 1, up = way * SMOKE_TOP; if (up > grown || (i * 7 % PUFFS) / (double) PUFFS > left) continue;
                    double x = s.x + up * .28 + Math.sin(i * 2.4 + way * 5) * (.6 + up * .05) - ex, y = s.y - 2 + up - ey, z = s.z + up * .12 + Math.cos(i * 1.7 + way * 4) * (.6 + up * .05) - ez, far = Math.sqrt(x * x + y * y + z * z), near = Math.min(1, reach * 1.6 / far);
                    if (far < 1.5) continue;
                    double glow = Math.max(0, 1 - up / 9) * Math.max(0, Math.min(1, (420 - s.age) / 120));
                    world.set("uLit", 1, (float) glow).set("uScale", (float) (puff(up, far) * near)).set("uTurn", new Matrix3f().rotateY((float) Math.atan2(-x, -z))).set("uOffset", (float) (x * near), (float) (y * near), (float) (z * near)); card.accept(1 + Math.min(3, (int) (way * 4)));
                }
            }
        }
        world.set("uFlash", 0).set("uScale", 1).set("uTurn", new Matrix3f()).set("uLit", -1, 0);
    }
}
