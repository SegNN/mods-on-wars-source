package com.flpv.client.kpk;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.zip.InflaterInputStream;

final class NavNet {
   static final int NONE = 0;
   static final int PAVED = 1;
   static final int TRACK = 2;
   static final int TRAIL = 3;
   static final int FIELD = 4;
   static final int WOOD = 5;
   static final int ICE = 6;
   private static final int[] FOOT = new int[]{0, 16, 16, 18, 36, 46, 46};
   private static final int[] CAR = new int[]{0, 16, 21, 27, 42, 100, 100};
   private static final int CLOSED = 60;
   private static final float[] WALK = new float[]{4.0F, 5.2F, 5.2F, 5.0F, 4.6F, 4.2F, 4.0F};
   private static final float[] DRIVE = new float[]{4.0F, 14.0F, 10.0F, 9.0F, 8.0F, 4.0F, 5.0F};
   static final int[] DX = new int[]{1, 0, 1, -1, -1, 0, -1, 1};
   static final int[] DZ = new int[]{0, 1, 1, 1, 0, -1, -1, -1};
   private static final int FAR = Integer.MAX_VALUE;
   final int w;
   final int h;
   final double minX;
   final double minZ;
   final double cellX;
   final double cellZ;
   private final byte[] kind;
   private final byte[] edges;
   private final byte[] place;
   private final byte[] height;
   private final BitSet[] whole = new BitSet[2];
   private static final double STRAIGHT = 2.5;
   private static final float TELL = 34.0F;
   private static final double LOOK = 16.0;

   private NavNet(int var1, int var2, double var3, double var5, double var7, double var9, byte[] var11, byte[] var12, byte[] var13, byte[] var14) {
      this.w = var1;
      this.h = var2;
      this.minX = var3;
      this.minZ = var5;
      this.cellX = var7;
      this.cellZ = var9;
      this.kind = var11;
      this.edges = var12;
      this.place = var13;
      this.height = var14;
   }

   static NavNet read(InputStream var0) throws IOException {
      NavNet var17;
      try (DataInputStream var1 = new DataInputStream(new BufferedInputStream(new InflaterInputStream(var0), 65536))) {
         if (var1.readInt() != 1312904753) {
            throw new IOException("not a net of the navigator");
         }

         int var2 = var1.readInt();
         int var3 = var1.readInt();
         int var4 = var1.readUnsignedShort();
         int var5 = var1.readUnsignedShort();
         int var6 = var1.readUnsignedShort();
         byte[][] var7 = new byte[4][var5 * var6];

         for (byte[] var11 : var7) {
            var1.readFully(var11);
         }

         byte[] var14 = var7[0];
         byte[] var15 = var7[3];
         int var16 = 0;

         for (byte var18 = 0; var16 < var15.length; var16++) {
            if (var14[var16] != 0) {
               var15[var16] = (byte)Math.min(255, Math.max(0, (var18 += var15[var16]) + 64));
            }
         }

         var17 = new NavNet(var5, var6, var2, var3, var4, var4, var14, var7[1], var7[2], var15);
      }

      return var17;
   }

   int cellAt(double var1, double var3) {
      int var5 = (int)Math.floor((var1 - this.minX) / this.cellX);
      int var6 = (int)Math.floor((var3 - this.minZ) / this.cellZ);
      return var5 >= 0 && var6 >= 0 && var5 < this.w && var6 < this.h ? var6 * this.w + var5 : -1;
   }

   int kind(int var1) {
      return this.kind[var1];
   }

   boolean road(int var1) {
      return this.kind[var1] == 1 || this.kind[var1] == 2;
   }

   boolean lonely(int var1) {
      int var2 = var1 % this.w;
      int var3 = var1 / this.w;
      int var4 = 0;
      if (var2 >= 4 && var3 >= 4 && var2 < this.w - 4 && var3 < this.h - 4) {
         for (int var5 = -4; var5 <= 4; var5++) {
            for (int var6 = -4; var6 <= 4; var6++) {
               if (this.kind[var1 + var5 * this.w + var6] == 1) {
                  var4++;
               }
            }
         }

         return var4 <= 14;
      } else {
         return false;
      }
   }

