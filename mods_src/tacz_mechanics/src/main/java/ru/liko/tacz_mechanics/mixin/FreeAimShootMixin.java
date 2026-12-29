package ru.liko.tacz_mechanics.mixin;

import com.tacz.guns.item.ModernKineticGunScriptAPI;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.server.FreeAimServerHandler;

@Mixin(
    value = {ModernKineticGunScriptAPI.class},
    remap = false
)
public abstract class FreeAimShootMixin {
    @Shadow
    private Supplier<Float> pitchSupplier;
    @Shadow
    private Supplier<Float> yawSupplier;
    @Shadow
    private LivingEntity shooter;

    @ModifyVariable(
        method = {"shootOnce"},
        at = @At("STORE"),
        ordinal = 0,
        name = {"pitch"}
    )
    private float modifyShootPitch(float originalPitch) {
        if (!Config.FreeAim.enabled) {
            return originalPitch;
        } else {
            return this.shooter instanceof ServerPlayer serverPlayer ? FreeAimServerHandler.getAdjustedPitch(serverPlayer, originalPitch) : originalPitch;
        }
    }

    @ModifyVariable(
        method = {"shootOnce"},
        at = @At("STORE"),
        ordinal = 0,
        name = {"yaw"}
    )
    private float modifyShootYaw(float originalYaw) {
        if (!Config.FreeAim.enabled) {
            return originalYaw;
        } else {
            return this.shooter instanceof ServerPlayer serverPlayer ? FreeAimServerHandler.getAdjustedYaw(serverPlayer, originalYaw) : originalYaw;
        }
    }
}
