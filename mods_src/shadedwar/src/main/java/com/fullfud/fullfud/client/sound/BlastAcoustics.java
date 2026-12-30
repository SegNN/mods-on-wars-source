package com.fullfud.fullfud.client.sound;

import com.fullfud.fullfud.client.particle.DroneParticleManager;
import com.fullfud.fullfud.client.particle.Fp5ClientVfx;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class BlastAcoustics {
   public static final double SPEED_OF_SOUND = 343.0;
   private static final int MAX_WAVE_AGE_TICKS = 240;
   private static final int MAX_WAVES = 256;
   private static final float HEAVY_REPORT_RANGE = 96.0F;
   private static final float FIRE_RANGE = 64.0F;
   private static final List<BlastAcoustics.Wave> WAVES = new ArrayList<>();
   private static final RandomSource RANDOM = RandomSource.create();

   private BlastAcoustics() {
   }

   public static void onBlast(double x, double y, double z, byte material, DroneParticleManager.ExplosionVisualProfile profile) {
      List<BlastAcoustics.Wave> waves = new ArrayList<>(5);
      waves.add(new BlastAcoustics.Wave(BlastAcoustics.Kind.REPORT, x, y, z, profile, null, 1.0F, 0.95F + (RANDOM.nextFloat() - 0.5F) * 0.1F, 0));
      if (profile.heavy()) {
         waves.add(new BlastAcoustics.Wave(BlastAcoustics.Kind.ROLL, x, y, z, profile, (SoundEvent)FullfudRegistries.EXPLOSION_ROLL.get(), 1.0F, 1.0F, 3));
         waves.add(new BlastAcoustics.Wave(BlastAcoustics.Kind.FIRE, x, y, z, profile, (SoundEvent)FullfudRegistries.FIRE_CRACKLE.get(), 1.0F, 1.0F, 4));
      } else {
         waves.add(
            new BlastAcoustics.Wave(
               BlastAcoustics.Kind.ROLL, x, y, z, profile, (SoundEvent)FullfudRegistries.EXPLOSION_ROLL.get(), 0.55F, 1.12F + RANDOM.nextFloat() * 0.1F, 2
            )
         );
      }

      waves.add(
         new BlastAcoustics.Wave(
            BlastAcoustics.Kind.ROLL,
            x,
            y,
            z,
            profile,
            (SoundEvent)FullfudRegistries.EXPLOSION_ROLL.get(),
            profile.heavy() ? 0.45F : 0.3F,
            0.78F + RANDOM.nextFloat() * 0.1F,
            14 + RANDOM.nextInt(12)
         )
      );
      waves.add(
         new BlastAcoustics.Wave(
            BlastAcoustics.Kind.DEBRIS, x, y, z, profile, debrisSound(material), profile.heavy() ? 1.2F : 0.45F, 1.0F, 10 + RANDOM.nextInt(6)
         )
      );
      waves.add(
         new BlastAcoustics.Wave(
            BlastAcoustics.Kind.DEBRIS,
            x,
            y,
            z,
            profile,
            debrisSound(material),
            profile.heavy() ? 0.5F : 0.22F,
            0.85F + RANDOM.nextFloat() * 0.15F,
            26 + RANDOM.nextInt(14)
         )
      );
      waves.add(new BlastAcoustics.Wave(BlastAcoustics.Kind.CONCUSSION, x, y, z, profile, null, 1.0F, 1.0F, 0));
      synchronized (WAVES) {
         if (WAVES.size() + waves.size() <= 256) {
            WAVES.addAll(waves);
         }
      }
   }

   public static void tick(Minecraft minecraft) {
      ConcussionEffect.tick(minecraft);
      if (minecraft.player == null) {
         synchronized (WAVES) {
            WAVES.clear();
         }
      } else {
         boolean physical = (Boolean)FullfudClientConfig.CLIENT.blastAudioSpeedOfSound.get();
         Vec3 listener = listenerPosition(minecraft);
         Vec3 ears = minecraft.player.getEyePosition();
         List<BlastAcoustics.Wave> arrived = new ArrayList<>();
         synchronized (WAVES) {
            WAVES.removeIf(wavex -> {
               wavex.age++;
               double distance = (wavex.kind == BlastAcoustics.Kind.CONCUSSION ? ears : listener).distanceTo(new Vec3(wavex.x, wavex.y, wavex.z));
               if (wavex.age >= arrivalTicks(wavex.kind, wavex.emitTicks, distance, physical)) {
                  arrived.add(wavex);
                  return true;
               } else {
                  return wavex.age > 240;
               }
            });
         }

         for (BlastAcoustics.Wave wave : arrived) {
            Vec3 origin = new Vec3(wave.x, wave.y, wave.z);
            if (wave.kind == BlastAcoustics.Kind.CONCUSSION) {
               concuss(minecraft, wave, ears.distanceTo(origin), origin);
            } else {
               arrive(minecraft, wave, (float)listener.distanceTo(origin));
            }
         }
      }
   }

   public static void clear() {
      synchronized (WAVES) {
         WAVES.clear();
      }

      ConcussionEffect.reset();
   }

   private static void arrive(Minecraft minecraft, BlastAcoustics.Wave wave, float distance) {
      boolean directional = (Boolean)FullfudClientConfig.CLIENT.blastAudioDirectional.get();
      DroneParticleManager.ExplosionVisualProfile profile = wave.profile;
      switch (wave.kind) {
         case REPORT:
            if (profile.heavy() && distance > 96.0F) {
               return;
            }

            if (directional) {
               float loudest = ((Double)FullfudClientConfig.CLIENT.blastAudioLoudestReport.get()).floatValue();
               boolean concussive = concussionStrength(profile.nominalChargeKg(), distance) >= 0.04F;
               playReport(
                  minecraft, reportSound(profile, distance), reportLoudness(profile.soundScale(), distance, loudest), wave.pitch, wave, distance, concussive
               );
            } else {
               playLinear(
                  minecraft,
                  profile.heavy() ? heavyReport(profile) : (SoundEvent)FullfudRegistries.EXPLOSION_CLOSE.get(),
                  Math.min(12.0F, 2.5F * profile.soundScale()),
                  wave.pitch,
                  wave
               );
            }

            Fp5ClientVfx.triggerExplosionShake(DroneParticleManager.heavyBlastShakeStrength(profile.explosionType(), distance));
            break;
         case ROLL:
            float volume = wave.volume >= 1.0F
               ? DroneParticleManager.distantBlastVolume(profile.explosionType(), distance) * rollPresence(distance)
               : wave.volume * Math.min(1.6F, 0.8F * profile.soundScale()) * (float)Math.max(0.0, 1.0 - distance / (220.0 * profile.soundScale()));
            if (volume <= 0.005F) {
               return;
            }

            if (directional) {
               play(minecraft, wave.sound, Math.min(1.0F, volume), wave.pitch, wave, distance);
            } else {
               minecraft.getSoundManager()
                  .play(
                     new SimpleSoundInstance(
                        wave.sound.getLocation(),
                        SoundSource.NEUTRAL,
                        volume,
                        wave.pitch,
                        RandomSource.create(),
                        false,
                        0,
                        Attenuation.NONE,
                        wave.x,
                        wave.y,
                        wave.z,
                        false
                     )
                  );
            }

            if (distance > 96.0F) {
               Fp5ClientVfx.triggerExplosionShake(DroneParticleManager.heavyBlastShakeStrength(profile.explosionType(), distance));
            }
            break;
         case DEBRIS:
            if (directional) {
               play(minecraft, wave.sound, debrisGain(wave.volume, distance), wave.pitch, wave, distance);
            } else {
               playLinear(minecraft, wave.sound, wave.volume, wave.pitch, wave);
            }
            break;
         case FIRE:
            if (distance < 64.0F) {
               playLinear(minecraft, wave.sound, wave.volume, wave.pitch, wave);
            }
      }
   }

   private static void concuss(Minecraft minecraft, BlastAcoustics.Wave wave, double distance, Vec3 origin) {
      if ((Boolean)FullfudClientConfig.CLIENT.blastAudioConcussion.get() && !minecraft.player.isSpectator()) {
         float open = concussionStrength(wave.profile.nominalChargeKg(), distance);
         if (!(open < 0.04F)) {
            Vec3 eye = minecraft.player.getEyePosition();
            float strength = BlastOverpressure.strength(wave.profile.nominalChargeKg(), distance, wallPass(minecraft.level, origin, eye));
            if (!(strength < 0.04F)) {
               ConcussionEffect.trigger(
                  minecraft, strength, earSide(minecraft.player.getYRot(), origin.x - eye.x, origin.z - eye.z)
               );
            }
         }
      }
   }

   private static void play(Minecraft minecraft, SoundEvent sound, float gain, float pitch, BlastAcoustics.Wave wave, float distance) {
      if (sound != null && !(gain <= 0.005F)) {
         minecraft.getSoundManager().play(new BlastSoundInstance(sound, gain, pitch, wave.x, wave.y, wave.z, airAbsorptionGainHF(distance)));
      }
   }

   private static void playReport(Minecraft minecraft, SoundEvent sound, float gain, float pitch, BlastAcoustics.Wave wave, float distance, boolean concussive) {
      if (sound != null && !(gain <= 0.005F)) {
         minecraft.getSoundManager().play(new BlastSoundInstance(sound, gain, pitch, wave.x, wave.y, wave.z, airAbsorptionGainHF(distance), concussive));
      }
   }

   private static void playLinear(Minecraft minecraft, SoundEvent sound, float volume, float pitch, BlastAcoustics.Wave wave) {
      if (sound != null) {
         minecraft.getSoundManager()
            .play(
               new SimpleSoundInstance(
                  sound.getLocation(), SoundSource.NEUTRAL, volume, pitch, RandomSource.create(), false, 0, Attenuation.LINEAR, wave.x, wave.y, wave.z, false
               )
            );
      }
   }

   private static Vec3 listenerPosition(Minecraft minecraft) {
      if (SoundListener.atPlayerBody(minecraft)) {
         return SoundListener.position(minecraft);
      } else {
         Camera camera = minecraft.gameRenderer.getMainCamera();
         Entity receiver = minecraft.getCameraEntity();
         return receiver != null && camera.getEntity() != receiver ? receiver.getEyePosition() : camera.getPosition();
      }
   }

   private static SoundEvent heavyReport(DroneParticleManager.ExplosionVisualProfile profile) {
      return profile.explosionType() == 3 ? (SoundEvent)FullfudRegistries.EXPLOSION_FLAMINGO.get() : (SoundEvent)FullfudRegistries.EXPLOSION_HEAVY.get();
   }

   private static SoundEvent reportSound(DroneParticleManager.ExplosionVisualProfile profile, float distance) {
      if (profile.heavy()) {
         return heavyReport(profile);
      } else if (distance < 40.0F) {
         return (SoundEvent)FullfudRegistries.EXPLOSION_CLOSE.get();
      } else if (distance < 120.0F) {
         return (SoundEvent)FullfudRegistries.EXPLOSION_MEDIUM.get();
      } else {
         return distance < 280.0F ? (SoundEvent)FullfudRegistries.EXPLOSION_FAR.get() : (SoundEvent)FullfudRegistries.EXPLOSION_VERYFAR.get();
      }
   }

   private static SoundEvent debrisSound(byte material) {
      return switch (material) {
         case 2 -> (SoundEvent)FullfudRegistries.DEBRIS_SETTLE_SAND.get();
         case 3 -> (SoundEvent)FullfudRegistries.DEBRIS_SETTLE_STONE.get();
         case 4 -> (SoundEvent)FullfudRegistries.DEBRIS_SETTLE_WATER.get();
         case 5 -> (SoundEvent)FullfudRegistries.DEBRIS_SETTLE_WOOD.get();
         default -> (SoundEvent)FullfudRegistries.DEBRIS_SETTLE_DIRT.get();
      };
   }

   public static int travelTicks(double distance) {
      return !Double.isFinite(distance) ? 0 : (int)Math.round(Math.max(0.0, distance) / 343.0 * 20.0);
   }

   public static int arrivalTicks(BlastAcoustics.Kind kind, int emitTicks, double distance, boolean physical) {
      if (physical) {
         return emitTicks + travelTicks(distance);
      } else {
         return switch (kind) {
            case REPORT, CONCUSSION -> 0;
            case ROLL -> Math.max(distance <= 96.0 ? 5 : 0, DroneParticleManager.explosionSoundTravelTicks(distance));
            default -> emitTicks;
         };
      }
   }

   public static float reportGain(float soundScale, double distance) {
      double reference = 16.0 + 12.0 * Math.max(0.0F, soundScale);
      return (float)Math.min(1.0, Math.pow(reference / Math.max(1.0, distance), 0.6));
   }

   public static float rollPresence(double distance) {
      double t = Mth.clamp((distance - 48.0) / 48.0, 0.0, 1.0);
      return (float)(t * t * (3.0 - 2.0 * t));
   }

   public static float reportLoudness(float soundScale, double distance, float loudest) {
      double reference = 16.0 + 12.0 * Math.max(0.0F, soundScale);
      double gain = Math.pow(reference / Math.max(1.0, distance), 0.6);
      return (float)Math.min(Math.max(1.0, (double)loudest), gain);
   }

   public static float debrisGain(float volume, double distance) {
      return volume * (float)Math.min(1.0, 20.0 / Math.max(1.0, distance));
   }

   public static float airAbsorptionGainHF(double distance) {
      return (float)Mth.clamp(Math.exp(-Math.max(0.0, distance) / 700.0), 0.3, 1.0);
   }

   public static float concussionStrength(float chargeKg, double distance) {
      return BlastOverpressure.strength(chargeKg, distance, 1.0);
   }

   public static double wallPass(Level level, Vec3 from, Vec3 to) {
      if (level != null && from != null && to != null) {
         double dx = to.x - from.x;
         double dy = to.y - from.y;
         double dz = to.z - from.z;
         if (dx * dx + dy * dy + dz * dz < 1.0E-4) {
            return 1.0;
         } else {
            int x = Mth.floor(from.x);
            int y = Mth.floor(from.y);
            int z = Mth.floor(from.z);
            int endX = Mth.floor(to.x);
            int endY = Mth.floor(to.y);
            int endZ = Mth.floor(to.z);
            int stepX = dx > 0.0 ? 1 : -1;
            int stepY = dy > 0.0 ? 1 : -1;
            int stepZ = dz > 0.0 ? 1 : -1;
            double deltaX = dx == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dx);
            double deltaY = dy == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dy);
            double deltaZ = dz == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dz);
            double maxX = dx == 0.0 ? Double.POSITIVE_INFINITY : (dx > 0.0 ? x + 1 - from.x : from.x - x) * deltaX;
            double maxY = dy == 0.0 ? Double.POSITIVE_INFINITY : (dy > 0.0 ? y + 1 - from.y : from.y - y) * deltaY;
            double maxZ = dz == 0.0 ? Double.POSITIVE_INFINITY : (dz > 0.0 ? z + 1 - from.z : from.z - z) * deltaZ;
            MutableBlockPos pos = new MutableBlockPos();
            int solid = 0;
            int thin = 0;

            for (int steps = 0; steps < 768; steps++) {
               if (maxX < maxY && maxX < maxZ) {
                  if (maxX > 1.0) {
                     break;
                  }

                  x += stepX;
                  maxX += deltaX;
               } else if (maxY < maxZ) {
                  if (maxY > 1.0) {
                     break;
                  }

                  y += stepY;
                  maxY += deltaY;
               } else {
                  if (maxZ > 1.0) {
                     break;
                  }

                  z += stepZ;
                  maxZ += deltaZ;
               }

               if (x == endX && y == endY && z == endZ) {
                  break;
               }

               pos.set(x, y, z);
               BlockState state = level.getBlockState(pos);
               if (!state.isAir()) {
                  if (state.isSolidRender(level, pos)) {
                     solid++;
                  } else {
                     if (state.getCollisionShape(level, pos).isEmpty()) {
                        continue;
                     }

                     thin++;
                  }

                  if (BlastOverpressure.wallPass(solid, thin) < 0.01) {
                     return 0.0;
                  }
               }
            }

            return BlastOverpressure.wallPass(solid, thin);
         }
      } else {
         return 1.0;
      }
   }

   public static float earSide(float yawDegrees, double dx, double dz) {
      double length = Math.sqrt(dx * dx + dz * dz);
      if (length < 0.5) {
         return 0.0F;
      } else {
         double yaw = Math.toRadians(yawDegrees);
         double rightX = -Math.cos(yaw);
         double rightZ = -Math.sin(yaw);
         return (float)Mth.clamp((dx * rightX + dz * rightZ) / length, -1.0, 1.0);
      }
   }

   public static enum Kind {
      REPORT,
      ROLL,
      DEBRIS,
      FIRE,
      CONCUSSION;
   }

   private static final class Wave {
      private final BlastAcoustics.Kind kind;
      private final double x;
      private final double y;
      private final double z;
      private final DroneParticleManager.ExplosionVisualProfile profile;
      private final SoundEvent sound;
      private final float volume;
      private final float pitch;
      private final int emitTicks;
      private int age;

      private Wave(
         BlastAcoustics.Kind kind,
         double x,
         double y,
         double z,
         DroneParticleManager.ExplosionVisualProfile profile,
         SoundEvent sound,
         float volume,
         float pitch,
         int emitTicks
      ) {
         this.kind = kind;
         this.x = x;
         this.y = y;
         this.z = z;
         this.profile = profile;
         this.sound = sound;
         this.volume = volume;
         this.pitch = pitch;
         this.emitTicks = emitTicks;
      }
   }
}
