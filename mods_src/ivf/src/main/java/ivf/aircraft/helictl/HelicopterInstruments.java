package ivf.aircraft.helictl;

import java.util.Arrays;
import java.util.Objects;

public record HelicopterInstruments(
   float rotorRpm,
   float[] powerTurbine,
   float[] gasGenerator,
   float[] torque,
   float[] turbineTemp,
   int enginesRunning,
   int enginesStarting,
   int engineFires,
   float indicatedAirspeed,
   float radarAltitude,
   float baroAltitude,
   float verticalSpeed,
   float heading,
   float pitch,
   float roll,
   float slipBall,
   float groundForward,
   float groundRight,
   float fuel,
   float fuelCapacity,
   float loadFactor,
   HelicopterControls controls,
   int afcsEngaged,
   boolean onGround,
   float rotorStall,
   float vortexRing,
   float tipMach
) {
   public static final int SCALARS = 17;

   public HelicopterInstruments(
      float rotorRpm,
      float[] powerTurbine,
      float[] gasGenerator,
      float[] torque,
      float[] turbineTemp,
      int enginesRunning,
      int enginesStarting,
      int engineFires,
      float indicatedAirspeed,
      float radarAltitude,
      float baroAltitude,
      float verticalSpeed,
      float heading,
      float pitch,
      float roll,
      float slipBall,
      float groundForward,
      float groundRight,
      float fuel,
      float fuelCapacity,
      float loadFactor,
      HelicopterControls controls,
      int afcsEngaged,
      boolean onGround
   ) {
      this(
         rotorRpm,
         powerTurbine,
         gasGenerator,
         torque,
         turbineTemp,
         enginesRunning,
         enginesStarting,
         engineFires,
         indicatedAirspeed,
         radarAltitude,
         baroAltitude,
         verticalSpeed,
         heading,
         pitch,
         roll,
         slipBall,
         groundForward,
         groundRight,
         fuel,
         fuelCapacity,
         loadFactor,
         controls,
         afcsEngaged,
         onGround,
         0.0F,
         0.0F,
         0.0F
      );
   }

   public HelicopterInstruments(
      float rotorRpm,
      float[] powerTurbine,
      float[] gasGenerator,
      float[] torque,
      float[] turbineTemp,
      int enginesRunning,
      int enginesStarting,
      int engineFires,
      float indicatedAirspeed,
      float radarAltitude,
      float baroAltitude,
      float verticalSpeed,
      float heading,
      float pitch,
      float roll,
      float slipBall,
      float groundForward,
      float groundRight,
      float fuel,
      float fuelCapacity,
      float loadFactor,
      HelicopterControls controls,
      int afcsEngaged,
      boolean onGround,
      float rotorStall,
      float vortexRing,
      float tipMach
   ) {
      powerTurbine = (float[])powerTurbine.clone();
      gasGenerator = (float[])gasGenerator.clone();
      torque = (float[])torque.clone();
      turbineTemp = (float[])turbineTemp.clone();
      int n = powerTurbine.length;
      if (n >= 1 && n <= 4 && gasGenerator.length == n && torque.length == n && turbineTemp.length == n) {
         for (float[] a : new float[][]{powerTurbine, gasGenerator, torque, turbineTemp}) {
            for (float v : a) {
               if (!Float.isFinite(v) || Math.abs(v) > 5000.0F) {
                  throw new IllegalArgumentException("Helicopter instruments");
               }
            }
         }

         for (float vx : new float[]{
            rotorRpm,
            indicatedAirspeed,
            baroAltitude,
            verticalSpeed,
            heading,
            pitch,
            roll,
            slipBall,
            groundForward,
            groundRight,
            fuel,
            fuelCapacity,
            loadFactor,
            rotorStall,
            vortexRing,
            tipMach
         }) {
            if (!Float.isFinite(vx) || Math.abs(vx) > 100000.0F) {
               throw new IllegalArgumentException("Helicopter instruments");
            }
         }

         if (!Float.isNaN(radarAltitude) && (!Float.isFinite(radarAltitude) || Math.abs(radarAltitude) > 100000.0F)) {
            throw new IllegalArgumentException("Helicopter instruments");
         } else if (enginesRunning >>> n == 0 && enginesStarting >>> n == 0 && engineFires >>> n == 0 && afcsEngaged >>> 4 == 0) {
            this.rotorRpm = rotorRpm;
            this.powerTurbine = powerTurbine;
            this.gasGenerator = gasGenerator;
            this.torque = torque;
            this.turbineTemp = turbineTemp;
            this.enginesRunning = enginesRunning;
            this.enginesStarting = enginesStarting;
            this.engineFires = engineFires;
            this.indicatedAirspeed = indicatedAirspeed;
            this.radarAltitude = radarAltitude;
            this.baroAltitude = baroAltitude;
            this.verticalSpeed = verticalSpeed;
            this.heading = heading;
            this.pitch = pitch;
            this.roll = roll;
            this.slipBall = slipBall;
            this.groundForward = groundForward;
            this.groundRight = groundRight;
            this.fuel = fuel;
            this.fuelCapacity = fuelCapacity;
            this.loadFactor = loadFactor;
            this.controls = controls;
            this.afcsEngaged = afcsEngaged;
            this.onGround = onGround;
            this.rotorStall = rotorStall;
            this.vortexRing = vortexRing;
            this.tipMach = tipMach;
         } else {
            throw new IllegalArgumentException("Helicopter instruments");
         }
      } else {
         throw new IllegalArgumentException("Helicopter instruments");
      }
   }

   public int engineCount() {
      return this.torque.length;
   }

   public float powerTurbine(int engine) {
      return this.powerTurbine[engine];
   }

   public float gasGenerator(int engine) {
      return this.gasGenerator[engine];
   }

   public float torque(int engine) {
      return this.torque[engine];
   }

   public float turbineTemp(int engine) {
      return this.turbineTemp[engine];
   }

   public boolean running(int engine) {
      return (this.enginesRunning >> engine & 1) != 0;
   }

   public boolean starting(int engine) {
      return (this.enginesStarting >> engine & 1) != 0;
   }

   public boolean fire(int engine) {
      return (this.engineFires >> engine & 1) != 0;
   }

   public double groundSpeed() {
      return Math.hypot(this.groundForward, this.groundRight);
   }

   public float[] powerTurbine() {
      return (float[])this.powerTurbine.clone();
   }

   public float[] gasGenerator() {
      return (float[])this.gasGenerator.clone();
   }

   public float[] torque() {
      return (float[])this.torque.clone();
   }

   public float[] turbineTemp() {
      return (float[])this.turbineTemp.clone();
   }

   @Override
   public boolean equals(Object o) {
      return o instanceof HelicopterInstruments i
         && Arrays.equals(i.powerTurbine, this.powerTurbine)
         && Arrays.equals(i.gasGenerator, this.gasGenerator)
         && Arrays.equals(i.torque, this.torque)
         && Arrays.equals(i.turbineTemp, this.turbineTemp)
         && Arrays.equals(i.scalars(), this.scalars())
         && i.enginesRunning == this.enginesRunning
         && i.enginesStarting == this.enginesStarting
         && i.engineFires == this.engineFires
         && Objects.equals(i.controls, this.controls)
         && i.afcsEngaged == this.afcsEngaged
         && i.onGround == this.onGround;
   }

   @Override
   public int hashCode() {
      return Arrays.hashCode(this.scalars()) * 31 + Arrays.hashCode(this.torque);
   }

   public float[] scalars() {
      return new float[]{
         this.rotorRpm,
         this.indicatedAirspeed,
         this.radarAltitude,
         this.baroAltitude,
         this.verticalSpeed,
         this.heading,
         this.pitch,
         this.roll,
         this.slipBall,
         this.groundForward,
         this.groundRight,
         this.fuel,
         this.fuelCapacity,
         this.loadFactor,
         this.rotorStall,
         this.vortexRing,
         this.tipMach
      };
   }

   public static HelicopterInstruments of(
      float[] s, float[] np, float[] ng, float[] q, float[] tgt, int running, int starting, int fires, HelicopterControls controls, int afcs, boolean onGround
   ) {
      if (s.length != 17) {
         throw new IllegalArgumentException("Helicopter instruments");
      } else {
         return new HelicopterInstruments(
            s[0],
            np,
            ng,
            q,
            tgt,
            running,
            starting,
            fires,
            s[1],
            s[2],
            s[3],
            s[4],
            s[5],
            s[6],
            s[7],
            s[8],
            s[9],
            s[10],
            s[11],
            s[12],
            s[13],
            controls,
            afcs,
            onGround,
            s[14],
            s[15],
            s[16]
         );
      }
   }
}
