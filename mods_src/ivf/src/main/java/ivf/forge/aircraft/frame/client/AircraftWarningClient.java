package ivf.forge.aircraft.frame.client;

import ivf.aircraft.crew.AircraftAlerts;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.AircraftWarnings;
import ivf.forge.aircraft.frame.MtsMissileWarnings;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;

public final class AircraftWarningClient {
   private static final Map<Integer, AircraftWarningClient.Received> states = new LinkedHashMap<>();
   private static long clock;
   private static AircraftEntity owner;
   private static AircraftAlerts.Voice sequence = new AircraftAlerts.Voice();
   private static AircraftWarningClient.Intercom tone;
   private static AircraftWarningClient.Intercom voice;
   private static String toneName;
   private static int external;
   private static boolean suspended;
   public static int playingFlags;
   public static long tonesStarted;
   public static long voicesStarted;
   public static long receivedPackets;
   public static long clientTicks;
   private static boolean registered;

   public static String activeTone() {
      return tone != null && Minecraft.getInstance().getSoundManager().isActive(tone) ? toneName : "";
   }

   public static boolean voicePlaying() {
      return voice != null && Minecraft.getInstance().getSoundManager().isActive(voice);
   }

   public static boolean owns(AircraftEntity aircraft) {
      return owner == aircraft;
   }

   private AircraftWarningClient() {
   }

   public static void register() {
      if (!registered) {
         registered = true;
         AircraftWarnings.receiver = AircraftWarningClient::receive;
         MinecraftForge.EVENT_BUS.addListener(AircraftWarningClient::tick);
         MinecraftForge.EVENT_BUS.addListener(AircraftWarningClient::frame);
      }
   }

   private static boolean menu(Minecraft mc) {
      return mc.isPaused() || mc.screen instanceof PauseScreen || mc.screen != null && mc.screen.isPauseScreen();
   }

   private static void suspend() {
      stop(tone);
      stop(voice);
      voice = null;
      tone = null;
      toneName = null;
      playingFlags = 0;
      if (!suspended) {
         sequence = new AircraftAlerts.Voice();
      }

      suspended = true;
   }

   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START && menu(Minecraft.getInstance())) {
         suspend();
      }
   }

   public static void receive(AircraftWarnings.State state) {
      receivedPackets++;
      states.put(state.entity(), new AircraftWarningClient.Received(state.flags(), clock));

      while (states.size() > 8) {
         states.remove(states.keySet().iterator().next());
      }
   }

   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         clientTicks++;
         Minecraft mc = Minecraft.getInstance();
         if (!(mc.level != null && mc.player != null && mc.player.isAlive() && mc.player.getVehicle() instanceof AircraftEntity a)) {
            clear();
            states.clear();
         } else if (menu(mc)) {
            suspend();
         } else {
            suspended = false;
            clock++;
            if (owner != a) {
               clear();
               owner = a;
               sequence = new AircraftAlerts.Voice();
            }

            AircraftWarningClient.Received packet = states.get(a.getId());
            int flags = packet != null && clock - packet.at() < 30L ? packet.flags() : 0;
            if (clock % 4L == 0L) {
               external = MtsMissileWarnings.incoming(a) ? AircraftAlerts.Alert.MISSILE.bit() : 0;
            }

            flags |= external;
            playingFlags = flags;
            AircraftAlerts.Alert wanted = AircraftAlerts.tone(flags);
            String name = wanted == null ? null : tone(wanted, a instanceof Ah1zEntity);
            if (!Objects.equals(name, toneName)) {
               stop(tone);
               tone = null;
               toneName = name;
               if (name != null) {
                  tone = new AircraftWarningClient.Intercom("alerts.tones." + name, true, a instanceof Su25Entity ? 0.75F : 0.4F);
                  mc.getSoundManager().play(tone);
                  tonesStarted++;
               }
            }

            int spoken = flags & ~(AircraftAlerts.Alert.RADAR_SEARCH.bit() | AircraftAlerts.Alert.RADAR_LOCK.bit());
            String language = a instanceof Ah1zEntity ? "en." : (a instanceof F16Entity ? "f16." : "ru.");

            for (AircraftAlerts.Alert alert : AircraftAlerts.Alert.values()) {
               if (mc.getSoundManager().getSoundEvent(new ResourceLocation("ivf", "alerts." + language + alert.sound())) == null) {
                  spoken &= ~alert.bit();
               }
            }

            AircraftAlerts.Alert next = sequence.update(0.05, spoken);
            if (next != null) {
               stop(voice);
               voice = new AircraftWarningClient.Intercom("alerts." + language + next.sound(), false, a instanceof Su25Entity ? 1.0F : 0.82F);
               mc.getSoundManager().play(voice);
               voicesStarted++;
            }

            if (tone != null) {
               tone.gain(a instanceof Su25Entity ? (voicePlaying() ? 0.3F : 0.75F) : (voicePlaying() ? 0.2F : 0.4F));
            }
         }
      }
   }

   private static String tone(AircraftAlerts.Alert a, boolean heli) {
      return switch (a) {
         case MISSILE -> "maws";
         case RADAR_LAUNCH -> heli ? "apr_launch" : "spo_launch";
         case RADAR_LOCK -> heli ? "apr_track" : "spo_lock";
         case RADAR_SEARCH -> heli ? "apr_search" : "spo_search";
         case MAX_AOA, MAX_G -> "aua";
         case ROTOR_LOW -> "rotor";
         default -> "master";
      };
   }

   private static void stop(AircraftWarningClient.Intercom sound) {
      if (sound != null) {
         sound.end();
         Minecraft.getInstance().getSoundManager().stop(sound);
      }
   }

   public static void clear() {
      stop(tone);
      stop(voice);
      voice = null;
      tone = null;
      toneName = null;
      owner = null;
      playingFlags = 0;
      external = 0;
      suspended = false;
      sequence = new AircraftAlerts.Voice();
   }

   private static final class Intercom extends AbstractTickableSoundInstance {
      private boolean ended;
      private int age;

      Intercom(String event, boolean loop, float gain) {
         super(SoundEvent.createVariableRangeEvent(new ResourceLocation("ivf", event)), SoundSource.PLAYERS, RandomSource.create());
         this.looping = loop;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.delay = 0;
         this.volume = gain;
         this.pitch = 1.0F;
         this.x = this.y = this.z = 0.0;
      }

      void gain(float gain) {
         this.volume = gain;
      }

      void end() {
         this.ended = true;
         this.stop();
      }

      public void tick() {
         if (this.ended || !this.looping && ++this.age > 200) {
            this.stop();
         }
      }
   }

   private record Received(int flags, long at) {
   }
}
