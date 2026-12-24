package jaffa.client;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;
import static org.lwjgl.system.MemoryUtil.NULL;
import jaffa.core.Avatar;
import jaffa.server.Worlds;
import java.io.IOException;
import java.nio.file.*;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;

/** The window with its picture and sound. It stays while worlds come and go, and shows the menu in between. */
final class Stage implements AutoCloseable {
    final long window; final Renderer renderer; final Sounds sounds = new Sounds(); final boolean hidden; final Settings settings; Style style;
    private static final Path LOOK = Path.of("config", "avatar.txt");
    private double mouseX, mouseY;

    Stage(boolean hidden, boolean loud, Style style, int[] size) {
        this.hidden = hidden; this.style = style; settings = new Settings(hidden ? null : Path.of("config", "interface.properties"));
        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) throw new IllegalStateException("cannot start the window system");
        try {
            glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3); glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
            glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE); glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
            if (hidden) glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
            window = glfwCreateWindow(size[0], size[1], "Jaffa", NULL, NULL);
            if (window == NULL) throw new IllegalStateException("cannot open a window with OpenGL 3.3");
            glfwMakeContextCurrent(window); GL.createCapabilities(); glfwSwapInterval(hidden ? 0 : 1);
            renderer = new Renderer(); if (loud) sounds.start();
            if (!hidden) try { if (Files.exists(LOOK)) renderer.avatar = Avatar.of(Files.readAllLines(LOOK)); else dress(Avatar.random(new java.util.Random())); } catch (IOException e) { System.err.println("Could not read " + LOOK + ": " + e.getMessage()); }
        } catch (RuntimeException e) { glfwTerminate(); throw e; }
    }
    @Override public void close() { sounds.close(); glfwTerminate(); }

    /** Another look, kept for all worlds. */
    void dress(Avatar a) {
        renderer.avatar = a; if (hidden) return;
        try { Files.createDirectories(LOOK.getParent()); Files.write(LOOK, a.lines()); } catch (IOException e) { System.err.println("Could not write " + LOOK + ": " + e.getMessage()); }
    }

    /** A point of the window in interface pixels. */
    float[] point(double x, double y) { int[] w = new int[1], h = new int[1]; glfwGetWindowSize(window, w, h); return w[0] <= 0 || h[0] <= 0 ? new float[]{-1, -1} : new float[]{(float) (x / w[0]) * renderer.width(), (float) (y / h[0]) * renderer.height()}; }
    /** What a key means to a menu, or null. */
    static Menu.Key key(int k, boolean shift) {
        return switch (k) { case GLFW_KEY_ESCAPE -> Menu.Key.BACK; case GLFW_KEY_ENTER, GLFW_KEY_KP_ENTER -> Menu.Key.ENTER; case GLFW_KEY_BACKSPACE -> Menu.Key.ERASE; case GLFW_KEY_DOWN -> Menu.Key.NEXT; case GLFW_KEY_UP -> Menu.Key.BEFORE; case GLFW_KEY_TAB -> shift ? Menu.Key.BEFORE : Menu.Key.NEXT; default -> null; };
    }

    /** Shows the menu until somebody chooses a world to play or make; null to quit. @param said why the last world ended, if it did not end well */
    Menu.Act choose(Worlds worlds, String said) {
        Menu.Act[] chosen = new Menu.Act[1]; boolean[] quit = new boolean[1]; Menu[] self = new Menu[1]; Player nobody = new Player();
        Menu menu = self[0] = new Menu(false, sounds::volume, () -> style.label, () -> settings.small, () -> renderer.avatar, a -> {
            sounds.here("click");
            switch (a) {
                case Menu.Act.Play p -> chosen[0] = p; case Menu.Act.Create c -> chosen[0] = c; case Menu.Act.Quit q -> quit[0] = true;
                case Menu.Act.Volume v -> sounds.volume(v.to()); case Menu.Act.Look l -> style = style.next(); case Menu.Act.Dress d -> dress(d.as()); case Menu.Act.Letters l -> { settings.small = l.small(); settings.save(); }
                case Menu.Act.Delete d -> { String how = Menu.title(d.folder()) + " is deleted."; try { worlds.delete(d.folder()); } catch (IOException e) { how = "Could not delete all of " + Menu.title(d.folder()) + ": " + why(e); } show(self[0], worlds); self[0].note(how); }
                case Menu.Act.Resume r -> { } case Menu.Act.Save s -> { } case Menu.Act.Abandon s -> { }
            }
        });
        show(menu, worlds); if (said != null) menu.note(said);
        glfwSetInputMode(window, GLFW_CURSOR, GLFW_CURSOR_NORMAL); glfwSetWindowTitle(window, "Jaffa"); glfwSetWindowFocusCallback(window, null);
        double[] cx = new double[1], cy = new double[1]; glfwGetCursorPos(window, cx, cy); mouseX = cx[0]; mouseY = cy[0];
        glfwSetCursorPosCallback(window, (w, x, y) -> { mouseX = x; mouseY = y; });
        glfwSetScrollCallback(window, (w, dx, dy) -> { if (dy != 0) menu.scroll(dy); });
        glfwSetCharCallback(window, (w, c) -> { if (c <= 126) menu.type((char) c); });
        glfwSetMouseButtonCallback(window, (w, b, action, mods) -> { if (b == GLFW_MOUSE_BUTTON_LEFT) { float[] p = point(mouseX, mouseY); menu.mouse(p[0], p[1]); if (action == GLFW_PRESS) menu.click(); else menu.release(); } });
        glfwSetKeyCallback(window, (w, k, code, action, mods) -> { if (action == GLFW_RELEASE || action == GLFW_REPEAT && k != GLFW_KEY_BACKSPACE) return; Menu.Key m = key(k, (mods & GLFW_MOD_SHIFT) != 0); if (m != null) menu.key(m); });
        double last = glfwGetTime();
        while (chosen[0] == null && !quit[0] && !glfwWindowShouldClose(window)) {
            glfwPollEvents(); double now = glfwGetTime(), dt = Math.min(.1, now - last); last = now; sounds.listen(nobody);
            float[] p = point(mouseX, mouseY); menu.mouse(p[0], p[1]); picture(dt, menu.least(), menu::draw);
        }
        return chosen[0];
    }
    private static void show(Menu menu, Worlds worlds) { try { menu.worlds(worlds.list()); } catch (IOException e) { menu.note("Could not look for worlds: " + why(e)); } }
    /** Lays an interface over the finished picture. @param need interface pixels it wants across */
    void glass(int w, int h, int need, java.util.function.Consumer<Ui> over) { renderer.paint.need = need; renderer.paint.small = settings.small; renderer.glass(w, h, over); }
    /** Draws the sky and whatever lies over it. */
    void picture(double dt, int need, java.util.function.Consumer<Ui> over) { paint(dt, need, over); glfwSwapBuffers(window); }
    private int[] paint(double dt, int need, java.util.function.Consumer<Ui> over) { int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h); if (w[0] > 0 && h[0] > 0) { renderer.empty(style, w[0], h[0], dt); renderer.present(style, w[0], h[0]); glass(w[0], h[0], need, over); } return new int[]{w[0], h[0]}; }
    /** A picture of one page of the first menu. */
    void shoot(Worlds worlds, Menu.Page page, Path file) throws IOException {
        Menu menu = new Menu(false, sounds::volume, () -> style.label, () -> settings.small, () -> renderer.avatar, a -> { }); menu.worlds(worlds.list()); menu.choose(); menu.open(page); int[] s = null; for (int i = 0; i < 3; i++) s = paint(.1, menu.least(), menu::draw);
        if (file.getParent() != null) Files.createDirectories(file.getParent()); javax.imageio.ImageIO.write(Renderer.capture(s[0], s[1]), "png", file.toFile()); int error = glGetError(); if (error != 0) throw new IllegalStateException("OpenGL error " + error);
    }

    /** What went wrong, in words for a player. */
    static String why(Throwable e) {
        while (e.getCause() != null && (e instanceof java.util.concurrent.ExecutionException || e instanceof java.util.concurrent.CompletionException || e instanceof IllegalStateException)) e = e.getCause();
        String name = e.getClass().getSimpleName().replace("Exception", "").replaceAll("(?<=[a-z])(?=[A-Z])", " ").toLowerCase(java.util.Locale.ROOT); return e.getMessage() == null ? name : name.equals("io") ? e.getMessage() : name + ", " + e.getMessage();
    }
}
