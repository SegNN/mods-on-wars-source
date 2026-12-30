package com.flpv.inbound.client.sound;

import com.flpv.inbound.defense.InterceptorSpec;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.inbound.sound.Noise;
import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.sound.Spectra;
import com.flpv.inbound.strike.Article;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

public final class InterceptorSound {
   private static final InterceptorSpec SPEC = InterceptorSpec.SAM;
   static final Noise.Rocket BOOST = rocket(SPEC.passport().boost());
   static final Noise.Rocket SUSTAIN = rocket(SPEC.passport().sustain());
   static final double VOICE = 1.2;
   static final int IGNITION_HEARD = 10;
   static final Noise.Body BODY = new Noise.Body(SPEC.passport().diameter(), SPEC.passport().length(), Double.NaN, Spectra.BOMB_FALL);

   private InterceptorSound() {
   }

   private static Noise.Rocket rocket(Article.SolidMotor var0) {
      return new Noise.Rocket(var0.thrust(), var0.exhaust(), Spectra.BOOSTER_ENGINE);
   }

   static double power(Emission var0) {
      Noise.Rocket var1 = FlightPhase.byId(var0.phase()).boosterLit() ? BOOST : SUSTAIN;
      return var1.power(FlightPhase.BOOST, var0.phaseAge());
   }

   static EngineSound.Tone tone(Emission var0) {
      double var1 = power(var0);
      if (var1 == Double.NEGATIVE_INFINITY) {
         return EngineSound.Tone.SILENT;
      } else {
         Propagation.Path var3 = var0.path(var0.distance());
         double[] var4 = new double[Propagation.BANDS];
         double var5 = Propagation.level(var1, Spectra.BOOSTER_ENGINE, var3, var4);
         double var7 = Loudness.gain(var5, Propagation.margin(var4, var0.weather()));
         double var9 = Math.max(0.5, Math.min(2.0, 1.2 * var0.doppler()));
         return new EngineSound.Tone(var7, var9, Emission.highs(var1, Spectra.BOOSTER_ENGINE, var3));
      }
   }

   static void heard(Emission var0) {
      if (FlightPhase.byId(var0.phase()).boosterLit() && !(var0.phaseAge() >= 10.0)) {
         double[] var1 = new double[Propagation.BANDS];
         double var2 = Propagation.level(BOOST.power(FlightPhase.BOOST, 0.0), Spectra.LAUNCH_BOOSTER, var0.path(var0.distance()), var1);
         double var4 = Loudness.gain(var2, Propagation.margin(var1, var0.weather()));
         if (var4 > 0.01) {
            ClientSounds.atEar((SoundEvent)ModSounds.LAUNCH_BOOSTER.get(), new Vec3(var0.x(), var0.y(), var0.z()), Loudness.motor(var4), 1.2F);
         }
      }
   }
}
