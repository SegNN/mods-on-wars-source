package com.flpv.inbound.strike;

import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.entity.Launcher;
import com.flpv.inbound.entity.LauncherEntity;
import com.flpv.inbound.entity.LauncherMount;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.guidance.Autopilot;
import com.flpv.inbound.guidance.Ballistics;
import com.flpv.inbound.guidance.FlightController;
import com.flpv.inbound.registry.ModEntities;
import com.flpv.inbound.util.Local;
import com.flpv.inbound.util.Terrain;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;

public final class LaunchSite {
   public static final double REUSE_RADIUS = 96.0;
   public static final int MAX_PER_OWNER = 3;
   private static final double CLEARANCE = 9.0;
   public static final double PLACE_AREA = 96.0;
   static final int PLACE_STEP = 2;
   public static final double PLACE_REUSE = 40.0;
   private static final double[][] CANDIDATES = new double[][]{
      {18.0, 11.0},
      {18.0, -11.0},
      {24.0, 0.0},
      {13.0, 17.0},
      {13.0, -17.0},
      {30.0, 13.0},
      {30.0, -13.0},
      {4.0, 22.0},
      {4.0, -22.0},
      {38.0, 0.0},
      {24.0, 24.0},
      {24.0, -24.0}
   };
   private static final int[][] AREA = area(96.0, 2);
   public static final double PLACE_REACH = 105.0;
   private static final float[] TURNS = new float[]{30.0F, -30.0F, 60.0F, -60.0F, 90.0F, -90.0F, 120.0F, -120.0F, 150.0F, -150.0F, 180.0F};
   private static final int ARC_STEP = 2;
   private static final double NEAR_AIM = 8.0;
   private static final double HULL = 1.0;
   static final int READS_PER_CELL = 8;
   static final int BLOCK_READS = 4;

   private LaunchSite() {
   }

   @Nullable
   public static LauncherEntity existing(ServerLevel var0, LaunchSite.Post var1, WeaponType var2, Predicate<LauncherEntity> var3) {
      double var4 = var1.ordered() ? 105.0 : 96.0;
      double var6 = var1.ordered() ? var0.getHeight() : 64.0;
      AABB var8 = new AABB(var1.center(), var1.center()).inflate(var4, var6, var4);
      return var0.getEntitiesOfClass(
            LauncherEntity.class,
            var8,
            var2x -> var2x.isAlive() && var2x.weapon() == var2 && Objects.equals(var1.owner(), var2x.ownerId()) && serves(var2x, var1)
         )
         .stream()
         .sorted(Comparator.comparingDouble(var1x -> var1x.distanceToSqr(var1.center())))
         .filter(var3)
         .findFirst()
         .orElse((LauncherEntity)null);
   }

   private static boolean serves(LauncherEntity var0, LaunchSite.Post var1) {
      if (!var1.ordered()) {
         return true;
      } else {
         Vec3 var2 = var0.mark();
         return var2 != null ? horizontal(var2, var1.center()) < 9.0 : horizontal(var0.position(), var1.center()) <= 40.0;
      }
   }

   @Nullable
   public static LaunchSite.Pick findClear(
      ServerLevel var0, LaunchSite.Post var1, WeaponType var2, Vec3 var3, Function<Vec3, float[]> var4, float var5, LaunchSite.Budget var6
   ) {
      if (var1.ordered()) {
         LaunchSite.Pick[] var15 = new LaunchSite.Pick[1];
         nearest(LaunchSite.Ground.of(var0), Mth.floor(var1.center().x), Mth.floor(var1.center().z), var6, var7 -> {
            if (taken(var0, var7)) {
               return false;
            } else {
               var15[0] = pickOn(var0, var7, var2, (float[])var4.apply(var7), var3, var5, var6);
               return var15[0] != null;
            }
         });
         return var15[0];
      } else {
         for (double[] var10 : CANDIDATES) {
            Vec3 var11 = Local.offset(var1.yaw(), 0.0F, var10[1], 0.0, -var10[0]);
            Vec3 var12 = var1.center().add(var11);
            Vec3 var13 = check(var0, Mth.floor(var12.x), Mth.floor(var12.z));
            if (var13 != null && !taken(var0, var13)) {
               LaunchSite.Pick var14 = pickOn(var0, var13, var2, (float[])var4.apply(var13), var3, var5, var6);
               if (var14 != null) {
                  return var14;
               }

               if (var6.out()) {
                  return null;
               }
            }
         }

         return null;
      }
   }

