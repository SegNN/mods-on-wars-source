package com.flpv.inbound.client.sound;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.nuclear.Deafness;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.DoubleSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

public final class OwnSources {
   public static final int MAX = 12;
   private static final double LATE = 0.03;
   private static final double WHOLE_LATE = 1.0;
   private static final double ANCHOR_WAIT = 40.0;
   private static final float FILTER_STEP = 0.005F;
   private static final List<OwnSources.Voice> VOICES = new ArrayList<>();
   private static final List<OwnSources.Anchor> ANCHORS = new CopyOnWriteArrayList<>();
   private static int filter;
   private static int slot;
   private static int effect;
   private static boolean paused;
   private static int started;

   private OwnSources() {
   }

   public static OwnSources.Anchor anchor(Object var0, @Nullable SoundInstance var1, OwnSources.Clock var2, double var3) {
      OwnSources.Anchor var5 = new OwnSources.Anchor(var0, var1, var2, var3);
      if (var1 == null) {
         var5.zero = var3;
      } else {
         ANCHORS.add(var5);
      }

      return var5;
   }

   public static int free() {
      return 12 - VOICES.size();
   }

   public static void onSource(PlaySoundSourceEvent var0) {
      if (!ANCHORS.isEmpty()) {
         long var1 = System.nanoTime();

         for (OwnSources.Anchor var4 : ANCHORS) {
            if (var4.sound == var0.getSound() && var4.started == 0L) {
               var4.started = var1;
            }
         }
      }
   }

   public static boolean play(Object var0, OwnSources.Anchor var1, double var2, double var4, float var6, short[] var7, int var8) {
      return play(var0, var1, var2, var4, var6, var7, var8, false);
   }

   public static boolean play(Object var0, OwnSources.Anchor var1, double var2, double var4, float var6, short[] var7, int var8, boolean var9) {
      return play(var0, var1, var2, var4, var6, var7, var8, var9, false);
   }

   public static boolean play(Object var0, OwnSources.Anchor var1, double var2, double var4, float var6, short[] var7, int var8, boolean var9, boolean var10) {
      return play(var0, var1, var2, var4, var6, var7, var8, var9, var10, (DoubleSupplier)null);
   }

   public static boolean play(
      Object var0,
      OwnSources.Anchor var1,
      double var2,
      double var4,
      float var6,
      short[] var7,
      int var8,
      boolean var9,
      boolean var10,
      @Nullable DoubleSupplier var11
   ) {
      if (var7.length != 0 && VOICES.size() < 12 && ready()) {
         OwnSources.Voice var12 = new OwnSources.Voice(var0, var1, var2, var4, var6, var7, var8, var9, 1.0F);
         if (var10) {
            var12.heard = new float[]{Deafness.gain(), Deafness.highs()};
         }

         var12.mix = var11;
         var12.applied = var11 == null ? var6 : (float)(var6 * var11.getAsDouble());

         try {
            var12.buffer = AL10.alGenBuffers();
            if (var12.buffer == 0 || !AL10.alIsBuffer(var12.buffer)) {
               var12.buffer = 0;
               spent();
               return false;
            }

            ShortBuffer var13 = BufferUtils.createShortBuffer(var7.length).put(var7).flip();
            AL10.alBufferData(var12.buffer, 4353, var13, var8);
            var12.source = AL10.alGenSources();
            if (var12.source == 0 || !AL10.alIsSource(var12.source) || AL10.alGetBufferi(var12.buffer, 8196) <= 0) {
               if (var12.source != 0 && !AL10.alIsSource(var12.source)) {
                  var12.source = 0;
               }

               free(var12);
               spent();
               return false;
            }

            AL10.alSourcei(var12.source, 4105, var12.buffer);
            AL10.alSourcei(var12.source, 4103, 0);
            AL10.alSourcei(var12.source, 514, 0);
            AL10.alSourcei(var12.source, 53248, 0);
            AL10.alSourcef(var12.source, 4110, 16.0F);
            AL10.alSourcef(var12.source, 4106, var12.applied);
            if (effects()) {
               filter(var12, var12.heard == null ? Deafness.gain() : var12.heard[0], var12.heard == null ? Deafness.highs() : var12.heard[1]);
            }
         } catch (RuntimeException | LinkageError var14) {
            Inbound.LOG.warn("Own OpenAL source failed: {}", var14.toString());
            free(var12);
            return false;
         }

         VOICES.add(var12);
         return true;
      } else {
         return false;
      }
   }

