package ivf.forge.aircraft.loadout;

import ivf.aircraft.Su25Points;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreEnvelope;
import ivf.aircraft.stores.StoreType;
import ivf.physics.math.Quat;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.registries.ForgeRegistries;

public final class LoadoutService {
   public static final double MAX_SPEED = 0.5;
   public static final double REACH = 6.0;
   public static final double AIM = 1.2;

   private LoadoutService() {
   }

   public static int aimedStation(LoadoutHost host, double ex, double ey, double ez, double dx, double dy, double dz) {
      int best = -1;
      double bestDistance = 1.2;

      for (int s = 0; s < 10; s++) {
         Vec3 p = host.stationPosition(s);
         double rx = p.x - ex;
         double ry = p.y - 0.3 - ey;
         double rz = p.z - ez;
         double along = rx * dx + ry * dy + rz * dz;
         if (!(along < 0.0) && !(along > 6.0)) {
            double ox = rx - along * dx;
            double oy = ry - along * dy;
            double oz = rz - along * dz;
            double off = Math.sqrt(ox * ox + oy * oy + oz * oz);
            if (off < bestDistance) {
               bestDistance = off;
               best = s;
            }
         }
      }

      return best;
   }

   public static LoadoutService.HintBox hintBox(LoadoutHost host, int station, StoreType type, double partial) {
      StoreEnvelope box = StoreEnvelope.of(station, type);
      LoadoutHost.StationPose pose = host.stationPose(station, partial);
      return pose == null
         ? null
         : new LoadoutService.HintBox(
            pose.point().add(pose.rotation().rotate(box.center().subtract(Su25Points.PYLONS.get(station)))), box.half(), pose.rotation()
         );
   }

   public static LoadoutService.HintHit hintTarget(LoadoutHost host, StoreType type, Vec3 start, Vec3 end, double partial) {
      LoadoutService.HintHit best = null;
      double distance = Double.POSITIVE_INFINITY;

      for (int s = 0; s < 10; s++) {
         if (rules(host, s, type) == null) {
            LoadoutService.HintBox box = hintBox(host, s, type, partial);
            if (box != null) {
               Quat inverse = box.rotation().conjugate();
               ivf.physics.math.Vec3 a = inverse.rotate(new ivf.physics.math.Vec3(start.x, start.y, start.z).subtract(box.center()));
               ivf.physics.math.Vec3 b = inverse.rotate(new ivf.physics.math.Vec3(end.x, end.y, end.z).subtract(box.center()));
               ivf.physics.math.Vec3 half = box.half();
               AABB bounds = new AABB(-half.x(), -half.y(), -half.z(), half.x(), half.y(), half.z()).inflate(0.03);
               Vec3 localStart = new Vec3(a.x(), a.y(), a.z());
               Vec3 localEnd = new Vec3(b.x(), b.y(), b.z());
               Vec3 hit = bounds.contains(localStart) ? localStart : (Vec3)bounds.clip(localStart, localEnd).orElse(null);
               if (hit != null) {
                  double d = localStart.distanceToSqr(hit);
                  if (!(d >= distance)) {
                     ivf.physics.math.Vec3 point = box.center().add(box.rotation().rotate(new ivf.physics.math.Vec3(hit.x, hit.y, hit.z)));
                     distance = d;
                     best = new LoadoutService.HintHit(s, new Vec3(point.x(), point.y(), point.z()));
                  }
               }
            }
         }
      }

      return best;
   }

   public static int aimedStation(LoadoutHost host, Player player, float partial) {
      Vec3 eye = player.getEyePosition(partial);
      Vec3 look = player.getViewVector(partial);
      if (player.getMainHandItem().getItem() instanceof StoreItem item) {
         double reach = Math.min(6.0, player.getEntityReach());
         if (Double.isFinite(reach) && reach > 0.0) {
            Vec3 end = eye.add(look.scale(reach));
            LoadoutService.HintHit hit = hintTarget(host, item.type(), eye, end, partial);
            if (hit != null) {
               BlockHitResult block = player.level().clip(new ClipContext(eye, end, Block.OUTLINE, Fluid.NONE, player));
               return block.getType() != Type.MISS && eye.distanceToSqr(block.getLocation()) <= eye.distanceToSqr(hit.point()) + 1.0E-6 ? -1 : hit.station();
            }
         }
      }

      return aimedStation(host, eye.x, eye.y, eye.z, look.x, look.y, look.z);
   }

