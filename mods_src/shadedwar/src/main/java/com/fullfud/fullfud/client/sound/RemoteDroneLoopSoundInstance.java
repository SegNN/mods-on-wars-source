package com.fullfud.fullfud.client.sound;

import com.fullfud.fullfud.core.config.FullfudClientConfig;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class RemoteDroneLoopSoundInstance extends AbstractTickableSoundInstance {
   private static final int HISTORY_TICKS = 120;
   private static final int MAX_EXTRAPOLATION_TICKS = 8;
   private static final int STOP_FADE_TICKS = 3;
   private static final int CH_VOLUME = 0;
   private static final int CH_PITCH = 1;
   private static final int CH_RUNNING = 2;
   private static final int CH_STRAIN = 3;
   private static final float OPEN_HZ = 18000.0F;
   private final RemoteDroneLoopSoundInstance.Profile profile;
   private final SoundPropagation.EmissionHistory history = new SoundPropagation.EmissionHistory(120, 4);
   private final double[] sample = new double[7];
   private volatile AirPathStream air;
   private double srcX;
   private double srcY;
   private double srcZ;
   private double velX;
   private double velY;
   private double velZ;
   private boolean hasSource;
   private long lastPacketTick = -1L;
   private float sourceVolume;
   private float sourcePitch = 1.0F;
   private float sourceStrain;
   private boolean running = true;
   private double previousDelay = Double.NaN;
   private float doppler = 1.0F;
   private int fade = 3;
   private boolean everHeard;

   public RemoteDroneLoopSoundInstance(SoundEvent event, RemoteDroneLoopSoundInstance.Profile profile) {
      super(event, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
      this.profile = profile;
      this.looping = true;
      this.delay = 0;
      this.attenuation = Attenuation.NONE;
      this.relative = false;
      this.volume = 0.0F;
      this.pitch = 1.0F;
   }

   public void update(double x, double y, double z, float volume, float pitch, float strain, long gameTick) {
      if (this.hasSource && this.lastPacketTick >= 0L && gameTick > this.lastPacketTick) {
         double ticks = gameTick - this.lastPacketTick;
         this.velX = (x - this.srcX) / ticks;
         this.velY = (y - this.srcY) / ticks;
         this.velZ = (z - this.srcZ) / ticks;
      }

      if (this.hasSource && Math.abs(x - this.srcX) + Math.abs(y - this.srcY) + Math.abs(z - this.srcZ) > 64.0) {
         this.velX = this.velY = this.velZ = 0.0;
      }

      this.srcX = x;
      this.srcY = y;
      this.srcZ = z;
      this.hasSource = true;
      this.lastPacketTick = gameTick;
      this.sourceVolume = Mth.clamp(volume, 0.0F, 4.0F);
      this.sourcePitch = Mth.clamp(pitch, 0.25F, 4.0F);
      this.sourceStrain = Mth.clamp(strain, 0.0F, 1.0F);
      this.running = true;
   }

   public void endEmission(double x, double y, double z) {
      this.srcX = x;
      this.srcY = y;
      this.srcZ = z;
      this.velX = this.velY = this.velZ = 0.0;
      this.hasSource = true;
      this.running = false;
   }

   public void endEmission() {
      this.velX = this.velY = this.velZ = 0.0;
      this.running = false;
   }

   public boolean isEnding() {
      return !this.running;
   }

   public void forceStop() {
      this.stop();
   }

   public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
      return buffers.getStream(sound.getPath(), looping).thenApply(stream -> {
         AirPathStream path = new AirPathStream(stream);
         this.air = path;
         return path;
      });
   }

   public boolean canStartSilent() {
      return true;
   }

   public void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.level != null) {
         long now = mc.level.getGameTime();
         int timeoutTicks = Math.max(1, (Integer)FullfudClientConfig.CLIENT.droneAudioLoopTimeoutTicks.get());
         if (this.running && this.lastPacketTick >= 0L && now - this.lastPacketTick > timeoutTicks) {
            this.endEmission();
         }

         this.emit(now);
         Vec3 listener = listenerPosition(mc);
         if (!this.arrived(listener)) {
            this.volume = 0.0F;
            this.previousDelay = Double.NaN;
            if (!this.running && now - this.lastPacketTick > 120L) {
               this.forceStop();
            }
         } else {
            double delay = SoundPropagation.travelDelayTicks(this.history, listener.x, listener.y, listener.z);
            this.history.sample(delay, this.sample);
            double dx = this.sample[0] - listener.x;
            double dy = this.sample[1] - listener.y;
            double dz = this.sample[2] - listener.z;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            boolean heardRunning = this.sample[5] > 0.5;
            float targetDoppler = Double.isNaN(this.previousDelay) ? 1.0F : SoundPropagation.dopplerFactor(this.previousDelay, delay);
            this.previousDelay = delay;
            this.doppler = Mth.lerp(0.35F, this.doppler, targetDoppler);
            if (heardRunning) {
               this.everHeard = true;
               this.fade = 3;
            } else if (this.everHeard || !this.running) {
               this.fade = Math.max(0, this.fade - 1);
            }

            float fadeGain = this.fade / 3.0F;
            float level = (float)this.sample[3];
            float spread = SoundPropagation.distanceGain(distance, this.profile.reference(), 1.0, this.profile.maxDistance());
            float target = Mth.clamp(level * spread * fadeGain, 0.0F, 1.0F);
            this.volume = this.fade < 3 ? target : Mth.lerp(0.5F, this.volume, target);
            float heardPitch = (float)this.sample[4];
            this.pitch = Mth.clamp((heardPitch > 0.0F ? heardPitch : this.sourcePitch) * this.doppler, 0.5F, 2.0F);
            this.x = this.sample[0];
            this.y = this.sample[1];
            this.z = this.sample[2];
            AirPathStream path = this.air;
            if (path != null) {
               path.setCutoff(this.profile.cutoffAt(distance) / Math.max(0.25F, this.pitch));
               path.setStrain((float)this.sample[6]);
            }

            if (this.fade <= 0 || !this.running && now - this.lastPacketTick > 120L) {
               this.forceStop();
            }
         }
      } else {
         this.forceStop();
      }
   }

   private void emit(long now) {
      if (this.hasSource) {
         double x = this.srcX;
         double y = this.srcY;
         double z = this.srcZ;
         if (this.running && this.lastPacketTick >= 0L) {
            double ahead = Math.min(8L, Math.max(0L, now - this.lastPacketTick));
            x += this.velX * ahead;
            y += this.velY * ahead;
            z += this.velZ * ahead;
         }

         this.history.push(x, y, z, this.running ? this.sourceVolume : 0.0F, this.sourcePitch, this.running ? 1.0F : 0.0F, this.sourceStrain);
      }
   }

   private boolean arrived(Vec3 listener) {
      if (this.history.size() == 0) {
         return false;
      } else {
         this.history.sample(this.history.maxDelay(), this.sample);
         double dx = this.sample[0] - listener.x;
         double dy = this.sample[1] - listener.y;
         double dz = this.sample[2] - listener.z;
         return Math.sqrt(dx * dx + dy * dy + dz * dz) / 17.15 <= this.history.maxDelay() + 1.0 || this.history.size() >= 120;
      }
   }

   private static Vec3 listenerPosition(Minecraft mc) {
      if (mc.gameRenderer != null && mc.gameRenderer.getMainCamera() != null && mc.gameRenderer.getMainCamera().isInitialized()) {
         return mc.gameRenderer.getMainCamera().getPosition();
      } else {
         return mc.getCameraEntity() != null ? mc.getCameraEntity().getEyePosition() : Vec3.ZERO;
      }
   }

   public record Profile(double reference, double maxDistance, double openDistance, double exponent, float floorHz) {
      public static final RemoteDroneLoopSoundInstance.Profile SHAHED = new RemoteDroneLoopSoundInstance.Profile(24.0, 1500.0, 30.0, 0.95, 300.0F);
      public static final RemoteDroneLoopSoundInstance.Profile SHAHED_JET = new RemoteDroneLoopSoundInstance.Profile(30.0, 1500.0, 40.0, 0.9, 400.0F);
      public static final RemoteDroneLoopSoundInstance.Profile FPV = new RemoteDroneLoopSoundInstance.Profile(3.0, 96.0, 6.0, 0.9, 900.0F);

      public float cutoffAt(double distance) {
         return distance <= this.openDistance
            ? 18000.0F
            : (float)Math.max((double)this.floorHz, 18000.0 * Math.pow(this.openDistance / distance, this.exponent));
      }
   }
}
