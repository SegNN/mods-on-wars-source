package dev.fieldlens.weapon;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import dev.fieldlens.FieldLens;
import dev.fieldlens.LensRenderer;
import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class ScopeOnlyZoom {
    private static final MethodHandle CLEAN = OptionalStaticCall.findVoid(LensRenderer.class, "cleanScope");
    private static int program;
    private static int vao;
    private static int texture;
    private static int width;
    private static int height;
    private static int format;
    private static int sceneLocation;
    private static int displayLocation;
    private static int sourceLocation;
    private static int zoomLocation;
    private static int aaLocation;
    private static boolean failed;
    private static double zoom = 1.0;
    private static double outerBase = 70.0;
    private static boolean worldOwned;
    private static float handFov;
    private static boolean handReady;
    private static long seenFrame = -1L;
    private static int seenCount;
    private static final long[] seen = new long[32];
    public static int zoomedFrames;

    public static boolean ownsWorld(boolean configured, float partial, double fov) {
        Minecraft mc = Minecraft.getInstance();
        if (!configured) {
            return false;
        } else {
            worldOwned = false;
            if (!ScopeOverhaulCompat.installed()
                && CLEAN != null
                && !failed
                && mc.player != null
                && FieldLens.active()
                && LensRenderer.canRender()
                && !GunViewState.customizing()) {
                ItemStack stack = mc.player.getMainHandItem();
                IGun gun = IGun.getIGunOrNull(stack);
                if (gun == null) {
                    zoom = 1.0;
                    return false;
                } else {
                    ResourceLocation scope = gun.getAttachmentId(stack, AttachmentType.SCOPE);
                    if (DefaultAssets.isEmptyAttachmentId(scope)) {
                        scope = gun.getBuiltInAttachmentId(stack, AttachmentType.SCOPE);
                    }

                    if (DefaultAssets.isEmptyAttachmentId(scope)) {
                        zoom = 1.0;
                        return false;
                    } else {
                        if (!mc.isPaused()) {
                            zoom = ScopeZoomPolicy.magnification(
                                gun.getAimingZoom(stack),
                                GunPresentation.renderAds(IClientPlayerGunOperator.fromLocalPlayer(mc.player).getClientAimingProgress(partial))
                            );
                        }

                        worldOwned = true;
                        outerBase = fov;
                        return true;
                    }
                }
            } else {
                zoom = 1.0;
                return false;
            }
        }
    }

    public static void outerFov(CallbackInfoReturnable<Double> result, boolean world) {
        if (world && worldOwned && FieldLens.active()) {
            double fov = ScopeZoomPolicy.outerFov(
                outerBase, (Integer)Minecraft.getInstance().options.fov().get(), FieldLens.profile().fovBonus, FieldLens.settings().wideAngle
            );
            result.setReturnValue(fov);
            FieldLens.RIG.opticalFov = fov;
        }
    }

    public static boolean freezeHand(ComputeFov event) {
        if (event.usedConfiguredFov() || !FieldLens.active() || !TaczCompatibility.holdingGun()) {
            return false;
        } else if (Minecraft.getInstance().isPaused() && handReady) {
            event.setFOV(handFov);
            return true;
        } else {
            return false;
        }
    }

    public static void rememberHand(ComputeFov event) {
        if (!event.usedConfiguredFov() && !Minecraft.getInstance().isPaused()) {
            handFov = (float)event.getFOV();
            handReady = true;
        }
    }

    private static void cleanNative() {
        if (!ScopeOverhaulCompat.installed() && CLEAN != null && !failed) {
            try (OpticStencil aperture = new OpticStencil()) {
                CLEAN.invokeExact();
            } catch (Throwable var5) {
                if (!failed) {
                    FieldLens.LOG.warn("Core optic cleaner unavailable; retaining native scope zoom", var5);
                }

                failed = true;
                zoom = 1.0;
                worldOwned = false;
            }
        }
    }

    public static void cleanGlass() {
        if (LensRenderer.canRender()
            && TaczCompatibility.holdingGun()
            && OpticStencil.apertureActive()
            && ScopeZoomPolicy.lensReference(GL33C.glGetInteger(2967) & GL33C.glGetInteger(2963))) {
            cleanNative();
        }
    }

    public static void cleanAndZoom() {
        renderGlass(true);
    }

    public static void zoomGlass() {
        renderGlass(false);
    }

    private static void renderGlass(boolean clean) {
        if (!ScopeOverhaulCompat.installed() && LensRenderer.canRender()) {
            if (OpticStencil.apertureActive() && ScopeZoomPolicy.lensReference(GL33C.glGetInteger(2967) & GL33C.glGetInteger(2963))) {
                if (FieldLens.active() && TaczCompatibility.holdingGun()) {
                    long frame = ExperimentalAim.frameId();
                    if (seenFrame != frame) {
                        seenFrame = frame;
                        seenCount = 0;
                    }

                    int fbo = GL33C.glGetInteger(36006);
                    long key = (long)fbo << 8 | GL33C.glGetInteger(2967) & 0xFF;

                    for (int i = 0; i < seenCount; i++) {
                        if (seen[i] == key) {
                            return;
                        }
                    }

                    if (seenCount < seen.length) {
                        seen[seenCount++] = key;
                    }

                    if (clean) {
                        cleanNative();
                    }

                    if (!failed && !(zoom <= 1.001) && fbo != 0) {
                        Vec3 aim = FieldLens.recordedAim();
                        Vec3 raw = FieldLens.project(FieldLens.RIG.aimPoint);
                        if (Double.isFinite(aim.x + aim.y + raw.x + raw.y)) {
                            try {
                                MemoryStack stack = MemoryStack.stackPush();

                                label283: {
                                    try (
                                        ScopeOnlyZoom.State state = new ScopeOnlyZoom.State(stack);
                                        OpticStencil aperture = new OpticStencil();
                                    ) {
                                        IntBuffer view = stack.mallocInt(4);
                                        GL33C.glGetIntegerv(2978, view);
                                        int w = view.get(2);
                                        int h = view.get(3);
                                        if (w > 0 && h > 0 && view.get(0) == 0 && view.get(1) == 0) {
                                            init();
                                            GL33C.glActiveTexture(33984);
                                            GL33C.glBindTexture(3553, texture);
                                            GL33C.glBindSampler(0, 0);
                                            int type = GL33C.glGetFramebufferAttachmentParameteri(36009, 36064, 33297) == 5126 ? '蠚' : '聘';
                                            if (width != w || height != h || format != type) {
                                                int unpack = GL33C.glGetInteger(35055);
                                                GL33C.glBindBuffer(35052, 0);

                                                try {
                                                    GL33C.glTexImage2D(3553, 0, type, w, h, 0, 6408, 5126, 0L);
                                                } finally {
                                                    GL33C.glBindBuffer(35052, unpack);
                                                }

                                                width = w;
                                                height = h;
                                                format = type;
                                            }

                                            GL33C.glBindFramebuffer(36008, fbo);
                                            GL33C.glReadBuffer(36064);
                                            GL33C.glCopyTexSubImage2D(3553, 0, 0, 0, 0, 0, w, h);
                                            GL33C.glUseProgram(program);
                                            GL33C.glBindVertexArray(vao);
                                            GL33C.glUniform1i(sceneLocation, 0);
                                            GL33C.glUniform1i(aaLocation, FieldLens.settings().antiAliasing ? 1 : 0);
                                            GL33C.glUniform2f(displayLocation, (float)(aim.x * 0.5 + 0.5), (float)(aim.y * 0.5 + 0.5));
                                            GL33C.glUniform2f(sourceLocation, (float)(raw.x * 0.5 + 0.5), (float)(raw.y * 0.5 + 0.5));
                                            GL33C.glUniform1f(zoomLocation, (float)zoom);
                                            GL33C.glDisable(3042);
                                            GL33C.glDisable(2929);
                                            GL33C.glDisable(2884);
                                            GL33C.glDisable(3089);
                                            GL33C.glDisable(36281);
                                            GL33C.glDisable(3058);
                                            GL33C.glDepthMask(false);
                                            GL33C.glColorMask(true, true, true, false);
                                            GL33C.glDrawArrays(4, 0, 3);
                                            zoomedFrames++;
                                            break label283;
                                        }
                                    } catch (Throwable var31) {
                                        if (stack != null) {
                                            try {
                                                stack.close();
                                            } catch (Throwable var25) {
                                                var31.addSuppressed(var25);
                                            }
                                        }

                                        throw var31;
                                    }

                                    if (stack != null) {
                                        stack.close();
                                    }

                                    return;
                                }

                                if (stack != null) {
                                    stack.close();
                                }
                            } catch (RuntimeException var32) {
                                failed = true;
                                FieldLens.LOG.warn("Optic-local zoom unavailable; retaining native TaCZ zoom", var32);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void init() {
        if (program == 0) {
            String source;
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(new ResourceLocation("bodycam_weapon_dynamics", "shaders/scope_zoom.fsh"))) {
                source = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException var6) {
                throw new IllegalStateException(var6);
            }

            int p = ShaderProgram.link(
                "#version 150\nout vec2 uv;void main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);uv=p;gl_Position=vec4(p*2.0-1.0,0,1);}", source
            );
            sceneLocation = GL33C.glGetUniformLocation(p, "Scene");
            displayLocation = GL33C.glGetUniformLocation(p, "DisplayAnchor");
            sourceLocation = GL33C.glGetUniformLocation(p, "SourceAnchor");
            zoomLocation = GL33C.glGetUniformLocation(p, "Zoom");
            aaLocation = GL33C.glGetUniformLocation(p, "Aa");
            program = p;
            vao = GL33C.glGenVertexArrays();
            texture = GL33C.glGenTextures();
            GL33C.glBindTexture(3553, texture);
            GL33C.glTexParameteri(3553, 10241, 9729);
            GL33C.glTexParameteri(3553, 10240, 9729);
            GL33C.glTexParameteri(3553, 10242, 33071);
            GL33C.glTexParameteri(3553, 10243, 33071);
        }
    }

    public static void close() {
        if (program != 0) {
            GL33C.glDeleteProgram(program);
        }

        if (vao != 0) {
            GL33C.glDeleteVertexArrays(vao);
        }

        if (texture != 0) {
            GL33C.glDeleteTextures(texture);
        }

        format = 0;
        height = 0;
        width = 0;
        texture = 0;
        vao = 0;
        program = 0;
        zoom = 1.0;
        worldOwned = false;
        handReady = false;
        failed = false;
        seenFrame = -1L;
        seenCount = 0;
    }

    private static final class State implements AutoCloseable {
        final int active = GL33C.glGetInteger(34016);
        final int program = GL33C.glGetInteger(35725);
        final int vao = GL33C.glGetInteger(34229);
        final int read = GL33C.glGetInteger(36010);
        final int readBuffer = GL33C.glGetInteger(3074);
        final int texture;
        final int sampler;
        final boolean depth = GL33C.glIsEnabled(2929);
        final boolean blend = GL33C.glIsEnabled(3042);
        final boolean cull = GL33C.glIsEnabled(2884);
        final boolean scissor = GL33C.glIsEnabled(3089);
        final boolean srgb = GL33C.glIsEnabled(36281);
        final boolean logic = GL33C.glIsEnabled(3058);
        final boolean depthMask = GL33C.glGetBoolean(2930);
        final ByteBuffer mask;

        State(MemoryStack stack) {
            this.mask = stack.malloc(4);
            GL33C.glGetBooleanv(3107, this.mask);
            GL33C.glActiveTexture(33984);
            this.texture = GL33C.glGetInteger(32873);
            this.sampler = GL33C.glGetInteger(35097);
        }

        private void enabled(int key, boolean value) {
            if (value) {
                GL33C.glEnable(key);
            } else {
                GL33C.glDisable(key);
            }
        }

        @Override
        public void close() {
            GL33C.glUseProgram(this.program);
            GL33C.glBindVertexArray(this.vao);
            GL33C.glActiveTexture(33984);
            GL33C.glBindTexture(3553, this.texture);
            GL33C.glBindSampler(0, this.sampler);
            GL33C.glActiveTexture(this.active);
            GL33C.glBindFramebuffer(36008, this.read);
            GL33C.glReadBuffer(this.readBuffer);
            this.enabled(2929, this.depth);
            this.enabled(3042, this.blend);
            this.enabled(2884, this.cull);
            this.enabled(3089, this.scissor);
            this.enabled(36281, this.srgb);
            this.enabled(3058, this.logic);
            GL33C.glDepthMask(this.depthMask);
            GL33C.glColorMask(this.mask.get(0) != 0, this.mask.get(1) != 0, this.mask.get(2) != 0, this.mask.get(3) != 0);
        }
    }
}
