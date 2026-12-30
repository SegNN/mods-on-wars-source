package com.flpv.hangar;

import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfRules;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;
import mcinterface1201.WrapperPlayer;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.items.components.AItemPack;
import minecrafttransportsimulator.items.components.AItemPart;
import minecrafttransportsimulator.items.instances.ItemVehicle;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.jsondefs.JSONPartDefinition;
import minecrafttransportsimulator.jsondefs.JSONSubDefinition;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.packloading.PackParser;
import org.apache.logging.log4j.LogManager;

public final class FLPVHangarCustom {
   private FLPVHangarCustom() {
   }

   public static List<FLPVHangarCustom.Skin> skins(String var0, String var1) {
      if (!IvfRules.isIvfRegistry(var0)) {
         return skins(var0);
      } else {
         ArrayList var2 = new ArrayList();
         IvfFleet.Model var3 = IvfFleet.model(var1);
         if (var3 == null) {
            return var2;
         } else {
            for (String var5 : var3.paints()) {
               var2.add(new FLPVHangarCustom.Skin(var5, var3.paintNames().getOrDefault(var5, var5)));
            }

            return var2;
         }
      }
   }

   public static String paintTexture(String var0, String var1) {
      IvfFleet.Model var2 = IvfFleet.model(var0);
      return var2 == null ? "" : var2.paintTextures().getOrDefault(var1, "");
   }

   public static List<FLPVHangarCustom.Skin> skins(String var0) {
      ArrayList var1 = new ArrayList();

      try {
         ItemVehicle var2 = FLPVHangarIv.item(var0, "");
         if (var2 == null || var2.definition == null || ((JSONVehicle)var2.definition).definitions == null) {
            return var1;
         }

         for (JSONSubDefinition var4 : ((JSONVehicle)var2.definition).definitions) {
            String var5 = var4.subName == null ? "" : var4.subName;
            String var6 = var4.name != null && !var4.name.isBlank() ? var4.name : (var5.isEmpty() ? "Заводская" : var5);
            var1.add(new FLPVHangarCustom.Skin(var5, var6));
         }
      } catch (Throwable var7) {
      }

      return var1;
   }

   private static boolean optionalSlot(JSONPartDefinition var0) {
      if (var0 != null && var0.types != null && !var0.types.isEmpty()) {
         if (var0.defaultPart != null && !var0.defaultPart.isEmpty()) {
            return false;
         } else {
            for (String var2 : var0.types) {
               if (var2 != null && var2.startsWith("generic")) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   public static List<FLPVHangarCustom.Kit> kits(String var0, String var1) {
      ArrayList var2 = new ArrayList();
      if (IvfRules.isIvfRegistry(var0)) {
         IvfFleet.Model var15 = IvfFleet.model(var1);
         if (var15 == null) {
            return var2;
         } else {
            for (String var18 : var15.kits()) {
               String var20 = IvfFleet.kitIvPartId(var18);
               var2.add(new FLPVHangarCustom.Kit(-1, var18, IvfFleet.kitName(var18), var20.length() > 40 ? "" : var20, IvfRules.kitKey(var18)));
            }

            return var2;
         }
      } else {
         try {
            ItemVehicle var3 = FLPVHangarIv.item(var0, var1);
            if (var3 == null || var3.definition == null || ((JSONVehicle)var3.definition).parts == null) {
               return var2;
            }

            LinkedHashMap<String, AItemPart> var4 = new LinkedHashMap<>();

            for (AItemPack var6 : PackParser.getAllPackItems()) {
               if (var6 instanceof AItemPart var7
                  && var7.definition != null
                  && ((JSONPart)var7.definition).packID != null
                  && ((JSONPart)var7.definition).systemName != null) {
                  String var8 = ((JSONPart)var7.definition).packID + ":" + ((JSONPart)var7.definition).systemName;
                  if (!var4.containsKey(var8) || var7.subDefinition == null || var7.subDefinition.subName == null || var7.subDefinition.subName.isEmpty()) {
                     var4.put(var8, var7);
                  }
               }
            }

            List var17 = ((JSONVehicle)var3.definition).parts;

            for (int var19 = 0; var19 < var17.size(); var19++) {
               JSONPartDefinition var21 = (JSONPartDefinition)var17.get(var19);
               if (optionalSlot(var21)) {
                  for (Entry<String, AItemPart> var9 : var4.entrySet()) {
                     AItemPart var10 = var9.getValue();
                     if (((JSONPart)var10.definition).generic != null
                        && ((JSONPart)var10.definition).generic.type != null
                        && var21.types.contains(((JSONPart)var10.definition).generic.type)) {
                        boolean var11;
                        try {
                           var11 = var10.isPartValidForPackDef(var21, var3.subDefinition, true);
                        } catch (Throwable var13) {
                           var11 = true;
                        }

                        if (var11) {
                           String var12 = var10.subDefinition != null && var10.subDefinition.name != null && !var10.subDefinition.name.isBlank()
                              ? var10.subDefinition.name
                              : (String)var9.getKey();
                           var2.add(new FLPVHangarCustom.Kit(var19, (String)var9.getKey(), var12, ((JSONPart)var10.definition).generic.type));
                        }
                     }
                  }
               }
            }
         } catch (Throwable var14) {
         }

         return var2;
      }
   }

   public static void apply(EntityVehicleF_Physics var0, WrapperPlayer var1, List<String> var2) {
      if (var0 != null && var2 != null) {
         for (String var4 : var2) {
            try {
               int var5 = var4.indexOf(124);
               if (var5 >= 0) {
                  int var6 = Integer.parseInt(var4.substring(0, var5));
                  String var7 = var4.substring(var5 + 1);
                  String[] var8 = var7.split(":", 2);
                  if (var8.length == 2 && (Object)PackParser.getItem(var8[0], var8[1]) instanceof AItemPart var10) {
                     var0.addPartFromStack(var10.getNewStack(null), var1, var6, true, false);
                  }
               }
            } catch (Throwable var11) {
               LogManager.getLogger("flpv").warn("Hangar: cannot fit the kit {}", var4, var11);
            }
         }
      }
   }

   public record Kit(int slot, String part, String name, String type, String keyOverride) {
      public Kit(int var1, String var2, String var3, String var4) {
         this(var1, var2, var3, var4, null);
      }

      public String key() {
         return this.keyOverride != null ? this.keyOverride : this.slot + "|" + this.part;
      }
   }

   public record Skin(String sub, String name) {
   }
}
