package com.flpv.network;

import com.flpv.client.gui.rp.FLPVReportBookClient;
import com.flpv.data.FLPVSoldierCard;
import com.flpv.data.PromotionData;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record PromotionSyncS2CPacket(boolean open, PromotionData.PromotionView view) {
   public static void encode(PromotionSyncS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.open);
      PromotionData.PromotionView var2 = var0.view;
      var1.writeUtf(nz(var2.playerName()));
      var1.writeUtf(nz(var2.factionLabel()));
      var1.writeVarInt(var2.rankLevel());
      var1.writeUtf(nz(var2.rankName()));
      var1.writeUtf(nz(var2.rankTag()));
      var1.writeUtf(nz(var2.unitTag()));
      var1.writeUtf(nz(var2.unitName()));
      var1.writeUtf(nz(var2.baseId()));
      var1.writeBoolean(var2.maxRank());
      var1.writeVarInt(var2.nextRankLevel());
      var1.writeUtf(nz(var2.nextRankName()));
      var1.writeUtf(nz(var2.nextRankTag()));
      var1.writeBoolean(var2.readyForPromotion());
      List<PromotionData.TaskView> var3 = var2.tasks() == null ? List.of() : var2.tasks();
      var1.writeVarInt(var3.size());

      for (PromotionData.TaskView var5 : var3) {
         var1.writeUtf(nz(var5.id()));
         var1.writeUtf(nz(var5.title()));
         var1.writeUtf(nz(var5.description()));
         var1.writeUtf(nz(var5.typeName()));
         var1.writeVarInt(var5.required());
         var1.writeVarInt(var5.current());
         var1.writeBoolean(var5.complete());
         var1.writeVarInt(var5.minSignerRankLevel());
         var1.writeUtf(nz(var5.requiredSignerLabel()));
      }

      var1.writeBoolean(var2.book() != null);
      if (var2.book() != null) {
         FLPVSoldierCard.writeBook(var1, var2.book());
      }
   }

   public static PromotionSyncS2CPacket decode(FriendlyByteBuf var0) {
      boolean var1 = var0.readBoolean();
      String var2 = var0.readUtf();
      String var3 = var0.readUtf();
      int var4 = var0.readVarInt();
      String var5 = var0.readUtf();
      String var6 = var0.readUtf();
      String var7 = var0.readUtf();
      String var8 = var0.readUtf();
      String var9 = var0.readUtf();
      boolean var10 = var0.readBoolean();
      int var11 = var0.readVarInt();
      String var12 = var0.readUtf();
      String var13 = var0.readUtf();
      boolean var14 = var0.readBoolean();
      int var15 = var0.readVarInt();
      ArrayList var16 = new ArrayList();

      for (int var17 = 0; var17 < var15; var17++) {
         var16.add(
            new PromotionData.TaskView(
               var0.readUtf(),
               var0.readUtf(),
               var0.readUtf(),
               var0.readUtf(),
               var0.readVarInt(),
               var0.readVarInt(),
               var0.readBoolean(),
               var0.readVarInt(),
               var0.readUtf()
            )
         );
      }

      PromotionData.PromotionView var18 = new PromotionData.PromotionView(
         var2,
         var3,
         var4,
         var5,
         var6,
         var7,
         var8,
         var9,
         var10,
         var11,
         var12,
         var13,
         var14,
         var16,
         var0.isReadable() && var0.readBoolean() ? FLPVSoldierCard.readBook(var0) : null
      );
      return new PromotionSyncS2CPacket(var1, var18);
   }

   public static void handle(PromotionSyncS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVReportBookClient.handleSync(var0.open, var0.view));
      var2.setPacketHandled(true);
   }

   private static String nz(String var0) {
      return var0 == null ? "" : var0;
   }
}
