package com.flpv.client.org;

import com.flpv.client.gui.economy.PixelIcons;
import com.flpv.org.OrgFlag;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

public final class OrgFlags {
   public static final OrgFlags.FlagDef[] FLAGS = new OrgFlags.FlagDef[]{
      new OrgFlags.FlagDef("f01", -15000805, -5036498, 1, "skull", -1),
      new OrgFlags.FlagDef("f02", -13804632, -855310, 2, "shield", -670639),
      new OrgFlags.FlagDef("f03", -11572433, -13746405, 5, "crosshair", -1775408),
      new OrgFlags.FlagDef("f04", -3827174, -15000805, 3, "gem", -1),
      new OrgFlags.FlagDef("f05", -5036498, -855310, 3, "bolt", -15000805),
      new OrgFlags.FlagDef("f06", -12827824, -14736340, 4, "tank", -2038034),
      new OrgFlags.FlagDef("f07", -13804632, -5036498, 1, "plane", -1),
      new OrgFlags.FlagDef("f08", -13923367, -15260102, 6, "gear", -3620),
      new OrgFlags.FlagDef("f09", -14714278, -855310, 4, "shield", -1),
      new OrgFlags.FlagDef("f10", -9748576, -15000805, 2, "skull", -670639),
      new OrgFlags.FlagDef("f11", -7693912, -13945792, 5, "gun", -15000805),
      new OrgFlags.FlagDef("f12", -5036498, -15000805, 6, "crosshair", -855310),
      new OrgFlags.FlagDef("f13", -13842768, -15323078, 3, "bullet", -1),
      new OrgFlags.FlagDef("f14", -855310, -13804632, 6, "user", -13804632),
      new OrgFlags.FlagDef("f15", -15000805, -3827174, 5, "truck", -3827174),
      new OrgFlags.FlagDef("f16", -8774104, -670639, 1, "link", -670639)
   };
   private static final Map<Integer, ResourceLocation> CUSTOM = new HashMap<>();
   private static int counter;
   public static final ResourceLocation SVOBODA = new ResourceLocation("flpv", "textures/gui/flags/flag_svoboda.png");
   public static final ResourceLocation ALFA = new ResourceLocation("flpv", "textures/gui/flags/flag_alfa.png");

   private OrgFlags() {
   }

   public static ResourceLocation picture(String var0) {
      return "svoboda".equals(var0) ? SVOBODA : ("alfa".equals(var0) ? ALFA : null);
   }

   public static OrgFlags.FlagDef of(String var0) {
      for (OrgFlags.FlagDef var4 : FLAGS) {
         if (var4.id().equals(var0)) {
            return var4;
         }
      }

      return FLAGS[0];
   }

   public static ResourceLocation texture(byte[] var0) {
      if (!OrgFlag.valid(var0)) {
         return null;
      } else {
         int var1 = Arrays.hashCode(var0);
         ResourceLocation var2 = CUSTOM.get(var1);
         if (var2 != null) {
            return var2;
         } else {
            NativeImage var3 = new NativeImage(24, 16, false);

            for (int var4 = 0; var4 < 16; var4++) {
               for (int var5 = 0; var5 < 24; var5++) {
                  int var6 = OrgFlag.color(var0[var4 * 24 + var5]);
                  int var7 = var6 & -16711936 | var6 >>> 16 & 0xFF | (var6 & 0xFF) << 16;
                  var3.setPixelRGBA(var5, var4, var7);
               }
            }

            DynamicTexture var8 = new DynamicTexture(var3);
            var8.setFilter(false, false);
            ResourceLocation var9 = new ResourceLocation("flpv", "org_flag/" + ++counter);
            Minecraft.getInstance().getTextureManager().register(var9, var8);
            CUSTOM.put(var1, var9);
            return var9;
         }
      }
   }

   public static void clear() {
      TextureManager var0 = Minecraft.getInstance().getTextureManager();

      for (ResourceLocation var2 : CUSTOM.values()) {
         var0.release(var2);
      }

      CUSTOM.clear();
   }

