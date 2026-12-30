package com.flpv.inbound.client.map;

import com.flpv.inbound.net.PdaSurveyPackets;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.OptionalInt;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import org.joml.Matrix4f;

public final class PdaRelief {
   private static final int SIDE = 23;
   private static final int HALF = 11;
   private static final int TILE_LIMIT = 256;
   private final LinkedHashMap<Long, PdaRelief.Sample[]> tiles = new LinkedHashMap<>(32, 0.75F, true);
   private final List<PdaRelief.Triangle> triangles = new ArrayList<>();
   private final PdaRelief.Sample[][] samples = new PdaRelief.Sample[23][23];
   private ClientLevel sampledLevel;
   private double sampledX;
   private double sampledZ;
   private double sampledStep;
   private long sampledAt;
   private PdaRelief.View view;
   private int columns;

   public void accept(PdaSurveyPackets.Tiles var1) {
      this.sampledAt = 0L;
      ByteBuffer var2 = ByteBuffer.wrap(var1.samples());

      while (var2.remaining() >= 104) {
         long var3 = ChunkPos.asLong(var2.getInt(), var2.getInt());
         PdaRelief.Sample[] var5 = new PdaRelief.Sample[16];

         for (int var6 = 0; var6 < var5.length; var6++) {
            var5[var6] = new PdaRelief.Sample((double)var2.getShort(), var2.getInt());
         }

         this.tiles.put(var3, var5);
      }

      while (this.tiles.size() > 256) {
         this.tiles.remove(this.tiles.keySet().iterator().next());
      }
   }

   public int columns() {
      return this.columns;
   }

   public int capacity() {
      return 529;
   }

   private PdaRelief.Sample remote(int var1, int var2) {
      PdaRelief.Sample[] var3 = this.tiles.get(ChunkPos.asLong(var1 >> 4, var2 >> 4));
      return var3 == null ? null : var3[((var2 & 15) >> 2) * 4 + ((var1 & 15) >> 2)];
   }

   public void rebuild(ClientLevel var1, PdaRelief.View var2) {
      this.view = var2;
      this.triangles.clear();
      double var3 = var2.step;
      double var5 = Math.floor(var2.x / var3) * var3 - 11.0 * var3;
      double var7 = Math.floor(var2.z / var3) * var3 - 11.0 * var3;
      long var9 = System.nanoTime();
      if (this.sampledLevel != var1 || var5 != this.sampledX || var7 != this.sampledZ || var3 != this.sampledStep || var9 - this.sampledAt > 300000000L) {
         this.sample(var1, var5, var7, var3);
         this.sampledLevel = var1;
         this.sampledX = var5;
         this.sampledZ = var7;
         this.sampledStep = var3;
         this.sampledAt = var9;
      }

      PdaRelief.Vertex[][] var11 = new PdaRelief.Vertex[23][23];

      for (int var12 = 0; var12 < 23; var12++) {
         for (int var13 = 0; var13 < 23; var13++) {
            PdaRelief.Sample var14 = this.samples[var12][var13];
            PdaRelief.Point var15 = new PdaRelief.Point(var5 + var13 * var3, var14 == null ? var2.height : var14.y, var7 + var12 * var3);
            var11[var12][var13] = this.project(var15, var14 == null ? 1321782 : var14.color, var14 != null);
         }
      }

      for (int var18 = 0; var18 < 22; var18++) {
         for (int var19 = 0; var19 < 22; var19++) {
            PdaRelief.Vertex var20 = var11[var18][var19];
            PdaRelief.Vertex var21 = var11[var18][var19 + 1];
            PdaRelief.Vertex var16 = var11[var18 + 1][var19];
            PdaRelief.Vertex var17 = var11[var18 + 1][var19 + 1];
            this.face(var20, var21, var16);
            this.face(var21, var17, var16);
            if (var18 == 0) {
               this.wall(var20, var21);
            }

            if (var19 == 0) {
               this.wall(var16, var20);
            }

            if (var18 == 21) {
               this.wall(var17, var16);
            }

            if (var19 == 21) {
               this.wall(var21, var17);
            }
         }
      }

      this.triangles.sort(Comparator.comparingDouble(PdaRelief.Triangle::depth));
   }

