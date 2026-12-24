package jaffa.core;

/** Everything the server tells a client. Plain values only, so any message can be sent over a network. */
public sealed interface ToClient {
    record Welcome(int playerId, double x, double y, double z, float yaw, float pitch) implements ToClient {}
    record ChunkData(int cx, int cz, byte[] blocks, byte[] biomes, int[] shapes) implements ToClient {}
    /** The server moved the player, for example on a tour. */
    record Teleport(String place, double x, double y, double z, float yaw, float pitch) implements ToClient {}
    /** The player's own mode, on joining and whenever it changes. */
    record Mode(jaffa.core.Mode mode) implements ToClient {}
    /** What the player had last, null when that is over, and for how many ticks it still helps. @param bite whether they have eaten something just now */
    record Fed(Meal meal, int ticks, boolean bite) implements ToClient {}
    record ChunkGone(int cx, int cz) implements ToClient {}
    record BlockSet(int x, int y, int z, byte block, int shape) implements ToClient {}
    /** A machine's axis and speed, sent after its block and whenever the speed changes. */
    record Machine(int x, int y, int z, byte axis, float speed, int item) implements ToClient {}
    /** A press or crafter starts a cycle. */
    record Work(int x, int y, int z) implements ToClient {}
    /** The time and the storm, sent now and then; see {@link jaffa.core.Sky}. Length 0 means no storm. */
    record Sky(double time, boolean runs, double dx, double dz, double lead, double length) implements ToClient {}
    /** A falling star: first when it shows, again when it hits. From is the way it comes from in radians, age the seconds since it showed. */
    record Star(int id, int x, int y, int z, double from, double age, boolean landed) implements ToClient {}
    /** Items lying about. Repeated at least once a second while they exist. */
    record Drop(int id, int item, int count, double x, double y, double z) implements ToClient {}
    record DropGone(int id) implements ToClient {}
    /** What is in a chest. Open is set when the player just asked to look inside. */
    record Chest(int x, int y, int z, int[] items, int[] counts, boolean open) implements ToClient {}
    /** The pegs of a peg drum, see {@link Tune}. */
    record Drum(int x, int y, int z, byte[] pegs, byte turn) implements ToClient {}
    /** What is in a furnace: what goes in, fuel, what came out. Fire is what is left of the last fuel and done how far the next thing is, 0 to 1. */
    record Furnace(int x, int y, int z, int[] items, int[] counts, float fire, float done, boolean open) implements ToClient {}
    /** The player lies in a bed now, or got up. */
    record Rest(boolean lies) implements ToClient {}
    /** Tall places that may stand on the horizon, seven numbers each: kind, x, z, ground, size, and the hill before it; see {@link Skyline.Tall}. */
    record Horizon(int[] places) implements ToClient {}
    /** The travel book: kinds of places, the side each was first seen from or -1, and whether the player has been there. */
    record Book(int[] kinds, int[] from, boolean[] been) implements ToClient {}
    /** A line of text for the player. */
    record Note(String text) implements ToClient {}
    /** Everything in this player's bag. */
    /** What {@link ToServer.Bars} told last. Both are empty for a new player; for one from before this was kept, nothing is sent. */
    record Bars(String bars, String known) implements ToClient {}
    record Bag(int[] items, int[] counts) implements ToClient {}
    /** One graded piece, sent before the first message that has its number, and what is told about it. */
    record Gear(jaffa.core.loot.Gear.Piece piece, String[] story) implements ToClient {}
    /** A loose block on its way down, sent every tick. */
    record Falling(int id, byte block, int shape, double x, double y, double z) implements ToClient {}
    /** It landed, at this speed, or broke up. */
    record Landed(int id, double speed) implements ToClient {}
    /**
     * Part of a tree comes down; its blocks are already gone from the world. Cells are x, y, z from the hinge, block and shape, five numbers each.
     * It turns towards yaw until it reaches stop degrees, or with stop 0 drops by that many blocks.
     */
    record Fell(double x, double y, double z, int[] cells, double yaw, double stop, double drop, double seconds) implements ToClient {
        /** How far it has come after some seconds, 0 to 1: slow at first, then faster and faster. */
        public double progress(double t) { double k = Math.max(0, Math.min(1, t / seconds)); return stop > 0 ? Math.pow(k, 2.5) : k * k; }
    }
    /** A lit TNT block, sent every tick while it exists. */
    record Tnt(int id, double x, double y, double z, int fuse) implements ToClient {}
    /** An animal comes into view. Kind, pose and look as in {@link jaffa.core.creature.Animal}; yaw in degrees as a player's. */
    record Animal(int id, byte kind, byte look, byte pose, double x, double y, double z, float yaw) implements ToClient {}
    /** It moved or turned. */
    record AnimalMove(int id, double x, double y, double z, float yaw) implements ToClient {}
    record AnimalPose(int id, byte pose, byte look) implements ToClient {}
    /** It went out of view. */
    record AnimalGone(int id) implements ToClient {}
    /** A raft comes into view: the middle of its underside, yaw in degrees as a player's, and the player on it or 0. */
    record Raft(int id, double x, double y, double z, float yaw, int rider) implements ToClient {}
    record RaftMove(int id, double x, double y, double z, float yaw) implements ToClient {}
    /** Somebody got on, or off (0). For the rider this is the sign to start. */
    record RaftRider(int id, int rider) implements ToClient {}
    record RaftGone(int id) implements ToClient {}
    record Explosion(int tntId, double x, double y, double z, float power) implements ToClient {}
}
