package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.far.FarBlasts;
import com.flpv.inbound.client.far.FarView;
import com.flpv.inbound.client.fx.particle.Fx;
import com.flpv.inbound.client.fx.particle.FxBudget;
import com.flpv.inbound.client.fx.smoke.BlastTarget;
import com.flpv.inbound.client.fx.smoke.CloudModel;
import com.flpv.inbound.client.fx.smoke.Ejecta;
import com.flpv.inbound.client.fx.smoke.WaterBlast;
import com.flpv.inbound.client.sound.BlastEchoes;
import com.flpv.inbound.client.sound.BlastSounds;
import com.flpv.inbound.client.sound.OwnSources;
import com.flpv.inbound.defense.InterceptorSpec;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.model.BlackBody;
import com.flpv.inbound.nuclear.model.ChemicalFront;
import com.flpv.inbound.nuclear.model.CraterModel;
import com.flpv.inbound.nuclear.model.FuelPool;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.util.Particles;
import com.flpv.inbound.warhead.BunkerCover;
import com.flpv.inbound.warhead.BunkerImpact;
import com.flpv.inbound.warhead.BuriedBlast;
import com.flpv.inbound.warhead.GroundMaterial;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;

public final class BlastEffects {
   static final double CLOD_M3 = 0.015625;
   static final int MAX_CLODS = 64;
   static final double G = 9.80665;
   static final double GRAVITY = 0.024516625;

   private BlastEffects() {
   }

   public static void blast(S2C.Blast var0) {
      if (var0.kind() == 4) {
         FarBlasts.residue(var0);
      } else {
         BlastSource field=BlastSource.of(var0);
         ru.front.field.client.FieldBlast.inbound(var0.pos(),field.chargeKg(),false,field.underground());
         CloudModel var1 = FarBlasts.add(var0);
         if (!var0.fuelApart() && var1 != null && var1.poolWatts > 0.0) {
            legacyPool(var0.pos(), var1.pool);
         }

         if (bodyOnly(var0.pos())) {
            Effects.add(new BlastEffects.Body(var0.pos(), GroundMaterial.byId(var0.material()), var0.seed(), BlastSource.of(var0)));
         } else if (FarBlasts.near(var0.pos())) {
            GroundMaterial var2 = GroundMaterial.byId(var0.material());
            if (var1 == null && var0.kind() != 2) {
               var1 = FarBlasts.model(var0);
            }

            Vec3 var3 = var0.weapon() == -1 ? null : var0.axis();
            switch (var0.kind()) {
               case 1:
                  Effects.add(new BlastEffects.Missile(var0.pos(), var2, var0.seed(), var3, var1));
                  break;
               case 2:
                  Effects.add(new BlastEffects.Bunker(var0.pos(), var2, var0.surfaceY(), var0.seed(), var1));
                  break;
               case 3:
                  Effects.add(new BlastEffects.Drone(var0.pos(), var2, var0.seed(), var3, true, var1));
                  break;
               default:
                  Effects.add(new BlastEffects.Drone(var0.pos(), var2, var0.seed(), var3, false, var1));
            }
         }
      }
   }

   public static void intercept(S2C.Intercept var0) {
      BlastSource var1 = BlastSource.air(BlastEffects.Airburst.CHARGE_KG);
      ru.front.field.client.FieldBlast.inbound(var0.pos(),var1.chargeKg(),true,false);
      CloudModel var2 = FarBlasts.airburst(var0.pos(), var1, var0.seed());
      if (bodyOnly(var0.pos())) {
         Effects.add(new BlastEffects.Body(var0.pos(), GroundMaterial.STONE, var0.seed(), var1));
      } else if (FarBlasts.near(var0.pos()) && var2 != null) {
         Effects.add(new BlastEffects.Airburst(var0.pos(), var0.seed(), var0.kill(), var2));
      }
   }

   private static boolean bodyOnly(Vec3 var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      return !FarBlasts.near(var0) && var1 != null && var1.getEyePosition().distanceTo(var0) <= 640.0;
   }

   static double flashNear(CloudModel var0) {
      return var0.heBall;
   }

   static double flashRange(CloudModel var0) {
      return flashNear(var0) * 0.85F / 0.01F;
   }

