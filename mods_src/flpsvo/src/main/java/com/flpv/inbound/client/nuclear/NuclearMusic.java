package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.model.CloudModel;
import com.flpv.inbound.registry.ModSounds;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.StreamSupport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public final class NuclearMusic {
   private static final int FADE_IN = 30;
   private static final int IMPACT_FADE_IN = 4;
   private static final int CROSSFADE = 35;
   private static final int FADE_OUT = 30;
   private static final float COUNTDOWN_VOLUME = 0.42F;
   private static final float DETONATION_VOLUME = 0.38F;
   private static NuclearMusic.Music countdown;
   private static NuclearMusic.Music detonation;
   private static final Set<Integer> WARNINGS = new HashSet<>();
   private static final Set<Integer> DETONATIONS = new HashSet<>();
   private static int warningId;

   private NuclearMusic() {
   }

   public static void warning(S2C.NukeWarning var0) {
      if (WARNINGS.add(var0.strikeId()) && countdown == null && detonation == null) {
         warningId = var0.strikeId();
         Minecraft.getInstance().getMusicManager().stopPlaying();
         countdown = new NuclearMusic.Music((SoundEvent)ModSounds.NUKE_COUNTDOWN_MUSIC.get(), 0.42F, Integer.MAX_VALUE, 30);
         Minecraft.getInstance().getSoundManager().play(countdown);
      }
   }

   public static void detonation(ClientNuclear.Active var0) {
      if (DETONATIONS.add(var0.d.id())) {
         if (countdown != null) {
            countdown.fade(35);
         }

         double var1 = 20.0F * var0.d.scale() * CloudModel.stabilizationSeconds(var0.d.yieldKt()) - var0.ticks(0.0F);
         if (detonation != null) {
            Minecraft.getInstance().getSoundManager().stop(detonation);
         }

         Minecraft.getInstance().getMusicManager().stopPlaying();
         int var3 = SoundtrackTiming.duration(var1, 30);
         detonation = new NuclearMusic.Music((SoundEvent)ModSounds.NUKE_DETONATION_MUSIC.get(), 0.38F, var3, 4);
         Minecraft.getInstance().getSoundManager().play(detonation);
      }
   }

   public static void reset() {
      if (countdown != null) {
         countdown.stopNow();
      }

      if (detonation != null) {
         detonation.stopNow();
      }

      countdown = null;
      detonation = null;
      WARNINGS.clear();
      DETONATIONS.clear();
   }

   public static void tick() {
      if (countdown != null && countdown.finished()) {
         countdown = null;
      }

      if (detonation != null && detonation.finished()) {
         detonation = null;
      }

      if (countdown != null
         && !countdown.ending
         && StreamSupport.stream(ClientNuclear.warnings().spliterator(), false).noneMatch(var0 -> var0.strikeId() == warningId)
         && ClientNuclear.detonations().stream().noneMatch(var0 -> var0.live && var0.seconds(0.0F) < CloudModel.stabilizationSeconds(var0.d.yieldKt()))) {
         countdown.fade(30);
      }
   }

   private static final class Music extends AbstractTickableSoundInstance {
      private final float full;
      private final int activeTicks;
      private final int fadeIn;
      private int age;
      private int fade = -1;
      private boolean ending;

      Music(SoundEvent var1, float var2, int var3, int var4) {
         super(var1, SoundSource.RECORDS, RandomSource.create());
         this.full = var2;
         this.activeTicks = var3;
         this.fadeIn = var4;
         this.volume = var2 / var4;
         this.pitch = 1.0F;
         this.looping = false;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
      }

      void fade(int var1) {
         this.fade = Math.max(1, var1);
         this.ending = true;
      }

      void stopNow() {
         Minecraft.getInstance().getSoundManager().stop(this);
         this.stop();
      }

      boolean finished() {
         return this.isStopped() || this.age > 40 && !Minecraft.getInstance().getSoundManager().isActive(this);
      }

      public void tick() {
         this.age++;
         float var1 = Mth.clamp((float)(this.age + 1) / this.fadeIn, 0.0F, 1.0F);
         int var2 = this.activeTicks - this.age;
         float var3 = this.activeTicks == Integer.MAX_VALUE ? 1.0F : Mth.clamp(var2 / 30.0F, 0.0F, 1.0F);
         if (this.ending) {
            var3 = Math.min(var3, Mth.clamp(this.fade-- / 35.0F, 0.0F, 1.0F));
         }

         this.volume = this.full * var1 * var3;
         if (var2 <= 0 || this.ending && this.fade < 0) {
            this.stop();
         }
      }

      public boolean canStartSilent() {
         return true;
      }
   }
}
