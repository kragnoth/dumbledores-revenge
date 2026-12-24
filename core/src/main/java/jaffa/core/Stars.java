package jaffa.core;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Falling stars: when one comes, where it may land, the crater it digs and how its stones cool.
 * A star only ever lands where no player has changed anything, and where nothing the land itself built stands.
 */
public final class Stars {
    /** Ticks from the first glimpse to the impact, and how long smoke stands over the spot. */
    public static final int FLIGHT = 5 * Rules.TICKS_PER_SECOND, SMOKE = 10 * 60 * Rules.TICKS_PER_SECOND;
    /** The crater is this far from the middle to the edge, and this deep. */
    static final double REACH = 4.5, DEEP = 3.2;
    private static final int MINUTE = 60 * Rules.TICKS_PER_SECOND, NEAR = 120, FAR = 250, ALONE = 80, MARGIN = 40, HOME = 64, LOOKS = 100;
    /** A crater and the bare ground it needs round it, in blocks from the middle. */
    public static final int ROOM = 7;
    /** Where the stones lie, in the order they are laid: a flat heap, then a smaller layer on top. */
    private static final int[][] HEAP = {{0, 0, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {1, 0, 1}, {-1, 0, -1}, {1, 1, 0}, {-1, 0, 1}, {0, 1, -1}, {1, 0, -1}};
    public static final int FEWEST = 6, MOST = HEAP.length;

    /** What a star needs from the server. */
    public interface Land {
        /** Whether players or an earlier star changed anything in this chunk, now or in the past. */
        boolean touched(int cx, int cz);
        /** The world, loaded at least as far as a crater at this spot reaches. */
        World around(int x, int z);
        void set(int x, int y, int z, Block b);
    }
    /** @param y the ground before it was hit @param from the way it comes from, in radians @param lands the moment of impact */
    record Star(int id, int x, int y, int z, double from, long lands, boolean landed) {}
    private record Stone(int x, int y, int z, long cold) {}

    /** Ticks this world has run. Stones cool by this, so neither /time nor a pause of the game changes how long it takes. */
    private long now, next = -1;
    private boolean on = true; private int id = 1, looks;
    private final List<Star> stars = new ArrayList<>();
    private final List<Stone> stones = new ArrayList<>();
    private final List<ToClient.Star> news = new ArrayList<>();

    /** One tick further. Returns what the players should hear of. */
    public List<ToClient.Star> tick(Random r, List<double[]> players, Terrain t, Land land) {
        now++;
        if (next < 0) next = now + pause(r);
        if (on && now >= next && !players.isEmpty()) {
            // One close look in a tick, so that making new land never holds up the game.
            double[] p = players.get(r.nextInt(players.size()));
            if (call(r, p[0], p[1], players, t, land, 1) != null) { next = now + pause(r); looks = 0; } else if (++looks >= LOOKS) { next = now + MINUTE; looks = 0; }
        }
        for (ListIterator<Star> it = stars.listIterator(); it.hasNext(); ) {
            Star s = it.next();
            if (!s.landed && now >= s.lands) {
                // Someone may have got there first. Then it burns up on the way.
                if (!free(s.x, s.z, players, t, land) || ground(land.around(s.x, s.z), t, s.x, s.z) != s.y) { it.remove(); continue; }
                Star hit = new Star(s.id, s.x, s.y, s.z, s.from, s.lands, true); it.set(hit); strike(r, hit, land); news.add(message(hit));
            } else if (s.landed && now > s.lands + SMOKE) it.remove();
        }
        if (now % 10 == 0) for (Iterator<Stone> it = stones.iterator(); it.hasNext(); ) {
            Stone s = it.next(); if (now < s.cold) continue;
            it.remove(); if (land.around(s.x, s.z).get(s.x, s.y, s.z) == Block.HOT_METEOR) land.set(s.x, s.y, s.z, Block.METEOR);
        }
        List<ToClient.Star> out = List.copyOf(news); news.clear(); return out;
    }
    private static long pause(Random r) { return (40 + r.nextInt(21)) * (long) MINUTE; }

    /** Sends one down somewhere around this spot, or returns null if no place will do. Looks closely, which may mean making new land, only so many times. */
    private Star call(Random r, double px, double pz, List<double[]> players, Terrain t, Land land, int closely) {
        for (int i = 0; i < 300 && closely > 0; i++) {
            double a = r.nextDouble() * 2 * Math.PI, d = NEAR + 1 + r.nextDouble() * (FAR - NEAR - 2); int x = (int) Math.floor(px + Math.cos(a) * d), z = (int) Math.floor(pz + Math.sin(a) * d);
            if (!level(t, x, z) || !free(x, z, players, t, land)) continue;
            closely--; int y = ground(land.around(x, z), t, x, z); if (y < 0) continue;
            Star s = new Star(id++, x, y, z, r.nextDouble() * 2 * Math.PI, now + FLIGHT, false); stars.add(s); news.add(message(s)); return s;
        }
        return null;
    }
    /** A quick look at the shape of the land: dry, and not too steep. */
    private static boolean level(Terrain t, int x, int z) {
        int h = t.height(x, z); if (h < Terrain.SEA + 5 || h > Chunk.HEIGHT - 30) return false;
        for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; if (Math.abs(t.height(x + (int) Math.round(Math.cos(a) * 6), z + (int) Math.round(Math.sin(a) * 6)) - h) > 2) return false; }
        return true;
    }
    /** Nobody's land: nothing changed in the chunk or its neighbours, no player close, no landmark near, and not where everyone starts. */
    static boolean free(int x, int z, List<double[]> players, Terrain t, Land land) {
        if (Math.hypot(x, z) < HOME) return false;
        for (double[] p : players) if (Math.hypot(p[0] - x, p[1] - z) < ALONE) return false;
        for (int cz = -1; cz <= 1; cz++) for (int cx = -1; cx <= 1; cx++) if (land.touched((x >> 4) + cx, (z >> 4) + cz)) return false;
        // Looks both at the ground and at the height where islands float.
        for (int d = 0; d <= MARGIN; d += 10) for (int i = 0; i < (d == 0 ? 1 : 12); i++) { double a = i * Math.PI / 6; if (t.at(x + (int) (Math.cos(a) * d), 100, z + (int) (Math.sin(a) * d)) != null) return false; }
        // Ruins and their chests count as touched once their land is loaded, and then the star that was promised would never come down.
        int x0 = (x >> 4) - 1 << 4, z0 = (z >> 4) - 1 << 4; return t.ruins.in(x0, z0, x0 + 47, z0 + 47, 0).isEmpty() && !t.works.near(x0, z0, x0 + 47, z0 + 47);
    }
    /** Height of the top ground block if a crater fits here: bare, dry ground with firm rock or soil under it, or -1. */
    static int ground(World w, Terrain t, int x, int z) {
        int y = t.height(x, z);
        for (int dz = -ROOM; dz <= ROOM; dz++) for (int dx = -ROOM; dx <= ROOM; dx++) {
            double d = Math.hypot(dx, dz); if (d > ROOM) continue;
            int h = t.height(x + dx, z + dz); if (d <= REACH + 1 && Math.abs(h - y) > 2) return -1;
            for (int up = h + 1; up < Chunk.HEIGHT; up++) { Block b = w.get(x + dx, up, z + dz); if (b.solid() || b.liquid()) return -1; } // no trees, no water
            if (d <= REACH + 1) for (int down = Math.min(h, y - 6); down <= h; down++) { Block b = w.get(x + dx, down, z + dz); if (!b.opaque() || b == Block.BEDROCK) return -1; } // no caves
        }
        return y;
    }
    private void strike(Random r, Star s, Land land) {
        World w = land.around(s.x, s.z);
        for (int dz = -5; dz <= 5; dz++) for (int dx = -5; dx <= 5; dx++) {
            double k = Math.hypot(dx, dz) / REACH; if (k >= 1) continue;
            int floor = s.y - (int) Math.round(DEEP * (1 - k * k)), x = s.x + dx, z = s.z + dz;
            for (int y = s.y + 4; y > floor; y--) if (w.get(x, y, z) != Block.AIR) land.set(x, y, z, Block.AIR);
            // What is left is firm, and burnt in the middle.
            Block under = w.get(x, floor, z); if (under != Block.AIR && (k < .45 || r.nextDouble() < .8 - k)) land.set(x, floor, z, Block.BASALT); else if (under.loose()) land.set(x, floor, z, Block.SANDSTONE);
        }
        int floor = s.y - (int) Math.round(DEEP), n = FEWEST + r.nextInt(MOST - FEWEST + 1);
        for (int i = 0; i < n; i++) {
            int x = s.x + HEAP[i][0], y = floor + 1 + HEAP[i][1], z = s.z + HEAP[i][2]; land.set(x, y, z, Block.HOT_METEOR);
            stones.add(new Stone(x, y, z, now + 4 * MINUTE + r.nextInt(3 * MINUTE)));
        }
    }

