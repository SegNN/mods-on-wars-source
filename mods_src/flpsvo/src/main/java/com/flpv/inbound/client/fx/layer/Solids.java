package com.flpv.inbound.client.fx.layer;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.ProgramManager;
import com.mojang.blaze3d.shaders.Uniform;
import it.unimi.dsi.fastutil.HashCommon;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.GlobalPalette;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.Palette;
import net.minecraft.world.level.chunk.PalettedContainer.Data;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.system.MemoryUtil;

public final class Solids {
   static final int SIZE_XZ = 192;
   static final int SIZE_Y = 96;
   private static final int SX = 12;
   private static final int SY = 6;
   private static final int ALL = 864;
   static final int REFRESH = 8;
   static final long FILL_NANOS = 1000000L;
   static final int UNIT = 15;
   private static int texture = -1;
   private static ByteBuffer section;
   private static ByteBuffer zeros;
   private static ByteBuffer full;
   private static final long[] STORED = new long[864];
   private static final long[] ZEROED = new long[864];
   private static final long[] PRINT = new long[864];
   private static final long FRESH = -9223372036854775807L;
   private static final int[] PENDING = new int[864];
   private static final long[] PENDING_KEY = new long[864];
   private static final long[] ORDER = new long[864];
   private static final int[] NEAR_PENDING = new int[864];
   private static int refreshAt;
   private static int nearTurn;
   private static final Predicate<BlockState> SOLID = var0 -> !var0.isAir() && var0.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
   private static int x0;
   private static int y0;
   private static int z0;
   private static boolean ready;
   private static Vec3 eye = Vec3.ZERO;
   private static WeakReference<ClientLevel> world = new WeakReference<>(null);
   private static final long[] NEAR = new long[32];
   private static int nears;
   static final int BATCH = 128;
   private static int pbo = -1;
   private static int batched;
   private static ByteBuffer batch;
   private static final int[] BATCH_AT = new int[384];

   private Solids() {
   }

   static void near(double var0, double var2, double var4, double var6) {
      int var8 = SectionPos.blockToSectionCoord(var0 - var6);
      int var9 = SectionPos.blockToSectionCoord(var0 + var6);
      int var10 = SectionPos.blockToSectionCoord(var2 - var6);
      int var11 = SectionPos.blockToSectionCoord(var2 + var6);
      int var12 = SectionPos.blockToSectionCoord(var4 - var6);
      int var13 = SectionPos.blockToSectionCoord(var4 + var6);
      int var14 = 0;
      long[] var15 = new long[(var9 - var8 + 1) * (var11 - var10 + 1) * (var13 - var12 + 1)];

      for (int var16 = var8; var16 <= var9; var16++) {
         for (int var17 = var10; var17 <= var11; var17++) {
            for (int var18 = var12; var18 <= var13; var18++) {
               double var19 = var16 * 16 + 8 - var0;
               double var21 = var17 * 16 + 8 - var2;
               double var23 = var18 * 16 + 8 - var4;
               var15[var14] = (long)(var19 * var19 + var21 * var21 + var23 * var23) << 20 | var14;
               var14++;
            }
         }
      }

      Arrays.sort(var15, 0, var14);
      int var25 = var11 - var10 + 1;
      int var26 = var13 - var12 + 1;

      for (int var27 = 0; var27 < var14; var27++) {
         int var28 = (int)(var15[var27] & 1048575L);
         add(SectionPos.asLong(var8 + var28 / (var25 * var26), var10 + var28 / var26 % var25, var12 + var28 % var26));
      }
   }

   private static void add(long var0) {
      if (nears < NEAR.length) {
         for (int var2 = 0; var2 < nears; var2++) {
            if (NEAR[var2] == var0) {
               return;
            }
         }

         NEAR[nears++] = var0;
      }
   }

   static boolean update(ClientLevel var0, Vec3 var1) {
      boolean var2;
      try {
         var2 = ready = fill(var0, var1);
      } finally {
         nears = 0;
      }

      return var2;
   }

