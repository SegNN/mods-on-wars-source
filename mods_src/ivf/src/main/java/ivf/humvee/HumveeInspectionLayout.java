package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class HumveeInspectionLayout {
   private static final Map<HumveeVariant, List<HumveeInspectionLayout.Module>> MODULES = new EnumMap<>(HumveeVariant.class);
   private static final Map<HumveeVariant, List<HumveeInspectionLayout.Rack>> RACKS = new EnumMap<>(HumveeVariant.class);
   private static final Vec3 BOX = new Vec3(0.08, 0.07, 0.13);
   private static final Vec3 CLIP = new Vec3(0.32, 0.06, 0.09);
   private static final Vec3 SHELL = new Vec3(0.07, 0.07, 0.3);
   private static final Vec3 SHELL_ACROSS = new Vec3(0.3, 0.07, 0.07);

   private HumveeInspectionLayout() {
   }

   public static synchronized List<HumveeInspectionLayout.Module> modules(HumveeVariant v) {
      return MODULES.computeIfAbsent(v, HumveeInspectionLayout::buildModules);
   }

   public static synchronized List<HumveeInspectionLayout.Rack> racks(HumveeVariant v) {
      return RACKS.computeIfAbsent(v, HumveeInspectionLayout::buildRacks);
   }

   private static List<HumveeInspectionLayout.Module> buildModules(HumveeVariant variant) {
      ArrayList<HumveeInspectionLayout.Module> result = new ArrayList<>();

      for (RigidPart p : HumveeSpec.definition("inspection", variant).fixedParts()) {
         String b = p.id();

         HumveeDamage.Part part = switch (b) {
            case "engine" -> HumveeDamage.Part.ENGINE;
            case "transmission" -> HumveeDamage.Part.TRANSMISSION;
            case "fuel-fluids" -> HumveeDamage.Part.FUEL;
            default -> null;
         };
         if (part != null && p.geometry() instanceof ShapeSpec.Box box) {
            result.add(new HumveeInspectionLayout.Module(part, p.position(), box.halfExtents()));
         }
      }

      HumveeInspectionLayout.Module ammo = ammunition(variant);
      if (ammo != null) {
         result.add(ammo);
      }

      return List.copyOf(result);
   }

   static HumveeInspectionLayout.Module ammunition(HumveeVariant variant) {
      if (!variant.armed()) {
         return null;
      } else {
         double[] b = new double[]{Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};

         for (HumveeInspectionLayout.Rack rack : racks(variant)) {
            if (rack.weapon() != HumveeWeaponSystem.Weapon.SMOKE) {
               Vec3 lo = rack.center().subtract(rack.half());
               Vec3 hi = rack.center().add(rack.half());
               b[0] = Math.min(b[0], lo.x());
               b[1] = Math.min(b[1], lo.y());
               b[2] = Math.min(b[2], lo.z());
               b[3] = Math.max(b[3], hi.x());
               b[4] = Math.max(b[4], hi.y());
               b[5] = Math.max(b[5], hi.z());
            }
         }

         return b[0] > b[3]
            ? null
            : new HumveeInspectionLayout.Module(
               HumveeDamage.Part.AMMO,
               new Vec3((b[0] + b[3]) / 2.0, (b[1] + b[4]) / 2.0, (b[2] + b[5]) / 2.0),
               new Vec3((b[3] - b[0]) / 2.0, (b[4] - b[1]) / 2.0, (b[5] - b[2]) / 2.0)
            );
      }
   }

   public static Vec3 anchor(HumveeVariant v, HumveeDamage.Part p) {
      if (p.wheel()) {
         return HumveeSpec.definition("inspection", v).wheels().stream().filter(w -> w.id().equals(p.id)).map(w -> w.hub()).findFirst().orElse(null);
      } else if (p.panel()) {
         return v.panels().stream().filter(d -> d.mesh().equals(p.id)).map(HumveeSpec.Panel::pivot).findFirst().orElse(null);
      } else if (p != HumveeDamage.Part.GUN && p != HumveeDamage.Part.TURRET) {
         return modules(v).stream().filter(m -> m.part() == p).map(HumveeInspectionLayout.Module::center).findFirst().orElse(null);
      } else {
         return v.armed() ? v.weaponMount().add(p == HumveeDamage.Part.GUN ? new Vec3(0.0, 0.45, 0.0) : Vec3.ZERO) : null;
      }
   }

   private static List<HumveeInspectionLayout.Rack> buildRacks(HumveeVariant v) {
      HumveeWeaponSystem system = HumveeWeaponSystem.forVariant(v);
      ArrayList<HumveeInspectionLayout.Rack> racks = new ArrayList<>();
      if (v.armed()) {
         HumveeWeaponSystem.Weapon weapon = system.installed();
         boolean tow = weapon == HumveeWeaponSystem.Weapon.TOW;
         int count = HumveeWeaponSystem.reserveBelts(weapon);
         int columns = tow ? 2 : 3;
         boolean bpu = weapon == HumveeWeaponSystem.Weapon.KPVT || weapon == HumveeWeaponSystem.Weapon.A72_AP;
         boolean mrap = v.family().equals("maxxpro");
         if (system.cabGuard()) {
            count = 0;
         }

         boolean sprut = weapon == HumveeWeaponSystem.Weapon.SPRUT_AP;
         if (sprut) {
            count = 0;
         }

         if (weapon == HumveeWeaponSystem.Weapon.GRAD) {
            racks.add(new HumveeInspectionLayout.Rack(weapon, Bm21Spec.PACKAGE_CENTER.add(new Vec3(0.0, 0.2, 0.4)), new Vec3(0.95, 0.36, 1.6), 40));
         }

         if (weapon == HumveeWeaponSystem.Weapon.TURNTABLE) {
            racks.add(
               new HumveeInspectionLayout.Rack(
                  weapon, HimarsSpec.LAUNCHER_CENTER.add(new Vec3(0.0, 0.1, 0.3)), new Vec3(0.6, 0.4, 1.9), RocketTruck.HIMARS.tubes
               )
            );
         }

         for (int i = 0; i < count; i++) {
            racks.add(
               new HumveeInspectionLayout.Rack(
                  weapon,
                  bpu
                     ? basket(v, 1, i)
                     : (
                        mrap
                           ? new Vec3(-0.38 + i % columns * 0.38, 1.38 + i / columns * 0.21, -2.25)
                           : (
                              tow
                                 ? new Vec3(-0.65 + i % 2 * 0.48, 0.85 + i / 2 * 0.21, -1.75)
                                 : new Vec3(-0.7 + i % columns * 0.38, 0.85 + i / columns * 0.21, -1.75)
                           )
                     ),
                  tow ? new Vec3(0.12, 0.1, 0.45) : (bpu ? BOX : new Vec3(0.18, 0.1, 0.22)),
                  system.spec(weapon).capacity()
               )
            );
         }

         if (bpu) {
            for (int i = 0; i < HumveeWeaponSystem.reserveBelts(HumveeWeaponSystem.Weapon.PKT); i++) {
               racks.add(
                  new HumveeInspectionLayout.Rack(HumveeWeaponSystem.Weapon.PKT, basket(v, -1, i), BOX, system.spec(HumveeWeaponSystem.Weapon.PKT).capacity())
               );
            }
         }

         if (weapon == HumveeWeaponSystem.Weapon.A72_AP) {
            for (int i = 0; i < HumveeWeaponSystem.reserveBelts(HumveeWeaponSystem.Weapon.A72_HE); i++) {
               racks.add(
                  new HumveeInspectionLayout.Rack(
                     HumveeWeaponSystem.Weapon.A72_HE, basket(v, 1, count + i), BOX, system.spec(HumveeWeaponSystem.Weapon.A72_HE).capacity()
                  )
               );
            }
         }

         if (system.cabGuard()) {
            int i = 0;

            for (HumveeWeaponSystem.Weapon clip : List.of(HumveeWeaponSystem.Weapon.S60_HE, HumveeWeaponSystem.Weapon.S60_AP)) {
               for (int k = 0; k < HumveeWeaponSystem.reserveBelts(clip); i++) {
                  racks.add(new HumveeInspectionLayout.Rack(clip, clipCrate(i), CLIP, system.spec(clip).capacity()));
                  k++;
               }
            }
         }

         if (sprut) {
            int i = 0;
            Map<HumveeWeaponSystem.Weapon, HumveeWeaponSystem.Magazine> stowed = system.save().magazines();

            for (HumveeWeaponSystem.Weapon round : List.of(
               HumveeWeaponSystem.Weapon.SPRUT_AP, HumveeWeaponSystem.Weapon.SPRUT_HEAT, HumveeWeaponSystem.Weapon.SPRUT_HE
            )) {
               for (int k = 0; k < stowed.get(round).reserve(); i++) {
                  racks.add(new HumveeInspectionLayout.Rack(round, new Vec3(0.45, 0.44 + i / 6 * 0.14, 2.23 + i % 6 * 0.15), SHELL_ACROSS, 1));
                  k++;
               }
            }
         }
      }

      if (v.armored()) {
         for (int i = 0; i < 3; i++) {
            racks.add(new HumveeInspectionLayout.Rack(HumveeWeaponSystem.Weapon.SMOKE, new Vec3(0.66, 0.85 + i * 0.14, -1.7), new Vec3(0.1, 0.05, 0.24), 4));
         }
      }

      return List.copyOf(racks);
   }

   private static Vec3 clipCrate(int i) {
      return new Vec3(-1.08 + i % 4 * 0.72, 1.2537500000000001 + i / 20 * 0.12, -1.05 + i / 4 % 5 * 0.2);
   }

   private static Vec3 basket(HumveeVariant v, int side, int i) {
      return v.weaponMount().add(new Vec3(side * 0.55, -0.95 + i / 3 * 0.16, -0.32 + i % 3 * 0.3));
   }

   public record Module(HumveeDamage.Part part, Vec3 center, Vec3 half) {
   }

   public record Rack(HumveeWeaponSystem.Weapon weapon, Vec3 center, Vec3 half, int capacity) {
   }
}
