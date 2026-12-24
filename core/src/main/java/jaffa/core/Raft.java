package jaffa.core;

/**
 * How a raft moves: slow to start, drifts on, goes with the stream, slides over shallows, never breaks. Position is the middle of its underside.
 * The rider's own game runs this, the server only for empty rafts. All changes of speed go by time, so frames do not matter.
 */
public final class Raft {
    public static final double WIDTH = 1.5, HEIGHT = .4, /** where the rider's feet are above {@link Body#y} */ DECK = .35;
    /** Blocks per second with the pole; and how quickly it gets there, drifts on without, and stops on land (per second). */
    static final double SPEED = 5, PUSH = .55, DRIFT = .4, SCRAPE = 5, ON_LAND = 1.2;
    /** How deep it lies in the water, how high a bank it slides over, and how fast a stream takes it. */
    private static final double DRAUGHT = .15, LIFT = .35, STREAM = 1.6, BOB = 7;
    public final Body body;
    /** The way it points: degrees, as a player's. */
    public double yaw;
    /** In water now. */
    public boolean afloat;

    /** @param ridden needs room for a standing player too */
    public Raft(double x, double y, double z, double yaw, boolean ridden) { body = new Body(WIDTH, ridden ? DECK + Rules.PLAYER_HEIGHT : HEIGHT); body.x = x; body.y = y; body.z = z; this.yaw = yaw; }

    /** The height of the underside of a raft lying in the water of this cell. */
    public static double floats(World w, int x, int y, int z) { return y + (w.get(x, y + 1, z).liquid() ? 1 : w.get(x, y, z).surface()) - DRAUGHT; }
    /** Four corners and the middle. */
    private static double side(int i, int bit) { return i == 4 ? 0 : (i & bit) == 0 ? .1 - WIDTH / 2 : WIDTH / 2 - .1; }
    /** The highest water under it that it could lie on, or -1. */
    private double water(World w) {
        double best = -1;
        for (int i = 0; i < 5; i++) {
            int x = cell(body.x + side(i, 1)), z = cell(body.z + side(i, 2));
            for (int y = cell(body.y + 1); y >= cell(body.y - .05); y--) { Block b = w.get(x, y, z); if (!b.liquid() || b == Block.WATER_FALL || b == Block.LAVA_FALL) continue; if (!w.get(x, y + 1, z).liquid() || y == cell(body.y + 1)) best = Math.max(best, floats(w, x, y, z)); break; }
        }
        return best;
    }

    /** @param wishX and wishZ: where the pole pushes, at most 1 long */
    public void move(World w, double wishX, double wishZ, double dt) {
        double level = water(w), long_ = Math.hypot(wishX, wishZ); if (long_ > 1) { wishX /= long_; wishZ /= long_; long_ = 1; }
        afloat = level >= 0 && body.y <= level + .05 && body.vy <= 1;
        double speed = afloat ? SPEED : body.onGround ? ON_LAND : 0, k = afloat ? DRIFT + (PUSH - DRIFT) * long_ : body.onGround ? SCRAPE : .1, toX = wishX * speed, toZ = wishZ * speed;
        if (afloat) for (int i = 0; i < 5; i++) { double[] c = Fluids.current(w, cell(body.x + side(i, 1)), cell(level + DRAUGHT - .01), cell(body.z + side(i, 2))); toX += c[0] * STREAM / 5; toZ += c[1] * STREAM / 5; } // all of it feels the stream
        double grip = 1 - Math.exp(-k * dt), nx = body.vx + (toX - body.vx) * grip, nz = body.vz + (toZ - body.vz) * grip, x = body.x, z = body.z;
        if (afloat) {
            double y = body.y; body.vy = 0; body.y += (level - y) * (1 - Math.exp(-BOB * dt)); if (body.collides(w)) body.y = y;
            glide(w, nx, 0, nz, dt);
        } else if (Clouds.holds(w, body)) { body.vy = Math.max(-Clouds.SOFTEST, body.vy); glide(w, nx, body.vy + (-Clouds.sinks(w, body) - body.vy) * (1 - Math.exp(-Clouds.GRIP * dt)), nz, dt); }
        else { double from = body.y; glide(w, nx, Math.max(-Rules.TOP_FALL, body.vy - Rules.GRAVITY * dt), nz, dt); Clouds.caught(w, body, from); }
        // It turns to where it goes, or is pushed to go.
        double dx = body.x - x, dz = body.z - z, way = Math.hypot(dx, dz);
        if (way > .3 * dt) { double want = Math.toDegrees(Math.atan2(dx, -dz)), turn = Math.IEEEremainder(want - yaw, 360); yaw = Math.IEEEremainder(yaw + turn * (1 - Math.exp(-Math.min(2, way / dt * .8) * dt)), 360); }
    }
    /** Up onto a low bank instead of stopping at it. */
    private void glide(World w, double toX, double toY, double toZ, double dt) {
        double x = body.x, y = body.y, z = body.z, vx = body.vx, vy = body.vy, vz = body.vz; if (!body.glide(w, toX, toY, toZ, dt)) return;
        double hx = body.x, hy = body.y, hz = body.z, hvx = body.vx, hvy = body.vy, hvz = body.vz; boolean ground = body.onGround, best = false;
        body.x = x; body.y = y + LIFT; body.z = z; body.vx = vx; body.vy = 0; body.vz = vz;
        if (!body.collides(w)) { boolean hit = body.glide(w, toX, 0, toZ, dt); best = !hit || Math.hypot(body.x - x, body.z - z) > Math.hypot(hx - x, hz - z) + 1e-4; }
        if (best) { double lx = body.vx, lz = body.vz; body.vx = body.vz = 0; body.vy = -LIFT / dt; body.move(w, dt); body.vx = lx; body.vz = lz; body.vy = 0; }
        else { body.x = hx; body.y = hy; body.z = hz; body.vx = hvx; body.vy = hvy; body.vz = hvz; body.onGround = ground; }
    }
    private static int cell(double v) { return (int) Math.floor(v); }
}
