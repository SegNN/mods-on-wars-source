package com.fullfud.fullfud.core;

import com.fullfud.fullfud.common.entity.ExplosionShrapnelEntity;
import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.Geran5Entity;
import com.fullfud.fullfud.common.entity.Rpg26RocketEntity;
import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.common.entity.drone.DronePreset;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.DroneExplosionPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public final class DroneExplosionEffects {
   public static final float SBW_VEHICLE_DIRECT_IMPACT_DAMAGE = 4500.0F;
   private static final float SBW_VEHICLE_EXPLOSION_DAMAGE = 80.0F;
   private static final float SBW_VEHICLE_EXPLOSION_RADIUS = 5.0F;
   private static final double SHRAPNEL_BASE_SPAWN_Y_OFFSET = 0.65;
   private static final double SHRAPNEL_SPAWN_CLEARANCE = 0.08;
   private static final double[] SHRAPNEL_FORWARD_SPAWN_OFFSETS = new double[]{0.35, 0.75, 1.15};
   private static final double[] SHRAPNEL_VERTICAL_SPAWN_OFFSETS = new double[]{0.0, 0.25, 0.55, 0.9};
   private static final DroneExplosionEffects.BlastProfile FPV_PROFILE = new DroneExplosionEffects.BlastProfile(
      (byte)0, 1.0F, 180, 18.0F, 25.0, 4.0F, 12.0F, 4.2F, DroneExplosionEffects.ShrapnelPattern.HORIZONTAL_RING, 0.0F, 1.0F
   );
   private static final DroneExplosionEffects.BlastProfile FPV_STRIKE_PROFILE = new DroneExplosionEffects.BlastProfile(
      (byte)1, 1.15F, 180, 18.0F, 25.0, 4.0F, 12.0F, 4.2F, DroneExplosionEffects.ShrapnelPattern.FORWARD_CONE, 16.0F, 1.5F
   );
   private static final DroneExplosionEffects.BlastProfile RPG26_PROFILE = new DroneExplosionEffects.BlastProfile(
      (byte)5, 1.15F, 180, 18.0F, 25.0, 4.0F, 12.0F, 4.2F, DroneExplosionEffects.ShrapnelPattern.FORWARD_CONE, 16.0F, 1.0F
   );
   private static final DroneExplosionEffects.BlastProfile SHAHED_PROFILE = new DroneExplosionEffects.BlastProfile(
      (byte)2, 4.8F, 800, 24.0F, 380.0, 20.0F, 90.0F, 4.6F, DroneExplosionEffects.ShrapnelPattern.SPHERICAL, 0.0F, 50.0F
   );
   private static final DroneExplosionEffects.BlastProfile GERAN5_PROFILE = new DroneExplosionEffects.BlastProfile(
      (byte)4, 5.28F, 880, 26.4F, 380.0, 22.0F, 99.0F, 4.6F, DroneExplosionEffects.ShrapnelPattern.SPHERICAL, 0.0F, 90.0F
   );
   private static final DroneExplosionEffects.BlastProfile FLAMINGO_PROFILE = new DroneExplosionEffects.BlastProfile(
      (byte)3, 8.0F, 1200, 42.0F, 360.0, 32.0F, 110.0F, 4.0F, DroneExplosionEffects.ShrapnelPattern.SPHERICAL, 0.0F, 1150.0F
   );
   private static final double PERSON_LETHAL_METRES_PER_CUBE_ROOT_KG = 2.0;
   private static final double PERSON_LETHAL_DAMAGE = 60.0;

   private DroneExplosionEffects() {
   }

   public static void afterFpvExplosion(ServerLevel level, Entity source, @Nullable LivingEntity attacker) {
      applyExplosionEffects(level, source, attacker, FPV_PROFILE, null);
   }

   public static void afterFpvExplosion(ServerLevel level, Entity source, @Nullable LivingEntity attacker, DronePreset preset, @Nullable Vec3 impactDirection) {
      applyExplosionEffects(level, source, attacker, fpvProfile(preset), impactDirection);
   }

   public static DroneExplosionEffects.ImpactPresentation presentFpvExplosion(
      ServerLevel level, Entity source, @Nullable LivingEntity attacker, DronePreset preset, @Nullable Vec3 impactDirection
   ) {
      return presentExplosionEffects(level, source, attacker, fpvProfile(preset), impactDirection, null);
   }

   public static void finishFpvExplosion(
      ServerLevel level,
      Entity source,
      @Nullable LivingEntity attacker,
      DronePreset preset,
      @Nullable Vec3 impactDirection,
      DroneExplosionEffects.ImpactPresentation presentation
   ) {
      applyExplosionDamage(level, source, attacker, presentation, fpvProfile(preset), impactDirection);
   }

   private static DroneExplosionEffects.BlastProfile fpvProfile(DronePreset preset) {
      if (preset == DronePreset.RPG26_10INCH) {
         return RPG26_PROFILE;
      } else {
         return preset != DronePreset.STRIKE_7INCH && preset != DronePreset.P1_SUN ? FPV_PROFILE : FPV_STRIKE_PROFILE;
      }
   }

   public static void afterShahedExplosion(ServerLevel level, Entity source, @Nullable LivingEntity attacker) {
      applyExplosionEffects(level, source, attacker, SHAHED_PROFILE, null);
   }

   public static void afterShahedExplosion(ServerLevel level, Entity source, @Nullable LivingEntity attacker, @Nullable Vec3 facingDirection) {
      applyExplosionEffects(level, source, attacker, SHAHED_PROFILE, facingDirection);
   }

   public static DroneExplosionEffects.ImpactPresentation presentShahedExplosion(
      ServerLevel level, Entity source, @Nullable LivingEntity attacker, @Nullable Vec3 facingDirection
   ) {
      return presentExplosionEffects(level, source, attacker, SHAHED_PROFILE, facingDirection, null);
   }

   public static void finishShahedExplosion(
      ServerLevel level, Entity source, @Nullable LivingEntity attacker, @Nullable Vec3 facingDirection, DroneExplosionEffects.ImpactPresentation presentation
   ) {
      applyExplosionDamage(level, source, attacker, presentation, SHAHED_PROFILE, facingDirection);
   }

   public static void afterGeran5Explosion(
      ServerLevel level, Entity source, @Nullable LivingEntity attacker, @Nullable Vec3 facingDirection, @Nullable Vec3 explicitNormal
   ) {
      applyExplosionEffects(level, source, attacker, GERAN5_PROFILE, facingDirection, explicitNormal);
   }

   public static void afterFlamingoExplosion(ServerLevel level, Entity source, @Nullable LivingEntity attacker, @Nullable Vec3 facingDirection) {
      afterFlamingoExplosion(level, source, attacker, facingDirection, null);
   }

   public static void afterFlamingoExplosion(
      ServerLevel level, Entity source, @Nullable LivingEntity attacker, @Nullable Vec3 facingDirection, @Nullable Vec3 explicitNormal
   ) {
      applyExplosionEffects(level, source, attacker, FLAMINGO_PROFILE, facingDirection, explicitNormal);
   }

   public static void applyDirectImpactVehicleDamage(ServerLevel level, Entity source, @Nullable LivingEntity attacker, Entity target) {
      applyDirectImpactVehicleDamage(level, source, attacker, target, 4500.0F);
   }

   public static void applyDirectImpactVehicleDamage(ServerLevel level, Entity source, @Nullable LivingEntity attacker, Entity target, float damage) {
      if (isMtsVehicle(target)) {
         MtsVehicleCompat.damageDirectImpact(source, attacker, target);
      } else if (isSuperbWarfareVehicle(target)) {
         target.hurt(superbWarfareExplosionDamageSource(level, source, attacker), damage);
      }
   }

   public static void applyFlamingoVehicleDemolition(ServerLevel level, Entity source, @Nullable LivingEntity attacker, Entity target) {
      applyDirectImpactVehicleDamage(level, source, attacker, target, 4500.0F);
   }

   private static void applyExplosionEffects(
      ServerLevel level, Entity source, @Nullable LivingEntity attacker, DroneExplosionEffects.BlastProfile profile, @Nullable Vec3 impactDirection
   ) {
      applyExplosionEffects(level, source, attacker, profile, impactDirection, null);
   }

   private static void applyExplosionEffects(
      ServerLevel level,
      Entity source,
      @Nullable LivingEntity attacker,
      DroneExplosionEffects.BlastProfile profile,
      @Nullable Vec3 impactDirection,
      @Nullable Vec3 explicitNormal
   ) {
      DroneExplosionEffects.ImpactPresentation presentation = presentExplosionEffects(level, source, attacker, profile, impactDirection, explicitNormal);
      applyExplosionDamage(level, source, attacker, presentation, profile, impactDirection);
   }

   private static DroneExplosionEffects.ImpactPresentation presentExplosionEffects(
      ServerLevel level,
      Entity source,
      @Nullable LivingEntity attacker,
      DroneExplosionEffects.BlastProfile profile,
      @Nullable Vec3 impactDirection,
      @Nullable Vec3 explicitNormal
   ) {
      Vec3 origin = source.position();
      Vec3 normal = explicitNormal != null
         ? (explicitNormal.lengthSqr() > 1.0E-4 ? explicitNormal.normalize() : Vec3.ZERO)
         : resolveImpactNormal(level, origin, impactDirection);
      byte matType = resolveMaterialType(level, origin);
      DroneExplosionPacket packet = new DroneExplosionPacket(
         origin.x,
         origin.y,
         origin.z,
         (float)normal.x,
         (float)normal.y,
         (float)normal.z,
         profile.explosionType(),
         matType,
         profile.power(),
         impactDirection != null && impactDirection.lengthSqr() > 1.0E-6 ? (float)impactDirection.normalize().x : 0.0F,
         impactDirection != null && impactDirection.lengthSqr() > 1.0E-6 ? (float)impactDirection.normalize().y : 0.0F,
         impactDirection != null && impactDirection.lengthSqr() > 1.0E-6 ? (float)impactDirection.normalize().z : 0.0F
      );
      FullfudNetwork.getChannel()
         .send(
            PacketDistributor.NEAR
               .with(
                  () -> new TargetPoint(origin.x, origin.y, origin.z, presentationPacketRadius(profile.explosionType()), level.dimension())
               ),
            packet
         );
      ServerPlayer resolvedPilot = null;
      if (attacker instanceof ServerPlayer serverPlayer) {
         resolvedPilot = serverPlayer;
      } else if (source instanceof FpvDroneEntity drone && drone.getControllerId() != null && level.getServer() != null) {
         resolvedPilot = level.getServer().getPlayerList().getPlayer(drone.getControllerId());
      }

      if (resolvedPilot != null) {
         ServerPlayer pilot = resolvedPilot;
         double distSq = pilot.distanceToSqr(origin.x, origin.y, origin.z);
         double packetRadius = presentationPacketRadius(profile.explosionType());
         if (pilot.level().dimension() == level.dimension() && distSq > packetRadius * packetRadius) {
            FullfudNetwork.getChannel().send(PacketDistributor.PLAYER.with(() -> pilot), packet);
         }
      }

      return new DroneExplosionEffects.ImpactPresentation(origin, normal);
   }

   public static Map<Class<? extends Entity>, Float> warheadPowers() {
      return Map.of(
         FpvDroneEntity.class,
         FPV_PROFILE.power(),
         Rpg26RocketEntity.class,
         RPG26_PROFILE.power(),
         ShahedDroneEntity.class,
         SHAHED_PROFILE.power(),
         Shahed238DroneEntity.class,
         SHAHED_PROFILE.power(),
         Geran5Entity.class,
         GERAN5_PROFILE.power(),
         Fp5FlamingoEntity.class,
         FLAMINGO_PROFILE.power()
      );
   }

   public static double presentationPacketRadius(byte explosionType) {
      return explosionType == 3 ? 1200.0 : (explosionType != 2 && explosionType != 4 ? 512.0 : 800.0);
   }

   private static void applyExplosionDamage(
      ServerLevel level,
      Entity source,
      @Nullable LivingEntity attacker,
      DroneExplosionEffects.ImpactPresentation presentation,
      DroneExplosionEffects.BlastProfile profile,
      @Nullable Vec3 impactDirection
   ) {
      LivingEntity damageOwner = DroneDamagePermissions.resolveAttacker(source, attacker);
      applyWarbornBlastDamage(level, source, damageOwner, presentation.origin(), presentation.normal(), profile);
      applySuperbWarfareExplosionDamage(level, source, damageOwner, presentation.origin(), profile);
      if (ModList.get().isLoaded("mts")) {
         MtsVehicleCompat.damageBlast(level, source, damageOwner, presentation.origin(), presentation.normal(), profile.explosionType());
      }

      spawnShrapnel(level, source, damageOwner, presentation.origin(), profile, impactDirection);
      breakTerrain(level, source, presentation.origin(), profile.power(),
         profile.explosionType()==DroneExplosionPacket.TYPE_SHAHED || profile.explosionType()==DroneExplosionPacket.TYPE_FLAMINGO);
   }

   private static void breakTerrain(ServerLevel level, Entity source, Vec3 origin, float power, boolean ignite) {
      if (!(power <= 0.0F) && !ExplosionControl.isExplosionBlockDamageDisabled(level)) {
         Explosion explosion = new Explosion(
            level,
            source,
            null,
            null,
            origin.x,
            origin.y,
            origin.z,
            power,
            ignite,
            level.getGameRules().getBoolean(GameRules.RULE_TNT_EXPLOSION_DROP_DECAY) ? BlockInteraction.DESTROY_WITH_DECAY : BlockInteraction.DESTROY
         );
         DroneExplosionLimiter.markTerrainOnly(explosion);
         explosion.explode();
         explosion.finalizeExplosion(false);
      }
   }

   public static byte resolveMaterialType(ServerLevel level, Vec3 origin) {
      BlockPos pos = BlockPos.containing(origin);
      if (!level.getFluidState(pos).is(FluidTags.WATER) && !level.getFluidState(pos.below()).is(FluidTags.WATER)) {
         BlockState state = level.getBlockState(pos).isAir() ? level.getBlockState(pos.below()) : level.getBlockState(pos);
         if (state.is(BlockTags.SAND)) {
            return 2;
         } else if (state.is(BlockTags.BASE_STONE_OVERWORLD)
            || state.is(BlockTags.STONE_ORE_REPLACEABLES)
            || state.is(Blocks.GRAVEL)
            || state.is(Blocks.COBBLESTONE)) {
            return 3;
         } else if (state.is(BlockTags.PLANKS) || state.is(BlockTags.LOGS)) {
            return 5;
         } else {
            return (byte)(!state.is(BlockTags.DIRT) && !state.is(Blocks.GRASS_BLOCK) ? 0 : 1);
         }
      } else {
         return 4;
      }
   }

   public static Vec3 resolveImpactNormal(ServerLevel level, Vec3 origin, @Nullable Vec3 velocity) {
      if (velocity != null && velocity.lengthSqr() > 1.0E-4) {
         Vec3 rayDir = velocity.normalize();
         Vec3 rayStart = origin.subtract(rayDir.scale(0.5));
         Vec3 rayEnd = origin.add(rayDir.scale(1.5));
         HitResult hit = level.clip(new ClipContext(rayStart, rayEnd, Block.COLLIDER, Fluid.ANY, null));
         if (hit instanceof BlockHitResult blockHit && hit.getType() != Type.MISS) {
            Direction dir = blockHit.getDirection();
            return new Vec3(dir.getStepX(), dir.getStepY(), dir.getStepZ());
         }
      }

      Vec3 groundRayEnd = origin.subtract(0.0, 1.5, 0.0);
      HitResult groundHit = level.clip(new ClipContext(origin, groundRayEnd, Block.COLLIDER, Fluid.ANY, null));
      if (groundHit instanceof BlockHitResult blockHit && groundHit.getType() != Type.MISS) {
         Direction dir = blockHit.getDirection();
         return new Vec3(dir.getStepX(), dir.getStepY(), dir.getStepZ());
      } else {
         return Vec3.ZERO;
      }
   }

   private static void applyWarbornBlastDamage(
      ServerLevel level, Entity source, @Nullable LivingEntity attacker, Vec3 origin, Vec3 normal, DroneExplosionEffects.BlastProfile profile
   ) {
      float maxRadius = profile.personMaxRadius();
      Vec3 explosionOrigin = origin.add(normal.scale(0.2));
      AABB explosionArea = new AABB(
         explosionOrigin.x - maxRadius,
         explosionOrigin.y - maxRadius,
         explosionOrigin.z - maxRadius,
         explosionOrigin.x + maxRadius,
         explosionOrigin.y + maxRadius,
         explosionOrigin.z + maxRadius
      );
      List<Entity> entities = new ArrayList<>(level.getEntities(source, explosionArea));
      DamageSource damageSource = level.damageSources().explosion(source, (Entity)(attacker != null ? attacker : source));

      for (Entity target : entities) {
         if (DroneDamagePermissions.canDamage(target, DroneDamagePermissions.ownerId(source, attacker))
            && target != source
            && !target.isSpectator()
            && !isSuperbWarfareVehicle(target)
            && !isMtsVehicle(target)
            && !isMtsOccupantProtected(target)
            && (!(source instanceof Rpg26RocketEntity) || !IvfVehicleCompat.takesRocket(target))) {
            Vec3 center = target.getBoundingBox().getCenter();
            double distance = center.distanceTo(explosionOrigin);
            if (!(distance > maxRadius) && hasWarbornLineOfSight(level, source, explosionOrigin, target, center)) {
               float damage = profile.personDamage(distance);
               if (!(damage < 1.0F)) {
                  int previousInvulnerableTime = target.invulnerableTime;
                  target.invulnerableTime = 0;
                  if (!target.hurt(damageSource, damage)) {
                     target.invulnerableTime = previousInvulnerableTime;
                  }
               }
            }
         }
      }
   }

   private static void applySuperbWarfareExplosionDamage(
      ServerLevel level, Entity source, @Nullable LivingEntity attacker, Vec3 origin, DroneExplosionEffects.BlastProfile profile
   ) {
      float radius = Math.max(5.0F, profile.blastLethalRadius());
      float diameter = radius * 2.0F;
      AABB area = new AABB(
         origin.x - diameter - 1.0,
         origin.y - diameter - 1.0,
         origin.z - diameter - 1.0,
         origin.x + diameter + 1.0,
         origin.y + diameter + 1.0,
         origin.z + diameter + 1.0
      );
      DamageSource damageSource = superbWarfareExplosionDamageSource(level, source, attacker);
      List<Entity> vehicles = level.getEntities(source, area, DroneExplosionEffects::isSuperbWarfareVehicle);
      float baseDamage = 80.0F * profile.power();

      for (Entity vehicle : vehicles) {
         double distanceRatio = Math.sqrt(vehicle.distanceToSqr(origin)) / diameter;
         if (!(distanceRatio > 1.0)) {
            double seenPercent = Mth.clamp(Explosion.getSeenPercent(origin, vehicle), 0.01, 1.0);
            double damagePercent = (1.0 - distanceRatio) * seenPercent;
            float damage = (float)((damagePercent * damagePercent + damagePercent) / 2.0 * baseDamage);
            if (!(damage <= 0.0F)) {
               vehicle.hurt(damageSource, damage);
            }
         }
      }
   }

   private static void spawnShrapnel(
      ServerLevel level,
      Entity source,
      @Nullable LivingEntity attacker,
      Vec3 origin,
      DroneExplosionEffects.BlastProfile profile,
      @Nullable Vec3 impactDirection
   ) {
      Vec3 forwardDirection = impactDirection != null && impactDirection.lengthSqr() > 1.0E-6 ? impactDirection.normalize() : null;
      int spawnCount = ExplosionShrapnelEntity.allowedSpawnCount(level, profile.shrapnelCount());
      Vec3 safeSpawnPosition = origin;

      for (int i = 0; i < spawnCount; i++) {
         Vec3 direction = switch (profile.shrapnelPattern()) {
            case FORWARD_CONE -> forwardDirection != null
               ? resolveForwardConeDirection(forwardDirection, profile.coneHalfAngleDeg(), level)
               : randomSphericalDirection(level);
            case SPHERICAL -> randomSphericalDirection(level);
            case HORIZONTAL_RING -> randomHorizontalDirection(level);
         };
         if (i % 8 == 0) {
            safeSpawnPosition = resolveShrapnelSpawnPosition(level, origin, direction);
         }

         ExplosionShrapnelEntity shrapnel = new ExplosionShrapnelEntity(
            (EntityType<? extends ExplosionShrapnelEntity>)FullfudRegistries.EXPLOSION_SHRAPNEL_ENTITY.get(),
            safeSpawnPosition.x,
            safeSpawnPosition.y,
            safeSpawnPosition.z,
            level
         );
         shrapnel.setOwner((Entity)(attacker != null ? attacker : source));
         shrapnel.setDamageOwner(DroneDamagePermissions.ownerId(source, attacker));
         RemotePlayerProtection.copyHazardTag(shrapnel, source);
         shrapnel.setDamage(profile.shrapnelDamage());
         shrapnel.setMaxRange(profile.shrapnelRange());
         shrapnel.setStartPos(safeSpawnPosition);
         shrapnel.shoot(direction.x, direction.y, direction.z, Math.max(0.4F, profile.shrapnelSpeedCap()), 5.0F);
         level.addFreshEntity(shrapnel);
      }
   }

   private static Vec3 resolveShrapnelSpawnPosition(ServerLevel level, Vec3 origin, Vec3 direction) {
      Vec3 base = origin.add(0.0, 0.65, 0.0);
      Vec3 normalizedDirection = direction.lengthSqr() > 1.0E-6 ? direction.normalize() : new Vec3(0.0, 1.0, 0.0);

      for (double verticalOffset : SHRAPNEL_VERTICAL_SPAWN_OFFSETS) {
         Vec3 liftedBase = base.add(0.0, verticalOffset, 0.0);
         if (isClearShrapnelSpawnPosition(level, liftedBase)) {
            return liftedBase;
         }

         for (double forwardOffset : SHRAPNEL_FORWARD_SPAWN_OFFSETS) {
            Vec3 candidate = liftedBase.add(normalizedDirection.scale(forwardOffset));
            if (isClearShrapnelSpawnPosition(level, candidate)) {
               return candidate;
            }
         }
      }

      return base;
   }

   private static boolean isClearShrapnelSpawnPosition(ServerLevel level, Vec3 position) {
      AABB bounds = new AABB(
         position.x - 0.08,
         position.y - 0.08,
         position.z - 0.08,
         position.x + 0.08,
         position.y + 0.08,
         position.z + 0.08
      );
      return level.noCollision(bounds);
   }

   private static Vec3 randomHorizontalDirection(ServerLevel level) {
      double theta = (Math.PI * 2) * level.random.nextDouble();
      double horizontalX = Math.cos(theta);
      double horizontalZ = Math.sin(theta);
      double vertical = (level.random.nextDouble() - 0.5) * 0.7;
      return new Vec3(horizontalX, vertical, horizontalZ).normalize();
   }

   private static Vec3 randomSphericalDirection(ServerLevel level) {
      double u = level.random.nextDouble();
      double v = level.random.nextDouble();
      double theta = (Math.PI * 2) * u;
      double phi = Math.acos(2.0 * v - 1.0);
      double dx = Math.sin(phi) * Math.cos(theta);
      double dy = Math.sin(phi) * Math.sin(theta);
      double dz = Math.cos(phi);
      return new Vec3(dx, dy, dz).normalize();
   }

   private static Vec3 randomDirectionInCone(Vec3 forward, float coneHalfAngleDeg, ServerLevel level) {
      Vec3 normalizedForward = forward.normalize();
      Vec3 referenceUp = Math.abs(normalizedForward.y) > 0.98 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
      Vec3 basisRight = normalizedForward.cross(referenceUp).normalize();
      Vec3 basisUp = basisRight.cross(normalizedForward).normalize();
      double coneHalfAngleRad = Math.toRadians(coneHalfAngleDeg);
      double azimuth = (Math.PI * 2) * level.random.nextDouble();
      double cosTheta = Mth.lerp(level.random.nextDouble(), Math.cos(coneHalfAngleRad), 1.0);
      double sinTheta = Math.sqrt(Math.max(0.0, 1.0 - cosTheta * cosTheta));
      Vec3 lateral = basisRight.scale(Math.cos(azimuth)).add(basisUp.scale(Math.sin(azimuth)));
      return normalizedForward.scale(cosTheta).add(lateral.scale(sinTheta)).normalize();
   }

   private static Vec3 resolveForwardConeDirection(Vec3 forward, float coneHalfAngleDeg, ServerLevel level) {
      Vec3 normalizedForward = forward.normalize();
      if (normalizedForward.y < -0.9) {
         Vec3 horizontalBias = new Vec3(normalizedForward.x, 0.0, normalizedForward.z);
         return horizontalBias.lengthSqr() > 1.0E-6
            ? randomDirectionInCone(horizontalBias.normalize().add(0.0, -0.18, 0.0).normalize(), coneHalfAngleDeg, level)
            : randomHorizontalDirection(level);
      } else {
         return randomDirectionInCone(normalizedForward, coneHalfAngleDeg, level);
      }
   }

   private static DamageSource superbWarfareExplosionDamageSource(ServerLevel level, Entity directEntity, @Nullable LivingEntity attacker) {
      return SuperbWarfareCompat.explosionDamageSource(level, directEntity, (Entity)(attacker != null ? attacker : directEntity));
   }

   private static boolean hasWarbornLineOfSight(ServerLevel level, Entity source, Vec3 explosionOrigin, Entity target, Vec3 center) {
      Vec3[] targetPoints;
      if (target instanceof LivingEntity living) {
         Vec3 basePos = living.position();
         targetPoints = new Vec3[]{basePos.add(0.0, 0.1, 0.0), center, basePos.add(0.0, living.getBbHeight(), 0.0)};
      } else {
         targetPoints = new Vec3[]{center};
      }

      for (Vec3 targetPoint : targetPoints) {
         ClipContext clipContext = new ClipContext(explosionOrigin, targetPoint, Block.COLLIDER, Fluid.NONE, source);
         HitResult hit = level.clip(clipContext);
         if (hit.getType() == Type.MISS) {
            return true;
         }

         if (hit instanceof BlockHitResult blockHit && blockHit.getLocation().distanceToSqr(targetPoint) < 0.35) {
            return true;
         }
      }

      return false;
   }

   public static boolean isSuperbWarfareVehicle(Entity entity) {
      return SuperbWarfareCompat.isVehicle(entity);
   }

   public static boolean isMtsVehicle(@Nullable Entity entity) {
      return ModList.get().isLoaded("mts") && MtsVehicleCompat.isVehicle(entity);
   }

   private static boolean isMtsOccupantProtected(Entity entity) {
      return entity instanceof LivingEntity && ModList.get().isLoaded("mts") && MtsVehicleCompat.isOccupantProtected(entity);
   }

   private record BlastProfile(
      byte explosionType,
      float power,
      int shrapnelCount,
      float shrapnelDamage,
      double shrapnelRange,
      float blastLethalRadius,
      float blastMaxRadius,
      float shrapnelSpeedCap,
      DroneExplosionEffects.ShrapnelPattern shrapnelPattern,
      float coneHalfAngleDeg,
      float warheadKg
   ) {
      private float personLethalRadius() {
         return (float)(2.0 * Math.cbrt(this.warheadKg));
      }

      private float personDamage(double distance) {
         double lethal = this.personLethalRadius();
         return (float)(60.0 * Math.min(1.0, lethal / Math.max(0.001, distance) * (lethal / Math.max(0.001, distance))));
      }

      private float personMaxRadius() {
         return (float)(this.personLethalRadius() * Math.sqrt(60.0));
      }
   }

   public record ImpactPresentation(Vec3 origin, Vec3 normal) {
   }

   private static enum ShrapnelPattern {
      SPHERICAL,
      HORIZONTAL_RING,
      FORWARD_CONE;
   }
}
