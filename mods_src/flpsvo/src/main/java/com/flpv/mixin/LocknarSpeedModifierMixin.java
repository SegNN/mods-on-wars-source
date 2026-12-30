package com.flpv.mixin;

import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.locknar.taczammocheck.tactical.server.TaczHighReadyServer"},
   remap = false
)
public abstract class LocknarSpeedModifierMixin {
   @Unique
   private static AttributeInstance flpv$held;
   @Unique
   private static AttributeModifier flpv$old;

   @Redirect(
      method = {"applyMovementSpeed"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;m_22120_(Ljava/util/UUID;)V"
      ),
      remap = false,
      require = 0
   )
   private static void flpv$keep(AttributeInstance var0, UUID var1) {
      flpv$old = var0.getModifier(var1);
      flpv$held = flpv$old == null ? null : var0;
   }

   @Redirect(
      method = {"applyMovementSpeed"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;m_22118_(Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;)V"
      ),
      remap = false,
      require = 0
   )
   private static void flpv$onlyNew(AttributeInstance var0, AttributeModifier var1) {
      AttributeModifier var2 = flpv$held == var0 ? flpv$old : null;
      flpv$held = null;
      flpv$old = null;
      if (var2 != null) {
         if (var2.getAmount() == var1.getAmount() && var2.getOperation() == var1.getOperation()) {
            return;
         }

         var0.removeModifier(var1.getId());
      }

      var0.addTransientModifier(var1);
   }

   @Inject(
      method = {"applyMovementSpeed"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private static void flpv$takeOff(ServerPlayer var0, boolean var1, CallbackInfo var2) {
      if (flpv$held != null) {
         flpv$held.removeModifier(flpv$old.getId());
      }

      flpv$held = null;
      flpv$old = null;
   }
}
