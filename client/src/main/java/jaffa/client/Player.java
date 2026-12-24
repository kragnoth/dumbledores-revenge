package jaffa.client;

import jaffa.core.*;

/** The local player's movement. Runs here at once so controls feel instant; the server is told where we end up. */
final class Player {
    /** What they had last, or null; it helps them walk and jump. */
    Meal meal; private double hiccup; private static final double HICCUP = 3;
    private static final double WALK = 4.6, RUN = 7, CLIMB = 3;
    // The camera. Times are in seconds, lengths in blocks.
    private static final double STEP_EASE = .05, STAIRS_EASE = .07, STAIRS_GAP = .3, MAX_LAG = .8;
    private static final double DIP_DOWN = .08, DIP_BACK = .15, DIP_LEAST = .01, DIP_MOST = .3;
    private static final double BOB_DEPTH = .035, BOB_STRIDE = 1.65, BOB_FADE = .1;
    final Body body = new Body(Rules.PLAYER_WIDTH, Rules.PLAYER_HEIGHT);
    { body.step = Rules.PLAYER_STEP; }
    float yaw, pitch;
    /** How far the eyes still have to follow the feet up or down a step. */
    private double lag, ease = STEP_EASE, sinceStep = 9;
    /** The nod after a landing: how deep it goes, from where it started, and how long ago. */
    private double dip, dipFrom, dipTime = 9;
    /** How far into a stride, and how much of the bob shows, 0 to 1. */
    private double stride, bobbing;
    /** Whether the head moves with the steps. */
    boolean bob = true;
    /** Speed of the belt underfoot. */
    double beltX, beltZ;
    boolean fly;
    /** What the player rides, and its number; null and -1 on foot. */
    Raft raft; int raftId = -1;
    /** The rafts that can be stood on. */
    final Decks decks = new Decks();
    /** Jump was let go since getting on, so that it means getting off. */
    private boolean mayHop;
    /** Goes through everything. */
    boolean ghost;
    /** Tells what the spring pads are set to. */
    Springs.Pads pads = (x, y, z) -> 0;
    private Springs.Flight flight, last;
    private static double len(Wish wish) { return Math.abs(wish.forward) + Math.abs(wish.right); }
    /** The pad that threw the player since this was last cleared, or null. */
    Springs.Flight sprung;
    boolean thrown() { return flight != null; }
    /** Ends a throw in mid-air. */
    void letGo() { flight = last = sprung = null; }

    record Wish(double forward, double right, boolean jump, boolean run, boolean down) {}

