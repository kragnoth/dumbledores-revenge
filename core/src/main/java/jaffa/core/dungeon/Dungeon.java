package jaffa.core.dungeon;

import jaffa.core.*;
import java.util.*;

/**
 * One generated dungeon, worked out from its {@link Site} alone and never changed afterwards, so it is the same whichever chunk asks first.
 * Floors are 5 x 5 cells of 12 x 12 x 8 blocks. Everything before the locked gate of floor n is zone n - 1; the stairs down and the next floor are zone n.
 * Some blocks do not exist yet. Until they do: spikes are dead bushes, key stands and the altar are runes, the heart is a meteor, a light is a glowing
 * block on a stone, and plates and guards are only listed in {@link #features()}.
 */
public final class Dungeon {
    public static final int GRID = 5, CELL = 12, FLOOR = 8, REACH = GRID * CELL / 2, MAX_FLOORS = 5, MAX_DANGER = 8, ALTAR_FLOOR = 3;
    private static final int SIZE = GRID * CELL, ROOF = 5, LOWEST = 3, TRIES = 200;

    /** @param ground height of the highest ground block over the dungeon @param tier 0 near home to 3 far away */
    public record Site(int x, int z, int ground, Theme theme, int floors, int tier, long seed) {
        public Site {
            if (floors < 1 || floors > floorsUnder(ground)) throw new IllegalArgumentException(floors + " floors do not fit under " + ground);
            if (tier < 0 || tier > 3) throw new IllegalArgumentException("tier " + tier);
            if (ground >= Chunk.HEIGHT - 4) throw new IllegalArgumentException("ground " + ground);
        }
    }
    /** How many floors fit between the bedrock and a roof of five blocks. */
    public static int floorsUnder(int ground) { return Math.max(0, Math.min(MAX_FLOORS, (ground - ROOF - LOWEST + 1) / FLOOR)); }

    public enum Role { ENTRY, LANDING, ROOM, BRANCH, KEY, TREASURE, ALTAR, SECRET, STAIR, HEART }
    /** @param floor 1 at the top @param cx cell from the west, 0 to 4 @param cz cell from the north @param zone how many gates must be open to get here */
    public record Room(int id, int floor, int cx, int cz, int zone, Role role, RoomSet.Layout layout, int turn) {}
    public enum Kind { DOOR, GATE, WEAK, STAIRS }
    /** Two rooms with a way between them. For a gate, {@code b} is the room behind it. */
    public record Join(int a, int b, Kind kind) {}
    public enum What { CHEST, KEY, PLATE, SPIKES, DART, GUARD, ALTAR, HEART, LOOSE_SAND, TNT, CRUMBLING, BELT, /** what turns a gate, in the room before it */ SPINDLE, /** a peg drum */ DRUM }
    /** Something that has to be brought to life. dx and dz tell where a dart flies or a belt runs, else 0. For sand the place is that of its support. */
    public record Feature(What what, int x, int y, int z, int dx, int dz, int room) {}
    /** Both corners belong to the box. */
    public record Box(int x0, int y0, int z0, int x1, int y1, int z1) {
        public boolean has(int x, int y, int z) { return x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1; }
    }

    private final Site site; private final List<Room> rooms; private final List<Join> joins; private final List<Feature> features = new ArrayList<>(); private final List<Box> gates = new ArrayList<>();
    private final Room[] cells; private final int x0, z0, bottom, mouthY, sky, high;
    /** Block id + 1, or 0 where the land stays as it is. */
    private final byte[] blocks; private final BitSet shell = new BitSet();
    private final Map<Integer, Integer> shapes = new HashMap<>(); /** x, y, z, block and axis of what can turn */ private final List<int[]> machines = new ArrayList<>();

