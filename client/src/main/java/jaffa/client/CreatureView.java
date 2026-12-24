package jaffa.client;

import static org.lwjgl.opengl.GL33C.*;
import java.util.*;
import org.joml.Matrix3f;

/** Draws {@link Creatures} with the world's shader, turned and lit like machine parts. Each pose goes to the graphics card when it is first seen. */
final class CreatureView {
    private record Pose(Creatures.Kind kind, Creatures.Act act, int pose, int coat) {}
    private record Shape(int vao, int corners) {}
    private final Map<Pose, Shape> shapes = new HashMap<>();

    /** While the world shader is in use and its textures are bound. ex, ey and ez are the eye. */
    void draw(Shader world, Collection<Creatures.Look> looks, double ex, double ey, double ez) {
        world.set("uModel", true).set("uScale", 1);
        for (Creatures.Look c : looks) {
            Shape s = shapes.computeIfAbsent(new Pose(c.kind, c.act, c.pose, c.coat), k -> upload(Creatures.mesh(k.kind, k.act, k.pose, k.coat)));
            world.set("uOffset", (float) (c.x - ex), (float) (c.y - ey), (float) (c.z - ez)).set("uLit", c.sky, c.warm).set("uTurn", new Matrix3f().rotateY((float) c.facing)).set("uFlash", c.act == Creatures.Act.HURT ? .25f : 0);
            glBindVertexArray(s.vao); glDrawElements(GL_TRIANGLES, s.corners, GL_UNSIGNED_INT, 0);
        }
        world.set("uModel", false).set("uTurn", new Matrix3f()).set("uLit", -1, 0).set("uFlash", 0);
    }
    private static Shape upload(float[] v) {
        int quads = v.length / Mesher.FLOATS / 4, stride = Mesher.FLOATS * 4; int[] idx = new int[quads * 6];
        for (int q = 0, i = 0; q < quads; q++) for (int k : new int[]{0, 1, 2, 2, 3, 0}) idx[i++] = q * 4 + k;
        int vao = glGenVertexArrays(); glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, glGenBuffers()); glBufferData(GL_ARRAY_BUFFER, v, GL_STATIC_DRAW);
        glEnableVertexAttribArray(0); glVertexAttribPointer(0, 3, GL_FLOAT, false, stride, 0);
        glEnableVertexAttribArray(1); glVertexAttribPointer(1, 3, GL_FLOAT, false, stride, 12);
        glEnableVertexAttribArray(2); glVertexAttribPointer(2, 3, GL_FLOAT, false, stride, 24);
        glEnableVertexAttribArray(3); glVertexAttribPointer(3, 4, GL_UNSIGNED_BYTE, true, stride, 36);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, glGenBuffers()); glBufferData(GL_ELEMENT_ARRAY_BUFFER, idx, GL_STATIC_DRAW); glBindVertexArray(0);
        return new Shape(vao, idx.length);
    }
}
