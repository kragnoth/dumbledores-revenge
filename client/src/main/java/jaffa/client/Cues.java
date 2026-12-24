package jaffa.client;

import jaffa.core.*;
import jaffa.core.creature.Animal;
import java.util.*;

/** Decides which sound goes with what happens, and hands it to whatever plays it. Knows no sound device, so tests can listen in. */
final class Cues {
    /** What plays the sounds: {@link Sounds}, or a test that writes them down. */
    interface Output {
        void play(String name, double x, double y, double z, double loud);
        void here(String name);
        /** Like play, but exactly in tune. */
        void note(String name, double x, double y, double z, double loud);
        void loop(String name, double x, double y, double z, double loud, double pitch);
    }
    static final double STRIDE = 1.65, RUN_STRIDE = 2.1, SOFT = 6, HARD = 14;
    private static final int AROUND = 16, ABOVE = 10;

    private final Output out;
    private ToClient.Chest open; private final Map<Integer, Integer> had = new HashMap<>(); private boolean known;
    private static final double TOGETHER = .3; private final Map<Integer, Double> more = new HashMap<>(), gone = new HashMap<>();
    private double walked = STRIDE / 2, falling, wait; private boolean stood = true;
    /** The loudest source of each loop: x, y, z, loudness, pitch. */
    private final Map<String, double[]> near = new HashMap<>();

    Cues(Output out) { this.out = out; }

    private void material(Block b, String what, int x, int y, int z, double loud) { if (b.target()) out.play(Sounds.material(b) + what, x + .5, y + .5, z + .5, loud); }
    void broke(Block b, int x, int y, int z) { material(b, "_break", x, y, z, 1); }
    /** A blow that did not break the block yet. The one that does is {@link #broke}, so each blow is heard once. */
    void struck(Block b, int x, int y, int z) { material(b, "_dig", x, y, z, 1); }
    /** The whoosh, softly, once for each stroke through empty air. Once a frame; at low frame rates the strike can be over within one, then the moment of contact counts. */
    void swung(Swing s, boolean contact, boolean atBlock, Player p) {
        if (!s.moving() && !contact) { whooshed = false; return; }
        if (!whooshed && !atBlock && s.kind() != Swing.Kind.CHISEL && (contact || s.striking() && s.k() < 1)) {
            out.play(s.kind() == Swing.Kind.HAMMER || s.kind() == Swing.Kind.AXE ? "swing_heavy" : "swing_light", p.body.x + p.lookX(), p.eyeY() + p.lookY(), p.body.z + p.lookZ(), s.kind() == Swing.Kind.HAND ? .25 : .5); whooshed = true;
        }
        if (contact) whooshed = false;
    }
    private boolean whooshed;
    void placed(Block b, int x, int y, int z) { material(b, "_place", x, y, z, 1); }
    void chiselled(Block b, int x, int y, int z) { material(b, "_dig", x, y, z, .7); }
    void exploded(ToClient.Explosion e) { out.play("explosion", e.x(), e.y(), e.z(), 1); }
    void landed(ClientWorld.Fall f) { out.play("land_sand", f.x, f.y, f.z, Math.min(1, .3 + f.landed / 25)); }
    /** A bite of something: dry leaves crunch just like it. */
    void ate() { out.here("leaves_dig"); }
    /** A peg goes in, with its note as a foretaste, or comes out with a tick. */
    void pegged(ClientWorld cw, Music.Hole h) {
        Tune t = cw.music.tunes.get(Gears.key(h.x(), h.y(), h.z())); boolean out = t != null && t.has(h.step(), h.note());
        if (out) this.out.play("wood_dig", h.x() + .5, h.y() + .5, h.z() + .5, .6); else this.out.note("chime_wood_" + (h.note() + 1), h.x() + .5, h.y() + .5, h.z() + .5, .8);
    }
    void clicked() { out.here("click"); }