    private Dungeon(Site site, List<Room> rooms, List<Join> joins, int mouthY, int sky) {
        this.site = site; this.rooms = List.copyOf(rooms); this.joins = List.copyOf(joins); this.mouthY = mouthY; this.sky = Math.max(mouthY + 3, sky);
        x0 = site.x - REACH; z0 = site.z - REACH; bottom = y0(site.floors); high = this.sky + 1 - bottom;
        cells = new Room[site.floors * GRID * GRID]; for (Room r : rooms) cells[cell(r.floor, r.cx, r.cz)] = r;
        blocks = new byte[SIZE * SIZE * high]; draw();
    }

    // ---- planning ----

    public static Dungeon plan(Site site) { return plan(site, RoomSet.of(site.theme)); }
    public static Dungeon plan(Site site, RoomSet set) {
        Planner p = layout(site, set); if (p == null) throw new IllegalStateException("no layout for " + site);
        return new Dungeon(site, p.rooms, p.joins, site.ground, 0);
    }
    /** The rooms depend on theme, floors and seed, not on the height of the land. */
    private static Planner layout(Site site, RoomSet set) {
        Random random = new Random(site.seed * 0x9E3779B97F4A7C15L + site.floors);
        for (int i = 0; i < TRIES; i++) { Planner p = new Planner(site, set, random); if (p.run()) return p; }
        return null;
    }

    /**
     * The dungeon that belongs under a landmark, fitted to the land: no room comes nearer to the surface than the roof is thick, and the stairs end level with the land at their mouth.
     * Null where there is none: no theme, too little land, or under the sea, which has to wait for a wall round the mouth. Never throws, and only asks for heights, so it may be called while land is made.
     * @param most floors wanted; there are fewer where the land is low
     */
    public static Dungeon under(Terrain land, Landmark mark, int most, int tier) {
        Theme theme = mark.kind() == null ? null : Theme.under(mark.kind()); if (theme == null || theme == Theme.UNDERCROFT || theme == Theme.ROOT_CELLAR) return null;
        int[][] known = new int[SIZE][];
        for (int floors = Math.min(MAX_FLOORS, most); floors > 0; floors--) for (int spot = 0; spot < SPOTS; spot++) {
            // Where the mouth would open into water or lava, or into the landmark itself, another layout puts it elsewhere.
            long seed = mark.seed() + spot * 0x5DEECE66DL;
            Planner p = layout(new Site(mark.x(), mark.z(), LOWEST + ROOF - 1 + FLOOR * floors, theme, floors, Math.max(0, Math.min(3, tier)), seed), RoomSet.of(theme)); if (p == null) continue;
            Room entry = p.rooms.getFirst(); if (!dry(land, mark, entry)) continue;
            // Lower floors may lie under lower land, by as much as they are deeper.
            int low = Chunk.HEIGHT - 5;
            for (Room r : p.rooms) for (int x = 0; x < CELL; x++) for (int z = 0; z < CELL; z++) low = Math.min(low, height(land, mark, known, r.cx * CELL + x, r.cz * CELL + z) + FLOOR * (r.floor - 1));
            if (floorsUnder(low) < floors) continue;
            Site site = new Site(mark.x(), mark.z(), low, theme, floors, p.site.tier, seed);
            // Level with the lowest land beside the mouth, corners apart, so that there is a way in, and open to the sky up to the highest.
            int beside = Chunk.HEIGHT, top = 0;
            for (int i = 4; i <= 10; i++) for (int k = -1; k <= 5; k++) { int[] s = spot(entry, i, k); int h = height(land, mark, known, entry.cx * CELL + 1 + s[0], entry.cz * CELL + 1 + s[1]); top = Math.max(top, h); if ((i == 4 || i == 10) != (k == -1 || k == 5)) beside = Math.min(beside, h); }
            if (beside < low - ROOF + 4 || Math.max(beside, top) >= Chunk.HEIGHT - 4) continue;
            return new Dungeon(site, p.rooms, p.joins, beside, top + 2);
        }
        return null;
    }
    private static final int SPOTS = 12;
    /** Whether the mouth of this entry and two blocks round it are free of liquids and of what stands or lies in the middle of a small landmark. */
    private static boolean dry(Terrain land, Landmark mark, Room entry) {
        boolean small = mark.kind().radius < 15;
        for (int i = 3; i <= 11; i++) for (int k = -2; k <= 6; k++) {
            int[] s = spot(entry, i, k); int x = mark.x() - REACH + entry.cx * CELL + 1 + s[0], z = mark.z() - REACH + entry.cz * CELL + 1 + s[1];
            if (small && Math.hypot(x - mark.x(), z - mark.z()) <= (mark.kind() == Landmark.Kind.OIL_SEEP ? 15 : mark.kind().radius) || land.wet(x, z)) return false;
        }
        return true;
    }
    private static int height(Terrain land, Landmark mark, int[][] known, int x, int z) {
        if (known[x] == null) { known[x] = new int[SIZE]; Arrays.fill(known[x], -1); }
        return known[x][z] >= 0 ? known[x][z] : (known[x][z] = land.height(mark.x() - REACH + x, mark.z() - REACH + z));
    }
    /** The same dungeon with its entrance ending at another height, for land that is not level. */
    public Dungeon withMouth(int y) {
        if (y < roof() + 4 || y >= Chunk.HEIGHT - 4) throw new IllegalArgumentException("mouth at " + y);
        return y == mouthY ? this : new Dungeon(site, rooms, joins, y, 0);
    }

