package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.creature.Animal;
import org.junit.jupiter.api.*;

class HerdTest {
    private final ClientWorld cw = new ClientWorld(); private final Player p = new Player();
    HerdTest() { for (int cx = -2; cx <= 1; cx++) for (int cz = -2; cz <= 1; cz++) { Chunk c = new Chunk(cx, cz); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) c.set(x, 9, z, Block.GRASS); cw.world.put(c); } p.body.y = 10; }
    @AfterEach void close() { cw.close(); }
    private void comes(int id, Animal kind, int look, Animal.Pose pose, double x, double y, double z, float yaw) { cw.receiveAll(new ToClient.Animal(id, (byte) kind.ordinal(), (byte) look, (byte) pose.ordinal(), x, y, z, yaw)); }
    private Creatures.Look only() { assertEquals(1, cw.herd.looks().size()); return cw.herd.looks().iterator().next(); }

    @Test void northIsMinusZAndEastIsPlusX() {
        assertEquals(0, Math.sin(Herd.facing(0)), 1e-9); assertEquals(-1, Math.cos(Herd.facing(0)), 1e-9); assertEquals(1, Math.sin(Herd.facing(90)), 1e-9); assertEquals(0, Math.cos(Herd.facing(90)), 1e-9);
    }
    @Test void itMovesATenthOfASecondBehindAndTurnsTheShortWay() {
        comes(1, Animal.COW, 0, Animal.Pose.STAND, 0, 10, 0, 350); cw.herd.update(.02); cw.receiveAll(new ToClient.AnimalMove(1, 0, 10.5, -.1, 10)); cw.herd.update(.05);
        assertEquals(-.05, only().z, 1e-9); assertEquals(10.25, only().y, 1e-9, "feet follow the slope"); assertEquals(-1, Math.cos(only().facing), 1e-6, "through north, not round by the south"); assertEquals(Creatures.Act.WALK, only().act);
        cw.herd.update(.05); assertEquals(-.1, only().z, 1e-9); cw.herd.update(.05); assertEquals(Creatures.Act.WALK, only().act, "a late message is no stop"); cw.herd.update(.2); assertEquals(Creatures.Act.STAND, only().act);
        cw.receiveAll(new ToClient.AnimalMove(1, 0, 10.5, -.56, 0)); cw.herd.update(.02); assertEquals(Creatures.Act.RUN, only().act); cw.receiveAll(new ToClient.AnimalGone(1)); cw.herd.update(.02); assertTrue(cw.herd.looks().isEmpty());
    }
    @Test void posesAndCoats() {
        comes(1, Animal.SHEEP, 2, Animal.Pose.GRAZE, 0, 10, 0, 0); cw.herd.update(.3); assertEquals(Creatures.Act.EAT, only().act); assertEquals(Creatures.Kind.SHEEP, only().kind); assertEquals(2, only().coat);
        cw.receiveAll(new ToClient.AnimalPose(1, (byte) Animal.Pose.LIE.ordinal(), (byte) (Animal.SHORN | 3))); cw.herd.update(.3); assertEquals(Creatures.Act.LIE, only().act); assertEquals(Creatures.Kind.SHORN_SHEEP, only().kind); assertEquals(3, only().coat);
        for (Animal.Pose q : Animal.Pose.values()) { cw.receiveAll(new ToClient.AnimalPose(1, (byte) q.ordinal(), (byte) 0)); cw.herd.update(.3); assertNotNull(only().act); }
    }
    @Test void theNearestInFrontOfTheBlockIsPointedAt() {
        comes(1, Animal.COW, 0, Animal.Pose.STAND, 0, 10, -4, 0); cw.herd.update(.3); p.yaw = 0; p.pitch = 5; assertEquals(1, cw.herd.pointed(p, null).id()); assertEquals(3.55, cw.herd.pointed(p, null).distance(), .05);
        comes(2, Animal.CHICKEN, 0, Animal.Pose.STAND, 0, 10, -2, 0); cw.herd.update(.3); assertEquals(1, cw.herd.pointed(p, null).id(), "over the chicken"); p.pitch = 35; assertEquals(2, cw.herd.pointed(p, null).id());
        p.pitch = 5; p.yaw = 90; assertNull(cw.herd.pointed(p, null)); p.yaw = 0; cw.world.set(0, 11, -3, Block.STONE); cw.world.set(-1, 11, -3, Block.STONE); p.body.x = .1; World.Hit wall = cw.world.raycast(p.body.x, p.eyeY(), p.body.z, p.lookX(), p.lookY(), p.lookZ(), Rules.REACH); assertNotNull(wall); assertNull(cw.herd.pointed(p, wall), "behind a wall");
        cw.receiveAll(new ToClient.AnimalGone(1)); comes(3, Animal.COW, 0, Animal.Pose.STAND, .1, 10, -7, 0); cw.herd.update(.3); assertNull(cw.herd.pointed(p, null), "too far");
    }
    @Test void whatTheHandCouldDo() {
        comes(1, Animal.SHEEP, 0, Animal.Pose.STAND, 0, 10, 0, 0); ClientWorld.Beast b = cw.animals.get(1); int shears = Items.of(Items.Material.SHEARS);
        assertEquals(2, Hover.about(b, shears).lines().size()); assertEquals(1, Hover.about(b, 0).lines().size()); b.look = Animal.SHORN; assertEquals(java.util.List.of("shorn sheep"), Hover.about(b, shears).lines());
    }
}
