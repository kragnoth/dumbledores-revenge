package jaffa.core;

import java.util.*;

/** What a player has seen from afar and where they have been: one line and one stamp for each kind of place, never for every one of them. */
public final class TravelBook {
    /** @param from side it was first seen from, an index into {@link Skyline#WAYS}, or -1 if found without being seen before  @param stamped has been there */
    public record Page(int from, boolean stamped) {}
    private final Map<Landmark.Kind, Page> pages = new EnumMap<>(Landmark.Kind.class);

    public Map<Landmark.Kind, Page> pages() { return Collections.unmodifiableMap(pages); }
    /** False if this kind is in the book already. */
    public boolean see(Landmark.Kind k, int from) { return pages.putIfAbsent(k, new Page(from, false)) == null; }
    /** False if it has its stamp already. */
    public boolean visit(Landmark.Kind k) { Page p = pages.get(k); if (p != null && p.stamped) return false; pages.put(k, new Page(p == null ? -1 : p.from, true)); return true; }

    public String save() { StringBuilder s = new StringBuilder(); pages.forEach((k, p) -> s.append(k).append(':').append(p.from).append(p.stamped ? ":been " : " ")); return s.toString().trim(); }
    /** Leaves out what it does not know. */
    public static TravelBook load(String text) {
        TravelBook b = new TravelBook();
        for (String s : text == null ? new String[0] : text.trim().split("\\s+")) {
            var m = java.util.regex.Pattern.compile("([A-Z_]+):(-1|[0-7])(:been)?").matcher(s); if (!m.matches()) continue;
            for (Landmark.Kind k : Landmark.Kind.values()) if (k.name().equals(m.group(1))) b.pages.put(k, new Page(Integer.parseInt(m.group(2)), m.group(3) != null));
        }
        return b;
    }
}
