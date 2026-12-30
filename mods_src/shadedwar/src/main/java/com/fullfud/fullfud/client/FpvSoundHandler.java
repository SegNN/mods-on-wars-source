package com.fullfud.fullfud.client;

import com.fullfud.fullfud.client.sound.FpvRotorAcoustics;
import com.fullfud.fullfud.client.sound.FpvRotorSoundInstance;
import com.fullfud.fullfud.client.sound.SoundListener;
import com.fullfud.fullfud.client.sound.SoundPropagation;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.core.DroneEntityIndex;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;

@OnlyIn(Dist.CLIENT)
public final class FpvSoundHandler {
   private static final Map<UUID, FpvSoundHandler.Controller> CONTROLLERS = new HashMap<>();
   private static final int HISTORY_TICKS = 64;
   private static final float PILOT_LEVEL = 0.6F;
   private static final float PILOT_GAIN_HF = 0.8F;
   private static final float PILOT_AIRFLOW_LEVEL = 0.55F;
   private static final long FORGET_AFTER_TICKS = 40L;

   private FpvSoundHandler() {
   }

   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.level != null && !minecraft.isPaused() && (Boolean)FullfudClientConfig.CLIENT.fpvUseLocalEntityAudio.get()) {
            FpvDroneEntity controlledDrone = FpvClientHandler.resolveActiveControlledDrone(minecraft);
            UUID controlledDroneId = controlledDrone != null ? controlledDrone.getUUID() : null;
            long now = minecraft.level.getGameTime();
            Vec3 listener = SoundListener.position(minecraft);
            boolean pilotInDrone = !SoundListener.atPlayerBody(minecraft);

            for (Entity entity : DroneEntityIndex.fpvs(minecraft.level)) {
               if (entity instanceof FpvDroneEntity drone && (drone.getRotorSpool().rpm() > 0.0F || CONTROLLERS.containsKey(drone.getUUID()))) {
                  CONTROLLERS.computeIfAbsent(drone.getUUID(), id -> new FpvSoundHandler.Controller())
                     .update(minecraft, drone, pilotInDrone && drone.getUUID().equals(controlledDroneId), listener, now);
               }
            }

            CONTROLLERS.entrySet().removeIf(entry -> entry.getValue().expire(now));
         } else {
            clear();
         }
      }
   }

   public static void stopForDrone(UUID droneId) {
      if (droneId != null) {
         FpvSoundHandler.Controller controller = CONTROLLERS.remove(droneId);
         if (controller != null) {
            controller.stopAll();
         }
      }
   }

   public static void clear() {
      CONTROLLERS.values().forEach(FpvSoundHandler.Controller::stopAll);
      CONTROLLERS.clear();
   }

   private static final class Controller {
      private final SoundPropagation.EmissionHistory history = new SoundPropagation.EmissionHistory(64, 2);
      private final FpvRotorSoundInstance[] loops = new FpvRotorSoundInstance[FpvRotorAcoustics.BAND_RPM.length];
      private final float[] gains = new float[this.loops.length];
      private final float[] pitches = new float[this.loops.length];
      private final double[] emitted = new double[5];
      private final RandomSource random = RandomSource.create();
      private boolean p1Sun;
      private FpvRotorSoundInstance airflow;
      private boolean pilot;
      private double previousDelay = Double.NaN;
      private float doppler = 1.0F;
      private float wash;
      private float flutter;
      private long lastSeenTick;
      private float lastRpm;

      private void update(Minecraft minecraft, FpvDroneEntity drone, boolean controlled, Vec3 listener, long now) {
         this.lastSeenTick = now;
         float rpm = drone.getRotorSpool().rpm();
         float maxRpm = drone.getRotorSpool().maxRpm();
         float airspeed = (float)drone.position().distanceTo(new Vec3(drone.xo, drone.yo, drone.zo)) * 20.0F;
         this.lastRpm = rpm;
         this.history.push(drone.getX(), drone.getY() + 0.1, drone.getZ(), rpm, airspeed);
         if (controlled != this.pilot || drone.isP1Sun() != this.p1Sun) {
            this.stopAll();
            this.pilot = controlled;
            this.p1Sun = drone.isP1Sun();
            this.previousDelay = Double.NaN;
         }

         double x;
         double y;
         double z;
         float heardRpm;
         float level;
         float gainHF;
         float heardAirspeed;
         float airflowDistanceGain;
         if (this.pilot) {
            z = 0.0;
            y = 0.0;
            x = 0.0;
            heardRpm = rpm;
            level = FpvRotorAcoustics.sourceLevel(rpm, maxRpm) * 0.6F;
            gainHF = 0.8F;
            heardAirspeed = airspeed;
            airflowDistanceGain = 0.55F;
         } else {
            double delay = SoundPropagation.travelDelayTicks(this.history, listener.x, listener.y, listener.z);
            this.history.sample(delay, this.emitted);
            float target = Double.isNaN(this.previousDelay) ? 1.0F : FpvRotorAcoustics.dopplerFactor(this.previousDelay, delay);
            this.doppler = Mth.lerp(0.5F, this.doppler, target);
            this.previousDelay = delay;
            x = this.emitted[0];
            y = this.emitted[1];
            z = this.emitted[2];
            double distance = Math.sqrt(listener.distanceToSqr(x, y, z));
            float distanceGain = FpvRotorAcoustics.distanceGain(distance, (Double)FullfudClientConfig.CLIENT.fpvSoundMaxDistance.get());
            heardRpm = (float)this.emitted[3] * this.doppler;
            level = FpvRotorAcoustics.sourceLevel((float)this.emitted[3], maxRpm) * distanceGain;
            gainHF = FpvRotorAcoustics.airAbsorptionGainHF(distance);
            heardAirspeed = (float)this.emitted[4];
            airflowDistanceGain = distanceGain;
         }

         float sink = (float)(-drone.getDeltaMovement().y);
         this.wash = Mth.lerp(0.2F, this.wash, Mth.clamp((sink - 0.1F) / 0.4F, 0.0F, 1.0F) * Mth.clamp(rpm / 9000.0F, 0.0F, 1.0F));
         this.flutter = Mth.lerp(0.45F, this.flutter, this.random.nextFloat() * 2.0F - 1.0F);
         float washVolume = 1.0F + this.wash * (0.25F + 0.35F * this.flutter);
         float washPitch = 1.0F + this.wash * 0.025F * this.flutter;
         FpvRotorAcoustics.bandMix(this.p1Sun ? FpvRotorAcoustics.P1_SUN_BAND_RPM : FpvRotorAcoustics.BAND_RPM, heardRpm * washPitch, this.gains, this.pitches);

         for (int band = 0; band < this.loops.length; band++) {
            float volume = level * washVolume * this.gains[band];
            FpvRotorSoundInstance loop = this.loops[band];
            if (volume > 1.0E-4F && (loop == null || loop.isStopped())) {
               loop = new FpvRotorSoundInstance(
                  (SoundEvent)(this.p1Sun ? FullfudRegistries.P1_SUN_ROTOR_BANDS : FullfudRegistries.FPV_ROTOR_BANDS)[band].get(), this.pilot
               );
               this.loops[band] = loop;
               minecraft.getSoundManager().play(loop);
            }

            if (loop != null) {
               loop.update(x, y, z, volume, this.pitches[band], gainHF);
            }
         }

         if (this.p1Sun) {
            float volumex = FpvRotorAcoustics.airflowLevel(heardAirspeed) * airflowDistanceGain;
            if (volumex > 1.0E-4F && (this.airflow == null || this.airflow.isStopped())) {
               this.airflow = new FpvRotorSoundInstance((SoundEvent)FullfudRegistries.P1_SUN_AIRFLOW.get(), this.pilot);
               minecraft.getSoundManager().play(this.airflow);
            }

            if (this.airflow != null) {
               this.airflow.update(x, y, z, volumex, FpvRotorAcoustics.airflowPitch(heardAirspeed) * (this.pilot ? 1.0F : this.doppler), gainHF);
            }
         }
      }

      private boolean expire(long now) {
         boolean unseen = now - this.lastSeenTick > 1L;
         if (unseen) {
            for (FpvRotorSoundInstance loop : this.loops) {
               if (loop != null) {
                  loop.update(loop.getX(), loop.getY(), loop.getZ(), 0.0F, 1.0F, 1.0F);
               }
            }

            if (this.airflow != null) {
               this.airflow.update(this.airflow.getX(), this.airflow.getY(), this.airflow.getZ(), 0.0F, 1.0F, 1.0F);
            }
         }

         boolean silent = this.airflow == null || this.airflow.isStopped();

         for (FpvRotorSoundInstance loopx : this.loops) {
            silent &= loopx == null || loopx.isStopped();
         }

         if (unseen && now - this.lastSeenTick > 40L) {
            this.stopAll();
            return true;
         } else {
            return silent && (unseen || this.lastRpm <= 0.0F);
         }
      }

      private void stopAll() {
         for (int band = 0; band < this.loops.length; band++) {
            if (this.loops[band] != null) {
               this.loops[band].forceStop();
               this.loops[band] = null;
            }
         }

         if (this.airflow != null) {
            this.airflow.forceStop();
            this.airflow = null;
         }
      }
   }
}
