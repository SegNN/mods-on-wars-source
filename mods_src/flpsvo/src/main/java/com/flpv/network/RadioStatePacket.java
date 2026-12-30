package com.flpv.network;

import com.flpv.compat.voicechat.FLPVVoicechatPlugin;
import com.flpv.compat.voicechat.RadioMode;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVRadio;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public record RadioStatePacket(RadioMode mode, boolean active) {
   public static void encode(RadioStatePacket var0, FriendlyByteBuf var1) {
      var1.writeEnum(var0.mode);
      var1.writeBoolean(var0.active);
   }

   public static RadioStatePacket decode(FriendlyByteBuf var0) {
      return new RadioStatePacket((RadioMode)var0.readEnum(RadioMode.class), var0.readBoolean());
   }

   public static void handle(RadioStatePacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> {
         ServerPlayer var2 = ((Context)var1.get()).getSender();
         if (var2 != null && !var0.active) {
            FLPVVoicechatPlugin.setServerRadioState(var2.getUUID(), RadioMode.NONE);
         }

         if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID()) && var2.isAlive() && !var2.isSpectator()) {
            if (var0.active && !FLPVRadio.canSpeak(var2, var0.mode)) {
               FLPVVoicechatPlugin.setServerRadioState(var2.getUUID(), RadioMode.NONE);
            } else {
               FLPVVoicechatPlugin.setServerRadioState(var2.getUUID(), var0.active ? var0.mode : RadioMode.NONE);
               if (var2.server != null) {
                  RadioSyncPacket var3 = new RadioSyncPacket(var2.getUUID(), var0.mode, var0.active);
                  Set<UUID> var4 = FLPVRadio.receivers(var2, var0.mode);
                  var4.remove(var2.getUUID());

                  for (UUID var6 : var4) {
                     ServerPlayer var7 = var2.server.getPlayerList().getPlayer(var6);
                     if (var7 != null) {
                        FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var7), var3);
                     }
                  }
               }
            }
         }
      });
      ((Context)var1.get()).setPacketHandled(true);
   }
}
