package com.flpv.inbound.client.sound;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.far.FarTerrain;
import com.flpv.inbound.client.far.Sightline;
import com.mojang.blaze3d.audio.OggAudioStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class BlastEchoes {
   static final int RAYS_PER_TICK = 12;
   static final int ARRIVAL_RAYS = 24;
   private static final double MOVED = 64.0;
   public static final double GRAIN_SECONDS = 2.8;
   private static final float SEND = 0.25F;
   private final OwnSources.Clock clock;
   private final Vec3 burst;
   private final TerrainEcho.Blast blast;
   public final long seed;
   private final CompletableFuture<float[]> grain;
   private final List<TerrainEcho.Reflection> found = new ArrayList<>();
   @Nullable
   private Vec3 from;
   private int nextRay;
   @Nullable
   private CompletableFuture<EchoMix.Mix> mix;
   @Nullable
   private EchoMix.Mix done;
   @Nullable
   private OwnSources.Anchor anchor;
   @Nullable
   private SoundInstance direct;
   private long traceSlowest;
   @Nullable
   private Vec3 heard;
   private float volume;
   private float pitch;
   @Nullable
   private Mix.Blast bus;
   @Nullable
   private CompletableFuture<float[][][]> profiles;
   private int queued;
   private boolean stopped;

   public BlastEchoes(OwnSources.Clock var1, Vec3 var2, TerrainEcho.Blast var3, SoundEvent var4, long var5) {
      this.clock = var1;
      this.burst = var2;
      this.blast = var3;
      this.seed = var5;
      this.grain = CompletableFuture.<float[]>supplyAsync(() -> read(var4, var5), Util.backgroundExecutor()).exceptionally(var0 -> {
         Inbound.LOG.warn("Terrain echo: can't read the blast sound: {}", var0.toString());
         return new float[0];
      });
   }

   public void approach(Vec3 var1) {
      this.trace(var1, 12);
   }

   public void expect(double var1, @Nullable SoundInstance var3) {
      if (!this.stopped) {
         this.direct = var3;
         this.anchor = OwnSources.anchor(this, var3, this.clock, var1);
      }
   }

   void bus(@Nullable Mix.Blast var1) {
      this.bus = var1;
   }

   public void arrive(Vec3 var1, float var2, float var3) {
      if (!this.stopped) {
         this.heard = var1;
         this.volume = var2;
         this.pitch = var3;
         this.finish();
      }
   }

   private void finish() {
      Vec3 var1 = this.heard;
      if (var1 != null && this.mix == null) {
         this.trace(var1, 24);
         ClientLevel var2 = Minecraft.getInstance().level;
         if (this.nextRay >= 72 || var2 == null || var2.dimensionType().hasCeiling()) {
            List var3 = List.copyOf(this.found);
            float var4 = this.pitch;
            this.mix = this.grain
               .<EchoMix.Mix>thenApplyAsync(var2x -> EchoMix.render(EchoMix.pitch(var2x, var4), var3), Util.backgroundExecutor())
               .exceptionally(var0 -> {
                  Inbound.LOG.warn("Terrain echo: can't mix the echoes: {}", var0.toString());
                  return EchoMix.Mix.NONE;
               });
            if (this.bus != null) {
               this.profiles = this.mix.thenApplyAsync(BlastEchoes::profiles, Util.backgroundExecutor()).exceptionally(var0 -> {
                  Inbound.LOG.warn("Terrain echo: can't measure the echoes for the blast mix: {}", var0.toString());
                  return null;
               });
            }
         }
      }
   }

   private static float[][][] profiles(EchoMix.Mix var0) {
      float[][][] var1 = new float[var0.tracks().size()][][];

      for (int var2 = 0; var2 < var1.length; var2++) {
         short[] var3 = var0.tracks().get(var2).pcm();
         float[] var4 = new float[var3.length];

         for (int var5 = 0; var5 < var4.length; var5++) {
            var4[var5] = var3[var5] / 32768.0F;
         }

         var1[var2] = new float[][]{Envelope.of(var4, 11025), Envelope.energy(var4, 11025)};
      }

      return var1;
   }

   public void tick() {
      if (!this.stopped) {
         if (this.mix == null) {
            this.finish();
         }

         if (this.mix != null && this.anchor != null && this.done == null && this.mix.isDone() && (this.profiles == null || this.profiles.isDone())) {
            this.done = this.mix.getNow(EchoMix.Mix.NONE);
            if (!this.done.tracks().isEmpty()) {
               OwnSources.reverb(this.done.t60(), 0.25F);
               Mix.Blast var1 = this.bus;
               OwnSources.Anchor var2 = this.anchor;
               float[][][] var3 = var1 != null && this.profiles != null ? this.profiles.getNow((float[][][])null) : null;
               this.queued = this.queued
                  + queue(
                     this.done,
                     var3,
                     this.volume,
                     var1,
                     (var3x, var4) -> OwnSources.play(
                        this, var2, var3x.start(), var3x.azimuth(), var4, var3x.pcm(), 11025, false, false, var1 == null ? null : var1::factor
                     )
                  );
            }
         }
      }
   }

   static int queue(EchoMix.Mix var0, @Nullable float[][][] var1, float var2, @Nullable Mix.Blast var3, BlastEchoes.Player var4) {
      int var5 = 0;

      for (int var6 = 0; var6 < var0.tracks().size(); var6++) {
         EchoMix.Track var7 = var0.tracks().get(var6);
         float var8 = Math.min(16.0F, var2 * var7.gain());
         if (var4.play(var7, var8)) {
            var5++;
            if (var3 != null && var1 != null && var6 < var1.length) {
               var3.add(Mix.Layer.own(var1[var6][0], var1[var6][1], var8, var7.start()));
            }
         }
      }

      return var5;
   }

   public boolean settled() {
      return this.stopped || this.done != null;
   }

   public void release() {
      if (!this.settled()) {
         this.stop();
      }
   }

   public void stop() {
      this.stopped = true;
      OwnSources.stop(this);
   }

   private void trace(Vec3 var1, int var2) {
      ClientLevel var3 = Minecraft.getInstance().level;
      if (var3 != null && !var3.dimensionType().hasCeiling()) {
         if (this.from == null || this.from.distanceTo(var1) > 64.0) {
            this.from = var1;
            this.nextRay = 0;
            this.found.clear();
         }

         if (this.nextRay < 72) {
            long var4 = System.nanoTime();
            Sightline.Heights var6 = ground(var3);
            Vec3 var7 = this.burst;

            for (int var8 = 0; var8 < var2 && this.nextRay < 72; this.nextRay++) {
               TerrainEcho.ray(
                  var6,
                  this.nextRay,
                  72,
                  4096.0,
                  this.from.x,
                  this.from.y,
                  this.from.z,
                  var7.x,
                  var7.y,
                  var7.z,
                  this.blast,
                  this.found
               );
               var8++;
            }

            this.traceSlowest = Math.max(this.traceSlowest, System.nanoTime() - var4);
         }
      }
   }

   private static Sightline.Heights ground(ClientLevel var0) {
      Sightline.Heights var1 = FarTerrain.of(var0);
      int var2 = var0.getMinBuildHeight() + 1;
      return (var2x, var3) -> {
         double var4 = var1.at(var2x, var3);
         return var4 <= var2 ? Double.NaN : var4;
      };
   }

   private static float[] read(SoundEvent var0, long var1) {
      Minecraft var3 = Minecraft.getInstance();
      WeighedSoundEvents var4 = var3.getSoundManager().getSoundEvent(var0.getLocation());
      if (var4 == null) {
         return new float[0];
      } else {
         Sound var5 = var4.getSound(RandomSource.create(var1));

         try {
            float[] var6;
            try (InputStream var7 = var3.getResourceManager().open(var5.getPath())) {
               OggAudioStream var8 = new OggAudioStream(var7);

               try {
                  int var9 = (int)var8.getFormat().getSampleRate();
                  int var10 = var8.getFormat().getChannels();
                  int var11 = (int)(2.8 * var9 * var10) + 8192;
                  ByteBuffer var12 = var8.readAll().order(ByteOrder.nativeOrder());
                  int var13 = Math.min(var11, var12.remaining() / 2);
                  float[] var14 = new float[var13];
                  ShortBuffer var15 = var12.asShortBuffer();

                  for (int var16 = 0; var16 < var13; var16++) {
                     var14[var16] = var15.get() / 32768.0F;
                  }

                  var6 = EchoMix.grain(var14, var10, var9, 2.8);
               } catch (Throwable var19) {
                  try {
                     var8.close();
                  } catch (Throwable var18) {
                     var19.addSuppressed(var18);
                  }

                  throw var19;
               }

               var8.close();
            }

            return var6;
         } catch (Exception var21) {
            throw new RuntimeException(var21);
         }
      }
   }

   public String describe() {
      StringBuilder var1 = new StringBuilder(
         String.format(Locale.ROOT, "echo rays %d/%d (slowest tick %.2f ms) taps %d", this.nextRay, 72, this.traceSlowest / 1000000.0, this.found.size())
      );
      EchoMix.Mix var2 = this.done;
      if (var2 != null) {
         Vec3 var3 = this.from;
         Vec3 var4 = this.burst;
         if (var3 != null) {
            var1.append(
               String.format(
                  Locale.ROOT,
                  " ear %.0f,%.0f,%.0f burst %.0f,%.0f,%.0f",
                  var3.x,
                  var3.y,
                  var3.z,
                  var4.x,
                  var4.y,
                  var4.z
               )
            );
         }

         double var5 = this.found.stream().mapToDouble(TerrainEcho.Reflection::energy).sum();
         Sound var7 = this.direct == null ? null : this.direct.getSound();
         var1.append(
            String.format(
               Locale.ROOT,
               " sum %.1fdB tracks %d queued %d t60 %.1f vol %.2f start +%.2fs by %s of %s",
               10.0 * Math.log10(Math.max(1.0E-9, var5)),
               var2.tracks().size(),
               this.queued,
               var2.t60(),
               this.volume,
               this.anchor == null ? Double.NaN : this.anchor.lateSeconds(),
               this.anchor == null ? "-" : (this.anchor.heard() ? "sound" : "tick"),
               var7 == null ? "-" : var7.getLocation().getPath()
            )
         );

         for (EchoMix.Track var9 : var2.tracks()) {
            var1.append(
               String.format(
                  Locale.ROOT, " [az %.0f start %.2fs len %.1fs x%.2f]", Math.toDegrees(var9.azimuth()), var9.start() / 20.0, var9.seconds(), var9.gain()
               )
            );
         }

         this.found
            .stream()
            .sorted(Comparator.comparingDouble(TerrainEcho.Reflection::energy).reversed())
            .limit(6L)
            .forEach(
               var1x -> var1.append(
                  String.format(
                     Locale.ROOT,
                     " {d %.2fs az %.0f %.1fdB r %.0f at %.0f,%.0f,%.0f}",
                     var1x.delay() / 20.0,
                     Math.toDegrees(var1x.azimuth()),
                     10.0 * Math.log10(var1x.energy()),
                     var1x.distance(),
                     var1x.x(),
                     var1x.y(),
                     var1x.z()
                  )
               )
            );
      }

      return var1.toString();
   }

   @FunctionalInterface
   interface Player {
      boolean play(EchoMix.Track var1, float var2);
   }
}
