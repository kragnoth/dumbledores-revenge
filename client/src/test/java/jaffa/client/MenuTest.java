package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.server.Worlds;
import java.util.*;
import org.junit.jupiter.api.Test;

class MenuTest {
    private final List<Menu.Act> acts = new ArrayList<>(); private float w = 250, h = 210; private boolean small; private double volume = .7;
    private Menu menu(boolean inGame) { return new Menu(inGame, () -> volume, () -> "PS2", () -> small, () -> Avatar.PLAIN, acts::add); }
    private Paper draw(Menu m) { Paper p = new Paper(w, h); m.draw(p); p.clear(); return p; }
    private void press(Menu m, String label) { Paper.Word l = draw(m).all.stream().filter(o -> o.s().equals(label)).findFirst().orElseThrow(() -> new AssertionError(label + " is not there")); m.mouse(l.x() + 1, l.y() + 1); m.click(); draw(m); }
    /** The page is drawn wider than the one before it, so not at once. */
    private void look(Menu m) { Paper.Word l = draw(m).all.stream().filter(o -> o.s().equals("Your look")).findFirst().orElseThrow(); m.mouse(l.x() + 1, l.y() + 1); m.click(); m.release(); assertEquals(Menu.Page.FIGURE, m.page()); }
    private static Worlds.World world(String name, boolean fits) { return new Worlds.World(name, Mode.SURVIVAL, 1_700_000_000_000L, fits); }
    private void write(Menu m, String s) { for (char c : s.toCharArray()) m.type(c); }
    private void only(Menu.Act a) { assertEquals(List.of(a), acts); acts.clear(); }

