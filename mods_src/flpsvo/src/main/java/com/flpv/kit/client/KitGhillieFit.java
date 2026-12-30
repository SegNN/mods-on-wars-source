package com.flpv.kit.client;

import com.flpv.kit.KitAnchor;
import com.flpv.kit.KitData;
import com.flpv.kit.KitModelItem;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

public final class KitGhillieFit {
   static final float[] MODELLED = new float[]{3.2F, 3.2F, 3.2F, 3.2F};
   private static final String[] BONES = new String[]{"gh_front_hi", "gh_front_lo", "gh_back_hi", "gh_back_lo"};
   private static final float OVER_BACK = 1.0F;
   private static final float OVER_CHEST = 0.7F;
   private static final float OVER_SLEEVE = 0.75F;
   private static final float OPEN = 1.9F;
   private static final float FOOT = 20.5F;

   private KitGhillieFit() {
   }

   static void lay(BakedGeoModel var0, float[] var1) {
      for (int var2 = 0; var2 < BONES.length; var2++) {
         GeoBone var3 = (GeoBone)var0.getBone(BONES[var2]).orElse(null);
         if (var3 != null) {
            var3.setPosZ(var2 < 2 ? MODELLED[var2] - var1[var2] : var1[var2] - MODELLED[var2]);
            var3.markPositionAsChanged();
         }
      }
   }

   private static boolean worn(ItemStack var0) {
      KitData.Part var1 = var0.isEmpty() ? null : KitData.helmetPart(var0, KitAnchor.VGHILLIE);
      return var1 != null && var1.item() instanceof KitModelItem var2 && var2.piece().geoLocation().getPath().contains("ghillie");
   }

   public static float over(ItemStack var0, float var1, float var2, float[] var3, float var4, float var5) {
      if (var3[0] == 0.0F && worn(var0)) {
         if (var3[2] > 0.0F) {
            return 1.0F;
         } else {
            return Math.abs(var1) + var4 > 1.9F && var2 + var5 > 20.5F ? 0.7F : 0.0F;
         }
      } else {
         return 0.0F;
      }
   }

   public static float overSleeve(ItemStack var0) {
      return worn(var0) ? 0.75F : 0.0F;
   }
}
