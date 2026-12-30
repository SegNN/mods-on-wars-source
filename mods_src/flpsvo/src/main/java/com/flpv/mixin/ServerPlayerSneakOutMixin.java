package com.flpv.mixin;

import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerPlayer.class})
public abstract class ServerPlayerSneakOutMixin {
   @Unique
   private boolean flpv$tap;
   @Unique
   private int flpv$unseen;

   @ModifyVariable(
      method = {"setPlayerInput", "m_8980_"},
      at = @At("HEAD"),
      ordinal = 1,
      argsOnly = true,
      remap = false,
      require = 0
   )
   private boolean flpv$keepTap(boolean var1) {
      ServerPlayer var2 = (ServerPlayer)(Object)this;
      this.flpv$tap = var2.isPassenger() && (var1 || this.flpv$tap && var2.isShiftKeyDown());
      return var1 || this.flpv$tap;
   }

   @Inject(
      method = {"doTick", "m_9240_"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void flpv$vehicleAsleep(CallbackInfo var1) {
      ServerPlayer var2 = (ServerPlayer)(Object)this;
      if (this.flpv$tap && var2.isPassenger() && var2.isShiftKeyDown()) {
         if (++this.flpv$unseen >= 3) {
            this.flpv$unseen = 0;
            this.flpv$tap = false;
            Entity var3 = var2.getVehicle();
            var2.stopRiding();
            var2.setShiftKeyDown(false);
            if (!var2.isPassenger() && var3 != null) {
               var2.connection.send(new ClientboundSetPassengersPacket(var3));
            }
         }
      } else {
         this.flpv$unseen = 0;
      }
   }
}
