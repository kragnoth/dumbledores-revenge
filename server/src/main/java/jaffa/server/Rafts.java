package jaffa.server;

import jaffa.core.*;
import java.io.*;
import java.util.*;
import java.util.function.*;

/** Every raft that is out in the world. A raft is either here or an item, never both and never twice; {@link GameServer} moves the item in the same tick, and both are saved together. */
final class Rafts {
    static final class Craft {
        final int id; Raft raft; /** a player's id, or 0 */ int rider; /** who sat on it when the game was closed */ String name = "";
        private final Set<Integer> seenBy = new HashSet<>(); private double sx, sy, sz, syaw;
        Craft(int id, Raft raft) { this.id = id; this.raft = raft; }
        Body body() { return raft.body; }
    }
    /** Further than this in one tick, and the rider did not get there by raft. */
    private static final double JUMP = 10, AWAKE = 64;
    private static final int VERSION = 1;
    private final World world; private final IntSupplier ids; private final Map<Integer, Craft> all = new LinkedHashMap<>();
    /** Told the cell of each lily pad that a raft lies on. */
    private final BiConsumer<Integer, int[]> pads;

    Rafts(World world, IntSupplier ids, BiConsumer<Integer, int[]> pads) { this.world = world; this.ids = ids; this.pads = pads; }
    Collection<Craft> all() { return all.values(); }

    private static boolean near(Herds.Eye e, double x, double y, double z) { double dx = x - e.x(), dy = y - e.y() - Rules.EYE, dz = z - e.z(), r = Rules.REACH + 1.5; return dx * dx + dy * dy + dz * dz <= r * r; }
    private Craft reached(Herds.Eye e, int id) { Craft c = all.get(id); return c != null && near(e, c.body().x, c.body().y + .2, c.body().z) ? c : null; }
    private Craft ridden(int player) { for (Craft c : all.values()) if (c.rider == player) return c; return null; }

