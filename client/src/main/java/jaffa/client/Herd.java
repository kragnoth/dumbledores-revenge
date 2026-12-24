package jaffa.client;

import jaffa.core.*;
import jaffa.core.creature.Animal;
import java.util.*;
import java.util.function.BiConsumer;

/** Turns the animals the server tells about into what is drawn, a tenth of a second behind, and finds the one that is pointed at. */
final class Herd {
    record Hit(int id, ClientWorld.Beast beast, double distance) {}
    /** Seconds between two places from the server, and how long without a new one until an animal counts as standing; and the speed between an animal led by wheat, which trots at up to 2, and a running one. */
    private static final double BETWEEN = .1, STOPPED = .22, RUNS = 2.2;
    private static final class Seen { final Creatures.Look look; double light, speed, offered, meal, bite; boolean fresh = true; Seen(Creatures.Look l) { look = l; } }

    private final ClientWorld cw; private final Map<Integer, Seen> seen = new HashMap<>(); private final List<Creatures.Look> looks = new ArrayList<>();
    Herd(ClientWorld cw) { this.cw = cw; }

    Collection<Creatures.Look> looks() { return looks; }
    boolean has(ClientWorld.Beast b) { return cw.animals.containsValue(b); }
    void each(BiConsumer<ClientWorld.Beast, Creatures.Look> f) { cw.animals.forEach((id, b) -> { Seen s = seen.get(id); if (s != null) f.accept(b, s.look); }); }

    static Creatures.Kind kind(ClientWorld.Beast b) {
        return switch (b.kind) { case COW -> Creatures.Kind.COW; case SHEEP -> (b.look & Animal.SHORN) != 0 ? Creatures.Kind.SHORN_SHEEP : Creatures.Kind.SHEEP; case PIG -> Creatures.Kind.PIG; case CHICKEN -> Creatures.Kind.CHICKEN; };
    }
    /** From degrees where 0 is north and 90 east, to the angle whose sine is x and whose cosine is z. */
    static double facing(double yaw) { return Math.PI - Math.toRadians(yaw); }

    /** Wheat was held out to it. If it takes it, it lowers its head at once, and is heard and seen to chew. */
    void offer(int id) { Seen s = seen.get(id); if (s != null) s.offered = 1; }
    private final List<Creatures.Look> munches = new ArrayList<>();
    /** Those that bit off something since the last update. */
    List<Creatures.Look> munches() { return munches; }
    private void chew(ClientWorld.Beast b, Seen s, double dt) {
        boolean eats = b.pose == Animal.Pose.GRAZE; if (s.offered > 0) { s.offered -= dt; if (eats) { s.offered = 0; s.meal = 2; s.bite = .2; } }
        if (s.meal > 0) { s.meal = eats ? s.meal - dt : 0; if ((s.bite -= dt) <= 0 && s.meal > 0) { s.bite += .45; munches.add(s.look); } }
    }

