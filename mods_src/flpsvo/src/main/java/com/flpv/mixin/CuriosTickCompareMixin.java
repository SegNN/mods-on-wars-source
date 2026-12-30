package com.flpv.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(
   targets = {"top.theillusivec4.curios.common.event.CuriosEventHandler"},
   remap = false
)
public abstract class CuriosTickCompareMixin {
   @Redirect(
      method = {"lambda$tick$34"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/item/ItemStack;m_41728_(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z",
         remap = false
      ),
      require = 0,
      remap = false
   )
   private static boolean flpv$cheapMatches(ItemStack var0, ItemStack var1) {
      if (var0 == var1) {
         return true;
      } else if (!var0.isEmpty() && !var1.isEmpty()) {
         if (var0.getItem() == var1.getItem() && var0.getCount() == var1.getCount()) {
            CompoundTag var2 = var0.getTag();
            CompoundTag var3 = var1.getTag();
            if (var2 == null == (var3 == null) && (var2 == null || var2.size() == var3.size())) {
               MinecraftServer var4 = ServerLifecycleHooks.getCurrentServer();
               int var5 = var4 == null ? 0 : (var4.getTickCount() + (System.identityHashCode(var0) & 65535)) % 20;
               if ((var5 & 3) != 0) {
                  return true;
               } else if (var2 != null && !var2.equals(var3)) {
                  return false;
               } else {
                  return var5 != 0 ? true : ItemStack.matches(var0, var1);
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return var0.isEmpty() && var1.isEmpty();
      }
   }
}
