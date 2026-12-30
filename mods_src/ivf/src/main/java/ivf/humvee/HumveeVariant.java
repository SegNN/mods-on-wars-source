package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.FuelSpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntPredicate;

public enum HumveeVariant {
   M1167("humvee", "M1167A1", "humvee", "none", false),
   M1167_M2("humvee_1", "M1167A1 · M2 Browning", "humvee", "m2", false),
   M1167_DSHK("humvee_2", "M1167A1 · DShK", "humvee", "dshk", false),
   M1167_MK19("humvee_3", "M1167A1 · Mk 19", "humvee", "mk19", false),
   M1167_CROWS("humvee_4", "M1167A1 · M2 CROWS", "humvee_4", "crows", false),
   M1036_TOW("humvee_5", "M1036 · BGM-71 TOW", "humvee", "tow", false),
   M1114("humvee4", "M1114", "humvee4", "none", true),
   M1114_M2("humvee4_1", "M1114 · M2 Browning", "humvee4", "m2", true),
   M1114_DSHK("humvee4_2", "M1114 · DShK", "humvee4", "dshk", true),
   M1114_MK19("humvee4_3", "M1114 · Mk 19", "humvee4", "mk19", true),
   M1114_CROWS("humvee4_4", "M1114 · M2 CROWS", "humvee4_4", "crows", true),
   M1046_TOW("humvee4_5", "M1046 · BGM-71 TOW", "humvee4", "tow", true),
   M939("m939", "M939 5-ton 6x6", "m939", "none", false),
   TOYOTA("toyota", "Toyota pickup", "toyota", "none", false),
   TIGR_M("gaz_tiger_m", "GAZ Tigr-M Arbalet-DM", "tigr_m", "kord", false),
   TIGR_M1("gaz_tiger_m1", "GAZ Tigr-M", "tigr_m1", "none", false),
   MAXXPRO("maxxpro", "Navistar MaxxPro", "maxxpro", "none", false),
   MAXXPRO_M2("maxxpro_m2", "Navistar MaxxPro · M2 Browning", "maxxpro", "m2", false),
   MAXXPRO_DSHK("maxxpro_dshk", "Navistar MaxxPro · DShK", "maxxpro", "dshk", false),
   MAXXPRO_MK19("maxxpro_mk19", "Navistar MaxxPro · Mk 19", "maxxpro", "mk19", false),
   PITBIKE("pitbike", "Pit bike", "pitbike", "none", false),
   SCOUT("scout", "International Scout", "scout", "none", false),
   MERC230("merc230", "Mercedes-Benz 230", "merc230", "none", false),
   FORDMUSTANG69("fordmustang69", "Ford Mustang 1969", "fordmustang69", "none", false),
   QUAD("quad", "Quad bike", "quad", "none", false),
   BRDM2("brdm2", "BRDM-2", "brdm2", "kpvt", false),
   URAL4320("ural4320", "Ural-4320", "ural4320", "none", false),
   BTR80UP("btr80up", "BTR-80UP", "btr80", "kpvt", false),
   URAL4320_S60("ural4320_s60", "Ural-4320 · S-60", "ural4320_s60", "s60", false),
   UAZ469("uaz469", "UAZ-469", "uaz469", "none", false),
   UAZ452("uaz452", "UAZ-452 Bukhanka", "uaz452", "none", false),
   VAZ2107("vaz2107", "VAZ-2107", "vaz2107", "none", false),
   PAZ3205("paz3205", "PAZ-3205", "paz3205", "none", false),
   GAZELLE("gazelle", "GAZelle", "gazelle", "none", false),
   LANDCRUISER("landcruiser", "Toyota Land Cruiser 80", "landcruiser", "none", false),
   SUBURBAN("suburban", "Chevrolet Suburban", "suburban", "none", false),
   BTR80A("btr80a", "BTR-80A", "btr80", "2a72", false),
   VARTA("varta2", "Varta", "varta", "none", false),
   VARTA_DSHK("varta2_dshk", "Varta · DShK", "varta", "dshk", false),
   VARTA_M2("varta2_m2", "Varta · M2 Browning", "varta", "m2", false),
   VARTA_MK19("varta2_mk19", "Varta · Mk 19", "varta", "mk19", false),
   SPRUTB("sprutb", "2A45M Sprut-B", "sprutb", "2a45m", false),
   KAMAZ4350("kamaz4350", "KamAZ-4350", "kamaz4350", "none", false),
   SCORPION_AGS("scorpion_ags", "Scorpion LTA-2B · AGS", "scorpion", "ags", false),
   SCORPION_KORD("scorpion_kord", "Scorpion LTA-2B · Kord", "scorpion", "kord", false),
   BM21("bm21", "BM-21 Grad", "bm21", "grad", false),
   HIMARS("himars", "M142 HIMARS", "himars", "turntable", false);

