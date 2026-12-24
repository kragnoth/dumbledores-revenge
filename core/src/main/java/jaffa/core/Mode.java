package jaffa.core;

import java.util.Locale;

/** How a player takes part. Each has their own; the server decides and keeps it. */
public enum Mode {
    /** Builds for free if they like, digs at once and flies. */
    CREATIVE("Creative: blocks break at once and cost nothing. /survival for real digging."),
    /** Only what is in the bag, digging takes its time, and feet stay on the ground. */
    SURVIVAL("Survival: digging takes its time, you build from your bag and cannot fly. /creative for free building."),
    /** Goes anywhere, even through walls, and touches nothing. */
    SPECTATOR("Spectator: you fly through everything and touch nothing. /survival or /creative to come back.");

    public final String says;
    Mode(String says) { this.says = says; }
    public boolean flies() { return this != SURVIVAL; }
    /** Whether they may build without paying for it. */
    public boolean free() { return this == CREATIVE; }
    /** Whether they can change, take, hit or bump into anything. */
    public boolean touches() { return this != SPECTATOR; }
    /** The mode with this name, or null. */
    public static Mode named(String s) { for (Mode m : values()) if (m.name().equals(s == null ? "" : s.toUpperCase(Locale.ROOT))) return m; return null; }
}
