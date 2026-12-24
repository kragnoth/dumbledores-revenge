package jaffa.server;

import jaffa.core.*;
import jaffa.core.history.*;
import jaffa.core.loot.Stat;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;

/** The only place where the world changes. Clients ask; this decides and tells everyone who can see the result. */
public final class GameServer implements AutoCloseable {
    private static final long CHUNK_BUDGET_NANOS = 30_000_000;
    private static final int AUTOSAVE_TICKS = 60 * Rules.TICKS_PER_SECOND, MAX_VIEW = 16, CHAIN_FUSE = 10;

    /** Something cut off, that can be put back with the very pieces it gave. */
    private record Cut(long cell, Block block, int before, int after, int at) { boolean undoes(long k, Block b, int from, int to) { return cell == k && block == b && after == from && before == to; } }
    /** A block laid from the bag: for a while its builder gets it back as it was. */
    private record Laid(long cell, Block block, int at) {}
    /** One of the blocks that a hammer broke, and what it gave. Laid is when this player had laid it, or -1. */
    private record Broken(int x, int y, int z, Block block, int shape, int laid, int item, int count) {}
    private record Crushed(List<Broken> all, int at) {}
    /** Something asked for at a time and from a place. */
    private record Late(ToServer what, double at, double x, double y, double z) {}
    private static final int MOST_LATE = 64;
    private static final class Session {
        final Deque<Cut> cuts = new ArrayDeque<>(); final Deque<Laid> laid = new ArrayDeque<>(); final Deque<Crushed> crushed = new ArrayDeque<>();
        final Link<ToServer, ToClient> link; final int id; final Set<Long> known = new HashSet<>();
        String name; /** the chest or furnace this player looked into last */ Long chest; /** of the peg drum taken up last */ Tune tune; /** where they come back */ int[] bed; /** see {@link ToServer.Bars}, or null */ String[] bars; TravelBook book = new TravelBook(); /** tall places around, and where the player was when they were listed */ List<Skyline.Tall> tall; double tallX, tallY, tallZ; Map<Integer, Integer> bag = new LinkedHashMap<>(); int view; double x, y, z; float yaw, pitch; /** the cut that was refused once because it would bring a building down */ long warned; int warnedAt = -1000;
        /** the half of a bed they lie on, or null */ int[] lies; double liedAt, heard = -99; boolean settled;
        Mode mode = Mode.CREATIVE; final Toil toil = new Toil(); final Footing footing = new Footing(); double lackedAt = -9, pulledBack = -9, placedAt = -9;
        /** what they had last, the ticks left of it, and when they last bit into something */ Meal meal; int full, bitten = -1000;
        /** What they did while a break still has to wait, in order, and when the first of it may happen. */
        final Deque<Late> queue = new ArrayDeque<>(); double busyUntil = -1;
        /** What the client says is in the hand; in survival it counts only if it is in the bag too. */
        int held; /** graded pieces this client has been told about */ final Set<Integer> told = new HashSet<>(); Herds.Eye eye() { return new Herds.Eye(id, x, y, z, mode == Mode.SURVIVAL && !bag.containsKey(held) ? 0 : held, known, link::send, mode == Mode.SPECTATOR); }
        Session(Link<ToServer, ToClient> link, int id) { this.link = link; this.id = id; }
    }
    private static final class LitTnt {
        final int id; final Body body = new Body(.98, .98); int fuse; Springs.Flight flight;
        LitTnt(int id, int x, int y, int z, int fuse) { this.id = id; body.x = x + .5; body.y = y; body.z = z + .5; this.fuse = fuse; }
    }

    private static final float[] MOTOR_SPEEDS = {32, 64, 128, 0, -16, -32, -64, -128, 16}; // each once, or a click cannot get past the second one
    private final World world = new World();
    private final Gears gears = new Gears();
    private final Fluids fluids = new Fluids(world, this::pour);
    private final Terrain terrain;
    private final Herds herds;
    private final Rafts rafts;
    private final HistoryBook history;
    private final Armoury armoury;
    private final Seals seals;
    private double[] start;
    private final Storage storage;
    private final Sky sky = new Sky();
    private final Stars stars = new Stars();
    private final Stars.Land land = new Stars.Land() {
        public boolean touched(int cx, int cz) { return unsaved.contains(Chunk.key(cx, cz)) || storage.stored(cx, cz); }
        public World around(int x, int z) { try { for (int cz = z - Stars.ROOM >> 4; cz <= z + Stars.ROOM >> 4; cz++) for (int cx = x - Stars.ROOM >> 4; cx <= x + Stars.ROOM >> 4; cx++) load(cx, cz); } catch (IOException e) { throw new UncheckedIOException(e); } return world; }
        public void set(int x, int y, int z, Block b) { if (!seals.holds(x, y, z)) GameServer.this.set(x, y, z, b); }
    };
    private List<double[]> places() { return sessions.stream().filter(s -> s.name != null).map(s -> new double[]{s.x, s.z}).toList(); }
    private final Queue<Session> joining = new ConcurrentLinkedQueue<>();
    private final List<Session> sessions = new ArrayList<>();
    private final List<Drop> drops = new ArrayList<>();
    private final Map<Long, Chest> chests = new HashMap<>();
    private final Map<Long, Tune> tunes;
    private final Map<Long, Furnace> furnaces; private final Map<Long, Cookware> cookware;
    /** A loose block on its way down. */
    private static final class Fall { final int id, shape; final Block block; final Body body = new Body(.98, .98); int age; Springs.Flight flight; Fall(int id, Block b, int shape) { this.id = id; block = b; this.shape = shape; } }
    private static final int FALL_DELAY = 2, MOST_FALLS = 400;
    private final List<Fall> falls = new ArrayList<>();
    /** Loose blocks to look at, and when. */
    private final Map<Long, Integer> shaky = new LinkedHashMap<>();
    private final List<LitTnt> lit = new ArrayList<>();
    private final Set<Long> unsaved = new HashSet<>();
    private final Random random = new Random();
    /** Farmland and crops that still grow, in loaded chunks. */
    private final Set<Long> fields = new HashSet<>();
    private int nextId = 1, ticks;
    private volatile boolean running;
    private volatile Throwable failure;
    private Thread thread;

    public GameServer(Path folder, long seedIfNew) throws IOException {
        storage = new Storage(folder);
        terrain = new Terrain(storage.seed(seedIfNew), storage::made);
        storage.loadMachines(gears, drops, chests); gears.changed.clear(); Properties p = storage.loadSky(); sky.load(p); stars.load(p); furnaces = storage.loadFurnaces(); cookware = storage.loadCookware(); tunes = Tune.load(storage.load("drums.bin")); history = storage.loadHistory(terrain.seed, terrain::biome); armoury = new Armoury(storage.load("gear.bin"), history);
        seals = new Seals(terrain.works, storage.load("works.bin"), new Seals.Hands() {
            public void set(int x, int y, int z, Block b, int shape) { GameServer.this.set(x, y, z, b, shape); }
            public void part(Gears.Part p) { gears.add(p); }
            public void load(int cx, int cz) throws IOException { GameServer.this.load(cx, cz); }
            public void say(String text) { Landmark m = terrain.works.seep(); for (Session s : sessions) if (s.name != null && Math.hypot(s.x - m.x(), s.z - m.z()) < 60) note(s, text); }
        });
        chests.forEach((k, c) -> seals.watch(Felling.x(k), Felling.y(k), Felling.z(k), c));
        herds = new Herds(world, terrain.seed, this::nextId, this::drop); herds.load(storage.load("animals.bin"));
        rafts = new Rafts(world, this::nextId, this::crunch); rafts.load(storage.load("rafts.bin"));
    }

    /** Safe to call from any thread. */
    public void connect(Link<ToServer, ToClient> link) { synchronized (this) { joining.add(new Session(link, nextId++)); } }

    public void start() { running = true; thread = new Thread(this::loop, "server"); thread.start(); }
    /** Why the server stopped by itself, or null. */
    public Throwable failure() { return failure; }

    private volatile boolean stopped, discard; private final Queue<CompletableFuture<Void>> asked = new ConcurrentLinkedQueue<>();
    /** Holds the world still, as long as nobody else is in it. From any thread. */
    public void hold(boolean on) { stopped = on; }
    /** Saves as soon as it can, also while the world is held. Fails without harm: the game goes on, and it can be tried again. From any thread. */
    public Future<Void> saveNow() { var f = new CompletableFuture<Void>(); asked.add(f); if (thread == null || !thread.isAlive()) refuseSaves(); return f; }
    private void saveAsked() {
        List<CompletableFuture<Void>> now = new ArrayList<>(); for (CompletableFuture<Void> f; (f = asked.poll()) != null; ) now.add(f); if (now.isEmpty()) return;
        // First what was sent before somebody asked.
        try { if (stopped) tick(); save(); for (var f : now) f.complete(null); } catch (IOException e) { for (var f : now) f.completeExceptionally(e); } catch (RuntimeException e) { for (var f : now) f.completeExceptionally(e); throw e; }
    }
    private void refuseSaves() { for (CompletableFuture<Void> f; (f = asked.poll()) != null; ) f.completeExceptionally(new IOException("the world has stopped")); }
    /** Ends the game without saving. */
    public void abandon() { discard = true; }

    private void loop() {
        long step = 1_000_000_000L / Rules.TICKS_PER_SECOND, next = System.nanoTime();
        try {
            while (running) {
                if (!stopped || sessions.size() > 1) tick(); saveAsked();
                next += step;
                long wait = next - System.nanoTime();
                if (wait > 0) Thread.sleep(wait / 1_000_000, (int) (wait % 1_000_000));
                else if (wait < -10 * step) next = System.nanoTime(); // far behind: skip ahead, don't race to catch up
            }
        } catch (Throwable t) { failure = t; t.printStackTrace(); }
        refuseSaves();
    }

