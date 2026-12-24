package jaffa.core;

/** An upright box that moves through the world and collides with solid blocks. Position is the centre of its feet. */
public final class Body {
    private static final double EPS = 1e-6, MAX_STEP = 0.4;
    public final double width, height;
    public double x, y, z, vx, vy, vz;
    public boolean onGround;

    public Body(double width, double height) { this.width = width; this.height = height; }

    /** Height this body walks up without jumping, and down without leaving the ground. */
    public double step;

    public void move(World w, double dt) {
        double dx = vx * dt, dy = vy * dt, dz = vz * dt;
        // Short steps, so a fast body cannot skip through a wall.
        int n = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) / MAX_STEP));
        boolean walking = onGround && step > 0 && vy <= 0; onGround = false;
        for (int i = 0; i < n; i++) {
            if (!step(w, 0, dy / n, 0)) { onGround |= vy < 0; vy = 0; dy = 0; }
            boolean feet = walking || onGround && step > 0; double px = x, pz = z;
            if (!sideways(w, dx / n, 0, feet)) { if (!slide(w, dx / n, 0)) { vx = 0; dx = 0; } }
            if (!sideways(w, 0, dz / n, feet)) { if (!slide(w, 0, dz / n)) { vz = 0; dz = 0; } }
            if (feet && (x != px || z != pz)) follow(w);
        }
    }

    /**
     * Moves while the speed changes evenly to the given one, so the way covered does not depend on how finely time is cut.
     * Whatever hits something ends with no speed that way. Returns whether anything sideways was hit.
     */
    public boolean glide(World w, double toX, double toY, double toZ, double dt) {
        double mx = vx = (vx + toX) / 2, my = vy = (vy + toY) / 2, mz = vz = (vz + toZ) / 2;
        move(w, dt);
        boolean hit = vx != mx || vz != mz;
        if (vx == mx) vx = toX;
        if (vy == my && !onGround) vy = toY;
        if (vz == mz) vz = toZ;
        return hit;
    }

    /** Walks into something low by getting on top of it. */
    private boolean sideways(World w, double dx, double dz, boolean feet) {
        if (dx == 0 && dz == 0) return true;
        double ox = x, oy = y, oz = z;
        if (feet) {
            x += dx; z += dz;
            for (int tries = 0; tries < 3; tries++) { double top = top(w); if (top < 0) return true; if (top - oy > step + EPS) break; y = top; }
            x = ox; y = oy; z = oz;
        }
        return step(w, dx, 0, dz);
    }
    /** Along an upright wedge: what is blocked one way goes on the other way if that is free. */
    private boolean slide(World w, double dx, double dz) {
        double r = width / 2, a = Math.abs(dx + dz) * .7, ox = x, oz = z;
        boolean wedge = false; for (int by = floor(y); by <= floor(y + height - EPS); by++) for (int bz = floor(z - r + dz); bz <= floor(z + r + dz); bz++) for (int bx = floor(x - r + dx); bx <= floor(x + r + dx); bx++) { int s = w.shape(bx, by, bz); wedge |= Shapes.slope(s) && Shapes.base(s) == Shapes.UPRIGHT; }
        if (wedge) for (int side = -1; side <= 1; side += 2) { x = ox + Math.signum(dx) * a + (dx == 0 ? side * a : 0); z = oz + Math.signum(dz) * a + (dz == 0 ? side * a : 0); if (!collides(w)) return true; }
        x = ox; z = oz; return false;
    }
    /** Keeps the feet down on slopes and low steps. */
    private void follow(World w) {
        double from = y; y -= step; double top = top(w);
        if (top >= 0 && top <= from + EPS) { y = top; if (!collides(w)) { onGround = true; vy = 0; return; } }
        y = from;
    }

    /** Moves along one axis; on contact, rests against the block and returns false. */
    private boolean step(World w, double dx, double dy, double dz) {
        double ox = x, oy = y, oz = z; x += dx; y += dy; z += dz;
        if (!collides(w)) return true;
        // Landing never lifts it by a hair, or between a slope and a ceiling the head would creep into the ceiling.
        if (dy < 0) {
            y = top(w);
            // Something small may have fallen past the thin end of a slope.
            for (double top; y < oy && (top = top(w)) > y; ) y = top;
            if (y > oy && y < oy + 3 * EPS) y = oy;
            return false;
        }
        // Halve the way until just before contact.
        double lo = 0, hi = 1; for (int i = 0; i < 24; i++) { double m = (lo + hi) / 2; x = ox + dx * m; y = oy + dy * m; z = oz + dz * m; if (collides(w)) hi = m; else lo = m; }
        x = ox + dx * lo; y = oy + dy * lo; z = oz + dz * lo;
        return false;
    }

    public boolean collides(World w) { return top(w) >= 0; }
    /** Highest surface of anything this body is in, or -1. */
    private double top(World w) {
        double r = width / 2, best = -1;
        for (int by = floor(y); by <= floor(y + height - EPS); by++)
            for (int bz = floor(z - r); bz <= floor(z + r); bz++)
                for (int bx = floor(x - r); bx <= floor(x + r); bx++) {
                    if (!w.get(bx, by, bz).solid()) continue;
                    int s = w.shape(bx, by, bz); double x0 = x - r - bx, y0 = y - by, z0 = z - r - bz, x1 = x + r - bx, y1 = y + height - EPS - by, z1 = z + r - bz;
                    if (s == 0) best = Math.max(best, by + 1); else if (Shapes.hits(s, x0, y0 + EPS, z0, x1, y1, z1)) best = Math.max(best, by + Shapes.top(s, x0, y0 + EPS, z0, x1, y1, z1));
                }
        return best;
    }

    public boolean overlaps(int bx, int by, int bz) { return overlaps(bx, by, bz, 0); }
    public boolean overlaps(int bx, int by, int bz, int shape) { double r = width / 2; return Shapes.hits(shape, x - r - bx, y - by, z - r - bz, x + r - bx, y + height - by, z + r - bz); }

    private static int floor(double v) { return (int) Math.floor(v); }
}