   double x(int var1) {
      return this.minX + (var1 % this.w + ((this.place[var1] & 7) + 0.5) / 8.0) * this.cellX;
   }

   double z(int var1) {
      return this.minZ + (var1 / this.w + ((this.place[var1] >> 3 & 7) + 0.5) / 8.0) * this.cellZ;
   }

   private int next(int var1, int var2, boolean var3) {
      int var4 = var1 % this.w + DX[var2];
      int var5 = var1 / this.w + DZ[var2];
      if (var4 >= 0 && var5 >= 0 && var4 < this.w && var5 < this.h) {
         int var6 = var5 * this.w + var4;
         int var7 = 1 << (var2 & 3) << (var3 ? 4 : 0);
         return (this.edges[var2 < 4 ? var1 : var6] & var7) == 0 ? -1 : var6;
      } else {
         return -1;
      }
   }

   private int cost(int var1, int var2, int[] var3) {
      double var4 = this.x(var2) - this.x(var1);
      double var6 = this.z(var2) - this.z(var1);
      int var8 = this.height == null ? 0 : Math.abs((this.height[var1] & 255) - (this.height[var2] & 255));
      return 1 + (int)(Math.sqrt(var4 * var4 + var6 * var6) * (var3[this.kind[var1]] + var3[this.kind[var2]]) * 0.5) + var8 * 12;
   }

   private int near(double var1, double var3, int var5, NavNet.Field var6, boolean var7) {
      int var8 = (int)Math.floor((var1 - this.minX) / this.cellX);
      int var9 = (int)Math.floor((var3 - this.minZ) / this.cellZ);
      int var10 = -1;
      double var11 = Double.MAX_VALUE;
      BitSet var13 = var6 != null ? null : this.whole(var7);

      for (int var14 = 0; var14 <= var5 && (var10 < 0 || !((var14 - 1) * Math.min(this.cellX, this.cellZ) > var11)); var14++) {
         for (int var15 = -var14; var15 <= var14; var15++) {
            for (int var16 = -var14; var16 <= var14; var16++) {
               if (Math.max(Math.abs(var16), Math.abs(var15)) == var14
                  && var8 + var16 >= 0
                  && var9 + var15 >= 0
                  && var8 + var16 < this.w
                  && var9 + var15 < this.h) {
                  int var17 = (var9 + var15) * this.w + var8 + var16;
                  if (this.kind[var17] != 0 && (var6 != null ? var6.cost[var17] != Integer.MAX_VALUE : var13.get(var17))) {
                     double var18 = Math.hypot(this.x(var17) - var1, this.z(var17) - var3);
                     if (var18 < var11) {
                        var11 = var18;
                        var10 = var17;
                     }
                  }
               }
            }
         }
      }

      return var10;
   }

   private BitSet whole(boolean var1) {
      BitSet var2 = this.whole[var1 ? 1 : 0];
      if (var2 != null) {
         return var2;
      } else {
         int var3 = this.w * this.h;
         int var4 = 0;
         BitSet var5 = new BitSet(var3);
         int[] var6 = new int[var3];

         for (int var7 = 0; var7 < var3 && var4 < var3 / 2; var7++) {
            if (this.kind[var7] != 0 && !var5.get(var7)) {
               int var8 = 0;
               int var9 = 0;
               var5.set(var7);
               var6[var9++] = var7;

               while (var8 < var9) {
                  int var10 = var6[var8++];

                  for (int var11 = 0; var11 < 8; var11++) {
                     int var12 = this.next(var10, var11, var1);
                     if (var12 >= 0 && !var5.get(var12)) {
                        var5.set(var12);
                        var6[var9++] = var12;
                     }
                  }
               }

               if (var9 > var4) {
                  var4 = var9;
                  var2 = new BitSet(var3);

                  for (int var14 = 0; var14 < var9; var14++) {
                     var2.set(var6[var14]);
                  }
               }
            }
         }

         return this.whole[var1 ? 1 : 0] = var2 == null ? new BitSet() : var2;
      }
   }

