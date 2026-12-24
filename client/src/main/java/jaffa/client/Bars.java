package jaffa.client;

import jaffa.core.*;
import java.util.*;

/** What lies in the four hotbars, as words: a line for each bar, "stone:3" being stone in shape 3. Building for free and survival have bars of their own. */
final class Bars {
    final int[][] items = new int[Screen.ROWS][Screen.COLUMNS], families = new int[Screen.ROWS][Screen.COLUMNS];

    static Bars of(int[][] items, int[][] families) { Bars b = new Bars(); for (int r = 0; r < Screen.ROWS; r++) { b.items[r] = items[r].clone(); b.families[r] = families[r].clone(); } return b; }
    static Bars of(Screen s) { return of(s.hotbars, s.families); }
    /** What a line does not tell stays as it is. */
    Bars read(List<String> lines) {
        for (int r = 0; r < Math.min(Screen.ROWS, lines.size()); r++) {
            if (lines.get(r).isBlank()) continue; String[] n = lines.get(r).split(" ", -1);
            for (int i = 0; i < Math.min(Screen.COLUMNS, n.length); i++) { String[] p = n[i].split(":"); items[r][i] = Items.named(p[0]); families[r][i] = p.length > 1 && p[1].matches("[0-8]") ? p[1].charAt(0) - '0' : 0; }
        }
        return this;
    }
    List<String> lines() {
        List<String> out = new ArrayList<>(); for (int r = 0; r < Screen.ROWS; r++) { StringJoiner s = new StringJoiner(" "); for (int i = 0; i < Screen.COLUMNS; i++) s.add(Items.name(items[r][i]) + (families[r][i] == 0 ? "" : ":" + families[r][i])); out.add(s.toString()); }
        return out;
    }
    void show(Screen s) { for (int r = 0; r < Screen.ROWS; r++) { System.arraycopy(items[r], 0, s.hotbars[r], 0, Screen.COLUMNS); System.arraycopy(families[r], 0, s.families[r], 0, Screen.COLUMNS); } }
}
