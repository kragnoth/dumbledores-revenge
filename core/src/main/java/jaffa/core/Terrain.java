package jaffa.core;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns a seed into land. A chunk depends only on the seed and its position, never on what was generated before it.
 * Every world starts with the lie of the land from the first Jaffa Factory episodes: a flowery plain with a river to the east,
 * swamp to the south, then sea with an oil geyser and a pagoda, and desert far to the east. Beyond that the seed decides.
 */
public final class Terrain {
    /** Change this whenever the same seed gives different land. What is new must keep clear of chunks saved by an older version, see {@link #made}. */
    public static final int VERSION = 5;
    /** Worlds since this version stay open: their saved chunks still fit beside new ones. Raise it only when they no longer do. */
    public static final int OLDEST = 3;
    public static boolean fits(int version) { return version >= OLDEST && version <= VERSION; }
    /** The version that a chunk was first saved by, {@link #VERSION} if it never was. */
    final java.util.function.LongToIntFunction made;
    public final Ruins ruins;
    public final OldWorks works;
    /** Trees by the chunk they are rooted in. */
    final java.util.concurrent.ConcurrentHashMap<Long, List<Tree>> trees = new java.util.concurrent.ConcurrentHashMap<>();
    public static final int SEA = 48;
    static final int LAVA_LEVEL = 10;
    private static final int CELL = 320, MARGIN = 90, HOME_X = 60, HOME_Z = 110, HOME_KEEP = 540;
    private static final int SLIME_CELL = 420, SLIME_Y = 100;

    /** Everything known about one vertical line of the world before blocks are placed. */
    static final class Column { int height; Biome biome; Block top, under; Landmark mark; double dist; boolean dry; }

    public final long seed;
    final Noise land, hills, rough, caveA, caveB, cavern, forest, heat, wet, river, strange, marble;
    private final Map<Long, Optional<Landmark>> cells = new ConcurrentHashMap<>(), slime = new ConcurrentHashMap<>();
    private final List<Landmark> home = new ArrayList<>();

    public Terrain(long seed) { this(seed, k -> VERSION); }
    public Terrain(long seed, java.util.function.LongToIntFunction made) {
        this.seed = seed; this.made = made; ruins = new Ruins(this);
        land = new Noise(seed); hills = new Noise(seed + 1); rough = new Noise(seed + 2); caveA = new Noise(seed + 3); caveB = new Noise(seed + 4); forest = new Noise(seed + 5);
        cavern = new Noise(seed + 6); heat = new Noise(seed + 7); wet = new Noise(seed + 8); river = new Noise(seed + 9); strange = new Noise(seed + 10); marble = new Noise(seed + 11);
        home(Landmark.Kind.OIL_GEYSER, 77, 285); home(Landmark.Kind.SEA_PAGODA, -30, 335); home(Landmark.Kind.GIANT_TREE_ISLAND, -112, 325); home(Landmark.Kind.OIL_SEEP, 272, -7); works = new OldWorks(this, home.getLast());
    }
    private void home(Landmark.Kind k, int x, int z) { home.add(new Landmark(k, x, z, base(x, z).height, mix(x, 5, z))); }

    /** Y of the highest ground block, before caves. */
    public int height(int x, int z) { return column(x, z).height; }
    public Biome biome(int x, int z) { return column(x, z).biome; }
    /** Whether a liquid lies on the ground here: the sea, a flooded crater or a stream of lava. Pools that landmarks dig are not counted. */
    public boolean wet(int x, int z) { Column c = column(x, z); return c.top.liquid() || c.height < SEA && !c.dry; }

    static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    private static double lerp(double t, double a, double b) { return a + t * (b - a); }

