package com.flpv.client.draw;

import com.flpv.FLPV;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.renderer.RenderType;

public final class PackOrder {
   public static boolean on = !"false".equals(System.getProperty("flpv.packOrder"));
   private static final String OWNER = "net.irisshaders.batchedentityrendering.impl.ordering.GraphTranslucencyRenderOrderManager";
   private static final int KINDS = 16;
   private static final int MOST = 1024;
   private final Object2IntOpenHashMap<RenderType> index = new Object2IntOpenHashMap();
   private RenderType[] types = new RenderType[128];
   private int[] kind = new int[128];
   private int count;
   private int side = 128;
   private int[] after = new int[this.side * this.side];
   private final int[] last = new int[16];
   private boolean mine;
   private int[] member = new int[0];
   private int[] in;
   private int[] out;
   private int[] tail;
   private boolean[] gone;

   public PackOrder() {
      this.index.defaultReturnValue(-1);
      this.clear();
   }

   public boolean mine() {
      return this.mine;
   }

   public void clear() {
      Arrays.fill(this.after, 0, Math.min(this.count, this.side) * this.side, 0);
      Arrays.fill(this.types, 0, this.count, null);
      this.index.clear();
      this.count = 0;
      this.group();
      this.mine = on && PackOrder.Kind.OF != null;
   }

   public void group() {
      Arrays.fill(this.last, -1);
   }

   public void begin(RenderType var1, boolean var2) {
      int var3 = this.index.getInt(var1);
      if (var3 < 0) {
         var3 = this.count++;
         if (var3 == this.types.length) {
            this.types = Arrays.copyOf(this.types, var3 * 2);
            this.kind = Arrays.copyOf(this.kind, var3 * 2);
         }

         if (this.count > this.side && this.side < 1024) {
            this.wider();
         }

         this.index.put(var1, var3);
         this.types[var3] = var1;
         this.kind[var3] = kindOf(var1);
      }

      if (var2) {
         int var4 = this.kind[var3];
         int var5 = this.last[var4];
         this.last[var4] = var3;
         if (var5 >= 0 && var5 != var3 && var3 < this.side && var5 < this.side) {
            this.after[var5 * this.side + var3]++;
         }
      }
   }

   private void wider() {
      int[] var1 = this.after;
      int var2 = this.side;
      this.side = var2 * 2;
      this.after = new int[this.side * this.side];

      for (int var3 = 0; var3 < var2; var3++) {
         System.arraycopy(var1, var3 * var2, this.after, var3 * this.side, var2);
      }
   }

   private static int kindOf(RenderType var0) {
      try {
         return ((Enum<?>)PackOrder.Kind.OF.invokeExact((RenderType)var0)).ordinal();
      } catch (Throwable var2) {
         return 0;
      }
   }

   public List<RenderType> order() {
      ArrayList var1 = new ArrayList(this.count);
      if (this.member.length < this.count) {
         int var2 = this.types.length;
         this.member = new int[var2];
         this.in = new int[var2];
         this.out = new int[var2];
         this.tail = new int[var2];
         this.gone = new boolean[var2];
      }

      for (int var3 = 0; var3 < 16 && var1.size() < this.count; var3++) {
         this.sort(var3, var1);
      }

      return var1;
   }

   private void sort(int var1, List<RenderType> var2) {
      int var3 = 0;

      for (int var4 = 0; var4 < this.count; var4++) {
         if (this.kind[var4] == var1) {
            this.member[var3++] = var4;
         }
      }

      if (var3 != 0) {
         for (int var9 = 0; var9 < var3; var9++) {
            this.in[var9] = this.out[var9] = 0;
            this.gone[var9] = false;
         }

         for (int var10 = 0; var10 < var3; var10++) {
            for (int var5 = 0; var5 < var3; var5++) {
               int var6 = this.pairs(var10, var5);
               this.out[var10] = this.out[var10] + var6;
               this.in[var5] = this.in[var5] + var6;
            }
         }

         int var11 = var3;

         for (int var12 = var3; var12 > 0; var12--) {
            int var13 = -1;
            boolean var7 = false;

            for (int var8 = 0; var8 < var3; var8++) {
               if (!this.gone[var8] && this.in[var8] == 0) {
                  var13 = var8;
                  break;
               }
            }

            if (var13 < 0) {
               for (int var14 = var3 - 1; var14 >= 0; var14--) {
                  if (!this.gone[var14] && this.out[var14] == 0) {
                     var13 = var14;
                     var7 = true;
                     break;
                  }
               }
            }

            if (var13 < 0) {
               for (int var15 = 0; var15 < var3; var15++) {
                  if (!this.gone[var15] && (var13 < 0 || this.out[var15] - this.in[var15] > this.out[var13] - this.in[var13])) {
                     var13 = var15;
                  }
               }
            }

            this.gone[var13] = true;
            if (var7) {
               this.tail[--var11] = var13;
            } else {
               var2.add(this.types[this.member[var13]]);
            }

            for (int var16 = 0; var16 < var3; var16++) {
               if (!this.gone[var16]) {
                  this.in[var16] = this.in[var16] - this.pairs(var13, var16);
                  this.out[var16] = this.out[var16] - this.pairs(var16, var13);
               }
            }
         }

         while (var11 < var3) {
            var2.add(this.types[this.member[this.tail[var11]]]);
            var11++;
         }
      }
   }

   private int pairs(int var1, int var2) {
      int var3 = this.member[var1];
      int var4 = this.member[var2];
      return var3 < this.side && var4 < this.side ? this.after[var3 * this.side + var4] : 0;
   }

   private static final class Kind {
      static final MethodHandle OF;

      static {
         MethodHandle var0 = null;

         try {
            Method var1 = Class.forName("net.irisshaders.batchedentityrendering.impl.ordering.GraphTranslucencyRenderOrderManager")
               .getDeclaredMethod("getTransparencyType", RenderType.class);
            var1.setAccessible(true);
            if (var1.getReturnType().getEnumConstants().length <= 16) {
               var0 = MethodHandles.lookup().unreflect(var1).asType(MethodType.methodType(Enum.class, RenderType.class));
            }
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("[PackOrder] the order of the buffers is left to Oculus: {}", var2.toString());
         }

         OF = var0;
      }
   }
}
