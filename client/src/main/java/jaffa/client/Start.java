package jaffa.client;

import jaffa.core.*;
import java.util.*;

/**
 * The first minutes of survival: new things find their own place in the bar, a few recipes are pointed out once, and whoever is stuck gets a word of help.
 * Whoever does all this unaided sees none of the help.
 */
final class Start {
    /** Pointed out when they can be made for the first time, in this order. */
    private static final int[] TOLD = {Items.of(Block.PLANKS), Items.of(Items.Material.STICK), Items.of(Items.Material.WOODEN_PICKAXE), Items.of(Block.FURNACE), Items.of(Block.TORCH), Items.of(Block.CHEST), Items.of(Block.PRESS)};
    /** Seconds: between two recipes, without a broken block until help comes, that a line of help stays. */
    static final double APART = 20, STUCK = 90, HELP = 12;
    private static final int KINDS = 5;
    private final Settings settings; private final Hud hud;
    /** Names of what this player had in this world, and "+name" of what was pointed out. */
    final Set<String> known = new LinkedHashSet<>();
    private Map<Integer, Integer> had; private double clock, toldAt = -APART, helpAt, lookAt; private String helps;

    Start(Settings settings, Hud hud) { this.settings = settings; this.hud = hud; }

    /** Survival begins or goes on. What is in the bag already is nothing new. @param before what {@link #known} was, or null if nobody kept it */
    void begin(String before, Map<Integer, Integer> bag) {
        if (before != null) for (String s : before.split(" ")) if (!s.isEmpty()) known.add(s); had = new HashMap<>(bag); for (int i : bag.keySet()) known.add(Items.name(i)); if (before == null) for (int i : TOLD) known.add("+" + Items.name(i));
    }
    void end() { had = null; helps = null; hud.hint(null); }

    /** The bag is different now. @param chest things come out of a chest, where the player chose them, and find no place by themselves */
    void bag(Map<Integer, Integer> bag, int[][] bars, int[][] families, boolean chest) {
        if (had == null) return; for (int item : bag.keySet()) if (!had.containsKey(item) && !chest && known.add(Items.name(item)) && settings.fill && item < Items.PIECES) place(item, bars, families); had = new HashMap<>(bag);
    }
    /** Into the first free place of the first bar, or a tool into that of a lesser one. Nothing else is moved. */
    private static void place(int item, int[][] bars, int[][] families) {
        for (int[] b : bars) for (int i : b) if (i == item) return; Items.Tool t = Items.tool(item);
        if (t != Items.Tool.NONE) for (int r = 0; r < bars.length; r++) for (int i = 0; i < bars[r].length; i++) if (Items.tool(bars[r][i]) == t && Items.tier(bars[r][i]) < Items.tier(item)) { bars[r][i] = item; families[r][i] = 0; return; }
        for (int i = 0; i < bars[0].length; i++) if (bars[0][i] == 0) { bars[0][i] = item; families[0][i] = 0; return; }
    }

    void broke() { did("dig"); }
    void opened() { did("bag"); }
    private void did(String what) { settings.learn(what); if (what.equals(helps)) { helps = null; hud.hint(null); } }

    /** @param dt seconds of play  @param now the clock of the {@link Hud}  @param busy the bag is open or something is being typed */
    void update(double dt, double now, boolean busy) {
        if (had == null) return; clock += dt; if (busy || !settings.tips) { if (helps != null) hud.hint(null); return; }
        if (helps != null) { hud.hint(line(helps)); if (clock - helpAt > HELP) did(helps); }
        else if (clock > STUCK && !settings.learned.contains("dig")) help("dig"); else if (had.size() >= KINDS && !settings.learned.contains("bag")) help("bag");
        if (clock < lookAt || clock - toldAt < APART) return; lookAt = clock + .25;
        for (int item : TOLD) { String name = Items.name(item); if (known.contains("+" + name)) continue; if (known.contains(name)) { known.add("+" + name); continue; } if (can(item)) { known.add("+" + name); toldAt = clock; hud.canMake(item, now); return; } }
    }
    private void help(String what) { helps = what; helpAt = clock; hud.hint(line(what)); }
    private static String line(String what) { return what.equals("dig") ? "Hold [left] on a tree. It won't mind." : "Getting heavy. [E] opens your bag."; }
    private boolean can(int item) { for (Items.Recipe r : Items.recipes()) if (r.out().item() == item && r.byHand() && r.affordable(had)) return true; return false; }
}