   @Nullable
   public static LaunchSite.Pick pickOn(ServerLevel var0, Vec3 var1, WeaponType var2, float[] var3, Vec3 var4, float var5) {
      return pickOn(var0, var1, var2, var3, var4, var5, new LaunchSite.Budget());
   }

   @Nullable
   public static LaunchSite.Pick pickOn(ServerLevel var0, Vec3 var1, WeaponType var2, float[] var3, Vec3 var4, float var5, LaunchSite.Budget var6) {
      return pickOn(var0, LauncherMount.TRAILER, var1, var2, var3, var4, var5, var6);
   }

   @Nullable
   public static LaunchSite.Pick pickOn(
      ServerLevel var0, LauncherMount var1, Vec3 var2, WeaponType var3, float[] var4, Vec3 var5, float var6, LaunchSite.Budget var7
   ) {
      float var8 = FlightController.anglesTo(var2, var5)[0];

      for (int var9 = 0; var9 < var4.length; var9++) {
         if (clearAhead(var0, var1, var2, var4[var9], var3, var5, var7)) {
            return new LaunchSite.Pick(var2, var4[var9], var9);
         }

         if (var7.out()) {
            return null;
         }
      }

      for (float var12 : TURNS) {
         float var13 = Mth.wrapDegrees(var4[0] + var12);
         if (!(Math.abs(Mth.wrapDegrees(var13 - var8)) > var6)) {
            if (clearAhead(var0, var1, var2, var13, var3, var5, var7)) {
               return new LaunchSite.Pick(var2, var13, -1);
            }

            if (var7.out()) {
               return null;
            }
         }
      }

      return null;
   }

   public static boolean clearAhead(ServerLevel var0, Launcher var1, Vec3 var2, LaunchSite.Budget var3) {
      return clearAhead(var0, var1.mount(), var1.position(), var1.yaw(), var1.weapon(), var2, var3);
   }

   public static boolean clearAhead(ServerLevel var0, Vec3 var1, float var2, WeaponType var3, Vec3 var4) {
      return clearAhead(var0, var1, var2, var3, var4, new LaunchSite.Budget());
   }

   public static boolean clearAhead(ServerLevel var0, Vec3 var1, float var2, WeaponType var3, Vec3 var4, LaunchSite.Budget var5) {
      return clearAhead(var0, LauncherMount.TRAILER, var1, var2, var3, var4, var5);
   }

