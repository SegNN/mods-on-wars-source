package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.frame.client.CockpitKeyGuard;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.light.LightClientSetup;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWKeyCallback;
import org.lwjgl.glfw.GLFWScrollCallback;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class CockpitKeysSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.cockpitKeysSmoke");
   private static final String FAKE_CATEGORY = "key.categories.fakemod";
   private static KeyMapping FAKE;
   private static KeyMapping FAKE_EVENT;
   private static KeyMapping FAKE_HOOKED;
   private static KeyMapping FAKE_VOICE;
   private static KeyMapping FAKE_OTHER_TYPE;
   private static int polled;
   private static int clicks;
   private static int events;
   private static int hooked;
   private static int voice;
   private static int polledVoice;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static boolean done;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static final int[] SNAP = new int[6];

   private CockpitKeysSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-cockpit");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static <T> T onServer(Function<MinecraftServer, T> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      return CompletableFuture.<T>supplyAsync(() -> job.apply(s), s).join();
   }

   private static Su25Entity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Su25Entity s && s.getUUID().equals(aircraft)) {
               return s;
            }
         }

         return null;
      }
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF COCKPIT KEYS " + line);
   }

   private static void check(boolean ok, String what) {
      log((ok ? "ok   " : "FAIL ") + what);
      if (!ok) {
         throw new IllegalStateException("cockpit keys: " + what);
      }
   }

   private static void key(int key, int action) {
      long window = Minecraft.getInstance().getWindow().getWindow();
      GLFWKeyCallback callback = GLFW.glfwSetKeyCallback(window, null);
      GLFW.glfwSetKeyCallback(window, callback);
      callback.invoke(window, key, GLFW.glfwGetKeyScancode(key), action, 0);
   }

   private static void wheel(double delta) {
      long window = Minecraft.getInstance().getWindow().getWindow();
      GLFWScrollCallback callback = GLFW.glfwSetScrollCallback(window, null);
      GLFW.glfwSetScrollCallback(window, callback);
      callback.invoke(window, 0.0, delta);
   }

   private static void tap(int key, Runnable whileHeld) {
      SCRIPT.add(mc -> {
         key(key, 1);
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> {
         if (whileHeld != null) {
            whileHeld.run();
         }

         key(key, 0);
         wait = ticks + 3;
      });
   }

   private static void step(Consumer<Minecraft> s) {
      SCRIPT.add(s);
   }

   private static int slot() {
      return Minecraft.getInstance().player.getInventory().selected;
   }

   private static ItemStack serverStack(int slot) {
      UUID uuid = Minecraft.getInstance().player.getUUID();
      return onServer(s -> s.getPlayerList().getPlayer(uuid).getInventory().getItem(slot).copy());
   }

   private static ItemStack serverOffhand() {
      UUID uuid = Minecraft.getInstance().player.getUUID();
      return onServer(s -> s.getPlayerList().getPlayer(uuid).getOffhandItem().copy());
   }

   private static void give() {
      UUID uuid = Minecraft.getInstance().player.getUUID();
      server(s -> {
         ServerPlayer p = s.getPlayerList().getPlayer(uuid);
         p.getInventory().clearContent();
         p.getInventory().setItem(0, new ItemStack(Items.STICK, 9));
         p.getInventory().selected = 0;
         p.containerMenu.broadcastFullState();
      });
      Minecraft.getInstance().player.getInventory().selected = 0;
      wait = ticks + 8;
   }

   private static void snapshot() {
      SNAP[0] = polled;
      SNAP[1] = clicks;
      SNAP[2] = events;
      SNAP[3] = hooked;
      SNAP[4] = voice;
      SNAP[5] = polledVoice;
   }

   private static boolean screen(Minecraft mc, Class<?> type) {
      return type == null ? mc.screen == null : type.isInstance(mc.screen);
   }

   private static void build() {
      step(mc -> give());
      tap(69, () -> check(screen(Minecraft.getInstance(), InventoryScreen.class), "on foot: E opens the inventory"));
      tap(256, () -> check(screen(Minecraft.getInstance(), null), "on foot: Escape closes it"));
      tap(81, null);
      step(mc -> {
         check(serverStack(0).getCount() == 8, "on foot: Q drops one stick (9 -> " + serverStack(0).getCount() + ")");
         give();
      });
      tap(70, null);
      step(mc -> {
         check(serverOffhand().getCount() == 9 && serverStack(0).isEmpty(), "on foot: F swaps hands");
         give();
      });
      tap(51, null);
      step(mc -> {
         check(slot() == 2, "on foot: 3 selects slot 3 (slot index " + slot() + ")");
         mc.player.getInventory().selected = 0;
         wheel(-1.0);
         wait = ticks + 4;
      });
      step(mc -> {
         check(slot() == 1, "on foot: the wheel changes the slot (slot index " + slot() + ")");
         mc.player.getInventory().selected = 0;
      });
      tap(325, null);
      tap(327, null);
      tap(326, null);
      tap(329, null);
      step(mc -> {
         check(polled > 0 && clicks > 0 && events > 0, "on foot: the fake mod key fires by poll " + polled + ", click " + clicks + " and event " + events);
         check(hooked > 0 && voice > 0, "on foot: the other fake keys fire");
      });
      step(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> {
            if (!((Su25Entity)s.overworld().getEntity(aircraft)).mount(s.getPlayerList().getPlayer(uuid))) {
               throw new IllegalStateException("mount");
            }
         });
         wait = ticks + 20;
      });
      step(mc -> {
         check(live() != null && mc.player.getVehicle() == live(), "seated in the Su-25");
         check(CockpitKeyGuard.seated() == live(), "the guard is on");
         check(Su25Client.piloted() == live(), "he is the pilot");
         snapshot();
         give();
      });
      tap(69, () -> check(screen(Minecraft.getInstance(), null), "seated: E opens nothing"));
      tap(81, null);
      step(mc -> check(serverStack(0).getCount() == 9, "seated: Q drops nothing (" + serverStack(0).getCount() + ")"));
      tap(70, null);
      step(mc -> check(serverOffhand().isEmpty() && serverStack(0).getCount() == 9, "seated: F swaps nothing"));
      tap(51, null);
      step(mc -> {
         check(slot() == 0, "seated: 3 does not change the slot (" + slot() + ")");
         wheel(-1.0);
         wait = ticks + 4;
      });
      step(mc -> check(slot() == 0, "seated: the wheel does not change the slot (" + slot() + ")"));
      tap(341, () -> check(!Minecraft.getInstance().options.keySprint.isDown(), "seated: sprint is not held down"));
      tap(76, () -> {});
      tap(80, () -> {});
      step(mc -> check(screen(mc, null), "seated: advancements and social interactions open nothing"));
      tap(325, () -> check(!FAKE.isDown(), "seated: the fake mod key reads up while held"));
      tap(328, () -> check(!FAKE_OTHER_TYPE.isDown() && !FAKE_OTHER_TYPE.consumeClick(), "seated: another IVF type's key reads up and has no click"));
      tap(76, () -> check(!LightClientSetup.LIGHTS.isDown(), "seated: L, the cars' lights key, reads up (an IVF key of another vehicle is held)"));
      tap(327, null);
      step(
         mc -> check(
            polled == SNAP[0] && clicks == SNAP[1] && events == SNAP[2],
            "seated: the fake mod key fired nothing (poll " + (polled - SNAP[0]) + ", click " + (clicks - SNAP[1]) + ", event " + (events - SNAP[2]) + ")"
         )
      );
      tap(326, null);
      tap(329, null);
      step(
         mc -> {
            check(hooked > SNAP[3], "seated: the key the hook lets through fires (" + (hooked - SNAP[3]) + ")");
            check(
               voice > SNAP[4] && polledVoice > SNAP[5],
               "seated: the voice chat key fires by event " + (voice - SNAP[4]) + " and poll " + (polledVoice - SNAP[5])
            );
         }
      );
      tap(84, null);
      step(mc -> check(screen(mc, ChatScreen.class), "seated: T opens the chat"));
      tap(256, null);
      step(mc -> {
         check(screen(mc, null), "seated: Escape closes the chat");
         SNAP[0] = mc.options.getCameraType().ordinal();
      });
      tap(294, null);
      step(mc -> check(mc.options.getCameraType().ordinal() != SNAP[0], "seated: F5 changes the perspective (" + mc.options.getCameraType() + ")"));
      tap(294, null);
      tap(294, null);
      step(mc -> {
         check(mc.options.getCameraType().ordinal() == SNAP[0], "seated: F5 back to " + mc.options.getCameraType());
         SNAP[1] = Su25Client.gearDown ? 1 : 0;
      });
      tap(78, null);
      step(mc -> check((Su25Client.gearDown ? 1 : 0) != SNAP[1], "seated: N works the Su-25's gear (gear down " + Su25Client.gearDown + ")"));
      tap(78, null);
      step(mc -> check((Su25Client.gearDown ? 1 : 0) == SNAP[1], "seated: N again"));
      step(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> s.getPlayerList().getPlayer(uuid).stopRiding());
         wait = ticks + 10;
      });
      step(mc -> {
         check(mc.player.getVehicle() == null && CockpitKeyGuard.seated() == null, "on foot again: the guard is off");
         snapshot();
      });
      tap(69, () -> check(screen(Minecraft.getInstance(), InventoryScreen.class), "on foot again: E opens the inventory"));
      tap(256, null);
      tap(325, null);
      step(mc -> check(screen(mc, null) && polled > SNAP[0] && clicks > SNAP[1], "on foot again: the fake mod key fires by poll and click"));
      step(
         mc -> finish(
            "PASS: the cockpit holds E, Q, F, 3, the wheel, sprint, advancements, social and a fake mod's key (poll, click, key event); T, F5, N, the voice key and the hooked key work; all back on foot",
            mc
         )
      );
   }

   @SubscribeEvent
   public static void keyEvent(Key event) {
      if (ENABLED && event.getAction() == 1) {
         if (FAKE_EVENT.matches(event.getKey(), event.getScanCode())) {
            events++;
         }

         if (FAKE_HOOKED.matches(event.getKey(), event.getScanCode())) {
            hooked++;
         }

         if (FAKE_VOICE.matches(event.getKey(), event.getScanCode())) {
            voice++;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void poll(ClientTickEvent event) {
      if (ENABLED && event.phase == Phase.START) {
         if (FAKE.isDown()) {
            polled++;
         }

         if (FAKE_VOICE.isDown()) {
            polledVoice++;
         }

         while (FAKE.consumeClick()) {
            clicks++;
         }
      }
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

            if (ticks > 6000) {
               throw new IllegalStateException("cockpit keys smoke timeout stage " + stage + " step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF cockpit keys", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-cockpit-keys-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -2; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  Su25Entity vehicle = Su25Entity.spawn(level, 0.0, y, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("Su-25 spawn failed");
                  } else {
                     aircraft = vehicle.getUUID();
                  }
               });
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 80 && live() != null) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && (action == null || action.isDone())) {
               if (index >= SCRIPT.size()) {
                  return;
               }

               Consumer<Minecraft> step = SCRIPT.get(index++);
               step.accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;

      try {
         Files.createDirectories(output());
         LOG.add(result);
         Files.writeString(output().resolve("cockpit-keys-result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF COCKPIT KEYS " + result);
      mc.stop();
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class Setup {
      @SubscribeEvent
      static void keys(RegisterKeyMappingsEvent event) {
         if (CockpitKeysSmoke.ENABLED) {
            CockpitKeysSmoke.FAKE = new KeyMapping("key.fakemod.fire", Type.KEYSYM, 325, "key.categories.fakemod");
            CockpitKeysSmoke.FAKE_EVENT = new KeyMapping("key.fakemod.reload", Type.KEYSYM, 327, "key.categories.fakemod");
            CockpitKeysSmoke.FAKE_HOOKED = new KeyMapping("key.fakemod.hooked", Type.KEYSYM, 326, "key.categories.fakemod");
            CockpitKeysSmoke.FAKE_VOICE = new KeyMapping("key.push_to_talk", Type.KEYSYM, 329, "key.categories.voicechat");
            CockpitKeysSmoke.FAKE_OTHER_TYPE = new KeyMapping("key.ivf_othertype.action", Type.KEYSYM, 328, "key.categories.ivf_othertype");
            event.register(CockpitKeysSmoke.FAKE);
            event.register(CockpitKeysSmoke.FAKE_EVENT);
            event.register(CockpitKeysSmoke.FAKE_HOOKED);
            event.register(CockpitKeysSmoke.FAKE_VOICE);
            event.register(CockpitKeysSmoke.FAKE_OTHER_TYPE);
         }
      }

      @SubscribeEvent
      static void setup(FMLClientSetupEvent event) {
         if (CockpitKeysSmoke.ENABLED) {
            event.enqueueWork(() -> CockpitKeyGuard.register(Su25Entity.class, new CockpitKeyGuard.Exceptions() {
               @Override
               public boolean allows(KeyMapping key) {
                  return key == CockpitKeysSmoke.FAKE_HOOKED;
               }
            }));
         }
      }
   }
}
