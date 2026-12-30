package com.flpv.kit.client;

import com.flpv.kit.KitSlot;
import com.flpv.kit.KitWearItem;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import top.theillusivec4.curios.api.CuriosApi;

final class KitPackFit {
   private static final float HF = -2.27F;
   private static final float HB = 2.27F;
   private static final float HT = 24.27F;
   private static final float HS = 4.27F;
   private static final float HTH = 0.5F;
   private static final float PACK_FRONT = 2.77F;
   static final float[] JACKET = new float[]{-2.27F, 2.27F, 24.27F, 4.27F, 2.27F, -2.27F, 2.27F};
   private static final float[] OTHER_ARMOR = new float[]{-3.0F, 3.0F, 25.0F, 5.0F, 3.0F, -3.0F, 3.0F};
   private static final Map<BakedGeoModel, float[]> SHELL = new IdentityHashMap<>();

   private KitPackFit() {
   }

   static float[] worn(LivingEntity var0) {
      ItemStack var1 = CuriosApi.getCuriosInventory(var0)
         .resolve()
         .flatMap(var0x -> var0x.getStacksHandler(KitSlot.JACKET.curio))
         .filter(var0x -> var0x.getSlots() > 0)
         .map(var0x -> var0x.getStacks().getStackInSlot(0))
         .orElse(ItemStack.EMPTY);
      return worn(var0.getItemBySlot(EquipmentSlot.CHEST), var1);
   }

   static float[] worn(ItemStack var0, ItemStack var1) {
      float[] var2 = (float[])JACKET.clone();
      if (!var0.isEmpty()) {
         grow(var2, shellOf(var0, OTHER_ARMOR));
      }

      if (var1.getItem() instanceof KitWearItem) {
         grow(var2, shellOf(var1, null));
      }

      return var2;
   }

   static void apply(BakedGeoModel var0, float[] var1) {
      float var2 = var1[2] - 24.27F;
      float var3 = var1[0] - -2.27F;
      float var4 = var1[1] - 2.27F;
      float var5 = var1[3] - 4.27F;
      float var6 = (var1[0] + var1[1]) / 2.0F;
      set((GeoBone)var0.getBone("pk_root").orElse(null), 0.0F, 0.0F, Math.max(0.0F, var1[4] - 2.77F), 1.0F);
      set((GeoBone)var0.getBone("hn_front").orElse(null), 0.0F, var2, var3, 1.0F);
      set((GeoBone)var0.getBone("hn_back").orElse(null), 0.0F, var2, var4, 1.0F);
      GeoBone var7 = (GeoBone)var0.getBone("hn_top").orElse(null);
      set(var7, 0.0F, var2, var6, 1.0F);
      if (var7 != null) {
         scale(var7, 1.0F, (var1[1] - var1[0] + 1.0F) / 5.54F);
      }

      for (byte var8 = -1; var8 <= 1; var8 += 2) {
         String var9 = var8 < 0 ? "R" : "L";
         GeoBone var10 = (GeoBone)var0.getBone("hn_low_" + var9).orElse(null);
         if (var10 != null) {
            float var11 = Math.abs(var10.getPivotX());
            float var12 = var1[3] - var11;
            float var13 = var1[5] - var1[0];
            set(var10, 0.0F, var2, var3, 1.0F);
            scale(var10, (float)Math.hypot(var12, var13) / (4.27F - var11), 1.0F);
            var10.setRotY(var8 * (float)Math.atan2(var13, var12));
            var10.markRotationAsChanged();
         }

         GeoBone var14 = (GeoBone)var0.getBone("hn_side_" + var9).orElse(null);
         set(var14, var8 * var5, 0.0F, (var1[5] + var1[6]) / 2.0F, 1.0F);
         if (var14 != null) {
            scale(var14, 1.0F, (var1[6] - var1[5]) / 4.54F);
         }

         set((GeoBone)var0.getBone("hn_rear_" + var9).orElse(null), var8 * var5, 0.0F, var1[4] - 2.27F, 1.0F);
      }
   }

