package com.flpv.client.gunskin;

import com.flpv.client.gui.reforger.ReforgerInventoryMenu;
import com.flpv.client.ui.FLPVFont;
import com.flpv.gunskin.CaseSkins;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.tacz.guns.api.item.IGun;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;

public final class InspectOverlay {
   private static final int SAND = -2307672;
   private static final int TEXT = -1055018;
   private static final int MUTED = -6385282;
   private static final int PANEL = -233565938;
   private static final int EDGE = -11911373;
   private GunSkinPreview view;
   private String title = "";
   private String sub = "";
   private long openedAt;
   private double lastX;
   private double lastY;
   private int held = -1;
   private int bx0;
   private int by0;
   private int bx1;
   private int by1;

   public static boolean inspectable(ItemStack var0) {
      return var0 != null && !var0.isEmpty() ? var0.getItem() instanceof IGun || ReforgerInventoryMenu.isKnife(var0) : false;
   }

   public boolean open() {
      return this.view != null;
   }

   public void show(ItemStack var1) {
      this.close();
      if (inspectable(var1)) {
         String var2 = String.valueOf(ForgeRegistries.ITEMS.getKey(var1.getItem()));
         if (var1.getItem() instanceof IGun var3) {
            var2 = String.valueOf(var3.getGunId(var1));
         }

         this.view = GunSkinPreview.openItem(var1.copyWithCount(1), var2, 1200, 1.75F);
         this.title = var1.getHoverName().getString();
         String var5 = var1.getTag() == null ? "" : var1.getTag().getString("FlpvSkin");
         CaseSkins.Entry var6 = var5.startsWith("gc_") ? CaseSkins.byKey(var5.substring("gc_".length())) : null;
         this.sub = var6 != null ? "СКИН «" + var6.name() + "»" : (ReforgerInventoryMenu.isKnife(var1) ? "НОЖ" : (var5.isEmpty() ? "БЕЗ СКИНА" : "СВОЙ СКИН"));
         this.openedAt = System.currentTimeMillis();
         this.held = -1;
      }
   }

   public void close() {
      if (this.view != null && GunSkinPreview.current() == this.view) {
         GunSkinPreview.close();
      }

      this.view = null;
      this.held = -1;
   }

   public void render(GuiGraphics var1, int var2, int var3) {
      GunSkinPreview var4 = this.view;
      if (var4 != null) {
         if (GunSkinPreview.current() != var4) {
            this.view = null;
         } else {
            var4.touch();
            float var5 = Math.min(1.0F, (float)(System.currentTimeMillis() - this.openedAt) / 260.0F);
            float var6 = 1.0F - (1.0F - var5) * (1.0F - var5) * (1.0F - var5);
            var1.pose().pushPose();
            var1.pose().translate(0.0F, 0.0F, 400.0F);
            var1.fill(0, 0, var2, var3, Math.round(208.0F * var6) << 24);
            int var7 = Math.min(var2 - 20, Math.round(var3 * 1.55F));
            int var8 = Math.min(var3 - 20, Math.round(var7 / 1.55F));
            int var9 = (var2 - var7) / 2;
            int var10 = (var3 - var8) / 2 + Math.round((1.0F - var6) * 12.0F);
            this.bx0 = var9;
            this.by0 = var10;
            this.bx1 = var9 + var7;
            this.by1 = var10 + var8;
            var1.fill(var9, var10, var9 + var7, var10 + var8, -233565938);
            var1.fill(var9, var10, var9 + var7, var10 + 2, -2307672);
            var1.fill(var9, var10 + var8 - 1, var9 + var7, var10 + var8, -11911373);
            var1.fill(var9, var10, var9 + 1, var10 + var8, -11911373);
            var1.fill(var9 + var7 - 1, var10, var9 + var7, var10 + var8, -11911373);
            float var11 = Math.max(6, Math.round(var8 / 34.0F));
            FLPVFont var12 = FLPVFont.get(var11);
            FLPVFont var13 = FLPVFont.get(var11 * 1.7F);
            var12.draw(var1.pose(), "ОСМОТР", var9 + 10, var10 + 8, -2307672);
            var13.draw(var1.pose(), this.title.toUpperCase(Locale.ROOT), var9 + 10, var10 + 10 + var11 * 1.3F, -1055018);
            var12.draw(var1.pose(), this.sub, var9 + 10, var10 + 14 + var11 * 3.2F, -6385282);
            var12.draw(
               var1.pose(), "ЛКМ — ВРАЩАТЬ · КОЛЕСО — ПРИБЛИЗИТЬ · ПКМ — СДВИНУТЬ · ESC — ЗАКРЫТЬ", var9 + 10, var10 + var8 - var11 - 6.0F, -6385282
            );
            int var14 = var10 + Math.round(var11 * 5.0F);
            int var15 = var10 + var8 - Math.round(var11 * 2.2F);
            float var16 = var7 - 20;
            float var17 = var15 - var14;
            float var18 = Math.min(var16, var17 * var4.w / var4.h);
            float var19 = var18 * var4.h / var4.w;
            float var20 = var9 + 10 + (var16 - var18) / 2.0F;
            float var21 = var14 + (var17 - var19) / 2.0F;
            int var22 = var4.viewTexture();
            if (var22 == 0) {
               var12.draw(var1.pose(), "ГОТОВИМ МОДЕЛЬ…", var9 + var7 / 2.0F - var11 * 4.0F, (var14 + var15) / 2.0F, -6385282);
            } else {
               if (this.held < 0 && !var4.fitting) {
                  var4.rotate(Minecraft.getInstance().getDeltaFrameTime() * 0.6F, 0.0F);
               }

               blitId(var1, var22, var20, var21, var20 + var18, var21 + var19, var6);
            }

            var1.pose().popPose();
         }
      }
   }