    /** What the player's eyes are in. */
    Block eyesIn(World w) { return w.get((int) Math.floor(body.x), (int) Math.floor(eyeY()), (int) Math.floor(body.z)); }
    /** How far the hand sways: sideways, then down. One way for each foot. */
    double[] sway() { double a = Math.PI * stride / BOB_STRIDE; return bob ? new double[]{bobbing * .022 * Math.sin(a), bobbing * -.028 * Math.abs(Math.sin(a))} : new double[2]; }
    /** How far they have lain down, 0 to 1. The eyes close with it. */
    double rest;
    /** Down slowly, up quickly. */
    void rest(boolean lies, double dt) { rest = lies ? Math.min(1, rest + dt / 2.5) : Math.max(0, rest - dt / .8); }
    double eyeY() { return body.y + Rules.EYE - Math.min(1, rest * 2.5) * 1.2 - lag - nod() - (bob ? BOB_DEPTH * bobbing * (1 - Math.cos(2 * Math.PI * stride / BOB_STRIDE)) / 2 : 0); }
    private double nod() {
        if (dipTime < DIP_DOWN) return dipFrom + (dip - dipFrom) * Math.sin(Math.PI / 2 * dipTime / DIP_DOWN);
        return dipTime < DIP_DOWN + DIP_BACK ? dip * (1 + Math.cos(Math.PI * (dipTime - DIP_DOWN) / DIP_BACK)) / 2 : 0;
    }
    double lookX() { return Math.sin(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch)); }
    double lookY() { return -Math.sin(Math.toRadians(pitch)); }
    double lookZ() { return -Math.cos(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch)); }

    void update(World w, Wish wish, double dt) {
        int bx = (int) Math.floor(body.x), bz = (int) Math.floor(body.z);
        if (w.chunkAt(bx, bz) == null) return; // do not fall through land that has not arrived
        if (raft != null && !fly) { ride(w, wish, dt); return; }
        // Cloud is thin and a fall is fast, so long frames are cut up there.
        if (!fly && dt > 1 / 100.0 && Clouds.near(w, body, dt)) { int n = (int) Math.ceil(dt * 120); for (int i = 0; i < n; i++) update(w, wish, dt / n); return; }
        boolean cloud = !fly && Clouds.holds(w, body);
        if (fly) decks.forget(); else decks.carry(w, body); bx = (int) Math.floor(body.x); bz = (int) Math.floor(body.z);
        Block in = w.get(bx, (int) Math.floor(body.y + .6), bz);
        boolean swim = in.liquid() && !fly;
        // Holding "down" stands still on a pad, and lets go of a throw in mid-air.
        if (flight == null && last != null && (bx != last.x || bz != last.z)) last = null;
        // Back on the pad it came from, a player who wants to walk may: otherwise a pad that points up would never let go.
        boolean leaves = last != null && len(wish) > 0;
        if (ghost || fly || wish.down) flight = null; else if (flight == null && !swim && !leaves && (flight = Springs.touch(w, body, pads)) != null) sprung = last = flight;
        if (flight != null) {
            decks.forget(); double from = body.y, speedY = body.vy; body.step = 0; if (!flight.advance(w, body, dt)) flight = null;
            head(w, dt, false, false, body.y - from, speedY); return;
        }
        double s = Math.sin(Math.toRadians(yaw)), c = Math.cos(Math.toRadians(yaw));
        double wx = s * wish.forward + c * wish.right, wz = -c * wish.forward + s * wish.right, len = Math.hypot(wx, wz);
        double speed = fly ? (wish.run ? 45 : 14) : (wish.run ? RUN : WALK) * (meal == null ? 1 : meal.walk) * (cloud && !swim ? .55 : !swim ? 1 : in.fluid() == Block.WATER ? .6 : .3);
        if (len > 0) { wx *= speed / len; wz *= speed / len; }
        // Quick to respond on the ground, floaty in the air; explosions can still throw the player.
        if (!fly && body.onGround) { wx += beltX; wz += beltZ; }
        double[] below = len > 0 || fly || swim || cloud || body.onGround ? null : decks.below(body); if (below != null) { wx = below[0]; wz = below[1]; }
        double grip = 1 - Math.exp(-dt * (fly ? 9 : body.onGround ? 14 : swim || cloud ? 6 : len > 0 || below != null ? 4 : 1));
        if (swim) { double[] push = Fluids.current(w, bx, (int) Math.floor(body.y + .6), bz); wx += push[0] * 1.6; wz += push[1] * 1.6; }
        double toX = body.vx + (wx - body.vx) * grip, toY, toZ = body.vz + (wz - body.vz) * grip;
        if (fly) { double up = (wish.jump ? 1 : 0) - (wish.down ? 1 : 0); toY = body.vy + (up * (wish.run ? 30 : 11) - body.vy) * (1 - Math.exp(-dt * 9)); }
        else if (swim) toY = body.vy + ((wish.jump ? 4.5 : -2.2) - body.vy) * (1 - Math.exp(-dt * 5));
        else if (cloud) { body.vy = Math.max(-Clouds.SOFTEST, body.vy); toY = body.vy + ((wish.jump ? Clouds.RISE : -Clouds.sinks(w, body)) - body.vy) * (1 - Math.exp(-dt * Clouds.GRIP)); }
        else { if (wish.jump && body.onGround) body.vy = Meal.leap(meal); else if (meal == Meal.ODD_BROTH && body.onGround && (hiccup += dt) > HICCUP) { hiccup = 0; body.vy = Rules.JUMP_SPEED * .35; } toY = Math.max(-Rules.TOP_FALL, body.vy - Rules.GRAVITY * dt); if (onLadder(w)) toY = body.vy = climb(wish, toY); }
        body.step = fly ? 0 : Rules.PLAYER_STEP; double from = body.y, fromX = body.x, fromZ = body.z; boolean stood = body.onGround; double speedY = body.vy;
        if (ghost) { body.x += (body.vx + toX) / 2 * dt; body.y += (body.vy + toY) / 2 * dt; body.z += (body.vz + toZ) / 2 * dt; body.vx = toX; body.vy = toY; body.vz = toZ; body.onGround = false; head(w, dt, false, false, 0, 0); return; }
        boolean hit = body.glide(w, toX, toY, toZ, dt);
        boolean soft = cloud || !fly && !swim && Clouds.caught(w, body, from);
        if (swim) decks.forget(); else if (!fly) decks.land(w, body, fromX, from, fromZ, stood && body.vy <= 0);
        double rise = body.y - from; head(w, dt, swim || soft, stood, rise, speedY);
        if (swim && wish.jump && hit) body.vy = 7; // climb out onto the bank
    }

    void board(int id, double x, double y, double z, double facing) { raft = new Raft(x, y, z, facing, true); raftId = id; decks.forget(); mayHop = false; fly = false; body.x = x; body.y = y + Raft.DECK; body.z = z; body.vx = body.vy = body.vz = 0; }
    void getOff() { raft = null; raftId = -1; }
    /** Standing on a raft: the keys push it, jumping gets off. */
    private void ride(World w, Wish wish, double dt) {
        for (int i = 0; i < 4; i++) if (w.chunkAt((int) Math.floor(raft.body.x + (i & 1) * 4 - 2), (int) Math.floor(raft.body.z + (i >> 1) * 4 - 2)) == null) return; // no sea there yet
        double s = Math.sin(Math.toRadians(yaw)), c = Math.cos(Math.toRadians(yaw));
        raft.move(w, s * wish.forward + c * wish.right, -c * wish.forward + s * wish.right, dt);
        body.x = raft.body.x; body.y = raft.body.y + Raft.DECK; body.z = raft.body.z; body.vx = raft.body.vx; body.vy = raft.body.vy; body.vz = raft.body.vz; body.onGround = false;
        head(w, dt, true, false, 0, 0); mayHop |= !wish.jump;
        if (wish.jump && mayHop) { decks.hop(raftId); getOff(); body.vy = Rules.JUMP_SPEED; }
    }

    /** Lets the eyes follow the feet. Everything here goes by time or by the way covered, never by the number of frames. */
    private void head(World w, double dt, boolean swim, boolean stood, double rise, double speedY) {
        lag *= Math.exp(-dt / ease); dipTime += dt; sinceStep += dt;
        boolean walks = body.onGround && !fly && !swim;
        // A slope is already smooth; only steps need easing.
        if (walks && stood && Math.abs(rise) > 1e-3 && !onSlope(w)) {
            ease = sinceStep < STAIRS_GAP ? STAIRS_EASE : STEP_EASE; sinceStep = 0;
            lag = Math.max(-MAX_LAG, Math.min(MAX_LAG, lag + rise));
        }
        if (lag < 0) { // going down, the eyes are above the head for a moment: keep them out of the ceiling
            double eye = body.y + Rules.EYE; int x = (int) Math.floor(body.x), y = (int) Math.floor(eye - lag), z = (int) Math.floor(body.z);
            if (y > (int) Math.floor(eye) && w.get(x, y, z).solid()) lag = Math.min(0, eye - y + .05);
        }
        if (walks && !stood) {
            // The speed on contact, from the height lost in this frame, so that long frames do not change it.
            double v = Math.min(Rules.TOP_FALL, Math.sqrt(Math.max(0, speedY * speedY - 2 * Rules.GRAVITY * rise)));
            if (v > 2) { dipFrom = nod(); dip = Math.max(dipFrom, Math.max(DIP_LEAST, Math.min(DIP_MOST, .012 * (v - 6)))); dipTime = 0; }
        }
        if (fly || swim) dipTime = 9;
        double speed = walks ? Math.hypot(body.vx - beltX, body.vz - beltZ) : 0, want = speed < .3 ? 0 : Math.min(1, speed / WALK), change = dt / BOB_FADE;
        bobbing += Math.max(-change, Math.min(change, want - bobbing));
        stride = bobbing < 1e-9 ? 0 : (stride + speed * dt) % (2 * BOB_STRIDE);
    }
    private boolean onSlope(World w) {
        double r = body.width / 2; int y = (int) Math.floor(body.y - .01);
        for (int by = y - 1; by <= y + 1; by++) for (int z = (int) Math.floor(body.z - r); z <= (int) Math.floor(body.z + r); z++) for (int x = (int) Math.floor(body.x - r); x <= (int) Math.floor(body.x + r); x++) if (Shapes.slope(w.shape(x, by, z))) return true;
        return false;
    }

    private boolean onLadder(World w) { return w.get((int) Math.floor(body.x), (int) Math.floor(body.y + .1), (int) Math.floor(body.z)) == Block.LADDER; }
    /** Speed on a ladder, the same at every frame rate: up when walking or jumping, holding on with down, else slowly down. */
    private static double climb(Wish wish, double vy) { return wish.down ? 0 : wish.forward > 0 || wish.jump ? CLIMB : Math.max(-CLIMB, vy); }

    void push(ToClient.Explosion e) {
        if (ghost) return;
        double dx = body.x - e.x(), dy = body.y + .9 - e.y(), dz = body.z - e.z(), d = Math.max(.6, Math.sqrt(dx * dx + dy * dy + dz * dz)), range = e.power() * 2.2;
        if (d > range) return;
        double f = 17 * (1 - d / range) / d;
        if (raft != null) { raft.body.vx += dx * f * .7; raft.body.vy += 3; raft.body.vz += dz * f * .7; return; }
        body.vx += dx * f; body.vy += dy * f + 4; body.vz += dz * f; body.onGround = false;
    }
}
