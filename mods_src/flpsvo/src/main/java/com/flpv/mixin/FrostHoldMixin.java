package com.flpv.mixin;

import com.fpsvo.weather.FrostHold;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {LivingEntity.class},
   priority = 500
)
public abstract class FrostHoldMixin implements FrostHold {
   @Unique
   private static final UUID flpv$FROST = UUID.fromString("1eaf83ff-7207-4596-b37a-d7a07b3ec4ce");
   @Unique
   private int flpv$frostUntil;
   @Unique
   private boolean flpv$frostKept;

   @Override
   public void flpv$holdFrost(int var1) {
      this.flpv$frostUntil = var1;
   }

   @Override
   public boolean flpv$frostHeld() {
      return ((LivingEntity)(Object)this).tickCount < this.flpv$frostUntil;
   }

   @ModifyArg(
      method = {"aiStep", "m_8107_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;setTicksFrozen(I)V",
         remap = false
      ),
      remap = false,
      require = 0
   )
   private int flpv$noThaw(int var1) {
      return this.flpv$frostHeld() ? ((LivingEntity)(Object)this).getTicksFrozen() : var1;
   }

   @ModifyArg(
      method = {"aiStep", "m_8107_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;m_146917_(I)V",
         remap = false
      ),
      remap = false,
      require = 0
   )
   private int flpv$noThawSrg(int var1) {
      return this.flpv$frostHeld() ? ((LivingEntity)(Object)this).getTicksFrozen() : var1;
   }

   @Inject(
      method = {"removeFrost", "m_147225_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$keepFrost(CallbackInfo var1) {
      this.flpv$frostKept = false;
      LivingEntity var2 = (LivingEntity)(Object)this;
      if (this.flpv$frostUntil != 0 && this.flpv$frostHeld() && var2.getTicksFrozen() > 0) {
         AttributeInstance var3 = var2.getAttribute(Attributes.MOVEMENT_SPEED);
         AttributeModifier var4 = var3 == null ? null : var3.getModifier(flpv$FROST);
         if (var4 != null && var4.getAmount() == -0.05F * var2.getPercentFrozen()) {
            this.flpv$frostKept = true;
            var1.cancel();
         }
      }
   }

   @Inject(
      method = {"tryAddFrost", "m_147226_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$frostIsThere(CallbackInfo var1) {
      if (this.flpv$frostKept) {
         var1.cancel();
      }
   }
}
