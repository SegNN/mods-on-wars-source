package com.flpv.inbound.client.render;

import com.flpv.inbound.Inbound;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class FarModels {
   public static final double TILE_RADIUS = 0.6;
   public static final double DOT_BELOW = 2.0;
   public static final double MODEL_FROM = 3.0;
   public static final double COARSE_BELOW = 40.0;
   public static final double FULL_ABOVE = 48.0;
   static final int ATLAS = 1024;
   static final int SUPERSAMPLE = 4;
   static final int MIN_TILE = 8;
   static final int MAX_TILE = 504;
   static final int MIP_LEVELS = 2;
   static final int PAD = 4;
   public static final int RIGHT = 0;
   public static final int UP = 3;
   public static final int HALF = 6;
   public static final int U0 = 7;
   public static final int V0 = 8;
   public static final int U1 = 9;
   public static final int V1 = 10;
   public static final int OUT = 11;
   private static final WeaponModels.Mesh[] MESHES = WeaponModels.Mesh.values();
   private static final Matrix4f IDENTITY = new Matrix4f();
   @Nullable
   private static ShaderInstance shader;
   @Nullable
   private TextureTarget atlas;
   private final VertexBuffer[] meshes = new VertexBuffer[2 * MESHES.length];
   private final QuadMesh[] uploaded = new QuadMesh[2 * MESHES.length];
   private final List<FarModels.Tile> tiles = new ArrayList<>();
   private int count;
   private int shelfX;
   private int shelfY;
   private int shelfH;
   private final List<FarModels.Part> parts = new ArrayList<>();
   private int partCount;
   @Nullable
   private FarModels.Tile current;
   private final WeaponModels.Parts record = this::record;
   private final PoseStack poses = new PoseStack();
   private final Quaternionf rotation = new Quaternionf();
   private final int[] viewport = new int[4];
   private final ByteBuffer colorWrite = BufferUtils.createByteBuffer(4);
   private final Runnable clearAndDraw = () -> {
      clear(this.rowsUsed());
      this.draw();
   };
   private final Runnable warm = () -> {
      clear(1024);
      this.draw();
      clear(1024);
   };

   public static void registerShaders(RegisterShadersEvent var0) {
      try {
         var0.registerShader(new ShaderInstance(var0.getResourceProvider(), Inbound.id("far_model"), DefaultVertexFormat.NEW_ENTITY), var0x -> shader = var0x);
      } catch (IOException var2) {
         shader = null;
         Inbound.LOG.error("Far model shader failed to load: distant projectiles will be dots", var2);
      }
   }

   public void begin() {
      this.count = 0;
      this.shelfX = this.shelfY = this.shelfH = 0;
   }

   public int count() {
      return this.count;
   }

   public boolean add(
      WeaponModels.Look var1, ProjectilePose var2, double var3, double var5, double var7, double var9, double var11, Vector3f var13, float[] var14
   ) {
      if (shader == null) {
         return false;
      } else {
         double var15 = Math.sqrt(var3 * var3 + var5 * var5 + var7 * var7);
         double var17 = 0.6 * var9;
         if (var15 < 2.0 * var17) {
            return false;
         } else {
            double var19 = var3 / var15;
            double var21 = var5 / var15;
            double var23 = var7 / var15;
            double var25 = var21 * var13.z() - var23 * var13.y();
            double var27 = var23 * var13.x() - var19 * var13.z();
            double var29 = var19 * var13.y() - var21 * var13.x();
            double var31 = Math.sqrt(var25 * var25 + var27 * var27 + var29 * var29);
            if (var31 < 0.001) {
               return false;
            } else {
               var25 /= var31;
               var27 /= var31;
               var29 /= var31;
               double var33 = var27 * var23 - var29 * var21;
               double var35 = var29 * var19 - var25 * var23;
               double var37 = var25 * var21 - var27 * var19;
               double var39 = var17 / Math.sqrt(var15 * var15 - var17 * var17);
               int var41 = tileSize(var39, var11);
               int var42 = var41 + 8;
               if (this.shelfX + var42 > 1024) {
                  this.shelfY = this.shelfY + this.shelfH;
                  this.shelfX = this.shelfH = 0;
               }

               if (this.shelfY + var42 > 1024) {
                  return false;
               } else {
                  FarModels.Tile var43 = this.tile();
                  var43.look = var1;
                  var43.pose.copy(var2);
                  var43.place(this.shelfX + 4 + var41 / 2, this.shelfY + 4 + var41 / 2, var41, (float)var15, (float)var17, (float)var39);
                  this.shelfX += var42;
                  this.shelfH = Math.max(this.shelfH, var42);
                  var43.view
                     .set(
                        (float)var25,
                        (float)var33,
                        (float)var19,
                        0.0F,
                        (float)var27,
                        (float)var35,
                        (float)var21,
                        0.0F,
                        (float)var29,
                        (float)var37,
                        (float)var23,
                        0.0F,
                        0.0F,
                        0.0F,
                        (float)var15,
                        1.0F
                     );
                  var14[0] = (float)var25;
                  var14[1] = (float)var27;
                  var14[2] = (float)var29;
                  var14[3] = (float)var33;
                  var14[4] = (float)var35;
                  var14[5] = (float)var37;
                  var14[6] = (float)(var15 * var39);
                  var14[7] = (var43.x - var41 / 2) / 1024.0F;
                  var14[8] = (var43.y - var41 / 2) / 1024.0F;
                  var14[9] = (var43.x + var41 / 2) / 1024.0F;
                  var14[10] = (var43.y + var41 / 2) / 1024.0F;
                  return true;
               }
            }
         }
      }
   }

   private FarModels.Tile tile() {
      if (this.count == this.tiles.size()) {
         this.tiles.add(new FarModels.Tile());
      }

      return this.tiles.get(this.count++);
   }

   static int tileSize(double var0, double var2) {
      int var4 = (int)Math.ceil(8.0 * var0 / var2);
      return Mth.clamp(var4 + 3 & -4, 8, 504);
   }

   public int texture() {
      return this.atlas == null ? 0 : this.atlas.getColorTextureId();
   }

   public void warmup() {
      if (shader != null) {
         this.begin();
         FarModels.Tile var1 = this.tile();
         var1.place(8, 8, 8, 10.0F, 1.0F, 0.1F);
         var1.view.identity().setTranslation(0.0F, 0.0F, 10.0F);
         this.current = var1;
         this.poses.last().pose().set(var1.view);
         this.poses.last().normal().identity();

         for (WeaponModels.Mesh var5 : MESHES) {
            this.record(var5, this.poses, false, 1.0F);
            if (var5.lod) {
               this.record(var5, this.poses, true, 1.0F);
            }
         }

         this.current = null;
         this.count = 0;
         this.withAtlasBound(this.warm);
      }
   }

   public void render() {
      if (this.count != 0 && shader != null) {
         for (int var1 = 0; var1 < this.count; var1++) {
            FarModels.Tile var2 = this.tiles.get(var1);
            this.current = var2;
            Pose var3 = this.poses.last();
            var3.pose().set(var2.view);
            var3.normal().identity();
            this.poses.pushPose();
            this.poses.mulPose(var2.pose.rotation(this.rotation));
            var2.look.render(var2.pose, this.poses, this.record);
            this.poses.popPose();
            var2.look = null;
         }

         this.current = null;
         this.withAtlasBound(this.clearAndDraw);
      }
   }

   private void record(WeaponModels.Mesh var1, PoseStack var2, boolean var3, float var4) {
      VertexBuffer var5 = this.buffer(var1, var3);
      if (var5 != null) {
         if (this.partCount == this.parts.size()) {
            this.parts.add(new FarModels.Part());
         }

         FarModels.Part var6 = this.parts.get(this.partCount++);
         var6.mesh = var1;
         var6.buffer = var5;
         var6.tile = this.current;
         var6.pose.set(var2.last().pose());
         var6.normal.set(var2.last().normal());
         var6.alpha = var4;
      }
   }

   @Nullable
   private VertexBuffer buffer(WeaponModels.Mesh var1, boolean var2) {
      int var3 = 2 * var1.ordinal() + (var2 && var1.lod ? 1 : 0);
      QuadMesh var4 = var1.mesh(var2);
      if (this.uploaded[var3] != var4) {
         this.uploaded[var3] = var4;
         RenderedBuffer var5 = var4.bake(15728640);
         if (var5 == null) {
            if (this.meshes[var3] != null) {
               this.meshes[var3].close();
            }

            this.meshes[var3] = null;
         } else {
            if (this.meshes[var3] == null) {
               this.meshes[var3] = new VertexBuffer(Usage.STATIC);
            }

            this.meshes[var3].bind();
            this.meshes[var3].upload(var5);
            VertexBuffer.unbind();
         }
      }

      return this.meshes[var3];
   }

   private void withAtlasBound(Runnable var1) {
      int var2 = GlStateManager.getBoundFramebuffer();
      int var3 = GlStateManager._getInteger(36010);
      GL11.glGetIntegerv(2978, this.viewport);
      boolean var4 = GL11.glGetBoolean(2930);
      GL11.glGetBooleanv(3107, this.colorWrite);

      try {
         if (this.atlas == null) {
            this.create();
         }

         this.atlas.bindWrite(false);
         GlStateManager._viewport(0, 0, 1024, 1024);
         var1.run();
         RenderSystem.activeTexture(33984);
         RenderSystem.bindTexture(this.atlas.getColorTextureId());
         GL30.glGenerateMipmap(3553);
      } finally {
         this.partCount = 0;
         RenderSystem.depthMask(var4);
         RenderSystem.colorMask(this.colorWrite.get(0) != 0, this.colorWrite.get(1) != 0, this.colorWrite.get(2) != 0, this.colorWrite.get(3) != 0);
         GlStateManager._glBindFramebuffer(36008, var3);
         GlStateManager._glBindFramebuffer(36009, var2);
         GlStateManager._viewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
      }
   }

   private void create() {
      TextureTarget var1 = new TextureTarget(1024, 1024, true, Minecraft.ON_OSX);
      RenderSystem.bindTexture(var1.getColorTextureId());
      GlStateManager._texParameter(3553, 10241, 9987);
      GlStateManager._texParameter(3553, 10240, 9729);
      GlStateManager._texParameter(3553, 33085, 2);
      this.atlas = var1;
   }

   private int rowsUsed() {
      return Math.max(4, Math.min(1024, this.shelfY + this.shelfH));
   }

   private static void clear(int var0) {
      RenderSystem.colorMask(true, true, true, true);
      RenderSystem.depthMask(true);
      RenderSystem.enableScissor(0, 0, 1024, var0);
      GlStateManager._clearColor(0.0F, 0.0F, 0.0F, 0.0F);
      GlStateManager._clearDepth(1.0);
      GlStateManager._clear(16640, Minecraft.ON_OSX);
      RenderSystem.disableScissor();
   }

   private void draw() {
      ShaderInstance var1 = shader;
      if (var1 != null && this.partCount != 0) {
         Minecraft var2 = Minecraft.getInstance();
         ClientLevel var3 = var2.level;
         if (var3 != null && var3.effects().constantAmbientLight()) {
            Lighting.setupNetherLevel(IDENTITY);
         } else {
            Lighting.setupLevel(IDENTITY);
         }

         var2.gameRenderer.lightTexture().turnOnLightLayer();
         RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
         RenderSystem.disableCull();
         RenderSystem.enableDepthTest();
         RenderSystem.depthFunc(515);
         RenderSystem.disableBlend();
         RenderSystem.depthMask(true);
         ShaderDefaults.apply(var1, Mode.QUADS, IDENTITY, IDENTITY, var2.getWindow());
         ShaderDefaults.bind(var1);
         Uniform var4 = var1.getUniform("NormalMat");
         this.pass(var1, var4, false);
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
         RenderSystem.depthMask(false);
         this.pass(var1, var4, true);
         var1.clear();
         VertexBuffer.unbind();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
         RenderSystem.enableCull();
         var2.gameRenderer.lightTexture().turnOffLightLayer();
      }
   }

   private void pass(ShaderInstance var1, @Nullable Uniform var2, boolean var3) {
      FarModels.Tile var4 = null;

      for (int var5 = 0; var5 < this.partCount; var5++) {
         FarModels.Part var6 = this.parts.get(var5);
         if (var6.mesh.translucent == var3) {
            if (var6.tile != var4) {
               var4 = var6.tile;
               uniform(var1.PROJECTION_MATRIX, var4.projection);
            }

            uniform(var1.MODEL_VIEW_MATRIX, var6.pose);
            if (var2 != null) {
               var2.set(var6.normal);
               var2.upload();
            }

            if (var1.COLOR_MODULATOR != null) {
               var1.COLOR_MODULATOR.set(1.0F, 1.0F, 1.0F, var6.alpha);
               var1.COLOR_MODULATOR.upload();
            }

            var6.buffer.bind();
            var6.buffer.draw();
         }
      }
   }

   private static void uniform(@Nullable Uniform var0, Matrix4f var1) {
      if (var0 != null) {
         var0.set(var1);
         var0.upload();
      }
   }

   private static final class Part {
      @Nullable
      WeaponModels.Mesh mesh;
      @Nullable
      VertexBuffer buffer;
      @Nullable
      FarModels.Tile tile;
      final Matrix4f pose = new Matrix4f();
      final Matrix3f normal = new Matrix3f();
      float alpha;
   }

   static final class Tile {
      final ProjectilePose pose = new ProjectilePose();
      @Nullable
      WeaponModels.Look look;
      final Matrix4f view = new Matrix4f();
      final Matrix4f projection = new Matrix4f();
      int x;
      int y;
      int size;

      void place(int var1, int var2, int var3, float var4, float var5, float var6) {
         this.x = var1;
         this.y = var2;
         this.size = var3;
         float var7 = var3 / 1024.0F / var6;
         float var8 = 2.0F * var1 / 1024.0F - 1.0F;
         float var9 = 2.0F * var2 / 1024.0F - 1.0F;
         float var10 = var4 - var5;
         float var11 = var4 + var5;
         this.projection
            .set(
               var7,
               0.0F,
               0.0F,
               0.0F,
               0.0F,
               var7,
               0.0F,
               0.0F,
               var8,
               var9,
               (var11 + var10) / (var11 - var10),
               1.0F,
               0.0F,
               0.0F,
               -2.0F * var11 * var10 / (var11 - var10),
               0.0F
            );
      }
   }
}
