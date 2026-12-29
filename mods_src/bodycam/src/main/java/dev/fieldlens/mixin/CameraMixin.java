package dev.fieldlens.mixin;

import dev.fieldlens.CameraBasis;
import dev.fieldlens.CameraProfile;
import dev.fieldlens.FieldLens;
import dev.fieldlens.MotionModel;
import dev.fieldlens.ScopePassBridge;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Camera.class})
public abstract class CameraMixin {
    @Unique
    private final MutableBlockPos fieldlens$probeBlock = new MutableBlockPos();
    @Shadow
    private float xRot;
    @Shadow
    private float yRot;
    @Shadow
    @Final
    private Quaternionf rotation;
    @Shadow
    @Final
    private Vector3f forwards;
    @Shadow
    @Final
    private Vector3f up;
    @Shadow
    @Final
    private Vector3f left;

    @Shadow
    protected abstract void setRotation(float var1, float var2);

    @Shadow
    protected abstract void setPosition(Vec3 var1);

    @Shadow
    public abstract Vec3 getPosition();

    @Inject(
        method = {"setup"},
        at = {@At("RETURN")}
    )
    private void fieldlens$mount(BlockGetter level, Entity entity, boolean thirdPerson, boolean reverse, float partialTicks, CallbackInfo ci) {
        if ((Object)this == Minecraft.getInstance().gameRenderer.getMainCamera()) {
            if (!ScopePassBridge.secondary()) {
                FieldLens.RIG.update(partialTicks, this.getPosition(), this.yRot, this.xRot);
                if (FieldLens.active()) {
                    Minecraft mc = Minecraft.getInstance();
                    LocalPlayer p = mc.player;
                    MotionModel.Pose pose = FieldLens.RIG.pose;
                    CameraProfile profile = FieldLens.profile();
                    boolean lowPose = p.isVisuallySwimming() || p.isFallFlying() || p.getEyeHeight() < 0.8;
                    double mount = lowPose ? 0.0 : profile.drop * FieldLens.settings().height * 1.0 * (p.isCrouching() ? 0.65 : 1.0);
                    double handOffset = 0.0;
                    double vertical = lowPose ? (profile == CameraProfile.FIELDTAPE && p.isInWater() ? pose.vertical() * 0.6 : 0.0) : pose.vertical();
                    Vec3 offset = new Vec3(this.left).scale(-pose.lateral() - handOffset).add(0.0, -mount + vertical, 0.0);
                    if (profile == CameraProfile.FIELDTAPE) {
                        offset = FieldLens.RIG.mountOffset;
                    }

                    Vec3 origin = this.getPosition();
                    double fraction = 1.0;
                    double offsetLength = offset.length();
                    boolean empty = profile == CameraProfile.FIELDTAPE && this.fieldlens$emptyMountSpace(origin, offset);

                    for (int i = 0; i < 8 && !empty && offsetLength > 1.0E-4; i++) {
                        Vec3 start = origin.add((i & 1) == 0 ? -0.06 : 0.06, (i & 2) == 0 ? -0.06 : 0.06, (i & 4) == 0 ? -0.06 : 0.06);
                        BlockHitResult hit = mc.level.clip(new ClipContext(start, start.add(offset), Block.VISUAL, Fluid.NONE, p));
                        if (hit.getType() != Type.MISS) {
                            fraction = Math.min(fraction, Math.max(0.0, (start.distanceTo(hit.getLocation()) - 0.025) / offsetLength));
                        }
                    }

                    this.setPosition(origin.add(offset.scale(fraction)));
                    this.setRotation(this.yRot + (float)pose.yaw(), this.xRot + (float)pose.pitch());
                    this.rotation.rotateZ((float)Math.toRadians(-pose.roll()));
                    CameraBasis.updateLegacy(this.rotation, this.forwards, this.up, this.left);
                }
            }
        }
    }

    @Unique
    private boolean fieldlens$emptyMountSpace(Vec3 origin, Vec3 offset) {
        int x0 = Mth.floor(origin.x + Math.min(0.0, offset.x) - 0.06);
        int x1 = Mth.floor(origin.x + Math.max(0.0, offset.x) + 0.06);
        int y0 = Mth.floor(origin.y + Math.min(0.0, offset.y) - 0.06);
        int y1 = Mth.floor(origin.y + Math.max(0.0, offset.y) + 0.06);
        int z0 = Mth.floor(origin.z + Math.min(0.0, offset.z) - 0.06);
        int z1 = Mth.floor(origin.z + Math.max(0.0, offset.z) + 0.06);
        ClientLevel level = Minecraft.getInstance().level;
        CollisionContext context = CollisionContext.of(Minecraft.getInstance().player);

        for (int z = z0; z <= z1; z++) {
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    if (!level.getBlockState(this.fieldlens$probeBlock.set(x, y, z)).getVisualShape(level, this.fieldlens$probeBlock, context).isEmpty()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }
}
