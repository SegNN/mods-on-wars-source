package com.fullfud.fullfud.core;

import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.RebEmitterEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "fullfud"
)
public final class DroneEntityIndex {
   private static final Map<Level, DroneEntityIndex.Entries> LEVELS = new IdentityHashMap<>();

   private DroneEntityIndex() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static synchronized void onJoin(EntityJoinLevelEvent event) {
      Entity entity = event.getEntity();
      if (entity instanceof ShahedDroneEntity || entity instanceof RebEmitterEntity || entity instanceof Fp5FlamingoEntity || entity instanceof FpvDroneEntity) {
         DroneEntityIndex.Entries entries = LEVELS.computeIfAbsent(event.getLevel(), ignored -> new DroneEntityIndex.Entries());
         if (entity instanceof ShahedDroneEntity drone) {
            entries.shaheds.add(drone);
         }

         if (entity instanceof RebEmitterEntity reb) {
            entries.rebs.add(reb);
         }

         if (entity instanceof Fp5FlamingoEntity flamingo) {
            entries.flamingos.add(flamingo);
         }

         if (entity instanceof FpvDroneEntity fpv) {
            entries.fpvs.add(fpv);
         }
      }
   }

   @SubscribeEvent
   public static synchronized void onLeave(EntityLeaveLevelEvent event) {
      DroneEntityIndex.Entries entries = LEVELS.get(event.getLevel());
      if (entries != null) {
         entries.shaheds.remove(event.getEntity());
         entries.rebs.remove(event.getEntity());
         entries.flamingos.remove(event.getEntity());
         entries.fpvs.remove(event.getEntity());
      }
   }

   @SubscribeEvent
   public static synchronized void onUnload(Unload event) {
      LEVELS.remove(event.getLevel());
   }

   public static synchronized void clearClient() {
      LEVELS.keySet().removeIf(level -> level.isClientSide());
   }

   public static synchronized List<ShahedDroneEntity> shaheds(Level level) {
      DroneEntityIndex.Entries entries = LEVELS.get(level);
      return entries == null ? List.of() : entries.shaheds.snapshot();
   }

   public static synchronized ShahedDroneEntity shahed(Level level, UUID id) {
      DroneEntityIndex.Entries entries = LEVELS.get(level);
      return entries == null ? null : entries.shaheds.entities.get(id);
   }

   public static synchronized List<RebEmitterEntity> rebs(Level level) {
      DroneEntityIndex.Entries entries = LEVELS.get(level);
      return entries == null ? List.of() : entries.rebs.snapshot();
   }

   public static synchronized List<Fp5FlamingoEntity> flamingos(Level level) {
      DroneEntityIndex.Entries entries = LEVELS.get(level);
      return entries == null ? List.of() : entries.flamingos.snapshot();
   }

   public static synchronized List<FpvDroneEntity> fpvs(Level level) {
      DroneEntityIndex.Entries entries = LEVELS.get(level);
      return entries == null ? List.of() : entries.fpvs.snapshot();
   }

   public static synchronized FpvDroneEntity fpv(Level level, UUID id) {
      DroneEntityIndex.Entries entries = LEVELS.get(level);
      return entries == null ? null : entries.fpvs.entities.get(id);
   }

   private static final class Entries {
      final DroneEntityIndex.Loaded<ShahedDroneEntity> shaheds = new DroneEntityIndex.Loaded<>();
      final DroneEntityIndex.Loaded<RebEmitterEntity> rebs = new DroneEntityIndex.Loaded<>();
      final DroneEntityIndex.Loaded<Fp5FlamingoEntity> flamingos = new DroneEntityIndex.Loaded<>();
      final DroneEntityIndex.Loaded<FpvDroneEntity> fpvs = new DroneEntityIndex.Loaded<>();
   }

   private static final class Loaded<T extends Entity> {
      final Map<UUID, T> entities = new LinkedHashMap<>();
      private List<T> cached = List.of();
      private boolean dirty;

      void add(T entity) {
         if (this.entities.put(entity.getUUID(), entity) != entity) {
            this.cached = List.of();
            this.dirty = true;
         }
      }

      void remove(Entity entity) {
         if (this.entities.get(entity.getUUID()) == entity) {
            this.entities.remove(entity.getUUID());
            this.cached = List.of();
            this.dirty = true;
         }
      }

      List<T> snapshot() {
         if (this.dirty) {
            this.cached = List.copyOf(this.entities.values());
            this.dirty = false;
         }

         return this.cached;
      }
   }
}
