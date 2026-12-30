package com.flpv.inbound.nuclear.radiation;

import java.util.Locale;
import net.minecraft.network.chat.Component;

public final class GeigerFormat {
   public static final double BACKGROUND_USV = 0.15;

   private GeigerFormat() {
   }

   public static double microSievertsPerHour(double var0) {
      return var0 * 10000.0 + 0.15;
   }

   public static Component rate(double var0) {
      double var2 = microSievertsPerHour(var0);
      if (var2 < 1000.0) {
         return Component.translatable("inbound.unit.usv_h", new Object[]{number(var2)});
      } else {
         return var2 < 1000000.0
            ? Component.translatable("inbound.unit.msv_h", new Object[]{number(var2 / 1000.0)})
            : Component.translatable("inbound.unit.sv_h", new Object[]{number(var2 / 1000000.0)});
      }
   }

   private static String number(double var0) {
      if (var0 >= 100.0) {
         return String.format(Locale.ROOT, "%.0f", var0);
      } else {
         return var0 >= 10.0 ? String.format(Locale.ROOT, "%.1f", var0) : String.format(Locale.ROOT, "%.2f", var0);
      }
   }
}
