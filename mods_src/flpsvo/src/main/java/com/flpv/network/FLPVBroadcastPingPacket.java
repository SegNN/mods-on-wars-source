package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVBroadcastPingPacket(double x, double y, double z, String senderName, boolean map) {
   public static void encode(FLPVBroadcastPingPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeUtf(var0.senderName);
      var1.writeBoolean(var0.map);
   }

   public static FLPVBroadcastPingPacket decode(FriendlyByteBuf var0) {
      return new FLPVBroadcastPingPacket(var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readUtf(256), var0.isReadable() && var0.readBoolean());
   }

   public static void handle(FLPVBroadcastPingPacket var0, Supplier<Context> var1) {
      ((Context)var1.get())
         .enqueueWork(
            () -> DistExecutor.safeRunWhenOn(
               Dist.CLIENT,
               () -> () -> {
                  FLPVClientData.addPing(var0.x(), var0.y(), var0.z(), var0.senderName(), 15000L, var0.map());
                  Minecraft var1x = Minecraft.getInstance();
                  if (var1x.player != null && var1x.level != null && var0.map()) {
                     var1x.level
                        .playLocalSound(
                           var1x.player.getX(),
                           var1x.player.getY(),
                           var1x.player.getZ(),
                           SoundEvents.EXPERIENCE_ORB_PICKUP,
                           SoundSource.PLAYERS,
                           0.6F,
                           0.8F,
                           false
                        );
                  } else if (var1x.player != null && var1x.level != null) {
                     var1x.level.playLocalSound(var0.x(), var0.y(), var0.z(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 9.5F, 1.0F, false);
                  }
               }
            )
         );
      ((Context)var1.get()).setPacketHandled(true);
   }
}
