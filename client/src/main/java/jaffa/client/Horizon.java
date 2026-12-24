package jaffa.client;

import static org.lwjgl.opengl.GL33C.*;
import jaffa.core.*;
import java.util.*;
import org.joml.Matrix4f;

/** Draws tall places beyond the loaded land as flat dark shapes, the right size and in the right place, and lets them go as the real thing comes out of the haze. */
final class Horizon {
    private static final int FLOATS = 5;
    private final Shader flat = new Shader("far.vert", "far.frag");
    private final int vao = glGenVertexArrays(), vbo = glGenBuffers();
    private float[] data = new float[FLOATS * 1024]; private int n;

    Horizon() {
        glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glEnableVertexAttribArray(0); glVertexAttribPointer(0, 3, GL_FLOAT, false, 4 * FLOATS, 0); glEnableVertexAttribArray(1); glVertexAttribPointer(1, 2, GL_FLOAT, false, 4 * FLOATS, 12);
    }

    /** How dark a shape stands before the haze: nothing where the land itself is clear, and nothing at the end of sight. Haze begins and ends at these distances. */
    static float strength(double d, double hazeFrom, double hazeTo) {
        double in = Math.max(0, Math.min(1, (d - hazeFrom) / (hazeTo - hazeFrom))), out = Math.max(0, Math.min(1, (Skyline.RANGE - d) / 60)), far = Math.max(0, Math.min(1, (d - hazeTo) / (Skyline.RANGE - hazeTo)));
        return (float) (in * out * (.8 - .4 * far));
    }

    /** Call after the land and before the water, with the depth of the land still there. */
    void draw(List<Skyline.Tall> places, Matrix4f vp, double ex, double ey, double ez, Heaven heaven, double hazeFrom, double hazeTo) {
        n = 0;
        for (int i = places.size() - 1; i >= 0; i--) { // farthest first
            Skyline.Tall t = places.get(i); double d = t.distance(ex, ez); float a = strength(d, hazeFrom, hazeTo); if (a <= 0) continue;
            double dx = (t.x() + .5 - ex) / d, dz = (t.z() + .5 - ez) / d;
            // A little nearer and smaller, so that it looks the same but lies before its own real blocks, not before the hills on the way.
            double near = Math.max(.3, (d - t.kind().radius - 8) / d); List<Skyline.Band> bands = Skyline.outline(t);
            // Its foot fades into the haze, but not where the real ground or sea is there already.
            float foot = a * (float) Math.max(0, Math.min(1, (d - hazeTo) / 40)); if (!Skyline.floats(t.kind()) && foot > 0) { Skyline.Band b = bands.getFirst(); band(d, dx, dz, near, b.y0() - 24 - ey, b.y0() - ey, b.low(), b.low(), 0, foot); }
            for (Skyline.Band b : bands) band(d, dx, dz, near, b.y0() - ey, b.y1() - ey, b.low(), b.high(), a, a);
        }
        if (n == 0) return;
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDisable(GL_CULL_FACE); glDepthMask(false); glEnable(GL_DEPTH_CLAMP);
        heaven.tint(flat.use()).set("uMatrix", vp); glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, vbo); glBufferData(GL_ARRAY_BUFFER, Arrays.copyOf(data, n), GL_STREAM_DRAW); glDrawArrays(GL_TRIANGLES, 0, n / FLOATS);
        glDisable(GL_DEPTH_CLAMP); glDepthMask(true); glEnable(GL_CULL_FACE); glDisable(GL_BLEND);
    }
    private void band(double d, double dx, double dz, double near, double y0, double y1, double low, double high, float a0, float a1) {
        double[][] c = {{-low, y0}, {low, y0}, {high, y1}, {-low, y0}, {high, y1}, {-high, y1}};
        for (double[] p : c) {
            if (n + FLOATS > data.length) data = Arrays.copyOf(data, data.length * 2);
            float a = p[1] == y0 ? a0 : a1; float[] v = {(float) ((dx * d - dz * p[0]) * near), (float) (p[1] * near), (float) ((dz * d + dx * p[0]) * near), a, (float) d};
            System.arraycopy(v, 0, data, n, FLOATS); n += FLOATS;
        }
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
