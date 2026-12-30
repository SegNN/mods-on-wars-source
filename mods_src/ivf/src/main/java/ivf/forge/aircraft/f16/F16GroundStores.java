package ivf.forge.aircraft.f16;

import ivf.aircraft.f16.F16Airframe;
import ivf.aircraft.f16.F16Loadout;
import ivf.aircraft.f16.F16Points;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.forge.vehicle.VehicleRegistry;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class F16GroundStores {
   public static final double MAX_SPEED = 0.5;

   private F16GroundStores() {
   }

   static InteractionResult interact(F16Entity e, Player p) {
      ItemStack stack = p.getMainHandItem();
      boolean store = stack.getItem() instanceof StoreItem;
      boolean wrench = VehicleRegistry.isWrench(stack);
      if (!store && !wrench) {
         return InteractionResult.PASS;
      } else if (e.distanceToSqr(p) > 400.0) {
         return InteractionResult.FAIL;
      } else {
         int station = station(e, p);
         if (store) {
            Loadout.Slot slot = StoreItem.slot(stack);
            F16GroundStores.Outcome outcome = install(e, station, slot);
            if (outcome == F16GroundStores.Outcome.HUNG) {
               if (!p.getAbilities().instabuild) {
                  stack.shrink(1);
               }

               done(p, "hung", station, slot.type());
               return InteractionResult.CONSUME;
            } else {
               return refuse(p, outcome, station);
            }
         } else if (station < 0) {
            return InteractionResult.PASS;
         } else {
            Loadout.Slot[] removed = new Loadout.Slot[1];
            F16GroundStores.Outcome outcome = remove(e, station, removed);
            if (outcome != F16GroundStores.Outcome.REMOVED) {
               return refuse(p, outcome, station);
            } else {
               ItemStack item = StoreItem.stack(removed[0]);
               if (!p.getInventory().add(item)) {
                  p.drop(item, false);
               }

               done(p, "removed", station, removed[0].type());
               return InteractionResult.CONSUME;
            }
         }
      }
   }

   public static F16GroundStores.Outcome install(F16Entity e, int station, Loadout.Slot slot) {
      if (station < 0 || station >= 9 || slot.empty()) {
         return F16GroundStores.Outcome.NO_STATION;
      } else if (!e.standsOnWheels()) {
         return F16GroundStores.Outcome.AIRBORNE;
      } else if (e.groundSpeed() > 0.5) {
         return F16GroundStores.Outcome.MOVING;
      } else {
         F16Loadout.Refusal refusal = e.loadout().canLoad(station, slot.type(), e.baseMass());
         if (refusal != null) {
            return switch (refusal) {
               case NOT_CLEARED -> F16GroundStores.Outcome.NOT_CLEARED;
               case OCCUPIED -> F16GroundStores.Outcome.OCCUPIED;
               case OVER_MAX_TAKEOFF -> F16GroundStores.Outcome.OVERWEIGHT;
            };
         } else {
            e.hang(station, slot);
            return F16GroundStores.Outcome.HUNG;
         }
      }
   }

   public static F16GroundStores.Outcome remove(F16Entity e, int station, Loadout.Slot[] removed) {
      if (station < 0 || station >= 9) {
         return F16GroundStores.Outcome.NO_STATION;
      } else if (!e.standsOnWheels()) {
         return F16GroundStores.Outcome.AIRBORNE;
      } else if (e.groundSpeed() > 0.5) {
         return F16GroundStores.Outcome.MOVING;
      } else if (e.loadout().slot(station).empty()) {
         return F16GroundStores.Outcome.EMPTY;
      } else {
         removed[0] = e.unhang(station);
         return F16GroundStores.Outcome.REMOVED;
      }
   }

   private static InteractionResult refuse(Player p, F16GroundStores.Outcome o, int station) {
      return switch (o) {
         case NO_STATION -> message(p, "no_station");
         case NOT_CLEARED -> message(p, "not_cleared", station + 1);
         case OCCUPIED -> message(p, "occupied", station + 1);
         case EMPTY -> message(p, "empty", station + 1);
         case AIRBORNE -> message(p, "airborne");
         case MOVING -> message(p, "moving");
         case OVERWEIGHT -> message(p, "overweight_mass", station + 1, String.format(Locale.ROOT, "%,d", Math.round(19187.0)).replace(',', ' '));
         default -> InteractionResult.FAIL;
      };
   }

   private static InteractionResult message(Player p, String key, Object... args) {
      p.displayClientMessage(Component.translatable("message.ivf.loadout." + key, args), true);
      return InteractionResult.FAIL;
   }

   private static void done(Player p, String key, int station, StoreType type) {
      p.displayClientMessage(Component.translatable("message.ivf.loadout." + key, new Object[]{station + 1, Component.translatable(StoreItem.key(type))}), true);
   }

   static int station(F16Entity e, Player p) {
      F16Airframe a = e.assembly().aircraft().airframe();
      Vec3 eye = p.getEyePosition();
      Vec3 look = p.getLookAngle();
      int best = -1;
      double off = 1.2;
      double reach = Math.min(7.0, p.getEntityReach() + 1.0);
      BlockHitResult block = p.level().clip(new ClipContext(eye, eye.add(look.scale(reach)), Block.COLLIDER, Fluid.NONE, p));
      if (block.getType() != Type.MISS) {
         reach = Math.min(reach, eye.distanceTo(block.getLocation()));
      }

      for (int i = 0; i < 9; i++) {
         ivf.physics.math.Vec3 point = a.toWorld(F16Points.PYLONS.get(i).add(new ivf.physics.math.Vec3(0.0, -0.25, 0.0)));
         Vec3 delta = new Vec3(point.x(), point.y(), point.z()).subtract(eye);
         double along = delta.dot(look);
         if (!(along < 0.0) && !(along > reach)) {
            double d = delta.subtract(look.scale(along)).length();
            if (d < off) {
               off = d;
               best = i;
            }
         }
      }

      return best;
   }

   public static enum Outcome {
      HUNG,
      REMOVED,
      NO_STATION,
      NOT_CLEARED,
      OCCUPIED,
      EMPTY,
      AIRBORNE,
      MOVING,
      OVERWEIGHT;
   }
}