    /** Land without landmarks. Slow, separate trends for "how far inland", heat and wetness decide biome and height together. */
    private Column base(int x, int z) {
        double px = x + rough.fractal(x / 60.0, z / 60.0, 2) * 30, pz = z + rough.fractal(x / 60.0 + 50, z / 60.0 + 50, 2) * 30;
        double inland = land.fractal(x / 260.0, z / 260.0, 3) * 2.2, h = heat.fractal(px / 420, pz / 420, 2) * 2.8, w = wet.fractal(px / 420, pz / 420, 2) * 2.8;
        // The home region bends its borders much more than the warp above, or its straight layout would show.
        double hx = px + hills.fractal(x / 130.0 + 9, z / 130.0, 3) * 110, hz = pz + hills.fractal(x / 130.0, z / 130.0 + 9, 3) * 90;
        double homely = 1 - smooth((Math.hypot(hx - HOME_X, hz - HOME_Z) - 340) / 160);
        if (homely > 0) {
            double sea = smooth((hz - 200) / 60), swamp = smooth((hz - 45) / 35) * smooth((hx + 190) / 60), desert = smooth((hx - 225) / 40);
            inland = lerp(homely, inland, lerp(sea, .22, -.85));
            h = lerp(homely, h, lerp(desert, .3 * swamp, .85)); w = lerp(homely, w, lerp(desert, .9 * swamp - .05, -.65));
        }
        double total = 0, flat = 0, hilly = 0, bumpy = 0, lift = 0, best = -1; Column c = new Column();
        for (int i = 0; i < Biome.BY_CLIMATE; i++) {
            Biome b = Biome.of(i); double d = (h - b.heat) * (h - b.heat) + (w - b.wet) * (w - b.wet), k = Math.exp(-d * 14);
            total += k; flat += k * b.flat; hilly += k * b.hills; bumpy += k * b.rough; lift += k * b.lift;
            if (k > best) { best = k; c.biome = b; }
        }
        flat /= total; hilly /= total; bumpy /= total; lift /= total;
        double hill = Math.max(0, hills.fractal(x / 95.0, z / 95.0, 3) * 2 + .15), shore = smooth((inland + .35) / .6);
        double y = SEA + 3.5 + inland * 14 * (inland < 0 ? 1 : flat) + hill * hill * 26 * hilly * shore + rough.fractal(x / 28.0, z / 28.0, 2) * bumpy + lift * shore;
        double bank = smooth((Math.abs(river.fractal(px / 340, pz / 340, 2)) - .012) / .035);
        if (homely > 0) bank = lerp(homely, bank, smooth((Math.abs(px - 128 + 22 * Math.sin(pz / 47)) - 4) / 11));
        if (y > SEA - 3 && c.biome != Biome.DESERT && c.biome != Biome.SWAMP) y = lerp(Math.max(bank, smooth((y - SEA - 14) / 14)), SEA - 3, y);
        c.height = (int) Math.max(12, Math.min(Chunk.HEIGHT - 24, bluffs(x, z, y, 1 - homely)));
        if (c.height < SEA - 4) c.biome = c.biome == Biome.SWAMP && inland > -.2 ? Biome.SWAMP : Biome.OCEAN;
        else if ((c.biome == Biome.FOREST || c.biome == Biome.PLAINS || c.biome == Biome.REDWOOD) && homely < .2 && strange.fractal(px / 300, pz / 300, 2) > .2) c.biome = Biome.MAGIC_FOREST;
        return c;
    }

    /** In places the hills break into steps with steep faces, where the layers of the rock show. The home region keeps its soft land. */
    private double bluffs(int x, int z, double y, double wild) {
        double k = smooth((strange.fractal(x / 210.0 + 70, z / 210.0 - 40, 2) - .02) / .12) * wild, low = SEA + 5;
        if (k <= 0 || y <= low) return y;
        double size = 8, s = (y - low) / size, f = Math.floor(s);
        return lerp(k, y, low + (f + smooth((s - f - .42) / .14)) * size);
    }
    private static final int[] BEDS = {0, 0, 1, 1, 1, 2, 0, 0, 0, 2, 2, 1, 0, 0, 1, 2, 2, 2, 0, 1, 1};
    /** Rock above sea level lies in beds of one to three blocks that rise and dip slowly; each climate has its own set. */
    private Block rock(int x, int y, int z, Biome b) {
        if (y > 18 && marble.at(x / 30.0, y / 16.0, z / 30.0) > .47) return Block.MARBLE;
        if (y < SEA + 1) return Block.STONE;
        int bed = BEDS[Math.floorMod((int) Math.floor(y + marble.fractal(x / 90.0, z / 90.0, 2) * 7), BEDS.length)];
        return switch (b) {
            case DESERT -> bed == 0 ? Block.CLAYSTONE : bed == 1 ? Block.LIMESTONE : Block.SANDSTONE;
            case SNOWY, OCEAN -> bed == 1 ? Block.LIMESTONE : bed == 2 ? Block.SHALE : Block.STONE;
            case REDWOOD, JUNGLE, SWAMP -> bed == 0 ? Block.SHALE : bed == 1 ? Block.STONE : Block.CLAYSTONE;
            default -> bed == 0 ? Block.STONE : bed == 1 ? Block.LIMESTONE : Block.SHALE;
        };
    }