    @Override public void close() throws IOException {
        running = false;
        if (thread != null) try { thread.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        if (!discard) save();
    }

    /** One twentieth of a second. Tests call this directly instead of start(). */
    void tick() throws IOException {
        for (Session s; (s = joining.poll()) != null; ) sessions.add(s);
        for (Session s : sessions) { catchUp(s); for (ToServer m; (m = s.link.poll()) != null; ) { s.heard = now(); receive(s, m); } }
        tickBeds(); tickFootings();
        fluids.tick(ticks); tickTnt(); tickFalls(); tickFelled(false); tickDrops(); tickMachines(); tickFurnaces(); for (int gone : seals.chosen(chests.values())) armoury.destroy(gone); tickCookware(); for (Session s : sessions) if (s.meal != null && --s.full <= 0) { s.meal = null; s.link.send(new ToClient.Fed(null, 0, false)); } if (ticks % (FIELDS * Rules.TICKS_PER_SECOND) == 0) tickFields(); if (ticks % 10 == 0) for (Session s : sessions) if (s.name != null) travel(s);
        for (Gears.Part p : gears.changed) tell(p);
        gears.changed.clear();
        streamChunks();
        List<Herds.Eye> eyes = sessions.stream().filter(s -> s.name != null).map(Session::eye).toList(); herds.tick(ticks, eyes); rafts.tick(ticks, eyes);
        if (sky.tick(random, places())) for (Session s : sessions) s.link.send(sky.message());
        for (ToClient.Star m : stars.tick(random, places(), terrain, land)) for (Session s : sessions) s.link.send(m);
        if (++ticks % AUTOSAVE_TICKS == 0) save();
    }

    // ---- modes ----

    /** Seconds that run evenly: by the clock in a real game, by ticks when a test calls them. */
    private double now() { return running ? System.nanoTime() / 1e9 : ticks / (double) Rules.TICKS_PER_SECOND; }
    /** Sorts out what a mode does not allow, whatever the client believes. */
    private void receive(Session s, ToServer m) throws IOException {
        // No default here: whoever adds a message has to say whether it touches the world.
        boolean acts = switch (m) { case ToServer.Dig d -> true; case ToServer.Break b -> true; case ToServer.Crush h -> true; case ToServer.Restore r -> true; case ToServer.Place p -> true; case ToServer.Carve c -> true; case ToServer.Use u -> true; case ToServer.Stow w -> true; case ToServer.Throw t -> true; case ToServer.Craft c -> true; case ToServer.Give g -> true; case ToServer.Ignite i -> true; case ToServer.Turn t -> true; case ToServer.Eat e -> true; case ToServer.Strike k -> true; case ToServer.Launch l -> true; case ToServer.Board b -> true; case ToServer.TakeRaft t -> true; case ToServer.Tend t -> true; case ToServer.Peg p -> true; case ToServer.Crank c -> true;
            case ToServer.Join j -> false; case ToServer.Move v -> false; case ToServer.Say t -> false; case ToServer.Visit v -> false; case ToServer.Hold h -> false; case ToServer.Bars b -> false; case ToServer.Spot o -> false;
            case ToServer.Leave l -> false; }; // getting off must never wait, or the raft would follow
        if (acts && s.lies != null) rise(s);
        if (!acts || s.mode == Mode.CREATIVE) { handle(s, m); return; }
        if (s.mode == Mode.SPECTATOR) { refuse(s, m); return; }
        if (m instanceof ToServer.Give) { note(s, "Only creative players get things from nowhere."); return; }
        // Whatever it says, it comes from the bag.
        m = switch (m) {
            case ToServer.Place p -> new ToServer.Place(p.x(), p.y(), p.z(), p.block(), p.axis(), true, p.shape()); case ToServer.Carve c -> new ToServer.Carve(c.x(), c.y(), c.z(), c.before(), c.after(), c.tool(), true);
            case ToServer.Use u -> new ToServer.Use(u.x(), u.y(), u.z(), u.item(), true); case ToServer.Throw t -> new ToServer.Throw(t.item(), t.count(), true); case ToServer.Tend t -> new ToServer.Tend(t.id(), t.item(), true); case ToServer.Launch l -> new ToServer.Launch(l.x(), l.y(), l.z(), l.yaw(), true); case ToServer.Restore r -> new ToServer.Restore(r.x(), r.y(), r.z(), true); case ToServer.Eat e -> new ToServer.Eat(e.item(), true); default -> m;
        };
        if (s.queue.size() >= MOST_LATE) { refuse(s, m); return; }
        s.queue.add(new Late(m, now(), s.x, s.y, s.z)); catchUp(s);
    }
    /** Does what is waiting, as far as its time has come. */
    private void catchUp(Session s) throws IOException {
        while (!s.queue.isEmpty() && now() >= s.busyUntil) {
            Late l = s.queue.peek();
            if (l.what instanceof ToServer.Break b && s.busyUntil < 0) {
                Block was = world.get(b.x(), b.y(), b.z()); long cell = Gears.key(b.x(), b.y(), b.z()); int item = s.bag.containsKey(b.item()) ? b.item() : 0;
                int blows = fresh(s, cell, was) || Shapes.grown(world.shape(b.x(), b.y(), b.z())) && s.warned == cell && ticks - s.warnedAt < 200 ? 1 : Digging.swings(was, Items.tool(item), Items.tier(item));
                double due = blows == 0 ? l.at : s.toil.due(cell, was, blows, l.at, armoury.swing(item, was, b.y()) * Meal.swing(s.meal) / Digging.SWING); s.busyUntil = due;
                // So long a wait is no hiccup: show what is really there meanwhile.
                if (due > now() + 1) correct(s, b.x(), b.y(), b.z());
                if (due > now()) return;
            } else if (l.what instanceof ToServer.Carve c && s.busyUntil < 0) {
                int strokes = strokes(s, c); double due = strokes == 0 ? l.at : s.toil.due(Gears.key(c.x(), c.y(), c.z()), world.get(c.x(), c.y(), c.z()), strokes, l.at); s.busyUntil = due;
                if (due > now() + 1) correct(s, c.x(), c.y(), c.z());
                if (due > now()) return;
            } else if (l.what instanceof ToServer.Crush h && s.busyUntil < 0) {
                double due = !Hammer.is(h.item()) || !s.bag.containsKey(h.item()) ? l.at : s.toil.due(Gears.key(h.x(), h.y(), h.z()), world.get(h.x(), h.y(), h.z()), Hammer.blows(world, Hammer.cells(world, h.x(), h.y(), h.z(), h.axis()), h.item(), k -> s.laid.stream().anyMatch(o -> o.cell == k && ticks - o.at <= TAKE_BACK)), l.at); s.busyUntil = due;
                if (due > now() + 1) refuse(s, h);
                if (due > now()) return;
            }
            s.queue.poll(); s.busyUntil = -1; double x = s.x, y = s.y, z = s.z; s.x = l.x; s.y = l.y; s.z = l.z; // from where it was done
            if (l.what instanceof ToServer.Dig d) { if (held(s, d.x(), d.y(), d.z())) thud(s); else if (inReach(s, d.x(), d.y(), d.z())) s.toil.begin(Gears.key(d.x(), d.y(), d.z()), world.get(d.x(), d.y(), d.z()), l.at); } else { ToServer m = inHand(s, l.what); if (m != null) handle(s, m); }
            s.x = x; s.y = y; s.z = z;
        }
    }
    /** Their client has dug this away already, and here it waits for its time. */
    private boolean dugSoon(Session s, long cell) { for (Late l : s.queue) if (l.what instanceof ToServer.Break b && Gears.key(b.x(), b.y(), b.z()) == cell || l.what instanceof ToServer.Carve c && Gears.key(c.x(), c.y(), c.z()) == cell || l.what instanceof ToServer.Crush h && Hammer.cells(world, h.x(), h.y(), h.z(), h.axis()).stream().anyMatch(c -> Gears.key(c[0], c[1], c[2]) == cell)) return true; return false; }
    /** Nobody works with a thing they do not have: such a hand is empty. Null if nothing is left to do. */
    private static ToServer inHand(Session s, ToServer m) {
        return switch (m) {
            case ToServer.Use u when u.item() != 0 && !s.bag.containsKey(u.item()) -> new ToServer.Use(u.x(), u.y(), u.z(), 0, true);
            case ToServer.Crush h when !s.bag.containsKey(h.item()) -> new ToServer.Crush(h.x(), h.y(), h.z(), h.axis(), 0);
            case ToServer.Turn t when s.bag.keySet().stream().noneMatch(i -> Items.tool(i) == Items.Tool.HAMMER) -> null;
            default -> m;
        };
    }
    /** Strokes that a cut takes, by what comes off. None for adding and turning; one for what this player laid, and for taking back what was just added. */
    private int strokes(Session s, ToServer.Carve c) {
        Block b = world.get(c.x(), c.y(), c.z()); long cell = Gears.key(c.x(), c.y(), c.z()); if (!b.shapeable() || !Shapes.legal(c.after())) return 0; int off = Shapes.volume(world.shape(c.x(), c.y(), c.z())) - Shapes.volume(c.after()); if (off <= 0) return 0;
        return fresh(s, cell, b) || s.cuts.stream().anyMatch(o -> ticks - o.at <= TAKE_BACK && o.undoes(cell, b, c.before(), c.after())) ? 1 : Digging.strokes(b, off);
    }
    /** Shows a client that nothing happened. */
    private void refuse(Session s, ToServer m) {
        switch (m) { case ToServer.Crush h -> { for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { int[] c = Hammer.around(h.x(), h.y(), h.z(), h.axis(), a, b); correct(s, c[0], c[1], c[2]); } } case ToServer.Break b -> correct(s, b.x(), b.y(), b.z()); case ToServer.Place p -> correct(s, p.x(), p.y(), p.z()); case ToServer.Carve c -> correct(s, c.x(), c.y(), c.z()); default -> { } }
    }
    private void change(Session s, Mode to) throws IOException {
        if (to == s.mode) { note(s, to.says); return; }
        Mode from = s.mode; for (Late l : s.queue) refuse(s, l.what); s.queue.clear(); s.busyUntil = -1; s.toil.stop();
        // What was built or cut under other rules cannot be taken back under these.
        s.laid.clear(); s.cuts.clear(); s.crushed.clear(); s.chest = null; s.mode = to; s.link.send(new ToClient.Mode(to)); note(s, to.says);
        if (!to.touches()) rafts.leave(s.id);
        if (from == Mode.SPECTATOR) { double[] p = room(s.x, s.y, s.z); put(s, p[0], p[1], p[2]); } else s.footing.reset(s.x, s.y, s.z, now());
    }
    private double footingAt;
    /** Whoever hangs in the air and says nothing about it comes down as well. */
    private void tickFootings() {
        double now = now(), dt = Math.max(0, now - footingAt); footingAt = now;
        for (Session s : sessions) if (s.name != null && s.mode == Mode.SURVIVAL && !s.footing.waits(world, s.x, s.y, s.z, s.known.contains(Chunk.key((int) Math.floor(s.x) >> 4, (int) Math.floor(s.z) >> 4)), rafts.holds(s.x, s.y, s.z), dt)) { s.pulledBack = now; put(s, s.footing.x, s.footing.y, s.footing.z); }
    }
    /** Moves a player and waits for their client to agree. */
    private void put(Session s, double x, double y, double z) {
        rafts.leave(s.id); s.x = x; s.y = y; s.z = z; s.placedAt = now(); s.footing.reset(x, y, z, now()); s.link.send(new ToClient.Teleport("here", x, y, z, s.yaw, s.pitch));
    }
    /** The nearest place where a player fits. */
    private double[] room(double x, double y, double z) throws IOException {
        y = Math.max(1, Math.min(Chunk.HEIGHT, y)); Body b = new Body(Rules.PLAYER_WIDTH, Rules.PLAYER_HEIGHT); int far = 10, bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
        for (int cz = bz - far >> 4; cz <= bz + far >> 4; cz++) for (int cx = bx - far >> 4; cx <= bx + far >> 4; cx++) load(cx, cz);
        if (fits(b, x, y, z)) return new double[]{x, y, z};
        double[] best = null; double least = 1e9;
        for (int dy = -far; dy <= far; dy++) for (int dz = -far; dz <= far; dz++) for (int dx = -far; dx <= far; dx++) {
            double px = bx + dx + .5, py = by + dy, pz = bz + dz + .5, d = sq(px - x) + sq(py - y) + sq(pz - z); if (d >= least || py < 1 || !fits(b, px, py, pz)) continue;
            least = d; best = new double[]{px, py, pz};
        }
        if (best != null) return best;
        int top = Chunk.HEIGHT; while (top > 1 && !world.get(bx, top - 1, bz).solid()) top--; return new double[]{bx + .5, top, bz + .5};
    }
    private boolean fits(Body b, double x, double y, double z) { b.x = x; b.y = y; b.z = z; return !b.collides(world) && world.get((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)).fluid() != Block.LAVA; }

    private void handle(Session s, ToServer message) throws IOException {
        if (s.name == null && !(message instanceof ToServer.Join)) return;
        switch (message) {
            case ToServer.Join j -> {
                if (s.name != null) return;
                s.name = j.name(); s.view = Math.max(2, Math.min(MAX_VIEW, j.viewRadius()));
                boolean fresh = !storage.knows(s.name); s.bag = storage.loadBag(s.name); s.mode = storage.loadMode(s.name); Mode was = s.mode; if (j.mode() != null) s.mode = j.mode(); s.bed = storage.loadBed(s.name); s.bars = storage.loadBars(s.name); s.book = storage.loadBook(s.name); if (storage.loadMeal(s.name) instanceof Map.Entry<Meal, Integer> m && m.getValue() > 0) { s.meal = m.getKey(); s.full = m.getValue(); }
                double[] p = storage.loadPlayer(s.name);
                if (p == null) { p = spawn(); s.bars = new String[]{"", ""}; }
                if (was == Mode.SPECTATOR && s.mode != was) { double[] free = room(p[0], p[1], p[2]); p[0] = free[0]; p[1] = free[1]; p[2] = free[2]; }
                s.x = p[0]; s.y = p[1]; s.z = p[2]; s.yaw = (float) p[3]; s.pitch = (float) p[4];
                s.link.send(new ToClient.Welcome(s.id, s.x, s.y, s.z, s.yaw, s.pitch)); showBag(s); if (s.bars != null) s.link.send(new ToClient.Bars(s.bars[0], s.bars[1])); showBook(s); s.link.send(sky.message()); stars.messages().forEach(s.link::send); s.link.send(new ToClient.Mode(s.mode)); if (s.meal != null) s.link.send(new ToClient.Fed(s.meal, s.full, false)); note(s, s.mode.says); s.footing.reset(s.x, s.y, s.z, now()); if (s.mode.touches()) rafts.back(s.id, s.name, s.x, s.z);
                if (fresh || s.mode != was) save(s); // or a new world comes back in another mode if the game dies before the first save
            }
            // Speed, and jumps past a wall in one step, are still trusted; check them here before allowing strangers to connect.
            case ToServer.Move m -> {
                if (!Double.isFinite(m.x()) || !Double.isFinite(m.y()) || !Double.isFinite(m.z())) return;
                // Just put somewhere: what was sent before the client knew does not count.
                if (now() - s.placedAt < 1) { if (sq(m.x() - s.x) + sq(m.y() - s.y) + sq(m.z() - s.z) > 16) return; s.placedAt = -9; }
                if (s.mode == Mode.SURVIVAL && !s.footing.allows(world, m.x(), m.y(), m.z(), now(), s.known.contains(Chunk.key((int) Math.floor(m.x()) >> 4, (int) Math.floor(m.z()) >> 4)), rafts.holds(m.x(), m.y(), m.z()), cell -> dugSoon(s, cell))) { if (now() - s.pulledBack > .4) { s.pulledBack = now(); put(s, s.footing.x, s.footing.y, s.footing.z); } return; }
                { s.x = m.x(); s.y = m.y(); s.z = m.z(); s.yaw = m.yaw(); s.pitch = m.pitch(); }
            }
            case ToServer.Bars b -> { if (b.bars() != null && b.known() != null && b.bars().length() <= 4000 && b.known().length() <= 30000) s.bars = new String[]{b.bars(), b.known()}; }
            case ToServer.Dig d -> { } // only counts in survival
            case ToServer.Turn u -> { Gears.Part p = gears.get(u.x(), u.y(), u.z()); if (p != null && p.kind == Block.SPRING_PAD && inReach(s, u.x(), u.y(), u.z())) { p.item = Springs.turned(p.item); gears.changed.add(p); } }
            case ToServer.Peg g -> { Tune t = tunes.get(Gears.key(g.x(), g.y(), g.z())); if (t != null && inReach(s, g.x(), g.y(), g.z()) && t.flip(g.step(), g.note())) sing(g.x(), g.y(), g.z()); }
            case ToServer.Crank c -> { Tune t = tunes.get(Gears.key(c.x(), c.y(), c.z())); if (t != null && inReach(s, c.x(), c.y(), c.z())) { t.turn = t.turn + 1 & 3; sing(c.x(), c.y(), c.z()); } }
            case ToServer.Break b -> {
                if (inReach(s, b.x(), b.y(), b.z()) && world.get(b.x(), b.y(), b.z()) == Block.PEG_DRUM) s.tune = tunes.get(Gears.key(b.x(), b.y(), b.z()));
                if (inReach(s, b.x(), b.y(), b.z()) && world.get(b.x(), b.y(), b.z()).breakable() && !held(s, b.x(), b.y(), b.z())) dig(s, b.x(), b.y(), b.z(), b.item());
                else { correct(s, b.x(), b.y(), b.z()); if (held(s, b.x(), b.y(), b.z())) thud(s); }
            }
            case ToServer.Crush h -> crush(s, h);
            case ToServer.Restore r -> restore(s, r);
            case ToServer.Place p -> {
                Block block = p.block() > 0 && p.block() < Block.values().length ? Block.of(p.block()) : Block.AIR;
                if (Fittings.is(block)) { fit(s, p, block); return; }
                Block there = world.get(p.x(), p.y(), p.z()); int was = world.shape(p.x(), p.y(), p.z()), shape = p.shape();
                // Either into a free cell, or more of the same block to what is there already.
                boolean adds = there == block && was != 0 && Shapes.octants(was) && Shapes.octants(shape) && Shapes.mask(shape) != was && (Shapes.mask(shape) & was) == was;
                int cost = adds ? Shapes.volume(shape) - Shapes.volume(was) : Shapes.volume(shape);
                boolean fits = block.placeable() && (shape == 0 || block.shapeable() && Shapes.legal(shape) && (!block.loose() || Placing.lies(shape))) && inReach(s, p.x(), p.y(), p.z()) && (adds || there.replaceable() && world.stands(block, p.x(), p.y(), p.z())) && !(block.solid() && occupied(p.x(), p.y(), p.z(), shape));
                if (fits && (!p.bag() || pay(s, block, cost))) {
                    if (there.crop()) dug(there, 0, p.x() + .5, p.y() + .35, p.z() + .5);
                    set(p.x(), p.y(), p.z(), block, block.leafy() || Digging.lumpy(block) ? Shapes.PLACED : block == Block.TRELLIS && p.axis() == 2 ? Farming.ALONG_Z : shape); if (p.bag() && !adds) lay(s, p.x(), p.y(), p.z(), block); if (block.machine() || block.solid() || block == Block.TRELLIS) level(p.x(), p.y() - 1, p.z()); adjust(p.x(), p.y(), p.z(), true, p.bag() ? s : null);
                    boolean stays = !block.machine() || install(p, block);
                    // A drum that was taken up keeps its tune for the next one that is put down.
                    if (stays && block == Block.PEG_DRUM) { if (s.tune != null) tunes.put(Gears.key(p.x(), p.y(), p.z()), s.tune); s.tune = null; sing(p.x(), p.y(), p.z()); }
                    if (!stays && p.bag()) drop(p.block(), 1, p.x() + .5, p.y() + .35, p.z() + .5);
                } else correct(s, p.x(), p.y(), p.z());
            }
            case ToServer.Carve c -> {
                Block b = world.get(c.x(), c.y(), c.z());
                boolean may = !held(s, c.x(), c.y(), c.z()) && b.shapeable() && !Shapes.grown(c.before()) && inReach(s, c.x(), c.y(), c.z()) && world.shape(c.x(), c.y(), c.z()) == c.before() && c.after() != c.before() && Shapes.legal(c.after()) && (!b.loose() || Placing.lies(c.after()))
                    && c.tool() == Items.of(Items.Material.CHISEL) && (!c.bag() || s.bag.containsKey(c.tool())) && !occupied(c.x(), c.y(), c.z(), c.after());
                int more = Shapes.volume(c.after()) - Shapes.volume(c.before());
                long cell = Gears.key(c.x(), c.y(), c.z()); Block crumbs = fresh(s, cell, b) ? b : Items.crumbs(b); s.cuts.removeIf(o -> ticks - o.at > TAKE_BACK); Cut back = s.cuts.stream().filter(o -> o.undoes(cell, b, c.before(), c.after())).findFirst().orElse(null);
                boolean undone = may && c.bag() && more > 0 && back != null && crumbs != b && pay(s, crumbs, more);
                if (!may || c.bag() && more > 0 && !undone && !pay(s, b, more)) { correct(s, c.x(), c.y(), c.z()); return; }
                if (c.bag() && more < 0) { Items.gain(s.bag, Items.pieces(crumbs), -more); showBag(s); }
                List<Cut> kept = new ArrayList<>(s.cuts); if (undone || more < 0 && back != null) kept.remove(back);
                set(c.x(), c.y(), c.z(), b, c.after()); s.cuts.clear(); s.cuts.addAll(kept); // set forgets what was cut here
                if (c.bag() && more < 0 && crumbs != b) { s.cuts.addFirst(new Cut(cell, b, Shapes.ground(c.before()) ? c.before() & ~Shapes.NATURAL : c.before(), c.after(), ticks)); if (s.cuts.size() > Rules.TAKE_BACK_COUNT) s.cuts.removeLast(); }
                else if (c.bag() && more > 0 && !undone) { s.cuts.addFirst(new Cut(cell, b, c.before(), c.after(), ticks)); if (s.cuts.size() > Rules.TAKE_BACK_COUNT) s.cuts.removeLast(); } adjust(c.x(), c.y(), c.z(), false, null);
            }
            case ToServer.Stow w -> {
                long key = Gears.key(w.x(), w.y(), w.z()); Chest c = chests.get(key); if (furnaces.containsKey(key)) { stoke(s, w, key); return; }
                if (c == null || w.count() < 1 || !Items.valid(w.item()) && !Items.gear(w.item()) || !inReach(s, w.x(), w.y(), w.z())) return;
                if (w.in()) { int n = c.put(w.item(), Math.min(w.count(), s.bag.getOrDefault(w.item(), 0))); if (n > 0 && s.bag.merge(w.item(), -n, Integer::sum) <= 0) s.bag.remove(w.item()); else if (n == 0) note(s, "The chest is full."); }
                else { int n = c.take(w.item(), w.count()); if (n > 0) Items.gain(s.bag, w.item(), n); }
                showBag(s); showChest(key);
            }
            case ToServer.Use u -> {
                if (inReach(s, u.x(), u.y(), u.z()) && seals.use(u.x(), u.y(), u.z(), history, t -> note(s, t))) return;
                if (inReach(s, u.x(), u.y(), u.z()) && (bucket(s, u) || cook(s, u) || fitting(s, u) || farm(s, u))) return;
                if (inReach(s, u.x(), u.y(), u.z()) && world.get(u.x(), u.y(), u.z()) == Block.CHEST) { s.chest = Gears.key(u.x(), u.y(), u.z()); chests.computeIfAbsent(s.chest, k -> new Chest()); sendChest(s, true); String l = terrain.works.ledger(u.x(), u.y(), u.z()); if (l != null) note(s, l); return; }
                Gears.Part p = gears.get(u.x(), u.y(), u.z());
                if (p == null || !inReach(s, u.x(), u.y(), u.z())) return;
                if (p.kind == Block.CRAFTER && p.work == 0) {
                    if (p.item != 0) spill(p);
                    else if (Items.valid(u.item()) && (!u.bag() || take(s, u.item()))) p.item = u.item();
                    gears.changed.add(p);
                }
                if (p.kind == Block.FUNNEL_IN || p.kind == Block.FUNNEL_OUT) { p.item = p.item == u.item() || !Items.valid(u.item()) ? 0 : u.item(); gears.changed.add(p); }
                if (p.kind == Block.BELT) for (Drop d : List.copyOf(drops)) if (Math.floor(d.body.x) == p.x && Math.floor(d.body.z) == p.z && d.body.y >= p.y + .9 && d.body.y < p.y + 1.6) { Items.gain(s.bag, d.item, d.count); showBag(s); lose(d); }
                if (p.kind == Block.SPRING_PAD && Items.tool(u.item()) == Items.Tool.HAMMER) { p.item = Springs.stronger(p.item); gears.changed.add(p); }
                if (p.kind != Block.MOTOR) return;
                int at = 0; while (at < MOTOR_SPEEDS.length - 1 && MOTOR_SPEEDS[at] != p.drive) at++;
                // Skip over speeds that the machine behind it cannot take.
                for (int i = 1; i <= MOTOR_SPEEDS.length && !gears.drive(p, MOTOR_SPEEDS[(at + i) % MOTOR_SPEEDS.length]); i++) { }
            }
            case ToServer.Throw t -> {
                boolean gear = Items.gear(t.item()); if (!gear && !Items.valid(t.item()) || t.count() < 1 || t.count() > 64) return;
                int n = 0; while (n < t.count() && (!t.bag() && !gear || take(s, t.item()))) n++;
                if (n == 0) return;
                double yaw = Math.toRadians(s.yaw), pitch = Math.toRadians(s.pitch);
                Drop d = drop(t.item(), n, s.x, s.y + Rules.EYE - .3, s.z); d.wait = 30;
                d.body.vx = Math.sin(yaw) * Math.cos(pitch) * 6; d.body.vy = 2 - Math.sin(pitch) * 6; d.body.vz = -Math.cos(yaw) * Math.cos(pitch) * 6;
            }
            case ToServer.Visit v -> { if (!honest(s)) visit(s, v.place()); }
            case ToServer.Spot o -> spot(s, o);
            case ToServer.Eat e -> eat(s, e);
            case ToServer.Craft c -> craft(s, c);
            case ToServer.Give g -> give(s, g.item(), g.count());
            case ToServer.Say t -> say(s, t.text());
            case ToServer.Launch l -> { if (l.bag() && !s.bag.containsKey(RAFT)) return; if (rafts.launch(s.eye(), l.x(), l.y(), l.z(), l.yaw()) == null) note(s, "It does not fit there."); else if (l.bag()) take(s, RAFT); }
            case ToServer.TakeRaft t -> { if (rafts.pick(s.eye(), t.id())) { Items.gain(s.bag, RAFT, 1); showBag(s); } }
            case ToServer.Board b -> { String no = rafts.board(s.eye(), b.id()); if (no != null) note(s, no); }
            case ToServer.Leave l -> rafts.leave(s.id);
            case ToServer.Hold h -> s.held = h.item();
            case ToServer.Strike k -> herds.strike(s.eye(), k.id());
            case ToServer.Tend t -> { if (!t.bag() || s.bag.containsKey(t.item())) { if (herds.tend(s.eye(), t.id(), t.item()) && t.bag() && t.item() == Items.of(Items.Material.WHEAT)) take(s, t.item()); } }
            case ToServer.Ignite i -> { if (inReach(s, i.x(), i.y(), i.z()) && world.get(i.x(), i.y(), i.z()) == Block.TNT) light(i.x(), i.y(), i.z(), Rules.FUSE_TICKS); }
        }
    }

    /** False if it would jam, so that it popped off again. */
    private boolean install(ToServer.Place p, Block block) {
        int axis = Math.floorMod(p.axis(), 3); if (axis == 1 && (block == Block.WATER_WHEEL || block == Block.PRESS || block == Block.CRUSHING_WHEEL || block == Block.CRAFTER || block == Block.BELT || block == Block.PEG_DRUM || block == Block.CHIME)) axis = 0;
        Gears.Part part = new Gears.Part(p.x(), p.y(), p.z(), block, axis);
        part.drive = block == Block.MOTOR ? MOTOR_SPEEDS[0] : block == Block.WATER_WHEEL ? Gears.flow(world, p.x(), p.y(), p.z(), axis) : 0;
        if (block == Block.SPRING_PAD) { part = new Gears.Part(p.x(), p.y(), p.z(), block, 0); part.item = Springs.item(Math.floorMod(p.axis(), 6), 0); }
        if (gears.add(part)) { if (block == Block.PEG_DRUM) tunes.put(Gears.key(part.x, part.y, part.z), new Tune()); return true; }
        set(p.x(), p.y(), p.z(), Block.AIR);
        return false;
    }
    /** Tells everyone near the pegs of a drum. */
    private void sing(int x, int y, int z) { Tune t = tunes.get(Gears.key(x, y, z)); long key = Chunk.key(x >> 4, z >> 4); for (Session s : sessions) if (s.known.contains(key)) s.link.send(new ToClient.Drum(x, y, z, t.pegs.clone(), (byte) t.turn)); }
    private void tell(Gears.Part p) {
        long key = Chunk.key(p.x >> 4, p.z >> 4);
        for (Session s : sessions) if (s.known.contains(key)) s.link.send(new ToClient.Machine(p.x, p.y, p.z, (byte) p.axis, p.speed, p.item));
    }

    // ---- items ----

    private void note(Session s, String text) { s.link.send(new ToClient.Note(text)); }
    private void give(Session s, int item, int count) { if (!Items.valid(item) || count < 1 || count > 9999) return; Items.gain(s.bag, item, count); showBag(s); }

    private void craft(Session s, ToServer.Craft c) {
        if (c.recipe() < 0 || c.recipe() >= Items.recipes().size()) return;
        Items.Recipe r = Items.recipes().get(c.recipe()); if (r.method() != Items.Method.CRAFT) return;
        if (!r.affordable(s.bag)) { if (now() - s.lackedAt > 4) { s.lackedAt = now(); note(s, "Not everything for that is in your bag."); } return; }
        if (c.crafters()) {
            Set<Gears.Part> seen = new HashSet<>();
            for (Gears.Part p : List.copyOf(gears.all())) {
                if (p.kind != Block.CRAFTER || sq(p.x - s.x) + sq(p.y - s.y) + sq(p.z - s.z) > 144 || !seen.add(p)) continue;
                List<Gears.Part> grid = gears.grid(p); seen.addAll(grid);
                if (grid.stream().anyMatch(q -> q.item != 0 || q.work != 0) || !Gears.lay(grid, r.grid())) continue;
                for (Gears.Part q : grid) { take(s, q.item); gears.changed.add(q); }
                note(s, "The crafters are filled."); return;
            }
            note(s, "No empty crafters of that shape within 12 blocks."); return;
        }
        if (!r.byHand()) { note(s, "Too big to make by hand. Build crafters in that shape."); return; }
        int n = 0;
        for (; n < Math.min(64, c.times()) && r.affordable(s.bag); n++) {
            r.needs().forEach((item, count) -> { if (s.bag.merge(item, -count, Integer::sum) <= 0) s.bag.remove(item); });
            s.bag.merge(r.out().item(), r.out().count(), Integer::sum);
        }
        showBag(s);
    }

    /** Every command, for /help and for completing them while typing. */
    public static final List<String> COMMANDS = List.of("/help", "/what (names the structure)", "/give ITEM COUNT", "/tp X Y Z", "/visit PLACE", "/where", "/past (who lived here)", "/seed", "/fly", "/recipe ITEM", "/time (or set HOUR, stop, run)", "/weather rain (or clear, off, on)", "/star (or off, on)", "/clear", "/home (to your bed)", "/creative", "/survival", "/spectator");
    private void say(Session s, String text) throws IOException {
        if (text.length() > 200) return;
        if (!text.startsWith("/")) { for (Session o : sessions) if (o.name != null) note(o, s.name + ": " + text); return; }
        String[] w = text.trim().split("\\s+");
        try {
            switch (w[0].toLowerCase(Locale.ROOT)) {
                case "/help" -> { for (String c : COMMANDS) note(s, c); }
                case "/creative", "/survival", "/spectator" -> change(s, Mode.named(w[0].substring(1)));
                case "/give" -> {
                    if (s.mode != Mode.CREATIVE) { note(s, "Only creative players get things from nowhere."); return; }
                    boolean counted = w.length > 2 && w[w.length - 1].matches("\\d+"); String name = String.join("_", Arrays.copyOfRange(w, 1, counted ? w.length - 1 : w.length));
                    int item = Items.named(name), n = counted ? Math.min(9999, Integer.parseInt(w[w.length - 1])) : 1;
                    if (item == 0) note(s, "There is no " + (name.isEmpty() ? "item without a name" : name) + "."); else { give(s, item, n); note(s, n + " " + Items.name(item).replace('_', ' ') + " put in your bag."); }
                }
                case "/tp" -> { if (honest(s)) return; move(s, "tp", Double.parseDouble(w[1]), Double.parseDouble(w[2]), Double.parseDouble(w[3])); }
                case "/visit" -> { if (honest(s)) return; String place = w[1].toUpperCase(Locale.ROOT); if (!visit(s, place)) note(s, "No such place. Try volcano, sea_pagoda, old_bridge, swamp or jungle."); }
                case "/where" -> note(s, String.format(Locale.ROOT, "%.0f %.0f %.0f, %s", s.x, s.y, s.z, terrain.biome((int) Math.floor(s.x), (int) Math.floor(s.z)).name().toLowerCase(Locale.ROOT).replace('_', ' ')));
                case "/what", "/wits" -> whatIsThat(s);
                case "/time", "/weather" -> { if (w.length > 1 && honest(s)) return; note(s, sky.command(w, random, s.x, s.z)); }
                case "/star" -> { if (honest(s)) return; if (!s.mode.touches()) { note(s, "Spectators leave the stars where they are. /creative, and one comes down."); return; } note(s, stars.command(w, random, s.x, s.z, places(), terrain, land)); }
                case "/home" -> home(s);
                case "/past" -> {
                    int x = (int) Math.floor(s.x), z = (int) Math.floor(s.z); List<String> l = Tale.place(history.at(x, z), HistoryBook.cell(x, z));
                    if (l.isEmpty()) note(s, "Nobody ever lived here."); for (String t : l) note(s, t);
                }
                case "/seed" -> note(s, "Seed " + terrain.seed);
                case "/clear" -> { s.bag.clear(); showBag(s); note(s, "Your bag is empty now."); }
                default -> note(s, "Unknown command. /help lists them.");
            }
        } catch (ArrayIndexOutOfBoundsException | NumberFormatException e) {
            note(s, "Use it like this: " + COMMANDS.stream().filter(c -> c.startsWith(w[0].toLowerCase(Locale.ROOT))).findFirst().orElse("/help"));
        }
    }
    /** In survival ways are walked, and time, weather and stars come by themselves. */
    private boolean honest(Session s) { if (s.mode != Mode.SURVIVAL) return false; note(s, "Not in survival. /creative or /spectator, and it works."); return true; }
    /** Names the landmark the player looks at, however far off, or else the one around them, or else the nearest. */
    private void whatIsThat(Session s) {
        double yaw = Math.toRadians(s.yaw), pitch = Math.toRadians(s.pitch), dx = Math.sin(yaw) * Math.cos(pitch), dy = -Math.sin(pitch), dz = -Math.cos(yaw) * Math.cos(pitch); Landmark m = null;
        for (double d = 0; d < 280 && m == null; d += .5) {
            int x = (int) Math.floor(s.x + dx * d), y = (int) Math.floor(s.y + Rules.EYE + dy * d), z = (int) Math.floor(s.z + dz * d); Block b = world.get(x, y, z);
            if (b == Block.AIR || b == Block.WATER) continue;
            m = terrain.at(x, y, z); break;
        }
        int px = (int) Math.floor(s.x), pz = (int) Math.floor(s.z);
        if (m == null) m = terrain.at(px, (int) s.y, pz);
        if (m != null) { note(s, "That is " + title(m)); return; }
        Landmark best = null; double near = 1e9;
        for (Landmark.Kind k : Landmark.Kind.values()) { Landmark q = terrain.find(k.name(), px, pz); if (q != null && Math.hypot(q.x() - px, q.z() - pz) < near) { best = q; near = Math.hypot(q.x() - px, q.z() - pz); } }
        if (best == null) { note(s, "No structure here."); return; }
        String[] way = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        note(s, "No structure here. The nearest is " + title(best) + ", " + Math.round(near) + " blocks " + way[Math.floorMod((int) Math.round(Math.atan2(best.x() - px, pz - best.z()) / (Math.PI / 4)), 8)] + ".");
    }
    private static String title(Landmark m) { String n = m.kind().name().toLowerCase(Locale.ROOT).replace('_', ' '); return ("aeiou".indexOf(n.charAt(0)) >= 0 ? "an " : "a ") + n; }

    private void move(Session s, String place, double x, double y, double z) {
        if (!(Math.abs(x) < 1e6 && Math.abs(z) < 1e6 && Math.abs(y) < 1000)) { note(s, "That is too far away."); return; }
        s.x = x; s.y = y; s.z = z; s.footing.reset(x, y, z, now()); s.link.send(new ToClient.Teleport(place, x, y, z, s.yaw, s.pitch));
    }

    private Drop drop(int item, int count, double x, double y, double z) {
        Drop d = new Drop(nextId(), item, count); d.body.x = x; d.body.y = y; d.body.z = z;
        d.body.vx = random.nextDouble() - .5; d.body.vy = 1.5; d.body.vz = random.nextDouble() - .5;
        if (item != 0 && count > 0) drops.add(d);
        return d;
    }
    private void lose(Drop d) { drops.remove(d); broadcast(d.body, new ToClient.DropGone(d.id)); }
    /** Uses up one of a pile. */
    private void useOne(Drop d) { if (--d.count <= 0) lose(d); else show(d); }
    private void show(Drop d) { broadcast(d.body, new ToClient.Drop(d.id, d.item, d.count, d.body.x, d.body.y, d.body.z)); }
    private void showBag(Session s) { armoury.tell(s.bag.keySet(), true, s.told, s.link::send); s.link.send(new ToClient.Bag(s.bag.keySet().stream().mapToInt(i -> i).toArray(), s.bag.values().stream().mapToInt(i -> i).toArray())); }
    private void sendChest(Session s, boolean open) {
        Chest c = chests.get(s.chest); if (c == null) return; long k = s.chest; armoury.tell(c.items.keySet(), false, s.told, s.link::send);
        s.link.send(new ToClient.Chest((int) (k >> 38), (int) (k << 52 >> 52), (int) (k << 26 >> 38), c.items.keySet().stream().mapToInt(i -> i).toArray(), c.items.values().stream().mapToInt(i -> i).toArray(), open));
    }
    private void showChest(long key) { for (Session s : sessions) if (s.chest != null && s.chest == key) sendChest(s, false); }
    /** What this player digs with. In survival it has to be in the bag, whatever the client says; whoever builds for free gets no more for a good tool. */
    private static int tool(Session s, int item) { return s.mode == Mode.SURVIVAL && s.bag.containsKey(item) ? item : 0; }
    private void dig(Session s, int x, int y, int z, int item) {
        Block was = world.get(x, y, z); int shape = was.machine() ? 0 : world.shape(x, y, z);
        if (!Shapes.grown(shape)) { if (was != Block.TRELLIS && fresh(s, Gears.key(x, y, z), was)) back(was, shape, x + .5, y + .35, z + .5); else dug(was, shape, tool(s, item), x + .5, y + .35, z + .5); set(x, y, z, Block.AIR); return; }
        // Whoever keeps digging has not read the warning yet: it takes a pause to confirm it.
        if (s.warned == Gears.key(x, y, z) && ticks - s.warnedAt < 20) { s.warnedAt = ticks; correct(s, x, y, z); return; }
        Map<Long, Integer> gone = Map.of(Gears.key(x, y, z), shape); world.set(x, y, z, Block.AIR);
        List<int[]> arms = new ArrayList<>(); List<Felling.Part> parts = Felling.cut(world, gone, (ax, ay, az, b, to) -> { arms.add(new int[]{ax, ay, az, world.shape(ax, ay, az)}); world.set(ax, ay, az, b, to); });
        int carried = 0; for (Felling.Part p : parts) carried += Felling.carried(world, p);
        boolean warn = carried >= 3 && !(s.warned == Gears.key(x, y, z) && ticks - s.warnedAt < 200);
        for (int[] a : arms) { Block b = world.get(a[0], a[1], a[2]); int to = world.shape(a[0], a[1], a[2]); world.set(a[0], a[1], a[2], b, a[3]); if (!warn) set(a[0], a[1], a[2], b, to); }
        world.set(x, y, z, was, shape);
        if (warn) { s.warned = Gears.key(x, y, z); s.warnedAt = ticks; correct(s, x, y, z); s.link.send(new ToClient.Note("This holds up your building. Stop, then dig again to fell it.")); return; }
        dug(was, shape, x + .5, y + .35, z + .5); set(x, y, z, Block.AIR); for (Felling.Part p : parts) fell(p, x, y, z, s.x, s.z);
    }

    /** Wood in the air, and where its yield will lie. */
    private record Felled(double at, Map<Block, Integer> eighths, List<double[]> spots) {}
    private final List<Felled> felled = new ArrayList<>();
    /** Takes part of a tree out of the world and shows it coming down, away from whoever stands at (fx, fz). */
    private void fell(Felling.Part p, int cx, int cy, int cz, double fx, double fz) {
        double ax = cx + .5 - fx, az = cz + .5 - fz; boolean alongX = Math.abs(ax) > Math.abs(az); int dx = alongX ? ax > 0 ? 1 : -1 : 0, dz = alongX ? 0 : az > 0 ? 1 : -1;
        double hx = cx + .5 + dx * .5, hy = cy + 1, hz = cz + .5 + dz * .5; int n = p.wood().size() + p.leaves().size(), top = cy + 1, i = 0; int[] cells = new int[n * 5]; Map<Block, Integer> eighths = new EnumMap<>(Block.class);
        Set<Long> part = new HashSet<>(p.wood()); part.addAll(p.leaves());
        for (List<Long> l : List.of(p.wood(), p.leaves())) for (long k : l) {
            int x = Felling.x(k), y = Felling.y(k), z = Felling.z(k), s = world.shape(x, y, z); Block b = world.get(x, y, z);
            cells[i++] = x - cx; cells[i++] = y - cy; cells[i++] = z - cz; cells[i++] = b.ordinal(); cells[i++] = s;
            if (l == p.wood()) { eighths.merge(b, Shapes.volume(s), Integer::sum); top = Math.max(top, y); }
        }
        double tall = top - cy, stop = 0, drop = 0, seconds; List<double[]> spots = new ArrayList<>();
        if (p.trunk()) {
            stop = 90;
            find: for (int a = 5; a <= 90; a += 5) for (double h = 1; h <= tall; h += .5) {
                double out = Math.sin(Math.toRadians(a)) * h, up = Math.cos(Math.toRadians(a)) * h; int x = (int) Math.floor(hx + dx * out), y = (int) Math.floor(hy + up), z = (int) Math.floor(hz + dz * out);
                Block b = world.get(x, y, z); if (b.solid() && !b.leafy() && !part.contains(Gears.key(x, y, z))) { stop = Math.max(5, a - 5); break find; }
            }
            seconds = Math.max(1, Math.min(2.2, 1.2 * Math.sqrt(tall / 6))) * Math.pow(stop / 90, .4);
            for (double h = .5; h < tall; h++) spots.add(new double[]{hx + dx * Math.sin(Math.toRadians(stop)) * h, hy + Math.cos(Math.toRadians(stop)) * h + .3, hz + dz * Math.sin(Math.toRadians(stop)) * h});
        } else {
            drop = 30; for (long k : p.wood()) { int d = 0; while (d < drop) { int y = Felling.y(k) - d - 1; Block b = world.get(Felling.x(k), y, Felling.z(k)); if (y < 0 || b.solid() && !part.contains(Gears.key(Felling.x(k), y, Felling.z(k)))) break; d++; } drop = d; }
            seconds = Math.max(.15, Math.sqrt(2 * drop / Rules.GRAVITY)); for (long k : p.wood()) spots.add(new double[]{Felling.x(k) + .5, Felling.y(k) - drop + .3, Felling.z(k) + .5});
        }
        Body where = new Body(1, 1); where.x = hx; where.y = hy; where.z = hz;
        broadcast(where, new ToClient.Fell(hx, hy, hz, cells, Math.atan2(dx, dz), stop, drop, seconds));
        for (List<Long> l : List.of(p.leaves(), p.wood())) for (long k : l) set(Felling.x(k), Felling.y(k), Felling.z(k), Block.AIR);
        felled.add(new Felled(ticks + (seconds + (p.trunk() ? .4 : 0)) * Rules.TICKS_PER_SECOND, eighths, spots));
    }
    private void tickFelled(boolean all) {
        for (Felled f : List.copyOf(felled)) {
            if (!all && f.at > ticks) continue; felled.remove(f); int i = 0;
            for (var e : f.eighths.entrySet()) {
                int whole = e.getValue() / 8, rest = e.getValue() % 8, piles = Math.min(24, Math.min(whole, f.spots.size()));
                for (int k = 0; k < piles; k++) { double[] at = free(f.spots.get((int) ((k + .5) * f.spots.size() / piles))); drop(Items.of(e.getKey()), whole / piles + (k < whole % piles ? 1 : 0), at[0], at[1], at[2]); }
                if (rest > 0) { double[] at = free(f.spots.get(0)); drop(Items.pieces(e.getKey()), rest, at[0], at[1], at[2]); }
            }
        }
    }
    /** Lifts a spot out of the ground. */
    private double[] free(double[] p) { double y = p[1]; while (y < Chunk.HEIGHT && world.get((int) Math.floor(p[0]), (int) Math.floor(y), (int) Math.floor(p[2])).solid()) y++; return new double[]{p[0], y, p[2]}; }
    /** Uses up eighths of a block from the bag. */
    private boolean pay(Session s, Block b, int eighths) { if (!(b.shapeable() ? Items.pay(s.bag, b, eighths) : take(s, Items.of(b)))) return false; showBag(s); return true; }
    /** Each of the nine gives what it would give alone. */
    private void crush(Session s, ToServer.Crush h) {
        List<int[]> cells = Hammer.is(h.item()) && h.axis() >= 0 && h.axis() < 3 && inReach(s, h.x(), h.y(), h.z()) ? Hammer.cells(world, h.x(), h.y(), h.z(), h.axis()) : List.of(); List<Broken> all = new ArrayList<>();
        for (int[] c : cells) {
            if (held(s, c[0], c[1], c[2])) { thud(s); continue; }
            Block b = world.get(c[0], c[1], c[2]); if (!Hammer.crushes(b)) continue; int shape = world.shape(c[0], c[1], c[2]); long k = Gears.key(c[0], c[1], c[2]);
            int laid = fresh(s, k, b) ? s.laid.stream().filter(l -> l.cell == k).findFirst().orElseThrow().at : -1; int[] gives = laid < 0 ? Digging.gives(b, shape, tool(s, h.item())) : Digging.returns(b, shape);
            all.add(new Broken(c[0], c[1], c[2], b, shape, laid, gives == null ? 0 : gives[0], gives == null ? 0 : gives[1])); dig(s, c[0], c[1], c[2], h.item());
        }
        if (!all.isEmpty()) { s.crushed.addFirst(new Crushed(all, ticks)); if (s.crushed.size() > Rules.TAKE_BACK_COUNT) s.crushed.removeLast(); }
        refuse(s, h); // shows what stayed, too
    }
    /** All of them or none, and only for exactly what they gave. */
    private void restore(Session s, ToServer.Restore r) {
        s.crushed.removeIf(c -> ticks - c.at > TAKE_BACK); if (!inReach(s, r.x(), r.y(), r.z())) return;
        Crushed c = s.crushed.stream().filter(o -> o.all.getFirst().x == r.x() && o.all.getFirst().y == r.y() && o.all.getFirst().z == r.z()).findFirst().orElse(null); if (c == null) { note(s, "It is too late to put that back."); return; }
        for (Broken b : c.all) if (!world.get(b.x, b.y, b.z).replaceable() || occupied(b.x, b.y, b.z, b.shape)) { note(s, "Something is in the way there."); return; }
        if (r.bag()) {
            // Blocks and loose pieces of them count together, in eighths.
            Map<Block, Integer> blocks = new EnumMap<>(Block.class); Map<Integer, Integer> things = new HashMap<>();
            for (Broken b : c.all) if (b.count > 0) { Block of = b.item >= Items.PIECES ? Block.of(b.item - Items.PIECES) : Items.block(b.item); if (of != Block.AIR && of.shapeable()) blocks.merge(of, b.item >= Items.PIECES ? b.count : b.count * 8, Integer::sum); else things.merge(b.item, b.count, Integer::sum); }
            Map<Integer, Integer> left = new LinkedHashMap<>(s.bag); boolean enough = true;
            for (var e : blocks.entrySet()) enough &= Items.pay(left, e.getKey(), e.getValue());
            for (var e : things.entrySet()) { int n = left.getOrDefault(e.getKey(), 0) - e.getValue(); if (n < 0) enough = false; else if (n == 0) left.remove(e.getKey()); else left.put(e.getKey(), n); }
            if (!enough) { note(s, "That takes everything that came out of it."); return; }
            s.bag = left; showBag(s);
        }
        s.crushed.remove(c); for (Broken b : c.all) { set(b.x, b.y, b.z, b.block, b.shape); if (b.laid >= 0) s.laid.addLast(new Laid(Gears.key(b.x, b.y, b.z), b.block, b.laid)); }
    }
    private static final int TAKE_BACK = Rules.TAKE_BACK_SECONDS * Rules.TICKS_PER_SECOND;
    /** Whether this player laid this block moments ago. */
    private boolean fresh(Session s, long cell, Block b) { s.laid.removeIf(l -> ticks - l.at > TAKE_BACK); return s.laid.stream().anyMatch(l -> l.cell == cell && l.block == b); }
    /** Only for cells filled from empty: added to old stone, nobody could tell the paid part from the rest. */
    private void lay(Session s, int x, int y, int z, Block b) { s.laid.addFirst(new Laid(Gears.key(x, y, z), b, ticks)); if (s.laid.size() > Rules.TAKE_BACK_COUNT) s.laid.removeLast(); }
    /** Gives a block back as it was laid. */
    private void back(Block b, int shape, double x, double y, double z) { int[] n = Digging.returns(b, shape); drop(n[0], n[1], x, y, z); }
    private static Drop still(int item, int count, double x, double y, double z) { Drop d = new Drop(0, item, count); d.body.x = x; d.body.y = y; d.body.z = z; return d; }
    /** Uses a hoe or seeds. False if they do nothing there. */
    private boolean farm(Session s, ToServer.Use u) {
        int x = u.x(), y = u.y(), z = u.z(); Farming.Act act = Farming.act(world, x, y, z, u.item()); if (act == Farming.Act.NONE || act != Farming.Act.PICK && u.bag() && !s.bag.containsKey(u.item())) return false;
        switch (act) {
            case TILL -> { if (world.get(x, y + 1, z) != Block.AIR) { dug(world.get(x, y + 1, z), 0, x + .5, y + 1.3, z + .5); set(x, y + 1, z, Block.AIR); } set(x, y, z, Farming.damp(world, x, y, z) ? Block.WET_FARMLAND : Block.FARMLAND); }
            case SOW -> {
                Farming.Plant p = Farming.plantOf(u.item()); if (u.bag()) take(s, u.item());
                if (world.get(x, y, z) == Block.TRELLIS) { int foot = Farming.foot(world, x, y, z); set(x, foot, z, Block.TRELLIS, world.note(x, foot, z) & Farming.ALONG_Z | p.note(Farming.STEPS)); }
                else if (p != null) set(x, y + 1, z, Block.CROP, p.note(Farming.STEPS)); else set(x, y + 1, z, Farming.crop(u.item()), Farming.STEPS);
            }
            case REAP, PICK -> { // one seed goes straight back
                Block b = world.get(x, y, z); int note = world.note(x, y, z); Farming.Plant p = b.crop() && b != Block.CROP ? null : Farming.plant(note); reap(true, x + .5, y + .35, z + .5); set(x, y, z, b, p == null ? Farming.STEPS : note & ~3 | p.again);
            }
            default -> { }
        }
        return true;
    }
    /** What a plant gives when it comes off, or is picked and goes on growing. Wild ones give less, but always enough to start with. */
    private void reap(boolean stays, double x, double y, double z) { reap(stays, world.get((int) Math.floor(x), (int) Math.floor(y) - 1, (int) Math.floor(z)).farmland(), x, y, z); }
    /** @param tended whether it stands on farmland, or did until just now */
    private void reap(boolean stays, boolean tended, double x, double y, double z) {
        int cx = (int) Math.floor(x), cy = (int) Math.floor(y), cz = (int) Math.floor(z), note = world.note(cx, cy, cz); Block b = world.get(cx, cy, cz); boolean ripe = (note & 3) == 0;
        if (b == Block.TRELLIS) {
            Farming.Plant p = Farming.plant(note); if (!stays) drop(Items.of(b), 1, x, y, z);
            // Only the foot was planted; what climbed up gives nothing before it bears.
            if (p != null && (ripe || tended)) drop(p.item(), ripe ? p.gives : 1, x, y, z);
        } else if (b == Block.CROP) { Farming.Plant p = Farming.plant(note); if (p != null) drop(p.item(), !ripe ? 1 : !tended ? 2 : stays ? p.gives : p.gives + 1, x, y, z); }
        else {
            if (ripe) drop(Farming.grain(b), tended ? 2 : 1, x, y, z);
            int seeds = (ripe ? 1 + random.nextInt(tended ? 3 : 2) : 1) - (stays ? 1 : 0); if (seeds > 0) drop(Farming.seed(b), seeds, x, y, z);
        }
    }
    /** Seconds between looks at the fields. They change together, so that a chunk is not drawn anew for every single plant. */
    private static final int FIELDS = 10;
    /** Soil dries or gets wet, crops grow. Only near players; elsewhere time stands still. */
    private void tickFields() {
        for (long k : List.copyOf(fields)) {
            int x = Felling.x(k), y = Felling.y(k), z = Felling.z(k); Chunk c = world.chunkAt(x, z); Block b = c == null ? Block.AIR : world.get(x, y, z);
            if (b.farmland()) {
                if (world.get(x, y + 1, z).solid()) { set(x, y, z, Block.DIRT); continue; }
                boolean damp = Farming.damp(world, x, y, z); if (damp != (b == Block.WET_FARMLAND)) set(x, y, z, damp ? Block.WET_FARMLAND : Block.FARMLAND);
                else if (!damp && !world.get(x, y + 1, z).grows() && random.nextInt(30) == 0) set(x, y, z, Block.DIRT); // left alone for about five minutes
                continue;
            }
            int note = world.note(x, y, z), left = note & 3; Farming.Plant p = b == Block.CROP || b == Block.TRELLIS ? Farming.plant(note) : null;
            boolean up = p != null && b == Block.TRELLIS && left < 2 && world.get(x, y + 1, z) == b && Farming.plant(world.note(x, y + 1, z)) == null;
            if (!b.grows() || left == 0 && !up || b == Block.TRELLIS && p == null) { fields.remove(k); continue; }
            Block soil = world.get(x, (b == Block.TRELLIS ? Farming.foot(world, x, y, z) : y) - 1, z); Biome land = Biome.of(c.biomes[(z & 15) << 4 | x & 15]); boolean wet = soil == Block.WET_FARMLAND;
            if (!soil.farmland() || !Farming.lit(world, x, y, z)) continue;
            double chance = FIELDS / (p == null ? Farming.pace(b, land, wet) : Farming.pace(p, land, wet));
            if (left > 0 && random.nextDouble() < chance) set(x, y, z, b, note - 1);
            if (up && random.nextDouble() < chance) set(x, y + 1, z, b, world.note(x, y + 1, z) & Farming.ALONG_Z | p.note(Farming.STEPS));
        }
    }
    private void dug(Block b, int shape, double x, double y, double z) { dug(b, shape, 0, x, y, z); }
    /** Drops what a dug block leaves. @param item what it was dug with, or 0 */
    private void dug(Block b, int shape, int item, double x, double y, double z) {
        if (b.grows()) { reap(false, x, y, z); return; }
        if (b == Block.LEAVES && random.nextDouble() < Items.APPLE) drop(Items.of(Items.Material.APPLE), 1, x, y, z);
        int[] n = Digging.gives(b, shape, item); if (n != null) drop(n[0], n[1], x, y, z);
    }
    private boolean take(Session s, int item) {
        int n = s.bag.getOrDefault(item, 0); if (n == 0) return false;
        if (n == 1) s.bag.remove(item); else s.bag.put(item, n - 1);
        showBag(s); return true;
    }
    /** Pushes a crafter's item out of its front. */
    private void spill(Gears.Part p) { if (p.item == 0 || p.kind != Block.CRAFTER) return; out(p, p.item, 1); p.item = 0; }
    private void out(Gears.Part p, int item, int count) {
        int nx = p.axis == 0 ? 1 : 0, nz = 1 - nx, side = world.get(p.x + nx, p.y, p.z + nz).solid() ? -1 : 1;
        Drop d = drop(item, count, p.x + .5 + nx * side * .8, p.y + .35, p.z + .5 + nz * side * .8); d.body.vx = nx * side * 1.5; d.body.vz = nz * side * 1.5;
    }

    // ---- far places ----

    /** Tells what stands on the horizon after a longer way, and stamps the book where the player is. */
    private void travel(Session s) {
        if (s.tall == null || Math.hypot(s.x - s.tallX, s.z - s.tallZ) > Skyline.MOVED || Math.abs(s.y - s.tallY) > Skyline.CLIMBED) {
            s.tall = Skyline.around(terrain, s.x, s.y + Rules.EYE, s.z, s.view * 14); s.tallX = s.x; s.tallY = s.y; s.tallZ = s.z;
            s.link.send(new ToClient.Horizon(s.tall.stream().flatMapToInt(t -> java.util.stream.IntStream.of(t.kind().ordinal(), t.x(), t.z(), t.ground(), t.size(), t.hill(), t.before())).toArray()));
        }
        if (!s.mode.touches()) return; // who flies through walls has not been there
        Landmark m = terrain.at((int) Math.floor(s.x), (int) Math.floor(s.y), (int) Math.floor(s.z));
        if (m != null && s.book.visit(m.kind())) { showBook(s); note(s, "Set foot there: " + title(m) + ". Stamped."); }
    }
    /** Believes the client that nothing is in the way, but not where the place is or where the player looks. */
    private void spot(Session s, ToServer.Spot o) {
        if (s.tall == null || !s.mode.touches()) return;
        for (Skyline.Tall t : s.tall) if (t.x() == o.x() && t.z() == o.z() && t.distance(s.x, s.z) <= Skyline.RANGE && Skyline.pointed(t, s.x, s.y + Rules.EYE, s.z, s.yaw, s.pitch)) {
            int from = Skyline.side(t.x(), t.z(), s.x, s.z); String name = title(new Landmark(t.kind(), t.x(), t.z(), t.ground(), 0));
            if (s.book.see(t.kind(), from)) { showBook(s); note(s, "Sighted: " + name + ", from the " + Skyline.WAYS[from] + ". It is in the book."); }
            return;
        }
    }
    private void showBook(Session s) {
        var p = s.book.pages(); int[] kinds = new int[p.size()], from = new int[p.size()]; boolean[] been = new boolean[p.size()]; int i = 0;
        for (var e : p.entrySet()) { kinds[i] = e.getKey().ordinal(); from[i] = e.getValue().from(); been[i++] = e.getValue().stamped(); }
        s.link.send(new ToClient.Book(kinds, from, been));
    }

    // ---- furnaces, doors, beds, buckets ----

    private void fit(Session s, ToServer.Place p, Block b) {
        int x = p.x(), y = p.y(), z = p.z(), shape = p.shape(); boolean may = inReach(s, x, y, z) && Fittings.fits(world, x, y, z, b, shape); int[] d = may ? Fittings.partner(shape) : null;
        if (may && b.solid()) may = !occupied(x, y, z, shape) && (d == null || !occupied(x + d[0], y + d[1], z + d[2], shape));
        if (!may || p.bag() && !take(s, Items.of(b))) { correct(s, x, y, z); int[] o = Fittings.legal(b, shape) ? Fittings.partner(shape) : null; if (o != null) correct(s, x + o[0], y + o[1], z + o[2]); return; }
        int[][] halves = d == null ? new int[][]{{x, y, z, shape}} : new int[][]{{x, y, z, shape}, {x + d[0], y + d[1], z + d[2], shape | Fittings.FAR}};
        for (int[] h : halves) { Block there = world.get(h[0], h[1], h[2]); if (there.target()) dug(there, 0, h[0] + .5, h[1] + .3, h[2] + .5); }
        for (int[] h : halves) { set(h[0], h[1], h[2], b, h[3]); if (p.bag()) lay(s, h[0], h[1], h[2], b); }
        if (b == Block.FURNACE) adjust(x, y, z, false, null);
    }
    /** Opens doors and furnaces and remembers beds. False if there is none of them. */
    private boolean fitting(Session s, ToServer.Use u) {
        int x = u.x(), y = u.y(), z = u.z(), shape = world.shape(x, y, z);
        switch (world.get(x, y, z)) {
            case DOOR -> { int[] d = Fittings.partner(shape); if (!Fittings.whole(world, x, y, z)) return true; int far = world.shape(x + d[0], y + d[1], z + d[2]); set(x, y, z, Block.DOOR, shape ^ Fittings.OPEN); set(x + d[0], y + d[1], z + d[2], Block.DOOR, far & ~Fittings.OPEN | (shape ^ Fittings.OPEN) & Fittings.OPEN); }
            case BED -> { s.bed = new int[]{x, y, z}; note(s, "You will come back here. /home takes you to your bed."); lie(s, x, y, z); }
            case FURNACE -> { s.chest = Gears.key(x, y, z); furnaces.computeIfAbsent(s.chest, k -> new Furnace()); sendFurnace(s, true); }
            default -> { return false; }
        }
        return true;
    }
    /** One bite takes one thing. A second click while still chewing does nothing, and nothing is eaten for no use. */
    private void eat(Session s, ToServer.Eat e) {
        Meal m = Meal.of(e.item()); if (m == null || ticks - s.bitten < Meal.BITING) return;
        if (!Meal.room(s.meal, m)) { note(s, "No room. You are still full of " + s.meal.says + "."); return; }
        if (e.bag() && !take(s, e.item())) return;
        s.bitten = ticks; if (m.ticks > 0) { s.meal = m; s.full = m.ticks; } s.link.send(new ToClient.Fed(s.meal, s.full, true));
    }
    /** Puts a pan or pot on a furnace, and food into it, over or out of it. False if it is about something else. */
    private boolean cook(Session s, ToServer.Use u) {
        int x = u.x(), y = u.y(), z = u.z(); Block at = world.get(x, y, z); Cookware.Kind mine = Cookware.of(u.item());
        if (at == Block.FURNACE && mine != null) {
            Block there = world.get(x, y + 1, z); if (y + 1 >= Chunk.HEIGHT || !there.replaceable()) { note(s, "Something stands on the stove already."); return true; }
            if (u.bag() && !take(s, u.item())) return true;
            if (there.target()) dug(there, 0, x + .5, y + 1.3, z + .5);
            // The handle comes towards whoever put it there.
            double yaw = Math.toRadians(s.yaw), dx = -Math.sin(yaw), dz = Math.cos(yaw); int way = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 0 : 1 : dz > 0 ? 2 : 3;
            set(x, y + 1, z, Block.COOKWARE, new Cookware(mine).note(way)); return true;
        }
        if (at != Block.COOKWARE) return false;
        int note = world.note(x, y, z); Cookware c = cookware.computeIfAbsent(Gears.key(x, y, z), k -> new Cookware(Cookware.kind(note)));
        if (c.flip()) { }
        else if (!c.done() && Items.valid(u.item()) && (!u.bag() || s.bag.containsKey(u.item()))) { if (!c.put(u.item())) note(s, c.progress() > 0 ? "Too late, it is cooking." : c.contents().size() >= Cookware.MOST ? "Full. Not a crumb more goes in." : "The cook refuses that."); else if (u.bag()) take(s, u.item()); }
        else { int out = c.take(); if (out != 0) { Items.gain(s.bag, out, 1); showBag(s); } }
        show(c, x, y, z); return true;
    }
    /** Brings the note beside a pan or pot up to date. */
    private void show(Cookware c, int x, int y, int z) { int old = world.note(x, y, z), now = c.note(Cookware.way(old)); if (world.get(x, y, z) == Block.COOKWARE && now != old) set(x, y, z, Block.COOKWARE, now); }
    private void tickCookware() {
        for (long k : List.copyOf(cookware.keySet())) {
            Cookware c = cookware.get(k); int x = (int) (k >> 38), y = (int) (k << 52 >> 52), z = (int) (k << 26 >> 38);
            // After a crash the land can be older than this list; nothing may go on cooking where nothing stands.
            if (world.chunkAt(x, z) != null && world.get(x, y, z) != Block.COOKWARE) { cookware.remove(k); continue; }
            Furnace below = furnaces.get(Gears.key(x, y - 1, z)); c.tick(below != null && below.lit()); show(c, x, y, z);
        }
    }
    /** Fills an empty bucket from a spring, or empties a full one into a free cell. False if that is not what was asked. */
    private boolean bucket(Session s, ToServer.Use u) {
        int empty = Items.of(Items.Material.BUCKET), water = Items.of(Items.Material.BUCKET_WATER), lava = Items.of(Items.Material.BUCKET_LAVA), x = u.x(), y = u.y(), z = u.z(); Block there = world.get(x, y, z);
        int gives; Block now;
        if (u.item() == empty && (there == Block.WATER || there == Block.LAVA)) { gives = there == Block.WATER ? water : lava; now = Block.AIR; }
        else if ((u.item() == water || u.item() == lava) && there.replaceable() && !there.source()) { gives = empty; now = u.item() == water ? Block.WATER : Block.LAVA; }
        else return false;
        if (u.bag() && !take(s, u.item())) { correct(s, x, y, z); return true; }
        if (there.target()) dug(there, 0, x + .5, y + .3, z + .5);
        set(x, y, z, now); if (u.bag()) { Items.gain(s.bag, gives, 1); showBag(s); }
        return true;
    }
    // ---- sleep ----

    private static final double SILENT = 10, SETTLE = 3; private static final int ASLEEP = 3 * Rules.TICKS_PER_SECOND; private int asleep;
    /** Whoever plays has a say in the night. Spectators have none, nor has anyone who has not been heard of for a while, as a client reports in every frame. */
    private boolean counts(Session s) { return s.name != null && s.mode.touches() && now() - s.heard < SILENT; }
    private void lie(Session s, int x, int y, int z) {
        if (!sky.dark()) { note(s, "You can sleep here when it is dark."); return; }
        int[] d = Fittings.partner(world.shape(x, y, z));
        for (Session o : sessions) if (o != s && o.lies != null && o.lies[1] == y && (o.lies[0] == x && o.lies[2] == z || d != null && o.lies[0] == x + d[0] && o.lies[2] == z + d[2])) { note(s, "Somebody lies there already."); return; }
        if (!fits(new Body(Rules.PLAYER_WIDTH, Rules.PLAYER_HEIGHT), x + .5, y + .6, z + .5)) { note(s, "There is no room to lie down."); return; }
        s.lies = new int[]{x, y, z}; s.liedAt = now(); s.settled = false; put(s, x + .5, y + .6, z + .5); s.link.send(new ToClient.Rest(true));
        note(s, sky.clockRuns ? "You lie down. Walk to get up." : "You lie down, but the clock stands still.");
        long all = sessions.stream().filter(this::counts).count(), in = sessions.stream().filter(o -> counts(o) && o.lies != null).count(); if (all > 1) for (Session o : sessions) if (o.name != null) note(o, in + " of " + all + " players are in bed.");
    }
    private void rise(Session s) { s.lies = null; s.link.send(new ToClient.Rest(false)); }
    /** Gets up whoever walked off or lost the bed. Once everybody who counts has lain for a moment, it is dawn. */
    private void tickBeds() {
        for (Session s : sessions) if (s.lies != null) {
            boolean on = sq(s.x - s.lies[0] - .5) + sq(s.y - s.lies[1] - .6) + sq(s.z - s.lies[2] - .5) < .5 * .5; s.settled |= on;
            // Their client may not have heard yet that it was put there.
            if (!on && (s.settled || now() - s.liedAt > SETTLE) || !counts(s) || !sky.dark() || world.get(s.lies[0], s.lies[1], s.lies[2]) != Block.BED) rise(s);
        }
        List<Session> all = sessions.stream().filter(this::counts).toList();
        if (all.isEmpty() || !all.stream().allMatch(s -> s.lies != null && s.settled)) { asleep = 0; return; }
        if (++asleep < ASLEEP || !sky.dawn()) return;
        asleep = 0; for (Session s : sessions) { if (s.lies != null) rise(s); if (s.name != null) { s.link.send(sky.message()); note(s, "Good morning."); } }
    }

    /** To the bed, or to where the world begins if it is gone. */
    private void home(Session s) throws IOException {
        int[] b = s.bed;
        if (b != null) {
            load(b[0] >> 4, b[2] >> 4);
            if (world.get(b[0], b[1], b[2]) == Block.BED && !world.get(b[0], b[1] + 1, b[2]).solid() && !world.get(b[0], b[1] + 2, b[2]).solid()) { move(s, "home", b[0] + .5, b[1] + .6, b[2] + .5); return; }
            note(s, "Your bed is gone or built over.");
        }
        double[] p = spawn(); move(s, "home", p[0], p[1], p[2]);
    }

    private void stoke(Session s, ToServer.Stow w, long key) {
        Furnace f = furnaces.get(key); if (w.count() < 1 || !Items.valid(w.item()) || !inReach(s, w.x(), w.y(), w.z())) return;
        if (w.in()) { int n = f.put(w.item(), Math.min(w.count(), s.bag.getOrDefault(w.item(), 0))); if (n > 0 && s.bag.merge(w.item(), -n, Integer::sum) <= 0) s.bag.remove(w.item()); else if (n == 0) note(s, "That does not go into the furnace now."); }
        else { int n = f.take(w.item(), w.count()); if (n > 0) Items.gain(s.bag, w.item(), n); }
        showBag(s); showFurnace(key);
    }
    private void sendFurnace(Session s, boolean open) {
        long k = s.chest; Furnace f = furnaces.get(k); if (f == null) return;
        s.link.send(new ToClient.Furnace((int) (k >> 38), (int) (k << 52 >> 52), (int) (k << 26 >> 38), f.item.clone(), f.count.clone(), f.full == 0 ? 0 : f.fire / (float) f.full, f.done / (float) Items.SMELT_TICKS, open));
    }
    private void showFurnace(long key) { for (Session s : sessions) if (s.chest != null && s.chest == key && inReach(s, (int) (key >> 38), (int) (key << 52 >> 52), (int) (key << 26 >> 38))) sendFurnace(s, false); }
    /** They all work, also far from any player. How they look follows once their land is loaded. */
    private void tickFurnaces() {
        for (var e : furnaces.entrySet()) {
            Furnace f = e.getValue(); boolean was = f.lit(), changed = f.tick(cookware.get(e.getKey() + 1) instanceof Cookware c && c.works()) /* height is in the lowest bits */; long k = e.getKey(); if (changed || was != f.lit() || f.lit() && ticks % 5 == 0) showFurnace(k);
            int x = (int) (k >> 38), y = (int) (k << 52 >> 52), z = (int) (k << 26 >> 38), shape = world.shape(x, y, z);
            if (world.get(x, y, z) == Block.FURNACE && Shapes.fitting(shape) && (shape & Fittings.LIT) != 0 != f.lit()) set(x, y, z, Block.FURNACE, shape ^ Fittings.LIT);
        }
    }

    private void tickDrops() {
        double dt = 1.0 / Rules.TICKS_PER_SECOND;
        for (Drop d : List.copyOf(drops)) {
            if (d.count <= 0) continue; // merged into another pile earlier in this tick
            Body b = d.body; int x = (int) Math.floor(b.x), y = (int) Math.floor(b.y + .1), z = (int) Math.floor(b.z);
            if (world.chunkAt(x, z) == null) continue;
            boolean gear = Items.gear(d.item); if (gear) d.age = Math.min(d.age, 1); // there is only one of it, so it waits for ever and fire does nothing to it
            if (++d.age > Drop.LIFE || b.y < -20) { lose(d); continue; }
            Block in = world.get(x, y, z);
            if (in.fluid() == Block.LAVA && !gear) { lose(d); continue; }
            if (in.liquid()) { double[] c = Fluids.current(world, x, y, z); b.vx += c[0] * .45; b.vz += c[1] * .45; }
            Gears.Part belt = b.onGround ? gears.get(x, (int) Math.floor(b.y - .1), z) : null; boolean carried = belt != null && belt.kind == Block.BELT;
            if (carried && belt.speed != 0) {
                double v = Rules.beltSpeed(belt.speed), mid = belt.axis == 0 ? z + .5 - b.z : x + .5 - b.x; Gears.Part press = gears.get(x, y + 1, z);
                // A working press holds what it can stamp until it is done.
                if (press != null && press.kind == Block.PRESS && press.speed != 0 && Items.press(d.item) != 0 && Math.abs(mid) < .15) v = 0;
                if (belt.axis == 0) { b.vz = v; b.vx = (x + .5 - b.x) * 4; } else { b.vx = -v; b.vz = (z + .5 - b.z) * 4; }
            }
            if (carried) d.age--; // goods in transit do not rot
            double ox = b.x, oy = b.y, oz = b.z;
            if (d.flight == null && !in.liquid()) d.flight = spring(b);
            if (d.flight != null) { if (!d.flight.advance(world, b, dt)) d.flight = null; }
            else {
                b.vy = in.liquid() ? Math.min(1.2, b.vy + 6 * dt) : Math.max(-30, b.vy - Rules.GRAVITY * dt);
                b.move(world, dt);
                double drag = b.onGround ? .55 : in.liquid() ? .85 : .98; b.vx *= drag; b.vz *= drag;
            }
            if (Math.abs(b.x - ox) + Math.abs(b.y - oy) + Math.abs(b.z - oz) > .001 || (ticks + d.id) % Rules.TICKS_PER_SECOND == 0 || d.age == 1) show(d);
            // Lying on a block with lava right under it is as good as a furnace.
            int hot = Items.smelt(d.item);
            if (hot != 0 && b.onGround && world.get(x, y - 1, z).opaque() && world.get(x, y - 2, z).fluid() == Block.LAVA) { if (++d.heat >= 5 * Rules.TICKS_PER_SECOND) { d.heat = 0; drop(hot, 1, b.x, b.y + .1, b.z); useOne(d); } }
            else d.heat = 0;
            if (d.count > 0 && (ticks + d.id) % 10 == 0) for (Drop o : List.copyOf(drops)) if (o != d && o.item == d.item && o.count > 0 && o.count + d.count <= 64 && near(o.body, b.x, b.y, b.z, .7)) {
                d.count += o.count; o.count = 0; d.wait = Math.max(d.wait, o.wait); lose(o); show(d);
            }
            if (d.count <= 0 || --d.wait > 0 || carried) continue;
            for (Session s : sessions) if (s.name != null && s.mode.touches() && near(b, s.x, s.y + .7, s.z, 1.3 + armoury.more(inHand(s), Stat.PICKUP))) { Items.gain(s.bag, d.item, d.count); showBag(s); lose(d); break; }
        }
        while (drops.size() > 800) { Drop old = drops.stream().filter(d -> !Items.gear(d.item)).findFirst().orElse(null); if (old == null) break; lose(old); }
    }
    private static boolean near(Body b, double x, double y, double z, double r) { return sq(b.x - x) + sq(b.y - y) + sq(b.z - z) < r * r; }
    private Drop lying(int x, int y, int z, java.util.function.Predicate<Drop> which) {
        for (Drop d : drops) if (Math.floor(d.body.x) == x && Math.floor(d.body.y + .1) == y && Math.floor(d.body.z) == z && which.test(d)) return d;
        return null;
    }

    private void tickMachines() {
        Set<Gears.Part> checked = new HashSet<>();
        for (Gears.Part p : List.copyOf(gears.all())) switch (p.kind) {
            case PRESS -> {
                if (p.work == 0) { if (p.speed == 0 || lying(p.x, p.y - 1, p.z, d -> d.body.onGround && Items.press(d.item) != 0) == null) continue; work(p); }
                boolean before = p.work < .5f; p.work += Rules.workRate(p.speed);
                if (before && p.work >= .5f) {
                    Drop d = lying(p.x, p.y - 1, p.z, q -> Items.press(q.item) != 0);
                    if (d != null) { Drop made = drop(Items.press(d.item), 1, p.x + .5, d.body.y + .02, p.z + .5); made.body.vx = made.body.vz = 0; useOne(d); }
                }
                if (p.work >= 1) p.work = 0;
            }
            case CRUSHING_WHEEL -> {
                Gears.Part q = gears.pairOf(p); if (q == null) continue;
                int x = (p.x + q.x) / 2, z = (p.z + q.z) / 2; if (world.get(x, p.y, z).solid()) continue;
                Drop d = lying(x, p.y, z, o -> Items.crush(o.item) != null); if (d == null) continue;
                d.body.x = x + .5; d.body.z = z + .5; d.body.y = p.y + .4; d.body.vx = d.body.vy = d.body.vz = 0; d.wait = 5;
                if ((d.ground += Math.min(Math.abs(p.speed), Math.abs(q.speed))) < 32 * 30) continue;
                d.ground = 0; Items.Result r = Items.crush(d.item); int n = r.count() - (random.nextDouble() < r.chance() ? 0 : 1);
                Drop made = drop(r.item(), n, x + .5, p.y - .4, z + .5); made.body.vy = -2; useOne(d);
            }
            case CRAFTER -> {
                if (p.work == 0 && ticks % 5 != 0 || !checked.add(p)) continue;
                List<Gears.Part> grid = gears.grid(p); checked.addAll(grid);
                Items.Result r = Gears.ready(grid);
                if (r == null || p.speed == 0) { for (Gears.Part g : grid) g.work = 0; continue; }
                float next = p.work + Rules.workRate(p.speed);
                if (p.work == 0) for (Gears.Part g : grid) work(g);
                for (Gears.Part g : grid) g.work = next;
                if (next < 1) continue;
                Gears.Part low = p; for (Gears.Part g : grid) { g.work = 0; g.item = 0; gears.changed.add(g); if (g.y < low.y) low = g; }
                out(low, r.item(), r.count());
            }
            case FUNNEL_IN -> { if ((ticks + p.x + p.z) % 4 == 0) fill(p); }
            case FUNNEL_OUT -> { if ((ticks + p.x + p.z) % 8 == 0) empty(p); }
            default -> { }
        }
    }
    /** Puts what lies against the funnel into its chest or crafter. */
    private void fill(Gears.Part p) {
        int f = Funnels.faces(world, p.x, p.y, p.z, p.kind); if (f < 0) return; int[] s = Funnels.SIDES[f];
        for (Drop d : List.copyOf(drops)) {
            if (d.count <= 0 || p.item != 0 && d.item != p.item || !near(d.body, p.x + .5, p.y + .35, p.z + .5, 1.05)) continue;
            int n = store(p.x + s[0], p.y + s[1], p.z + s[2], d.item, d.count); if (n == 0) continue;
            d.count -= n; if (d.count <= 0) lose(d); else show(d);
            return;
        }
    }
    /** Returns how many the chest or crafter there took. */
    private int store(int x, int y, int z, int item, int count) {
        long key = Gears.key(x, y, z); Furnace o = furnaces.get(key); if (o != null) { int n = o.put(item, count); if (n > 0) showFurnace(key); return n; }
        Chest c = chests.get(Gears.key(x, y, z)); if (c != null) { int n = c.put(item, count); if (n > 0) showChest(Gears.key(x, y, z)); return n; }
        Gears.Part q = gears.get(x, y, z); if (q == null || q.kind != Block.CRAFTER || q.item != 0 || q.work != 0 || Items.gear(item)) return 0;
        q.item = item; gears.changed.add(q); return 1;
    }
    /** Takes one thing out of the chest and pushes it out of the other end. */
    private void empty(Gears.Part p) {
        int f = Funnels.faces(world, p.x, p.y, p.z, p.kind); if (f < 0) return; int[] s = Funnels.SIDES[f], o = Funnels.SIDES[f ^ 1];
        long key = Gears.key(p.x + s[0], p.y + s[1], p.z + s[2]); Chest c = chests.get(key); Furnace from = furnaces.get(key); if (from == null ? c == null || c.items.isEmpty() : from.item[Furnace.OUT] == 0) return;
        // Out of a furnace comes only what is done.
        int item = p.item != 0 ? p.item : from != null ? from.item[Furnace.OUT] : c.items.keySet().iterator().next(); if (from != null ? from.item[Furnace.OUT] != item : !c.items.containsKey(item)) return;
        int x = p.x + o[0], y = p.y + o[1], z = p.z + o[2];
        if (world.get(x, y, z).solid()) { if (store(x, y, z, item, 1) == 0) return; }
        else {
            if (lying(x, y, z, d -> d.count >= 16) != null) return; // it backs up
            Drop d = drop(item, 1, p.x + .5 + o[0] * .75, p.y + .35 + o[1] * .7, p.z + .5 + o[2] * .75); d.body.vx = o[0]; d.body.vy = 0; d.body.vz = o[2]; d.wait = 20;
        }
        if (from != null) { from.take(item, 1); showFurnace(key); } else { c.take(item, 1); showChest(key); }
    }
    private void work(Gears.Part p) { long key = Chunk.key(p.x >> 4, p.z >> 4); for (Session s : sessions) if (s.known.contains(key)) s.link.send(new ToClient.Work(p.x, p.y, p.z)); }

    /** Puts the player in the air south of the place, looking at it. */
    private boolean visit(Session s, String place) throws IOException {
        Landmark m = terrain.find(place, (int) s.x, (int) s.z);
        if (m == null) return false;
        int x = m.x(), z = m.z() + (m.kind() == null ? 0 : m.kind().radius + 26), y = Math.max(Math.max(terrain.height(x, z), m.ground()), Terrain.SEA) + (Ruins.known(place) ? 7 : 18);
        load(x >> 4, z >> 4);
        while (y < Chunk.HEIGHT && (world.get(x, y, z) != Block.AIR || world.get(x, y + 1, z) != Block.AIR)) y++;
        s.x = x + .5; s.y = y; s.z = z + .5; s.yaw = 0; s.pitch = Ruins.known(place) ? 28 : 12; s.footing.reset(s.x, s.y, s.z, now());
        s.link.send(new ToClient.Teleport(place, s.x, s.y, s.z, s.yaw, s.pitch));
        return true;
    }

    /** Whether the old works keep this player from changing a block. Whoever builds for free may do as they like. */
    private boolean held(Session s, int x, int y, int z) { return s.mode != Mode.CREATIVE && seals.holds(x, y, z); }
    private void thud(Session s) { if (now() - s.lackedAt > 4) { s.lackedAt = now(); note(s, "A dull thud. The works still hold this wall."); } }

    /** Tells a client what is really there after refusing its request. */
    private void correct(Session s, int x, int y, int z) {
        if (y >= 0 && y < Chunk.HEIGHT && world.chunkAt(x, z) != null) s.link.send(new ToClient.BlockSet(x, y, z, world.get(x, y, z).id(), world.get(x, y, z).noted() ? world.note(x, y, z) : world.shape(x, y, z)));
    }

    /** What they really hold. */
    private static int inHand(Session s) { return s.bag.containsKey(s.held) ? s.held : 0; }
    private boolean inReach(Session s, int x, int y, int z) {
        double dx = x + .5 - s.x, dy = y + .5 - s.y - Rules.EYE, dz = z + .5 - s.z, r = Rules.REACH + 1.5 + armoury.more(inHand(s), Stat.REACH);
        return y >= 0 && y < Chunk.HEIGHT && dx * dx + dy * dy + dz * dz <= r * r;
    }

    private boolean occupied(int x, int y, int z, int shape) {
        Body b = new Body(Rules.PLAYER_WIDTH - .02, Rules.PLAYER_HEIGHT);
        for (Session s : sessions) if (s.name != null && s.mode.touches()) { b.x = s.x; b.y = s.y + .01; b.z = s.z; if (b.overlaps(x, y, z, shape)) return true; }
        return false;
    }

    private void set(int x, int y, int z, Block b) { set(x, y, z, b, 0); }
    private void set(int x, int y, int z, Block b, int shape) {
        Block before = world.get(x, y, z); int stood = world.shape(x, y, z), noted = world.note(x, y, z);
        if (!world.set(x, y, z, b, shape)) return;
        long at = Gears.key(x, y, z); for (Session o : sessions) { o.cuts.removeIf(c -> c.cell == at); if (b != before) o.laid.removeIf(l -> l.cell == at); }
        if (b == Block.CHEST) chests.putIfAbsent(Gears.key(x, y, z), new Chest());
        if (before == Block.CHEST && b != before) { Chest c = chests.remove(Gears.key(x, y, z)); if (c != null) c.items.forEach((item, n) -> { for (int left = n; left > 0; left -= 64) drop(item, Math.min(64, left), x + .5, y + .4, z + .5); }); }
        if (before == Block.PEG_DRUM && b != before) tunes.remove(Gears.key(x, y, z));
        if (b == Block.FURNACE) furnaces.putIfAbsent(at, new Furnace());
        // The one place where a pan or pot comes off, whoever or whatever did it: itself once and all that is in it once.
        if (b == Block.COOKWARE) cookware.putIfAbsent(at, new Cookware(Cookware.kind(shape)));
        if (before == Block.COOKWARE && b != before) { Cookware c = cookware.remove(at); drop(Cookware.item(Cookware.kind(noted)), 1, x + .5, y + .3, z + .5); if (c != null) for (int item : c.spill()) drop(item, 1, x + .5, y + .4, z + .5); }
        if (before == Block.FURNACE && b != before) { Furnace o = furnaces.remove(at); if (o != null) for (int i = 0; i < 3; i++) drop(o.item[i], o.count[i], x + .5, y + .4, z + .5); }
        // The other half goes along without a word: whoever took this one answers for the whole.
        if (Fittings.is(before) && b != before) { int[] d = Fittings.partner(stood); int o = d == null ? 0 : world.shape(x + d[0], y + d[1], z + d[2]); if (d != null && world.get(x + d[0], y + d[1], z + d[2]) == before && ((o ^ stood) & Fittings.FAR) != 0 && Fittings.side(o) == Fittings.side(stood)) set(x + d[0], y + d[1], z + d[2], Block.AIR); }
        if (before.machine() && b != before) { Gears.Part p = gears.get(x, y, z); if (p != null) spill(p); gears.remove(x, y, z); }
        if (before.fluid() != b.fluid() && (before.fluid() == Block.WATER || b.fluid() == Block.WATER)) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            Gears.Part p = gears.get(x + dx, y + dy, z + dz);
            if (p != null && p.kind == Block.WATER_WHEEL) gears.drive(p, Gears.flow(world, p.x, p.y, p.z, p.axis));
        }
        long key = Chunk.key(x >> 4, z >> 4);
        unsaved.add(key);
        for (Session s : sessions) if (s.known.contains(key)) s.link.send(new ToClient.BlockSet(x, y, z, b.id(), shape));
        if (y + 1 < Chunk.HEIGHT && !world.stands(world.get(x, y + 1, z), x, y + 1, z)) { Block up = world.get(x, y + 1, z); if (up.grows()) reap(false, before.farmland(), x + .5, y + 1.35, z + .5); set(x, y + 1, z, Block.AIR); }
        fluids.touched(x, y, z);
        if (b.farmland() || b.grows() && shape > 0) fields.add(at); if (b == Block.TRELLIS && world.get(x, y - 1, z) == b) fields.add(Gears.key(x, y - 1, z));
        if (b.loose()) shaky.putIfAbsent(Gears.key(x, y, z), ticks + FALL_DELAY);
        if (world.get(x, y + 1, z).loose()) shaky.putIfAbsent(Gears.key(x, y + 1, z), ticks + FALL_DELAY);
        for (int[] d : Funnels.SIDES) loosen(x + d[0], y + d[1], z + d[2]);
    }
    /** What is fixed to something pops off when that is gone. */
    private void loosen(int x, int y, int z) {
        Block b = world.get(x, y, z); if (!Fittings.is(b) || Fittings.holds(world, x, y, z)) return;
        dug(b, 0, x + .5, y + .3, z + .5); set(x, y, z, Block.AIR);
    }
    /** A liquid takes a cell; plants in the way float off, sand above comes down. */
    private void pour(int x, int y, int z, Block b) {
        Block was = world.get(x, y, z);
        if (was.target()) dug(was, world.shape(x, y, z), x + .5, y + .3, z + .5);
        set(x, y, z, b);
    }

