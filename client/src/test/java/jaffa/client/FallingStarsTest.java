package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import org.junit.jupiter.api.Test;

class FallingStarsTest {
    private static final double DT = 1 / 60.0;
    @Test void streakThenFlashThenAThudThatComesLater() {
        FallingStars f = new FallingStars(); f.hear(new ToClient.Star(1, 150, 60, 0, 1, 0, false)); double high = 999, t = 0;
        while (t < 4.9) { assertEquals(0, f.run(DT, 0, 0)); t += DT; double y = FallingStars.head(f.seen.get(1))[1]; assertTrue(y < high); high = y; assertEquals(0, f.flash()); }
        f.hear(new ToClient.Star(1, 150, 60, 0, 1, 5, true)); assertEquals(1, f.flash(), 1e-9); double shake = 0, after = 0; while (shake == 0 && after < 9) { shake = f.run(DT, 0, 0); after += DT; }
        assertEquals(150 / FallingStars.SOUND, after, .05); assertTrue(shake > .2 && shake < .6); assertEquals(0, f.flash()); for (int i = 0; i < 600; i++) assertEquals(0, f.run(DT, 0, 0), "one thud only");
        for (int i = 0; i < 10 * 60; i++) f.run(1, 0, 0); assertTrue(f.seen.isEmpty(), "smoke is gone after ten minutes");
    }
    @Test void theHeadEndsAtTheCrater() { FallingStars f = new FallingStars(); f.hear(new ToClient.Star(1, 10, 60, 20, 2, 5, false)); assertArrayEquals(new double[]{10.5, 61, 20.5}, FallingStars.head(f.seen.get(1)), 1e-9); }
    @Test void whoJoinsLaterSeesSmokeButNoFlash() { FallingStars f = new FallingStars(); f.hear(new ToClient.Star(1, 10, 60, 20, 2, 200, true)); assertEquals(0, f.flash()); for (int i = 0; i < 600; i++) assertEquals(0, f.run(DT, 0, 0)); assertFalse(f.seen.isEmpty()); }
    @Test void aStarThatBurntUpLeavesNothing() { FallingStars f = new FallingStars(); f.hear(new ToClient.Star(1, 10, 60, 20, 2, 0, false)); for (int i = 0; i < 400; i++) { assertEquals(0, f.run(DT, 0, 0)); assertEquals(0, f.flash()); } assertTrue(f.seen.isEmpty()); }
    @Test void theFlashIsNeverGreyAndSmokeLeavesTheStonesInSight() {
        for (double hour = 0; hour < 24; hour++) for (double k = .15; k <= 1; k += .05) { Heaven.Look l = Heaven.lit(Heaven.look(hour * Sky.HOUR, 0, new float[]{.35f, .55f, .9f}, new float[]{.65f, .8f, .95f}), k); if (k >= .5) for (float[] b : l.bands()) assertTrue(b[0] > b[2] + .1, "hour " + hour + ", flash " + k); }
        assertTrue(FallingStars.puff(0, 4) < .5); assertTrue(FallingStars.puff(3, 3) < 1); assertTrue(FallingStars.puff(20, 60) > 5);
    }
}
