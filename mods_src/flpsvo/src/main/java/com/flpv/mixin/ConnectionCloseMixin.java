package com.flpv.mixin;

import io.netty.channel.ChannelFuture;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({Connection.class})
public abstract class ConnectionCloseMixin {
   @Redirect(
      method = {"disconnect", "m_129507_"},
      at = @At(
         value = "INVOKE",
         target = "Lio/netty/channel/ChannelFuture;awaitUninterruptibly()Lio/netty/channel/ChannelFuture;"
      ),
      remap = false,
      require = 0
   )
   private ChannelFuture flpv$doNotWait(ChannelFuture var1) {
      return var1;
   }
}
