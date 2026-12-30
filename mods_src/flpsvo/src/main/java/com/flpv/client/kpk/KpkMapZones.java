package com.flpv.client.kpk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class KpkMapZones {
   public static final ResourceLocation[] ICONS = new ResourceLocation[]{
      new ResourceLocation("flpv", "textures/gui/map/zone_range.png"),
      new ResourceLocation("flpv", "textures/gui/map/zone_factory.png"),
      new ResourceLocation("flpv", "textures/gui/map/zone_mine.png"),
      new ResourceLocation("flpv", "textures/gui/map/zone_oil.png"),
      new ResourceLocation("flpv", "textures/gui/map/zone_neutral.png"),
      new ResourceLocation("flpv", "textures/gui/map/zone_lumber.png"),
      new ResourceLocation("flpv", "textures/gui/map/zone_pvd.png"),
      new ResourceLocation("flpv", "textures/gui/map/zone_rent.png")
   };
   public static final ResourceLocation HQ = new ResourceLocation("flpv", "textures/gui/map/zone_hq.png");
   public static final String[] TITLES = new String[]{
      "ТИР", "ЗАВОД", "ШАХТА", "НЕФТЕКАЧКА", "НЕЙТРАЛЬНАЯ ЗОНА", "ЛЕСОПИЛКА", "ПВД", "АРЕНДА", "ГАРАЖ", "АВИАЦИЯ", "ПЕРЕБОЙЩИК"
   };
   public static final int[] COLORS = new int[]{-1513240, -868018, -9723959, -6641736, -1, -7355286, -2514085, -11020608, -2307672, -7351297, -2056128};
   private static volatile List<KpkMapZones.Entry> entries = Collections.emptyList();

   private KpkMapZones() {
   }

   public static String title(KpkMapZones.Entry var0) {
      if ((var0.kind() == 4 || var0.kind() == 6) && var0.name() != null && !var0.name().isBlank()) {
         String var1 = var0.name().toUpperCase(Locale.ROOT);
         return var0.kind() == 6 ? "ПВД " + var1 : var1;
      } else {
         return TITLES[var0.kind()];
      }
   }

   public static List<KpkMapZones.Entry> entries() {
      return entries;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = var1.readVarInt();
         ArrayList var3 = new ArrayList(var2);

         for (int var4 = 0; var4 < var2; var4++) {
            byte var5 = var1.readByte();
            String var6 = var1.readUtf(96);
            double var7 = var1.readDouble();
            double var9 = var1.readDouble();
            double var11 = var1.readDouble();
            double var13 = var1.readDouble();
            String var15 = var1.readUtf(160);
            if (var5 >= 0 && var5 < TITLES.length) {
               var3.add(new KpkMapZones.Entry(var5, var6, var7, var9, var11, var13, var15));
            }
         }

         entries = List.copyOf(var3);
      }
   }

   public record Entry(int kind, String dim, double minX, double minZ, double maxX, double maxZ, String name) {
   }
}