   private void sample(ClientLevel var1, double var2, double var4, double var6) {
      this.columns = 0;

      try (TerrainSource.Reader var8 = new LoadedChunksTerrain().open(var1)) {
         for (int var9 = 0; var9 < 23; var9++) {
            for (int var10 = 0; var10 < 23; var10++) {
               int var11 = Mth.floor(var2 + var10 * var6);
               int var12 = Mth.floor(var4 + var9 * var6);
               TerrainSource.Column var13 = var8.column(var11, var12);
               PdaRelief.Sample var14 = var13 == null ? this.remote(var11, var12) : new PdaRelief.Sample((double)var13.height(), var13.color().col);
               if (var14 == null) {
                  OptionalInt var15 = TerrainTiles.height(var11, var12);
                  if (var15.isPresent()) {
                     var14 = new PdaRelief.Sample((double)var15.getAsInt(), 5400944);
                  }
               }

               this.samples[var9][var10] = var14;
               if (var14 != null) {
                  this.columns++;
               }
            }
         }
      }
   }

   private void face(PdaRelief.Vertex var1, PdaRelief.Vertex var2, PdaRelief.Vertex var3) {
      if (var1.known && var2.known && var3.known) {
         double var4 = (var2.world.y - var1.world.y) / this.view.step;
         double var6 = (var3.world.y - var1.world.y) / this.view.step;
         double var8 = Mth.clamp(0.87 + (var4 - var6) * 0.17, 0.53, 1.18);
         int var10 = var1.color == 0 ? 4677725 : var1.color;
         int var11 = Mth.clamp((int)((var10 >> 16 & 0xFF) * var8 * 0.88 + 9.0), 0, 255);
         int var12 = Mth.clamp((int)((var10 >> 8 & 0xFF) * var8 * 0.91 + 18.0), 0, 255);
         int var13 = Mth.clamp((int)((var10 & 0xFF) * var8 * 0.92 + 21.0), 0, 255);
         this.triangle(var1, var2, var3, var11 << 16 | var12 << 8 | var13, true);
      }
   }

   private void wall(PdaRelief.Vertex var1, PdaRelief.Vertex var2) {
      if (var1.known && var2.known) {
         double var3 = Math.min(Math.min(var1.world.y, var2.world.y), this.view.height - this.view.step * 1.4);
         PdaRelief.Vertex var5 = this.project(new PdaRelief.Point(var1.world.x, var3, var1.world.z), 0, true);
         PdaRelief.Vertex var6 = this.project(new PdaRelief.Point(var2.world.x, var3, var2.world.z), 0, true);
         int var7 = var1.world.x == var2.world.x ? 3361350 : 4348240;
         this.triangle(var1, var2, var5, var7, false);
         this.triangle(var5, var2, var6, var7, false);
      }
   }

   private void triangle(PdaRelief.Vertex var1, PdaRelief.Vertex var2, PdaRelief.Vertex var3, int var4, boolean var5) {
      this.triangles.add(new PdaRelief.Triangle(var1, var2, var3, (var1.depth + var2.depth + var3.depth) / 3.0F, var4, var5));
   }

   private PdaRelief.Vertex project(PdaRelief.Point var1, int var2, boolean var3) {
      double var4 = var1.x - this.view.x;
      double var6 = var1.z - this.view.z;
      double var8 = Math.cos(this.view.yaw);
      double var10 = Math.sin(this.view.yaw);
      double var12 = var4 * var8 - var6 * var10;
      double var14 = var4 * var10 + var6 * var8;
      double var16 = (var1.y - this.view.height) * 1.1;
      double var18 = var14 * Math.cos(this.view.tilt) + var16 * Math.sin(this.view.tilt);
      double var20 = this.view.step * 27.0;
      double var22 = var20 / Math.max(var20 * 0.35, var20 - var18);
      double var24 = this.view.scale * var22;
      return new PdaRelief.Vertex(
         (float)(this.view.cx + var12 * var24),
         (float)(this.view.cy + (var14 * Math.sin(this.view.tilt) - var16 * Math.cos(this.view.tilt)) * var24),
         (float)var18,
         var22,
         var1,
         var2,
         var3
      );
   }