   private final String id;
   private final String displayName;
   private final String modelName;
   private final String defaultWeapon;
   private final boolean armored;
   private volatile List<Vec3> seatPoints;
   private static final Vec3 SITTING_OFFSET = new Vec3(0.0, -0.75, 0.0);
   private static final Vec3 HUMVEE_EYE_SHIFT = new Vec3(0.0, -0.02, 0.12);
   private static final double CENTRE_X = 0.3;

   private HumveeVariant(String id, String displayName, String modelName, String defaultWeapon, boolean armored) {
      this.id = id;
      this.displayName = displayName;
      this.modelName = modelName;
      this.defaultWeapon = defaultWeapon;
      this.armored = armored;
   }

   public String id() {
      return this.id;
   }

   CubeVehicle cube() {
      return switch (this) {
         case M939 -> M939Spec.VEHICLE;
         case TOYOTA -> ToyotaSpec.VEHICLE;
         case TIGR_M -> HumveeVariant.Qmp.TIGR_M;
         case TIGR_M1 -> HumveeVariant.Qmp.TIGR_M1;
         case MAXXPRO -> HumveeVariant.Qmp.MAXXPRO;
         case MAXXPRO_M2 -> HumveeVariant.Qmp.MAXXPRO_M2;
         case MAXXPRO_DSHK -> HumveeVariant.Qmp.MAXXPRO_DSHK;
         case MAXXPRO_MK19 -> HumveeVariant.Qmp.MAXXPRO_MK19;
         case PITBIKE -> PitBikeSpec.VEHICLE;
         case SCOUT -> ScoutSpec.VEHICLE;
         case MERC230 -> Merc230Spec.VEHICLE;
         case FORDMUSTANG69 -> MustangSpec.VEHICLE;
         case QUAD -> QuadSpec.VEHICLE;
         case BRDM2 -> Brdm2Spec.VEHICLE;
         case URAL4320 -> Ural4320Spec.VEHICLE;
         case BTR80UP -> Btr80Spec.VEHICLE;
         case URAL4320_S60 -> UralS60Spec.VEHICLE;
         case UAZ469 -> Uaz469Spec.VEHICLE;
         case UAZ452 -> Uaz452Spec.VEHICLE;
         case VAZ2107 -> Vaz2107Spec.VEHICLE;
         case PAZ3205 -> Paz3205Spec.VEHICLE;
         case GAZELLE -> GazelleSpec.VEHICLE;
         case LANDCRUISER -> LandCruiserSpec.VEHICLE;
         case SUBURBAN -> SuburbanSpec.VEHICLE;
         case BTR80A -> Btr80Spec.BTR80A;
         case VARTA -> HumveeVariant.Qmp.VARTA;
         case VARTA_DSHK -> HumveeVariant.Qmp.VARTA_DSHK;
         case VARTA_M2 -> HumveeVariant.Qmp.VARTA_M2;
         case VARTA_MK19 -> HumveeVariant.Qmp.VARTA_MK19;
         case SPRUTB -> SprutbSpec.VEHICLE;
         case KAMAZ4350 -> Kamaz4350Spec.VEHICLE;
         case SCORPION_AGS -> HumveeVariant.Qmp.SCORPION_AGS;
         case SCORPION_KORD -> HumveeVariant.Qmp.SCORPION_KORD;
         case BM21 -> Bm21Spec.VEHICLE;
         case HIMARS -> HimarsSpec.VEHICLE;
         default -> null;
      };
   }

   public boolean custom() {
      return this.cube() != null;
   }

