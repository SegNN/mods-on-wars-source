package com.flpv.client.gui.work;

import com.flpv.FLPV;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ShopStage {
   static final float MAN_ASPECT = 0.98F;
   private static final float MAN_BLOCKS = 1.24F;
   private static final float MAN_FROM = 0.86F;
   private static final long EVERY_NS = 33000000L;
   private static final long SEEN_MS = 300L;
   private static final long FREE_MS = 10000L;
   private static final ShopStage.Shot THING = new ShopStage.Shot();
   private static final ShopStage.Shot MAN = new ShopStage.Shot();
   private static ItemStack stack = ItemStack.EMPTY;
   private static LivingEntity man;
   private static float toX;
   private static float lookX;

   private ShopStage() {
   }

   static int thing(ItemStack var0, int var1) {
      if (var0 != stack) {
         stack = var0;
         THING.ready = THING.failed = false;
      }

      return want(THING, var1);
   }

   static int man(LivingEntity var0, int var1, float var2) {
      if (var0 != man) {
         man = var0;
         MAN.ready = MAN.failed = false;
      }

      toX = Math.max(-1.0F, Math.min(1.0F, var2));
      return want(MAN, var1);
   }

   private static int want(ShopStage.Shot var0, int var1) {
      var0.seen = System.currentTimeMillis();
      var0.wanted = Math.max(256, Math.min(1024, (var1 * 3 / 2 + 63) / 64 * 64));
      return var0.ready && var0.target != null ? var0.target.getColorTextureId() : 0;
   }

   static void free() {
      for (ShopStage.Shot var3 : new ShopStage.Shot[]{THING, MAN}) {
         if (var3.target != null) {
            var3.target.destroyBuffers();
         }

         var3.target = null;
         var3.ready = var3.failed = false;
         var3.seen = 0L;
      }

      stack = ItemStack.EMPTY;
      man = null;
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent var0) {
      if (var0.phase == Phase.START && (THING.seen != 0L || MAN.seen != 0L)) {
         long var1 = System.currentTimeMillis();
         if (var1 - Math.max(THING.seen, MAN.seen) > 10000L) {
            free();
         } else {
            Minecraft var3 = Minecraft.getInstance();
            if (var3.level != null) {
               if (!stack.isEmpty()) {
                  take(var3, THING, 1.0F, var1);
               }

               if (man != null && man.level() == var3.level) {
                  take(var3, MAN, 0.98F, var1);
               }
            }
         }
      }
   }

   private static void take(Minecraft var0, ShopStage.Shot var1, float var2, long var3) {
      long var5 = System.nanoTime();
      if (!var1.failed && var3 - var1.seen <= 300L && var5 - var1.taken >= 33000000L) {
         float var7 = Math.min(0.2F, (float)(var5 - var1.taken) / 1.0E9F);
         var1.taken = var5;
         int var8 = var1.wanted;
         int var9 = Math.round(var8 * var2);
         if (var1.target == null || var1.target.height != var8 || var1.target.width != var9) {
            if (var1.target != null) {
               var1.target.destroyBuffers();
            }

            var1.target = new TextureTarget(var9, var8, true, Minecraft.ON_OSX);
            var1.target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            var1.target.setFilterMode(9729);
         }

         Matrix4f var10 = RenderSystem.getProjectionMatrix();
         VertexSorting var11 = RenderSystem.getVertexSorting();
         PoseStack var12 = RenderSystem.getModelViewStack();
         var1.target.clear(Minecraft.ON_OSX);
         var1.target.bindWrite(true);
         var12.pushPose();

         try {
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, var9, var8, 0.0F, -3000.0F, 3000.0F), VertexSorting.ORTHOGRAPHIC_Z);
            var12.setIdentity();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            FogRenderer.setupNoFog();
            if (var1 == THING) {
               drawThing(var0, var9, var5 / 1.0E9);
            } else {
               drawMan(var0, var9, var8, var7, var5 / 1.0E9);
            }

            var1.ready = true;
         } catch (Throwable var17) {
            var1.failed = true;
            var1.ready = false;
            FLPV.LOGGER.warn("flpv: a picture of the shop was not drawn: {}", var17.toString());
         } finally {
            Lighting.setupFor3DItems();
            var12.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(var10, var11);
            var0.getMainRenderTarget().bindWrite(true);
         }
      }
   }

   private static void drawThing(Minecraft var0, int var1, double var2) {
      BakedModel var4 = var0.getItemRenderer().getModel(stack, var0.level, null, 0);
      boolean var5 = !var4.usesBlockLight();
      if (var5) {
         Lighting.setupForFlatItems();
      } else {
         Lighting.setupFor3DItems();
      }

      PoseStack var6 = new PoseStack();
      var6.translate(var1 / 2.0F, var1 / 2.0F, 0.0F);
      var6.mulPoseMatrix(new Matrix4f().scaling(1.0F, -1.0F, 1.0F));
      float var7 = var1 * 0.84F;
      var6.scale(var7, var7, var7);
      var6.mulPose(Axis.XP.rotationDegrees(5.0F + 3.0F * (float)Math.sin(var2 * 0.9)));
      var6.mulPose(Axis.YP.rotationDegrees((var5 ? 30.0F : 38.0F) * (float)Math.sin(var2 * 0.75)));
      BufferSource var8 = var0.renderBuffers().bufferSource();
      var0.getItemRenderer().render(stack, ItemDisplayContext.GUI, false, var6, var8, 15728880, OverlayTexture.NO_OVERLAY, var4);
      var8.endBatch();
   }

   private static void drawMan(Minecraft var0, int var1, int var2, float var3, double var4) {
      LivingEntity var6 = man;
      lookX = lookX + (toX - lookX) * (1.0F - (float)Math.exp(-var3 * 6.0F));
      float var7 = var6.yBodyRot;
      float var8 = var6.yBodyRotO;
      float var9 = var6.getYRot();
      float var10 = var6.yRotO;
      float var11 = var6.getXRot();
      float var12 = var6.xRotO;
      float var13 = var6.yHeadRot;
      float var14 = var6.yHeadRotO;
      boolean var15 = var0.options.hideGui;
      EntityRenderDispatcher var16 = var0.getEntityRenderDispatcher();

      try {
         var0.options.hideGui = true;
         float var17 = 166.0F;
         float var18 = 14.0F - lookX * 26.0F + 3.0F * (float)Math.sin(var4 * 0.41);
         float var19 = 2.0F + 1.5F * (float)Math.sin(var4 * 0.63);
         var6.yBodyRot = var6.yBodyRotO = var17;
         var6.setYRot(var17);
         var6.yRotO = var17;
         var6.setXRot(var19);
         var6.xRotO = var19;
         var6.yHeadRot = var6.yHeadRotO = var17 + var18;
         float var20 = var2 / 1.24F;
         PoseStack var21 = new PoseStack();
         var21.translate(var1 / 2.0F, var2 + 0.86F * var20, 0.0F);
         var21.mulPoseMatrix(new Matrix4f().scaling(var20, var20, -var20));
         var21.mulPose(new Quaternionf().rotateZ((float) Math.PI));
         Lighting.setupForEntityInInventory();
         var16.overrideCameraOrientation(new Quaternionf());
         var16.setRenderShadow(false);
         BufferSource var22 = var0.renderBuffers().bufferSource();
         RenderSystem.runAsFancy(() -> var16.render(var6, 0.0, 0.0, 0.0, 0.0F, 1.0F, var21, var22, 15728880));
         var22.endBatch();
      } finally {
         var16.setRenderShadow(true);
         var0.options.hideGui = var15;
         var6.yBodyRot = var7;
         var6.yBodyRotO = var8;
         var6.setYRot(var9);
         var6.yRotO = var10;
         var6.setXRot(var11);
         var6.xRotO = var12;
         var6.yHeadRot = var13;
         var6.yHeadRotO = var14;
      }
   }

   private static final class Shot {
      TextureTarget target;
      boolean ready;
      boolean failed;
      long seen;
      long taken;
      int wanted = 512;
   }
}