    /** Fences beside a change join or let go; next to something new, stairs and slopes may turn into corners. Whoever builds from a bag pays for what a corner holds more and gets what it holds less; without the pieces it stays straight. */
    private void adjust(int x, int y, int z, boolean corners, Session payer) {
        for (int side = 2; side < 6; side++) { int nx = x + Funnels.SIDES[side][0], nz = z + Funnels.SIDES[side][2], was = world.shape(nx, y, nz); if (was == 0) continue; int now = Placing.adjusted(world, nx, y, nz, corners); if (now == was) continue;
            Block b = world.get(nx, y, nz); int more = Shapes.volume(now) - Shapes.volume(was);
            if (payer != null && more > 0 && !pay(payer, b, more)) continue;
            if (payer != null && more < 0) { Items.gain(payer.bag, Items.pieces(fresh(payer, Gears.key(nx, y, nz), b) ? b : Items.crumbs(b)), -more); showBag(payer); }
            set(nx, y, nz, b, now);
        }
    }

    /** Lets loose blocks go that lost their hold, and moves those in the air. */
    /** Throws a thing that lies on a spring pad, and lets everyone near hear it. */
    private Springs.Flight spring(Body b) {
        Springs.Flight f = Springs.touch(world, b, (x, y, z) -> { Gears.Part p = gears.get(x, y, z); return p == null ? 0 : p.item; });
        if (f != null) work(gears.get(f.x, f.y, f.z)); return f;
    }
    private void tickFalls() {
        double dt = 1.0 / Rules.TICKS_PER_SECOND;
        for (var e : List.copyOf(shaky.entrySet())) {
            if (e.getValue() > ticks || falls.size() >= MOST_FALLS) continue;
            long k = e.getKey(); shaky.remove(k); int x = (int) (k >> 38), y = (int) (k << 52 >> 52), z = (int) (k << 26 >> 38); Block b = world.get(x, y, z);
            if (!b.loose() || y < 1 || world.carries(x, y - 1, z)) continue;
            // Everything loose above comes along at once, lowest first, so that a column falls as one.
            for (; b.loose() && falls.size() < MOST_FALLS; b = world.get(x, ++y, z)) { Fall f = new Fall(nextId(), b, world.shape(x, y, z)); f.body.x = x + .5; f.body.y = y; f.body.z = z + .5; set(x, y, z, Block.AIR); falls.add(f); broadcast(f.body, falling(f)); }
        }
        for (Fall f : List.copyOf(falls)) {
            Body b = f.body; int x = (int) Math.floor(b.x), z = (int) Math.floor(b.z); if (world.chunkAt(x, z) == null) continue;
            double speed;
            if (f.flight != null) {
                boolean flies = f.flight.advance(world, b, dt); speed = f.flight.impact; if (!flies) { f.flight = null; b.vx = b.vz = 0; } x = (int) Math.floor(b.x); z = (int) Math.floor(b.z);
            } else { boolean wet = world.get(x, (int) Math.floor(b.y + .5), z).liquid(); b.vy = Math.max(wet ? -4 : -40, b.vy - Rules.GRAVITY * (wet ? .4 : 1) * dt); speed = -b.vy; b.move(world, dt); }
            if (f.flight == null && (f.flight = spring(b)) != null) { broadcast(b, falling(f)); continue; }
            if (b.y < -20) { falls.remove(f); broadcast(b, new ToClient.Landed(f.id, 0)); continue; }
            if (!b.onGround) { broadcast(b, falling(f)); continue; }
            falls.remove(f); int y = (int) Math.round(b.y); broadcast(b, new ToClient.Landed(f.id, speed));
            Block there = world.get(x, y, z);
            if (Math.abs(b.y - y) < .02 && (there.replaceable() || there == Block.CLOUD) && world.carries(x, y - 1, z)) { if (there.target()) dug(there, 0, b.x, b.y + .3, b.z); set(x, y, z, f.block, f.shape); level(x, y - 1, z); }
            else dug(f.block, f.shape, b.x, b.y + .3, b.z); // on something it cannot lie on
        }
    }
    private static final int RAFT = Items.of(Items.Material.RAFT);
    /** A lily pad gives way under a raft, unless somebody rare stands on it. */
    private void crunch(int raft, int[] at) { if (herds.perchedAt(at[0], at[2])) return; dug(Block.LILY_PAD, 0, at[0] + .5, at[1] + .3, at[2] + .5); set(at[0], at[1], at[2], Block.AIR); }
    /** Sloping ground under something heavy fills up, so that nothing hangs over it. */
    private void level(int x, int y, int z) { if (Shapes.ground(world.shape(x, y, z))) set(x, y, z, world.get(x, y, z), 0); }
    private static ToClient falling(Fall f) { return new ToClient.Falling(f.id, f.block.id(), f.shape, f.body.x, f.body.y, f.body.z); }