   BitSet cells(List<double[]> var1) {
      if (var1.isEmpty()) {
         return null;
      } else {
         BitSet var2 = new BitSet(this.w * this.h);

         for (double[] var4 : var1) {
            int var5 = Math.max(0, (int)Math.floor((var4[0] - this.minX) / this.cellX));
            int var6 = Math.min(this.w - 1, (int)Math.floor((var4[2] - this.minX) / this.cellX));
            int var7 = Math.max(0, (int)Math.floor((var4[1] - this.minZ) / this.cellZ));
            int var8 = Math.min(this.h - 1, (int)Math.floor((var4[3] - this.minZ) / this.cellZ));

            for (int var9 = var7; var9 <= var8; var9++) {
               if (var6 >= var5) {
                  var2.set(var9 * this.w + var5, var9 * this.w + var6 + 1);
               }
            }
         }

         return var2;
      }
   }

   NavNet.Field field(double var1, double var3, boolean var5, BitSet var6) {
      int var7 = this.near(var1, var3, 14, null, var5);
      if (var7 < 0) {
         return null;
      } else {
         NavNet.Field var8 = new NavNet.Field(var1, var3, var5, this.w * this.h, var7, var6);
         int[] var9 = var5 ? CAR : FOOT;
         int[] var10 = var8.cost;
         long[] var11 = new long[32768];
         int var12 = 1;
         var10[var7] = 0;
         var11[0] = var7;

         while (var12 > 0) {
            long var13 = var11[0];
            long var15 = var11[--var12];
            int var17 = 0;

            int var18;
            while ((var18 = 4 * var17 + 1) < var12) {
               int var19 = var18 + 1;

               for (int var20 = Math.min(var18 + 4, var12); var19 < var20; var19++) {
                  if (var11[var19] < var11[var18]) {
                     var18 = var19;
                  }
               }

               if (var11[var18] >= var15) {
                  break;
               }

               var11[var17] = var11[var18];
               var17 = var18;
            }

            var11[var17] = var15;
            var18 = (int)var13;
            int var28 = var10[var18];
            if ((int)(var13 >>> 32) <= var28) {
               for (int var29 = 0; var29 < 8; var29++) {
                  int var21 = this.next(var18, var29, var5);
                  if (var21 >= 0) {
                     int var22 = var28 + this.cost(var18, var21, var9) * (var6 != null && var6.get(var21) ? 60 : 1);
                     if (var22 < var10[var21]) {
                        var10[var21] = var22;
                        var8.to[var21] = (byte)(var29 ^ 4);
                        if (var12 == var11.length) {
                           var11 = Arrays.copyOf(var11, var12 * 2);
                        }

                        long var23 = (long)var22 << 32 | var21;
                        int var25 = var12++;

                        int var26;
                        while (var25 > 0 && var11[var26 = (var25 - 1) / 4] > var23) {
                           var11[var25] = var11[var26];
                           var25 = var26;
                        }

                        var11[var25] = var23;
                     }
                  }
               }
            }
         }

         return var8;
      }
   }

