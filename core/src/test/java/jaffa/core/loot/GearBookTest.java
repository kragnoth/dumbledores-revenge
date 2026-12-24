package jaffa.core.loot;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.loot.Gear.*;
import java.io.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class GearBookTest {
    private static byte[] bytes(GearBook b) throws IOException { var out = new ByteArrayOutputStream(); b.write(out); return out.toByteArray(); }
    private static GearBook book(byte[] b) throws IOException { return GearBook.read(new ByteArrayInputStream(b)); }
    private static GearBook full(int n) {
        GearBook b = new GearBook(); var find = new Loot.Find(6, Grade.SHODDY, true, GearSet.FORGE, Set.of(), true, LootTest.ALL);
        for (int i = 0; i < n; i++) { long seed = i; b.make(id -> Loot.find(seed, id, Base.values()[(int) seed % 18], find)); }
        return b;
    }

    @Test void savingAndLoadingKeepsEverything() throws IOException {
        GearBook b = full(5000);
        for (Piece p : List.copyOf(b.pieces())) { // give every field something to lose
            Piece q = p.appraised().withWear(p.id() % 90);
            if (!q.affixes().isEmpty() && Bench.refusal(q, 0) == null) q = Bench.reroll(q, 0, LootTest.ALL);
            if (Altar.refusal(q) == null) { var r = Altar.offer(q, Altar.Flame.HIGH, false, LootTest.ALL); if (r.piece() == null) { b.destroy(q.id()); continue; } q = r.piece(); }
            b.replace(q);
        }
        byte[] first = bytes(b); GearBook again = book(first); assertEquals(List.copyOf(b.pieces()), List.copyOf(again.pieces())); assertArrayEquals(first, bytes(again));
        assertEquals(0, book(bytes(new GearBook())).size());
    }
    @Test void numbersAreNeverUsedTwice() throws IOException {
        GearBook b = full(3); int last = List.copyOf(b.pieces()).get(2).id(); b.destroy(last); assertNull(b.get(last));
        b = book(bytes(b)); int axe = b.make(id -> Loot.roll(1, id, Base.IRON_AXE, 0)).id(); assertTrue(axe > last); int again = b.make(id -> Loot.roll(1, id, Base.IRON_AXE, 0)).id(); assertTrue(again > axe); b.destroy(again);
        for (Piece p : b.pieces()) { assertEquals(p.base(), Gear.base(p.id())); assertFalse(jaffa.core.Items.valid(p.id())); } assertEquals(jaffa.core.Items.Tool.AXE, jaffa.core.Items.tool(axe)); assertEquals(3, jaffa.core.Items.tier(axe)); assertEquals("iron_axe", jaffa.core.Items.name(axe));
        assertEquals(2, b.keepOnly(Set.of(axe, 7))); assertEquals(1, b.size());
        GearBook c = b; Piece gone = Loot.roll(1, Gear.FIRST, Base.IRON_AXE, 0); assertThrows(IllegalArgumentException.class, () -> c.replace(gone)); assertNull(c.get(Gear.FIRST));
        assertThrows(IllegalArgumentException.class, () -> c.make(id -> gone)); assertEquals(1, c.size());
    }
    @Test void damagedOrNewerBooksAreRefused() throws IOException {
        byte[] good = bytes(full(20));
        for (int n = 0; n < good.length; n++) { byte[] cut = Arrays.copyOf(good, n); assertThrows(IOException.class, () -> book(cut)); }
        byte[] newer = good.clone(); newer[3] = 2; assertThrows(IOException.class, () -> book(newer));
        byte[] base = good.clone(); base[17] = 99; assertThrows(IOException.class, () -> book(base));
        Random r = new Random(1); // whatever is broken, the answer is a book or an IOException, never another error
        for (int i = 0; i < 20_000; i++) { byte[] b = good.clone(); for (int k = 0; k < 3; k++) b[r.nextInt(b.length)] = (byte) r.nextInt(); try { book(b); } catch (IOException expected) { } }
    }
}
