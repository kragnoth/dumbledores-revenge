package jaffa.client;

/** Who a press belongs to: the nearer of the animal and the raft pointed at, never both. Null for what does not get it. */
record Aim(Herd.Hit animal, Rafting.Craft raft) {
    /** @param block how far the block pointed at is, or the reach */
    static Aim at(Herd herd, Rafting rafts, Player p, double block) {
        Herd.Hit a = herd.pointed(p); Rafting.Craft c = rafts.pointed(p, a == null ? block : Math.min(block, a.distance())); return new Aim(c == null ? a : null, c);
    }
}