   NavNet.Way way(NavNet.Field var1, double var2, double var4) {
      int var6 = this.near(var2, var4, 6, var1, var1.car);
      if (var6 < 0) {
         return null;
      } else {
         int[] var7 = new int[256];
         int var8 = 0;

         while (true) {
            if (var8 == var7.length) {
               var7 = Arrays.copyOf(var7, var8 * 2);
            }

            var7[var8++] = var6;
            if (var6 == var1.goal || var8 > this.w * this.h) {
               int var19 = 0;

               while (
                  var19 < 3
                     && var19 + 1 < var8
                     && Math.hypot(this.x(var7[var19]) - var2, this.z(var7[var19]) - var4) < 14.0
                     && (this.x(var7[var19]) - var2) * (this.x(var7[var19 + 1]) - this.x(var7[var19]))
                           + (this.z(var7[var19]) - var4) * (this.z(var7[var19 + 1]) - this.z(var7[var19]))
                        <= 0.0
               ) {
                  var19++;
               }

               ArrayList var10 = new ArrayList();
               var10.add(new double[]{var2, var4, this.kind[var7[var19]]});
               int var11 = var19;

               while (var11 < var8) {
                  boolean var12 = this.road(var7[var11]);
                  int var13 = var11;

                  while (var13 + 1 < var8 && this.road(var7[var13 + 1]) == var12) {
                     var13++;
                  }

                  if (var12) {
                     this.line(var7, var11, var13, var10);
                  } else {
                     this.field(var1, var7, var11, var13, var10);
                  }

                  var11 = var13 + 1;
               }

               double[] var20 = (double[])var10.get(var10.size() - 1);
               if (Math.hypot(var20[0] - var1.x, var20[1] - var1.z) > 1.0) {
                  var10.add(new double[]{var1.x, var1.z, 4.0});
               }

               NavNet.Way var21 = new NavNet.Way();
               int var22 = var10.size();
               var21.at = new double[var22 * 2];
               var21.along = new double[var22];
               var21.time = new double[var22];
               var21.ground = new byte[var22];

               for (int var14 = 0; var14 < var22; var14++) {
                  double[] var15 = (double[])var10.get(var14);
                  var21.at[var14 * 2] = var15[0];
                  var21.at[var14 * 2 + 1] = var15[1];
                  var21.ground[var14] = (byte)var15[2];
                  if (var14 != 0) {
                     double var16 = Math.hypot(var15[0] - ((double[])var10.get(var14 - 1))[0], var15[1] - ((double[])var10.get(var14 - 1))[1]);
                     byte var18 = var21.ground[var14 - 1];
                     var21.length += var16;
                     var21.along[var14] = var21.length;
                     var21.time[var14] = var21.seconds = var21.seconds + var16 / (var1.car ? DRIVE : WALK)[var18];
                     if (var18 == 1 || var18 == 2) {
                        var21.onRoad += var16;
                     }
                  }
               }

               var21.turns = this.turns(var21);
               return var21;
            }

            byte var9 = var1.to[var6];
            var6 += DZ[var9] * this.w + DX[var9];
         }
      }
   }

   private void line(int[] var1, int var2, int var3, List<double[]> var4) {
      boolean[] var5 = new boolean[var3 - var2 + 1];
      var5[0] = var5[var3 - var2] = true;
      int[] var6 = new int[128];
      int var7 = 0;
      var6[var7++] = var2;
      var6[var7++] = var3;

      while (var7 > 0) {
         int var8 = var6[--var7];
         int var9 = var6[--var7];
         int var10 = -1;
         double var11 = this.x(var1[var9]);
         double var13 = this.z(var1[var9]);
         double var15 = this.x(var1[var8]) - var11;
         double var17 = this.z(var1[var8]) - var13;
         double var19 = Math.max(1.0E-6, Math.hypot(var15, var17));
         double var21 = 2.5;

         for (int var23 = var9 + 1; var23 < var8; var23++) {
            double var24 = Math.abs((this.x(var1[var23]) - var11) * var17 - (this.z(var1[var23]) - var13) * var15) / var19;
            if (var24 > var21) {
               var21 = var24;
               var10 = var23;
            }
         }

         if (var10 >= 0) {
            var5[var10 - var2] = true;
            if (var7 + 4 > var6.length) {
               var6 = Arrays.copyOf(var6, var6.length * 2);
            }

            var6[var7++] = var9;
            var6[var7++] = var10;
            var6[var7++] = var10;
            var6[var7++] = var8;
         }
      }

      for (int var32 = var2; var32 <= var3; var32++) {
         if (var5[var32 - var2]) {
            var4.add(new double[]{this.x(var1[var32]), this.z(var1[var32]), this.kind[var1[var32]]});
         }
      }
   }

