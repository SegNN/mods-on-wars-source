package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.FLPVSoundEvents;
import com.flpv.block.FLPVBlocks;
import com.flpv.block.MainTentBlock;
import com.flpv.block.StructureCollisionBlock;
import com.flpv.block.entity.MainTentBlockEntity;
import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.StructureCollisionGeometry;
import com.flpv.data.StructureCollisionShapeIndex;
import com.flpv.data.StructureCollisionWorld;
import com.flpv.economy.FLPVFractureArmor;
import com.flpv.item.FLPVItems;
import com.flpv.network.FLPVBuildPlacedPacket;
import com.flpv.network.FLPVBuildPlacementsSyncPacket;
import com.flpv.network.FLPVBuildRemovedPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.pvd.FLPVPvdPosts;
import com.flpv.pvd.PvdBase;
import com.flpv.pvd.PvdGround;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVBuild {
   public static final List<FLPVBuild.PlacedStructureState> PLACED = new ArrayList<>();
   private static final Map<GlobalPos, FLPVBuild.PlacedStructureState> COLLISION_INDEX = new HashMap<>();
   private static final Map<UUID, Long> STRUCTURE_COOLDOWNS = new HashMap<>();
   private static final Map<UUID, Long> BARRICADE_COOLDOWNS = new HashMap<>();
   private static final Object CLIENT_STATE_LOCK = new Object();
   private static final Map<UUID, Set<Long>> CLIENT_STRUCTURES = new HashMap<>();
   private static final Map<UUID, FLPVBuild.TentTestState> TENT_TESTS = new HashMap<>();
   private static final long STRUCTURE_COOLDOWN_MS = 60000L;
   private static final long BARRICADE_COOLDOWN_MS = 15000L;
   private static final double BUILD_RADIUS = 200.0;
   private static final double BUILD_RADIUS_SQ = 40000.0;
   private static final double CLIENT_SYNC_RADIUS = 256.0;
   private static final double CLIENT_SYNC_RADIUS_SQ = 65536.0;
   private static final double TENT_USE_DISTANCE = 8.0;
   private static final double TENT_USE_DISTANCE_SQ = 64.0;
   private static final String SAVED_DATA_NAME = "flpv_placed_structures";
   private static final double CONSTRUCTION_REACH = 6.0;
   private static final float CONSTRUCTION_PER_PLAYER_TICK = 0.008333334F;
   private static long nextPlacedId = 1L;

   private FLPVBuild() {
   }

   public static FLPVBuild.ZoneCheck checkZone(FLPVTeam var0, double var1, double var3) {
      for (MapBase var6 : FLPVBases.all()) {
         if (var1 >= var6.minX() && var1 <= var6.maxX() && var3 >= var6.minZ() && var3 <= var6.maxZ()) {
            boolean var7 = var0 == FLPVTeam.RED && var6.team() == MapBase.Team.RED || var0 == FLPVTeam.BLUE && var6.team() == MapBase.Team.BLUE;
            if (!var7) {
               return FLPVBuild.ZoneCheck.no("Нельзя строить у вражеской базы.");
            }

            return FLPVBuild.ZoneCheck.ok(FLPVSupply.baseKey(var0), "базы");
         }
      }

      CapturePoint.Owner var12 = var0 == FLPVTeam.RED ? CapturePoint.Owner.RED : CapturePoint.Owner.BLUE;

      for (CapturePoint var14 : FLPVServerPoints.all()) {
         double var8 = var1 - var14.x();
         double var10 = var3 - var14.z();
         if (var8 * var8 + var10 * var10 <= var14.radius() * var14.radius()) {
            if (var14.owner() != var12) {
               return FLPVBuild.ZoneCheck.no("Точка " + Character.toUpperCase(var14.letter()) + " не захвачена вашей командой.");
            }

            return FLPVBuild.ZoneCheck.ok(FLPVSupply.pointKey(var14.letter()), "точки " + Character.toUpperCase(var14.letter()));
         }
      }

      return FLPVBuild.ZoneCheck.no("Вне зоны строительства (нужна своя база или захваченная точка).");
   }

   public static boolean purchase(ServerPlayer var0, String var1, FLPVStructures var2) {
      if (var2 == null) {
         return false;
      } else if (!validateLocationAccess(var0, var1)) {
         return false;
      } else if (!checkBuildCooldown(var0, var2)) {
         return false;
      } else {
         int var3 = var2.cost();
         int var4 = FLPVSupply.get(var1);
         if (var4 < var3) {
            var0.sendSystemMessage(Component.literal("§cНедостаточно MS для «" + var2.title() + "»: нужно " + var3 + ", есть " + var4 + "."));
            return false;
         } else if (!FLPVSupply.spend(var1, var3)) {
            var0.sendSystemMessage(Component.literal("§cНе удалось списать MS."));
            return false;
         } else {
            int var5 = FLPVSupply.get(var1);
            var0.sendSystemMessage(Component.literal("§a«" + var2.title() + "» — списано " + var3 + " MS. Осталось " + var5 + " MS."));
            markBuildCooldown(var0, var2);
            return true;
         }
      }
   }

   public static boolean purchaseFromTent(ServerPlayer var0, String var1, FLPVStructures var2, BlockPos var3) {
      return !validateTentAccess(var0, var1, var3) ? false : purchase(var0, var1, var2);
   }

   private static boolean validateLocationAccess(ServerPlayer var0, String var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      if (!var2.isPlayable()) {
         var0.sendSystemMessage(Component.literal("§cСначала выберите сторону."));
         return false;
      } else {
         String var3 = var1 == null ? "" : var1;
         if (var3.equals(FLPVSupply.baseKey(var2))) {
            return true;
         } else {
            if (var3.startsWith("P_") && var3.length() >= 3) {
               char var4 = Character.toUpperCase(var3.charAt(2));
               CapturePoint.Owner var5 = var2 == FLPVTeam.RED ? CapturePoint.Owner.RED : CapturePoint.Owner.BLUE;

               for (CapturePoint var7 : FLPVServerPoints.all()) {
                  if (Character.toUpperCase(var7.letter()) == var4 && var7.owner() == var5) {
                     return true;
                  }
               }
            }

            var0.sendSystemMessage(Component.literal("§cЭта зона не принадлежит вашей стороне."));
            return false;
         }
      }
   }

   private static boolean validateTentAccess(ServerPlayer var0, String var1, BlockPos var2) {
      if (!validateLocationAccess(var0, var1)) {
         return false;
      } else if (var2 == null) {
         var0.sendSystemMessage(Component.literal("§cПалатка строительства не найдена."));
         return false;
      } else {
         Level var3 = var0.level();
         double var4 = var0.getX() - (var2.getX() + 0.5);
         double var6 = var0.getY() - (var2.getY() + 0.5);
         double var8 = var0.getZ() - (var2.getZ() + 0.5);
         if (!(var4 * var4 + var6 * var6 + var8 * var8 > 64.0) && var3.hasChunkAt(var2)) {
            if (!var3.getBlockState(var2).is((Block)FLPVBlocks.MAIN_TENT.get())) {
               var0.sendSystemMessage(Component.literal("§cПалатка строительства не найдена."));
               return false;
            } else if (var3.getBlockEntity(var2) instanceof MainTentBlockEntity var11 && var11.getLocationKey().equals(var1 == null ? "" : var1)) {
               double var12 = var0.getX() - (var2.getX() + 0.5);
               double var14 = var0.getY() - (var2.getY() + 0.5);
               double var16 = var0.getZ() - (var2.getZ() + 0.5);
               if (var12 * var12 + var14 * var14 + var16 * var16 > 64.0) {
                  var0.sendSystemMessage(Component.literal("§cНужно находиться рядом с палаткой строительства."));
                  return false;
               } else if (enemiesInBuildRadius(var0, var2)) {
                  var0.sendSystemMessage(Component.literal("§cВ зоне есть враги — строительство закрыто."));
                  return false;
               } else {
                  return true;
               }
            } else {
               var0.sendSystemMessage(Component.literal("§cЭта палатка не связана с выбранной зоной."));
               return false;
            }
         } else {
            var0.sendSystemMessage(Component.literal("§cНужно находиться рядом с палаткой строительства."));
            return false;
         }
      }
   }

   private static boolean enemiesInBuildRadius(ServerPlayer var0, BlockPos var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      double var3 = var1.getX() + 0.5;
      double var5 = var1.getZ() + 0.5;

      for (ServerPlayer var8 : var0.serverLevel().players()) {
         if (var8 != var0) {
            FLPVTeam var9 = FLPVTeams.teamOf(var8);
            if (var9.isPlayable() && var9 != var2) {
               double var10 = var8.getX() - var3;
               double var12 = var8.getZ() - var5;
               if (var10 * var10 + var12 * var12 <= 40000.0) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private static boolean checkBuildCooldown(ServerPlayer var0, FLPVStructures var1) {
      long var2 = System.currentTimeMillis();
      long var4;
      synchronized (cooldownMapFor(var1)) {
         var4 = cooldownMapFor(var1).getOrDefault(var0.getUUID(), 0L);
      }

      if (var2 >= var4) {
         return true;
      } else {
         long var6 = (var4 - var2 + 999L) / 1000L;
         var0.sendSystemMessage(Component.literal("§eПерезарядка стройки: " + var6 + "с."));
         return false;
      }
   }

   private static void markBuildCooldown(ServerPlayer var0, FLPVStructures var1) {
      Map var2 = cooldownMapFor(var1);
      synchronized (var2) {
         var2.put(var0.getUUID(), System.currentTimeMillis() + cooldownMillisFor(var1));
      }
   }

   private static Map<UUID, Long> cooldownMapFor(FLPVStructures var0) {
      return var0.category() == FLPVStructures.Category.BARRICADES ? BARRICADE_COOLDOWNS : STRUCTURE_COOLDOWNS;
   }

   private static long cooldownMillisFor(FLPVStructures var0) {
      return var0.category() == FLPVStructures.Category.BARRICADES ? 15000L : 60000L;
   }

   public static FLPVBuild.PlacementResult purchaseAndPlace(
      ServerPlayer var0, String var1, FLPVStructures var2, double var3, double var5, double var7, float var9
   ) {
      return purchaseAndPlace(var0, var1, var2, var3, var5, var7, var9, null);
   }

   public static FLPVBuild.PlacementResult purchaseAndPlace(
      ServerPlayer var0, String var1, FLPVStructures var2, double var3, double var5, double var7, float var9, BlockPos var10
   ) {
      if (var0 != null && !var0.hasPermissions(2)) {
         for (MapBase var12 : FLPVBases.all()) {
            if (var0.getX() >= var12.minX() && var0.getX() <= var12.maxX() && var0.getZ() >= var12.minZ() && var0.getZ() <= var12.maxZ()
               || var3 >= var12.minX() && var3 <= var12.maxX() && var7 >= var12.minZ() && var7 <= var12.maxZ()) {
               var0.sendSystemMessage(Component.literal("§cНа главной базе строительство запрещено."));
               return FLPVBuild.PlacementResult.fail("На главной базе строительство запрещено.");
            }
         }
      }

      if (var2 == null) {
         return FLPVBuild.PlacementResult.fail("Unknown structure.");
      } else if (!var2.appearsInBuildMenu()) {
         return FLPVBuild.PlacementResult.fail("This structure is available only through its command.");
      } else if (!isValidBuildTransform(var3, var5, var7, var9)) {
         return FLPVBuild.PlacementResult.fail("Invalid structure placement transform.");
      } else {
         var9 = canonicalRotation(var9);
         if (!validateTentBuildRadius(var0, var1, var10, var2, var3, var5, var7, var9)) {
            return FLPVBuild.PlacementResult.fail("Нельзя поставить постройку здесь.");
         } else if (!collisionFootprintClear(var0, var2, var3, var5, var7, var9)) {
            return FLPVBuild.PlacementResult.fail("Место занято — постройку нельзя поставить здесь.");
         } else if (!purchase(var0, var1, var2)) {
            return FLPVBuild.PlacementResult.fail("Не удалось разместить постройку.");
         } else {
            FLPVBuild.PlacedStructureState var16 = new FLPVBuild.PlacedStructureState(nextPlacedId(), var2, var3, var5, var7, var9);
            var16.ownerUuid = var0.getUUID();
            var16.team = FLPVTeams.teamOf(var0);
            clearLegacyCollisionFootprint(var0.level(), var16);
            synchronized (PLACED) {
               PLACED.add(var16);
            }

            savePersistentStructures(var0.level());
            broadcastPlacement(var0, var16);
            return FLPVBuild.PlacementResult.ok("Постройка размещена.");
         }
      }
   }

   public static FLPVBuild.PlacedStructureState placeSite(ServerPlayer var0, FLPVStructures var1, double var2, double var4, double var6, float var8) {
      if (var0 != null && var1 != null && isValidBuildTransform(var2, var4, var6, var8)) {
         var8 = canonicalRotation(var8);
         if (!collisionFootprintClear(var0, var1, var2, var4, var6, var8)) {
            return null;
         } else {
            FLPVBuild.PlacedStructureState var9 = new FLPVBuild.PlacedStructureState(nextPlacedId(), var1, var2, var4, var6, var8);
            var9.ownerUuid = var0.getUUID();
            var9.team = FLPVTeams.teamOf(var0);
            clearLegacyCollisionFootprint(var0.level(), var9);
            if (var1.mesh() != null) {
               PvdGround.clear(var0.level(), var1, var2, var4, var6, var9.rotationQuarter);
            }

            synchronized (PLACED) {
               PLACED.add(var9);
            }

            savePersistentStructures(var0.level());
            broadcastPlacement(var0, var9);
            return var9;
         }
      } else {
         return null;
      }
   }

   public static FLPVBuild.PlacementResult placePermanent(
      ServerPlayer var0, FLPVStructures var1, double var2, double var4, double var6, float var8, FLPVTeam var9
   ) {
      if (var0 == null || var1 == null) {
         return FLPVBuild.PlacementResult.fail("Не удалось поставить постройку.");
      } else if (!isValidBuildTransform(var2, var4, var6, var8)) {
         return FLPVBuild.PlacementResult.fail("Некорректная позиция постройки.");
      } else {
         var8 = canonicalRotation(var8);
         if (!collisionFootprintClear(var0, var1, var2, var4, var6, var8)) {
            return FLPVBuild.PlacementResult.fail("Место занято — пункт техобслуживания нельзя поставить здесь.");
         } else {
            FLPVBuild.PlacedStructureState var10 = new FLPVBuild.PlacedStructureState(nextPlacedId(), var1, var2, var4, var6, var8, true, false);
            var10.ownerUuid = var0.getUUID();
            var10.team = var9 != null ? var9 : FLPVTeams.teamOf(var0);
            clearLegacyCollisionFootprint(var0.level(), var10);
            synchronized (PLACED) {
               PLACED.add(var10);
               indexCollisionFootprint(var0.level(), var10);
            }

            savePersistentStructures(var0.level());
            broadcastPlacement(var0, var10);
            return FLPVBuild.PlacementResult.ok("Постоянный пункт техобслуживания поставлен.");
         }
      }
   }

   public static FLPVBuild.TentCommandResult beginTentTest(ServerPlayer var0, BlockPos var1, Direction var2) {
      if (var0 != null && var1 != null && var2 != null) {
         cancelTentTest(var0);
         int var3 = rotationQuarter(var2);
         FLPVBuild.PlacedStructureState var4 = new FLPVBuild.PlacedStructureState(
            nextPlacedId(),
            FLPVStructures.MAIN_TENT_STRUCTURE,
            var1.getX() + 0.5,
            (double)var1.getY(),
            var1.getZ() + 0.5,
            var3 * 90.0F,
            false,
            true
         );
         var4.ownerUuid = var0.getUUID();
         var4.team = FLPVTeams.teamOf(var0);
         synchronized (PLACED) {
            PLACED.add(var4);
            indexCollisionFootprint(var0.level(), var4);
         }

         synchronized (TENT_TESTS) {
            TENT_TESTS.put(var0.getUUID(), new FLPVBuild.TentTestState(var4.id, var1.immutable(), var3, var2, null));
         }

         broadcastPlacement(var0, var4);
         return FLPVBuild.TentCommandResult.ok("Тестовая новая палатка поставлена. Теперь наведись на место старого стола и введи /fp tent tentpos.");
      } else {
         return FLPVBuild.TentCommandResult.fail("Не удалось создать тестовую палатку.");
      }
   }

   public static FLPVBuild.TentCommandResult setTentTestTablePos(ServerPlayer var0, BlockPos var1) {
      if (var0 != null && var1 != null) {
         FLPVBuild.TentTestState var2;
         synchronized (TENT_TESTS) {
            var2 = TENT_TESTS.get(var0.getUUID());
         }

         if (var2 == null) {
            return FLPVBuild.TentCommandResult.fail("Сначала введи /fp tent createtest.");
         } else {
            if (var2.tablePos != null && var0.level().getBlockState(var2.tablePos).is((Block)FLPVBlocks.MAIN_TENT.get())) {
               var0.level().removeBlock(var2.tablePos, false);
            }

            var0.level().setBlock(var1, (BlockState)((Block)FLPVBlocks.MAIN_TENT.get()).defaultBlockState().setValue(MainTentBlock.FACING, var2.facing), 3);
            FLPVBuild.TentTestState var8 = new FLPVBuild.TentTestState(var2.structureId, var2.anchor, var2.rotationQuarter, var2.facing, var1.immutable());
            synchronized (TENT_TESTS) {
               TENT_TESTS.put(var0.getUUID(), var8);
            }

            return FLPVBuild.TentCommandResult.ok("Старый стол перенесён. Если позиция устраивает — /fp tent create.");
         }
      } else {
         return FLPVBuild.TentCommandResult.fail("Не удалось определить позицию стола.");
      }
   }

   public static FLPVBuild.TentCommandResult finishTentTemplate(ServerPlayer var0) {
      if (var0 == null) {
         return FLPVBuild.TentCommandResult.fail("Команда доступна только игроку.");
      } else {
         FLPVBuild.TentTestState var1;
         synchronized (TENT_TESTS) {
            var1 = TENT_TESTS.get(var0.getUUID());
         }

         if (var1 != null && var1.tablePos != null) {
            BlockPos var6 = var1.tablePos.subtract(var1.anchor);
            BlockPos var3 = worldToLocal(var6, var1.rotationQuarter);
            FLPVBuild.BuildSavedData var4 = persistentData(var0.serverLevel());
            var4.setTentTableOffset(var3);
            removeTentTest(var0, true);
            return FLPVBuild.TentCommandResult.ok("Шаблон палатки сохранён. Теперь ставь связку командой /fp tent spawn.");
         } else {
            return FLPVBuild.TentCommandResult.fail("Сначала: /fp tent createtest, затем /fp tent tentpos.");
         }
      }
   }

   public static FLPVBuild.TentCommandResult spawnTent(ServerPlayer var0, BlockPos var1, Direction var2, String var3) {
      if (var0 != null && var1 != null && var2 != null) {
         FLPVBuild.BuildSavedData var4 = persistentData(var0.serverLevel());
         BlockPos var5 = var4.tentTableOffset();
         int var6 = rotationQuarter(var2);
         BlockPos var7 = var1.offset(localToWorld(var5, var6));
         FLPVBuild.PlacedStructureState var8 = new FLPVBuild.PlacedStructureState(
            nextPlacedId(),
            FLPVStructures.MAIN_TENT_STRUCTURE,
            var1.getX() + 0.5,
            (double)var1.getY(),
            var1.getZ() + 0.5,
            var6 * 90.0F,
            true,
            false
         );
         var8.ownerUuid = var0.getUUID();
         var8.team = FLPVTeams.teamOf(var0);
         var8.linkedTablePos = var7.immutable();
         synchronized (PLACED) {
            PLACED.add(var8);
            indexCollisionFootprint(var0.level(), var8);
         }

         boolean var13 = var0.level().setBlock(var7, (BlockState)((Block)FLPVBlocks.MAIN_TENT.get()).defaultBlockState().setValue(MainTentBlock.FACING, var2), 3);
         if (!var13) {
            var8.linkedTablePos = null;
            removePlaced(var0.level(), var8, true);
            return FLPVBuild.TentCommandResult.fail("Minecraft отклонил установку старого стола в " + var7.toShortString() + ".");
         } else {
            if (var0.level().getBlockEntity(var7) instanceof MainTentBlockEntity var11) {
               var11.setLocationKey(var3);
               var11.setStructureId(var8.id);
            }

            savePersistentStructures(var0.level());
            broadcastPlacement(var0, var8);
            return FLPVBuild.TentCommandResult.ok("Палатка и старый стол поставлены.");
         }
      } else {
         return FLPVBuild.TentCommandResult.fail("Не удалось поставить палатку.");
      }
   }

   public static void cancelTentTest(ServerPlayer var0) {
      if (var0 != null) {
         removeTentTest(var0, true);
      }
   }

   private static void removeTentTest(ServerPlayer var0, boolean var1) {
      FLPVBuild.TentTestState var2;
      synchronized (TENT_TESTS) {
         var2 = TENT_TESTS.remove(var0.getUUID());
      }

      if (var2 != null) {
         FLPVBuild.PlacedStructureState var6 = findPlacedById(var2.structureId);
         if (var6 != null) {
            removePlaced(var0.level(), var6, false);
         }

         if (var1 && var2.tablePos != null && var0.level().getBlockState(var2.tablePos).is((Block)FLPVBlocks.MAIN_TENT.get())) {
            var0.level().removeBlock(var2.tablePos, false);
         }
      }
   }

   private static int rotationQuarter(Direction var0) {
      return switch (var0) {
         case EAST -> 1;
         case SOUTH -> 2;
         case WEST -> 3;
         default -> 0;
      };
   }

   private static BlockPos worldToLocal(BlockPos var0, int var1) {
      return switch (Math.floorMod(var1, 4)) {
         case 1 -> new BlockPos(-var0.getZ(), var0.getY(), var0.getX());
         case 2 -> new BlockPos(-var0.getX(), var0.getY(), -var0.getZ());
         case 3 -> new BlockPos(var0.getZ(), var0.getY(), -var0.getX());
         default -> var0;
      };
   }

   private static BlockPos localToWorld(BlockPos var0, int var1) {
      return switch (Math.floorMod(var1, 4)) {
         case 1 -> new BlockPos(var0.getZ(), var0.getY(), -var0.getX());
         case 2 -> new BlockPos(-var0.getX(), var0.getY(), -var0.getZ());
         case 3 -> new BlockPos(-var0.getZ(), var0.getY(), var0.getX());
         default -> var0;
      };
   }

   private static boolean isValidBuildTransform(double var0, double var2, double var4, float var6) {
      return Double.isFinite(var0)
         && Double.isFinite(var2)
         && Double.isFinite(var4)
         && Float.isFinite(var6)
         && isNearInteger(var0 - 0.5)
         && isNearInteger(var2)
         && isNearInteger(var4 - 0.5)
         && isQuarterTurn(var6);
   }

   private static boolean isNearInteger(double var0) {
      return Math.abs(var0 - Math.rint(var0)) < 1.0E-4;
   }

   private static boolean isQuarterTurn(float var0) {
      float var1 = (var0 % 360.0F + 360.0F) % 360.0F;
      return Math.abs(var1 - Math.round(var1 / 90.0F) * 90.0F) < 0.001F;
   }

   private static float canonicalRotation(float var0) {
      float var1 = (var0 % 360.0F + 360.0F) % 360.0F;
      return Math.floorMod(Math.round(var1 / 90.0F), 4) * 90.0F;
   }

   private static long nextPlacedId() {
      synchronized (PLACED) {
         return nextPlacedId++;
      }
   }

   private static boolean validateTentBuildRadius(
      ServerPlayer var0, String var1, BlockPos var2, FLPVStructures var3, double var4, double var6, double var8, float var10
   ) {
      if (!validateTentAccess(var0, var1, var2)) {
         return false;
      } else {
         double var11 = var4 - (var2.getX() + 0.5);
         double var13 = var8 - (var2.getZ() + 0.5);
         if (var11 * var11 + var13 * var13 > 40000.0) {
            var0.sendSystemMessage(Component.literal("§cСлишком далеко от палатки: радиус строительства 200 блоков."));
            return false;
         } else if (!hasPlacementSurface(var0, var4, var6, var8)) {
            var0.sendSystemMessage(Component.literal("§cПостройку нужно ставить на твёрдую поверхность."));
            return false;
         } else {
            for (BlockPos var16 : collisionPositions(var3, var4, var6, var8, var10)) {
               double var17 = var16.getX() + 0.5 - (var2.getX() + 0.5);
               double var19 = var16.getZ() + 0.5 - (var2.getZ() + 0.5);
               if (var17 * var17 + var19 * var19 > 40000.0) {
                  var0.sendSystemMessage(Component.literal("§cПостройка выходит за радиус 200 блоков от палатки."));
                  return false;
               }
            }

            return true;
         }
      }
   }

   private static boolean hasPlacementSurface(ServerPlayer var0, double var1, double var3, double var5) {
      Level var7 = var0.level();
      int var8 = collisionBaseY(var3);
      if (var8 > var7.getMinBuildHeight() && var8 < var7.getMaxBuildHeight()) {
         BlockPos var9 = new BlockPos((int)Math.floor(var1), var8 - 1, (int)Math.floor(var5));
         BlockState var10 = var7.getBlockState(var9);
         return var10.isFaceSturdy(var7, var9, Direction.UP);
      } else {
         return false;
      }
   }

   public static void syncPlacedTo(ServerPlayer var0) {
      ArrayList var1;
      synchronized (PLACED) {
         var1 = new ArrayList<>(PLACED);
      }

      forgetClientState(var0.getUUID());
      sendPlacements(var0, true, var1);
   }

   public static void syncPlacedInChunk(ServerPlayer var0, ChunkPos var1) {
      if (var0 != null && var1 != null) {
         ArrayList var2;
         synchronized (PLACED) {
            var2 = new ArrayList();

            for (FLPVBuild.PlacedStructureState var5 : PLACED) {
               if (var5.intersectsChunk(var1)) {
                  var2.add(var5);
               }
            }
         }

         if (!var2.isEmpty()) {
            sendPlacements(var0, false, var2);
         }
      }
   }

   public static void forgetClientState(UUID var0) {
      if (var0 != null) {
         synchronized (CLIENT_STATE_LOCK) {
            CLIENT_STRUCTURES.remove(var0);
         }
      }
   }

   public static boolean damageStructureAt(Level var0, Vec3 var1, double var2) {
      return false;
   }

   public static boolean damageStructureById(Level var0, long var1, double var3) {
      return false;
   }

   public static boolean damageStructureIntersecting(Level var0, AABB var1, Vec3 var2, Vec3 var3, double var4) {
      return false;
   }

   public static boolean destroyStructureAt(Level var0, BlockPos var1) {
      return false;
   }

   public static boolean isStructureCollisionPosition(Level var0, BlockPos var1) {
      if (var0 != null && !var0.isClientSide && var1 != null) {
         synchronized (PLACED) {
            return COLLISION_INDEX.containsKey(collisionKey(var0, var1)) || findPlacedByCollisionPos(var1) != null;
         }
      } else {
         return false;
      }
   }

   public static boolean destroyStructureCreative(ServerPlayer var0, long var1) {
      if (var0 != null && var0.isCreative() && var1 > 0L) {
         Vec3 var3 = var0.getEyePosition(1.0F);
         Vec3 var4 = var3.add(var0.getViewVector(1.0F).scale(6.0));
         StructureCollisionWorld.StructureHit var5 = StructureCollisionWorld.raycastMovement(var0.level(), var3, var4);
         if (var5 != null && var5.structureId() == var1) {
            BlockHitResult var6 = var0.level().clip(new ClipContext(var3, var4, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, var0));
            if (var6.getType() != Type.MISS && var3.distanceToSqr(var6.getLocation()) <= var3.distanceToSqr(var5.location()) + 1.0E-6) {
               return false;
            } else {
               FLPVBuild.PlacedStructureState var7 = null;
               synchronized (PLACED) {
                  for (FLPVBuild.PlacedStructureState var10 : PLACED) {
                     if (var10.id == var1) {
                        var7 = var10;
                        break;
                     }
                  }
               }

               return var7 != null && var7.structure != FLPVStructures.MAIN_TENT_STRUCTURE ? removePlaced(var0.level(), var7, true) : false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean isStructureOwnerOrAdmin(ServerPlayer var0, FLPVBuild.PlacedStructureState var1) {
      if (var0 == null || var1 == null) {
         return false;
      } else if (var1.structure == FLPVStructures.MAIN_TENT_STRUCTURE) {
         return var0.hasPermissions(2);
      } else {
         return !var0.hasPermissions(2) && !var0.isCreative() ? var1.ownerUuid != null && var1.ownerUuid.equals(var0.getUUID()) : true;
      }
   }

   public static int removeLookedAtStructure(ServerPlayer var0) {
      if (var0 == null) {
         return 0;
      } else {
         Vec3 var1 = var0.getEyePosition(1.0F);
         Vec3 var2 = var1.add(var0.getViewVector(1.0F).scale(12.0));
         StructureCollisionWorld.StructureHit var3 = StructureCollisionWorld.raycastMovement(var0.level(), var1, var2);
         if (var3 == null) {
            return removeNearestStructure(var0, null, 6.0);
         } else {
            FLPVBuild.PlacedStructureState var4 = findPlacedById(var3.structureId());
            if (var4 == null) {
               var0.sendSystemMessage(Component.literal("§cПостройка не найдена."));
               return 0;
            } else if (!isStructureOwnerOrAdmin(var0, var4)) {
               var0.sendSystemMessage(Component.literal("§cУ вас нет прав для удаления этой постройки!"));
               return 0;
            } else {
               String var5 = var4.structure.title();
               if (removePlaced(var0.level(), var4, true)) {
                  var0.sendSystemMessage(Component.literal("§aПостройка " + var5 + " успешно удалена!"));
                  return 1;
               } else {
                  var0.sendSystemMessage(Component.literal("§cНе удалось удалить постройку."));
                  return 0;
               }
            }
         }
      }
   }

   public static int removeNearestStructure(ServerPlayer var0, FLPVStructures var1, double var2) {
      if (var0 == null) {
         return 0;
      } else {
         FLPVBuild.PlacedStructureState var4 = null;
         double var5 = var2 * var2;
         synchronized (PLACED) {
            for (FLPVBuild.PlacedStructureState var9 : PLACED) {
               if (var1 == null || var9.structure == var1) {
                  double var10 = var0.getX() - var9.x;
                  double var12 = var0.getY() - var9.y;
                  double var14 = var0.getZ() - var9.z;
                  double var16 = var10 * var10 + var12 * var12 + var14 * var14;
                  if (var16 < var5) {
                     var5 = var16;
                     var4 = var9;
                  }
               }
            }
         }

         if (var4 == null) {
            var0.sendSystemMessage(Component.literal(var1 != null ? "§cПоблизости не найдено объекта " + var1.title() + "." : "§cПоблизости не найдено построек."));
            return 0;
         } else if (!isStructureOwnerOrAdmin(var0, var4)) {
            var0.sendSystemMessage(Component.literal("§cУ вас нет прав для удаления этой постройки!"));
            return 0;
         } else {
            String var20 = var4.structure.title();
            if (removePlaced(var0.level(), var4, true)) {
               var0.sendSystemMessage(Component.literal("§aПостройка " + var20 + " успешно удалена!"));
               return 1;
            } else {
               var0.sendSystemMessage(Component.literal("§cНе удалось удалить постройку."));
               return 0;
            }
         }
      }
   }

   public static int removeMaintenanceNearest(ServerPlayer var0) {
      if (var0 == null) {
         return 0;
      } else {
         FLPVBuild.PlacedStructureState var1 = null;
         double var2 = 225.0;
         synchronized (PLACED) {
            for (FLPVBuild.PlacedStructureState var6 : PLACED) {
               if (var6.structure == FLPVStructures.MAINTENANCE || var6.structure == FLPVStructures.HELIPAD) {
                  double var7 = var0.getX() - var6.x;
                  double var9 = var0.getY() - var6.y;
                  double var11 = var0.getZ() - var6.z;
                  double var13 = var7 * var7 + var9 * var9 + var11 * var11;
                  if (var13 < var2) {
                     var2 = var13;
                     var1 = var6;
                  }
               }
            }
         }

         if (var1 == null) {
            var0.sendSystemMessage(Component.literal("§cПоблизости не найдено пункта технического обслуживания или вертолётной площадки."));
            return 0;
         } else if (!isStructureOwnerOrAdmin(var0, var1)) {
            var0.sendSystemMessage(Component.literal("§cУ вас нет прав для удаления этой постройки!"));
            return 0;
         } else {
            String var17 = var1.structure.title();
            if (removePlaced(var0.level(), var1, true)) {
               var0.sendSystemMessage(Component.literal("§aПостройка " + var17 + " успешно удалена!"));
               return 1;
            } else {
               var0.sendSystemMessage(Component.literal("§cНе удалось удалить постройку."));
               return 0;
            }
         }
      }
   }

   public static boolean destroyTentByTable(Level var0, BlockPos var1, long var2) {
      if (var0 != null && var1 != null) {
         FLPVBuild.PlacedStructureState var4 = var2 > 0L ? findPlacedById(var2) : null;
         if (var4 == null) {
            synchronized (PLACED) {
               for (FLPVBuild.PlacedStructureState var7 : PLACED) {
                  if (var7.structure == FLPVStructures.MAIN_TENT_STRUCTURE && var1.equals(var7.linkedTablePos)) {
                     var4 = var7;
                     break;
                  }
               }
            }
         }

         return var4 != null && var4.structure == FLPVStructures.MAIN_TENT_STRUCTURE && removePlaced(var0, var4, true);
      } else {
         return false;
      }
   }

   private static boolean damagePlaced(Level var0, FLPVBuild.PlacedStructureState var1, double var2) {
      boolean var4;
      synchronized (PLACED) {
         if (!PLACED.contains(var1)) {
            return false;
         }

         if (var1.permanent) {
            return true;
         }

         if (!var1.damage(var0, var2)) {
            return true;
         }

         var4 = true;
      }

      return var4 && destroyPlaced(var0, var1);
   }

   private static boolean destroyPlaced(Level var0, FLPVBuild.PlacedStructureState var1) {
      return removePlaced(var0, var1, false);
   }

   public static boolean removePlaced(Level var0, FLPVBuild.PlacedStructureState var1, boolean var2) {
      if (var1 != null && (!var1.permanent || var2)) {
         try {
            synchronized (PLACED) {
               if (!PLACED.remove(var1)) {
                  return false;
               }

               unindexCollisionFootprint(var0, var1);
            }

            clearLegacyCollisionFootprint(var0, var1);
            if (var2 && var1.linkedTablePos != null && var0 != null && var0.getBlockState(var1.linkedTablePos).is((Block)FLPVBlocks.MAIN_TENT.get())) {
               var0.removeBlock(var1.linkedTablePos, false);
            }

            savePersistentStructures(var0);
            FLPVAmmoSupply.removeContainer(var1.id);
            if (var0 != null) {
               var0.playSound(null, var1.x, var1.y, var1.z, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
               if (var0 instanceof ServerLevel var7) {
                  var7.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, var1.x, var1.y + 0.5, var1.z, 12, 0.45, 0.35, 0.45, 0.02);
               }

               broadcastRemoval(var0, var1);
            }
         } catch (Throwable var6) {
            FLPV.LOGGER.error("FLPV: error while removing structure id=" + var1.id, var6);
         }

         return true;
      } else {
         return false;
      }
   }

   public static FLPVBuild.PlacedStructureState findNearestAmmoDepot(Level var0, Vec3 var1, double var2) {
      if (var1 == null) {
         return null;
      } else {
         double var4 = var2 * var2;
         FLPVBuild.PlacedStructureState var6 = null;
         double var7 = Double.MAX_VALUE;
         synchronized (PLACED) {
            for (FLPVBuild.PlacedStructureState var11 : PLACED) {
               if (var11.structure == FLPVStructures.AMMO && var11.complete()) {
                  double var12 = var1.x - var11.x;
                  double var14 = var1.y - var11.y;
                  double var16 = var1.z - var11.z;
                  double var18 = var12 * var12 + var14 * var14 + var16 * var16;
                  if (var18 <= var4 && var18 < var7) {
                     var6 = var11;
                     var7 = var18;
                  }
               }
            }

            return var6;
         }
      }
   }

   public static FLPVBuild.PlacedStructureState findPlacedById(long var0) {
      synchronized (PLACED) {
         for (FLPVBuild.PlacedStructureState var4 : PLACED) {
            if (var4.id == var0) {
               return var4;
            }
         }

         return null;
      }
   }

   public static boolean isNearAmmoDepot(Level var0, double var1, double var3, double var5, double var7) {
      double var9 = var7 * var7;
      synchronized (PLACED) {
         for (FLPVBuild.PlacedStructureState var13 : PLACED) {
            if (var13.structure == FLPVStructures.AMMO && var13.complete()) {
               double var14 = var1 - var13.x;
               double var16 = var3 - var13.y;
               double var18 = var5 - var13.z;
               if (var14 * var14 + var16 * var16 + var18 * var18 <= var9) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   public static FLPVBuild.MaintenanceTerminal maintenanceTerminal(long var0) {
      FLPVBuild.PlacedStructureState var2 = findPlacedById(var0);
      return var2 != null && var2.complete() && (var2.structure == FLPVStructures.MAINTENANCE || var2.structure == FLPVStructures.HELIPAD)
         ? new FLPVBuild.MaintenanceTerminal(var2.id, var2.x, var2.y, var2.z, var2.rotationQuarter)
         : null;
   }

   private static void broadcastPlacement(ServerPlayer var0, FLPVBuild.PlacedStructureState var1) {
      for (ServerPlayer var3 : var0.serverLevel().players()) {
         if (var3 == var0 || isRelevantTo(var3, var1)) {
            sendPlacements(var3, false, List.of(var1));
         }
      }
   }

   private static void broadcastRemoval(Level var0, FLPVBuild.PlacedStructureState var1) {
      if (var0 instanceof ServerLevel var2) {
         for (ServerPlayer var4 : var2.players()) {
            boolean var5;
            synchronized (CLIENT_STATE_LOCK) {
               Set var7 = CLIENT_STRUCTURES.get(var4.getUUID());
               var5 = var7 != null && var7.remove(var1.id);
            }

            if (var5) {
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var4), new FLPVBuildRemovedPacket(var1.id));
            }
         }
      }
   }

   private static void sendPlacements(ServerPlayer var0, boolean var1, List<FLPVBuild.PlacedStructureState> var2) {
      ArrayList var3 = new ArrayList(var2.size());
      synchronized (CLIENT_STATE_LOCK) {
         Set var5 = CLIENT_STRUCTURES.computeIfAbsent(var0.getUUID(), var0x -> new HashSet<>());
         if (var1) {
            var5.clear();
         }

         for (FLPVBuild.PlacedStructureState var7 : var2) {
            var3.add(var7.toPacket());
            var5.add(var7.id);
         }
      }

      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVBuildPlacementsSyncPacket(var1, List.copyOf(var3)));
   }

   public static void tickConstruction(MinecraftServer var0) {
      if (var0 != null) {
         try {
            LinkedHashMap var1 = new LinkedHashMap();

            for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
               if (var3.isAlive()
                  && !var3.isSpectator()
                  && var3.isUsingItem()
                  && !var3.getUseItem().isEmpty()
                  && var3.getUseItem().is((Item)FLPVItems.SHOVEL.get())
                  && FLPVFractureArmor.trenchAllowed(var3)) {
                  FLPVBuild.PlacedStructureState var4 = findConstructionTarget(var3);
                  if (var4 != null) {
                     ((Map<FLPVBuild.PlacedStructureState, List<ServerPlayer>>)var1).computeIfAbsent(var4, var0x -> new ArrayList<>()).add(var3);
                  }
               }
            }

            ServerLevel var17 = var0.overworld();

            for (Entry<FLPVBuild.PlacedStructureState, List<ServerPlayer>> var19 : ((Map<FLPVBuild.PlacedStructureState, List<ServerPlayer>>)var1).entrySet()) {
               FLPVBuild.PlacedStructureState var5 = var19.getKey();
               List<ServerPlayer> var6 = var19.getValue();
               float var7 = var5.constructionProgress;
               boolean var8 = PvdBase.Kind.of(var5.structure) != null;
               var5.constructionProgress = Math.min(1.0F, var7 + (var8 ? 1.6666666E-4F : 0.008333334F) * var6.size());
               int var9 = Math.min(100, (int)Math.floor(var5.constructionProgress * 100.0F));
               boolean var10 = var7 < 1.0F && var5.complete();
               if (var10) {
                  try {
                     synchronized (PLACED) {
                        indexCollisionFootprint(var17, var5);
                     }
                  } catch (Throwable var15) {
                     FLPV.LOGGER.error("Failed to index collision for structure {}", var5.id, var15);
                  }

                  try {
                     var17.playSound(null, var5.x, var5.y, var5.z, (SoundEvent)FLPVSoundEvents.PLACEMENT.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                     var17.sendParticles(ParticleTypes.HAPPY_VILLAGER, var5.x, var5.y + 1.0, var5.z, 16, 0.65, 0.55, 0.65, 0.02);
                     savePersistentStructures(var17);
                  } catch (Throwable var13) {
                     FLPV.LOGGER.error("Failed to play effects or save structure {}", var5.id, var13);
                  }

                  for (ServerPlayer var12 : var6) {
                     if (var12 != null && var12.isAlive()) {
                        FLPVLevels.addLevel(var12.getUUID(), FLPVLevels.getXpShovelBuild(), "Стройка");
                     }
                  }
               }

               if (var10 || var9 != var5.lastSyncedConstructionPercent) {
                  var5.lastSyncedConstructionPercent = var9;
                  if (var8 && !var10 && var9 % 10 == 0) {
                     savePersistentStructures(var17);
                  }

                  broadcastConstructionUpdate(var17, var5);
               }
            }
         } catch (Throwable var16) {
            FLPV.LOGGER.error("Error in tickConstruction", var16);
         }
      }
   }

   public static boolean isConstructing(ServerPlayer var0) {
      return findConstructionTarget(var0) != null;
   }

   private static FLPVBuild.PlacedStructureState findConstructionTarget(ServerPlayer var0) {
      Vec3 var1 = var0.position();
      FLPVBuild.PlacedStructureState var2 = null;
      double var3 = Double.POSITIVE_INFINITY;
      synchronized (PLACED) {
         for (FLPVBuild.PlacedStructureState var7 : PLACED) {
            if (!var7.complete()) {
               AABB var8 = boundsFor(var7.structure, var7.x, var7.y, var7.z, var7.rotation).inflate(0.25);
               double var9 = distanceToBoundsSqr(var1, var8);
               if (var9 <= 36.0 && var9 < var3) {
                  var2 = var7;
                  var3 = var9;
               }
            }
         }

         return var2;
      }
   }

   private static double distanceToBoundsSqr(Vec3 var0, AABB var1) {
      double var2 = var0.x < var1.minX ? var1.minX - var0.x : (var0.x > var1.maxX ? var0.x - var1.maxX : 0.0);
      double var4 = var0.y < var1.minY ? var1.minY - var0.y : (var0.y > var1.maxY ? var0.y - var1.maxY : 0.0);
      double var6 = var0.z < var1.minZ ? var1.minZ - var0.z : (var0.z > var1.maxZ ? var0.z - var1.maxZ : 0.0);
      return var2 * var2 + var4 * var4 + var6 * var6;
   }

   private static void broadcastConstructionUpdate(ServerLevel var0, FLPVBuild.PlacedStructureState var1) {
      for (ServerPlayer var3 : var0.players()) {
         if (isRelevantTo(var3, var1)) {
            sendPlacements(var3, false, List.of(var1));
         }
      }
   }

   private static boolean isRelevantTo(ServerPlayer var0, FLPVBuild.PlacedStructureState var1) {
      if (var0 != null && !var0.level().isClientSide) {
         double var2 = var0.getX() - var1.x;
         double var4 = var0.getZ() - var1.z;
         return var2 * var2 + var4 * var4 <= 65536.0;
      } else {
         return false;
      }
   }

   private static boolean collisionFootprintClear(ServerPlayer var0, FLPVStructures var1, double var2, double var4, double var6, float var8) {
      if (footprintOverlapsPlaced(var1, var2, var4, var6, var8)) {
         return false;
      } else if (var1.mesh() != null) {
         return PvdGround.free(var0.level(), var1, var2, var4, var6, Math.floorMod(Math.round(var8 / 90.0F), 4));
      } else {
         for (BlockPos var10 : collisionPositions(var1, var2, var4, var6, var8)) {
            BlockState var11 = var0.level().getBlockState(var10);
            if (!var11.isAir()
               && !(var11.getBlock() instanceof BushBlock)
               && !var11.is(Blocks.BARRIER)
               && !var11.is((Block)FLPVBlocks.BUILD_COLLISION.get())) {
               return false;
            }
         }

         return true;
      }
   }

   private static boolean footprintOverlapsPlaced(FLPVStructures var0, double var1, double var3, double var5, float var7) {
      AABB var8 = boundsFor(var0, var1, var3, var5, var7);
      synchronized (PLACED) {
         for (FLPVBuild.PlacedStructureState var11 : PLACED) {
            if (xzIntersects(var11.bounds(), var8)) {
               return true;
            }
         }

         return false;
      }
   }

   private static AABB boundsFor(FLPVStructures var0, double var1, double var3, double var5, float var7) {
      if (var0.hasGeoModel()) {
         return StructureCollisionGeometry.worldBoundsFor(var0, var1, var3, var5, var7);
      } else {
         double var8 = Math.toRadians(var7);
         double var10 = Math.cos(var8);
         double var12 = Math.sin(var8);
         double var14 = Math.abs(Math.cos(var8));
         double var16 = Math.abs(Math.sin(var8));
         double var18 = var1 + var0.renderXOffset() * var10 + var0.renderZOffset() * var12;
         double var20 = var5 - var0.renderXOffset() * var12 + var0.renderZOffset() * var10;
         double var22 = var0.footprintHalfLength() * var14 + var0.footprintHalfDepth() * var16;
         double var24 = var0.footprintHalfLength() * var16 + var0.footprintHalfDepth() * var14;
         return new AABB(var18 - var22, var3, var20 - var24, var18 + var22, var3 + projectileHitHeight(var0), var20 + var24);
      }
   }

   private static boolean xzIntersects(AABB var0, AABB var1) {
      return var0.maxX > var1.minX && var0.minX < var1.maxX && var0.maxZ > var1.minZ && var0.minZ < var1.maxZ;
   }

   private static void clearLegacyCollisionFootprint(Level var0, FLPVBuild.PlacedStructureState var1) {
      if (var0 != null && var1 != null) {
         BlockPos var2 = collisionOrigin(var1.x, var1.y, var1.z);
         if (var0.getBlockState(var2).is((Block)FLPVBlocks.BUILD_COLLISION.get())) {
            var0.setBlock(var2, Blocks.AIR.defaultBlockState(), 2);
         }

         for (BlockPos var4 : var1.collisionPositions()) {
            BlockState var5 = var0.getBlockState(var4);
            if (var5.is((Block)FLPVBlocks.BUILD_COLLISION.get())) {
               var0.setBlock(var4, Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }
   }

   private static List<BlockPos> collisionPositions(FLPVStructures var0, double var1, double var3, double var5, float var7) {
      List var8 = StructureCollisionGeometry.collisionPositionsFor(var0, var1, var3, var5, var7);
      if (!var8.isEmpty()) {
         return var8;
      } else {
         List<FLPVBuild.CollisionCell> var9 = collisionCells(var0, var1, var3, var5, var7);
         ArrayList var10 = new ArrayList(var9.size());

         for (FLPVBuild.CollisionCell var12 : var9) {
            var10.add(var12.pos());
         }

         return var10;
      }
   }

   private static List<FLPVBuild.CollisionCell> collisionCells(FLPVStructures var0, double var1, double var3, double var5, float var7) {
      List var8 = StructureCollisionGeometry.boxesFor(var0);
      if (!var8.isEmpty()) {
         return modelCollisionCells(var8, var0, var1, var3, var5, var7);
      } else {
         double var9 = var0.footprintHalfLength();
         double var11 = var0.footprintHalfDepth();
         int var13 = (int)Math.ceil(Math.max(var9, var11)) + 1;
         int var14 = (int)Math.floor(var1) - var13;
         int var15 = (int)Math.floor(var1) + var13;
         int var16 = (int)Math.floor(var5) - var13;
         int var17 = (int)Math.floor(var5) + var13;
         int var18 = collisionBaseY(var3);
         int var19 = var0.hasGeoModel() && var0 != FLPVStructures.SAND_BLOCKS ? var18 : var18 + Math.max(1, (int)Math.ceil(var0.height())) - 1;
         double var20 = Math.toRadians(var7);
         double var22 = Math.cos(var20);
         double var24 = Math.sin(var20);
         double var26 = var0.hasGeoModel() ? var0.geoWorldXOffset() : var0.renderXOffset();
         double var28 = var0.hasGeoModel() ? var0.geoWorldZOffset() : var0.renderZOffset();
         boolean var30 = collisionAxis(var7) == Axis.Z;
         ArrayList var31 = new ArrayList();

         for (int var32 = var14; var32 <= var15; var32++) {
            for (int var33 = var16; var33 <= var17; var33++) {
               double var34 = var32 + 0.5 - var1;
               double var36 = var33 + 0.5 - var5;
               double var38 = var34 * var22 - var36 * var24;
               double var40 = var34 * var24 + var36 * var22;
               if (!(Math.abs(var38 - var26) > var9) && !(Math.abs(var40 - var28) > var11)) {
                  for (int var42 = var18; var42 <= var19; var42++) {
                     var31.add(new BlockPos(var32, var42, var33));
                  }
               }
            }
         }

         return segmentCells(var31, var30);
      }
   }

   private static List<FLPVBuild.CollisionCell> modelCollisionCells(
      List<StructureCollisionGeometry.ModelBox> var0, FLPVStructures var1, double var2, double var4, double var6, float var8
   ) {
      double var9 = Math.toRadians(var8);
      double var11 = Math.cos(var9);
      double var13 = Math.sin(var9);
      LinkedHashMap var15 = new LinkedHashMap();

      for (StructureCollisionGeometry.ModelBox var17 : var0) {
         addModelBoxCells(var15, var1, var17, var2, var4, var6, var11, var13);
      }

      return segmentCells(new ArrayList<>(var15.keySet()), collisionAxis(var8) == Axis.Z);
   }

   private static void addModelBoxCells(
      Map<BlockPos, BlockPos> var0,
      FLPVStructures var1,
      StructureCollisionGeometry.ModelBox var2,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11
   ) {
      double var13 = var1.geoWorldXOffset() + var2.minX();
      double var15 = var1.geoWorldXOffset() + var2.maxX();
      double var17 = var1.geoWorldZOffset() + var2.minZ();
      double var19 = var1.geoWorldZOffset() + var2.maxZ();
      double[] var21 = new double[4];
      double[] var22 = new double[4];
      worldCorner(var13, var17, var3, var7, var9, var11, var21, var22, 0);
      worldCorner(var15, var17, var3, var7, var9, var11, var21, var22, 1);
      worldCorner(var13, var19, var3, var7, var9, var11, var21, var22, 2);
      worldCorner(var15, var19, var3, var7, var9, var11, var21, var22, 3);
      int var23 = (int)Math.floor(min(var21)) - 1;
      int var24 = (int)Math.ceil(max(var21)) + 1;
      int var25 = (int)Math.floor(min(var22)) - 1;
      int var26 = (int)Math.ceil(max(var22)) + 1;
      double var27 = Math.max(var5, var5 + var1.renderYOffset() + var1.geoWorldYOffset() + var2.minY());
      double var29 = var5 + var1.renderYOffset() + var1.geoWorldYOffset() + var2.maxY();
      if (!(var29 <= var27 + 1.0E-5)) {
         int var31 = (int)Math.floor(var27);
         int var32 = (int)Math.floor(var29 - 0.02);

         for (int var33 = var23; var33 <= var24; var33++) {
            for (int var34 = var25; var34 <= var26; var34++) {
               double var35 = var33 + 0.5 - var3;
               double var37 = var34 + 0.5 - var7;
               double var39 = var35 * var9 - var37 * var11;
               double var41 = var35 * var11 + var37 * var9;
               double var43 = Math.min(var39 + 0.5, var15) - Math.max(var39 - 0.5, var13);
               double var45 = Math.min(var41 + 0.5, var19) - Math.max(var41 - 0.5, var17);
               if (var43 > 0.02 && var45 > 0.02) {
                  for (int var47 = var31; var47 <= var32; var47++) {
                     BlockPos var48 = new BlockPos(var33, var47, var34).immutable();
                     var0.putIfAbsent(var48, var48);
                  }
               }
            }
         }
      }
   }

   private static void worldCorner(double var0, double var2, double var4, double var6, double var8, double var10, double[] var12, double[] var13, int var14) {
      var12[var14] = var4 + var0 * var8 + var2 * var10;
      var13[var14] = var6 - var0 * var10 + var2 * var8;
   }

   private static double min(double[] var0) {
      double var1 = var0[0];

      for (int var3 = 1; var3 < var0.length; var3++) {
         var1 = Math.min(var1, var0[var3]);
      }

      return var1;
   }

   private static double max(double[] var0) {
      double var1 = var0[0];

      for (int var3 = 1; var3 < var0.length; var3++) {
         var1 = Math.max(var1, var0[var3]);
      }

      return var1;
   }

   private static List<FLPVBuild.CollisionCell> segmentCells(List<BlockPos> var0, boolean var1) {
      ArrayList var2 = new ArrayList(var0.size());
      if (var0.isEmpty()) {
         return var2;
      } else {
         int var3 = Integer.MAX_VALUE;
         int var4 = Integer.MIN_VALUE;
         int var5 = Integer.MAX_VALUE;
         int var6 = Integer.MIN_VALUE;

         for (BlockPos var8 : var0) {
            int var9 = var1 ? var8.getZ() : var8.getX();
            int var10 = var1 ? var8.getX() : var8.getZ();
            var3 = Math.min(var3, var9);
            var4 = Math.max(var4, var9);
            var5 = Math.min(var5, var10);
            var6 = Math.max(var6, var10);
         }

         for (BlockPos var14 : var0) {
            int var15 = var1 ? var14.getZ() : var14.getX();
            int var16 = var1 ? var14.getX() : var14.getZ();
            StructureCollisionBlock.Segment var11 = StructureCollisionBlock.Segment.MIDDLE;
            if (var3 != var4 && var15 == var3) {
               var11 = StructureCollisionBlock.Segment.START;
            } else if (var3 != var4 && var15 == var4) {
               var11 = StructureCollisionBlock.Segment.END;
            }

            StructureCollisionBlock.Segment var12 = StructureCollisionBlock.Segment.MIDDLE;
            if (var5 != var6 && var16 == var5) {
               var12 = StructureCollisionBlock.Segment.START;
            } else if (var5 != var6 && var16 == var6) {
               var12 = StructureCollisionBlock.Segment.END;
            }

            var2.add(new FLPVBuild.CollisionCell(var14, var11, var12));
         }

         return var2;
      }
   }

   private static int collisionBaseY(double var0) {
      return (int)Math.ceil(var0 - 0.001);
   }

   private static BlockPos collisionOrigin(double var0, double var2, double var4) {
      return new BlockPos((int)Math.floor(var0), (int)Math.round(var2), (int)Math.floor(var4));
   }

   private static Axis collisionAxis(float var0) {
      float var1 = (var0 % 180.0F + 180.0F) % 180.0F;
      return var1 >= 45.0F && var1 < 135.0F ? Axis.Z : Axis.X;
   }

   private static void indexCollisionFootprint(Level var0, FLPVBuild.PlacedStructureState var1) {
      if (var0 != null && var1 != null && var1.complete()) {
         StructureCollisionWorld.register(var0, var1.id, var1.structure, var1.x, var1.y, var1.z, var1.rotationQuarter);
         COLLISION_INDEX.put(collisionKey(var0, collisionOrigin(var1.x, var1.y, var1.z)), var1);

         for (BlockPos var3 : var1.collisionPositions()) {
            COLLISION_INDEX.put(collisionKey(var0, var3), var1);
         }
      }
   }

   private static void unindexCollisionFootprint(Level var0, FLPVBuild.PlacedStructureState var1) {
      StructureCollisionWorld.unregister(var0, var1.id);
      StructureCollisionShapeIndex.removeAll(var0, var1.collisionPositions());
      GlobalPos var2 = collisionKey(var0, collisionOrigin(var1.x, var1.y, var1.z));
      if (COLLISION_INDEX.get(var2) == var1) {
         COLLISION_INDEX.remove(var2);
      }

      for (BlockPos var4 : var1.collisionPositions()) {
         GlobalPos var5 = collisionKey(var0, var4);
         if (COLLISION_INDEX.get(var5) == var1) {
            COLLISION_INDEX.remove(var5);
         }
      }
   }

   private static boolean isPosInMainBase(double var0, double var2) {
      for (MapBase var5 : FLPVBases.all()) {
         if (var0 >= var5.minX() && var0 <= var5.maxX() && var2 >= var5.minZ() && var2 <= var5.maxZ()) {
            return true;
         }
      }

      return false;
   }

   public static void loadPersistentStructures(ServerLevel var0) {
      if (var0 != null) {
         FLPVBuild.BuildSavedData var1 = persistentData(var0);
         synchronized (PLACED) {
            PLACED.clear();
            COLLISION_INDEX.clear();
            nextPlacedId = 1L;

            for (FLPVBuild.SavedStructure var4 : var1.structures()) {
               FLPVStructures[] var5 = FLPVStructures.values();
               if (var4.structureOrdinal >= 0 && var4.structureOrdinal < var5.length && var4.id > 0L) {
                  boolean var6 = false;

                  for (MapBase var8 : FLPVBases.all()) {
                     if (var4.x >= var8.minX() && var4.x <= var8.maxX() && var4.z >= var8.minZ() && var4.z <= var8.maxZ()) {
                        var6 = true;
                        break;
                     }
                  }

                  boolean var13 = var4.structureOrdinal == FLPVStructures.MAIN_TENT_STRUCTURE.ordinal();
                  if (var6 || var13 || FLPVPvdPosts.postOf(var4.id) != null) {
                     FLPVBuild.PlacedStructureState var14 = new FLPVBuild.PlacedStructureState(
                        var4.id,
                        var5[var4.structureOrdinal],
                        var4.x,
                        var4.y,
                        var4.z,
                        var4.rotationQuarter * 90.0F,
                        var4.permanent,
                        false,
                        var4.constructionProgress
                     );
                     var14.ownerUuid = var4.ownerUuid;
                     if (var4.team != null) {
                        try {
                           var14.team = FLPVTeam.valueOf(var4.team);
                        } catch (Exception var11) {
                           var14.team = FLPVTeam.NONE;
                        }
                     }

                     if (var4.hasTable) {
                        var14.linkedTablePos = new BlockPos(var4.tableX, var4.tableY, var4.tableZ);
                     } else if (var14.structure == FLPVStructures.MAIN_TENT_STRUCTURE) {
                        var14.linkedTablePos = collisionOrigin(var14.x, var14.y, var14.z);
                     }

                     var14.health = Math.max(0.0, Math.min((double)var14.structure.maxHealth(), var4.health));
                     PLACED.add(var14);
                     if (var14.complete()) {
                        indexCollisionFootprint(var0, var14);
                     }

                     clearLegacyCollisionFootprint(var0, var14);
                     nextPlacedId = Math.max(nextPlacedId, var4.id + 1L);
                  }
               }
            }

            var1.replace(PLACED);
         }
      }
   }

   public static void clearRuntimeState() {
      synchronized (PLACED) {
         PLACED.clear();
         COLLISION_INDEX.clear();
         nextPlacedId = 1L;
      }

      synchronized (STRUCTURE_COOLDOWNS) {
         STRUCTURE_COOLDOWNS.clear();
         BARRICADE_COOLDOWNS.clear();
      }

      synchronized (CLIENT_STATE_LOCK) {
         CLIENT_STRUCTURES.clear();
      }

      synchronized (TENT_TESTS) {
         TENT_TESTS.clear();
      }

      StructureCollisionWorld.clearAll();
      StructureCollisionShapeIndex.clearAll();
   }

   private static FLPVBuild.BuildSavedData persistentData(ServerLevel var0) {
      return (FLPVBuild.BuildSavedData)var0.getDataStorage().computeIfAbsent(FLPVBuild.BuildSavedData::load, FLPVBuild.BuildSavedData::new, "flpv_placed_structures");
   }

   private static void savePersistentStructures(Level var0) {
      if (var0 instanceof ServerLevel var1) {
         ArrayList<FLPVBuild.PlacedStructureState> var2;
         synchronized (PLACED) {
            var2 = new ArrayList<>(PLACED);
         }

         persistentData(var1).replace(var2.stream().filter(var0x -> !var0x.temporary).toList());
      }
   }

   private static GlobalPos collisionKey(Level var0, BlockPos var1) {
      return GlobalPos.of(var0.dimension(), var1.immutable());
   }

   public static FLPVBuild.PlacedStructureState findPlacedByCollisionPos(BlockPos var0) {
      for (FLPVBuild.PlacedStructureState var2 : PLACED) {
         for (BlockPos var4 : var2.collisionPositions()) {
            if (var4.equals(var0)) {
               return var2;
            }
         }
      }

      return null;
   }

   private static int coloursOf(FLPVBuild.PlacedStructureState var0) {
      if (var0.team != null && var0.team.isPlayable()) {
         return var0.team.id();
      } else {
         for (MapBase var2 : FLPVBases.all()) {
            if (var0.x >= var2.minX() && var0.x <= var2.maxX() && var0.z >= var2.minZ() && var0.z <= var2.maxZ()) {
               return FLPVTeam.parse(var2.team().name()).id();
            }
         }

         return 0;
      }
   }

   private static double projectileHitHeight(FLPVStructures var0) {
      if (var0 == FLPVStructures.AMMO) {
         return 3.0625;
      } else {
         return var0.category() == FLPVStructures.Category.BARRICADES ? Math.min(var0.height(), 0.95) : var0.height();
      }
   }

   private static final class BuildSavedData extends SavedData {
      private final List<FLPVBuild.SavedStructure> structures = new ArrayList<>();
      private BlockPos tentTableOffset = BlockPos.ZERO;

      private static FLPVBuild.BuildSavedData load(CompoundTag var0) {
         FLPVBuild.BuildSavedData var1 = new FLPVBuild.BuildSavedData();

         for (Tag var3 : var0.getList("structures", 10)) {
            CompoundTag var4 = (CompoundTag)var3;
            UUID var5 = var4.contains("ownerMost") && var4.contains("ownerLeast")
               ? new UUID(var4.getLong("ownerMost"), var4.getLong("ownerLeast"))
               : null;
            String var6 = var4.contains("team") ? var4.getString("team") : "NONE";
            if (var4.contains("ammoInventory", 9)) {
               FLPVAmmoSupply.loadContainer(var4.getLong("id"), var4.getList("ammoInventory", 10), var4.getBoolean("ammoSaved"));
            }

            var1.structures
               .add(
                  new FLPVBuild.SavedStructure(
                     var4.getLong("id"),
                     var4.getInt("structure"),
                     var4.getDouble("x"),
                     var4.getDouble("y"),
                     var4.getDouble("z"),
                     var4.getInt("rotation"),
                     var4.contains("health", 6) ? var4.getDouble("health") : Double.MAX_VALUE,
                     var4.getBoolean("permanent"),
                     var4.contains("constructionProgress", 5) ? var4.getFloat("constructionProgress") : 1.0F,
                     var4.getBoolean("hasTable"),
                     var4.getInt("tableX"),
                     var4.getInt("tableY"),
                     var4.getInt("tableZ"),
                     var5,
                     var6
                  )
               );
         }

         if (var0.contains("tentTableOffset", 10)) {
            CompoundTag var7 = var0.getCompound("tentTableOffset");
            var1.tentTableOffset = new BlockPos(var7.getInt("x"), var7.getInt("y"), var7.getInt("z"));
         }

         return var1;
      }

      private BlockPos tentTableOffset() {
         return this.tentTableOffset;
      }

      private void setTentTableOffset(BlockPos var1) {
         this.tentTableOffset = var1 == null ? BlockPos.ZERO : var1.immutable();
         this.setDirty();
      }

      private List<FLPVBuild.SavedStructure> structures() {
         return List.copyOf(this.structures);
      }

      private void replace(List<FLPVBuild.PlacedStructureState> var1) {
         this.structures.clear();

         for (FLPVBuild.PlacedStructureState var3 : var1) {
            this.structures
               .add(
                  new FLPVBuild.SavedStructure(
                     var3.id,
                     var3.structure.ordinal(),
                     var3.x,
                     var3.y,
                     var3.z,
                     var3.rotationQuarter,
                     var3.health,
                     var3.permanent,
                     var3.constructionProgress,
                     var3.linkedTablePos != null,
                     var3.linkedTablePos == null ? 0 : var3.linkedTablePos.getX(),
                     var3.linkedTablePos == null ? 0 : var3.linkedTablePos.getY(),
                     var3.linkedTablePos == null ? 0 : var3.linkedTablePos.getZ(),
                     var3.ownerUuid,
                     var3.team != null ? var3.team.name() : "NONE"
                  )
               );
         }

         this.setDirty();
      }

      public CompoundTag save(CompoundTag var1) {
         ListTag var2 = new ListTag();

         for (FLPVBuild.SavedStructure var4 : this.structures) {
            CompoundTag var5 = new CompoundTag();
            var5.putLong("id", var4.id);
            var5.putInt("structure", var4.structureOrdinal);
            var5.putDouble("x", var4.x);
            var5.putDouble("y", var4.y);
            var5.putDouble("z", var4.z);
            var5.putInt("rotation", var4.rotationQuarter);
            var5.putDouble("health", var4.health);
            var5.putBoolean("permanent", var4.permanent);
            var5.putFloat("constructionProgress", var4.constructionProgress);
            var5.putBoolean("hasTable", var4.hasTable);
            var5.putInt("tableX", var4.tableX);
            var5.putInt("tableY", var4.tableY);
            var5.putInt("tableZ", var4.tableZ);
            if (var4.ownerUuid != null) {
               var5.putLong("ownerMost", var4.ownerUuid.getMostSignificantBits());
               var5.putLong("ownerLeast", var4.ownerUuid.getLeastSignificantBits());
            }

            if (var4.team != null) {
               var5.putString("team", var4.team);
            }

            if (var4.structureOrdinal == FLPVStructures.AMMO.ordinal()) {
               ListTag var6 = FLPVAmmoSupply.saveContainer(var4.id);
               if (!var6.isEmpty() || FLPVAmmoSupply.hasContainer(var4.id)) {
                  var5.put("ammoInventory", var6);
                  var5.putBoolean("ammoSaved", true);
               }
            }

            var2.add(var5);
         }

         var1.put("structures", var2);
         CompoundTag var7 = new CompoundTag();
         var7.putInt("x", this.tentTableOffset.getX());
         var7.putInt("y", this.tentTableOffset.getY());
         var7.putInt("z", this.tentTableOffset.getZ());
         var1.put("tentTableOffset", var7);
         return var1;
      }
   }

   private record CollisionCell(BlockPos pos, StructureCollisionBlock.Segment segment, StructureCollisionBlock.Segment crossSegment) {
   }

   public record MaintenanceTerminal(long id, double x, double y, double z, int rotationQuarter) {
   }

   public static final class PlacedStructureState {
      public final long id;
      public final FLPVStructures structure;
      public final double x;
      public final double y;
      public final double z;
      public final float rotation;
      public final int rotationQuarter;
      public final List<BlockPos> collisionPositions;
      public final boolean permanent;
      public final boolean temporary;
      public BlockPos linkedTablePos;
      public double health;
      public long lastDamageTick = -1L;
      public float constructionProgress;
      public int lastSyncedConstructionPercent = -1;
      public UUID ownerUuid;
      public FLPVTeam team = FLPVTeam.NONE;

      private PlacedStructureState(long var1, FLPVStructures var3, double var4, double var6, double var8, float var10) {
         this(var1, var3, var4, var6, var8, var10, false, false);
      }

      private PlacedStructureState(long var1, FLPVStructures var3, double var4, double var6, double var8, float var10, boolean var11) {
         this(var1, var3, var4, var6, var8, var10, var11, false);
      }

      private PlacedStructureState(long var1, FLPVStructures var3, double var4, double var6, double var8, float var10, boolean var11, boolean var12) {
         this(var1, var3, var4, var6, var8, var10, var11, var12, !var11 && !var12 ? 0.0F : 1.0F);
      }

      private PlacedStructureState(
         long var1, FLPVStructures var3, double var4, double var6, double var8, float var10, boolean var11, boolean var12, float var13
      ) {
         this.id = var1;
         this.structure = var3;
         this.x = var4;
         this.y = var6;
         this.z = var8;
         this.rotation = var10;
         this.rotationQuarter = Math.floorMod(Math.round(var10 / 90.0F), 4);
         this.permanent = var11;
         this.temporary = var12;
         this.constructionProgress = Math.max(0.0F, Math.min(1.0F, var13));
         this.lastSyncedConstructionPercent = (int)Math.floor(this.constructionProgress * 100.0F);
         BlockPos var14 = FLPVBuild.collisionOrigin(var4, var6, var8);
         LinkedHashSet var15 = new LinkedHashSet();

         for (BlockPos var17 : StructureCollisionGeometry.collisionTemplateFor(var3, this.rotationQuarter).relativeBoxes().keySet()) {
            var15.add(var14.offset(var17).immutable());
         }

         for (BlockPos var19 : StructureCollisionGeometry.projectileCollisionTemplateFor(var3, this.rotationQuarter).relativeBoxes().keySet()) {
            var15.add(var14.offset(var19).immutable());
         }

         this.collisionPositions = var15.isEmpty() ? FLPVBuild.collisionPositions(var3, var4, var6, var8, var10) : List.copyOf(var15);
         this.health = var3.maxHealth();
      }

      private List<BlockPos> collisionPositions() {
         return this.collisionPositions;
      }

      private FLPVBuildPlacedPacket toPacket() {
         return new FLPVBuildPlacedPacket(
            this.id, this.structure.ordinal(), this.x, this.y, this.z, this.rotationQuarter, this.constructionProgress, FLPVBuild.coloursOf(this)
         );
      }

      public boolean complete() {
         return this.constructionProgress >= 0.9999F;
      }

      private boolean intersectsChunk(ChunkPos var1) {
         for (BlockPos var3 : this.collisionPositions) {
            if (var3.getX() >> 4 == var1.x && var3.getZ() >> 4 == var1.z) {
               return true;
            }
         }

         return false;
      }

      private boolean damage(Level var1, double var2) {
         long var4 = var1.getGameTime();
         if (this.lastDamageTick == var4) {
            return false;
         } else {
            this.lastDamageTick = var4;
            this.health -= var2;
            return this.health <= 0.0;
         }
      }

      private boolean contains(Vec3 var1) {
         if (!(var1.y < this.y) && !(var1.y > this.y + this.structure.height())) {
            double var2 = Math.toRadians(this.rotation);
            double var4 = Math.cos(var2);
            double var6 = Math.sin(var2);
            double var8 = var1.x - this.x;
            double var10 = var1.z - this.z;
            double var12 = var8 * var4 - var10 * var6;
            double var14 = var8 * var6 + var10 * var4;
            return var1.y <= this.y + FLPVBuild.projectileHitHeight(this.structure)
               && Math.abs(var12 - this.structure.renderXOffset()) <= this.structure.footprintHalfLength() + 0.05
               && Math.abs(var14 - this.structure.renderZOffset()) <= this.structure.footprintHalfDepth() + 0.05;
         } else {
            return false;
         }
      }

      private AABB bounds() {
         double var1 = Math.toRadians(this.rotation);
         double var3 = Math.cos(var1);
         double var5 = Math.sin(var1);
         double var7 = Math.abs(Math.cos(var1));
         double var9 = Math.abs(Math.sin(var1));
         double var11 = this.x + this.structure.renderXOffset() * var3 + this.structure.renderZOffset() * var5;
         double var13 = this.z - this.structure.renderXOffset() * var5 + this.structure.renderZOffset() * var3;
         double var15 = this.structure.footprintHalfLength() * var7 + this.structure.footprintHalfDepth() * var9;
         double var17 = this.structure.footprintHalfLength() * var9 + this.structure.footprintHalfDepth() * var7;
         return new AABB(var11 - var15, this.y, var13 - var17, var11 + var15, this.y + FLPVBuild.projectileHitHeight(this.structure), var13 + var17);
      }
   }

   public record PlacementResult(boolean success, String message) {
      private static FLPVBuild.PlacementResult ok(String var0) {
         return new FLPVBuild.PlacementResult(true, var0);
      }

      private static FLPVBuild.PlacementResult fail(String var0) {
         return new FLPVBuild.PlacementResult(false, var0);
      }
   }

   private record SavedStructure(
      long id,
      int structureOrdinal,
      double x,
      double y,
      double z,
      int rotationQuarter,
      double health,
      boolean permanent,
      float constructionProgress,
      boolean hasTable,
      int tableX,
      int tableY,
      int tableZ,
      UUID ownerUuid,
      String team
   ) {
   }

   public record TentCommandResult(boolean success, String message) {
      private static FLPVBuild.TentCommandResult ok(String var0) {
         return new FLPVBuild.TentCommandResult(true, var0);
      }

      private static FLPVBuild.TentCommandResult fail(String var0) {
         return new FLPVBuild.TentCommandResult(false, var0);
      }
   }

   private record TentTestState(long structureId, BlockPos anchor, int rotationQuarter, Direction facing, BlockPos tablePos) {
   }

   public record ZoneCheck(boolean allowed, String locationKey, String zoneName, String reason) {
      static FLPVBuild.ZoneCheck ok(String var0, String var1) {
         return new FLPVBuild.ZoneCheck(true, var0, var1, null);
      }

      static FLPVBuild.ZoneCheck no(String var0) {
         return new FLPVBuild.ZoneCheck(false, null, null, var0);
      }
   }
}
