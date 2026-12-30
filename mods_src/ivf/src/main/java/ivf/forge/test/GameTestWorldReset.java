package ivf.forge.test;

import ivf.forge.api.IvfFleetApi;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ForcedChunksSavedData;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.LevelEvent.Load;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf"
)
public final class GameTestWorldReset {
   private static final Set<UUID> MADE = ConcurrentHashMap.newKeySet();

   private GameTestWorldReset() {
   }

   @SubscribeEvent
   public static void levelLoad(Load event) {
      if (Boolean.getBoolean("forge.gameTestServer") && event.getLevel() instanceof ServerLevel level) {
         ForcedChunksSavedData saved = (ForcedChunksSavedData)level.getDataStorage().get(ForcedChunksSavedData::load, "chunks");
         if (saved != null && !saved.getChunks().isEmpty()) {
            int stale = saved.getChunks().size();
            saved.getChunks().clear();
            saved.setDirty();
            LoggerFactory.getLogger(GameTestWorldReset.class)
               .info("GameTest world {}: {} chunks a previous run left forced are let go", level.dimension().location(), stale);
         }
      }
   }

   @SubscribeEvent
   public static void join(EntityJoinLevelEvent event) {
      if (Boolean.getBoolean("forge.gameTestServer") && !event.getLevel().isClientSide() && IvfFleetApi.isIvfVehicle(event.getEntity())) {
         UUID id = event.getEntity().getUUID();
         if (!event.loadedFromDisk()) {
            MADE.add(id);
         } else if (!MADE.contains(id)) {
            event.setCanceled(true);
            LoggerFactory.getLogger(GameTestWorldReset.class)
               .info("GameTest world: {} at {} left by an earlier run is not loaded", IvfFleetApi.modelId(event.getEntity()), event.getEntity().blockPosition());
         }
      }
   }
}
