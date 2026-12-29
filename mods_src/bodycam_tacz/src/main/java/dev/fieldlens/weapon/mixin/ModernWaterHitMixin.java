package dev.fieldlens.weapon.mixin;

import dev.fieldlens.weapon.WeaponWaterEffects;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.particle.HitBlockEffectHandler"},
    remap = false
)
public abstract class ModernWaterHitMixin {
    @Inject(
        method = {"handle"},
        at = {@At("HEAD")}
    )
    private static void bodycam$water(
        ClientLevel level, Vec3 point, Direction face, BlockPos block, String ammo, String gun, String display, boolean incendiary, CallbackInfo ci
    ) {
        WeaponWaterEffects.hit(point, gun);
    }
}
