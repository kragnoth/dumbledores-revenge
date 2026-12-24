package jaffa.client;

import jaffa.core.*;

/** The local player's movement. Runs here at once so controls feel instant; the server is told where we end up. */
final class Player {
    private static final double WALK = 4.6, RUN = 7, JUMP = 8.6, CLIMB = 3;
    final Body body = new Body(Rules.PLAYER_WIDTH, Rules.PLAYER_HEIGHT);
    { body.step = Rules.PLAYER_STEP; }
    float yaw, pitch;
    /** How far the eyes still have to follow the feet up or down a step. */
    private double lag;
    /** Speed of the belt underfoot. */
    double beltX, beltZ;
    boolean fly;

    record Wish(double forward, double right, boolean jump, boolean run, boolean down) {}

    /** What the player's eyes are in. */
    Block eyesIn(World w) { return w.get((int) Math.floor(body.x), (int) Math.floor(eyeY()), (int) Math.floor(body.z)); }
    double eyeY() { return body.y + Rules.EYE - lag; }
    double lookX() { return Math.sin(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch)); }
    double lookY() { return -Math.sin(Math.toRadians(pitch)); }
    double lookZ() { return -Math.cos(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch)); }

    void update(World w, Wish wish, double dt) {
        int bx = (int) Math.floor(body.x), bz = (int) Math.floor(body.z);
        if (w.chunkAt(bx, bz) == null) return; // do not fall through land that has not arrived
        Block in = w.get(bx, (int) Math.floor(body.y + .6), bz);
        boolean swim = in.liquid() && !fly;
        double s = Math.sin(Math.toRadians(yaw)), c = Math.cos(Math.toRadians(yaw));
        double wx = s * wish.forward + c * wish.right, wz = -c * wish.forward + s * wish.right, len = Math.hypot(wx, wz);
        double speed = fly ? (wish.run ? 45 : 14) : (wish.run ? RUN : WALK) * (!swim ? 1 : in.fluid() == Block.WATER ? .6 : .3);
        if (len > 0) { wx *= speed / len; wz *= speed / len; }
        // Quick to respond on the ground, floaty in the air; explosions can still throw the player.
        if (!fly && body.onGround) { wx += beltX; wz += beltZ; }
        double grip = 1 - Math.exp(-dt * (fly ? 9 : body.onGround ? 14 : swim ? 6 : len > 0 ? 4 : 1));
        if (swim) { double[] push = Fluids.current(w, bx, (int) Math.floor(body.y + .6), bz); wx += push[0] * 1.6; wz += push[1] * 1.6; }
        body.vx += (wx - body.vx) * grip; body.vz += (wz - body.vz) * grip;
        if (fly) { double up = (wish.jump ? 1 : 0) - (wish.down ? 1 : 0); body.vy += (up * (wish.run ? 30 : 11) - body.vy) * (1 - Math.exp(-dt * 9)); }
        else if (swim) { body.vy += ((wish.jump ? 4.5 : -2.2) - body.vy) * (1 - Math.exp(-dt * 5)); }
        else { body.vy = Math.max(-55, body.vy - Rules.GRAVITY * dt); if (wish.jump && body.onGround) body.vy = JUMP; body.vy = climb(w, wish, body.vy); }
        body.step = fly ? 0 : Rules.PLAYER_STEP; double from = body.y; boolean stood = body.onGround;
        boolean blocked = body.onGround || swim; double vx = body.vx, vz = body.vz;
        body.move(w, dt);
        double rise = body.y - from; lag *= Math.exp(-dt * 14); if (stood && body.onGround && Math.abs(rise) > .2) lag = Math.max(-.6, Math.min(.6, lag + rise));
        if (swim && wish.jump && blocked && (body.vx != vx || body.vz != vz)) body.vy = 7; // climb out onto the bank
    }

    /** Speed up or down on a ladder: up when walking or jumping, holding on with down, else slowly down. */
    private double climb(World w, Wish wish, double vy) {
        if (w.get((int) Math.floor(body.x), (int) Math.floor(body.y + .1), (int) Math.floor(body.z)) != Block.LADDER) return vy;
        return wish.down ? 0 : wish.forward > 0 || wish.jump ? CLIMB : Math.max(-CLIMB, vy);
    }

    void push(ToClient.Explosion e) {
        double dx = body.x - e.x(), dy = body.y + .9 - e.y(), dz = body.z - e.z(), d = Math.max(.6, Math.sqrt(dx * dx + dy * dy + dz * dz)), range = e.power() * 2.2;
        if (d > range) return;
        double f = 17 * (1 - d / range) / d;
        body.vx += dx * f; body.vy += dy * f + 4; body.vz += dz * f; body.onGround = false;
    }
}
