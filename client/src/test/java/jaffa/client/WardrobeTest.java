package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.Avatar;
import jaffa.core.Avatar.Part;
import java.util.*;
import org.junit.jupiter.api.Test;

class WardrobeTest {
    private record Label(String s, float x, float y, int c) {}
    private record Box(float x, float y, float w, float h, int c) {}
    private record Doll(Avatar a, float x, float y, float w, float h, double turn, Figure.Pose pose) {}
    /** Fails if anything lies outside, a text runs over another or over the edge of a box. */
    private static final class Paper implements Ui {
        final List<Label> words = new ArrayList<>(); final List<Box> boxes = new ArrayList<>(); final List<Doll> dolls = new ArrayList<>(); final float w, h; Paper(float w, float h) { this.w = w; this.h = h; }
        public float width() { return w; } public float height() { return h; } public void layer() { }
        private void inside(String what, float x, float y, float bw, float bh) { assertTrue(x >= 0 && y >= 0 && x + bw <= w && y + bh <= h, what + " outside: " + x + "," + y + " " + bw + "x" + bh); }
        public void fill(float x, float y, float fw, float fh, int c) { inside("box", x, y, fw, fh); boxes.add(new Box(x, y, fw, fh, c)); }
        public void icon(int i, float x, float y, float s, float a) { fail("no icons here"); }
        public void avatar(Avatar a, float x, float y, float aw, float ah, float size, float middle, double turn, Figure.Pose pose) { inside("figure", x, y, aw, ah); dolls.add(new Doll(a, x, y, aw, ah, turn, pose)); }
        public void text(String s, float x, float y, int c) {
            inside("text " + s, x, y, Ui.width(s), 7); assertFalse(s.isEmpty());
            for (Label o : words) assertFalse(Math.abs(o.y - y) < 8 && x < o.x + Ui.width(o.s) && o.x < x + Ui.width(s), s + " over " + o.s); words.add(new Label(s, x, y, c));
        }
        void clean() {
            for (Label l : words) for (Box b : boxes) { float r = l.x + Ui.width(l.s), d = l.y + 7; if (b.w > 2 && b.h > 2 && l.x < b.x + b.w && b.x < r && l.y < b.y + b.h && b.y < d) assertTrue(l.x >= b.x && l.y >= b.y && r <= b.x + b.w && d <= b.y + b.h, l.s + " leaves its box"); }
            for (Doll o : dolls) for (Label l : words) assertFalse(l.x < o.x + o.w && o.x < l.x + Ui.width(l.s) && l.y < o.y + o.h && o.y < l.y + 7, l.s + " under a figure");
            assertTrue(dolls.size() <= 11);
        }
        Label word(String s) { return words.stream().filter(o -> o.s.equals(s)).findFirst().orElseThrow(() -> new AssertionError(s + " is not in " + words)); }
        Doll preview() { return dolls.getLast(); }
    }
    // Avatar has to be loaded before its parts, which take their colours from it.
    /** Every page: its tab, how often to press the arrow, its shape and its colours. */
    private record Leaf(String tab, int next, Part shape, Part... colours) {}
    private static final List<Leaf> LEAVES = List.of(new Leaf("SKIN", 0, Part.SKIN), new Leaf("HAIR", 0, Part.HAIR, Part.HAIR_COLOUR), new Leaf("FACE", 0, Part.EYES, Part.EYE_COLOUR), new Leaf("FACE", 1, Part.MOUTH), new Leaf("FACE", 2, Part.EXTRA), new Leaf("TOP", 0, Part.TOP, Part.TOP_COLOUR, Part.TOP_TRIM),
        new Leaf("LEGS", 0, Part.LEGS, Part.LEGS_COLOUR), new Leaf("LEGS", 1, Part.BOOTS, Part.BOOTS_COLOUR), new Leaf("HANDS", 0, Part.GLOVES, Part.GLOVES_COLOUR), new Leaf("HEAD", 0, Part.HAT, Part.HAT_COLOUR), new Leaf("HEAD", 1, Part.GOGGLES), new Leaf("BACK", 0, Part.BACK, Part.BACK_COLOUR));
    private static final int GOLD = 0xFFF0C050, DIMMED = 0xFF9A8F7E;

