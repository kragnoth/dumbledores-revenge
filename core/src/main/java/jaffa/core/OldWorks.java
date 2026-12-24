package jaffa.core;

import jaffa.core.dungeon.*;
import jaffa.core.loot.Gear.*;
import jaffa.core.ruins.RuinSet;
import jaffa.core.ruins.RuinSet.Hold;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * The oil seep of the home region as it really looks, and the works that somebody ran under it: a derrick over a closed hatch, and three floors below.
 * Everything follows from the seed and the land. Where land of an older version is in the way both are left out as a whole and the old seep stays.
 */
public final class OldWorks {
    /** The first {@link Terrain#VERSION} with this. */
    static final int SINCE = 5;
    /** Chunks around it that must be new, too. */
    private static final int CLEAR = 2;
    private static final int FLOORS = 3, REACH = 15, TIP = 13;
    /** Kept as the item of a machine part, so that saves and clients know which ones answer to a hand: the wheel on its stand, the shaft beside a gate, the wheel on the hatch. */
    public static final int WHEEL = 1, SPINDLE = 2, HATCH = 3;
    private static final Block LID = Block.PLANKS, TIMBER = Block.REDWOOD_LOG, PIPE = Block.ROOF_TILE;

    private final Terrain t; private final Landmark seep; private volatile Boolean fresh; private volatile Optional<Dungeon> plan; private volatile byte[] ground; private volatile List<int[]> frame;
    OldWorks(Terrain t, Landmark seep) { this.t = t; this.seep = seep; }

    /** Whether all of this land is new enough. Asks for no heights, because the heights ask for this. */
    boolean fresh() {
        Boolean f = fresh; if (f != null) return f;
        f = true; for (int cz = (seep.z() - Dungeon.REACH >> 4) - CLEAR; cz <= (seep.z() + Dungeon.REACH >> 4) + CLEAR; cz++) for (int cx = (seep.x() - Dungeon.REACH >> 4) - CLEAR; cx <= (seep.x() + Dungeon.REACH >> 4) + CLEAR; cx++) f &= t.made.applyAsInt(Chunk.key(cx, cz)) >= SINCE;
        return fresh = f;
    }
    /** Whether this landmark is the seep that is drawn here. */
    boolean draws(Landmark m) { return m == seep && fresh(); }
    /** Null if there is none. */
    public Dungeon dungeon() {
        Optional<Dungeon> p = plan; if (p == null) synchronized (this) { if ((p = plan) == null) plan = p = Optional.ofNullable(fresh() ? Dungeon.under(t, seep, FLOORS, 0) : null); } return p.orElse(null);
    }
    public Landmark seep() { return seep; }

    // ---- the seep ----

