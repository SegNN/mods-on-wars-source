package com.flpv.industry;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.block.FLPVBlocks;
import com.flpv.compat.MtsProjectileCompat;
import com.flpv.compat.c4.FLPVC4Blast;
import com.flpv.data.Zone;
import com.flpv.housing.FLPVHousing;
import com.flpv.ivf.IvfFleet;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcZones;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVPoi;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.FLPVTeams;
import com.flpv.server.combat.FLPVBlastZones;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.server.combat.FLPVVehicleTeamFire;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVDroneBlast {
   public static final float TNT_POWER = 4.0F;
   public static final double CENTRE_MARGIN = 6.0;
   private static FLPVDroneBlast.Config config;
   private static final Map<Entity, Boolean> DONE = new WeakHashMap<>();
   public static String lastResult = "";
   public static boolean lastExploded;
   public static int lastHurt;
   public static int lastHurtPlayers;
   private static Entity wallsTarget;
   private static float wallsPart = 1.0F;
   public static final double DIRECT_HIT_RADIUS = 2.5;
   private static final Set<Explosion> EVERYWHERE = Collections.newSetFromMap(new WeakHashMap<>());
   public static int lastBlocks;
   public static boolean lastCapped;
   private static final ResourceKey<DamageType> IVF_BLAST = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("ivf", "vehicle_explosion"));
   public static String lastTargets = "";

   private FLPVDroneBlast() {
   }

   public static synchronized FLPVDroneBlast.Config config() {
      if (config == null) {
         Path var0 = FLPVJson.dir().resolve("drone_blasts.json");
         config = FLPVJson.read(var0, FLPVDroneBlast.Config.class);
         if (config == null) {
            config = new FLPVDroneBlast.Config();
            config.version = 8;
            config.maxBlocks = 1500;
         }

         if (config.version < 2) {
            config.version = 2;
            if (Math.abs(config.shahed238 - 4.5F) < 0.001F) {
               config.shahed238 = 5.0F;
            }

            if (config.fpv <= 0.0F) {
               config.fpv = 0.5F;
            }
         }

         if (config.version < 3) {
            config.version = 3;
            if (Math.abs(config.shahed - 3.0F) < 0.001F) {
               config.shahed = 9.0F;
            }

            if (Math.abs(config.shahed238 - 5.0F) < 0.001F) {
               config.shahed238 = 15.0F;
            }

            if (Math.abs(config.geran5 - 7.0F) < 0.001F) {
               config.geran5 = 21.0F;
            }

            if (Math.abs(config.flamingo - 10.0F) < 0.001F) {
               config.flamingo = 30.0F;
            }
         }

         if (config.version < 4) {
            config.version = 4;
            if (config.maxBlocks == 2000) {
               config.maxBlocks = 4000;
            }

            if (config.sizeFactor <= 0.0F) {
               config.sizeFactor = 2.0F;
            }
         }

         if (config.version < 5) {
            config.version = 5;
         }

         if (config.version < 6) {
            config.version = 6;
            if (Math.abs(config.damageMax - 120.0F) < 0.001F) {
               config.damageMax = 360.0F;
            }
         }

         if (config.version < 7) {
            config.version = 7;
            if (Math.abs(config.sizeFactor - 2.0F) < 0.001F) {
               config.sizeFactor = 3.0F;
            }

            if (config.maxBlocks == 4000) {
               config.maxBlocks = 6000;
            }

            if (Math.abs(config.damageMax - 360.0F) < 0.001F) {
               config.damageMax = 540.0F;
            }
         }

         if (config.version < 8) {
            config.version = 8;
            if (config.maxBlocks == 6000) {
               config.maxBlocks = 1500;
            }
         }

         FLPVJson.write(var0, config, true);
      }

      return config;
   }

   public static boolean breaksItsBlocks(Entity var0) {
      return config().skipModBlocks && tntOf(var0) > 0.0F;
   }

   public static float tntOf(Entity var0) {
      if (var0 == null) {
         return 0.0F;
      } else {
         FLPVDroneBlast.Config var1 = config();
         String var2 = var0.getClass().getSimpleName();

         return switch (var2) {
            case "FpvDroneEntity" -> var1.fpv;
            case "ShahedDroneEntity" -> var1.shahed;
            case "Shahed238DroneEntity" -> var1.shahed238;
            case "Geran5Entity" -> var1.geran5;
            case "Fp5FlamingoEntity" -> var1.flamingo;
            case "Rpg26RocketEntity" -> var1.rpg26;
            default -> 0.0F;
         };
      }
   }

   public static float power(float var0) {
      return var0 <= 0.0F ? 0.0F : (float)(4.0 * Math.cbrt(var0) * Math.max(0.0F, config().sizeFactor));
   }

   public static boolean fallsOff(Entity var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.getClass().getSimpleName();

         return switch (var1) {
            case "ShahedDroneEntity", "Shahed238DroneEntity", "Geran5Entity", "Fp5FlamingoEntity" -> true;
            default -> false;
         };
      }
   }

   public static double zoneFactor(Entity var0) {
      return fallsOff(var0) ? Math.max(0.0, (double)config().zoneDamageFactor) : 1.0;
   }

   public static double reach(Entity var0) {
      return 2.0 * power(tntOf(var0)) * Math.max(0.0F, config().damageRadiusFactor);
   }

   public static double shape(double var0, double var2) {
      if (!(var2 <= 0.0) && !(var0 >= var2)) {
         double var4 = 1.0 - Math.max(0.0, var0) / var2;
         return (var4 * var4 + var4) / 2.0;
      } else {
         return 0.0;
      }
   }

   public static boolean lineOrWalls(ServerLevel var0, Entity var1, Vec3 var2, Entity var3, Vec3 var4) {
      float var5 = FLPVBlastWalls.through(var0, var2, var4);
      if (!config().throughWalls) {
         return var5 >= 0.999F;
      } else if (var5 < 0.05F) {
         return false;
      } else {
         wallsTarget = var3;
         wallsPart = var5;
         return true;
      }
   }

   public static boolean directKill(Entity var0, DamageSource var1) {
      try {
         Entity var2 = var1 == null ? null : var1.getDirectEntity();
         if (!(var0 instanceof LivingEntity var3 && var2 != null && "FpvDroneEntity".equals(var2.getClass().getSimpleName()))) {
            return false;
         } else if (IvfFleet.isIvfVehicle(var0)) {
            return false;
         } else if (var3 instanceof Player var4 && (var4.isCreative() || var4.isSpectator())) {
            return false;
         } else if (var0.getBoundingBox().getCenter().distanceTo(var2.position()) > 2.5) {
            return false;
         } else if (var0 == wallsTarget && wallsPart < 0.999F) {
            return false;
         } else {
            if (var0 == wallsTarget) {
               wallsTarget = null;
               wallsPart = 1.0F;
            }

            counted(var0);
            FLPVC4Blast.kill(var3, var1);
            return true;
         }
      } catch (RuntimeException var5) {
         return false;
      }
   }

   public static float falloff(Entity var0, DamageSource var1, float var2) {
      float var3 = 1.0F;
      if (var0 != null && var0 == wallsTarget) {
         var3 = wallsPart;
         wallsTarget = null;
         wallsPart = 1.0F;
      }

      float var4 = falloffOpen(var0, var1, var2);
      if (var3 < 1.0F && var0 instanceof ServerPlayer var5) {
         FLPV.LOGGER
            .info(
               "FrontPole: the blast reaches {} through walls: {} % of {}",
               new Object[]{var5.getGameProfile().getName(), Math.round(var3 * 100.0F), String.format(Locale.ROOT, "%.1f", var4)}
            );
      }

      return var4 * var3;
   }

   private static float falloffOpen(Entity var0, DamageSource var1, float var2) {
      try {
         Entity var3 = var1 == null ? null : var1.getDirectEntity();
         if (var0 != null && fallsOff(var3) && config().damageFalloff) {
            double var4 = reach(var3);
            double var6 = var0.getBoundingBox().getCenter().distanceTo(var3.position());
            float var8 = IvfFleet.isIvfVehicle(var0) ? var2 : config().damageMax;
            float var9 = (float)(var8 * shape(var6, var4));
            if (var9 > 0.0F) {
               counted(var0);
            }

            if (var0 instanceof ServerPlayer var10) {
               FLPV.LOGGER
                  .info(
                     "FrontPole: blast of {} hurts {}: {} blocks of {} reach, {} before armour (top {})",
                     new Object[]{
                        var3.getClass().getSimpleName(),
                        var10.getGameProfile().getName(),
                        String.format(Locale.ROOT, "%.1f", var6),
                        String.format(Locale.ROOT, "%.1f", var4),
                        String.format(Locale.ROOT, "%.1f", var9),
                        (int)var8
                     }
                  );
            }

            return var9;
         } else {
            if (var0 != null && var2 > 0.0F && tntOf(var3) > 0.0F) {
               counted(var0);
            }

            return var0 != null && var3 != null && "FpvDroneEntity".equals(var3.getClass().getSimpleName()) && !IvfFleet.isIvfVehicle(var0)
               ? var2 * Math.max(0.0F, config().fpvDamageFactor)
               : var2;
         }
      } catch (RuntimeException var11) {
         return var2;
      }
   }

   private static void counted(Entity var0) {
      lastHurt++;
      if (var0 instanceof ServerPlayer) {
         lastHurtPlayers++;
      }
   }

   public static boolean blasted(Entity var0) {
      synchronized (DONE) {
         return var0 != null && DONE.containsKey(var0);
      }
   }

   public static String report(ServerLevel var0) {
      StringBuilder var1 = new StringBuilder();
      if (lastResult.startsWith("explosion")) {
         var1.append(
            lastExploded ? "блоков под взрыв: " + lastBlocks + (lastCapped ? " (урезано лимитом)" : "") : "взрыв блоков отменён правилом (зона спавна и т. п.)"
         );
      } else {
         String var3 = lastResult;

         String var2 = switch (var3) {
            case "in the impassable or the spawn zone" -> "точка в непроходимой зоне или в зоне спавна";
            case "outside the industrial zones" -> "точка вне промзон";
            case "already blown" -> "дрон уже взорвался";
            case "not a big drone" -> "этот дрон не большой";
            default -> lastResult.isEmpty() ? "взрыв не запускался" : lastResult;
         };
         var1.append("блоки не ломались: ").append(var2);
      }

      var1.append("; под ударом целей: ").append(lastHurt).append(" (игроков ").append(lastHurtPlayers).append(")");
      if (!lastTargets.isEmpty()) {
         var1.append("; рядом: ").append(lastTargets);
      }

      MinecraftServer var5 = var0 == null ? null : var0.getServer();
      if (var5 != null && !var5.isPvpAllowed()) {
         var1.append("; PvP на сервере ВЫКЛ: игроки чужой урон не получают");
      }

      return var1.toString();
   }

   public static boolean breaksEverywhere(Explosion var0) {
      synchronized (EVERYWHERE) {
         return var0 != null && EVERYWHERE.contains(var0);
      }
   }

   public static boolean protectedFromDrone(Level var0, BlockPos var1) {
      return protectedFromDrone(var0, var1, FLPVIndustry.zonesOf(var0.dimension().location().toString()));
   }

   public static boolean protectedFromDrone(Level var0, BlockPos var1, List<Zone> var2) {
      if (var1.getY() > var0.getMinBuildHeight() && !var0.getBlockState(var1).is((Block)FLPVBlocks.MAIN_TENT.get())) {
         String var3 = var0.dimension().location().toString();
         double var4 = var1.getX() + 0.5;
         double var6 = var1.getY() + 0.5;
         double var8 = var1.getZ() + 0.5;
         if (FLPVPmcZones.inAnyBase(var3, var4, var6, var8)) {
            return true;
         } else if (FLPVHousing.at(var0, var1) != null) {
            return true;
         } else {
            for (Zone var11 : var2) {
               if (var11.contains(var3, var4, var6, var8)) {
                  return false;
               }
            }

            try {
               for (FLPVAreas.Area var15 : FLPVAreas.allAt(var3, var4, var6, var8)) {
                  if (var15.kind() == FLPVAreas.Kind.NOGO) {
                     return true;
                  }
               }
            } catch (RuntimeException var13) {
            }

            try {
               return FLPVSpawnZone.inZone(var0, var1);
            } catch (RuntimeException var12) {
               return false;
            }
         }
      } else {
         return true;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onIvfShellExplosion(Detonate var0) {
      try {
         if (!(var0.getLevel() instanceof ServerLevel var1)) {
            return;
         }

         DamageSource var11 = var0.getExplosion().getDamageSource();
         Entity var3 = var0.getExplosion().getDirectSourceEntity();
         boolean var4 = var3 != null && var3.getClass().getName().startsWith("ivf.forge.launcher.");
         if (!config().ivfShellsBreak || !var4 && (var11 == null || !var11.is(IVF_BLAST))) {
            return;
         }

         synchronized (EVERYWHERE) {
            EVERYWHERE.add(var0.getExplosion());
         }

         List<BlockPos> var12 = var0.getAffectedBlocks();
         List<Zone> var6 = FLPVIndustry.zonesOf(var1.dimension().location().toString());
         var12.removeIf(var2 -> protectedFromDrone(var1, var2, var6));
         int var7 = config().maxBlocks;
         if (var7 > 0 && var12.size() > var7) {
            Vec3 var8 = var0.getExplosion().getPosition();
            var12.sort(Comparator.comparingDouble(var1x -> var1x.distToCenterSqr(var8.x, var8.y, var8.z)));
            var12.subList(var7, var12.size()).clear();
         }
      } catch (RuntimeException var10) {
         FLPV.LOGGER.warn("FrontPole: the block list of an IVF shell blast failed: {}", var10.toString());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onRocketExplosion(Detonate var0) {
      try {
         if (!(var0.getLevel() instanceof ServerLevel var1 && config().throughWalls)) {
            return;
         }

         Entity var7 = var0.getExplosion().getDirectSourceEntity();
         if (var7 == null || tntOf(var7) > 0.0F) {
            return;
         }

         String var3 = var7.getClass().getName().toLowerCase(Locale.ROOT);
         boolean var4 = var7 instanceof Projectile || var3.startsWith("ivf.forge.launcher.") || var3.contains("rocket") || var3.contains("missile");
         if (!var4) {
            return;
         }

         DamageSource var5 = var0.getExplosion().getDamageSource();
         if (var5 != null && var5.is(IVF_BLAST)) {
            return;
         }

         if (var3.equals("ivf.forge.launcher.rocketentity")) {
            FLPVBlastWalls.launcher(var1, var0.getExplosion(), var7, var0.getAffectedEntities());
         }

         FLPVBlastWalls.rocket(var1, var0.getExplosion(), var0.getAffectedEntities());
      } catch (RuntimeException var6) {
         FLPV.LOGGER.warn("FrontPole: the blast of a rocket behind walls failed: {}", var6.toString());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onDroneExplosion(Detonate var0) {
      try {
         if (!(var0.getLevel() instanceof ServerLevel var1)) {
            return;
         }

         Entity var10 = var0.getExplosion().getDirectSourceEntity();
         if (var10 == null || tntOf(var10) <= 0.0F) {
            return;
         }

         FLPVDroneBlast.Config var3 = config();
         if (var3.damageFalloff && fallsOff(var10)) {
            var0.getAffectedEntities().clear();
         }

         List<BlockPos> var4 = var0.getAffectedBlocks();
         String var5 = var1.dimension().location().toString();
         if (var3.breakEverywhere) {
            synchronized (EVERYWHERE) {
               EVERYWHERE.add(var0.getExplosion());
            }

            List<Zone> var11 = FLPVIndustry.zonesOf(var5);
            var4.removeIf(var2 -> protectedFromDrone(var1, var2, var11));
         } else {
            List<Zone> var12 = FLPVIndustry.zonesOf(var5);
            var4.removeIf(var2 -> !FLPVIndustry.blastBreaks(var12, var5, var2));
         }

         lastCapped = false;
         if (var3.maxBlocks > 0 && var4.size() > var3.maxBlocks) {
            Vec3 var13 = var0.getExplosion().getPosition();
            var4.sort(Comparator.comparingDouble(var1x -> var1x.distToCenterSqr(var13.x, var13.y, var13.z)));
            var4.subList(var3.maxBlocks, var4.size()).clear();
            lastCapped = true;
            FLPV.LOGGER
               .info(
                  "FrontPole: the blast of {} would break more than {} blocks: the {} nearest to its centre are broken",
                  new Object[]{var10.getClass().getSimpleName(), var3.maxBlocks, var3.maxBlocks}
               );
         }

         lastBlocks = var4.size();
         lastExploded = true;
      } catch (RuntimeException var9) {
         FLPV.LOGGER.warn("FrontPole: the block list of a drone blast failed: {}", var9.toString());
      }
   }

   public static void onDroneBlast(ServerLevel var0, Entity var1, Vec3 var2) {
      try {
         if (var0 == null || var1 == null || var2 == null) {
            return;
         }

         float var3 = tntOf(var1);
         if (var3 <= 0.0F) {
            lastResult = "not a big drone";
            return;
         }

         synchronized (DONE) {
            if (DONE.put(var1, Boolean.TRUE) != null) {
               lastResult = "already blown";
               return;
            }
         }

         lastExploded = false;
         lastBlocks = 0;
         lastHurt = 0;
         lastHurtPlayers = 0;
         lastTargets = describeTargets(var0, var1, var2);
         if (!lastTargets.isEmpty()) {
            FLPV.LOGGER
               .info(
                  "FrontPole: {} blew up at {} {} {}; people in its reach: {}",
                  new Object[]{var1.getClass().getSimpleName(), (int)var2.x, (int)var2.y, (int)var2.z, lastTargets}
               );
         }

         BlockPos var11 = BlockPos.containing(var2);
         String var5 = var0.dimension().location().toString();
         boolean var6 = FLPVIndustry.zoneAround(var5, var2.x, var2.y, var2.z, 6.0)
            || config().breakEverywhere && !protectedFromDrone(var0, var11);
         if (!var6) {
            String var12 = FLPVBlastZones.pmcNogoAt(var5, var2.x, var2.y, var2.z);
            if (var12 != null && FLPVBlastZones.fighterOf(FLPVVehicleTeamFire.operatorOf(var1), var12)) {
               float var13 = "FpvDroneEntity".equals(var1.getClass().getSimpleName())
                  ? (float)(4.0 * Math.cbrt(Math.max(0.01F, config().fpvBlockTnt)))
                  : (float)(4.0 * Math.cbrt(var3) * Math.max(0.0F, config().blockSizeFactor));
               lastResult = "vehicles only (impassable zone of the ЧВК), power " + var13;
               FLPV.LOGGER
                  .info(
                     "FrontPole: {} blew up at {} {} {} in the impassable zone of its ЧВК: vehicles only (power {})",
                     new Object[]{var1.getClass().getSimpleName(), (int)var2.x, (int)var2.y, (int)var2.z, var13}
                  );
               if (var13 > 0.0F) {
                  FLPVBlastZones.vehiclesOnly(() -> var0.explode(var1, var2.x, var2.y, var2.z, var13, ExplosionInteraction.NONE));
               }

               return;
            }

            lastResult = config().breakEverywhere ? "in the impassable or the spawn zone" : "outside the industrial zones";
            FLPV.LOGGER
               .info(
                  "FrontPole: {} blew up at {} {} {}: {}, no blocks",
                  new Object[]{var1.getClass().getSimpleName(), (int)var2.x, (int)var2.y, (int)var2.z, lastResult}
               );
            return;
         }

         boolean var7 = FLPVIndustry.zoneAround(var5, var2.x, var2.y, var2.z, 6.0);
         float var8 = "FpvDroneEntity".equals(var1.getClass().getSimpleName())
            ? (float)(4.0 * Math.cbrt(Math.max(0.01F, config().fpvBlockTnt)))
            : (var7 ? power(var3) : (float)(4.0 * Math.cbrt(var3) * Math.max(0.0F, config().blockSizeFactor)));
         lastResult = "explosion " + var8;
         FLPV.LOGGER
            .info(
               "FrontPole: {} blew up at {} {} {} in an industrial zone: explosion of {} TNT (power {})",
               new Object[]{var1.getClass().getSimpleName(), (int)var2.x, (int)var2.y, (int)var2.z, var3, var8}
            );
         var0.explode(var1, var2.x, var2.y, var2.z, var8, ExplosionInteraction.TNT);
      } catch (RuntimeException var10) {
         FLPV.LOGGER.warn("FrontPole: the blast of a drone failed: {}", var10.toString());
      }
   }

   static String describeTargets(ServerLevel var0, Entity var1, Vec3 var2) {
      try {
         double var3 = fallsOff(var1) ? Math.max(reach(var1), 1.0) : 13.0;
         UUID var5 = FLPVVehicleTeamFire.operatorOf(var1);
         StringBuilder var6 = new StringBuilder();

         for (ServerPlayer var8 : var0.players()) {
            if (!(var8.distanceToSqr(var2) > var3 * var3)) {
               if (var6.length() > 0) {
                  var6.append("; ");
               }

               var6.append(var8.getGameProfile().getName()).append(" (").append(FLPVTeams.teamOf(var8).configName());
               FLPVOrgs.Org var9 = FLPVPoi.pmcOf(var8);
               if (var9 != null) {
                  var6.append(", ЧВК ").append(var9.name);
               }

               var6.append("): ").append(missReason(var0, var8, var5));
            }
         }

         return var6.toString();
      } catch (Throwable var10) {
         return "";
      }
   }

   private static String missReason(ServerLevel var0, ServerPlayer var1, UUID var2) {
      if (var1.isSpectator()) {
         return "наблюдатель — урон не получает";
      } else if (var1.isCreative()) {
         return "креатив — урон не получает";
      } else if (var2 != null && !var0.getServer().isPvpAllowed()) {
         return "PvP на сервере выключено (server.properties pvp=false) — Shaded War не бьёт игроков";
      } else if (var2 != null && FLPVFriendlyFire.blocked(var1, var2)) {
         return "та же сторона, что у оператора (огонь по своим закрыт)";
      } else {
         try {
            if (MtsProjectileCompat.isRidingLiveMtsVehicle(var1)) {
               return "сидит в целой машине MTS — пассажиров берегут, пока машина цела";
            }
         } catch (Throwable var4) {
         }

         return IvfFleet.isIvfVehicle(var1.getRootVehicle()) ? "сидит в технике IVF — корпус гасит часть взрыва" : "ничто не мешает";
      }
   }

   public static String hookStatus() {
      try {
         Class var0 = Class.forName("com.fullfud.fullfud.core.DroneExplosionEffects", false, FLPVDroneBlast.class.getClassLoader());
         boolean var1 = false;
         boolean var2 = false;
         boolean var3 = false;
         boolean var4 = false;
         boolean var5 = false;
         boolean var6 = false;

         for (Method var10 : var0.getDeclaredMethods()) {
            String var11 = var10.getName();
            if (var11.contains("flpv$shahed")) {
               var1 = true;
            } else if (var11.contains("flpv$geran")) {
               var2 = true;
            } else if (var11.contains("flpv$flamingo")) {
               var3 = true;
            } else if (var11.contains("flpv$fpv")) {
               var4 = true;
            }

            if (var11.contains("flpv$falloff")) {
               var5 = true;
            }

            if (var11.contains("flpv$noModBlocks")) {
               var6 = true;
            }
         }

         return "Shahed "
            + (var1 ? "yes" : "NO")
            + ", Geran-5 "
            + (var2 ? "yes" : "NO")
            + ", Flamingo "
            + (var3 ? "yes" : "NO")
            + ", FPV "
            + (var4 ? "yes" : "NO")
            + ", damage by distance "
            + (var5 ? "yes" : "NO")
            + ", the mod's own block blast skipped "
            + (var6 ? "yes" : "no (older Shaded War without it)");
      } catch (ClassNotFoundException var12) {
         return "Shaded War is not loaded";
      } catch (Throwable var13) {
         return "unknown (" + var13 + ")";
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(Commands.literal("blastcheck").executes(var0x -> check((CommandSourceStack)var0x.getSource())))
         );
   }

   private static int check(CommandSourceStack var0) {
      ServerLevel var1 = var0.getLevel();
      Vec3 var2 = var0.getPosition();
      BlockPos var3 = BlockPos.containing(var2);
      String var4 = var1.dimension().location().toString();
      StringBuilder var5 = new StringBuilder();
      List<Zone> var6 = FLPVIndustry.zonesOf(var4);

      for (Zone var8 : var6) {
         if (var8.contains(var4, var2.x, var2.y, var2.z)) {
            var5.append(var8.id).append(" (").append(var8.type).append(") ");
         }
      }

      boolean var16 = FLPVServerEvents.isInAnyBase(var3.getX(), var3.getZ());

      boolean var17;
      try {
         var17 = FLPVSpawnZone.protectsBlock(var1, var3, var0.getEntity());
      } catch (RuntimeException var15) {
         var17 = false;
      }

      boolean var9 = config().breakEverywhere ? !protectedFromDrone(var1, var3, var6) : FLPVIndustry.blastBreaks(var6, var4, var3);
      boolean var10 = FLPVIndustry.zoneAround(var4, var2.x, var2.y, var2.z, 6.0);
      FLPVDroneBlast.Config var11 = config();
      ArrayList<String> var12 = new ArrayList<>();
      var12.add("§e[Взрыв] §fмир " + var4 + ", точка " + var3.getX() + " " + var3.getY() + " " + var3.getZ());
      var12.add("§7промзон в мире: §f" + var6.size() + "§7, в какой стою: §f" + (var5.length() == 0 ? "ни в какой" : var5.toString().trim()));
      var12.add(
         "§7в зоне или рядом (6 бл.): §f"
            + (var10 ? "да" : "нет")
            + "§7, база (взрыв дрона её не учитывает): §f"
            + (var16 ? "да" : "нет")
            + "§7, зона спавна: §f"
            + (var17 ? "ДА (там не ломается)" : "нет")
      );
      var12.add("§7блок здесь ломается взрывом: " + (var9 ? "§aда" : "§cнет"));
      var12.add("§7Shaded War: §f" + hookStatus());
      var12.add(
         "§7последний взрыв дрона: §f"
            + (lastResult.isEmpty() ? "ещё не было с запуска" : lastResult)
            + "§7, блоков оставлено: §f"
            + lastBlocks
            + (lastCapped ? " (урезано лимитом)" : "")
      );
      var12.add("§7люди рядом с ним и что им мешало: §f" + (lastTargets.isEmpty() ? "никого" : lastTargets));
      var12.add(
         "§7тротил: шахед "
            + var11.shahed
            + ", шахед-238 "
            + var11.shahed238
            + ", герань "
            + var11.geran5
            + ", фламинго "
            + var11.flamingo
            + ", fpv "
            + var11.fpv
            + ", рпг-26 "
            + var11.rpg26
      );

      for (String var14 : var12) {
         var0.sendSuccess(() -> Component.literal(var14), false);
      }

      return 1;
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      FLPV.LOGGER.info("FrontPole: drone blast hooks in Shaded War: {}", hookStatus());
   }

   public static void resetForTests() {
      config = null;
      synchronized (DONE) {
         DONE.clear();
      }

      lastResult = "";
      lastBlocks = 0;
      lastCapped = false;
      lastExploded = false;
      lastHurt = 0;
      lastHurtPlayers = 0;
      lastTargets = "";
   }

   public static final class Config {
      public int version;
      public float fpv = 0.5F;
      public float shahed = 9.0F;
      public float shahed238 = 15.0F;
      public float geran5 = 21.0F;
      public float flamingo = 30.0F;
      public float rpg26 = 1.0F;
      public boolean damageFalloff = true;
      public float damageRadiusFactor = 1.0F;
      public float damageMax = 540.0F;
      public int maxBlocks = 6000;
      public float sizeFactor = 3.0F;
      public float fpvDamageFactor = 1.5F;
      public float zoneDamageFactor = 1.5F;
      public boolean breakEverywhere = true;
      public boolean ivfShellsBreak = true;
      public boolean throughWalls = true;
      public boolean skipModBlocks = true;
      public boolean droneCrafting = false;
      public float blockSizeFactor = 1.5F;
      public float fpvBlockTnt = 0.25F;
   }
}