   public boolean bike() {
      return this == PITBIKE;
   }

   public boolean light() {
      return this == PITBIKE || this == QUAD;
   }

   public VehicleProfile profile() {
      CubeVehicle c = this.cube();
      return c != null ? c.profile() : VehicleProfile.HUMVEE;
   }

   public FuelSpec fuel() {
      return VehicleFuel.of(this);
   }

   public String displayName() {
      CubeVehicle c = this.cube();
      return c != null ? c.displayName() : "Humvee " + this.displayName;
   }

   public String modelName() {
      return this.modelName;
   }

   public String model() {
      CubeVehicle c = this.cube();
      return c != null ? c.model() : "ivf:objmodels/humvee/" + this.modelName + ".obj";
   }

   public String texture(HumveeLivery livery) {
      Objects.requireNonNull(livery);
      return VehiclePaints.paint(this.family(), livery).map(VehiclePaints.Paint::texture).orElse(VehiclePaints.of(this.family()).get(0).texture());
   }

   public String family() {
      return switch (this) {
         case M939 -> "m939";
         case TOYOTA -> "toyota";
         case TIGR_M, TIGR_M1 -> "tigr";
         case MAXXPRO, MAXXPRO_M2, MAXXPRO_DSHK, MAXXPRO_MK19 -> "maxxpro";
         case PITBIKE -> "pitbike";
         case SCOUT -> "scout";
         case MERC230 -> "merc230";
         case FORDMUSTANG69 -> "fordmustang69";
         case QUAD -> "quad";
         case BRDM2 -> "brdm2";
         case URAL4320 -> "ural4320";
         case BTR80UP -> "btr80";
         case URAL4320_S60 -> "ural4320_s60";
         case UAZ469 -> "uaz469";
         case UAZ452 -> "uaz452";
         case VAZ2107 -> "vaz2107";
         case PAZ3205 -> "paz3205";
         case GAZELLE -> "gazelle";
         case LANDCRUISER -> "landcruiser";
         case SUBURBAN -> "suburban";
         case BTR80A -> "btr80";
         case VARTA, VARTA_DSHK, VARTA_M2, VARTA_MK19 -> "varta";
         case SPRUTB -> "sprutb";
         case KAMAZ4350 -> "kamaz4350";
         case SCORPION_AGS, SCORPION_KORD -> "scorpion";
         case BM21 -> "bm21";
         case HIMARS -> "himars";
         default -> "humvee";
      };
   }

   public String modelId() {
      return this.family()
         + ":"
         + switch (this) {
            case M1167, M1167_M2, M1167_DSHK, M1167_MK19, M1167_CROWS, M1036_TOW, M1114, M1114_M2, M1114_DSHK, M1114_MK19, M1114_CROWS, M1046_TOW -> this.name()
               .toLowerCase(Locale.ROOT);
            default -> this.id;
         };
   }

   public double rootGround() {
      String var1 = this.family();

      return switch (var1) {
         case "m939" -> M939Spec.ROOT_GROUND;
         case "toyota" -> 0.06;
         case "tigr" -> 0.03491249999999997;
         case "maxxpro" -> 0.437335;
         case "pitbike" -> PitBikeSpec.ROOT_GROUND;
         case "scout" -> ScoutSpec.ROOT_GROUND;
         case "merc230" -> Merc230Spec.ROOT_GROUND;
         case "fordmustang69" -> MustangSpec.ROOT_GROUND;
         case "quad" -> QuadSpec.ROOT_GROUND;
         case "brdm2" -> 0.8582500000000001;
         case "ural4320", "ural4320_s60" -> 0.617245;
         case "btr80" -> 1.692595;
         case "uaz469" -> Uaz469Spec.ROOT_GROUND;
         case "uaz452" -> Uaz452Spec.ROOT_GROUND;
         case "vaz2107" -> Vaz2107Spec.ROOT_GROUND;
         case "paz3205" -> Paz3205Spec.ROOT_GROUND;
         case "gazelle" -> GazelleSpec.ROOT_GROUND;
         case "landcruiser" -> LandCruiserSpec.ROOT_GROUND;
         case "suburban" -> SuburbanSpec.ROOT_GROUND;
         case "varta" -> 0.832505;
         case "sprutb" -> 0.6270000000000001;
         case "kamaz4350" -> 0.65;
         case "scorpion" -> 0.6000000000000001;
         case "bm21" -> 0.69537;
         case "himars" -> 0.5672400000000001;
         default -> 0.036283750000000003;
      };
   }

