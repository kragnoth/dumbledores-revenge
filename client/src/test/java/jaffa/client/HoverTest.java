package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import org.junit.jupiter.api.*;

class HoverTest {
    /** Only where it is true: in survival, and not for ore that somebody laid. */
    @Test void naturalOreTellsThatABetterToolGetsMore() {
        try (ClientWorld cw = new ClientWorld()) {
            cw.world.put(new Chunk(0, 0)); World.Hit t = new World.Hit(3, 10, 3, 0, 1, 0); String more = "more with a stone pickaxe"; cw.mode = Mode.SURVIVAL;
            for (Block b : new Block[]{Block.COAL_ORE, Block.COPPER_ORE, Block.TIN_ORE, Block.DIAMOND_ORE}) { cw.world.set(3, 10, 3, b); assertEquals(more, Hover.about(cw, t).lines().getLast()); cw.world.set(3, 10, 3, b, Shapes.PLACED); assertFalse(Hover.about(cw, t).lines().contains(more)); }
            for (Block b : new Block[]{Block.IRON_ORE, Block.STONE}) { cw.world.set(3, 10, 3, b); assertFalse(Hover.about(cw, t).lines().contains(more)); } cw.mode = Mode.CREATIVE; cw.world.set(3, 10, 3, Block.COAL_ORE); assertFalse(Hover.about(cw, t).lines().contains(more));
        }
    }
}
