package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.nio.file.Path;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class SkyServerTest {
    @TempDir Path dir;
    private static void run(GameServer s, int ticks, GameServerTest.Fake... all) throws Exception { for (int i = 0; i < ticks; i++) { s.tick(); for (GameServerTest.Fake f : all) f.read(); } }

    @Test void timeAndWeatherAreToldToAllAndSurviveARestart() throws Exception {
        ToClient.Sky last;
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); var b = new GameServerTest.Fake(s, "b"); run(s, 2, a, b); assertNotNull(a.sky, "told on joining"); assertEquals(8 * Sky.HOUR, a.sky.time(), 5); assertEquals(0, a.sky.length());
            a.link.send(new ToServer.Say("/time set dusk")); a.link.send(new ToServer.Say("/weather rain")); run(s, 1, a, b); assertEquals(18 * Sky.HOUR, b.sky.time(), 2); assertTrue(b.sky.length() > 0); assertTrue(a.notes.contains("It is 18:00.")); assertTrue(a.notes.stream().anyMatch(n -> n.startsWith("Rain is coming")));
            a.link.send(new ToServer.Say("/time set soon")); run(s, 1, a, b); assertTrue(a.notes.getLast().startsWith("Use it like this: /time")); a.sky = null; run(s, 101, a, b); assertNotNull(a.sky, "repeated now and then"); last = a.sky;
        }
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); run(s, 1, a); assertEquals(last.time(), a.sky.time(), 110); assertEquals(last.length(), a.sky.length()); assertEquals(last.dx(), a.sky.dx());
            a.link.send(new ToServer.Say("/time stop")); a.link.send(new ToServer.Say("/weather off")); run(s, 1, a);
        }
        try (GameServer s = new GameServer(dir, 42)) { var a = new GameServerTest.Fake(s, "a"); run(s, 1, a); double t = a.sky.time(); assertFalse(a.sky.runs()); assertEquals(0, a.sky.length()); run(s, 120, a); assertEquals(t, a.sky.time()); }
    }
}
