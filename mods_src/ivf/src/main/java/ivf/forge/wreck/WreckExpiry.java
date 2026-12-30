package ivf.forge.wreck;

import ivf.forge.IvfServerConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WreckExpiry {
   private static final Logger LOG = LoggerFactory.getLogger(WreckExpiry.class);
   public static final int CHECK_TICKS = 200;
   private static final long HOUR = 3600000L;
   private static final long DAY = 86400000L;

   private WreckExpiry() {
   }

   public static long now() {
      return System.currentTimeMillis();
   }

   public static long read(CompoundTag tag, String key) {
      long now = now();
      if (!tag.contains(key, 4)) {
         return now;
      } else {
         long at = tag.getLong(key);
         return at > 0L && at <= now + 86400000L ? at : now;
      }
   }

   public static boolean expired(long brokeAt) {
      double hours = IvfServerConfig.wreckHours();
      return hours > 0.0 && brokeAt > 0L && now() - brokeAt >= hours * 3600000.0;
   }

   public static boolean tick(Entity wreck, long brokeAt, boolean first) {
      if (!wreck.level().isClientSide() && !wreck.isRemoved() && (first || (wreck.tickCount + wreck.getId()) % 200 == 0) && expired(brokeAt)) {
         MinecraftServer server = wreck.level().getServer();
         if (server == null) {
            return false;
         } else {
            LOG.info(
               "IVF removes the wreck {} ({}) at {}: destroyed {} h ago",
               new Object[]{wreck.getUUID(), wreck.getType().getDescriptionId(), wreck.blockPosition(), Math.round((now() - brokeAt) / 360000.0) / 10.0}
            );
            server.tell(new TickTask(server.getTickCount(), () -> {
               if (!wreck.isRemoved()) {
                  wreck.ejectPassengers();
                  wreck.discard();
               }
            }));
            return true;
         }
      } else {
         return false;
      }
   }
}
