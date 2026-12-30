package com.flpv.client.kpk;

import com.flpv.client.hud.BattleHud;
import com.flpv.client.kpk.app.VehiclesApp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;

final class NavPlaces {
   private static volatile List<NavPlaces.Place> own = List.of();
   private static volatile List<double[]> closed = List.of();
   private static List<NavPlaces.Row> rows = List.of();
   private static long made;

   private NavPlaces() {
   }

   static List<NavPlaces.Place> own() {
      return own;
   }

   static List<double[]> closed() {
      return closed;
   }

   static void clear() {
      own = List.of();
      closed = List.of();
   }

   static void receive(FriendlyByteBuf var0) {
      ArrayList var1 = new ArrayList();

      for (int var2 = var0.readUnsignedByte(); var2 > 0; var2--) {
         var1.add(new NavPlaces.Place(var0.readUtf(24), var0.readUtf(40), var0.readDouble(), var0.readDouble(), var0.readDouble()));
      }

      ArrayList var8 = new ArrayList();

      for (int var3 = var0.readUnsignedByte(); var3 > 0; var3--) {
         var8.add(new double[]{var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readDouble()});
      }

      boolean var9 = var8.size() == closed.size();

      for (int var4 = 0; var9 && var4 < var8.size(); var4++) {
         var9 = Arrays.equals((double[])var8.get(var4), closed.get(var4));
      }

      if (!var9) {
         closed = List.copyOf(var8);
      }

      if (!var1.equals(own)) {
         own = List.copyOf(var1);
         NavPlaces.Place var10 = null;

         for (NavPlaces.Place var6 : (List<NavPlaces.Place>)var1) {
            if (var6.kind.equals("BASE")) {
               var10 = var6;
            }
         }

         ArrayList<MapRoads.Way> var11 = new ArrayList<>();

         for (NavPlaces.Place var7 : (List<NavPlaces.Place>)var1) {
            if (var7.work()) {
               var11.add(var10 == null ? new MapRoads.Way(var7.x, var7.z, var7.x, var7.z) : new MapRoads.Way(var10.x, var10.z, var7.x, var7.z));
            }
         }

         if (!var11.isEmpty()) {
            MapRoads.ask(var11);
         }
      }
   }

   static int mine(KpkMapZones.Entry var0) {
      String var1 = var0.kind() == 1 ? "FACTORY" : (var0.kind() == 2 ? "MINE" : (var0.kind() == 5 ? "LUMBER" : ""));
      if (var1.isEmpty()) {
         return 0;
      } else {
         boolean var2 = false;

         for (NavPlaces.Place var4 : own) {
            if (var4.kind.equals(var1)) {
               var2 = true;
               if (var4.x >= var0.minX() - 48.0 && var4.x <= var0.maxX() + 48.0 && var4.z >= var0.minZ() - 48.0 && var4.z <= var0.maxZ() + 48.0) {
                  return 1;
               }
            }
         }

         return var2 && var0.kind() == 1 ? -1 : 0;
      }
   }

