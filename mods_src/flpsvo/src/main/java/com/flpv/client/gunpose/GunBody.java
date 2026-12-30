package com.flpv.client.gunpose;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class GunBody {
   static final int LONG = 0;
   static final int PISTOL = 1;
   static final int LAUNCHER = 2;
   private static final float RAD = (float) (Math.PI / 180.0);
   private final float[] aim = new float[2];
   private final float[] raise = new float[2];
   private final float[] run = new float[2];
   private final float[] crouch = new float[2];
   private final float[] kneel = new float[2];
   private final float[] air = new float[2];
   private final float[] move = new float[2];
   private final float[] side = new float[2];
   private final float[] ahead = new float[2];
   private final float[] sink = new float[2];
   private final float[] kick = new float[2];
   private final float[] rise = new float[2];
   private final float[] slant = new float[2];
   private final float[] lagYaw = new float[2];
   private final float[] lagPitch = new float[2];
   private final float[] load = new float[2];
   private final float[] pull = new float[2];
   private final float[] taken = new float[2];
   private final float[] thrust = new float[2];
   private final float[] foot = new float[2];
   private final float[] stepped = new float[]{1.0F, 1.0F};
   private final float[] stepFrom = new float[2];
   private float phase;
   private float still;
   private float time;
   private float lastYaw = Float.NaN;
   private float lastPitch;
   private float reload;
   private float bolt;
   private float fall;
   private float own;
   private boolean wasGround = true;
   final GunBody.Carried now = new GunBody.Carried();
   private Object next;
   private GunBody.Shape nextShape;
   private boolean hasNext;
   private boolean away;
   private float at;
   private float takes = 0.6F;
   private float takesNext = 0.6F;
   private float right;
   private float left;
   private final Vector3f lastRight = new Vector3f(-6.4F, 11.0F, -1.0F);
   private float fromLast;
   private final Vector3f lastLeft = new Vector3f(6.4F, 11.0F, -1.0F);
   private float fromLeft;
   final double[] numbers = new double[47];
   final Vector3f grip = new Vector3f();
   final Quaternionf turn = new Quaternionf();
   final Vector3f neck = new Vector3f();
   final Quaternionf back = new Quaternionf();
   float magazine;
   final Vector3f palmLeft = new Vector3f();
   final Vector3f palmRight = new Vector3f();
   static final int STANCES = 4;
   private final GunBody.Want calm = new GunBody.Want();
   private float speedNow;

   void take(Object var1, GunBody.Shape var2, float var3, float var4) {
      if (this.now.gun == var1 && !this.away) {
         this.hasNext = false;
      } else {
         this.hasNext = true;
         this.next = var1;
         this.nextShape = var2;
         this.takesNext = var4;
         if (this.now.gun == null) {
            this.begin();
         } else if (this.now.gun == var1) {
            this.hasNext = false;
            this.away = false;
            float var5 = this.now.out;
            this.takes = var4;
            this.at = var4 * (0.3F + 0.7F * var5);
         } else if (!this.away) {
            this.away = true;
            this.takes = var3;
            this.at = var3 * (1.0F - this.now.out) * 0.8F;
         }
      }
   }

   void hold(Object var1, GunBody.Shape var2) {
      this.now.gun = var1;
      this.now.shape = var2;
      this.now.out = var1 == null ? 0.0F : 1.0F;
      this.at = this.takes = 1.0F;
      this.away = this.hasNext = false;
      this.right = this.left = var1 == null ? 0.0F : 1.0F;
      this.taken[0] = this.own = var1 == null ? 0.0F : 1.0F;
   }

   private void begin() {
      this.hasNext = false;
      this.now.gun = this.next;
      this.now.shape = this.nextShape == null ? this.now.shape : this.nextShape;
      this.now.out = 0.0F;
      this.at = 0.0F;
      this.takes = this.takesNext;
      this.away = false;
      this.fromLast = this.right > 0.05F ? 1.0F : 0.0F;
      this.right = 0.0F;
      this.left = 0.0F;
   }

   void shot(float var1, float var2) {
      this.kick[1] = this.kick[1] + 26.0F * var1;
      this.rise[1] = this.rise[1] + 17.0F * var1;
      this.slant[1] = this.slant[1] + 9.0F * var1 * var2;
   }

   void strike() {
      this.thrust[1] = this.thrust[1] + 34.0F;
   }

   void lose() {
      this.now.gun = null;
      this.now.out = 0.0F;
      this.away = false;
      if (this.hasNext && this.next != null) {
         this.begin();
      } else {
         this.hasNext = false;
         this.right = this.left = 0.0F;
         this.fromLast = this.fromLeft = 1.0F;
      }
   }

   Object awaited() {
      return this.hasNext ? this.next : null;
   }

   boolean idle() {
      return this.now.gun == null && !this.hasNext && this.right < 0.01F && this.own < 0.01F && this.fromLast < 0.02F;
   }

   float aiming() {
      return Math.max(0.0F, Math.min(1.0F, this.aim[0]));
   }

   float going() {
      return this.move[0] * (float)Math.sin(this.phase * Math.PI * 4.0);
   }

   float turning() {
      return this.lagYaw[0];
   }

   boolean ready() {
      return this.now.gun != null && !this.away && this.now.out > 0.999F;
   }

   static void spring(float[] var0, float var1, float var2, float var3) {
      float var4 = (float)Math.exp(-var3 * var2);
      float var5 = var0[0] - var1;
      float var6 = (var0[1] + var3 * var5) * var2;
      var0[0] = var1 + (var5 + var6) * var4;
      var0[1] = (var0[1] - var3 * var6) * var4;
   }

   static void swing(float[] var0, float var1, float var2, float var3, float var4) {
      for (float var5 = var2; var5 > 0.0F; var5 -= 0.006F) {
         float var6 = Math.min(var5, 0.006F);
         var0[1] += (var3 * var3 * (var1 - var0[0]) - 2.0F * var4 * var3 * var0[1]) * var6;
         var0[0] += var0[1] * var6;
      }
   }

   private static float wrap(float var0) {
      var0 %= 360.0F;
      return var0 >= 180.0F ? var0 - 360.0F : (var0 < -180.0F ? var0 + 360.0F : var0);
   }

   private static float smooth(float var0) {
      var0 = Math.max(0.0F, Math.min(1.0F, var0));
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private static float part(float var0, float var1, float var2) {
      return smooth((var0 - var1) / (var2 - var1));
   }

   private static float mix(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * var2;
   }

   void step(float var1, GunBody.Want var2) {
      var1 = Math.min(var1, 0.1F);
      this.time += var1;
      if (this.now.gun != null && this.at < this.takes || this.away) {
         this.at += var1;
         float var3 = Math.min(1.0F, this.at / this.takes);
         if (!this.away) {
            this.right = part(var3, 0.0F, 0.32F);
            this.now.out = part(var3, 0.27F, 1.0F);
            this.left = part(var3, 0.55F, 0.95F);
         } else {
            this.left = 1.0F - part(var3, 0.0F, 0.3F);
            this.now.out = 1.0F - part(var3, 0.03F, 0.8F);
            this.right = this.hasNext && this.next != null ? 1.0F : 1.0F - part(var3, 0.78F, 1.0F);
            if (var3 >= (this.hasNext && this.next != null ? 0.8F : 1.0F)) {
               this.now.gun = null;
               this.now.out = 0.0F;
               this.away = false;
               if (this.hasNext && this.next != null) {
                  this.begin();
               } else {
                  this.hasNext = false;
                  this.right = this.left = 0.0F;
               }
            }
         }
      }

      if (this.fromLast > 0.0F && this.right > 0.98F) {
         this.fromLast = 0.0F;
      }

      if (this.now.gun == null && this.fromLast > 0.0F && (this.fromLast = this.fromLast * (float)Math.exp(-var1 * 9.0F)) < 0.01F) {
         this.fromLast = 0.0F;
      }

      if (this.fromLeft > 0.0F && (this.now.gun != null || (this.fromLeft = this.fromLeft * (float)Math.exp(-var1 * 9.0F)) < 0.01F)) {
         this.fromLeft = 0.0F;
      }

      boolean var19 = this.now.gun != null;
      boolean var4 = var19 && this.now.out > 0.6F;
      this.own = this.own + ((var19 ? 1.0F : 0.0F) - this.own) * (1.0F - (float)Math.exp(-var1 * 11.0F));
      if (var19 && this.own > 0.997F) {
         this.own = 1.0F;
      }

      if (!var19 && this.own < 0.004F) {
         this.own = 0.0F;
      }

      float var5 = var1 > 0.0F ? (float)Math.hypot(var2.dx, var2.dz) / var1 / 20.0F : 0.0F;
      float var6 = (float)Math.hypot(var2.dx, var2.dz);
      boolean var7 = var5 > 0.25F && var5 < 60.0F;
      boolean var8 = var2.crouch;
      boolean var9 = var4 && var2.aim && !this.away;
      boolean var10 = var4 && (var2.raise || var9 || var2.reload >= 0.0F);
      spring(this.aim, var9 && var2.reload < 0.0F ? 1.0F : 0.0F, var1, 13.0F);
      spring(this.raise, var10 ? 1.0F : 0.0F, var1, var10 ? 15.0F : 7.0F);
      spring(this.run, var2.run && var7 && !var10 ? 1.0F : 0.0F, var1, 7.5F);
      spring(this.crouch, var8 ? 1.0F : 0.0F, var1, 10.0F);
      this.still = var7 ? 0.0F : this.still + var1;
      spring(this.kneel, var8 && this.still > 0.12F && var2.ground ? 1.0F : 0.0F, var1, this.still > 0.0F ? 7.5F : 11.0F);
      spring(this.move, var7 ? Math.min(1.0F, var5 / 2.6F) : 0.0F, var1, 9.0F);
      float var11 = var6 > 1.0E-4F && var5 < 60.0F ? 1.0F / var6 : 0.0F;
      if (var7) {
         spring(this.side, var2.dx * var11, var1, 9.0F);
         spring(this.ahead, var2.dz * var11, var1, 9.0F);
      }

      this.fall = var2.ground ? 0.0F : this.fall + var1;
      spring(this.air, this.fall > 0.14F ? 1.0F : 0.0F, var1, 9.0F);
      if (var2.ground && !this.wasGround && this.air[0] > 0.3F) {
         this.sink[1] = this.sink[1] + 42.0F * this.air[0];
      }

      this.wasGround = var2.ground;
      swing(this.sink, 0.0F, var1, 15.0F, 0.75F);
      this.phase = this.phase + (var6 < 40.0F ? var6 / cycle(var5) : 0.0F);
      this.phase = this.phase - (float)Math.floor(this.phase);
      if (this.own < 0.999F || this.away && (!this.hasNext || this.next == null)) {
         float var12 = var2.swing * 0.6662F / (float) (Math.PI * 2) + 0.5F;
         float var13 = var12 - this.phase;
         var13 -= Math.round(var13);
         this.phase = this.phase + var13 * (1.0F - (float)Math.exp(-var1 * 7.0F));
         this.phase = this.phase - (float)Math.floor(this.phase);
      }

      swing(this.kick, 0.0F, var1, 24.0F, 0.62F);
      swing(this.rise, 0.0F, var1, 19.0F, 0.55F);
      swing(this.slant, 0.0F, var1, 17.0F, 0.5F);
      swing(this.thrust, 0.0F, var1, 13.0F, 0.7F);
      if (Float.isNaN(this.lastYaw)) {
         this.lastYaw = var2.yaw;
      }

      float var20 = wrap(var2.yaw - this.lastYaw);
      float var22 = var2.pitch - this.lastPitch;
      this.lastYaw = var2.yaw;
      this.lastPitch = var2.pitch;
      this.lagYaw[0] = Math.max(-38.0F, Math.min(38.0F, this.lagYaw[0] - var20));
      this.lagPitch[0] = Math.max(-20.0F, Math.min(20.0F, this.lagPitch[0] - var22));
      swing(this.lagYaw, 0.0F, var1, 13.0F + 12.0F * this.aim[0], 0.8F);
      swing(this.lagPitch, 0.0F, var1, 15.0F + 12.0F * this.aim[0], 0.85F);
      spring(this.load, var4 && var2.reload >= 0.0F ? 1.0F : 0.0F, var1, 11.0F);
      if (var2.reload >= 0.0F) {
         this.reload = var2.reload;
      }

      spring(this.pull, var4 && var2.bolt >= 0.0F && var2.reload < 0.0F ? 1.0F : 0.0F, var1, 16.0F);
      if (var2.bolt >= 0.0F) {
         this.bolt = var2.bolt;
      }

      spring(this.taken, var4 ? 1.0F : 0.0F, var1, 7.0F);
      float var14 = var2.yaw + this.stanceTurn();
      float var15 = this.still;

      for (int var16 = 0; var16 < 2; var16++) {
         if (!var7 && !(this.own < 0.5F)) {
            float var17 = Math.abs(wrap(var14 - this.foot[var16]));
            if (this.stepped[var16] >= 1.0F
               && this.stepped[1 - var16] >= 1.0F
               && (var17 > 36.0F || var17 > 9.0F && var15 > 0.9F && Math.abs(var20) < 0.2F)
               && var17 >= Math.abs(wrap(var14 - this.foot[1 - var16])) - 0.01F) {
               this.stepped[var16] = 0.0F;
               this.stepFrom[var16] = this.foot[var16];
            }

            if (this.stepped[var16] < 1.0F) {
               this.stepped[var16] = Math.min(1.0F, this.stepped[var16] + var1 / 0.24F);
               this.foot[var16] = this.stepFrom[var16] + wrap(var14 - this.stepFrom[var16]) * smooth(this.stepped[var16]);
            }

            if (var17 > 62.0F) {
               this.foot[var16] = var14 - Math.copySign(62.0F, wrap(var14 - this.foot[var16]));
            }
         } else {
            this.foot[var16] = var14 + wrap(this.foot[var16] - var14) * (float)Math.exp(-var1 * 12.0F);
            this.stepped[var16] = 1.0F;
         }
      }
   }

   private static float stands(float var0) {
      return Math.max(0.3F, Math.min(0.6F, 0.66F - 0.08F * var0));
   }

   private static float stride(float var0) {
      return Math.min(7.6F, 1.6F + 1.28F * var0);
   }

   private static float cycle(float var0) {
      return 2.0F * stride(var0) / stands(var0);
   }

   private float stanceTurn() {
      GunBody.Shape var1 = this.now.shape;
      float var2 = Math.max(this.raise[0], this.aim[0]);
      float var3 = var1.kind == 1 ? 5.0F : (var1.kind == 2 ? 16.0F : 24.0F);
      float var4 = var1.kind == 1 ? 3.0F : 13.0F;
      return (mix(var4, var3, var2) * (1.0F - this.run[0]) + 5.0F * this.run[0]) * this.taken[0];
   }

   static Vector3f v(float var0, float var1, float var2) {
      return new Vector3f(var0, var1, var2);
   }

   private static Vector3f dir(float var0, float var1) {
      float var2 = var0 * (float) (Math.PI / 180.0);
      float var3 = var1 * (float) (Math.PI / 180.0);
      return v((float)(-Math.sin(var2) * Math.cos(var3)), (float)Math.sin(var3), (float)(-Math.cos(var2) * Math.cos(var3)));
   }

   private static Quaternionf frame(Vector3f var0, Vector3f var1) {
      Vector3f var2 = new Vector3f(var0).normalize();
      Vector3f var3 = new Vector3f(var2).cross(var1).normalize();
      Vector3f var4 = new Vector3f(var3).cross(var2);
      return new Quaternionf().setFromNormalized(new Matrix3f(var3, var4, var2.negate(new Vector3f())));
   }

   private static Quaternionf level(Vector3f var0, float var1) {
      return frame(var0, v(0.0F, -1.0F, 0.0F)).rotateZ(-var1 * (float) (Math.PI / 180.0));
   }

   private Vector3f onBack(float var1, float var2, float var3) {
      return this.back.transform(v(var1, var2, var3)).add(this.neck);
   }

   static void slot(GunBody.Shape var0, int var1, float var2, float var3, Vector3f var4, Quaternionf var5) {
      if (var0.kind == 1) {
         float var13 = var1 == 0 ? -1.0F : 1.0F;
         var4.set(var13 * (4.7F + 0.5F * Math.min(1.5F, var3)), 10.4F, 0.4F);
         var5.set(frame(v(0.0F, 1.0F, -0.06F), v(0.0F, 0.0F, -1.0F)));
      } else {
         float var6 = var1 == 0 ? 1.0F : -1.0F;
         if (var2 > 1.0F) {
            float var14 = Math.min(5.5F, 19.0F - var0.muzzle);
            var4.set(-5.0F * var6, Math.max(-2.0F, var14), 3.9F + var3);
            var5.set(frame(v(0.02F * var6, 1.0F, 0.03F), v(0.25F * var6, 0.0F, 1.0F)));
         } else {
            float var7 = var0.length() / 2.0F;
            float var8 = Math.max(0.5F, Math.min(0.74F, 0.5F + (var0.length() - 18.0F) * 0.018F));
            float var9 = (float)Math.sqrt(1.0F - var8 * var8);
            float var10 = Math.min(7.6F, 21.0F - var7 * var9);
            float var11 = (var0.muzzle - var0.butt) / 2.0F;
            float var12 = var0.barrel * 0.6F;
            var4.set((-var8 * var11 - var9 * var12) * var6, var10 - var9 * var11 + var8 * var12, 3.0F + var3 + (var1 == 0 ? 0.0F : 1.6F));
            var5.set(frame(v(var8 * var6, var9, 0.0F), v(var9 * var6, -var8, 0.0F)));
         }
      }
   }

   private static Quaternionf curve(Quaternionf var0, Quaternionf var1, Quaternionf var2, Quaternionf var3, float var4) {
      Quaternionf var5 = new Quaternionf(var0).slerp(var1, var4);
      Quaternionf var6 = new Quaternionf(var1).slerp(var2, var4);
      Quaternionf var7 = new Quaternionf(var2).slerp(var3, var4);
      return var5.slerp(var6, var4).slerp(var6.slerp(var7, var4), var4);
   }

   private static Vector3f curve(Vector3f var0, Vector3f var1, Vector3f var2, Vector3f var3, float var4) {
      float var5 = 1.0F - var4;
      return new Vector3f(var0)
         .mul(var5 * var5 * var5)
         .add(new Vector3f(var1).mul(3.0F * var5 * var5 * var4))
         .add(new Vector3f(var2).mul(3.0F * var5 * var4 * var4))
         .add(new Vector3f(var3).mul(var4 * var4 * var4));
   }

   void pose(GunBody.Want var1) {
      GunBody.Shape var2 = this.now.shape;
      float var3 = Math.max(this.raise[0], this.aim[0]);
      float var4 = this.aiming();
      float var5 = this.run[0] * (1.0F - var3);
      float var6 = this.move[0];
      float var7 = this.ahead[0] * var6;
      float var8 = this.side[0] * var6;
      float var9 = this.crouch[0];
      float var10 = this.kneel[0];
      float var11 = this.air[0];
      float var12 = var1.yaw;
      float var13 = mix(var1.bodyYaw + wrap(var12 - var1.bodyYaw) * 0.0F, var1.bodyYaw + wrap(var12 + this.stanceTurn() - var1.bodyYaw), smooth(this.own));
      float var14 = wrap(var12 - var13);
      float var15 = Math.max(-85.0F, Math.min(85.0F, var1.pitch));
      float var16 = (float)(this.phase * Math.PI * 2.0);
      float var17 = var15 * (float) (Math.PI / 180.0) * (0.1F + 0.1F * var3);
      float var18 = this.own * (0.045F + 0.05F * this.raise[0] + 0.05F * var4 + 0.2F * var5 + 0.1F * var7 * (1.0F - var5))
         + var9 * (1.0F - var10) * 0.34F
         + var10 * 0.1F
         + Math.min(0.16F, Math.max(-0.1F, var17))
         - 0.05F * this.thrust[0];
      float var19 = -0.045F * var8 + this.own * 0.022F * var6 * (float)Math.sin(var16);
      float var20 = this.own * (0.45F + 0.35F * var3 + 0.75F * var5 + 0.35F * var6) + var9 * (1.0F - var10) * 3.1F + var10 * 4.6F + this.sink[0] + var11 * 0.3F;
      float var21 = var6 * (0.35F + 0.45F * var5) * (float)Math.cos(2.0F * var16 + 0.6F);
      var20 = Math.max(0.0F, var20 + var21 * this.own);
      this.back.identity().rotateZ(var19).rotateX(var18);
      Vector3f var22 = v(0.3F * var6 * this.own * (float)Math.sin(var16), 12.0F + var20, 4.6F * (float)Math.sin(var18) + 0.9F * var10);
      this.neck.set(var22).sub(this.back.transform(v(0.0F, 12.0F, 0.0F)));
      boolean var23 = var2.kind == 1;
      boolean var24 = var2.kind == 2;
      float var25 = -(var23 ? 0.05F : (var24 ? 0.1F : 0.2F)) * var4 - (var23 ? 0.0F : 0.05F) * this.raise[0];
      float var26 = var14 * (float) (Math.PI / 180.0) + 0.05F * var4 * (var23 ? 0.0F : 1.0F);
      float var27 = (var15 + (var23 ? 0.0F : 3.5F) * var4) * (float) (Math.PI / 180.0);
      Quaternionf var28 = new Quaternionf().rotateZ(var25).rotateY(-0.0F).rotateY(var26).rotateX(var27);
      Vector3f var29 = var28.transform(v(-2.0F, -3.5F, -4.1F)).add(this.neck);
      Vector3f var30 = this.onBack(-5.0F, 2.0F, 0.0F);
      Vector3f var31 = this.onBack(5.0F, 2.0F, 0.0F);
      float var34 = (float)Math.sin(this.time * 1.55F);
      float var35 = (float)Math.sin(this.time * 0.83F + 1.0F);
      float var36 = this.lagYaw[0] * (1.0F - 0.45F * var4);
      float var37 = this.lagPitch[0] * (1.0F - 0.45F * var4);
      Vector3f var32;
      Quaternionf var33;
      if (var23) {
         Vector3f var38 = dir(var14 + var36, 0.3F * var15 + 46.0F + var37);
         var32 = this.onBack(-1.3F, 7.7F, -6.1F);
         var33 = level(var38, 0.0F);
         Vector3f var39 = dir(var14 + var36, var15 + var37);
         Vector3f var40 = level(var39, 0.0F).transform(v(0.0F, 1.0F, 0.0F));
         Vector3f var41 = new Vector3f(var29)
            .lerp(new Vector3f(this.neck).add(0.0F, -3.5F, -4.0F), 0.35F)
            .sub(new Vector3f(var40).mul(var2.sight + 1.6F * (1.0F - var4)));
         Vector3f var42 = reach(var41, var39, var30, 8.5F);
         var32.lerp(var42, var3);
         var33.slerp(level(var39, -3.0F * var4), var3);
         var32.lerp(this.onBack(-2.4F, 6.4F, -5.2F), var5);
         var33.slerp(level(dir(-38.0F, 48.0F), 0.0F), var5);
      } else if (var24) {
         Vector3f var64 = dir(var14 + var36, mix(0.35F * var15 - 6.0F, var15, var3) + var37);
         Vector3f var67 = level(var64, 0.0F).transform(v(0.0F, 1.0F, 0.0F));
         var33 = level(var64, 0.0F);
         var32 = this.onBack(-5.2F, -0.2F, -0.4F).add(new Vector3f(var64).mul(5.2F)).sub(new Vector3f(var67).mul(var2.barrel + 0.5F));
         var32.y += 0.8F * (1.0F - var3);
      } else {
         float var65 = Math.max(5.6F, Math.min(7.6F, var2.butt));
         Vector3f var68 = this.onBack(-3.9F, 2.7F, -1.7F);
         Vector3f var70 = dir(var14 - 21.0F + var36, 0.35F * var15 + 36.0F + var37);
         var33 = level(var70, -4.0F);
         var32 = this.onBack(-2.3F, 6.7F, -4.8F)
            .add(new Vector3f(var70).mul(Math.max(5.6F, Math.min(8.8F, var2.butt)) - 7.0F))
            .sub(var33.transform(v(0.0F, 0.5F * (var2.barrel - 1.7F), 0.0F)));
         Vector3f var73 = dir(var14 + var36, var15 + var37);
         Quaternionf var76 = level(var73, 0.0F);
         Vector3f var43 = new Vector3f(var68).add(0.0F, 0.5F, 0.0F).add(new Vector3f(var73).mul(var65)).sub(var76.transform(v(0.0F, var2.barrel - 1.2F, 0.0F)));
         var32.lerp(var43, var3);
         var33.slerp(var76, var3);
         if (var4 > 0.001F) {
            Vector3f var44 = var76.transform(v(0.0F, var2.sight, 0.0F));
            Vector3f var45 = new Vector3f(var29).sub(var44);
            var45.x = mix(var45.x, var68.x, 0.18F);
            float var46 = new Vector3f(var68).add(new Vector3f(var73).mul(var65)).sub(var45).dot(var73);
            var32.lerp(var45.add(new Vector3f(var73).mul(var46)), var4);
         }

         Vector3f var81 = this.onBack(-3.9F + 0.55F * (float)Math.sin(var16), 6.3F + 0.35F * (float)Math.cos(2.0F * var16), -4.5F);
         var32.lerp(var81, var5);
         var33.slerp(level(dir(-66.0F - 5.0F * (float)Math.sin(var16), 27.0F + 4.0F * (float)Math.cos(2.0F * var16)), -14.0F), var5);
      }

      float var66 = 1.0F - 0.8F * var4;
      var32.add(
         0.1F * var35 * var66 + 0.32F * var6 * var66 * (1.0F - var5) * (float)Math.sin(var16),
         0.16F * var34 * var66 + 0.3F * var6 * var66 * (1.0F - var5) * (float)Math.cos(2.0F * var16),
         0.0F
      );
      float var69 = this.load[0];
      if (var69 > 0.002F) {
         float var71 = pulse(this.reload, 0.6F, 0.05F) * 0.5F - (var1.emptyReload ? pulse(this.reload, 0.82F, 0.05F) * 0.4F : 0.0F);
         if (var24) {
            var32.add(1.2F * var69, 1.4F * var69, 0.4F * var69);
            var33.rotateX(-0.27925268F * var69);
         } else {
            if (var23) {
               var32.lerp(this.onBack(-1.6F, 4.6F, -6.4F), 0.85F * var69);
            }

            var32.add(new Vector3f(var23 ? 0.6F : 0.9F, var23 ? 0.8F : 0.7F, var23 ? 1.6F : 0.6F).mul(var69));
            var33.rotateX((var23 ? 12.0F : 13.0F) * (float) (Math.PI / 180.0) * var69)
               .rotateZ(-(var23 ? 16.0F : 24.0F) * (float) (Math.PI / 180.0) * var69)
               .rotateY((var23 ? 0.0F : 6.0F) * (float) (Math.PI / 180.0) * var69);
            var32.add(var33.transform(v(0.0F, var71 * var69, 0.0F)));
         }
      }

      var33.rotateX(this.rise[0] * (var23 ? 11.0F : 5.0F) * (float) (Math.PI / 180.0)).rotateZ(this.slant[0] * 5.0F * (float) (Math.PI / 180.0));
      var32.add(var33.transform(v(0.0F, 0.0F, this.kick[0] * (var23 ? 0.8F : 1.0F))));
      var32.add(var33.transform(v(0.0F, 0.0F, -3.6F * this.thrust[0]))).add(0.0F, 0.0F, 0.0F);
      float var72 = this.now.out;
      if (var72 < 1.0F) {
         Vector3f var74 = new Vector3f();
         Quaternionf var77 = new Quaternionf();
         slot(var2, this.now.place, var1.pack, var1.vest, var74, var77);
         var77.premul(this.back);
         this.back.transform(var74).add(this.neck);
         Vector3f var79;
         Vector3f var82;
         Quaternionf var84;
         Quaternionf var86;
         if (var23) {
            var79 = this.onBack(-5.6F, 7.2F, 0.2F);
            var82 = this.onBack(-3.6F, 7.0F, -5.4F);
            var84 = new Quaternionf(var77);
            var86 = level(dir(var14 - 8.0F, 62.0F), 0.0F);
         } else {
            float var47 = Math.max(0.0F, var2.muzzle - 15.0F) * 0.62F;
            var79 = this.onBack(-8.2F, 7.4F - var47, 4.2F + 0.5F * var1.pack);
            var82 = this.onBack(-7.0F, 8.2F - var47, -4.2F);
            var84 = frame(this.back.transform(v(0.1F, 1.0F, 0.1F)), this.back.transform(v(0.35F, 0.0F, -1.0F)));
            var86 = level(dir(var14 - 6.0F, 64.0F - 1.6F * var47), 6.0F);
         }

         var32 = curve(var74, var79, var82, var32, var72);
         var33 = curve(var77, var84, var86, var33, var72);
      }

      Vector3f var75 = new Vector3f(var32).sub(var30);
      float var78 = var75.length();
      float var80 = 9.6F;
      if (this.now.gun != null && var72 > 0.5F && var78 > var80) {
         var32.add(var75.mul((var80 - var78) / var78 * part(var72, 0.5F, 0.9F)));
      }

      this.grip.set(var32);
      this.turn.set(var33);
      float var83 = var6 * (float)Math.sin(var16);
      Vector3f var85 = this.onBack(-6.3F, 11.2F, -1.1F - 3.4F * var83);
      Vector3f var87 = this.onBack(6.3F, 11.2F, -1.1F + 3.4F * var83);
      float var88 = (float)Math.cos(var1.swing * 0.6662F + Math.PI) * var1.swingAmount * 0.6F;
      float var48 = smooth(this.own);
      var85.lerp(v(-6.0F, 2.0F + 10.0F * (float)Math.cos(var88), 10.0F * (float)Math.sin(var88)), 1.0F - var48);
      var87.lerp(v(6.0F, 2.0F + 10.0F * (float)Math.cos(var88), -10.0F * (float)Math.sin(var88)), 1.0F - var48);
      if (this.fromLast > 0.0F) {
         var85.lerp(this.lastRight, this.fromLast);
      }

      if (this.fromLeft > 0.0F) {
         var87.lerp(this.lastLeft, this.fromLeft);
      }

      Vector3f var49 = new Vector3f(var32).add(var33.transform(v(0.0F, -1.15F, 0.35F)));
      float var50 = 0.0F;
      if (this.pull[0] > 0.002F && var2.bolt && !var2.pump) {
         float var51 = this.bolt;
         float var52 = part(var51, 0.05F, 0.28F) * (1.0F - part(var51, 0.75F, 0.97F));
         float var53 = part(var51, 0.32F, 0.5F) - part(var51, 0.55F, 0.73F);
         var49.lerp(new Vector3f(var32).add(var33.transform(v(1.7F, var2.barrel - 0.6F, -1.6F + 3.0F * var53))), var52 * this.pull[0]);
      }

      if (this.pull[0] > 0.002F && var2.pump) {
         var50 = this.pull[0] * (part(this.bolt, 0.12F, 0.42F) - part(this.bolt, 0.5F, 0.82F));
      }

      Vector3f var89 = bow(var85, var49, this.right, -1.6F, this.now.gun != null && !(var72 < 0.4F) ? 0.0F : 1.8F);
      Vector3f var90;
      if (var23) {
         var90 = new Vector3f(var32).add(var33.transform(v(-1.5F, -1.75F, -0.2F)));
      } else {
         float var91 = var2.kind == 2 ? -0.4F : var2.barrel - 2.15F;
         float var54 = var24 ? Math.min(3.6F, var2.fore) : var2.fore;
         Vector3f var55 = new Vector3f(var32).add(var33.transform(v(-0.35F, var91, 0.0F)));
         Vector3f var56 = var33.transform(v(0.0F, 0.0F, -1.0F));
         var90 = along(var55, var56, var54 - 2.4F * var50, var31, mix(8.5F, 8.9F, Math.max(var3, var5)));
      }

      this.magazine = 0.0F;
      if (var69 > 0.002F) {
         float var92 = this.reload;
         Vector3f var94 = new Vector3f(var32)
            .add(var33.transform(var23 ? v(-0.2F, -3.4F, 0.2F) : v(-0.3F, var24 ? var2.barrel : var2.barrel - 4.6F, var24 ? -var2.muzzle * 0.62F : -var2.mag)));
         Vector3f var96 = this.onBack(3.6F, 10.6F, -3.0F);
         Vector3f var98;
         if (var2.shells) {
            float var100 = var92 * 6.0F - (float)Math.floor(var92 * 6.0F);
            var98 = new Vector3f(var96).lerp(var94.add(var33.transform(v(0.0F, 1.2F, 0.0F))), part(var100, 0.05F, 0.55F) * (1.0F - part(var100, 0.72F, 0.98F)));
            this.magazine = 0.0F;
         } else {
            Vector3f var57 = new Vector3f(var94).add(var33.transform(v(-0.5F, -2.8F, 0.3F)));
            var98 = new Vector3f(var90).lerp(var94, part(var92, 0.03F, 0.17F));
            var98.lerp(var57, part(var92, 0.2F, 0.29F));
            var98.lerp(var96, part(var92, 0.27F, 0.4F));
            var98.lerp(var57, part(var92, 0.42F, 0.55F));
            var98.lerp(var94, part(var92, 0.54F, 0.61F));
            if (var1.emptyReload && !var24) {
               float var58 = part(var92, 0.8F, 0.85F) - part(var92, 0.86F, 0.89F);
               Vector3f var59 = new Vector3f(var32).add(var33.transform(v(-0.9F, var2.barrel + 0.5F, (var23 ? -0.5F : -2.4F) + 2.4F * var58)));
               var98.lerp(var59, part(var92, 0.66F, 0.78F));
               var98.lerp(var90, part(var92, 0.89F, 1.0F));
            } else {
               var98.lerp(var90, part(var92, 0.68F, 0.86F));
            }

            this.magazine = Math.max(part(var92, 0.19F, 0.21F) - part(var92, 0.36F, 0.38F), part(var92, 0.44F, 0.46F) - part(var92, 0.6F, 0.61F)) * var69;
         }

         var90.lerp(var98, var69);
      }

      float var93 = this.left * mix(1.0F, 1.0F, var5);
      Vector3f var95 = bow(var87, var90, var93, 1.2F, 0.0F);
      if (var1.smoke > 0.0F) {
         var95.lerp(var28.transform(v(2.2F, -0.4F, -6.0F)).add(this.neck), var1.smoke * (1.0F - var69) * (1.0F - var4) * smooth(this.own));
      }

      if (var1.reach > 0.0F) {
         var95.lerp(var1.handle, var1.reach);
      }

      this.palmRight.set(var89);
      this.palmLeft.set(var95);
      if (this.now.gun != null || this.fromLast == 0.0F) {
         this.lastRight.set(var89);
      }

      if (this.fromLeft == 0.0F) {
         this.lastLeft.set(var95);
      }

      Vector3f var97 = v(0.0F, 0.0F, 0.0F);
      Vector3f var99 = v(0.0F, 0.0F, 0.0F);
      Vector3f var101 = v(0.0F, 0.0F, 0.0F);
      Vector3f var102 = v(0.0F, 0.0F, 0.0F);
      this.leg(var1, false, var13, var16, var97, var101);
      this.leg(var1, true, var13, var16, var99, var102);
      double[] var103 = this.numbers;
      var103[0] = var13;
      var103[1] = this.neck.x;
      var103[2] = this.neck.y;
      var103[3] = this.neck.z;
      var103[4] = var18;
      var103[5] = var19;
      var103[6] = 1.0;
      var103[7] = var27;
      var103[8] = var26;
      var103[9] = var25;
      var103[10] = 0.0;
      float var60 = this.now.gun != null && !var23 ? this.right * (1.0F - part(var72, 0.1F, 0.6F)) : 0.0F;
      Vector3f var61 = this.back.transform(v(mix(-0.55F, -0.95F, 0.6F * var4), mix(0.85F, 0.05F, var60), mix(0.42F, 1.0F, var60)));
      Vector3f var62 = this.back.transform(v(0.42F, 1.0F, 0.12F));
      this.limb(0, this.onBack(-6.0F, 2.0F, 0.0F), var89, var61, true);
      this.limb(1, this.onBack(6.0F, 2.0F, 0.0F), var95, var62, true);
      this.limb(2, this.onBack(-2.1F, 12.0F, 0.0F), var97, var101, false);
      this.limb(3, this.onBack(2.1F, 12.0F, 0.0F), var99, var102, false);
   }

   private void keep(GunBody.Still var1, float var2) {
      System.arraycopy(this.numbers, 0, var1.numbers, 0, this.numbers.length);
      var1.grip.set(this.grip);
      var1.turn.set(this.turn);
      var1.neck.set(this.neck);
      var1.back.set(this.back);
      var1.right.set(this.palmRight);
      var1.left.set(this.palmLeft);
      var1.eye = var2;
   }

   void between(GunBody.Still var1, GunBody.Still var2, float var3) {
      float var4 = smooth(var3);
      float var5 = 4.0F * var4 * (1.0F - var4);

      for (int var6 = 0; var6 < this.numbers.length; var6++) {
         this.numbers[var6] = var1.numbers[var6] + (var2.numbers[var6] - var1.numbers[var6]) * var4;
      }

      this.numbers[0] = var1.numbers[0] + wrap((float)(var2.numbers[0] - var1.numbers[0])) * var4;
      Vector3f var12 = this.back.set(var1.back).slerp(var2.back, var4).transform(v(-1.5F * var5, -0.4F * var5, -1.9F * var5));
      Vector3f var7 = this.back.transform(v(1.5F * var5, 0.0F, -1.5F * var5));

      for (int var8 = 0; var8 < 3; var8++) {
         this.numbers[14 + var8] = this.numbers[14 + var8] + var12.get(var8);
         this.numbers[23 + var8] = this.numbers[23 + var8] + var7.get(var8);
      }

      for (int var13 = 2; var13 < 4; var13++) {
         int var9 = 14 + 9 * var13;
         double var10 = Math.hypot(var2.numbers[var9] - var1.numbers[var9], var2.numbers[var9 + 2] - var1.numbers[var9 + 2]);
         this.numbers[var9 + 1] = this.numbers[var9 + 1] - Math.min(1.8, var10 * 0.5) * var5;
      }

      this.neck.set(var1.neck).lerp(var2.neck, var4);
      this.grip.set(var1.grip).lerp(var2.grip, var4).add(var12);
      this.turn.set(var1.turn).slerp(var2.turn, var4);
      this.palmRight.set(var1.right).lerp(var2.right, var4).add(var12);
      this.palmLeft.set(var1.left).lerp(var2.left, var4).add(var7);
      this.aim[0] = mix(var1.eye, var2.eye, var4);
      this.magazine = 0.0F;
   }

   private void held(float var1, float var2, float var3, float var4) {
      this.aim[0] = var4;
      this.raise[0] = var3;
      this.crouch[0] = this.kneel[0] = var2;
      this.taken[0] = this.own = this.right = this.left = this.now.out = 1.0F;
      this.fromLast = this.fromLeft = 0.0F;
      this.calm.yaw = this.calm.bodyYaw = var1;
      this.foot[0] = this.foot[1] = var1 + this.stanceTurn();
      this.pose(this.calm);
   }

   private void torso(float var1, float var2, float var3, float var4) {
      this.back.identity().rotateZ(var2).rotateX(var1);
      this.neck.set(var4, 12.0F + var3, 4.6F * (float)Math.sin(var1)).sub(this.back.transform(v(0.0F, 12.0F, 0.0F)));
      this.numbers[4] = var1;
      this.numbers[5] = var2;
   }

   void stand(int var1, float var2, float var3, float var4, GunBody.Still var5) {
      GunBody.Shape var6 = this.now.shape;
      boolean var7 = var6.kind == 1;
      boolean var8 = var6.kind == 2;
      this.time = var2;
      if (var1 == 2 || var8 && var1 < 2) {
         this.held(var3, var1 == 2 ? 1.0F : 0.0F, var1 == 0 ? 0.0F : 1.0F, var1 == 2 ? 1.0F : 0.0F);
         this.keep(var5, var1 == 2 ? 1.0F : 0.0F);
      } else {
         float var9 = (float)Math.sin(var2 * 1.55F);
         float var10 = (float)Math.sin(var2 * 0.83F + 1.0F);
         Vector3f var13 = v(-0.45F, 1.0F, 0.25F);
         Vector3f var14 = v(0.42F, 1.0F, 0.12F);
         Vector3f var17 = v(-0.2F, -0.05F, -1.0F);
         Vector3f var18 = v(0.2F, -0.05F, -1.0F);
         Vector3f var19 = null;
         float var21 = 0.0F;
         float var22 = 0.0F;
         Vector3f var11;
         Vector3f var12;
         Vector3f var15;
         Vector3f var16;
         Quaternionf var20;
         if (var1 == 0) {
            this.torso(-0.05F + 0.008F * var9, 0.04F, 0.35F, -0.6F);
            if (var7) {
               var11 = this.onBack(-5.4F, 2.4F + 0.12F * var9, -5.6F);
               var20 = frame(this.back.transform(v(0.06F, -1.0F, -0.16F)), this.back.transform(v(0.0F, 0.16F, 1.0F)));
            } else {
               float var23 = Math.max(0.52F, Math.min(0.8F, 0.8F - 0.02F * (var6.muzzle - 14.0F)));
               float var24 = (float)Math.sqrt(1.0F - var23 * var23);
               Vector3f var25 = this.back.transform(v(-0.62F, -var23, var24)).normalize();
               var20 = frame(var25, this.back.transform(v(0.42F, var24, var23)));
               var11 = this.onBack(-6.3F, -0.9F + 0.1F * var9, -0.4F)
                  .sub(var20.transform(v(0.0F, 0.9F + var6.barrel, 0.0F)))
                  .sub(new Vector3f(var25).normalize().mul(Math.min(5.6F, var6.muzzle * 0.62F)));
            }

            var12 = this.onBack(4.9F, 9.2F + 0.08F * var9, -1.8F);
            var14.set(1.0F, 0.05F, 0.55F);
            var15 = v(-2.5F, 24.0F, 1.1F);
            var16 = v(3.3F, 24.0F, -2.3F);
            var18.set(0.45F, -0.05F, -1.0F);
            var21 = -0.05F + 0.02F * var10;
            var22 = 0.05F;
         } else if (var1 == 1) {
            this.torso(0.03F + 0.008F * var9, -0.02F, 0.45F, 0.0F);
            if (var7) {
               Vector3f var28 = this.back.transform(v(0.0F, 0.0F, -1.0F));
               var20 = level(var28, 0.0F);
               var11 = this.onBack(-4.2F, 1.6F + 0.12F * var9, 0.0F).add(new Vector3f(var28).mul(8.4F));
               var12 = this.onBack(4.4F, 9.0F, 2.2F);
               var14.set(1.0F, 0.05F, 0.4F);
               var15 = v(-2.4F, 24.0F, -2.6F);
               var16 = v(2.7F, 24.0F, 2.6F);
            } else {
               float var29 = Math.max(0.0F, Math.min(1.0F, (var6.muzzle - 17.0F) / 9.0F));
               Vector3f var33 = this.back.transform(v(0.7F - 0.14F * var29, -0.62F - 0.14F * var29 + 0.01F * var10, -0.36F)).normalize();
               var20 = frame(var33, this.back.transform(v(-0.72F, -0.66F, 0.1F)));
               var11 = this.onBack(-4.4F, 8.7F + 0.14F * var9, -5.0F);
               Vector3f var36 = new Vector3f(var11).add(var20.transform(v(-0.35F, var6.barrel - 2.15F, 0.0F)));
               var12 = along(var36, var33, var6.fore, this.onBack(5.0F, 2.0F, 0.0F), 8.7F);
               var15 = v(-3.3F, 24.0F, 1.7F);
               var16 = v(3.3F, 24.0F, -1.5F);
            }

            var21 = 0.02F * var10;
         } else {
            this.torso(-0.03F + 0.007F * var9, 0.0F, 0.4F, 0.0F);
            if (var7) {
               this.torso(0.05F + 0.007F * var9, 0.0F, 0.4F, 0.0F);
               var20 = frame(this.back.transform(v(0.3F, 1.0F, -0.22F)), this.back.transform(v(0.2F, -0.2F, -1.0F)));
               var11 = this.onBack(-1.3F, 9.4F + 0.08F * var9, -5.2F);
               var12 = new Vector3f(var11).add(this.back.transform(v(1.9F, 0.9F, -0.8F)));
               var13.set(-1.0F, 0.55F, 0.15F);
               var14.set(1.0F, 0.55F, 0.15F);
            } else if (var8) {
               Vector3f var30 = v(-0.05F, -1.0F, 0.03F).normalize();
               Vector3f var34 = v(-8.6F, 24.0F, -2.6F);
               var20 = frame(var30, v(0.35F, 0.0F, 1.0F));
               var11 = new Vector3f(var34).add(new Vector3f(var30).mul(var6.butt)).sub(var20.transform(v(0.0F, var6.barrel, 0.0F)));
               var19 = new Vector3f(var34).add(new Vector3f(var30).mul(18.5F)).add(0.9F, 0.0F, -0.3F);
               var12 = this.onBack(4.9F, 9.2F + 0.08F * var9, -1.8F);
               var13.set(-0.5F, 1.0F, 0.3F);
               var14.set(1.0F, 0.05F, 0.55F);
            } else {
               float var31 = Math.max(0.78F, Math.min(0.93F, 19.0F / var6.muzzle));
               float var35 = (float)Math.sqrt(1.0F - var31 * var31);
               float var37 = Math.max(0.0F, Math.min(0.72F, 0.72F - 0.09F * (var6.muzzle - 17.0F)));
               Vector3f var26 = this.back.transform(v(-var37 * var35, -var31, -((float)Math.sqrt(1.0F - var37 * var37)) * var35));
               var20 = frame(var26, this.back.transform(v(0.1F, -var35, var31)));
               var11 = this.onBack(-6.9F, 12.6F + 0.1F * var9, -2.6F).add(new Vector3f(var26).normalize().mul(Math.min(7.6F, var6.butt)));
               var12 = this.onBack(2.4F, 4.6F + 0.1F * var9, -5.0F);
               var14.set(1.0F, 0.75F, 0.1F);
               var13.set(-0.6F, 0.7F, 0.6F);
            }

            var15 = v(-3.7F, 24.0F, 0.9F);
            var16 = v(3.5F, 24.0F, -0.9F);
            var21 = -0.03F + 0.02F * var10;
         }

         if (var19 == null) {
            var19 = new Vector3f(var11).add(var20.transform(v(0.0F, -1.15F, 0.35F)));
         }

         this.grip.set(var11);
         this.turn.set(var20);
         this.palmRight.set(var19);
         this.palmLeft.set(var12);
         double[] var32 = this.numbers;
         var32[0] = var3;
         var32[1] = this.neck.x;
         var32[2] = this.neck.y;
         var32[3] = this.neck.z;
         var32[6] = 1.0;
         var32[7] = var21;
         var32[8] = Math.max(-50.0F, Math.min(50.0F, wrap(var4 - var3))) * (float) (Math.PI / 180.0);
         var32[9] = var22;
         var32[10] = 0.0;
         this.limb(0, this.onBack(-6.0F, 2.0F, 0.0F), var19, this.back.transform(var13), true);
         this.limb(1, this.onBack(6.0F, 2.0F, 0.0F), var12, this.back.transform(var14), true);
         this.limb(2, this.onBack(-2.1F, 12.0F, 0.0F), var15, var17.normalize(), false);
         this.limb(3, this.onBack(2.1F, 12.0F, 0.0F), var16, var18.normalize(), false);
         this.keep(var5, 0.0F);
      }
   }

   private static Vector3f bow(Vector3f var0, Vector3f var1, float var2, float var3, float var4) {
      float var5 = 4.0F * var2 * (1.0F - var2);
      return new Vector3f(var0).lerp(var1, var2).add(var3 * var5, 0.0F, var4 * var5);
   }

   private static float pulse(float var0, float var1, float var2) {
      float var3 = (var0 - var1) / var2;
      return Math.abs(var3) >= 1.0F ? 0.0F : (1.0F - var3 * var3) * (1.0F - var3 * var3);
   }

   private static Vector3f reach(Vector3f var0, Vector3f var1, Vector3f var2, float var3) {
      return along(var0, var1, 99.0F, var2, var3);
   }

   private static Vector3f along(Vector3f var0, Vector3f var1, float var2, Vector3f var3, float var4) {
      Vector3f var5 = new Vector3f(var0).sub(var3);
      float var6 = var5.dot(var1);
      float var7 = var5.lengthSquared() - var4 * var4;
      float var8 = var6 * var6 - var7;
      float var9 = var8 <= 0.0F ? -var6 : -var6 + (float)Math.sqrt(var8);
      return new Vector3f(var0).add(new Vector3f(var1).mul(Math.min(var2, var9)));
   }

   private void leg(GunBody.Want var1, boolean var2, float var3, float var4, Vector3f var5, Vector3f var6) {
      int var7 = var2 ? 1 : 0;
      float var8 = var2 ? 1.0F : -1.0F;
      float var9 = Math.max(this.raise[0], this.aim[0]);
      float var10 = Math.min(1.0F, this.move[0] * 1.25F);
      float var11 = this.crouch[0];
      float var12 = this.kneel[0];
      float var13 = smooth(this.own);
      float var14 = 2.5F + 0.5F * var9 * this.taken[0] + 0.7F * var11;
      float var15 = (var2 ? -1.1F - 1.0F * var9 : 1.0F + 1.1F * var9) * this.taken[0] * (1.0F - this.run[0]);
      Vector3f var16 = v(var8 * var14, 24.0F, var15);
      var16.lerp(var2 ? v(2.7F, 24.0F, -5.0F) : v(-2.5F, 23.4F, 6.6F), var12);
      float var17 = -wrap(this.foot[var7] - var3) * (float) (Math.PI / 180.0) * (1.0F - var10);
      var16.rotateY(var17);
      var16.y = var16.y - 1.7F * (float)Math.sin(Math.PI * smooth(this.stepped[var7])) * (1.0F - var10);
      float var18 = Math.max(0.3F, this.move[0] * 2.6F + 2.4F * this.run[0]);
      float var19 = this.phase + (var2 ? 0.5F : 0.0F);
      var19 -= (float)Math.floor(var19);
      float var20 = this.speedNow;
      float var21 = stands(var20);
      float var22 = stride(var20) * (1.0F - 0.22F * Math.abs(this.side[0]));
      float var23;
      float var24;
      if (var19 < var21) {
         var23 = var22 * (1.0F - 2.0F * var19 / var21);
         var24 = 0.0F;
      } else {
         float var25 = (var19 - var21) / (1.0F - var21);
         var23 = -var22 + 2.0F * var22 * smooth(var25);
         float var26 = 0.8F + 0.38F * var20 + 1.5F * this.run[0];
         var24 = var26 * (float)Math.sin(Math.PI * Math.pow(var25, 0.72)) * (1.0F - 0.35F * var11);
      }

      Vector3f var30 = v(var8 * (2.1F + 0.6F * var11) + var23 * this.side[0], 24.0F - var24, -var23 * this.ahead[0] + 0.6F * var11);
      var16.lerp(var30, var10);
      var16.lerp(var2 ? v(2.5F, 21.2F, -3.4F) : v(-2.5F, 22.4F, 3.2F), this.air[0]);
      double var31 = Math.cos(var1.swing * 0.6662F + (var2 ? Math.PI : 0.0)) * 0.62 * var1.swingAmount;
      var5.set(v(var8 * 2.0F, 12.0F + 12.0F * (float)Math.cos(var31), 12.0F * (float)Math.sin(var31)).lerp(var16, var13));
      float var28 = this.side[0] * var10 * (this.ahead[0] < 0.0F ? -0.45F : 0.45F);
      var6.set(var8 * (0.16F + 0.1F * var11) + var28, -0.05F, -1.0F);
      var6.rotateY(var17 * 0.85F);
      if (var12 > 0.01F) {
         var6.lerp(var2 ? v(0.18F, -0.7F, -1.0F) : v(-0.14F, 0.9F, -1.0F), var12);
      }

      var6.normalize();
   }

   void speed(float var1, float var2) {
      this.speedNow = this.speedNow + (Math.min(7.0F, var1) - this.speedNow) * (1.0F - (float)Math.exp(-var2 * 10.0F));
   }

   private void limb(int var1, Vector3f var2, Vector3f var3, Vector3f var4, boolean var5) {
      Vector3f var6 = var2;
      if (var5) {
         float var7 = var1 == 0 ? 1.0F : -1.0F;
         float var8 = Math.max(0.0F, Math.min(1.0F, (var3.x - var2.x) * var7 / 7.0F));
         var2 = new Vector3f(var2).add(this.back.transform(v(1.7F * var8 * var7, 0.5F * var8, -0.9F * var8)));
         Vector3f var9 = new Vector3f(var3).sub(var2);
         float var10 = var9.length();
         float var11 = Math.max(1.2F, Math.min(8.98F, var10));
         float var12 = (-9.0F + var11 * var11) / (2.0F * var11);
         float var13 = (float)Math.sqrt(Math.max(0.0F, 16.0F - var12 * var12));
         if (var10 < 0.001F) {
            var9.set(0.0F, 1.0F, 0.0F);
         }

         var9.normalize();
         Vector3f var14 = new Vector3f(var4).sub(new Vector3f(var9).mul(var4.dot(var9)));
         if (var14.lengthSquared() < 1.0E-6F) {
            var14.set(1.0F, 0.0F, 0.0F);
         }

         Vector3f var15 = new Vector3f(var9).mul(var12).add(var14.normalize().mul(var13));
         var6 = new Vector3f(var2).sub(new Vector3f(var15).normalize().mul(2.0F));
         var4 = var15.add(var2).sub(var6);
      }

      int var17 = 11 + 9 * var1;
      this.numbers[var17] = var6.x;
      this.numbers[var17 + 1] = var6.y;
      this.numbers[var17 + 2] = var6.z;
      this.numbers[var17 + 3] = var3.x;
      this.numbers[var17 + 4] = var3.y;
      this.numbers[var17 + 5] = var3.z;
      this.numbers[var17 + 6] = var4.x;
      this.numbers[var17 + 7] = var4.y;
      this.numbers[var17 + 8] = var4.z;
   }

   static final class Carried {
      Object gun;
      GunBody.Shape shape = new GunBody.Shape();
      float out;
      int place;
   }

   static final class Shape {
      int kind = 0;
      float muzzle = 16.0F;
      float butt = 7.0F;
      float barrel = 1.7F;
      float sight = 2.6F;
      float fore = 8.0F;
      float mag = 2.6F;
      boolean shells;
      boolean pump;
      boolean bolt;

      float length() {
         return this.muzzle + this.butt;
      }
   }

   static final class Still {
      final double[] numbers = new double[47];
      final Vector3f grip = new Vector3f();
      final Vector3f neck = new Vector3f();
      final Vector3f right = new Vector3f();
      final Vector3f left = new Vector3f();
      final Quaternionf turn = new Quaternionf();
      final Quaternionf back = new Quaternionf();
      float eye;
   }

   static final class Want {
      float yaw;
      float pitch;
      float bodyYaw;
      boolean aim;
      boolean raise;
      boolean run;
      boolean crouch;
      boolean ground = true;
      float dx;
      float dz;
      final Vector3f handle = new Vector3f();
      float reach;
      float smoke;
      float swing;
      float swingAmount;
      float reload = -1.0F;
      float bolt = -1.0F;
      boolean emptyReload;
      float pack;
      float vest;
   }
}
