package com.flpv.map;

import com.flpv.client.kpk.AllyMap;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record AllyPositionsS2CPacket(List<AllyPositionsS2CPacket.Entry> entries) {
   private static final int MAX = 256;

   public static void encode(AllyPositionsS2CPacket var0, FriendlyByteBuf var1) {
      ArrayList var2 = new ArrayList();
      int var3 = Math.min(256, var0.entries.size());

      for (int var4 = 0; var4 < var3; var4++) {
         String var5 = var0.entries.get(var4).vehicle;
         if (!var5.isEmpty() && !var2.contains(var5)) {
            var2.add(var5);
         }
      }

      var1.writeVarInt(var2.size());

      for (String var8 : (List<String>)var2) {
         var1.writeUtf(var8, 32);
      }

      var1.writeVarInt(var3);

      for (int var7 = 0; var7 < var3; var7++) {
         AllyPositionsS2CPacket.Entry var9 = var0.entries.get(var7);
         var1.writeUUID(var9.id);
         var1.writeInt(var9.dim);
         var1.writeVarInt(var9.x);
         var1.writeVarInt(var9.z);
         var1.writeByte((int)(var9.yaw / 360.0F * 256.0F));
         var1.writeVarInt(var9.vehicleId);
         var1.writeVarInt(var9.vehicle.isEmpty() ? -1 : var2.indexOf(var9.vehicle));
         var1.writeBoolean(var9.driver);
      }
   }

   public static AllyPositionsS2CPacket decode(FriendlyByteBuf var0) {
      int var1 = Math.min(256, var0.readVarInt());
      ArrayList var2 = new ArrayList(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(var0.readUtf(32));
      }

      int var14 = Math.min(256, var0.readVarInt());
      ArrayList var4 = new ArrayList(var14);

      for (int var5 = 0; var5 < var14; var5++) {
         UUID var6 = var0.readUUID();
         int var7 = var0.readInt();
         int var8 = var0.readVarInt();
         int var9 = var0.readVarInt();
         float var10 = var0.readByte() * 360.0F / 256.0F;
         int var11 = var0.readVarInt();
         int var12 = var0.readVarInt();
         boolean var13 = var0.readBoolean();
         var4.add(
            new AllyPositionsS2CPacket.Entry(var6, var7, var8, var9, var10, var11, var12 >= 0 && var12 < var2.size() ? (String)var2.get(var12) : "", var13)
         );
      }

      return new AllyPositionsS2CPacket(var4);
   }

   public static void handle(AllyPositionsS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AllyMap.receive(var0)));
      var2.setPacketHandled(true);
   }

   public record Entry(UUID id, int dim, int x, int z, float yaw, int vehicleId, String vehicle, boolean driver) {
   }
}
