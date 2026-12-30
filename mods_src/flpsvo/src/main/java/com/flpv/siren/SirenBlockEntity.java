package com.flpv.siren;

import com.flpv.block.entity.FLPVBlockEntities;
import com.flpv.client.siren.SirenSoundHandler;
import com.flpv.data.FLPVTeam;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class SirenBlockEntity extends BlockEntity {
   public static final float VISUAL_MAX_SPEED = 15.0F;
   private static final long FRESH = 100L;
   private long activatedAt = -1L;
   private long deactivatedAt = -1L;
   private long switchedAt = -1L;
   private int group = -1;
   private boolean needsGroupSync;
   private FLPVTeam side = FLPVTeam.NONE;
   private String pmc = "";
   private boolean autoOn;
   private long threatAt = -1L;
   private final SirenMotor motor = new SirenMotor();
   private long cycleStart = -1L;
   private float rotorAngle;
   private float prevRotorAngle;
   private boolean wasActive;
   private boolean initialized;
   private AABB renderBox;

   public SirenBlockEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)FLPVBlockEntities.SIREN.get(), var1, var2);
   }

   public void onSwitched(boolean var1, long var2) {
      if (var1) {
         this.activatedAt = var2;
      } else {
         this.deactivatedAt = var2;
         if (this.activatedAt > var2) {
            this.activatedAt = var2;
         }
      }

      this.switchedAt = var2;
      this.autoOn = false;
      this.setChanged();
   }

   public void switchByGroup(boolean var1, long var2, int var4) {
      this.autoOn = false;
      this.switchTo(var1, var2, var4);
   }

   private void switchTo(boolean var1, long var2, int var4) {
      if (this.level != null && !this.level.isClientSide) {
         BlockState var5 = this.getBlockState();
         this.switchedAt = Math.max(this.switchedAt, var2);
         if ((Boolean)var5.getValue(SirenBlock.ACTIVE) == var1) {
            this.setChanged();
         } else {
            if (var1) {
               this.activatedAt = var2 + var4;
            } else {
               this.deactivatedAt = var2;
               if (this.activatedAt > var2) {
                  this.activatedAt = var2;
               }
            }

            this.setChanged();
            this.level.setBlock(this.worldPosition, (BlockState)var5.setValue(SirenBlock.ACTIVE, var1), 2);
         }
      }
   }

   public void alarmPass(boolean var1, long var2, int var4) {
      boolean var5 = this.threatAt >= 0L && var2 - this.threatAt <= var4;
      if (var1) {
         this.threatAt = var2;
         if (!var5 && !(Boolean)this.getBlockState().getValue(SirenBlock.ACTIVE)) {
            int var6 = this.group >= 0 && this.level != null ? SirenGroups.lateDelay(this.level.random) : 0;
            this.switchTo(true, var2, var6);
            this.autoOn = true;
            this.setChanged();
         }
      } else if (!var5 && this.autoOn) {
         this.autoOn = false;
         this.switchTo(false, var2, 0);
         this.setChanged();
      }
   }

   public static void serverTick(Level var0, BlockPos var1, BlockState var2, SirenBlockEntity var3) {
      if (var3.needsGroupSync) {
         var3.needsGroupSync = false;
         var3.syncWithGroup();
      }
   }

   public void syncWithGroup() {
      if (this.level instanceof ServerLevel var1 && this.group >= 0) {
         SirenGroups var5 = SirenGroups.get(var1);
         long var3 = var5.switchedAt(this.group);
         if (var3 >= 0L && var3 > this.switchedAt) {
            this.switchByGroup(var5.isActive(this.group), var3, SirenGroups.lateDelay(var1.random));
         }
      }
   }

   public int getGroup() {
      return this.group;
   }

   public void setGroup(int var1) {
      this.group = var1;
      this.setChanged();
      if (this.level != null && !this.level.isClientSide) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
      }
   }

   public FLPVTeam getSide() {
      return this.side;
   }

   public void setSide(FLPVTeam var1) {
      this.side = var1 == null ? FLPVTeam.NONE : var1;
      this.setChanged();
   }

   public String getPmc() {
      return this.pmc;
   }

   public void setPmc(String var1) {
      this.pmc = var1 == null ? "" : var1;
      this.setChanged();
   }

   public boolean isAutoOn() {
      return this.autoOn;
   }

   public void setRemoved() {
      SirenGroups.untrack(this);
      super.setRemoved();
   }

   public void onChunkUnloaded() {
      SirenGroups.untrack(this);
      super.onChunkUnloaded();
   }

   public void onLoad() {
      super.onLoad();
      if (this.level != null && !this.level.isClientSide) {
         SirenGroups.track(this);
         this.needsGroupSync = true;
      }

      if (this.level != null && !this.level.isClientSide && (Boolean)this.getBlockState().getValue(SirenBlock.ACTIVE) && this.activatedAt < 0L) {
         this.activatedAt = this.level.getGameTime();
         this.setChanged();
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
      }
   }

   protected void saveAdditional(CompoundTag var1) {
      super.saveAdditional(var1);
      var1.putLong("ActivatedAt", this.activatedAt);
      var1.putLong("DeactivatedAt", this.deactivatedAt);
      var1.putLong("SwitchedAt", this.switchedAt);
      var1.putInt("Group", this.group);
      var1.putString("Side", this.side.name());
      if (!this.pmc.isEmpty()) {
         var1.putString("Pmc", this.pmc);
      }

      var1.putBoolean("AutoOn", this.autoOn);
      var1.putLong("ThreatAt", this.threatAt);
   }

   public void load(CompoundTag var1) {
      super.load(var1);
      this.activatedAt = var1.contains("ActivatedAt") ? var1.getLong("ActivatedAt") : -1L;
      this.deactivatedAt = var1.contains("DeactivatedAt") ? var1.getLong("DeactivatedAt") : -1L;
      this.switchedAt = var1.contains("SwitchedAt") ? var1.getLong("SwitchedAt") : Math.max(this.activatedAt, this.deactivatedAt);
      this.group = var1.contains("Group") ? var1.getInt("Group") : -1;
      this.side = FLPVTeam.NONE;
      if (var1.contains("Side")) {
         try {
            this.side = FLPVTeam.valueOf(var1.getString("Side"));
         } catch (IllegalArgumentException var3) {
         }
      }

      this.pmc = var1.contains("Pmc") ? var1.getString("Pmc") : "";
      this.autoOn = var1.getBoolean("AutoOn");
      this.threatAt = var1.contains("ThreatAt") ? var1.getLong("ThreatAt") : -1L;
      if (this.level != null
         && this.level.isClientSide
         && this.initialized
         && this.wasActive
         && this.activatedAt >= 0L
         && this.level.getGameTime() - this.activatedAt < 100L) {
         this.cycleStart = this.activatedAt;
      }
   }

   public CompoundTag getUpdateTag() {
      return this.saveWithoutMetadata();
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public static void clientTick(Level var0, BlockPos var1, BlockState var2, SirenBlockEntity var3) {
      var3.tickRotor(var0.getGameTime(), (Boolean)var2.getValue(SirenBlock.ACTIVE));
      if (var3.motor.speed() > 0.0F) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SirenSoundHandler.ensurePlaying(var3));
      }
   }

   private void tickRotor(long var1, boolean var3) {
      int var4 = 240;
      int var5 = 180;
      int var6 = 90;
      if (this.group >= 0) {
         var4 = Math.round(var4 * this.personality(0, 0.1F));
         var5 = Math.round(var5 * this.personality(1, 0.15F));
         var6 = Math.round(var6 * this.personality(2, 0.2F));
      }

      if (!this.initialized) {
         this.initialized = true;
         this.wasActive = var3;
         if (var3) {
            this.cycleStart = this.activatedAt >= 0L ? this.activatedAt : var1;
         }

         this.motor
            .setSpeed(
               SirenMotor.reconstruct(this.activatedAt >= 0L ? this.activatedAt : (var3 ? var1 : -1L), var3 ? -1L : this.deactivatedAt, var1, var4, var5, var6)
            );
      }

      if (var3 && !this.wasActive) {
         boolean var7 = this.activatedAt >= 0L && this.activatedAt >= this.deactivatedAt && var1 - this.activatedAt < 100L;
         this.cycleStart = var7 ? this.activatedAt : var1;
      }

      this.wasActive = var3;
      boolean var8 = var3 && SirenMotor.isPowered(var1 - this.cycleStart, var4, var5, var6);
      this.motor.tick(var8);
      this.prevRotorAngle = this.rotorAngle;
      this.rotorAngle = this.rotorAngle + this.motor.speed() * 15.0F;
      if (this.rotorAngle >= 360.0F) {
         this.rotorAngle -= 360.0F;
         this.prevRotorAngle -= 360.0F;
      }
   }

   public float getRotorAngle(float var1) {
      return Mth.lerp(var1, this.prevRotorAngle, this.rotorAngle);
   }

   private float personality(int var1, float var2) {
      long var3 = this.worldPosition.asLong() * -7046029254386353131L + var1 * -4658895280553007687L;
      var3 ^= var3 >>> 31;
      var3 *= -7723592293110705685L;
      var3 ^= var3 >>> 29;
      float var5 = (float)(var3 >>> 40) / 1.6777216E7F;
      return 1.0F + var2 * (2.0F * var5 - 1.0F);
   }

   public float getPitchFactor() {
      return this.group >= 0 ? 0.975F + 0.025F * (this.personality(3, 1.0F) - 1.0F) : 1.0F;
   }

   public float getSpeedFraction() {
      return this.motor.speed();
   }

   public AABB getRenderBoundingBox() {
      if (this.renderBox == null) {
         this.renderBox = new AABB(this.worldPosition).inflate(0.05);
      }

      return this.renderBox;
   }
}
