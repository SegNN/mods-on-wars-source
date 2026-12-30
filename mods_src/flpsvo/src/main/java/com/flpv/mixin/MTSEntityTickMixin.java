package com.flpv.mixin;

import minecrafttransportsimulator.baseclasses.EntityManager;
import minecrafttransportsimulator.entities.components.AEntityA_Base;
import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import minecrafttransportsimulator.entities.instances.EntityPlayerGun;
import minecrafttransportsimulator.items.instances.ItemPartGun;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {EntityManager.class},
   remap = false
)
public abstract class MTSEntityTickMixin {
   @Inject(
      method = {"doTick"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$plainTick(AEntityA_Base var0, CallbackInfo var1) {
      if (!var0.world.isClient()) {
         var1.cancel();
         if (!(var0 instanceof EntityPlayerGun var2 && flpv$emptyHand(var2))) {
            var0.update();
            if (var0 instanceof AEntityD_Definable var3) {
               var3.doPostUpdateLogic();
            }
         }
      }
   }

   @Unique
   private static boolean flpv$emptyHand(EntityPlayerGun var0) {
      if (var0.ticksExisted >= 20L && var0.activeGun == null && var0.parts.isEmpty() && var0.player != null && var0.player.isValid()) {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         return var1 != null && (var1.getTickCount() + var0.uniqueUUID.hashCode()) % 10 != 0 && !(var0.player.getHeldItem() instanceof ItemPartGun);
      } else {
         return false;
      }
   }
}
