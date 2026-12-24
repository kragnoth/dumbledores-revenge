package jaffa.core;

/** Numbers that the server enforces and the client must agree with. */
public final class Rules {
    public static final double REACH = 5, EYE = 1.62, PLAYER_WIDTH = .6, PLAYER_STEP = .55, PLAYER_HEIGHT = 1.8, GRAVITY = 26,
        /** Over a whole block with a little to spare, never onto a block and a half. */ JUMP_HEIGHT = 1.25, JUMP_SPEED = Math.sqrt(2 * GRAVITY * JUMP_HEIGHT), TOP_FALL = 55;
    public static final int TICKS_PER_SECOND = 20, FUSE_TICKS = 80;
    public static final float TNT_POWER = 4.2f;
    /** Share of a press or crafter cycle done per tick: about two and a half seconds at 32 a minute, quicker when faster. */
    public static float workRate(float speed) { return speed == 0 ? 0 : (1 + Math.min(1, Math.abs(speed) / 256) * 30) / 240; }
    /** Blocks per second on top of a belt. */
    public static double beltSpeed(float speed) { return Math.max(-6, Math.min(6, speed / 24)); }
    private Rules() {}
}
