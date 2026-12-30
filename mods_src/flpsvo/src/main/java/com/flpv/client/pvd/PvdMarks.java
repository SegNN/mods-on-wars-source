package com.flpv.client.pvd;

import com.flpv.FLPV;
import com.flpv.client.dialogue.FLPVNpcDialogueClient;
import com.flpv.client.exam.ExamClient;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.hud.FLPVTab;
import com.flpv.client.hud.HudState;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.render.FLPVLateRenderAccess;
import com.flpv.client.render.GroundLevel;
import com.flpv.client.ui.FLPVWorldProjection;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class PvdMarks {
   private static final int EDGE = -267120630;
   private static final int SEG = 64;
   private static final double RING_FAR = 64.0;
   private static final String[] CUBE = new String[]{
      ".....T.....",
      "...TTTTT...",
      ".TTTTTTTTT.",
      "LLTTTTTTTRR",
      "LLLLTTTRRRR",
      "LLLLLTRRRRR",
      "LLLLLLRRRRR",
      "LLLLLLRRRRR",
      "LLLLLLRRRRR",
      ".LLLLLRRRR.",
      "...LLLRR...",
      ".....L....."
   };
   private static final Map<String, PvdMarks.Mark> MARKS = new LinkedHashMap<>();
   private static long lastNanos;

   private PvdMarks() {
   }

   public static void set(String var0, Vec3 var1, double var2, int var4, String var5, String var6) {
      ClientLevel var7 = Minecraft.getInstance().level;
      if (var7 != null && var1 != null) {
         PvdMarks.Mark var8 = MARKS.get(var0);
         if (var8 == null || var8.at.distanceToSqr(var1) > 1.0) {
            var8 = new PvdMarks.Mark();
            var8.since = System.currentTimeMillis();
            MARKS.put(var0, var8);
         }

         var8.at = var1;
         var8.radius = Math.max(0.0, var2);
         var8.colour = 0xFF000000 | var4;
         var8.title = var5 == null ? "" : var5;
         var8.line = var6 == null ? "" : var6;
         var8.dim = var7.dimension().location().toString();
      } else {
         clear(var0);
      }
   }

   public static void clear(String var0) {
      MARKS.remove(var0);
   }

   public static void clearAll() {
      MARKS.clear();
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      clearAll();
   }

   private static List<PvdMarks.Mark> here(Minecraft var0) {
      if (!MARKS.isEmpty() && var0.level != null && var0.player != null) {
         String var1 = var0.level.dimension().location().toString();
         ArrayList var2 = new ArrayList(MARKS.size());

         for (PvdMarks.Mark var4 : MARKS.values()) {
            if (var4.dim.equals(var1)) {
               var2.add(var4);
            }
         }

         return var2;
      } else {
         return List.of();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      List var2 = here(var1);
      if (!var2.isEmpty()
         && !var1.options.hideGui
         && !FLPVTab.open()
         && (var1.screen == null || var1.screen instanceof ChatScreen)
         && !FLPVKpzClient.jailed()
         && !ExamClient.active()
         && !FLPVNpcDialogueClient.isActive()) {
         GuiGraphics var3 = var0.getGuiGraphics();
         long var4 = System.nanoTime();
         float var6 = Mth.clamp((float)(var4 - lastNanos) / 1.0E9F, 0.0F, 0.1F);
         lastNanos = var4;
         HudState.clean();
         BattleHud.push(var3);

         try {
            ArrayList var7 = new ArrayList(2);

            for (PvdMarks.Mark var9 : (List<PvdMarks.Mark>)var2) {
               draw(var3, var1, var9, var0.getPartialTick(), var6, var7);
            }
         } catch (Throwable var13) {
            FLPV.LOGGER.error("Marks of the supply failed", var13);
            clearAll();
         } finally {
            RenderSystem.enableDepthTest();
            BattleHud.pop(var3);
         }
      }
   }

   private static void draw(GuiGraphics var0, Minecraft var1, PvdMarks.Mark var2, float var3, float var4, List<float[]> var5) {
      long var6 = System.currentTimeMillis();
      Vec3 var8 = var1.player.getPosition(var3);
      double var9 = Math.hypot(var2.at.x - var8.x, var2.at.z - var8.z);
      double var11 = Math.sqrt(var9 * var9 + (var2.at.y - var8.y) * (var2.at.y - var8.y));
      if (var2.radius > 0.0 ? !(var9 < var2.radius * 0.8) || !(Math.abs(var2.at.y - var8.y) < 8.0) : !(var11 < 2.2)) {
         int var13 = BattleHud.width();
         int var14 = BattleHud.height();
         Vec3 var15 = FLPVWorldProjection.project(var2.at.add(0.0, var2.radius > 0.0 ? 3.0 : 1.5, 0.0), var13, var14);
         float var16 = Mth.clamp((float)(var6 - var2.since) / 450.0F, 0.0F, 1.0F);
         float var17 = (1.0F - var16) * (1.0F - var16) * 26.0F;
         String var18 = Math.round(var11) + " м";
         if (var15 != null && var15.x > 14.0 && var15.x < var13 - 14 && var15.y > 40.0 && var15.y < var14 - 40) {
            double var31 = Math.hypot(var15.x - var13 / 2.0, var15.y - var14 / 2.0);
            var2.quiet = var2.quiet + ((var31 < 26.0 ? 0.35F : 1.0F) - var2.quiet) * (1.0F - (float)Math.exp(-var4 * 9.0F));
            float var34 = var16 * var2.quiet;
            float var35 = (float)var15.x;
            float var36 = (float)var15.y - var17 + Mth.sin((float)var6 / 420.0F) * 1.2F;
            cube(var0, Math.round(var35) - 5, Math.round(var36) - 12, var2.colour, var34);
            BattleHud.small(var0, var18, var35 - BattleHud.smallWidth(var18) / 2.0F, var36 - 22.0F, BattleHud.fade(var2.colour, var34), true);
            if (!var2.line.isEmpty()) {
               BattleHud.small(var0, var2.line, var35 - BattleHud.smallWidth(var2.line) / 2.0F, var36 - 31.0F, BattleHud.fade(-3094857, var34), true);
            }

            BattleHud.centered(var0, var2.title, var35, var36 - (var2.line.isEmpty() ? 34.0F : 43.0F), BattleHud.fade(-1, var34), true);
         } else {
            float var19;
            float var20;
            if (var15 != null) {
               var19 = (float)var15.x - var13 / 2.0F;
               var20 = (float)var15.y - var14 / 2.0F;
            } else {
               double var21 = Math.toRadians(
                  Mth.wrapDegrees(
                     Math.toDegrees(Math.atan2(var2.at.z - var8.z, var2.at.x - var8.x)) - 90.0 - var1.player.getViewYRot(var3)
                  )
               );
               var19 = (float)Math.sin(var21);
               var20 = (float)Math.abs(Math.cos(var21)) * 0.35F;
            }

            float var33 = Math.max(0.001F, Mth.sqrt(var19 * var19 + var20 * var20));
            var19 /= var33;
            var20 /= var33;
            float var22 = var13 / 2.0F - 30.0F;
            float var23 = var14 / 2.0F - 62.0F;
            float var24 = Math.min(
               Math.abs(var19) < 1.0E-4F ? 1000000.0F : var22 / Math.abs(var19), Math.abs(var20) < 1.0E-4F ? 1000000.0F : var23 / Math.abs(var20)
            );
            float var25 = var13 / 2.0F + var19 * var24;
            float var26 = var14 / 2.0F + var20 * var24;

            for (float[] var28 : var5) {
               if (Math.abs(var28[0] - var25) < 60.0F && Math.abs(var28[1] - var26) < 34.0F) {
                  var26 = var28[1] + (var26 > var14 / 2.0F ? -36.0F : 36.0F);
               }
            }

            var5.add(new float[]{var25, var26});
            cube(var0, Math.round(var25) - 5, Math.round(var26) - 6, var2.colour, var16);
            arrow(var0, var25 + var19 * 14.0F, var26 + var20 * 14.0F, var19, var20, var2.colour, var16);
            float var37 = BattleHud.smallWidth(var2.title);
            float var38 = BattleHud.smallWidth(var18);
            float var29 = var20 > 0.6F ? -26.0F : 10.0F;
            BattleHud.small(var0, var2.title, Mth.clamp(var25 - var37 / 2.0F, 6.0F, var13 - 6.0F - var37), var26 + var29, BattleHud.fade(-1, var16), true);
            BattleHud.small(
               var0, var18, Mth.clamp(var25 - var38 / 2.0F, 6.0F, var13 - 6.0F - var38), var26 + var29 + 8.0F, BattleHud.fade(var2.colour, var16), true
            );
         }
      }
   }

   private static int shade(int var0, float var1) {
      return var0 & 0xFF000000
         | Math.min(255, Math.round((var0 >> 16 & 0xFF) * var1)) << 16
         | Math.min(255, Math.round((var0 >> 8 & 0xFF) * var1)) << 8
         | Math.min(255, Math.round((var0 & 0xFF) * var1));
   }

   static void cube(GuiGraphics var0, int var1, int var2, int var3, float var4) {
      int var5 = BattleHud.fade(-267120630, var4);

      for (int var6 = 0; var6 < CUBE.length; var6++) {
         String var7 = CUBE[var6];
         int var8 = 0;
         int var9 = var7.length();

         while (var7.charAt(var8) == '.') {
            var8++;
         }

         while (var7.charAt(var9 - 1) == '.') {
            var9--;
         }

         var0.fill(var1 + var8 - 1, var2 + var6 - 1, var1 + var9 + 1, var2 + var6 + 2, var5);
      }

      int var14 = BattleHud.fade(shade(var3, 1.25F), var4);
      int var15 = BattleHud.fade(var3, var4);
      int var16 = BattleHud.fade(shade(var3, 0.62F), var4);

      for (int var17 = 0; var17 < CUBE.length; var17++) {
         String var10 = CUBE[var17];
         int var11 = 0;

         while (var11 < var10.length()) {
            char var12 = var10.charAt(var11);
            int var13 = var11 + 1;

            while (var13 < var10.length() && var10.charAt(var13) == var12) {
               var13++;
            }

            if (var12 != '.') {
               var0.fill(var1 + var11, var2 + var17, var1 + var13, var2 + var17 + 1, var12 == 'T' ? var14 : (var12 == 'L' ? var15 : var16));
            }

            var11 = var13;
         }
      }
   }

   private static void arrow(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5, float var6) {
      var0.flush();
      Matrix4f var7 = var0.pose().last().pose();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableCull();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var8 = Tesselator.getInstance().getBuilder();
      var8.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
      head(var8, var7, var1, var2, var3, var4, 6.0F, 5.2F, BattleHud.fade(-267120630, var6));
      head(var8, var7, var1, var2, var3, var4, 4.2F, 3.4F, BattleHud.fade(var5, var6));
      BufferUploader.drawWithShader(var8.end());
      RenderSystem.enableCull();
   }

   private static void head(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      var0.vertex(var1, var2 + var4 * var6, var3 + var5 * var6, 0.0F).color(var8).endVertex();
      var0.vertex(var1, var2 - var4 * var6 * 0.45F - var5 * var7, var3 - var5 * var6 * 0.45F + var4 * var7, 0.0F).color(var8).endVertex();
      var0.vertex(var1, var2 - var4 * var6 * 0.45F + var5 * var7, var3 - var5 * var6 * 0.45F - var4 * var7, 0.0F).color(var8).endVertex();
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRenderLevel(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL && !MARKS.isEmpty()) {
         Minecraft var1 = Minecraft.getInstance();
         Vec3 var2 = var0.getCamera().getPosition();
         BufferSource var3 = null;
         long var4 = System.currentTimeMillis();

         for (PvdMarks.Mark var7 : here(var1)) {
            double var8 = Math.hypot(var2.x - var7.at.x, var2.z - var7.at.z) - var7.radius;
            if (!(var7.radius <= 0.0) && !(var8 > 64.0)) {
               if (var7.ground == null || var4 - var7.groundAt > 1000L) {
                  sample(var1, var7, var4);
               }

               if (var3 == null) {
                  var3 = var1.renderBuffers().bufferSource();
               }

               float var10 = (float)Mth.clamp((64.0 - var8) / 16.0, 0.0, 1.0);
               float var11 = 0.5F + 0.5F * Mth.sin((float)var4 / 400.0F);
               PoseStack var12 = FLPVLateRenderAccess.viewPose(var0);
               var12.pushPose();
               var12.translate(var7.at.x - var2.x, -var2.y, var7.at.z - var2.z);
               ring(
                  var3.getBuffer(RenderType.debugQuads()),
                  var12.last().pose(),
                  var7,
                  Math.round((190.0F + 60.0F * var11) * var10),
                  Math.round((60.0F + 40.0F * var11) * var10)
               );
               var12.popPose();
            }
         }

         if (var3 != null) {
            Object var16 = FLPVLateRenderAccess.begin(var0);

            try {
               var3.endBatch(RenderType.debugQuads());
            } finally {
               FLPVLateRenderAccess.end(var16);
            }
         }
      }
   }

   private static void ring(VertexConsumer var0, Matrix4f var1, PvdMarks.Mark var2, int var3, int var4) {
      float var5 = (float)var2.radius;
      float var6 = var5 - 0.3F;
      int var7 = var2.colour >> 16 & 0xFF;
      int var8 = var2.colour >> 8 & 0xFF;
      int var9 = var2.colour & 0xFF;

      for (int var10 = 0; var10 < 64; var10++) {
         float var11 = (float)(var10 * Math.PI * 2.0 / 64.0);
         float var12 = (float)((var10 + 1) * Math.PI * 2.0 / 64.0);
         float var13 = var2.ground[var10] + 0.05F;
         float var14 = var2.ground[(var10 + 1) % 64] + 0.05F;
         float var15 = Mth.sin(var11);
         float var16 = -Mth.cos(var11);
         float var17 = Mth.sin(var12);
         float var18 = -Mth.cos(var12);
         var0.vertex(var1, var15 * var6, var13, var16 * var6).color(var7, var8, var9, var3).endVertex();
         var0.vertex(var1, var15 * var5, var13, var16 * var5).color(var7, var8, var9, var3).endVertex();
         var0.vertex(var1, var17 * var5, var14, var18 * var5).color(var7, var8, var9, var3).endVertex();
         var0.vertex(var1, var17 * var6, var14, var18 * var6).color(var7, var8, var9, var3).endVertex();
         var0.vertex(var1, var15 * var5, var13, var16 * var5).color(var7, var8, var9, var4).endVertex();
         var0.vertex(var1, var15 * var5, var13 + 0.8F, var16 * var5).color(var7, var8, var9, 0).endVertex();
         var0.vertex(var1, var17 * var5, var14 + 0.8F, var18 * var5).color(var7, var8, var9, 0).endVertex();
         var0.vertex(var1, var17 * var5, var14, var18 * var5).color(var7, var8, var9, var4).endVertex();
      }
   }

   private static void sample(Minecraft var0, PvdMarks.Mark var1, long var2) {
      float[] var4 = new float[64];
      MutableBlockPos var5 = new MutableBlockPos();
      int var6 = Mth.floor(var1.at.y);

      for (int var7 = 0; var7 < 64; var7++) {
         double var8 = var7 * Math.PI * 2.0 / 64.0;
         double var10 = var1.at.x + Math.sin(var8) * var1.radius;
         double var12 = var1.at.z - Math.cos(var8) * var1.radius;
         var4[var7] = GroundLevel.at(var0.level, var5, var10, var12, var6, (float)var1.at.y);
      }

      var1.ground = var4;
      var1.groundAt = var2;
   }

   public static float groundAt(Minecraft var0, MutableBlockPos var1, int var2, int var3, int var4, float var5) {
      for (int var6 = var4 + 3; var6 >= var4 - 4; var6--) {
         var1.set(var2, var6, var3);
         if (!var0.level.hasChunkAt(var1)) {
            return var5;
         }

         BlockState var7 = var0.level.getBlockState(var1);
         if (!var7.isAir()) {
            if (var7.getBlock() instanceof SnowLayerBlock) {
               return var6 + ((Integer)var7.getValue(SnowLayerBlock.LAYERS)).intValue() / 8.0F;
            }

            VoxelShape var8 = var7.getCollisionShape(var0.level, var1);
            if (!var8.isEmpty()) {
               return (float)(var6 + var8.max(Axis.Y));
            }
         }
      }

      return var5;
   }

   private static final class Mark {
      Vec3 at;
      double radius;
      int colour;
      String title;
      String line;
      String dim;
      long since;
      long groundAt;
      float[] ground;
      float quiet = 1.0F;
   }
}