   private void field(NavNet.Field var1, int[] var2, int var3, int var4, List<double[]> var5) {
      int[] var6 = var1.car ? CAR : FOOT;
      int var7 = var3;

      while (var7 <= var4) {
         var5.add(new double[]{this.x(var2[var7]), this.z(var2[var7]), this.kind[var2[var7]]});
         if (var7 == var4) {
            break;
         }

         int var8 = var7 + 1;
         int var9 = Math.min(var4, var7 + 96);
         int var10 = Math.max(1, (var9 - var7) / 12);

         while (true) {
            if (var9 > var7 + 1) {
               if (!this.straight(var1, var2[var7], var2[var9], var6, var1.cost[var2[var7]] - var1.cost[var2[var9]])) {
                  var9 -= var10;
                  continue;
               }

               var8 = var9;
            }

            var7 = var8;
            break;
         }
      }
   }

   private boolean straight(NavNet.Field var1, int var2, int var3, int[] var4, int var5) {
      int var6 = var2 % this.w;
      int var7 = var2 / this.w;
      int var8 = var3 % this.w;
      int var9 = var3 / this.w;
      int var10 = Math.max(Math.abs(var8 - var6), Math.abs(var9 - var7));
      int var11 = var2;
      double var12 = 0.0;
      double var14 = Math.hypot(this.x(var3) - this.x(var2), this.z(var3) - this.z(var2)) / var10;

      for (int var16 = 1; var16 <= var10; var16++) {
         int var17 = var6 + (int)Math.round((double)((var8 - var6) * var16) / var10);
         int var18 = var7 + (int)Math.round((double)((var9 - var7) * var16) / var10);
         int var19 = var17 - var11 % this.w;
         int var20 = var18 - var11 / this.w;
         int var21 = 0;

         while (DX[var21] != var19 || DZ[var21] != var20) {
            var21++;
         }

         int var22 = this.next(var11, var21, var1.car);
         if (var22 < 0 || var1.closed != null && var1.closed.get(var22) && !var1.closed.get(var2)) {
            return false;
         }

         var12 += var14 * (var4[this.kind[var11]] + var4[this.kind[var22]]) * 0.5;
         if (var12 > var5 * 1.04 + 40.0) {
            return false;
         }

         var11 = var22;
      }

      return true;
   }

   private List<NavNet.Turn> turns(NavNet.Way var1) {
      ArrayList var2 = new ArrayList();
      int var3 = var1.corners();

      for (int var15 = 1; var15 < var3 - 1; var15++) {
         int var5 = var15;

         while (var5 + 1 < var3 - 1 && var1.along[var5 + 1] - var1.along[var15] < 26.0) {
            var5++;
         }

         double var6 = var1.along[var15];
         double var8 = var1.along[var5];
         if (var1.length - var6 < 12.0) {
            break;
         }

         float var10 = wrap(heading(var1, var8 + 1.0, var8 + 16.0) - heading(var1, var6 - 16.0, var6 - 1.0));
         boolean var11 = isRoad(var1.ground[var15 - 1]);
         boolean var12 = isRoad(var1.ground[var5]);
         int var13 = var15;

         for (int var14 = var15 + 1; var14 <= var5; var14++) {
            if (Math.abs(bend(var1, var14)) > Math.abs(bend(var1, var13))) {
               var13 = var14;
            }
         }

         boolean var16 = Math.abs(var10) >= 34.0F && (var11 || var12) && (!var11 || !var12 || this.junction(var1.at[var13 * 2], var1.at[var13 * 2 + 1]));
         if (var16) {
            var2.add(new NavNet.Turn(var1.along[var13], var1.at[var13 * 2], var1.at[var13 * 2 + 1], var10, var11 && !var12, !var11 && var12));
         }

         var15 = var16 ? var5 : var15;
      }

      return var2;
   }

