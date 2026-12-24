package jaffa.core.ruins;

import jaffa.core.*;
import jaffa.core.history.Way;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Small places above ground, read from text. The letters and the ways to meet uneven ground are explained at the top of ruins.txt. */
public final class RuinSet {
    public static final int LARGEST = 16;
    private static final String LETTERS = ".-#+?%WI=RS~C*arvbgmoiV^><OscXB";
    public enum Meets { LEVEL, FOLLOW, SPAN }
    /** Where people lived, where nobody ever did, either, or only where the world puts it by itself. */
    public enum When { LIVED, WILD, ANY, ALONE }
    /** One line of what a chest may hold: with this chance between least and most of an item. */
    public record Hold(int item, int least, int most, int percent) {}
    /** @param ways who built such things @param first number of the lowest layer; 0 is the ground itself @param layers from low to high, each a list of rows from north to south */
    public record Ruin(String name, Set<Biome> lands, Meets meets, int slope, int weight, Set<Way> ways, When when, Block stone, Block second, Map<Biome, List<Block>> other, List<Hold> holds, int gear, int first, List<List<String>> layers) {
        public int wide() { return layers.getFirst().getFirst().length(); }
        public int deep() { return layers.getFirst().size(); }
        public int last() { return first + layers.size() - 1; }
        /** The letter at x from the west and z from the north, or a dot outside. */
        public char at(int x, int layer, int z) { return x < 0 || z < 0 || x >= wide() || z >= deep() || layer < first || layer > last() ? '.' : layers.get(layer - first).get(z).charAt(x); }
        /** The block of a letter in this kind of land, or null for a dot, which leaves what is there. */
        public Block block(char c, Biome land) {
            List<Block> s = other.getOrDefault(land, List.of(stone, second));
            return switch (c) {
                case '.' -> null; case '-' -> Block.AIR; case '#', '?' -> s.get(0); case '+', '%' -> s.get(1);
                case 'W', 'I' -> land == Biome.REDWOOD ? Block.REDWOOD_LOG : Block.LOG; case '=' -> Block.PLANKS; case 'R', 'V', '^', '>', '<' -> Block.ROOF_TILE; case 'S' -> Block.SCREEN_WALL;
                case '~' -> Block.WATER; case 'C' -> Block.CHEST; case '*' -> Block.FIRE_CRYSTAL; case 'a' -> Block.AIR_CRYSTAL; case 'r' -> Block.RUNE; case 'v' -> Block.VINES;
                case 'b' -> Block.DEAD_BUSH; case 'g' -> Block.TALL_GRASS; case 'm' -> Block.SHIMMERLEAF; case 'o' -> Block.COAL_ORE; case 'i' -> Block.IRON_ORE;
                case 'O' -> Block.WATER_WHEEL; case 's' -> Block.SHAFT; case 'c' -> Block.COG; case 'X' -> Block.CRUSHING_WHEEL; case 'B' -> Block.GEARBOX;
                default -> throw new IllegalArgumentException(name + ": unknown letter " + c);
            };
        }
        /** Has letters that look one way, so it cannot be turned. */
        public boolean fixed() { return layers.stream().flatMap(List::stream).anyMatch(s -> s.chars().anyMatch(c -> "V^><OscXB".indexOf(c) >= 0)); }
    }
    /** The shape of a letter's block, 0 for a whole one. */
    public static int shape(char c) { return switch (c) { case 'V' -> 0x10A0; case '^' -> 0x100A; case '>' -> 0x1088; case '<' -> 0x1022; default -> 0; }; }
    /** The way a machine part of this letter lies. */
    public static int axis(char c) { return c == 'B' ? 1 : 2; }

    private final List<Ruin> all;
    private RuinSet(List<Ruin> all) { this.all = List.copyOf(all); }
    public List<Ruin> all() { return all; }
    /** Those that suit a kind of land. */
    public List<Ruin> in(Biome land) { return all.stream().filter(r -> r.lands.contains(land)).toList(); }

    private static final class Standard {
        static final RuinSet SET = load();
        private static RuinSet load() {
            try (InputStream in = RuinSet.class.getResourceAsStream("/ruins/ruins.txt")) {
                if (in == null) throw new IllegalStateException("ruins.txt is missing");
                return read(new InputStreamReader(in, StandardCharsets.UTF_8));
            } catch (IOException e) { throw new UncheckedIOException(e); }
        }
    }
    /** The ruins that come with the game. */
    public static RuinSet standard() { return Standard.SET; }

