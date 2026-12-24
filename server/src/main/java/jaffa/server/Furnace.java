package jaffa.server;

import jaffa.core.Items;
import java.util.*;

/** Smelts by itself as long as it has something to smelt, fuel, and room for what comes out. */
final class Furnace {
    static final int IN = 0, FUEL = 1, OUT = 2, MOST = 64;
    final int[] item = new int[3], count = new int[3];
    /** Ticks of fire left, what the last fuel gave, and ticks spent on the thing in work. */
    int fire, full, done;

    boolean lit() { return fire > 0; }
    private boolean works() { int made = item[IN] == 0 ? 0 : Items.smelt(item[IN]); return made != 0 && (item[OUT] == 0 || item[OUT] == made && count[OUT] < MOST); }
    boolean tick() { return tick(false); }
    /** One tick. True if it changed what lies in it. @param above whether a pan or pot on top has work and wants the fire too */
    boolean tick(boolean above) {
        boolean changed = false;
        if (fire == 0 && item[FUEL] != 0 && (works() || above)) { fire = full = Items.fuel(item[FUEL]); remove(FUEL, 1); changed = true; }
        if (fire == 0) { done = 0; return changed; }
        fire--;
        if (!works()) { done = 0; return changed; }
        if (++done < Items.SMELT_TICKS) return changed;
        done = 0; int made = Items.smelt(item[IN]); remove(IN, 1); item[OUT] = made; count[OUT]++; return true;
    }
    private void remove(int slot, int n) { if ((count[slot] -= n) <= 0) { count[slot] = 0; item[slot] = 0; } }

    /** Puts things where they belong: what can be smelted goes in, unless something else lies there; then, or else, it may be fuel. Returns how many fitted. */
    int put(int what, int n) {
        for (int slot : new int[]{IN, FUEL}) {
            if (slot == IN ? Items.smelt(what) == 0 : Items.fuel(what) == 0) continue;
            if (item[slot] != 0 && item[slot] != what) continue;
            int fit = Math.min(n, MOST - count[slot]); if (fit <= 0) continue;
            item[slot] = what; count[slot] += fit; return fit;
        }
        return 0;
    }
    /** What came out goes first. Returns how many there were. */
    int take(int what, int n) {
        int got = 0; for (int slot : new int[]{OUT, IN, FUEL}) if (item[slot] == what && what != 0) { int k = Math.min(n - got, count[slot]); if (k > 0) { remove(slot, k); got += k; } }
        return got;
    }
}
