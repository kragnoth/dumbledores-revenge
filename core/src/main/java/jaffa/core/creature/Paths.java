package jaffa.core.creature;

import jaffa.core.*;
import java.util.*;

/**
 * Finds ways through the blocks for a body of a given size and skill, over slabs, stairs and slopes too. Only reads the world.
 * Fences are never a floor, so what cannot climb or fly stays behind one.
 */
public final class Paths {
    /** The lowest corner of the space a body takes up. Its feet are at {@link #feet}, on a slab half a block higher than y. */
    public record Cell(int x, int y, int z) {}
    /** @param complete false if this only leads as near as could be found; @param cost about the length in blocks */
    public record Path(List<Cell> cells, boolean complete, double cost) {}
    /** What a body walks up without jumping. */
    public static final double STEP = Rules.PLAYER_STEP;
    private static final double EPS = 1e-4, NONE = -1;
    private static final int[][] SIDES = { { 1, 0 }, { 0, 1 }, { -1, 0 }, { 0, -1 } };
    private record Open(Cell cell, double guess, int order) {}

    private final World w; private final Species.Move m; private final int wide; private final double width, height;
    /** Feet of the cells looked at so far; the world does not change while one of these is in use. */
    private final Map<Cell, Double> known = new HashMap<>();
    public Paths(World w, Species s) { this(w, s.width, s.height, s.move); }
    public Paths(World w, double width, double height, Species.Move move) { this.w = w; m = move; this.width = width; this.height = height; wide = (int) Math.ceil(width); }

    /** The cell of a body whose feet are here. */
    public Cell at(double x, double y, double z) { return new Cell(corner(x), (int) Math.floor(y + .01), corner(z)); }
    private int corner(double v) { return (int) Math.floor(v - wide / 2.0 + .5); }
    public double middleX(Cell c) { return c.x + wide / 2.0; }
    public double middleZ(Cell c) { return c.z + wide / 2.0; }

    /** Whether a body with its feet at y fits here, in the middle of the cells. Land that is not loaded is a wall, and so is every liquid. */
    private boolean free(int x, double y, int z, double tall) { return fits(x + wide / 2.0, y, z + wide / 2.0, tall); }
    private boolean fits(double mx, double y, double mz, double tall) {
        if (y < 0 || y + tall > Chunk.HEIGHT) return false;
        double r = width / 2 - EPS, x0 = mx - r, x1 = mx + r, z0 = mz - r, z1 = mz + r, y0 = y + EPS, y1 = y + tall - EPS;
        for (int bz = floor(z0); bz <= floor(z1); bz++) for (int bx = floor(x0); bx <= floor(x1); bx++) {
            if (w.chunkAt(bx, bz) == null) return false;
            for (int by = floor(y0); by <= floor(y1); by++) {
                Block b = w.get(bx, by, bz); if (b.liquid()) return false; if (!b.solid()) continue;
                int s = w.shape(bx, by, bz); if (s == 0 || Shapes.hits(s, x0 - bx, y0 - by, z0 - bz, x1 - bx, y1 - by, z1 - bz)) return false;
            }
        }
        return true;
    }
    public boolean free(int x, int y, int z) { return free(x, y, z, height); }

