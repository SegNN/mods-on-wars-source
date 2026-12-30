package com.flpv.client.siren;

import com.flpv.siren.SirenBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.registries.ForgeRegistries;

public class SirenRenderer implements BlockEntityRenderer<SirenBlockEntity> {
   public static final ResourceLocation ROTOR_MODEL = new ResourceLocation("flpv", "block/s40_siren_rotor");
   private static BlockState[] plates;

   public SirenRenderer(Context var1) {
   }

   private static BlockState plate(int var0) {
      if (plates == null) {
         BlockState[] var1 = new BlockState[16];

         for (int var2 = 0; var2 < 16; var2++) {
            Block var3 = (Block)ForgeRegistries.BLOCKS.getValue(new ResourceLocation("minecraft", DyeColor.byId(var2).getName() + "_concrete"));
            var1[var2] = var3 == null ? null : var3.defaultBlockState();
         }

         plates = var1;
      }

      return plates[var0];
   }

   public void render(SirenBlockEntity var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      Minecraft var7 = Minecraft.getInstance();
      BakedModel var8 = var7.getModelManager().getModel(ROTOR_MODEL);
      BlockState var9 = var1.getBlockState();
      var3.pushPose();
      var3.translate(0.5, 0.0, 0.5);
      var3.mulPose(Axis.YP.rotationDegrees(-var1.getRotorAngle(var2)));
      var3.translate(-0.5, 0.0, -0.5);
      VertexConsumer var10 = var4.getBuffer(Sheets.cutoutBlockSheet());
      var7.getBlockRenderer().getModelRenderer().renderModel(var3.last(), var10, var9, var8, 1.0F, 1.0F, 1.0F, var5, var6, ModelData.EMPTY, null);
      var3.popPose();
      int var11 = var1.getGroup();
      if (var11 >= 0 && var11 < 16) {
         BlockState var12 = plate(var11);
         if (var12 != null) {
            var3.pushPose();
            var3.translate(0.4125, 0.76125, 0.4125);
            var3.scale(0.175F, 0.015625F, 0.175F);
            var7.getBlockRenderer().renderSingleBlock(var12, var3, var4, var5, var6);
            var3.popPose();
         }
      }
   }
}
