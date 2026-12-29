package dev.fieldlens;

import java.nio.ByteBuffer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Vector3f;

public final class SolarLens {
    private static final boolean EXPERIMENTAL = Boolean.getBoolean("bodycam.experimentalSolar");
    private static Vec3 direction = Vec3.ZERO;
    private static double clock;
    private static double visibility;
    private static double targetVisibility;
    static double heat;

    public static double heating() {
        return heat;
    }

    static void reset() {
        heat = 0.0;
        targetVisibility = 0.0;
        visibility = 0.0;
        clock = 0.0;
        direction = Vec3.ZERO;
    }

    static double metering() {
        if (!EXPERIMENTAL) {
            return 0.0;
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return 0.0;
            } else {
                Vector3f facing = new Vector3f(0.0F, 0.0F, -1.0F).rotate(mc.gameRenderer.getMainCamera().rotation());
                return visibility * Math.pow(Math.max(0.0, direction.dot(new Vec3(facing))), 8.0);
            }
        }
    }

    static void update(double dt) {
        if (!(dt <= 0.0)) {
            visibility = visibility + (targetVisibility - visibility) * -Math.expm1(-dt * 12.0);
            clock -= dt;
            if (!(clock > 0.0)) {
                clock = 0.12;
                Minecraft mc = Minecraft.getInstance();
                if (mc.level.dimensionType().hasSkyLight() && !mc.player.isUnderWater()) {
                    double angle = mc.level.getSunAngle(1.0F);
                    direction = new Vec3(-Math.sin(angle), Math.cos(angle), 0.0);
                    if (direction.y <= 0.02) {
                        heat = 0.0;
                        visibility = 0.0;
                        targetVisibility = 0.0;
                    } else {
                        Vec3 eye = mc.player.getEyePosition();
                        BlockHitResult hit = mc.level
                            .clip(new ClipContext(eye, eye.add(direction.scale(384.0)), Block.VISUAL, Fluid.ANY, mc.player));
                        targetVisibility = hit.getType() == Type.MISS ? (1.0F - mc.level.getRainLevel(1.0F)) * Math.min(1.0, direction.y * 5.0) : 0.0;
                        Vector3f facing = new Vector3f(0.0F, 0.0F, -1.0F).rotate(mc.gameRenderer.getMainCamera().rotation());
                        heat = DropPhysics.solarAbsorption(visibility, direction.y, direction.dot(new Vec3(facing)));
                    }
                } else {
                    heat = 0.0;
                    visibility = 0.0;
                    targetVisibility = 0.0;
                }
            }
        }
    }

    static void write(ByteBuffer data) {
        if (!EXPERIMENTAL) {
            data.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (!(visibility <= 0.001) && FieldLens.settings().colorGrade) {
                Camera camera = mc.gameRenderer.getMainCamera();
                Vec3 p = FieldLens.project(camera.getPosition().add(direction.scale(256.0)));
                if (direction.dot(new Vec3(new Vector3f(0.0F, 0.0F, -1.0F).rotate(camera.rotation()))) <= 0.0) {
                    zero(data);
                } else if (Double.isFinite(p.x) && !(Math.max(Math.abs(p.x), Math.abs(p.y)) > 1.0)) {
                    LensGeometry.Point xy = LensGeometry.displayRecorded(
                        p.x,
                        p.y,
                        FieldLens.profile().distortion * FieldLens.settings().optics,
                        (double)mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight()),
                        FieldLens.RIG.pose,
                        FieldLens.settings().optics
                    );
                    data.putFloat((float)(xy.x() * 0.5 + 0.5))
                        .putFloat((float)(xy.y() * 0.5 + 0.5))
                        .putFloat((float)(visibility * (ShaderCompatibility.shaderPackActive() ? 0.28 : 1.0)))
                        .putFloat((float)(0.021 / Math.tan(Math.toRadians(FieldLens.RIG.opticalFov) * 0.5)));
                } else {
                    zero(data);
                }
            } else {
                zero(data);
            }
        }
    }

    private static void zero(ByteBuffer b) {
        b.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
    }
}