   public List<VehiclePaints.Paint> paints() {
      return VehiclePaints.of(this.family());
   }

   public List<VehicleKit> kits() {
      return VehicleKit.forFamily(this.family());
   }

   public String wheelModel() {
      CubeVehicle c = this.cube();
      return c == null ? "ivf:objmodels/humvee/humvee_wheel.obj" : c.wheelModel();
   }

   public double wheelScale() {
      CubeVehicle c = this.cube();
      return c == null ? 0.75 : c.wheelScale();
   }

   public String wheelMesh(String wheelId) {
      CubeVehicle c = this.cube();
      return c == null ? "tire" : c.wheelMesh(wheelId);
   }

   public String extraModel() {
      CubeVehicle c = this.cube();
      return c == null ? null : c.extraModel();
   }

   public String extraTexture() {
      CubeVehicle c = this.cube();
      return c == null ? null : c.extraTexture();
   }

   public boolean saddleSeat(int seat) {
      VehicleSeat s = this.seatSpec(seat);
      return s != null && s.saddle();
   }

   public String steeringMesh() {
      CubeVehicle c = this.cube();
      return c == null ? "rul" : c.steeringMesh();
   }

   public String weaponTexture(HumveeLivery livery) {
      CubeVehicle c = this.cube();
      return c != null && c.weaponTexture(livery) != null ? c.weaponTexture(livery) : this.texture(livery);
   }

   public Vec3 enginePoint() {
      CubeVehicle c = this.cube();
      return c != null ? c.enginePoint() : new Vec3(0.0, 0.9, 1.0);
   }

   public List<HumveeLivery> liveries() {
      return this.paints().stream().map(VehiclePaints.Paint::slot).toList();
   }

   public Vec3 bodyMin() {
      CubeVehicle c = this.cube();
      return c != null ? c.bodyMin() : new Vec3(-1.5, 0.0, -1.5);
   }

   public Vec3 bodyMax() {
      CubeVehicle c = this.cube();
      return c != null ? c.bodyMax() : new Vec3(1.5, 2.3, 1.5);
   }

   public String defaultWeapon() {
      return this.defaultWeapon;
   }

   public boolean armored() {
      return this.armored;
   }

   public boolean soft() {
      CubeVehicle c = this.cube();
      return c != null && !this.armored && c.thickness(true, new Vec3(0.0, 1.2, 0.0)) <= 3.0;
   }

   public boolean armed() {
      return !this.defaultWeapon.equals("none");
   }

   public boolean seatedGunner() {
      CubeVehicle c = this.cube();
      return c != null && c.seatedGunner();
   }

   public int gunnerSeat() {
      CubeVehicle c = this.cube();
      return c != null ? c.gunnerSeat() : (this.armed() ? 4 : -1);
   }

   public int secondGunnerSeat() {
      CubeVehicle c = this.cube();
      return c != null ? c.secondGunnerSeat() : -1;
   }

   public List<Vec3> seats() {
      CubeVehicle c = this.cube();
      if (c != null) {
         List<Vec3> known = this.seatPoints;
         if (known == null) {
            this.seatPoints = known = List.copyOf(c.seats());
         }

         return known;
      } else {
         return !this.armed() ? HumveeSpec.SEATS : HumveeVariant.Layouts.GUNNER_SEATS;
      }
   }

   public Vec3 weaponMount() {
      CubeVehicle c = this.cube();
      if (c != null && this.armed()) {
         return c.weaponMount();
      } else {
         String var2 = this.defaultWeapon;

         return switch (var2) {
            case "crows" -> new Vec3(0.0, 2.20186, 0.90306);
            case "tow" -> new Vec3(-0.42438, 2.38033, 0.40368);
            default -> new Vec3(0.01705, 2.1882, -0.17731);
         };
      }
   }

