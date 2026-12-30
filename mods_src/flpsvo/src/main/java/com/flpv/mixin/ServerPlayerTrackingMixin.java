package com.flpv.mixin;

import com.flpv.hangar.FLPVHangarSessions;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.admin.FLPVVanish;
import com.flpv.server.perf.ChunkLoop;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ServerPlayer.class})
public class ServerPlayerTrackingMixin implements ChunkLoop.Walker {
   @Unique
   private double flpv$lookX;
   @Unique
   private double flpv$lookY;
   @Unique
   private double flpv$lookZ;
   @Unique
   private int flpv$lookAt = -1000;

   @Override
   public boolean flpv$looksAgain() {
      ServerPlayer var1 = (ServerPlayer)(Object)this;
      double var2 = var1.getX() - this.flpv$lookX;
      double var4 = var1.getY() - this.flpv$lookY;
      double var6 = var1.getZ() - this.flpv$lookZ;
      int var8 = var1.server.getTickCount();
      if (var8 - this.flpv$lookAt < 10 && var2 * var2 + var4 * var4 + var6 * var6 < 16.0) {
         return false;
      } else {
         this.flpv$lookAt = var8;
         this.flpv$lookX = var1.getX();
         this.flpv$lookY = var1.getY();
         this.flpv$lookZ = var1.getZ();
         return true;
      }
   }

   @Inject(
      method = {"broadcastToPlayer", "m_6459_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$hidePlayer(ServerPlayer var1, CallbackInfoReturnable<Boolean> var2) {
      ServerPlayer var3 = (ServerPlayer)(Object)this;
      if (FLPVHangarSessions.hiddenFrom(var3, var1) || FLPVSpawnZone.hidesPlayer(var3, var1) || FLPVVanish.hides(var3, var1)) {
         var2.setReturnValue(false);
      }
   }
}
