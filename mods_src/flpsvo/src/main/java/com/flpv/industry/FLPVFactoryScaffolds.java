package com.flpv.industry;

import com.flpv.apps.FLPVJson;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.server.FLPVZones;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVFactoryScaffolds {
   static final int MAX_KEPT = 20000;
   private static FLPVFactoryScaffolds.Config config;

   private FLPVFactoryScaffolds() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("factory_scaffolds.json");
   }

   private static synchronized FLPVFactoryScaffolds.Config config() {
      if (config == null) {
         FLPVFactoryScaffolds.Config var0 = FLPVJson.read(file(), FLPVFactoryScaffolds.Config.class);
         config = var0 == null ? new FLPVFactoryScaffolds.Config() : var0;
         if (config.placed == null) {
            config.placed = new LinkedHashSet<>();
         }
      }

      return config;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), config(), false);
   }

   public static synchronized void resetForTests() {
      config = new FLPVFactoryScaffolds.Config();
   }

   private static String key(String var0, BlockPos var1) {
      return var0 + "|" + var1.getX() + "|" + var1.getY() + "|" + var1.getZ();
   }

   public static boolean inFactory(LevelAccessor var0, BlockPos var1) {
      if (var0 instanceof ServerLevel var2) {
         String var3 = var2.dimension().location().toString();

         for (Zone var5 : FLPVZones.all()) {
            if (var5.type == ZoneType.FACTORY && var5.contains(var3, var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static synchronized boolean playerPlaced(LevelAccessor var0, BlockPos var1) {
      return var0 instanceof ServerLevel var2 && config().placed.contains(key(var2.dimension().location().toString(), var1));
   }

   private static boolean admin(Entity var0) {
      return var0 instanceof Player var1 && var1.isCreative() && var1.hasPermissions(2);
   }

   public static boolean placeAllowed(EntityPlaceEvent var0) {
      BlockState var1 = var0.getPlacedBlock();
      if (!var1.is(Blocks.SCAFFOLDING) || !(var0.getEntity() instanceof Player) || !inFactory(var0.getLevel(), var0.getPos())) {
         return false;
      } else if (admin(var0.getEntity())) {
         forget(var0.getLevel(), var0.getPos());
         return true;
      } else {
         remember(var0.getLevel(), var0.getPos());
         return true;
      }
   }

   public static boolean breakDecided(BreakEvent var0) {
      if (!var0.getState().is(Blocks.SCAFFOLDING) || !inFactory(var0.getLevel(), var0.getPos())) {
         return false;
      } else if (admin(var0.getPlayer())) {
         return false;
      } else {
         if (!playerPlaced(var0.getLevel(), var0.getPos())) {
            var0.setCanceled(true);
            if (var0.getPlayer() != null) {
               var0.getPlayer().displayClientMessage(Component.literal("§eЭти подмостки — часть завода, их не убрать. Свои подмостки убирать можно."), true);
            }
         }

         return true;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBroken(BreakEvent var0) {
      if (!var0.isCanceled() && var0.getState().is(Blocks.SCAFFOLDING)) {
         forget(var0.getLevel(), var0.getPos());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void onPlaced(EntityPlaceEvent var0) {
      if (var0.isCanceled() && var0.getPlacedBlock().is(Blocks.SCAFFOLDING)) {
         forget(var0.getLevel(), var0.getPos());
      }
   }

   static synchronized void remember(LevelAccessor var0, BlockPos var1) {
      if (var0 instanceof ServerLevel var2) {
         Set var3 = config().placed;
         if (var3.add(key(var2.dimension().location().toString(), var1))) {
            while (var3.size() > 20000) {
               var3.remove(var3.iterator().next());
            }

            save();
         }
      }
   }

   static synchronized void forget(LevelAccessor var0, BlockPos var1) {
      if (var0 instanceof ServerLevel var2) {
         if (config().placed.remove(key(var2.dimension().location().toString(), var1))) {
            save();
         }
      }
   }

   static final class Config {
      Set<String> placed = new LinkedHashSet<>();
   }
}
