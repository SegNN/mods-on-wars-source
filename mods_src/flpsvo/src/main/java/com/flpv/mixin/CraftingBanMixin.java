package com.flpv.mixin;

import com.flpv.server.FLPVCraftBan;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({CraftingMenu.class})
public class CraftingBanMixin {
   private static final String FLPV_ARGS = "(Lnet/minecraft/world/inventory/AbstractContainerMenu;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/world/inventory/ResultContainer;)V";

   @Inject(
      method = {"slotChangedCraftingGrid(Lnet/minecraft/world/inventory/AbstractContainerMenu;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/world/inventory/ResultContainer;)V"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$noCraft(AbstractContainerMenu var0, Level var1, Player var2, CraftingContainer var3, ResultContainer var4, CallbackInfo var5) {
      flpv$refuse(var1, var2, var3, var4, var5);
   }

   @Inject(
      method = {"m_150546_(Lnet/minecraft/world/inventory/AbstractContainerMenu;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/world/inventory/ResultContainer;)V"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   @Dynamic("SRG method name is required in production when no refmap is loaded.")
   private static void flpv$noCraftSrg(AbstractContainerMenu var0, Level var1, Player var2, CraftingContainer var3, ResultContainer var4, CallbackInfo var5) {
      flpv$refuse(var1, var2, var3, var4, var5);
   }

   private static void flpv$refuse(Level var0, Player var1, CraftingContainer var2, ResultContainer var3, CallbackInfo var4) {
      if (!var0.isClientSide && FLPVCraftBan.banned(var1)) {
         var3.setItem(0, ItemStack.EMPTY);
         FLPVCraftBan.gridRefused((ServerPlayer)var1, var2);
         var4.cancel();
      }
   }
}