   static BlastSource thud(double var0) {
      return new BlastSource(WeaponType.BUNKER, BunkerImpact.airTnt(var0), 0.0, true, true);
   }

   static void crater(CloudModel var0, Vec3 var1, int var2, float var3) {
      double var4 = var0.source.chargeKg();
      if (var2 == 20 && var4 > 0.0) {
         double var6 = var0.target.ballistic(var4);
         if (var6 > 0.0) {
            BlastSounds.debris(var1, var6, 2.0 * CraterModel.chargeRadius(var4, var0.target.material().soil()), var3);
         }
      }
   }

   public static void bunkerImpact(S2C.BunkerImpact var0) {
      GroundMaterial var1 = GroundMaterial.byId(var0.material());
      Vec3 var2 = var0.pos();
      ClientLevel var3 = Minecraft.getInstance().level;
      final double var4 = BunkerImpact.equivalentTnt(WeaponType.BUNKER.spec().striker().article().dryMass(), var0.speed());
      if (var3 != null && !var1.isWater()) {
         double var6 = WeaponType.BUNKER.spec().striker().article().diameter();
         BlastSource var8 = new BlastSource(WeaponType.BUNKER, 0.0, 0.0, true, false);
         FarBlasts.cloud(
            var3,
            var8,
            CloudModel.dust(var8, FarBlasts.air(var3, var2), BunkerImpact.entryVolume(var6), 2.0 * var6),
            var2,
            var1,
            Double.doubleToLongBits(var2.x * 31.0 + var2.z),
            thud(var4)
         );
      }

      if (FarBlasts.near(var2)) {
         Effects.add(new BlastEffects.Timeline(var2, var1, 0L, (BlastSource)null) {
            @Override
            boolean run(ClientLevel var1, int var2x) {
               if (var2x == 0) {
                  if (this.mat.isWater()) {
                     Particles.burst(var1, ParticleTypes.SPLASH, this.pos.add(0.0, 1.0, 0.0), 2.0, 2.0, 2.0, 0.8, 400);
                  } else {
                     this.spray(var1, 1);
                  }
               }

               return var2x < 30;
            }

            @Override
            void arrive(ClientLevel var1, int var2x) {
               BlastSounds.bunkerImpact(this.pos, var4);
            }
         });
      }
   }

   public static void fuelFire(S2C.FuelFire var0) {
      ClientLevel var1 = Minecraft.getInstance().level;
      if (var1 != null && !var0.cells().isEmpty()) {
         FuelPool var2 = WeaponType.byId(var0.weapon()).spec().pool(var0.cells().size());
         long var3 = Math.max(0L, var1.getGameTime() - var0.blastTick());
         if (!(var2.seconds() <= 0.0) && !(var3 / 20.0 >= var2.seconds())) {
            FuelBurn var5 = FireSmoke.fuel(var1, var0.id(), var2, var0.cells(), var0.smothered(), var3 / 20.0);
            if (var5 != null && FarBlasts.near(var5.centre())) {
               BlastSounds.fire(var5, (int)var3);
            }
         }
      }
   }

   private static void legacyPool(Vec3 var0, FuelPool var1) {
      ClientLevel var2 = Minecraft.getInstance().level;
      if (var2 != null) {
         FuelBurn var3 = FuelBurn.at(var1, BlockPos.containing(var0));
         FireSmoke.pool(var2, var3, 0.0);
         if (FarBlasts.near(var3.centre())) {
            BlastSounds.fire(var3, 0);
         }
      }
   }

   public static void vent(final S2C.Vent var0) {
      GroundMaterial var1 = GroundMaterial.byId(var0.material());
      Vec3 var2 = var0.pos();
      ClientLevel var3 = Minecraft.getInstance().level;
      if (var3 != null) {
         BlastSource var4 = new BlastSource(WeaponType.BUNKER, var0.airKg(), 0.0, true, true);
         FarBlasts.cloud(
            var3,
            var4,
            new CloudModel(var4, FarBlasts.air(var3, var2), var1.isWater()),
            var2,
            var1,
            Double.doubleToLongBits(var2.x * 17.0 + var2.z)
         );
      }

      if (FarBlasts.near(var2)) {
         Effects.add(new BlastEffects.Timeline(var2, var1, 0L, (BlastSource)null) {
            @Override
            boolean run(ClientLevel var1, int var2x) {
               return var2x < 40;
            }

            @Override
            void arrive(ClientLevel var1, int var2x) {
               BlastSounds.vent(this.pos, var0.airKg());
            }
         });
      }
   }

