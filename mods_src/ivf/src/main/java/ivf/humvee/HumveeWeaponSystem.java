package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Map.Entry;

public final class HumveeWeaponSystem {
   private static final HumveeWeaponSystem.Spec NONE = new HumveeWeaponSystem.Spec(
      0, 0, 0.0, 0.0, 0.0F, 0.0F, -180.0F, 180.0F, -90.0F, 90.0F, 0.0F, 0.0F, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO
   );
   private static final HumveeWeaponSystem.Spec M2 = new HumveeWeaponSystem.Spec(
      100,
      80,
      2.4,
      460.0,
      30.0F,
      0.0F,
      -180.0F,
      180.0F,
      -7.0F,
      45.0F,
      3.0F,
      2.0F,
      new Vec3(-0.00222, 0.52813, 2.55452),
      new Vec3(-0.00222, 0.41104, 0.99139),
      new Vec3(-0.00222, 0.75749, 0.81995)
   );
   private static final HumveeWeaponSystem.Spec CROWS = new HumveeWeaponSystem.Spec(
      250,
      80,
      2.4,
      460.0,
      30.0F,
      0.0F,
      -180.0F,
      180.0F,
      -15.0F,
      75.0F,
      4.0F,
      2.0F,
      new Vec3(0.0, 0.84179, 1.44886),
      new Vec3(0.0, 0.71478, 0.00114),
      new Vec3(0.06827, 0.6321, 0.68267)
   );
   private static final HumveeWeaponSystem.Spec DSHK = new HumveeWeaponSystem.Spec(
      250,
      80,
      3.8,
      460.0,
      30.0F,
      0.0F,
      -180.0F,
      180.0F,
      -7.0F,
      45.0F,
      3.0F,
      2.0F,
      new Vec3(0.00201, 0.54849, 2.94527),
      new Vec3(0.00201, 0.43322, 0.95424),
      new Vec3(0.00201, 0.79255, 0.55581)
   );
   private static final HumveeWeaponSystem.Spec ARBALET = new HumveeWeaponSystem.Spec(
      250,
      80,
      2.0,
      460.0,
      30.0F,
      0.0F,
      -180.0F,
      180.0F,
      -10.0F,
      45.0F,
      3.0F,
      2.0F,
      new Vec3(-9.8E-4, 0.85825, 1.12578),
      new Vec3(-9.8E-4, 0.77683, -0.39262),
      new Vec3(0.5135, 0.99167, 0.17581)
   );
   private static final HumveeWeaponSystem.Spec MK19 = new HumveeWeaponSystem.Spec(
      48,
      40,
      3.6,
      300.0,
      40.0F,
      2.0F,
      -180.0F,
      180.0F,
      -7.0F,
      45.0F,
      3.0F,
      2.0F,
      new Vec3(0.00201, 0.64179, 1.62731),
      new Vec3(0.01748, 0.44573, 0.95424),
      new Vec3(0.00201, 0.8979, 0.55581)
   );
   private static final HumveeWeaponSystem.Spec AGS_SCORPION = new HumveeWeaponSystem.Spec(
      29,
      70,
      3.0,
      185.0,
      40.0F,
      1.5F,
      -180.0F,
      180.0F,
      -7.0F,
      45.0F,
      3.0F,
      2.0F,
      new Vec3(0.0, 0.44375, 1.21875),
      new Vec3(0.0, 0.425, 0.38125),
      new Vec3(0.0, 0.72, -0.2)
   );
   private static final HumveeWeaponSystem.Spec KORD_SCORPION = new HumveeWeaponSystem.Spec(
      250,
      80,
      2.0,
      460.0,
      30.0F,
      0.0F,
      -180.0F,
      180.0F,
      -10.0F,
      45.0F,
      3.0F,
      2.0F,
      new Vec3(0.0, 0.625, 1.56875),
      new Vec3(0.0, 0.6125, 0.09375),
      new Vec3(0.36, 0.7, 0.47)
   );
   private static final HumveeWeaponSystem.Spec TOW = new HumveeWeaponSystem.Spec(
      1,
      200,
      35.0,
      54.16666666666667,
      152.0F,
      4.0F,
      -180.0F,
      180.0F,
      -10.0F,
      20.0F,
      2.0F,
      2.0F,
      new Vec3(0.0, 0.34704, 1.57815),
      new Vec3(0.0, 0.34704, 0.03049),
      new Vec3(0.41304, 0.45909, 0.5356)
   );
   private static final HumveeWeaponSystem.Spec SMOKE = new HumveeWeaponSystem.Spec(
      4, 60, 40.0, 15.0, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO
   );
   private static final Vec3 BPU_PIVOT = new Vec3(-0.01693, 0.27618, 0.6073);
   private static final Vec3 BPU_SIGHT = new Vec3(0.3, 0.4, 0.95);
   private static final Vec3 KPVT_MUZZLE = new Vec3(-0.01693, 0.27618, 1.9035);
   private static final Vec3 PKT_MUZZLE = new Vec3(-0.21605, 0.27618, 0.95);
   private static final HumveeWeaponSystem.Spec KPVT_BRDM = new HumveeWeaponSystem.Spec(
      50, 100, 2.0, 520.0, 45.0F, 0.0F, -180.0F, 180.0F, -5.0F, 30.0F, 2.5F, 2.0F, KPVT_MUZZLE, BPU_PIVOT, BPU_SIGHT
   );
   private static final HumveeWeaponSystem.Spec KPVT_BTR = new HumveeWeaponSystem.Spec(
      50, 100, 2.0, 520.0, 45.0F, 0.0F, -180.0F, 180.0F, -4.0F, 60.0F, 2.5F, 2.0F, KPVT_MUZZLE, BPU_PIVOT, BPU_SIGHT
   );
   private static final HumveeWeaponSystem.Spec PKT_BRDM = new HumveeWeaponSystem.Spec(
      250, 80, 1.6, 415.0, 8.0F, 0.0F, -180.0F, 180.0F, -5.0F, 30.0F, 2.5F, 2.0F, PKT_MUZZLE, BPU_PIVOT, BPU_SIGHT
   );
   private static final HumveeWeaponSystem.Spec PKT_BTR = new HumveeWeaponSystem.Spec(
      250, 80, 1.6, 415.0, 8.0F, 0.0F, -180.0F, 180.0F, -4.0F, 60.0F, 2.5F, 2.0F, PKT_MUZZLE, BPU_PIVOT, BPU_SIGHT
   );
   private static final Vec3 S60_PIVOT = new Vec3(0.01145, 0.68411, -0.06502);
   private static final Vec3 S60_SIGHT = new Vec3(-0.6599, 1.18044, 0.89299);
   private static final Vec3 S60_MUZZLE = new Vec3(0.00612, 0.74322, 5.07404);
   private static final HumveeWeaponSystem.Spec S60_HE_SPEC = new HumveeWeaponSystem.Spec(
      4, 30, 10.0, 1000.0, 16.0F, 3.0F, -180.0F, 180.0F, -2.0F, 87.0F, 1.0F, 0.75F, S60_MUZZLE, S60_PIVOT, S60_SIGHT
   );
   private static final HumveeWeaponSystem.Spec S60_AP_SPEC = new HumveeWeaponSystem.Spec(
      4, 30, 10.0, 1000.0, 18.0F, 0.0F, -180.0F, 180.0F, -2.0F, 87.0F, 1.0F, 0.75F, S60_MUZZLE, S60_PIVOT, S60_SIGHT
   );
   private static final Vec3 BPPU_PIVOT = new Vec3(0.02999, 1.01164, -0.51861);
   private static final Vec3 BPPU_SIGHT = new Vec3(0.23548, 0.71839, 0.79);
   private static final Vec3 A72_MUZZLE = new Vec3(-0.02677, 0.93396, 2.63387);
   private static final Vec3 BPPU_PKT_MUZZLE = new Vec3(-0.70623, 1.05752, 1.1);
   private static final HumveeWeaponSystem.Spec A72_AP_SPEC = new HumveeWeaponSystem.Spec(
      50, 200, 3.6, 970.0, 90.0F, 0.0F, -180.0F, 180.0F, -5.0F, 70.0F, 3.0F, 2.5F, A72_MUZZLE, BPPU_PIVOT, BPPU_SIGHT
   );
   private static final HumveeWeaponSystem.Spec A72_HE_SPEC = new HumveeWeaponSystem.Spec(
      100, 200, 3.6, 960.0, 90.0F, 2.0F, -180.0F, 180.0F, -5.0F, 70.0F, 3.0F, 2.5F, A72_MUZZLE, BPPU_PIVOT, BPPU_SIGHT
   );
   private static final HumveeWeaponSystem.Spec PKT_BPPU = new HumveeWeaponSystem.Spec(
      250, 80, 1.6, 415.0, 8.0F, 0.0F, -180.0F, 180.0F, -5.0F, 70.0F, 3.0F, 2.5F, BPPU_PKT_MUZZLE, BPPU_PIVOT, BPPU_SIGHT
   );
   private static final Vec3 SPRUT_PIVOT = new Vec3(0.00542, 0.67715, -0.72591);
   private static final Vec3 SPRUT_SIGHT = new Vec3(0.3, 0.96875, 0.644888);
   private static final Vec3 SPRUT_MUZZLE = new Vec3(0.05098, 0.55616, 5.72104);
   private static final HumveeWeaponSystem.Spec SPRUT_AP_SPEC = new HumveeWeaponSystem.Spec(
      1, 160, 20.0, 1785.0, 200.0F, 0.0F, -180.0F, 180.0F, -6.0F, 25.0F, 0.2F, 0.2F, SPRUT_MUZZLE, SPRUT_PIVOT, SPRUT_SIGHT
   );
   private static final HumveeWeaponSystem.Spec SPRUT_HEAT_SPEC = new HumveeWeaponSystem.Spec(
      1, 160, 20.0, 905.0, 125.0F, 2.5F, -180.0F, 180.0F, -6.0F, 25.0F, 0.2F, 0.2F, SPRUT_MUZZLE, SPRUT_PIVOT, SPRUT_SIGHT
   );
   private static final HumveeWeaponSystem.Spec SPRUT_HE_SPEC = new HumveeWeaponSystem.Spec(
      1, 160, 20.0, 850.0, 240.0F, 5.0F, -180.0F, 180.0F, -6.0F, 25.0F, 0.2F, 0.2F, SPRUT_MUZZLE, SPRUT_PIVOT, SPRUT_SIGHT
   );
   private static final HumveeWeaponSystem.Spec GRAD_SPEC = new HumveeWeaponSystem.Spec(
      40,
      40,
      10.0,
      RocketFlight.GRAD.launchSpeed,
      180.0F,
      5.5F,
      -70.0F,
      102.0F,
      0.0F,
      55.0F,
      0.45F,
      0.35F,
      GradPackage.MUZZLE,
      GradPackage.PIVOT,
      GradPackage.SIGHT
   );
   private static final HumveeWeaponSystem.Spec TURNTABLE_SPEC = new HumveeWeaponSystem.Spec(
      RocketTruck.HIMARS.tubes,
      200,
      40.0,
      RocketFlight.GRAD.launchSpeed,
      360.0F,
      9.0F,
      -180.0F,
      180.0F,
      0.0F,
      60.0F,
      0.6F,
      0.3F,
      RocketTruck.HIMARS.middle,
      HimarsSpec.LIFT_PIVOT,
      RocketTruck.HIMARS.sight
   );
   public static final double CAB_SECTOR = 32.0;
   public static final double CAB_MIN_ELEVATION = 25.0;
   private final HumveeWeaponSystem.Weapon installed;
   private final boolean crows;
   private final boolean highElevation;
   private final boolean s60;
   private final boolean bppu;
   private final HumveeWeaponSystem.Spec own;
   private final EnumMap<HumveeWeaponSystem.Weapon, HumveeWeaponSystem.Slot> slots = new EnumMap<>(HumveeWeaponSystem.Weapon.class);
   private HumveeWeaponSystem.Weapon selected;
   private float yaw;
   private float elevation;
   private float targetElevation;
   private double continuousYaw;
   private double targetYaw;
   private long lastSequence = -1L;
   private long lastInputTick = Long.MIN_VALUE;
   private long lastTick = Long.MIN_VALUE;
   private long shots;
   private boolean trigger;
   private boolean reloadRequested;
   private boolean singleConsumed;
   public static final int RESERVE_LOAD_BELTS = 4;
   public static final int AGS_DRUMS = 10;
   private long laidTick = Long.MIN_VALUE;
   private Vec3 target;
   private int ring;
   private boolean standing = true;
   private static final float JAM_COOLING = 0.0054166666F;

