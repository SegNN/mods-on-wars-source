package com.flpv.donate;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVPlayerIds;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVSoldierCard;
import com.flpv.data.FLPVTeam;
import com.flpv.data.PromotionData;
import com.flpv.economy.FLPVBattleCoins;
import com.flpv.economy.FLPVMaterials;
import com.flpv.faction.FLPVServiceRecord;
import com.flpv.leaderboard.FLPVDailyTop;
import com.flpv.look.FLPVDrawnPatch;
import com.flpv.org.FLPVOrgs;
import com.flpv.pvp.FLPVPvpVoucher;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVStats;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVStatsApp {
   public static final String APP = "stat";
   public static final int C_STATE = 1;
   public static final int C_VOUCHER = 2;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   public static final int C_LEADERS = 3;
   public static final int S_LEADERS = 3;
   public static final int C_DAILY = 4;

   private FLPVStatsApp() {
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         send(var0);
      } else if (var1 == 3) {
         FLPVApps.send(var0, "stat", 3, var1x -> FLPVLeaderboards.write(var0, var1x, System.currentTimeMillis()));
      } else if (var1 == 4) {
         FLPVDailyTop.send(var0);
      } else if (var1 == 2) {
         String var3 = FLPVPvpVoucher.apply(var0);
         long var4 = FLPVPvpVoucher.config().amount;
         FLPVApps.send(var0, "stat", 2, var3x -> {
            var3x.writeBoolean(var3 == null);
            var3x.writeUtf(var3 == null ? "Ваучер применён: +" + var4 + " $ на бонусный баланс PvP Battle." : var3, 120);
         });
         send(var0);
      }
   }

   public static void send(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      if (var1 != null) {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         FLPVRanks.Subdivision var3 = FLPVUnits.getUnit(var0.getUUID());
         int var4 = FLPVServerEvents.PLAYTIME_TICKS.getOrDefault(var0.getUUID(), 0) / 20;
         FLPVPvpVoucher.Status var5 = FLPVPvpVoucher.status(var0.getUUID());
         boolean var6 = FLPVPvpVoucher.config().enabled;
         FLPVOrgs.Org var7 = FLPVOrgs.of(var0.getUUID());
         boolean var8 = var7 != null && var7.isPmc();
         boolean var9 = var2.isPlayable() && !var8;
         int var10 = Math.max(0, FLPVLevels.getRankLevel(var0.getUUID()));
         List var11 = var9 ? FLPVPromotion.getTasks(var10) : List.of();
         FLPVSoldierCard var12 = FLPVServiceRecord.card(var0.getUUID(), var0.getGameProfile().getName(), false);
         FLPVStats.PlayerStats var13 = FLPVStats.getStats(var0.getUUID());
         long var14 = System.currentTimeMillis();
         FLPVApps.send(
            var0,
            "stat",
            1,
            var16 -> {
               var16.writeUtf(var0.getGameProfile().getName(), 32);
               var16.writeInt(FLPVPlayerIds.idOf(var0));
               var16.writeUtf(FLPVLevels.getRank(var0.getUUID()).getDisplayName(), 40);
               FLPVOrgs.Org var17 = FLPVOrgs.of(var0.getUUID());
               var16.writeUtf(
                  var17 != null && var17.isPmc()
                     ? ("ЧВК «" + var17.name + "»").substring(0, Math.min(40, var17.name.length() + 6))
                     : (var2.isPlayable() ? var2.label() : "Без стороны"),
                  40
               );
               var16.writeUtf(var3 != null && var3 != FLPVRanks.Subdivision.NONE ? var3.getTag() : "", 8);
               var16.writeUtf(var3 != null && var3 != FLPVRanks.Subdivision.NONE ? var3.getFullName() : "", 60);
               var16.writeLong(var1.dollars);
               var16.writeInt(FLPVMaterials.get(var0));
               var16.writeInt(var1.coins);
               var16.writeInt(FLPVBattleCoins.balance(var0));
               var16.writeInt(var1.kills);
               var16.writeInt(var1.deaths);
               var16.writeLong(var1.kpzSeconds);
               var16.writeInt(var1.kpzCount);
               var16.writeLong((long)var1.playtimeSeconds + var4);
               var16.writeInt(var4);
               var16.writeBoolean(FLPVDonate.ssoActive(var0, var1));
               var16.writeBoolean(FLPVDonate.pmcActive(var0, var1));
               var16.writeBoolean(var1.unitFree || FLPVOrgs.unitFree(var0.getUUID()));
               var16.writeBoolean(var6);
               var16.writeBoolean(var5.ready());
               var16.writeLong(var5.playLeftSeconds());
               var16.writeLong(var5.realLeftMs());
               var16.writeLong(var5.amount());
               var16.writeLong(var5.bonus());
               var16.writeInt(FLPVPvpVoucher.config().playHours);
               var16.writeInt(FLPVPvpVoucher.config().realHours);
               var16.writeVarInt(var10);
               var16.writeByte(var8 ? 3 : (var2 == FLPVTeam.RED ? 1 : (var2 == FLPVTeam.BLUE ? 2 : 0)));
               var16.writeUtf(var9 && var10 < 14 ? cut(FLPVRanks.Rank.byLevel(var10 + 1).getDisplayName(), 40) : "", 40);
               var16.writeBoolean(var9 && var7 == null && FLPVPromotion.autoPromoteEnabled && var10 < 8);
               var16.writeVarInt(var11.size());

               for (int var18 = 0; var18 < var11.size(); var18++) {
                  FLPVPromotion.TaskDef var19 = (FLPVPromotion.TaskDef)var11.get(var18);
                  int[] var20 = FLPVPromotion.taskValue(var0.getUUID(), var10, var18);
                  var16.writeUtf(cut(FLPVPromotion.bookTitle(var19), 60), 60);
                  var16.writeByte(
                     var19.id.endsWith("_money")
                        ? 3
                        : (var19.type == PromotionData.TaskType.TIMER_IN_ZONE ? 0 : (var19.type == PromotionData.TaskType.SIGNATURES ? 2 : 1))
                  );
                  var16.writeVarInt(var20 == null ? 0 : Math.max(0, Math.min(var20[0], var20[1])));
                  var16.writeVarInt(var20 == null ? var19.requiredCount : var20[1]);
                  var16.writeUtf(cut(FLPVPromotion.bookDescription(var19), 200), 200);
                  var16.writeUtf(var19.type == PromotionData.TaskType.SIGNATURES ? cut(var19.requiredSignerLabel, 40) : "", 40);
               }

               var16.writeVarInt(FLPVPromotion.fights(var0.getUUID()));
               var16.writeVarInt(var13 == null ? 0 : var13.vehicleKills);
               var16.writeVarInt(FLPVDonate.daysLeft(var1, "sso", var14) + 1);
               var16.writeVarInt(FLPVDonate.daysLeft(var1, "pmc", var14) + 1);
               var16.writeVarInt(FLPVDrawnPatch.daysLeft(var0.getUUID(), var14) + 1);
               var16.writeUtf(cut(var12.post(), 40), 40);
               var16.writeUtf(cut(var12.unit(), 60), 60);
               var16.writeUtf(cut(var12.fullName(), 64), 64);
            }
         );
      }
   }

   private static String cut(String var0, int var1) {
      return var0 == null ? "" : (var0.length() <= var1 ? var0 : var0.substring(0, var1));
   }
}