   private static LoadoutService.Outcome grounded(LoadoutHost host) {
      if (!host.standsOnWheels()) {
         return LoadoutService.Outcome.AIRBORNE;
      } else {
         return host.groundSpeed() > 0.5 ? LoadoutService.Outcome.MOVING : null;
      }
   }

   public static LoadoutService.Outcome rules(LoadoutHost host, int station, StoreType type) {
      if (station >= 0 && station < 10) {
         Loadout.Refusal refusal = host.loadout().canLoad(station, type, host.baseMass());
         if (refusal == null) {
            return null;
         } else {
            return switch (refusal) {
               case NOT_CLEARED -> LoadoutService.Outcome.NOT_CLEARED;
               case OCCUPIED -> LoadoutService.Outcome.OCCUPIED;
               case OVER_MAX_TAKEOFF -> LoadoutService.Outcome.OVERWEIGHT;
            };
         }
      } else {
         return LoadoutService.Outcome.NO_STATION;
      }
   }

   public static LoadoutService.Outcome install(LoadoutHost host, int station, Loadout.Slot slot) {
      if (station >= 0 && station < 10 && !slot.empty()) {
         LoadoutService.Outcome grounded = grounded(host);
         if (grounded != null) {
            return grounded;
         } else {
            LoadoutService.Outcome refusal = rules(host, station, slot.type());
            if (refusal != null) {
               return refusal;
            } else {
               host.hang(station, slot);
               return LoadoutService.Outcome.HUNG;
            }
         }
      } else {
         return LoadoutService.Outcome.NO_STATION;
      }
   }

   public static LoadoutService.Outcome remove(LoadoutHost host, int station, Loadout.Slot[] removed) {
      if (station >= 0 && station < 10) {
         LoadoutService.Outcome grounded = grounded(host);
         if (grounded != null) {
            return grounded;
         } else if (host.loadout().slot(station).empty()) {
            return LoadoutService.Outcome.EMPTY;
         } else {
            removed[0] = host.unhang(station);
            return LoadoutService.Outcome.REMOVED;
         }
      } else {
         return LoadoutService.Outcome.NO_STATION;
      }
   }

   public static InteractionResult interact(LoadoutHost host, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      boolean store = held.getItem() instanceof StoreItem;
      boolean empty = held.isEmpty();
      boolean wrench = isWrench(held);
      if (!store && !empty && !wrench) {
         return InteractionResult.PASS;
      } else if (player.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (player.isShiftKeyDown()) {
         LoadoutNetwork.show(player, host);
         return InteractionResult.CONSUME;
      } else {
         int station = aimedStation(host, player, 1.0F);
         StoreType type = null;
         LoadoutService.Outcome outcome;
         if (store) {
            outcome = install(host, station, StoreItem.slot(held));
            if (outcome == LoadoutService.Outcome.HUNG) {
               type = host.loadout().slot(station).type();
               if (!player.getAbilities().instabuild) {
                  held.shrink(1);
               }
            }
         } else {
            Loadout.Slot[] removed = new Loadout.Slot[1];
            outcome = remove(host, station, removed);
            if (outcome == LoadoutService.Outcome.REMOVED) {
               type = removed[0].type();
               player.getInventory().placeItemBackInInventory(StoreItem.stack(removed[0]));
            }
         }

         player.displayClientMessage(Component.translatable(outcome.key(), new Object[]{station + 1, type == null ? "" : Component.translatable(StoreItem.key(type))}), true);
         return outcome.done() ? InteractionResult.CONSUME : InteractionResult.FAIL;
      }
   }

   private static boolean isWrench(ItemStack stack) {
      ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
      return key != null && key.getNamespace().equals("ivf") && key.getPath().equals("wrench");
   }

   public record HintBox(ivf.physics.math.Vec3 center, ivf.physics.math.Vec3 half, Quat rotation) {
   }

   public record HintHit(int station, Vec3 point) {
   }

   public static enum Outcome {
      HUNG("hung"),
      REMOVED("removed"),
      NO_STATION("no_station"),
      NOT_CLEARED("not_cleared"),
      OCCUPIED("occupied"),
      EMPTY("empty"),
      AIRBORNE("airborne"),
      MOVING("moving"),
      OVERWEIGHT("overweight");

      private final String key;

      private Outcome(String key) {
         this.key = key;
      }

      public String key() {
         return "message.ivf.loadout." + this.key;
      }

      public boolean done() {
         return this == HUNG || this == REMOVED;
      }
   }
}
