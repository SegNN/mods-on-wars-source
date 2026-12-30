package ivf.forge.vehicle;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.lang.reflect.Field;
import java.util.Set;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf"
)
public final class FarRiders {
   private static final Logger LOG = LoggerFactory.getLogger(FarRiders.class);
   private static Field entityMap;
   private static Field seenBy;
   private static boolean failed;

   private FarRiders() {
   }

   @SubscribeEvent
   public static void levelTick(LevelTickEvent e) {
      if (e.phase == Phase.END && !failed && e.level instanceof ServerLevel level) {
         long var6 = level.getGameTime();

         for (ServerPlayer rider : level.players()) {
            if (rider.isPassenger() && (var6 + rider.getId() & 1L) == 0L) {
               send(level, rider);
            }
         }
      }
   }

   private static void send(ServerLevel level, ServerPlayer rider) {
      Set<ServerPlayerConnection> riderSeen = seen(level, rider);
      if (riderSeen != null && !riderSeen.isEmpty()) {
         Set<ServerPlayerConnection> vehicleSeen = seen(level, rider.getRootVehicle());
         Packet<?> packet = null;

         for (ServerPlayerConnection viewer : riderSeen) {
            if (vehicleSeen == null || !vehicleSeen.contains(viewer)) {
               if (packet == null) {
                  packet = new ClientboundTeleportEntityPacket(rider);
               }

               viewer.send(packet);
            }
         }
      }
   }

   private static Set<ServerPlayerConnection> seen(ServerLevel level, Entity entity) {
      try {
         if (entityMap == null) {
            entityMap = ObfuscationReflectionHelper.findField(ChunkMap.class, "f_140150_");
            seenBy = ObfuscationReflectionHelper.findField(Class.forName("net.minecraft.server.level.ChunkMap$TrackedEntity"), "f_140475_");
         }

         Object tracked = ((Int2ObjectMap)entityMap.get(level.getChunkSource().chunkMap)).get(entity.getId());
         return tracked == null ? null : (Set)seenBy.get(tracked);
      } catch (RuntimeException | LinkageError | ReflectiveOperationException var3) {
         failed = true;
         LOG.warn("IVF: the riders of vehicles out of a viewer's range cannot be followed (entity tracking not found)", var3);
         return null;
      }
   }
}
