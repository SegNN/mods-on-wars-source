package com.flpv.client.guitar;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class Midi {
   private final byte[] d;
   private int at;

   private Midi(byte[] var1) {
      this.d = var1;
   }

   private int u8() {
      return this.d[this.at++] & 0xFF;
   }

   private int u16() {
      return this.u8() << 8 | this.u8();
   }

   private int i32() {
      return this.u16() << 16 | this.u16();
   }

   private int var() {
      int var1 = 0;

      for (int var2 = 0; var2 < 4; var2++) {
         int var3 = this.u8();
         var1 = var1 << 7 | var3 & 127;
         if (var3 < 128) {
            break;
         }
      }

      return var1;
   }

   static Tune read(byte[] var0) throws IOException {
      try {
         return new Midi(var0).read();
      } catch (ArrayIndexOutOfBoundsException var2) {
         throw new IOException("файл мелодии оборван");
      }
   }

   private Tune read() throws IOException {
      while (
         this.at + 14 <= this.d.length
            && this.at < 64
            && (this.d[this.at] != 77 || this.d[this.at + 1] != 84 || this.d[this.at + 2] != 104 || this.d[this.at + 3] != 100)
      ) {
         this.at++;
      }

      if (this.at + 14 <= this.d.length && this.i32() == 1297377380) {
         int var1 = this.i32();
         int var2 = this.at + var1;
         this.u16();
         int var3 = this.u16();
         int var4 = this.u16();
         this.at = var2;
         ArrayList var5 = new ArrayList();
         ArrayList var6 = new ArrayList();

         for (int var7 = 0; var7 < var3 && this.at + 8 <= this.d.length; var7++) {
            int var8 = this.i32();
            int var9 = this.i32();
            int var10 = var9 < 0 ? this.d.length : (int)Math.min((long)this.d.length, (long)this.at + var9);
            if (var8 == 1297379947) {
               try {
                  this.track(var10, var5, var6);
               } catch (ArrayIndexOutOfBoundsException var22) {
               }
            }

            this.at = var10;
         }

         if (var5.isEmpty()) {
            throw new IOException("в файле нет нот");
         } else {
            ((List<long[]>)var5).sort((var0, var1x) -> Long.compare(var0[0], var1x[0]));
            ((List<long[]>)var6).sort((var0, var1x) -> Long.compare(var0[0], var1x[0]));
            int[] var23 = new int[var5.size()];

            for (int var24 = 0; var24 < var23.length; var24++) {
               var23[var24] = (int)((long[])var5.get(var24))[2];
            }

            Arrays.sort(var23);
            double var25 = 105.0 / Math.max(20, var23[(int)(var23.length * 0.9)]);
            boolean var26 = (var4 & 32768) != 0;
            double var11 = var26 ? 1000.0 / Math.max(1, -((byte)(var4 >> 8)) * (var4 & 0xFF)) : 500.0 / Math.max(1, var4);
            double var13 = 0.0;
            long var15 = 0L;
            int var17 = 0;
            ArrayList var18 = new ArrayList(var5.size());

            for (long[] var20 : (List<long[]>)var5) {
               while (!var26 && var17 < var6.size() && ((long[])var6.get(var17))[0] <= var20[0]) {
                  long[] var21 = (long[])var6.get(var17++);
                  var13 += (var21[0] - var15) * var11;
                  var15 = var21[0];
                  var11 = var21[1] / 1000.0 / Math.max(1, var4);
               }

               var13 += (var20[0] - var15) * var11;
               var15 = var20[0];
               if (var13 > 3600000.0) {
                  break;
               }

               var18.add(new int[]{(int)Math.round(var13), (int)var20[1], (int)Math.max(25.0, Math.min(127.0, var20[2] * var25))});
            }

            return Tune.of(var18);
         }
      } else {
         throw new IOException("это не файл MIDI");
      }
   }

   private void track(int var1, List<long[]> var2, List<long[]> var3) {
      int[] var4 = new int[16];
      int[] var5 = new int[16];
      Arrays.fill(var4, 100);
      long var6 = 0L;
      int var8 = 0;

      while (this.at < var1) {
         var6 += this.var();
         int var9 = this.u8();
         if (var9 < 128) {
            this.at--;
            var9 = var8;
            if (var8 == 0) {
               return;
            }
         }

         if (var9 == 255) {
            int var15 = this.u8();
            int var16 = this.var();
            if (var15 == 81 && var16 == 3) {
               var3.add(new long[]{var6, Math.max(1, (this.d[this.at] & 255) << 16 | (this.d[this.at + 1] & 255) << 8 | this.d[this.at + 2] & 255)});
            }

            this.at += var16;
            if (var15 == 47) {
               return;
            }
         } else if (var9 >= 240) {
            if (var9 == 240 || var9 == 247) {
               int var14 = this.var();
               this.at += var14;
            }
         } else {
            var8 = var9;
            int var10 = var9 & 15;
            int var11 = var9 >> 4;
            int var12 = this.u8();
            int var13 = var11 != 12 && var11 != 13 ? this.u8() : 0;
            if (var11 == 12) {
               var5[var10] = var12;
            } else if (var11 == 11 && var12 == 7) {
               var4[var10] = var13;
            } else if (var11 == 9 && var13 > 0 && var10 != 9 && var5[var10] < 112 && var4[var10] > 0 && var2.size() < 200000) {
               var2.add(new long[]{var6, var12, Math.max(1, var13 * var4[var10] / 100)});
            }
         }
      }
   }

   static byte[] write(Tune var0, String var1) {
      ByteArrayOutputStream var2 = new ByteArrayOutputStream();
      byte[] var3 = var1.getBytes(StandardCharsets.UTF_8);
      var2.writeBytes(new byte[]{0, -1, 3});
      var(var2, var3.length);
      var2.writeBytes(var3);
      var2.writeBytes(new byte[]{0, -1, 81, 3, 7, -95, 32, 0, -64, 24});
      ArrayList var4 = new ArrayList(var0.size() * 2);
      int[] var5 = new int[128];
      Arrays.fill(var5, Integer.MAX_VALUE);

      for (int var6 = var0.size() - 1; var6 >= 0; var6--) {
         byte var7 = var0.pitch()[var6];
         var4.add(new int[]{var0.at()[var6], var7, var0.force()[var6]});
         var4.add(new int[]{Math.min(var0.at()[var6] + 400, var5[var7]), var7, 0});
         var5[var7] = var0.at()[var6];
      }

      ((List<int[]>)var4).sort((var0x, var1x) -> var0x[0] != var1x[0] ? Integer.compare(var0x[0], var1x[0]) : Integer.compare(var0x[2], var1x[2]));
      int var9 = 0;

      for (int[] var8 : (List<int[]>)var4) {
         var(var2, var8[0] - var9);
         var9 = var8[0];
         var2.write(var8[2] > 0 ? 144 : 128);
         var2.write(var8[1]);
         var2.write(var8[2]);
      }

      var2.writeBytes(new byte[]{0, -1, 47, 0});
      byte[] var11 = var2.toByteArray();
      ByteArrayOutputStream var12 = new ByteArrayOutputStream();
      var12.writeBytes(
         new byte[]{
            77,
            84,
            104,
            100,
            0,
            0,
            0,
            6,
            0,
            0,
            0,
            1,
            1,
            -12,
            77,
            84,
            114,
            107,
            (byte)(var11.length >> 24),
            (byte)(var11.length >> 16),
            (byte)(var11.length >> 8),
            (byte)var11.length
         }
      );
      var12.writeBytes(var11);
      return var12.toByteArray();
   }

   private static void var(ByteArrayOutputStream var0, int var1) {
      var1 = Math.max(0, var1);

      for (byte var2 = 21; var2 > 0; var2 -= 7) {
         if (var1 >> var2 != 0) {
            var0.write(var1 >> var2 & 127 | 128);
         }
      }

      var0.write(var1 & 127);
   }
}
