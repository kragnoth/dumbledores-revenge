package jaffa.core.creature;

import jaffa.core.*;
import jaffa.core.creature.Paths.*;
import java.util.*;

/** A body that follows paths: walks, jumps, climbs, flies, and swims ashore when it fell in. Decides nothing by itself. */
public final class Walker {
    private static final double DT = 1.0 / Rules.TICKS_PER_SECOND;
    public final Body body; private final Species.Move skill;
    /** Which way it looks: the angle whose sine is x and whose cosine is z. */
    public double facing;
    private List<Cell> way = List.of(); private int next; private boolean blocked;

    public Walker(double width, double height, Species.Move skill) { body = new Body(width, height); body.step = Paths.STEP; this.skill = skill; }
    public Paths paths(World w) { return new Paths(w, body.width, body.height, skill); }
    public boolean arrived() { return next >= way.size(); }
    public void stop() { way = List.of(); next = 0; }

    /** Plans a way. False if it does not lead all the way there. */
    public boolean go(Paths p, double[] to, double near, int most) {
        stop(); if (to == null) return false;
        Path found = p.find(p.at(body.x, body.y, body.z), to[0], to[1], to[2], near, most); way = found.cells(); next = way.size() > 1 ? 1 : 0;
        if (way.isEmpty()) { Cell bank = p.bank(p.at(body.x, body.y, body.z)); if (bank != null) way = List.of(bank); }
        return found.complete();
    }
    /** Some place to stand within range of a spot, or null. */
    public double[] somewhere(Paths p, Random random, double x, double z, int range) {
        for (int i = 0; i < 8; i++) {
            Cell c = p.at(x + random.nextInt(2 * range + 1) - range, body.y, z + random.nextInt(2 * range + 1) - range);
            for (int dy : new int[] { 0, 1, -1, 2, -2, -3 }) { double f = p.feet(c.x(), c.y() + dy, c.z()); if (f >= 0) return new double[] { p.middleX(c), f, p.middleZ(c) }; }
        }
        return null;
    }
    /** The best of a few places on the far side of what it fears. */
    public double[] away(Paths p, Random random, double fromX, double fromZ) {
        double dx = body.x - fromX, dz = body.z - fromZ, d = Math.max(.1, Math.hypot(dx, dz)); double[] best = null; double far = 0;
        for (int i = 0; i < 6; i++) {
            double[] c = somewhere(p, random, body.x + dx / d * 7, body.z + dz / d * 7, 5); if (c == null) continue;
            double much = Math.hypot(c[0] - fromX, c[2] - fromZ); if (much > far) { far = much; best = c; }
        }
        return best;
    }

    /** How far it would have to turn to look that way, in radians. */
    public double turn(double dx, double dz) { double a = Math.atan2(dx, dz) - facing; return Math.atan2(Math.sin(a), Math.cos(a)); }
    /** Turns that way, a quarter circle in a quarter of a second. */
    public void face(double dx, double dz) { if (Math.hypot(dx, dz) > .05) facing += Math.max(-.32, Math.min(.32, turn(dx, dz))); }

    /** One tick at this speed along the way; or, if lunge is above 0, straight ahead at that speed. */
    public void move(World w, Paths p, double speed, double lunge) {
        double vx = 0, vz = 0, vy = 0; boolean flies = skill.flies(), climbing = false; Cell at = p.at(body.x, body.y, body.z);
        if (lunge > 0) {
            vx = Math.sin(facing) * lunge; vz = Math.cos(facing) * lunge;
            Cell ahead = p.at(body.x + vx * .15, body.y, body.z + vz * .15); if (skill.only() != null && !p.stands(ahead.x(), ahead.y(), ahead.z())) vx = vz = body.vx = body.vz = 0; // it cannot live there
        } else if (speed > 0 && next < way.size()) {
            Cell c = way.get(next); double dx = p.middleX(c) - body.x, dz = p.middleZ(c) - body.z, d = Math.hypot(dx, dz), up = height(p, c) - body.y;
            if (d < .2 && Math.abs(up) < (flies ? .2 : .3) && (flies || body.onGround || p.clings(at.x(), at.y(), at.z()))) { if (++next < way.size()) { c = way.get(next); dx = p.middleX(c) - body.x; dz = p.middleZ(c) - body.z; d = Math.hypot(dx, dz); up = height(p, c) - body.y; } else { d = 0; up = 0; } }
            double pace = Math.min(speed, d / DT); if (d > 1e-6) { vx = dx / d * pace; vz = dz / d * pace; }
            if (d > .3) face(dx, dz);
            climbing = !flies && (up > .02 || !body.onGround) && p.clings(at.x(), at.y(), at.z());
            if (climbing && d > .3) up += .3; // over the edge, not just up to it
            if (flies && blocked && d > .1) up = Math.max(up, .5); // over the ridge between two slopes
            if (flies || climbing) vy = Math.max(-1, Math.min(1, up / DT / speed)) * speed * (flies ? 1 : .6);
            else if (body.onGround && up > Paths.STEP && at.x() == c.x() && at.z() == c.z() && p.hangs(c)) body.vy = Math.sqrt(2 * Rules.GRAVITY * (up + .2)); // the wall begins above its feet, under a lip
            else if (blocked && body.onGround && d > .1) { double high = p.obstacle(body.x, body.y, body.z, dx, dz); if (high > 0) body.vy = Math.sqrt(2 * Rules.GRAVITY * (high + .35)); } // walked against it, so it is no step
        }
        boolean cloud = !flies && Clouds.holds(w, body);
        double grip = flies ? .3 : body.onGround || climbing ? .6 : .35; // a push from a hit is felt for a moment
        body.vx += (vx - body.vx) * grip; body.vz += (vz - body.vz) * grip;
        boolean wet = w.get((int) Math.floor(body.x), (int) Math.floor(body.y + Math.min(.6, body.height / 2)), (int) Math.floor(body.z)).liquid();
        if (flies || climbing) body.vy = vy; else if (wet) body.vy += (2.5 - body.vy) * .3; else if (cloud) body.vy += (-Clouds.sinks(w, body) - Math.max(-Clouds.SOFTEST, body.vy)) * .3 + Math.max(0, -Clouds.SOFTEST - body.vy); else body.vy = Math.max(-55, body.vy - Rules.GRAVITY * DT);
        double wx = body.vx, wz = body.vz, from = body.y; body.move(w, DT); if (!flies && !cloud) Clouds.caught(w, body, from); blocked = body.vx != wx || body.vz != wz;
        if (wet && !flies && blocked) body.vy = 7; // out onto the bank, as a player does
    }
    private static double height(Paths p, Cell c) { double f = p.feet(c); return f < 0 ? c.y() : f; }
}
