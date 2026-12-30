package com.flpv.inbound.client.fx.particle;

import com.flpv.inbound.client.far.FarSprites;
import com.flpv.inbound.client.fx.ClientAir;
import com.flpv.inbound.client.fx.layer.FxAtlas;
import com.flpv.inbound.client.fx.layer.FxFrame;
import com.flpv.inbound.client.fx.layer.FxQuads;
import com.flpv.inbound.util.Air;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public final class FxParticle {
   private static final double MAX_COLLISION_SPEED_SQR = 10000.0;
   private static final double HALF = 0.1;
   private static final double HEIGHT = 0.2;
   Fx.Kind kind;
   FxBudget budget;
   private float size0;
   private float size1;
   private boolean growFast;
   private int life;
   private float r0;
   private float g0;
   private float b0;
   private float r1;
   private float g1;
   private float b1;
   private float colorCurve;
   private float alpha;
   private int fadeIn;
   private int fadeAfter;
   private float fadeFrom;
   private float glow;
   private float glowTicks;
   private float drag;
   private float rise;
   private float gravity;
   private float wind;
   private float driftX;
   private float driftZ;
   @Nullable
   private Fx.Thermal thermal;
   private boolean paper;
   private boolean prelit;
   private float hdr;
   private boolean collide;
   private boolean smooth;
   private float chainX;
   private float chainY;
   private float chainZ;
   private float chainGap;
   private float streak;
   private Fx.Spec trail;
   private float trailStep;
   private float trailUntil;
   double x;
   double y;
   double z;
   double xo;
   double yo;
   double zo;
   private double xd;
   private double yd;
   private double zd;
   private int age;
   private float roll;
   private float oRoll;
   private float spin;
   private int variant;
   private boolean onGround;
   private boolean stopped;
   private int worldLight;
   boolean dead;
   private float quadSize;
   private float rCol;
   private float gCol;
   private float bCol;
   private float aCol;
   static final float DENSE = 0.7F;

   void init(Fx.Spec var1, double var2, double var4, double var6, float var8, float var9, RandomSource var10, ClientLevel var11) {
      this.kind = var1.kind;
      this.budget = var1.budget;
      this.size0 = var1.size0 * var8;
      this.size1 = var1.size1 * var9;
      this.growFast = var1.growFast;
      this.life = Math.max(1, var1.life);
      this.r0 = var1.r0;
      this.g0 = var1.g0;
      this.b0 = var1.b0;
      this.r1 = var1.r1;
      this.g1 = var1.g1;
      this.b1 = var1.b1;
      this.colorCurve = var1.colorCurve;
      this.alpha = var1.alpha;
      this.fadeIn = var1.fadeIn;
      this.fadeAfter = var1.fadeAfter;
      this.fadeFrom = var1.fadeFrom;
      this.glow = var1.glow;
      this.glowTicks = var1.glowTicks;
      this.drag = var1.drag;
      this.rise = var1.rise;
      this.gravity = var1.gravity;
      this.wind = var1.wind;
      this.driftX = var1.driftX;
      this.driftZ = var1.driftZ;
      this.thermal = var1.thermal;
      this.paper = var1.paper;
      this.prelit = var1.prelit;
      this.hdr = var1.hdr;
      this.collide = var1.collide;
      this.smooth = var1.smooth;
      this.chainX = var1.chainX;
      this.chainY = var1.chainY;
      this.chainZ = var1.chainZ;
      this.chainGap = var1.chainGap;
      this.streak = var1.streak;
      this.trail = var1.trail;
      this.trailStep = var1.trailStep;
      this.trailUntil = var1.trailUntil;
      this.x = this.xo = var2;
      this.y = this.yo = var4;
      this.z = this.zo = var6;
      this.xd = var1.vx;
      this.yd = var1.vy;
      this.zd = var1.vz;
      this.age = 0;
      this.variant = var10.nextInt(this.kind == Fx.Kind.SMOKE ? 4 : 8);
      this.roll = this.oRoll = var10.nextFloat() * (float) (Math.PI * 2);
      this.spin = var1.spin * (var10.nextFloat() - 0.5F) * 2.0F;
      this.onGround = this.stopped = this.dead = false;
      this.worldLight = this.light(var11);
      this.quadSize = this.size0;
   }

   void tick(ClientLevel var1, FxPool var2) {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      this.oRoll = this.roll;
      if (this.age++ >= this.life) {
         this.dead = true;
      } else {
         if (this.thermal != null) {
            this.yd = this.thermal.lift(this.age) - this.thermal.lift(this.age - 1);
         } else {
            this.yd = this.yd + (this.rise * (0.15 + 0.85 * Math.exp(-this.age / 40.0)) - this.gravity);
         }

         Air var3 = ClientAir.now();
         double var4 = this.wind == 0.0F ? 0.0 : var3.speed(this.y) / 20.0 * this.wind * (1.0F - this.drag) / this.drag;
         this.xd = this.xd + (var3.wind().x() * var4 + this.driftX);
         this.zd = this.zd + (var3.wind().z() * var4 + this.driftZ);
         if (this.kind == Fx.Kind.FLAKE && !this.onGround) {
            this.xd = this.xd + 0.003 * Mth.sin(this.age * 0.21F + this.variant);
            this.zd = this.zd + 0.003 * Mth.cos(this.age * 0.17F + this.variant * 1.3F);
         }

         this.move(var1, this.xd, this.yd, this.zd);
         this.xd = this.xd * this.drag;
         this.yd = this.yd * this.drag;
         this.zd = this.zd * this.drag;
         this.roll = this.roll + this.spin;
         if (this.kind != Fx.Kind.FLAKE) {
            this.spin *= 0.985F;
         } else if (this.onGround) {
            this.spin = 0.0F;
         }

         if (this.onGround && this.collide) {
            this.xd *= 0.7;
            this.zd *= 0.7;
         }

         this.worldLight = this.light(var1);
         if (this.kind == Fx.Kind.SPARK && this.trail != null) {
            this.tail(var1, var2);
         }
      }
   }

   private void tail(ClientLevel var1, FxPool var2) {
      float var3 = (float)this.age / this.life;
      if (!(var3 > this.trailUntil)) {
         double var4 = this.x - this.xo;
         double var6 = this.y - this.yo;
         double var8 = this.z - this.zo;
         int var10 = Mth.clamp((int)(Math.sqrt(var4 * var4 + var6 * var6 + var8 * var8) / this.trailStep), 1, 6);

         for (int var11 = 0; var11 < var10; var11++) {
            double var12 = (var11 + var2.random.nextDouble()) / var10;
            var2.spawn(this.trail, var1, this.xo + var4 * var12, this.yo + var6 * var12, this.zo + var8 * var12, 1.0F - 0.6F * var3, 1.0F - 0.5F * var3);
         }
      }
   }

   private void move(ClientLevel var1, double var2, double var4, double var6) {
      if (!this.stopped) {
         double var8 = var2;
         double var10 = var4;
         double var12 = var6;
         if (this.collide && (var2 != 0.0 || var4 != 0.0 || var6 != 0.0) && var2 * var2 + var4 * var4 + var6 * var6 < 10000.0) {
            Vec3 var14 = Entity.collideBoundingBox(
               (Entity)null,
               new Vec3(var2, var4, var6),
               new AABB(this.x - 0.1, this.y, this.z - 0.1, this.x + 0.1, this.y + 0.2, this.z + 0.1),
               var1,
               List.of()
            );
            var2 = var14.x;
            var4 = var14.y;
            var6 = var14.z;
         }

         this.x += var2;
         this.y += var4;
         this.z += var6;
         if (Math.abs(var10) >= 1.0E-5F && Math.abs(var4) < 1.0E-5F) {
            this.stopped = true;
         }

         this.onGround = var10 != var4 && var10 < 0.0;
         if (var8 != var2) {
            this.xd = 0.0;
         }

         if (var12 != var6) {
            this.zd = 0.0;
         }
      }
   }

   private int light(ClientLevel var1) {
      if (!this.kind.lit) {
         return 15728880;
      } else {
         BlockPos var2 = BlockPos.containing(this.x, this.y, this.z);
         return var1.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(var2.getX()), SectionPos.blockToSectionCoord(var2.getZ()))
            ? LevelRenderer.getLightColor(var1, var2)
            : 15728640;
      }
   }

   private float heat(float var1) {
      return this.glow <= 0.0F ? 0.0F : this.glow * (float)Math.exp(-(this.age + var1) / Math.max(1.0F, this.glowTicks));
   }

   private void update(float var1) {
      float var2 = Mth.clamp((this.age + var1) / this.life, 0.0F, 1.0F);
      float var3 = 1.0F - (1.0F - var2) * (1.0F - var2) * (1.0F - var2) * (this.growFast ? 1.0F - var2 : 1.0F);
      this.quadSize = this.size0 + (this.size1 - this.size0) * var3;
      float var4 = (float)Math.pow(var2, this.colorCurve);
      float var5 = Mth.lerp(var4, this.r0, this.r1);
      float var6 = Mth.lerp(var4, this.g0, this.g1);
      float var7 = Mth.lerp(var4, this.b0, this.b1);
      float var8 = this.heat(var1);
      if (var8 > 0.0F && this.kind.lit) {
         var5 = Math.min(1.0F, var5 + var8 * 1.0F);
         var6 = Math.min(1.0F, var6 + var8 * 0.45F);
         var7 = Math.min(1.0F, var7 + var8 * 0.12F);
      }

      if (this.prelit) {
         float var9 = this.openSky();
         var5 *= var9;
         var6 *= var9;
         var7 *= var9;
      }

      this.rCol = var5;
      this.gCol = var6;
      this.bCol = var7;
      float var12 = this.age + var1 - this.fadeAfter;
      float var10 = var12 < 0.0F ? 0.0F : (this.fadeIn <= 0 ? 1.0F : Mth.clamp(var12 / this.fadeIn, 0.0F, 1.0F));
      float var11 = var2 < this.fadeFrom ? 1.0F : 1.0F - (var2 - this.fadeFrom) / (1.0F - this.fadeFrom);
      this.aCol = this.alpha * var10 * Math.max(0.0F, var11);
   }

   private float openSky() {
      float var1 = Math.max(LightTexture.sky(this.worldLight), LightTexture.block(this.worldLight)) / 15.0F;
      return var1 / (4.0F - 3.0F * var1);
   }

   private int lightColor(float var1) {
      if (this.kind.lit && !this.prelit) {
         int var2 = Math.max(LightTexture.block(this.worldLight), (int)(this.heat(var1) * 15.0F));
         return LightTexture.pack(var2, LightTexture.sky(this.worldLight));
      } else {
         return 15728880;
      }
   }

   double reach() {
      double var1 = Math.sqrt(this.xd * this.xd + this.yd * this.yd + this.zd * this.zd);
      return Math.max(this.size0, this.size1) + var1 * (1.0F + this.streak);
   }

   static float chainShare(float var0, float var1, float var2) {
      float var3 = var1 * var2;
      if (var3 <= 1.0E-6F) {
         return 1.0F;
      } else {
         float var4 = Mth.clamp(var0 / var3 - 1.0F, 0.0F, 1.0F);
         return var4 * var4 * (3.0F - 2.0F * var4);
      }
   }

   void emit(FxFrame var1, FxQuads var2, float var3) {
      this.update(var3);
      if (!(this.aCol <= 0.004F)) {
         double var4 = Mth.lerp(var3, this.xo, this.x) - var1.cam.x;
         double var6 = Mth.lerp(var3, this.yo, this.y) - var1.cam.y;
         double var8 = Mth.lerp(var3, this.zo, this.z) - var1.cam.z;
         double var10 = Math.sqrt(var4 * var4 + var6 * var6 + var8 * var8);
         float var12 = this.aCol * var1.haze(var10, var6) * var1.near(var10);
         if (!(var12 <= 0.004F)) {
            if (this.chainGap > 0.0F) {
               double var13 = var10 < 1.0E-6 ? 1.0 : (var4 * this.chainX + var6 * this.chainY + var8 * this.chainZ) / var10;
               var12 *= chainShare(1.4F * this.quadSize, this.chainGap, (float)Math.sqrt(Math.max(0.0, 1.0 - var13 * var13)));
               if (var12 <= 0.004F) {
                  return;
               }
            }

            int var24 = this.lightColor(var3);
            float var14 = var1.fog(var4, var6, var8);
            float var15 = this.rCol * var12;
            float var16 = this.gCol * var12;
            float var17 = this.bCol * var12;
            float var18 = this.kind.additive ? 0.0F : var12;
            FxAtlas.Sprite var19 = this.sprite(var3);
            FxQuads.Part var20 = var2.part(
               this.budget == FxBudget.DEBRIS
                  ? FxQuads.Part.DEBRIS
                  : (this.kind != Fx.Kind.FIRE && this.kind != Fx.Kind.FIREBALL ? FxQuads.Part.PARTICLES : FxQuads.Part.FIRE)
            );
            var2.nearestTexels(!this.smooth);
            var2.opacity(var12);
            var2.emission(this.kind.lit ? 0.0F : this.hdr);
            switch (this.kind) {
               case SPARK:
                  this.streak(var2, var19, (float)var4, (float)var6, (float)var8, (float)var10, var15, var16, var17, var24, var14);
                  break;
               case FLAKE:
                  float var21 = Mth.lerp(var3, this.oRoll, this.roll);
                  float var22 = Math.max(0.12F, Math.abs(Mth.cos(var21 * 2.3F + this.variant)));
                  var2.billboard(
                     (float)var4,
                     (float)var6,
                     (float)var8,
                     (float)var10,
                     this.quadSize,
                     this.quadSize * var22 * (this.paper ? 0.7F : 1.0F),
                     var21,
                     var19,
                     var15,
                     var16,
                     var17,
                     var18,
                     0.0F,
                     1.0F,
                     var24,
                     var14
                  );
                  break;
               case RING:
                  this.ring(var2, var19, (float)var4, (float)var6, (float)var8, (float)var10, var15, var16, var17, var18, var24, var14);
                  break;
               default:
                  float var23 = this.kind == Fx.Kind.FIREBALL ? (float)FarSprites.front(var10, 0.5 * this.quadSize / 1.3) : 1.0F;
                  var2.billboard(
                     (float)var4 * var23,
                     (float)var6 * var23,
                     (float)var8 * var23,
                     (float)var10,
                     this.quadSize * var23,
                     Mth.lerp(var3, this.oRoll, this.roll),
                     var19,
                     var15,
                     var16,
                     var17,
                     var18,
                     this.quadSize * 0.5F,
                     1.0F,
                     var24,
                     var14
                  );
            }

            var2.emission(0.0F);
            var2.part(var20);
         }
      }
   }

   private FxAtlas.Sprite sprite(float var1) {
      return switch (this.kind) {
         case SPARK -> FxAtlas.spark();
         case FLAKE -> this.paper ? FxAtlas.paper() : FxAtlas.flake();
         case RING -> FxAtlas.ring();
         case SMOKE -> FxAtlas.smoke(this.variant * 4 + Mth.clamp((int)(((float)this.age / this.life - 0.35F) / 0.65F * 4.0F), 0, 3));
         case FIRE -> FxAtlas.fire(this.variant);
         case FLASH -> FxAtlas.flash();
         case FIREBALL -> FxAtlas.ball((this.age + var1) / this.life);
      };
   }

   private void streak(
      FxQuads var1, FxAtlas.Sprite var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10, float var11
   ) {
      Vector3f var12 = new Vector3f((float)this.xd, (float)this.yd, (float)this.zd).mul(-this.streak);
      float var13 = var12.length();
      float var14 = this.quadSize;
      if (var13 < var14 * 1.5F) {
         var1.billboard(var3, var4, var5, var6, var14, 0.0F, var2, var7, var8, var9, 0.0F, var14, 1.0F, var10, var11);
      } else {
         Vector3f var15 = new Vector3f(var12).cross(-var3, -var4, -var5);
         if (!(var15.lengthSquared() < 1.0E-8F)) {
            var15.normalize().mul(var14);
            float var16 = var3 + var12.x;
            float var17 = var4 + var12.y;
            float var18 = var5 + var12.z;
            float var19 = var2.u0();
            float var20 = var2.u1();
            float var21 = var2.v0();
            float var22 = var2.v1();
            float var23 = (var19 + var20) / 2.0F;
            var1.quad(var6);
            var1.vertex(var3 - var15.x, var4 - var15.y, var5 - var15.z, var19, var22, var7, var8, var9, 0.0F, var14, 1.0F, var10, var11);
            var1.vertex(var3 + var15.x, var4 + var15.y, var5 + var15.z, var19, var21, var7, var8, var9, 0.0F, var14, 1.0F, var10, var11);
            var1.opacity(0.0F);
            var1.vertex(var16 + var15.x * 0.3F, var17 + var15.y * 0.3F, var18 + var15.z * 0.3F, var23, var21, 0.0F, 0.0F, 0.0F, 0.0F, var14, 1.0F, var10, var11);
            var1.vertex(var16 - var15.x * 0.3F, var17 - var15.y * 0.3F, var18 - var15.z * 0.3F, var23, var22, 0.0F, 0.0F, 0.0F, 0.0F, var14, 1.0F, var10, var11);
         }
      }
   }

   private void ring(
      FxQuads var1,
      FxAtlas.Sprite var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      int var11,
      float var12
   ) {
      float var13 = this.quadSize;
      float var14 = 0.125F;
      float var15 = var2.u0();
      float var16 = var2.u1();
      float var17 = var2.v0();
      float var18 = var2.v1();
      var1.quad(var6);
      var1.vertex(var3 - var13, var4, var5 - var13, var15, var17, var7, var8, var9, var10, var14, 1.0F, var11, var12);
      var1.vertex(var3 - var13, var4, var5 + var13, var15, var18, var7, var8, var9, var10, var14, 1.0F, var11, var12);
      var1.vertex(var3 + var13, var4, var5 + var13, var16, var18, var7, var8, var9, var10, var14, 1.0F, var11, var12);
      var1.vertex(var3 + var13, var4, var5 - var13, var16, var17, var7, var8, var9, var10, var14, 1.0F, var11, var12);
   }
}
