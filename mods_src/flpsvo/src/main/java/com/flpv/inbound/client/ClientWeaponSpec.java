package com.flpv.inbound.client;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.fx.BlastSource;
import com.flpv.inbound.client.fx.plume.Flame;
import com.flpv.inbound.client.fx.plume.FlameModel;
import com.flpv.inbound.client.fx.plume.Motor;
import com.flpv.inbound.client.fx.plume.NozzleGlow;
import com.flpv.inbound.client.fx.plume.Smoke;
import com.flpv.inbound.client.fx.plume.TrailModel;
import com.flpv.inbound.client.render.WeaponModels;
import com.flpv.inbound.client.sound.EngineSound;
import com.flpv.inbound.defense.InterceptorSpec;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.strike.Article;
import com.flpv.inbound.strike.ThrustCurve;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.util.StandardAtmosphere;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;

public record ClientWeaponSpec(
   ClientWeaponSpec.ClientAirframe airframe,
   @Nullable ClientWeaponSpec.ClientAirframe payload,
   ClientWeaponSpec.BoosterVoice booster,
   ClientWeaponSpec.LaunchCue launch,
   boolean separates,
   @Nullable ClientWeaponSpec.SpentBooster spent,
   BlastSource.Explosive explosive,
   double ceilingLufs
) {
   private static final double COMPOSITE_CO = 0.22;
   private static final double COMPOSITE_H2 = 0.02;
   private static final double DOUBLE_BASE_CO = 0.4;
   private static final double DOUBLE_BASE_H2 = 0.01;
   private static final double AIR_MOLAR = 0.02896;
   static final Motor DRONE_BOOSTER = solid("drone booster", WeaponSpec.DRONE_BOOSTER, 3000.0, 1.15, 0.027, 0.0, Smoke.ALUMINA, alumina(0.1), 0.22, 0.02, 0.09);
   static final Motor MISSILE_BOOSTER = solid(
      "missile booster", WeaponSpec.MISSILE_BOOSTER, 3200.0, 1.14, 0.028, 0.0, Smoke.ALUMINA, alumina(0.16), 0.22, 0.02, 0.09
   );
   static final Motor MISSILE_SUSTAINER = breathing(
      "missile turbofan",
      WeaponSpec.MISSILE_TURBOFAN.airflow(),
      WeaponSpec.MISSILE_TURBOFAN.fuelFlow(),
      WeaponSpec.MISSILE_TURBOFAN.jet(),
      700.0,
      1.38,
      3.0E-5,
      1.06,
      4.21E7,
      0.33
   );
   static final Motor DRONE_ENGINE = breathing("drone piston", 0.07, WeaponSpec.DRONE_PISTON.fuelFlow(), 50.0, 1000.0, 1.35, 0.001, 1.35, 4.35E7, 0.13);
   static final Motor BOMBER_ENGINE = breathing("bomber turbofan", 60.0, WeaponSpec.BOMBER_TURBOFANS.fuelFlow(), 450.0, 700.0, 1.38, 4.0E-5, 1.25, 4.32E7, 0.3);
   static final Motor ROCKET_MOTOR = solidWithExit(
      "grad motor", 1, WeaponSpec.ROCKET_MOTOR.flow(), WeaponSpec.ROCKET_MOTOR.exhaust(), 2800.0, 1.22, 0.024, 0.055, Smoke.SALTS, 0.02, 0.4, 0.01, 0.12
   );
   static final Motor ICBM_STAGE = solid(
      "icbm stage",
      4,
      WeaponSpec.NUKE.ascent().flow(),
      WeaponSpec.NUKE.ascent().exhaust(),
      3300.0,
      1.14,
      0.028,
      3000.0,
      Smoke.ALUMINA,
      alumina(0.16),
      0.22,
      0.02,
      0.09
   );
   public static final Motor SAM_BOOST = solid(
      "sam boost", InterceptorSpec.SAM.passport().boost(), 3200.0, 1.14, 0.028, 0.0, Smoke.ALUMINA, alumina(0.16), 0.22, 0.02, 0.09
   );
   public static final Motor SAM_SUSTAIN = solidWithExit(
      "sam sustain",
      1,
      InterceptorSpec.SAM.passport().sustain().flow(),
      InterceptorSpec.SAM.passport().sustain().exhaust(),
      3200.0,
      1.14,
      0.028,
      SAM_BOOST.exitRadius(),
      Smoke.ALUMINA,
      alumina(0.16),
      0.22,
      0.02,
      0.09
   );
   private static final ClientWeaponSpec.FarLook SAM_FAR = new ClientWeaponSpec.FarLook(
      InterceptorSpec.SAM.passport().length(),
      Math.PI * InterceptorSpec.SAM.passport().diameter() * InterceptorSpec.SAM.passport().length() / 4.0,
      13158590,
      (ClientWeaponSpec.Stage)null,
      ClientWeaponSpec.Stage.burning(SAM_BOOST, false, 1),
      ClientWeaponSpec.Stage.burning(SAM_SUSTAIN, false, 2),
      (ClientWeaponSpec.Stage)null
   );
   public static final ClientWeaponSpec.ClientAirframe INTERCEPTOR = new ClientWeaponSpec.ClientAirframe(
      WeaponModels::interceptor,
      List.of(),
      List.of(new ClientWeaponSpec.At(0.0, 0.0, -InterceptorSpec.SAM.noseLength())),
      (ClientWeaponSpec.At)null,
      0.0F,
      SAM_FAR
   );
   private static final ClientWeaponSpec.FarLook DRONE_FAR = new ClientWeaponSpec.FarLook(
      3.6,
      3.6,
      3948098,
      (ClientWeaponSpec.Stage)null,
      ClientWeaponSpec.Stage.burning(DRONE_BOOSTER, true, 2),
      ClientWeaponSpec.Stage.burning(DRONE_ENGINE, false, 4),
      (ClientWeaponSpec.Stage)null
   );
   private static final ClientWeaponSpec.FarLook MISSILE_FAR = new ClientWeaponSpec.FarLook(
      6.2,
      3.1,
      7238262,
      (ClientWeaponSpec.Stage)null,
      ClientWeaponSpec.Stage.burning(MISSILE_BOOSTER, true, 2),
      ClientWeaponSpec.Stage.burning(MISSILE_SUSTAINER, false, 4),
      (ClientWeaponSpec.Stage)null
   );
   private static final ClientWeaponSpec.FarLook BOMBER_FAR = new ClientWeaponSpec.FarLook(
      52.0,
      250.0,
      3026996,
      (ClientWeaponSpec.Stage)null,
      ClientWeaponSpec.Stage.NONE,
      ClientWeaponSpec.Stage.burning(BOMBER_ENGINE, false, 4),
      (ClientWeaponSpec.Stage)null
   );
   private static final ClientWeaponSpec.FarLook BOMB_FAR = new ClientWeaponSpec.FarLook(
      6.2, 3.9, 5593438, (ClientWeaponSpec.Stage)null, ClientWeaponSpec.Stage.NONE, ClientWeaponSpec.Stage.NONE, (ClientWeaponSpec.Stage)null
   );
   private static final ClientWeaponSpec.Stage ICBM_BURN = ClientWeaponSpec.Stage.burning(ICBM_STAGE, false, 4);
   private static final ClientWeaponSpec.FarLook ICBM_FAR = new ClientWeaponSpec.FarLook(
      18.3, 24.0, 14210768, (ClientWeaponSpec.Stage)null, ICBM_BURN, ICBM_BURN, (ClientWeaponSpec.Stage)null
   );
   private static final ClientWeaponSpec.FarLook ROCKET_FAR = new ClientWeaponSpec.FarLook(
      2.9,
      0.28,
      5133382,
      new ClientWeaponSpec.Stage(ROCKET_MOTOR, false, (TrailModel.Trail)null),
      ClientWeaponSpec.Stage.burning(ROCKET_MOTOR, false, 2).alongBurn(WeaponType.ROCKET.spec().striker().article()),
      ClientWeaponSpec.Stage.NONE,
      (ClientWeaponSpec.Stage)null
   );
   private static final ClientWeaponSpec.FarLook LOITER_FAR = new ClientWeaponSpec.FarLook(
      1.65, 0.62, 6975590, (ClientWeaponSpec.Stage)null, ClientWeaponSpec.Stage.NONE, ClientWeaponSpec.Stage.NONE, (ClientWeaponSpec.Stage)null
   );
   public static final ClientWeaponSpec DRONE = new ClientWeaponSpec(
      new ClientWeaponSpec.ClientAirframe(
         WeaponModels::drone,
         List.of(EngineSound.Layer.DRONE_NEAR, EngineSound.Layer.DRONE_FAR, EngineSound.Layer.BOOSTER),
         List.of(new ClientWeaponSpec.At(0.0, 0.03, -1.95)),
         new ClientWeaponSpec.At(0.0, -0.29, -1.95),
         0.55F,
         DRONE_FAR
      ),
      (ClientWeaponSpec.ClientAirframe)null,
      ClientWeaponSpec.BoosterVoice.SOLID,
      ClientWeaponSpec.LaunchCue.BOOSTER,
      true,
      new ClientWeaponSpec.SpentBooster(() -> WeaponModels.Mesh.DRONE_BOOSTER, 0.1F, 0.29F, 1.22F),
      BlastSource.Explosive.TNT,
      -13.5
   );
   public static final ClientWeaponSpec MISSILE = new ClientWeaponSpec(
      new ClientWeaponSpec.ClientAirframe(
         WeaponModels::missile,
         List.of(
            EngineSound.Layer.MISSILE_FRONT,
            EngineSound.Layer.MISSILE_REAR,
            EngineSound.Layer.MISSILE_DIVE,
            EngineSound.Layer.MISSILE_FAR,
            EngineSound.Layer.MISSILE_WHISTLE,
            EngineSound.Layer.BOOSTER
         ),
         List.of(new ClientWeaponSpec.At(0.0, 0.0, -3.2)),
         new ClientWeaponSpec.At(0.0, 0.0, -3.45),
         0.8F,
         MISSILE_FAR
      ),
      (ClientWeaponSpec.ClientAirframe)null,
      ClientWeaponSpec.BoosterVoice.SOLID_LOW,
      ClientWeaponSpec.LaunchCue.BOOSTER_LOW,
      true,
      new ClientWeaponSpec.SpentBooster(() -> WeaponModels.Mesh.MISSILE_BOOSTER, 0.24F, 0.0F, 3.15F),
      BlastSource.Explosive.RDX,
      -13.5
   );
   public static final ClientWeaponSpec BUNKER = new ClientWeaponSpec(
      new ClientWeaponSpec.ClientAirframe(
         WeaponModels::bomber,
         List.of(EngineSound.Layer.BOMBER_NEAR, EngineSound.Layer.BOMBER_FAR),
         List.of(
            new ClientWeaponSpec.At(3.2, 0.3, -9.5),
            new ClientWeaponSpec.At(1.9, 0.3, -9.3),
            new ClientWeaponSpec.At(-1.9, 0.3, -9.3),
            new ClientWeaponSpec.At(-3.2, 0.3, -9.5)
         ),
         (ClientWeaponSpec.At)null,
         0.0F,
         BOMBER_FAR
      ),
      new ClientWeaponSpec.ClientAirframe(
         WeaponModels::bomb,
         List.of(EngineSound.Layer.BOMB_NEAR, EngineSound.Layer.BOMB_FAR, EngineSound.Layer.BOMB_DRILL),
         List.of(new ClientWeaponSpec.At(0.0, 0.0, -5.2)),
         (ClientWeaponSpec.At)null,
         0.0F,
         BOMB_FAR
      ),
      ClientWeaponSpec.BoosterVoice.SOLID,
      ClientWeaponSpec.LaunchCue.BOOSTER,
      true,
      (ClientWeaponSpec.SpentBooster)null,
      BlastSource.Explosive.TNT,
      -13.5
   );
   public static final ClientWeaponSpec NUKE = new ClientWeaponSpec(
      new ClientWeaponSpec.ClientAirframe(
         WeaponModels::icbm, List.of(EngineSound.Layer.BOOSTER), List.of(new ClientWeaponSpec.At(0.0, 0.0, -10.0)), (ClientWeaponSpec.At)null, 0.0F, ICBM_FAR
      ),
      (ClientWeaponSpec.ClientAirframe)null,
      ClientWeaponSpec.BoosterVoice.ICBM,
      ClientWeaponSpec.LaunchCue.NONE,
      false,
      (ClientWeaponSpec.SpentBooster)null,
      BlastSource.Explosive.TNT,
      -19.0
   );
   public static final ClientWeaponSpec ROCKET = new ClientWeaponSpec(
      new ClientWeaponSpec.ClientAirframe(
         WeaponModels::rocket,
         List.of(EngineSound.Layer.BOOSTER, EngineSound.Layer.ROCKET_AIR),
         List.of(new ClientWeaponSpec.At(0.0, 0.0, -1.5)),
         (ClientWeaponSpec.At)null,
         0.0F,
         ROCKET_FAR
      ),
      (ClientWeaponSpec.ClientAirframe)null,
      ClientWeaponSpec.BoosterVoice.ROCKET,
      ClientWeaponSpec.LaunchCue.ROCKET_TUBE,
      true,
      (ClientWeaponSpec.SpentBooster)null,
      BlastSource.Explosive.TNT,
      -13.5
   );
   public static final ClientWeaponSpec LOITER = new ClientWeaponSpec(
      new ClientWeaponSpec.ClientAirframe(
         WeaponModels::loiter,
         List.of(EngineSound.Layer.LOITER_NEAR, EngineSound.Layer.LOITER_FAR, EngineSound.Layer.LOITER_DIVE, EngineSound.Layer.BOOSTER),
         List.of(),
         (ClientWeaponSpec.At)null,
         0.0F,
         LOITER_FAR
      ),
      (ClientWeaponSpec.ClientAirframe)null,
      ClientWeaponSpec.BoosterVoice.NONE,
      ClientWeaponSpec.LaunchCue.CATAPULT,
      false,
      (ClientWeaponSpec.SpentBooster)null,
      BlastSource.Explosive.TNT,
      -13.5
   );
   private static final Map<WeaponType, CompletableFuture<Optional<NozzleGlow>>> NOZZLES = new ConcurrentHashMap<>();

   private static double alumina(double var0) {
      return var0 * 102.0 / 54.0;
   }

   private static Motor solid(
      String var0,
      Article.SolidMotor var1,
      double var2,
      double var4,
      double var6,
      double var8,
      Smoke var10,
      double var11,
      double var13,
      double var15,
      double var17
   ) {
      return solid(var0, 1, var1.flow(), var1.exhaust(), var2, var4, var6, var8, var10, var11, var13, var15, var17);
   }

   private static Motor solid(
      String var0,
      int var1,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      Smoke var14,
      double var15,
      double var17,
      double var19,
      double var21
   ) {
      double var23 = Motor.matchedRadius(var1, var2, var4, var6, var8, var10, StandardAtmosphere.pressure(var12));
      return solidWithExit(var0, var1, var2, var4, var6, var8, var10, var23, var14, var15, var17, var19, var21);
   }

   private static Motor solidWithExit(
      String var0,
      int var1,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      Smoke var14,
      double var15,
      double var17,
      double var19,
      double var21
   ) {
      double var23 = var8 * 8.31446 / ((var8 - 1.0) * var10);
      return new Motor(var0, var1, var2, var2, var4, var6, var8, var10, var12, var14, var15, var17, var19, var21, var23 * (var6 - 288.15), 0.0);
   }

   private static Motor breathing(
      String var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15, double var17
   ) {
      double var19 = Motor.matchedRadius(1, var1, var5, var7, var9, 0.02896, 101325.0);
      return new Motor(var0, 1, var1, var3, var5, var7, var9, 0.02896, var19, Smoke.SOOT, var11, 0.0, 0.0, var13, var15, var17);
   }

   public static ClientWeaponSpec of(WeaponType var0) {
      return switch (var0) {
         case DRONE -> DRONE;
         case MISSILE -> MISSILE;
         case BUNKER -> BUNKER;
         case NUKE -> NUKE;
         case ROCKET -> ROCKET;
         case LOITER -> LOITER;
      };
   }

   @Nullable
   public static NozzleGlow nozzleGlow(WeaponType var0) {
      CompletableFuture var1 = NOZZLES.computeIfAbsent(
         var0, var0x -> CompletableFuture.<Optional<NozzleGlow>>supplyAsync(() -> buildNozzleGlow(var0x), Util.backgroundExecutor()).whenComplete((var1x, var2) -> {
            if (var2 != null) {
               Inbound.LOG.error("Booster nozzle glow of {} failed: no hot nozzle", var0x, var2);
            }
         })
      );
      return var1.isDone() && !var1.isCompletedExceptionally() ? (NozzleGlow)((Optional)var1.join()).orElse((NozzleGlow)null) : null;
   }

   public static Optional<NozzleGlow> buildNozzleGlow(WeaponType var0) {
      ClientWeaponSpec.Stage var1 = of(var0).airframe(false).far().boost();
      ThrustCurve var2 = var0.spec().airframe().thrust();
      Article.SolidMotor var3 = var0.spec().airframe().article().booster();
      return of(var0).spent() != null && var1.motor() != null && var1.booster() && var2 != null && var3 != null
         ? Optional.of(new NozzleGlow(var1.motor(), var2, var3.burn()))
         : Optional.empty();
   }

   public ClientWeaponSpec.ClientAirframe airframe(boolean var1) {
      return var1 && this.payload != null ? this.payload : this.airframe;
   }

   public record At(double x, double y, double z) {
   }

   public static enum BoosterVoice {
      NONE(1.0),
      SOLID(1.0),
      SOLID_LOW(0.9),
      ROCKET(1.3),
      ICBM(0.7);

      private final double pitch;

      private BoosterVoice(double var3) {
         this.pitch = var3;
      }

      public double pitch() {
         return this.pitch;
      }
   }

   public record ClientAirframe(
      WeaponModels.Look model,
      List<EngineSound.Layer> layers,
      List<ClientWeaponSpec.At> engines,
      @Nullable ClientWeaponSpec.At boosterNozzle,
      float boosterSmoke,
      ClientWeaponSpec.FarLook far
   ) {
      public ClientWeaponSpec.At engine() {
         return this.engines.get(0);
      }

      public List<ClientWeaponSpec.At> trailNozzles(boolean var1) {
         return var1 && this.boosterNozzle != null ? List.of(this.boosterNozzle) : this.engines;
      }

      public ClientWeaponSpec.At nozzle(ClientWeaponSpec.Stage var1) {
         return var1.booster() && this.boosterNozzle != null ? this.boosterNozzle : this.engine();
      }
   }

   public record FarLook(
      double size,
      double area,
      int color,
      @Nullable ClientWeaponSpec.Stage ignition,
      ClientWeaponSpec.Stage boost,
      ClientWeaponSpec.Stage cruise,
      @Nullable ClientWeaponSpec.Stage terminal
   ) {
      public ClientWeaponSpec.Stage stage(FlightPhase var1) {
         if (var1 == FlightPhase.READY || var1 == FlightPhase.DRILL) {
            return ClientWeaponSpec.Stage.NONE;
         } else if (var1 == FlightPhase.IGNITION && this.ignition != null) {
            return this.ignition;
         } else if (var1.boosterLit()) {
            return this.boost;
         } else {
            return var1 == FlightPhase.TERMINAL && this.terminal != null ? this.terminal : this.cruise;
         }
      }

      public ClientWeaponSpec.Stage stage(FlightPhase var1, double var2, @Nullable ThrustCurve var4) {
         ClientWeaponSpec.Stage var5 = this.stage(var1);
         return var4 != null && var1.boosterLit() && var5.motor != null ? var5.at(var4.share(var1, var2)) : var5;
      }
   }

   public static enum LaunchCue {
      NONE,
      BOOSTER,
      BOOSTER_LOW,
      ROCKET_TUBE,
      CATAPULT;
   }

   public record SpentBooster(Supplier<WeaponModels.Mesh> mesh, float lift, float dy, float dz) {
   }

   public record Stage(@Nullable Motor motor, boolean booster, @Nullable TrailModel.Trail trail, double share) {
      public static final ClientWeaponSpec.Stage NONE = new ClientWeaponSpec.Stage((Motor)null, false, (TrailModel.Trail)null);

      public Stage(@Nullable Motor var1, boolean var2, @Nullable TrailModel.Trail var3) {
         this(var1, var2, var3, 1.0);
      }

      public ClientWeaponSpec.Stage at(double var1) {
         return var1 >= 1.0 && this.share >= 1.0 ? this : new ClientWeaponSpec.Stage(this.motor, this.booster, this.trail, var1);
      }

      @Nullable
      public Motor flow() {
         return this.motor != null && !(this.share >= 1.0) ? (this.share <= 0.0 ? null : this.motor.throttled(this.share)) : this.motor;
      }

      static ClientWeaponSpec.Stage burning(Motor var0, boolean var1, int var2) {
         return new ClientWeaponSpec.Stage(var0, var1, TrailModel.Trail.of(var0, var2));
      }

      ClientWeaponSpec.Stage alongBurn(Article var1) {
         return this.trail != null && var1.booster() != null
            ? new ClientWeaponSpec.Stage(this.motor, this.booster, this.trail.alongBurn(var1.burnPath(), var1.booster().burn()), this.share)
            : this;
      }

      @Nullable
      public Flame flame(double var1) {
         return this.motor == null ? null : FlameModel.at(this.motor, var1 - 63.0, this.share);
      }
   }
}