    Column column(int x, int z) {
        Column c = base(x, z);
        Landmark m = near(x, z);
        boolean shore = c.height <= SEA + 1, swamp = c.biome == Biome.SWAMP;
        if (c.height < SEA || shore && !swamp || c.biome == Biome.DESERT) { c.top = c.under = Block.SAND; }
        else { c.top = c.biome == Biome.SNOWY ? Block.SNOWY_GRASS : Block.GRASS; c.under = Block.DIRT; }
        if (m != null) { c.mark = m; c.dist = Math.hypot(x - m.x(), z - m.z()); Structures.shape(this, c, x, z); }
        return c;
    }

    /** The landmark whose reach covers this spot. Centres keep far enough from cell edges that only one can. */
    private Landmark near(int x, int z) {
        for (Landmark m : home) if (within(m, x, z)) return m;
        Landmark m = cell(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
        return m != null && within(m, x, z) ? m : null;
    }
    /** A seep keeps room for the village around it. */
    private static int reach(Landmark m) { return m.kind() == Landmark.Kind.OIL_SEEP ? 75 : m.kind().radius; }
    /** Whether a landmark on the ground reaches closer than this. */
    boolean marked(int x, int z, int gap) {
        for (Landmark m : home) if (Math.hypot(x - m.x(), z - m.z()) < reach(m) + gap) return true;
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) { Landmark m = cell(Math.floorDiv(x, CELL) + dx, Math.floorDiv(z, CELL) + dz); if (m != null && Math.hypot(x - m.x(), z - m.z()) < reach(m) + gap) return true; }
        return false;
    }
    private static boolean within(Landmark m, int x, int z) { long dx = x - m.x(), dz = z - m.z(), r = m.kind().radius + 2; return dx * dx + dz * dz <= r * r; }

    private Landmark cell(int cx, int cz) {
        return cells.computeIfAbsent(Chunk.key(cx, cz), k -> {
            Random r = new Random(mix(cx, 101, cz));
            int x = cx * CELL + MARGIN + r.nextInt(CELL - 2 * MARGIN), z = cz * CELL + MARGIN + r.nextInt(CELL - 2 * MARGIN);
            double roll = r.nextDouble(); long s = r.nextLong();
            if (Math.hypot(x - HOME_X, z - HOME_Z) < HOME_KEEP) return Optional.empty();
            Column c = base(x, z);
            Landmark.Kind kind = c.height < SEA - 5 ? (roll < .35 ? Landmark.Kind.OIL_GEYSER : roll < .6 ? Landmark.Kind.SEA_PAGODA : roll < .85 ? Landmark.Kind.GIANT_TREE_ISLAND : null)
                : c.height <= SEA + 1 ? null : switch (c.biome) {
                    case JUNGLE -> roll < .75 ? Landmark.Kind.VOLCANO : Landmark.Kind.BLOOD_SHRINE;
                    case SNOWY -> roll < .65 ? Landmark.Kind.CRATER_FIELD : Landmark.Kind.OBSIDIAN_ALTAR;
                    case DESERT -> roll < .8 ? Landmark.Kind.OIL_SEEP : null;
                    case SWAMP, OCEAN -> null;
                    default -> roll < .28 ? Landmark.Kind.OIL_POOL : roll < .55 ? Landmark.Kind.OBSIDIAN_ALTAR : roll < .8 ? Landmark.Kind.BLOOD_SHRINE : null;
                };
            return kind == null ? Optional.empty() : Optional.of(new Landmark(kind, x, z, c.height, s));
        }).orElse(null);
    }
    private Landmark slimeCell(int cx, int cz) {
        return slime.computeIfAbsent(Chunk.key(cx, cz), k -> {
            Random r = new Random(mix(cx, 103, cz));
            int x = cx * SLIME_CELL + 30 + r.nextInt(SLIME_CELL - 60), z = cz * SLIME_CELL + 30 + r.nextInt(SLIME_CELL - 60);
            return r.nextDouble() < .55 && base(x, z).height < SLIME_Y - 28 ? Optional.of(new Landmark(Landmark.Kind.SLIME_ISLAND, x, z, SLIME_Y, r.nextLong())) : Optional.empty();
        }).orElse(null);
    }

