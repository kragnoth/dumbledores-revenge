package jaffa.client;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;
import static org.lwjgl.system.MemoryUtil.NULL;
import jaffa.core.*;
import jaffa.server.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import org.lwjgl.glfw.*;
import org.lwjgl.opengl.GL;

public final class Main {
    private static final Block[] MACHINES = {Block.SHAFT, Block.COG, Block.LARGE_COG, Block.GEARBOX, Block.CHAIN_DRIVE, Block.WATER_WHEEL, Block.MOTOR, Block.PRESS, Block.CRUSHING_WHEEL};
    private static final Block[] FIRST = {Block.GRASS, Block.DIRT, Block.STONE, Block.COBBLESTONE, Block.SAND, Block.PLANKS, Block.LOG, Block.LEAVES, Block.TNT};
    private static final int[] MORE = {Items.of(Block.CRAFTER), Items.of(Items.Material.COAL), Items.of(Items.Material.CRUSHED_IRON), Items.of(Items.Material.IRON_INGOT), Items.of(Items.Material.IRON_PLATE), Items.of(Block.IRON_ORE), Items.of(Block.WATER), Items.of(Block.LAVA), Items.of(Block.OBSIDIAN)};
    private static int[] ids(Block[] b) { return Arrays.stream(b).mapToInt(Items::of).toArray(); }
    private static final Path HOTBARS = Path.of("config", "hotbars.txt");
    private static final Path SAVES = Path.of("saves");
    private static final double REPEAT = .22;

    /** Command line settings. With shot set, the game draws one picture in a hidden window and exits.
     *  With smoke set, it plays the normal loop in a hidden window for that many seconds, digging and building by itself. */
    private static final class Options {
        String world = "world"; long seed = new Random().nextLong(); int view = 10; Style style = Style.PS2;
        Path shot; int[] size = {1280, 720}; Menu.Page menu; String visit; double[] at; Camera camera = Camera.EYES; boolean blast, fell, swing, drawAll; String hold; int page, shape = -1; String screen, say; Mode mode; float zoom = 1; boolean book; double after = 0, smoke = 0, flight = 0; int check;
        /** Goes into a world at once; without it the menu comes first. */
        boolean straight;
        Options(String[] args) {
            straight = Arrays.stream(args).anyMatch(a -> a.startsWith("--") && !a.equals("--view") && !a.equals("--style"));
            for (int i = 0; i < args.length; i++) switch (args[i]) {
                case "--world" -> world = args[++i];
                case "--seed" -> seed = Long.parseLong(args[++i]);
                case "--view" -> view = Math.max(3, Math.min(16, Integer.parseInt(args[++i])));
                case "--style" -> style = Style.valueOf(args[++i].toUpperCase(Locale.ROOT).replace("3DS", "N3DS"));
                case "--shot" -> shot = Path.of(args[++i]);
                case "--visit" -> visit = args[++i].toUpperCase(Locale.ROOT);
                case "--at" -> at = Arrays.stream(args[++i].split(",")).mapToDouble(Double::parseDouble).toArray();
                case "--blast" -> { blast = true; after = Double.parseDouble(args[++i]); }
                case "--fell" -> { fell = true; after = Double.parseDouble(args[++i]); }
                case "--hold" -> hold = args[++i];
                case "--swing" -> { swing = true; after = Double.parseDouble(args[++i]); }
                case "--wait" -> after = Double.parseDouble(args[++i]);
                case "--camera" -> camera = Camera.valueOf(args[++i].toUpperCase(Locale.ROOT));
                case "--size" -> size = Arrays.stream(args[++i].split("x")).mapToInt(Integer::parseInt).toArray();
                case "--menu" -> menu = Menu.Page.valueOf(args[++i].toUpperCase(Locale.ROOT));
                case "--page" -> page = Integer.parseInt(args[++i]);
                case "--shape" -> shape = Integer.parseInt(args[++i]) - 1;
                case "--screen" -> screen = args[++i];
                case "--zoom" -> zoom = Float.parseFloat(args[++i]);
                case "--book" -> book = true;
                case "--mode" -> { mode = Mode.named(args[++i]); if (mode == null) throw new IllegalArgumentException("modes are creative, survival and spectator"); }
                case "--say" -> say = args[++i];
                case "--flight" -> { flight = Double.parseDouble(args[++i]); seed = 42; }
                case "--draw-all" -> drawAll = true;
                case "--check-hidden" -> { check = Integer.parseInt(args[++i]); seed = 42; }
                case "--smoke" -> smoke = Double.parseDouble(args[++i]);
                default -> throw new IllegalArgumentException("unknown option " + args[i] + " (see README.md)");
            }
            // Hidden runs play for free unless they ask for something else.
            if (mode == null && (shot != null || smoke > 0 || flight > 0 || check > 0)) mode = Mode.CREATIVE;
            if (!Worlds.named(world)) throw new IllegalArgumentException("world names may use letters, digits, - and _");
        }
        /** The next world to play. */
        void enter(String world, long seed, Mode mode) { this.world = world; this.seed = seed; this.mode = mode; }
    }

    private final Options opt; private final GameServer server; private final Link<ToClient, ToServer> link; private final ClientWorld cw = new ClientWorld();
    private final Player player = new Player(); private final Stage stage; private final Renderer renderer; private final long window;
    private final Screen screen; private final Console console = new Console(java.util.stream.Stream.concat(GameServer.COMMANDS.stream(), java.util.stream.Stream.of("/volume 0..10", "/interface small, large, tips or fill", "/hidden (draw hidden caves, or not)")).toList()); private final Minimap map = new Minimap(); private final Hud hud = new Hud(); private final Settings settings; private final Sounds sounds; private final Cues cues; private final WeatherSounds weather;
    /** With bag set, placing and throwing use up what the player carries; otherwise it is free. */
    private boolean bag, builderBag, stale, screenOpen, hover = true; private Mode mode = Mode.CREATIVE; private int tourLand = -1, tourBiome = -1, lastHeld = -1; private String place = "";
    private final Swing swing = new Swing(); private final Mining mining = new Mining(); private boolean wasLeft;
    private double nextBreak, nextPlace, mouseX, mouseY; private boolean grabbed, fresh = true, spawned;

    /** The menu that stops the game, or null while it runs; where to go from there; and a save that somebody waits for. */
    private Menu menu; private Menu.End end, after; private Future<Void> saving;

    private Main(Options opt, Stage stage) throws IOException {
        this.opt = opt; this.stage = stage; renderer = stage.renderer; window = stage.window; settings = stage.settings; sounds = stage.sounds; cues = new Cues(sounds); weather = new WeatherSounds(sounds);
        renderer.camera = opt.camera; server = new GameServer(opt.flight > 0 || opt.check > 0 ? Files.createTempDirectory("jaffa-flight") : SAVES.resolve(opt.world), opt.seed);
        Link.Pair pair = Link.pair(); link = pair.client(); server.connect(pair.server());
        link.send(new ToServer.Join("player", opt.view, opt.mode)); free = loadHotbars(); screen = new Screen(cw, Bars.of(free.items, free.families).items, link::send); free.show(screen); start = new Start(settings, hud);
    }

