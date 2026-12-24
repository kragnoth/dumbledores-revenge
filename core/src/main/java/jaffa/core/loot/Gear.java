package jaffa.core.loot;

import java.util.*;

/** Single pieces of gear. Each has its own number from {@link #FIRST} up, so bags, chests and belts can carry it like any other item. */
public final class Gear {
    public static final int FIRST = jaffa.core.Items.GEAR;
    /** The most entries a piece can hold: three before the name, three after it, and one from the altar. */
    static final int MOST_AFFIXES = 7;
    private Gear() {}
    public static boolean is(int item) { return item >= FIRST; }
    /** The lowest bits of a number say what the piece is made as, so that it can be drawn and used where nothing else is known of it. */
    static final int BASES = 32;
    public static Base base(int id) { Base[] all = Base.values(); return all[Math.min(all.length - 1, id & BASES - 1)]; }

    public enum Slot {
        WEAPON('W', 1), DIGGER('D', 2), HEAD('H', 1), BODY('B', 1), FEET('F', 1);
        final char letter;
        /** How many workmanship rolls: damage; digging then damage; armour. */
        final int works;
        Slot(char letter, int works) { this.letter = letter; this.works = works; }
        public boolean held() { return this == WEAPON || this == DIGGER; }
    }

    public enum Material {
        WOOD(Grade.JOURNEYMAN, .4), STONE(Grade.GEARWROUGHT, .6), IRON(Grade.GEARWROUGHT, 1);
        /** The best grade, and the highest affix roll, this material can take. */
        public final Grade best; public final double cap;
        Material(Grade best, double cap) { this.best = best; this.cap = cap; }
    }