    /** The landmark this block belongs to, or null. */
    public Landmark at(int x, int y, int z) {
        if (y > SLIME_Y - 16) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            Landmark m = slimeCell(Math.floorDiv(x + dx * 20, SLIME_CELL), Math.floorDiv(z + dz * 20, SLIME_CELL));
            if (m != null && within(m, x, z)) return m;
        }
        return near(x, z);
    }

    /** Centre of the nearest landmark, biome or ruin with this name, or null. */
    public Landmark find(String place, int x, int z) {
        for (Biome b : Biome.values()) if (b.name().equals(place)) {
            for (int r = 0; r < 6000; r += 48) for (int i = 0, n = Math.max(1, r / 12); i < n; i++) {
                int bx = x + (int) (r * Math.cos(2 * Math.PI * i / n)), bz = z + (int) (r * Math.sin(2 * Math.PI * i / n));
                // Well inside, not on the border.
                if (height(bx, bz) > SEA != (b == Biome.OCEAN) && biome(bx, bz) == b && biome(bx + 24, bz) == b && biome(bx - 24, bz) == b && biome(bx, bz + 24) == b && biome(bx, bz - 24) == b) return new Landmark(null, bx, bz, height(bx, bz), 0);
            }
            return null;
        }
        if (ruins.find(place, x, z) instanceof Ruins.Site s) return new Landmark(null, s.x + s.wide / 2, s.z + s.deep + 7, s.y, 0);
        Landmark best = null; double near = Double.MAX_VALUE; boolean sky = place.equals(Landmark.Kind.SLIME_ISLAND.name()); int size = sky ? SLIME_CELL : CELL;
        if (!sky) for (Landmark m : home) if (m.kind().name().equals(place) && Math.hypot(m.x() - x, m.z() - z) < near) { best = m; near = Math.hypot(m.x() - x, m.z() - z); }
        for (int ring = 0; ring < 24 && near > (ring - 1) * size; ring++) for (int dz = -ring; dz <= ring; dz++) for (int dx = -ring; dx <= ring; dx++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
            int cx = Math.floorDiv(x, size) + dx, cz = Math.floorDiv(z, size) + dz; Landmark m = sky ? slimeCell(cx, cz) : cell(cx, cz);
            if (m == null || !m.kind().name().equals(place)) continue;
            double d = Math.hypot(m.x() - x, m.z() - z); if (d < near) { best = m; near = d; }
        }
        return best;
    }

    boolean cave(int x, int y, int z, Column c) {
        // Keep a roof under water and beaches, so that caves do not open into still water.
        if (y < 4 || c.height <= SEA + 5 && y > Math.min(c.height, SEA) - 8) return false;
        if (c.mark != null && (c.mark.kind() == Landmark.Kind.VOLCANO || c.mark.kind() == Landmark.Kind.OIL_GEYSER) || y > c.height - 7 && c.mark != null) return false;
        if (y < 42 && cavern.at(x / 52.0, y / 24.0, z / 52.0) > .42 + Math.max(0, y - 30) * .02) return true;
        double a = caveA.at(x / 34.0, y / 22.0, z / 34.0);
        return Math.abs(a) <= .085 && Math.abs(caveB.at(x / 34.0, y / 22.0, z / 34.0)) < .11;
    }

    public Chunk generate(int cx, int cz) {
        Chunk c = new Chunk(cx, cz); Canvas canvas = new Canvas(c); Column[] cols = new Column[256];
        // One column more on every side, to know where the land drops and slopes.
        Column[] wide = new Column[18 * 18];
        for (int z = 0; z < 18; z++) for (int x = 0; x < 18; x++) wide[z * 18 + x] = column(cx * 16 + x - 1, cz * 16 + z - 1);
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            int wx = cx * 16 + x, wz = cz * 16 + z, i = (z + 1) * 18 + x + 1; Column col = cols[z << 4 | x] = wide[i]; int h = col.height;
            boolean steep = col.mark == null && h - Math.min(Math.min(wide[i - 1].height, wide[i + 1].height), Math.min(wide[i - 18].height, wide[i + 18].height)) >= 3;
            c.biomes[z << 4 | x] = (byte) col.biome.ordinal();
            for (int y = 0; y <= Math.max(h, SEA); y++) {
                Block b;
                if (y == 0 || y < 3 && (mix(wx, y, wz) & 1) == 0) b = Block.BEDROCK;
                else if (y > h) b = col.dry ? Block.AIR : Block.WATER;
                else if (cave(wx, y, wz, col) && !(y <= SEA && lowest(wide, i) < y)) b = y <= LAVA_LEVEL ? Block.LAVA : Block.AIR;
                else if (y == h) b = col.top;
                else if (steep && y >= SEA) b = rock(wx, y, wz, col.biome); // a bare face
                else if (y > h - 4) b = col.under;
                else if (col.under == Block.SAND && y > h - 7) b = Block.SANDSTONE;
                else if (col.under == Block.BASALT && y > 20) b = Block.BASALT;
                else b = rock(wx, y, wz, col.biome);
                c.set(x, y, z, b);
            }
        }
        Random r = new Random(mix(cx, 7, cz));
        veins(c, r, Block.COAL_ORE, 14, 12, 90); veins(c, r, Block.IRON_ORE, 10, 7, 56); veins(c, r, Block.AMBER_STONE, 3, 4, 70);
        // These have their own chance, and gravel comes last, so that a seed keeps the gravel and crystals it had.
        Random m2 = new Random(mix(cx, 13, cz)); veins(c, m2, Block.COPPER_ORE, 9, 9, 80); veins(c, m2, Block.TIN_ORE, 6, 7, 60); veins(c, m2, Block.DIAMOND_ORE, 1, 6, 14);
        veins(c, r, Block.GRAVEL, 5, 26, 70);
        crystals(c, r);
        Set<Landmark> marks = new LinkedHashSet<>();
        for (int i : new int[]{0, 15, 240, 255, 136}) if (cols[i].mark != null) marks.add(cols[i].mark);
        for (Column col : cols) if (col.mark != null) marks.add(col.mark);
        for (Landmark m : marks) Structures.build(this, canvas, m);
        ruins.draw(canvas, cols); works.draw(canvas, cols);
        Flora.trees(this, canvas, cx, cz);
        Flora.ground(this, canvas, cols);
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            Landmark m = slimeCell(Math.floorDiv(cx * 16 + 8 + dx * 30, SLIME_CELL), Math.floorDiv(cz * 16 + 8 + dz * 30, SLIME_CELL));
            if (m != null && marks.add(m)) Structures.build(this, canvas, m);
        }
        slopes(c, wide);
        // Nothing loose hangs over a hole: its lowest block has set hard.
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) for (int y = 1; y < Chunk.HEIGHT; y++) { Block b = c.get(x, y, z); if (b.loose() && !c.get(x, y - 1, z).solid()) c.set(x, y, z, b == Block.SAND ? Block.SANDSTONE : Block.STONE); }
        return c;
    }

    /** Open country, snow, sand and beaches roll softly; woods stay blocky. */
    private boolean soft(int x, int z, Column c) { return c.mark == null && c.height >= SEA && (c.top == Block.SAND || c.biome == Biome.PLAINS || c.biome == Biome.SNOWY) && !cave(x, c.height, z, c); }
    /**
     * Turns single steps into slopes. The height is settled for each corner of the grid from the four columns that meet there, so neighbours always
     * agree, also across chunks. Nothing that carries a tree or a building changes.
     */
    private void slopes(Chunk c, Column[] wide) {
        boolean[] soft = new boolean[wide.length]; for (int i = 0; i < wide.length; i++) soft[i] = soft(c.cx * 16 + i % 18 - 1, c.cz * 16 + i / 18 - 1, wide[i]);
        int[] level = new int[17 * 17];
        for (int z = 0; z < 17; z++) for (int x = 0; x < 17; x++) {
            int low = 999, high = -1, i = z * 18 + x; boolean middle = false, all = true;
            for (int k : new int[]{i, i + 1, i + 18, i + 19}) { low = Math.min(low, wide[k].height); high = Math.max(high, wide[k].height); all &= soft[k]; }
            for (int k : new int[]{i, i + 1, i + 18, i + 19}) middle |= wide[k].height == low + 1;
            level[z * 17 + x] = !all ? -1 : high - low == 1 ? low : high - low == 2 && middle ? low + 1 : -1;
        }
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            Column col = wide[(z + 1) * 18 + x + 1]; int h = col.height, s = Shapes.NATURAL | Shapes.SLOPE;
            for (int i = 0; i < 4; i++) if (level[(z + (i >> 1)) * 17 + x + (i & 1)] != h - 1) s |= 2 << 2 * i;
            Block above = c.get(x, h + 1, z); boolean plant = above.shape == Block.Shape.CROSS;
            if ((s & 255) == 0xAA || c.get(x, h, z) != col.top || c.shape(x, h, z) != 0 || above != Block.AIR && !plant || !c.get(x, h - 1, z).opaque() || c.shape(x, h - 1, z) != 0) continue;
            if ((s & 255) != 0) c.set(x, h, z, col.top, s);
            else { c.set(x, h - 1, z, col.top); c.set(x, h, z, above); c.set(x, h + 1, z, Block.AIR); } // a lone bump
        }
    }

    private static void veins(Chunk c, Random r, Block ore, int count, int size, int top) {
        for (int i = 0; i < count; i++) {
            int x = r.nextInt(16), y = 3 + r.nextInt(top), z = r.nextInt(16);
            for (int j = 0; j < size; j++) {
                if (x >= 0 && x < 16 && z >= 0 && z < 16 && y > 0 && y < Chunk.HEIGHT && layered(c.get(x, y, z))) c.set(x, y, z, ore);
                switch (r.nextInt(3)) {
                    case 0 -> x += r.nextInt(3) - 1;
                    case 1 -> y += r.nextInt(3) - 1;
                    default -> z += r.nextInt(3) - 1;
                }
            }
        }
    }

    /** The lowest land beside a column of the wide grid; the sea stands on whatever lies below it. */
    private static int lowest(Column[] wide, int i) { return Math.min(Math.min(wide[i - 1].height, wide[i + 1].height), Math.min(wide[i - 18].height, wide[i + 18].height)); }
    private static boolean openSky(Chunk c, int x, int y, int z) { while (y < Chunk.HEIGHT) if (c.get(x, y++, z) != Block.AIR) return false; return true; }

    private static boolean layered(Block b) { return b == Block.STONE || b == Block.SHALE || b == Block.LIMESTONE || b == Block.CLAYSTONE; }

    /** Clusters of one element on cave floors; fire keeps to the hot depths. */
    private static void crystals(Chunk c, Random r) {
        for (int i = 0; i < 9; i++) {
            int x = r.nextInt(16), z = r.nextInt(16), y = 8 + r.nextInt(42), kind = r.nextInt(3);
            while (y > 5 && c.get(x, y, z) == Block.AIR && c.get(x, y - 1, z) == Block.AIR) y--;
            Block b = y < 18 ? Block.FIRE_CRYSTAL : kind == 0 ? Block.AIR_CRYSTAL : kind == 1 ? Block.WATER_CRYSTAL : Block.EARTH_CRYSTAL;
            for (int j = 0; j < 7; j++) {
                int px = Math.max(0, Math.min(15, x + r.nextInt(4) - 1)), pz = Math.max(0, Math.min(15, z + r.nextInt(4) - 1));
                for (int py = y + 1; py >= y - 1; py--) if (c.get(px, py, pz) == Block.AIR && c.get(px, py - 1, pz).opaque() && !openSky(c, px, py, pz)) { c.set(px, py, pz, b); break; }
            }
        }
    }

    long mix(int x, int y, int z) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ y * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L; h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return h ^ h >>> 31;
    }
    /** 0 to 1, fixed for each position. */
    double chance(int x, int y, int z) { return (mix(x, y, z) >>> 11) * 0x1p-53; }
}