    /** How high the part of a cell under the body reaches, 0 to 1; NONE for nothing, and for a fence. */
    private double rise(int bx, int by, int bz, double x0, double z0, double x1, double z1) {
        if (!w.get(bx, by, bz).solid()) return NONE; int s = w.shape(bx, by, bz); if (s == 0) return 1; if (Shapes.fence(s)) return NONE;
        double lo = 0, hi = 1; x0 -= bx; x1 -= bx; z0 -= bz; z1 -= bz; if (!Shapes.hits(s, x0, 0, z0, x1, 1, z1)) return NONE; if (Shapes.hits(s, x0, 1 - EPS, z0, x1, 1, z1)) return 1;
        for (int i = 0; i < 16; i++) { double mid = (lo + hi) / 2; if (Shapes.hits(s, x0, mid, z0, x1, 1, z1)) lo = mid; else hi = mid; }
        return hi;
    }
    /** Where the feet of a body in this cell rest: from y up to just below y + 1, or NONE without a floor or without room. */
    private double rest(int x, int y, int z) {
        double r = width / 2 - EPS, mx = x + wide / 2.0, mz = z + wide / 2.0, x0 = mx - r, x1 = mx + r, z0 = mz - r, z1 = mz + r, best = NONE;
        for (int bz = floor(z0); bz <= floor(z1); bz++) for (int bx = floor(x0); bx <= floor(x1); bx++) {
            if (w.chunkAt(bx, bz) == null) return NONE; double here = rise(bx, y, bz, x0, z0, x1, z1), below = rise(bx, y - 1, bz, x0, z0, x1, z1);
            if (m.only() != null && w.get(bx, here > 0 ? y : y - 1, bz) != m.only() || here == 1) return NONE;
            if (here > 0) best = Math.max(best, y + here); else if (below == 1) best = Math.max(best, y);
        }
        return best >= 0 && free(x, best, z, height) ? best : NONE;
    }
    private double floorAt(int x, int y, int z) { return y < 0 || y >= Chunk.HEIGHT ? NONE : known.computeIfAbsent(new Cell(x, y, z), c -> rest(c.x, c.y, c.z)); }

    /** Holding on to a wall beside it, not too high above a floor. A lip that sticks out over its head stops it. */
    boolean clings(int x, int y, int z) {
        if (m.climb() == 0) return false;
        boolean wall = false; for (int i = 0; i < wide; i++) wall |= whole(x - 1, y, z + i) || whole(x + wide, y, z + i) || whole(x + i, y, z - 1) || whole(x + i, y, z + wide);
        if (wall) for (int d = 0; d <= m.climb(); d++) if (ground(x, y - d, z)) return true;
        return false;
    }
    /** A place on a wall with nothing under the feet. */
    boolean hangs(Cell c) { return floorAt(c.x, c.y, c.z) < 0 && clings(c.x, c.y, c.z); }
    private boolean whole(int x, int y, int z) { return w.get(x, y, z).solid() && w.shape(x, y, z) == 0; }
    private boolean ground(int x, int y, int z) { for (int bz = z; bz < z + wide; bz++) for (int bx = x; bx < x + wide; bx++) if (w.get(bx, y - 1, bz).solid()) return true; return false; }

