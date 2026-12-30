package com.flpv.ugon;

import com.flpv.apps.FLPVBank;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVSkills;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.haul.FLPVCrateZone;
import com.flpv.ivf.IvfFleet;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVPoi;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVZones;
import com.flpv.server.admin.FLPVActionLog;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

public final class FLPVUgonkaTurnIn {
   private static final Map<UUID, FLPVUgonkaTurnIn.Watch> WATCH = new ConcurrentHashMap<>();
   private static final Map<UUID, Object[]> TOLD = new ConcurrentHashMap<>();
   private static final Map<UUID, ArrayDeque<long[]>> PAID = new ConcurrentHashMap<>();
   public static final long HOUR_MS = 3600000L;
   public static long nowForTests;

   private FLPVUgonkaTurnIn() {
   }

   static void clear() {
      WATCH.clear();
      TOLD.clear();
   }

   static void logout(UUID var0) {
      if (var0 != null) {
         TOLD.remove(var0);
      }
   }

   public static FLPVTeam sideOf(Zone var0) {
      return FLPVCrateZone.sideOf(var0);
   }

   public static boolean accepts(ServerPlayer var0, FLPVTeam var1, Zone var2) {
      String var3 = FLPVCrateZone.pmcIdOf(var2);
      if (var3 != null) {
         FLPVOrgs.Org var5 = FLPVPoi.pmcOf(var0);
         return var5 != null && var5.id.equals(var3);
      } else {
         FLPVTeam var4 = sideOf(var2);
         return var4 == var1 || !var4.isPlayable();
      }
   }

