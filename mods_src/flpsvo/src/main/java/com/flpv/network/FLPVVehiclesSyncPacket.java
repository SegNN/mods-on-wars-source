package com.flpv.network;

import com.flpv.client.map.FLPVVehicleMapManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVVehiclesSyncPacket(List<FLPVVehiclesSyncPacket.VehicleData> vehicles) {
   public static void encode(FLPVVehiclesSyncPacket var0, FriendlyByteBuf var1) {
      int var2 = var0.vehicles != null ? var0.vehicles.size() : 0;
      var1.writeShort(var2);
      if (var0.vehicles != null) {
         for (FLPVVehiclesSyncPacket.VehicleData var4 : var0.vehicles) {
            FLPVVehiclesSyncPacket.VehicleData.encode(var4, var1);
         }
      }
   }

   public static FLPVVehiclesSyncPacket decode(FriendlyByteBuf var0) {
      short var1 = var0.readShort();
      ArrayList var2 = new ArrayList(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(FLPVVehiclesSyncPacket.VehicleData.decode(var0));
      }

      return new FLPVVehiclesSyncPacket(var2);
   }

   public static void handle(FLPVVehiclesSyncPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVVehicleMapManager.syncServerVehicles(var0.vehicles()));
      var2.setPacketHandled(true);
   }

   public record VehicleData(
      UUID id,
      double x,
      double y,
      double z,
      float yaw,
      int categoryOrdinal,
      int stateOrdinal,
      String name,
      int squadLeaderNumber,
      boolean isSideLeader,
      List<UUID> riderUuids
   ) {
      public static void encode(FLPVVehiclesSyncPacket.VehicleData var0, FriendlyByteBuf var1) {
         var1.writeUUID(var0.id);
         var1.writeDouble(var0.x);
         var1.writeDouble(var0.y);
         var1.writeDouble(var0.z);
         var1.writeFloat(var0.yaw);
         var1.writeByte(var0.categoryOrdinal);
         var1.writeByte(var0.stateOrdinal);
         var1.writeUtf(var0.name != null ? var0.name : "");
         var1.writeByte(var0.squadLeaderNumber);
         var1.writeBoolean(var0.isSideLeader);
         var1.writeByte(var0.riderUuids != null ? var0.riderUuids.size() : 0);
         if (var0.riderUuids != null) {
            for (UUID var3 : var0.riderUuids) {
               var1.writeUUID(var3);
            }
         }
      }

      public static FLPVVehiclesSyncPacket.VehicleData decode(FriendlyByteBuf var0) {
         UUID var1 = var0.readUUID();
         double var2 = var0.readDouble();
         double var4 = var0.readDouble();
         double var6 = var0.readDouble();
         float var8 = var0.readFloat();
         byte var9 = var0.readByte();
         byte var10 = var0.readByte();
         String var11 = var0.readUtf();
         byte var12 = var0.readByte();
         boolean var13 = var0.readBoolean();
         byte var14 = var0.readByte();
         ArrayList var15 = new ArrayList(var14);

         for (int var16 = 0; var16 < var14; var16++) {
            var15.add(var0.readUUID());
         }

         return new FLPVVehiclesSyncPacket.VehicleData(var1, var2, var4, var6, var8, var9, var10, var11, var12, var13, var15);
      }
   }
}
