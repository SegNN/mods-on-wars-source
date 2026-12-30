package ivf.forge.vehicle;

import ivf.forge.ForgeGeometry;
import ivf.humvee.HumveePicker;
import ivf.humvee.KitCoverage;
import ivf.humvee.VehicleKit;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public final class KitGuard {
   public static final double MAX_CATCH = 0.85;
   public static final double LEAST = 0.1;
   public static final String WEAR = "IvfKitWear";
   private static final double BACK = 0.8;
   private static final double PAST = 0.15;
   private static final double ON_IT = 0.12;
   private static final Map<Entity, LinkedHashMap<Integer, KitGuard.Taken>> TAKEN = new WeakHashMap<>();

   private KitGuard() {
   }

   public static int kind(DamageSource source) {
      Entity direct = source == null ? null : source.getDirectEntity();
      if (direct != null && VehicleExplosions.droneBlast(source)) {
         return DroneBlastWave.wave(source) == DroneBlastWave.FPV ? 1 : (direct.getClass().getSimpleName().equals("Rpg26RocketEntity") ? 2 : 0);
      } else {
         return 0;
      }
   }

   public static double through(VehicleKit.Protection protection, VehicleKit.Screen screen) {
      return screen.fpv() > 0.0 ? (1.0 + protection.blastFactor()) / 2.0 : protection.blastFactor();
   }

   public static double drone(Entity vehicle, DamageSource source) {
      int kind = kind(source);
      if (kind != 0 && vehicle != null && !vehicle.level().isClientSide) {
         Entity direct = source.getDirectEntity();
         long now = vehicle.level().getGameTime();
         LinkedHashMap<Integer, KitGuard.Taken> known = TAKEN.computeIfAbsent(vehicle, v -> new LinkedHashMap<>());
         KitGuard.Taken before = known.get(direct.getId());
         if (before != null && Math.abs(now - before.time()) <= 40L) {
            return before.factor();
         } else {
            known.values().removeIf(t -> Math.abs(now - t.time()) > 40L);
            List<KitGuard.Cover> covers = covers(vehicle, direct);
            double factor = 1.0;
            if (!covers.isEmpty()) {
               KitGuard.Cover best = null;
               double miss = 1.0;
               double plates = 1.0;
               double standoff = 1.0;

               for (KitGuard.Cover c : covers) {
                  double chance = c.chance(kind);
                  miss *= 1.0 - chance;
                  if (chance > 0.0) {
                     standoff = Math.min(standoff, c.through());
                     if (best == null || chance > best.chance(kind)) {
                        best = c;
                     }
                  } else {
                     plates *= c.through();
                  }
               }

               boolean caught = best != null && VehicleCages.roll(direct, vehicle) < Math.min(0.85, 1.0 - miss);
               factor = Math.max(0.1, (caught ? best.screen().left() : standoff) * plates);
               if (VehicleExplosions.applied != null) {
                  VehicleExplosions.applied
                     .accept(
                        "covers "
                           + covers.stream().map(cx -> cx.kit() != null ? cx.kit().id() : "cage" + cx.panel()).toList()
                           + (caught ? " caught" : "")
                           + " x"
                           + String.format(Locale.ROOT, "%.2f", factor)
                     );
               }

               if (caught) {
                  tell(vehicle, Component.translatable("message.ivf.kit_caught", new Object[]{name(vehicle, best)}));
               }

               known.put(direct.getId(), new KitGuard.Taken(now, factor));
               wear(vehicle, covers);
            } else {
               known.put(direct.getId(), new KitGuard.Taken(now, 1.0));
            }

            return factor;
         }
      } else {
         return 1.0;
      }
   }

   static Vec3 flight(Entity direct) {
      Vec3 motion = ForgeGeometry.physics(direct.getDeltaMovement());
      if (motion.lengthSquared() > 1.0E-6) {
         return motion.normalized();
      } else {
         if (direct.tickCount > 0) {
            Vec3 moved = ForgeGeometry.physics(direct.position()).subtract(new Vec3(direct.xo, direct.yo, direct.zo));
            double l = moved.length();
            if (l > 0.001 && l < 12.0) {
               return moved.multiply(1.0 / l);
            }
         }

         return null;
      }
   }

   static List<KitGuard.Cover> covers(Entity vehicle, Entity direct) {
      BodyState[] poses = VehicleCages.poses(vehicle);
      if (poses != null && poses[0] != null && vehicle instanceof Kitted kitted) {
         VehicleCages.Layers cages = vehicle instanceof VehicleCages.Carrier c && !c.cages().isEmpty() ? c.cages().layers(KitEffects.ring(vehicle)) : null;
         if (kitted.kitMask() == 0 && cages == null) {
            return List.of();
         } else {
            Vec3 at = ForgeGeometry.physics(direct.position());
            Vec3 middle = poses[0].centerOfMass().subtract(at);
            AABB box = vehicle.getBoundingBox();
            double reach = Math.sqrt(box.getXsize() * box.getXsize() + box.getYsize() * box.getYsize() + box.getZsize() * box.getZsize());
            Vec3 from = at;
            Vec3 to = poses[0].centerOfMass();
            Vec3 toMiddle = middle.lengthSquared() > 1.0E-6 ? middle.normalized() : null;

            for (Vec3 way : new Vec3[]{flight(direct), toMiddle}) {
               if (way != null) {
                  Vec3 skin = skin(vehicle, at.subtract(way.multiply(0.8)), at.add(way.multiply(reach)));
                  if (skin != null) {
                     from = at.subtract(way.multiply(0.8));
                     to = skin.add(way.multiply(0.15));
                     break;
                  }
               }
            }

            ArrayList<KitGuard.Cover> list = new ArrayList<>();
            String key = kitted.kitKey();
            KitCoverage.Models models = KitEffects.models(vehicle);

            for (VehicleKit kit : VehicleKit.fromMask(kitted.kitMask())) {
               VehicleKit.Fit fit = kit.fit(key).orElse(null);
               VehicleKit.Screen screen = kit.screen(fit);
               if (screen != null) {
                  for (KitCoverage.Box b : KitCoverage.boxes(key, kit, models)) {
                     if (meets(b, poses, from, to, at)) {
                        list.add(new KitGuard.Cover(kit, -1, screen, through(fit.protection(), screen)));
                        break;
                     }
                  }
               }
            }

            if (cages != null) {
               for (int i = 0; i < cages.boxes().size(); i++) {
                  if (meets(cages.boxes().get(i), poses, from, to, at)) {
                     VehicleCages.Kind type = cages.of().get(i).type();
                     list.add(new KitGuard.Cover(null, i, type.screen(), through(type.protection, type.screen())));
                  }
               }
            }

            return list;
         }
      } else {
         return List.of();
      }
   }

   private static boolean meets(KitCoverage.Box box, BodyState[] poses, Vec3 from, Vec3 to, Vec3 at) {
      BodyState frame = box.turret() && poses[1] != null ? poses[1] : poses[0];
      Quat back = frame.rotation().conjugate();
      return box.crosses(back.rotate(from.subtract(frame.position())), back.rotate(to.subtract(frame.position())))
         || box.grow(0.12).contains(back.rotate(at.subtract(frame.position())));
   }

   private static Vec3 skin(Entity vehicle, Vec3 from, Vec3 to) {
      if (vehicle instanceof HumveeEntity h) {
         for (HumveePicker.BallisticHit hit : VehicleWorld.get(h.level()).ballistic(h, from, to)) {
            if (!hit.kit() && !hit.internal() && !hit.startedInside()) {
               return hit.point();
            }
         }
      } else if (vehicle instanceof Bmp2Entity b) {
         for (TrackedBallistics.Hit hitx : b.assembly().ballistics().cast(from, to)) {
            if (hitx.module() != TrackedBallistics.Module.AMMO && !hitx.startedInside() && !hitx.layer().contains("/kit/")) {
               return hitx.point();
            }
         }
      }

      return null;
   }

   private static void wear(Entity vehicle, List<KitGuard.Cover> covers) {
      CompoundTag data = vehicle.getPersistentData();
      CompoundTag worn = data.getCompound("IvfKitWear");
      ArrayList<KitGuard.Cover> off = new ArrayList<>();

      for (KitGuard.Cover c : covers) {
         String id = id(vehicle, c);
         int n = worn.getInt(id) + 1;
         if (n >= c.screen().holds()) {
            worn.remove(id);
            off.add(c);
         } else {
            worn.putInt(id, n);
         }
      }

      if (worn.isEmpty()) {
         data.remove("IvfKitWear");
      } else {
         data.put("IvfKitWear", worn);
      }

      tear(vehicle, off);
   }

   static void strip(Entity vehicle) {
      if (!vehicle.isRemoved() && !vehicle.level().isClientSide && vehicle instanceof Kitted kitted) {
         ArrayList off = new ArrayList();

         for (VehicleKit kit : kitted.kits()) {
            VehicleKit.Screen screen = kit.screen(kit.fit(kitted.kitKey()).orElse(null));
            if (screen != null && screen.fpv() > 0.0) {
               off.add(new KitGuard.Cover(kit, -1, screen, 1.0));
            }
         }

         if (vehicle instanceof VehicleCages.Carrier c) {
            for (int i = 0; i < c.cages().panels().size(); i++) {
               off.add(new KitGuard.Cover(null, i, c.cages().panels().get(i).type().screen(), 1.0));
            }
         }

         tear(vehicle, off);
      }
   }

   private static void tear(Entity vehicle, List<KitGuard.Cover> off) {
      if (!off.isEmpty()) {
         LinkedHashMap<String, Component> names = new LinkedHashMap<>();

         for (KitGuard.Cover c : off) {
            names.putIfAbsent(c.kit() != null ? c.kit().id() : "cage", name(vehicle, c));
         }

         ArrayList<VehicleKit> kits = new ArrayList<>(((Kitted)vehicle).kits());
         if (kits.removeIf(k -> off.stream().anyMatch(c -> c.kit() == k))) {
            ((Kitted)vehicle).setKits(kits);
         }

         if (vehicle instanceof VehicleCages.Carrier carrier && off.stream().anyMatch(c -> c.kit() == null)) {
            ArrayList<VehicleCages.Panel> left = new ArrayList<>();
            List<VehicleCages.Panel> all = carrier.cages().panels();

            for (int i = 0; i < all.size(); i++) {
               int n = i;
               if (off.stream().noneMatch(c -> c.panel() == n)) {
                  left.add(all.get(i));
               }
            }

            VehicleCages.set(vehicle, left);
         }

         vehicle.level()
            .playSound(null, vehicle.getX(), vehicle.getY() + 1.5, vehicle.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 3.0F, 0.6F);

         for (Component name : names.values()) {
            tell(vehicle, Component.translatable("message.ivf.kit_torn", new Object[]{name}));
         }
      }
   }

   static void fresh(Entity vehicle, VehicleKit kit) {
      CompoundTag data = vehicle.getPersistentData();
      if (data.contains("IvfKitWear")) {
         data.getCompound("IvfKitWear").remove(kit.id());
      }
   }

   public static int worn(Entity vehicle, VehicleKit kit) {
      return vehicle.getPersistentData().getCompound("IvfKitWear").getInt(kit.id());
   }

   private static String id(Entity vehicle, KitGuard.Cover c) {
      if (c.kit() != null) {
         return c.kit().id();
      } else {
         VehicleCages.Panel p = ((VehicleCages.Carrier)vehicle).cages().panels().get(c.panel());
         return "cage " + p.body() + " " + p.kind() + " " + p.x() + " " + p.y() + " " + p.z();
      }
   }

   private static Component name(Entity vehicle, KitGuard.Cover c) {
      return c.kit() != null ? Component.translatable("kit.ivf." + c.kit().id()) : Component.translatable("message.ivf.kit_panel");
   }

   private static void tell(Entity vehicle, Component line) {
      for (Entity p : vehicle.getPassengers()) {
         if (p instanceof Player player) {
            player.displayClientMessage(line, true);
         }
      }
   }

   static String cover(String layer) {
      int at = layer.indexOf("kit/");
      if (at >= 0 && (at <= 0 || layer.charAt(at - 1) == '/')) {
         int from = at + "kit/".length();
         int end = layer.indexOf(47, from);
         return layer.substring(from, end < 0 ? layer.length() : end);
      } else {
         return null;
      }
   }

   static double fragments(Entity vehicle, String id) {
      if (!id.startsWith("cage") || !VehicleKit.parse(id).isEmpty()) {
         VehicleKit kit = VehicleKit.parse(id).orElse(null);
         if (kit != null && vehicle instanceof Kitted kitted) {
            VehicleKit.Screen screen = kit.screen(kit.fit(kitted.kitKey()).orElse(null));
            return screen == null ? 1.0 : screen.fragments();
         } else {
            return 1.0;
         }
      } else if (vehicle instanceof VehicleCages.Carrier c) {
         int i;
         try {
            i = Integer.parseInt(id.substring(4));
         } catch (NumberFormatException var5) {
            return 1.0;
         }

         List<VehicleCages.Panel> panels = c.cages().panels();
         return i >= 0 && i < panels.size() ? panels.get(i).type().screen().fragments() : 1.0;
      } else {
         return 1.0;
      }
   }

   record Cover(VehicleKit kit, int panel, VehicleKit.Screen screen, double through) {
      double chance(int kind) {
         return kind == 1 ? this.screen.fpv() : this.screen.rpg();
      }
   }

   private record Taken(long time, double factor) {
   }
}
