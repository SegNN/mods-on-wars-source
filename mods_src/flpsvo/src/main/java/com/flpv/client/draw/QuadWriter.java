package com.flpv.client.draw;

import com.flpv.FLPV;
import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.Method;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class QuadWriter {
   public static boolean on = !"false".equals(System.getProperty("flpv.geoDirect"));
   public static final int NONE = 0;
   public static final int PLAIN = 1;
   public static final int PACK = 2;
   private static final int ROOM = 114688;
   private static final long MEMORY = MemoryUtil.nmemAlloc(114688L);
   static int kind;
   static long at = MEMORY;
   private static Object builder;
   private static Object layout;
   private static int stride;
   private static int count;
   private static int ids;
   private static short item;
   private static final float[] T = new float[4];

   private QuadWriter() {
   }

   public static int open(VertexConsumer var0) {
      if (on && QuadWriter.Door.OPEN) {
         try {
            Object var1 = var0;
            if (!(var0 instanceof BufferBuilder)) {
               if (var0.getClass() != QuadWriter.Door.DELEGATE) {
                  return 0;
               }

               var1 = (Object)QuadWriter.Door.ORIGINAL.invokeExact((Object)var0);
            }

            Object var2 = (Object)QuadWriter.Door.LAYOUT.invokeExact((Object)var1);
            if (var2 == null) {
               return 0;
            } else {
               if (var2 == QuadWriter.Door.PLAIN_LAYOUT) {
                  kind = 1;
                  stride = 36;
               } else {
                  if (var2 != QuadWriter.Door.PACK_LAYOUT) {
                     return 0;
                  }

                  kind = 2;
                  stride = 56;
                  int var3 = (int)QuadWriter.Door.ENTITY.invokeExact();
                  int var4 = (int)QuadWriter.Door.BLOCK_ENTITY.invokeExact();
                  ids = var3 & 65535 | var4 << 16;
                  item = (short)(int)QuadWriter.Door.ITEM.invokeExact();
               }

               builder = var1;
               layout = var2;
               at = MEMORY;
               count = 0;
               return kind;
            }
         } catch (Throwable var5) {
            give(var5);
            return 0;
         }
      } else {
         return 0;
      }
   }

   public static void close() {
      if (count > 0) {
         put();
      }

      layout = null;
      builder = null;
   }

   private static void put() {
      try {
         QuadWriter.Door.PUSH.invokeExact((Object)builder, (MemoryStack)MemoryStack.stackGet(), (long)MEMORY, (int)count, (Object)layout);
      } catch (Throwable var1) {
         give(var1);
      }

      count = 0;
      at = MEMORY;
   }

   private static void give(Throwable var0) {
      on = false;
      FLPV.LOGGER.warn("[Quads] the armour is written vertex by vertex again: {}", var0.toString());
   }

   static void next() {
      at = at + stride * 4L;
      if ((count += 4) * stride + 224 > 114688) {
         put();
      }
   }

   static int stride() {
      return stride;
   }

   static void corner(
      long var0, float var2, float var3, float var4, int var5, float var6, float var7, int var8, int var9, int var10, float var11, float var12, int var13
   ) {
      MemoryUtil.memPutFloat(var0, var2);
      MemoryUtil.memPutFloat(var0 + 4L, var3);
      MemoryUtil.memPutFloat(var0 + 8L, var4);
      MemoryUtil.memPutInt(var0 + 12L, var5);
      MemoryUtil.memPutFloat(var0 + 16L, var6);
      MemoryUtil.memPutFloat(var0 + 20L, var7);
      MemoryUtil.memPutInt(var0 + 24L, var8);
      MemoryUtil.memPutInt(var0 + 28L, var9);
      MemoryUtil.memPutInt(var0 + 32L, var10);
      if (kind == 2) {
         MemoryUtil.memPutInt(var0 + 36L, ids);
         MemoryUtil.memPutShort(var0 + 40L, item);
         MemoryUtil.memPutFloat(var0 + 42L, var11);
         MemoryUtil.memPutFloat(var0 + 46L, var12);
         MemoryUtil.memPutInt(var0 + 50L, var13);
         MemoryUtil.memPutShort(var0 + 54L, (short)0);
      }
   }

   public static int colour(float var0, float var1, float var2, float var3) {
      return ((int)(var3 * 255.0F) & 0xFF) << 24 | ((int)(var2 * 255.0F) & 0xFF) << 16 | ((int)(var1 * 255.0F) & 0xFF) << 8 | (int)(var0 * 255.0F) & 0xFF;
   }

   static int pack(float var0, float var1, float var2) {
      return (int)(var0 * 127.0F) & 0xFF | ((int)(var1 * 127.0F) & 0xFF) << 8 | ((int)(var2 * 127.0F) & 0xFF) << 16;
   }

   static int packCut(float var0, float var1, float var2) {
      return pack(Math.max(-1.0F, Math.min(1.0F, var0)), Math.max(-1.0F, Math.min(1.0F, var1)), Math.max(-1.0F, Math.min(1.0F, var2)));
   }

   public static void quad(float[] var0, float[] var1, int var2, int var3, int var4) {
      long var5 = at;
      if (kind != 2) {
         int var23 = 0;
         byte var24 = 0;

         for (byte var25 = 0; var23 < 4; var5 += 36L) {
            corner(
               var5,
               var0[var24],
               var0[var24 + 1],
               var0[var24 + 2],
               var2,
               var0[var24 + 3],
               var0[var24 + 4],
               var3,
               var4,
               packCut(var1[var25], var1[var25 + 1], var1[var25 + 2]),
               0.0F,
               0.0F,
               0
            );
            var23++;
            var24 += 5;
            var25 += 3;
         }

         next();
      } else {
         float var7 = var0[10] - var0[0];
         float var8 = var0[11] - var0[1];
         float var9 = var0[12] - var0[2];
         float var10 = var0[15] - var0[5];
         float var11 = var0[16] - var0[6];
         float var12 = var0[17] - var0[7];
         float var13 = var8 * var12 - var9 * var11;
         float var14 = var9 * var10 - var7 * var12;
         float var15 = var7 * var11 - var8 * var10;
         float var16 = (float)Math.sqrt(var13 * var13 + var14 * var14 + var15 * var15);
         if (var16 != 0.0F) {
            var13 /= var16;
            var14 /= var16;
            var15 /= var16;
         }

         float var17 = (var0[3] + var0[8] + var0[13] + var0[18]) * 0.25F;
         float var18 = (var0[4] + var0[9] + var0[14] + var0[19]) * 0.25F;
         tangent(
            var0[0],
            var0[1],
            var0[2],
            var0[3],
            var0[4],
            var0[5],
            var0[6],
            var0[7],
            var0[8],
            var0[9],
            var0[10],
            var0[11],
            var0[12],
            var0[13],
            var0[14],
            var13,
            var14,
            var15,
            T
         );
         int var19 = pack(var13, var14, var15);
         int var20 = pack(T[0], T[1], T[2]) | ((int)(T[3] * 127.0F) & 0xFF) << 24;
         int var21 = 0;

         for (byte var22 = 0; var21 < 4; var5 += 56L) {
            corner(var5, var0[var22], var0[var22 + 1], var0[var22 + 2], var2, var0[var22 + 3], var0[var22 + 4], var3, var4, var19, var17, var18, var20);
            var21++;
            var22 += 5;
         }

         next();
      }
   }

   public static void quad(float[] var0, float[] var1, int var2, int var3, int[] var4, int var5) {
      long var6 = at;
      int var8 = kind == 2 ? 56 : 36;
      quad(var0, var1, var2, var3, var4[var5]);
      if (at == var6 + var8 * 4L) {
         for (int var9 = 1; var9 < 4; var9++) {
            MemoryUtil.memPutInt(var6 + (long)var9 * var8 + 28L, var4[var5 + var9]);
         }
      }
   }

   static void tangent(
      float var0,
      float var1,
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
      float var16,
      float var17,
      float[] var18
   ) {
      float var19 = var5 - var0;
      float var20 = var6 - var1;
      float var21 = var7 - var2;
      float var22 = var10 - var0;
      float var23 = var11 - var1;
      float var24 = var12 - var2;
      float var25 = var8 - var3;
      float var26 = var9 - var4;
      float var27 = var13 - var3;
      float var28 = var14 - var4;
      float var29 = var25 * var28 - var27 * var26;
      float var30 = var29 == 0.0F ? 1.0F : 1.0F / var29;
      float var31 = var30 * (var28 * var19 - var26 * var22);
      float var32 = var30 * (var28 * var20 - var26 * var23);
      float var33 = var30 * (var28 * var21 - var26 * var24);
      float var34 = one(var31 * var31 + var32 * var32 + var33 * var33);
      var31 *= var34;
      var32 *= var34;
      var33 *= var34;
      float var35 = var30 * (var25 * var22 - var27 * var19);
      float var36 = var30 * (var25 * var23 - var27 * var20);
      float var37 = var30 * (var25 * var24 - var27 * var21);
      var18[0] = var31;
      var18[1] = var32;
      var18[2] = var33;
      var18[3] = var35 * (var32 * var17 - var33 * var16) + var36 * (var33 * var15 - var31 * var17) + var37 * (var31 * var16 - var32 * var15) < 0.0F
         ? -1.0F
         : 1.0F;
   }

   private static float one(float var0) {
      return var0 == 0.0F ? 1.0F : (float)(1.0 / Math.sqrt(var0));
   }

   static VertexConsumer delegate(VertexConsumer var0) {
      if (QuadWriter.Door.OPEN && QuadWriter.Door.PACK_LAYOUT != null && var0 instanceof BufferBuilder) {
         try {
            return (Object)QuadWriter.Door.LAYOUT.invokeExact((Object)var0) != QuadWriter.Door.PACK_LAYOUT
               ? null
               : (VertexConsumer)(Object)QuadWriter.Door.FAST.invokeExact((Object)var0);
         } catch (Throwable var2) {
            give(var2);
            return null;
         }
      } else {
         return null;
      }
   }

   private static final class Door {
      static final boolean OPEN;
      static final Class<?> DELEGATE;
      static final MethodHandle PUSH;
      static final MethodHandle LAYOUT;
      static final MethodHandle ORIGINAL;
      static final MethodHandle FAST;
      static final MethodHandle ENTITY;
      static final MethodHandle BLOCK_ENTITY;
      static final MethodHandle ITEM;
      static final Object PLAIN_LAYOUT;
      static final Object PACK_LAYOUT;

      private static boolean known(VertexFormat var0) {
         if (var0.getVertexSize() != 56) {
            return false;
         } else {
            int var1 = 0;
            int var2 = 0;
            ImmutableList var3 = var0.getElementAttributeNames();

            for (int var4 = 0; var4 < var0.getElements().size(); var4++) {
               VertexFormatElement var5 = (VertexFormatElement)var0.getElements().get(var4);
               String var7 = (String)var3.get(var4);

               byte var6 = switch (var7) {
                  case "Position" -> 0;
                  case "Color" -> 12;
                  case "UV0" -> 16;
                  case "UV1" -> 24;
                  case "UV2" -> 28;
                  case "Normal" -> 32;
                  case "iris_Entity" -> 36;
                  case "mc_midTexCoord" -> 42;
                  case "at_tangent" -> 50;
                  default -> -1;
               };
               if (var6 >= 0) {
                  if (var6 != var1) {
                     return false;
                  }

                  var2++;
               }

               var1 += var5.getByteSize();
            }

            return var2 == 9;
         }
      }

      static {
         Lookup var0 = MethodHandles.lookup();
         MethodType var1 = MethodType.methodType(Object.class, Object.class);
         MethodHandle var2 = null;
         MethodHandle var3 = null;
         MethodHandle var4 = null;
         MethodHandle var5 = null;
         MethodHandle var6 = null;
         MethodHandle var7 = null;
         MethodHandle var8 = null;
         Class var9 = null;
         Object var10 = null;
         Object var11 = null;
         boolean var12 = false;

         try {
            Class var13 = Class.forName("net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter");
            Class var14 = Class.forName("net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatDescription");
            Class var15 = Class.forName("net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatRegistry");
            Class var16 = Class.forName("me.jellysquid.mods.sodium.client.render.vertex.buffer.ExtendedBufferBuilder");
            var9 = Class.forName("me.jellysquid.mods.sodium.client.render.vertex.buffer.SodiumBufferBuilder");
            var2 = var0.unreflect(var13.getMethod("push", MemoryStack.class, long.class, int.class, var14))
               .asType(MethodType.methodType(void.class, Object.class, MemoryStack.class, long.class, int.class, Object.class));
            var3 = var0.unreflect(var16.getMethod("sodium$getFormatDescription")).asType(var1);
            var5 = var0.unreflect(var16.getMethod("sodium$getDelegate")).asType(var1);
            var4 = var0.unreflect(var9.getMethod("getOriginalBufferBuilder")).asType(var1);
            Object var17 = var15.getMethod("instance").invoke(null);
            Method var18 = var15.getMethod("get", VertexFormat.class);
            Method var19 = var14.getMethod("stride");
            var10 = var18.invoke(var17, DefaultVertexFormat.NEW_ENTITY);
            var12 = (Integer)var19.invoke(var10) == 36;

            try {
               VertexFormat var20 = (VertexFormat)Class.forName("net.irisshaders.iris.vertices.IrisVertexFormats").getField("ENTITY").get(null);
               Class var21 = Class.forName("net.irisshaders.iris.uniforms.CapturedRenderingState");
               Object var22 = var21.getField("INSTANCE").get(null);
               var6 = var0.unreflect(var21.getMethod("getCurrentRenderedEntity")).bindTo(var22);
               var7 = var0.unreflect(var21.getMethod("getCurrentRenderedBlockEntity")).bindTo(var22);
               var8 = var0.unreflect(var21.getMethod("getCurrentRenderedItem")).bindTo(var22);
               if (known(var20)) {
                  var11 = var18.invoke(var17, var20);
               } else {
                  FLPV.LOGGER.warn("[Quads] the vertex of this Oculus is another one: {}", var20);
               }
            } catch (Throwable var23) {
               var11 = null;
            }
         } catch (Throwable var24) {
            var12 = false;
            FLPV.LOGGER.info("[Quads] no fast vertex writer: {}", var24.toString());
         }

         OPEN = var12;
         DELEGATE = var9;
         PUSH = var2;
         LAYOUT = var3;
         ORIGINAL = var4;
         FAST = var5;
         ENTITY = var6;
         BLOCK_ENTITY = var7;
         ITEM = var8;
         PLAIN_LAYOUT = var10;
         PACK_LAYOUT = var11;
      }
   }
}