   public static boolean clearAhead(ServerLevel var0, LauncherMount var1, Vec3 var2, float var3, WeaponType var4, Vec3 var5, LaunchSite.Budget var6) {
      float var7 = LauncherEntity.elevation(var4);
      WeaponSpec.Airframe var8 = var4.spec().airframe();
      WeaponSpec.LaunchProfile var9 = var8.launchProfile();
      int var10 = LauncherEntity.slots(var4);
      ArrayList var11 = new ArrayList(var10);
      ArrayList var12 = new ArrayList(var10);

      for (int var13 = 0; var13 < var10; var13++) {
         Vec3 var14 = var1.railPoint(var2, var3, var4, var13);
         ArrayList var15 = new ArrayList();
         var15.add(var14);
         if (var9 != null) {
            var11.add(boostSweep(var14, var3, var7, var9, var8.noseLength()));
            double var21 = Math.toRadians(Math.min(var7, -var9.boostEndPitch()));
            double var18 = 96.0;
            var15.add(var14.add(Local.horizontal(var3).scale(var18)).add(0.0, var18 * Math.tan(var21), 0.0));
         } else {
            Vec3 var16 = Ballistics.launchVelocity(var14, var5, Ballistics.ticksFor(var14, var5, var7, var8.ballistic().rocket().minFlight()));
            double var17 = Math.min(96.0, horizontal(var14, var5) - 8.0);

            for (byte var19 = 2; var19 <= var8.ballistic().rocket().burnTicks(); var19 += 2) {
               Vec3 var20 = Ballistics.at(var14, var16, var19);
               if (horizontal(var14, var20) > var17) {
                  break;
               }

               var15.add(var20);
            }
         }

         ArrayList var22 = new ArrayList(var15.size());

         for (int var23 = 1; var23 < var15.size(); var23++) {
            var22.add(new Vec3[]{(Vec3)var15.get(var23 - 1), (Vec3)var15.get(var23)});
         }

         var12.add(var22);
      }

      if (!clear(var0, edges(var12), var6) || !clear(var0, edges(var11), var6) || !clear(var0, middle(var12), var6) || !clear(var0, middle(var11), var6)) {
         return false;
      } else {
         return var4.spec().launch() != WeaponSpec.Launch.GUIDED
            ? true
            : var6.take((int)Math.ceil(var8.reliefLookahead() * 8.0))
               && climbOut(var0, ((Vec3[])((List)var12.get(0)).get(((List)var12.get(0)).size() - 1))[1], var3, var8);
      }
   }

   private static <T> List<T> edges(List<T> var0) {
      return var0.size() <= 2 ? var0 : List.of((T)var0.get(0), (T)var0.get(var0.size() - 1));
   }

   private static <T> List<T> middle(List<T> var0) {
      return var0.size() <= 2 ? List.of() : var0.subList(1, var0.size() - 1);
   }

   private static List<Vec3[]> boostSweep(Vec3 var0, float var1, float var2, WeaponSpec.LaunchProfile var3, double var4) {
      FlightController var6 = new FlightController(var1, -var2);
      ArrayList var7 = new ArrayList(var3.boostTicks());
      Vec3 var8 = var0;
      double var9 = 0.0;

      for (int var11 = 1; var11 <= var3.boostTicks(); var11++) {
         var9 = var3.boost(var6, var9, var11);
         Vec3 var12 = var6.forward();
         var7.add(StrikeProjectile.noseSweep(var8, var12, var9, var4));
         var8 = var8.add(var12.scale(var9));
      }

      return var7;
   }

   private static boolean clear(ServerLevel var0, List<List<Vec3[]>> var1, LaunchSite.Budget var2) {
      AABB var3 = null;
      int var4 = 0;

      for (List<Vec3[]> var6 : var1) {
         var4 = Math.max(var4, var6.size());

         for (Vec3[] var8 : var6) {
            var3 = var3 == null ? swept(var8) : var3.minmax(swept(var8));
         }
      }

      if (var3 == null) {
         return true;
      } else {
         boolean var17 = SubLevels.mayHaveCraftNear(var0, var3.getCenter(), Math.max(var3.getXsize(), Math.max(var3.getYsize(), var3.getZsize())) / 2.0);
         boolean[] var18 = new boolean[var1.size() * 2];

         for (int var19 = 0; var19 < var4; var19++) {
            int var20 = 0;

            for (int var9 = 0; var9 < var1.size(); var9++) {
               if (var19 < ((List)var1.get(var9)).size()) {
                  Vec3[] var10 = (Vec3[])((List)var1.get(var9)).get(var19);

                  for (int var11 = 0; var11 < 2; var11++) {
                     if (!var18[2 * var9 + var11]) {
                        var20 += traversed(var10[0], var10[1]);
                     }
                  }
               }
            }

            if (var20 == 0) {
               break;
            }

            if (var17 || !aboveBlocks(var0, var1, var19, var20, var2)) {
               for (int var21 = 0; var21 < var1.size(); var21++) {
                  if (var19 < ((List)var1.get(var21)).size()) {
                     Vec3[] var22 = (Vec3[])((List)var1.get(var21)).get(var19);

                     for (int var23 = 0; var23 < 2; var23++) {
                        if (!var18[2 * var21 + var23]) {
                           double var12 = var23 * 1.0;
                           Vec3 var14 = var22[0].subtract(0.0, var12, 0.0);
                           Vec3 var15 = var22[1].subtract(0.0, var12, 0.0);
                           if (!var2.take(traversed(var14, var15))) {
                              return false;
                           }

                           Vec3 var16 = Terrain.readyUntil(var0, var14, var15);
                           if (var0.clip(new ClipContext(var14, var16, Block.COLLIDER, Fluid.ANY, (Entity)null)).getType() != Type.MISS) {
                              return false;
                           }

                           if (var16.distanceToSqr(var15) > 1.0E-6) {
                              var18[2 * var21 + var23] = true;
                           }
                        }
                     }
                  }
               }
            }
         }

         return true;
      }
   }

