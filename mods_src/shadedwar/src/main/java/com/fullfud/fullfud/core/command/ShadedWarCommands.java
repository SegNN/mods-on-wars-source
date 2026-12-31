package com.fullfud.fullfud.core.command;

import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.Fp5LauncherEntity;
import com.fullfud.fullfud.common.entity.Geran5Entity;
import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.core.ChunkLoadManager;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;

public final class ShadedWarCommands {
   private ShadedWarCommands() {
   }

   public static void register(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("shadedwar").requires(source -> source.hasPermission(2)))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("test")
                           .then(
                              Commands.literal("spawn")
                                 .then(
                                    Commands.argument("type", StringArgumentType.word())
                                       .suggests(
                                          (ctx, builder) -> SharedSuggestionProvider.suggest(List.of("shahed136", "shahed238", "flamingo", "geran5"), builder)
                                       )
                                       .executes(ctx -> spawnTestTarget((CommandSourceStack)ctx.getSource(), StringArgumentType.getString(ctx, "type")))
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("delete")
                                 .then(
                                    Commands.argument("type", StringArgumentType.word())
                                       .suggests(
                                          (ctx, builder) -> SharedSuggestionProvider.suggest(
                                             List.of("shahed136", "shahed238", "flamingo", "geran5", "all"), builder
                                          )
                                       )
                                       .executes(ctx -> deleteTestTargets((CommandSourceStack)ctx.getSource(), StringArgumentType.getString(ctx, "type")))
                                 ))
                              .executes(ctx -> deleteTestTargets((CommandSourceStack)ctx.getSource(), "all"))
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("launch")
                              .then(
                                 Commands.argument("distance", IntegerArgumentType.integer(50, 3000))
                                    .executes(ctx -> launchDistantRocket((CommandSourceStack)ctx.getSource(), IntegerArgumentType.getInteger(ctx, "distance")))
                              ))
                           .executes(ctx -> launchDistantRocket((CommandSourceStack)ctx.getSource(), 400))
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("launch_rocket")
                           .then(
                              Commands.argument("distance", IntegerArgumentType.integer(50, 3000))
                                 .executes(ctx -> launchDistantRocket((CommandSourceStack)ctx.getSource(), IntegerArgumentType.getInteger(ctx, "distance")))
                           ))
                        .executes(ctx -> launchDistantRocket((CommandSourceStack)ctx.getSource(), 400))
                  )
            )
      );
   }

   private static int spawnTestTarget(CommandSourceStack source, String type) {
      ServerLevel level = source.getLevel();
      ServerPlayer player = source.getPlayer();
      Vec3 spawnPos;
      float yaw;
      if (player != null) {
         Vec3 look = player.getLookAngle();
         spawnPos = player.getEyePosition().add(look.scale(8.0)).add(0.0, 1.5, 0.0);
         yaw = player.getYRot() + 90.0F;
      } else {
         spawnPos = source.getPosition().add(0.0, 5.0, 0.0);
         yaw = 0.0F;
      }

      String normType = type.toLowerCase(Locale.ROOT).trim();
      switch (normType) {
         case "shahed136":
         case "shahed": {
            ShahedDroneEntity drone = new ShahedDroneEntity((EntityType<? extends ShahedDroneEntity>)FullfudRegistries.SHAHED_ENTITY.get(), level);
            drone.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            drone.setYRot(yaw);
            drone.setXRot(0.0F);
            drone.setTestHover(true);
            level.addFreshEntity(drone);
            source.sendSuccess(() -> Component.literal("§a[ShadedWar] Spawned hovering test target: Shahed-136 at " + formatPos(spawnPos)), true);
            return 1;
         }
         case "shahed238":
         case "jet": {
            Shahed238DroneEntity drone = new Shahed238DroneEntity((EntityType<? extends ShahedDroneEntity>)FullfudRegistries.SHAHED_238_ENTITY.get(), level);
            drone.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            drone.setYRot(yaw);
            drone.setXRot(0.0F);
            drone.setTestHover(true);
            level.addFreshEntity(drone);
            source.sendSuccess(() -> Component.literal("§a[ShadedWar] Spawned hovering test target: Shahed-238 (Jet) at " + formatPos(spawnPos)), true);
            return 1;
         }
         case "flamingo":
         case "fp5":
            Fp5FlamingoEntity flamingo = new Fp5FlamingoEntity((EntityType<? extends Fp5FlamingoEntity>)FullfudRegistries.FP5_FLAMINGO_ENTITY.get(), level);
            flamingo.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            flamingo.setYRot(yaw - 180.0F);
            flamingo.setXRot(0.0F);
            flamingo.setTestHover(true);
            level.addFreshEntity(flamingo);
            source.sendSuccess(() -> Component.literal("§a[ShadedWar] Spawned hovering test target: FP-5 Flamingo at " + formatPos(spawnPos)), true);
            return 1;
         case "geran5":
         case "geran-5":
         case "geran":
            Geran5Entity geran = new Geran5Entity((EntityType<? extends Geran5Entity>)FullfudRegistries.GERAN_5_ENTITY.get(), level);
            geran.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            geran.setYRot(yaw - 180.0F);
            geran.setXRot(0.0F);
            geran.setTestHover(true);
            level.addFreshEntity(geran);
            source.sendSuccess(() -> Component.literal("§a[ShadedWar] Spawned hovering test target: Geran-5 at " + formatPos(spawnPos)), true);
            return 1;
         default:
            source.sendFailure(Component.literal("§c[ShadedWar] Unknown target type: '" + type + "'. Valid types: shahed136, shahed238, flamingo, geran5"));
            return 0;
      }
   }

   private static int deleteTestTargets(CommandSourceStack source, String type) {
      ServerLevel level = source.getLevel();
      Vec3 center = source.getPosition();
      double radius = 128.0;
      AABB searchBox = new AABB(
         center.x - 128.0, center.y - 64.0, center.z - 128.0, center.x + 128.0, center.y + 64.0, center.z + 128.0
      );
      String normType = type.toLowerCase(Locale.ROOT).trim();
      List<Entity> entities = level.getEntities((Entity)null, searchBox, e -> e instanceof ShahedDroneEntity || e instanceof Fp5FlamingoEntity);
      int count = 0;

      for (Entity entity : entities) {
         boolean shouldRemove = false;
         if ("all".equals(normType)) {
            shouldRemove = true;
         } else if (("shahed136".equals(normType) || "shahed".equals(normType)) && entity.getClass() == ShahedDroneEntity.class) {
            shouldRemove = true;
         } else if (("shahed238".equals(normType) || "jet".equals(normType)) && entity instanceof Shahed238DroneEntity) {
            shouldRemove = true;
         } else if (("geran5".equals(normType) || "geran-5".equals(normType) || "geran".equals(normType)) && entity instanceof Geran5Entity) {
            shouldRemove = true;
         } else if (("flamingo".equals(normType) || "fp5".equals(normType)) && entity instanceof Fp5FlamingoEntity && !(entity instanceof Geran5Entity)) {
            shouldRemove = true;
         }

         if (shouldRemove) {
            entity.discard();
            count++;
         }
      }

      int removed = count;
      source.sendSuccess(() -> Component.literal("§a[ShadedWar] Removed " + removed + " test target(s) (" + normType + ")."), true);
      return removed;
   }

   private static String formatPos(Vec3 pos) {
      return String.format("%.1f, %.1f, %.1f", pos.x, pos.y, pos.z);
   }

   private static int launchDistantRocket(CommandSourceStack source, int distance) {
      ServerLevel level = source.getLevel();
      ServerPlayer player = source.getPlayer();
      Vec3 playerPos = player != null ? player.position() : source.getPosition();
      Vec3 look = player != null ? player.getLookAngle() : new Vec3(0.0, 0.0, 1.0);
      Vec3 horizontalLook = new Vec3(look.x, 0.0, look.z);
      Vec3 dir = horizontalLook.lengthSqr() > 1.0E-4 ? horizontalLook.normalize() : new Vec3(0.0, 0.0, 1.0);
      double spawnX = playerPos.x + dir.x * distance;
      double spawnZ = playerPos.z + dir.z * distance;
      int chunkX = Mth.floor(spawnX) >> 4;
      int chunkZ = Mth.floor(spawnZ) >> 4;
      level.getChunk(chunkX, chunkZ, ChunkStatus.FULL, true);
      int surfaceY = Math.max(level.getMinBuildHeight() + 5, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(spawnX), Mth.floor(spawnZ)));
      Vec3 spawnPos = new Vec3(spawnX, surfaceY, spawnZ);
      double toPlayerX = playerPos.x - spawnX;
      double toPlayerZ = playerPos.z - spawnZ;
      // The launcher model faces opposite its Minecraft yaw.
      float yaw = Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-toPlayerX, toPlayerZ)) + 180.0F);
      Fp5LauncherEntity launcher = new Fp5LauncherEntity((EntityType<? extends Fp5LauncherEntity>)FullfudRegistries.FP5_LAUNCHER_ENTITY.get(), level);
      launcher.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
      launcher.setYRot(yaw);
      launcher.setXRot(0.0F);
      level.addFreshEntity(launcher);
      ChunkLoadManager.ensureChunksLoaded(level, launcher.getId(), launcher.chunkPosition(), 3);
      Fp5FlamingoEntity flamingo = new Fp5FlamingoEntity((EntityType<? extends Fp5FlamingoEntity>)FullfudRegistries.FP5_FLAMINGO_ENTITY.get(), level);
      flamingo.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
      flamingo.setYRot(yaw);
      flamingo.setXRot(0.0F);
      flamingo.mountLauncher(launcher);
      level.addFreshEntity(flamingo);
      launcher.setStoredFlamingo(flamingo);
      ChunkLoadManager.ensureChunksLoaded(level, flamingo.getId(), flamingo.chunkPosition(), 4);
      BlockPos targetPos = BlockPos.containing(playerPos.x - dir.x * 300.0, playerPos.y, playerPos.z - dir.z * 300.0);
      boolean launched = flamingo.launchToCoordinates(targetPos);
      if (launched) {
         source.sendSuccess(
            () -> Component.literal(
               String.format(
                  "§a[ShadedWar] Launched FP-5 Flamingo from launcher %dm away at [%.1f, %d, %.1f]! Watch the night sky!", distance, spawnX, surfaceY, spawnZ
               )
            ),
            true
         );
         return 1;
      } else {
         source.sendFailure(Component.literal("§c[ShadedWar] Failed to launch rocket from distant launcher."));
         return 0;
      }
   }
}
