package com.flpv.client.kpk;

import com.flpv.client.FLPVClientData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

public final class TabletAccess {
   private static boolean treasury;
   private static boolean donor;
   private static boolean org;
   static Boolean testRecruit;

   private TabletAccess() {
   }

   public static void setTreasury(boolean var0) {
      treasury = var0;
   }

   public static void setDonor(boolean var0) {
      donor = var0;
   }

   public static boolean donor() {
      return donor;
   }

   public static void setOrg(boolean var0) {
      org = var0;
   }

   public static void reset() {
      treasury = false;
      donor = false;
      org = false;
   }

   public static boolean isRecruit() {
      return recruit();
   }

   static boolean recruit() {
      if (testRecruit != null) {
         return testRecruit;
      } else {
         Minecraft var0 = Minecraft.getInstance();
         return var0.player != null && var0.player.hasPermissions(2) ? false : FLPVClientData.clientRankXp <= 0;
      }
   }

   public static boolean visible(MenuSection var0) {
      return switch (var0) {
         case TREASURY -> treasury;
         case SUPPLIER -> !recruit();
         case UNITS -> true;
         case INVENTORY -> donor;
         case ORG -> org;
         case DARKNET, DONATE -> false;
         default -> true;
      };
   }

   public static List<MenuSection> visibleSections() {
      ArrayList var0 = new ArrayList();

      for (MenuSection var4 : MenuSection.values()) {
         if (visible(var4)) {
            var0.add(var4);
         }
      }

      return var0;
   }

   public static int indexOf(MenuSection var0) {
      int var1 = 0;

      for (MenuSection var5 : MenuSection.values()) {
         if (visible(var5)) {
            if (var5 == var0) {
               return var1;
            }

            var1++;
         }
      }

      return -1;
   }
}
