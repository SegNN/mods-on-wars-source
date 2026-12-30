package com.flpv.mixin;

import com.flpv.server.perf.ChunkLoop;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ServerGamePacketListenerImpl.class},
   priority = 500
)
public abstract class PlayerWalkMixin {
   @Inject(
      method = {"handleMovePlayer", "m_7185_"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerChunkCache;move(Lnet/minecraft/server/level/ServerPlayer;)V",
         remap = false
      )},
      remap = false,
      require = 0
   )
   private void flpv$step(ServerboundMovePlayerPacket var1, CallbackInfo var2) {
      ChunkLoop.walking = true;
   }

   @Inject(
      method = {"handleMovePlayer", "m_7185_"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerChunkCache;m_8385_(Lnet/minecraft/server/level/ServerPlayer;)V",
         remap = false
      )},
      remap = false,
      require = 0
   )
   private void flpv$stepSrg(ServerboundMovePlayerPacket var1, CallbackInfo var2) {
      ChunkLoop.walking = true;
   }
}