    /** Once a frame, after the messages of the server. */
    void update(double dt) {
        seen.keySet().retainAll(cw.animals.keySet()); looks.clear(); munches.clear();
        cw.animals.forEach((id, b) -> {
            Seen s = seen.computeIfAbsent(id, k -> new Seen(new Creatures.Look(kind(b)))); Creatures.Look l = s.look; b.age += dt; double k = Math.min(1, b.age / BETWEEN), ox = l.x, oz = l.z;
            l.x = b.px + (b.x - b.px) * k; l.y = b.py + (b.y - b.py) * k; l.z = b.pz + (b.z - b.pz) * k; l.facing = facing(b.pyaw + turn(b.yaw - b.pyaw) * k);
            boolean fresh = s.fresh; double walked = s.fresh ? 0 : Math.hypot(l.x - ox, l.z - oz); s.speed = b.age > STOPPED ? 0 : Math.hypot(b.x - b.px, b.z - b.pz) / BETWEEN; s.fresh = false;
            l.kind = kind(b); l.coat = b.look & Animal.COATS; l.act = act(b, s.speed); l.advance(dt, walked); l.stand(cw.world, dt, fresh);
            if ((s.light -= dt) <= 0) { s.light = .25; float[] lit = Creatures.light(cw.world, l.x, l.y, l.z); l.sky = lit[0]; l.warm = lit[1]; }
            looks.add(l); chew(b, s, dt);
        });
    }
    private Creatures.Act act(ClientWorld.Beast b, double speed) {
        if (b.age < STOPPED && (b.y - b.py) / BETWEEN < -3 && !cw.world.get((int) Math.floor(b.x), (int) Math.floor(b.y - .6), (int) Math.floor(b.z)).solid()) return Creatures.Act.FLAP;
        if (speed > .05) return speed > RUNS ? Creatures.Act.RUN : Creatures.Act.WALK;
        return switch (b.pose) { case GRAZE -> Creatures.Act.EAT; case LIE -> Creatures.Act.LIE; case PERCH -> Creatures.Act.PERCH; case STAND, LOOK, BOLT -> Creatures.Act.STAND; };
    }
    /** The short way round, in degrees. */
    private static double turn(double by) { return by - 360 * Math.floor((by + 180) / 360); }

    /** The nearest animal the player points at, if it is within reach and no solid block is before it; otherwise null. Grass and flowers do not hide it, or no animal in a meadow could be touched. */
    Hit pointed(Player p) {
        double ex = p.body.x, ey = p.eyeY(), ez = p.body.z, far = free(p); Hit best = null;
        for (var e : cw.animals.entrySet()) {
            Seen s = seen.get(e.getKey()); if (s == null) continue; Animal a = e.getValue().kind; double r = a.width / 2, d = enter(ex, ey, ez, p.lookX(), p.lookY(), p.lookZ(), s.look.x - r, s.look.y - s.look.sunk, s.look.z - r, s.look.x + r, s.look.y + a.height, s.look.z + r);
            if (d < far) { far = d; best = new Hit(e.getKey(), e.getValue(), d); }
        }
        return best;
    }
    /** How far the player can see past plants, up to the reach. */
    private double free(Player p) {
        double dx = p.lookX(), dy = p.lookY(), dz = p.lookZ(), gone = 0;
        while (gone < Rules.REACH) {
            World.Hit h = cw.world.raycast(p.body.x + dx * gone, p.eyeY() + dy * gone, p.body.z + dz * gone, dx, dy, dz, Rules.REACH - gone); if (h == null) return Rules.REACH;
            double x = h.px() - p.body.x, y = h.py() - p.eyeY(), z = h.pz() - p.body.z; gone = Math.max(gone, Math.sqrt(x * x + y * y + z * z)); if (cw.world.get(h.x(), h.y(), h.z()).solid()) return gone;
            do gone += .05; while (Math.floor(p.body.x + dx * gone) == h.x() && Math.floor(p.eyeY() + dy * gone) == h.y() && Math.floor(p.body.z + dz * gone) == h.z());
        }
        return Rules.REACH;
    }
    /** How far along a ray a box begins; infinite when it misses. */
    static double enter(double ox, double oy, double oz, double dx, double dy, double dz, double x0, double y0, double z0, double x1, double y1, double z1) {
        double[] o = {ox, oy, oz}, d = {dx, dy, dz}, lo = {x0, y0, z0}, hi = {x1, y1, z1}; double in = 0, out = Double.POSITIVE_INFINITY;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-9) { if (o[i] < lo[i] || o[i] > hi[i]) return Double.POSITIVE_INFINITY; continue; }
            double a = (lo[i] - o[i]) / d[i], b = (hi[i] - o[i]) / d[i]; in = Math.max(in, Math.min(a, b)); out = Math.min(out, Math.max(a, b));
        }
        return in <= out ? in : Double.POSITIVE_INFINITY;
    }
}
