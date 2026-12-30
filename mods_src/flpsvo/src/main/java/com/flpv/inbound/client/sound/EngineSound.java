package com.flpv.inbound.client.sound;

import com.flpv.inbound.client.ClientWeaponSpec;
import com.flpv.inbound.client.flight.FlightTrack;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.inbound.sound.Noise;
import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.sound.Spectra;
import com.flpv.inbound.sound.Spectrum;
import com.flpv.inbound.strike.WeaponSpec;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class EngineSound extends AbstractTickableSoundInstance implements SoundFilters.Muffled {
   static final double FAR_AIR = 500.0;
   private final FlightTrack track;
   private final Occlusion occlusion;
   private final EngineSound.Layer layer;
   private float smoothVolume;
   private float filterGain = 1.0F;
   private float filterHighs = 1.0F;
   private Emission heard;
   private EngineSound.Tone tone;
   private boolean released;

   static double ceiling(FlightTrack var0) {
      return ClientWeaponSpec.of(var0.weapon).ceilingLufs();
   }

   static Noise noise(FlightTrack var0) {
      WeaponSpec var1 = var0.weapon.spec();
      return !var0.bomber && var1.payload() != null ? var1.payload().noise() : var1.airframe().noise();
   }

   static double airflow(Emission var0) {
      double var1 = var0.velocity().length();
      if (var1 < 1.0E-6) {
         return 0.0;
      } else {
         double var3 = (1.0 + var0.radial() / var1) / 2.0;
         return 10.0 * Math.log10(0.3 + 0.7 * var3 * var3);
      }
   }

   EngineSound(FlightTrack var1, Occlusion var2, EngineSound.Layer var3) {
      super(var3.event.get(), SoundSource.AMBIENT, RandomSource.create());
      this.track = var1;
      this.occlusion = var2;
      this.layer = var3;
      this.looping = true;
      this.delay = 0;
      this.attenuation = Attenuation.NONE;
      this.relative = false;
      this.volume = 0.0F;
      this.pitch = 1.0F;
   }

   public double loudness() {
      return this.smoothVolume;
   }

   String describe() {
      return String.format(Locale.ROOT, "%s[f %.2f/%.2f]", this.layer.name().toLowerCase(Locale.ROOT), this.filterGain, this.filterHighs);
   }

   void aim(Emission var1, EngineSound.Tone var2) {
      this.heard = var1;
      this.tone = var2;
   }

   void release() {
      this.released = true;
   }

   void keep() {
      this.released = false;
   }

   void kill() {
      this.stop();
   }

   @Override
   public float lowpassGain() {
      return this.filterGain;
   }

   @Override
   public float lowpassHighs() {
      return this.filterHighs;
   }

   public void tick() {
      if (!this.isStopped()) {
         if (this.heard == null) {
            this.smoothVolume *= 0.5F;
            this.volume = Loudness.motor(this.smoothVolume);
         } else {
            double var1 = this.released ? 0.0 : this.tone.gain() * ClientSounds.duck();
            this.smoothVolume = this.smoothVolume + (float)((var1 - this.smoothVolume) * 0.35);
            this.volume = Loudness.motor(this.smoothVolume);
            this.pitch = (float)this.tone.pitch();
            this.x = this.heard.x();
            this.y = this.heard.y();
            this.z = this.heard.z();
            if (this.smoothVolume > 0.005F) {
               Vec3 var3 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
               float var4 = this.occlusion.open(ClientSounds.now(), var3, this.heard.position());
               this.filterGain = SoundFilters.blockedGain(var4);
               this.filterHighs = (SoundFilters.pathEffects() ? (float)this.tone.highs() : 1.0F) * SoundFilters.blockedHighs(var4);
               SoundFilters.update(this, this.filterGain, this.filterHighs);
            }
         }

         if (this.released && this.smoothVolume <= 0.005F) {
            this.stop();
         }
      }
   }

   static void launchEvents(FlightTrack var0, Emission var1, int var2) {
      ClientWeaponSpec var3 = ClientWeaponSpec.of(var0.weapon);
      if (var3.launch() != ClientWeaponSpec.LaunchCue.NONE) {
         Noise var4 = noise(var0);
         FlightPhase var5 = FlightPhase.byId(var1.phase());
         double var6 = var1.phaseAge();
         Vec3 var8 = var1.position();
         if (var5 == FlightPhase.IGNITION && (var2 >= 0 || var6 < 5.0)) {
            double var17 = var4.motor() == null ? Double.NEGATIVE_INFINITY : var4.motor().power(FlightPhase.BOOST, 0.0);
            switch (var3.launch()) {
               case ROCKET_TUBE:
                  double var11 = shot(var17, Spectra.ROCKET_LAUNCH, var1);
                  if (var11 > 0.01) {
                     ClientSounds.atEar((SoundEvent)ModSounds.ROCKET_LAUNCH.get(), var8, Loudness.volume(var11, -15.5), 0.94F + (float)Math.random() * 0.12F);
                  }
                  break;
               case CATAPULT:
                  double var13 = shot(var4.catapult() - Spectra.LOITER_LAUNCH.aWeighting(), Spectra.LOITER_LAUNCH, var1);
                  if (var13 > 0.01) {
                     ClientSounds.atEar((SoundEvent)ModSounds.LOITER_LAUNCH.get(), var8, Loudness.volume(var13, -19.0), 0.95F + (float)Math.random() * 0.1F);
                  }
                  break;
               case BOOSTER:
               case BOOSTER_LOW:
                  double var15 = shot(var17, Spectra.LAUNCH_BOOSTER, var1);
                  if (var15 > 0.01) {
                     ClientSounds.atEar(
                        (SoundEvent)ModSounds.LAUNCH_BOOSTER.get(),
                        var8,
                        Loudness.motor(var15),
                        var3.launch() == ClientWeaponSpec.LaunchCue.BOOSTER_LOW ? 0.92F : 1.05F
                     );
                  }
               case NONE:
            }
         } else if (var5 == FlightPhase.CLIMB && var2 >= 0 && FlightPhase.byId(var2).boosterLit() && var3.separates()) {
            double var9 = shot(var4.separation() - Spectra.BOOSTER_SEPARATE.aWeighting(), Spectra.BOOSTER_SEPARATE, var1);
            if (var9 > 0.01) {
               ClientSounds.atEar((SoundEvent)ModSounds.BOOSTER_SEPARATE.get(), var8, Loudness.volume(var9, -19.0), 1.0F);
            }
         }
      }
   }

   private static double shot(double var0, Spectrum var2, Emission var3) {
      if (!Double.isNaN(var0) && var0 != Double.NEGATIVE_INFINITY) {
         double[] var4 = new double[Propagation.BANDS];
         double var5 = Propagation.level(var0, var2, var3.path(var3.distance()), var4);
         double var7 = Loudness.gain(var5, Propagation.margin(var4, var3.weather()));
         return var3.onboard() ? var7 * 0.5 : var7;
      } else {
         return 0.0;
      }
   }

   static double near(double var0) {
      return 1.0 - Acoustics.smoothstep(250.0, 500.0, var0);
   }

   static double share(double var0) {
      return Math.sqrt(Math.max(0.0, var0));
   }

   public static enum Layer {
      DRONE_NEAR(() -> (SoundEvent)ModSounds.DRONE_ENGINE.get(), Noise.Part.ENGINE, 0.0),
      DRONE_FAR(() -> (SoundEvent)ModSounds.DRONE_ENGINE_FAR.get(), Noise.Part.ENGINE, 500.0),
      MISSILE_FRONT(() -> (SoundEvent)ModSounds.MISSILE_ENGINE.get(), Noise.Part.ENGINE, 0.0),
      MISSILE_REAR(() -> (SoundEvent)ModSounds.MISSILE_ENGINE_REAR.get(), Noise.Part.ENGINE, 0.0),
      MISSILE_DIVE(() -> (SoundEvent)ModSounds.MISSILE_DIVE.get(), Noise.Part.ENGINE, 0.0),
      MISSILE_FAR(() -> (SoundEvent)ModSounds.MISSILE_ENGINE_FAR.get(), Noise.Part.ENGINE, 500.0),
      MISSILE_WHISTLE(() -> (SoundEvent)ModSounds.MISSILE_WHISTLE.get(), Noise.Part.ENGINE, 0.0),
      BOMBER_NEAR(() -> (SoundEvent)ModSounds.BOMBER_ENGINE.get(), Noise.Part.ENGINE, 0.0),
      BOMBER_FAR(() -> (SoundEvent)ModSounds.BOMBER_ENGINE_FAR.get(), Noise.Part.ENGINE, 500.0),
      BOMB_NEAR(() -> (SoundEvent)ModSounds.BOMB_FALL.get(), Noise.Part.BODY, 0.0),
      BOMB_FAR(() -> (SoundEvent)ModSounds.BOMB_FALL_FAR.get(), Noise.Part.BODY, 500.0),
      BOMB_DRILL(() -> (SoundEvent)ModSounds.BOMB_DRILL.get(), Noise.Part.DRILL, 0.0),
      BOOSTER(() -> (SoundEvent)ModSounds.BOOSTER_ENGINE.get(), Noise.Part.MOTOR, 0.0),
      ROCKET_AIR(() -> (SoundEvent)ModSounds.ROCKET_INBOUND.get(), Noise.Part.BODY, 0.0),
      LOITER_NEAR(() -> (SoundEvent)ModSounds.LOITER_ENGINE.get(), Noise.Part.ENGINE, 0.0),
      LOITER_FAR(() -> (SoundEvent)ModSounds.LOITER_ENGINE_FAR.get(), Noise.Part.ENGINE, 500.0),
      LOITER_DIVE(() -> (SoundEvent)ModSounds.LOITER_DIVE.get(), Noise.Part.BODY, 0.0),
      SAM(() -> (SoundEvent)ModSounds.BOOSTER_ENGINE.get(), Noise.Part.MOTOR, 0.0);

      final Supplier<SoundEvent> event;
      final Noise.Part part;
      final double air;

      private Layer(Supplier<SoundEvent> var3, Noise.Part var4, double var5) {
         this.event = var3;
         this.part = var4;
         this.air = var5;
      }

      EngineSound.Tone tone(FlightTrack var1, Emission var2) {
         if (this == SAM) {
            return InterceptorSound.tone(var2);
         } else {
            Noise var3 = EngineSound.noise(var1);
            boolean var4 = var2.phase() == FlightPhase.DRILL.ordinal();
            Emission.Heard var5 = var2.heard(var3, this.part, var4);
            if (var5.level() == Double.NEGATIVE_INFINITY) {
               return EngineSound.Tone.SILENT;
            } else {
               FlightPhase var6 = FlightPhase.byId(var2.phase());
               double var7 = var2.distance();
               double var9 = var2.phaseAge();
               double var11 = var2.velocity().length();
               double var13 = var5.level();
               double var15 = 1.0;
               double var17 = var2.doppler();
               switch (this) {
                  case MISSILE_FRONT:
                  case MISSILE_DIVE:
                  case MISSILE_REAR:
                     Vec3 var19 = var1.forward(var2.time());
                     double var20 = (1.0 + var19.x * var2.nx() + var19.y * var2.ny() + var19.z * var2.nz()) / 2.0;
                     boolean var22 = var6 == FlightPhase.TERMINAL;

                     var15 = EngineSound.share(EngineSound.near(var7)) * EngineSound.share(switch (this) {
                        case MISSILE_FRONT -> var22 ? 0.0 : var20;
                        case MISSILE_DIVE -> var22 ? var20 : 0.0;
                        default -> 1.0 - var20;
                     });
                     var17 *= var3.engine().revs(var6, var9, var11);
                     break;
                  case DRONE_NEAR:
                  case DRONE_FAR:
                  case LOITER_NEAR:
                  case LOITER_FAR:
                  case BOMBER_NEAR:
                  case BOMBER_FAR:
                     var15 = EngineSound.share(this.air > 0.0 ? 1.0 - EngineSound.near(var7) : EngineSound.near(var7));
                     var17 *= var3.engine().revs(var6, var9, var11);
                     break;
                  case MISSILE_FAR:
                  case MISSILE_WHISTLE:
                     double var27 = var2.ahead();
                     var15 = EngineSound.share(1.0 - EngineSound.near(var7)) * EngineSound.share(this == MISSILE_WHISTLE ? var27 : 1.0 - var27);
                     var17 *= var3.engine().revs(var6, var9, var11);
                     break;
                  case BOMB_NEAR:
                  case BOMB_FAR:
                     var15 = EngineSound.share(this.air > 0.0 ? 1.0 - EngineSound.near(var7) : EngineSound.near(var7));
                     var13 += EngineSound.airflow(var2);
                     var17 *= var3.body().pitch(var11);
                     break;
                  case ROCKET_AIR:
                  case LOITER_DIVE:
                     var13 += EngineSound.airflow(var2);
                     var17 *= var3.body().pitch(var11);
                     break;
                  case BOMB_DRILL:
                     var17 = 0.85;
                     break;
                  case BOOSTER:
                     var17 *= ClientWeaponSpec.of(var1.weapon).booster().pitch();
               }

               double var29 = Loudness.gain(var13, var5.margin() + var13 - var5.level(), EngineSound.ceiling(var1)) * var15;
               double var21 = this.air > 0.0 ? Math.min(1.0, var5.highs() / var2.heardAt(var3, this.part, var4, this.air)) : var5.highs();
               if (var2.onboard()) {
                  var29 *= 0.5;
               }

               return new EngineSound.Tone(var29, Math.max(0.5, Math.min(2.0, var17)), var21);
            }
         }
      }
   }

   record Tone(double gain, double pitch, double highs) {
      static final EngineSound.Tone SILENT = new EngineSound.Tone(0.0, 1.0, 1.0);
   }
}