    /** The order is saved: only ever append. Colour is 0xAARRGGBB. */
    public enum Grade {
        SHODDY(0xFF9A9A9A, 20, .75, 1, 1, 0, 1, 0, .35, .75, 1), COMMON(0xFFFFFFFF, 45, .88, 0, 0, 0, 0, .15, .70, 1, 1), JOURNEYMAN(0xFF6FA8FF, 27, 1.10, 1, 2, 0, .60, .30, .80, 1.1, 2),
        MASTERWORK(0xFFFFE45C, 7.6, 1.35, 3, 4, .25, .85, .50, .95, 1.25, 4), GEARWROUGHT(0xFFFFB000, .4, 1.50, 5, 6, .60, 1, .70, 1, 1.5, 8),
        UNIQUE(0xFFFF7A3C, 0, 1, 0, 0, 0, 0, .75, .75, 1.5, 8), SET(0xFF5CE07A, 0, 1, 2, 2, .25, .85, .50, .95, 1.25, 4);
        public final int colour; public final double weight, growth;
        /** Flaws for shoddy gear, affixes for the rest. */
        public final int fewest, most;
        public final double rollLow, rollHigh, workLow, workHigh, durability; public final int scrap;
        Grade(int colour, double weight, double growth, int fewest, int most, double rollLow, double rollHigh, double workLow, double workHigh, double durability, int scrap) {
            this.colour = colour; this.weight = weight; this.growth = growth; this.fewest = fewest; this.most = most; this.rollLow = rollLow; this.rollHigh = rollHigh;
            this.workLow = workLow; this.workHigh = workHigh; this.durability = durability; this.scrap = scrap;
        }
        /** Good finds hide what they can do until they are appraised. */
        public boolean hidden() { return ordinal() >= MASTERWORK.ordinal(); }
        public String title() { return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT); }
    }

    /** What a piece is made as. The order is saved: only ever append. The plain numbers are placeholders until the game has tools and health. */
    public enum Base {
        WOODEN_SWORD(Slot.WEAPON, Material.WOOD, 60, 3.6, 2, 0, 0), STONE_SWORD(Slot.WEAPON, Material.STONE, 130, 4.8, 2, 0, 0), IRON_SWORD(Slot.WEAPON, Material.IRON, 250, 6, 2, 0, 0),
        WOODEN_HAMMER(Slot.WEAPON, Material.WOOD, 60, 5.4, 1.1, 0, 0), STONE_HAMMER(Slot.WEAPON, Material.STONE, 130, 7.2, 1.1, 0, 0), IRON_HAMMER(Slot.WEAPON, Material.IRON, 250, 9, 1.1, 0, 0),
        WOODEN_PICKAXE(Slot.DIGGER, Material.WOOD, 60, 2.4, 1.6, 2, 0), STONE_PICKAXE(Slot.DIGGER, Material.STONE, 130, 3.2, 1.6, 4, 0), IRON_PICKAXE(Slot.DIGGER, Material.IRON, 250, 4, 1.6, 6, 0),
        WOODEN_AXE(Slot.DIGGER, Material.WOOD, 60, 4.2, 1.4, 2, 0), STONE_AXE(Slot.DIGGER, Material.STONE, 130, 5.6, 1.4, 4, 0), IRON_AXE(Slot.DIGGER, Material.IRON, 250, 7, 1.4, 6, 0),
        WOODEN_SHOVEL(Slot.DIGGER, Material.WOOD, 60, 1.8, 1.6, 2, 0), STONE_SHOVEL(Slot.DIGGER, Material.STONE, 130, 2.4, 1.6, 4, 0), IRON_SHOVEL(Slot.DIGGER, Material.IRON, 250, 3, 1.6, 6, 0),
        IRON_HELMET(Slot.HEAD, Material.IRON, 160, 0, 0, 0, 2), IRON_CHESTPLATE(Slot.BODY, Material.IRON, 240, 0, 0, 0, 6), IRON_BOOTS(Slot.FEET, Material.IRON, 190, 0, 0, 0, 2);
        public final Slot slot; public final Material material; public final int durability;
        /** Swings are per second, digging is how many times faster than a hand. */
        public final double damage, swings, digging, armour;
        Base(Slot slot, Material material, int durability, double damage, double swings, double digging, double armour) {
            this.slot = slot; this.material = material; this.durability = durability; this.damage = damage; this.swings = swings; this.digging = digging; this.armour = armour;
        }
        /** The same thing without a grade. */
        public int item() { return jaffa.core.Items.of(jaffa.core.Items.Material.valueOf(name())); }
        public String title() {
            StringBuilder s = new StringBuilder();
            for (String w : name().split("_")) s.append(s.isEmpty() ? "" : " ").append(w.charAt(0)).append(w.substring(1).toLowerCase(Locale.ROOT));
            return s.toString();
        }
    }

    /** UNAPPRAISED hides and stops the affixes, TEMPERED has been on the altar, FOUND was not crafted, OVERREACHING has a first affix a little above its limit. */
    public static final int UNAPPRAISED = 1, TEMPERED = 2, FOUND = 4, OVERREACHING = 8;
    static final double OVERREACH = 1.15;

    /** @param amount 0 to 255: how far between the affix's least and most */
    public record Roll(Affix affix, int amount) {
        public Roll { Objects.requireNonNull(affix); if ((amount & ~255) != 0) throw new IllegalArgumentException("roll " + amount); }
    }

    /**
     * One piece; never changes, so a new state is a new piece with the same id.
     * @param wear    points of durability used up
     * @param rerolls how often the bench has rolled an affix again; sets the price of the next time
     * @param special which {@link Unique} or {@link GearSet}, or -1
     * @param title   two word numbers for {@link GearText}, or -1
     * @param seed    decides altar and bench; never tell a client
     * @param work    workmanship rolls, 0 to 255, one for each number of the slot
     */
    public record Piece(int id, Base base, Grade grade, int flags, int wear, int rerolls, int special, int title, long seed, List<Integer> work, List<Roll> affixes) {
        public Piece {
            Objects.requireNonNull(base); Objects.requireNonNull(grade); work = List.copyOf(work); affixes = List.copyOf(affixes);
            if (!is(id)) throw new IllegalArgumentException("not a gear number: " + id);
            if ((flags & ~15) != 0 || wear < 0 || wear > 0xFFFF || rerolls < 0 || rerolls > 255) throw new IllegalArgumentException("flags, wear or rerolls out of range");
            if (work.size() != base.slot.works || affixes.size() > MOST_AFFIXES) throw new IllegalArgumentException("wrong number of rolls");
            for (int w : work) if ((w & ~255) != 0) throw new IllegalArgumentException("workmanship " + w);
            int kinds = grade == Grade.UNIQUE ? Unique.values().length : grade == Grade.SET ? GearSet.values().length : 0;
            if (special < -1 || special >= kinds || kinds > 0 && special < 0 && (flags & UNAPPRAISED) == 0) throw new IllegalArgumentException("special " + special + " on " + grade);
        }
        public boolean has(int flag) { return (flags & flag) != 0; }
        public Unique unique() { return grade == Grade.UNIQUE && special >= 0 ? Unique.values()[special] : null; }
        public GearSet set() { return grade == Grade.SET && special >= 0 ? GearSet.values()[special] : null; }

        /** What the player is shown, 1 to 10. */
        public int workmanship() { double sum = 0; for (int w : work) sum += w / 255.0; return 1 + (int) Math.round(9 * sum / work.size()); }
        /** How much workmanship multiplies this number of the base; 1 where it has no say. */
        public double work(Stat s) {
            return switch (s) {
                case DAMAGE -> base.slot.held() ? .80 + .50 * work.get(base.slot == Slot.DIGGER ? 1 : 0) / 255 : 1;
                case DIGGING -> base.slot == Slot.DIGGER ? .85 + .35 * work.get(0) / 255 : 1;
                case ARMOUR -> base.slot.held() ? 1 : .80 + .45 * work.get(0) / 255;
                default -> 1;
            };
        }
        /** The strength of the affix in this place. */
        public double value(int index) {
            Roll r = affixes.get(index); double v = r.affix.value(r.amount) * (index == 0 && has(OVERREACHING) ? OVERREACH : 1);
            return r.affix.stat.whole() ? Math.round(v) : v;
        }
        /** The sum of its own affixes for one number, prices included; 0 while it is unappraised. */
        public double affix(Stat s) {
            double sum = 0; if (has(UNAPPRAISED)) return 0;
            for (int i = 0; i < affixes.size(); i++) { Affix a = affixes.get(i).affix; if (a.stat == s) sum += value(i); if (a.price == s) sum += a.priceValue; }
            return sum;
        }
        public int durability() { return Math.max(1, (int) Math.round(base.durability * grade.durability * Math.max(.1, 1 + affix(Stat.DURABILITY)))); }
        /** A broken piece is kept, does nothing, and can be mended. */
        public boolean broken() { return wear >= durability(); }
        public double worn() { return Math.min(1, (double) wear / durability()); }
        /** How many points one use costs. */
        public double wearPerUse() { return 1 + affix(Stat.WEAR_RATE); }

        public Piece withWear(int points) { return new Piece(id, base, grade, flags, Math.max(0, Math.min(durability(), points)), rerolls, special, title, seed, work, affixes); }
        /** With the same share of its durability gone as that piece, so that no change of affixes breaks or mends it. */
        Piece wornAs(Piece o) { return withWear((int) Math.min(durability(), (long) o.wear * durability() / o.durability())); }
        Piece withFlags(int f) { return new Piece(id, base, grade, f, 0, rerolls, special, title, seed, work, affixes).wornAs(this); }
        Piece withAffixes(int f, int times, List<Roll> list) { return new Piece(id, base, grade, f, 0, times, special, title, seed, work, list).wornAs(this); }
        /** With another name of two words, such as a relic keeps. */
        public Piece named(int words) { return new Piece(id, base, grade, flags, wear, rerolls, special, words, seed, work, affixes); }
        /** What the marking bench does, for free. */
        public Piece appraised() { return withFlags(flags & ~UNAPPRAISED); }
        /** What a client may know: never the seed, and of an unappraised piece only what can be seen. Send this and nothing else. */
        public Piece shown() {
            return has(UNAPPRAISED) ? new Piece(id, base, grade, flags & ~OVERREACHING, wear, rerolls, -1, -1, 0, work, List.of()) : new Piece(id, base, grade, flags, wear, rerolls, special, title, 0, work, affixes);
        }
    }
}
