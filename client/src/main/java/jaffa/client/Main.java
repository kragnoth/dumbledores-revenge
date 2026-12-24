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
        Path shot; String visit; double[] at; boolean blast, fell, swing, drawAll; String hold; int page, shape = -1; String screen, say; Mode mode; double after = 0, smoke = 0, flight = 0; int check;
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
                case "--page" -> page = Integer.parseInt(args[++i]);
                case "--shape" -> shape = Integer.parseInt(args[++i]) - 1;
                case "--screen" -> screen = args[++i];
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
    private final Screen screen; private final Console console = new Console(java.util.stream.Stream.concat(GameServer.COMMANDS.stream(), java.util.stream.Stream.of("/volume 0..10", "/hidden (draw hidden caves, or not)")).toList()); private final Minimap map = new Minimap(); private final Sounds sounds; private final Cues cues; private final WeatherSounds weather;
    /** With bag set, placing and throwing use up what the player carries; otherwise it is free. */
    private boolean bag, builderBag, stale, screenOpen, hover = true; private Mode mode = Mode.CREATIVE; private int tourLand = -1, tourBiome = -1, lastHeld; private double heldAt = -9; private String place = "";
    private final Swing swing = new Swing(); private final Mining mining = new Mining(); private boolean wasLeft;
    private double nextBreak, nextPlace, mouseX, mouseY; private boolean grabbed, fresh = true, spawned;

    /** The menu that stops the game, or null while it runs; where to go from there; and a save that somebody waits for. */
    private Menu menu; private Menu.End end, after; private Future<Void> saving;

    private Main(Options opt, Stage stage) throws IOException {
        this.opt = opt; this.stage = stage; renderer = stage.renderer; window = stage.window; sounds = stage.sounds; cues = new Cues(sounds); weather = new WeatherSounds(sounds);
        server = new GameServer(opt.flight > 0 || opt.check > 0 ? Files.createTempDirectory("jaffa-flight") : SAVES.resolve(opt.world), opt.seed);
        Link.Pair pair = Link.pair(); link = pair.client(); server.connect(pair.server());
        link.send(new ToServer.Join("player", opt.view)); if (opt.mode != null) link.send(new ToServer.Say("/" + opt.mode.name().toLowerCase(Locale.ROOT))); screen = new Screen(loadHotbars(), link::send); for (int r = 0; r < Screen.ROWS; r++) System.arraycopy(savedFamilies[r], 0, screen.families[r], 0, Screen.COLUMNS);
    }

    public static void main(String[] args) throws IOException {
        Options o;
        try { o = new Options(args); } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) { System.err.println(e.getMessage()); System.exit(2); return; }
        boolean hidden = o.shot != null || o.smoke > 0 || o.flight > 0 || o.check > 0, go = o.straight; String said = null; Worlds worlds = new Worlds(SAVES);
        try (Stage stage = new Stage(hidden, !hidden, o.style)) {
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
        if (!stage.hidden) stage.picture(0, ui -> loading(ui));
        try { Main m = new Main(o, stage); try (m.server; m.cw) { m.server.start(); return m.run(); } } finally { stage.renderer.forget(); }
    }
    private static void loading(Ui ui) { String s = "MAKING THE LAND..."; ui.text(s, (ui.width() - Ui.width(s)) / 2, ui.height() / 2 - 4, 0xFFF0C050); }

    private final int[][] savedFamilies = new int[Screen.ROWS][Screen.COLUMNS];
    private static final int CHISEL = Items.of(Items.Material.CHISEL);
    private int[][] loadHotbars() {
        int[][] h = {ids(FIRST), ids(MACHINES), MORE.clone(), {Items.of(Block.BELT), Items.of(Block.FUNNEL_IN), Items.of(Block.FUNNEL_OUT), Items.of(Block.CHEST), Items.of(Items.Material.IRON_PICKAXE), Items.of(Items.Material.IRON_AXE), Items.of(Items.Material.IRON_SHOVEL), Items.of(Block.GRAVEL), CHISEL}};
        if (opt.shot == null && opt.smoke == 0) try {
            if (Files.exists(HOTBARS)) { List<String> lines = Files.readAllLines(HOTBARS); for (int r = 0; r < Math.min(h.length, lines.size()); r++) { String[] n = lines.get(r).split(" ", -1); for (int i = 0; i < Math.min(Screen.COLUMNS, n.length); i++) { String[] p = n[i].split(":"); h[r][i] = Items.named(p[0]); if (p.length > 1 && p[1].matches("[0-8]")) savedFamilies[r][i] = p[1].charAt(0) - '0'; } } }
        } catch (IOException e) { System.err.println("Could not read " + HOTBARS + ": " + e.getMessage()); }
        return h;
    }
    private void saveHotbars() {
        if (opt.shot != null || opt.smoke > 0) return;
        try { Files.createDirectories(HOTBARS.getParent()); Files.write(HOTBARS, java.util.stream.IntStream.range(0, Screen.ROWS).mapToObj(r -> String.join(" ", java.util.stream.IntStream.range(0, Screen.COLUMNS).mapToObj(i -> Items.name(screen.hotbars[r][i]) + (screen.families[r][i] == 0 ? "" : ":" + screen.families[r][i])).toArray(String[]::new))).toList()); }
        catch (IOException e) { System.err.println("Could not write " + HOTBARS + ": " + e.getMessage()); }
    }

    private Menu.End run() throws IOException {
        boolean hidden = stage.hidden; renderer.sight.on = !opt.drawAll; if (opt.shot != null) { shoot(); return Menu.End.QUIT; }
        if (opt.flight > 0) { flight(); return Menu.End.QUIT; } if (opt.check > 0) { checkHidden(); return Menu.End.QUIT; }
        stale = true; // the click that chose the world is no blow
        listen(); grab(!hidden); screen.clicked = cues::clicked; player.pads = (x, y, z) -> { ClientWorld.Machine m = cw.machine(x, y, z); return m == null || m.kind != Block.SPRING_PAD ? 0 : m.item; };
        double last = glfwGetTime(), titleAt = last, start = last; int frames = 0, total = 0, robot = 0;
        while (true) {
            glfwPollEvents();
            if (glfwWindowShouldClose(window)) { if (hidden) return Menu.End.QUIT; glfwSetWindowShouldClose(window, false); if (saving == null) { stop(true); menu.open(Menu.Page.SAVING); save(Menu.End.QUIT); } }
            if (saving != null && saving.isDone()) saved(); if (end != null) return end;
            double now = glfwGetTime(), dt = Math.min(.1, now - last); last = now; boolean still = menu != null && spawned; server.hold(still);
            if (server.failure() != null) throw new IllegalStateException("the server stopped", server.failure());
            if (still) dt = 0; else step(dt, wish()); sounds.listen(player); if (still) { } else if (grabbed && spawned && !console.open()) act(now, dt); else if (spawned) strike(dt, false);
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
        if (cw.teleport != null) {
            var t = cw.teleport; cw.teleport = null; player.body.x = t.x(); player.body.y = t.y(); player.body.z = t.z(); player.body.vx = player.body.vy = player.body.vz = 0;
            player.yaw = t.yaw(); player.pitch = t.pitch(); player.fly = mode.flies(); place = " - " + t.place().toLowerCase(Locale.ROOT).replace('_', ' ');
        }
        if (cw.bagChanged) { cw.bagChanged = false; cues.bag(cw); screen.bag(cw.bagItems, cw.bagCounts); }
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
        for (double left = dt; left > 0; left -= 1 / 60.0) player.update(cw.world, wish, Math.min(left, 1 / 60.0));
        if (player.sprung != null) { Springs.Flight f = player.sprung; player.sprung = null; ClientWorld.Machine m = cw.machine(f.x, f.y, f.z); if (m != null) m.work = 1e-4f; cues.worked(cw, new ToClient.Work(f.x, f.y, f.z)); }
        cues.moved(cw.world, player, dt); cues.around(cw, player, dt); weather.update(cw.world, cw.sky, player, dt);
        link.send(new ToServer.Move(player.body.x, player.body.y, player.body.z, player.yaw, player.pitch));
        renderer.log.mark(FrameLog.Part.PLAY); cw.schedule(player.body.x, player.body.z); renderer.log.mark(FrameLog.Part.ORDER);
    }

    /** Another mode begins: whatever was going on ends, and a button that is down counts for nothing until it is let go. */
    private void enter(Mode to) {
        if (to == Mode.SURVIVAL) { builderBag = bag; bag = true; } else if (mode == Mode.SURVIVAL) bag = builderBag;
        mode = to; player.letGo(); player.ghost = to == Mode.SPECTATOR; player.fly = to == Mode.SPECTATOR || player.fly && to.flies();
        stale = true; swing.calm(); mining.forget(); laying.release(); undo.clear(); filled.clear(); sweep = null; if (screenOpen && opt.shot == null) openScreen(false);
    }
    /** What is in the hand and really there: in survival a hotbar may still show things that are used up. */
    private int owned() { return mode == Mode.SURVIVAL && screen.count(held()) == 0 ? 0 : held(); }

    private void frame(double dt) {
        int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h);
        if (w[0] == 0 || h[0] == 0) return;
        preview(); arcs();
        renderer.draw(cw, player, stage.style, opt.view, screenOpen || menu != null ? null : target(), screenOpen || menu != null || !mode.touches() ? new int[0] : screen.hotbars[screen.row], screen.shapes(), bag && !screenOpen && menu == null ? Arrays.stream(screen.hotbars[screen.row]).map(screen::count).toArray() : null, screen.slot, w[0], h[0], dt, ui -> overlay(ui, dt)); cw.music.play(cw, player, renderer.clock(), sounds); renderer.present(stage.style, w[0], h[0]);
    }

    /** Stops the game behind a menu, or lets it go on. */
    private void stop(boolean on) {
        if (on == (menu != null)) return; if (on && screenOpen) openScreen(false); if (on) console.input = null;
        menu = on ? new Menu(true, sounds::volume, () -> stage.style.label, this::chosen) : null; stale = true; grab(!on);
    }
    private void chosen(Menu.Act a) {
        cues.clicked();
        switch (a) {
            case Menu.Act.Resume r -> stop(false); case Menu.Act.Save s -> save(s.end()); case Menu.Act.Abandon s -> { server.abandon(); end = s.end(); }
            case Menu.Act.Volume v -> sounds.volume(v.to()); case Menu.Act.Look l -> stage.style = stage.style.next();
            case Menu.Act.Play p -> { } case Menu.Act.Create c -> { } case Menu.Act.Delete d -> { } case Menu.Act.Quit q -> { }
        }
    }
    private void save(Menu.End then) { saveHotbars(); after = then; saving = server.saveNow(); }
    private void saved() {
        Future<Void> f = saving; saving = null;
        try { f.get(); if (after != null) end = after; else { menu.open(Menu.Page.PAUSE); menu.note("Saved."); } }
        catch (ExecutionException e) { menu.failed(Stage.why(e), after); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private void overlay(Ui ui, double dt) {
        if (!spawned) loading(ui); if (menu != null) { menu.draw(ui); return; } if (!spawned) return;
        double now = glfwGetTime(); boolean fresh = map.update(cw, player.body.x, player.body.z, dt);
        if (screenOpen) { screen.draw(ui); return; }
        if (hover) Hover.draw(ui, Hover.about(cw, Hover.look(cw.world, player, target())));
        int x = (int) Math.floor(player.body.x), z = (int) Math.floor(player.body.z); Chunk c = cw.world.chunkAt(x, z);
        renderer.minimap(map, fresh, player.yaw, x + " " + (int) Math.floor(player.body.y) + " " + z, c == null ? "" : Ui.nice(Biome.of(c.biomes[(z & 15) << 4 | x & 15]).name()));
        if (held() != lastHeld) { lastHeld = held(); heldAt = now; link.send(new ToServer.Hold(lastHeld)); }
        if (now - heldAt < 2 && held() != 0) { String s = Ui.nice(Items.name(held())) + (family() == Placing.Family.BLOCK || !Items.block(held()).shapeable() ? "" : " " + Ui.nice(family().name())) + (bag ? "" : " (free)") + (laying.mode == Laying.Mode.AUTO ? "" : ", " + laying.mode.name().toLowerCase(Locale.ROOT)); ui.text(s, (ui.width() - Ui.width(s)) / 2, ui.height() - 38, 0xFFFFFFFF); }
        // Survival is the usual thing and needs no sign.
        if (mode != Mode.SURVIVAL) { String s = Ui.nice(mode.name()); ui.text(s, mode.touches() ? ui.width() / 2 - 106 - Ui.width(s) : (ui.width() - Ui.width(s)) / 2, ui.height() - 16, 0xFFFFC24A); }
        if (shaping()) chooser(ui);
        console.draw(ui, now);
    }

    private World.Hit target() { return !mode.touches() ? null : cw.world.raycast(player.body.x, player.eyeY(), player.body.z, player.lookX(), player.lookY(), player.lookZ(), Rules.REACH); }

    private void act(double now, double dt) {
        boolean left = glfwGetMouseButton(window, GLFW_MOUSE_BUTTON_LEFT) == GLFW_PRESS, right = glfwGetMouseButton(window, GLFW_MOUSE_BUTTON_RIGHT) == GLFW_PRESS;
        if (stale) { stale = left || right; left = right = false; }
        if (!left) nextBreak = 0;
        if (left && !wasLeft && held() != CHISEL && !shaping()) swing.press(); wasLeft = left;
        if (!right) { nextPlace = 0; laying.release(); }
        if (!left && !right) { filled.clear(); sweep = null; }
        if (held() == CHISEL) {
            World.Hit t = target(); boolean first = left ? nextBreak == 0 : nextPlace == 0;
            // It still opens chests and turns motors, but never digs.
            strike(dt, false);
            if (left || t == null || sweep != null || cw.world.get(t.x(), t.y(), t.z()).shapeable()) { if ((left || right) && now >= Math.max(nextBreak, nextPlace)) { nextBreak = nextPlace = now + REPEAT; swing.tap(Swing.Kind.CHISEL); carve(left, first); } return; }
        }
        if (shaping()) left = false; // choosing a shape must not dig
        strike(dt, left);
        if (right && now >= nextPlace) { nextPlace = now + REPEAT; use(); }
    }
    /** Moves the arm on. At a block it keeps the beat of digging, and quicker when building for free; in the open air each tool has its own weight. */
    private void strike(double dt, boolean held) {
        if (!mode.touches()) { renderer.swing = null; renderer.cracks = 0; return; }
        World.Hit t = target(); boolean at = t != null && cw.world.get(t.x(), t.y(), t.z()).breakable();
        boolean contact = swing.update(dt, held, Swing.Kind.of(owned()), !at ? 0 : bag ? Digging.SWING : REPEAT); cues.swung(swing, contact, t != null, player); if (contact && t != null) blow(t);
        renderer.swing = screenOpen ? null : swing; renderer.inHand = owned(); double now = glfwGetTime();
        renderer.cracks = t == null ? 0 : mining.cracks(t.x(), t.y(), t.z(), cw.world.get(t.x(), t.y(), t.z()), now); if (t != null) { renderer.crackX = t.x(); renderer.crackY = t.y(); renderer.crackZ = t.z(); }
    }
    /** The moment a tool lands: chips, a crack or the break, all at once. */
    private void blow(World.Hit t) {
        Block b = cw.world.get(t.x(), t.y(), t.z()); if (b == Block.AIR) return;
        if (!mining.blow(t.x(), t.y(), t.z(), b, owned(), !bag, glfwGetTime())) { if (mining.began()) link.send(new ToServer.Dig(t.x(), t.y(), t.z())); renderer.chips(b, t, 6); cues.struck(b, t.x(), t.y(), t.z()); return; }
        if (bag) swing.rest(Digging.pause(mining.blows() * Digging.SWING));
        renderer.chips(b, t, 6); renderer.burst(b, t.x() + .5, t.y() + .5, t.z() + .5, bag ? 22 : 10, 1.5); cues.broke(b, t.x(), t.y(), t.z());
        cw.set(t.x(), t.y(), t.z(), Block.AIR); link.send(new ToServer.Break(t.x(), t.y(), t.z(), owned()));
    }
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
    private void use() {
        if (!mode.touches()) return;
        World.Hit t = target(); boolean sneak = glfwGetKey(window, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS; Block over = t == null ? Block.AIR : cw.world.get(t.x(), t.y(), t.z());
        if ((sneak || over != Block.CHEST && !Laying.opens(over, Block.AIR)) && bucket(t)) return;
        if (t == null) return;
        if (!sneak && Laying.opens(over, Items.block(held()))) { if (!laying.touches()) return; link.send(new ToServer.Use(t.x(), t.y(), t.z(), held(), bag)); nextPlace = Double.MAX_VALUE; return; }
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
            if (Farming.act(cw.world, t.x(), t.y() - down, t.z(), held()) == Farming.Act.NONE) return;
            if (Items.tool(held()) == Items.Tool.HOE) swing.tap(Swing.Kind.HOE); else renderer.poke = 0;
            link.send(new ToServer.Use(t.x(), t.y() - down, t.z(), held(), bag)); return;
        }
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
        int[] bar = screen.hotbars[screen.row]; Farming.Plant grown = b == Block.CROP ? Farming.plant(cw.world.note(t.x(), t.y(), t.z())) : null; int item = grown != null ? grown.item() : b.crop() ? Farming.seed(b) : b.farmland() ? Items.of(Block.FARMLAND) : Items.of(b);
        for (int i = 0; i < bar.length; i++) if (bar[i] == item) { screen.slot = i; break; }
        if (!Items.valid(item)) return;
        bar[screen.slot] = item; screen.families[screen.row][screen.slot] = Placing.family(cw.world.shape(t.x(), t.y(), t.z())).ordinal(); heldAt = glfwGetTime();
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
        send(x, y, z, b, before, after, held()); undo.push(new int[]{x, y, z, b.ordinal(), Shapes.ground(before) ? before & ~Shapes.NATURAL : before, after, (int) glfwGetTime()}); if (undo.size() > Rules.TAKE_BACK_COUNT) undo.removeLast();
        return true;
    }
    private void send(int x, int y, int z, Block b, int before, int after, int tool) {
        renderer.burst(b, x + .5, y + .5, z + .5, 4, .6); cues.chiselled(b, x, y, z); cw.set(x, y, z, b, after); link.send(new ToServer.Carve(x, y, z, before, after, tool, bag));
    }
    private static boolean recent(int[] change) { return glfwGetTime() - change[6] < Rules.TAKE_BACK_SECONDS - 1; }
    private void undo() {
        if (undo.isEmpty()) return;
        int[] u = undo.pop(); Block b = Block.of(u[3]); if (cw.world.get(u[0], u[1], u[2]) != b || cw.world.shape(u[0], u[1], u[2]) != u[5]) { console.add("That block has changed since."); return; }
        int tool = !bag || screen.count(CHISEL) > 0 ? CHISEL : 0;
        int more = Shapes.volume(u[4]) - Shapes.volume(u[5]); if (tool == 0 || more > 0 && !affords(b, more) && !(recent(u) && affords(Items.crumbs(b), more))) { undo.push(u); console.add("That takes a chisel and the pieces again."); return; }
        send(u[0], u[1], u[2], b, u[5], u[4], tool);
    }
    /** Digit or wheel while C is down. */
    private void shape(int digit, int turn) {
        World.Hit t = target();
        if (held() != CHISEL) { if (Items.block(held()).shapeable()) { screen.families[screen.row][screen.slot] = digit >= 0 ? digit : Math.floorMod(family().ordinal() + turn, 9); heldAt = glfwGetTime(); } return; }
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
        World.Hit t = screenOpen ? null : target(); cw.music.aimed = hole(t); if (t == null || !spawned) return;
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
        float w = 9 * 20 + 4, x = (ui.width() - w) / 2, y = ui.height() - 72; ui.panel(x, y, w, 31);
        for (int i = 0; i < 9; i++) { boolean on = now.ordinal() == i; ui.fill(x + 3 + i * 20, y + 2, 18, 18, on ? 0xFF8A5A24 : 0xFF2B2622); ui.icon(item, Placing.Family.of(i).shape(), x + 12 + i * 20, y + 11, 14, 1); ui.text("" + (i + 1), x + 4 + i * 20, y + 3, on ? 0xFFFFFFFF : 0xFFB5A98F); }
        String s = Ui.nice(now.name()) + (exact ? ", exact" : ""); ui.text(s, (ui.width() - Ui.width(s)) / 2, y + 22, 0xFFE9E2D2); ui.layer();
    }
    private int held() { return screen.hotbars[screen.row][screen.slot]; }
    private void toss(int n) { if (held() != 0 && mode.touches()) link.send(new ToServer.Throw(held(), n, bag)); }

    private void openScreen(boolean open) { screenOpen = open; if (open) screen.open(); else { saveHotbars(); cues.closed(); } if (opt.shot == null && opt.smoke == 0) grab(!open); }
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
            if (grabbed && !console.open() && !fresh) { player.yaw = (float) ((player.yaw + (x - mouseX) * .12) % 360); player.pitch = (float) Math.max(-89.9, Math.min(89.9, player.pitch + (y - mouseY) * .12)); }
            fresh = false; mouseX = x; mouseY = y; if (screenOpen || menu != null) pointer();
        });
        glfwSetScrollCallback(window, (w, dx, dy) -> {
            if (dy == 0 || menu != null) return;
            if (screenOpen) { pointer(); screen.scroll(dy); } else if (shaping()) shape(-1, dy > 0 ? -1 : 1); else if (!console.open()) screen.slot = Math.floorMod(screen.slot - (int) Math.signum(dy), Screen.COLUMNS);
        });
        glfwSetCharCallback(window, (w, c) -> { if (c > 126 || menu != null) return; if (typedKey) typedKey = false; else if (screenOpen) screen.type((char) c); else console.type((char) c); });
        glfwSetWindowFocusCallback(window, (w, focus) -> { if (focus) return; if (grabbed && spawned && !console.open() && !stage.hidden) stop(true); else grab(false); });
        glfwSetMouseButtonCallback(window, (w, b, action, mods) -> { if (menu != null) { if (action == GLFW_PRESS && b == GLFW_MOUSE_BUTTON_LEFT) { pointer(); menu.click(); } } else if (screenOpen) { if (action == GLFW_PRESS) { pointer(); screen.click(b, (mods & GLFW_MOD_SHIFT) != 0); } } else if (action == GLFW_PRESS && !grabbed) { grab(true); nextBreak = nextPlace = glfwGetTime() + .3; } else if (action == GLFW_PRESS && b == GLFW_MOUSE_BUTTON_MIDDLE) pick(); });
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
                boolean was = screen.typing(); pointer();
                if (was && k == GLFW_KEY_ESCAPE) screen.key(Screen.Key.CLOSE, shift);
                else if (was && s != Screen.Key.BACK && s != Screen.Key.ENTER) return; // a letter for the search box
                else if (!was && k >= GLFW_KEY_1 && k <= GLFW_KEY_9) screen.number(k - GLFW_KEY_1);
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
            else if (k == GLFW_KEY_F2) say("/fly");
            else if (k == GLFW_KEY_F3) { tourLand = (tourLand + 1) % Landmark.Kind.values().length; link.send(new ToServer.Visit(Landmark.Kind.values()[tourLand].name())); }
            else if (k == GLFW_KEY_F4) { tourBiome = (tourBiome + 1) % Biome.values().length; link.send(new ToServer.Visit(Biome.of(tourBiome).name())); }
            else if (k == GLFW_KEY_B) { if (!mode.free()) { console.add(mode.says); return; } bag = !bag; console.add(bag ? "Using what is in your bag." : "Building for free."); }
            else if (k == GLFW_KEY_G || k == GLFW_KEY_Q) toss(shift ? 16 : 1);
            else if (k == GLFW_KEY_E) openScreen(true);
            else if (k == GLFW_KEY_TAB) screen.row = Math.floorMod(screen.row + (shift ? -1 : 1), Screen.ROWS);
            else if (k == GLFW_KEY_M) map.zoom();
            else if (k == GLFW_KEY_H) hover = !hover;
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

    /** Flies the same way over new land every time, in a world of its own, and tells how steady the frames were. */
    private void flight() {
        Player.Wish still = new Player.Wish(0, 0, false, false, false); player.fly = true; hover = false;
        do { step(0, still); pilot(0); frame(0); } while (!spawned || !renderer.covers(player.body.x, player.body.z, opt.view) || !cw.settled() || !renderer.settled());
        cw.meshed = renderer.log.meshing::add; renderer.log.start(); double start = glfwGetTime(), last = start;
        while (last - start < opt.flight) {
            double now = glfwGetTime(), dt = Math.min(.1, now - last); last = now;
            renderer.log.begin(); step(dt, still); pilot(now - start); frame(dt); glFinish(); glfwSwapBuffers(window); renderer.log.mark(FrameLog.Part.CARD); renderer.log.end();
        }
        System.out.printf("flight of %.0f s, view %d, %s%n%s", opt.flight, opt.view, stage.style.label, renderer.log.report(8));
    }
    /** Where the test flight is after some seconds: twenty blocks a second, in wide bends, high enough for hills. */
    private void pilot(double t) {
        double turn = .7 * Math.sin(t / 17); player.body.x = 20 * t + 90 * Math.sin(t / 23); player.body.z = -60 - 14 * t - 120 * Math.sin(t / 31); player.body.y = 88 + 8 * Math.sin(t / 9);
        player.body.vx = player.body.vy = player.body.vz = 0; player.yaw = (float) (55 + Math.toDegrees(turn)); player.pitch = (float) (14 + 10 * Math.sin(t / 7));
    }

    /**
     * Goes to many places, digs shafts, tunnels and rooms there or blasts craters, and looks from everywhere: on the ground, high up, down the holes, in caves.
     * Every view is drawn with and without leaving out what is hidden. Both pictures must be the same to the last pixel.
     * No eye is closer than 1/50 to the edge of a block: from there faces are seen edge-on, and single specks of what lies behind shine through between them when all is drawn.
     */
    private void checkHidden() throws IOException {
        Random r = new Random(opt.check); player.fly = true; player.bob = false; int views = 0, wrong = 0; long drawn = 0, all = 0; int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h);
        do rest(0); while (!spawned);
        for (int p = 0; p < opt.check; p++) {
            stage.style = Style.values()[p % Style.values().length]; int x = r.nextInt(6000) - 3000, z = r.nextInt(6000) - 3000; look(x + .5, 100, z + .5, 0, 0); rest(0); int g = top(x, z); List<double[]> eyes = new ArrayList<>(); double way = r.nextDouble() * 2 * Math.PI, wait = .5; String what;
            switch (p % 5) {
                case 0 -> { what = "a shaft"; for (int y = g; y > 5; y--) { eyes.add(new double[]{x + .5, y + .6, z + .5}); hit(x, y, z); if (y % 9 == 0) for (int i = 1; i < 4; i++) hit(x + i, y, z); } }
                case 1 -> { what = "a tunnel"; for (int i = 0; i < 44; i++) { int tx = x + (int) Math.round(Math.cos(way) * i), tz = z + (int) Math.round(Math.sin(way) * i), y = g - i; if (y < 4) break; eyes.add(new double[]{tx + .5, y + 1.6, tz + .5}); hit(tx, y + 1, tz); hit(tx, y, tz); hit(tx + 1, y + 1, tz); hit(tx, y + 1, tz + 1); } }
                case 2 -> { what = "craters"; wait = Rules.FUSE_TICKS / 20.0 + 5; for (int i = 0; i < 6; i++) { int tx = x + r.nextInt(30) - 15, tz = z + r.nextInt(30) - 15, y = top(tx, tz) + 1; link.send(new ToServer.Move(tx + 2, y + 2, tz, 0, 0)); link.send(new ToServer.Place(tx, y, tz, Block.TNT.id())); link.send(new ToServer.Ignite(tx, y, tz)); eyes.add(new double[]{tx + .5, y - 1.5, tz + .5}); } }
                case 3 -> { what = "a room"; for (int dy = -3; dy < 3; dy++) for (int dz = -4; dz <= 4; dz++) for (int dx = -4; dx <= 4; dx++) hit(x + dx, g - 12 + dy, z + dz); for (int y = g; y > g - 10; y--) hit(x + 2, y, z); for (int i = 0; i < 8; i++) eyes.add(new double[]{x + r.nextDouble() * 7 - 3, g - 14 + r.nextDouble() * 4, z + r.nextDouble() * 7 - 3}); eyes.add(new double[]{x + 2.5, g - 4, z + .5}); }
                default -> what = "nothing dug";
            }
            player.body.y = g + 30; rest(wait); renderer.shake = 0; Collections.shuffle(eyes, r); while (eyes.size() > 12) eyes.remove(12); int cave = 0;
            eyes.add(new double[]{x + .5, g + 2.6, z + .5, 88}); eyes.add(new double[]{x + 1.5, g + 9, z + .5, 70}); eyes.add(new double[]{x + .5, g + 60, z + .5, 85});
            for (int i = 0; i < 6; i++) { int ex = x + r.nextInt(80) - 40, ez = z + r.nextInt(80) - 40; eyes.add(new double[]{ex + .5, top(ex, ez) + 2.62, ez + .5}); eyes.add(new double[]{ex + r.nextDouble(), g + 8 + r.nextDouble() * 80, ez + r.nextDouble(), 5 + r.nextInt(80)}); }
            for (int i = 0; i < 4000 && cave < 8; i++) { int ex = x + r.nextInt(80) - 40, ez = z + r.nextInt(80) - 40, ey = 4 + r.nextInt(Math.max(1, g - 8)); if (cw.world.get(ex, ey, ez) == Block.AIR) { eyes.add(new double[]{ex + r.nextDouble(), ey + r.nextDouble(), ez + r.nextDouble()}); cave++; } }
            for (double[] e : eyes) {
                for (int i = 0; i < 3; i++) e[i] = Math.floor(e[i]) + Math.max(.02, Math.min(.98, e[i] - Math.floor(e[i])));
                look(e[0], e[1] - Rules.EYE, e[2], r.nextInt(360), e.length > 3 ? (float) e[3] : r.nextInt(121) - 60); int[][] seen = new int[2][];
                for (int k = 0; k < 2; k++) { renderer.sight.on = k == 0; picture(w[0], h[0]); if (k == 0) { drawn += renderer.log.faces; all += renderer.log.facesAll; } java.awt.image.BufferedImage image = Renderer.capture(w[0], h[0]); seen[k] = image.getRGB(0, 0, w[0], h[0], null, 0, w[0]); }
                int other = 0, one = 0; for (int i = 0; i < seen[0].length; i++) if (seen[0][i] != seen[1][i]) { other++; one = i; } views++;
                if (other > 0) { wrong++; System.out.printf(Locale.ROOT, "NOT THE SAME: %d pixels, place %d (%s), --seed 42 --at %.3f,%.3f,%.3f,%.0f,%.0f %s; one at %d,%d is %06X, should be %06X, left of it %06X, above %06X%n", other, p, what, player.body.x, player.body.y, player.body.z, player.yaw, player.pitch, stage.style, one % w[0], one / w[0], seen[0][one] & 0xFFFFFF, seen[1][one] & 0xFFFFFF, seen[1][Math.max(0, one - 12)] & 0xFFFFFF, seen[1][Math.max(0, one - 12 * w[0])] & 0xFFFFFF); }
            }
            renderer.sight.on = true;
        }
        System.out.printf(Locale.ROOT, "%d places, %d views, %d not the same with and without hidden land; %.0f%% of the faces left out%n", opt.check, views, wrong, 100 - 100.0 * drawn / all); if (wrong > 0) throw new IllegalStateException("something that can be seen is left out");
    }
    private void look(double x, double y, double z, float yaw, float pitch) { player.body.x = x; player.body.y = y; player.body.z = z; player.yaw = yaw; player.pitch = pitch; }
    private int top(int x, int z) { int y = Chunk.HEIGHT - 1; while (y > 0 && (!cw.world.get(x, y, z).opaque() || cw.world.get(x, y, z).leafy())) y--; return y; }
    /** Digs a block away from close by. */
    private void hit(int x, int y, int z) { link.send(new ToServer.Move(x + .5, y + 1, z + .5, 0, 0)); link.send(new ToServer.Break(x, y, z)); }
    private void picture(int w, int h) { renderer.draw(cw, player, stage.style, opt.view, null, new int[0], new int[0], new int[0], 0, w, h, 0, ui -> { }); renderer.present(stage.style, w, h); }
    /** Lets the world run for some seconds, and then until all land around is there and drawn. */
    private void rest(double seconds) {
        long end = System.nanoTime() + (long) (seconds * 1e9); int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h);
        do { step(0, new Player.Wish(0, 0, false, false, false)); picture(w[0], h[0]); } while (System.nanoTime() < end || !renderer.covers(player.body.x, player.body.z, opt.view) || !cw.settled() || !renderer.settled());
    }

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
        if (opt.blast) {
            World.Hit t = target(); if (t == null) throw new IllegalStateException("nothing in reach to put TNT on");
            int x = t.x() + t.nx(), y = t.y() + t.ny(), z = t.z() + t.nz();
            link.send(new ToServer.Place(x, y, z, Block.TNT.id())); link.send(new ToServer.Ignite(x, y, z));
        }
        if (opt.fell) fellNearest(still);
        if (opt.page < 0) bag = true; else screen.row = opt.page % Screen.ROWS;
        if (opt.shape >= 0) { robotShapes = true; screen.slot = 8; screen.families[screen.row][8] = opt.shape % 9; }
        if (opt.say != null) for (String line : opt.say.split(";")) say(line.trim());
        if (opt.screen != null) { openScreen(true); screen.show(Items.named(opt.screen), false); }
        if (opt.hold != null) screen.hotbars[screen.row][screen.slot] = Items.named(opt.hold);
        strike(0, false);
        if (opt.after > 0) {
            double last = glfwGetTime(), end = last + opt.after;
            while (last < end) { double now = glfwGetTime(), dt = Math.min(.02, now - last); step(dt, still); strike(dt, opt.swing); frame(dt); last = now; }
        }
        long t0 = System.nanoTime(); for (int i = 0; i < 60; i++) { frame(0); glFinish(); }
        System.out.printf("%s %.2f ms/frame, %d chunks drawn, at %.1f %.1f %.1f%n", stage.style.label, (System.nanoTime() - t0) / 60e6, renderer.drawn, player.body.x, player.body.y, player.body.z);
        int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h);
        if (opt.shot.getParent() != null) Files.createDirectories(opt.shot.getParent());
        ImageIO.write(Renderer.capture(w[0], h[0]), "png", opt.shot.toFile());
        int error = glGetError(); if (error != 0) throw new IllegalStateException("OpenGL error " + error);
    }
}
