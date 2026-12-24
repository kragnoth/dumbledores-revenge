package jaffa.client;

import jaffa.core.*;
import java.util.*;
import java.util.concurrent.*;

/** The client's copy of the world, built only from server messages, plus the queue of chunks that need new triangles. */
final class ClientWorld implements AutoCloseable {
    record Built(long key, int version, Mesher.Mesh mesh) {}
    /** Told how many milliseconds each mesh took. */
    java.util.function.DoubleConsumer meshed = ms -> { };
    static final class Machine {
        final Block kind; final int axis; final float speed; final int item;
        /** Progress through a press or crafter cycle; 0 when idle. */
        float work;
        Machine(Block kind, int axis, float speed, int item) { this.kind = kind; this.axis = axis; this.speed = speed; this.item = item; }
    }
    static final class Pile { int item, count; double x, y, z, px, py, pz, age, seen; }
    /** A block on its way down. landed is the speed it hit the ground with, 0 before that; it stays in view until the ground is redrawn. */
    static final class Fall { Block block; int shape; double x, y, z, px, py, pz, age, landed, after; }
    final Map<Integer, Fall> falls = new HashMap<>(); final List<Fall> landings = new ArrayList<>();
    /** An animal in view. p.. is where it was one message ago, age the seconds since, as for {@link Pile}. */
    static final class Beast { jaffa.core.creature.Animal kind; jaffa.core.creature.Animal.Pose pose; int look; double x, y, z, px, py, pz, age; float yaw, pyaw; }
    /** The animals as they are drawn. */
    final Herd herd = new Herd(this);
    final Map<Integer, Beast> animals = new HashMap<>();
    final Rafting rafts = new Rafting();
    /** A tree or limb on its way down. The picture is made by the workers. */
    static final class Felled { ToClient.Fell what; volatile float[] mesh; double age; boolean thudded; }
    final List<Felled> felled = new ArrayList<>();
    static final class Tnt { double x, y, z, px, py, pz; int fuse; double age; }

