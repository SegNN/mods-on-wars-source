package com.flpv.network;

import com.flpv.client.gui.economy.FLPVFactoryScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVFactoryOpenS2CPacket(
   int npcId,
   int dollars,
   int personalMaterials,
   int factionMaterials,
   int factionCap,
   String teamLabel,
   List<FLPVFactoryOpenS2CPacket.Item> items,
   boolean canPayFaction,
   int poolKind,
   String poolLabel,
   long poolDollars
) {
   private static final int MAX_ITEMS = 500;

   public FLPVFactoryOpenS2CPacket(int var1, int var2, int var3, int var4, int var5, String var6, List<FLPVFactoryOpenS2CPacket.Item> var7, boolean var8) {
      this(var1, var2, var3, var4, var5, var6, var7, var8, var8 ? 1 : 0, "ФРАКЦИИ", -1L);
   }

   private static String cut(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         return var0.length() > var1 ? var0.substring(0, var1) : var0;
      }
   }

   public static void encode(FLPVFactoryOpenS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.npcId);
      var1.writeVarInt(var0.dollars);
      var1.writeVarInt(var0.personalMaterials);
      var1.writeVarInt(var0.factionMaterials);
      var1.writeVarInt(var0.factionCap);
      var1.writeUtf(cut(var0.teamLabel, 48), 48);
      var1.writeBoolean(var0.canPayFaction);
      int var2 = Math.min(500, var0.items.size());
      var1.writeVarInt(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         FLPVFactoryOpenS2CPacket.Item var4 = var0.items.get(var3);
         var1.writeUtf(cut(var4.id, 160), 160);
         var1.writeVarInt(var4.category);
         var1.writeUtf(cut(var4.name, 80), 80);
         var1.writeUtf(cut(var4.itemId, 96), 96);
         var1.writeUtf(cut(var4.nbt, 1024), 1024);
         var1.writeVarInt(var4.count);
         var1.writeVarInt(var4.priceDollars);
         var1.writeVarInt(var4.priceMaterials);
         var1.writeVarInt(var4.buildSeconds);
         var1.writeUtf(cut(var4.rankNote, 32), 32);
         var1.writeVarInt(Math.max(0, var4.priceQ));
      }

      var1.writeVarInt(var0.poolKind);
      var1.writeUtf(cut(var0.poolLabel, 48), 48);
      var1.writeVarLong(var0.poolDollars);
   }

   public static FLPVFactoryOpenS2CPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      int var2 = var0.readVarInt();
      int var3 = var0.readVarInt();
      int var4 = var0.readVarInt();
      int var5 = var0.readVarInt();
      String var6 = var0.readUtf(48);
      boolean var7 = var0.readBoolean();
      int var8 = Math.min(500, var0.readVarInt());
      ArrayList var9 = new ArrayList(var8);

      for (int var10 = 0; var10 < var8; var10++) {
         var9.add(
            new FLPVFactoryOpenS2CPacket.Item(
               var0.readUtf(160),
               var0.readVarInt(),
               var0.readUtf(80),
               var0.readUtf(96),
               var0.readUtf(1024),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readUtf(32),
               var0.readVarInt()
            )
         );
      }

      int var14 = var7 ? 1 : 0;
      String var11 = "ФРАКЦИИ";
      long var12 = -1L;
      if (var0.isReadable()) {
         var14 = var0.readVarInt();
         var11 = var0.readUtf(48);
         var12 = var0.readVarLong();
      }

      return new FLPVFactoryOpenS2CPacket(var1, var2, var3, var4, var5, var6, var9, var7, var14, var11, var12);
   }

   public static void handle(FLPVFactoryOpenS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVFactoryScreen.open(var0)));
      var2.setPacketHandled(true);
   }

   public record Item(
      String id,
      int category,
      String name,
      String itemId,
      String nbt,
      int count,
      int priceDollars,
      int priceMaterials,
      int buildSeconds,
      String rankNote,
      int priceQ
   ) {
   }
}
