package ru.liko.tacz_mechanics.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.client.renderer.item.GunItemRendererWrapper;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.client.freeaim.FreeAimHandler;

@Mixin(
    value = {GunItemRendererWrapper.class},
    remap = false
)
public class FreeAimGunModelMixin {
    @Unique
    private static boolean taczMechanics$pushed;

    @Inject(
        method = {"renderFirstPerson"},
        at = {@At("HEAD")},
        require = 0
    )
    private void taczMechanics$pushAndRotate(
        LocalPlayer player,
        ItemStack stack,
        ItemDisplayContext ctx,
        PoseStack poseStack,
        MultiBufferSource bufferSource,
        int light,
        float partialTick,
        CallbackInfo ci
    ) {
        taczMechanics$pushed = false;
        if (Config.FreeAim.enabled && stack.getItem() instanceof AbstractGunItem) {
            try {
                FreeAimHandler handler = FreeAimHandler.getInstance();
                float pitchOffset = handler.getInterpolatedPitch(partialTick);
                float yawOffset = handler.getInterpolatedYaw(partialTick);
                if (Math.abs(pitchOffset) < 0.001F && Math.abs(yawOffset) < 0.001F) {
                    return;
                }

                float aimingProgress = 0.0F;

                try {
                    aimingProgress = IClientPlayerGunOperator.fromLocalPlayer(player).getClientAimingProgress(partialTick);
                } catch (Exception var19) {
                }

                float aimFactor = 1.0F - aimingProgress * 0.7F;
                float pitchSens = 0.5F;
                float yawSens = 0.4F;
                float pivotZ = 0.3F;
                float pivotY = -0.1F;
                poseStack.pushPose();
                taczMechanics$pushed = true;
                poseStack.translate(0.0F, pivotY, pivotZ);
                poseStack.mulPose(Axis.XP.rotationDegrees(-pitchOffset * pitchSens * aimFactor));
                poseStack.mulPose(Axis.YP.rotationDegrees(yawOffset * yawSens * aimFactor));
                poseStack.translate(0.0F, -pivotY, -pivotZ);
            } catch (Exception var20) {
                if (taczMechanics$pushed) {
                    try {
                        poseStack.popPose();
                    } catch (Exception var18) {
                    }

                    taczMechanics$pushed = false;
                }
            }
        }
    }

    @Inject(
        method = {"renderFirstPerson"},
        at = {@At("TAIL")},
        require = 0
    )
    private void taczMechanics$popPose(
        LocalPlayer player,
        ItemStack stack,
        ItemDisplayContext ctx,
        PoseStack poseStack,
        MultiBufferSource bufferSource,
        int light,
        float partialTick,
        CallbackInfo ci
    ) {
        if (taczMechanics$pushed) {
            taczMechanics$pushed = false;

            try {
                poseStack.popPose();
            } catch (Exception var10) {
            }
        }
    }
}