    private final List<Avatar> done = new ArrayList<>(); private int cancelled, sounds; private float w = 380, h = 210; private double seconds;
    private Wardrobe wardrobe() { return wardrobe(Avatar.PLAIN); }
    private Wardrobe wardrobe(Avatar a) { return new Wardrobe(a, new Random(5), done::add, () -> cancelled++, () -> sounds++); }
    private Paper draw(Wardrobe r) { Paper p = new Paper(w, h); r.draw(p, seconds); p.clean(); return p; }
    private void at(Wardrobe r, float x, float y) { r.mouse(x + (w - 380) / 2, y + Math.min(20, (h - 210) / 2)); }
    private void hit(Wardrobe r, float x, float y) { draw(r); at(r, x, y); r.click(); r.release(); draw(r); }
    private void press(Wardrobe r, String label) { Label l = draw(r).word(label); r.mouse(l.x + 1, l.y + 1); r.click(); r.release(); draw(r); }
    /** The mouse goes where no button is. */
    private void away(Wardrobe r) { at(r, 2, 2); }
    private void open(Wardrobe r, Leaf l) { press(r, l.tab); for (int i = 0; i < 2; i++) hit(r, 312, 21); for (int i = 0; i < l.next; i++) hit(r, 356, 21); }
    private static float[] tile(int i) { return new float[]{191 + i % 5 * 36 + 17, 35 + i / 5 * 40 + 19}; }
    private static float[] swatch(int i) { return new float[]{191 + i % 8 * 22 + 10, 128 + i / 8 * 16 + 7}; }

