package ivf.forge.vehicle;

import ivf.physics.tracks.TrackedSpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;

public final class Bmp2Weapons {
   private final TrackedSpec spec;
   private final List<Bmp2Weapons.Ammo> carried;
   private final List<Bmp2Weapons.Ammo> roof;
   private final int[] capacities = new int[Bmp2Weapons.Ammo.values().length];
   private final int[] rounds = new int[Bmp2Weapons.Ammo.values().length];
   private final int[] reloads = new int[Bmp2Weapons.Ammo.values().length];
   private final int[] incoming = new int[Bmp2Weapons.Ammo.values().length];
   private Bmp2Weapons.Ammo selected;
   private final double[] cooldowns = new double[Bmp2Weapons.Group.values().length];
   public static final int JAM_TICKS = 120;
   public static final double SHOT_HEAT = 0.03;
   public static final double KEEP = Math.exp(-0.0055);
   public static final double JAM_HEAT = 0.9;
   public static final double COOL_HEAT = 0.2;
   public static final double JAM_KEEP = Math.pow(0.22222222222222224, 0.008333333333333333);
   private final double[] heats = new double[Bmp2Weapons.Group.values().length];
   private final int[] jams = new int[Bmp2Weapons.Group.values().length];
   public static final int TOW_RELOAD_TICKS = 1200;
   private long beat;
   private double owed;
   private static final double OWED_MOST = 200.0;
   static final int MAX_LOAD = 20000;

   private static boolean heats(Bmp2Weapons.Ammo a) {
      return (a.group == Bmp2Weapons.Group.CANNON || a.group == Bmp2Weapons.Group.SECOND) && a != Bmp2Weapons.Ammo.AGS30 && a.fireDelay < 20.0;
   }

   private void warm(Bmp2Weapons.Ammo a) {
      int g = a.group.ordinal();
      if (heats(a) && (this.heats[g] = this.heats[g] + 0.03) >= 0.9) {
         this.jams[g] = 120;
      }
   }

   public int jamTicks(Bmp2Weapons.Ammo a) {
      return heats(a) ? this.jams[a.group.ordinal()] : 0;
   }

   public int jam() {
      return this.jams[Bmp2Weapons.Group.CANNON.ordinal()] | this.jams[Bmp2Weapons.Group.SECOND.ordinal()] << 8;
   }

   public void receiveJam(int packed) {
      this.jams[Bmp2Weapons.Group.CANNON.ordinal()] = Math.min(120, packed & 0xFF);
      this.jams[Bmp2Weapons.Group.SECOND.ordinal()] = Math.min(120, packed >> 8 & 0xFF);
   }

   public Bmp2Weapons() {
      this(TrackedSpec.BMP2);
   }

   public Bmp2Weapons(TrackedSpec spec) {
      this.spec = spec;
      ArrayList<Bmp2Weapons.Ammo> list = new ArrayList<>();
      ArrayList<Bmp2Weapons.Ammo> roofs = new ArrayList<>();

      for (String load : spec.loads()) {
         list.add(this.parse(load));
      }

      for (TrackedSpec.RoofGun gun : spec.roofGuns()) {
         roofs.add(this.parse(gun.load()));
      }

      this.carried = List.copyOf(list);
      this.roof = List.copyOf(roofs);
      this.selected = this.carried.get(0);

      for (Bmp2Weapons.Ammo a : this.all()) {
         this.rounds[a.ordinal()] = this.capacities[a.ordinal()];
      }
   }

   private Bmp2Weapons.Ammo parse(String load) {
      int colon = load.indexOf(58);
      Bmp2Weapons.Ammo a = Bmp2Weapons.Ammo.valueOf(colon < 0 ? load : load.substring(0, colon));
      this.capacities[a.ordinal()] = colon < 0 ? a.capacity : Integer.parseInt(load.substring(colon + 1));
      return a;
   }

   public TrackedSpec spec() {
      return this.spec;
   }

   public List<Bmp2Weapons.Ammo> roof() {
      return this.roof;
   }

   public List<Bmp2Weapons.Ammo> all() {
      ArrayList<Bmp2Weapons.Ammo> list = new ArrayList<>(this.carried);
      list.addAll(this.roof);
      return list;
   }

   public boolean ready(Bmp2Weapons.Ammo ammo) {
      int i = ammo.ordinal();
      return this.rounds[i] > 0 && this.reloads[i] == 0 && this.cooldowns[ammo.group.ordinal()] <= 0.0;
   }

   public void spend(Bmp2Weapons.Ammo ammo) {
      this.rounds[ammo.ordinal()]--;
      this.cooldowns[ammo.group.ordinal()] += this.delay(ammo);
   }

