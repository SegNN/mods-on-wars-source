package ru.liko.tacz_mechanics.mixin.movement;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.movement.MovementStateManager;
import ru.liko.tacz_mechanics.movement.PlayerState;
import ru.liko.tacz_mechanics.movement.client.MovementClientHandler;

@Mixin({HumanoidModel.class})
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow
    @Final
    public ModelPart leftLeg;
    @Shadow
    @Final
    public ModelPart rightLeg;
    @Shadow
    @Final
    public ModelPart leftArm;
    @Shadow
    @Final
    public ModelPart rightArm;
    @Shadow
    @Final
    public ModelPart head;

    @Inject(
        method = {"setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"},
        at = {@At("TAIL")}
    )
    private void adjustAnimations(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (Config.Movement.enabled) {
            if (entity instanceof Player player) {
                PlayerState state = MovementClientHandler.getStateForPlayer(player);
                if (state == null) {
                    state = MovementStateManager.get(player.getUUID());
                }

                if (state != null) {
                    state.updateOffset();
                    float probeOffset = state.getProbeOffset();
                    if (state.isSitting()) {
                        this.rightLeg.xRot = -1.4137167F;
                        this.rightLeg.yRot = (float) (Math.PI / 10);
                        this.rightLeg.zRot = 0.07853982F;
                        this.leftLeg.xRot = -1.4137167F;
                        this.leftLeg.yRot = (float) (-Math.PI / 10);
                        this.leftLeg.zRot = -0.07853982F;
                    }

                    if (state.isCrawling()) {
                        this.head.xRot--;
                        this.rightArm.xRot *= 0.2F;
                        this.leftArm.xRot *= 0.2F;
                        this.rightArm.xRot += (float) Math.PI;
                        this.leftArm.xRot += (float) Math.PI;
                        this.rightLeg.xRot *= 0.2F;
                        this.leftLeg.xRot *= 0.2F;
                    }

                    if (probeOffset >= 0.0F) {
                        this.rightLeg.zRot += (float)(probeOffset * 20.0F * Math.PI / 180.0);
                    } else {
                        this.leftLeg.zRot += (float)(probeOffset * 20.0F * Math.PI / 180.0);
                    }
                }
            }
        }
    }
}