   public static void collapse(S2C.Collapse var0) {
      Vec3 var1 = var0.pos();
      GroundMaterial var2 = GroundMaterial.byId(var0.material());
      ClientLevel var3 = Minecraft.getInstance().level;
      final double var4 = BuriedBlast.collapseTnt(var0.volume());
      if (var3 != null) {
         BlastSource var6 = new BlastSource(WeaponType.BUNKER, 0.0, 0.0, true, true);
         double var7 = Math.cbrt(3.0F * var0.volume() / (Math.PI * 4));
         FarBlasts.cloud(
            var3,
            var6,
            CloudModel.dust(var6, FarBlasts.air(var3, var1), var0.volume(), var7),
            var1,
            var2,
            Double.doubleToLongBits(var1.x * 13.0 + var1.z),
            thud(var4)
         );
      }

      if (FarBlasts.near(var1)) {
         Effects.add(new BlastEffects.Timeline(var1, var2, 0L, (BlastSource)null) {
            @Override
            boolean run(ClientLevel var1, int var2x) {
               return var2x < 20;
            }

            @Override
            void arrive(ClientLevel var1, int var2x) {
               BlastSounds.collapse(this.pos, var4);
            }
         });
      }
   }

   static final class Airburst extends BlastEffects.Timeline {
      static final double CHARGE_KG = InterceptorSpec.SAM.passport().warhead().tnt();
      private final CloudModel model;
      private final boolean kill;

      Airburst(Vec3 var1, long var2, boolean var4, CloudModel var5) {
         super(var1, GroundMaterial.STONE, var2, var5.source);
         this.model = var5;
         this.kill = var4;
      }

      @Override
      boolean run(ClientLevel var1, int var2) {
         if (var2 == 0) {
            this.flash(var1, this.model);

            for (int var3 = 0; var3 < 30; var3++) {
               Fx.spark()
                  .vel(Explosions.dir(this.random, -1.0).scale(0.6 + this.random.nextDouble() * 1.2))
                  .life(8 + this.random.nextInt(14))
                  .gravity(0.03F)
                  .spawn(var1, this.pos);
            }

            if (this.kill) {
               Explosions.cookoff(var1, this.pos, 2.0F, this.random);
            }

            this.litter(var1, this.model);
         }

         return var2 < 61;
      }
   }

   static final class Body extends BlastEffects.Timeline {
      Body(Vec3 var1, GroundMaterial var2, long var3, BlastSource var5) {
         super(var1, var2, var3, var5, false);
      }

      @Override
      boolean run(ClientLevel var1, int var2) {
         return var2 <= 60;
      }

      @Override
      void arrive(ClientLevel var1, int var2) {
      }
   }

   static final class Bunker extends BlastEffects.Timeline {
      private final Vec3 charge;
      private final Vec3 surface;
      private final int depth;
      private final BuriedBlast law;
      @Nullable
      private final CloudModel cloud;

      Bunker(Vec3 var1, GroundMaterial var2, float var3, long var4, @Nullable CloudModel var6) {
         super(new Vec3(var1.x, var3, var1.z), var2, var4, BlastSource.buried(var1.y, var3));
         this.charge = var1;
         this.surface = new Vec3(var1.x, var3, var1.z);
         this.depth = BunkerCover.depth((int)var3, this.charge.y);
         this.law = BlastSource.law(var1.y, var3);
         this.cloud = var6;
      }

