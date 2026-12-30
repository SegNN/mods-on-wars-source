package com.flpv.scope;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class FLPVLpvoNet {
   private static final String PROTOCOL_VERSION = "1";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("flpv", "scopes"), () -> "1", NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1")
   );

   private FLPVLpvoNet() {
   }

   public static void register() {
      CHANNEL.messageBuilder(FLPVLpvoNet.SyncPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVLpvoNet.SyncPacket::encode)
         .decoder(FLPVLpvoNet.SyncPacket::decode)
         .consumerMainThread(FLPVLpvoNet.SyncPacket::handle)
         .add();
   }

   public record SyncPacket(Map<String, FLPVLpvo.Setting> list) {
      static void encode(FLPVLpvoNet.SyncPacket var0, FriendlyByteBuf var1) {
         var1.writeVarInt(var0.list.size());

         for (Entry var3 : var0.list.entrySet()) {
            var1.writeUtf((String)var3.getKey(), 128);
            var1.writeFloat(((FLPVLpvo.Setting)var3.getValue()).min());
            var1.writeFloat(((FLPVLpvo.Setting)var3.getValue()).max());
            var1.writeFloat(((FLPVLpvo.Setting)var3.getValue()).clicks());
         }
      }

      static FLPVLpvoNet.SyncPacket decode(FriendlyByteBuf var0) {
         int var1 = Math.min(var0.readVarInt(), 256);
         LinkedHashMap var2 = new LinkedHashMap();

         for (int var3 = 0; var3 < var1; var3++) {
            var2.put(var0.readUtf(128), new FLPVLpvo.Setting(var0.readFloat(), var0.readFloat(), var0.readFloat()));
         }

         return new FLPVLpvoNet.SyncPacket(var2);
      }

      static void handle(FLPVLpvoNet.SyncPacket var0, Supplier<Context> var1) {
         FLPVLpvo.setRemote(var0.list);
         ((Context)var1.get()).setPacketHandled(true);
      }
   }
}
