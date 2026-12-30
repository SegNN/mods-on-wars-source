package com.flpv.convoy.bot;

import com.flpv.FLPV;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ConvoyBotGoals {
   public static final double MAX_RANGE = 48.0;
   public static final float BASE_SPREAD = 2.0F;
   public static final float SPREAD_PER_BLOCK = 0.14F;
   public static final float MAX_SPREAD = 5.0F;
   public static final int BURST_MIN = 3;
   public static final int BURST_MAX = 6;
   public static final int PAUSE_MIN = 12;
   public static final int PAUSE_MAX = 30;
   private static final int STUCK_TICKS = 100;
   private static final int REFUSED_REDRAW = 10;
   private static final long REFUSED_LOG_MS = 60000L;
   private static long refusedLoggedAt;

   private ConvoyBotGoals() {
   }

   public static final class ApproachGoal extends Goal {
      private final ConvoyBotEntity bot;
      private int repath;

      public ApproachGoal(ConvoyBotEntity var1) {
         this.bot = var1;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      private boolean wanted(LivingEntity var1) {
         double var2 = this.bot.distanceToSqr(var1);
         double var4 = this.bot.shootRange() + (this.bot.isHolding() ? this.bot.holdRadius() : 32.0);
         return var2 > var4 * var4 ? false : var2 > 676.0 || var2 > 36.0 && !this.bot.hasFireLine(var1);
      }

      private boolean free() {
         if (this.bot.isBoarding()) {
            return false;
         } else if (!this.bot.isHolding()) {
            return true;
         } else {
            double var1 = Math.max(2.0, this.bot.holdRadius() - 3.0);
            return this.bot.holdDistSq() < var1 * var1;
         }
      }

      public boolean canUse() {
         LivingEntity var1 = this.bot.getTarget();
         return var1 != null && var1.isAlive() && !this.bot.isPassenger() && this.free() && this.wanted(var1);
      }

      public boolean canContinueToUse() {
         LivingEntity var1 = this.bot.getTarget();
         if (var1 != null && var1.isAlive() && !this.bot.isPassenger() && this.free()) {
            double var2 = this.bot.distanceToSqr(var1);
            return var2 > 196.0 || var2 > 36.0 && !this.bot.hasFireLine(var1);
         } else {
            return false;
         }
      }

      public void start() {
         this.repath = 0;
      }

      public void stop() {
         this.bot.getNavigation().stop();
      }

      public void tick() {
         LivingEntity var1 = this.bot.getTarget();
         if (var1 != null) {
            if (--this.repath <= 0) {
               this.repath = 15;
               Vec3 var2 = (this.bot.getId() & 1) == 0 && !this.bot.hasFireLine(var1) ? BotMoves.flank(this.bot, var1) : null;
               if (var2 != null) {
                  this.repath = 50;
                  if (this.bot.getNavigation().moveTo(var2.x, var2.y, var2.z, 1.15)) {
                     return;
                  }
               }

               this.bot.getNavigation().moveTo(var1, 1.1);
            }
         }
      }
   }

   public static final class LeashGoal extends Goal {
      private final ConvoyBotEntity bot;
      private int repath;

      public LeashGoal(ConvoyBotEntity var1) {
         this.bot = var1;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         if (this.bot.isHolding() && !this.bot.isPassenger() && !this.bot.isBoarding()) {
            double var1 = this.bot.holdRadius();
            return this.bot.holdDistSq() > var1 * var1;
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         if (this.bot.isHolding() && !this.bot.isPassenger() && !this.bot.isBoarding()) {
            double var1 = this.bot.holdRadius() * 0.7;
            return this.bot.holdDistSq() > var1 * var1;
         } else {
            return false;
         }
      }

      public void start() {
         this.repath = 0;
      }

      public void stop() {
         this.bot.getNavigation().stop();
      }

      public void tick() {
         if (--this.repath <= 0) {
            this.repath = 20;
            this.bot.getNavigation().moveTo(this.bot.holdX(), this.bot.holdY(), this.bot.holdZ(), 1.2);
         }
      }
   }

   public static final class ShootGoal extends Goal {
      private final ConvoyBotEntity bot;
      private ConvoyBotGoals.ShootGoal.State state = ConvoyBotGoals.ShootGoal.State.IDLE;
      private int shot;
      private int burst;
      private int pause;
      private int busyTicks;
      private int delay;
      private int refused;

      public ShootGoal(ConvoyBotEntity var1) {
         this.bot = var1;
         this.setFlags(EnumSet.of(Flag.LOOK));
      }

      private boolean sees(LivingEntity var1) {
         return this.bot.hasFireLine(var1);
      }

      public boolean canUse() {
         LivingEntity var1 = this.bot.getTarget();
         if (var1 == null || !var1.isAlive() || this.bot.level().isClientSide) {
            return false;
         } else if (this.bot.isPassenger()) {
            return false;
         } else if (!this.bot.hasGun()) {
            return false;
         } else {
            double var2 = this.bot.shootRange();
            return this.bot.distanceToSqr(var1) > var2 * var2 ? false : this.sees(var1);
         }
      }

      public boolean canContinueToUse() {
         LivingEntity var1 = this.bot.getTarget();
         return var1 != null
            && var1.isAlive()
            && this.bot.hasGun()
            && !this.bot.isPassenger()
            && this.bot.distanceToSqr(var1) <= (this.bot.shootRange() + 6.0) * (this.bot.shootRange() + 6.0);
      }

      public void start() {
         this.reset();
         this.refused = 0;
         this.delay = this.bot.reactionTicks();
         this.kneel();
         IGunOperator var1 = IGunOperator.fromLivingEntity(this.bot);
         var1.aim(true);
         var1.draw(this.bot::getMainHandItem);
         this.bot.setAggressive(true);
      }

      public void stop() {
         this.reset();
         IGunOperator.fromLivingEntity(this.bot).aim(false);
         this.bot.setAggressive(false);
      }

      private void kneel() {
         LivingEntity var1 = this.bot.getTarget();
         this.bot.steady(var1 != null && this.bot.distanceToSqr(var1) > 324.0 && this.bot.getRandom().nextBoolean());
      }

      private void reset() {
         this.state = ConvoyBotGoals.ShootGoal.State.IDLE;
         this.shot = 0;
         this.burst = 0;
         this.pause = 0;
         this.busyTicks = 0;
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void tick() {
         LivingEntity var1 = this.bot.getTarget();
         if (var1 != null && var1.isAlive()) {
            this.bot.getLookControl().setLookAt(var1, 30.0F, 30.0F);
            if (this.delay > 0) {
               this.delay--;
            } else {
               ItemStack var2 = this.bot.getMainHandItem();
               if (!(var2.getItem() instanceof AbstractGunItem)) {
                  this.reset();
               } else {
                  IGunOperator var3 = IGunOperator.fromLivingEntity(this.bot);
                  boolean var4 = this.sees(var1);
                  if (var4) {
                     this.bot.yBodyRot = this.bot.yHeadRot;
                  }

                  boolean var5 = var3.getSynDrawCoolDown() > 0L || var3.getSynReloadState().getStateType().isReloading() || var3.getSynIsBolting();
                  if (var5) {
                     if (++this.busyTicks > 100) {
                        this.reset();
                        return;
                     }
                  } else {
                     this.busyTicks = 0;
                  }

                  double var6 = this.bot.distanceToSqr(var1);
                  boolean var8 = var6 <= this.bot.shootRange() * this.bot.shootRange();
                  if (this.state != ConvoyBotGoals.ShootGoal.State.FIRING && !var5 && this.bot.magazineLow()) {
                     var3.reload();
                  }

                  switch (this.state) {
                     case IDLE:
                        if (!var8 || !var4 || var5) {
                           return;
                        }

                        if (var3.getSynShootCoolDown() <= 0L) {
                           this.state = ConvoyBotGoals.ShootGoal.State.FIRING;
                        }
                        break;
                     case PAUSE:
                        if (this.pause > 0) {
                           this.pause--;
                        } else {
                           this.state = ConvoyBotGoals.ShootGoal.State.IDLE;
                           this.shot = 0;
                           this.burst = 0;
                        }

                        if (!var8 || !var4) {
                           this.reset();
                        }
                        break;
                     case FIRING:
                        this.fire(var3, var2, var1, var8 && var4, var5);
                  }
               }
            }
         } else {
            this.reset();
         }
      }

      private void fire(IGunOperator var1, ItemStack var2, LivingEntity var3, boolean var4, boolean var5) {
         if (!var4) {
            this.reset();
            this.pause = 12;
            this.state = ConvoyBotGoals.ShootGoal.State.PAUSE;
         } else if (var5) {
            this.reset();
         } else {
            if (this.burst == 0) {
               this.burst = this.bot.burstShots();
               this.shot = 0;
            }

            if (this.shot >= this.burst) {
               this.pause = this.bot.burstPause();
               this.state = ConvoyBotGoals.ShootGoal.State.PAUSE;
               this.burst = 0;
               this.shot = 0;
               this.kneel();
            } else {
               Vec3 var6 = this.bot.getEyePosition();
               double var7 = var3.getX() - var6.x;
               double var9 = var3.getY() + var3.getBbHeight() * 0.5 - var6.y;
               double var11 = var3.getZ() - var6.z;
               double var13 = Math.sqrt(var7 * var7 + var11 * var11);
               float var15 = (float)Math.sqrt(var7 * var7 + var9 * var9 + var11 * var11);
               float var16 = Mth.wrapDegrees((float)(-(Math.atan2(var9, var13) * (180.0 / Math.PI))));
               float var17 = Mth.wrapDegrees((float)(Math.atan2(var11, var7) * (180.0 / Math.PI)) - 90.0F);
               float var18 = this.bot.aimSpread(var15);
               float var19 = var16 + (this.bot.getRandom().nextFloat() - 0.5F) * 2.0F * var18;
               float var20 = var17 + (this.bot.getRandom().nextFloat() - 0.5F) * 2.0F * var18;
               ShootResult var21 = var1.shoot(() -> var19, () -> var20);
               switch (var21) {
                  case SUCCESS:
                     this.shot++;
                     this.refused = 0;
                     break;
                  case NO_AMMO:
                     var1.reload();
                     this.reset();
                     break;
                  case NOT_DRAW:
                     var1.draw(this.bot::getMainHandItem);
                     this.reset();
                     break;
                  case NEED_BOLT:
                     var1.bolt();
                     this.reset();
                  case COOL_DOWN:
                     break;
                  default:
                     this.refused(var1, var21);
                     this.reset();
               }
            }
         }
      }

      private void refused(IGunOperator var1, ShootResult var2) {
         if (++this.refused >= 10) {
            this.refused = 0;
            var1.draw(this.bot::getMainHandItem);
            long var3 = System.currentTimeMillis();
            if (var3 - ConvoyBotGoals.refusedLoggedAt >= 60000L) {
               ConvoyBotGoals.refusedLoggedAt = var3;
               FLPV.LOGGER
                  .warn(
                     "Bots: {} {} at {} {} {} cannot fire {}: TaCZ says {} {} times in a row; the gun is drawn again",
                     new Object[]{
                        this.bot.isRaider() ? "raider" : "convoy bot",
                        this.bot.getId(),
                        (int)this.bot.getX(),
                        (int)this.bot.getY(),
                        (int)this.bot.getZ(),
                        this.bot.gunId(),
                        var2,
                        10
                     }
                  );
            }
         }
      }

      private static enum State {
         IDLE,
         FIRING,
         PAUSE;
      }
   }

   public static final class SpacingGoal extends Goal {
      public static final double HULL_MIN = 2.0;
      public static final double HULL_GOOD = 2.5;
      public static final double BOT_MIN = 1.5;
      private static final double[] RADII = new double[]{1.2, 2.0, 3.0, 4.0, 5.5};
      private static final int DIRECTIONS = 16;
      private final ConvoyBotEntity bot;
      private double tx;
      private double ty;
      private double tz;
      private int timeout;
      private int nextCheck;
      private int repath;

      public SpacingGoal(ConvoyBotEntity var1) {
         this.bot = var1;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      private boolean onFoot() {
         return this.bot.isOut() && !this.bot.isPassenger() && !this.bot.isBoarding() && this.bot.isAlive() && !this.bot.level().isClientSide;
      }

      public boolean canUse() {
         if (this.onFoot() && this.bot.tickCount >= this.nextCheck) {
            this.nextCheck = this.bot.tickCount + 8 + this.bot.getId() % 4;
            return this.plan();
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         if (this.onFoot() && this.timeout > 0) {
            double var1 = this.bot.getX() - this.tx;
            double var3 = this.bot.getZ() - this.tz;
            return var1 * var1 + var3 * var3 > 0.25;
         } else {
            return false;
         }
      }

      public void start() {
         this.timeout = 80;
         this.repath = 0;
      }

      public void stop() {
         this.bot.getNavigation().stop();
      }

      public void tick() {
         this.timeout--;
         if (--this.repath <= 0) {
            this.repath = 12;
            this.bot.getNavigation().moveTo(this.tx, this.ty, this.tz, 1.25);
         }
      }

      private boolean plan() {
         Level var1 = this.bot.level();
         double var2 = this.bot.getX();
         double var4 = this.bot.getY();
         double var6 = this.bot.getZ();
         List var8 = ConvoyLineOfFire.hullsNear(var1, new AABB(var2 - 14.0, var4 - 6.0, var6 - 14.0, var2 + 14.0, var4 + 8.0, var6 + 14.0));
         LivingEntity var9 = this.bot.getTarget();
         boolean var10 = var9 != null && var9.isAlive() && this.bot.distanceToSqr(var9) <= 2304.0;
         Entity var11 = var10 ? var9.getRootVehicle() : null;
         boolean var12 = var10 && ConvoyLineOfFire.rayBlocked(var8, this.bot.getEyePosition(), var9.getEyePosition(), var11);
         boolean var13 = ConvoyLineOfFire.clearance(var8, var2, var4, var6) < 2.0;
         List<ConvoyBotEntity> var14 = var1.getEntitiesOfClass(
            ConvoyBotEntity.class, this.bot.getBoundingBox().inflate(6.0, 2.0, 6.0), var1x -> var1x != this.bot && var1x.isAlive() && !var1x.isPassenger()
         );
         boolean var15 = false;

         for (ConvoyBotEntity var17 : var14) {
            double var18 = var17.getX() - var2;
            double var20 = var17.getZ() - var6;
            if (var18 * var18 + var20 * var20 < 2.25 && this.bot.getId() > var17.getId()) {
               var15 = true;
            }
         }

         if (!var13 && !var12 && !var15) {
            return false;
         } else {
            double var44 = this.bot.getEyeHeight();
            double var45 = this.bot.getRandom().nextDouble() * Math.PI * 2.0;

            for (int var46 = 0; var46 < 3; var46++) {
               double var21 = var46 == 0 ? 2.5 : 2.0;

               for (double var26 : RADII) {
                  for (int var28 = 0; var28 < 16; var28++) {
                     double var29 = var45 + var28 * (Math.PI / 8);
                     double var31 = var2 + Math.cos(var29) * var26;
                     double var33 = var6 + Math.sin(var29) * var26;
                     double var35 = this.floorAt(var1, var31, var33, var4);
                     if (!Double.isNaN(var35) && !(ConvoyLineOfFire.clearance(var8, var31, var35, var33) < var21)) {
                        boolean var37 = true;

                        for (ConvoyBotEntity var39 : var14) {
                           double var40 = var39.getX() - var31;
                           double var42 = var39.getZ() - var33;
                           if (var40 * var40 + var42 * var42 < 2.25) {
                              var37 = false;
                              break;
                           }
                        }

                        if (var37
                           && (!var10 || var46 >= 2 || !ConvoyLineOfFire.rayBlocked(var8, new Vec3(var31, var35 + var44, var33), var9.getEyePosition(), var11))) {
                           this.tx = var31;
                           this.ty = var35;
                           this.tz = var33;
                           return true;
                        }
                     }
                  }
               }
            }

            return false;
         }
      }

      private double floorAt(Level var1, double var2, double var4, double var6) {
         if (var1.getChunkSource().getChunkNow((int)Math.floor(var2) >> 4, (int)Math.floor(var4) >> 4) == null) {
            return Double.NaN;
         } else {
            int var8 = (int)Math.floor(var2);
            int var9 = (int)Math.floor(var4);
            int var10 = (int)Math.floor(var6) + 1;
            int var11 = (int)Math.floor(var6) - 2;

            for (int var12 = var10; var12 >= var11; var12--) {
               BlockPos var13 = new BlockPos(var8, var12 - 1, var9);
               if (!var1.getBlockState(var13).getCollisionShape(var1, var13).isEmpty()) {
                  double var14 = var13.getY() + var1.getBlockState(var13).getCollisionShape(var1, var13).max(Axis.Y);
                  return var1.noCollision(this.bot, this.bot.getType().getDimensions().makeBoundingBox(var2, var14, var4)) ? var14 : Double.NaN;
               }
            }

            return Double.NaN;
         }
      }
   }
}
