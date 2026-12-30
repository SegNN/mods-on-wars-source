package ivf.forge.aircraft.preflight;

import ivf.aircraft.preflight.BrakeChute;
import ivf.aircraft.preflight.F16Startup;
import ivf.aircraft.preflight.GroundCovers;
import ivf.aircraft.preflight.Su25Startup;
import net.minecraft.nbt.CompoundTag;

public final class PreflightState {
   public static final String TAG = "IvfPreflight";
   public final PreflightState.Type type;
   public boolean procedure;
   public final GroundCovers covers;
   public final Su25Startup su25;
   public final F16Startup f16;
   public final BrakeChute chute = new BrakeChute();
   public int fuelMask = -1;
   public int running;
   public int starting;
   public float spool;
   public float wingLeft = 1.0F;
   public float wingRight = 1.0F;
   public double chuteClock;
   public boolean quick;

   PreflightState(PreflightState.Type type) {
      this.type = type;
      this.covers = new GroundCovers(type == PreflightState.Type.SU25 ? GroundCovers.SU25 : GroundCovers.F16);
      this.su25 = type == PreflightState.Type.SU25 ? new Su25Startup() : null;
      this.f16 = type == PreflightState.Type.F16 ? new F16Startup() : null;
      this.ready();
   }

   void ready() {
      this.procedure = false;
      this.covers.mask(0L);
      if (this.su25 != null) {
         this.su25.ready();
      }

      if (this.f16 != null) {
         this.f16.ready();
      }
   }

   void parked(boolean[] loaded) {
      this.procedure = true;
      this.covers.parked(loaded);
      if (this.su25 != null) {
         this.su25.bits(0, 1.0);
      }

      if (this.f16 != null) {
         this.f16.restore(4096, new double[]{0.0, 0.0, 0.0, 0.0, 1.0});
      }

      this.chute.stage(BrakeChute.Stage.PACKED);
   }

   public CompoundTag save() {
      CompoundTag t = new CompoundTag();
      t.putBoolean("Procedure", this.procedure);
      t.putLong("Covers", this.covers.mask());
      t.putByte("Chute", (byte)this.chute.stage().ordinal());
      if (this.su25 != null) {
         t.putInt("Su25", this.su25.bits());
         t.putDouble("Charge", this.su25.charge());
      }

      if (this.f16 != null) {
         t.putInt("F16", this.f16.bits());
         double[] n = this.f16.numbers();

         for (int i = 0; i < n.length; i++) {
            t.putDouble("F16n" + i, n[i]);
         }
      }

      t.putFloat("WingL", this.wingLeft);
      t.putFloat("WingR", this.wingRight);
      return t;
   }

   public void load(CompoundTag t) {
      this.procedure = t.getBoolean("Procedure");
      this.covers.mask(t.getLong("Covers"));
      int c = t.getByte("Chute");
      this.chute.stage(BrakeChute.Stage.values()[Math.max(0, Math.min(2, c))]);
      if (this.su25 != null) {
         this.su25.bits(t.getInt("Su25"), t.contains("Charge") ? t.getDouble("Charge") : 1.0);
      }

      if (this.f16 != null) {
         double[] n = new double[5];

         for (int i = 0; i < n.length; i++) {
            n[i] = t.getDouble("F16n" + i);
         }

         this.f16.restore(t.getInt("F16"), n);
      }

      this.wingLeft = t.contains("WingL") ? t.getFloat("WingL") : 1.0F;
      this.wingRight = t.contains("WingR") ? t.getFloat("WingR") : 1.0F;
   }

   CompoundTag packet() {
      CompoundTag t = this.save();
      t.putInt("Fuel", this.fuelMask);
      t.putByte("Run", (byte)this.running);
      t.putByte("Start", (byte)this.starting);
      t.putFloat("Spool", this.spool);
      t.putDouble("ChuteClock", this.chuteClock);
      t.putBoolean("Quick", this.quick);
      return t;
   }

   void receive(CompoundTag t) {
      BrakeChute.Stage before = this.chute.stage();
      this.load(t);
      this.fuelMask = t.getInt("Fuel");
      this.running = t.getByte("Run");
      this.starting = t.getByte("Start");
      this.spool = t.getFloat("Spool");
      this.quick = t.getBoolean("Quick");
      if (this.chute.stage() == BrakeChute.Stage.TOWED && before != BrakeChute.Stage.TOWED) {
         this.chuteClock = t.getDouble("ChuteClock");
      }

      if (this.su25 != null) {
         this.su25.engines(new boolean[]{(this.running & 1) != 0, (this.running & 2) != 0}, new boolean[]{(this.starting & 1) != 0, (this.starting & 2) != 0});
      }

      if (this.f16 != null) {
         this.f16.engine((this.running & 1) != 0, (this.starting & 1) != 0, this.spool);
      }
   }

   public static enum Type {
      SU25,
      F16;
   }
}
