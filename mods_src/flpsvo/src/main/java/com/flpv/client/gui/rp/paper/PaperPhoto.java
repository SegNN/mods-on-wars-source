package com.flpv.client.gui.rp.paper;

import com.flpv.FLPV;
import com.flpv.client.gui.rp.FLPVPassportScreen;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.view.DollOnFoot;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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
public final class PaperPhoto {
   private static final int W = 360;
   private static final int H = 460;
   private static final Map<UUID, PaperPhoto> PHOTOS = new LinkedHashMap<>();
   private static final int MAX = 4;
   private final UUID uuid;
   private final String name;
   private TextureTarget target;
   private boolean ready;
   private boolean failed;
   private long seen = System.currentTimeMillis();
   private long taken;
   private int shots;

   private PaperPhoto(UUID var1, String var2) {
      this.uuid = var1;
      this.name = var2;
   }

   public static PaperPhoto of(UUID var0, String var1) {
      UUID var2 = var0 == null ? new UUID(0L, 0L) : var0;
      PaperPhoto var3 = PHOTOS.get(var2);
      if (var3 != null) {
         return var3;
      } else {
         if (PHOTOS.size() >= 4) {
            Iterator var4 = PHOTOS.values().iterator();
            ((PaperPhoto)var4.next()).free();
            var4.remove();
         }

         var3 = new PaperPhoto(var0, var1);
         PHOTOS.put(var2, var3);
         return var3;
      }
   }

   private void free() {
      if (this.target != null) {
         this.target.destroyBuffers();
      }

      this.target = null;
      this.ready = false;
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent var0) {
      if (!PHOTOS.isEmpty() && var0.phase == Phase.START) {
         long var1 = System.currentTimeMillis();
         PHOTOS.values().removeIf(var2 -> {
            if (var1 - var2.seen <= 10000L) {
               return false;
            } else {
               var2.free();
               return true;
            }
         });

         for (PaperPhoto var4 : PHOTOS.values()) {
            var4.take(var1);
         }
      }
   }

   private void take(long var1) {
      PaperPhoto var3 = this;
      if (!this.failed && this.shots < 3 && var1 - this.taken >= 600L) {
         Minecraft var4 = Minecraft.getInstance();
         LivingEntity var5 = this.entity(var4);
         if (var5 != null) {
            try {
               var3.shoot(var4, var5);
               var3.ready = true;
               var3.shots++;
               var3.taken = var1;
            } catch (Throwable var7) {
               this.failed = true;
               FLPV.LOGGER.warn("Document photo failed: {}", var7.toString());
               var4.getMainRenderTarget().bindWrite(true);
            }
         }
      }
   }