    @Test void theWorldPlayedLastGoesOnFromTheFirstPage() {
        Menu m = menu(false); assertTrue(draw(m).all.stream().noneMatch(l -> l.s().startsWith("Continue"))); m.worlds(List.of(world("old", false), world("my_house", true), world("b", true))); press(m, "Continue my house"); only(new Menu.Act.Play("my_house"));
        press(m, "Quit"); only(new Menu.Act.Quit()); press(m, "+"); only(new Menu.Act.Volume(.8)); volume = 0; press(m, "-"); only(new Menu.Act.Volume(0));
    }
    @Test void aNewWorldHasANameASeedAndAMode() {
        Menu m = menu(false); press(m, "New world"); write(m, "My/ housee"); m.key(Menu.Key.ERASE); press(m, "any"); write(m, "42"); press(m, "Creative"); press(m, "Create"); only(new Menu.Act.Create("My house", "42", Mode.CREATIVE));
        m.key(Menu.Key.BACK); assertEquals(Menu.Page.TITLE, m.page()); press(m, "New world"); m.key(Menu.Key.ENTER); only(new Menu.Act.Create("", "", Mode.SURVIVAL));
        write(m, "x".repeat(99)); m.key(Menu.Key.ENTER); only(new Menu.Act.Create("x".repeat(Worlds.LONGEST), "", Mode.SURVIVAL));
    }
    @Test void aWorldIsDeletedOnlyAfterASecondClickSomewhereElse() {
        Menu m = menu(false); m.worlds(List.of(world("a", true), world("b", true))); press(m, "Worlds"); press(m, "Delete"); assertEquals(Menu.Page.WORLDS, m.page());
        press(m, "b"); press(m, "Delete"); m.click(); m.click(); assertEquals(List.of(), acts); m.open(Menu.Page.WORLDS); press(m, "Delete"); press(m, "Keep it"); assertEquals(List.of(), acts);
        press(m, "Delete"); press(m, "Yes, delete it"); only(new Menu.Act.Delete("b")); assertEquals(Menu.Page.WORLDS, m.page());
    }
    @Test void aWorldWithOlderLandIsNotOpened() {
        Menu m = menu(false); m.worlds(List.of(world("a", false))); press(m, "Worlds"); press(m, "a"); press(m, "a"); press(m, "Play"); assertEquals(List.of(), acts);
        m.worlds(List.of(world("a", true))); press(m, "Play"); only(new Menu.Act.Play("a")); press(m, "a"); only(new Menu.Act.Play("a"));
    }
    @Test void manyWorldsGoOverSeveralPages() {
        Menu m = menu(false); List<Worlds.World> all = new ArrayList<>(); for (int i = 0; i < 12; i++) all.add(world("w" + i, true)); m.worlds(all); press(m, "Worlds"); press(m, ">"); m.scroll(-1); m.scroll(-1); press(m, "w11"); m.worlds(all.subList(0, 3)); press(m, "w2"); press(m, "Play"); only(new Menu.Act.Play("w2"));
    }
    @Test void nothingIsLeftBeforeItIsSaved() {
        Menu m = menu(true); m.key(Menu.Key.BACK); only(new Menu.Act.Resume()); press(m, "Save"); only(new Menu.Act.Save(null)); assertEquals(Menu.Page.SAVING, m.page()); m.key(Menu.Key.BACK); m.click(); assertEquals(List.of(), acts);
        m.failed("disk full", null); assertTrue(draw(m).all.stream().noneMatch(l -> l.s().equals("Leave without saving"))); press(m, "Try again"); only(new Menu.Act.Save(null));
        m.open(Menu.Page.PAUSE); press(m, "Save and quit"); only(new Menu.Act.Save(Menu.End.QUIT)); m.failed("no", Menu.End.QUIT); press(m, "Leave without saving"); only(new Menu.Act.Abandon(Menu.End.QUIT));
        m.open(Menu.Page.PAUSE); press(m, "Save and leave to the menu"); only(new Menu.Act.Save(Menu.End.MENU));
    }
    @Test void lettersAndVolumeAreSetHereToo() { Menu m = menu(true); press(m, "Letters: large"); only(new Menu.Act.Letters(true)); small = true; press(m, "Letters: small"); only(new Menu.Act.Letters(false)); press(m, "Picture: PS2"); only(new Menu.Act.Look()); }
    @Test void theLookIsChangedFromBothPagesInWideAndNarrowWindows() {
        for (float wide : new float[]{250, 426}) for (boolean inGame : new boolean[]{false, true}) {
            w = wide; Menu m = menu(inGame); Menu.Page home = m.page(); look(m); assertEquals(Wardrobe.WIDE, m.least()); m.key(Menu.Key.BACK); assertEquals(home, m.page()); assertEquals(Menu.LEAST, m.least()); assertEquals(List.of(), acts);
            look(m); w = 426; press(m, "Done"); only(new Menu.Act.Dress(Avatar.PLAIN)); assertEquals(home, m.page());
        }
    }
    @Test void aButtonThatIsOffSaysWhy() { Menu m = menu(false); m.worlds(List.of(world("a", false))); press(m, "Worlds"); press(m, "Play"); assertTrue(draw(m).says("Choose a world first.")); }
    @Test void theKeysReachEveryButton() { Menu m = menu(false); draw(m); m.key(Menu.Key.BEFORE); m.key(Menu.Key.ENTER); only(new Menu.Act.Quit()); m.key(Menu.Key.NEXT); draw(m); m.key(Menu.Key.ENTER); assertEquals(Menu.Page.CREATE, m.page()); }
    @Test void everythingFitsInEveryLook() {
        List<Worlds.World> all = new ArrayList<>(); for (int i = 0; i < 9; i++) all.add(world("W".repeat(Worlds.LONGEST - 1) + i, i % 2 == 0));
        for (int[] size : Paper.WINDOWS) for (boolean inGame : new boolean[]{false, true}) { Paper like = Paper.of(size, Menu.LEAST, inGame); w = like.w; h = like.h; Menu m = menu(inGame); m.worlds(all); draw(m);
            for (Menu.Page p : Menu.Page.values()) if (p != Menu.Page.FIGURE) { m.open(Menu.Page.WORLDS); draw(m); m.choose(); draw(m); m.note("Could not delete all of " + "W".repeat(24) + ": access denied, saves/world/chunks/3.-4.tmp"); draw(m); if (p == Menu.Page.CREATE) { m.open(p); write(m, "W".repeat(99)); } else m.open(p); if (p == Menu.Page.FAILED) m.failed("no space left on device, saves/" + "W".repeat(80) + "/chunks/something.tmp", Menu.End.QUIT); draw(m); } }
    }
}
