package jaffa.core;

import java.util.*;

/** How a player looks: one small number for every part. Parts and choices are only ever added at the end, so that old files keep their meaning. */
public record Avatar(List<Integer> picks) {
    /** On their own, so that it does not matter whether the parts or the look are loaded first. */
    private static final class Colours {
        static final int[] SKINS = {0xF7DCC4, 0xF0C7A2, 0xE0AC7E, 0xCC9060, 0xB57748, 0x99603A, 0x7D4A2D, 0x633823, 0x4A291C, 0x351D17};
        static final int[] HAIRS = {0x1E1A1C, 0x3A2720, 0x5E3A24, 0x8A5530, 0xB87A3A, 0xDDB25C, 0xEDE0B0, 0xB3452A, 0x9A9A9A, 0xE8E6E0, 0x3E7C78, 0x8C4A7E};
        static final int[] IRISES = {0x4A2E1E, 0x8A5A2A, 0x5C7A3A, 0x3E6FA0, 0x6A747C, 0x2A9A8C};
        static final int[] CLOTH = {0x2B2D33, 0x5B5F66, 0xA7A59B, 0xEFE6D0, 0x7A4B2A, 0xB5793C, 0xE3A52E, 0xD96B27, 0xB5352E, 0x7E2740, 0xD98BA0, 0x5E3F78, 0x2F4F86, 0x4C97B8, 0x3B7A45, 0x8FA23A};
    }

    /** What can be chosen: a colour, or one of several shapes. */
    public enum Part {
        SKIN(Colours.SKINS), HAIR("none", "cropped", "side sweep", "curls", "puffs", "long", "braid", "topknot", "locs", "wild"), HAIR_COLOUR(Colours.HAIRS),
        EYES("round", "sleepy", "sharp", "wide", "lashes", "wink"), EYE_COLOUR(Colours.IRISES), MOUTH("smile", "flat", "grin", "smirk", "open"), EXTRA("none", "freckles", "stubble", "beard", "moustache", "soot"),
        TOP("work shirt", "dungarees", "welder's coat", "jumper", "waistcoat", "poncho", "rain jacket", "tunic"), TOP_COLOUR(Colours.CLOTH), TOP_TRIM(Colours.CLOTH),
        LEGS("trousers", "shorts", "long skirt", "patched", "waders"), LEGS_COLOUR(Colours.CLOTH), BOOTS("work", "wrapped", "rubber", "riveted"), BOOTS_COLOUR(Colours.CLOTH), GLOVES("work", "wrapped", "rubber", "riveted"), GLOVES_COLOUR(Colours.CLOTH),
        HAT("none", "flat cap", "straw hat", "bandana", "hard hat", "wool hat", "headscarf", "wide brim"), HAT_COLOUR(Colours.CLOTH), GOGGLES("none", "on the brow", "over the eyes", "round glasses", "eyepatch"),
        BACK("none", "satchel", "bedroll", "toolbox", "basket"), BACK_COLOUR(Colours.CLOTH);

        /** Colours as 0xRRGGBB, or null if this is a shape. */
        private final int[] colours; private final List<String> names;
        Part(int[] colours) { this.colours = colours; names = List.of(); }
        Part(String... names) { colours = null; this.names = List.of(names); }
        public boolean colour() { return colours != null; }
        public int count() { return colour() ? colours.length : names.size(); }
        public int rgb(int choice) { return colours[choice]; }
        public String name(int choice) { return names.get(choice); }
    }
    private static final Part[] PARTS = Part.values();
    /** Somebody to start from, also in hidden runs. */
    public static final Avatar PLAIN = new Avatar(List.of()).with(Part.SKIN, 4).with(Part.HAIR, 3).with(Part.HAIR_COLOUR, 1).with(Part.TOP, 1).with(Part.TOP_COLOUR, 12).with(Part.TOP_TRIM, 6).with(Part.LEGS_COLOUR, 12).with(Part.BOOTS_COLOUR, 4).with(Part.GLOVES_COLOUR, 5).with(Part.GOGGLES, 1);

    /** Whatever is missing or does not exist becomes the first choice. */
    public Avatar {
        List<Integer> clean = new ArrayList<>();
        for (Part p : PARTS) { Integer n = p.ordinal() < picks.size() ? picks.get(p.ordinal()) : null; clean.add(n == null || n < 0 || n >= p.count() ? 0 : n); }
        picks = List.copyOf(clean);
    }
    public int get(Part p) { return picks.get(p.ordinal()); }
    public int rgb(Part p) { return p.rgb(get(p)); }
    public Avatar with(Part p, int choice) { List<Integer> n = new ArrayList<>(picks); n.set(p.ordinal(), choice); return new Avatar(n); }

    /** One line for each part, for a file that people can read too. */
    public List<String> lines() { return Arrays.stream(PARTS).map(p -> p.name().toLowerCase(Locale.ROOT) + "=" + get(p)).toList(); }
    /** Lines that make no sense are passed over. */
    public static Avatar of(List<String> lines) {
        Avatar a = new Avatar(List.of());
        for (String l : lines) for (Part p : PARTS) if (l.trim().toLowerCase(Locale.ROOT).matches(p.name().toLowerCase(Locale.ROOT) + "=[0-9]{1,4}")) a = a.with(p, Integer.parseInt(l.trim().substring(p.name().length() + 1)));
        return a;
    }

    /** Somebody else in everything. */
    public static Avatar random(Random r) { return PLAIN.mix(r, PARTS); }
    /** Other choices for these parts only. Trousers stand out from the top, and most people wear no hat and carry nothing. */
    public Avatar mix(Random r, Part... parts) {
        Avatar a = this; List<Part> in = Arrays.asList(parts);
        for (Part p : parts) a = a.with(p, (p == Part.HAT || p == Part.BACK || p == Part.EXTRA || p == Part.GOGGLES) && r.nextInt(5) < 3 ? 0 : p == Part.HAIR_COLOUR && r.nextInt(4) > 0 ? r.nextInt(8) : r.nextInt(p.count()));
        for (int i = 0; i < 50 && in.contains(Part.LEGS_COLOUR) && Math.abs(bright(a.rgb(Part.LEGS_COLOUR)) - bright(a.rgb(Part.TOP_COLOUR))) < 30; i++) a = a.with(Part.LEGS_COLOUR, r.nextInt(Colours.CLOTH.length));
        for (int i = 0; i < 50 && in.contains(Part.TOP_TRIM) && Math.abs(bright(a.rgb(Part.TOP_TRIM)) - bright(a.rgb(Part.TOP_COLOUR))) < 30; i++) a = a.with(Part.TOP_TRIM, r.nextInt(Colours.CLOTH.length));
        return a;
    }
    /** How bright a colour looks, 0 to 255. */
    public static double bright(int rgb) { return (rgb >> 16 & 255) * .3 + (rgb >> 8 & 255) * .59 + (rgb & 255) * .11; }
}
