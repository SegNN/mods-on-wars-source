package ivf.forge.client;

import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.settings.IKeyConflictContext;

enum VehicleKeyContext implements IKeyConflictContext {
   ANY_VEHICLE {
      @Override
      boolean rides(Entity vehicle) {
         return vehicle instanceof HumveeEntity || vehicle instanceof Bmp2Entity;
      }
   },
   WHEELED {
      @Override
      boolean rides(Entity vehicle) {
         return vehicle instanceof HumveeEntity;
      }
   },
   TRACKED {
      @Override
      boolean rides(Entity vehicle) {
         return vehicle instanceof Bmp2Entity;
      }
   };

   abstract boolean rides(Entity var1);

   public boolean isActive() {
      Minecraft mc = Minecraft.getInstance();
      return mc.screen == null && mc.player != null && this.rides(mc.player.getVehicle());
   }

   public boolean conflicts(IKeyConflictContext other) {
      return other == this || other == ANY_VEHICLE && this != ANY_VEHICLE || this == ANY_VEHICLE && other instanceof VehicleKeyContext;
   }
}
