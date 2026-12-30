package com.flpv.network;

import com.flpv.FLPV;
import com.flpv.client.admin.FLPVAdminClientHandler;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record OpenAdminPanelS2CPacket(List<OpenAdminPanelS2CPacket.AdminPlayerSummary> players) {
   public static void encode(OpenAdminPanelS2CPacket var0, FriendlyByteBuf var1) {
      List<OpenAdminPanelS2CPacket.AdminPlayerSummary> var2 = var0 != null && var0.players() != null ? var0.players() : Collections.emptyList();
      var1.writeInt(var2.size());

      for (OpenAdminPanelS2CPacket.AdminPlayerSummary var4 : var2) {
         if (var4 == null) {
            var1.writeUtf("Unknown", 128);
            var1.writeUtf("", 128);
            var1.writeInt(0);
            var1.writeInt(0);
            var1.writeInt(0);
            var1.writeInt(0);
            var1.writeInt(0);
            var1.writeInt(0);
            var1.writeInt(0);
            var1.writeBoolean(false);
            var1.writeBoolean(false);
            var1.writeUtf("", 16);
            var1.writeInt(0);
         } else {
            var1.writeUtf(var4.name() != null ? var4.name() : "Unknown", 128);
            var1.writeUtf(var4.uuid() != null ? var4.uuid() : "", 128);
            var1.writeInt(var4.dollars());
            var1.writeInt(var4.materials());
            var1.writeInt(var4.coins());
            var1.writeInt(var4.kills());
            var1.writeInt(var4.deaths());
            var1.writeInt(var4.wins());
            var1.writeInt(var4.playtimeSeconds());
            var1.writeBoolean(var4.online());
            var1.writeBoolean(var4.ssoAccess());
            var1.writeUtf(var4.team() != null ? var4.team() : "", 16);
            List<OpenAdminPanelS2CPacket.AdminItemData> var5 = var4.inventory() != null ? var4.inventory() : Collections.emptyList();
            var1.writeInt(var5.size());

            for (OpenAdminPanelS2CPacket.AdminItemData var7 : var5) {
               if (var7 == null) {
                  var1.writeUtf("", 128);
                  var1.writeUtf("COMMON", 64);
                  var1.writeUtf("", 128);
                  var1.writeUtf("", 128);
                  var1.writeInt(1);
               } else {
                  var1.writeUtf(var7.name() != null ? var7.name() : "", 128);
                  var1.writeUtf(var7.rarity() != null ? var7.rarity() : "COMMON", 64);
                  var1.writeUtf(var7.type() != null ? var7.type() : "", 128);
                  var1.writeUtf(var7.patchId() != null ? var7.patchId() : "", 128);
                  var1.writeInt(var7.count());
               }
            }
         }
      }
   }

   public static OpenAdminPanelS2CPacket decode(FriendlyByteBuf var0) {
      try {
         int var1 = var0.readInt();
         ArrayList var2 = new ArrayList(Math.max(0, var1));

         for (int var3 = 0; var3 < var1; var3++) {
            String var4 = var0.readUtf(128);
            String var5 = var0.readUtf(128);
            int var6 = var0.readInt();
            int var7 = var0.readInt();
            int var8 = var0.readInt();
            int var9 = var0.readInt();
            int var10 = var0.readInt();
            int var11 = var0.readInt();
            int var12 = var0.readInt();
            boolean var13 = var0.readBoolean();
            boolean var14 = var0.readBoolean();
            String var15 = var0.readUtf(16);
            int var16 = var0.readInt();
            ArrayList var17 = new ArrayList(Math.max(0, var16));

            for (int var18 = 0; var18 < var16; var18++) {
               String var19 = var0.readUtf(128);
               String var20 = var0.readUtf(64);
               String var21 = var0.readUtf(128);
               String var22 = var0.readUtf(128);
               int var23 = var0.readInt();
               var17.add(new OpenAdminPanelS2CPacket.AdminItemData(var19, var20, var21, var22, var23));
            }

            var2.add(new OpenAdminPanelS2CPacket.AdminPlayerSummary(var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14, var15, var17));
         }

         return new OpenAdminPanelS2CPacket(var2);
      } catch (Exception var24) {
         FLPV.LOGGER.error("[OpenAdminPanelS2CPacket] Failed to decode admin packet", var24);
         return new OpenAdminPanelS2CPacket(null);
      }
   }

   public static void handle(OpenAdminPanelS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         try {
            if (var0 == null || var0.players() == null) {
               FLPVAdminClientHandler.onUnreadablePacket();
               return;
            }

            FLPVAdminClientHandler.openAdminPanel(var0.players());
         } catch (Throwable var2x) {
            FLPV.LOGGER.error("[OpenAdminPanelS2CPacket] Error opening admin panel screen on client", var2x);
         }
      }));
      var2.setPacketHandled(true);
   }

   public record AdminItemData(String name, String rarity, String type, String patchId, int count) {
   }

   public record AdminPlayerSummary(
      String name,
      String uuid,
      int dollars,
      int materials,
      int coins,
      int kills,
      int deaths,
      int wins,
      int playtimeSeconds,
      boolean online,
      boolean ssoAccess,
      String team,
      List<OpenAdminPanelS2CPacket.AdminItemData> inventory
   ) {
   }
}