   private static int traversed(Vec3 var0, Vec3 var1) {
      return 1
         + Math.abs(Mth.floor(var1.x) - Mth.floor(var0.x))
         + Math.abs(Mth.floor(var1.y) - Mth.floor(var0.y))
         + Math.abs(Mth.floor(var1.z) - Mth.floor(var0.z));
   }

   private static AABB swept(Vec3[] var0) {
      return new AABB(var0[0], var0[1]).expandTowards(0.0, -1.0, 0.0);
   }

   private static boolean aboveBlocks(ServerLevel var0, List<List<Vec3[]>> var1, int var2, int var3, LaunchSite.Budget var4) {
      AABB var5 = null;

      for (List var7 : var1) {
         if (var2 < var7.size()) {
            var5 = var5 == null ? swept((Vec3[])var7.get(var2)) : var5.minmax(swept((Vec3[])var7.get(var2)));
         }
      }

      if (var5 == null) {
         return true;
      } else {
         int var14 = Mth.floor(var5.minX);
         int var15 = Mth.floor(var5.maxX);
         int var8 = Mth.floor(var5.minZ);
         int var9 = Mth.floor(var5.maxZ);
         long var10 = (long)(var15 - var14 + 1) * (var9 - var8 + 1);
         if (var10 <= var3 && var4.take((int)var10)) {
            for (int var12 = var14; var12 <= var15; var12++) {
               for (int var13 = var8; var13 <= var9; var13++) {
                  if (!Terrain.ready(var0, var12 >> 4, var13 >> 4) || Terrain.height(var0, Types.WORLD_SURFACE, var12, var13) > var5.minY) {
                     return false;
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   private static boolean climbOut(ServerLevel var0, Vec3 var1, float var2, WeaponSpec.Airframe var3) {
      Vec3 var4 = var1.add(Local.horizontal(var2).scale(var3.reliefLookahead()));
      double var5 = Autopilot.climbOver(
         new double[]{var1.x, var1.z, var4.x, var4.z},
         var3.cruiseSpeed(),
         var3.handling().climbAngle(),
         (var1x, var2x) -> StrikeProjectile.surfaceY(var0, var1x, var2x)
      );
      return var5 + 1.0 <= var1.y;
   }

   private static double horizontal(Vec3 var0, Vec3 var1) {
      double var2 = var1.x - var0.x;
      double var4 = var1.z - var0.z;
      return Math.sqrt(var2 * var2 + var4 * var4);
   }

   private static boolean taken(ServerLevel var0, Vec3 var1) {
      return !var0.getEntitiesOfClass(LauncherEntity.class, new AABB(var1, var1).inflate(9.0, 8.0, 9.0), Entity::isAlive).isEmpty();
   }

   private static Vec3 check(ServerLevel var0, int var1, int var2) {
      return check(LaunchSite.Ground.of(var0), var1, var2);
   }

   @Nullable
   static Vec3 check(LaunchSite.Ground var0, int var1, int var2) {
      for (byte var3 = -3; var3 <= 3; var3 += 3) {
         for (byte var4 = -3; var4 <= 3; var4 += 3) {
            if (!var0.ready(var1 + var3, var2 + var4)) {
               return null;
            }
         }
      }

      int var7 = var0.ground(var1, var2);
      if (var7 > var0.minY() + 1 && var0.top(var1, var2) <= var7 + 1 && var0.firm(var1, var7 - 1, var2)) {
         for (byte var8 = -2; var8 <= 2; var8 += 2) {
            for (byte var5 = -2; var5 <= 2; var5 += 2) {
               int var6 = var0.ground(var1 + var8, var2 + var5);
               if (Math.abs(var6 - var7) > 1 || var0.top(var1 + var8, var2 + var5) > var6 + 1) {
                  return null;
               }
            }
         }

         for (byte var9 = -2; var9 <= 2; var9 += 2) {
            for (byte var10 = -2; var10 <= 2; var10 += 2) {
               if ((var9 != 0 || var10 != 0) && !var0.dry(var1 + var9, var0.ground(var1 + var9, var2 + var10) - 1, var2 + var10)) {
                  return null;
               }
            }
         }

         return new Vec3(var1 + 0.5, var7, var2 + 0.5);
      } else {
         return null;
      }
   }

   @Nullable
   static Vec3 nearest(LaunchSite.Ground var0, int var1, int var2, LaunchSite.Budget var3, Predicate<Vec3> var4) {
      ArrayList var5 = new ArrayList();
      LaunchSite.Counted var6 = new LaunchSite.Counted(var0);

      for (int[] var10 : AREA) {
         var6.reads = 0;
         Vec3 var11 = check(var6, var1 + var10[0], var2 + var10[1]);
         if (!var3.take(Math.max(1, (var6.reads + 8 - 1) / 8))) {
            return null;
         }

         if (var11 != null && !near(var5, var11)) {
            if (var4.test(var11)) {
               return var11;
            }

            if (var3.out()) {
               return null;
            }

            var5.add(var11);
         }
      }

      return null;
   }

   private static boolean near(List<Vec3> var0, Vec3 var1) {
      for (Vec3 var3 : var0) {
         if (horizontal(var3, var1) < 9.0) {
            return true;
         }
      }

      return false;
   }

   static int[][] area(double var0, int var2) {
      ArrayList<int[]> var3 = new ArrayList<>();
      int var4 = (int)Math.floor(var0 / var2);

      for (int var5 = -var4; var5 <= var4; var5++) {
         for (int var6 = -var4; var6 <= var4; var6++) {
            if (Math.hypot(var5 * var2, var6 * var2) <= var0) {
               var3.add(new int[]{var5 * var2, var6 * var2});
            }
         }
      }

      var3.sort(Comparator.comparingInt(var0x -> var0x[0] * var0x[0] + var0x[1] * var0x[1]));
      return var3.toArray(int[][]::new);
   }

   public static LauncherEntity deploy(ServerLevel var0, Vec3 var1, float var2, WeaponType var3, LaunchSite.Post var4) {
      if (!var4.ordered()) {
         ArrayList<LauncherEntity> var5 = new ArrayList<>();

         for (LauncherEntity var7 : var0.getEntities(
            ModEntities.LAUNCHER.get(), var1x -> !var1x.ordered() && Objects.equals(var4.owner(), var1x.ownerId())
         )) {
            var5.add(var7);
         }

         var5.sort(Comparator.comparingLong(LauncherEntity::deployedAt));

         for (int var9 = 0; var9 <= var5.size() - 3; var9++) {
            ((LauncherEntity)var5.get(var9)).discard();
         }
      }

      LauncherEntity var8 = LauncherEntity.create(var0, var1, var2, var3, var4.owner(), var4.ordered(), var4.ordered() ? var4.center() : null);
      var0.addFreshEntity(var8);
      return var8;
   }

   public static final class Budget {
      public static final int CELLS = 20000;
      static final double CLIMB_COLUMNS_PER_BLOCK = 8.0;
      private final int limit;
      private int spent;
      private boolean out;

      public Budget() {
         this(20000);
      }

      public Budget(int var1) {
         this.limit = var1;
      }

      public boolean take(int var1) {
         if (!this.out && var1 <= this.limit - this.spent) {
            this.spent += var1;
            return true;
         } else {
            this.out = true;
            return false;
         }
      }

      public boolean out() {
         return this.out;
      }

      public int spent() {
         return this.spent;
      }
   }

   private static final class Counted implements LaunchSite.Ground {
      private final LaunchSite.Ground g;
      int reads;

      Counted(LaunchSite.Ground var1) {
         this.g = var1;
      }

      @Override
      public boolean ready(int var1, int var2) {
         this.reads++;
         return this.g.ready(var1, var2);
      }

      @Override
      public int ground(int var1, int var2) {
         this.reads++;
         return this.g.ground(var1, var2);
      }

      @Override
      public int top(int var1, int var2) {
         this.reads++;
         return this.g.top(var1, var2);
      }

      @Override
      public boolean firm(int var1, int var2, int var3) {
         this.reads += 4;
         return this.g.firm(var1, var2, var3);
      }

      @Override
      public boolean dry(int var1, int var2, int var3) {
         this.reads += 4;
         return this.g.dry(var1, var2, var3);
      }

      @Override
      public int minY() {
         return this.g.minY();
      }
   }

   interface Ground {
      boolean ready(int var1, int var2);

      int ground(int var1, int var2);

      int top(int var1, int var2);

      boolean firm(int var1, int var2, int var3);

      boolean dry(int var1, int var2, int var3);

      int minY();

      static LaunchSite.Ground of(final ServerLevel var0) {
         return new LaunchSite.Ground() {
            @Override
            public boolean ready(int var1, int var2) {
               return Terrain.ready(var0, var1 >> 4, var2 >> 4);
            }

            @Override
            public int ground(int var1, int var2) {
               return Terrain.height(var0, Types.MOTION_BLOCKING_NO_LEAVES, var1, var2);
            }

            @Override
            public int top(int var1, int var2) {
               return Terrain.height(var0, Types.MOTION_BLOCKING, var1, var2);
            }

            @Override
            public boolean firm(int var1, int var2, int var3) {
               BlockPos var4 = new BlockPos(var1, var2, var3);
               BlockState var5 = var0.getBlockState(var4);
               return var5.getFluidState().isEmpty() && var5.isFaceSturdy(var0, var4, Direction.UP);
            }

            @Override
            public boolean dry(int var1, int var2, int var3) {
               BlockPos var4 = new BlockPos(var1, var2, var3);
               BlockState var5 = var0.getBlockState(var4);
               return var5.getFluidState().isEmpty() && !var5.getCollisionShape(var0, var4).isEmpty();
            }

            @Override
            public int minY() {
               return var0.getMinBuildHeight();
            }
         };
      }
   }

   public record Pick(Vec3 site, float yaw, int preferred) {
   }

   public record Post(Vec3 center, float yaw, @Nullable UUID owner, boolean ordered) {
      public static LaunchSite.Post of(ServerPlayer var0) {
         return new LaunchSite.Post(var0.position(), var0.getYRot(), var0.getUUID(), false);
      }

      @Nullable
      public static LaunchSite.Post ordered(ServerLevel var0, Vec3 var1, Vec3 var2, @Nullable UUID var3) {
         int var4 = Mth.floor(var1.x);
         int var5 = Mth.floor(var1.z);
         if (!Terrain.ready(var0, var4 >> 4, var5 >> 4)) {
            return null;
         } else {
            Vec3 var6 = new Vec3(var1.x, Terrain.height(var0, Types.MOTION_BLOCKING_NO_LEAVES, var4, var5), var1.z);
            return new LaunchSite.Post(var6, FlightController.anglesTo(var6, var2)[0], var3, true);
         }
      }

      public ChunkPos chunk() {
         return new ChunkPos(BlockPos.containing(this.center));
      }
   }
}
