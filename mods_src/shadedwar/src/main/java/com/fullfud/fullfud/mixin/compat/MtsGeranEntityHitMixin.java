package com.fullfud.fullfud.mixin.compat;

import com.fullfud.fullfud.core.MtsGeranHitBridge;
import minecrafttransportsimulator.baseclasses.Damage;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(
   targets = {"mcinterface1201.WrapperEntity"},
   remap = false
)
public abstract class MtsGeranEntityHitMixin {
   @Redirect(
      method = {"attack"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"
      ),
      require = 0
   )
   private boolean fullfud$geranBullet(Entity entity, DamageSource source, float amount, Damage damage) {
      return MtsGeranHitBridge.hurt(entity, source, amount, damage);
   }

   @Redirect(
      method = {"attack"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"
      ),
      require = 0
   )
   private boolean fullfud$geranBulletSrg(Entity entity, DamageSource source, float amount, Damage damage) {
      return MtsGeranHitBridge.hurt(entity, source, amount, damage);
   }
}
