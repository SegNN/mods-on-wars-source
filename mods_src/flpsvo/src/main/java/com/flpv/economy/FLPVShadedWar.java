package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.industry.FLPVDroneBlast;
import com.flpv.industry.FLPVIndustry;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVZones;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVShadedWar {
   private static final Map<String, FLPVShadedWar.Kind> KINDS = Map.of(
      "FpvDroneEntity",
      FLPVShadedWar.Kind.FPV,
      "ShahedDroneEntity",
      FLPVShadedWar.Kind.SHAHED,
      "Shahed238DroneEntity",
      FLPVShadedWar.Kind.SHAHED,
      "Geran5Entity",
      FLPVShadedWar.Kind.SHAHED,
      "Fp5FlamingoEntity",
      FLPVShadedWar.Kind.MISSILE
   );
   private static final long SHOT_MS = 3000L;
   private static final double BLAST_REACH = 13.0;
   private static final float FPV_SHRAPNEL_MAX = 20.5F;
   private static final Map<UUID, FLPVShadedWar.Shot> SHOT = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVShadedWar.Hit> PERSON_HITS = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVShadedWar.Hit> VEHICLE_HITS = new ConcurrentHashMap<>();
   static final Map<UUID, long[]> VP_HOUR = new ConcurrentHashMap<>();
   private static final Map<String, Optional<Method>> METHODS = new ConcurrentHashMap<>();
   private static final Map<String, Optional<Field>> FIELDS = new ConcurrentHashMap<>();
   private static final String SHADED_WAR_ID = "fullfud";

   public static boolean tankFire(DamageSource var0) {
      return var0 == null ? false : isTracked(var0.getDirectEntity()) || isTracked(var0.getEntity() == null ? null : var0.getEntity().getRootVehicle());
   }

   private static boolean isTracked(Entity var0) {
      for (Class var1 = var0 == null ? null : var0.getClass(); var1 != null && var1 != Object.class; var1 = var1.getSuperclass()) {
         if (var1.getName().equals("ivf.forge.vehicle.Bmp2Entity")) {
            return true;
         }
      }

      return false;
   }

   private FLPVShadedWar() {
   }

   public static void resetForTests() {
      SHOT.clear();
      PERSON_HITS.clear();
      VEHICLE_HITS.clear();
      VP_HOUR.clear();
   }

   public static FLPVShadedWar.Kind kindOf(Entity var0) {
      return var0 == null ? null : KINDS.get(var0.getClass().getSimpleName());
   }

   private static Method method(Entity var0, String var1) {
      return METHODS.computeIfAbsent(var0.getClass().getName() + "#" + var1, var2 -> {
         try {
            return Optional.of(var0.getClass().getMethod(var1));
         } catch (RuntimeException | ReflectiveOperationException var4) {
            return Optional.empty();
         }
      }).orElse(null);
   }

   private static Object call(Entity var0, String var1) {
      try {
         Method var2 = method(var0, var1);
         return var2 == null ? null : var2.invoke(var0);
      } catch (RuntimeException | ReflectiveOperationException var3) {
         return null;
      }
   }

   private static Object field(Entity var0, String var1) {
      try {
         Optional var2 = FIELDS.computeIfAbsent(var0.getClass().getName() + "#" + var1, var2x -> {
            for (Class var3x = var0.getClass(); var3x != null && var3x != Entity.class; var3x = var3x.getSuperclass()) {
               try {
                  Field var4 = var3x.getDeclaredField(var1);
                  var4.setAccessible(true);
                  return Optional.of(var4);
               } catch (RuntimeException | ReflectiveOperationException var5) {
               }
            }

            return Optional.empty();
         });
         return var2.isPresent() ? ((Field)var2.get()).get(var0) : null;
      } catch (RuntimeException | ReflectiveOperationException var3) {
         return null;
      }
   }

   public static UUID ownerOf(Entity var0) {
      return call(var0, "getOwnerUUID") instanceof Optional var3 && var3.isPresent() && var3.get() instanceof UUID var2 ? var2 : null;
   }

   public static boolean isRpgRocket(Entity var0) {
      return var0 != null && "Rpg26RocketEntity".equals(var0.getClass().getSimpleName());
   }

   public static UUID rocketOperator(Entity var0) {
      if (var0 instanceof Projectile var1) {
         Entity var2 = var1.getOwner();
         if (var2 instanceof ServerPlayer var3) {
            return var3.getUUID();
         }

         if (var2 != null && kindOf(var2) != null) {
            return operatorOf(var2);
         }
      }

      return null;
   }

   public static UUID operatorOf(Entity var0) {
      return call(var0, "getControllerId") instanceof UUID var2 ? var2 : ownerOf(var0);
   }

   private static boolean armed(Entity var0) {
      return !(call(var0, "isArmed") instanceof Boolean var2 && !var2);
   }

   private static void sweep(Map<UUID, FLPVShadedWar.Hit> var0, long var1) {
      if (var0.size() >= 256) {
         long var3 = System.currentTimeMillis();
         var0.values().removeIf(var4 -> var3 - var4.at() > var1);
      }
   }

   private static long windowMs() {
      return Math.max(10, FLPVUnitPerks.config().sbFpvWindowSeconds) * 1000L;
   }

   public static void noteShot(Entity var0, ServerPlayer var1) {
      if (var0 != null && var1 != null && kindOf(var0) != null) {
         long var2 = System.currentTimeMillis();
         SHOT.put(var0.getUUID(), new FLPVShadedWar.Shot(var1.getUUID(), var2));
         if (SHOT.size() > 256) {
            SHOT.values().removeIf(var2x -> var2 - var2x.at() > 3000L);
         }
      }
   }

   @SubscribeEvent
   public static void onGunHit(Pre var0) {
      try {
         if (kindOf(var0.getHurtEntity()) != null && var0.getAttacker() instanceof ServerPlayer var1) {
            noteShot(var0.getHurtEntity(), var1);
         }
      } catch (Throwable var3) {
      }
   }

   @SubscribeEvent
   public static void onProjectile(ProjectileImpactEvent var0) {
      try {
         if (var0.getProjectile().level().isClientSide()) {
            return;
         }

         if (var0.getRayTraceResult() instanceof EntityHitResult var1
            && kindOf(var1.getEntity()) != null
            && var0.getProjectile().getOwner() instanceof ServerPlayer var2) {
            noteShot(var1.getEntity(), var2);
         }
      } catch (Throwable var4) {
      }
   }

   @SubscribeEvent
   public static void onServerStarting(ServerStartingEvent var0) {
      stripDroneRecipes(var0.getServer());
   }

   @SubscribeEvent
   public static void onDatapackSync(OnDatapackSyncEvent var0) {
      if (var0.getPlayer() == null) {
         stripDroneRecipes(var0.getPlayerList().getServer());
      }
   }

   public static int stripDroneRecipes(MinecraftServer var0) {
      try {
         if (var0 != null && !FLPVDroneBlast.config().droneCrafting) {
            RecipeManager var1 = var0.getRecipeManager();
            ArrayList var2 = new ArrayList();
            int var3 = 0;

            for (Recipe var5 : var1.getRecipes()) {
               if (isDroneRecipe(var5, var0.registryAccess())) {
                  var3++;
               } else {
                  var2.add(var5);
               }
            }

            if (var3 > 0) {
               var1.replaceRecipes(var2);
               FLPV.LOGGER.info("FrontPole: {} crafting recipes of Shaded War taken out (drones are bought here; drone_blasts.json droneCrafting)", var3);
            }

            return var3;
         } else {
            return 0;
         }
      } catch (RuntimeException var6) {
         FLPV.LOGGER.warn("FrontPole: the Shaded War recipes could not be taken out: {}", var6.toString());
         return 0;
      }
   }

   static boolean isDroneRecipe(Recipe<?> var0, RegistryAccess var1) {
      if (var0.getId() != null && "fullfud".equals(var0.getId().getNamespace())) {
         return true;
      } else {
         try {
            ItemStack var2 = var0.getResultItem(var1);
            ResourceLocation var3 = var2 != null && !var2.isEmpty() ? ForgeRegistries.ITEMS.getKey(var2.getItem()) : null;
            return var3 != null && "fullfud".equals(var3.getNamespace());
         } catch (RuntimeException var4) {
            return false;
         }
      }
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent var0) {
      try {
         Entity var1 = var0.getEntity();
         if (!(var0.getLevel() instanceof ServerLevel var2 && var1 != null && var1.isRemoved())) {
            return;
         }

         RemovalReason var8 = var1.getRemovalReason();
         if (var8 != RemovalReason.DISCARDED && var8 != RemovalReason.KILLED) {
            return;
         }

         if (isRpgRocket(var1)) {
            UUID var9 = rocketOperator(var1);
            if (var9 != null) {
               markVehicles(var2, var1.position(), var9);
            }

            return;
         }

         FLPVShadedWar.Kind var4 = kindOf(var1);
         if (var4 == null) {
            return;
         }

         FLPVShadedWar.Shot var5 = SHOT.remove(var1.getUUID());
         if (var5 != null && System.currentTimeMillis() - var5.at() <= 3000L) {
            droneShotDown(var2, var1, var5.shooter());
         }

         if (var4 == FLPVShadedWar.Kind.FPV && armed(var1)) {
            UUID var6 = operatorOf(var1);
            if (var6 != null) {
               markVehicles(var2, var1.position(), var6);
            }
         }
      } catch (Throwable var7) {
      }
   }

   public static String placeOf(ServerLevel var0, Vec3 var1) {
      if (var0 != null && var1 != null) {
         String var2 = var0.dimension().location().toString();
         if (FLPVSpawnZone.inZone(var0, var1.x, var1.y, var1.z)) {
            return "неприкосновенной зоной";
         } else if (FLPVIndustry.zoneAround(var2, var1.x, var1.y, var1.z, 16.0)) {
            return "промзоной";
         } else if (FLPVAreas.sideAt(var2, var1.x, var1.y, var1.z).isPlayable()) {
            return "базой";
         } else {
            for (Zone var4 : FLPVZones.all()) {
               if ((var4.type == ZoneType.BASE || var4.type == ZoneType.FACTORY || var4.type == ZoneType.SPAWN)
                  && var4.contains(var2, var1.x, var1.y, var1.z)) {
                  return var4.type == ZoneType.FACTORY ? "промзоной" : (var4.type == ZoneType.SPAWN ? "неприкосновенной зоной" : "базой");
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public static int droneShotDown(ServerLevel var0, Entity var1, UUID var2) {
      FLPVUnitPerks.Config var3 = FLPVUnitPerks.config();
      FLPVShadedWar.Kind var4 = kindOf(var1);
      if (var3.enabled && var4 != null && var2 != null && var0.getServer() != null) {
         ServerPlayer var5 = var0.getServer().getPlayerList().getPlayer(var2);
         if (var5 != null && FLPVFines.inMilitaryPolice(var5)) {
            FLPVTeam var6 = FLPVTeams.teamOf(var5);
            UUID var7 = ownerOf(var1);
            if (var7 != null && FLPVTeams.teamOf(var7) == var6) {
               return 0;
            } else {
               String var8 = placeOf(var0, var1.position());
               if (var8 == null) {
                  return 0;
               } else {
                  int var9 = switch (var4) {
                     case FPV -> var3.vpDroneFpv;
                     case SHAHED -> var3.vpDroneShahed;
                     case MISSILE -> var3.vpDroneMissile;
                  };
                  if (var9 <= 0) {
                     return 0;
                  } else {
                     long var10 = System.currentTimeMillis();
                     long[] var12 = VP_HOUR.computeIfAbsent(var2, var2x -> new long[]{var10, 0L});
                     synchronized (var12) {
                        if (var10 - var12[0] > 3600000L) {
                           var12[0] = var10;
                           var12[1] = 0L;
                        }

                        if (var12[1] + var9 > var3.vpDroneHourlyCap) {
                           return 0;
                        }

                        var12[1] += var9;
                     }

                     int var13 = FLPVJobIncome.money(var9);
                     FLPVPayDay.addUnitBonus(var2, 3, var13);
                     var5.displayClientMessage(Component.literal("§6[Военная полиция] §a+" + var13 + " $ к PAY DAY §7(сбит: " + var4.label + " над " + var8 + ")"), true);
                     return var9;
                  }
               }
            }
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   private static UUID shrapnelOperator(DamageSource var0, Entity var1) {
      if (!(field(var1, "damage") instanceof Float var3 && !(var3 > 20.5F))) {
         return null;
      } else if (var0.getEntity() instanceof ServerPlayer var8) {
         return var8.getUUID();
      } else if (var1 instanceof Projectile var4 && var4.getOwner() instanceof ServerPlayer var10) {
         return var10.getUUID();
      } else {
         return field(var1, "damageOwner") instanceof UUID var7 ? var7 : null;
      }
   }

   public static UUID fpvOperator(DamageSource var0) {
      if (var0 == null) {
         return null;
      } else {
         Entity var1 = var0.getDirectEntity();
         if (kindOf(var1) == FLPVShadedWar.Kind.FPV) {
            UUID var5 = operatorOf(var1);
            return var5 != null ? var5 : (var0.getEntity() instanceof ServerPlayer var6 ? var6.getUUID() : null);
         } else if (var1 != null && "ExplosionShrapnelEntity".equals(var1.getClass().getSimpleName())) {
            return shrapnelOperator(var0, var1);
         } else if (isRpgRocket(var1)) {
            UUID var2 = rocketOperator(var1);
            return var2 != null ? var2 : (var0.getEntity() instanceof ServerPlayer var3 ? var3.getUUID() : null);
         } else {
            return null;
         }
      }
   }

   public static void noteFpvHit(UUID var0, UUID var1) {
      if (var0 != null && var1 != null && !var0.equals(var1)) {
         PERSON_HITS.put(var0, new FLPVShadedWar.Hit(var1, System.currentTimeMillis()));
         sweep(PERSON_HITS, windowMs());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onHurt(LivingHurtEvent var0) {
      try {
         if (!(var0.getEntity() instanceof ServerPlayer var1 && !(var0.getAmount() <= 0.0F))) {
            return;
         }

         UUID var4 = fpvOperator(var0.getSource());
         if (var4 != null) {
            noteFpvHit(var1.getUUID(), var4);
         }
      } catch (Throwable var3) {
      }
   }

   public static int onPersonKilled(ServerPlayer var0, ServerPlayer var1) {
      if (var0 != null && var1 != null) {
         FLPVShadedWar.Hit var2 = PERSON_HITS.remove(var1.getUUID());
         FLPVUnitPerks.Config var3 = FLPVUnitPerks.config();
         if (var2 == null || !var3.enabled || var3.sbFpvKillPerson <= 0 || !var2.operator().equals(var0.getUUID())) {
            return 0;
         } else if (System.currentTimeMillis() - var2.at() <= windowMs() && FLPVUnitPerks.isUnit(var0.getUUID(), FLPVRanks.Subdivision.SB)) {
            FLPVUnitPerks.payNow(var0, var3.sbFpvKillPerson, "FPV: убит боец");
            return var3.sbFpvKillPerson;
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   private static UUID vehicleKey(Entity var0) {
      try {
         if (IvfFleet.isIvfVehicle(var0)) {
            return var0.getUUID();
         }
      } catch (Throwable var4) {
      }

      try {
         if (FLPVServerEvents.getMtsVehicleFromEntity(var0) instanceof EntityVehicleF_Physics var1) {
            return var1.uniqueUUID;
         }
      } catch (Throwable var3) {
      }

      return null;
   }

   public static void markVehicles(ServerLevel var0, Vec3 var1, UUID var2) {
      if (var0 != null && var1 != null && var2 != null) {
         long var3 = System.currentTimeMillis();

         for (Entity var6 : var0.getEntities((Entity)null, new AABB(var1, var1).inflate(13.0), var0x -> !var0x.isRemoved())) {
            UUID var7 = vehicleKey(var6);
            if (var7 != null) {
               VEHICLE_HITS.put(var7, new FLPVShadedWar.Hit(var2, var3));
            }
         }

         sweep(VEHICLE_HITS, windowMs());
      }
   }

   public static int onVehicleDestroyed(ServerPlayer var0, UUID var1) {
      if (var0 != null && var1 != null) {
         FLPVShadedWar.Hit var2 = VEHICLE_HITS.remove(var1);
         FLPVUnitPerks.Config var3 = FLPVUnitPerks.config();
         if (var2 == null || !var3.enabled || var3.sbFpvKillVehicle <= 0 || !var2.operator().equals(var0.getUUID())) {
            return 0;
         } else if (System.currentTimeMillis() - var2.at() <= windowMs() && FLPVUnitPerks.isUnit(var0.getUUID(), FLPVRanks.Subdivision.SB)) {
            FLPVUnitPerks.payNow(var0, var3.sbFpvKillVehicle, "FPV: уничтожена техника врага");
            return var3.sbFpvKillVehicle;
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   private record Hit(UUID operator, long at) {
   }

   public static enum Kind {
      FPV("FPV"),
      SHAHED("Шахед"),
      MISSILE("ракета");

      public final String label;

      private Kind(String var3) {
         this.label = var3;
      }
   }

   private record Shot(UUID shooter, long at) {
   }
}