    void opened(ToClient.Chest c) { if (!c.open()) return; open = c; out.play("chest_open", c.x() + .5, c.y() + .5, c.z() + .5, 1); }
    /** The inventory was closed; that also shuts the chest, if one was open. */
    void closed() { if (open != null) out.play("chest_close", open.x() + .5, open.y() + .5, open.z() + .5, 1); open = null; }

    /** A press that starts to work, or a spring pad that throws something. */
    void worked(ClientWorld cw, ToClient.Work w) { ClientWorld.Machine m = cw.machine(w.x(), w.y(), w.z()); if (m != null && m.kind == Block.SPRING_PAD) out.play("spring_" + (Springs.strength(m.item) + 1), w.x() + .5, w.y() + .5, w.z() + .5, 1); if (m != null && m.kind == Block.PRESS) out.play("press", w.x() + .5, w.y() + .5, w.z() + .5, 1); }

    /** The bag changed: remembers what there is more of. */
    void bag(ClientWorld cw) {
        Map<Integer, Integer> has = new HashMap<>(); for (int i = 0; i < cw.bagItems.length; i++) has.put(cw.bagItems[i], cw.bagCounts[i]);
        if (known) has.forEach((item, n) -> { if (n > had.getOrDefault(item, 0)) more.put(item, TOGETHER); });
        had.clear(); had.putAll(has); known = true;
    }
    /** Once a frame. Picked up is what lay near the player, is gone, and is in the bag; the two messages may come a few frames apart. Crafting, chests and commands stay quiet. */
    void picked(ClientWorld cw, Player p, double dt) {
        more.replaceAll((item, left) -> left - dt); more.values().removeIf(left -> left <= 0); gone.replaceAll((item, left) -> left - dt); gone.values().removeIf(left -> left <= 0);
        for (ClientWorld.Pile l : cw.taken) if (Math.hypot(Math.hypot(l.x - p.body.x, l.z - p.body.z), l.y - p.body.y) < 3) gone.put(l.item, TOGETHER);
        if (gone.keySet().removeIf(item -> more.remove(item) != null)) out.here("pickup");
    }

    /** Footsteps and landings. Once a frame, after the player has moved. */
    void moved(World w, Player p, double dt) {
        Body b = p.body; Block in = w.get((int) Math.floor(b.x), (int) Math.floor(b.y + .6), (int) Math.floor(b.z));
        if (p.fly || in.liquid()) { stood = true; falling = 0; walked = STRIDE / 2; return; }
        if (b.onGround && !stood && falling >= SOFT) { out.play(falling >= HARD ? "land_hard" : "land_soft", b.x, b.y, b.z, Math.min(1, falling / 20)); walked = 0; }
        if (b.onGround) {
            double speed = Math.hypot(b.vx - p.beltX, b.vz - p.beltZ); walked = speed < .5 ? STRIDE / 2 : walked + speed * dt;
            if (walked >= (speed > 5.8 ? RUN_STRIDE : STRIDE)) { walked = 0; Block under = p.decks.standing() ? Block.PLANKS : under(w, b); if (under != null) out.play(Sounds.material(under) + "_step", b.x, b.y, b.z, 1); }
        }
        stood = b.onGround; falling = b.onGround ? 0 : Math.max(0, -b.vy);
    }
    /** What the feet rest on, also when they hang half over an edge. */
    private static Block under(World w, Body b) {
        double r = b.width / 2 - .01;
        for (double[] d : new double[][]{{0, 0}, {-r, -r}, {r, -r}, {-r, r}, {r, r}}) { Block k = w.get((int) Math.floor(b.x + d[0]), (int) Math.floor(b.y - .05), (int) Math.floor(b.z + d[1])); if (k.solid()) return k; }
        return null;
    }

