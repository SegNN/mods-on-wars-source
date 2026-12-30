package com.flpv.client.kpk;

import com.flpv.data.MapMarkerType;
import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

final class MapIcons {
   static final ResourceLocation SHEET = new ResourceLocation("flpv", "textures/gui/map/icons_px.png");
   static final int TANK = 0;
   static final int APC = 1;
   static final int CAR = 2;
   static final int TRUCK = 3;
   static final int HELI = 4;
   static final int JET = 5;
   static final int MOTO = 6;
   static final int CRATE = 7;
   static final int DANGER = 9;
   static final int PIN = 10;
   static final int MEDIC = 11;
   static final int SKULL = 12;
   static final int MAN = 13;
   static final int MORTAR = 14;
   static final int EYE = 15;
   static final int ZONE = 16;
   static final int BASE = 24;
   static final int SHIELD = 25;
   static final int MOVE = 26;
   static final int FIGHT = 27;
   static final int TILE = 28;
   static final int GARAGE = 29;
   static final int AIRFIELD = 30;
   static final int CALL = 31;
   static final int PEREBIV = 97;
   private static final int SELF = 32;
   private static final int ALLY = 64;
   private static final int HEART = 96;
   static final int OWN = -11233568;
   static final int ENEMY = -1947074;
   static final int NOBODY = -4274998;
   static final int ALARM = -1007568;
   static final int MARK = -670639;
   static final int WOUNDED = -43446;
   static final int FRIEND = -9391366;
   static final int WHITE = -1;
   static final int GREEN = -8468384;
   private static final Map<String, Integer> VEHICLES = new HashMap<>();

   private MapIcons() {
   }

   static int zone(int var0) {
      return var0 == 8 ? 29 : (var0 == 9 ? 30 : (var0 == 10 ? 97 : 16 + var0));
   }

   static int arrow(float var0, boolean var1) {
      return (var1 ? 32 : 64) + Math.floorMod(Math.round(var0 / 11.25F), 32);
   }

   static void put(BufferBuilder var0, Matrix4f var1, int var2, float var3, float var4, float var5, float var6, int var7) {
      if (var2 >= 64 && var2 < 96 && (var7 & 16777215) == 15044488) {
         put(var0, var1, 96, var3, var4, var5, var6, var7);
      }

      float var8 = Math.round((var3 - 8.5F * var5) * var6) / var6;
      float var9 = Math.round((var4 - 8.5F * var5) * var6) / var6;
      float var10 = var8 + 16.0F * var5;
      float var11 = var9 + 16.0F * var5;
      float var12 = (var2 & 15) / 16.0F;
      float var13 = (var2 >> 4) / 8.0F;
      float var14 = var12 + 0.0625F;
      float var15 = var13 + 0.125F;
      int var16 = var7 >> 16 & 0xFF;
      int var17 = var7 >> 8 & 0xFF;
      int var18 = var7 & 0xFF;
      int var19 = var7 >>> 24;
      var0.vertex(var1, var8, var11, 0.0F).uv(var12, var15).color(var16, var17, var18, var19).endVertex();
      var0.vertex(var1, var10, var11, 0.0F).uv(var14, var15).color(var16, var17, var18, var19).endVertex();
      var0.vertex(var1, var10, var9, 0.0F).uv(var14, var13).color(var16, var17, var18, var19).endVertex();
      var0.vertex(var1, var8, var9, 0.0F).uv(var12, var13).color(var16, var17, var18, var19).endVertex();
   }

   static int blink(int var0, long var1, int var3) {
      return var1 % var3 * 2L < var3
         ? var0
         : var0 & 0xFF000000 | (var0 >> 16 & 0xFF) + 255 >> 1 << 16 | (var0 >> 8 & 0xFF) + 255 >> 1 << 8 | (var0 & 0xFF) + 255 >> 1;
   }

   static int vehicle(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         Integer var1 = VEHICLES.get(var0);
         if (var1 == null) {
            if (VEHICLES.size() > 256) {
               VEHICLES.clear();
            }

            VEHICLES.put(var0, var1 = kind(var0.toLowerCase(Locale.ROOT).replace("ivf:", "").replace("-", "").replace(" ", "")));
         }

         return var1;
      } else {
         return 2;
      }
   }

   private static int kind(String var0) {
      if (has(var0, "pitbike", "питбайк", "мотоцикл", "moto")) {
         return 6;
      } else if (has(var0, "su25", "су25", "su34", "a10", "f16", "самол")) {
         return 5;
      } else if (has(var0, "ah1", "mi8", "ми8", "mi24", "ми24", "mi28", "ми28", "ka52", "ка52", "uh60", "ah64", "heli", "вертол")) {
         return 4;
      } else if (has(var0, "t72", "т72", "t80", "т80", "t90", "т90", "abrams", "абрамс", "leopard", "леопард", "leclerc", "леклер", "танк")) {
         return 0;
      } else if (has(
         var0, "bradley", "брэдли", "бредли", "bmp", "бмп", "bmd", "бмд", "btr", "бтр", "brdm", "брдм", "cv90", "stryker", "страйкер", "m113", "м113"
      )) {
         return 1;
      } else {
         return has(var0, "ural", "урал", "m939", "м939", "kamaz", "камаз", "truck", "грузов") ? 3 : 2;
      }
   }

   private static boolean has(String var0, String... var1) {
      for (String var5 : var1) {
         if (var0.contains(var5)) {
            return true;
         }
      }

      return false;
   }

   static int of(MapMarkerType var0) {
      return switch (var0) {
         case DANGER -> 9;
         case DANGER_TANK -> 0;
         case DANGER_INFANTRY -> 13;
         case DANGER_APC -> 1;
         case DANGER_HELI -> 4;
         case DANGER_MORTAR -> 14;
         case DANGER_SNIPER -> 2;
         case DANGER_ZU, DANGER_LOGISTICS -> 3;
         case DANGER_MOTORBIKE -> 6;
         case MOVE -> 26;
         case OBJECTIVE_ATTACK -> 27;
         case OBJECTIVE_DEFEND -> 25;
         case SKULL -> 12;
         case CRATE_HACK -> 7;
         case PING_EYE -> 15;
         default -> 10;
      };
   }

   static int colorOf(MapMarkerType var0) {
      return switch (var0) {
         case DANGER, CRATE_HACK -> -1007568;
         default -> !var0.isDanger() && var0 != MapMarkerType.OBJECTIVE_ATTACK ? -670639 : -1947074;
         case MOVE, OBJECTIVE_DEFEND, SQUAD_RHOMBUS -> -8468384;
         case SKULL, PING_EYE, POINT, LABEL -> -1;
      };
   }
}