    public static void main(String[] args) throws IOException {
        Options o;
        try { o = new Options(args); } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) { System.err.println(e.getMessage()); System.exit(2); return; }
        boolean hidden = o.shot != null || o.smoke > 0 || o.flight > 0 || o.check > 0, go = o.straight; String said = null; Worlds worlds = new Worlds(SAVES);
        try (Stage stage = new Stage(hidden, !hidden, o.style, o.size)) {
            if (o.menu != null && !o.menu.inGame()) { stage.shoot(worlds, o.menu, o.shot); return; }
            while (true) {
                if (!go) {
                    Menu.Act a = stage.choose(worlds, said); said = null; if (a == null) return;
                    try { if (a instanceof Menu.Act.Play p) o.enter(p.folder(), new Random().nextLong(), null); else if (a instanceof Menu.Act.Create c) o.enter(worlds.free(c.name()), Worlds.seed(c.seed()), c.mode()); }
                    catch (IOException e) { said = "Could not make a world: " + Stage.why(e); continue; }
                }
                go = false; Menu.End end = Menu.End.MENU;
                try { end = play(o, stage); }
                catch (IOException | RuntimeException e) { if (hidden) throw e; e.printStackTrace(); said = o.world + ": " + Stage.why(e); }
                if (hidden || end == Menu.End.QUIT) return;
            }
        }
    }
    private static Menu.End play(Options o, Stage stage) throws IOException {
        if (!stage.hidden) stage.picture(0, Menu.LEAST, ui -> loading(ui));
        try { Main m = new Main(o, stage); try (m.server; m.cw) { m.server.start(); return m.run(); } } finally { stage.renderer.forget(); }
    }
    private static void loading(Ui ui) { String s = "Making the land..."; float w = Ui.width(s) + 24, x = (float) Math.floor((ui.width() - w) / 2), y = (float) Math.floor(ui.height() / 2) - 10; Theme.frame(ui, x, y, w, 21); ui.text(s, x + 12, y + 7, Theme.GOLD); ui.layer(); }

    private static final int CHISEL = Items.of(Items.Material.CHISEL);
    private Bars loadHotbars() {
        int[][] h = {ids(FIRST), ids(MACHINES), MORE.clone(), {Items.of(Block.BELT), Items.of(Block.FUNNEL_IN), Items.of(Block.FUNNEL_OUT), Items.of(Block.CHEST), Items.of(Items.Material.IRON_PICKAXE), Items.of(Items.Material.IRON_AXE), Items.of(Items.Material.IRON_SHOVEL), Items.of(Block.GRAVEL), CHISEL}};
        Bars b = Bars.of(h, new int[Screen.ROWS][Screen.COLUMNS]); if (opt.shot == null && opt.smoke == 0) try { if (Files.exists(HOTBARS)) b.read(Files.readAllLines(HOTBARS)); } catch (IOException e) { System.err.println("Could not read " + HOTBARS + ": " + e.getMessage()); }
        return b;
    }
    private void saveHotbars() {
        if (!own) free = Bars.of(screen); if (opt.shot != null || opt.smoke > 0) return;
        try { Files.createDirectories(HOTBARS.getParent()); Files.write(HOTBARS, free.lines()); } catch (IOException e) { System.err.println("Could not write " + HOTBARS + ": " + e.getMessage()); }
    }
    /** The bars for building for free, the same in all worlds, and those of survival, which belong to the player in this world. */
    private Bars free, mine; private boolean own; private String told = ""; private final Start start;
    /** Survival has bars of its own; a spectator keeps what was there. */
    private void swapBars(Mode to) {
        boolean now = to == Mode.SURVIVAL || to == Mode.SPECTATOR && own; if (now == own) return; if (own) mine = Bars.of(screen); else free = Bars.of(screen); own = now; lastHeld = -1;
        if (own && mine == null) mine = cw.bars == null ? free : new Bars().read(List.of(cw.bars.bars().split("/"))); (own ? mine : free).show(screen);
    }
    /** Tells the server when something in survival's bars has changed. */
    private void tellBars() { if (!own) return; String b = String.join("/", Bars.of(screen).lines()), k = String.join(" ", start.known); if ((b + k).equals(told)) return; told = b + k; link.send(new ToServer.Bars(b, k)); }
    /** The bag is as the server says; tells of what is new in it. */
    private void newBag() {
        Map<Integer, Integer> was = new HashMap<>(screen.bag()); screen.bag(cw.bagItems, cw.bagCounts); if (firstBag) { firstBag = false; return; }
        if (bag && !screenOpen) for (var e : screen.bag().entrySet()) { int more = e.getValue() - was.getOrDefault(e.getKey(), 0); if (more > 0) hud.found(e.getKey(), more, glfwGetTime()); }
        start.bag(screen.bag(), screen.hotbars, screen.families, screenOpen && screen.looksInside());
    }
    private boolean firstBag = true;

    private Menu.End run() throws IOException {
        boolean hidden = stage.hidden; renderer.sight.on = !opt.drawAll; if (opt.shot != null) { shoot(); return Menu.End.QUIT; }
        if (opt.flight > 0 || opt.check > 0) { hover = false; Trial t = new Trial(cw, player, stage, link, opt.view, dt -> step(dt, new Player.Wish(0, 0, false, false, false)), this::frame); if (opt.flight > 0) t.flight(opt.flight); else t.checkHidden(opt.check); return Menu.End.QUIT; }
        stale = true; // the click that chose the world is no blow
        listen(); grab(!hidden); screen.clicked = cues::clicked; player.pads = (x, y, z) -> { ClientWorld.Machine m = cw.machine(x, y, z); return m == null || m.kind != Block.SPRING_PAD ? 0 : m.item; };
        double last = glfwGetTime(), titleAt = last, start = last; int frames = 0, total = 0, robot = 0;
        while (true) {
            glfwPollEvents();
            if (glfwWindowShouldClose(window)) { if (hidden) return Menu.End.QUIT; glfwSetWindowShouldClose(window, false); if (saving == null) { stop(true); menu.open(Menu.Page.SAVING); save(Menu.End.QUIT); } }
            if (saving != null && saving.isDone()) saved(); if (end != null) return end;
            double now = glfwGetTime(), dt = Math.min(.1, now - last); last = now; boolean still = menu != null && spawned; server.hold(still);
            if (server.failure() != null) throw new IllegalStateException("the server stopped", server.failure());
            if (still) dt = 0; else step(dt, wish()); sounds.listen(player); if (still) { } else if (grabbed && spawned && !console.open()) act(now, dt); else if (spawned) strike(dt, false); if (!still && spawned) cut(now);
            if (opt.smoke > 0) {
                if (spawned && total++ == 0 && opt.say != null) say(opt.say);
                if (now - start > opt.smoke) { System.out.printf("smoke ok: %d frames, %d robot actions%n", total, robot); return Menu.End.QUIT; }
                if (spawned && now - start > 1 && robot < (now - start - 1) * 5) robot(robot++);
            }
            frame(dt); glfwSwapBuffers(window);
            frames++;
            if (now - titleAt >= .5) {
                glfwSetWindowTitle(window, String.format("Jaffa - %s - %s%s - %.0f fps - %.0f %.0f %.0f", Ui.nice(Items.name(held())), stage.style.label, (player.fly ? " - flying" : "") + place, frames / (now - titleAt), player.body.x, player.body.y, player.body.z));
                titleAt = now; frames = 0;
            }
        }
    }

    private void step(double dt, Player.Wish wish) {
        if (server.failure() != null) throw new IllegalStateException("the server stopped", server.failure());
        cw.receive(link); renderer.log.mark(FrameLog.Part.RECEIVE);
        if (!spawned) {
            if (cw.welcome == null) return;
            var s = cw.welcome; player.body.x = s.x(); player.body.y = s.y(); player.body.z = s.z(); player.yaw = s.yaw(); player.pitch = s.pitch(); spawned = true;
        }
        if (cw.mode != mode) enter(cw.mode);
        if (cw.bitten) { cw.bitten = false; renderer.poke = 0; cues.ate(); }
        if (player.meal != cw.meal || cw.mealTicks > 0) { player.meal = cw.meal; fullUntil = glfwGetTime() + cw.mealTicks / (double) Rules.TICKS_PER_SECOND; cw.mealTicks = 0; }
        if (cw.teleport != null) {
            var t = cw.teleport; cw.teleport = null; player.body.x = t.x(); player.body.y = t.y(); player.body.z = t.z(); player.body.vx = player.body.vy = player.body.vz = 0;
            if (player.raft != null) { player.getOff(); link.send(new ToServer.Leave()); } player.decks.forget();
            player.yaw = t.yaw(); player.pitch = t.pitch(); player.fly = mode.flies(); place = " - " + t.place().toLowerCase(Locale.ROOT).replace('_', ' ');
        }
        if (cw.bagChanged) { cw.bagChanged = false; cues.bag(cw); newBag(); }
        for (String n : cw.notes) { console.add(n); screen.note(n); }
        cw.notes.clear(); mining.look(cw.world);
        for (var e : cw.explosions) {
            player.push(e); cues.exploded(e);
            double d = Math.sqrt(Math.pow(e.x() - player.body.x, 2) + Math.pow(e.y() - player.body.y, 2) + Math.pow(e.z() - player.body.z, 2));
            renderer.shake = Math.max(renderer.shake, Math.max(0, 1 - d / 40));
            Block under = cw.world.get((int) Math.floor(e.x()), (int) Math.floor(e.y() - e.power()) - 1, (int) Math.floor(e.z()));
            renderer.burst(Block.DIRT, e.x(), e.y() + 1, e.z(), 45, 7); renderer.burst(under, e.x(), e.y() + 1, e.z(), 45, 7);
        }
        cw.explosions.clear();
        for (ToClient.Chest c : cw.chests) { cues.opened(c); if (c.open() && !screenOpen && !console.open()) openScreen(true); if (screenOpen) screen.chest(c); }
        cw.chests.clear();
        for (ToClient.Furnace f : cw.furnaces) { if (f.open() && !screenOpen && !console.open()) openScreen(true); if (screenOpen) screen.furnace(f); }
        cw.furnaces.clear();
        for (ClientWorld.Fall f : cw.landings) { renderer.burst(f.block, f.x, f.y + .3, f.z, (int) Math.min(14, 3 + f.landed), .8); cues.landed(f); }
        for (ToClient.Work w : cw.works) cues.worked(cw, w);
        cues.picked(cw, player, dt); cw.works.clear(); cw.taken.clear();
        cw.landings.clear();
        ClientWorld.Machine belt = cw.machine((int) Math.floor(player.body.x), (int) Math.floor(player.body.y - .1), (int) Math.floor(player.body.z)); double run = belt == null || belt.kind != Block.BELT ? 0 : Rules.beltSpeed(belt.speed);
        player.beltX = belt == null || belt.axis == 0 ? 0 : -run; player.beltZ = belt == null || belt.axis != 0 ? 0 : run;
        Raft rode = rafts(dt); int rodeId = player.raftId;
        for (double left = dt; left > 0; left -= 1 / 60.0) { double part = Math.min(left, 1 / 60.0); player.update(cw.world, wish, part); cues.moved(cw.world, player, part); }
        if (player.fly && player.raft != null) player.getOff();
        if (rode != null && player.raft == null) { link.send(new ToServer.Leave()); Rafting.Craft c = cw.rafts.all.get(rodeId); if (c != null) c.put(rode); } // here it is where it was ridden to, not where it was last heard of
        if (player.sprung != null) { Springs.Flight f = player.sprung; player.sprung = null; ClientWorld.Machine m = cw.machine(f.x, f.y, f.z); if (m != null) m.work = 1e-4f; cues.worked(cw, new ToClient.Work(f.x, f.y, f.z)); }
        player.rest(cw.lies, dt); cw.herd.update(dt); cues.animals(cw.herd, dt); for (Creatures.Look l : cw.herd.munches()) { renderer.burst(Block.WHEAT_CROP, l.x + Math.sin(l.facing) * .7, l.front(.7) + .1, l.z + Math.cos(l.facing) * .7, 3, .4); cues.munched(l); } cues.around(cw, player, dt); weather.update(cw.world, cw.sky, player, dt);
        link.send(new ToServer.Move(player.body.x, player.body.y, player.body.z, player.yaw, player.pitch));
        renderer.log.mark(FrameLog.Part.PLAY); cw.schedule(player.body.x, player.body.z); renderer.log.mark(FrameLog.Part.ORDER); start.update(dt, glfwGetTime(), screenOpen || console.open()); if (told.isEmpty() || (beat += dt) > .5) { beat = 0; tellBars(); }
    }
    private double beat;

    /** Another mode begins: whatever was going on ends, and a button that is down counts for nothing until it is let go. */
    private void enter(Mode to) {
        if (to == Mode.SURVIVAL) { builderBag = bag; bag = true; } else if (mode == Mode.SURVIVAL) bag = builderBag;
        swapBars(to); if (to == Mode.SURVIVAL) start.begin(cw.bars == null ? null : cw.bars.known(), bagNow()); else start.end(); mode = to; screen.mode(to); player.letGo(); player.ghost = to == Mode.SPECTATOR; player.fly = to == Mode.SPECTATOR || player.fly && to.flies();
        stale = true; swing.calm(); mining.forget(); cutting.stop(); laying.release(); undo.clear(); filled.clear(); sweep = null; if (screenOpen && opt.shot == null) openScreen(false);
    }
    private Map<Integer, Integer> bagNow() { Map<Integer, Integer> m = new HashMap<>(); if (cw.bagItems != null) for (int i = 0; i < cw.bagItems.length; i++) m.put(cw.bagItems[i], cw.bagCounts[i]); return m; }
    /** What is in the hand and really there: in survival a hotbar may still show things that are used up. */
    private int owned() { return mode == Mode.SURVIVAL && screen.count(held()) == 0 ? 0 : held(); }

    private void frame(double dt) {
        int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h);
        if (w[0] == 0 || h[0] == 0) return;
        look(dt); if (away()) renderer.swing = null; preview(); arcs();
        renderer.draw(cw, player, stage.style, opt.view, screenOpen || away() || menu != null || animal() != null ? null : target(), w[0], h[0], dt); cw.music.play(cw, player, renderer.clock(), sounds); renderer.present(stage.style, w[0], h[0]);
        if (spawned && map.update(cw, player.body.x, player.body.z, dt)) renderer.paint.map(map.pixels, Minimap.SIZE);
        stage.glass(w[0], h[0], menu != null ? menu.least() : screenOpen ? Screen.LEAST : Hud.LEAST, this::overlay); renderer.log.mark(FrameLog.Part.SCREEN);
    }

    /** Stops the game behind a menu, or lets it go on. */
    private void stop(boolean on) {
        if (on == (menu != null)) return; if (on && screenOpen) openScreen(false); if (on) console.input = null;
        menu = on ? new Menu(true, sounds::volume, () -> stage.style.label, () -> settings.small, () -> renderer.avatar, this::chosen) : null; stale = true; grab(!on);
    }
    private void chosen(Menu.Act a) {
        cues.clicked();
        switch (a) {
            case Menu.Act.Resume r -> stop(false); case Menu.Act.Save s -> save(s.end()); case Menu.Act.Abandon s -> { server.abandon(); end = s.end(); }
            case Menu.Act.Volume v -> sounds.volume(v.to()); case Menu.Act.Look l -> stage.style = stage.style.next(); case Menu.Act.Dress d -> stage.dress(d.as()); case Menu.Act.Letters l -> { settings.small = l.small(); settings.save(); }
            case Menu.Act.Play p -> { } case Menu.Act.Create c -> { } case Menu.Act.Delete d -> { } case Menu.Act.Quit q -> { }
        }
    }
    private void save(Menu.End then) { saveHotbars(); tellBars(); after = then; saving = server.saveNow(); }
    private void saved() {
        Future<Void> f = saving; saving = null;
        try { f.get(); if (after != null) end = after; else { menu.open(Menu.Page.PAUSE); menu.note("Saved."); } }
        catch (ExecutionException e) { menu.failed(Stage.why(e), after); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private void overlay(Ui ui) {
        if (!spawned) loading(ui); if (menu != null) { menu.draw(ui); return; } if (!spawned) return;
        if (player.rest > 0) { ui.fill(0, 0, ui.width(), ui.height(), (int) (player.rest * 235) << 24 | 0x05070F); ui.layer(); }
        double now = glfwGetTime(); if (screenOpen) { screen.draw(ui); return; }
        if (bookOpen) { Album.draw(ui, cw.book); return; }
        if (renderer.zoom > 1.5) { tube(ui); console.draw(ui, now); return; }
        int x = (int) Math.floor(player.body.x), z = (int) Math.floor(player.body.z); Chunk c = cw.world.chunkAt(x, z);
        float right = map.draw(ui, player.yaw, c == null ? "" : Ui.title(Biome.of(c.biomes[(z & 15) << 4 | x & 15]).name()), x + " " + (int) Math.floor(player.body.y) + " " + z);
        if (hover) { Herd.Hit a = animal(); hud.looks(ui, a != null ? Hover.about(a.beast(), held(), !bag || screen.count(held()) > 0) : Hover.about(cw, Hover.look(cw.world, player, target())), now, now < nextPlace, right); }
        boolean shapes = Items.block(held()).shapeable();
        if (held() != lastHeld) { lastHeld = held(); link.send(new ToServer.Hold(lastHeld)); hud.holds(held() == 0 ? "" : (cw.piece(held()) == null ? Ui.title(Items.name(held())) : cw.name(held())) + (family() == Placing.Family.BLOCK || !shapes ? "" : ", " + Ui.nice(family().name())), shapes && settings.tips && !settings.learned.contains("shape") ? "[C] hold to choose a shape" : null, now); }
        if (shaping()) hud.holds("", null, -9);
        List<String> unusual = new ArrayList<>(); if (!bag) unusual.add(Font.ENDLESS + " Free"); if (laying.mode != Laying.Mode.AUTO) unusual.add(Ui.title(laying.mode.name())); if (exact) unusual.add("Exact");
        int[] bar = mode.touches() ? screen.hotbars[screen.row] : new int[0]; hud.aim = renderer.aim(); hud.draw(ui, new Hud.State(bar, screen.shapes(), bag ? Arrays.stream(bar).map(screen::count).toArray() : null, screen.row, screen.slot, mode, unusual), now);
        if (player.meal != null) { int left = (int) Math.max(0, fullUntil - now); ui.text(player.meal.says + String.format(Locale.ROOT, " %d:%02d", left / 60, left % 60), 6, ui.height() - 28, 0xFFE8C88A); }
        if (shaping()) chooser(ui);
        console.draw(ui, now);
    }

    private World.Hit target() { return !mode.touches() ? null : cw.world.raycast(player.body.x, player.eyeY(), player.body.z, player.lookX(), player.lookY(), player.lookZ(), reach()); }

    // ---- spyglass and travel book ----

    private static final int SPYGLASS = Items.of(Items.Material.SPYGLASS); private static final float NEARER = 6;
    private boolean bookOpen; private Skyline.Tall aimed; private double aimedFor;
    /** Nothing in the hands to show: they hold the book or the spyglass. */
    private boolean away() { return bookOpen || renderer.zoom > 1.5; }
    private boolean raised() { return grabbed && mode.touches() && !screenOpen && !bookOpen && !console.open() && held() == SPYGLASS && (!bag || screen.count(SPYGLASS) > 0) && glfwGetMouseButton(window, GLFW_MOUSE_BUTTON_RIGHT) == GLFW_PRESS; }
    /** Brings the picture nearer or back, and counts how long a far place is held in sight. */
    private void look(double dt) {
        float want = opt.shot != null ? opt.zoom : raised() ? NEARER : 1; renderer.zoom = opt.shot != null ? want : (float) (want + (renderer.zoom - want) * Math.exp(-dt * 12)); if (Math.abs(renderer.zoom - want) < .01) renderer.zoom = want;
        Skyline.Tall t = spawned && renderer.zoom > 1.5 ? Horizon.pointed(cw, player) : null;
        if (t == null || !t.equals(aimed)) { aimed = t; aimedFor = 0; return; }
        double before = aimedFor; aimedFor += dt; if (before < 1 && aimedFor >= 1 && !cw.book.containsKey(t.kind())) link.send(new ToServer.Spot(t.x(), t.z()));
    }
    /** The round view through the spyglass. */
    private void tube(Ui ui) {
        float w = ui.width(), h = ui.height(), r = h * .47f, cx = w / 2, cy = h / 2;
        for (float y = 0; y < h; y += 2) { float d = Math.abs(y + 1 - cy), half = d >= r ? 0 : (float) Math.sqrt(r * r - d * d), rim = d >= r + 4 ? 0 : (float) Math.sqrt((r + 4) * (r + 4) - d * d); ui.fill(0, y, cx - rim, 2, 0xFF0B0A09); ui.fill(cx + rim, y, w - cx - rim, 2, 0xFF0B0A09); if (rim > 0) { ui.fill(cx - rim, y, rim - half, 2, 0xFF7C5418); ui.fill(cx + half, y, rim - half, 2, 0xFF4A3010); } }
        if (aimed != null) { boolean known = cw.book.containsKey(aimed.kind()); String s = known ? Ui.nice(aimed.kind().name()) : "hold still"; ui.fill(cx - Ui.width(s) / 2 - 3, cy + r - 26, Ui.width(s) + 6, 11, 0xB01B1816); ui.text(s, cx - Ui.width(s) / 2, cy + r - 24, 0xFFE9E2D2); if (!known) ui.fill(cx - 20, cy + r - 12, (float) (40 * Math.min(1, aimedFor)), 2, 0xFFF0C050); }
        ui.layer();
    }

    /** The animal pointed at, or null. */
    private Herd.Hit animal() { return mode.touches() ? aim().animal() : null; }
    private jaffa.core.loot.Gear.Piece piece() { return screen.count(held()) == 0 ? null : cw.piece(held()); }
    private double reach() { return Rules.REACH + (piece() == null ? 0 : new jaffa.core.loot.Sums(piece(), List.of()).get(jaffa.core.loot.Stat.REACH)); }
    /** Seconds for one swing at this block with what is in the hand. */
    private double beat(World.Hit t) { return jaffa.core.loot.Sums.swing(piece(), cw.world.get(t.x(), t.y(), t.z()), t.y()); }
    private Aim aim() { World.Hit t = target(); return Aim.at(cw.herd, cw.rafts, player, t == null ? Rules.REACH : Math.sqrt(Math.pow(t.px() - player.body.x, 2) + Math.pow(t.py() - player.eyeY(), 2) + Math.pow(t.pz() - player.body.z, 2))); }
    /** The button went down on an animal, so until it is let go it neither digs nor lays. */
    private boolean petting;

    private void act(double now, double dt) {
        boolean left = glfwGetMouseButton(window, GLFW_MOUSE_BUTTON_LEFT) == GLFW_PRESS, right = glfwGetMouseButton(window, GLFW_MOUSE_BUTTON_RIGHT) == GLFW_PRESS;
        if (stale) { stale = left || right; left = right = false; }
        if (!left) nextBreak = 0;
        if (held() == SPYGLASS && raised()) { wasLeft = left; strike(dt, false); return; } // both hands are on it
        if (!left && !right) petting = false;
        if (!petting && raftClick(left, right)) { petting = true; wasLeft = left; strike(dt, false); return; } // before the arm starts, or it would hit what is behind
        boolean pressed = left && !wasLeft; if (pressed && held() != CHISEL && !shaping()) swing.press(); wasLeft = left;
        if (!right) { nextPlace = 0; laying.release(); }
        if (!left && !right) { filled.clear(); sweep = null; }
        if ((left || right) && !petting) {
            Herd.Hit a = animal();
            if (a != null && pressed) { link.send(new ToServer.Strike(a.id())); petting = true; } else if (a != null && right && nextPlace == 0 && bag && screen.count(held()) == 0 && Hover.helps(a.beast(), held())) { console.add(Hover.missing(held())); petting = true; } else if (a != null && right && nextPlace == 0) { link.send(new ToServer.Tend(a.id(), owned(), bag)); petting = true; if (held() == Items.of(Items.Material.WHEAT)) cw.herd.offer(a.id()); } else if (a != null) { strike(dt, false); return; }
        }
        if (petting) { strike(dt, false); return; }
        if (held() == CHISEL) {
            World.Hit t = target(); boolean first = left ? nextBreak == 0 : nextPlace == 0;
            // It still opens chests and turns motors, but never digs.
            strike(dt, false);
            if (left || t == null || sweep != null || cw.world.get(t.x(), t.y(), t.z()).shapeable()) { if ((left || right) && now >= Math.max(nextBreak, nextPlace)) { nextBreak = nextPlace = now + REPEAT; if (!cutting.busy()) { swing.tap(Swing.Kind.CHISEL); carve(left, first); } } return; }
        }
        if (shaping()) left = false; // choosing a shape must not dig
        strike(dt, left);
        if (right && now >= nextPlace) { pressed = nextPlace == 0; nextPlace = now + REPEAT; use(); }
    }
    /** Gets on or off as the server says; what the player rides now. */
    private Raft rafts(double dt) {
        Rafting r = cw.rafts; for (Rafting.Craft c : r.all.values()) c.age += dt; player.decks.all = r.all.values(); if (r.lost == player.raftId) player.getOff(); r.lost = -2;
        Rafting.Craft on = r.all.get(r.boarded); r.boarded = -1; if (on != null) player.board(on.id, on.x, on.y, on.z, on.yaw);
        return player.raft;
    }
    /** Whether the buttons went down on a raft, or to launch one. */
    private static final int RAFT = Items.of(Items.Material.RAFT);
    private boolean raftClick(boolean left, boolean right) {
        if (!left && !right || !mode.touches()) return false;
        World.Hit t = target(); Aim a = aim(); Rafting.Craft c = a.raft();
        if (left ? wasLeft : nextPlace != 0) return false; // it was pressed for something else
        if (c != null) { link.send(left ? new ToServer.TakeRaft(c.id) : new ToServer.Board(c.id)); return true; }
        if (a.animal() != null || left || owned() != RAFT) return false;
        World.Hit water = Hover.look(cw.world, player, t); if (water != null && cw.world.get(water.x(), water.y(), water.z()).liquid()) link.send(new ToServer.Launch(water.x(), water.y(), water.z(), player.yaw, bag));
        return true;
    }
    /** Moves the arm on. At a block it keeps the beat of digging, and quicker when building for free; in the open air each tool has its own weight. */
    private void strike(double dt, boolean held) {
        if (!mode.touches()) { renderer.swing = null; renderer.cracks = 0; return; }
        // An arm swung at an animal must not dig what is behind it.
        World.Hit t = petting || animal() != null ? null : target(); boolean at = t != null && cw.world.get(t.x(), t.y(), t.z()).breakable();
        boolean contact = swing.update(dt, held, Swing.Kind.of(owned()), !at ? 0 : bag ? beat(t) * Meal.swing(player.meal) / Digging.SWING : REPEAT); cues.swung(swing, contact, t != null, player); if (contact && t != null) blow(t);
        renderer.swing = screenOpen ? null : swing; renderer.inHand = owned(); double now = glfwGetTime();
        renderer.cracks = t == null ? 0 : mining.cracks(t.x(), t.y(), t.z(), cw.world.get(t.x(), t.y(), t.z()), now); if (t != null) { renderer.crackX = t.x(); renderer.crackY = t.y(); renderer.crackZ = t.z(); }
    }
    /** The moment a tool lands: chips, a crack or the break, all at once. */
    private void blow(World.Hit t) {
        Block b = cw.world.get(t.x(), t.y(), t.z()); if (b == Block.AIR) return; List<int[]> nine = nine(t); if (!nine.isEmpty()) { crush(t, b, nine); return; }
        if (!mining.blow(t.x(), t.y(), t.z(), b, owned(), !bag, glfwGetTime())) { if (mining.began()) link.send(new ToServer.Dig(t.x(), t.y(), t.z())); renderer.chips(b, t, 6); cues.struck(b, t.x(), t.y(), t.z()); return; }
        if (bag) swing.rest(Digging.pause(mining.blows() * jaffa.core.loot.Sums.swing(piece(), b, t.y()) * Meal.swing(player.meal) / Digging.SWING));
        renderer.chips(b, t, 6); renderer.burst(b, t.x() + .5, t.y() + .5, t.z() + .5, bag ? 22 : 10, 1.5); cues.broke(b, t.x(), t.y(), t.z());
        cw.set(t.x(), t.y(), t.z(), Block.AIR); link.send(new ToServer.Break(t.x(), t.y(), t.z(), owned()));
    }
    /** What the hammer in hand breaks here, or nothing if it does not or left Shift asks for one block only. */
    private List<int[]> nine(World.Hit t) { return t == null || !Hammer.is(owned()) || glfwGetKey(window, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS ? List.of() : Hammer.cells(cw.world, t.x(), t.y(), t.z(), way(t)); }
    private static int way(World.Hit t) { return t.nx() != 0 ? 0 : t.ny() != 0 ? 1 : 2; }
    private void crush(World.Hit t, Block b, List<int[]> nine) {
        if (!mining.blow(cw.world, nine, way(t), owned(), !bag, glfwGetTime())) { if (mining.began()) link.send(new ToServer.Dig(t.x(), t.y(), t.z())); renderer.chips(b, t, 9); cues.struck(b, t.x(), t.y(), t.z()); return; }
        if (bag) swing.rest(Digging.pause(mining.blows() * jaffa.core.loot.Sums.swing(piece(), b, t.y())));
        renderer.chips(b, t, 6); cues.broke(b, t.x(), t.y(), t.z());
        for (int[] c : nine) { renderer.burst(cw.world.get(c[0], c[1], c[2]), c[0] + .5, c[1] + .5, c[2] + .5, 7, 1.5); cw.set(c[0], c[1], c[2], Block.AIR); }
        link.send(new ToServer.Crush(t.x(), t.y(), t.z(), way(t), owned())); undo.push(new int[]{t.x(), t.y(), t.z(), CRUSHED, -1, -1, (int) glfwGetTime()}); if (undo.size() > Rules.TAKE_BACK_COUNT) undo.removeLast(); start.broke();
    }
    /** Instead of a block, in what can be undone. */
    private static final int CRUSHED = -1;
    private final Laying laying = new Laying();
    /** Whether the button may lay a block here now. Unlike opening a chest this is asked again in every frame. */
    private boolean lays(World.Hit t, int x, int y, int z) {
        nextPlace = glfwGetTime(); if (robot) laying.release(); int axis = t.nx() != 0 ? 0 : t.ny() != 0 ? 1 : 2; boolean wet = player.eyesIn(cw.world).liquid();
        if (!laying.may(glfwGetTime(), axis, x, y, z, player.fly ? 0 : Math.hypot(player.body.vx, player.body.vz), !player.fly && !wet && !player.body.onGround)) return false;
        laying.laid(glfwGetTime(), x, y, z); if (cw.world.get(x, y, z).replaceable()) mining.laid(x, y, z, Items.block(held()), glfwGetTime()); renderer.poke = 0; return true;
    }
    private boolean robot;
    private static final int BUCKET = Items.of(Items.Material.BUCKET), WATER_BUCKET = Items.of(Items.Material.BUCKET_WATER), LAVA_BUCKET = Items.of(Items.Material.BUCKET_LAVA);
    /** Fills or empties the bucket in hand, once for each click. False if there is nothing for it to do here. */
    private boolean bucket(World.Hit t) {
        int item = held(), becomes; if (item != BUCKET && item != WATER_BUCKET && item != LAVA_BUCKET || bag && screen.count(item) == 0) return false;
        int x, y, z;
        if (item == BUCKET) {
            World.Hit l = Hover.look(cw.world, player, t); Block b = l == null ? Block.AIR : cw.world.get(l.x(), l.y(), l.z()); if (b != Block.WATER && b != Block.LAVA) return false;
            x = l.x(); y = l.y(); z = l.z(); becomes = b == Block.WATER ? WATER_BUCKET : LAVA_BUCKET;
        } else {
            if (t == null) return false;
            boolean onto = cw.world.get(t.x(), t.y(), t.z()).replaceable(); x = t.x() + (onto ? 0 : t.nx()); y = t.y() + (onto ? 0 : t.ny()); z = t.z() + (onto ? 0 : t.nz()); becomes = BUCKET;
            if (!cw.world.get(x, y, z).replaceable() || cw.world.get(x, y, z).source()) return false;
        }
        link.send(new ToServer.Use(x, y, z, item, bag)); nextPlace = Double.MAX_VALUE;
        // The next one of the pile stays in hand.
        if (!bag || screen.count(item) == 1) screen.hotbars[screen.row][screen.slot] = becomes;
        return true;
    }
    private void fit(World.Hit t, Block b) {
        if (bag && screen.count(held()) == 0) return;
        Placing.Plan p = Fittings.plan(cw.world, t, player.lookX(), player.lookZ(), b); if (p == null) return;
        int[] d = Fittings.partner(p.shape()); if (b.solid() && (player.body.overlaps(p.x(), p.y(), p.z(), p.shape()) || d != null && player.body.overlaps(p.x() + d[0], p.y() + d[1], p.z() + d[2], p.shape()))) return;
        if (!lays(t, p.x(), p.y(), p.z())) return;
        cw.set(p.x(), p.y(), p.z(), b, p.shape()); if (d != null) cw.set(p.x() + d[0], p.y() + d[1], p.z() + d[2], b, p.shape() | Fittings.FAR);
        link.send(new ToServer.Place(p.x(), p.y(), p.z(), b.id(), (byte) 1, bag, p.shape()));
    }
    /** Whether the right button has only just gone down, and when the last meal stops helping. */
    private boolean pressed; private double fullUntil;
    /** Bites into what is in the hand, once for each press, so that a hand full of seed is not eaten up while sowing. */
    private void eat() {
        if (!pressed || Meal.of(held()) == null || bag && screen.count(held()) == 0) return;
        nextPlace = Double.MAX_VALUE; link.send(new ToServer.Eat(held(), bag));
    }
    private void use() {
        if (!mode.touches()) return;
        World.Hit t = target(); boolean sneak = glfwGetKey(window, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS; Block over = t == null ? Block.AIR : cw.world.get(t.x(), t.y(), t.z());
        if ((sneak || over != Block.CHEST && !Laying.opens(over, Block.AIR)) && bucket(t)) return;
        if (t == null) { eat(); return; }
        // On top of a furnace is the place for pans and pots; its sides open it, whatever is in the hand.
        boolean stove = Cookware.of(held()) != null, none = bag && screen.count(held()) == 0; if (stove && (over != Block.FURNACE || t.ny() <= 0) && !Laying.opens(over, Block.AIR)) return;
        if (Hover.wheel(cw, t) != null) { if (!laying.touches()) return; renderer.poke = 0; link.send(new ToServer.Use(t.x(), t.y(), t.z(), held(), bag)); nextPlace = Double.MAX_VALUE; return; }
        if (!sneak && Laying.opens(over, Items.block(held()))) { if (!laying.touches()) return; if (over == Block.COOKWARE || stove && t.ny() > 0) renderer.poke = 0; link.send(new ToServer.Use(t.x(), t.y(), t.z(), none || stove && over == Block.FURNACE && t.ny() <= 0 ? 0 : held(), bag)); nextPlace = Double.MAX_VALUE; return; }
        if (cw.world.get(t.x(), t.y(), t.z()) == Block.TNT && !sneak) { if (!laying.touches()) return; link.send(new ToServer.Ignite(t.x(), t.y(), t.z())); nextPlace += .3; return; }
        if (cw.world.get(t.x(), t.y(), t.z()) == Block.MOTOR && !sneak) { if (!laying.touches()) return; link.send(new ToServer.Use(t.x(), t.y(), t.z(), 0, false)); nextPlace += .2; return; }
        if (cw.world.get(t.x(), t.y(), t.z()) == Block.SPRING_PAD && Items.tool(owned()) == Items.Tool.HAMMER) { nextPlace = Double.MAX_VALUE; link.send(sneak ? new ToServer.Turn(t.x(), t.y(), t.z()) : new ToServer.Use(t.x(), t.y(), t.z(), held(), bag)); return; }
        if (cw.world.get(t.x(), t.y(), t.z()) == Block.PEG_DRUM && !sneak && peg(t)) return;
        if (cw.world.get(t.x(), t.y(), t.z()) == Block.CRAFTER && sneak == (held() == Items.of(Block.CRAFTER))) { if (!laying.touches()) return; link.send(new ToServer.Use(t.x(), t.y(), t.z(), held(), bag)); nextPlace += .1; return; }
        Block at = cw.world.get(t.x(), t.y(), t.z()), mine = Items.block(held()); boolean funnel = mine == Block.FUNNEL_IN || mine == Block.FUNNEL_OUT;
        // Funnels go onto chests, so only they need no sneaking there.
        if (!sneak && (at == Block.CHEST && !funnel || (at == Block.FUNNEL_IN || at == Block.FUNNEL_OUT) && !mine.machine() && mine != Block.CHEST || at == Block.BELT && mine == Block.AIR)) { if (!laying.touches()) return; link.send(new ToServer.Use(t.x(), t.y(), t.z(), held(), bag)); nextPlace += .2; return; }
        if (at == Block.TRELLIS && !sneak && mine != Block.TRELLIS && Farming.act(cw.world, t.x(), t.y(), t.z(), held()) == Farming.Act.PICK) { renderer.poke = 0; link.send(new ToServer.Use(t.x(), t.y(), t.z(), held(), bag)); return; }
        if (Items.tool(held()) == Items.Tool.HOE || Farming.sows(held())) {
            // Tufts and flowers are in the way of the ground below them.
            int down = !at.solid() && !at.crop() && at.shape == Block.Shape.CROSS ? 1 : 0; if (bag && screen.count(held()) == 0) return;
            if (Farming.act(cw.world, t.x(), t.y() - down, t.z(), held()) == Farming.Act.NONE) { if (!at.farmland() && !at.grows()) eat(); return; }
            if (Items.tool(held()) == Items.Tool.HOE) swing.tap(Swing.Kind.HOE); else renderer.poke = 0;
            link.send(new ToServer.Use(t.x(), t.y() - down, t.z(), held(), bag)); return;
        }
        if (Meal.of(held()) != null) { eat(); return; }
        // Pointing at a plant builds in its place, not beside it.
        Block b = Items.block(held()); if (b.shapeable()) { build(t, b); return; } if (Fittings.is(b)) { fit(t, b); return; }
        boolean onto = cw.world.get(t.x(), t.y(), t.z()).replaceable(); if (bag && screen.count(held()) == 0) return; if (b == Block.AIR) return;
        int x = t.x() + (onto ? 0 : t.nx()), y = t.y() + (onto ? 0 : t.ny()), z = t.z() + (onto ? 0 : t.nz());
        int axis = t.nx() != 0 ? 0 : t.ny() != 0 ? 1 : 2, look = Math.abs(player.lookX()) > Math.abs(player.lookZ()) ? 0 : 2;
        if (b.machine()) {
            ClientWorld.Machine on = sneak ? null : cw.machine(t.x(), t.y(), t.z());
            if (b == Block.GEARBOX) axis = axis == 1 ? 2 - look : 1; // keep an open side towards what was clicked
            else if (on != null && on.kind != Block.GEARBOX) {
                boolean cogs = (b == Block.COG || b == Block.LARGE_COG) && (on.kind == Block.COG || on.kind == Block.LARGE_COG || on.kind == Block.CRAFTER);
                if (cogs && axis != on.axis && (b == Block.LARGE_COG) != (on.kind == Block.LARGE_COG)) { // a large and a small cog mesh corner to corner
                    int side = 3 - axis - on.axis, best = 0;
                    for (int s = 1; s >= -1 && best == 0; s -= 2) if (cw.world.get(x + (side == 0 ? s : 0), y + (side == 1 ? s : 0), z + (side == 2 ? s : 0)).replaceable()) best = s;
                    x += side == 0 ? best : 0; y += side == 1 ? best : 0; z += side == 2 ? best : 0;
                }
                axis = on.axis;
            }
            if (b == Block.CRAFTER && (on == null || on.kind != b)) axis = look; // its window faces the player
            // Away from the wall or down from the ceiling it is put on; on the floor, the way you look.
            if (b == Block.SPRING_PAD) axis = t.ny() < 0 ? Springs.DOWN : t.nx() != 0 ? t.nx() > 0 ? Springs.EAST : Springs.WEST : t.nz() != 0 ? t.nz() > 0 ? Springs.SOUTH : Springs.NORTH : look == 0 ? player.lookX() > 0 ? Springs.EAST : Springs.WEST : player.lookZ() > 0 ? Springs.SOUTH : Springs.NORTH;
            if (b == Block.CHIME && on == null) axis = Music.beside(cw, x, y, z, 2 - look); // along the drum next to it
            if (b == Block.BELT && on == null) axis = 2 - look; // runs the way you look
            if (axis == 1 && (b == Block.BELT || b == Block.WATER_WHEEL || b == Block.PRESS || b == Block.CRUSHING_WHEEL || b == Block.PEG_DRUM || b == Block.CHIME)) axis = 2 - look;
        }
        if (b == Block.TRELLIS) {
            axis = at == b ? (cw.world.note(t.x(), t.y(), t.z()) & Farming.ALONG_Z) != 0 ? 2 : 0 : 2 - look; // goes on as it runs, or stands across the view
            if (at == b && !sneak) { int up = t.y() + 1; while (cw.world.get(t.x(), up, t.z()) == b) up++; if (cw.world.get(t.x(), up, t.z()).replaceable() && cw.world.stands(b, t.x(), up, t.z())) { x = t.x(); y = up; z = t.z(); } }
        }
        if (y >= Chunk.HEIGHT || !cw.world.get(x, y, z).replaceable() || !cw.world.stands(b, x, y, z) || b.solid() && player.body.overlaps(x, y, z) || !b.standsOn(cw.world.get(x, y - 1, z))) return;
        if (!lays(t, x, y, z)) return;
        cw.set(x, y, z, b, b == Block.TRELLIS && axis == 2 ? Farming.ALONG_Z : 0); cues.placed(b, x, y, z); if (b.machine()) cw.place(x, y, z, b == Block.SPRING_PAD ? new ClientWorld.Machine(b, 0, 0, Springs.item(axis, 0)) : new ClientWorld.Machine(b, axis, 0, 0));
        link.send(new ToServer.Place(x, y, z, b.id(), (byte) axis, bag));
    }

    /** The hole of a peg drum that is pointed at, or null. */
    private Music.Hole hole(World.Hit t) {
        ClientWorld.Machine m = t == null ? null : cw.machine(t.x(), t.y(), t.z()); if (m == null || m.kind != Block.PEG_DRUM) return null; Tune u = cw.music.tunes.get(Gears.key(t.x(), t.y(), t.z()));
        return u == null ? null : Music.aim(player, t, m.axis, Music.angle(renderer.clock(), m.speed, u.turn));
    }
    /** Puts a peg in or out, once for each press. At the end of a drum it turns it by hand, unless there is a part in the hand to build on. */
    private boolean peg(World.Hit t) {
        Music.Hole h = hole(t); if (h == null || h.note() < 0 && Items.block(owned()).machine()) return false; if (!laying.touches()) return true; nextPlace = Double.MAX_VALUE;
        if (h.note() < 0) link.send(new ToServer.Crank(h.x(), h.y(), h.z())); else { cues.pegged(cw, h); link.send(new ToServer.Peg(h.x(), h.y(), h.z(), (byte) h.step(), (byte) h.note())); }
        return true;
    }

    /** Puts the block being looked at in the hand. */
    private void pick() {
        World.Hit t = target(); if (t == null) return;
        Block b = cw.world.get(t.x(), t.y(), t.z());
        int[] bar = screen.hotbars[screen.row]; Farming.Plant grown = b == Block.CROP ? Farming.plant(cw.world.note(t.x(), t.y(), t.z())) : null; int item = grown != null ? grown.item() : b.crop() ? Farming.seed(b) : b == Block.COOKWARE ? Cookware.item(Cookware.kind(cw.world.note(t.x(), t.y(), t.z()))) : b.farmland() ? Items.of(Block.FARMLAND) : Items.of(b);
        for (int i = 0; i < bar.length; i++) if (bar[i] == item) { screen.slot = i; break; }
        if (!Items.valid(item)) return;
        bar[screen.slot] = item; screen.families[screen.row][screen.slot] = Placing.family(cw.world.shape(t.x(), t.y(), t.z())).ordinal(); lastHeld = -1;
    }
    private Placing.Family family() { return Placing.Family.of(screen.families[screen.row][screen.slot]); }
    /** C is down: the wheel, the digits and the mouse buttons change shapes. */
    private boolean shaping() { return robotShapes || grabbed && !console.open() && !screenOpen && key(GLFW_KEY_C) > 0; }
    private boolean robotShapes, exact;
    /** Cells built since the button went down: a held button never fills them up. */
    private final Set<Long> filled = new HashSet<>();
    /** Block, shape before and after of the change that a held button repeats on others like it. */
    private int[] sweep;
    private final Deque<int[]> undo = new ArrayDeque<>();

    private boolean affords(Block b, int eighths) { return !bag || screen.count(Items.of(b)) * 8 + screen.count(Items.pieces(b)) >= eighths; }
    private Placing.Plan plan(World.Hit t, Block b) { Placing.Plan p = Placing.at(cw.world, t, player.lookX(), player.lookZ(), b, family(), exact); return p == null || player.body.overlaps(p.x(), p.y(), p.z(), p.shape()) || !affords(b, p.cost()) ? null : p; }
    private void build(World.Hit t, Block b) {
        Placing.Plan p = plan(t, b); if (p == null || !cw.world.get(p.x(), p.y(), p.z()).replaceable() && filled.contains(Gears.key(p.x(), p.y(), p.z()))) return;
        if (!lays(t, p.x(), p.y(), p.z())) return;
        filled.add(Gears.key(p.x(), p.y(), p.z())); cw.set(p.x(), p.y(), p.z(), b, p.shape()); cues.placed(b, p.x(), p.y(), p.z()); link.send(new ToServer.Place(p.x(), p.y(), p.z(), b.id(), (byte) 1, bag, p.shape()));
    }
    /** The cell and shape that C and a mouse button would make, or null. */
    private int[] carved(World.Hit t, boolean less) {
        double k = less ? -.01 : .01, x = t.px() + t.nx() * k, y = t.py() + t.ny() * k, z = t.pz() + t.nz() * k; int cx = (int) Math.floor(x), cy = (int) Math.floor(y), cz = (int) Math.floor(z);
        Block b = cw.world.get(cx, cy, cz); if (b != cw.world.get(t.x(), t.y(), t.z())) return null;
        int s = cw.world.shape(cx, cy, cz); if (Shapes.grown(s)) return null; return new int[]{cx, cy, cz, less ? Carving.less(s, x - cx, y - cy, z - cz) : Carving.more(s, x - cx, y - cy, z - cz)};
    }
    private void carve(boolean less, boolean first) {
        World.Hit t = target(); if (t == null) return;
        int b = cw.world.get(t.x(), t.y(), t.z()).ordinal(), s = cw.world.shape(t.x(), t.y(), t.z());
        if (!first) { if (sweep != null && sweep[0] == b && sweep[1] == s) reshape(t.x(), t.y(), t.z(), sweep[2], false); return; }
        int[] c = carved(t, less); if (c == null) return;
        int before = cw.world.shape(c[0], c[1], c[2]); if (reshape(c[0], c[1], c[2], c[3], true)) sweep = new int[]{b, before, c[3]};
    }
    private boolean reshape(int x, int y, int z, int after, boolean say) {
        Block b = cw.world.get(x, y, z); int before = cw.world.shape(x, y, z), more = Shapes.volume(after) - Shapes.volume(before);
        if (Shapes.grown(before)) { if (say) console.add("That is still growing."); return false; }
        if (!b.shapeable()) { if (say) console.add("That cannot be reshaped."); return false; }
        if (after == before || !Shapes.legal(after) || b.loose() && !Placing.lies(after) || player.body.overlaps(x, y, z, after)) return false;
        // What was just cut off goes back with the crumbs it gave.
        int[] u = undo.peek(); boolean back = u != null && u[0] == x && u[1] == y && u[2] == z && u[4] == after && u[5] == before && recent(u) && affords(Items.crumbs(b), more);
        if (more > 0 && !back && !affords(b, more)) { if (say) console.add("Not enough " + Ui.nice(b.name()) + "."); return false; }
        // In survival taking something off is work; the server counts the same strokes.
        if (mode == Mode.SURVIVAL && more < 0) { if (cutting.busy()) return false; cutting.start(x, y, z, b, before, after, held(), back || mining.fresh(Gears.key(x, y, z), b, glfwGetTime()) ? 1 : Digging.strokes(b, -more)); return true; }
        cutOff(x, y, z, b, before, after, held()); return true;
    }
    private void cutOff(int x, int y, int z, Block b, int before, int after, int tool) {
        send(x, y, z, b, before, after, tool); undo.push(new int[]{x, y, z, b.ordinal(), Shapes.ground(before) ? before & ~Shapes.NATURAL : before, after, (int) glfwGetTime()}); if (undo.size() > Rules.TAKE_BACK_COUNT) undo.removeLast();
    }
    private final Cutting cutting = new Cutting();
    /** Goes on with a cut that takes several strokes. */
    private void cut(double now) {
        if (!cutting.busy()) return; World.Hit t = screenOpen || held() != cutting.tool ? null : target(); int x = cutting.x, y = cutting.y, z = cutting.z; Block b = cutting.block;
        switch (cutting.beat(cw.world, t != null && t.x() == x && t.y() == y && t.z() == z, now)) {
            case STROKE -> { if (cutting.began()) link.send(new ToServer.Dig(x, y, z)); swing.tap(Swing.Kind.CHISEL); renderer.chips(b, t, 4); cues.struck(b, x, y, z); }
            case DONE -> { cutting.stop(); swing.tap(Swing.Kind.CHISEL); cutOff(x, y, z, b, cutting.before, cutting.after, cutting.tool); }
            case NONE -> { }
        }
        if (cutting.cracks() > 0) { renderer.cracks = cutting.cracks(); renderer.crackX = x; renderer.crackY = y; renderer.crackZ = z; }
    }
    private void send(int x, int y, int z, Block b, int before, int after, int tool) {
        renderer.burst(b, x + .5, y + .5, z + .5, 4, .6); cues.chiselled(b, x, y, z); cw.set(x, y, z, b, after); link.send(new ToServer.Carve(x, y, z, before, after, tool, bag));
    }
    private static boolean recent(int[] change) { return glfwGetTime() - change[6] < Rules.TAKE_BACK_SECONDS - 1; }
    private void undo() {
        while (!undo.isEmpty() && undo.peek()[3] == CRUSHED && (!recent(undo.peek()) || !cw.world.get(undo.peek()[0], undo.peek()[1], undo.peek()[2]).replaceable())) undo.pop();
        if (undo.isEmpty()) return;
        // It stays on the list until the blocks are back, as the bag may lack something yet.
        if (undo.peek()[3] == CRUSHED) { link.send(new ToServer.Restore(undo.peek()[0], undo.peek()[1], undo.peek()[2], bag)); return; }
        int[] u = undo.pop(); Block b = Block.of(u[3]); if (cw.world.get(u[0], u[1], u[2]) != b || cw.world.shape(u[0], u[1], u[2]) != u[5]) { console.add("That block has changed since."); return; }
        int tool = !bag || screen.count(CHISEL) > 0 ? CHISEL : 0;
        int more = Shapes.volume(u[4]) - Shapes.volume(u[5]); if (tool == 0 || more > 0 && !affords(b, more) && !(recent(u) && affords(Items.crumbs(b), more))) { undo.push(u); console.add("That takes a chisel and the pieces again."); return; }
        send(u[0], u[1], u[2], b, u[5], u[4], tool);
    }
    /** Digit or wheel while C is down. */
    private void shape(int digit, int turn) {
        World.Hit t = target();
        if (held() != CHISEL) { if (Items.block(held()).shapeable()) { screen.families[screen.row][screen.slot] = digit >= 0 ? digit : Math.floorMod(family().ordinal() + turn, 9); lastHeld = -1; } return; }
        if (t == null) return;
        int s = cw.world.shape(t.x(), t.y(), t.z()), axis = t.nx() != 0 ? 0 : t.nz() != 0 ? 2 : 1;
        reshape(t.x(), t.y(), t.z(), digit >= 0 ? Placing.facing(cw.world, t.x(), t.y(), t.z(), Placing.Family.of(digit), player.lookX(), player.lookZ()) : Shapes.turn(s, axis, turn > 0), true);
    }
    /** With a hammer or a pad in the hand: dotted lines that show where the nearest pads throw you. */
    private void arcs() {
        if (screenOpen || !spawned || Items.tool(held()) != Items.Tool.HAMMER && Items.block(held()) != Block.SPRING_PAD) return;
        int cx = (int) Math.floor(player.body.x) >> 4, cz = (int) Math.floor(player.body.z) >> 4; List<int[]> pads = new ArrayList<>();
        for (int z = cz - 1; z <= cz + 1; z++) for (int x = cx - 1; x <= cx + 1; x++) { var here = cw.machines.get(Chunk.key(x, z)); if (here != null) for (var e : here.entrySet()) if (e.getValue().kind == Block.SPRING_PAD) { int i = e.getKey(); pads.add(new int[]{(x << 4) + (i & 15), i >> 8, (z << 4) + (i >> 4 & 15), e.getValue().item}); } }
        pads.sort(Comparator.comparingDouble(p -> Math.pow(p[0] + .5 - player.body.x, 2) + Math.pow(p[1] - player.body.y, 2) + Math.pow(p[2] + .5 - player.body.z, 2)));
        for (int[] p : pads.subList(0, Math.min(5, pads.size()))) {
            List<double[]> way = Springs.path(cw.world, p[0], p[1], p[2], p[3], Rules.PLAYER_WIDTH, Rules.PLAYER_HEIGHT);
            for (int i = 1; i < way.size(); i++) { double[] d = way.get(i); boolean end = i == way.size() - 1; renderer.dots.add(new double[]{d[0], d[1] + (end ? .12 : .1), d[2], end ? .24 : .09}); }
        }
    }
    /** Shows what the next click would make. */
    private void preview() {
        World.Hit t = screenOpen || animal() != null ? null : target(); cw.music.aimed = hole(t); if (t == null || !spawned) return;
        for (int[] c : nine(t)) renderer.marks.add(new Renderer.Mark(c[0], c[1], c[2], cw.world.shape(c[0], c[1], c[2]), 0xC0101010));
        Block b = Items.block(held());
        if (b.shapeable()) { int on = cw.world.shape(t.x(), t.y(), t.z()); if (!laying.outline() && family() == Placing.Family.BLOCK && (on == 0 || Shapes.fitting(on))) return; Placing.Plan p = plan(t, b); if (p != null) renderer.marks.add(new Renderer.Mark(p.x(), p.y(), p.z(), p.shape(), 0xD0FFFFFF)); return; }
        if (held() != CHISEL || !cw.world.get(t.x(), t.y(), t.z()).shapeable()) return;
        for (int i = 0; i < 2; i++) {
            int[] c = carved(t, i == 0); if (c == null) continue; int s = cw.world.shape(c[0], c[1], c[2]);
            if (Shapes.octants(s) && Shapes.octants(c[3]) && s != c[3]) renderer.marks.add(new Renderer.Mark(c[0], c[1], c[2], Shapes.mask(s) ^ Shapes.mask(c[3]), i == 0 ? 0xFFFF5040 : 0xFF60E060));
        }
    }
    private void chooser(Ui ui) {
        World.Hit t = target(); int item = held(); Placing.Family now = family();
        if (item == CHISEL && t != null) { item = Items.of(cw.world.get(t.x(), t.y(), t.z())); now = Placing.family(cw.world.shape(t.x(), t.y(), t.z())); }
        if (!Items.block(item).shapeable()) return;
        if (grabbed) settings.learn("shape"); float w = 9 * 20 + 6, x = (float) Math.floor((ui.width() - w) / 2), y = ui.height() - 76; ui.layer(); Theme.plate(ui, x, y, w, 35, Theme.LIGHT);
        for (int i = 0; i < 9; i++) { boolean on = now.ordinal() == i; float sx = x + 4 + i * 20; Theme.button(ui, "", sx, y + 3, 18, 18, on ? Theme.State.ON : Theme.State.PLAIN); ui.icon(item, Placing.Family.of(i).shape(), sx + 9, y + 12, 13, 1); ui.count(i + 1, sx + 5, y + 5, on ? Theme.GOLD : Theme.WHITE); }
        ui.middle(Ui.title(now.name()) + (exact ? ", exact" : ""), x, w, y + 24, Theme.TEXT); ui.layer();
    }
    private int held() { return screen.hotbars[screen.row][screen.slot]; }
    private void toss(int n) { if (held() != 0 && mode.touches()) link.send(new ToServer.Throw(held(), n, bag)); }

    private void openScreen(boolean open) { screenOpen = open; if (open) { renderer.paint.need = Screen.LEAST; screen.open(); pointer(); } else { saveHotbars(); cues.closed(); } if (opt.shot == null && opt.smoke == 0) grab(!open); }
    /** Places the mouse in interface pixels. */
    private void pointer() { float[] p = stage.point(mouseX, mouseY); if (menu != null) menu.mouse(p[0], p[1]); else screen.mouse(p[0], p[1]); }
    /** Runs what needs the player's own eyes here; the server does the rest. */
    private void say(String text) {
        String[] w = text.split("\\s+", 2);
        switch (w[0].toLowerCase(Locale.ROOT)) {
            case "" -> { }
            case "/volume" -> {
                if (w.length > 1 && w[1].trim().matches("\\d|10")) sounds.volume(Integer.parseInt(w[1].trim()) / 10.0); else if (w.length > 1) { console.add("Use it like this: /volume 0..10"); return; }
                console.add("Volume " + Math.round(sounds.volume() * 10) + " of 10" + (sounds.on() ? "." : ", but there is no sound device."));
            }
            case "/interface" -> {
                switch (w.length > 1 ? w[1].trim() : "") { case "small" -> settings.small = true; case "large" -> settings.small = false; case "tips" -> settings.tips = !settings.tips; case "fill" -> settings.fill = !settings.fill; default -> { console.add("Use it like this: /interface small, large, tips or fill"); return; } }
                settings.save(); console.add("Letters are " + (settings.small ? "small" : "large") + ", tips are " + (settings.tips ? "on" : "off") + ", new things " + (settings.fill ? "go" : "do not go") + " into the bar.");
            }
            case "/fly" -> { if (!mode.flies() || !mode.touches()) { console.add(mode.says); return; } player.fly = !player.fly; console.add(player.fly ? "Flying." : "Walking."); }
            case "/hidden" -> { renderer.sight.on = !renderer.sight.on; console.add(renderer.sight.on ? "Caves that nobody can see are left out." : "Everything is drawn, also hidden caves."); }
            case "/bob" -> { player.bob = !player.bob; console.add(player.bob ? "The view bobs while walking." : "The view stays level while walking."); }
            case "/recipe" -> { int item = Items.named(w.length > 1 ? w[1].trim() : ""); if (item == 0) console.add("There is no such item."); else { openScreen(true); screen.show(item, false); } }
            default -> link.send(new ToServer.Say(text));
        }
    }
    /** One random but repeatable action for the hidden play test. */
    private void robot(int n) {
        robot = true; laying.mode = Laying.Mode.values()[n % 3];
        Random r = new Random(n); player.pitch = 60; player.yaw = n * 25; screen.row = n / 9 % Screen.ROWS; screen.slot = n % 9;
        if (n % 12 == 5) openScreen(true);
        if (screenOpen) {
            for (int i = 0; i < 6; i++) { screen.mouse(r.nextFloat() * renderer.width(), r.nextFloat() * renderer.height()); screen.click(r.nextInt(3), r.nextInt(4) == 0); screen.type((char) ('a' + r.nextInt(26))); if (i == 3) screen.key(Screen.Key.values()[r.nextInt(6)], r.nextBoolean()); }
            if (n % 12 == 9) openScreen(false);
            return;
        }
        if (n % 7 == 6) toss(1);
        if (n % 20 == 19) { if (mode.free()) bag = !bag; map.zoom(); say(n % 40 == 19 ? "/what" : "/give water 5"); }
        if (Items.block(held()).shapeable()) screen.families[screen.row][screen.slot] = r.nextInt(9);
        if (held() == CHISEL) { robotShapes = true; if (r.nextInt(3) == 0) shape(r.nextInt(9), 0); else if (r.nextBoolean()) shape(-1, 1); else carve(r.nextInt(3) > 0, true); if (r.nextInt(5) == 0) undo(); return; }
        robotShapes = n % 5 == 0; filled.clear();
        if (n % 3 == 0) swing.press(); else use();
    }

    private Player.Wish wish() {
        if (!grabbed || console.open()) return new Player.Wish(0, 0, false, false, false);
        return new Player.Wish(key(GLFW_KEY_W) - key(GLFW_KEY_S), key(GLFW_KEY_D) - key(GLFW_KEY_A), key(GLFW_KEY_SPACE) > 0, key(GLFW_KEY_LEFT_CONTROL) > 0, key(GLFW_KEY_LEFT_SHIFT) > 0);
    }
    private int key(int k) { return glfwGetKey(window, k) == GLFW_PRESS ? 1 : 0; }

    private void grab(boolean on) { grabbed = on; fresh = true; glfwSetInputMode(window, GLFW_CURSOR, on ? GLFW_CURSOR_DISABLED : GLFW_CURSOR_NORMAL); }

    /** The key that opened a text field also arrives as a letter; that one is dropped. */
    private boolean typedKey;

    private void listen() {
        glfwSetCursorPosCallback(window, (w, x, y) -> {
            if (grabbed && !console.open() && !fresh) { player.yaw = (float) ((player.yaw + (x - mouseX) * .12 / renderer.zoom) % 360); player.pitch = (float) Math.max(-89.9, Math.min(89.9, player.pitch + (y - mouseY) * .12 / renderer.zoom)); }
            fresh = false; mouseX = x; mouseY = y; if (screenOpen || menu != null) pointer();
        });
        glfwSetScrollCallback(window, (w, dx, dy) -> {
            if (menu != null) { if (dy != 0) menu.scroll(dy); return; } if (dy == 0) return;
            if (screenOpen) { pointer(); screen.scroll(dy); } else if (shaping()) shape(-1, dy > 0 ? -1 : 1); else if (!console.open()) screen.slot = Math.floorMod(screen.slot - (int) Math.signum(dy), Screen.COLUMNS);
        });
        glfwSetCharCallback(window, (w, c) -> { if (c > 126 || menu != null) return; if (typedKey) typedKey = false; else if (screenOpen) screen.type((char) c); else console.type((char) c); });
        glfwSetWindowFocusCallback(window, (w, focus) -> { if (focus) return; if (grabbed && spawned && !console.open() && !stage.hidden) stop(true); else grab(false); });
        glfwSetMouseButtonCallback(window, (w, b, action, mods) -> { if (menu != null) { if (b == GLFW_MOUSE_BUTTON_LEFT) { pointer(); if (action == GLFW_PRESS) menu.click(); else menu.release(); } } else if (screenOpen) { if (action == GLFW_PRESS) { pointer(); screen.click(b, (mods & GLFW_MOD_SHIFT) != 0); } } else if (action == GLFW_PRESS && !grabbed) { grab(true); nextBreak = nextPlace = glfwGetTime() + .3; } else if (action == GLFW_PRESS && b == GLFW_MOUSE_BUTTON_MIDDLE) pick(); });
        glfwSetKeyCallback(window, (w, k, code, action, mods) -> {
            boolean shift = (mods & GLFW_MOD_SHIFT) != 0, erase = k == GLFW_KEY_BACKSPACE && action == GLFW_REPEAT;
            if (action != GLFW_PRESS && !erase) return;
            typedKey = false;
            if (menu != null) { Menu.Key m = Stage.key(k, shift); if (m != null && action == GLFW_PRESS) { pointer(); menu.key(m); } return; }
            if (console.open()) {
                switch (k) {
                    case GLFW_KEY_BACKSPACE -> console.erase(); case GLFW_KEY_ESCAPE -> console.input = null; case GLFW_KEY_ENTER, GLFW_KEY_KP_ENTER -> say(console.enter());
                    case GLFW_KEY_TAB -> console.complete(); case GLFW_KEY_UP -> console.recall(-1); case GLFW_KEY_DOWN -> console.recall(1); default -> { }
                }
                return;
            }
            if (screenOpen) {
                Screen.Key s = switch (k) { case GLFW_KEY_BACKSPACE -> Screen.Key.BACK; case GLFW_KEY_ENTER, GLFW_KEY_KP_ENTER -> Screen.Key.ENTER; case GLFW_KEY_R -> Screen.Key.RECIPE; case GLFW_KEY_U -> Screen.Key.USES; case GLFW_KEY_Q, GLFW_KEY_G -> Screen.Key.THROW; case GLFW_KEY_SLASH, GLFW_KEY_F -> Screen.Key.SEARCH; case GLFW_KEY_E, GLFW_KEY_ESCAPE -> Screen.Key.CLOSE; default -> null; };
                boolean was = screen.typing();
                if (was && k == GLFW_KEY_ESCAPE) screen.key(Screen.Key.CLOSE, shift);
                else if (was && s != Screen.Key.BACK && s != Screen.Key.ENTER) return; // a letter for the search box
                else if (!was && k >= GLFW_KEY_1 && k <= GLFW_KEY_9) screen.number(k - GLFW_KEY_1);
                else if (!was && k >= GLFW_KEY_RIGHT && k <= GLFW_KEY_UP) screen.move(k == GLFW_KEY_LEFT ? -1 : k == GLFW_KEY_RIGHT ? 1 : 0, k == GLFW_KEY_UP ? -1 : k == GLFW_KEY_DOWN ? 1 : 0);
                else if (!was && s == Screen.Key.ENTER) screen.click(0, shift);
                else if (s != null && screen.key(s, shift)) openScreen(false);
                if (!was && screen.typing()) typedKey = true;
                return;
            }
            if (k >= GLFW_KEY_1 && k <= GLFW_KEY_9) { if (shaping()) shape(k - GLFW_KEY_1, 0); else screen.slot = k - GLFW_KEY_1; }
            else if (k == GLFW_KEY_Z && (mods & GLFW_MOD_CONTROL) != 0) undo();
            else if (k == GLFW_KEY_V) { laying.next(); console.add(laying.mode.says); }
            else if (k == GLFW_KEY_X) { exact = !exact; console.add(exact ? "Exact: nothing joins or turns by itself." : "Blocks join and turn by themselves."); }
            else if (k == GLFW_KEY_ESCAPE) stop(true);
            else if (k == GLFW_KEY_F1) stage.style = stage.style.next();
            else if (k == GLFW_KEY_F5) renderer.camera = renderer.camera.next();
            else if (k == GLFW_KEY_F2) say("/fly");
            else if (k == GLFW_KEY_F3) { tourLand = (tourLand + 1) % Landmark.Kind.values().length; link.send(new ToServer.Visit(Landmark.Kind.values()[tourLand].name())); }
            else if (k == GLFW_KEY_F4) { tourBiome = (tourBiome + 1) % Biome.values().length; link.send(new ToServer.Visit(Biome.of(tourBiome).name())); }
            else if (k == GLFW_KEY_B) { if (!mode.free()) { console.add(mode.says); return; } bag = !bag; console.add(bag ? "Using what is in your bag." : "Building for free."); }
            else if (k == GLFW_KEY_G || k == GLFW_KEY_Q) toss(shift ? 16 : 1);
            else if (k == GLFW_KEY_E) { openScreen(true); start.opened(); }
            else if (k == GLFW_KEY_TAB) screen.row = Math.floorMod(screen.row + (shift ? -1 : 1), Screen.ROWS);
            else if (k == GLFW_KEY_M) map.zoom();
            else if (k == GLFW_KEY_H) hover = !hover;
            else if (k == GLFW_KEY_J) bookOpen = !bookOpen;
            else if (k == GLFW_KEY_R || k == GLFW_KEY_U) { Hover.Info i = Hover.about(cw, Hover.look(cw.world, player, target())); if (i != null) { openScreen(true); screen.show(i.item(), k == GLFW_KEY_U); } }
            else if (k == GLFW_KEY_T || k == GLFW_KEY_SLASH) { console.open(k == GLFW_KEY_SLASH ? "/" : ""); typedKey = true; }
        });
    }

    /** Cuts the nearest tall trunk and steps back from it, to look at the fall from the side. */
    private void fellNearest(Player.Wish still) {
        int px = (int) Math.floor(player.body.x), pz = (int) Math.floor(player.body.z), far = Math.min(40, opt.view * 16 - 8); int[] best = null; double least = 1e9;
        for (int x = px - far; x <= px + far; x++) for (int z = pz - far; z <= pz + far; z++) for (int y = 1; y < Chunk.HEIGHT - 8; y++) {
            if (!trunk(x, y, z) || trunk(x, y - 1, z) || !cw.world.get(x, y - 1, z).solid()) continue; int tall = 1; while (trunk(x, y + tall, z)) tall++;
            double d = Math.hypot(x - px, z - pz); if (tall >= 5 && d < least) { least = d; best = new int[]{x, y, z, tall}; }
        }
        if (best == null) throw new IllegalStateException("no tall tree here");
        double back = Math.max(9, best[3] * 1.3); player.fly = true; player.body.vx = player.body.vy = player.body.vz = 0; player.body.x = best[0] + .5; player.body.y = best[1]; player.body.z = best[2] - 1.5;
        for (int i = 0; i < 10; i++) { step(.06, still); player.body.x = best[0] + .5; player.body.y = best[1]; player.body.z = best[2] - 1.5; try { Thread.sleep(20); } catch (InterruptedException e) { return; } }
        link.send(new ToServer.Break(best[0], best[1] + 1, best[2])); player.body.x = best[0] + .5 - back; player.body.y = best[1] + best[3] * .35; player.body.z = best[2] + best[3] * .5; player.yaw = 90; player.pitch = 0;
        System.out.printf("felling %d %d %d, %d tall%n", best[0], best[1], best[2], best[3]);
        double wait = glfwGetTime() + 5; while (cw.felled.isEmpty() && glfwGetTime() < wait) { step(0, still); frame(0); } if (cw.felled.isEmpty()) throw new IllegalStateException("the tree did not fall");
    }
    private boolean trunk(int x, int y, int z) { return cw.world.get(x, y, z).name().endsWith("LOG") && Shapes.grown(cw.world.shape(x, y, z)); }

    /** Loads the whole view, optionally sets off TNT ahead of the player, and writes one picture. */
    private void shoot() throws IOException {
        Player.Wish still = new Player.Wish(0, 0, false, false, false); boolean asked = false; long limit = System.nanoTime() + 60_000_000_000L;
        do {
            step(0, still);
            if (spawned && opt.visit != null && !asked) { asked = true; link.send(new ToServer.Visit(opt.visit)); }
            if (spawned && opt.at != null) { player.body.x = opt.at[0]; player.body.y = opt.at[1]; player.body.z = opt.at[2]; player.yaw = (float) opt.at[3]; player.pitch = (float) opt.at[4]; }
            frame(0);
            if (System.nanoTime() > limit) throw new IllegalStateException("the view did not load within a minute");
        } while (!spawned || opt.visit != null && place.isEmpty() || !renderer.covers(player.body.x, player.body.z, opt.view) || !cw.settled() || !renderer.settled());
        console.clear(); // what was said on joining
        map.again();
        if (opt.blast) {
            World.Hit t = target(); if (t == null) throw new IllegalStateException("nothing in reach to put TNT on");
            int x = t.x() + t.nx(), y = t.y() + t.ny(), z = t.z() + t.nz();
            link.send(new ToServer.Place(x, y, z, Block.TNT.id())); link.send(new ToServer.Ignite(x, y, z));
        }
        if (opt.fell) fellNearest(still);
        if (opt.page < 0) bag = true; else screen.row = opt.page % Screen.ROWS;
        if (opt.shape >= 0) { robotShapes = true; screen.slot = 8; screen.families[screen.row][8] = opt.shape % 9; }
        if (opt.say != null) for (String line : opt.say.split(";")) say(line.trim());
        bookOpen = opt.book;
        if (opt.screen != null) { openScreen(true); screen.show(opt.screen.equals("gear") ? screen.finest() : Items.named(opt.screen), false); }
        if (opt.hold != null) screen.hotbars[screen.row][screen.slot] = Items.named(opt.hold);
        if (opt.menu != null) { stop(true); if (opt.menu == Menu.Page.FAILED) menu.failed("no space left on device, saves/" + opt.world + "/chunks/3.-4.tmp", Menu.End.QUIT); else menu.open(opt.menu); }
        strike(0, false);
        if (opt.after > 0) {
            double last = glfwGetTime(), end = last + opt.after;
            while (last < end) { double now = glfwGetTime(), dt = Math.min(.02, now - last); step(dt, still); strike(dt, opt.swing); frame(dt); last = now; }
        }
        long t0 = System.nanoTime(); for (int i = 0; i < 60; i++) { frame(0); glFinish(); }
        System.out.printf("%s %.2f ms/frame, %d chunks drawn, at %.1f %.1f %.1f%n", stage.style.label, (System.nanoTime() - t0) / 60e6, renderer.drawn, player.body.x, player.body.y, player.body.z);
        renderer.timing = new double[3]; for (int i = 0; i < 1000; i++) frame(0); double[] took = renderer.timing; renderer.timing = null; System.out.printf("interface: processor %.3f ms, graphics %.3f ms a frame%n", took[0] / took[2], took[1] / took[2]);
        int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h);
        if (opt.shot.getParent() != null) Files.createDirectories(opt.shot.getParent());
        ImageIO.write(Renderer.capture(w[0], h[0]), "png", opt.shot.toFile());
        int error = glGetError(); if (error != 0) throw new IllegalStateException("OpenGL error " + error);
    }
}
