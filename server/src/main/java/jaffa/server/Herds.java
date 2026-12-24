package jaffa.server;

import jaffa.core.*;
import jaffa.core.creature.*;
import jaffa.core.creature.Animal.Pose;
import java.io.*;
import java.util.*;
import java.util.function.*;

/** Cows, sheep, pigs and chickens: where they live, what they do, and who sees them. They never change a block and cannot be harmed. */
final class Herds {
    /** A player as animals see one. @param ghost a spectator: sees everything, but nobody notices them */
    record Eye(int id, double x, double y, double z, int held, Set<Long> known, Consumer<ToClient> tell, boolean ghost) {
        Eye(int id, double x, double y, double z, int held, Set<Long> known, Consumer<ToClient> tell) { this(id, x, y, z, held, known, tell, false); }
    }
    /** Puts an item into the world. */
    interface Dropper { void drop(int item, int count, double x, double y, double z); }

    static final class Beast {
        final int id; final Animal kind; final int coat; final Walker legs; final Body body;
        /** The middle of its wandering; the same for a whole herd until it is led away. */
        double homeX, homeZ; Pose pose = Pose.STAND; boolean shorn, perched;
        /** eating out of somebody's hand */ private boolean fed; private int meals, left, think, bolt, leader; private boolean walks, awake; private double fearX, fearZ;
        private final Set<Integer> seenBy = new HashSet<>(); private double sx, sy, sz; private float yaw; private int told;
        Beast(int id, Animal kind, int coat, double x, double y, double z) { this.id = id; this.kind = kind; this.coat = coat; legs = new Walker(kind.width, kind.height, Animal.MOVE); body = legs.body; body.x = homeX = x; body.y = y; body.z = homeZ = z; }
        byte look() { return (byte) (coat | (shorn ? Animal.SHORN : 0)); }
        /** Degrees, as a player's. */
        private float degrees() { return (float) (180 - Math.toDegrees(Math.IEEEremainder(legs.facing, 2 * Math.PI))); }
        double far(double x, double z) { return Math.hypot(body.x - x, body.z - z); }
    }

    /** One herd at most for each square of land this wide, and no more animals in it than this when a new herd would come. */
    static final int LAND = 64, MOST = 8;
    /** Animals further from every player than this rest. */
    static final double AWAKE = 48;
    static final double SEES_WHEAT = 10, KEEPS_FOLLOWING = 16, PIG_APART = 600;
    /** How often it grazes before the wool is back, and one of how many swamp lands has the pig. */
    static final int MEALS = 6, PIG_CHANCE = 12;
    /** Ticks between two blows of one player, a little less than a swing of the sword; and what one ear of wheat is worth in meals. */
    static final int BLOW = 8, FEED = 3;
    private final Map<Integer, Integer> blows = new HashMap<>(); private int now;
    private static final int VERSION = 1, SEARCHES = 3, BOLT = 80;

    private final World world; private final long seed; private final IntSupplier ids; private final Dropper dropper; private final Random random = new Random();
    private final Map<Integer, Beast> all = new LinkedHashMap<>(); private final List<Beast> awake = new ArrayList<>(); private final Set<Long> settled = new HashSet<>(); private int searches;

    Herds(World world, long seed, IntSupplier ids, Dropper dropper) { this.world = world; this.seed = seed; this.ids = ids; this.dropper = dropper; }
    /** From here on everything they do by chance comes from this seed, so that a test sees the same day twice. */
    void luck(long seed) { random.setSeed(seed); }
    Collection<Beast> all() { return all.values(); }
    Beast add(Animal kind, double x, double y, double z) { Beast b = new Beast(ids.getAsInt(), kind, random.nextInt(Animal.COATS + 1), x, y, z); b.legs.facing = random.nextDouble() * 2 * Math.PI; b.left = random.nextInt(60); all.put(b.id, b); return b; }

