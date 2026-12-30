package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.CraterModel;
import com.flpv.inbound.registry.ModBlocks;
import com.flpv.inbound.registry.ModDataMaps;
import com.flpv.inbound.util.Terrain;
import com.flpv.inbound.warhead.GroundMaterial;
import com.flpv.inbound.warhead.MaterialPath;
import com.flpv.inbound.warhead.SurfaceBlocks;
import com.flpv.inbound.warhead.SurfaceDamage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class CraterJob {
   private static final int LOOKAHEAD = 4;
   private static final int MAX_DEPTH = 96;
   private static final float BLAST_PROOF = 1200.0F;
   private final Detonation d;
   private final BlockPos gz;
   private final int outer;
   private final List<ChunkPos> chunks = new ArrayList<>();
   private int next;
   private int column;
   @Nullable
   private CraterModel.Soil soil;
   private List<BlockState> rim = List.of();

   public CraterJob(Detonation var1, int var2) {
      this.d = var1;
      this.gz = BlockPos.containing(var1.burst().x, var1.groundY(), var1.burst().z);
      this.outer = Mth.ceil(var1.blocks(CraterModel.radius(var1.yieldKt(), CraterModel.Soil.WET)) * 2.0) + 1;
      ChunkPos var3 = new ChunkPos(this.gz);
      int var4 = (this.outer >> 4) + 1;

      for (int var5 = var3.x - var4; var5 <= var3.x + var4; var5++) {
         for (int var6 = var3.z - var4; var6 <= var3.z + var4; var6++) {
            ChunkPos var7 = new ChunkPos(var5, var6);
            if (this.nearest(var7) <= this.outer) {
               this.chunks.add(var7);
            }
         }
      }

      this.chunks.sort(Comparator.comparingDouble(this::nearest));
      this.next = Mth.clamp(var2, 0, this.chunks.size());
   }

   public Detonation detonation() {
      return this.d;
   }

   public int progress() {
      return this.next;
   }

   @Nullable
   public CraterModel.Soil soil() {
      return this.soil;
   }

   private double nearest(ChunkPos var1) {
      double var2 = Mth.clamp(this.gz.getX(), var1.getMinBlockX(), var1.getMaxBlockX()) - this.gz.getX();
      double var4 = Mth.clamp(this.gz.getZ(), var1.getMinBlockZ(), var1.getMaxBlockZ()) - this.gz.getZ();
      return Math.sqrt(var2 * var2 + var4 * var4);
   }

   public CraterJob.Step step(ServerLevel var1, RandomSource var2) {
      if (this.next >= this.chunks.size()) {
         this.release(var1);
         return CraterJob.Step.DONE;
      } else if (this.soil == null && !this.sampleSoil(var1)) {
         return CraterJob.Step.WAIT;
      } else {
         for (int var3 = this.next; var3 < Math.min(this.chunks.size(), this.next + 4); var3++) {
            NuclearTickets.hold(var1, this.chunks.get(var3), true);
         }

         ChunkPos var4 = this.chunks.get(this.next);
         if (!NuclearTickets.neighbourhoodLoaded(var1, var4)) {
            return CraterJob.Step.WAIT;
         } else {
            this.dig(var1, var4.getMinBlockX() + (this.column & 15), var4.getMinBlockZ() + (this.column >> 4), var2);
            if (++this.column >= 256) {
               this.column = 0;
               NuclearTickets.hold(var1, var4, false);
               this.next++;
            }

            return CraterJob.Step.PROGRESS;
         }
      }
   }

   private boolean sampleSoil(ServerLevel var1) {
      ChunkPos var2 = new ChunkPos(this.gz);
      NuclearTickets.hold(var1, var2, true);
      if (!Terrain.ready(var1, var2.x, var2.z)) {
         return false;
      } else {
         GroundMaterial var3 = GroundMaterial.sample(var1, this.gz);
         this.soil = var3.soil();
         this.rim = var3.debris();
         if (this.next > 0) {
            NuclearTickets.hold(var1, var2, false);
         }

         return true;
      }
   }

   private void dig(ServerLevel var1, int var2, int var3, RandomSource var4) {
      CraterJob.Profile var5 = new CraterJob.Profile() {
         @Override
         public double depth(double var1) {
            return CraterJob.this.d.blocks(CraterModel.profileDepth(CraterJob.this.d.metres(var1), CraterJob.this.d.yieldKt(), CraterJob.this.soil));
         }

         @Override
         public double rim(double var1) {
            return CraterJob.this.d.blocks(CraterModel.rimHeight(CraterJob.this.d.metres(var1), CraterJob.this.d.yieldKt(), CraterJob.this.soil));
         }
      };
      digColumn(
         var1,
         var2,
         var3,
         this.d.burst(),
         this.outer,
         this.d.seed() % 13L,
         var5,
         this.rim,
         ((Block)ModBlocks.TRINITITE.get()).defaultBlockState(),
         CraterJob.Mode.VAPORIZE,
         var4
      );
   }

   public static void digColumn(
      ServerLevel var0,
      int var1,
      int var2,
      Vec3 var3,
      double var4,
      double var6,
      CraterJob.Profile var8,
      List<BlockState> var9,
      @Nullable BlockState var10,
      CraterJob.Mode var11,
      RandomSource var12
   ) {
      double var13 = var1 + 0.5 - var3.x;
      double var15 = var2 + 0.5 - var3.z;
      if (!(var13 * var13 + var15 * var15 > var4 * var4)) {
         double var17 = 1.0 + 0.08 * Math.sin(Math.atan2(var15, var13) * 7.0 + var6);
         double var19 = Math.hypot(var13, var15) / var17;
         double var21 = var8.depth(var19);
         double var23 = var8.rim(var19);
         if (var21 <= 0.0) {
            if (var11 == CraterJob.Mode.VAPORIZE) {
               if (var23 < 1.0) {
                  return;
               }
            } else if (var23 <= 0.0) {
               return;
            }
         }

         int var25 = Terrain.height(var0, Types.MOTION_BLOCKING_NO_LEAVES, var1, var2);
         int var26 = naturalSurface(var0, var1, var2, var25);
         if (var11 == CraterJob.Mode.DIG) {
            var26 = SurfaceBlocks.excavationTop(var0, var1, var2, var26, var25, var3.y);
         }

         MutableBlockPos var27 = new MutableBlockPos(var1, 0, var2);
         double var28 = var23 - var21;
         BlockPos var30 = null;
         double var31 = 0.0;
         Explosion var33 = var11 == CraterJob.Mode.DIG
            ? new Explosion(var0, (Entity)null, var3.x, var3.y, var3.z, (float)var4, false, BlockInteraction.DESTROY)
            : null;
         if (var11 == CraterJob.Mode.DIG) {
            BlockState var34 = var0.getBlockState(var27.setY(var26 - 1));
            if (var34.getBlock().defaultDestroyTime() < 0.0F || var34.getExplosionResistance(var0, var27, var33) >= 1200.0F) {
               return;
            }

            if (var28 < 0.0) {
               double var35 = -var28;
               double var37 = SurfaceBlocks.cohesive(var34) ? Double.NaN : var12.nextDouble();
               int var39 = 0;

               for (int var40 = var26 - 1; var40 >= var0.getMinBuildHeight() && var35 > 1.0E-9; var40--) {
                  BlockState var41 = var0.getBlockState(var27.setY(var40));
                  if (var41.isAir()
                     || !var41.getFluidState().isEmpty()
                     || var41.getBlock().defaultDestroyTime() < 0.0F
                     || var41.getExplosionResistance(var0, var27, var33) >= 1200.0F) {
                     break;
                  }

                  boolean var42 = SurfaceBlocks.cohesive(var41);
                  double var43 = var42
                     ? MaterialPath.inside(var41.getCollisionShape(var0, var27), var27, new Vec3(var1 + 0.5, var40 + 1, var2 + 0.5), new Vec3(0.0, -1.0, 0.0), 1.0)
                     : 1.0;
                  if (!(var43 > 0.0)) {
                     break;
                  }

                  double var45 = var43 * ModDataMaps.Penetrability.of(var41).thickness();
                  if (!(var35 + 1.0E-9 >= var45)) {
                     if (var42) {
                        var30 = var27.immutable();
                        var31 = var35 / var45;
                     } else if ((Double.isNaN(var37) ? var12.nextDouble() : var37) >= 1.0 - var35 / var45) {
                        var39++;
                     }
                     break;
                  }

                  var35 -= var45;
                  var39++;
               }

               var28 = -var39;
            } else if (var28 > 0.0 && SurfaceBlocks.cohesive(var34)) {
               var28 = Math.floor(var28);
            } else {
               double var49 = Math.floor(var28);
               var28 = var49 + (var12.nextDouble() < var28 - var49 ? 1 : 0);
            }
         }

         if (!(var28 < 0.0)) {
            if (var28 >= 1.0 && !var9.isEmpty()) {
               int var48 = Mth.floor(var26 + var28);

               for (int var51 = var26; var51 < var48; var51++) {
                  BlockState var53 = var0.getBlockState(var27.setY(var51));
                  if (var53.canBeReplaced()) {
                     ColumnScar.replace(var0, var27, var53, (BlockState)var9.get(var12.nextInt(var9.size())));
                  }
               }
            }
         } else {
            int var47 = Mth.floor(var26 + var28);
            BlockState var50 = var0.getBlockState(var27.setY(var26)).getFluidState().isSource() ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();

            for (int var36 = var11 == CraterJob.Mode.VAPORIZE ? var25 - 1 : var26 - 1; var36 >= var47; var36--) {
               BlockState var54 = var0.getBlockState(var27.setY(var36));
               if (var36 < var26 || var54.getFluidState().isEmpty()) {
                  if (var11 == CraterJob.Mode.DIG && (var54.getBlock().defaultDestroyTime() < 0.0F || var54.getExplosionResistance(var0, var27, var33) >= 1200.0F)) {
                     break;
                  }

                  if (!var54.isAir() && var54.getBlock().defaultDestroyTime() >= 0.0F) {
                     ColumnScar.replace(var0, var27, var54, var36 < var26 ? var50 : Blocks.AIR.defaultBlockState());
                  }
               }
            }

            BlockState var52 = var0.getBlockState(var27.setY(var47 - 1));
            if (var10 != null
               && var21 > var23
               && var12.nextFloat() < 0.3F
               && !var52.isAir()
               && var52.getFluidState().isEmpty()
               && var52.getBlock().defaultDestroyTime() >= 0.0F) {
               ColumnScar.replace(var0, var27, var52, var10);
            }
         }

         if (var30 != null) {
            SurfaceDamage.mark(var0, var30, var0.getBlockState(var30), var31);
         }
      }
   }

   public static int naturalSurface(ServerLevel var0, int var1, int var2, int var3) {
      MutableBlockPos var4 = new MutableBlockPos(var1, 0, var2);

      for (int var5 = var3 - 1; var5 >= Math.max(var0.getMinBuildHeight(), var3 - 96); var5--) {
         if (BlockResponse.of(var0.getBlockState(var4.setY(var5))).kind() == BlockResponse.Kind.GROUND) {
            return var5 + 1;
         }
      }

      return var3;
   }

   public void release(ServerLevel var1) {
      if (this.soil == null) {
         NuclearTickets.hold(var1, new ChunkPos(this.gz), false);
      }

      for (int var2 = this.next; var2 < Math.min(this.chunks.size(), this.next + 4); var2++) {
         NuclearTickets.hold(var1, this.chunks.get(var2), false);
      }
   }

   public static enum Mode {
      VAPORIZE,
      DIG;
   }

   public interface Profile {
      double depth(double var1);

      double rim(double var1);
   }

   public static enum Step {
      PROGRESS,
      WAIT,
      DONE;
   }
}
