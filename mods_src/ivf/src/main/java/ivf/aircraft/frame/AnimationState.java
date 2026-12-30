package ivf.aircraft.frame;

import java.util.List;

public final class AnimationState {
   public static final int MAX_OBJECTS = 31;
   private final List<AnimatedObject> objects;
   private final boolean[] target;
   private final boolean[] gone;
   private final double[] amount;
   private final double[] previous;

   public AnimationState(List<AnimatedObject> objects) {
      if (objects.size() > 31) {
         throw new IllegalArgumentException("Animated object budget");
      } else {
         this.objects = List.copyOf(objects);
         this.target = new boolean[objects.size()];
         this.gone = new boolean[objects.size()];
         this.amount = new double[objects.size()];
         this.previous = new double[objects.size()];
      }
   }

   public List<AnimatedObject> objects() {
      return this.objects;
   }

   public int size() {
      return this.objects.size();
   }

   public int index(String object) {
      for (int i = 0; i < this.objects.size(); i++) {
         if (this.objects.get(i).object().equals(object)) {
            return i;
         }
      }

      return -1;
   }

   public boolean target(int i) {
      return this.target[i];
   }

   public boolean set(int i, boolean open) {
      if (this.target[i] == open) {
         return false;
      } else {
         this.target[i] = open;
         return true;
      }
   }

   public boolean gone(int i) {
      return this.gone[i];
   }

   public boolean jettison(int i) {
      if (this.gone[i]) {
         return false;
      } else {
         this.gone[i] = true;
         return true;
      }
   }

   public void settle(int i) {
      this.amount[i] = this.previous[i] = this.target[i] ? 1.0 : 0.0;
   }

   public double amount(int i) {
      return this.amount[i];
   }

   public double amount(int i, double partial) {
      return this.previous[i] + (this.amount[i] - this.previous[i]) * Math.max(0.0, Math.min(1.0, partial));
   }

   public boolean settled() {
      for (int i = 0; i < this.amount.length; i++) {
         if (this.amount[i] != (this.target[i] ? 1 : 0)) {
            return false;
         }
      }

      return true;
   }

   public void step(double seconds) {
      for (int i = 0; i < this.amount.length; i++) {
         this.previous[i] = this.amount[i];
         double rate = seconds / this.objects.get(i).travelSeconds();
         this.amount[i] = this.target[i] ? Math.min(1.0, this.amount[i] + rate) : Math.max(0.0, this.amount[i] - rate);
      }
   }

   public int mask() {
      int m = 0;

      for (int i = 0; i < this.target.length; i++) {
         if (this.target[i]) {
            m |= 1 << i;
         }
      }

      return m;
   }

   public int goneMask() {
      int m = 0;

      for (int i = 0; i < this.gone.length; i++) {
         if (this.gone[i]) {
            m |= 1 << i;
         }
      }

      return m;
   }

   public float[] amounts() {
      float[] out = new float[this.amount.length];

      for (int i = 0; i < out.length; i++) {
         out[i] = (float)this.amount[i];
      }

      return out;
   }

   public void restore(int mask, int goneMask, float[] amounts) {
      for (int i = 0; i < this.target.length; i++) {
         this.target[i] = (mask & 1 << i) != 0;
         this.gone[i] = (goneMask & 1 << i) != 0;
         if (amounts != null && amounts.length == this.amount.length && Float.isFinite(amounts[i])) {
            this.amount[i] = this.previous[i] = Math.max(0.0F, Math.min(1.0F, amounts[i]));
         }
      }
   }
}
