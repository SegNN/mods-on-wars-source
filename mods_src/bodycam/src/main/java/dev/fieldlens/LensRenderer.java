package dev.fieldlens;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import dev.fieldlens.mixin.RenderTargetAccessor;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.system.MemoryStack;

public final class LensRenderer {
    public static final Matrix4f worldView = new Matrix4f();
    public static final Matrix4f worldProjection = new Matrix4f();
    public static boolean unavailable;
    public static int geometryFrames;
    public static int wetFrames;
    public static int sensorFrames;
    public static int meterSamples;
    private static final Map<String, Integer> programs = new HashMap<>();
    private static final Map<Integer, int[]> samplerLocations = new HashMap<>();
    private static LensRenderer.Target scopeScene;
    private static boolean scopeReady;
    public static int cleanScopeFrames;
    private static int opticalSampler;
    private static int maxTextureSize;
    private static LensRenderer.Target world;
    private static LensRenderer.Target scratch;
    private static LensRenderer.Target glow;
    private static LensRenderer.Target meter;
    private static LensRenderer.Target externalScene;
    private static LensRenderer.Target externalBackground;
    private static LensRenderer.Target apertureTiles;
    private static LensRenderer.Target apertureBounds;
    private static boolean externalSensorPending;
    private static boolean externalCompositeDone;
    private static boolean externalReady;
    private static boolean externalWorldPending;
    private static boolean externalMaskReady;
    private static LensRenderer.OpticMask externalMask;
    public static int externalCleanFrames;
    private static int externalNativeBackground;
    private static boolean externalMagnifiedAperture;
    public static int externalBackgroundFrames;
    private static LensRenderer.Snapshot displaced;
    private static int vao;
    private static int lensUbo;
    private static int photoUbo;
    private static int wetUbo;
    private static int runoffUbo;
    private static int pbo;
    private static long fence;
    private static long retryAfter;
    private static long nextMeter;
    private static long nextRead;
    private static long idleSince;
    private static boolean geometryRendered;
    private static boolean outlinesRendered;
    private static boolean shaderPackFrame;
    private static int outlineWidth;
    private static int outlineHeight;

    private LensRenderer() {
    }

    public static boolean canRender() {
        return ShaderCompatibility.geometryCompatible() && cameraEffectsEnabled();
    }

    private static boolean cameraEffectsEnabled() {
        return !ScopePassBridge.secondary()
            && FieldLens.active()
            && FieldLens.settings().postProcessing
            && !Minecraft.getInstance().player.isScoping()
            && System.nanoTime() >= retryAfter;
    }

    public static void idleTick() {
        if (cameraEffectsEnabled()) {
            idleSince = 0L;
        } else {
            long now = System.nanoTime();
            if (idleSince == 0L) {
                idleSince = now;
            } else if (idleSince > 0L && now - idleSince > 2000000000L) {
                releaseTargets();
                idleSince = -1L;
            }
        }
    }

    public static void beforeWorld(Matrix4f view, Matrix4f projection) {
        if (!ScopePassBridge.secondary()) {
            ScopePassBridge.beginFrame();
            externalMaskReady = false;
            externalWorldPending = false;
            externalReady = false;
            externalCompositeDone = false;
            externalSensorPending = false;
            externalNativeBackground = 0;
            scopeReady = false;
            worldView.set(view);
            worldProjection.set(projection);
            outlinesRendered = false;
            geometryRendered = false;
            idleTick();
            shaderPackFrame = ShaderCompatibility.shaderPackActive();
            if (!shaderPackFrame) {
                Minecraft mc = Minecraft.getInstance();
                RenderTarget main = mc.getMainRenderTarget();
                if (!canRender()) {
                    if (outlineWidth != 0 && resizeWorldTargets(mc, main)) {
                        main.bindWrite(true);
                    }
                } else {
                    if (!ScopePassBridge.installed() && FieldLens.settings().renderScale > 1.001) {
                        double scale = FieldLens.settings().renderScale;

                        try {
                            if (maxTextureSize == 0) {
                                maxTextureSize = GL33C.glGetInteger(3379);
                            }

                            RenderResolution size = RenderResolution.plan(main.width, main.height, scale, maxTextureSize);
                            if (world == null || world.width != size.width() || world.height != size.height()) {
                                try (LensRenderer.State state = new LensRenderer.State()) {
                                    world = target(world, size.width(), size.height(), true);
                                }
                            }

                            displaced = new LensRenderer.Snapshot(main);
                            assign(main, world);
                            clearWorld();
                        } catch (RuntimeException var12) {
                            restoreMain();
                            fail(var12);
                        }
                    } else if (world != null) {
                        world.close();
                        world = null;
                    }

                    main.bindWrite(true);
                    if (resizeWorldTargets(mc, main)) {
                        main.bindWrite(true);
                    }
                }
            }
        }
    }

    private static boolean resizeWorldTargets(Minecraft mc, RenderTarget main) {
        if (ShaderCompatibility.shaderPackActive()
            || outlineWidth == main.width && outlineHeight == main.height && targetsMatch(mc.levelRenderer, main.width, main.height)) {
            return false;
        } else {
            mc.levelRenderer.resize(main.width, main.height);
            outlineWidth = main.width;
            outlineHeight = main.height;
            return true;
        }
    }

    public static void lightBeforeScopeCapture() {
        if (ScopePassBridge.installed() && !ScopePassBridge.secondary() && !ShaderCompatibility.shaderPackActive() && WeaponDynamicsBridge.lightActive()) {
            RenderTarget main = Minecraft.getInstance().getMainRenderTarget();

            try (LensRenderer.State state = new LensRenderer.State()) {
                WeaponDynamicsBridge.renderLight(main.getColorTextureId(), ((RenderTargetAccessor)main).bodycam$depth(), main.width, main.height);
            }
        }
    }

    public static void afterWorld() {
        if (!ScopePassBridge.secondary() && (displaced != null || !ShaderCompatibility.shaderPackActive())) {
            renderWorld();
        }
    }