   public static boolean overCab(double yaw) {
      return Math.abs(HumveeTurretAim.wrap(yaw)) < 32.0;
   }

   public static double guardedElevation(double yaw, double targetYaw, double targetElevation) {
      boolean over = overCab(yaw) || overCab(targetYaw);
      double span = targetYaw - yaw;
      int steps = (int)Math.ceil(Math.abs(span) / 4.0);

      for (int i = 1; i < steps && !over; i++) {
         over = overCab(yaw + span * i / steps);
      }

      return over ? Math.max(targetElevation, 25.0) : targetElevation;
   }

   public static double guardedYawStep(double yaw, double step, double elevation) {
      if (elevation >= 24.999 || step == 0.0) {
         return step;
      } else if (overCab(yaw)) {
         return 0.0;
      } else {
         return overCab(yaw + step) ? 0.0 : step;
      }
   }

   static int reserveBelts(HumveeWeaponSystem.Weapon weapon) {
      return switch (weapon) {
         case M2 -> 9;
         case TOW -> 6;
         case KPVT -> 9;
         case PKT -> 7;
         case S60_HE -> 15;
         case S60_AP -> 5;
         case A72_AP, A72_HE -> 1;
         case SPRUT_AP, SPRUT_HE -> 6;
         case SPRUT_HEAT -> 4;
         case GRAD, TURNTABLE -> 0;
         default -> 3;
      };
   }

