package dev.fieldlens.weapon;

import dev.fieldlens.FieldLens;
import dev.fieldlens.LensRenderer;
import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;

public final class BuiltinFlashlight {
    public static int renderedFrames;
    public static int muzzleFrames;
    public static Vec3 lastDirection = Vec3.ZERO;
    private static int program;
    private static int vao;
    private static int fbo;
    private static int sampler;
    private static int attached;
    private static long retryAfter;
    private static long drawnFrame = Long.MIN_VALUE;
    private static BuiltinFlashlight.Uniforms uniforms;
    private static final BeamAdaptation exposure = new BeamAdaptation();
    private static long exposureNanos;
    private static long meterNanos;
    private static double receiver = Double.POSITIVE_INFINITY;
    private static final int[] previousScissor = new int[4];

    public static void invalidateTarget() {
        attached = 0;
    }

    public static boolean active() {
        return drawnFrame != NativeShaderLight.frameIndex()
            && System.nanoTime() >= retryAfter
            && !GunViewState.customizing()
            && (MuzzleLight.active() || !NativeShaderLight.ownsBeam() && FlashlightControl.enabled() && TaczLaserIntegration.worldLightEmitter() != null);
    }

    public static void render(int color, int depth, int width, int height) {
        if (color > 0 && GL33C.glIsTexture(color) && depth > 0 && GL33C.glIsTexture(depth)) {
            TaczLaserIntegration.Emitter beam = !NativeShaderLight.ownsBeam() && FlashlightControl.enabled() ? TaczLaserIntegration.worldLightEmitter() : null;
            boolean flashes = MuzzleLight.active();
            if (beam != null || flashes) {
                Minecraft mc = Minecraft.getInstance();
                Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
                long exposureNow = System.nanoTime();
                double exposureDt = exposureNanos == 0L ? 0.0 : (exposureNow - exposureNanos) / 1.0E9;
                exposureNanos = exposureNow;
                double adaptStrength = beam != null && mc.options.getCameraType().isFirstPerson() ? ExperimentalAim.config.beamAdaptation : 0.0;
                if (adaptStrength > 0.0 && exposureNow - meterNanos > 100000000L) {
                    meterNanos = exposureNow;
                    BlockHitResult hit = mc.level
                        .clip(new ClipContext(beam.origin(), beam.origin().add(beam.forward().scale(3.0)), Block.COLLIDER, Fluid.NONE, mc.player));
                    receiver = hit.getType() == Type.BLOCK ? beam.origin().distanceTo(hit.getLocation()) : Double.POSITIVE_INFINITY;
                }

                double nearAdaptation = exposure.update(receiver, adaptStrength, exposureDt);
                Matrix4f matrix = new Matrix4f(LensRenderer.worldProjection).mul(LensRenderer.worldView);
                float scopeZoom = ScopeLightProjection.zoom();
                LightScreenBounds.Rect bounds = null;
                if (beam != null && !flashes && nearAdaptation < 0.001 && scopeZoom == 0.0F) {
                    Vec3 p = beam.origin().subtract(camera);
                    bounds = LightScreenBounds.cone(
                        matrix,
                        new Vector3f((float)p.x, (float)p.y, (float)p.z),
                        new Vector3f((float)beam.forward().x, (float)beam.forward().y, (float)beam.forward().z),
                        width,
                        height
                    );
                    if (bounds.empty()) {
                        return;
                    }
                }

                int srcRGB = GL33C.glGetInteger(32969);
                int dstRGB = GL33C.glGetInteger(32968);
                int srcA = GL33C.glGetInteger(32971);
                int dstA = GL33C.glGetInteger(32970);
                int eqRGB = GL33C.glGetInteger(32777);
                int eqA = GL33C.glGetInteger(34877);
                if (bounds != null) {
                    GL33C.glGetIntegerv(3088, previousScissor);
                }

                try {
                    initialize();
                    GL33C.glBindFramebuffer(36160, fbo);
                    GL33C.glFramebufferTexture2D(36160, 36064, 3553, color, 0);
                    if (attached != color && GL33C.glCheckFramebufferStatus(36160) != 36053) {
                        throw new IllegalStateException("Light framebuffer incomplete");
                    }

                    attached = color;
                    GL33C.glViewport(0, 0, width, height);
                    GL33C.glDisable(2929);
                    GL33C.glDepthMask(false);
                    GL33C.glDisable(2884);
                    GL33C.glDisable(3089);
                    GL33C.glDisable(2960);
                    GL33C.glDisable(36281);
                    GL33C.glDisable(3058);
                    if (bounds != null) {
                        GL33C.glEnable(3089);
                        GL33C.glScissor(bounds.x(), bounds.y(), bounds.width(), bounds.height());
                    }

                    GL33C.glColorMask(true, true, true, false);
                    GL33C.glEnable(3042);
                    GL33C.glBlendEquation(32774);
                    GL33C.glBlendFuncSeparate(774, 770, 0, 1);
                    GL33C.glUseProgram(program);
                    GL33C.glBindVertexArray(vao);
                    GL33C.glActiveTexture(33984);
                    GL33C.glBindTexture(3553, depth);
                    GL33C.glBindSampler(0, sampler);
                    GL33C.glUniform1i(uniforms.depth, 0);
                    if (beam != null) {
                        Vec3 origin = beam.origin().subtract(camera);
                        GL33C.glUniform3f(uniforms.position, (float)origin.x, (float)origin.y, (float)origin.z);
                        GL33C.glUniform3f(uniforms.forward, (float)beam.forward().x, (float)beam.forward().y, (float)beam.forward().z);
                    } else {
                        GL33C.glUniform3f(uniforms.position, 0.0F, 0.0F, 0.0F);
                        GL33C.glUniform3f(uniforms.forward, 0.0F, 0.0F, -1.0F);
                    }

                    GL33C.glUniform1f(uniforms.adaptation, (float)nearAdaptation);
                    GL33C.glUniform1f(uniforms.scopeZoom, scopeZoom);
                    GL33C.glUniform1f(uniforms.power, beam == null ? 0.0F : (float)FlashlightControl.strength());
                    GL33C.glUniform1f(uniforms.fringe, ExperimentalAim.config.flashlightFringe ? (float)ExperimentalAim.config.fringeStrength : 0.0F);
                    int count = 0;
                    long now = System.nanoTime();
                    if (flashes) {
                        for (int i = 0; i < 4; i++) {
                            FlashPulsePool.Pulse pulse = MuzzleLight.PULSES.get(i);
                            float energy = pulse.used ? pulse.energy(now) : 0.0F;
                            if (!(energy <= 0.0F)) {
                                Vec3 point = pulse.actor == mc.player.getId() && mc.options.getCameraType().isFirstPerson()
                                    ? TaczMuzzleAlignment.muzzleWorld()
                                    : null;
                                double x = point == null ? pulse.x : point.x;
                                double y = point == null ? pulse.y : point.y;
                                double z = point == null ? pulse.z : point.z;
                                GL33C.glUniform4f(
                                    uniforms.flashes[count], (float)(x - camera.x), (float)(y - camera.y), (float)(z - camera.z), energy
                                );
                                count++;
                            }
                        }
                    }

                    GL33C.glUniform1i(uniforms.flashCount, count);
                    MemoryStack stack = MemoryStack.stackPush();

                    try {
                        FloatBuffer data = stack.mallocFloat(16);
                        GL33C.glUniformMatrix4fv(uniforms.projection, false, matrix.get(data));
                        data.clear();
                        GL33C.glUniformMatrix4fv(uniforms.inverse, false, matrix.invert().get(data));
                    } catch (Throwable var44) {
                        if (stack != null) {
                            try {
                                stack.close();
                            } catch (Throwable var43) {
                                var44.addSuppressed(var43);
                            }
                        }

                        throw var44;
                    }

                    if (stack != null) {
                        stack.close();
                    }

                    GL33C.glDrawArrays(4, 0, 3);
                    drawnFrame = NativeShaderLight.frameIndex();
                    renderedFrames++;
                    if (count > 0) {
                        muzzleFrames++;
                    }

                    if (beam != null) {
                        lastDirection = beam.forward();
                    }
                } catch (RuntimeException var45) {
                    FieldLens.LOG.warn("Weapon light render failed; retrying in two seconds", var45);
                    close();
                    retryAfter = System.nanoTime() + 2000000000L;
                } finally {
                    GL33C.glBlendFuncSeparate(srcRGB, dstRGB, srcA, dstA);
                    GL33C.glBlendEquationSeparate(eqRGB, eqA);
                    if (bounds != null) {
                        GL33C.glScissor(previousScissor[0], previousScissor[1], previousScissor[2], previousScissor[3]);
                    }
                }
            }
        }
    }

