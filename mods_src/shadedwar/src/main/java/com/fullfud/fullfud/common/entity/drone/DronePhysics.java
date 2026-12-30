package com.fullfud.fullfud.common.entity.drone;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class DronePhysics {
   private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   private static final float RAD_TO_DEG = (float) (180.0 / Math.PI);
   private static final float PI = (float) Math.PI;
   private static final float TAU = (float) (Math.PI * 2);
   private static final float RPM_TO_RADS = 0.10471976F;
   private static final float INCH_TO_M = 0.0254F;
   private static final float AIR_DENSITY = 1.225F;
   private static final float GRAVITY_ACCEL = 9.80665F;
   private static final float ELECTRIC_CONSTANT = (float) (Math.PI * 4) * (float)Math.pow(10.0, -7.0);
   private static final float TEMP_COEFF = 0.00393F;
   private static final float REF_TEMP_K = 293.15F;
   private static final float THERMAL_TIME_CONST = 2000.0F;
   private static final float MOTOR_INERTIA_DENSITY = 1220.0F;
   private static final float BELL_INERTIA_OUTER = 8050.0F;
   private static final float BELL_INERTIA_INNER = 7000.0F;
   private static final float MOTOR_HEAT_CAPACITY_SCALE = 425.5F;
   private static final float FRAME_PLATE_DENSITY = 1550.0F;
   private static final float ARM_DENSITY = 2700.0F;
   private static final float ANTENNA_DENSITY = 750.0F;
   private static final float RK4_TIMESTEP = 0.0078125F;
   private static final float MAX_VELOCITY = 500.0F;
   private static final int BLADE_SEGMENTS = 5;
   private static final float SQRT2 = 1.4142135F;
   private static final float RATE_RESPONSE_SECONDS = 0.025F;
   private static final float ROTATION_SUBSTEP = 0.01F;
   private static final float AUTHORITY_MAX = 0.5F;
   private static final float AUTHORITY_MIN = 0.2F;
   private static final float COM_REJECTION = 0.8F;
   private static final float SWING_FREQUENCY = 8.8F;
   private static final float SWING_DAMPING = 0.25F;
   private static final float TUMBLE_DAMPING = 1.5F;
   private static final float DAMAGE_SPIN_ACCEL = 22.0F;
   private static final float DAMAGE_SPIN_DRAG = 1.5F;
   private static final float DAMAGE_TILT_RESIDUAL = 0.35F;
   private static final float[] ROTOR_RIGHT = new float[]{1.0F, -1.0F, -1.0F, 1.0F};
   private static final float[] ROTOR_FORWARD = new float[]{1.0F, 1.0F, -1.0F, -1.0F};
   private static final float FULL_LOAD_SPEED_DROP = 0.1F;
   private static final float SPOOL_LOW_THROTTLE = 0.35F;
   private static final float VRS_PEAK = 1.1F;
   private static final float VRS_WIDTH = 0.75F;
   private static final float VRS_ESCAPE = 1.2F;
   private static final float VRS_THRUST_LOSS = 0.45F;
   private static final float VRS_BUFFET_HZ = 2.7F;
   private static final float VRS_SIDE_SHOVE = 0.12F;
   private static final float GROUND_EFFECT_MAX = 1.3F;
   private static final float SPOOL_HIGH_THROTTLE = 1.0F;
   private static final Map<DronePreset, float[]> PRESET_CALIBRATION = new ConcurrentHashMap<>();
   private static final Map<DronePhysics.MotorSetup, Float> STATIC_THRUST = new ConcurrentHashMap<>();
   private float motorKv;
   private float motorWidthMm;
   private float motorHeightMm;
   private int batteryCells;
   private int batteryMah;
   private float propDiameterInch;
   private float propPitchInch;
   private int bladeCount;
   private float massGrams;
   private float frameWidthMm;
   private float frameHeightMm;
   private float frameLengthMm;
   private float propWidthMm;
   private float armWidthMm;
   private float armThicknessMm;
   private float antennaLengthMm;
   private float rollRateSetting;
   private float rollSuper;
   private float rollExpo;
   private float pitchRateSetting;
   private float pitchSuper;
   private float pitchExpo;
   private float yawRateSetting;
   private float yawSuper;
   private float yawExpo;
   private float motorCommandScale;
   private float dragCoefficientSetting;
   private float thrustMultiplier;
   private boolean flightMode3d;
   private boolean noseCamera;
   private DronePreset preset;
   private DroneAirframe airframe;
   private float presetDragCoefficient = 1.0F;
   private boolean payloadAttached = true;
   private boolean calibrationCopy;
   private float calibrationSeriesOhms;
   private float massKg;
   private float thrustCalibration = 1.0F;
   private float resistanceScale = 1.0F;
   private float rotorInertiaScale = 1.0F;
   private float currentCalibration = 1.0F;
   private float maxStaticThrust;
   private float yawTorqueArm;
   private float inertiaRoll;
   private float inertiaPitch;
   private float inertiaYaw;
   private float centreOfMassForward;
   private float frontCdA;
   private float sideCdA;
   private float topCdA;
   private float batteryCharge = 1.0F;
   private float batteryAmps;
   private boolean motorsLive = true;
   private float commandThrottle;
   private float swingRoll;
   private float swingRollRate;
   private float swingPitch;
   private float swingPitchRate;
   private float propRadiusM;
   private float propPitchM;
   private float motorRadiusM;
   private float motorHeightM;
   private float propWidthM;
   private float motorKvRadPerVolt;
   private float maxAngularVelocity;
   private float electricalResistance;
   private float totalInertia;
   private float motorThermalCapacity;
   private float motorSurfaceArea;
   private final float[] motorAngularVelocity = new float[4];
   private final float[] rotorThrust = new float[]{1.0F, 1.0F, 1.0F, 1.0F};
   private final float[] motorHeatState = new float[4];
   private final float[] motorTempK = new float[4];
   private final float[] rotorPhase = new float[4];
   private final Vector3f velocity = new Vector3f();
   private final Vector3f wind = new Vector3f();
   private final Vector3f airVelocity = new Vector3f();
   private float groundClearance = Float.MAX_VALUE;
   private float vortexRing;
   private float buffetClock;
   private final Vector3f forward = new Vector3f(0.0F, 0.0F, 1.0F);
   private final Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
   private final Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F);
   private float pitchRate;
   private float rollRate;
   private float yawRate;

   public DronePhysics() {
      this.applyPreset(DronePreset.STANDARD_STRIKE);
   }

   public void applyPreset(DronePreset preset) {
      this.motorKv = preset.motorKv;
      this.motorWidthMm = preset.motorWidthMm;
      this.motorHeightMm = preset.motorHeightMm;
      this.batteryCells = preset.batteryCells;
      this.batteryMah = preset.batteryMah;
      this.propDiameterInch = preset.propDiameterInch;
      this.propPitchInch = preset.propPitchInch;
      this.bladeCount = preset.blades;
      this.massGrams = preset.massGrams;
      this.frameWidthMm = preset.frameWidthMm;
      this.frameHeightMm = preset.frameHeightMm;
      this.frameLengthMm = preset.frameLengthMm;
      this.propWidthMm = preset.propWidthMm;
      this.armWidthMm = preset.armWidthMm;
      this.armThicknessMm = preset.armThicknessMm;
      this.antennaLengthMm = preset.antennaLengthMm;
      this.rollRateSetting = preset.rollRate;
      this.rollSuper = preset.rollSuper;
      this.rollExpo = preset.rollExpo;
      this.pitchRateSetting = preset.pitchRate;
      this.pitchSuper = preset.pitchSuper;
      this.pitchExpo = preset.pitchExpo;
      this.yawRateSetting = preset.yawRate;
      this.yawSuper = preset.yawSuper;
      this.yawExpo = preset.yawExpo;
      this.motorCommandScale = preset.motorCommandScale;
      this.dragCoefficientSetting = preset.dragCoefficient;
      this.thrustMultiplier = preset.thrustMultiplier;
      this.flightMode3d = preset.flightMode3d;
      this.noseCamera = preset.noseCamera;
      this.preset = preset;
      this.airframe = preset.airframe;
      this.presetDragCoefficient = preset.dragCoefficient;
      this.payloadAttached = true;
      this.recalculateDerived();
      this.calibrateMotors();
      this.reset();
   }

   public void applyConfig(FpvDroneConfig config) {
      if (config != null) {
         this.rollRateSetting = clampRate(config.getRcRate(3));
         this.rollSuper = clampUnit(config.getSuperRate(3));
         this.rollExpo = clampUnit(config.getExpo(3));
         this.pitchRateSetting = clampRate(config.getRcRate(2));
         this.pitchSuper = clampUnit(config.getSuperRate(2));
         this.pitchExpo = clampUnit(config.getExpo(2));
         this.yawRateSetting = clampRate(config.getRcRate(1));
         this.yawSuper = clampUnit(config.getSuperRate(1));
         this.yawExpo = clampUnit(config.getExpo(1));
         this.motorKv = config.getMotorKv();
         this.propDiameterInch = config.getPropDiameterInch();
         this.propPitchInch = config.getPropPitchInch();
         this.dragCoefficientSetting = clamp(config.getDragCoefficient(), 0.5F, 2.0F);
         this.thrustMultiplier = clamp(config.getThrustMultiplier(), 0.5F, 2.0F);
         this.flightMode3d = config.isFlightMode3d();
         this.recalculateDerived();
         this.calibrateMotors();
      }
   }

   public void setControlRates(
      float rollRate, float rollSuper, float rollExpo, float pitchRate, float pitchSuper, float pitchExpo, float yawRate, float yawSuper, float yawExpo
   ) {
      this.rollRateSetting = clampRate(rollRate);
      this.rollSuper = clampUnit(rollSuper);
      this.rollExpo = clampUnit(rollExpo);
      this.pitchRateSetting = clampRate(pitchRate);
      this.pitchSuper = clampUnit(pitchSuper);
      this.pitchExpo = clampUnit(pitchExpo);
      this.yawRateSetting = clampRate(yawRate);
      this.yawSuper = clampUnit(yawSuper);
      this.yawExpo = clampUnit(yawExpo);
   }

   private void recalculateDerived() {
      this.massKg = this.massGrams / 1000.0F;
      this.propRadiusM = this.propDiameterInch * 0.5F * 0.0254F;
      this.propPitchM = this.propPitchInch * 0.0254F;
      this.motorRadiusM = this.motorWidthMm * 0.001F * 0.5F;
      this.motorHeightM = this.motorHeightMm * 0.001F;
      this.propWidthM = this.propWidthMm * 0.001F;
      this.motorKvRadPerVolt = this.motorKv * 0.10471976F;
      this.maxAngularVelocity = this.motorKvRadPerVolt * this.batteryCells * 4.2F;
      this.motorThermalCapacity = 425.5F * this.motorHeatCapacityVolume();
      this.motorSurfaceArea = this.motorSurfaceArea();
      this.electricalResistance = this.motorResistance() * this.resistanceScale;
      this.totalInertia = this.totalRotorInertia() * this.rotorInertiaScale;
      float propDiameterM = this.propRadiusM * 2.0F;
      this.yawTorqueArm = propDiameterM * (0.04F + 0.06F * this.propPitchInch / Math.max(0.5F, this.propDiameterInch));
      this.recalculateBody();
   }

   private void recalculateBody() {
      DroneAirframe.Payload payload = this.airframe.payload();
      float payloadKg = this.payloadAttached ? payload.grams() / 1000.0F : 0.0F;
      float frameKg = Math.max(this.massKg * 0.1F, this.massKg - payloadKg);
      float arm = this.airframe.wheelbaseMm() * 5.0E-4F;
      float body = this.airframe.bodyLengthMm() * 0.001F;
      this.inertiaRoll = 0.3F * frameKg * arm * arm + frameKg * body * body / 12.0F;
      this.inertiaPitch = this.inertiaRoll;
      this.inertiaYaw = 0.5F * frameKg * arm * arm;
      this.frontCdA = this.airframe.frontCdA();
      this.sideCdA = this.airframe.sideCdA();
      this.topCdA = this.airframe.topCdA();
      this.centreOfMassForward = 0.0F;
      if (payloadKg > 0.0F) {
         float length = payload.lengthM();
         float radius = payload.radiusM();
         float across = payloadKg * (length * length / 12.0F + radius * radius / 4.0F);
         this.inertiaRoll = this.inertiaRoll + (0.5F * payloadKg * radius * radius + payloadKg * payload.upM() * payload.upM());
         this.inertiaPitch = this.inertiaPitch + (across + payloadKg * (payload.forwardM() * payload.forwardM() + payload.upM() * payload.upM()));
         this.inertiaYaw = this.inertiaYaw + (across + payloadKg * payload.forwardM() * payload.forwardM());
         this.frontCdA = this.frontCdA + payload.frontCdA();
         this.sideCdA = this.sideCdA + payload.sideCdA();
         this.topCdA = this.topCdA + payload.topCdA();
         this.centreOfMassForward = payloadKg * payload.forwardM() / this.massKg;
      }

      this.inertiaRoll = Math.max(this.inertiaRoll, 1.0E-7F);
      this.inertiaPitch = Math.max(this.inertiaPitch, 1.0E-7F);
      this.inertiaYaw = Math.max(this.inertiaYaw, 1.0E-7F);
   }

   private void calibrateMotors() {
      if (!this.calibrationCopy) {
         float[] calibration = PRESET_CALIBRATION.computeIfAbsent(this.preset, ignored -> this.stockCalibration());
         this.thrustCalibration = calibration[0];
         this.resistanceScale = calibration[1];
         this.rotorInertiaScale = calibration[2];
         this.currentCalibration = calibration[3];
         this.electricalResistance = this.motorResistance() * this.resistanceScale;
         this.totalInertia = this.totalRotorInertia() * this.rotorInertiaScale;
         this.maxStaticThrust = STATIC_THRUST.computeIfAbsent(
            new DronePhysics.MotorSetup(this.preset, this.motorKv, this.propDiameterInch, this.propPitchInch, this.thrustMultiplier),
            ignored -> this.settleStatic(1.0F)[1] * this.thrustCalibration
         );
      } else {
         this.maxStaticThrust = this.settleStatic(1.0F)[1] * this.thrustCalibration;
      }
   }

   private float[] stockCalibration() {
      DronePhysics stock = new DronePhysics(this.preset);
      float noLoad = stock.motorKvRadPerVolt * stock.referenceCommand(1.0F);
      float resistance = 1.0F;

      for (int pass = 0; pass < 6; pass++) {
         stock.resistanceScale = resistance;
         stock.electricalResistance = stock.motorResistance() * resistance;
         float drop = 1.0F - stock.settleStatic(1.0F)[0] / noLoad;
         if (drop <= 0.0F) {
            break;
         }

         resistance = Mth.clamp(resistance * 0.1F / drop, 0.001F, 1000000.0F);
      }

      stock.resistanceScale = resistance;
      stock.electricalResistance = stock.motorResistance() * resistance;
      float[] bench = stock.settleStatic(1.0F);
      stock.currentCalibration = bench[2] > 0.0F ? this.preset.airframe.motorFullAmps() / bench[2] : 1.0F;
      float wanted = this.preset.airframe.spoolSeconds();
      float inertia = Math.max(1.0F, stock.stableRotorInertia() / stock.totalRotorInertia());

      for (int pass = 0; pass < 4 && wanted > 0.0F; pass++) {
         stock.rotorInertiaScale = inertia;
         stock.totalInertia = stock.totalRotorInertia() * inertia;
         float measured = stock.spoolSeconds();
         if (measured <= 0.0F) {
            break;
         }

         inertia = Mth.clamp(inertia * wanted / measured, 0.05F, 100000.0F);
      }

      stock.rotorInertiaScale = inertia;
      stock.totalInertia = stock.totalRotorInertia() * inertia;
      float target = this.preset.airframe.staticThrustGrams() * 0.001F * 9.80665F;
      float[] full = stock.settleStatic(1.0F);
      float thrustScale = target > 0.0F && full[1] > 0.0F ? target / full[1] : 1.0F;
      return new float[]{thrustScale, resistance, inertia, stock.currentCalibration};
   }

   private DronePhysics(DronePreset preset) {
      this.calibrationCopy = true;
      this.applyPreset(preset);
   }

   private float[] settleStatic(float throttle) {
      float inertia = this.totalInertia;
      this.totalInertia = Math.max(this.totalInertia, this.stableRotorInertia());
      float[] settled = this.spinUp(this.referenceCommand(throttle), 0.0F, 2.0F, null, null);
      this.totalInertia = inertia;
      return settled;
   }

   private float stableRotorInertia() {
      float damping = 1.0F / Math.max(1.0E-9F, this.motorKvRadPerVolt * this.motorKvRadPerVolt * Math.abs(this.electricalResistance));
      return 0.015625F * damping;
   }

   private float spoolSeconds() {
      this.calibrationSeriesOhms = 4.0F * this.currentCalibration * this.batteryCells * DroneBattery.cellResistance(this.batteryMah);
      float low = this.settleStatic(0.35F)[0];
      float high = this.settleStatic(1.0F)[0];
      float[] times = new float[]{-1.0F, -1.0F};
      this.spinUp(this.referenceCommand(1.0F), low, 2.0F, new float[]{low + 0.1F * (high - low), low + 0.9F * (high - low)}, times);
      this.calibrationSeriesOhms = 0.0F;
      return !(times[0] < 0.0F) && !(times[1] < 0.0F) ? times[1] - times[0] : -1.0F;
   }

   private float referenceCommand(float throttle) {
      return 4.0F * this.batteryCells * throttle * this.motorCommandScale * this.thrustMultiplier;
   }

   private float[] spinUp(float command, float startSpeed, float seconds, float[] marks, float[] times) {
      Vector3f savedVelocity = new Vector3f(this.velocity);
      Vector3f savedAir = new Vector3f(this.airVelocity);
      Vector3f savedForward = new Vector3f(this.forward);
      Vector3f savedUp = new Vector3f(this.up);
      Vector3f savedRight = new Vector3f(this.right);
      this.velocity.zero();
      this.airVelocity.zero();
      this.forward.set(0.0F, 0.0F, 1.0F);
      this.up.set(0.0F, 1.0F, 0.0F);
      this.right.set(1.0F, 0.0F, 0.0F);
      float omega = -startSpeed;
      int mark = 0;
      int steps = (int)(seconds / 0.0078125F);

      for (int step = 1; step <= steps; step++) {
         omega = this.integrateMotorAngularVelocity(0, omega, 0.0078125F, -command, 293.15F);
         omega = Math.min(0.0F, omega);

         while (marks != null && times != null && mark < marks.length && -omega >= marks[mark]) {
            times[mark++] = step * 0.0078125F;
         }
      }

      float thrust = this.calculateRotorForces(0, omega).force().dot(this.up);
      float amps = -this.motorCurrent(this.resistanceAtTemperature(293.15F), -command, omega);
      this.velocity.set(savedVelocity);
      this.airVelocity.set(savedAir);
      this.forward.set(savedForward);
      this.up.set(savedUp);
      this.right.set(savedRight);
      return new float[]{-omega, thrust, amps};
   }

   public void reset() {
      for (int i = 0; i < 4; i++) {
         this.motorAngularVelocity[i] = 0.0F;
         this.motorHeatState[i] = 0.0F;
         this.motorTempK[i] = 293.15F;
         this.rotorPhase[i] = 0.0F;
      }

      this.velocity.zero();
      this.forward.set(0.0F, 0.0F, 1.0F);
      this.up.set(0.0F, 1.0F, 0.0F);
      this.right.set(1.0F, 0.0F, 0.0F);
      this.vortexRing = 0.0F;
      this.stopRotation();
      this.batteryAmps = 0.0F;
   }

   public void stopRotation() {
      this.pitchRate = 0.0F;
      this.rollRate = 0.0F;
      this.yawRate = 0.0F;
      this.swingRoll = 0.0F;
      this.swingRollRate = 0.0F;
      this.swingPitch = 0.0F;
      this.swingPitchRate = 0.0F;
   }

   public Vec3 simulate(
      float dt, float throttle, float rollInput, float pitchInput, float yawInput, float mousePitchDelta, float mouseRollDelta, boolean flightMode3d
   ) {
      if (dt <= 0.0F) {
         return Vec3.ZERO;
      } else {
         dt = Math.min(dt, 0.1F);
         float normalizedThrottle = flightMode3d ? Mth.clamp(throttle, -1.0F, 1.0F) : Mth.clamp(throttle, 0.0F, 1.0F);
         this.commandThrottle = normalizedThrottle;
         this.applyRotationInput(rollInput, pitchInput, yawInput, mousePitchDelta, mouseRollDelta, dt);
         return this.integrateTranslation(dt, normalizedThrottle);
      }
   }

   public Vec3 simulateTranslation(float dt, float throttle, boolean flightMode3d) {
      if (dt <= 0.0F) {
         return Vec3.ZERO;
      } else {
         dt = Math.min(dt, 0.1F);
         return this.integrateTranslation(dt, flightMode3d ? Mth.clamp(throttle, -1.0F, 1.0F) : Mth.clamp(throttle, 0.0F, 1.0F));
      }
   }

   private Vec3 integrateTranslation(float dt, float normalizedThrottle) {
      Vector3f displacement = new Vector3f();
      int maxSteps = (int)(dt / 0.0078125F) + 10;
      float elapsed = 0.0F;

      for (int step = 0; step < maxSteps && dt - elapsed > 1.0E-5F; step++) {
         float subDt = Math.min(0.0078125F, dt - elapsed);
         this.integrateStep(normalizedThrottle, subDt, displacement);
         elapsed += subDt;
      }

      return new Vec3(displacement.x, displacement.y, displacement.z);
   }

   public void applyRotationInput(float rollInput, float pitchInput, float yawInput, float mousePitchDelta, float mouseRollDelta, float dt) {
      if (!(dt <= 0.0F)) {
         float targetRoll = shapeRate(rollInput, this.rollRateSetting, this.rollSuper, this.rollExpo) * (float) (Math.PI / 180.0) + mouseRollDelta / dt;
         float targetPitch = shapeRate(pitchInput, this.pitchRateSetting, this.pitchSuper, this.pitchExpo) * (float) (Math.PI / 180.0) + mousePitchDelta / dt;
         float targetYaw = -shapeRate(yawInput, this.yawRateSetting, this.yawSuper, this.yawExpo) * (float) (Math.PI / 180.0);
         float thrust = this.currentMaxThrust();
         float differential = this.motorsLive ? thrust * this.differentialShare() : 0.0F;
         float pitchTorque = 2.828427F * differential * this.airframe.wheelbaseMm() * 5.0E-4F;
         float reactionTorque = 4.0F * differential * this.yawTorqueArm;
         float imbalance = this.pairThrust(1) - this.pairThrust(0);
         boolean damaged = this.motorsLive
            && (imbalance != 0.0F || this.rotorThrust[0] + this.rotorThrust[1] + this.rotorThrust[2] + this.rotorThrust[3] < 4.0F);
         float authority = 1.0F - 0.8F * Math.abs(imbalance);
         float upAuthority = authority * (1.0F - Math.abs(imbalance));
         float lift = Mth.clamp(4.0F * thrust * this.commandShare() / Math.max(0.01F, this.massKg * 9.80665F), 0.0F, 3.0F);
         float spinAccel = imbalance * 22.0F * lift;
         float tiltAboutRight = 0.0F;
         float tiltAboutForward = 0.0F;
         if (damaged) {
            float arm = this.airframe.wheelbaseMm() * 5.0E-4F / 1.4142135F;
            float perRotor = thrust * this.commandShare() * 0.35F;

            for (int i = 0; i < 4; i++) {
               float lost = 1.0F - this.rotorThrust[i];
               tiltAboutRight += lost * perRotor * ROTOR_FORWARD[i] * arm;
               tiltAboutForward -= lost * perRotor * ROTOR_RIGHT[i] * arm;
            }

            tiltAboutRight /= this.inertiaPitch;
            tiltAboutForward /= this.inertiaRoll;
         }

         float maxRollAccel = this.noseCamera ? reactionTorque / this.inertiaYaw * upAuthority : pitchTorque / this.inertiaRoll * authority;
         float maxPitchAccel = pitchTorque / this.inertiaPitch * authority;
         float maxYawAccel = this.noseCamera ? pitchTorque / this.inertiaRoll * authority : reactionTorque / this.inertiaYaw * upAuthority;
         float noseDownAccel = this.motorsLive ? 4.0F * thrust * this.commandShare() * this.centreOfMassForward * 0.19999999F / this.inertiaPitch : 0.0F;
         float swing = this.noseCamera ? 0.0F : (this.payloadAttached ? this.airframe.payload().swing() : 0.0F);
         int steps = Math.max(1, (int)Math.ceil(dt / 0.01F - 1.0E-4F));
         float h = dt / steps;
         float follow = 1.0F - (float)Math.exp(-h / 0.025F);
         float tumble = (float)Math.exp(-h * 1.5F);
         float spinDrag = (float)Math.exp(-h * 1.5F * Math.abs(imbalance));

         for (int step = 0; step < steps; step++) {
            float rollChange = 0.0F;
            float pitchChange = 0.0F;
            if (this.motorsLive) {
               rollChange = Mth.clamp((targetRoll - this.rollRate) * follow, -maxRollAccel * h, maxRollAccel * h);
               pitchChange = Mth.clamp((targetPitch - this.pitchRate) * follow, -maxPitchAccel * h, maxPitchAccel * h);
               this.rollRate += rollChange;
               this.pitchRate += pitchChange + noseDownAccel * h;
               this.yawRate = this.yawRate + Mth.clamp((targetYaw - this.yawRate) * follow, -maxYawAccel * h, maxYawAccel * h);
               if (damaged) {
                  this.pitchRate += tiltAboutRight * h;
                  if (this.noseCamera) {
                     this.rollRate = (this.rollRate + spinAccel * h) * spinDrag;
                     this.yawRate -= tiltAboutForward * h;
                  } else {
                     this.rollRate += tiltAboutForward * h;
                     this.yawRate = (this.yawRate + spinAccel * h) * spinDrag;
                  }
               }
            } else {
               this.rollRate *= tumble;
               this.pitchRate *= tumble;
               this.yawRate *= tumble;
            }

            if (swing > 0.0F || this.swingRoll != 0.0F || this.swingPitch != 0.0F) {
               this.swingRollRate = this.swingRollRate + (-77.44F * this.swingRoll - 4.4F * this.swingRollRate - swing * rollChange / h) * h;
               this.swingPitchRate = this.swingPitchRate + (-77.44F * this.swingPitch - 4.4F * this.swingPitchRate - swing * pitchChange / h) * h;
               this.swingRoll = this.swingRoll + this.swingRollRate * h;
               this.swingPitch = this.swingPitch + this.swingPitchRate * h;
            }

            Vector3f yawAxis = this.noseCamera ? new Vector3f(this.forward).negate() : new Vector3f(this.up);
            Vector3f rollAxis = this.noseCamera ? new Vector3f(this.up) : new Vector3f(this.forward);
            Vector3f pitchAxis = new Vector3f(this.right);
            if (this.yawRate != 0.0F) {
               this.rotateBasis(yawAxis, this.yawRate * h);
            }

            if (this.pitchRate != 0.0F || this.swingPitchRate != 0.0F) {
               this.rotateBasis(pitchAxis, (this.pitchRate + this.swingPitchRate) * h);
            }

            if (this.rollRate != 0.0F || this.swingRollRate != 0.0F) {
               this.rotateBasis(rollAxis, (this.rollRate + this.swingRollRate) * h);
            }
         }

         this.orthonormalizeBasis();
      }
   }

   private float currentMaxThrust() {
      float volts = DroneBattery.restingCellVolts(this.batteryCharge) / 4.0F;
      return this.maxStaticThrust * volts * volts;
   }

   private float commandShare() {
      return Math.min(1.0F, this.commandThrottle * this.commandThrottle);
   }

   private float differentialShare() {
      return Mth.clamp(1.0F - this.commandShare(), 0.2F, 0.5F);
   }

   private static float shapeRate(float input, float rate, float superRate, float expo) {
      float absInput = Math.abs(input);
      if (rate > 2.0F) {
         rate += 14.54F * (rate - 2.0F);
      }

      if (expo != 0.0F) {
         input = input * absInput * absInput * expo + input * (1.0F - expo);
      }

      float degPerSecond = 200.0F * rate * input;
      if (superRate != 0.0F) {
         float superFactor = 1.0F / Mth.clamp(1.0F - absInput * superRate, 0.01F, 1.0F);
         degPerSecond *= superFactor;
      }

      return degPerSecond;
   }

   private void rotateBasis(Vector3f axis, float angle) {
      if (angle != 0.0F && !(axis.lengthSquared() <= 1.0E-8F)) {
         Vector3f normalizedAxis = new Vector3f(axis).normalize();
         Quaternionf rotation = new Quaternionf().fromAxisAngleRad(normalizedAxis, angle);
         rotation.transform(this.forward);
         rotation.transform(this.up);
         rotation.transform(this.right);
      }
   }

   private void orthonormalizeBasis() {
      this.forward.normalize();
      if (this.up.lengthSquared() <= 1.0E-8F) {
         this.up.set(0.0F, 1.0F, 0.0F);
      } else {
         this.up.normalize();
      }

      this.right.set(new Vector3f(this.up).cross(this.forward));
      if (this.right.lengthSquared() <= 1.0E-8F) {
         this.right.set(1.0F, 0.0F, 0.0F);
      } else {
         this.right.normalize();
      }

      this.up.set(new Vector3f(this.forward).cross(this.right));
      if (this.up.lengthSquared() <= 1.0E-8F) {
         this.up.set(0.0F, 1.0F, 0.0F);
      } else {
         this.up.normalize();
      }
   }

   private void integrateStep(float throttle, float dt, Vector3f displacement) {
      float duty = throttle * this.motorCommandScale * this.thrustMultiplier;
      float motorCommand = this.solvePackVolts(Math.abs(duty)) * duty;
      this.velocity.sub(this.wind, this.airVelocity);
      float speed = this.airVelocity.length();
      Vector3f totalForce = new Vector3f(0.0F, -9.80665F * this.massKg, 0.0F);
      if (speed > 0.0F) {
         float scale = -0.6125F * speed * this.dragCoefficientSetting / this.presetDragCoefficient;
         totalForce.add(new Vector3f(this.forward).mul(scale * this.frontCdA * this.airVelocity.dot(this.forward)));
         totalForce.add(new Vector3f(this.right).mul(scale * this.sideCdA * this.airVelocity.dot(this.right)));
         totalForce.add(new Vector3f(this.up).mul(scale * this.topCdA * this.airVelocity.dot(this.up)));
      }

      float rotorAir = this.rotorAirFactor(dt);
      Vector3f rotorTotal = new Vector3f();

      for (int i = 0; i < 4; i++) {
         DronePhysics.RotorForces rotorForces = this.calculateRotorForces(i, this.motorAngularVelocity[i]);
         rotorTotal.add(rotorForces.force().mul(this.thrustCalibration * this.pairThrust(i & 1)));
         float signedCommand = ((i & 1) == 0 ? -1.0F : 1.0F) * motorCommand;
         float nextAngularVelocity = this.integrateMotorAngularVelocity(i, this.motorAngularVelocity[i], dt, signedCommand, this.motorTempK[i]);
         this.motorHeatState[i] = this.integrateMotorHeatState(i, this.motorHeatState[i], this.motorTempK[i], signedCommand, this.motorAngularVelocity[i], dt);
         this.motorTempK[i] = this.temperatureFromHeatState(this.motorHeatState[i]);
         float next = nextAngularVelocity;
         if (motorCommand == 0.0F) {
            next = Math.signum(nextAngularVelocity) * Math.min(Math.abs(nextAngularVelocity), Math.abs(this.motorAngularVelocity[i]));
         } else if (motorCommand > 0.0F) {
            float direction = (i & 1) == 0 ? -1.0F : 1.0F;
            next = direction * Math.max(0.0F, direction * nextAngularVelocity);
         }

         this.motorAngularVelocity[i] = next;
      }

      totalForce.add(rotorTotal.mul(rotorAir));
      if (this.vortexRing > 0.0F) {
         float thrust = Math.max(0.0F, rotorTotal.dot(this.up));
         float shove = thrust * 0.12F * this.vortexRing;
         totalForce.add(new Vector3f(this.right).mul(shove * (float)Math.sin(this.buffetClock * 1.3F)));
         totalForce.add(new Vector3f(this.forward).mul(shove * (float)Math.cos(this.buffetClock * 0.9F + 0.6F)));
      }

      this.velocity.add(new Vector3f(totalForce).div(this.massKg).mul(dt));
      float clampedSpeed = this.velocity.length();
      if (clampedSpeed > 500.0F) {
         this.velocity.normalize().mul(500.0F);
      }

      displacement.add(new Vector3f(this.velocity).mul(dt));
   }

   private float rotorAirFactor(float dt) {
      float factor = 1.0F;
      float tilt = Math.max(0.0F, this.up.y);
      if (this.groundClearance < 4.0F * this.propRadiusM * 2.0F && tilt > 0.0F) {
         float r = this.propRadiusM;
         float z = Math.max(this.groundClearance, r * 0.3F);
         float d = this.airframe.wheelbaseMm() * 0.001F / 1.4142135F;
         float own = r / (4.0F * z) * (r / (4.0F * z));
         float near = r * r * z / (float)Math.pow(d * d + 4.0F * z * z, 1.5);
         float far = 0.5F * r * r * z / (float)Math.pow(2.0F * d * d + 4.0F * z * z, 1.5);
         float boost = 1.0F / Math.max(0.001F, 1.0F - own - near - far);
         factor *= 1.0F + (Math.min(1.3F, boost) - 1.0F) * tilt;
      }

      float discArea = (float) (Math.PI * 4) * this.propRadiusM * this.propRadiusM;
      float induced = (float)Math.sqrt(this.massKg * 9.80665F / (2.45F * Math.max(1.0E-4F, discArea)));
      float axial = this.airVelocity.dot(this.up);
      float sinking = -axial / Math.max(0.1F, induced);
      float sideways = new Vector3f(this.airVelocity).sub(new Vector3f(this.up).mul(axial)).length() / Math.max(0.1F, induced);
      float ring = 0.0F;
      if (this.motorsLive && this.commandShare() > 0.02F && sinking > 0.25F) {
         float x = (sinking - 1.1F) / 0.75F;
         ring = Math.max(0.0F, 1.0F - x * x) * Mth.clamp(1.0F - sideways / 1.2F, 0.0F, 1.0F);
      }

      this.vortexRing = this.vortexRing + (ring - this.vortexRing) * Math.min(1.0F, dt * 4.0F);
      this.buffetClock += dt * (float) (Math.PI * 2) * 2.7F;
      if (this.buffetClock > 1000.0F) {
         this.buffetClock -= 628.31854F;
      }

      float buffet = 0.7F + 0.3F * (float)Math.sin(this.buffetClock);
      return factor * (1.0F - 0.45F * this.vortexRing * buffet);
   }

   private float solvePackVolts(float duty) {
      float resting = DroneBattery.restingCellVolts(this.batteryCharge) * this.batteryCells;
      float packOhms = DroneBattery.cellResistance(this.batteryMah) * this.batteryCells;
      float low = 0.0F;
      float high = resting;

      for (int i = 0; i < 24; i++) {
         float mid = (low + high) * 0.5F;
         if (mid > resting - this.packAmps(mid, duty) * packOhms) {
            high = mid;
         } else {
            low = mid;
         }
      }

      float volts = Math.max(low, 2.8F * this.batteryCells);
      this.batteryAmps = this.packAmps(volts, duty);
      return volts;
   }

   private float packAmps(float packVolts, float duty) {
      float amps = this.airframe.avionicsAmps();
      if (duty <= 0.0F) {
         return amps;
      } else {
         for (int i = 0; i < 4; i++) {
            float backEmf = Math.abs(this.motorAngularVelocity[i]) / this.motorKvRadPerVolt;
            float motorAmps = (duty * packVolts - backEmf) / this.resistanceAtTemperature(this.motorTempK[i]);
            amps += Math.max(0.0F, motorAmps) * duty * this.currentCalibration;
         }

         return amps;
      }
   }

   private DronePhysics.RotorForces calculateRotorForces(int rotor, float angularVelocity) {
      Vector3f totalForce = new Vector3f();
      Vector3f totalTorque = new Vector3f();
      float basePhase = this.rotorPhase[rotor];
      float segmentWidth = this.propRadiusM / 5.0F;
      float motorDiameterM = this.motorWidthMm * 0.001F;

      for (int blade = 0; blade < this.bladeCount; blade++) {
         float bladeAngle = basePhase + (float) (Math.PI * 2) * blade / this.bladeCount;
         Vector3f bladeDirection = rotateAroundAxis(bladeAngle, this.up, new Vector3f(this.right).mul(-1.0F));

         for (int segment = 0; segment < 5; segment++) {
            float segmentRadius = (segment + 0.5F) / 5.0F * this.propRadiusM;
            if (!(segmentRadius < this.motorRadiusM)) {
               float chord = this.propWidthM;
               if (segmentRadius >= 0.0F && segmentRadius < motorDiameterM) {
                  chord *= segmentRadius / motorDiameterM;
               }

               Vector3f bladeVelocity = bladeElementVelocity(this.up, this.airVelocity, bladeDirection, angularVelocity, segmentRadius);
               Vector3f relativeVelocity = bladeRelativeVelocity(bladeVelocity, bladeDirection);
               if (!(relativeVelocity.lengthSquared() <= 1.0E-8F)) {
                  float angleOfAttack = bladeAngleOfAttack(rotor, this.propPitchM, segmentRadius, relativeVelocity, this.up, bladeDirection);
                  float liftCoeff = liftCoefficient(angleOfAttack);
                  float dragCoeff = bladeDragCoefficient(angleOfAttack);
                  Vector3f lift = liftForce(relativeVelocity, liftCoeff, angleOfAttack, segmentWidth, chord);
                  Vector3f drag = dragForce(relativeVelocity, bladeDirection, dragCoeff, segmentWidth, chord);
                  totalTorque.add(new Vector3f(bladeDirection).cross(lift).mul(segmentRadius));
                  totalForce.add(lift).add(drag);
               }
            }
         }
      }

      return new DronePhysics.RotorForces(totalForce, totalTorque);
   }

   private float integrateMotorAngularVelocity(int rotor, float angularVelocity, float dt, float commandTorque, float tempK) {
      float k1 = this.motorAngularAcceleration(rotor, angularVelocity, commandTorque, tempK);
      float k2 = this.motorAngularAcceleration(rotor, angularVelocity + dt * 0.5F * k1, commandTorque, tempK);
      float k3 = this.motorAngularAcceleration(rotor, angularVelocity + dt * 0.5F * k2, commandTorque, tempK);
      float k4 = this.motorAngularAcceleration(rotor, angularVelocity + dt * k3, commandTorque, tempK);
      float nextAngularVelocity = angularVelocity + dt * (k1 + 2.0F * k2 + 2.0F * k3 + k4) / 6.0F;
      if (!Float.isFinite(nextAngularVelocity)) {
         nextAngularVelocity = 0.0F;
      }

      if (Math.abs(nextAngularVelocity) > this.maxAngularVelocity) {
         nextAngularVelocity = Math.signum(nextAngularVelocity) * this.maxAngularVelocity;
      }

      return nextAngularVelocity;
   }

   private float motorAngularAcceleration(int rotor, float angularVelocity, float commandTorque, float tempK) {
      float resistance = this.resistanceAtTemperature(tempK);
      float current = this.motorCurrent(resistance, commandTorque, angularVelocity);
      float motorTorque = current / this.motorKvRadPerVolt;
      float aeroTorque = this.calculateRotorForces(rotor, angularVelocity).torque().dot(this.up);
      return (motorTorque + aeroTorque) / this.totalInertia;
   }

   private float integrateMotorHeatState(int rotor, float heatState, float tempK, float commandTorque, float angularVelocity, float dt) {
      float nextHeatState = heatState + this.thermalRelaxation(tempK, dt) + this.electricalHeating(commandTorque, angularVelocity, dt);
      if (!Float.isFinite(nextHeatState)) {
         nextHeatState = 0.0F;
         this.motorTempK[rotor] = 293.15F;
      }

      return nextHeatState;
   }

   private float thermalRelaxation(float tempK, float dt) {
      if (!(this.motorThermalCapacity <= 0.0F) && !(this.motorSurfaceArea <= 0.0F)) {
         float tau = this.motorThermalCapacity / (2000.0F * this.motorSurfaceArea);
         float relaxedTemp = 293.15F + (tempK - 293.15F) * (float)Math.exp(-dt / tau);
         return this.motorThermalCapacity * (relaxedTemp - tempK);
      } else {
         return 0.0F;
      }
   }

   private float electricalHeating(float commandTorque, float angularVelocity, float dt) {
      float current = this.motorCurrent(this.electricalResistance, commandTorque, angularVelocity);
      float power = current * current * this.electricalResistance;
      return power * dt;
   }

   private float temperatureFromHeatState(float heatState) {
      return this.motorThermalCapacity <= 0.0F ? 293.15F : heatState / this.motorThermalCapacity + 293.15F;
   }

   private float resistanceAtTemperature(float tempK) {
      return this.electricalResistance * (1.0F + 0.00393F * (tempK - 293.15F)) + this.calibrationSeriesOhms;
   }

   private float motorCurrent(float resistance, float commandTorque, float angularVelocity) {
      if (!(Math.abs(resistance) <= 1.0E-8F) && !(Math.abs(this.motorKvRadPerVolt) <= 1.0E-8F)) {
         float backEmf = -angularVelocity / this.motorKvRadPerVolt;
         return (commandTorque + backEmf) / resistance;
      } else {
         return 0.0F;
      }
   }

   private float motorResistance() {
      float motorDiameterM = this.motorRadiusM * 2.0F;
      float poles = poleCount(motorDiameterM);
      float magnets = magnetCount(motorDiameterM);
      float magnetPitch = magneticPitch(this.motorRadiusM, magnets);
      float turns = motorTurns(this.motorRadiusM, this.motorHeightM, this.motorKvRadPerVolt, poles, magnets);
      float coilPitch = coilPitch(this.motorRadiusM, poles);
      float offsetA = -coilPitch * 0.5F;
      float offsetB = coilPitch * 0.5F;
      float offsetC = coilPitch + coilPitch * 0.5F;
      float fluxA = magneticFlux(offsetA, magnetPitch, this.motorRadiusM, this.motorHeightM, turns, 1.0F);
      float fluxB = magneticFlux(offsetB, magnetPitch, this.motorRadiusM, this.motorHeightM, turns, -1.0F);
      float fluxC = magneticFlux(offsetC, magnetPitch, this.motorRadiusM, this.motorHeightM, turns, 1.0F);
      float totalFlux = fluxA + fluxB + fluxC;
      return totalFlux * (2.0F * this.motorHeightM + 2.0F * magneticPitch(this.motorRadiusM, magnets)) * 39.3701F / 12.0F / 1000.0F * 26.0F;
   }

   private float totalRotorInertia() {
      float propDiameterM = this.propRadiusM * 2.0F;
      float bladeMass = this.propMass(propDiameterM);
      float bladeInertia = this.bladeCount / 12.0F * bladeMass * (4.0F * this.propRadiusM * this.propRadiusM + this.propWidthM * this.propWidthM);
      float bellMass = this.bellMass();
      float bellInertia = bellMass * this.motorRadiusM * this.motorRadiusM;
      return bladeInertia + bellInertia;
   }

   private float motorHeatCapacityVolume() {
      float motorVolume = (float) Math.PI * this.motorRadiusM * this.motorRadiusM * this.motorHeightM;
      return 5527.0F * motorVolume;
   }

   private float motorSurfaceArea() {
      return (float) (Math.PI * 2) * this.motorRadiusM * this.motorHeightM + (float) (Math.PI * 2) * this.motorRadiusM * this.motorRadiusM;
   }

   private float propMass(float propDiameterM) {
      float thicknessM = 0.002F;
      return 1220.0F * (propDiameterM * 0.5F * this.propWidthM * 0.002F);
   }

   private float bellMass() {
      float outerRing = (float) Math.PI
         * this.motorHeightM
         * (this.motorRadiusM * this.motorRadiusM - (this.motorRadiusM - 0.001F) * (this.motorRadiusM - 0.001F));
      float innerRing = (float) Math.PI
         * this.motorHeightM
         * ((this.motorRadiusM - 0.001F) * (this.motorRadiusM - 0.001F) - (this.motorRadiusM - 0.002F) * (this.motorRadiusM - 0.002F));
      return 8050.0F * outerRing + 7000.0F * innerRing;
   }

   private static float poleCount(float motorDiameterM) {
      return motorDiameterM >= 0.018F ? 14.0F : 12.0F;
   }

   private static float magnetCount(float motorDiameterM) {
      return motorDiameterM >= 0.018F ? 12.0F : 9.0F;
   }

   private static float coilPitch(float motorRadiusM, float poles) {
      return (float) (Math.PI * 2) * motorRadiusM / poles - 5.0E-4F;
   }

   private static float magneticPitch(float motorRadiusM, float magnets) {
      return (float) (Math.PI * 2) * motorRadiusM / magnets - 5.0E-4F;
   }

   private static float windingConstant(float motorRadiusM, float motorHeightM, float poles) {
      float polePitch = coilPitch(motorRadiusM, poles);
      float wireHeight = 0.001F;
      return 1.48F / ELECTRIC_CONSTANT * polePitch * motorHeightM * 0.001F;
   }

   private static float magneticFlux(float offset, float magnetPitch, float motorRadiusM, float motorHeightM, float windingConstant, float sign) {
      float wireRadius = 0.00159F;
      float halfPitch = magnetPitch * 0.5F;
      float radiusA = 2.5281E-6F + (offset - halfPitch) * (offset - halfPitch);
      float radiusB = 2.5281E-6F + (offset + halfPitch) * (offset + halfPitch);
      float fieldScale = ELECTRIC_CONSTANT * motorRadiusM * motorHeightM * sign * windingConstant / (float) (Math.PI * 4);
      float tripleRadius = 7.5843E-6F;
      return (float)(fieldScale * (7.5843E-6F * (Math.pow(radiusB, -2.5) - Math.pow(radiusA, -2.5)) - (Math.pow(radiusB, -1.5) - Math.pow(radiusA, -1.5))));
   }

   private static float motorTurns(float motorRadiusM, float motorHeightM, float motorKvRadPerVolt, float poles, float magnets) {
      float magnetPitch = magneticPitch(motorRadiusM, magnets);
      float coilPitch = coilPitch(motorRadiusM, poles);
      float windingConstant = windingConstant(motorRadiusM, motorHeightM, poles);
      float offsetA = -coilPitch * 0.5F;
      float offsetB = coilPitch * 0.5F;
      float offsetC = coilPitch + coilPitch * 0.5F;
      float fluxA = magneticFlux(offsetA, magnetPitch, motorRadiusM, motorHeightM, windingConstant, 1.0F);
      float fluxB = magneticFlux(offsetB, magnetPitch, motorRadiusM, motorHeightM, windingConstant, -1.0F);
      float fluxC = magneticFlux(offsetC, magnetPitch, motorRadiusM, motorHeightM, windingConstant, 1.0F);
      float totalFlux = fluxA + fluxB + fluxC;
      return Math.round(1.0F / (totalFlux * motorKvRadPerVolt));
   }

   private static Vector3f rotateAroundAxis(float angle, Vector3f axis, Vector3f vector) {
      Quaternionf rotation = new Quaternionf().fromAxisAngleRad(new Vector3f(axis).normalize(), angle);
      return rotation.transform(vector);
   }

   private static Vector3f bladeElementVelocity(Vector3f up, Vector3f velocity, Vector3f bladeDirection, float angularVelocity, float radius) {
      return new Vector3f(up).cross(bladeDirection).normalize().mul(angularVelocity * radius).add(velocity);
   }

   private static Vector3f bladeRelativeVelocity(Vector3f bladeVelocity, Vector3f bladeDirection) {
      Vector3f oppositeVelocity = new Vector3f(bladeVelocity).mul(-1.0F);
      Vector3f parallelComponent = project(oppositeVelocity, bladeDirection);
      return oppositeVelocity.sub(parallelComponent);
   }

   private static Vector3f project(Vector3f vector, Vector3f onto) {
      float denom = onto.lengthSquared();
      return denom <= 1.0E-8F ? new Vector3f() : new Vector3f(onto).mul(vector.dot(onto) / denom);
   }

   private static float bladeAngleOfAttack(int rotor, float pitchMeters, float radius, Vector3f relativeVelocity, Vector3f up, Vector3f bladeDirection) {
      float bladePitchAngle = (float)Math.atan2(pitchMeters, (float) (Math.PI * 2) * radius);
      Vector3f airflowDirection = new Vector3f(relativeVelocity).mul(-1.0F).normalize();
      Vector3f referenceDirection = new Vector3f(up).cross(bladeDirection);
      if ((rotor & 1) == 0) {
         referenceDirection.mul(-1.0F);
      }

      float orientation = Math.signum(up.dot(airflowDirection));
      if (orientation == 0.0F) {
         orientation = 1.0F;
      }

      float relativeAngle = orientation * angleBetween(referenceDirection, airflowDirection);
      float angleOfAttack = bladePitchAngle - relativeAngle;
      if ((rotor & 1) == 0) {
         angleOfAttack *= -1.0F;
      }

      return angleOfAttack;
   }

   private static float angleBetween(Vector3f a, Vector3f b) {
      float denom = (float)Math.sqrt(a.lengthSquared() * b.lengthSquared());
      return denom <= 1.0E-8F ? 0.0F : (float)Math.acos(Mth.clamp(a.dot(b) / denom, -1.0F, 1.0F));
   }

   private static float liftCoefficient(float angleOfAttack) {
      float minLift = 0.4F;
      float maxLift = 1.8F;
      float shapedMin = (float)Math.pow(0.4F, 1.15);
      float shapedMax = (float)Math.pow(1.8F, 1.15);
      float blend = -Mth.cos(angleOfAttack * 2.0F) + 1.0F;
      float value = blend * 0.5F * (shapedMax - shapedMin) + shapedMin;
      return (float)Math.pow(value, 0.86956525);
   }

   private static float bladeDragCoefficient(float angleOfAttack) {
      if (angleOfAttack < 0.0F) {
         angleOfAttack = (float) Math.PI + angleOfAttack % (float) Math.PI;
      } else {
         angleOfAttack %= (float) Math.PI;
      }

      float sigma = 0.1308997F;
      float leftTail = (float)Math.sqrt(0.6366197546520227)
         * angleOfAttack
         * angleOfAttack
         * (float)Math.exp(-(angleOfAttack * angleOfAttack) / 0.034269463F)
         / 0.0022429312F;
      leftTail /= 7.0F;
      float mirrored = (float) Math.PI - angleOfAttack;
      float rightTail = -((float)Math.sqrt(0.6366197546520227)) * mirrored * mirrored * (float)Math.exp(-(mirrored * mirrored) / 0.034269463F) / 0.0022429312F;
      rightTail /= 7.0F;
      return Mth.sin(angleOfAttack * 2.0F) + leftTail + rightTail;
   }

   private static Vector3f liftForce(Vector3f relativeVelocity, float liftCoeff, float angleOfAttack, float segmentWidth, float chord) {
      float speed = relativeVelocity.length();
      float bladeThickness = 0.002F;
      float projectedArea = Math.abs(segmentWidth * chord * Mth.sin(angleOfAttack)) + Math.abs(segmentWidth * 0.002F * Mth.cos(angleOfAttack));
      float force = liftCoeff * 1.225F * speed * speed * projectedArea / 2.0F;
      return new Vector3f(relativeVelocity).normalize().mul(force);
   }

   private static Vector3f dragForce(Vector3f relativeVelocity, Vector3f bladeDirection, float dragCoeff, float segmentWidth, float chord) {
      float speed = relativeVelocity.length();
      float area = segmentWidth * chord;
      float force = dragCoeff * 1.225F * speed * speed * area / 2.0F;
      Vector3f oppositeVelocity = new Vector3f(relativeVelocity).mul(-1.0F).normalize();
      return new Vector3f(bladeDirection).normalize().cross(oppositeVelocity).mul(force);
   }

   public Vec3 handleCollision(Vec3 attempted, Vec3 actual) {
      Vec3 blocked = attempted.subtract(actual);
      double blockedLength = blocked.length();
      if (blockedLength < 1.0E-6) {
         return new Vec3(this.velocity.x, this.velocity.y, this.velocity.z);
      } else {
         Vec3 normal = blocked.normalize();
         double speed = new Vec3(this.velocity.x, this.velocity.y, this.velocity.z).length();
         double dot = this.velocity.x * normal.x + this.velocity.y * normal.y + this.velocity.z * normal.z;
         Vec3 normalVelocity = normal.scale(dot);
         Vec3 tangentVelocity = new Vec3(this.velocity.x, this.velocity.y, this.velocity.z).subtract(normalVelocity);
         double bounceFactor = 0.35;
         double frictionFactor = 0.8;
         Vec3 newVelocity = speed < 1.0 ? tangentVelocity.scale(0.8) : tangentVelocity.scale(0.8).subtract(normalVelocity.scale(0.35));
         this.velocity.set((float)newVelocity.x, (float)newVelocity.y, (float)newVelocity.z);
         return newVelocity;
      }
   }

   public Quaternionf getOrientation() {
      Vector3f zAxis = new Vector3f(this.forward).normalize();
      Vector3f xAxis = new Vector3f(this.up).cross(zAxis).normalize();
      Vector3f yAxis = new Vector3f(zAxis).cross(xAxis).normalize();
      return quaternionFromAxes(xAxis, yAxis, zAxis);
   }

   private static Quaternionf quaternionFromAxes(Vector3f xAxis, Vector3f yAxis, Vector3f zAxis) {
      float m00 = xAxis.x;
      float m01 = yAxis.x;
      float m02 = zAxis.x;
      float m10 = xAxis.y;
      float m11 = yAxis.y;
      float m12 = zAxis.y;
      float m20 = xAxis.z;
      float m21 = yAxis.z;
      float m22 = zAxis.z;
      Quaternionf quaternion = new Quaternionf();
      float trace = m00 + m11 + m22;
      if (trace >= 0.0F) {
         float s = (float)Math.sqrt(trace + 1.0F);
         quaternion.w = 0.5F * s;
         s = 0.5F / s;
         quaternion.x = (m21 - m12) * s;
         quaternion.y = (m02 - m20) * s;
         quaternion.z = (m10 - m01) * s;
      } else if (m00 > m11 && m00 > m22) {
         float s = (float)Math.sqrt(1.0F + m00 - m11 - m22);
         quaternion.x = 0.5F * s;
         s = 0.5F / s;
         quaternion.y = (m10 + m01) * s;
         quaternion.z = (m02 + m20) * s;
         quaternion.w = (m21 - m12) * s;
      } else if (m11 > m22) {
         float s = (float)Math.sqrt(1.0F + m11 - m00 - m22);
         quaternion.y = 0.5F * s;
         s = 0.5F / s;
         quaternion.x = (m10 + m01) * s;
         quaternion.z = (m21 + m12) * s;
         quaternion.w = (m02 - m20) * s;
      } else {
         float s = (float)Math.sqrt(1.0F + m22 - m00 - m11);
         quaternion.z = 0.5F * s;
         s = 0.5F / s;
         quaternion.x = (m02 + m20) * s;
         quaternion.y = (m21 + m12) * s;
         quaternion.w = (m10 - m01) * s;
      }

      return quaternion.normalize();
   }

   public void setOrientation(Quaternionf q) {
      Quaternionf normalized = new Quaternionf(q).normalize();
      this.forward.set(0.0F, 0.0F, 1.0F);
      normalized.transform(this.forward);
      this.up.set(0.0F, 1.0F, 0.0F);
      normalized.transform(this.up);
      this.right.set(1.0F, 0.0F, 0.0F);
      normalized.transform(this.right);
      this.orthonormalizeBasis();
   }

   public Vector3f getVelocity() {
      return new Vector3f(this.velocity);
   }

   public void setVelocity(Vec3 velocity) {
      this.velocity.set((float)velocity.x, (float)velocity.y, (float)velocity.z);
   }

   public void setEnvironment(Vec3 wind, float groundClearance) {
      this.wind.set((float)wind.x, (float)wind.y, (float)wind.z);
      this.groundClearance = groundClearance;
   }

   public float getVortexRing() {
      return this.vortexRing;
   }

   public void setVelocity(float x, float y, float z) {
      this.velocity.set(x, y, z);
   }

   public float[] getMotorRpm() {
      float[] rpm = new float[this.motorAngularVelocity.length];

      for (int i = 0; i < this.motorAngularVelocity.length; i++) {
         rpm[i] = this.motorAngularVelocity[i] / 0.10471976F;
      }

      return rpm;
   }

   public Vector3f getUp() {
      return new Vector3f(this.up);
   }

   public Vector3f getForward() {
      return new Vector3f(this.forward);
   }

   public void setMassGrams(float grams) {
      this.massGrams = grams;
      this.recalculateDerived();
   }

   public void setPayloadAttached(boolean attached) {
      if (attached != this.payloadAttached || this.massGrams != this.expectedMassGrams(attached)) {
         this.payloadAttached = attached;
         this.massGrams = this.expectedMassGrams(attached);
         this.recalculateDerived();
      }
   }

   private float expectedMassGrams(boolean attached) {
      return this.preset.massGrams - (attached ? 0.0F : this.airframe.payload().grams());
   }

   public void setBatteryCharge(float charge) {
      this.batteryCharge = Float.isFinite(charge) ? Mth.clamp(charge, 0.0F, 1.0F) : 0.0F;
   }

   public void setBatteryState(float charge, float amps) {
      this.setBatteryCharge(charge);
      this.batteryAmps = Float.isFinite(amps) ? Math.max(0.0F, amps) : 0.0F;
   }

   public float getBatteryAmps() {
      return this.batteryAmps;
   }

   public float getCellVolts() {
      return DroneBattery.cellVolts(this.batteryCharge, this.batteryAmps, this.batteryMah);
   }

   public void setRotorThrust(int rotor, float share) {
      this.rotorThrust[rotor] = Mth.clamp(share, 0.0F, 1.0F);
   }

   private float pairThrust(int pair) {
      return Math.min(this.rotorThrust[pair], this.rotorThrust[pair + 2]);
   }

   public void setMotorsLive(boolean live) {
      this.motorsLive = live;
   }

   public void setCommandThrottle(float throttle) {
      this.commandThrottle = Float.isFinite(throttle) ? Mth.clamp(Math.abs(throttle), 0.0F, 1.0F) : 0.0F;
   }

   public float[] getRotationState() {
      return new float[]{this.rollRate, this.pitchRate, this.yawRate, this.swingRoll, this.swingRollRate, this.swingPitch, this.swingPitchRate};
   }

   public void setRotationState(float[] state) {
      if (state != null && state.length >= 7) {
         this.rollRate = state[0];
         this.pitchRate = state[1];
         this.yawRate = state[2];
         this.swingRoll = state[3];
         this.swingRollRate = state[4];
         this.swingPitch = state[5];
         this.swingPitchRate = state[6];
      } else {
         this.stopRotation();
      }
   }

   public float getMaxStaticThrust() {
      return this.maxStaticThrust;
   }

   public float getWindingResistance() {
      return this.electricalResistance;
   }

   public float getInertiaRoll() {
      return this.inertiaRoll;
   }

   public float getInertiaPitch() {
      return this.inertiaPitch;
   }

   public float getInertiaYaw() {
      return this.inertiaYaw;
   }

   public float getMassKg() {
      return this.massKg;
   }

   public float getPitchRate() {
      return this.pitchRate * (float) (180.0 / Math.PI);
   }

   public float getRollRate() {
      return this.rollRate * (float) (180.0 / Math.PI);
   }

   public float getYawRate() {
      return this.yawRate * (float) (180.0 / Math.PI);
   }

   public boolean isFlightMode3d() {
      return this.flightMode3d;
   }

   public boolean isNoseCamera() {
      return this.noseCamera;
   }

   private static float clampRate(float value) {
      return Math.max(0.0F, Math.min(2.55F, value));
   }

   private static float clampUnit(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   private static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }

   private record MotorSetup(DronePreset preset, float kv, float propDiameter, float propPitch, float thrustMultiplier) {
   }

   private record RotorForces(Vector3f force, Vector3f torque) {
   }
}
