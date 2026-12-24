package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.server.Worlds;
import java.util.*;
import org.junit.jupiter.api.Test;

class MenuTest {
    private record Label(String s, float x, float y) {}
    /** Fails if anything lies outside or a text runs over another. */
    private static final class Paper implements Ui {
        final List<Label> words = new ArrayList<>(); final float w, h; Paper(float w, float h) { this.w = w; this.h = h; }
        public float width() { return w; } public float height() { return h; } public void layer() { }
        public void fill(float x, float y, float fw, float fh, int c) { assertTrue(x >= 0 && y >= 0 && x + fw <= w && y + fh <= h, "box outside: " + x + "," + y + " " + fw + "x" + fh); }
        public void icon(int i, float x, float y, float s, float a) { assertTrue(x >= 0 && y >= 0 && x + s <= w && y + s <= h); }
        public void text(String s, float x, float y, int c) {
            assertTrue(x >= 0 && x + Ui.width(s) <= w && y >= 0 && y + 7 <= h, "text outside: " + s);
            for (Label o : words) assertFalse(!s.isEmpty() && !o.s.isEmpty() && Math.abs(o.y - y) < 8 && x < o.x + Ui.width(o.s) && o.x < x + Ui.width(s), s + " over " + o.s); words.add(new Label(s, x, y));
        }
    }
    private final List<Menu.Act> acts = new ArrayList<>(); private float w = 380, h = 210; private double volume = .7;
    private Menu menu(boolean inGame) { return new Menu(inGame, () -> volume, () -> "PS2", () -> Avatar.PLAIN, acts::add); }
    private Paper draw(Menu m) { Paper p = new Paper(w, h); m.draw(p); return p; }
    private void press(Menu m, String label) { Label l = draw(m).words.stream().filter(o -> o.s.equals(label)).findFirst().orElseThrow(() -> new AssertionError(label + " is not there")); m.mouse(l.x + 1, l.y + 1); m.click(); draw(m); }
    private static Worlds.World world(String name, boolean fits) { return new Worlds.World(name, Mode.SURVIVAL, 1_700_000_000_000L, fits); }
    private void write(Menu m, String s) { for (char c : s.toCharArray()) m.type(c); }
    private void only(Menu.Act a) { assertEquals(List.of(a), acts); acts.clear(); }

