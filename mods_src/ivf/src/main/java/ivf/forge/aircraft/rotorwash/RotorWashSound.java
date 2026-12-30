package ivf.forge.aircraft.rotorwash;

import ivf.forge.IvfClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

final class RotorWashSound extends AbstractTickableSoundInstance {
   private static RotorWashSound roar;
   private static RotorWashSound rush;
   private double goal;
   private double tx;
   private double ty;
   private double tz;
   private double targetPitch;
   private final double gain;
   private int idle;

   private RotorWashSound(String event, double gain) {
      super(SoundEvent.createVariableRangeEvent(new ResourceLocation("ivf", event)), SoundSource.NEUTRAL, RandomSource.create());
      this.gain = gain;
      this.looping = true;
      this.delay = 0;
      this.relative = false;
      this.attenuation = Attenuation.NONE;
      this.volume = 0.001F;
      this.pitch = 1.0F;
   }

   static void update(double far, double near, double px, double py, double pz, double hard) {
      SoundManager manager = Minecraft.getInstance().getSoundManager();
      roar = voice(roar, "su25.wind_low", 0.8, far, px, py, pz, 0.55 + 0.3 * hard, manager);
      rush = voice(rush, "su25.wind_high", 0.6, near, px, py, pz, 0.6 + 0.25 * hard, manager);
   }

   private static RotorWashSound voice(
      RotorWashSound v, String event, double gain, double level, double px, double py, double pz, double pitch, SoundManager manager
   ) {
      if (v != null && v.isStopped()) {
         v = null;
      }

      if (level <= 0.01) {
         if (v != null) {
            v.goal = 0.0;
         }

         return v;
      } else {
         if (v == null) {
            v = new RotorWashSound(event, gain);
            v.x = px;
            v.y = py;
            v.z = pz;
            v.pitch = (float)pitch;
            manager.play(v);
         }

         v.goal = level;
         v.tx = px;
         v.ty = py;
         v.tz = pz;
         v.targetPitch = pitch;
         v.idle = 0;
         return v;
      }
   }

   public void tick() {
      if (Minecraft.getInstance().level == null) {
         this.stop();
      } else {
         double target = this.goal * this.gain * (Double)IvfClientConfig.ENGINE_VOLUME.get();
         this.volume = (float)Math.max(0.001, this.volume + (target - this.volume) * 0.12);
         this.pitch = (float)Math.max(0.5, Math.min(2.0, this.pitch + (this.targetPitch - this.pitch) * 0.1));
         if (this.goal > 0.0) {
            this.x = this.tx;
            this.y = this.ty;
            this.z = this.tz;
         }

         if (this.goal <= 0.0 && ++this.idle > 40) {
            this.stop();
         }
      }
   }

   static void silence() {
      if (roar != null) {
         roar.stop();
      }

      if (rush != null) {
         rush.stop();
      }

      rush = null;
      roar = null;
   }
}
