package com.flpv.look;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public final class LookAccessories {
   private static final Map<String, LookAccessories.Accessory> BY_ID = new LinkedHashMap<>();

   private LookAccessories() {
   }

   private static ResourceLocation model(String var0) {
      return new ResourceLocation("flpv", var0);
   }

   private static void register(LookAccessories.Accessory var0) {
      BY_ID.put(var0.id(), var0);
   }

   public static LookAccessories.Accessory byId(String var0) {
      return var0 == null ? null : BY_ID.get(var0);
   }

   public static boolean fits(String var0, LookSlot var1) {
      LookAccessories.Accessory var2 = byId(var0);
      return var2 != null && var2.offered() && var2.slot() == var1;
   }

   public static List<LookAccessories.Accessory> inSlot(LookSlot var0) {
      ArrayList var1 = new ArrayList();

      for (LookAccessories.Accessory var3 : BY_ID.values()) {
         if (var3.offered() && var3.slot() == var0) {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static boolean anyOffered() {
      for (LookAccessories.Accessory var1 : BY_ID.values()) {
         if (var1.offered()) {
            return true;
         }
      }

      return false;
   }

   public static List<LookAccessories.Accessory> all() {
      return Collections.unmodifiableList(new ArrayList<>(BY_ID.values()));
   }

   public static List<ResourceLocation> allModels() {
      ArrayList var0 = new ArrayList();

      for (LookAccessories.Accessory var2 : BY_ID.values()) {
         var0.addAll(var2.models());
      }

      return var0;
   }

   static {
      register(
         new LookAccessories.Accessory(
            "glasses_pixel",
            LookSlot.FACE,
            List.of(model("item/look/glasses_pixel"), model("item/look/glasses_pixel_arms")),
            0.0F,
            -4.0F,
            -4.85F,
            0.0F,
            0.0F,
            0.625F,
            false
         )
      );

      for (LookFaceMasks.Mask var1 : LookFaceMasks.all()) {
         register(
            new LookAccessories.Accessory(
               var1.accessoryId(), LookSlot.FACE, List.of(model("item/look/mask/" + var1.id())), 0.0F, -5.9F, -1.06F, 0.0F, 0.0F, 0.44F, true
            )
         );
      }
   }

   public record Accessory(
      String id, LookSlot slot, List<ResourceLocation> models, float x, float y, float z, float pitch, float yaw, float scale, boolean offered
   ) {
      public String langKey() {
         return "flpv.look.acc." + this.id;
      }
   }
}
