package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.Avatar.Part;
import java.util.*;
import org.junit.jupiter.api.Test;

class AvatarTest {
    @Test void aLookComesBackFromItsLines() { Random r = new Random(1); for (int i = 0; i < 200; i++) { Avatar a = Avatar.random(r); assertEquals(a, Avatar.of(a.lines())); } }
    @Test void badLinesHarmNothing() {
        Avatar a = Avatar.of(List.of("", "hair=99", "eyes=-1", "mouth=x", "top=3", "wings=2", "skin = 4", "legs=99999999999", "HAT=2")); assertEquals(0, a.get(Part.HAIR)); assertEquals(0, a.get(Part.EYES)); assertEquals(3, a.get(Part.TOP)); assertEquals(2, a.get(Part.HAT)); assertEquals(0, a.get(Part.LEGS));
        assertEquals(new Avatar(List.of()), Avatar.of(List.of())); assertEquals(new Avatar(List.of(3)), new Avatar(List.of()).with(Part.SKIN, 3)); assertEquals(0, a.with(Part.SKIN, 77).get(Part.SKIN));
    }
    @Test void chanceReachesEveryChoiceAndMixingLeavesTheRest() {
        Random r = new Random(2); Map<Part, Set<Integer>> seen = new EnumMap<>(Part.class); for (int i = 0; i < 3000; i++) { Avatar a = Avatar.random(r); for (Part p : Part.values()) seen.computeIfAbsent(p, k -> new HashSet<>()).add(a.get(p)); }
        for (Part p : Part.values()) assertEquals(p.count(), seen.get(p).size(), p.name());
        Avatar a = Avatar.PLAIN.mix(r, Part.HAIR, Part.HAIR_COLOUR); for (Part p : Part.values()) if (p != Part.HAIR && p != Part.HAIR_COLOUR) assertEquals(Avatar.PLAIN.get(p), a.get(p));
    }
}
