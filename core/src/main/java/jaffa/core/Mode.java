package jaffa.core;

import java.util.Locale;

/** How a player takes part. Each has their own; the server decides and keeps it. */
public enum Mode {
    /** Builds for free if they like, digs at once and flies. */
    CREATIVE("Creative: you fly, dig at once and may build for free."),
    /** Only what is in the bag, digging takes its time, and feet stay on the ground. */
    SURVIVAL("Survival: you build from your bag, digging takes its time, and you cannot fly."),
    /** Goes anywhere, even through walls, and touches nothing. */
    SPECTATOR("Spectator: you fly through everything and touch nothing.");

    public final String says;
    Mode(String says) { this.says = says; }
    public boolean flies() { return this != SURVIVAL; }
    /** Whether they can change, take, hit or bump into anything. */
    public boolean touches() { return this != SPECTATOR; }
    /** The mode with this name, or null. */
    public static Mode named(String s) { for (Mode m : values()) if (m.name().equals(s == null ? "" : s.toUpperCase(Locale.ROOT))) return m; return null; }
}
