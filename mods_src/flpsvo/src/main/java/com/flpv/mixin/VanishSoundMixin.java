package com.flpv.mixin;

import com.flpv.server.admin.FLPVVanish;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerList.class})
public abstract class VanishSoundMixin {
   @Inject(
      method = {"broadcast(Lnet/minecraft/world/entity/player/Player;DDDDLnet/minecraft/resources/ResourceKey;Lnet/minecraft/network/protocol/Packet;)V", "m_11241_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$vanishedSounds(
      Player var1, double var2, double var4, double var6, double var8, ResourceKey<Level> var10, Packet<?> var11, CallbackInfo var12
   ) {
      if (var1 instanceof ServerPlayer var13 && (var11 instanceof ClientboundSoundPacket || var11 instanceof ClientboundSoundEntityPacket)) {
         if (FLPVVanish.isVanished(var13.getUUID())) {
            for (ServerPlayer var15 : ((PlayerList)(Object)this).getPlayers()) {
               if (var15 != var13 && var15.level().dimension() == var10 && var15.hasPermissions(2)) {
                  double var16 = var2 - var15.getX();
                  double var18 = var4 - var15.getY();
                  double var20 = var6 - var15.getZ();
                  if (var16 * var16 + var18 * var18 + var20 * var20 < var8 * var8) {
                     var15.connection.send(var11);
                  }
               }
            }

            var12.cancel();
         }
      }
   }
}
