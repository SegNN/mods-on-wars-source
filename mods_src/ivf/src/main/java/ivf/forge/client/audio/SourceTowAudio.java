package ivf.forge.client.audio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.humvee.VehicleAcoustics;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class SourceTowAudio {
   private static Map<VehicleAcoustics.Kind, List<SourceTowAudio.Layer>> layers;
   private static final Map<String, Long> COUNTS = new HashMap<>();

   private SourceTowAudio() {
   }

   @SubscribeEvent
   public static void reload(RegisterClientReloadListenersEvent event) {
      event.registerReloadListener((ResourceManagerReloadListener)manager -> {
         layers = null;
         COUNTS.clear();
      });
   }

   public static boolean handles(VehicleAcoustics.Kind kind) {
      return kind == VehicleAcoustics.Kind.TOW || kind == VehicleAcoustics.Kind.TOW_RELOAD || kind == VehicleAcoustics.Kind.TOW_EXPLOSION;
   }

   public static List<SourceTowAudio.Layer> layers(VehicleAcoustics.Kind kind) {
      if (layers == null) {
         try (InputStreamReader input = new InputStreamReader(
               Minecraft.getInstance().getResourceManager().getResourceOrThrow(new ResourceLocation("ivf:effects/source_tow_sounds.json")).open(), StandardCharsets.UTF_8
            )) {
            JsonObject doc = JsonParser.parseReader(input).getAsJsonObject();
            JsonObject profiles = doc.getAsJsonObject("profiles");
            JsonObject resolved = doc.getAsJsonObject("resolved");
            List<SourceTowAudio.Layer> launcher = read(profiles, resolved, "launcher");
            List<SourceTowAudio.Layer> missile = read(profiles, resolved, "missile");
            EnumMap<VehicleAcoustics.Kind, List<SourceTowAudio.Layer>> map = new EnumMap<>(VehicleAcoustics.Kind.class);
            map.put(VehicleAcoustics.Kind.TOW, List.copyOf(launcher.subList(0, 3)));
            map.put(VehicleAcoustics.Kind.TOW_RELOAD, List.of(launcher.get(3)));
            map.put(VehicleAcoustics.Kind.TOW_EXPLOSION, List.of(missile.get(1)));
            layers = Map.copyOf(map);
         } catch (IOException var10) {
            throw new IllegalStateException("Original TOW sound definitions", var10);
         }
      }

      return layers.getOrDefault(kind, List.of());
   }

   private static List<SourceTowAudio.Layer> read(JsonObject profiles, JsonObject resolved, String name) {
      JsonArray definitions = profiles.getAsJsonArray(name);
      JsonArray aliases = resolved.getAsJsonArray(name);
      ArrayList<SourceTowAudio.Layer> result = new ArrayList<>();

      for (int i = 0; i < definitions.size(); i++) {
         JsonObject alias = aliases.get(i).getAsJsonArray().get(0).getAsJsonObject();
         result.add(
            new SourceTowAudio.Layer(
               alias.get("original").getAsString(),
               new ResourceLocation("ivf", alias.get("event").getAsString()),
               definitions.get(i).getAsJsonObject(),
               alias.get("available").getAsBoolean()
            )
         );
      }

      return result;
   }

   static void play(VehicleAudioNetwork.Cue cue, double distance, Consumer<VehicleAudioClient.SpatialSound> play) {
      for (SourceTowAudio.Layer layer : layers(cue.kind())) {
         if (!layer.available()) {
            count("missing:" + layer.original());
         } else if (!(distance > layer.range())) {
            count("played:" + layer.original());
            play.accept(new VehicleAudioClient.SpatialSound(cue, layer));
         }
      }
   }

   private static void count(String key) {
      if (Boolean.getBoolean("ivf.audioSmoke") || Boolean.getBoolean("ivf.armamentSmoke")) {
         COUNTS.merge(key, 1L, Long::sum);
      }
   }

   public static Map<String, Long> diagnostics() {
      return Map.copyOf(COUNTS);
   }

   private static double animation(JsonArray animations, RandomSource random) {
      if (animations == null) {
         return 1.0;
      } else {
         double value = 0.0;

         for (JsonElement entry : animations) {
            JsonObject a = entry.getAsJsonObject();
            String variable = a.get("variable").getAsString();

            double raw = switch (variable) {
               case "!true" -> 1.0;
               case "random" -> random == null ? 0.5 : random.nextDouble();
               default -> throw new IllegalArgumentException("Unexpected QMP TOW sound variable: " + variable);
            };
            value += raw * a.getAsJsonArray("axis").get(1).getAsDouble() + number(a, "offset", 0.0);
         }

         return Math.max(0.0, value);
      }
   }

   private static double number(JsonObject d, String key, double fallback) {
      return d.has(key) ? d.get(key).getAsDouble() : fallback;
   }

   public record Layer(String original, ResourceLocation event, JsonObject definition, boolean available) {
      public double range() {
         return SourceTowAudio.number(this.definition, "maxDistance", 64.0);
      }

      public double gain(double distance) {
         double base = SourceTowAudio.animation(this.definition.getAsJsonArray("volumeAnimations"), null);
         return base
            * VehicleAcoustics.sourceGain(
               distance,
               SourceTowAudio.number(this.definition, "minDistance", 0.0),
               SourceTowAudio.number(this.definition, "middleDistance", 0.0),
               SourceTowAudio.number(this.definition, "maxDistance", 64.0),
               SourceTowAudio.number(this.definition, "minDistanceVolume", 0.0),
               SourceTowAudio.number(this.definition, "middleDistanceVolume", 0.0),
               SourceTowAudio.number(this.definition, "maxDistanceVolume", 0.0)
            );
      }

      public float pitch(RandomSource random) {
         return (float)SourceTowAudio.animation(this.definition.getAsJsonArray("pitchAnimations"), random);
      }
   }
}
