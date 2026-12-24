package jaffa.core;

import java.util.*;

/**
 * The time of day and the weather. The server's copy decides; a client keeps one too, which runs on by itself between messages.
 * Rain is a wide strip that walks over the land in a straight line, so it is seen coming, passes and is seen leaving.
 */
public final class Sky {
    /** Ticks in an hour and in a day of twenty minutes. Midnight is 0. */
    public static final int HOUR = 1000, DAY = 24 * HOUR;
    /** Blocks a second that a storm walks, and from how far off it shows. */
    public static final double SPEED = 8, SEEN = 700;
    private static final int MINUTE = 60 * Rules.TICKS_PER_SECOND, TELL = 5 * Rules.TICKS_PER_SECOND;
    /** Brightness of the open sky at night: enough to build by. */
    public static final double NIGHT = .55;

    /** @param dx and dz: where it goes, length 1. @param lead how far its front edge has come along that way. @param length from front to back edge */
    public record Storm(double dx, double dz, double lead, double length) {
        Storm at(double newLead) { return new Storm(dx, dz, newLead, length); }
        /** Blocks behind the front edge; negative where it has yet to arrive. */
        public double behind(double x, double z) { return lead - x * dx - z * dz; }
        public boolean over(double x, double z) { double b = behind(x, z); return b > 0 && b < length; }
    }
    public enum Falls { RAIN, SNOW, WIND }

    public double time = 8 * HOUR;
    public boolean clockRuns = true, weather = true;
    /** Null while no rain is about. */
    public Storm storm;
    private double calm = 6 * MINUTE;
    private int untilTold;

    // ---- the server's side ----

    /** One tick further. Returns whether the players should hear of it now. */
    public boolean tick(Random r, List<double[]> players) {
        if (clockRuns) time = (time + 1) % DAY;
        boolean news = false;
        if (storm != null) {
            storm = storm.at(storm.lead + SPEED / Rules.TICKS_PER_SECOND);
            // It is over once it has passed out of everyone's sight, or never will be seen.
            if (!players.isEmpty() && players.stream().noneMatch(p -> { double b = storm.behind(p[0], p[1]); return b > -3 * SEEN && b < storm.length + SEEN; })) { storm = null; calm = (8 + r.nextInt(14)) * MINUTE; news = true; }
        } else if (weather && !players.isEmpty() && --calm <= 0) { double[] p = players.get(r.nextInt(players.size())); storm = brew(r, p[0], p[1], SEEN); news = true; }
        if (news || --untilTold <= 0) { untilTold = TELL; return true; }
        return false;
    }
    /** Whether one can sleep now. */
    public boolean dark() { return sun(time) < -.06; }
    /** Puts the clock to sunrise, unless it stands still. Nothing else moves on: the storm and all that counts ticks stay where they are. */
    public boolean dawn() { if (!clockRuns) return false; time = 6 * HOUR; untilTold = 0; return true; }
    private static Storm brew(Random r, double x, double z, double distance) {
        double a = r.nextDouble() * 2 * Math.PI, dx = Math.cos(a), dz = Math.sin(a);
        return new Storm(dx, dz, x * dx + z * dz - distance, SPEED * 60 * (3 + r.nextInt(4)));
    }
    public ToClient.Sky message() { return storm == null ? new ToClient.Sky(time, clockRuns, 0, 0, 0, 0) : new ToClient.Sky(time, clockRuns, storm.dx, storm.dz, storm.lead, storm.length); }

    /** Runs /time or /weather for someone standing there. Returns the answer; throws like a missing word if it makes no sense. */
    public String command(String[] w, Random r, double x, double z) {
        String what = w.length > 1 ? w[1].toLowerCase(Locale.ROOT) : ""; untilTold = 0;
        if (w[0].equalsIgnoreCase("/time")) switch (what) {
            case "" -> { }
            case "set" -> time = parse(w[2]);
            case "stop" -> clockRuns = false;
            case "run" -> clockRuns = true;
            default -> throw new NumberFormatException(what);
        } else switch (what) {
            case "" -> { }
            case "clear" -> { storm = null; calm = Math.max(calm, 10 * MINUTE); }
            case "rain" -> storm = brew(r, x, z, w.length > 2 && w[2].equalsIgnoreCase("now") ? -200 : 240);
            case "off" -> { weather = false; storm = null; }
            case "on" -> weather = true;
            default -> throw new NumberFormatException(what);
        }
        if (w[0].equalsIgnoreCase("/time")) return "It is " + clock(time) + (clockRuns ? "." : ", and the clock stands still.");
        double b = storm == null ? 0 : storm.behind(x, z);
        return storm == null ? weather ? "The sky is clear." : "The sky is clear and stays so." : b < 0 ? "Rain is coming, " + Math.round(-b) + " blocks off." : b < storm.length ? "Rain is overhead." : "The rain has passed.";
    }
    /** An hour such as 7 or 18:30, or a name. */
    static double parse(String s) {
        switch (s.toLowerCase(Locale.ROOT)) { case "dawn": return 6 * HOUR; case "day": return 9 * HOUR; case "noon": return 12 * HOUR; case "dusk": return 18 * HOUR; case "night": return 22 * HOUR; case "midnight": return 0; default: }
        String[] p = s.split(":", 2); int h = Integer.parseInt(p[0]), m = p.length > 1 ? Integer.parseInt(p[1]) : 0;
        if (h < 0 || h > 24 || m < 0 || m > 59) throw new NumberFormatException(s);
        return (h * HOUR + m * HOUR / 60.0) % DAY;
    }
    public static String clock(double time) { int m = (int) (time * 60 / HOUR + 1e-6); return String.format(Locale.ROOT, "%d:%02d", m / 60 % 24, m % 60); }

