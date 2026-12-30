package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.sound.SoundFilters;
import com.flpv.inbound.nuclear.model.HearingModel;
import com.flpv.inbound.registry.ModSounds;
import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

public final class Deafness {
   private static final double HOUR_TICKS = 1000.0;
   private static final long DAY_JUMP = 20L;
   private static final float RINGING = 0.75F;
   private static final double RINGING_SHIFT = 50.0;
   private static final float RINGING_QUIET = 0.01F;
   private static final HearingModel.Ear EAR = new HearingModel.Ear();
   private static long rupturedAt = -1L;
   private static long clock;
   private static long lastDay;
   private static long lastGame;
   private static WeakReference<ClientLevel> lastLevel = new WeakReference<>(null);
   private static volatile float gain = 1.0F;
   private static volatile float highs = 1.0F;
   private static double shiftNow;
   @Nullable
   private static Deafness.Ringing ringing;
   private static final Map<SoundInstance, float[]> BEFORE = Collections.synchronizedMap(new WeakHashMap<>());

   private Deafness() {
   }

   public static void blast(double var0, double var2, long var4) {
      EAR.blast(var0, clock / 1000.0);
      Minecraft var6 = Minecraft.getInstance();
      long var7 = var6.player == null ? 0L : var6.player.getUUID().getLeastSignificantBits();
      if (RandomSource.create(var4 ^ var7 ^ 2117959229L).nextDouble() < HearingModel.ruptureProbability(var2)) {
         rupturedAt = clock;
      }

      update();
   }

   public static void before(SoundInstance var0) {
      BEFORE.put(var0, new float[]{gain, highs});
   }

   static void tick(ClientLevel var0) {
      Minecraft var1 = Minecraft.getInstance();
      long var2 = var0.getDayTime();
      long var4 = var0.getGameTime();
      long var6 = 0L;
      if (lastLevel.get() == var0 && Math.abs(var4 - lastGame - 1L) <= 20L) {
         var6 = var2 - lastDay - (var4 - lastGame);
      }

      if (lastLevel.get() != var0) {
         lastLevel = new WeakReference<>(var0);
      }

      lastDay = var2;
      lastGame = var4;
      if (!var1.isPaused()) {
         clock += 1L + (var6 > 20L ? var6 : 0L);
      }

      if (EAR.any() || rupturedAt >= 0L) {
         if (!(Boolean)InboundConfig.CLIENT.nukeTinnitus.get()) {
            reset();
         } else {
            update();
            ring(var1);
         }
      }
   }

   private static void update() {
      double var0 = EAR.shift(clock / 1000.0);
      shiftNow = var0;
      double var2 = rupturedAt < 0L ? 0.0 : (clock - rupturedAt) / 24000.0;
      double var4 = rupturedAt < 0L ? 0.0 : 1.0;
      double var6 = HearingModel.loudnessLoss(var0) + var4 * HearingModel.rupturedLoss(true, var2);
      double var8 = HearingModel.loudnessLoss(HearingModel.low(var0)) + var4 * HearingModel.rupturedLoss(false, var2);
      if (rupturedAt >= 0L && HearingModel.rupturedLoss(false, var2) <= 0.0) {
         rupturedAt = -1L;
      }

      gain = (float)Math.pow(10.0, -var8 / 20.0);
      highs = (float)Math.pow(10.0, -Math.max(0.0, var6 - var8) / 20.0);
   }

   private static void ring(Minecraft var0) {
      float var1 = (float)Math.min(0.75, 0.75 * shiftNow / 50.0);
      if (ringing != null && !ringing.playing()) {
         ringing = null;
      }

      if (var1 < 0.01F) {
         if (ringing != null) {
            ringing.end();
         }

         ringing = null;
      } else if (ringing == null) {
         if (!(var0.options.getSoundSourceVolume(SoundSource.MASTER) <= 0.0F)) {
            ringing = new Deafness.Ringing();
            ringing.level(var1);
            var0.getSoundManager().play(ringing);
         }
      } else {
         ringing.level(var1);
      }
   }

   static void reset() {
      if (gain < 1.0F || highs < 1.0F) {
         SoundFilters.restoreLoops();
      }

      EAR.clear();
      shiftNow = 0.0;
      rupturedAt = -1L;
      highs = 1.0F;
      gain = 1.0F;
      if (ringing != null) {
         ringing.end();
      }

      ringing = null;
   }

   private static boolean deaf(SoundInstance var0) {
      return var0.getSource() != SoundSource.MUSIC && var0.getSource() != SoundSource.RECORDS && !(var0 instanceof Deafness.Ringing);
   }

   public static float gain(SoundInstance var0) {
      if (!deaf(var0)) {
         return 1.0F;
      } else {
         float[] var1 = BEFORE.get(var0);
         return var1 == null ? gain : var1[0];
      }
   }

   public static float highs(SoundInstance var0) {
      if (!deaf(var0)) {
         return 1.0F;
      } else {
         float[] var1 = BEFORE.get(var0);
         return var1 == null ? highs : var1[1];
      }
   }

   public static float gain() {
      return gain;
   }

   public static float highs() {
      return highs;
   }

   static String describe() {
      return String.format(
         Locale.ROOT, "hearing shift %.1fdB torn %s gain %.2f highs %.2f ringing %s", shiftNow, rupturedAt >= 0L, gain, highs, ringing != null
      );
   }

   private static final class Ringing extends AbstractTickableSoundInstance {
      private static final float SLEW = 0.05F;
      private static final int ORPHAN = 10;
      private float target;
      private int quiet;
      private boolean ending;

      Ringing() {
         super((SoundEvent)ModSounds.NUKE_TINNITUS.get(), SoundSource.MASTER, SoundInstance.createUnseededRandom());
         this.looping = true;
         this.delay = 0;
         this.volume = 0.001F;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.x = this.y = this.z = 0.0;
      }

      void level(float var1) {
         this.target = var1;
         this.quiet = 0;
      }

      void end() {
         this.ending = true;
         this.target = 0.0F;
      }

      boolean playing() {
         return !this.isStopped() && Minecraft.getInstance().getSoundManager().soundEngine.instanceToChannel.containsKey(this);
      }

      public void tick() {
         if (++this.quiet > 10) {
            this.end();
         }

         this.volume = this.volume + Math.max(-0.05F, Math.min(0.05F, this.target - this.volume));
         if (this.ending && this.volume <= 0.002F) {
            this.stop();
         }
      }

      public boolean canStartSilent() {
         return true;
      }
   }
}
