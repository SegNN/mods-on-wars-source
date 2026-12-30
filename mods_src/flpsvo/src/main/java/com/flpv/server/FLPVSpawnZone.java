package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.entity.FLPVTerminalEntity;
import com.flpv.ivf.IvfFleet;
import com.flpv.network.FLPVAreaNoticeS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.server.combat.PvPManager;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.level.BlockEvent.BlockToolModificationEvent;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.event.level.BlockEvent.FluidPlaceBlockEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.level.ExplosionEvent.Start;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVSpawnZone {
   private static final String DEFAULT_ID = "spawn";
   private static final Map<UUID, Long> TOLD = new ConcurrentHashMap<>();
   private static volatile Set<String> HOT = Set.of();
   private static final Set<UUID> IN_NEUTRAL = ConcurrentHashMap.newKeySet();
   public static final String NEUTRAL_TITLE = "НЕЙТРАЛЬНАЯ ЗОНА";
   private static final Int2ObjectOpenHashMap<double[]> ZONE_THIS_TICK = new Int2ObjectOpenHashMap();
   private static final Map<UUID, Boolean> IN_ZONE = new ConcurrentHashMap<>();

   private FLPVSpawnZone() {
   }

   public static boolean inZone(Level var0, double var1, double var3, double var5) {
      return var0 != null && !var0.isClientSide && FLPVZones.hasSpawnZone() ? FLPVZones.spawnZoneAt(FLPVZones.dimension(var0), var1, var3, var5) != null : false;
   }

   public static boolean inZone(Level var0, BlockPos var1) {
      return inZone(var0, var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5);
   }

   public static boolean inZone(Entity var0) {
      return var0 != null && inZone(var0.level(), var0.getX(), var0.getY(), var0.getZ());
   }

   private static boolean inHidingZone(Entity var0) {
      return var0 != null && var0.level() != null && !var0.level().isClientSide && FLPVZones.hasSpawnZone()
         ? FLPVZones.hidingZoneAt(FLPVZones.dimension(var0.level()), var0.getX(), var0.getY(), var0.getZ())
         : false;
   }

   private static boolean builder(Entity var0) {
      return var0 instanceof Player var1 && var1.hasPermissions(2) && var1.isCreative();
   }

   private static boolean npc(Entity var0) {
      return var0 instanceof FLPVDummyEntity || var0 instanceof FLPVTerminalEntity;
   }

   private static boolean protectedVictim(Entity var0) {
      return (var0 instanceof Player || npc(var0)) && FLPVAreas.factoryAt(var0)
         ? true
         : (var0 instanceof Player || npc(var0)) && inZone(var0) && !exposed(var0);
   }

   public static boolean neutralAt(Level var0, double var1, double var3, double var5) {
      if (var0 != null && !var0.isClientSide && FLPVZones.hasSpawnZone()) {
         Zone var7 = FLPVZones.spawnZoneAt(FLPVZones.dimension(var0), var1, var3, var5);
         return var7 != null && "neutral".equals(var7.side);
      } else {
         return false;
      }
   }

   public static boolean exposed(Entity var0) {
      if (var0 == null || !neutralAt(var0.level(), var0.getX(), var0.getY(), var0.getZ())) {
         return false;
      } else if (var0 instanceof Player var1) {
         if (hot(var1)) {
            return true;
         } else {
            Entity var2 = var1.getVehicle();
            return var2 != null && !(var2 instanceof Player) || PvPManager.isInCombat(var1.getUUID());
         }
      } else {
         return !(var0 instanceof LivingEntity) && !(var0 instanceof ItemEntity);
      }
   }

   public static boolean hot(Entity var0) {
      if (HOT.isEmpty()) {
         return false;
      } else {
         Zone var1 = FLPVZones.spawnZoneAt(FLPVZones.dimension(var0.level()), var0.getX(), var0.getY(), var0.getZ());
         return var1 != null && HOT.contains(var1.id);
      }
   }

   private static void refreshHot(MinecraftServer var0) {
      double[] var1 = FLPVZones.hasSpawnZone() ? FLPVCapture.activeArea() : null;
      HashSet var2 = new HashSet();
      ArrayList var3 = new ArrayList();
      if (var1 != null) {
         for (Zone var5 : FLPVZones.all()) {
            if (var5.type == ZoneType.SPAWN
               && "neutral".equals(var5.side)
               && (var5.dimension == null || "minecraft:overworld".equals(var5.dimension))
               && var5.minX <= var1[2] + 1.0
               && var5.maxX >= var1[0] - 1.0
               && var5.minZ <= var1[3] + 1.0
               && var5.maxZ >= var1[1] - 1.0) {
               var2.add(var5.id);
               var3.add(var5.name != null && !var5.name.isBlank() ? var5.name : var5.id);
            }
         }
      }

      if (!var2.equals(HOT)) {
         boolean var7 = !HOT.isEmpty();
         HOT = Set.copyOf(var2);
         IN_NEUTRAL.clear();
         FLPVCapture.Active var8 = FLPVCapture.active();
         String var6 = !var2.isEmpty()
            ? "§6[Захват] §fНейтральная зона «"
               + String.join("», «", var3)
               + "» касается квадрата захвата §e"
               + (var8 == null ? "" : var8.cell)
               + "§f: §cPvP в ней включён§f, пока квадрат активен."
            : (var7 ? "§6[Захват] §fКвадрат захвата больше не касается нейтральной зоны: защита от PvP в ней снова действует." : null);
         if (var6 != null && var0 != null) {
            var0.getPlayerList().broadcastSystemMessage(Component.literal(var6), false);
         }
      }
   }

   public static boolean protectsBlock(Level var0, BlockPos var1, Entity var2) {
      return var0 != null && !var0.isClientSide && !builder(var2) ? inZone(var0, var1) : false;
   }

   private static void tell(Player var0, String var1) {
      if (var0 instanceof ServerPlayer var2) {
         long var3 = System.currentTimeMillis();
         Long var5 = TOLD.get(var2.getUUID());
         if (var5 == null || var3 - var5 >= 1500L) {
            TOLD.put(var2.getUUID(), var3);
            var2.displayClientMessage(Component.literal("§c[Спавн] " + var1), true);
         }
      }
   }

   @SubscribeEvent
   public static void started(ServerStartedEvent var0) {
      IvfFleet.installSafeZoneGate(
         var0x -> inZone(var0x) && !neutralAt(var0x.level(), var0x.getX(), var0x.getY(), var0x.getZ()) || FLPVAreas.factoryAt(var0x)
      );
   }

   @SubscribeEvent
   public static void neutralTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && var0.getServer().getTickCount() % 10 == 0) {
         if (var0.getServer().getTickCount() % 100 == 0) {
            refreshHot(var0.getServer());
         }

         if (!FLPVZones.hasSpawnZone()) {
            IN_NEUTRAL.clear();
         } else {
            for (ServerPlayer var2 : var0.getServer().getPlayerList().getPlayers()) {
               Zone var3 = FLPVZones.spawnZoneAt(FLPVZones.dimension(var2.level()), var2.getX(), var2.getY(), var2.getZ());
               boolean var4 = var3 != null && "neutral".equals(var3.side);
               if (var4 && IN_NEUTRAL.add(var2.getUUID())) {
                  String var5 = var3.name != null && !var3.name.isBlank() && !var3.name.equalsIgnoreCase("НЕЙТРАЛЬНАЯ ЗОНА")
                     ? var3.name.toUpperCase(Locale.ROOT)
                     : "";
                  if (hot(var2)) {
                     var5 = "РЯДОМ ЗАХВАТ: PVP ВКЛЮЧЁН";
                  } else if (exposed(var2)) {
                     var5 = var2.getVehicle() != null ? "В ТЕХНИКЕ УРОН ПРОХОДИТ" : "ВЫ В БОЮ: УРОН ПРОХОДИТ";
                  }

                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2), new FLPVAreaNoticeS2CPacket(1, 4, -1, 0, 0, var5));
               } else if (!var4) {
                  IN_NEUTRAL.remove(var2.getUUID());
               }
            }
         }
      }
   }

   private static boolean cancelDamage(Entity var0, DamageSource var1) {
      if (var0 == null || var0.level().isClientSide) {
         return false;
      } else if (var1 != null && var1.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         return false;
      } else if (protectedVictim(var0)) {
         return true;
      } else {
         Entity var2 = var1 == null ? null : var1.getEntity();
         return var0 instanceof Player && var2 instanceof Player && !builder(var2) && FLPVAreas.factoryAt(var2)
            ? true
            : var0 instanceof Player && var2 instanceof Player && !builder(var2) && inZone(var2) && !exposed(var2);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void attack(LivingAttackEvent var0) {
      if (cancelDamage(var0.getEntity(), var0.getSource())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hurt(LivingHurtEvent var0) {
      if (cancelDamage(var0.getEntity(), var0.getSource())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void gun(Pre var0) {
      Entity var1 = var0.getHurtEntity();
      if (var1 != null && !var1.level().isClientSide) {
         if (protectedVictim(var1)) {
            var0.setCanceled(true);
         } else {
            LivingEntity var2 = var0.getAttacker();
            if (var1 instanceof Player && var2 instanceof Player && !builder(var2) && inZone(var2) && !exposed(var2)) {
               var0.setCanceled(true);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void explosionStart(Start var0) {
      Vec3 var1 = var0.getExplosion().getPosition();
      if (inZone(var0.getLevel(), var1.x, var1.y, var1.z) && !neutralAt(var0.getLevel(), var1.x, var1.y, var1.z)) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void explosionDetonate(Detonate var0) {
      Level var1 = var0.getLevel();
      if (!var1.isClientSide && FLPVZones.hasSpawnZone()) {
         var0.getAffectedBlocks().removeIf(var1x -> inZone(var1, var1x));
         var0.getAffectedEntities().removeIf(var0x -> inZone(var0x) && !exposed(var0x));
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void breakBlock(BreakEvent var0) {
      if (var0.getLevel() instanceof Level var1 && protectsBlock(var1, var0.getPos(), var0.getPlayer())) {
         var0.setCanceled(true);
         tell(var0.getPlayer(), "здесь нельзя ломать блоки");
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void placeBlock(EntityPlaceEvent var0) {
      if (var0.getLevel() instanceof Level var1 && protectsBlock(var1, var0.getPos(), var0.getEntity())) {
         var0.setCanceled(true);
         if (var0.getEntity() instanceof Player var4) {
            tell(var4, "здесь нельзя ставить блоки");
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void fluid(FluidPlaceBlockEvent var0) {
      if (var0.getLevel() instanceof Level var1 && inZone(var1, var0.getPos())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void tool(BlockToolModificationEvent var0) {
      if (var0.getLevel() instanceof Level var1 && protectsBlock(var1, var0.getPos(), var0.getPlayer())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void leftClickBlock(LeftClickBlock var0) {
      if (protectsBlock(var0.getLevel(), var0.getPos(), var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void rightClickBlock(RightClickBlock var0) {
      ItemStack var1 = var0.getItemStack();
      if (!var1.isEmpty()) {
         Item var2 = var1.getItem();
         boolean var3 = var2 instanceof BlockItem || var2 instanceof BucketItem || var2 instanceof FlintAndSteelItem || var2 instanceof FireChargeItem;
         if (var3 && protectsBlock(var0.getLevel(), var0.getPos().relative(var0.getFace() == null ? Direction.UP : var0.getFace()), var0.getEntity())) {
            var0.setUseItem(Result.DENY);
            tell(var0.getEntity(), "здесь нельзя ставить блоки и лить жидкости");
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void attackDecor(AttackEntityEvent var0) {
      Entity var1 = var0.getTarget();
      if (!npc(var1) && !builder(var0.getEntity())) {
         if ((var1 instanceof HangingEntity || var1 instanceof ArmorStand || var1 instanceof AbstractMinecart || var1 instanceof Boat) && inZone(var1)) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useDecor(EntityInteract var0) {
      Entity var1 = var0.getTarget();
      if (!npc(var1) && !builder(var0.getEntity())) {
         if ((var1 instanceof HangingEntity || var1 instanceof ArmorStand) && inZone(var1)) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hostileMob(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide && var0.getEntity() instanceof Enemy && !(var0.getEntity() instanceof Player)) {
         if (inZone(var0.getEntity())) {
            var0.setCanceled(true);
         }
      }
   }

   public static boolean sendNewcomer(ServerPlayer var0) {
      FLPVSpawns.NewcomerSpawn var1 = FLPVSpawns.getNewcomerSpawn();
      if (var1 != null && !var0.hasPermissions(2) && FLPVOnboarding.usesSpawnPoint(var0)) {
         FLPVOnboarding.teleportToSpawn(var0);
         if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
            FLPVOnboarding.releaseAtSpawn(var0);
         } else {
            FLPVServerEvents.lockSpectator(var0.getUUID(), var0.getX(), var0.getY(), var0.getZ());
            FLPVOnboarding.noteArrival(var0);
         }

         return true;
      } else {
         return false;
      }
   }

   static Vec3 spreadSpot(ServerLevel var0, FLPVSpawns.NewcomerSpawn var1, ServerPlayer var2) {
      Vec3 var3 = new Vec3(var1.x(), var1.y(), var1.z());

      for (int var4 = 0; var4 <= 40; var4++) {
         double var5 = var4 == 0 ? 0.0 : 0.9 * Math.sqrt(var4);
         double var7 = var4 * 2.399963;
         double var9 = var1.x() + Math.cos(var7) * var5;
         double var11 = var1.z() + Math.sin(var7) * var5;
         if (!crowded(var0, var2, var9, var1.y(), var11) && (var4 <= 0 || standable(var0, var9, var1.y(), var11))) {
            return new Vec3(var9, var1.y(), var11);
         }
      }

      return var3;
   }

   public static boolean hidesPlayer(Entity var0, ServerPlayer var1) {
      if (!(var0 instanceof ServerPlayer var2 && var2 != var1 && FLPVZones.hasSpawnZone())) {
         return false;
      } else {
         return inZoneThisTick(var2) && inZoneThisTick(var1) ? !var1.hasPermissions(2) || !var1.isCreative() && !var1.isSpectator() : false;
      }
   }

   private static boolean inZoneThisTick(ServerPlayer var0) {
      if (var0.server != null && var0.server.isSameThread()) {
         double var1 = var0.server.getTickCount();
         double[] var3 = (double[])ZONE_THIS_TICK.get(var0.getId());
         if (var3 != null
            && var3[0] == var1
            && var3[1] == var0.getX()
            && var3[2] == var0.getY()
            && var3[3] == var0.getZ()
            && var0.level().dimension().location().hashCode() == (int)var3[5]) {
            return var3[4] != 0.0;
         } else {
            boolean var4 = inHidingZone(var0);
            if (ZONE_THIS_TICK.size() > 4096) {
               ZONE_THIS_TICK.clear();
            }

            ZONE_THIS_TICK.put(
               var0.getId(),
               new double[]{var1, var0.getX(), var0.getY(), var0.getZ(), var4 ? 1.0 : 0.0, var0.level().dimension().location().hashCode()}
            );
            return var4;
         }
      } else {
         return inHidingZone(var0);
      }
   }

   @SubscribeEvent
   public static void retrack(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null && var1.getTickCount() % 10 == 0) {
            if (!FLPVZones.hasSpawnZone()) {
               IN_ZONE.clear();
            } else {
               for (ServerPlayer var3 : var1.getPlayerList().getPlayers()) {
                  boolean var4 = inHidingZone(var3);
                  Boolean var5 = IN_ZONE.put(var3.getUUID(), var4);
                  if (var5 != null && var5 != var4) {
                     try {
                        var3.serverLevel().getChunkSource().move(var3);
                     } catch (Throwable var7) {
                        FLPV.LOGGER.debug("spawn zone retrack failed", var7);
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void forgetZone(PlayerLoggedOutEvent var0) {
      IN_ZONE.remove(var0.getEntity().getUUID());
   }

   private static boolean crowded(ServerLevel var0, ServerPlayer var1, double var2, double var4, double var6) {
      for (ServerPlayer var9 : var0.players()) {
         if (var9 != var1) {
            double var10 = var9.getX() - var2;
            double var12 = var9.getZ() - var6;
            if (var10 * var10 + var12 * var12 < 0.81 && Math.abs(var9.getY() - var4) < 2.0) {
               return true;
            }
         }
      }

      return false;
   }

   private static boolean standable(ServerLevel var0, double var1, double var3, double var5) {
      BlockPos var7 = BlockPos.containing(var1, var3, var5);
      return !var0.getBlockState(var7.below()).getCollisionShape(var0, var7.below()).isEmpty()
         && var0.getBlockState(var7).getCollisionShape(var0, var7).isEmpty()
         && var0.getBlockState(var7.above()).getCollisionShape(var0, var7.above()).isEmpty();
   }

   private static boolean op(CommandSourceStack var0) {
      return var0.hasPermission(2);
   }

   private static void ok(CommandSourceStack var0, String var1) {
      var0.sendSuccess(() -> Component.literal("§a[Спавн] " + var1), true);
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Спавн] " + var1));
      return 0;
   }

   private static int createZone(CommandSourceStack var0, String var1, double var2, double var4, double var6, double var8) {
      ServerLevel var10 = var0.getLevel();
      String var11 = var1 == null ? "spawn" : var1;
      Zone var12 = FLPVZones.get(var11);
      if (var12 != null && var12.type != ZoneType.SPAWN) {
         return fail(var0, "зона «" + var11 + "» уже есть и это не зона спавна (/fp zone delete " + var11 + ")");
      } else {
         Zone var13 = FLPVZones.create(
            var11, ZoneType.SPAWN, var10.dimension().location().toString(), var2, var10.getMinBuildHeight(), var4, var6, var10.getMaxBuildHeight(), var8, var11
         );
         ok(
            var0,
            "зона спавна «"
               + var11
               + "»: x "
               + (int)var13.minX
               + ".."
               + (int)var13.maxX
               + ", z "
               + (int)var13.minZ
               + ".."
               + (int)var13.maxZ
               + " (на всю высоту). Внутри нет урона, PvP, взрывов и разрушения блоков."
         );
         return 1;
      }
   }

   private static int createNeutral(CommandSourceStack var0, String var1, double var2, double var4, double var6, double var8) {
      ServerLevel var10 = var0.getLevel();
      Zone var11 = FLPVZones.get(var1);
      if (var11 == null || var11.type == ZoneType.SPAWN && "neutral".equals(var11.side)) {
         Zone var12 = FLPVZones.create(
            var1, ZoneType.SPAWN, var10.dimension().location().toString(), var2, var10.getMinBuildHeight(), var4, var6, var10.getMaxBuildHeight(), var8, "НЕЙТРАЛЬНАЯ ЗОНА"
         );
         var12.side = "neutral";
         FLPVZones.save();
         ok(
            var0,
            "нейтральная зона «"
               + var1
               + "»: x "
               + (int)var12.minX
               + ".."
               + (int)var12.maxX
               + ", z "
               + (int)var12.minZ
               + ".."
               + (int)var12.maxZ
               + " (на всю высоту). Нет урона, PvP, взрывов, блоки не ломаются и не ставятся; игроки видят друг друга. Подпись на карте: /fp neutralzone name "
               + var1
               + " <текст>."
         );
         return 1;
      } else {
         return fail(var0, "зона «" + var1 + "» уже есть (/fp zone delete " + var1 + ")");
      }
   }

   private static int neutralTitle(CommandSourceStack var0, String var1, String var2) {
      Zone var3 = FLPVZones.get(var1);
      if (var3 != null && "neutral".equals(var3.side)) {
         var3.name = var2.length() > 40 ? var2.substring(0, 40) : var2;
         FLPVZones.save();
         ok(var0, "подпись зоны «" + var1 + "»: " + var3.name);
         return 1;
      } else {
         return fail(var0, "нейтральной зоны «" + var1 + "» нет");
      }
   }

   private static int newspawnHere(CommandSourceStack var0) {
      if (!var0.isPlayer()) {
         return fail(var0, "из консоли укажите координаты: /fp spawnzone setspawn <x> <y> <z>");
      } else {
         ServerPlayer var1 = var0.getPlayer();
         return newspawnSet(
            var0, var1.getX(), var1.getY(), var1.getZ(), var1.getYRot(), var1.getXRot(), var1.level().dimension().location().toString()
         );
      }
   }

   private static int newspawnSet(CommandSourceStack var0, double var1, double var3, double var5, float var7, float var8, String var9) {
      FLPVSpawns.setNewcomerSpawn(new FLPVSpawns.NewcomerSpawn(var1, var3, var5, var7, var8, var9));
      ok(
         var0,
         String.format(
            Locale.ROOT,
            "точка спавна: %.1f %.1f %.1f (взгляд %.0f°). Здесь появляются в режиме приключения все без стороны и АДМ (вход и смерть) и те, кто ещё оформляется у вербовщика; /fp newspawn apply - перенести тех, кто онлайн.",
            var1,
            var3,
            var5,
            var7
         )
      );
      ServerLevel var10 = var0.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(var9)));
      if (var10 != null && !inZone(var10, var1, var3 + 0.5, var5)) {
         var0.sendSuccess(
            () -> Component.literal(
               "§e[Спавн] Точка не в зоне спавна: без зоны (/fp spawnzone here <радиус>) здесь можно получить урон, и игроков без стороны ничто не держит у вербовщика."
            ),
            false
         );
      }

      return 1;
   }

   private static int newspawnApply(CommandSourceStack var0) {
      if (FLPVSpawns.getNewcomerSpawn() == null) {
         return fail(var0, "место новичков не задано: /fp newspawn here");
      } else {
         int var1 = 0;

         for (ServerPlayer var3 : var0.getServer().getPlayerList().getPlayers()) {
            if (sendNewcomer(var3)) {
               var1++;
            }
         }

         ok(var0, "перенесено игроков без стороны: " + var1);
         return var1;
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                 "spawnzone"
                              )
                              .requires(FLPVSpawnZone::op))
                           .then(
                              Commands.literal("here")
                                 .then(
                                    ((RequiredArgumentBuilder)Commands.argument("radius", IntegerArgumentType.integer(2, 2000))
                                          .executes(
                                             var0x -> zoneHere((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "radius"), null)
                                          ))
                                       .then(
                                          Commands.argument("id", StringArgumentType.word())
                                             .executes(
                                                var0x -> zoneHere(
                                                   (CommandSourceStack)var0x.getSource(),
                                                   IntegerArgumentType.getInteger(var0x, "radius"),
                                                   StringArgumentType.getString(var0x, "id")
                                                )
                                             )
                                       )
                                 )
                           ))
                        .then(FLPVSelection.pos1("/fp spawnzone pos2 [id]")))
                     .then(
                        FLPVSelection.pos2(
                           "/fp spawnzone",
                           "id",
                           List.of("spawn"),
                           false,
                           (var0x, var1, var2, var3) -> createZone(
                              var0x,
                              var3,
                              Math.min(var1.getX(), var2.getX()),
                              Math.min(var1.getZ(), var2.getZ()),
                              Math.max(var1.getX(), var2.getX()) + 1,
                              Math.max(var1.getZ(), var2.getZ()) + 1
                           )
                        )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("remove").executes(var0x -> zoneRemove((CommandSourceStack)var0x.getSource(), null)))
                        .then(
                           Commands.argument("id", StringArgumentType.word())
                              .executes(var0x -> zoneRemove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id")))
                        )
                  ))
               .then(Commands.literal("list").executes(var0x -> zoneList((CommandSourceStack)var0x.getSource()))))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("setspawn").executes(var0x -> newspawnHere((CommandSourceStack)var0x.getSource())))
                  .then(
                     Commands.argument("x", DoubleArgumentType.doubleArg())
                        .then(
                           Commands.argument("y", DoubleArgumentType.doubleArg())
                              .then(
                                 ((RequiredArgumentBuilder)Commands.argument("z", DoubleArgumentType.doubleArg())
                                       .executes(
                                          var0x -> newspawnSet(
                                             (CommandSourceStack)var0x.getSource(),
                                             DoubleArgumentType.getDouble(var0x, "x"),
                                             DoubleArgumentType.getDouble(var0x, "y"),
                                             DoubleArgumentType.getDouble(var0x, "z"),
                                             0.0F,
                                             0.0F,
                                             ((CommandSourceStack)var0x.getSource()).getLevel().dimension().location().toString()
                                          )
                                       ))
                                    .then(
                                       Commands.argument("yaw", FloatArgumentType.floatArg(-180.0F, 360.0F))
                                          .executes(
                                             var0x -> newspawnSet(
                                                (CommandSourceStack)var0x.getSource(),
                                                DoubleArgumentType.getDouble(var0x, "x"),
                                                DoubleArgumentType.getDouble(var0x, "y"),
                                                DoubleArgumentType.getDouble(var0x, "z"),
                                                FloatArgumentType.getFloat(var0x, "yaw"),
                                                0.0F,
                                                ((CommandSourceStack)var0x.getSource()).getLevel().dimension().location().toString()
                                             )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "neutralzone"
                           )
                           .requires(FLPVSpawnZone::op))
                        .then(FLPVSelection.pos1("/fp neutralzone pos2 <id>")))
                     .then(
                        FLPVSelection.pos2(
                           "/fp neutralzone",
                           "id",
                           List.of("talks"),
                           true,
                           (var0x, var1, var2, var3) -> createNeutral(
                              var0x,
                              var3,
                              Math.min(var1.getX(), var2.getX()),
                              Math.min(var1.getZ(), var2.getZ()),
                              Math.max(var1.getX(), var2.getX()) + 1,
                              Math.max(var1.getZ(), var2.getZ()) + 1
                           )
                        )
                     ))
                  .then(
                     Commands.literal("name")
                        .then(
                           Commands.argument("id", StringArgumentType.word())
                              .then(
                                 Commands.argument("title", StringArgumentType.greedyString())
                                    .executes(
                                       var0x -> neutralTitle(
                                          (CommandSourceStack)var0x.getSource(),
                                          StringArgumentType.getString(var0x, "id"),
                                          StringArgumentType.getString(var0x, "title")
                                       )
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("remove")
                     .then(
                        Commands.argument("id", StringArgumentType.word())
                           .executes(var0x -> zoneRemove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id")))
                     )
               ))
            .then(Commands.literal("list").executes(var0x -> zoneList((CommandSourceStack)var0x.getSource())))
      );
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                 "newspawn"
                              )
                              .requires(FLPVSpawnZone::op))
                           .then(Commands.literal("here").executes(var0x -> newspawnHere((CommandSourceStack)var0x.getSource()))))
                        .then(
                           Commands.literal("set")
                              .then(
                                 Commands.argument("x", DoubleArgumentType.doubleArg())
                                    .then(
                                       Commands.argument("y", DoubleArgumentType.doubleArg())
                                          .then(
                                             Commands.argument("z", DoubleArgumentType.doubleArg())
                                                .executes(
                                                   var0x -> newspawnSet(
                                                      (CommandSourceStack)var0x.getSource(),
                                                      DoubleArgumentType.getDouble(var0x, "x"),
                                                      DoubleArgumentType.getDouble(var0x, "y"),
                                                      DoubleArgumentType.getDouble(var0x, "z"),
                                                      0.0F,
                                                      0.0F,
                                                      ((CommandSourceStack)var0x.getSource()).getLevel().dimension().location().toString()
                                                   )
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("info")
                           .executes(
                              var0x -> {
                                 FLPVSpawns.NewcomerSpawn var1 = FLPVSpawns.getNewcomerSpawn();
                                 if (var1 == null) {
                                    return fail((CommandSourceStack)var0x.getSource(), "место новичков не задано: /fp newspawn here");
                                 } else {
                                    ok(
                                       (CommandSourceStack)var0x.getSource(),
                                       String.format(Locale.ROOT, "место новичков: %.1f %.1f %.1f (%s)", var1.x(), var1.y(), var1.z(), var1.dimension())
                                    );
                                    return 1;
                                 }
                              }
                           )
                     ))
                  .then(Commands.literal("clear").executes(var0x -> {
                     FLPVSpawns.clearNewcomerSpawn();
                     ok((CommandSourceStack)var0x.getSource(), "место новичков убрано: они снова появляются там, где вошли.");
                     return 1;
                  })))
               .then(
                  Commands.literal("tp")
                     .executes(
                        var0x -> {
                           FLPVSpawns.NewcomerSpawn var1 = FLPVSpawns.getNewcomerSpawn();
                           if (var1 != null && ((CommandSourceStack)var0x.getSource()).isPlayer()) {
                              ServerPlayer var2 = ((CommandSourceStack)var0x.getSource()).getPlayer();
                              ServerLevel var3 = ((CommandSourceStack)var0x.getSource())
                                 .getServer()
                                 .getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(var1.dimension())));
                              var2.teleportTo(var3 == null ? var2.serverLevel() : var3, var1.x(), var1.y(), var1.z(), var1.yaw(), var1.pitch());
                              return 1;
                           } else {
                              return fail((CommandSourceStack)var0x.getSource(), "место новичков не задано или команда не из игры");
                           }
                        }
                     )
               ))
            .then(Commands.literal("apply").executes(var0x -> newspawnApply((CommandSourceStack)var0x.getSource())))
      );
   }

   private static int zoneHere(CommandSourceStack var0, int var1, String var2) {
      if (!var0.isPlayer()) {
         return fail(var0, "из консоли: /fp spawnzone pos1 <x y z>, pos2 <x y z>");
      } else {
         ServerPlayer var3 = var0.getPlayer();
         return createZone(var0, var2, var3.getX() - var1, var3.getZ() - var1, var3.getX() + var1, var3.getZ() + var1);
      }
   }

   private static int zoneRemove(CommandSourceStack var0, String var1) {
      String var2 = var1 == null ? "spawn" : var1;
      Zone var3 = FLPVZones.get(var2);
      if (var3 != null && var3.type == ZoneType.SPAWN) {
         FLPVZones.delete(var2);
         ok(var0, "зона спавна «" + var2 + "» убрана.");
         return 1;
      } else {
         return fail(var0, "зоны спавна «" + var2 + "» нет");
      }
   }

   private static int zoneList(CommandSourceStack var0) {
      List<Zone> var1 = FLPVZones.all().stream().filter(var0x -> var0x.type == ZoneType.SPAWN).toList();
      if (var1.isEmpty()) {
         return fail(var0, "зон спавна нет: /fp spawnzone here <радиус>");
      } else {
         for (Zone var3 : var1) {
            var0.sendSuccess(
               () -> Component.literal(
                  "§e"
                     + var3.id
                     + " §7x "
                     + (int)var3.minX
                     + ".."
                     + (int)var3.maxX
                     + ", z "
                     + (int)var3.minZ
                     + ".."
                     + (int)var3.maxZ
                     + " §7("
                     + var3.dimension
                     + ")"
               ),
               false
            );
         }

         return var1.size();
      }
   }
}