    private static final class Planner {
        final Site site; final RoomSet set; final Random random; final List<Room> rooms = new ArrayList<>(); final List<Join> joins = new ArrayList<>(); Room[][] grid;
        Planner(Site site, RoomSet set, Random random) { this.site = site; this.set = set; this.random = random; }

        boolean run() {
            int x, z; do { x = random.nextInt(GRID); z = random.nextInt(GRID); } while (core(x, z));
            int turn = random.nextInt(8); Room above = null;
            for (int floor = 1; floor <= site.floors; floor++) {
                grid = new Room[GRID][GRID];
                Room start = add(floor, x, z, floor - 1, floor == 1 ? Role.ENTRY : Role.LANDING, turn);
                if (above != null) joins.add(new Join(above.id, start.id, Kind.STAIRS));
                // The way that must be walked, ending behind the gate.
                List<Room> open = new ArrayList<>(List.of(start)); int length = 4 + random.nextInt(3); turn = random.nextInt(8);
                for (int i = 1; i < length; i++) {
                    Room last = open.getLast(); int[] at = free(last); if (at == null) return false;
                    boolean end = i == length - 1;
                    Room r = add(floor, at[0], at[1], end ? floor : floor - 1, !end ? Role.ROOM : floor == site.floors ? Role.HEART : Role.STAIR, turn);
                    joins.add(new Join(last.id, r.id, end ? Kind.GATE : Kind.DOOR));
                    if (end) { above = r; x = r.cx; z = r.cz; } else open.add(r);
                }
                if (!sides(floor, open)) return false;
            }
            return true;
        }
        /** Side rooms with the key and the treasure, secrets, and extra ways between neighbours. None of them passes the gate. */
        private boolean sides(int floor, List<Room> open) {
            int way = open.size(), want = 3 + random.nextInt(3); Set<Integer> parents = new HashSet<>();
            for (int i = 0; i < 40 && open.size() < way + want; i++) {
                Room from = open.get(random.nextInt(open.size())); int[] at = free(from); if (at == null) continue;
                Room r = add(floor, at[0], at[1], floor - 1, Role.BRANCH, 0); joins.add(new Join(from.id, r.id, Kind.DOOR)); parents.add(from.id); open.add(r);
            }
            if (open.size() < way + 3) return false;
            Map<Integer, Integer> far = steps(open.getFirst().id); List<Room> ends = new ArrayList<>();
            for (Room r : open.subList(way, open.size())) if (!parents.contains(r.id)) ends.add(r);
            Room key = Collections.max(ends, Comparator.comparingInt(r -> far.get(r.id))), altar = null;
            if (floor == ALTAR_FLOOR) { List<Room> can = new ArrayList<>(open.subList(way, open.size())); can.remove(key); altar = can.get(random.nextInt(can.size())); }
            // Every floor has something to find in the open, even where all dead ends are taken.
            Room rich = null; for (Room r : open.subList(way, open.size())) if (r != key && r != altar) { if (ends.contains(r)) { rich = null; break; } if (rich == null) rich = r; }
            for (Room r : List.copyOf(open.subList(way, open.size()))) { Role role = r == key ? Role.KEY : r == altar ? Role.ALTAR : r == rich || ends.contains(r) ? Role.TREASURE : Role.BRANCH; open.set(open.indexOf(r), change(r, role)); }
            int secrets = 1 + random.nextInt(2), made = 0;
            for (int i = 0; i < 40 && made < secrets; i++) {
                Room from = open.get(random.nextInt(open.size())); int[] at = free(from); if (at == null) continue;
                joins.add(new Join(from.id, add(floor, at[0], at[1], floor - 1, Role.SECRET, 0).id, Kind.WEAK)); made++;
            }
            if (made == 0) return false;
            for (Room a : open) for (int s = 0; s < 2; s++) {
                int nx = a.cx + RoomSet.SIDES[s][0], nz = a.cz + RoomSet.SIDES[s][1]; Room b = nx < GRID && nz < GRID ? grid[nx][nz] : null;
                if (b == null || b.zone != a.zone || b.role == Role.SECRET || joined(a, b)) continue;
                double roll = random.nextDouble(); if (roll < .4) joins.add(new Join(a.id, b.id, roll < .2 ? Kind.DOOR : Kind.WEAK));
            }
            for (Room r : List.copyOf(rooms)) if (r.floor == floor) furnish(r);
            return true;
        }
        /** Picks what the room looks like: something not yet seen on this floor if possible. */
        private void furnish(Room r) {
            RoomSet.Role role = switch (r.role) { case ENTRY, LANDING -> RoomSet.Role.LANDING; case SECRET -> RoomSet.Role.TREASURE; default -> RoomSet.Role.valueOf(r.role.name()); };
            List<RoomSet.Layout> can = new ArrayList<>(); for (RoomSet.Layout l : set.all()) if (l.roles().contains(role) && l.min() <= r.floor) can.add(l);
            List<RoomSet.Layout> fresh = new ArrayList<>(can); for (Room o : rooms) if (o.floor == r.floor && o.layout != null) fresh.remove(o.layout);
            if (!fresh.isEmpty()) can = fresh;
            int total = 0; for (RoomSet.Layout l : can) total += l.weight();
            int roll = random.nextInt(total); RoomSet.Layout pick = null; for (RoomSet.Layout l : can) if ((roll -= l.weight()) < 0) { pick = l; break; }
            // The stairs and the well above them were given the same turn already.
            boolean fixed = role == RoomSet.Role.LANDING || role == RoomSet.Role.STAIR;
            put(new Room(r.id, r.floor, r.cx, r.cz, r.zone, r.role, pick, fixed ? r.turn : random.nextInt(8)));
        }
        private boolean core(int x, int z) { return site.theme.hollowCore() && x == GRID / 2 && z == GRID / 2; }
        private Room add(int floor, int x, int z, int zone, Role role, int turn) { Room r = new Room(rooms.size(), floor, x, z, zone, role, null, turn); rooms.add(r); grid[x][z] = r; return r; }
        private Room change(Room r, Role role) { Room n = new Room(r.id, r.floor, r.cx, r.cz, r.zone, role, r.layout, r.turn); put(n); return n; }
        private void put(Room r) { rooms.set(r.id, r); grid[r.cx][r.cz] = r; }
        private int[] free(Room from) {
            int first = random.nextInt(4);
            for (int i = 0; i < 4; i++) { int[] s = RoomSet.SIDES[(first + i) % 4]; int x = from.cx + s[0], z = from.cz + s[1]; if (x >= 0 && z >= 0 && x < GRID && z < GRID && grid[x][z] == null && !core(x, z)) return new int[]{x, z}; }
            return null;
        }
        private boolean joined(Room a, Room b) { for (Join j : joins) if (j.a == a.id && j.b == b.id || j.a == b.id && j.b == a.id) return true; return false; }
        private Map<Integer, Integer> steps(int from) {
            Map<Integer, Integer> d = new HashMap<>(Map.of(from, 0)); Deque<Integer> todo = new ArrayDeque<>(List.of(from));
            while (!todo.isEmpty()) { int a = todo.poll(); for (Join j : joins) { int b = j.a == a ? j.b : j.b == a ? j.a : -1; if (b >= 0 && !d.containsKey(b)) { d.put(b, d.get(a) + 1); todo.add(b); } } }
            return d;
        }
    }

