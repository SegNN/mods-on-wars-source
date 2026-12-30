package com.flpv.network;

import com.flpv.FLPVSoundEvents;
import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVRadioClient;
import com.flpv.compat.voicechat.FLPVVoicechatPlugin;
import com.flpv.compat.voicechat.RadioMode;
import com.flpv.data.FLPVSquadMember;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent.Context;

public record RadioSyncPacket(UUID playerId, RadioMode mode, boolean active) {
   public static void encode(RadioSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.playerId);
      var1.writeEnum(var0.mode);
      var1.writeBoolean(var0.active);
   }

   public static RadioSyncPacket decode(FriendlyByteBuf var0) {
      return new RadioSyncPacket(var0.readUUID(), (RadioMode)var0.readEnum(RadioMode.class), var0.readBoolean());
   }

   public static void handle(RadioSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get())
         .enqueueWork(
            () -> {
               FLPVVoicechatPlugin.setRadioTalking(var0.playerId(), var0.mode(), var0.active());
               Minecraft var1x = Minecraft.getInstance();
               if (var1x.player != null && var1x.level != null && !var1x.player.getUUID().equals(var0.playerId())) {
                  boolean var2 = false;
                  if (FLPVRadioClient.isOn(var0.mode()) && FLPVRadioClient.canUse(var0.mode())) {
                     if (var0.mode() == RadioMode.OFFICER) {
                        var2 = true;
                     } else if (var0.mode() == RadioMode.SQUAD) {
                        if (FLPVClientData.squad() != null && FLPVClientData.squad().hasSquad()) {
                           for (FLPVSquadMember var4 : FLPVClientData.squad().members()) {
                              if (var4.name() != null) {
                                 PlayerInfo var5 = var1x.getConnection() != null ? var1x.getConnection().getPlayerInfo(var0.playerId()) : null;
                                 if (var5 != null && var5.getProfile().getName().equalsIgnoreCase(var4.name())) {
                                    var2 = true;
                                    break;
                                 }
                              }
                           }
                        }
                     } else if (var0.mode() == RadioMode.COMMANDER) {
                        var2 = true;
                     }
                  }

                  if (var2) {
                     var1x.level
                        .playLocalSound(
                           var1x.player.getX(),
                           var1x.player.getY(),
                           var1x.player.getZ(),
                           var0.active() ? (SoundEvent)FLPVSoundEvents.ON_SOUND_EVENT.get() : (SoundEvent)FLPVSoundEvents.OFF_SOUND_EVENT.get(),
                           SoundSource.PLAYERS,
                           0.6F,
                           1.0F,
                           false
                        );
                  }
               }
            }
         );
      ((Context)var1.get()).setPacketHandled(true);
   }
}
