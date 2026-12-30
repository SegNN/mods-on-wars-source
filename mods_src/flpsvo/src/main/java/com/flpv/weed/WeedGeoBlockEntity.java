package com.flpv.weed;

import com.flpv.block.entity.FLPVBlockEntities;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class WeedGeoBlockEntity extends BlockEntity implements GeoBlockEntity {
   public static final long GROW_TICKS = 18000L;
   public static final long DIE_TICKS = 6000L;
   public static final long TOBACCO_TICKS = 6000L;
   public static final int BUDS = 9;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private UUID owner;
   private long growAt;
   private long dryAt;
   private int cut;
   private boolean tobacco;

   public WeedGeoBlockEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)FLPVBlockEntities.WEED_GEO.get(), var1, var2);
   }

   public UUID owner() {
      return this.owner;
   }

   public void setOwner(UUID var1) {
      this.owner = var1;
      this.setChanged();
   }

   public long growAt() {
      return this.growAt;
   }

   public long dryAt() {
      return this.dryAt;
   }

   void startGrowing(long var1) {
      this.growAt = var1 + (this.tobacco ? 6000L : 18000L);
      this.dryAt = 0L;
      this.changed();
   }

   public int cutMask() {
      return this.cut;
   }

   public boolean tobacco() {
      return this.tobacco;
   }

   void planted(boolean var1) {
      this.tobacco = var1;
   }

   boolean cut(int var1) {
      if (var1 >= 0 && var1 < 9 && (this.cut & 1 << var1) == 0) {
         this.cut |= 1 << var1;
         this.changed();
         return true;
      } else {
         return false;
      }
   }

   boolean allCut() {
      return this.cut == 511;
   }

   public static Set<String> cutBones(int var0) {
      HashSet var1 = new HashSet();

      for (int var2 = 0; var2 < 9; var2++) {
         if ((var0 & 1 << var2) != 0) {
            var1.add("bud_" + (var2 + 1));
            var1.add("leaf_" + (var2 + 1));
         }
      }

      return var1;
   }

   void resetGrowth() {
      this.growAt = 0L;
      this.dryAt = 0L;
      this.cut = 0;
      this.changed();
   }

   void skip(long var1) {
      if (this.growAt > 0L) {
         this.growAt = var1;
      } else if (this.dryAt > 0L) {
         this.dryAt = var1 - 6000L;
      }

      this.changed();
   }

   private void changed() {
      this.setChanged();
      if (this.level != null && !this.level.isClientSide) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
      }
   }

   public static void serverTick(Level var0, BlockPos var1, BlockState var2, WeedGeoBlockEntity var3) {
      if ((var0.getGameTime() + var1.asLong()) % 20L == 0L) {
         var3.update(var0, var1, var2);
      }
   }

   void update(Level var1, BlockPos var2, BlockState var3) {
      if (var3.getBlock() instanceof WeedPotBlock
         && (Boolean)var3.getValue(WeedPotBlock.PLANTED)
         && !(Boolean)var3.getValue(WeedPotBlock.DEAD)
         && (Integer)var3.getValue(WeedPotBlock.SOIL) == 2) {
         long var4 = var1.getGameTime();
         BlockState var6 = var3;

         int var7;
         for (var7 = (Integer)var3.getValue(WeedPotBlock.STAGE);
            var6.getValue(WeedPotBlock.WET) && this.growAt > 0L && var4 >= this.growAt && var7 < 4;
            var6 = (BlockState)((BlockState)var6.setValue(WeedPotBlock.STAGE, var7)).setValue(WeedPotBlock.WET, false)
         ) {
            var7++;
            this.dryAt = var7 < 4 ? this.growAt : 0L;
            this.growAt = 0L;
         }

         if (!(Boolean)var6.getValue(WeedPotBlock.WET) && var7 >= 1 && var7 < 4 && this.dryAt > 0L && var4 >= this.dryAt + 6000L) {
            var6 = (BlockState)((BlockState)((BlockState)((BlockState)var6.setValue(WeedPotBlock.SOIL, 3)).setValue(WeedPotBlock.STAGE, 0))
                  .setValue(WeedPotBlock.PLANTED, false))
               .setValue(WeedPotBlock.DEAD, true);
            this.growAt = 0L;
            this.dryAt = 0L;
         }

         if (var6 != var3) {
            var1.setBlock(var2, var6, 3);
            this.changed();
         }
      }
   }

   protected void saveAdditional(CompoundTag var1) {
      super.saveAdditional(var1);
      if (this.owner != null) {
         var1.putUUID("Owner", this.owner);
      }

      if (this.growAt > 0L) {
         var1.putLong("GrowAt", this.growAt);
      }

      if (this.dryAt > 0L) {
         var1.putLong("DryAt", this.dryAt);
      }

      if (this.cut != 0) {
         var1.putInt("Cut", this.cut);
      }

      if (this.tobacco) {
         var1.putBoolean("Tobacco", true);
      }
   }

   public void load(CompoundTag var1) {
      super.load(var1);
      this.owner = var1.hasUUID("Owner") ? var1.getUUID("Owner") : null;
      this.growAt = var1.getLong("GrowAt");
      this.dryAt = var1.getLong("DryAt");
      this.cut = var1.getInt("Cut");
      this.tobacco = var1.getBoolean("Tobacco");
   }

   public CompoundTag getUpdateTag() {
      CompoundTag var1 = new CompoundTag();
      if (this.growAt > 0L) {
         var1.putLong("GrowAt", this.growAt);
      }

      if (this.dryAt > 0L) {
         var1.putLong("DryAt", this.dryAt);
      }

      if (this.cut != 0) {
         var1.putInt("Cut", this.cut);
      }

      if (this.tobacco) {
         var1.putBoolean("Tobacco", true);
      }

      return var1;
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public AABB getRenderBoundingBox() {
      return new AABB(this.worldPosition).expandTowards(0.0, 2.0, 0.0);
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
