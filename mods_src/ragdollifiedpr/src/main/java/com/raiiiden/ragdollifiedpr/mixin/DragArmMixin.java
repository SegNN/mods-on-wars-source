package com.raiiiden.ragdollifiedpr.mixin;

import com.raiiiden.ragdollifiedpr.client.DragArmPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({HumanoidModel.class})
public abstract class DragArmMixin {
    @Inject(
        method = {"setupAnim"},
        at = {@At("TAIL")}
    )
    private void ragdollifiedpr$reachForDraggedBody(
        LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci
    ) {
        DragArmPose.applyThirdPerson((HumanoidModel<?>)(Object)this, entity);
    }
}