   public static HumveeWeaponSystem forVariant(HumveeVariant variant) {
      if (variant.defaultWeapon().equals("kpvt")) {
         return new HumveeWeaponSystem(HumveeWeaponSystem.Weapon.KPVT, false, false, variant.family().equals("btr80"));
      } else if (variant.defaultWeapon().equals("s60")) {
         return new HumveeWeaponSystem(HumveeWeaponSystem.Weapon.S60_HE, false, false, false);
      } else if (variant.defaultWeapon().equals("2a72")) {
         return new HumveeWeaponSystem(HumveeWeaponSystem.Weapon.A72_AP, false, false, false);
      } else if (variant.defaultWeapon().equals("2a45m")) {
         return new HumveeWeaponSystem(HumveeWeaponSystem.Weapon.SPRUT_AP, false, false, false);
      } else if (variant.defaultWeapon().equals("kord")) {
         return new HumveeWeaponSystem(HumveeWeaponSystem.Weapon.DSHK, false, true, false, variant.family().equals("scorpion") ? KORD_SCORPION : null);
      } else if (variant.defaultWeapon().equals("grad")) {
         return new HumveeWeaponSystem(HumveeWeaponSystem.Weapon.GRAD, false, false, false);
      } else if (variant.defaultWeapon().equals("turntable")) {
         return new HumveeWeaponSystem(HumveeWeaponSystem.Weapon.TURNTABLE, false, false, false);
      } else if (variant.defaultWeapon().equals("ags")) {
         return new HumveeWeaponSystem(HumveeWeaponSystem.Weapon.MK19, false, false, false, AGS_SCORPION);
      } else {
         String var1 = variant.defaultWeapon();
         return new HumveeWeaponSystem(switch (var1) {
            case "m2", "crows" -> HumveeWeaponSystem.Weapon.M2;
            case "dshk" -> HumveeWeaponSystem.Weapon.DSHK;
            case "mk19" -> HumveeWeaponSystem.Weapon.MK19;
            case "tow" -> HumveeWeaponSystem.Weapon.TOW;
            default -> HumveeWeaponSystem.Weapon.NONE;
         }, variant.armored(), variant.defaultWeapon().equals("crows"));
      }
   }

   public HumveeWeaponSystem(HumveeWeaponSystem.Weapon installed, boolean smoke, boolean crows) {
      this(installed, smoke, crows, false);
   }