   static List<NavPlaces.Row> rows(Minecraft var0) {
      long var1 = System.currentTimeMillis();
      if (var1 - made >= 1000L && var0.player != null && var0.level != null) {
         made = var1;
         String var3 = var0.level.dimension().location().toString();
         double var4 = var0.player.getX();
         double var6 = var0.player.getZ();
         ArrayList var8 = new ArrayList();
         ArrayList var9 = new ArrayList();
         ArrayList var10 = new ArrayList();
         ArrayList var11 = new ArrayList();
         ArrayList var12 = new ArrayList();
         KpkCapture.State var13 = KpkCapture.state();
         if (var13.active()) {
            var8.add(
               new NavPlaces.Row(
                  27, "Квадрат " + var13.cell(), (var13.minX() + var13.maxX()) / 2.0, Double.NaN, (var13.minZ() + var13.maxZ()) / 2.0, false, true
               )
            );
         }

         int var14 = 0;
         int var15 = 0;

         for (NavPlaces.Place var17 : own) {
            if (var17.kind.equals("FACTORY")) {
               var14++;
            }
         }

         for (NavPlaces.Place var31 : own) {
            String var18 = BattleHud.sentence(var31.label);
            boolean var19 = var31.y != var31.y;
            String var20 = var31.kind;
            switch (var20) {
               case "FACTORY":
                  boolean var22 = !var18.equalsIgnoreCase("завод")
                     && !var18.equals("Станок завода")
                     && var18.chars().anyMatch(var0x -> var0x >= 1040 && var0x <= 1103);
                  var15++;
                  var9.add(
                     new NavPlaces.Row(
                        MapIcons.zone(1),
                        var22 ? (var18.toLowerCase(Locale.ROOT).contains("завод") ? var18 : "Завод «" + var18 + "»") : (var14 > 1 ? "Завод " + var15 : "Завод"),
                        var31.x,
                        var31.y,
                        var31.z,
                        false,
                        var19
                     )
                  );
                  break;
               case "MINE":
                  var9.add(new NavPlaces.Row(MapIcons.zone(2), "Шахта", var31.x, var31.y, var31.z, false, var19));
                  break;
               case "LUMBER":
                  var9.add(new NavPlaces.Row(MapIcons.zone(5), "Лесопилка", var31.x, var31.y, var31.z, false, var19));
                  break;
               case "TRUCKER":
                  var9.add(new NavPlaces.Row(3, var18, var31.x, var31.y, var31.z, false, var19));
                  break;
               case "PLANT":
                  var9.add(new NavPlaces.Row(13, var18, var31.x, var31.y, var31.z, false, var19));
                  break;
               case "BASE":
                  var10.add(new NavPlaces.Row(24, "База", var31.x, Double.NaN, var31.z, false, true));
                  break;
               case "WAREHOUSE":
                  var10.add(new NavPlaces.Row(7, var18, var31.x, var31.y, var31.z, false, var19));
                  break;
               case "CHECKPOINT":
                  var10.add(new NavPlaces.Row(25, "КПП", var31.x, var31.y, var31.z, false, var19));
                  break;
               case "TRAINING":
                  var10.add(new NavPlaces.Row(MapIcons.zone(0), var18, var31.x, var31.y, var31.z, false, var19));
                  break;
               default:
                  var10.add(new NavPlaces.Row(13, var18, var31.x, var31.y, var31.z, false, var19));
            }
         }

         String[] var30 = new String[]{null, null, null, "Нефтекачка", null, null, "ПВД", "Аренда машин", "Гараж", "Авиация", "Перебойщик"};

         for (int var32 = 3; var32 < var30.length; var32++) {
            if (var30[var32] != null) {
               KpkMapZones.Entry var35 = null;
               double var37 = Double.MAX_VALUE;

               for (KpkMapZones.Entry var39 : KpkMapZones.entries()) {
                  if (var39.kind() == var32 && (var39.dim().isEmpty() || var39.dim().equals(var3))) {
                     double var23 = (var39.minX() + var39.maxX()) / 2.0;
                     double var25 = (var39.minZ() + var39.maxZ()) / 2.0;
                     double var27 = Math.hypot(var23 - var4, var25 - var6);
                     if (var32 == 6 && var11.size() < 6) {
                        var11.add(
                           new NavPlaces.Row(
                              MapIcons.zone(var32),
                              var39.name() != null && !var39.name().isBlank() ? "ПВД " + var39.name() : "ПВД",
                              var23,
                              Double.NaN,
                              var25,
                              false,
                              false
                           )
                        );
                     } else if (var27 < var37) {
                        var37 = var27;
                        var35 = var39;
                     }
                  }
               }

               if (var32 != 6 && var35 != null) {
                  var11.add(
                     new NavPlaces.Row(
                        MapIcons.zone(var32),
                        var30[var32],
                        (var35.minX() + var35.maxX()) / 2.0,
                        Double.NaN,
                        (var35.minZ() + var35.maxZ()) / 2.0,
                        false,
                        var32 == 3
                     )
                  );
               }
            }
         }

         for (VehiclesApp.Row var36 : VehiclesApp.rows()) {
            if (var36.status() == 1 && var36.located() && var3.equals(var36.dim())) {
               var12.add(new NavPlaces.Row(MapIcons.vehicle(var36.registry()), var36.name(), var36.x(), var36.y(), var36.z(), true, false));
            }
         }

         ArrayList var34 = new ArrayList();
         group(var34, "Бой", var8);
         group(var34, "Работа", var9);
         group(var34, "База и люди", var10);
         group(var34, "Рядом", var11);
         group(var34, "Моя техника", var12);
         if (!var34.equals(rows)) {
            rows = List.copyOf(var34);
         }

         return rows;
      } else {
         return rows;
      }
   }

   private static void group(List<NavPlaces.Row> var0, String var1, List<NavPlaces.Row> var2) {
      if (!var2.isEmpty()) {
         var0.add(new NavPlaces.Row(-1, var1, 0.0, 0.0, 0.0, false, false));
         var0.addAll(var2);
      }
   }

   static boolean closedAt(double var0, double var2) {
      for (double[] var5 : closed) {
         if (var0 >= var5[0] && var0 <= var5[2] && var2 >= var5[1] && var2 <= var5[3]) {
            return true;
         }
      }

      return false;
   }

   record Place(String kind, String label, double x, double y, double z) {
      boolean work() {
         return this.kind.equals("FACTORY") || this.kind.equals("MINE") || this.kind.equals("LUMBER");
      }
   }

   record Row(int icon, String name, double x, double y, double z, boolean vehicle, boolean zone) {
   }
}