    /** Whether a glowing stone there will still cool by itself. */
    public boolean cooling(int x, int y, int z) { for (Stone s : stones) if (s.x == x && s.y == y && s.z == z) return true; return false; }
    private ToClient.Star message(Star s) { return new ToClient.Star(s.id, s.x, s.y, s.z, s.from, (now - s.lands + FLIGHT) / (double) Rules.TICKS_PER_SECOND, s.landed); }
    /** For someone who joins: all that is still to be seen. */
    public List<ToClient.Star> messages() { return stars.stream().map(this::message).toList(); }

    /** Runs /star for someone standing there. Returns the answer. */
    public String command(String[] w, Random r, double x, double z, List<double[]> players, Terrain t, Land land) {
        switch (w.length > 1 ? w[1].toLowerCase(Locale.ROOT) : "") {
            case "on" -> { on = true; return "Stars may fall."; }
            case "off" -> { on = false; return "No more stars fall by themselves."; }
            case "" -> {
                Star s = call(r, x, z, players, t, land, 30); if (s == null) return "There is no untouched, open ground near enough for a star.";
                String[] way = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
                return "Look up! A star falls " + Math.round(Math.hypot(s.x - x, s.z - z)) + " blocks to the " + way[Math.floorMod((int) Math.round(Math.atan2(s.x - x, z - s.z) / (Math.PI / 4)), 8)] + ".";
            }
            default -> throw new NumberFormatException(w[1]);
        }
    }

