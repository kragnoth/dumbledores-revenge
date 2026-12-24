package jaffa.core.history;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.history.Annals.*;
import jaffa.core.loot.*;
import jaffa.core.loot.Gear.*;
import java.io.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class HistoryTest {
    private static final int SEEDS = 150;
    /** Stripes of every land, so that these tests do not change with the terrain. */
    private static final Land STRIPES = (x, z) -> Biome.of(Math.floorMod(Math.floorDiv(x, 700) + 3 * Math.floorDiv(z, 900), Biome.values().length));
    private static HistoryBook real(long seed) { return new HistoryBook(seed, new Terrain(seed)::biome); }
    private static byte[] bytes(HistoryBook b) throws IOException { var out = new ByteArrayOutputStream(); b.write(out); return out.toByteArray(); }
    private static HistoryBook book(byte[] b, Land land) throws IOException { return HistoryBook.read(new ByteArrayInputStream(b), 7, land); }

    @Test void theSameSeedGivesTheSameHistory() throws IOException {
        Set<String> seen = new HashSet<>();
        for (long s = 0; s < 40; s++) {
            HistoryBook a = real(s), b = real(s); a.at(0, 0); a.at(4000, -9000); b.at(4000, -9000); b.at(0, 0); // the order in which players walk does not matter
            assertArrayEquals(bytes(a), bytes(b)); assertTrue(seen.add(Arrays.toString(bytes(a)))); assertEquals(a.today(), a.at(0, 0).today); assertEquals(a.today(), a.at(4000, -9000).today);
        }
        assertNotEquals(real(1).at(0, 0).events, real(1).at(Annals.SIZE, 0).events);
    }
    @Test void nobodyActsBeforeTheirTimeOrAfterIt() {
        for (long s = 0; s < SEEDS; s++) {
            Annals h = real(s).at(0, 0); assertFalse(h.nations.isEmpty()); assertTrue(h.today >= 1180 && h.today <= 1260);
            for (Nation n : h.nations) assertTrue(n.from() < n.until());
            for (Relic q : h.relics) {
                int year = -1; for (Owner o : q.owners()) { Nation n = h.nations.get(o.nation()); assertTrue(n.from() <= o.year() && o.year() <= n.until(), "owner after the end, seed " + s); assertTrue(o.year() >= year, "taken before it was made, seed " + s); year = o.year(); }
                assertTrue(q.lost() >= year && q.lost() <= h.nations.get(q.owners().getLast().nation()).until()); assertTrue(h.places.get(q.cell()).lived());
                for (int i = 1; i < q.owners().size(); i++) assertNotEquals(q.owners().get(i - 1).nation(), q.owners().get(i).nation());
                if (q.end() == What.BURIED) assertTrue(q.owners().size() > 1);
            }
            for (Place p : h.places) if (p.lived()) {
                Nation n = h.nations.get(p.holder()), first = h.nations.get(p.builder()); assertTrue(first.from() <= p.built() && p.built() <= first.until());
                assertTrue(p.built() <= p.held() && n.from() <= p.held() && p.held() <= p.left() && p.left() <= n.until() && p.left() < h.today); assertTrue(EnumSet.of(What.LEFT, What.SACK, What.PLAGUE, What.FIRE, What.STAR).contains(p.end()));
            }
            for (int c = 0; c < Annals.CELLS; c++) for (long seed = 0; seed < 5; seed++) {
                var m = Tale.make(h, c, seed); assertEquals(m, Tale.make(h, c, seed)); Nation n = h.nations.get(m.maker()); assertTrue(n.from() <= m.year() && m.year() <= n.until());
                if (m.by() >= 0) { Nation b = h.nations.get(m.by()); assertNotEquals(m.by(), m.maker()); assertTrue(m.year() <= m.since() && b.from() <= m.since() && m.since() <= b.until()); }
            }
        }
    }
    @Test void starsFallAndRelicsWander() {
        int stars = 0, relics = 0, moved = 0;
        for (long s = 0; s < SEEDS; s++) { Annals h = real(s).at(0, 0); for (Event e : h.events) if (e.what() == What.STAR || e.what() == What.FIRE) stars++; for (Relic q : h.relics) { relics++; if (q.owners().size() > 1) moved++; } }
        assertTrue(stars > 6 * SEEDS, stars + " stars"); assertTrue(relics > 10 * SEEDS, relics + " relics"); assertTrue(moved > relics * .5, moved + " of " + relics + " changed hands");
    }
    @Test void namesObeyTheRule() {
        Set<String> all = new HashSet<>(); int sum = 0;
        for (Way w : Way.values()) {
            Set<String> names = w.names(); assertTrue(names.size() > 60, w + " " + names.size()); sum += names.size(); all.addAll(names); Random r = new Random(3);
            for (String n : names) assertTrue(n.matches("[A-Z][a-z]{3,7}"), n); for (int i = 0; i < 3000; i++) assertTrue(names.contains(w.name(r)));
        }
        assertEquals(sum, all.size()); for (String bad : "Londen Morley Dogmok Ububmok Mummok Bondddun Nepalu Serai".split(" ")) assertFalse(Way.allowed(bad), bad);
        for (long s = 0; s < SEEDS; s++) { Set<String> names = new HashSet<>(); for (Nation n : real(s).at(0, 0).nations) { assertTrue(all.contains(n.name()) && Way.allowed(n.name())); assertTrue(names.add(n.name())); } }
        for (int i = 0; i < Biome.values().length; i++) assertEquals(Biome.of(i) == Biome.OCEAN, Way.of(Biome.of(i)) == null, "every land but the ocean needs a way");
    }
    @Test void linesAreShortAndEndWithThePlayer() {
        for (long s = 0; s < 60; s++) {
            HistoryBook b = real(s); Annals h = b.at(0, 0); int found = 0;
            for (int c = 0; c < Annals.CELLS; c++) {
                int x = (c % 11 - 5) * 320 + 17, z = (c / 11 - 5) * 320 + 300, o = HistoryBook.origin(x, z); assertEquals(c, HistoryBook.cell(x, z)); assertEquals(h.places.get(c), b.place(x, z)); assertNull(b.relic(o));
                List<String> lines = new ArrayList<>(Tale.place(h, c)); assertEquals(h.places.get(c).lived() ? h.places.get(c).holder() == h.places.get(c).builder() && h.places.get(c).held() == h.places.get(c).built() ? 3 : 4 : 0, lines.size());
                if (Tale.arrival(h, c) != null) lines.add(Tale.arrival(h, c)); List<String> thing = b.lines(o, s, h.today); assertTrue(thing.size() >= 2); assertEquals("Taken by you, " + h.today, thing.getLast()); assertEquals(thing.subList(0, thing.size() - 1), b.lines(o, s, 0)); lines.addAll(thing);
                for (int q : b.relics(x, z)) { found++; assertEquals(c, b.relic(q).cell()); List<String> l = b.lines(q, 0, h.today); assertEquals(b.relic(q).owners().size() + 2, l.size()); assertEquals("Taken by you, " + h.today, l.getLast()); lines.addAll(l); }
                for (String l : lines) assertTrue(l.length() <= Tale.LONGEST && l.matches("[A-Za-z0-9 ,.]+"), l);
            }
            assertEquals(h.relics.size(), found);
        }
    }
    @Test void originsReachFarAndOtherSquares() {
        HistoryBook b = new HistoryBook(5, STRIPES); assertEquals(List.of(), b.lines(HistoryBook.NONE, 1, 1200)); assertEquals(HistoryBook.NONE, HistoryBook.origin(2_000_000_000, 0)); assertEquals(0, b.squares());
        for (int[] p : new int[][]{{-1601, 0}, {-1600, 1919}, {1920, -1601}, {-3_000_000, 3_000_000}}) { int o = HistoryBook.origin(p[0], p[1]); assertTrue(o >= 0); assertEquals(Tale.thing(b.at(p[0], p[1]), HistoryBook.cell(p[0], p[1]), 9, 0), b.lines(o, 9, 0)); }
        assertEquals(4, b.squares()); assertEquals(List.of(), b.lines(HistoryBook.origin(0, 0) | 255, 1, 1200));
        HistoryBook sea = new HistoryBook(5, (x, z) -> Biome.OCEAN); assertTrue(sea.at(0, 0).nations.isEmpty()); assertEquals(-1, sea.at(0, 0).owner(60)); assertEquals(List.of("Taken by you, 1200"), sea.lines(HistoryBook.origin(0, 0), 1, 1200)); assertEquals(List.of(), Tale.place(sea.at(0, 0), 60));
    }
    /** GearText keeps the words; every relic must have a name there. */
    @Test void everyRelicHasAName() {
        Piece p = Loot.roll(1, Gear.FIRST, Base.IRON_AXE, 0).appraised(); p = new Piece(p.id(), p.base(), Grade.GEARWROUGHT, p.flags(), 0, 0, -1, 0, 1, p.work(), List.of()); Set<String> names = new HashSet<>();
        for (int a = 0; a < Annals.WORDS; a++) for (int b = 0; b < Annals.WORDS; b++) names.add(GearText.name(new Piece(p.id(), p.base(), p.grade(), p.flags(), 0, 0, -1, a << 16 | b, 1, p.work(), List.of())));
        assertEquals(400, names.size());
    }

    @Test void savingKeepsEverythingAndThePast() throws IOException {
        HistoryBook a = new HistoryBook(7, STRIPES); a.at(0, 0); a.at(-5000, 20_000); assertTrue(a.changed()); byte[] first = bytes(a); assertFalse(a.changed()); assertTrue(first.length < 8000, first.length + " bytes");
        Land gone = (x, z) -> { throw new AssertionError("made again"); }; HistoryBook b = book(first, gone); assertFalse(b.changed()); assertArrayEquals(first, bytes(b));
        assertEquals(a.at(0, 0).events, b.at(0, 0).events); assertEquals(a.at(0, 0).relics, b.at(0, 0).relics); assertEquals(a.at(0, 0).nations, b.at(0, 0).nations); assertEquals(a.at(0, 0).places, b.at(0, 0).places);
        assertEquals(0, book(bytes(new HistoryBook(7, gone)), gone).squares());
    }
    /** history-1.bin was written by the first version and must never be written again. */
    @Test void theFirstFormStillReads() throws IOException {
        byte[] old; try (var in = getClass().getResourceAsStream("/history-1.bin")) { old = in.readAllBytes(); }
        HistoryBook b = book(old, (x, z) -> { throw new AssertionError("made again"); }); Annals h = b.at(0, 0); assertEquals(1, b.squares()); assertEquals(1241, h.today); assertEquals(6, h.nations.size()); assertEquals(24, h.relics.size()); assertEquals(223, h.events.size());
        assertEquals(List.of("Made in Nyrwen, 135", "Taken by Hulwick, 213", "Taken by Nepoxa, 295", "Taken back by Hulwick, 334", "Taken back by Nepoxa, 433", "Taken by Viliel, 615", "Buried by Viliel, 844, to be fetched later", "Taken by you, 1241"), Tale.relic(h, 0, 1241));
        assertEquals(List.of("Built by Nyrwen, 126", "Taken by Nepoxa, 433", "Burned in war, 658", "Empty for 583 years"), Tale.place(h, 73)); assertEquals("Hulwick. Empty since 537.", Tale.arrival(h, 62));
        assertEquals(new Event(1214, What.END, 5, -1, 5, -1), h.events.getLast());
    }
    @Test void damagedOrNewerFilesAreRefused() throws IOException {
        HistoryBook a = new HistoryBook(7, STRIPES); a.at(0, 0); byte[] good = bytes(a); byte[] newer = good.clone(); newer[3]++; assertThrows(IOException.class, () -> book(newer, STRIPES));
        for (int n = 0; n < good.length; n++) { byte[] cut = Arrays.copyOf(good, n); assertThrows(IOException.class, () -> book(cut, STRIPES)); }
        Random r = new Random(1); // whatever is broken, the answer is a book that can be read out, or an IOException
        for (int i = 0; i < 10_000; i++) {
            byte[] b = good.clone(); for (int k = 0; k < 3; k++) b[r.nextInt(b.length)] = (byte) r.nextInt(); HistoryBook h; try { h = book(b, STRIPES); } catch (IOException expected) { continue; }
            Annals q = h.at(0, 0); for (int c = 0; c < Annals.CELLS; c++) { Tale.place(q, c); Tale.thing(q, c, i, 1); } for (int k = 0; k < q.relics.size(); k++) Tale.relic(q, k, 1);
        }
    }
    /** About 2 ms on a desktop; the limit only catches something badly wrong. */
    @Test void aSquareIsCheap() {
        real(1).at(0, 0); long start = System.nanoTime(); for (long s = 2; s < 102; s++) real(s).at(0, 0); double ms = (System.nanoTime() - start) / 1e8; assertTrue(ms < 60, ms + " ms for one square");
    }
}
