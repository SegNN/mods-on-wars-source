package ivf.forge;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class IvfServerConfig {
   public static final ForgeConfigSpec SPEC;
   public static final BooleanValue PERFORMANCE_LOG;
   public static final IntValue PERFORMANCE_LOG_SECONDS;
   public static final IntValue OIL_FIRE_BURN_SECONDS;
   public static final BooleanValue OIL_FIRE_IGNITES;
   public static final BooleanValue RADIO_ENABLED;
   public static final IntValue RADIO_MAX_URL;
   public static final IntValue RADIO_YT_MINUTES;
   public static final IntValue RADIO_YT_KBPS;
   public static final IntValue RADIO_CACHE_MB;
   public static final IntValue RADIO_YT_TIMEOUT;
   public static final IntValue RADIO_PLAYER_KBYTES;
   public static final BooleanValue RADIO_YOUTUBE;
   public static final ConfigValue<String> RADIO_YT_DLP;
   public static final ConfigValue<String> RADIO_FFMPEG;
   public static final DoubleValue RADIO_RADIUS;
   public static final IntValue FAR_VEHICLES;
   public static final IntValue FAR_AIRCRAFT;
   public static final ConfigValue<List<? extends String>> RADIO_HOSTS;
   public static final DoubleValue FLIP_SECONDS;
   public static final DoubleValue BIKE_FLIP_SECONDS;
   public static final DoubleValue FLIP_START_REACH;
   public static final DoubleValue FLIP_KEEP_REACH;
   public static final DoubleValue SEAT_CHANGE_SPEED;
   public static final DoubleValue REPAIR_COST_SCALE;
   public static final DoubleValue WELDER_TIME_SCALE;
   public static final DoubleValue FUEL_START_FRACTION;
   public static final DoubleValue MILLIBUCKETS_PER_LITRE;
   public static final DoubleValue OIL_FIRE_RADIUS_BASE;
   public static final DoubleValue OIL_FIRE_RADIUS_PER_POWER;
   public static final DoubleValue OIL_FIRE_WEAK_RADIUS;
   public static final DoubleValue WRECK_HOURS;

   private IvfServerConfig() {
   }

   public static double get(DoubleValue value) {
      return SPEC.isLoaded() ? (Double)value.get() : (Double)value.getDefault();
   }

   public static double wreckHours() {
      return SPEC.isLoaded() ? (Double)WRECK_HOURS.get() : (Double)WRECK_HOURS.getDefault();
   }

   public static int farVehicles() {
      return SPEC.isLoaded() ? (Integer)FAR_VEHICLES.get() : (Integer)FAR_VEHICLES.getDefault();
   }

   public static int farAircraft() {
      return SPEC.isLoaded() ? (Integer)FAR_AIRCRAFT.get() : (Integer)FAR_AIRCRAFT.getDefault();
   }

   public static boolean performanceLog() {
      return SPEC.isLoaded() ? (Boolean)PERFORMANCE_LOG.get() : (Boolean)PERFORMANCE_LOG.getDefault();
   }

   public static boolean oilFireIgnites() {
      return SPEC.isLoaded() ? (Boolean)OIL_FIRE_IGNITES.get() : (Boolean)OIL_FIRE_IGNITES.getDefault();
   }

   public static int oilFireBurnSeconds() {
      return SPEC.isLoaded() ? (Integer)OIL_FIRE_BURN_SECONDS.get() : (Integer)OIL_FIRE_BURN_SECONDS.getDefault();
   }

   public static boolean radioEnabled() {
      return SPEC.isLoaded() ? (Boolean)RADIO_ENABLED.get() : (Boolean)RADIO_ENABLED.getDefault();
   }

   public static int radioMaxUrlLength() {
      return SPEC.isLoaded() ? (Integer)RADIO_MAX_URL.get() : (Integer)RADIO_MAX_URL.getDefault();
   }

   public static double radioRadius() {
      return SPEC.isLoaded() ? (Double)RADIO_RADIUS.get() : (Double)RADIO_RADIUS.getDefault();
   }

   public static List<? extends String> radioAllowedHosts() {
      return SPEC.isLoaded() ? (List)RADIO_HOSTS.get() : (List)RADIO_HOSTS.getDefault();
   }

   public static boolean radioYoutube() {
      return SPEC.isLoaded() ? (Boolean)RADIO_YOUTUBE.get() : (Boolean)RADIO_YOUTUBE.getDefault();
   }

   public static String radioYtDlp() {
      return SPEC.isLoaded() ? (String)RADIO_YT_DLP.get() : (String)RADIO_YT_DLP.getDefault();
   }

   public static String radioFfmpeg() {
      return SPEC.isLoaded() ? (String)RADIO_FFMPEG.get() : (String)RADIO_FFMPEG.getDefault();
   }

   public static int radioYoutubeMinutes() {
      return SPEC.isLoaded() ? (Integer)RADIO_YT_MINUTES.get() : (Integer)RADIO_YT_MINUTES.getDefault();
   }

   public static int radioYoutubeKbps() {
      return SPEC.isLoaded() ? (Integer)RADIO_YT_KBPS.get() : (Integer)RADIO_YT_KBPS.getDefault();
   }

   public static int radioYoutubeTimeout() {
      return SPEC.isLoaded() ? (Integer)RADIO_YT_TIMEOUT.get() : (Integer)RADIO_YT_TIMEOUT.getDefault();
   }

   public static int radioCacheMegabytes() {
      return SPEC.isLoaded() ? (Integer)RADIO_CACHE_MB.get() : (Integer)RADIO_CACHE_MB.getDefault();
   }

   public static int radioPlayerKilobytes() {
      return SPEC.isLoaded() ? (Integer)RADIO_PLAYER_KBYTES.get() : (Integer)RADIO_PLAYER_KBYTES.getDefault();
   }

   public static int performanceLogSeconds() {
      return SPEC.isLoaded() ? (Integer)PERFORMANCE_LOG_SECONDS.get() : (Integer)PERFORMANCE_LOG_SECONDS.getDefault();
   }

   static {
      Builder builder = new Builder();
      builder.push("flipBack");
      FLIP_SECONDS = builder.comment("Seconds of holding the use key to put an overturned car or truck back on its wheels.")
         .defineInRange("seconds", 10.0, 1.0, 60.0);
      BIKE_FLIP_SECONDS = builder.comment("The same for the light vehicles: the pit bike and the quad.").defineInRange("bikeSeconds", 3.0, 0.5, 60.0);
      FLIP_START_REACH = builder.comment("Metres from the player's eyes to the vehicle within which the flip can be started.")
         .defineInRange("startReach", 6.5, 2.0, 16.0);
      FLIP_KEEP_REACH = builder.comment("Metres within which a started flip goes on (it stops beyond).").defineInRange("keepReach", 9.0, 2.0, 24.0);
      builder.pop();
      SEAT_CHANGE_SPEED = builder.comment("Fastest speed, in metres per second, at which a rider may change seats or get in.")
         .defineInRange("seatChangeMaxSpeed", 2.0, 0.0, 40.0);
      REPAIR_COST_SCALE = builder.comment(
            "Multiplier of the iron ingots a wrench repair costs (2 for a damaged part, 6 for a broken one). 0 makes repairs free."
         )
         .defineInRange("repairCostScale", 1.0, 0.0, 10.0);
      WELDER_TIME_SCALE = builder.comment(
            new String[]{
               "Multiplier of the time every welder repair takes, and so of the welder's charge it uses (one welder is 30 s of welding: about 3-4 wheels, one wheeled hull, one Su-25 wing).",
               "2 makes a welder mend half as much."
            }
         )
         .defineInRange("welderTimeScale", 1.0, 0.1, 10.0);
      builder.push("fuel");
      FUEL_START_FRACTION = builder.comment("Share of the tank a newly made vehicle comes with (a vehicle saved before IVF had fuel comes full).")
         .defineInRange("startFraction", 0.25, 0.0, 1.0);
      MILLIBUCKETS_PER_LITRE = builder.comment(
            new String[]{
               "Millibuckets of a fluid (Immersive Vehicles' fuel pumps, Forge tanks) that make one litre in an IVF tank or jerrycan.",
               "250 matches Immersive Vehicles' own cars, whose 15000 mB tanks are those of real 60 l cars, and makes its 10 mB/tick pump a 48 l/min one."
            }
         )
         .defineInRange("millibucketsPerLitre", 250.0, 1.0, 1000.0);
      builder.pop();
      builder.push("oilFire");
      OIL_FIRE_IGNITES = builder.comment(
            "round 106: a creature right next to a burning oil well (the /ivf fire columns) catches fire. The system property -Divf.oilFireIgnite=true|false overrides this."
         )
         .define("ignites", true);
      OIL_FIRE_RADIUS_BASE = builder.comment(
            "Metres from the centre of a fire at which a creature catches fire for a fire of strength 0; each strength point adds radiusPerPower (strength 1: 2.0, strength 4: 3.5)."
         )
         .defineInRange("radiusBase", 1.5, 0.0, 20.0);
      OIL_FIRE_RADIUS_PER_POWER = builder.comment("Metres added to the burning radius for each point of the fire's strength (1..4).")
         .defineInRange("radiusPerPower", 0.5, 0.0, 10.0);
      OIL_FIRE_WEAK_RADIUS = builder.comment("Burning radius of a weak fire (the smoke of a hit on an industrial zone), whatever its strength.")
         .defineInRange("weakRadius", 1.0, 0.0, 20.0);
      OIL_FIRE_BURN_SECONDS = builder.comment(
            "Seconds a creature burns for when it catches fire at a well (put out by water; set again only once it has stopped burning)."
         )
         .defineInRange("burnSeconds", 5, 1, 60);
      builder.pop();
      builder.push("wrecks");
      WRECK_HOURS = builder.comment(
            "round 169: hours of real time after its destruction at which a destroyed vehicle's wreck goes (the /ivf vehtroop wrecks, the burnt Su-25, Mi-8, AH-1Z); a restart does not reset it. 0 keeps them."
         )
         .defineInRange("lifetimeHours", 8.0, 0.0, 8760.0);
      builder.pop();
      builder.push("performanceLog");
      PERFORMANCE_LOG = builder.comment(
            new String[]{
               "Write logs/ivf-performance.log on a dedicated server: every interval one line with the server's TPS and ms per tick, how much of the tick IVF's vehicles took and where (physics, publishing, entities),",
               "the fleet, memory, CPU and what IVF sent. The system property -Divf.perfLog=on|off overrides this (on also turns it on for a single-player world)."
            }
         )
         .define("enabled", true);
      PERFORMANCE_LOG_SECONDS = builder.comment("Seconds between two lines of the performance log.").defineInRange("intervalSeconds", 30, 5, 3600);
      builder.pop();
      builder.push("radio");
      RADIO_ENABLED = builder.comment(
            "round 154: the radio of cars and tracked vehicles (a rider pastes the address of an MP3 or OGG file or of an internet radio stream; every client near the vehicle fetches it itself)."
         )
         .define("enabled", true);
      RADIO_HOSTS = builder.comment("Hosts the radio may play from (an entry also allows its subdomains). Empty allows every host.")
         .defineListAllowEmpty(List.of("allowedHosts"), List::of, o -> o instanceof String);
      RADIO_MAX_URL = builder.comment("Longest address a rider may paste, in characters.").defineInRange("maxUrlLength", 300, 16, 2000);
      RADIO_RADIUS = builder.comment("Blocks from the vehicle at which its radio fades to silence outside with the doors open (shut doors halve it).")
         .defineInRange("radius", 32.0, 4.0, 128.0);
      RADIO_YOUTUBE = builder.comment(
            new String[]{
               "round 155: YouTube links. The server runs yt-dlp and ffmpeg, keeps OGG Vorbis in config/ivf/radio_cache and streams it to the players near the vehicle (they never connect to YouTube).",
               "Off by itself when either program does not run."
            }
         )
         .define("youtubeEnabled", true);
      RADIO_YT_DLP = builder.comment("yt-dlp program: a full path, or a name found on PATH.").define("ytDlpPath", "yt-dlp");
      RADIO_FFMPEG = builder.comment("ffmpeg program (with libvorbis): a full path, or a name found on PATH.").define("ffmpegPath", "ffmpeg");
      RADIO_YT_MINUTES = builder.comment("Longest video, in minutes (longer ones are refused, live streams too).")
         .defineInRange("youtubeMaxMinutes", 15, 1, 180);
      RADIO_YT_KBPS = builder.comment("OGG Vorbis bitrate of a converted video, kbit/s (mono: the radio plays mono).")
         .defineInRange("youtubeBitrateKbps", 96, 32, 192);
      RADIO_YT_TIMEOUT = builder.comment("Seconds a download or a conversion may take before it is killed.")
         .defineInRange("youtubeTimeoutSeconds", 300, 30, 3600);
      RADIO_CACHE_MB = builder.comment("Size of config/ivf/radio_cache in MB; the least recently played videos go first.")
         .defineInRange("cacheMegabytes", 500, 16, 100000);
      RADIO_PLAYER_KBYTES = builder.comment("Most radio audio the server sends one player, in KB per second (a 96 kbit station takes 12).")
         .defineInRange("playerKilobytesPerSecond", 64, 8, 1024);
      builder.pop();
      builder.push("farVehicles");
      FAR_VEHICLES = builder.comment(
            "round 281: blocks to which a player is shown the vehicles beyond his entity tracking (a picture on the land the Voxy mod draws). 0 turns it off."
         )
         .defineInRange("radius", 512, 0, 1024);
      FAR_AIRCRAFT = builder.comment("The same for aircraft.").defineInRange("aircraftRadius", 1024, 0, 2048);
      builder.pop();
      SPEC = builder.build();
   }
}