   public static void draw(GuiGraphics var0, String var1, byte[] var2, int var3, int var4, int var5, int var6) {
      ResourceLocation var7 = picture(var1);
      if (var7 != null) {
         var0.fill(var3 - 1, var4 - 1, var3 + var5 + 1, var4 + var6 + 1, -16447476);
         var0.blit(var7, var3, var4, var5, var6, 0.0F, 0.0F, 256, 144, 256, 144);
      } else {
         ResourceLocation var8 = "custom".equals(var1) ? texture(var2) : null;
         if (var8 != null) {
            var0.fill(var3 - 1, var4 - 1, var3 + var5 + 1, var4 + var6 + 1, -16447476);
            var0.blit(var8, var3, var4, var5, var6, 0.0F, 0.0F, 24, 16, 24, 16);
         } else {
            OrgFlags.FlagDef var9 = of(var1);
            var0.fill(var3 - 1, var4 - 1, var3 + var5 + 1, var4 + var6 + 1, -16447476);
            switch (var9.pattern()) {
               case 1:
                  var0.fill(var3, var4, var3 + var5, var4 + var6 / 2, var9.c1());
                  var0.fill(var3, var4 + var6 / 2, var3 + var5, var4 + var6, var9.c2());
                  break;
               case 2:
                  var0.fill(var3, var4, var3 + var5 / 2, var4 + var6, var9.c1());
                  var0.fill(var3 + var5 / 2, var4, var3 + var5, var4 + var6, var9.c2());
                  break;
               case 3:
                  var0.fill(var3, var4, var3 + var5, var4 + var6, var9.c1());

                  for (int var19 = 0; var19 < var6; var19++) {
                     int var21 = (int)Math.round(var5 * (1.0 - (var19 + 1.0) / var6));
                     var0.fill(var3 + var21, var4 + var19, var3 + var5, var4 + var19 + 1, var9.c2());
                  }
                  break;
               case 4:
                  var0.fill(var3, var4, var3 + var5, var4 + var6, var9.c1());
                  var0.fill(var3, var4 + var6 / 3, var3 + var5, var4 + 2 * var6 / 3, var9.c2());
                  break;
               case 5:
                  var0.fill(var3, var4, var3 + var5, var4 + var6, var9.c1());
                  int var18 = Math.max(1, var6 / 8);
                  var0.fill(var3 + var18, var4 + var18, var3 + var5 - var18, var4 + var6 - var18, var9.c2());
                  break;
               case 6:
                  var0.fill(var3, var4, var3 + var5, var4 + var6, var9.c1());
                  int var10 = Math.max(1, var6 / 5);
                  int var11 = var3 + (int)(var5 * 0.36);
                  var0.fill(var11 - var10 / 2, var4, var11 - var10 / 2 + var10, var4 + var6, var9.c2());
                  var0.fill(var3, var4 + var6 / 2 - var10 / 2, var3 + var5, var4 + var6 / 2 - var10 / 2 + var10, var9.c2());
                  break;
               default:
                  var0.fill(var3, var4, var3 + var5, var4 + var6, var9.c1());
            }

            int var20 = Math.min(var5, var6) - 2;
            if (var20 >= 4) {
               String[] var22 = PixelIcons.of(var9.icon());
               int var12 = var3 + (var5 - var20) / 2;
               int var13 = var4 + (var6 - var20) / 2;

               for (int var14 = 0; var14 < var20; var14++) {
                  String var15 = var22[Math.min(15, var14 * 16 / var20)];

                  for (int var16 = 0; var16 < var20; var16++) {
                     int var17 = Math.min(15, var16 * 16 / var20);
                     if (var17 < var15.length() && var15.charAt(var17) == '#') {
                        var0.fill(var12 + var16, var13 + var14, var12 + var16 + 1, var13 + var14 + 1, var9.iconColor());
                     }
                  }
               }
            }
         }
      }
   }

   public record FlagDef(String id, int c1, int c2, int pattern, String icon, int iconColor) {
   }
}
