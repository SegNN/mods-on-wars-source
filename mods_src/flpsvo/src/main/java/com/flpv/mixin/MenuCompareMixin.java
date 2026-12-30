package com.flpv.mixin;

import com.flpv.server.perf.MenuCopies;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {AbstractContainerMenu.class},
   priority = 500
)
public abstract class MenuCompareMixin {
   @Unique
   private int flpv$pass;
   @Unique
   private ItemStack flpv$was;
   @Unique
   private ItemStack flpv$is;

   @Inject(
      method = {"broadcastChanges", "m_38946_", "broadcastFullState", "m_182423_"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void flpv$count(CallbackInfo var1) {
      this.flpv$pass++;
      this.flpv$was = this.flpv$is = null;
   }

   @Redirect(
      method = {"triggerSlotListeners", "m_150407_", "synchronizeSlotToRemote", "m_150435_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/item/ItemStack;matches(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z",
         remap = false
      ),
      remap = false,
      require = 0
   )
   private boolean flpv$cheap(ItemStack var1, ItemStack var2, int var3, ItemStack var4, Supplier<ItemStack> var5) {
      return this.flpv$same(var1, var2, var3);
   }

   @Redirect(
      method = {"triggerSlotListeners", "m_150407_", "synchronizeSlotToRemote", "m_150435_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/item/ItemStack;m_41728_(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z",
         remap = false
      ),
      remap = false,
      require = 0
   )
   private boolean flpv$cheapSrg(ItemStack var1, ItemStack var2, int var3, ItemStack var4, Supplier<ItemStack> var5) {
      return this.flpv$same(var1, var2, var3);
   }

   @Unique
   private boolean flpv$same(ItemStack var1, ItemStack var2, int var3) {
      if (var1 == var2 || (this.flpv$pass + var3 & 3) == 0) {
         return var1 == var2 || this.flpv$whole(var1, var2, var3);
      } else if (var1.isEmpty() || var2.isEmpty()) {
         return ItemStack.matches(var1, var2);
      } else if (var1.getItem() == var2.getItem() && var1.getCount() == var2.getCount()) {
         CompoundTag var4 = var1.getTag();
         CompoundTag var5 = var2.getTag();
         if (var4 != null && var5 != null && var4.size() == var5.size()) {
            Slot var6 = (Slot)((AbstractContainerMenu)(Object)this).slots.get(var3);
            return !(var6.container instanceof Inventory var7 && var7.getItem(var7.selected) == var2 && !this.flpv$whole(var1, var2, var3));
         } else {
            return ItemStack.matches(var1, var2);
         }
      } else {
         return false;
      }
   }

   @Unique
   private boolean flpv$whole(ItemStack var1, ItemStack var2, int var3) {
      ItemStack var4 = this.flpv$is == var2 ? this.flpv$was : null;
      this.flpv$was = this.flpv$is = null;
      if (var4 == var1) {
         return true;
      } else if (!ItemStack.matches(var1, var2)) {
         return false;
      } else {
         if (var4 == null) {
            this.flpv$was = var1;
            this.flpv$is = var2;
         } else {
            MenuCopies.join((AbstractContainerMenu)(Object)this, var3, var4, var1);
         }

         return true;
      }
   }
}
