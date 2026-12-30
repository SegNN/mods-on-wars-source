package com.flpv.inbound.client.sound;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.far.FarBlasts;
import com.flpv.inbound.client.fx.BlastHit;
import com.flpv.inbound.client.fx.BlastSource;
import com.flpv.inbound.client.fx.ClientAir;
import com.flpv.inbound.client.fx.FuelBurn;
import com.flpv.inbound.client.nuclear.Deafness;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.nuclear.model.ChemicalFront;
import com.flpv.inbound.nuclear.model.HearingModel;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.sound.Spectra;
import com.flpv.inbound.warhead.BunkerImpact;
import com.flpv.inbound.warhead.GroundMaterial;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class BlastSounds {
   static final double IMPACT_LUFS = -6.4;
   static final double DEEP_LUFS = -7.7;
   static final double VENT_LUFS = -11.2;
   static final double CAVE_LUFS = -9.3;
   static final double QUAKE_LUFS = -7.7;
   private static final long SUB_SALT = 25214903917L;
   static final int PULSE_RESERVE = 4;
   private static final List<BlastEchoes> ECHOES = new ArrayList<>();
   private static final float AUDIBLE = 0.005F;
   private static long ticks;
   private static final Mix MIX = new Mix();
   private static final Rumble RUMBLE = new Rumble();
   private static final BlastVoices VOICES = new BlastVoices(RUMBLE);
   static final double RUMBLE_LUFS = -13.5;
   private static final BlastSounds.RumbleLoop[] LOOPS = new BlastSounds.RumbleLoop[4];
   private static final int[] LOOP_RETRY = new int[4];
   private static int reach = BlastVoices.reach(255, 1);
   private static final List<BlastSounds.Late> LATE = new ArrayList<>();
   private static final RandomSource SEEDS = RandomSource.create();
   private static final List<CraterFire> FIRES = new ArrayList<>();
   private static final Quarters FIRE = new Quarters();
   private static final FireRays FIRE_RAYS = new FireRays();
   private static final AmbientLoop[] FIRE_LOOPS = new AmbientLoop[4];
   private static final int[] FIRE_RETRY = new int[4];
   private static final int[] FIRE_QUIET = new int[4];
   private static String last = "";
   @Nullable
   private static BlastEchoes lastEchoes;
   static final double AIR_IMPEDANCE = 412.972;
   static final double EJECTA_FALL_S = 2.0;

   private BlastSounds() {
   }

   public static double range(BlastSource var0) {
      return Math.min(32000.0, HearingModel.audibleRangeM(var0.chargeKg()));
   }

   @Nullable
   public static Outdoor.Heard far(BlastSource var0, Vec3 var1, double var2, GroundMaterial var4, double var5, double var7, long var9) {
      Outdoor.Path var11 = path(var5, var7, var2, var4.porosity);
      if (var11 == null) {
         return null;
      } else {
         Outdoor.Heard var12 = Outdoor.hear(range(var0), var0.underground() ? atNear(var0, -7.7) : BlastMix.v640(var0), var11);
         float var13 = var12.volume();
         if (var13 < 0.005F) {
            return var12;
         } else {
            float var14 = highs(var11);
            SoundEvent var15 = var0.underground() ? (SoundEvent)ModSounds.BOMB_DEEP.get() : (SoundEvent)ModSounds.BLAST_FAR.get();
            float var16 = var0.underground() ? 1.0F : BlastMix.pitch(var0.chargeKg());
            Mix.Blast var17 = mixed(var15, var13, var16, var9);
            voice(var17, List.of(ClientSounds.blastAtEar(var15, var1, var13, var16, var9, 1.0F, var14, var17::factor, life(var17))), var1, var16, false);
            return var12;
         }
      }
   }

   @Nullable
   public static Outdoor.Path path(double var0, double var2, double var4, double var6) {
      Minecraft var8 = Minecraft.getInstance();
      ClientLevel var9 = var8.level;
      if (var9 == null) {
         return null;
      } else {
         Vec3 var10 = var8.gameRenderer.getMainCamera().getPosition();
         int var11 = Mth.floor(var10.x);
         int var12 = Mth.floor(var10.z);
         int var13 = var9.getHeight(Types.MOTION_BLOCKING, var11, var12);
         GroundMaterial var14 = GroundMaterial.of(var9.getBlockState(new BlockPos(var11, var13 - 1, var12)));
         return new Outdoor.Path(
            var0,
            var2,
            var4,
            Math.max(1.5, var10.y - var13),
            var6,
            var14 == null ? 0.5 : var14.porosity,
            var9.dimensionType().hasSkyLight() ? Propagation.refraction(ClientAir.now().stability()) : 0.0,
            var9.getRainLevel(1.0F),
            var9.getThunderLevel(1.0F)
         );
      }
   }

   public static float highs(Outdoor.Path var0) {
      return SoundFilters.pathEffects() ? Outdoor.highs(var0) * ClientSounds.farAir(var0.d()) : 1.0F;
   }

   @Nullable
   public static BlastEchoes echoes(final BlastSource var0, Vec3 var1, long var2, OwnSources.Clock var4) {
      ECHOES.removeIf(BlastEchoes::settled);
      if (OwnSources.free() - 8 * ECHOES.size() < 12) {
         return null;
      } else {
         final double var5 = var0.chargeKg();
         final ChemicalFront var7 = var5 > 0.0 ? ChemicalFront.cached(var5, var0.surface()) : null;
         BlastEchoes var8 = new BlastEchoes(var4, var1, new TerrainEcho.Blast() {
            @Override
            public double arrivalTicks(double var1) {
               return FarBlasts.arrivalTicks(var7, var1);
            }

            @Override
            public double pressure(double var1) {
               return BlastModel.overpressureKpa(var1, var5, var0.surface());
            }
         }, (SoundEvent)ModSounds.BLAST_FAR.get(), var2);
         ECHOES.add(var8);
         return var8;
      }
   }

   public static void arrive(BlastSource var0, Vec3 var1, long var2, OwnSources.Clock var4, @Nullable BlastEchoes var5) {
      double var6 = var4.ticks(0.0F);
      Vec3 var8 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      double var9 = var8.distanceTo(var1);
      double var11 = BlastMix.pressure(var0, var9);
      double var13 = BlastMix.loudness(var11);
      BlastMix.Layers var15 = BlastMix.at(var0, var9);
      float var16 = BlastMix.pitch(var0.chargeKg());
      ClientSounds.ducked(var13);
      ArrayList var17 = new ArrayList(4);
      ClientSounds.MixedShot var18 = null;
      float var19 = 0.0F;
      float[] var20 = new float[]{var15.near(), var15.mid(), var15.far()};
      SoundEvent[] var21 = new SoundEvent[]{
         (SoundEvent)ModSounds.BLAST_NEAR.get(), (SoundEvent)ModSounds.BLAST_MID.get(), (SoundEvent)ModSounds.BLAST_FAR.get()
      };
      Mix.Blast var22 = MIX.blast(ticks);

      for (int var23 = 0; var23 < 3; var23++) {
         if (!(var20[var23] < 0.005F)) {
            Mix.Layer var24 = new Mix.Layer(
               Envelopes.of(var21[var23].getLocation()), Envelopes.energy(var21[var23], var2), var16, var20[var23], Mix.Kind.VIEW, 0.0
            );
            var22.add(var24);
            ClientSounds.MixedShot var25 = ClientSounds.blastShot(var21[var23], var1, var20[var23], var16, var2, var22::factor, life(var24));
            var17.add(var25);
            if (var20[var23] > var19) {
               var19 = var20[var23];
               var18 = var25;
            }
         }
      }

      if (var15.sub() >= 0.005F) {
         SoundEvent var29 = (SoundEvent)ModSounds.BLAST_SUB.get();
         Mix.Layer var31 = new Mix.Layer(Envelopes.of(var29.getLocation()), Envelopes.energy(var29, var2 ^ 25214903917L), var16, var15.sub(), Mix.Kind.APART, 0.0);
         var22.add(var31);
         var17.add(ClientSounds.blastShot(var29, var1, var15.sub(), var16, var2 ^ 25214903917L, var22::factor, life(var31)));
      }

      if (var5 != null) {
         var5.bus(var22);
         var5.expect(var6, var18);
      }

      Object var30 = new Object();
      OwnSources.Anchor var32 = OwnSources.anchor(var30, var18, var4, var6);
      if (var18 != null) {
         LATE.add(new BlastSounds.Late(var22, var32));
      }

      boolean var33 = false;
      if (var15.pulse() >= 0.005F) {
         short[] var26 = BlastPulse.render(var11, BlastMix.phase(var0, var9), 1.0);
         float[] var27 = new float[var26.length];

         for (int var28 = 0; var28 < var27.length; var28++) {
            var27[var28] = var26[var28] / 32768.0F;
         }

         var33 = OwnSources.play(
            var30, var32, 0.0, Math.atan2(var1.z - var8.z, var1.x - var8.x), var15.pulse(), var26, 44100, true, true, var22::factor
         );
         if (var33) {
            var22.add(Mix.Layer.own(Envelope.of(var27, 44100), Envelope.energy(var27, 44100), var15.pulse(), 0.0));
         }
      }

      last = String.format(
         Locale.ROOT,
         "%s %.0f kg d %.0f p %.0f Pa (%.1f dB) phase %.1f ms loud %.1f LUFS pitch %.2f near %.2f mid %.2f far %.2f sub %.2f pulse %.2f %s echo %s",
         var0.weapon() == null ? "air" : var0.weapon().name(),
         var0.chargeKg(),
         var9,
         var11,
         20.0 * Math.log10(Math.max(var11, 1.0E-9) / 2.0E-5),
         1000.0 * BlastMix.phase(var0, var9),
         var13,
         var16,
         var15.near(),
         var15.mid(),
         var15.far(),
         var15.sub(),
         var15.pulse(),
         var33 ? "played" : "-",
         var5 == null ? "-" : "on"
      );
      if (var5 != null) {
         lastEchoes = var5;
      }

      voice(var22, var17, var1, var16, true);
      if (var5 != null) {
         var5.arrive(var8, BlastMix.uncapped(var13 - -15.0), var16);
      }
   }

   private static void voice(Mix.Blast var0, List<ClientSounds.MixedShot> var1, Vec3 var2, float var3, boolean var4) {
      if (!var1.isEmpty()) {
         Vec3 var5 = ear();
         ClientSounds.MixedShot var6 = (ClientSounds.MixedShot)var1.get(0);

         for (ClientSounds.MixedShot var8 : var1) {
            if (var8.volume0() > var6.volume0()) {
               var6 = var8;
            }
         }

         float var14 = var6.lowpassGain();
         int var15 = soundTick();
         int var9 = VOICES.yielded;
         BlastVoices.Voice var10 = VOICES.admit(
            var0, var1, var15, Math.atan2(var2.z - var5.z, var2.x - var5.x), var3, var14 * var14, var6.lowpassHighs(), free()
         );
         if (var10 != null) {
            boolean[] var11 = new boolean[var1.size()];

            for (int var12 = 0; var12 < var11.length; var12++) {
               ClientSounds.MixedShot var13 = (ClientSounds.MixedShot)var1.get(var12);
               if (var4) {
                  Deafness.before(var13);
               }

               ClientSounds.start(var13);
               var11[var12] = var13.playing();
            }

            VOICES.started(var10, var11, var15);
         }

         if (var10 == null || var10.fading() || VOICES.yielded != var9) {
            rumble(true);
         }
      }
   }

   private static int free() {
      int var0 = 0;

      for (Entry var2 : Minecraft.getInstance().getSoundManager().soundEngine.instanceToChannel.entrySet()) {
         if (!((ChannelHandle)var2.getValue()).isStopped()) {
            Sound var3 = ((SoundInstance)var2.getKey()).getSound();
            if (var3 == null || !var3.shouldStream()) {
               var0++;
            }
         }
      }

      return reach - var0;
   }

   private static int soundTick() {
      return Minecraft.getInstance().getSoundManager().soundEngine.tickCount;
   }

   public static String describe() {
      if (last.isEmpty()) {
         return "";
      } else {
         BlastEchoes var0 = lastEchoes;
         return last + (var0 == null ? "" : "; " + var0.describe()) + "; " + voices() + "; " + BlastHit.describe();
      }
   }

   static String voices() {
      StringBuilder var0 = new StringBuilder(
         String.format(
            Locale.ROOT,
            "voices %d/%d cap %d requested %d started %d refused %d rumble %d yielded %d loops",
            VOICES.steady(),
            VOICES.channels(),
            VOICES.cap(),
            VOICES.requested,
            VOICES.started,
            VOICES.refused,
            VOICES.toRumble,
            VOICES.yielded
         )
      );

      for (int var1 = 0; var1 < 4; var1++) {
         var0.append(String.format(Locale.ROOT, " %.2f", Rumble.volume(RUMBLE.potential(var1), -13.5)));
      }

      return var0.toString();
   }

   public static OwnSources.Clock clock() {
      long var0 = ticks;
      return var2 -> (float)(ticks - var0) + var2;
   }

   static void tick() {
      ticks++;
      FIRE.clear();
      FIRES.removeIf(var0 -> !var0.tick(Minecraft.getInstance()));
      FIRE_RAYS.tick(FIRES, ear(), SoundFilters.WORLD, FIRE);
      fireLoops();
      MIX.at(ticks);
      LATE.removeIf(var0 -> {
         if (Double.isNaN(var0.anchor().zero())) {
            return false;
         } else {
            var0.blast().late(20.0 * var0.anchor().lateSeconds());
            return true;
         }
      });
      VOICES.prune(soundTick());
      if (VOICES.reserve(soundTick(), free()) > 0) {
         rumble(true);
      }

      rumble(false);
   }

   private static void fireLoops() {
      Minecraft var0 = Minecraft.getInstance();
      boolean var1 = var0.options.getSoundSourceVolume(SoundSource.AMBIENT) > 0.0F;
      Vec3 var2 = ear();

      for (int var3 = 0; var3 < 4; var3++) {
         if (FIRE_RETRY[var3] > 0) {
            FIRE_RETRY[var3]--;
         }

         float var4 = FIRE.volume(var3);
         boolean var5 = FIRE.plays(var3);
         FIRE_QUIET[var3] = var5 ? 0 : FIRE_QUIET[var3] + 1;
         double var6 = Quarters.azimuth(var3);
         Vec3 var8 = var2.add(Math.cos(var6) * 10.0, 0.0, Math.sin(var6) * 10.0);
         AmbientLoop var9 = FIRE_LOOPS[var3];
         if (var9 != null && var9.playing() && FIRE_QUIET[var3] <= 20) {
            var9.set(var2, var8, var4, FIRE.highs(var3), 1.0F);
         } else {
            if (var9 != null) {
               var9.end();
            }

            FIRE_LOOPS[var3] = null;
            if (var5 && var1 && FIRE_RETRY[var3] <= 0) {
               AmbientLoop var10 = new AmbientLoop(
                  (SoundEvent)ModSounds.BLAST_FIRE.get(), SoundSource.AMBIENT, 1.0F, variant((SoundEvent)ModSounds.BLAST_FIRE.get(), var3)
               );
               var10.set(var2, var8, var4, FIRE.highs(var3), 1.0F);
               var0.getSoundManager().play(var10);
               FIRE_RETRY[var3] = 20;
               FIRE_LOOPS[var3] = var10;
            }
         }
      }
   }

   private static void rumble(boolean var0) {
      Minecraft var1 = Minecraft.getInstance();
      boolean var2 = var1.options.getSoundSourceVolume(SoundSource.AMBIENT) > 0.0F;
      RUMBLE.tick(soundTick());
      float var3 = Rumble.volume(RUMBLE.potentialTotal(), -13.5);

      for (int var4 = 0; var4 < 4; var4++) {
         if (!var0 && LOOP_RETRY[var4] > 0) {
            LOOP_RETRY[var4]--;
         }

         boolean var5 = var0 || RUMBLE.keep(var4, var3);
         BlastSounds.RumbleLoop var6 = LOOPS[var4];
         if (var6 != null && var6.playing() && var5) {
            if (var0) {
               var6.now();
            }
         } else {
            if (var6 != null) {
               var6.end();
            }

            LOOPS[var4] = null;
            if (RUMBLE.plays(var4, var3) && var2 && LOOP_RETRY[var4] <= 0) {
               BlastSounds.RumbleLoop var7 = new BlastSounds.RumbleLoop(var4);
               var7.aim();
               var7.prime();
               var1.getSoundManager().play(var7);
               LOOP_RETRY[var4] = 20;
               LOOPS[var4] = var7;
            }
         }
      }
   }

   private static long variant(SoundEvent var0, int var1) {
      WeighedSoundEvents var2 = Minecraft.getInstance().getSoundManager().getSoundEvent(var0.getLocation());
      return Quarters.seed(var2 == null ? 1 : var2.getWeight(), var1);
   }

   static void engineLoaded() {
      Arrays.fill(LOOPS, null);
      Arrays.fill(FIRE_LOOPS, null);
      RUMBLE.clear();
      int[] var0 = OwnSources.deviceSources();
      if (var0 != null) {
         VOICES.device(var0[0], var0[1]);
         reach = BlastVoices.reach(var0[0], var0[1]);
         Inbound.LOG
            .info(
               "Blast voices: device {} mono + {} stereo sources, {} engine channels reachable, {} for blast sounds",
               new Object[]{var0[0], var0[1], reach, VOICES.cap()}
            );
      }
   }

   private static Mix.Blast mixed(SoundEvent var0, float var1, float var2, long var3) {
      Mix.Blast var5 = MIX.blast(ticks);
      var5.add(new Mix.Layer(Envelopes.of(var0.getLocation()), Envelopes.energy(var0, var3), var2, var1, Mix.Kind.APART, 0.0));
      return var5;
   }

   private static int life(Mix.Layer var0) {
      return (int)Math.ceil(var0.ticks()) + 20;
   }

   private static int life(Mix.Blast var0) {
      return life(var0.layers.get(0));
   }

   static void reset() {
      ECHOES.forEach(BlastEchoes::stop);
      ECHOES.clear();
      MIX.reset();
      LATE.clear();
      VOICES.reset();
      RUMBLE.clear();

      for (int var0 = 0; var0 < LOOPS.length; var0++) {
         if (LOOPS[var0] != null) {
            LOOPS[var0].end();
         }

         LOOPS[var0] = null;
      }

      FIRES.clear();
      FIRE.clear();

      for (int var1 = 0; var1 < FIRE_LOOPS.length; var1++) {
         if (FIRE_LOOPS[var1] != null) {
            FIRE_LOOPS[var1].end();
         }

         FIRE_LOOPS[var1] = null;
      }

      lastEchoes = null;
      last = "";
   }

   public static void buried(BlastSource var0, Vec3 var1, boolean var2) {
      double var3 = BlastMix.pressure(var0, ear().distanceTo(var1));
      float var5 = byPressure(var3, var2 ? -9.3 : -7.7);
      if (!(var5 < 0.005F)) {
         ClientSounds.ducked(BlastMix.loudness(var3));
         SoundEvent var6 = var2 ? (SoundEvent)ModSounds.BOMB_CAVE.get() : (SoundEvent)ModSounds.BOMB_DEEP.get();
         bomb(var6, var1, var5, 1.0F);
      }
   }

   public static void bunkerImpact(Vec3 var0, double var1) {
      float var3 = byPressure(BlastMix.pressure(BlastSource.air(BunkerImpact.airTnt(var1)), ear().distanceTo(var0)), -6.4);
      if (var3 >= 0.005F) {
         bomb((SoundEvent)ModSounds.BOMB_IMPACT.get(), var0, var3, 1.0F);
      }
   }

   public static void vent(Vec3 var0, double var1) {
      float var3 = byPressure(BlastMix.pressure(BlastSource.air(var1), ear().distanceTo(var0)), -11.2);
      if (var3 >= 0.005F) {
         bomb((SoundEvent)ModSounds.BOMB_VENT.get(), var0, var3, 1.0F);
      }
   }

   public static void collapse(Vec3 var0, double var1) {
      float var3 = byPressure(BlastMix.pressure(BlastSource.air(BunkerImpact.airTnt(var1)), ear().distanceTo(var0)), -7.7);
      if (var3 >= 0.005F) {
         bomb((SoundEvent)ModSounds.BOMB_QUAKE.get(), var0, var3, 0.8F);
      }
   }

   static float byPressure(double var0, double var2) {
      return BlastMix.gain(BlastMix.loudness(var0) - var2);
   }

   static float atNear(BlastSource var0, double var1) {
      return byPressure(BlastMix.pressure(var0, 640.0), var1);
   }

   private static Vec3 ear() {
      return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
   }

   public static void quake() {
      Vec3 var0 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      bomb((SoundEvent)ModSounds.BOMB_QUAKE.get(), var0.add(0.0, -4.0, 0.0), 1.0F, 1.0F);
   }

   public static void quake(double var0) {
      float var2 = byPressure(rumblePa(var0), -7.7);
      if (!(var2 < 0.005F)) {
         Vec3 var3 = ear();
         bomb((SoundEvent)ModSounds.BOMB_QUAKE.get(), var3.add(0.0, -4.0, 0.0), var2, 1.0F);
      }
   }

   static double rumblePa(double var0) {
      return 412.972 * Math.max(0.0, var0);
   }

   private static void bomb(SoundEvent var0, Vec3 var1, float var2, float var3) {
      long var4 = SEEDS.nextLong();
      Mix.Blast var6 = mixed(var0, var2, var3, var4);
      voice(var6, List.of(ClientSounds.blastShot(var0, var1, var2, var3, var4, var6::factor, life(var6))), var1, var3, false);
   }

   public static void debris(Vec3 var0, double var1, double var3, float var5) {
      Sources.play(
         (SoundEvent)ModSounds.DEBRIS_FALL.get(), var0, Sources.EJECTA.power(Sources.fall(var1, var3, 2.0, Spectra.DEBRIS_FALL)), var5, BlastSounds::oneShot
      );
   }

   private static void oneShot(SoundEvent var0, Vec3 var1, float var2, float var3) {
      long var4 = SEEDS.nextLong();
      Mix.Blast var6 = mixed(var0, var2, var3, var4);
      voice(var6, List.of(ClientSounds.blastShot(var0, var1, var2, var3, var4, var6::factor, life(var6))), var1, var3, false);
   }

   public static void fire(FuelBurn var0, int var1) {
      ClientLevel var2 = Minecraft.getInstance().level;
      if (var2 != null && var0.law().watts() > 0.0) {
         FIRES.add(new CraterFire(var0, var2, var1));
      }
   }

   private record Late(Mix.Blast blast, OwnSources.Anchor anchor) {
   }

   private static final class RumbleLoop extends AmbientLoop {
      private final int q;
      private boolean released;

      RumbleLoop(int var1) {
         super(
            (SoundEvent)ModSounds.BLAST_RUMBLE.get(),
            SoundSource.AMBIENT,
            BlastSounds.RUMBLE.pitch(var1),
            BlastSounds.variant((SoundEvent)ModSounds.BLAST_RUMBLE.get(), var1),
            1.0F
         );
         this.q = var1;
      }

      void aim() {
         Vec3 var1 = BlastSounds.ear();
         double var2 = Rumble.azimuth(this.q);
         this.set(
            var1,
            var1.add(Math.cos(var2) * 10.0, 0.0, Math.sin(var2) * 10.0),
            Rumble.volume(BlastSounds.RUMBLE.power(this.q), -13.5),
            BlastSounds.RUMBLE.highs(this.q),
            BlastSounds.RUMBLE.pitch(this.q)
         );
      }

      @Override
      public void tick() {
         if (!this.released) {
            BlastSounds.RUMBLE.tick(BlastSounds.soundTick());
            this.aim();
         }

         super.tick();
      }

      @Override
      public void end() {
         this.released = true;
         super.end();
      }

      void now() {
         this.aim();
         this.prime();
         ChannelHandle var1 = (ChannelHandle)Minecraft.getInstance().getSoundManager().soundEngine.instanceToChannel.get(this);
         if (var1 != null && this.getSound() != null) {
            float var2 = Math.max(0.0F, Math.min(1.0F, this.getVolume() * Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.AMBIENT)));
            var1.execute(var1x -> var1x.setVolume(var2));
         }
      }
   }
}
