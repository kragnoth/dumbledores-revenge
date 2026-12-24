package jaffa.client;

import static org.lwjgl.opengl.GL33C.*;
import jaffa.core.*;
import java.awt.image.BufferedImage;
import java.util.*;
import org.joml.*;
import org.joml.Math;

/** Draws the world into a small picture, then blows it up to the window. The small picture is most of the retro look. */
final class Renderer implements Ui {
    private final float[] high = rgb(Biome.PLAINS.skyHigh), low = rgb(Biome.PLAINS.skyLow), deep = rgb(0x1E4C7A); private boolean airSet;
    private static final int MAX_QUADS = 1 << 18;

    private record Drawable(int vao, int vbo, int quads) {
        void draw() { if (quads > 0) { glBindVertexArray(vao); glDrawElements(GL_TRIANGLES, quads * 6, GL_UNSIGNED_INT, 0); } }
        void free() { glDeleteVertexArrays(vao); glDeleteBuffers(vbo); }
    }
    private record ChunkMesh(Drawable solid, Drawable water, byte[] light) { void free() { solid.free(); water.free(); } }
    private static final class Bit { Block block; final Body body = new Body(.12, .12); double life; float size; }

    private final Shader worldShader = new Shader("world.vert", "world.frag"), post = new Shader("screen.vert", "post.frag"), flat = new Shader("flat.vert", "flat.frag"), image = new Shader("image.vert", "image.frag");
    private final Heaven heaven = new Heaven();
    private final int textures = Textures.load(), quadIndices = glGenBuffers(), emptyVao = glGenVertexArrays(), flatVao = glGenVertexArrays(), flatVbo = glGenBuffers();
    private final Map<Long, ChunkMesh> chunks = new HashMap<>();
    private final Map<Block, Drawable> cubes = new EnumMap<>(Block.class);
    private final Map<Models.Part, Drawable> models = new EnumMap<>(Models.Part.class);
    private final Map<Integer, Drawable> shaped = new HashMap<>();
    /** Outlines to draw this frame, in cells. */
    record Mark(int x, int y, int z, int shape, int argb) {}
    final List<Mark> marks = new ArrayList<>();
    /** Small floating dots to draw this frame: x, y, z, size. */
    final List<double[]> dots = new ArrayList<>();
    private final Drawable[] tongues = new Drawable[Tune.NOTES];
    private final List<Drawable> materials = new ArrayList<>(), starCards = new ArrayList<>();
    private final CreatureView creatures = new CreatureView();
    private double clock;
    /** Seconds the machines have been turning. */
    double clock() { return clock; }
    private final Map<String, Drawable> tunes = new HashMap<>();
    private final List<Bit> bits = new ArrayList<>();
    private final java.util.Random random = new java.util.Random();
    private int fbo, colour, depth, w, h;
    private float[] flatData = new float[7 * 4096]; private int flatN;
    double shake;
    /** How the player looks, and from where the picture is taken. */
    Avatar avatar = Avatar.PLAIN; Camera camera = Camera.EYES;
    /** Limbs by look; those not seen for longest are let go. */
    private final LinkedHashMap<Avatar, Drawable[]> figures = new LinkedHashMap<>(16, .75f, true);
    private int white; private double round, turned = Double.NaN, oldX, oldZ; private float[] aim = {0, 0};
    /** What the player's hand does; the hand is not drawn without it. */
    Swing swing; int inHand; double poke = 9;
    /** The block being dug and how far it is cracked. */
    int crackX, crackY, crackZ, cracks;
    private int shown; private double equip, slowYaw, slowPitch, open = 1, warm; private boolean handSet;
    private final Map<Integer, Drawable> held = new HashMap<>(), cracked = new HashMap<>();
    int drawn;

