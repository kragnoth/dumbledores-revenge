package jaffa.core.dungeon;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** The rooms that dungeons are built from, read from text. The letters are explained at the top of rooms.txt. */
public final class RoomSet {
    /** Inner size of a room, and its height without the shell. */
    public static final int SIZE = 10, HIGH = 6;
    private static final String LETTERS = ".,01234567#BCKP^~STD><AVXRHoOLFIWMQ=!Gfbht[]", THINGS = "BCKRHFIWMQGfbht[]";
    public enum Role { LANDING, STAIR, KEY, TREASURE, ALTAR, BRANCH, ROOM, HEART }

    /** One room as written. Rows run north to south. Turns 0 to 3 are quarter turns clockwise, 4 to 7 the same after mirroring east and west. */
    public record Layout(String name, Set<Role> roles, int base, int min, int weight, List<String> rows) {
        public char at(int x, int z) { return rows.get(z).charAt(x); }
        /** The letter that lies at x, z once the room is turned. */
        public char at(int x, int z, int turn) {
            for (int i = turn & 3; i > 0; i--) { int t = x; x = z; z = SIZE - 1 - t; }
            return at(turn > 3 ? SIZE - 1 - x : x, z);
        }
        /** How high the floor is filled at x, z after turning: 0 is the shell floor itself. Pits, liquids and open wells are 0. */
        public int height(int x, int z, int turn) {
            char c = at(x, z, turn);
            if (c >= '0' && c <= '7') return c - '0';
            if (c == '#' || c == 'D') return HIGH;
            if ("^~O".indexOf(c) >= 0) return 0;
            if (c == ',') return base - 1;
            int h = base;
            if (THINGS.indexOf(c) >= 0) for (int[] s : SIDES) { int nx = x + s[0], nz = z + s[1]; if (inside(nx, nz) && Character.isDigit(at(nx, nz, turn))) h = Math.max(h, at(nx, nz, turn) - '0'); }
            return h;
        }
    }
    static final int[][] SIDES = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    static boolean inside(int x, int z) { return x >= 0 && z >= 0 && x < SIZE && z < SIZE; }
    /** Where a direction points after turning. */
    static int[] turned(int dx, int dz, int turn) {
        if (turn > 3) dx = -dx;
        for (int i = turn & 3; i > 0; i--) { int t = dx; dx = -dz; dz = t; }
        return new int[]{dx, dz};
    }

    private final List<Layout> all;
    private RoomSet(List<Layout> all) { this.all = List.copyOf(all); }
    public List<Layout> all() { return all; }
    public Layout get(int i) { return all.get(i); }

    private static final class Standard {
        static final RoomSet SET = load("rooms.txt"), WORKS = load("works.txt");
        private static RoomSet load(String name) {
            try (InputStream in = RoomSet.class.getResourceAsStream("/dungeon/" + name)) {
                if (in == null) throw new IllegalStateException(name + " is missing");
                return read(new InputStreamReader(in, StandardCharsets.UTF_8));
            } catch (IOException e) { throw new UncheckedIOException(e); }
        }
    }
    /** The rooms that come with the game. */
    public static RoomSet standard() { return Standard.SET; }

    /** The rooms that go with a theme. */
    public static RoomSet of(Theme t) { return t == Theme.OLD_WORKS ? Standard.WORKS : Standard.SET; }

