package jaffa.core;

/** Climate and colours of a kind of land. The ordinal is saved with each chunk: only ever append. */
public enum Biome {
    //        heat  wet    flat hills rough lift  grass     leaves    water     sky high  horizon
    PLAINS(    0,  -.05,  1,   .35, 2.2,  0,    0x4A6A20, 0x38521B, 0x2C6A8C, 0x74A8F1, 0xC3D8EC),
    FOREST(  -.05,  .5,   1,   .75, 2.5,  0,    0x38591D, 0x2B4519, 0x2A5F70, 0x6C9FDB, 0xA9C6BC),
    SWAMP(    .3,   .85,  0,   0,   2.4, -3.2,  0x5C5A27, 0x3B451F, 0x47684F, 0x87998A, 0xB2B28C),
    DESERT(   .8,  -.6,   .8,  .4,  4.5,  1,    0x8A7A38, 0x66662A, 0x2F7F8A, 0x8DB8E0, 0xE8CFA0),
    SNOWY(   -.8,  -.05,  1,   .9,  2.5,  0,    0x56705C, 0x2A4A38, 0x3A6CB0, 0x5B8FE0, 0xDCE8F7),
    REDWOOD( -.55,  .75,  1,   .6,  3,    1,    0x5A5F2A, 0x2F4822, 0x2B5A66, 0x8AA6BE, 0xCCCBB8),
    JUNGLE(   .85,  .6,   1,   .9,  3,    1,    0x3E7C1A, 0x205A24, 0x1F7F76, 0x5AA6D6, 0xBFE2C6),
    // These two are placed by other rules, not by climate.
    OCEAN(    0,    0,    1,   0,   2,    0,    0x4F7024, 0x35591C, 0x1E7C9C, 0x5FACF2, 0xC4E6EE),
    MAGIC_FOREST(0, 0,    1,   .5,  2,    0,    0x2F7A5E, 0x2A5866, 0x4E5CB4, 0x7F8AE2, 0xD8BEE8);

    static final int BY_CLIMATE = 7;
    final double heat, wet, flat, hills, rough, lift;
    public final int grass, leaves, water, skyHigh, skyLow;

    Biome(double heat, double wet, double flat, double hills, double rough, double lift, int grass, int leaves, int water, int skyHigh, int skyLow) {
        this.heat = heat; this.wet = wet; this.flat = flat; this.hills = hills; this.rough = rough; this.lift = lift;
        this.grass = grass; this.leaves = leaves; this.water = water; this.skyHigh = skyHigh; this.skyLow = skyLow;
    }
    private static final Biome[] ALL = values();
    public static Biome of(int id) { return ALL[id]; }
}
