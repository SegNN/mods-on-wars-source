package dev.fieldlens.weapon;

import dev.fieldlens.FieldLens;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class NativeShaderLight {
    private static long renderFrame;
    private static long sampledFrame = Long.MIN_VALUE;
    private static long registeredFrame = Long.MIN_VALUE;
    private static final Vector3f position = new Vector3f();
    private static final Vector3f forward = new Vector3f(0.0F, 0.0F, -1.0F);
    private static final Vector3f data = new Vector3f();
    private static final Vector4f[] pulses = new Vector4f[]{new Vector4f(), new Vector4f(), new Vector4f(), new Vector4f()};
    private static boolean warned;
    public static long sampledFrames;

    private NativeShaderLight() {
    }

    public static void beginFrame() {
        renderFrame++;
    }

    public static long frameIndex() {
        return renderFrame;
    }

    public static boolean ownsBeam() {
        long frame = renderFrame;
        return registeredFrame >= frame - 1L && registeredFrame <= frame;
    }

    private static void sample() {
        long frame = renderFrame;
        registeredFrame = frame;
        if (sampledFrame != frame) {
            sampledFrame = frame;
            sampledFrames++;
            data.zero();

            for (Vector4f pulse : pulses) {
                pulse.zero();
            }

            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.level != null && !GunViewState.customizing()) {
                Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
                if (MuzzleLight.active()) {
                    long now = System.nanoTime();

                    for (int i = 0; i < pulses.length; i++) {
                        FlashPulsePool.Pulse pulse = MuzzleLight.PULSES.get(i);
                        if (pulse.used) {
                            pulses[i]
                                .set(
                                    (float)(pulse.x - camera.x),
                                    (float)(pulse.y - camera.y),
                                    (float)(pulse.z - camera.z),
                                    pulse.energy(now)
                                );
                        }
                    }
                }

                if (FlashlightControl.enabled()) {
                    TaczLaserIntegration.Emitter emitter = TaczLaserIntegration.worldLightEmitter();
                    if (emitter != null) {
                        Vec3 p = emitter.origin().subtract(camera);
                        Vec3 d = emitter.forward();
                        position.set((float)p.x, (float)p.y, (float)p.z);
                        forward.set((float)d.x, (float)d.y, (float)d.z);
                        data.x = (float)FlashlightControl.strength();
                    }
                }
            }
        }
    }

    public static void register(Object holder) {
        try {
            ClassLoader loader = holder.getClass().getClassLoader();
            Class<?> frequency = Class.forName("net.irisshaders.iris.gl.uniform.UniformUpdateFrequency", false, loader);
            Class<?> contract = Class.forName("net.irisshaders.iris.gl.uniform.UniformHolder", false, loader);
            Method method = contract.getMethod("uniform3f", frequency, String.class, Supplier.class);
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object perFrame = Enum.valueOf((Class)frequency, "PER_FRAME");
            method.invoke(holder, perFrame, "bcWeaponLightPosition", (Supplier<Vector3f>)() -> {
                sample();
                return position;
            });
            method.invoke(holder, perFrame, "bcWeaponLightForward", (Supplier<Vector3f>)() -> {
                sample();
                return forward;
            });
            method.invoke(holder, perFrame, "bcWeaponLightData", (Supplier<Vector3f>)() -> {
                sample();
                return data;
            });
            Method pulseMethod = contract.getMethod("uniform4f", frequency, String.class, Supplier.class);

            for (int i = 0; i < pulses.length; i++) {
                Vector4f pulse = pulses[i];
                pulseMethod.invoke(holder, perFrame, "bcMuzzlePulse" + i, (Supplier<Vector4f>)() -> {
                    sample();
                    return pulse;
                });
            }
        } catch (RuntimeException | ReflectiveOperationException var9) {
            if (!warned) {
                warned = true;
                FieldLens.LOG.warn("Native shader light API unavailable; retaining the standalone beam", var9);
            }
        }
    }
}
