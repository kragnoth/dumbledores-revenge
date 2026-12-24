package jaffa.client;

import static org.lwjgl.opengl.GL33C.*;
import jaffa.core.*;
import java.util.*;
import org.joml.Matrix4f;

/** Draws tall places beyond the loaded land as flat dark shapes, the right size and in the right place, and lets them go as the real thing comes out of the haze. */
final class Horizon {
    private final Shader flat = new Shader("far.vert", "far.frag");
    private final int vao = glGenVertexArrays(), vbo = glGenBuffers();
    /** What is in the buffer, and how many corners that makes. It is filled only when the server sends another list. */
    private List<Skyline.Tall> filled = List.of(); private int size;
    /** As many as the shader has room for; the server names the nearest first, and there are hardly ever more than ten. */
    private static final int MOST = 32; private static final String[] PLACE = new String[MOST], FOOT = new String[MOST]; static { for (int i = 0; i < MOST; i++) { PLACE[i] = "uPlace[" + i + "]"; FOOT[i] = "uFoot[" + i + "]"; } }
    /** Heights below which hills hide the places, eased so that nothing jumps when the server names another hill. */
    private double[] cuts = {}; private long drawn;

    Horizon() { glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, vbo); glEnableVertexAttribArray(0); glVertexAttribPointer(0, 4, GL_FLOAT, false, 16, 0); }

    /** How dark a shape stands before the haze: nothing where the land itself is clear, and nothing at the end of sight. Haze begins and ends at these distances. */
    static float strength(double d, double hazeFrom, double hazeTo) {
        double in = Math.max(0, Math.min(1, (d - hazeFrom) / (hazeTo - hazeFrom))), out = Math.max(0, Math.min(1, (Skyline.RANGE - d) / 60)), far = Math.max(0, Math.min(1, (d - hazeTo) / (Skyline.RANGE - hazeTo)));
        return (float) (in * out * (.8 - .4 * far));
    }

    /** Two triangles for each band: across, height, how far the slope reaches towards someone looking at it, and the number of the place. */
    static float[] corners(Skyline.Tall t, int number) {
        List<Skyline.Band> bands = Skyline.outline(t); float[] out = new float[bands.size() * 24]; int n = 0;
        for (Skyline.Band b : bands) for (double[] p : new double[][]{{-b.low(), b.y0()}, {b.low(), b.y0()}, {b.high(), b.y1()}, {-b.low(), b.y0()}, {b.high(), b.y1()}, {-b.high(), b.y1()}}) { out[n++] = (float) p[0]; out[n++] = (float) p[1]; out[n++] = (float) Math.abs(p[0]); out[n++] = number; }
        return out;
    }
    /** Heights between which a place comes out of the haze, so that its foot has no edge. Islands in the air have none. */
    static float[] foot(Skyline.Tall t) {
        List<Skyline.Band> b = Skyline.outline(t); double low = b.getFirst().y0(), high = b.getLast().y1();
        return Skyline.floats(t.kind()) ? new float[]{(float) low - 2, (float) low - 1} : new float[]{(float) low, (float) (low + Math.min(14, (high - low) * .3))};
    }
    private float[][] feet = {};
    private void fill(List<Skyline.Tall> places) {
        Map<Long, Double> was = new HashMap<>(); for (int i = 0; i < cuts.length; i++) was.put(key(filled.get(i)), cuts[i]);
        filled = places; int count = Math.min(MOST, places.size()); cuts = new double[places.size()]; feet = new float[count][]; float[][] parts = new float[count][]; int n = 0;
        for (int i = 0; i < cuts.length; i++) cuts[i] = was.getOrDefault(key(places.get(i)), Double.NaN);
        for (int i = 0; i < count; i++) { parts[i] = corners(places.get(i), i); feet[i] = foot(places.get(i)); n += parts[i].length; }
        // Farthest first, as they are drawn over each other.
        float[] all = new float[n]; n = 0; for (int i = count - 1; i >= 0; i--) { System.arraycopy(parts[i], 0, all, n, parts[i].length); n += parts[i].length; }
        size = n / 4; glBindBuffer(GL_ARRAY_BUFFER, vbo); glBufferData(GL_ARRAY_BUFFER, all, GL_STATIC_DRAW);
    }
    private static long key(Skyline.Tall t) { return Gears.key(t.x(), 0, t.z()); }

    /** Call after the land and before the water, with the depth of the land still there. @param dot half as wide as one dot of the picture, one block away */
    void draw(List<Skyline.Tall> places, Matrix4f vp, double ex, double ey, double ez, Heaven heaven, double hazeFrom, double hazeTo, double dot) {
        if (places != filled) fill(places); long now = System.nanoTime(); double ease = 1 - Math.exp(-(now - drawn) / 1e9 * 2); drawn = now; boolean any = false;
        float[] strong = new float[feet.length];
        for (int i = 0; i < feet.length; i++) {
            Skyline.Tall t = places.get(i); double low = Math.max(t.hidden(ex, ey, ez), feet[i][0] - 8); cuts[i] = Double.isNaN(cuts[i]) ? low : cuts[i] + (low - cuts[i]) * ease;
            any |= (strong[i] = strength(t.distance(ex, ez), hazeFrom, hazeTo)) > 0;
        }
        if (!any) return;
        heaven.tint(flat.use()).set("uMatrix", vp).set("uHaze", (float) hazeTo * .98f).set("uDot", (float) dot);
        for (int i = 0; i < feet.length; i++) { Skyline.Tall t = places.get(i); flat.set(PLACE[i], (float) (t.x() + .5 - ex), (float) (t.z() + .5 - ez), strong[i], (float) cuts[i]).set(FOOT[i], feet[i][0], feet[i][1]); }
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDisable(GL_CULL_FACE); glDepthMask(false); glEnable(GL_DEPTH_CLAMP);
        glBindVertexArray(vao); glDrawArrays(GL_TRIANGLES, 0, size);
        glDisable(GL_DEPTH_CLAMP); glDepthMask(true); glEnable(GL_CULL_FACE); glDisable(GL_BLEND);
    }

    /** What the player points at and can see: hills on the way hide it. */
    static Skyline.Tall pointed(ClientWorld cw, Player p) {
        for (Skyline.Tall t : cw.skyline) {
            if (t.distance(p.body.x, p.body.z) > Skyline.RANGE || !Skyline.pointed(t, p.body.x, p.eyeY(), p.body.z, p.yaw, p.pitch)) continue;
            World.Hit h = cw.world.raycast(p.body.x, p.eyeY(), p.body.z, p.lookX(), p.lookY(), p.lookZ(), Skyline.RANGE);
            return h == null || Math.hypot(h.x() - t.x(), h.z() - t.z()) <= t.kind().radius + 4 ? t : null;
        }
        return null;
    }
}
