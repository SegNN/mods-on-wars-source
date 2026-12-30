package com.flpv.inbound.client.sound;

import com.flpv.inbound.client.ClientWeaponSpec;
import com.flpv.inbound.client.flight.FlightTrack;
import com.flpv.inbound.client.flight.FlightTracks;
import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.util.Air;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.DoubleSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class ClientSounds {
   private static final Map<UUID, ClientSounds.Tracked> TRACKS = new HashMap<>();
   private static final RandomSource RANDOM = RandomSource.create();
   private static final Ducking DUCK = new Ducking();
   private static final int RETRY = 10;
   private static final int FADE = 4;

   private ClientSounds() {
   }

   static double now() {
      return FlightTracks.now();
   }

   public static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      BlastSounds.tick();
      Sources.tick();
      if (var0.level == null) {
         reset();
      } else {
         Iterator var1 = TRACKS.values().iterator();

         while (var1.hasNext()) {
            ClientSounds.Tracked var2 = (ClientSounds.Tracked)var1.next();
            if (current(var2.track) != var2.track) {
               var2.kill();
               var1.remove();
            }
         }

         for (FlightTrack var3 : FlightTracks.all()) {
            if (!TRACKS.containsKey(var3.id)) {
               TRACKS.put(var3.id, new ClientSounds.Tracked(var3, layers(var3)));
            }
         }

         for (FlightTrack var6 : FlightTracks.interceptors()) {
            if (!TRACKS.containsKey(var6.id)) {
               TRACKS.put(var6.id, new ClientSounds.Tracked(var6, layers(var6)));
            }
         }

         DUCK.tick();
         budget(hear(var0));
      }
   }

   static boolean playing(SoundInstance var0) {
      return Minecraft.getInstance().getSoundManager().soundEngine.instanceToChannel.containsKey(var0);
   }

   static float duck() {
      return DUCK.factor();
   }

   static void ducked(double var0) {
      DUCK.blast(var0);
   }

   private static List<ClientSounds.Voice> hear(Minecraft var0) {
      Vec3 var1 = var0.gameRenderer.getMainCamera().getPosition();
      Entity var2 = var0.getCameraEntity();
      Propagation.Weather var3 = Air.weather(var0.level);
      ArrayList var4 = new ArrayList();
      double var5 = now();
      double[] var7 = new double[1];

      for (ClientSounds.Tracked var9 : TRACKS.values()) {
         FlightTrack var10 = var9.track;
         boolean var11 = Acoustics.emissions(var10, var5, var1.x, var1.y, var1.z, var7) > 0;
         double var12 = var11 ? var7[0] : Double.NaN;
         if (var11 && !var9.reached) {
            Booms.reached(var10, var12, var1, var3);
         }

         var9.reached = var11;
         if (var10.isDead() && var12 >= var10.deathTick() + 4L) {
            var9.kill();
         } else {
            Emission var14 = var10.covers(var12) ? Emission.at(var10, var12, var1, var2 != null && var2.getUUID().equals(var10.id), var3) : null;
            if (var14 != null && var9.launchEvents && var14.phase() != var9.heardPhase) {
               EngineSound.launchEvents(var10, var14, var9.heardPhase);
               var9.heardPhase = var14.phase();
            } else if (var14 != null && var10.weapon == null && var9.heardPhase < 0) {
               InterceptorSound.heard(var14);
               var9.heardPhase = var14.phase();
            }

            for (ClientSounds.Voice var16 : var9.voices) {
               var16.hear(var14);
               var4.add(var16);
            }
         }
      }

      return var4;
   }

   private static void budget(List<ClientSounds.Voice> var0) {
      int var1 = var0.size();
      float[] var2 = new float[var1];
      boolean[] var3 = new boolean[var1];
      int[] var4 = new int[var1];

      for (int var5 = 0; var5 < var1; var5++) {
         ClientSounds.Voice var6 = (ClientSounds.Voice)var0.get(var5);
         var2[var5] = var6.gain();
         var3[var5] = var6.live();
         var4[var5] = var6.quiet;
      }

      boolean[] var8 = VoiceBudget.select(var2, var3, var4, 48);

      for (int var9 = 0; var9 < var1; var9++) {
         ClientSounds.Voice var7 = (ClientSounds.Voice)var0.get(var9);
         if (var3[var9]) {
            if (var8[var9]) {
               var7.sound.keep();
            } else {
               var7.sound.release();
            }
         } else if (var8[var9] && now() >= var7.retryAt) {
            var7.start();
         }
      }
   }

   static List<EngineSound.Layer> layers(FlightTrack var0) {
      return var0.weapon == null ? List.of(EngineSound.Layer.SAM) : ClientWeaponSpec.of(var0.weapon).airframe(!var0.bomber).layers();
   }

   private static FlightTrack current(FlightTrack var0) {
      return var0.weapon == null ? FlightTracks.interceptor(var0.id) : FlightTracks.get(var0.id);
   }

   public static String describe() {
      StringBuilder var0 = new StringBuilder();
      Vec3 var1 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      double[] var2 = new double[3];
      int var3 = 0;

      for (ClientSounds.Tracked var5 : TRACKS.values()) {
         StringBuilder var6 = new StringBuilder();

         for (ClientSounds.Voice var8 : var5.voices) {
            EngineSound var9 = var8.sound;
            if (var9 != null) {
               var3++;
               if (var9.getSound() != null && var9.loudness() > 0.01) {
                  var6.append(String.format(Locale.ROOT, " %s %.2f×%.2f", var9.describe(), var9.loudness(), var9.getPitch()));
               }
            }
         }

         if (!var6.isEmpty()) {
            var5.track.at(var5.track.lastTick(), var2);
            var0.append(
                  String.format(
                     Locale.ROOT,
                     " %s(%s %.0f)",
                     var5.track.weapon == null ? "sam" : var5.track.weapon.getSerializedName(),
                     var5.track.fromServer() ? "s" : "e",
                     Math.sqrt(
                        (var2[0] - var1.x) * (var2[0] - var1.x)
                           + (var2[1] - var1.y) * (var2[1] - var1.y)
                           + (var2[2] - var1.z) * (var2[2] - var1.z)
                     )
                  )
               )
               .append((CharSequence)var6);
         }
      }

      return var0.append(" live=").append(var3).toString();
   }

   public static void reset() {
      TRACKS.values().forEach(ClientSounds.Tracked::kill);
      TRACKS.clear();
      DUCK.reset();
      BlastSounds.reset();
      Sources.reset();
      OwnSources.reset();
   }

   public static void cancelled(Collection<UUID> var0) {
      for (UUID var2 : var0) {
         ClientSounds.Tracked var3 = TRACKS.remove(var2);
         if (var3 != null) {
            var3.kill();
         }
      }
   }

   public static SoundInstance atEar(SoundEvent var0, Vec3 var1, float var2, float var3) {
      return atEar(var0, var1, var2, var3, SoundSource.AMBIENT);
   }

   public static SoundInstance atEarLoud(SoundEvent var0, Vec3 var1, float var2, float var3) {
      return atEar(var0, var1, var2, var3, SoundSource.MASTER);
   }

   public static SoundInstance atEarLoud(SoundEvent var0, Vec3 var1, float var2, float var3, long var4) {
      SoundInstance var6 = loudShot(var0, var1, var2, var3, var4);
      play(var6);
      return var6;
   }

   public static SoundInstance loudShot(SoundEvent var0, Vec3 var1, float var2, float var3, long var4) {
      return shot(var0, var1, var2, var3, SoundSource.MASTER, RandomSource.create(var4));
   }

   public static SoundInstance loudShot(SoundEvent var0, Vec3 var1, float var2, float var3, long var4, float var6, float var7) {
      Vec3 var8 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      float var9 = SoundFilters.pathEffects() ? SoundFilters.openToward(var8, Math.atan2(var1.z - var8.z, var1.x - var8.x)) : 1.0F;
      return new ClientSounds.Shot(
         var0.getLocation(),
         SoundSource.MASTER,
         var2,
         var3,
         RandomSource.create(var4),
         Attenuation.NONE,
         toward(var8, var1),
         false,
         var6 * SoundFilters.blockedGain(var9),
         var7 * SoundFilters.blockedHighs(var9)
      );
   }

   public static SoundInstance shot(SoundEvent var0, Vec3 var1, float var2, float var3, long var4) {
      return shot(var0, var1, var2, var3, SoundSource.AMBIENT, RandomSource.create(var4));
   }

   static ClientSounds.MixedShot blastShot(SoundEvent var0, Vec3 var1, float var2, float var3, long var4, DoubleSupplier var6, int var7) {
      Vec3 var8 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      float var9 = SoundFilters.open(var8, var1.add(0.0, 1.5, 0.0));
      float var10 = farAir(var8.distanceTo(var1)) * SoundFilters.blockedHighs(var9);
      return new ClientSounds.MixedShot(
         var0, SoundSource.AMBIENT, var2, var3, RandomSource.create(var4), toward(var8, var1), SoundFilters.blockedGain(var9), var10, var6, var7
      );
   }

   static ClientSounds.MixedShot blastAtEar(
      SoundEvent var0, Vec3 var1, float var2, float var3, long var4, float var6, float var7, DoubleSupplier var8, int var9
   ) {
      Vec3 var10 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      return new ClientSounds.MixedShot(var0, SoundSource.AMBIENT, var2, var3, RandomSource.create(var4), toward(var10, var1), var6, var7, var8, var9);
   }

   public static void start(SoundInstance var0) {
      play(var0);
   }

   private static SoundInstance atEar(SoundEvent var0, Vec3 var1, float var2, float var3, SoundSource var4) {
      return atEar(var0, var1, var2, var3, var4, RANDOM);
   }

   public static void atEar(SoundEvent var0, Vec3 var1, float var2, float var3, long var4) {
      atEar(var0, var1, var2, var3, SoundSource.AMBIENT, RandomSource.create(var4));
   }

   private static SoundInstance atEar(SoundEvent var0, Vec3 var1, float var2, float var3, SoundSource var4, RandomSource var5) {
      SoundInstance var6 = shot(var0, var1, var2, var3, var4, var5);
      play(var6);
      return var6;
   }

   private static SoundInstance shot(SoundEvent var0, Vec3 var1, float var2, float var3, SoundSource var4, RandomSource var5) {
      Vec3 var6 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      float var7 = SoundFilters.open(var6, var1.add(0.0, 1.5, 0.0));
      float var8 = farAir(var6.distanceTo(var1)) * SoundFilters.blockedHighs(var7);
      return new ClientSounds.Shot(var0.getLocation(), var4, var2, var3, var5, Attenuation.NONE, toward(var6, var1), false, SoundFilters.blockedGain(var7), var8);
   }

   public static void atEar(SoundEvent var0, Vec3 var1, float var2, float var3, long var4, float var6, float var7) {
      Vec3 var8 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      play(
         new ClientSounds.Shot(
            var0.getLocation(), SoundSource.AMBIENT, var2, var3, RandomSource.create(var4), Attenuation.NONE, toward(var8, var1), false, var6, var7
         )
      );
   }

   static float farAir(double var0) {
      return Math.max(0.25F, SoundFilters.air(var0));
   }

   private static Vec3 toward(Vec3 var0, Vec3 var1) {
      Vec3 var2 = var1.subtract(var0);
      return var2.lengthSqr() < 9.0 ? var1 : var0.add(var2.normalize().scale(3.0));
   }

   private static void play(SoundInstance var0) {
      Minecraft.getInstance().getSoundManager().play(var0);
   }

   static final class MixedShot extends AbstractTickableSoundInstance implements SoundFilters.Muffled, BlastVoices.Sound {
      private final float gain;
      private final float highs;
      private final DoubleSupplier mix;
      private int life;
      private int fading = -1;

      MixedShot(SoundEvent var1, SoundSource var2, float var3, float var4, RandomSource var5, Vec3 var6, float var7, float var8, DoubleSupplier var9, int var10) {
         super(var1, var2, var5);
         this.volume = var3;
         this.pitch = var4;
         this.attenuation = Attenuation.NONE;
         this.relative = false;
         this.looping = false;
         this.delay = 0;
         this.x = var6.x;
         this.y = var6.y;
         this.z = var6.z;
         this.gain = var7;
         this.highs = var8;
         this.mix = var9;
         this.life = var10;
      }

      public float getVolume() {
         return super.getVolume() * this.level();
      }

      float level() {
         return (float)(this.mix.getAsDouble() * (this.fading < 0 ? 1.0 : Rumble.voice(this.fading, 0.0, 3)));
      }

      public void tick() {
         if (this.fading >= 0 && Rumble.voice(++this.fading, 0.0, 3) <= 0.0 || --this.life <= 0) {
            this.stop();
         }
      }

      @Override
      public void fade() {
         if (this.fading < 0) {
            this.fading = 0;
         }
      }

      @Override
      public void cut() {
         this.stop();
      }

      boolean playing() {
         return !this.isStopped() && Minecraft.getInstance().getSoundManager().soundEngine.instanceToChannel.containsKey(this);
      }

      @Override
      public boolean over() {
         return !this.playing();
      }

      @Override
      public boolean held() {
         ChannelHandle var1 = (ChannelHandle)Minecraft.getInstance().getSoundManager().soundEngine.instanceToChannel.get(this);
         return var1 != null && !var1.isStopped();
      }

      float volume0() {
         return this.volume;
      }

      @Override
      public float lowpassGain() {
         return this.gain;
      }

      @Override
      public float lowpassHighs() {
         return this.highs;
      }
   }

   private static final class Shot extends SimpleSoundInstance implements SoundFilters.Muffled {
      private final float gain;
      private final float highs;

      Shot(
         ResourceLocation var1, SoundSource var2, float var3, float var4, RandomSource var5, Attenuation var6, Vec3 var7, boolean var8, float var9, float var10
      ) {
         super(var1, var2, var3, var4, var5, false, 0, var6, var7.x, var7.y, var7.z, var8);
         this.gain = var9;
         this.highs = var10;
      }

      @Override
      public float lowpassGain() {
         return this.gain;
      }

      @Override
      public float lowpassHighs() {
         return this.highs;
      }
   }

   private static final class Tracked {
      final FlightTrack track;
      final Occlusion occlusion = new Occlusion();
      final List<ClientSounds.Voice> voices;
      final boolean launchEvents;
      int heardPhase = -1;
      boolean reached;

      Tracked(FlightTrack var1, List<EngineSound.Layer> var2) {
         this.track = var1;
         this.voices = var2.stream().map(var2x -> new ClientSounds.Voice(var1, this.occlusion, var2x)).toList();
         this.launchEvents = var2.contains(EngineSound.Layer.BOOSTER);
      }

      void kill() {
         this.voices.forEach(ClientSounds.Voice::kill);
      }
   }

   private static final class Voice {
      final FlightTrack track;
      final Occlusion occlusion;
      final EngineSound.Layer layer;
      Emission heard;
      EngineSound.Tone tone;
      int quiet;
      long retryAt;
      EngineSound sound;

      Voice(FlightTrack var1, Occlusion var2, EngineSound.Layer var3) {
         this.track = var1;
         this.occlusion = var2;
         this.layer = var3;
      }

      void hear(Emission var1) {
         this.heard = var1;
         this.tone = var1 == null ? null : this.layer.tone(this.track, var1);
         this.quiet = this.gain() >= 0.005F ? 0 : this.quiet + 1;
         if (this.sound != null) {
            this.sound.aim(this.heard, this.tone);
         }
      }

      float gain() {
         return this.tone == null ? 0.0F : (float)this.tone.gain();
      }

      boolean live() {
         if (this.sound != null && (this.sound.isStopped() || !ClientSounds.playing(this.sound))) {
            this.kill();
         }

         return this.sound != null;
      }

      void start() {
         SoundManager var1 = Minecraft.getInstance().getSoundManager();
         EngineSound var2 = new EngineSound(this.track, this.occlusion, this.layer);
         var2.aim(this.heard, this.tone);
         var2.tick();
         var1.play(var2);
         if (ClientSounds.playing(var2)) {
            this.sound = var2;
         } else {
            this.retryAt = FlightTracks.now() + 10L;
         }
      }

      void kill() {
         if (this.sound != null) {
            this.sound.kill();
            if (!ClientSounds.playing(this.sound)) {
               Minecraft.getInstance().getSoundManager().soundEngine.tickingSounds.remove(this.sound);
            }
         }

         this.sound = null;
      }
   }
}
