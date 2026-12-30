package com.flpv.voice;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public final class VoiceTunnelPackets {
   public static final String APP = "voice";
   public static final int MAX = 2100;
   public static final byte[] BEAT = new byte[0];
   public static volatile BiConsumer<ServerPlayer, byte[]> server;
   public static volatile Consumer<byte[]> client;

   private VoiceTunnelPackets() {
   }

   public record Down(byte[] data) {
      public static void encode(VoiceTunnelPackets.Down var0, FriendlyByteBuf var1) {
         var1.writeByteArray(var0.data);
      }

      public static VoiceTunnelPackets.Down decode(FriendlyByteBuf var0) {
         return new VoiceTunnelPackets.Down(var0.readByteArray(4096));
      }

      public static void handle(VoiceTunnelPackets.Down var0, Supplier<Context> var1) {
         Consumer var2 = VoiceTunnelPackets.client;
         if (var2 != null) {
            var2.accept(var0.data);
         }

         ((Context)var1.get()).setPacketHandled(true);
      }
   }

   public record Up(byte[] data) {
      public static void encode(VoiceTunnelPackets.Up var0, FriendlyByteBuf var1) {
         var1.writeByteArray(var0.data);
      }

      public static VoiceTunnelPackets.Up decode(FriendlyByteBuf var0) {
         return new VoiceTunnelPackets.Up(var0.readByteArray(2100));
      }

      public static void handle(VoiceTunnelPackets.Up var0, Supplier<Context> var1) {
         BiConsumer var2 = VoiceTunnelPackets.server;
         ServerPlayer var3 = ((Context)var1.get()).getSender();
         if (var2 != null && var3 != null) {
            var2.accept(var3, var0.data);
         }

         ((Context)var1.get()).setPacketHandled(true);
      }
   }
}
