package com.flpv.network;

import com.flpv.client.FLPVClientData;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVBuildPlacementsSyncPacket(boolean replace, List<FLPVBuildPlacedPacket> structures) {
   private static final int MAX_STRUCTURES = 4096;

   public static void encode(FLPVBuildPlacementsSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.replace);
      var1.writeVarInt(var0.structures.size());

      for (FLPVBuildPlacedPacket var3 : var0.structures) {
         FLPVBuildPlacedPacket.encode(var3, var1);
      }

      for (FLPVBuildPlacedPacket var5 : var0.structures) {
         var1.writeByte(var5.side());
      }
   }

   public static FLPVBuildPlacementsSyncPacket decode(FriendlyByteBuf var0) {
      boolean var1 = var0.readBoolean();
      int var2 = var0.readVarInt();
      if (var2 >= 0 && var2 <= 4096) {
         ArrayList var3 = new ArrayList(var2);

         for (int var4 = 0; var4 < var2; var4++) {
            var3.add(FLPVBuildPlacedPacket.decode(var0));
         }

         for (int var6 = 0; var6 < var2 && var0.isReadable(); var6++) {
            FLPVBuildPlacedPacket var5 = (FLPVBuildPlacedPacket)var3.get(var6);
            var3.set(
               var6,
               new FLPVBuildPlacedPacket(
                  var5.id(), var5.structureOrdinal(), var5.x(), var5.y(), var5.z(), var5.rotationQuarter(), var5.constructionProgress(), var0.readByte()
               )
            );
         }

         return new FLPVBuildPlacementsSyncPacket(var1, var3);
      } else {
         throw new DecoderException("Invalid structure snapshot size: " + var2);
      }
   }

   public static void handle(FLPVBuildPlacementsSyncPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> {
            ArrayList var1x = new ArrayList(var0.structures.size());

            for (FLPVBuildPlacedPacket var3 : var0.structures) {
               var1x.add(
                  new FLPVClientData.PlacedStructure(
                     var3.id(), var3.structureOrdinal(), var3.x(), var3.y(), var3.z(), var3.rotationQuarter(), var3.constructionProgress(), var3.side()
                  )
               );
            }

            FLPVClientData.syncPlacedStructures(var0.replace, var1x);
         }
      );
      var2.setPacketHandled(true);
   }
}