    /** Puts a new raft on the water of this cell. Null, changing nothing, if it does not fit there. */
    Craft launch(Herds.Eye e, int x, int y, int z, double yaw) {
        if (y < 0 || y >= Chunk.HEIGHT - 3 || !world.get(x, y, z).liquid() || world.get(x, y, z).fluid() == Block.LAVA || world.get(x, y + 1, z).liquid() || !near(e, x + .5, y + .5, z + .5) || !Double.isFinite(yaw)) return null;
        // A little aside if a bank is in the way.
        for (int i = 0; i < 9; i++) {
            Raft r = new Raft(x + .5 + new double[] { 0, .3, -.3, 0, 0, .3, .3, -.3, -.3 }[i], Raft.floats(world, x, y, z), z + .5 + new double[] { 0, 0, 0, .3, -.3, .3, -.3, .3, -.3 }[i], yaw, false);
            if (r.body.collides(world) || all.values().stream().anyMatch(c -> touches(c.body(), r.body))) continue;
            Craft c = new Craft(ids.getAsInt(), r); all.put(c.id, c); return c;
        }
        return null;
    }
    private static boolean touches(Body a, Body b) { return Math.abs(a.x - b.x) < Raft.WIDTH && Math.abs(a.z - b.z) < Raft.WIDTH && Math.abs(a.y - b.y) < 2; }
    /** Takes an empty raft out of the world. Whoever comes second gets false. */
    boolean pick(Herds.Eye e, int id) { Craft c = reached(e, id); if (c == null || c.rider != 0) return false; all.remove(id); tell(c, new ToClient.RaftGone(id)); return true; }
    /** @return null if the player sits on it now, else why not */
    String board(Herds.Eye e, int id) {
        Craft c = reached(e, id); if (c == null) return "That raft is gone."; if (c.rider == e.id()) return null; if (c.rider != 0) return "Somebody is on it."; if (ridden(e.id()) != null) return "You are on a raft already.";
        return seat(c, e.id()) ? null : "There is no room to stand on it.";
    }
    private boolean seat(Craft c, int player) {
        Raft r = new Raft(c.body().x, c.body().y, c.body().z, c.raft.yaw, true); if (r.body.collides(world)) { r.body.y += .05; if (r.body.collides(world)) return false; }
        r.body.vx = c.body().vx; r.body.vz = c.body().vz; c.raft = r; c.rider = player; c.name = ""; tell(c, new ToClient.RaftRider(c.id, player)); return true;
    }
    /** The rider gets off, or is gone. The raft stays, and drifts on. */
    void leave(int player) { Craft c = ridden(player); if (c != null) empty(c); }
    private void empty(Craft c) { Body b = c.body(); c.raft = new Raft(b.x, b.y, b.z, c.raft.yaw, false); c.body().vx = b.vx; c.body().vz = b.vz; c.rider = 0; tell(c, new ToClient.RaftRider(c.id, 0)); }
    /** Somebody is back. If they left while riding, and nobody took the raft, they sit on it again. */
    void back(int player, String name, double x, double z) { for (Craft c : all.values()) if (c.rider == 0 && c.name.equals(name) && Math.hypot(c.body().x - x, c.body().z - z) < 3) { seat(c, player); return; } }
    /**
     * Whether a raft is under somebody's feet here. An empty one goes only where water and land let it. One that is ridden goes where its rider says,
     * so it holds nobody unless there is water or ground under it.
     */
    boolean holds(double x, double y, double z) {
        for (Craft c : all.values()) { Body b = c.body(); double r = (Raft.WIDTH + Rules.PLAYER_WIDTH) / 2 + LATE; if (Math.abs(x - b.x) < r && Math.abs(z - b.z) < r && Math.abs(y - Raft.DECK - b.y) < LATE && (c.rider == 0 || lies(b))) return true; }
        return false;
    }
    /** How far a raft may have gone on before its place was heard of, and how far above water or ground a raft still counts as lying there. */
    private static final double LATE = 1, OVER = .7;
    private boolean lies(Body b) {
        Body low = new Body(Raft.WIDTH - .02, OVER); low.x = b.x; low.y = b.y - OVER; low.z = b.z; if (low.collides(world)) return true;
        for (int i = 0; i < 5; i++) { int x = cell(b.x + (i == 4 ? 0 : (i & 1) == 0 ? -.65 : .65)), z = cell(b.z + (i == 4 ? 0 : (i & 2) == 0 ? -.65 : .65)); if (world.get(x, cell(b.y), z).liquid() || world.get(x, cell(b.y - OVER), z).liquid()) return true; } return false;
    }
    /** A blast pushes empty rafts; whoever rides is pushed in their own game. */
    void push(double x, double y, double z, double power) {
        for (Craft c : all.values()) { Body b = c.body(); double dx = b.x - x, dy = b.y - y, dz = b.z - z, d = Math.max(.6, Math.sqrt(dx * dx + dy * dy + dz * dz)), range = power * 2.2; if (c.rider != 0 || d > range) continue; double f = 12 * (1 - d / range) / d; b.vx += dx * f; b.vz += dz * f; b.vy += 3; }
    }

    private final Map<Integer, Consumer<ToClient>> players = new HashMap<>();
    private void tell(Craft c, ToClient m) { for (int p : c.seenBy) { var to = players.get(p); if (to != null) to.accept(m); } }

