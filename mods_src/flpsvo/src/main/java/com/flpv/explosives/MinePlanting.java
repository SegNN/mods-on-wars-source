package com.flpv.explosives;

import com.flpv.explosives.entity.BaseMineEntity;
import com.flpv.explosives.item.BaseMineItem;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class MinePlanting {
   public static final float DOWN = 0.42F;
   public static final float TURN = 0.62F;
   public static final float CLICK = 0.9F;
   private static final double NEAR = 0.85;
   private static final double FAR = 1.2;
   private static final double LOWER = 1.3;
   private static final double HIGHER = 0.8;
   private static final double WALK = 0.6;
   private static final Map<UUID, MinePlanting.Work> WORKS = new HashMap<>();

   private MinePlanting() {
   }

   public static Vec3 spot(Level var0, Player var1, float var2, float var3) {
      Vec3 var4 = var1.getEyePosition();
      Vec3 var5 = var1.getLookAngle();
      Vec3 var6 = Vec3.directionFromRotation(0.0F, var1.getYRot());
      double var7 = var5.y < -0.05 ? (var4.y - var1.getY()) * Math.hypot(var5.x, var5.z) / -var5.y : 1.2;

      for (double var9 = Mth.clamp(var7, 0.85, 1.2); var9 > 0.55; var9 -= 0.15) {
         Vec3 var11 = new Vec3(var1.getX() + var6.x * var9, var1.getY() + 0.8, var1.getZ() + var6.z * var9);
         if (var0.clip(new ClipContext(var4, var11, Block.COLLIDER, Fluid.NONE, var1)).getType() == Type.MISS) {
            BlockHitResult var12 = var0.clip(new ClipContext(var11, var11.add(0.0, -2.1, 0.0), Block.COLLIDER, Fluid.NONE, var1));
            if (var12.getType() == Type.BLOCK && var12.getDirection() == Direction.UP && !var12.isInside()) {
               Vec3 var13 = var12.getLocation();
               AABB var14 = new AABB(
                  var13.x - var2 / 2.0F,
                  var13.y + 0.002,
                  var13.z - var2 / 2.0F,
                  var13.x + var2 / 2.0F,
                  var13.y + var3,
                  var13.z + var2 / 2.0F
               );
               if (!var0.getBlockCollisions(var1, var14).iterator().hasNext()
                  && var0.getFluidState(BlockPos.containing(var13.x, var13.y + 0.05, var13.z)).isEmpty()
                  && var0.getEntitiesOfClass(BaseMineEntity.class, var14.inflate(0.05), var0x -> var0x.isPickable()).isEmpty()) {
                  return new Vec3(var13.x, var13.y + 0.001, var13.z);
               }
            }
         }
      }

      return null;
   }

   public static boolean begin(ServerPlayer var0, BaseMineItem var1) {
      stop(var0);
      Vec3 var2 = var0.onGround() && !var0.isPassenger() ? spot(var0.level(), var0, var1.width(), var1.height()) : null;
      if (var2 == null) {
         var0.displayClientMessage(Component.translatable("message.explosives.mine_no_place"), true);
         return false;
      } else {
         WORKS.put(var0.getUUID(), new MinePlanting.Work(var0, var1, var2));
         kneel(var0, true);
         return true;
      }
   }

   public static void kneel(Player var0, boolean var1) {
      if (var1) {
         if (var0.getForcedPose() == null) {
            var0.setForcedPose(Pose.CROUCHING);
         }
      } else if (var0.getForcedPose() == Pose.CROUCHING) {
         var0.setForcedPose(null);
      }
   }

   public static void tick(ServerPlayer var0, int var1) {
      MinePlanting.Work var2 = WORKS.get(var0.getUUID());
      if (var2 == null) {
         var0.stopUsingItem();
      } else if (!(var0.position().distanceToSqr(var2.from) > 0.36) && (var0.hurtTime <= 0 || var0.hurtTime < var0.hurtDuration - 1) && !var0.isPassenger()) {
         ServerLevel var3 = var0.serverLevel();
         int var4 = var2.item.plantTicks();
         int var5 = var2.done;
         var2.done = var1;
         if (passed(var5, var1, var4, 0.42F)) {
            var2.mine = var2.item.createMine(var3, var2.spot, var0);
            var2.mine.setYRot(var0.getYRot());
            var2.mine.plantedBy(var0);
            var3.addFreshEntity(var2.mine);
            ground(var3, var2.spot, 10);
            sound(var3, var2.spot, groundOf(var3, var2.spot).getSoundType().getPlaceSound(), 0.8F, 0.8F);
         }

         if (passed(var5, var1, var4, 0.48F) || passed(var5, var1, var4, 0.54F)) {
            ground(var3, var2.spot, 5);
            sound(var3, var2.spot, groundOf(var3, var2.spot).getSoundType().getStepSound(), 0.45F, 0.75F + 0.1F * var3.random.nextFloat());
         }

         if (passed(var5, var1, var4, 0.66F) || passed(var5, var1, var4, 0.74F) || passed(var5, var1, var4, 0.82F)) {
            sound(var3, var2.spot, SoundEvents.CHAIN_STEP, 0.35F, 0.55F);
         }

         if (var2.mine != null && var1 >= var4 * 0.62F && var1 < var4 * 0.86F) {
            var2.mine.setYRot(var2.mine.getYRot() + 90.0F / (var4 * 0.24000001F));
         }

         if (passed(var5, var1, var4, 0.9F)) {
            sound(var3, var2.spot, SoundEvents.LEVER_CLICK, 0.6F, 1.35F);
            sound(var3, var2.spot, SoundEvents.TRIPWIRE_CLICK_ON, 0.5F, 0.8F);
         }
      } else {
         var0.stopUsingItem();
         stop(var0);
         var0.displayClientMessage(Component.translatable("message.explosives.mine_broken_off"), true);
      }
   }

   private static boolean passed(int var0, int var1, int var2, float var3) {
      int var4 = Math.round(var2 * var3);
      return var0 < var4 && var1 >= var4;
   }

   public static boolean finish(ServerPlayer var0) {
      MinePlanting.Work var1 = WORKS.remove(var0.getUUID());
      kneel(var0, false);
      if (var1 != null && var1.mine != null && !var1.mine.isRemoved()) {
         var1.mine.planted();
         return true;
      } else {
         return false;
      }
   }

   public static void stop(ServerPlayer var0) {
      MinePlanting.Work var1 = WORKS.remove(var0.getUUID());
      if (var1 != null) {
         kneel(var0, false);
         if (var1.mine != null) {
            var1.mine.discard();
         }
      }
   }

   public static boolean holds(Player var0, BaseMineEntity var1) {
      MinePlanting.Work var2 = WORKS.get(var0.getUUID());
      return var2 != null && var2.mine == var1;
   }

   static void sweep() {
      if (!WORKS.isEmpty()) {
         Iterator var0 = WORKS.values().iterator();

         while (var0.hasNext()) {
            MinePlanting.Work var1 = (MinePlanting.Work)var0.next();
            if (var1.player.isRemoved() || !var1.player.isAlive() || !var1.player.isUsingItem() || var1.player.getUseItem().getItem() != var1.item) {
               var0.remove();
               kneel(var1.player, false);
               if (var1.mine != null) {
                  var1.mine.discard();
               }
            }
         }
      }
   }

   private static void ground(ServerLevel var0, Vec3 var1, int var2) {
      var0.sendParticles(
         new BlockParticleOption(ParticleTypes.BLOCK, groundOf(var0, var1)),
         var1.x,
         var1.y + 0.05,
         var1.z,
         var2,
         0.16,
         0.02,
         0.16,
         0.03
      );
   }

   private static BlockState groundOf(ServerLevel var0, Vec3 var1) {
      return var0.getBlockState(BlockPos.containing(var1.x, var1.y - 0.02, var1.z));
   }

   private static void sound(ServerLevel var0, Vec3 var1, SoundEvent var2, float var3, float var4) {
      var0.playSound(null, var1.x, var1.y, var1.z, var2, SoundSource.PLAYERS, var3, var4);
   }

   private static final class Work {
      final ServerPlayer player;
      final BaseMineItem item;
      final Vec3 spot;
      final Vec3 from;
      BaseMineEntity mine;
      int done;

      Work(ServerPlayer var1, BaseMineItem var2, Vec3 var3) {
         this.player = var1;
         this.item = var2;
         this.spot = var3;
         this.from = var1.position();
      }
   }
}
