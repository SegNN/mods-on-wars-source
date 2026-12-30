package ivf.forge.client.audio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class WeaponFxAudio {
   private static Map<VehicleAcoustics.Kind, List<WeaponFxAudio.Family>> families;
   private static final List<WeaponFxAudio.Delayed> DELAYED = new ArrayList<>();
   private static final Map<String, Long> COUNTS = new HashMap<>();
   public static BiConsumer<VehicleAcoustics.Kind, Double> arrived = (k, d) -> {};
   private static final boolean COUNTED = Boolean.getBoolean("ivf.audioSmoke") || Boolean.getBoolean("ivf.weaponFxSmoke") || Boolean.getBoolean("ivf.svoSmoke");

   private WeaponFxAudio() {
   }

   @SubscribeEvent
   public static void reload(RegisterClientReloadListenersEvent event) {
      event.registerReloadListener((ResourceManagerReloadListener)manager -> {
         families = null;
         DELAYED.clear();
      });
   }

   public static boolean handles(VehicleAcoustics.Kind kind) {
      return families().containsKey(kind);
   }

   private static Map<VehicleAcoustics.Kind, List<WeaponFxAudio.Family>> families() {
      if (families != null) {
         return families;
      } else {
         EnumMap<VehicleAcoustics.Kind, List<WeaponFxAudio.Family>> map = new EnumMap<>(VehicleAcoustics.Kind.class);

         try (InputStreamReader input = new InputStreamReader(
               Minecraft.getInstance().getResourceManager().getResourceOrThrow(new ResourceLocation("ivf:effects/weapon_fx_sounds.json")).open(), StandardCharsets.UTF_8
            )) {
            JsonObject kinds = JsonParser.parseReader(input).getAsJsonObject().getAsJsonObject("kinds");

            for (Entry<String, JsonElement> e : kinds.entrySet()) {
               ArrayList<WeaponFxAudio.Family> list = new ArrayList<>();

               for (JsonElement value : e.getValue().getAsJsonArray()) {
                  JsonObject d = value.getAsJsonObject().deepCopy();
                  ResourceLocation event = new ResourceLocation("ivf", d.get("event").getAsString());
                  JsonArray pitch = d.getAsJsonArray("pitch");
                  double lo = pitch.get(0).getAsDouble();
                  double hi = pitch.get(1).getAsDouble();
                  JsonObject animation = new JsonObject();
                  animation.addProperty("variable", "random");
                  JsonArray axis = new JsonArray();
                  axis.add(0);
                  axis.add(hi - lo);
                  axis.add(0);
                  animation.add("axis", axis);
                  animation.addProperty("offset", lo);
                  JsonArray animations = new JsonArray();
                  animations.add(animation);
                  d.add("pitchAnimations", animations);
                  Set<String> surfaces = null;
                  if (d.has("surface")) {
                     surfaces = new HashSet<>();

                     for (JsonElement s : d.getAsJsonArray("surface")) {
                        surfaces.add(s.getAsString());
                     }
                  }

                  boolean available = Minecraft.getInstance().getSoundManager().getSoundEvent(event) != null;
                  list.add(
                     new WeaponFxAudio.Family(
                        new SourceTowAudio.Layer(event.toString(), event, d, available),
                        surfaces,
                        d.has("delay") ? d.get("delay").getAsDouble() : 0.0,
                        d.has("loop") && d.get("loop").getAsBoolean(),
                        d.has("tail") && d.get("tail").getAsBoolean()
                     )
                  );
               }

               map.put(VehicleAcoustics.Kind.valueOf(e.getKey()), List.copyOf(list));
            }
         } catch (RuntimeException | IOException var23) {
            throw new IllegalStateException("Aircraft weapon sound definitions", var23);
         }

         return families = Map.copyOf(map);
      }
   }

   static String surface(Vec3 p) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         return "air";
      } else {
         for (int i = 0; i < 5; i++) {
            BlockPos pos = BlockPos.containing(p.x(), p.y() - 1.2 - i, p.z());
            BlockState s = level.getBlockState(pos);
            if (s.getFluidState().is(FluidTags.WATER)) {
               return "water";
            }

            if (!s.isAir()) {
               if (!s.is(BlockTags.SAND) && !s.is(BlockTags.SNOW) && !s.is(Blocks.POWDER_SNOW) && !s.is(Blocks.SNOW_BLOCK)) {
                  if (!s.is(BlockTags.LOGS)
                     && !s.is(BlockTags.PLANKS)
                     && !s.is(BlockTags.LEAVES)
                     && !s.is(BlockTags.WOODEN_SLABS)) {
                     if (!s.is(BlockTags.BASE_STONE_OVERWORLD)
                        && !s.is(Blocks.GRAVEL)
                        && !s.is(Blocks.COBBLESTONE)
                        && !s.is(BlockTags.STONE_BRICKS)
                        && !s.is(Blocks.SMOOTH_STONE)) {
                        return "dirt";
                     }

                     return "stone";
                  }

                  return "wood";
               }

               return "sand";
            }
         }

         return "air";
      }
   }

   private static boolean over(WeaponFxAudio.Family f, String surface) {
      return f.surfaces() == null || f.surfaces().contains(surface) || !surface.equals("air") && f.surfaces().contains("ground");
   }

   static void play(VehicleAudioNetwork.Cue cue, double distance, Consumer<VehicleAudioClient.SpatialSound> play) {
      List<WeaponFxAudio.Family> list = families().getOrDefault(cue.kind(), List.of());
      String surface = null;
      double now = VehicleAudioClient.time();

      for (WeaponFxAudio.Family f : list) {
         if (!f.loop() && !f.tail()) {
            if (f.surfaces() != null) {
               if (surface == null) {
                  surface = surface(cue.position());
               }

               if (!over(f, surface)) {
                  continue;
               }
            }

            if (!f.layer().available()) {
               count("missing:" + f.layer().original());
            } else if (!(distance > f.layer().range()) && !(f.layer().gain(distance) < 0.002)) {
               count("played:" + f.layer().original());
               SourceTowAudio.Layer layer = f.layer();
               if (f.delay() > 0.0) {
                  if (DELAYED.size() < 64) {
                     DELAYED.add(new WeaponFxAudio.Delayed(now + f.delay(), () -> new VehicleAudioClient.SpatialSound(cue, layer), play));
                  }
               } else {
                  play.accept(new VehicleAudioClient.SpatialSound(cue, layer));
               }
            }
         }
      }

      if (cue.kind().name().startsWith("BLAST")) {
         arrived.accept(cue.kind(), distance);
      }
   }

   static VehicleAudioClient.SpatialSound[] voices(VehicleAudioNetwork.Cue cue) {
      return families()
         .getOrDefault(cue.kind(), List.of())
         .stream()
         .filter(f -> f.loop() && f.layer().available())
         .peek(f -> count("voice:" + f.layer().original()))
         .map(f -> VehicleAudioClient.SpatialSound.held(cue, f.layer()))
         .toArray(VehicleAudioClient.SpatialSound[]::new);
   }

   static void tails(VehicleAudioNetwork.Cue cue, double distance, Consumer<VehicleAudioClient.SpatialSound> play) {
      for (WeaponFxAudio.Family f : families().getOrDefault(cue.kind(), List.of())) {
         if (f.tail() && f.layer().available() && distance <= f.layer().range() && f.layer().gain(distance) >= 0.002) {
            count("played:" + f.layer().original());
            play.accept(new VehicleAudioClient.SpatialSound(cue, f.layer()));
         }
      }
   }

   static float pitch(VehicleAcoustics.Kind kind, float base, double speed, Vec3 at, Vec3 listener, Vec3 velocity) {
      if (kind != VehicleAcoustics.Kind.BOMB_WHISTLE) {
         return base;
      } else {
         double d = at.subtract(listener).length();
         double rise = 1.0 + 0.33 * Math.max(0.0, 1.0 - d / 400.0);
         double bySpeed = 0.88 + Math.min(0.25, speed / 800.0);
         double closing = d < 1.0 ? 0.0 : velocity.dot(listener.subtract(at)) / d;
         double doppler = 343.0 / (343.0 - Math.max(-160.0, Math.min(160.0, closing)));
         return (float)Math.max(0.5, Math.min(2.0, base * rise * bySpeed * (1.0 + (doppler - 1.0) * 0.33)));
      }
   }

   private static void count(String key) {
      if (COUNTED) {
         COUNTS.merge(key, 1L, Long::sum);
      }
   }

   public static Map<String, Long> diagnostics() {
      return Map.copyOf(COUNTS);
   }

   private record Delayed(double due, Supplier<VehicleAudioClient.SpatialSound> sound, Consumer<VehicleAudioClient.SpatialSound> play) {
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT}
   )
   public static final class Events {
      @SubscribeEvent
      public static void frame(RenderTickEvent event) {
         if (event.phase == Phase.START && !WeaponFxAudio.DELAYED.isEmpty()) {
            if (Minecraft.getInstance().level == null) {
               WeaponFxAudio.DELAYED.clear();
            } else {
               double now = VehicleAudioClient.time();
               WeaponFxAudio.DELAYED.removeIf(d -> {
                  if (now < d.due()) {
                     return false;
                  } else {
                     d.play().accept(d.sound().get());
                     return true;
                  }
               });
            }
         }
      }
   }

   record Family(SourceTowAudio.Layer layer, Set<String> surfaces, double delay, boolean loop, boolean tail) {
   }
}
