package com.flpv.mixin;

import com.flpv.server.FLPVPatience;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({ServerGamePacketListenerImpl.class})
public abstract class KeepAlivePatienceMixin {
   @ModifyConstant(
      method = {"tick", "m_9933_"},
      constant = {@Constant(
         longValue = 15000L
      )},
      remap = false,
      require = 0
   )
   private long flpv$patience(long var1) {
      return FLPVPatience.keepAlive((ServerGamePacketListenerImpl)(Object)this, var1);
   }

   @ModifyVariable(
      method = {"handleKeepAlive", "m_5683_"},
      at = @At("STORE"),
      ordinal = 0,
      remap = false,
      require = 0
   )
   private int flpv$ping(int var1) {
      return Math.min(var1, 1500);
   }
}
