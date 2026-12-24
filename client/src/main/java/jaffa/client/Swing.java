package jaffa.client;

import jaffa.core.Items;

/** The stroke of the arm: wind-up, strike, a short stop where it lands, and the way back. Weight sits in the wind-up and the return; the strike is quick for all. */
final class Swing {
    /** Seconds of each part, then where the hand is at rest, wound up and on contact: x, y, z in view space, pitch, yaw, roll in degrees. */
    enum Kind {
        HAND(.04, .07, .03, .16, p(.46, -.44, -.80, 0, 0, 0), p(.50, -.46, -.66, 8, 0, 0), p(.20, -.27, -1.02, -14, 14, 0)),
        PICKAXE(.09, .06, .03, .12, p(.50, -.42, -.80, -14, -72, 0), p(.50, -.26, -.70, 34, -74, -4), p(.24, -.30, -.98, -84, -82, 8)),
        AXE(.10, .05, .04, .11, p(.50, -.42, -.80, -14, -70, 0), p(.60, -.22, -.72, 26, -60, -26), p(.16, -.32, -.98, -76, -84, 34)),
        SHOVEL(.06, .08, .03, .13, p(.50, -.42, -.80, -18, -70, 0), p(.52, -.40, -.62, -34, -74, -6), p(.26, -.30, -1.10, -72, -84, 6)),
        SWORD(.08, .08, .02, .22, p(.50, -.42, -.80, -16, -64, 0), p(.70, -.26, -.74, 4, -50, -42), p(-.06, -.36, -.92, -66, -78, 58)),
        HAMMER(.22, .08, .09, .41, p(.50, -.42, -.80, -10, -72, 0), p(.44, -.08, -.66, 58, -78, 0), p(.20, -.32, -1.02, -96, -86, 6)),
        HOE(.10, .07, .03, .15, p(.50, -.42, -.80, -14, -70, 0), p(.48, -.24, -.72, 38, -76, 0), p(.24, -.34, -1.04, -78, -84, 4)),
        CHISEL(.05, .05, .04, .08, p(.46, -.40, -.78, -40, -66, 0), p(.46, -.36, -.68, -30, -66, 0), p(.24, -.28, -.98, -62, -78, 0));
        final double wind, strike, stop, back; private final double[] rest, wound, hit;
        Kind(double wind, double strike, double stop, double back, double[] rest, double[] wound, double[] hit) { this.wind = wind; this.strike = strike; this.stop = stop; this.back = back; this.rest = rest; this.wound = wound; this.hit = hit; }
        private static double[] p(double... v) { return v; }
        double contact() { return wind + strike; }
        double total() { return contact() + stop + back; }
        static Kind of(int item) {
            if (item == Items.of(Items.Material.CHISEL)) return CHISEL;
            return switch (Items.tool(item)) { case PICKAXE -> PICKAXE; case AXE -> AXE; case SHOVEL -> SHOVEL; case SWORD -> SWORD; case HAMMER -> HAMMER; case HOE -> HOE; case NONE -> HAND; };
        }
        /** The hand at a point of the stroke, from -1 wound up over 0 at rest to 1 on contact. */
        double[] pose(double k) { double[] to = k < 0 ? wound : hit, out = new double[6]; for (int i = 0; i < 6; i++) out[i] = rest[i] + (to[i] - rest[i]) * Math.abs(k); return out; }
    }

    private Kind kind = Kind.HAND; private double t = -1, rate = 1, rest; private boolean queued, blow, digs;

    /** A click. It is remembered during a stroke, and cuts the last third of the return short in the open air; digging keeps its beat, or fast clicking would dig faster. */
    void press() { queued = true; }
    /** Starts a stroke that only shows, such as a tap with the chisel. */
    void tap(Kind k) { if (t < 0 || t > kind.contact()) { start(k, 0); blow = false; } }
    /** Forgets a click, and lets the stroke that is under way hit nothing. */
    void calm() { queued = false; blow = false; }
    /** No new stroke for a while. */
    void rest(double seconds) { rest = seconds; }
    private void start(Kind k, double seconds) { kind = k; t = 0; rate = seconds > 0 ? k.total() / seconds : 1; queued = false; blow = true; digs = seconds > 0; }

    /**
     * @param held whether the button is down  @param seconds for a whole stroke at a block, or 0 for the natural time in the open air
     * @return true at the moment of contact
     */
    boolean update(double dt, boolean held, Kind now, double seconds) {
        rest = Math.max(0, rest - dt);
        boolean wants = (held || queued) && rest == 0;
        if (t < 0) { if (wants) start(now, seconds); return false; }
        double before = t; t += dt * rate; boolean contact = blow && before < kind.contact() && t >= kind.contact();
        if (t >= kind.total() || queued && !digs && rest == 0 && t > kind.total() - kind.back / 3) {
            // Goes on without a jump, and keeps the beat when frames are uneven.
            double over = Math.max(0, t - kind.total()) / rate; if (wants) { start(now, seconds); t = Math.min(over * rate, kind.contact() * .5); } else t = -1;
        }
        return contact;
    }
    boolean moving() { return t >= 0; }
    /** Between wound up and contact, when a blur follows the tool. */
    boolean striking() { return t >= kind.wind && t < kind.contact() + .02; }
    Kind kind() { return kind; }
    /** Where in the stroke: down to -1 while winding up, 1 on contact, 0 at rest. */
    double k() { return k(t); }
    /** The same a moment ago, never before the strike began. */
    double earlier(double seconds) { return k(Math.max(kind.wind, t - seconds)); }
    private double k(double at) {
        if (at < 0) return 0;
        if (at < kind.wind) return -ease(at / kind.wind);
        if (at < kind.contact()) return -1 + 2 * Math.pow((at - kind.wind) / kind.strike, 1.6);
        if (at < kind.contact() + kind.stop) return 1;
        return 1 - ease(Math.min(1, (at - kind.contact() - kind.stop) / kind.back));
    }
    private static double ease(double v) { return v * v * (3 - 2 * v); }
}