   public HumveeWeaponSystem(HumveeWeaponSystem.Weapon installed, boolean smoke, boolean crows, boolean highElevation) {
      this(installed, smoke, crows, highElevation, null);
   }

   private HumveeWeaponSystem(HumveeWeaponSystem.Weapon installed, boolean smoke, boolean crows, boolean highElevation, HumveeWeaponSystem.Spec own) {
      this.own = own;
      if (installed != HumveeWeaponSystem.Weapon.SMOKE
         && installed != HumveeWeaponSystem.Weapon.PKT
         && installed != HumveeWeaponSystem.Weapon.S60_AP
         && installed != HumveeWeaponSystem.Weapon.A72_HE
         && installed != HumveeWeaponSystem.Weapon.SPRUT_HEAT
         && installed != HumveeWeaponSystem.Weapon.SPRUT_HE
         && installed != HumveeWeaponSystem.Weapon.TOS
         && (!crows || installed == HumveeWeaponSystem.Weapon.M2 || installed == HumveeWeaponSystem.Weapon.DSHK)
         && (!highElevation || installed == HumveeWeaponSystem.Weapon.KPVT)) {
         this.installed = Objects.requireNonNull(installed);
         this.crows = crows;
         this.highElevation = highElevation;
         this.s60 = installed == HumveeWeaponSystem.Weapon.S60_HE;
         this.bppu = installed == HumveeWeaponSystem.Weapon.A72_AP;
         if (installed != HumveeWeaponSystem.Weapon.NONE) {
            this.slots.put(installed, new HumveeWeaponSystem.Slot(installed, this.spec(installed)));
         }

         if (installed == HumveeWeaponSystem.Weapon.KPVT) {
            this.slots.put(HumveeWeaponSystem.Weapon.PKT, new HumveeWeaponSystem.Slot(HumveeWeaponSystem.Weapon.PKT, this.spec(HumveeWeaponSystem.Weapon.PKT)));
         }

         if (this.bppu) {
            this.slots
               .put(
                  HumveeWeaponSystem.Weapon.A72_HE, new HumveeWeaponSystem.Slot(HumveeWeaponSystem.Weapon.A72_HE, this.spec(HumveeWeaponSystem.Weapon.A72_HE))
               );
            this.slots.put(HumveeWeaponSystem.Weapon.PKT, new HumveeWeaponSystem.Slot(HumveeWeaponSystem.Weapon.PKT, this.spec(HumveeWeaponSystem.Weapon.PKT)));
         }

         if (this.s60) {
            this.slots
               .put(
                  HumveeWeaponSystem.Weapon.S60_AP, new HumveeWeaponSystem.Slot(HumveeWeaponSystem.Weapon.S60_AP, this.spec(HumveeWeaponSystem.Weapon.S60_AP))
               );
            this.elevation = this.targetElevation = 25.0F;
         }

         if (installed == HumveeWeaponSystem.Weapon.SPRUT_AP) {
            for (HumveeWeaponSystem.Weapon round : List.of(HumveeWeaponSystem.Weapon.SPRUT_HEAT, HumveeWeaponSystem.Weapon.SPRUT_HE)) {
               HumveeWeaponSystem.Slot slot = new HumveeWeaponSystem.Slot(round, this.spec(round));
               slot.reserve = slot.reserve + slot.ammo;
               slot.ammo = 0;
               this.slots.put(round, slot);
            }
         }

         if (smoke) {
            this.slots.put(HumveeWeaponSystem.Weapon.SMOKE, new HumveeWeaponSystem.Slot(HumveeWeaponSystem.Weapon.SMOKE, SMOKE));
         }

         this.selected = installed != HumveeWeaponSystem.Weapon.NONE ? installed : (smoke ? HumveeWeaponSystem.Weapon.SMOKE : HumveeWeaponSystem.Weapon.NONE);
      } else {
         throw new IllegalArgumentException("Installed armament");
      }
   }

   public HumveeWeaponSystem.Weapon installed() {
      return this.installed;
   }

   public boolean ags30() {
      return this.own == AGS_SCORPION;
   }

   public boolean cabGuard() {
      return this.s60;
   }

   public int stowedMagazines(HumveeWeaponSystem.Weapon weapon) {
      return reserveBelts(weapon);
   }

   public int reserveLimit(HumveeWeaponSystem.Weapon weapon) {
      return RocketTruck.of(weapon) != null
         ? RocketTruck.of(weapon).tubes
         : (
            this.ags30() && weapon == this.installed
               ? 2 * this.itemRounds(weapon)
               : Math.min(10000, this.spec(weapon).capacity() * Math.max(4, reserveBelts(weapon)))
         );
   }

   public int itemRounds(HumveeWeaponSystem.Weapon weapon) {
      return RocketTruck.of(weapon) != null ? 1 : this.spec(weapon).capacity() * (this.ags30() && weapon == this.installed ? 10 : 1);
   }

   public List<HumveeWeaponSystem.Weapon> available() {
      return List.copyOf(this.slots.keySet());
   }

