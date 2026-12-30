package com.flpv.mixin;

import com.flpv.couple.FLPVCarry;
import com.flpv.hangar.FLPVHangarSessions;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.admin.FLPVVanish;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Entity.class})
public class EntityTrackingMixin {
   @Inject(
      method = {"broadcastToPlayer", "m_6459_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$hideForeignShowroom(ServerPlayer var1, CallbackInfoReturnable<Boolean> var2) {
      Entity var3 = (Entity)(Object)this;
      if (FLPVHangarSessions.hiddenFrom(var3, var1) || FLPVSpawnZone.hidesPlayer(var3, var1) && !FLPVCarry.together(var3, var1) || FLPVVanish.hides(var3, var1)
         )
       {
         var2.setReturnValue(false);
      }
   }
}