   public void hold(Bmp2Weapons.Group group, double ticks) {
      this.cooldowns[group.ordinal()] += ticks;
   }

   private double delay(Bmp2Weapons.Ammo a) {
      int i = a.ordinal();
      return a == Bmp2Weapons.Ammo.TOW && this.rounds[i] > 0 && (this.capacities[i] - this.rounds[i]) % 2 == 0 ? a.fireDelay + 1200.0 : a.fireDelay;
   }

   public int towsInLauncher() {
      int i = Bmp2Weapons.Ammo.TOW.ordinal();
      return this.rounds[i] <= 0 ? 0 : ((this.capacities[i] - this.rounds[i]) % 2 == 0 ? Math.min(2, this.rounds[i]) : 1);
   }

   public List<Bmp2Weapons.Ammo> carried() {
      return this.carried;
   }

   public boolean carries(Bmp2Weapons.Ammo ammo) {
      return this.capacities[ammo.ordinal()] > 0;
   }

   public int capacity(Bmp2Weapons.Ammo ammo) {
      return this.capacities[ammo.ordinal()];
   }

   public Bmp2Weapons.Ammo selected() {
      return this.selected;
   }

   public int rounds(Bmp2Weapons.Ammo ammo) {
      return this.rounds[ammo.ordinal()];
   }

   public List<Integer> loads() {
      ArrayList<Integer> list = new ArrayList<>();

      for (int r : this.rounds) {
         list.add(r);
      }

      return List.copyOf(list);
   }

   public int reloadTicks(Bmp2Weapons.Ammo ammo) {
      return this.reloads[ammo.ordinal()];
   }

   public List<Integer> reloads() {
      ArrayList<Integer> list = new ArrayList<>();

      for (int r : this.reloads) {
         list.add(r);
      }

      return List.copyOf(list);
   }

   public int reloading() {
      int mask = 0;

      for (int i = 0; i < this.reloads.length; i++) {
         if (this.reloads[i] > 0) {
            mask |= 1 << i;
         }
      }

      return mask;
   }

   public double cooldown() {
      return this.cooldowns[this.selected.group.ordinal()];
   }

   public void select(Bmp2Weapons.Ammo ammo) {
      if (this.carries(ammo)) {
         this.selected = ammo;
      }
   }

   private int late(long now) {
      if (this.beat != 0L) {
         this.owed = Math.max(0.0, Math.min(200.0, this.owed + (now - this.beat) / 5.0E7 - 1.0));
      }

      this.beat = now;
      int n = this.owed < 2.0 ? 0 : (int)Math.min(40.0, this.owed);
      this.owed -= n;
      return n;
   }

   public void tick() {
      this.tick(this.late(System.nanoTime()));
   }

   void tick(int late) {
      for (int g = 0; g < this.cooldowns.length; g++) {
         this.cooldowns[g] = Math.max(-1.0, this.cooldowns[g] - 1.0);
         this.heats[g] = this.heats[g] * (this.jams[g] > 0 ? JAM_KEEP : KEEP);
         if (this.jams[g] > 0) {
            this.jams[g]--;
         }
      }

      int launcher = Bmp2Weapons.Group.MISSILE.ordinal();
      if (late > 0 && this.cooldowns[launcher] > 0.0) {
         this.cooldowns[launcher] = Math.max(0.0, this.cooldowns[launcher] - late);
      }

      for (Bmp2Weapons.Ammo a : Bmp2Weapons.Ammo.values()) {
         int i = a.ordinal();
         if (this.reloads[i] > 0 && (this.reloads[i] = Math.max(0, this.reloads[i] - 1 - late)) == 0) {
            this.rounds[i] = Math.min(this.capacities[i], this.rounds[i] + this.incoming[i]);
            this.incoming[i] = 0;
         }
      }
   }

   public void tickClient() {
      for (int i = 0; i < this.reloads.length; i++) {
         if (this.reloads[i] > 1) {
            this.reloads[i]--;
         }
      }

      for (int g = 0; g < this.jams.length; g++) {
         if (this.jams[g] > 0) {
            this.jams[g]--;
         }
      }
   }

   public boolean ready() {
      int i = this.selected.ordinal();
      return this.rounds[i] > 0 && this.reloads[i] == 0 && this.cooldowns[this.selected.group.ordinal()] <= 0.0 && this.jamTicks(this.selected) == 0;
   }

   public boolean accepts(Bmp2Weapons.Ammo ammo) {
      int i = ammo.ordinal();
      return this.carries(ammo) && this.reloads[i] == 0 && this.rounds[i] < this.capacities[i];
   }