   public static void reverb(double var0, float var2) {
      if (ready() && effects() && slot > 0) {
         EXTEfx.alEffectf(effect, 5, (float)Math.max(0.1, Math.min(20.0, var0)));
         EXTEfx.alAuxiliaryEffectSloti(slot, 1, effect);
         EXTEfx.alAuxiliaryEffectSlotf(slot, 2, Math.max(0.0F, Math.min(1.0F, var2)));
      }
   }

   public static void frame(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL && (!VOICES.isEmpty() || !ANCHORS.isEmpty())) {
         Minecraft var1 = Minecraft.getInstance();
         float var2 = var0.getPartialTick();
         boolean var3 = var1.isPaused();
         if (!var3) {
            anchors(var1, var2);
         }

         if (VOICES.isEmpty()) {
            paused = var3;
         } else if (!ready()) {
            VOICES.clear();
         } else if (var3) {
            if (!paused) {
               for (OwnSources.Voice var5 : VOICES) {
                  if (var5.started && AL10.alGetSourcei(var5.source, 4112) == 4114) {
                     AL10.alSourcePause(var5.source);
                     var5.held = true;
                  }
               }
            }

            paused = true;
         } else {
            if (paused) {
               for (OwnSources.Voice var16 : VOICES) {
                  if (var16.held) {
                     AL10.alSourcePlay(var16.source);
                  }

                  var16.held = false;
               }

               paused = false;
            }

            Vec3 var15 = var1.gameRenderer.getMainCamera().getPosition();
            float var17 = Deafness.gain();
            float var6 = Deafness.highs();
            boolean var7 = effects();
            Iterator var8 = VOICES.iterator();

            while (var8.hasNext()) {
               OwnSources.Voice var9 = (OwnSources.Voice)var8.next();
               if (var9.started && AL10.alGetSourcei(var9.source, 4112) == 4116) {
                  free(var9);
                  var8.remove();
               } else {
                  AL10.alSource3f(
                     var9.source,
                     4100,
                     (float)(var15.x + Math.cos(var9.azimuth) * 3.0),
                     (float)var15.y,
                     (float)(var15.z + Math.sin(var9.azimuth) * 3.0)
                  );
                  if (var7) {
                     filter(var9, var9.heard == null ? var17 : var9.heard[0], var9.heard == null ? var6 : var9.heard[1]);
                  }

                  if (var9.mix != null) {
                     float var10 = (float)(var9.gain * var9.mix.getAsDouble());
                     if (Math.abs(var10 - var9.applied) > 0.002F * Math.max(var9.gain, 1.0E-6F)) {
                        AL10.alSourcef(var9.source, 4106, var10);
                        var9.applied = var10;
                     }
                  }

                  if (!var9.started) {
                     double var18 = var9.anchor.zero + var9.after;
                     if (!Double.isNaN(var18)) {
                        double var12 = (var9.anchor.clock.ticks(var2) - var18) / 20.0;
                        if (!(var12 < 0.0)) {
                           if (var12 > (var9.whole ? 1.0 : (double)var9.pcm.length / var9.rate)) {
                              free(var9);
                              var8.remove();
                           } else {
                              if (var12 > 0.03 && !var9.whole) {
                                 AL10.alSourcef(var9.source, 4132, (float)var12);
                              }

                              var9.obstruct(SoundFilters.openToward(var15, var9.azimuth));
                              if (var7) {
                                 filter(var9, var9.heard == null ? var17 : var9.heard[0], var9.heard == null ? var6 : var9.heard[1]);
                              }

                              AL10.alSourcePlay(var9.source);
                              var9.started = true;
                              started++;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void spent() {
      AL10.alGetError();
   }

   private static void filter(OwnSources.Voice var0, float var1, float var2) {
      float var3 = var0.blockedGain * var1;
      float var4 = var0.blockedHighs * Math.max(0.01F, var2);
      if (!(Math.abs(var3 - var0.filterGain) < 0.005F) || !(Math.abs(var4 - var0.filterHighs) < 0.005F)) {
         var0.filterGain = var3;
         var0.filterHighs = var4;
         boolean var5 = var3 < 0.999F || var4 < 0.999F;
         if (var5) {
            EXTEfx.alFilterf(filter, 1, var3);
            EXTEfx.alFilterf(filter, 2, var4);
         }

         int var6 = var5 ? filter : 0;
         AL10.alSourcei(var0.source, 131077, var6);
         if (slot > 0) {
            AL11.alSource3i(var0.source, 131078, slot, 0, var6);
         }
      }
   }

   private static void anchors(Minecraft var0, float var1) {
      if (!ANCHORS.isEmpty()) {
         long var2 = System.nanoTime();

         for (OwnSources.Anchor var5 : ANCHORS) {
            double var6 = var5.clock.ticks(var1);
            long var8 = var5.started;
            if (var8 != 0L) {
               var5.zero = Math.max(var5.tick, var6 - (var2 - var8) * 2.0E-8);
               var5.heard = true;
            } else if (var6 > var5.tick + 40.0 || var5.sound != null && !var0.getSoundManager().isActive(var5.sound)) {
               var5.zero = var5.tick;
            }

            if (!Double.isNaN(var5.zero)) {
               ANCHORS.remove(var5);
            }
         }
      }
   }

   private static void settle() {
      for (OwnSources.Anchor var1 : ANCHORS) {
         if (Double.isNaN(var1.zero)) {
            var1.zero = var1.tick;
         }
      }

      ANCHORS.clear();
   }

   public static void stop(Object var0) {
      ANCHORS.removeIf(var1x -> var1x.owner == var0);
      Iterator var1 = VOICES.iterator();

      while (var1.hasNext()) {
         OwnSources.Voice var2 = (OwnSources.Voice)var1.next();
         if (var2.owner == var0) {
            if (ready()) {
               free(var2);
            }

            var1.remove();
         }
      }
   }

   public static void reset() {
      if (ready()) {
         for (OwnSources.Voice var1 : VOICES) {
            free(var1);
         }
      }

      VOICES.clear();
      settle();
      paused = false;
   }

   static void engineLoaded() {
      VOICES.clear();
      settle();
      effect = 0;
      slot = 0;
      filter = 0;
      paused = false;
   }

   public static String describe() {
      int var0 = 0;
      float var1 = 1.0F;
      float var2 = 0.0F;

      for (OwnSources.Voice var4 : VOICES) {
         if (var4.started) {
            var0++;
         }

         var1 = Math.min(var1, var4.blockedGain);
         var2 += var4.blockedGain;
      }

      return String.format(
         Locale.ROOT,
         "own %d/%d started %d efx %s blocked %.2f/%.2f",
         var0,
         VOICES.size(),
         started,
         filter > 0 ? "yes" : (filter < 0 ? "no" : "-"),
         var1,
         VOICES.isEmpty() ? 1.0F : var2 / VOICES.size()
      );
   }

   @Nullable
   static int[] deviceSources() {
      try {
         long var0 = ALC10.alcGetCurrentContext();
         long var2 = var0 == 0L ? 0L : ALC10.alcGetContextsDevice(var0);
         if (var2 == 0L) {
            return null;
         } else {
            int var4 = ALC10.alcGetInteger(var2, 4098);
            if (var4 > 0) {
               int[] var5 = new int[var4];
               ALC10.alcGetIntegerv(var2, 4099, var5);
               int var6 = -1;
               int var7 = 0;

               for (byte var8 = 0; var8 + 1 < var4 && var5[var8] != 0; var8 += 2) {
                  if (var5[var8] == 4112) {
                     var6 = var5[var8 + 1];
                  } else if (var5[var8] == 4113) {
                     var7 = var5[var8 + 1];
                  }
               }

               if (var6 > 0) {
                  return new int[]{var6, var7};
               }
            }

            return new int[]{30, 0};
         }
      } catch (RuntimeException | LinkageError var9) {
         Inbound.LOG.warn("OpenAL device sources unreadable: {}", var9.toString());
         return null;
      }
   }

   private static boolean ready() {
      try {
         return ALC10.alcGetCurrentContext() != 0L;
      } catch (RuntimeException | LinkageError var1) {
         return false;
      }
   }

   private static void free(OwnSources.Voice var0) {
      try {
         if (var0.source != 0) {
            AL10.alSourceStop(var0.source);
            AL10.alSourcei(var0.source, 4105, 0);
            AL10.alDeleteSources(var0.source);
         }

         if (var0.buffer != 0) {
            AL10.alDeleteBuffers(var0.buffer);
         }
      } catch (RuntimeException | LinkageError var2) {
      }

      var0.source = var0.buffer = 0;
      var0.done = true;
   }

   private static boolean effects() {
      if (filter == 0) {
         create();
      }

      return filter > 0;
   }

   private static void create() {
      try {
         long var0 = ALC10.alcGetContextsDevice(ALC10.alcGetCurrentContext());
         if (var0 == 0L || !ALC10.alcIsExtensionPresent(var0, "ALC_EXT_EFX")) {
            filter = -1;
            return;
         }

         int var2 = EXTEfx.alGenFilters();
         if (var2 == 0 || !EXTEfx.alIsFilter(var2)) {
            filter = -1;
            return;
         }

         EXTEfx.alFilteri(var2, 32769, 1);
         if (EXTEfx.alGetFilteri(var2, 32769) != 1) {
            EXTEfx.alDeleteFilters(var2);
            filter = -1;
            return;
         }

         filter = var2;
         slot = -1;
         int var3 = EXTEfx.alGenEffects();
         if (var3 == 0 || !EXTEfx.alIsEffect(var3)) {
            return;
         }

         EXTEfx.alEffecti(var3, 32769, 1);
         int var4 = EXTEfx.alGetEffecti(var3, 32769) == 1 ? EXTEfx.alGenAuxiliaryEffectSlots() : 0;
         if (var4 == 0 || !EXTEfx.alIsAuxiliaryEffectSlot(var4)) {
            EXTEfx.alDeleteEffects(var3);
            return;
         }

         effect = var3;
         slot = var4;
         EXTEfx.alEffectf(effect, 1, 0.6F);
         EXTEfx.alEffectf(effect, 2, 0.8F);
         EXTEfx.alEffectf(effect, 5, 4.0F);
         EXTEfx.alEffectf(effect, 6, 0.5F);
         EXTEfx.alEffectf(effect, 7, 0.05F);
         EXTEfx.alEffectf(effect, 9, 1.2F);
         EXTEfx.alEffectf(effect, 10, 0.08F);
         EXTEfx.alEffectf(effect, 11, 0.95F);
         EXTEfx.alAuxiliaryEffectSloti(slot, 1, effect);
         EXTEfx.alAuxiliaryEffectSlotf(slot, 2, 0.25F);
      } catch (RuntimeException | LinkageError var5) {
         Inbound.LOG.warn("OpenAL EFX unavailable for terrain echo: {}", var5.toString());
         filter = -1;
      }
   }

   public static final class Anchor {
      final Object owner;
      @Nullable
      final SoundInstance sound;
      final OwnSources.Clock clock;
      final double tick;
      volatile long started;
      double zero = Double.NaN;
      boolean heard;

      Anchor(Object var1, @Nullable SoundInstance var2, OwnSources.Clock var3, double var4) {
         this.owner = var1;
         this.sound = var2;
         this.clock = var3;
         this.tick = var4;
      }

      public double zero() {
         return this.zero;
      }

      public double lateSeconds() {
         return (this.zero - this.tick) / 20.0;
      }

      public boolean heard() {
         return this.heard;
      }
   }

   @FunctionalInterface
   public interface Clock {
      double ticks(float var1);
   }

   public static final class Voice {
      final Object owner;
      final OwnSources.Anchor anchor;
      final double after;
      final double azimuth;
      final float gain;
      final short[] pcm;
      final int rate;
      final boolean whole;
      float blockedGain;
      float blockedHighs;
      int source;
      int buffer;
      boolean started;
      boolean done;
      boolean held;
      float filterGain = Float.NaN;
      float filterHighs = Float.NaN;
      @Nullable
      float[] heard;
      @Nullable
      DoubleSupplier mix;
      float applied;

      Voice(Object var1, OwnSources.Anchor var2, double var3, double var5, float var7, short[] var8, int var9, boolean var10, float var11) {
         this.owner = var1;
         this.whole = var10;
         this.anchor = var2;
         this.after = var3;
         this.azimuth = var5;
         this.gain = var7;
         this.pcm = var8;
         this.rate = var9;
         this.obstruct(var11);
      }

      void obstruct(float var1) {
         this.blockedGain = SoundFilters.blockedGain(var1);
         this.blockedHighs = SoundFilters.blockedHighs(var1);
      }
   }
}
