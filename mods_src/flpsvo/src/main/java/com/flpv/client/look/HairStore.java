package com.flpv.client.look;

import com.flpv.FLPV;
import com.flpv.look.HairStyles;
import com.flpv.look.LookData;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;

public final class HairStore {
   private static final ResourceLocation PAINT = new ResourceLocation("flpv", "textures/look/hair/paint.png");
   private static final ResourceLocation BOWS = new ResourceLocation("flpv", "textures/look/hair/bows.png");
   private static final ResourceLocation BALD = new ResourceLocation("flpv", "textures/entity/chvk_1.png");
   static final LookData NOTHING = new LookData();
   private static volatile boolean ready;
   private static final Map<LookMasks.Mask, HairPaint.Head[]> BARE = new IdentityHashMap<>();
   private static final Map<LookMasks.Mask, Boolean> RAISED = new IdentityHashMap<>();

   private HairStore() {
   }

   static void load(ResourceManager var0) {
      ready = false;

      try {
         HairPaint.load(LookMasks.picture(var0.getResourceOrThrow(PAINT)));
         HairPaint.loadBows(LookMasks.picture(var0.getResourceOrThrow(BOWS)), 64 * HairStyles.bows().size());
         ready = true;
      } catch (Exception var2) {
         FLPV.LOGGER.warn("[Look] the hair could not be read, everybody keeps the hair of the uniform: {}", var2.toString());
      }

      BARE.clear();
      RAISED.clear();
   }

   static boolean girl(LookMasks.Mask var0, LookData var1) {
      if (var1.face > 0) {
         return true;
      } else {
         HairStyles.Style var2 = var1.styled() ? HairStyles.style(var1.hairStyle) : null;
         return var2 != null ? var2.female() : var0.woman();
      }
   }

   static HairPaint.Head bare(LookMasks.Mask var0, int var1) {
      HairPaint.Head[] var2 = BARE.computeIfAbsent(var0, var0x -> new HairPaint.Head[4]);
      HairPaint.Head var3 = var2[var1];
      if (var3 == null) {
         LookMasks.Mask var4 = LookMasks.forSkin(BALD);
         boolean var5 = var4 != null && var4.size() == var0.size();
         var2[var1] = var3 = HairPaint.bare(var0.skin(), var0.codes(), var0.size(), var5 ? var4.skin() : null, var5 ? var4.codes() : null, false, var1);
      }

      return var3;
   }

   static int hair(LookMasks.Mask var0, LookData var1) {
      return var1.hair >= 0 ? var1.hair : (girl(var0, var1) ? var0.plain()[2] : bare(var0, 1).hair());
   }

   static int skin(LookMasks.Mask var0, LookData var1) {
      return var1.skin >= 0 ? var1.skin : var0.plain()[0];
   }

   private static int row(LookData var0) {
      HairStyles.Style var1 = var0.styled() ? HairStyles.style(var0.hairStyle) : null;
      return var1 == null ? HairStyles.UNIFORM_ROW : var1.row();
   }

   private static int off(LookData var0) {
      return (var0.styled() ? 1 : 0) | (var0.bearded() ? 2 : 0);
   }

   private static int beardRow(LookData var0) {
      HairStyles.Beard var1 = var0.bearded() ? HairStyles.beard(var0.beard) : null;
      return var1 == null ? -1 : var1.row();
   }

   private static int bowRow(LookData var0) {
      return Math.min(row(var0), HairStyles.styles(true).size());
   }

   private static int bow(String var0) {
      List var1 = HairStyles.bows();

      for (int var2 = 0; var2 < var1.size(); var2++) {
         if (((HairStyles.Bow)var1.get(var2)).id().equals(var0)) {
            return var2;
         }
      }

      return -1;
   }

   static int matters(LookMasks.Mask var0, LookData var1) {
      return !girl(var0, var1) && !var1.styled() ? (raised(var0) ? -193 : 0) | (var1.bearded() ? 214 : 0) : -1;
   }

