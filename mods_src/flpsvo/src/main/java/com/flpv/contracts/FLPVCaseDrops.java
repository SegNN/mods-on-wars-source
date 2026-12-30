package com.flpv.contracts;

import com.flpv.gunskin.CaseSkins;
import com.flpv.gunskin.FLPVSkinMarket;
import com.flpv.server.admin.FLPVActionLog;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class FLPVCaseDrops {
   public static volatile double testChance = -1.0;
   private static final int MAX_ROLLS = 20;
   private static final int ORE_PER_ROLL = 10;
   private static final Map<UUID, Integer> ORE_CARRY = new HashMap<>();

   private FLPVCaseDrops() {
   }

   public static void roll(ServerPlayer var0, FLPVJobUnits.Job var1, int var2) {
      FLPVDailyContracts.Config var3 = FLPVDailyContracts.config();
      double var4 = testChance;
      double var6 = var4 >= 0.0 ? var4 : var3.caseDropChance;
      if (var6 > 0.0) {
         int var8 = var1 == FLPVJobUnits.Job.ORE ? oreRolls(var0, var2) : Math.min(20, var2);
         if (var8 > 0) {
            ThreadLocalRandom var9 = ThreadLocalRandom.current();
            boolean var10 = false;

            for (int var11 = 0; var11 < var8 && !var10; var11++) {
               var10 = var9.nextDouble() < var6;
            }

            if (var10) {
               String var20 = var0.getUUID().toString();
               long var12 = System.currentTimeMillis();
               synchronized (FLPVDailyContracts.class) {
                  FLPVDailyContracts.State var15 = FLPVDailyContracts.state();
                  if (var4 < 0.0) {
                     if (var15.drops.getOrDefault(var20, 0) >= var3.caseDropsPerDay) {
                        return;
                     }

                     Long var16 = var15.lastDrop.get(var20);
                     if (var16 != null && var12 - var16 < var3.caseDropGapMinutes * 60000L) {
                        return;
                     }
                  }

                  List var21 = CaseSkins.cases();
                  if (!var21.isEmpty()) {
                     CaseSkins.Case var17 = (CaseSkins.Case)var21.get(var9.nextInt(var21.size()));
                     if (FLPVSkinMarket.grantFreeCase(var0.getUUID(), var17.gunId())) {
                        var15.drops.merge(var20, 1, Integer::sum);
                        var15.lastDrop.put(var20, var12);
                        FLPVDailyContracts.markDirty();
                        announce(var0, var17, var1);
                     }
                  }
               }
            }
         }
      }
   }

   private static synchronized int oreRolls(ServerPlayer var0, int var1) {
      int var2 = ORE_CARRY.getOrDefault(var0.getUUID(), 0) + Math.max(0, var1);
      ORE_CARRY.put(var0.getUUID(), var2 % 10);
      return Math.min(20, var2 / 10);
   }

   private static void announce(ServerPlayer var0, CaseSkins.Case var1, FLPVJobUnits.Job var2) {
      String var3 = var1.gunName();
      var0.sendSystemMessage(Component.literal("§6[Маркет] §e§lВЫ НАШЛИ КЕЙС НА СКИНЫ «" + var3 + "»! §7Откройте бесплатно: планшет > МАРКЕТ > КЕЙСЫ."));
      if (var0.connection != null) {
         var0.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
         var0.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§6ВЫ НАШЛИ КЕЙС!")));
         var0.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§fНа скины «" + var3 + "» · МАРКЕТ > КЕЙСЫ")));
      }

      var0.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8F, 1.1F);
      var0.playNotifySound(SoundEvents.CHEST_OPEN, SoundSource.MASTER, 0.6F, 1.2F);
      FLPVActionLog.log(var0.getGameProfile().getName(), "Маркет", "нашёл кейс", var3 + " (" + var2.name().toLowerCase(Locale.ROOT) + ")");
   }
}
