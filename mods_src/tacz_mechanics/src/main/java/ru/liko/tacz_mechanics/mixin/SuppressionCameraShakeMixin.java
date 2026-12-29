package ru.liko.tacz_mechanics.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.client.suppression.SuppressionHandler;

@Mixin({Camera.class})
public class SuppressionCameraShakeMixin {
    @Shadow
    private float yRot;
    @Shadow
    private float xRot;

    @Inject(
        method = {"setup"},
        at = {@At("TAIL")}
    )
    private void applySuppressionKick(BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        if (Config.Suppression.enabled) {
            if (entity instanceof Player) {
                if (!detached) {
                    float kickYaw = SuppressionHandler.getKickYaw(partialTick);
                    float kickPitch = SuppressionHandler.getKickPitch(partialTick);
                }
            }
        }
    }
}
