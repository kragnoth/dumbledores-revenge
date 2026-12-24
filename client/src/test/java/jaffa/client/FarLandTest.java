package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class FarLandTest {
    @Test void theMeshIsTheBoxesWithoutTheirUndersides() {
        float[] v = FarLand.mesh(List.of(new float[]{1, 2, 3, 5, 10, 4})); assertEquals(5 * 6 * 6, v.length); double area = 0;
        for (int i = 0; i < v.length; i += 18) {
            double[][] p = new double[3][3]; for (int c = 0; c < 3; c++) for (int a = 0; a < 3; a++) p[c][a] = v[i + c * 6 + a] + v[i + c * 6 + 3 + a];
            for (double[] q : p) { assertTrue(q[0] == 1 || q[0] == 5); assertTrue(q[1] == 2 || q[1] == 10); assertTrue(q[2] == 3 || q[2] == 4); }
            double[] a = new double[3], b = new double[3]; for (int k = 0; k < 3; k++) { a[k] = p[1][k] - p[0][k]; b[k] = p[2][k] - p[0][k]; } area += Math.sqrt(Math.pow(a[1] * b[2] - a[2] * b[1], 2) + Math.pow(a[2] * b[0] - a[0] * b[2], 2) + Math.pow(a[0] * b[1] - a[1] * b[0], 2)) / 2;
        }
        assertEquals(2 * 8 * (4 + 1) + 4, area, 1e-6);
    }
    /** Walking up to it nothing jumps, and it is never behind the end of the haze, where the land would cut it off. */
    @Test void itComesNearerEvenly() {
        double before = -1; for (double far = 700; far > 20; far -= .5) { double at = far * FarLand.nearer(far, 155); assertTrue(at <= 155 + 1e-9 && at <= far); if (before >= 0) assertTrue(before - at >= -1e-9 && before - at < .5); before = at; }
    }
}