      @Override
      boolean run(ClientLevel var1, int var2) {
         if (var2 == 0) {
            if (this.cloud != null) {
               this.flash(var1, this.cloud);
               CraterModel.Soil var4 = this.mat.soil();
               this.pieces(var1, new Ejecta(this.law.craterRadius(var4), 0.0, 0.0), this.pos, UP, this.law.craterVolume(var4));
            } else {
               this.flash(var1, this.charge, 8.0, 70.0, 0.8F);
            }

            return true;
         } else {
            if (var2 % 2 == 0 && var2 >= 2 && var2 <= 220 && this.cloud == null) {
               Particles.burst(var1, FxParticles.fallingDust(this.mat), this.charge.add(0.0, 7.0, 0.0), 7.0, 1.0, 7.0, 0.0, 14);
            }

            if (var2 <= 16 && this.depth <= this.law.fracture()) {
               this.heave(var1, var2 * 2);
            }

            if (var2 == 20 && this.cloud != null && !this.mat.isWater()) {
               CraterModel.Soil var3 = this.mat.soil();
               BlastSounds.debris(this.surface, this.law.craterVolume(var3) * 1600.0 * 0.98, 2.0 * this.law.craterRadius(var3), 0.75F);
            }

            return var2 < 240;
         }
      }

      private void heave(ClientLevel var1, double var2) {
         if (var2 == 0.0) {
            Fx.ring()
               .size(1.0F, 36.0F)
               .life(16)
               .alpha(0.4F)
               .color(Explosions.rgb(this.mat), Explosions.rgb(this.mat))
               .spawn(var1, this.surface.add(0.0, 0.3, 0.0));
         }

         for (double var4 = 0.0; var4 < 360.0; var4 += 15.0) {
            Particles.burst(
               var1, FxParticles.block(this.mat), FxParticles.ground(var1, this.surface, var4, var2).add(0.0, 0.2, 0.0), 0.7, 0.1, 0.7, 0.3, 10
            );
         }
      }

      @Override
      void arrive(ClientLevel var1, int var2) {
         if (!this.source.underground()) {
            super.arrive(var1, var2);
         } else {
            LocalPlayer var3 = Minecraft.getInstance().player;
            boolean var4 = var3 != null && var1.canSeeSky(BlockPos.containing(var3.getEyePosition()));
            BlastSounds.buried(this.source, this.pos, !var4);
         }
      }
   }

   static final class Drone extends BlastEffects.Timeline {
      private final CloudModel model;
      private final boolean rocket;
      private final BlastEffects.FragmentQueue fragments;

      Drone(Vec3 var1, GroundMaterial var2, long var3, @Nullable Vec3 var5, boolean var6, CloudModel var7) {
         super(var1, var2, var3, var7.source);
         this.rocket = var6;
         this.model = var7;
         this.fragments = new BlastEffects.FragmentQueue(var1, var5, var3, var7.source);
      }

      float radius() {
         return (float)Math.max(0.5 * this.model.fuelBall, this.model.heBall);
      }

      @Override
      boolean run(ClientLevel var1, int var2) {
         this.fragments.tick(var1, var2, this.random);
         if (var2 == 0) {
            this.flash(var1, this.model);
            Explosions.solids(var1, this.pos, this.radius(), this.model.source.fuelKg() > 0.0, this.random);
            this.litter(var1, this.model);
            Particles.burst(var1, ParticleTypes.LAVA, this.pos.add(0.0, 1.0, 0.0), 2.0, 1.0, 2.0, 0.0, 30);
            return true;
         } else {
            if (var2 == 1) {
               this.ejecta(var1, this.model);
            }

            BlastEffects.crater(this.model, this.pos, var2, this.rocket ? 1.25F : 1.1F);
            return var2 < 240;
         }
      }
   }

   static final class FragmentQueue {
      private final Vec3 pos;
      @Nullable
      private final Vec3 axis;
      private final long seed;
      private final BlastSource source;
      private List<FragmentHits.Hit> hits;
      private int next;

      FragmentQueue(Vec3 var1, @Nullable Vec3 var2, long var3, BlastSource var5) {
         this.pos = var1;
         this.axis = var2;
         this.seed = var3;
         this.source = var5;
      }

      void tick(ClientLevel var1, int var2, RandomSource var3) {
         if (this.hits == null) {
            this.hits = this.axis == null ? List.of() : FragmentHits.of(var1, this.source.weapon(), this.pos, this.axis, this.seed);
         }

         while (this.next < this.hits.size() && this.hits.get(this.next).tick() <= var2) {
            FragmentHits.show(var1, this.hits.get(this.next++), var3);
         }
      }
   }