    public Properties save() {
        Properties p = new Properties(); p.setProperty("time", "" + time); p.setProperty("clock", "" + clockRuns); p.setProperty("weather", "" + weather); p.setProperty("calm", "" + calm);
        if (storm != null) p.setProperty("storm", storm.dx + " " + storm.dz + " " + storm.lead + " " + storm.length);
        return p;
    }
    public void load(Properties p) {
        time = Double.parseDouble(p.getProperty("time", "" + time)); clockRuns = Boolean.parseBoolean(p.getProperty("clock", "true")); weather = Boolean.parseBoolean(p.getProperty("weather", "true"));
        calm = Double.parseDouble(p.getProperty("calm", "" + calm)); storm = null;
        if (p.containsKey("storm")) { double[] v = Arrays.stream(p.getProperty("storm").split(" ")).mapToDouble(Double::parseDouble).toArray(); storm = new Storm(v[0], v[1], v[2], v[3]); }
    }

    // ---- the client's side ----

    private double timeLag, leadLag; private boolean heard, raining;
    /** How much of the storm shows, 0 to 1; it fades when the rain is called off. */
    public double strength;

    /** Takes over what the server says. Small differences are made up for bit by bit, so that nothing jumps. */
    public void hear(ToClient.Sky m) {
        double d = m.time() - time; d -= Math.rint(d / DAY) * DAY;
        if (!heard || Math.abs(d) > HOUR / 5.0) { time = m.time(); timeLag = 0; } else timeLag = d;
        clockRuns = m.runs(); raining = m.length() > 0;
        if (raining) {
            boolean same = storm != null && storm.dx == m.dx() && storm.dz == m.dz() && storm.length == m.length() && Math.abs(m.lead() - storm.lead) < 40;
            leadLag = same ? m.lead() - storm.lead : 0; if (!same) storm = new Storm(m.dx(), m.dz(), m.lead(), m.length());
        }
        heard = true;
    }
    /** Runs on by itself for some seconds. */
    public void run(double dt) {
        double k = 1 - Math.exp(-dt), t = timeLag * k; timeLag -= t; time = ((time + (clockRuns ? dt * Rules.TICKS_PER_SECOND : 0) + t) % DAY + DAY) % DAY;
        strength = Math.max(0, Math.min(1, strength + (raining ? dt : -dt) / 3));
        if (storm == null) return;
        if (!raining && strength == 0) { storm = null; return; }
        double l = leadLag * k; leadLag -= l; storm = storm.at(storm.lead + SPEED * dt + l);
    }

    // ---- what it means for the land ----

    /** Height of the sun: 1 at noon, 0 when it rises at six and sets at eighteen, -1 at midnight. */
    public static double sun(double time) { return -Math.cos(time / DAY * 2 * Math.PI); }
    /** Shares of day, twilight and night, which add up to 1. */
    public static double[] shares(double time) {
        double s = sun(time), day = Terrain.smooth((s - .1) / .3), night = Terrain.smooth((-.06 - s) / .24); return new double[]{day, 1 - day - night, night};
    }
    /** Brightness of the open sky, from {@link #NIGHT} to 1. */
    public static double light(double time) { double[] s = shares(time); return s[0] + s[1] * .75 + s[2] * NIGHT; }
    /** How far the clouds have closed over a spot, 0 to 1. They come a little before the rain. */
    public double clouds(double x, double z) { return storm == null ? 0 : strength * edge(storm.behind(x, z) + 80, 110) * edge(storm.length + 60 - storm.behind(x, z), 110); }
    /** How hard it rains there, 0 to 1. */
    public double rain(double x, double z) { return storm == null ? 0 : strength * edge(storm.behind(x, z), 40) * edge(storm.length - storm.behind(x, z), 40); }
    private static double edge(double v, double width) { return Terrain.smooth(v / width); }

    public static Falls falls(Biome b) { return b == Biome.SNOWY ? Falls.SNOW : b == Biome.DESERT ? Falls.WIND : Falls.RAIN; }
    /** Height at which something falling from the sky stops in this column: the top of the highest block or water. Everything above it has full sky light. */
    public static int floor(World w, int x, int z) {
        Chunk c = w.chunkAt(x, z); if (c == null) return Chunk.HEIGHT;
        for (int y = Chunk.HEIGHT - 1; y >= 0; y--) { Block b = c.get(x & 15, y, z & 15); if (b.solid() || b.liquid()) return y + 1; }
        return 0;
    }
}