    private static final byte NONE = 0, MUD = 1, TAR = 2, CRACK = 3, OIL = 4, BUSH = 5;
    /** How far the wet patch reaches in this direction. */
    private double edge(double angle) { double p = Math.floorMod(seep.seed(), 628) / 100.0; return 9.3 + 1.1 * Math.sin(3 * angle + p) + .8 * Math.sin(5 * angle - 2 * p); }
    /** The land has sunk a little where the oil comes out. */
    boolean sunk(int x, int z) { double dx = x - seep.x(), dz = z - seep.z(); return Math.hypot(dx, dz) < edge(Math.atan2(dz, dx)) * .52; }
    /** Mud, old tar and cracks, worked out once: arms run from the middle, one of them to where the works are. */
    private byte[] ground() {
        byte[] g = ground; if (g != null) return g;
        int w = 2 * REACH + 1; g = new byte[w * w]; Random r = new Random(seep.seed() ^ 0x0115EE9L);
        for (int dz = -REACH; dz <= REACH; dz++) for (int dx = -REACH; dx <= REACH; dx++) {
            double d = Math.hypot(dx, dz), e = edge(Math.atan2(dz, dx)), rough = t.rough.fractal((seep.x() + dx) / 4.0, (seep.z() + dz) / 4.0, 2); if (d + rough * 2.2 < e) g[(dz + REACH) * w + dx + REACH] = rough > .12 || d > e - 1.6 ? TAR : MUD;
        }
        Dungeon d = dungeon(); int arms = 5 + r.nextInt(2); double first = d == null ? r.nextDouble() * 6.28 : Math.atan2(d.mouth()[2] - seep.z(), d.mouth()[0] - seep.x());
        for (int i = 0; i < arms; i++) arm(g, r, 0, 0, first + i * 2 * Math.PI / arms + (i == 0 ? 0 : (r.nextDouble() - .5) * .5), i == 0 ? 14 : 9 + r.nextInt(5), i == 0 ? 9 : 4 + r.nextInt(3));
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) if (dx == 0 || dz == 0 || r.nextInt(3) == 0) g[(dz + REACH) * w + dx + REACH] = OIL;
        for (int left = 4 + r.nextInt(4), n = 0; left > 0 && n < 200; n++) { double a = r.nextDouble() * 6.28, far = edge(a) + .5 + r.nextDouble() * 2.5; int q = ((int) Math.round(Math.sin(a) * far) + REACH) * w + (int) Math.round(Math.cos(a) * far) + REACH; if (g[q] <= TAR) { g[q] = BUSH; left--; } }
        return ground = g;
    }
    private static void arm(byte[] g, Random r, double x, double z, double way, int steps, int wet) {
        int w = 2 * REACH + 1, lx = 0, lz = 0; boolean from = false;
        for (int i = 0; i < steps * 2; i++) {
            int cx = (int) Math.round(x), cz = (int) Math.round(z); if (Math.max(Math.abs(cx), Math.abs(cz)) >= REACH) return;
            byte what = i < wet * 2 ? OIL : CRACK; int q = (cz + REACH) * w + cx + REACH;
            // Always over an edge, never only over a corner, or the crack would look torn.
            if (from && cx != lx && cz != lz) { int c = (lz + REACH) * w + cx + REACH; if (g[c] != OIL) g[c] = what; }
            if (g[q] != OIL) g[q] = what; lx = cx; lz = cz; from = true;
            way += (r.nextDouble() - .5) * .45; x += Math.cos(way) * .5; z += Math.sin(way) * .5;
            if (i > 6 && steps > 6 && r.nextDouble() < .05) arm(g, r, x, z, way + (r.nextBoolean() ? .9 : -.9), steps / 2, 0);
        }
    }
    /** Ground that holds a liquid: as high as this and no cave under it. */
    private boolean firm(int x, int y, int z) { Terrain.Column c = t.column(x, z); return c.height >= y && !t.cave(x, y, z, c); }
    private void seep(Canvas c, Terrain.Column[] cols) {
        byte[] g = ground(); int w = 2 * REACH + 1;
        for (int z = Math.max(c.z0, seep.z() - REACH); z <= Math.min(c.z0 + 15, seep.z() + REACH); z++) for (int x = Math.max(c.x0, seep.x() - REACH); x <= Math.min(c.x0 + 15, seep.x() + REACH); x++) {
            byte what = g[(z - seep.z() + REACH) * w + x - seep.x() + REACH]; Terrain.Column col = cols[z - c.z0 << 4 | x - c.x0]; int h = col.height; if (what == NONE || !c.get(x, h, z).solid()) continue;
            double roll = t.chance(x, 611, z); if (what == BUSH) { c.soft(x, h + 1, z, Block.DEAD_BUSH); continue; }
            if (what == OIL && !(firm(x, h - 1, z) && firm(x + 1, h, z) && firm(x - 1, h, z) && firm(x, h, z + 1) && firm(x, h, z - 1))) what = CRACK;
            c.put(x, h, z, switch (what) { case OIL -> Block.OIL; case CRACK -> Block.BASALT; case TAR -> roll < .16 ? Block.GRAVEL : roll < .3 ? Block.DIRT : Block.SHALE; default -> roll < .1 ? Block.GRAVEL : roll < .2 ? Block.SHALE : Block.DIRT; });
            for (int y = h - 1; y >= h - 2; y--) c.put(x, y, z, what == OIL || what == CRACK ? Block.BASALT : Block.DIRT);
            c.put(x, h + 1, z, Block.AIR);
        }
        // Where it comes from.
        if (c.has(seep.x(), seep.ground(), seep.z())) for (int y = 1; y < 4; y++) c.put(seep.x(), t.height(seep.x(), seep.z()) - y, seep.z(), y == 3 ? Block.BASALT : Block.OIL);
    }

    // ---- over the ground ----

    /** The eight cells round the pillar of the stair, closed by a lid that lies level with the land. */
    public List<int[]> lid() {
        int[] m = dungeon().mouth(); List<int[]> out = new ArrayList<>(); for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) if (dungeon().at(m[0] + dx, m[1], m[2] + dz) == Block.AIR) out.add(new int[]{m[0] + dx, m[1], m[2] + dz}); return out;
    }
    /** x, y, z of the wheel that opens the lid. */
    public int[] hatch() { int[] m = dungeon().mouth(); return new int[]{m[0], m[1] + 1, m[2]}; }

    /** What stands around the hatch: x, y, z, block, shape and, for a machine, its axis. An old derrick, weathered, and a pipe that once led to the seep. */
    private List<int[]> frame() {
        List<int[]> f = frame; if (f != null) return f;
        f = new ArrayList<>(); int[] m = dungeon().mouth(); int x = m[0], y = m[1] + 1, z = m[2]; Random r = new Random(seep.seed() ^ 0xDE881CL); int bare = r.nextInt(4), broken = r.nextInt(4);
        for (int leg = 0; leg < 4; leg++) {
            int sx = leg % 2 * 2 - 1, sz = leg / 2 * 2 - 1, low = t.height(x + 4 * sx, z + 4 * sz); for (int q = Math.min(low, y - 1) + 1; q < y; q++) add(f, x + 4 * sx, q, z + 4 * sz, TIMBER, 0);
            // First one way, then the other, and always over a whole face, so that no piece of it hangs on an edge.
            for (int up = 0; up < TIP - 1; up++) for (int ox = lean(up); ox <= (up == 0 ? 4 : lean(up - 1)); ox++) for (int oz = lean(up - 2); oz <= lean(up - 3); oz++) if (up == 0 || ox == lean(up) || oz == lean(up - 2)) add(f, x + ox * sx, y + up, z + oz * sz, TIMBER, 0);
        }
        // Beams between the legs; the weather has taken some.
        for (int up : new int[]{3, 7}) for (int side = 0; side < 4; side++) {
            if (up == 7 && side == bare) continue; boolean alongX = side % 2 == 0; int ox = lean(up), oz = lean(up - 2), wide = alongX ? ox : oz, out = alongX ? oz : ox, s = side / 2 * 2 - 1;
            for (int k = -wide + 1; k < wide; k++) if (up == 3 && side == broken && k > 0) break; else add(f, alongX ? x + k : x + s * out, y + up, alongX ? z + s * out : z + k, TIMBER, Shapes.pillar(alongX ? 0 : 2, 8));
        }
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) add(f, x + dx, y + TIP - 1, z + dz, dx == 0 && dz == 0 ? Block.SHAFT : Block.PLANKS, 1);
        // The crown wheel, and the rod that hung down into the shaft.
        add(f, x, y + TIP, z, Block.WATER_WHEEL, r.nextInt(2) * 2); for (int up = 5; up < TIP - 1; up++) add(f, x, y + up, z, Block.SHAFT, 1);
        pipe(f, x, z, r);
        return frame = f;
    }
    private boolean oily(int x, int z) { int dx = x - seep.x(), dz = z - seep.z(); return Math.max(Math.abs(dx), Math.abs(dz)) <= REACH && ground()[(dz + REACH) * (2 * REACH + 1) + dx + REACH] == OIL; }
    private static int lean(int up) { return Math.min(4, 4 - (up + 1) / 4); }
    private static void add(List<int[]> f, int x, int y, int z, Block b, int more) { f.add(new int[]{x, y, z, b.ordinal(), more}); }
    /** From the derrick to the patch, first along the longer way; pieces are missing. */
    private void pipe(List<int[]> f, int x, int z, Random r) {
        int dx = seep.x() - x, dz = seep.z() - z; boolean first = Math.abs(dx) > Math.abs(dz);
        for (int part = 0; part < 2; part++) {
            boolean alongX = first == (part == 0); int n = Math.abs(alongX ? dx : dz), s = Integer.signum(alongX ? dx : dz);
            for (int i = part == 0 ? 5 : 0; i < n; i++) {
                int px = part == 0 ? alongX ? x + s * i : x : alongX ? x + s * i : seep.x(), pz = part == 0 ? alongX ? z : z + s * i : alongX ? seep.z() : z + s * i;
                if (Math.hypot(px - seep.x(), pz - seep.z()) < 7) return; if (r.nextInt(6) == 0 || oily(px, pz)) continue;
                add(f, px, t.height(px, pz) + 1, pz, PIPE, Shapes.pillar(alongX ? 0 : 2, 8));
            }
        }
    }

    // ---- for the land ----

    private boolean touches(int cx, int cz) { return Math.abs(cx * 16 + 8 - seep.x()) < Dungeon.REACH + 16 && Math.abs(cz * 16 + 8 - seep.z()) < Dungeon.REACH + 16 && fresh(); }
    /** Whether something of it stands on this ground, so that no tree may. */
    boolean near(int x0, int z0, int x1, int z1) {
        if (x1 < seep.x() - 40 || x0 > seep.x() + 40 || z1 < seep.z() - 40 || z0 > seep.z() + 40 || !fresh()) return false; int[] m = dungeon() == null ? null : dungeon().mouth();
        return over(x0, z0, x1, z1, seep.x(), seep.z(), REACH) || m != null && over(x0, z0, x1, z1, m[0], m[2], 7);
    }
    private static boolean over(int x0, int z0, int x1, int z1, int x, int z, int r) { return x1 >= x - r && x0 <= x + r && z1 >= z - r && z0 <= z + r; }
    void draw(Canvas c, Terrain.Column[] cols) {
        if (!touches(c.x0 >> 4, c.z0 >> 4)) return; seep(c, cols); Dungeon d = dungeon(); if (d == null) return;
        d.build(c.chunk); for (int[] p : lid()) c.put(p[0], p[1], p[2], LID); int[] h = hatch(); c.put(h[0], h[1], h[2], Block.COG);
        for (int[] p : frame()) { Block b = Block.of(p[3]); if (b.machine()) c.put(p[0], p[1], p[2], b); else c.put(p[0], p[1], p[2], b, p[4]); }
        for (Dungeon.Feature f : d.features()) if (f.what() == Dungeon.What.KEY) c.put(f.x(), f.y() + 1, f.z(), Block.COG);
    }
    /** The machine parts of a chunk when it is new, all at rest, some of them marked. */
    public List<Gears.Part> parts(int cx, int cz) {
        if (!touches(cx, cz) || dungeon() == null) return List.of();
        List<Gears.Part> out = new ArrayList<>(dungeon().parts(cx, cz)); int[] h = hatch(); part(out, cx, cz, h[0], h[1], h[2], Block.COG, 1, HATCH);
        for (int[] p : frame()) if (Block.of(p[3]).machine()) part(out, cx, cz, p[0], p[1], p[2], Block.of(p[3]), p[4], 0);
        for (Dungeon.Feature f : dungeon().features()) if (f.what() == Dungeon.What.KEY) part(out, cx, cz, f.x(), f.y() + 1, f.z(), Block.COG, 1, WHEEL); else if (f.what() == Dungeon.What.SPINDLE) for (Gears.Part p : out) if (p.x == f.x() && p.y == f.y() && p.z == f.z()) p.item = SPINDLE;
        return out;
    }
    private static void part(List<Gears.Part> out, int cx, int cz, int x, int y, int z, Block b, int axis, int mark) { if (x >> 4 != cx || z >> 4 != cz) return; Gears.Part p = new Gears.Part(x, y, z, b, axis); p.item = mark; out.add(p); }

    // ---- what lies in it ----

    /** A graded piece that waits in a chest. */
    public record Prize(Base base, Grade atLeast, int danger, long seed) {}
    /** One chest; where there are three prizes only one can be taken. */
    public record Store(int x, int y, int z, Map<Integer, Integer> items, List<Prize> prizes) {}
    private static final Map<String, List<Hold>> STORES = stores();
    private static Map<String, List<Hold>> stores() {
        Map<String, List<Hold>> out = new HashMap<>();
        try (var in = new BufferedReader(new InputStreamReader(Objects.requireNonNull(OldWorks.class.getResourceAsStream("/dungeon/stores.txt")), StandardCharsets.UTF_8))) {
            for (String s; (s = in.readLine()) != null; ) if (!s.isBlank() && !s.startsWith("#")) { String[] w = s.split(" "); List<Hold> l = new ArrayList<>(); for (int i = 1; i < w.length; i++) l.add(RuinSet.hold(w[i])); out.put(w[0].substring(0, w[0].length() - 1), l); }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return out;
    }
    private static final Base[] TOOLS = {Base.IRON_PICKAXE, Base.IRON_AXE, Base.IRON_SHOVEL};
    /** Every chest of the works, in a fixed order. One graded tool lies on each floor, one behind a weak wall, and three at the heart to choose from. */
    public List<Store> stores(int cx, int cz) { return !touches(cx, cz) || dungeon() == null ? List.of() : all().stream().filter(s -> s.x >> 4 == cx && s.z >> 4 == cz).toList(); }
    private volatile List<Store> every;
    public List<Store> all() {
        List<Store> l = every; if (l != null) return l; Dungeon d = dungeon(); if (d == null) return every = List.of();
        Random r = new Random(seep.seed() ^ 0x57073EL); List<Dungeon.Feature> chests = d.features().stream().filter(f -> f.what() == Dungeon.What.CHEST).toList(); Map<Dungeon.Feature, List<Prize>> prizes = new HashMap<>(); int tool = r.nextInt(3);
        for (int floor = 1; floor <= d.site().floors(); floor++) { Dungeon.Feature f = pick(d, chests, r, floor, false); if (f != null) prizes.put(f, List.of(new Prize(TOOLS[tool++ % 3], floor < 2 ? Grade.JOURNEYMAN : Grade.MASTERWORK, floor, r.nextLong()))); }
        Dungeon.Feature secret = pick(d, chests, r, 1 + r.nextInt(d.site().floors()), true); if (secret != null) prizes.put(secret, List.of(new Prize(TOOLS[tool % 3], Grade.MASTERWORK, 3, r.nextLong())));
        l = new ArrayList<>();
        for (Dungeon.Feature f : chests) {
            Dungeon.Room room = d.rooms().get(f.room()); boolean heart = room.role() == Dungeon.Role.HEART; if (heart) prizes.put(f, Arrays.stream(TOOLS).map(b -> new Prize(b, Grade.MASTERWORK, 5, r.nextLong())).toList());
            l.add(new Store(f.x(), f.y(), f.z(), fill(r, STORES.get(heart ? "heart" : room.role() == Dungeon.Role.SECRET ? "secret" : "" + Math.min(3, room.floor()))), prizes.getOrDefault(f, List.of())));
        }
        return every = List.copyOf(l);
    }
    private static Dungeon.Feature pick(Dungeon d, List<Dungeon.Feature> from, Random r, int floor, boolean secret) {
        List<Dungeon.Feature> can = from.stream().filter(f -> { Dungeon.Room q = d.rooms().get(f.room()); return q.floor() == floor && q.role() != Dungeon.Role.HEART && (q.role() == Dungeon.Role.SECRET) == secret; }).toList(); return can.isEmpty() ? null : can.get(r.nextInt(can.size()));
    }
    private static Map<Integer, Integer> fill(Random r, List<Hold> from) {
        Map<Integer, Integer> out = new LinkedHashMap<>(); List<Hold> left = new ArrayList<>(from); Collections.shuffle(left, r); int want = Math.min(left.size(), 3 + r.nextInt(3));
        // Round after round, so that there are never fewer than wanted.
        while (out.size() < want) for (Iterator<Hold> i = left.iterator(); i.hasNext() && out.size() < want; ) { Hold h = i.next(); if (r.nextInt(100) < h.percent()) { out.put(h.item(), h.least() + r.nextInt(h.most() - h.least() + 1)); i.remove(); } }
        return out;
    }
    /** Written inside the lids of the chests, by whoever kept the books. No more than fits in one line. */
    private static final String[] LEDGER = {
        "Ledger: 14 lamps out, 13 back. Not asking again.", "Ledger: barrels full, 40. Barrels sold, 0.", "Ledger: the stove on floor 1 is cold. So is the cook.", "Ledger: pump 2 squeaks. Greased it. Pump 3 squeaks.",
        "Ledger: found a wall that should not be there. Left it.", "Ledger: whoever sleeps in bunk 4, it is wet for a reason.", "Ledger: wheel of the gate hung up again. In its place!", "Ledger: 2 shovels short. 2 men long.",
        "Ledger: oil in the soup. Nobody noticed.", "Ledger: the captain wants his money. Told him Tuesday.", "Ledger: it hums under floor 3. We hum back.", "Ledger: no naked flame near the pit. Eyebrows, 3 pairs.",
        "Ledger: paid the whalers in lamp oil. They laughed.", "Ledger: boiler 1 hot, boiler 2 hot, tea cold.", "Ledger: the drum plays by itself at night. Fixed it. Sorry.", "Ledger: day 212. Lid shut from outside. Very funny.",
        "Ledger: the engineer says up is that way.", "Ledger: last one out puts out the fire. (Nobody did.)" };
    /** What is written in the chest here, or null. Every chest has its own as long as there are enough. */
    public String ledger(int x, int y, int z) {
        if (!touches(x >> 4, z >> 4)) return null; List<Store> l = all(); int first = Math.floorMod(seep.seed(), LEDGER.length);
        for (int i = 0; i < l.size(); i++) if (l.get(i).x == x && l.get(i).y == y && l.get(i).z == z) return LEDGER[(first + i * 5) % LEDGER.length]; return null;
    }
    private static final String[] SIGNED = { "Signed out to the second engineer. Never returned", "Signed out to a whaler, against a promise", "Property of the captain. Do not lend", "Won at cards by the stoker", "Mended twice by the foreman, who says so",
        "Left behind by the last shift", "Entered in the ledger as lost. It was not", "Issued to the pump crew, floor 3", "Kept by the foreman for himself", "Pawned by a captain, then fetched back" };
    /** What the tool ledger says about a piece. */
    public static String signedOut(long seed) { return SIGNED[new Random(seed ^ 0x51CAEDL).nextInt(SIGNED.length)]; }
    /** A song that the drum at the heart still knows: a phrase, the same again with another end. */
    public Tune song() {
        Random r = new Random(seep.seed() ^ 0x50176L); byte[] pegs = new byte[Tune.STEPS]; int at = r.nextInt(3);
        for (int i = 0; i < 8; i++) if (i % 2 == 0 || r.nextInt(3) == 0) { at = Math.max(0, Math.min(Tune.NOTES - 1, at + r.nextInt(5) - 2)); pegs[i] = (byte) (1 << at); pegs[i + 8] = i < 6 ? pegs[i] : (byte) (1 << (i == 6 ? 1 : 0)); }
        return new Tune(pegs, 0);
    }
}