   static final class Missile extends BlastEffects.Timeline {
      private final CloudModel model;
      private final BlastEffects.FragmentQueue fragments;

      Missile(Vec3 var1, GroundMaterial var2, long var3, @Nullable Vec3 var5, CloudModel var6) {
         super(var1, var2, var3, var6.source);
         this.model = var6;
         this.fragments = new BlastEffects.FragmentQueue(var1, var5, var3, var6.source);
      }

      float radius() {
         return (float)Math.max(0.5 * this.model.fuelBall, this.model.heBall);
      }

      @Override
      boolean run(ClientLevel var1, int var2) {
         this.fragments.tick(var1, var2, this.random);
         if (var2 == 0) {
            this.flash(var1, this.model);
            Explosions.solids(var1, this.pos, this.radius(), this.model.source.fuelKg() > 0.0, this.random);
            this.litter(var1, this.model);
            Particles.burst(var1, ParticleTypes.LAVA, this.pos.add(0.0, 1.0, 0.0), 4.0, 2.0, 4.0, 0.0, 80);
            return true;
         } else {
            if (var2 == 1) {
               this.ejecta(var1, this.model);
            }

            BlastEffects.crater(this.model, this.pos, var2, 0.9F);
            return var2 < 340;
         }
      }
   }

   abstract static class Timeline implements Effects.Effect {
      final Vec3 pos;
      final GroundMaterial mat;
      final RandomSource random;
      final long seed;
      @Nullable
      final BlastSource source;
      @Nullable
      private final BlastEchoes echoes;
      @Nullable
      private final ChemicalFront front;
      static final int SOUND_WAIT = 60;
      private boolean arrived;
      private boolean hit;
      private boolean over;
      private long bornTick = Long.MIN_VALUE;
      private long lastTick = Long.MIN_VALUE;
      private final OwnSources.Clock clock = BlastSounds.clock();
      static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
      static final double SPLASH_PER_KG = 5.0;

      Timeline(Vec3 var1, GroundMaterial var2, long var3, @Nullable BlastSource var5) {
         this(var1, var2, var3, var5, true);
      }

      Timeline(Vec3 var1, GroundMaterial var2, long var3, @Nullable BlastSource var5, boolean var6) {
         this.pos = var1;
         this.mat = var2;
         this.seed = var3;
         this.random = RandomSource.create(var3);
         this.source = var5;
         this.echoes = var5 != null && var6 && !var5.underground() ? BlastSounds.echoes(var5, var1, var3, this.clock) : null;
         this.front = var5 != null && !var5.underground() && !(var5.chargeKg() <= 0.0) ? ChemicalFront.cached(var5.chargeKg(), var5.surface()) : null;
      }

      double arrivalTicks(double var1) {
         return FarBlasts.arrivalTicks(this.front, var1);
      }

      void litter(ClientLevel var1, CloudModel var2) {
         FrontLitter.spawn(var1, this.pos, this.front, var2.ballRadius(0.5 * var2.burnSeconds), var2.hob, this.random);
      }

      @Override
      public final boolean tick(ClientLevel var1, int var2) {
         long var3 = BlastTime.ticks();
         if (this.bornTick == Long.MIN_VALUE) {
            this.bornTick = var3;
         }

         if (var3 == this.lastTick) {
            return true;
         } else if (var3 < this.bornTick) {
            return false;
         } else {
            this.lastTick = var3;
            int var5 = (int)Math.min(2147483647L, var3 - this.bornTick);
            Minecraft var6 = Minecraft.getInstance();
            if (!this.arrived) {
               Vec3 var7 = var6.gameRenderer.getMainCamera().getPosition();
               double var8 = var7.distanceTo(this.pos);
               if (this.arrivalTicks(var8) <= var5 || var5 > 60) {
                  this.arrived = true;
                  if (var5 <= 60) {
                     this.arrive(var1, (int)Math.ceil(this.arrivalTicks(var8)));
                  }
               } else if (this.echoes != null) {
                  this.echoes.approach(var7);
               }
            }

            if (this.arrived && this.echoes != null) {
               this.echoes.tick();
            }

            LocalPlayer var11 = var6.player;
            if (!this.hit && this.source != null && !this.source.underground() && var11 != null) {
               Vec3 var12 = var11.getEyePosition();
               double var9 = var12.distanceTo(this.pos);
               if (this.arrivalTicks(var9) <= var5) {
                  this.hit = true;
                  BlastHit.hit(this.source, this.pos, this.mat, this.seed, var11, var12, var5 - this.arrivalTicks(var9));
               } else if (var5 > 60) {
                  this.hit = true;
               }
            }

            if (!this.over && !this.run(var1, var5)) {
               this.over = true;
               if (this.echoes != null) {
                  this.echoes.release();
               }
            }

            return !this.over || !this.arrived;
         }
      }

