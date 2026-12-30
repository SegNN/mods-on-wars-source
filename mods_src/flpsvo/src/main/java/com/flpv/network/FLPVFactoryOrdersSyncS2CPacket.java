package com.flpv.network;

import com.flpv.client.gui.economy.FLPVEconomyClient;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVFactoryOrdersSyncS2CPacket(List<FLPVFactoryOrdersSyncS2CPacket.View> orders) {
   private static final int MAX = 32;

   private static String cut(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         return var0.length() > var1 ? var0.substring(0, var1) : var0;
      }
   }

   public static void encode(FLPVFactoryOrdersSyncS2CPacket var0, FriendlyByteBuf var1) {
      int var2 = Math.min(32, var0.orders.size());
      var1.writeVarInt(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         FLPVFactoryOrdersSyncS2CPacket.View var4 = var0.orders.get(var3);
         var1.writeInt(var4.id);
         var1.writeDouble(var4.x);
         var1.writeDouble(var4.y);
         var1.writeDouble(var4.z);
         var1.writeVarInt(var4.kind);
         var1.writeUtf(cut(var4.title, 80), 80);
         var1.writeUtf(cut(var4.owner, 32), 32);
         var1.writeVarInt(var4.remainingMs);
         var1.writeVarInt(var4.totalMs);
         var1.writeUtf(cut(var4.note, 40), 40);
      }
   }

   public static FLPVFactoryOrdersSyncS2CPacket decode(FriendlyByteBuf var0) {
      int var1 = Math.min(32, var0.readVarInt());
      ArrayList var2 = new ArrayList(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(
            new FLPVFactoryOrdersSyncS2CPacket.View(
               var0.readInt(),
               var0.readDouble(),
               var0.readDouble(),
               var0.readDouble(),
               var0.readVarInt(),
               var0.readUtf(80),
               var0.readUtf(32),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readUtf(40)
            )
         );
      }

      return new FLPVFactoryOrdersSyncS2CPacket(var2);
   }

   public static void handle(FLPVFactoryOrdersSyncS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVEconomyClient.onOrdersSync(var0)));
      var2.setPacketHandled(true);
   }

   public record View(int id, double x, double y, double z, int kind, String title, String owner, int remainingMs, int totalMs, String note) {
      public View(int var1, double var2, double var4, double var6, int var8, String var9, String var10, int var11, int var12) {
         this(var1, var2, var4, var6, var8, var9, var10, var11, var12, "");
      }
   }
}
