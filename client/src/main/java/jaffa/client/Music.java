package jaffa.client;

import jaffa.core.*;
import java.util.*;
import org.joml.Matrix3d;
import org.joml.Vector3d;

/** Peg drums and the chimes beside them. Where a drum stands follows from the clock and the speed of its shaft alone, so drums on one shaft stay in time for ever.
 *  A peg plucks when it passes the chime: one above plays a quarter turn away from one at the side, one on the far side half a turn. */
final class Music {
    static final List<String> VOICES = List.of("wood", "stone", "metal", "glass", "slime");
    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final double STEP = 360.0 / Tune.STEPS, HEARD = 32;
    /** Radius of the drum and room between two notes, in blocks. */
    static final float RADIUS = 6.6f / 16, APART = 2.6f / 16;

    /** Tunes by place, as the server tells them. */
    final Map<Long, Tune> tunes = new HashMap<>();
    /** When each tongue of a chime was plucked last. */
    private final Map<Long, double[]> plucked = new HashMap<>(); private double last = -1;
    /** The hole pointed at, or null. note is -1 on the flat ends, where the drum is turned by hand. */
    record Hole(int x, int y, int z, int step, int note) {}
    Hole aimed;

    /** How far a drum has turned, in degrees. The same rule as for every other part, see Renderer.part. */
    static double angle(double clock, float speed, int turn) { return clock * speed * 6 + turn * 90; }
    /** The step in front of something that lies in this direction from a drum at rest; it goes up while the drum turns the positive way. */
    static double step(int axis, double dx, double dy, double dz, double angle) {
        Vector3d v = new Matrix3d(Models.towards(axis)).transpose().transform(new Vector3d(dx, dy, dz)); return (Math.toDegrees(Math.atan2(v.z, v.x)) + angle) / STEP;
    }
    /** What a chime sounds like, from the block it stands on. */
    static String voice(Block under) {
        return switch (under) { case CONGEALED_SLIME, SLIME_DIRT, SLIMY_GRASS, SLIMY_LEAVES -> "slime"; default -> { String m = Sounds.material(under); yield VOICES.contains(m) && under != Block.AIR ? m : "wood"; } };
    }
    /** Earth, sand, leaves and air swallow half of it. */
    static double loud(Block under) { return under == Block.AIR || !voice(under).equals("slime") && !VOICES.contains(Sounds.material(under)) ? .45 : 1; }

    /** Plays what passed the chimes since the last call. */
    void play(ClientWorld cw, Player p, double clock, Cues.Output out) {
        double from = last; last = clock; if (from < 0 || clock <= from) return;
        int cx = (int) Math.floor(p.body.x) >> 4, cz = (int) Math.floor(p.body.z) >> 4;
        for (int zc = cz - 2; zc <= cz + 2; zc++) for (int xc = cx - 2; xc <= cx + 2; xc++) {
            var here = cw.machines.get(Chunk.key(xc, zc)); if (here == null) continue;
            for (var e : here.entrySet()) {
                ClientWorld.Machine m = e.getValue(); if (m.kind != Block.PEG_DRUM || m.speed == 0 || Math.abs(m.speed) > Tune.TOO_FAST) continue;
                int i = e.getKey(), x = (xc << 4) + (i & 15), y = i >> 8, z = (zc << 4) + (i >> 4 & 15); Tune t = tunes.get(Gears.key(x, y, z)); if (t == null || t.empty()) continue;
                if (Math.hypot(Math.hypot(x + .5 - p.body.x, z + .5 - p.body.z), y - p.body.y) > HEARD) continue;
                for (int[] s : SIDES) {
                    if (s[m.axis] != 0) continue; ClientWorld.Machine c = cw.machine(x + s[0], y + s[1], z + s[2]); if (c == null || c.kind != Block.CHIME || c.axis != m.axis) continue;
                    double a = step(m.axis, s[0], s[1], s[2], angle(from, m.speed, t.turn)), b = step(m.axis, s[0], s[1], s[2], angle(clock, m.speed, t.turn));
                    // Four at most, after a pause of the whole game.
                    if (b > a) for (long k = Math.max((long) Math.floor(a) + 1, (long) Math.floor(b) - 3); k <= Math.floor(b); k++) pluck(cw, t, (int) Math.floorMod(k, Tune.STEPS), x + s[0], y + s[1], z + s[2], clock, out);
                    else for (long k = Math.min((long) Math.ceil(a) - 1, (long) Math.ceil(b) + 3); k >= Math.ceil(b); k--) pluck(cw, t, (int) Math.floorMod(k, Tune.STEPS), x + s[0], y + s[1], z + s[2], clock, out);
                }
            }
        }
    }
    private void pluck(ClientWorld cw, Tune t, int step, int x, int y, int z, double clock, Cues.Output out) {
        Block under = cw.world.get(x, y - 1, z);
        for (int n = 0; n < Tune.NOTES; n++) if (t.has(step, n)) { plucked.computeIfAbsent(Gears.key(x, y, z), k -> new double[]{-9, -9, -9, -9, -9})[n] = clock; out.note("chime_" + voice(under) + "_" + (n + 1), x + .5, y + .5, z + .5, loud(under)); }
    }
    /** How far a tongue is bent now, in degrees. */
    double bent(int x, int y, int z, int note, double clock) {
        double[] at = plucked.get(Gears.key(x, y, z)); double t = at == null ? 9 : clock - at[note]; return t > 1 || t < 0 ? 0 : 16 * Math.exp(-6 * t) * Math.cos(45 * t);
    }

    /** The direction of a drum next to this place, or else the given one. */
    static int beside(ClientWorld cw, int x, int y, int z, int otherwise) { for (int[] s : SIDES) { ClientWorld.Machine m = cw.machine(x + s[0], y + s[1], z + s[2]); if (m != null && m.kind == Block.PEG_DRUM && s[m.axis] == 0) return m.axis; } return otherwise; }

    /** Which hole of a drum the player points at. */
    static Hole aim(Player p, World.Hit t, int axis, double angle) {
        if ((axis == 0 ? t.nx() : axis == 1 ? t.ny() : t.nz()) != 0) return new Hole(t.x(), t.y(), t.z(), 0, -1);
        Matrix3d back = new Matrix3d(Models.towards(axis)).rotateY(Math.toRadians(angle)).transpose();
        Vector3d o = back.transform(new Vector3d(p.body.x - t.x() - .5, p.eyeY() - t.y() - .5, p.body.z - t.z() - .5)), d = back.transform(new Vector3d(p.lookX(), p.lookY(), p.lookZ())), hit = back.transform(new Vector3d(t.px() - t.x() - .5, t.py() - t.y() - .5, t.pz() - t.z() - .5));
        double a = d.x * d.x + d.z * d.z, b = o.x * d.x + o.z * d.z, c = o.x * o.x + o.z * o.z - RADIUS * RADIUS, root = b * b - a * c;
        if (root > 0 && a > 1e-9) { double k = (-b - Math.sqrt(root)) / a; if (k > 0) hit = new Vector3d(o).fma(k, d); } // else it passes the drum at a corner of its cell
        int step = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(hit.z, hit.x)) / STEP), Tune.STEPS), note = (int) Math.max(0, Math.min(Tune.NOTES - 1, Math.round(hit.y / APART) + 2));
        return new Hole(t.x(), t.y(), t.z(), step, note);
    }
}
