package ivf.forge.aircraft.airfield.client;

import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Registry;
import ivf.forge.aircraft.airfield.AirfieldRegistry;
import ivf.forge.aircraft.airfield.PapiBlock;
import ivf.forge.aircraft.airfield.RunwayLightBlock;
import ivf.forge.aircraft.airfield.ThresholdBlock;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Registry;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.preflight.PreflightItems;
import ivf.forge.client.IvfClientEvents;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class AirfieldPlay {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.airfieldPlay");
   static final String WORLD = "ivf-airfield-play";
   private static final int LENGTH = 1000;
   private static final int HALF = 15;
   private static final int PAD = 30;
   private static final int TAXI_W = -52;
   private static final int TAXI_E = -40;
   private static final int APRON_W = -135;
   private static final int APRON_N = 420;
   private static final int APRON_S = 590;
   private static final int STAND_X = -100;
   private static final int[] STANDS = new int[]{560, 525, 480, 445};
   private static int stage;
   private static boolean fresh;
   private static int ground;
   private static final String[][] DIGITS = new String[][]{
      {"###", "#.#", "#.#", "#.#", "###"},
      {".#.", "##.", ".#.", ".#.", "###"},
      {"###", "..#", "###", "#..", "###"},
      {"###", "..#", "###", "..#", "###"},
      {"#.#", "#.#", "###", "..#", "..#"},
      {"###", "#..", "###", "..#", "###"},
      {"###", "#..", "###", "#.#", "###"},
      {"###", "..#", "..#", "..#", "..#"},
      {"###", "#.#", "###", "#.#", "###"},
      {"###", "#.#", "###", "..#", "###"}
   };

   private AirfieldPlay() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (ENABLED && stage < 2 && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (stage == 0 && mc.getOverlay() == null && mc.screen != null && IvfClientEvents.shader() != null) {
            stage = 1;
            if (mc.getLevelSource().levelExists("ivf-airfield-play")) {
               fresh = false;
               mc.createWorldOpenFlows().loadLevel(mc.screen, "ivf-airfield-play");
               return;
            }

            fresh = true;
            GameRules rules = new GameRules();
            ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
            ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
            ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
            LevelSettings settings = new LevelSettings(
               "IVF Аэродром", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
            );
            mc.createWorldOpenFlows()
               .createFreshLevel(
                  "ivf-airfield-play",
                  settings,
                  new WorldOptions(1816L, false, false),
                  r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
               );
         } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
            stage = 2;
            if (!fresh) {
               return;
            }

            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> {
               try {
                  build(server, id);
               } catch (RuntimeException var3x) {
                  var3x.printStackTrace();
               }
            });
         }
      }
   }

   private static void put(ServerLevel level, int x, int z, Block block) {
      level.setBlock(new BlockPos(x, ground - 1, z), block.defaultBlockState(), 2);
   }

   private static void fill(ServerLevel level, int x0, int x1, int z0, int z1, Block block) {
      for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
         for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
            put(level, x, z, block);
         }
      }
   }

   private static void end(ServerLevel level, int z0, int f, String designator) {
      Block w = Blocks.WHITE_CONCRETE;

      for (int a = 3; a <= 22; a++) {
         for (int s : new int[]{2, 3, 5, 6, 8, 9, 11, 12}) {
            put(level, s, z0 + f * a, w);
            put(level, -s, z0 + f * a, w);
         }
      }

      int scale = 3;
      int width = designator.length() * 3 * scale + (designator.length() - 1) * scale;

      for (int i = 0; i < designator.length(); i++) {
         String[] d = DIGITS[designator.charAt(i) - '0'];

         for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 3; col++) {
               if (d[row].charAt(col) == '#') {
                  for (int u = 0; u < scale; u++) {
                     for (int v = 0; v < scale; v++) {
                        int across = -width / 2 + i * 4 * scale + col * scale + u;
                        int along = 27 + (4 - row) * scale + v;
                        put(level, -f * across, z0 + f * along, w);
                     }
                  }
               }
            }
         }
      }

      for (int a = 68; a <= 82; a++) {
         for (int s = 4; s <= 7; s++) {
            put(level, s, z0 + f * a, w);
            put(level, -s, z0 + f * a, w);
         }
      }

      for (int a : new int[]{105, 135}) {
         for (int b = 0; b < 8; b++) {
            for (int s = 5; s <= 6; s++) {
               put(level, s, z0 + f * (a + b), w);
               put(level, -s, z0 + f * (a + b), w);
            }
         }
      }
   }

   private static void field(ServerLevel level) {
      for (int cx = -10; cx <= 3; cx++) {
         for (int cz = -4; cz <= 66; cz++) {
            level.getChunk(cx, cz);
         }
      }

      ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
      fill(level, -15, 15, -30, 1030, Blocks.GRAY_CONCRETE);
      fill(level, -52, -40, -24, 1024, Blocks.LIGHT_GRAY_CONCRETE);
      int[] links = new int[]{-18, 500, 1018};

      for (int z : links) {
         fill(level, -40, -16, z - 6, z + 6, Blocks.LIGHT_GRAY_CONCRETE);
      }

      fill(level, -135, -53, 420, 590, Blocks.LIGHT_GRAY_CONCRETE);

      for (int z = 0; z <= 1000; z++) {
         put(level, 14, z, Blocks.WHITE_CONCRETE);
         put(level, -14, z, Blocks.WHITE_CONCRETE);
      }

      for (int z = 50; z <= 950; z++) {
         if ((z - 50) % 20 < 12) {
            put(level, 0, z, Blocks.WHITE_CONCRETE);
         }
      }

      end(level, 0, 1, "18");
      end(level, 1000, -1, "36");
      Block y = Blocks.YELLOW_CONCRETE;
      int taxiC = -46;

      for (int zx = -24; zx <= 1024; zx++) {
         put(level, taxiC, zx, y);
      }

      for (int zx : links) {
         for (int x = taxiC; x <= -16; x++) {
            put(level, x, zx, y);
         }

         for (int dz = -6; dz <= 6; dz++) {
            put(level, -28, zx + dz, y);
            put(level, -27, zx + dz, y);
            if ((dz & 1) == 0) {
               put(level, -25, zx + dz, y);
               put(level, -24, zx + dz, y);
            }
         }
      }

      for (int zx : STANDS) {
         for (int x = -106; x < -52; x++) {
            put(level, x, zx, y);
         }

         for (int dzx = -3; dzx <= 3; dzx++) {
            put(level, -91, zx + dzx, y);
         }
      }

      level.setBlock(
         new BlockPos(0, ground, 0), (BlockState)((Block)AirfieldRegistry.THRESHOLD.get()).defaultBlockState().setValue(ThresholdBlock.FACING, Direction.SOUTH), 3
      );
      level.setBlock(
         new BlockPos(0, ground, 1000), (BlockState)((Block)AirfieldRegistry.THRESHOLD.get()).defaultBlockState().setValue(ThresholdBlock.FACING, Direction.NORTH), 3
      );

      for (int s = 7; s <= 13; s += 2) {
         for (int x : new int[]{s, -s}) {
            level.setBlock(
               new BlockPos(x, ground, -2),
               (BlockState)((Block)AirfieldRegistry.THRESHOLD_LIGHT.get()).defaultBlockState().setValue(RunwayLightBlock.Threshold.FACING, Direction.NORTH),
               3
            );
            level.setBlock(
               new BlockPos(x, ground, 1002),
               (BlockState)((Block)AirfieldRegistry.THRESHOLD_LIGHT.get()).defaultBlockState().setValue(RunwayLightBlock.Threshold.FACING, Direction.SOUTH),
               3
            );
         }
      }

      for (int zx = 15; zx < 1000; zx += 30) {
         for (int x : new int[]{-16, 16}) {
            if (x >= 0 || !nearLink(zx, links)) {
               level.setBlock(new BlockPos(x, ground, zx), ((Block)AirfieldRegistry.EDGE_LIGHT.get()).defaultBlockState(), 3);
            }
         }
      }

      int[] papi = new int[]{18, 21, 24, 27};

      for (int i = 0; i < 4; i++) {
         level.setBlock(
            new BlockPos(papi[i], ground, 75),
            (BlockState)((BlockState)((Block)AirfieldRegistry.PAPI.get()).defaultBlockState().setValue(PapiBlock.FACING, Direction.NORTH))
               .setValue(PapiBlock.SETTING, 3 - i),
            3
         );
         level.setBlock(
            new BlockPos(-papi[i], ground, 925),
            (BlockState)((BlockState)((Block)AirfieldRegistry.PAPI.get()).defaultBlockState().setValue(PapiBlock.FACING, Direction.SOUTH))
               .setValue(PapiBlock.SETTING, 3 - i),
            3
         );
      }

      level.setBlock(new BlockPos(32, ground, 110), ((Block)AirfieldRegistry.WINDSOCK.get()).defaultBlockState(), 3);
      level.setBlock(new BlockPos(-32, ground, 890), ((Block)AirfieldRegistry.WINDSOCK.get()).defaultBlockState(), 3);
   }

   private static boolean nearLink(int z, int[] links) {
      for (int l : links) {
         if (Math.abs(z - l) <= 8) {
            return true;
         }
      }

      return false;
   }

   private static void build(MinecraftServer server, UUID playerId) {
      ServerLevel level = server.overworld();
      level.setDayTime(1000L);
      field(level);
      Su25Entity su = Su25Entity.spawn(level, -99.5, ground, STANDS[0] + 0.5, -90.0F);
      if (su != null) {
         Preflight.parkFromItem(su);
      }

      F16Entity f16 = F16Entity.spawn(level, -99.5, ground, STANDS[1] + 0.5, -90.0F);
      if (f16 != null) {
         Preflight.parkFromItem(f16);
      }

      Su25Entity.spawn(level, -99.5, ground, STANDS[2] + 0.5, -90.0F);
      F16Entity.spawn(level, -99.5, ground, STANDS[3] + 0.5, -90.0F);
      level.setDefaultSpawnPos(new BlockPos(-78, ground, (STANDS[1] + STANDS[2]) / 2), 90.0F);
      ServerPlayer p = server.getPlayerList().getPlayer(playerId);
      if (p != null) {
         Inventory inv = p.getInventory();
         inv.clearContent();
         inv.setItem(0, new ItemStack((ItemLike)PreflightItems.KNEEBOARD.get()));
         inv.setItem(1, new ItemStack((ItemLike)Su25Registry.SU25_ITEM.get()));
         inv.setItem(2, new ItemStack((ItemLike)F16Registry.F16_ITEM.get()));
         inv.setItem(3, new ItemStack((ItemLike)AirfieldRegistry.WINDSOCK.get()));
         inv.setItem(4, new ItemStack((ItemLike)AirfieldRegistry.PAPI.get()));
         inv.setItem(5, new ItemStack((ItemLike)AirfieldRegistry.THRESHOLD.get()));
         inv.setItem(6, new ItemStack((ItemLike)AirfieldRegistry.EDGE_LIGHT.get()));
         inv.setItem(7, new ItemStack((ItemLike)AirfieldRegistry.THRESHOLD_LIGHT.get()));
         inv.selected = 0;
         p.teleportTo(level, -77.5, ground, (STANDS[1] + STANDS[2]) / 2 + 0.5, 90.0F, 10.0F);
         p.sendSystemMessage(
            Component.literal(
               "IVF Аэродром: полоса 18/36 (1000 м), рулёжка и стоянка. Слева направо: Су-25 холодный, F-16 холодный (заглушки, чехлы, чеки), Су-25 и F-16 готовые."
            )
         );
      }
   }
}
