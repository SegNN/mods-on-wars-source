package ivf.forge.launcher;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DistantTarget extends Entity {
   private final boolean aircraft;
   private boolean there;

   public DistantTarget(Level level, int realId, boolean aircraft) {
      super((EntityType)LauncherRegistry.ROCKET.get(), level);
      this.aircraft = aircraft;
      this.setId(realId);
   }

   public boolean aircraft() {
      return this.aircraft;
   }

   public void show(AABB box, Vec3 perTick, boolean first) {
      Vec3 c = box.getCenter();
      Vec3 before = first ? new Vec3(c.x, box.minY, c.z) : this.position();
      this.setPosRaw(c.x, box.minY, c.z);
      this.setBoundingBox(box);
      this.xo = this.xOld = before.x;
      this.yo = this.yOld = before.y;
      this.zo = this.zOld = before.z;
      this.setDeltaMovement(perTick);
      this.there = true;
   }

   public void hide() {
      this.there = false;
   }

   public boolean isAlive() {
      return this.there && !this.isRemoved();
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      throw new UnsupportedOperationException("A picture is not in a world");
   }
}