   public String seatPanel(int seat) {
      CubeVehicle c = this.cube();
      if (c != null) {
         return c.seatPanel(seat);
      } else {
         return seat < 4 ? new String[]{"hatch1", "hatch2", "hatch3", "hatch4"}[seat] : "luk_gun";
      }
   }

   public int dismountSide(int seat) {
      CubeVehicle c = this.cube();
      return c != null ? c.dismountSide(seat) : (seat != 1 && seat != 2 ? 1 : -1);
   }

   public double dismountZ(int seat) {
      CubeVehicle c = this.cube();
      return c != null ? c.dismountZ(seat) : (seat < 2 ? 0.25 : -0.75);
   }

   public VehicleSeat seatSpec(int seat) {
      CubeVehicle c = this.cube();
      return c == null ? null : c.seatSpecs().get(seat);
   }

   public boolean standingSeat(int seat) {
      VehicleSeat s = this.seatSpec(seat);
      return s != null && s.standing();
   }

   public Vec3 riderOffset(int seat) {
      VehicleSeat s = this.seatSpec(seat);
      if (s != null) {
         return s.standing() ? Vec3.ZERO : SITTING_OFFSET.add(this.seatShift(seat));
      } else {
         return seat == this.gunnerSeat() ? Vec3.ZERO : SITTING_OFFSET;
      }
   }

   public Vec3 seatShift(int seat) {
      SeatFit fit = SeatFit.of(this, seat);
      return fit == null ? Vec3.ZERO : fit.shift(this.seatFacing(seat));
   }

   public Vec3 eyeOffset(int seat, double eyeHeight) {
      double facing = this.seatFacing(seat);
      boolean across = !Double.isNaN(facing) && Math.abs(Math.sin(Math.toRadians(facing))) > 0.5;
      VehicleSeat s = this.seatSpec(seat);
      double feet = s != null ? (s.standing() ? 0.0 : -0.75) : (seat == this.gunnerSeat() ? 0.0 : -0.75);
      return new Vec3(0.0, eyeHeight + feet, 0.0).add(across ? this.seatShift(seat) : Vec3.ZERO);
   }

   public Vec3 eyeShift(int seat) {
      if (this == M939) {
         return seat >= 0 && seat < M939Spec.CAB_SEAT_COUNT ? M939Spec.CAB_EYE_SHIFT : Vec3.ZERO;
      } else {
         CubeVehicle c = this.cube();
         if (c == null) {
            return seat == 0 ? HUMVEE_EYE_SHIFT : Vec3.ZERO;
         } else {
            return seat >= 0 && seat < c.seatSpecs().size() ? c.eyeShift(seat) : Vec3.ZERO;
         }
      }
   }

   public boolean enclosedSeat(int seat) {
      CubeVehicle c = this.cube();
      return c != null && seat >= 0 && seat < c.seatSpecs().size() && c.enclosedSeat(seat);
   }

   public boolean seatOnGun(int seat) {
      CubeVehicle c = this.cube();
      return c != null && seat >= 0 && seat < c.seatSpecs().size() && c.seatOnGun(seat);
   }

   public Vec3 seatAt(int seat, double gunYaw) {
      Vec3 anchor = this.seats().get(seat);
      if (!this.seatOnGun(seat)) {
         return anchor;
      } else {
         Vec3 mount = this.weaponMount();
         return mount.add(Quat.axisAngle(Vec3.Y, Math.toRadians(gunYaw)).rotate(anchor.subtract(mount)));
      }
   }

   public String armamentModel() {
      CubeVehicle c = this.cube();
      if (c != null && c.weaponModel() != null) {
         return c.weaponModel();
      } else {
         boolean own = c == null;
         String var3 = this.defaultWeapon;

         return switch (var3) {
            case "m2" -> own ? "humvee_m2" : "m2_mrap";
            case "dshk" -> own ? "humvee_dshk" : "dshk_mrap";
            case "mk19" -> own ? "humvee_mk19" : "mk19_mrap";
            case "crows" -> "humvee_crows";
            case "tow" -> "humvee_tow";
            default -> throw new IllegalArgumentException("No armament");
         };
      }
   }