   private static boolean isRoad(byte var0) {
      return var0 == 1 || var0 == 2;
   }

   private static float bend(NavNet.Way var0, int var1) {
      return wrap(angle(var0, var1, var1 + 1) - angle(var0, var1 - 1, var1));
   }

   private static float angle(NavNet.Way var0, int var1, int var2) {
      return (float)Math.toDegrees(Math.atan2(var0.at[var2 * 2 + 1] - var0.at[var1 * 2 + 1], var0.at[var2 * 2] - var0.at[var1 * 2]));
   }

   private static float heading(NavNet.Way var0, double var1, double var3) {
      double[] var5 = point(var0, var1);
      double[] var6 = point(var0, var3);
      return (float)Math.toDegrees(Math.atan2(var6[1] - var5[1], var6[0] - var5[0]));
   }

   static float wrap(float var0) {
      var0 %= 360.0F;
      return var0 >= 180.0F ? var0 - 360.0F : (var0 < -180.0F ? var0 + 360.0F : var0);
   }

   static double[] point(NavNet.Way var0, double var1) {
      int var3 = 1;
      int var4 = var0.corners();

      while (var3 < var4 - 1 && var0.along[var3] < var1) {
         var3++;
      }

      if (var4 < 2) {
         return new double[]{var0.at[0], var0.at[1]};
      } else {
         double var5 = var0.along[var3 - 1];
         double var7 = Math.max(1.0E-6, var0.along[var3] - var5);
         double var9 = Math.max(0.0, Math.min(1.0, (var1 - var5) / var7));
         return new double[]{
            var0.at[var3 * 2 - 2] + (var0.at[var3 * 2] - var0.at[var3 * 2 - 2]) * var9,
            var0.at[var3 * 2 - 1] + (var0.at[var3 * 2 + 1] - var0.at[var3 * 2 - 1]) * var9
         };
      }
   }

   private boolean junction(double var1, double var3) {
      int var5 = this.cellAt(var1, var3);
      byte var6 = 4;
      if (var5 < 0) {
         return false;
      } else {
         int var7 = var5 % this.w;
         int var8 = var5 / this.w;
         int var9 = 0;
         boolean var10 = this.ring(var7, var8, var6, 8 * var6 - 1);

         for (int var11 = 0; var11 < 8 * var6; var11++) {
            boolean var12 = this.ring(var7, var8, var6, var11);
            if (var12 && !var10) {
               var9++;
            }

            var10 = var12;
         }

         return var9 >= 3;
      }
   }

   private boolean ring(int var1, int var2, int var3, int var4) {
      int var5 = var4 / (2 * var3);
      int var6 = var4 % (2 * var3) - var3;
      int var7 = var1 + (var5 == 0 ? var6 : (var5 == 1 ? var3 : (var5 == 2 ? -var6 : -var3)));
      int var8 = var2 + (var5 == 0 ? -var3 : (var5 == 1 ? var6 : (var5 == 2 ? var3 : -var6)));
      return var7 >= 0 && var8 >= 0 && var7 < this.w && var8 < this.h && this.road(var8 * this.w + var7);
   }

   static final class Field {
      final double x;
      final double z;
      final boolean car;
      private final int[] cost;
      private final byte[] to;
      private final int goal;
      private final BitSet closed;

      private Field(double var1, double var3, boolean var5, int var6, int var7, BitSet var8) {
         this.closed = var8;
         this.x = var1;
         this.z = var3;
         this.car = var5;
         this.goal = var7;
         this.cost = new int[var6];
         this.to = new byte[var6];
         Arrays.fill(this.cost, Integer.MAX_VALUE);
      }
   }

   record Turn(double along, double x, double z, float way, boolean leaves, boolean joins) {
   }

   static final class Way {
      double[] at;
      double[] along;
      double[] time;
      byte[] ground;
      double length;
      double seconds;
      double onRoad;
      List<NavNet.Turn> turns = List.of();

      int corners() {
         return this.along.length;
      }
   }
}
