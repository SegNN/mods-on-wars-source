package com.flpv.client.render;

import com.flpv.client.FLPVClientData;
import com.flpv.client.pvd.PvdMesh;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class BuildStructureRenderer {
   public static final BuildStructureAnimatable PLANNING_TABLE = new BuildStructureAnimatable(
      "geo/structures/planning_table.geo.json", "textures/structures/planning_table.png"
   );
   private static final LitBuildStructureRenderer RENDERER = new LitBuildStructureRenderer(new BuildStructureModel());
   private static final BuildStructureAnimatable[] STRUCTURES = new BuildStructureAnimatable[FLPVStructures.values().length];

   private BuildStructureRenderer() {
   }

   public static void render(FLPVStructures var0, PoseStack var1, MultiBufferSource var2, int var3) {
      render(var0, var1, var2, var3, 1.0F);
   }

   public static void render(FLPVStructures var0, PoseStack var1, MultiBufferSource var2, int var3, float var4) {
      if (var0.hasGeoModel()) {
         if (var0.mesh() != null) {
            PvdMesh.of(var0.mesh())
               .draw(var1, var2, PvdMesh.paint(var0.mesh(), FLPVClientData.localTeam() == FLPVTeam.BLUE), var3, null, 1.0F, var4, null, false);
         } else {
            var1.pushPose();
            if (var0 != FLPVStructures.AMMO
               && var0 != FLPVStructures.RADIO
               && var0 != FLPVStructures.RADIO_RELAY_STATION
               && var0 != FLPVStructures.MAINTENANCE
               && var0 != FLPVStructures.MAIN_TENT_STRUCTURE) {
               var1.translate(var0.modelXOffset(), 0.0, var0.modelZOffset());
            } else {
               var1.translate(var0.modelXOffset() + 1.0, 0.0, var0.modelZOffset());
               var1.scale(-1.0F, 1.0F, 1.0F);
            }

            render(animatableFor(var0), var1, var2, var3, var4);
            var1.popPose();
         }
      }
   }

   public static void renderWorld(FLPVStructures var0, PoseStack var1, MultiBufferSource var2, Level var3, double var4, double var6, double var8, float var10) {
      renderWorld(var0, var1, var2, var3, var4, var6, var8, var10, 1.0F);
   }

   public static void renderWorld(
      FLPVStructures var0, PoseStack var1, MultiBufferSource var2, Level var3, double var4, double var6, double var8, float var10, float var11
   ) {
      if (var3 == null) {
         render(var0, var1, var2, 15728880, var11);
      } else if (var0.mesh() != null) {
         render(var0, var1, var2, LevelRenderer.getLightColor(var3, BlockPos.containing(var4, var6 + 0.6, var8)), var11);
      } else {
         RENDERER.beginWorldLighting(var3, var1.last().pose(), var4, var6, var8, var10);

         try {
            render(var0, var1, var2, 15728880, var11);
         } finally {
            RENDERER.endWorldLighting();
         }
      }
   }

   public static void renderPlanningTable(PoseStack var0, MultiBufferSource var1, int var2) {
      render(PLANNING_TABLE, var0, var1, var2);
   }

   private static BuildStructureAnimatable animatableFor(FLPVStructures var0) {
      int var1 = var0.ordinal();
      BuildStructureAnimatable var2 = STRUCTURES[var1];
      if (var2 == null) {
         var2 = BuildStructureAnimatable.forStructure(var0);
         STRUCTURES[var1] = var2;
      }

      return var2;
   }

   private static void render(BuildStructureAnimatable var0, PoseStack var1, MultiBufferSource var2, int var3) {
      render(var0, var1, var2, var3, 1.0F);
   }

   private static void render(BuildStructureAnimatable var0, PoseStack var1, MultiBufferSource var2, int var3, float var4) {
      ResourceLocation var5 = new ResourceLocation("flpv", var0.texturePath());
      RenderType var6 = var4 < 0.999F ? RenderType.entityTranslucent(var5) : RenderType.entityCutoutNoCull(var5);
      VertexConsumer var7 = var2.getBuffer(var6);
      RENDERER.setForcedAlpha(var4);

      try {
         RENDERER.render(var1, var0, var2, var6, var7, var3);
      } finally {
         RENDERER.setForcedAlpha(1.0F);
      }
   }
}
