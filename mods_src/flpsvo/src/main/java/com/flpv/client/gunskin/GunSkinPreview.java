package com.flpv.client.gunskin;

import com.flpv.FLPV;
import com.flpv.item.FLPVKnifeItem;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.util.RenderDistance;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class GunSkinPreview {
   public static final int W = 960;
   public static final int H = 600;
   public static final int PW = 640;
   public static final int PH = 400;
   private static final long VISIBLE_MS = 500L;
   private static final long FREE_MS = 10000L;
   private static final long REFRESH_MS = 1000L;
   private static final long PICK_IDLE_MS = 120L;
   private static final Map<String, float[]> FITS = new HashMap<>();
   private static int serial;
   private static GunSkinPreview current;
   public final ItemStack stack;
   public final int texW;
   public final int texH;
   public final int w;
   public final int h;
   private final boolean plain;
   private final ResourceLocation pickId;
   private final Matrix4f ortho;
   public float yaw;
   public float pitch;
   public float zoom = 1.0F;
   public float offX;
   public float offY;
   private float pivX;
   private float pivY;
   private float pivZ;
   public boolean roll180;
   public boolean lay;
   private boolean laid;
   private final int[] wide = new int[4];
   private final float[] mid = new float[4];
   public boolean transparent;
   private List<ResourceLocation> models;
   public final int[] pickMap;
   public volatile boolean pickFresh;
   public volatile boolean pickBroken;
   public volatile boolean pickWanted;
   public volatile boolean fitting = true;
   private volatile long seen;
   private boolean viewDirty = true;
   private long lastView;
   private long movedAt;
   private TextureTarget view;
   private TextureTarget pick;
   private DynamicTexture pickTexture;
   private RenderType pickType;
   private ByteBuffer pickBuf;
   private int[] raw;
   private int fitStep;
   private int fitTries;
   private final String fitKey;
   private final float[] aspects = new float[4];
   private static final Map<String, int[]> SIZES = new HashMap<>();

   private GunSkinPreview(ItemStack var1, int var2, int var3, int var4, int var5, boolean var6, String var7) {
      this.stack = var1;
      this.texW = var2;
      this.texH = var3;
      this.w = var4;
      this.h = var5;
      this.plain = var6;
      this.pickId = new ResourceLocation("flpv", "gunskin/pick" + (serial++ & 65535));
      this.ortho = new Matrix4f().setOrtho(0.0F, var4, var5, 0.0F, -4000.0F, 4000.0F);
      this.pickMap = new int[var4 * var5];
      this.fitKey = var7 + "@" + var4;
      Arrays.fill(this.pickMap, -1);
   }

   public static GunSkinPreview open(String var0, int var1, int var2) {
      return start(var0, var1, var2, 960, 600, false);
   }

   public static GunSkinPreview openPlain(String var0, float var1) {
      int[] var2 = textureSize(var0);
      int var3 = Math.max(200, Math.min(900, Math.round(640.0F / Math.max(0.4F, var1))));
      return start(var0, var2[0], var2[1], 640, var3, true);
   }

   public static GunSkinPreview openSkin(String var0, String var1, int var2, float var3) {
      int[] var4 = textureSize(var0);
      int var5 = Math.max(320, Math.min(1600, var2));
      int var6 = Math.max(160, Math.min(1200, Math.round(var5 / Math.max(0.4F, var3))));
      GunSkinPreview var7 = start(var0, var4[0], var4[1], var5, var6, true);
      if (var7 != null && var7.stack.getTag() != null) {
         if (var1 != null && !var1.isEmpty()) {
            var7.stack.getTag().putString("FlpvSkin", var1);
         } else {
            var7.stack.getTag().remove("FlpvSkin");
         }
      }

      return var7;
   }

   public static GunSkinPreview openItem(ItemStack var0, String var1, int var2, float var3) {
      return startOther(var0, null, var1, var2, var3);
   }

   public static GunSkinPreview openModels(List<ResourceLocation> var0, String var1, int var2, float var3) {
      return startOther(ItemStack.EMPTY, var0, var1, var2, var3);
   }

   private static GunSkinPreview startOther(ItemStack var0, List<ResourceLocation> var1, String var2, int var3, float var4) {
      close();
      int var5 = Math.max(320, Math.min(1600, var3));
      int var6 = Math.max(160, Math.min(1200, Math.round(var5 / Math.max(0.4F, var4))));
      GunSkinPreview var7 = new GunSkinPreview(var0, 256, 256, var5, var6, true, "item:" + var2);
      var7.models = var1;
      var7.seen = System.currentTimeMillis();
      current = var7;
      return var7;
   }

   private static GunSkinPreview start(String var0, int var1, int var2, int var3, int var4, boolean var5) {
      close();
      Item var6 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
      if (var6 == null) {
         return null;
      } else {
         ItemStack var7 = new ItemStack(var6);
         CompoundTag var8 = new CompoundTag();
         var8.putString("GunId", var0);
         var8.putString("GunFireMode", "SEMI");
         var8.putInt("GunCurrentAmmoCount", 0);
         var8.putString("FlpvSkin", "gs__edit");
         var7.setTag(var8);
         GunSkinPreview var9 = new GunSkinPreview(var7, var1, var2, var3, var4, var5, var0);
         var9.seen = System.currentTimeMillis();
         current = var9;
         return var9;
      }
   }

   private static int[] textureSize(String var0) {
      int[] var1 = SIZES.get(var0);
      if (var1 != null) {
         return var1;
      } else {
         int[] var2 = textureSizeNow(var0);
         if (SIZES.size() > 256) {
            SIZES.clear();
         }

         SIZES.put(var0, var2);
         return var2;
      }
   }

   private static int[] textureSizeNow(String var0) {
      try {
         ResourceLocation var1 = TimelessAPI.getClientGunIndex(new ResourceLocation(var0))
            .map(var0x -> var0x.getDefaultDisplay().getModelTexture())
            .orElse(null);
         if (var1 != null) {
            try (InputStream var2 = Minecraft.getInstance().getResourceManager().open(var1)) {
               byte[] var3 = var2.readNBytes(24);
               if (var3.length == 24) {
                  int var4 = (var3[16] & 255) << 24 | (var3[17] & 255) << 16 | (var3[18] & 255) << 8 | var3[19] & 255;
                  int var5 = (var3[20] & 255) << 24 | (var3[21] & 255) << 16 | (var3[22] & 255) << 8 | var3[23] & 255;
                  if (var4 > 0 && var5 > 0) {
                     return new int[]{Math.min(var4, 1024), Math.min(var5, 1024)};
                  }
               }

               return new int[]{256, 256};
            }
         }
      } catch (Throwable var9) {
      }

      return new int[]{256, 256};
   }

   public static GunSkinPreview current() {
      return current;
   }

   public static void close() {
      GunSkinPreview var0 = current;
      current = null;
      GunSkinRender.setPick(null);
      if (var0 != null) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.isSameThread()) {
            var0.free(true);
         } else {
            var1.execute(() -> var0.free(true));
         }
      }
   }

   private void free(boolean var1) {
      if (this.view != null) {
         this.view.destroyBuffers();
      }

      if (this.pick != null) {
         this.pick.destroyBuffers();
      }

      this.view = null;
      this.pick = null;
      if (this.pickBuf != null) {
         MemoryUtil.memFree(this.pickBuf);
      }

      this.pickBuf = null;
      this.raw = null;
      if (var1 && this.pickTexture != null) {
         Minecraft.getInstance().getTextureManager().release(this.pickId);
      }

      if (var1) {
         this.pickTexture = null;
      }

      this.viewDirty = true;
      this.pickFresh = false;
   }

   public int viewTexture() {
      this.seen = System.currentTimeMillis();
      TextureTarget var1 = this.view;
      return var1 != null && !this.fitting ? var1.getColorTextureId() : 0;
   }

   public void touch() {
      this.seen = System.currentTimeMillis();
   }

   public void markDirty() {
      this.viewDirty = true;
   }

   public void invalidatePick() {
      this.pickFresh = false;
      this.viewDirty = true;
      this.movedAt = System.currentTimeMillis();
   }

   public int texelAt(int var1, int var2) {
      return this.pickFresh && var1 >= 0 && var2 >= 0 && var1 < this.w && var2 < this.h ? this.pickMap[var2 * this.w + var1] : -1;
   }

   public void rotate(float var1, float var2) {
      this.yaw += var1 * 0.6F;
      this.pitch = Math.max(-89.0F, Math.min(89.0F, this.pitch + var2 * 0.6F));
      this.fitting = false;
      this.invalidatePick();
   }

   public void pan(float var1, float var2) {
      this.offX += var1;
      this.offY += var2;
      this.invalidatePick();
   }

   public void zoomBy(float var1) {
      float var2 = Math.max(0.3F, Math.min(8.0F, this.zoom * var1));
      float var3 = var2 / this.zoom;
      this.zoom = var2;
      this.offX *= var3;
      this.offY *= var3;
      this.invalidatePick();
   }

   public void refit() {
      this.fitting = true;
      this.fitStep = 0;
      this.zoom = 1.0F;
      this.offX = 0.0F;
      this.offY = 0.0F;
      this.pitch = 0.0F;
      this.yaw = 0.0F;
      this.pivX = this.pivY = this.pivZ = 0.0F;
      FITS.remove(this.fitKey);
      this.invalidatePick();
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent var0) {
      GunSkinPreview var1 = current;
      if (var1 != null && var0.phase == Phase.START) {
         long var2 = System.currentTimeMillis();
         if (var2 - var1.seen > 500L) {
            if (var2 - var1.seen > 10000L && (var1.view != null || var1.pick != null)) {
               var1.free(false);
            }
         } else {
            Minecraft var4 = Minecraft.getInstance();
            if (var4.level != null && (var1.plain || GunSkinClient.textureOf("gs__edit") != null)) {
               try {
                  var1.frame(var4, var2);
               } catch (Throwable var6) {
                  var1.pickBroken = true;
                  var1.fitting = false;
                  FLPV.LOGGER.warn("Gun skin preview failed: {}", var6.toString());
                  var4.getMainRenderTarget().bindWrite(true);
               }
            }
         }
      }
   }

   private void frame(Minecraft var1, long var2) {
      if (this.view == null) {
         this.view = new TextureTarget(this.w, this.h, true, Minecraft.ON_OSX);
         if (this.transparent) {
            this.view.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         } else {
            this.view.setClearColor(0.067F, 0.057F, 0.047F, 1.0F);
         }

         this.viewDirty = true;
      }

      if (this.fitting) {
         if (this.fitStep != 0 || !this.applyKnownFit()) {
            this.ensurePick(var1);

            for (int var4 = 0; var4 < 3 && this.fitting; var4++) {
               this.fitStep();
            }

            return;
         }

         this.viewDirty = true;
      }

      if (this.viewDirty || var2 - this.lastView > 1000L) {
         this.render(var1, this.view, false);
         this.viewDirty = false;
         this.lastView = var2;
      }

      if (!this.pickFresh && this.pickWanted && var2 - this.movedAt > 120L) {
         this.ensurePick(var1);
         this.render(var1, this.pick, true);
         this.readPick();
      }
   }

   private boolean applyKnownFit() {
      float[] var1 = FITS.get(this.fitKey);
      if (var1 == null) {
         return false;
      } else {
         this.yaw = var1[0];
         this.zoom = var1[1];
         this.pivX = var1[2];
         this.pivY = var1[3];
         this.pivZ = var1[4];
         this.laid = var1[5] > 0.0F;
         this.offX = this.offY = 0.0F;
         this.pitch = 0.0F;
         this.fitting = false;
         this.pickFresh = false;
         return true;
      }
   }

   private void ensurePick(Minecraft var1) {
      if (this.pickTexture == null) {
         this.makePickTexture(var1);
      }

      if (this.pick == null) {
         this.pick = new TextureTarget(this.w, this.h, true, Minecraft.ON_OSX);
         this.pick.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      }
   }

   private void fitStep() {
      Minecraft var1 = Minecraft.getInstance();
      if (this.fitStep < 4) {
         this.yaw = this.fitStep * 90.0F;
         this.zoom = 0.5F;
         this.offX = this.offY = 0.0F;
         this.render(var1, this.pick, false);
         int[] var14 = this.readBox();
         this.wide[this.fitStep] = Math.max(0, var14[2] - var14[0]);
         this.mid[this.fitStep] = this.wide[this.fitStep] == 0
            ? 0.0F
            : ((var14[0] + var14[2]) / 2.0F - this.w / 2.0F) / (Math.min(this.w, this.h) * 0.42F * this.zoom);
         this.aspects[this.fitStep] = var14[2] > var14[0] && var14[3] > var14[1] ? (float)(var14[2] - var14[0]) / (var14[3] - var14[1]) : 0.0F;
         this.fitStep++;
      } else {
         if (this.fitStep == 4) {
            if (Math.min(Math.min(this.aspects[0], this.aspects[1]), Math.min(this.aspects[2], this.aspects[3])) <= 0.0F && this.fitTries++ < 40) {
               this.fitStep = 0;
               return;
            }

            int var2 = 0;

            for (int var3 = 1; var3 < 4; var3++) {
               if (this.aspects[var3] > this.aspects[var2] + 0.05F) {
                  var2 = var3;
               }
            }

            if (this.aspects[var2] < 0.8F) {
               for (int var15 = 0; var15 < 4; var15++) {
                  if (this.wide[var15] > this.wide[var2] + 2) {
                     var2 = var15;
                  }
               }
            }

            this.yaw = var2 * 90.0F;
            this.laid = this.lay && this.aspects[var2] < 0.8F;
            this.zoom = 0.5F;
            this.offX = this.offY = 0.0F;
            this.fitStep++;
         }

         this.render(var1, this.pick, false);
         int[] var13 = this.readBox();
         if (var13[2] > var13[0] && var13[3] > var13[1]) {
            float var16 = var13[2] - var13[0];
            float var4 = var13[3] - var13[1];
            float var5 = Math.min(this.w * 0.92F / var16, this.h * 0.92F / var4);
            this.zoom *= var5;
            this.offX = (this.offX + (this.w / 2.0F - (var13[0] + var13[2]) / 2.0F)) * var5;
            this.offY = (this.offY + (this.h / 2.0F - (var13[1] + var13[3]) / 2.0F)) * var5;
            if (++this.fitStep >= 7) {
               float var6 = Math.min(this.w, this.h) * 0.42F * this.zoom;
               float var7 = -this.offX / var6;
               float var8 = this.offY / var6;
               if (this.laid) {
                  float var9 = var7;
                  var7 = var8;
                  var8 = -var9;
               }

               double var17 = Math.toRadians(this.yaw);
               double var11 = this.mid[1] * Math.cos(var17) - this.mid[0] * Math.sin(var17);
               this.pivX = (float)(var7 * Math.cos(var17) - var11 * Math.sin(var17));
               this.pivY = var8;
               this.pivZ = (float)(var7 * Math.sin(var17) + var11 * Math.cos(var17));
               if (this.roll180) {
                  this.pivX = -this.pivX;
                  this.pivY = -this.pivY;
               }

               this.offX = this.offY = 0.0F;
               this.fitting = false;
               this.pickFresh = false;
               this.viewDirty = true;
               if (FITS.size() > 64) {
                  FITS.clear();
               }

               FITS.put(this.fitKey, new float[]{this.yaw, this.zoom, this.pivX, this.pivY, this.pivZ, this.laid ? 1.0F : 0.0F});
            }
         } else {
            this.pickBroken = true;
            this.fitting = false;
            this.yaw = 90.0F;
            this.zoom = 1.5F;
            this.offX = this.offY = 0.0F;
            this.pivX = this.pivY = this.pivZ = 0.0F;
            this.viewDirty = true;
            FLPV.LOGGER.warn("Gun skin preview: no silhouette read back for {}, side view", this.fitKey);
         }
      }
   }

   private void makePickTexture(Minecraft var1) {
      NativeImage var2 = new NativeImage(this.texW, this.texH, false);

      for (int var3 = 0; var3 < this.texH; var3++) {
         for (int var4 = 0; var4 < this.texW; var4++) {
            int var5 = var4 & 0xFF;
            int var6 = var3 & 0xFF;
            int var7 = var4 >> 8 | var3 >> 8 << 3;
            var2.setPixelRGBA(var4, var3, 0xFF000000 | var7 << 16 | var6 << 8 | var5);
         }
      }

      this.pickTexture = new DynamicTexture(var2);
      this.pickTexture.setFilter(false, false);
      var1.getTextureManager().register(this.pickId, this.pickTexture);
   }

   private void render(Minecraft var1, TextureTarget var2, boolean var3) {
      RenderTarget var4 = var1.getMainRenderTarget();
      var2.clear(Minecraft.ON_OSX);
      var2.bindWrite(true);
      Matrix4f var5 = RenderSystem.getProjectionMatrix();
      VertexSorting var6 = RenderSystem.getVertexSorting();
      PoseStack var7 = RenderSystem.getModelViewStack();

      try {
         RenderSystem.setProjectionMatrix(this.ortho, VertexSorting.ORTHOGRAPHIC_Z);
         var7.pushPose();
         var7.setIdentity();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.enableDepthTest();
         RenderSystem.depthFunc(515);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         FogRenderer.setupNoFog();
         if (var3) {
            if (this.pickType == null) {
               this.pickType = GunSkinRender.pickTypeFor(this.pickId);
            }

            GunSkinRender.setPick(this.pickType);
         } else {
            Lighting.setupForEntityInInventory();
         }

         PoseStack var8 = new PoseStack();
         float var9 = Math.min(this.w, this.h) * 0.42F * this.zoom;
         var8.translate(this.w / 2.0F + this.offX, this.h / 2.0F + this.offY, 0.0F);
         var8.scale(var9, -var9, var9);
         if (this.laid) {
            var8.mulPose(Axis.ZP.rotationDegrees(90.0F));
         }

         var8.mulPose(Axis.XP.rotationDegrees(this.pitch));
         var8.mulPose(Axis.YP.rotationDegrees(this.yaw));
         if (this.roll180) {
            var8.mulPose(Axis.ZP.rotationDegrees(180.0F));
         }

         var8.translate(-this.pivX, -this.pivY, -this.pivZ);
         markGuiRender();
         BufferSource var10 = var1.renderBuffers().bufferSource();
         if (this.models != null) {
            var8.translate(-0.5F, -0.5F, -0.5F);
            VertexConsumer var17 = var10.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));

            for (ResourceLocation var13 : this.models) {
               var1.getItemRenderer().renderModelLists(var1.getModelManager().getModel(var13), ItemStack.EMPTY, 15728880, OverlayTexture.NO_OVERLAY, var8, var17);
            }
         } else {
            BlockEntityWithoutLevelRenderer var11 = IClientItemExtensions.of(this.stack.getItem()).getCustomRenderer();
            if (var11 != null) {
               var11.renderByItem(this.stack, ItemDisplayContext.FIXED, var8, var10, 15728880, OverlayTexture.NO_OVERLAY);
            } else if (!this.stack.isEmpty()) {
               var1.getItemRenderer()
                  .renderStatic(
                     this.stack,
                     this.stack.getItem() instanceof FLPVKnifeItem ? ItemDisplayContext.NONE : ItemDisplayContext.FIXED,
                     15728880,
                     OverlayTexture.NO_OVERLAY,
                     var8,
                     var10,
                     var1.level,
                     0
                  );
            }
         }

         var10.endBatch();
      } finally {
         GunSkinRender.setPick(null);
         Lighting.setupFor3DItems();
         var7.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setProjectionMatrix(var5, var6);
         var4.bindWrite(true);
      }

      if (!var3) {
         var2.setFilterMode(9729);
      }
   }

   private static void markGuiRender() {
      try {
         RenderDistance.class.getMethod("markGuiRenderTimestamp").invoke(null);
      } catch (Throwable var1) {
      }
   }

   private int[] readBox() {
      if (this.pickBuf == null) {
         this.pickBuf = MemoryUtil.memAlloc(this.w * this.h * 4).order(ByteOrder.nativeOrder());
         this.raw = new int[this.w * this.h];
      }

      int var1 = this.w;
      int var2 = this.h;
      int var3 = -1;
      int var4 = -1;

      try {
         this.pick.bindWrite(false);
         GL11.glPixelStorei(3333, 1);
         this.pickBuf.clear();
         GL11.glReadPixels(0, 0, this.w, this.h, 6408, 5121, this.pickBuf);
         this.pickBuf.asIntBuffer().get(0, this.raw);

         for (int var5 = 0; var5 < this.h; var5++) {
            int var6 = this.h - 1 - var5;
            int var7 = var5 * this.w;

            for (int var8 = 0; var8 < this.w; var8++) {
               if (this.raw[var7 + var8] >>> 24 >= 40) {
                  if (var8 < var1) {
                     var1 = var8;
                  }

                  if (var8 > var3) {
                     var3 = var8;
                  }

                  if (var6 < var2) {
                     var2 = var6;
                  }

                  if (var6 > var4) {
                     var4 = var6;
                  }
               }
            }
         }
      } finally {
         Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
      }

      return new int[]{var1, var2, var3 + 1, var4 + 1};
   }

   private int[] readPick() {
      if (this.pickBuf == null) {
         this.pickBuf = MemoryUtil.memAlloc(this.w * this.h * 4).order(ByteOrder.nativeOrder());
         this.raw = new int[this.w * this.h];
      }

      int var1 = this.w;
      int var2 = this.h;
      int var3 = -1;
      int var4 = -1;

      try {
         this.pick.bindWrite(false);
         GL11.glPixelStorei(3333, 1);
         this.pickBuf.clear();
         GL11.glReadPixels(0, 0, this.w, this.h, 6408, 5121, this.pickBuf);
         IntBuffer var5 = this.pickBuf.asIntBuffer();
         var5.get(0, this.raw);

         for (int var6 = 0; var6 < this.h; var6++) {
            int var7 = this.h - 1 - var6;
            int var8 = var6 * this.w;
            int var9 = var7 * this.w;

            for (int var10 = 0; var10 < this.w; var10++) {
               int var11 = this.raw[var8 + var10];
               if (var11 >>> 24 < 200) {
                  this.pickMap[var9 + var10] = -1;
               } else {
                  int var12 = var11 & 0xFF;
                  int var13 = var11 >> 8 & 0xFF;
                  int var14 = var11 >> 16 & 0xFF;
                  int var15 = var12 | (var14 & 7) << 8;
                  int var16 = var13 | (var14 >> 3 & 7) << 8;
                  if (var15 < this.texW && var16 < this.texH) {
                     this.pickMap[var9 + var10] = var15 | var16 << 16;
                     if (var10 < var1) {
                        var1 = var10;
                     }

                     if (var10 > var3) {
                        var3 = var10;
                     }

                     if (var7 < var2) {
                        var2 = var7;
                     }

                     if (var7 > var4) {
                        var4 = var7;
                     }
                  } else {
                     this.pickMap[var9 + var10] = -1;
                  }
               }
            }
         }
      } finally {
         Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
      }

      this.pickFresh = true;
      return new int[]{var1, var2, var3 + 1, var4 + 1};
   }
}
