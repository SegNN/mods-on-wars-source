package com.flpv.client.render;

import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.hud.FLPVTab;
import com.flpv.client.hud.HudState;
import com.flpv.client.pvd.PvdMarks;
import com.flpv.client.pvd.YardClient;
import com.flpv.client.ui.FLPVWorldProjection;
import com.flpv.pvd.PvdCargo;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class CrateYardRender {
   private static final double SEEN = 96.0;
   private static final double PLATE_SEEN = 18.0;
   private static final int PER_MODEL = 4;
   private static final int MOST = 30;
   private static final int WIDE = 3;
   private static final int DEEP = 2;
   private static final float STEP_X = 1.03F;
   private static final float STEP_Z = 1.37F;
   private static final float STEP_Y = 0.55F;
   private static final CargoMesh GREEN = one("crate_a");
   private static final CargoMesh WOODEN = one("crate_b");
   private static final PvdCargo[] KINDS = new PvdCargo[]{PvdCargo.AMMO, PvdCargo.SUPPLY};
   private static final Vec3[] SPOT = new Vec3[2];
   private static final float[] TURN = new float[2];
   private static final boolean[] OPEN = new boolean[2];
   private static Vec3 spotsOf;
   private static long spotsAt;
   private static long lookedAt;

   private CrateYardRender() {
   }

   private static CargoMesh one(String var0) {
      return new CargoMesh(new CargoMesh.Part(new ResourceLocation("flpv", "block/cargo/" + var0), 0.0F, 0.0F));
   }

   static void crate(PvdCargo var0, PoseStack var1, MultiBufferSource var2, int var3) {
      (var0 == PvdCargo.AMMO ? GREEN : WOODEN).draw(var1, var2.getBuffer(Sheets.cutoutBlockSheet()), var3, FLPVShaderPack.shadows());
   }

   private static YardClient.Yard near(Minecraft var0, Vec3 var1, double var2) {
      YardClient.Yard var4 = YardClient.yard();
      if (var4 != null
         && var0.level != null
         && var0.player != null
         && !(var1.distanceToSqr(var4.at()) > var2 * var2)
         && var4.dim().equals(var0.level.dimension().location().toString())) {
         long var5 = System.currentTimeMillis();
         if (!var4.at().equals(spotsOf) || var5 - spotsAt > 5000L) {
            spotsOf = var4.at();
            spotsAt = var5;
            findSpots(var0, var4.at());
         }

         return var4;
      } else {
         return null;
      }
   }

   @SubscribeEvent
   public static void onWorld(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_ENTITIES && YardClient.yard() != null) {
         Minecraft var1 = Minecraft.getInstance();
         Vec3 var2 = var0.getCamera().getPosition();
         YardClient.Yard var3 = near(var1, var2, 96.0);
         if (var3 != null) {
            BufferSource var4 = var1.renderBuffers().bufferSource();
            PoseStack var5 = var0.getPoseStack();
            boolean var6 = false;

            for (int var7 = 0; var7 < KINDS.length; var7++) {
               int var8 = Math.min(30, (var3.stock(KINDS[var7]) + 4 - 1) / 4);
               Vec3 var9 = SPOT[var7];
               if (var8 != 0
                  && var9 != null
                  && var0.getFrustum()
                     .isVisible(
                        new AABB(var9.x - 2.0, var9.y, var9.z - 2.0, var9.x + 2.0, var9.y + 3.0, var9.z + 2.0)
                     )) {
                  VertexConsumer var10 = var4.getBuffer(Sheets.cutoutBlockSheet());
                  int var11 = LevelRenderer.getLightColor(var1.level, BlockPos.containing(var9.x, var9.y + 0.9, var9.z));
                  var5.pushPose();
                  var5.translate(var9.x - var2.x, var9.y - var2.y, var9.z - var2.z);
                  var5.mulPose(Axis.YP.rotationDegrees(TURN[var7]));

                  for (int var12 = 0; var12 < var8; var12++) {
                     var5.pushPose();
                     var5.translate((var12 % 3 - 1.0F) * 1.03F, var12 / 6 * 0.55F, (var12 / 3 % 2 - 0.5F) * 1.37F);
                     var5.mulPose(Axis.YP.rotationDegrees((var12 * 37 % 7 - 3) * 0.7F + ((var12 * 13 & 1) == 0 ? 180.0F : 0.0F)));
                     (var7 == 0 ? GREEN : WOODEN).draw(var5, var10, var11, false);
                     var5.popPose();
                  }

                  var5.popPose();
                  var6 = true;
               }
            }

            if (var6) {
               var4.endBatch(Sheets.cutoutBlockSheet());
            }
         }
      }
   }

   private static void findSpots(Minecraft var0, Vec3 var1) {
      MutableBlockPos var2 = new MutableBlockPos();
      int var3 = 0;
      int var4 = -9;

      for (int var5 = 0; var5 < 8 && var3 < 2; var5++) {
         if (var3 != 1 || Math.min(Math.abs(var5 - var4), 8 - Math.abs(var5 - var4)) >= 2) {
            double var6 = var5 * Math.PI / 4.0;
            double var8 = var1.x + Math.sin(var6) * 4.2;
            double var10 = var1.z + Math.cos(var6) * 4.2;
            float var12 = Float.MAX_VALUE;
            float var13 = -Float.MAX_VALUE;
            boolean var14 = true;

            for (int var15 = 0; var15 < 9 && var14; var15++) {
               double var16 = var8 + (var15 % 3 - 1) * 1.6;
               double var18 = var10 + (var15 / 3 - 1) * 1.6;
               float var20 = PvdMarks.groundAt(var0, var2, Mth.floor(var16), Mth.floor(var18), Mth.floor(var1.y), Float.NaN);
               var12 = Math.min(var12, var20);
               var13 = Math.max(var13, var20);
               var14 = var20 == var20
                  && var13 - var12 < 0.7F
                  && Math.abs(var20 - var1.y) < 1.6
                  && var0.level.noCollision(new AABB(var16 - 0.4, var20 + 0.1, var18 - 0.4, var16 + 0.4, var20 + 2.6, var18 + 0.4));
            }

            if (var14) {
               if (var3 == 0) {
                  var4 = var5;
               }

               put(var3++, new Vec3(var8, var13, var10), (float)Math.toDegrees(var6));
            }
         }
      }

      while (var3 < 2) {
         double var21 = (var4 == -9 ? var3 * 4 : var4 + 4) * Math.PI / 4.0;
         double var7 = var1.x + Math.sin(var21) * 4.2;
         double var9 = var1.z + Math.cos(var21) * 4.2;
         put(
            var3,
            new Vec3(var7, PvdMarks.groundAt(var0, var2, Mth.floor(var7), Mth.floor(var9), Mth.floor(var1.y), (float)var1.y), var9),
            (float)Math.toDegrees(var21)
         );
         var3++;
      }
   }

   private static void put(int var0, Vec3 var1, float var2) {
      SPOT[var0] = var1;
      TURN[var0] = var2;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onRenderGui(Post var0) {
      if (YardClient.yard() != null) {
         Minecraft var1 = Minecraft.getInstance();
         if (!var1.options.hideGui && var1.screen == null && !FLPVTab.open()) {
            Vec3 var2 = var1.gameRenderer.getMainCamera().getPosition();
            YardClient.Yard var3 = near(var1, var2, 24.0);
            if (var3 != null) {
               long var4 = System.currentTimeMillis();
               boolean var6 = var4 - lookedAt > 150L;
               if (var6) {
                  lookedAt = var4;
               }

               GuiGraphics var7 = var0.getGuiGraphics();
               HudState.clean();
               BattleHud.push(var7);

               try {
                  int var8 = BattleHud.width();
                  int var9 = BattleHud.height();

                  for (int var10 = 0; var10 < KINDS.length; var10++) {
                     if (SPOT[var10] != null) {
                        int var11 = var3.stock(KINDS[var10]);
                        int var12 = (Math.min(30, (var11 + 4 - 1) / 4) + 6 - 1) / 6;
                        Vec3 var13 = SPOT[var10].add(0.0, var12 * 0.55F + 0.75, 0.0);
                        double var14 = var2.distanceTo(var13);
                        if (!(var14 > 18.0)) {
                           if (var6) {
                              OPEN[var10] = var1.level.clip(new ClipContext(var2, var13, Block.VISUAL, Fluid.NONE, var1.player)).getType()
                                 == Type.MISS;
                           }

                           Vec3 var16 = OPEN[var10] ? FLPVWorldProjection.project(var13, var8, var9) : null;
                           if (var16 != null) {
                              String var17 = KINDS[var10].title;
                              String var18 = var11 + " / " + var3.capacity();
                              float var19 = (float)Mth.clamp((18.0 - var14) / 3.0, 0.0, 1.0);
                              int var20 = Math.max(BattleHud.width(var17), 56) + 14;
                              int var21 = Math.round((float)var16.x) - var20 / 2;
                              int var22 = Math.round((float)var16.y) - 30;
                              BattleHud.plate(
                                 var7, var21, var22, var20, 30, BattleHud.fade(KINDS[var10].colour, var19), BattleHud.fade(620756991, var19), var19
                              );
                              BattleHud.centered(var7, var17, var21 + var20 / 2.0F, var22 + 6, BattleHud.fade(-1, var19), true);
                              BattleHud.small(
                                 var7, var18, var21 + (var20 - BattleHud.smallWidth(var18)) / 2.0F, var22 + 16, BattleHud.fade(-3094857, var19), true
                              );
                              var7.fill(var21 + 7, var22 + 25, var21 + var20 - 7, var22 + 27, BattleHud.fade(956301311, var19));
                              var7.fill(
                                 var21 + 7,
                                 var22 + 25,
                                 var21 + 7 + Math.round((var20 - 14) * Math.min(1.0F, (float)var11 / var3.capacity())),
                                 var22 + 27,
                                 BattleHud.fade(KINDS[var10].colour, var19)
                              );
                           }
                        }
                     }
                  }
               } finally {
                  RenderSystem.enableDepthTest();
                  BattleHud.pop(var7);
               }
            }
         }
      }
   }
}
