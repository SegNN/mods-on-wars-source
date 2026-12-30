package com.flpv.pvp;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVPvpBots {
   private static final String[] NAMES = new String[]{
      "Jake",
      "Mike",
      "Tom",
      "Ryan",
      "Liam",
      "Noah",
      "Ethan",
      "Mason",
      "Logan",
      "Lucas",
      "Jack",
      "Owen",
      "Luke",
      "Dylan",
      "Caleb",
      "Nathan",
      "Aiden",
      "Connor",
      "Hunter",
      "Cole",
      "Blake",
      "Chase",
      "Wyatt",
      "Tyler",
      "Brandon",
      "Kevin",
      "Alex",
      "Max",
      "Leo",
      "Sam",
      "Ben",
      "Dan",
      "Josh",
      "Zack",
      "Finn",
      "Drew",
      "Emma",
      "Mia",
      "Zoe",
      "Lily",
      "Ava",
      "Chloe",
      "Ella",
      "Grace",
      "Ruby",
      "Nora",
      "Kate",
      "Amy",
      "Jess",
      "Lena"
   };
   private static final String[] WORDS = new String[]{
      "Wolf",
      "Fox",
      "Raven",
      "Viper",
      "Ghost",
      "Storm",
      "Shadow",
      "Hawk",
      "Tiger",
      "Bear",
      "Falcon",
      "Cobra",
      "Ninja",
      "Rogue",
      "Frost",
      "Blaze",
      "Thunder",
      "Sniper",
      "Rider",
      "Hunter",
      "Pixel",
      "Turbo",
      "Lucky",
      "Alpha",
      "Delta",
      "Echo",
      "Zero",
      "Nova",
      "Rex",
      "Kane"
   };
   private static final List<FLPVPvpBots.Plan> PENDING = new ArrayList<>();
   private static long nextRoundAt;

   private FLPVPvpBots() {
   }

   public static synchronized void clear() {
      PENDING.clear();
      nextRoundAt = 0L;
   }

   public static synchronized void tick(MinecraftServer var0, long var1) {
      FLPVPvp.Config var3 = FLPVPvp.config();
      if (!var3.botsEnabled) {
         PENDING.clear();
      } else if (nextRoundAt == 0L) {
         nextRoundAt = var1 + 60000L + ThreadLocalRandom.current().nextLong(60000L);
      } else {
         Iterator var4 = PENDING.iterator();

         while (var4.hasNext()) {
            FLPVPvpBots.Plan var5 = (FLPVPvpBots.Plan)var4.next();
            if (var5.at() > var1) {
               break;
            }

            var4.remove();
            if (!FLPVPvp.botStake(var5.name(), var5.amount())) {
               PENDING.clear();
               break;
            }
         }

         if (var1 >= nextRoundAt && PENDING.isEmpty() && FLPVPvp.dollarWheelIdle()) {
            plan(var0, var3, var1);
            nextRoundAt = var1 + var3.botIntervalMinutes * 60000L;
         }
      }
   }

   private static void plan(MinecraftServer var0, FLPVPvp.Config var1, long var2) {
      ThreadLocalRandom var4 = ThreadLocalRandom.current();
      int var5 = var1.botMin + var4.nextInt(var1.botMax - var1.botMin + 1);
      HashSet var6 = new HashSet();
      if (var0 != null) {
         for (ServerPlayer var8 : var0.getPlayerList().getPlayers()) {
            var6.add(var8.getGameProfile().getName().toLowerCase(Locale.ROOT));
         }
      }

      long var15 = var2;

      for (int var9 = 0; var9 < var5; var9++) {
         String var10 = nick(var4, var6);
         long var11 = Math.max(1L, (var1.botStakeMax - var1.botStakeMin) / 5L + 1L);
         long var13 = Math.min(var1.botStakeMax, var1.botStakeMin + var4.nextLong(var11) * 5L);
         PENDING.add(new FLPVPvpBots.Plan(var10, var13, var15));
         var15 += 3000L + var4.nextLong(9000L);
      }
   }

   static String nick(ThreadLocalRandom var0, Set<String> var1) {
      for (int var2 = 0; var2 < 40; var2++) {
         String var3 = var0.nextInt(3) == 0 ? WORDS[var0.nextInt(WORDS.length)] : NAMES[var0.nextInt(NAMES.length)];

         String var4 = switch (var0.nextInt(6)) {
            case 0 -> var3 + "_" + (10 + var0.nextInt(90));
            case 1 -> var3 + (1980 + var0.nextInt(30));
            case 2 -> "x" + var3 + "x";
            case 3 -> var3 + "_" + WORDS[var0.nextInt(WORDS.length)];
            case 4 -> var3 + var0.nextInt(10, 1000);
            default -> var3;
         };
         if (var4.length() > 16) {
            var4 = var4.substring(0, 16);
         }

         if (var1.add(var4.toLowerCase(Locale.ROOT))) {
            return var4;
         }
      }

      return "Player" + var0.nextInt(1000, 10000);
   }

   private record Plan(String name, long amount, long at) {
   }
}
