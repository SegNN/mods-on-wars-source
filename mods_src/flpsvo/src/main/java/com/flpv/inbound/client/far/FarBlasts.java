package com.flpv.inbound.client.far;

import com.flpv.inbound.client.fx.BlastSource;
import com.flpv.inbound.client.fx.BlastTime;
import com.flpv.inbound.client.fx.ClientAir;
import com.flpv.inbound.client.fx.layer.FxAtlas;
import com.flpv.inbound.client.fx.layer.FxLights;
import com.flpv.inbound.client.fx.layer.HeatPass;
import com.flpv.inbound.client.fx.layer.WaterDecal;
import com.flpv.inbound.client.fx.smoke.BlastTarget;
import com.flpv.inbound.client.fx.smoke.CloudModel;
import com.flpv.inbound.client.fx.smoke.Ejecta;
import com.flpv.inbound.client.fx.smoke.GroundDust;
import com.flpv.inbound.client.fx.smoke.SmokeBounds;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.client.fx.smoke.WaterBlast;
import com.flpv.inbound.client.nuclear.NukePall;
import com.flpv.inbound.client.sound.BlastSounds;
import com.flpv.inbound.client.sound.Outdoor;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.model.ChemicalFront;
import com.flpv.inbound.nuclear.model.CraterModel;
import com.flpv.inbound.nuclear.model.ShockOptics;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.util.LocalWind;
import com.flpv.inbound.warhead.BuriedBlast;
import com.flpv.inbound.warhead.GroundMaterial;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class FarBlasts {
   public static final double NEAR = 640.0;
   static final int CAP = 256;
   static final int RETRACE = 20;
   static final int TRACES_PER_TICK = 16;
   static final int CLEARS_PER_TICK = 8;
   static final int RING_RAYS = 6;
   static final double RING = 0.7;
   private static final double[] DISC = new double[3];
   static final double LIFT = 1.5;
   static final double BEHIND = 0.001;
   static final double HALO_SIZE = 3.0;
   public static final double BALL_LIFT = 0.45;
   static final double CLOUD_ALBEDO = 0.7;
   static final double SKY_SPREAD = 1.0;
   static final double SKY_PEAK = 0.45;
   static final double SKY_CLEAR = 0.45;
   static final double SKY_LOW = 40.0;
   private static final ArrayDeque<FarBlasts.Event> EVENTS = new ArrayDeque<>();
   private static final ArrayDeque<FarBlasts.Event> SOUNDS = new ArrayDeque<>();
   private static final double[] POINT = new double[2];
   private static final double[] LIGHT = new double[5];
   private static final double[] BB = new double[4];
   private static final double[] BRIGHTEST = new double[5];
   private static final float[] TINT = new float[3];
   private static long clock;
   private static Outdoor.Heard lastHeard;
   private static double lastDistance;
   private static long lastDelay;
   private static final float[] DARK = new float[64];
   private static final float[] FOAM = new float[64];
   private static final double[] WEIGHT = new double[4];
   private static final Vector4f COLUMN = new Vector4f();
   static final double FRONT_SECONDS = 6.0;

   private FarBlasts() {
   }

   public static void residue(final S2C.Blast var0) {
      final ClientLevel var1 = Minecraft.getInstance().level;
      if (var1 != null) {
         final Vec3 var2 = var0.pos();
         final long var3 = BlastTime.ticks();
         double var5 = var0.chargeOverrideKg();
         final double var7 = Math.min(70.0, 25.0 + 4.0 * Math.cbrt(var5));
         final double var9 = Math.min(55.0, 4.0 + 3.5 * Math.cbrt(var5));
         final float[] var11 = dustColour(GroundMaterial.byId(var0.material()));

         for (int var12 = 0; var12 < var11.length; var12++) {
            var11[var12] = SmokeGrid.dustAlbedo(var11[var12]);
         }

         SmokeGrid.add(new SmokeGrid.Source() {
            @Override
            public boolean volume() {
               return true;
            }

            @Override
            public double age(double var1x) {
               return BlastTime.seconds(BlastTime.ticks(), var3, 20.0 * (var1x - SmokeGrid.seconds(0.0F)));
            }

            @Override
            public boolean ended() {
               return var1 != Minecraft.getInstance().level || this.age(SmokeGrid.seconds(0.0F)) >= var7;
            }

            @Override
            public boolean bounds(double var1x, SmokeBounds var3x) {
               var3x.puff(var2.x, var2.y + 3.0, var2.z, var9, 5.0);
               return true;
            }

            @Override
            public boolean emit(double var1x, SmokeGrid.Sink var3x) {
               double var4 = this.age(var1x);
               if (this.ended()) {
                  return false;
               } else {
                  var3x.look(SmokeGrid.Look.SMOKE, 0.0);
                  FarBlasts.settleDust(var4, var7, var9, var0.seed(), var2.x, var2.y, var2.z, var11[0], var11[1], var11[2], var3x);
                  return true;
               }
            }
         });
      }
   }

   private static void settleDust(
      double var0, double var2, double var4, long var6, double var8, double var10, double var12, float var14, float var15, float var16, SmokeGrid.Sink var17
   ) {
      if (!(var0 < 0.0) && !(var0 >= var2)) {
         double var18 = var0 / var2;
         double var20 = var4 * (0.35 + 0.65 * (1.0 - Math.exp(-var0 / 3.0)));
         double var22 = Math.min(5.0, 1.5 + var4 * 0.055) * (1.0 - 0.35 * var18);
         double var24 = Math.min(1.0, var0 * 2.0) * (1.0 - var18 * var18);
         double var26 = var20 * var20 * 1.8 * var24 / SmokeGrid.dustK(var14, var15, var16);

         for (int var28 = 0; var28 < 9; var28++) {
            double var29 = var28 * Math.PI / 4.0 + (var6 & 255L) * 0.024;
            double var31 = var28 == 8 ? 0.0 : 0.55 + 0.08 * Math.sin(var28 * 13.7);
            var17.blob(
               var8 + Math.cos(var29) * var20 * var31,
               var10 + var22 * 0.65,
               var12 + Math.sin(var29) * var20 * var31,
               Math.max(1.0, var20 * 0.32),
               var22,
               0.0,
               var26 / 9.0,
               0.0,
               var14,
               var15,
               var16,
               280.0,
               0.0
            );
         }
      }
   }

   public static float[] dustColour(GroundMaterial var0) {
      if (var0 != GroundMaterial.SAND && var0 != GroundMaterial.SNOW) {
         double[] var1 = NukePall.DUST;
         return new float[]{(float)var1[0], (float)var1[1], (float)var1[2]};
      } else {
         return new float[]{var0.r, var0.g, var0.b};
      }
   }

   @Nullable
   static Ejecta curtain(CloudModel var0, BlastSource var1) {
      BlastTarget var2 = var0.target;
      if (var2.family() == BlastTarget.Family.SOIL && !var1.underground() && !(var1.chargeKg() <= 0.0)) {
         double var3 = CraterModel.chargeRadius(var1.chargeKg(), var2.material().soil());
         Ejecta var5 = new Ejecta(var3, var2.ballistic(var1.chargeKg()), var2.matter().clods);
         return var5.grains > 0.0 ? var5 : null;
      } else {
         return null;
      }
   }

   static void curtainClubs(
      Ejecta var0, double var1, long var3, double var5, double var7, double var9, double var11, float var13, float var14, float var15, SmokeGrid.Sink var16
   ) {
      var16.look(SmokeGrid.Look.EJECTA, FxAtlas.lifeFrame(SmokeGrid.Look.EJECTA, var1 / Math.max(var0.settled, 0.001)));
      var0.jets(
         var1,
         var3,
         (var12, var14x, var16x, var18, var20, var22, var24, var26) -> var16.segment(
            var5 + var12, var7 + var14x, var9 + var16x, var18, var20, var22, var24, var24, 0.0, var26 * var11, 0.0, var13, var14, var15, 288.15, 0.0
         )
      );
      var16.look(SmokeGrid.Look.SMOKE, 0.0);
   }

   static float mix(float var0, float var1, double var2) {
      return (float)(var1 + (var0 - var1) * Mth.clamp(var2, 0.0, 1.0));
   }

   static BlastTarget target(S2C.Blast var0, GroundMaterial var1, double var2, double var4) {
      return var0.support()
         .map(
            var2x -> BlastTarget.of(
               var1, var2x.loose(), var2x.slab(), var2x.breach(), var0.pos().subtract(var2x.normal().scale(var2x.lift())), var2x.normal()
            )
         )
         .orElseGet(() -> BlastTarget.of(var1, var2, var4));
   }

   public static boolean near(Vec3 var0) {
      return camera().distanceTo(var0) <= 640.0;
   }

   @Nullable
   public static CloudModel add(S2C.Blast var0) {
      ClientLevel var1 = Minecraft.getInstance().level;
      if (var1 == null) {
         return null;
      } else {
         Vec3 var2 = var0.pos();
         BlastSource var3 = BlastSource.of(var0);
         GroundMaterial var4 = GroundMaterial.byId(var0.material());
         if (var0.kind() == 2) {
            BuriedBlast var8 = BlastSource.law(var2.y, var0.surfaceY());
            if (!var8.breaches()) {
               return null;
            } else {
               Vec3 var6 = new Vec3(var2.x, var0.surfaceY(), var2.z);
               CloudModel var9 = CloudModel.buried(var3, air(var1, var2), var8, var4.isWater(), ground(var1, var6));
               return cloud(var1, var3, var9, var6, var4, var0.seed());
            }
         } else {
            double var5 = overSurface(var1, var2);
            BlastTarget var7 = target(var0, var4, var3.chargeKg(), var5);
            return cloud(var1, var3, new CloudModel(var3, air(var1, var2), var7, var5, ground(var1, var2)), var2, var4, var0.seed());
         }
      }
   }

   public static CloudModel cloud(ClientLevel var0, BlastSource var1, CloudModel var2, Vec3 var3, GroundMaterial var4, long var5) {
      return cloud(var0, var1, var2, var3, var4, var5, var1);
   }

   public static CloudModel cloud(ClientLevel var0, BlastSource var1, CloudModel var2, Vec3 var3, GroundMaterial var4, long var5, BlastSource var7) {
      FarBlasts.Event var8 = new FarBlasts.Event(var0, var1, var2, var3.x, var3.y, var3.z, var4, var5, near(var3), var7);
      trace(var8, FarTerrain.of(var0), camera());
      clear(var8, camera(), 0.0);
      admit(EVENTS, var8, 256, var0x -> {
         var0x.alive = false;
         if (var0x.soundPending) {
            SOUNDS.addLast(var0x);
         }
      });
      SmokeGrid.add(var8);
      return var2;
   }

   static <E> void admit(ArrayDeque<E> var0, E var1, int var2, Consumer<E> var3) {
      if (var0.size() >= var2) {
         var3.accept(var0.pollFirst());
      }

      var0.addLast(var1);
   }

   public static double arrivalTicks(@Nullable ChemicalFront var0, double var1) {
      return var0 == null ? var1 / 17.15 : 20.0 * var0.arrivalSeconds(var1);
   }

   @Nullable
   public static CloudModel airburst(Vec3 var0, BlastSource var1, long var2) {
      ClientLevel var4 = Minecraft.getInstance().level;
      if (var4 == null) {
         return null;
      } else {
         double var5 = heightAbove(var4, var0);
         return cloud(
            var4,
            var1,
            new CloudModel(var1, air(var4, var0), BlastTarget.of(GroundMaterial.STONE, var1.chargeKg(), var5), var5, ground(var4, var0)),
            var0,
            GroundMaterial.STONE,
            var2
         );
      }
   }

   static GroundDust.Ground ground(ClientLevel var0, Vec3 var1) {
      byte var2 = 8;
      double[] var3 = GroundDust.BANDS;
      double[][] var4 = new double[var2][var3.length];
      double[][] var5 = new double[var2][var3.length];
      double[][] var6 = new double[var2][var3.length];
      double[][] var7 = new double[var2][var3.length];
      Sightline.Heights var8 = FarTerrain.dust(var0);

      for (int var9 = 0; var9 < var2; var9++) {
         double var10 = (Math.PI * 2) * (var9 + 0.5) / var2;

         for (int var12 = 0; var12 < var3.length; var12++) {
            int var13 = (int)Math.floor(var1.x + var3[var12] * Math.cos(var10));
            int var14 = (int)Math.floor(var1.z + var3[var12] * Math.sin(var10));
            LevelChunk var15 = var0.getChunkSource().getChunk(var13 >> 4, var14 >> 4, false);
            if (var15 == null) {
               var4[var9][var12] = 1.0;
               var7[var9][var12] = var8.at(var13, var14) - var1.y;
            } else {
               int var16 = FarTerrain.dustY(var15, var13, var14);
               var7[var9][var12] = var16 + 1 - var1.y;
               BlockState var17 = var15.getBlockState(new BlockPos(var13, var16, var14));
               if (var17.getFluidState().isEmpty()) {
                  if (loose(var17)) {
                     var4[var9][var12] = 1.0;
                  } else if (sod(var17)) {
                     var5[var9][var12] = 1.0;
                  } else {
                     var6[var9][var12] = 1.0;
                  }
               }
            }
         }
      }

      return new GroundDust.Ground(
         var4, var5, var6, var7, (var2x, var4x) -> var8.at((int)Math.floor(var1.x + var2x), (int)Math.floor(var1.z + var4x)) - var1.y
      );
   }

   public static boolean sod(BlockState var0) {
      return var0.is(BlockTags.DIRT) || var0.is(Blocks.MOSS_CARPET) || var0.is(Blocks.MUD) || var0.is(Blocks.CLAY);
   }

   public static boolean loose(BlockState var0) {
      return var0.is(Blocks.DIRT)
         || var0.is(Blocks.COARSE_DIRT)
         || var0.is(Blocks.ROOTED_DIRT)
         || var0.is(Blocks.FARMLAND)
         || var0.is(Blocks.DIRT_PATH)
         || var0.is(BlockTags.SAND)
         || var0.is(Blocks.GRAVEL)
         || var0.is(Blocks.SNOW)
         || var0.is(Blocks.SNOW_BLOCK)
         || var0.is(Blocks.POWDER_SNOW)
         || var0.is(Blocks.SUSPICIOUS_SAND)
         || var0.is(Blocks.SUSPICIOUS_GRAVEL);
   }

   static double overSurface(ClientLevel var0, Vec3 var1) {
      return overSurface(FarTerrain.dust(var0), var1);
   }

   static double overSurface(Sightline.Heights var0, Vec3 var1) {
      double var2 = Double.NaN;

      for (int[] var7 : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
         double var8 = var0.at((int)Math.floor(var1.x + 0.5 * var7[0]), (int)Math.floor(var1.z + 0.5 * var7[1]));
         if (!Double.isNaN(var8) && !(var8 <= var2)) {
            var2 = var8;
         }
      }

      return Double.isNaN(var2) ? 0.0 : Math.max(0.0, var1.y - var2);
   }

   static double heightAbove(ClientLevel var0, Vec3 var1) {
      double var2 = FarTerrain.dust(var0).at((int)Math.floor(var1.x), (int)Math.floor(var1.z));
      if (Double.isNaN(var2)) {
         var2 = 63.0;
      }

      return Math.max(0.0, var1.y - var2);
   }

   public static CloudModel model(S2C.Blast var0) {
      ClientLevel var1 = Minecraft.getInstance().level;
      BlastSource var2 = BlastSource.of(var0);
      GroundMaterial var3 = GroundMaterial.byId(var0.material());
      if (var1 == null) {
         return new CloudModel(var2, CloudModel.Air.STANDARD, BlastTarget.of(var3, var2.chargeKg(), 0.0), 0.0, GroundDust.Ground.BARE);
      } else {
         double var4 = overSurface(var1, var0.pos());
         return new CloudModel(var2, air(var1, var0.pos()), target(var0, var3, var2.chargeKg(), var4), var4, ground(var1, var0.pos()));
      }
   }

   public static CloudModel.Air air(ClientLevel var0, Vec3 var1) {
      BlockPos var2 = BlockPos.containing(var1);
      boolean var3 = !var0.getFluidState(var2).isEmpty() || !var0.getFluidState(var2.below()).isEmpty();
      Air var4 = ClientAir.now();
      return CloudModel.Air.of(
         var4, var3 ? 1.0 : var4.humidity(), var3 ? LocalWind.OPEN : ClientAir.site(var1.x, var1.y - overSurface(var0, var1), var1.z)
      );
   }

   public static WaterBlast water(ClientLevel var0, Vec3 var1, double var2, CloudModel.Air var4) {
      MutableBlockPos var5 = BlockPos.containing(var1).mutable();
      if (var0.getChunkSource().getChunk(var5.getX() >> 4, var5.getZ() >> 4, false) == null) {
         return new WaterBlast(var2, 0.0, Double.POSITIVE_INFINITY, var4);
      } else if (var0.getFluidState(var5).isEmpty() && var0.getFluidState(var5.move(0, -1, 0)).isEmpty()) {
         return new WaterBlast(var2, 0.0, Double.POSITIVE_INFINITY, var4);
      } else {
         while (var5.getY() < var0.getMaxBuildHeight() && !var0.getFluidState(var5).isEmpty()) {
            var5.move(0, 1, 0);
         }

         double var6 = var5.getY() - 1 + 0.8888888888888888;
         int var8 = var5.getY() - 1;
         int var9 = Math.max(var0.getMinBuildHeight(), var8 - 64);
         var5.setY(var8);

         while (var5.getY() > var9 && !var0.getFluidState(var5).isEmpty()) {
            var5.move(0, -1, 0);
         }

         double var10 = var0.getFluidState(var5).isEmpty() ? var5.getY() + 1 : Double.NEGATIVE_INFINITY;
         return new WaterBlast(var2, var6 - var1.y, var6 - var10, var4);
      }
   }

   private static void decal(FarBlasts.Event var0, double var1) {
      WaterBlast var3 = var0.water;
      if (WaterDecal.wanted() && !(var1 >= var3.waterLife())) {
         double var4 = waterProfile(var3, var1, DARK, FOAM);
         float var6 = 0.0F;

         for (int var7 = 0; var7 < DARK.length; var7++) {
            var6 = Math.max(var6, Math.max(DARK[var7], FOAM[var7]));
         }

         if (var6 > 0.004F) {
            WaterDecal.ring(var0.x, var0.z, var4, var4, DARK, FOAM, true);
         }
      }
   }

   static double waterProfile(WaterBlast var0, double var1, float[] var3, float[] var4) {
      double var5 = var0.waveRadius(var1);
      double var7 = var0.waveLength();

      for (int var9 = 0; var9 < var3.length; var9++) {
         double var10 = WaterDecal.sampleAt(var9, var5);
         double var12 = Math.max(0.0, var5 - var10);
         double var14 = var10 / var7;
         double var16 = 0.5 + 0.5 * Math.cos((Math.PI * 2) * var14);
         double var18 = Mth.clamp(var10 / (var7 / 16.0), 0.0, 1.0);
         var18 = var18 * var18 * (3.0 - 2.0 * var18);
         double var20 = var0.waveAt(var12, var1) * var16 * Math.exp(-var14 / 1.5) * var18;
         var3[var9] = (float)(0.35 * var20);
         var4[var9] = (float)var0.foam(var12, var1);
      }

      return var5;
   }

   static void tick() {
      ClientLevel var0 = Minecraft.getInstance().level;
      if (var0 == null) {
         reset();
      } else {
         clock = BlastTime.ticks();
         if (!SOUNDS.isEmpty()) {
            Vec3 var1 = camera();
            Sightline.Heights var2 = FarTerrain.of(var0);
            SOUNDS.removeIf(var3x -> {
               if (var3x.level != var0) {
                  return true;
               } else {
                  listen(var3x, var2, var1, clock - var3x.born);
                  return !var3x.soundPending;
               }
            });
         }

         if (!EVENTS.isEmpty()) {
            Vec3 var9 = camera();
            Sightline.Heights var10 = FarTerrain.of(var0);
            int var3 = 0;
            int var4 = 0;
            Iterator var5 = EVENTS.iterator();

            while (var5.hasNext()) {
               FarBlasts.Event var6 = (FarBlasts.Event)var5.next();
               long var7 = clock - var6.born;
               if (var6.level == var0 && (!(var7 > var6.life()) || var6.soundPending && var7 <= var6.soundWait)) {
                  if (var6.soundPending) {
                     listen(var6, var10, var9, var7);
                  }

                  if (clock - var6.traced >= 20L && var3 < 16) {
                     trace(var6, var10, var9);
                     if (var6.glows) {
                        clear(var6, var9, var7);
                     }

                     var3++;
                  } else if (var7 < var6.ballTicks() && var4 < 8) {
                     clear(var6, var9, var7);
                     var4++;
                  }
               } else {
                  var6.alive = false;
                  var5.remove();
               }
            }
         }
      }
   }

   private static void listen(FarBlasts.Event var0, Sightline.Heights var1, Vec3 var2, long var3) {
      double var5 = var0.blastDistanceTo(var2);
      if (arrivalTicks(var0.soundFront(), var5) <= var3) {
         var0.soundPending = false;
         trace(var0, var1, var2);
         hear(var0, var5, var3);
      } else if (var3 > var0.soundWait) {
         var0.soundPending = false;
      }
   }

   private static void hear(FarBlasts.Event var0, double var1, long var3) {
      Outdoor.Heard var5 = BlastSounds.far(
         var0.voice, new Vec3(var0.x, var0.y + 1.5, var0.z), Math.max(1.0, 0.4 * var0.ballRadius()), var0.ground, var1, var0.path, var0.seed
      );
      if (var5 != null) {
         lastHeard = var5;
         lastDistance = var1;
         lastDelay = var3;
      }
   }

   private static void clear(FarBlasts.Event var0, Vec3 var1, double var2) {
      double var4 = var0.ballRadius();
      if (!(var4 <= 0.0)) {
         if (var0.distanceTo(var1) > Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0) {
            var0.open = 1.0F;
         } else {
            double var6 = Math.min(var2, var0.ballTicks()) / 20.0;
            double var8 = var0.y + var0.model.ballHeight(var6);
            double var10 = var0.x + var0.model.ballX(var6);
            double var12 = var0.z + var0.model.ballZ(var6);
            int var14 = 0;
            int var15 = 0;

            for (int var16 = 0; var16 <= 6; var16++) {
               disc(var1, var10, var8, var12, 0.7 * var4, var16, DISC);
               if (var16 <= 0 || !(DISC[1] < var0.y + 0.5)) {
                  var15++;
                  if (!FarFlightView.blocked(var1, DISC[0], DISC[1], DISC[2])) {
                     var14++;
                  }
               }
            }

            var0.open = (float)var14 / var15;
         }
      }
   }

   static void disc(Vec3 var0, double var1, double var3, double var5, double var7, int var9, double[] var10) {
      var10[0] = var1;
      var10[1] = var3;
      var10[2] = var5;
      if (var9 != 0) {
         double var11 = var1 - var0.x;
         double var13 = var3 - var0.y;
         double var15 = var5 - var0.z;
         double var17 = Math.sqrt(var11 * var11 + var13 * var13 + var15 * var15);
         if (!(var17 < 1.0E-9)) {
            var11 /= var17;
            var13 /= var17;
            var15 /= var17;
            double var19 = -var15;
            double var21 = Math.sqrt(var19 * var19 + var11 * var11);
            double var23;
            if (var21 < 1.0E-9) {
               var19 = 1.0;
               var23 = 0.0;
            } else {
               var19 /= var21;
               var23 = var11 / var21;
            }

            double var25 = -var23 * var13;
            double var27 = var23 * var11 - var19 * var15;
            double var29 = var19 * var13;
            double var31 = (Math.PI * 2) * (var9 - 1) / 6.0;
            double var33 = Math.cos(var31) * var7;
            double var35 = Math.sin(var31) * var7;
            var10[0] += var19 * var33 + var25 * var35;
            var10[1] += var27 * var35;
            var10[2] += var23 * var33 + var29 * var35;
         }
      }
   }

   private static void trace(FarBlasts.Event var0, Sightline.Heights var1, Vec3 var2) {
      Sightline.Result var3 = Sightline.trace(var1, var0.x, var0.y + 1.5, var0.z, var2.x, var2.y, var2.z);
      var0.hidden = var3.hidden();
      var0.path = var3.pathDifference();
      var0.traced = clock;
   }

   static void collect(FarView var0, FarSprites var1, FxLights var2) {
      ClientLevel var3 = Minecraft.getInstance().level;
      Vec3 var4 = var0.camera();
      double var5 = (float)BlastTime.ticks() + var0.partial();
      Arrays.fill(BRIGHTEST, 0.0);

      for (FarBlasts.Event var8 : EVENTS) {
         if (var8.level == var3) {
            double var9 = Math.max(0.0, var5 - var8.born);
            if (var8.water != null) {
               decal(var8, var9 / 20.0);
            }

            double var11 = var8.x - var4.x;
            double var13 = var8.y - var4.y;
            double var15 = var8.z - var4.z;
            double var17 = var8.distanceTo(var4);
            var8.glows = var9 < var8.ballTicks();
            double var19 = var8.hidden > 0.0 ? 1.5 + var8.hidden : 0.0;
            sky(var8, var0, var1, var9, var11, var13, var15, var17, var19);
            light(var8, var0, var1, var2, var9, var11, var13, var15, var17, var19);
         }
      }
   }

   public static boolean fireballs(Vec3 var0, float var1, double var2, double var4, Matrix4f var6, Matrix4f var7) {
      double var8 = (float)BlastTime.ticks() + var1;
      double[] var10 = WEIGHT;
      boolean var11 = false;
      Vector4f var12 = COLUMN;

      for (int var13 = 0; var13 < 4; var13++) {
         var6.getColumn(var13, var12);
         var10[var13] = var12.w > 0.0F ? Double.MAX_VALUE : 0.0;
      }

      for (FarBlasts.Event var14 : EVENTS) {
         double var15 = Math.max(0.0, var8 - var14.born);
         double var17 = var15 / 20.0;
         double var19 = var14.model.ballRadius(var17);
         if (!(var19 <= 0.0)) {
            double var21 = var14.x + var14.model.ballX(var17) - var0.x;
            double var23 = var14.y + var14.model.ballHeight(var17) - var0.y;
            double var25 = var14.z + var14.model.ballZ(var17) - var0.z;
            var14.model.emittedLight(var17, BB);
            double var27 = BB[3] * var19 * var19 / Math.max(var21 * var21 + var23 * var23 + var25 * var25, var19 * var19);
            int var29 = 0;

            for (int var30 = 1; var30 < 4; var30++) {
               if (var10[var30] < var10[var29]) {
                  var29 = var30;
               }
            }

            if (!(var27 <= var10[var29])) {
               var10[var29] = var27;
               var6.setColumn(var29, var12.set((float)var21, (float)var23, (float)var25, (float)var19));
               var7.setColumn(var29, var12.set((float)(BB[0] * var2), (float)(BB[1] * var2), (float)(BB[2] * var2), (float)var4));
               var11 = true;
            }
         }
      }

      return var11;
   }

   public static void heat(Vec3 var0, float var1, HeatPass.Frame var2, double var3) {
      ClientLevel var5 = Minecraft.getInstance().level;

      for (FarBlasts.Event var7 : EVENTS) {
         if (var7.level == var5 && var7.alive) {
            double var8 = BlastTime.seconds(BlastTime.ticks(), var7.born, var1);
            double var10 = var7.x - var0.x;
            double var12 = var7.y - var0.y;
            double var14 = var7.z - var0.z;
            double var16 = var7.model.ballRadius(var8);
            if (var16 > 0.0) {
               var7.model.emittedLight(var8, BB);
               double var18 = var7.model.ballHeight(var8);
               if (BB[3] > 0.0) {
                  var2.light(var10 + var7.model.ballX(var8), var12 + var18, var14 + var7.model.ballZ(var8), var16, BB[0], BB[1], BB[2], var3, var18);
               }
            }

            double var22 = var7.model.radius(var8);
            double var20 = var7.model.height(var8);
            if (var8 < var7.model.life) {
               var2.hot(
                  var10 + var7.model.driftX(var8),
                  var12 + Math.max(0.0, var20 - var22),
                  var14 + var7.model.driftZ(var8),
                  2.0 * var22,
                  var22,
                  var7.model.kelvin(var8),
                  var7.model.rise(var8)
               );
            }
         }
      }
   }

   static boolean front(ChemicalFront var0, double var1, double var3, double[] var5, double[] var6) {
      double var7 = var0.radiusAt(var1);
      if (var7 <= 0.0) {
         return false;
      } else {
         double var9 = 0.43 * var0.phaseLength(var7);
         double var11 = ShockOptics.indexJump(var0.kpa(var7), 2.77E-4);
         if (var9 > 0.0 && var11 > 0.0) {
            var5[0] = var7;
            var5[1] = var9;
            var5[2] = Math.max(-1.0, Math.min(1.0, -Math.max(0.0, var3) / var7));
            Arrays.fill(var6, var11);
            return true;
         } else {
            return false;
         }
      }
   }

   private static void light(
      FarBlasts.Event var0, FarView var1, FarSprites var2, FxLights var3, double var4, double var6, double var8, double var10, double var12, double var14
   ) {
      double var16 = var1.air(var12, var8);
      double var18 = var0.ballTicks();
      if (!(var18 <= 0.0) && !(var4 >= var18) && !(var16 < 0.02)) {
         double var20 = var4 / 20.0;
         double var22 = FxAtlas.fireballFrame(
            var20 / Math.max(var0.model.burnSeconds, 1.0E-6), var0.model.ballKelvin(var20), var0.model.ballKelvin(var0.model.burnSeconds)
         );
         double var24 = var0.model.ballRadius(var20);
         double var26 = var24 * FxAtlas.fireballHalf(var22);
         double var28 = CloudModel.glowShare(var0.model.ballKelvin(var20), var1.skyLuminance());
         FxAtlas.Sprite var30 = FxAtlas.fireballAt(var22, (var0.seed & 1L) != 0L);
         double var31 = FxAtlas.fireLightAt(var22) * var28;
         if (!(var24 <= 0.0) && !(var28 <= 0.0)) {
            var6 += var0.model.ballX(var20);
            var10 += var0.model.ballZ(var20);
            double var33 = var0.ballHeight(var4);
            double var35 = var0.brightness(var4);
            double var37 = visible(var33, var24, var14);
            double var39 = 1.0 - var37 * var0.open;
            float[] var41 = var0.colour(var4);
            var3.add(
               var6,
               var8 + var33,
               var10,
               var24,
               var0.emitted(var4) * var1.exposure(),
               FxAtlas.fireLightAt(var22) * CloudModel.glowShare(var0.model.ballKelvin(var20)),
               var41[0],
               var41[1],
               var41[2]
            );
            if (var37 > 0.0 && !SmokeGrid.on()) {
               double var42 = var35 * var1.exposure() / Math.pow(Math.max((double)FxAtlas.fireLightAt(var22), 0.001), 2.2);
               var2.shaped(
                  var6,
                  var8 + var33,
                  var10,
                  var24,
                  var30,
                  var26,
                  FxAtlas.fireballMix(var22),
                  var35 * var1.exposure() * var16,
                  var16,
                  var1.pixel(),
                  var41[0],
                  var41[1],
                  var41[2],
                  var37 * var28,
                  var37 * var0.open,
                  var31,
                  var42,
                  LIGHT
               );
               brightest(var1, var6, var8 + var33, var10, var37);
            }

            if (var39 > 0.0) {
               halo(var1, var2, var6, var8 + Math.max(var14, var33), var10, 3.0 * var24, var35 * var28 * var39, var31, var16, var41);
            }
         }
      }
   }

   private static void brightest(FarView var0, double var1, double var3, double var5, double var7) {
      if (!(LIGHT[2] * var7 <= BRIGHTEST[3] * BRIGHTEST[4])) {
         double var9 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5) * var0.pixel();
         BRIGHTEST[0] = LIGHT[0] / var9;
         BRIGHTEST[1] = LIGHT[3] / var9;
         BRIGHTEST[2] = LIGHT[4] / var9;
         BRIGHTEST[3] = LIGHT[2];
         BRIGHTEST[4] = var7;
      }
   }

   private static void halo(
      FarView var0, FarSprites var1, double var2, double var4, double var6, double var8, double var10, double var12, double var14, float[] var16
   ) {
      double var17 = Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
      double var19 = Math.max(var8, 0.75 * var0.pixel() * var17);
      double var21 = var8 / var19;
      var1.glow(var2, var4, var6, var19, var8, var16[0], var16[1], var16[2], (float)(Math.min(behind(var10, var0.exposure(), var14), var12) * var21 * var21));
   }

   static double behind(double var0, double var2, double var4) {
      return Math.min(0.22, var0 * 0.001 * var2 * var4);
   }

   private static void sky(FarBlasts.Event var0, FarView var1, FarSprites var2, double var3, double var5, double var7, double var9, double var11, double var13) {
      double var15 = var0.ballRadius();
      double var17 = var0.ballTicks();
      if (!(var15 <= 0.0) && !(var3 >= var17) && !Double.isNaN(var1.clouds())) {
         double var19 = Math.max(40.0, var1.clouds() - var0.y);
         double var21 = 1.0 * var19;
         double var23 = var0.near ? smoothstep(var21, 3.0 * var21, var11) : 1.0;
         double var25 = var7 + var19;
         double var27 = Math.sqrt(var5 * var5 + var25 * var25 + var9 * var9);
         double var29 = var1.air(var27, var25);
         if (!(var23 <= 0.0) && !(var29 < 0.02)) {
            double var31 = visible(var19, var21, var13);
            if (!(var31 <= 0.0)) {
               double var33 = 0.45 * (0.45 + 0.55 * var1.rain()) * var29 * var31 * var23;
               float[] var35 = var0.colour(var3);
               var2.glow(
                  var5, var25, var9, var21, var21, var35[0], var35[1], var35[2], (float)(var33 * cloudGlow(var0.emitted(var3), var15, var19, var1.exposure()))
               );
            }
         }
      }
   }

   static double cloudGlow(double var0, double var2, double var4, double var6) {
      double var8 = var2 / var4;
      return Math.min(1.0, 0.7 * var0 * var8 * var8 * var6);
   }

   static double visible(double var0, double var2, double var4) {
      if (var4 <= 0.0) {
         return 1.0;
      } else {
         double var6 = Math.max(0.0, var0 - var2);
         double var8 = var0 + var2;
         if (var8 <= var6) {
            return var4 <= var0 ? 1.0 : 0.0;
         } else {
            double var10 = Math.max(0.0, Math.min(1.0, (var8 - Math.max(var4, var6)) / (var8 - var6)));
            return var10 * var10 * (3.0 - 2.0 * var10);
         }
      }
   }

   static boolean isEmpty() {
      return EVENTS.isEmpty();
   }

   static void reset() {
      for (FarBlasts.Event var1 : EVENTS) {
         var1.alive = false;
      }

      EVENTS.clear();
      SOUNDS.clear();
      lastHeard = null;
   }

   public static String describeLast() {
      FarBlasts.Event var0 = EVENTS.peekLast();
      if (var0 == null) {
         return "none";
      } else {
         BlastTarget var1 = var0.model.target;
         return String.format(
            Locale.ROOT,
            "at %.1f %.1f %.1f, %s, %s%s, charge %.1f kg, water column %.1f m",
            var0.x,
            var0.y,
            var0.z,
            var0.ground,
            var1.family().name().toLowerCase(Locale.ROOT),
            var1.slab() > 0.0 ? String.format(Locale.ROOT, " %.1f m, hole %.1f m", var1.slab(), var1.hole()) : "",
            var0.source.chargeKg(),
            var0.water == null ? 0.0 : var0.water.height
         );
      }
   }

   public static String describe() {
      String var0 = BRIGHTEST[4] <= 0.0
         ? ""
         : String.format(
            Locale.ROOT,
            "; brightest: core %.1f px, overexposure %.0f, glare %.1f px, veil %.1f px, visible %.2f",
            BRIGHTEST[0],
            BRIGHTEST[3],
            BRIGHTEST[1],
            BRIGHTEST[2],
            BRIGHTEST[4]
         );
      if (lastHeard == null) {
         return EVENTS.isEmpty() ? "" : "blasts " + EVENTS.size() + var0;
      } else {
         Outdoor.Heard var1 = lastHeard;
         return String.format(
               Locale.ROOT,
               "blasts %d; sound: %.0f blocks, delay %d ticks (front %.1f ticks), volume %.3f, margin %.1f dB, barrier %.1f dB, shadow %.1f dB, rain %.1f dB, highs %.1f dB, of which ground %.1f dB",
               EVENTS.size(),
               lastDistance,
               lastDelay,
               lastDistance / 17.15,
               var1.volume(),
               var1.margin(),
               var1.barrier(),
               var1.shadow(),
               var1.masking(),
               20.0 * Math.log10(Math.max(1.0E-6, (double)var1.highs())),
               -var1.ground()
            )
            + var0;
      }
   }

   private static Vec3 camera() {
      return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
   }

   private static double smoothstep(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, Math.min(1.0, (var4 - var0) / (var2 - var0)));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   private static final class Event implements SmokeGrid.Source {
      final ClientLevel level;
      final BlastSource source;
      final CloudModel model;
      final double x;
      final double y;
      final double z;
      final GroundMaterial ground;
      @Nullable
      final WaterBlast water;
      final long seed;
      final long born;
      final boolean near;
      final BlastSource voice;
      final float dustR;
      final float dustG;
      final float dustB;
      final float matterR;
      final float matterG;
      final float matterB;
      final float clodR;
      final float clodG;
      final float clodB;
      @Nullable
      final Ejecta curtain;
      final double curtainK;
      boolean soundPending;
      final long soundWait;
      boolean glows = true;
      long traced;
      double hidden;
      double path;
      float open = 1.0F;
      boolean alive = true;
      @Nullable
      ChemicalFront front;

      Event(
         ClientLevel var1,
         BlastSource var2,
         CloudModel var3,
         double var4,
         double var6,
         double var8,
         GroundMaterial var10,
         long var11,
         boolean var13,
         BlastSource var14
      ) {
         this.level = var1;
         this.source = var2;
         this.voice = var14;
         this.soundWait = (long)Math.ceil(BlastSounds.range(var14) / 17.15);
         this.model = var3;
         this.x = var4;
         this.y = var6;
         this.z = var8;
         this.ground = var10;
         this.water = var10.isWater() && var2.chargeKg() > 0.0 ? FarBlasts.water(var1, new Vec3(var4, var6, var8), var2.chargeKg(), var3.air) : null;
         this.seed = var11;
         this.born = BlastTime.ticks();
         this.near = var13;
         this.soundPending = !var13;
         float[] var15 = FarBlasts.dustColour(var10);
         this.dustR = SmokeGrid.dustAlbedo(var15[0]);
         this.dustG = SmokeGrid.dustAlbedo(var15[1]);
         this.dustB = SmokeGrid.dustAlbedo(var15[2]);
         BlastTarget.Matter var16 = var3.target.matter();
         this.matterR = SmokeGrid.dustAlbedo(var16.r);
         this.matterG = SmokeGrid.dustAlbedo(var16.g);
         this.matterB = SmokeGrid.dustAlbedo(var16.b);
         GroundMaterial var17 = var3.target.material();
         this.clodR = SmokeGrid.dustAlbedo(var17.r);
         this.clodG = SmokeGrid.dustAlbedo(var17.g);
         this.clodB = SmokeGrid.dustAlbedo(var17.b);
         this.curtain = FarBlasts.curtain(var3, var2);
         this.curtainK = this.curtain == null ? 0.0 : var16.extinction() / SmokeGrid.dustK(this.clodR, this.clodG, this.clodB);
      }

      double distanceTo(Vec3 var1) {
         double var2 = this.x - var1.x;
         double var4 = this.y + 1.5 - var1.y;
         double var6 = this.z - var1.z;
         return Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
      }

      double blastDistanceTo(Vec3 var1) {
         double var2 = this.x - var1.x;
         double var4 = this.y - var1.y;
         double var6 = this.z - var1.z;
         return Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
      }

      @Nullable
      ChemicalFront front() {
         if (this.front == null && !this.source.underground() && this.source.chargeKg() > 0.0) {
            this.front = ChemicalFront.cached(this.source.chargeKg(), this.source.surface());
         }

         return this.front;
      }

      @Nullable
      ChemicalFront soundFront() {
         return this.voice == this.source ? this.front() : null;
      }

      double life() {
         return Math.max(Math.max(this.model.life, this.residueLife()), this.water == null ? 0.0 : Math.max(this.water.mistLife(), this.water.waterLife()))
            * 20.0;
      }

      private double residueLife() {
         return this.source.surface() && !this.source.underground() && this.source.chargeKg() > 0.0 && this.model.hob < 4.0 && this.water == null
            ? Math.min(80.0, 30.0 + 4.0 * Math.cbrt(this.source.chargeKg())) * (this.smallRocket() ? 0.65 : 1.0)
            : 0.0;
      }

      private double residueRadius() {
         return Math.min(70.0, 4.0 + 3.5 * Math.cbrt(this.source.chargeKg())) * (this.smallRocket() ? 0.55 : 1.0);
      }

      private boolean smallRocket() {
         return this.source.weapon() == WeaponType.ROCKET;
      }

      @Override
      public boolean volume() {
         return true;
      }

      double ballTicks() {
         return this.model.fireSeconds * 20.0;
      }

      double ballRadius() {
         return Math.max(0.5 * this.model.fuelBall, this.model.heBall);
      }

      double ballHeight(double var1) {
         return this.model.ballHeight(var1 / 20.0);
      }

      double brightness(double var1) {
         this.model.ballLight(var1 / 20.0, FarBlasts.BB);
         return FarBlasts.BB[3];
      }

      double emitted(double var1) {
         this.model.emittedLight(var1 / 20.0, FarBlasts.BB);
         return FarBlasts.BB[3];
      }

      float[] colour(double var1) {
         this.model.ballLight(var1 / 20.0, FarBlasts.BB);
         double var3 = Math.max(FarBlasts.BB[0], Math.max(FarBlasts.BB[1], FarBlasts.BB[2]));

         for (int var5 = 0; var5 < 3; var5++) {
            FarBlasts.TINT[var5] = (float)(FarBlasts.BB[var5] / Math.max(var3, 1.0E-12));
         }

         return FarBlasts.TINT;
      }

      @Override
      public boolean ended() {
         return !this.alive || this.level != Minecraft.getInstance().level;
      }

      @Override
      public long seed() {
         return this.seed;
      }

      @Override
      public boolean drawsGlow() {
         return true;
      }

      @Override
      public double puffGrowth(double var1) {
         double var3 = this.sourceAge(var1);
         return this.model.sigmaH(var3) / Math.max(this.model.sigmaH(0.0), 1.0E-6);
      }

      @Override
      public boolean sprayClubs() {
         return this.water != null;
      }

      @Override
      public boolean sprayClubs(double var1) {
         return this.water != null && this.water.aloft(this.sourceAge(var1)) > 0.0;
      }

      @Override
      public double visible(double var1, double var3) {
         return FarBlasts.visible(var1 - this.y, var3, this.hidden > 0.0 ? 1.5 + this.hidden : 0.0);
      }

      @Override
      public void visibility(double[] var1, int var2) {
         var1[var2] = this.hidden;
      }

      @Override
      public double visible(double var1, double var3, double[] var5, int var6) {
         double var7 = var5[var6];
         return FarBlasts.visible(var1 - this.y, var3, var7 > 0.0 ? 1.5 + var7 : 0.0);
      }

      private double sourceAge(double var1) {
         return BlastTime.seconds(BlastTime.ticks(), this.born, 20.0 * (var1 - SmokeGrid.seconds(0.0F)));
      }

      @Override
      public double age(double var1) {
         return this.sourceAge(var1);
      }

      @Override
      public void maintain(double var1) {
         this.model.maintain(this.sourceAge(var1));
      }

      @Override
      public boolean bounds(double var1, SmokeBounds var3) {
         double var4 = this.sourceAge(var1);
         this.model.bounds(var4, this.level.getMinBuildHeight() - this.y, this.level.getMaxBuildHeight() - this.y, var3);
         this.model.condensationBounds(var4, var3);
         if (this.curtain != null) {
            this.curtain.bounds(var4, var3);
         }

         if (this.water != null) {
            this.water.bounds(var4, var3, 0.0, this.water.depth, 0.0);
         }

         if (var4 < this.residueLife()) {
            var3.puff(0.0, 3.0, 0.0, this.residueRadius(), 5.0);
         }

         var3.move(this.x, this.y, this.z);
         return true;
      }

      @Override
      public boolean budgeted() {
         return true;
      }

      @Override
      public boolean emit(double var1, SmokeGrid.Sink var3) {
         final SmokeGrid.Sink var4 = this.smallRocket()
            ? (var2, var4x, var6, var8, var10x, var12x, var14, var16, var18, var20x, var22, var24, var25, var26, var27, var29) -> var3.segment(
               this.x + (var2 - this.x) * 0.65,
               this.y + (var4x - this.y) * 0.8,
               this.z + (var6 - this.z) * 0.65,
               var8 * 0.65,
               var10x * 0.8,
               var12x * 0.65,
               var14 * 0.65,
               var16 * 0.8,
               var18 * 0.2,
               var20x * 0.15,
               var22 * 0.2,
               var24,
               var25,
               var26,
               var27,
               var29
            )
            : var3;
         if (this.alive && this.level == Minecraft.getInstance().level) {
            double var5 = this.sourceAge(var1);
            if (var5 >= Math.max(Math.max(this.model.life, this.residueLife()), this.water == null ? 0.0 : this.water.mistLife())) {
               return false;
            } else {
               if (var5 < this.model.life) {
                  final double var7 = this.puffGrowth(var1);
                  boolean var9 = this.model.target.family() == BlastTarget.Family.AIR;
                  boolean var10 = this.model.target.matter().loose;
                  final SmokeGrid.Look var11 = var9 ? SmokeGrid.Look.AIRBURST : SmokeGrid.Look.SMOKE;
                  final SmokeGrid.Look var12 = var10 ? SmokeGrid.Look.EJECTA : SmokeGrid.Look.CRUSH;
                  final double var13 = var9 ? FxAtlas.growthFrame(var11, var7) : 0.0;
                  final double var15 = FxAtlas.lifeFrame(var12, this.model.crushed.life > 0.0 ? var5 / this.model.crushed.life : 0.0);
                  double var17 = this.model.capMatterShare(var5);
                  final float var19 = FarBlasts.mix(this.matterR, this.dustR, var17);
                  final float var20 = FarBlasts.mix(this.matterG, this.dustG, var17);
                  final float var21 = FarBlasts.mix(this.matterB, this.dustB, var17);
                  this.model
                     .blobs(
                        var5,
                        new CloudModel.Blobs() {
                           @Override
                           public void blob(
                              double var1,
                              double var3x,
                              double var5x,
                              double var7x,
                              double var9x,
                              double var11x,
                              double var13x,
                              double var15x,
                              double var17x,
                              double var19x
                           ) {
                              var4.look(var11, var13);
                              var4.blob(
                                 Event.this.x + var1,
                                 Event.this.y + var3x,
                                 Event.this.z + var5x,
                                 var7x,
                                 var9x,
                                 var11x,
                                 var13x,
                                 var15x,
                                 var19,
                                 var20,
                                 var21,
                                 var17x,
                                 var19x
                              );
                           }

                           @Override
                           public void ground(double var1, double var3x, double var5x, double var7x, double var9x, double var11x, double var13x) {
                              var4.look(SmokeGrid.Look.SMOKE, 0.0);
                              var4.blob(
                                 Event.this.x + var1,
                                 Event.this.y + var3x,
                                 Event.this.z + var5x,
                                 var7x,
                                 var9x,
                                 0.0,
                                 var11x,
                                 0.0,
                                 Event.this.dustR,
                                 Event.this.dustG,
                                 Event.this.dustB,
                                 var13x,
                                 0.0
                              );
                           }

                           @Override
                           public void crushed(double var1, double var3x, double var5x, double var7x, double var9x, double var11x, double var13x) {
                              var4.look(var12, var15);
                              var4.blob(
                                 Event.this.x + var1,
                                 Event.this.y + var3x,
                                 Event.this.z + var5x,
                                 var7x,
                                 var9x,
                                 0.0,
                                 var11x,
                                 0.0,
                                 Event.this.matterR,
                                 Event.this.matterG,
                                 Event.this.matterB,
                                 var13x,
                                 0.0
                              );
                           }

                           @Override
                           public void tube(
                              double var1,
                              double var3x,
                              double var5x,
                              double var7x,
                              double var9x,
                              double var11x,
                              double var13x,
                              double var15x,
                              double var17x,
                              double var19x,
                              double var21x,
                              double var23
                           ) {
                              var4.tube(
                                 Event.this.x + var1,
                                 Event.this.y + var3x,
                                 Event.this.z + var5x,
                                 var7x,
                                 var7x,
                                 0.0,
                                 var9x,
                                 Event.this.x + var11x,
                                 Event.this.y + var13x,
                                 Event.this.z + var15x,
                                 var17x,
                                 var17x,
                                 0.0,
                                 var19x,
                                 Event.this.dustR,
                                 Event.this.dustG,
                                 Event.this.dustB,
                                 var21x,
                                 var23,
                                 var7x / Math.max(var7, 1.0)
                              );
                           }
                        }
                     );
               }

               var4.look(SmokeGrid.Look.SMOKE, 0.0);
               this.residue(var5, var4);
               if (this.curtain != null && var5 < this.curtain.life && !SmokeGrid.on()) {
                  FarBlasts.curtainClubs(this.curtain, var5, this.seed, this.x, this.y, this.z, this.curtainK, this.clodR, this.clodG, this.clodB, var4);
               }

               if (var5 < this.model.condensationSeconds()) {
                  this.condensation(var5, var4);
               }

               if (this.water != null) {
                  this.water.blobs(var5, var4, this.x, this.y + this.water.depth, this.z);
               }

               return true;
            }
         } else {
            return false;
         }
      }

      private void residue(double var1, SmokeGrid.Sink var3) {
         FarBlasts.settleDust(var1, this.residueLife(), this.residueRadius(), this.seed, this.x, this.y, this.z, this.dustR, this.dustG, this.dustB, var3);
      }

      private void condensation(double var1, SmokeGrid.Sink var3) {
         this.model
            .condensation(
               var1,
               (var2, var4, var6, var8, var10, var12, var14, var16, var18, var20) -> var3.blob(
                  this.x + var2, this.y + var4, this.z + var6, var8, var10, 0.0, 0.0, var16, 0.95F, 0.95F, 0.95F, var18, var20
               )
            );
      }
   }
}
