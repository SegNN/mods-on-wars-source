package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.Kitted;
import ivf.humvee.HumveeSpec;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class KitClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.kitSmoke");
   private static final List<KitClientSmoke.Show> SHOWS = Stream.of(
         new KitClientSmoke.Show("sprutb:sprutb", List.of(), "sprut-plain", true),
         new KitClientSmoke.Show("sprutb:sprutb", List.of("box"), "sprut-sand-box", true, "sand", false),
         new KitClientSmoke.Show("sprutb:sprutb", List.of("foliage"), "sprut-digital-foliage", true, "digital", false),
         new KitClientSmoke.Show("tigr:gaz_tiger_m1", List.of(), "tigr-doors", true, "sand", true),
         new KitClientSmoke.Show("tigr:gaz_tiger_m", List.of(), "tigr-digital", true, "digital", false),
         new KitClientSmoke.Show("tigr:gaz_tiger_m1", List.of("armor", "box"), "tigr-snow-armor-box", true, "snow", false),
         new KitClientSmoke.Show("tigr:gaz_tiger_m1", List.of("kustar", "box", "armor", "foliage"), "tigr-all-doors", true, "camo", true),
         new KitClientSmoke.Show("humvee:m1167", List.of(), "humvee-plain", true),
         new KitClientSmoke.Show("humvee:m1114_m2", List.of(), "humvee-m1114-doors", true, "sand", true),
         new KitClientSmoke.Show("humvee:m1114_m2", List.of("kustar", "mangal", "armor"), "humvee-digital-kustar-mangal-armor", true, "digital", true),
         new KitClientSmoke.Show("humvee:m1167_mk19", List.of("foliage", "box"), "humvee-camo-foliage-box", true, "camo", true),
         new KitClientSmoke.Show("humvee:m1114_crows", List.of(), "humvee-crows-snow", true, "snow", false),
         new KitClientSmoke.Show("humvee:m1046_tow", List.of("armor"), "humvee-tow-armor", true, "sand_camo", false),
         new KitClientSmoke.Show("humvee:m1167_dshk", List.of("kustar"), "humvee-dshk-kustar", true, "green2", false),
         new KitClientSmoke.Show("tigr:gaz_tiger_m", List.of("kustar", "armor"), "tigr-kustar-armor", true),
         new KitClientSmoke.Show("tigr:gaz_tiger_m1", List.of("box", "foliage"), "tigr-box-foliage", true),
         new KitClientSmoke.Show("maxxpro:maxxpro", List.of(), "maxxpro-plain", true),
         new KitClientSmoke.Show("maxxpro:maxxpro_m2", List.of(), "maxxpro-doors", true, "sand", true),
         new KitClientSmoke.Show("maxxpro:maxxpro_m2", List.of("kustar", "mangal"), "maxxpro-digital-kustar-mangal", true, "digital", true),
         new KitClientSmoke.Show("maxxpro:maxxpro_dshk", List.of("armor", "box"), "maxxpro-camo-armor-box", true, "camo", true),
         new KitClientSmoke.Show("maxxpro:maxxpro_mk19", List.of("foliage"), "maxxpro-snow-foliage", true, "snow", false),
         new KitClientSmoke.Show("toyota:toyota", List.of(), "toyota-plain", true),
         new KitClientSmoke.Show("toyota:toyota", List.of("kustar", "box"), "toyota-sand-kustar-box", true, "sand", true),
         new KitClientSmoke.Show("toyota:toyota", List.of("slat", "mangal"), "toyota-digital-slat-mangal", true, "digital", false),
         new KitClientSmoke.Show("toyota:toyota", List.of("foliage"), "toyota-camo-foliage", true, "camo", true),
         new KitClientSmoke.Show("ural4320:ural4320", List.of(), "ural-plain", true),
         new KitClientSmoke.Show("ural4320:ural4320", List.of("kustar", "tent"), "ural-kustar-tent", true),
         new KitClientSmoke.Show("ural4320:ural4320", List.of("slat", "mangal", "box"), "ural-digital-slat-mangal-box", true, "digital", true),
         new KitClientSmoke.Show("ural4320:ural4320", List.of("foliage"), "ural-camo-foliage", true, "camo", false),
         new KitClientSmoke.Show("ural4320_s60:ural4320_s60", List.of(), "ural-s60-snow", true, "snow", false),
         new KitClientSmoke.Show("ural4320_s60:ural4320_s60", List.of("slat", "kustar", "box"), "ural-s60-sand-slat-kustar-box", true, "sand_camo", true),
         new KitClientSmoke.Show("bm21:bm21", List.of(), "grad-plain", true),
         new KitClientSmoke.Show("bm21:bm21", List.of("slat", "kustar", "box"), "grad-digital-slat-kustar-box", true, "digital", true),
         new KitClientSmoke.Show("bm21:bm21", List.of("foliage"), "grad-snow-foliage", true, "snow", false),
         new KitClientSmoke.Show("himars:himars", List.of(), "himars-plain", true),
         new KitClientSmoke.Show("himars:himars", List.of("slat", "mangal", "box"), "himars-digital-slat-mangal-box", true, "digital", true),
         new KitClientSmoke.Show("himars:himars", List.of("foliage"), "himars-snow-foliage", true, "snow", false),
         new KitClientSmoke.Show("scorpion:scorpion_ags", List.of(), "scorpion-plain", true),
         new KitClientSmoke.Show("scorpion:scorpion_kord", List.of("kustar", "mangal", "armor"), "scorpion-digital-kustar-mangal-armor", true, "digital", true),
         new KitClientSmoke.Show("scorpion:scorpion_ags", List.of("foliage", "box"), "scorpion-snow-foliage-box", true, "snow", false),
         new KitClientSmoke.Show("kamaz4350:kamaz4350", List.of(), "kamaz-plain", true),
         new KitClientSmoke.Show("kamaz4350:kamaz4350", List.of("tent"), "kamaz-snow-tent", true, "snow", false),
         new KitClientSmoke.Show("kamaz4350:kamaz4350", List.of("slat", "mangal", "armor"), "kamaz-digital-slat-mangal-armor", true, "digital", true),
         new KitClientSmoke.Show("kamaz4350:kamaz4350", List.of("foliage", "box"), "kamaz-camo-foliage-box", true, "camo", false),
         new KitClientSmoke.Show("brdm2:brdm2", List.of(), "brdm2-hatches", true, "green", true),
         new KitClientSmoke.Show("brdm2:brdm2", List.of("box", "mangal"), "brdm2-digital-box-mangal", true, "digital", false),
         new KitClientSmoke.Show("brdm2:brdm2", List.of("slat", "armor"), "brdm2-camo-slat-armor", true, "camo", false),
         new KitClientSmoke.Show("brdm2:brdm2", List.of("foliage"), "brdm2-snow-foliage", true, "snow", false),
         new KitClientSmoke.Show("btr80:btr80a", List.of(), "btr80a-doors", true, "sand_camo", true),
         new KitClientSmoke.Show("btr80:btr80up", List.of("slat", "mangal", "box"), "btr80-digital-slat-mangal-box", true, "digital", false),
         new KitClientSmoke.Show("btr80:btr80up", List.of("kustar", "armor"), "btr80-camo-rubber-armor", true, "camo", false),
         new KitClientSmoke.Show("btr80:btr80a", List.of("foliage"), "btr80a-snow-foliage", true, "snow", false),
         new KitClientSmoke.Show("btr80:btr80up", List.of("slat"), "btr80-slat", false),
         new KitClientSmoke.Show("bmp2:bmp2", List.of(), "bmp2-plain", true),
         new KitClientSmoke.Show("bmp2:bmp2", List.of("slat", "mangal"), "bmp2-digital-slat-mangal", true, "digital", false),
         new KitClientSmoke.Show("bmp2:bmp2", List.of("logs", "foliage", "box"), "bmp2-camo-logs-foliage-box", true, "camo", false),
         new KitClientSmoke.Show("bmp2:bmp2d", List.of(), "bmp2d-doors", true, "sand_camo", true),
         new KitClientSmoke.Show("bmp2:bmp2d", List.of("armor", "mangal"), "bmp2d-green2-armor-mangal", true, "green2", false),
         new KitClientSmoke.Show("bmp2:bmp2m", List.of(), "bmp2m-plain", true, "sand", false),
         new KitClientSmoke.Show("bmp2:bmp2m", List.of("slat", "armor"), "bmp2m-snow-slat-armor", true, "snow", false),
         new KitClientSmoke.Show("t72:t72a", List.of("logs", "snorkel", "muzzle_cover"), "t72a-logs-snorkel-cover", false),
         new KitClientSmoke.Show("t72:t72a", List.of(), "t72a-plain", true),
         new KitClientSmoke.Show("t72:t72a", List.of("slat", "cage_roof", "box"), "t72a-tricolor-slat-roofcage-box", true, "camo", false),
         new KitClientSmoke.Show("t72:t72a", List.of("foliage"), "t72a-foliage", false, "green2", false),
         new KitClientSmoke.Show("t72:t72av", List.of(), "t72av-doors", true, "sand_camo", true),
         new KitClientSmoke.Show("t72:t72av", List.of("slat", "cage_box"), "t72av-digital-slat-boxcage", true, "digital", false),
         new KitClientSmoke.Show("t72:t72av", List.of("foliage", "box"), "t72av-snow-foliage-box", true, "snow", false),
         new KitClientSmoke.Show("t72:t72av", List.of("logs", "box"), "t72av-logs-box", true),
         new KitClientSmoke.Show("t84:t84oplot", List.of(), "t84-doors", true, null, true),
         new KitClientSmoke.Show("t84:t84oplot", List.of("slat", "cage_roof", "box"), "t84-tricolor-slat-roofcage-box", true, "camo", false),
         new KitClientSmoke.Show("t84:t84oplot", List.of("logs", "foliage"), "t84-digital-logs-foliage", true, "digital", false),
         new KitClientSmoke.Show("t84:t84oplot", List.of("cage_box"), "t84-snow-boxcage", true, "snow", false),
         new KitClientSmoke.Show("t64:t64b", List.of(), "t64b-plain", true),
         new KitClientSmoke.Show("t64:t64b", List.of("slat", "cage_roof", "box"), "t64b-tricolor-slat-roofcage-box", true, "camo", false),
         new KitClientSmoke.Show("t64:t64bv", List.of(), "t64bv-doors", true, "sand_camo", true),
         new KitClientSmoke.Show("t64:t64bv", List.of("logs", "foliage"), "t64bv-digital-logs-foliage", true, "digital", false),
         new KitClientSmoke.Show("t64:t64bv", List.of("cage_box"), "t64bv-boxcage", true, "green2", false),
         new KitClientSmoke.Show("t64:t64bm2", List.of(), "t64bm2-plain", true, "sand", false),
         new KitClientSmoke.Show("t64:t64bm2", List.of("slat", "box"), "t64bm2-snow-slat-box", true, "snow", false),
         new KitClientSmoke.Show("bradley:m2a3", List.of(), "bradley-doors", true, null, true),
         new KitClientSmoke.Show("bradley:m2a3", List.of("kustar", "box"), "bradley-sand-kustar-box", true, "sand", false),
         new KitClientSmoke.Show("bradley:m2a3", List.of("armor", "mangal"), "bradley-digital-armor-mangal", true, "digital", false),
         new KitClientSmoke.Show("bradley:m2a3_brat", List.of(), "brat-doors", true, "sand_camo", true),
         new KitClientSmoke.Show("bradley:m2a3_brat", List.of("kustar", "mangal"), "brat-camo-kustar-mangal", true, "camo", false),
         new KitClientSmoke.Show("bradley:m2a3_brat", List.of("foliage", "box"), "brat-snow-foliage-box", true, "snow", false),
         new KitClientSmoke.Show("abrams:m1a2", List.of("cage_roof"), "abrams-roofcage", false),
         new KitClientSmoke.Show("abrams:m1a2", List.of("cage_box"), "abrams-boxcage", false),
         new KitClientSmoke.Show("abrams:m1a2", List.of(), "abrams-plain", true),
         new KitClientSmoke.Show("abrams:m1a2", List.of("slat", "armor"), "abrams-digital-slat-armor", true, "digital", false),
         new KitClientSmoke.Show("abrams:m1a2", List.of("foliage", "box"), "abrams-camo-foliage-stowage", true, "camo", false),
         new KitClientSmoke.Show("abrams:m1a2", List.of(), "abrams-snow", true, "snow", false),
         new KitClientSmoke.Show("leopard:leopard2a6", List.of(), "leopard-plain", true),
         new KitClientSmoke.Show("leopard:leopard2a6", List.of("kustar", "mangal"), "leopard-digital-slat-mangal", true, "digital", false),
         new KitClientSmoke.Show("leopard:leopard2a6", List.of("armor", "foliage", "box"), "leopard-camo-armor-foliage", true, "camo", false),
         new KitClientSmoke.Show("leopard:leopard2a6", List.of(), "leopard-snow", true, "snow", false),
         new KitClientSmoke.Show("t72:tos1a", List.of(), "tos1a-plain", true),
         new KitClientSmoke.Show("t72:tos1a", List.of("slat", "mangal"), "tos1a-digital-slat-mangal", true, "digital", false),
         new KitClientSmoke.Show("bmd4:bmd4m", List.of(), "bmd4m-plain", true),
         new KitClientSmoke.Show("bmd4:bmd4m", List.of("slat", "mangal"), "bmd4m-digital-slat-mangal", true, "digital", false),
         new KitClientSmoke.Show("bmd4:bmd4m", List.of("armor", "box"), "bmd4m-sand-armor-box", true, "sand", false),
         new KitClientSmoke.Show("bmd4:bmd4m", List.of("foliage"), "bmd4m-camo-foliage", true, "camo", false),
         new KitClientSmoke.Show("bmd4:bmd4m", List.of(), "bmd4m-snow-doors", true, "snow", true),
         new KitClientSmoke.Show("t72:tos1a", List.of("logs", "foliage"), "tos1a-camo-logs-foliage", true, "camo", false),
         new KitClientSmoke.Show("t72:tos1a", List.of(), "tos1a-snow", true, "snow", false),
         new KitClientSmoke.Show("varta:varta2", List.of(), "varta-plain", true),
         new KitClientSmoke.Show("varta:varta2_m2", List.of(), "varta-doors", true, "sand", true),
         new KitClientSmoke.Show("varta:varta2_m2", List.of("kustar", "mangal"), "varta-digital-kustar-mangal", true, "digital", true),
         new KitClientSmoke.Show("varta:varta2_dshk", List.of("armor", "box"), "varta-camo-armor-box", true, "camo", true),
         new KitClientSmoke.Show("varta:varta2_mk19", List.of("foliage"), "varta-snow-foliage", true, "snow", false),
         new KitClientSmoke.Show("pitbike:pitbike", List.of(), "pitbike-exhibit", true),
         new KitClientSmoke.Show("pitbike:pitbike", List.of(), "pitbike-black", true, "black", false),
         new KitClientSmoke.Show("pitbike:pitbike", List.of(), "pitbike-sand", false, "sand", false),
         new KitClientSmoke.Show("gazelle:gazelle", List.of(), "gazelle-orange-doors", true, null, true),
         new KitClientSmoke.Show("gazelle:gazelle", List.of("foliage"), "gazelle-blue-foliage", true, "yellow_blue", false),
         new KitClientSmoke.Show("uaz469:uaz469", List.of(), "uaz469-green-doors", true, null, true),
         new KitClientSmoke.Show("uaz469:uaz469", List.of("slat", "mangal"), "uaz469-camo-slat-mangal", true, "camo", true),
         new KitClientSmoke.Show("uaz469:uaz469", List.of("logs", "foliage"), "uaz469-digital-logs-foliage", true, "digital", false),
         new KitClientSmoke.Show("uaz469:uaz469", List.of("armor", "net"), "uaz469-snow-armor-net", true, "snow", true),
         new KitClientSmoke.Show("paz3205:paz3205", List.of(), "paz3205-yellow-doors", true, "yellow", true),
         new KitClientSmoke.Show("paz3205:paz3205", List.of("foliage"), "paz3205-army-foliage", true, "army", false),
         new KitClientSmoke.Show("landcruiser:landcruiser", List.of(), "landcruiser-black-doors", true, null, true),
         new KitClientSmoke.Show("landcruiser:landcruiser", List.of("box"), "landcruiser-tinted-box", true, "tinted", false),
         new KitClientSmoke.Show("landcruiser:landcruiser", List.of("foliage"), "landcruiser-camo-foliage", true, "camo", true),
         new KitClientSmoke.Show("scout:scout", List.of(), "scout-blue-doors", true, null, true),
         new KitClientSmoke.Show("scout:scout", List.of("box"), "scout-yellowwhite-box", true, "yellowwhite", false),
         new KitClientSmoke.Show("scout:scout", List.of("foliage"), "scout-camo-foliage", true, "camo", true),
         new KitClientSmoke.Show("vaz2107:vaz2107", List.of(), "vaz2107-gray-doors", true, null, true),
         new KitClientSmoke.Show("vaz2107:vaz2107", List.of("box"), "vaz2107-red-box", true, "red", false),
         new KitClientSmoke.Show("vaz2107:vaz2107", List.of("foliage"), "vaz2107-camo-foliage", true, "camo", true),
         new KitClientSmoke.Show("merc230:merc230", List.of(), "merc230-blue-doors", true, null, true),
         new KitClientSmoke.Show("merc230:merc230", List.of("box"), "merc230-police-box", true, "police", false),
         new KitClientSmoke.Show("merc230:merc230", List.of("foliage"), "merc230-snow-foliage", true, "snow", true),
         new KitClientSmoke.Show("fordmustang69:fordmustang69", List.of(), "mustang-red-doors", true, null, true),
         new KitClientSmoke.Show("fordmustang69:fordmustang69", List.of("box"), "mustang-police-box", true, "police", false),
         new KitClientSmoke.Show("fordmustang69:fordmustang69", List.of("foliage"), "mustang-bluestripe-foliage", true, "bluestripe", true),
         new KitClientSmoke.Show("quad:quad", List.of(), "quad-green", true, "green", false),
         new KitClientSmoke.Show("quad:quad", List.of(), "quad-camo", true, "camo", false),
         new KitClientSmoke.Show("uaz452:uaz452", List.of(), "uaz452-green-doors", true, null, true),
         new KitClientSmoke.Show("uaz452:uaz452", List.of("slat", "mangal"), "uaz452-camo-slat-mangal", true, "camo", true),
         new KitClientSmoke.Show("uaz452:uaz452", List.of("logs", "foliage"), "uaz452-digital-logs-foliage", true, "digital", false),
         new KitClientSmoke.Show("uaz452:uaz452", List.of("armor", "net"), "uaz452-snow-armor-net", true, "snow", true),
         new KitClientSmoke.Show("suburban:suburban", List.of(), "suburban-black-doors", true, null, true),
         new KitClientSmoke.Show("suburban:suburban", List.of("box"), "suburban-snow-box", true, "snow", false),
         new KitClientSmoke.Show("suburban:suburban", List.of("foliage"), "suburban-camo-foliage", true, "camo", true),
         new KitClientSmoke.Show("quad:quad", List.of(), "quad-exhibit", false)
      )
      .filter(s -> Arrays.stream(System.getProperty("ivf.kitOnly", "").split(",", -1)).anyMatch(s.model()::startsWith))
      .toList();
   private static final double SPACING = 18.0;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int ground;
   private static int index;
   private static boolean done;
   private static boolean rearShot;
   private static String pending;
   private static final List<UUID> spawned = new ArrayList<>();
   private static CompletableFuture<Void> action;
   private static final List<String> notes = new ArrayList<>();

   private KitClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.kitReport"));
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static ServerPlayer player(MinecraftServer s) {
      return s.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
   }

   private static void next(int s) {
      stage = s;
      since = ticks;
      System.out.println("IVF KITS stage=" + s + " index=" + index);
   }

   private static Entity client(UUID id) {
      for (Entity e : Minecraft.getInstance().level.entitiesForRendering()) {
         if (e.getUUID().equals(id)) {
            return e;
         }
      }

      return null;
   }

   private static void look(MinecraftServer s, UUID id, double distance, boolean rear) {
      ServerPlayer p = player(s);
      Entity v = s.overworld().getEntity(id);
      if (!rear && !SHOWS.get(index).open()) {
         IvfFleetApi.setDisplayMode(v, true);
      }

      double x = v.getX() + (rear ? -1 : 1) * distance * 0.7;
      double z = v.getZ() + (rear ? -1 : 1) * distance * 0.7;
      double y = ground + distance * 0.3 + 1.0;
      p.getAbilities().flying = true;
      p.onUpdateAbilities();
      p.teleportTo(s.overworld(), x, y, z, 0.0F, 0.0F);
      double dx = v.getX() - x;
      double dz = v.getZ() - z;
      double dy = v.getY() + 1.2 - (y + 1.62);
      p.setYRot((float)Math.toDegrees(Math.atan2(-dx, dz)));
      p.setXRot((float)(-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))));
      p.connection.teleport(x, y, z, p.getYRot(), p.getXRot());
   }

   private static double distance(int i) {
      return 2.5 + 1.05 * IvfFleetApi.size(SHOWS.get(i).model())[2];
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 12000 || stage > 0 && ticks - since > 1200) {
               throw new IllegalStateException("Kit smoke timeout, stage " + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(8);
               mc.options.simulationDistance().set(8);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.hideGui = true;
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF kits acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-kits-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(5454L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();
                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "gamerule doWeatherCycle false");
                  player(s).getAbilities().flying = true;
                  player(s).onUpdateAbilities();

                  for (int i = 0; i < SHOWS.size(); i++) {
                     KitClientSmoke.Show show = SHOWS.get(i);
                     int chunkX = (int)Math.floor(i * 18.0 / 16.0);

                     for (int x = chunkX - 1; x <= chunkX + 1; x++) {
                        for (int z = -1; z <= 2; z++) {
                           level.getChunk(x, z);
                        }
                     }

                     Entity e = IvfFleetApi.spawn(level, show.model(), show.paint(), show.kits(), i * 18.0 + 0.5, ground, 8.5, 0.0F, null);
                     if (e == null) {
                        throw new IllegalStateException("No room for " + show.model());
                     }

                     spawned.add(e.getUUID());
                     if (show.open() && e instanceof HumveeEntity h) {
                        for (HumveeSpec.Panel panel : h.variant().panels()) {
                           h.rig().setDoor(panel.mesh(), true);
                        }
                     }

                     if (!IvfFleetApi.kitIds(e).equals(new LinkedHashSet<>(show.kits()))) {
                        throw new IllegalStateException(show.model() + " kits " + IvfFleetApi.kitIds(e) + " not " + show.kits());
                     }
                  }
               });
               next(2);
            } else if (stage == 2 && action.isDone()) {
               index = 0;
               rearShot = false;
               server(s -> look(s, spawned.get(index), distance(index), false));
               next(3);
            } else if (stage == 3 && action.isDone() && ticks - since > 70) {
               KitClientSmoke.Show show = SHOWS.get(index);
               if (!(client(spawned.get(index)) instanceof Kitted k)) {
                  throw new IllegalStateException("The client does not see " + show.model());
               }

               if (k.kits().size() != show.kits().size()) {
                  throw new IllegalStateException(show.model() + ": the client has the kits " + k.kits() + " not " + show.kits());
               }

               notes.add(show.name() + ": client kits " + k.kits());
               pending = show.name() + (rearShot ? "-rear" : "");
               next(4);
            } else if (stage == 4 && pending == null) {
               KitClientSmoke.Show showx = SHOWS.get(index);
               if (showx.rear() && !rearShot) {
                  rearShot = true;
                  server(s -> look(s, spawned.get(index), distance(index), true));
                  next(3);
               } else if (index + 1 < SHOWS.size()) {
                  index++;
                  rearShot = false;
                  server(s -> look(s, spawned.get(index), distance(index), false));
                  next(3);
               } else {
                  finish("PASS", mc);
               }
            }
         } catch (Throwable var5) {
            var5.printStackTrace();
            finish("FAIL: " + var5 + " stage=" + stage, mc);
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done && pending != null && event.phase == Phase.END) {
         try {
            Files.createDirectories(output());
            NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

            try {
               image.writeToFile(output().resolve(pending + ".png"));
            } catch (Throwable var5) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var4) {
                     var5.addSuppressed(var4);
                  }
               }

               throw var5;
            }

            if (image != null) {
               image.close();
            }

            notes.add("shot: " + pending);
            pending = null;
         } catch (Exception var6) {
            finish("FAIL: " + var6, Minecraft.getInstance());
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
         Files.write(output().resolve("notes.txt"), notes);
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF KITS " + result);
      notes.forEach(n -> System.out.println("IVF KITS " + n));
      mc.stop();
   }

   private record Show(String model, List<String> kits, String name, boolean rear, String paint, boolean open) {
      Show(String model, List<String> kits, String name, boolean rear) {
         this(model, kits, name, rear, null, false);
      }
   }
}
