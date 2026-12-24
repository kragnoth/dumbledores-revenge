package jaffa.core.creature;

import jaffa.core.*;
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
    public final Species species; public final Body body;
    /** Its legs. */
    public final Walker legs;
    private final Random random; private final double homeX, homeY, homeZ;
    private State state = State.REST; private int left, think, unseen = FORGET; private boolean angry, struck;
    private double knownX, knownY, knownZ;

    public Mind(Species species, double x, double y, double z, long seed) {
        this.species = species; legs = new Walker(species.width, species.height, species.move); body = legs.body; body.x = homeX = x; body.y = homeY = y; body.z = homeZ = z;
        random = new Random(seed); left = 20 + random.nextInt(60); think = random.nextInt(10); legs.facing = random.nextDouble() * 2 * Math.PI;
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
                else if (state == State.WANDER) { speed = species.stroll; if (legs.arrived() || left == 0) become(State.REST, 40 + random.nextInt(80)); }
                else if (left == 0) { become(State.WANDER, 200); legs.go(paths, species.temper == Temper.GUARD ? legs.somewhere(paths, random, homeX, homeZ, 3) : legs.somewhere(paths, random, body.x, body.z, 6), 1, 200); }
            }
            case CHASE -> {
                speed = species.run;
                if (species.temper == Temper.GUARD && fromHome() > LEASH) { unseen = FORGET; become(State.RETURN, 400); event = Event.LOST; }
                else if (unseen >= FORGET) { angry = false; become(State.REST, 40); event = Event.LOST; }
                else if (notices && inReach(w, t, .9)) { become(State.WIND_UP, species.windUp); event = Event.WIND_UP; speed = 0; }
                else if (think == 0) { boolean found = legs.go(paths, new double[] { knownX, knownY, knownZ }, unseen > 0 ? 1 : species.reach * .7, LOOK_AT); think = found ? 8 : 20; }
            }
            case WIND_UP -> {
                if (notices && left > species.windUp / 3) legs.face(t.x - body.x, t.z - body.z);
                if (left == 0) { become(State.STRIKE, species.strike); struck = false; }
            }
            case STRIKE -> {
                if (!struck && t != null && inReach(w, t, 1.1) && Math.abs(legs.turn(t.x - body.x, t.z - body.z)) <= Math.toRadians(species.arc / 2)) { struck = true; event = Event.HIT; }
                if (left == 0) { if (!struck) event = Event.MISSED; become(State.RECOVER, species.recover); }
            }
            case RECOVER -> { if (left == 0) become(State.CHASE, 0); }
            case FLEE -> {
                speed = species.run;
                if (unseen >= FORGET) { become(State.REST, 60); event = Event.LOST; }
                else if (think == 0 && (legs.arrived() || unseen == 0)) { legs.go(paths, legs.away(paths, random, knownX, knownZ), 1, LOOK_AT); think = 20; }
            }
            case RETURN -> {
                speed = species.stroll * 1.5; if (fromHome() < 1.5 || left == 0) become(State.REST, 40);
                else if (think == 0) { legs.go(paths, new double[] { homeX, homeY, homeZ }, 1, LOOK_AT); think = 40; }
            }
        }
        legs.move(w, paths, speed, state == State.STRIKE ? species.lunge : 0); return event;
    }

    /** It was hit from there. Peaceful creatures get angry; a heavy hit breaks the wind-up of those that stagger. */
    public void hurt(double fromX, double fromY, double fromZ, boolean heavy) {
        angry = true; unseen = 0; knownX = fromX; knownY = fromY; knownZ = fromZ;
        if (state == State.WIND_UP) { if (heavy && species.staggers) become(State.RECOVER, species.recover); }
        else if (state != State.STRIKE && state != State.RECOVER) become(species.temper == Temper.SHY ? State.FLEE : State.CHASE, 0);
    }

    private void become(State s, int ticks) { state = s; left = ticks; think = 0; if (s != State.STRIKE && s != State.RECOVER) legs.stop(); }
    private double fromHome() { return Math.hypot(body.x - homeX, body.z - homeZ); }

    private boolean notices(World w, Target t) {
        double d = distance(t); if (d <= t.noise * species.hearing) return true;
        boolean busy = state != State.REST && state != State.WANDER && state != State.RETURN;
        return state != State.RETURN && d <= species.sight * (busy ? 1.5 : 1) && (busy || Math.abs(legs.turn(t.x - body.x, t.z - body.z)) < 1.75) && clear(w, t);
    }
    private double distance(Target t) { return Math.hypot(Math.hypot(t.x - body.x, t.z - body.z), t.y - body.y); }
    private boolean inReach(World w, Target t, double share) {
        double up = t.y - body.y; return Math.hypot(t.x - body.x, t.z - body.z) <= species.reach * share && up > -Rules.PLAYER_HEIGHT - (species.move.flies() ? species.reach : .3) && up < species.height + (species.move.flies() ? species.reach : .5) && clear(w, t);
    }
    /** Only what a shaped block really fills: something small on a slope or a slab has its eyes in the same cell. */
    private static boolean solid(World w, double x, double y, double z) {
        int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z); if (!w.get(bx, by, bz).solid()) return false;
        int s = w.shape(bx, by, bz); return s == 0 || Shapes.inside(s, x - bx, y - by, z - bz);
    }
    /** Nothing solid between its eyes and the middle of the target. Plants do not count. */
    private boolean clear(World w, Target t) {
        double ey = body.y + species.height * .8, dx = t.x - body.x, dy = t.y + .9 - ey, dz = t.z - body.z; int n = (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) * 5);
        for (int i = 0; i <= n; i++) { double k = n == 0 ? 0 : (double) i / n; if (solid(w, body.x + dx * k, ey + dy * k, body.z + dz * k)) return false; }
        return true;
    }
}
