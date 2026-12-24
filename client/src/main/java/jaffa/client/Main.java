package jaffa.client;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;
import static org.lwjgl.system.MemoryUtil.NULL;
import jaffa.core.*;
import jaffa.server.GameServer;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.lwjgl.glfw.*;
import org.lwjgl.opengl.GL;

public final class Main {
    private static final Block[] MACHINES = {Block.SHAFT, Block.COG, Block.LARGE_COG, Block.GEARBOX, Block.CHAIN_DRIVE, Block.WATER_WHEEL, Block.MOTOR, Block.PRESS, Block.CRUSHING_WHEEL};
    private static final Block[] FIRST = {Block.GRASS, Block.DIRT, Block.STONE, Block.COBBLESTONE, Block.SAND, Block.PLANKS, Block.LOG, Block.LEAVES, Block.TNT};
    private static final int[] MORE = {Items.of(Block.CRAFTER), Items.of(Items.Material.COAL), Items.of(Items.Material.CRUSHED_IRON), Items.of(Items.Material.IRON_INGOT), Items.of(Items.Material.IRON_PLATE), Items.of(Block.IRON_ORE), Items.of(Block.WATER), Items.of(Block.LAVA), Items.of(Block.OBSIDIAN)};
    private static int[] ids(Block[] b) { return Arrays.stream(b).mapToInt(Items::of).toArray(); }
    private static final Path HOTBARS = Path.of("config", "hotbars.txt");
    private static final double REPEAT = .22;

    /** Command line settings. With shot set, the game draws one picture in a hidden window and exits.
     *  With smoke set, it plays the normal loop in a hidden window for that many seconds, digging and building by itself. */
    private static final class Options {
        String world = "world"; long seed = new Random().nextLong(); int view = 10; Style style = Style.PS2;
        Path shot; String visit; double[] at; boolean blast; int page; String screen, say; double after = 0, smoke = 0;
        Options(String[] args) {
            for (int i = 0; i < args.length; i++) switch (args[i]) {
                case "--world" -> world = args[++i];
                case "--seed" -> seed = Long.parseLong(args[++i]);
                case "--view" -> view = Math.max(3, Math.min(16, Integer.parseInt(args[++i])));
                case "--style" -> style = Style.valueOf(args[++i].toUpperCase(Locale.ROOT).replace("3DS", "N3DS"));
                case "--shot" -> shot = Path.of(args[++i]);
                case "--visit" -> visit = args[++i].toUpperCase(Locale.ROOT);
                case "--at" -> at = Arrays.stream(args[++i].split(",")).mapToDouble(Double::parseDouble).toArray();
                case "--blast" -> { blast = true; after = Double.parseDouble(args[++i]); }
                case "--wait" -> after = Double.parseDouble(args[++i]);
                case "--page" -> page = Integer.parseInt(args[++i]);
                case "--screen" -> screen = args[++i];
                case "--say" -> say = args[++i];
                case "--smoke" -> smoke = Double.parseDouble(args[++i]);
                default -> throw new IllegalArgumentException("unknown option " + args[i] + " (see README.md)");
            }
            if (!world.matches("[A-Za-z0-9_-]+")) throw new IllegalArgumentException("world names may use letters, digits, - and _");
        }
    }

    private final Options opt; private final GameServer server; private final Link<ToClient, ToServer> link; private final ClientWorld cw = new ClientWorld();
    private final Player player = new Player(); private Renderer renderer; private long window; private Style style;
    private final Screen screen; private final Console console = new Console(GameServer.COMMANDS); private final Minimap map = new Minimap();
    /** With bag set, placing and throwing use up what the player carries; otherwise it is free. */
    private boolean bag, screenOpen, hover = true; private int tourLand = -1, tourBiome = -1, lastHeld; private double heldAt = -9; private String place = "";
    private double nextBreak, nextPlace, mouseX, mouseY; private boolean grabbed, fresh = true, spawned;

