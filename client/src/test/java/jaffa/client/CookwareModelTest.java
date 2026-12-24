package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class CookwareModelTest {
    /** Every note there can be is drawn as what it is: none is taken for a shape or for leaves. */
    @Test void everyNoteIsDrawn() {
        int most = 0;
        for (Cookware.Kind k : Cookware.Kind.values()) for (int way = 0; way < 4; way++) for (int n = 0; n <= 4; n++) for (int look = 0; look < 7; look++) for (int bits = 0; bits < 8; bits++) {
            int note = k.ordinal() + 1 | way << 4 | (bits & 1) << 6 | n << 7 | look << 10 | (bits >> 1 & 1) << 13 | (bits >> 2) << 14; List<CookwareModel.Part> m = CookwareModel.of(note); most = Math.max(most, m.size());
            assertEquals(m.size(), Mesher.cube(Block.COOKWARE, note).length / Mesher.FLOATS / 4, "note " + Integer.toHexString(note));
            for (CookwareModel.Part p : m) for (int i = 0; i < 20; i += 5) { float[] q = p.quad().p(); assertTrue(q[i + 1] >= 0 && q[i + 1] <= .7f); for (int j = 0; j < 3; j += 2) assertTrue(q[i + j] > -.25f && q[i + j] < 1.25f); assertTrue(q[i + 3] >= 0 && q[i + 3] <= 1 && q[i + 4] >= 0 && q[i + 4] <= 1); }
        }
        assertTrue(most <= 80, most + " faces");
    }
    /** Corners run anticlockwise as seen from the side the face looks to, whichever way it stands; otherwise it would be invisible. */
    @Test void facesLookOutwards() {
        int[][] n = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};
        for (int way = 0; way < 4; way++) for (int kind = 1; kind < 3; kind++) for (CookwareModel.Part p : CookwareModel.of(kind | way << 4 | 3 << 7 | 1 << 13)) {
            float[] q = p.quad().p(); float ax = q[5] - q[0], ay = q[6] - q[1], az = q[7] - q[2], bx = q[10] - q[0], by = q[11] - q[1], bz = q[12] - q[2]; int[] f = n[p.quad().face()];
            assertTrue((ay * bz - az * by) * f[0] + (az * bx - ax * bz) * f[1] + (ax * by - ay * bx) * f[2] > 0, "way " + way + " face " + p.quad().face());
        }
    }
    @Test void itSaysWhatToDoNext() {
        Cookware pot = new Cookware(Cookware.Kind.POT); int wheat = Items.of(Items.Material.WHEAT); assertTrue(CookwareModel.says(pot.note(0), false).get(1).contains("2 to 4")); pot.put(wheat); assertTrue(CookwareModel.says(pot.note(0), false).contains("one thing is no meal, add another")); pot.put(wheat);
        assertEquals("porridge", CookwareModel.says(pot.note(0), false).get(1)); for (int i = 0; i < 50; i++) pot.tick(false); assertTrue(CookwareModel.says(pot.note(0), false).contains("cold stove, it wants fuel")); assertTrue(CookwareModel.says(pot.note(0), true).contains("simmering, hands off")); for (int i = 0; i < 500; i++) pot.tick(true); assertTrue(CookwareModel.says(pot.note(0), false).contains("porridge, 2 bowls"));
    }
}
