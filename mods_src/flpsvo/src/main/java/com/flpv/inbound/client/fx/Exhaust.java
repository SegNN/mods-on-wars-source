package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.ClientWeaponSpec;
import com.flpv.inbound.client.far.FarBlasts;
import com.flpv.inbound.client.far.FarView;
import com.flpv.inbound.client.fx.layer.FxLights;
import com.flpv.inbound.client.fx.layer.HeatPass;
import com.flpv.inbound.client.fx.particle.Fx;
import com.flpv.inbound.client.fx.particle.FxBudget;
import com.flpv.inbound.client.fx.plume.Flame;
import com.flpv.inbound.client.fx.plume.NozzleGlow;
import com.flpv.inbound.client.fx.smoke.FirePlume;
import com.flpv.inbound.client.fx.smoke.Puffs;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.defense.InterceptorSpec;
import com.flpv.inbound.entity.BomberEntity;
import com.flpv.inbound.entity.BunkerBusterEntity;
import com.flpv.inbound.entity.CruiseMissileEntity;
import com.flpv.inbound.entity.DebrisEntity;
import com.flpv.inbound.entity.DroneEntity;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.entity.IcbmEntity;
import com.flpv.inbound.entity.InterceptorEntity;
import com.flpv.inbound.entity.RocketEntity;
import com.flpv.inbound.entity.SpentBoosterEntity;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.util.Local;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class Exhaust {
   private static final Map<StrikeProjectile, Exhaust.State> STATES = new WeakHashMap<>();
   private static final Map<DebrisEntity, Vec3> DEBRIS = new WeakHashMap<>();
   private static final Map<DebrisEntity, Exhaust.Burning> BURNING = new WeakHashMap<>();
   private static final double[] BB = new double[4];
   static final double PUFF_S = 0.1;
   static final FirePlume DEBRIS_FLAME = new FirePlume(1.0, 1.0, 3.0);
   private static final Map<SpentBoosterEntity, Vec3> SPENT = new WeakHashMap<>();
   static final int SPENT_SMOKE_TICKS = 70;

   private Exhaust() {
   }

   public static void tick(StrikeProjectile var0) {
      if (var0.level() instanceof ClientLevel var2) {
         Exhaust.State var3 = STATES.computeIfAbsent(var0, var0x -> new Exhaust.State());
         var3.onboard = Minecraft.getInstance().getCameraEntity() == var0;
         if (var0 instanceof IcbmEntity var4) {
            icbm(var2, var4, var3);
         } else if (var0 instanceof CruiseMissileEntity var5) {
            missile(var2, var5, var3);
         } else if (var0 instanceof DroneEntity var6) {
            drone(var2, var6, var3);
         } else if (var0 instanceof RocketEntity var7) {
            rocket(var2, var7, var3);
         } else if (var0 instanceof BunkerBusterEntity var8) {
            bomb(var2, var8, var3);
         }
      }
   }

   @Nullable
   public static Exhaust.Plume plume(StrikeProjectile var0, float var1) {
      if (var0.isActive() && var0.level() instanceof ClientLevel var3) {
         ClientWeaponSpec.ClientAirframe var4 = nozzles(var0);
         ClientWeaponSpec.Stage var5 = var4.far().stage(var0.flightPhase(), var0.phaseAge() + var1, var0.airframe().thrust());
         Flame var6 = var5.flame(var0.getY());
         if (var6 == null) {
            return null;
         } else {
            ClientWeaponSpec.At var7 = var4.nozzle(var5);
            return new Exhaust.Plume((float)var7.y(), (float)var7.z(), var6, 1.0F);
         }
      } else {
         return null;
      }
   }

   @Nullable
   public static Exhaust.Hot hot(StrikeProjectile var0, float var1) {
      if (var0.isActive() && var0.flightPhase().boosterLit()) {
         ClientWeaponSpec.At var2 = nozzles(var0).boosterNozzle();
         NozzleGlow var3 = var2 == null ? null : ClientWeaponSpec.nozzleGlow(var0.weapon());
         return var3 == null ? null : new Exhaust.Hot(var3.at(var3.seconds(var0.flightPhase(), var0.phaseAge() + var1)), var2);
      } else {
         return null;
      }
   }

   private static ClientWeaponSpec.ClientAirframe nozzles(StrikeProjectile var0) {
      return ClientWeaponSpec.of(var0.weapon()).airframe(!(var0 instanceof BomberEntity));
   }

   private static Vec3 at(StrikeProjectile var0, ClientWeaponSpec.At var1) {
      return Local.at(var0.position(), var0.getYRot(), var0.getXRot(), var1.x(), var1.y(), var1.z());
   }

   private static void drone(ClientLevel var0, DroneEntity var1, Exhaust.State var2) {
      booster(var0, var1, var2);
   }

   private static void rocket(ClientLevel var0, RocketEntity var1, Exhaust.State var2) {
      FlightPhase var3 = var1.flightPhase();
      if (var1.isActive() && var3.boosterLit()) {
         RandomSource var4 = var0.random;
         float var5 = var1.getYRot();
         float var6 = var1.getXRot();
         Vec3 var7 = Local.offset(var5, var6, 0.0, 0.0, -1.0);
         if (var2.pad == null) {
            var2.pad = var1.position().add(var7.scale(1.6F));
            var2.muzzle = var1.position().subtract(var7.scale(1.6F));
         }

         if (var3 == FlightPhase.IGNITION) {
            for (int var8 = 0; var8 < 4; var8++) {
               Fx.fire()
                  .vel(var7.scale(0.5 + var4.nextDouble() * 0.7).add(var4.nextGaussian() * 0.08, var4.nextGaussian() * 0.08, var4.nextGaussian() * 0.08))
                  .size(0.4F, 1.5F)
                  .life(4 + var4.nextInt(4))
                  .alpha(0.9F)
                  .drag(0.75F)
                  .spawn(var0, var2.pad);
            }

            Fx.flash().size(2.5F, 3.5F).life(2).alpha(0.7F).spawn(var0, var2.pad);
         } else {
            int var10 = var1.phaseAge();
            if (var10 < 2) {
               Fx.flash().size(2.0F, 3.0F).life(2).alpha(0.6F).spawn(var0, var2.muzzle);

               for (int var9 = 0; var9 < 6; var9++) {
                  Fx.spark()
                     .vel(var7.scale(-0.3 - var4.nextDouble() * 0.5).add(var4.nextGaussian() * 0.2, var4.nextGaussian() * 0.2, var4.nextGaussian() * 0.2))
                     .life(6 + var4.nextInt(8))
                     .size(0.05F, 0.02F)
                     .spawn(var0, var2.muzzle);
               }
            }
         }
      }
   }

   private static void missile(ClientLevel var0, CruiseMissileEntity var1, Exhaust.State var2) {
      if (var1.isActive() && !booster(var0, var1, var2)) {
         RandomSource var3 = var0.random;
         if (var1.flightPhase() == FlightPhase.TERMINAL && !var2.onboard) {
            for (int var4 = 0; var4 < 3; var4++) {
               double var5 = var3.nextDouble() * (float) (Math.PI * 2);
               Vec3 var7 = Local.at(
                  var1.position(), var1.getYRot(), var1.getXRot(), Math.cos(var5) * 0.35, Math.sin(var5) * 0.35, 0.8 - var3.nextDouble() * 1.6
               );
               Fx.smoke().size(0.3F, 1.2F).life(8).color(16054008, 16777215).alpha(0.45F).fadeIn(1).fadeFrom(0.2F).drag(0.8F).wind(0.0F).spawn(var0, var7);
            }
         }
      }
   }

   private static boolean booster(ClientLevel var0, StrikeProjectile var1, Exhaust.State var2) {
      FlightPhase var3 = var1.flightPhase();
      if (var3 == FlightPhase.READY) {
         return true;
      } else if (!var3.boosterLit()) {
         return false;
      } else {
         Vec3 var4 = at(var1, nozzles(var1).boosterNozzle());
         if (var3 == FlightPhase.IGNITION && var1.phaseAge() % 2 == 0) {
            float var5 = nozzles(var1).boosterSmoke();
            Fx.flash().size(3.0F * var5, 4.0F * var5).life(3).alpha(0.5F).spawn(var0, var4);
         }

         return true;
      }
   }

   private static void icbm(ClientLevel var0, IcbmEntity var1, Exhaust.State var2) {
      RandomSource var3 = var0.random;
      if (var2.pad == null) {
         var2.pad = var1.position().add(0.0, -9.0, 0.0);
      }

      int var4 = var1.age();
      if (var4 < 50) {
         Vec3 var5 = var2.pad;

         for (int var6 = 0; var6 < 4; var6++) {
            Fx.fire()
               .vel(var3.nextGaussian() * 0.15, 0.3 + var3.nextDouble() * 0.5, var3.nextGaussian() * 0.15)
               .size(1.5F, 3.5F)
               .life(10 + var3.nextInt(8))
               .spawn(var0, var5.x + var3.nextGaussian(), var5.y + 1.0, var5.z + var3.nextGaussian());
         }

         if (var4 % 2 == 0) {
            Fx.flash().size(10.0F, 12.0F).life(3).alpha(0.5F).spawn(var0, var5.add(0.0, 3.0, 0.0));
         }
      }
   }

   private static void bomb(ClientLevel var0, BunkerBusterEntity var1, Exhaust.State var2) {
      RandomSource var3 = var0.random;
      if (!var1.isDrilling()) {
         Vec3 var4 = var1.position();
         double var5 = VapourCollar.mach(var1.speed() * 20.0, var4.y - 63.0);
         if (VapourCollar.forms(var5, Air.of(var0).humidity())) {
            for (int var7 = 0; var7 < 4; var7++) {
               double var8 = var3.nextDouble() * (float) (Math.PI * 2);
               Vec3 var10 = Local.at(var1.position(), var1.getYRot(), var1.getXRot(), Math.cos(var8) * 1.1, Math.sin(var8) * 1.1, 2.0 - var3.nextDouble());
               Fx.smoke().size(0.5F, 1.6F).life(7).color(16185594, 16777215).alpha(0.5F).fadeIn(1).fadeFrom(0.15F).drag(0.7F).wind(0.0F).spawn(var0, var10);
            }
         }
      }
   }

   public static void interceptor(InterceptorEntity var0) {
      if (var0.level() instanceof ClientLevel var2) {
         RandomSource var3 = var2.random;
         Vec3 var4 = Local.offset(var0.getYRot(), var0.getXRot(), 0.0, 0.0, -1.0);
         Vec3 var5 = var0.position().add(var4.scale(InterceptorSpec.SAM.noseLength()));
         if (var0.age() <= 2 && var0.tickCount <= 1) {
            Fx.flash().size(2.5F, 3.5F).life(3).alpha(0.6F).spawn(var2, var5);
         }

         for (int var6 = 0; var6 < 2; var6++) {
            Fx.fire()
               .vel(var4.scale(0.3 + var3.nextDouble() * 0.3).add(var3.nextGaussian() * 0.04, var3.nextGaussian() * 0.04, var3.nextGaussian() * 0.04))
               .size(0.25F, 0.6F)
               .life(2 + var3.nextInt(2))
               .alpha(0.85F)
               .drag(0.9F)
               .spawn(var2, var5);
         }
      }
   }

   public static void lights(FarView var0, FxLights var1) {
      if (!BURNING.isEmpty()) {
         double var2 = SmokeGrid.seconds(var0.partial());
         double var4 = 0.5 * DEBRIS_FLAME.flameHeight();
         FirePlume.flameLight(BB);
         double var6 = Math.max(BB[0], Math.max(BB[1], BB[2]));
         Vec3 var8 = var0.camera();

         for (Exhaust.Burning var10 : BURNING.values()) {
            if (!(var2 - var10.fed > 0.30000000000000004)) {
               var1.add(
                  var10.at.x - var8.x,
                  var10.at.y + var4 - var8.y,
                  var10.at.z - var8.z,
                  var4,
                  BB[3] * var0.exposure(),
                  0.8,
                  (float)(BB[0] / var6),
                  (float)(BB[1] / var6),
                  (float)(BB[2] / var6)
               );
            }
         }
      }
   }

   public static void heat(Vec3 var0, double var1, HeatPass.Frame var3, double var4) {
      if (!BURNING.isEmpty()) {
         double var6 = 0.5 * DEBRIS_FLAME.flameHeight();
         FirePlume.flameLight(BB);

         for (Exhaust.Burning var9 : BURNING.values()) {
            if (!(var1 - var9.fed > 0.30000000000000004)) {
               var3.light(
                  var9.at.x - var0.x,
                  var9.at.y + var6 - var0.y,
                  var9.at.z - var0.z,
                  var6,
                  BB[0],
                  BB[1],
                  BB[2],
                  var4,
                  Math.max(var6, 1.0)
               );
            }
         }
      }
   }

   public static void debris(DebrisEntity var0) {
      if (var0.level() instanceof ClientLevel var2) {
         Vec3 var3 = var0.position().add(0.0, 0.5, 0.0);
         Vec3 var4 = DEBRIS.put(var0, var3);
         boolean var5 = var0.getDeltaMovement().lengthSqr() > 0.01;
         RandomSource var6 = var2.random;
         if (var0.isHot()) {
            Fx.fire().vel(var6.nextGaussian() * 0.02, 0.04, var6.nextGaussian() * 0.02).size(0.35F, 0.6F).life(8 + var6.nextInt(6)).spawn(var2, var3);
            double var7 = SmokeGrid.seconds(0.0F);
            Exhaust.Burning var9 = BURNING.get(var0);
            if (var9 == null) {
               var9 = new Exhaust.Burning(new Puffs(FarBlasts.air(var2, var3), 0.2F, 0.19F, 0.18F, var0.getUUID().getLeastSignificantBits()), var7);
               BURNING.put(var0, var9);
               SmokeGrid.add(var9.smoke);
            }

            var9.at = var3;
            double var10 = Math.min(var7 - var9.fed, 0.2);
            if (var10 >= 0.1) {
               double var12 = 175000.0 * var10;
               double var14 = DEBRIS_FLAME.flameHeight();
               var9.smoke
                  .add(
                     var3.x,
                     var3.y + var14,
                     var3.z,
                     var7,
                     0.7 * var12,
                     288.15 + DEBRIS_FLAME.excess(var14),
                     0.5,
                     1.2096774193548386E-9 * var12,
                     0.0,
                     0.0,
                     Double.NaN
                  );
               var9.fed = var7;
            }
         } else if (var5 && var0.blockState().is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            segment(
               var2, var4, var3, Fx.smoke().size(0.2F, 0.8F).life(40).color(9077368, 11051160).alpha(0.35F).fadeFrom(0.3F).budget(FxBudget.DEBRIS), 1.2, var6
            );
         }
      }
   }

   public static void spent(SpentBoosterEntity var0) {
      if (var0.level() instanceof ClientLevel var2) {
         Vec3 var3 = var0.position();
         Vec3 var4 = SPENT.put(var0, var3);
         if (var0.age() < 70 && !var0.landed()) {
            segment(
               var2,
               var4,
               var3,
               Fx.smoke().size(0.3F, 1.2F).life(50).color(10130572, 11841190).alpha(0.55F).fadeFrom(0.3F).budget(FxBudget.DEBRIS),
               1.0,
               var2.random
            );
         }
      }
   }

   private static Vec3 segment(ClientLevel var0, @Nullable Vec3 var1, Vec3 var2, Fx.Spec var3, double var4, RandomSource var6) {
      if (var1 == null || var1.distanceToSqr(var2) > 6400.0) {
         var1 = var2;
      }

      double var7 = var1.distanceTo(var2);
      int var9 = Math.max(1, (int)Math.round(var7 / var4));

      for (int var10 = 0; var10 < var9; var10++) {
         double var11 = (var10 + var6.nextDouble()) / var9;
         var3.spawn(
            var0,
            Mth.lerp(var11, var1.x, var2.x),
            Mth.lerp(var11, var1.y, var2.y),
            Mth.lerp(var11, var1.z, var2.z)
         );
      }

      return var2;
   }

   private static final class Burning {
      final Puffs smoke;
      double fed;
      Vec3 at = Vec3.ZERO;

      Burning(Puffs var1, double var2) {
         this.smoke = var1;
         this.fed = var2;
      }
   }

   public record Hot(NozzleGlow.Shine shine, ClientWeaponSpec.At at) {
   }

   public record Plume(float y, float z, Flame flame, float near) {
      public Exhaust.Plume dimmed(float var1) {
         return new Exhaust.Plume(this.y, this.z, this.flame, this.near * var1);
      }
   }

   private static final class State {
      boolean onboard;
      Vec3 pad;
      Vec3 muzzle;
   }
}
