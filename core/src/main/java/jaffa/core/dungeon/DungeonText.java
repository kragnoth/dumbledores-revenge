package jaffa.core.dungeon;

import java.util.*;

/**
 * Prints dungeons as text, to look at layouts without the game:
 * {@code java -cp core/build/classes/java/main:core/build/resources/main jaffa.core.dungeon.DungeonText THEME FLOORS SEED [FLOOR]}.
 * Without FLOOR it shows a map of every floor, with it that floor block by block.
 */
public final class DungeonText {
    private DungeonText() {}
    public static void main(String[] a) {
        Theme theme = a.length > 0 ? Theme.valueOf(a[0].toUpperCase(Locale.ROOT)) : Theme.BLACK_VAULT; int floors = a.length > 1 ? Integer.parseInt(a[1]) : 3; long seed = a.length > 2 ? Long.parseLong(a[2]) : 1;
        Dungeon d = Dungeon.plan(new Dungeon.Site(0, 0, 53, theme, floors, 0, seed));
        System.out.println(theme + ", " + floors + " floors, seed " + seed + "\n" + LEGEND);
        if (a.length > 3) System.out.print("\nfloor " + a[3] + "\n" + blocks(d, Integer.parseInt(a[3]))); else for (int f = 1; f <= floors; f++) System.out.print("\nfloor " + f + "\n" + map(d, f));
    }
    static final String LEGEND = "ways: - | open, G locked gate, w weak wall. North is up.";
    /** One box for each room, with what it is for and which text it uses. */
    public static String map(Dungeon d, int floor) {
        int wide = 14, high = 4; char[][] g = new char[Dungeon.GRID * high][Dungeon.GRID * wide]; for (char[] r : g) Arrays.fill(r, ' ');
        for (Dungeon.Room r : d.rooms()) if (r.floor() == floor) {
            int x = r.cx() * wide, y = r.cz() * high;
            for (int i = 0; i < wide - 2; i++) g[y][x + i] = g[y + 2][x + i] = i == 0 || i == wide - 3 ? '+' : '-';
            g[y + 1][x] = g[y + 1][x + wide - 3] = '|';
            // The role in capitals, then as much of the name as fits.
            write(g, x + 1, y + 1, (r.role().name().substring(0, r.role() == Dungeon.Role.ROOM ? 0 : Math.min(5, r.role().name().length())) + " " + r.layout().name()).strip(), wide - 4);
        }
        for (Dungeon.Join j : d.joins()) {
            Dungeon.Room a = d.rooms().get(j.a()), b = d.rooms().get(j.b()); if (a.floor() != floor || b.floor() != floor) continue;
            boolean across = a.cx() != b.cx(); int x = Math.min(a.cx(), b.cx()) * wide, y = Math.min(a.cz(), b.cz()) * high; char c = switch (j.kind()) { case GATE -> 'G'; case WEAK -> 'w'; default -> across ? '-' : '|'; };
            if (across) g[y + 1][x + wide - 2] = g[y + 1][x + wide - 1] = c; else g[y + 3][x + 5] = g[y + 3][x + 6] = c;
        }
        StringBuilder s = new StringBuilder(); for (char[] r : g) s.append(new String(r).stripTrailing()).append('\n'); return s.toString();
    }
    private static void write(char[][] g, int x, int y, String s, int room) { for (int i = 0; i < Math.min(room, s.length()); i++) g[y][x + i] = s.charAt(i); }

    /** One letter for each block of ground, in the letters of rooms.txt. Walls are %, plain rock is blank. */
    public static String blocks(Dungeon d, int floor) {
        int n = Dungeon.GRID * Dungeon.CELL; char[][] g = new char[n][n]; for (char[] r : g) Arrays.fill(r, ' ');
        for (Dungeon.Room r : d.rooms()) if (r.floor() == floor) for (int z = 0; z < Dungeon.CELL; z++) for (int x = 0; x < Dungeon.CELL; x++) {
            boolean wall = x == 0 || z == 0 || x == Dungeon.CELL - 1 || z == Dungeon.CELL - 1;
            g[r.cz() * Dungeon.CELL + z][r.cx() * Dungeon.CELL + x] = wall ? '%' : r.layout().at(x - 1, z - 1, r.turn());
        }
        for (Dungeon.Join j : d.joins()) {
            Dungeon.Room a = d.rooms().get(j.a()), b = d.rooms().get(j.b()); if (a.floor() != floor || b.floor() != floor) continue;
            boolean across = a.cx() != b.cx(); int x = Math.min(a.cx(), b.cx()) * Dungeon.CELL, z = Math.min(a.cz(), b.cz()) * Dungeon.CELL; char c = switch (j.kind()) { case GATE -> 'G'; case WEAK -> 'w'; default -> ' '; };
            for (int p = 11; p < 13; p++) for (int q = 5; q < 7; q++) if (across) g[z + q][x + p] = c; else g[z + p][x + q] = c;
        }
        StringBuilder s = new StringBuilder(); for (char[] r : g) s.append(new String(r).stripTrailing()).append('\n'); return s.toString();
    }
}
