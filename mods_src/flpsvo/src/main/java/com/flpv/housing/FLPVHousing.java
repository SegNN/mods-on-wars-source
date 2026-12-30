package com.flpv.housing;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.industry.FLPVIndustry;
import com.flpv.item.FLPVPickaxeItem;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.org.FLPVPmcZones;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVMapRollback;
import com.flpv.server.FLPVPoi;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVBlastZones;
import com.flpv.server.combat.FLPVCarryLimits;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.Unpooled;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongPredicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangeGameModeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityMultiPlaceEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.event.level.BlockEvent.FluidPlaceBlockEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.level.PistonEvent.PistonMoveType;
import net.minecraftforge.event.level.PistonEvent.Pre;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVHousing {
   public static final String APP = "home";
   public static final int C_OPEN = 1;
   public static final int C_MAP = 2;
   public static final int C_RENT = 3;
   public static final int C_EXTEND = 4;
   public static final int C_TRUST = 5;
   public static final int C_TRANSFER = 6;
   public static final int C_ANSWER = 7;
   public static final int C_BUY = 8;
   public static final int C_CLAIM = 9;
   public static final int C_CANCEL = 10;
   public static final int S_STATE = 1;
   public static final int S_MAP = 2;
   public static final int S_RESULT = 3;
   public static final int S_BUILD = 4;
   public static final int LEVEL_NONE = 0;
   public static final int LEVEL_BUILD = 1;
   public static final int LEVEL_USE = 2;
   public static final int LEVEL_FULL = 3;
   public static final int CH_NO = 0;
   public static final int CH_FREE = 1;
   public static final int CH_TAKEN = 2;
   public static final int CH_MINE = 3;
   public static final int CH_GUEST = 4;
   public static final int MAP_W = 17;
   public static final int MAP_H = 11;
   public static final int MAP_REACH = 100;
   private static final Map<String, Map<Long, FLPVHousing.Apt>> APTS = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVHousing.Apt> BY_OWNER = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVHousing.Offer> OFFERS = new ConcurrentHashMap<>();
   private static final Map<UUID, List<String>> DELIVERIES = new ConcurrentHashMap<>();
   private static final List<FLPVHousing.Clear> CLEARS = new ArrayList<>();
   private static final Set<UUID> GRANTED = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, Long> LAST_BUY = new ConcurrentHashMap<>();
   private static volatile boolean loaded;
   private static boolean dirty;
   public static long testShiftMs;
   public static final int NPC_ZONE_CHUNKS = 100;
   private static final int MAP_PORTION = 1024;
   private static final long MAP_KEEP_MS = 600000L;
   public static final int S_PLOTS = 5;
   private static volatile int plotsRev = 1;
   private static int plotsSent;

   private FLPVHousing() {
   }

   public static long now() {
      return System.currentTimeMillis() + testShiftMs;
   }

   private static Path file() {
      return FLPVJson.dir().resolve("housing_data.json");
   }

   private static void ensureLoaded() {
      if (!loaded) {
         synchronized (FLPVHousing.class) {
            if (!loaded) {
               APTS.clear();
               BY_OWNER.clear();
               DELIVERIES.clear();
               CLEARS.clear();
               FLPVHousing.Store var1 = FLPVJson.read(file(), FLPVHousing.Store.class);
               if (var1 != null) {
                  if (var1.apts != null) {
                     for (FLPVHousing.Apt var3 : var1.apts) {
                        if (var3 != null && var3.owner != null && var3.dim != null) {
                           if (var3.trust == null) {
                              var3.trust = new LinkedHashMap<>();
                           }

                           if (var3.names == null) {
                              var3.names = new HashMap<>();
                           }

                           index(var3);
                        }
                     }
                  }

                  if (var1.clears != null) {
                     for (FLPVHousing.Clear var10 : var1.clears) {
                        if (var10 != null && var10.pos != null && (var10.pos.length != 0 || var10.map != null)) {
                           if (var10.pos.length > 0) {
                              var10.cx = BlockPos.getX(var10.pos[0]) >> 4;
                              var10.cz = BlockPos.getZ(var10.pos[0]) >> 4;
                           }

                           CLEARS.add(var10);
                        }
                     }
                  }

                  if (var1.deliveries != null) {
                     for (Entry var11 : var1.deliveries.entrySet()) {
                        try {
                           if (var11.getValue() != null && !((List)var11.getValue()).isEmpty()) {
                              DELIVERIES.put(UUID.fromString((String)var11.getKey()), new ArrayList<>((Collection<? extends String>)var11.getValue()));
                           }
                        } catch (IllegalArgumentException var6) {
                        }
                     }
                  }
               }

               loaded = true;
            }
         }
      }
   }

   private static void index(FLPVHousing.Apt var0) {
      APTS.computeIfAbsent(var0.dim, var0x -> new ConcurrentHashMap<>()).put(var0.chunkKey(), var0);
      BY_OWNER.put(var0.ownerId(), var0);
      plotsChanged();
   }

   private static void unindex(FLPVHousing.Apt var0) {
      Map var1 = APTS.get(var0.dim);
      if (var1 != null) {
         var1.remove(var0.chunkKey(), var0);
      }

      BY_OWNER.remove(var0.ownerId(), var0);
      plotsChanged();
   }

   public static synchronized void save() {
      ensureLoaded();
      FLPVHousing.Store var0 = new FLPVHousing.Store();

      for (Map<Long, FLPVHousing.Apt> var2 : APTS.values()) {
         for (FLPVHousing.Apt var4 : var2.values()) {
            Set<Long> var5 = var4.placedSet();
            var4.placed = new long[var5.size()];
            int var6 = 0;

            for (long var8 : var5) {
               var4.placed[var6++] = var8;
            }

            var0.apts.add(var4);
         }
      }

      var0.clears.addAll(CLEARS);

      for (Entry var11 : DELIVERIES.entrySet()) {
         if (!((List)var11.getValue()).isEmpty()) {
            var0.deliveries.put(((UUID)var11.getKey()).toString(), new ArrayList<>((Collection<? extends String>)var11.getValue()));
         }
      }

      FLPVJson.write(file(), var0, false);
      dirty = false;
   }

   private static void markDirty() {
      dirty = true;
   }

   public static String dimOf(Level var0) {
      return var0.dimension().location().toString();
   }

   public static FLPVHousing.Apt at(String var0, int var1, int var2) {
      ensureLoaded();
      Map var3 = APTS.get(var0);
      return var3 == null ? null : (FLPVHousing.Apt)var3.get(ChunkPos.asLong(var1, var2));
   }

   public static FLPVHousing.Apt at(Level var0, BlockPos var1) {
      if (var0 != null && var1 != null) {
         ensureLoaded();
         return APTS.isEmpty() ? null : at(dimOf(var0), var1.getX() >> 4, var1.getZ() >> 4);
      } else {
         return null;
      }
   }

   private static FLPVHousing.Apt at(LevelAccessor var0, BlockPos var1) {
      return var0 instanceof Level var2 ? at(var2, var1) : null;
   }

   public static FLPVHousing.Apt ofOwner(UUID var0) {
      ensureLoaded();
      return BY_OWNER.get(var0);
   }

   public static List<FLPVHousing.Apt> all() {
      ensureLoaded();
      ArrayList var0 = new ArrayList();

      for (Map var2 : APTS.values()) {
         var0.addAll(var2.values());
      }

      return var0;
   }

   public static boolean active(FLPVHousing.Apt var0) {
      return var0 != null && now() < var0.paidUntil;
   }

   static long graceMs() {
      return Math.max(0L, (long)FLPVHousingConfig.get().graceHours) * 3600000L;
   }

   public static int levelOf(UUID var0, FLPVHousing.Apt var1) {
      if (var1 != null && var0 != null) {
         if (var1.owner.equals(var0.toString())) {
            return 3;
         } else {
            Integer var2 = var1.trust.get(var0.toString());
            return var2 == null ? 0 : var2;
         }
      } else {
         return 0;
      }
   }

   private static boolean realPlayer(Entity var0) {
      return var0 instanceof ServerPlayer && !(var0 instanceof FakePlayer);
   }

   public static boolean canBuild(Entity var0, FLPVHousing.Apt var1) {
      if (realPlayer(var0) && active(var1)) {
         int var2 = levelOf(var0.getUUID(), var1);
         return var2 == 1 || var2 == 3;
      } else {
         return false;
      }
   }

   public static boolean canUse(Entity var0, FLPVHousing.Apt var1) {
      if (realPlayer(var0) && var1 != null) {
         int var2 = levelOf(var0.getUUID(), var1);
         return var2 == 2 || var2 == 3;
      } else {
         return false;
      }
   }

   public static boolean buildAllowed(Entity var0, LevelAccessor var1, BlockPos var2) {
      FLPVHousing.Apt var3 = at(var1, var2);
      return canBuild(var0, var3) && heightWhy(var1, var3, var2.getY(), false) == null && heightWhy(var1, var3, var2.getY(), true) == null;
   }

   static int baseY(LevelAccessor var0, FLPVHousing.Apt var1) {
      if (var1.baseY == Integer.MIN_VALUE && var0 != null) {
         LevelChunk var2 = var0.getChunkSource().getChunkNow(var1.cx, var1.cz);
         if (var2 != null) {
            if (var0 instanceof ServerLevel var3) {
               settle(var3, var1);
            }

            var1.baseY = var2.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 8, 8);
            markDirty();
         }
      }

      return var1.baseY;
   }

   public static String heightWhy(LevelAccessor var0, FLPVHousing.Apt var1, int var2, boolean var3) {
      if (var1 == null) {
         return null;
      } else {
         int var4 = baseY(var0, var1);
         if (var4 == Integer.MIN_VALUE) {
            return null;
         } else {
            FLPVHousingConfig.Data var5 = FLPVHousingConfig.get();
            if (var3 && var2 > var4 + var5.buildUp) {
               return "Выше " + var5.buildUp + " блоков над землёй строить нельзя.";
            } else {
               return !var3 && var2 < var4 - var5.digDown ? "Глубже " + var5.digDown + " блоков копать нельзя." : null;
            }
         }
      }
   }

   public static boolean blastKeeps(Level var0, BlockPos var1) {
      if (var0 == null || var0.isClientSide) {
         return false;
      } else if (at(var0, var1) != null) {
         return true;
      } else if (FLPVBlastZones.inBase(var0, var1)) {
         return true;
      } else {
         FLPVMapRollback.remember(var0, var1, var0.getBlockState(var1));
         return false;
      }
   }

   public static boolean keepsFromDestroy(Level var0, BlockPos var1, Entity var2) {
      if (var0 != null && !var0.isClientSide) {
         FLPVHousing.Apt var3 = at(var0, var1);
         return var3 == null ? false : !canBuild(var2, var3) && !FLPVServerEvents.canBypassProtection(var2);
      } else {
         return false;
      }
   }

   public static boolean isApartmentChunk(String var0, int var1, int var2) {
      return at(var0, var1, var2) != null;
   }

   public static boolean isPlaced(FLPVHousing.Apt var0, BlockPos var1) {
      return var0 != null && var0.placedSet().contains(var1.asLong());
   }

   private static boolean placedOrPart(FLPVHousing.Apt var0, Level var1, BlockPos var2, BlockState var3) {
      if (isPlaced(var0, var2)) {
         return true;
      } else if (var3.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
         BlockPos var4 = var3.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER ? var2.below() : var2.above();
         return isPlaced(var0, var4);
      } else {
         return var3.getBlock() instanceof BedBlock && var3.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
            ? isPlaced(var0, var2.relative(BedBlock.getConnectedDirection(var3)))
            : false;
      }
   }

   private static void track(FLPVHousing.Apt var0, BlockPos var1) {
      if (var0.placedSet().add(var1.asLong())) {
         markDirty();
      }
   }

   private static void untrack(FLPVHousing.Apt var0, BlockPos var1) {
      if (var0.placedSet().remove(var1.asLong())) {
         markDirty();
      }
   }

   public static void keepPlaced(Level var0, BlockPos var1) {
      if (var0 != null && !var0.isClientSide) {
         FLPVHousing.Apt var2 = at(var0, var1);
         if (var2 != null) {
            track(var2, var1);
         }
      }
   }

   private static boolean remember(FLPVHousing.Apt var0, Level var1) {
      if (var0.map != null) {
         return true;
      } else {
         int var2 = baseY(var1, var0);
         LevelChunk var3 = var2 == Integer.MIN_VALUE ? null : var1.getChunkSource().getChunkNow(var0.cx, var0.cz);
         if (var3 == null) {
            return false;
         } else {
            FLPVHousingConfig.Data var4 = FLPVHousingConfig.get();
            var0.map = FLPVPlotMap.take(var3, var2 - var4.digDown - 2, var2 + var4.buildUp + 12, (var2x, var3x) -> placedOrPart(var0, var1, var2x, var3x));
            save();
            return true;
         }
      }
   }

   private static String mapWhy(Level var0, FLPVHousing.Apt var1, Player var2, BlockPos var3, BlockState var4) {
      if (!FLPVHousingConfig.get().breakMapBlocks && !(var2.getMainHandItem().getItem() instanceof FLPVPickaxeItem)) {
         return "Блоки карты берёт только кирка: она есть у управляющего и торговца.";
      } else if (!var4.hasBlockEntity() && !(var4.getDestroySpeed(var0, var3) < 0.0F)) {
         String var5 = heightWhy(var0, var1, var3.getY(), true);
         if (var5 != null) {
            return var5;
         } else {
            return remember(var1, var0) && var1.map.holds(var3.getY()) ? null : "Здесь копать нельзя.";
         }
      } else {
         return "Этот блок карты снять нельзя.";
      }
   }

   private static void dig(Level var0, FLPVHousing.Apt var1, Player var2, BlockPos var3, BlockState var4) {
      var0.levelEvent(var2, 2001, var3, Block.getId(var4));
      var0.setBlock(var3, var4.getFluidState().createLegacyBlock(), 18);
      ArrayDeque var5 = new ArrayDeque<>(List.of(var3));

      for (int var6 = 256; var6 > 0 && !var5.isEmpty(); var6--) {
         BlockPos var7 = (BlockPos)var5.poll();
         BlockState var8 = var0.getBlockState(var7);

         for (Direction var12 : Direction.values()) {
            BlockPos var13 = var7.relative(var12);
            if (at(var0, var13) == var1 && var1.map.holds(var13.getY())) {
               BlockState var14 = var0.getBlockState(var13);
               if (!var14.isAir() && !var14.hasBlockEntity() && !var14.is(BlockTags.LEAVES)) {
                  BlockState var15 = var14.updateShape(var12.getOpposite(), var8, var0, var13, var7);
                  if (var15 != var14 && (!var15.isAir() || !placedOrPart(var1, var0, var13, var14))) {
                     var0.setBlock(var13, var15, 18);
                     if (var15.isAir()) {
                        var5.add(var13);
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onFalling(EntityJoinLevelEvent var0) {
      if (var0.getEntity() instanceof FallingBlockEntity var1 && !var0.getLevel().isClientSide && !var0.loadedFromDisk()) {
         FLPVHousing.Apt var4 = at(var0.getLevel(), var1.blockPosition());
         if (var4 != null && var4.map != null && var4.map.holds(var1.blockPosition().getY())) {
            if (!isPlaced(var4, var1.blockPosition())) {
               var1.dropItem = false;
            }

            MutableBlockPos var3 = var1.blockPosition().mutable().move(Direction.DOWN);

            while (var4.map.holds(var3.getY()) && FallingBlock.isFree(var0.getLevel().getBlockState(var3))) {
               var3.move(Direction.DOWN);
            }

            if (!var4.map.holds(var3.getY())) {
               var0.setCanceled(true);
            }
         }
      }
   }

   public static boolean fluidStops(Level var0, BlockPos var1, BlockPos var2) {
      if (APTS.isEmpty()) {
         return false;
      } else if (var1.getY() != var2.getY()) {
         FLPVHousing.Apt var3 = at(var0, var2);
         return var3 != null && var3.map != null && var2.getY() < var3.map.y;
      } else {
         return (var1.getX() >> 4 != var2.getX() >> 4 || var1.getZ() >> 4 != var2.getZ() >> 4) && at(var0, var1) != at(var0, var2);
      }
   }

   static String blockedWhy(ServerLevel var0, int var1, int var2, double var3) {
      String var5 = dimOf(var0);
      FLPVHousingConfig.Area var6 = FLPVHousingConfig.areaAt(var5, var1, var2);
      if (var6 == null) {
         return "вне жилой зоны";
      } else if (!var6.isPlot(var1, var2)) {
         return "не сдаётся (не отмечен как участок)";
      } else {
         double[][] var7 = new double[][]{{8.0, 8.0}, {0.5, 0.5}, {15.5, 0.5}, {0.5, 15.5}, {15.5, 15.5}};
         List<Zone> var8 = FLPVIndustry.zonesOf(var5);

         for (double[] var12 : var7) {
            double var13 = (var1 << 4) + var12[0];
            double var15 = (var2 << 4) + var12[1];

            try {
               if (FLPVSpawnZone.inZone(var0, var13, var3, var15)) {
                  return "зона спавна";
               }

               if (FLPVServerEvents.isInAnyBase(var13, var15) || FLPVPmcZones.inAnyBase(var5, var13, var3, var15)) {
                  return "база";
               }

               for (Zone var18 : var8) {
                  if (var18.contains(var5, var13, var3, var15)) {
                     return "промзона";
                  }
               }
            } catch (RuntimeException var19) {
            }
         }

         return null;
      }
   }

   public static String npcSide(FLPVDummyEntity var0) {
      FLPVTeam var1 = FLPVTeam.byId(var0.getFactionId());
      return var1 == FLPVTeam.RED ? "red" : (var1 == FLPVTeam.BLUE ? "blue" : "any");
   }

   public static String servesWhy(FLPVDummyEntity var0, String var1, int var2, int var3) {
      if (var0 == null) {
         return null;
      } else {
         FLPVHousingConfig.Area var4 = FLPVHousingConfig.areaAt(var1, var2, var3);
         if (var4 == null) {
            return null;
         } else {
            String var5 = npcSide(var0);
            String var6 = var4.sideKey();
            if (!var5.equals("any") && !var6.equals("any") && !var5.equals(var6)) {
               return "эту зону обслуживает управляющий другой стороны";
            } else {
               int var7 = var0.blockPosition().getX() >> 4;
               int var8 = var0.blockPosition().getZ() >> 4;
               return Math.abs(var2 - var7) <= 100 && Math.abs(var3 - var8) <= 100 ? null : "участок дальше 100 чанков от управляющего";
            }
         }
      }
   }

   static int chunkState(ServerLevel var0, ServerPlayer var1, FLPVDummyEntity var2, int var3, int var4, double var5) {
      FLPVHousing.Apt var7 = at(dimOf(var0), var3, var4);
      if (var7 != null) {
         if (var7.owner.equals(var1.getUUID().toString())) {
            return 3;
         } else {
            return levelOf(var1.getUUID(), var7) > 0 ? 4 : 2;
         }
      } else {
         return blockedWhy(var0, var3, var4, var5) == null
               && sideWhy(var1, dimOf(var0), var3, var4) == null
               && servesWhy(var2, dimOf(var0), var3, var4) == null
               && nogoWhy(var1, dimOf(var0), var3, var4, var5) == null
            ? 1
            : 0;
      }
   }

   static String nogoWhy(ServerPlayer var0, String var1, int var2, int var3, double var4) {
      if (FLPVServerEvents.canBypassProtection(var0)) {
         return null;
      } else {
         String var6 = FLPVAreas.teamId(FLPVTeams.teamOf(var0));
         double var7 = (var2 << 4) + 8.0;
         double var9 = (var3 << 4) + 8.0;

         for (FLPVAreas.Area var12 : FLPVAreas.allAt(var1, var7, var4, var9)) {
            if (var12.kind() == FLPVAreas.Kind.NOGO && var12.team != null && !var12.team.isEmpty() && !var12.team.equals(var6)) {
               return "непроходимая зона другой стороны";
            }
         }

         return null;
      }
   }

   static String sideWhy(ServerPlayer var0, String var1, int var2, int var3) {
      FLPVHousingConfig.Area var4 = FLPVHousingConfig.areaAt(var1, var2, var3);
      if (var4 != null && !"any".equals(var4.sideKey()) && !FLPVServerEvents.canBypassProtection(var0)) {
         FLPVTeam var5 = FLPVTeams.teamOf(var0);
         String var6 = var5 == FLPVTeam.RED ? "red" : (var5 == FLPVTeam.BLUE ? "blue" : "");
         return var4.sideKey().equals(var6) ? null : "это жилая зона " + ("red".equals(var4.sideKey()) ? "России" : "НАТО");
      } else {
         return null;
      }
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      if (var0.isAlive() && !var0.isSpectator() && FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         sendState(var0, var1);
      }
   }

   private static boolean near(ServerPlayer var0, FLPVDummyEntity var1) {
      double var2 = FLPVHousingConfig.get().npcReach;
      return var1.level() == var0.level() && var1.distanceToSqr(var0) <= var2 * var2;
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (FLPVPacketLimiter.allow(var0, "home", 6.0, 12.0)) {
         int var3 = var2.readInt();
         if (var0.level().getEntity(var3) instanceof FLPVDummyEntity var4 && var4.npcRole() == 12 && var4.isAlive()) {
            if (near(var0, var4) && var0.isAlive() && !var0.isSpectator()) {
               switch (var1) {
                  case 1:
                     sendState(var0, var4);
                     return;
                  case 2:
                     int var24 = var2.readVarInt();
                     int var28 = var2.readVarInt();
                     sendMap(var0, var4, var24, var28);
                     return;
                  case 3:
                     int var23 = var2.readVarInt();
                     int var27 = var2.readVarInt();
                     boolean var29 = var2.isReadable() && var2.readVarInt() == 1;
                     int var30 = var29 ? newcomerHours(var0) : 0;
                     String var17 = rent(var0, var4, var23, var27, var29);
                     result(
                        var0,
                        var17 == null,
                        var17 == null
                           ? "Квартира ваша. Срок: " + (var30 > 0 ? var30 + " ч, бесплатно." : (var29 ? 1 : FLPVHousingConfig.get().days) + " дн.")
                           : var17
                     );
                     FLPVHousing.Apt var10 = ofOwner(var0.getUUID());
                     sendMap(var0, var4, (var10 != null ? var10.cx : var23) - 8, (var10 != null ? var10.cz : var27) - 5);
                     break;
                  case 4:
                     String var22 = var2.isReadable() ? var2.readUtf(16) : "";
                     FLPVHousing.Apt var26 = null;
                     if (!var22.isBlank()) {
                        for (FLPVHousing.Apt var9 : all()) {
                           if (var9.ownerName.equalsIgnoreCase(var22.trim())) {
                              var26 = var9;
                           }
                        }
                     }

                     String var16 = var22.isBlank() ? extend(var0) : (var26 == null ? "Квартира не найдена." : extend(var0, var26));
                     result(var0, var16 == null, var16 == null ? "Аренда продлена на " + FLPVHousingConfig.get().days + " дн." : var16);
                     break;
                  case 5:
                     String var21 = var2.readUtf(16);
                     byte var25 = var2.readByte();
                     String var15 = trust(var0, var21, var25);
                     result(
                        var0,
                        var15 == null,
                        var15 == null ? (var25 <= 0 ? "Доступ " + var21 + " снят." : "Доступ " + var21 + ": " + levelLabel(var25) + ".") : var15
                     );
                     break;
                  case 6:
                     String var20 = var2.readUtf(16);
                     String var14 = offer(var0, var20);
                     result(var0, var14 == null, var14 == null ? "Предложение отправлено " + var20 + ". Ждём согласия у управляющего." : var14);
                     break;
                  case 7:
                     boolean var19 = var2.readBoolean();
                     String var13 = answer(var0, var19);
                     result(var0, var13 == null, var13 == null ? (var19 ? "Квартира теперь ваша." : "Вы отказались от квартиры.") : var13);
                     break;
                  case 8:
                     int var18 = var2.readVarInt();
                     String var12 = buy(var0, var18);
                     FLPVHousingConfig.Lot var7 = var18 >= 0 && var18 < FLPVHousingConfig.get().shop.size() ? FLPVHousingConfig.get().shop.get(var18) : null;
                     result(var0, var12 == null, var12 == null ? "Куплено: " + (var7 == null ? "" : var7.label + " ×" + var7.count) + "." : var12);
                     break;
                  case 9:
                     int var6 = claim(var0);
                     result(var0, var6 == 0, var6 == 0 ? "Все покупки выданы." : "Не всё поместилось: осталось " + var6 + ". Освободите место.");
                     break;
                  case 10:
                     String var11 = cancelOffer(var0);
                     result(var0, var11 == null, var11 == null ? "Предложение передачи отозвано." : var11);
                     break;
                  default:
                     return;
               }

               sendState(var0, var4);
            } else {
               result(var0, false, "Подойдите ближе к управляющему.");
            }
         }
      }
   }

   public static String levelLabel(int var0) {
      return switch (var0) {
         case 1 -> "строительство";
         case 2 -> "взаимодействие";
         case 3 -> "полный доступ";
         default -> "нет";
      };
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "home", 3, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2 == null ? "" : var2, 200);
      });
   }

   static void sendState(ServerPlayer var0, FLPVDummyEntity var1) {
      ensureLoaded();
      FLPVHousingConfig.Data var2 = FLPVHousingConfig.get();
      FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      int var4 = var3 == null ? 0 : var3.dollars;
      int var5 = var3 == null ? 0 : var3.coins;
      FLPVHousing.Apt var6 = ofOwner(var0.getUUID());
      FLPVHousing.Offer var7 = null;

      for (FLPVHousing.Offer var9 : OFFERS.values()) {
         if (var9.from.equals(var0.getUUID()) && var9.until > now()) {
            var7 = var9;
         }
      }

      FLPVHousing.Offer var17 = OFFERS.get(var0.getUUID());
      if (var17 != null && var17.until <= now()) {
         var17 = null;
      }

      FLPVHousing.Apt var18 = var17 == null ? null : ofOwner(var17.from);
      ArrayList<FLPVHousing.Apt> var10 = new ArrayList<>();

      for (FLPVHousing.Apt var12 : all()) {
         if (var12 != var6 && levelOf(var0.getUUID(), var12) > 0) {
            var10.add(var12);
         }
      }

      List<String> var19 = DELIVERIES.getOrDefault(var0.getUUID(), List.of());
      int var20 = var1.blockPosition().getX() >> 4;
      int var13 = var1.blockPosition().getZ() >> 4;
      FLPVHousing.Offer var14 = var7;
      FLPVHousing.Offer var15 = var18 == null ? null : var17;
      FLPVPoi.Target[] var16 = new FLPVPoi.Target[]{FLPVPoi.nearest(var0, FLPVPoi.Kind.WARDROBE), FLPVPoi.nearest(var0, FLPVPoi.Kind.FACTORY)};
      FLPVApps.send(var0, "home", 1, var14x -> {
         var14x.writeInt(var1.getId());
         var14x.writeVarInt(var4);
         var14x.writeVarInt(var5);
         var14x.writeVarInt(var2.price);
         var14x.writeVarInt(var2.days);
         var14x.writeVarInt(var2.maxPrepaidDays);
         var14x.writeVarInt(var2.graceHours);
         var14x.writeBoolean(var6 != null);
         if (var6 != null) {
            var14x.writeVarInt(var6.cx);
            var14x.writeVarInt(var6.cz);
            var14x.writeLong((var6.paidUntil - now()) / 1000L);
            var14x.writeVarInt(var6.trust.size());

            for (Entry var16x : var6.trust.entrySet()) {
               var14x.writeUtf(var6.names.getOrDefault(var16x.getKey(), "?"), 16);
               var14x.writeByte((Integer)var16x.getValue());
            }

            var14x.writeUtf(var14 == null ? "" : var14.toName, 16);
            var14x.writeVarInt(var6.placedSet().size());
         }

         var14x.writeBoolean(var15 != null);
         if (var15 != null) {
            var14x.writeUtf(var15.fromName, 16);
            var14x.writeVarInt(var18.cx);
            var14x.writeVarInt(var18.cz);
            var14x.writeVarInt((int)Math.max(0L, (var15.until - now()) / 1000L));
         }

         var14x.writeVarInt(var10.size());

         for (FLPVHousing.Apt var22 : var10) {
            var14x.writeUtf(var22.ownerName, 16);
            var14x.writeVarInt(var22.cx);
            var14x.writeVarInt(var22.cz);
            var14x.writeByte(levelOf(var0.getUUID(), var22));
         }

         var14x.writeVarInt(var2.shop.size());

         for (FLPVHousingConfig.Lot var23 : var2.shop) {
            var14x.writeByte(var23.cat);
            var14x.writeUtf(var23.item, 96);
            var14x.writeVarInt(var23.count);
            var14x.writeVarInt(var23.dollars);
            var14x.writeUtf(var23.label == null ? "" : var23.label, 48);
         }

         var14x.writeVarInt(var19.size());
         var14x.writeVarInt(var6 != null ? var6.cx : var20);
         var14x.writeVarInt(var6 != null ? var6.cz : var13);
         var14x.writeVarInt(var2.maxTrusted);
         var14x.writeVarInt(FLPVHousingConfig.dayPrice());
         var14x.writeVarInt(newcomerHours(var0));
         var14x.writeVarInt(var2.buildUp);
         var14x.writeVarInt(var2.digDown);

         for (FLPVPoi.Target var18x : var16) {
            var14x.writeBoolean(var18x != null);
            if (var18x != null) {
               var14x.writeInt((int)Math.floor(var18x.x()));
               var14x.writeInt((int)Math.floor(var18x.z()));
            }
         }
      });
   }

   static void sendMap(ServerPlayer var0, FLPVDummyEntity var1, int var2, int var3) {
      if (var0.level() instanceof ServerLevel var4) {
         int var18 = var1.blockPosition().getX() >> 4;
         int var6 = var1.blockPosition().getZ() >> 4;
         int var7 = Math.max(var18 - 100, Math.min(var18 + 100 - 17, var2));
         int var8 = Math.max(var6 - 100, Math.min(var6 + 100 - 11, var3));
         byte[] var9 = new byte[187];
         ArrayList var10 = new ArrayList();
         ArrayList var11 = new ArrayList();
         double var12 = var1.getY();

         for (int var14 = 0; var14 < 11; var14++) {
            for (int var15 = 0; var15 < 17; var15++) {
               int var16 = chunkState(var4, var0, var1, var7 + var15, var8 + var14, var12);
               var9[var14 * 17 + var15] = (byte)var16;
               if (var16 == 2 || var16 == 4) {
                  FLPVHousing.Apt var17 = at(dimOf(var4), var7 + var15, var8 + var14);
                  var10.add(var14 * 17 + var15);
                  var11.add(var17 == null ? "" : var17.ownerName);
               }
            }
         }

         FLPVApps.send(var0, "home", 2, var7x -> {
            var7x.writeVarInt(var7);
            var7x.writeVarInt(var8);
            var7x.writeVarInt(17);
            var7x.writeVarInt(11);
            var7x.writeBytes(var9);
            var7x.writeVarInt(var10.size());

            for (int var8x = 0; var8x < var10.size(); var8x++) {
               var7x.writeVarInt((Integer)var10.get(var8x));
               var7x.writeUtf((String)var11.get(var8x), 16);
            }

            var7x.writeVarInt(var18);
            var7x.writeVarInt(var6);
         });
      }
   }

   private static boolean charge(ServerPlayer var0, int var1, String var2) {
      if (var1 <= 0) {
         return true;
      } else {
         String var3 = var0.getGameProfile().getName();
         FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var0.getUUID(), var3);
         if (var4 != null && var4.dollars >= var1) {
            FLPVBank.note(var3, var2);
            var4.dollars -= var1;
            FLPVUserDataManager.saveUserData(var0.getUUID(), var4);
            FLPVUserDataManager.triggerSync(var0);
            return true;
         } else {
            return false;
         }
      }
   }

   public static String rent(ServerPlayer var0, FLPVDummyEntity var1, int var2, int var3) {
      return rent(var0, var1, var2, var3, false);
   }

   static int newcomerHours(ServerPlayer var0) {
      return FLPVRecruitPath.current(var0.getUUID()) == FLPVRecruitPath.Step.HOUSING ? Math.max(0, FLPVHousingConfig.get().newcomerHours) : 0;
   }

   public static synchronized String rent(ServerPlayer var0, FLPVDummyEntity var1, int var2, int var3, boolean var4) {
      ensureLoaded();
      FLPVHousingConfig.Data var5 = FLPVHousingConfig.get();
      int var6 = var4 ? newcomerHours(var0) : 0;
      int var7 = var6 > 0 ? 0 : (var4 ? FLPVHousingConfig.dayPrice() : var5.price);
      if (!var5.enabled) {
         return "Аренда сейчас закрыта.";
      } else if (var1 != null && !near(var0, var1)) {
         return "Подойдите ближе к управляющему.";
      } else if (ofOwner(var0.getUUID()) != null) {
         return "У вас уже есть квартира.";
      } else if (var0.level() instanceof ServerLevel var8) {
         if (var1 != null && var1.level() != var8) {
            return "Управляющий в другом мире.";
         } else {
            String var13 = dimOf(var8);
            if (at(var13, var2, var3) != null) {
               return "Этот участок уже занят.";
            } else {
               String var10 = blockedWhy(var8, var2, var3, var1 != null ? var1.getY() : var0.getY());
               if (var10 == null) {
                  var10 = sideWhy(var0, var13, var2, var3);
               }

               if (var10 == null) {
                  var10 = servesWhy(var1, var13, var2, var3);
               }

               if (var10 == null) {
                  var10 = nogoWhy(var0, var13, var2, var3, var1 != null ? var1.getY() : var0.getY());
               }

               if (var10 != null) {
                  return "Участок недоступен: " + var10 + ".";
               } else {
                  FLPVUserDataManager.UserData var11 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
                  if (var11 != null && var11.dollars >= var7) {
                     if (var7 > 0 && !charge(var0, var7, "Аренда квартиры")) {
                        return "Не удалось списать деньги.";
                     } else {
                        FLPVHousing.Apt var12 = new FLPVHousing.Apt();
                        var12.owner = var0.getUUID().toString();
                        var12.ownerName = var0.getGameProfile().getName();
                        var12.dim = var13;
                        var12.cx = var2;
                        var12.cz = var3;
                        var12.rentedAt = now();
                        var12.paidUntil = now() + (var6 > 0 ? var6 * 3600000L : (var4 ? 1 : var5.days) * 86400000L);
                        baseY(var8, var12);
                        index(var12);
                        save();
                        FLPVActionLog.log(
                           var12.ownerName,
                           "Жилые зоны",
                           "арендовал квартиру",
                           "чанк "
                              + var2
                              + " "
                              + var3
                              + " (блоки "
                              + (var2 << 4)
                              + " "
                              + (var3 << 4)
                              + "), "
                              + var7
                              + " $"
                              + (var6 > 0 ? ", новичок: бесплатно на " + var6 + " ч" : (var4 ? ", 1 дн." : ""))
                        );
                        return null;
                     }
                  } else {
                     return "Не хватает денег: нужно " + var7 + " $, у вас " + (var11 == null ? 0 : var11.dollars) + " $.";
                  }
               }
            }
         }
      } else {
         return "Мир недоступен.";
      }
   }

   public static synchronized String extend(ServerPlayer var0) {
      ensureLoaded();
      FLPVHousing.Apt var1 = ofOwner(var0.getUUID());
      return var1 == null ? "У вас нет квартиры." : extend(var0, var1);
   }

   public static synchronized String extend(ServerPlayer var0, FLPVHousing.Apt var1) {
      FLPVHousingConfig.Data var2 = FLPVHousingConfig.get();
      if (levelOf(var0.getUUID(), var1) != 3) {
         return "Продлевать может только владелец или полный доступ.";
      } else {
         long var3 = Math.max(now(), var1.paidUntil);
         long var5 = var3 + var2.days * 86400000L;
         if (var5 - now() > var2.maxPrepaidDays * 86400000L) {
            return "Аренда оплачена далеко вперёд: не больше " + var2.maxPrepaidDays + " дн.";
         } else {
            FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
            if (var7 != null && var7.dollars >= var2.price) {
               if (!charge(var0, var2.price, "Продление аренды")) {
                  return "Не удалось списать деньги.";
               } else {
                  var1.paidUntil = var5;
                  var1.notified = 0;
                  plotsChanged();
                  save();
                  FLPVActionLog.log(
                     var0.getGameProfile().getName(),
                     "Жилые зоны",
                     "продлил аренду",
                     "квартира " + var1.ownerName + " (чанк " + var1.cx + " " + var1.cz + "), " + var2.price + " $"
                  );
                  return null;
               }
            } else {
               return "Не хватает денег: нужно " + var2.price + " $, у вас " + (var7 == null ? 0 : var7.dollars) + " $.";
            }
         }
      }
   }

   static GameProfile profileOf(MinecraftServer var0, String var1) {
      if (var0 != null && var1 != null && !var1.isBlank()) {
         ServerPlayer var2 = var0.getPlayerList().getPlayerByName(var1.trim());
         if (var2 != null) {
            return var2.getGameProfile();
         } else {
            try {
               GameProfileCache var3 = var0.getProfileCache();
               return var3 == null ? null : (GameProfile)var3.get(var1.trim()).orElse(null);
            } catch (RuntimeException var4) {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   public static synchronized String trust(ServerPlayer var0, String var1, int var2) {
      ensureLoaded();
      FLPVHousing.Apt var3 = ofOwner(var0.getUUID());
      if (var3 == null) {
         return "У вас нет квартиры.";
      } else if (var1 != null && !var1.isBlank()) {
         String var4 = null;

         for (Entry var6 : var3.names.entrySet()) {
            if (((String)var6.getValue()).equalsIgnoreCase(var1.trim()) && var3.trust.containsKey(var6.getKey())) {
               var4 = (String)var6.getKey();
            }
         }

         if (var2 <= 0) {
            if (var4 == null) {
               return "У " + var1 + " нет доступа.";
            } else {
               var3.trust.remove(var4);
               var3.names.remove(var4);
               save();
               return null;
            }
         } else if (var2 > 3) {
            return "Нет такого уровня.";
         } else {
            GameProfile var7 = var4 != null ? null : profileOf(var0.getServer(), var1);
            if (var4 == null && var7 == null) {
               return "Игрок " + var1 + " не найден (он должен хоть раз зайти на сервер).";
            } else {
               if (var4 == null) {
                  if (var7.getId().equals(var0.getUUID())) {
                     return "Это вы.";
                  }

                  var4 = var7.getId().toString();
                  if (!var3.trust.containsKey(var4) && var3.trust.size() >= FLPVHousingConfig.get().maxTrusted) {
                     return "Доверенных не больше " + FLPVHousingConfig.get().maxTrusted + ".";
                  }

                  var3.names.put(var4, var7.getName());
               }

               var3.trust.put(var4, var2);
               save();
               ServerPlayer var8 = var0.getServer() == null ? null : var0.getServer().getPlayerList().getPlayer(UUID.fromString(var4));
               if (var8 != null) {
                  var8.sendSystemMessage(Component.literal("§6[Жильё] §f" + var0.getGameProfile().getName() + " дал вам доступ к квартире: §e" + levelLabel(var2) + "§f."));
               }

               return null;
            }
         }
      } else {
         return "Введите ник.";
      }
   }

   public static synchronized String offer(ServerPlayer var0, String var1) {
      ensureLoaded();
      FLPVHousing.Apt var2 = ofOwner(var0.getUUID());
      if (var2 == null) {
         return "У вас нет квартиры.";
      } else if (!active(var2)) {
         return "Срок аренды истёк: сначала продлите.";
      } else {
         ServerPlayer var3 = var0.getServer() != null && var1 != null ? var0.getServer().getPlayerList().getPlayerByName(var1.trim()) : null;
         if (var3 == null) {
            return "Игрок " + var1 + " не в сети: передать можно только тому, кто сейчас на сервере.";
         } else if (var3 == var0) {
            return "Это вы.";
         } else if (ofOwner(var3.getUUID()) != null) {
            return "У " + var3.getGameProfile().getName() + " уже есть квартира.";
         } else {
            OFFERS.values().removeIf(var1x -> var1x.from.equals(var0.getUUID()));
            long var4 = now() + FLPVHousingConfig.get().transferMinutes * 60000L;
            OFFERS.put(var3.getUUID(), new FLPVHousing.Offer(var0.getUUID(), var0.getGameProfile().getName(), var3.getUUID(), var3.getGameProfile().getName(), var4));
            var3.sendSystemMessage(
               Component.literal(
                  "§6[Жильё] §f"
                     + var0.getGameProfile().getName()
                     + " передаёт вам квартиру (участок "
                     + var2.cx
                     + " "
                     + var2.cz
                     + "). Подойдите к §eУправляющему жилыми зонами§f и примите в разделе «Моя квартира» ("
                     + FLPVHousingConfig.get().transferMinutes
                     + " мин)."
               )
            );
            FLPVActionLog.log(var0.getGameProfile().getName(), "Жилые зоны", "предложил квартиру", var3.getGameProfile().getName());
            return null;
         }
      }
   }

   public static synchronized String cancelOffer(ServerPlayer var0) {
      boolean var1 = OFFERS.values().removeIf(var1x -> var1x.from.equals(var0.getUUID()));
      return var1 ? null : "Предложения нет.";
   }

   public static synchronized String answer(ServerPlayer var0, boolean var1) {
      ensureLoaded();
      FLPVHousing.Offer var2 = OFFERS.remove(var0.getUUID());
      if (var2 != null && var2.until > now()) {
         ServerPlayer var3 = var0.getServer() == null ? null : var0.getServer().getPlayerList().getPlayer(var2.from);
         if (!var1) {
            if (var3 != null) {
               var3.sendSystemMessage(Component.literal("§6[Жильё] §f" + var0.getGameProfile().getName() + " отказался от вашей квартиры."));
            }

            return null;
         } else {
            FLPVHousing.Apt var4 = ofOwner(var2.from);
            if (var4 == null || !active(var4)) {
               return "Квартиры больше нет или срок истёк.";
            } else if (ofOwner(var0.getUUID()) != null) {
               return "У вас уже есть квартира.";
            } else {
               unindex(var4);
               var4.owner = var0.getUUID().toString();
               var4.ownerName = var0.getGameProfile().getName();
               var4.trust.remove(var4.owner);
               var4.names.remove(var4.owner);
               var4.notified = 0;
               index(var4);
               save();
               if (var3 != null) {
                  var3.sendSystemMessage(Component.literal("§6[Жильё] §fКвартира передана игроку " + var4.ownerName + "."));
               }

               FLPVActionLog.log(var2.fromName, "Жилые зоны", "передал квартиру", var4.ownerName + " (чанк " + var4.cx + " " + var4.cz + ")");
               return null;
            }
         }
      } else {
         return "Предложения нет или оно истекло.";
      }
   }

   static boolean fits(Inventory var0, ItemStack var1) {
      int var2 = var1.getCount();

      for (int var3 = 0; var3 < var0.items.size() && var2 > 0; var3++) {
         ItemStack var4 = (ItemStack)var0.items.get(var3);
         if (var4.isEmpty()) {
            var2 -= var1.getMaxStackSize();
         } else if (ItemStack.isSameItemSameTags(var4, var1)) {
            var2 -= Math.max(0, Math.min(var4.getMaxStackSize(), var0.getMaxStackSize()) - var4.getCount());
         }
      }

      return var2 <= 0;
   }

   static ItemStack stackOf(FLPVHousingConfig.Lot var0) {
      if (var0 != null && var0.item != null) {
         ResourceLocation var1 = ResourceLocation.tryParse(var0.item);
         Item var2 = var1 == null ? null : (Item)ForgeRegistries.ITEMS.getValue(var1);
         if (var2 != null && var2 != Items.AIR) {
            ItemStack var3 = new ItemStack(var2, Math.max(1, Math.min(576, var0.count)));
            if (var0.nbt != null && !var0.nbt.isBlank()) {
               try {
                  var3.setTag(TagParser.parseTag(var0.nbt));
               } catch (CommandSyntaxException var5) {
                  return ItemStack.EMPTY;
               }
            }

            return var3;
         } else {
            return ItemStack.EMPTY;
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   public static String buy(ServerPlayer var0, int var1) {
      ensureLoaded();
      List var2 = FLPVHousingConfig.get().shop;
      if (var1 >= 0 && var1 < var2.size()) {
         FLPVHousingConfig.Lot var3 = (FLPVHousingConfig.Lot)var2.get(var1);
         ItemStack var4 = stackOf(var3);
         if (!var4.isEmpty() && var3.dollars > 0) {
            long var5 = System.currentTimeMillis();
            Long var7 = LAST_BUY.get(var0.getUUID());
            if (var7 != null && var5 - var7 < 400L) {
               return "Слишком часто.";
            } else if (!fits(var0.getInventory(), var4)) {
               return "Нет места в инвентаре: освободите место.";
            } else {
               String var8 = var0.getGameProfile().getName();
               synchronized (FLPVUserDataManager.class) {
                  FLPVUserDataManager.UserData var10 = FLPVUserDataManager.getUserData(var0.getUUID(), var8);
                  if (var10 == null) {
                     return "Данные игрока недоступны.";
                  }

                  if (var10.dollars < var3.dollars) {
                     return "Не хватает денег: нужно " + var3.dollars + " $, у вас " + var10.dollars + " $.";
                  }

                  if (!charge(var0, var3.dollars, "Магазин управляющего: " + var3.label)) {
                     return "Не удалось списать деньги.";
                  }

                  LAST_BUY.put(var0.getUUID(), var5);
                  give(var0, var4);
               }

               FLPVActionLog.log(var8, "Жилые зоны", "покупка в магазине", var3.label + " ×" + var3.count + " за " + var3.dollars + " $");
               return null;
            }
         } else {
            return "Этот товар сейчас не продаётся.";
         }
      } else {
         return "Нет такого товара.";
      }
   }

   private static void give(ServerPlayer var0, ItemStack var1) {
      ItemStack var2 = var1.copy();
      FLPVCarryLimits.add(var0, var2);
      var0.inventoryMenu.broadcastChanges();
      if (!var2.isEmpty()) {
         DELIVERIES.computeIfAbsent(var0.getUUID(), var0x -> new ArrayList<>()).add(var2.save(new CompoundTag()).toString());
         save();
         var0.sendSystemMessage(Component.literal("§6[Жильё] §fЧасть покупки не поместилась: заберите её у управляющего (раздел «Магазин»)."));
      }
   }

   public static synchronized int claim(ServerPlayer var0) {
      ensureLoaded();
      List<String> var1 = DELIVERIES.get(var0.getUUID());
      if (var1 != null && !var1.isEmpty()) {
         ArrayList<String> var2 = new ArrayList<>();

         for (String var4 : var1) {
            ItemStack var5;
            try {
               var5 = ItemStack.of(TagParser.parseTag(var4));
            } catch (Exception var7) {
               FLPV.LOGGER.warn("[Housing] a delivery of {} could not be read: {}", var0.getGameProfile().getName(), var4);
               var2.add(var4);
               continue;
            }

            if (!var5.isEmpty()) {
               FLPVCarryLimits.add(var0, var5);
               if (!var5.isEmpty()) {
                  var2.add(var5.save(new CompoundTag()).toString());
               }
            }
         }

         var0.inventoryMenu.broadcastChanges();
         if (var2.isEmpty()) {
            DELIVERIES.remove(var0.getUUID());
         } else {
            DELIVERIES.put(var0.getUUID(), var2);
         }

         save();
         return var2.size();
      } else {
         return 0;
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null) {
            try {
               int var2 = var1.getTickCount();
               if (var2 % 5 == 0) {
                  tickBuild(var1);
               }

               if (var2 % 20 == 3) {
                  tickRent(var1);
               }

               if (var2 % 40 == 11 && !CLEARS.isEmpty()) {
                  tickClears(var1);
               }

               if (var2 % 600 == 17 && dirty) {
                  save();
               }

               if (var2 % 40 == 23 && plotsRev != plotsSent) {
                  broadcastPlots(var1);
               }
            } catch (Throwable var3) {
               FLPV.LOGGER.error("[Housing] tick failed", var3);
            }
         }
      }
   }

   static void tickBuild(MinecraftServer var0) {
      ensureLoaded();

      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         boolean var3 = var2.gameMode.getGameModeForPlayer() == GameType.ADVENTURE;
         boolean var4 = var3 && !APTS.isEmpty() && canBuild(var2, at(var2.level(), var2.blockPosition()));
         if (var4) {
            boolean var5 = GRANTED.add(var2.getUUID());
            if (!var2.getAbilities().mayBuild || var5) {
               var2.getAbilities().mayBuild = true;
               var2.onUpdateAbilities();
               sendBuild(var2, true);
            }
         } else if (!var4 && GRANTED.remove(var2.getUUID())) {
            if (var3 && var2.getAbilities().mayBuild) {
               var2.getAbilities().mayBuild = false;
               var2.onUpdateAbilities();
            }

            if (var3) {
               sendBuild(var2, false);
            }
         }
      }
   }

   private static void revoke(ServerPlayer var0) {
      if (GRANTED.remove(var0.getUUID()) && var0.gameMode.getGameModeForPlayer() == GameType.ADVENTURE && var0.getAbilities().mayBuild) {
         var0.getAbilities().mayBuild = false;
         var0.onUpdateAbilities();
         sendBuild(var0, false);
      }
   }

   private static void sendBuild(ServerPlayer var0, boolean var1) {
      FLPVApps.send(var0, "home", 4, var1x -> var1x.writeBoolean(var1));
   }

   public static boolean granted(UUID var0) {
      return GRANTED.contains(var0);
   }

   static void tickRent(MinecraftServer var0) {
      ensureLoaded();
      long var1 = now();
      OFFERS.values().removeIf(var2 -> var2.until <= var1);

      for (FLPVHousing.Apt var4 : all()) {
         long var5 = var4.paidUntil - var1;
         ServerPlayer var7 = var0.getPlayerList().getPlayer(var4.ownerId());
         if (var5 <= -graceMs()) {
            release(var0, var4, "срок аренды и время на продление истекли");
         } else {
            int var8 = var5 <= 0L ? 8 : (var5 <= 1800000L ? 4 : (var5 <= 10800000L ? 2 : (var5 <= 86400000L ? 1 : 0)));
            if (var8 != 0 && (var4.notified & var8) == 0) {
               var4.notified |= var8;

               for (byte var9 = 1; var9 < var8; var9 <<= 1) {
                  var4.notified |= var9;
               }

               markDirty();
               if (var7 != null) {
                  remind(var7, var4);
               }
            }
         }
      }
   }

   static void remind(ServerPlayer var0, FLPVHousing.Apt var1) {
      long var2 = var1.paidUntil - now();
      String var4 = var2 > 0L
         ? "§6[Жильё] §fАренда квартиры (участок "
            + var1.cx
            + " "
            + var1.cz
            + ") кончается через §e"
            + duration(var2)
            + "§f. Продлите у управляющего жилыми зонами."
         : "§c[Жильё] Срок аренды квартиры истёк. §fСтроить в ней нельзя; через §e"
            + duration(var2 + graceMs())
            + "§f она освободится, поставленные блоки пропадут. Продлите у управляющего.";
      var0.sendSystemMessage(Component.literal(var4));
      var0.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 0.6F, 1.2F);
   }

   static String duration(long var0) {
      long var2 = Math.max(0L, var0) / 60000L;
      if (var2 >= 1440L) {
         return var2 / 1440L + " дн. " + var2 / 60L % 24L + " ч";
      } else {
         return var2 >= 60L ? var2 / 60L + " ч " + var2 % 60L + " мин" : Math.max(1L, var2) + " мин";
      }
   }

   public static synchronized void release(MinecraftServer var0, FLPVHousing.Apt var1, String var2) {
      unindex(var1);
      OFFERS.values().removeIf(var1x -> var1x.from.equals(var1.ownerId()));
      Set<Long> var3 = var1.placedSet();
      if (!var3.isEmpty() || var1.map != null) {
         FLPVHousing.Clear var4 = new FLPVHousing.Clear();
         var4.dim = var1.dim;
         var4.cx = var1.cx;
         var4.cz = var1.cz;
         var4.map = var1.map;
         var4.pos = new long[var3.size()];
         int var5 = 0;

         for (long var7 : var3) {
            var4.pos[var5++] = var7;
         }

         CLEARS.add(var4);
      }

      save();
      ServerPlayer var9 = var0 == null ? null : var0.getPlayerList().getPlayer(var1.ownerId());
      if (var9 != null) {
         var9.sendSystemMessage(Component.literal("§c[Жильё] Квартира освобождена: " + var2 + "."));
      }

      FLPVActionLog.log(var1.ownerName, "Жилые зоны", "квартира освобождена", var2 + " (чанк " + var1.cx + " " + var1.cz + ", блоков " + var3.size() + ")");
   }

   static synchronized void tickClears(MinecraftServer var0) {
      boolean var1 = false;
      Iterator var2 = CLEARS.iterator();

      while (var2.hasNext()) {
         FLPVHousing.Clear var3 = (FLPVHousing.Clear)var2.next();
         if (var3.doneAt != 0L) {
            if (System.currentTimeMillis() - var3.doneAt >= 600000L) {
               var2.remove();
               var1 = true;
            }
         } else {
            ResourceLocation var4 = ResourceLocation.tryParse(var3.dim);
            ServerLevel var5 = var4 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, var4));
            if (var5 != null && clear(var5, var3, 1024)) {
               if (var3.map != null) {
                  var3.doneAt = System.currentTimeMillis();
               } else {
                  var2.remove();
                  var1 = true;
               }
            }
         }
      }

      if (var1) {
         save();
      }
   }

   private static boolean clear(ServerLevel var0, FLPVHousing.Clear var1, int var2) {
      LevelChunk var3 = var0.getChunkSource().getChunkNow(var1.cx, var1.cz);
      if (var3 == null) {
         return false;
      } else {
         FLPVHousing.Apt var4 = at(var1.dim, var1.cx, var1.cz);
         if (var1.passes++ == 0) {
            for (long var8 : var1.pos) {
               BlockPos var10 = BlockPos.of(var8);
               if ((var4 == null || !var4.placedSet().contains(var8)) && (var1.map == null || !var1.map.holds(var10.getY()))) {
                  BlockState var11 = var0.getBlockState(var10);
                  if (!var11.isAir()) {
                     if (var0.getBlockEntity(var10) instanceof Container var13) {
                        var13.clearContent();
                     }

                     var0.setBlock(var10, Blocks.AIR.defaultBlockState(), var1.map != null ? 18 : 3);
                  }
               }
            }
         }

         if (var1.map == null) {
            return true;
         } else {
            LongPredicate var14 = var1x -> var4 != null && var4.placedSet().contains(var1x);
            int var15 = var1.map.restore(var0, var3, var14, var2);
            if (var15 > 0) {
               FLPVMapRollback.liftPlayers(var0, ChunkPos.asLong(var1.cx, var1.cz));
            }

            if (var15 > 0 && var15 < var2) {
               var15 = var1.map.restore(var0, var3, var14, var2);
            }

            return var15 == 0 || var1.passes > 60;
         }
      }
   }

   private static synchronized void settle(ServerLevel var0, FLPVHousing.Apt var1) {
      Iterator var2 = CLEARS.iterator();

      while (var2.hasNext()) {
         FLPVHousing.Clear var3 = (FLPVHousing.Clear)var2.next();
         if (var3.cx == var1.cx && var3.cz == var1.cz && var3.dim.equals(var1.dim)) {
            if (var3.doneAt == 0L) {
               int var4 = 0;

               while (var4 < 4 && !clear(var0, var3, Integer.MAX_VALUE)) {
                  var4++;
               }
            }

            var2.remove();
            markDirty();
         }
      }
   }

   private static void deny(Player var0, String var1) {
      if (var0 instanceof ServerPlayer var2 && !(var0 instanceof FakePlayer)) {
         var2.displayClientMessage(Component.literal(var1).withStyle(ChatFormatting.RED), true);
      }
   }

   public static boolean doorKickRefused(ServerPlayer var0, BlockPos var1) {
      if (var0 != null && var1 != null && !FLPVServerEvents.canBypassProtection(var0)) {
         Level var2 = var0.level();
         FLPVHousing.Apt var3 = at(var2, var1);
         if (var3 != null ? !canUse(var0, var3) : FLPVHousingConfig.areaAt(dimOf(var2), var1.getX() >> 4, var1.getZ() >> 4) != null) {
            deny(var0, "Жилая зона: выбивать двери нельзя.");
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean freePlot(Level var0, BlockPos var1) {
      if (var0 != null && var1 != null && !var0.isClientSide) {
         int var2 = var1.getX() >> 4;
         int var3 = var1.getZ() >> 4;
         String var4 = dimOf(var0);
         FLPVHousingConfig.Area var5 = FLPVHousingConfig.areaAt(var4, var2, var3);
         return var5 != null && var5.isPlot(var2, var3) && at(var4, var2, var3) == null;
      } else {
         return false;
      }
   }

   public static void plotsChanged() {
      plotsRev++;
   }

   private static String cut(String var0, int var1) {
      return var0 == null ? "" : (var0.length() > var1 ? var0.substring(0, var1) : var0);
   }

   static void writePlots(FriendlyByteBuf var0) {
      ensureLoaded();
      FLPVHousingConfig.Data var1 = FLPVHousingConfig.get();
      List var2 = var1.areas == null ? List.of() : var1.areas;
      int var3 = Math.min(var2.size(), 64);
      var0.writeVarInt(var3);

      for (int var4 = 0; var4 < var3; var4++) {
         FLPVHousingConfig.Area var5 = (FLPVHousingConfig.Area)var2.get(var4);
         var0.writeUtf(cut(var5.dim, 96), 96);
         var0.writeUtf(cut(var5.name, 48), 48);
         String var6 = var5.sideKey();
         var0.writeByte(var6.equals("red") ? 1 : (var6.equals("blue") ? 2 : 0));
         var0.writeVarInt(var5.minCx);
         var0.writeVarInt(var5.minCz);
         var0.writeVarInt(var5.maxCx);
         var0.writeVarInt(var5.maxCz);
         List<String> var7 = var5.plots == null ? List.of() : var5.plots;
         int[] var8 = new int[Math.min(var7.size(), 4096) * 2];
         int var9 = 0;

         for (String var11 : var7) {
            if (var9 >= var8.length) {
               break;
            }

            String[] var12 = var11.split(",");

            try {
               int var13 = Integer.parseInt(var12[0].trim());
               int var14 = Integer.parseInt(var12[1].trim());
               var8[var9++] = var13;
               var8[var9++] = var14;
            } catch (RuntimeException var15) {
            }
         }

         var0.writeVarInt(var9 / 2);

         for (int var21 = 0; var21 < var9; var21++) {
            var0.writeVarInt(var8[var21]);
         }
      }

      List var16 = all();
      int var17 = Math.min(var16.size(), 4096);
      var0.writeVarInt(var17);
      long var18 = now();

      for (int var19 = 0; var19 < var17; var19++) {
         FLPVHousing.Apt var20 = (FLPVHousing.Apt)var16.get(var19);
         var0.writeUtf(cut(var20.dim, 96), 96);
         var0.writeVarInt(var20.cx);
         var0.writeVarInt(var20.cz);
         var0.writeUtf(cut(var20.ownerName, 32), 32);
         var0.writeUUID(var20.ownerId());
         var0.writeVarLong((var20.paidUntil - var18) / 1000L);
      }

      var0.writeVarInt(FLPVHousingConfig.dayPrice());
   }

   static void broadcastPlots(MinecraftServer var0) {
      plotsSent = plotsRev;
      FriendlyByteBuf var1 = new FriendlyByteBuf(Unpooled.buffer());

      try {
         writePlots(var1);
         byte[] var2 = new byte[var1.readableBytes()];
         var1.readBytes(var2);

         for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
            FLPVApps.send(var4, "home", 5, var1x -> var1x.writeBytes(var2));
         }
      } finally {
         var1.release();
      }
   }

   public static boolean rentOpenFor(ServerPlayer var0) {
      FLPVHousingConfig.Data var1 = FLPVHousingConfig.get();
      if (var1.enabled && var1.areas != null) {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         String var3 = var2 == FLPVTeam.RED ? "red" : (var2 == FLPVTeam.BLUE ? "blue" : "");

         for (FLPVHousingConfig.Area var5 : var1.areas) {
            if ("any".equals(var5.sideKey()) || var5.sideKey().equals(var3)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onBreak(BreakEvent var0) {
      if (var0.getLevel() instanceof Level var1 && !var1.isClientSide) {
         Player var6 = var0.getPlayer();
         if (!FLPVServerEvents.canBypassProtection(var6)) {
            FLPVHousing.Apt var3 = at(var1, var0.getPos());
            if (var3 == null) {
               if (freePlot(var1, var0.getPos())) {
                  var0.setCanceled(true);
                  deny(var6, "Свободный участок: ломать нельзя.");
               } else {
                  if (var6 != null && GRANTED.contains(var6.getUUID())) {
                     var0.setCanceled(true);
                  }
               }
            } else if (!canBuild(var6, var3)) {
               var0.setCanceled(true);
               deny(var6, active(var3) ? "Чужая квартира: ломать нельзя." : "Срок аренды истёк: строить нельзя.");
            } else {
               String var4 = heightWhy(var1, var3, var0.getPos().getY(), false);
               if (var4 != null) {
                  var0.setCanceled(true);
                  deny(var6, var4);
               } else {
                  if (!var0.getState().isAir() && !placedOrPart(var3, var1, var0.getPos(), var0.getState())) {
                     String var5 = mapWhy(var1, var3, var6, var0.getPos(), var0.getState());
                     if (var5 != null) {
                        var0.setCanceled(true);
                        deny(var6, var5);
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBroken(BreakEvent var0) {
      if (var0.getLevel() instanceof Level var1 && !var1.isClientSide) {
         FLPVHousing.Apt var5 = at(var1, var0.getPos());
         if (var5 != null) {
            BlockPos var3 = var0.getPos();
            BlockState var4 = var0.getState();
            if (var5.map != null
               && !var4.isAir()
               && canBuild(var0.getPlayer(), var5)
               && !FLPVServerEvents.canBypassProtection(var0.getPlayer())
               && !placedOrPart(var5, var1, var3, var4)) {
               dig(var1, var5, var0.getPlayer(), var3, var4);
            } else {
               untrack(var5, var3);
               if (var4.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
                  untrack(var5, var4.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER ? var3.below() : var3.above());
               } else if (var4.getBlock() instanceof BedBlock && var4.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                  untrack(var5, var3.relative(BedBlock.getConnectedDirection(var4)));
               }
            }
         }
      }
   }

   private static List<BlockPos> placedPositions(EntityPlaceEvent var0) {
      ArrayList var1 = new ArrayList();
      if (var0 instanceof EntityMultiPlaceEvent var2) {
         for (BlockSnapshot var4 : var2.getReplacedBlockSnapshots()) {
            var1.add(var4.getPos());
         }
      } else {
         var1.add(var0.getPos());
      }

      return var1;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onPlace(EntityPlaceEvent var0) {
      if (var0.getLevel() instanceof Level var1 && !var1.isClientSide) {
         Entity var8 = var0.getEntity();
         if (!FLPVServerEvents.canBypassProtection(var8)) {
            ensureLoaded();

            for (BlockPos var4 : placedPositions(var0)) {
               FLPVHousing.Apt var5 = at(var1, var4);
               if (var5 == null) {
                  if (var8 instanceof Player && freePlot(var1, var4)) {
                     var0.setCanceled(true);
                     deny((Player)var8, "Свободный участок: ставить нельзя.");
                     return;
                  }

                  if (var8 != null && GRANTED.contains(var8.getUUID())) {
                     var0.setCanceled(true);
                     return;
                  }
               } else {
                  String var6 = canBuild(var8, var5) ? heightWhy(var1, var5, var4.getY(), true) : null;
                  if (var6 != null) {
                     var0.setCanceled(true);
                     if (var8 instanceof Player var9) {
                        deny(var9, var6);
                     }

                     return;
                  }

                  if (!canBuild(var8, var5)) {
                     var0.setCanceled(true);
                     if (var8 instanceof Player var7) {
                        deny(var7, active(var5) ? "Чужая квартира: ставить нельзя." : "Срок аренды истёк: строить нельзя.");
                     }

                     return;
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onPlaced(EntityPlaceEvent var0) {
      if (var0.getLevel() instanceof Level var1 && !var1.isClientSide && var0.getEntity() instanceof Player) {
         ensureLoaded();
         if (!APTS.isEmpty()) {
            for (BlockPos var3 : placedPositions(var0)) {
               FLPVHousing.Apt var4 = at(var1, var3);
               if (var4 != null) {
                  track(var4, var3);
                  if (!FLPVServerEvents.canBypassProtection(var0.getEntity())) {
                     remember(var4, var1);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onBucket(FillBucketEvent var0) {
      if (var0.getTarget() instanceof BlockHitResult var1 && var1.getType() == Type.BLOCK && !var0.getLevel().isClientSide) {
         Player var8 = var0.getEntity();
         if (!FLPVServerEvents.canBypassProtection(var8)) {
            for (BlockPos var6 : new BlockPos[]{var1.getBlockPos(), var1.getBlockPos().relative(var1.getDirection())}) {
               FLPVHousing.Apt var7 = at(var0.getLevel(), var6);
               if (var7 == null
                  ? var8 != null && (GRANTED.contains(var8.getUUID()) || freePlot(var0.getLevel(), var6))
                  : !canBuild(var8, var7) || heightWhy(var0.getLevel(), var7, var6.getY(), true) != null) {
                  var0.setCanceled(true);
                  return;
               }

               if (var7 != null) {
                  remember(var7, var0.getLevel());
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRightClickBlock(RightClickBlock var0) {
      if (!var0.getLevel().isClientSide) {
         Player var1 = var0.getEntity();
         if (!FLPVServerEvents.canBypassProtection(var1)) {
            FLPVHousing.Apt var2 = at(var0.getLevel(), var0.getPos());
            if (var2 == null) {
               if (freePlot(var0.getLevel(), var0.getPos())) {
                  var0.setUseBlock(Result.DENY);
                  var0.setUseItem(Result.DENY);
                  var0.setCanceled(true);
                  var0.setCancellationResult(InteractionResult.FAIL);
                  deny(var1, "Свободный участок: трогать ничего нельзя.");
               } else {
                  if (GRANTED.contains(var1.getUUID())) {
                     var0.setUseItem(Result.DENY);
                  }
               }
            } else {
               if (!canUse(var1, var2) && !canBuild(var1, var2)) {
                  var0.setUseBlock(Result.DENY);
                  var0.setUseItem(Result.DENY);
                  var0.setCanceled(true);
                  var0.setCancellationResult(InteractionResult.FAIL);
                  deny(var1, "Чужая квартира: доступа нет.");
               } else if (!canUse(var1, var2)) {
                  var0.setUseBlock(Result.DENY);
               } else if (!canBuild(var1, var2)) {
                  var0.setUseItem(Result.DENY);
               }

               if (canBuild(var1, var2) && !var0.getItemStack().isEmpty()) {
                  remember(var2, var0.getLevel());
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLeftClickBlock(LeftClickBlock var0) {
      if (!var0.getLevel().isClientSide) {
         Player var1 = var0.getEntity();
         if (!FLPVServerEvents.canBypassProtection(var1)) {
            FLPVHousing.Apt var2 = at(var0.getLevel(), var0.getPos());
            if (var2 != null ? !canBuild(var1, var2) : freePlot(var0.getLevel(), var0.getPos())) {
               var0.setCanceled(true);
            }
         }
      }
   }

   private static boolean decor(Entity var0) {
      return var0 instanceof HangingEntity || var0 instanceof ArmorStand || var0 instanceof AbstractMinecart;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteract(EntityInteract var0) {
      if (decorRefused(var0.getEntity(), var0.getTarget(), false)) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteractSpecific(EntityInteractSpecific var0) {
      if (decorRefused(var0.getEntity(), var0.getTarget(), false)) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAttackEntity(AttackEntityEvent var0) {
      if (decorRefused(var0.getEntity(), var0.getTarget(), true)) {
         var0.setCanceled(true);
      }
   }

   private static boolean decorRefused(Player var0, Entity var1, boolean var2) {
      if (var0 != null && var1 != null && !var0.level().isClientSide && decor(var1) && !FLPVServerEvents.canBypassProtection(var0)) {
         FLPVHousing.Apt var3 = at(var1.level(), var1.blockPosition());
         if (var3 == null) {
            return GRANTED.contains(var0.getUUID()) || freePlot(var1.level(), var1.blockPosition());
         } else if (GRANTED.contains(var0.getUUID()) && !canBuild(var0, var3)) {
            return true;
         } else {
            return var2 ? !canBuild(var0, var3) : !canUse(var0, var3) && !canBuild(var0, var3);
         }
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDetonate(Detonate var0) {
      Level var1 = var0.getLevel();
      if (!var1.isClientSide) {
         ensureLoaded();
         if (!APTS.isEmpty()) {
            Map var2 = APTS.get(dimOf(var1));
            if (var2 != null && !var2.isEmpty()) {
               var0.getAffectedBlocks().removeIf(var1x -> var2.containsKey(ChunkPos.asLong(var1x.getX() >> 4, var1x.getZ() >> 4)));
               var0.getAffectedEntities()
                  .removeIf(
                     var1x -> (decor(var1x) || var1x instanceof ItemEntity)
                        && var2.containsKey(ChunkPos.asLong(var1x.blockPosition().getX() >> 4, var1x.blockPosition().getZ() >> 4))
                  );
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onPiston(Pre var0) {
      if (var0.getLevel() instanceof Level var1 && !var1.isClientSide) {
         ensureLoaded();
         if (!APTS.isEmpty()) {
            if (!pistonAllowed(var1, var0)) {
               var0.setCanceled(true);
            }
         }
      }
   }

   private static boolean pistonAllowed(Level var0, Pre var1) {
      Direction var2 = var1.getDirection();
      boolean var3 = var1.getPistonMoveType() == PistonMoveType.EXTEND;
      PistonStructureResolver var4 = new PistonStructureResolver(var0, var1.getPos(), var2, var3);
      boolean var5 = var4.resolve();
      Direction var6 = var3 ? var2 : var2.getOpposite();
      ArrayList<BlockPos> var7 = new ArrayList<>();
      var7.add(var1.getPos());
      var7.add(var1.getPos().relative(var2));
      List<BlockPos> var8 = var5 ? var4.getToPush() : List.of();
      List<BlockPos> var9 = var5 ? var4.getToDestroy() : List.of();

      for (BlockPos var11 : var8) {
         var7.add(var11);
         var7.add(var11.relative(var6));
      }

      var7.addAll(var9);
      FLPVHousing.Apt var16 = null;
      boolean var17 = false;
      boolean var12 = false;

      for (BlockPos var14 : var7) {
         FLPVHousing.Apt var15 = at(var0, var14);
         if (var15 == null) {
            var12 = true;
         } else {
            var17 = true;
            if (var16 == null) {
               var16 = var15;
            } else if (var16 != var15) {
               return false;
            }
         }
      }

      if (!var17) {
         return true;
      } else if (!var12 && active(var16)) {
         for (BlockPos var20 : var8) {
            if (!isPlaced(var16, var20)) {
               return false;
            }
         }

         for (BlockPos var21 : var9) {
            if (!isPlaced(var16, var21)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onPistonMoved(Pre var0) {
      if (var0.getLevel() instanceof Level var1 && !var1.isClientSide) {
         ensureLoaded();
         if (!APTS.isEmpty()) {
            FLPVHousing.Apt var10 = at(var1, var0.getPos());
            if (var10 != null) {
               Direction var3 = var0.getDirection();
               boolean var4 = var0.getPistonMoveType() == PistonMoveType.EXTEND;
               PistonStructureResolver var5 = new PistonStructureResolver(var1, var0.getPos(), var3, var4);
               if (var5.resolve()) {
                  Direction var6 = var4 ? var3 : var3.getOpposite();

                  for (BlockPos var8 : var5.getToDestroy()) {
                     untrack(var10, var8);
                  }

                  ArrayList<BlockPos> var11 = new ArrayList<>(var5.getToPush());

                  for (BlockPos var9 : var11) {
                     untrack(var10, var9);
                  }

                  for (BlockPos var14 : var11) {
                     track(var10, var14.relative(var6));
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onFluid(FluidPlaceBlockEvent var0) {
      if (var0.getLevel() instanceof Level var1 && !var1.isClientSide) {
         ensureLoaded();
         if (!APTS.isEmpty()) {
            FLPVHousing.Apt var4 = at(var1, var0.getPos());
            FLPVHousing.Apt var3 = at(var1, var0.getLiquidPos());
            if (var4 != var3) {
               var0.setCanceled(true);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         FLPVHousing.Apt var3 = ofOwner(var1.getUUID());
         if (var3 != null) {
            if (!var3.ownerName.equals(var1.getGameProfile().getName())) {
               var3.ownerName = var1.getGameProfile().getName();
               markDirty();
            }

            if (var3.paidUntil - now() <= 86400000L) {
               remind(var1, var3);
            }
         }

         if (DELIVERIES.containsKey(var1.getUUID())) {
            var1.sendSystemMessage(Component.literal("§6[Жильё] §fУ управляющего жилыми зонами вас ждут покупки."));
         }

         FLPVApps.send(var1, "home", 5, FLPVHousing::writePlots);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         revoke(var1);
         OFFERS.remove(var1.getUUID());
         OFFERS.values().removeIf(var1x -> var1x.from.equals(var1.getUUID()));
      }
   }

   @SubscribeEvent
   public static void onGameMode(PlayerChangeGameModeEvent var0) {
      GRANTED.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent var0) {
      MinecraftServer var1 = var0.getServer();
      if (var1 != null) {
         for (ServerPlayer var3 : var1.getPlayerList().getPlayers()) {
            revoke(var3);
         }
      }

      GRANTED.clear();
      if (loaded) {
         save();
      }

      loaded = false;
   }

   public static String describe(FLPVHousing.Apt var0) {
      long var1 = var0.paidUntil - now();
      return var0.ownerName
         + ": "
         + var0.dim
         + " чанк "
         + var0.cx
         + " "
         + var0.cz
         + " (блоки "
         + (var0.cx << 4)
         + ".."
         + ((var0.cx << 4) + 15)
         + ", "
         + (var0.cz << 4)
         + ".."
         + ((var0.cz << 4) + 15)
         + "), "
         + (var1 > 0L ? "осталось " + duration(var1) : "срок истёк, освободится через " + duration(var1 + graceMs()))
         + ", доверенных "
         + var0.trust.size()
         + ", блоков "
         + var0.placedSet().size();
   }

   public static synchronized void addDays(FLPVHousing.Apt var0, int var1) {
      var0.paidUntil = Math.max(now(), var0.paidUntil) + var1 * 86400000L;
      var0.notified = 0;
      plotsChanged();
      save();
   }

   public static synchronized void resetForTests() {
      APTS.clear();
      BY_OWNER.clear();
      OFFERS.clear();
      DELIVERIES.clear();
      CLEARS.clear();
      GRANTED.clear();
      LAST_BUY.clear();
      testShiftMs = 0L;
      loaded = true;
   }

   public static synchronized void reloadForTests() {
      loaded = false;
      ensureLoaded();
   }

   public static int deliveriesForTests(UUID var0) {
      List var1 = DELIVERIES.get(var0);
      return var1 == null ? 0 : var1.size();
   }

   public static int clearsForTests() {
      return (int)CLEARS.stream().filter(var0 -> var0.doneAt == 0L).count();
   }

   public static void tickForTests(MinecraftServer var0) {
      tickBuild(var0);
      tickRent(var0);
      tickClears(var0);
   }

   public static synchronized void addForTests(FLPVHousing.Apt var0) {
      ensureLoaded();
      index(var0);
   }

   public static String blockedWhyForTests(ServerLevel var0, int var1, int var2, double var3) {
      return blockedWhy(var0, var1, var2, var3);
   }

   public static FLPVHousing.Offer offerForTests(UUID var0) {
      return OFFERS.get(var0);
   }

   public static final class Apt {
      public String owner = "";
      public String ownerName = "";
      public String dim = "minecraft:overworld";
      public int cx;
      public int cz;
      public long rentedAt;
      public long paidUntil;
      public int notified;
      public Map<String, Integer> trust = new LinkedHashMap<>();
      public Map<String, String> names = new HashMap<>();
      public long[] placed = new long[0];
      public int baseY = Integer.MIN_VALUE;
      FLPVPlotMap map;
      transient Set<Long> placedSet;

      UUID ownerId() {
         try {
            return UUID.fromString(this.owner);
         } catch (IllegalArgumentException var2) {
            return new UUID(0L, 0L);
         }
      }

      Set<Long> placedSet() {
         if (this.placedSet == null) {
            this.placedSet = new HashSet<>();
            if (this.placed != null) {
               for (long var4 : this.placed) {
                  this.placedSet.add(var4);
               }
            }
         }

         return this.placedSet;
      }

      public long chunkKey() {
         return ChunkPos.asLong(this.cx, this.cz);
      }
   }

   static final class Clear {
      String dim = "";
      long[] pos = new long[0];
      int cx;
      int cz;
      FLPVPlotMap map;
      transient int passes;
      transient long doneAt;
   }

   record Offer(UUID from, String fromName, UUID to, String toName, long until) {
   }

   static final class Store {
      int version = 1;
      List<FLPVHousing.Apt> apts = new ArrayList<>();
      List<FLPVHousing.Clear> clears = new ArrayList<>();
      Map<String, List<String>> deliveries = new HashMap<>();
   }
}
