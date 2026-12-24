package jaffa.core.dungeon;

import jaffa.core.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToIntFunction;

/** Remembers the dungeon of each landmark of one world. Working one out takes several milliseconds, far too long to do for every chunk. Safe to ask from any thread. */
public final class Dungeons {
    private final Terrain land; private final int most; private final ToIntFunction<Landmark> tier; private final Map<Landmark, Optional<Dungeon>> known = new ConcurrentHashMap<>();
    /** @param most floors wanted @param tier 0 near home to 3 far away */
    public Dungeons(Terrain land, int most, ToIntFunction<Landmark> tier) { this.land = land; this.most = most; this.tier = tier; }
    /** The same one every time, or null if there is none. */
    public Dungeon under(Landmark m) { return known.computeIfAbsent(m, k -> Optional.ofNullable(Dungeon.under(land, k, most, tier.applyAsInt(k)))).orElse(null); }
}
