package jaffa.server;

import jaffa.core.*;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

/** The worlds in the folder for saved games: which there are, room for new ones, and taking one away for good. */
public final class Worlds {
    /** @param mode how the player was there last, or null if nobody has been @param played milliseconds since 1970 @param fits false if its land is too old to go on with, or from a newer game, so that opening it would set it aside */
    public record World(String folder, Mode mode, long played, boolean fits) {}
    public static final int LONGEST = 24;
    /** Names that Windows keeps for itself. */
    private static final String TAKEN = "(?i)con|prn|aux|nul|com[0-9]|lpt[0-9]";
    private final Path dir;

    public Worlds(Path dir) { this.dir = dir; }
    public Path folder(String name) { return dir.resolve(name); }
    public static boolean named(String folder) { return folder.matches("[A-Za-z0-9_-]+"); }

    /** The one played last comes first. One that cannot be read is left out and left alone, and does not hide the others. */
    public List<World> list() throws IOException {
        List<World> out = new ArrayList<>(); if (!Files.isDirectory(dir)) return out;
        try (var all = Files.newDirectoryStream(dir, d -> named(d.getFileName().toString()) && Files.isRegularFile(d.resolve("level.properties")))) {
            for (Path d : all) try {
                Properties p = Storage.read(d.resolve("level.properties")); if (!p.containsKey("seed")) continue;
                Path player = d.resolve("players").resolve("player.properties"); long at = 0; Mode m = null;
                for (Path f : List.of(d.resolve("level.properties"), player, d.resolve("sky.properties"))) if (Files.exists(f)) at = Math.max(at, Files.getLastModifiedTime(f).toMillis());
                if (Files.exists(player)) { m = Mode.named(Storage.read(player).getProperty("mode")); if (m == null) m = Mode.CREATIVE; }
                out.add(new World(d.getFileName().toString(), m, at, Terrain.fits(Storage.version(p))));
            } catch (IOException e) { System.err.println("The world in " + d + " cannot be read: " + e.getMessage()); }
        }
        out.sort(Comparator.comparingLong(World::played).reversed().thenComparing(World::folder)); return out;
    }

    /** A folder for a new world of this name that nothing uses yet, whatever way the system looks at capitals. */
    public String free(String name) throws IOException {
        String s = name.trim().replaceAll("\\s+", "_").replaceAll("[^A-Za-z0-9_-]", ""); if (s.length() > LONGEST) s = s.substring(0, LONGEST); if (s.isEmpty()) s = "world"; if (s.matches(TAKEN)) s += "_";
        Set<String> used = new TreeSet<>(String.CASE_INSENSITIVE_ORDER); if (Files.isDirectory(dir)) try (var all = Files.newDirectoryStream(dir)) { for (Path d : all) used.add(d.getFileName().toString()); }
        String free = s; for (int n = 2; used.contains(free); n++) free = s + "-" + n; return free;
    }
    /** A number is taken as it is, other words give a number of their own, and nothing gives any. */
    public static long seed(String text) {
        String t = text.trim(); if (t.isEmpty()) return new Random().nextLong();
        try { return Long.parseLong(t); } catch (NumberFormatException e) { return t.hashCode(); }
    }

    /** Takes a world away for good. It leaves the list at once, so that half a world never stands there. */
    public void delete(String folder) throws IOException {
        if (!named(folder) || !Files.isRegularFile(dir.resolve(folder).resolve("level.properties"))) throw new NoSuchFileException(folder);
        Path gone = dir.resolve("." + folder + ".deleted-" + System.nanoTime()); Files.move(dir.resolve(folder), gone);
        // Links inside are taken away themselves, not what they lead to.
        Files.walkFileTree(gone, new SimpleFileVisitor<>() {
            @Override public FileVisitResult visitFile(Path f, BasicFileAttributes a) throws IOException { Files.delete(f); return FileVisitResult.CONTINUE; }
            @Override public FileVisitResult postVisitDirectory(Path d, IOException e) throws IOException { if (e != null) throw e; Files.delete(d); return FileVisitResult.CONTINUE; }
        });
    }
}
