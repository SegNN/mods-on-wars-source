package dev.fieldlens.weapon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.api.item.IGun;
import dev.fieldlens.CameraAddons;
import dev.fieldlens.FieldLens;
import dev.fieldlens.GunCompatibility;
import dev.fieldlens.LensGeometry;
import dev.fieldlens.LensRenderer;
import dev.fieldlens.OpticalMotion;
import dev.fieldlens.ShaderCompatibility;
import dev.fieldlens.LensConfig.ProfileSettings;
import dev.fieldlens.MotionModel.Pose;
import java.util.Objects;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ExperimentalAim {
    public static ExperimentalConfig config = ExperimentalConfig.load();
    private static final WeaponCameraController controller = new WeaponCameraController();
    private static final AimConvergence convergence = new AimConvergence();
    public static double alignmentDepth = 64.0;
    public static float running;
    public static float sprintInfluence;
    private static final SprintPoseBlend sprintPose = new SprintPoseBlend();
    private static long generation = -1L;
    private static Vec3 headOrigin = Vec3.ZERO;
    private static final Matrix4f cachedHand = new Matrix4f();
    private static final Vector3f fallTranslation = new Vector3f();
    private static final Matrix4f appliedHand = new Matrix4f();
    private static long appliedFrame = -1L;
    private static long frame;
    private static long cachedFrame = -1L;
    private static boolean wasEnabled;
    private static double releaseTime = 1.0;
    private static double releaseDuration = 0.32;
    private static Object lastVehicle;
    private static ResourceLocation lastGun;
    private static boolean suspended;
    private static WeaponCameraController.View lastView = new WeaponCameraController.View(0.0, 0.0);
    private static double releaseYaw;
    private static double releasePitch;
    private static double releaseRoll;
    public static int correctedEmitters;
    public static int shiftedGunHud;

    public static WeaponCameraController diagnostics() {
        return controller;
    }

    public static boolean presentationEnabled() {
        return config.freeAim
            && config.trueCam.strength > 0.0
            && Minecraft.getInstance().player != null
            && Minecraft.getInstance().options.getCameraType().isFirstPerson()
            && !Minecraft.getInstance().player.isSpectator()
            && Minecraft.getInstance().player.isAlive()
            && FieldLens.active()
            && !GunViewState.customizing()
            && !CameraAddons.weaponView();
    }

    public static boolean mountEnabled() {
        return presentationEnabled() && GunCompatibility.holdingGun();
    }

    public static boolean enabled() {
        return mountEnabled();
    }

    private static boolean handPlacementEnabled() {
        return presentationEnabled() && (GunCompatibility.holdingGun() || releaseRemaining() > 0.0);
    }

    public static Pose update(Vec3 eye, float yaw, float pitch, double dt, Pose original) {
        Minecraft client = Minecraft.getInstance();
        boolean blocked = client.isPaused() || client.screen != null || !client.isWindowActive();
        if (blocked) {
            dt = 0.0;
        }

        double mouseYaw = TaczLookInput.yaw;
        double mousePitch = TaczLookInput.pitch;
        TaczLookInput.clear();
        if (blocked || suspended) {
            mousePitch = 0.0;
            mouseYaw = 0.0;
        }

        suspended = blocked;
        headOrigin = eye;
        frame++;
        GunActionState.update(dt);
        LocalPlayer player = client.player;
        IGun held = player == null ? null : IGun.getIGunOrNull(player.getMainHandItem());
        ResourceLocation gunKey = held == null ? null : held.getGunId(player.getMainHandItem());
        boolean resetGeneration = generation != FieldLens.RIG.generation || lastVehicle != (player == null ? null : player.getVehicle());
        boolean changedGun = !Objects.equals(lastGun, gunKey);
        lastGun = gunKey;
        lastVehicle = player == null ? null : player.getVehicle();
        if (resetGeneration) {
            controller.reset();
            convergence.reset();
            running = 0.0F;
            wasEnabled = false;
            releaseTime = 1.0;
            lastView = new WeaponCameraController.View(0.0, 0.0);
            generation = FieldLens.RIG.generation;
        }

        if (changedGun) {
            convergence.reset();
        }

        GunPresentation.updateAds(dt, resetGeneration || changedGun);
        SightEffects.update(dt);
        double hip = 1.0 - GunCompatibility.adsWeight();
        if (!mountEnabled()) {
            if (wasEnabled) {
                releaseTime = 0.0;
                releaseYaw = lastView.yaw() - original.yaw() * hip;
                releasePitch = lastView.pitch() - original.pitch() * hip;
                releaseRoll = lastView.roll() - original.roll() * hip;
                releaseDuration = TrueCamMath.releaseDuration(releaseYaw, releasePitch);
                controller.reset();
            }

            wasEnabled = false;
            releaseTime = releaseTime + Math.max(0.0, dt);
            double remain = releaseRemaining();
            convergence.reset();
            running = running * (float)Math.exp(-Math.max(0.0, dt) / 0.14);
            if (remain == 0.0) {
                return hip == 1.0
                    ? original
                    : new Pose(original.pitch() * hip, original.yaw() * hip, original.roll() * hip, original.vertical() * hip, original.lateral() * hip);
            } else {
                OpticalMotion.set(
                    new Pose(original.pitch() * hip, original.yaw() * hip, original.roll() * hip, original.vertical() * hip, original.lateral() * hip)
                );
                lastView = new WeaponCameraController.View(
                    original.yaw() * hip + releaseYaw * remain,
                    Math.max(-90.0, Math.min(90.0, pitch + original.pitch() * hip + releasePitch * remain)) - pitch,
                    original.roll() * hip + releaseRoll * remain
                );
                return new Pose(lastView.pitch(), lastView.yaw(), lastView.roll(), original.vertical() * hip, original.lateral() * hip);
            }
        } else {
            Pose look = FieldLens.RIG.lookInertia;
            original = new Pose(original.pitch() - look.pitch(), original.yaw() - look.yaw(), original.roll(), original.vertical(), original.lateral());
            OpticalMotion.set(
                new Pose(original.pitch() * hip, original.yaw() * hip, original.roll() * hip, original.vertical() * hip, original.lateral() * hip)
            );
            boolean activating = !wasEnabled;
            if (activating) {
                boolean releasing = releaseRemaining() > 0.0;
                controller.seed(
                    yaw, pitch, releasing ? lastView.yaw() - original.yaw() * hip : 0.0, releasing ? lastView.pitch() - original.pitch() * hip : 0.0
                );
            }

            wasEnabled = true;
            double mountDt = Math.max(0.0, Math.min(0.05, dt));
            alignmentDepth = convergence.update(
                eye.distanceTo(FieldLens.RIG.aimPoint), mountDt, WeaponProfiles.current() == WeaponHandlingProfile.SNIPER ? 0.14 : 0.065
            );
            Minecraft mc = Minecraft.getInstance();
            double aspect = (double)mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
            double movement = Math.min(
                1.0, Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo) * 20.0 / 4.0
            );
            float targetRun = mc.player.isSprinting() ? (float)movement : 0.0F;
            running = running + (targetRun - running) * (float)(-Math.expm1(-mountDt / 0.14));
            double nativeSprint = Math.max(running, GunActionState.sprintWeight());
            if (resetGeneration || activating) {
                sprintPose.reset(nativeSprint);
            }

            sprintInfluence = sprintPose.update(nativeSprint, mountDt);
            ProfileSettings settings = FieldLens.settings();
            controller.configure(config.trueCam);
            double reach = Math.max(0.15, config.screenReach);
            double distortion = settings.postProcessing && ShaderCompatibility.geometryCompatible() ? FieldLens.profile().distortion * settings.optics : 0.0;
            controller.viewportProjection(
                LensGeometry.sample(reach, 0.0, distortion, aspect).x() / reach, LensGeometry.sample(0.0, reach, distortion, aspect).y() / reach
            );
            WeaponCameraController.View view = controller.updateInput(
                yaw,
                pitch,
                mouseYaw,
                mousePitch,
                mountDt,
                FieldLens.RIG.opticalFov,
                aspect,
                config.screenReach,
                config.cameraFollowSpeed,
                config.cameraReturnSpeed,
                1.0 - hip,
                config.recenter
            );
            lastView = new WeaponCameraController.View(
                view.yaw() + original.yaw() * hip, TrueCamMath.pitchOffset(pitch, view.pitch(), original.pitch() * hip), original.roll() * hip
            );
            return new Pose(lastView.pitch(), lastView.yaw(), lastView.roll(), original.vertical() * hip, original.lateral() * hip);
        }
    }

    private static double releaseRemaining() {
        return TrueCamMath.releaseWeight(releaseTime, releaseDuration);
    }

    public static void handPose(PoseStack pose, Camera camera, float partial) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && (handPlacementEnabled() || GunViewState.customizing())) {
            Matrix4f visual = visualTransform(new Matrix4f(RenderSystem.getProjectionMatrix()));
            appliedHand.set(visual);
            appliedFrame = frame;
            pose.mulPoseMatrix(visual);
            pose.last().normal().mul(new Matrix3f(visual));
        } else {
            appliedFrame = -1L;
        }
    }

    private static Matrix4f handTransform(Camera camera, float partial) {
        if (cachedFrame == frame) {
            return cachedHand;
        } else {
            cachedFrame = frame;
            if (!handPlacementEnabled() && !GunViewState.customizing()) {
                fallTranslation.zero();
                return cachedHand.identity();
            } else {
                LocalPlayer p = Minecraft.getInstance().player;
                Quaternionf inverse = WeaponSpace.rotation(camera.getYRot(), camera.getXRot()).conjugate();
                double compression = FieldLens.RIG.bodyCompression;
                double motion = FieldLens.settings().motion;
                fallTranslation.set(0.0F, (float)WeaponFallResponse.residual(compression, motion), 0.0F).rotate(inverse);
                Vec3 displacement = headOrigin.subtract(camera.getPosition()).subtract(0.0, WeaponFallResponse.compensation(compression, motion), 0.0);
                Vector3f local = new Vector3f((float)displacement.x, (float)displacement.y, (float)displacement.z).rotate(inverse);
                return cachedHand.translation(local)
                    .rotate(ViewmodelPlacement.swing(camera.getYRot(), camera.getXRot(), p.getViewYRot(partial), p.getViewXRot(partial)));
            }
        }
    }

    public static long frameId() {
        return frame;
    }

    public static Vector3f fallOffset() {
        return new Vector3f(fallTranslation).mul(GunViewState.poseWeight());
    }

    public static Matrix4f appliedTransform(Matrix4f projection) {
        return appliedFrame == frame ? new Matrix4f(appliedHand) : visualTransform(projection);
    }

    public static Matrix4f visualTransform(Matrix4f projection) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p != null && (handPlacementEnabled() || GunViewState.customizing())) {
            float hip = (float)(1.0 - GunCompatibility.adsWeight());
            Matrix4f correction = PortWeaponMount.viewmodel(
                handTransform(mc.gameRenderer.getMainCamera(), mc.getFrameTime()),
                projection,
                LensRenderer.worldProjection,
                p.getMainArm() == HumanoidArm.LEFT ? -1.0F : 1.0F,
                WeaponProfiles.current(),
                1.0F
            );
            return WeaponSpace.blendRigid(correction, hip * GunViewState.poseWeight());
        } else {
            return new Matrix4f();
        }
    }

    public static Vector3f eyeOffset() {
        Matrix4f m = handTransform(Minecraft.getInstance().gameRenderer.getMainCamera(), Minecraft.getInstance().getFrameTime());
        return new Vector3f(m.m30(), m.m31(), m.m32());
    }
}
