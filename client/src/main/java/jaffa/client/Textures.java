package jaffa.client;

import static org.lwjgl.opengl.GL33C.*;
import jaffa.core.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** All block textures as layers of one array, so a whole chunk draws in a single call. */
final class Textures {
    private static final int SIZE = 32;
    /** Layer per block and face group: 0 top, 1 side, 2 bottom. Fixed after class load, so mesher threads may read it. */
    private static final int[][] LAYERS = new int[Block.values().length][3];
    private static final List<String> NAMES = new ArrayList<>();
    /** Pictures that reach over two by two blocks, as four layers in a row: so walls show no grid. */
    private static final Set<String> FIELDS = Set.of("stone", "dirt");
    /** Green barley looks like green wheat. */
    private static final Map<String, String> SAME = Map.of("barley_crop_2", "wheat_crop_2", "barley_crop_3", "wheat_crop_3");
    private static final BitSet WIDE = new BitSet();
    static {
        for (Block b : Block.values()) if (b != Block.AIR) { LAYERS[b.ordinal()] = new int[]{layer(b.top), layer(b.side), layer(b.bottom)}; }
    }
    static final int CASING_HOLE = layer("casing_hole"), CHAIN = layer("chain"), MOTOR_HOLE = layer("motor_hole"), FURNACE = layer("furnace_front"), FURNACE_LIT = layer("furnace_front_lit"), SPRING_TOP = layer("spring_top"), SPRING_RIM = layer("spring_rim"), PEG = layer("peg");
    /** Quiet surfaces for things with real shape, several strips to a picture: see art/concept/strips.py. */
    static final int IRON_PLATE = layer("iron_plate"), CASING = layer("casing"), METAL = layer("strips_metal"), SOFT = layer("strips_soft"), ODDS = layer("odds"), HEARTH = layer("hearth");
    static final int[] MATERIALS = java.util.Arrays.stream(Items.Material.values()).mapToInt(m -> layer("item_" + m.name().toLowerCase(Locale.ROOT))).toArray();
    /** The streak, then four stages of smoke. */
    static final int[] STARS = {layer("star_trail"), layer("smoke_0"), layer("smoke_1"), layer("smoke_2"), layer("smoke_3")};
    /** Layers of {@link Creatures#HIDES}, in the same order. */
    static final int[] HIDES = Creatures.HIDES.stream().mapToInt(Textures::layer).toArray();
    private static final int[] WHEAT = stages("wheat_crop_"), BARLEY = stages("barley_crop_");
    private static int[] stages(String n) { int[] l = new int[Farming.STEPS + 1]; for (int i = 0; i < l.length; i++) l[i] = layer(n + i); return l; }
    private static final int[][] PLANTS = Arrays.stream(Farming.Plant.values()).map(p -> stages("crop_" + p.name().toLowerCase(Locale.ROOT) + "_")).toArray(int[][]::new);
    static int plant(int note) { Farming.Plant p = Farming.plant(note); return PLANTS[p == null ? 0 : p.ordinal()][note & 3]; }
    static int crop(Block b, int note) { int left = note & 3; return b == Block.CROP ? plant(note) : (b == Block.BARLEY_CROP ? BARLEY : WHEAT)[Math.min(left, Farming.STEPS)]; }
    static final int GLOVE = layer("glove"), SLEEVE = layer("sleeve"), CRACKS = layer("cracks_1"); static { for (int i = 2; i <= Mining.STAGES; i++) layer("cracks_" + i); }
    /** Which dots of a picture are filled, for things held in the hand. */
    private static final Map<Integer, boolean[]> FILLED = new HashMap<>();
    static boolean[] filled(int layer) { if (!FILLED.containsKey(layer)) read(layer); return FILLED.get(layer); }
    static final int GRASS_FRINGE = layer("grass_side_overlay");
    private static int layer(String n) { n = SAME.getOrDefault(n, n); if (FIELDS.contains(n)) { int l = layer(n + "_0"); WIDE.set(l); for (int i = 1; i < 4; i++) layer(n + "_" + i); return l; } if (!NAMES.contains(n)) NAMES.add(n); return NAMES.indexOf(n); }
    /** The layer for a face of the block at x, y, z: for wide pictures the quarter that belongs there. */
    static int field(int layer, int face, int x, int y, int z) { return WIDE.get(layer) ? layer + ((face < 4 ? x : z) & 1) + 2 * ((face < 2 ? z : y) & 1) : layer; }
    static int layers() { return NAMES.size(); }
    private static final int[] AVERAGE = new int[1024];
    /** Mean colour of a block seen from above; known once the textures are loaded. */
    static int average(Block b) { return AVERAGE[layer(b, 0)]; }
    /** The picture of a thing that is shown flat, in the bag and in the hand: materials and what hangs on walls. -1 for what is shown as a block. */
    static int picture(int item) { return item >= Items.PIECES ? -1 : item >= Items.FIRST_MATERIAL ? MATERIALS[item - Items.FIRST_MATERIAL] : Items.block(item).shape == Block.Shape.FITTING ? layer(Items.block(item), 1) : -1; }
    static int layer(Block b, int group) { return LAYERS[b.ordinal()][group]; }

