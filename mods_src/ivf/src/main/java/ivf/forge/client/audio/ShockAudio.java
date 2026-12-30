package ivf.forge.client.audio;

import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.client.ProjectileClient;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.VehicleAcoustics;
import ivf.humvee.acoustics.Propagation;
import ivf.humvee.acoustics.Shock;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ShockAudio {
   static final double WHIZ_PEAK = 0.3;
   static final double FRAGMENT_PEAK = 0.08;
   static final double CRACK_LEAD = 0.005;
   private static final Map<Long, ShockAudio.Track> TRACKS = new HashMap<>();
   private static final List<ShockAudio.Pending> PENDING = new ArrayList<>();
   private static final RandomSource RANDOM = RandomSource.create();
   private static long frames;
   private static int cracks;
   private static int booms;
   private static int whooshes;
   private static int fragments;

   private ShockAudio() {
   }

   public static String report() {
      return "cracks=" + cracks + " booms=" + booms + " whooshes=" + whooshes + " fragments=" + fragments + " tracked=" + TRACKS.size();
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            TRACKS.clear();
            PENDING.clear();
         } else if (!mc.isPaused()) {
            double now = VehicleAudioClient.time();
            Vec3 listener = VehicleAudioClient.listenerPosition();
            long frame = ++frames;
            ProjectileClient.flights((id, vehicle, shooter, weapon, profile, point, time) -> {
               ShockAudio.Track t = TRACKS.get(id);
               if (t == null) {
                  if (TRACKS.size() < 512) {
                     t = new ShockAudio.Track();
                     t.point = point;
                     t.time = time;
                     t.seen = frame;
                     TRACKS.put(id, t);
                  }
               } else {
                  t.seen = frame;
                  double dt = time - t.time;
                  if (dt < -1.0E-4) {
                     t.point = point;
                     t.time = time;
                  } else if (!(dt <= 1.0E-4)) {
                     Vec3 span = point.subtract(t.point);
                     double length = span.length();
                     double speed = length / dt;
                     if (length > 0.001 && speed < 4000.0) {
                        heard(t, shooter, weapon, profile, point, span.multiply(1.0 / dt), dt, speed, listener, now);
                     }

                     t.travelled += length;
                     t.point = point;
                     t.time = time;
                  }
               }
            });
            TRACKS.values().removeIf(t -> frame - t.seen > 120L);
            if (!PENDING.isEmpty()) {
               PENDING.removeIf(p -> {
                  if (now < p.due()) {
                     return false;
                  } else {
                     play(p.sound().get());
                     return true;
                  }
               });
            }
         }
      }
   }

   private static void heard(
      ShockAudio.Track t, Entity shooter, int weapon, String profile, Vec3 point, Vec3 velocity, double dt, double speed, Vec3 listener, double now
   ) {
      if (!profile.equals("smoke")) {
         boolean rocket = profile.equals("tow") || profile.equals("hellfire") || profile.equals("sidewinder");
         if (speed < 370.44) {
            if (!t.whooshed) {
               Shock.Pass pass = Shock.ahead(point, velocity, listener, rocket ? 14.0 : 9.0);
               if (pass != null && !(pass.whooshPeak() > 0.35)) {
                  t.whooshed = true;
                  double gain = Shock.whooshGain(pass.miss(), rocket ? 14.0 : 9.0) * (rocket ? 1.0 : 0.85);
                  if (!(gain < 0.01)) {
                     float pitch = (float)Propagation.clamp((rocket ? 0.7 : 1.0) * (0.92 + 0.16 * RANDOM.nextDouble()) * Math.pow(speed / 240.0, 0.2), 0.5, 2.0);
                     Vec3 at = pass.closest();
                     later(now + Math.max(0.0, pass.whooshPeak() - 0.3), () -> new ShockAudio.OneShot("acoustics.whiz", at, gain, pitch, 4.0));
                     whooshes++;
                  }
               }
            }
         } else if (!t.cracked) {
            Shock.Pass pass = Shock.passed(t.point, point, dt, listener, t.travelled);
            if (pass != null) {
               t.cracked = true;
               Shock.Calibre calibre = rocket ? Shock.Calibre.MEDIUM : calibre(shooter, weapon, profile, speed);
               double miss = pass.miss();
               Vec3 origin = pass.crackOrigin();
               double due = now + Math.max(0.0, pass.crackDue() - 0.005);
               if (miss <= calibre.range) {
                  double gain = calibre.gain(miss);
                  if (gain < 0.01) {
                     return;
                  }

                  float pitch = (float)(calibre.pitch(miss, pass.mach()) * (0.96 + 0.08 * RANDOM.nextDouble()));

                  String event = switch (calibre) {
                     case SMALL -> "acoustics.crack_small";
                     case MEDIUM -> "acoustics.crack_medium";
                     case LARGE -> "acoustics.crack_large";
                  };
                  later(due, () -> new ShockAudio.OneShot(event, origin, gain, pitch, calibre.reference));
                  cracks++;
               } else if (calibre != Shock.Calibre.SMALL && miss < 160.0) {
                  double gain = 0.35 * Math.pow(calibre.range / miss, 1.2);
                  later(due, () -> new ShockAudio.OneShot("acoustics.sonic_boom", origin, gain, (float)(1.25 + 0.15 * RANDOM.nextDouble()), calibre.range));
                  booms++;
               }
            }
         }
      }
   }

   static Shock.Calibre calibre(Entity shooter, int weapon, String profile, double speed) {
      HumveeWeaponSystem.Weapon w = weapon >= 0 && weapon < HumveeWeaponSystem.Weapon.values().length
         ? HumveeWeaponSystem.Weapon.byId(weapon)
         : HumveeWeaponSystem.Weapon.NONE;
      if (!(shooter instanceof Bmp2Entity b)) {
         if (shooter instanceof AircraftEntity) {
            return Shock.Calibre.MEDIUM;
         } else {
            return w.cannon57() ? Shock.Calibre.MEDIUM : Shock.Calibre.SMALL;
         }
      } else {
         String family = b.spec().model().sounds();
         boolean tank = family.equals("t72") || family.equals("abrams");
         if (!tank || !(speed > 1100.0) && w != HumveeWeaponSystem.Weapon.MK19) {
            return profile.equals("bmp2_ap") && !tank ? Shock.Calibre.MEDIUM : Shock.Calibre.SMALL;
         } else {
            return Shock.Calibre.LARGE;
         }
      }
   }

   static void blast(VehicleAcoustics.Kind kind, Vec3 origin, double distance) {
      double reach = switch (kind) {
         case BLAST_HEAVY -> 120.0;
         case BLAST_MEDIUM -> 80.0;
         case BLAST_AIR -> 60.0;
         case BLAST_ROCKET, TOW_EXPLOSION -> 40.0;
         case EXPLOSION -> 30.0;
         default -> 0.0;
      };
      if (!(reach <= 0.0) && !(distance >= reach) && !(distance < 1.0)) {
         double close = 1.0 - distance / reach;
         int count = (int)Math.round(close * 4.0 * (0.5 + RANDOM.nextDouble()));
         Vec3 listener = VehicleAudioClient.listenerPosition();
         Vec3 toward = origin.subtract(listener).multiply(1.0 / distance);
         double now = VehicleAudioClient.time();

         for (int i = 0; i < count; i++) {
            Vec3 side = new Vec3(RANDOM.nextGaussian(), RANDOM.nextGaussian() * 0.5, RANDOM.nextGaussian());
            Vec3 at = listener.add(toward.multiply(2.0 + 4.0 * RANDOM.nextDouble())).add(side.multiply(1.5 + 3.0 * RANDOM.nextDouble()));
            double gain = (0.45 + 0.55 * close) * (0.6 + 0.4 * RANDOM.nextDouble());
            float pitch = (float)(0.85 + 0.35 * RANDOM.nextDouble());
            later(now + 0.02 + 0.4 * RANDOM.nextDouble() * RANDOM.nextDouble() - 0.04, () -> new ShockAudio.OneShot("acoustics.fragment", at, gain, pitch, 3.0));
            fragments++;
         }
      }
   }

   private static void later(double due, Supplier<ShockAudio.OneShot> sound) {
      if (PENDING.size() < 128) {
         PENDING.add(new ShockAudio.Pending(due, sound));
      }
   }

   private static void play(ShockAudio.OneShot sound) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         sound.tick();
         mc.getSoundManager().play(sound);
      }
   }

   static final class OneShot extends AbstractTickableSoundInstance implements AcousticSource {
      private final Vec3 at;
      private final double level;
      private final double reference;
      private final AcousticScene.Path path = new AcousticScene.Path();
      private volatile float high = 1.0F;
      private volatile float send;
      private int age;

      OneShot(String event, Vec3 at, double level, float pitch, double reference) {
         super(
            SoundEvent.createVariableRangeEvent(new ResourceLocation("ivf", event)),
            SoundSource.PLAYERS,
            RandomSource.create(ShockAudio.RANDOM.nextLong())
         );
         this.at = at;
         this.level = level;
         this.reference = reference;
         this.x = at.x();
         this.y = at.y();
         this.z = at.z();
         this.pitch = pitch;
         this.looping = false;
         this.delay = 0;
         this.relative = false;
         this.attenuation = Attenuation.NONE;
      }

      public void tick() {
         if (Minecraft.getInstance().level != null && ++this.age <= 200) {
            Vec3 listener = VehicleAudioClient.listenerPosition();
            double distance = listener.subtract(this.at).length();
            this.path.update(listener, this.at, distance, VehicleAudioClient.time());
            double e = AcousticScene.enclosure();
            this.volume = (float)(
               this.level * (Double)IvfClientConfig.WEAPON_VOLUME.get() * Propagation.occludedGain(this.path.occlusion()) * (1.0 - 0.45 * e)
            );
            double h = IvfClientConfig.DISTANT_SOUND_FILTER.get() ? Math.max(0.035, Math.exp(-Math.max(0.0, distance - 8.0) * 0.0028)) : 1.0;
            this.high = (float)(h * Propagation.occludedHigh(this.path.occlusion()) * (1.0 - 0.8 * e));
            this.send = (float)(Propagation.reverbSend(distance, this.reference) * AcousticScene.space().wet() * (1.0 - 0.6 * e));
         } else {
            this.stop();
         }
      }

      @Override
      public float highFrequencyGain() {
         return this.high;
      }

      @Override
      public float reverbSend() {
         return this.send;
      }
   }

   private record Pending(double due, Supplier<ShockAudio.OneShot> sound) {
   }

   private static final class Track {
      Vec3 point;
      double time;
      double travelled;
      long seen;
      boolean cracked;
      boolean whooshed;
   }
}
