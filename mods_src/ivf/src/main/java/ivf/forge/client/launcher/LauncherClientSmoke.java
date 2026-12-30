package ivf.forge.client.launcher;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.CameraShakeClient;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.RiderKnockdownClient;
import ivf.forge.launcher.LauncherItem;
import ivf.forge.launcher.LauncherNetwork;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.launcher.LauncherSpec;
import ivf.forge.launcher.Zu23Entity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.RiderKnockdown;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.humvee.GlassWindows;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.InputEvent.MouseButton.Pre;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class LauncherClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.launcherSmoke");
   private static final boolean SIGHTS = Boolean.getBoolean("ivf.launcherSights");
   private static final boolean JAVELIN_HUD = "1".equals(System.getenv("IVF_JAVELIN_HUD_SMOKE"));
   private static final boolean R183 = Boolean.getBoolean("ivf.launcher183");
   private static UUID heli;
   private static float swayFrom;
   private static float healthBefore;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> notes = new ArrayList<>();
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static int ground;
   private static boolean done;
   private static String pending;
   private static UUID target;
   private static UUID far;
   private static UUID side;
   private static UUID rightSide;
   private static UUID quarter;
   private static UUID merc;
   private static volatile String glass = "?";
   private static CompletableFuture<Void> action;
   private static long frameStart;
   private static final Map<String, List<Double>> FRAME_MS = new TreeMap<>();
   private static long hudBefore;
   private static UUID tracked;

   private LauncherClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.launcherReport"));
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static ServerPlayer player(MinecraftServer s) {
      return s.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
   }

   private static void step(int delay, Consumer<Minecraft> body) {
      SCRIPT.add(mc -> {
         body.accept(mc);
         wait = ticks + delay;
      });
   }

   private static void shot(String name) {
      pending = name;
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new IllegalStateException(what);
      } else {
         notes.add("ok: " + what);
      }
   }

   private static void lookAt(Minecraft mc, Vec3 point) {
      Vec3 d = point.subtract(mc.player.getEyePosition());
      mc.player.setYRot((float)(-Math.toDegrees(Math.atan2(d.x, d.z))));
      mc.player.setXRot((float)(-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)))));
      mc.player.setYHeadRot(mc.player.getYRot());
   }

   private static void hold(LauncherSpec spec) {
      server(s -> {
         ServerPlayer p = player(s);
         p.getInventory().selected = 0;
         p.getInventory().setItem(0, LauncherItem.loadedStack(LauncherRegistry.launcher(spec)));
         p.getInventory().setItem(1, new ItemStack(LauncherRegistry.launcher(LauncherSpec.RPG26)));
         p.getInventory().setItem(2, new ItemStack(LauncherRegistry.launcher(LauncherSpec.STINGER)));
         p.getInventory().setItem(3, new ItemStack(LauncherRegistry.ammo(LauncherSpec.Ammo.PG29V), 3));
         p.getInventory().setItem(4, new ItemStack((ItemLike)LauncherRegistry.ZU23.get()));
      });
   }

   private static void fire() {
      Minecraft mc = Minecraft.getInstance();
      MinecraftForge.EVENT_BUS.post(new Pre(0, 1, 0));
   }

   private static HumveeEntity humvee(Minecraft mc, UUID id) {
      for (Entity e : mc.level.entitiesForRendering()) {
         if (e instanceof HumveeEntity h && h.getUUID().equals(id)) {
            return h;
         }
      }

      return null;
   }

   private static void sights() {
      step(80, mc -> server(s -> player(s).getInventory().setItem(0, ItemStack.EMPTY)));
      step(4, mc -> server(s -> {
         ArmorStand stand = new ArmorStand(s.overworld(), -3.2, ground, 2.3);
         stand.setInvisible(true);
         stand.setNoGravity(true);
         stand.setYRot(-90.0F);
         stand.setYHeadRot(-90.0F);
         s.overworld().addFreshEntity(stand);
         side = stand.getUUID();
         ArmorStand right = new ArmorStand(s.overworld(), 3.2, ground, 2.3);
         right.setInvisible(true);
         right.setNoGravity(true);
         right.setYRot(90.0F);
         right.setYHeadRot(90.0F);
         s.overworld().addFreshEntity(right);
         rightSide = right.getUUID();
         ArmorStand front = new ArmorStand(s.overworld(), -2.4, ground, 5.0);
         front.setInvisible(true);
         front.setNoGravity(true);
         front.setYRot(-141.34F);
         front.setYHeadRot(-141.34F);
         front.setXRot(8.0F);
         s.overworld().addFreshEntity(front);
         quarter = front.getUUID();
      }));

      for (LauncherSpec spec : LauncherSpec.values()) {
         String models = System.getenv("IVF_LAUNCHER_MODELS");
         if (models == null || Arrays.asList(models.split(",")).contains(spec.id)) {
            step(20, mc -> hold(spec));
            step(10, mc -> {
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               lookAt(mc, humvee(mc, target).getBoundingBox().getCenter());
               if (spec.guidance == LauncherSpec.Guidance.AIR) {
                  mc.player.setXRot(-20.0F);
               }
            });
            step(1, mc -> mc.options.keyUse.setDown(true));
            step(2, mc -> shot("raise-1-" + spec.id));
            step(2, mc -> shot("raise-3-" + spec.id));
            step(9, mc -> {});
            step(3, mc -> {
               check(mc.player.isUsingItem(), spec.id + " shouldered");
               shot("s-" + spec.id);
            });
            step(3, mc -> mc.options.keyUse.setDown(false));
            step(8, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            step(3, mc -> shot("hold-" + spec.id));
            step(8, mc -> mc.options.keyUse.setDown(true));
            step(3, mc -> shot("shoulder-" + spec.id));
            step(5, mc -> {
               mc.options.setCameraType(CameraType.FIRST_PERSON);

               for (Entity e : mc.level.entitiesForRendering()) {
                  if (e.getUUID().equals(side)) {
                     mc.setCameraEntity(e);
                  }
               }
            });
            step(3, mc -> shot("side-" + spec.id));
            step(4, mc -> {
               for (Entity e : mc.level.entitiesForRendering()) {
                  if (e.getUUID().equals(rightSide)) {
                     mc.setCameraEntity(e);
                  }
               }
            });
            step(3, mc -> shot("right-side-" + spec.id));
            step(4, mc -> {
               for (Entity e : mc.level.entitiesForRendering()) {
                  if (e.getUUID().equals(quarter)) {
                     mc.setCameraEntity(e);
                  }
               }
            });
            step(3, mc -> shot("quarter-" + spec.id));
            step(5, mc -> {
               mc.player.setYRot(35.0F);
               mc.player.setYHeadRot(35.0F);
               mc.player.setXRot(-35.0F);
            });
            step(3, mc -> shot("turn-up-" + spec.id));
            step(5, mc -> {
               mc.player.setYRot(-35.0F);
               mc.player.setYHeadRot(-35.0F);
               mc.player.setXRot(35.0F);
            });
            step(3, mc -> shot("turn-down-" + spec.id));
            step(3, mc -> lookAt(mc, humvee(mc, target).getBoundingBox().getCenter()));
            step(3, mc -> mc.setCameraEntity(mc.player));
            step(3, mc -> mc.options.keyUse.setDown(false));
         }
      }

      step(5, mc -> server(s -> player(s).setMainArm(HumanoidArm.LEFT)));

      for (LauncherSpec spec : new LauncherSpec[]{LauncherSpec.RPG29, LauncherSpec.IGLA_S, LauncherSpec.STINGER, LauncherSpec.JAVELIN}) {
         step(20, mc -> hold(spec));
         step(10, mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.keyUse.setDown(true);
         });
         step(3, mc -> shot("left-" + spec.id));
         step(5, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
         step(3, mc -> shot("left-hold-" + spec.id));
         step(3, mc -> mc.options.keyUse.setDown(false));
      }

      step(5, mc -> server(s -> player(s).setMainArm(HumanoidArm.RIGHT)));
      step(20, mc -> hold(LauncherSpec.RPG29));
      step(10, mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         lookAt(mc, humvee(mc, target).getBoundingBox().getCenter());
      });
      step(14, mc -> mc.options.keyUse.setDown(true));
      step(1, mc -> fire());
      step(1, mc -> shot("k-rpg29-01"));
      step(1, mc -> shot("k-rpg29-02"));
      step(3, mc -> shot("k-rpg29-05"));
      step(4, mc -> shot("k-rpg29-09"));
      step(5, mc -> shot("k-rpg29-14"));
      step(20, mc -> {
         check(mc.player.isUsingItem(), "the RPG-29 stays shouldered after its shot");
         shot("k-rpg29-34");
      });
      step(2, mc -> mc.options.keyUse.setDown(false));
      step(20, mc -> hold(LauncherSpec.JAVELIN));
      step(10, mc -> lookAt(mc, humvee(mc, far).getBoundingBox().getCenter()));
      step(16, mc -> mc.options.keyUse.setDown(true));
      step(4, mc -> shot("s-javelin-seeking"));
      step(60, mc -> {});
      step(2, mc -> shot("s-javelin-locked"));
      step(2, mc -> KeyMapping.click(LauncherClient.RELOAD.getKey()));
      step(3, mc -> {
         check(LauncherClient.javelinMode == 1, "R switched the Javelin to the direct mode");
         shot("s-javelin-direct");
      });
      step(2, mc -> fire());
      step(4, mc -> shot("k-javelin-04"));
      step(14, mc -> {
         mc.options.keyUse.setDown(false);
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         mc.player.setXRot(-10.0F);
      });
      step(2, mc -> shot("javelin-direct-flight"));
      step(20, mc -> shot("javelin-direct-after"));
      step(5, mc -> {
         LauncherClient.javelinMode = 0;
         finish("PASS", mc);
      });
   }

   private static void hudState(String state, String screenshot) {
      check(JavelinHud.frames > hudBefore && state.equals(JavelinHud.lastState), "Javelin HUD " + state + " (" + JavelinHud.lastState + ")");
      hudBefore = JavelinHud.frames;
      shot(screenshot);
   }

   private static void javelinHud() {
      step(20, mc -> hold(LauncherSpec.JAVELIN));
      step(10, mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.player.setYRot(90.0F);
         mc.player.setYHeadRot(90.0F);
         mc.player.setXRot(0.0F);
      });
      step(3, mc -> {
         check(JavelinHud.frames == 0L, "no Javelin HUD at the hip");
         shot("00-hip");
      });
      step(12, mc -> mc.options.keyUse.setDown(true));
      step(3, mc -> hudState("SEARCH", "01-search"));
      step(8, mc -> lookAt(mc, humvee(mc, far).getBoundingBox().getCenter()));
      step(2, mc -> {
         hudState("TRACK", "02-track");
         check(JavelinHud.lastTargetBox, "tracking box projects onto the target");
      });
      step(60, mc -> {});
      step(3, mc -> {
         hudState("LOCK", "03-lock-top");
         check("TOP".equals(JavelinHud.lastMode), "TOP attack shown");
      });
      step(5, mc -> KeyMapping.click(LauncherClient.RELOAD.getKey()));
      step(3, mc -> {
         hudState("LOCK", "04-lock-direct");
         check("DIR".equals(JavelinHud.lastMode), "R changes the HUD to DIR");
      });
      step(8, mc -> {
         mc.player.setYRot(90.0F);
         mc.player.setYHeadRot(90.0F);
         mc.player.setXRot(0.0F);
      });
      step(3, mc -> {
         hudState("SEARCH", "05-target-lost");
         check(!JavelinHud.lastTargetBox, "lost target removes its tracking box");
      });
      step(8, mc -> {
         mc.options.guiScale().set(1);
         mc.resizeDisplay();
      });
      step(3, mc -> hudState("SEARCH", "06-gui-scale-1"));
      step(8, mc -> {
         mc.options.guiScale().set(3);
         mc.resizeDisplay();
      });
      step(3, mc -> hudState("SEARCH", "07-gui-scale-3"));
      step(8, mc -> {
         mc.options.guiScale().set(2);
         GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1024, 768);
      });
      step(3, mc -> hudState("SEARCH", "08-window-4-3"));
      step(8, mc -> GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1920, 1080));
      step(3, mc -> hudState("SEARCH", "09-window-1080"));
      step(8, mc -> GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1280, 720));
      step(12, mc -> server(s -> {
         ServerPlayer p = player(s);
         LauncherItem.load(p.getMainHandItem(), null);
         p.getInventory().setChanged();
      }));
      step(3, mc -> hudState("EMPTY", "10-empty"));
      step(12, mc -> server(s -> {
         ServerPlayer p = player(s);
         LauncherItem.load(p.getMainHandItem(), LauncherSpec.Ammo.JAVELIN);
         p.getMainHandItem().getOrCreateTag().putLong("Next", s.overworld().getGameTime() + 100L);
         p.getInventory().setChanged();
      }));
      step(3, mc -> hudState("RELOAD", "11-reload"));
      step(6, mc -> {
         hudBefore = JavelinHud.frames;
         mc.options.hideGui = true;
      });
      step(3, mc -> {
         check(JavelinHud.frames == hudBefore, "F1 hides the Javelin HUD");
         shot("12-f1-hidden");
      });
      step(3, mc -> mc.options.hideGui = false);
      step(6, mc -> {
         hudBefore = JavelinHud.frames;
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      });
      step(3, mc -> {
         check(JavelinHud.frames == hudBefore, "no Javelin HUD in third person");
         shot("13-third-person");
         mc.options.keyUse.setDown(false);
         mc.options.keyAttack.setDown(false);
      });
      step(20, mc -> hold(LauncherSpec.RPG29));
      step(10, mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.keyUse.setDown(true);
         hudBefore = JavelinHud.frames;
      });
      step(3, mc -> {
         check(JavelinHud.frames == hudBefore, "RPG-29 stays without the Javelin overlay");
         shot("14-rpg29-no-hud");
         mc.options.keyUse.setDown(false);
      });
      step(20, mc -> hold(LauncherSpec.JAVELIN));
      step(8, mc -> server(s -> player(s).setMainArm(HumanoidArm.LEFT)));
      step(8, mc -> {
         lookAt(mc, humvee(mc, far).getBoundingBox().getCenter());
         mc.options.keyUse.setDown(true);
      });
      step(8, mc -> hudBefore = JavelinHud.frames);
      step(3, mc -> {
         check(JavelinHud.frames > hudBefore && JavelinHud.lastTargetBox, "Javelin HUD also tracks for left-handed players");
         shot("15-left-handed");
      });
      step(4, mc -> {
         mc.options.keyAttack.setDown(false);
         LauncherClient.javelinMode = 0;
         finish("PASS", mc);
      });
   }

   private static void scroll(Minecraft mc, int notches) {
      for (int i = 0; i < Math.abs(notches); i++) {
         MinecraftForge.EVENT_BUS.post(new MouseScrollingEvent(notches > 0 ? 1.0 : -1.0, false, false, false, 0.0, 0.0));
      }
   }

   private static Entity entity(Minecraft mc, UUID id) {
      for (Entity e : mc.level.entitiesForRendering()) {
         if (e.getUUID().equals(id)) {
            return e;
         }
      }

      return null;
   }

   private static void r183() {
      step(10, mc -> hold(LauncherSpec.RPG29));
      step(1, mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         lookAt(mc, humvee(mc, target).getBoundingBox().getCenter());
      });
      step(1, mc -> mc.options.keyUse.setDown(true));
      step(2, mc -> shot("r183-01-raise-1"));
      step(8, mc -> shot("r183-02-raise-3"));
      step(30, mc -> swayFrom = mc.player.getYRot());
      step(3, mc -> {
         check(Math.abs(mc.player.getYRot() - swayFrom) > 0.005F, "the aim sways by itself (" + (mc.player.getYRot() - swayFrom) + ")");
         scroll(mc, 1);
      });
      step(2, mc -> {
         check(LauncherClient.pgoRange == 300, "the wheel marks 300 m (" + LauncherClient.pgoRange + ")");
         check(LauncherHud.last.contains("wind"), "the wind's plate (" + LauncherHud.last + ")");
         shot("r183-03-pgo-300");
      });
      step(10, mc -> mc.options.keySprint.setDown(true));
      step(70, mc -> {
         check(LauncherClient.holding, "the breath is held");
         shot("r183-04-pgo-breath");
      });
      step(2, mc -> check(LauncherClient.winded > 0, "out of breath after 3 s"));
      step(10, mc -> {
         mc.options.keySprint.setDown(false);
         mc.options.keyUse.setDown(false);
      });
      step(20, mc -> server(s -> {
         ServerPlayer p = player(s);
         p.teleportTo(s.overworld(), 0.5, ground, 2.5, 0.0F, 0.0F);

         for (int x = -2; x <= 2; x++) {
            for (int y = 0; y <= 2; y++) {
               s.overworld().setBlockAndUpdate(new BlockPos(x, ground + y, 0), Blocks.STONE.defaultBlockState());
            }
         }

         p.setGameMode(GameType.SURVIVAL);
         p.setHealth(p.getMaxHealth());
         s.setDifficulty(Difficulty.NORMAL, true);
      }));
      step(10, mc -> hold(LauncherSpec.AT4));
      step(12, mc -> {
         lookAt(mc, humvee(mc, target).getBoundingBox().getCenter());
         mc.options.keyUse.setDown(true);
      });
      step(1, mc -> {
         check(LauncherClient.cone == 1, "the cone sees the wall behind (" + LauncherClient.cone + ")");
         shot("r183-05-at4-wall");
         healthBefore = mc.player.getHealth();
      });
      step(14, mc -> fire());
      step(5, mc -> {
         check(mc.player.getHealth() < healthBefore, "the jet off the wall hurt the shooter (" + healthBefore + " -> " + mc.player.getHealth() + ")");
         shot("r183-06-at4-after");
         mc.options.keyUse.setDown(false);
      });
      step(40, mc -> server(s -> {
         ServerPlayer p = player(s);
         p.setGameMode(GameType.CREATIVE);
         p.setHealth(p.getMaxHealth());
         s.setDifficulty(Difficulty.PEACEFUL, true);

         for (int x = -2; x <= 2; x++) {
            for (int y = 0; y <= 2; y++) {
               s.overworld().setBlockAndUpdate(new BlockPos(x, ground + y, 0), Blocks.AIR.defaultBlockState());
            }
         }

         Mi8Entity h = Mi8Entity.spawn(s.overworld(), 25.0, ground, 85.0, 0.0F);
         if (h == null) {
            throw new IllegalStateException("Mi-8 spawn");
         } else {
            heli = h.getUUID();
         }
      }));
      step(10, mc -> hold(LauncherSpec.IGLA_S));
      step(12, mc -> {
         lookAt(mc, entity(mc, heli).getBoundingBox().getCenter());
         mc.options.keyUse.setDown(true);
      });
      step(36, mc -> {
         check(LauncherClient.candidate() != null, "the seeker hears the Mi-8");
         shot("r183-07-igla-signal");
      });
      step(1, mc -> {
         check(LauncherClient.locked(LauncherSpec.IGLA_S), "the Igla locks the Mi-8");
         shot("r183-08-igla-lock");
      });
      step(6, mc -> {
         LauncherClient.flareBreaks = 1.0F;
         server(s -> ((Mi8Entity)s.overworld().getEntity(heli)).weapons().dropFlares(2));
      });
      step(2, mc -> {
         check(LauncherClient.flareBlink > 0 && LauncherClient.candidate() == null, "the flares broke the lock (blink " + LauncherClient.flareBlink + ")");
         shot("r183-09-igla-flares");
         LauncherClient.flareBreaks = 0.7F;
      });
      step(40, mc -> server(s -> {
         ServerPlayer p = player(s);
         LauncherItem.setBattery(p.getMainHandItem(), 0);
         p.getInventory().setItem(5, new ItemStack((ItemLike)LauncherRegistry.SEEKER_BATTERY.get()));
         p.getInventory().setChanged();
      }));
      step(2, mc -> {
         check(LauncherItem.battery(mc.player.getMainHandItem()) == 0 && LauncherClient.candidate() == null, "a dead battery blinds the seeker");
         shot("r183-10-igla-battery");
      });
      step(10, mc -> LauncherNetwork.CHANNEL.sendToServer(new LauncherNetwork.Reload()));
      step(
         20,
         mc -> {
            check(
               LauncherItem.battery(mc.player.getMainHandItem()) >= LauncherSpec.IGLA_S.batteryTicks() - 40,
               "R put a new battery in (" + LauncherItem.battery(mc.player.getMainHandItem()) + ")"
            );
            mc.options.keyUse.setDown(false);
         }
      );
      step(10, mc -> hold(LauncherSpec.JAVELIN));
      step(12, mc -> {
         lookAt(mc, humvee(mc, far).getBoundingBox().getCenter());
         mc.options.keyUse.setDown(true);
      });
      step(8, mc -> {
         check(LauncherClient.seeking && LauncherClient.candidate() != null, "the seeker works by itself at the eye");
         shot("r183-12-clu-seek");
      });
      step(60, mc -> {
         check(LauncherClient.locked(LauncherSpec.JAVELIN), "LOCK by itself");
         shot("r183-13-clu-lock");
         scroll(mc, 3);
      });
      step(
         14,
         mc -> {
            check(
               LauncherClient.cluPower > 9.0 && LauncherClient.locked(LauncherSpec.JAVELIN),
               "the wheel brings the CLU closer (" + LauncherClient.cluPower + ")"
            );
            shot("r183-14-clu-close");
         }
      );
      step(2, mc -> fire());
      step(30, mc -> {
         check(!LauncherItem.ready(mc.player.getMainHandItem()), "the Javelin fired on the left button");
         shot("r183-15-clu-launch");
      });
      step(5, mc -> {
         shot("r183-16-javelin-flight");
         mc.options.keyUse.setDown(false);
      });
      step(5, mc -> finish("PASS", mc));
   }

   private static void build() {
      for (boolean left : new boolean[]{false, true}) {
         PoseStack pose = new PoseStack();
         pose.scale(-1.0F, -1.0F, 1.0F);
         pose.scale(left ? -1.05F : 1.05F, -1.05F, -1.05F);
         Vector3f top = new Vector3f(0.0F, 1.0F, 0.0F).mul(LauncherItemRenderer.normalMatrix(pose.last())).normalize();
         check(top.isFinite() && top.y > 0.999F, "top-face lighting points up, left=" + left);
      }

      if (JAVELIN_HUD) {
         javelinHud();
      } else if (R183) {
         r183();
      } else if (SIGHTS) {
         sights();
      } else {
         step(20, mc -> hold(LauncherSpec.RPG29));
         step(10, mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            lookAt(mc, humvee(mc, target).getBoundingBox().getCenter());
         });
         step(5, mc -> {
            check(mc.player.getMainHandItem().getItem() instanceof LauncherItem, "the RPG-29 in the hand");
            shot("01-rpg29-hip");
         });
         step(14, mc -> mc.options.keyUse.setDown(true));
         step(3, mc -> {
            check(mc.player.isUsingItem(), "the RPG-29 is shouldered");
            shot("02-rpg29-aim");
         });
         step(1, mc -> fire());
         step(1, mc -> shot("03-rpg29-launch"));
         step(2, mc -> shot("04-rpg29-flight"));
         step(30, mc -> {
            mc.options.keyUse.setDown(false);
            shot("05-rpg29-after");
         });
         step(10, mc -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.options.keyUse.setDown(true);
         });
         step(14, mc -> shot("06-rpg29-third-person-front"));
         step(10, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
         step(5, mc -> {
            shot("07-rpg29-third-person-back");
            mc.options.keyUse.setDown(false);
         });
         step(20, mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            hold(LauncherSpec.JAVELIN);
         });
         step(10, mc -> lookAt(mc, humvee(mc, far).getBoundingBox().getCenter()));
         step(16, mc -> mc.options.keyUse.setDown(true));
         step(4, mc -> shot("08-javelin-seeking"));
         step(60, mc -> {});
         step(2, mc -> shot("09-javelin-locked"));
         step(2, mc -> fire());
         step(25, mc -> {
            mc.options.keyUse.setDown(false);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.player.setXRot(-25.0F);
         });
         step(2, mc -> shot("10-javelin-climb"));
         step(60, mc -> shot("11-javelin-after"));
         step(20, mc -> server(s -> {
            ServerPlayer p = player(s);
            ServerLevel level = s.overworld();
            Zu23Entity gun = new Zu23Entity((EntityType<? extends Zu23Entity>)LauncherRegistry.ZU23_ENTITY.get(), level);
            gun.setPos(p.getX() + 3.0, ground, p.getZ());
            gun.place(0.0F, ItemStack.EMPTY);
            gun.setAmmo(100);
            level.addFreshEntity(gun);
            p.startRiding(gun, true);
         }));
         step(30, mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setYRot(0.0F);
            mc.player.setXRot(-20.0F);
         });
         step(10, mc -> {
            check(mc.player.getVehicle() instanceof Zu23Entity, "on the ZU-23's seat");
            shot("12-zu23-seat");
         });
         step(6, mc -> mc.options.keyAttack.setDown(true));
         step(1, mc -> shot("13-zu23-firing"));
         step(6, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
         step(2, mc -> shot("14-zu23-firing-back"));
         step(10, mc -> {
            mc.options.keyAttack.setDown(false);
            Zu23Entity gun = (Zu23Entity)mc.player.getVehicle();
            check(gun.shots() > 4 && gun.ammo() < 100, "the ZU-23 fired (" + gun.shots() + " shots)");
            check(CameraShakeClient.level() > 0.001, "ZU-23 shots drive the shared camera impulse");
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         step(5, mc -> shot("15-zu23-front"));
         step(10, mc -> server(s -> {
            ServerPlayer p = player(s);
            p.stopRiding();
            p.teleportTo(s.overworld(), 0.0, ground, 2.0, 0.0F, 0.0F);
            ArmorStand stand = new ArmorStand(s.overworld(), -3.2, ground, 2.3);
            stand.setInvisible(true);
            stand.setNoGravity(true);
            stand.setYRot(-90.0F);
            stand.setYHeadRot(-90.0F);
            s.overworld().addFreshEntity(stand);
            side = stand.getUUID();
         }));
         step(20, mc -> hold(LauncherSpec.RPG29));
         step(10, mc -> {
            mc.player.setYRot(0.0F);
            mc.player.setXRot(0.0F);

            for (Entity e : mc.level.entitiesForRendering()) {
               if (e.getUUID().equals(side)) {
                  mc.setCameraEntity(e);
               }
            }

            check(mc.getCameraEntity() != mc.player, "the camera on the side stand");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         });
         step(4, mc -> shot("16-rpg29-side-hip"));
         step(14, mc -> mc.options.keyUse.setDown(true));
         step(3, mc -> shot("17-rpg29-side-aim"));
         step(4, mc -> {
            mc.options.keyUse.setDown(false);
            mc.setCameraEntity(mc.player);
         });
         step(20, mc -> hold(LauncherSpec.IGLA_S));
         step(10, mc -> {
            mc.player.setXRot(-25.0F);
            mc.options.keyUse.setDown(true);
         });
         step(16, mc -> shot("18-igla-aim"));
         step(4, mc -> mc.options.keyUse.setDown(false));
         step(10, mc -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            RiderKnockdown.clientStart.accept(new RiderKnockdown.Start(mc.player.getId(), 100, false));
         });
         step(
            20,
            mc -> {
               check(RiderKnockdownClient.selfDown(), "knocked down");
               RiderKnockdown.clientEnd
                  .accept(new RiderKnockdown.End(mc.player.getId(), mc.player.getX(), mc.player.getY(), mc.player.getZ(), false));
            }
         );
         step(5, mc -> {
            check(!RiderKnockdownClient.selfDown(), "the knockdown is over");
            check(mc.options.getCameraType() == CameraType.FIRST_PERSON, "got up in the first person (" + mc.options.getCameraType() + ")");
         });
         step(10, mc -> server(s -> {
            ServerPlayer p = player(s);
            ServerLevel level = s.overworld();
            HumveeEntity car = HumveeEntity.spawn(level, 6.0, ground + 0.4, 4.0, 0.0F, HumveeVariant.MERC230, HumveeLivery.GREEN);
            if (car == null) {
               throw new IllegalStateException("Mercedes spawn");
            } else {
               merc = car.getUUID();
            }
         }));
         step(60, mc -> server(s -> {
            HumveeEntity car = (HumveeEntity)s.overworld().getEntity(merc);
            if (!car.mount(player(s), 0)) {
               throw new IllegalStateException("Mercedes driver seat");
            }
         }));
         step(30, mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setXRot(5.0F);
         });
         step(4, mc -> shot("19-merc-windscreen"));
         step(4, mc -> server(s -> {
            HumveeEntity car = (HumveeEntity)s.overworld().getEntity(merc);

            for (GlassWindows.Window w : GlassWindows.of(car.variant())) {
               if (w.side() == 2) {
                  car.damageState().glass().shatter(w.index());
               }
            }

            glass = "server out=" + Integer.toHexString(car.damageState().glass().outMask());
         }));
         step(40, mc -> shot("20-merc-windscreen-broken"));
         step(
            5,
            mc -> check(
               humvee(mc, merc).damageState().glass().outMask() != 0,
               "the client knows the windscreen is broken ("
                  + glass
                  + ", client "
                  + Integer.toHexString(humvee(mc, merc).damageState().glass().outMask())
                  + ")"
            )
         );
         step(5, mc -> server(s -> {
            ServerPlayer p = player(s);
            p.stopRiding();
            Bmp2Entity bmp = Bmp2Entity.spawn(s.overworld(), 0.0, ground + 1.2, 52.0, 0.0F);
            if (bmp == null) {
               throw new IllegalStateException("BMP-2 spawn");
            } else {
               tracked = bmp.getUUID();
               p.teleportTo(s.overworld(), 9.0, ground, 52.0, 90.0F, 10.0F);
            }
         }));
         step(60, mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            lookAt(mc, new Vec3(0.0, ground + 1, 52.0));
         });
         step(5, mc -> shot("21-bmp2-track-on"));
         step(2, mc -> server(s -> {
            Bmp2Entity bmp = (Bmp2Entity)s.overworld().getEntity(tracked);
            bmp.damageModule(TrackedBallistics.Module.LEFT_TRACK, 1.0E7);
         }));
         step(20, mc -> {
            lookAt(mc, new Vec3(0.0, ground + 1, 50.0));
            shot("22-bmp2-track-thrown");
         });
         step(5, mc -> check(mc.level.getEntity(trackedId(mc)) instanceof Bmp2Entity b && (b.damageMask() & 1) != 0, "the client knows the left track is off"));
         step(5, mc -> finish("PASS", mc));
      }
   }

   private static int trackedId(Minecraft mc) {
      for (Entity e : mc.level.entitiesForRendering()) {
         if (e.getUUID().equals(tracked)) {
            return e.getId();
         }
      }

      return -1;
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

            if (ticks > 9000) {
               throw new IllegalStateException("launcher smoke timeout, step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.guiScale().set(2);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.resizeDisplay();
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF launcher acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-launcher-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -4; x <= 4; x++) {
                     for (int z = -2; z <= 6; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  HumveeEntity h = HumveeEntity.spawn(level, 0.0, ground + 0.4, 30.0, 90.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
                  if (h == null) {
                     throw new IllegalStateException("Humvee spawn");
                  } else {
                     target = h.getUUID();
                     HumveeEntity f = HumveeEntity.spawn(level, -20.0, ground + 0.4, 70.0, 90.0F, HumveeVariant.M1114, HumveeLivery.SAND);
                     if (f == null) {
                        throw new IllegalStateException("far Humvee spawn");
                     } else {
                        far = f.getUUID();
                        player(s).teleportTo(level, 0.0, ground, 2.0, 0.0F, 0.0F);
                     }
                  }
               });
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 80 && humvee(mc, target) != null && humvee(mc, far) != null) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && pending == null && (action == null || action.isDone()) && index < SCRIPT.size()) {
               SCRIPT.get(index++).accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done) {
         if (event.phase == Phase.START) {
            frameStart = System.nanoTime();
         } else {
            Minecraft mc = Minecraft.getInstance();
            if (stage == 3 && mc.player != null && mc.screen == null && frameStart != 0L) {
               String key = mc.getCameraEntity() != mc.player || !mc.options.getCameraType().isFirstPerson()
                  ? "observer"
                  : (mc.player.getMainHandItem().getItem() instanceof LauncherItem ? (LauncherClient.aim(1.0F) > 0.99F ? "aimed" : "carried") : "empty");
               List<Double> samples = FRAME_MS.computeIfAbsent(key, k -> new ArrayList<>());
               if (samples.size() < 10000) {
                  samples.add((System.nanoTime() - frameStart) * 1.0E-6);
               }
            }

            if (pending != null) {
               try {
                  Files.createDirectories(output());
                  NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

                  try {
                     image.writeToFile(output().resolve(pending + ".png"));
                  } catch (Throwable var6) {
                     if (image != null) {
                        try {
                           image.close();
                        } catch (Throwable var5) {
                           var6.addSuppressed(var5);
                        }
                     }

                     throw var6;
                  }

                  if (image != null) {
                     image.close();
                  }

                  notes.add("shot: " + pending);
                  pending = null;
               } catch (Exception var7) {
                  finish("FAIL: " + var7, Minecraft.getInstance());
               }
            }
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      mc.options.keyUse.setDown(false);
      mc.options.keyAttack.setDown(false);

      try {
         Files.createDirectories(output());

         for (Entry<String, List<Double>> entry : FRAME_MS.entrySet()) {
            double[] sorted = entry.getValue().stream().mapToDouble(Double::doubleValue).sorted().toArray();
            notes.add(
               String.format(
                  Locale.ROOT,
                  "render %s: n=%d median=%.3f ms p95=%.3f ms",
                  entry.getKey(),
                  sorted.length,
                  sorted[sorted.length / 2],
                  sorted[Math.min(sorted.length - 1, (int)(sorted.length * 0.95))]
               )
            );
         }

         Files.writeString(output().resolve("result.txt"), result + "\n");
         Files.write(output().resolve("notes.txt"), notes);
      } catch (Exception var5) {
         throw new RuntimeException(var5);
      }

      System.out.println("IVF LAUNCHER " + result);
      mc.stop();
   }
}
