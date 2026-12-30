package com.flpv.client.kpk;

import com.flpv.client.FLPVClientData;
import com.flpv.client.gui.economy.PixelIcons;
import com.flpv.client.org.OrgFlags;
import com.flpv.client.org.OrgTags;
import com.flpv.data.FLPVTeam;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

final class TabletSign {
   private static final float X = 0.0F;
   private static final float Y = 7.3F;
   private static final float BACK = -1.185F;
   private static final Map<String, ResourceLocation> DRAWN = new HashMap<>();

   private TabletSign() {
   }

   static String bone(Player var0) {
      if (OrgTags.isPmc(var0.getUUID())) {
         return "sign_pmc";
      } else {
         FLPVTeam var1 = FLPVClientData.teamOfPlayer(var0);
         return var1 == FLPVTeam.BLUE ? "sign_nato" : (var1 == FLPVTeam.RED ? "sign_rf" : "");
      }
   }

   static void flag(PoseStack var0, MultiBufferSource var1, int var2, Player var3) {
      OrgTags.Tag var4 = OrgTags.of(var3.getUUID());
      if (var4 != null && var4.pmc()) {
         ResourceLocation var5 = OrgFlags.picture(var4.flag());
         float var6 = var5 != null ? 1.3F : 1.38F;
         float var7 = var6 * (var5 != null ? 1.7777778F : 1.5F);
         VertexConsumer var8 = var1.getBuffer(RenderType.entityCutoutNoCull(picture(var4)));
         Matrix4f var9 = var0.last().pose();
         Matrix3f var10 = var0.last().normal();
         corner(var8, var9, var10, 0.0F + var7, 7.3F - var6, 0.0F, 1.0F, var2);
         corner(var8, var9, var10, 0.0F - var7, 7.3F - var6, 1.0F, 1.0F, var2);
         corner(var8, var9, var10, 0.0F - var7, 7.3F + var6, 1.0F, 0.0F, var2);
         corner(var8, var9, var10, 0.0F + var7, 7.3F + var6, 0.0F, 0.0F, var2);
      }
   }

   static ResourceLocation picture(OrgTags.Tag var0) {
      ResourceLocation var1 = OrgFlags.picture(var0.flag());
      ResourceLocation var2 = var1 == null && "custom".equals(var0.flag()) ? OrgFlags.texture(var0.flagData()) : null;
      return var1 != null ? var1 : (var2 != null ? var2 : drawn(OrgFlags.of(var0.flag())));
   }

   private static void corner(VertexConsumer var0, Matrix4f var1, Matrix3f var2, float var3, float var4, float var5, float var6, int var7) {
      var0.vertex(var1, var3 / 16.0F, var4 / 16.0F, -0.0740625F)
         .color(255, 255, 255, 255)
         .uv(var5, var6)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var7)
         .normal(var2, 0.0F, 0.0F, -1.0F)
         .endVertex();
   }

   private static ResourceLocation drawn(OrgFlags.FlagDef var0) {
      return DRAWN.computeIfAbsent(var0.id(), var1 -> {
         byte var2 = 24;
         byte var3 = 16;
         NativeImage var4 = new NativeImage(var2, var3, false);
         String[] var5 = PixelIcons.of(var0.icon());

         for (int var6 = 0; var6 < var3; var6++) {
            for (int var7 = 0; var7 < var2; var7++) {
               boolean var8 = switch (var0.pattern()) {
                  case 1 -> var6 >= var3 / 2;
                  case 2 -> var7 >= var2 / 2;
                  case 3 -> var7 >= Math.round(var2 * (1.0 - (var6 + 1.0) / var3));
                  case 4 -> var6 >= var3 / 3 && var6 < 2 * var3 / 3;
                  case 5 -> var7 >= 2 && var7 < var2 - 2 && var6 >= 2 && var6 < var3 - 2;
                  case 6 -> var7 >= 7 && var7 < 10 || var6 >= 7 && var6 < 10;
                  default -> false;
               };
               int var9 = var8 ? var0.c2() : var0.c1();
               int var10 = var7 - 5;
               int var11 = var6 - 1;
               if (var10 >= 0 && var10 < 14 && var11 >= 0 && var11 < 14) {
                  String var12 = var5[var11 * 16 / 14];
                  int var13 = var10 * 16 / 14;
                  if (var13 < var12.length() && var12.charAt(var13) == '#') {
                     var9 = var0.iconColor();
                  }
               }

               var4.setPixelRGBA(var7, var6, var9 & -16711936 | var9 >>> 16 & 0xFF | (var9 & 0xFF) << 16);
            }
         }

         ResourceLocation var14 = new ResourceLocation("flpv", "tablet_flag/" + var1);
         DynamicTexture var15 = new DynamicTexture(var4);
         var15.setFilter(false, false);
         Minecraft.getInstance().getTextureManager().register(var14, var15);
         return var14;
      });
   }
}
