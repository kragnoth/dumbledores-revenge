package jaffa.client;

import jaffa.core.*;
import java.util.*;

/** What the sky sounds like where the player stands: rain, wind, distant thunder, birds and crickets. Knows no sound device, like {@link Cues}. */
final class WeatherSounds {
    /** Blocks that thunder travels in a second, and from how far it is heard. */
    static final double SOUND = 340, THUNDER = 700;
    /** A roof further up than this is not heard as one, and this deep under it nothing of the weather is left. */
    private static final double ROOF = 6, DEEP = 18;
    private static final double EASE = .6;
    private static final int NEAR = 8;

    /**
     * How the ears are covered. @param open 1 under the open sky, less the further it is to the next open column, 0 where none is near
     * @param cover blocks from the ears up to the top of the land, 0 outside @param water share of the ground nearby that is water
     */
    record Place(double open, double cover, double water, Biome land) {
        boolean outside() { return cover <= 0; }
        /** What comes through the roof: 1 just under it, 0 deep below. */
        double through() { return outside() ? 1 : Math.max(0, 1 - Math.max(0, cover - 3) / (DEEP - 3)); }
    }
    static Place place(World w, double x, double eye, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z); Chunk c = w.chunkAt(bx, bz); if (c == null) return new Place(1, 0, 0, Biome.PLAINS);
        double cover = Math.max(0, Sky.floor(w, bx, bz) - eye), open = cover <= 0 ? 1 : 0; int water = 0, seen = 0;
        for (int dz = -NEAR; dz <= NEAR; dz += 2) for (int dx = -NEAR; dx <= NEAR; dx += 2) {
            if (w.chunkAt(bx + dx, bz + dz) == null) continue; int top = Sky.floor(w, bx + dx, bz + dz); seen++;
            if (w.get(bx + dx, top - 1, bz + dz).fluid() == Block.WATER) water++;
            // An opening counts only at about the height of the ears: a hill beside a cellar is no window.
            if (top <= eye) open = Math.max(open, 1 - Math.hypot(dx, dz) / (NEAR + 3));
        }
        return new Place(open, cover, seen == 0 ? 0 : (double) water / seen, Biome.of(c.biomes[(bz & 15) << 4 | bx & 15]));
    }

    /** How loud each of the steady sounds is, 0 to 1. */
    static Map<String, Double> mix(Place p, double rain, double clouds, double[] shares) {
        Map<String, Double> m = new LinkedHashMap<>(); Sky.Falls f = Sky.falls(p.land); double wet = f == Sky.Falls.RAIN ? rain : 0, in = p.open * (p.outside() ? 1 : .55), dull = p.outside() ? 0 : p.through();
        m.put("rain", wet * in * (1 - .4 * p.water)); m.put("rain_water", wet * in * p.water); m.put("rain_inside", wet * dull * .5);
        m.put("rain_roof", p.outside() || p.cover > ROOF ? 0 : wet * (1 - p.cover / (ROOF + 1)) * .8);
        double before = f == Sky.Falls.RAIN ? clouds * (1 - rain) * .7 : 0, snow = f == Sky.Falls.SNOW ? rain * .35 : 0; m.put("wind", (before + snow) * Math.max(in, dull * .4)); m.put("sand_wind", f == Sky.Falls.WIND ? rain * Math.max(in, dull * .35) : 0);
        boolean dry = p.land == Biome.SNOWY || p.land == Biome.DESERT || p.land == Biome.OCEAN; m.put("crickets", dry ? 0 : shares[2] * (1 - Math.min(1, rain * 2)) * Math.max(in, dull * .3) * .6);
        return m;
    }

    private record Clap(double at, String name, double dx, double dz, double loud) {}
    private final Cues.Output out; private final Random random; private final Map<String, Double> now = new LinkedHashMap<>(); private final List<Clap> coming = new ArrayList<>();
    private Place place; private double look, clock, nextClap = 6, nextBird = 2;
    WeatherSounds(Cues.Output out) { this(out, new Random()); }
    WeatherSounds(Cues.Output out, Random random) { this.out = out; this.random = random; }

    /** Once a frame. */
    void update(World w, Sky sky, Player p, double dt) {
        clock += dt; double x = p.body.x, y = p.eyeY(), z = p.body.z; if ((look -= dt) <= 0 || place == null) { look = .25; place = place(w, x, y, z); }
        double rain = sky.rain(x, z); double[] shares = Sky.shares(sky.time);
        // Doors and overhangs change what is heard at once; the ear follows within a second.
        double k = 1 - Math.exp(-dt / EASE); mix(place, rain, sky.clouds(x, z), shares).forEach((n, to) -> now.merge(n, to * k, (was, add) -> was + (to - was) * k));
        now.forEach((n, loud) -> { if (loud > .004) out.loop(n, x, y, z, loud, 1); });
        thunder(sky, p, dt); birds(sky, p, rain, shares, dt);
    }

    /** A bolt that came down at this place: its thunder comes later the further away it is, softer and without the crack. For lightning, once there is any; until then storms only rumble. */
    void bolt(Player p, double x, double z) {
        double dx = x - p.body.x, dz = z - p.body.z, d = Math.max(1, Math.hypot(dx, dz)); if (d > THUNDER) return;
        coming.add(new Clap(clock + d / SOUND, d < 120 ? "thunder_near" : random.nextBoolean() ? "thunder_far1" : "thunder_far2", dx / d, dz / d, Math.pow(1 - d / THUNDER, 1.5)));
    }
    private void thunder(Sky sky, Player p, double dt) {
        Sky.Storm s = sky.storm;
        if (s != null && sky.strength > .5 && (nextClap -= dt) <= 0) {
            nextClap = 9 + random.nextDouble() * 22; double behind = s.behind(p.body.x, p.body.z), away = Math.max(0, Math.max(-behind, behind - s.length()));
            // Somewhere in the strip of rain, seen from here: ahead or behind along its way, and off to a side.
            if (away < 400) { double along = (behind < s.length() / 2 ? -1 : 1) * (away + 30 + random.nextDouble() * 160) * (away == 0 && random.nextBoolean() ? -1 : 1), side = (random.nextDouble() - .5) * 400; bolt(p, p.body.x + s.dx() * along + s.dz() * side, p.body.z + s.dz() * along - s.dx() * side); }
        }
        for (Iterator<Clap> it = coming.iterator(); it.hasNext(); ) { Clap c = it.next(); if (c.at > clock) continue; it.remove(); double loud = c.loud * (.25 + .75 * Math.max(place.open, place.through() * .6)); out.play(c.name, p.body.x + c.dx * 9, p.eyeY() + 3, p.body.z + c.dz * 9, loud); }
    }
    private void birds(Sky sky, Player p, double rain, double[] shares, double dt) {
        boolean dawn = sky.time < Sky.DAY / 2.0; double lively = rain > .05 || place.land == Biome.DESERT || place.land == Biome.OCEAN || place.land == Biome.SNOWY ? 0 : dawn ? shares[1] : shares[0] * .08;
        if ((nextBird -= dt * lively) > 0) return; nextBird = .5 + random.nextDouble() * 2.4; if (place.open < .3) return;
        double a = random.nextDouble() * 2 * Math.PI, d = 8 + random.nextDouble() * 12; out.play("bird_" + (1 + random.nextInt(3)), p.body.x + Math.cos(a) * d, p.eyeY() + 2 + random.nextDouble() * 5, p.body.z + Math.sin(a) * d, .7 * place.open);
    }
}
