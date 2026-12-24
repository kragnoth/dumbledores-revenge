package jaffa.core.creature;

import jaffa.core.*;
import java.util.*;

/** Finds ways through the blocks for a creature of a given size and skill. Only reads the world. */
public final class Paths {
    /** The lowest corner of the space a body takes up. */
    public record Cell(int x, int y, int z) {}
    /** @param complete false if this only leads as near as could be found; @param cost about the length in blocks */
    public record Path(List<Cell> cells, boolean complete, double cost) {}
    private static final int[][] SIDES = { { 1, 0 }, { 0, 1 }, { -1, 0 }, { 0, -1 } };
    private record Open(Cell cell, double guess, int order) {}

    private final World w; private final Species.Move m; private final int wide, high;
    public Paths(World w, Species s) { this.w = w; m = s.move; wide = s.wide(); high = s.high(); }

    /** The cell of a body whose feet are here. */
    public Cell at(double x, double y, double z) { return new Cell(corner(x), (int) Math.floor(y + .01), corner(z)); }
    private int corner(double v) { return (int) Math.floor(v - wide / 2.0 + .5); }
    public double middleX(Cell c) { return c.x + wide / 2.0; }
    public double middleZ(Cell c) { return c.z + wide / 2.0; }

    /** Whether the body fits. Land that is not loaded is a wall, and so is every liquid. */
    public boolean free(int x, int y, int z) {
        if (y < 0 || y + high > Chunk.HEIGHT) return false;
        for (int bz = z; bz < z + wide; bz++) for (int bx = x; bx < x + wide; bx++) {
            if (w.chunkAt(bx, bz) == null) return false;
            for (int by = y; by < y + high; by++) { Block b = w.get(bx, by, bz); if (b.solid() || b.liquid()) return false; }
        }
        return true;
    }
    private boolean floor(int x, int y, int z) {
        boolean any = false;
        for (int bz = z; bz < z + wide; bz++) for (int bx = x; bx < x + wide; bx++) { Block b = w.get(bx, y - 1, bz); if (m.only() != null && b != m.only()) return false; any |= b.solid(); }
        return any;
    }
    /** Holding on to a wall beside it, not too high above a floor. A lip that sticks out over its head stops it. */
    boolean clings(int x, int y, int z) {
        if (m.climb() == 0) return false;
        boolean wall = false; for (int i = 0; i < wide; i++) wall |= w.get(x - 1, y, z + i).solid() || w.get(x + wide, y, z + i).solid() || w.get(x + i, y, z - 1).solid() || w.get(x + i, y, z + wide).solid();
        if (wall) for (int d = 0; d <= m.climb(); d++) if (floor(x, y - d, z)) return true;
        return false;
    }
    private boolean holds(int x, int y, int z) { return m.flies() || floor(x, y, z) || clings(x, y, z); }
    /** A place where it can stay. */
    public boolean stands(int x, int y, int z) { return free(x, y, z) && holds(x, y, z); }