    private static void initialize() {
        if (program == 0) {
            String fragment;
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(new ResourceLocation("bodycam_weapon_dynamics", "shaders/weapon_light.fsh"))) {
                fragment = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException var6) {
                throw new IllegalStateException(var6);
            }

            int linked = ShaderProgram.link(
                "#version 150\nout vec2 uv;void main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);uv=p;gl_Position=vec4(p*2.0-1.0,0,1);}", fragment
            );
            program = linked;
            uniforms = new BuiltinFlashlight.Uniforms(linked);
            vao = GL33C.glGenVertexArrays();
            fbo = GL33C.glGenFramebuffers();
            sampler = GL33C.glGenSamplers();
            GL33C.glSamplerParameteri(sampler, 10241, 9728);
            GL33C.glSamplerParameteri(sampler, 10240, 9728);
            GL33C.glSamplerParameteri(sampler, 34892, 0);
            GL33C.glSamplerParameteri(sampler, 10242, 33071);
            GL33C.glSamplerParameteri(sampler, 10243, 33071);
        }
    }

    public static void close() {
        drawnFrame = Long.MIN_VALUE;
        exposure.reset();
        meterNanos = 0L;
        exposureNanos = 0L;
        receiver = Double.POSITIVE_INFINITY;
        if (program != 0) {
            GL33C.glDeleteProgram(program);
        }

        if (vao != 0) {
            GL33C.glDeleteVertexArrays(vao);
        }

        if (fbo != 0) {
            GL33C.glDeleteFramebuffers(fbo);
        }

        if (sampler != 0) {
            GL33C.glDeleteSamplers(sampler);
        }

        attached = 0;
        sampler = 0;
        fbo = 0;
        vao = 0;
        program = 0;
        retryAfter = 0L;
        uniforms = null;
    }

    private static final class Uniforms {
        final int depth;
        final int position;
        final int forward;
        final int power;
        final int fringe;
        final int flashCount;
        final int projection;
        final int inverse;
        final int adaptation;
        final int scopeZoom;
        final int[] flashes = new int[4];

        Uniforms(int program) {
            this.adaptation = GL33C.glGetUniformLocation(program, "NearAdaptation");
            this.scopeZoom = GL33C.glGetUniformLocation(program, "ScopeZoom");
            this.depth = GL33C.glGetUniformLocation(program, "Depth");
            this.position = GL33C.glGetUniformLocation(program, "LightPosition");
            this.forward = GL33C.glGetUniformLocation(program, "LightForward");
            this.power = GL33C.glGetUniformLocation(program, "Power");
            this.fringe = GL33C.glGetUniformLocation(program, "Fringe");
            this.flashCount = GL33C.glGetUniformLocation(program, "FlashCount");
            this.projection = GL33C.glGetUniformLocation(program, "ViewProjection");
            this.inverse = GL33C.glGetUniformLocation(program, "InverseViewProjection");

            for (int i = 0; i < this.flashes.length; i++) {
                this.flashes[i] = GL33C.glGetUniformLocation(program, "FlashLights[" + i + "]");
            }
        }
    }
}
