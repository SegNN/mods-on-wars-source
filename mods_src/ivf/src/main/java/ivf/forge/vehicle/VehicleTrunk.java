package ivf.forge.vehicle;

import ivf.humvee.HumveeRig;
import ivf.humvee.VehicleTrunks;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;

public final class VehicleTrunk extends SimpleContainer {
   public static final String TAG = "IvfTrunk";
   static final double MAX_SPEED = 1.0;
   static final double KEEP_SLACK = 0.9;
   private final HumveeEntity vehicle;
   private Player user;

   VehicleTrunk(HumveeEntity vehicle) {
      super(27);
      this.vehicle = vehicle;
   }

   static InteractionResult use(HumveeEntity vehicle, ServerPlayer player, boolean last) {
      VehicleTrunk trunk = vehicle.trunk();
      if (trunk != null && player.getVehicle() != vehicle && at(vehicle, player, 0.0)) {
         String why = refusal(vehicle, player, 0.0);
         if (!last && "message.ivf.trunk_closed".equals(why)) {
            return null;
         } else {
            if (why == null && trunk.user != null && trunk.user != player && trunk.viewing(trunk.user)) {
               why = "message.ivf.trunk_busy";
            }

            if (why != null) {
               player.displayClientMessage(Component.translatable(why), true);
               return InteractionResult.CONSUME;
            } else {
               player.openMenu(
                  new SimpleMenuProvider((id, inventory, who) -> ChestMenu.threeRows(id, inventory, trunk), Component.translatable("container.ivf.trunk"))
               );
               return InteractionResult.CONSUME;
            }
         }
      } else {
         return null;
      }
   }

   static String refusal(HumveeEntity vehicle, Player player, double slack) {
      if (vehicle.isRemoved() || !vehicle.isAlive() || vehicle.displayMode() || player.isSpectator() || !player.isAlive() || player.level() != vehicle.level()) {
         return "message.ivf.trunk_gone";
      } else if (player.getVehicle() != vehicle && player.getRootVehicle() != vehicle) {
         VehicleTrunks.Opening opening = VehicleTrunks.opening(vehicle.variant());
         if (opening == null) {
            return "message.ivf.trunk_gone";
         } else {
            HumveeRig rig = vehicle.rig();
            if (Math.abs(rig.speed()) > 1.0) {
               return "message.ivf.trunk_moving";
            } else {
               boolean open = false;

               for (String door : opening.doors()) {
                  if (rig.open(door) || rig.detached(door)) {
                     open = true;
                     break;
                  }
               }

               if (!open) {
                  return "message.ivf.trunk_closed";
               } else {
                  return at(vehicle, player, slack) ? null : "message.ivf.trunk_reach";
               }
            }
         }
      } else {
         return "message.ivf.trunk_inside";
      }
   }

   static boolean at(HumveeEntity vehicle, Player player, double slack) {
      BodyState root = VehicleWorld.get(vehicle.level()).rootIfPresent(vehicle);
      if (root == null) {
         return false;
      } else {
         Vec3 middle = new Vec3(player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ());
         return VehicleTrunks.reaches(vehicle.variant(), root.rotation().conjugate().rotate(middle.subtract(root.position())), slack);
      }
   }

   private boolean viewing(Player player) {
      return player.isAlive() && !player.isRemoved() && player.containerMenu instanceof ChestMenu menu && menu.getContainer() == this;
   }

   public boolean stillValid(Player player) {
      return (this.user == null || this.user == player) && refusal(this.vehicle, player, 0.9) == null;
   }

   public void startOpen(Player player) {
      this.user = player;
      this.vehicle.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BARREL_OPEN, SoundSource.NEUTRAL, 0.45F, 1.15F);
   }

   public void stopOpen(Player player) {
      if (this.user == player) {
         this.user = null;
      }

      if (!this.vehicle.isRemoved()) {
         this.vehicle.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BARREL_CLOSE, SoundSource.NEUTRAL, 0.45F, 1.15F);
      }
   }

   void closeViewer() {
      Player who = this.user;
      this.user = null;
      if (who instanceof ServerPlayer player && this.viewing(player)) {
         player.closeContainer();
      }
   }

   void spill() {
      this.closeViewer();
      if (!this.isEmpty()) {
         VehicleTrunks.Opening opening = VehicleTrunks.opening(this.vehicle.variant());
         BodyState root = VehicleWorld.get(this.vehicle.level()).rootIfPresent(this.vehicle);
         Vec3 at = root != null && opening != null
            ? root.worldPoint(new Vec3(opening.centre().x(), opening.centre().y(), opening.centre().z() - 0.4))
            : new Vec3(this.vehicle.getX(), this.vehicle.getY() + 1.0, this.vehicle.getZ());

         for (int i = 0; i < this.getContainerSize(); i++) {
            ItemStack stack = this.removeItemNoUpdate(i);
            if (!stack.isEmpty()) {
               Containers.dropItemStack(this.vehicle.level(), at.x(), at.y(), at.z(), stack);
            }
         }
      }
   }

   ListTag save() {
      if (this.isEmpty()) {
         return null;
      } else {
         ListTag list = new ListTag();

         for (int i = 0; i < this.getContainerSize(); i++) {
            ItemStack stack = this.getItem(i);
            if (!stack.isEmpty()) {
               CompoundTag tag = new CompoundTag();
               tag.putByte("Slot", (byte)i);
               stack.save(tag);
               list.add(tag);
            }
         }

         return list;
      }
   }

   void load(ListTag list) {
      this.closeViewer();
      this.clearContent();

      for (int i = 0; i < list.size(); i++) {
         CompoundTag tag = list.getCompound(i);
         int slot = tag.getByte("Slot") & 255;
         if (slot < this.getContainerSize()) {
            this.setItem(slot, ItemStack.of(tag));
         }
      }
   }

   static boolean saved(CompoundTag tag) {
      return tag != null && tag.contains("IvfTrunk", 9);
   }
}
