package com.flpv.inbound.client.fx.particle;

import com.flpv.inbound.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import org.jetbrains.annotations.Nullable;

public final class Fx {
   private Fx() {
   }

   public static Fx.Spec smoke() {
      return new Fx.Spec(Fx.Kind.SMOKE);
   }

   public static Fx.Spec fire() {
      return new Fx.Spec(Fx.Kind.FIRE).color(16773312, 8394760).alpha(0.9F).fadeFrom(0.3F);
   }

   public static Fx.Spec spark() {
      return new Fx.Spec(Fx.Kind.SPARK).color(16774352, 11544576).size(0.12F, 0.08F).fadeFrom(0.5F).streak(2.0F);
   }

   public static Fx.Spec flash() {
      return new Fx.Spec(Fx.Kind.FLASH).color(16774880, 16748592).fadeFrom(0.1F).alpha(1.0F);
   }

   public static Fx.Spec ring() {
      return new Fx.Spec(Fx.Kind.RING).color(14736598, 13156534).fadeFrom(0.35F).alpha(0.55F).drag(1.0F);
   }

   public static Fx.Spec fireball() {
      return new Fx.Spec(Fx.Kind.FIREBALL).alpha(1.0F).fadeIn(0).fadeFrom(0.55F).drag(0.94F).wind(0.3F).spin(0.006F);
   }

   public static Fx.Spec flake(boolean var0) {
      return new Fx.Spec(Fx.Kind.FLAKE).paper(var0).alpha(1.0F).fadeIn(4).fadeFrom(0.85F).drag(0.9F).gravity(0.004F).wind(0.0F).spin(0.12F).collide();
   }

   public static float density(Vec3 var0) {
      Minecraft var1 = Minecraft.getInstance();
      float var2 = var1.options.particles().get() == ParticleStatus.ALL
         ? 1.0F
         : (var1.options.particles().get() == ParticleStatus.DECREASED ? 0.6F : 0.3F);
      double var3 = var1.gameRenderer.getMainCamera().getPosition().distanceTo(var0);
      if (var3 > 160.0) {
         var2 *= (float)Math.max(0.35, 160.0 / var3);
      }

      return var2;
   }

   public static int count(int var0, Vec3 var1) {
      return var0 <= 0 ? 0 : Math.max(1, Math.round(var0 * density(var1)));
   }

   public static void registerProviders(RegisterParticleProvidersEvent var0) {
      var0.registerSpecial((ParticleType)ModParticles.SMOKE.get(), provider(Fx.Kind.SMOKE));
      var0.registerSpecial((ParticleType)ModParticles.FIRE.get(), provider(Fx.Kind.FIRE));
      var0.registerSpecial((ParticleType)ModParticles.SPARK.get(), provider(Fx.Kind.SPARK));
      var0.registerSpecial((ParticleType)ModParticles.FLASH.get(), provider(Fx.Kind.FLASH));
      var0.registerSpecial((ParticleType)ModParticles.RING.get(), provider(Fx.Kind.RING));
      var0.registerSpecial((ParticleType)ModParticles.NONE.get(), (var0x, var1, var2, var4, var6, var8, var10, var12) -> null);
   }

   private static ParticleProvider<SimpleParticleType> provider(Fx.Kind var0) {
      return (var1, var2, var3, var5, var7, var9, var11, var13) -> {
         (switch (var0) {
            case SMOKE -> smoke().size(1.0F, 4.0F).life(120).rise(0.004F);
            case FIRE -> fire().size(0.8F, 1.6F).life(20).rise(0.01F);
            case SPARK -> spark().life(30).gravity(0.04F);
            case FLASH -> flash().size(4.0F, 6.0F).life(4);
            case RING -> ring().size(1.0F, 20.0F).life(20);
            case FIREBALL -> fireball().size(5.0F, 5.5F).life(16);
            case FLAKE -> flake(false).size(0.06F, 0.06F).life(200);
         }).vel(var9, var11, var13).spawn(var2, var3, var5, var7);
         return null;
      };
   }

   public static enum Kind {
      SMOKE(true, false, FxBudget.CLOUD),
      FIRE(false, false, FxBudget.CLOUD),
      SPARK(false, true, FxBudget.SPARK),
      FLASH(false, true, FxBudget.FLASH),
      RING(true, false, FxBudget.GROUND),
      FIREBALL(false, false, FxBudget.CLOUD),
      FLAKE(true, false, FxBudget.ASH);

      final boolean lit;
      final boolean additive;
      final FxBudget budget;

      private Kind(boolean var3, boolean var4, FxBudget var5) {
         this.lit = var3;
         this.additive = var4;
         this.budget = var5;
      }
   }

   public static final class Spec implements Cloneable {
      final Fx.Kind kind;
      double vx;
      double vy;
      double vz;
      float size0 = 1.0F;
      float size1 = 1.0F;
      boolean growFast;
      int life = 40;
      float r0 = 1.0F;
      float g0 = 1.0F;
      float b0 = 1.0F;
      float r1 = 1.0F;
      float g1 = 1.0F;
      float b1 = 1.0F;
      float colorCurve = 1.0F;
      float alpha = 0.8F;
      int fadeIn = 3;
      int fadeAfter;
      float fadeFrom = 0.55F;
      float glow;
      float glowTicks = 10.0F;
      float drag = 0.96F;
      float rise;
      float gravity;
      float wind = 1.0F;
      float spin = 0.03F;
      float driftX;
      float driftZ;
      @Nullable
      Fx.Thermal thermal;
      boolean paper;
      boolean prelit;
      float hdr = 1.0F;
      boolean collide;
      boolean smooth;
      float chainX;
      float chainY;
      float chainZ;
      float chainGap;
      float streak;
      Fx.Spec trail;
      float trailStep = 0.8F;
      float trailUntil = 0.7F;
      FxBudget budget;

