package com.flpv.mixin;

import java.util.Set;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerGamePacketListenerImpl.class})
public abstract class TeleportStaysMixin {
   @Inject(
      method = {"teleport(DDDFFLjava/util/Set;)V", "m_9780_(DDDFFLjava/util/Set;)V"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$stay(double var1, double var3, double var5, float var7, float var8, Set<?> var9, CallbackInfo var10) {
      ((ServerGamePacketListenerImpl)(Object)this).resetPosition();
   }
}
