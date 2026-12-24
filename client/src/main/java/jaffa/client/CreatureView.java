package jaffa.client;

import static org.lwjgl.opengl.GL33C.*;
import java.util.*;
import java.util.function.Consumer;
import org.joml.Matrix3f;

/** Draws {@link Creatures} with the world's shader, turned and lit like machine parts. Each pose goes to the graphics card when it is first seen. */
final class CreatureView {
    private record Pose(Creatures.Kind kind, Creatures.Act act, int pose, int coat) {}
    private record Shape(int vao, int corners, int points, int order) {}
    private final Map<Pose, Shape> shapes = new HashMap<>();

    /** While the world shader is in use and its textures are bound. ex, ey and ez are the eye; lit sets the light where one stands. */
    void draw(Shader world, Collection<Creatures.Look> looks, double ex, double ey, double ez, Consumer<Creatures.Look> lit) {
        world.set("uModel", true).set("uScale", 1);
        for (Creatures.Look c : looks) {
            Shape s = shapes.computeIfAbsent(new Pose(c.kind, c.act, c.pose, c.coat), k -> upload(Creatures.mesh(k.kind, k.act, k.pose, k.coat)));
            world.set("uOffset", (float) (c.x - ex), (float) (c.y - c.sunk - ey), (float) (c.z - ez)).set("uFlash", c.act == Creatures.Act.HURT ? .25f : 0);
            lit.accept(c); glBindVertexArray(s.vao); int legs = Creatures.legs(c.kind, c.act) * 6;
            world.set("uTurn", lean(c, true)); glDrawElements(GL_TRIANGLES, legs, GL_UNSIGNED_INT, 0);
            world.set("uTurn", lean(c, legs == 0 || c.act == Creatures.Act.EAT)); glDrawElements(GL_TRIANGLES, s.corners - legs, GL_UNSIGNED_INT, legs * 4L);
        }
        world.set("uModel", false).set("uTurn", new Matrix3f()).set("uLit", -1, 0).set("uFlash", 0);
    }
    /** Gives back what lies on the graphics card. Poses that are seen again go there again. */
    void forget() { for (Shape s : shapes.values()) { glDeleteVertexArrays(s.vao); glDeleteBuffers(s.points); glDeleteBuffers(s.order); } shapes.clear(); }
    /** Turned, and leaning with the ground: every part is moved up or down by where it is, so the back runs along the slope while the legs stay upright.
     *  On steep ground only the legs, or a head in the grass, follow all the way; the body would look torn. */
    static Matrix3f lean(Creatures.Look c, boolean fully) { return new Matrix3f().rotateY((float) c.facing).mul(new Matrix3f().m01((float) (fully ? c.side : gentle(c.side))).m21((float) (fully ? c.nose : gentle(c.nose)))); }
    private static double gentle(double v) { return Math.abs(v) <= .5 ? v : Math.signum(v) * (.35 + .3 * Math.abs(v)); }
    private static Shape upload(float[] v) {
        int quads = v.length / Mesher.FLOATS / 4, stride = Mesher.FLOATS * 4; int[] idx = new int[quads * 6];
        for (int q = 0, i = 0; q < quads; q++) for (int k : new int[]{0, 1, 2, 2, 3, 0}) idx[i++] = q * 4 + k;
        int vao = glGenVertexArrays(), points = glGenBuffers(), order = glGenBuffers(); glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, points); glBufferData(GL_ARRAY_BUFFER, v, GL_STATIC_DRAW);
        glEnableVertexAttribArray(0); glVertexAttribPointer(0, 3, GL_FLOAT, false, stride, 0);
        glEnableVertexAttribArray(1); glVertexAttribPointer(1, 3, GL_FLOAT, false, stride, 12);
        glEnableVertexAttribArray(2); glVertexAttribPointer(2, 3, GL_FLOAT, false, stride, 24);
        glEnableVertexAttribArray(3); glVertexAttribPointer(3, 4, GL_UNSIGNED_BYTE, true, stride, 36);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, order); glBufferData(GL_ELEMENT_ARRAY_BUFFER, idx, GL_STATIC_DRAW); glBindVertexArray(0);
        return new Shape(vao, idx.length, points, order);
    }
}
