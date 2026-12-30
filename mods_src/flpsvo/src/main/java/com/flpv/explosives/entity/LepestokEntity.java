package com.flpv.explosives.entity;

import com.flpv.compat.MtsProjectileCompat;
import com.flpv.explosives.Explosives;
import com.flpv.explosives.event.MineEventHandler;
import com.flpv.explosives.network.ExplosivesChannel;
import com.flpv.explosives.network.MineExplosionS2CPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public class LepestokEntity extends BaseMineEntity {
   private static final float MTS_GROUND_DEVICE_DAMAGE = 10.0F;

   public LepestokEntity(EntityType<?> var1, Level var2) {
      super(var1, var2);
   }

   public LepestokEntity(Level var1, double var2, double var4, double var6, LivingEntity var8) {
      this((EntityType<?>)Explosives.LEPESTOK_ENTITY.get(), var1);
      this.setPos(var2, var4, var6);
      if (var8 != null) {
         this.setOwnerUUID(var8.getUUID());
      }
   }

   @Override
   public double plateRadius() {
      return 0.06;
   }

   @Override
   public double plateHeight() {
      return 0.06;
   }

   @Override
   protected boolean mtsVehicleOver() {
      return MtsProjectileCompat.hasMtsGroundDeviceInBox(this, this.getBoundingBox().inflate(0.2, 0.5, 0.2));
   }

   @Override
   public void detonate() {
      if (this.beginDetonation() && this.level() instanceof ServerLevel) {
         AABB var1 = this.getBoundingBox().inflate(0.2);

         for (Entity var3 : this.level()
            .getEntities(EntityTypeTest.forClass(Entity.class), var1, var1x -> var1x != this && var1x.getBoundingBox().getSize() > 0.4)
            .stream()
            .toList()) {
            if (var3 != null && var3 instanceof LivingEntity var4) {
               int var5 = 3;
               int var6 = 600;
               ItemStack var7 = var4.getItemBySlot(EquipmentSlot.FEET);
               ItemStack var8 = var4.getItemBySlot(EquipmentSlot.LEGS);
               if (!var7.isEmpty()) {
                  var5--;
                  var6 -= 100;
                  if (var7.getItem() instanceof ArmorItem var10) {
                     var6 -= var10.getDefense() * 10;
                  }
               }

               if (!var8.isEmpty()) {
                  var5--;
                  var6 -= 100;
                  if (var8.getItem() instanceof ArmorItem var14) {
                     var6 -= var14.getDefense() * 10;
                  }
               }

               var4.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.max(var6, 20), var5, false, false), this.getOwner());
               var4.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Math.max(var6, 20), var5, false, false), this.getOwner());
               break;
            }
         }

         Vec3 var11 = this.getMineBlastOrigin();
         MtsProjectileCompat.attackMultipartGroundDeviceMineBlast(this, this.getOwner(), var11, this.getGroundDeviceRays(var11), 10.0F);
         MineEventHandler.markMineExplosion(this.level(), this.getX(), this.getY(), this.getZ());
         DamageSource var12 = this.level().damageSources().explosion(this, this.getOwner());
         this.level().explode(this, var12, null, this.getX(), this.getY(), this.getZ(), 2.0F, false, ExplosionInteraction.NONE, false);
         ExplosivesChannel.CHANNEL
            .send(
               PacketDistributor.NEAR.with(TargetPoint.p(this.getX(), this.getY(), this.getZ(), 320.0, this.level().dimension())),
               new MineExplosionS2CPacket(this.getX(), this.getY(), this.getZ(), (byte)1)
            );
         this.discard();
      }
   }

   private Vec3 getMineBlastOrigin() {
      return this.position().add(0.0, 0.04, 0.0);
   }

   private Vec3[] getGroundDeviceRays(Vec3 var1) {
      return new Vec3[]{
         var1.add(0.0, 0.8, 0.0),
         var1.add(0.25, 0.55, 0.0),
         var1.add(-0.25, 0.55, 0.0),
         var1.add(0.0, 0.55, 0.25),
         var1.add(0.0, 0.55, -0.25)
      };
   }

   @Override
   public ItemStack getDefusedItem() {
      return new ItemStack((ItemLike)Explosives.LEPESTOK.get());
   }
}
