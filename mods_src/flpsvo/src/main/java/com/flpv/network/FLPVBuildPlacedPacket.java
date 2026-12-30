package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVBuildPlacedPacket(long id, int structureOrdinal, double x, double y, double z, int rotationQuarter, float constructionProgress, int side) {
   public FLPVBuildPlacedPacket(long var1, int var3, double var4, double var6, double var8, int var10, float var11) {
      this(var1, var3, var4, var6, var8, var10, var11, 0);
   }

   public static void encode(FLPVBuildPlacedPacket var0, FriendlyByteBuf var1) {
      var1.writeLong(var0.id);
      var1.writeVarInt(var0.structureOrdinal);
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeByte(var0.rotationQuarter);
      var1.writeFloat(var0.constructionProgress);
   }

   public static FLPVBuildPlacedPacket decode(FriendlyByteBuf var0) {
      return new FLPVBuildPlacedPacket(
         var0.readLong(), var0.readVarInt(), var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readUnsignedByte(), var0.readFloat()
      );
   }

   public static void handle(FLPVBuildPlacedPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> FLPVClientData.addPlacedStructure(
            new FLPVClientData.PlacedStructure(
               var0.id, var0.structureOrdinal, var0.x, var0.y, var0.z, var0.rotationQuarter, var0.constructionProgress, var0.side
            )
         )
      );
      var2.setPacketHandled(true);
   }

   public float rotation() {
      return this.rotationQuarter * 90.0F;
   }
}