    /**
     * The shortest way to within {@code near} blocks of a point, or else to the nearest place that was found.
     * @param most how many cells to look at before giving up
     */
    public Path find(Cell from, double tx, double ty, double tz, double near, int most) { return find(from, tx, ty, tz, near, most, true); }
    Path find(Cell from, double tx, double ty, double tz, double near, int most, boolean guess) {
        Cell start = settle(from); if (start == null) return new Path(List.of(), false, 0);
        Map<Cell, Double> cost = new HashMap<>(); Map<Cell, Cell> back = new HashMap<>(); Set<Cell> done = new HashSet<>();
        var open = new PriorityQueue<Open>(Comparator.comparingDouble(Open::guess).thenComparingInt(Open::order)); int order = 0;
        cost.put(start, 0.0); open.add(new Open(start, 0, 0)); Cell best = start; double bestLeft = left(start, tx, ty, tz); boolean complete = false;
        while (!open.isEmpty() && done.size() < most) {
            Cell c = open.poll().cell; if (!done.add(c)) continue;
            double left = left(c, tx, ty, tz); if (left < bestLeft) { best = c; bestLeft = left; }
            if (Math.hypot(Math.hypot(middleX(c) - tx, middleZ(c) - tz), c.y - ty) <= near) { best = c; complete = true; break; }
            double sofar = cost.get(c);
            for (Step s : steps(c)) {
                double now = sofar + s.cost; if (now >= cost.getOrDefault(s.to, Double.MAX_VALUE)) continue;
                cost.put(s.to, now); back.put(s.to, c); open.add(new Open(s.to, now + (guess ? Math.max(0, left(s.to, tx, ty, tz) - 1.1 * near) : 0), ++order));
            }
        }
        var cells = new LinkedList<Cell>(); for (Cell c = best; c != null; c = back.get(c)) cells.addFirst(c);
        return new Path(List.copyOf(cells), complete, cost.get(best));
    }
    /** Never more than the true cost: going sideways, diagonals included, or up. */
    private double left(Cell c, double tx, double ty, double tz) {
        double dx = Math.abs(middleX(c) - tx), dz = Math.abs(middleZ(c) - tz); return Math.max(Math.max(dx, dz) + .41 * Math.min(dx, dz), ty - c.y);
    }
    /** Where a body really is, if it hangs over an edge, falls or floats. */
    private Cell settle(Cell c) {
        for (int d = 0; d <= Math.max(4, m.drop()); d++) {
            if (stands(c.x, c.y - d, c.z)) return new Cell(c.x, c.y - d, c.z);
            for (int[] s : SIDES) if (stands(c.x + s[0], c.y - d, c.z + s[1])) return new Cell(c.x + s[0], c.y - d, c.z + s[1]);
        }
        return null;
    }

    /** The nearest dry place, for a body that fell into water; or null. */
    Cell bank(Cell c) {
        Cell best = null; int near = Integer.MAX_VALUE;
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) for (int dy = 0; dy <= 4; dy++) {
            int d = dx * dx + dz * dz + dy * dy; if (d < near && stands(c.x + dx, c.y + dy, c.z + dz)) { near = d; best = new Cell(c.x + dx, c.y + dy, c.z + dz); }
        }
        return best;
    }

    private record Step(Cell to, double cost) {}
    private List<Step> steps(Cell c) {
        List<Step> out = new ArrayList<>(); int x = c.x, y = c.y, z = c.z; boolean[] level = new boolean[4], open = new boolean[4];
        for (int i = 0; i < 4; i++) {
            int nx = x + SIDES[i][0], nz = z + SIDES[i][1]; open[i] = free(nx, y, nz);
            if (open[i]) {
                if (holds(nx, y, nz)) { level[i] = true; out.add(new Step(new Cell(nx, y, nz), 1)); }
                else for (int d = 1; d <= m.drop() && free(nx, y - d, nz); d++) if (holds(nx, y - d, nz)) { out.add(new Step(new Cell(nx, y - d, nz), 1 + d * .25)); break; }
            } else for (int u = 1; u <= m.up() && free(x, y + u, z); u++) if (free(nx, y + u, nz) && floor(nx, y + u, nz)) { out.add(new Step(new Cell(nx, y + u, nz), 1 + u)); break; }
        }
        // corners are cut only where both sides are open
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4, nx = x + SIDES[i][0] + SIDES[j][0], nz = z + SIDES[i][1] + SIDES[j][1];
            if (level[i] && level[j] && free(nx, y, nz) && (m.flies() || floor(nx, y, nz))) out.add(new Step(new Cell(nx, y, nz), 1.42));
        }
        if (m.flies() || m.climb() > 0) for (int d = -1; d <= 1; d += 2) if (stands(x, y + d, z)) out.add(new Step(new Cell(x, y + d, z), m.flies() ? 1 : 2));
        return out;
    }
}
