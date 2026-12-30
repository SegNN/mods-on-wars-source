package com.flpv.economy;

import com.flpv.apps.FLPVBank;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVBlanks;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVFriendlyFire;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVFines {
   public static final int PERCENT_BASE = 20;
   public static final int PERCENT_OFFICER = 30;
   public static final int PERCENT_COMMANDER = 40;
   public static final int MIN_AMOUNT = 50;
   public static final int MAX_AMOUNT = 50000;
   private static final Map<UUID, Long> LAST_ISSUED = new ConcurrentHashMap<>();
   public static final long COOLDOWN_MS = 10000L;
   public static final long TARGET_COOLDOWN_MS = 600000L;
   private static final Map<UUID, Long> LAST_FINED = new ConcurrentHashMap<>();
   public static final double PARTNER_REACH = 16.0;

   private FLPVFines() {
   }

   public static boolean isMilitaryPolice(ServerPlayer var0) {
      if (var0 == null) {
         return false;
      } else {
         return var0.hasPermissions(2) ? true : FLPVTeams.teamOf(var0).isPlayable() && FLPVUnits.getUnit(var0.getUUID()) == FLPVRanks.Subdivision.VP;
      }
   }

   public static boolean inMilitaryPolice(ServerPlayer var0) {
      return var0 != null && FLPVTeams.teamOf(var0).isPlayable() && FLPVUnits.getUnit(var0.getUUID()) == FLPVRanks.Subdivision.VP;
   }

   public static int percentFor(UUID var0) {
      if (FLPVUnits.commanderUnit(var0) == FLPVRanks.Subdivision.VP) {
         return 40;
      } else {
         FLPVRanks.Rank var1 = FLPVLevels.getRank(var0);
         return var1 != null && var1.isOfficer() ? 30 : 20;
      }
   }

   public static void forget(UUID var0) {
      LAST_ISSUED.remove(var0);
   }

   public static void testResetCooldown() {
      LAST_ISSUED.clear();
      LAST_FINED.clear();
   }

   public static String issue(ServerPlayer var0, ServerPlayer var1, String var2, int var3, FLPVBlanks.Blank var4) {
      if (!isMilitaryPolice(var0)) {
         return "Выписывать штрафы может только военная полиция (ВП)!";
      } else if (var4 != null && !FLPVBlanks.clean(var4.reason, 120).isEmpty()) {
         long var5 = System.currentTimeMillis();
         Long var7 = LAST_ISSUED.get(var0.getUUID());
         if (var7 != null && var5 - var7 < 10000L) {
            return "Следующий штраф можно выписать через несколько секунд.";
         } else if (var3 >= 50 && var3 <= 50000) {
            FLPVTeam var8 = FLPVTeams.teamOf(var0);
            String var9 = var0.getGameProfile().getName();
            FLPVBlanks.Blank var10 = new FLPVBlanks.Blank();
            var10.kind = 1;
            String var11 = FLPVBlanks.clean(var4.reason, 120);
            String var12 = FLPVBlanks.clean(var4.article, 60);
            String var13 = FLPVBlanks.clean(var4.subjectWritten, 40);
            String var14 = FLPVBlanks.clean(var4.officerWritten, 40);
            var10.subject = var2;
            var10.subjectWritten = var13.isEmpty() ? var2 : var13;
            var10.officer = var9;
            var10.officerWritten = var14.isEmpty() ? var9 : var14;
            var10.reason = var11;
            var10.article = var12;
            var10.notes = FLPVBlanks.clean(var4.notes, 200);
            var10.amount = var3;
            String var15 = var12.isEmpty() ? var11 : var11 + " (" + var12 + ")";
            ServerPlayer var16 = null;
            String var17 = var4.partner == null ? "" : FLPVBlanks.clean(var4.partner, 40);
            if (!var17.isEmpty()) {
               var16 = var0.server.getPlayerList().getPlayerByName(var17);
               String var18 = partnerProblem(var0, var1, var16);
               if (var18 != null) {
                  return var18;
               }

               var10.partner = var16.getGameProfile().getName();
            }

            if (var1 != null) {
               boolean var25 = FLPVFriendlyFire.sameFaction(var0, var1);
               if (!var0.hasPermissions(2) && !var25) {
                  return "Штраф можно выписать только бойцу своей стороны.";
               }

               FLPVUserDataManager.UserData var19 = FLPVUserDataManager.getUserData(var1.getUUID(), var1.getGameProfile().getName());
               int var20 = var19 != null ? var19.dollars : 0;
               if (var20 < var3) {
                  return "У обвиняемого не хватает средств на оплату штрафа.";
               }

               Long var21 = LAST_FINED.get(var1.getUUID());
               if (!var0.hasPermissions(2) && var21 != null && var5 - var21 < 600000L) {
                  return "Этого человека уже оштрафовали недавно: следующий штраф — через " + Math.max(1L, (600000L - (var5 - var21)) / 60000L + 1L) + " мин.";
               }

               LAST_ISSUED.put(var0.getUUID(), var5);
               LAST_FINED.put(var1.getUUID(), var5);
               if (var19 != null) {
                  FLPVBank.note(var1.getGameProfile().getName(), "Штраф");
                  var19.dollars = Math.max(0, var19.dollars - var3);
                  FLPVUserDataManager.saveUserData(var1.getUUID(), var19);
                  FLPVUserDataManager.triggerSync(var1);
                  FLPVFines.Split var22 = distribute(var0, var3, var1.getGameProfile().getName(), var16);
                  if (var22.military()) {
                     long var23 = var16 == null ? var22.toPayDay() : var22.toPayDay() - var22.toPayDay() / 2L;
                     var0.sendSystemMessage(
                        Component.literal(
                           "§7[Взаимодействие] §fВаша доля §a"
                              + var22.percent()
                              + "% §f(§a"
                              + var23
                              + "$§f"
                              + (var16 == null ? "" : ", вторая половина — напарнику §e" + var16.getGameProfile().getName() + "§f")
                              + ") придёт с ближайшим PAY DAY, §a"
                              + var22.toUnit()
                              + "$ §fушло в казну военной полиции."
                        )
                     );
                     if (var16 != null) {
                        var16.sendSystemMessage(
                           Component.literal(
                              "§7[Взаимодействие] §fВы напарник в штрафе §e"
                                 + var9
                                 + " §fигроку §e"
                                 + var1.getGameProfile().getName()
                                 + "§f: ваша доля §a"
                                 + var22.toPayDay() / 2L
                                 + "$ §fпридёт с ближайшим PAY DAY."
                           )
                        );
                     }
                  }
               }

               FLPVBlanks.Blank var26 = FLPVBlanks.record(var8, var10);
               if (var8.isPlayable()) {
                  FLPVFactionLog.record(
                     var8,
                     FLPVFactionLog.Kind.FINE,
                     var9,
                     var1.getGameProfile().getName(),
                     (var26 == null ? "" : "бланк №" + var26.id + ": ") + var3 + "$ - " + var15
                  );
               }

               var1.sendSystemMessage(
                  Component.literal(
                     "§7[Взаимодействие] §cВам выписан административный штраф в размере §a"
                        + var3
                        + "$ §cсотрудником военной полиции §b"
                        + var9
                        + " §cпо причине: §f"
                        + var15
                  )
               );
            } else {
               LAST_ISSUED.put(var0.getUUID(), var5);
            }

            FLPVActionLog.log(var9, var2, "выписал штраф", describe(var10));
            var0.sendSystemMessage(
               Component.literal("§7[Взаимодействие] §fВы выписали штраф игроку §e" + var2 + " §fв размере §a" + var3 + "$ §fпо причине: §7" + var15)
            );
            return null;
         } else {
            return "Сумма штрафа: от 50 до 50000 $.";
         }
      } else {
         return "Заполните причину в бланке.";
      }
   }

   public static String describe(FLPVBlanks.Blank var0) {
      StringBuilder var1 = new StringBuilder();
      if (var0.kind == 1) {
         var1.append(var0.amount).append("$");
      } else {
         var1.append(var0.minutes).append(" мин.");
      }

      var1.append("; причина: ").append(var0.reason);
      if (!var0.article.isEmpty()) {
         var1.append("; статья/пункт: ").append(var0.article);
      }

      var1.append("; оформил: ").append(var0.officerWritten.isEmpty() ? var0.officer : var0.officerWritten);
      if (var0.partner != null && !var0.partner.isEmpty()) {
         var1.append("; напарник: ").append(var0.partner);
      }

      if (!var0.subjectWritten.isEmpty() && !var0.subjectWritten.equalsIgnoreCase(var0.subject)) {
         var1.append("; в бланке указан: ").append(var0.subjectWritten);
      }

      if (!var0.notes.isEmpty()) {
         var1.append("; доказательства/примечания: ").append(var0.notes);
      }

      return var1.toString();
   }

   public static long shareOf(long var0, int var2) {
      return Math.max(0L, var0) * Math.max(0, Math.min(100, var2)) / 100L;
   }

   public static FLPVFines.Split distribute(ServerPlayer var0, long var1, String var3) {
      return distribute(var0, var1, var3, null);
   }

   public static String partnerProblem(ServerPlayer var0, ServerPlayer var1, ServerPlayer var2) {
      if (var2 == null) {
         return "Напарник не найден на сервере: впишите его игровое имя.";
      } else if (var2 == var0) {
         return "Напарник — другой сотрудник, не вы.";
      } else if (var1 != null && var2 == var1) {
         return "Нарушитель не может быть напарником.";
      } else if (inMilitaryPolice(var2) && FLPVFriendlyFire.sameFaction(var2, var0)) {
         return var2.level() == var0.level() && !(var2.distanceToSqr(var0) > 256.0) ? null : "Напарник должен стоять рядом с вами (до 16 блоков).";
      } else {
         return "Напарник должен быть сотрудником военной полиции вашей стороны.";
      }
   }

   public static FLPVFines.Split distribute(ServerPlayer var0, long var1, String var3, ServerPlayer var4) {
      FLPVTeam var5 = FLPVTeams.teamOf(var0);
      String var6 = var0.getGameProfile().getName();
      if (!inMilitaryPolice(var0)) {
         if (var5.isPlayable()) {
            FLPVTreasury.addDollars(var5, var1);
            FLPVTreasuryLog.record(var5, 0, FLPVTreasuryLog.Kind.INCOME, var6, var1, 0, "штраф: " + var3);
            FLPVTreasury.syncTeam(var0.server, var5);
         }

         return new FLPVFines.Split(false, 0, 0L, 0L, var5.isPlayable() ? var1 : 0L);
      } else {
         int var7 = percentFor(var0.getUUID());
         long var8 = shareOf(var1, var7);
         long var10 = var1 - var8;
         if (var8 > 0L) {
            long var12 = var4 == null ? 0L : var8 / 2L;
            FLPVPayDay.addFineBonus(var0.getUUID(), var8 - var12);
            if (var12 > 0L) {
               FLPVPayDay.addFineBonus(var4.getUUID(), var12);
            }
         }

         if (var10 > 0L) {
            FLPVUnitTreasury.add(var5, FLPVRanks.Subdivision.VP, var10, 0);
            FLPVTreasuryLog.record(var5, FLPVRanks.Subdivision.VP, FLPVTreasuryLog.Kind.INCOME, var6, var10, 0, "штраф: " + var3);
         }

         return new FLPVFines.Split(true, var7, var8, var10, 0L);
      }
   }

   public record Split(boolean military, int percent, long toPayDay, long toUnit, long toSide) {
   }
}