    void munched(Creatures.Look l) { out.play("leaves_dig", l.x, l.y + .3, l.z, .5); }
    /** Hooves and voices. Once a frame, after the herd. A frightened animal calls at once; otherwise now and then, and never two in the same breath. */
    void animals(Herd herd, double dt) {
        quiet -= dt;
        herd.each((beast, look) -> {
            String who = beast.kind.name().toLowerCase(Locale.ROOT); boolean fright = beast.pose == Animal.Pose.BOLT;
            if (look.stepped && beast.kind != Animal.CHICKEN) out.play("hoof_", look.x, look.y, look.z, (look.act == Creatures.Act.RUN ? .8 : .35) * (beast.kind == Animal.COW ? 1 : .7));
            Double left = calls.get(beast); if (left == null) left = 2 + random.nextDouble() * 20; left -= dt;
            if (fright && !scared.contains(beast)) { scared.add(beast); left = random.nextDouble() * .25; quiet = Math.min(quiet, .1); } else if (!fright) scared.remove(beast);
            if (left <= 0 && quiet <= 0 && beast.pose != Animal.Pose.PERCH) { out.play(who + "_call", look.x, look.y + .5, look.z, fright ? 1 : .7); quiet = fright ? .12 : 1.5; left = 8 + random.nextDouble() * 22; }
            calls.put(beast, left);
        });
        if (calls.size() > herd.looks().size()) { calls.keySet().removeIf(b -> !herd.has(b)); scared.removeIf(b -> !herd.has(b)); }
    }
    private final Map<ClientWorld.Beast, Double> calls = new HashMap<>(); private final Set<ClientWorld.Beast> scared = new HashSet<>(); private double quiet; private final Random random = new Random(5);

    /** Keeps the steady sounds of the surroundings going. Once a frame; looks around only four times a second. */
    void around(ClientWorld cw, Player p, double dt) {
        if ((wait -= dt) <= 0) { wait = .25; near.clear(); liquids(cw.world, p); machines(cw, p); }
        near.remove("fuse"); for (ClientWorld.Tnt t : cw.tnt.values()) source(p, "fuse", t.x, t.y + .5, t.z, 1, 1);
        near.forEach((name, s) -> out.loop(name, s[0], s[1], s[2], s[3], s[4]));
    }
    private void source(Player p, String name, double x, double y, double z, double loud, double pitch) {
        double[] was = near.get(name); double h = heard(p, name, x, y, z, loud);
        if (h > 0 && (was == null || h > heard(p, name, was[0], was[1], was[2], was[3]))) near.put(name, new double[]{x, y, z, loud, pitch});
    }
    private static double heard(Player p, String name, double x, double y, double z, double loud) { double dx = x - p.body.x, dy = y - p.eyeY(), dz = z - p.body.z; return loud * Sounds.heard(name, Math.sqrt(dx * dx + dy * dy + dz * dz)); }
    private void liquids(World w, Player p) {
        int px = (int) Math.floor(p.body.x), py = (int) Math.floor(p.eyeY()), pz = (int) Math.floor(p.body.z);
        for (int z = pz - AROUND; z <= pz + AROUND; z++) for (int x = px - AROUND; x <= px + AROUND; x++) {
            Chunk c = w.chunkAt(x, z); if (c == null) continue;
            for (int y = Math.max(0, py - ABOVE); y <= Math.min(Chunk.HEIGHT - 1, py + ABOVE); y++) {
                Block b = c.get(x & 15, y, z & 15); if (!b.liquid()) continue;
                if (b.fluid() == Block.LAVA) source(p, "lava", x + .5, y + .5, z + .5, 1, 1); else if (b.fluid() == Block.WATER) source(p, "water", x + .5, y + .5, z + .5, b.source() ? .3 : 1, 1);
            }
        }
    }
    private void machines(ClientWorld cw, Player p) {
        int cx = (int) Math.floor(p.body.x) >> 4, cz = (int) Math.floor(p.body.z) >> 4;
        for (int z = cz - 1; z <= cz + 1; z++) for (int x = cx - 1; x <= cx + 1; x++) {
            var here = cw.machines.get(Chunk.key(x, z)); if (here == null) continue;
            for (var e : here.entrySet()) if (e.getValue().speed != 0) { int i = e.getKey(); source(p, "cog", (x << 4) + (i & 15) + .5, (i >> 8) + .5, (z << 4) + (i >> 4 & 15) + .5, .5, Math.abs(e.getValue().speed) / 32); }
        }
    }
}