    @Test void theWorldPlayedLastGoesOnFromTheFirstPage() {
        Menu m = menu(false); assertTrue(draw(m).words.stream().noneMatch(l -> l.s.startsWith("CONTINUE"))); m.worlds(List.of(world("old", false), world("my_house", true), world("b", true))); press(m, "CONTINUE my house"); only(new Menu.Act.Play("my_house"));
        press(m, "QUIT"); only(new Menu.Act.Quit()); press(m, "+"); only(new Menu.Act.Volume(.8)); volume = 0; press(m, "-"); only(new Menu.Act.Volume(0));
    }
    @Test void aNewWorldHasANameASeedAndAMode() {
        Menu m = menu(false); press(m, "NEW WORLD"); write(m, "My/ housee"); m.key(Menu.Key.ERASE); press(m, "any"); write(m, "42"); press(m, "CREATIVE"); press(m, "CREATE"); only(new Menu.Act.Create("My house", "42", Mode.CREATIVE));
        m.key(Menu.Key.BACK); assertEquals(Menu.Page.TITLE, m.page()); press(m, "NEW WORLD"); m.key(Menu.Key.ENTER); only(new Menu.Act.Create("", "", Mode.SURVIVAL));
        write(m, "x".repeat(99)); m.key(Menu.Key.ENTER); only(new Menu.Act.Create("x".repeat(Worlds.LONGEST), "", Mode.SURVIVAL));
    }
    @Test void aWorldIsDeletedOnlyAfterASecondClickSomewhereElse() {
        Menu m = menu(false); m.worlds(List.of(world("a", true), world("b", true))); press(m, "WORLDS"); press(m, "DELETE"); assertEquals(Menu.Page.WORLDS, m.page());
        press(m, "b"); press(m, "DELETE"); m.click(); m.click(); assertEquals(List.of(), acts); m.open(Menu.Page.WORLDS); press(m, "DELETE"); press(m, "KEEP IT"); assertEquals(List.of(), acts);
        press(m, "DELETE"); press(m, "YES, DELETE IT"); only(new Menu.Act.Delete("b")); assertEquals(Menu.Page.WORLDS, m.page());
    }
    @Test void aWorldWithOlderLandIsNotOpened() {
        Menu m = menu(false); m.worlds(List.of(world("a", false))); press(m, "WORLDS"); press(m, "a"); press(m, "a"); press(m, "PLAY"); assertEquals(List.of(), acts);
        m.worlds(List.of(world("a", true))); press(m, "PLAY"); only(new Menu.Act.Play("a")); press(m, "a"); only(new Menu.Act.Play("a"));
    }
    @Test void manyWorldsGoOverSeveralPages() {
        Menu m = menu(false); List<Worlds.World> all = new ArrayList<>(); for (int i = 0; i < 12; i++) all.add(world("w" + i, true)); m.worlds(all); press(m, "WORLDS"); press(m, ">"); m.scroll(-1); m.scroll(-1); press(m, "w11"); m.worlds(all.subList(0, 3)); press(m, "w2"); press(m, "PLAY"); only(new Menu.Act.Play("w2"));
    }
    @Test void nothingIsLeftBeforeItIsSaved() {
        Menu m = menu(true); m.key(Menu.Key.BACK); only(new Menu.Act.Resume()); press(m, "SAVE"); only(new Menu.Act.Save(null)); assertEquals(Menu.Page.SAVING, m.page()); m.key(Menu.Key.BACK); m.click(); assertEquals(List.of(), acts);
        m.failed("disk full", null); assertTrue(draw(m).words.stream().noneMatch(l -> l.s.equals("LEAVE WITHOUT SAVING"))); press(m, "TRY AGAIN"); only(new Menu.Act.Save(null));
        m.open(Menu.Page.PAUSE); press(m, "SAVE AND QUIT"); only(new Menu.Act.Save(Menu.End.QUIT)); m.failed("no", Menu.End.QUIT); press(m, "LEAVE WITHOUT SAVING"); only(new Menu.Act.Abandon(Menu.End.QUIT));
        m.open(Menu.Page.PAUSE); press(m, "SAVE AND LEAVE TO THE MENU"); only(new Menu.Act.Save(Menu.End.MENU));
    }
    @Test void theKeysReachEveryButton() { Menu m = menu(false); draw(m); m.key(Menu.Key.BEFORE); m.key(Menu.Key.ENTER); only(new Menu.Act.Quit()); m.key(Menu.Key.NEXT); draw(m); m.key(Menu.Key.ENTER); assertEquals(Menu.Page.CREATE, m.page()); }
    @Test void everythingFitsInEveryLook() {
        List<Worlds.World> all = new ArrayList<>(); for (int i = 0; i < 9; i++) all.add(world("W".repeat(Worlds.LONGEST - 1) + i, i % 2 == 0));
        for (float[] size : new float[][]{{380, 210}, {426, 240}, {398, 224}, {640, 360}}) for (boolean inGame : new boolean[]{false, true}) { w = size[0]; h = size[1]; Menu m = menu(inGame); m.worlds(all); draw(m);
            for (Menu.Page p : Menu.Page.values()) { m.open(Menu.Page.WORLDS); press(m, all.get(0).folder()); if (p == Menu.Page.CREATE) { m.open(p); write(m, "W".repeat(99)); } else m.open(p); if (p == Menu.Page.FAILED) m.failed("no space left on device, saves/" + "W".repeat(80) + "/chunks/something.tmp", Menu.End.QUIT); draw(m); } }
    }
}