   private static boolean raised(LookMasks.Mask var0) {
      Boolean var1 = RAISED.get(var0);
      if (var1 != null) {
         return var1;
      } else {
         int var2 = var0.size();
         boolean var3 = false;

         for (int var4 = 0; var4 < var2 * var2 / 4 && !var3; var4++) {
            var3 = var4 % var2 >= var2 / 2 && var0.skin()[var4] >>> 24 != 0;
         }

         RAISED.put(var0, var3);
         return var3;
      }
   }

   static int[] dress(LookMasks.Mask var0, LookData var1, int var2) {
      int var3 = var0.size();
      if (!ready) {
         return LookRecolor.apply(var0.skin(), var0.codes(), var1);
      } else {
         int[] var4;
         if (girl(var0, var1)) {
            var4 = LookRecolor.apply(var0.skin(), var0.codes(), var1);
            if (var4 == null) {
               return null;
            }

            int var5 = skin(var0, var1);
            int var6 = hair(var0, var1);
            HairPaint.girl(var4, var3, var5);
            HairPaint.lay(var4, var3, row(var1), var6, false, var2);
            HairPaint.face(var4, var3, var1.face - 1, var5, var1.eyes >= 0 ? var1.eyes : var0.plain()[1], var6, var2);
            if (var1.bowed()) {
               HairPaint.bow(var4, var3, bowRow(var1), bow(var1.bow), var6, var1.bowRgb(), var2);
            }
         } else if (off(var1) == 0) {
            var4 = LookRecolor.apply(var0.skin(), var0.codes(), var1);
            if (var4 == null) {
               return null;
            }
         } else {
            HairPaint.Head var9 = bare(var0, off(var1));
            int[] var10 = (int[])var0.skin().clone();
            byte[] var7 = (byte[])var0.codes().clone();
            System.arraycopy(var9.skin(), 0, var10, 0, var9.skin().length);
            System.arraycopy(var9.codes(), 0, var7, 0, var9.codes().length);
            var4 = LookRecolor.apply(var10, var7, var1);
            if (var4 == null) {
               return null;
            }

            int var8 = hair(var0, var1);
            if (var1.styled()) {
               HairPaint.lay(var4, var3, row(var1), var8, false, var2);
            }

            HairPaint.lay(var4, var3, beardRow(var1), var8, true, var2);
         }

         HairPaint.trim(var4, var3, var2);
         return var4;
      }
   }

   public static int worn(UUID var0) {
      return HairCover.of(var0);
   }

   public static int wornBy(ItemStack var0, ItemStack var1, ItemStack var2, ItemStack var3, ItemStack var4, LookData var5) {
      return HairCover.bits(var0, var1, var2, var3, var4, var5);
   }

   public static void body(int var0) {
      HairCover.body = var0;
   }

   public static boolean onBody() {
      return HairCover.body >= 0;
   }

   public static void trim(int[] var0, int var1, int var2) {
      HairPaint.trim(var0, var1, var2);
   }

   public static Object[] shave(int[] var0, byte[] var1, LookData var2) {
      if (ready && off(var2) != 0) {
         HairPaint.Head var3 = HairPaint.bare(var0, var1, 64, null, null, true, off(var2));
         int var4 = var2.hair >= 0 ? var2.hair : (var2.styled() ? var3 : HairPaint.bare(var0, var1, 64, null, null, true, 1)).hair();
         int[] var5 = (int[])var0.clone();
         System.arraycopy(var3.skin(), 0, var5, 0, var3.skin().length);
         System.arraycopy(var3.codes(), 0, var1, 0, var3.codes().length);
         return new Object[]{var5, var4};
      } else {
         return null;
      }
   }

   public static void lay(int[] var0, LookData var1, int var2, int var3) {
      if (var1.styled()) {
         HairPaint.lay(var0, 64, row(var1), var2, false, var3);
      }

      HairPaint.lay(var0, 64, beardRow(var1), var2, true, var3);
   }

   public static void bow(int[] var0, LookData var1, int var2, int var3) {
      HairPaint.bow(var0, 64, bowRow(var1), bow(var1.bow), var2, var1.bowRgb(), var3);
   }
}
