package com.flpv.kit.client;

import com.flpv.kit.FLPVKit;
import com.flpv.kit.KitLockerBlock;
import com.flpv.kit.KitLockerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Vector3f;

public class KitLockerRenderer implements BlockEntityRenderer<KitLockerBlockEntity> {
   public static final ResourceLocation DOOR_L = new ResourceLocation("flpv", "block/kit_locker_door_l");
   public static final ResourceLocation DOOR_R = new ResourceLocation("flpv", "block/kit_locker_door_r");
   private static final float HINGE_L = 0.109375F;
   private static final float HINGE_R = 0.890625F;
   private static final float HINGE_Z = 0.453125F;
   private static final float SWING = 108.0F;
   private final RandomSource random = RandomSource.create();

   public KitLockerRenderer(Context var1) {
   }

   public void render(KitLockerBlockEntity var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      BlockState var7 = var1.getBlockState();
      if (var7.getBlock() instanceof KitLockerBlock) {
         float var8 = 108.0F * var1.openness(var2);
         Direction var9 = (Direction)var7.getValue(KitLockerBlock.FACING);
         int var10 = var1.getLevel() == null ? var5 : LevelRenderer.getLightColor(var1.getLevel(), var1.getBlockPos().above());
         int var11 = Math.max(var5 & 65535, var10 & 65535) | Math.max(var5 >>> 16, var10 >>> 16) << 16;
         var3.pushPose();
         var3.translate(0.5, 0.0, 0.5);
         var3.mulPose(Axis.YP.rotationDegrees(-var9.toYRot() + 180.0F));
         var3.translate(-0.5, 0.0, -0.5);
         VertexConsumer var12 = var4.getBuffer(RenderType.cutout());
         this.door(var3, var12, DOOR_L, 0.109375F, var8, var7, var11, var6);
         this.door(var3, var12, DOOR_R, 0.890625F, -var8, var7, var11, var6);
         var3.popPose();
      }
   }

   private void door(PoseStack var1, VertexConsumer var2, ResourceLocation var3, float var4, float var5, BlockState var6, int var7, int var8) {
      BakedModel var9 = Minecraft.getInstance().getModelManager().getModel(var3);
      var1.pushPose();
      var1.translate(var4, 0.0F, 0.453125F);
      var1.mulPose(Axis.YP.rotationDegrees(var5));
      var1.translate(-var4, 0.0F, -0.453125F);
      Pose var10 = var1.last();
      Vector3f var11 = new Vector3f();

      for (Direction var15 : Direction.values()) {
         this.quads(var2, var10, var9, var6, var15, var7, var8, var11);
      }

      this.quads(var2, var10, var9, var6, null, var7, var8, var11);
      var1.popPose();
   }

   private void quads(VertexConsumer var1, Pose var2, BakedModel var3, BlockState var4, Direction var5, int var6, int var7, Vector3f var8) {
      this.random.setSeed(42L);

      for (BakedQuad var10 : var3.getQuads(var4, var5, this.random, ModelData.EMPTY, RenderType.cutout())) {
         Direction var11 = var10.getDirection();
         var8.set(var11.getStepX(), var11.getStepY(), var11.getStepZ());
         var2.normal().transform(var8);
         float var12 = var10.isShade() ? shade(var8) : 1.0F;
         var1.putBulkData(var2, var10, var12, var12, var12, var6, var7);
      }
   }

   private static float shade(Vector3f var0) {
      float var1 = var0.y() > 0.0F ? var0.y() * var0.y() : var0.y() * var0.y() * 0.5F;
      return Math.min(1.0F, var0.x() * var0.x() * 0.6F + var0.z() * var0.z() * 0.8F + var1);
   }

   public boolean shouldRenderOffScreen(KitLockerBlockEntity var1) {
      return true;
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class Events {
      @SubscribeEvent
      public static void renderers(RegisterRenderers var0) {
         var0.registerBlockEntityRenderer((BlockEntityType)FLPVKit.LOCKER_ENTITY.get(), KitLockerRenderer::new);
      }

      @SubscribeEvent
      public static void models(RegisterAdditional var0) {
         var0.register(KitLockerRenderer.DOOR_L);
         var0.register(KitLockerRenderer.DOOR_R);
      }
   }
}