    private void light(int x, int y, int z, int fuse) { set(x, y, z, Block.AIR); LitTnt t = new LitTnt(nextId(), x, y, z, fuse); lit.add(t); }
    private synchronized int nextId() { return nextId++; }

    private void tickTnt() {
        double dt = 1.0 / Rules.TICKS_PER_SECOND;
        for (LitTnt t : List.copyOf(lit)) {
            if (t.flight == null) t.flight = spring(t.body);
            if (t.flight != null) { if (!t.flight.advance(world, t.body, dt)) t.flight = null; }
            else { t.body.vy -= Rules.GRAVITY * dt; t.body.move(world, dt); }
            if (t.body.onGround) { t.body.vx *= .6; t.body.vz *= .6; }
            if (--t.fuse <= 0) { lit.remove(t); explode(t); }
            else broadcast(t.body, new ToClient.Tnt(t.id, t.body.x, t.body.y, t.body.z, t.fuse));
        }
    }

    private void explode(LitTnt t) {
        double cx = t.body.x, cy = t.body.y + .5, cz = t.body.z;
        int r = (int) Math.ceil(Rules.TNT_POWER);
        broadcast(t.body, new ToClient.Explosion(t.id, cx, cy, cz, Rules.TNT_POWER));
        for (Session s : sessions) if (sq(s.x - cx) + sq(s.y + .9 - cy) + sq(s.z - cz) < 14 * 14) s.footing.blast();
        int bx = (int) Math.floor(cx), by = (int) Math.floor(cy), bz = (int) Math.floor(cz);
        Map<Long, Integer> cut = new LinkedHashMap<>(); Set<Long> stood = new LinkedHashSet<>();
        for (int y = by - r; y <= by + r + 1; y++) for (int z = bz - r; z <= bz + r; z++) for (int x = bx - r; x <= bx + r; x++) { int s = world.shape(x, y, z); if (Shapes.grown(s) && (s & 1) != 0 && ground(x, y - 1, z)) stood.add(Gears.key(x, y, z)); }
        for (int y = by - r; y <= by + r; y++) for (int z = bz - r; z <= bz + r; z++) for (int x = bx - r; x <= bx + r; x++) {
            Block b = world.get(x, y, z);
            if (!b.breakable() || seals.holds(x, y, z)) continue;
            double d = Math.sqrt(sq(x + .5 - cx) + sq(y + .5 - cy) + sq(z + .5 - cz));
            if (d > Rules.TNT_POWER - b.resistance * .28 - random.nextDouble() * .9) continue;
            if (b == Block.TNT) light(x, y, z, CHAIN_FUSE + random.nextInt(CHAIN_FUSE)); else { if (Shapes.grown(world.shape(x, y, z))) cut.put(Gears.key(x, y, z), world.shape(x, y, z)); set(x, y, z, Block.AIR); }
        }
        herds.scare(cx, cy, cz, 5 * Rules.TNT_POWER); rafts.push(cx, cy, cz, Rules.TNT_POWER);
        stood.removeIf(k -> ground(Felling.x(k), Felling.y(k) - 1, Felling.z(k)));
        // Each tree turns round its own foot.
        if (!cut.isEmpty() || !stood.isEmpty()) for (Felling.Part p : Felling.cut(world, cut, stood, this::set)) { long at = Collections.min(p.wood(), Comparator.comparingInt(Felling::y)); fell(p, Felling.x(at), Felling.y(at) - 1, Felling.z(at), cx, cz); }
        for (LitTnt o : lit) {
            double dx = o.body.x - cx, dy = o.body.y + .5 - cy, dz = o.body.z - cz, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < .01 || d > 2 * Rules.TNT_POWER) continue;
            double push = 9 * (1 - d / (2 * Rules.TNT_POWER)) / d;
            o.body.vx += dx * push; o.body.vy += dy * push + 3; o.body.vz += dz * push;
        }
    }

    /** Something a tree can stand on. */
    private boolean ground(int x, int y, int z) { return world.get(x, y, z).solid() && !Shapes.grown(world.shape(x, y, z)); }
    private static double sq(double v) { return v * v; }

    private void broadcast(Body at, ToClient m) {
        long key = Chunk.key((int) Math.floor(at.x) >> 4, (int) Math.floor(at.z) >> 4);
        for (Session s : sessions) if (s.known.contains(key)) s.link.send(m);
    }

    /** Sends nearby chunks nearest first, within a time budget, and forgets the ones left behind. */
    private void streamChunks() throws IOException {
        long deadline = System.nanoTime() + CHUNK_BUDGET_NANOS;
        for (Session s : sessions) {
            if (s.name == null) continue;
            int px = (int) Math.floor(s.x) >> 4, pz = (int) Math.floor(s.z) >> 4, r = s.view + 1; // one extra ring: the client needs neighbours to draw edges
            s.known.removeIf(k -> {
                boolean far = Math.max(Math.abs(Chunk.keyX(k) - px), Math.abs(Chunk.keyZ(k) - pz)) > r + 1;
                if (far) s.link.send(new ToClient.ChunkGone(Chunk.keyX(k), Chunk.keyZ(k)));
                return far;
            });
            if (s.known.size() >= (2 * r + 3) * (2 * r + 3)) continue;
            for (int ring = 0; ring <= r; ring++) for (int dz = -ring; dz <= ring; dz++) for (int dx = -ring; dx <= ring; dx += Math.abs(dz) == ring || ring == 0 ? 1 : 2 * ring) {
                if (s.known.contains(Chunk.key(px + dx, pz + dz))) continue;
                if (System.nanoTime() > deadline) return;
                Chunk c = load(px + dx, pz + dz);
                s.known.add(Chunk.key(c.cx, c.cz));
                s.link.send(new ToClient.ChunkData(c.cx, c.cz, c.blocks.clone(), c.biomes, c.packed()));
                for (Gears.Part p : gears.all()) if (p.x >> 4 == c.cx && p.z >> 4 == c.cz) { s.link.send(new ToClient.Machine(p.x, p.y, p.z, (byte) p.axis, p.speed, p.item)); Tune t = p.kind == Block.PEG_DRUM ? tunes.get(Gears.key(p.x, p.y, p.z)) : null; if (t != null) s.link.send(new ToClient.Drum(p.x, p.y, p.z, t.pegs.clone(), (byte) t.turn)); }
            }
        }
        if (ticks % 100 == 0) world.chunks.keySet().removeIf(k -> !unsaved.contains(k) && sessions.stream().noneMatch(s -> s.known.contains(k)));
    }

    /** Sets up what stands in the ruins of new land. The chunk is saved from then on, so this happens once. */
    private void furnish(Chunk c) {
        for (Gears.Part p : terrain.ruins.parts(c.cx, c.cz)) { gears.add(p); unsaved.add(Chunk.key(c.cx, c.cz)); }
        for (Gears.Part p : terrain.works.parts(c.cx, c.cz)) { gears.add(p); unsaved.add(Chunk.key(c.cx, c.cz)); if (p.kind == Block.PEG_DRUM) tunes.put(Gears.key(p.x, p.y, p.z), terrain.works.song()); }
        for (OldWorks.Store f : terrain.works.stores(c.cx, c.cz)) {
            Chest h = new Chest(); int[] pieces = armoury.found(f.prizes(), f.x(), f.z()); for (int i : pieces) h.put(i, 1); f.items().forEach(h::put); if (pieces.length > 1) seals.offer(pieces); seals.watch(f.x(), f.y(), f.z(), h); chests.put(Gears.key(f.x(), f.y(), f.z()), h); unsaved.add(Chunk.key(c.cx, c.cz));
        }
        for (Ruins.Find f : terrain.ruins.finds(c.cx, c.cz)) { Chest h = new Chest(); f.items().forEach(h::put); chests.put(Gears.key(f.x(), f.y(), f.z()), h); unsaved.add(Chunk.key(c.cx, c.cz)); }
    }
    private Chunk load(int cx, int cz) throws IOException {
        Chunk c = world.chunk(cx, cz);
        if (c == null) {
            c = storage.loadChunk(cx, cz); boolean stored = c != null; if (!stored) c = terrain.generate(cx, cz); world.put(c); if (!stored) furnish(c);
            // A glowing stone that nobody remembers, after a crash, would stay hot for ever.
            if (stored) for (int i = 256; i < Chunk.VOLUME; i++) if (c.blocks[i] == Block.HOT_METEOR.id() && !stars.cooling(cx * 16 + (i & 15), i >> 8, cz * 16 + (i >> 4 & 15))) set(cx * 16 + (i & 15), i >> 8, cz * 16 + (i >> 4 & 15), Block.METEOR);
            if (stored) for (int i = 256; i < Chunk.VOLUME; i++) { Block b = Block.of(c.blocks[i]); if (b.farmland() || b.grows()) fields.add(Gears.key(cx * 16 + (i & 15), i >> 8, cz * 16 + (i >> 4 & 15))); }
            // Sand that was about to fall when the game was closed.
            if (stored) for (int i = 256; i < Chunk.VOLUME; i++) if (Block.of(c.blocks[i]).loose()) { int x = cx * 16 + (i & 15), y = i >> 8, z = cz * 16 + (i >> 4 & 15); if (!world.carries(x, y - 1, z)) shaky.putIfAbsent(Gears.key(x, y, z), ticks + FALL_DELAY); }
        }
        return c;
    }

    /** A dry, open, grassy spot near the origin, looking at the geyser: of those close by the one that sees most of it over hills and trees. */
    private double[] spawn() throws IOException {
        if (start != null && open((int) Math.floor(start[0]), (int) start[1] - 1, (int) Math.floor(start[2]))) return start.clone();
        Landmark far = terrain.find("OIL_GEYSER", 0, 0); double[] best = null; double least = Double.MAX_VALUE;
        for (int r = 0; r < 4000 && (best == null || r <= 48); r += 8) for (int i = 0; i < Math.max(1, r / 2); i++) {
            double a = 2 * Math.PI * i / Math.max(1, r / 2);
            int x = (int) (r * Math.cos(a)), z = (int) (r * Math.sin(a)), h = terrain.height(x, z);
            if (h < Terrain.SEA + 3 || !open(x, h, z)) continue;
            double[] p = {x + .5, h + 1, z + .5, far == null ? 0 : Math.toDegrees(Math.atan2(far.x() - x, z - far.z())), 0};
            double hidden = far == null ? 0 : hidden(p, far); if (hidden < least) { least = hidden; best = p; }
        }
        if (best == null) return new double[]{.5, Chunk.HEIGHT, .5, 0, 0};
        start = best; return best.clone();
    }
    private boolean open(int x, int h, int z) throws IOException { load(x >> 4, z >> 4); return world.get(x, h, z) == Block.GRASS && world.get(x, h + 1, z) == Block.AIR && world.get(x, h + 2, z) == Block.AIR; }
    /** Up to which height hills, and as far as land is drawn also trees, hide a landmark from here. */
    double hidden(double[] p, Landmark far) throws IOException {
        double dx = far.x() + .5 - p[0], dz = far.z() + .5 - p[2], way = Math.hypot(dx, dz), eye = p[1] + Rules.EYE, steepest = -1;
        for (double d = 1; d < way - 12; d++) {
            int x = (int) Math.floor(p[0] + dx / way * d), z = (int) Math.floor(p[2] + dz / way * d), top = terrain.height(x, z);
            if (d < 160) { load(x >> 4, z >> 4); for (int y = Math.min(Chunk.HEIGHT - 1, top + 30); y > top; y--) if (world.get(x, y, z).solid()) { top = y; break; } }
            steepest = Math.max(steepest, (top + 1 - eye) / d);
        }
        return eye + steepest * way;
    }

    /** What is still to be saved counts as saved only once all of it is on the disk. */
    void save() throws IOException { storage.together(this::saveAll); unsaved.clear(); }
    private void saveAll() throws IOException {
        for (long k : unsaved) storage.saveChunk(world.chunk(Chunk.keyX(k), Chunk.keyZ(k)));
        // What is in the air is written as things lying there, in case nothing is saved after it lands.
        List<Drop> lying = new ArrayList<>(drops);
        for (Fall f : falls) { int[] y = Digging.gives(f.block, f.shape, 0); if (y != null) lying.add(still(y[0], y[1], f.body.x, f.body.y, f.body.z)); }
        for (LitTnt t : lit) lying.add(still(Items.of(Block.TNT), 1, t.body.x, t.body.y, t.body.z));
        for (Felled f : felled) for (var e : f.eighths.entrySet()) { double[] at = free(f.spots.get(0)); if (e.getValue() >= 8) lying.add(still(Items.of(e.getKey()), e.getValue() / 8, at[0], at[1], at[2])); if (e.getValue() % 8 > 0) lying.add(still(Items.pieces(e.getKey()), e.getValue() % 8, at[0], at[1], at[2])); }
        storage.saveMachines(gears, lying, chests); storage.saveFurnaces(furnaces); storage.saveCookware(cookware); Properties p = sky.save(); stars.save(p); storage.saveSky(p); storage.save("drums.bin", Tune.save(tunes)); storage.saveHistory(history); storage.save("gear.bin", armoury.save()); storage.save("works.bin", seals.save()); storage.save("animals.bin", herds.save());
        Map<Integer, String> names = new HashMap<>(); for (Session s : sessions) if (s.name != null) names.put(s.id, s.name); storage.save("rafts.bin", rafts.save(names));
        for (Session s : sessions) if (s.name != null) save(s);
    }
    private void save(Session s) throws IOException { storage.savePlayer(s.name, s.bag, s.mode, s.bed, s.bars, s.book, s.meal, s.full, s.x, s.y, s.z, s.yaw, s.pitch); }

    World world() { return world; }
    Herds herds() { return herds; }
    Rafts rafts() { return rafts; }
    Armoury armoury() { return armoury; }
    Seals seals() { return seals; }
    double time() { return sky.time; }
    List<Drop> drops() { return drops; }
    /** For tests: a thing that lies still in the air for a moment. */
    void throwDown(int item, int n, double x, double y, double z) { drops.add(still(item, n, x, y, z)); }
}