   public boolean armamentPitched(String mesh) {
      CubeVehicle c = this.cube();
      if (c != null && c.weaponModel() != null) {
         return c.weaponPitched(mesh);
      } else {
         String var3 = this.defaultWeapon;

         return switch (var3) {
            case "m2" -> mesh.equals("m2") || mesh.equals("m2_mag");
            case "dshk" -> mesh.startsWith("dshk");
            case "mk19" -> mesh.equals("mk19") || mesh.equals("mk19mag");
            case "crows" -> mesh.equals("m2turr");
            case "tow" -> mesh.equals("tubus") || mesh.equals("#ammo");
            default -> false;
         };
      }
   }

   public Vec3 seatWeightPoint(int seat) {
      VehicleSeat s = this.seatSpec(seat);
      return s != null && s.standing() ? s.anchor() : this.seats().get(seat).add(new Vec3(0.0, 0.25, 0.0));
   }

   public double seatFacing(int seat) {
      VehicleSeat s = this.seatSpec(seat);
      return s == null ? Double.NaN : s.facingDegrees();
   }

   public boolean weaponsAllowed(int seat) {
      CubeVehicle c = this.cube();
      return c != null && c.weaponsAllowed(seat);
   }

   public double[] cargoBed() {
      CubeVehicle c = this.cube();
      return c == null ? null : c.cargoBed();
   }

   public boolean cargoBlocksSeat(int seat) {
      CubeVehicle c = this.cube();
      return c != null && c.cargoBlocksSeat(seat);
   }

   public List<Integer> boardingSeats(Vec3 local) {
      CubeVehicle c = this.cube();
      return c == null ? List.of() : c.boardingSeats(local);
   }

   public int innerSeat() {
      CubeVehicle c = this.cube();
      return c != null ? c.innerSeat() : this.gunnerSeat();
   }

   public int hullBoardingSeat(Vec3 local, IntPredicate free) {
      List<Integer> candidates = this.boardingSeats(local);
      if (candidates.isEmpty()) {
         return -1;
      } else {
         int best = -1;
         double distance = Double.MAX_VALUE;

         for (int i : candidates) {
            if (free.test(i)) {
               double d = this.seats().get(i).subtract(local).length();
               if (d < distance) {
                  distance = d;
                  best = i;
               }
            }
         }

         int inner = this.innerSeat();
         if (best < 0 && inner >= 0 && !candidates.contains(inner) && free.test(inner)) {
            best = inner;
         }

         return best;
      }
   }

   public int freeSeatFor(int clicked, Collection<Integer> taken) {
      if (!taken.contains(clicked)) {
         return clicked;
      } else if (this == PITBIKE) {
         return taken.contains(1 - clicked) ? -1 : 1 - clicked;
      } else {
         int inner = this.innerSeat();
         String door = this.seatPanel(clicked);
         if (door != null && (clicked != this.gunnerSeat() || this.seatedGunner()) && clicked != inner) {
            CubeVehicle c = this.cube();
            boolean aisle = c != null && c.aisle();
            double z = this.seats().get(clicked).z();
            double distance = Double.MAX_VALUE;
            int best = -1;

            for (int j = 0; j < this.seats().size(); j++) {
               if (j != clicked
                  && j != this.gunnerSeat()
                  && j != inner
                  && !taken.contains(j)
                  && !this.standingSeat(j)
                  && door.equals(this.seatPanel(j))
                  && (aisle || this.sameSide(clicked, j))) {
                  double d = Math.abs(this.seats().get(j).z() - z);
                  if (d < distance) {
                     distance = d;
                     best = j;
                  }
               }
            }

            if (best < 0 && inner >= 0 && !taken.contains(inner)) {
               best = inner;
            }

            return best;
         } else {
            return -1;
         }
      }
   }

   private boolean sameSide(int a, int b) {
      double xa = this.seats().get(a).x();
      double xb = this.seats().get(b).x();
      return Math.abs(xa) < 0.3 || Math.abs(xb) < 0.3 || Math.signum(xa) == Math.signum(xb);
   }

   public String seatKey(int seat) {
      return this.custom() ? "seat.ivf." + this.id + "." + seat : "seat.ivf." + seat;
   }

   public double seatHalfWidth() {
      CubeVehicle c = this.cube();
      return c != null ? c.seatHalfWidth() : 0.28;
   }

