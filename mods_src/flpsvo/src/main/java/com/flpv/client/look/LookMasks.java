package com.flpv.client.look;

import com.flpv.FLPV;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

public final class LookMasks implements ResourceManagerReloadListener {
   private static final String DIR = "textures/look/masks";
   private static volatile Map<ResourceLocation, LookMasks.Mask> BY_SKIN = Map.of();

   private static int[] plain(String var0) {
      return switch (var0) {
         case "igil_5" -> new int[]{16179152, 8016182, 2893091};
         case "pendos_5" -> new int[]{16312802, 6260388, 5981760};
         case "chvk_w" -> new int[]{15916236, 6456166, 11375472};
         case "adm_w" -> new int[]{16247010, 9056092, 2038556};
         default -> new int[]{15784134, 6187846, 4862502};
      };
   }

   public static LookMasks.Mask forSkin(ResourceLocation var0) {
      return var0 == null ? null : BY_SKIN.get(var0);
   }

   public static int count() {
      return BY_SKIN.size();
   }

   public void onResourceManagerReload(ResourceManager var1) {
      HashMap var2 = new HashMap();

      for (Entry var4 : var1.listResources("textures/look/masks", var0 -> var0.getNamespace().equals("flpv") && var0.getPath().endsWith(".png")).entrySet()) {
         String var5 = ((ResourceLocation)var4.getKey()).getPath();
         String var6 = var5.substring("textures/look/masks".length() + 1, var5.length() - 4);
         ResourceLocation var7 = new ResourceLocation("flpv", "textures/entity/" + var6 + ".png");

         try {
            int[] var8 = read((Resource)var4.getValue());
            Optional var9 = var1.getResource(var7);
            if (var8 != null && !var9.isEmpty()) {
               int[] var10 = read((Resource)var9.get());
               if (var10 != null) {
                  int var11 = side(var10);
                  int var12 = side(var8);
                  int var13 = var11 / var12;
                  if (var13 >= 1 && var12 * var13 == var11) {
                     byte[] var14 = new byte[var10.length];

                     for (int var15 = 0; var15 < var11; var15++) {
                        for (int var16 = 0; var16 < var11; var16++) {
                           var14[var15 * var11 + var16] = LookRecolor.codeOf(var8[var15 / var13 * var12 + var16 / var13]);
                        }
                     }

                     var2.put(
                        var7, new LookMasks.Mask(var10, var14, var11, var6.equals("igil_5") || var6.equals("pendos_5") || var6.equals("chvk_w"), plain(var6))
                     );
                  }
               }
            }
         } catch (Exception var17) {
            FLPV.LOGGER.warn("[Look] mask {} could not be read: {}", var6, var17.toString());
         }
      }

      BY_SKIN = Map.copyOf(var2);
      HairStore.load(var1);
      ClientLook.dropTextures();
      FLPV.LOGGER.info("[Look] {} uniform masks loaded", var2.size());
   }

   private static int[] read(Resource var0) throws Exception {
      int[] var1 = picture(var0);
      return var1.length != 4096 && var1.length != 16384 ? null : var1;
   }

   static int[] picture(Resource var0) throws Exception {
      int[] var12;
      try (InputStream var1 = var0.open()) {
         NativeImage var2 = NativeImage.read(var1);

         try {
            int var3 = var2.getWidth();
            int var4 = var2.getHeight();
            int[] var5 = new int[var3 * var4];

            for (int var6 = 0; var6 < var4; var6++) {
               for (int var7 = 0; var7 < var3; var7++) {
                  var5[var6 * var3 + var7] = var2.getPixelRGBA(var7, var6);
               }
            }

            var12 = var5;
         } catch (Throwable var10) {
            if (var2 != null) {
               try {
                  var2.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }
            }

            throw var10;
         }

         if (var2 != null) {
            var2.close();
         }
      }

      return var12;
   }

   private static int side(int[] var0) {
      return (int)Math.round(Math.sqrt(var0.length));
   }

   public record Mask(int[] skin, byte[] codes, int size, boolean woman, int[] plain) {
   }
}
