package jaffa.client;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33.*;
import jaffa.core.*;
import java.util.*;
import java.util.function.DoubleConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Long tests of the drawing that need a window: a flight that is timed, and a comparison of pictures. */
final class Trial {
    private final ClientWorld cw; private final Player player; private final Stage stage; private final Renderer renderer; private final Link<ToClient, ToServer> link; private final int view; private final DoubleConsumer step, frame;
    /** @param step lets the world run this long; @param frame draws as in the game */
    Trial(ClientWorld cw, Player player, Stage stage, Link<ToClient, ToServer> link, int view, DoubleConsumer step, DoubleConsumer frame) { this.cw = cw; this.player = player; this.stage = stage; renderer = stage.renderer; this.link = link; this.view = view; this.step = step; this.frame = frame; }

    /** Flies the same way over new land every time, in a world of its own, and tells how steady the frames were. */
    void flight(double seconds) {
        player.fly = true;
        do { step.accept(0); pilot(0); frame.accept(0); } while (cw.welcome == null || !renderer.covers(player.body.x, player.body.z, view) || !cw.settled() || !renderer.settled());
        cw.meshed = renderer.log.meshing::add; renderer.log.start(); double start = glfwGetTime(), last = start;
        while (last - start < seconds) {
            double now = glfwGetTime(), dt = Math.min(.1, now - last); last = now;
            renderer.log.begin(); step.accept(dt); pilot(now - start); frame.accept(dt); glFinish(); glfwSwapBuffers(stage.window); renderer.log.mark(FrameLog.Part.CARD); renderer.log.end();
        }
        System.out.printf("flight of %.0f s, view %d, %s%n%s", seconds, view, stage.style.label, renderer.log.report(8));
    }
    /** Where the test flight is after some seconds: twenty blocks a second, in wide bends, high enough for hills. */
    private void pilot(double t) {
        double turn = .7 * Math.sin(t / 17); player.body.x = 20 * t + 90 * Math.sin(t / 23); player.body.z = -60 - 14 * t - 120 * Math.sin(t / 31); player.body.y = 88 + 8 * Math.sin(t / 9);
        player.body.vx = player.body.vy = player.body.vz = 0; player.yaw = (float) (55 + Math.toDegrees(turn)); player.pitch = (float) (14 + 10 * Math.sin(t / 7));
    }

