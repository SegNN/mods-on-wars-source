package com.flpv.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class PvdBodyEntity extends Entity {
   public Object body;
   public AABB seen = new AABB(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);

   public PvdBodyEntity(EntityType<?> var1, Level var2) {
      super(var1, var2);
      this.noPhysics = true;
      this.noCulling = true;
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
   }

   public void tick() {
   }

   public AABB getBoundingBoxForCulling() {
      return this.seen;
   }

   public boolean shouldRenderAtSqrDistance(double var1) {
      return var1 < 102400.0;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   protected void readAdditionalSaveData(CompoundTag var1) {
   }

   protected void addAdditionalSaveData(CompoundTag var1) {
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return new ClientboundAddEntityPacket(this);
   }
}
