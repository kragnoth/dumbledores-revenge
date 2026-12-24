package jaffa.client;

import jaffa.core.*;
import java.util.*;

/** The rafts in view. The one the player rides is moved by {@link Player}, the others by what the server says. */
final class Rafting {
    static final class Craft {
        final int id; double x, y, z, yaw, px, py, pz, pyaw, age; int rider; Craft(int id) { this.id = id; }
        /** How far from the last place to this one it is drawn. The server speaks ten times a second. */
        private double part() { return Math.min(1, age * Rules.TICKS_PER_SECOND / 2); }
        double x() { return px + (x - px) * part(); } double y() { return py + (y - py) * part(); } double z() { return pz + (z - pz) * part(); }
        /** Blocks per second. Without news it lies still. */
        private double speed(double v) { return age > .25 ? 0 : Math.max(-8, Math.min(8, v)); }
        private double vx, vz; double speedX() { return speed(vx); } double speedZ() { return speed(vz); }
        void put(Raft r) { x = px = r.body.x; y = py = r.body.y; z = pz = r.body.z; yaw = pyaw = r.yaw; vx = r.body.vx; vz = r.body.vz; age = 0; }
        double yaw() { return pyaw + Math.IEEEremainder(yaw - pyaw, 360) * part(); }
    }
    final Map<Integer, Craft> all = new HashMap<>();
    /** The raft that this player just got on, or -1. */
    int boarded = -1;
    /** The raft that the server says this player is not on any more, or -1. */
    int lost = -1;

    void appear(ToClient.Raft r, int me) { Craft c = new Craft(r.id()); c.x = c.px = r.x(); c.y = c.py = r.y(); c.z = c.pz = r.z(); c.yaw = c.pyaw = r.yaw(); c.rider = r.rider(); all.put(c.id, c); if (c.rider == me) boarded = c.id; }
    void moved(ToClient.RaftMove r) { Craft c = all.get(r.id()); if (c == null) return; c.px = c.x(); c.py = c.y(); c.pz = c.z(); c.pyaw = c.yaw(); c.vx = (r.x() - c.x) * Rules.TICKS_PER_SECOND / 2; c.vz = (r.z() - c.z) * Rules.TICKS_PER_SECOND / 2; c.x = r.x(); c.y = r.y(); c.z = r.z(); c.yaw = r.yaw(); c.age = 0; }
    void rider(ToClient.RaftRider r, int me) { Craft c = all.get(r.id()); if (c == null) return; if (c.rider == me && r.rider() != me) lost = c.id; c.rider = r.rider(); if (c.rider == me) boarded = c.id; }
    void gone(int id) { all.remove(id); }

    /** The nearest raft that the player looks at, closer than this; not the one under their feet. */
    Craft pointed(Player p, double reach) {
        Craft best = null;
        for (Craft c : all.values()) { if (c.id == p.raftId) continue; double d = enters(p.body.x - c.x(), p.eyeY() - c.y(), p.body.z - c.z(), p.lookX(), p.lookY(), p.lookZ()); if (d < reach) { reach = d; best = c; } }
        return best;
    }
    /** Where a ray meets the hull, or infinity. A little higher than the logs, so that it is easy to hit from the water. */
    private static double enters(double ox, double oy, double oz, double dx, double dy, double dz) {
        double r = Raft.WIDTH / 2, from = 0, to = 1e9; double[][] axes = { { ox, dx, -r, r }, { oy, dy, -.1, Raft.HEIGHT + .1 }, { oz, dz, -r, r } };
        for (double[] a : axes) { if (Math.abs(a[1]) < 1e-9) { if (a[0] < a[2] || a[0] > a[3]) return Double.POSITIVE_INFINITY; continue; } double s = (a[2] - a[0]) / a[1], e = (a[3] - a[0]) / a[1]; from = Math.max(from, Math.min(s, e)); to = Math.min(to, Math.max(s, e)); }
        return from <= to ? from : Double.POSITIVE_INFINITY;
    }
}
