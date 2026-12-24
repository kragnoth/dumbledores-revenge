package jaffa.client;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** What a player chose about the interface, kept in config/interface.properties. Any screen may change it; {@link #save} writes it down. */
final class Settings {
    /** Smaller letters; help for those who are stuck and word of new recipes; new things go into free places of the bar. */
    boolean small, tips = true, fill = true;
    /** What the player has done on their own or been told once. */
    final Set<String> learned = new TreeSet<>();
    private final Path file;

    /** @param file null to keep nothing, for tests and pictures */
    Settings(Path file) {
        this.file = file; if (file == null || !Files.exists(file)) return; Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file)) { p.load(r); } catch (IOException | IllegalArgumentException e) { System.err.println("Could not read " + file + ": " + e.getMessage()); return; }
        small = Boolean.parseBoolean(p.getProperty("small", "false")); tips = Boolean.parseBoolean(p.getProperty("tips", "true")); fill = Boolean.parseBoolean(p.getProperty("fill", "true")); for (String s : p.getProperty("learned", "").split(" ")) if (!s.isEmpty()) learned.add(s);
    }
    void learn(String what) { if (learned.add(what)) save(); }
    void save() {
        if (file == null) return; Properties p = new Properties(); p.setProperty("small", "" + small); p.setProperty("tips", "" + tips); p.setProperty("fill", "" + fill); p.setProperty("learned", String.join(" ", learned));
        try { Files.createDirectories(file.getParent()); try (Writer w = Files.newBufferedWriter(file)) { p.store(w, null); } } catch (IOException e) { System.err.println("Could not write " + file + ": " + e.getMessage()); }
    }
}