    public void save(Properties p) {
        p.setProperty("stars.now", "" + now); p.setProperty("stars.next", "" + next); p.setProperty("stars.on", "" + on); p.setProperty("stars.id", "" + id);
        p.setProperty("stars.seen", stars.stream().map(s -> s.id + " " + s.x + " " + s.y + " " + s.z + " " + s.from + " " + s.lands + " " + s.landed).collect(Collectors.joining(";")));
        p.setProperty("stars.stones", stones.stream().map(s -> s.x + " " + s.y + " " + s.z + " " + s.cold).collect(Collectors.joining(";")));
    }
    public void load(Properties p) {
        now = Long.parseLong(p.getProperty("stars.now", "0")); next = Long.parseLong(p.getProperty("stars.next", "-1")); on = Boolean.parseBoolean(p.getProperty("stars.on", "true")); id = Integer.parseInt(p.getProperty("stars.id", "1")); stars.clear(); stones.clear();
        for (String s : p.getProperty("stars.seen", "").split(";")) if (!s.isBlank()) { String[] v = s.split(" "); stars.add(new Star(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3]), Double.parseDouble(v[4]), Long.parseLong(v[5]), Boolean.parseBoolean(v[6]))); }
        for (String s : p.getProperty("stars.stones", "").split(";")) if (!s.isBlank()) { String[] v = s.split(" "); stones.add(new Stone(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2]), Long.parseLong(v[3]))); }
    }
}
