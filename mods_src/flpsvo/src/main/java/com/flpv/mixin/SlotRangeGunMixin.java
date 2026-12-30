package com.flpv.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Slot.class})
public class SlotRangeGunMixin {
   @Inject(
      method = {"mayPlace(Lnet/minecraft/world/item/ItemStack;)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$noRangeGun(ItemStack var1, CallbackInfoReturnable<Boolean> var2) {
      this.flpv$check(var1, var2);
   }

   @Inject(
      method = {"m_5857_(Lnet/minecraft/world/item/ItemStack;)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   @Dynamic("SRG method name is required in production when no refmap is loaded.")
   private void flpv$noRangeGunSrg(ItemStack var1, CallbackInfoReturnable<Boolean> var2) {
      this.flpv$check(var1, var2);
   }

   private void flpv$check(ItemStack var1, CallbackInfoReturnable<Boolean> var2) {
      if (var1 != null && var1.hasTag() && var1.getTag().getBoolean("FlpvRangeGun") && !(((Slot)(Object)this).container instanceof Inventory)) {
         var2.setReturnValue(false);
      }
   }
}