   public HumveeWeaponSystem.Spec spec(HumveeWeaponSystem.Weapon weapon) {
      if (this.own != null && weapon == this.installed) {
         return this.own;
      } else {
         return switch (weapon) {
            case M2 -> this.crows ? CROWS : M2;
            case TOW -> TOW;
            case KPVT -> this.highElevation ? KPVT_BTR : KPVT_BRDM;
            case PKT -> this.bppu ? PKT_BPPU : (this.highElevation ? PKT_BTR : PKT_BRDM);
            case S60_HE -> S60_HE_SPEC;
            case S60_AP -> S60_AP_SPEC;
            case A72_AP -> A72_AP_SPEC;
            case A72_HE -> A72_HE_SPEC;
            case SPRUT_AP -> SPRUT_AP_SPEC;
            case SPRUT_HE -> SPRUT_HE_SPEC;
            case SPRUT_HEAT -> SPRUT_HEAT_SPEC;
            case GRAD -> GRAD_SPEC;
            case TURNTABLE -> TURNTABLE_SPEC;
            case DSHK -> this.crows ? ARBALET : DSHK;
            case MK19 -> MK19;
            case SMOKE -> SMOKE;
            case NONE -> NONE;
            case TOS -> NONE;
         };
      }
   }

   public boolean control(long sequence, long gameTick, HumveeWeaponSystem.Weapon choice, float aimYaw, float aimElevation, boolean firing, boolean reload) {
      return Float.isFinite(aimYaw) && !(Math.abs(aimYaw) > 180.0F)
         ? this.controlContinuous(
            sequence,
            gameTick,
            choice,
            HumveeTurretAim.fullYaw(this.spec(this.installed)) ? this.targetYaw + HumveeTurretAim.wrap(aimYaw - HumveeTurretAim.wrap(this.targetYaw)) : aimYaw,
            aimElevation,
            firing,
            reload
         )
         : false;
   }

   public boolean controlContinuous(
      long sequence, long gameTick, HumveeWeaponSystem.Weapon choice, double aimYaw, float aimElevation, boolean firing, boolean reload
   ) {
      if (!Double.isFinite(aimYaw) || !Float.isFinite(aimElevation) || Math.abs(aimYaw) > 1.0E9 || Math.abs(aimElevation) > 90.0F) {
         return false;
      } else if (!this.input(sequence, gameTick, choice, firing, reload)) {
         return false;
      } else {
         HumveeWeaponSystem.Spec gun = this.spec(this.installed);
         this.targetYaw = HumveeTurretAim.fullYaw(gun) ? aimYaw : Math.max((double)gun.minYaw(), Math.min((double)gun.maxYaw(), aimYaw));
         this.targetElevation = clamp(aimElevation, gun.minElevation(), gun.maxElevation());
         return true;
      }
   }

   public boolean input(long sequence, long gameTick, HumveeWeaponSystem.Weapon choice, boolean firing, boolean reload) {
      if (sequence >= 0L && sequence > this.lastSequence && this.slots.containsKey(choice)) {
         this.lastSequence = sequence;
         this.lastInputTick = gameTick;
         if (this.selected != choice) {
            if (this.selected.sprut() && choice.sprut()) {
               rechamber(this.slots.get(this.selected), this.slots.get(choice), this.spec(choice));
            }

            this.selected = choice;
            this.trigger = false;
            this.reloadRequested = false;
            this.singleConsumed = false;
         }

         if (!firing) {
            this.singleConsumed = false;
         }

         this.trigger = firing && !this.singleConsumed;
         this.reloadRequested |= reload;
         return true;
      } else {
         return false;
      }
   }

   public void aim(double yaw, double elevation) {
      if (Double.isFinite(yaw) && Double.isFinite(elevation)) {
         HumveeWeaponSystem.Spec gun = this.spec(this.installed);
         this.targetYaw = HumveeTurretAim.fullYaw(gun)
            ? this.continuousYaw + HumveeTurretAim.wrap(yaw - HumveeTurretAim.wrap(this.continuousYaw))
            : Math.max((double)gun.minYaw(), Math.min((double)gun.maxYaw(), yaw));
         this.targetElevation = clamp((float)elevation, gun.minElevation(), gun.maxElevation());
      }
   }

   public Vec3 layingPoint(HumveeWeaponSystem.Weapon weapon) {
      HumveeWeaponSystem.Weapon chosen = weapon != HumveeWeaponSystem.Weapon.SMOKE
            && weapon != HumveeWeaponSystem.Weapon.NONE
            && this.slots.containsKey(weapon)
         ? weapon
         : this.installed;
      return chosen == HumveeWeaponSystem.Weapon.TOW ? this.spec(this.installed).camera() : this.spec(chosen).muzzle();
   }

   public void lay(double laidYaw, double laidElevation, long gameTick) {
      if (Double.isFinite(laidYaw) && Double.isFinite(laidElevation)) {
         HumveeWeaponSystem.Spec gun = this.spec(this.installed);
         boolean full = HumveeTurretAim.fullYaw(gun);
         this.continuousYaw = full ? laidYaw : Math.max((double)gun.minYaw(), Math.min((double)gun.maxYaw(), laidYaw));
         this.yaw = (float)(full ? HumveeTurretAim.wrap(this.continuousYaw) : this.continuousYaw);
         this.elevation = clamp((float)laidElevation, gun.minElevation(), gun.maxElevation());
         this.targetYaw = this.continuousYaw;
         this.targetElevation = this.elevation;
         this.laidTick = gameTick;
      }
   }

   public boolean laidByGunner(long gameTick) {
      return this.laidTick != Long.MIN_VALUE && gameTick - this.laidTick <= 4L;
   }

   public void settle(double laidYaw, double laidElevation) {
      this.lay(laidYaw, laidElevation, this.laidTick);
   }

   public long lastInputTick() {
      return this.lastInputTick;
   }

   public Vec3 target() {
      return this.target;
   }

   public void target(Vec3 point) {
      this.target = point;
   }

