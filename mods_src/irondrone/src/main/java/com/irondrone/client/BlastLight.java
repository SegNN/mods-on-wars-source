package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.IronDrone;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class BlastLight {
    private static final int MOST = 32;
    private static final int DRAWN = 8;
    private static final int STRIDE = 20;
    private static final int SIDE = 40;
    private static final int HALF = 20;
    private static final int ACROSS = 10;
    private static final int SLICES_ACROSS = 8;
    private static final int SLOT_W = 80;
    private static final int SLOT_H = 200;
    private static final int SLOTS_ACROSS = 2;
    private static final int SHARE = 4;
    private static final int SETTLE = 5;
    private static final int REFRESH = 40;
    private static final BlastLight.Volume[] volumes = new BlastLight.Volume[8];
    private static final byte[] cells = new byte[64000];
    @Nullable
    private static DynamicTexture volumeTexture;
    @Nullable
    private static ClientLevel volumesOf;
    private static long frame;
    private static int budget;
    private static final float LIFE = 100.0F;
    private static final float EMBER_LIFE = 150.0F;
    private static final double SEEN = 2400.0;
    private static final double FIRE_SEEN = 1000.0;
    private static final float FAINTEST = 0.004F;
    private static final float BLAST_AIR = 0.011F;
    private static final float FIRE_AIR = 0.006F;
    private static final float EMBER_AIR = 0.005F;
    private static final float MOTOR_AIR = 0.4F;
    private static final float MOTOR_BODY = 4.0F;
    private static final float MOTOR_CLOUD = 12.0F;
    private static final float MOTOR_GROUND = 45.0F;
    private static final float MOTOR_GROW_FROM = 400.0F;
    private static final float MOTOR_GROW = 0.5F;
    private static final double MOTOR_SEEN = 3200.0;
    private static final Vec3 MOTOR_COLOUR;
    private static final float MOTOR_CLOSE_AIR = 3.0F;
    private static final float MOTOR_CLOSE_BODY = 1.0F;
    private static final float MOTOR_CLOSE_CLOUD = 6.0F;
    private static final Vec3 MOTOR_CLOSE_COLOUR;
    private static final List<BlastLight.Light> lights;
    private static List<BlastLight.Fire> burning;
    private static List<BlastLight.Fire> burnt;
    private static final float[] DATA;
    @Nullable
    private static ShaderInstance shader;
    @Nullable
    private static TextureTarget copy;
    private static long ticks;
    private static final Matrix4f frameProjection;
    private static final Matrix4f frameView;
    private static Vec3 frameCamera;
    private static float framePartial;
    private static boolean framed;
    private static boolean drawn;

    private BlastLight() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(
            (RegisterShadersEvent event) -> {
                try {
                    event.registerShader(
                        new ShaderInstance(event.getResourceProvider(), IronDrone.id("blast_light"), DefaultVertexFormat.POSITION), s -> shader = s
                    );
                } catch (IOException var2) {
                    IronDrone.LOGGER.error("Could not load the blast light shader", var2);
                }
            }
        );
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                lights.clear();
                burning.clear();
                burnt.clear();
                forget();
            } else if (!mc.isPaused()) {
                ticks++;
                lights.removeIf(l -> (float)(ticks - l.start()) > (l.ember() ? 150.0F : 100.0F));
                List<BlastLight.Fire> swap = burnt;
                burnt = burning;
                burning = swap;
                burning.clear();
            }
        });
        NeoForge.EVENT_BUS
            .addListener(
                (RenderLevelStageEvent event) -> {
                    if (event.getStage() == Stage.AFTER_SKY) {
                        frameProjection.set(event.getProjectionMatrix());
                        frameView.set(event.getModelViewMatrix());
                        frameCamera = event.getCamera().getPosition();
                        framePartial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
                        framed = true;
                    } else if (event.getStage() == Stage.AFTER_BLOCK_ENTITIES && !AfterShaders.deferring()) {
                        render(
                            event.getProjectionMatrix(),
                            event.getModelViewMatrix(),
                            event.getCamera().getPosition(),
                            event.getPartialTick().getGameTimeDeltaPartialTick(false)
                        );
                        drawn = true;
                    }
                }
            );
    }

    public static void afterLevel() {
        try {
            if (!drawn) {
                if (framed) {
                    render(frameProjection, frameView, frameCamera, framePartial);
                } else {
                    Minecraft mc = Minecraft.getInstance();
                    Camera camera = mc.gameRenderer.getMainCamera();
                    render(
                        new Matrix4f(RenderSystem.getProjectionMatrix()),
                        new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf())),
                        camera.getPosition(),
                        mc.getTimer().getGameTimeDeltaPartialTick(false)
                    );
                }
            }
        } finally {
            drawn = false;
            framed = false;
        }
    }

    public static boolean working() {
        return shader != null;
    }

    static void blast(Vec3 c, float power) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            Double floor = floor(level, c);
            float s = (float)Math.sqrt(Mth.clamp(power / 6.0F, 0.3F, 2.5F));
            Vec3 at = floor == null ? c : new Vec3(c.x, floor + 1.4 * s, c.z);
            add(new BlastLight.Light(at, 420.0F * s * s, 2.2F * s, 0.011F, ticks, false, 0.0F));
        }
    }

    static void fire(Vec3 at, float size, float burn, float phase) {
        if (burn > 0.02F && burning.size() < 32) {
            burning.add(new BlastLight.Fire(at, size, burn, phase));
        }
    }

    static void ember(Vec3 at, double k) {
        add(new BlastLight.Light(at, (float)(30.0 + 40.0 * k), (float)(0.8 + 0.7 * k), 0.005F, ticks, true, (float)(Math.random() * 100.0)));
    }

    private static void add(BlastLight.Light light) {
        if (lights.size() >= 32) {
            lights.remove(0);
        }

        lights.add(light);
    }

    @Nullable
    private static Double floor(ClientLevel level, Vec3 c) {
        MutableBlockPos pos = BlockPos.containing(c).mutable();

        for (int i = 0; i < 6; i++) {
            if (!level.getBlockState(pos).isAir()) {
                return pos.getY() + 1.0;
            }

            pos.move(0, -1, 0);
        }

        return null;
    }

    private static void render(Matrix4f projection, Matrix4f modelView, Vec3 cam, float partial) {
        if ((!lights.isEmpty() || !burnt.isEmpty() || SmokeTrails.motorsBurning()) && working()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                float night = SkyGlow.night(partial);
                float time = (float)ticks + partial;
                float blastGround = 0.3F + 0.7F * night;
                float fireGround = 0.12F + 0.88F * night;
                float inAir = 0.06F + 0.94F * night;
                List<BlastLight.Lit> lit = new ArrayList<>();

                for (BlastLight.Light l : lights) {
                    float t = (float)(ticks - l.start()) + partial;
                    double d = l.at().distanceTo(cam);
                    if (!(t < 0.0F) && !(d > 2400.0)) {
                        float power;
                        float kelvin;
                        if (l.ember()) {
                            power = l.power() * smoulder(t) * flicker(time, l.phase());
                            kelvin = 1250.0F - 200.0F * Mth.clamp(t / 150.0F, 0.0F, 1.0F);
                        } else {
                            power = l.power() * flash(t);
                            kelvin = temperature(t);
                        }

                        Vec3 colour = Fires.blackbody(kelvin);
                        float ground = power * (l.ember() ? fireGround : blastGround);
                        lit.add(
                            new BlastLight.Lit(
                                l.at(),
                                l.radius(),
                                reach(ground),
                                colour.scale(ground),
                                colour.scale(power * l.air() * inAir),
                                0.25F,
                                l.radius() * (l.ember() ? 4.0F : 5.5F),
                                d * d / Math.max((double)ground, 0.001),
                                l.at()
                            )
                        );
                    }
                }

                for (BlastLight.Fire f : burnt) {
                    double d = f.at().distanceTo(cam);
                    if (!(d > 1000.0)) {
                        float p = f.phase();
                        float size = f.size();
                        float sec = time / 20.0F;
                        float k = flicker(time, p);
                        float power = (40.0F + 60.0F * size) * f.burn() * k;
                        Vec3 at = f.at()
                            .add(
                                (Fires.wander(sec * 0.9F, p + 3.0F) - 0.5) * 0.7 * size,
                                1.0 + 0.8 * size + (Fires.wander(sec * 1.2F, p + 7.0F) - 0.5) * 0.4 * size,
                                (Fires.wander(sec * 0.8F, p + 5.0F) - 0.5) * 0.7 * size
                            );
                        Vec3 colour = Fires.blackbody(1320.0F + 140.0F * (k - 1.0F));
                        float ground = power * fireGround;
                        lit.add(
                            new BlastLight.Lit(
                                at,
                                0.6F + 0.6F * size,
                                reach(ground),
                                colour.scale(ground),
                                colour.scale(power * 0.006F * inAir),
                                0.4F,
                                4.0F + 4.0F * size,
                                d * d / Math.max((double)ground, 0.001),
                                f.at()
                            )
                        );
                    }
                }

                SmokeTrails.motors(
                    partial,
                    (at, sizex, burn, phase) -> {
                        double dx = at.distanceTo(cam);
                        if (!(dx > 3200.0) && !(burn <= 0.01)) {
                            float s = (float)sizex;
                            float flick = 0.94F + 0.06F * Fires.wander(time / 20.0F * 5.0F, phase);
                            float grow = (float)Math.pow(1.0 + dx / 400.0, 0.5);
                            float root = Mth.sqrt(s);
                            float close = SmokeTrails.closeBy(dx);
                            float body = 4.0F * root * grow * (1.0F + 1.0F * close);
                            float cloud = 12.0F * root * grow * (1.0F + 6.0F * close);
                            float near = 0.35F + 0.65F * smoothstep(body, body * 6.0F, (float)dx);
                            float air = 0.4F * (1.0F + 3.0F * close) * s * grow * (float)burn * flick * near * inAir;
                            float ground = 45.0F * s * (float)burn * flick * fireGround;
                            Vec3 colour = MOTOR_COLOUR.lerp(MOTOR_CLOSE_COLOUR, close);
                            lit.add(
                                new BlastLight.Lit(
                                    at,
                                    body,
                                    Mth.clamp(cloud * 8.0F, 64.0F, 400.0F),
                                    MOTOR_COLOUR.scale(ground),
                                    colour.scale(air),
                                    1.0F,
                                    cloud,
                                    dx * dx / Math.max((double)(ground * 8.0F), 0.001),
                                    null
                                )
                            );
                        }
                    }
                );
                if (!lit.isEmpty()) {
                    lit.sort(Comparator.comparingDouble(BlastLight.Lit::score));
                    int n = Math.min(8, lit.size());
                    Arrays.fill(DATA, 0.0F);
                    BlastLight.Volume[] shadows = volumes(mc.level, lit, n);
                    double baseX = Math.floor(cam.x);
                    double baseY = Math.floor(cam.y);
                    double baseZ = Math.floor(cam.z);

                    for (int i = 0; i < n; i++) {
                        BlastLight.Lit x = lit.get(i);
                        int o = i * 20;
                        DATA[o] = (float)(x.at().x - cam.x);
                        DATA[o + 1] = (float)(x.at().y - cam.y);
                        DATA[o + 2] = (float)(x.at().z - cam.z);
                        DATA[o + 3] = x.radius();
                        DATA[o + 4] = (float)x.surface().x;
                        DATA[o + 5] = (float)x.surface().y;
                        DATA[o + 6] = (float)x.surface().z;
                        DATA[o + 7] = x.range();
                        DATA[o + 8] = (float)x.air().x;
                        DATA[o + 9] = (float)x.air().y;
                        DATA[o + 10] = (float)x.air().z;
                        DATA[o + 11] = x.wrap();
                        DATA[o + 12] = x.cloud();
                        BlastLight.Volume v = shadows[i];
                        if (v != null && v.origin != null) {
                            DATA[o + 13] = v.slot;
                            DATA[o + 14] = (float)(v.origin.getX() - baseX);
                            DATA[o + 15] = (float)(v.origin.getY() - baseY);
                            DATA[o + 16] = (float)(v.origin.getZ() - baseZ);
                        } else {
                            DATA[o + 13] = -1.0F;
                        }
                    }

                    DynamicTexture blocks = volumeTexture;
                    RenderTarget main = mc.getMainRenderTarget();
                    if (copy == null || copy.width != main.width || copy.height != main.height) {
                        if (copy != null) {
                            copy.destroyBuffers();
                        }

                        copy = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
                    }

                    GlStateManager._glBindFramebuffer(36008, main.frameBufferId);
                    GlStateManager._glBindFramebuffer(36009, copy.frameBufferId);
                    GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, copy.width, copy.height, 16384, 9728);
                    main.bindWrite(true);
                    ShaderInstance sh = shader;
                    Matrix4f viewProj = new Matrix4f(projection).mul(modelView);
                    sh.setSampler("SceneSampler", copy.getColorTextureId());
                    sh.setSampler("DepthSampler", main.getDepthTextureId());
                    if (blocks != null) {
                        sh.setSampler("VolumeSampler", blocks.getId());
                    }

                    sh.safeGetUniform("InvViewProj").set(new Matrix4f(viewProj).invert());
                    sh.safeGetUniform("Count").set(n);
                    sh.safeGetUniform("Lights").set(DATA);
                    sh.safeGetUniform("Exposure").set(Mth.lerp(night, 1.0F, 0.18F));
                    sh.safeGetUniform("CameraFrac").set((float)(cam.x - baseX), (float)(cam.y - baseY), (float)(cam.z - baseZ));
                    RenderSystem.disableDepthTest();
                    RenderSystem.depthMask(false);
                    RenderSystem.disableBlend();
                    RenderSystem.disableCull();
                    RenderSystem.colorMask(true, true, true, false);

                    try {
                        sh.apply();
                        BufferBuilder quad = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION);
                        quad.addVertex(0.0F, 0.0F, 0.0F);
                        quad.addVertex(1.0F, 0.0F, 0.0F);
                        quad.addVertex(1.0F, 1.0F, 0.0F);
                        quad.addVertex(0.0F, 1.0F, 0.0F);
                        BufferUploader.draw(quad.buildOrThrow());
                        sh.clear();
                    } finally {
                        RenderSystem.colorMask(true, true, true, true);
                        RenderSystem.enableCull();
                        RenderSystem.depthMask(true);
                        RenderSystem.enableDepthTest();
                        if (AfterShaders.deferring()) {
                            RenderSystem.enableBlend();
                        } else {
                            RenderSystem.disableBlend();
                        }

                        RenderSystem.defaultBlendFunc();
                        main.bindWrite(true);
                    }
                }
            }
        }
    }

    private static void forget() {
        for (BlastLight.Volume v : volumes) {
            v.origin = null;
            v.used = Long.MIN_VALUE;
        }

        volumesOf = null;
    }

    private static BlastLight.Volume[] volumes(ClientLevel level, List<BlastLight.Lit> lit, int n) {
        if (level != volumesOf) {
            forget();
            volumesOf = level;
        }

        frame++;
        budget = 1;
        BlastLight.Volume[] out = new BlastLight.Volume[n];

        for (int i = 0; i < n; i++) {
            if (lit.get(i).anchor() != null) {
                BlockPos centre = BlockPos.containing(lit.get(i).anchor());
                BlastLight.Volume best = null;
                int nearest = Integer.MAX_VALUE;

                for (BlastLight.Volume v : volumes) {
                    if (v.origin != null) {
                        int d = Math.max(
                            Math.abs(v.origin.getX() + 20 - centre.getX()),
                            Math.max(Math.abs(v.origin.getY() + 20 - centre.getY()), Math.abs(v.origin.getZ() + 20 - centre.getZ()))
                        );
                        if (d <= 4 && d < nearest) {
                            best = v;
                            nearest = d;
                        }
                    }
                }

                if (best != null) {
                    best.used = frame;
                    out[i] = best;
                }
            }
        }

        for (int ix = 0; ix < n; ix++) {
            BlastLight.Volume vx = out[ix];
            if (vx != null) {
                if (budget > 0 && vx.origin != null && ticks - vx.built >= (vx.settled ? 40 : 5)) {
                    build(level, vx, vx.origin);
                    vx.settled = true;
                }
            } else if (budget > 0 && lit.get(ix).anchor() != null) {
                BlastLight.Volume free = null;

                for (BlastLight.Volume w : volumes) {
                    if (w.used != frame && (free == null || w.used < free.used)) {
                        free = w;
                    }
                }

                if (free != null) {
                    build(level, free, BlockPos.containing(lit.get(ix).anchor()).offset(-20, -20, -20));
                    free.settled = false;
                    free.used = frame;
                    if (free.origin != null) {
                        out[ix] = free;

                        for (int k = ix + 1; k < n; k++) {
                            if (lit.get(k).anchor() != null) {
                                BlockPos c = BlockPos.containing(lit.get(k).anchor());
                                if (out[k] == null
                                    && Math.abs(free.origin.getX() + 20 - c.getX()) <= 4
                                    && Math.abs(free.origin.getY() + 20 - c.getY()) <= 4
                                    && Math.abs(free.origin.getZ() + 20 - c.getZ()) <= 4) {
                                    out[k] = free;
                                }
                            }
                        }
                    }
                }
            }
        }

        return out;
    }

    private static DynamicTexture volumeTexture() {
        DynamicTexture t = volumeTexture;
        if (t == null) {
            t = new DynamicTexture(new NativeImage(160, 800, true));
            volumeTexture = t;
        }

        return t;
    }

    private static void build(ClientLevel level, BlastLight.Volume v, BlockPos origin) {
        budget--;
        DynamicTexture texture = volumeTexture();
        NativeImage image = texture.getPixels();
        if (image != null) {
            MutableBlockPos pos = new MutableBlockPos();
            int ox = origin.getX();
            int oy = origin.getY();
            int oz = origin.getZ();

            for (int z = 0; z < 40; z++) {
                for (int x = 0; x < 40; x++) {
                    LevelChunk chunk = level.getChunk(ox + x >> 4, oz + z >> 4);

                    for (int y = 0; y < 40; y++) {
                        int stop = 0;
                        if (!level.isOutsideBuildHeight(oy + y)) {
                            pos.set(ox + x, oy + y, oz + z);
                            stop = stops(chunk.getBlockState(pos), level, pos);
                        }

                        cells[(z * 40 + y) * 40 + x] = (byte)stop;
                    }
                }
            }

            int sx = v.slot % 2 * 80;
            int sy = v.slot / 2 * 200;

            for (int z = 0; z < 40; z++) {
                for (int y = 0; y < 40; y++) {
                    int row = (z * 40 + y) * 40;

                    for (int q = 0; q < 10; q++) {
                        int i = row + q * 4;
                        int packed = cells[i] & 255 | (cells[i + 1] & 255) << 8 | (cells[i + 2] & 255) << 16 | (cells[i + 3] & 255) << 24;
                        image.setPixelRGBA(sx + z % 8 * 10 + q, sy + z / 8 * 40 + y, packed);
                    }
                }
            }

            texture.bind();
            image.upload(0, sx, sy, sx, sy, 80, 200, false, false, false, false);
            v.origin = origin.immutable();
            v.built = ticks;
        }
    }

    private static int stops(BlockState state, BlockGetter level, BlockPos pos) {
        if (state.isAir()) {
            return 0;
        } else if (state.isSolidRender(level, pos)) {
            return 255;
        } else {
            int stop = state.getLightBlock(level, pos) * 17;
            if (state.canOcclude()) {
                VoxelShape shape = state.getOcclusionShape(level, pos);
                if (!shape.isEmpty()) {
                    AABB b = shape.bounds();
                    stop = Math.max(stop, (int)(255.0 * b.getXsize() * b.getYsize() * b.getZsize()));
                }
            }

            return Mth.clamp(stop, 0, 255);
        }
    }

    private static float smoothstep(float from, float to, float x) {
        float k = Mth.clamp((x - from) / (to - from), 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    private static float reach(float power) {
        return Mth.clamp((float)Math.sqrt(power / 0.004F), 8.0F, 320.0F);
    }

    private static float flash(float t) {
        float rise = Math.min(1.0F, (t + 0.5F) / 1.5F);
        float k = 0.45F * (float)Math.exp(-t / 2.5F) + 0.4F * (float)Math.exp(-t / 10.0F) + 0.15F * (float)Math.exp(-t / 35.0F);
        return rise * k * Mth.clamp((100.0F - t) / 20.0F, 0.0F, 1.0F);
    }

    private static float temperature(float t) {
        return 1000.0F + 2000.0F * (float)Math.exp(-t / 4.0F) + 450.0F * (float)Math.exp(-t / 25.0F);
    }

    private static float smoulder(float t) {
        return Math.min(1.0F, (t + 0.5F) / 2.0F)
            * (0.45F * (float)Math.exp(-t / 25.0F) + 0.55F * (float)Math.exp(-t / 70.0F))
            * Mth.clamp((150.0F - t) / 30.0F, 0.0F, 1.0F);
    }

    static float flicker(float ticks, float phase) {
        float s = ticks / 20.0F;
        float k = 0.55F * Fires.wander(s * 1.3F, phase) + 0.3F * Fires.wander(s * 3.7F, phase + 11.0F) + 0.15F * Fires.wander(s * 9.1F, phase + 23.0F);
        return 0.62F + 0.76F * k;
    }

    static {
        for (int i = 0; i < 8; i++) {
            volumes[i] = new BlastLight.Volume(i);
        }

        MOTOR_COLOUR = new Vec3(1.0, 0.6, 0.32);
        MOTOR_CLOSE_COLOUR = new Vec3(1.0, 0.62, 0.38);
        lights = new ArrayList<>();
        burning = new ArrayList<>();
        burnt = new ArrayList<>();
        DATA = new float[160];
        frameProjection = new Matrix4f();
        frameView = new Matrix4f();
        frameCamera = Vec3.ZERO;
    }

    private record Fire(Vec3 at, float size, float burn, float phase) {
    }

    private record Light(Vec3 at, float power, float radius, float air, long start, boolean ember, float phase) {
    }

    private record Lit(Vec3 at, float radius, float range, Vec3 surface, Vec3 air, float wrap, float cloud, double score, @Nullable Vec3 anchor) {
    }

    private static final class Volume {
        final int slot;
        @Nullable
        BlockPos origin;
        long built;
        boolean settled;
        long used = Long.MIN_VALUE;

        Volume(int slot) {
            this.slot = slot;
        }
    }
}
