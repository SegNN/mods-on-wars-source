package com.fpsvo.net;

import com.fpsvo.weather.SvoWeatherData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class SvoNet {
   private static final String V = "1";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("fpsvo", "main"), () -> "1", NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1")
   );

   private SvoNet() {
   }

   public static void init() {
      CHANNEL.messageBuilder(SvoNet.Weather.class, 0, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(SvoNet.Weather::write)
         .decoder(SvoNet.Weather::read)
         .consumerMainThread(SvoNet.Weather::handle)
         .add();
   }

   public static void send(ServerPlayer var0, SvoNet.Weather var1) {
      if (CHANNEL.isRemotePresent(var0.connection.connection)) {
         CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), var1);
      }
   }

   public record Weather(int state, float target, float windYaw, boolean snap, int storm) {
      void write(FriendlyByteBuf var1) {
         var1.writeByte(this.state);
         var1.writeFloat(this.target);
         var1.writeFloat(this.windYaw);
         var1.writeBoolean(this.snap);
         var1.writeByte(this.storm);
      }

      static SvoNet.Weather read(FriendlyByteBuf var0) {
         return new SvoNet.Weather(var0.readByte(), var0.readFloat(), var0.readFloat(), var0.readBoolean(), var0.isReadable() ? var0.readByte() : 0);
      }

      void handle(Supplier<Context> var1) {
         SvoWeatherData.state = this.state;
         SvoWeatherData.storm = this.storm;
         SvoWeatherData.target = this.target;
         SvoWeatherData.windYaw = this.windYaw;
         if (this.snap) {
            SvoWeatherData.snap = true;
         }

         SvoWeatherData.lastPacketMs = System.currentTimeMillis();
         ((Context)var1.get()).setPacketHandled(true);
      }
   }
}