    @Test void noHatHidesTheHairOnItsTilesButThePlayerKeepsIt() {
        Avatar hat = Avatar.PLAIN.with(Part.HAT, 2); Wardrobe r = wardrobe(hat); press(r, "HAIR"); Paper p = draw(r); assertEquals(0, p.dolls.get(5).a.get(Part.HAT)); assertEquals(2, p.dolls.get(p.dolls.size() - 1).a.get(Part.HAT)); hit(r, tile(5)[0], tile(5)[1]); assertEquals(hat.with(Part.HAIR, 5), r.avatar());
    }
    @Test void everyTileAndColourIsPutOn() {
        for (Leaf l : LEAVES) {
            Wardrobe r = wardrobe(); open(r, l); assertEquals(Avatar.PLAIN, r.avatar()); Paper p = draw(r); assertEquals(l.shape.colour() ? 1 : l.shape.count() + 1, p.dolls.size());
            for (int i = 0; i < l.shape.count(); i++) {
                if (!l.shape.colour()) { Doll d = p.dolls.get(i); Avatar shown = l.shape == Part.EYES ? Avatar.PLAIN.with(Part.GOGGLES, 0) : Avatar.PLAIN; assertEquals(shown.with(l.shape, i), d.a); assertEquals(l.shape == Part.BACK || l.shape == Part.HAIR && l.shape.name(i).equals("braid"), Math.cos(Math.toRadians(d.turn)) < 0); assertEquals(tile(i)[0], d.x + 17); assertEquals(tile(i)[1], d.y + 19); }
                hit(r, tile(i)[0], tile(i)[1]); assertEquals(Avatar.PLAIN.with(l.shape, i), r.avatar()); String name = l.shape.colour() ? i + 1 + " OF 10" : l.shape.name(i).toUpperCase(Locale.ROOT), full = l.shape + ": " + name; draw(r).word(full.length() < 20 || l.shape.colour() ? full : name);
                assertTrue(draw(r).boxes.stream().anyMatch(b -> b.c == GOLD));
            }
            Avatar worn = r.avatar(); hit(r, tile(l.shape.count())[0], tile(l.shape.count())[1]); if (l.shape.count() < 10) assertEquals(worn, r.avatar());
            for (Part c : l.colours) {
                if (l.colours.length > 1) press(r, c == Part.TOP_TRIM ? "TRIM" : "MAIN"); Avatar before = r.avatar(); draw(r).word("COLOUR");
                for (int i = 0; i < c.count(); i++) { int rgb = 0xFF000000 | c.rgb(i); assertTrue(draw(r).boxes.stream().anyMatch(b -> b.c == rgb)); hit(r, swatch(i)[0], swatch(i)[1]); assertEquals(before.with(c, i), r.avatar()); }
            }
            if (l.colours.length == 0) assertTrue(draw(r).words.stream().noneMatch(o -> o.s.equals("COLOUR")));
        }
    }
    @Test void pagesTurnWithArrowsAndTheWheelAndEndSomewhere() {
        Wardrobe r = wardrobe(); press(r, "FACE"); draw(r).word("1/3"); r.scroll(1); draw(r).word("1/3"); r.scroll(-1); draw(r).word("MOUTH: SMILE"); r.scroll(-1); r.scroll(-1); draw(r).word("3/3"); r.scroll(1); draw(r).word("2/3");
        press(r, "FACE"); draw(r).word("2/3"); press(r, "HEAD"); draw(r).word("1/2"); hit(r, 356, 21); draw(r).word("ON THE BROW"); press(r, "HAIR"); r.scroll(-1); draw(r).word("HAIR: CURLS"); assertEquals(Avatar.PLAIN, r.avatar());
    }
    @Test void whatIsUnderTheMouseIsOnlyTriedOn() {
        Wardrobe r = wardrobe(); press(r, "HAIR"); int before = sounds; at(r, tile(6)[0], tile(6)[1]); assertEquals(Avatar.PLAIN.with(Part.HAIR, 6), draw(r).preview().a); draw(r).word("HAIR: CURLS"); at(r, swatch(9)[0], swatch(9)[1]); assertEquals(Avatar.PLAIN.with(Part.HAIR_COLOUR, 9), draw(r).preview().a);
        away(r); assertEquals(Avatar.PLAIN, draw(r).preview().a); assertEquals(Avatar.PLAIN, r.avatar()); assertEquals(before, sounds); press(r, "UNDO"); assertEquals(before, sounds); press(r, "DONE"); assertEquals(List.of(Avatar.PLAIN), done);
    }
    @Test void stepsGoBackAndForth() {
        Wardrobe r = wardrobe(); press(r, "HAIR"); int before = sounds; hit(r, tile(5)[0], tile(5)[1]); Avatar one = r.avatar(); hit(r, tile(5)[0], tile(5)[1]); hit(r, swatch(3)[0], swatch(3)[1]); Avatar two = r.avatar(); assertEquals(before + 2, sounds);
        press(r, "UNDO"); assertEquals(one, r.avatar()); press(r, "UNDO"); assertEquals(Avatar.PLAIN, r.avatar()); press(r, "UNDO"); assertEquals(Avatar.PLAIN, r.avatar()); press(r, "REDO"); press(r, "REDO"); press(r, "REDO"); assertEquals(two, r.avatar()); assertEquals(before + 6, sounds);
        press(r, "UNDO"); hit(r, tile(5)[0], tile(5)[1]); press(r, "REDO"); assertEquals(two, r.avatar()); press(r, "UNDO"); hit(r, tile(1)[0], tile(1)[1]); Avatar three = r.avatar(); press(r, "REDO"); assertEquals(three, r.avatar());
    }
    @Test void thirtyTwoStepsAreKept() {
        Wardrobe r = wardrobe(); press(r, "HAIR"); List<Avatar> all = new ArrayList<>(); for (int i = 0; i < 40; i++) { all.add(r.avatar()); hit(r, tile(i % 10)[0], tile(i % 10)[1]); }
        for (int i = 39; i >= 8; i--) { assertNotEquals(DIMMED, draw(r).word("UNDO").c); press(r, "UNDO"); assertEquals(all.get(i), r.avatar()); } assertEquals(DIMMED, draw(r).word("UNDO").c); press(r, "UNDO"); assertEquals(all.get(8), r.avatar());
    }
    @Test void chanceIsOneStep() {
        Wardrobe r = wardrobe(); press(r, "RANDOM ALL"); assertEquals(Avatar.random(new Random(5)), r.avatar()); press(r, "UNDO"); assertEquals(Avatar.PLAIN, r.avatar());
        for (Leaf l : LEAVES) {
            Set<Part> may = EnumSet.noneOf(Part.class), did = EnumSet.noneOf(Part.class); for (Leaf o : LEAVES) if (o.tab.equals(l.tab)) { may.add(o.shape); may.addAll(List.of(o.colours)); }
            Wardrobe m = wardrobe(); press(m, l.tab); for (int i = 0; i < 40; i++) { Avatar was = m.avatar(); press(m, "MIX THIS"); assertNotEquals(was, m.avatar()); for (Part p : Part.values()) if (m.avatar().get(p) != was.get(p)) did.add(p); Avatar is = m.avatar(); press(m, "UNDO"); assertEquals(was, m.avatar()); press(m, "REDO"); assertEquals(is, m.avatar()); }
            assertEquals(may, did);
        }
    }
    @Test void itEndsWithOrWithoutTheNewLook() {
        Wardrobe r = wardrobe(); press(r, "BACK"); hit(r, tile(4)[0], tile(4)[1]); press(r, "CANCEL"); assertEquals(1, cancelled); assertEquals(List.of(), done); r.key(Menu.Key.BACK); assertEquals(2, cancelled); press(r, "DONE"); assertEquals(List.of(Avatar.PLAIN.with(Part.BACK, 4)), done); assertEquals(2, cancelled);
    }
    @Test void theKeysReachEveryButton() {
        Wardrobe r = wardrobe(); r.key(Menu.Key.NEXT); r.key(Menu.Key.ENTER); draw(r); r.key(Menu.Key.ENTER); assertEquals(0, sounds); r.key(Menu.Key.BEFORE); assertTrue(draw(r).boxes.contains(new Box(312, 188, 60, 1, GOLD))); r.key(Menu.Key.ENTER); assertEquals(List.of(Avatar.PLAIN), done); assertEquals(1, sounds);
        r.key(Menu.Key.NEXT); r.key(Menu.Key.NEXT); assertTrue(draw(r).boxes.contains(new Box(126, 35, 56, 1, GOLD))); r.key(Menu.Key.ENTER); draw(r).word("HAIR: CURLS"); for (int i = 0; i < 7; i++) r.key(Menu.Key.NEXT);
        assertEquals(Avatar.PLAIN.with(Part.HAIR, 0), draw(r).preview().a); assertEquals(Avatar.PLAIN, r.avatar()); r.key(Menu.Key.ENTER); assertEquals(Avatar.PLAIN.with(Part.HAIR, 0), r.avatar());
        away(r); r.click(); int before = sounds; r.key(Menu.Key.ENTER); assertEquals(before, sounds);
    }
    @Test void draggingTurnsTheFigureAndNothingElse() {
        Wardrobe r = wardrobe(); press(r, "HAIR"); assertEquals(25, draw(r).preview().turn); int before = sounds; at(r, 60, 80); r.click(); at(r, 80, 90); assertEquals(55, draw(r).preview().turn);
        at(r, tile(6)[0], tile(6)[1]); assertEquals(Avatar.PLAIN, draw(r).preview().a); double turn = draw(r).preview().turn; assertEquals(25 + 1.5 * (tile(6)[0] - 60), turn, 1e-6); r.release(); assertEquals(Avatar.PLAIN, r.avatar()); assertEquals(before, sounds);
        at(r, 60, 80); assertEquals(turn, draw(r).preview().turn); r.release(); at(r, 342, 195); r.release(); assertEquals(List.of(), done); assertEquals(turn, draw(r).preview().turn);
        at(r, tile(6)[0], tile(6)[1]); draw(r); r.click(); at(r, 60, 80); assertEquals(turn, draw(r).preview().turn); assertEquals(Avatar.PLAIN.with(Part.HAIR, 6), r.avatar());
    }
    @Test void theFigureMoves() {
        Wardrobe r = wardrobe(); seconds = 2.3; double[] speed = {1, 1.1, 1.6, 1, .8};
        for (int i = 0; i <= 5; i++) { Figure.Act a = Figure.Act.values()[i % 5]; Paper p = draw(r); p.word(a.name()); assertArrayEquals(Figure.pose(a, seconds * speed[i % 5], Double.NaN, 0, 0).forward(), p.preview().pose.forward(), 1e-9); hit(r, 101, 169); } hit(r, 9, 169); hit(r, 9, 169); draw(r).word("SWIM");
    }
    @Test void everythingFitsOnEveryPage() {
        for (float[] size : new float[][]{{380, 210}, {398, 224}, {426, 240}, {640, 360}}) for (Leaf l : LEAVES) {
            w = size[0]; h = size[1]; int longest = 0; if (!l.shape.colour()) for (int i = 1; i < l.shape.count(); i++) if (l.shape.name(i).length() > l.shape.name(longest).length()) longest = i;
            Wardrobe r = wardrobe(Avatar.PLAIN.with(l.shape, longest)); open(r, l); Paper p = draw(r); if (!l.shape.colour()) { String name = l.shape.name(longest).toUpperCase(Locale.ROOT); assertTrue(p.words.stream().anyMatch(o -> o.s.endsWith(name)), name + " is cut"); }
            for (Part c : l.colours) if (c == Part.TOP_TRIM) press(r, "TRIM"); for (int i = 0; i < 5; i++) hit(r, 101, 169); r.key(Menu.Key.NEXT); draw(r); Label title = p.word("YOUR LOOK"); assertEquals((w - 380) / 2 + 8, title.x); assertEquals(Math.min(20, (h - 210) / 2) + 6, title.y);
        }
    }
}
