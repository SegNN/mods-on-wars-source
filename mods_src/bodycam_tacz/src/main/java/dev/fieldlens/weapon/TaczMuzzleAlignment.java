package dev.fieldlens.weapon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import com.tacz.guns.entity.EntityKineticBullet;
import dev.fieldlens.FieldLens;
import dev.fieldlens.GunCompatibility;
import dev.fieldlens.LensRenderer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class TaczMuzzleAlignment {
    private static final float PRESENTATION_SCALE = 0.985F;
    private static final boolean DEBUG = Boolean.getBoolean("bodycam.debugMounts") || Boolean.getBoolean("bodycam.acceptance");
    public static int alignedFrames;
    public static int rearProbes;
    private static final Map<EntityKineticBullet, Vec3> tracerStarts = new WeakHashMap<>();
    public static double lastErrorPixels;
    public static double lastNearZ;
    public static double lastConvergence = 64.0;
    public static final Vector3f lastMuzzle = new Vector3f();
    public static final Vector3f lastDirection = new Vector3f();
    public static double lastNativeDisplacement;
    public static double lastScaleRatio = 1.0;
    private static final PoseStack boneStack = new PoseStack();
    private static final Matrix4f nativeRoot = new Matrix4f();
    private static final Matrix4f finalRoot = new Matrix4f();
    private static final Matrix4f localMuzzle = new Matrix4f();
    private static final Matrix4f handProjection = new Matrix4f();
    private static final Vector3f stockLocal = new Vector3f();
    private static boolean hasStock;
    private static boolean snapshot;
    private static String renderedKey = "";
    private static long poseNanos;
    private static float mountWeight = 1.0F;
    private static float clearancePush;
    private static long clearanceGeneration = -1L;
    private static WeaponHandlingProfile profile = WeaponHandlingProfile.RIFLE;
    private static Object snapshotPlayer;
    private static Object snapshotLevel;
    private static ResourceLocation snapshotGun;
    private static int snapshotSlot;
    private static long snapshotGeneration;
    private static long predictedFrame = -1L;
    private static long muzzleFrame = -1L;
    private static TaczMuzzleAlignment.MuzzleRay cachedMuzzle;
    private static final Matrix4f predictedRoot = new Matrix4f();
    public static final Vector3f lastShoulder = new Vector3f();
    public static double lastContactError;
    public static double lastCorrectionTravel;

    private static Matrix4f bone(PoseStack pose, BedrockGunModel model) {
        boneStack.setIdentity();
        boneStack.mulPoseMatrix(pose.last().pose());

        for (BedrockPart part : WeaponRestGeometry.barrelPath(model)) {
            part.translateAndRotateAndScale(boneStack);
        }

        return new Matrix4f(boneStack.last().pose());
    }

    private static Matrix4f position(Matrix4f root, Matrix4f muzzleLocal, Vector3f stock, Matrix4f projection, ItemStack rendered) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 aim = FieldLens.recordedAim();
        return !Double.isFinite(aim.x + aim.y)
            ? new Matrix4f(root)
            : PortWeaponMount.solve(
                root,
                muzzleLocal,
                stock,
                projection,
                aim.x,
                aim.y,
                mc.player.getMainArm() == HumanoidArm.LEFT ? -1.0F : 1.0F,
                (float)(1.0 - GunCompatibility.adsWeight()) * GunViewState.poseWeight() * mountWeight,
                sameGun(rendered, mc.player.getMainHandItem()) ? GunActionState.weight() : 0.0F,
                (float)ExperimentalAim.alignmentDepth,
                profile,
                readyOffset(rendered),
                ExperimentalAim.sprintInfluence
            );
    }

    private static Matrix4f solve(Matrix4f root, Matrix4f muzzleLocal, Vector3f stock, Matrix4f projection) {
        return position(root, muzzleLocal, stock, projection, Minecraft.getInstance().player.getMainHandItem());
    }

    public static void align(PoseStack pose, BedrockGunModel model, ItemStack rendered) {
        if (WeaponRestGeometry.barrelPath(model) != null && !WeaponRestGeometry.barrelPath(model).isEmpty()) {
            if (GunViewState.poseWeight() < 0.001F) {
                snapshot = false;
            } else {
                if (ExperimentalAim.presentationEnabled() || GunViewState.customizing()) {
                    float hip = (float)(1.0 - GunCompatibility.adsWeight());
                    float poseWeight = GunViewState.poseWeight();
                    float scale = 1.0F + -0.014999986F * hip * poseWeight;
                    pose.scale(scale, scale, scale);
                }

                GunActionState.refresh();
                Minecraft mc = Minecraft.getInstance();
                Matrix4f before = new Matrix4f(pose.last().pose());
                handProjection.set(RenderSystem.getProjectionMatrix());
                Matrix4f visual = ExperimentalAim.appliedTransform(handProjection);
                nativeRoot.set(new Matrix4f(visual).invert().mul(before));
                Matrix4f muzzle = bone(pose, model);
                float sign = WeaponRestGeometry.shape(model).sign();
                localMuzzle.set(new Matrix4f(before).invert().mul(muzzle));
                if (sign < 0.0F) {
                    localMuzzle.rotateY((float) Math.PI);
                }

                Vector3f forward = muzzle.transformDirection(new Vector3f(0.0F, 0.0F, -sign)).normalize();
                profile = WeaponProfiles.forStack(rendered);
                IGun gun = IGun.getIGunOrNull(rendered);
                ResourceLocation gunId = gun == null ? null : gun.getGunId(rendered);
                String key = gunId == null ? "" : gunId.toString();
                long now = System.nanoTime();
                double elapsed = poseNanos == 0L ? 0.0 : Math.min(0.05, Math.max(0.0, (now - poseNanos) / 1.0E9));
                if (mc.isPaused()) {
                    elapsed = 0.0;
                }

                poseNanos = now;
                if (!key.equals(renderedKey)) {
                    renderedKey = key;
                    mountWeight = 1.0F;
                    clearancePush = 0.0F;
                }

                mountWeight = 1.0F;
                Vector3f stock = new Matrix4f(before).mul(localMuzzle).transformPosition(WeaponRestGeometry.contact(model, profile, key));
                hasStock = stock != null;
                if (hasStock) {
                    stockLocal.set(new Matrix4f(before).invert().transformPosition(stock));
                }

                if (clearanceGeneration != FieldLens.RIG.generation) {
                    clearancePush = 0.0F;
                    clearanceGeneration = FieldLens.RIG.generation;
                }

                Matrix4f held = !ExperimentalAim.presentationEnabled() && !GunViewState.customizing()
                    ? new Matrix4f(before)
                    : position(before, localMuzzle, hasStock ? stockLocal : null, handProjection, rendered);
                if (clearanceGeneration != FieldLens.RIG.generation) {
                    clearancePush = 0.0F;
                    clearanceGeneration = FieldLens.RIG.generation;
                }

                float needed = ExperimentalAim.presentationEnabled()
                    ? WeaponRearGuard.lensClearance(model, held) * (float)(1.0 - GunCompatibility.adsWeight())
                    : 0.0F;
                if (needed >= clearancePush) {
                    clearancePush = needed;
                } else {
                    clearancePush = clearancePush + (needed - clearancePush) * (float)(-Math.expm1(-elapsed / 0.12));
                }

                if (clearancePush > 0.0F) {
                    held = new Matrix4f().translation(0.0F, 0.0F, -clearancePush).mul(held);
                }

                finalRoot.set(held);
                Matrix4f correction = new Matrix4f(finalRoot).mul(new Matrix4f(before).invert());
                pose.last().pose().set(finalRoot);
                pose.last().normal().set(new Matrix3f(correction).mul(pose.last().normal()));
                snapshot = sameGun(rendered, mc.player.getMainHandItem());
                snapshotPlayer = mc.player;
                snapshotLevel = mc.level;
                snapshotGun = gunId;
                snapshotSlot = mc.player.getInventory().selected;
                snapshotGeneration = FieldLens.RIG.generation;
                muzzleFrame = -1L;
                predictedFrame = -1L;
                Matrix4f finalBone = new Matrix4f(finalRoot).mul(localMuzzle);
                lastMuzzle.set(finalBone.getTranslation(new Vector3f()));
                if (DEBUG) {
                    lastNativeDisplacement = lastMuzzle.distance(muzzle.getTranslation(new Vector3f()));
                    lastScaleRatio = finalRoot.determinant() / before.determinant();
                }

                TaczLaserIntegration.captureMount(model, finalRoot, finalBone);
                lastDirection.set(finalBone.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F))).normalize();
                lastConvergence = PortWeaponMount.presentationDepth(before, localMuzzle, hasStock ? stockLocal : null);
                if (DEBUG) {
                    Vec3 aim = FieldLens.recordedAim();
                    Vector3f target = WeaponSpace.unprojectRay(aim.x, aim.y, (float)lastConvergence, handProjection);
                    float distance = (target.z - lastMuzzle.z) / lastDirection.z;
                    Vector4f screen = new Vector4f(new Vector3f(lastDirection).mul(distance).add(lastMuzzle), 1.0F).mul(handProjection);
                    lastErrorPixels = Math.hypot(
                        (screen.x / screen.w - aim.x) * mc.getWindow().getWidth() * 0.5,
                        (screen.y / screen.w - aim.y) * mc.getWindow().getHeight() * 0.5
                    );
                    if (DEBUG) {
                        lastNearZ = WeaponRearGuard.closest(model, finalRoot);
                        rearProbes = WeaponRearGuard.lastProbeCount;
                    }

                    if (hasStock) {
                        lastShoulder.set(finalRoot.transformPosition(new Vector3f(stockLocal)));
                        Vector3f expected = before.transformPosition(new Vector3f(stockLocal))
                            .add(PortWeaponMount.offset(profile, mc.player.getMainArm() == HumanoidArm.LEFT ? -1.0F : 1.0F, aim.y))
                            .add(WeaponMountConfig.offset(profile, renderedKey));
                        lastContactError = lastShoulder.distance(expected);
                    }

                    lastCorrectionTravel = correction.getTranslation(new Vector3f()).length();
                }

                alignedFrames++;
            }
        } else {
            snapshot = false;
        }
    }

    public static TaczMuzzleAlignment.MuzzleRay muzzleRayWorld() {
        Minecraft mc = Minecraft.getInstance();
        if (snapshotMatches(mc) && mc.options.getCameraType().isFirstPerson()) {
            long frame = ExperimentalAim.frameId();
            if (muzzleFrame == frame) {
                return cachedMuzzle;
            } else {
                muzzleFrame = frame;
                cachedMuzzle = null;
                Matrix4f matrix = emitter(new Matrix4f(finalRoot).mul(localMuzzle), finalRoot);
                Matrix4f viewToWorld = new Matrix4f(LensRenderer.worldView).invert();
                Vector3f position = viewToWorld.transformPosition(matrix.getTranslation(new Vector3f()));
                Vector3f direction = viewToWorld.transformDirection(matrix.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F))).normalize();
                if (position.isFinite() && direction.isFinite()) {
                    Vec3 origin = mc.gameRenderer.getMainCamera().getPosition().add(position.x, position.y, position.z);
                    return cachedMuzzle = new TaczMuzzleAlignment.MuzzleRay(origin, new Vec3(direction.x, direction.y, direction.z));
                } else {
                    return null;
                }
            }
        } else {
            return null;
        }
    }

    public static Vec3 muzzleWorld() {
        TaczMuzzleAlignment.MuzzleRay ray = muzzleRayWorld();
        return ray == null ? null : ray.origin();
    }

    private static ResourceLocation gunKey(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        return gun == null ? null : gun.getGunId(stack);
    }

    private static Vector3f readyOffset(ItemStack stack) {
        Vector3f extra = WeaponMountConfig.offset(profile, renderedKey);
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun != null && (profile == WeaponHandlingProfile.PISTOL || profile == WeaponHandlingProfile.COMPACT)) {
            ResourceLocation scope = gun.getAttachmentId(stack, AttachmentType.SCOPE);
            if (DefaultAssets.isEmptyAttachmentId(scope)) {
                scope = gun.getBuiltInAttachmentId(stack, AttachmentType.SCOPE);
            }

            if (!DefaultAssets.isEmptyAttachmentId(scope)) {
                extra.add(0.0F, -0.045F, 0.0F);
            }
        }

        return extra;
    }

    private static boolean hasScope(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) {
            return false;
        } else {
            ResourceLocation scope = gun.getAttachmentId(stack, AttachmentType.SCOPE);
            if (DefaultAssets.isEmptyAttachmentId(scope)) {
                scope = gun.getBuiltInAttachmentId(stack, AttachmentType.SCOPE);
            }

            return !DefaultAssets.isEmptyAttachmentId(scope);
        }
    }

    private static boolean sameGun(ItemStack a, ItemStack b) {
        IGun ga = IGun.getIGunOrNull(a);
        IGun gb = IGun.getIGunOrNull(b);
        return ga != null && gb != null && ga.getGunId(a).equals(gb.getGunId(b));
    }

    public static boolean emitterReady() {
        return snapshot;
    }

    public static void invalidateEmitter() {
        snapshot = false;
        muzzleFrame = -1L;
        predictedFrame = -1L;
        cachedMuzzle = null;
        poseNanos = 0L;
    }

    public static Matrix4f captureRoot() {
        return new Matrix4f(finalRoot);
    }

    private static boolean snapshotMatches(Minecraft mc) {
        return snapshot
            && mc.player != null
            && snapshotPlayer == mc.player
            && snapshotLevel == mc.level
            && snapshotSlot == mc.player.getInventory().selected
            && snapshotGeneration == FieldLens.RIG.generation
            && snapshotGun != null
            && snapshotGun.equals(gunKey(mc.player.getMainHandItem()));
    }

    public static Matrix4f emitter(Matrix4f previousEmitter, Matrix4f capturedRoot) {
        Minecraft mc = Minecraft.getInstance();
        if (!snapshotMatches(mc)) {
            return previousEmitter;
        } else {
            if (predictedFrame != ExperimentalAim.frameId()) {
                predictedFrame = ExperimentalAim.frameId();
                handProjection.m00(handProjection.m11() * mc.getWindow().getHeight() / Math.max(1.0F, (float)mc.getWindow().getWidth()));
                Matrix4f current = ExperimentalAim.visualTransform(handProjection).mul(nativeRoot);
                predictedRoot.set(ExperimentalAim.mountEnabled() ? solve(current, localMuzzle, hasStock ? stockLocal : null, handProjection) : current);
                if (clearancePush > 0.0F) {
                    predictedRoot.set(new Matrix4f().translation(0.0F, 0.0F, -clearancePush).mul(predictedRoot));
                }
            }

            Matrix4f local = new Matrix4f(capturedRoot).invert().mul(previousEmitter);
            Matrix4f visual = new Matrix4f(predictedRoot).mul(local);
            double aspect = (double)mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
            return RecordedEmitter.ray(
                visual,
                handProjection,
                LensRenderer.worldProjection,
                FieldLens.profile().distortion * FieldLens.settings().optics,
                aspect,
                FieldLens.RIG.pose,
                FieldLens.settings().optics,
                LensRenderer.canRender() && !LensRenderer.unavailable,
                (float)lastConvergence
            );
        }
    }

    public static void rememberTracerStart(EntityKineticBullet bullet) {
        Entity owner = bullet.getOwner();
        if (owner == null || owner == Minecraft.getInstance().player) {
            tracerStarts.put(bullet, bullet.position());
        }
    }

    public static Vector3f tracerOffset(EntityKineticBullet bullet, float yaw, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (FieldLens.active() && bullet.getOwner() == mc.player && bullet.getGunId() != null && bullet.getGunId().equals(snapshotGun)) {
            Vec3 start = tracerStarts.get(bullet);
            if (start == null) {
                return null;
            } else {
                TaczMuzzleAlignment.MuzzleRay muzzle = muzzleRayWorld();
                if (muzzle == null) {
                    return null;
                } else {
                    Vec3 delta = muzzle.origin().subtract(start);
                    Vector3f offset = WeaponSpace.rotation(yaw, pitch)
                        .transformInverse(new Vector3f((float)delta.x, (float)delta.y, (float)delta.z));
                    if (!offset.isFinite()) {
                        return null;
                    } else {
                        tracerStarts.remove(bullet);
                        return offset;
                    }
                }
            }
        } else {
            return null;
        }
    }

    public record MuzzleRay(Vec3 origin, Vec3 direction) {
    }
}
