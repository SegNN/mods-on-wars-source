package com.flpv.mixin;

import com.flpv.server.combat.FLPVVehicleTeamFire;
import java.util.function.Supplier;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import net.minecraftforge.network.NetworkEvent.Context;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   targets = {"mcinterface1201.InterfacePacket"},
   remap = false
)
public abstract class TkIvPacketSenderMixin {
   @Inject(
      method = {"getServerWorld"},
      at = {@At("HEAD")},
      require = 0
   )
   private static void flpv$tkSender(Supplier<Context> var0, CallbackInfoReturnable<AWrapperWorld> var1) {
      try {
         FLPVVehicleTeamFire.notePacketSender(((Context)var0.get()).getSender());
      } catch (Throwable var3) {
      }
   }
}
