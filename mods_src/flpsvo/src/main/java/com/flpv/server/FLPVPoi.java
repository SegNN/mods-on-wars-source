package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.block.WardrobeBlock;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.economy.FLPVFactoryPlant;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.hangar.FLPVGarageTerminals;
import com.flpv.industry.FLPVIndustry;
import com.flpv.kit.KitFaction;
import com.flpv.kit.KitLockerBlock;
import com.flpv.lumber.FLPVLumber;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcZones;
import com.flpv.supplier.FLPVGrid;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPoi {
   private static FLPVPoi.FileState state;
   private static boolean dirty;
   private static WeakReference<MinecraftServer> checkedFor = new WeakReference<>(null);
   private static final Map<Long, Long> LOOKED = new HashMap<>();
   private static final long LOOK_AGAIN_MS = 20000L;
   private static final FLPVPoi.Kind[] NAVIGATOR = new FLPVPoi.Kind[]{
      FLPVPoi.Kind.MINE,
      FLPVPoi.Kind.LUMBER,
      FLPVPoi.Kind.PLANT,
      FLPVPoi.Kind.TRUCKER,
      FLPVPoi.Kind.WAREHOUSE,
      FLPVPoi.Kind.CHECKPOINT,
      FLPVPoi.Kind.HOUSING,
      FLPVPoi.Kind.LICENSER,
      FLPVPoi.Kind.RECRUITER,
      FLPVPoi.Kind.TRAINING
   };

   private FLPVPoi() {
   }

   private static synchronized FLPVPoi.FileState state() {
      if (state == null) {
         FLPVPoi.FileState var0 = FLPVJson.read(FLPVJson.dir().resolve("poi.json"), FLPVPoi.FileState.class);
         state = var0 == null ? new FLPVPoi.FileState() : var0;
         if (state.npcs == null) {
            state.npcs = new HashMap<>();
         }
      }

      return state;
   }

   private static synchronized void save() {
      if (dirty) {
         FLPVJson.write(FLPVJson.dir().resolve("poi.json"), state(), true);
         dirty = false;
      }
   }

   public static synchronized void resetForTests() {
      state = new FLPVPoi.FileState();
      dirty = false;
   }

   private static FLPVPoi.Kind kindOf(FLPVDummyEntity var0) {
      return switch (var0.npcRole()) {
         case 1 -> FLPVPoi.Kind.RECRUITER;
         default -> null;
         case 3 -> FLPVPoi.Kind.MINE;
         case 4 -> FLPVPoi.Kind.WAREHOUSE;
         case 5 -> FLPVPoi.Kind.HELPER;
         case 6 -> FLPVPoi.Kind.PLANT;
         case 7 -> FLPVPoi.Kind.TRUCKER;
         case 8 -> FLPVPoi.Kind.PEREBIV;
         case 11 -> FLPVPoi.Kind.LICENSER;
         case 12 -> FLPVPoi.Kind.HOUSING;
         case 14 -> FLPVPoi.Kind.LUMBER;
         case 15 -> FLPVPoi.Kind.RENT;
      };
   }

   @SubscribeEvent
   public static void join(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && var0.getEntity() instanceof FLPVDummyEntity var1) {
         remember(var1);
      }
   }

   public static synchronized void remember(FLPVDummyEntity var0) {
      FLPVPoi.Kind var1 = kindOf(var0);
      if (var1 != null && var0.level() instanceof ServerLevel var2) {
         FLPVPoi.Npc var6 = new FLPVPoi.Npc();
         var6.kind = var1.name();
         var6.dim = var2.dimension().location().toString();
         var6.x = var0.getX();
         var6.y = var0.getY();
         var6.z = var0.getZ();
         FLPVTeam var4 = FLPVTeam.byId(var0.getFactionId());
         var6.side = var4.isPlayable() ? var4.configName() : "";
         var6.pmc = var0.pmcOrg() == null ? "" : var0.pmcOrg();
         if (var6.pmc.isEmpty() && var1 == FLPVPoi.Kind.WAREHOUSE && var0.getUnitId() == 100) {
            var6.pmc = "*";
         }

         var6.seen = true;
         FLPVPoi.Npc var5 = state().npcs.put(var0.getUUID().toString(), var6);
         if (var5 == null
            || Math.abs(var5.x - var6.x) > 1.0
            || Math.abs(var5.z - var6.z) > 1.0
            || !var5.kind.equals(var6.kind)
            || !var6.pmc.equals(var5.pmc == null ? "" : var5.pmc)) {
            dirty = true;
            save();
         }
      }
   }

   @SubscribeEvent
   public static void leave(EntityLeaveLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && var0.getEntity() instanceof FLPVDummyEntity var1) {
         RemovalReason var6 = var1.getRemovalReason();
         if (var6 != null && var6.shouldDestroy()) {
            synchronized (FLPVPoi.class) {
               if (state().npcs.remove(var1.getUUID().toString()) != null) {
                  dirty = true;
                  save();
               }
            }
         }
      }
   }

   static synchronized void forgetGone(MinecraftServer var0) {
      if (checkedFor.get() != var0) {
         checkedFor = new WeakReference<>(var0);
         checkFiles(var0);
         FLPVPlacesCheck.terminals(var0);
      }

      FLPVPlacesCheck.look(var0);
      Iterator var1 = state().npcs.entrySet().iterator();

      while (var1.hasNext()) {
         Entry var2 = (Entry)var1.next();
         FLPVPoi.Npc var3 = (FLPVPoi.Npc)var2.getValue();
         if (!FLPVPoi.Kind.WARDROBE.name().equals(var3.kind)) {
            ResourceLocation var4 = ResourceLocation.tryParse(var3.dim);
            ServerLevel var5 = var4 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, var4));
            int var6 = Mth.floor(var3.x) >> 4;
            int var7 = Mth.floor(var3.z) >> 4;
            if (var5 != null && var5.getChunkSource().getChunkNow(var6, var7) != null && var5.areEntitiesLoaded(ChunkPos.asLong(var6, var7))) {
               boolean var8;
               try {
                  var8 = var5.getEntity(UUID.fromString((String)var2.getKey())) != null;
               } catch (IllegalArgumentException var10) {
                  var8 = false;
               }

               var3.missing = var8 ? 0 : var3.missing + 1;
               if (var3.missing >= 2) {
                  var1.remove();
                  dirty = true;
                  FLPV.LOGGER
                     .info("[FLPV] places: the {} at {} {} {} is not there any more, forgotten", new Object[]{var3.kind, (int)var3.x, (int)var3.y, (int)var3.z});
               }
            }
         }
      }

      save();
   }

   private static void checkFiles(MinecraftServer var0) {
      ArrayList var1 = new ArrayList();
      Iterator var2 = state().npcs.entrySet().iterator();

      while (true) {
         Entry var3;
         FLPVPoi.Npc var4;
         UUID var5;
         while (true) {
            if (!var2.hasNext()) {
               FLPVPlacesCheck.run(var0, var1, var2x -> forget(var0, var2x, var1.size()));
               return;
            }

            var3 = (Entry)var2.next();
            var4 = (FLPVPoi.Npc)var3.getValue();
            if (!var4.seen && var4.dim != null) {
               var5 = null;
               if (FLPVPoi.Kind.WARDROBE.name().equals(var4.kind)) {
                  break;
               }

               try {
                  var5 = UUID.fromString((String)var3.getKey());
                  break;
               } catch (IllegalArgumentException var7) {
               }
            }
         }

         var1.add(
            new FLPVPlacesCheck.Ask(
               (String)var3.getKey(), var4.dim, Mth.floor(var4.x), Mth.floor(var4.y), Mth.floor(var4.z), var5, FLPVPoi::dressingSection
            )
         );
      }
   }

   private static synchronized void forget(MinecraftServer var0, List<FLPVPlacesCheck.Ask> var1, int var2) {
      int var3 = 0;

      for (FLPVPlacesCheck.Ask var5 : var1) {
         FLPVPoi.Npc var6 = state().npcs.get(var5.key());
         ServerLevel var7 = FLPVPlacesCheck.level(var0, var5.dim());
         if (var6 != null
            && !var6.seen
            && (var7 == null || var5.npc() == null || var7.getEntity(var5.npc()) == null)
            && (var5.npc() != null || var7 == null || var7.getChunkSource().getChunkNow(var5.x() >> 4, var5.z() >> 4) == null)) {
            state().npcs.remove(var5.key());
            dirty = true;
            var3++;
            FLPV.LOGGER.info("[FLPV] places: no {} at {} {} {} in the files of the world, forgotten", new Object[]{var6.kind, var5.x(), var5.y(), var5.z()});
         }
      }

      FLPV.LOGGER.info("[FLPV] places: {} records checked in the files of the world, {} forgotten, {} left", new Object[]{var2, var3, state().npcs.size()});
      save();
   }

   private static FLPVTeam mineSide(FLPVPoi.Npc var0) {
      Zone var1 = FLPVIndustry.industryAt(var0.dim, var0.x, var0.y, var0.z);
      FLPVTeam var2 = var1 == null ? FLPVTeam.NONE : FLPVIndustry.sideOf(var1);
      if (var1 != null && !var2.isPlayable()) {
         var2 = FLPVTeam.parse(var1.side);
      }

      return var2.isPlayable() ? var2 : FLPVTeam.parse(var0.side);
   }

   private static boolean foreign(FLPVPoi.Npc var0, FLPVTeam var1) {
      if (!var0.side.isEmpty()) {
         return !var0.side.equals(var1.configName());
      } else {
         FLPVTeam var2 = FLPVAreas.sideAt(var0.dim, var0.x, var0.y, var0.z);
         if (var2.isPlayable()) {
            return var2 != var1;
         } else {
            FLPVSpawns.SpawnPos var3 = FLPVSpawns.getBaseSpawn(var1.configName());
            FLPVSpawns.SpawnPos var4 = FLPVSpawns.getBaseSpawn((var1 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED).configName());
            return var3 != null && var4 != null && dist2(var4.x(), var4.z(), var0.x, var0.z) < dist2(var3.x(), var3.z(), var0.x, var0.z);
         }
      }
   }

   private static FLPVPoi.Npc workerOf(Zone var0, FLPVPoi.Kind var1) {
      String var2 = var0.side != null && var0.side.startsWith("pmc:") ? var0.side.substring("pmc:".length()) : "";
      FLPVPoi.Npc var3 = null;
      double var4 = 40000.0;

      for (FLPVPoi.Npc var7 : state().npcs.values()) {
         if (var7.kind.equals(var1.name()) && (var0.dimension == null || var0.dimension.equals(var7.dim)) && var2.equals(var7.pmc == null ? "" : var7.pmc)) {
            double var8 = off2(var0, var7.x, var7.z);
            if (!(var8 >= var4)) {
               boolean var10 = false;

               for (Zone var12 : FLPVZones.all()) {
                  if (var12 != var0 && var12.type == var0.type && Objects.equals(var12.dimension, var0.dimension) && off2(var12, var7.x, var7.z) < var8) {
                     var10 = true;
                  }
               }

               if (!var10) {
                  var3 = var7;
                  var4 = var8;
               }
            }
         }
      }

      return var3;
   }

   private static double off2(Zone var0, double var1, double var3) {
      double var5 = Math.max(0.0, Math.max(var0.minX - var1, var1 - var0.maxX));
      double var7 = Math.max(0.0, Math.max(var0.minZ - var3, var3 - var0.maxZ));
      return var5 * var5 + var7 * var7;
   }

   static synchronized double[] spotOf(Zone var0) {
      if (var0.type == ZoneType.FACTORY) {
         return FLPVFactoryPlant.machineBox(var0);
      } else {
         FLPVPoi.Kind var1 = var0.type == ZoneType.MINE ? FLPVPoi.Kind.MINE : (var0.type == ZoneType.LUMBER ? FLPVPoi.Kind.LUMBER : null);
         FLPVPoi.Npc var2 = var1 == null ? null : workerOf(var0, var1);
         return var2 == null ? null : new double[]{var2.x - 1.0, var2.z - 1.0, var2.x + 1.0, var2.z + 1.0};
      }
   }

   private static FLPVPoi.Target worker(FLPVPoi.Npc var0, FLPVPoi.Kind var1) {
      return new FLPVPoi.Target(
         var1 == FLPVPoi.Kind.MINE ? "ШАХТЁР" : (var1 == FLPVPoi.Kind.LUMBER ? "ЛЕСОРУБ" : var1.label.toUpperCase(Locale.ROOT)), var0.x, var0.z, var0.y
      );
   }

   private static FLPVPoi.Target plant(ServerPlayer var0, Zone var1) {
      double[] var2 = FLPVFactoryPlant.machineFor(var1, var0);
      return var2 != null
         ? new FLPVPoi.Target("СТАНОК ЗАВОДА", var2[0], var2[2], var2[1])
         : new FLPVPoi.Target(FLPVPoi.Kind.FACTORY.label.toUpperCase(Locale.ROOT), (var1.minX + var1.maxX) / 2.0, (var1.minZ + var1.maxZ) / 2.0);
   }

   private static FLPVPoi.Target lumber(ServerPlayer var0, FLPVTeam var1, FLPVOrgs.Org var2) {
      String var3 = var0.level().dimension().location().toString();
      String var4 = FLPVPoi.Kind.LUMBER.label.toUpperCase(Locale.ROOT);
      double[] var5 = null;
      if (Level.OVERWORLD.location().toString().equals(var3)) {
         FLPVLumber.Site var6 = FLPVLumber.config().sites.get(var2 != null ? "pmc" : var1.configName());
         if (var6 != null) {
            var5 = var6.store;
         }
      }

      Zone var20 = null;
      double var7 = Double.MAX_VALUE;

      for (Zone var10 : FLPVZones.all()) {
         if (var10.type == ZoneType.LUMBER
            && (var10.dimension == null || var10.dimension.equals(var3))
            && (var10.side == null || var10.side.isEmpty() || var10.side.equals(var2 != null ? "pmc:" + var2.id : var1.configName()))) {
            double var11 = var5 != null ? off2(var10, var5[0], var5[2]) : off2(var10, var0.getX(), var0.getZ());
            if (var11 < var7) {
               var7 = var11;
               var20 = var10;
            }
         }
      }

      double var21 = var5 != null ? var5[0] : (var20 != null ? (var20.minX + var20.maxX) / 2.0 : var0.getX());
      double var22 = var5 != null ? var5[2] : (var20 != null ? (var20.minZ + var20.maxZ) / 2.0 : var0.getZ());
      FLPVPoi.Npc var13 = null;
      double var14 = var5 == null && var20 == null ? Double.MAX_VALUE : 90000.0;

      for (FLPVPoi.Npc var17 : state().npcs.values()) {
         if (FLPVPoi.Kind.LUMBER.name().equals(var17.kind) && var17.dim.equals(var3)) {
            double var18 = dist2(var21, var22, var17.x, var17.z);
            if (var18 < var14) {
               var14 = var18;
               var13 = var17;
            }
         }
      }

      if (var13 != null) {
         return worker(var13, FLPVPoi.Kind.LUMBER);
      } else if (var5 != null) {
         return new FLPVPoi.Target(var4, var5[0], var5[2], var5[1]);
      } else {
         return var20 == null ? null : new FLPVPoi.Target(var4, var21, var22);
      }
   }

   private static boolean dressingSection(BlockState var0) {
      return var0.getBlock() instanceof WardrobeBlock || var0.getBlock() instanceof KitLockerBlock;
   }

   public static synchronized void rememberDressing(ServerLevel var0, BlockPos var1) {
      String var2 = var0.dimension().location().toString();
      String var3 = "wardrobe:" + var2 + ":" + var1.asLong();
      if (!state().npcs.containsKey(var3)) {
         FLPVPoi.Npc var4 = new FLPVPoi.Npc();
         var4.kind = FLPVPoi.Kind.WARDROBE.name();
         var4.dim = var2;
         var4.x = var1.getX() + 0.5;
         var4.y = var1.getY();
         var4.z = var1.getZ() + 0.5;
         if (var0.getBlockState(var1).getBlock() instanceof KitLockerBlock var5) {
            var4.side = var5.faction == KitFaction.RF ? FLPVTeam.RED.configName() : (var5.faction == KitFaction.NATO ? FLPVTeam.BLUE.configName() : "");
         }

         state().npcs.put(var3, var4);
         dirty = true;
         save();
      }
   }

   public static void findDressing(ServerPlayer var0) {
      findDressing(var0.serverLevel(), var0.chunkPosition().x, var0.chunkPosition().z);
   }

   private static double[] spawnOf(ServerPlayer var0, FLPVTeam var1) {
      double[] var2 = FLPVPmcZones.spawnOf(var0);
      if (var2 != null) {
         return var2;
      } else {
         FLPVSpawns.SpawnPos var3 = var1.isPlayable() && var0.level().dimension() == Level.OVERWORLD ? FLPVSpawns.getBaseSpawn(var1.configName()) : null;
         return var3 == null ? null : new double[]{var3.x(), var3.y(), var3.z()};
      }
   }

   private static void findDressing(ServerLevel var0, int var1, int var2) {
      for (int var3 = -5; var3 <= 5; var3++) {
         for (int var4 = -5; var4 <= 5; var4++) {
            LevelChunk var5 = var0.getChunkSource().getChunkNow(var1 + var3, var2 + var4);
            if (var5 != null) {
               LevelChunkSection[] var6 = var5.getSections();

               for (int var7 = 0; var7 < var6.length; var7++) {
                  if (!var6[var7].hasOnlyAir() && var6[var7].getStates().maybeHas(FLPVPoi::dressingSection)) {
                     int var8 = var5.getSectionYFromSectionIndex(var7) << 4;

                     for (int var9 = 0; var9 < 16; var9++) {
                        for (int var10 = 0; var10 < 16; var10++) {
                           for (int var11 = 0; var11 < 16; var11++) {
                              BlockState var12 = var6[var7].getBlockState(var11, var9, var10);
                              if (dressingSection(var12)) {
                                 BlockPos var13 = new BlockPos(var5.getPos().getMinBlockX() + var11, var8 + var9, var5.getPos().getMinBlockZ() + var10);
                                 if (!dressingSection(var0.getBlockState(var13.below()))) {
                                    rememberDressing(var0, var13);
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static FLPVPoi.Target nearestDressing(ServerPlayer var0, FLPVTeam var1) {
      ServerLevel var2 = var0.serverLevel();
      String var3 = var2.dimension().location().toString();
      double[] var4 = spawnOf(var0, var1);
      if (var4 != null) {
         int var5 = Mth.floor(var4[0]) >> 4;
         int var6 = Mth.floor(var4[2]) >> 4;
         long var7 = System.currentTimeMillis();
         Long var9 = LOOKED.get(ChunkPos.asLong(var5, var6));
         if ((var9 == null || var7 - var9 > 20000L) && var2.getChunkSource().getChunkNow(var5, var6) != null) {
            LOOKED.put(ChunkPos.asLong(var5, var6), var7);
            findDressing(var2, var5, var6);
         }
      }

      double var20 = var4 == null ? var0.getX() : var4[0];
      double var21 = var4 == null ? var0.getY() : var4[1];
      double var22 = var4 == null ? var0.getZ() : var4[2];
      FLPVPoi.Target var11 = null;
      double var12 = Double.MAX_VALUE;
      Iterator var14 = state().npcs.values().iterator();

      while (var14.hasNext()) {
         FLPVPoi.Npc var15 = (FLPVPoi.Npc)var14.next();
         if (FLPVPoi.Kind.WARDROBE.name().equals(var15.kind) && var15.dim.equals(var3)) {
            BlockPos var16 = BlockPos.containing(var15.x, var15.y, var15.z);
            LevelChunk var17 = var2.getChunkSource().getChunkNow(var16.getX() >> 4, var16.getZ() >> 4);
            if (var17 != null && !dressingSection(var17.getBlockState(var16))) {
               var14.remove();
               dirty = true;
            } else {
               if (var1.isPlayable()) {
                  if (!var15.side.isEmpty() && !var15.side.equals(var1.configName())) {
                     continue;
                  }

                  FLPVTeam var18 = FLPVAreas.sideAt(var3, var15.x, var15.y, var15.z);
                  if (var18.isPlayable() && var18 != var1) {
                     continue;
                  }
               }

               double var23 = dist2(var20, var22, var15.x, var15.z) + 9.0 * (var21 - var15.y) * (var21 - var15.y);
               if (var23 < var12) {
                  var12 = var23;
                  var11 = new FLPVPoi.Target(FLPVPoi.Kind.WARDROBE.label.toUpperCase(Locale.ROOT), var15.x, var15.z, var15.y);
               }
            }
         }
      }

      return var11;
   }

   private static double dist2(double var0, double var2, double var4, double var6) {
      double var8 = var0 - var4;
      double var10 = var2 - var6;
      return var8 * var8 + var10 * var10;
   }

   public static FLPVPoi.Target nearest(ServerPlayer var0, FLPVPoi.Kind var1) {
      return nearest(var0, var1, FLPVTeams.teamOf(var0));
   }

   public static FLPVPoi.Target nearest(ServerPlayer var0, FLPVPoi.Kind var1, FLPVTeam var2) {
      return nearest(var0, var1, var2, pmcOf(var0));
   }

   public static FLPVOrgs.Org pmcOf(ServerPlayer var0) {
      FLPVOrgs.Org var1 = FLPVOrgs.of(var0.getUUID());
      return var1 != null && var1.isPmc() ? var1 : null;
   }

   public static synchronized FLPVPoi.Target nearest(ServerPlayer var0, FLPVPoi.Kind var1, FLPVTeam var2, FLPVOrgs.Org var3) {
      if (var3 != null && pmcOwnKind(var1)) {
         return nearestPmc(var0, var1, var3);
      } else if (var1 == FLPVPoi.Kind.LUMBER) {
         return lumber(var0, var2, var3);
      } else if (var2.isPlayable()
         || var0.hasPermissions(2)
         || var1 != FLPVPoi.Kind.BASE && var1 != FLPVPoi.Kind.CHECKPOINT && var1 != FLPVPoi.Kind.HANGAR && var1 != FLPVPoi.Kind.WAREHOUSE) {
         String var4 = var0.level().dimension().location().toString();
         double var5 = var0.getX();
         double var7 = var0.getZ();
         FLPVPoi.Target var9 = null;
         double var10 = Double.MAX_VALUE;
         switch (var1) {
            case FACTORY:
               Zone var28 = null;

               for (Zone var41 : FLPVZones.all()) {
                  if (var41.type == ZoneType.FACTORY
                     && (var41.dimension == null || var41.dimension.equals(var4))
                     && (var41.side == null || var41.side.isEmpty() || !var2.isPlayable() || var41.side.equals(var2.configName()))) {
                     double var47 = (var41.minX + var41.maxX) / 2.0;
                     double var53 = (var41.minZ + var41.maxZ) / 2.0;
                     double var55 = dist2(var5, var7, var47, var53);
                     if (var55 < var10) {
                        var10 = var55;
                        var28 = var41;
                     }
                  }
               }

               if (var28 != null) {
                  var9 = plant(var0, var28);
               }
               break;
            case MINE:
            case WAREHOUSE:
            case RECRUITER:
            case HELPER:
            case PLANT:
            case LICENSER:
            case HOUSING:
            case RENT:
            case TRUCKER:
            case PEREBIV:
               if (var1 == FLPVPoi.Kind.MINE && var2.isPlayable()) {
                  String var26 = var2 == FLPVTeam.RED ? "mine_3" : (var2 == FLPVTeam.BLUE ? "mine_4" : "");

                  for (Zone var40 : FLPVZones.all()) {
                     if (var40.type == ZoneType.MINE && var26.equalsIgnoreCase(var40.id) && (var40.dimension == null || var40.dimension.equals(var4))) {
                        FLPVPoi.Npc var45 = workerOf(var40, var1);
                        var9 = var45 != null
                           ? worker(var45, var1)
                           : new FLPVPoi.Target(var1.label.toUpperCase(Locale.ROOT), (var40.minX + var40.maxX) / 2.0, (var40.minZ + var40.maxZ) / 2.0);
                     }
                  }

                  if (var9 != null) {
                     break;
                  }
               }

               FLPVPoi.Target var27 = null;
               double var33 = Double.MAX_VALUE;

               for (FLPVPoi.Npc var50 : state().npcs.values()) {
                  if (var50.kind.equals(var1.name())
                     && var50.dim.equals(var4)
                     && (var50.pmc == null || var50.pmc.isEmpty())
                     && (var50.side.isEmpty() || !var2.isPlayable() || var50.side.equals(var2.configName()) || var1 != FLPVPoi.Kind.WAREHOUSE)
                     && (var50.side.isEmpty() || !var2.isPlayable() || var50.side.equals(var2.configName()) || var1 != FLPVPoi.Kind.HOUSING)) {
                     if ((var1 == FLPVPoi.Kind.MINE || var1 == FLPVPoi.Kind.PLANT) && var2.isPlayable()) {
                        FLPVTeam var51 = mineSide(var50);
                        if (var51.isPlayable() ? var51 != var2 : foreign(var50, var2)) {
                           continue;
                        }
                     }

                     double var52 = dist2(var5, var7, var50.x, var50.z);
                     if (var1 != FLPVPoi.Kind.MINE && var1 != FLPVPoi.Kind.PLANT && var2.isPlayable() && foreign(var50, var2)) {
                        if (var52 < var33) {
                           var33 = var52;
                           var27 = worker(var50, var1);
                        }
                     } else if (var52 < var10) {
                        var10 = var52;
                        var9 = worker(var50, var1);
                     }
                  }
               }

               if (var9 == null) {
                  var9 = var27;
               }
               break;
            case CHECKPOINT:
            case BASE:
               String var25 = FLPVAreas.teamId(var2);
               FLPVAreas.Kind var31 = var1 == FLPVPoi.Kind.CHECKPOINT ? FLPVAreas.Kind.CHECKPOINT : FLPVAreas.Kind.BASE;

               for (FLPVAreas.Area var43 : FLPVAreas.all()) {
                  if (var43.kind() == var31
                     && (var43.dimension == null || var43.dimension.equals(var4))
                     && (var43.team == null || var43.team.isEmpty() || var25 == null || var43.team.equals(var25) || !var2.isPlayable())) {
                     double var48 = (var43.minX + var43.maxX) / 2.0;
                     double var54 = (var43.minZ + var43.maxZ) / 2.0;
                     double var56 = dist2(var5, var7, var48, var54);
                     if (var56 < var10) {
                        var10 = var56;
                        var9 = new FLPVPoi.Target(var1.label.toUpperCase(Locale.ROOT), var48, var54);
                     }
                  }
               }

               if (var1 == FLPVPoi.Kind.CHECKPOINT || var1 == FLPVPoi.Kind.BASE) {
                  ZoneType var39 = var1 == FLPVPoi.Kind.CHECKPOINT ? ZoneType.CHECKPOINT : ZoneType.BASE;

                  for (Zone var49 : FLPVZones.all()) {
                     if (var49.type == var39 && (var49.dimension == null || var49.dimension.equals(var4))) {
                        double var17 = (var49.minX + var49.maxX) / 2.0;
                        double var19 = (var49.minZ + var49.maxZ) / 2.0;
                        double var21 = dist2(var5, var7, var17, var19);
                        if (var21 < var10) {
                           var10 = var21;
                           var9 = new FLPVPoi.Target(var1.label.toUpperCase(Locale.ROOT), var17, var19);
                        }
                     }
                  }
               }
               break;
            case CRATEZONE:
            case SPAWN:
            case TRAINING:
               ZoneType var24 = var1 == FLPVPoi.Kind.CRATEZONE ? ZoneType.CRATE_DROP : (var1 == FLPVPoi.Kind.TRAINING ? ZoneType.TRAINING : ZoneType.SPAWN);
               boolean var30 = false;
               if (var1 == FLPVPoi.Kind.TRAINING) {
                  for (Zone var15 : FLPVZones.all()) {
                     if (var15.type == ZoneType.TRAINING
                        && (var15.dimension == null || var15.dimension.equals(var4))
                        && (var15.side == null || var15.side.isEmpty() || !var2.isPlayable() || var15.side.equals(var2.configName()))) {
                        var30 = true;
                     }
                  }
               }

               for (Zone var42 : FLPVZones.all()) {
                  if ((var42.type == var24 || var1 == FLPVPoi.Kind.TRAINING && !var30 && var42.type == ZoneType.RANGE)
                     && (var42.dimension == null || var42.dimension.equals(var4))
                     && (
                        var1 != FLPVPoi.Kind.TRAINING
                           || var42.side == null
                           || var42.side.isEmpty()
                           || !var2.isPlayable()
                           || var42.side.equals(var2.configName())
                     )) {
                     double var16 = (var42.minX + var42.maxX) / 2.0;
                     double var18 = (var42.minZ + var42.maxZ) / 2.0;
                     double var20 = dist2(var5, var7, var16, var18);
                     if (var20 < var10) {
                        var10 = var20;
                        var9 = new FLPVPoi.Target(var1.label.toUpperCase(Locale.ROOT), var16, var18);
                     }
                  }
               }
               break;
            case WARDROBE:
               var9 = nearestDressing(var0, var2);
               break;
            case HANGAR:
               for (FLPVGarageTerminals.Entry var29 : FLPVGarageTerminals.all()) {
                  if (!var29.air
                     && !var29.gone
                     && var29.dim.equals(var4)
                     && (var29.side.isEmpty() || !var2.isPlayable() || var29.side.equals(var2.configName()))) {
                     double var35 = dist2(var5, var7, var29.x + 0.5, var29.z + 0.5);
                     if (var35 < var10) {
                        var10 = var35;
                        var9 = new FLPVPoi.Target("ТЕРМИНАЛ ТЕХНИКИ", var29.x + 0.5, var29.z + 0.5);
                     }
                  }
               }
               break;
            case CAPTURE:
               FLPVCapture.Active var12 = FLPVCapture.active();
               int[] var13 = var12 == null ? null : FLPVGrid.parse(var12.cell);
               if (var13 != null) {
                  double[] var14 = FLPVGrid.area(new FLPVGrid.Cell(var13[0], var13[1]));
                  var9 = new FLPVPoi.Target("КВАДРАТ " + var12.cell, (var14[0] + var14[2]) / 2.0, (var14[1] + var14[3]) / 2.0);
               }
         }

         return var9;
      } else {
         return null;
      }
   }

   static synchronized List<double[]> newcomerWays(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      if (var2.isPlayable() && pmcOf(var0) == null && var0.level().dimension() == Level.OVERWORLD) {
         String var3 = var0.level().dimension().location().toString();
         FLPVSpawns.SpawnPos var4 = FLPVSpawns.getBaseSpawn(var2.configName());
         FLPVPoi.Target var5 = var4 == null ? nearest(var0, FLPVPoi.Kind.BASE, var2, null) : new FLPVPoi.Target("", var4.x(), var4.z());
         double var6 = var5 == null ? var0.getX() : var5.x();
         double var8 = var5 == null ? var0.getZ() : var5.z();

         for (Zone var11 : FLPVZones.all()) {
            if (var11.type == ZoneType.FACTORY
               && (var11.dimension == null || var11.dimension.equals(var3))
               && var1.size() < 12
               && (var11.side == null || var11.side.isEmpty() || var11.side.equals(var2.configName()))) {
               double[] var12 = FLPVFactoryPlant.machineBox(var11);
               var1.add(
                  var12 != null
                     ? new double[]{var6, var8, (var12[0] + var12[2]) / 2.0, (var12[1] + var12[3]) / 2.0}
                     : new double[]{var6, var8, (var11.minX + var11.maxX) / 2.0, (var11.minZ + var11.maxZ) / 2.0}
               );
            }
         }

         FLPVPoi.Target var13 = nearest(var0, FLPVPoi.Kind.MINE, var2, null);
         FLPVPoi.Target var14 = lumber(var0, var2, null);
         if (var13 != null) {
            var1.add(new double[]{var6, var8, var13.x(), var13.z()});
         }

         if (var14 != null) {
            var1.add(new double[]{var6, var8, var14.x(), var14.z()});
         }

         return var1;
      } else {
         return var1;
      }
   }

   static synchronized List<FLPVPoi.Own> ownPlaces(ServerPlayer var0, List<double[]> var1) {
      ArrayList<FLPVPoi.Own> var2 = new ArrayList<>();
      FLPVTeam var3 = FLPVTeams.teamOf(var0);
      FLPVOrgs.Org var4 = pmcOf(var0);
      if (!var3.isPlayable() && var4 == null) {
         return var2;
      } else {
         String var5 = var0.level().dimension().location().toString();
         double[] var6 = spawnOf(var0, var3);
         FLPVPoi.Target var7 = var6 != null ? new FLPVPoi.Target("БАЗА", var6[0], var6[2], var6[1]) : nearest(var0, FLPVPoi.Kind.BASE, var3, var4);
         if (var7 != null) {
            var2.add(new FLPVPoi.Own(FLPVPoi.Kind.BASE, var7));
         }

         String var8 = var4 != null ? "pmc:" + var4.id : var3.configName();

         for (Zone var10 : FLPVZones.all()) {
            if (var10.type == ZoneType.FACTORY
               && (var10.dimension == null || var10.dimension.equals(var5))
               && var2.size() < 13
               && (var4 != null ? var8.equals(var10.side) : var10.side == null || var10.side.isEmpty() || var10.side.equals(var8))) {
               FLPVPoi.Target var11 = plant(var0, var10);
               var2.add(
                  new FLPVPoi.Own(
                     FLPVPoi.Kind.FACTORY,
                     new FLPVPoi.Target(var10.name != null && !var10.name.isBlank() ? var10.name : "Завод", var11.x(), var11.z(), var11.y())
                  )
               );
            }
         }

         for (FLPVPoi.Kind var12 : NAVIGATOR) {
            FLPVPoi.Target var13 = nearest(var0, var12, var3, var4);
            if (var13 != null) {
               var2.add(new FLPVPoi.Own(var12, var13));
            }
         }

         var2.removeIf(
            var1x -> var1.stream()
               .anyMatch(var1xx -> var1x.at.x() >= var1xx[0] && var1x.at.x() <= var1xx[2] && var1x.at.z() >= var1xx[1] && var1x.at.z() <= var1xx[3])
         );
         return var2;
      }
   }

   static synchronized long placesHash() {
      long var0 = 11L;

      for (FLPVPoi.Npc var3 : state().npcs.values()) {
         if (!FLPVPoi.Kind.WARDROBE.name().equals(var3.kind)) {
            var0 += ((Math.round(var3.x / 16.0) * 3L + Math.round(var3.z / 16.0) * 7L) * 31L + var3.kind.hashCode()) * 31L + (var3.side + var3.pmc).hashCode();
         }
      }

      return var0;
   }

   private static boolean pmcOwnKind(FLPVPoi.Kind var0) {
      return switch (var0) {
         case FACTORY, MINE, WAREHOUSE, HELPER, PLANT, CHECKPOINT, BASE, CRATEZONE, HANGAR -> true;
         default -> false;
      };
   }

   private static void addZone(List<FLPVPoi.Target> var0, Zone var1, String var2, String var3) {
      if (var1 != null && (var1.dimension == null || var1.dimension.equals(var2))) {
         var0.add(new FLPVPoi.Target(var3.toUpperCase(Locale.ROOT), (var1.minX + var1.maxX) / 2.0, (var1.minZ + var1.maxZ) / 2.0));
      }
   }

   private static void addNpcs(List<FLPVPoi.Target> var0, FLPVPoi.Kind var1, FLPVOrgs.Org var2, String var3) {
      for (FLPVPoi.Npc var5 : state().npcs.values()) {
         if (var5.kind.equals(var1.name())
            && var5.dim.equals(var3)
            && var5.pmc != null
            && (var2.id.equals(var5.pmc) || var1 == FLPVPoi.Kind.WAREHOUSE && "*".equals(var5.pmc))) {
            var0.add(worker(var5, var1));
         }
      }
   }

   private static synchronized FLPVPoi.Target nearestPmc(ServerPlayer var0, FLPVPoi.Kind var1, FLPVOrgs.Org var2) {
      String var3 = var0.level().dimension().location().toString();
      ArrayList<FLPVPoi.Target> var4 = new ArrayList<>();
      switch (var1) {
         case FACTORY:
            Zone var13 = FLPVPmcZones.get(FLPVPmcZones.Kind.FACTORY, var2.id);
            if (var13 != null && (var13.dimension == null || var13.dimension.equals(var3))) {
               var4.add(plant(var0, var13));
            }
            break;
         case MINE:
            addNpcs(var4, var1, var2, var3);
            if (var4.isEmpty()) {
               addZone(var4, FLPVPmcZones.get(FLPVPmcZones.Kind.MINE, var2.id), var3, var1.label);
            }
            break;
         case WAREHOUSE:
         case HELPER:
         case PLANT:
            addNpcs(var4, var1, var2, var3);
         case RECRUITER:
         case LICENSER:
         case HOUSING:
         case RENT:
         case TRUCKER:
         case PEREBIV:
         case CRATEZONE:
         case SPAWN:
         case TRAINING:
         case WARDROBE:
         default:
            break;
         case CHECKPOINT:
            FLPVAreas.Area var12 = FLPVAreas.getPmc(FLPVAreas.Kind.CHECKPOINT, var2.id);
            if (var12 != null && (var12.dimension == null || var12.dimension.equals(var3))) {
               var4.add(new FLPVPoi.Target(var1.label.toUpperCase(Locale.ROOT), (var12.minX + var12.maxX) / 2.0, (var12.minZ + var12.maxZ) / 2.0));
            }
            break;
         case BASE:
            addZone(var4, FLPVPmcZones.get(FLPVPmcZones.Kind.BASE, var2.id), var3, var1.label);
            break;
         case HANGAR:
            addZone(var4, FLPVPmcZones.get(FLPVPmcZones.Kind.VEHICLES, var2.id), var3, "зона техники");

            for (FLPVGarageTerminals.Entry var6 : FLPVGarageTerminals.all()) {
               if (!var6.air && !var6.gone && var6.dim.equals(var3) && "pmc".equals(var6.side)) {
                  var4.add(new FLPVPoi.Target("ТЕРМИНАЛ ТЕХНИКИ", var6.x + 0.5, var6.z + 0.5));
               }
            }
      }

      FLPVPoi.Target var14 = null;
      double var15 = Double.MAX_VALUE;

      for (FLPVPoi.Target var9 : var4) {
         double var10 = dist2(var0.getX(), var0.getZ(), var9.x(), var9.z());
         if (var10 < var15) {
            var15 = var10;
            var14 = var9;
         }
      }

      return var14;
   }

   public static List<FLPVPoi.Renter> renters() {
      return npcs(FLPVPoi.Kind.RENT);
   }

   static synchronized List<FLPVPoi.Renter> npcs(FLPVPoi.Kind var0) {
      ArrayList var1 = new ArrayList();

      for (FLPVPoi.Npc var3 : state().npcs.values()) {
         if (var0.name().equals(var3.kind)) {
            var1.add(new FLPVPoi.Renter(var3.dim, var3.x, var3.z, FLPVAreas.sideAt(var3.dim, var3.x, var3.y, var3.z)));
         }
      }

      return var1;
   }

   public static List<FLPVPoi.Kind> available(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();

      for (FLPVPoi.Kind var5 : FLPVPoi.Kind.values()) {
         if (nearest(var0, var5) != null) {
            var1.add(var5);
         }
      }

      return var1;
   }

   private static final class FileState {
      Map<String, FLPVPoi.Npc> npcs = new HashMap<>();
   }

   public static enum Kind {
      FACTORY("завод"),
      MINE("шахта"),
      WAREHOUSE("склад"),
      RECRUITER("вербовщик"),
      HELPER("помощник"),
      CHECKPOINT("КПП"),
      BASE("база"),
      CRATEZONE("зона сдачи ящиков"),
      HANGAR("терминал техники"),
      CAPTURE("квадрат захвата"),
      SPAWN("спавн"),
      TRAINING("полигон"),
      PLANT("заводчанин"),
      LICENSER("лицензиар"),
      HOUSING("управляющий жильём"),
      RENT("арендовщик"),
      WARDROBE("шкафчик"),
      TRUCKER("дальнобойщик"),
      LUMBER("лесорубка"),
      PEREBIV("перебойщик");

      public final String label;

      private Kind(String var3) {
         this.label = var3;
      }

      public static FLPVPoi.Kind byId(String var0) {
         if (var0 == null) {
            return null;
         } else {
            for (FLPVPoi.Kind var4 : values()) {
               if (var4.name().equalsIgnoreCase(var0)) {
                  return var4;
               }
            }

            return null;
         }
      }
   }

   private static final class Npc {
      String kind = "";
      String dim = "";
      double x;
      double y;
      double z;
      String side = "";
      String pmc = "";
      transient int missing;
      transient boolean seen;
   }

   public record Own(FLPVPoi.Kind kind, FLPVPoi.Target at) {
   }

   public record Renter(String dim, double x, double z, FLPVTeam side) {
   }

   public record Target(String label, double x, double z, double y) {
      public Target(String var1, double var2, double var4) {
         this(var1, var2, var4, Double.NaN);
      }
   }
}
