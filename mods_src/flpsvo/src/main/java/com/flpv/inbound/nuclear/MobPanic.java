package com.flpv.inbound.nuclear;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags.EntityTypes;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import org.jetbrains.annotations.Nullable;

public final class MobPanic {
   static final int PRIORITY = -1;
   public static final int FLASH = 200;
   public static final int FLASH_SPREAD = 200;
   public static final int WAVE = 400;
   public static final int WAVE_SPREAD = 400;
   static final double SPEED = 0.38;
   private static final int REACH = 16;
   private static final int Y_REACH = 7;
   private static final int TRIES = 8;
   private static final double CONE = Math.PI / 4;
   static final int MIN_REPATH = 20;
   static final int REPATH = 40;
   private static final double STUCK = 2.0;

   private MobPanic() {
   }

   public static void onJoin(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && var0.getEntity() instanceof PathfinderMob var2 && !var2.getType().is(EntityTypes.BOSSES)) {
         if (flee(var2) == null) {
            var2.goalSelector.addGoal(-1, new MobPanic.Flee(var2));
         }
      }
   }

   static void flash(Detonation var0, LivingEntity var1, long var2) {
      if (var1 instanceof Mob var4) {
         scare(var4, var0.burst(), var2, 200 + spread(var4, 200));
      }
   }

   public static void wave(Detonation var0, LivingEntity var1, long var2) {
      if (var1 instanceof Mob var4) {
         scare(var4, var0.burst(), var2, 400 + spread(var4, 400));
      }
   }

   static void scare(Mob var0, Vec3 var1, long var2, int var4) {
      MobPanic.Flee var5 = flee(var0);
      if (var5 != null && var0.isAlive()) {
         if (var5.until <= var2) {
            var5.startAt = var2 + Math.floorMod(var0.getId() * 7, 20);
         }

         var5.from = var1;
         var5.until = Math.max(var5.until, var2 + var4);
      }
   }

   public static boolean panicking(Mob var0) {
      MobPanic.Flee var1 = flee(var0);
      return var1 != null && var1.from != null && var1.until > var0.level().getGameTime();
   }

   public static boolean fleeing(Mob var0) {
      for (WrappedGoal var2 : var0.goalSelector.getAvailableGoals()) {
         if (var2.isRunning() && var2.getGoal() instanceof MobPanic.Flee) {
            return true;
         }
      }

      return false;
   }

   public static int searches(Mob var0) {
      MobPanic.Flee var1 = flee(var0);
      return var1 == null ? 0 : var1.searches;
   }

   private static int spread(Mob var0, int var1) {
      return Math.floorMod(var0.getId() * 31 + 17, var1);
   }

   @Nullable
   private static MobPanic.Flee flee(Mob var0) {
      for (WrappedGoal var2 : var0.goalSelector.getAvailableGoals()) {
         Goal var3 = var2.getGoal();
         if (var3 instanceof MobPanic.Flee) {
            return (MobPanic.Flee)var3;
         }
      }

      return null;
   }

   @Nullable
   static BlockPos place(PathfinderMob var0, Vec3 var1) {
      BlockPos var2 = awayPlace(var0, var1);
      if (var2 != null) {
         return var2;
      } else {
         Vec3 var3 = LandRandomPos.getPosAway(var0, 16, 7, var1);
         return var3 == null ? null : BlockPos.containing(var3);
      }
   }

   @Nullable
   public static BlockPos awayPlace(PathfinderMob var0, Vec3 var1) {
      RandomSource var2 = var0.getRandom();
      double var3 = Math.atan2(var0.getZ() - var1.z, var0.getX() - var1.x);
      boolean var5 = GoalUtils.mobRestricted(var0, 16);
      BlockPos var6 = null;
      double var7 = -1.0;

      for (int var9 = 0; var9 < 8; var9++) {
         double var10 = var3 + (2.0 * var2.nextDouble() - 1.0) * (Math.PI / 4);
         double var12 = 16.0 * (0.5 + 0.5 * var2.nextDouble());
         BlockPos var14 = stand(
            var0, Mth.floor(var0.getX() + var12 * Math.cos(var10)), var0.getBlockY(), Mth.floor(var0.getZ() + var12 * Math.sin(var10)), var5
         );
         if (var14 != null) {
            double var15 = Math.hypot(var14.getX() + 0.5 - var1.x, var14.getZ() + 0.5 - var1.z);
            if (var15 > var7) {
               var6 = var14;
               var7 = var15;
            }
         }
      }

      return var6;
   }

   @Nullable
   private static BlockPos stand(PathfinderMob var0, int var1, int var2, int var3, boolean var4) {
      boolean var5 = var0.getNavigation() instanceof FlyingPathNavigation;
      MutableBlockPos var6 = new MutableBlockPos();

      for (int var7 = 0; var7 <= 14; var7++) {
         var6.set(var1, var2 + (var7 % 2 == 0 ? -var7 / 2 : (var7 + 1) / 2), var3);
         if (!GoalUtils.isOutsideLimits(var6, var0)
            && !GoalUtils.isRestricted(var4, var0, var6)
            && !GoalUtils.isNotStable(var0.getNavigation(), (BlockPos)(var5 ? var6.below() : var6))
            && (!var5 || !GoalUtils.isSolid(var0, var6))
            && !GoalUtils.hasMalus(var0, var6)) {
            return var6.immutable();
         }
      }

      return null;
   }

   static boolean mine(Mob var0) {
      if (!var0.isLeashed() && !var0.hasCustomName()) {
         return var0 instanceof TamableAnimal var1 && (var1.isTame() || var1.isOrderedToSit())
            ? true
            : var0 instanceof OwnableEntity var2 && var2.getOwnerUUID() != null;
      } else {
         return true;
      }
   }

   static final class Flee extends Goal {
      private final PathfinderMob mob;
      @Nullable
      Vec3 from;
      long until;
      long startAt;
      private int repath;
      @Nullable
      private WalkTarget walking;
      private int sincePath;
      private int stuck;
      private int searches;

      Flee(PathfinderMob var1) {
         this.mob = var1;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      private long now() {
         return this.mob.level().getGameTime();
      }

      public boolean canUse() {
         long var1 = this.now();
         return this.from != null && var1 >= this.startAt && var1 < this.until && this.mob.isAlive() && !this.mob.isPassenger() && !MobPanic.mine(this.mob);
      }

      public boolean canContinueToUse() {
         return this.canUse();
      }

      public void start() {
         this.repath = 0;
         this.sincePath = 20;
         this.stuck = 0;
      }

      public void tick() {
         this.repath -= 2;
         this.sincePath += 2;
         if (this.sincePath >= 20 && (this.repath <= 0 || this.stuck == 0 && !this.brain() && this.mob.getNavigation().isDone())) {
            this.path();
         }
      }

      public void stop() {
         if (this.brain()) {
            Brain var1 = this.mob.getBrain();
            if (this.walking != null && var1.getMemory(MemoryModuleType.WALK_TARGET).orElse(null) == this.walking) {
               var1.eraseMemory(MemoryModuleType.WALK_TARGET);
            }
         } else {
            this.mob.getNavigation().stop();
         }

         this.walking = null;
         this.from = null;
      }

      private boolean brain() {
         return this.mob.getBrain().checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED);
      }

      private void path() {
         Vec3 var1 = this.from;
         if (var1 != null && (!(this.mob.getNavigation() instanceof GroundPathNavigation) || this.mob.onGround() || this.mob.isInWaterOrBubble())) {
            this.sincePath = 0;
            this.searches++;
            BlockPos var2 = MobPanic.place(this.mob, var1);
            boolean var3 = false;
            if (var2 != null) {
               double var4 = this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
               float var6 = (float)Math.max(0.6, Math.min(2.0, var4 > 0.0 ? 0.38 / var4 : 1.0));
               if (this.brain()) {
                  this.walking = new WalkTarget(var2, var6, 1);
                  this.mob.getBrain().setMemory(MemoryModuleType.WALK_TARGET, this.walking);
                  var3 = true;
               } else {
                  Path var7 = this.mob.getNavigation().createPath(var2, 1);
                  var3 = var7 != null
                     && var7.getEndNode() != null
                     && var7.getEndNode().distanceTo(this.mob.blockPosition()) >= 2.0
                     && this.mob.getNavigation().moveTo(var7, var6);
               }
            }

            this.stuck = var3 ? 0 : Math.min(this.stuck + 1, 2);
            this.repath = (40 << this.stuck) + Math.floorMod(this.mob.getId(), 20);
         }
      }
   }
}