   public boolean replenish(Bmp2Weapons.Ammo ammo, int amount) {
      if (amount > 0 && this.accepts(ammo)) {
         int i = ammo.ordinal();
         this.incoming[i] = Math.min(amount, this.capacities[i] - this.rounds[i]);
         this.reloads[i] = ammo.reloadTicks;
         return true;
      } else {
         return false;
      }
   }

   public void fill(Bmp2Weapons.Ammo ammo) {
      int i = ammo.ordinal();
      this.rounds[i] = this.capacities[i];
      this.reloads[i] = 0;
      this.incoming[i] = 0;
   }

   public void spend() {
      Bmp2Weapons.Ammo a = this.selected;
      this.rounds[a.ordinal()] = a == Bmp2Weapons.Ammo.SMOKE ? 0 : this.rounds[a.ordinal()] - 1;
      this.cooldowns[a.group.ordinal()] += this.delay(a);
      this.warm(a);
      if ((this.carries(Bmp2Weapons.Ammo.KOBRA) || this.carries(Bmp2Weapons.Ammo.KOMBAT) || this.carries(Bmp2Weapons.Ammo.ARKAN))
         && (a.group == Bmp2Weapons.Group.CANNON || a.group == Bmp2Weapons.Group.MISSILE)) {
         int c = Bmp2Weapons.Group.CANNON.ordinal();
         int m = Bmp2Weapons.Group.MISSILE.ordinal();
         this.cooldowns[c] = this.cooldowns[m] = Math.max(this.cooldowns[c], this.cooldowns[m]);
      }
   }

   public void receive(int selected, List<Integer> loads, List<Integer> reloads) {
      Bmp2Weapons.Ammo chosen = Bmp2Weapons.Ammo.byId(selected);
      if (this.carries(chosen)) {
         this.selected = chosen;
      }

      for (int i = 0; i < this.rounds.length; i++) {
         this.rounds[i] = i < loads.size() ? loads.get(i) : 0;
         this.reloads[i] = i < reloads.size() ? reloads.get(i) : 0;
      }
   }

   public static void validate(int selected, List<Integer> loads, List<Integer> reloads) {
      if (selected >= 0
         && selected < Bmp2Weapons.Ammo.values().length
         && loads.size() == Bmp2Weapons.Ammo.values().length
         && reloads.size() == Bmp2Weapons.Ammo.values().length) {
         for (Bmp2Weapons.Ammo a : Bmp2Weapons.Ammo.values()) {
            int r = loads.get(a.ordinal());
            int t = reloads.get(a.ordinal());
            if (r < 0 || r > 20000 || t < 0 || t > a.reloadTicks) {
               throw new IllegalArgumentException("Tracked ammunition load");
            }
         }
      } else {
         throw new IllegalArgumentException("Tracked ammunition");
      }
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.putString("Selected", this.selected.name());

      for (Bmp2Weapons.Ammo a : this.all()) {
         int i = a.ordinal();
         tag.putInt(a.name(), this.rounds[i]);
         if (this.reloads[i] > 0) {
            tag.putInt(a.name() + "Reload", this.reloads[i]);
            tag.putInt(a.name() + "Incoming", this.incoming[i]);
         }
      }

      return tag;
   }

   public void load(CompoundTag tag) {
      for (Bmp2Weapons.Ammo a : this.all()) {
         int i = a.ordinal();
         this.rounds[i] = tag.contains(a.name()) ? Math.max(0, Math.min(this.capacities[i], tag.getInt(a.name()))) : this.capacities[i];
         this.reloads[i] = Math.max(0, Math.min(a.reloadTicks, tag.getInt(a.name() + "Reload")));
         this.incoming[i] = this.reloads[i] == 0 ? 0 : Math.max(0, Math.min(this.capacities[i] - this.rounds[i], tag.getInt(a.name() + "Incoming")));
      }

      try {
         this.select(Bmp2Weapons.Ammo.valueOf(tag.getString("Selected")));
      } catch (IllegalArgumentException var5) {
         this.selected = this.carried.get(0);
      }

      Arrays.fill(this.cooldowns, 0.0);
   }

   public void loadLegacy(int cannon) {
      double share = Math.max(0, Math.min(1000, cannon)) / 1000.0;
      this.rounds[Bmp2Weapons.Ammo.AP.ordinal()] = (int)Math.round(this.capacities[Bmp2Weapons.Ammo.AP.ordinal()] * share);
      this.rounds[Bmp2Weapons.Ammo.HE.ordinal()] = (int)Math.round(this.capacities[Bmp2Weapons.Ammo.HE.ordinal()] * share);
   }