   private LivingEntity entity(Minecraft var1) {
      if (var1.level != null && this.uuid != null) {
         Player var2 = var1.level.getPlayerByUUID(this.uuid);
         if (var2 != null) {
            return var2;
         } else {
            for (Entity var4 : var1.level.entitiesForRendering()) {
               if (var4 instanceof LivingEntity var5 && this.uuid.equals(var4.getUUID())) {
                  return var5;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private void shoot(Minecraft var1, LivingEntity var2) {
      if (this.target == null) {
         this.target = new TextureTarget(360, 460, true, Minecraft.ON_OSX);
         this.target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      }

      this.target.clear(Minecraft.ON_OSX);
      this.target.bindWrite(true);
      Matrix4f var3 = RenderSystem.getProjectionMatrix();
      VertexSorting var4 = RenderSystem.getVertexSorting();
      PoseStack var5 = RenderSystem.getModelViewStack();
      float var6 = var2.yBodyRot;
      float var7 = var2.yBodyRotO;
      float var8 = var2.getYRot();
      float var9 = var2.yRotO;
      float var10 = var2.getXRot();
      float var11 = var2.xRotO;
      float var12 = var2.yHeadRot;
      float var13 = var2.yHeadRotO;
      boolean var14 = var1.options.hideGui;
      ItemStack var15 = ItemStack.EMPTY;
      int var16 = -1;
      if (var2 instanceof Player var17) {
         var16 = var17.getInventory().selected;
         if (var16 >= 0 && var16 < 9) {
            var15 = (ItemStack)var17.getInventory().items.get(var16);
            var17.getInventory().items.set(var16, ItemStack.EMPTY);
         }
      }

      var5.pushPose();

      try {
         RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, 360.0F, 460.0F, 0.0F, -3000.0F, 3000.0F), VertexSorting.ORTHOGRAPHIC_Z);
         var5.setIdentity();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.enableDepthTest();
         RenderSystem.depthFunc(515);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         FogRenderer.setupNoFog();
         var1.options.hideGui = true;
         float var26 = 166.0F;
         var2.yBodyRot = var2.yBodyRotO = var26;
         var2.setYRot(var26);
         var2.yRotO = var26;
         var2.setXRot(0.0F);
         var2.xRotO = 0.0F;
         var2.yHeadRot = var2.yHeadRotO = var26 + 8.0F;
         float var18 = 450.9804F;
         PoseStack var19 = new PoseStack();
         var19.translate(180.0F, 46.0F + (var2.getBbHeight() + 0.04F) * var18, 0.0F);
         var19.mulPoseMatrix(new Matrix4f().scaling(var18, var18, -var18));
         var19.mulPose(new Quaternionf().rotateZ((float) Math.PI));
         Lighting.setupForEntityInInventory();
         EntityRenderDispatcher var20 = var1.getEntityRenderDispatcher();
         var20.overrideCameraOrientation(new Quaternionf());
         var20.setRenderShadow(false);
         BufferSource var21 = var1.renderBuffers().bufferSource();
         DollOnFoot.begin(var2);
         RenderSystem.runAsFancy(() -> var20.render(var2, 0.0, 0.0, 0.0, 0.0F, 1.0F, var19, var21, 15728880));
         var21.endBatch();
         var20.setRenderShadow(true);
      } finally {
         DollOnFoot.end();
         if (var16 >= 0 && var16 < 9 && var2 instanceof Player var23) {
            var23.getInventory().items.set(var16, var15);
         }

         var1.options.hideGui = var14;
         var2.yBodyRot = var6;
         var2.yBodyRotO = var7;
         var2.setYRot(var8);
         var2.yRotO = var9;
         var2.setXRot(var10);
         var2.xRotO = var11;
         var2.yHeadRot = var12;
         var2.yHeadRotO = var13;
         Lighting.setupFor3DItems();
         var5.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setProjectionMatrix(var3, var4);
         var1.getMainRenderTarget().bindWrite(true);
      }

      this.target.setFilterMode(9729);
   }

   public void draw(FLPVPixelCanvas var1, float var2, float var3, float var4, float var5) {
      this.draw(var1, var2, var3, var4, var5, 0.0F);
   }

   public void draw(FLPVPixelCanvas var1, float var2, float var3, float var4, float var5, float var6) {
      this.seen = System.currentTimeMillis();
      PaperUi.quad(var1, var2, var3, var4, var5, -3945260, -3945260, -5655104, -5655104);
      if (this.ready && this.target != null) {
         float var21 = 0.7826087F;
         float var22 = var4 / var5;
         float var23 = 0.0F;
         float var25 = 1.0F;
         if (var22 < var21) {
            var23 = (1.0F - var22 / var21) / 2.0F;
         } else {
            var25 = var21 / var22;
         }

         float var26 = 1.0F - 0.42F * var6;
         float var27 = (1.0F - 2.0F * var23) * var26;
         float var28 = 0.09F * var6;
         float var14 = var28 + var25 * var26;
         var23 = (1.0F - var27) / 2.0F;
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShader(GameRenderer::getPositionTexShader);
         RenderSystem.setShaderTexture(0, this.target.getColorTextureId());
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var1.alpha);
         Matrix4f var15 = var1.pose().last().pose();
         float var16 = var1.originX + var2 * var1.k;
         float var17 = var1.originY + var3 * var1.k;
         float var18 = var16 + var4 * var1.k;
         float var19 = var17 + var5 * var1.k;
         BufferBuilder var20 = Tesselator.getInstance().getBuilder();
         var20.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
         var20.vertex(var15, var16, var19, 0.0F).uv(var23, 1.0F - var14).endVertex();
         var20.vertex(var15, var18, var19, 0.0F).uv(1.0F - var23, 1.0F - var14).endVertex();
         var20.vertex(var15, var18, var17, 0.0F).uv(1.0F - var23, 1.0F - var28).endVertex();
         var20.vertex(var15, var16, var17, 0.0F).uv(var23, 1.0F - var28).endVertex();
         BufferUploader.drawWithShader(var20.end());
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      } else {
         ResourceLocation var7 = FLPVPassportScreen.getSkinForPlayer(this.uuid, this.name);
         if (var7 != null) {
            float var8 = Math.min(var4 / 17.0F, var5 / 19.0F);
            float var9 = var2 + var4 / 2.0F;
            float var10 = var3 + var5 - var8 * 17.6F;

            for (int var11 = 0; var11 < 2; var11++) {
               float var12 = var11 * 0.35F * var8;
               part(
                  var1,
                  var7,
                  var9 - 4.0F * var8 - var12,
                  var10 - var12,
                  8.0F * var8 + 2.0F * var12,
                  8.0F * var8 + 2.0F * var12,
                  var11 == 0 ? 8.0F : 40.0F,
                  8.0F,
                  8.0F,
                  8.0F
               );
               float var13 = Mth.clamp((var3 + var5 - (var10 + 8.0F * var8)) / var8, 0.0F, 12.0F);
               part(var1, var7, var9 - 4.0F * var8, var10 + 8.0F * var8, 8.0F * var8, var13 * var8, 20.0F, var11 == 0 ? 20.0F : 36.0F, 8.0F, var13);
               part(var1, var7, var9 - 8.0F * var8, var10 + 8.0F * var8, 4.0F * var8, var13 * var8, 44.0F, var11 == 0 ? 20.0F : 36.0F, 4.0F, var13);
               part(var1, var7, var9 + 4.0F * var8, var10 + 8.0F * var8, 4.0F * var8, var13 * var8, var11 == 0 ? 36.0F : 52.0F, 52.0F, 4.0F, var13);
            }
         }
      }
   }

   private static void part(
      FLPVPixelCanvas var0, ResourceLocation var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9
   ) {
      if (var5 > 0.0F) {
         var0.texture(var1, var2, var3, var4, var5, var6 / 64.0F, var7 / 64.0F, (var6 + var8) / 64.0F, (var7 + var9) / 64.0F, -1, false);
      }
   }
}
