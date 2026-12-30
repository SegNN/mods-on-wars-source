package com.flpv.inbound.strike;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.entity.LauncherRack;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.guidance.Ballistics;
import com.flpv.inbound.guidance.FlightController;
import com.flpv.inbound.nuclear.model.FuelPool;
import com.flpv.inbound.registry.ModEntities;
import com.flpv.inbound.registry.ModItems;
import com.flpv.inbound.sound.Noise;
import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.sound.Spectra;
import com.flpv.inbound.util.StandardAtmosphere;
import java.util.SplittableRandom;
import java.util.function.Supplier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import org.jetbrains.annotations.Nullable;

public record WeaponSpec(
   WeaponType.SirenKind siren,
   int sirenSeconds,
   WeaponSpec.Salvo salvo,
   WeaponSpec.Warhead warhead,
   WeaponSpec.Launch launch,
   WeaponSpec.Route route,
   WeaponSpec.Tracking tracking,
   @Nullable LauncherRack rack,
   WeaponSpec.Blast blast,
   boolean penetrates,
   float confirmPitch,
   WeaponSpec.Airframe airframe,
   @Nullable WeaponSpec.Airframe payload,
   WeaponSpec.Munition munition,
   @Nullable WeaponSpec.Ascent ascent
) {
   public static final double TURN_MARGIN = 1.2;
   private static final int REACH_TICKS = 6000;
   public static final Article.Propeller DRONE_PISTON = new Article.Propeller(37000.0, 7500.0, 2, 0.7, 0.004625);
   public static final Article.SolidMotor DRONE_BOOSTER = new Article.SolidMotor(4200.0, 2100.0, 2.5, 15.0);
   public static final Article.Turbofan MISSILE_TURBOFAN = new Article.Turbofan(1, 3100.0, 6.1, 510.0, 0.059973476048282445);
   public static final Article.SolidMotor MISSILE_BOOSTER = new Article.SolidMotor(26700.0, 2350.0, 12.0, 270.0);
   public static final Article.Turbofan BOMBER_TURBOFANS = new Article.Turbofan(4, 77000.0, 135.0, 570.0, 0.25);
   public static final Article.SolidMotor ROCKET_MOTOR = new Article.SolidMotor(21052.63157894737, 2000.0, 1.9, 0.0);
   public static final Article.Propeller LOITER_MOTOR = new Article.Propeller(800.0, 9000.0, 2, 0.65, 0.0);
   static final WeaponSpec.Ascent ICBM_ASCENT = new WeaponSpec.Ascent(903700.0, 36030.0, 20780.0, 61.0, 60, 85.0F, 320);
   static final Article DRONE_ARTICLE = new Article(
      150.0,
      200.0,
      3.5,
      0.5,
      2.5,
      0.3,
      DRONE_PISTON,
      DRONE_BOOSTER,
      new Article.Envelope(51.4, 105.0, 2000.0),
      new Article.Impact(99.0, 60.0),
      new Article.Charge(50.0, 40.0, 10.0, 0.4),
      30.0,
      (Article.Penetrator)null
   );
   static final Article MISSILE_ARTICLE = new Article(
      925.0,
      1310.0,
      5.56,
      0.52,
      2.67,
      0.078,
      MISSILE_TURBOFAN,
      MISSILE_BOOSTER,
      new Article.Envelope(250.0, 250.0, 40.0),
      new Article.Impact(250.0, 45.0),
      new Article.Charge(150.0, 120.0, 190.0, 0.5),
      275.0,
      (Article.Penetrator)null
   );
   static final Article BOMBER_ARTICLE = new Article(
      71700.0,
      170600.0,
      21.0,
      5.2,
      52.4,
      4.0,
      BOMBER_TURBOFANS,
      (Article.SolidMotor)null,
      new Article.Envelope(250.0, 250.0, 12000.0),
      (Article.Impact)null,
      (Article.Charge)null,
      0.0,
      (Article.Penetrator)null
   );
   static final double BOMB_NOSE_CRH = 6.0;
   static final Article BOMB_ARTICLE = new Article(
      13600.0,
      13600.0,
      6.2,
      0.8,
      0.8,
      0.15,
      (Article.Propulsion)null,
      (Article.SolidMotor)null,
      new Article.Envelope(250.0, 511.0, 12000.0),
      new Article.Impact(511.0, 64.0),
      new Article.Charge(2423.0, 2423.0, 9900.0, 0.8),
      0.0,
      new Article.Penetrator(6.0)
   );
   static final Article ICBM_ARTICLE = new Article(
      ICBM_ASCENT.launchMass() - ICBM_ASCENT.propellant(),
      ICBM_ASCENT.launchMass(),
      18.2,
      1.67,
      1.67,
      0.66,
      (Article.Propulsion)null,
      (Article.SolidMotor)null,
      new Article.Envelope(1680.0, 7200.0, 0.0),
      new Article.Impact(7200.0, 22.5),
      (Article.Charge)null,
      0.0,
      (Article.Penetrator)null
   );
   static final Article ROCKET_ARTICLE = new Article(
      46.6,
      66.6,
      2.87,
      0.122,
      0.122,
      0.0034,
      (Article.Propulsion)null,
      ROCKET_MOTOR,
      new Article.Envelope(683.0, 683.0, 0.0),
      new Article.Impact(337.0, 62.0),
      new Article.Charge(6.4, 6.4, 12.0, 0.122),
      0.0,
      (Article.Penetrator)null
   );
   static final Article LOITER_ARTICLE = new Article(
      12.0,
      12.0,
      1.65,
      0.2,
      1.2,
      0.028,
      LOITER_MOTOR,
      (Article.SolidMotor)null,
      new Article.Envelope(30.6, 83.0, 700.0),
      new Article.Impact(82.0, 70.0),
      new Article.Charge(3.0, 2.3, 0.7, 0.12),
      0.0,
      (Article.Penetrator)null
   );
   static final double OPEN_EXHAUST = 10.0;
   static final double UL_REF_DBA = 70.0;
   static final double UL_REF_M = 150.0;
   static final double UL_REF_MIC = 1.2;
   static final double UL_REF_W = 16400.0;
   static final WeaponSpec.LaunchProfile DRONE_LAUNCH = new WeaponSpec.LaunchProfile(8, 38, 0.075, 8, -9.0F);
   static final WeaponSpec.LaunchProfile MISSILE_LAUNCH = new WeaponSpec.LaunchProfile(6, 40, 0.09, 8, -14.0F);
   static final Noise DRONE_NOISE = new Noise(
      new Noise.Propeller(
         DRONE_PISTON.power(),
         DRONE_PISTON.rpm(),
         DRONE_PISTON.blades(),
         DRONE_ARTICLE.real().cruise(),
         0.8,
         1.1,
         Noise.fromMeasured(70.0, Spectra.DRONE_ENGINE, new Propagation.Path(150.0, 150.0, 1.2, 1.0, Propagation.Weather.NOON)) + 10.0,
         16400.0,
         Spectra.DRONE_ENGINE
      ),
      new Noise.Rocket(DRONE_BOOSTER.thrust(), DRONE_BOOSTER.exhaust(), Spectra.BOOSTER_ENGINE, ThrustCurve.of(DRONE_LAUNCH, DRONE_BOOSTER)),
      new Noise.Body(DRONE_ARTICLE.diameter(), DRONE_ARTICLE.length(), DRONE_ARTICLE.real().cruise(), Spectra.BOMB_FALL),
      Double.NaN,
      Double.NaN,
      125.0
   );
   static final Noise MISSILE_NOISE = new Noise(
      new Noise.Jet(MISSILE_TURBOFAN.thrust(), MISSILE_TURBOFAN.jet(), MISSILE_TURBOFAN.count(), 0.55, 50.0, Spectra.MISSILE_ENGINE_REAR),
      new Noise.Rocket(MISSILE_BOOSTER.thrust(), MISSILE_BOOSTER.exhaust(), Spectra.BOOSTER_ENGINE, ThrustCurve.of(MISSILE_LAUNCH, MISSILE_BOOSTER)),
      new Noise.Body(MISSILE_ARTICLE.diameter(), MISSILE_ARTICLE.length(), MISSILE_ARTICLE.real().cruise(), Spectra.BOMB_FALL),
      Double.NaN,
      Double.NaN,
      125.0
   );
   static final Noise BOMBER_NOISE = new Noise(
      new Noise.Jet(BOMBER_TURBOFANS.thrust(), BOMBER_TURBOFANS.jet(), BOMBER_TURBOFANS.count(), 0.55, 50.0, Spectra.BOMBER_ENGINE),
      (Noise.Rocket)null,
      (Noise.Body)null,
      Double.NaN,
      Double.NaN,
      Double.NaN
   );
   static final Noise BOMB_NOISE = new Noise(
      (Noise.Engine)null,
      (Noise.Rocket)null,
      new Noise.Body(BOMB_ARTICLE.diameter(), BOMB_ARTICLE.length(), 230.0, Spectra.BOMB_FALL),
      125.0,
      Double.NaN,
      Double.NaN
   );
   static final Noise ICBM_NOISE = new Noise(
      (Noise.Engine)null,
      new Noise.Rocket(ICBM_ASCENT.thrust(), ICBM_ASCENT.exhaust(), Spectra.BOOSTER_ENGINE),
      new Noise.Body(ICBM_ARTICLE.diameter(), ICBM_ARTICLE.length(), 500.0, Spectra.BOMB_FALL),
      Double.NaN,
      Double.NaN,
      Double.NaN
   );
   static final Noise ROCKET_NOISE = new Noise(
      (Noise.Engine)null,
      new Noise.Rocket(ROCKET_MOTOR.thrust(), ROCKET_MOTOR.exhaust(), Spectra.BOOSTER_ENGINE),
      new Noise.Body(ROCKET_ARTICLE.diameter(), ROCKET_ARTICLE.length(), 150.0, Spectra.ROCKET_INBOUND),
      Double.NaN,
      Double.NaN,
      Double.NaN
   );
   static final Noise LOITER_NOISE = new Noise(
      new Noise.Propeller(
         LOITER_MOTOR.power(), LOITER_MOTOR.rpm(), LOITER_MOTOR.blades(), LOITER_ARTICLE.real().cruise(), 0.85, 1.15, 95.0, 800.0, Spectra.LOITER_ENGINE
      ),
      (Noise.Rocket)null,
      new Noise.Body(LOITER_ARTICLE.diameter(), LOITER_ARTICLE.length(), 40.0, Spectra.LOITER_DIVE),
      Double.NaN,
      120.0,
      Double.NaN
   );
   static final WeaponSpec.Handling DRONE_HANDLING = new WeaponSpec.Handling(
      new WeaponSpec.Agility(1.6, 0.12, 1.0, 0.12),
      new WeaponSpec.Agility(3.0, 0.3, 1.2, 0.15),
      new WeaponSpec.Agility(3.0, 0.3, 4.0, 0.25),
      15.0,
      12.0,
      0.04,
      0.05
   );
   static final WeaponSpec.Handling MISSILE_HANDLING = new WeaponSpec.Handling(
      new WeaponSpec.Agility(2.0, 0.15, 4.0, 0.6),
      new WeaponSpec.Agility(3.0, 0.3, 8.0, 1.8),
      new WeaponSpec.Agility(3.0, 0.3, 16.0, 3.5),
      20.0,
      12.0,
      0.1,
      0.15
   );
   static final WeaponSpec.Handling LOITER_HANDLING = new WeaponSpec.Handling(
      new WeaponSpec.Agility(2.0, 0.15, 1.4, 0.15),
      new WeaponSpec.Agility(3.0, 0.3, 1.2, 0.15),
      new WeaponSpec.Agility(8.0, 1.0, 6.0, 0.6),
      15.0,
      12.0,
      0.1,
      0.08,
      new WeaponSpec.Loiter(40.0, 140.0, 25, 20.0, 0.8, 0.4, 30.0, 15.0, 0.12, 0.08, 0.15, 40, 30.0, 15.0, 40.0),
      (WeaponSpec.Bombing)null
   );
   static final WeaponSpec.Handling BOMBER_HANDLING = new WeaponSpec.Handling(
      new WeaponSpec.Agility(1.2, 0.08, 0.4, 0.04),
      new WeaponSpec.Agility(1.0, 0.1, 0.3, 0.05),
      new WeaponSpec.Agility(1.0, 0.1, 0.3, 0.05),
      15.0,
      12.0,
      0.02,
      0.02,
      (WeaponSpec.Loiter)null,
      new WeaponSpec.Bombing(20, 6.0, 0.15, 400, -6.0, 0.05, 60, 20.0, 0.08, 0.1, 40.0, 0.1)
   );
   static final WeaponSpec.Ballistic BOMB_FALL = new WeaponSpec.Ballistic(2.0E-4, 0.0, 0.0);
   static final double BOMB_TERMINAL = Math.sqrt(0.0245 / BOMB_FALL.drag());
   static final double BOMBER_SPEED = 12.0;
   static final WeaponSpec.Ballistic ROCKET_FLIGHT = new WeaponSpec.Ballistic(
      1.0E-4, 0.4, 0.005, new WeaponSpec.RocketFlight(40, 3, 50, 100.0, 0.05, 64.0, 200, 64.0)
   );
   public static final WeaponSpec DRONE = new WeaponSpec(
      WeaponType.SirenKind.AIR_RAID,
      25,
      WeaponSpec.Salvo.gaps(20, 40).inLanes(32.0, 100.0, 300.0),
      WeaponSpec.Warhead.CONVENTIONAL,
      WeaponSpec.Launch.GUIDED,
      new WeaponSpec.Route(() -> InboundConfig.SERVER.droneFlightTime, 300.0, 0.0, 3.0, 40.0, 30000.0),
      WeaponSpec.Tracking.CAMERA,
      LauncherRack.DRONE,
      WeaponSpec.Blast.DRONE,
      false,
      0.6F,
      new WeaponSpec.Airframe(
         () -> (EntityType<? extends StrikeProjectile>)ModEntities.DRONE.get(),
         2.1,
         3.0,
         DRONE_HANDLING,
         45.0,
         20.0,
         256.0,
         1.83,
         12.0F,
         1890.0,
         4.3,
         DRONE_LAUNCH,
         0.0,
         new WeaponSpec.Attack(16.0, 0.0, 0.0),
         DRONE_NOISE,
         new WeaponSpec.Signature(1.0, true),
         DRONE_ARTICLE,
         (WeaponSpec.Ballistic)null
      ),
      (WeaponSpec.Airframe)null,
      WeaponSpec.Munition.single(() -> (Item)ModItems.SHAHED.get()),
      (WeaponSpec.Ascent)null
   );
   public static final WeaponSpec MISSILE = new WeaponSpec(
      WeaponType.SirenKind.MISSILE,
      15,
      WeaponSpec.Salvo.gaps(15, 30).inLanes(48.0, 300.0, 500.0),
      new WeaponSpec.Warhead(false, true, true),
      WeaponSpec.Launch.GUIDED,
      new WeaponSpec.Route(() -> InboundConfig.SERVER.missileFlightTime, 500.0, 0.0, 1.5, 120.0, 30000.0),
      WeaponSpec.Tracking.POINT,
      LauncherRack.MISSILE,
      WeaponSpec.Blast.MISSILE,
      false,
      0.5F,
      new WeaponSpec.Airframe(
         () -> (EntityType<? extends StrikeProjectile>)ModEntities.CRUISE_MISSILE.get(),
         4.0,
         5.0,
         MISSILE_HANDLING,
         12.0,
         12.0,
         256.0,
         2.96,
         8.0F,
         2800.0,
         6.5,
         MISSILE_LAUNCH,
         256.0,
         new WeaponSpec.Attack(64.0, 160.0, 185.0),
         MISSILE_NOISE,
         new WeaponSpec.Signature(0.7, true),
         MISSILE_ARTICLE,
         (WeaponSpec.Ballistic)null
      ),
      (WeaponSpec.Airframe)null,
      WeaponSpec.Munition.single(() -> (Item)ModItems.CRUISE_MISSILE.get()),
      (WeaponSpec.Ascent)null
   );
   public static final WeaponSpec BUNKER = new WeaponSpec(
      WeaponType.SirenKind.AIR_RAID,
      20,
      WeaponSpec.Salvo.gaps(60, 80),
      new WeaponSpec.Warhead(false, true, false),
      WeaponSpec.Launch.BOMBER,
      new WeaponSpec.Route(() -> InboundConfig.SERVER.bomberFlightTime, 145.0, 0.0, 1.5, 0.0, 0.0),
      WeaponSpec.Tracking.POINT,
      (LauncherRack)null,
      WeaponSpec.Blast.NONE,
      true,
      0.5F,
      new WeaponSpec.Airframe(
         () -> (EntityType<? extends StrikeProjectile>)ModEntities.BOMBER.get(),
         12.0,
         12.0,
         BOMBER_HANDLING,
         170.0,
         30.0,
         0.0,
         8.5,
         0.0F,
         1440.0,
         0.0,
         (WeaponSpec.LaunchProfile)null,
         0.0,
         WeaponSpec.Attack.NONE,
         BOMBER_NOISE,
         new WeaponSpec.Signature(0.15, true),
         BOMBER_ARTICLE,
         (WeaponSpec.Ballistic)null
      ),
      new WeaponSpec.Airframe(
         () -> (EntityType<? extends StrikeProjectile>)ModEntities.BUNKER_BUSTER.get(),
         12.0,
         Math.max(12.0, BOMB_TERMINAL),
         (WeaponSpec.Handling)null,
         0.0,
         12.0,
         0.0,
         3.1,
         0.0F,
         300.0 * BOMB_TERMINAL,
         5.3,
         (WeaponSpec.LaunchProfile)null,
         0.0,
         WeaponSpec.Attack.NONE,
         BOMB_NOISE,
         new WeaponSpec.Signature(0.1, false),
         BOMB_ARTICLE,
         BOMB_FALL
      ),
      WeaponSpec.Munition.single(() -> (Item)ModItems.BUNKER_BUSTER.get()),
      (WeaponSpec.Ascent)null
   );
   public static final WeaponSpec NUKE = new WeaponSpec(
      WeaponType.SirenKind.NUCLEAR,
      0,
      WeaponSpec.Salvo.gaps(200, 300),
      new WeaponSpec.Warhead(true, false, true),
      WeaponSpec.Launch.ICBM,
      new WeaponSpec.Route((Supplier<IntValue>)null, 0.0, 0.0, 0.0, 0.0, 0.0),
      WeaponSpec.Tracking.POINT,
      (LauncherRack)null,
      WeaponSpec.Blast.NONE,
      false,
      0.5F,
      new WeaponSpec.Airframe(
         () -> (EntityType<? extends StrikeProjectile>)ModEntities.ICBM.get(),
         25.0,
         25.0,
         (WeaponSpec.Handling)null,
         0.0,
         12.0,
         0.0,
         9.0,
         0.0F,
         15000.0,
         0.0,
         (WeaponSpec.LaunchProfile)null,
         0.0,
         WeaponSpec.Attack.NONE,
         ICBM_NOISE,
         new WeaponSpec.Signature(1.0, false),
         ICBM_ARTICLE,
         (WeaponSpec.Ballistic)null
      ),
      (WeaponSpec.Airframe)null,
      WeaponSpec.Munition.single(() -> (Item)ModItems.ICBM.get()),
      ICBM_ASCENT
   );
   public static final WeaponSpec ROCKET = new WeaponSpec(
      WeaponType.SirenKind.MISSILE,
      8,
      new WeaponSpec.Salvo(8, 12, 12, 15, WeaponSpec.Lanes.NONE),
      WeaponSpec.Warhead.CONVENTIONAL,
      WeaponSpec.Launch.ROCKET,
      new WeaponSpec.Route((Supplier<IntValue>)null, 0.0, 600.0, 0.0, 0.0, 0.0),
      WeaponSpec.Tracking.POINT,
      LauncherRack.ROCKET,
      WeaponSpec.Blast.ROCKET,
      false,
      0.5F,
      new WeaponSpec.Airframe(
         () -> (EntityType<? extends StrikeProjectile>)ModEntities.ROCKET.get(),
         4.0,
         4.0,
         (WeaponSpec.Handling)null,
         0.0,
         4.0,
         0.0,
         1.45,
         2.0F,
         9600.0,
         1.5,
         (WeaponSpec.LaunchProfile)null,
         0.0,
         WeaponSpec.Attack.NONE,
         ROCKET_NOISE,
         new WeaponSpec.Signature(1.0, false),
         ROCKET_ARTICLE,
         ROCKET_FLIGHT
      ),
      (WeaponSpec.Airframe)null,
      new WeaponSpec.Munition(() -> (Item)ModItems.GRAD_ROCKETS.get(), LauncherRack.ROCKET.slots()),
      (WeaponSpec.Ascent)null
   );
   public static final WeaponSpec LOITER = new WeaponSpec(
      WeaponType.SirenKind.AIR_RAID,
      20,
      WeaponSpec.Salvo.gaps(40, 60).inLanes(32.0, 80.0, 150.0),
      WeaponSpec.Warhead.CONVENTIONAL,
      WeaponSpec.Launch.LOITER,
      new WeaponSpec.Route((Supplier<IntValue>)null, 0.0, 500.0, 0.0, 32.0, 15000.0),
      WeaponSpec.Tracking.CAMERA,
      LauncherRack.LOITER,
      WeaponSpec.Blast.DRONE,
      false,
      0.5F,
      new WeaponSpec.Airframe(
         () -> (EntityType<? extends StrikeProjectile>)ModEntities.LOITER.get(),
         1.6,
         4.0,
         LOITER_HANDLING,
         45.0,
         25.0,
         35.0,
         0.87,
         4.0F,
         3840.0,
         3.0,
         new WeaponSpec.LaunchProfile(4, 10, 0.16, 4, -8.0F),
         0.0,
         WeaponSpec.Attack.NONE,
         LOITER_NOISE,
         new WeaponSpec.Signature(0.5, true),
         LOITER_ARTICLE,
         (WeaponSpec.Ballistic)null
      ),
      (WeaponSpec.Airframe)null,
      WeaponSpec.Munition.single(() -> (Item)ModItems.LANCET.get()),
      (WeaponSpec.Ascent)null
   );

   public static double turnRadius(double var0, double var2) {
      return var0 / Math.toRadians(var2);
   }

   public double finalLeg() {
      return this.finalLeg(FlightScale.x());
   }

   public double finalLeg(double var1) {
      return this.route.gameFinalLeg() * this.airframe.stretch(var1);
   }

   public double capture() {
      return this.capture(FlightScale.x());
   }

   public double capture(double var1) {
      return this.route.gameCapture() * this.airframe.stretch(var1);
   }

   public double standoff() {
      return this.standoff(FlightScale.x());
   }

   public double standoff(double var1) {
      if (var1 == 0.0) {
         return this.route.gameStandoff();
      } else {
         double var3 = this.airframe.ballistic() != null && this.rack != null ? this.reach(var1) / this.reach(0.0) : this.airframe.stretch(var1);
         return this.route.gameStandoff() * var3;
      }
   }

   private double reach(double var1) {
      double var3 = this.airframe.cruiseSpeed(var1);
      double var5 = Math.toRadians(this.rack.elevation());
      Vec3 var7 = new Vec3(0.0, 63.0, 0.0);
      Ballistics.Path var8 = Ballistics.fly(
         var7, new Vec3(var3 * Math.cos(var5), var3 * Math.sin(var5), 0.0), this.airframe.drag(var1), Ballistics.Wind.CALM, 62.0, 6000
      );
      double var9 = var8.landing(63.0);
      return Double.isNaN(var9) ? var8.at(var8.ticks()).x : var8.at(var9).x;
   }

   public int sirenLead() {
      return this.sirenSeconds * 20;
   }

   public WeaponSpec.Airframe striker() {
      return this.payload != null ? this.payload : this.airframe;
   }

   public double charge() {
      return this.blast == WeaponSpec.Blast.NONE ? 0.0 : this.warheadTnt();
   }

   public double warheadTnt() {
      Article.Charge var1 = this.striker().article().warhead();
      return var1 == null ? 0.0 : var1.tnt();
   }

   public double fuelAtImpact() {
      return this.striker().article().fuelAtImpact();
   }

   public FuelPool.Fuel fuel() {
      Article var1 = this.striker().article();
      if (var1.fuelAtImpact() <= 0.0) {
         return FuelPool.Fuel.NONE;
      } else {
         return var1.sustainer() instanceof Article.Turbofan ? FuelPool.Fuel.JP10 : FuelPool.Fuel.PETROL;
      }
   }

   public FuelPool pool() {
      return FuelPool.of(this.fuel(), this.fuelAtImpact(), this.charge());
   }

   public FuelPool pool(int var1) {
      FuelPool var2 = this.pool();
      return var2.spread(var1, var2.cells());
   }

   public WeaponSpec.Lanes lanes() {
      return this.salvo.lanes().scaled(this.airframe.stretch(FlightScale.x()));
   }

   public int salvoGap(RandomSource var1) {
      return this.salvo.gapMin() + var1.nextInt(this.salvo.gapMax() - this.salvo.gapMin() + 1);
   }

   public record Agility(double turnRate, double turnAccel, double pitchRate, double pitchAccel) {
   }

   public record Airframe(
      Supplier<EntityType<? extends StrikeProjectile>> entity,
      double gameCruise,
      double gameDive,
      @Nullable WeaponSpec.Handling handling,
      double gameHeight,
      double clearance,
      double reliefLookahead,
      double noseLength,
      float health,
      double gameRange,
      double reachPad,
      @Nullable WeaponSpec.LaunchProfile launchProfile,
      double gameVisibleLeg,
      WeaponSpec.Attack gameAttack,
      Noise noise,
      WeaponSpec.Signature radar,
      Article article,
      @Nullable WeaponSpec.Ballistic ballistic
   ) {
      @Nullable
      public ThrustCurve thrust() {
         return this.launchProfile != null && this.article.booster() != null ? ThrustCurve.of(this.launchProfile, this.article.booster()) : null;
      }

      public double cruiseSpeed() {
         return this.cruiseSpeed(FlightScale.x());
      }

      public double cruiseSpeed(double var1) {
         return FlightScale.blend(this.gameCruise, this.article.real().cruise() / 20.0, var1);
      }

      public double diveSpeed() {
         return this.diveSpeed(FlightScale.x());
      }

      public double diveSpeed(double var1) {
         return FlightScale.blend(this.gameDive, this.article.real().dive() / 20.0, var1);
      }

      public double cruiseHeight() {
         return this.cruiseHeight(FlightScale.x());
      }

      public double cruiseHeight(double var1) {
         return FlightScale.blend(this.gameHeight, this.article.real().altitude(), var1);
      }

      public double stretch(double var1) {
         return var1 == 0.0 ? 1.0 : this.cruiseSpeed(var1) / this.gameCruise;
      }

      public double range() {
         return this.gameRange * this.stretch(FlightScale.x());
      }

      public double visibleLeg() {
         return this.visibleLeg(FlightScale.x());
      }

      public double visibleLeg(double var1) {
         return this.gameVisibleLeg * this.stretch(var1);
      }

      public WeaponSpec.Attack attack() {
         return this.attack(FlightScale.x());
      }

      public WeaponSpec.Attack attack(double var1) {
         double var3 = this.stretch(var1);
         return var3 == 1.0
            ? this.gameAttack
            : new WeaponSpec.Attack(this.gameAttack.reattackMin() * var3, this.gameAttack.terminalRange() * var3, this.gameAttack.popUpMinRange() * var3);
      }

      @Nullable
      public Ballistics.Drag drag() {
         return this.drag(FlightScale.x());
      }

      @Nullable
      public Ballistics.Drag drag(double var1) {
         if (this.ballistic == null) {
            return null;
         } else {
            double var3 = StandardAtmosphere.density(0.0) * this.article.cda() / (2.0 * this.article.dryMass());
            return new Ballistics.Drag(FlightScale.blend(this.ballistic.drag(), var3, var1), var1);
         }
      }

      public double turnRate() {
         return this.handling == null ? 0.0 : this.handling.cruise().turnRate();
      }

      public double climbTurnRate() {
         return this.handling == null ? 0.0 : this.handling.climb().turnRate();
      }

      public double turnRadius(double var1) {
         return WeaponSpec.turnRadius(var1, this.turnRate());
      }

      public double airspeed(double var1, double var3, double var5) {
         return Math.min(this.diveSpeed(), this.handling.speed(var1, var3, var5));
      }
   }

   public record Ascent(double thrust, double launchMass, double propellant, double burnSeconds, int pitchOverTick, float climbPitch, int ceiling) {
      static final double G = 9.81;

      public double flow() {
         return this.propellant / this.burnSeconds;
      }

      public double exhaust() {
         return this.thrust / this.flow();
      }

      public double accel(double var1) {
         double var3 = Math.min(Math.max(var1, 0.0), this.burnSeconds);
         return this.thrust / (this.launchMass - this.propellant / this.burnSeconds * var3) - 9.81;
      }

      public double step(double var1, int var3) {
         return var1 + this.accel((var3 - 1) / 20.0) / 400.0;
      }
   }

   public record Attack(double reattackMin, double terminalRange, double popUpMinRange) {
      static final WeaponSpec.Attack NONE = new WeaponSpec.Attack(0.0, 0.0, 0.0);
   }

   public record Ballistic(double drag, double spreadAngle, double spreadSpeed, @Nullable WeaponSpec.RocketFlight rocket) {
      static final double UNKNOWN_WIND = 0.01;

      public Ballistic(double var1, double var3, double var5) {
         this(var1, var3, var5, (WeaponSpec.RocketFlight)null);
      }

      public double sigma(double var1) {
         return this.spreadAngle == 0.0 && this.spreadSpeed == 0.0 ? 0.0 : Math.max(1.0, var1 * (Math.toRadians(this.spreadAngle) + this.spreadSpeed + 0.01));
      }
   }

   public static enum Blast {
      DRONE,
      MISSILE,
      ROCKET,
      NONE;
   }

   public record Bombing(
      int fallTicks,
      double levelChangePitch,
      double pitchPerBlock,
      int egressTicks,
      double egressPitch,
      double egressPitchGain,
      int egressTurnTicks,
      double egressYawLead,
      double egressYawGain,
      double cruisePitchGain,
      double turnClearance,
      double cruiseYawGain
   ) {
   }

   public record Handling(
      WeaponSpec.Agility climb,
      WeaponSpec.Agility cruise,
      WeaponSpec.Agility dive,
      double climbAngle,
      double descentAngle,
      double accel,
      double relax,
      @Nullable WeaponSpec.Loiter loiter,
      @Nullable WeaponSpec.Bombing bombing
   ) {
      public static final double TRADE = 2.5;

      public Handling(WeaponSpec.Agility var1, WeaponSpec.Agility var2, WeaponSpec.Agility var3, double var4, double var6, double var8, double var10) {
         this(var1, var2, var3, var4, var6, var8, var10, (WeaponSpec.Loiter)null, (WeaponSpec.Bombing)null);
      }

      public double speed(double var1, double var3, double var5) {
         return speed(var1, var3, var5, this.accel, this.relax);
      }

      public static double speed(double var0, double var2, double var4, double var6, double var8) {
         double var10 = (var2 - var0) * var8;
         return Math.max(0.0, var0 + Math.min(var6, var10) - 0.06125 * var4);
      }
   }

   public record Lanes(double halfWidth, double exit, double converge) {
      public static final WeaponSpec.Lanes NONE = new WeaponSpec.Lanes(0.0, 0.0, 0.0);

      public WeaponSpec.Lanes scaled(double var1) {
         return var1 == 1.0 ? this : new WeaponSpec.Lanes(this.halfWidth * var1, this.exit * var1, this.converge * var1);
      }

      public double offset(long var1, int var3, int var4) {
         if (var4 > 1 && !(this.halfWidth <= 0.0) && var3 >= 0 && var3 < var4) {
            int[] var5 = new int[var4];
            int var6 = 0;

            while (var6 < var4) {
               var5[var6] = var6++;
            }

            SplittableRandom var10 = new SplittableRandom(var1);

            for (int var7 = var4 - 1; var7 > 0; var7--) {
               int var8 = var10.nextInt(var7 + 1);
               int var9 = var5[var7];
               var5[var7] = var5[var8];
               var5[var8] = var9;
            }

            double var11 = new SplittableRandom(var1 ^ (var3 + 1) * -7046029254386353131L).nextDouble();
            return this.halfWidth * (2.0 * (var5[var3] + 0.25 + 0.5 * var11) / var4 - 1.0);
         } else {
            return 0.0;
         }
      }
   }

   public static enum Launch {
      GUIDED,
      ROCKET,
      LOITER,
      BOMBER,
      ICBM;
   }

   public record LaunchProfile(int ignitionTicks, int boostTicks, double boostAccel, int railTicks, float boostEndPitch) {
      public double boost(FlightController var1, double var2, int var4) {
         if (var4 > this.railTicks) {
            var1.holdPitch(this.boostEndPitch, 0.06, 1.2, 0.12);
         }

         return var2 + this.boostAccel * Math.min(1.0, (var4 + 1) / 6.0);
      }
   }

   public record Loiter(
      double radius,
      double strikeNow,
      int diveTicks,
      double missedBy,
      double variationMin,
      double variationSpread,
      double launchClearance,
      double terrainClearance,
      double altitudeGain,
      double climbYawGain,
      double cruiseYawGain,
      int climbTicks,
      double immediateDivePitch,
      double immediateDivePad,
      double divePitch
   ) {
   }

   public record Munition(Supplier<? extends Item> item, int rounds) {
      static WeaponSpec.Munition single(Supplier<? extends Item> var0) {
         return new WeaponSpec.Munition(var0, 1);
      }
   }

   public record RocketFlight(
      int burnTicks, int ignitionTicks, int minFlight, double stretchTicks, double rateSlew, double holdOff, int overshootTicks, double belowImpact
   ) {
   }

   public record Route(@Nullable Supplier<IntValue> flightSeconds, double gameFinalLeg, double gameStandoff, double error, double gameCapture, double reach) {
      public int seconds() {
         return this.flightSeconds == null ? 0 : (Integer)this.flightSeconds.get().get();
      }

      public boolean waypoints() {
         return this.reach > 0.0;
      }

      public Vec3 miss(RandomSource var1) {
         return this.error > 0.0 ? new Vec3(var1.nextGaussian() * this.error, 0.0, var1.nextGaussian() * this.error) : Vec3.ZERO;
      }
   }

   public record Salvo(int gapMin, int gapMax, int count, int spread, WeaponSpec.Lanes lanes) {
      static WeaponSpec.Salvo gaps(int var0, int var1) {
         return new WeaponSpec.Salvo(var0, var1, 1, 0, WeaponSpec.Lanes.NONE);
      }

      WeaponSpec.Salvo inLanes(double var1, double var3, double var5) {
         return new WeaponSpec.Salvo(this.gapMin, this.gapMax, this.count, this.spread, new WeaponSpec.Lanes(var1, var3, var5));
      }
   }

   public record Signature(double visibility, boolean intercept) {
   }

   public static enum Tracking {
      CAMERA,
      POINT;
   }

   public record Warhead(boolean always, boolean optional, boolean chooseBurst) {
      static final WeaponSpec.Warhead CONVENTIONAL = new WeaponSpec.Warhead(false, false, false);
   }
}
