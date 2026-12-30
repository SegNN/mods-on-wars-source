package com.flpv.convoy.drive;

import com.flpv.convoy.ConvoyProtection;
import com.flpv.convoy.ConvoySide;
import com.flpv.convoy.FLPVConvoys;
import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.convoy.bot.ConvoyGunnery;
import com.flpv.convoy.bot.ConvoyLineOfFire;
import com.flpv.ivf.IvfFleet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ConvoyColumn {
   private static final Logger LOG = LogManager.getLogger("flpv");
   public static final double CORNER_RADIUS = 14.0;
   public static final int NEAR_STEP = 2;
   public static final int FAR_STEP = 5;
   public static final double FAR_DIST = 96.0;
   private static final int RAY_EVERY = 3;
   private static final int ENTITY_EVERY = 2;
   private static final double HALF_WIDTH = 1.1;
   private static final int BLOCKED_TICKS = 240;
   private static final int IGNORE_TICKS = 120;
   private static final int STILL_TICKS = 40;
   private static final double DEFAULT_LENGTH = 5.5;
   public static final int HALT_TICKS = 120;
   private static final int HALT_ATTEMPTS = 3;
   private static final int ENTITY_HALT_TICKS = 400;
   public static final int CONTACT_HALT_TICKS = 120;
   public static final double CONTACT_CLOSE = 10.0;
   public static final double CONTACT_SLOW = 3.0;
   public static final double POST_MIN = 8.0;
   public static final double POST_MAX = 14.0;
   public static final double POST_RADIUS = 8.0;
   public static final double TEAM_GAP = 3.0;
   private static final int BOT_HIT_TICKS = 60;
   public static final double HALT_SPEED = 0.5;
   public static final double HALT_BLOCK_DIST = 9.0;
   public static final double HALT_ENTITY_DIST = 12.0;
   public static final double LEASH = 25.0;
   private static final int ENEMY_SCAN_TICKS = 10;
   private static final double GUNNERY_NEAR = 80.0;
   private static final double SCAN_NEAR = 52.0;
   public static final double ENEMY_RANGE = 40.0;
   public static final int NO_ENEMY_TICKS = 400;
   public static final int BOARD_FORCE_TICKS = 400;
   public static final int BOARD_GIVE_UP_TICKS = 460;
   private static final double BOARD_REACH = 4.5;
   public static final int CLEAR_TICKS = 40;
   private static final double CLEAR_BLOCK_DIST = 11.0;
   private static final double CLEAR_ENTITY_DIST = 13.0;
   public static final double RESET_DIST = 10.0;
   private static final int BRAIN_STEP = 5;
   private final ServerLevel level;
   private final LedgeSensor.LevelGround ground = new LedgeSensor.LevelGround();
   private final LedgeSensor.Reading reading = new LedgeSensor.Reading();
   private double seenLedge = 1.0E9;
   private double seenLedgeRise;
   private final UUID convoyId;
   private final SplinePath path;
   private final List<ConvoyColumn.Car> cars = new ArrayList<>();
   private ConvoyColumn.Status status = ConvoyColumn.Status.RUNNING;
   private long tickCount;
   private Vec3 lastHead = Vec3.ZERO;
   private int headFinishedTicks;
   private final Predicate<LivingEntity> enemyTest;
   private final ConvoySide side;
   private boolean guard;
   private double guardX;
   private double guardY;
   private double guardZ;
   private ConvoyColumn.Phase phase = ConvoyColumn.Phase.DRIVING;
   private int blockedTicks;
   private int phaseTicks;
   private int noEnemyTicks;
   private int clearTicks;
   private int brains;
   private int contactTicks;
   private final List<ConvoyBotEntity> teamBuf = new ArrayList<>();
   private long nextBrain;
   private boolean handled;
   private boolean scanNow;
   private boolean crippled;
   private boolean enemySeen;
   private long lastScan;
   private double haltX;
   private double haltZ;
   private final List<LivingEntity> enemies = new ArrayList<>();
   private double senseBlock;
   private double senseEntity;
   private final List<LivingEntity> escEnemies = new ArrayList<>();
   private final List<ConvoyColumn.Car> rejoinQueue = new ArrayList<>();
   private double cenX;
   private double cenZ;
   private double tailX;
   private double tailZ;
   private double bodySpeed;
   private double bodyTheta;
   private double tailS = Double.NaN;
   private double tailLen = 5.5;
   private long bodyAt = -1L;
   private static final double GUARD_RADIUS = 18.0;
   private static final double[] AVOID_OFFSETS = new double[]{3.4, 5.4};
   private static final int ESCORT_SCAN_TICKS = 10;
   private static final int ESCORT_MAX = 4;
   private static final double ESCORT_PUSH = 10.0;
   private static final double ESCORT_ACROSS = 7.0;
   private static final double ESCORT_KEEP = 15.0;

   public ConvoyColumn(ServerLevel var1, UUID var2, List<Entity> var3, List<Vec3> var4, ConvoySide var5) {
      this.level = var1;
      this.convoyId = var2;
      ConvoySide var6 = var5 == null ? ConvoySide.USA : var5;
      this.enemyTest = var1x -> ConvoyBotEntity.isEnemyOf(var6, var1x);
      this.side = var6;
      ArrayList var7 = new ArrayList();
      if (var4 != null && !var4.isEmpty() && var3 != null) {
         Vec3 var8 = (Vec3)var4.get(0);
         double var9 = Double.NaN;
         double var11 = Double.NaN;

         for (int var13 = var3.size() - 1; var13 >= 0; var13--) {
            Entity var14 = (Entity)var3.get(var13);
            if (var14 != null
               && !var14.isRemoved()
               && !(Math.hypot(var14.getX() - var8.x, var14.getZ() - var8.z) < 4.0)
               && (Double.isNaN(var9) || !(Math.hypot(var14.getX() - var9, var14.getZ() - var11) < 6.0))) {
               var7.add(new double[]{var14.getX(), var14.getY(), var14.getZ()});
               var9 = var14.getX();
               var11 = var14.getZ();
            }
         }
      }

      if (var4 != null) {
         for (Vec3 var20 : var4) {
            var7.add(new double[]{var20.x, var20.y, var20.z});
         }
      }

      double[] var19 = new double[var7.size()];
      double[] var21 = new double[var7.size()];
      double[] var10 = new double[var7.size()];

      for (int var22 = 0; var22 < var7.size(); var22++) {
         var19[var22] = ((double[])var7.get(var22))[0];
         var21[var22] = ((double[])var7.get(var22))[1];
         var10[var22] = ((double[])var7.get(var22))[2];
      }

      this.path = var7.size() >= 2 ? SplinePath.build(var19, var21, var10, 14.0) : null;
      if (var3 != null && this.path != null) {
         int var23 = 0;

         for (Entity var24 : var3) {
            if (var24 != null) {
               ConvoyColumn.Car var25 = new ConvoyColumn.Car(var24, this.path);
               var25.nextStep = var23++ & 1;

               for (Entity var16 : var24.getPassengers()) {
                  if (var16 instanceof ConvoyBotEntity var17) {
                     var25.botIds.add(var17.getUUID());
                  }
               }

               this.cars.add(var25);
            }
         }
      }

      if (this.path != null && !this.cars.isEmpty()) {
         this.lastHead = this.cars.get(0).vehicle.position();
      } else {
         this.status = ConvoyColumn.Status.BROKEN;
      }
   }

   public UUID convoyId() {
      return this.convoyId;
   }

   public void addTail(Entity var1) {
      if (var1 != null && this.path != null) {
         ConvoyColumn.Car var2 = new ConvoyColumn.Car(var1, this.path);

         for (Entity var4 : var1.getPassengers()) {
            if (var4 instanceof ConvoyBotEntity var5) {
               var2.botIds.add(var5.getUUID());
            }
         }

         this.cars.add(var2);
      }
   }

   public void rebind(UUID var1, Entity var2) {
      for (ConvoyColumn.Car var4 : this.cars) {
         if (var4.vehicle != var2 && var4.vehicle.getUUID().equals(var1)) {
            var4.vehicle = var2;
         }
      }
   }

   public boolean crippled() {
      return this.crippled;
   }

   public boolean enemySeenThisStop() {
      return this.enemySeen;
   }

   public Vec3 centre() {
      double var1 = 0.0;
      double var3 = 0.0;
      double var5 = 0.0;
      int var7 = 0;

      for (ConvoyColumn.Car var9 : this.cars) {
         if (!var9.vehicle.isRemoved()) {
            var1 += var9.vehicle.getX();
            var3 += var9.vehicle.getY();
            var5 += var9.vehicle.getZ();
            var7++;
         }
      }

      return var7 == 0 ? this.headPos() : new Vec3(var1 / var7, var3 / var7, var5 / var7);
   }

   public Vec3 headPos() {
      for (ConvoyColumn.Car var2 : this.cars) {
         if (!var2.dropped && !var2.vehicle.isRemoved()) {
            this.lastHead = var2.vehicle.position();
            break;
         }
      }

      return this.lastHead;
   }

   public List<Entity> activeVehicles() {
      ArrayList var1 = new ArrayList();

      for (ConvoyColumn.Car var3 : this.cars) {
         if (!var3.dropped && !var3.vehicle.isRemoved()) {
            var1.add(var3.vehicle);
         }
      }

      return var1;
   }

   public SplinePath path() {
      return this.path;
   }

   public ConvoyColumn.Status status() {
      return this.status;
   }

   public ConvoyColumn.Phase phase() {
      return this.phase;
   }

   public int blockedTicks() {
      return this.blockedTicks;
   }

   public ConvoyColumn.Status tick() {
      if (this.status != ConvoyColumn.Status.RUNNING && !this.guard) {
         return this.status;
      } else {
         this.tickCount++;
         if (this.guard) {
            long var8 = this.level.getGameTime();
            if (this.tickCount % 20L == 1L) {
               this.housekeeping();
            }

            if (this.phase != ConvoyColumn.Phase.FIGHTING) {
               this.resolveBots();
               this.enterFighting();
            }

            this.hold(var8);
            return ConvoyColumn.Status.RUNNING;
         } else if (!IvfFleet.canDriveBot()) {
            LOG.warn("[Конвой {}] IVF не умеет водить ботом (нужен API 11): колонна остановлена", this.convoyId);
            return this.finish(ConvoyColumn.Status.BROKEN);
         } else {
            long var1 = this.level.getGameTime();
            if (this.tickCount % 20L == 1L) {
               this.housekeeping();
            }

            ConvoyColumn.Car var3 = this.firstActive();
            if (var3 == null) {
               return this.finish(ConvoyColumn.Status.BROKEN);
            } else if (this.cars.get(0).dropped) {
               return this.finish(ConvoyColumn.Status.BROKEN);
            } else if (this.phase != ConvoyColumn.Phase.DRIVING) {
               this.hold(var1);
               return ConvoyColumn.Status.RUNNING;
            } else {
               if (this.blockedTicks > 0) {
                  double var4 = var3.vehicle.getX() - this.haltX;
                  double var6 = var3.vehicle.getZ() - this.haltZ;
                  if (var4 * var4 + var6 * var6 > 100.0) {
                     this.blockedTicks = 0;
                     this.handled = false;
                  }
               }

               this.escortScan(var1);

               for (int var10 = 0; var10 < this.cars.size(); var10++) {
                  ConvoyColumn.Car var5 = this.cars.get(var10);
                  if (!var5.dropped && var1 >= var5.nextStep && !var5.vehicle.isRemoved()) {
                     this.step(var5, var10, var1);
                     var5.nextStep = var1 + (var5.nearSq <= 9216.0 ? 2 : 5);
                  }
               }

               if (!this.rejoinQueue.isEmpty()) {
                  for (int var11 = 0; var11 < this.rejoinQueue.size(); var11++) {
                     ConvoyColumn.Car var15 = this.rejoinQueue.get(var11);
                     this.cars.remove(var15);
                     this.cars.add(var15);
                  }

                  this.rejoinQueue.clear();
               }

               var3 = this.firstActive();
               if (var3 == null) {
                  return this.finish(ConvoyColumn.Status.BROKEN);
               } else {
                  if (this.tickCount % 5L == 0L) {
                     this.gunnery();
                  }

                  if (this.tickCount % 10L == 0L) {
                     boolean var12 = this.playerClose(52.0) && this.scanEnemies();
                     if (var12 || this.hitRecently(var1)) {
                        this.contactTicks += 10;
                        if (this.contactTicks >= 120 || var12 && this.enemyAtSlowCar()) {
                           this.halt(var3, var12);
                           return ConvoyColumn.Status.RUNNING;
                        }
                     } else if (this.contactTicks > 0) {
                        this.contactTicks = Math.max(0, this.contactTicks - 5);
                     }
                  }

                  for (ConvoyColumn.Car var16 : this.cars) {
                     if (!var16.dropped && var16.obstructed >= 120) {
                        this.halt(var3, false);
                        return ConvoyColumn.Status.RUNNING;
                     }
                  }

                  if (var3.ctl.broken()) {
                     return this.finish(ConvoyColumn.Status.BROKEN);
                  } else {
                     if (var3.ctl.finished()) {
                        this.releaseEscorts(var1);
                        this.headFinishedTicks++;
                        boolean var14 = true;
                        Iterator var17 = this.cars.iterator();

                        while (true) {
                           if (var17.hasNext()) {
                              ConvoyColumn.Car var18 = (ConvoyColumn.Car)var17.next();
                              if (var18.dropped || var18 == var3 || var18.ctl.finished() || var18.stillTicks >= 40) {
                                 continue;
                              }

                              var14 = false;
                           }

                           if (var14 || this.headFinishedTicks > 1200) {
                              return this.finish(ConvoyColumn.Status.FINISHED);
                           }
                           break;
                        }
                     }

                     return ConvoyColumn.Status.RUNNING;
                  }
               }
            }
         }
      }
   }

   private boolean playerClose(double var1) {
      double var3 = var1 * var1;

      for (ConvoyColumn.Car var6 : this.cars) {
         if (!var6.dropped && var6.nearSq <= var3) {
            return true;
         }
      }

      return false;
   }

   private void gunnery() {
      if (IvfFleet.canFireBot()) {
         double var1 = 6400.0;
         long var3 = this.level.getGameTime();

         for (ConvoyColumn.Car var6 : this.cars) {
            if (!var6.vehicle.isRemoved() && (!(var6.nearSq > var1) || ConvoyProtection.lastAttacker(var6.vehicle.getUUID(), var3) != null)) {
               for (ConvoyBotEntity var8 : var6.bots) {
                  if (var8.isGunner() && var8.getVehicle() == var6.vehicle) {
                     ConvoyGunnery.tick(this.level, var6.vehicle, var8, this.side, this.enemyTest);
                     break;
                  }
               }
            }
         }
      }
   }

   private ConvoyColumn.Car firstActive() {
      for (ConvoyColumn.Car var2 : this.cars) {
         if (!var2.dropped) {
            return var2;
         }
      }

      return null;
   }

   private ConvoyColumn.Status finish(ConvoyColumn.Status var1) {
      this.status = var1;

      for (ConvoyColumn.Car var3 : this.cars) {
         if (var3.esc != null) {
            var3.esc.mode = ConvoyEscort.Mode.NONE;
         }

         if (!var3.vehicle.isRemoved()) {
            park(var3);
         }
      }

      return var1;
   }

   private static void park(ConvoyColumn.Car var0) {
      IvfFleet.driveBot(var0.vehicle, 0.0, 0.0, 1.0, true);
      var0.parked = true;
   }

   private void housekeeping() {
      this.resolveBots();

      for (ConvoyColumn.Car var2 : this.cars) {
         if (!var2.dropped) {
            Entity var3 = var2.vehicle;
            if (var3.isRemoved() && var3.getRemovalReason() != null && !var3.getRemovalReason().shouldDestroy()) {
               var2.nearSq = 1.0E18;
            } else {
               if (!this.crippled
                  && (var3.isRemoved() ? var3.getRemovalReason() != null && var3.getRemovalReason().shouldDestroy() || IvfFleet.isWreck(var3) : IvfFleet.isCrippled(var3))) {
                  this.crippled = true;
                  LOG.info("[Конвой {}] машина разбита или без колеса: колонна встаёт и ждёт", this.convoyId);
               }

               if (!var3.isRemoved() && var3.isAlive() && !IvfFleet.isDestroyed(var3) && !IvfFleet.isWreck(var3) && this.hasLivingDriver(var2)) {
                  if (this.guard && this.phase == ConvoyColumn.Phase.FIGHTING && anyAboard(var2, var3) && IvfFleet.isCrippled(var3)) {
                     this.letOut(var2, var3);
                  }

                  var2.gunner = null;

                  for (ConvoyBotEntity var5 : var2.bots) {
                     if (var5.isGunner() && var5.getVehicle() == var3) {
                        var2.gunner = var5;
                        break;
                     }
                  }

                  var2.armed = var2.gunner != null;
                  double var14 = Double.MAX_VALUE;

                  for (ServerPlayer var7 : this.level.players()) {
                     double var8 = var7.getX() - var3.getX();
                     double var10 = var7.getZ() - var3.getZ();
                     double var12 = var8 * var8 + var10 * var10;
                     if (var12 < var14) {
                        var14 = var12;
                     }
                  }

                  var2.nearSq = var14;
               } else {
                  var2.dropped = true;
                  if (!var3.isRemoved()) {
                     park(var2);
                     if (var3.isAlive() && !IvfFleet.isDestroyed(var3) && !IvfFleet.isWreck(var3)) {
                        this.letOut(var2, var3);
                     }
                  }
               }
            }
         }
      }
   }

   private boolean hasLivingDriver(ConvoyColumn.Car var1) {
      if (this.phase != ConvoyColumn.Phase.DRIVING) {
         for (ConvoyBotEntity var6 : var1.bots) {
            if (var6.isDriver() && var6.isAlive()) {
               return true;
            }
         }

         return false;
      } else {
         for (Entity var3 : var1.vehicle.getPassengers()) {
            if (var3 instanceof ConvoyBotEntity var4 && var4.isDriver() && var4.isAlive()) {
               return true;
            }
         }

         return false;
      }
   }

   private void step(ConvoyColumn.Car var1, int var2, long var3) {
      Entity var5 = var1.vehicle;
      double[] var6 = IvfFleet.driveInfo(var5);
      if (var6 == null) {
         if (++var1.infoFails > 100) {
            var1.dropped = true;
         }
      } else {
         var1.infoFails = 0;
         if (!var1.init) {
            var1.init = true;
            var1.ctl.setVehicle(var6[2], var6[3], var6[5]);
            if (var6[2] > 0.5) {
               var1.wheelbase = var6[2];
            }

            if (var6[3] > 0.05) {
               var1.maxWheel = var6[3];
            }

            var1.vMax = Math.max(0.0, var6[5]);
            if (var6[4] > 1.0) {
               var1.length = var6[4];
            }
         }

         double var7 = var6[0];
         double var9 = Math.toRadians(var6[1] + 90.0);
         double var11 = var5.getX();
         double var13 = var5.getZ();
         double var15 = Math.cos(var9);
         double var17 = Math.sin(var9);
         var1.speed = var7;
         var1.theta = var9;
         double var19 = var1.lastStep == 0L ? 0.1 : Math.min(0.5, (var3 - var1.lastStep) / 20.0);
         var1.lastStep = var3;
         double var21 = Math.min(48.0, 14.0 + 2.5 * Math.abs(var7));
         if (this.loaded(var11, var13)
            && this.loaded(var11 + var15 * var21, var13 + var17 * var21)
            && this.loaded(var11 + var15 * var21 * 0.5, var13 + var17 * var21 * 0.5)) {
            var1.held = false;
            var1.steps++;
            if (var1.esc != null && var1.esc.mode != ConvoyEscort.Mode.NONE) {
               this.escortStep(var1, var3, var11, var13, var9, var7, var19);
            } else {
               boolean var23 = var1.ctl.mode() == CarController.Mode.REVERSING || var1.ctl.mode() == CarController.Mode.STOP_FOR_REVERSE;
               boolean var24 = var1.avoid != 0.0 && !var23;
               if (var1.steps % 3 == 1) {
                  double var25 = Math.max(14.0, Math.min(46.0, 8.0 + 2.2 * Math.abs(var7)));
                  if (!var24) {
                     var1.blockDist = this.castBlocks(var11, var5.getY(), var13, var15, var17, var1.length * 0.5, var25);
                     var1.ledgeDist = this.seenLedge;
                     var1.ledgeRise = this.seenLedgeRise;
                  }

                  if (var23) {
                     var1.rearDist = this.castBlocks(var11, var5.getY(), var13, -var15, -var17, var1.length * 0.5, 10.0);
                  } else {
                     var1.rearDist = 1.0E9;
                  }
               }

               if (var1.steps % 2 == 1 && var1.ignoreEntities <= 0 && !var24) {
                  var1.entityDist = this.nearestEntity(
                     var1, var11, var5.getY(), var13, var15, var17, Math.max(12.0, Math.min(40.0, 8.0 + 1.8 * Math.abs(var7)))
                  );
               }

               if (var23) {
                  var1.avoid = 0.0;
               } else if (var1.steps % 3 == 1 && var1.ignoreEntities <= 0) {
                  this.avoid(var1, var2, var11, var5.getY(), var13, var15, var17, var7, var19);
               }

               var1.ctl.setLateral(var1.avoid);
               if (var1.ignoreEntities > 0) {
                  var1.ignoreEntities -= (int)(var19 * 20.0);
                  var1.entityDist = 1.0E9;
               } else if (var1.entityDist < 9.0) {
                  var1.blockedTicks += (int)(var19 * 20.0);
                  if (var1.blockedTicks > 240) {
                     var1.ignoreEntities = 120;
                     var1.blockedTicks = 0;
                  }
               } else {
                  var1.blockedTicks = 0;
               }

               boolean var38 = true;
               double var26 = 1.0E9;
               double var28 = 0.0;

               for (int var30 = var2 - 1; var30 >= 0; var30--) {
                  ConvoyColumn.Car var31 = this.cars.get(var30);
                  if (!var31.dropped && !var31.vehicle.isRemoved() && !escorting(var31)) {
                     var38 = false;
                     double var32 = var31.ctl.s();
                     double var34 = var1.ctl.s();
                     if (!Double.isNaN(var32) && !Double.isNaN(var34)) {
                        var26 = var32 - var31.length * 0.5 - (var34 + var1.length * 0.5);
                        var28 = var31.speed;
                     }
                     break;
                  }
               }

               var1.ctl.setLedge(var1.ledgeDist, var1.ledgeRise);
               var1.ctl.step(var11, var13, var9, var7, var19, var38, var26, var28, var1.blockDist, var1.entityDist, var1.rearDist);
               if (Math.abs(var7) < 0.4) {
                  var1.stillTicks += (int)(var19 * 20.0);
               } else {
                  var1.stillTicks = 0;
               }

               if (var1.ctl.mode() == CarController.Mode.STOP_FOR_REVERSE && var1.lastMode != CarController.Mode.STOP_FOR_REVERSE) {
                  var1.avoidSide = var1.avoidSide == 0 ? -1 : -var1.avoidSide;
                  var1.avoid = 0.0;
               }

               var1.lastMode = var1.ctl.mode();
               CarController.Mode var39 = var1.ctl.mode();
               boolean var40 = Math.abs(var7) < 0.5;
               boolean var41 = var1.ctl.finished();
               if (var1.blockDist < 9.0 && !var41 && var39 == CarController.Mode.STOP_FOR_REVERSE && var1.ctl.attempts() >= 3) {
                  var1.obstructed = 120;
               } else if (var1.blockDist < 9.0 && !var41 && var39 == CarController.Mode.DRIVE && var40) {
                  var1.obstructed += (int)(var19 * 20.0);
               } else {
                  var1.obstructed = 0;
               }

               if (var41 || !var40 || !(var1.entityDist < 12.0) && var1.ignoreEntities <= 0) {
                  if (Math.abs(var7) > 2.0) {
                     var1.entityWait = 0;
                  }
               } else {
                  var1.entityWait += (int)(var19 * 20.0);
               }

               if (var1.entityWait >= 400) {
                  var1.obstructed = 120;
               }

               if (var1.ctl.broken() && !var38) {
                  var1.dropped = true;
                  park(var1);
               } else {
                  boolean var33 = var1.ctl.reverse();
                  if (var33 != var1.gearReverse) {
                     var1.gearApi = IvfFleet.driveBotReverse(var5, var33);
                     var1.gearReverse = var33;
                  }

                  double var42 = var1.ctl.throttle();
                  double var36 = var1.ctl.brake();
                  if (var33 && !var1.gearApi) {
                     var36 = Math.max(var36, var42);
                     var42 = 0.0;
                  }

                  var1.parked = var1.ctl.parking();
                  IvfFleet.driveBot(var5, var42, var1.ctl.steer(), var36, var1.ctl.parking());
               }
            }
         } else {
            var1.held = true;
            var1.obstructed = 0;
            IvfFleet.driveBot(var5, 0.0, 0.0, 1.0, true);
         }
      }
   }

   private void halt(ConvoyColumn.Car var1, boolean var2) {
      if (this.blockedTicks == 0) {
         this.blockedTicks = 1;
         this.haltX = var1.vehicle.getX();
         this.haltZ = var1.vehicle.getZ();
         this.enemySeen = var2;
      }

      this.stopEscorts();
      this.contactTicks = 0;

      for (ConvoyColumn.Car var4 : this.cars) {
         if (!var4.dropped && !var4.vehicle.isRemoved()) {
            park(var4);
            var4.obstructed = 0;
            var4.entityWait = 0;
         }
      }

      this.resolveBots();
      if (!var2 && !this.scanEnemies() && !this.hitRecently(this.level.getGameTime())) {
         this.enterStanding();
      } else {
         this.enterFighting();
      }
   }

   private boolean hitRecently(long var1) {
      for (ConvoyColumn.Car var4 : this.cars) {
         if (!var4.vehicle.isRemoved() && ConvoyProtection.lastAttacker(var4.vehicle.getUUID(), var1) != null) {
            return true;
         }

         for (ConvoyBotEntity var6 : var4.bots) {
            if (var6.getLastHurtByMob() != null && var6.tickCount - var6.getLastHurtByMobTimestamp() < 60) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean enemyAtSlowCar() {
      double var1 = 100.0;

      for (ConvoyColumn.Car var4 : this.cars) {
         if (!var4.dropped && !var4.vehicle.isRemoved() && !escorting(var4) && !(Math.abs(var4.speed) >= 3.0)) {
            for (int var5 = 0; var5 < this.enemies.size(); var5++) {
               if (this.enemies.get(var5).distanceToSqr(var4.vehicle) <= var1) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private void hold(long var1) {
      this.blockedTicks++;
      this.phaseTicks++;
      if (var1 >= this.nextBrain) {
         this.nextBrain = var1 + 5L;
         boolean var3 = this.scanNow || (++this.brains & 1) == 0;
         this.scanNow = false;
         this.resolveBots();
         this.gunnery();
         if (this.phase != ConvoyColumn.Phase.STANDING) {
            for (ConvoyColumn.Car var5 : this.cars) {
               if (!var5.dropped && !var5.vehicle.isRemoved() && driverSeated(var5)) {
                  park(var5);
               }
            }
         }

         switch (this.phase) {
            case FIGHTING:
               if (var3) {
                  this.fight(var1);
               }
               break;
            case BOARDING:
               this.board(var3);
               break;
            case STANDING:
               this.stand(var3);
         }
      }
   }

   private void resolveBots() {
      for (ConvoyColumn.Car var2 : this.cars) {
         var2.bots.clear();

         for (UUID var4 : var2.botIds) {
            if (this.level.getEntity(var4) instanceof ConvoyBotEntity var5 && var5.isAlive()) {
               var2.bots.add(var5);
            }
         }
      }
   }

   private void enterFighting() {
      this.phase = ConvoyColumn.Phase.FIGHTING;
      this.phaseTicks = 0;
      this.noEnemyTicks = 0;
      this.contactTicks = 0;
      this.handled = true;
      this.scanNow = true;
      this.lastScan = this.level.getGameTime();
      this.nextBrain = 0L;
      ArrayList var1 = new ArrayList();
      int var2 = 0;
      int var3 = 0;
      int var4 = 0;
      int var5 = 0;
      int var6 = 0;

      for (ConvoyColumn.Car var8 : this.cars) {
         if (!var8.vehicle.isRemoved() && (!var8.dropped || this.guard)) {
            Entity var9 = var8.vehicle;
            boolean var10 = !this.guard && !var8.dropped;

            for (ConvoyBotEntity var12 : var8.bots) {
               if (var12.isGunner() && var12.getVehicle() == var9) {
                  var3++;
               } else if (var10 && var12.isDriver() && var12.getVehicle() == var9) {
                  var5++;
               } else {
                  if (var12.isPassenger()) {
                     IvfFleet.unseatBot(var9, var12);
                     if (var12.isPassenger()) {
                        var12.stopRiding();
                     }

                     if (var12.isPassenger()) {
                        var4++;
                     } else {
                        var2++;
                     }

                     ConvoyExits.place(this.level, var9, var12, var1);
                  } else {
                     var1.add(new double[]{var12.getX(), var12.getZ()});
                     var6++;
                  }

                  var12.setOut(true);
                  var12.setBoarding(false);
                  this.holdBot(var12, var9);
               }
            }
         }
      }

      if (!this.guard && var2 + var6 == 0) {
         this.resume();
      } else {
         if (!this.guard) {
            this.deployTeams();
         }

         LOG.info(
            "[Конвой {}] колонна встала (охрана ящика {}): вышло {}, остались стрелки у орудий {}, водители за рулём {}, не смогли выйти {}",
            this.convoyId,
            this.guard,
            var2,
            var3,
            var5,
            var4
         );
      }
   }

   private void deployTeams() {
      long var1 = this.level.getGameTime();

      for (ConvoyColumn.Car var4 : this.cars) {
         Entity var5 = var4.vehicle;
         if (!var5.isRemoved()) {
            List var6 = this.teamBuf;
            var6.clear();

            for (ConvoyBotEntity var8 : var4.bots) {
               if (var8.isOut() && !var8.isPassenger()) {
                  var6.add(var8);
               }
            }

            int var43 = var6.size();
            if (var43 != 0) {
               int var44 = Math.max(1, var43 / 2);
               double var9 = var4.init ? var4.theta : Math.toRadians(var5.getYRot() + 90.0);
               LivingEntity var11 = this.threatOf(var5, var1);
               double var12 = Double.NaN;
               double var14 = Double.MAX_VALUE;
               if (var11 != null) {
                  var12 = Math.atan2(var11.getZ() - var5.getZ(), var11.getX() - var5.getX());
                  var14 = Math.sqrt(var11.distanceToSqr(var5));
               }

               int var16 = var5.getUUID().hashCode();

               for (int var17 = 0; var17 < var44; var17++) {
                  double var18 = 8.0 + (var16 >>> var17 * 3 & 7) * 0.8571428571428571;
                  double var20;
                  if (!Double.isNaN(var12)) {
                     var20 = var12 + (var17 - (var44 - 1) * 0.5) * 0.7;
                     var18 = Math.min(var18, Math.max(4.0, var14 * 0.5));
                  } else {
                     int var22 = (var17 + var16 & 1) == 0 ? 1 : -1;
                     var20 = var9 + var22 * (1.05 + var17 / 2 * 0.75);
                  }

                  double var45 = Math.cos(var20);
                  double var24 = Math.sin(var20);
                  int var26 = var17 * 2;
                  int var27 = var17 == var44 - 1 ? var43 : var26 + 2;

                  for (int var28 = var26; var28 < var27; var28++) {
                     double var29 = (var28 - var26 - (var27 - var26 - 1) * 0.5) * 3.0;
                     double var31 = var18 - (var28 - var26 == 1 ? 1.0 : 0.0);
                     double var33 = var5.getX() + var45 * var31 - var24 * var29;
                     double var35 = var5.getZ() + var24 * var31 + var45 * var29;
                     int var37 = (int)Math.floor(var33);
                     int var38 = (int)Math.floor(var35);
                     LevelChunk var39 = this.level.getChunkSource().getChunkNow(var37 >> 4, var38 >> 4);
                     double var40 = var5.getY();
                     if (var39 == null) {
                        var33 = var5.getX();
                        var35 = var5.getZ();
                     } else {
                        int var42 = var39.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var37 & 15, var38 & 15) + 1;
                        if (Math.abs(var42 - var40) <= 4.0) {
                           var40 = var42;
                        }
                     }

                     ((ConvoyBotEntity)var6.get(var28)).hold(var33, var40, var35, 8.0);
                  }
               }
            }
         }
      }
   }

   private LivingEntity threatOf(Entity var1, long var2) {
      LivingEntity var4 = null;
      double var5 = Double.MAX_VALUE;

      for (int var7 = 0; var7 < this.enemies.size(); var7++) {
         LivingEntity var8 = this.enemies.get(var7);
         if (var8.isAlive()) {
            double var9 = var8.distanceToSqr(var1);
            if (var9 < var5) {
               var5 = var9;
               var4 = var8;
            }
         }
      }

      if (var4 != null) {
         return var4;
      } else {
         UUID var11 = ConvoyProtection.lastAttacker(var1.getUUID(), var2);
         return var11 != null && this.level.getEntity(var11) instanceof LivingEntity var12 && var12.isAlive() && var12.distanceToSqr(var1) < 22500.0 ? var12 : null;
      }
   }

   private static boolean anyAboard(ConvoyColumn.Car var0, Entity var1) {
      for (ConvoyBotEntity var3 : var0.bots) {
         if (var3.getVehicle() == var1) {
            return true;
         }
      }

      return false;
   }

   private void letOut(ConvoyColumn.Car var1, Entity var2) {
      ArrayList var3 = new ArrayList();

      for (ConvoyColumn.Car var5 : this.cars) {
         for (ConvoyBotEntity var7 : var5.bots) {
            if (var7.isOut() && !var7.isPassenger()) {
               var3.add(new double[]{var7.getX(), var7.getZ()});
            }
         }
      }

      int var8 = 0;
      int var9 = 0;

      for (ConvoyBotEntity var11 : var1.bots) {
         if (var11.getVehicle() == var2) {
            IvfFleet.unseatBot(var2, var11);
            if (var11.isPassenger()) {
               var11.stopRiding();
            }

            if (var11.isPassenger()) {
               var9++;
               continue;
            }

            var8++;
            ConvoyExits.place(this.level, var2, var11, var3);
         } else if (var11.isPassenger() || var11.isOut()) {
            continue;
         }

         var11.setOut(true);
         var11.setBoarding(false);
         this.holdBot(var11, var2);
      }

      if (var8 + var9 > 0) {
         LOG.info("[Конвой {}] машина не едет и не воюет, экипаж выходит: вышло {}, не смогли {}", this.convoyId, var8, var9);
      }
   }

   private void holdBot(ConvoyBotEntity var1, Entity var2) {
      if (!this.guard) {
         var1.hold(var2.getX(), var2.getY(), var2.getZ(), 25.0);
      } else {
         double var3 = var2.getX() - this.guardX;
         double var5 = var2.getZ() - this.guardZ;
         var1.hold(this.guardX, this.guardY, this.guardZ, Math.max(18.0, Math.sqrt(var3 * var3 + var5 * var5) + 12.0));
      }
   }

   public void guard(Vec3 var1) {
      this.guardX = var1.x;
      this.guardY = var1.y;
      this.guardZ = var1.z;
      this.guard = true;
      this.stopEscorts();
      this.resolveBots();
      this.enterFighting();
   }

   public boolean guarding() {
      return this.guard;
   }

   private void enterBoarding() {
      this.phase = ConvoyColumn.Phase.BOARDING;
      this.phaseTicks = 0;

      for (ConvoyColumn.Car var2 : this.cars) {
         if (!var2.dropped) {
            for (ConvoyBotEntity var4 : var2.bots) {
               if (var4.isOut()) {
                  var4.clearHold();
                  var4.setBoarding(true);
                  var4.setTarget(null);
                  var4.getNavigation().stop();
               }
            }
         }
      }
   }

   private void enterStanding() {
      this.phase = ConvoyColumn.Phase.STANDING;
      this.phaseTicks = 0;
      this.clearTicks = 0;
      this.scanNow = true;
      this.nextBrain = 0L;
   }

   private void resume() {
      long var1 = this.level.getGameTime();

      for (ConvoyColumn.Car var4 : this.cars) {
         if (!var4.dropped) {
            if (var4.esc != null && var4.esc.pending) {
               var4.esc.begin(ConvoyEscort.Mode.RETURN, var1);
               var4.esc.lon.reset(0.0);
               var4.esc.filter.reset(0.0);
               var4.esc.s = Double.NaN;
            } else {
               var4.ctl.resume();
            }

            var4.obstructed = 0;
            var4.entityWait = 0;
            var4.stillTicks = 0;
            var4.blockedTicks = 0;
            var4.ignoreEntities = 0;
            var4.nextStep = 0L;
         }
      }

      this.phase = ConvoyColumn.Phase.DRIVING;
      this.clearTicks = 0;
      this.contactTicks = 0;
   }

   private void fight(long var1) {
      boolean var3 = this.scanEnemies() | this.hitRecently(var1);
      long var4 = Math.max(1L, var1 - this.lastScan);
      this.lastScan = var1;
      LivingEntity var6 = null;
      ConvoyColumn.Car var7 = this.firstActive();
      if (var7 != null) {
         double var8 = 2025.0;

         for (int var10 = 0; var10 < this.enemies.size(); var10++) {
            LivingEntity var11 = this.enemies.get(var10);
            double var12 = var11.distanceToSqr(var7.vehicle);
            if (var12 < var8) {
               var8 = var12;
               var6 = var11;
            }
         }
      }

      int var14 = 0;

      for (ConvoyColumn.Car var15 : this.cars) {
         for (ConvoyBotEntity var17 : var15.bots) {
            if (var17.isOut()) {
               var14++;
               LivingEntity var13 = var17.getTarget();
               if (var6 != null && var17.distanceToSqr(var6) <= 4096.0) {
                  if (var13 != var6) {
                     var17.setTarget(var6);
                  }
               } else if (var13 == null || !var13.isAlive() || !this.enemyTest.test(var13)) {
                  var17.setTarget(this.nearestEnemy(var17));
               }
            }
         }
      }

      if (var14 == 0) {
         if (!this.guard) {
            this.enterBoarding();
         }
      } else {
         if (var3) {
            this.noEnemyTicks = 0;
         } else {
            this.noEnemyTicks += (int)var4;
         }

         if (this.noEnemyTicks >= reboardTicks() && !this.guard) {
            this.enterBoarding();
         }
      }
   }

   private static int reboardTicks() {
      try {
         return Math.max(20, FLPVConvoys.config().reboardSeconds * 20);
      } catch (Throwable var1) {
         return 400;
      }
   }

   private LivingEntity nearestEnemy(ConvoyBotEntity var1) {
      LivingEntity var2 = null;
      double var3 = 1936.0;

      for (int var5 = 0; var5 < this.enemies.size(); var5++) {
         LivingEntity var6 = this.enemies.get(var5);
         double var7 = var1.distanceToSqr(var6);
         if (var7 < var3) {
            var3 = var7;
            var2 = var6;
         }
      }

      return var2;
   }

   private void board(boolean var1) {
      if (!var1 || !this.scanEnemies() && !this.hitRecently(this.level.getGameTime())) {
         boolean var2 = this.phaseTicks >= 400;
         boolean var3 = true;

         for (ConvoyColumn.Car var5 : this.cars) {
            if (!var5.dropped && !var5.vehicle.isRemoved()) {
               for (ConvoyBotEntity var7 : var5.bots) {
                  if (var7.isDriver()) {
                     var3 &= this.boardOne(var5, var7, var2);
                  }
               }

               boolean var9 = driverSeated(var5) || !hasDriverBot(var5);

               for (ConvoyBotEntity var8 : var5.bots) {
                  if (!var8.isDriver()) {
                     if (!var9 && !var2) {
                        var3 = false;
                     } else {
                        var3 &= this.boardOne(var5, var8, var2);
                     }
                  }
               }
            }
         }

         if (var3 || this.phaseTicks >= 460) {
            this.enterStanding();
         }
      } else {
         this.enterFighting();
      }
   }

   private boolean boardOne(ConvoyColumn.Car var1, ConvoyBotEntity var2, boolean var3) {
      Entity var4 = var1.vehicle;
      if (var2.getVehicle() == var4) {
         var2.setOut(false);
         var2.setBoarding(false);
         return true;
      } else {
         if (var3 || var2.distanceToSqr(var4) <= 20.25) {
            int var5 = var2.seatIndex() >= 0 ? var2.seatIndex() : (var2.isDriver() ? 0 : 1);
            if (IvfFleet.seatBot(var4, var2, var5)) {
               var2.setOut(false);
               var2.setBoarding(false);
               var2.clearHold();
               return true;
            }
         }

         if (var2.getNavigation().isDone() || (this.brains + var2.getId()) % 6 == 0) {
            var2.getNavigation().moveTo(var4.getX(), var4.getY(), var4.getZ(), 1.25);
         }

         return false;
      }
   }

   private static boolean driverSeated(ConvoyColumn.Car var0) {
      for (ConvoyBotEntity var2 : var0.bots) {
         if (var2.isDriver() && var2.getVehicle() == var0.vehicle) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasDriverBot(ConvoyColumn.Car var0) {
      for (ConvoyBotEntity var2 : var0.bots) {
         if (var2.isDriver()) {
            return true;
         }
      }

      return false;
   }

   private void stand(boolean var1) {
      for (ConvoyColumn.Car var3 : this.cars) {
         if (!var3.dropped && !var3.vehicle.isRemoved() && driverSeated(var3)) {
            park(var3);
         }
      }

      if (var1) {
         if (!this.scanEnemies() && !this.hitRecently(this.level.getGameTime())) {
            boolean var5 = true;

            for (ConvoyColumn.Car var4 : this.cars) {
               if (!var4.dropped && !var4.vehicle.isRemoved()) {
                  this.sense(var4);
                  if (this.senseBlock <= 11.0 || this.senseEntity <= 13.0) {
                     var5 = false;
                     break;
                  }
               }
            }

            if (var5) {
               this.clearTicks += 10;
            } else {
               this.clearTicks = 0;
            }

            if (this.clearTicks >= 40) {
               this.resume();
            }
         } else {
            this.enterFighting();
         }
      }
   }

   private void sense(ConvoyColumn.Car var1) {
      this.senseBlock = 1.0E9;
      this.senseEntity = 1.0E9;
      double[] var2 = IvfFleet.driveInfo(var1.vehicle);
      if (var2 != null) {
         double var3 = Math.toRadians(var2[1] + 90.0);
         double var5 = Math.cos(var3);
         double var7 = Math.sin(var3);
         double var9 = var1.vehicle.getX();
         double var11 = var1.vehicle.getY();
         double var13 = var1.vehicle.getZ();
         this.senseBlock = this.castBlocks(var9, var11, var13, var5, var7, var1.length * 0.5, 14.0);
         this.senseEntity = this.nearestEntity(var1, var9, var11, var13, var5, var7, 12.0);
      }
   }

   private boolean scanEnemies() {
      this.enemies.clear();
      double var1 = Double.MAX_VALUE;
      double var3 = Double.MAX_VALUE;
      double var5 = Double.MAX_VALUE;
      double var7 = -Double.MAX_VALUE;
      double var9 = -Double.MAX_VALUE;
      double var11 = -Double.MAX_VALUE;
      boolean var13 = false;

      for (ConvoyColumn.Car var15 : this.cars) {
         boolean var16 = !var15.dropped && !var15.vehicle.isRemoved();
         if (var16) {
            var13 = true;
            double var17 = var15.vehicle.getX();
            double var19 = var15.vehicle.getY();
            double var21 = var15.vehicle.getZ();
            var1 = Math.min(var1, var17);
            var7 = Math.max(var7, var17);
            var3 = Math.min(var3, var19);
            var9 = Math.max(var9, var19);
            var5 = Math.min(var5, var21);
            var11 = Math.max(var11, var21);
         }

         for (ConvoyBotEntity var18 : var15.bots) {
            if (var18.isOut()) {
               var13 = true;
               var1 = Math.min(var1, var18.getX());
               var7 = Math.max(var7, var18.getX());
               var3 = Math.min(var3, var18.getY());
               var9 = Math.max(var9, var18.getY());
               var5 = Math.min(var5, var18.getZ());
               var11 = Math.max(var11, var18.getZ());
            }
         }
      }

      if (!var13) {
         return false;
      } else {
         AABB var23 = new AABB(var1 - 40.0, var3 - 12.0, var5 - 40.0, var7 + 40.0, var9 + 12.0, var11 + 40.0);
         this.enemies.addAll(this.level.getEntitiesOfClass(LivingEntity.class, var23, this.enemyTest));
         if (this.enemies.isEmpty()) {
            return false;
         } else {
            double var24 = 1600.0;

            for (int var26 = 0; var26 < this.enemies.size(); var26++) {
               LivingEntity var27 = this.enemies.get(var26);

               for (ConvoyColumn.Car var20 : this.cars) {
                  if (!var20.dropped && !var20.vehicle.isRemoved() && !escorting(var20) && var27.distanceToSqr(var20.vehicle) <= var24) {
                     return this.seenEnemy();
                  }

                  for (ConvoyBotEntity var22 : var20.bots) {
                     if (var22.isOut() && var27.distanceToSqr(var22) <= var24) {
                        return this.seenEnemy();
                     }
                  }
               }
            }

            return false;
         }
      }
   }

   private boolean seenEnemy() {
      this.enemySeen = true;
      return true;
   }

   private double lateralError(ConvoyColumn.Car var1, double var2, double var4) {
      double var6 = var1.ctl.s();
      if (Double.isNaN(var6)) {
         return 0.0;
      } else {
         double var8 = this.path.x(Math.min(this.path.length(), var6 + 1.0)) - this.path.x(Math.max(0.0, var6 - 1.0));
         double var10 = this.path.z(Math.min(this.path.length(), var6 + 1.0)) - this.path.z(Math.max(0.0, var6 - 1.0));
         double var12 = Math.hypot(var8, var10);
         return var12 < 1.0E-6 ? 0.0 : (var2 - this.path.x(var6)) * (-var10 / var12) + (var4 - this.path.z(var6)) * (var8 / var12);
      }
   }

   private void avoid(ConvoyColumn.Car var1, int var2, double var3, double var5, double var7, double var9, double var11, double var13, double var15) {
      double var17 = Math.max(14.0, Math.min(40.0, 10.0 + 2.2 * Math.abs(var13)));
      double var19 = Math.max(14.0, Math.min(46.0, 8.0 + 2.2 * Math.abs(var13)));
      double var21 = Math.max(12.0, Math.min(40.0, 8.0 + 1.8 * Math.abs(var13)));
      double var23 = var1.length * 0.5;
      double var25 = -var11;
      double var27 = var9;
      double var29 = this.lateralError(var1, var3, var7);
      if (var1.avoid != 0.0) {
         double var47 = var1.avoid - var29;
         double var49 = this.castBlocks(var3 + var25 * var47, var5, var7 + var9 * var47, var9, var11, var23, var19);
         double var50 = this.nearestEntity(var1, var3 + var25 * var47, var5, var7 + var9 * var47, var9, var11, var21);
         if (Math.min(var49, var50) < Math.min(var17 * 0.5, 9.0)) {
            var1.avoid = 0.0;
            var1.avoidSide = -var1.avoidSide;
            var1.clearRun = 0.0;
            var1.blockDist = this.castBlocks(var3, var5, var7, var9, var11, var23, var19);
            var1.entityDist = this.nearestEntity(var1, var3, var5, var7, var9, var11, var21);
         } else {
            var1.blockDist = var49;
            var1.entityDist = var50;
            double var51 = -var29;
            double var52 = this.castBlocks(var3 + var25 * var51, var5, var7 + var9 * var51, var9, var11, var23, var19);
            double var53 = this.nearestEntity(var1, var3 + var25 * var51, var5, var7 + var9 * var51, var9, var11, var21);
            if (Math.min(var52, var53) >= var17) {
               var1.clearRun = var1.clearRun + Math.max(0.0, var13) * var15 * 3.0;
               if (var1.clearRun > var1.length + 6.0) {
                  var1.avoid = 0.0;
                  var1.clearRun = 0.0;
                  var1.blockDist = var52;
                  var1.entityDist = var53;
               }
            } else {
               var1.clearRun = 0.0;
            }
         }
      } else if (!(var1.blockDist >= var17) || !(var1.entityDist >= var17 - 4.0)) {
         int var31 = var1.avoidSide;
         if (var31 == 0) {
            for (int var32 = var2 - 1; var32 >= 0; var32--) {
               if (!this.cars.get(var32).dropped) {
                  var31 = this.cars.get(var32).avoidSide;
                  break;
               }
            }
         }

         if (var31 == 0) {
            var31 = 1;
         }

         for (double var35 : AVOID_OFFSETS) {
            for (int var37 = 0; var37 < 2; var37++) {
               int var38 = var37 == 0 ? var31 : -var31;
               double var39 = var35 * var38;
               double var41 = var39 - var29;
               if (this.groundAhead(var3 + var25 * var41, var5, var7 + var27 * var41, var9, var11, var23 + 6.0)) {
                  double var43 = this.castBlocks(var3 + var25 * var41, var5, var7 + var27 * var41, var9, var11, var23, var19);
                  double var45 = this.nearestEntity(var1, var3 + var25 * var41, var5, var7 + var27 * var41, var9, var11, var21);
                  if (Math.min(var43, var45) >= var17) {
                     LOG.debug(
                        "[Конвой {}] препятствие впереди ({} м блок, {} м объект): объезд на {} м",
                        this.convoyId,
                        (int)Math.min(1000.0, var1.blockDist),
                        (int)Math.min(1000.0, var1.entityDist),
                        var39
                     );
                     var1.avoid = var39;
                     var1.avoidSide = var38;
                     var1.clearRun = 0.0;
                     var1.blockDist = var43;
                     var1.entityDist = var45;
                     return;
                  }
               }
            }
         }
      }
   }

   private boolean groundAhead(double var1, double var3, double var5, double var7, double var9, double var11) {
      for (int var13 = 0; var13 < 2; var13++) {
         double var14 = var11 + 6.0 * var13;
         double var16 = var1 + var7 * var14;
         double var18 = var5 + var9 * var14;
         if (!this.loaded(var16, var18)) {
            return false;
         }

         boolean var20 = false;

         for (int var21 = 0; var21 < 3 && !var20; var21++) {
            BlockPos var22 = BlockPos.containing(var16, var3 - 0.05 - var21, var18);
            BlockState var23 = this.level.getBlockState(var22);
            if (!var23.getFluidState().isEmpty()) {
               return false;
            }

            var20 = !var23.getCollisionShape(this.level, var22).isEmpty();
         }

         if (!var20) {
            return false;
         }
      }

      return true;
   }

   private static boolean escorting(ConvoyColumn.Car var0) {
      return var0.esc != null && var0.esc.mode != ConvoyEscort.Mode.NONE;
   }

   public boolean escorting() {
      for (ConvoyColumn.Car var2 : this.cars) {
         if (!var2.dropped && escorting(var2)) {
            return true;
         }
      }

      return false;
   }

   public int escortCount() {
      int var1 = 0;

      for (ConvoyColumn.Car var3 : this.cars) {
         if (!var3.dropped && escorting(var3)) {
            var1++;
         }
      }

      return var1;
   }

   public String escortMode(Entity var1) {
      for (ConvoyColumn.Car var3 : this.cars) {
         if (var3.vehicle == var1) {
            return var3.esc == null ? "NONE" : var3.esc.mode.name();
         }
      }

      return "NONE";
   }

   public String escortDebug(Entity var1) {
      for (ConvoyColumn.Car var3 : this.cars) {
         if (var3.vehicle == var1) {
            ConvoyEscort var4 = var3.esc;
            if (var4 == null) {
               return "no escort state";
            }

            return String.format(
               Locale.ROOT,
               "%s aim=(%.0f,%.0f) block=%.1f groundBad=%b phi=%.2f ring=%.0f k=%.2f still=%.1f cmd=%.1f thr=%.2f brk=%.2f body=%.1f",
               var4.mode,
               var4.tx - var3.vehicle.getX(),
               var4.tz - var3.vehicle.getZ(),
               var4.blockDist,
               var4.groundBad,
               var4.phi,
               var4.radius,
               var4.speedK,
               var4.stillT,
               var4.lon.command(),
               var4.lon.throttle(),
               var4.lon.brake(),
               this.bodySpeed
            );
         }
      }

      return "no such vehicle";
   }

   private void stopEscorts() {
      for (ConvoyColumn.Car var2 : this.cars) {
         if (escorting(var2)) {
            var2.esc.mode = ConvoyEscort.Mode.NONE;
            var2.esc.pending = true;
            if (!var2.dropped && !var2.vehicle.isRemoved()) {
               park(var2);
            }
         }
      }
   }

   private void releaseEscorts(long var1) {
      for (ConvoyColumn.Car var4 : this.cars) {
         if (escorting(var4) && !var4.vehicle.isRemoved()) {
            this.rejoinLine(var4, var1, var4.vehicle.getX(), var4.vehicle.getZ(), var4.speed, false);
         }
      }
   }

   private void rejoinLine(ConvoyColumn.Car var1, long var2, double var4, double var6, double var8, boolean var10) {
      ConvoyEscort var11 = var1.esc;
      var11.mode = ConvoyEscort.Mode.NONE;
      var11.cooldownUntil = var2 + 200L;
      var1.ctl.rejoin(var4, var6, var8, var11.filter.value());
      var1.obstructed = 0;
      var1.stillTicks = 0;
      var1.blockedTicks = 0;
      var1.ignoreEntities = 0;
      var1.avoid = 0.0;
      var1.nextStep = 0L;
      if (var10 && !this.rejoinQueue.contains(var1)) {
         this.rejoinQueue.add(var1);
      }
   }

   private static void toReturn(ConvoyColumn.Car var0, long var1) {
      if (var0.esc.mode != ConvoyEscort.Mode.RETURN) {
         var0.esc.begin(ConvoyEscort.Mode.RETURN, var1);
         var0.esc.s = Double.NaN;
      }
   }

   private void refreshBody(long var1) {
      if (this.bodyAt != var1) {
         this.bodyAt = var1;
         double var3 = 0.0;
         double var5 = 0.0;
         double var7 = Double.MAX_VALUE;
         int var9 = 0;
         boolean var10 = true;
         this.tailS = Double.NaN;
         this.tailLen = 5.5;

         for (int var11 = 0; var11 < this.cars.size(); var11++) {
            ConvoyColumn.Car var12 = this.cars.get(var11);
            if (!var12.dropped && !var12.vehicle.isRemoved() && !escorting(var12)) {
               var3 += var12.vehicle.getX();
               var5 += var12.vehicle.getZ();
               var9++;
               if (var10) {
                  this.bodySpeed = Math.max(0.0, var12.speed);
                  this.bodyTheta = var12.theta;
                  var10 = false;
               }

               double var13 = var12.ctl.s();
               if (!Double.isNaN(var13) && var13 < var7) {
                  var7 = var13;
                  this.tailS = var13;
                  this.tailLen = var12.length;
                  this.tailX = var12.vehicle.getX();
                  this.tailZ = var12.vehicle.getZ();
               }
            }
         }

         if (var9 > 0) {
            this.cenX = var3 / var9;
            this.cenZ = var5 / var9;
            if (Double.isNaN(this.tailS)) {
               this.tailX = this.cenX;
               this.tailZ = this.cenZ;
            }
         }
      }
   }

   private boolean escortEligible(ConvoyColumn.Car var1, long var2) {
      return this.phase == ConvoyColumn.Phase.DRIVING
         && var1.armed
         && var1.init
         && !var1.held
         && !var1.ctl.finished()
         && !var1.ctl.broken()
         && var1.ctl.mode() == CarController.Mode.DRIVE
         && var1.avoid == 0.0
         && (var1.esc == null || var2 >= var1.esc.cooldownUntil);
   }

   private void escortScan(long var1) {
      if (this.tickCount % 10L == 5L) {
         FLPVConvoys.Config var3 = FLPVConvoys.config();
         boolean var4 = var3.escortEnabled && IvfFleet.canFireBot() && this.phase == ConvoyColumn.Phase.DRIVING;
         int var5 = 0;
         int var6 = 0;
         double var7 = Double.MAX_VALUE;
         double var9 = Double.MAX_VALUE;
         double var11 = Double.MAX_VALUE;
         double var13 = -Double.MAX_VALUE;
         double var15 = -Double.MAX_VALUE;
         double var17 = -Double.MAX_VALUE;

         for (int var19 = 1; var19 < this.cars.size(); var19++) {
            ConvoyColumn.Car var20 = this.cars.get(var19);
            if (!var20.dropped && !var20.vehicle.isRemoved()) {
               boolean var21 = escorting(var20);
               if (var21) {
                  var5++;
               } else {
                  if (!var4 || !var20.armed || !this.escortEligible(var20, var1)) {
                     continue;
                  }

                  var6++;
               }

               var7 = Math.min(var7, var20.vehicle.getX());
               var13 = Math.max(var13, var20.vehicle.getX());
               var9 = Math.min(var9, var20.vehicle.getY());
               var15 = Math.max(var15, var20.vehicle.getY());
               var11 = Math.min(var11, var20.vehicle.getZ());
               var17 = Math.max(var17, var20.vehicle.getZ());
            }
         }

         if (var5 != 0 || var6 != 0) {
            double var32 = var3.escortDetectRadius;
            double var33 = var32 + 15.0;
            this.escEnemies.clear();
            if (this.playerClose(var32 + 60.0)) {
               AABB var23 = new AABB(var7 - var33, var9 - 40.0, var11 - var33, var13 + var33, var15 + 40.0, var17 + var33);
               this.escEnemies.addAll(this.level.getEntitiesOfClass(LivingEntity.class, var23, this.enemyTest));
            }

            int var34 = Math.max(10, (int)(var3.escortJinkSeconds * 20.0));
            long var24 = Math.max(1L, (long)var3.escortLoseSeconds) * 20L;

            for (int var26 = 1; var26 < this.cars.size(); var26++) {
               ConvoyColumn.Car var27 = this.cars.get(var26);
               if (!var27.dropped && !var27.vehicle.isRemoved()) {
                  boolean var28 = escorting(var27);
                  if (!var28 || var4 && var27.armed) {
                     if (var28 || var4 && var5 < 4 && var27.armed && this.escortEligible(var27, var1)) {
                        LivingEntity var29 = this.visibleEnemy(var27, var28 ? var33 : var32);
                        if (var29 != null && !var28) {
                           if (var27.esc == null) {
                              var27.esc = new ConvoyEscort(var27.vehicle.getUUID().getLeastSignificantBits());
                           }

                           ConvoyEscort var30 = var27.esc;
                           var30.begin(ConvoyEscort.Mode.COMBAT, var1);
                           var30.lon.reset(Math.max(0.0, var27.speed));
                           var30.filter.reset(var27.ctl.steer());
                           var30.s = Double.NaN;
                           var30.ex = var29.getX();
                           var30.ez = var29.getZ();
                           var30.haveEnemy = true;
                           this.refreshBody(var1);
                           var30.reroll(var1, var34, var3.escortOrbitMin, var3.escortOrbitMax, this.cenX, this.cenZ, this.bodyTheta);
                           var27.obstructed = 0;
                           var5++;
                           var28 = true;
                           LOG.debug("[Конвой {}] вооружённая машина {} видит врага и выходит из строя", this.convoyId, var27.vehicle.getId());
                        }

                        if (var28) {
                           ConvoyEscort var35 = var27.esc;
                           if (var29 != null) {
                              var35.seenAt = var1;
                              var35.ex = var29.getX();
                              var35.ez = var29.getZ();
                              var35.haveEnemy = true;
                           }

                           boolean var31 = IvfFleet.weaponReloading(var27.vehicle);
                           switch (var35.mode) {
                              case COMBAT:
                                 if (var31 && var35.haveEnemy) {
                                    var35.begin(ConvoyEscort.Mode.RETREAT, var1);
                                    var35.reloadSince = var1;
                                    var35.jinkAt = 0L;
                                 } else if (var1 - var35.seenAt > var24) {
                                    toReturn(var27, var1);
                                 }
                                 break;
                              case RETREAT:
                                 var35.seenAt = var1;
                                 if (!var31 && var1 - var35.reloadSince >= 20L) {
                                    var35.begin(ConvoyEscort.Mode.COMBAT, var1);
                                    var35.jinkAt = 0L;
                                 } else if (var1 - var35.reloadSince > 600L) {
                                    var35.cooldownUntil = var1 + 1200L;
                                    toReturn(var27, var1);
                                 }
                                 break;
                              default:
                                 if (var29 != null && var1 >= var35.cooldownUntil && !var31) {
                                    var35.begin(ConvoyEscort.Mode.COMBAT, var1);
                                    var35.jinkAt = 0L;
                                 }
                           }
                        }
                     }
                  } else {
                     toReturn(var27, var1);
                  }
               }
            }
         }
      }
   }

   private LivingEntity visibleEnemy(ConvoyColumn.Car var1, double var2) {
      LivingEntity var4 = null;
      double var5 = var2 * var2;
      Vec3 var7 = null;

      for (int var8 = 0; var8 < this.escEnemies.size(); var8++) {
         LivingEntity var9 = this.escEnemies.get(var8);
         if (var9.isAlive()) {
            double var10 = var9.distanceToSqr(var1.vehicle);
            if (!(var10 >= var5)) {
               if (var7 == null) {
                  var7 = var1.gunner != null ? var1.gunner.getEyePosition() : var1.vehicle.position().add(0.0, 2.0, 0.0);
               }

               Vec3 var12 = var9.getEyePosition();
               if (ConvoyLineOfFire.blocksClear(this.level, (Entity)(var1.gunner != null ? var1.gunner : var1.vehicle), var7, var12)
                  && !ConvoyLineOfFire.vehicleOnRay(this.level, var7, var12, var1.vehicle, var9.getRootVehicle())) {
                  var4 = var9;
                  var5 = var10;
               }
            }
         }
      }

      return var4;
   }

   private boolean aimReturn(ConvoyColumn.Car var1, long var2, double var4, double var6, double var8) {
      ConvoyEscort var10 = var1.esc;
      double var11 = var10.s;
      var10.s = Double.isNaN(var11) ? this.path.project(var4, var6, Double.NaN, 0.0, 0.0) : this.path.project(var4, var6, var11, 15.0, 40.0);
      if (this.path.lastDistance() > 25.0 && !Double.isNaN(var11)) {
         var10.s = this.path.project(var4, var6, Double.NaN, 0.0, 0.0);
      }

      double var13 = this.path.lastDistance();
      double var15 = Double.isNaN(this.tailS) ? var10.s : Math.max(0.0, this.tailS - (this.tailLen * 0.5 + var1.length * 0.5 + 7.0 + 4.0));
      if ((!(Math.abs(var10.s - var15) < 10.0) || !(var13 < 8.0)) && var2 - var10.modeAt <= 900L) {
         var10.tx = this.path.x(var15);
         var10.tz = this.path.z(var15);
         return true;
      } else {
         this.rejoinLine(var1, var2, var4, var6, var8, true);
         return false;
      }
   }

   private void escortStep(ConvoyColumn.Car var1, long var2, double var4, double var6, double var8, double var10, double var12) {
      ConvoyEscort var14 = var1.esc;
      Entity var15 = var1.vehicle;
      FLPVConvoys.Config var16 = FLPVConvoys.config();
      double var17 = Math.cos(var8);
      double var19 = Math.sin(var8);
      this.refreshBody(var2);
      double var21 = var1.ctl.cruise() * 1.25;
      if (var1.vMax > 1.0) {
         var21 = Math.max(var21, Math.min(var1.vMax * 0.8, var1.ctl.cruise() * 1.6));
      }

      var21 = Math.max(6.0, var21);
      int var23 = Math.max(10, (int)(var16.escortJinkSeconds * 20.0));
      switch (var14.mode) {
         case COMBAT:
            var14.aimCombat(var2, var4, var6, this.cenX, this.cenZ, this.bodyTheta, var23, var16.escortOrbitMin, var16.escortOrbitMax);
            break;
         case RETREAT:
            var14.aimRetreat(
               var2,
               var4,
               var6,
               this.cenX,
               this.cenZ,
               this.tailX,
               this.tailZ,
               this.bodyTheta,
               Math.min(var16.escortOrbitMax, var16.escortOrbitMin + var16.escortRetreatExtra),
               var23
            );
            break;
         default:
            if (!this.aimReturn(var1, var2, var4, var6, var10)) {
               return;
            }
      }

      double var24 = var14.tx - var4;
      double var26 = var14.tz - var6;
      double var28 = Math.hypot(var24, var26);
      double var30 = Math.cos(this.bodyTheta);
      double var32 = Math.sin(this.bodyTheta);
      double var34 = 0.45 + 0.3 * var14.speedK;
      double var36 = Math.max(2.0, var21 - this.bodySpeed);
      double var38 = var14.mode == ConvoyEscort.Mode.RETURN ? Math.max(2.0, this.bodySpeed - 3.0) : Math.max(2.0, 0.4 * this.bodySpeed);
      double var40 = var24 * var30 + var26 * var32;
      double var42 = var40 >= 0.0 ? Math.sqrt(6.0 * var40) : Math.sqrt(2.0 * -var40);
      double var44 = Math.max(-Math.min(var38, var42), Math.min(Math.min(var36, var42), var34 * var40));
      double var46 = Math.max(-7.0, Math.min(7.0, var34 * (-var24 * var32 + var26 * var30)));
      double var48 = var30 * (this.bodySpeed + var44) - var32 * var46;
      double var50 = var32 * (this.bodySpeed + var44) + var30 * var46;
      double var52 = Math.hypot(var48, var50);
      double var54 = var52 > 0.5 ? var48 / var52 : var17;
      double var56 = var52 > 0.5 ? var50 / var52 : var19;
      double var58 = var1.length * 0.5;
      if (var1.steps % 3 == 1) {
         double var60 = Math.max(14.0, Math.min(40.0, 8.0 + 2.2 * Math.abs(var10)));
         var14.blockDist = this.castBlocks(var4, var15.getY(), var6, var17, var19, var58, var60);
         var14.groundBad = !this.groundAhead(var4, var15.getY(), var6, var17, var19, var58 + 3.0 + 0.5 * Math.abs(var10));
      }

      boolean var92 = var14.blockDist < 11.0 || var14.groundBad;
      double var61 = var1.wheelbase * 0.5;
      double var63 = var4 - var17 * var61;
      double var65 = var6 - var19 * var61;
      double var67;
      double var69;
      if (var92) {
         if (var2 >= var14.avoidUntil) {
            var14.jinkAt = 0L;
            var14.avoidUntil = var2 + 40L;
         }

         double var71 = var24 * -var19 + var26 * var17 >= 0.0 ? 1.0 : -1.0;
         var67 = var4 + (-var19 * var71 * 0.9 + var17 * 0.2) * 10.0;
         var69 = var6 + (var17 * var71 * 0.9 + var19 * 0.2) * 10.0;
      } else {
         double var93 = Math.max(8.0, Math.min(30.0, 6.0 + 0.8 * Math.abs(var10)));
         var67 = var4 + var54 * var93;
         var69 = var6 + var56 * var93;
         if (var14.mode != ConvoyEscort.Mode.RETURN) {
            double var73 = 0.0;
            double var75 = 0.0;

            for (int var77 = 0; var77 < this.cars.size(); var77++) {
               ConvoyColumn.Car var78 = this.cars.get(var77);
               if (var78 != var1 && !var78.dropped && !var78.vehicle.isRemoved()) {
                  double var79 = var4 - var78.vehicle.getX();
                  double var81 = var6 - var78.vehicle.getZ();
                  double var83 = Math.hypot(var79, var81);
                  if (!(var83 >= 10.0) && !(var83 < 0.1)) {
                     double var85 = (10.0 - var83) / 10.0 * var93 * 0.8 / var83;
                     var73 += var79 * var85;
                     var75 += var81 * var85;
                  }
               }
            }

            double var98 = Math.hypot(var73, var75);
            if (var98 > var93 * 0.9) {
               var73 *= var93 * 0.9 / var98;
               var75 *= var93 * 0.9 / var98;
            }

            var67 += var73;
            var69 += var75;
         }
      }

      double var94 = PurePursuit.wheelAngle(var63, var65, var8, var67, var69, var1.wheelbase);
      double var95 = Math.max(-1.0, Math.min(1.0, var94 / var1.maxWheel));
      double var97 = Math.max(0.4, 1.0 - Math.abs(var10) / 32.0);
      var95 = Math.max(-var97, Math.min(var97, var95));
      double var99 = var14.filter.step(var95, var10, var12, 2.6, 1.5, 18.0);
      double var100 = Math.max(8.0, Math.hypot(var54 * 20.0, var56 * 20.0));
      double var101 = PurePursuit.bearing(var63, var65, var8, var4 + var54 * var100, var6 + var56 * var100);
      double var102 = Math.abs(2.0 * Math.sin(var101)) / var100;
      double var103 = var14.mode == ConvoyEscort.Mode.COMBAT
         ? Math.max(5.0, 0.7 * this.bodySpeed)
         : (var14.mode == ConvoyEscort.Mode.RETREAT ? Math.max(5.0, 0.75 * this.bodySpeed) : 3.0);
      double var87 = Math.max(var103, Math.min(Math.min(var21, var52), ConvoyEscort.turnSpeed(var102)));
      double var89 = Math.abs(var101);
      if (var89 > 1.2) {
         var87 = Math.min(var87, Math.max(3.5, var21 * Math.cos(Math.min(var89, 1.4))));
      }

      if (var92) {
         var87 = Math.min(var87, 3.0);
      }

      var14.lon.limitLead(var10, 3.0);
      var14.lon.update(var87, var10, var12, var1.vMax);
      if (Double.isNaN(var14.anchorX)) {
         var14.anchorX = var4;
         var14.anchorZ = var6;
      }

      if (Math.hypot(var4 - var14.anchorX, var6 - var14.anchorZ) > 1.5) {
         var14.anchorX = var4;
         var14.anchorZ = var6;
         var14.stillT = 0.0;
      } else if (var87 > 2.0) {
         var14.stillT += var12;
      }

      if (var14.stillT > 4.0) {
         if (var14.mode == ConvoyEscort.Mode.RETURN) {
            this.rejoinLine(var1, var2, var4, var6, var10, true);
         } else {
            var14.cooldownUntil = var2 + 300L;
            var14.begin(ConvoyEscort.Mode.RETURN, var2);
            var14.s = Double.NaN;
         }
      } else {
         if (var1.gearReverse) {
            var1.gearApi = IvfFleet.driveBotReverse(var15, false);
            var1.gearReverse = false;
         }

         var1.obstructed = 0;
         var1.stillTicks = 0;
         var1.parked = false;
         IvfFleet.driveBot(var15, var14.lon.throttle(), var99, var14.lon.brake(), false);
      }
   }

   private boolean loaded(double var1, double var3) {
      return this.level.getChunkSource().getChunkNow((int)Math.floor(var1) >> 4, (int)Math.floor(var3) >> 4) != null;
   }

   private double castBlocks(double var1, double var3, double var5, double var7, double var9, double var11, double var13) {
      double var15 = -var9;
      double var17 = var7;
      double var19 = 1.0E9;
      this.reading.reset();

      for (byte var21 = -1; var21 <= 1; var21 += 2) {
         double var22 = var1 + var7 * var11 + var15 * 1.1 * var21;
         double var24 = var5 + var9 * var11 + var17 * 1.1 * var21;
         boolean var26 = true;

         for (double var27 = 0.0; var27 <= var13 + 0.01; var27 += 6.0) {
            if (!this.loaded(var22 + var7 * Math.min(var27, var13), var24 + var9 * Math.min(var27, var13))) {
               var26 = false;
               break;
            }
         }

         if (var26) {
            var19 = Math.min(var19, LedgeSensor.scan(this.ground.at(this.level, var22, var24, var7, var9, var13), var3, var13, this.reading));
         }
      }

      this.seenLedge = this.reading.ledge;
      this.seenLedgeRise = this.reading.rise;
      return var19;
   }

   private double nearestEntity(ConvoyColumn.Car var1, double var2, double var4, double var6, double var8, double var10, double var12) {
      double var14 = var1.length * 0.5;
      double var16 = var2 + var8 * (var14 + var12 * 0.5);
      double var18 = var6 + var10 * (var14 + var12 * 0.5);
      double var20 = Math.abs(var8) * var12 * 0.5 + 2.6;
      double var22 = Math.abs(var10) * var12 * 0.5 + 2.6;
      AABB var24 = new AABB(var16 - var20, var4 - 1.0, var18 - var22, var16 + var20, var4 + 3.0, var18 + var22);
      double var25 = 1.0E9;

      for (Entity var28 : this.level.getEntities((Entity)null, var24, ConvoyColumn::obstacle)) {
         if (!this.inColumn(var28)) {
            double var29 = var28.getX() - var2;
            double var31 = var28.getZ() - var6;
            double var33 = var29 * var8 + var31 * var10 - var14;
            double var35 = Math.abs(-var29 * var10 + var31 * var8);
            double var37 = var28.getBbWidth() * 0.5;
            if (!(var33 < -var37) && !(var33 - var37 > var12) && !(var35 > var37 + 1.1 + 0.4)) {
               var25 = Math.min(var25, Math.max(0.0, var33 - var37));
            }
         }
      }

      return var25;
   }

   private static boolean obstacle(Entity var0) {
      if (var0.isRemoved() || var0.isSpectator() || var0.isPassenger()) {
         return false;
      } else if (!(var0 instanceof ItemEntity) && !(var0 instanceof Projectile)) {
         return var0 instanceof LivingEntity ? var0.isAlive() : var0.getBbWidth() > 1.2F;
      } else {
         return false;
      }
   }

   private boolean inColumn(Entity var1) {
      for (ConvoyColumn.Car var3 : this.cars) {
         if (var3.vehicle == var1 && !var3.dropped) {
            return true;
         }
      }

      return false;
   }

   private static final class Car {
      Entity vehicle;
      final CarController ctl;
      double length = 5.5;
      double speed;
      double theta;
      long nextStep;
      long lastStep;
      double nearSq = 0.0;
      int steps;
      int stillTicks;
      int blockedTicks;
      int ignoreEntities;
      int infoFails;
      int obstructed;
      int entityWait;
      double blockDist = 1.0E9;
      double entityDist = 1.0E9;
      double rearDist = 1.0E9;
      double ledgeDist = 1.0E9;
      double ledgeRise;
      boolean dropped;
      boolean parked;
      boolean gearReverse;
      boolean gearApi = true;
      boolean init;
      boolean held;
      double avoid;
      double clearRun;
      int avoidSide;
      ConvoyEscort esc;
      ConvoyBotEntity gunner;
      boolean armed;
      double wheelbase = 3.2;
      double maxWheel = 0.55;
      double vMax;
      CarController.Mode lastMode = CarController.Mode.DRIVE;
      final List<UUID> botIds = new ArrayList<>();
      final List<ConvoyBotEntity> bots = new ArrayList<>();

      Car(Entity var1, SplinePath var2) {
         this.vehicle = var1;
         this.ctl = new CarController(var2);
      }
   }

   public static enum Phase {
      DRIVING,
      FIGHTING,
      BOARDING,
      STANDING;
   }

   public static enum Status {
      RUNNING,
      FINISHED,
      BROKEN;
   }
}