    private static void renderWorld() {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        boolean scaled = displaced != null;
        int source = main.getColorTextureId();
        int sw = main.width;
        int sh = main.height;
        if (WeaponDynamicsBridge.lightActive()) {
            try (LensRenderer.State state = new LensRenderer.State()) {
                WeaponDynamicsBridge.renderLight(source, ((RenderTargetAccessor)main).bodycam$depth(), sw, sh);
            }
        }

        if (canRender()) {
            try (LensRenderer.State state = new LensRenderer.State()) {
                mc.levelRenderer.doEntityOutline();
            }

            outlinesRendered = true;
        }

        restoreMain();
        if (!canRender()) {
            if (scaled) {
                blit(world.fbo, main.frameBufferId, sw, sh, main.width, main.height);
            }
        } else if (ScopePassBridge.installed()) {
            try (LensRenderer.State state = new LensRenderer.State()) {
                initialize();
                if (externalBackground == null || externalBackground.width != main.width || externalBackground.height != main.height) {
                    if (externalBackground != null) {
                        externalBackground.close();
                        externalBackground = null;
                    }

                    externalBackground = new LensRenderer.Target(main.width, main.height, false, 34842);
                }

                blit(main.frameBufferId, externalBackground.fbo, main.width, main.height, main.width, main.height);
                externalWorldPending = true;
            } catch (RuntimeException var16) {
                fail(var16);
            }

            if (!ShaderCompatibility.shaderPackActive()) {
                main.bindWrite(true);
            }
        } else {
            try (LensRenderer.State state = new LensRenderer.State()) {
                initialize();
                scratch = target(scratch, main.width, main.height, false);
                if (WeaponDynamicsBridge.cleanScope()) {
                    scopeScene = target(scopeScene, main.width, main.height, false);
                    blit(scaled ? world.fbo : main.frameBufferId, scopeScene.fbo, sw, sh, main.width, main.height);
                    scopeReady = true;
                }

                if (!scaled) {
                    blit(main.frameBufferId, scratch.fbo, main.width, main.height, main.width, main.height);
                    source = scratch.color;
                }

                if (FieldLens.settings().antiAliasing) {
                    prepareFilter(source);
                }

                uploadLens(false, sw, sh, scaled);
                draw("lens", source, 0, 0, main.frameBufferId, main.width, main.height);
                geometryRendered = true;
                geometryFrames++;
                unavailable = false;
                meter(main);
                renderWetLens(main, false);
            } catch (RuntimeException var18) {
                if (scaled) {
                    blit(world.fbo, main.frameBufferId, sw, sh, main.width, main.height);
                }

                fail(var18);
            }

            main.bindWrite(true);
        }
    }

    public static boolean outlineDone() {
        return outlinesRendered;
    }

    public static boolean compositeOpticsRendered() {
        return false;
    }

    public static void afterShaderPack() {
        if (shaderPackFrame && !ScopePassBridge.secondary()) {
            shaderPackFrame = false;
            if (cameraEffectsEnabled()) {
                RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
                boolean precision = ScopePassBridge.precisionView();

                try (LensRenderer.State state = new LensRenderer.State()) {
                    initialize();
                    scratch = target(scratch, main.width, main.height, false);
                    if (!precision) {
                        renderWetLens(main, true);
                    }

                    blit(main.frameBufferId, scratch.fbo, main.width, main.height, main.width, main.height);
                    uploadLens(true, main.width, main.height, false);
                    draw("sensor", scratch.color, 0, 0, main.frameBufferId, main.width, main.height);
                    sensorFrames++;
                    unavailable = false;
                } catch (RuntimeException var7) {
                    fail(var7);
                }
            }
        }
    }

    private static void renderWetLens(RenderTarget main, boolean shaderPack) {
        if ((FieldLens.settings().waterDrops || FieldLens.settings().condensation > 0.0) && FieldLens.RIG.wet.visible()) {
            blit(main.frameBufferId, scratch.fbo, main.width, main.height, main.width, main.height);
            MemoryStack stack = MemoryStack.stackPush();

            try {
                ByteBuffer data = stack.malloc(14880);
                FieldLens.RIG.wet.write(data, main.width, main.height, FieldLens.RIG.opticalFov, shaderPack);
                data.flip();
                upload(wetUbo, 3, data);
                ByteBuffer residue = stack.malloc(12304);
                FieldLens.RIG.wet.runoff.write(residue, FieldLens.RIG.wet.fog());
                residue.flip();
                upload(runoffUbo, 4, residue);
            } catch (Throwable var6) {
                if (stack != null) {
                    try {
                        stack.close();
                    } catch (Throwable var5) {
                        var6.addSuppressed(var5);
                    }
                }

                throw var6;
            }

            if (stack != null) {
                stack.close();
            }

            draw("wet_lens", scratch.color, 0, meter == null ? scratch.color : meter.color, main.frameBufferId, main.width, main.height);
            wetFrames++;
        }
    }

    public static void afterHands() {
        if (canRender()) {
            if (ScopePassBridge.installed() && !externalCompositeDone) {
                externalSensorPending = true;
            } else {
                renderSensor();
            }
        }
    }

    public static void externalCompositeComplete() {
        if (canRender()) {
            externalCompositeDone = true;
            Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
            if (externalSensorPending) {
                externalSensorPending = false;
                renderSensor();
            }
        }
    }

    private static void renderSensor() {
        if (canRender()) {
            if (externalWorldPending) {
                renderExternalWorld();
            }

            if (geometryRendered) {
                RenderTarget main = Minecraft.getInstance().getMainRenderTarget();

                try (LensRenderer.State state = new LensRenderer.State()) {
                    scratch = target(scratch, main.width, main.height, false);
                    blit(main.frameBufferId, scratch.fbo, main.width, main.height, main.width, main.height);
                    boolean nativeGrade = FieldLens.settings().colorGrade && !ShaderCompatibility.shaderPackActive();
                    if (nativeGrade) {
                        glow = target(glow, 640, 360, false);
                        draw("glow", scratch.color, 0, 0, glow.fbo, 640, 360);
                    }

                    uploadLens(true, main.width, main.height, false);
                    draw(nativeGrade ? "sensor_body" : "sensor", scratch.color, nativeGrade ? glow.color : 0, 0, main.frameBufferId, main.width, main.height);
                    if (externalReady && externalMaskReady && externalMagnifiedAperture) {
                        draw("scope_restore", externalScene.color, 0, externalMask.image.color, main.frameBufferId, main.width, main.height);
                    }

                    sensorFrames++;
                    unavailable = false;
                } catch (RuntimeException var6) {
                    fail(var6);
                }

                main.bindWrite(true);
            }
        }
    }

