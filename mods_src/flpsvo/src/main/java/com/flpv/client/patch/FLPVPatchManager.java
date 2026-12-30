package com.flpv.client.patch;

import com.flpv.server.FLPVCaseOpener;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public final class FLPVPatchManager {
   public static final int GRID_W = 22;
   public static final int GRID_H = 15;
   public static final int EXPORT_SIZE = 88;
   public static final int EXPORT_SCALE = 4;
   public static final int EXPORT_Y_OFFSET = 14;
   private static final Map<String, ResourceLocation> LOADED_TEXTURES = new HashMap<>();
   private static final Map<String, int[][]> DRAFT_CANVASES = new HashMap<>();
   private static final Set<String> SAVED_PATCHES = new HashSet<>();
   public static final int DEFAULT_BG_COLOR = -14014426;
   public static final int DEFAULT_BORDER_COLOR = -15067114;
   private static final Map<String, Object[]> ARMOR_TEXTURES = new HashMap<>();

   private FLPVPatchManager() {
   }

   public static File getPatchesDir() {
      File var0 = new File(Minecraft.getInstance().gameDirectory, "config/flpv/custom_patches");
      if (!var0.exists()) {
         var0.mkdirs();
      }

      return var0;
   }

   public static boolean hasSavedPatch(String var0) {
      if (var0 == null) {
         return false;
      } else if (SAVED_PATCHES.contains(var0)) {
         return true;
      } else {
         File var1 = new File(getPatchesDir(), var0 + ".png");
         if (var1.exists()) {
            SAVED_PATCHES.add(var0);
            return true;
         } else {
            return false;
         }
      }
   }

   public static void markPatchSaved(String var0) {
      if (var0 != null) {
         SAVED_PATCHES.add(var0);
      }
   }

   public static int[][] getOrCreateDraft(String var0) {
      if (DRAFT_CANVASES.containsKey(var0)) {
         return DRAFT_CANVASES.get(var0);
      } else {
         int[][] var1 = createDefaultCanvas();
         File var2 = new File(getPatchesDir(), var0 + ".png");
         if (var2.exists()) {
            try {
               BufferedImage var3 = ImageIO.read(var2);
               if (var3 != null) {
                  if (var3.getWidth() == 88 && var3.getHeight() == 88) {
                     for (int var9 = 0; var9 < 15; var9++) {
                        for (int var10 = 0; var10 < 22; var10++) {
                           int var11 = var10 * 4 + 2;
                           int var12 = 14 + var9 * 4 + 2;
                           if (var11 < var3.getWidth() && var12 < var3.getHeight()) {
                              var1[var9][var10] = var3.getRGB(var11, var12);
                           }
                        }
                     }
                  } else {
                     int var4 = Math.min(22, var3.getWidth());
                     int var5 = Math.min(15, var3.getHeight());

                     for (int var6 = 0; var6 < var5; var6++) {
                        for (int var7 = 0; var7 < var4; var7++) {
                           var1[var6][var7] = var3.getRGB(var7, var6);
                        }
                     }
                  }
               }
            } catch (Throwable var8) {
            }
         }

         DRAFT_CANVASES.put(var0, var1);
         return var1;
      }
   }

   public static void saveDraft(String var0, int[][] var1) {
      int[][] var2 = new int[15][22];

      for (int var3 = 0; var3 < 15; var3++) {
         System.arraycopy(var1[var3], 0, var2[var3], 0, 22);
      }

      DRAFT_CANVASES.put(var0, var2);
   }

   public static int[][] createDefaultCanvas() {
      int[][] var0 = new int[15][22];

      for (int var1 = 0; var1 < 15; var1++) {
         for (int var2 = 0; var2 < 22; var2++) {
            if (isInsideFlag(var2, var1)) {
               if (isFlagBorder(var2, var1)) {
                  var0[var1][var2] = -15067114;
               } else {
                  var0[var1][var2] = -14014426;
               }
            } else {
               var0[var1][var2] = 0;
            }
         }
      }

      return var0;
   }

   public static boolean isInsideFlag(int var0, int var1) {
      return var0 >= 0 && var0 < 22 && var1 >= 0 && var1 < 15;
   }

   public static boolean isFlagBorder(int var0, int var1) {
      return !isInsideFlag(var0, var1) ? false : var0 == 0 || var0 == 21 || var1 == 0 || var1 == 14;
   }

   public static ResourceLocation armorTexture(String var0) {
      if (var0 == null) {
         return armorTextureUncached(null);
      } else {
         long var1 = System.currentTimeMillis();
         Object[] var3 = ARMOR_TEXTURES.get(var0);
         if (var3 != null && var1 < (Long)var3[1]) {
            return (ResourceLocation)var3[0];
         } else {
            ResourceLocation var4 = armorTextureUncached(var0);
            if (ARMOR_TEXTURES.size() > 256) {
               ARMOR_TEXTURES.clear();
            }

            ARMOR_TEXTURES.put(var0, new Object[]{var4, var1 + 3000L});
            return var4;
         }
      }
   }

   private static ResourceLocation armorTextureUncached(String var0) {
      ResourceLocation var1 = new ResourceLocation("flpv", "textures/gui/patches/custom_patch_blank.png");
      if (var0 != null && !var0.isBlank()) {
         try {
            if (var0.toLowerCase(Locale.ROOT).contains("custom_patch")) {
               ResourceLocation var2 = getPatchTexture(var0);
               if (var2 != null) {
                  return var2;
               }
            }

            String var5 = var0.trim();
            if (var5.endsWith(".png")) {
               var5 = var5.substring(0, var5.length() - 4);
            }

            String var3 = FLPVCaseOpener.getPatchIdByName(var5);
            if (var3 != null && !var3.isEmpty()) {
               var5 = var3.endsWith(".png") ? var3.substring(0, var3.length() - 4) : var3;
            }

            var5 = var5.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");

            while (var5.contains("__")) {
               var5 = var5.replace("__", "_");
            }

            return !var5.isEmpty() && !var5.equals("_") ? new ResourceLocation("flpv", "textures/gui/patches/" + var5 + ".png") : var1;
         } catch (Throwable var4) {
            return var1;
         }
      } else {
         return var1;
      }
   }

   public static ResourceLocation getPatchTexture(String var0) {
      if ((
            var0 == null
               || var0.isEmpty()
               || var0.equalsIgnoreCase("Кастомная нашивка")
               || var0.equalsIgnoreCase("Нашивка ССО")
               || var0.equalsIgnoreCase("Пустая нашивка")
         )
         && !hasSavedPatch(var0)) {
         return new ResourceLocation("flpv", "textures/gui/patches/custom_patch_blank.png");
      } else if (LOADED_TEXTURES.containsKey(var0)) {
         return LOADED_TEXTURES.get(var0);
      } else {
         String var1 = var0.toLowerCase().replaceAll("[^a-z0-9_.-]", "_");
         File var2 = new File(getPatchesDir(), var1 + ".png");
         if (!var2.exists()) {
            var2 = new File(getPatchesDir(), var0 + ".png");
         }

         if (!var2.exists()) {
            return new ResourceLocation("flpv", "textures/gui/patches/custom_patch_blank.png");
         } else {
            try {
               ResourceLocation var7;
               try (FileInputStream var3 = new FileInputStream(var2)) {
                  NativeImage var4 = NativeImage.read(Format.RGBA, var3);
                  DynamicTexture var5 = new DynamicTexture(var4);
                  ResourceLocation var6 = new ResourceLocation("flpv", "textures/dynamic_patches/" + var1);
                  Minecraft.getInstance().getTextureManager().register(var6, var5);
                  LOADED_TEXTURES.put(var0, var6);
                  var7 = var6;
               }

               return var7;
            } catch (Exception var10) {
               return new ResourceLocation("flpv", "textures/gui/patches/custom_patch_blank.png");
            }
         }
      }
   }

   public static ResourceLocation registerCustomPatchFromBytes(String var0, byte[] var1) {
      try {
         ByteArrayInputStream var2 = new ByteArrayInputStream(var1);
         NativeImage var3 = NativeImage.read(Format.RGBA, var2);
         DynamicTexture var4 = new DynamicTexture(var3);
         String var5 = var0.toLowerCase().replaceAll("[^a-z0-9_.-]", "_");
         ResourceLocation var6 = new ResourceLocation("flpv", "textures/dynamic_patches/" + var5);
         Minecraft.getInstance().getTextureManager().register(var6, var4);
         LOADED_TEXTURES.put(var0, var6);
         ARMOR_TEXTURES.clear();
         File var7 = new File(getPatchesDir(), var5 + ".png");
         Files.write(var7.toPath(), var1);
         markPatchSaved(var0);

         try {
            Class var8 = Class.forName("com.raiiiden.warborn.client.patch.PatchClientData");
            var8.getMethod("receiveTexture", String.class, byte[].class, String.class).invoke(null, var0, var1, "");
            var8.getMethod("receiveTexture", String.class, byte[].class, String.class).invoke(null, var5, var1, "");
         } catch (Throwable var9) {
         }

         return var6;
      } catch (Exception var10) {
         return null;
      }
   }

   public static void savePatchLocal(String var0, byte[] var1) {
      registerCustomPatchFromBytes(var0, var1);
   }

   public static byte[] convertCanvasToPngBytes(int[][] var0) {
      try {
         BufferedImage var1 = new BufferedImage(88, 88, 2);

         for (int var2 = 0; var2 < 15; var2++) {
            for (int var3 = 0; var3 < 22; var3++) {
               int var4 = var0[var2][var3];
               int var5 = var3 * 4;
               int var6 = 14 + var2 * 4;

               for (int var7 = 0; var7 < 4; var7++) {
                  for (int var8 = 0; var8 < 4; var8++) {
                     var1.setRGB(var5 + var8, var6 + var7, var4);
                  }
               }
            }
         }

         ByteArrayOutputStream var10 = new ByteArrayOutputStream();
         ImageIO.write(var1, "png", var10);
         return var10.toByteArray();
      } catch (Exception var9) {
         return new byte[0];
      }
   }
}
