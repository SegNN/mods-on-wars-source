package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.far.FarTerrain;
import com.flpv.inbound.client.far.Sightline;
import com.flpv.inbound.client.fx.CameraShake;
import com.flpv.inbound.client.fx.FireWatch;
import com.flpv.inbound.client.sound.AmbientLoop;
import com.flpv.inbound.client.sound.BlastPulse;
import com.flpv.inbound.client.sound.BlastSounds;
import com.flpv.inbound.client.sound.Clatter;
import com.flpv.inbound.client.sound.ClientSounds;
import com.flpv.inbound.client.sound.Outdoor;
import com.flpv.inbound.client.sound.OwnSources;
import com.flpv.inbound.client.sound.SirenSound;
import com.flpv.inbound.client.sound.SoundFilters;
import com.flpv.inbound.client.sound.Sources;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.nuclear.model.BodySway;
import com.flpv.inbound.nuclear.model.HearingModel;
import com.flpv.inbound.nuclear.radiation.Shielding;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.inbound.sound.Noise;
import com.flpv.inbound.sound.Spectrum;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.warhead.GroundMaterial;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class NukeSounds {
   static final int REENTRY_TICKS = 60;
   private static final Vec3[] SIREN_AT = new Vec3[]{new Vec3(140.0, 25.0, -90.0), new Vec3(-120.0, 25.0, 130.0)};
   private static final float[] SIREN_TONE = new float[]{1.0F, 0.98F};
   private static final int SIREN_RETRY = 20;
   @Nullable
   private static NukeSounds.RainLoop rainLoop;
   private static final SirenSound[] SIRENS = new SirenSound[SIREN_AT.length];
   @Nullable
   private static Vec3 sirenOrigin;
   @Nullable
   private static ClientLevel sirenLevel;
   private static int sirenWait;

   private NukeSounds() {
   }

   static void warning(S2C.NukeWarning var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null) {
         long var2 = var1.level.getGameTime();
         if (var0.mine() && var2 - var0.launchTime() < 40L) {
            Noise.Rocket var4 = WeaponSpec.NUKE.airframe().noise().motor();
            Sources.Source var5 = Sources.NUKE_LAUNCH;
            if (var4 != null) {
               Sources.play(
                  (SoundEvent)ModSounds.NUKE_LAUNCH.get(),
                  var0.launchPos(),
                  var5.power(var4.power(FlightPhase.BOOST, 0.0) + var5.spectrum().aWeighting()),
                  1.0F
               );
            }
         }
      }
   }

   static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      if (NukeSky.inBlackRain() && (rainLoop == null || rainLoop.isStopped())) {
         rainLoop = new NukeSounds.RainLoop();
         var0.getSoundManager().play(rainLoop);
      }

      sirens();
   }

   public static String describe() {
      StringBuilder var0 = new StringBuilder();

      for (ClientNuclear.Active var2 : ClientNuclear.detonations()) {
         var0.append(String.format(Locale.ROOT, "#%d t=%.0f ", var2.d.id(), var2.ticks(0.0F)));
         var0.append(var2.sounds.describe());
         if (var2.sounds.echoes != null) {
            var0.append(var2.sounds.echoes.describe()).append("; ");
         }

         var0.append(var2.sounds.after.describe()).append(" | ");
      }

      return var0.isEmpty() ? "" : var0 + OwnSources.describe() + " " + FireWatch.describe() + " " + Deafness.describe();
   }

   private static void sirens() {
      Minecraft var0 = Minecraft.getInstance();
      if (sirenWait > 0) {
         sirenWait--;
      }

      boolean var1 = false;

      for (S2C.NukeWarning var3 : ClientNuclear.warnings()) {
         var1 |= var3.alarm();
      }

      if (!var1 || var0.level != sirenLevel) {
         for (int var4 = 0; var4 < SIRENS.length; var4++) {
            if (SIRENS[var4] != null) {
               SIRENS[var4].off();
            }

            SIRENS[var4] = null;
         }

         sirenOrigin = null;
         sirenLevel = null;
         if (!var1) {
            return;
         }
      }

      if (sirenWait <= 0 && var0.player != null && !(var0.options.getSoundSourceVolume(SoundSource.AMBIENT) <= 0.0F)) {
         if (sirenOrigin == null) {
            sirenOrigin = var0.player.position();
            sirenLevel = var0.level;
         }

         for (int var5 = 0; var5 < SIRENS.length; var5++) {
            if (SIRENS[var5] == null || !SIRENS[var5].playing()) {
               if (SIRENS[var5] != null) {
                  SIRENS[var5].kill();
               }

               SIRENS[var5] = new SirenSound((SoundEvent)ModSounds.NUKE_ALARM.get(), sirenOrigin.add(SIREN_AT[var5]), SIREN_TONE[var5]);
               var0.getSoundManager().play(SIRENS[var5]);
               sirenWait = 20;
            }
         }
      }
   }

   static void reset() {
      if (rainLoop != null) {
         rainLoop.end();
      }

      rainLoop = null;

      for (int var0 = 0; var0 < SIRENS.length; var0++) {
         if (SIRENS[var0] != null) {
            SIRENS[var0].kill();
         }

         SIRENS[var0] = null;
      }

      sirenOrigin = null;
      sirenLevel = null;
      sirenWait = 0;
      FireWatch.reset();
      OwnSources.reset();
   }

   private static final class RainLoop extends AbstractTickableSoundInstance {
      RainLoop() {
         super((SoundEvent)ModSounds.NUKE_RAIN.get(), SoundSource.WEATHER, SoundInstance.createUnseededRandom());
         this.looping = true;
         this.delay = 0;
         this.volume = 0.01F;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
      }

      public void tick() {
         this.volume = Math.max(0.0F, NukeSky.blackRain() * 0.8F);
         if (!NukeSky.inBlackRain() && NukeSky.blackRain() <= 0.0F) {
            this.stop();
         }
      }

      void end() {
         this.stop();
      }

      public boolean canStartSilent() {
         return true;
      }
   }

   static final class Schedule {
      static final double FULL_PA = 1000.0 * BlastModel.kpa(1.0);
      static final double WIND_FULL = 33.0;
      static final double WIND_PHASES = 5.0;
      private static final float AUDIBLE = 0.005F;
      static final float BOOM_TONE = 1.0F;
      static final float[] CRACK_TONES = new float[]{1.0F, 0.92F, 0.85F};
      private final ClientNuclear.Active a;
      private final Detonation d;
      private final boolean live;
      private final FrontMeeting meeting = new FrontMeeting();
      private long arrivalTick;
      private double psi;
      private double bodyPsi = -1.0;
      private double phaseTicks;
      private double windPeak;
      @Nullable
      private AmbientLoop wind;
      private float heard;
      private double riseMs;
      private boolean pulse;
      private double swayPeak;
      private double swayOpen = -1.0;
      private double swayRate;
      private final List<SoundInstance> shots = new ArrayList<>();
      private final List<NukeSounds.Schedule.Ruins> ruinPackets = new ArrayList<>();
      private final Clatter clatter = new Clatter(new Spectrum[]{Sources.RUIN_GLASS.spectrum(), Sources.RUIN_CLATTER.spectrum()});
      private final List<Clatter.Play> plays = new ArrayList<>();
      private final int[] heardClatter = new int[2];
      private final double[] loudestClatter = new double[]{Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
      @Nullable
      NukeEchoes echoes;
      final NukeAfter after;
      static final int RUINS_SETTLE = 2;
      static final int FALL_SCAN = 256;

      Schedule(ClientNuclear.Active var1) {
         this.a = var1;
         this.d = var1.d;
         this.live = var1.live;
         this.echoes = this.live ? new NukeEchoes(var1) : null;
         this.after = new NukeAfter(var1);
      }

      void stop() {
         this.clatter.clear();
         this.ruinPackets.clear();
         if (this.echoes != null) {
            this.echoes.stop();
         }

         OwnSources.stop(this);
         if (this.wind != null) {
            this.wind.end();
         }

         this.wind = null;
         this.after.end();
      }

      void debris(S2C.NukeDebris var1) {
         this.after.ruins(var1.pieces());
         if (this.live && !var1.pieces().isEmpty()) {
            this.ruinPackets.add(new NukeSounds.Schedule.Ruins(var1, this.a.ticks(0.0F)));
         }
      }

      private void clatter(ClientLevel var1, S2C.NukeDebris var2) {
         double var3 = var2.weight();
         double var5 = this.a.ticks(0.0F);
         double[] var7 = new double[2];
         double[] var8 = new double[2];
         double[] var9 = new double[2];
         double[] var10 = new double[2];
         double[] var11 = new double[2];

         for (S2C.NukeDebris.Piece var13 : var2.pieces()) {
            BlockPos var14 = var13.pos();
            double var15 = Shielding.density(var1, var14, var13.state());
            if (!(var15 <= 0.0)) {
               int var17 = Shielding.window(var1, var14, var13.state()) ? 0 : 1;
               Vec3 var18 = Vec3.atCenterOf(var14);
               double var19 = var18.y - this.landing(var1, var14);
               double var21 = Clatter.seconds(var19);
               double var23 = var3 * Clatter.watts(var15, 20.0 * Detonation.throwSpeed(this.d.dynamicPressureKpa(var18)), var19);
               var7[var17] += var23;
               var8[var17] += var23 * var21;
               var9[var17] += var23 * var18.x;
               var10[var17] += var23 * var18.y;
               var11[var17] += var23 * var18.z;
            }
         }

         for (int var25 = 0; var25 < 2; var25++) {
            if (!(var7[var25] <= 0.0)) {
               Vec3 var26 = new Vec3(var9[var25] / var7[var25], var10[var25] / var7[var25], var11[var25] / var7[var25]);
               double var27 = this.d.arrivalTicks(var26.distanceTo(this.d.burst()));
               if (!(var27 < var5 - 20.0)) {
                  this.clatter
                     .add(new Clatter.Event(var26.x, var26.y, var26.z, var27, Sources.lw(var7[var25]), var8[var25] / var7[var25], var25));
               }
            }
         }
      }

      private double landing(ClientLevel var1, BlockPos var2) {
         LevelChunk var3 = var1.getChunkSource().getChunk(var2.getX() >> 4, var2.getZ() >> 4, false);
         if (var3 == null) {
            return this.d.groundY();
         } else {
            MutableBlockPos var4 = new MutableBlockPos();
            int var5 = var2.getY() - 1;

            for (int var6 = Math.max(var1.getMinBuildHeight(), var2.getY() - 256); var5 >= var6; var5--) {
               if (!var3.getBlockState(var4.set(var2.getX(), var5, var2.getZ())).isAir()) {
                  return var5 + 1;
               }
            }

            return this.d.groundY();
         }
      }

      private void clatterTick(Vec3 var1) {
         if (this.clatter.pending() != 0 || !this.plays.isEmpty() || !this.ruinPackets.isEmpty()) {
            ClientLevel var2 = Minecraft.getInstance().level;
            if (var2 != null) {
               double var3 = this.a.ticks(0.0F);
               Iterator var5 = this.ruinPackets.iterator();

               while (var5.hasNext()) {
                  NukeSounds.Schedule.Ruins var6 = (NukeSounds.Schedule.Ruins)var5.next();
                  if (!(var3 < var6.at + 2.0)) {
                     var5.remove();
                     this.clatter(var2, var6.packet);
                  }
               }

               this.plays.clear();
               this.clatter.tick(this.a.ticks(0.0F), var1.x, var1.y, var1.z, Air.weather(var2), this.plays);

               for (Clatter.Play var7 : this.plays) {
                  Sources.Source var8 = var7.kind() == 0 ? Sources.RUIN_GLASS : Sources.RUIN_CLATTER;
                  float var9 = Clatter.volume(var7, var8.fileLufs(), var8.ceilingLufs());
                  if (!(var9 <= 0.0F)) {
                     this.heardClatter[var7.kind()]++;
                     this.loudestClatter[var7.kind()] = Math.max(this.loudestClatter[var7.kind()], var7.level());
                     ClientSounds.atEar(
                        var7.kind() == 0 ? (SoundEvent)ModSounds.NUKE_GLASS.get() : (SoundEvent)ModSounds.DEBRIS_FALL.get(),
                        new Vec3(var7.x(), var7.y(), var7.z()),
                        var9,
                        1.0F
                     );
                  }
               }

               this.plays.clear();
            }
         }
      }

      void tick() {
         this.after.tick();
         if (this.live) {
            Minecraft var1 = Minecraft.getInstance();
            LocalPlayer var2 = var1.player;
            Vec3 var3 = var1.gameRenderer.getMainCamera().getPosition();
            Vec3 var4 = this.d.burst();
            this.clatterTick(var3);
            Vec3 var5 = var2 == null ? null : (var2.isSpectator() ? var3 : var2.getEyePosition());
            long var6 = (long)this.a.ticks(0.0F);
            int var8 = this.meeting
               .tick(this.d.frontRadius(var6), var3.distanceTo(var4), var5 == null ? Double.NaN : var5.distanceTo(var4), var2 != null && var1.getCameraEntity() == var2);
            if ((var8 & 1) != 0) {
               this.again();
            }

            if ((var8 & 2) != 0) {
               this.arrivalTick = var6;
               this.psi = this.d.psi(var3);
               this.arrive(var3, (var8 & 4) != 0);
            }

            if ((var8 & 4) != 0 && var2 != null && var5 != null) {
               this.hit(var2, var5);
            }

            if (!this.meeting.heard()) {
               if (this.echoes != null) {
                  this.echoes.approach(var3);
               }
            } else if ((var8 & 2) == 0) {
               if (this.echoes != null) {
                  this.echoes.tick();
               }

               if (var6 - this.arrivalTick < 60L && this.psi >= 0.5) {
                  NukeDust.gust(this.a, var3, this.psi, (int)(var6 - this.arrivalTick));
               }

               this.wind(var3, var6 - this.arrivalTick);
            }
         }
      }

      String describe() {
         String var1 = String.format(
            Locale.ROOT,
            "clatter glass %d (%.0f dBA) debris %d (%.0f dBA) pending %d; ",
            this.heardClatter[0],
            this.loudestClatter[0],
            this.heardClatter[1],
            this.loudestClatter[1],
            this.clatter.pending()
         );
         return !this.meeting.heard()
            ? var1
            : String.format(
                  Locale.ROOT,
                  "direct %.2f psi vol %.3f t+ %.2fs rise %.3fms %s wind %.1fm/s body %.2f psi sway %.2fdeg jolt %.1fdeg/s open %.2f; ",
                  this.psi,
                  this.heard,
                  this.phaseTicks / 20.0,
                  this.riseMs,
                  this.pulse ? "pulse" : "file",
                  this.windPeak,
                  this.bodyPsi,
                  this.swayPeak,
                  this.swayRate,
                  this.swayOpen
               )
               + var1;
      }

      private void again() {
         SoundManager var1 = Minecraft.getInstance().getSoundManager();

         for (SoundInstance var3 : this.shots) {
            var1.stop(var3);
         }

         this.shots.clear();
         this.psi = 0.0;
         OwnSources.stop(this);
         if (this.wind != null) {
            this.wind.end();
         }

         this.wind = null;
         if (this.echoes != null) {
            this.echoes.stop();
            this.echoes = new NukeEchoes(this.a);
         }
      }

      private SoundInstance wave(SoundInstance var1, boolean var2) {
         if (var2) {
            Deafness.before(var1);
         }

         this.shots.add(var1);
         return var1;
      }

      private void arrive(Vec3 var1, boolean var2) {
         Minecraft var3 = Minecraft.getInstance();
         Vec3 var4 = this.d.burst();
         double var5 = var1.distanceTo(var4);
         double var7 = 1000.0 * this.d.overpressureKpa(var1);
         this.phaseTicks = Math.max(1.0, 20.0F * this.d.scale() * this.d.positivePhaseSeconds(var1));
         this.windPeak = this.d.blastWind(var1);
         Outdoor.Path var9 = this.path(var1, var5);
         float var10 = var9 == null ? 1.0F : Outdoor.pressureVolume(var7, FULL_PA, var9);
         float var11 = var9 == null ? 1.0F : BlastSounds.highs(var9);
         this.heard = var10;
         long var12 = this.echoes == null ? this.d.seed() : this.echoes.seed;
         SoundInstance var14 = ClientSounds.loudShot((SoundEvent)ModSounds.NUKE_BOOM_FAR.get(), var4, var10, 1.0F, var12, 1.0F, var11);
         this.wave(var14, var2);
         if (this.echoes != null) {
            this.echoes.expect(this.arrivalTick, var14);
         }

         if (var10 >= 0.005F) {
            OwnSources.Anchor var15 = OwnSources.anchor(this, var14, this.a::ticks, this.arrivalTick);
            float var16 = var9 != null && InboundConfig.CLIENT.soundMuffling.get() ? Outdoor.highs(var9) : 1.0F;
            this.riseMs = 1000.0 * BlastPulse.riseSeconds(var7);
            this.pulse = OwnSources.play(
               this,
               var15,
               0.0,
               Math.atan2(var4.z - var1.z, var4.x - var1.x),
               var10,
               BlastPulse.render(var7, this.phaseTicks / 20.0, var16),
               44100,
               true,
               var2
            );
            if (this.psi >= 1.0) {
               Vec3 var17 = new Vec3(var4.z - var1.z, 0.0, var1.x - var4.x).normalize().scale(40.0);
               this.wave(ClientSounds.atEarLoud((SoundEvent)ModSounds.NUKE_CRACK.get(), var4, var10, CRACK_TONES[0]), var2);
               this.wave(ClientSounds.atEarLoud((SoundEvent)ModSounds.NUKE_CRACK.get(), var4.add(var17), var10, CRACK_TONES[1]), var2);
               this.wave(ClientSounds.atEarLoud((SoundEvent)ModSounds.NUKE_CRACK.get(), var4.subtract(var17), var10, CRACK_TONES[2]), var2);
            } else if (!this.pulse) {
               this.wave(ClientSounds.atEarLoud((SoundEvent)ModSounds.NUKE_CRACK_FAR.get(), var4, var10, 1.0F, var12), var2);
            }

            ClientSounds.start(var14);
         }

         if (this.echoes != null) {
            this.echoes.arrive(var1, var10, 1.0F);
         }

         if (this.windPeak / 33.0 >= 0.005F && var3.options.getSoundSourceVolume(SoundSource.MASTER) > 0.0F) {
            this.wind = new AmbientLoop((SoundEvent)ModSounds.NUKE_WIND.get(), SoundSource.MASTER, 1.0F, this.d.seed(), 1.0F);
            this.wind(var1, 0L);
            var3.getSoundManager().play(this.wind);
         }
      }

      private void hit(LocalPlayer var1, Vec3 var2) {
         this.bodyPsi = this.d.psi(var2);
         this.sway(var1, var2, Math.max(1.0, 20.0F * this.d.scale() * this.d.positivePhaseSeconds(var2)));
         if ((Boolean)InboundConfig.CLIENT.nukeTinnitus.get()) {
            this.hurtEars(1000.0 * this.d.overpressureKpa(var2), this.d.positivePhaseSeconds(var2), this.path(var2, var2.distanceTo(this.d.burst())));
         }
      }

      private void hurtEars(double var1, double var3, @Nullable Outdoor.Path var5) {
         double var6 = var5 == null ? 0.0 : Outdoor.pressureLoss(var5);
         double var8 = var5 == null ? 1.0 : Outdoor.pressureHighs(var5);
         Deafness.blast(
            HearingModel.exposure(var1, var3) - var6 + 20.0 * Math.log10(Math.max(0.001, var8)), var1 / 1000.0 * Math.pow(10.0, -var6 / 20.0), this.d.seed()
         );
      }

      private void sway(LocalPlayer var1, Vec3 var2, double var3) {
         if (!CameraShake.carried(var1)) {
            Vec3 var5 = this.d.burst();
            this.swayOpen = SoundFilters.openRays(var2, Math.atan2(var5.z - var2.z, var5.x - var2.x));
            double var6 = this.a.ticks(0.0F) - this.d.arrivalTicks(var2.distanceTo(var5));
            double[] var8 = CameraShake.sway(
                  1000.0 * this.d.overpressureKpa(var2),
                  1000.0 * this.d.dynamicPressureKpa(var2),
                  this.swayOpen,
                  var3 / 20.0,
                  this.d.positivePhaseSeconds(var2),
                  var6,
                  var2.subtract(var5),
                  var1.getYRot(),
                  false
               )
               .body();
            this.swayPeak = Math.toDegrees(BodySway.peak(var8, 0));
            this.swayRate = var8.length < 2 ? 0.0 : Math.toDegrees(var8[1]) * 100.0;
         }
      }

      private void wind(Vec3 var1, long var2) {
         if (this.wind != null) {
            if (var2 > 5.0 * this.phaseTicks) {
               this.wind.end();
               this.wind = null;
            } else {
               double var4 = this.windPeak * Math.abs(BlastPulse.friedlander(var2, this.phaseTicks));
               this.wind.set(var1, this.d.burst(), (float)Math.min(1.0, var4 / 33.0), 0.0);
            }
         }
      }

      @Nullable
      private Outdoor.Path path(Vec3 var1, double var2) {
         ClientLevel var4 = Minecraft.getInstance().level;
         if (var4 == null) {
            return null;
         } else {
            Vec3 var5 = this.d.burst();
            double var6 = Math.max(var5.y - this.d.groundY(), 0.4 * this.d.fireballRadius());
            double var8 = Sightline.trace(
                  FarTerrain.of(var4), var5.x, this.d.groundY() + var6, var5.z, var1.x, var1.y, var1.z
               )
               .pathDifference();
            int var10 = Mth.floor(var5.x);
            int var11 = Mth.floor(var5.z);
            double var12 = 0.5;
            LevelChunk var14 = var4.getChunkSource().getChunk(var10 >> 4, var11 >> 4, false);
            if (var14 != null) {
               int var15 = var14.getHeight(Types.MOTION_BLOCKING, var10 & 15, var11 & 15);
               GroundMaterial var16 = GroundMaterial.of(var14.getBlockState(new BlockPos(var10, var15, var11)));
               if (var16 != null) {
                  var12 = var16.porosity;
               }
            }

            return BlastSounds.path(var2, var8, var6, (1.0 - this.a.water.under()) * var12);
         }
      }

      private record Ruins(S2C.NukeDebris packet, double at) {
      }
   }
}