      Spec(Fx.Kind var1) {
         this.kind = var1;
         this.budget = var1.budget;
      }

      public Fx.Spec copy() {
         try {
            return (Fx.Spec)this.clone();
         } catch (CloneNotSupportedException var2) {
            throw new AssertionError(var2);
         }
      }

      public Fx.Spec vel(double var1, double var3, double var5) {
         this.vx = var1;
         this.vy = var3;
         this.vz = var5;
         return this;
      }

      public Fx.Spec vel(Vec3 var1) {
         return this.vel(var1.x, var1.y, var1.z);
      }

      public Fx.Spec size(float var1, float var2) {
         this.size0 = var1;
         this.size1 = var2;
         return this;
      }

      public Fx.Spec growFast() {
         this.growFast = true;
         return this;
      }

      public Fx.Spec life(int var1) {
         this.life = var1;
         return this;
      }

      public Fx.Spec color(int var1, int var2) {
         this.r0 = (var1 >> 16 & 0xFF) / 255.0F;
         this.g0 = (var1 >> 8 & 0xFF) / 255.0F;
         this.b0 = (var1 & 0xFF) / 255.0F;
         this.r1 = (var2 >> 16 & 0xFF) / 255.0F;
         this.g1 = (var2 >> 8 & 0xFF) / 255.0F;
         this.b1 = (var2 & 0xFF) / 255.0F;
         return this;
      }

      public Fx.Spec color(float var1, float var2, float var3) {
         this.r0 = this.r1 = var1;
         this.g0 = this.g1 = var2;
         this.b0 = this.b1 = var3;
         return this;
      }

      public Fx.Spec color(float[] var1, float[] var2) {
         this.r0 = var1[0];
         this.g0 = var1[1];
         this.b0 = var1[2];
         this.r1 = var2[0];
         this.g1 = var2[1];
         this.b1 = var2[2];
         return this;
      }

      public Fx.Spec prelit() {
         this.prelit = true;
         return this;
      }

      public Fx.Spec hdr(double var1) {
         this.hdr = (float)Math.max(1.0, var1);
         return this;
      }

      public Fx.Spec colorCurve(float var1) {
         this.colorCurve = var1;
         return this;
      }

      public Fx.Spec alpha(float var1) {
         this.alpha = var1;
         return this;
      }

      public Fx.Spec fadeIn(int var1) {
         this.fadeIn = var1;
         this.fadeAfter = 0;
         return this;
      }

      public Fx.Spec fadeIn(int var1, int var2) {
         this.fadeIn = var1;
         this.fadeAfter = Math.max(0, var2);
         return this;
      }

      public Fx.Spec fadeFrom(float var1) {
         this.fadeFrom = Math.min(var1, 0.99F);
         return this;
      }

      public Fx.Spec glow(float var1, float var2) {
         this.glow = var1;
         this.glowTicks = var2;
         return this;
      }

      public Fx.Spec drag(float var1) {
         this.drag = var1;
         return this;
      }

      public Fx.Spec rise(float var1) {
         this.rise = var1;
         return this;
      }

      public Fx.Spec gravity(float var1) {
         this.gravity = var1;
         return this;
      }

      public Fx.Spec thermal(@Nullable Fx.Thermal var1) {
         this.thermal = var1;
         return this;
      }

      public Fx.Spec wind(float var1) {
         this.wind = var1;
         return this;
      }

      public Fx.Spec spin(float var1) {
         this.spin = var1;
         return this;
      }

      public Fx.Spec drift(double var1, double var3) {
         this.driftX = (float)var1;
         this.driftZ = (float)var3;
         return this;
      }

      public Fx.Spec paper(boolean var1) {
         this.paper = var1;
         return this;
      }

      public Fx.Spec collide() {
         this.collide = true;
         return this;
      }

      public Fx.Spec smooth() {
         this.smooth = true;
         return this;
      }

      public Fx.Spec chain(double var1, double var3, double var5, double var7) {
         double var9 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
         if (!(var9 < 1.0E-6) && !(var7 <= 0.0)) {
            this.chainX = (float)(var1 / var9);
            this.chainY = (float)(var3 / var9);
            this.chainZ = (float)(var5 / var9);
            this.chainGap = (float)var7;
            return this;
         } else {
            this.chainGap = 0.0F;
            return this;
         }
      }

      public Fx.Spec budget(FxBudget var1) {
         this.budget = var1;
         return this;
      }

      public Fx.Spec streak(float var1) {
         this.streak = var1;
         return this;
      }

      public Fx.Spec trail(Fx.Spec var1, float var2, float var3) {
         this.trail = var1;
         this.trailStep = var2;
         this.trailUntil = var3;
         return this;
      }

      public void spawn(Level var1, double var2, double var4, double var6) {
         if (var1 instanceof ClientLevel var8) {
            FxPool.INSTANCE.spawn(this, var8, var2, var4, var6, 1.0F, 1.0F);
         }
      }

      public void spawn(Level var1, Vec3 var2) {
         this.spawn(var1, var2.x, var2.y, var2.z);
      }
   }

   public interface Thermal {
      double lift(double var1);
   }
}