   public static enum Ammo {
      AP(160, 2.7, 400, Bmp2Weapons.Group.CANNON),
      HE(340, 2.7, 600, Bmp2Weapons.Group.CANNON),
      PKT(2000, 1.6, 300, Bmp2Weapons.Group.COAX),
      SMOKE(6, 60.0, 600, Bmp2Weapons.Group.SMOKE),
      ATGM(4, 600.0, 800, Bmp2Weapons.Group.MISSILE),
      APFSDS_125(14, 140.0, 600, Bmp2Weapons.Group.CANNON),
      HEAT_125(8, 140.0, 600, Bmp2Weapons.Group.CANNON),
      HE_125(22, 140.0, 600, Bmp2Weapons.Group.CANNON),
      NSVT(300, 1.6, 300, Bmp2Weapons.Group.ROOF),
      AP_25(225, 6.0, 600, Bmp2Weapons.Group.CANNON),
      HE_25(675, 6.0, 600, Bmp2Weapons.Group.CANNON),
      TOW(7, 100.0, 900, Bmp2Weapons.Group.MISSILE),
      M240(2200, 1.6, 300, Bmp2Weapons.Group.COAX),
      APFSDS_120(28, 130.0, 600, Bmp2Weapons.Group.CANNON),
      HEAT_120(14, 130.0, 600, Bmp2Weapons.Group.CANNON),
      M2HB(900, 2.6, 300, Bmp2Weapons.Group.ROOF),
      M240_LOADER(1400, 1.6, 300, Bmp2Weapons.Group.LOADER),
      KOBRA(4, 140.0, 600, Bmp2Weapons.Group.MISSILE),
      KOMBAT(4, 140.0, 600, Bmp2Weapons.Group.MISSILE),
      DM53(24, 130.0, 600, Bmp2Weapons.Group.CANNON),
      DM12(10, 130.0, 600, Bmp2Weapons.Group.CANNON),
      DM11(8, 130.0, 600, Bmp2Weapons.Group.CANNON),
      OF_100(34, 120.0, 600, Bmp2Weapons.Group.CANNON),
      ARKAN(4, 120.0, 600, Bmp2Weapons.Group.MISSILE),
      AP_2A72(150, 3.6, 400, Bmp2Weapons.Group.SECOND),
      HE_2A72(350, 3.6, 600, Bmp2Weapons.Group.SECOND),
      KORNET(4, 100.0, 900, Bmp2Weapons.Group.MISSILE),
      AGS30(300, 3.0, 600, Bmp2Weapons.Group.SECOND),
      TOS_220(24, 10.0, 80, Bmp2Weapons.Group.ROCKET),
      AP_35(80, 6.0, 600, Bmp2Weapons.Group.CANNON),
      HE_35(120, 6.0, 600, Bmp2Weapons.Group.CANNON),
      OFL_120(20, 120.0, 600, Bmp2Weapons.Group.CANNON),
      OECC_120(10, 120.0, 600, Bmp2Weapons.Group.CANNON),
      OE_120(10, 120.0, 600, Bmp2Weapons.Group.CANNON),
      M2_COAX(1100, 2.4, 300, Bmp2Weapons.Group.COAX),
      ANF1(3000, 1.3, 300, Bmp2Weapons.Group.ROOF);

      public final int capacity;
      public final double fireDelay;
      public final int reloadTicks;
      public final Bmp2Weapons.Group group;

      private Ammo(int capacity, double fireDelay, int reloadTicks, Bmp2Weapons.Group group) {
         this.capacity = capacity;
         this.fireDelay = fireDelay;
         this.reloadTicks = reloadTicks;
         this.group = group;
      }

      public String translationKey() {
         return "weapon.ivf.bmp2_" + this.name().toLowerCase(Locale.ROOT);
      }

      public static Bmp2Weapons.Ammo byId(int id) {
         if (id >= 0 && id < values().length) {
            return values()[id];
         } else {
            throw new IllegalArgumentException("Tracked ammunition id");
         }
      }

      public boolean cannon() {
         return this.group == Bmp2Weapons.Group.CANNON;
      }

      public boolean single() {
         return this.group == Bmp2Weapons.Group.SMOKE || this.group == Bmp2Weapons.Group.MISSILE;
      }

      public boolean gunLaunched() {
         return this == KOBRA || this == KOMBAT || this == ARKAN;
      }
   }

   public static enum Group {
      CANNON,
      COAX,
      SMOKE,
      MISSILE,
      ROOF,
      LOADER,
      SECOND,
      ROCKET;
   }
}
