package ivf.forge.vehicle;

import ivf.humvee.light.LightMode;
import ivf.humvee.light.LightRules;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class VehicleLights {
   public static final String NBT_KEY = "IvfLights";
   private static final Map<HumveeEntity, int[]> COUNTERS = new WeakHashMap<>();

   private VehicleLights() {
   }

   public static void serverTick(HumveeEntity vehicle) {
      LightMode mode = vehicle.lightMode();
      if (mode == LightMode.OFF) {
         COUNTERS.remove(vehicle);
      } else {
         int[] c = COUNTERS.computeIfAbsent(vehicle, v -> new int[2]);
         c[0] = vehicle.rig().engine().running() ? 0 : Math.min(c[0] + 1, 1048576);
         c[1] = vehicle.getControllingPassenger() != null ? 0 : Math.min(c[1] + 1, 1048576);
         LightMode next = LightRules.tick(mode, c[0], c[1], vehicle.displayMode());
         if (next != mode) {
            vehicle.setLightMode(next);
            COUNTERS.remove(vehicle);
         }
      }
   }

   public static void request(ServerPlayer player, int entityId, LightMode requested) {
      if (player.level().getEntity(entityId) instanceof HumveeEntity vehicle && player.getVehicle() == vehicle) {
         boolean running = vehicle.rig().engine().running();
         if (!LightRules.accepts(vehicle.seat(player), running, vehicle.displayMode(), requested)) {
            if (vehicle.seat(player) == 0 && !running && requested.on()) {
               player.displayClientMessage(Component.translatable("message.ivf.lights_need_engine"), true);
            }
         } else {
            vehicle.setLightMode(requested);
            COUNTERS.remove(vehicle);
         }
      }
   }

   public static void save(CompoundTag tag, LightMode mode) {
      if (mode.on()) {
         tag.putByte("IvfLights", mode.id());
      }
   }

   public static LightMode load(CompoundTag tag) {
      return LightMode.of(tag.getByte("IvfLights"));
   }
}
