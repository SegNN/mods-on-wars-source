package com.flpv.client.pvd;

import com.flpv.FLPV;
import com.flpv.client.draw.QuadWriter;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class PvdMesh {
   static final int STRIDE = 23;
   private static final double[] FAR = new double[]{18.0, 36.0, 64.0, 120.0, 1.0E9};
   private static final float[] AREA = new float[]{0.0F, 2.0F, 6.0F, 14.0F, 30.0F};
   private static final Map<String, PvdMesh> ALL = new HashMap<>();
   private static Object loadedWith;
   public static final Matrix4f HIDDEN = new Matrix4f();
   public final List<PvdMesh.Group> groups = new ArrayList<>();
   public int faces;
   public float height;
   private static final Matrix4f P = new Matrix4f();
   private static final Matrix3f N = new Matrix3f();
   private static final float[] Q = new float[20];
   private static final float[] R = new float[12];
   private static final int[] ONE = new int[4];

   private PvdMesh() {
   }

   public static PvdMesh of(String var0) {
      ResourceManager var1 = Minecraft.getInstance().getResourceManager();
      if (var1 != loadedWith) {
         loadedWith = var1;
         ALL.clear();
      }

      return ALL.computeIfAbsent(var0, PvdMesh::load);
   }

   public static ResourceLocation paint(String var0, boolean var1) {
      return new ResourceLocation("flpv", "textures/pvd/" + var0 + (var1 ? "_blue.png" : "_red.png"));
   }

   private static PvdMesh load(String var0) {
      PvdMesh var1 = new PvdMesh();

      try (DataInputStream var2 = new DataInputStream(
            new BufferedInputStream(Minecraft.getInstance().getResourceManager().open(new ResourceLocation("flpv", "pvd/" + var0 + ".mesh")))
         )) {
         if (var2.readInt() != 1347830833) {
            throw new IOException("not a building");
         }

         float var3 = var2.readShort();
         float var4 = var2.readShort();
         short var5 = var2.readShort();
         ArrayList var6 = new ArrayList();

         for (int var7 = 0; var7 < var5; var7++) {
            PvdMesh.Group var8 = new PvdMesh.Group();
            byte[] var9 = new byte[var2.readByte()];
            var2.readFully(var9);
            var8.name = new String(var9, StandardCharsets.UTF_8);
            short var10 = var2.readShort();
            var8.parent = var10 < 0 ? null : var1.groups.get(var10);
            var8.x = var2.readFloat() / 16.0F;
            var8.y = var2.readFloat() / 16.0F;
            var8.z = var2.readFloat() / 16.0F;
            var1.groups.add(var8);
            var6.add(new ArrayList());
         }

         for (int var23 = var2.readInt(); var23 > 0; var23--) {
            byte var25 = var2.readByte();
            boolean var27 = var2.readByte() != 0;
            float[] var29 = new float[23];

            for (byte var11 = 0; var11 < 20; var11 += 5) {
               var29[var11] = var2.readShort() / 1024.0F;
               var29[var11 + 1] = var2.readShort() / 1024.0F;
               var29[var11 + 2] = var2.readShort() / 1024.0F;
               var29[var11 + 3] = var2.readUnsignedShort() / 32.0F / var3;
               var29[var11 + 4] = var2.readUnsignedShort() / 32.0F / var4;
               var1.height = Math.max(var1.height, var29[var11 + 1]);
            }

            for (int var31 = 20; var31 < 23; var31++) {
               var29[var31] = var2.readByte() / 127.0F;
            }

            float var32 = var29[10] - var29[0];
            float var12 = var29[11] - var29[1];
            float var13 = var29[12] - var29[2];
            float var14 = var29[15] - var29[5];
            float var15 = var29[16] - var29[6];
            float var16 = var29[17] - var29[7];
            float var17 = var12 * var16 - var13 * var15;
            float var18 = var13 * var14 - var32 * var16;
            float var19 = var32 * var15 - var12 * var14;
            ((List)var6.get(var25)).add(new PvdMesh.Quad(var29, var27, (float)Math.sqrt(var17 * var17 + var18 * var18 + var19 * var19) * 128.0F));
         }

         for (int var24 = 0; var24 < var5; var24++) {
            List<PvdMesh.Quad> var26 = (List<PvdMesh.Quad>)var6.get(var24);
            var26.sort((var0x, var1x) -> Float.compare(var1x.area, var0x.area));
            PvdMesh.Group var28 = var1.groups.get(var24);
            var28.first = var1.faces;
            var28.at = new float[var26.size() * 23];
            var28.glow = new boolean[var26.size()];

            for (int var30 = 0; var30 < var26.size(); var30++) {
               PvdMesh.Quad var33 = (PvdMesh.Quad)var26.get(var30);
               System.arraycopy(var33.v, 0, var28.at, var30 * 23, 23);
               var28.glow[var30] = var33.glow;

               for (int var34 = 0; var34 < AREA.length; var34++) {
                  if (var33.area >= AREA[var34]) {
                     var28.upTo[var34] = var30 + 1;
                  }
               }
            }

            var1.faces = var1.faces + var26.size();
         }
      } catch (Exception var22) {
         FLPV.LOGGER.error("The building {} has no shape", var0, var22);
         var1.groups.clear();
         var1.faces = 0;
      }

      return var1;
   }

   public void draw(
      PoseStack var1, MultiBufferSource var2, ResourceLocation var3, int var4, int[] var5, float var6, float var7, PvdMesh.Pose var8, boolean var9
   ) {
      for (PvdMesh.Group var11 : this.groups) {
         Matrix4f var12 = var8 == null ? null : var8.of(var11);
         var11.hidden = var12 == HIDDEN || var11.parent != null && var11.parent.hidden;
         if (!var11.hidden) {
            if (var11.parent != null) {
               var11.now.set(var11.parent.now);
            } else {
               var11.now.identity();
            }

            if (var12 != null) {
               var11.now.translate(var11.x, var11.y, var11.z).mul(var12).translate(-var11.x, -var11.y, -var11.z);
            }
         }
      }

      float var13 = var6 >= 1.0F ? Float.MAX_VALUE : var6 * this.height;
      if (var7 >= 0.999F) {
         this.pass(var1, var2.getBuffer(RenderType.entityCutoutNoCull(var3)), var4, var5, var13, true, 1.0F, var9);
      }

      if ((var6 < 1.0F || var7 < 0.999F) && !var9) {
         this.pass(var1, var2.getBuffer(RenderType.entityTranslucent(var3)), var4, var5, var7 < 0.999F ? -1.0F : var13, false, var7 < 0.999F ? var7 : 0.22F, false);
      }
   }

   private void pass(PoseStack var1, VertexConsumer var2, int var3, int[] var4, float var5, boolean var6, float var7, boolean var8) {
      Matrix4f var9 = var1.last().pose();
      double var10 = Math.sqrt(var9.m30() * var9.m30() + var9.m31() * var9.m31() + var9.m32() * var9.m32());
      int var12 = 0;

      while (var12 < FAR.length - 1 && var10 > FAR[var12]) {
         var12++;
      }

      if (var8) {
         var12 = Math.max(var12, 2);
      }

      boolean var13 = QuadWriter.open(var2) != 0;
      int var14 = QuadWriter.colour(1.0F, 1.0F, 1.0F, var7);
      float[] var15 = Q;
      float[] var16 = R;

      for (PvdMesh.Group var18 : this.groups) {
         if (!var18.hidden && var18.at.length != 0) {
            Matrix4f var19 = var9.mul(var18.now, P);
            Matrix3f var20 = var1.last().normal().mul(var18.now.get3x3(N), N);
            float[] var21 = var18.at;
            int var22 = 0;
            byte var23 = 0;

            for (int var24 = var18.upTo[var12]; var22 < var24; var23 += 23) {
               if (var5 == Float.MAX_VALUE
                  || Math.max(Math.max(var21[var23 + 1], var21[var23 + 6]), Math.max(var21[var23 + 11], var21[var23 + 16])) <= var5 == var6) {
                  float var25 = var21[var23 + 20];
                  float var26 = var21[var23 + 21];
                  float var27 = var21[var23 + 22];
                  float var28 = var20.m00() * var25 + var20.m10() * var26 + var20.m20() * var27;
                  float var29 = var20.m01() * var25 + var20.m11() * var26 + var20.m21() * var27;
                  float var30 = var20.m02() * var25 + var20.m12() * var26 + var20.m22() * var27;
                  float var31 = var21[var23];
                  float var32 = var21[var23 + 1];
                  float var33 = var21[var23 + 2];
                  var15[0] = var19.m00() * var31 + var19.m10() * var32 + var19.m20() * var33 + var19.m30();
                  var15[1] = var19.m01() * var31 + var19.m11() * var32 + var19.m21() * var33 + var19.m31();
                  var15[2] = var19.m02() * var31 + var19.m12() * var32 + var19.m22() * var33 + var19.m32();
                  if (var8 || !(var28 * var15[0] + var29 * var15[1] + var30 * var15[2] >= 0.0F) || !var6) {
                     var15[3] = var21[var23 + 3];
                     var15[4] = var21[var23 + 4];
                     int var34 = 1;

                     for (byte var35 = 5; var34 < 4; var35 += 5) {
                        var31 = var21[var23 + var35];
                        var32 = var21[var23 + var35 + 1];
                        var33 = var21[var23 + var35 + 2];
                        var15[var35] = var19.m00() * var31 + var19.m10() * var32 + var19.m20() * var33 + var19.m30();
                        var15[var35 + 1] = var19.m01() * var31 + var19.m11() * var32 + var19.m21() * var33 + var19.m31();
                        var15[var35 + 2] = var19.m02() * var31 + var19.m12() * var32 + var19.m22() * var33 + var19.m32();
                        var15[var35 + 3] = var21[var23 + var35 + 3];
                        var15[var35 + 4] = var21[var23 + var35 + 4];
                        var34++;
                     }

                     int[] var41 = var4;
                     int var42 = (var18.first + var22) * 4;
                     if (var4 == null || var18.glow[var22]) {
                        var41 = ONE;
                        var42 = 0;
                        ONE[0] = ONE[1] = ONE[2] = ONE[3] = var18.glow[var22] ? 15728880 : var3;
                     }

                     if (!var13) {
                        byte var43 = 0;

                        for (int var37 = 0; var43 < 20; var37++) {
                           var2.vertex(
                              var15[var43],
                              var15[var43 + 1],
                              var15[var43 + 2],
                              1.0F,
                              1.0F,
                              1.0F,
                              var7,
                              var15[var43 + 3],
                              var15[var43 + 4],
                              OverlayTexture.NO_OVERLAY,
                              var41[var42 + var37],
                              var28,
                              var29,
                              var30
                           );
                           var43 += 5;
                        }
                     } else {
                        for (byte var36 = 0; var36 < 12; var36 += 3) {
                           var16[var36] = var28;
                           var16[var36 + 1] = var29;
                           var16[var36 + 2] = var30;
                        }

                        QuadWriter.quad(var15, var16, var14, OverlayTexture.NO_OVERLAY, var41, var42);
                     }
                  }
               }

               var22++;
            }
         }
      }

      if (var13) {
         QuadWriter.close();
      }
   }

   public static final class Group {
      public String name;
      public PvdMesh.Group parent;
      public float x;
      public float y;
      public float z;
      float[] at;
      boolean[] glow;
      final int[] upTo = new int[PvdMesh.AREA.length];
      int first;
      private final Matrix4f now = new Matrix4f();
      private boolean hidden;
   }

   public interface Pose {
      Matrix4f of(PvdMesh.Group var1);
   }

   private record Quad(float[] v, boolean glow, float area) {
   }
}
