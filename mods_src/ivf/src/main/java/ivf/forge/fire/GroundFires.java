package ivf.forge.fire;

import ivf.forge.vehicle.CrewProtection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class GroundFires {
   public static final double RADIUS = 9.0;
   public static final double FIREBALL = 14.0;
   public static final int SECONDS = 30;
   public static final int TICKS = 600;
   public static final int BURST_SECONDS = 8;
   public static final int STAND_SECONDS = 4;
   public static final int INTERVAL = 10;
   public static final double MERGE = 4.0;
   public static final int MAX = 64;
   static final double TOP = 2.5;
   static final double BOTTOM = 3.0;
   private static final Map<ServerLevel, List<GroundFires.Burning>> PLACES = new WeakHashMap<>();

   private GroundFires() {
   }

   public static void burst(ServerLevel level, double x, double y, double z) {
      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(x - 14.0, y - 14.0, z - 14.0, x + 14.0, y + 14.0, z + 14.0))) {
         if (e.distanceToSqr(x, y, z) <= 196.0 && mayCatch(e)) {
            e.setSecondsOnFire(8);
         }
      }

      LevelChunk chunk = level.getChunkSource().getChunkNow(Mth.floor(x) >> 4, Mth.floor(z) >> 4);
      if (chunk != null
         && chunk.getFluidState(Mth.floor(x), Mth.floor(y), Mth.floor(z)).isEmpty()
         && chunk.getFluidState(Mth.floor(x), Mth.floor(y) - 1, Mth.floor(z)).isEmpty()) {
         long until = level.getGameTime() + 600L;
         List<GroundFires.Burning> places = PLACES.computeIfAbsent(level, k -> new ArrayList<>());

         for (int i = 0; i < places.size(); i++) {
            GroundFires.Burning p = places.get(i);
            if ((p.x() - x) * (p.x() - x) + (p.z() - z) * (p.z() - z) <= 16.0 && Math.abs(p.y() - y) <= 4.0) {
               places.set(i, new GroundFires.Burning(p.x(), p.y(), p.z(), until));
               return;
            }
         }

         if (places.size() >= 64) {
            places.remove(0);
         }

         places.add(new GroundFires.Burning(x, y, z, until));
      }
   }

   static boolean mayCatch(LivingEntity e) {
      return OilFireBurn.canCatchFire(e) && CrewProtection.vehicleOf(e) == null && CrewProtection.airframeOf(e) == null;
   }

   @SubscribeEvent
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
         List<GroundFires.Burning> places = PLACES.get(level);
         if (places != null && !places.isEmpty() && level.getGameTime() % 10L == 0L) {
            long now = level.getGameTime();
            places.removeIf(px -> px.until() <= now);

            for (GroundFires.Burning p : places) {
               for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p.x() - 9.0, p.y() - 3.0, p.z() - 9.0, p.x() + 9.0, p.y() + 2.5, p.z() + 9.0))) {
                  double dx = e.getX() - p.x();
                  double dz = e.getZ() - p.z();
                  if (dx * dx + dz * dz <= 81.0 && mayCatch(e)) {
                     e.setSecondsOnFire(4);
                  }
               }
            }
         }
      }
   }

   public static List<GroundFires.Burning> burning(ServerLevel level) {
      List<GroundFires.Burning> places = PLACES.get(level);
      if (places == null) {
         return List.of();
      } else {
         long now = level.getGameTime();
         return places.stream().filter(p -> p.until() > now).toList();
      }
   }

   public static void clear(ServerLevel level) {
      PLACES.remove(level);
   }

   public record Burning(double x, double y, double z, long until) {
   }
}