    // ---- drawing ----

    private int y0(int floor) { return site.ground - ROOF - FLOOR * floor + 1; }
    /** Highest block of the shell of the first floor. */
    private int roof() { return site.ground - ROOF; }
    private static int cell(int floor, int cx, int cz) { return ((floor - 1) * GRID + cz) * GRID + cx; }
    private int west(Room r) { return x0 + r.cx * CELL; }
    private int north(Room r) { return z0 + r.cz * CELL; }
    private int index(int x, int y, int z) { return ((y - bottom) * SIZE + z - z0) * SIZE + x - x0; }
    private void put(int x, int y, int z, Block b) { int i = index(x, y, z); blocks[i] = (byte) (b.ordinal() + 1); shell.clear(i); shapes.remove(i); }
    private void put(int x, int y, int z, Block b, int shape) { put(x, y, z, b); shapes.put(index(x, y, z), shape); }
    private void turning(int x, int y, int z, Block b, int axis) { put(x, y, z, b); machines.add(new int[]{x, y, z, b.ordinal(), axis}); }
    private void fill(Box b, Block with) { for (int y = b.y0; y <= b.y1; y++) for (int z = b.z0; z <= b.z1; z++) for (int x = b.x0; x <= b.x1; x++) put(x, y, z, with); }

    private void draw() {
        for (Room r : rooms) shell(r);
        for (Room r : rooms) furnish(r);
        for (Join j : joins) if (j.kind != Kind.STAIRS) fill(way(j), switch (j.kind) { case GATE -> site.theme.gate; case WEAK -> site.theme.weak; default -> Block.AIR; });
        for (Join j : joins) if (j.kind == Kind.GATE) { Box b = way(j); gates.add(b); for (int y = b.y0; y <= b.y1; y++) for (int z = b.z0; z <= b.z1; z++) for (int x = b.x0; x <= b.x1; x++) shell.set(index(x, y, z)); }
        if (site.theme == Theme.OLD_WORKS) for (Join j : joins) if (j.kind == Kind.GATE) spindle(j);
        entrance();
    }
    private void shell(Room r) {
        int x = west(r), y = y0(r.floor), z = north(r), last = CELL - 1;
        for (int dy = 0; dy < FLOOR; dy++) for (int dz = 0; dz < CELL; dz++) for (int dx = 0; dx < CELL; dx++) {
            boolean wall = dx == 0 || dz == 0 || dx == last || dz == last, cap = dy == 0 || dy == FLOOR - 1;
            // A course of runes over the doors shows that the wall is held.
            put(x + dx, y + dy, z + dz, !wall && !cap ? Block.AIR : wall && dy == 4 && (dx + dz) % 4 == 2 ? Block.RUNE : site.theme.shell(dy, wall && (dx == 0 || dx == last) && (dz == 0 || dz == last)));
            if (wall || cap) shell.set(index(x + dx, y + dy, z + dz));
        }
    }
    private void furnish(Room r) {
        RoomSet.Layout l = r.layout; Theme t = site.theme; int y = y0(r.floor);
        for (int i = 0; i < RoomSet.SIZE; i++) for (int k = 0; k < RoomSet.SIZE; k++) {
            int x = west(r) + 1 + i, z = north(r) + 1 + k, h = l.height(i, k, r.turn), top = y + h; char c = l.at(i, k, r.turn);
            for (int d = 1; d <= h; d++) put(x, y + d, z, c == '#' || c == 'D' ? t.pillar : t.inside);
            switch (c) {
                case 'B' -> { put(x, top + 1, z, t.inside); if (t.light == Block.LANTERN) put(x, top + 2, z, t.light, Fittings.of(t.light, 0)); else put(x, top + 2, z, t.light); }
                case 'L' -> put(x, y + RoomSet.HIGH, z, Block.LANTERN, Fittings.of(Block.LANTERN, 1));
                case '=', '!' -> put(x, y + RoomSet.HIGH, z, PIPE, Shapes.pillar(RoomSet.turned(c == '=' ? 1 : 0, c == '=' ? 0 : 1, r.turn)[0] != 0 ? 0 : 2, 8));
                case 'F', 'G', 'f' -> { // a boiler, burning or cold, or a stove; its door looks to the middle of the room
                    double a = i - 4.5, b = k - 4.5; put(x, top + 1, z, Block.FURNACE, Fittings.of(Block.FURNACE, Math.abs(a) > Math.abs(b) ? a < 0 ? 2 : 3 : b < 0 ? 4 : 5) | (c == 'F' ? Fittings.LIT : 0));
                    for (int up = top + 2; up <= y + RoomSet.HIGH; up++) put(x, up, z, PIPE, c != 'f' && up == top + 2 ? 0 : Shapes.pillar(1, c == 'f' ? 4 : 8));
                }
                case 'b', 'h' -> { for (int up = 1; up <= (c == 'h' ? 2 : 1); up++) put(x, top + up, z, up == 1 ? Block.REDWOOD_LOG : Block.PLANKS, Shapes.pillar(1, 14)); }
                case 't' -> put(x, top + 1, z, Block.PLANKS, 0xF0);
                case '[', ']' -> { int[] v = RoomSet.turned(1, 0, r.turn); put(x, top + 1, z, Block.BED, Fittings.of(Block.BED, v[0] > 0 ? 2 : v[0] < 0 ? 3 : v[1] > 0 ? 4 : 5) | (c == ']' ? Fittings.FAR : 0)); }
                case 'I', 'W' -> { for (int up = top + 1; up <= y + RoomSet.HIGH; up++) turning(x, up, z, c == 'W' && up == y + 5 ? Block.LARGE_COG : Block.SHAFT, 1); }
                case 'M' -> turning(x, top + 2, z, Block.WATER_WHEEL, RoomSet.turned(1, 0, r.turn)[0] != 0 ? 0 : 2);
                case 'Q' -> { turning(x, top + 1, z, Block.PEG_DRUM, 0); mark(What.DRUM, x, top + 1, z, r); }
                case 'C' -> { put(x, top + 1, z, Block.CHEST); mark(What.CHEST, x, top + 1, z, r); }
                case 'K' -> { put(x, top + 1, z, Block.RUNE); mark(What.KEY, x, top + 1, z, r); }
                case 'R' -> { put(x, top + 1, z, Block.RUNE); mark(What.ALTAR, x, top + 1, z, r); }
                case 'H' -> { put(x, top + 1, z, Block.METEOR); mark(What.HEART, x, top + 1, z, r); }
                case 'P' -> mark(What.PLATE, x, top + 1, z, r);
                case 'X' -> mark(What.GUARD, x, top + 1, z, r);
                case '^' -> { put(x, y + 1, z, Block.DEAD_BUSH); mark(What.SPIKES, x, y + 1, z, r); }
                case '~' -> put(x, y + 1, z, t.liquid);
                case 'T' -> { put(x, top - 1, z, Block.TNT); mark(What.TNT, x, top - 1, z, r); }
                case 'o' -> { put(x, top - 1, z, Block.DEAD_BUSH); mark(What.SPIKES, x, top - 1, z, r); mark(What.CRUMBLING, x, top, z, r); }
                case 'S' -> { put(x, y + 4, z, Block.PLANKS); put(x, y + 5, z, Block.SAND); put(x, y + 6, z, Block.SAND); mark(What.LOOSE_SAND, x, y + 4, z, r); }
                case 'D' -> { put(x, y + l.base() + 2, z, Block.RUNE); int[] v = dart(l, i, k, r.turn); features.add(new Feature(What.DART, x, y + l.base() + 2, z, v[0], v[1], r.id)); }
                case '>', '<', 'A', 'V' -> { put(x, top, z, Block.BELT); int[] v = RoomSet.turned(c == '>' ? 1 : c == '<' ? -1 : 0, c == 'V' ? 1 : c == 'A' ? -1 : 0, r.turn); features.add(new Feature(What.BELT, x, top, z, v[0], v[1], r.id)); }
                case 'O' -> put(x, y, z, Block.AIR);
                case '4', '5', '6' -> { if (stairs(r)) put(x, y + 7, z, Block.AIR); }
                default -> { }
            }
        }
    }
    private static final Block PIPE = Block.ROOF_TILE;
    /** Beside a gate, in front of it: a short shaft out of the wall that waits for its wheel. */
    private void spindle(Join j) {
        Room a = rooms.get(j.a), b = rooms.get(j.b); int dx = b.cx - a.cx, dz = b.cz - a.cz, i = dx == 0 ? 3 : dx > 0 ? 9 : 0, k = dz == 0 ? 3 : dz > 0 ? 9 : 0;
        int x = west(a) + 1 + i, y = y0(a.floor) + a.layout.height(i, k, a.turn) + 2, z = north(a) + 1 + k; if (at(x, y, z) != Block.AIR) throw new IllegalStateException(a.layout.name() + " leaves no room beside a gate");
        turning(x, y, z, Block.SHAFT, dx != 0 ? 0 : 2); mark(What.SPINDLE, x, y, z, a);
    }
    private static boolean stairs(Room r) { return r.role == Role.ENTRY || r.role == Role.LANDING; }
    /** Darts fly along the row of the text, away from the nearer wall. */
    private static int[] dart(RoomSet.Layout l, int i, int k, int turn) {
        int[] v = RoomSet.turned(1, 0, turn); int along = v[0] != 0 ? i : k, sign = v[0] + v[1];
        return (along < RoomSet.SIZE / 2) == (sign > 0) ? v : new int[]{-v[0], -v[1]};
    }
    private void mark(What w, int x, int y, int z, Room r) { features.add(new Feature(w, x, y, z, 0, 0, r.id)); }