   public int[] marker(double var1, double var3, double var5) {
      if (this.view == null) {
         return new int[]{0, 0};
      } else {
         PdaRelief.Vertex var7 = this.project(new PdaRelief.Point(var1, var3, var5), 0, true);
         return new int[]{Math.round(var7.x), Math.round(var7.y)};
      }
   }

   public double height(double var1, double var3, double var5) {
      int var7 = Mth.floor(var1);
      int var8 = Mth.floor(var3);
      PdaRelief.Sample var9 = this.remote(var7, var8);
      return TerrainTiles.height(var7, var8).orElse(var9 == null ? Mth.floor(var5) : Mth.floor(var9.y));
   }

   public PdaRelief.Point pick(double var1, double var3) {
      for (int var5 = this.triangles.size() - 1; var5 >= 0; var5--) {
         PdaRelief.Triangle var6 = this.triangles.get(var5);
         if (var6.surface) {
            PdaRelief.Vertex var7 = var6.a;
            PdaRelief.Vertex var8 = var6.b;
            PdaRelief.Vertex var9 = var6.c;
            double var10 = (var8.y - var9.y) * (var7.x - var9.x) + (var9.x - var8.x) * (var7.y - var9.y);
            if (!(Math.abs(var10) < 1.0E-4)) {
               double var12 = ((var8.y - var9.y) * (var1 - var9.x) + (var9.x - var8.x) * (var3 - var9.y)) / var10;
               double var14 = ((var9.y - var7.y) * (var1 - var9.x) + (var7.x - var9.x) * (var3 - var9.y)) / var10;
               if (!(var12 < 0.0) && !(var14 < 0.0) && !(var12 + var14 > 1.0)) {
                  double var16 = 1.0 - var12 - var14;
                  var12 *= var7.perspective;
                  var14 *= var8.perspective;
                  var16 *= var9.perspective;
                  double var18 = var12 + var14 + var16;
                  var12 /= var18;
                  var14 /= var18;
                  var16 /= var18;
                  return new PdaRelief.Point(
                     var7.world.x * var12 + var8.world.x * var14 + var9.world.x * var16,
                     var7.world.y * var12 + var8.world.y * var14 + var9.world.y * var16,
                     var7.world.z * var12 + var8.world.z * var14 + var9.world.z * var16
                  );
               }
            }
         }
      }

      return null;
   }

   public void draw(GuiGraphics var1) {
      if (!this.triangles.isEmpty()) {
         var1.flush();
         Matrix4f var2 = var1.pose().last().pose();
         RenderSystem.setShader(GameRenderer::getPositionColorShader);
         BufferBuilder var3 = Tesselator.getInstance().getBuilder();
         var3.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

         for (PdaRelief.Triangle var5 : this.triangles) {
            put(var3, var2, var5.a, var5.color);
            put(var3, var2, var5.b, var5.color);
            put(var3, var2, var5.c, var5.color);
         }

         RenderSystem.disableCull();
         RenderSystem.disableDepthTest();

         try {
            BufferUploader.drawWithShader(var3.end());
         } finally {
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
         }
      }
   }

   private static void put(BufferBuilder var0, Matrix4f var1, PdaRelief.Vertex var2, int var3) {
      var0.vertex(var1, var2.x, var2.y, 0.0F).color(var3 >> 16 & 0xFF, var3 >> 8 & 0xFF, var3 & 0xFF, 255).endVertex();
   }

   public record Point(double x, double y, double z) {
   }

   private record Sample(double y, int color) {
   }

   private record Triangle(PdaRelief.Vertex a, PdaRelief.Vertex b, PdaRelief.Vertex c, float depth, int color, boolean surface) {
   }

   private record Vertex(float x, float y, float depth, double perspective, PdaRelief.Point world, int color, boolean known) {
   }

   public record View(double x, double z, double height, double yaw, double tilt, double step, int cx, int cy, float scale) {
   }
}
