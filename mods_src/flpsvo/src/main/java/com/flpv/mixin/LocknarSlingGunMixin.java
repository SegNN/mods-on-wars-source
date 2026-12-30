package com.flpv.mixin;

import com.flpv.client.gunpose.GunLayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.locknar.taczammocheck.tactical.client.ThirdPersonWeaponSwitchClient"},
   remap = false
)
public class LocknarSlingGunMixin {
   @Inject(
      method = {"getFrontSlingStack", "getHolsterOutgoingGun"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$ours(CallbackInfoReturnable<ItemStack> var0) {
      if (GunLayer.on()) {
         var0.setReturnValue(ItemStack.EMPTY);
      }
   }
}
