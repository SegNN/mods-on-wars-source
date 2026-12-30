package com.flpv.explosives.entity;

import com.flpv.compat.MtsProjectileCompat;
import com.flpv.explosives.Explosives;
import com.flpv.explosives.event.MineEventHandler;
import com.flpv.explosives.network.ExplosivesChannel;
import com.flpv.explosives.network.MineExplosionS2CPacket;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public class Tm62MEntity extends BaseMineEntity {
   private static final float POWER = 6.0F;
   private static final float MTS_MINE_DAMAGE = 130.0F;
   private static final double MTS_TRIGGER_RADIUS = 0.5;
   private static final double MTS_TRIGGER_HEIGHT = 0.5;

   public Tm62MEntity(EntityType<?> var1, Level var2) {
      super(var1, var2);
   }

   public Tm62MEntity(Level var1, double var2, double var4, double var6, LivingEntity var8) {
      this((EntityType<?>)Explosives.TM_62M_ENTITY.get(), var1);
      this.setPos(var2, var4, var6);
      if (var8 != null) {
         this.setOwnerUUID(var8.getUUID());
      }
   }

   @Override
   public double plateRadius() {
      return 0.16;
   }

   @Override
   public double plateHeight() {
      return 0.13;
   }

   @Override
   protected boolean mtsVehicleOver() {
      return MtsProjectileCompat.hasMtsVehicleInBox(this, this.getBoundingBox().inflate(0.5, 0.5, 0.5));
   }

   @Override
   protected boolean shouldTrigger(Entity var1) {
      if (var1 instanceof Player) {
         return false;
      } else if (var1 instanceof Boat || var1 instanceof AbstractMinecart) {
         return true;
      } else if (var1 instanceof AbstractHorse) {
         return true;
      } else {
         return !var1.getPassengers().isEmpty() ? true : var1.getBbWidth() > 1.0F || var1.getBbHeight() > 2.0F;
      }
   }

   @Override
   public void detonate() {
      if (this.beginDetonation()) {
         this.attackMtsVehicle();
         MineEventHandler.markMineExplosion(this.level(), this.getX(), this.getY(), this.getZ());
         DamageSource var1 = this.level().damageSources().explosion(this, this.getOwner());
         this.level().explode(this, var1, null, this.getX(), this.getY() + 0.1, this.getZ(), 6.0F, false, ExplosionInteraction.BLOCK, false);
         ExplosivesChannel.CHANNEL
            .send(
               PacketDistributor.NEAR.with(TargetPoint.p(this.getX(), this.getY(), this.getZ(), 320.0, this.level().dimension())),
               new MineExplosionS2CPacket(this.getX(), this.getY(), this.getZ(), (byte)0)
            );
         this.discard();
      }
   }

   private void attackMtsVehicle() {
      Vec3 var1 = this.position().add(0.0, 0.08, 0.0);
      Vec3[] var2 = new Vec3[]{
         var1.add(0.0, 2.4, 0.0),
         var1.add(1.15, 1.05, 0.0),
         var1.add(-1.15, 1.05, 0.0),
         var1.add(0.0, 1.05, 1.15),
         var1.add(0.0, 1.05, -1.15),
         var1.add(1.65, 0.7, 0.65),
         var1.add(1.65, 0.7, -0.65),
         var1.add(-1.65, 0.7, 0.65),
         var1.add(-1.65, 0.7, -0.65)
      };
      MtsProjectileCompat.attackMultipartMineBlast(this, this.getOwner(), var1, var2, 130.0F);
   }

   @Override
   public ItemStack getDefusedItem() {
      return new ItemStack((ItemLike)Explosives.TM_62M.get());
   }
}
