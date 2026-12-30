package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.dialogue.FLPVNpcDialogueClient;
import com.flpv.client.exam.ExamClient;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.ui.FLPVWorldProjection;
import com.flpv.entity.FLPVDummyEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class PathMark {
   private static final int GOLD = -998837;
   private static final int EDGE = -267120630;
   private static final int DEEP = -4684245;
   private static final double ZONE_NEAR = 12.0;
   private static final double NPC_SIGN = 38.0;
   private static volatile PathMark.Place place;
   private static long since;
   private static long lastNanos;
   private static double shownY = Double.NaN;
   private static float quiet = 1.0F;
   private static boolean npcNear;
   private static long npcAt;

   private PathMark() {
   }

   static void read(FriendlyByteBuf var0) {
      if (var0.isReadable() && var0.readBoolean()) {
         String var1 = var0.readUtf(40);
         double var2 = var0.readDouble();
         double var4 = var0.readDouble();
         double var6 = var0.readDouble();
         ClientLevel var8 = Minecraft.getInstance().level;
         PathMark.Place var9 = place;
         PathMark.Place var10 = new PathMark.Place(var1, var2, var4, var6, var8 == null ? "" : var8.dimension().location().toString());
         place = var10;
         if (var9 == null || Math.abs(var9.x() - var2) + Math.abs(var9.z() - var6) > 1.0) {
            since = System.currentTimeMillis();
            shownY = Double.NaN;
            npcAt = 0L;
         }
      } else {
         clear();
      }
   }

   static void clear() {
      place = null;
   }

   public static PathMark.Place place() {
      PathMark.Place var0 = place;
      ClientLevel var1 = Minecraft.getInstance().level;
      return var0 != null && var1 != null && var0.dim().equals(var1.dimension().location().toString()) ? var0 : null;
   }

   public static double near(PathMark.Place var0) {
      return var0.zone() ? 12.0 : 3.0;
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      PathMark.Place var1 = place();
      Minecraft var2 = Minecraft.getInstance();
      if (var1 != null
         && var2.player != null
         && !var2.options.hideGui
         && !FLPVRecruitPathHud.hidden()
         && FLPVRecruitPathHud.active()
         && !FLPVTab.open()
         && (var2.screen == null || var2.screen instanceof ChatScreen)
         && !FLPVKpzClient.jailed()
         && !FLPVKpzClient.selfCuffed()
         && !ExamClient.active()
         && !FLPVNpcDialogueClient.isActive()) {
         try {
            draw(var0.getGuiGraphics(), var2, var1, var0.getPartialTick());
         } catch (Throwable var4) {
            FLPV.LOGGER.error("Path mark failed", var4);
            place = null;
         }
      }
   }

   private static void draw(GuiGraphics var0, Minecraft var1, PathMark.Place var2, float var3) {
      long var4 = System.currentTimeMillis();
      long var6 = System.nanoTime();
      float var8 = Mth.clamp((float)(var6 - lastNanos) / 1.0E9F, 0.0F, 0.1F);
      lastNanos = var6;
      Vec3 var9 = var1.player.getPosition(var3);
      double var10 = Math.hypot(var2.x() - var9.x, var2.z() - var9.z);
      if (!var2.zone() || !(var10 < 12.0)) {
         double var12 = var2.y();
         if (var2.zone()) {
            int var14 = Mth.floor(var2.x());
            int var15 = Mth.floor(var2.z());
            var12 = var1.level.getChunkSource().hasChunk(var14 >> 4, var15 >> 4) ? var1.level.getHeight(Types.MOTION_BLOCKING, var14, var15) + 1.0 : var9.y;
         }

         shownY = Double.isNaN(shownY) ? var12 : shownY + (var12 - shownY) * (1.0 - Math.exp(-var8 * 6.0F));
         BattleHud.push(var0);

         try {
            RenderSystem.disableDepthTest();
            int var40 = BattleHud.width();
            int var41 = BattleHud.height();
            Vec3 var16 = FLPVWorldProjection.project(new Vec3(var2.x(), shownY + (var2.zone() ? 2.0 : 2.35), var2.z()), var40, var41);
            float var17 = Mth.clamp((float)(var4 - since) / 450.0F, 0.0F, 1.0F);
            float var18 = (1.0F - var17) * (1.0F - var17) * 26.0F;
            boolean var19 = var16 != null && var16.x > 14.0 && var16.x < var40 - 14 && var16.y > 26.0 && var16.y < var41 - 40;
            String var20 = Math.round(Math.sqrt(var10 * var10 + (var2.y() == var2.y() ? (var2.y() - var9.y) * (var2.y() - var9.y) : 0.0))) + " м";
            if (!var19) {
               float var42;
               float var44;
               if (var16 != null) {
                  var42 = (float)var16.x - var40 / 2.0F;
                  var44 = (float)var16.y - var41 / 2.0F;
               } else {
                  double var46 = Math.toRadians(
                     Mth.wrapDegrees(Math.toDegrees(Math.atan2(var2.z() - var9.z, var2.x() - var9.x)) - 90.0 - var1.player.getViewYRot(var3))
                  );
                  var42 = (float)Math.sin(var46);
                  var44 = (float)Math.abs(Math.cos(var46)) * 0.35F;
               }

               float var47 = Math.max(0.001F, Mth.sqrt(var42 * var42 + var44 * var44));
               var42 /= var47;
               var44 /= var47;
               float var24 = var40 / 2.0F - 30.0F;
               float var48 = var41 / 2.0F - 62.0F;
               float var49 = Math.min(
                  Math.abs(var42) < 1.0E-4F ? 1000000.0F : var24 / Math.abs(var42), Math.abs(var44) < 1.0E-4F ? 1000000.0F : var48 / Math.abs(var44)
               );
               float var50 = var40 / 2.0F + var42 * var49;
               float var51 = var41 / 2.0F + var44 * var49;
               float var29 = var17 * (0.75F + 0.25F * FLPVRecruitPathHud.pulse());
               pin(var0, Math.round(var50), Math.round(var51), var29);
               float var30 = 13.0F + 1.5F * FLPVRecruitPathHud.pulse();
               arrow(var0, var50 + var42 * var30, var51 - 3.0F + var44 * var30, var42, var44, var29);
               String var31 = BattleHud.sentence(var2.label());
               float var32 = BattleHud.smallWidth(var31);
               float var33 = BattleHud.smallWidth(var20);
               float var34 = Mth.clamp(var50 - var32 / 2.0F, 6.0F, var40 - 6.0F - var32);
               float var35 = Mth.clamp(var50 - var33 / 2.0F, 6.0F, var40 - 6.0F - var33);
               float var36 = var44 > 0.6F ? -28.0F : 11.0F;
               BattleHud.small(var0, var31, var34, var51 + var36, BattleHud.fade(-1, var29), true);
               BattleHud.small(var0, var20, var35, var51 + var36 + 8.0F, BattleHud.fade(-998837, var29), true);
               return;
            }

            boolean var21 = !var2.zone() && var10 < 38.0 && npcAtPlace(var1, var2, var4);
            boolean var22 = !var2.zone() && var10 < 24.0;
            if (var22) {
               corners(var0, var2, var21, var40, var41, var17 * Mth.clamp((24.0F - (float)var10) / 6.0F, 0.0F, 1.0F));
            }

            if (!var21) {
               double var23 = Math.hypot(var16.x - var40 / 2.0, var16.y - var41 / 2.0);
               quiet = quiet + ((var23 < 26.0 ? 0.35F : 1.0F) - quiet) * (1.0F - (float)Math.exp(-var8 * 9.0F));
               float var25 = var17 * quiet;
               float var26 = Mth.sin((float)var4 / 420.0F) * 1.2F;
               pin(var0, Math.round((float)var16.x), Math.round((float)var16.y - 6.0F - var18 + var26), var25);
               String var27 = BattleHud.sentence(var2.label());
               float var28 = (float)var16.y - 27.0F - var18 + var26;
               BattleHud.centered(var0, var27, (float)var16.x, var28 - 8.0F, BattleHud.fade(-1, var25), true);
               BattleHud.small(var0, var20, (float)var16.x - BattleHud.smallWidth(var20) / 2.0F, var28 + 2.0F, BattleHud.fade(-998837, var25), true);
               return;
            }
         } finally {
            RenderSystem.enableDepthTest();
            BattleHud.pop(var0);
         }
      }
   }

   private static boolean npcAtPlace(Minecraft var0, PathMark.Place var1, long var2) {
      if (var2 - npcAt > 500L) {
         npcAt = var2;
         npcNear = false;

         for (Entity var5 : var0.level.entitiesForRendering()) {
            if (var5 instanceof FLPVDummyEntity var6
               && FLPVRecruitPathHud.targets(var6.npcRole())
               && Math.abs(var5.getX() - var1.x()) + Math.abs(var5.getZ() - var1.z()) < 3.0) {
               npcNear = true;
               break;
            }
         }
      }

      return npcNear;
   }

   private static void corners(GuiGraphics var0, PathMark.Place var1, boolean var2, int var3, int var4, float var5) {
      double var6 = var2 ? 0.42 : 0.56;
      double var8 = var2 ? 1.95 : 2.05;
      double var10 = 1.0E9;
      double var12 = 1.0E9;
      double var14 = -1.0E9;
      double var16 = -1.0E9;

      for (int var18 = 0; var18 < 8; var18++) {
         Vec3 var19 = FLPVWorldProjection.project(
            new Vec3(var1.x() + ((var18 & 1) == 0 ? -var6 : var6), var1.y() + ((var18 & 2) == 0 ? 0.0 : var8), var1.z() + ((var18 & 4) == 0 ? -var6 : var6)),
            var3,
            var4
         );
         if (var19 == null) {
            return;
         }

         var10 = Math.min(var10, var19.x);
         var14 = Math.max(var14, var19.x);
         var12 = Math.min(var12, var19.y);
         var16 = Math.max(var16, var19.y);
      }

      int var29 = Math.round(1.0F + 1.5F * FLPVRecruitPathHud.pulse());
      int var30 = (int)Math.floor(var10) - var29;
      int var20 = (int)Math.floor(var12) - var29;
      int var21 = (int)Math.ceil(var14) + var29;
      int var22 = (int)Math.ceil(var16) + var29;
      if (var21 - var30 <= var3 && var22 - var20 <= var4 * 2) {
         int var23 = Mth.clamp((var21 - var30) / 4, 3, 12);
         int var24 = BattleHud.fade(-267120630, var5 * 0.7F);
         int var25 = BattleHud.fade(-998837, var5);

         for (int var26 = 0; var26 < 2; var26++) {
            int var27 = var26 == 0 ? 1 : 0;
            int var28 = var26 == 0 ? var24 : var25;
            var0.fill(var30 + var27, var20 + var27, var30 + var23 + var27, var20 + 1 + var27, var28);
            var0.fill(var30 + var27, var20 + var27, var30 + 1 + var27, var20 + var23 + var27, var28);
            var0.fill(var21 - var23 + var27, var20 + var27, var21 + var27, var20 + 1 + var27, var28);
            var0.fill(var21 - 1 + var27, var20 + var27, var21 + var27, var20 + var23 + var27, var28);
            var0.fill(var30 + var27, var22 - 1 + var27, var30 + var23 + var27, var22 + var27, var28);
            var0.fill(var30 + var27, var22 - var23 + var27, var30 + 1 + var27, var22 + var27, var28);
            var0.fill(var21 - var23 + var27, var22 - 1 + var27, var21 + var27, var22 + var27, var28);
            var0.fill(var21 - 1 + var27, var22 - var23 + var27, var21 + var27, var22 + var27, var28);
         }
      }
   }

   private static void pin(GuiGraphics var0, int var1, int var2, float var3) {
      int var4 = BattleHud.fade(-267120630, var3);
      int var5 = BattleHud.fade(-998837, var3);
      int var6 = BattleHud.fade(-4684245, var3);

      for (int var7 = -6; var7 <= 6; var7++) {
         int var8 = 6 - Math.abs(var7);
         var0.fill(var1 - var8, var2 - 3 + var7, var1 + var8 + 1, var2 - 2 + var7, var4);
      }

      for (int var9 = -4; var9 <= 4; var9++) {
         int var10 = 4 - Math.abs(var9);
         var0.fill(var1 - var10, var2 - 3 + var9, var1 + var10 + 1, var2 - 2 + var9, var9 > 1 ? var6 : var5);
      }

      var0.fill(var1 - 1, var2 - 4, var1 + 2, var2 - 1, var4);
      var0.fill(var1, var2 + 3, var1 + 1, var2 + 6, var5);
   }

   private static void arrow(GuiGraphics var0, float var1, float var2, float var3, float var4, float var5) {
      var0.flush();
      Matrix4f var6 = var0.pose().last().pose();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableCull();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var7 = Tesselator.getInstance().getBuilder();
      var7.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
      head(var7, var6, var1, var2, var3, var4, 6.0F, 5.2F, BattleHud.fade(-267120630, var5));
      head(var7, var6, var1, var2, var3, var4, 4.2F, 3.4F, BattleHud.fade(-998837, var5));
      BufferUploader.drawWithShader(var7.end());
      RenderSystem.enableCull();
   }

   private static void head(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      var0.vertex(var1, var2 + var4 * var6, var3 + var5 * var6, 0.0F).color(var8).endVertex();
      var0.vertex(var1, var2 - var4 * var6 * 0.45F - var5 * var7, var3 - var5 * var6 * 0.45F + var4 * var7, 0.0F).color(var8).endVertex();
      var0.vertex(var1, var2 - var4 * var6 * 0.45F + var5 * var7, var3 - var5 * var6 * 0.45F - var4 * var7, 0.0F).color(var8).endVertex();
   }

   public record Place(String label, double x, double y, double z, String dim) {
      public boolean zone() {
         return Double.isNaN(this.y);
      }
   }
}