    /** Fails with the name of the ruin if the text is wrong. */
    public static RuinSet read(Reader from) throws IOException {
        List<Ruin> out = new ArrayList<>(); List<String> part = new ArrayList<>(); BufferedReader in = new BufferedReader(from);
        // Rows may start with # as well, so only the lines before the first ruin and between ruins can be notes.
        for (String line; (line = in.readLine()) != null; ) {
            if (line.isBlank()) { if (!part.isEmpty()) out.add(one(part)); part.clear(); }
            else if (!part.isEmpty() || !line.startsWith("#")) part.add(line);
        }
        if (!part.isEmpty()) out.add(one(part));
        Set<String> names = new HashSet<>(); for (Ruin r : out) if (!names.add(r.name)) throw new IllegalArgumentException("two ruins are called " + r.name);
        return new RuinSet(out);
    }
    private static Ruin one(List<String> text) {
        String[] w = text.getFirst().trim().split("\\s+"); if (!w[0].equals("ruin") || w.length < 2) throw new IllegalArgumentException("expected a ruin, found: " + text.getFirst());
        String name = w[1];
        try {
            Map<String, String> v = new HashMap<>(Map.of("weight", "10", "gear", "0", "holds", "", "ways", "", "when", "any")); Map<Biome, List<Block>> other = new EnumMap<>(Biome.class);
            for (int i = 2; i < w.length; i++) {
                String[] kv = w[i].split("=", 2); if (kv.length < 2) throw new IllegalArgumentException(w[i]);
                if (Character.isUpperCase(kv[0].charAt(0))) { String[] s = kv[1].split("/"); other.put(Biome.valueOf(kv[0]), List.of(Block.valueOf(s[0]), Block.valueOf(s[1]))); }
                else if (!Set.of("lands", "meets", "slope", "weight", "stone", "second", "holds", "gear", "ways", "when").contains(kv[0])) throw new IllegalArgumentException("unknown word " + kv[0]);
                else v.put(kv[0], kv[1]);
            }
            for (String need : List.of("lands", "meets", "slope", "stone", "second")) if (!v.containsKey(need)) throw new IllegalArgumentException("needs " + need);
            Set<Biome> lands = EnumSet.noneOf(Biome.class); for (String s : v.get("lands").split(",")) lands.add(Biome.valueOf(s));
            if (!lands.containsAll(other.keySet())) throw new IllegalArgumentException("other stone for a land it does not suit");
            Set<Way> ways = EnumSet.allOf(Way.class); if (!v.get("ways").isEmpty()) { ways.clear(); for (String s : v.get("ways").split(",")) ways.add(Way.valueOf(s)); }
            List<Hold> holds = new ArrayList<>(); if (!v.get("holds").isEmpty()) for (String s : v.get("holds").split(",")) holds.add(hold(s));
            int gear = Integer.parseInt(v.get("gear")), slope = Integer.parseInt(v.get("slope")), weight = Integer.parseInt(v.get("weight")); if (gear < 0 || gear > 100 || slope < 0 || weight < 1) throw new IllegalArgumentException("gear, slope or weight");
            Integer first = null; List<List<String>> layers = new ArrayList<>();
            for (int i = 1; i < text.size(); ) {
                var m = java.util.regex.Pattern.compile("layer (-?\\d+)(?:-(-?\\d+))?").matcher(text.get(i).trim()); if (!m.matches()) throw new IllegalArgumentException("expected a layer, found: " + text.get(i));
                int low = Integer.parseInt(m.group(1)), high = m.group(2) == null ? low : Integer.parseInt(m.group(2)); if (first == null) first = low;
                if (low != first + layers.size() || high < low) throw new IllegalArgumentException("layer " + low + " is out of order");
                List<String> rows = new ArrayList<>(); for (i++; i < text.size() && !text.get(i).startsWith("layer"); i++) rows.add(text.get(i));
                for (int n = low; n <= high; n++) layers.add(List.copyOf(rows));
            }
            if (first == null) throw new IllegalArgumentException("no layers");
            int wide = layers.getFirst().isEmpty() ? 0 : layers.getFirst().getFirst().length(), deep = layers.getFirst().size();
            if (wide < 1 || deep < 1 || wide > LARGEST || deep > LARGEST) throw new IllegalArgumentException("1 to " + LARGEST + " blocks on a side");
            for (List<String> l : layers) { if (l.size() != deep) throw new IllegalArgumentException("a layer has " + l.size() + " rows, not " + deep); for (String s : l) { if (s.length() != wide) throw new IllegalArgumentException("a row is not " + wide + " long: " + s); for (char c : s.toCharArray()) if (LETTERS.indexOf(c) < 0) throw new IllegalArgumentException("unknown letter " + c); } }
            Ruin r = new Ruin(name, Collections.unmodifiableSet(lands), Meets.valueOf(v.get("meets").toUpperCase(Locale.ROOT)), slope, weight, Collections.unmodifiableSet(ways), When.valueOf(v.get("when").toUpperCase(Locale.ROOT)), Block.valueOf(v.get("stone")), Block.valueOf(v.get("second")), Collections.unmodifiableMap(other), List.copyOf(holds), gear, first, List.copyOf(layers));
            boolean chest = layers.stream().flatMap(List::stream).anyMatch(s -> s.indexOf('C') >= 0), pier = layers.stream().flatMap(List::stream).anyMatch(s -> s.indexOf('I') >= 0);
            if (chest == (holds.isEmpty() && gear == 0)) throw new IllegalArgumentException("a chest and what it holds belong together");
            if (pier && r.meets != Meets.SPAN) throw new IllegalArgumentException("I is only for places that span");
            return r;
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) { throw new IllegalArgumentException(name + ": " + e.getMessage(), e); }
    }
    private static Hold hold(String s) {
        var m = java.util.regex.Pattern.compile("([A-Z_0-9]+):(\\d+)-(\\d+)@(\\d+)").matcher(s); if (!m.matches()) throw new IllegalArgumentException("not a thing to hold: " + s);
        int item = Items.named(m.group(1)), least = Integer.parseInt(m.group(2)), most = Integer.parseInt(m.group(3)), percent = Integer.parseInt(m.group(4));
        if (item == 0) throw new IllegalArgumentException("there is no " + m.group(1)); if (least < 1 || most < least || percent < 1 || percent > 100) throw new IllegalArgumentException("numbers in " + s);
        return new Hold(item, least, most, percent);
    }
}