    void tick(int ticks, List<Eye> eyes) {
        now++;
        if (ticks % 10 == 0) {
            for (Eye e : eyes) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) settle(Math.floorDiv((int) Math.floor(e.x), LAND) + dx, Math.floorDiv((int) Math.floor(e.z), LAND) + dz, eyes);
            awake.clear();
            for (Beast b : all.values()) { b.awake = eyes.stream().anyMatch(e -> b.far(e.x, e.z) < AWAKE) && loaded((int) Math.floor(b.body.x) >> 4, (int) Math.floor(b.body.z) >> 4); if (b.awake) awake.add(b); }
        }
        searches = SEARCHES; Collections.rotate(awake, 1); // so that everyone gets a turn at looking for a way
        for (Beast b : awake) live(b, eyes);
        if (ticks % 2 == 0) spread();
        for (Beast b : List.copyOf(awake)) if (b.body.y < -20) { for (Eye e : eyes) if (b.seenBy.contains(e.id)) e.tell.accept(new ToClient.AnimalGone(b.id)); all.remove(b.id); awake.remove(b); }
        for (Beast b : ticks % 10 == 0 ? all.values() : awake) show(b, eyes, (ticks + b.id) % 2 == 0);
    }

    // ---- what one animal does ----

    private void live(Beast b, List<Eye> eyes) {
        Eye near = null; for (Eye e : eyes) if (!e.ghost && Math.abs(e.y - b.body.y) < 6 && (near == null || b.far(e.x, e.z) < b.far(near.x, near.z))) near = e;
        if (b.perched) {
            if (world.get(cell(b.body.x), cell(b.body.y + .01), cell(b.body.z)) == Block.LILY_PAD) { b.pose = Pose.PERCH; if (near != null && b.far(near.x, near.z) < 24) b.legs.face(near.x - b.body.x, near.z - b.body.z); return; }
            b.perched = false; frighten(b, b.body.x, b.body.z, BOLT / 2);
        }
        Paths paths = b.legs.paths(world); double speed = 0; if (b.think > 0) b.think--; if (b.left > 0) b.left--;
        Eye leader = b.bolt > 0 ? null : leader(b, eyes); b.leader = leader == null ? 0 : leader.id;
        if (b.bolt > 0) {
            b.pose = Pose.BOLT; speed = b.kind.run; if (--b.bolt == 0) rest(b, 40);
            else if ((b.think == 0 || b.legs.arrived()) && searches > 0) { searches--; b.legs.go(paths, b.legs.away(paths, random, b.fearX, b.fearZ), 1, 200); b.think = 20; }
        } else if (b.fed) { if (b.left == 0) { b.fed = false; b.pose = Pose.STAND; } }
        else if (leader != null) {
            double far = b.far(leader.x, leader.z); b.walks = false; b.left = 0; b.homeX = b.body.x; b.homeZ = b.body.z;
            if (far < 2.6) { b.pose = Pose.LOOK; b.legs.stop(); b.legs.face(leader.x - b.body.x, leader.z - b.body.z); }
            else { b.pose = Pose.STAND; speed = far < 4 ? b.kind.stroll * 1.5 : b.kind.run * .8; if (b.think == 0 && searches > 0) { searches--; b.think = b.legs.go(paths, new double[] { leader.x, leader.y, leader.z }, 2, 400) ? 8 : 20; } }
        } else if (b.walks) { b.pose = Pose.STAND; speed = b.kind.stroll; if (b.legs.arrived() || b.left == 0) rest(b, 20 + random.nextInt(40)); }
        else {
            if (b.pose == Pose.LOOK) { if (near != null) b.legs.face(near.x - b.body.x, near.z - b.body.z); }
            if (b.left == 0) next(b, paths, near);
        }
        b.legs.move(world, paths, speed, 0);
    }
    private void rest(Beast b, int ticks) { b.walks = false; b.pose = Pose.STAND; b.left = ticks; b.legs.stop(); }
    private void next(Beast b, Paths paths, Eye near) {
        if (b.pose == Pose.GRAZE && b.shorn && onGrass(b) && ++b.meals >= MEALS) { b.shorn = false; b.meals = 0; }
        double r = random.nextDouble(); b.legs.stop();
        if (b.far(b.homeX, b.homeZ) > 10) r = 1; // back to the others
        if (r < .45 && onGrass(b)) { b.pose = Pose.GRAZE; b.left = 60 + random.nextInt(100); }
        else if (r < .55) { b.pose = near != null && b.far(near.x, near.z) < 8 ? Pose.LOOK : Pose.STAND; b.left = 40 + random.nextInt(60); }
        else if (r < .62) { b.pose = Pose.LIE; b.left = 200 + random.nextInt(300); }
        else if (searches > 0) { searches--; b.walks = true; b.pose = Pose.STAND; b.left = 200; b.legs.go(paths, b.legs.somewhere(paths, random, b.homeX, b.homeZ, 7), 1, 200); }
    }
    /** Whoever holds wheat nearby; it stays with the one it follows already. */
    private Eye leader(Beast b, List<Eye> eyes) {
        Eye best = null; double least = 0;
        for (Eye e : eyes) {
            double far = b.far(e.x, e.z); boolean mine = e.id == b.leader; if (e.ghost || e.held != Items.of(Items.Material.WHEAT) || far > (mine ? KEEPS_FOLLOWING : SEES_WHEAT) || Math.abs(e.y - b.body.y) > 6) continue;
            if (mine) return e; if (best == null || far < least) { best = e; least = far; }
        }
        return best;
    }
    /** On a slope the feet are inside the cell of the grass, else on top of it. */
    private boolean onGrass(Beast b) { return grass(cell(b.body.x), cell(b.body.y + .01), cell(b.body.z)) || grass(cell(b.body.x), cell(b.body.y - .1), cell(b.body.z)); }
    private boolean grass(int x, int y, int z) { Block b = world.get(x, y, z); return b == Block.GRASS || b == Block.SNOWY_GRASS; }
    private static void frighten(Beast b, double x, double z, int ticks) { b.bolt = Math.max(b.bolt, ticks); b.fearX = x; b.fearZ = z; b.think = 0; b.walks = b.fed = false; b.left = 0; b.legs.stop(); }
    /** They make room for each other. */
    private void spread() {
        for (int i = 0; i < awake.size(); i++) for (int j = i + 1; j < awake.size(); j++) {
            Beast a = awake.get(i), b = awake.get(j); if (a.perched || b.perched) continue; double dx = b.body.x - a.body.x, dz = b.body.z - a.body.z, room = (a.kind.width + b.kind.width) / 2 + .1; if (Math.abs(dx) > room || Math.abs(dz) > room || Math.abs(a.body.y - b.body.y) > 1) continue;
            double d = Math.hypot(dx, dz); if (d >= room) continue; if (d < .01) { dx = .01; dz = (a.id - b.id) * .001; d = Math.hypot(dx, dz); } double push = (room - d) * 2 / d;
            a.body.vx -= dx * push; a.body.vz -= dz * push; b.body.vx += dx * push; b.body.vz += dz * push;
        }
    }

    // ---- what players do ----

    private Beast reached(Eye e, int id) { Beast b = all.get(id); return b != null && !e.ghost && b.seenBy.contains(e.id) && Math.hypot(b.far(e.x, e.z), b.body.y + b.kind.height / 2 - e.y - Rules.EYE) <= Rules.REACH + 1.5 ? b : null; }
    /** It jumps and runs, and those beside it run too. */
    void strike(Eye e, int id) {
        Beast b = reached(e, id); if (b == null || now - blows.getOrDefault(e.id, -BLOW) < BLOW) return; blows.put(e.id, now); double d = Math.max(.1, b.far(e.x, e.z)); b.perched = false;
        b.body.vx += (b.body.x - e.x) / d * 6; b.body.vz += (b.body.z - e.z) / d * 6; b.body.vy = 4.5; scare(b.body.x, b.body.y, b.body.z, 6, e.x, e.z, BOLT / 2); frighten(b, e.x, e.z, BOLT);
    }
    /** @return whether the item was of use */
    boolean tend(Eye e, int id, int item) {
        Beast b = reached(e, id); if (b == null) return false;
        if (item == Items.of(Items.Material.WHEAT)) { // out of the hand
            if (b.perched || b.bolt > 0 || b.pose == Pose.GRAZE && b.fed) return false; rest(b, 40); b.pose = Pose.GRAZE; b.fed = true; b.left = 40; if (b.shorn && (b.meals += FEED) >= MEALS) { b.shorn = false; b.meals = 0; } return true;
        }
        if (b.kind != Animal.SHEEP || b.shorn || item != Items.of(Items.Material.SHEARS)) return false;
        b.shorn = true; b.meals = 0; dropper.drop(Items.of(Items.Material.WOOL), 1 + random.nextInt(3), b.body.x, b.body.y + .8, b.body.z); return true;
    }
    /** A bang. */
    void scare(double x, double y, double z, double range) { scare(x, y, z, range, x, z, BOLT); }
    private void scare(double x, double y, double z, double range, double fromX, double fromZ, int ticks) { for (Beast b : all.values()) if (b.awake && !b.perched && Math.hypot(b.far(x, z), b.body.y - y) < range) frighten(b, fromX, fromZ, ticks); }

    // ---- who sees what ----

    private void show(Beast b, List<Eye> eyes, boolean turn) {
        long here = Chunk.key(cell(b.body.x) >> 4, cell(b.body.z) >> 4); float yaw = b.degrees(); boolean moved = turn && (Math.abs(b.body.x - b.sx) + Math.abs(b.body.y - b.sy) + Math.abs(b.body.z - b.sz) > .005 || Math.abs(yaw - b.yaw) > 1); int state = b.pose.ordinal() << 8 | b.look();
        for (Eye e : eyes) {
            boolean knows = e.known.contains(here), saw = b.seenBy.contains(e.id);
            if (knows && !saw) { b.seenBy.add(e.id); e.tell.accept(new ToClient.Animal(b.id, (byte) b.kind.ordinal(), b.look(), (byte) b.pose.ordinal(), b.body.x, b.body.y, b.body.z, yaw)); }
            else if (!knows && saw) { b.seenBy.remove(e.id); e.tell.accept(new ToClient.AnimalGone(b.id)); }
            else if (knows) { if (moved) e.tell.accept(new ToClient.AnimalMove(b.id, b.body.x, b.body.y, b.body.z, yaw)); if (state != b.told) e.tell.accept(new ToClient.AnimalPose(b.id, (byte) b.pose.ordinal(), b.look())); }
        }
        if (moved) { b.sx = b.body.x; b.sy = b.body.y; b.sz = b.body.z; b.yaw = yaw; } b.told = state;
    }

    // ---- where they come from ----

    private boolean loaded(int cx, int cz) { for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) if (world.chunk(cx + dx, cz + dz) == null) return false; return true; }
    /** Once for each piece of land, when it is first in view and nobody stands right there. */
    private void settle(int rx, int rz, List<Eye> eyes) {
        long key = Chunk.key(rx, rz); if (settled.contains(key)) return;
        Random r = new Random(seed ^ rx * 0x9E3779B97F4A7C15L ^ rz * 0xC2B2AE3D27D4EB4FL); r.nextLong(); int cx = rx * LAND / 16 + r.nextInt(LAND / 16), cz = rz * LAND / 16 + r.nextInt(LAND / 16), x = cx * 16 + 8, z = cz * 16 + 8;
        if (!loaded(cx, cz) || eyes.stream().anyMatch(e -> Math.hypot(e.x - x, e.z - z) < 20)) return;
        settled.add(key); Biome land = Biome.of(world.chunk(cx, cz).biomes[8 << 4 | 8]);
        if (land == Biome.SWAMP && r.nextInt(PIG_CHANCE) == 0) perch(cx, cz);
        List<Animal> fit = Arrays.stream(Animal.values()).filter(a -> a.lands.contains(land)).toList(); if (fit.isEmpty() || r.nextDouble() < .45) return;
        if (all.values().stream().filter(b -> Math.floorDiv(cell(b.body.x), LAND) == rx && Math.floorDiv(cell(b.body.z), LAND) == rz).count() >= MOST) return;
        Animal kind = fit.get(r.nextInt(fit.size())); int count = kind.fewest + r.nextInt(kind.most - kind.fewest + 1); Paths paths = new Paths(world, kind.width, kind.height, Animal.MOVE); List<double[]> spots = new ArrayList<>();
        for (int i = 0; i < count * 10 && spots.size() < count; i++) {
            int bx = x + r.nextInt(15) - 7, bz = z + r.nextInt(15) - 7, y = Chunk.HEIGHT - 1; while (y > 0 && (world.get(bx, y, bz) == Block.AIR || world.get(bx, y, bz) == Block.CLOUD || world.get(bx, y, bz).shape == Block.Shape.CROSS)) y--;
            double feet = Math.max(paths.feet(bx, y, bz), paths.feet(bx, y + 1, bz)); // inside the cell on a slope, on top of a whole block
            if (grass(bx, y, bz) && feet >= 0) spots.add(new double[] { bx + .5, feet + .01, bz + .5 });
        }
        if (spots.size() >= 2) for (double[] s : spots) { Beast b = add(kind, s[0], s[1], s[2]); b.homeX = x; b.homeZ = z; }
    }
    /** The pig. It stands on a lily pad and looks at you, and nobody will believe it. */
    private void perch(int cx, int cz) {
        for (int i = 0; i < 256; i++) for (int y = Terrain.SEA - 2; y < Terrain.SEA + 4; y++) if (world.chunk(cx, cz).get(i & 15, y, i >> 4) == Block.LILY_PAD) { perch(cx * 16 + (i & 15), y, cz * 16 + (i >> 4)); return; }
    }
    boolean perchedAt(int x, int z) { return all.values().stream().anyMatch(b -> b.perched && cell(b.body.x) == x && cell(b.body.z) == z); }
    /** Null if there is one in this swamp already. */
    Beast perch(int x, int y, int z) {
        if (all.values().stream().anyMatch(b -> b.perched && b.far(x, z) < PIG_APART)) return null;
        Beast b = add(Animal.PIG, x + .5, y, z + .5); b.perched = true; b.pose = Pose.PERCH; return b;
    }

    // ---- saving ----

    byte[] save() throws IOException {
        var bytes = new ByteArrayOutputStream(); var out = new DataOutputStream(bytes); out.writeInt(VERSION); out.writeInt(settled.size()); for (long k : settled) out.writeLong(k); out.writeInt(all.size());
        for (Beast b : all.values()) { out.writeByte(b.kind.ordinal()); out.writeByte(b.look()); out.writeBoolean(b.perched); out.writeByte(b.meals); out.writeDouble(b.body.x); out.writeDouble(b.body.y); out.writeDouble(b.body.z); out.writeDouble(b.homeX); out.writeDouble(b.homeZ); out.writeDouble(b.legs.facing); }
        return bytes.toByteArray();
    }
    /** @param data null for a world without animals so far */
    void load(byte[] data) throws IOException {
        if (data == null) return; var in = new DataInputStream(new ByteArrayInputStream(data)); int v = in.readInt(); if (v != VERSION) throw new IOException("the animals have unknown version " + v);
        for (int n = in.readInt(); n > 0; n--) settled.add(in.readLong());
        for (int n = in.readInt(); n > 0; n--) {
            int kind = in.readByte(), look = in.readByte(); boolean perched = in.readBoolean(); int meals = in.readByte(); double x = in.readDouble(), y = in.readDouble(), z = in.readDouble(), hx = in.readDouble(), hz = in.readDouble(), facing = in.readDouble();
            if (kind < 0 || kind >= Animal.values().length || !Double.isFinite(x + y + z + hx + hz + facing)) throw new IOException("the animals are damaged or from a newer game");
            Beast b = new Beast(ids.getAsInt(), Animal.values()[kind], look & Animal.COATS, x, y, z); b.shorn = (look & Animal.SHORN) != 0; b.perched = perched; b.pose = perched ? Pose.PERCH : Pose.STAND; b.meals = meals; b.homeX = hx; b.homeZ = hz; b.legs.facing = facing; all.put(b.id, b);
        }
    }
    private static int cell(double v) { return (int) Math.floor(v); }
}
