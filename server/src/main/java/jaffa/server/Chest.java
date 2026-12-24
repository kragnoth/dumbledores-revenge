package jaffa.server;

import java.util.*;

/** What lies in one chest. */
final class Chest {
    static final int KINDS = 48, ROOM = 4096;
    final Map<Integer, Integer> items = new LinkedHashMap<>();
    private int total() { return items.values().stream().mapToInt(i -> i).sum(); }
    /** Returns how many fitted. */
    int put(int item, int n) {
        if (!items.containsKey(item) && items.size() >= KINDS) return 0;
        n = Math.min(n, ROOM - total()); if (n > 0) jaffa.core.Items.gain(items, item, n);
        return Math.max(0, n);
    }
    /** Of these only one can be taken; then the others are gone, and this says which it was. */
    private Set<Integer> choice = Set.of(); int took;
    void oneOf(int[] pieces) { choice = new HashSet<>(); for (int i : pieces) choice.add(i); }
    int take(int item, int n) {
        int have = items.getOrDefault(item, 0); n = Math.min(n, have); if (n <= 0) return 0;
        if (n == have) items.remove(item); else items.put(item, have - n);
        if (choice.contains(item)) { items.keySet().removeAll(choice); choice = Set.of(); took = item; }
        return n;
    }
}
