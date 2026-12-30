package com.flpv.inbound.warhead;

import com.flpv.housing.FLPVHousing;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearEvents;
import com.flpv.inbound.registry.ModAttachments;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import org.jetbrains.annotations.Nullable;

public final class CraterFalls {
   public static final int LIVE_CAP = 48;
   public static final int TOTAL_CAP = 96;
   static final int GRACE = 200;
   static final int OPEN_LIMIT = 6200;
   private final Map<UUID, CraterFalls.Zone> zones = new HashMap<>();
   private final List<CraterFalls.Live> live = new ArrayList<>();
   private long pruned = Long.MIN_VALUE;
   private long settled;

   public static CraterFalls get(ServerLevel var0) {
      return ModAttachments.get(var0, ModAttachments.CRATER_FALLS);
   }

   void open(ServerLevel var1, UUID var2, Vec3 var3, double var4) {
      this.zones
         .put(
            var2,
            new CraterFalls.Zone(
               Mth.floor(var3.x - var4),
               Mth.floor(var3.z - var4),
               Mth.floor(var3.x + var4),
               Mth.floor(var3.z + var4),
               var1.getGameTime() + 6200L
            )
         );
   }

   void close(ServerLevel var1, UUID var2) {
      CraterFalls.Zone var3 = this.zones.get(var2);
      if (var3 != null) {
         var3.until = Math.min(var3.until, var1.getGameTime() + 200L);
      }
   }

   public long settled() {
      return this.settled;
   }

   public static void onEntityJoin(EntityJoinLevelEvent var0) {
      if (!var0.loadedFromDisk() && var0.getLevel() instanceof ServerLevel var2 && var0.getEntity().getType() == EntityType.FALLING_BLOCK) {
         FallingBlockEntity var3 = (FallingBlockEntity)var0.getEntity();
         BlockPos var4 = var3.getStartPos();
         if (var3.time == 0 && var4.equals(var3.blockPosition()) && var2.getBlockState(var4).isAir()) {
            if (get(var2).settle(var2, var3, var4)) {
               var0.setCanceled(true);
            }
         }
      }
   }

   private boolean settle(ServerLevel var1, FallingBlockEntity var2, BlockPos var3) {
      this.prune(var1);
      ArrayList var4 = new ArrayList(2);

      for (CraterFalls.Zone var6 : this.zones.values()) {
         if (var6.contains(var3)) {
            var4.add(var6);
         }
      }

      boolean var12 = !var4.isEmpty();
      if (!var12) {
         for (Detonation var7 : NuclearEvents.get(var1).detonations()) {
            double var8 = var1.getGameTime() - var7.gameTime();
            double var10 = var7.arrivalTicks(var3.getCenter().distanceTo(var7.burst()));
            if (var8 >= var10 && var8 <= var10 + 200.0 && var7.psi(var3.getCenter()) >= 0.34) {
               var12 = true;
               break;
            }
         }
      }

      if (!var12) {
         return false;
      } else {
         BlockPos var14 = restingPlace(var1, var2, var3);
         if (var14 != null && !FLPVHousing.blastKeeps(var1, var14) && var1.setBlock(var14, Block.updateFromNeighbourShapes(var2.getBlockState(), var1, var14), 3)) {
            this.settled++;
            return true;
         } else {
            this.settled++;
            return true;
         }
      }
   }

   private void admit(FallingBlockEntity var1, List<CraterFalls.Zone> var2) {
      this.live.add(new CraterFalls.Live(var1, var2));

      for (CraterFalls.Zone var4 : var2) {
         var4.live++;
      }
   }

   private void prune(ServerLevel var1) {
      long var2 = var1.getGameTime();
      if (this.pruned != var2) {
         this.pruned = var2;
         this.zones.values().removeIf(var2x -> var2x.until < var2);
         if (this.zones.isEmpty()) {
            this.live.clear();
         } else {
            this.live.removeIf(var1x -> {
               boolean var2x = var1x.entity.isRemoved() || var1.getEntity(var1x.entity.getId()) != var1x.entity;
               if (var2x) {
                  for (CraterFalls.Zone var4 : var1x.zones) {
                     var4.live--;
                  }
               }

               return var2x;
            });
         }
      }
   }

   @Nullable
   private static BlockPos restingPlace(ServerLevel var0, FallingBlockEntity var1, BlockPos var2) {
      BlockState var3 = var1.getBlockState();
      Class var4 = var3.getBlock().getClass();
      boolean var5 = var4 == ConcretePowderBlock.class;
      if (var1.blockData == null && (var3.getBlock() instanceof FallingBlock || var5)) {
         MutableBlockPos var6 = var2.mutable();
         boolean var7 = false;

         while (var6.getY() > var0.getMinBuildHeight()) {
            BlockState var8 = var0.getBlockState(var6.below());
            if (!FallingBlock.isFree(var8)) {
               break;
            }

            var7 |= !var8.getFluidState().isEmpty();
            var6.move(Direction.DOWN);
         }

         if (var6.getY() > var0.getMinBuildHeight() && (!var5 || !var7)) {
            BlockPos var10 = var6.below();
            if (!var0.getBlockState(var10).isFaceSturdy(var0, var10, Direction.UP)) {
               return null;
            } else {
               BlockState var9 = var0.getBlockState(var6);
               return var9.canBeReplaced(new DirectionalPlaceContext(var0, var6, Direction.DOWN, ItemStack.EMPTY, Direction.UP)) && var3.canSurvive(var0, var6)
                  ? var6.immutable()
                  : null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private record Live(FallingBlockEntity entity, List<CraterFalls.Zone> zones) {
   }

   private static final class Zone {
      final int minX;
      final int minZ;
      final int maxX;
      final int maxZ;
      long until;
      int live;

      Zone(int var1, int var2, int var3, int var4, long var5) {
         this.minX = var1;
         this.minZ = var2;
         this.maxX = var3;
         this.maxZ = var4;
         this.until = var5;
      }

      boolean contains(BlockPos var1) {
         return var1.getX() >= this.minX && var1.getX() <= this.maxX && var1.getZ() >= this.minZ && var1.getZ() <= this.maxZ;
      }
   }
}