    /** Fails with the name of the room if something is wrong with it, or if a role has no room for the first floor it is needed on. */
    public static RoomSet read(Reader from) throws IOException {
        List<Layout> out = new ArrayList<>(); BufferedReader in = new BufferedReader(from); Set<String> names = new HashSet<>();
        for (String line; (line = in.readLine()) != null; ) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] w = line.trim().split("\\s+");
            if (!w[0].equals("room") || w.length < 2) throw new IllegalArgumentException("expected a room, found: " + line);
            Map<String, String> v = new HashMap<>(Map.of("base", "0", "min", "1", "weight", "10"));
            for (int i = 2; i < w.length; i++) { String[] kv = w[i].split("=", 2); if (kv.length < 2) throw new IllegalArgumentException(w[1] + ": " + w[i]); v.put(kv[0], kv[1]); }
            if (!v.containsKey("roles")) throw new IllegalArgumentException(w[1] + " has no roles");
            Set<Role> roles = EnumSet.noneOf(Role.class); for (String r : v.get("roles").split(",")) roles.add(Role.valueOf(r.toUpperCase(Locale.ROOT)));
            List<String> rows = new ArrayList<>(); for (int i = 0; i < SIZE; i++) rows.add(Objects.requireNonNullElse(in.readLine(), ""));
            Layout l = new Layout(w[1], Collections.unmodifiableSet(roles), Integer.parseInt(v.get("base")), Integer.parseInt(v.get("min")), Integer.parseInt(v.get("weight")), List.copyOf(rows));
            if (!names.add(l.name)) throw new IllegalArgumentException("two rooms are called " + l.name);
            check(l); out.add(l);
        }
        for (Role r : Role.values()) if (out.stream().noneMatch(l -> l.roles.contains(r) && l.min <= (r == Role.ALTAR ? 3 : 1))) throw new IllegalArgumentException("no room for " + r);
        return new RoomSet(out);
    }
    private static void check(Layout l) {
        if (l.base < 0 || l.base > 2 || l.min < 1 || l.weight < 1) throw new IllegalArgumentException(l.name + ": base 0 to 2, min and weight from 1");
        for (String r : l.rows) if (r.length() != SIZE) throw new IllegalArgumentException(l.name + ": a row is not " + SIZE + " long: " + r);
        int stairs = 0;
        for (int z = 0; z < SIZE; z++) for (int x = 0; x < SIZE; x++) {
            char c = l.at(x, z);
            if (LETTERS.indexOf(c) < 0) throw new IllegalArgumentException(l.name + ": unknown letter " + c);
            if ((c == ',' || c == '~' || "><AV".indexOf(c) >= 0) && l.base < 1 || (c == 'o' || c == 'T') && l.base < 2) throw new IllegalArgumentException(l.name + ": " + c + " needs a higher base");
            if (c == '~') for (int[] s : SIDES) if (!inside(x + s[0], z + s[1]) || l.at(x + s[0], z + s[1]) != '~' && l.height(x + s[0], z + s[1], 0) < 1) throw new IllegalArgumentException(l.name + ": liquid would run out");
            if (c == '7' || c == 'O') stairs++;
            // The stairs of one floor must meet the well of the next, so their place is fixed.
            if (l.roles.contains(Role.LANDING) && z == 1 && x > 0 && x < 8 && c != '0' + x || l.roles.contains(Role.STAIR) && (z == 1 && x > 3 && x < 8) != (c == 'O')) throw new IllegalArgumentException(l.name + ": the stairs are not where the other floor expects them");
        }
        if (stairs > 0 && !l.roles.equals(EnumSet.of(Role.LANDING)) && !l.roles.equals(EnumSet.of(Role.STAIR))) throw new IllegalArgumentException(l.name + ": stairs only in a landing or stair room");
        for (int turn = 0; turn < 4; turn++) for (int i = 4; i < 6; i++) if ("^~oO#DBCKRHFIWMQGfbht[]".indexOf(l.at(i, 0, turn)) >= 0 || l.height(i, 0, turn) > 1) throw new IllegalArgumentException(l.name + ": a door is blocked");
        need(l, Role.KEY, 'K'); need(l, Role.TREASURE, 'C'); need(l, Role.ALTAR, 'R'); need(l, Role.HEART, 'H');
    }
    private static void need(Layout l, Role r, char c) { if (l.roles.contains(r) && l.rows.stream().noneMatch(s -> s.indexOf(c) >= 0)) throw new IllegalArgumentException(l.name + " is a " + r + " room without " + c); }
}