   private static boolean fill(ClientLevel var0, Vec3 var1) {
      GlStateManager._pixelStore(3314, 0);
      GlStateManager._pixelStore(3315, 0);
      GlStateManager._pixelStore(3316, 0);
      GL11.glPixelStorei(32878, 0);
      GL11.glPixelStorei(32877, 0);
      ensure();
      if (var0 != world.get()) {
         for (int var2 = 0; var2 < 864; var2++) {
            if (STORED[var2] != Long.MIN_VALUE || ZEROED[var2] != -9223372036854775807L) {
               ZEROED[var2] = Long.MIN_VALUE;
            }

            STORED[var2] = Long.MIN_VALUE;
         }

         world = new WeakReference<>(var0);
      }

      eye = var1;
      int var25 = (int)Math.floor(var1.x);
      int var3 = (int)Math.floor(var1.y);
      int var4 = (int)Math.floor(var1.z);
      x0 = OpenAir.start(var25, 192);
      y0 = OpenAir.start(var3, 96);
      z0 = OpenAir.start(var4, 192);
      int var5 = x0 >> 4;
      int var6 = y0 >> 4;
      int var7 = z0 >> 4;
      GL11.glBindTexture(32879, texture);
      int var8 = 0;
      int var9 = 0;
      int var10 = 0;

      for (int var11 = var5; var11 < var5 + 12; var11++) {
         for (int var12 = var6; var12 < var6 + 6; var12++) {
            for (int var13 = var7; var13 < var7 + 12; var13++) {
               int var14 = slot(var11, var12, var13);
               long var15 = SectionPos.asLong(var11, var12, var13);
               boolean var17 = isNear(var15);
               boolean var18 = Math.floorMod(var10++ - refreshAt, 864) < 8 || var17;
               if (STORED[var14] != var15 || var18 && PRINT[var14] != print(var0, var11, var12, var13)) {
                  if (STORED[var14] != var15 && ZEROED[var14] != var15) {
                     if (ZEROED[var14] != -9223372036854775807L) {
                        upload(var11, var12, var13, zeros);
                     }

                     ZEROED[var14] = var15;
                     STORED[var14] = Long.MIN_VALUE;
                  }

                  PENDING[var8] = var14;
                  PENDING_KEY[var8] = var15;
                  if (var17) {
                     NEAR_PENDING[var9++] = var8;
                  } else {
                     double var19 = var11 * 16 + 8 - var1.x;
                     double var21 = var12 * 16 + 8 - var1.y;
                     double var23 = var13 * 16 + 8 - var1.z;
                     ORDER[var8 - var9] = (long)(var19 * var19 + var21 * var21 + var23 * var23) << 11 | var8;
                  }

                  var8++;
               }
            }
         }
      }

      refreshAt = (refreshAt + 8) % 864;
      long var26 = System.nanoTime();

      for (int var27 = 0; var27 < var9 && (var27 <= 0 || System.nanoTime() - var26 <= 500000L); var27++) {
         read(var0, NEAR_PENDING[Math.floorMod(var27 + nearTurn, var9)]);
      }

      nearTurn = Math.floorMod(nearTurn + 1, 864);
      int var28 = var8 - var9;
      Arrays.sort(ORDER, 0, var28);

      for (int var29 = 0; var29 < var28 && (var29 <= 0 || System.nanoTime() - var26 <= 1000000L); var29++) {
         read(var0, (int)(ORDER[var29] & 2047L));
      }

      flush();
      GL11.glBindTexture(32879, 0);
      return true;
   }

   private static boolean isNear(long var0) {
      for (int var2 = 0; var2 < nears; var2++) {
         if (NEAR[var2] == var0) {
            return true;
         }
      }

      return false;
   }

   private static int slot(int var0, int var1, int var2) {
      return (Math.floorMod(var0, 12) * 6 + Math.floorMod(var1, 6)) * 12 + Math.floorMod(var2, 12);
   }

   private static void upload(int var0, int var1, int var2, ByteBuffer var3) {
      if (batched == 128) {
         flush();
      }

      batch.put(batched * 4096, var3, 0, 4096);
      BATCH_AT[3 * batched] = Math.floorMod(var0, 12) * 16;
      BATCH_AT[3 * batched + 1] = Math.floorMod(var1, 6) * 16;
      BATCH_AT[3 * batched + 2] = Math.floorMod(var2, 12) * 16;
      batched++;
   }

   private static void flush() {
      if (batched != 0) {
         if (pbo < 0) {
            pbo = GL15.glGenBuffers();
         }

         GL15.glBindBuffer(35052, pbo);
         batch.limit(batched * 4096).position(0);
         GL15.glBufferData(35052, batch, 35040);
         batch.clear();

         for (int var0 = 0; var0 < batched; var0++) {
            GL12.glTexSubImage3D(32879, 0, BATCH_AT[3 * var0], BATCH_AT[3 * var0 + 1], BATCH_AT[3 * var0 + 2], 16, 16, 16, 6403, 5121, var0 * 4096L);
         }

         GL15.glBindBuffer(35052, 0);
         batched = 0;
      }
   }

   private static void read(ClientLevel var0, int var1) {
      long var2 = PENDING_KEY[var1];
      int var4 = SectionPos.x(var2);
      int var5 = SectionPos.y(var2);
      int var6 = SectionPos.z(var2);
      PRINT[PENDING[var1]] = print(var0, var4, var5, var6);
      upload(var4, var5, var6, blocks(var0, var4, var5, var6));
      STORED[PENDING[var1]] = var2;
   }

