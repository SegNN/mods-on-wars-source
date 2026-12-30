package com.flpv.pvd;

import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVTreasury;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class PvdOwner {
   private PvdOwner() {
   }

   public static String of(UUID var0) {
      String var1 = FLPVFriendlyFire.factionOf(var0);
      return pmc(var1) ? var1 : var1.toLowerCase(Locale.ROOT);
   }

   public static String of(ServerPlayer var0) {
      return of(var0.getUUID());
   }

   private static boolean pmc(String var0) {
      return var0 != null && var0.startsWith("pmc:");
   }

   static FLPVOrgs.Org org(String var0) {
      return pmc(var0) ? FLPVOrgs.byId(var0.substring("pmc:".length())) : null;
   }

   static boolean valid(String var0) {
      return var0 != null && !var0.isEmpty() && (pmc(var0) ? org(var0) != null : FLPVTeam.parse(var0).isPlayable());
   }

   public static String label(String var0) {
      FLPVOrgs.Org var1 = org(var0);
      return var1 != null ? "ЧВК «" + var1.name + "»" : (pmc(var0) ? "ЧВК, которой больше нет" : FLPVTeam.parse(var0).label());
   }

   static boolean enemy(String var0, UUID var1) {
      String var2 = FLPVFriendlyFire.factionOf(var1);
      String var3 = pmc(var0) ? var0 : var0.toUpperCase(Locale.ROOT);
      return !var2.isEmpty() && !var2.equals(var3) && !FLPVFriendlyFire.truce(var3, var2);
   }

   static long dollars(String var0) {
      FLPVOrgs.Org var1 = org(var0);
      return var1 != null ? var1.dollars : (pmc(var0) ? 0L : FLPVTreasury.dollars(FLPVTeam.parse(var0)));
   }

   static void pay(MinecraftServer var0, String var1, int var2, String var3, String var4) {
      FLPVOrgs.Org var5 = org(var1);
      if (var5 != null) {
         FLPVOrgs.spendTreasury(var5.id, var2, 0, var3, var4);
      } else {
         FLPVTeam var6 = FLPVTeam.parse(var1);
         FLPVTreasury.takeDollars(var6, var2);
         FLPVTreasury.syncTeam(var0, var6);
      }
   }

   private static List<FLPVOrgs.Org> companies() {
      ArrayList var0 = new ArrayList();

      for (FLPVOrgs.Org var2 : FLPVOrgs.all()) {
         if (var2.isPmc()) {
            var0.add(var2);
         }
      }

      return var0;
   }

   static List<String> all() {
      ArrayList var0 = new ArrayList<>(List.of(FLPVTeam.RED.configName(), FLPVTeam.BLUE.configName()));

      for (FLPVOrgs.Org var2 : companies()) {
         var0.add("pmc:" + var2.id);
      }

      return var0;
   }

   public static String parse(String var0) {
      if (var0 == null) {
         return null;
      } else {
         List<FLPVOrgs.Org> var1 = companies();
         if (var0.equalsIgnoreCase("pmc")) {
            return var1.size() == 1 ? "pmc:" + var1.get(0).id : null;
         } else {
            for (FLPVOrgs.Org var3 : var1) {
               if (var3.id.equalsIgnoreCase(var0)) {
                  return "pmc:" + var3.id;
               }
            }

            FLPVTeam var4 = FLPVTeam.parse(var0);
            return var4.isPlayable() ? var4.configName() : null;
         }
      }
   }

   public static String words() {
      List<FLPVOrgs.Org> var0 = companies();
      if (var0.size() == 1) {
         return "red, blue или pmc (ЧВК «" + var0.get(0).name + "»)";
      } else {
         StringBuilder var1 = new StringBuilder("red, blue");

         for (FLPVOrgs.Org var3 : var0) {
            var1.append(", ").append(var3.id).append(" (ЧВК «").append(var3.name).append("»)");
         }

         return var1.toString();
      }
   }

   public static RequiredArgumentBuilder<CommandSourceStack, String> argument() {
      return Commands.argument("side", StringArgumentType.word()).suggests((var0, var1) -> {
         String var2 = var1.getRemainingLowerCase();

         for (String var4 : List.of("red", "blue")) {
            if (var4.startsWith(var2)) {
               var1.suggest(var4);
            }
         }

         List<FLPVOrgs.Org> var7 = companies();

         for (FLPVOrgs.Org var5 : var7) {
            String var6 = var7.size() == 1 ? "pmc" : var5.id;
            if (var6.startsWith(var2)) {
               var1.suggest(var6, Component.literal("ЧВК «" + var5.name + "»"));
            }
         }

         return var1.buildFuture();
      });
   }
}
