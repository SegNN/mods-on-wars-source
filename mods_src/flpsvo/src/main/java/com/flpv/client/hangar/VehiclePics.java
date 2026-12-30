package com.flpv.client.hangar;

import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfRules;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public final class VehiclePics {
   private static final Map<String, ResourceLocation> FOUND = new HashMap<>();
   private static final Set<String> MISSING = new HashSet<>();

   private VehiclePics() {
   }

   private static ResourceLocation check(String var0, ResourceLocation var1) {
      if (var1 == null) {
         return null;
      } else {
         ResourceLocation var2 = FOUND.get(var0);
         if (var2 != null) {
            return var2;
         } else if (MISSING.contains(var0)) {
            return null;
         } else {
            try {
               if (Minecraft.getInstance().getResourceManager().getResource(var1).isPresent()) {
                  FOUND.put(var0, var1);
                  return var1;
               }
            } catch (Throwable var4) {
            }

            MISSING.add(var0);
            return null;
         }
      }
   }

   public static ResourceLocation ivf(String var0, String var1) {
      String var2 = var1 != null && !var1.isBlank() ? var1 : IvfFleet.icon(var0);
      return var2 != null && !var2.isBlank() ? check("ivf|" + var2, ResourceLocation.tryParse(var2)) : null;
   }

   public static ResourceLocation side(String var0) {
      return var0 != null && !var0.isBlank()
         ? check("side|" + var0, ResourceLocation.tryParse("flpv:textures/gui/vehside/" + var0.replace(':', '_').toLowerCase(Locale.ROOT) + ".png"))
         : null;
   }

   public static ResourceLocation of(String var0, String var1, String var2) {
      if (var0 == null) {
         return null;
      } else {
         return IvfRules.isIvfRegistry(var0) ? ivf(var1, var2) : ofRegistry(var0);
      }
   }

   public static ResourceLocation ofRegistry(String var0) {
      if (var0 == null) {
         return null;
      } else {
         int var1 = var0.indexOf(58);
         if (var1 < 0) {
            return null;
         } else {
            try {
               return check("iv|" + var0, new ResourceLocation(var0.substring(0, var1), "textures/item/vehicles/" + var0.substring(var1 + 1) + ".png"));
            } catch (Throwable var3) {
               return null;
            }
         }
      }
   }

   public static ResourceLocation ofKey(String var0) {
      String var1 = IvfRules.modelOfItemId(var0);
      return var1 != null ? ivf(var1, "") : ofRegistry(var0);
   }

   public static ResourceLocation ofItemId(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = IvfRules.modelOfItemId(var0);
         if (var1 != null) {
            return ivf(var1, "");
         } else {
            String[] var2 = var0.split(":", -1);
            return var2.length >= 3 && var2[0].equals("iv") ? ofRegistry(var2[1] + ":" + var2[2]) : null;
         }
      }
   }
}