   private static void set(GeoBone var0, float var1, float var2, float var3, float var4) {
      if (var0 != null) {
         var0.setPosX(var1);
         var0.setPosY(var2);
         var0.setPosZ(var3);
         var0.markPositionAsChanged();
         scale(var0, var4, var4);
      }
   }

   private static void scale(GeoBone var0, float var1, float var2) {
      var0.setScaleX(var1);
      var0.setScaleY(1.0F);
      var0.setScaleZ(var2);
      var0.markScaleAsChanged();
   }

   private static void grow(float[] var0, float[] var1) {
      if (var1 != null) {
         var0[0] = Math.min(var0[0], var1[0]);
         var0[5] = Math.min(var0[5], var1[5]);

         for (int var5 : new int[]{1, 2, 3, 4, 6}) {
            var0[var5] = Math.max(var0[var5], var1[var5]);
         }
      }
   }

   private static float[] shellOf(ItemStack var0, float[] var1) {
      KitArmorRenderer var2 = KitClientItems.bodyRenderer(var0.getItem());
      if (var2 == null) {
         return var1;
      } else {
         BakedGeoModel var3 = var2.baked(var0.getItem());
         return var3 == null ? var1 : SHELL.computeIfAbsent(var3, KitPackFit::measure);
      }
   }

   private static float[] measure(BakedGeoModel var0) {
      float[] var1 = (float[])JACKET.clone();

      for (GeoBone var3 : var0.topLevelBones()) {
         walk(var3, false, var1);
      }

      return var1;
   }

   private static void walk(GeoBone var0, boolean var1, float[] var2) {
      var1 |= var0.getName().contains("Body");
      if (var1) {
         for (GeoCube var4 : var0.getCubes()) {
            float[] var5 = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

            for (GeoQuad var9 : var4.quads()) {
               if (var9 != null) {
                  for (GeoVertex var13 : var9.vertices()) {
                     float var14 = -var13.position().x() * 16.0F;
                     float var15 = var13.position().y() * 16.0F;
                     float var16 = var13.position().z() * 16.0F;
                     var5[0] = Math.min(var5[0], var14);
                     var5[1] = Math.min(var5[1], var15);
                     var5[2] = Math.min(var5[2], var16);
                     var5[3] = Math.max(var5[3], var14);
                     var5[4] = Math.max(var5[4], var15);
                     var5[5] = Math.max(var5[5], var16);
                  }
               }
            }

            if (!(var5[0] > var5[3])) {
               float var20 = var5[0] < 0.0F && var5[3] > 0.0F ? 0.0F : Math.min(Math.abs(var5[0]), Math.abs(var5[3]));
               float var21 = Math.max(Math.abs(var5[0]), Math.abs(var5[3]));
               if (over(var20, var21, 0.0F, 3.1F) && over(var5[1], var5[4], 17.0F, 23.0F)) {
                  var2[0] = Math.min(var2[0], var5[2]);
               }

               if (over(var20, var21, 1.5F, 3.1F) && over(var5[1], var5[4], 21.0F, 24.0F)) {
                  var2[1] = Math.max(var2[1], var5[5]);
               }

               if (over(var20, var21, 1.5F, 3.1F) && over(var5[2], var5[5], -0.5F, 0.5F)) {
                  var2[2] = Math.max(var2[2], var5[4]);
               }

               if (over(var5[1], var5[4], 14.0F, 17.0F) && over(var5[2], var5[5], -1.0F, 1.0F)) {
                  var2[3] = Math.max(var2[3], var21);
               }

               if (over(var20, var21, 0.0F, 3.0F) && over(var5[1], var5[4], 14.0F, 22.0F)) {
                  var2[4] = Math.max(var2[4], var5[5]);
               }

               if (over(var20, var21, 3.6F, 6.0F) && over(var5[1], var5[4], 14.0F, 18.0F)) {
                  var2[5] = Math.min(var2[5], var5[2]);
                  var2[6] = Math.max(var2[6], var5[5]);
               }
            }
         }
      }

      for (GeoBone var19 : var0.getChildBones()) {
         walk(var19, var1, var2);
      }
   }

   private static boolean over(float var0, float var1, float var2, float var3) {
      return var0 < var3 && var2 < var1;
   }
}