    public static boolean restoreScaledViewport(int width, int height) {
        if (displaced != null && width == displaced.viewWidth() && height == displaced.viewHeight() && GL33C.glGetInteger(36006) == world.fbo) {
            GlStateManager._viewport(0, 0, world.width, world.height);
            return true;
        } else {
            return false;
        }
    }

    private static boolean matches(RenderTarget target, int w, int h) {
        return target == null || target.width == w && target.height == h;
    }

    private static boolean targetsMatch(LevelRenderer level, int w, int h) {
        return matches(level.entityTarget(), w, h)
            && matches(level.getTranslucentTarget(), w, h)
            && matches(level.getItemEntityTarget(), w, h)
            && matches(level.getParticlesTarget(), w, h)
            && matches(level.getWeatherTarget(), w, h)
            && matches(level.getCloudsTarget(), w, h);
    }

    private static void restoreMain() {
        if (displaced != null) {
            displaced.restore(Minecraft.getInstance().getMainRenderTarget());
            displaced = null;
        }
    }

    private static void assign(RenderTarget main, LensRenderer.Target t) {
        main.frameBufferId = t.fbo;
        main.width = main.viewWidth = t.width;
        main.height = main.viewHeight = t.height;
        ((RenderTargetAccessor)main).bodycam$color(t.color);
        ((RenderTargetAccessor)main).bodycam$depth(t.depth);
    }

    private static void initialize() {
        if (vao == 0) {
            vao = GL33C.glGenVertexArrays();
            lensUbo = GL33C.glGenBuffers();
            photoUbo = GL33C.glGenBuffers();
            wetUbo = GL33C.glGenBuffers();
            runoffUbo = GL33C.glGenBuffers();
            pbo = GL33C.glGenBuffers();
            if (FieldLens.settings().waterDrops || FieldLens.settings().condensation > 0.0) {
                programs.computeIfAbsent("wet_lens", LensRenderer::program);
            }
        }
    }

