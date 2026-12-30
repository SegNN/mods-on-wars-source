package com.flpv.network;

import com.flpv.client.FLPVVehicleSpawnMode;
import com.flpv.server.FLPVVehicleTerminalManager;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVVehicleTerminalSyncPacket(
   long terminalId,
   String category,
   List<FLPVVehicleTerminalManager.VehicleConfig> configs,
   List<FLPVVehicleTerminalManager.StockState> stocks,
   double spawnX,
   double spawnY,
   double spawnZ,
   float spawnYaw
) {
   public static void encode(FLPVVehicleTerminalSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeLong(var0.terminalId);
      var1.writeUtf(var0.category);
      var1.writeInt(var0.configs.size());

      for (FLPVVehicleTerminalManager.VehicleConfig var3 : var0.configs) {
         var1.writeUtf(var3.registryName);
         var1.writeUtf(var3.subName);
         var1.writeUtf(var3.minRank);
         var1.writeInt(var3.spawnCostMS);
         var1.writeInt(var3.cooldownTicks);
         var1.writeBoolean(var3.available);
         var1.writeUtf(var3.category);
         var1.writeInt(var3.maxStock);
         var1.writeBoolean(var3.savedNbt != null && !var3.savedNbt.isEmpty());
         if (var3.savedNbt != null && !var3.savedNbt.isEmpty()) {
            var1.writeUtf(var3.savedNbt, 262144);
         }
      }

      var1.writeInt(var0.stocks.size());

      for (FLPVVehicleTerminalManager.StockState var5 : var0.stocks) {
         var1.writeUtf(var5.registryName);
         var1.writeUtf(var5.subName);
         var1.writeInt(var5.currentStock);
         var1.writeInt(var5.cooldownTicks);
      }

      var1.writeDouble(var0.spawnX);
      var1.writeDouble(var0.spawnY);
      var1.writeDouble(var0.spawnZ);
      var1.writeFloat(var0.spawnYaw);
   }

   public static FLPVVehicleTerminalSyncPacket decode(FriendlyByteBuf var0) {
      long var1 = var0.readLong();
      String var3 = var0.readUtf();
      int var4 = var0.readInt();
      ArrayList var5 = new ArrayList(var4);

      for (int var6 = 0; var6 < var4; var6++) {
         String var7 = var0.readUtf();
         String var8 = var0.readUtf();
         String var9 = var0.readUtf();
         int var10 = var0.readInt();
         int var11 = var0.readInt();
         boolean var12 = var0.readBoolean();
         String var13 = var0.readUtf();
         int var14 = var0.readInt();
         String var15 = null;
         if (var0.readBoolean()) {
            var15 = var0.readUtf(262144);
         }

         var5.add(new FLPVVehicleTerminalManager.VehicleConfig(0, "", var7, var8, "", var9, var10, var11, var12, var13, var14, var15));
      }

      int var16 = var0.readInt();
      ArrayList var17 = new ArrayList(var16);

      for (int var18 = 0; var18 < var16; var18++) {
         var17.add(new FLPVVehicleTerminalManager.StockState(var0.readUtf(), var0.readUtf(), var0.readInt(), var0.readInt()));
      }

      double var19 = var0.readDouble();
      double var20 = var0.readDouble();
      double var21 = var0.readDouble();
      float var22 = var0.readFloat();
      return new FLPVVehicleTerminalSyncPacket(var1, var3, var5, var17, var19, var20, var21, var22);
   }

   public static void handle(FLPVVehicleTerminalSyncPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVVehicleSpawnMode.handleTerminalSync(var0));
      var2.setPacketHandled(true);
   }
}
