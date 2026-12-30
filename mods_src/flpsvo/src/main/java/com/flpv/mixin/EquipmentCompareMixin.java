package com.flpv.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntity.class})
public abstract class EquipmentCompareMixin {
   @Unique
   private ItemStack[] flpv$worn;
   @Unique
   private int flpv$slot;

   @Inject(
      method = {"collectEquipmentChanges", "m_21319_"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void flpv$firstSlot(CallbackInfoReturnable<?> var1) {
      this.flpv$slot = 0;
   }

   @Inject(
      method = {"equipmentHasChanged", "m_246525_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$sameStack(ItemStack var1, ItemStack var2, CallbackInfoReturnable<Boolean> var3) {
      if (this.flpv$worn == null) {
         this.flpv$worn = new ItemStack[8];
      }

      int var4 = this.flpv$slot++ & 7;
      boolean var5 = this.flpv$worn[var4] == var2;
      this.flpv$worn[var4] = var2;
      if (var5 && (((Entity)(Object)this).tickCount + var4 & 3) != 0 && var1.getItem() == var2.getItem() && var1.getCount() == var2.getCount()) {
         var3.setReturnValue(false);
      }
   }
}