   private static long print(ClientLevel var0, int var1, int var2, int var3) {
      if (var2 >= var0.getMinSection() && var2 < var0.getMaxSection()) {
         LevelChunk var4 = var0.getChunkSource().getChunkNow(var1, var3);
         if (var4 == null) {
            return 0L;
         } else {
            LevelChunkSection var5 = var4.getSection(var0.getSectionIndexFromSectionY(var2));
            if (var5.hasOnlyAir()) {
               return 0L;
            } else {
               Data var6 = var5.getStates().data;
               Palette var7 = var6.palette();
               int[] var8 = new int[var7 instanceof GlobalPalette ? 0 : var7.getSize()];

               for (int var9 = 0; var9 < var8.length; var9++) {
                  var8[var9] = System.identityHashCode(var7.valueFor(var9));
               }

               long var11 = fingerprint(var6.storage().getBits(), var8, var6.storage().getRaw());
               return var11 == 0L ? 1L : var11;
            }
         }
      } else {
         return 0L;
      }
   }

   static long fingerprint(int var0, int[] var1, long[] var2) {
      long var3 = HashCommon.murmurHash3(-7046029254386353131L ^ var0);

      for (int var8 : var1) {
         var3 = HashCommon.murmurHash3(var3 ^ var8);
      }

      for (long var13 : var2) {
         var3 = HashCommon.murmurHash3(var3 ^ var13);
      }

      return var3;
   }

   private static ByteBuffer blocks(ClientLevel var0, int var1, int var2, int var3) {
      if (var2 >= var0.getMinSection() && var2 < var0.getMaxSection()) {
         LevelChunk var4 = var0.getChunkSource().getChunkNow(var1, var3);
         if (var4 == null) {
            return zeros;
         } else {
            LevelChunkSection var5 = var4.getSection(var0.getSectionIndexFromSectionY(var2));
            if (!var5.hasOnlyAir() && var5.maybeHas(SOLID)) {
               if (!var5.maybeHas(SOLID.negate())) {
                  return full;
               } else {
                  section.clear();

                  for (int var6 = 0; var6 < 16; var6++) {
                     for (int var7 = 0; var7 < 16; var7++) {
                        for (int var8 = 0; var8 < 16; var8++) {
                           section.put((var6 * 16 + var7) * 16 + var8, (byte)(SOLID.test(var5.getBlockState(var8, var7, var6)) ? -1 : 0));
                        }
                     }
                  }

                  return section;
               }
            } else {
               return zeros;
            }
         }
      } else {
         return zeros;
      }
   }

   static void bind(ShaderInstance var0) {
      boolean var1 = ready && texture >= 0;
      var0.safeGetUniform("HeatSolidsAt").set((float)(x0 - eye.x), (float)(y0 - eye.y), (float)(z0 - eye.z), var1 ? 1.0F : 0.0F);
      var0.safeGetUniform("HeatSolidsWrap").set((float)Math.floorMod(x0, 192), (float)Math.floorMod(y0, 96), (float)Math.floorMod(z0, 192));
      int var2 = GlStateManager._getActiveTexture();
      GlStateManager._activeTexture(33999);
      GL11.glBindTexture(32879, var1 ? texture : 0);
      GlStateManager._activeTexture(var2);
      int var3 = GL11.glGetInteger(35725);
      ProgramManager.glUseProgram(var0.getId());
      Uniform.uploadInteger(Uniform.glGetUniformLocation(var0.getId(), "HeatSolids"), 15);
      ProgramManager.glUseProgram(var3);
   }

   static void unbind() {
      int var0 = GlStateManager._getActiveTexture();
      GlStateManager._activeTexture(33999);
      GL11.glBindTexture(32879, 0);
      GlStateManager._activeTexture(var0);
   }

   private static void ensure() {
      if (texture < 0) {
         section = MemoryUtil.memAlloc(4096);
         zeros = MemoryUtil.memCalloc(4096);
         batch = MemoryUtil.memAlloc(524288);
         full = MemoryUtil.memAlloc(4096);

         for (int var0 = 0; var0 < 4096; var0++) {
            full.put(var0, (byte)-1);
         }

         Arrays.fill(STORED, Long.MIN_VALUE);
         Arrays.fill(ZEROED, -9223372036854775807L);
         texture = GL11.glGenTextures();
         GL11.glBindTexture(32879, texture);
         GL11.glTexParameteri(32879, 10241, 9728);
         GL11.glTexParameteri(32879, 10240, 9728);
         ByteBuffer var1 = MemoryUtil.memCalloc(3538944);
         GL12.glTexImage3D(32879, 0, 33321, 192, 96, 192, 0, 6403, 5121, var1);
         MemoryUtil.memFree(var1);
         GL11.glBindTexture(32879, 0);
      }
   }
}
