package jaffa.core.creature;

import jaffa.core.*;
import jaffa.core.creature.Paths.*;
import jaffa.core.creature.Species.Temper;
import java.util.*;

/**
 * One creature: a body and a few simple states. Call {@link #tick} 20 times a second, on the server. It never changes the world.
 * An attack always goes wind-up, strike, recovery; the wind-up is the warning, and the last third of it no longer turns.
 */
public final class Mind {
    public enum State { REST, WANDER, CHASE, WIND_UP, STRIKE, RECOVER, FLEE, RETURN }
    /** What others may want to show, play or act on. HIT comes at most once in a strike; the caller does the harm. */
    public enum Event { NONE, NOTICED, LOST, WIND_UP, HIT, MISSED }
    /** @param noise how many blocks away it can be heard: say 0 standing or sneaking, 5 walking, 10 running, 14 digging */
    public record Target(double x, double y, double z, double noise) {}

    static final int FORGET = 100, LEASH = 14, LOOK_AT = 600;
    private static final double DT = 1.0 / Rules.TICKS_PER_SECOND;
    public final Species species; public final Body body;
    /** Which way it looks: the angle whose sine is x and whose cosine is z. */
    public double facing;
    private final Random random; private final double homeX, homeY, homeZ;
    private State state = State.REST; private int left, think, unseen = FORGET; private boolean angry, struck;
    private double knownX, knownY, knownZ; private List<Cell> way = List.of(); private int next;

    public Mind(Species species, double x, double y, double z, long seed) {
        this.species = species; body = new Body(species.width, species.height); body.x = homeX = x; body.y = homeY = y; body.z = homeZ = z;
        random = new Random(seed); left = 20 + random.nextInt(60); think = random.nextInt(10); facing = random.nextDouble() * 2 * Math.PI;
    }
    public State state() { return state; }
    /** Ticks until the present state ends, where it has an end. For drawing a wind-up. */
    public int left() { return left; }

    /** @param t the nearest player, or null */
    public Event tick(World w, Target t) {
        if (w.chunkAt((int) Math.floor(body.x), (int) Math.floor(body.z)) == null) return Event.NONE;
        Paths paths = new Paths(w, species); boolean notices = t != null && notices(w, t); Event event = Event.NONE;
        if (notices) { knownX = t.x; knownY = t.y; knownZ = t.z; unseen = 0; } else if (unseen < FORGET) unseen++;
        if (think > 0) think--; if (left > 0) left--;
        double speed = 0;
        switch (state) {
            case REST, WANDER -> {
                if (notices && species.temper == Temper.SHY) { become(State.FLEE, 0); event = Event.NOTICED; }
                else if (notices && (angry || species.temper == Temper.HOSTILE || species.temper == Temper.GUARD)) { become(State.CHASE, 0); event = Event.NOTICED; }
                else if (state == State.WANDER) { speed = species.stroll; if (next >= way.size() || left == 0) become(State.REST, 40 + random.nextInt(80)); }
                else if (left == 0) { become(State.WANDER, 200); go(paths, species.temper == Temper.GUARD ? somewhere(paths, homeX, homeZ, 3) : somewhere(paths, body.x, body.z, 6), 1, 200); }
            }
            case CHASE -> {
                speed = species.run;
                if (species.temper == Temper.GUARD && fromHome() > LEASH) { unseen = FORGET; become(State.RETURN, 400); event = Event.LOST; }
                else if (unseen >= FORGET) { angry = false; become(State.REST, 40); event = Event.LOST; }
                else if (notices && inReach(w, t, .9)) { become(State.WIND_UP, species.windUp); event = Event.WIND_UP; speed = 0; }
                else if (think == 0) { boolean found = go(paths, new double[] { knownX, knownY, knownZ }, unseen > 0 ? 1 : species.reach * .7, LOOK_AT); think = found ? 8 : 20; }
            }
            case WIND_UP -> {
                if (notices && left > species.windUp / 3) face(t.x - body.x, t.z - body.z);
                if (left == 0) { become(State.STRIKE, species.strike); struck = false; }
            }
            case STRIKE -> {
                if (!struck && t != null && inReach(w, t, 1.1) && Math.abs(turn(t.x - body.x, t.z - body.z)) <= Math.toRadians(species.arc / 2)) { struck = true; event = Event.HIT; }
                if (left == 0) { if (!struck) event = Event.MISSED; become(State.RECOVER, species.recover); }
            }
            case RECOVER -> { if (left == 0) become(State.CHASE, 0); }
            case FLEE -> {
                speed = species.run;
                if (unseen >= FORGET) { become(State.REST, 60); event = Event.LOST; }
                else if (think == 0 && (next >= way.size() || unseen == 0)) { go(paths, away(paths), 1, LOOK_AT); think = 20; }
            }
            case RETURN -> {
                speed = species.stroll * 1.5; if (fromHome() < 1.5 || left == 0) become(State.REST, 40);
                else if (think == 0) { go(paths, new double[] { homeX, homeY, homeZ }, 1, LOOK_AT); think = 40; }
            }
        }
        move(w, paths, speed); return event;
    }