    static int load() {
        int id = glGenTextures();
        glBindTexture(GL_TEXTURE_2D_ARRAY, id);
        glTexImage3D(GL_TEXTURE_2D_ARRAY, 0, GL_RGBA8, SIZE, SIZE, NAMES.size(), 0, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, (int[]) null);
        for (int i = 0; i < NAMES.size(); i++)
            glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, i, SIZE, SIZE, 1, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, read(i));
        glGenerateMipmap(GL_TEXTURE_2D_ARRAY);
        glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_NEAREST_MIPMAP_LINEAR);
        glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAX_LEVEL, 4);
        for (Moving m : MOVING) { m.shown = 0; for (int i = 0; i < 4; i++) m.steps[i] = smaller(pixels(m.name + (i == 0 ? "" : "_f" + i))); }
        return id;
    }

    /** Pictures whose colours take turns. They change in place, so they need no layers of their own and cost the shader nothing. */
    private static final class Moving {
        final String name; final double pace; int shown; final int[][][] steps = new int[4][][];
        /** @param pace seconds for one step */ Moving(String name, double pace) { this.name = name; this.pace = pace; }
    }
    private static final List<Moving> MOVING = List.of(new Moving("hearth", .15), new Moving("water", .45), new Moving("lava", .5), new Moving("hot_meteor", .35), new Moving("rune", .5), new Moving("furnace_front_lit", .15));
    /** Once a frame, with the textures bound. */
    static void animate(double clock) {
        for (Moving m : MOVING) {
            int step = (int) (clock / m.pace) & 3; if (step == m.shown) continue; m.shown = step;
            for (int l = 0; l < 5; l++) glTexSubImage3D(GL_TEXTURE_2D_ARRAY, l, 0, 0, layer(m.name), SIZE >> l, SIZE >> l, 1, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, m.steps[step][l]);
        }
    }
    /** A solid picture and its four halvings, each dot the mean of four. */
    static int[][] smaller(int[] px) {
        int[][] all = new int[5][]; all[0] = px;
        for (int l = 1, n = SIZE / 2; l < 5; l++, n /= 2) { all[l] = new int[n * n]; for (int i = 0; i < n * n; i++) for (int s = 0; s < 32; s += 8) { int at = i / n * 4 * n + i % n * 2, sum = 2; for (int k : new int[]{at, at + 1, at + 2 * n, at + 2 * n + 1}) sum += all[l - 1][k] >>> s & 255; all[l][i] |= sum / 4 << s; } }
        return all;
    }

    private static int[] pixels(String name) {
        try (InputStream in = Textures.class.getResourceAsStream("/textures/" + name + ".png")) {
            if (in == null) throw new FileNotFoundException("texture " + name);
            BufferedImage img = ImageIO.read(in);
            if (img.getWidth() != SIZE || img.getHeight() != SIZE) throw new IOException(name + " is not 32x32");
            return img.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    private static int[] read(int layer) {
        int[] px = pixels(NAMES.get(layer));
        // Holes take the average colour, so distant leaves do not blend towards black.
        long r = 0, g = 0, b = 0, n = 0;
        for (int p : px) if (p >>> 24 != 0) { r += p >> 16 & 255; g += p >> 8 & 255; b += p & 255; n++; }
        { boolean[] f = new boolean[px.length]; for (int i = 0; i < f.length; i++) f[i] = px[i] >>> 24 > 127; FILLED.put(layer, f); }
        AVERAGE[layer] = (int) (r / n << 16 | g / n << 8 | b / n);
        for (int i = 0; i < px.length; i++) if (px[i] >>> 24 == 0) px[i] = (int) (r / n << 16 | g / n << 8 | b / n);
        return px;
    }
}
