package ivf.humvee;

import java.util.Arrays;

public final class HumveeDamage {
   public static final int VALID_MASK = (1 << HumveeDamage.Part.values().length) - 1 | 2013265920;
   public static final int WHEEL_MASK = Arrays.stream(HumveeDamage.Part.values())
      .filter(HumveeDamage.Part::wheel)
      .mapToInt(HumveeDamage.Part::bit)
      .reduce(0, (a, b) -> a | b);
   private final double[] absorbed = new double[HumveeDamage.Part.values().length];
   private int broken;
   private int punctured;
   private final int[] bullets = new int[HumveeDamage.Part.values().length + 4];
   private final GlassState glass = new GlassState();
   static final int LEGACY_PARTS = HumveeDamage.Part.LEFT_MID2.ordinal();
   static final int ROUND52_PARTS = HumveeDamage.Part.AMMO.ordinal();

   public int bullets(HumveeDamage.Part part) {
      return this.bullets[part.ordinal()];
   }

   public int glassPoints(int pane) {
      return this.bullets[HumveeDamage.Part.values().length + pane];
   }

   public boolean glassBroken(int pane) {
      return pane >= 0 && pane < 4 && (this.broken & GlassPanes.bit(pane)) != 0;
   }

   public int glassMask() {
      return this.broken & 2013265920;
   }

   public boolean glassHit(int pane, int points, int limit) {
      if (pane >= 0 && pane < 4 && points >= 1 && !this.glassBroken(pane)) {
         int slot = HumveeDamage.Part.values().length + pane;
         int total = this.bullets[slot] + points;
         this.bullets[slot] = Math.min(1000, total);
         if (total < limit) {
            return false;
         } else {
            this.broken = this.broken | GlassPanes.bit(pane);
            return true;
         }
      } else {
         return false;
      }
   }

   public GlassState glass() {
      return this.glass;
   }

   public boolean glassDamaged() {
      return this.glassMask() != 0 || !this.glass.whole();
   }

   public void repairGlass() {
      this.glass.clear();

      for (int i = 0; i < 4; i++) {
         this.bullets[HumveeDamage.Part.values().length + i] = 0;
      }

      this.broken &= -2013265921;
   }

   public int[] bulletCounts() {
      return (int[])this.bullets.clone();
   }

   public void restoreBullets(int[] counts) {
      Arrays.fill(this.bullets, 0);
      int parts = counts.length == LEGACY_PARTS + 4 ? LEGACY_PARTS : (counts.length == ROUND52_PARTS + 4 ? ROUND52_PARTS : HumveeDamage.Part.values().length);

      for (int i = 0; i < Math.min(Math.min(counts.length, parts), HumveeDamage.Part.values().length); i++) {
         this.bullets[i] = Math.max(0, Math.min(1000, counts[i]));
      }

      for (int pane = 0; pane < 4 && parts + pane < counts.length; pane++) {
         this.bullets[HumveeDamage.Part.values().length + pane] = Math.max(0, Math.min(1000, counts[parts + pane]));
      }
   }

   public BulletRules.Effect bullet(HumveeDamage.Part part, int weight) {
      int limit = BulletRules.limit(part);
      if (limit != 0 && weight >= 1 && !this.broken(part)) {
         int before = this.bullets[part.ordinal()];
         int after = Math.min(1000, before + weight);
         this.bullets[part.ordinal()] = after;
         this.absorbed[part.ordinal()] = Math.max(this.absorbed[part.ordinal()], Math.min(part.failureJoules, part.failureJoules * after / limit));
         if (after >= limit) {
            this.absorbed[part.ordinal()] = Math.max(this.absorbed[part.ordinal()], part.failureJoules);
            this.broken = this.broken | part.bit();
            if (part.wheel()) {
               this.punctured = this.punctured | part.bit();
            }

            return BulletRules.Effect.BROKEN;
         } else if (part.wheel() && after >= 80 && before < 80 && (this.punctured & part.bit()) == 0) {
            this.punctured = this.punctured | part.bit();
            return BulletRules.Effect.BURST;
         } else {
            return BulletRules.Effect.NONE;
         }
      } else {
         return BulletRules.Effect.NONE;
      }
   }

   public boolean broken(HumveeDamage.Part part) {
      return (this.broken & part.bit()) != 0;
   }

   public int brokenMask() {
      return this.broken;
   }

   public int puncturedMask() {
      return this.punctured;
   }

   public double absorbed(HumveeDamage.Part part) {
      return this.absorbed[part.ordinal()];
   }

   public double integrity(HumveeDamage.Part part) {
      return this.broken(part) ? 0.0 : Math.max(0.0, 1.0 - this.absorbed(part) / part.failureJoules);
   }