    private static void uploadLens(boolean sensor, int width, int height, boolean scaled) {
        LensConfig.ProfileSettings s = FieldLens.settings();
        CameraRig r = FieldLens.RIG;
        CameraProfile p = FieldLens.profile();
        boolean external = ShaderCompatibility.shaderPackActive();
        double exposure = s.automaticExposure ? r.sensor.outputExposure(external) : 1.0;
        double wb = s.colorGrade && s.automaticWhiteBalance && !external ? r.sensor.whiteBalance : 0.0;
        MotionModel.Pose opticalMotion = OpticalMotion.pose(r.pose);
        LensGeometry.Point shift = LensGeometry.frameShift(opticalMotion, s.optics, (double)width / height);
        MemoryStack stack = MemoryStack.stackPush();

        try {
            ByteBuffer b = stack.malloc(96);
            b.putFloat((float)(r.seconds % 3600.0))
                .putFloat((float)LensGeometry.coefficient(p.distortion * s.optics))
                .putFloat((float)(p.vignette * s.darkening * (p == CameraProfile.FIELDTAPE ? 1 : -1)))
                .putFloat((float)(p.grain * s.grain * (1.0 + 0.05 * Math.max(0.0, s.grain - 1.0))));
            b.putFloat((float)(p.chromatic * s.optics)).putFloat((float)exposure).putFloat(s.colorGrade && !external ? 1.0F : 0.0F).putFloat(0.0F);
            b.putFloat(r.event.type()).putFloat((float)r.event.strength()).putFloat((float)r.event.seed()).putFloat((float)(0.095 * s.frameRoundness));
            float sampling = sensor && external ? -1.0F : (s.antiAliasing ? (scaled ? 2 : 1) : 0.0F);
            b.putFloat(width).putFloat(height).putFloat((float)s.darkening).putFloat(sampling);
            b.putFloat(!sensor ? (float)(Compat.clamp(opticalMotion.roll(), -4.0, 4.0) * 1.6E-4) : (s.colorGrade && !external ? 1 : 0));
            b.putFloat(sensor ? (float)r.burning : (float)(Compat.clamp(opticalMotion.pitch(), -4.0, 4.0) * 1.2E-4));
            b.putFloat(sensor ? (float)wb : (float)shift.x()).putFloat(sensor ? (s.lowLightSensor ? (float)r.sensor.darkness : 0.0F) : (float)shift.y());
            SolarLens.write(b);
            b.flip();
            upload(lensUbo, 1, b);
            if (sensor && s.colorGrade && !external) {
                ByteBuffer photo = stack.malloc(32);
                photo.putFloat((float)exposure).putFloat((float)(1.0 - wb)).putFloat((float)(1.0 + wb)).putFloat(0.0F);
                photo.putFloat((float)Math.pow(exposure, 0.4166666666666667))
                    .putFloat((float)Math.pow(1.0 - wb, 0.4166666666666667))
                    .putFloat((float)Math.pow(1.0 + wb, 0.4166666666666667))
                    .putFloat(0.0F);
                photo.flip();
                upload(photoUbo, 2, photo);
            }
        } catch (Throwable var19) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var18) {
                    var19.addSuppressed(var18);
                }
            }

            throw var19;
        }

        if (stack != null) {
            stack.close();
        }
    }

    private static void upload(int buffer, int binding, ByteBuffer bytes) {
        GL33C.glBindBuffer(35345, buffer);
        GL33C.glBufferData(35345, bytes, 35040);
        GL33C.glBindBufferBase(35345, binding, buffer);
    }

    private static void meter(RenderTarget main) {
        long now = System.nanoTime();
        if (fence != 0L && GL33C.glClientWaitSync(fence, 0, 0L) != 37147) {
            GL33C.glBindBuffer(35051, pbo);
            ByteBuffer bytes = GL33C.glMapBufferRange(35051, 0L, 768L, 1);
            if (bytes != null) {
                int[] image = new int[192];

                for (int i = 0; i < 192; i++) {
                    image[i] = 0xFF000000 | (bytes.get(i * 4) & 255) << 16 | (bytes.get(i * 4 + 1) & 255) << 8 | bytes.get(i * 4 + 2) & 255;
                }

                FieldLens.RIG.sensor.accept(SensorModel.measure(image, 16, 12));
                meterSamples++;
                GL33C.glUnmapBuffer(35051);
            }

            GL33C.glDeleteSync(fence);
            fence = 0L;
            GL33C.glBindBuffer(35051, 0);
        }

        if (now >= nextMeter) {
            boolean wet = (FieldLens.settings().waterDrops || FieldLens.settings().condensation > 0.0) && FieldLens.RIG.wet.visible();
            nextMeter = now + (wet ? 33333333 : 180000000);
            meter = target(meter, 16, 12, false);
            draw("meter", main.getColorTextureId(), 0, 0, meter.fbo, 16, 12);
            if (fence == 0L && now >= nextRead) {
                nextRead = now + 180000000L;
                GL33C.glBindBuffer(35051, pbo);
                GL33C.glBufferData(35051, 768L, 35041);
                GL33C.glPixelStorei(3333, 1);
                GL33C.glReadPixels(0, 0, 16, 12, 6408, 5121, 0L);
                fence = GL33C.glFenceSync(37143, 0);
                GL33C.glBindBuffer(35051, 0);
            }
        }
    }

    private static void draw(String name, int source, int glowTexture, int environment, int fbo, int width, int height) {
        int program = programs.computeIfAbsent(name, LensRenderer::program);
        GL33C.glBindFramebuffer(36160, fbo);
        GL33C.glViewport(0, 0, width, height);
        GL33C.glDisable(3042);
        GL33C.glDisable(2929);
        GL33C.glDisable(2884);
        GL33C.glDisable(3089);
        GL33C.glDisable(36281);
        GL33C.glDisable(2960);
        GL33C.glDisable(3058);
        if (name.equals("scope_restore")) {
            GL33C.glDisable(3024);
        }

        GL33C.glDepthMask(false);
        GL33C.glColorMask(true, true, true, true);
        GL33C.glUseProgram(program);
        GL33C.glBindVertexArray(vao);
        int[] locations = samplerLocations.get(program);
        if (name.equals("lens_external")) {
            bind(locations[3], 3, ((RenderTargetAccessor)Minecraft.getInstance().getMainRenderTarget()).bodycam$depth());
            boolean activeAperture = externalMaskReady && externalMagnifiedAperture;
            boolean activeNative = externalNativeBackground > 0 && externalMagnifiedAperture;
            bind(locations[4], 4, activeAperture ? externalMask.image.color : 0);
            GL33C.glUniform1f(locations[5], activeAperture ? 1.0F : 0.0F);
            GL33C.glUniform1f(locations[6], ShaderCompatibility.shaderPackActive() ? 0.56F : 0.995F);
            GL33C.glUniform1f(locations[7], activeNative ? 1.0F : 0.0F);
            GL33C.glUniform1f(locations[8], externalMagnifiedAperture ? 1.0F : 0.0F);
        }

        bind(locations[0], 0, source);
        bind(locations[1], 1, glowTexture);
        bind(locations[2], 2, environment);
        if (name.equals("lens") && FieldLens.settings().antiAliasing) {
            GL33C.glBindSampler(0, opticalSampler);
        }

        GL33C.glDrawArrays(4, 0, 3);
    }

    private static void renderExternalWorld() {
        externalWorldPending = false;
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();

        try (LensRenderer.State state = new LensRenderer.State()) {
            initialize();
            if (externalScene == null || externalScene.width != main.width || externalScene.height != main.height) {
                if (externalScene != null) {
                    externalScene.close();
                }

                externalScene = new LensRenderer.Target(main.width, main.height, false, 34842);
            }

            scratch = target(scratch, main.width, main.height, false);
            blit(main.frameBufferId, externalScene.fbo, main.width, main.height, main.width, main.height);
            externalReady = true;
            externalMagnifiedAperture = ScopePassBridge.magnifiedPassAllowed();
            if (externalMaskReady && externalNativeBackground == 0 && externalMagnifiedAperture) {
                if (apertureTiles == null) {
                    apertureTiles = new LensRenderer.Target(32, 18, false, 34836);
                }

                if (apertureBounds == null) {
                    apertureBounds = new LensRenderer.Target(1, 1, false, 34836);
                }

                draw("scope_bounds_seed", externalMask.image.color, 0, 0, apertureTiles.fbo, 32, 18);
                draw("scope_bounds_reduce", apertureTiles.color, 0, 0, apertureBounds.fbo, 1, 1);
            }

            uploadLens(false, main.width, main.height, false);
            draw(
                "lens_external",
                externalBackground.color,
                externalScene.color,
                externalNativeBackground > 0 && externalMagnifiedAperture
                    ? externalNativeBackground
                    : (externalMaskReady && externalMagnifiedAperture ? apertureBounds.color : 0),
                main.frameBufferId,
                main.width,
                main.height
            );
            geometryRendered = true;
            geometryFrames++;
            unavailable = false;
            meter(main);
            renderWetLens(main, false);
        } catch (RuntimeException var6) {
            fail(var6);
        }

        main.bindWrite(true);
    }

    public static void externalBackgroundFromScope(int texture) {
        if (texture > 0 && ScopePassBridge.installed() && canRender() && ScopePassBridge.acceptsAperture(ExternalScopeMask.currentReference())) {
            externalNativeBackground = texture;
            externalBackgroundFrames++;
        }
    }

    public static void captureExternalScope() {
        if (FieldLens.active() && FieldLens.settings().postProcessing) {
            captureExternalScope(ExternalScopeMask.currentReference());
        }
    }

    public static void captureExternalScope(int reference) {
        if (ScopePassBridge.acceptsAperture(reference) && ScopePassBridge.installed() && canRender() && ExternalScopeMask.valid(reference)) {
            int[] viewport = new int[4];
            GL33C.glGetIntegerv(2978, viewport);
            int source = GL33C.glGetInteger(36006);
            RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
            if (source != 0 && viewport[0] == 0 && viewport[1] == 0 && viewport[2] == main.width && viewport[3] == main.height) {
                if (GL33C.glGetFramebufferAttachmentParameteri(36009, 36128, 36048) != 0) {
                    if (GL33C.glGetFramebufferAttachmentParameteri(36009, 36128, 33303) != 0) {
                        int depthBits = GL33C.glGetFramebufferAttachmentParameteri(36009, 36096, 36048) == 0
                            ? 0
                            : GL33C.glGetFramebufferAttachmentParameteri(36009, 36096, 33302);
                        int format = depthBits > 24 ? '貭' : '裰';

                        try (LensRenderer.State state = new LensRenderer.State()) {
                            initialize();
                            if (externalMask == null
                                || externalMask.image.width != main.width
                                || externalMask.image.height != main.height
                                || externalMask.format != format) {
                                if (externalMask != null) {
                                    externalMask.close();
                                    externalMask = null;
                                }

                                externalMask = new LensRenderer.OpticMask(main.width, main.height, format);
                                externalMaskReady = false;
                            }

                            GL33C.glDisable(3089);
                            GL33C.glDisable(36281);
                            GL33C.glBindFramebuffer(36008, source);
                            GL33C.glBindFramebuffer(36009, externalMask.image.fbo);
                            GL33C.glBlitFramebuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, 1024, 9728);
                            GL33C.glViewport(0, 0, main.width, main.height);
                            GL33C.glColorMask(true, true, true, true);
                            MemoryStack stack = MemoryStack.stackPush();

                            try {
                                GL33C.glClearBufferfv(6144, 0, stack.floats(0.0F, 0.0F, 0.0F, 0.0F));
                            } catch (Throwable var14) {
                                if (stack != null) {
                                    try {
                                        stack.close();
                                    } catch (Throwable var12) {
                                        var14.addSuppressed(var12);
                                    }
                                }

                                throw var14;
                            }

                            if (stack != null) {
                                stack.close();
                            }

                            try (ExternalScopeMask aperture = new ExternalScopeMask(reference)) {
                                int program = programs.computeIfAbsent("scope_mask", LensRenderer::program);
                                GL33C.glDisable(3042);
                                GL33C.glDisable(2929);
                                GL33C.glDisable(2884);
                                GL33C.glDisable(3058);
                                GL33C.glDepthMask(false);
                                GL33C.glUseProgram(program);
                                GL33C.glBindVertexArray(vao);
                                GL33C.glDrawArrays(4, 0, 3);
                            }

                            externalMaskReady = true;
                            externalCleanFrames++;
                        } catch (RuntimeException var16) {
                            fail(var16);
                        }
                    }
                }
            }
        }
    }

    public static void cleanScope() {
        if (canRender() && scopeReady && scopeScene != null && WeaponDynamicsBridge.cleanScope() && ScopeStencil.apertureActive()) {
            try (
                LensRenderer.State state = new LensRenderer.State();
                ScopeStencil aperture = new ScopeStencil();
            ) {
                int program = programs.computeIfAbsent("scope_clean", LensRenderer::program);
                GL33C.glDisable(3042);
                GL33C.glDisable(2929);
                GL33C.glDisable(2884);
                GL33C.glDisable(3089);
                GL33C.glDisable(36281);
                GL33C.glDepthMask(false);
                GL33C.glColorMask(true, true, true, false);
                GL33C.glUseProgram(program);
                GL33C.glBindVertexArray(vao);
                bind(samplerLocations.get(program)[0], 0, scopeScene.color);
                GL33C.glDrawArrays(4, 0, 3);
                cleanScopeFrames++;
            }
        }
    }

    private static void prepareFilter(int source) {
        GL33C.glActiveTexture(33984);
        GL33C.glBindTexture(3553, source);
        GL33C.glTexParameteri(3553, 33085, 5);
        GL33C.glGenerateMipmap(3553);
        if (opticalSampler == 0) {
            opticalSampler = GL33C.glGenSamplers();
            GL33C.glSamplerParameteri(opticalSampler, 10241, 9987);
            GL33C.glSamplerParameteri(opticalSampler, 10240, 9729);
            GL33C.glSamplerParameteri(opticalSampler, 10242, 33071);
            GL33C.glSamplerParameteri(opticalSampler, 10243, 33071);
            GLCapabilities caps = GL.getCapabilities();
            if (caps.GL_EXT_texture_filter_anisotropic || caps.GL_ARB_texture_filter_anisotropic) {
                GL33C.glSamplerParameterf(opticalSampler, 34046, Math.min(4.0F, GL33C.glGetFloat(34047)));
            }
        }
    }

    private static boolean samplers() {
        return GL.getCapabilities().OpenGL33 || GL.getCapabilities().GL_ARB_sampler_objects;
    }

    private static void bind(int location, int unit, int texture) {
        GL33C.glActiveTexture(33984 + unit);
        GL33C.glBindTexture(3553, texture);
        if (samplers()) {
            GL33C.glBindSampler(unit, 0);
        }

        GL33C.glUniform1i(location, unit);
    }

    private static int program(String name) {
        int vertex = shader(
            35633, "#version 150\nout vec2 texCoord;void main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);texCoord=p;gl_Position=vec4(p*2.0-1.0,0,1);}"
        );
        int fragment = 0;
        int program = GL33C.glCreateProgram();

        int var17;
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(Res.id("fieldlens", "shaders/post/" + name + ".fsh"))) {
            fragment = shader(35632, new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            GL33C.glAttachShader(program, vertex);
            GL33C.glAttachShader(program, fragment);
            GL33C.glLinkProgram(program);
            if (GL33C.glGetProgrami(program, 35714) == 0) {
                throw new IllegalStateException(name + ": " + GL33C.glGetProgramInfoLog(program));
            }

            String[] blocks = new String[]{"LensConfig", "BodyPhoto", "WetConfig", "RunoffConfig"};

            for (int i = 0; i < blocks.length; i++) {
                int index = GL33C.glGetUniformBlockIndex(program, blocks[i]);
                if (index != -1) {
                    GL33C.glUniformBlockBinding(program, index, i + 1);
                }
            }

            samplerLocations.put(
                program,
                new int[]{
                    GL33C.glGetUniformLocation(program, "InSampler"),
                    GL33C.glGetUniformLocation(program, "GlowSampler"),
                    GL33C.glGetUniformLocation(program, "EnvironmentSampler"),
                    GL33C.glGetUniformLocation(program, "DepthSampler"),
                    GL33C.glGetUniformLocation(program, "OpticSampler"),
                    GL33C.glGetUniformLocation(program, "MaskReady"),
                    GL33C.glGetUniformLocation(program, "DepthCutoff"),
                    GL33C.glGetUniformLocation(program, "NativeBackground"),
                    GL33C.glGetUniformLocation(program, "MagnifiedAperture")
                }
            );
            var17 = program;
        } catch (Exception var15) {
            GL33C.glDeleteProgram(program);
            throw new IllegalStateException("Bodycam shader " + name, var15);
        } finally {
            GL33C.glDeleteShader(vertex);
            if (fragment != 0) {
                GL33C.glDeleteShader(fragment);
            }
        }

        return var17;
    }

    private static int shader(int type, String source) {
        int id = GL33C.glCreateShader(type);
        GL33C.glShaderSource(id, source);
        GL33C.glCompileShader(id);
        if (GL33C.glGetShaderi(id, 35713) == 0) {
            String message = GL33C.glGetShaderInfoLog(id);
            GL33C.glDeleteShader(id);
            throw new IllegalStateException(message);
        } else {
            return id;
        }
    }

    private static LensRenderer.Target target(LensRenderer.Target previous, int width, int height, boolean depth) {
        if (previous != null && previous.width == width && previous.height == height) {
            return previous;
        } else {
            if (previous != null) {
                previous.close();
            }

            return new LensRenderer.Target(width, height, depth);
        }
    }

    private static void clearWorld() {
        MemoryStack stack = MemoryStack.stackPush();

        try {
            FloatBuffer color = stack.mallocFloat(4);
            ByteBuffer mask = stack.malloc(4);
            GL33C.glGetFloatv(3106, color);
            GL33C.glGetBooleanv(3107, mask);
            boolean depth = GL33C.glGetBoolean(2930);
            boolean scissor = GL33C.glIsEnabled(3089);
            GL33C.glBindFramebuffer(36160, world.fbo);

            try {
                GL33C.glDisable(3089);
                GL33C.glColorMask(true, true, true, true);
                GL33C.glDepthMask(true);
                GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                GL33C.glClear(16640);
            } finally {
                if (scissor) {
                    GL33C.glEnable(3089);
                }

                GL33C.glDepthMask(depth);
                GL33C.glColorMask(mask.get(0) != 0, mask.get(1) != 0, mask.get(2) != 0, mask.get(3) != 0);
                GL33C.glClearColor(color.get(0), color.get(1), color.get(2), color.get(3));
            }
        } catch (Throwable var11) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var9) {
                    var11.addSuppressed(var9);
                }
            }

            throw var11;
        }

        if (stack != null) {
            stack.close();
        }
    }

    private static void blit(int from, int to, int sw, int sh, int dw, int dh) {
        boolean scissor = GL33C.glIsEnabled(3089);
        boolean srgb = GL33C.glIsEnabled(36281);
        GL33C.glDisable(3089);
        GL33C.glDisable(36281);
        GL33C.glBindFramebuffer(36008, from);
        GL33C.glBindFramebuffer(36009, to);
        GL33C.glBlitFramebuffer(0, 0, sw, sh, 0, 0, dw, dh, 16384, sw == dw && sh == dh ? 9728 : 9729);
        if (scissor) {
            GL33C.glEnable(3089);
        }

        if (srgb) {
            GL33C.glEnable(36281);
        }
    }

    private static void fail(Exception e) {
        if (!unavailable) {
            FieldLens.LOG.warn("Bodycam optical pass failed", e);
        }

        unavailable = true;
        retryAfter = System.nanoTime() + 10000000000L;
    }

    private static void releaseTargets() {
        externalNativeBackground = 0;
        if (apertureTiles != null) {
            apertureTiles.close();
            apertureTiles = null;
        }

        if (apertureBounds != null) {
            apertureBounds.close();
            apertureBounds = null;
        }

        if (externalMask != null) {
            externalMask.close();
            externalMask = null;
        }

        externalWorldPending = false;
        externalMaskReady = false;
        if (externalScene != null) {
            externalScene.close();
            externalScene = null;
        }

        if (externalBackground != null) {
            externalBackground.close();
            externalBackground = null;
        }

        externalCompositeDone = false;
        externalSensorPending = false;
        externalReady = false;
        if (scopeScene != null) {
            scopeScene.close();
            scopeScene = null;
        }

        scopeReady = false;
        if (world != null) {
            world.close();
            world = null;
        }

        if (scratch != null) {
            scratch.close();
            scratch = null;
        }

        if (glow != null) {
            glow.close();
            glow = null;
        }

        if (meter != null) {
            meter.close();
            meter = null;
        }

        if (fence != 0L) {
            GL33C.glDeleteSync(fence);
            fence = 0L;
        }

        nextMeter = 0L;
        nextRead = 0L;
    }

    public static void close() {
        WeaponDynamicsBridge.closeLight();
        if (opticalSampler != 0) {
            GL33C.glDeleteSamplers(opticalSampler);
        }

        opticalSampler = 0;
        restoreMain();

        for (int id : programs.values()) {
            GL33C.glDeleteProgram(id);
        }

        programs.clear();
        samplerLocations.clear();
        maxTextureSize = 0;
        releaseTargets();
        outlineHeight = 0;
        outlineWidth = 0;
        idleSince = 0L;
        if (fence != 0L) {
            GL33C.glDeleteSync(fence);
        }

        fence = 0L;

        for (int id : new int[]{lensUbo, photoUbo, wetUbo, runoffUbo, pbo}) {
            if (id != 0) {
                GL33C.glDeleteBuffers(id);
            }
        }

        if (vao != 0) {
            GL33C.glDeleteVertexArrays(vao);
        }

        pbo = 0;
        runoffUbo = 0;
        wetUbo = 0;
        photoUbo = 0;
        lensUbo = 0;
        vao = 0;
        retryAfter = 0L;
        nextMeter = 0L;
        nextRead = 0L;
        unavailable = false;
    }

    private static final class OpticMask implements AutoCloseable {
        final LensRenderer.Target image;
        final int stencil;
        final int format;

        OpticMask(int width, int height, int format) {
            this.format = format;
            this.image = new LensRenderer.Target(width, height, false);
            this.stencil = GL33C.glGenRenderbuffers();
            int previous = GL33C.glGetInteger(36007);

            try {
                GL33C.glBindRenderbuffer(36161, this.stencil);
                GL33C.glRenderbufferStorage(36161, format, width, height);
                GL33C.glFramebufferRenderbuffer(36160, 33306, 36161, this.stencil);
                if (GL33C.glCheckFramebufferStatus(36160) != 36053) {
                    throw new IllegalStateException("Incomplete optic mask target");
                }
            } catch (RuntimeException var9) {
                this.close();
                throw var9;
            } finally {
                GL33C.glBindRenderbuffer(36161, previous);
            }
        }

        @Override
        public void close() {
            this.image.close();
            GL33C.glDeleteRenderbuffers(this.stencil);
        }
    }

    private record Snapshot(int fbo, int color, int depth, int width, int height, int viewWidth, int viewHeight) {
        Snapshot(RenderTarget t) {
            this(t.frameBufferId, t.getColorTextureId(), ((RenderTargetAccessor)t).bodycam$depth(), t.width, t.height, t.viewWidth, t.viewHeight);
        }

        void restore(RenderTarget t) {
            t.frameBufferId = this.fbo;
            t.width = this.width;
            t.height = this.height;
            t.viewWidth = this.viewWidth;
            t.viewHeight = this.viewHeight;
            ((RenderTargetAccessor)t).bodycam$color(this.color);
            ((RenderTargetAccessor)t).bodycam$depth(this.depth);
        }
    }

    private static final class State implements AutoCloseable {
        final boolean syncNative = ScopePassBridge.installed();
        final int srcRgb = this.syncNative ? GL33C.glGetInteger(32969) : 1;
        final int dstRgb = this.syncNative ? GL33C.glGetInteger(32968) : 0;
        final int srcAlpha = this.syncNative ? GL33C.glGetInteger(32971) : 1;
        final int dstAlpha = this.syncNative ? GL33C.glGetInteger(32970) : 0;
        final int program = GL33C.glGetInteger(35725);
        final int vao = GL33C.glGetInteger(34229);
        final int active = GL33C.glGetInteger(34016);
        final int read = GL33C.glGetInteger(36010);
        final int draw = GL33C.glGetInteger(36006);
        final int ubo = GL33C.glGetInteger(35368);
        final int pack = GL33C.glGetInteger(35053);
        final int align = GL33C.glGetInteger(3333);
        final int[] viewport = new int[4];
        final int[] textures = new int[5];
        final int[] ubos = new int[4];
        final int[] samplers = new int[5];
        final long[] uboStarts = new long[4];
        final long[] uboSizes = new long[4];
        final float[] clearColor = new float[4];
        final boolean dither = GL33C.glIsEnabled(3024);
        final boolean blend = GL33C.glIsEnabled(3042);
        final boolean depth = GL33C.glIsEnabled(2929);
        final boolean cull = GL33C.glIsEnabled(2884);
        final boolean scissor = GL33C.glIsEnabled(3089);
        final boolean srgb = GL33C.glIsEnabled(36281);
        final boolean stencil = GL33C.glIsEnabled(2960);
        final boolean logic = GL33C.glIsEnabled(3058);
        final boolean depthMask = GL33C.glGetBoolean(2930);
        final MemoryStack stack = MemoryStack.stackPush();
        final ByteBuffer colorMask = this.stack.malloc(4);

        State() {
            GL33C.glGetIntegerv(2978, this.viewport);
            GL33C.glGetFloatv(3106, this.clearColor);
            GL33C.glGetBooleanv(3107, this.colorMask);

            for (int i = 0; i < 5; i++) {
                GL33C.glActiveTexture(33984 + i);
                this.textures[i] = GL33C.glGetInteger(32873);
                this.samplers[i] = LensRenderer.samplers() ? GL33C.glGetIntegeri(35097, i) : 0;
                if (i < 4) {
                    this.ubos[i] = GL33C.glGetIntegeri(35368, i + 1);
                    if (this.ubos[i] != 0) {
                        this.uboStarts[i] = GL33C.glGetInteger64i(35369, i + 1);
                        this.uboSizes[i] = GL33C.glGetInteger64i(35370, i + 1);
                    }
                }
            }

            GL33C.glActiveTexture(this.active);
        }

        @Override
        public void close() {
            try {
                GL33C.glUseProgram(this.program);
                GL33C.glBindVertexArray(this.vao);
                boolean sync = this.syncNative;
                if (sync) {
                    GlStateManager._glUseProgram(this.program);
                }

                for (int i = 0; i < 5; i++) {
                    GL33C.glActiveTexture(33984 + i);
                    GL33C.glBindTexture(3553, this.textures[i]);
                    if (sync) {
                        GlStateManager._activeTexture(33984 + i);
                        GlStateManager._bindTexture(0);
                        GlStateManager._bindTexture(this.textures[i]);
                    }

                    if (LensRenderer.samplers()) {
                        GL33C.glBindSampler(i, this.samplers[i]);
                    }

                    if (i < 4) {
                        if (this.ubos[i] != 0 && this.uboSizes[i] > 0L) {
                            GL33C.glBindBufferRange(35345, i + 1, this.ubos[i], this.uboStarts[i], this.uboSizes[i]);
                        } else {
                            GL33C.glBindBufferBase(35345, i + 1, this.ubos[i]);
                        }
                    }
                }

                GL33C.glActiveTexture(this.active);
                if (sync) {
                    GlStateManager._activeTexture(this.active);
                }

                GL33C.glBindBuffer(35345, this.ubo);
                GL33C.glBindBuffer(35051, this.pack);
                GL33C.glPixelStorei(3333, this.align);
                if (sync) {
                    GlStateManager._glBindFramebuffer(36008, this.read);
                    GlStateManager._glBindFramebuffer(36009, this.draw);
                } else {
                    GL33C.glBindFramebuffer(36008, this.read);
                    GL33C.glBindFramebuffer(36009, this.draw);
                }

                GL33C.glViewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
                set(3042, this.blend);
                set(2929, this.depth);
                set(2884, this.cull);
                set(3089, this.scissor);
                set(36281, this.srgb);
                set(2960, this.stencil);
                set(3058, this.logic);
                set(3024, this.dither);
                GL33C.glDepthMask(this.depthMask);
                GL33C.glClearColor(this.clearColor[0], this.clearColor[1], this.clearColor[2], this.clearColor[3]);
                GL33C.glColorMask(this.colorMask.get(0) != 0, this.colorMask.get(1) != 0, this.colorMask.get(2) != 0, this.colorMask.get(3) != 0);
                if (sync) {
                    this.syncCachedFlags();
                }

                if (Boolean.getBoolean("bodycam.verifyGlState")) {
                    this.validate();
                }
            } finally {
                this.stack.close();
            }
        }

        private void syncCachedFlags() {
            GlStateManager._blendFuncSeparate(1, 0, 1, 0);
            GlStateManager._blendFuncSeparate(this.srcRgb, this.dstRgb, this.srcAlpha, this.dstAlpha);
            if (this.blend) {
                GlStateManager._disableBlend();
                GlStateManager._enableBlend();
            } else {
                GlStateManager._enableBlend();
                GlStateManager._disableBlend();
            }

            if (this.depth) {
                GlStateManager._disableDepthTest();
                GlStateManager._enableDepthTest();
            } else {
                GlStateManager._enableDepthTest();
                GlStateManager._disableDepthTest();
            }

            if (this.cull) {
                GlStateManager._disableCull();
                GlStateManager._enableCull();
            } else {
                GlStateManager._enableCull();
                GlStateManager._disableCull();
            }

            if (this.scissor) {
                GlStateManager._disableScissorTest();
                GlStateManager._enableScissorTest();
            } else {
                GlStateManager._enableScissorTest();
                GlStateManager._disableScissorTest();
            }

            if (this.logic) {
                GlStateManager._disableColorLogicOp();
                GlStateManager._enableColorLogicOp();
            } else {
                GlStateManager._enableColorLogicOp();
                GlStateManager._disableColorLogicOp();
            }

            GlStateManager._depthMask(!this.depthMask);
            GlStateManager._depthMask(this.depthMask);
            boolean r = this.colorMask.get(0) != 0;
            boolean g = this.colorMask.get(1) != 0;
            boolean b = this.colorMask.get(2) != 0;
            boolean a = this.colorMask.get(3) != 0;
            GlStateManager._colorMask(!r, !g, !b, !a);
            GlStateManager._colorMask(r, g, b, a);
        }

        private void validate() {
            if (GL33C.glGetInteger(35725) == this.program
                && GL33C.glGetInteger(34229) == this.vao
                && GL33C.glGetInteger(36010) == this.read
                && GL33C.glGetInteger(36006) == this.draw
                && GL33C.glGetInteger(34016) == this.active
                && GL33C.glGetBoolean(2930) == this.depthMask
                && GL33C.glIsEnabled(3042) == this.blend
                && GL33C.glIsEnabled(2929) == this.depth
                && GL33C.glIsEnabled(2884) == this.cull
                && GL33C.glIsEnabled(3089) == this.scissor
                && GL33C.glIsEnabled(36281) == this.srgb
                && GL33C.glIsEnabled(2960) == this.stencil
                && GL33C.glIsEnabled(3058) == this.logic
                && GL33C.glIsEnabled(3024) == this.dither) {
                int[] actual = new int[4];
                GL33C.glGetIntegerv(2978, actual);
                if (!Arrays.equals(actual, this.viewport)) {
                    throw new IllegalStateException("Camera pass leaked viewport");
                }
            } else {
                throw new IllegalStateException("Camera pass leaked OpenGL state");
            }
        }

        private static void set(int flag, boolean enabled) {
            if (enabled) {
                GL33C.glEnable(flag);
            } else {
                GL33C.glDisable(flag);
            }
        }
    }

    private static final class Target implements AutoCloseable {
        final int fbo;
        final int color;
        final int depth;
        final int width;
        final int height;

        Target(int width, int height, boolean useDepth) {
            this(width, height, useDepth, 32856);
        }

        Target(int width, int height, boolean useDepth, int colorFormat) {
            if (width >= 1 && height >= 1 && width <= GL33C.glGetInteger(3379) && height <= GL33C.glGetInteger(3379)) {
                this.width = width;
                this.height = height;
                this.fbo = GL33C.glGenFramebuffers();
                this.color = GL33C.glGenTextures();
                this.depth = useDepth ? GL33C.glGenTextures() : 0;
                GL33C.glActiveTexture(33984);
                GL33C.glBindTexture(3553, this.color);
                parameters();
                GL33C.glTexImage2D(3553, 0, colorFormat, width, height, 0, 6408, 5121, (ByteBuffer)null);
                GL33C.glBindFramebuffer(36160, this.fbo);
                GL33C.glFramebufferTexture2D(36160, 36064, 3553, this.color, 0);
                if (useDepth) {
                    GL33C.glBindTexture(3553, this.depth);
                    parameters();
                    GL33C.glTexImage2D(3553, 0, 35056, width, height, 0, 34041, 34042, (ByteBuffer)null);
                    GL33C.glFramebufferTexture2D(36160, 33306, 3553, this.depth, 0);
                }

                if (GL33C.glCheckFramebufferStatus(36160) != 36053) {
                    this.close();
                    throw new IllegalStateException("Incomplete camera target");
                }
            } else {
                throw new IllegalStateException("Invalid camera target size");
            }
        }

        private static void parameters() {
            GL33C.glTexParameteri(3553, 10241, 9729);
            GL33C.glTexParameteri(3553, 10240, 9729);
            GL33C.glTexParameteri(3553, 10242, 33071);
            GL33C.glTexParameteri(3553, 10243, 33071);
        }

        @Override
        public void close() {
            GL33C.glDeleteFramebuffers(this.fbo);
            GlStateManager._deleteTexture(this.color);
            if (this.depth != 0) {
                GlStateManager._deleteTexture(this.depth);
            }
        }
    }
}