      abstract boolean run(ClientLevel var1, int var2);

      void arrive(ClientLevel var1, int var2) {
         if (this.source != null) {
            BlastSounds.arrive(this.source, this.pos, this.seed, this.clock, this.echoes);
         }
      }

      void flash(ClientLevel var1, double var2, double var4, float var6) {
         this.flash(var1, this.pos, var2, var4, var6);
      }

      void flash(ClientLevel var1, CloudModel var2) {
         double var3 = BlastEffects.flashNear(var2);
         double var5 = BlastEffects.flashRange(var2);
         double var7 = BlackBody.luminance(1500.0) / BlackBody.luminance(3000.0);
         float var9 = (float)Math.exp(Math.log(var7) / Math.max(1.0, 20.0 * var2.heBallSeconds));
         double[] var10 = new double[4];
         BlackBody.light(3000.0, var10);
         double var11 = Math.max(var10[0], Math.max(var10[1], var10[2]));
         int var13 = (int)Math.round(255.0 * var10[0] / var11) << 16
            | (int)Math.round(255.0 * var10[1] / var11) << 8
            | (int)Math.round(255.0 * var10[2] / var11);
         this.flash(var1, this.pos, var3, var5, var9, var13);
      }

      void flash(ClientLevel var1, Vec3 var2, double var3, double var5, float var7) {
         this.flash(var1, var2, var3, var5, var7, 16773576);
      }

      void flash(ClientLevel var1, Vec3 var2, double var3, double var5, float var7, int var8) {
         Minecraft var9 = Minecraft.getInstance();
         LocalPlayer var10 = var9.player;
         if (var10 != null) {
            Camera var11 = var9.gameRenderer.getMainCamera();
            Vec3 var12 = var11.getPosition();
            float var13 = FlashFalloff.daylight(FarView.adaptation(var1, var12, 1.0F));
            if (!(var13 <= 0.0F)) {
               Vec3 var14 = var2.add(0.0, 1.5, 0.0);
               Vec3 var15 = var14.subtract(var12);
               double var16 = var15.length();
               if (!(var16 >= var5)) {
                  boolean var18 = var1.clip(new ClipContext(var12, var14, Block.VISUAL, Fluid.NONE, var10)).getType() == Type.MISS;
                  double var19 = var16 < 1.0E-6 ? 1.0 : new Vec3(var11.getLookVector()).dot(var15) / var16;
                  float var21 = FlashFalloff.strength(var16, var3, var5, var19, var18) * var13;
                  if (var21 > 0.0F) {
                     Flash.trigger(var21, var7, var8);
                  }
               }
            }
         }
      }

      void ejecta(ClientLevel var1, CloudModel var2) {
         BlastTarget var3 = var2.target;
         double var4 = var2.source.chargeKg();
         switch (var3.family()) {
            case WATER:
               this.splash(var1, var4);
               break;
            case SOIL:
            case HARD:
               this.pieces(var1, new Ejecta(CraterModel.chargeRadius(var4, this.mat.soil()), 0.0, 0.0), this.pos, UP, var3.clodVolume(var4));
               break;
            case SLAB:
               this.slab(var1, var3, var4);
            case AIR:
         }
      }