    /** The height of the feet of a body that stays in this cell, or -1 if it cannot. */
    public double feet(int x, int y, int z) { double f = floorAt(x, y, z); return f >= 0 ? f : (m.flies() || clings(x, y, z)) && free(x, y, z) ? y : NONE; }
    public double feet(Cell c) { return feet(c.x, c.y, c.z); }
    /** A place where it can stay. */
    public boolean stands(int x, int y, int z) { return feet(x, y, z) >= 0; }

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
            if (Math.hypot(Math.hypot(middleX(c) - tx, middleZ(c) - tz), feet(c) - ty) <= near) { best = c; complete = true; break; }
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
        double dx = Math.abs(middleX(c) - tx), dz = Math.abs(middleZ(c) - tz); return Math.max(Math.max(dx, dz) + .41 * Math.min(dx, dz), ty - feet(c));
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
        List<Step> out = new ArrayList<>(); int x = c.x, y = c.y, z = c.z; double here = feet(c); boolean[] level = new boolean[4];
        for (int i = 0; i < 4; i++) {
            int nx = x + SIDES[i][0], nz = z + SIDES[i][1];
            for (int ny = y + m.up() + 1; ny >= y - m.drop() - 1; ny--) { // the highest place it can get to on that side
                double there = feet(nx, ny, nz); if (there < 0) { if (ny <= y && !m.flies() && !free(nx, Math.min(here, ny + 1), nz, height)) break; continue; }
                double up = there - here; if (m.flies() && ny != y) continue;
                double jump = m.flies() ? 0 : crossing(c, here, nx, ny, nz, there); if (jump < 0) continue;
                level[i] = Math.abs(up) <= STEP && jump == 0; out.add(new Step(new Cell(nx, ny, nz), 1 + Math.max(jump, up > 0 ? up * .5 : -up * .25))); break;
            }
        }
        // corners are cut only where both sides are open
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4, nx = x + SIDES[i][0] + SIDES[j][0], nz = z + SIDES[i][1] + SIDES[j][1];
            if (level[i] && level[j]) { double there = m.flies() ? feet(nx, y, nz) : floorAt(nx, y, nz); if (there >= 0 && Math.abs(there - here) < EPS && free(x + SIDES[i][0], here, z + SIDES[i][1], height) && free(x + SIDES[j][0], here, z + SIDES[j][1], height)) out.add(new Step(new Cell(nx, y, nz), 1.42)); }
        }
        if (m.flies() || m.climb() > 0) for (int d = -1; d <= 1; d += 2) if (stands(x, y + d, z)) out.add(new Step(new Cell(x, y + d, z), m.flies() ? 1 : 2));
        return out;
    }
    /** How high it must jump to get from one cell to the next, 0 if it can walk, or -1 if there is no way. Between shapes it follows what {@link Body} does, as there may be a ridge or a low ceiling on the way. */
    private double crossing(Cell c, double here, int nx, int ny, int nz, double there) {
        double up = there - here;
        if (!shaped(c.x, Math.min(c.y, ny), c.z, Math.max(c.y, ny)) && !shaped(nx, Math.min(c.y, ny), nz, Math.max(c.y, ny)))
            return up > m.up() + EPS || up < -m.drop() - EPS || !(up > 0 ? free(c.x, here, c.z, height + up) : free(nx, there, nz, height - up)) ? -1 : Math.max(0, up);
        double x = middleX(c), z = middleZ(c), dx = nx - c.x, dz = nz - c.z, feet = here, jump = 0;
        for (int i = 1; i <= 8; i++) {
            double px = x + dx * i / 8, pz = z + dz * i / 8;
            if (!fits(px, feet, pz, height)) { // onto the highest thing it touches, in one go
                double top = top(px, feet, pz, STEP); if (top <= feet || !fits(px, top, pz, height)) { top = top(px, feet, pz, m.up()); if (top <= feet || !fits(px, top, pz, height)) return -1; jump = Math.max(jump, top - feet); }
                feet = top;
            }
            double down = top(px, feet - STEP, pz, STEP); if (down > 0 && down < feet && fits(px, down, pz, height)) feet = down;
        }
        if (feet - there > Math.max(STEP, m.drop()) + EPS || there - feet > .3 || feet > there && !free(nx, there, nz, height + feet - there)) return -1;
        return jump > 0 && !free(c.x, here, c.z, height + jump) ? -1 : jump;
    }
    private boolean shaped(int x, int from, int z, int to) { for (int bz = z; bz < z + wide; bz++) for (int bx = x; bx < x + wide; bx++) for (int by = from - 1; by <= to + high(); by++) if (w.shape(bx, by, bz) != 0) return true; return false; }
    private int high() { return (int) Math.ceil(height); }
    /** The highest surface that the body touches there, more than nothing and at most this much above its feet; or -1. */
    private double top(double mx, double feet, double mz, double most) {
        double r = width / 2 - EPS, x0 = mx - r, x1 = mx + r, z0 = mz - r, z1 = mz + r, best = NONE;
        for (int bz = floor(z0); bz <= floor(z1); bz++) for (int bx = floor(x0); bx <= floor(x1); bx++) for (int by = floor(feet + EPS); by <= floor(feet + most); by++) {
            double up = by + rise(bx, by, bz, x0, z0, x1, z1); if (up > by && up > feet + EPS && up <= feet + most + EPS) best = Math.max(best, up);
            int s = w.shape(bx, by, bz); if (w.get(bx, by, bz).solid() && Shapes.octants(s) && s != 0) for (float[] b : Shapes.boxes(s)) if (x1 > bx + b[0] && x0 < bx + b[3] && z1 > bz + b[2] && z0 < bz + b[5] && by + b[4] > feet + EPS && by + b[4] <= feet + most + EPS) best = Math.max(best, by + b[4]);
        }
        return best;
    }
    /** How high the thing is that a body bumps into when it goes on in this direction; 0 if it cannot jump onto it, as with a fence. */
    double obstacle(double x, double y, double z, double dx, double dz) {
        double d = Math.max(1e-6, Math.hypot(dx, dz)), top = top(x + dx / d * .1, y, z + dz / d * .1, m.up() == 0 ? 0 : m.up() + .2); return top > y ? top - y : 0;
    }
    private static int floor(double v) { return (int) Math.floor(v); }
}