   public boolean absorb(HumveeDamage.Part part, double joules) {
      if (!Double.isFinite(joules) || joules < 0.0) {
         throw new IllegalArgumentException("Damage energy");
      } else if (this.broken(part)) {
         return false;
      } else {
         this.absorbed[part.ordinal()] = Math.min(1000000.0, this.absorbed[part.ordinal()] + joules);
         if (part.wheel() && joules > 100.0) {
            this.punctured = this.punctured | part.bit();
         }

         if (this.absorbed[part.ordinal()] >= part.failureJoules) {
            this.broken = this.broken | part.bit();
            return true;
         } else {
            return false;
         }
      }
   }

   public HumveeDamage.Snapshot snapshot() {
      return new HumveeDamage.Snapshot(this.broken, this.punctured, this.absorbed);
   }

   public void repair(HumveeDamage.Part part) {
      this.absorbed[part.ordinal()] = 0.0;
      this.bullets[part.ordinal()] = 0;
      this.broken = this.broken & ~part.bit();
      this.punctured = this.punctured & ~part.bit();
      if (part.panel()) {
         this.repairGlass();
      }
   }

   public void masks(int failed, int flat) {
      this.restore(new HumveeDamage.Snapshot(failed, flat, this.absorbed));
   }

   public void restore(HumveeDamage.Snapshot state) {
      this.broken = state.broken();
      this.punctured = state.punctured();
      System.arraycopy(state.energy(), 0, this.absorbed, 0, this.absorbed.length);
   }

   public static enum Part {
      LEFT_REAR("left-rear", 2100.0),
      LEFT_FRONT("left-front", 2100.0),
      RIGHT_REAR("right-rear", 2100.0),
      RIGHT_FRONT("right-front", 2100.0),
      HATCH1("hatch1", 3200.0),
      HATCH2("hatch2", 3200.0),
      HATCH3("hatch3", 3200.0),
      HATCH4("hatch4", 3200.0),
      ROOF("luk_gun", 2600.0),
      TAILGATE("bagaz", 4200.0),
      LOWER_TAILGATE("bagaz_2", 2800.0),
      GUN("gun", 2800.0),
      TURRET("turret", 4800.0),
      ENGINE("engine", 2400.0),
      FUEL("fuel", 1700.0),
      TRANSMISSION("transmission", 2600.0),
      SPARE_HATCH("wheel_hatch", 3000.0),
      LEFT_MID("left-mid", 2800.0),
      RIGHT_MID("right-mid", 2800.0),
      DOOR_LEFT("door_left", 3200.0),
      DOOR_RIGHT("door_right", 3200.0),
      LEFT_MID2("left-mid2", 2800.0),
      RIGHT_MID2("right-mid2", 2800.0),
      AMMO("ammo", 12000.0);

      public final String id;
      public final double failureJoules;

      private Part(String id, double failureJoules) {
         this.id = id;
         this.failureJoules = failureJoules;
      }

      public int bit() {
         return 1 << this.ordinal();
      }

      public boolean wheel() {
         return this.ordinal() < 4 || this == LEFT_MID || this == RIGHT_MID || this == LEFT_MID2 || this == RIGHT_MID2;
      }

      public boolean panel() {
         return this.ordinal() >= 4 && this.ordinal() <= 10 || this == SPARE_HATCH || this == DOOR_LEFT || this == DOOR_RIGHT;
      }

      public boolean internal() {
         return this == ENGINE || this == TRANSMISSION || this == FUEL || this == AMMO;
      }

      public boolean detachable() {
         return this.wheel() || this.panel() || this == GUN || this == TURRET;
      }

      public static HumveeDamage.Part named(String id) {
         return Arrays.stream(values()).filter(p -> p.id.equals(id)).findFirst().orElse(null);
      }
   }

   public record Snapshot(int broken, int punctured, double[] energy) {
      public Snapshot(int broken, int punctured, double[] energy) {
         energy = (double[])energy.clone();
         if ((broken & ~HumveeDamage.VALID_MASK) == 0
            && (punctured & ~HumveeDamage.WHEEL_MASK) == 0
            && energy.length == HumveeDamage.Part.values().length
            && !Arrays.stream(energy).anyMatch(e -> !Double.isFinite(e) || e < 0.0 || e > 1000000.0)) {
            this.broken = broken;
            this.punctured = punctured;
            this.energy = energy;
         } else {
            throw new IllegalArgumentException("Vehicle damage state");
         }
      }

      public double[] energy() {
         return (double[])this.energy.clone();
      }
   }
}