   public List<HumveeSpec.Panel> panels() {
      CubeVehicle c = this.cube();
      if (c != null) {
         return c.panels();
      } else {
         return !this.armored ? HumveeSpec.PANELS : HumveeVariant.Layouts.ARMORED_PANELS;
      }
   }

   public double curbMass() {
      CubeVehicle c = this.cube();
      return c != null ? c.curbMass() : (this.armored ? 4445.0 : 5103.0) + this.equipmentMass();
   }

   public double equipmentMass() {
      String var1 = this.defaultWeapon;

      return switch (var1) {
         case "m2", "mk19" -> 45.0;
         case "dshk" -> 55.0;
         case "crows" -> 180.0;
         case "tow" -> 95.0;
         default -> 0.0;
      };
   }

   public Vec3 targetCg() {
      CubeVehicle c = this.cube();
      if (c != null) {
         return c.targetCg();
      } else {
         Vec3 base = HumveeSpec.TARGET_CG.add(this.armored ? new Vec3(0.0, 0.08, -0.1) : Vec3.ZERO);
         double equipment = this.equipmentMass();
         return base.multiply(this.curbMass() - equipment).add(this.weaponMount().multiply(equipment)).multiply(1.0 / this.curbMass());
      }
   }

   public static List<HumveeVariant> humvees() {
      return Arrays.stream(values()).filter(v -> !v.custom()).toList();
   }

   public static Optional<HumveeVariant> parse(String id) {
      return Arrays.stream(values()).filter(v -> v.id.equalsIgnoreCase(id) || v.name().equalsIgnoreCase(id)).findFirst();
   }

   private static final class Layouts {
      private static final List<Vec3> GUNNER_SEATS = gunnerSeats();
      private static final List<HumveeSpec.Panel> ARMORED_PANELS = armoredPanels();

      private static List<Vec3> gunnerSeats() {
         ArrayList<Vec3> seats = new ArrayList<>(HumveeSpec.SEATS);
         seats.add(new Vec3(-0.03098, 0.99532, -0.01347));
         return List.copyOf(seats);
      }

      private static List<HumveeSpec.Panel> armoredPanels() {
         ArrayList<HumveeSpec.Panel> panels = new ArrayList<>(HumveeSpec.PANELS);
         panels.add(new HumveeSpec.Panel("wheel_hatch", new Vec3(-0.90482, 0.95858, -2.6528), Vec3.Y, Math.toRadians(94.0), 60.0));
         return List.copyOf(panels);
      }
   }

   private static final class Qmp {
      static final CubeVehicle TIGR_M = TigrSpec.vehicle(TigrSpec.Model.M);
      static final CubeVehicle TIGR_M1 = TigrSpec.vehicle(TigrSpec.Model.M1);
      static final CubeVehicle MAXXPRO = MaxxProSpec.vehicle("Navistar MaxxPro", "none", 0.0);
      static final CubeVehicle MAXXPRO_M2 = MaxxProSpec.vehicle("Navistar MaxxPro · M2 Browning", "m2", 45.0);
      static final CubeVehicle MAXXPRO_DSHK = MaxxProSpec.vehicle("Navistar MaxxPro · DShK", "dshk", 55.0);
      static final CubeVehicle MAXXPRO_MK19 = MaxxProSpec.vehicle("Navistar MaxxPro · Mk 19", "mk19", 45.0);
      static final CubeVehicle VARTA = VartaSpec.vehicle("Varta", "none", 0.0);
      static final CubeVehicle VARTA_DSHK = VartaSpec.vehicle("Varta · DShK", "dshk", 55.0);
      static final CubeVehicle VARTA_M2 = VartaSpec.vehicle("Varta · M2 Browning", "m2", 45.0);
      static final CubeVehicle VARTA_MK19 = VartaSpec.vehicle("Varta · Mk 19", "mk19", 45.0);
      static final CubeVehicle SCORPION_AGS = ScorpionSpec.vehicle("Scorpion LTA-2B · AGS", "ags", 150.0);
      static final CubeVehicle SCORPION_KORD = ScorpionSpec.vehicle("Scorpion LTA-2B · Kord", "kord", 230.0);
   }
}
