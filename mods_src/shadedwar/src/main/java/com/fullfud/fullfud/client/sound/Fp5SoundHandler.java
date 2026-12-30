package com.fullfud.fullfud.client.sound;

import com.fullfud.fullfud.client.Fp5GhostClientHandler;
import com.fullfud.fullfud.client.particle.Fp5ClientVfx;
import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.core.DroneEntityIndex;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@OnlyIn(Dist.CLIENT)
public final class Fp5SoundHandler {
   private static final Map<UUID, Fp5SoundHandler.FlamingoAudioController> CONTROLLERS = new HashMap<>();
   private static final int HISTORY_TICKS = 64;
   private static final int BOOST = 0;
   private static final int SPOOL = 1;
   private static final int SPEED = 2;
   private static final int DIR_X = 3;
   private static final int DIR_Y = 4;
   private static final int DIR_Z = 5;
   private static final int CHANNELS = 6;
   private static final MissileAcoustics.Layer[] LAYERS = MissileAcoustics.Layer.values();
   private static final float[] LAYER_GAIN = new float[]{1.0F, 0.8F, 0.9F, 0.7F};
   private static final double BOOSTER_RANGE = 600.0;
   private static final double ENGINE_RANGE = 480.0;
   private static final double AIRFRAME_RANGE = 96.0;
   private static final float BOOSTER_TAIL = 0.45F;

   private Fp5SoundHandler() {
   }

   public static void init(FMLClientSetupEvent event) {
      MinecraftForge.EVENT_BUS.<ClientTickEvent>addListener(Fp5SoundHandler::onClientTick);
      MinecraftForge.EVENT_BUS.addListener(Fp5SoundHandler::onLevelUnload);
      MinecraftForge.EVENT_BUS.addListener(Fp5SoundHandler::onLoggingOut);
   }

   public static void onLevelUnload(Unload event) {
      if (event.getLevel() != null && event.getLevel().isClientSide()) {
         clear();
      }
   }

