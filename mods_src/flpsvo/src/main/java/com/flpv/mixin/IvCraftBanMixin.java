package com.flpv.mixin;

import com.flpv.server.FLPVCraftBan;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import minecrafttransportsimulator.mcinterface.IWrapperPlayer;
import minecrafttransportsimulator.packets.instances.PacketPlayerCraftItem;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {PacketPlayerCraftItem.class},
   remap = false
)
public abstract class IvCraftBanMixin {
   @Inject(
      method = {"handle(Lminecrafttransportsimulator/mcinterface/AWrapperWorld;Lminecrafttransportsimulator/entities/components/AEntityD_Definable;Lminecrafttransportsimulator/mcinterface/IWrapperPlayer;)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$noCraft(AWrapperWorld var1, AEntityD_Definable<?> var2, IWrapperPlayer var3, CallbackInfoReturnable<Boolean> var4) {
      if (!var1.isClient() && var3 instanceof WrapperEntity var5) {
         if (InterfaceInterface.toExternal(var5) instanceof ServerPlayer var6 && FLPVCraftBan.banned(var6)) {
            FLPVCraftBan.tell(var6);
            var4.setReturnValue(false);
         }
      }
   }
}
