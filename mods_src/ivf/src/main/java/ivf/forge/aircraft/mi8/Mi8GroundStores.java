package ivf.forge.aircraft.mi8;

import ivf.aircraft.mi8.Mi8Loadout;
import ivf.aircraft.mi8.Mi8Points;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.physics.body.BodyState;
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

final class Mi8GroundStores {
   private Mi8GroundStores() {
   }

   static InteractionResult interact(Mi8Entity e, Player p) {
      if (e.loadout().stations() == 0) {
         return InteractionResult.PASS;
      } else {
         ItemStack stack = p.getMainHandItem();
         boolean store = stack.getItem() instanceof StoreItem;
         boolean wrench = VehicleRegistry.isWrench(stack);
         if (!store && !wrench) {
            return InteractionResult.PASS;
         } else if (e.distanceToSqr(p) > 100.0) {
            return InteractionResult.FAIL;
         } else {
            int station = station(e, p);
            if (station < 0) {
               return store ? message(p, "no_station") : InteractionResult.PASS;
            } else if (!e.standsOnWheels()) {
               return message(p, "airborne");
            } else if (e.groundSpeed() > 0.5) {
               return message(p, "moving_helicopter");
            } else if (store) {
               StoreType type = ((StoreItem)stack.getItem()).type();
               double base = e.mass() - e.loadout().storesMass();
               Mi8Loadout.Refusal refusal = e.loadout().canLoad(station, type, base);
               if (refusal != null) {
                  return message(p, switch (refusal) {
                     case NOT_CLEARED -> "not_cleared";
                     case OCCUPIED -> "occupied";
                     case OVER_MAX_GROSS -> "overweight_mass";
                  }, station + 1, String.format(Locale.ROOT, "%,d", Math.round(13000.0)).replace(',', ' '));
               } else {
                  e.hang(station, StoreItem.slot(stack));
                  if (!p.getAbilities().instabuild) {
                     stack.shrink(1);
                  }

                  done(p, "hung", station, type);
                  return InteractionResult.CONSUME;
               }
            } else {
               Loadout.Slot old = e.unhang(station);
               if (old.empty()) {
                  return message(p, "empty", station + 1);
               } else {
                  ItemStack returned = StoreItem.stack(old);
                  if (!p.getInventory().add(returned)) {
                     p.drop(returned, false);
                  }

                  done(p, "removed", station, old.type());
                  return InteractionResult.CONSUME;
               }
            }
         }
      }
   }

   private static InteractionResult message(Player p, String key, Object... args) {
      p.displayClientMessage(Component.translatable("message.ivf.loadout." + key, args), true);
      return InteractionResult.FAIL;
   }

   private static void done(Player p, String key, int station, StoreType type) {
      p.displayClientMessage(Component.translatable("message.ivf.loadout." + key, new Object[]{station + 1, Component.translatable(StoreItem.key(type))}), true);
   }

   static int station(Mi8Entity e, Player p) {
      BodyState root = e.assembly().owner().physics().state(e.assembly().fuselage());
      Vec3 eye = p.getEyePosition();
      Vec3 look = p.getLookAngle();
      int best = -1;
      double off = 1.0;
      double reach = Math.min(7.0, p.getEntityReach() + 1.0);
      BlockHitResult block = p.level().clip(new ClipContext(eye, eye.add(look.scale(reach)), Block.COLLIDER, Fluid.NONE, p));
      if (block.getType() != Type.MISS) {
         reach = Math.min(reach, eye.distanceTo(block.getLocation()));
      }

      for (int i = 0; i < e.loadout().stations(); i++) {
         ivf.physics.math.Vec3 point = root.worldPoint(Mi8Points.PYLONS.get(i).add(new ivf.physics.math.Vec3(0.0, -0.15, -0.2)));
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
}