   private static void blitId(GuiGraphics var0, int var1, float var2, float var3, float var4, float var5, float var6) {
      RenderSystem.setShaderTexture(0, var1);
      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var6);
      Matrix4f var7 = var0.pose().last().pose();
      BufferBuilder var8 = Tesselator.getInstance().getBuilder();
      var8.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      var8.vertex(var7, var2, var5, 0.0F).uv(0.0F, 0.0F).endVertex();
      var8.vertex(var7, var4, var5, 0.0F).uv(1.0F, 0.0F).endVertex();
      var8.vertex(var7, var4, var3, 0.0F).uv(1.0F, 1.0F).endVertex();
      var8.vertex(var7, var2, var3, 0.0F).uv(0.0F, 1.0F).endVertex();
      Tesselator.getInstance().end();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (this.view == null) {
         return false;
      } else if (!(var1 < this.bx0) && !(var1 > this.bx1) && !(var3 < this.by0) && !(var3 > this.by1)) {
         this.held = var5;
         this.lastX = var1;
         this.lastY = var3;
         return true;
      } else {
         this.close();
         return true;
      }
   }

   public boolean mouseReleased(int var1) {
      if (this.view == null) {
         return false;
      } else {
         this.held = -1;
         return true;
      }
   }

   public boolean mouseDragged(double var1, double var3) {
      GunSkinPreview var5 = this.view;
      if (var5 == null) {
         return false;
      } else {
         double var6 = var1 - this.lastX;
         double var8 = var3 - this.lastY;
         this.lastX = var1;
         this.lastY = var3;
         if (!var5.fitting && this.held >= 0) {
            double var10 = 2.0;
            if (this.held == 1 || this.held == 2) {
               var5.pan((float)(var6 * var10), (float)(var8 * var10));
            } else if (this.held == 0) {
               var5.rotate((float)(var6 * var10), (float)(var8 * var10));
            }

            return true;
         } else {
            return true;
         }
      }
   }

   public boolean mouseScrolled(double var1) {
      GunSkinPreview var3 = this.view;
      if (var3 == null) {
         return false;
      } else {
         var3.zoomBy(var1 > 0.0 ? 1.12F : 0.89285713F);
         return true;
      }
   }

   public boolean keyPressed(int var1) {
      if (this.view == null) {
         return false;
      } else {
         if (var1 == 256) {
            this.close();
         }

         return true;
      }
   }
}
