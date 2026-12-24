package jaffa.core;

/** Everything a client may ask of the server. Plain values only, so any message can be sent over a network. */
public sealed interface ToServer {
    /** @param mode how they want to play from now on, or null for how it was; a new player starts in survival then */
    record Join(String name, int viewRadius, Mode mode) implements ToServer { public Join(String name, int viewRadius) { this(name, viewRadius, null); } }
    record Move(double x, double y, double z, float yaw, float pitch) implements ToServer {}
    /** The first of several blows on a block has landed. */
    record Dig(int x, int y, int z) implements ToServer {}
    /** The last blow has landed. Item is what is in the hand, 0 for nothing. */
    record Break(int x, int y, int z, int item) implements ToServer { public Break(int x, int y, int z) { this(x, y, z, 0); } }
    /** The last blow of a hammer has landed: the block and those around it, across the axis of the blow (0 x, 1 y, 2 z). See {@link Hammer}. */
    record Crush(int x, int y, int z, int axis, int item) implements ToServer {}
    /** Puts back what a hammer broke around this block moments ago, for what came out of it. */
    record Restore(int x, int y, int z, boolean bag) implements ToServer {}
    /** With bag set, the thing is taken from the player's bag; otherwise it is free, as this is a sandbox. Axis (0 x, 1 y, 2 z) only matters for machines. Shape is what the cell holds afterwards; it may add to a shape of the same block. */
    record Place(int x, int y, int z, byte block, byte axis, boolean bag, int shape) implements ToServer {
        public Place(int x, int y, int z, byte block, byte axis, boolean bag) { this(x, y, z, block, axis, bag, 0); }
        public Place(int x, int y, int z, byte block, byte axis) { this(x, y, z, block, axis, false); }
        public Place(int x, int y, int z, byte block) { this(x, y, z, block, (byte) 1); }
    }
    /** Changes a block's shape with a tool. Refused if the shape is no longer the one the player saw. */
    record Carve(int x, int y, int z, int before, int after, int tool, boolean bag) implements ToServer {}
    /** Right click on a machine, chest, furnace, door or bed, holding an item (0 for nothing). A bucket is used on the cell to empty or fill. */
    record Use(int x, int y, int z, int item, boolean bag) implements ToServer {}
    /** Right click with food in the hand, at nothing that it could be used on. */
    record Eat(int item, boolean bag) implements ToServer {}
    /** Makes a recipe from the bag by hand, or lays its ingredients out in empty crafters of the right shape nearby. */
    record Craft(int recipe, int times, boolean crafters) implements ToServer {}
    /** The player has looked at the tall place there for a second. */
    record Spot(int x, int z) implements ToServer {}
    /** Moves things between the bag and a chest or furnace. */
    record Stow(int x, int y, int z, int item, int count, boolean in) implements ToServer {}
    /** Sandbox: things for the bag from nowhere. */
    record Give(int item, int count) implements ToServer {}
    /** A line typed by the player; commands start with a slash. */
    record Say(String text) implements ToServer {}
    record Throw(int item, int count, boolean bag) implements ToServer {}
    /** Sandbox tour: go to the nearest place of this kind (a {@link Landmark.Kind} or {@link Biome} name). */
    record Visit(String place) implements ToServer {}
    /** What is in the hand now, 0 for nothing. Animals follow wheat. */
    record Hold(int item) implements ToServer {}
    /** Hits an animal. It is not harmed, but it runs. */
    record Strike(int id) implements ToServer {}
    /** Right click on an animal, holding an item. */
    record Tend(int id, int item, boolean bag) implements ToServer {}
    /** Puts a raft on the water of this cell. */
    record Launch(int x, int y, int z, float yaw, boolean bag) implements ToServer {}
    /** Gets on a raft; while riding, {@link Move} tells where the rider is, and so the raft. */
    record Board(int id) implements ToServer {}
    record Leave() implements ToServer {}
    /** Puts an empty raft back into the bag. */
    record TakeRaft(int id) implements ToServer {}
    /** Turns a spring pad to throw the next way. {@link Use} with a hammer makes it stronger. */
    record Turn(int x, int y, int z) implements ToServer {}
    /** Puts a peg into a hole of a peg drum, or takes it out. */
    record Peg(int x, int y, int z, byte step, byte note) implements ToServer {}
    /** Turns a peg drum by hand, a quarter against its shaft. */
    record Crank(int x, int y, int z) implements ToServer {}
    /** How the player's hotbars lie in survival and what they have come to know, as words of the client. The server only keeps them. */
    record Bars(String bars, String known) implements ToServer {}
    record Ignite(int x, int y, int z) implements ToServer {}
}
