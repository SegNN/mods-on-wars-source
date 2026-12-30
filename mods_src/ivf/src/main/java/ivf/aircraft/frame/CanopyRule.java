package ivf.aircraft.frame;

public final class CanopyRule {
   private final CanopyRule.Spec spec;
   private Boolean manual;
   private long boarded = Long.MIN_VALUE;

   public CanopyRule(CanopyRule.Spec spec) {
      this.spec = spec;
   }

   public CanopyRule.Spec spec() {
      return this.spec;
   }

   public boolean target(long tick, boolean occupied, boolean onWheels, double groundSpeed) {
      if ((onWheels || this.spec.airborne()) && !(groundSpeed > this.spec.taxiSpeed())) {
         if (this.manual != null) {
            return this.manual;
         } else if (!this.spec.automatic() || !onWheels) {
            return false;
         } else {
            return !occupied
               ? this.spec.parkedOpen() || this.boarded != Long.MIN_VALUE && tick - this.boarded < this.spec.closeDelayTicks()
               : this.boarded != Long.MIN_VALUE && tick - this.boarded < this.spec.closeDelayTicks();
         }
      } else {
         this.manual = null;
         return false;
      }
   }

   public void boarded(long tick) {
      this.boarded = tick;
      this.manual = null;
   }

   public void left() {
      this.boarded = Long.MIN_VALUE;
      this.manual = null;
   }

   public boolean toggle(boolean current, boolean onWheels, double groundSpeed) {
      if (onWheels ? !(groundSpeed > this.spec.crewSpeed()) : this.spec.airborne() && !(groundSpeed > this.spec.taxiSpeed())) {
         this.manual = !current;
         return true;
      } else {
         return false;
      }
   }

   public int manual() {
      return this.manual == null ? -1 : (this.manual ? 1 : 0);
   }

   public void manual(int value) {
      this.manual = value < 0 ? null : value > 0;
   }

   public record Spec(String object, int seat, double taxiSpeed, double crewSpeed, int closeDelayTicks, boolean airborne, boolean automatic, boolean parkedOpen) {
      public Spec(String object, int seat, double taxiSpeed, double crewSpeed, int closeDelayTicks, boolean airborne, boolean automatic, boolean parkedOpen) {
         if (object != null && taxiSpeed > 0.0 && crewSpeed >= 0.0 && closeDelayTicks >= 0) {
            this.object = object;
            this.seat = seat;
            this.taxiSpeed = taxiSpeed;
            this.crewSpeed = crewSpeed;
            this.closeDelayTicks = closeDelayTicks;
            this.airborne = airborne;
            this.automatic = automatic;
            this.parkedOpen = parkedOpen;
         } else {
            throw new IllegalArgumentException("Canopy rule");
         }
      }

      public Spec(String object, int seat, double taxiSpeed, double crewSpeed, int closeDelayTicks) {
         this(object, seat, taxiSpeed, crewSpeed, closeDelayTicks, false, true, true);
      }
   }
}
