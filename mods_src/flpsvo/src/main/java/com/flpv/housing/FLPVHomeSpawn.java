package com.flpv.housing;

import com.flpv.apps.FLPVApps;
import com.flpv.kpz.FLPVKpz;
import com.flpv.pvd.PvdBase;
import com.flpv.server.FLPVBuild;
import com.flpv.server.FLPVCapture;
import com.flpv.server.FLPVOnboarding;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class FLPVHomeSpawn {
   public static final String APP = "hspawn";
   static final int C_CHOOSE = 1;
   public static final int S_OFFER = 1;
   public static final int S_CHOSEN = 2;
   private static final long WAIT_MS = 5000L;
   public static final int BARRACKS = 0;
   public static final int HOME = 1;
   public static final int TENT = 2;
   private static final Map<UUID, FLPVHomeSpawn.Choice> CHOSEN = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

   private FLPVHomeSpawn() {
   }

   static String why(ServerPlayer var0, FLPVHousing.Apt var1) {
      if (!FLPVHousing.active(var1)) {
         return "аренда дома кончилась";
      } else if (!var1.dim.equals(FLPVHousing.dimOf(var0.level()))) {
         return "дом в другом мире";
      } else if (FLPVHousingConfig.get().enabled && FLPVHousingConfig.areaAt(var1.dim, var1.cx, var1.cz) != null) {
         double var2 = var1.baseY == Integer.MIN_VALUE ? var0.getY() : var1.baseY + 1.0;
         if (FLPVHousing.sideWhy(var0, var1.dim, var1.cx, var1.cz) == null && FLPVHousing.nogoWhy(var0, var1.dim, var1.cx, var1.cz, var2) == null) {
            if (FLPVCapture.phase(System.currentTimeMillis()).fighting()) {
               double[] var4 = FLPVCapture.activeArea();
               if (var4 != null && x(var1) >= var4[0] && x(var1) <= var4[2] && z(var1) >= var4[1] && z(var1) <= var4[3]) {
                  return "в квадрате вашего дома идёт бой";
               }
            }

            return null;
         } else {
            return "дом в зоне другой стороны";
         }
      } else {
         return "участок больше не в жилой зоне";
      }
   }

   private static double x(FLPVHousing.Apt var0) {
      return (var0.cx << 4) + 8.0;
   }

   private static double z(FLPVHousing.Apt var0) {
      return (var0.cz << 4) + 8.0;
   }

   public static FLPVHousing.Apt homeOf(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      if (FLPVTeams.teamOf(var0).isPlayable() && !FLPVOnboarding.isPending(var1) && !FLPVKpz.isCuffed(var1) && !FLPVKpz.isJailed(var1)) {
         FLPVHousing.Apt var2 = FLPVHousing.ofOwner(var1);
         if (var2 != null && why(var0, var2) == null) {
            return var2;
         } else {
            for (FLPVHousing.Apt var4 : FLPVHousing.all()) {
               if (var4 != var2 && FLPVHousing.levelOf(var1, var4) == 3 && why(var0, var4) == null) {
                  return var4;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public static void offer(ServerPlayer var0) {
      CHOSEN.remove(var0.getUUID());
      boolean var1 = homeOf(var0) != null;
      FLPVBuild.PlacedStructureState var2 = tentOf(var0);
      if (var1 || var2 != null) {
         FLPVApps.send(var0, "hspawn", 1, var2x -> {
            var2x.writeBoolean(var1);
            var2x.writeUtf(var2 == null ? "" : PvdBase.nameOf(var2), 80);
         });
      }
   }

   private static FLPVBuild.PlacedStructureState tentOf(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      if (FLPVTeams.teamOf(var0).isPlayable() && !FLPVOnboarding.isPending(var1) && !FLPVKpz.isCuffed(var1) && !FLPVKpz.isJailed(var1)) {
         BlockPos var2 = var0.getLastDeathLocation().<BlockPos>map(GlobalPos::pos).orElse(var0.blockPosition());
         FLPVBuild.PlacedStructureState var3 = PvdBase.tentFor(var0, var2.getX(), var2.getZ());
         if (var3 != null && FLPVCapture.phase(System.currentTimeMillis()).fighting()) {
            double[] var4 = FLPVCapture.activeArea();
            if (var4 != null && var3.x >= var4[0] && var3.x <= var4[2] && var3.z >= var4[1] && var3.z <= var4[3]) {
               return null;
            }
         }

         return var3;
      } else {
         return null;
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         byte var3 = var2.readByte();
         long var4 = System.currentTimeMillis();
         Long var6 = LAST.put(var0.getUUID(), var4);
         if (var6 != null && var4 - var6 < 200L) {
            tell(var0, "");
         } else {
            tell(var0, choose(var0, var3));
         }
      }
   }

   private static void tell(ServerPlayer var0, String var1) {
      FLPVHomeSpawn.Choice var2 = CHOSEN.get(var0.getUUID());
      FLPVApps.send(var0, "hspawn", 2, var2x -> {
         var2x.writeByte(var2 == null ? 0 : (var2.home != null ? 1 : 2));
         var2x.writeUtf(var1 == null ? "" : var1, 100);
      });
   }

   public static String choose(ServerPlayer var0, boolean var1) {
      return choose(var0, var1 ? 1 : 0);
   }

   public static String choose(ServerPlayer var0, int var1) {
      UUID var2 = var0.getUUID();
      if (FLPVServerEvents.RESPAWN_COOLDOWN_ENDS.containsKey(var2) && (!var0.isAlive() || var0.isSpectator())) {
         FLPVHomeSpawn.Choice var3 = CHOSEN.get(var2);
         if (var1 == (var3 == null ? 0 : (var3.home != null ? 1 : 2))) {
            return null;
         } else {
            if (var3 != null) {
               CHOSEN.remove(var2);
               FLPVServerEvents.redirectDead(var0, var3.x, var3.y, var3.z);
            }

            if (var1 == 0) {
               return null;
            } else if (var1 == 2) {
               FLPVBuild.PlacedStructureState var7 = tentOf(var0);
               if (var7 == null) {
                  return "палатка ПВД сейчас не работает";
               } else {
                  go(var0, null, var7);
                  return null;
               }
            } else {
               FLPVHousing.Apt var4 = homeOf(var0);
               if (var4 == null) {
                  FLPVHousing.Apt var5 = FLPVHousing.ofOwner(var2);
                  String var6 = var5 == null ? null : why(var0, var5);
                  return var6 == null ? "дома у вас сейчас нет" : var6;
               } else {
                  go(var0, var4, null);
                  return null;
               }
            }
         }
      } else {
         return "";
      }
   }

   private static void go(ServerPlayer var0, FLPVHousing.Apt var1, FLPVBuild.PlacedStructureState var2) {
      double[] var3 = var1 == null
         ? FLPVServerEvents.redirectDead(var0, var2.x, var2.y + 0.1, var2.z)
         : FLPVServerEvents.redirectDead(var0, x(var1), var1.baseY == Integer.MIN_VALUE ? var0.getY() : var1.baseY + 2.0, z(var1));
      CHOSEN.put(var0.getUUID(), new FLPVHomeSpawn.Choice(var1, var2 == null ? 0L : var2.id, var3[0], var3[1], var3[2]));
   }

   public static void again(ServerPlayer var0) {
      FLPVHomeSpawn.Choice var1 = CHOSEN.get(var0.getUUID());
      if (var1 != null) {
         FLPVBuild.PlacedStructureState var2 = var1.home == null ? FLPVBuild.findPlacedById(var1.tent) : null;
         if (var1.home == null && var2 == null) {
            CHOSEN.remove(var0.getUUID());
         } else {
            go(var0, var1.home, var2);
         }
      }
   }

   public static boolean loading(ServerPlayer var0, long var1) {
      FLPVHomeSpawn.Choice var3 = CHOSEN.get(var0.getUUID());
      if (var3 != null && System.currentTimeMillis() <= var1 + 5000L && var0.serverLevel().getChunkSource().getChunkNow(var3.cx(), var3.cz()) == null) {
         FLPVServerEvents.preloadArrival(var0.serverLevel(), (var3.cx() << 4) + 8.0, (var3.cz() << 4) + 8.0);
         return true;
      } else {
         return false;
      }
   }

   public static double[] arrival(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      LAST.remove(var1);
      FLPVHomeSpawn.Choice var2 = CHOSEN.remove(var1);
      if (var2 == null || !FLPVServerEvents.RESPAWN_COOLDOWN_ENDS.containsKey(var1)) {
         return null;
      } else if (var2.home == null) {
         FLPVBuild.PlacedStructureState var6 = tentOf(var0);
         if (var6 != null) {
            return PvdBase.insideTent(var0.serverLevel(), var6);
         } else {
            var0.sendSystemMessage(Component.literal("§e[ПВД] §fПалатка больше не работает. Вы в казарме."));
            return null;
         }
      } else {
         FLPVHousing.Apt var3 = homeOf(var0);
         String var4 = var3 == null ? why(var0, var2.home) : null;
         double[] var5 = var3 == null ? null : spot(var0, var3);
         if (var5 == null) {
            var0.sendSystemMessage(
               Component.literal(
                  "§e[Жильё] §fДомой не получилось: "
                     + (var4 != null ? var4 : (var3 == null ? "дома у вас сейчас нет" : "в доме нет свободного места"))
                     + ". Вы в казарме."
               )
            );
         }

         return var5;
      }
   }

   private static boolean harmless(BlockState var0) {
      return var0.getFluidState().isEmpty()
         && !var0.is(BlockTags.FIRE)
         && !var0.is(Blocks.POWDER_SNOW)
         && !var0.is(Blocks.COBWEB)
         && !var0.is(Blocks.SWEET_BERRY_BUSH)
         && !var0.is(BlockTags.PORTALS);
   }

   public static double[] spot(ServerPlayer var0, FLPVHousing.Apt var1) {
      ServerLevel var2 = var0.serverLevel();
      FLPVHomeSpawn.Ground var3 = new FLPVHomeSpawn.Ground(var2, var1);
      if (var3.near[4] == null) {
         return null;
      } else {
         int var4 = var3.street() + 1;
         int var5 = Math.max(var2.getMinBuildHeight() + 1, var4 - 12);
         int var6 = Math.min(var2.getMaxBuildHeight() - 3, var4 + Math.max(12, FLPVHousingConfig.get().buildUp));
         ArrayList<double[]> var7 = new ArrayList<>();

         for (int var8 = 1; var8 < 15; var8++) {
            for (int var9 = 1; var9 < 15; var9++) {
               for (int var10 = var5; var10 <= var6; var10++) {
                  VoxelShape var11 = var3.shape(var8, var10 - 1, var9);
                  if (!var11.isEmpty()) {
                     double var12 = var11.max(Axis.Y);
                     BlockState var14 = var3.state(var8, var10 - 1, var9);
                     if (!(var12 < 0.4)
                        && !(var12 > 1.0)
                        && harmless(var14)
                        && !var14.is(Blocks.MAGMA_BLOCK)
                        && !var14.is(Blocks.CACTUS)
                        && !var14.is(BlockTags.CAMPFIRES)) {
                        VoxelShape var15 = var3.shape(var8, var10, var9);
                        double var16 = var15.isEmpty() ? 0.0 : var15.max(Axis.Y);
                        if (!(var16 > 0.5)
                           && harmless(var3.state(var8, var10, var9))
                           && var3.open(var8, var10 + 1, var9)
                           && (!(var16 > 0.2) || var3.open(var8, var10 + 2, var9))) {
                           int var18 = roof(var3, var8, var10, var9);
                           if (var18 >= 0) {
                              int var19 = 0;
                              int var20 = 0;

                              for (Direction var22 : Plane.HORIZONTAL) {
                                 int var23 = var22.getStepX();
                                 int var24 = var22.getStepZ();
                                 if (var3.open(var8 + var23, var10 + 1, var9 + var24)
                                    && var3.shape(var8 + var23, var10, var9 + var24).isEmpty()
                                    && !var3.shape(var8 + var23, var10 - 1, var9 + var24).isEmpty()) {
                                    var20++;
                                 }

                                 for (int var25 = 1; var25 <= 16; var25++) {
                                    if (!var3.shape(var8 + var23 * var25, var10 + 1, var9 + var24 * var25).isEmpty()) {
                                       var19++;
                                       break;
                                    }
                                 }
                              }

                              double var28 = Math.hypot(var8 + 0.5 - 8.0, var9 + 0.5 - 8.0)
                                 + (var18 == 0 ? 40.0 : 0.0)
                                 + (4 - var19) * 6.0
                                 + (4 - var20) * 1.5
                                 + (var10 >= var4 ? (var10 - var4) * 2.5 : (var4 - var10) * 3.0)
                                 + (Block.isFaceFull(var11, Direction.UP) ? 0.0 : 4.0);
                              var7.add(new double[]{var28, var3.x0 + var8 + 0.5, var16 > 0.0 ? var10 + var16 : var10 - 1 + var12, var3.z0 + var9 + 0.5});
                           }
                        }
                     }
                  }
               }
            }
         }

         var7.sort(Comparator.comparingDouble(var0x -> var0x[0]));

         for (double[] var27 : var7) {
            if (var2.noCollision(var0, new AABB(var27[1] - 0.3, var27[2] + 0.001, var27[3] - 0.3, var27[1] + 0.3, var27[2] + 1.8, var27[3] + 0.3))) {
               return new double[]{var27[1], var27[2], var27[3]};
            }
         }

         return null;
      }
   }

   private static int roof(FLPVHomeSpawn.Ground var0, int var1, int var2, int var3) {
      for (int var4 = 2; var4 <= 15; var4++) {
         if (!var0.shape(var1, var2 + var4, var3).isEmpty() && !var0.state(var1, var2 + var4, var3).is(BlockTags.LEAVES)) {
            for (int var5 = 1; var5 < 4; var5++) {
               if (var0.shape(var1, var2 + var4 + var5, var3).isEmpty()) {
                  return 1;
               }
            }

            return -1;
         }
      }

      return 0;
   }

   private record Choice(FLPVHousing.Apt home, long tent, double x, double y, double z) {
      int cx() {
         FLPVBuild.PlacedStructureState var1 = this.home == null ? FLPVBuild.findPlacedById(this.tent) : null;
         return this.home != null ? this.home.cx : (var1 == null ? 0 : (int)Math.floor(var1.x) >> 4);
      }

      int cz() {
         FLPVBuild.PlacedStructureState var1 = this.home == null ? FLPVBuild.findPlacedById(this.tent) : null;
         return this.home != null ? this.home.cz : (var1 == null ? 0 : (int)Math.floor(var1.z) >> 4);
      }
   }

   private static final class Ground {
      final LevelChunk[] near = new LevelChunk[9];
      final int x0;
      final int z0;
      final MutableBlockPos at = new MutableBlockPos();

      Ground(ServerLevel var1, FLPVHousing.Apt var2) {
         this.x0 = var2.cx << 4;
         this.z0 = var2.cz << 4;

         for (int var3 = 0; var3 < 9; var3++) {
            this.near[var3] = var1.getChunkSource().getChunkNow(var2.cx + var3 % 3 - 1, var2.cz + var3 / 3 - 1);
         }
      }

      LevelChunk chunk(int var1, int var2) {
         int var3 = (var1 >> 4) + 1;
         int var4 = (var2 >> 4) + 1;
         return var3 >= 0 && var3 <= 2 && var4 >= 0 && var4 <= 2 ? this.near[var4 * 3 + var3] : null;
      }

      BlockState state(int var1, int var2, int var3) {
         LevelChunk var4 = this.chunk(var1, var3);
         return var4 == null ? Blocks.AIR.defaultBlockState() : var4.getBlockState(this.at.set(this.x0 + var1, var2, this.z0 + var3));
      }

      VoxelShape shape(int var1, int var2, int var3) {
         BlockState var4 = this.state(var1, var2, var3);
         if (var4.isAir()) {
            return Shapes.empty();
         } else {
            try {
               return var4.getCollisionShape(this.chunk(var1, var3), this.at);
            } catch (RuntimeException var6) {
               return Shapes.block();
            }
         }
      }

      boolean open(int var1, int var2, int var3) {
         return this.shape(var1, var2, var3).isEmpty() && FLPVHomeSpawn.harmless(this.state(var1, var2, var3));
      }

      int street() {
         int[] var1 = new int[136];
         int var2 = 0;

         for (int var3 = 0; var3 < 2; var3++) {
            for (int var4 = -var3; var4 < 16 + var3; var4++) {
               int[][] var5 = new int[][]{{var4, -var3}, {var4, 15 + var3}, {-var3, var4}, {15 + var3, var4}};

               for (int[] var9 : var5) {
                  LevelChunk var10 = this.chunk(var9[0], var9[1]);
                  if (var10 != null && var2 < var1.length) {
                     var1[var2++] = var10.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var9[0] & 15, var9[1] & 15);
                  }
               }
            }
         }

         Arrays.sort(var1, 0, var2);
         return var1[var2 / 4];
      }
   }
}
