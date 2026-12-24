package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import org.junit.jupiter.api.Test;

class RaftingTest {
    @Test void pointsAtTheNearestRaftButNotAtTheOwn() {
        Rafting r = new Rafting(); r.appear(new ToClient.Raft(1, 0, 10, -3, 0, 0), 9); r.appear(new ToClient.Raft(2, 0, 10, -4.8, 0, 0), 9); r.appear(new ToClient.Raft(3, 0, 10, 0, 0, 9), 9); assertEquals(3, r.boarded);
        Player p = new Player(); p.board(3, 0, 10, 0, 0); p.body.y = 10.35; p.pitch = 30; assertEquals(1, r.pointed(p, 5).id); p.pitch = 20; assertEquals(2, r.pointed(p, 6).id); p.pitch = -30; assertNull(r.pointed(p, 5)); p.pitch = 30; assertNull(r.pointed(p, 1), "something else is nearer");
    }
    @Test void ridersComeAndGoAndOthersAreDrawnBetweenTwoPlaces() {
        Rafting r = new Rafting(); r.appear(new ToClient.Raft(1, 0, 10, 0, 350, 0), 9); assertEquals(-1, r.boarded); r.rider(new ToClient.RaftRider(1, 5), 9); assertEquals(-1, r.boarded); r.rider(new ToClient.RaftRider(1, 9), 9); assertEquals(1, r.boarded); r.rider(new ToClient.RaftRider(1, 0), 9); assertEquals(1, r.lost);
        var c = r.all.get(1); r.moved(new ToClient.RaftMove(1, 1, 10, 0, 10)); assertEquals(0, c.x()); c.age = .05; assertEquals(.5, c.x(), 1e-9); assertEquals(360, c.yaw(), 1e-9, "the short way round"); c.age = 9; assertEquals(1, c.x()); r.gone(1); r.moved(new ToClient.RaftMove(1, 1, 10, 0, 10)); assertTrue(r.all.isEmpty());
    }
}
