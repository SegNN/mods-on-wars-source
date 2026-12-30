package com.flpv.explosives.entity;

import com.flpv.compat.MtsProjectileCompat;
import com.flpv.explosives.Explosives;
import com.flpv.explosives.event.MineEventHandler;
import com.flpv.explosives.network.ExplosivesChannel;
import com.flpv.explosives.network.MineExplosionS2CPacket;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public class Pmn1Entity extends BaseMineEntity {
   private static final float POWER = 2.5F;
   private static final float MTS_GROUND_DEVICE_DAMAGE = 40.0F;

   public Pmn1Entity(EntityType<?> var1, Level var2) {
      super(var1, var2);
   }

   public Pmn1Entity(Level var1, double var2, double var4, double var6, LivingEntity var8) {
      this((EntityType<?>)Explosives.PMN_1_ENTITY.get(), var1);
      this.setPos(var2, var4, var6);
      if (var8 != null) {
         this.setOwnerUUID(var8.getUUID());
      }
   }

   @Override
   public double plateRadius() {
      return 0.07;
   }

   @Override
   public double plateHeight() {
      return 0.12;
   }

   @Override
   protected boolean mtsVehicleOver() {
      return MtsProjectileCompat.hasMtsGroundDeviceInBox(this, this.getBoundingBox().inflate(0.2, 0.5, 0.2));
   }

   @Override
   public void detonate() {
      if (this.beginDetonation()) {
         Vec3 var1 = this.getMineBlastOrigin();
         MtsProjectileCompat.attackMultipartGroundDeviceMineBlast(this, this.getOwner(), var1, this.getGroundDeviceRays(var1), 40.0F);
         MineEventHandler.markMineExplosion(this.level(), this.getX(), this.getY(), this.getZ());
         DamageSource var2 = this.level().damageSources().explosion(this, this.getOwner());
         this.level().explode(this, var2, null, this.getX(), this.getY() + 0.05, this.getZ(), 2.5F, false, ExplosionInteraction.NONE, false);
         ExplosivesChannel.CHANNEL
            .send(
               PacketDistributor.NEAR.with(TargetPoint.p(this.getX(), this.getY(), this.getZ(), 320.0, this.level().dimension())),
               new MineExplosionS2CPacket(this.getX(), this.getY(), this.getZ(), (byte)2)
            );
         this.discard();
      }
   }

   private Vec3 getMineBlastOrigin() {
      return this.position().add(0.0, 0.06, 0.0);
   }

   private Vec3[] getGroundDeviceRays(Vec3 var1) {
      return new Vec3[]{
         var1.add(0.0, 1.0, 0.0),
         var1.add(0.35, 0.75, 0.0),
         var1.add(-0.35, 0.75, 0.0),
         var1.add(0.0, 0.75, 0.35),
         var1.add(0.0, 0.75, -0.35)
      };
   }

   @Override
   public ItemStack getDefusedItem() {
      return new ItemStack((ItemLike)Explosives.PMN_1.get());
   }
}
