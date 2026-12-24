package jaffa.client;

import jaffa.core.*;
import java.util.*;

/**
 * Rafts as ground for whoever stands on them. A deck holds only from above, like a thin floor: in the water nothing changes.
 * On a deck the player's speed is counted from the raft, which carries them along; into a block it never does.
 */
final class Decks {
    private static final double SINK = .05, FAR = 3, PART = .3;
    /** The rafts there are now. */
    Collection<Rafting.Craft> all = List.of();
    /** Number of the raft underfoot, or -1; and of the one left last. */
    private int on = -1, left = -1;
    private double lastX, lastY, lastZ;

    boolean standing() { return on >= 0; }
    private Rafting.Craft find(int id) { for (Rafting.Craft c : all) if (c.id == id) return c; return null; }
    private static double top(Rafting.Craft c) { return c.y() + Raft.DECK; }

    /** Moves whoever stands there as far as the raft went since the last frame. */
    void carry(World w, Body b) {
        Rafting.Craft c = find(on); if (c == null) { on = -1; return; }
        double dx = c.x() - lastX, dy = c.y() - lastY, dz = c.z() - lastZ, far = Math.sqrt(dx * dx + dy * dy + dz * dz); lastX = c.x(); lastY = c.y(); lastZ = c.z();
        if (far > FAR) { off(b); return; } int n = (int) Math.ceil(far / PART);
        for (int i = 0; i < n; i++) {
            double x = b.x, y = b.y, z = b.z;
            b.y += dy / n; if (b.collides(w)) { b.y = y; off(b); return; }
            b.x += dx / n; if (b.collides(w)) b.x = x;
            b.z += dz / n; if (b.collides(w)) b.z = z;
        }
    }
    /** From now on the speed is counted from the land again. */
    private void off(Body b) { Rafting.Craft c = find(on); left = on; on = -1; if (c != null) { b.vx += c.speedX(); b.vz += c.speedZ(); } }
    /** Got off the raft they rode, with its speed. */
    void hop(int id) { on = -1; left = id; }
    void forget() { on = left = -1; }
    /** Where the raft goes that somebody in the air has just jumped from, so that a jump in place ends on it; or null. */
    double[] below(Body b) { Rafting.Craft c = on < 0 ? find(left) : null; return c == null || !over(c, b.x, b.z, b) || b.y < top(c) ? null : new double[] { c.speedX(), c.speedZ() }; }

    private static boolean over(Rafting.Craft c, double x, double z, Body b) { double r = (Raft.WIDTH + b.width) / 2 - .02; return Math.abs(x - c.x()) < r && Math.abs(z - c.z()) < r; }
    /** After a move from this place: whether a deck was in the way down, or low enough to step onto. */
    void land(World w, Body b, double x, double y, double z, boolean stood) {
        Rafting.Craft best = null;
        for (Rafting.Craft c : all) {
            double d = top(c); if (b.y > d || best != null && d <= top(best)) continue;
            double t = y - b.y < 1e-9 ? 1 : Math.max(0, Math.min(1, (y - d) / (y - b.y)));
            if (y >= d - SINK && over(c, x + (b.x - x) * t, z + (b.z - z) * t, b) || stood && d - b.y <= Rules.PLAYER_STEP && over(c, b.x, b.z, b)) { double was = b.y; b.y = d; if (!b.collides(w)) best = c; b.y = was; }
        }
        if (best == null || best.id != on) { if (on >= 0) off(b); if (best == null) return; b.vx -= best.speedX(); b.vz -= best.speedZ(); }
        on = best.id; left = -1; lastX = best.x(); lastY = best.y(); lastZ = best.z(); b.y = top(best); b.vy = 0; b.onGround = true;
    }
}
