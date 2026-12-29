package com.irondrone.mixin;

import com.irondrone.client.FpvHold;
import com.irondrone.client.YolkaPlayerLayer;
import com.irondrone.item.ControlTabletItem;
import com.irondrone.item.ManpadsItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({HumanoidModel.class})
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Inject(
        method = {"setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"},
        at = {@At("TAIL")}
    )
    private void irondrone$shoulderLauncher(
        T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci
    ) {
        if (entity.getMainHandItem().getItem() instanceof ManpadsItem) {
            HumanoidModel<?> model = (HumanoidModel<?>)(Object)this;
            if (YolkaPlayerLayer.held(entity)) {
                YolkaPlayerLayer.arms(model, entity, ageInTicks);
            } else {
                boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
                ModelPart grip = right ? model.rightArm : model.leftArm;
                ModelPart support = right ? model.leftArm : model.rightArm;
                grip.yRot = model.head.yRot;
                grip.xRot = (float) (-Math.PI / 2) + model.head.xRot;
                support.yRot = (right ? 0.97F : -0.97F) + model.head.yRot;
                support.xRot = -1.6107963F + model.head.xRot;
            }
        }
    }

    @Inject(
        method = {"setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"},
        at = {@At("TAIL")}
    )
    private void irondrone$laptop(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity.getMainHandItem().getItem() instanceof ManpadsItem) && ControlTabletItem.held(entity)) {
            HumanoidModel<?> model = (HumanoidModel<?>)(Object)this;
            float pitch = -0.9F + (model.crouching ? 0.4F : 0.0F);
            model.rightArm.xRot = pitch;
            model.leftArm.xRot = pitch;
            model.rightArm.yRot = -0.0822F;
            model.leftArm.yRot = 0.0822F;
            model.rightArm.zRot = 0.0F;
            model.leftArm.zRot = 0.0F;
        }
    }

    @Inject(
        method = {"setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"},
        at = {@At("TAIL")}
    )
    private void irondrone$fpvController(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity.getMainHandItem().getItem() instanceof ManpadsItem) && !ControlTabletItem.held(entity)) {
            FpvHold.arms((HumanoidModel<?>)(Object)this, entity, ageInTicks);
        }
    }
}
