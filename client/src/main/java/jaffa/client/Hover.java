package jaffa.client;

import jaffa.core.*;
import java.util.*;

/** Says what the player is looking at. */
final class Hover {
    /** @param item for the picture; 0 for none. The first line is the name. */
    record Info(int item, List<String> lines) {}
    private Hover() {}

    /** The nearest block or liquid surface in view, or null. */
    static World.Hit look(World w, Player p, World.Hit solid) {
        if (p.eyesIn(w).liquid()) return solid;
        double far = solid == null ? Rules.REACH : Math.sqrt(sq(solid.x() + .5 - p.body.x) + sq(solid.y() + .5 - p.eyeY()) + sq(solid.z() + .5 - p.body.z));
        for (double d = .2; d < far; d += .1) {
            int x = (int) Math.floor(p.body.x + p.lookX() * d), z = (int) Math.floor(p.body.z + p.lookZ() * d); double ey = p.eyeY() + p.lookY() * d; int y = (int) Math.floor(ey); Block b = w.get(x, y, z);
            if (b.liquid() && (ey - y < b.surface() || w.get(x, y + 1, z).liquid())) return new World.Hit(x, y, z, 0, 1, 0);
        }
        return solid;
    }
    private static double sq(double v) { return v * v; }

    static Info about(ClientWorld cw, World.Hit t) {
        if (t == null) return null;
        Block b = cw.world.get(t.x(), t.y(), t.z()), kind = b.liquid() ? b.fluid() : b; if (b == Block.AIR) return null;
        List<String> out = new ArrayList<>(); int shape = cw.world.shape(t.x(), t.y(), t.z()); out.add(Ui.nice(kind.name()) + (shape == 0 ? "" : " " + Shapes.name(shape)));
        if (b.liquid()) out.add(b.source() ? "still" : b == Block.WATER_FALL || b == Block.LAVA_FALL ? "falling" : "running, " + b.level() + (kind == Block.LAVA ? " of 4" : " of 8"));
        ClientWorld.Machine m = cw.machine(t.x(), t.y(), t.z());
        Farming.Plant plant = b == Block.CROP || b == Block.TRELLIS ? Farming.plant(cw.world.note(t.x(), t.y(), t.z())) : null; if (b == Block.CROP && plant != null) out.set(0, Ui.nice(plant.name())); if (b == Block.TRELLIS && plant != null) out.add(Ui.nice(plant.name()));
        if (b.crop() || b == Block.TRELLIS && plant != null) { int left = cw.world.stage(t.x(), t.y(), t.z()); out.add(left == 0 ? "ripe" : "growing, " + (Farming.STEPS - left + 1) + " of " + (Farming.STEPS + 1)); }
        if (b.farmland()) out.add(b == Block.WET_FARMLAND ? "wet" : "dry, wants water within " + Farming.DAMP + " blocks");
        if (kind == Block.CHEST || kind == Block.FURNACE || kind == Block.DOOR) out.add("right click to open");
        if (kind == Block.BED) out.add("right click to come back here");
        if (m != null && (m.kind == Block.FUNNEL_IN || m.kind == Block.FUNNEL_OUT)) {
            int side = Funnels.faces(cw.world, t.x(), t.y(), t.z(), m.kind); int[] f = side < 0 ? null : Funnels.SIDES[side];
            out.add(f == null ? "put it against a chest" : (m.kind == Block.FUNNEL_IN ? "fills the " : "empties the ") + Ui.nice(cw.world.get(t.x() + f[0], t.y() + f[1], t.z() + f[2]).name()));
            out.add(m.item == 0 ? "lets everything through" : "only " + Ui.nice(Items.name(m.item)));
        } else if (m != null) {
            if (m.kind == Block.BELT && m.speed != 0) out.add("runs " + (m.axis == 0 ? m.speed > 0 ? "south" : "north" : m.speed > 0 ? "west" : "east"));
            out.add(m.speed == 0 ? "not turning" : Math.round(Math.abs(m.speed)) + " rpm");
            if (m.kind == Block.CRAFTER) out.add(m.item == 0 ? "empty" : "holds " + Ui.nice(Items.name(m.item)));
            if (m.kind == Block.CRUSHING_WHEEL && !paired(cw, t, m)) out.add("needs a partner turning inwards");
            if (m.kind == Block.WATER_WHEEL && m.speed == 0) out.add("needs water below or on one side");
            if (m.kind == Block.MOTOR) out.add("right click for speed");
            if (m.kind == Block.PEG_DRUM) {
                Music.Hole h = cw.music.aimed; if (Math.abs(m.speed) > Tune.TOO_FAST) out.add("too fast to play");
                if (h != null) out.add(h.note() < 0 ? "right click turns it by hand" : "step " + (h.step() + 1) + ", note " + (h.note() + 1) + " of " + Tune.NOTES);
            }
            if (m.work > 0) out.add("working " + Math.round(m.work * 100) + "%");
        }
        if (kind == Block.SPRING_PAD && m != null && m.item != 0) {
            int f = Springs.facing(m.item), s = Springs.strength(m.item); out.clear(); out.add("spring pad"); out.add("throws " + (f <= Springs.DOWN ? Springs.HIGH[s] : Springs.FAR[s]) + " blocks " + Springs.name(f));
            if (Springs.path(cw.world, t.x(), t.y(), t.z(), m.item, Rules.PLAYER_WIDTH, Rules.PLAYER_HEIGHT).isEmpty()) out.add("no room to throw you");
            out.add("hammer: right click for strength,"); out.add("with left shift to turn it");
        }
        if (kind == Block.CHIME) { out.removeLast(); Block under = cw.world.get(t.x(), t.y() - 1, t.z()); out.add("sounds of " + Music.voice(under) + (Music.loud(under) < 1 ? ", muffled" : "")); }
        if (kind == Block.TNT) out.add("right click to light");
        return new Info(plant != null ? plant.item() : Items.of(kind), out);
    }
    private static boolean paired(ClientWorld cw, World.Hit t, ClientWorld.Machine m) {
        int dx = m.axis == 2 ? 2 : 0, dz = 2 - dx;
        for (int s = -1; s <= 1; s += 2) {
            ClientWorld.Machine o = cw.machine(t.x() + s * dx, t.y(), t.z() + s * dz); if (o == null || o.kind != m.kind || o.axis != m.axis || o.speed * m.speed >= 0) continue;
            if (m.axis == 2 == (s > 0 ? m.speed : o.speed) < 0) return true;
        }
        return false;
    }

    /** At the top in the middle, or as far left of the map as it must. */
    static void draw(Ui ui, Info i, float right) {
        List<String> t = i.lines(); float w = 0; for (String s : t) w = Math.max(w, Ui.width(Ui.first(s))); w = Math.min(w + 32, right - 6); float h = Math.max(18, 7 + t.size() * Ui.LINE), x = Math.max(2, (float) Math.floor(Math.min((ui.width() - w) / 2, right - 3 - w)));
        Theme.plate(ui, x, 4, w, h, Theme.SOFT); ui.icon(i.item(), x + 13, 4 + Math.min(h / 2, 12), 15, 1);
        for (int k = 0; k < t.size(); k++) ui.text(Font.cut(Ui.first(t.get(k)), w - 30), x + 25, 9 + k * Ui.LINE, k == 0 ? Theme.TEXT : Theme.QUIET);
        ui.layer();
    }
}