   public void resetInput() {
      this.trigger = false;
      this.reloadRequested = false;
      this.singleConsumed = false;
      this.lastSequence = -1L;
      this.lastInputTick = Long.MIN_VALUE;
      this.targetYaw = this.continuousYaw;
      this.targetElevation = this.elevation;
      this.target = null;
      this.laidTick = Long.MIN_VALUE;
   }

   public double continuousYaw() {
      return this.continuousYaw;
   }

   public int ring() {
      return this.ring;
   }

   public void ring(int value) {
      this.ring = Math.max(0, Math.min(RocketFlight.GRAD.rings() - 1, value));
   }

   public void standing(boolean value) {
      this.standing = value;
   }

   public boolean triggered() {
      return this.trigger;
   }

   public boolean overCabTooLow() {
      RocketTruck truck = RocketTruck.of(this.installed);
      return truck != null && this.elevation < truck.leastElevation(this.yaw) - 0.3;
   }

   public boolean reloadRequested() {
      return this.reloadRequested;
   }

   public int replenish(HumveeWeaponSystem.Weapon weapon, int amount) {
      HumveeWeaponSystem.Slot slot = this.slots.get(weapon);
      if (slot != null && amount > 0) {
         int accepted = Math.min(amount, 10000 - slot.reserve);
         slot.reserve += accepted;
         return accepted;
      } else {
         return 0;
      }
   }

   public Optional<HumveeWeaponSystem.Shot> tick(long gameTick, boolean occupied) {
      if (gameTick <= this.lastTick) {
         return Optional.empty();
      } else {
         this.lastTick = gameTick;

         for (Entry<HumveeWeaponSystem.Weapon, HumveeWeaponSystem.Slot> entry : this.slots.entrySet()) {
            HumveeWeaponSystem.Slot slot = entry.getValue();
            slot.cooldown = Math.max(-0.999, slot.cooldown - 1.0);
            slot.heat = Math.max(0.0F, slot.heat - (slot.overheated ? 0.0054166666F : 0.0015F));
            if (slot.overheated && slot.heat <= 0.35F) {
               slot.overheated = false;
            }

            boolean grad = RocketTruck.of(entry.getKey()) != null;
            if (slot.reload > 0 && (!grad || this.standing) && --slot.reload == 0) {
               int amount = grad ? Math.min(1, slot.reserve) : Math.min(this.spec(entry.getKey()).capacity() - slot.ammo, slot.reserve);
               slot.ammo += amount;
               slot.reserve -= amount;
               if (grad) {
                  startReload(slot, this.spec(entry.getKey()));
               }
            }
         }

         HumveeWeaponSystem.Spec gun = this.spec(this.installed);
         double yawStep = Math.max((double)(-gun.yawSpeed()), Math.min((double)gun.yawSpeed(), this.targetYaw - this.continuousYaw));
         float layElevation = this.targetElevation;
         if (this.s60) {
            layElevation = (float)guardedElevation(this.continuousYaw, this.targetYaw, this.targetElevation);
            yawStep = guardedYawStep(this.continuousYaw, yawStep, this.elevation);
         }

         this.continuousYaw += yawStep;
         this.yaw = (float)(HumveeTurretAim.fullYaw(gun) ? HumveeTurretAim.wrap(this.continuousYaw) : this.continuousYaw);
         this.elevation = approach(this.elevation, layElevation, gun.pitchSpeed(), false);
         if (occupied && this.lastInputTick != Long.MIN_VALUE && gameTick - this.lastInputTick <= 8L) {
            HumveeWeaponSystem.Slot slotx = this.slots.get(this.selected);
            if (slotx == null) {
               return Optional.empty();
            } else {
               HumveeWeaponSystem.Spec spec = this.spec(this.selected);
               if (this.reloadRequested) {
                  startReload(slotx, spec);
                  this.reloadRequested = false;
               }

               if (RocketTruck.of(this.selected) != null && this.trigger) {
                  if (!this.standing || this.overCabTooLow()) {
                     return Optional.empty();
                  }

                  if (slotx.ammo > 0) {
                     slotx.reload = 0;
                  }
               }

               if (!this.trigger || slotx.reload > 0 || slotx.cooldown > 0.0 || slotx.overheated) {
                  return Optional.empty();
               } else if (this.s60 && overCab(this.yaw) && this.elevation < 24.5) {
                  return Optional.empty();
               } else if (slotx.ammo == 0) {
                  startReload(slotx, spec);
                  return Optional.empty();
               } else {
                  slotx.ammo--;
                  slotx.cooldown = slotx.cooldown + spec.fireDelay();
                  if (this.selected == HumveeWeaponSystem.Weapon.M2
                     || this.selected == HumveeWeaponSystem.Weapon.DSHK
                     || this.selected == HumveeWeaponSystem.Weapon.KPVT
                     || this.selected == HumveeWeaponSystem.Weapon.PKT) {
                     slotx.heat = Math.min(1.0F, slotx.heat + 0.016F);
                     if (slotx.heat >= 1.0F) {
                        slotx.overheated = true;
                     }
                  }

                  if (this.selected == HumveeWeaponSystem.Weapon.TOW || this.selected == HumveeWeaponSystem.Weapon.SMOKE) {
                     this.trigger = false;
                     this.singleConsumed = true;
                  }

                  if (this.selected.sprut()) {
                     this.trigger = false;
                     this.singleConsumed = true;
                     startReload(slotx, spec);
                  }

                  return Optional.of(new HumveeWeaponSystem.Shot(this.selected, spec, this.yaw, this.elevation, ++this.shots));
               }
            }
         } else {
            this.trigger = false;
            this.reloadRequested = false;
            return Optional.empty();
         }
      }
   }

