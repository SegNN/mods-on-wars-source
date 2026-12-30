package com.flpv.client.look;

import com.flpv.FLPV;
import com.flpv.client.SoftTex;
import com.flpv.client.diag.ClientFaults;
import com.flpv.client.view.DollOnFoot;
import com.flpv.kit.client.KitBodyRender;
import com.flpv.look.LookAccessories;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class LockerScene {
   public static final float MAN_X = -1.55F;
   public static final float MAN_Z = 0.25F;
   public static final LockerScene.Cam HOME = new LockerScene.Cam(-0.16F, 1.09F, 0.0F, 2.564F, 24.5F, 2.23F, 0.0F);
   private static final float WIDE = 1.7777778F;
   private static LockerScene shared;
   private final Map<String, List<LockerScene.Batch>> groups = new HashMap<>();
   private boolean ok;
   private float full = 2.0F;
   public float ax;
   public float ay;
   public float az;
   public float w;
   public float h;
   public float d;
   public float door;
   public float[][] masks = new float[0][];
   public float[][] patches = new float[0][];
   public float[][] tins = new float[0][];
   public float[][] hang = new float[0][];
   public float[][] maskLight = new float[0][];
   public float[][] patchLight = new float[0][];
   public float[][] tinLight = new float[0][];
   public float[][] lidLight = new float[0][];
   private float[] mirrorLight = new float[]{1.0F, 1.0F, 1.0F};
   private float openAngle = 38.0F;
   public float open = 1.0F;
   public float openRight = 1.0F;
   public float lamp = 1.0F;
   public float manLamp = 1.0F;
   public float fade = 1.0F;
   public final float[] sway = new float[8];
   public final float[] pull = new float[8];
   private final Matrix4f view = new Matrix4f();
   private final Matrix4f proj = new Matrix4f();
   private final Matrix4f all = new Matrix4f();
   private final Matrix4f left = new Matrix4f();
   private final Matrix4f right = new Matrix4f();
   private float guiW = 1.0F;
   private float guiH = 1.0F;
   private float aspect = 1.7777778F;
   private TextureTarget picture;
   private TextureTarget glass;
   private int glassAge;
   public static LockerScene.Cam handCam;
   public static float handYaw;
   private float finest = 2.0F;
   private boolean soft;

   private LockerScene() {
      try {
         ResourceManager var1 = Minecraft.getInstance().getResourceManager();

         try (InputStreamReader var2 = new InputStreamReader(var1.open(new ResourceLocation("flpv", "locker/room.json")), StandardCharsets.UTF_8)) {
            JsonObject var3 = JsonParser.parseReader(var2).getAsJsonObject();
            this.full = var3.get("full").getAsFloat();
            this.openAngle = var3.get("open").getAsFloat();
            this.door = var3.get("door").getAsFloat();
            float[] var4 = row(var3.get("at"));
            float[] var5 = row(var3.get("size"));
            this.ax = var4[0];
            this.ay = var4[1];
            this.az = var4[2];
            this.w = var5[0];
            this.h = var5[1];
            this.d = var5[2];
            this.masks = rows(var3.getAsJsonArray("masks"));
            this.patches = rows(var3.getAsJsonArray("patches"));
            this.tins = rows(var3.getAsJsonArray("tins"));
            this.hang = rows(var3.getAsJsonArray("hang"));
            if (this.hang.length > 0) {
               this.hang[0][0] = this.hang[0][0] + 0.03F;
            }

            JsonObject var6 = var3.getAsJsonObject("light");
            this.maskLight = rows(var6.getAsJsonArray("mask"));
            this.patchLight = rows(var6.getAsJsonArray("patch"));
            this.tinLight = rows(var6.getAsJsonArray("tin"));
            this.lidLight = rows(var6.getAsJsonArray("lid"));
            this.mirrorLight = row(var6.get("mirror"));
         }

         try (DataInputStream var15 = new DataInputStream(new BufferedInputStream(var1.open(new ResourceLocation("flpv", "locker/room.bin")), 65536))) {
            if (var15.readInt() != 1280004657) {
               throw new IOException("not a room");
            }

            for (int var16 = var15.readUnsignedByte(); var16 > 0; var16--) {
               List var17 = this.groups.computeIfAbsent(var15.readUTF(), var0 -> new ArrayList<>());

               for (int var18 = var15.readUnsignedByte(); var18 > 0; var18--) {
                  ResourceLocation var19 = new ResourceLocation(var15.readUTF());
                  int var7 = var15.readInt() * 4;
                  BufferBuilder var8 = new BufferBuilder(Math.max(256, var7 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize()));
                  var8.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

                  for (int var9 = 0; var9 < var7; var9++) {
                     var8.vertex(var15.readFloat(), var15.readFloat(), var15.readFloat())
                        .uv(var15.readFloat(), var15.readFloat())
                        .color(var15.readUnsignedByte(), var15.readUnsignedByte(), var15.readUnsignedByte(), 255)
                        .endVertex();
                  }

                  VertexBuffer var20 = new VertexBuffer(Usage.STATIC);
                  var20.bind();
                  var20.upload(var8.end());
                  VertexBuffer.unbind();
                  var17.add(new LockerScene.Batch(var19, var20));
               }
            }
         }

         this.ok = true;
      } catch (Throwable var14) {
         FLPV.LOGGER.warn("[FLPV] wardrobe room: {}", var14.toString());
      }

      this.doors();
   }

   private static float[] row(JsonElement var0) {
      JsonArray var1 = var0.getAsJsonArray();
      float[] var2 = new float[var1.size()];

      for (int var3 = 0; var3 < var2.length; var3++) {
         var2[var3] = var1.get(var3).getAsFloat();
      }

      return var2;
   }

   private static float[][] rows(JsonArray var0) {
      float[][] var1 = new float[var0.size()][];

      for (int var2 = 0; var2 < var1.length; var2++) {
         var1[var2] = row(var0.get(var2));
      }

      return var1;
   }

   public static LockerScene get() {
      if (shared == null) {
         shared = new LockerScene();
      }

      return shared;
   }

   public static void release() {
      LockerScene var0 = shared;
      if (var0 != null) {
         if (var0.picture != null) {
            var0.picture.destroyBuffers();
         }

         if (var0.glass != null) {
            var0.glass.destroyBuffers();
         }

         var0.picture = var0.glass = null;
         var0.glassAge = 0;
         var0.open = var0.openRight = var0.lamp = var0.manLamp = var0.fade = 1.0F;
         Arrays.fill(var0.sway, 0.0F);
         Arrays.fill(var0.pull, 0.0F);
         var0.soft = false;
         if (!var0.ok) {
            shared = null;
         } else {
            var0.doors();
         }
      }
   }

   private void picture(int var1, int var2) {
      while (true) {
         float var3 = Math.min(this.finest, Mth.clamp(4096.0F / var1, 0.5F, 2.0F));
         int var4 = Math.max(1, Math.round(var1 * var3));
         int var5 = Math.max(1, Math.round(var2 * var3));

         try {
            if (this.picture == null) {
               this.picture = new TextureTarget(var4, var5, true, Minecraft.ON_OSX);
               this.picture.setClearColor(0.05F, 0.05F, 0.05F, 1.0F);
            } else if (this.picture.width != var4 || this.picture.height != var5) {
               this.picture.resize(var4, var5, Minecraft.ON_OSX);
            }

            return;
         } catch (RuntimeException var7) {
            ClientFaults.caught("locker.picture", var7);
            this.picture = null;
            if (this.finest <= 0.5F) {
               throw var7;
            }

            this.finest = this.finest > 1.0F ? 1.0F : 0.5F;
         }
      }
   }

   private void doors() {
      this.left.translation(this.ax, this.ay, this.az).rotateY((180.0F + (this.openAngle - 180.0F) * this.open) * (float) (Math.PI / 180.0));
      this.right.translation(this.ax + this.w, this.ay, this.az).rotateY(-(180.0F + (this.openAngle - 180.0F) * this.openRight) * (float) (Math.PI / 180.0));
   }

   public void look(LockerScene.Cam var1, float var2, float var3) {
      this.guiW = var2;
      this.guiH = var3;
      this.aspect = var2 / Math.max(1.0F, var3);
      float var4 = var1.height * Math.max(1.0F, 1.7777778F / this.aspect);
      float var5 = var4 / 2.0F / (float)Math.tan(var1.fov * (float) (Math.PI / 180.0) / 2.0F);
      float var6 = var1.pitch * (float) (Math.PI / 180.0);
      float var7 = var1.yaw * (float) (Math.PI / 180.0);
      float var8 = var1.x + var5 * Mth.cos(var6) * Mth.sin(var7);
      float var9 = var1.y + var5 * Mth.sin(var6);
      float var10 = var1.z + var5 * Mth.cos(var6) * Mth.cos(var7);
      this.view.setLookAt(var8, var9, var10, var1.x, var1.y, var1.z, 0.0F, 1.0F, 0.0F);
      this.proj.setPerspective(var1.fov * (float) (Math.PI / 180.0), this.aspect, 0.1F, 70.0F);
      this.proj.mul(this.view, this.all);
      this.doors();
   }

   public static LockerScene.Cam kitCam(float var0, float var1, float var2, float var3, float var4, float var5) {
      float var6 = Math.max(1.0F, 1.7777778F / (var0 / Math.max(1.0F, var1)));
      return new LockerScene.Cam(
         -1.55F + (var0 / 2.0F - var2) / var4,
         (var3 - var1 / 2.0F) / var4 / Mth.cos(var5 * (float) (Math.PI / 180.0)),
         0.25F,
         var1 / var4 / var6,
         9.0F,
         var5,
         0.0F
      );
   }

   public Matrix4f leftDoor() {
      return this.left;
   }

   public Matrix4f rightDoor() {
      return this.right;
   }

   public Vector3f body(float var1, float var2, float var3) {
      return new Vector3f(this.ax + var1, this.ay + var2, this.az + var3);
   }

   public float[] at(Vector3f var1) {
      Vector4f var2 = this.all.transform(new Vector4f(var1, 1.0F));
      float var3 = 1.0F / Math.max(0.01F, var2.w);
      return new float[]{(var2.x * var3 * 0.5F + 0.5F) * this.guiW, (0.5F - var2.y * var3 * 0.5F) * this.guiH, var2.w};
   }

   public float[] at(Matrix4f var1, float var2, float var3, float var4) {
      return this.at(var1.transformPosition(new Vector3f(var2, var3, var4)));
   }

   public void draw(GuiGraphics var1, LockerScene.Man var2, LockerScene.Things var3) {
      var1.flush();
      Minecraft var4 = Minecraft.getInstance();
      int var5 = var4.getWindow().getWidth();
      int var6 = var4.getWindow().getHeight();
      if (this.ok && var5 >= 1 && var6 >= 1) {
         Matrix4f var7 = RenderSystem.getProjectionMatrix();
         VertexSorting var8 = RenderSystem.getVertexSorting();
         PoseStack var9 = RenderSystem.getModelViewStack();
         var9.pushPose();

         try {
            if (var2 != null && this.open > 0.4F && (this.glass == null || this.glassAge++ % 2 == 0)) {
               LockerGuard.draw("locker.mirror", null, () -> this.mirror(var2), null);
            }

            this.picture(var5, var6);
            RenderSystem.colorMask(true, true, true, true);
            this.picture.clear(Minecraft.ON_OSX);
            this.picture.bindWrite(true);
            RenderSystem.colorMask(true, true, true, false);
            RenderSystem.setProjectionMatrix(this.proj, VertexSorting.DISTANCE_TO_ORIGIN);
            space(this.view);
            state();
            float var10 = 0.3F + 0.7F * Mth.clamp(this.open * 1.4F - 0.3F, 0.0F, 1.0F);
            float var11 = 1.0F + 1.5F * (1.0F - Mth.clamp(this.open, 0.0F, 1.0F));
            this.group("room", this.view, 1.0F);
            this.group("body", new Matrix4f(this.view).translate(this.ax, this.ay, this.az), var10);
            this.group("door_l", new Matrix4f(this.view).mul(this.left), var11);
            this.group("door_r", new Matrix4f(this.view).mul(this.right), var11);
            float var12 = 1.0F - Mth.clamp(this.open, 0.0F, 1.0F);

            for (int var13 = 0; var13 < this.hang.length; var13++) {
               float var14 = var13 < this.pull.length ? this.pull[var13] : 0.0F;
               this.group(
                  "hang" + var13,
                  new Matrix4f(this.view)
                     .translate(this.hang[var13][0], this.hang[var13][1], this.hang[var13][2] - 0.05F * var12 + 0.1F * var14)
                     .rotateX(var13 < this.sway.length ? this.sway[var13] : 0.0F)
                     .scale(1.0F, 1.0F, 1.0F - 0.38F * var12),
                  var10 * (1.0F + 0.35F * var14)
               );
            }

            if (this.glass != null && this.open > 0.4F) {
               RenderSystem.setShaderTexture(0, this.glass.getColorTextureId());
               float var22 = this.lamp * Mth.clamp((this.mirrorLight[0] + this.mirrorLight[1] + this.mirrorLight[2]) / 3.0F * 1.15F, 0.3F, 1.0F);
               this.face(this.right, 0.1F, 0.95F, 0.58F, 1.95F, 0.0126F, 1.0F, 1.0F, 0.0F, 0.0F, var22, var22, var22, 1.0F);
               RenderSystem.enableBlend();
               RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
               RenderSystem.setShaderTexture(0, tex("white"));
               float var25 = (float)(Util.getMillis() % 9000L) / 9000.0F;
               float var15 = var25 * 3.0F - 0.6F;
               this.gleam(var15, 0.1F, 0.1F * this.lamp);
               this.gleam(var15 + 0.17F, 0.04F, 0.07F * this.lamp);
               RenderSystem.defaultBlendFunc();
            }

            Runnable var23 = () -> {
               this.picture.bindWrite(true);
               RenderSystem.colorMask(true, true, true, false);
               this.soft = false;
               space(this.view);
               state();
            };
            if (var3 != null) {
               LockerGuard.draw("locker.things", null, () -> var3.draw(this), var23);
            }

            if (var2 != null) {
               LockerGuard.draw("locker.person", null, () -> this.person(var2, this.view, -1.55F, 0.25F), var23);
            }

            this.dust();
         } finally {
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            Lighting.setupFor3DItems();
            var9.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(var7, var8);
            var4.getMainRenderTarget().bindWrite(true);
         }

         this.picture.setFilterMode(9729);
         RenderSystem.disableDepthTest();
         if (this.fade < 0.999F) {
            RenderSystem.enableBlend();
         } else {
            RenderSystem.disableBlend();
         }

         RenderSystem.defaultBlendFunc();
         RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
         RenderSystem.setShaderTexture(0, this.picture.getColorTextureId());
         Matrix4f var19 = var1.pose().last().pose();
         BufferBuilder var20 = Tesselator.getInstance().getBuilder();
         var20.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
         var20.vertex(var19, 0.0F, this.guiH, 0.0F).uv(0.0F, 0.0F).color(1.0F, 1.0F, 1.0F, this.fade).endVertex();
         var20.vertex(var19, this.guiW, this.guiH, 0.0F).uv(1.0F, 0.0F).color(1.0F, 1.0F, 1.0F, this.fade).endVertex();
         var20.vertex(var19, this.guiW, 0.0F, 0.0F).uv(1.0F, 1.0F).color(1.0F, 1.0F, 1.0F, this.fade).endVertex();
         var20.vertex(var19, 0.0F, 0.0F, 0.0F).uv(0.0F, 1.0F).color(1.0F, 1.0F, 1.0F, this.fade).endVertex();
         BufferUploader.drawWithShader(var20.end());
         RenderSystem.enableBlend();
         RenderSystem.enableDepthTest();
         int var21 = (int)Math.ceil(this.guiW);
         int var24 = (int)Math.ceil(this.guiH);
         var1.fillGradient(0, 0, var21, var24 / 6, this.alpha(-1073149688), 592136);
         var1.fillGradient(0, var24 - var24 / 5, var21, var24, 592136, this.alpha(-1878456056));
         var1.flush();
      } else {
         var1.fill(0, 0, (int)this.guiW + 1, (int)this.guiH + 1, this.alpha(-15461101));
      }
   }

   private int alpha(int var1) {
      return Math.round((var1 >>> 24) * Mth.clamp(this.fade, 0.0F, 1.0F)) << 24 | var1 & 16777215;
   }

   private static void space(Matrix4f var0) {
      PoseStack var1 = RenderSystem.getModelViewStack();
      var1.setIdentity();
      var1.mulPoseMatrix(var0);
      RenderSystem.applyModelViewMatrix();
   }

   private static void state() {
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.enableDepthTest();
      RenderSystem.depthFunc(515);
      RenderSystem.depthMask(true);
      RenderSystem.disableBlend();
      RenderSystem.disableCull();
      FogRenderer.setupNoFog();
   }

   private void group(String var1, Matrix4f var2, float var3) {
      float var4 = var3 * this.lamp * this.full;
      RenderSystem.setShaderColor(var4, var4, var4, 1.0F);

      for (LockerScene.Batch var6 : this.groups.getOrDefault(var1, List.of())) {
         RenderSystem.setShaderTexture(0, var6.tex);
         var6.mesh.bind();
         var6.mesh.drawWithShader(var2, this.proj, GameRenderer.getPositionTexColorShader());
      }

      VertexBuffer.unbind();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   public static ResourceLocation tex(String var0) {
      return new ResourceLocation("flpv", "textures/gui/locker/" + var0 + ".png");
   }

   public void face(
      Matrix4f var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14
   ) {
      float var15 = Math.max(1.0F, Math.max(var11, Math.max(var12, var13)));
      RenderSystem.setShader(this.soft ? SoftTex::get : GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderColor(var15, var15, var15, 1.0F);
      BufferBuilder var16 = Tesselator.getInstance().getBuilder();
      var16.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      var11 /= var15;
      var12 /= var15;
      var13 /= var15;
      var16.vertex(var1, var2, var5, var6).uv(var7, var8).color(var11, var12, var13, var14).endVertex();
      var16.vertex(var1, var2, var3, var6).uv(var7, var10).color(var11, var12, var13, var14).endVertex();
      var16.vertex(var1, var4, var3, var6).uv(var9, var10).color(var11, var12, var13, var14).endVertex();
      var16.vertex(var1, var4, var5, var6).uv(var9, var8).color(var11, var12, var13, var14).endVertex();
      BufferUploader.drawWithShader(var16.end());
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   public void block(Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8, float[] var9, float[] var10, float var11) {
      RenderSystem.setShaderTexture(0, tex("white"));
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderColor(2.0F, 2.0F, 2.0F, 1.0F);
      float var12 = (var8 >> 16 & 0xFF) / 510.0F * var11 * this.lamp;
      float var13 = (var8 >> 8 & 0xFF) / 510.0F * var11 * this.lamp;
      float var14 = (var8 & 0xFF) / 510.0F * var11 * this.lamp;
      BufferBuilder var15 = Tesselator.getInstance().getBuilder();
      var15.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      side(var15, var1, var2, var3, var7, var5, var3, var7, var5, var6, var7, var2, var6, var7, var12 * var9[0], var13 * var9[1], var14 * var9[2]);
      side(var15, var1, var2, var6, var7, var5, var6, var7, var5, var6, var4, var2, var6, var4, var12 * var10[0], var13 * var10[1], var14 * var10[2]);
      side(
         var15,
         var1,
         var2,
         var3,
         var4,
         var2,
         var3,
         var7,
         var2,
         var6,
         var7,
         var2,
         var6,
         var4,
         var12 * var9[0] * 0.7F,
         var13 * var9[1] * 0.7F,
         var14 * var9[2] * 0.7F
      );
      side(
         var15,
         var1,
         var5,
         var3,
         var7,
         var5,
         var3,
         var4,
         var5,
         var6,
         var4,
         var5,
         var6,
         var7,
         var12 * var9[0] * 0.55F,
         var13 * var9[1] * 0.55F,
         var14 * var9[2] * 0.55F
      );
      side(var15, var1, var2, var3, var4, var5, var3, var4, var5, var3, var7, var2, var3, var7, var12 * 0.3F, var13 * 0.3F, var14 * 0.3F);
      BufferUploader.drawWithShader(var15.end());
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private static void side(
      BufferBuilder var0,
      Matrix4f var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      float var16
   ) {
      var0.vertex(var1, var2, var3, var4).uv(0.0F, 1.0F).color(Math.min(1.0F, var14), Math.min(1.0F, var15), Math.min(1.0F, var16), 1.0F).endVertex();
      var0.vertex(var1, var5, var6, var7).uv(1.0F, 1.0F).color(Math.min(1.0F, var14), Math.min(1.0F, var15), Math.min(1.0F, var16), 1.0F).endVertex();
      var0.vertex(var1, var8, var9, var10).uv(1.0F, 0.0F).color(Math.min(1.0F, var14), Math.min(1.0F, var15), Math.min(1.0F, var16), 1.0F).endVertex();
      var0.vertex(var1, var11, var12, var13)
         .uv(0.0F, 0.0F)
         .color(Math.min(1.0F, var14), Math.min(1.0F, var15), Math.min(1.0F, var16), 1.0F)
         .endVertex();
   }

   public void glow(Matrix4f var1, float var2, float var3, float var4, float var5, float var6, int var7, float var8, boolean var9) {
      if (!(var8 <= 0.004F)) {
         RenderSystem.enableBlend();
         if (var9) {
            RenderSystem.defaultBlendFunc();
         } else {
            RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
         }

         RenderSystem.depthMask(false);
         RenderSystem.setShaderTexture(0, tex("glow"));
         this.soft = true;
         this.face(
            var1,
            var2 - var5,
            var3 - var6,
            var2 + var5,
            var3 + var6,
            var4,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            (var7 >> 16 & 0xFF) / 255.0F,
            (var7 >> 8 & 0xFF) / 255.0F,
            (var7 & 0xFF) / 255.0F,
            Math.min(1.0F, var8)
         );
         this.soft = false;
         RenderSystem.depthMask(true);
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
      }
   }

   private void gleam(float var1, float var2, float var3) {
      RenderSystem.depthMask(false);
      BufferBuilder var4 = Tesselator.getInstance().getBuilder();
      RenderSystem.setShader(SoftTex::get);
      var4.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      byte var5 = 14;

      for (int var6 = 0; var6 < var5; var6++) {
         float var7 = 0.95F + (float)var6 / var5;
         float var8 = var7 + 1.0F / var5;
         float var9 = 0.1F + (var1 - 0.35F * (var7 - 0.95F)) * 0.48F;
         float var10 = 0.1F + (var1 - 0.35F * (var8 - 0.95F)) * 0.48F;
         float var11 = var2 * 0.48F;
         float var12 = Mth.clamp(var9, 0.1F, 0.58F);
         float var13 = Mth.clamp(var9 + var11, 0.1F, 0.58F);
         float var14 = Mth.clamp(var10, 0.1F, 0.58F);
         float var15 = Mth.clamp(var10 + var11, 0.1F, 0.58F);
         var4.vertex(this.right, var14, var8, 0.0132F).uv(0.0F, 0.0F).color(1.0F, 1.0F, 1.0F, var3).endVertex();
         var4.vertex(this.right, var12, var7, 0.0132F).uv(0.0F, 1.0F).color(1.0F, 1.0F, 1.0F, var3).endVertex();
         var4.vertex(this.right, var13, var7, 0.0132F).uv(1.0F, 1.0F).color(1.0F, 1.0F, 1.0F, var3).endVertex();
         var4.vertex(this.right, var15, var8, 0.0132F).uv(1.0F, 0.0F).color(1.0F, 1.0F, 1.0F, var3).endVertex();
      }

      BufferUploader.drawWithShader(var4.end());
      RenderSystem.depthMask(true);
   }

   public void drawing(Matrix4f var1, int[] var2, float var3, float var4, float var5, float var6, float[] var7, float var8) {
      RenderSystem.setShaderTexture(0, tex("white"));
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      BufferBuilder var9 = Tesselator.getInstance().getBuilder();
      var9.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      float var10 = var6 / 16.0F;

      for (int var11 = 0; var11 < 256; var11++) {
         int var12 = var2[var11];
         if (var12 >>> 24 >= 128) {
            float var13 = var3 - var6 / 2.0F + (var11 & 15) * var10;
            float var14 = var4 + var6 / 2.0F - (var11 >> 4) * var10;
            float var15 = var8 * this.lamp / 255.0F;
            float var16 = Math.min(1.0F, (var12 >> 16 & 0xFF) * var15 * var7[0]);
            float var17 = Math.min(1.0F, (var12 >> 8 & 0xFF) * var15 * var7[1]);
            float var18 = Math.min(1.0F, (var12 & 0xFF) * var15 * var7[2]);
            var9.vertex(var1, var13, var14, var5).uv(0.0F, 0.0F).color(var16, var17, var18, 1.0F).endVertex();
            var9.vertex(var1, var13, var14 - var10, var5).uv(0.0F, 1.0F).color(var16, var17, var18, 1.0F).endVertex();
            var9.vertex(var1, var13 + var10, var14 - var10, var5).uv(1.0F, 1.0F).color(var16, var17, var18, 1.0F).endVertex();
            var9.vertex(var1, var13 + var10, var14, var5).uv(1.0F, 0.0F).color(var16, var17, var18, 1.0F).endVertex();
         }
      }

      BufferUploader.drawWithShader(var9.end());
   }

   private void dust() {
      float var1 = (float)(Util.getMillis() % 3600000L) / 1000.0F;
      RenderSystem.enableBlend();
      RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
      RenderSystem.depthMask(false);
      RenderSystem.setShaderTexture(0, tex("glow"));
      RenderSystem.setShader(SoftTex::get);
      BufferBuilder var2 = Tesselator.getInstance().getBuilder();
      var2.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

      for (int var3 = 0; var3 < 46; var3++) {
         float var4 = rnd(var3, 1);
         float var5 = rnd(var3, 2);
         float var6 = rnd(var3, 3);
         float var7 = 14.0F + 12.0F * var4;
         float var8 = (var1 / var7 + var5) % 1.0F;
         float var9 = -2.6F + 5.0F * rnd(var3, 4) + 0.22F * Mth.sin(var1 * (0.13F + 0.1F * var4) + var3);
         float var10 = 2.3F - 1.9F * var8 - 0.5F * var5 + 0.05F * Mth.sin(var1 * 0.4F + var3 * 2.0F);
         float var11 = 0.4F + 1.9F * var6;
         float var12 = 0.004F + 0.006F * var4;
         float var13 = 0.34F
            * this.lamp
            * Math.min(1.0F, Math.min(var8, 1.0F - var8) * 5.0F)
            * (0.6F + 0.4F * Mth.sin(var1 * (0.5F + var4) + var3 * 3.0F));
         var2.vertex(var9 - var12, var10 + var12, var11).uv(0.0F, 0.0F).color(1.0F, 0.95F, 0.84F, var13).endVertex();
         var2.vertex(var9 - var12, var10 - var12, var11).uv(0.0F, 1.0F).color(1.0F, 0.95F, 0.84F, var13).endVertex();
         var2.vertex(var9 + var12, var10 - var12, var11).uv(1.0F, 1.0F).color(1.0F, 0.95F, 0.84F, var13).endVertex();
         var2.vertex(var9 + var12, var10 + var12, var11).uv(1.0F, 0.0F).color(1.0F, 0.95F, 0.84F, var13).endVertex();
      }

      BufferUploader.drawWithShader(var2.end());
      RenderSystem.depthMask(true);
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }

   private static float rnd(int var0, int var1) {
      int var2 = var0 * 374761393 + var1 * 668265263;
      var2 = (var2 ^ var2 >>> 13) * 1274126177;
      return ((var2 ^ var2 >>> 16) & 65535) / 65536.0F;
   }

   public void accessory(String var1, Matrix4f var2, float var3, float[] var4, float var5) {
      LookAccessories.Accessory var6 = LookAccessories.byId(var1);
      if (var6 != null) {
         Minecraft var7 = Minecraft.getInstance();
         PoseStack var8 = new PoseStack();
         var8.mulPoseMatrix(var2);
         var8.last().normal().set(var2);
         var8.last().normal().rotateY((float) Math.PI);
         var8.last().pose().rotateY((float) Math.PI).scale(var3).translate(-0.5F, -0.272F, -0.62F);
         RenderSystem.setShaderLights(new Vector3f(-0.3F, 0.7F, 0.65F).normalize(), new Vector3f(0.25F, 0.15F, 0.95F).normalize());
         float var9 = var5 * this.lamp;
         RenderSystem.setShaderColor(var4[0] * var9, var4[1] * var9, var4[2] * var9, 1.0F);
         BufferSource var10 = var7.renderBuffers().bufferSource();
         VertexConsumer var11 = var10.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));

         for (ResourceLocation var13 : var6.models()) {
            var7.getItemRenderer().renderModelLists(var7.getModelManager().getModel(var13), ItemStack.EMPTY, 15728880, OverlayTexture.NO_OVERLAY, var8, var11);
         }

         var10.endBatch();
         state();
      }
   }

   public static Vector3f on(float var0, float var1, float var2, float var3) {
      float var4 = -var0 * (float) (Math.PI / 180.0);
      float var5 = Mth.cos(var4);
      float var6 = Mth.sin(var4);
      return new Vector3f(-1.55F + var5 * var1 + var6 * var3, var2, 0.25F - var6 * var1 + var5 * var3);
   }

   private void person(LockerScene.Man var1, Matrix4f var2, float var3, float var4) {
      Minecraft var5 = Minecraft.getInstance();
      LocalPlayer var6 = var1.player;
      float var7 = var6.yBodyRot;
      float var8 = var6.yBodyRotO;
      float var9 = var6.getYRot();
      float var10 = var6.yRotO;
      float var11 = var6.getXRot();
      float var12 = var6.xRotO;
      float var13 = var6.yHeadRot;
      float var14 = var6.yHeadRotO;
      boolean var15 = var5.options.hideGui;
      int var16 = var6.hurtTime;
      EntityRenderDispatcher var17 = var5.getEntityRenderDispatcher();

      try {
         space(new Matrix4f(var2).translate(var3, 0.0F, var4).scale(1.0F, -1.0F, 1.0F));
         var5.options.hideGui = true;
         var6.hurtTime = 0;
         float var18 = 180.0F + var1.yaw;
         var6.yBodyRot = var6.yBodyRotO = var18;
         var6.setYRot(var18);
         var6.yRotO = var18;
         var6.setXRot(var1.headPitch);
         var6.xRotO = var1.headPitch;
         var6.yHeadRot = var6.yHeadRotO = var18 + var1.headYaw;
         PoseStack var19 = new PoseStack();
         var19.mulPoseMatrix(new Matrix4f().scaling(1.0F, 1.0F, -1.0F));
         var19.mulPose(new Quaternionf().rotateZ((float) Math.PI));
         RenderSystem.setShaderColor(this.manLamp, this.manLamp, this.manLamp, 1.0F);
         Lighting.setupForEntityInInventory();
         var17.overrideCameraOrientation(new Quaternionf());
         var17.setRenderShadow(false);
         KitBodyRender.preview = true;
         DollOnFoot.begin(var6);
         BufferSource var20 = var5.renderBuffers().bufferSource();
         RenderSystem.runAsFancy(() -> var17.render(var6, 0.0, 0.0, 0.0, 0.0F, var5.getFrameTime(), var19, var20, 15728880));
         var20.endBatch();
      } finally {
         DollOnFoot.end();
         KitBodyRender.preview = false;
         var17.setRenderShadow(true);
         var5.options.hideGui = var15;
         var6.hurtTime = var16;
         var6.yBodyRot = var7;
         var6.yBodyRotO = var8;
         var6.setYRot(var9);
         var6.yRotO = var10;
         var6.setXRot(var11);
         var6.xRotO = var12;
         var6.yHeadRot = var13;
         var6.yHeadRotO = var14;
         space(this.view);
         state();
      }
   }

   private void mirror(LockerScene.Man var1) {
      if (this.glass == null) {
         this.glass = new TextureTarget(384, 800, true, Minecraft.ON_OSX);
         this.glass.setClearColor(0.4F, 0.44F, 0.44F, 1.0F);
      }

      RenderSystem.colorMask(true, true, true, true);
      this.glass.clear(Minecraft.ON_OSX);
      this.glass.bindWrite(true);
      RenderSystem.colorMask(true, true, true, false);
      Matrix4f var2 = new Matrix4f().setLookAt(0.0F, 1.32F, 6.0F, 0.0F, 1.24F, 0.0F, 0.0F, 1.0F, 0.0F);
      RenderSystem.setProjectionMatrix(new Matrix4f().setPerspective(0.25481808F, 0.48F, 0.1F, 30.0F), VertexSorting.DISTANCE_TO_ORIGIN);
      this.person(new LockerScene.Man(var1.player, var1.yaw + 16.0F, var1.headYaw * 0.6F, var1.headPitch), var2, 0.0F, 0.0F);
      this.glass.setFilterMode(9729);
   }

   private record Batch(ResourceLocation tex, VertexBuffer mesh) {
   }

   public record Cam(float x, float y, float z, float height, float fov, float pitch, float yaw) {
      public LockerScene.Cam mix(LockerScene.Cam var1, float var2) {
         return new LockerScene.Cam(
            Mth.lerp(var2, this.x, var1.x),
            Mth.lerp(var2, this.y, var1.y),
            Mth.lerp(var2, this.z, var1.z),
            (float)Math.exp(Mth.lerp(var2, Math.log(this.height), Math.log(var1.height))),
            Mth.lerp(var2, this.fov, var1.fov),
            Mth.lerp(var2, this.pitch, var1.pitch),
            Mth.lerp(var2, this.yaw, var1.yaw)
         );
      }
   }

   public record Man(LocalPlayer player, float yaw, float headYaw, float headPitch) {
   }

   public interface Things {
      void draw(LockerScene var1);
   }
}