    /**
     * Goes to many places, digs shafts, tunnels and rooms there or blasts craters, and looks from everywhere: on the ground, lying in bed, high up, down the holes, in caves, in and through clouds.
     * Every view is drawn with and without leaving out what is hidden. Both pictures must be the same to the last pixel.
     * No eye is closer than 1/10 to the edge of a block: from there faces are seen edge-on, and single specks of what lies behind shine through between them, with hidden land and without.
     */
    void checkHidden(int places) {
        Random r = new Random(places); player.fly = true; player.bob = false; int views = 0, wrong = 0; long drawn = 0, all = 0; int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(stage.window, w, h);
        do rest(0); while (cw.welcome == null);
        for (int p = 0; p < places; p++) {
            stage.style = Style.values()[(p + p / 6) % Style.values().length]; int x = r.nextInt(6000) - 3000, z = r.nextInt(6000) - 3000; look(x + .5, 100, z + .5, 0, 0); rest(0); int g = top(x, z); List<double[]> eyes = new ArrayList<>(); double way = r.nextDouble() * 2 * Math.PI, wait = .5; String what;
            switch (p % 6) {
                case 0 -> { what = "a shaft"; for (int y = g; y > 5; y--) { eyes.add(new double[]{x + .5, y + .6, z + .5}); hit(x, y, z); if (y % 9 == 0) for (int i = 1; i < 4; i++) hit(x + i, y, z); } }
                case 1 -> { what = "a tunnel"; for (int i = 0; i < 44; i++) { int tx = x + (int) Math.round(Math.cos(way) * i), tz = z + (int) Math.round(Math.sin(way) * i), y = g - i; if (y < 4) break; eyes.add(new double[]{tx + .5, y + 1.6, tz + .5}); hit(tx, y + 1, tz); hit(tx, y, tz); hit(tx + 1, y + 1, tz); hit(tx, y + 1, tz + 1); } }
                case 2 -> { what = "craters"; wait = Rules.FUSE_TICKS / 20.0 + 5; for (int i = 0; i < 6; i++) { int tx = x + r.nextInt(30) - 15, tz = z + r.nextInt(30) - 15, y = top(tx, tz) + 1; link.send(new ToServer.Move(tx + 2, y + 2, tz, 0, 0)); link.send(new ToServer.Place(tx, y, tz, Block.TNT.id())); link.send(new ToServer.Ignite(tx, y, tz)); eyes.add(new double[]{tx + .5, y - 1.5, tz + .5}); } }
                case 3 -> { what = "a room"; for (int dy = -3; dy < 3; dy++) for (int dz = -4; dz <= 4; dz++) for (int dx = -4; dx <= 4; dx++) hit(x + dx, g - 12 + dy, z + dz); for (int y = g; y > g - 10; y--) hit(x + 2, y, z); for (int i = 0; i < 8; i++) eyes.add(new double[]{x + r.nextDouble() * 7 - 3, g - 14 + r.nextDouble() * 4, z + r.nextDouble() * 7 - 3}); eyes.add(new double[]{x + 2.5, g - 4, z + .5}); }
                case 4 -> { // a shaft with a lid of cloud, cloud half way down, and a bank of it above
                    what = "clouds"; for (int y = g; y > g - 14; y--) for (int dz = 0; dz < 3; dz++) for (int dx = 0; dx < 3; dx++) hit(x + dx, y, z + dz);
                    for (int dz = -1; dz < 4; dz++) for (int dx = -1; dx < 4; dx++) { lay(x + dx, g, z + dz); if (dx >= 0 && dz >= 0 && dx < 3 && dz < 3) lay(x + dx, g - 7, z + dz); }
                    for (int dz = -6; dz < 7; dz++) for (int dx = -6; dx < 7; dx++) for (int y = 5; y < 8; y++) lay(x + dx, g + y, z + dz);
                    for (double y : new double[]{-11.4, -6.4, -3.4, .4, 2.6, 6.4, 9.5}) { eyes.add(new double[]{x + 1.5, g + y, z + 1.5}); eyes.add(new double[]{x + 1.3, g + y, z + 1.4, y < 0 ? -80 : 80}); }
                }
                default -> what = "nothing dug";
            }
            player.body.y = g + 30; rest(wait); if (p % 6 == 4 && cw.world.get(x + 1, g + 6, z + 1) != Block.CLOUD && cw.world.get(x + 1, g - 7, z + 1) != Block.CLOUD) throw new IllegalStateException("the clouds were not laid"); renderer.shake = 0; Collections.shuffle(eyes, r); while (eyes.size() > 14) eyes.remove(14); int cave = 0;
            eyes.add(new double[]{x + .5, g + 2.6, z + .5, 88}); eyes.add(new double[]{x + 1.5, g + 9, z + .5, 70}); eyes.add(new double[]{x + .5, g + 60, z + .5, 85});
            for (int i = 0; i < 6; i++) { int ex = x + r.nextInt(80) - 40, ez = z + r.nextInt(80) - 40; eyes.add(new double[]{ex + .5, top(ex, ez) + 2.62, ez + .5}); if (i < 3) eyes.add(new double[]{ex + .5, top(ex, ez) + 2.62 - LOWER, ez + .5, r.nextInt(61) - 40, LOWER}); eyes.add(new double[]{ex + r.nextDouble(), g + 8 + r.nextDouble() * 80, ez + r.nextDouble(), 5 + r.nextInt(80)}); }
            for (int i = 0; i < 4000 && cave < 8; i++) { int ex = x + r.nextInt(80) - 40, ez = z + r.nextInt(80) - 40, ey = 4 + r.nextInt(Math.max(1, g - 8)); if (cw.world.get(ex, ey, ez) == Block.AIR) { eyes.add(new double[]{ex + r.nextDouble(), ey + r.nextDouble(), ez + r.nextDouble()}); cave++; } }
            for (double[] e : eyes) {
                for (int i = 0; i < 3; i++) e[i] = Math.floor(e[i]) + Math.max(.1, Math.min(.9, e[i] - Math.floor(e[i])));
                player.rest = e.length > 4 ? 1 : 0; look(e[0], e[1] - Rules.EYE + (e.length > 4 ? e[4] : 0), e[2], r.nextInt(360), e.length > 3 ? (float) e[3] : r.nextInt(121) - 60); int[][] seen = new int[2][];
                for (int k = 0; k < 2; k++) { renderer.sight.on = k == 0; picture(w[0], h[0]); if (k == 0) { drawn += renderer.log.faces; all += renderer.log.facesAll; } java.awt.image.BufferedImage image = Renderer.capture(w[0], h[0]); seen[k] = image.getRGB(0, 0, w[0], h[0], null, 0, w[0]); }
                int other = 0, one = 0; for (int i = 0; i < seen[0].length; i++) if (seen[0][i] != seen[1][i]) { other++; one = i; } views++;
                if (other > 0) { wrong++; System.out.printf(Locale.ROOT, "NOT THE SAME: %d pixels, place %d (%s), --seed 42 --at %.3f,%.3f,%.3f,%.0f,%.0f %s; one at %d,%d is %06X, should be %06X, left of it %06X, above %06X%n", other, p, what, player.body.x, player.body.y, player.body.z, player.yaw, player.pitch, stage.style, one % w[0], one / w[0], seen[0][one] & 0xFFFFFF, seen[1][one] & 0xFFFFFF, seen[1][Math.max(0, one - 12)] & 0xFFFFFF, seen[1][Math.max(0, one - 12 * w[0])] & 0xFFFFFF); trace(one, w[0], h[0]); }
            }
            renderer.sight.on = true; player.rest = 0;
        }
        System.out.printf(Locale.ROOT, "%d places, %d views, %d not the same with and without hidden land; %.0f%% of the faces left out%n", places, views, wrong, 100 - 100.0 * drawn / all); if (wrong > 0) throw new IllegalStateException("something that can be seen is left out");
    }
    private void look(double x, double y, double z, float yaw, float pitch) { player.body.x = x; player.body.y = y; player.body.z = z; player.yaw = yaw; player.pitch = pitch; }
    private int top(int x, int z) { int y = Chunk.HEIGHT - 1; while (y > 0 && (!cw.world.get(x, y, z).opaque() || cw.world.get(x, y, z).leafy())) y--; return y; }
    /** How much lower the eyes are in bed. */
    private static final double LOWER = 1.2;
    private void lay(int x, int y, int z) { link.send(new ToServer.Move(x + .5, y + 2, z + .5, 0, 0)); link.send(new ToServer.Place(x, y, z, Block.CLOUD.id())); }
    /** Digs a block away from close by. */
    private void hit(int x, int y, int z) { link.send(new ToServer.Move(x + .5, y + 1, z + .5, 0, 0)); link.send(new ToServer.Break(x, y, z)); }
    private void picture(int w, int h) { renderer.draw(cw, player, stage.style, view, null, w, h, 0); renderer.present(stage.style, w, h); }
    /** Lets the world run for some seconds, and then until all land around is there and drawn. */
    private void rest(double seconds) {
        long end = System.nanoTime() + (long) (seconds * 1e9); int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(stage.window, w, h);
        do { step.accept(0); picture(w[0], h[0]); } while (System.nanoTime() < end || !renderer.covers(player.body.x, player.body.z, view) || !cw.settled() || !renderer.settled());
    }
    /** What the lines through and around a pixel meet first, and whether that is drawn. */
    private void trace(int pixel, int w, int h) {
        renderer.sight.on = true; picture(w, h); var back = new Matrix4f().perspective(org.joml.Math.toRadians(70f), (float) w / h, .05f, 500).rotateX((float) Math.toRadians(player.pitch)).rotateY((float) Math.toRadians(player.yaw)).invert(); Map<String, Integer> met = new TreeMap<>();
        for (int i = -6; i <= 6; i++) for (int k = -6; k <= 6; k++) {
            var d = back.transformProject(new Vector3f((float) ((pixel % w + .5 + i * .5) / w * 2 - 1), (float) (1 - (pixel / w + .5 + k * .5) / h * 2), .9f)).normalize(); World.Hit t = cw.world.raycast(player.body.x, player.eyeY(), player.body.z, d.x, d.y, d.z, 300);
            met.merge(t == null ? "nothing" : cw.world.get(t.x(), t.y(), t.z()) + " " + t.x() + " " + t.y() + " " + t.z() + ((renderer.sight.visible(t.x() >> 4, t.z() >> 4) >> t.y() / Sight.TALL & 1) != 0 ? "" : " LEFT OUT"), 1, Integer::sum);
        }
        System.out.println("  lines there meet " + met);
    }
}
