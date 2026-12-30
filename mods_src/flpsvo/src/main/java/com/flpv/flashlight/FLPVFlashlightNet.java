package com.flpv.flashlight;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class FLPVFlashlightNet {
   private static final String PROTOCOL_VERSION = "1";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("flpv", "flashlight"), () -> "1", NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1")
   );

   private FLPVFlashlightNet() {
   }

   public static void register() {
      CHANNEL.messageBuilder(FLPVFlashlightNet.SetPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVFlashlightNet.SetPacket::encode)
         .decoder(FLPVFlashlightNet.SetPacket::decode)
         .consumerMainThread(FLPVFlashlightNet.SetPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVFlashlightNet.StatePacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVFlashlightNet.StatePacket::encode)
         .decoder(FLPVFlashlightNet.StatePacket::decode)
         .consumerMainThread(FLPVFlashlightNet.StatePacket::handle)
         .add();
   }

   public record SetPacket(boolean on) {
      static void encode(FLPVFlashlightNet.SetPacket var0, FriendlyByteBuf var1) {
         var1.writeBoolean(var0.on);
      }

      static FLPVFlashlightNet.SetPacket decode(FriendlyByteBuf var0) {
         return new FLPVFlashlightNet.SetPacket(var0.readBoolean());
      }

      static void handle(FLPVFlashlightNet.SetPacket var0, Supplier<Context> var1) {
         Context var2 = (Context)var1.get();
         if (var2.getSender() != null) {
            FLPVFlashlightServer.set(var2.getSender(), var0.on);
         }

         var2.setPacketHandled(true);
      }
   }

   public record StatePacket(UUID player, boolean on) {
      static void encode(FLPVFlashlightNet.StatePacket var0, FriendlyByteBuf var1) {
         var1.writeUUID(var0.player);
         var1.writeBoolean(var0.on);
      }

      static FLPVFlashlightNet.StatePacket decode(FriendlyByteBuf var0) {
         return new FLPVFlashlightNet.StatePacket(var0.readUUID(), var0.readBoolean());
      }

      static void handle(FLPVFlashlightNet.StatePacket var0, Supplier<Context> var1) {
         FLPVFlashlightState.accept(var0.player, var0.on);
         ((Context)var1.get()).setPacketHandled(true);
      }
   }
}
