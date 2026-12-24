package jaffa.server;

import jaffa.core.*;

/** Some items lying in the world. */
final class Drop {
    static final int LIFE = 5 * 60 * Rules.TICKS_PER_SECOND;
    final int id, item; int count;
    final Body body = new Body(.3, .3);
    /** Ticks until someone may pick it up, ticks lived, ticks on something hot, and grinding done so far. */
    int wait = 8, age, heat; float ground; jaffa.core.Springs.Flight flight;
    Drop(int id, int item, int count) { this.id = id; this.item = item; this.count = count; }
}
