package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVTitleScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVSyncUserDataPacket(
   int coins,
   int level,
   int kills,
   int deaths,
   int wins,
   int playtimeSeconds,
   boolean elite,
   List<String> equippedItems,
   List<FLPVSyncUserDataPacket.ItemData> inventory
) {
   public static void encode(FLPVSyncUserDataPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.coins());
      var1.writeInt(var0.level());
      var1.writeInt(var0.kills());
      var1.writeInt(var0.deaths());
      var1.writeInt(var0.wins());
      var1.writeInt(var0.playtimeSeconds());
      var1.writeBoolean(var0.elite());
      var1.writeInt(var0.equippedItems().size());

      for (String var3 : var0.equippedItems()) {
         var1.writeUtf(var3 == null ? "" : var3);
      }

      var1.writeInt(var0.inventory().size());

      for (FLPVSyncUserDataPacket.ItemData var5 : var0.inventory()) {
         var1.writeUtf(var5.name() == null ? "" : var5.name());
         var1.writeUtf(var5.rarity() == null ? "COMMON" : var5.rarity());
         var1.writeUtf(var5.type() == null ? "" : var5.type());
         var1.writeUtf(var5.patchId() == null ? "" : var5.patchId());
         var1.writeUtf(var5.knifeId() == null ? "" : var5.knifeId());
         var1.writeInt(var5.count());
         var1.writeInt(var5.durationDays());
      }
   }

   public static FLPVSyncUserDataPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readInt();
      int var2 = var0.readInt();
      int var3 = var0.readInt();
      int var4 = var0.readInt();
      int var5 = var0.readInt();
      int var6 = var0.readInt();
      boolean var7 = var0.readBoolean();
      int var8 = var0.readInt();
      ArrayList var9 = new ArrayList();

      for (int var10 = 0; var10 < var8; var10++) {
         var9.add(var0.readUtf());
      }

      int var20 = var0.readInt();
      ArrayList var11 = new ArrayList();

      for (int var12 = 0; var12 < var20; var12++) {
         String var13 = var0.readUtf();
         String var14 = var0.readUtf();
         String var15 = var0.readUtf();
         String var16 = var0.readUtf();
         if (var16.isEmpty()) {
            var16 = null;
         }

         String var17 = var0.readUtf();
         if (var17.isEmpty()) {
            var17 = null;
         }

         int var18 = var0.readInt();
         int var19 = var0.readInt();
         var11.add(new FLPVSyncUserDataPacket.ItemData(var13, var14, var15, var16, var17, var18, var19));
      }

      return new FLPVSyncUserDataPacket(var1, var2, var3, var4, var5, var6, var7, var9, var11);
   }

   public static void handle(FLPVSyncUserDataPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> {
         FLPVClientData.coins = var0.coins();
         FLPVClientData.clientLevel = var0.level();
         FLPVClientData.clientKills = var0.kills();
         FLPVClientData.clientDeaths = var0.deaths();
         FLPVClientData.clientWins = var0.wins();
         FLPVClientData.clientPlaytimeSeconds = var0.playtimeSeconds();
         FLPVClientData.hasElite = var0.elite();
         FLPVTitleScreen.syncInventoryFromServer(var0.equippedItems(), var0.inventory());
      }));
      var2.setPacketHandled(true);
   }

   public record ItemData(String name, String rarity, String type, String patchId, String knifeId, int count, int durationDays) {
   }
}
