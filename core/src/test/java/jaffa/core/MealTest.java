package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.Items.Material;
import java.util.*;
import org.junit.jupiter.api.Test;

class MealTest {
    @Test void everythingFromPanAndPotCanBeEatenAndNoToolCan() {
        for (int i : Items.all()) { boolean food = Meal.of(i) != null; if (Items.tool(i) != Items.Tool.NONE || Items.block(i) != Block.AIR || Items.fuel(i) > 0) assertFalse(food, Items.name(i)); for (boolean g : new boolean[]{false, true}) if (Cooking.fried(i, g) != 0) assertEquals(g ? Meal.GOLDEN : Meal.FRIED, Meal.of(Cooking.fried(i, g))); }
        for (Cooking.Dish d : Cooking.Dish.values()) if (Cooking.bowl(d) != 0) assertTrue(Meal.of(Cooking.bowl(d)).ticks > 0, d.name());
        assertEquals(Meal.BITE, Meal.of(Items.of(Material.BREAD))); assertNull(Meal.of(0)); assertNull(Meal.of(-5)); assertNull(Meal.of(1 << 20)); assertNull(Meal.of(Items.of(Material.WHEAT_SEEDS)));
    }
    @Test void onlyAsGoodOrBetterFindsRoom() {
        for (Meal a : Meal.values()) { assertTrue(Meal.room(null, a)); assertTrue(Meal.room(a, a)); for (Meal b : Meal.values()) if (a != b) assertNotEquals(Meal.room(a, b), Meal.room(b, a)); }
        assertEquals(8 * 60 * Rules.TICKS_PER_SECOND, Meal.STEW.ticks); assertEquals(0, Meal.BITE.ticks);
    }
    /** Jam helps up what is just too high, but not onto a block and a half. */
    @Test void jamJumpsATenthHigher() {
        double plain = Rules.JUMP_SPEED * Rules.JUMP_SPEED / 2 / Rules.GRAVITY, jam = Math.pow(Meal.leap(Meal.JAM), 2) / 2 / Rules.GRAVITY;
        assertEquals(plain * 1.1, jam, 1e-9); assertTrue(jam < 1.5); assertEquals(Rules.JUMP_SPEED, Meal.leap(null)); assertEquals(Rules.JUMP_SPEED, Meal.leap(Meal.STEW), 1e-12);
    }
    /** The server waits as long as an honest arm needs, with stew a tenth less, and not less for one who only says so. */
    @Test void stewMakesTheArmQuickerForTheServerToo() {
        double fast = Meal.swing(Meal.STEW); assertEquals(Digging.SWING / 1.1, fast, 1e-12); assertEquals(Digging.SWING, Meal.swing(null)); assertEquals(Digging.SWING, Meal.swing(Meal.JAM));
        for (double swing : new double[]{Digging.SWING, fast}) {
            Toil t = new Toil(); double now = 100; for (int block = 0; block < 50; block++) { t.begin(block, Block.STONE, now + swing); now += 10 * swing; assertEquals(now, t.due(block, Block.STONE, 10, now, swing), 1e-9, "honest work never waits"); }
        }
        Toil t = new Toil(); double now = 100, due = 0; for (int block = 0; block < 50; block++) { t.begin(block, Block.STONE, now + fast); now += 10 * fast; due = t.due(block, Block.STONE, 10, now); } assertTrue(due > now + 5, "without the stew it is held back");
    }
}