   public static List<Zone> zonesAt(Entity var0) {
      ArrayList var1 = new ArrayList();
      if (var0 != null && FLPVZones.hasCrateZone()) {
         String var2 = var0.level().dimension().location().toString();

         for (Zone var4 : FLPVZones.all()) {
            if (var4.type == ZoneType.CRATE_DROP && FLPVCrateZone.contains(var4, var2, var0.getX(), var0.getY(), var0.getZ())) {
               var1.add(var4);
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   private static long now() {
      return nowForTests > 0L ? nowForTests : System.currentTimeMillis();
   }

   public static int hourLimit(UUID var0) {
      int var1 = FLPVUgonka.config().hourlyLimitDollars;
      return var1 <= 0 ? var1 : (int)Math.min(2147483647L, FLPVJobIncome.cap(var1 + FLPVSkills.limitBonus(var0, FLPVSkills.Skill.UGON)));
   }

   public static int hourLeft(UUID var0) {
      int var1 = hourLimit(var0);
      if (var1 > 0 && var0 != null) {
         ArrayDeque<long[]> var2 = PAID.get(var0);
         if (var2 == null) {
            return var1;
         } else {
            long var3 = now() - 3600000L;
            long var5 = 0L;
            synchronized (var2) {
               while (!var2.isEmpty() && ((long[])var2.peekFirst())[0] <= var3) {
                  var2.pollFirst();
               }

               for (long[] var9 : var2) {
                  var5 += var9[1];
               }
            }

            return (int)Math.max(0L, var1 - var5);
         }
      } else {
         return Integer.MAX_VALUE;
      }
   }

   public static int minutesToFree(UUID var0) {
      ArrayDeque var1 = var0 == null ? null : PAID.get(var0);
      if (var1 == null) {
         return 0;
      } else {
         synchronized (var1) {
            long[] var3 = (long[])var1.peekFirst();
            return var3 == null ? 0 : (int)Math.max(1L, (var3[0] + 3600000L - now() + 59999L) / 60000L);
         }
      }
   }

   public static void notePaid(UUID var0, int var1) {
      if (var1 > 0 && var0 != null) {
         ArrayDeque var2 = PAID.computeIfAbsent(var0, var0x -> new ArrayDeque<>());
         synchronized (var2) {
            var2.addLast(new long[]{now(), var1});
         }
      }
   }

   public static Map<String, long[][]> exportHour() {
      HashMap var0 = new HashMap();
      long var1 = now() - 3600000L;
      PAID.forEach((var3, var4) -> {
         synchronized (var4) {
            long[][] var6 = var4.stream().filter(var2x -> var2x[0] > var1).map(var0xx -> (long[])((long[])var0xx).clone()).toArray(long[][]::new);
            if (var6.length > 0) {
               var0.put(var3.toString(), var6);
            }
         }
      });
      return var0;
   }

   public static void importHour(Map<String, long[][]> var0) {
      if (var0 != null) {
         long var1 = now() - 3600000L;
         long var3 = now();
         var0.forEach((var4, var5) -> {
            if (var5 != null) {
               try {
                  ArrayDeque var6 = PAID.computeIfAbsent(UUID.fromString(var4), var0xx -> new ArrayDeque<>());
                  synchronized (var6) {
                     if (!var6.isEmpty()) {
                        return;
                     }

                     for (long[] var11 : var5) {
                        if (var11 != null && var11.length >= 2 && var11[0] > var1 && var11[0] <= var3) {
                           var6.addLast((long[])var11.clone());
                        }
                     }
                  }
               } catch (IllegalArgumentException var14) {
               }
            }
         });
      }
   }

   public static void resetLimitForTests() {
      PAID.clear();
      nowForTests = 0L;
   }

   public static FLPVUgonkaTurnIn.Verdict check(ServerPlayer var0, Entity var1) {
      if (var1 == null || var1.isRemoved()) {
         return FLPVUgonkaTurnIn.Verdict.NO_CAR;
      } else if (!FLPVUgonka.isUgonkaCar(var1.getUUID())) {
         return FLPVUgonkaTurnIn.Verdict.NOT_UGONKA;
      } else if (FLPVUgonka.isLocked(var1.getUUID())) {
         return FLPVUgonkaTurnIn.Verdict.LOCKED;
      } else if (!IvfFleet.isDestroyed(var1) && !IvfFleet.isWreck(var1)) {
         if (var0 != null && var1.getControllingPassenger() == var0) {
            FLPVTeam var2 = FLPVTeams.teamOf(var0);
            if (!var2.isPlayable()) {
               return FLPVUgonkaTurnIn.Verdict.NO_FACTION;
            } else {
               List<Zone> var3 = zonesAt(var1);
               if (var3.isEmpty()) {
                  return FLPVUgonkaTurnIn.Verdict.NOT_IN_ZONE;
               } else {
                  for (Zone var5 : var3) {
                     if (accepts(var0, var2, var5)) {
                        return hourLeft(var0.getUUID()) <= 0 ? FLPVUgonkaTurnIn.Verdict.HOUR_LIMIT : FLPVUgonkaTurnIn.Verdict.OK;
                     }
                  }

                  return var3.stream().anyMatch(var0x -> FLPVCrateZone.pmcIdOf(var0x) != null)
                     ? FLPVUgonkaTurnIn.Verdict.PMC_ZONE
                     : FLPVUgonkaTurnIn.Verdict.WRONG_SIDE;
               }
            }
         } else {
            return FLPVUgonkaTurnIn.Verdict.NOT_DRIVER;
         }
      } else {
         return FLPVUgonkaTurnIn.Verdict.WRECK;
      }
   }

   public static FLPVUgonkaTurnIn.Verdict turnIn(ServerPlayer var0, Entity var1) {
      FLPVUgonkaTurnIn.Verdict var2 = check(var0, var1);
      if (var2 != FLPVUgonkaTurnIn.Verdict.OK) {
         return var2;
      } else {
         UUID var3 = var1.getUUID();
         FLPVUgonka.Car var4 = FLPVUgonka.car(var3);
         String var5 = var4 != null && !var4.model.isBlank() ? var4.model : IvfFleet.modelId(var1);
         String var6 = IvfFleet.name(var5);
         FLPVTeam var7 = FLPVTeams.teamOf(var0);
         int var8 = (int)Math.round(FLPVUgonka.rewardFor(var5) * FLPVSkills.multiplier(var0.getUUID(), FLPVSkills.Skill.UGON) * FLPVJobIncome.moneyFactor());
         int var9 = Math.min(var8, hourLeft(var0.getUUID()));
         notePaid(var0.getUUID(), var9);
         ServerLevel var10 = (ServerLevel)var1.level();
         double var11 = var1.getX();
         double var13 = var1.getY();
         double var15 = var1.getZ();
         String var17 = zonesAt(var1).stream().filter(var2x -> accepts(var0, var7, var2x)).map(var0x -> var0x.id).findFirst().orElse("?");
         FLPVUgonka.forgetCar(var3);
         WATCH.remove(var3);
         IvfFleet.remove(var1);
         if (!var1.isRemoved()) {
            var1.discard();
         }

         FLPVUgonka.vehicleRemoved(var3);
         FLPVUserDataManager.UserData var18 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         if (var18 != null && var9 > 0) {
            FLPVBank.note(var0.getGameProfile().getName(), "Сдача угонки");
            var18.dollars = (int)Math.min(2147483647L, (long)var18.dollars + var9);
            FLPVUserDataManager.saveUserData(var0.getUUID(), var18);
            FLPVPromotion.addEarnings(var0.getUUID(), var9);
         }

         FLPVUserDataManager.triggerSync(var0);
         FLPVSkills.add(var0, FLPVSkills.Skill.UGON, 1);
         if (var9 > 0) {
            FLPVJobUnits.done(var0, FLPVJobUnits.Job.UGON, 1);
         }

         FLPVOrgs.Org var19 = FLPVPoi.pmcOf(var0);
         int var20;
         if (var19 != null) {
            var20 = (int)FLPVJobIncome.scale(var7, "ugon-mat", Math.max(0, FLPVUgonka.config().turnInFactionMaterials));
            if (var20 > 0) {
               FLPVOrgs.payTreasury(var19, 0L, var20, "сдача угонки: " + var0.getGameProfile().getName());
            }
         } else {
            var20 = FLPVMaterials.addFaction(var7, (int)FLPVJobIncome.scale(var7, "ugon-mat", Math.max(0, FLPVUgonka.config().turnInFactionMaterials)));
            if (var20 > 0) {
               FLPVTreasuryLog.record(var7, 0, FLPVTreasuryLog.Kind.INCOME, var0.getGameProfile().getName(), 0L, var20, "сдача угонки");
               FLPVTreasury.syncTeam(var0.server, var7);
            }
         }

         var10.sendParticles(ParticleTypes.HAPPY_VILLAGER, var11, var13 + 1.0, var15, 16, 1.0, 0.6, 1.0, 0.0);
         var10.playSound(null, var11, var13, var15, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 1.0F, 0.8F);
         var0.sendSystemMessage(
            Component.literal(
               "§a[Угонка] Угонка сдана: +"
                  + var9
                  + " $"
                  + (var20 > 0 ? " §7(казне фракции +" + var20 + " троф.)" : "")
                  + " §7— "
                  + var6
                  + "."
                  + (var9 < var8 ? " §eЛимит " + hourLimit(var0.getUUID()) + " $ в час: выплачен остаток." : "")
            )
         );
         var0.displayClientMessage(Component.literal("§aУгонка сдана: +" + var9 + " $"), true);
         FLPVActionLog.log(
            var0.getGameProfile().getName(),
            "Угонка",
            "сдал угонку",
            var6
               + " +"
               + var9
               + " $, казне +"
               + var20
               + " троф., зона "
               + var17
               + (var4 != null && !var4.thief.isBlank() && !var4.thief.equals(var0.getGameProfile().getName()) ? ", вскрыл " + var4.thief : "")
         );
         return FLPVUgonkaTurnIn.Verdict.OK;
      }
   }

   public static void tick(MinecraftServer var0, long var1) {
      if (var0 != null) {
         List<FLPVUgonka.Car> var3 = FLPVUgonka.pickedCars();
         if (!var3.isEmpty() && FLPVZones.hasCrateZone()) {
            long var4 = Math.max(0L, Math.round(FLPVUgonka.config().turnInSeconds * 1000.0));
            HashSet var6 = new HashSet();

            for (FLPVUgonka.Car var8 : var3) {
               UUID var9 = FLPVUgonka.uuid(var8.id);
               ServerLevel var10 = FLPVUgonka.levelOf(var0, var8.dim);
               Entity var11 = var9 != null && var10 != null ? var10.getEntity(var9) : null;
               if (var11 != null && !var11.isRemoved() && !zonesAt(var11).isEmpty()) {
                  ServerPlayer var13 = var11.getControllingPassenger() instanceof ServerPlayer var14 ? var14 : null;
                  if (var13 == null) {
                     for (ServerPlayer var22 : IvfFleet.crewOf(var11)) {
                        tell(var22, var1, "§7[Угонка] Сдать угонку может только водитель.");
                     }
                  } else {
                     FLPVUgonkaTurnIn.Verdict var20 = check(var13, var11);
                     if (var20 != FLPVUgonkaTurnIn.Verdict.OK) {
                        tell(var13, var1, "§c[Угонка] " + var20.text);
                     } else {
                        var6.add(var9);
                        FLPVUgonkaTurnIn.Watch var15 = WATCH.computeIfAbsent(var9, var2 -> {
                           FLPVUgonkaTurnIn.Watch var3x = new FLPVUgonkaTurnIn.Watch();
                           var3x.since = var1;
                           return var3x;
                        });
                        long var16 = var4 - (var1 - var15.since);
                        if (var16 <= 0L) {
                           turnIn(var13, var11);
                           var13.connection.send(new ClientboundClearTitlesPacket(true));
                        } else {
                           tell(var13, var1, "§e[Угонка] Сдача угонки через " + seconds(var16) + " с… §7(не выезжайте из зоны)");
                           long var18 = Long.parseLong(seconds(var16));
                           if (var15.shown != var18) {
                              var15.shown = var18;
                              var13.connection.send(new ClientboundSetTitlesAnimationPacket(0, 30, 6));
                              var13.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§7не выезжайте из зоны сдачи")));
                              var13.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§eСДАЧА УГОНКИ: §f" + var18 + " с")));
                           }
                        }
                     }
                  }
               }
            }

            WATCH.keySet().retainAll(var6);
         } else {
            if (!WATCH.isEmpty()) {
               WATCH.clear();
            }
         }
      }
   }

   private static String seconds(long var0) {
      return String.valueOf(Math.max(1L, (var0 + 999L) / 1000L));
   }

   private static void tell(ServerPlayer var0, long var1, String var3) {
      Object[] var4 = TOLD.get(var0.getUUID());
      if (var4 == null || !var3.equals(var4[0]) || var1 - (Long)var4[1] >= 1500L) {
         TOLD.put(var0.getUUID(), new Object[]{var3, var1});
         var0.displayClientMessage(Component.literal(var3), true);
      }
   }

   public static enum Verdict {
      OK(""),
      NO_CAR("Машины нет."),
      NOT_UGONKA("Это не угонка: сдают только машины с точек угонок."),
      LOCKED("Машина заперта: сначала вскройте замок."),
      WRECK("Машина разбита: такую не принимают."),
      NOT_DRIVER("Сдать угонку может только водитель."),
      NO_FACTION("Угонки принимают только у игроков фракций."),
      NOT_IN_ZONE("Машина не в зоне сдачи ящиков."),
      WRONG_SIDE("Это зона сдачи другой стороны: угонку сдают в своей или ничьей зоне сдачи."),
      PMC_ZONE("Это зона сдачи ЧВК: чужим угонку здесь не принимают."),
      HOUR_LIMIT("Лимит заработка на угонках за час исчерпан: сдайте машину позже.");

      public final String text;

      private Verdict(String var3) {
         this.text = var3;
      }
   }

   private static final class Watch {
      long since;
      long shown = -1L;
   }
}
