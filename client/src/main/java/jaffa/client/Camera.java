package jaffa.client;

import jaffa.core.*;

/** Where the picture is taken from: the player's eyes, over the shoulder, or from the front. */
enum Camera {
    EYES, BEHIND, FRONT;
    private static final double FAR = 4, SIZE = .4;
    Camera next() { return values()[(ordinal() + 1) % values().length]; }
    /** Moves away from the eyes until something is in the way: x, y, z and how far that is. */
    double[] place(World w, Player p) {
        double x = p.body.x, y = p.eyeY(), z = p.body.z; if (this == EYES) return new double[]{x, y, z, 0};
        double k = this == BEHIND ? -FAR : FAR, a = Math.toRadians(p.yaw), side = this == BEHIND ? .7 : 0, dx = p.lookX() * k + Math.cos(a) * side, dy = p.lookY() * k + (this == BEHIND ? .25 : 0), dz = p.lookZ() * k + Math.sin(a) * side;
        Body b = new Body(SIZE, SIZE); double at = 0; int steps = 40;
        for (int i = 0; i <= steps; i++) { double t = (double) i / steps; b.x = x + dx * t; b.y = y + dy * t - SIZE / 2; b.z = z + dz * t; if (b.collides(w)) break; at = t; }
        return new double[]{x + dx * at, y + dy * at, z + dz * at, FAR * at};
    }
    float yaw(Player p) { return this == FRONT ? p.yaw + 180 : p.yaw; }
    float pitch(Player p) { return this == FRONT ? -p.pitch : p.pitch; }
}
