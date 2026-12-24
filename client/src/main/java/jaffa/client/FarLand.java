package jaffa.client;

import static org.lwjgl.opengl.GL33C.*;
import jaffa.core.*;
import java.util.*;
import org.joml.Matrix4f;

/**
 * Tall landmarks beyond the land that is there: flat shapes in the haze, see {@link FarShape}.
 * Each is drawn over the haze and exactly as strong as the haze is at that place, so it fades while the real one comes out of it.
 */
final class FarLand {
    /** Drawn a little nearer than it is, so that the blocks of the real one do not come through. */
    static final double CLOSER = .93;
    private static final int FLOATS = 6;
    private record Shape(Landmark mark, float[] foot, int from, int count) {}
    private final Shader shader = new Shader("far.vert", "far.frag"); private final int vao = glGenVertexArrays(), vbo = glGenBuffers();
    private List<Landmark> built = List.of(); private final List<Shape> shapes = new ArrayList<>();

    FarLand() {
        glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glEnableVertexAttribArray(0); glVertexAttribPointer(0, 3, GL_FLOAT, false, FLOATS * 4, 0); glEnableVertexAttribArray(1); glVertexAttribPointer(1, 3, GL_FLOAT, false, FLOATS * 4, 12);
    }

    /** How much nearer and smaller something at this distance is drawn: never behind the land, whose far end is lost in the haze. */
    static double nearer(double far, double hidden) { return Math.min(CLOSER, hidden / far); }
    /** Two triangles for each side but the lower one: middle of the box and the way to the corner. */
    static float[] mesh(List<float[]> boxes) {
        float[] v = new float[boxes.size() * 5 * 6 * FLOATS]; int n = 0;
        for (float[] b : boxes) for (int side = 0; side < 5; side++) {
            int axis = side == 4 ? 1 : side / 2 * 2, p = (axis + 1) % 3, q = (axis + 2) % 3, to = side == 4 ? 1 : side % 2 * 2 - 1;
            for (int k : new int[]{0, 1, 3, 0, 3, 2}) {
                float[] s = new float[3]; s[axis] = to; s[p] = (k & 1) * 2 - 1; s[q] = (k >> 1) * 2 - 1;
                for (int i = 0; i < 3; i++) v[n + i] = (b[i] + b[i + 3]) / 2; for (int i = 0; i < 3; i++) v[n + 3 + i] = s[i] * (b[i + 3] - b[i]) / 2; n += FLOATS;
            }
        }
        return v;
    }
    private void build(List<Landmark> marks) {
        built = marks; shapes.clear(); List<float[]> all = new ArrayList<>();
        for (Landmark m : marks) { List<float[]> b = FarShape.boxes(m); shapes.add(new Shape(m, FarShape.foot(m), all.size() * 30, b.size() * 30)); all.addAll(b); }
        glBindBuffer(GL_ARRAY_BUFFER, vbo); glBufferData(GL_ARRAY_BUFFER, mesh(all), GL_STATIC_DRAW);
    }

    /** After land and water, before rain. Begins and ends without writing depth, blending, and without culling. */
    void draw(List<Landmark> marks, Heaven heaven, Matrix4f vp, double ex, double ey, double ez, double clear, double hidden, float lines) {
        if (marks != built) build(marks);
        boolean begun = false;
        for (Shape s : shapes) {
            Landmark m = s.mark; double dx = m.x() + .5 - ex, dz = m.z() + .5 - ez, far = Math.hypot(dx, dz), wide = m.kind().radius;
            if (far - wide > FarShape.SEEN || far + wide < clear) continue;
            // Behind the back.
            if (dx * vp.m03() + (75 - ey) * vp.m13() + dz * vp.m23() < -wide - 40) continue;
            if (!begun) { begun = true; heaven.light(shader.use(), null); shader.set("uViewProj", vp).set("uEye", (float) ex, (float) ey, (float) ez).set("uFog", (float) clear, (float) hidden).set("uSeen", FarShape.SEEN); glBindVertexArray(vao); }
            shader.set("uFoot", s.foot[0], s.foot[1]).set("uNear", (float) nearer(far, hidden)).set("uLeast", (float) (far * .7 / lines));
            // First only depth, so that boxes behind each other count once.
            glColorMask(false, false, false, false); glDepthMask(true); glDrawArrays(GL_TRIANGLES, s.from, s.count);
            glColorMask(true, true, true, true); glDepthMask(false); glDepthFunc(GL_EQUAL); glDrawArrays(GL_TRIANGLES, s.from, s.count); glDepthFunc(GL_LEQUAL);
        }
    }
}
