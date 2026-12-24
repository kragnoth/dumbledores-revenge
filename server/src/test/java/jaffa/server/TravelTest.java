package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TravelTest {
    @TempDir Path dir;
    private static void run(GameServer s, GameServerTest.Fake a, int n) throws Exception { for (int i = 0; i < n; i++) { s.tick(); a.read(); } }
    private static List<Skyline.Tall> list(int[] p) { List<Skyline.Tall> out = new ArrayList<>(); for (int i = 0; i < p.length; i += 7) out.add(new Skyline.Tall(Landmark.Kind.values()[p[i]], p[i + 1], p[i + 2], p[i + 3], p[i + 4], p[i + 5], p[i + 6])); return out; }
    private static float[] towards(Skyline.Tall t, double x, double y, double z) {
        Skyline.Band b = Skyline.outline(t).get(1); double dx = t.x() + .5 - x, dz = t.z() + .5 - z; return new float[]{(float) Math.toDegrees(Math.atan2(dx, -dz)), (float) -Math.toDegrees(Math.atan2((b.y0() + b.y1()) / 2 - y - Rules.EYE, Math.hypot(dx, dz)))};
    }

    @Test void spectatorsGetNoStamps() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            GameServerTest.Fake a = new GameServerTest.Fake(s, "a", Mode.SPECTATOR); run(s, a, 12); Skyline.Tall t = list(a.horizon).getFirst(); assertTrue(a.horizon.length > 0, "they see the shapes like anybody");
            double y = 90; float[] at = towards(t, a.me.x(), y, a.me.z()); a.link.send(new ToServer.Move(a.me.x(), y, a.me.z(), at[0], at[1])); a.link.send(new ToServer.Spot(t.x(), t.z())); run(s, a, 2);
            double hy = t.kind() == Landmark.Kind.SLIME_ISLAND ? t.ground() + 3 : 70; a.link.send(new ToServer.Move(t.x() + 4, hy, t.z() + 4, 0, 0)); run(s, a, 40); assertEquals(0, a.book.kinds().length);
            a.link.send(new ToServer.Say("/creative")); run(s, a, 40); assertNotNull(a.book);
        }
    }

    @Test void seenOnceStampedOnceAndKept() throws Exception {
        Map<Landmark.Kind, TravelBook.Page> kept; Skyline.Tall seen;
        try (GameServer s = new GameServer(dir, 42)) {
            GameServerTest.Fake a = new GameServerTest.Fake(s, "a"); run(s, a, 12); double x = a.me.x(), y = 90, z = a.me.z(); List<Skyline.Tall> l = list(a.horizon);
            assertEquals(Skyline.around(new Terrain(42), x, a.me.y() + Rules.EYE, z, 28), l, "the client hears of every tall place near"); seen = l.stream().filter(t -> t.distance(x, z) < Skyline.RANGE && t.distance(x, z) > 100).findFirst().orElseThrow();
            float[] at = towards(seen, x, y, z); ToServer.Spot spot = new ToServer.Spot(seen.x(), seen.z());
            a.link.send(new ToServer.Move(x, y, z, at[0] + 90, at[1])); a.link.send(spot); run(s, a, 1); assertEquals(0, a.book.kinds().length, "looking elsewhere");
            a.link.send(new ToServer.Move(x, y, z, at[0], at[1])); a.link.send(new ToServer.Spot(seen.x() + 1, seen.z())); run(s, a, 1); assertEquals(0, a.book.kinds().length, "nothing stands there");
            for (int i = 0; i < 3; i++) { a.link.send(spot); run(s, a, 1); } assertArrayEquals(new int[]{seen.kind().ordinal()}, a.book.kinds()); assertFalse(a.book.been()[0]); assertEquals(1, a.notes.stream().filter(n -> n.contains("In your book")).count(), "told once");
            int sent = a.books; double hy = seen.kind() == Landmark.Kind.SLIME_ISLAND ? seen.ground() + 3 : 70;
            a.link.send(new ToServer.Move(seen.x() + 4, hy, seen.z() + 4, 0, 0)); run(s, a, 40); assertTrue(a.book.been()[0]); assertEquals(sent + 1, a.books, "one stamp, however long one stays"); assertEquals(Skyline.around(new Terrain(42), seen.x() + 4, hy + Rules.EYE, seen.z() + 4, 28), list(a.horizon), "a new list after the way there");
            kept = Map.of(seen.kind(), new TravelBook.Page(a.book.from()[0], true));
        }
        try (GameServer s = new GameServer(dir, 42)) {
            GameServerTest.Fake a = new GameServerTest.Fake(s, "a"), b = new GameServerTest.Fake(s, "b"); run(s, a, 3); b.read(); assertEquals(1, a.book.kinds().length); assertEquals(kept.get(seen.kind()), new TravelBook.Page(a.book.from()[0], a.book.been()[0])); assertEquals(0, b.book.kinds().length, "everyone has their own");
        }
    }
}