    /** The opening between two rooms side by side, through both shells. */
    private Box way(Join j) {
        Room a = rooms.get(j.a), b = rooms.get(j.b); if (a.cx > b.cx || a.cz > b.cz) { Room t = a; a = b; b = t; }
        int x = west(a), y = y0(a.floor), z = north(a);
        return a.cx != b.cx ? new Box(x + CELL - 1, y + 1, z + 5, x + CELL, y + 3, z + 6) : new Box(x + 5, y + 1, z + CELL - 1, x + 6, y + 3, z + CELL);
    }

    /** From the top of the first stairs a winding stair goes up to the mouth, round a pillar. */
    private void entrance() {
        Room r = rooms.getFirst(); int[][] ring = {{8, 1}, {8, 2}, {8, 3}, {7, 3}, {6, 3}, {6, 2}, {6, 1}, {7, 1}}; Block wall = site.theme.shell;
        for (int y = roof() + 1; y <= mouthY; y++) {
            int step = y - roof() - 1; boolean low = step < 3;
            for (int i = 3; i <= 9; i++) for (int k = 0; k <= 4; k++) {
                boolean in = i >= (low ? 4 : 6) && i <= 8 && k >= 1 && k <= 3, edge = i == 9 || k == 0 || k == 4 || i == (low ? 3 : 5);
                if (!in && !edge && !(step == 3 && i >= 3)) continue;
                place(r, i, k, y, in && !(i == 7 && k == 2) ? Block.AIR : wall);
            }
            int[] s = ring[step % 8]; place(r, s[0], s[1], y, site.theme.inside);
        }
        for (int y = mouthY + 1; y <= sky; y++) for (int i = 5; i <= 9; i++) for (int k = 0; k <= 4; k++) place(r, i, k, y, Block.AIR);
    }
    /** Puts a block at a place of the text of a room, wherever its turn has taken that. */
    private void place(Room r, int i, int k, int y, Block b) { int[] p = spot(r, i, k); put(west(r) + 1 + p[0], y, north(r) + 1 + p[1], b); }
    private static int[] spot(Room r, int i, int k) {
        if (r.turn > 3) i = RoomSet.SIZE - 1 - i;
        for (int n = r.turn & 3; n > 0; n--) { int t = i; i = RoomSet.SIZE - 1 - k; k = t; }
        return new int[]{i, k};
    }