    final World world = new World(); final Sky sky = new Sky(); final FallingStars stars = new FallingStars(); final Music music = new Music();
    /** Chunks whose look from above may have changed. */
    final Set<Long> mapDirty = new HashSet<>();
    final List<ToClient.Chest> chests = new ArrayList<>();
    /** Tall places around, nearest first. */
    List<Skyline.Tall> skyline = List.of(); final Map<Landmark.Kind, TravelBook.Page> book = new LinkedHashMap<>();
    final List<ToClient.Furnace> furnaces = new ArrayList<>();
    final List<String> notes = new ArrayList<>();
    /** Machines by chunk, then by block index. */
    final Map<Long, Map<Integer, Machine>> machines = new HashMap<>();
    final Map<Integer, Pile> piles = new HashMap<>();
    /** Piles that went away and machines that began a stroke since the last frame, for the sounds. */
    final List<Pile> taken = new ArrayList<>(); final List<ToClient.Work> works = new ArrayList<>();
    /** Item numbers and how many, in the order they were first picked up. */
    int[] bagItems = {}, bagCounts = {}; boolean bagChanged;
    final Map<Integer, Tnt> tnt = new HashMap<>();
    final Queue<Built> built = new ConcurrentLinkedQueue<>();
    final List<Long> gone = new ArrayList<>();
    final List<ToClient.Explosion> explosions = new ArrayList<>();
    ToClient.Welcome welcome;
    /** The hotbars this player has in survival, or null if the world does not know them. */
    ToClient.Bars bars;
    /** What this player may do; the server decides. */
    Mode mode = Mode.CREATIVE;
    /** Whether the player lies in a bed. */
    boolean lies;
    /** What they had last or null, how long it helped when that was said, and whether they just bit into something. */
    Meal meal; int mealTicks; boolean bitten;
    /** Set when the server moved us; cleared once done. */
    ToClient.Teleport teleport;
    private final Set<Long> dirty = new LinkedHashSet<>();
    private final Map<Long, Integer> versions = new HashMap<>();
    private final int workers = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 2));
    private final ThreadPoolExecutor pool = new ThreadPoolExecutor(workers, workers, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), r -> { Thread t = new Thread(r, "mesher"); t.setDaemon(true); return t; });
    private volatile Throwable failure;

    /** Always in the order of the server. If much new land comes at once, the rest is left for the next frame. */
    private ToClient next(Link<ToClient, ToServer> link, long end) { if (more && System.nanoTime() > end) return null; more = false; return link.poll(); }
    void receive(Link<ToClient, ToServer> link) {
        long end = System.nanoTime() + LAND_NANOS; more = false; for (ToClient m; (m = next(link, end)) != null; ) receive(m);
    }
    /** The graded pieces this player has seen, by number. */
    final Map<Integer, ToClient.Gear> gear = new HashMap<>();
    jaffa.core.loot.Gear.Piece piece(int item) { ToClient.Gear g = gear.get(item); return g == null ? null : g.piece(); }
    /** What a thing is called, small letters for what is ordinary. */
    String name(int item) { return piece(item) == null ? Ui.nice(Items.name(item)) : jaffa.core.loot.GearText.name(piece(item)); }
    void receiveAll(ToClient... messages) { for (ToClient m : messages) receive(m); }
    private void receive(ToClient message) {
        switch (message) {
            case ToClient.Welcome w -> welcome = w;
            case ToClient.ChunkData c -> { world.put(new Chunk(c.cx(), c.cz(), c.blocks(), c.biomes()).unpack(c.shapes())); machines.remove(Chunk.key(c.cx(), c.cz())); mapDirty.add(Chunk.key(c.cx(), c.cz())); touch(c.cx(), c.cz()); more = true; }
            case ToClient.Teleport t -> teleport = t;
            case ToClient.ChunkGone g -> { long k = Chunk.key(g.cx(), g.cz()); world.chunks.remove(k); machines.remove(k); dirty.remove(k); versions.merge(k, 1, Integer::sum); gone.add(k); }
            case ToClient.BlockSet b -> set(b.x(), b.y(), b.z(), Block.of(b.block()), b.shape());
            case ToClient.Falling f -> { Fall o = falls.get(f.id()); if (o == null) { o = new Fall(); o.block = Block.of(f.block()); o.shape = f.shape(); o.x = f.x(); o.y = f.y(); o.z = f.z(); falls.put(f.id(), o); } o.px = o.x; o.py = o.y; o.pz = o.z; o.x = f.x(); o.y = f.y(); o.z = f.z(); o.age = 0; }
            case ToClient.Landed l -> { Fall o = falls.get(l.id()); if (o != null && o.landed == 0) { o.landed = Math.max(1, l.speed()); landings.add(o); } }
            case ToClient.Fell f -> {
                Felled o = new Felled(); o.what = f; felled.add(o); Chunk c = world.chunkAt((int) Math.floor(f.x()), (int) Math.floor(f.z())); byte biome = c == null ? 0 : c.biomes[((int) Math.floor(f.z()) & 15) << 4 | (int) Math.floor(f.x()) & 15];
                pool.execute(() -> { try { o.mesh = Mesher.tree(f.cells(), biome); } catch (Throwable t) { failure = t; } });
            }
            case ToClient.Machine m2 -> { Block b = world.get(m2.x(), m2.y(), m2.z()); if (b.machine()) { Machine was = machine(m2.x(), m2.y(), m2.z()), now = new Machine(b, m2.axis(), m2.speed(), m2.item()); if (was != null && (b != Block.CRAFTER || m2.item() != 0)) now.work = was.work; place(m2.x(), m2.y(), m2.z(), now); } }
            case ToClient.Mode k -> mode = k.mode();
            case ToClient.Bars b -> bars = b;
            case ToClient.Fed f -> { meal = f.meal(); mealTicks = f.ticks(); bitten |= f.bite(); }
            case ToClient.Drum d -> music.tunes.put(Gears.key(d.x(), d.y(), d.z()), new Tune(d.pegs(), d.turn()));
            case ToClient.Sky s -> sky.hear(s);
            case ToClient.Rest r -> lies = r.lies();
            case ToClient.Star s -> stars.hear(s);
            case ToClient.Work w -> { Machine q = machine(w.x(), w.y(), w.z()); if (q != null) q.work = 1e-4f; works.add(w); }
            case ToClient.Bag b -> { bagItems = b.items(); bagCounts = b.counts(); bagChanged = true; }
            case ToClient.Gear g -> gear.put(g.piece().id(), g);
            case ToClient.Chest c -> chests.add(c);
            case ToClient.Furnace f -> furnaces.add(f);
            case ToClient.Horizon h -> { List<Skyline.Tall> l = new ArrayList<>(); for (int i = 0; i < h.places().length; i += 7) l.add(new Skyline.Tall(Landmark.Kind.values()[h.places()[i]], h.places()[i + 1], h.places()[i + 2], h.places()[i + 3], h.places()[i + 4], h.places()[i + 5], h.places()[i + 6])); skyline = l; }
            case ToClient.Book b -> { book.clear(); for (int i = 0; i < b.kinds().length; i++) book.put(Landmark.Kind.values()[b.kinds()[i]], new TravelBook.Page(b.from()[i], b.been()[i])); }
            case ToClient.Note n -> notes.add(n.text());
            case ToClient.DropGone d -> { Pile p = piles.remove(d.id()); if (p != null) taken.add(p); }
            case ToClient.Drop d -> {
                Pile p = piles.get(d.id());
                if (p == null) { p = new Pile(); p.x = d.x(); p.y = d.y(); p.z = d.z(); piles.put(d.id(), p); }
                p.px = p.x; p.py = p.y; p.pz = p.z; p.x = d.x(); p.y = d.y(); p.z = d.z(); p.item = d.item(); p.count = d.count(); p.age = 0;
            }
            case ToClient.Animal a -> { Beast o = new Beast(); o.kind = jaffa.core.creature.Animal.values()[a.kind()]; o.pose = jaffa.core.creature.Animal.Pose.values()[a.pose()]; o.look = a.look(); o.x = o.px = a.x(); o.y = o.py = a.y(); o.z = o.pz = a.z(); o.yaw = o.pyaw = a.yaw(); animals.put(a.id(), o); }
            case ToClient.AnimalMove a -> { Beast o = animals.get(a.id()); if (o != null) { o.px = o.x; o.py = o.y; o.pz = o.z; o.pyaw = o.yaw; o.x = a.x(); o.y = a.y(); o.z = a.z(); o.yaw = a.yaw(); o.age = 0; } }
            case ToClient.AnimalPose a -> { Beast o = animals.get(a.id()); if (o != null) { o.pose = jaffa.core.creature.Animal.Pose.values()[a.pose()]; o.look = a.look(); } }
            case ToClient.AnimalGone a -> animals.remove(a.id());
            case ToClient.Raft r -> rafts.appear(r, welcome == null ? -1 : welcome.playerId());
            case ToClient.RaftMove r -> rafts.moved(r);
            case ToClient.RaftRider r -> rafts.rider(r, welcome == null ? -1 : welcome.playerId());
            case ToClient.RaftGone r -> rafts.gone(r.id());
            case ToClient.Explosion e -> { tnt.remove(e.tntId()); explosions.add(e); }
            case ToClient.Tnt t -> {
                Tnt o = tnt.get(t.id());
                if (o == null) { o = new Tnt(); o.x = t.x(); o.y = t.y(); o.z = t.z(); tnt.put(t.id(), o); }
                o.px = o.x; o.py = o.y; o.pz = o.z; o.x = t.x(); o.y = t.y(); o.z = t.z(); o.fuse = t.fuse(); o.age = 0;
            }
        }
    }

    /** Also used to show the player's own edits at once; the server corrects us if it disagrees. */
    void set(int x, int y, int z, Block b) { set(x, y, z, b, 0); }
    void set(int x, int y, int z, Block b, int shape) {
        if (!world.set(x, y, z, b, shape)) return;
        touch(x >> 4, z >> 4); mapDirty.add(Chunk.key(x >> 4, z >> 4));
        var here = machines.get(Chunk.key(x >> 4, z >> 4)); if (here != null) here.remove(Chunk.index(x & 15, y, z & 15));
    }
    void place(int x, int y, int z, Machine m) { machines.computeIfAbsent(Chunk.key(x >> 4, z >> 4), k -> new HashMap<>()).put(Chunk.index(x & 15, y, z & 15), m); }
    Machine machine(int x, int y, int z) { var here = machines.get(Chunk.key(x >> 4, z >> 4)); return here == null ? null : here.get(Chunk.index(x & 15, y, z & 15)); }

    /** Light travels up to 15 blocks, so neighbours change too. */
    private void touch(int cx, int cz) {
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) dirty.add(Chunk.key(cx + dx, cz + dz));
    }

    /** Hands the nearest waiting chunks to the workers. The rest wait, so nearby edits never queue behind far terrain. */
    /** Time in one frame for handing land to the workers, and for taking in new land. */
    private static final long ORDER_NANOS = 1_500_000, LAND_NANOS = 3_000_000;
    void schedule(double x, double z) {
        if (failure != null) throw new IllegalStateException("meshing failed", failure);
        int room = workers * 3 - pool.getQueue().size();
        if (room <= 0 || dirty.isEmpty()) return;
        int px = (int) Math.floor(x) >> 4, pz = (int) Math.floor(z) >> 4;
        List<Long> next = new ArrayList<>(dirty);
        next.sort(Comparator.comparingInt(k -> { int dx = Chunk.keyX(k) - px, dz = Chunk.keyZ(k) - pz; return dx * dx + dz * dz; }));
        long end = System.nanoTime() + ORDER_NANOS;
        for (long k : next) {
            if (System.nanoTime() > end && Math.max(Math.abs(Chunk.keyX(k) - px), Math.abs(Chunk.keyZ(k) - pz)) > 1) return; // the rest waits, but never what is around the player
            byte[][] around = around(k), biomes = new byte[9][]; int[][] shapes = new int[9][];
            if (around == null) { if (world.chunks.get(k) == null) dirty.remove(k); continue; }
            for (int i = 0; i < 9; i++) { Chunk c = world.chunk(Chunk.keyX(k) + i % 3 - 1, Chunk.keyZ(k) + i / 3 - 1); biomes[i] = c.biomes; shapes[i] = c.packed(); }
            dirty.remove(k);
            int version = versions.merge(k, 1, Integer::sum);
            pool.execute(() -> { try { long t = System.nanoTime(); Mesher.Mesh m = Mesher.build(around, biomes, shapes); meshed.accept((System.nanoTime() - t) / 1e6); built.add(new Built(k, version, m)); } catch (Throwable t) { failure = t; } });
            if (--room <= 0) return;
        }
    }

    private byte[][] around(long key) {
        byte[][] a = new byte[9][];
        for (int i = 0; i < 9; i++) {
            Chunk c = world.chunk(Chunk.keyX(key) + i % 3 - 1, Chunk.keyZ(key) + i / 3 - 1);
            if (c == null) return null;
            a[i] = c.blocks;
        }
        for (int i = 0; i < 9; i++) a[i] = a[i].clone(); // workers must not see later edits half-done
        return a;
    }

    boolean current(Built b) { return versions.getOrDefault(b.key, 0) == b.version; }
    /** New land was the last thing taken in, so there may be more waiting. */
    private boolean more;
    boolean settled() { return !more && built.isEmpty() && pool.getActiveCount() == 0 && pool.getQueue().isEmpty(); }
    @Override public void close() { pool.shutdownNow(); }
}