   private static void rechamber(HumveeWeaponSystem.Slot from, HumveeWeaponSystem.Slot to, HumveeWeaponSystem.Spec spec) {
      if (from.reload > 0) {
         from.reload = 0;
      }

      from.reserve = from.reserve + from.ammo;
      from.ammo = 0;
      startReload(to, spec);
   }

   private static void startReload(HumveeWeaponSystem.Slot slot, HumveeWeaponSystem.Spec spec) {
      if (slot.reload == 0 && slot.ammo < spec.capacity() && slot.reserve > 0) {
         slot.reload = spec.reloadTicks();
      }
   }

   public HumveeWeaponSystem.Snapshot snapshot() {
      HumveeWeaponSystem.Slot slot = this.slots.get(this.selected);
      HumveeWeaponSystem.Slot mounted = this.slots.get(this.installed);
      return new HumveeWeaponSystem.Snapshot(
         this.selected,
         slot == null ? 0 : slot.ammo,
         slot == null ? 0 : slot.reserve,
         slot == null ? 0 : slot.reload,
         slot == null ? 0 : Math.max(0, (int)Math.ceil(slot.cooldown)),
         this.yaw,
         this.elevation,
         slot == null ? 0.0F : slot.heat,
         slot != null && slot.overheated,
         this.shots,
         mounted == null ? 0 : mounted.ammo,
         mounted == null ? 0 : mounted.reload
      );
   }

   public HumveeWeaponSystem.Saved save() {
      EnumMap<HumveeWeaponSystem.Weapon, HumveeWeaponSystem.Magazine> magazines = new EnumMap<>(HumveeWeaponSystem.Weapon.class);
      this.slots
         .forEach(
            (weapon, slot) -> magazines.put(
               weapon, new HumveeWeaponSystem.Magazine(slot.ammo, slot.reserve, slot.reload, slot.cooldown, slot.heat, slot.overheated)
            )
         );
      return new HumveeWeaponSystem.Saved(this.selected, magazines, this.yaw, this.elevation, this.shots);
   }

   public void restore(HumveeWeaponSystem.Saved saved) {
      if (this.slots.containsKey(saved.selected())) {
         this.selected = saved.selected();
      }

      this.slots.forEach((weapon, slot) -> {
         HumveeWeaponSystem.Magazine state = saved.magazines().get(weapon);
         if (state != null) {
            slot.ammo = Math.max(0, Math.min(this.spec(weapon).capacity(), state.ammo()));
            slot.reserve = Math.max(0, Math.min(10000, state.reserve()));
            slot.reload = Math.max(0, Math.min(this.spec(weapon).reloadTicks(), state.reloadTicks()));
            slot.cooldown = Double.isFinite(state.cooldown()) ? Math.max(0.0, Math.min(200.0, state.cooldown())) : 0.0;
            slot.heat = Float.isFinite(state.heat()) ? clamp(state.heat(), 0.0F, 1.0F) : 0.0F;
            slot.overheated = state.overheated() && slot.heat > 0.35F;
         }
      });
      HumveeWeaponSystem.Spec gun = this.spec(this.installed);
      this.yaw = Float.isFinite(saved.yaw()) ? clamp(saved.yaw(), gun.minYaw(), gun.maxYaw()) : 0.0F;
      this.continuousYaw = this.yaw;
      this.elevation = this.targetElevation = Float.isFinite(saved.elevation()) ? clamp(saved.elevation(), gun.minElevation(), gun.maxElevation()) : 0.0F;
      if (this.s60 && overCab(this.yaw)) {
         this.elevation = this.targetElevation = Math.max(this.elevation, 25.0F);
      }

      this.shots = Math.max(0L, saved.shots());
      this.resetInput();
   }

   public static Quat aimRotation(float yaw, float elevation) {
      return Quat.axisAngle(Vec3.Y, Math.toRadians(yaw)).multiply(Quat.axisAngle(Vec3.X, -Math.toRadians(elevation)));
   }

   public static Vec3 direction(float yaw, float elevation) {
      return aimRotation(yaw, elevation).rotate(Vec3.Z);
   }

   public static Vec3 muzzle(Vec3 mount, HumveeWeaponSystem.Spec spec, float yaw, float elevation) {
      return mountedPoint(mount, spec.pivot(), spec.muzzle(), yaw, elevation);
   }

   public Vec3 sightPosition(Vec3 mount, float yaw, float elevation) {
      return RocketTruck.of(this.installed) != null
         ? mount.add(RocketTruck.of(this.installed).sight)
         : cameraPosition(mount, this.spec(this.installed), yaw, elevation);
   }

   public static Vec3 cameraPosition(Vec3 mount, HumveeWeaponSystem.Spec spec, float yaw, float elevation) {
      return mountedPoint(mount, spec.pivot(), spec.camera(), yaw, elevation);
   }

   public static Vec3 sightPoint(Vec3 mount, HumveeWeaponSystem.Spec spec, Vec3 point, float yaw, float elevation) {
      return mountedPoint(mount, spec.pivot(), point, yaw, elevation);
   }

   private static Vec3 mountedPoint(Vec3 mount, Vec3 pivot, Vec3 point, float yaw, float elevation) {
      Quat yawRotation = Quat.axisAngle(Vec3.Y, Math.toRadians(yaw));
      Quat pitchRotation = Quat.axisAngle(Vec3.X, -Math.toRadians(elevation));
      return mount.add(yawRotation.rotate(pivot.add(pitchRotation.rotate(point.subtract(pivot)))));
   }