    // ---- answers ----

    public Site site() { return site; }
    public List<Room> rooms() { return rooms; }
    public List<Join> joins() { return joins; }
    /** Chests, traps and the like, in a fixed order. */
    public List<Feature> features() { return Collections.unmodifiableList(features); }
    /** Highest block that is cleared over the mouth. */
    public int sky() { return sky; }
    /** All blocks of the locked gate of a floor, which its key opens. */
    public Box gate(int floor) { return gates.get(floor - 1); }
    /** x, y, z of the last step, level with the ground: the land around it must be open. */
    public int[] mouth() { Room r = rooms.getFirst(); int[] p = spot(r, 7, 2); return new int[]{west(r) + 1 + p[0], mouthY, north(r) + 1 + p[1]}; }

    /** 0 to 8: how good the loot in this room is, and how hard its guards are. */
    public int danger(Room r) { return Math.min(MAX_DANGER, r.floor - 1 + site.tier + (r.role == Role.SECRET ? 1 : r.role == Role.HEART ? 2 : 0)); }

    private boolean covers(int x, int y, int z) { return x >= x0 && z >= z0 && x < x0 + SIZE && z < z0 + SIZE && y >= bottom && y < bottom + high; }
    /** What the dungeon puts here, or null where the land stays as it is. */
    public Block at(int x, int y, int z) { if (!covers(x, y, z)) return null; int b = blocks[index(x, y, z)]; return b == 0 ? null : Block.of(b - 1); }
    /** Part of a shell or a gate: while the dungeon is sealed nothing may break this. An opened gate has to be let through by the caller. */
    public boolean sealed(int x, int y, int z) { return covers(x, y, z) && shell.get(index(x, y, z)); }
    /** The room this block belongs to, its walls included, or null. */
    public Room roomAt(int x, int y, int z) {
        if (x < x0 || z < z0 || x >= x0 + SIZE || z >= z0 + SIZE || y < bottom || y > roof()) return null;
        return cells[cell((roof() - y) / FLOOR + 1, (x - x0) / CELL, (z - z0) / CELL)];
    }
    /** The parts of machines in a chunk, all of them standing still. */
    public List<Gears.Part> parts(int cx, int cz) { List<Gears.Part> out = new ArrayList<>(); for (int[] m : machines) if (m[0] >> 4 == cx && m[2] >> 4 == cz) out.add(new Gears.Part(m[0], m[1], m[2], Block.of(m[3]), m[4])); return out; }
    /** Whether any of this may lie in the chunk. */
    public boolean touches(int cx, int cz) { return cx * 16 + 15 >= x0 && cx * 16 < x0 + SIZE && cz * 16 + 15 >= z0 && cz * 16 < z0 + SIZE; }
    /** Puts the part of the dungeon that lies in this chunk into it. */
    public void build(Chunk c) {
        for (int z = Math.max(z0, c.cz * 16); z < Math.min(z0 + SIZE, c.cz * 16 + 16); z++) for (int x = Math.max(x0, c.cx * 16); x < Math.min(x0 + SIZE, c.cx * 16 + 16); x++)
            for (int y = bottom; y < Math.min(Chunk.HEIGHT, bottom + high); y++) { int b = blocks[index(x, y, z)]; if (b != 0) c.set(x & 15, y, z & 15, Block.of(b - 1), shapes.getOrDefault(index(x, y, z), 0)); }
    }
}
