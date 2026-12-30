package com.flpv.inbound.client.fx.layer;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.ProgramManager;
import com.mojang.blaze3d.shaders.Uniform;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.util.Arrays;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.system.MemoryUtil;

public final class OpenAir {
   static final int SIZE_XZ = 96;
   static final int SIZE_Y = 64;
   private static final int SX = 6;
   private static final int SY = 4;
   static final int REFRESH = 4;
   static final int UNIT = 13;
   private static int texture = -1;
   private static ByteBuffer section;
   private static final long[] STORED = new long[144];
   private static int refreshAt;
   private static int x0;
   private static int y0;
   private static int z0;
   private static boolean ready;
   private static Vec3 eye = Vec3.ZERO;
   private static WeakReference<ClientLevel> world = new WeakReference<>(null);

   private OpenAir() {
   }

   static boolean update(ClientLevel var0, Vec3 var1) {
      if (var0.dimensionType().hasSkyLight() && ensure()) {
         if (var0 != world.get()) {
            Arrays.fill(STORED, Long.MIN_VALUE);
            world = new WeakReference<>(var0);
         }

         eye = var1;
         int var2 = (int)Math.floor(var1.x);
         int var3 = (int)Math.floor(var1.y);
         int var4 = (int)Math.floor(var1.z);
         x0 = start(var2, 96);
         y0 = start(var3, 64);
         z0 = start(var4, 96);
         int var5 = x0 >> 4;
         int var6 = y0 >> 4;
         int var7 = z0 >> 4;
         LayerLightEventListener var8 = var0.getLightEngine().getLayerListener(LightLayer.SKY);
         GlStateManager._pixelStore(3314, 0);
         GlStateManager._pixelStore(3315, 0);
         GlStateManager._pixelStore(3316, 0);
         GL11.glPixelStorei(32878, 0);
         GL11.glPixelStorei(32877, 0);
         GL11.glBindTexture(32879, texture);
         int var9 = 0;
         short var10 = 144;

         for (int var11 = var5; var11 < var5 + 6; var11++) {
            for (int var12 = var6; var12 < var6 + 4; var12++) {
               for (int var13 = var7; var13 < var7 + 6; var13++) {
                  int var14 = (Math.floorMod(var11, 6) * 4 + Math.floorMod(var12, 4)) * 6 + Math.floorMod(var13, 6);
                  long var15 = SectionPos.asLong(var11, var12, var13);
                  boolean var17 = Math.floorMod(var9++ - refreshAt, var10) < 4;
                  if (STORED[var14] != var15 || var17) {
                     fill(var0, var8, var11, var12, var13);
                     GL12.glTexSubImage3D(
                        32879, 0, Math.floorMod(var11, 6) * 16, Math.floorMod(var12, 4) * 16, Math.floorMod(var13, 6) * 16, 16, 16, 16, 6403, 5121, section
                     );
                     STORED[var14] = var15;
                  }
               }
            }
         }

         refreshAt = (refreshAt + 4) % var10;
         GL11.glBindTexture(32879, 0);
         ready = true;
         return true;
      } else {
         ready = false;
         return false;
      }
   }

   static int start(int var0, int var1) {
      return Math.floorDiv(var0 - var1 / 2 + 8, 16) * 16;
   }

   private static void fill(ClientLevel var0, LayerLightEventListener var1, int var2, int var3, int var4) {
      section.clear();
      if (var0.getChunkSource().getChunkNow(var2, var4) != null && var3 >= var0.getMinSection() && var3 < var0.getMaxSection()) {
         DataLayer var12 = var1.getDataLayerData(SectionPos.of(var2, var3, var4));
         MutableBlockPos var13 = new MutableBlockPos();

         for (int var7 = 0; var7 < 16; var7++) {
            for (int var8 = 0; var8 < 16; var8++) {
               int var9 = var12 == null ? var1.getLightValue(var13.set(var2 * 16 + var8, var3 * 16, var4 * 16 + var7)) : -1;

               for (int var10 = 0; var10 < 16; var10++) {
                  int var11 = var9 >= 0 ? var9 : var12.get(var8, var10, var7);
                  section.put((var7 * 16 + var10) * 16 + var8, (byte)(var11 * 17));
               }
            }
         }
      } else {
         byte var5 = (byte)(var3 < var0.getMinSection() ? 0 : -1);

         for (int var6 = 0; var6 < 4096; var6++) {
            section.put(var6, var5);
         }
      }
   }

   static void bind(ShaderInstance var0, boolean var1) {
      var1 &= ready && texture >= 0;
      var0.safeGetUniform("PallOpenAt").set((float)(x0 - eye.x), (float)(y0 - eye.y), (float)(z0 - eye.z), var1 ? 1.0F : 0.0F);
      var0.safeGetUniform("PallOpenWrap").set((float)Math.floorMod(x0, 96), (float)Math.floorMod(y0, 64), (float)Math.floorMod(z0, 96));
      int var2 = GlStateManager._getActiveTexture();
      GlStateManager._activeTexture(33997);
      GL11.glBindTexture(32879, var1 ? texture : 0);
      GlStateManager._activeTexture(var2);
      int var3 = GL11.glGetInteger(35725);
      ProgramManager.glUseProgram(var0.getId());
      Uniform.uploadInteger(Uniform.glGetUniformLocation(var0.getId(), "PallOpen"), 13);
      ProgramManager.glUseProgram(var3);
   }

   private static boolean ensure() {
      if (texture >= 0) {
         return true;
      } else {
         section = MemoryUtil.memAlloc(4096);
         Arrays.fill(STORED, Long.MIN_VALUE);
         texture = GL11.glGenTextures();
         GL11.glBindTexture(32879, texture);
         GL11.glTexParameteri(32879, 10241, 9728);
         GL11.glTexParameteri(32879, 10240, 9728);
         GL12.glTexImage3D(32879, 0, 33321, 96, 64, 96, 0, 6403, 5121, (ByteBuffer)null);
         GL11.glBindTexture(32879, 0);
         return true;
      }
   }
}