    /** It was hit from there. Peaceful creatures get angry; a heavy hit breaks the wind-up of those that stagger. */
    public void hurt(double fromX, double fromY, double fromZ, boolean heavy) {
        angry = true; unseen = 0; knownX = fromX; knownY = fromY; knownZ = fromZ;
        if (state == State.WIND_UP) { if (heavy && species.staggers) become(State.RECOVER, species.recover); }
        else if (state != State.STRIKE && state != State.RECOVER) become(species.temper == Temper.SHY ? State.FLEE : State.CHASE, 0);
    }

    private void become(State s, int ticks) { state = s; left = ticks; think = 0; if (s != State.STRIKE && s != State.RECOVER) { way = List.of(); next = 0; } }
    private double fromHome() { return Math.hypot(body.x - homeX, body.z - homeZ); }

    private boolean notices(World w, Target t) {
        double d = distance(t); if (d <= t.noise * species.hearing) return true;
        boolean busy = state != State.REST && state != State.WANDER && state != State.RETURN;
        return state != State.RETURN && d <= species.sight * (busy ? 1.5 : 1) && (busy || Math.abs(turn(t.x - body.x, t.z - body.z)) < 1.75) && clear(w, t);
    }
    private double distance(Target t) { return Math.hypot(Math.hypot(t.x - body.x, t.z - body.z), t.y - body.y); }
    private boolean inReach(World w, Target t, double share) {
        double up = t.y - body.y; return Math.hypot(t.x - body.x, t.z - body.z) <= species.reach * share && up > -Rules.PLAYER_HEIGHT - (species.move.flies() ? species.reach : .3) && up < species.height + (species.move.flies() ? species.reach : .5) && clear(w, t);
    }
    /** Nothing solid between its eyes and the middle of the target. Plants do not count. */
    private boolean clear(World w, Target t) {
        double ey = body.y + species.height * .8, dx = t.x - body.x, dy = t.y + .9 - ey, dz = t.z - body.z; int n = (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) * 5);
        for (int i = 0; i <= n; i++) { double k = n == 0 ? 0 : (double) i / n; if (w.get((int) Math.floor(body.x + dx * k), (int) Math.floor(ey + dy * k), (int) Math.floor(body.z + dz * k)).solid()) return false; }
        return true;
    }

    private boolean go(Paths p, double[] to, double near, int most) {
        if (to == null) { way = List.of(); next = 0; return false; }
        Path found = p.find(p.at(body.x, body.y, body.z), to[0], to[1], to[2], near, most); way = found.cells(); next = way.size() > 1 ? 1 : 0;
        if (way.isEmpty()) { Cell bank = p.bank(p.at(body.x, body.y, body.z)); if (bank != null) { way = List.of(bank); next = 0; } }
        return found.complete();
    }
    private double[] somewhere(Paths p, double x, double z, int range) {
        for (int i = 0; i < 8; i++) {
            Cell c = p.at(x + random.nextInt(2 * range + 1) - range, body.y, z + random.nextInt(2 * range + 1) - range);
            for (int dy : new int[] { 0, 1, -1, 2, -2, -3 }) if (p.stands(c.x(), c.y() + dy, c.z())) return new double[] { p.middleX(c), c.y() + dy, p.middleZ(c) };
        }
        return null;
    }
    /** The best of a few places on the far side of what it fears. */
    private double[] away(Paths p) {
        double dx = body.x - knownX, dz = body.z - knownZ, d = Math.max(.1, Math.hypot(dx, dz)); double[] best = null; double far = 0;
        for (int i = 0; i < 6; i++) {
            double[] c = somewhere(p, body.x + dx / d * 7, body.z + dz / d * 7, 5); if (c == null) continue;
            double much = Math.hypot(c[0] - knownX, c[2] - knownZ); if (much > far) { far = much; best = c; }
        }
        return best;
    }

    private double turn(double dx, double dz) { double a = Math.atan2(dx, dz) - facing; return Math.atan2(Math.sin(a), Math.cos(a)); }
    /** Turns a quarter circle in a quarter of a second. */
    private void face(double dx, double dz) { if (Math.hypot(dx, dz) > .05) facing += Math.max(-.32, Math.min(.32, turn(dx, dz))); }

    private void move(World w, Paths p, double speed) {
        double vx = 0, vz = 0, vy = 0; boolean flies = species.move.flies(), climbing = false; Cell at = p.at(body.x, body.y, body.z);
        if (state == State.STRIKE && species.lunge > 0) {
            vx = Math.sin(facing) * species.lunge; vz = Math.cos(facing) * species.lunge;
            Cell ahead = p.at(body.x + vx * .15, body.y, body.z + vz * .15); if (species.move.only() != null && !p.stands(ahead.x(), ahead.y(), ahead.z())) vx = vz = body.vx = body.vz = 0; // it cannot live there
        }
        else if (speed > 0 && next < way.size()) {
            Cell c = way.get(next); double dx = p.middleX(c) - body.x, dz = p.middleZ(c) - body.z, d = Math.hypot(dx, dz), up = c.y() - body.y;
            if (d < .2 && Math.abs(up) < (flies ? .2 : .3) && (flies || body.onGround || p.clings(at.x(), at.y(), at.z()))) { if (++next < way.size()) { c = way.get(next); dx = p.middleX(c) - body.x; dz = p.middleZ(c) - body.z; d = Math.hypot(dx, dz); up = c.y() - body.y; } else { d = 0; up = 0; } }
            double pace = Math.min(speed, d / DT); if (d > 1e-6) { vx = dx / d * pace; vz = dz / d * pace; }
            if (d > .3) face(dx, dz);
            climbing = !flies && (up > .02 || !body.onGround) && p.clings(at.x(), at.y(), at.z());
            if (climbing && d > .3) up += .3; // over the edge, not just up to it
            if (flies || climbing) vy = Math.max(-1, Math.min(1, up / DT / speed)) * speed * (flies ? 1 : .6);
            else if (up > .5 && body.onGround) { body.vy = Math.sqrt(2 * Rules.GRAVITY * (up + .35)); }
        }
        double grip = flies ? .3 : body.onGround || climbing ? .6 : .35; // a push from a hit is felt for a moment
        body.vx += (vx - body.vx) * grip; body.vz += (vz - body.vz) * grip;
        boolean wet = w.get((int) Math.floor(body.x), (int) Math.floor(body.y + Math.min(.6, species.height / 2)), (int) Math.floor(body.z)).liquid();
        if (flies || climbing) body.vy = vy; else if (wet) body.vy += (2.5 - body.vy) * .3; else body.vy = Math.max(-55, body.vy - Rules.GRAVITY * DT);
        double wx = body.vx, wz = body.vz; body.move(w, DT);
        if (wet && !flies && (body.vx != wx || body.vz != wz)) body.vy = 7; // out onto the bank, as a player does
    }
}
