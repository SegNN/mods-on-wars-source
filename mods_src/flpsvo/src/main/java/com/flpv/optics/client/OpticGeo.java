package com.flpv.optics.client;

import com.flpv.client.render.LatheRenderer;
import com.flpv.optics.OpticKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;
import software.bernie.geckolib.util.RenderUtils;

final class OpticGeo {
   private static final Map<OpticKind, OpticGeo.OpticGeoRenderer> RENDERERS = new EnumMap<>(OpticKind.class);
   static final ResourceLocation BINOCULARS = new ResourceLocation("flpv", "item/binoculars_3d");

   private OpticGeo() {
   }

   static OpticGeo.OpticGeoRenderer renderer(OpticKind var0) {
      return RENDERERS.computeIfAbsent(var0, OpticGeo.OpticGeoRenderer::new);
   }

   static void draw(OpticKind var0, PoseStack var1, MultiBufferSource var2, int var3) {
      if (var0 == OpticKind.BINOCULARS) {
         LatheRenderer.draw(BINOCULARS, Blocks.SPRUCE_PLANKS.defaultBlockState(), var1, var2.getBuffer(Sheets.cutoutBlockSheet()), var3, OverlayTexture.NO_OVERLAY);
      } else {
         renderer(var0).draw(var1, var2, var3);
      }
   }

   static Vector3f centre(OpticKind var0) {
      return var0 == OpticKind.RANGEFINDER ? new Vector3f(0.0F, 1.75F, 0.0F) : new Vector3f(0.0F, 1.4F, -0.25F);
   }

   static Vector3f eyepiece(OpticKind var0) {
      return var0 == OpticKind.RANGEFINDER ? new Vector3f(0.0F, 2.5F, 4.0F) : new Vector3f(0.0F, 1.58F, 2.7F);
   }

   static final class Animatable implements GeoAnimatable {
      private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

      public void registerControllers(ControllerRegistrar var1) {
      }

      public AnimatableInstanceCache getAnimatableInstanceCache() {
         return this.cache;
      }

      public double getTick(Object var1) {
         return RenderUtils.getCurrentTick();
      }
   }

   static final class Model extends GeoModel<OpticGeo.Animatable> {
      private final ResourceLocation geometry;
      private final ResourceLocation texture;
      private static final ResourceLocation ANIMATION = new ResourceLocation("kpk", "animations/optic.animation.json");

      Model(OpticKind var1) {
         this.geometry = new ResourceLocation("kpk", "geo/" + var1.id() + ".geo.json");
         this.texture = new ResourceLocation("kpk", "textures/item/" + var1.id() + ".png");
      }

      public ResourceLocation getModelResource(OpticGeo.Animatable var1) {
         return this.geometry;
      }

      public ResourceLocation getTextureResource(OpticGeo.Animatable var1) {
         return this.texture;
      }

      public ResourceLocation getAnimationResource(OpticGeo.Animatable var1) {
         return ANIMATION;
      }
   }

   static final class OpticGeoRenderer extends GeoObjectRenderer<OpticGeo.Animatable> {
      private final OpticGeo.Animatable animatable = new OpticGeo.Animatable();

      OpticGeoRenderer(OpticKind var1) {
         super(new OpticGeo.Model(var1));
      }

      public void preRender(
         PoseStack var1,
         OpticGeo.Animatable var2,
         BakedGeoModel var3,
         MultiBufferSource var4,
         VertexConsumer var5,
         boolean var6,
         float var7,
         int var8,
         int var9,
         float var10,
         float var11,
         float var12,
         float var13
      ) {
         this.objectRenderTranslations = new Matrix4f(var1.last().pose());
      }

      void draw(PoseStack var1, MultiBufferSource var2, int var3) {
         this.render(var1, this.animatable, var2, null, null, var3);
      }
   }
}