   public static void onLoggingOut(LoggingOut event) {
      clear();
   }

   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.level != null && !minecraft.isPaused()) {
            CONTROLLERS.values().forEach(controller -> controller.seen = false);
            Set<UUID> loadedIds = new HashSet<>();

            for (Entity entity : DroneEntityIndex.flamingos(minecraft.level)) {
               if (entity instanceof Fp5FlamingoEntity flamingo) {
                  loadedIds.add(flamingo.getUUID());
                  onClientTick(flamingo);
               }
            }

            for (Fp5FlamingoEntity ghost : Fp5GhostClientHandler.audibleGhosts(loadedIds)) {
               onClientTick(ghost);
            }

            CONTROLLERS.entrySet().removeIf(entry -> {
               Fp5SoundHandler.FlamingoAudioController controller = entry.getValue();
               if (!controller.seen) {
                  controller.fallSilent(minecraft);
               }

               if (controller.isFinished()) {
                  controller.stop();
                  return true;
               } else {
                  return false;
               }
            });
         } else {
            clear();
         }
      }
   }

   public static void onClientTick(Fp5FlamingoEntity flamingo) {
      if (flamingo != null) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.level != null) {
            if (!flamingo.isRemoved() && flamingo.isAlive() && flamingo.isLaunched()) {
               Fp5SoundHandler.FlamingoAudioController controller = CONTROLLERS.get(flamingo.getUUID());
               if (controller == null) {
                  controller = new Fp5SoundHandler.FlamingoAudioController(flamingo);
                  CONTROLLERS.put(flamingo.getUUID(), controller);
               } else if (controller.destroyed) {
                  return;
               }

               controller.flamingo = flamingo;
               controller.seen = true;
               controller.track();
               controller.listen(minecraft);
            }
         }
      }
   }

   public static void stopForFlamingo(UUID flamingoId) {
      if (flamingoId != null) {
         Fp5SoundHandler.FlamingoAudioController controller = CONTROLLERS.get(flamingoId);
         if (controller != null) {
            controller.destroyed = true;
         }
      }
   }

   public static void clear() {
      CONTROLLERS.values().forEach(Fp5SoundHandler.FlamingoAudioController::stop);
      CONTROLLERS.clear();
      Fp5ClientVfx.clear();
      OpenALFilters.cleanup();
   }

   public static String debugString() {
      StringBuilder out = new StringBuilder("missiles ").append(CONTROLLERS.size());

      for (Fp5SoundHandler.FlamingoAudioController controller : CONTROLLERS.values()) {
         out.append(
            String.format(
               " [#%d%s delay %.1f doppler %.2f",
               controller.flamingo.getId(),
               controller.silentTicks > 0 ? " ending" : "",
               controller.previousDelay,
               controller.doppler
            )
         );

         for (int i = 0; i < LAYERS.length; i++) {
            MissileLayerSoundInstance sound = controller.sounds[i];
            out.append(' ')
               .append(LAYERS[i].name().charAt(0))
               .append('=')
               .append(sound != null && !sound.isStopped() ? String.format("%.2f", sound.getVolume()) : "-");
         }

         out.append(']');
      }

      return out.toString();
   }

   private static final class FlamingoAudioController {
      private Fp5FlamingoEntity flamingo;
      private final SoundPropagation.EmissionHistory history = new SoundPropagation.EmissionHistory(64, 6);
      private final MissileLayerSoundInstance[] sounds = new MissileLayerSoundInstance[Fp5SoundHandler.LAYERS.length];
      private final double[] emitted = new double[9];
      private Vec3 previousPosition;
      private Vec3 heading = new Vec3(0.0, 0.0, 1.0);
      private float booster;
      private float spool;
      private double previousDelay = Double.NaN;
      private float doppler = 1.0F;
      private boolean seen;
      private boolean destroyed;
      private int silentTicks;

      private FlamingoAudioController(Fp5FlamingoEntity flamingo) {
         this.flamingo = flamingo;
      }

      private void track() {
         this.silentTicks = 0;
         Vec3 position = this.flamingo.position();
         Vec3 velocity = this.previousPosition != null ? position.subtract(this.previousPosition) : this.flamingo.getDeltaMovement();
         this.previousPosition = position;
         double speed = velocity.length();
         this.heading = speed > 0.05 ? velocity.scale(1.0 / speed) : this.flamingo.getCourseDirection().normalize();
         if (this.history.size() == 0) {
            boolean justLaunched = this.flamingo.isBoosterActive();
            this.booster = 0.0F;
            this.spool = justLaunched ? 0.35F : (this.flamingo.isDamaged() ? 0.0F : 1.0F);

            for (int ago = 63; ago >= 1; ago--) {
               Vec3 back = justLaunched ? position : position.subtract(velocity.scale(ago));
               this.push(back, this.booster, this.spool, justLaunched ? 0.0 : speed);
            }
         }

         this.booster = this.flamingo.isBoosterActive() ? 1.0F : (this.booster * 0.45F < 0.01F ? 0.0F : this.booster * 0.45F);
         this.spool = MissileAcoustics.stepSpool(this.spool, !this.flamingo.isDamaged());
         this.push(position, this.booster, this.spool, speed);
      }

      private void fallSilent(Minecraft minecraft) {
         this.silentTicks++;
         if (this.previousPosition != null) {
            this.push(this.previousPosition, 0.0F, 0.0F, 0.0);
            this.listen(minecraft);
         }
      }

      private boolean isFinished() {
         return this.previousPosition == null || this.silentTicks > 0 && (this.silentTicks > this.previousDelay + 2.0 || this.silentTicks >= 64);
      }

      private void listen(Minecraft minecraft) {
         Vec3 listener = SoundListener.position(minecraft);
         double delay = SoundPropagation.travelDelayTicks(this.history, listener.x, listener.y, listener.z);
         if (Double.isFinite(this.previousDelay)) {
            float target = Math.max(0.65F, Math.min(1.5F, SoundPropagation.dopplerFactor(this.previousDelay, delay)));
            this.doppler = this.doppler + 0.5F * (target - this.doppler);
         }

         this.previousDelay = delay;
         this.history.sample(delay, this.emitted);
         double dx = listener.x - this.emitted[0];
         double dy = listener.y - this.emitted[1];
         double dz = listener.z - this.emitted[2];
         double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
         double hx = this.emitted[6];
         double hy = this.emitted[7];
         double hz = this.emitted[8];
         double headingLength = Math.sqrt(hx * hx + hy * hy + hz * hz);
         double cosTheta = distance > 0.001 && headingLength > 0.001 ? (hx * dx + hy * dy + hz * dz) / (distance * headingLength) : 1.0;
         float emittedBooster = (float)this.emitted[3];
         float emittedSpool = (float)this.emitted[4];
         double emittedSpeed = this.emitted[5];
         double range = Math.max(0.1, (double)this.flamingo.getSoundRangeScale());

         for (int i = 0; i < Fp5SoundHandler.LAYERS.length; i++) {
            MissileAcoustics.Layer layer = Fp5SoundHandler.LAYERS[i];
            float pitch = this.doppler;
            double maxDistance = 480.0;
            float source;
            switch (layer) {
               case BOOSTER:
                  source = emittedBooster * this.flamingo.getEngineSoundGain(true);
                  maxDistance = 600.0;
                  break;
               case INLET:
               case EXHAUST:
                  source = MissileAcoustics.engineLevel(layer, emittedSpool) * this.flamingo.getEngineSoundGain(false);
                  pitch *= MissileAcoustics.enginePitch(emittedSpool);
                  break;
               default:
                  source = MissileAcoustics.airframeLevel(emittedSpeed) * this.flamingo.getFlybySoundVolume();
                  maxDistance = 96.0;
            }

            float volume = Fp5SoundHandler.LAYER_GAIN[i]
               * source
               * MissileAcoustics.directivity(layer, cosTheta, distance)
               * MissileAcoustics.distanceGain(layer, distance / range, maxDistance);
            this.play(minecraft, i, layer, volume, pitch, MissileAcoustics.gainHF(layer, distance));
         }

         if (distance <= 24.0 && emittedSpeed > 0.8) {
            Fp5ClientVfx.triggerCameraShake(distance, emittedSpeed);
         }
      }

      private void push(Vec3 position, float boosterLevel, float spoolLevel, double speed) {
         this.history
            .push(
               position.x,
               position.y,
               position.z,
               boosterLevel,
               spoolLevel,
               (float)speed,
               (float)this.heading.x,
               (float)this.heading.y,
               (float)this.heading.z
            );
      }

      private void play(Minecraft minecraft, int index, MissileAcoustics.Layer layer, float volume, float pitch, float gainHF) {
         MissileLayerSoundInstance sound = this.sounds[index];
         if (sound != null && sound.isStopped()) {
            sound = this.sounds[index] = null;
         }

         if (sound == null) {
            if (!(volume <= 0.001F)) {
               sound = this.sounds[index] = new MissileLayerSoundInstance(this.soundFor(layer));
               sound.update(this.emitted[0], this.emitted[1], this.emitted[2], volume, pitch, gainHF);
               if (layer == MissileAcoustics.Layer.BOOSTER) {
                  sound.snap();
               }

               minecraft.getSoundManager().play(sound);
            }
         } else {
            sound.update(this.emitted[0], this.emitted[1], this.emitted[2], volume, pitch, gainHF);
         }
      }

      private SoundEvent soundFor(MissileAcoustics.Layer layer) {
         return switch (layer) {
            case BOOSTER -> this.flamingo.getBoosterLoopSound();
            case INLET -> this.flamingo.getInletLoopSound();
            case EXHAUST -> this.flamingo.getExhaustLoopSound();
            case AIRFRAME -> this.flamingo.getAirframeLoopSound();
         };
      }

      private void stop() {
         for (int i = 0; i < this.sounds.length; i++) {
            if (this.sounds[i] != null) {
               this.sounds[i].forceStop();
               this.sounds[i] = null;
            }
         }
      }
   }
}