      void pieces(ClientLevel var1, Ejecta var2, Vec3 var3, Vec3 var4, double var5) {
         if (!(var2.radius <= 0.0)) {
            BlockState var7 = this.mat.particleBlock();
            var2.pieces(var3, var4, this.count(var5), this.random::nextDouble, (var3x, var4x) -> this.spawn(var1, var7, var3x, var4x));
         }
      }

      void slab(ClientLevel var1, BlastTarget var2, double var3) {
         double var5 = var2.clodVolume(var3) / 2.0;
         this.pieces(var1, new Ejecta(var2.hole(), 0.0, 0.0), var2.face() != null ? var2.face() : this.pos, var2.normal().scale(-1.0), var5);
         BlockState var7 = this.mat.particleBlock();
         var2.spall(var3, this.count(var5), this.random::nextDouble, (var3x, var4) -> this.spawn(var1, var7, var3x, var4));
      }

      private int count(double var1) {
         return (int)Math.min(64L, Math.round(var1 / 0.015625 * Fx.density(this.pos)));
      }

      private void spawn(ClientLevel var1, BlockState var2, Vec3 var3, Vec3 var4) {
         Vec3 var5 = var4.scale(0.05);
         Fragments.torn(
            var1,
            var2,
            BlockPos.containing(var3),
            Fragments.Kind.CHUNK,
            var3.x,
            var3.y,
            var3.z,
            var5.x,
            var5.y,
            var5.z,
            0.18F + this.random.nextFloat() * 0.14F,
            (var0, var2x, var4x, var6) -> {
               var6[0] = 0.0;
               var6[1] = 0.0;
               var6[2] = 0.0;
            },
            0,
            false
         );
      }

      void splash(ClientLevel var1, double var2) {
         WaterBlast var4 = FarBlasts.water(var1, this.pos, var2, FarBlasts.air(var1, this.pos));
         if (!(var4.height <= 0.0)) {
            int var5 = (int)Math.min(64L, Math.round(var4.water / 5.0 * Fx.density(this.pos)));
            double var6 = var4.speed / 20.0;

            for (int var8 = 0; var8 < var5; var8++) {
               double var9 = this.random.nextDouble();
               double var11 = var6 * Math.sqrt(0.1 + 0.9 * var9);
               double var13 = this.random.nextDouble() * Math.PI * 2.0;
               double var15 = var4.cone * Math.sqrt(this.random.nextDouble());
               double var17 = 0.5 * var4.radius * Math.sqrt(this.random.nextDouble());
               Vec3 var19 = this.pos.add(Math.cos(var13) * var17, var4.depth + 0.3, Math.sin(var13) * var17);
               Fx.smoke()
                  .vel(Math.cos(var13) * Math.sin(var15) * var11, Math.cos(var15) * var11, Math.sin(var13) * Math.sin(var15) * var11)
                  .size(0.3F, 0.7F)
                  .life((int)Math.ceil(2.0 * var11 / 0.024516625) + 10)
                  .color(14477036, 15922679)
                  .alpha(0.9F)
                  .drag(0.995F)
                  .gravity(0.024516625F)
                  .collide()
                  .wind(0.0F)
                  .fadeIn(0)
                  .fadeFrom(0.8F)
                  .budget(FxBudget.SPRAY)
                  .spawn(var1, var19);
            }
         }
      }

      void spray(ClientLevel var1, int var2) {
         Particles.burst(var1, FxParticles.block(this.mat), this.pos.add(0.0, 1.0, 0.0), 1.5, 1.5, 1.5, var2 == 1 ? 0.9 : 1.3, var2 == 1 ? 350 : 900);
         Particles.burst(var1, FxParticles.block(this.mat), this.pos.add(0.0, 3.0, 0.0), 4.0, 3.0, 4.0, 0.4, var2 == 1 ? 150 : 400);
         if (this.mat.isWater()) {
            Particles.burst(var1, ParticleTypes.SPLASH, this.pos.add(0.0, 1.0, 0.0), 3.0, 3.0, 3.0, 0.8, var2 == 1 ? 700 : 1800);
            Particles.burst(var1, ParticleTypes.BUBBLE_POP, this.pos.add(0.0, 1.0, 0.0), 4.0, 2.0, 4.0, 0.3, var2 == 1 ? 150 : 400);
         }
      }
   }
}
