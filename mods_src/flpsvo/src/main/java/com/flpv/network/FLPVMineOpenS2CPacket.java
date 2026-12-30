package com.flpv.network;

import com.flpv.client.gui.economy.FLPVMineScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVMineOpenS2CPacket(int npcId, int dollars, List<FLPVMineOpenS2CPacket.Entry> entries, int pickaxePrice) {
   private static final int MAX_ENTRIES = 64;

   private static String cut(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         return var0.length() > var1 ? var0.substring(0, var1) : var0;
      }
   }

   public static void encode(FLPVMineOpenS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.npcId);
      var1.writeVarInt(var0.dollars);
      int var2 = Math.min(64, var0.entries.size());
      var1.writeVarInt(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         FLPVMineOpenS2CPacket.Entry var4 = var0.entries.get(var3);
         var1.writeUtf(cut(var4.itemId, 96), 96);
         var1.writeUtf(cut(var4.name, 64), 64);
         var1.writeVarInt(var4.price);
         var1.writeUtf(cut(var4.group, 32), 32);
         var1.writeVarInt(var4.count);
      }

      var1.writeVarInt(var0.pickaxePrice);
   }

   public static FLPVMineOpenS2CPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      int var2 = var0.readVarInt();
      int var3 = Math.min(64, var0.readVarInt());
      ArrayList var4 = new ArrayList(var3);

      for (int var5 = 0; var5 < var3; var5++) {
         var4.add(new FLPVMineOpenS2CPacket.Entry(var0.readUtf(96), var0.readUtf(64), var0.readVarInt(), var0.readUtf(32), var0.readVarInt()));
      }

      return new FLPVMineOpenS2CPacket(var1, var2, var4, var0.isReadable() ? var0.readVarInt() : 0);
   }

   public static void handle(FLPVMineOpenS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVMineScreen.open(var0)));
      var2.setPacketHandled(true);
   }

   public record Entry(String itemId, String name, int price, String group, int count) {
   }
}