   private static float approach(float current, float target, float speed, boolean wrap) {
      float delta = target - current;
      if (wrap) {
         delta = wrap(delta);
      }

      float result = current + clamp(delta, -speed, speed);
      return wrap ? wrap(result) : result;
   }

   private static float wrap(float value) {
      return (value % 360.0F + 540.0F) % 360.0F - 180.0F;
   }

   private static float clamp(float value, float low, float high) {
      return Math.max(low, Math.min(high, value));
   }

   public record Magazine(int ammo, int reserve, int reloadTicks, double cooldown, float heat, boolean overheated) {
   }

   public record Saved(
      HumveeWeaponSystem.Weapon selected, Map<HumveeWeaponSystem.Weapon, HumveeWeaponSystem.Magazine> magazines, float yaw, float elevation, long shots
   ) {
      public Saved(
         HumveeWeaponSystem.Weapon selected, Map<HumveeWeaponSystem.Weapon, HumveeWeaponSystem.Magazine> magazines, float yaw, float elevation, long shots
      ) {
         Objects.requireNonNull(selected);
         magazines = Map.copyOf(magazines);
         this.selected = selected;
         this.magazines = magazines;
         this.yaw = yaw;
         this.elevation = elevation;
         this.shots = shots;
      }
   }

   public record Shot(HumveeWeaponSystem.Weapon weapon, HumveeWeaponSystem.Spec spec, float yaw, float elevation, long number) {
   }

   private static final class Slot {
      private int ammo;
      private int reserve;
      private int reload;
      private double cooldown;
      private float heat;
      private boolean overheated;

      Slot(HumveeWeaponSystem.Weapon weapon, HumveeWeaponSystem.Spec spec) {
         this.ammo = spec.capacity();
         this.reserve = spec.capacity() * (spec == HumveeWeaponSystem.AGS_SCORPION ? 10 : HumveeWeaponSystem.reserveBelts(weapon));
      }
   }

   public record Snapshot(
      HumveeWeaponSystem.Weapon selected,
      int ammo,
      int reserve,
      int reloadTicks,
      int cooldownTicks,
      float yaw,
      float elevation,
      float heat,
      boolean overheated,
      long shots,
      int installedAmmo,
      int installedReloadTicks
   ) {
      public Snapshot(
         HumveeWeaponSystem.Weapon selected,
         int ammo,
         int reserve,
         int reloadTicks,
         int cooldownTicks,
         float yaw,
         float elevation,
         float heat,
         boolean overheated,
         long shots
      ) {
         this(selected, ammo, reserve, reloadTicks, cooldownTicks, yaw, elevation, heat, overheated, shots, ammo, reloadTicks);
      }

      public Snapshot(
         HumveeWeaponSystem.Weapon selected,
         int ammo,
         int reserve,
         int reloadTicks,
         int cooldownTicks,
         float yaw,
         float elevation,
         float heat,
         boolean overheated,
         long shots,
         int installedAmmo,
         int installedReloadTicks
      ) {
         Objects.requireNonNull(selected);
         if (ammo >= 0
            && ammo <= 250
            && reserve >= 0
            && reserve <= 10000
            && reloadTicks >= 0
            && reloadTicks <= 200
            && cooldownTicks >= 0
            && cooldownTicks <= 200
            && Float.isFinite(yaw)
            && !(Math.abs(yaw) > 180.0F)
            && Float.isFinite(elevation)
            && !(Math.abs(elevation) > 90.0F)
            && Float.isFinite(heat)
            && !(heat < 0.0F)
            && !(heat > 1.0F)
            && shots >= 0L
            && installedAmmo >= 0
            && installedAmmo <= 250
            && installedReloadTicks >= 0
            && installedReloadTicks <= 200) {
            this.selected = selected;
            this.ammo = ammo;
            this.reserve = reserve;
            this.reloadTicks = reloadTicks;
            this.cooldownTicks = cooldownTicks;
            this.yaw = yaw;
            this.elevation = elevation;
            this.heat = heat;
            this.overheated = overheated;
            this.shots = shots;
            this.installedAmmo = installedAmmo;
            this.installedReloadTicks = installedReloadTicks;
         } else {
            throw new IllegalArgumentException("Weapon snapshot");
         }
      }
   }

   public record Spec(
      int capacity,
      int reloadTicks,
      double fireDelay,
      double velocity,
      float damage,
      float explosion,
      float minYaw,
      float maxYaw,
      float minElevation,
      float maxElevation,
      float yawSpeed,
      float pitchSpeed,
      Vec3 muzzle,
      Vec3 pivot,
      Vec3 camera
   ) {
   }

   public static enum Weapon {
      NONE,
      M2,
      DSHK,
      MK19,
      TOW,
      SMOKE,
      KPVT,
      PKT,
      S60_HE,
      S60_AP,
      A72_AP,
      A72_HE,
      SPRUT_AP,
      SPRUT_HEAT,
      SPRUT_HE,
      TOS,
      GRAD,
      TURNTABLE;

      public boolean sprut() {
         return this == SPRUT_AP || this == SPRUT_HEAT || this == SPRUT_HE;
      }

      public boolean cannon57() {
         return this == S60_HE || this == S60_AP;
      }

      public static HumveeWeaponSystem.Weapon byId(int id) {
         if (id >= 0 && id < values().length) {
            return values()[id];
         } else {
            throw new IllegalArgumentException("Weapon id");
         }
      }

      public String translationKey() {
         return "weapon.ivf." + this.name().toLowerCase(Locale.ROOT);
      }
   }
}
