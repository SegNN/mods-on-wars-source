package com.flpv.convoy.bot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BotMoves {
   private BotMoves() {
   }

   static boolean onFoot(ConvoyBotEntity var0) {
      return var0.isOut() && !var0.isPassenger() && !var0.isBoarding() && var0.isAlive() && !var0.level().isClientSide;
   }

   static boolean inLeash(ConvoyBotEntity var0, double var1, double var3, double var5) {
      if (!var0.isHolding()) {
         return true;
      } else {
         double var7 = var1 - var0.holdX();
         double var9 = var3 - var0.holdZ();
         double var11 = Math.max(1.0, var0.holdRadius() - var5);
         return var7 * var7 + var9 * var9 <= var11 * var11;
      }
   }

   static double floor(ConvoyBotEntity var0, double var1, double var3, double var5, int var7, int var8) {
      Level var9 = var0.level();
      int var10 = Mth.floor(var1);
      int var11 = Mth.floor(var3);
      if (var9.getChunkSource().getChunkNow(var10 >> 4, var11 >> 4) == null) {
         return Double.NaN;
      } else {
         MutableBlockPos var12 = new MutableBlockPos();
         int var13 = Mth.floor(var5);

         for (int var14 = var13 + var7; var14 >= var13 - var8; var14--) {
            var12.set(var10, var14 - 1, var11);
            BlockState var15 = var9.getBlockState(var12);
            if (!var15.getFluidState().isEmpty()) {
               return Double.NaN;
            }

            VoxelShape var16 = var15.getCollisionShape(var9, var12);
            if (!var16.isEmpty()) {
               double var17 = var12.getY() + var16.max(Axis.Y);
               return var9.noCollision(var0, var0.getType().getDimensions().makeBoundingBox(var1, var17, var3)) ? var17 : Double.NaN;
            }
         }

         return Double.NaN;
      }
   }

   static double ground(ConvoyBotEntity var0, double var1, double var3, double var5, int var7) {
      int var8 = Mth.floor(var1);
      int var9 = Mth.floor(var3);
      LevelChunk var10 = var0.level().getChunkSource().getChunkNow(var8 >> 4, var9 >> 4);
      if (var10 == null) {
         return Double.NaN;
      } else {
         int var11 = var10.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var8 & 15, var9 & 15) + 1;
         return Math.abs(var11 - var5) > var7 ? floor(var0, var1, var3, var5, 2, 3) : floor(var0, var1, var3, var11, 1, 1);
      }
   }

   private static boolean hidden(ConvoyBotEntity var0, List<ConvoyLineOfFire.Hull> var1, Vec3 var2, double var3, double var5, double var7, Entity var9) {
      for (double var10 = 0.8; var10 < 1.8; var10 += 0.75) {
         Vec3 var12 = new Vec3(var3, var5 + var10, var7);
         if (!ConvoyLineOfFire.rayBlocked(var1, var2, var12, var9) && ConvoyLineOfFire.blocksClear(var0.level(), var0, var2, var12)) {
            return false;
         }
      }

      return true;
   }

   static Vec3 flank(ConvoyBotEntity var0, LivingEntity var1) {
      double var2 = var0.getX() - var1.getX();
      double var4 = var0.getZ() - var1.getZ();
      double var6 = Math.sqrt(var2 * var2 + var4 * var4);
      if (var6 < 9.0) {
         return null;
      } else {
         double var8 = Math.atan2(var4, var2) + ((var0.getId() & 2) == 0 ? 1.0 : -1.0) * (0.9 + var0.getRandom().nextDouble() * 0.4);
         double var10 = Math.min(14.0, var6 * 0.6);
         double var12 = var1.getX() + Math.cos(var8) * var10;
         double var14 = var1.getZ() + Math.sin(var8) * var10;
         if (!inLeash(var0, var12, var14, 2.0)) {
            return null;
         } else {
            double var16 = ground(var0, var12, var14, var1.getY(), 6);
            return Double.isNaN(var16) ? null : new Vec3(var12, var16, var14);
         }
      }
   }

   static Vec3 besideHull(ConvoyBotEntity var0, Entity var1) {
      List var2 = ConvoyLineOfFire.hullsNear(var0.level(), var1.getBoundingBox().inflate(6.0));
      double var3 = Math.atan2(var0.getZ() - var1.getZ(), var0.getX() - var1.getX());

      for (double var5 = 2.0; var5 <= 5.0; var5 += 0.75) {
         for (int var7 = 0; var7 < 8; var7++) {
            double var8 = var3 + (var7 + 1) / 2 * ((var7 & 1) == 0 ? 1.0 : -1.0) * (Math.PI / 4);
            double var10 = var1.getX() + Math.cos(var8) * var5;
            double var12 = var1.getZ() + Math.sin(var8) * var5;
            double var14 = floor(var0, var10, var12, var1.getY(), 2, 2);
            if (!Double.isNaN(var14) && ConvoyLineOfFire.clearance(var2, var10, var14, var12) > 0.5) {
               return new Vec3(var10, var14, var12);
            }
         }
      }

      return null;
   }

   public static final class CoverGoal extends Goal {
      private static final double[] RADII = new double[]{3.0, 5.0, 7.0, 9.0};
      private static final int DIRECTIONS = 10;
      private static final int PATHS = 3;
      private static final int REACH = 8;
      private static final int[][] CELLS;
      private final ConvoyBotEntity bot;
      private double tx;
      private double ty;
      private double tz;
      private long nextAt;
      private long quietUntil;
      private long giveUpAt;
      private long stayUntil;
      private long stepUntil;
      private int paths;
      private boolean arrived;
      private boolean emptyJudged;

      public CoverGoal(ConvoyBotEntity var1) {
         this.bot = var1;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         long var1 = this.bot.level().getGameTime();
         boolean var3 = var1 - this.bot.hitAt() < 30L;
         boolean var4 = var1 - this.bot.startledAt() < 30L;
         if (this.bot.onGround() && var1 >= (var4 ? this.nextAt - 60L : Math.max(this.nextAt, var3 ? this.quietUntil : 0L)) && BotMoves.onFoot(this.bot)) {
            LivingEntity var5 = this.bot.getTarget();
            boolean var6 = !var3 && !var4 && var5 != null && var5.isAlive() && this.bot.changingMagazine();
            if (!var6) {
               this.emptyJudged = false;
            }

            boolean var7 = var6 && !this.emptyJudged && this.bot.hasFireLine(var5);
            if ((var3 || var4 || var7) && BotSense.turn(this.bot.level())) {
               this.quietUntil = var1 + 40L;
               this.emptyJudged = var6;
               float var8 = var4 ? 1.0F : (this.bot.getHealth() < this.bot.getMaxHealth() * 0.45F ? 0.97F : 0.85F);
               if (this.bot.getRandom().nextFloat() > var8) {
                  return false;
               } else {
                  Vec3 var9 = !var3 && !var4 && var5 != null ? var5.getEyePosition() : this.bot.dangerEye();
                  return this.plan(var9, var4 ? null : var5, var4);
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      }

      private boolean plan(Vec3 var1, LivingEntity var2, boolean var3) {
         Level var4 = this.bot.level();
         double var5 = this.bot.getX();
         double var7 = this.bot.getY();
         double var9 = this.bot.getZ();
         double var11 = Math.atan2(var9 - var1.z, var5 - var1.x);
         List var13 = ConvoyLineOfFire.hullsNear(var4, new AABB(var5 - 16.0, var7 - 6.0, var9 - 16.0, var5 + 16.0, var7 + 8.0, var9 + 16.0));
         Entity var14 = var2 == null ? null : var2.getRootVehicle();
         this.paths = 0;
         int var15 = Mth.floor(var5);
         int var16 = Mth.floor(var9);

         for (int[] var20 : CELLS) {
            double var21 = var15 + var20[0] + 0.5;
            double var23 = var16 + var20[1] + 0.5;
            if (BotMoves.inLeash(this.bot, var21, var23, 0.5) && screened(var4, var1, var21, var7, var23) && this.take(var13, var1, var21, var23, var14)) {
               return true;
            }

            if (this.paths > 3) {
               return var3 && this.scatter(var11);
            }
         }

         if (!var13.isEmpty()) {
            for (double var33 : RADII) {
               for (int var22 = 0; var22 < 10; var22++) {
                  double var34 = var11 + (var22 + 1) / 2 * ((var22 & 1) == 0 ? 1.0 : -1.0) * (Math.PI / 5);
                  double var25 = Mth.floor(var5 + Math.cos(var34) * var33) + 0.5;
                  double var27 = Mth.floor(var9 + Math.sin(var34) * var33) + 0.5;
                  if (BotMoves.inLeash(this.bot, var25, var27, 0.5)) {
                     Vec3 var29 = new Vec3(var25, var7 + 1.0, var27);
                     if (ConvoyLineOfFire.rayBlocked(var13, var1, var29, var14) && this.take(var13, var1, var25, var27, var14)) {
                        return true;
                     }

                     if (this.paths > 3) {
                        return var3 && this.scatter(var11);
                     }
                  }
               }
            }
         }

         return var3 && this.scatter(var11);
      }

      private static boolean screened(Level var0, Vec3 var1, double var2, double var4, double var6) {
         double var8 = var1.x - var2;
         double var10 = var1.z - var6;
         double var12 = Math.sqrt(var8 * var8 + var10 * var10);
         if (var12 < 1.0) {
            return false;
         } else {
            MutableBlockPos var14 = new MutableBlockPos();

            for (int var15 = 1; var15 <= 3; var15++) {
               var14.set(Mth.floor(var2 + var8 / var12 * var15), Mth.floor(var4 + 0.01) + 1, Mth.floor(var6 + var10 / var12 * var15));
               LevelChunk var16 = var0.getChunkSource().getChunkNow(var14.getX() >> 4, var14.getZ() >> 4);
               if (var16 == null) {
                  return false;
               }

               if (!var16.getBlockState(var14).getCollisionShape(var0, var14).isEmpty()) {
                  return true;
               }
            }

            return false;
         }
      }

      private boolean take(List<ConvoyLineOfFire.Hull> var1, Vec3 var2, double var3, double var5, Entity var7) {
         double var8 = BotMoves.floor(this.bot, var3, var5, this.bot.getY(), 2, 2);
         if (Double.isNaN(var8) || ConvoyLineOfFire.clearance(var1, var3, var8, var5) < 2.0) {
            return false;
         } else if (BotMoves.hidden(this.bot, var1, var2, var3, var8, var5, var7) && this.apart(var3, var5)) {
            this.paths++;
            Path var10 = this.bot.getNavigation().createPath(var3, var8, var5, 0);
            if (var10 != null && var10.canReach() && !(var10.getNodeCount() > Math.sqrt(this.bot.distanceToSqr(var3, var8, var5)) * 2.0 + 6.0)) {
               this.go(var3, var8, var5);
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      }

      private boolean scatter(double var1) {
         for (int var3 = 0; var3 < 5; var3++) {
            double var4 = var1 + (this.bot.getRandom().nextDouble() - 0.5) * 1.6;
            double var6 = 6.0 + this.bot.getRandom().nextDouble() * 4.0;
            double var8 = this.bot.getX() + Math.cos(var4) * var6;
            double var10 = this.bot.getZ() + Math.sin(var4) * var6;
            double var12 = BotMoves.inLeash(this.bot, var8, var10, 0.5) ? BotMoves.floor(this.bot, var8, var10, this.bot.getY(), 2, 3) : Double.NaN;
            if (!Double.isNaN(var12)) {
               this.go(var8, var12, var10);
               return true;
            }
         }

         return false;
      }

      private boolean apart(double var1, double var3) {
         for (ConvoyBotEntity var6 : this.bot
            .level()
            .getEntitiesOfClass(ConvoyBotEntity.class, new AABB(var1 - 1.2, this.bot.getY() - 2.0, var3 - 1.2, var1 + 1.2, this.bot.getY() + 3.0, var3 + 1.2))) {
            if (var6 != this.bot && var6.isAlive()) {
               return false;
            }
         }

         return true;
      }

      private void go(double var1, double var3, double var5) {
         this.tx = var1;
         this.ty = var3;
         this.tz = var5;
      }

      public void start() {
         this.arrived = false;
         this.stepUntil = 0L;
         this.giveUpAt = this.bot.level().getGameTime() + 90L;
         this.bot.getNavigation().moveTo(this.tx, this.ty, this.tz, 1.35);
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public boolean canContinueToUse() {
         if (!BotMoves.onFoot(this.bot)) {
            return false;
         } else {
            long var1 = this.bot.level().getGameTime();
            return this.arrived ? var1 < this.stayUntil : var1 < this.giveUpAt;
         }
      }

      public void tick() {
         long var1 = this.bot.level().getGameTime();
         if (this.arrived) {
            LivingEntity var9 = this.bot.getTarget();
            if (var1 % 10L == 0L && this.stayUntil - var1 > 5L && var1 > this.stepUntil && var9 != null && var9.isAlive() && this.bot.hasFireLine(var9)) {
               this.stayUntil = var1 + 5L;
            }
         } else {
            double var3 = this.bot.getX() - this.tx;
            double var5 = this.bot.getZ() - this.tz;
            double var7 = var3 * var3 + var5 * var5;
            if (var7 > 0.09) {
               if (!this.bot.getNavigation().isDone()) {
                  return;
               }

               if (this.stepUntil == 0L) {
                  this.stepUntil = var1 + 25L;
               }

               if (var1 < this.stepUntil && var7 < 4.0) {
                  this.bot.getMoveControl().setWantedPosition(this.tx, this.ty, this.tz, 1.1);
                  return;
               }
            }

            this.arrived = true;
            this.stepUntil = var1 + 10L;
            this.bot.getNavigation().stop();
            this.bot.kneel(true);
            this.stayUntil = var1 + 30L + this.bot.getRandom().nextInt(50) + (this.bot.getHealth() < this.bot.getMaxHealth() * 0.45F ? 60 : 0);
         }
      }

      public void stop() {
         this.nextAt = this.bot.level().getGameTime() + 60L + this.bot.getRandom().nextInt(80);
         this.bot.kneel(false);
         this.bot.getNavigation().stop();
      }

      static {
         ArrayList<int[]> var0 = new ArrayList<>();

         for (int var1 = -8; var1 <= 8; var1++) {
            for (int var2 = -8; var2 <= 8; var2++) {
               if (var1 * var1 + var2 * var2 <= 64) {
                  var0.add(new int[]{var1, var2});
               }
            }
         }

         var0.sort(Comparator.comparingInt(var0x -> var0x[0] * var0x[0] + var0x[1] * var0x[1]));
         CELLS = var0.toArray(new int[0][]);
      }
   }

   public static final class PatrolGoal extends Goal {
      private static final int PERIOD = 180;
      private final ConvoyBotEntity bot;
      private long doneTurn = Long.MIN_VALUE;
      private long giveUpAt;
      private double tx;
      private double ty;
      private double tz;

      public PatrolGoal(ConvoyBotEntity var1) {
         this.bot = var1;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         if (BotMoves.onFoot(this.bot) && this.bot.isHolding() && this.bot.getTarget() == null && !this.bot.suspects()) {
            int var1 = Double.hashCode(this.bot.holdX()) * 31 + Double.hashCode(this.bot.holdZ()) + (this.bot.isRaider() ? 0 : this.bot.getId() * 7919);
            long var2 = this.bot.level().getGameTime() + Math.floorMod(var1, 180) - this.bot.getId() % 23;
            long var4 = Math.floorDiv(var2, 180);
            if (var4 == this.doneTurn) {
               return false;
            } else {
               this.doneTurn = var4;
               return this.plan(mix(var1, var4));
            }
         } else {
            return false;
         }
      }

      private boolean plan(long var1) {
         double var3 = (var1 & 65535L) / 65536.0 * Math.PI * 2.0;
         double var5 = 0.3 + (var1 >>> 16 & 65535L) / 65536.0 * 0.55;
         double var7 = this.bot.roams() ? Math.min(5.0, this.bot.holdRadius() * 0.25) * var5 : this.bot.holdRadius() * var5;
         double var9 = this.bot.holdX() + Math.cos(var3) * var7;
         double var11 = this.bot.holdZ() + Math.sin(var3) * var7;
         if (this.bot.isRaider()) {
            double var13 = this.bot.getId() * 2.399963 % (Math.PI * 2);
            var9 += Math.cos(var13) * 2.4;
            var11 += Math.sin(var13) * 2.4;
         }

         double var19 = BotMoves.ground(this.bot, var9, var11, this.bot.getY(), 8);
         double var15 = var9 - this.bot.getX();
         double var17 = var11 - this.bot.getZ();
         if (!Double.isNaN(var19) && !(var15 * var15 + var17 * var17 < 2.25)) {
            this.tx = var9;
            this.ty = var19;
            this.tz = var11;
            return true;
         } else {
            return false;
         }
      }

      private static long mix(long var0, long var2) {
         long var4 = var0 * -7046029254386353131L ^ var2 * -4417276706812531889L;
         var4 ^= var4 >>> 32;
         var4 *= -2960836687051489901L;
         return var4 ^ var4 >>> 29;
      }

      public void start() {
         this.giveUpAt = this.bot.level().getGameTime() + 300L;
         this.bot.getNavigation().moveTo(this.tx, this.ty, this.tz, 0.85);
      }

      public boolean canContinueToUse() {
         return BotMoves.onFoot(this.bot)
            && this.bot.getTarget() == null
            && !this.bot.suspects()
            && !this.bot.getNavigation().isDone()
            && this.bot.level().getGameTime() < this.giveUpAt;
      }

      public void stop() {
         this.bot.getNavigation().stop();
      }
   }

   public static final class SearchGoal extends Goal {
      private final ConvoyBotEntity bot;
      private long goAt;
      private long doneAt;
      private long nextLook;
      private long giveUpAt;
      private boolean walked;

      public SearchGoal(ConvoyBotEntity var1) {
         this.bot = var1;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         return BotMoves.onFoot(this.bot) && this.bot.getTarget() == null && this.bot.suspects();
      }

      public boolean canContinueToUse() {
         long var1 = this.bot.level().getGameTime();
         return BotMoves.onFoot(this.bot) && this.bot.getTarget() == null && var1 < this.giveUpAt && (this.doneAt == 0L || var1 < this.doneAt);
      }

      public void start() {
         long var1 = this.bot.level().getGameTime();
         this.goAt = var1 + 6L + this.bot.getRandom().nextInt(14);
         this.giveUpAt = var1 + 400L;
         this.doneAt = 0L;
         this.nextLook = 0L;
         this.walked = false;
      }

      public void tick() {
         long var1 = this.bot.level().getGameTime();
         if (this.bot.freshSuspicion()) {
            this.goAt = Math.min(this.goAt, var1 + 5L);
            this.walked = false;
            this.doneAt = 0L;
         }

         if (!this.walked) {
            this.bot.getLookControl().setLookAt(this.bot.suspectX(), this.bot.suspectY() + 1.5, this.bot.suspectZ());
            if (var1 >= this.goAt) {
               this.walked = true;
               this.walk();
            }
         } else {
            if (this.doneAt == 0L) {
               if (!this.bot.getNavigation().isDone()) {
                  return;
               }

               this.doneAt = var1 + 70L + this.bot.getRandom().nextInt(50);
               this.bot.kneel(this.bot.getRandom().nextInt(3) == 0);
            }

            if (var1 >= this.nextLook) {
               this.nextLook = var1 + 14L + this.bot.getRandom().nextInt(16);
               double var3 = Math.atan2(this.bot.suspectZ() - this.bot.getZ(), this.bot.suspectX() - this.bot.getX());
               double var5 = var3 + (this.bot.getRandom().nextDouble() - 0.5) * 3.6;
               this.bot.lookFor(var5, 24);
            }
         }
      }

      private void walk() {
         double var1 = this.bot.getId() * 2.399963 % (Math.PI * 2);
         double var3 = this.bot.suspectX() + Math.cos(var1) * 2.5;
         double var5 = this.bot.suspectZ() + Math.sin(var1) * 2.5;
         if (this.bot.isHolding() && !BotMoves.inLeash(this.bot, var3, var5, 1.5)) {
            double var7 = var3 - this.bot.holdX();
            double var9 = var5 - this.bot.holdZ();
            double var11 = Math.max(0.01, Math.sqrt(var7 * var7 + var9 * var9));
            double var13 = Math.max(1.0, this.bot.holdRadius() - 1.5);
            var3 = this.bot.holdX() + var7 / var11 * var13;
            var5 = this.bot.holdZ() + var9 / var11 * var13;
         }

         double var15 = BotMoves.ground(this.bot, var3, var5, this.bot.getY(), 8);
         if (!Double.isNaN(var15)) {
            this.bot.getNavigation().moveTo(var3, var15, var5, 1.05);
         }
      }

      public void stop() {
         this.bot.kneel(false);
         this.bot.getNavigation().stop();
         if (this.bot.getTarget() == null) {
            this.bot.forget();
         }
      }
   }

   public static final class SidestepGoal extends Goal {
      private final ConvoyBotEntity bot;
      private int next;
      private int timeout;
      private long jumpedFor;

      public SidestepGoal(ConvoyBotEntity var1) {
         this.bot = var1;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         boolean var1 = this.bot.hitAt() != this.jumpedFor && this.bot.level().getGameTime() - this.bot.hitAt() < 10L;
         if ((this.bot.tickCount >= this.next || var1) && BotMoves.onFoot(this.bot)) {
            this.jumpedFor = this.bot.hitAt();
            LivingEntity var2 = this.bot.getTarget();
            if (var2 != null && var2.isAlive()) {
               double var3 = this.bot.shootRange();
               if (this.bot.distanceToSqr(var2) > var3 * var3) {
                  return false;
               } else {
                  this.next = this.bot.tickCount + 50 + this.bot.getRandom().nextInt(50);
                  return this.step(var2);
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         return this.timeout > 0 && !this.bot.getNavigation().isDone() && BotMoves.onFoot(this.bot);
      }

      public void start() {
         this.timeout = 40;
      }

      public void tick() {
         this.timeout--;
      }

      public void stop() {
         this.bot.getNavigation().stop();
      }

      private boolean step(LivingEntity var1) {
         double var2 = var1.getX() - this.bot.getX();
         double var4 = var1.getZ() - this.bot.getZ();
         double var6 = Math.sqrt(var2 * var2 + var4 * var4);
         if (var6 < 0.001) {
            return false;
         } else {
            double var8 = -var4 / var6;
            double var10 = var2 / var6;
            double var12 = 3.0 + this.bot.getRandom().nextDouble() * 2.0;
            int var14 = this.bot.getRandom().nextBoolean() ? 1 : -1;

            for (int var15 = 0; var15 < 2; var15++) {
               int var16 = var15 == 0 ? var14 : -var14;
               double var17 = this.bot.getX() + var8 * var12 * var16;
               double var19 = this.bot.getZ() + var10 * var12 * var16;
               if (BotMoves.inLeash(this.bot, var17, var19, 0.0)) {
                  double var21 = BotMoves.floor(this.bot, var17, var19, this.bot.getY(), 2, 2);
                  if (!Double.isNaN(var21) && this.bot.getNavigation().moveTo(var17, var21, var19, 1.15)) {
                     return true;
                  }
               }
            }

            return false;
         }
      }
   }
}