    void tick(int ticks, List<Herds.Eye> eyes) {
        players.clear(); for (Herds.Eye e : eyes) players.put(e.id(), e.tell());
        for (Craft c : List.copyOf(all.values())) {
            Body b = c.body(); Herds.Eye rider = null; for (Herds.Eye e : eyes) if (e.id() == c.rider) rider = e;
            if (c.rider != 0 && (rider == null || Math.hypot(Math.hypot(rider.x() - b.x, rider.z() - b.z), rider.y() - Raft.DECK - b.y) > JUMP)) { empty(c); b = c.body(); rider = null; }
            if (rider != null) {
                double dx = rider.x() - b.x, dz = rider.z() - b.z, way = Math.hypot(dx, dz) * Rules.TICKS_PER_SECOND;
                if (way > .3) c.raft.yaw = Math.IEEEremainder(c.raft.yaw + Math.IEEEremainder(Math.toDegrees(Math.atan2(dx, -dz)) - c.raft.yaw, 360) * (1 - Math.exp(-Math.min(2, way * .8) / Rules.TICKS_PER_SECOND)), 360);
                // Its speed, smoothed, for when the rider lets go.
                b.vx += (Math.max(-6, Math.min(6, dx * Rules.TICKS_PER_SECOND)) - b.vx) * .3; b.vz += (Math.max(-6, Math.min(6, dz * Rules.TICKS_PER_SECOND)) - b.vz) * .3; b.x = rider.x(); b.y = rider.y() - Raft.DECK; b.z = rider.z();
            } else if (awake(b, eyes)) { c.raft.move(world, 0, 0, 1.0 / Rules.TICKS_PER_SECOND); if (b.y < -20) { b.y = Chunk.HEIGHT; b.vy = 0; } } // a raft is never lost
            if (rider != null || awake(b, eyes)) crush(c);
            show(c, eyes, (ticks + c.id) % 2 == 0);
        }
    }
    private boolean awake(Body b, List<Herds.Eye> eyes) {
        if (eyes.stream().noneMatch(e -> Math.hypot(e.x() - b.x, e.z() - b.z) < AWAKE)) return false;
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) if (world.chunkAt(cell(b.x) + dx * 2, cell(b.z) + dz * 2) == null) return false; return true;
    }
    private void crush(Craft c) {
        Body b = c.body(); double r = Raft.WIDTH / 2 - .05;
        for (int y = cell(b.y); y <= cell(b.y + Raft.HEIGHT); y++) for (int z = cell(b.z - r); z <= cell(b.z + r); z++) for (int x = cell(b.x - r); x <= cell(b.x + r); x++) if (world.get(x, y, z) == Block.LILY_PAD) pads.accept(c.id, new int[] { x, y, z });
    }
    private void show(Craft c, List<Herds.Eye> eyes, boolean turn) {
        Body b = c.body(); long here = Chunk.key(cell(b.x) >> 4, cell(b.z) >> 4); boolean moved = turn && (Math.abs(b.x - c.sx) + Math.abs(b.y - c.sy) + Math.abs(b.z - c.sz) > .005 || Math.abs(c.raft.yaw - c.syaw) > 1); c.seenBy.retainAll(players.keySet());
        for (Herds.Eye e : eyes) {
            boolean knows = e.known().contains(here) || e.id() == c.rider, saw = c.seenBy.contains(e.id());
            if (knows && !saw) { c.seenBy.add(e.id()); e.tell().accept(new ToClient.Raft(c.id, b.x, b.y, b.z, (float) c.raft.yaw, c.rider)); }
            else if (!knows && saw) { c.seenBy.remove(e.id()); e.tell().accept(new ToClient.RaftGone(c.id)); }
            else if (knows && moved) e.tell().accept(new ToClient.RaftMove(c.id, b.x, b.y, b.z, (float) c.raft.yaw));
        }
        if (moved) { c.sx = b.x; c.sy = b.y; c.sz = b.z; c.syaw = c.raft.yaw; }
    }

    /** @param names of the players by id, so that riders find their raft again */
    byte[] save(Map<Integer, String> names) throws IOException {
        var bytes = new ByteArrayOutputStream(); var out = new DataOutputStream(bytes); out.writeInt(VERSION); out.writeInt(all.size());
        for (Craft c : all.values()) { Body b = c.body(); out.writeDouble(b.x); out.writeDouble(b.y); out.writeDouble(b.z); out.writeDouble(c.raft.yaw); out.writeUTF(c.rider == 0 ? c.name : names.getOrDefault(c.rider, "")); }
        return bytes.toByteArray();
    }
    /** @param data null for a world without rafts so far */
    void load(byte[] data) throws IOException {
        if (data == null) return; var in = new DataInputStream(new ByteArrayInputStream(data)); int v = in.readInt(); if (v != VERSION) throw new IOException("the rafts have unknown version " + v);
        for (int n = in.readInt(); n > 0; n--) { double x = in.readDouble(), y = in.readDouble(), z = in.readDouble(), yaw = in.readDouble(); if (!Double.isFinite(x + y + z + yaw)) throw new IOException("the rafts are damaged"); Craft c = new Craft(ids.getAsInt(), new Raft(x, y, z, yaw, false)); c.name = in.readUTF(); all.put(c.id, c); }
    }
    private static int cell(double v) { return (int) Math.floor(v); }
}
