package jaffa.core;

/** An upright box that moves through the world and collides with solid blocks. Position is the centre of its feet. */
public final class Body {
    private static final double EPS = 1e-6, MAX_STEP = 0.4;
    public final double width, height;
    public double x, y, z, vx, vy, vz;
    public boolean onGround;

    public Body(double width, double height) { this.width = width; this.height = height; }

    public void move(World w, double dt) {
        double dx = vx * dt, dy = vy * dt, dz = vz * dt;
        // Short steps, so a fast body cannot skip through a wall.
        int n = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) / MAX_STEP));
        onGround = false;
        for (int i = 0; i < n; i++) {
            if (!step(w, 0, dy / n, 0)) { onGround |= vy < 0; vy = 0; dy = 0; }
            if (!step(w, dx / n, 0, 0)) { vx = 0; dx = 0; }
            if (!step(w, 0, 0, dz / n)) { vz = 0; dz = 0; }
        }
    }

    /** Moves along one axis; on contact, rests against the block and returns false. */
    private boolean step(World w, double dx, double dy, double dz) {
        x += dx; y += dy; z += dz;
        if (!collides(w)) return true;
        double r = width / 2;
        if (dy < 0) y = Math.floor(y) + 1;
        else if (dy > 0) y = Math.floor(y + height) - height - EPS;
        else if (dx < 0) x = Math.floor(x - r) + 1 + r + EPS;
        else if (dx > 0) x = Math.floor(x + r) - r - EPS;
        else if (dz < 0) z = Math.floor(z - r) + 1 + r + EPS;
        else if (dz > 0) z = Math.floor(z + r) - r - EPS;
        return false;
    }

    public boolean collides(World w) {
        double r = width / 2;
        for (int by = floor(y); by <= floor(y + height - EPS); by++)
            for (int bz = floor(z - r); bz <= floor(z + r); bz++)
                for (int bx = floor(x - r); bx <= floor(x + r); bx++)
                    if (w.get(bx, by, bz).solid()) return true;
        return false;
    }

    public boolean overlaps(int bx, int by, int bz) {
        double r = width / 2;
        return x + r > bx && x - r < bx + 1 && z + r > bz && z - r < bz + 1 && y + height > by && y < by + 1;
    }

    private static int floor(double v) { return (int) Math.floor(v); }
}
