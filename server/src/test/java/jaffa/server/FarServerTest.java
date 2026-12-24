package jaffa.server;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FarServerTest {
    @TempDir Path dir;
    @Test void eachPlayerHearsOfWhatIsAroundThem() throws Exception {
        try (GameServer s = new GameServer(dir, 42)) {
            var a = new GameServerTest.Fake(s, "a"); var b = new GameServerTest.Fake(s, "b"); s.tick(); a.read(); b.read(); assertTrue(a.far.stream().anyMatch(m -> m.kind() == Landmark.Kind.OIL_GEYSER), "at once"); assertEquals(a.far, b.far); List<Landmark> first = a.far;
            b.link.send(new ToServer.Say("/tp 5000 90 5000")); for (int i = 0; i < 25; i++) { s.tick(); a.read(); b.read(); } assertSame(first, a.far, "nothing new, nothing sent"); assertTrue(b.far.stream().noneMatch(first::contains)); assertEquals(new HashSet<>(FarShape.around(new Terrain(42), 5000, 5000)), new HashSet<>(b.far));
        }
    }
}
