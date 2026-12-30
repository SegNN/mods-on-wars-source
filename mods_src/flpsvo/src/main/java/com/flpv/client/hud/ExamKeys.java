package com.flpv.client.hud;

import com.flpv.client.FLPVClientData;
import com.flpv.data.FLPVTeam;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;

public final class ExamKeys {
   public static final int SUPERB = 0;
   public static final int ARCADE = 1;
   public static final int REALISTIC = 2;
   public static final int CAP = 11;
   private static final Map<String, KeyMapping> BY_NAME = new HashMap<>();
   private static int size = -1;
   private static Field mode;
   private static Field mi8Mode;
   private static boolean looked;

   private ExamKeys() {
   }

   private static KeyMapping mapping(String var0) {
      KeyMapping[] var1 = Minecraft.getInstance().options.keyMappings;
      if (size != var1.length) {
         BY_NAME.clear();

         for (KeyMapping var5 : var1) {
            BY_NAME.put(var5.getName(), var5);
         }

         size = var1.length;
      }

      return BY_NAME.get(var0);
   }

   public static String key(String var0, String var1) {
      KeyMapping var2 = mapping(var0);
      return var2 == null ? var1 : of(var2);
   }

   public static String of(KeyMapping var0) {
      if (var0 != null && !var0.isUnbound()) {
         Key var1 = var0.getKey();
         if (var1.getType() != Type.SCANCODE) {
            return FLPVVehicleHintsHud.label(var1.getType(), var1.getValue());
         } else {
            String var2 = var1.getDisplayName().getString().toUpperCase(Locale.ROOT);
            return var2.length() > 6 ? var2.substring(0, 6) : var2;
         }
      } else {
         return null;
      }
   }

   public static boolean down(String var0) {
      KeyMapping var1 = mapping(var0);
      return var1 != null && var1.isDown();
   }

   private static boolean mi8() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      if (var0 == null) {
         return false;
      } else {
         return var0.getVehicle() != null ? var0.getVehicle().getClass().getName().endsWith(".Mi8Entity") : FLPVClientData.team() != FLPVTeam.BLUE;
      }
   }

   public static boolean mi8Arcade() {
      return mi8() && flightMode() == 1 && mi8Mode != null;
   }

   public static int flightMode() {
      if (!looked) {
         looked = true;

         try {
            mode = Class.forName("ivf.forge.IvfClientConfig").getField("HELICOPTER_FLIGHT_MODE");
            mi8Mode = Class.forName("ivf.forge.IvfClientConfig").getField("MI8_FLIGHT_MODE");
         } catch (LinkageError | ReflectiveOperationException var5) {
         }
      }

      Field var0 = mi8() && mi8Mode != null ? mi8Mode : mode;

      try {
         if (var0 != null && var0.get(null) instanceof EnumValue var1) {
            String var6 = ((Enum)var1.get()).name();

            return switch (var6) {
               case "ARCADE" -> 1;
               case "REALISTIC" -> 2;
               default -> 0;
            };
         }
      } catch (IllegalStateException | IllegalAccessException var4) {
      }

      return 0;
   }

   public static int capWidth(String var0) {
      return CockpitHud.capWidth(var0);
   }

   public static void keycap(GuiGraphics var0, String var1, int var2, int var3, float var4) {
      CockpitHud.keycap(var0, var1, var2, var3, var4);
   }
}