    private Main(Options opt) throws IOException {
        this.opt = opt; style = opt.style;
        server = new GameServer(Path.of("saves", opt.world), opt.seed);
        Link.Pair pair = Link.pair(); link = pair.client(); server.connect(pair.server());
        link.send(new ToServer.Join("player", opt.view)); screen = new Screen(loadHotbars(), link::send);
    }

    public static void main(String[] args) throws IOException {
        Options o;
        try { o = new Options(args); } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) { System.err.println(e.getMessage()); System.exit(2); return; }
        Main m = new Main(o);
        try (m.server; m.cw) { m.server.start(); m.run(); } finally { glfwTerminate(); }
    }

    private int[][] loadHotbars() {
        int[][] h = {ids(FIRST), ids(MACHINES), MORE.clone(), {Items.of(Block.BELT), Items.of(Block.FUNNEL_IN), Items.of(Block.FUNNEL_OUT), Items.of(Block.CHEST), 0, 0, 0, 0, 0}};
        if (opt.shot == null && opt.smoke == 0) try {
            if (Files.exists(HOTBARS)) { List<String> lines = Files.readAllLines(HOTBARS); for (int r = 0; r < Math.min(h.length, lines.size()); r++) { String[] n = lines.get(r).split(" ", -1); for (int i = 0; i < Math.min(Screen.COLUMNS, n.length); i++) h[r][i] = Items.named(n[i]); } }
        } catch (IOException e) { System.err.println("Could not read " + HOTBARS + ": " + e.getMessage()); }
        return h;
    }
    private void saveHotbars() {
        if (opt.shot != null || opt.smoke > 0) return;
        try { Files.createDirectories(HOTBARS.getParent()); Files.write(HOTBARS, Arrays.stream(screen.hotbars).map(r -> String.join(" ", Arrays.stream(r).mapToObj(Items::name).toArray(String[]::new))).toList()); }
        catch (IOException e) { System.err.println("Could not write " + HOTBARS + ": " + e.getMessage()); }
    }

    private void run() throws IOException {
        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) throw new IllegalStateException("cannot start the window system");
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3); glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE); glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
        boolean hidden = opt.shot != null || opt.smoke > 0;
        if (hidden) glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        window = glfwCreateWindow(1280, 720, "Jaffa", NULL, NULL);
        if (window == NULL) throw new IllegalStateException("cannot open a window with OpenGL 3.3");
        glfwMakeContextCurrent(window); GL.createCapabilities(); glfwSwapInterval(hidden ? 0 : 1);
        renderer = new Renderer();
        if (opt.shot != null) { shoot(); return; }
        listen(); grab(!hidden);
        double last = glfwGetTime(), titleAt = last, start = last; int frames = 0, total = 0, robot = 0;
        while (!glfwWindowShouldClose(window)) {
            glfwPollEvents();
            double now = glfwGetTime(), dt = Math.min(.1, now - last); last = now;
            step(dt, wish()); if (grabbed && spawned && !console.open()) act(now);
            if (opt.smoke > 0) {
                total++;
                if (now - start > opt.smoke) { System.out.printf("smoke ok: %d frames, %d robot actions%n", total, robot); return; }
                if (spawned && now - start > 1 && robot < (now - start - 1) * 5) robot(robot++);
            }
            frame(dt); glfwSwapBuffers(window);
            frames++;
            if (now - titleAt >= .5) {
                glfwSetWindowTitle(window, String.format("Jaffa - %s - %s%s - %.0f fps - %.0f %.0f %.0f", Ui.nice(Items.name(held())), style.label, (player.fly ? " - flying" : "") + place, frames / (now - titleAt), player.body.x, player.body.y, player.body.z));
                titleAt = now; frames = 0;
            }
        }
    }

    private void step(double dt, Player.Wish wish) {
        if (server.failure() != null) throw new IllegalStateException("the server stopped", server.failure());
        cw.receive(link);
        if (!spawned) {
            if (cw.welcome == null) return;
            var s = cw.welcome; player.body.x = s.x(); player.body.y = s.y(); player.body.z = s.z(); player.yaw = s.yaw(); player.pitch = s.pitch(); spawned = true;
        }
        if (cw.teleport != null) {
            var t = cw.teleport; cw.teleport = null; player.body.x = t.x(); player.body.y = t.y(); player.body.z = t.z(); player.body.vx = player.body.vy = player.body.vz = 0;
            player.yaw = t.yaw(); player.pitch = t.pitch(); player.fly = true; place = " - " + t.place().toLowerCase(Locale.ROOT).replace('_', ' ');
        }
        if (cw.bagChanged) { cw.bagChanged = false; screen.bag(cw.bagItems, cw.bagCounts); }
        for (String n : cw.notes) { console.add(n); screen.note(n); }
        cw.notes.clear();
        for (var e : cw.explosions) {
            player.push(e);
            double d = Math.sqrt(Math.pow(e.x() - player.body.x, 2) + Math.pow(e.y() - player.body.y, 2) + Math.pow(e.z() - player.body.z, 2));
            renderer.shake = Math.max(renderer.shake, Math.max(0, 1 - d / 40));
            Block under = cw.world.get((int) Math.floor(e.x()), (int) Math.floor(e.y() - e.power()) - 1, (int) Math.floor(e.z()));
            renderer.burst(Block.DIRT, e.x(), e.y() + 1, e.z(), 45, 7); renderer.burst(under, e.x(), e.y() + 1, e.z(), 45, 7);
        }
        cw.explosions.clear();
        for (ToClient.Chest c : cw.chests) { if (c.open() && !screenOpen && !console.open()) openScreen(true); if (screenOpen) screen.chest(c); }
        cw.chests.clear();
        ClientWorld.Machine belt = cw.machine((int) Math.floor(player.body.x), (int) Math.floor(player.body.y - .1), (int) Math.floor(player.body.z)); double run = belt == null || belt.kind != Block.BELT ? 0 : Rules.beltSpeed(belt.speed);
        player.beltX = belt == null || belt.axis == 0 ? 0 : -run; player.beltZ = belt == null || belt.axis != 0 ? 0 : run;
        for (double left = dt; left > 0; left -= 1 / 60.0) player.update(cw.world, wish, Math.min(left, 1 / 60.0));
        link.send(new ToServer.Move(player.body.x, player.body.y, player.body.z, player.yaw, player.pitch));
        cw.schedule(player.body.x, player.body.z);
    }

    private void frame(double dt) {
        int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h);
        if (w[0] == 0 || h[0] == 0) return;
        renderer.draw(cw, player, style, opt.view, screenOpen ? null : target(), screenOpen ? new int[0] : screen.hotbars[screen.row], bag && !screenOpen ? Arrays.stream(screen.hotbars[screen.row]).map(screen::count).toArray() : null, screen.slot, w[0], h[0], dt, ui -> overlay(ui, dt)); renderer.present(style, w[0], h[0]);
    }

    private void overlay(Ui ui, double dt) {
        double now = glfwGetTime(); boolean fresh = map.update(cw, player.body.x, player.body.z, dt);
        if (screenOpen) { screen.draw(ui); return; }
        if (hover) Hover.draw(ui, Hover.about(cw, Hover.look(cw.world, player, target())));
        int x = (int) Math.floor(player.body.x), z = (int) Math.floor(player.body.z); Chunk c = cw.world.chunkAt(x, z);
        renderer.minimap(map, fresh, player.yaw, x + " " + (int) Math.floor(player.body.y) + " " + z, c == null ? "" : Ui.nice(Biome.of(c.biomes[(z & 15) << 4 | x & 15]).name()));
        if (held() != lastHeld) { lastHeld = held(); heldAt = now; }
        if (now - heldAt < 2 && held() != 0) { String s = Ui.nice(Items.name(held())) + (bag ? "" : " (free)"); ui.text(s, (ui.width() - Ui.width(s)) / 2, ui.height() - 38, 0xFFFFFFFF); }
        console.draw(ui, now);
    }

    private World.Hit target() { return cw.world.raycast(player.body.x, player.eyeY(), player.body.z, player.lookX(), player.lookY(), player.lookZ(), Rules.REACH); }

    private void act(double now) {
        boolean left = glfwGetMouseButton(window, GLFW_MOUSE_BUTTON_LEFT) == GLFW_PRESS, right = glfwGetMouseButton(window, GLFW_MOUSE_BUTTON_RIGHT) == GLFW_PRESS;
        if (!left) nextBreak = 0;
        if (!right) nextPlace = 0;
        if (left && now >= nextBreak) { nextBreak = now + REPEAT; dig(); }
        if (right && now >= nextPlace) { nextPlace = now + REPEAT; use(); }
    }
    private void dig() {
        World.Hit t = target(); if (t == null) return;
        Block b = cw.world.get(t.x(), t.y(), t.z()); if (!b.breakable()) return;
        renderer.burst(b, t.x() + .5, t.y() + .5, t.z() + .5, 10, 1.5);
        cw.set(t.x(), t.y(), t.z(), Block.AIR); link.send(new ToServer.Break(t.x(), t.y(), t.z()));
    }
    private void use() {
        World.Hit t = target(); if (t == null) return;
        boolean sneak = glfwGetKey(window, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS;
        if (cw.world.get(t.x(), t.y(), t.z()) == Block.TNT && !sneak) { link.send(new ToServer.Ignite(t.x(), t.y(), t.z())); nextPlace += .3; return; }
        if (cw.world.get(t.x(), t.y(), t.z()) == Block.MOTOR && !sneak) { link.send(new ToServer.Use(t.x(), t.y(), t.z(), 0, false)); nextPlace += .2; return; }
        if (cw.world.get(t.x(), t.y(), t.z()) == Block.CRAFTER && sneak == (held() == Items.of(Block.CRAFTER))) { link.send(new ToServer.Use(t.x(), t.y(), t.z(), held(), bag)); nextPlace += .1; return; }
        Block at = cw.world.get(t.x(), t.y(), t.z()), mine = Items.block(held()); boolean funnel = mine == Block.FUNNEL_IN || mine == Block.FUNNEL_OUT;
        // Funnels go onto chests, so only they need no sneaking there.
        if (!sneak && (at == Block.CHEST && !funnel || (at == Block.FUNNEL_IN || at == Block.FUNNEL_OUT) && !mine.machine() && mine != Block.CHEST || at == Block.BELT && mine == Block.AIR)) { link.send(new ToServer.Use(t.x(), t.y(), t.z(), held(), bag)); nextPlace += .2; return; }
        // Pointing at a plant builds in its place, not beside it.
        boolean onto = cw.world.get(t.x(), t.y(), t.z()).replaceable(); Block b = Items.block(held()); if (bag && screen.count(held()) == 0) return; if (b == Block.AIR) return;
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
            if (b == Block.BELT && on == null) axis = 2 - look; // runs the way you look
            if (axis == 1 && (b == Block.BELT || b == Block.WATER_WHEEL || b == Block.PRESS || b == Block.CRUSHING_WHEEL)) axis = 2 - look;
        }
        if (y >= Chunk.HEIGHT || !cw.world.get(x, y, z).replaceable() || b.solid() && player.body.overlaps(x, y, z) || !b.standsOn(cw.world.get(x, y - 1, z))) return;
        cw.set(x, y, z, b); if (b.machine()) cw.place(x, y, z, new ClientWorld.Machine(b, axis, 0, 0));
        link.send(new ToServer.Place(x, y, z, b.id(), (byte) axis, bag));
    }

    /** Puts the block being looked at in the hand. */
    private void pick() {
        World.Hit t = target(); if (t == null) return;
        Block b = cw.world.get(t.x(), t.y(), t.z());
        int[] bar = screen.hotbars[screen.row]; int item = Items.of(b);
        for (int i = 0; i < bar.length; i++) if (bar[i] == item) { screen.slot = i; return; }
        if (Items.valid(item)) bar[screen.slot] = item;
    }
    private int held() { return screen.hotbars[screen.row][screen.slot]; }
    private void toss(int n) { if (held() != 0) link.send(new ToServer.Throw(held(), n, bag)); }

    private void openScreen(boolean open) { screenOpen = open; if (open) screen.open(); else saveHotbars(); if (opt.shot == null && opt.smoke == 0) grab(!open); }
    /** Places the mouse in interface pixels. */
    private void pointer() { int[] w = new int[1], h = new int[1]; glfwGetWindowSize(window, w, h); if (w[0] > 0 && h[0] > 0) screen.mouse((float) (mouseX / w[0]) * renderer.width(), (float) (mouseY / h[0]) * renderer.height()); }
    /** Runs what needs the player's own eyes here; the server does the rest. */
    private void say(String text) {
        String[] w = text.split("\\s+", 2);
        switch (w[0].toLowerCase(Locale.ROOT)) {
            case "" -> { }
            case "/fly" -> { player.fly = !player.fly; console.add(player.fly ? "Flying." : "Walking."); }
            case "/recipe" -> { int item = Items.named(w.length > 1 ? w[1].trim() : ""); if (item == 0) console.add("There is no such item."); else { openScreen(true); screen.show(item, false); } }
            default -> link.send(new ToServer.Say(text));
        }
    }
    /** One random but repeatable action for the hidden play test. */
    private void robot(int n) {
        Random r = new Random(n); player.pitch = 60; player.yaw = n * 25; screen.row = n / 9 % Screen.ROWS; screen.slot = n % 9;
        if (n % 12 == 5) openScreen(true);
        if (screenOpen) {
            for (int i = 0; i < 6; i++) { screen.mouse(r.nextFloat() * renderer.width(), r.nextFloat() * renderer.height()); screen.click(r.nextInt(3), r.nextInt(4) == 0); screen.type((char) ('a' + r.nextInt(26))); if (i == 3) screen.key(Screen.Key.values()[r.nextInt(6)], r.nextBoolean()); }
            if (n % 12 == 9) openScreen(false);
            return;
        }
        if (n % 7 == 6) toss(1);
        if (n % 20 == 19) { bag = !bag; map.zoom(); say(n % 40 == 19 ? "/what" : "/give water 5"); }
        if (n % 3 == 0) dig(); else use();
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
            fresh = false; mouseX = x; mouseY = y; if (screenOpen) pointer();
        });
        glfwSetScrollCallback(window, (w, dx, dy) -> {
            if (dy == 0) return;
            if (screenOpen) { pointer(); screen.scroll(dy); } else if (!console.open()) screen.slot = Math.floorMod(screen.slot - (int) Math.signum(dy), Screen.COLUMNS);
        });
        glfwSetCharCallback(window, (w, c) -> { if (c > 126) return; if (typedKey) typedKey = false; else if (screenOpen) screen.type((char) c); else console.type((char) c); });
        glfwSetWindowFocusCallback(window, (w, focus) -> { if (!focus) grab(false); });
        glfwSetMouseButtonCallback(window, (w, b, action, mods) -> { if (screenOpen) { if (action == GLFW_PRESS) { pointer(); screen.click(b, (mods & GLFW_MOD_SHIFT) != 0); } } else if (action == GLFW_PRESS && !grabbed) { grab(true); nextBreak = nextPlace = glfwGetTime() + .3; } else if (action == GLFW_PRESS && b == GLFW_MOUSE_BUTTON_MIDDLE) pick(); });
        glfwSetKeyCallback(window, (w, k, code, action, mods) -> {
            boolean shift = (mods & GLFW_MOD_SHIFT) != 0, erase = k == GLFW_KEY_BACKSPACE && action == GLFW_REPEAT;
            if (action != GLFW_PRESS && !erase) return;
            typedKey = false;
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
            if (k >= GLFW_KEY_1 && k <= GLFW_KEY_9) screen.slot = k - GLFW_KEY_1;
            else if (k == GLFW_KEY_ESCAPE) { if (grabbed) grab(false); else glfwSetWindowShouldClose(window, true); }
            else if (k == GLFW_KEY_F1) style = style.next();
            else if (k == GLFW_KEY_F2) { player.fly = !player.fly; }
            else if (k == GLFW_KEY_F3) { tourLand = (tourLand + 1) % Landmark.Kind.values().length; link.send(new ToServer.Visit(Landmark.Kind.values()[tourLand].name())); }
            else if (k == GLFW_KEY_F4) { tourBiome = (tourBiome + 1) % Biome.values().length; link.send(new ToServer.Visit(Biome.of(tourBiome).name())); }
            else if (k == GLFW_KEY_B) { bag = !bag; console.add(bag ? "Using what is in your bag." : "Building for free."); }
            else if (k == GLFW_KEY_G || k == GLFW_KEY_Q) toss(shift ? 16 : 1);
            else if (k == GLFW_KEY_E) openScreen(true);
            else if (k == GLFW_KEY_TAB) screen.row = Math.floorMod(screen.row + (shift ? -1 : 1), Screen.ROWS);
            else if (k == GLFW_KEY_M) map.zoom();
            else if (k == GLFW_KEY_H) hover = !hover;
            else if (k == GLFW_KEY_R || k == GLFW_KEY_U) { Hover.Info i = Hover.about(cw, Hover.look(cw.world, player, target())); if (i != null) { openScreen(true); screen.show(i.item(), k == GLFW_KEY_U); } }
            else if (k == GLFW_KEY_T || k == GLFW_KEY_SLASH) { console.open(k == GLFW_KEY_SLASH ? "/" : ""); typedKey = true; }
        });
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
        } while (!spawned || opt.visit != null && place.isEmpty() || !renderer.covers(player.body.x, player.body.z, opt.view) || !cw.settled());
        if (opt.blast) {
            World.Hit t = target(); if (t == null) throw new IllegalStateException("nothing in reach to put TNT on");
            int x = t.x() + t.nx(), y = t.y() + t.ny(), z = t.z() + t.nz();
            link.send(new ToServer.Place(x, y, z, Block.TNT.id())); link.send(new ToServer.Ignite(x, y, z));
        }
        if (opt.page < 0) bag = true; else screen.row = opt.page % Screen.ROWS;
        if (opt.say != null) say(opt.say);
        if (opt.screen != null) { openScreen(true); screen.show(Items.named(opt.screen), false); }
        if (opt.after > 0) {
            double last = glfwGetTime(), end = last + opt.after;
            while (last < end) { double now = glfwGetTime(); step(now - last, still); frame(now - last); last = now; }
        }
        long t0 = System.nanoTime(); for (int i = 0; i < 60; i++) { frame(0); glFinish(); }
        System.out.printf("%s %.2f ms/frame, %d chunks drawn, at %.1f %.1f %.1f%n", style.label, (System.nanoTime() - t0) / 60e6, renderer.drawn, player.body.x, player.body.y, player.body.z);
        int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h);
        if (opt.shot.getParent() != null) Files.createDirectories(opt.shot.getParent());
        ImageIO.write(Renderer.capture(w[0], h[0]), "png", opt.shot.toFile());
        int error = glGetError(); if (error != 0) throw new IllegalStateException("OpenGL error " + error);
    }
}