    Renderer() {
        int[] idx = new int[MAX_QUADS * 6];
        for (int q = 0, i = 0; q < MAX_QUADS; q++) for (int k : new int[]{0, 1, 2, 2, 3, 0}) idx[i++] = q * 4 + k;
        glBindVertexArray(emptyVao);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, quadIndices); glBufferData(GL_ELEMENT_ARRAY_BUFFER, idx, GL_STATIC_DRAW);
        glBindVertexArray(flatVao); glBindBuffer(GL_ARRAY_BUFFER, flatVbo);
        glEnableVertexAttribArray(0); glVertexAttribPointer(0, 3, GL_FLOAT, false, 28, 0);
        glEnableVertexAttribArray(1); glVertexAttribPointer(1, 4, GL_FLOAT, false, 28, 12);
        for (Block b : Block.values()) if (b != Block.AIR) cubes.put(b, upload(b.machine() ? Models.icon(b) : b.shape == Block.Shape.FITTING ? Models.card(Textures.layer(b, 1)) : Mesher.cube(b)));
        for (Models.Part p : Models.Part.values()) models.put(p, upload(Models.build(p)));
        for (int n = 0; n < tongues.length; n++) tongues[n] = upload(Models.tongueOf(n));
        for (int layer : Textures.MATERIALS) materials.add(upload(Models.card(layer)));
        for (int layer : Textures.STARS) starCards.add(upload(Models.card(layer)));
        glEnable(GL_CULL_FACE); glDepthFunc(GL_LEQUAL); // the grass fringe is drawn exactly on top of its block
    }

    private Drawable upload(float[] v) {
        int vao = glGenVertexArrays(), vbo = glGenBuffers(), quads = v.length / Mesher.FLOATS / 4, stride = Mesher.FLOATS * 4;
        if (quads > MAX_QUADS) throw new IllegalStateException("chunk too complex: " + quads);
        glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, vbo); glBufferData(GL_ARRAY_BUFFER, v, GL_STATIC_DRAW);
        glEnableVertexAttribArray(0); glVertexAttribPointer(0, 3, GL_FLOAT, false, stride, 0);
        glEnableVertexAttribArray(1); glVertexAttribPointer(1, 3, GL_FLOAT, false, stride, 12);
        glEnableVertexAttribArray(2); glVertexAttribPointer(2, 3, GL_FLOAT, false, stride, 24);
        glEnableVertexAttribArray(3); glVertexAttribPointer(3, 4, GL_UNSIGNED_BYTE, true, stride, 36);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, quadIndices);
        return new Drawable(vao, vbo, quads);
    }

    private void takeMeshes(ClientWorld cw) {
        for (long k : cw.gone) { ChunkMesh m = chunks.remove(k); if (m != null) m.free(); }
        cw.gone.clear();
        for (int i = 0; i < 24; i++) {
            ClientWorld.Built b = cw.built.poll();
            if (b == null) return;
            if (!cw.current(b)) continue;
            ChunkMesh old = chunks.put(b.key(), new ChunkMesh(upload(b.mesh().solid()), upload(b.mesh().water()), b.mesh().light()));
            if (old != null) old.free();
        }
    }

    /** Lets go of everything that belongs to one world, before another is shown. */
    void forget() {
        for (ChunkMesh m : chunks.values()) m.free(); chunks.clear(); for (Drawable d : trees.values()) d.free(); trees.clear(); creatures.forget(); bits.clear(); marks.clear(); dots.clear();
        shake = 0; swing = null; camera = Camera.EYES; turned = Double.NaN; cracks = 0; inHand = shown = 0; poke = 9; handSet = airSet = mapReady = false;
    }
    private ClientWorld nowhere;
    /** Only the sky, and what is laid over it. */
    void empty(Style style, int winW, int winH, double dt, java.util.function.Consumer<Ui> over) {
        if (nowhere == null) nowhere = new ClientWorld(); resize(Math.max(1, Math.round((float) winW / winH * style.lines)), style.lines); clock += dt;
        heaven.update(nowhere, 0, 80, 0, rgb(Biome.PLAINS.skyHigh), rgb(Biome.PLAINS.skyLow), dt);
        Matrix4f vp = new Matrix4f().perspective(Math.toRadians(70f), (float) w / h, .05f, 300).rotateX(Math.toRadians(-14f)).rotateY(Math.toRadians((float) (clock * 1.5 % 360)));
        glBindFramebuffer(GL_FRAMEBUFFER, fbo); glViewport(0, 0, w, h); glDepthMask(true); glClear(GL_DEPTH_BUFFER_BIT); glDisable(GL_DEPTH_TEST); glDisable(GL_BLEND); heaven.sky(vp, null, emptyVao);
        worldShader.use().set("uThreePoint", style.threePoint).set("uFlash", 0).set("uEyeY", 0f).set("uTurn", new Matrix3f()).set("uLit", -1, 0).set("uModel", false).set("uTime", (float) (clock % 4)); heaven.light(worldShader, null);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDisable(GL_CULL_FACE); over.accept(this); layer(); glDisable(GL_BLEND); glEnable(GL_CULL_FACE);
    }

    private void resize(int nw, int nh) {
        if (nw == w && nh == h) return;
        if (fbo != 0) { glDeleteFramebuffers(fbo); glDeleteTextures(colour); glDeleteRenderbuffers(depth); }
        w = nw; h = nh; fbo = glGenFramebuffers(); colour = glGenTextures(); depth = glGenRenderbuffers();
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, colour);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glBindRenderbuffer(GL_RENDERBUFFER, depth); glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, w, h);
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, colour, 0);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, depth);
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("no framebuffer");
    }

    /** Every chunk within the view distance is ready to draw. */
    boolean covers(double x, double z, int radius) {
        int px = (int) Math.floor(x) >> 4, pz = (int) Math.floor(z) >> 4;
        for (int dz = -radius; dz <= radius; dz++) for (int dx = -radius; dx <= radius; dx++) if (!chunks.containsKey(Chunk.key(px + dx, pz + dz))) return false;
        return true;
    }

    /** Slides the sky towards the colours of the land around the player. */
    private void air(World w, double x, double z, double dt) {
        float[] h = new float[3], l = new float[3], d = new float[3]; int n = 0;
        for (int dz = -32; dz <= 32; dz += 16) for (int dx = -32; dx <= 32; dx += 16) {
            int bx = (int) Math.floor(x) + dx, bz = (int) Math.floor(z) + dz; Chunk c = w.chunkAt(bx, bz); if (c == null) continue;
            Biome b = Biome.of(c.biomes[(bz & 15) << 4 | bx & 15]); float[] p = rgb(b.skyHigh), q = rgb(b.skyLow), r = rgb(b.water); n++;
            for (int i = 0; i < 3; i++) { h[i] += p[i]; l[i] += q[i]; d[i] += r[i] * .75f; }
        }
        if (n == 0) return;
        float k = airSet && dt > 0 ? (float) (1 - Math.exp(-dt * 1.5)) : 1; airSet = true;
        for (int i = 0; i < 3; i++) { high[i] += (h[i] / n - high[i]) * k; low[i] += (l[i] / n - low[i]) * k; deep[i] += (d[i] / n - deep[i]) * k; }
    }

    void burst(Block b, double x, double y, double z, int count, double speed) {
        if (!b.target()) return;
        for (int i = 0; i < count && bits.size() < 600; i++) {
            Bit p = new Bit(); p.block = b; p.size = .07f + random.nextFloat() * .1f; p.life = .6 + random.nextDouble();
            p.body.x = x + random.nextDouble() - .5; p.body.y = y + random.nextDouble() - .5; p.body.z = z + random.nextDouble() - .5;
            p.body.vx = random.nextGaussian() * speed; p.body.vy = Math.abs(random.nextGaussian()) * speed + 2; p.body.vz = random.nextGaussian() * speed;
            bits.add(p);
        }
    }

    void draw(ClientWorld cw, Player p, Style style, int viewRadius, World.Hit target, int[] bar, int[] shapes, int[] counts, int slot, int winW, int winH, double dt, java.util.function.Consumer<Ui> overlay) {
        takeMeshes(cw);
        resize(Math.max(1, Math.round((float) winW / winH * style.lines)), style.lines);
        double[] eye = camera.place(cw.world, p); boolean out = eye[3] > .7; double ex = eye[0], ey = eye[1], ez = eye[2]; float yaw = out ? camera.yaw(p) : p.yaw, pitch = out ? camera.pitch(p) : p.pitch;
        air(cw.world, ex, ez, dt); shake = Math.max(shake, cw.stars.run(dt, ex, ez)); cw.stars.sparks(cw.world, ex, ey, ez, dt, (x, y, z) -> burst(Block.HOT_METEOR, x, y, z, 2, 1.4)); heaven.update(cw, ex, ey, ez, high, low, dt);
        Block in = out ? cw.world.get((int) Math.floor(ex), (int) Math.floor(ey), (int) Math.floor(ez)) : p.eyesIn(cw.world); boolean under = in.liquid();
        float murk = in.fluid() == Block.WATER ? 22 : 3; float[] inside = in.fluid() == Block.LAVA ? rgb(0xD8560C) : in == Block.OIL ? rgb(0x08080A) : in == Block.BLOOD ? rgb(0x4A070B) : deep;
        shake = Math.max(0, shake - dt * 1.6);
        float jolt = (float) (shake * shake * 3);
        Matrix4f proj = new Matrix4f().perspective(Math.toRadians(70f), (float) w / h, .05f, viewRadius * 16 * 1.8f);
        Matrix4f vp = proj.rotateZ((float) Math.toRadians(jolt * random.nextGaussian())).rotateX((float) Math.toRadians(pitch + jolt * random.nextGaussian())).rotateY(Math.toRadians(yaw));
        float[] fog = under ? inside : low; float reach = viewRadius * 16;

        glBindFramebuffer(GL_FRAMEBUFFER, fbo); glViewport(0, 0, w, h);
        glDepthMask(true); glClear(GL_DEPTH_BUFFER_BIT); glDisable(GL_DEPTH_TEST); glDisable(GL_BLEND);
        heaven.sky(vp, under ? inside : null, emptyVao);
        glEnable(GL_DEPTH_TEST);

        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D_ARRAY, textures);
        worldShader.use().set("uViewProj", vp).set("uFogColour", fog).set("uFog", under ? 0 : reach * style.fogStart, under ? murk : reach * style.fogEnd)
            .set("uThreePoint", style.threePoint).set("uScale", 1).set("uAlpha", 1).set("uFlash", 0).set("uEyeY", (float) ey).set("uTurn", new Matrix3f()).set("uLit", -1, 0).set("uModel", false).set("uTime", (float) (clock % 4));
        heaven.light(worldShader, under ? inside : null);
        FrustumIntersection view = new FrustumIntersection(vp);
        List<Map.Entry<Long, ChunkMesh>> seen = new ArrayList<>();
        for (var e : chunks.entrySet()) {
            float x = (float) (Chunk.keyX(e.getKey()) * 16 - ex), z = (float) (Chunk.keyZ(e.getKey()) * 16 - ez);
            if (view.testAab(x, (float) -ey, z, x + 16, (float) (Chunk.HEIGHT - ey), z + 16)) seen.add(e);
        }
        seen.sort(Comparator.comparingDouble(e -> { double x = Chunk.keyX(e.getKey()) * 16 + 8 - ex, z = Chunk.keyZ(e.getKey()) * 16 + 8 - ez; return x * x + z * z; }));
        drawn = seen.size();
        for (var e : seen) { offset(e.getKey(), ex, ey, ez); e.getValue().solid.draw(); }

        clock += dt; walk(p, dt); if (out && !p.ghost) self(cw, p, ex, ey, ez);
        machines(cw, seen, ex, ey, ez, dt); piles(cw, ex, ey, ez, dt); creatures.draw(worldShader, cw.herd.looks(), ex, ey, ez, c -> lit(c.x, c.y + .1, c.z));
        for (ClientWorld.Tnt t : cw.tnt.values()) {
            t.age += dt; lit(t.x, t.y + .5, t.z);
            double k = Math.min(1, t.age * Rules.TICKS_PER_SECOND), late = Math.max(0, 1 - t.fuse / 12.0);
            worldShader.set("uFlash", t.fuse / 5 % 2 == 0 ? .6f : 0).set("uScale", (float) (.98 + late * .2))
                .set("uOffset", (float) (t.px + (t.x - t.px) * k - ex), (float) (t.py + (t.y - t.py) * k + .5 - ey), (float) (t.pz + (t.z - t.pz) * k - ez));
            cubes.get(Block.TNT).draw();
        }
        for (Iterator<ClientWorld.Fall> it = cw.falls.values().iterator(); it.hasNext(); ) {
            ClientWorld.Fall f = it.next(); f.age += dt; if (f.age > 3 || f.landed > 0 && (f.after += dt) > .12) { it.remove(); continue; }
            double k = Math.min(1, f.age * Rules.TICKS_PER_SECOND);
            lit(f.x, f.y + .5, f.z); worldShader.set("uFlash", 0).set("uScale", .985f).set("uOffset", (float) (f.px + (f.x - f.px) * k - ex), (float) (f.py + (f.y - f.py) * k + .5 - ey), (float) (f.pz + (f.z - f.pz) * k - ez)); block(f.block, f.shape).draw();
        }
        worldShader.set("uFlash", 0).set("uLit", -1, 0); felled(cw, ex, ey, ez, dt);
        for (double[] d : dots) { worldShader.set("uFlash", .8f).set("uScale", (float) d[3]).set("uOffset", (float) (d[0] - ex), (float) (d[1] - ey), (float) (d[2] - ez)); cubes.get(Block.SAND).draw(); }
        worldShader.set("uFlash", 0); dots.clear();
        for (Iterator<Bit> it = bits.iterator(); it.hasNext(); ) {
            Bit b = it.next();
            if ((b.life -= dt) <= 0) { it.remove(); continue; }
            b.body.vy -= Rules.GRAVITY * dt; b.body.move(cw.world, dt);
            if (b.body.onGround) { b.body.vx *= .8; b.body.vz *= .8; }
            lit(b.body.x, b.body.y, b.body.z); worldShader.set("uScale", b.size).set("uOffset", (float) (b.body.x - ex), (float) (b.body.y + b.size / 2 - ey), (float) (b.body.z - ez));
            cubes.get(b.block).draw();
        }
        worldShader.set("uLit", -1, 0);
        if (cracks > 0) cracks(cw.world, ex, ey, ez);
        if (!under) { cw.stars.draw(worldShader, i -> starCards.get(i).draw(), ex, ey, ez, reach); worldShader.set("uFog", reach * style.fogStart, reach * style.fogEnd); }
        worldShader.set("uScale", 1).set("uAlpha", .72f);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDisable(GL_CULL_FACE); glDepthMask(false);
        for (int i = seen.size() - 1; i >= 0; i--) { offset(seen.get(i).getKey(), ex, ey, ez); seen.get(i).getValue().water.draw(); }
        if (!under) heaven.fall(cw.world, flat, vp, ex, ey, ez);
        glDepthMask(true);

        if (target != null) marks.add(new Mark(target.x(), target.y(), target.z(), cw.world.shape(target.x(), target.y(), target.z()), 0xC0101010));
        for (Mark m : marks) outline(vp, (float) (m.x - ex), (float) (m.y - ey), (float) (m.z - ez), m.shape, m.argb);
        marks.clear();
        aim = !out ? new float[]{0, 0} : camera == Camera.FRONT ? null : aim(vp, target, p, ex, ey, ez); if (swing != null && !out) hand(cw.world, p, dt);
        glDisable(GL_DEPTH_TEST);
        hud(bar, shapes, counts, slot); overlay.accept(this); layer();
        glDisable(GL_BLEND); glEnable(GL_CULL_FACE);
    }

    // ---- the player's own figure ----

    private int white() {
        if (white == 0) {
            int[] px = new int[32 * 32]; Arrays.fill(px, -1); white = glGenTextures(); glBindTexture(GL_TEXTURE_2D_ARRAY, white); glTexImage3D(GL_TEXTURE_2D_ARRAY, 0, GL_RGBA8, 32, 32, 1, 0, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, px);
            glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        }
        return white;
    }
    private Drawable[] limbs(Avatar a) {
        Drawable[] d = figures.get(a); if (d != null) return d;
        d = Arrays.stream(Figure.build(a)).map(this::upload).toArray(Drawable[]::new); figures.put(a, d);
        if (figures.size() > 64) { var it = figures.values().iterator(); for (Drawable o : it.next()) o.free(); it.remove(); }
        return d;
    }
    /** Draws all limbs. @param size blocks in the picture for one block of the figure */
    private void figure(Avatar a, Figure.Pose pose, Matrix3f body, float x, float y, float z, float size) {
        Drawable[] d = limbs(a); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D_ARRAY, white()); worldShader.use().set("uModel", true).set("uScale", size); Matrix3f turn = new Matrix3f();
        for (Figure.Limb l : Figure.Limb.values()) if (l != Figure.Limb.OWN_ARM) { Vector3f at = Figure.place(pose, l, body, turn).mul(size); worldShader.set("uTurn", turn).set("uOffset", x + at.x, y + at.y, z + at.z); d[l.ordinal()].draw(); }
        worldShader.set("uModel", false).set("uTurn", new Matrix3f()).set("uScale", 1); glBindTexture(GL_TEXTURE_2D_ARRAY, textures);
    }
    /** Steps keep pace with the ground, and the body follows where the head looks once that is far enough to the side. */
    private void walk(Player p, double dt) {
        double way = Math.sqrt((p.body.x - oldX) * (p.body.x - oldX) + (p.body.z - oldZ) * (p.body.z - oldZ)); oldX = p.body.x; oldZ = p.body.z; if (way < 2) round += way / 2.2; if (Double.isNaN(turned) || way >= 2) turned = p.yaw;
        double off = (p.yaw - turned) % 360; if (off > 180) off -= 360; if (off < -180) off += 360; double most = way > .3 * dt ? 0 : 55, to = Math.max(-most, Math.min(most, off)); turned = p.yaw - Math.max(-80, Math.min(80, to + (off - to) * java.lang.Math.exp(-dt * 12)));
    }
    private void self(ClientWorld cw, Player p, double ex, double ey, double ez) {
        double speed = java.lang.Math.hypot(p.body.vx - p.beltX, p.body.vz - p.beltZ); boolean ground = Figure.stands(cw.world, p.body), wet = !ground && !p.fly && p.eyesIn(cw.world).liquid();
        Figure.Act act = wet ? Figure.Act.SWIM : !ground ? Figure.Act.JUMP : speed > 5.5 ? Figure.Act.RUN : speed > .3 ? Figure.Act.WALK : Figure.Act.STAND;
        lit(p.body.x, p.body.y + 1, p.body.z);
        Figure.Pose pose = Figure.pose(act, act == Figure.Act.STAND || wet ? clock : round, swing != null && swing.moving() ? swing.k() : Double.NaN, p.pitch, turned - p.yaw); if (inHand != 0 && act != Figure.Act.SWIM && (swing == null || !swing.moving())) pose.forward()[Figure.Limb.RIGHT_ARM.ordinal()] = pose.forward()[Figure.Limb.RIGHT_ARM.ordinal()] * .4 + 22;
        Matrix3f body = new Matrix3f().rotateY((float) Math.toRadians(180 - turned)), turn = new Matrix3f(); float x = (float) (p.body.x - ex), y = (float) (p.body.y - ey), z = (float) (p.body.z - ez); figure(avatar, pose, body, x, y, z, 1);
        if (inHand != 0) {
            Vector3f at = Figure.place(pose, Figure.Limb.RIGHT_ARM, body, turn); boolean flat = card(inHand), tool = flat && Items.tool(inHand) != Items.Tool.NONE; float size = tool ? .62f : flat ? .36f : .28f;
            at.add(turn.transform(new Vector3f(0, -.5f, flat ? 0 : .2f))); if (flat) turn.rotateX(tool ? 1.35f : .9f).rotateY(Math.PI_OVER_2_f).rotateZ(Math.PI_OVER_2_f / 2);
            Vector3f grip = turn.transform(flat ? new Vector3f(-.3f, -.3f, 0) : new Vector3f()).mul(size);
            worldShader.set("uModel", true).set("uTurn", turn).set("uScale", size).set("uOffset", x + at.x - grip.x, y + at.y - grip.y, z + at.z - grip.z); (flat ? held.computeIfAbsent(inHand, k -> upload(Models.thick(Textures.picture(k)))) : item(inHand)).draw(); worldShader.set("uModel", false).set("uTurn", new Matrix3f()).set("uScale", 1);
        }
        worldShader.set("uLit", -1, 0);
    }
    /** Where on the picture the player's eyes point, from -1 to 1. */
    private static float[] aim(Matrix4f vp, World.Hit t, Player p, double ex, double ey, double ez) {
        double far = 6; Vector4f v = vp.transform(t != null ? new Vector4f((float) (t.px() - ex), (float) (t.py() - ey), (float) (t.pz() - ez), 1) : new Vector4f((float) (p.body.x + p.lookX() * far - ex), (float) (p.eyeY() + p.lookY() * far - ey), (float) (p.body.z + p.lookZ() * far - ez), 1));
        return v.w < .05f ? null : new float[]{v.x / v.w, v.y / v.w};
    }
    @Override public void avatar(Avatar a, float x, float y, float bw, float bh, float size, float middle, double turn, Figure.Pose pose) {
        layer(); float s = unit(), k = size * s * 16;
        glEnable(GL_SCISSOR_TEST); glScissor(Math.round(x * s), h - Math.round((y + bh) * s), Math.round(bw * s), Math.round(bh * s)); glDepthMask(true); glEnable(GL_DEPTH_TEST); glClear(GL_DEPTH_BUFFER_BIT); glEnable(GL_CULL_FACE);
        Matrix4f m = new Matrix4f().ortho(0, w, h, 0, -1000, 1000).translate((x + bw / 2) * s, (y + bh / 2) * s, 0).scale(k, -k, k).rotateX(Math.toRadians(8f)).translate(0, -middle / 16, 0);
        Heaven.indoors(worldShader.use()); worldShader.set("uViewProj", m).set("uFog", 1000, 2000).set("uAlpha", 1).set("uFlash", 0).set("uLit", 1, 0); figure(a, pose, new Matrix3f().rotateY((float) Math.toRadians(turn)), 0, 0, 0, 1);
        worldShader.set("uLit", -1, 0); glDisable(GL_CULL_FACE); glDisable(GL_DEPTH_TEST); glDisable(GL_SCISSOR_TEST);
    }

    /** Chips fly off where a blow lands, out of the face that was hit. */
    void chips(Block b, World.Hit t, int count) {
        for (int i = 0; i < count && bits.size() < 600; i++) {
            Bit p = new Bit(); p.block = b; p.size = .04f + random.nextFloat() * .06f; p.life = .35 + random.nextDouble() * .4;
            p.body.x = t.px() + t.nx() * .08 + random.nextGaussian() * .07; p.body.y = t.py() + t.ny() * .08 + random.nextGaussian() * .07; p.body.z = t.pz() + t.nz() * .08 + random.nextGaussian() * .07;
            p.body.vx = t.nx() * 1.8 + random.nextGaussian() * .9; p.body.vy = t.ny() * 1.8 + 1.4 + random.nextGaussian() * .7; p.body.vz = t.nz() * 1.8 + random.nextGaussian() * .9; bits.add(p);
        }
    }
    private void cracks(World w, double ex, double ey, double ez) {
        Block b = w.get(crackX, crackY, crackZ); if (!b.solid() || b.machine()) return; int s = w.shape(crackX, crackY, crackZ);
        if (Shapes.fitting(s) && b != Block.FURNACE) return; // too thin for cracks
        if (Shapes.whole(s) || b == Block.FURNACE || Shapes.leafy(s)) s = 0; else if (Shapes.grown(s)) s = Shapes.pillar(Shapes.axis(s), Math.min(14, Shapes.width(s))); int shape = s & ~Shapes.NATURAL;
        Drawable d = cracked.computeIfAbsent(cracks << 16 | shape, k -> { float[] v = Mesher.cube(Block.STONE, shape); for (int i = 0; i < v.length; i += Mesher.FLOATS) v[i + 5] = Textures.CRACKS + (k >> 16) - 1; return upload(v); });
        glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(-1, -2); worldShader.set("uScale", 1.002f).set("uOffset", (float) (crackX + .5 - ex), (float) (crackY + .5 - ey), (float) (crackZ + .5 - ez)); d.draw(); glDisable(GL_POLYGON_OFFSET_FILL);
    }

    /** The arm and what it holds, in front of everything else. */
    private void hand(World w, Player p, double dt) {
        if (!handSet) { handSet = true; slowYaw = p.yaw; slowPitch = p.pitch; shown = inHand; }
        // It lags behind the view a little, and catches up.
        double follow = 1 - java.lang.Math.exp(-dt / .08); slowYaw += (p.yaw - slowYaw) * follow; slowPitch += (p.pitch - slowPitch) * follow;
        slowYaw = Math.max(p.yaw - 12, Math.min(p.yaw + 12, slowYaw)); slowPitch = Math.max(p.pitch - 12, Math.min(p.pitch + 12, slowPitch));
        if (shown != inHand) { equip += dt / .1; if (equip >= 1) { equip = 1; shown = inHand; } } else equip = Math.max(0, equip - dt / .15);
        poke += dt; double soon = 1 - java.lang.Math.exp(-dt * 5); open += (daylight(w, p) - open) * soon; warm += ((light(p.body.x, p.eyeY(), p.body.z) & 15) / 15.0 - warm) * soon;
        glClear(GL_DEPTH_BUFFER_BIT); glDisable(GL_BLEND); glEnable(GL_CULL_FACE); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D_ARRAY, textures);
        worldShader.use().set("uViewProj", new Matrix4f().perspective(Math.toRadians(60f), (float) this.w / h, .02f, 10)).set("uFog", 1000, 2000).set("uModel", true).set("uLit", (float) open, (float) warm).set("uAlpha", 1).set("uFlash", 0);
        Swing.Kind k = swing.moving() ? swing.kind() : Swing.Kind.of(shown); grip(p, k, swing.k(), true);
        // A blur of two paler copies where the tool was a moment ago.
        if (swing.striking() && (k == Swing.Kind.SWORD || k == Swing.Kind.AXE || k == Swing.Kind.HAMMER)) { glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); for (int i = 1; i < 3; i++) { worldShader.set("uAlpha", .4f / i); grip(p, k, swing.earlier(i * .016), false); } }
        worldShader.set("uAlpha", 1).set("uModel", false).set("uTurn", new Matrix3f()).set("uLit", -1, 0).set("uScale", 1); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDisable(GL_CULL_FACE);
    }
    private void grip(Player p, Swing.Kind k, double at, boolean arm) {
        double[] q = k.pose(at), sway = p.sway(); double push = poke < .14 ? java.lang.Math.sin(java.lang.Math.PI * poke / .14) * .13 : 0;
        Matrix3f lag = new Matrix3f().rotateY((float) Math.toRadians(p.yaw - slowYaw)).rotateX((float) Math.toRadians(p.pitch - slowPitch));
        Vector3f o = lag.transform(new Vector3f((float) (q[0] + sway[0] - push * .5), (float) (q[1] + sway[1] - equip * .6 + push * .4), (float) (q[2] - push)));
        Matrix3f turn = new Matrix3f(lag).rotateZ((float) Math.toRadians(-q[5])).rotateX((float) Math.toRadians(q[3])).rotateY((float) Math.toRadians(q[4]));
        if (arm) { // from the fist to where the shoulder would be
            Vector3f back = new Vector3f(.62f, -.95f, .35f).sub(o).normalize(); worldShader.set("uOffset", o.x, o.y, o.z).set("uScale", .5f).set("uTurn", new Matrix3f().rotationTowards(back, new Vector3f(0, 1, 0))); glBindTexture(GL_TEXTURE_2D_ARRAY, white()); limbs(avatar)[Figure.Limb.OWN_ARM.ordinal()].draw(); glBindTexture(GL_TEXTURE_2D_ARRAY, textures);
        }
        if (shown == 0) return;
        boolean flat = card(shown), tool = k != Swing.Kind.HAND || Items.tool(shown) != Items.Tool.NONE || flat && (shown == Items.of(Items.Material.STICK) || shown == Items.of(Items.Material.CHISEL)); float size = !flat ? shown >= Items.PIECES ? .22f : .26f : tool ? .68f : .36f; Vector3f grip;
        if (tool) { turn.rotateZ(Math.PI_OVER_2_f / 2); grip = new Vector3f(-.33f, -.33f, 0); } else { turn.rotateY(flat ? -.5f : .7f); grip = new Vector3f(0, flat ? -.36f : -.62f, 0); }
        turn.transform(grip).mul(size); worldShader.set("uOffset", o.x - grip.x, o.y - grip.y, o.z - grip.z).set("uScale", size).set("uTurn", turn);
        (flat ? held.computeIfAbsent(shown, i -> upload(Models.thick(Textures.picture(i)))) : item(shown)).draw();
    }
    /** How much sky the player stands under, from a few looks straight up. */
    private static double daylight(World w, Player p) {
        int n = 0, y0 = (int) Math.floor(p.eyeY()); for (int i = 0; i < 9; i++) { int x = (int) Math.floor(p.body.x) + (i % 3 - 1) * 4, z = (int) Math.floor(p.body.z) + (i / 3 - 1) * 4, y = Math.max(0, y0 + 1); while (y < Chunk.HEIGHT && !w.get(x, y, z).opaque()) y++; if (y >= Chunk.HEIGHT) n++; }
        return n == 0 ? .2 : .55 + .45 * n / 9;
    }

    private final Map<ClientWorld.Felled, Drawable> trees = new HashMap<>();
    /** Trees and limbs coming down: they turn about the edge of the cut, or drop, and burst into leaves at the end. */
    private void felled(ClientWorld cw, double ex, double ey, double ez, double dt) {
        for (Iterator<ClientWorld.Felled> it = cw.felled.iterator(); it.hasNext(); ) {
            ClientWorld.Felled f = it.next(); ToClient.Fell w = f.what; f.age += dt; double p = w.progress(f.age), angle = Math.toRadians(w.stop()) * p, dx = java.lang.Math.sin(w.yaw()), dz = java.lang.Math.cos(w.yaw()); int[] c = w.cells();
            if (p >= 1 && !f.thudded) {
                f.thudded = true; int step = Math.max(1, c.length / 5 / 60) * 5; double d = java.lang.Math.sqrt((w.x() - ex) * (w.x() - ex) + (w.y() - ey) * (w.y() - ey) + (w.z() - ez) * (w.z() - ez));
                if (w.stop() > 0) shake = Math.max(shake, (float) Math.max(0, .3 - d / 60));
                for (int i = 0; i < c.length; i += step) {
                    double out = c[i] * dx + c[i + 2] * dz - .5, up = c[i + 1] - .5, side = c[i] * dz - c[i + 2] * dx, s = java.lang.Math.sin(angle), k = java.lang.Math.cos(angle);
                    burst(Block.of((byte) c[i + 3]), w.x() + dx * (out * k + up * s) + dz * side, w.y() + up * k - out * s - w.drop(), w.z() + dz * (out * k + up * s) - dx * side, 1, 1.2);
                }
            }
            if (f.age > w.seconds() + (w.stop() > 0 ? .4 : 0)) { it.remove(); Drawable d = trees.remove(f); if (d != null) d.free(); continue; }
            if (f.mesh == null) continue;
            // The mesh stands on the cut cell's floor; the hinge lies half a block towards the fall and one up.
            Matrix3f turn = new Matrix3f().rotate((float) angle, (float) dz, 0, (float) -dx); Vector3f o = turn.transform(new Vector3f((float) (-dx * .5), -1, (float) (-dz * .5)));
            worldShader.set("uModel", w.stop() > 0).set("uTurn", turn).set("uScale", 1).set("uOffset", (float) (w.x() - ex + o.x), (float) (w.y() - w.drop() * p - ey + o.y), (float) (w.z() - ez + o.z));
            trees.computeIfAbsent(f, k -> upload(f.mesh)).draw();
        }
        worldShader.set("uModel", false).set("uTurn", new Matrix3f());
    }

    private void machines(ClientWorld cw, List<Map.Entry<Long, ChunkMesh>> seen, double ex, double ey, double ez, double dt) {
        worldShader.set("uModel", true);
        for (var e : seen) {
            var here = cw.machines.get(e.getKey()); if (here == null) continue;
            for (var m : here.entrySet()) {
                int i = m.getKey(), x = Chunk.keyX(e.getKey()) * 16 + (i & 15), y = i >> 8, z = Chunk.keyZ(e.getKey()) * 16 + (i >> 4 & 15);
                byte lit = e.getValue().light[i]; ClientWorld.Machine q = m.getValue();
                worldShader.set("uOffset", (float) (x + .5 - ex), (float) (y + .5 - ey), (float) (z + .5 - ez)).set("uLit", (lit >> 4 & 15) / 15f, (lit & 15) / 15f);
                boolean odd = (x + y + z & 1) != 0;
                if (q.work > 0 && (q.work += (float) (Rules.workRate(q.speed) * Rules.TICKS_PER_SECOND * dt)) >= 1) q.work = 0;
                switch (q.kind) {
                    case PRESS -> {
                        part(Models.Part.PRESS_CASE, q.axis, 0, 0); part(Models.Part.SHAFT, q.axis, q.speed, 0);
                        // Down fast, back up slowly.
                        double down = q.work < .5 ? java.lang.Math.pow(q.work * 2, 3) : 1 - (q.work - .5) * 2;
                        worldShader.set("uOffset", (float) (x + .5 - ex), (float) (y + .5 - ey - down * 12.6 / 16), (float) (z + .5 - ez)); part(Models.Part.PRESS_HEAD, 1, 0, 0);
                    }
                    case CRUSHING_WHEEL -> part(Models.Part.CRUSHER, q.axis, q.speed, 0);
                    case CRAFTER -> {
                        part(Models.Part.CRAFTER_CASE, q.axis, 0, 0); part(Models.Part.CRAFTER_GEAR, q.axis, q.speed, odd ? 22.5 : 0);
                        // The item shows in both windows, and spins away while the grid works.
                        if (q.item != 0) for (int side = -1; side <= 1; side += 2) {
                            float size = (!card(q.item) ? .32f : .5f) * (1 - q.work * .7f), nx = q.axis == 0 ? side * .54f : 0, nz = q.axis == 0 ? 0 : side * .54f;
                            worldShader.set("uOffset", (float) (x + .5 - ex) + nx, (float) (y + .5 - ey), (float) (z + .5 - ez) + nz).set("uScale", size)
                                .set("uTurn", new Matrix3f().rotateY(q.axis == 0 ? Math.PI_OVER_2_f : 0).rotateZ(q.work * 12)); item(q.item).draw();
                        }
                        worldShader.set("uScale", 1);
                    }
                    case BELT -> {
                        part(Models.Part.SHAFT, q.axis, q.speed, 0);
                        double run = clock * Rules.beltSpeed(q.speed);
                        worldShader.set("uTurn", new Matrix3f().rotateY(q.axis == 0 ? 0 : -Math.PI_OVER_2_f)).set("uSlide", (float) (run - java.lang.Math.floor(run))); models.get(Models.Part.BELT).draw();
                    }
                    case FUNNEL_IN, FUNNEL_OUT -> { worldShader.set("uTurn", Models.onto(Math.max(0, Funnels.faces(cw.world, x, y, z, q.kind)))); models.get(q.kind == Block.FUNNEL_IN ? Models.Part.FUNNEL_IN : Models.Part.FUNNEL_OUT).draw(); }
                    case SPRING_PAD -> {
                        int f = Springs.facing(q.item); boolean down = f == Springs.DOWN;
                        if (q.work > 0 && (q.work += (float) dt) >= 1.2) q.work = 0;
                        // Shoots out, then settles: seconds since the throw are in work.
                        double out = q.work > 0 ? .5 * java.lang.Math.exp(-4 * q.work) * java.lang.Math.cos(20 * q.work) : 0, rest = down ? .94 : .44, high = java.lang.Math.max(.2, rest + out);
                        Matrix3f turn = down ? new Matrix3f().rotateX((float) java.lang.Math.PI) : new Matrix3f().rotateY((float) switch (f) { case Springs.NORTH -> java.lang.Math.PI / 2; case Springs.WEST -> java.lang.Math.PI; case Springs.SOUTH -> -java.lang.Math.PI / 2; default -> 0; });
                        double foot = down ? y + 1 : y, way = down ? -1 : 1; worldShader.set("uTurn", turn);
                        worldShader.set("uOffset", (float) (x + .5 - ex), (float) (foot + way * .045 - ey), (float) (z + .5 - ez)); models.get(Models.Part.SPRING_BASE).draw();
                        for (int c = 0; c < 3; c++) { worldShader.set("uTurn", new Matrix3f(turn).rotateY(c * .55f)).set("uOffset", (float) (x + .5 - ex), (float) (foot + way * (.09 + (high - .15) * (c + .5) / 3) - ey), (float) (z + .5 - ez)); models.get(Models.Part.SPRING_COIL).draw(); }
                        boolean side = f > Springs.DOWN; worldShader.set("uTurn", side ? new Matrix3f(turn).rotateZ(-.09f) : turn).set("uOffset", (float) (x + .5 - ex), (float) (foot + way * high - ey), (float) (z + .5 - ez)); models.get(side ? Models.Part.SPRING_ARROW : Models.Part.SPRING_PLATE).draw();
                    }
                    case PEG_DRUM -> {
                        Tune t = cw.music.tunes.get(Gears.key(x, y, z)); int turn = t == null ? 0 : t.turn * 90; part(Models.Part.PEG_DRUM, q.axis, q.speed, turn);
                        if (t != null && !t.empty()) { if (tunes.size() > 200) { tunes.values().forEach(Drawable::free); tunes.clear(); } tunes.computeIfAbsent(Arrays.toString(t.pegs), k -> upload(Models.pegs(t))).draw(); }
                        Music.Hole h = cw.music.aimed;
                        if (h != null && h.note() >= 0 && h.x() == x && h.y() == y && h.z() == z) { worldShader.set("uFlash", .55f); tunes.computeIfAbsent(h.step() + "/" + h.note(), k -> upload(Models.pegOf(h.step(), h.note()))).draw(); worldShader.set("uFlash", 0); }
                    }
                    case CHIME -> {
                        part(Models.Part.CHIME, q.axis, 0, 0);
                        for (int n = 0; n < Tune.NOTES; n++) { worldShader.set("uTurn", Models.towards(q.axis).rotateY((float) Math.toRadians(cw.music.bent(x, y, z, n, clock)))); tongues[n].draw(); }
                    }
                    case SHAFT -> part(Models.Part.SHAFT, q.axis, q.speed, 0);
                    // Neighbouring cogs sit half a tooth apart, so that they mesh.
                    case COG -> part(Models.Part.COG, q.axis, q.speed, odd ? 22.5 : 0);
                    case LARGE_COG -> part(Models.Part.LARGE_COG, q.axis, q.speed, odd ? 0 : 11.25);
                    case WATER_WHEEL -> part(Models.Part.WHEEL, q.axis, q.speed, 0);
                    case CHAIN_DRIVE -> { part(Models.Part.CHAIN_CASE, q.axis, 0, 0); part(Models.Part.SHAFT, q.axis, q.speed, 0); }
                    case MOTOR -> { part(Models.Part.MOTOR_CASE, q.axis, 0, 0); part(Models.Part.SHAFT, q.axis, q.speed, 0); }
                    case GEARBOX -> {
                        part(Models.Part.GEARBOX_CASE, q.axis, 0, 0);
                        Gears.Part g = new Gears.Part(0, 0, 0, Block.GEARBOX, q.axis);
                        for (int a = 0; a < 3; a++) if (a != q.axis) { part(Models.Part.HALF_UP, a, q.speed * Gears.side(g, a, 1), 0); part(Models.Part.HALF_DOWN, a, q.speed * Gears.side(g, a, -1), 0); }
                    }
                    default -> { }
                }
            }
        }
        worldShader.set("uModel", false).set("uTurn", new Matrix3f()).set("uLit", -1, 0);
    }
    private Drawable block(Block b, int shape) { return shape == 0 ? cubes.get(b) : shaped.computeIfAbsent(b.ordinal() << 16 | shape, k -> upload(Mesher.cube(b, shape))); }
    /** Shown as a flat picture. */
    private static boolean card(int item) { return Textures.picture(item) >= 0; }
    private Drawable item(int id) { return id >= Items.PIECES ? shaped.computeIfAbsent(-id, k -> upload(Mesher.piece(Block.of(id - Items.PIECES)))) : id < Items.FIRST_MATERIAL ? cubes.get(Block.of(id)) : materials.get(id - Items.FIRST_MATERIAL); }

    /** Items on the ground turn and bob; a pile shows up to three. */
    /** Light at a point, as in {@link Mesher.Mesh}. What is half in the ground gets that of the cell above. Full daylight where nothing is known. */
    private int light(double x, double y, double z) {
        int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z); ChunkMesh c = chunks.get(Chunk.key(bx >> 4, bz >> 4)); if (c == null || by < 0 || by >= Chunk.HEIGHT - 1) return 15 << 4;
        int i = by << 8 | (bz & 15) << 4 | bx & 15, a = c.light[i], b = c.light[i + 256]; return Math.max(a & 240, b & 240) | Math.max(a & 15, b & 15);
    }
    /** Light for the thing that is drawn next. */
    private void lit(double x, double y, double z) { int l = light(x, y, z); worldShader.set("uLit", (l >> 4) / 15f, (l & 15) / 15f); }
    private void piles(ClientWorld cw, double ex, double ey, double ez, double dt) {
        for (Iterator<ClientWorld.Pile> it = cw.piles.values().iterator(); it.hasNext(); ) {
            ClientWorld.Pile p = it.next(); p.age += dt; p.seen += dt;
            if (p.age > 3) { it.remove(); continue; } // out of sight of the server
            double k = Math.min(1, p.age * Rules.TICKS_PER_SECOND); boolean card = card(p.item);
            float y = (float) (p.py + (p.y - p.py) * k - ey + (card ? .24 : .18) + Math.sin(p.seen * 2.5) * .04);
            lit(p.x, p.y + .1, p.z); worldShader.set("uScale", card ? .42f : .25f).set("uTurn", new Matrix3f().rotateY((float) (p.seen * 1.4)));
            for (int i = 0; i < Math.min(3, (p.count + 6) / 7 + (p.count > 1 ? 1 : 0)); i++) {
                worldShader.set("uOffset", (float) (p.px + (p.x - p.px) * k - ex + i * .09), y + i * .05f, (float) (p.pz + (p.z - p.pz) * k - ez - i * .07)); item(p.item).draw();
            }
        }
        worldShader.set("uScale", 1).set("uTurn", new Matrix3f()).set("uLit", -1, 0);
    }

    private void part(Models.Part p, int axis, float speed, double phase) {
        worldShader.set("uTurn", Models.towards(axis).rotateY((float) Math.toRadians((clock * speed * 6 + phase) % 360))); models.get(p).draw();
    }

    private void offset(long key, double ex, double ey, double ez) { worldShader.set("uOffset", (float) (Chunk.keyX(key) * 16 - ex), (float) -ey, (float) (Chunk.keyZ(key) * 16 - ez)); }

    void present(Style style, int winW, int winH) {
        glBindFramebuffer(GL_FRAMEBUFFER, 0); glViewport(0, 0, winW, winH); glDisable(GL_DEPTH_TEST);
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, colour);
        post.use().set("uLevels", style.levels); glBindVertexArray(emptyVao); glDrawArrays(GL_TRIANGLES, 0, 3);
    }

    /** Reads the finished picture back from the window's own buffer. */
    static BufferedImage capture(int winW, int winH) {
        int[] px = new int[winW * winH]; glPixelStorei(GL_PACK_ALIGNMENT, 4);
        glReadPixels(0, 0, winW, winH, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, px);
        BufferedImage img = new BufferedImage(winW, winH, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < winH; y++) img.setRGB(0, winH - 1 - y, winW, 1, px, y * winW, winW);
        return img;
    }

    // ---- flat shapes: block outline, crosshair, hotbar ----

    private void vertex(float x, float y, float z, int argb) {
        if (flatN + 7 > flatData.length) flatData = Arrays.copyOf(flatData, flatData.length * 2);
        float[] v = {x, y, z, (argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f};
        System.arraycopy(v, 0, flatData, flatN, 7); flatN += 7;
    }
    private void flush(int mode, Matrix4f m) {
        flat.use().set("uMatrix", m); glBindVertexArray(flatVao); glBindBuffer(GL_ARRAY_BUFFER, flatVbo);
        glBufferData(GL_ARRAY_BUFFER, Arrays.copyOf(flatData, flatN), GL_STREAM_DRAW); glDrawArrays(mode, 0, flatN / 7); flatN = 0;
    }
    private void line(float ox, float oy, float oz, int argb, float... p) { for (int i = 0; i < 6; i += 3) vertex(ox + .5f + (p[i] - .5f) * 1.008f, oy + .5f + (p[i + 1] - .5f) * 1.008f, oz + .5f + (p[i + 2] - .5f) * 1.008f, argb); }
    private void outline(Matrix4f vp, float x, float y, float z, int s, int argb) {
        if (Shapes.octants(s)) {
            // An edge shows where the corners round it are not all alike on one side.
            int m = Shapes.mask(s);
            for (int axis = 0; axis < 3; axis++) for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) for (int k = 0; k < 2; k++) {
                boolean[] q = new boolean[4]; int n = 0; for (int c = 0; c < 4; c++) { int a = i - 1 + (c & 1), b = j - 1 + (c >> 1); q[c] = a >= 0 && a < 2 && b >= 0 && b < 2 && (m >> Shapes.octant(axis, k, a, b) & 1) != 0; n += q[c] ? 1 : 0; }
                if (n == 0 || n == 4 || n == 2 && q[0] != q[3]) continue;
                float a = i / 2f, b = j / 2f, c = k / 2f, d = c + .5f; if (axis == 0) line(x, y, z, argb, c, b, a, d, b, a); else if (axis == 1) line(x, y, z, argb, a, c, b, a, d, b); else line(x, y, z, argb, a, b, c, a, b, d);
            }
        } else if (Shapes.slope(s)) {
            boolean up = Shapes.base(s) == Shapes.UPRIGHT, hang = Shapes.base(s) == Shapes.CEILING; int[] round = {0, 1, 3, 2};
            for (int i = 0; i < 4; i++) {
                int a = round[i], b = round[i + 1 & 3], far = 3 - (s & 3); float ax = a & 1, az = a >> 1, bx = b & 1, bz = b >> 1;
                if (up) { if (a != far) line(x, y, z, argb, ax, 0, az, ax, 1, az); if (a == far) { a = round[i + 3 & 3]; ax = a & 1; az = a >> 1; } if (b != far) for (int h = 0; h < 2; h++) line(x, y, z, argb, ax, h, az, bx, h, bz); continue; }
                float g = hang ? 1 : 0, d = hang ? -.5f : .5f, ha = g + d * Shapes.corner(s, a), hb = g + d * Shapes.corner(s, b);
                line(x, y, z, argb, ax, g, az, bx, g, bz); line(x, y, z, argb, ax, g, az, ax, ha, az); line(x, y, z, argb, ax, ha, az, bx, hb, bz);
            }
            if (!up && Shapes.corner(s, 0) + Shapes.corner(s, 3) != Shapes.corner(s, 1) + Shapes.corner(s, 2)) { float g = hang ? 1 : 0, d = hang ? -.5f : .5f; if (Shapes.fold(s)) line(x, y, z, argb, 0, g + d * Shapes.corner(s, 0), 0, 1, g + d * Shapes.corner(s, 3), 1); else line(x, y, z, argb, 1, g + d * Shapes.corner(s, 1), 0, 0, g + d * Shapes.corner(s, 2), 1); }
        } else for (float[] b : Shapes.drawn(s)) for (int i = 0; i < 4; i++) {
            float px = b[(i & 1) * 3], pz = b[2 + (i >> 1) * 3], py = b[1 + (i & 1) * 3];
            line(x, y, z, argb, px, b[1], pz, px, b[4], pz); line(x, y, z, argb, b[0], py, pz, b[3], py, pz); line(x, y, z, argb, px, b[1 + (i >> 1) * 3], b[2], px, b[1 + (i >> 1) * 3], b[5]);
        }
        flush(GL_LINES, vp);
    }
    /** A regular polygon ring (or filled shape when inner is 0). */
    private void polygon(float cx, float cy, float inner, float outer, int sides, double turn, int argb) {
        for (int i = 0; i < sides; i++) {
            double a = turn + 2 * Math.PI * i / sides, b = turn + 2 * Math.PI * (i + 1) / sides;
            float ax = (float) Math.cos(a), ay = (float) Math.sin(a), bx = (float) Math.cos(b), by = (float) Math.sin(b);
            vertex(cx + ax * inner, cy + ay * inner, 0, argb); vertex(cx + ax * outer, cy + ay * outer, 0, argb); vertex(cx + bx * outer, cy + by * outer, 0, argb);
            vertex(cx + ax * inner, cy + ay * inner, 0, argb); vertex(cx + bx * outer, cy + by * outer, 0, argb); vertex(cx + bx * inner, cy + by * inner, 0, argb);
        }
    }
    /** Three by five dots per digit, top row first. */
    private static final int[] DIGITS = {0b111101101101111, 0b010110010010111, 0b111001111100111, 0b111001111001111, 0b101101111001001, 0b111100111001111, 0b111100111101111, 0b111001010010010, 0b111101111101111, 0b111101111001111};
    /** Right-aligned at x, with a dark edge so it reads on any block. */
    private void number(int n, float x, float y, float u) {
        String s = Integer.toString(n);
        for (int pass = 0; pass < 2; pass++) for (int c = 0; c < s.length(); c++) for (int i = 0; i < 15; i++) if ((DIGITS[s.charAt(c) - '0'] >> 14 - i & 1) != 0) {
            float e = pass == 0 ? .9f * u : 0, dx = x + ((c - s.length()) * 4 + i % 3) * u * 1.3f, dy = y + i / 3 * u * 1.3f, a = dx - e, b = dy - e, r = dx + 1.3f * u + e, t = dy + 1.3f * u + e; int argb = pass == 0 ? 0xFF151316 : 0xFFFFFFFF;
            vertex(a, b, 0, argb); vertex(r, b, 0, argb); vertex(r, t, 0, argb); vertex(a, b, 0, argb); vertex(r, t, 0, argb); vertex(a, t, 0, argb);
        }
    }
    private record Icon(int item, int shape, float x, float y, float size, float alpha) {}
    private record Words(String s, float x, float y, int argb) {}
    private final List<Icon> icons = new ArrayList<>(); private final List<Words> words = new ArrayList<>();

    /** Things are shown as the real models, seen from above, corner on. */
    private void drawIcons(Matrix4f m) {
        if (icons.isEmpty()) return;
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D_ARRAY, textures); glEnable(GL_CULL_FACE); glFrontFace(GL_CW);
        Heaven.indoors(worldShader.use());
        for (Icon i : icons) {
            Matrix4f icon = new Matrix4f(m).translate(i.x, i.y, 0);
            if (!card(i.item)) icon.scale(i.size * .56f, -i.size * .56f, i.size * .56f).rotateX(Math.toRadians(-30f)).rotateY(Math.toRadians(45f)); else icon.scale(i.size * .8f, -i.size * .8f, i.size * .8f);
            worldShader.use().set("uViewProj", icon).set("uOffset", 0, 0, 0).set("uScale", 1).set("uAlpha", i.alpha).set("uFog", 1000, 2000); (i.shape == 0 ? item(i.item) : block(Block.of(i.item), i.shape)).draw();
        }
        glFrontFace(GL_CCW); glDisable(GL_CULL_FACE); icons.clear();
    }

    // ---- Ui ----

    /** Real pixels per interface pixel: a whole number whenever everything still fits. */
    private float unit() { float s = Math.min(w / 380f, h / 210f); return s < 1 ? s : (int) s; }
    @Override public float width() { return w / unit(); }
    @Override public float height() { return h / unit(); }
    private void rect(float x, float y, float rw, float rh, int argb) {
        float s = unit(), a = x * s, b = y * s, c = (x + rw) * s, d = (y + rh) * s;
        vertex(a, b, 0, argb); vertex(c, b, 0, argb); vertex(c, d, 0, argb); vertex(a, b, 0, argb); vertex(c, d, 0, argb); vertex(a, d, 0, argb);
    }
    @Override public void fill(float x, float y, float fw, float fh, int argb) { rect(x, y, fw, fh, argb); }
    @Override public void text(String t, float x, float y, int argb) { words.add(new Words(t, x, y, argb)); }
    @Override public void icon(int item, float cx, float cy, float size, float alpha) { icon(item, 0, cx, cy, size, alpha); }
    @Override public void icon(int item, int shape, float cx, float cy, float size, float alpha) { if (item != 0) { float s = unit(); icons.add(new Icon(item, shape, cx * s, cy * s, size * s, alpha)); } }
    @Override public void layer() {
        Matrix4f m = new Matrix4f().ortho(0, w, h, 0, -100, 100);
        if (flatN > 0) flush(GL_TRIANGLES, m);
        drawIcons(m);
        for (Words t : words) { float x = (float) Math.floor(t.x), y = (float) Math.floor(t.y); Font.draw(t.s, (dx, dy, n) -> rect(x + dx + 1, y + dy + 1, n, 1, 0xC0000000)); Font.draw(t.s, (dx, dy, n) -> rect(x + dx, y + dy, n, 1, t.argb)); }
        words.clear(); if (flatN > 0) flush(GL_TRIANGLES, m);
    }

    private final int mapTexture = glGenTextures(); private boolean mapReady;
    void minimap(Minimap map, boolean changed, float yaw, String... below) {
        if (map.scale == 0) return;
        int n = Minimap.SIZE; float x = width() - n - 5, y = 5, s = unit();
        panel(x, y, n, n + 2 + below.length * LINE);
        for (int i = 0; i < below.length; i++) text(below[i], x + (n - Ui.width(below[i])) / 2, y + n + 3 + i * LINE, 0xFFE9E2D2);
        layer();
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, mapTexture);
        if (changed || !mapReady) {
            mapReady = true; glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, n, n, 0, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, map.pixels);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        }
        int box = glGetUniformLocation(glProgram(image), "uBox"); glUniform4f(box, 2 * x * s / w - 1, 1 - 2 * y * s / h, 2 * (x + n) * s / w - 1, 1 - 2 * (y + n) * s / h);
        glBindVertexArray(emptyVao); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        // The player: an arrow that points where they look, dark edge first.
        float cx = (x + n / 2f) * s, cy = (y + n / 2f) * s; double a = Math.toRadians(yaw);
        for (int pass = 0; pass < 2; pass++) for (int side = -1; side <= 1; side += 2) {
            float k = (pass == 0 ? 1.5f : 1) * s; int c = pass == 0 ? 0xFF151316 : 0xFFFFFFFF; float sin = (float) Math.sin(a), cos = (float) Math.cos(a);
            float[][] p = {{0, -4}, {2.6f * side, 3}, {0, 1.6f}}; for (float[] q : p) vertex(cx + (q[0] * cos - q[1] * sin) * k, cy + (q[0] * sin + q[1] * cos) * k, 0, c);
        }
        layer();
    }
    private static int glProgram(Shader s) { s.use(); return glGetInteger(GL_CURRENT_PROGRAM); }

    private void hud(int[] bar, int[] shapes, int[] counts, int slot) {
        float u = h / 240f, size = 20 * u, y = h - 14 * u; Matrix4f m = new Matrix4f().ortho(0, w, h, 0, -100, 100);
        if (aim != null) polygon(w / 2f * (1 + aim[0]), h / 2f * (1 - aim[1]), 4 * u, 5.2f * u, 5, -Math.PI / 2, 0xD8FFFFFF);
        for (int i = 0; i < bar.length; i++) {
            float x = w / 2f + (i - (bar.length - 1) / 2f) * (size + 2 * u); double tilt = Math.sin(i * 12.9) * .07;
            polygon(x, y, 0, size * .69f, 4, Math.PI / 4 + tilt, 0xD0151316);
        }
        flush(GL_TRIANGLES, m);
        for (int i = 0; i < bar.length; i++) if (bar[i] != 0) icons.add(new Icon(bar[i], shapes[i], w / 2f + (i - (bar.length - 1) / 2f) * (size + 2 * u), y, size, counts != null && counts[i] == 0 ? .3f : 1));
        drawIcons(m);
        if (counts != null) for (int i = 0; i < counts.length; i++) if (bar[i] != 0) number(counts[i], w / 2f + (i - (bar.length - 1) / 2f) * (size + 2 * u) + size * .52f, y + 2.5f * u, u);
        if (bar.length > 0) polygon(w / 2f + (slot - (bar.length - 1) / 2f) * (size + 2 * u), y, 11.5f * u, 13.5f * u, 5, -Math.PI / 2, 0xFFE02A1E);
        flush(GL_TRIANGLES, m);
    }

    private static float[] rgb(int c) { return new float[]{(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f}; }
}
