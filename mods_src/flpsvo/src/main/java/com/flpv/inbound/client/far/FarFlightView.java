package com.flpv.inbound.client.far;

import com.flpv.inbound.client.ClientWeaponSpec;
import com.flpv.inbound.client.flight.FlightTrack;
import com.flpv.inbound.client.flight.FlightTracks;
import com.flpv.inbound.client.fx.ClientAir;
import com.flpv.inbound.client.fx.layer.FxLights;
import com.flpv.inbound.client.fx.layer.HeatPass;
import com.flpv.inbound.client.fx.plume.Flame;
import com.flpv.inbound.client.fx.plume.FlameModel;
import com.flpv.inbound.client.fx.plume.Motor;
import com.flpv.inbound.client.fx.plume.TrailModel;
import com.flpv.inbound.client.fx.smoke.LaunchCloud;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.client.render.ProjectilePose;
import com.flpv.inbound.client.render.WeaponModels;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.strike.ThrustCurve;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.warhead.GroundMaterial;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public final class FarFlightView {
   static final int SIGHT_PERIOD = 4;
   static final double HIDDEN = 0.5;
   private static final float FADE = 0.25F;
   static final float TONE = 0.76F;
   static final int MAX_NOZZLES = 4;
   private static final int HEAD = 16384;
   static final double LAG = 9.000000000000002;
   static Air air = Air.CALM;
   private static final FarFlightView.Light SKY = (var0x, var2, var4) -> 15728640;
   private static final List<FarFlightView.Far> FARS = new ArrayList<>();
   private static final Map<FlightTrack, FarFlightView.Far> BY_TRACK = new IdentityHashMap<>();
   private static final Int2ObjectMap<FarFlightView.Far> BY_OWNER = new Int2ObjectOpenHashMap();
   private static final TrailPoints POINTS = new TrailPoints();
   private static int owners;
   private static long pass;
   private static int active;
   @Nullable
   private static ClientLevel level;
   @Nullable
   private static Sightline.Heights heights;
   private static final double[] POS = new double[3];
   private static final double[] NOZZLE = new double[3];
   private static final double[] BACK = new double[3];
   private static final double[] NOSE = new double[3];
   private static final double[] OUT = new double[2];
   private static final double[] LIGHT = new double[5];
   private static final double[] AIM = new double[3];
   private static final double[] BIRTH = new double[2];
   private static final double[] LOOK = new double[7];
   private static final double[] BEND = new double[3];
   private static final long BENDS = 4354685564936845354L;
   private static final float[] ANGLES = new float[3];
   private static final ProjectilePose POSE = new ProjectilePose();
   private static final MutableBlockPos PROBE = new MutableBlockPos();
   private static final int ENDS = 16388;
   private static final double[] EX = new double[16388];
   private static final double[] EY = new double[16388];
   private static final double[] EZ = new double[16388];
   private static final double[] EH = new double[16388];
   private static final float[] EA = new float[16388];
   private static final float[] ER = new float[16388];
   private static final float[] EG = new float[16388];
   private static final float[] EB = new float[16388];
   private static final float[] NX = new float[16388];
   private static final float[] NY = new float[16388];
   private static final float[] NZ = new float[16388];
   private static final int[] EL = new int[16388];
   private static final int[] DRAWN = new int[16388];
   private static final int[] ACROSS = new int[16388];
   private static final double[] EW = new double[16388];
   private static final double[] ES = new double[16388];
   private static final double[] EE = new double[16388];
   private static final double[] EO = new double[16388];
   private static final long[] ESEED = new long[16388];
   private static final int[] EOWNER = new int[16388];
   @Nullable
   private static FarView seen;
   static final double PUFFS_FROM = 2.4;
   static final double PUFFS_FULL = 4.8;
   static final int CLUB_BUDGET = 3000;
   private static double stride = 1.0;
   private static int clubs;
   private static final float[] JOINT = new float[3];
   private static int frame;
   private static final int B2 = WeaponType.values().length;
   private static final int SAM = B2 + 1;
   private static final int[] COUNT = new int[SAM + 1];
   private static int flights;
   private static int points;
   @Nullable
   private static FarFlightView.Far nearest;
   private static double nearD;
   private static double nearT;
   private static double nearBody;
   private static double nearBodyAlpha;
   private static double nearFlame;
   private static double nearFlameAlpha;
   private static double nearModel;
   private static boolean nearCoarse;
   private static int flames;
   @Nullable
   private static FarFlightView.Far flameOf;
   private static double flameD;
   private static double flameShare;
   private static double flameCorePx;
   private static double flameCoreAlpha;
   private static double flameGlarePx;
   private static double flameVeilPx;
   private static final List<LaunchCloud> CLOUDS = new ArrayList<>();
   private static final int LIT_MAX = 16;
   private static final int LIT_STRIDE = 10;
   private static final double[] LIT = new double[160];
   private static final double[] LIT_W = new double[16];
   private static final Flame[] LIT_FLAME = new Flame[16];
   private static int lit;
   private static double litEye;
   private static final double[] FLOWN_AT = new double[3];
   static final int FLOOR_DEPTH = 64;
   private static final MutableBlockPos FLOOR = new MutableBlockPos();
   private static double flamesAtEye;
   private static final FarFlightView.Tube TA = new FarFlightView.Tube();
   private static final FarFlightView.Tube TB = new FarFlightView.Tube();
   static final int CLUBS = 0;
   static final int NONE = 1;
   static final int RIBBON = 2;
   private static final int KNOTS = 9;
   private static final double[] KNOT_STEPS = new double[]{0.3, 0.9, 2.0};
   private static final double[] KNOT_U = new double[9];
   private static final double[] KNOT_P = new double[9];
   private static final FarFlightView.Tube[] KNOT_TUBES = new FarFlightView.Tube[10];
   private static final double[] CUT_HALF = new double[2];
   private static final double KNOT_GAP = 1.0E-4;

   private FarFlightView() {
   }

   static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      ClientLevel var1 = var0.level;
      if (var1 == null) {
         reset();
      } else {
         if (var1 != level) {
            reset();
            level = var1;
            heights = FarTerrain.of(var1);
         }

         long var2 = FlightTracks.now();
         air = ClientAir.now();
         pass++;

         for (FlightTrack var5 : FlightTracks.all()) {
            see(var5);
         }

         for (FlightTrack var12 : FlightTracks.interceptors()) {
            see(var12);
         }

         LaunchCloud.settle(CLOUDS, SmokeGrid.seconds(0.0F));
         Vec3 var11 = var0.gameRenderer.getMainCamera().getPosition();
         double var13 = var0.options.getEffectiveRenderDistance() * 16.0;
         boolean var7 = frozen();
         active = 0;

         for (int var8 = FARS.size() - 1; var8 >= 0; var8--) {
            FarFlightView.Far var9 = FARS.get(var8);
            if (var9.seen != pass) {
               if (!var9.track.isDead()) {
                  POINTS.kill(var9.owner);
               }

               BY_TRACK.remove(var9.track);
               BY_OWNER.remove(var9.owner);
               FARS.set(var8, FARS.get(FARS.size() - 1));
               FARS.remove(FARS.size() - 1);
            } else {
               if (var7) {
                  var9.cursor = Math.max(var9.cursor, Math.min(var9.track.lastTick(), var2 - 1L));
               } else {
                  sample(var9, Math.min(var9.track.lastTick(), var2 - 1L), POINTS, FarFlightView::light, FarFlightView::launch);
                  close(var9, var2);
               }

               sight(var9, var2, var11, var13);
               if (!var9.track.isDead()) {
                  active++;
               }
            }
         }

         if (var7) {
            POINTS.hold();
         } else {
            POINTS.expire(var2 - 1L);
         }
      }
   }

   private static void see(FlightTrack var0) {
      FarFlightView.Far var1 = BY_TRACK.get(var0);
      if (var1 == null) {
         var1 = new FarFlightView.Far(var0, ++owners);
         BY_TRACK.put(var0, var1);
         BY_OWNER.put(var1.owner, var1);
         FARS.add(var1);
      }

      var1.seen = pass;
   }

   private static String name(FlightTrack var0) {
      return var0.weapon == null ? "sam" : (var0.bomber ? "b2" : var0.weapon.getSerializedName());
   }

   private static boolean frozen() {
      ClientLevel var0 = level;
      if (var0 != null) {
      }

      return false;
   }

   static void sample(FarFlightView.Far var0, long var1, TrailPoints var3) {
      sample(var0, var1, var3, SKY, (FarFlightView.Launch)null);
   }

   static void sample(FarFlightView.Far var0, long var1, TrailPoints var3, FarFlightView.Light var4, @Nullable FarFlightView.Launch var5) {
      FlightTrack var6 = var0.track;
      long var7 = var0.cursor + 1L;
      long var9 = (long)Math.ceil(var6.start());
      if (var9 > var7) {
         var7 = var9;
         var0.restart();
      }

      for (; var7 <= var1; var7++) {
         FlightPhase var11 = FlightPhase.byId(var6.phase(var7));
         ClientWeaponSpec.Stage var12 = var0.look.stage(var11, var6.phaseAge(var7), var0.thrust);
         if (var6.covers(var7)) {
            var6.at(var7, POS);
            if (var7 - 1L >= var6.start() && var6.covers(var7 - 1L)) {
               var6.at(var7 - 1L, NOZZLE);
               var0.path = var0.path + Math.sqrt(sq(POS[0] - NOZZLE[0]) + sq(POS[1] - NOZZLE[1]) + sq(POS[2] - NOZZLE[2]));
            }

            Flame var13 = var12.flame(POS[1]);
            var0.flame = var13 == null ? 0.0 : var13.flame();
         }

         var0.impinging = false;
         if (var5 != null && var12.motor() != null && var11.boosterLit()) {
            var5.at(var0, var7, var12);
         }

         TrailModel.Trail var15 = laying(var12.trail(), var0.style, var0.path);
         boolean var14 = var11.boosterLit() && var0.airframe.boosterNozzle() != null;
         if (var15 != var0.style || var15 != null && var14 != var0.booster) {
            if (var0.style != null && var0.started) {
               if (var7 > var0.chainTick) {
                  put(var0, var3, var7, var0.style, var4);
               }

               finish(var0, var3);
            }

            var0.style = var15;
            var0.booster = var14;
            var0.nozzles = var15 == null ? List.of() : var0.airframe.trailNozzles(var11.boosterLit());
            var0.restart();
         }

         if (var15 != null && (!var0.started || var7 - var0.chainTick >= var15.step())) {
            put(var0, var3, var7, var15, var4);
         }
      }

      var0.cursor = Math.max(var0.cursor, var1);
   }

   static TrailModel.Trail laying(@Nullable TrailModel.Trail var0, @Nullable TrailModel.Trail var1, double var2) {
      if (var0 == null && var1 != null && var1.reach() > 0.0) {
         var0 = var1;
      }

      return var0 != null && var0.reach() > 0.0 && var2 >= var0.reach() ? null : var0;
   }

   private static void close(FarFlightView.Far var0, long var1) {
      FlightTrack var3 = var0.track;
      long var4 = var3.lastTick();
      if (var0.started && var0.style != null && !var3.covers(var1 - 1L) && var4 <= var0.cursor) {
         if (var4 > var0.chainTick) {
            put(var0, POINTS, var4, var0.style, FarFlightView::light);
         }

         finish(var0, POINTS);
      }
   }

   private static void finish(FarFlightView.Far var0, TrailPoints var1) {
      for (long var5 : var0.chain) {
         var1.finish(var5);
      }
   }

   private static void launch(FarFlightView.Far var0, long var1, ClientWeaponSpec.Stage var3) {
      ClientLevel var4 = level;
      if (var4 != null && var0.track.covers(var1)) {
         var0.track.at(var1, NOZZLE);
         var0.track.offset(var1, var0.airframe.nozzle(var3), NOZZLE);
         double var5 = var0.track.launchGround();
         if (Double.isNaN(var5)) {
            var5 = ground(var4, NOZZLE[0], NOZZLE[2]);
         }

         if (!Double.isNaN(var5)) {
            Vec3 var7 = var0.track.forward(var1);
            Motor var8 = var3.flow();
            if (var8 != null && LaunchCloud.impinges(var8, NOZZLE[1] - var5, -var7.y)) {
               if (var0.cloud == null || var0.cloud.ended()) {
                  BlockPos var9 = BlockPos.containing(NOZZLE[0], var5 - 0.5, NOZZLE[2]);
                  GroundMaterial var10 = GroundMaterial.of(var4.getBlockState(var9));
                  GroundMaterial var11 = var10 != null ? var10 : GroundMaterial.STONE;
                  Vec3 var12 = new Vec3(NOZZLE[0], var5, NOZZLE[2]);
                  double var13 = SmokeGrid.seconds(0.0F) - Math.max(0L, FlightTracks.now() - var1) / 20.0;
                  var0.cloud = new LaunchCloud(
                     FarBlasts.air(var4, var12), var5, var11.porosity, var11.r, var11.g, var11.b, var13, var0.track.weapon == WeaponType.ROCKET ? 0.55 : 1.0
                  );
                  CLOUDS.removeIf(LaunchCloud::ended);
                  CLOUDS.add(var0.cloud);
                  SmokeGrid.add(var0.cloud);
               }

               double var15 = SmokeGrid.seconds(0.0F) - Math.max(0L, FlightTracks.now() - var1) / 20.0;
               var0.impinging = var0.cloud.feed(var8, 0.05, var15, NOZZLE[0], NOZZLE[1], NOZZLE[2], -var7.x, -var7.y, -var7.z);
               var0.cloudMotor = var8;
            }
         }
      }
   }

   private static double ground(ClientLevel var0, double var1, double var3) {
      return heights == null ? Double.NaN : heights.at(Mth.floor(var1), Mth.floor(var3));
   }

   private static void put(FarFlightView.Far var0, TrailPoints var1, long var2, TrailModel.Trail var4, FarFlightView.Light var5) {
      double var6;
      if (var2 - 1L >= var0.track.start() && var0.track.covers(var2 - 1L)) {
         var0.track.at(var2, POS);
         var0.track.at(var2 - 1L, NOZZLE);
         double var8 = POS[0] - NOZZLE[0];
         double var10 = POS[1] - NOZZLE[1];
         double var12 = POS[2] - NOZZLE[2];
         var6 = Math.sqrt(var8 * var8 + var10 * var10 + var12 * var12) * 20.0;
      } else {
         var6 = var0.track.velocity(var2).length() * 20.0;
      }

      int var20 = 0;

      for (int var9 = Math.min(4, var0.nozzles.size()); var20 < var9; var20++) {
         var0.track.at(var2, POS);
         var0.track.offset(var2, var0.nozzles.get(var20), POS);
         double var21 = air.speed(POS[1]);
         double var22 = var4.inverseSpeed(var6, var21);
         if (TrailModel.laid(var6, var21)) {
            TrailModel.birth(var4, var22, POS[1], var21, air, BIRTH);
         } else {
            BIRTH[0] = 0.0;
         }

         if (BIRTH[0] <= 0.0) {
            var1.finish(var0.chain[var20]);
            var0.chain[var20] = -1L;
         } else {
            double var14 = air.brunt();
            var0.chain[var20] = var1.add(
               POS[0],
               POS[1],
               POS[2],
               var2,
               var4,
               var5.at(POS[0], POS[1], POS[2]),
               var0.owner,
               var0.chain[var20],
               (float)var22,
               (float)(BIRTH[0] * 20.0),
               (float)(BIRTH[1] * 20.0),
               (float)var21,
               (float)TrailModel.excess(POS[1], air),
               (float)TrailModel.riseScale(var4, var22, var14),
               (float)var14,
               (float)air.stability()
            );
            int var16 = TrailPoints.index(var0.chain[var20]);
            var1.cloud[var16] = var0.impinging ? var0.cloud : null;
            var1.column[var16] = var0.impinging && var0.cloudMotor != null ? (float)LaunchCloud.column(var0.cloudMotor, 0.0, var22) : 0.0F;
            var1.path[TrailPoints.index(var0.chain[var20])] = var0.path;
            ClientLevel var17 = level;
            double var18 = var17 == null ? Double.NaN : ground(var17, POS[0], POS[2]);
            if (!Double.isNaN(var18)) {
               var1.clearance[var16] = (float)Math.max(0.0, POS[1] - var18);
            }
         }
      }

      var0.chainTick = var2;
      var0.started = true;
   }

   private static int light(double var0, double var2, double var4) {
      ClientLevel var6 = level;
      if (var6 == null) {
         return 15728640;
      } else {
         PROBE.set(var0, var2, var4);
         if (!var6.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(PROBE.getX()), SectionPos.blockToSectionCoord(PROBE.getZ()))) {
            return 15728640;
         } else {
            for (int var7 = 0; var7 < 2 && var6.getBlockState(PROBE).isSolidRender(var6, PROBE); var7++) {
               PROBE.move(Direction.UP);
            }

            return LevelRenderer.getLightColor(var6, PROBE);
         }
      }
   }

   private static void sight(FarFlightView.Far var0, long var1, Vec3 var3, double var4) {
      var0.visPrev = var0.vis;
      var0.openPrev = var0.open;
      FlightTrack var6 = var0.track;
      if (!var6.isDead()) {
         if (!var6.fromServer() && !hasFlame(var0, var1 - 1L)) {
            var0.sighted = false;
         } else if ((!var0.sighted || (var1 + var0.owner) % 4L == 0L) && var6.predict(var1 - 1L, POS)) {
            double var7 = POS[0] - var3.x;
            double var9 = POS[2] - var3.z;
            boolean var11 = var7 * var7 + var9 * var9 <= var4 * var4;
            boolean var12 = heights != null
               && !var11
               && Sightline.trace(heights, POS[0], POS[1], POS[2], var3.x, var3.y, var3.z).hidden() > 0.5;
            var0.visTarget = var12 ? 0.0F : 1.0F;
            var0.openTarget = var11 && blocked(var3, POS[0], POS[1], POS[2]) ? 0.0F : 1.0F;
            if (!var0.sighted) {
               var0.vis = var0.visPrev = var0.visTarget;
               var0.open = var0.openPrev = var0.openTarget;
            }

            var0.sighted = true;
            var0.vis = var0.vis + Mth.clamp(var0.visTarget - var0.vis, -0.25F, 0.25F);
            var0.open = var0.open + Mth.clamp(var0.openTarget - var0.open, -0.25F, 0.25F);
         } else {
            var0.vis = var0.vis + Mth.clamp(var0.visTarget - var0.vis, -0.25F, 0.25F);
            var0.open = var0.open + Mth.clamp(var0.openTarget - var0.open, -0.25F, 0.25F);
         }
      }
   }

   private static boolean hasFlame(FarFlightView.Far var0, long var1) {
      var0.track.at(var1, POS);
      return var0.look.stage(FlightPhase.byId(var0.track.phase(var1)), var0.track.phaseAge(var1), var0.thrust).flame(POS[1]) != null;
   }

   static boolean blocked(Vec3 var0, double var1, double var3, double var5) {
      ClientLevel var7 = Minecraft.getInstance().level;
      return var7 != null && var7.clip(new ClipContext(var0, new Vec3(var1, var3, var5), Block.VISUAL, Fluid.NONE, (Entity)null)).getType() != Type.MISS;
   }

   public static boolean drawnAt(UUID var0, float var1, double[] var2) {
      FlightTrack var3 = FlightTracks.get(var0);
      if (var3 == null) {
         return false;
      } else {
         double var4 = frameTime(var1);
         return (!var3.isDead() || !(var4 >= var3.deathTick())) && var3.predict(var4, var2);
      }
   }

   private static double frameTime(float var0) {
      return (float)(FlightTracks.now() - 1L) + (frozen() ? 0.0F : var0);
   }

   static void collect(FarView var0, FarSprites var1, FxLights var2) {
      lit = 0;
      litEye = 0.0;
      flights = 0;
      points = 0;
      nearest = null;
      flames = 0;
      flameOf = null;
      Arrays.fill(COUNT, 0);
      double var3 = frameTime(var0.partial());
      Vec3 var5 = var0.camera();
      int var6 = 0;

      for (int var7 = FARS.size(); var6 < var7; var6++) {
         FarFlightView.Far var8 = FARS.get(var6);
         var8.framePath = var8.path;
         if (var8.flame > 0.0 && var8.track.covers((long)Math.floor(var3)) && var8.track.predict(var3, POS) && var8.track.covers(var8.cursor)) {
            var8.track.at(var8.cursor, NOZZLE);
            var8.framePath = var8.framePath + Math.sqrt(sq(POS[0] - NOZZLE[0]) + sq(POS[1] - NOZZLE[1]) + sq(POS[2] - NOZZLE[2]));
         }
      }

      collectTrails(var0, var1, var3, POINTS, air);
      var6 = 0;

      for (int var40 = FARS.size(); var6 < var40; var6++) {
         FarFlightView.Far var41 = FARS.get(var6);
         FlightTrack var9 = var41.track;
         if ((!var9.isDead() || !(var3 >= var9.deathTick())) && !var9.drilling() && var9.predict(var3, POS)) {
            ClientWeaponSpec.Stage var10 = var41.look.stage(FlightPhase.byId(var9.phase(var3)), var9.phaseAge(var3), var41.thrust);
            TrailModel.Trail var11 = laying(var10.trail(), var41.style, var41.path);
            if (var11 != null && var11 == var41.style && var41.started) {
               int var12 = 0;

               for (int var13 = Math.min(4, var41.nozzles.size()); var12 < var13; var12++) {
                  long var14 = var41.chain[var12];
                  if (POINTS.holds(var14) && DRAWN[TrailPoints.index(var14)] == frame && !POINTS.last[TrailPoints.index(var14)]) {
                     System.arraycopy(POS, 0, NOZZLE, 0, 3);
                     var9.offset(var3, var41.nozzles.get(var12), NOZZLE);
                     int var16 = TrailPoints.index(var14);
                     TrailModel.look(
                        var11,
                        0.0,
                        POINTS.inverse[var16],
                        POINTS.ice[var16] / 20.0F,
                        POINTS.wind[var16],
                        POINTS.excess[var16],
                        POINTS.rise[var16],
                        POINTS.brunt[var16],
                        POINTS.stability[var16],
                        TrailModel.emerged(0.0, var41.flame),
                        LOOK
                     );
                     end(LOOK, NOZZLE[0] - var5.x, NOZZLE[1] - var5.y, NOZZLE[2] - var5.z, POINTS.light[var16], var0, 16384 + var12);
                     segment(var1, TrailPoints.index(var14), 16384 + var12, var11);
                  }
               }
            }

            boolean var42 = !var9.fromServer();
            double var43 = POS[0] - var5.x;
            double var15 = POS[1] - var5.y;
            double var17 = POS[2] - var5.z;
            double var19 = Math.sqrt(var43 * var43 + var15 * var15 + var17 * var17);
            double var21 = var0.air(var19, var15);
            float var23 = Mth.lerp(var0.partial(), var41.visPrev, var41.vis);
            Flame var24 = var42 && onboard(var9) ? null : var10.flame(POS[1]);
            double var25 = 0.0;
            double var27 = 0.0;
            if (var24 != null && var23 > 0.0F) {
               flameAt(var9, var3, -var41.airframe.nozzle(var10).z() + var24.middle(), var43, var15, var17, OUT);
               double var29 = OUT[0];
               double var31 = var0.air(var29, BACK[1]);
               double var33 = flameCore(var42, var0, var19);
               int var35 = var24.lightColor();
               float var36 = Mth.lerp(var0.partial(), var41.openPrev, var41.open);
               double var37 = var24.brightness() * var0.exposure();
               var1.light(
                  BACK[0],
                  BACK[1],
                  BACK[2],
                  var24.lightRadius(),
                  var37 * var31,
                  var31,
                  var0.pixel(),
                  channel(var35, 0),
                  channel(var35, 1),
                  channel(var35, 2),
                  var23 * var33,
                  var23 * var36,
                  LIGHT
               );
               var2.add(BACK[0], BACK[1], BACK[2], var24.lightRadius(), var37, Math.min(1.0, var37), channel(var35, 0), channel(var35, 1), channel(var35, 2));
               lit(
                  BACK[0],
                  BACK[1],
                  BACK[2],
                  -NOSE[0],
                  -NOSE[1],
                  -NOSE[2],
                  var24,
                  var0.camera(),
                  var9.phaseAge(var3) / 20.0,
                  flown(var9, var3, var9.phaseAge(var3))
               );
               var25 = 2.0 * LIGHT[0] / (var29 * var0.pixel());
               var27 = Math.min(1.0, LIGHT[2]) * var23 * var33;
               flames++;
               if (flameOf == null || var29 < flameD) {
                  flameOf = var41;
                  flameD = var29;
                  flameShare = var33;
                  flameCorePx = var25;
                  flameCoreAlpha = var27;
                  flameGlarePx = 2.0 * LIGHT[3] / (var29 * var0.pixel());
                  flameVeilPx = 2.0 * LIGHT[4] / (var29 * var0.pixel());
               }
            }

            if (!var42 || !(var19 < FarView.entityReach(var0.far()))) {
               double var44 = var41.look.size() / (var19 * var0.pixel());
               double var45 = modelShare(var44);
               if (var45 > 0.0 && var23 > 0.0F && inFrame(var0, var43, var15, var17, var19, 0.6 * var41.look.size())) {
                  var41.coarse = var41.coarse ? var44 < 48.0 : var44 < 40.0;
                  pose(var9, var3, var41.coarse);
                  if (!var1.model(var41.model, POSE, var43, var15, var17, var41.look.size(), var0.pixel(), var0.up(), (float)(var45 * var23 * var21))) {
                     var45 = 0.0;
                  }
               } else {
                  var45 = 0.0;
               }

               body(var41.look.area(), var19, var0.pixel(), OUT);
               int var46 = var41.look.color();
               float var34 = (float)(OUT[1] * var23 * var21 * (1.0 - var45));
               float var47 = var0.ambient();
               var1.disc(var43, var15, var17, OUT[0], channel(var46, 0) * var47, channel(var46, 1) * var47, channel(var46, 2) * var47, var34);
               double var48 = 2.0 * OUT[0] / (var19 * var0.pixel());
               flights++;
               COUNT[var9.weapon == null ? SAM : (var9.bomber ? B2 : var9.weapon.ordinal())]++;
               if (nearest == null || var19 < nearD) {
                  nearest = var41;
                  nearD = var19;
                  nearT = var21;
                  nearBody = var48;
                  nearBodyAlpha = var34;
                  nearFlame = var25;
                  nearFlameAlpha = var27;
                  nearModel = var45 > 0.0 ? var44 : 0.0;
                  nearCoarse = var41.coarse;
               }
            }
         }
      }
   }

   static void collectTrails(FarView var0, SmokePuffs.Out var1, double var2, TrailPoints var4, Air var5) {
      frame++;
      seen = var0;
      points = 0;
      Vec3 var6 = var0.camera();
      long var7 = var4.first();

      for (long var9 = var4.end(); var7 < var9; var7++) {
         int var11 = TrailPoints.index(var7);
         TrailModel.Trail var12 = var4.style[var11];
         if (var12 != null) {
            double var13 = Math.max(0.0, var2 - var4.birth[var11]);
            if (!(var13 >= var4.life[var11])) {
               FarFlightView.Far var15 = (FarFlightView.Far)BY_OWNER.get(var4.owner[var11]);
               double var16 = var15 != null && !var15.track.isDead() ? TrailModel.emerged(var15.framePath - var4.path[var11], var15.flame) : 1.0;
               LaunchCloud var18 = var4.cloud[var11];
               if (var18 != null && var15 != null && var15.cloud == var18 && var15.impinging && var15.cloudMotor != null) {
                  var4.column[var11] = (float)LaunchCloud.column(var15.cloudMotor, var15.framePath - var4.path[var11], var4.inverse[var11]);
               }

               double var19 = var18 == null ? 1.0 : var4.column[var11];
               TrailModel.look(
                  var12,
                  var13 / 20.0,
                  var4.inverse[var11],
                  var4.ice[var11] / 20.0F,
                  var4.wind[var11],
                  var4.excess[var11],
                  var4.rise[var11],
                  var4.brunt[var11],
                  var4.stability[var11],
                  var19 * var16,
                  LOOK
               );
               double var21 = var4.wind[var11] * Math.max(0.0, var13 - 9.000000000000002) / 20.0;
               if (var18 != null) {
                  BEND[0] = BEND[1] = BEND[2] = 0.0;
               } else {
                  bend(var4, var11, var12, var13);
               }

               end(
                  LOOK,
                  var4.x[var11] + var5.wind().x() * var21 + BEND[0] - var6.x,
                  var4.y[var11] + LOOK[2] + BEND[1] - var6.y,
                  var4.z[var11] + var5.wind().z() * var21 + BEND[2] - var6.z,
                  var4.light[var11],
                  var0,
                  var11
               );
               ESEED[var11] = var7 * 2685821657736338717L + 7146057691288625177L;
               EOWNER[var11] = var4.owner[var11];
               if (var4.last[var11]) {
                  EA[var11] = 0.0F;
                  EE[var11] = 0.0;
               }

               points++;
               long var23 = var4.prev[var11];
               if (var4.holds(var23) && DRAWN[TrailPoints.index(var23)] == frame) {
                  segment(var1, TrailPoints.index(var23), var11, var12);
               }
            }
         }
      }
   }

   private static boolean onboard(FlightTrack var0) {
      Minecraft var1 = Minecraft.getInstance();
      Entity var2 = var1.getCameraEntity();
      return var2 != null && var1.options.getCameraType().isFirstPerson() && var2.getUUID().equals(var0.id);
   }

   private static void pose(FlightTrack var0, double var1, boolean var3) {
      ProjectilePose var4 = POSE;
      var4.x = POS[0];
      var4.y = POS[1];
      var4.z = POS[2];
      var0.angles(var1, ANGLES);
      var4.yaw = ANGLES[0];
      var4.pitch = ANGLES[1];
      var4.roll = ANGLES[2];
      var4.phase = FlightPhase.byId(var0.phase(var1));
      var4.phaseAge = (float)var0.phaseAge(var1);
      var4.age = (float)var0.age(var1);
      var0.aim(var1, AIM);
      var4.aimX = AIM[0];
      var4.aimY = AIM[1];
      var4.aimZ = AIM[2];
      var4.coarse = var3;
   }

   private static double flown(FlightTrack var0, double var1, double var3) {
      double var5 = var1 - var3;
      if (!(var5 < var0.start()) && var0.covers(var5) && var0.predict(var1, FLOWN_AT)) {
         double var7 = FLOWN_AT[0];
         double var9 = FLOWN_AT[1];
         double var11 = FLOWN_AT[2];
         var0.at(var5, FLOWN_AT);
         return Math.sqrt(
            (var7 - FLOWN_AT[0]) * (var7 - FLOWN_AT[0]) + (var9 - FLOWN_AT[1]) * (var9 - FLOWN_AT[1]) + (var11 - FLOWN_AT[2]) * (var11 - FLOWN_AT[2])
         );
      } else {
         return Double.POSITIVE_INFINITY;
      }
   }

   static void lit(double var0, double var2, double var4, double var6, double var8, double var10, Flame var12, Vec3 var13, double var14, double var16) {
      double var18 = var12.lightRadius();
      double var20 = var12.brightness() * var18 * var18 / Math.max(var0 * var0 + var2 * var2 + var4 * var4, var18 * var18);
      litEye += var20;
      int var22 = lit;
      if (lit >= 16) {
         var22 = 0;

         for (int var23 = 1; var23 < 16; var23++) {
            if (LIT_W[var23] < LIT_W[var22]) {
               var22 = var23;
            }
         }

         if (var20 <= LIT_W[var22]) {
            return;
         }
      } else {
         lit++;
      }

      LIT_W[var22] = var20;
      ClientLevel var37 = level;
      double var24 = var37 == null ? Double.NaN : ground(var37, var0 + var13.x, var4 + var13.z);
      int var26 = 10 * var22;
      LIT[var26] = var0;
      LIT[var26 + 1] = var2;
      LIT[var26 + 2] = var4;
      LIT[var26 + 3] = var6;
      LIT[var26 + 4] = var8;
      LIT[var26 + 5] = var10;
      LIT[var26 + 6] = Double.isNaN(var24) ? var18 : Math.max(var18, var2 + var13.y - var24);
      double var27 = var12.middle();
      double var29 = var0 - var6 * var27 + var13.x;
      double var31 = var2 - var8 * var27 + var13.y;
      double var33 = var4 - var10 * var27 + var13.z;
      double var35 = var37 != null && !(var8 > -1.0E-6) ? floorBelow(var37, var29, var31, var33) : Double.NaN;
      if (Double.isNaN(var35) && var37 != null && var8 <= -1.0E-6) {
         var35 = ground(var37, var29, var33);
      }

      LIT[var26 + 7] = Double.isNaN(var35) ? Double.POSITIVE_INFINITY : Math.max(0.0, var31 - var35) / -var8;
      LIT[var26 + 8] = var14;
      LIT[var26 + 9] = var16;
      LIT_FLAME[var22] = var12;
   }

   static double floorBelow(ClientLevel var0, double var1, double var3, double var5) {
      int var7 = Mth.floor(var1);
      int var8 = Mth.floor(var3);
      int var9 = Mth.floor(var5);
      if (var0.getChunkSource().getChunkNow(var7 >> 4, var9 >> 4) == null) {
         return Double.NaN;
      } else {
         for (int var10 = 1; var10 <= 64 && var8 - var10 >= var0.getMinBuildHeight(); var10++) {
            BlockState var11 = var0.getBlockState(FLOOR.set(var7, var8 - var10, var9));
            if (Types.MOTION_BLOCKING.isOpaque().test(var11)) {
               return var8 - var10 + 1;
            }
         }

         return Double.NaN;
      }
   }

   static void heat(HeatPass.Frame var0, double var1) {
      for (int var3 = 0; var3 < lit; var3++) {
         int var4 = 10 * var3;
         var0.jet(LIT[var4], LIT[var4 + 1], LIT[var4 + 2], LIT[var4 + 3], LIT[var4 + 4], LIT[var4 + 5], LIT_FLAME[var3], var1, LIT[var4 + 6], LIT[var4 + 7]);
         var0.exhaust(
            LIT[var4], LIT[var4 + 1], LIT[var4 + 2], LIT[var4 + 3], LIT[var4 + 4], LIT[var4 + 5], LIT_FLAME[var3], LIT[var4 + 7], LIT[var4 + 8], LIT[var4 + 9]
         );
         LIT_FLAME[var3] = null;
      }

      flamesAtEye = litEye;
      lit = 0;
      litEye = 0.0;
   }

   static double flamesAtEye() {
      return flamesAtEye;
   }

   static boolean inFrame(FarView var0, double var1, double var3, double var5, double var7, double var9) {
      double var11 = var0.edge() + Math.asin(Math.min(1.0, var9 / var7));
      if (var11 >= Math.PI) {
         return true;
      } else {
         Vector3f var13 = var0.forward();
         return (var1 * var13.x() + var3 * var13.y() + var5 * var13.z()) / var7 >= Math.cos(var11);
      }
   }

   static double flameCore(boolean var0, FarView var1, double var2) {
      return var0 ? var1.farShare(var2) : 1.0;
   }

   private static void flameAt(FlightTrack var0, double var1, double var3, double var5, double var7, double var9, double[] var11) {
      var0.angles(var1, ANGLES);
      double var12 = Math.toRadians(ANGLES[0]);
      double var14 = Math.toRadians(ANGLES[1]);
      double var16 = -Math.sin(var12) * Math.cos(var14);
      double var18 = -Math.sin(var14);
      double var20 = Math.cos(var12) * Math.cos(var14);
      NOSE[0] = var16;
      NOSE[1] = var18;
      NOSE[2] = var20;
      BACK[0] = var5 - var16 * var3;
      BACK[1] = var7 - var18 * var3;
      BACK[2] = var9 - var20 * var3;
      var11[0] = Math.max(0.001, Math.sqrt(BACK[0] * BACK[0] + BACK[1] * BACK[1] + BACK[2] * BACK[2]));
   }

   private static void end(double[] var0, double var1, double var3, double var5, int var7, FarView var8, int var9) {
      double var10 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
      double var12 = var8.air(var10, var3);
      ribbon(var0[0], var10, var8.pixel(), OUT);
      float var14 = (float)FlameModel.srgb(var0[3]) * 0.76F;
      EX[var9] = var1;
      EY[var9] = var3;
      EZ[var9] = var5;
      EH[var9] = OUT[0];
      EA[var9] = (float)(var0[1] * OUT[1] * var12);
      ER[var9] = var14;
      EG[var9] = var14;
      EB[var9] = var14;
      EL[var9] = var7;
      EW[var9] = var0[0];
      ES[var9] = var0[4];
      EE[var9] = var0[5];
      EO[var9] = var0[6];
      DRAWN[var9] = frame;
   }

   private static void bend(TrailPoints var0, int var1, TrailModel.Trail var2, double var3) {
      int var5 = (int)Math.floor(var3);
      int var6 = 6 * var1;
      float[] var7 = var0.bend;
      if (var0.bendAge[var1] != var5) {
         if (var0.bendAge[var1] == var5 - 1) {
            System.arraycopy(var7, var6 + 3, var7, var6, 3);
         } else {
            wanderAt(var0, var1, var2, var5);
            var7[var6] = (float)BEND[0];
            var7[var6 + 1] = (float)BEND[1];
            var7[var6 + 2] = (float)BEND[2];
         }

         wanderAt(var0, var1, var2, var5 + 1);
         var7[var6 + 3] = (float)BEND[0];
         var7[var6 + 4] = (float)BEND[1];
         var7[var6 + 5] = (float)BEND[2];
         var0.bendAge[var1] = var5;
      }

      double var8 = var3 - var5;
      BEND[0] = var7[var6] + (var7[var6 + 3] - var7[var6]) * var8;
      BEND[1] = var7[var6 + 1] + (var7[var6 + 4] - var7[var6 + 1]) * var8;
      BEND[2] = var7[var6 + 2] + (var7[var6 + 5] - var7[var6 + 2]) * var8;
   }

   private static void wanderAt(TrailPoints var0, int var1, TrailModel.Trail var2, int var3) {
      TrailModel.wander(
         4354685564936845354L ^ var0.owner[var1] * -7046029254386353131L,
         var0.path[var1],
         var3 / 20.0,
         var0.stability[var1],
         var0.wind[var1],
         spacing(var0, var1, var2),
         var0.clearance[var1],
         BEND
      );
   }

   private static double spacing(TrailPoints var0, int var1, TrailModel.Trail var2) {
      long var3 = var0.prev[var1];
      if (!var0.holds(var3)) {
         return var2.step() / (20.0 * var0.inverse[var1]);
      } else {
         int var5 = TrailPoints.index(var3);
         return Math.sqrt(sq(var0.x[var1] - var0.x[var5]) + sq(var0.y[var1] - var0.y[var5]) + sq(var0.z[var1] - var0.z[var5]));
      }
   }

   private static void segment(SmokePuffs.Out var0, int var1, int var2, TrailModel.Trail var3) {
      FarView var4 = seen;
      if (var4 != null) {
         TA.set(EX[var1], EY[var1], EZ[var1], ES[var1], EE[var1], EW[var1], EH[var1], EA[var1], EL[var1]);
         TB.set(EX[var2], EY[var2], EZ[var2], ES[var2], EE[var2], EW[var2], EH[var2], EA[var2], EL[var2]);
         JOINT[0] = ACROSS[var1] == frame ? NX[var1] : Float.NaN;
         JOINT[1] = NY[var1];
         JOINT[2] = NZ[var1];
         double var5 = 0.5 * (EO[var1] + EO[var2]);
         float var7 = SmokePuffs.tubeColour(var5);
         int var8 = line(
            var4,
            var0,
            TA,
            TB,
            (ER[var1] + ER[var2]) * 0.5F,
            (EG[var1] + EG[var2]) * 0.5F,
            (EB[var1] + EB[var2]) * 0.5F,
            var7,
            var7,
            var7,
            SmokePuffs.tubeShade(var5),
            var3.sigma0(),
            ESEED[var1],
            EOWNER[var1],
            JOINT
         );
         if (var8 == 0) {
            ACROSS[var2] = 0;
         }

         if (var8 == 2) {
            NX[var2] = JOINT[0];
            NY[var2] = JOINT[1];
            NZ[var2] = JOINT[2];
            ACROSS[var2] = frame;
         }
      }
   }

   static int line(
      FarView var0,
      SmokePuffs.Out var1,
      FarFlightView.Tube var2,
      FarFlightView.Tube var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      double var10,
      double var12,
      long var14,
      long var16,
      float[] var18
   ) {
      double var19 = var3.x - var2.x;
      double var21 = var3.y - var2.y;
      double var23 = var3.z - var2.z;
      double var25 = FarSprites.distance(var2.x, var2.y, var2.z, var19, var21, var23);
      double var27 = puffShare(Math.max(var2.width, var3.width), var25, var0.pixel());
      double var29 = 0.5 * Math.sqrt(var19 * var19 + var21 * var21 + var23 * var23) + 9.0 * Math.max(var2.sigma, var3.sigma);
      double var31 = var2.x + 0.5 * var19;
      double var33 = var2.y + 0.5 * var21;
      double var35 = var2.z + 0.5 * var23;
      double var37 = Math.sqrt(var31 * var31 + var33 * var33 + var35 * var35);
      if (var27 > 0.0 && (var37 <= var29 || inFrame(var0, var31, var33, var35, var37, var29))) {
         int var39 = SmokePuffs.tube(
            var0,
            var1,
            var2.x,
            var2.y,
            var2.z,
            var2.sigma,
            var2.e,
            var2.width,
            var3.x,
            var3.y,
            var3.z,
            var3.sigma,
            var3.e,
            var3.width,
            var7,
            var8,
            var9,
            var10,
            var12,
            var14,
            stride,
            0.5 * (var2.shown + var3.shown),
            var16
         );
         clubs += var39 < 0 ? -var39 - 1 : var39;
      }

      int var40 = var27 <= 0.0 ? strip(var0, var1, var2, var3, var4, var5, var6, var18) : ribbonPart(var0, var1, var2, var3, var4, var5, var6, var18);
      return var40 == 1 && var27 >= 1.0 ? 0 : var40;
   }

   private static double distanceAt(FarFlightView.Tube var0, FarFlightView.Tube var1, double var2) {
      double var4 = var0.x + (var1.x - var0.x) * var2;
      double var6 = var0.y + (var1.y - var0.y) * var2;
      double var8 = var0.z + (var1.z - var0.z) * var2;
      return Math.sqrt(var4 * var4 + var6 * var6 + var8 * var8);
   }

   private static double pixelsAt(FarFlightView.Tube var0, FarFlightView.Tube var1, double var2, double var4) {
      return (var0.width + (var1.width - var0.width) * var2) / Math.max(distanceAt(var0, var1, var2) * var4, 1.0E-9);
   }

   private static int ribbonPart(
      FarView var0, SmokePuffs.Out var1, FarFlightView.Tube var2, FarFlightView.Tube var3, float var4, float var5, float var6, float[] var7
   ) {
      double var8 = var0.pixel();
      if (pixelsAt(var2, var3, 0.0, var8) >= 4.8 && pixelsAt(var2, var3, 1.0, var8) >= 4.8) {
         return 1;
      } else {
         int var10 = knots(var2, var3, var8);
         int var11 = 1;
         FarFlightView.Tube var12 = null;

         for (int var13 = 0; var13 < var10; var13++) {
            double var14 = KNOT_U[var13];
            FarFlightView.Tube var16 = KNOT_P[var13] < 4.8 ? knot(var2, var3, var14, var8, var13) : null;
            if (var13 > 0 && (var12 != null || var16 != null)) {
               double var17 = KNOT_U[var13 - 1];
               if (var12 == null) {
                  var7[0] = Float.NaN;
                  var12 = cut(var2, var3, crossing(var2, var3, var14, var17, var8), var8, KNOT_TUBES[KNOT_TUBES.length - 1]);
               }

               FarFlightView.Tube var19 = var16 != null
                  ? var16
                  : cut(var2, var3, crossing(var2, var3, var17, var14, var8), var8, KNOT_TUBES[KNOT_TUBES.length - 1]);
               var11 = strip(var0, var1, var12, var19, var4, var5, var6, var7);
               if (var16 == null || var11 != 2) {
                  var7[0] = Float.NaN;
               }
            }

            var12 = var16;
         }

         return var12 != null ? var11 : 1;
      }
   }

   private static int knots(FarFlightView.Tube var0, FarFlightView.Tube var1, double var2) {
      double var4 = 0.0;
      double var6 = 1.0;
      double var8 = (Math.sqrt(5.0) - 1.0) / 2.0;
      double var10 = var6 - var8 * (var6 - var4);
      double var12 = var4 + var8 * (var6 - var4);
      double var14 = pixelsAt(var0, var1, var10, var2);
      double var16 = pixelsAt(var0, var1, var12, var2);

      for (int var18 = 0; var18 < 40; var18++) {
         if (var14 < var16) {
            var4 = var10;
            var10 = var12;
            var14 = var16;
            var12 = var4 + var8 * (var6 - var4);
            var16 = pixelsAt(var0, var1, var12, var2);
         } else {
            var6 = var12;
            var12 = var10;
            var16 = var14;
            var10 = var6 - var8 * (var6 - var4);
            var14 = pixelsAt(var0, var1, var10, var2);
         }
      }

      double var30 = 0.5 * (var4 + var6);
      double var20 = Math.sqrt(sq(var1.x - var0.x) + sq(var1.y - var0.y) + sq(var1.z - var0.z));
      double var22 = distanceAt(var0, var1, var30) / Math.max(var20, 1.0E-9);
      int var24 = 0;
      KNOT_U[var24++] = 0.0;

      for (int var25 = KNOT_STEPS.length - 1; var25 >= 0; var25--) {
         var24 = knot(var24, var30 - KNOT_STEPS[var25] * var22);
      }

      var24 = knot(var24, var30);

      for (double var28 : KNOT_STEPS) {
         var24 = knot(var24, var30 + var28 * var22);
      }

      var24 = knot(var24, 1.0);
      if (KNOT_U[var24 - 1] < 1.0) {
         KNOT_U[var24 - 1] = 1.0;
      }

      for (int var35 = 0; var35 < var24; var35++) {
         KNOT_P[var35] = pixelsAt(var0, var1, KNOT_U[var35], var2);
      }

      return var24;
   }

   private static int knot(int var0, double var1) {
      if (!(var1 <= KNOT_U[var0 - 1] + 1.0E-4) && !(var1 > 1.0)) {
         if (var1 > 0.9999) {
            var1 = 1.0;
         }

         KNOT_U[var0] = var1;
         return var0 + 1;
      } else {
         return var0;
      }
   }

   private static FarFlightView.Tube knot(FarFlightView.Tube var0, FarFlightView.Tube var1, double var2, double var4, int var6) {
      return var2 <= 0.0 ? var0 : (var2 >= 1.0 ? var1 : cut(var0, var1, var2, var4, KNOT_TUBES[var6]));
   }

   private static double crossing(FarFlightView.Tube var0, FarFlightView.Tube var1, double var2, double var4, double var6) {
      double var8 = var2;
      double var10 = var4;

      for (int var12 = 0; var12 < 20; var12++) {
         double var13 = 0.5 * (var8 + var10);
         if (pixelsAt(var0, var1, var13, var6) < 4.8) {
            var8 = var13;
         } else {
            var10 = var13;
         }
      }

      return var8;
   }

   private static FarFlightView.Tube cut(FarFlightView.Tube var0, FarFlightView.Tube var1, double var2, double var4, FarFlightView.Tube var6) {
      double var7 = var0.x + (var1.x - var0.x) * var2;
      double var9 = var0.y + (var1.y - var0.y) * var2;
      double var11 = var0.z + (var1.z - var0.z) * var2;
      double var13 = var0.width + (var1.width - var0.width) * var2;
      ribbon(var13, Math.sqrt(var7 * var7 + var9 * var9 + var11 * var11), var4, CUT_HALF);
      var6.set(
            var7,
            var9,
            var11,
            var0.sigma + (var1.sigma - var0.sigma) * var2,
            var0.e + (var1.e - var0.e) * var2,
            var13,
            CUT_HALF[0],
            var0.alpha + (var1.alpha - var0.alpha) * (float)var2,
            var2 < 0.5 ? var0.light : var1.light
         )
         .shown = var0.shown + (var1.shown - var0.shown) * var2;
      return var6;
   }

   private static int strip(
      FarView var0, SmokePuffs.Out var1, FarFlightView.Tube var2, FarFlightView.Tube var3, float var4, float var5, float var6, float[] var7
   ) {
      double var8 = var0.pixel();
      double var10 = 1.0 - puffShare(var2.width, Math.sqrt(var2.x * var2.x + var2.y * var2.y + var2.z * var2.z), var8);
      double var12 = 1.0 - puffShare(var3.width, Math.sqrt(var3.x * var3.x + var3.y * var3.y + var3.z * var3.z), var8);
      if (var10 <= 0.0 && var12 <= 0.0) {
         return 1;
      } else {
         return SmokePuffs.ribbon(
               var0,
               var1,
               var2.x,
               var2.y,
               var2.z,
               var2.half,
               var2.alpha * (float)var10,
               var2.light,
               var3.x,
               var3.y,
               var3.z,
               var3.half,
               var3.alpha * (float)var12,
               var3.light,
               var4,
               var5,
               var6,
               var7
            )
            ? 2
            : 1;
      }
   }

   static void budget() {
      if (clubs > 3000) {
         stride = Math.min(stride * Math.max(1.1, clubs / 3000.0), 128.0);
      } else if (clubs < 1500) {
         stride = Math.max(1.0, stride / 1.02);
      }

      clubs = 0;
   }

   static double modelShare(double var0) {
      double var2 = (var0 - 2.0) / 1.0;
      var2 = Math.max(0.0, Math.min(1.0, var2));
      return var2 * var2 * (3.0 - 2.0 * var2);
   }

   static void body(double var0, double var2, double var4, double[] var6) {
      Sight.body(Math.sqrt(var0 / Math.PI), var2, var4, var6);
   }

   static double puffShare(double var0, double var2, double var4) {
      double var6 = var0 / Math.max(var2 * var4, 1.0E-9);
      double var8 = Mth.clamp((var6 - 2.4) / 2.4, 0.0, 1.0);
      return var8 * var8 * (3.0 - 2.0 * var8);
   }

   static void ribbon(double var0, double var2, double var4, double[] var6) {
      double var7 = var0 / 2.0;
      double var9 = 0.75 * var4 * var2;
      var6[0] = Math.max(var7, var9) * 2.74;
      var6[1] = var7 >= var9 ? 1.0 : var7 / var9;
   }

   private static double sq(double var0) {
      return var0 * var0;
   }

   private static float channel(int var0, int var1) {
      return (var0 >> 16 - 8 * var1 & 0xFF) / 255.0F;
   }

   static boolean isEmpty() {
      return active == 0 && POINTS.isEmpty();
   }

   public static String describe() {
      if (!isEmpty() && (flights != 0 || points != 0 || flames != 0)) {
         StringBuilder var0 = new StringBuilder("projectiles ").append(flights);
         if (flights > 0) {
            var0.append(" (");
            String var1 = "";

            for (int var2 = 0; var2 < COUNT.length; var2++) {
               if (COUNT[var2] != 0) {
                  var0.append(var1).append(var2 == SAM ? "sam" : (var2 == B2 ? "b2" : WeaponType.byId(var2).getSerializedName())).append(' ').append(COUNT[var2]);
                  var1 = ", ";
               }
            }

            var0.append(')');
         }

         FarFlightView.Far var13 = nearest;
         if (var13 != null) {
            var0.append(
               String.format(Locale.ROOT, "; nearest %s: %.0f blocks, t %.2f, body %.1f px α %.2f", name(var13.track), nearD, nearT, nearBody, nearBodyAlpha)
            );
            if (nearModel > 0.0) {
               var0.append(String.format(Locale.ROOT, ", model %.1f px (%s)", nearModel, nearCoarse ? "coarse" : "full"));
            }

            if (nearFlame > 0.0) {
               var0.append(String.format(Locale.ROOT, ", flame %.1f px α %.2f", nearFlame, nearFlameAlpha));
            }

            if (var13.visTarget < 1.0F) {
               var0.append(", behind terrain");
            }
         }

         FarFlightView.Far var14 = flameOf;
         if (var14 != null) {
            var0.append(
               String.format(
                  Locale.ROOT,
                  "; flames %d, nearest %s (%s): %.0f blocks, core %.1f px α %.2f share %.2f, glare %.1f px, veil %.1f px",
                  flames,
                  name(var14.track),
                  var14.track.fromServer() ? "packets" : "entity",
                  flameD,
                  flameCorePx,
                  flameCoreAlpha,
                  flameShare,
                  flameGlarePx,
                  flameVeilPx
               )
            );
         }

         int var3 = 0;
         int var4 = 0;
         int var5 = 0;
         double var6 = 0.0;

         for (long var8 = POINTS.first(); var8 < POINTS.end(); var8++) {
            int var10 = TrailPoints.index(var8);
            if (DRAWN[var10] == frame && POINTS.style[var10] != null) {
               if (POINTS.style[var10].motor() == ClientWeaponSpec.SAM_SUSTAIN) {
                  var3++;
                  double var11 = Math.sqrt(sq(EX[var10]) + sq(EY[var10]) + sq(EZ[var10]));
                  if (seen != null && var11 > 0.0 && inFrame(seen, EX[var10], EY[var10], EZ[var10], var11, 0.0)) {
                     var5++;
                     var6 = Math.max(var6, (double)EA[var10]);
                  }
               }

               if (POINTS.style[var10].motor() == ClientWeaponSpec.SAM_BOOST) {
                  var4++;
               }
            }
         }

         return var0.append("; trail ")
            .append(points)
            .append(" points (SAM boost ")
            .append(var4)
            .append(", sustain ")
            .append(var3)
            .append(", sustain axis in view cone ")
            .append(var5)
            .append(String.format(Locale.ROOT, ", alpha max %.3f)", var6))
            .toString();
      } else {
         return "";
      }
   }

   static void reset() {
      flamesAtEye = 0.0;
      lit = 0;
      litEye = 0.0;
      stride = 1.0;
      clubs = 0;
      FARS.clear();
      BY_TRACK.clear();
      BY_OWNER.clear();
      POINTS.clear();
      active = 0;
      flights = 0;
      points = 0;
      nearest = null;
      flames = 0;
      flameOf = null;
      level = null;
      heights = null;

      for (LaunchCloud var1 : CLOUDS) {
         var1.end();
      }

      CLOUDS.clear();
   }

   static {
      for (int var0 = 0; var0 < KNOT_TUBES.length; var0++) {
         KNOT_TUBES[var0] = new FarFlightView.Tube();
      }
   }

   static final class Far {
      final FlightTrack track;
      final ClientWeaponSpec.ClientAirframe airframe;
      final ClientWeaponSpec.FarLook look;
      @Nullable
      final ThrustCurve thrust;
      final WeaponModels.Look model;
      final int owner;
      long seen;
      long cursor = -1L;
      boolean started;
      final long[] chain = new long[4];
      long chainTick;
      @Nullable
      TrailModel.Trail style;
      List<ClientWeaponSpec.At> nozzles = List.of();
      boolean booster;
      float visPrev = 1.0F;
      float vis = 1.0F;
      float visTarget = 1.0F;
      float openPrev = 1.0F;
      float open = 1.0F;
      float openTarget = 1.0F;
      boolean sighted;
      boolean coarse = true;
      @Nullable
      LaunchCloud cloud;
      boolean impinging;
      @Nullable
      Motor cloudMotor;
      double path;
      double flame;
      double framePath;

      Far(FlightTrack var1, int var2) {
         this.track = var1;
         this.owner = var2;
         this.airframe = var1.weapon == null ? ClientWeaponSpec.INTERCEPTOR : ClientWeaponSpec.of(var1.weapon).airframe(!var1.bomber);
         this.look = this.airframe.far();
         this.thrust = var1.weapon == null ? null : var1.weapon.spec().airframe().thrust();
         this.model = this.airframe.model();
         Arrays.fill(this.chain, -1L);
      }

      void restart() {
         this.started = false;
         Arrays.fill(this.chain, -1L);
      }
   }

   @FunctionalInterface
   interface Launch {
      void at(FarFlightView.Far var1, long var2, ClientWeaponSpec.Stage var4);
   }

   @FunctionalInterface
   interface Light {
      int at(double var1, double var3, double var5);
   }

   static final class Tube {
      double x;
      double y;
      double z;
      double sigma;
      double e;
      double width;
      double half;
      float alpha;
      int light;
      double shown = 1.0;

      FarFlightView.Tube set(double var1, double var3, double var5, double var7, double var9, double var11, double var13, float var15, int var16) {
         this.x = var1;
         this.y = var3;
         this.z = var5;
         this.sigma = var7;
         this.e = var9;
         this.width = var11;
         this.half = var13;
         this.alpha = var15;
         this.light = var16;
         this.shown = 1.0;
         return this;
      }
   }
}
