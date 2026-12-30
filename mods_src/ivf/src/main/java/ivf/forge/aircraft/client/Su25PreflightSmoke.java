package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.Su25Airframe;
import ivf.aircraft.preflight.BrakeChute;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.forge.aircraft.Su25Ejection;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Escape;
import ivf.forge.aircraft.preflight.ChuteEntity;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.preflight.PreflightItems;
import ivf.forge.aircraft.preflight.PreflightNetwork;
import ivf.forge.aircraft.preflight.PreflightState;
import ivf.forge.client.IvfClientEvents;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25PreflightSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.preflightSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static UUID second;
   private static boolean done;
   private static CompletableFuture<Void> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static volatile double y0;
   private static volatile String said;

   private Su25PreflightSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("preflight");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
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

   private static Su25Entity at(MinecraftServer s, UUID id) {
      return (Su25Entity)s.overworld().getEntity(id);
   }

   private static ServerPlayer player(MinecraftServer s) {
      return (ServerPlayer)s.getPlayerList().getPlayers().get(0);
   }

   private static void view(Vec3 eye, Vec3 at) {
      Su25Client.inspect = new Vec3[]{eye, at};
      wait = ticks + 12;
   }

   private static void look(String name, Vec3 eye, Vec3 at) {
      SCRIPT.add(mc -> view(eye, at));
      SCRIPT.add(mc -> capture(name, mc));
   }

   private static void capture(String name, Minecraft mc) {
      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(output().resolve(name + ".png"));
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
      } catch (IOException var7) {
         throw new RuntimeException(var7);
      }

      log("picture " + name + ".png");
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF PREFLIGHT SMOKE " + line);
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new IllegalStateException(what);
      }
   }

   private static String state(Su25Entity e) {
      PreflightState s = Preflight.state(e);
      Su25Airframe a = e.assembly().aircraft().airframe();
      return String.format(
         Locale.ROOT,
         "procedure %s covers %d (mask %x) su25 bits %x charge %.2f fuel mask %d engines L %s %.2f R %s %.2f destroyed L %s R %s chute %s",
         s.procedure,
         s.covers.count(),
         s.covers.mask(),
         s.su25.bits(),
         s.su25.charge(),
         s.fuelMask,
         a.engine(0).running(),
         a.engine(0).spool(),
         a.engine(1).running(),
         a.engine(1).spool(),
         a.engine(0).destroyed(),
         a.engine(1).destroyed(),
         s.chute.stage()
      );
   }

   private static void build() {
      SCRIPT.add(
         mc -> server(
            s -> {
               Su25Entity a = at(s, aircraft);
               Su25Entity b = at(s, second);
               log("A parked: " + state(a));
               log("B parked: " + state(b));
               PreflightState st = Preflight.state(a);
               check(
                  st.procedure && st.covers.intakePlugged(0) && st.covers.intakePlugged(1) && st.covers.pitotCovered() && st.covers.seatPinned(),
                  "the stand's covers are not in"
               );
               check(!Preflight.weaponsLive(a), "weapons live on the stand");
            }
         )
      );
      look("covers-front-left", new Vec3(5.0, 2.5, 9.0), new Vec3(0.0, 1.3, 3.0));
      look("covers-front-right", new Vec3(-5.0, 2.2, 8.0), new Vec3(0.0, 1.2, 3.0));
      look("covers-intake-close", new Vec3(2.2, 1.6, 4.2), new Vec3(1.1, 1.1, 2.3));
      look("covers-pitot-close", new Vec3(1.6, 1.3, 10.6), new Vec3(0.3, 0.7, 9.2));
      look("covers-seat-pin", new Vec3(-2.4, 2.9, 5.0), new Vec3(-0.45, 2.0, 3.3));
      look("covers-tail", new Vec3(4.0, 3.0, -14.0), new Vec3(0.0, 2.0, -9.5));
      SCRIPT.add(
         mc -> server(
            s -> {
               Su25Entity a = at(s, aircraft);
               ServerPlayer p = player(s);
               BodyState root = a.assembly().fuselagePose();
               Vec3 eye = root.worldPoint(new Vec3(1.2, 1.1, 4.2));
               Vec3 target = root.worldPoint(new Vec3(1.145, 1.08, 2.31));
               Vec3 d = target.subtract(eye);
               float yaw = (float)Math.toDegrees(Math.atan2(-d.x(), d.z()));
               float pitch = (float)(-Math.toDegrees(Math.atan2(d.y(), Math.hypot(d.x(), d.z()))));
               p.stopRiding();
               p.teleportTo(s.overworld(), eye.x(), eye.y() - p.getEyeHeight(), eye.z(), yaw, pitch);
               p.setYHeadRot(yaw);
               InteractionResult r = Preflight.interact(a, p);
               PreflightState st = Preflight.state(a);
               log(
                  "click on the left intake's plug: "
                     + r
                     + ", plug in "
                     + st.covers.intakePlugged(0)
                     + ", kit "
                     + p.getInventory().items.stream().filter(i -> i.is((Item)PreflightItems.KIT.get())).findFirst().map(i -> i.getTag()).orElse(null)
               );
               check(r == InteractionResult.CONSUME && !st.covers.intakePlugged(0), "the click did not take the plug off");
            }
         )
      );
      SCRIPT.add(mc -> server(s -> {
         Su25Entity a = at(s, aircraft);
         a.assembly().aircraft().rack().hang(3, Loadout.Slot.full(StoreCatalog.FAB_250));
      }));
      SCRIPT.add(mc -> wait = ticks + 10);
      SCRIPT.add(mc -> server(s -> {
         Su25Entity a = at(s, aircraft);
         log("FAB-250 on station 4: pin in " + Preflight.pinned(a, 3));
         check(Preflight.pinned(a, 3), "no pin on the loaded pylon");
      }));
      SCRIPT.add(mc -> server(s -> {
         Su25Entity a = at(s, aircraft);
         ServerPlayer p = player(s);
         p.teleportTo(a.getX(), a.getY() + 2.0, a.getZ());
         check(a.mount(p), "mount failed");
      }));
      SCRIPT.add(mc -> wait = ticks + 20);
      look("covers-pylon-pin", new Vec3(5.2, 1.2, 2.2), new Vec3(3.2, 0.9, -0.2));
      SCRIPT.add(mc -> server(s -> {
         Su25Entity a = at(s, aircraft);
         ServerPlayer p = player(s);
         Su25Ejection ej = Su25Escape.eject(a, p);
         log("ejection with the seat's pin in: " + (ej == null ? "held" : "FIRED"));
         check(ej == null && a.ejection() == 0, "the seat fired with its pin in");
      }));
      SCRIPT.add(mc -> server(s -> {
         Su25Entity b = at(s, second);
         Preflight.press(b, PreflightNetwork.Switch.BATTERY, 0);
         Preflight.press(b, PreflightNetwork.Switch.PUMPS, 0);
         said = Preflight.press(b, PreflightNetwork.Switch.ENGINE_RIGHT, 0);
         log("B right engine start with the plug in: " + said);
      }));
      SCRIPT.add(mc -> wait = ticks + 160);
      SCRIPT.add(mc -> server(s -> {
         Su25Entity b = at(s, second);
         log("B after the start: " + state(b) + ", damage flags " + Integer.toHexString(b.damageFlags()));
         check(b.assembly().aircraft().airframe().engine(1).destroyed(), "the plugged engine was not destroyed");
         check(!Preflight.state(b).covers.intakePlugged(1), "the plug is still in its intake");
      }));
      SCRIPT.add(mc -> view(new Vec3(17.0, 3.5, -14.0), new Vec3(23.0, 1.3, -6.0)));
      SCRIPT.add(mc -> capture("fod-engine-destroyed", mc));
      SCRIPT.add(mc -> server(s -> {
         Su25Entity a = at(s, aircraft);
         Preflight.removeAll(a, player(s));
         player(s).getInventory().setItem(0, new ItemStack((ItemLike)PreflightItems.KNEEBOARD.get()));
         log("A covers off: " + state(a));
      }));
      SCRIPT.add(mc -> {
         Su25Client.inspect = null;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.hideGui = false;
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> capture("cockpit-cold-checklist", mc));
      SCRIPT.add(mc -> server(s -> {
         said = Preflight.press(at(s, aircraft), PreflightNetwork.Switch.AUTOSTART, 0);
         log("autostart: " + said);
      }));
      SCRIPT.add(mc -> {
         since = ticks;
         wait = ticks + 400;
      });
      SCRIPT.add(mc -> capture("cockpit-autostart-20s", mc));
      SCRIPT.add(
         mc -> server(
            s -> {
               Su25Entity a = at(s, aircraft);
               PreflightState st = Preflight.state(a);
               if (st.su25.autostarting() && ticks - since < 2400) {
                  index--;
               } else {
                  log(String.format(Locale.ROOT, "autostart over after %.1f s: %s", (ticks - since) / 20.0, state(a)));
                  check(
                     a.assembly().aircraft().airframe().engine(0).running() && a.assembly().aircraft().airframe().engine(1).running(),
                     "the autostart did not start both engines"
                  );
               }
            }
         )
      );
      SCRIPT.add(mc -> wait = ticks + 10);
      SCRIPT.add(mc -> capture("cockpit-running-safe", mc));
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> capture("third-person-no-checklist", mc));
      SCRIPT.add(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
      SCRIPT.add(mc -> server(s -> {
         Su25Entity a = at(s, aircraft);
         log("weapons live with ГВ off: " + Preflight.weaponsLive(a));
         check(!Preflight.weaponsLive(a), "weapons live with the master off");
         Preflight.press(a, PreflightNetwork.Switch.MASTER, 0);
         log("ГВ on, on the wheels: weapons live " + Preflight.weaponsLive(a));
         check(!Preflight.weaponsLive(a), "weapons live on the wheels");
         Preflight.press(a, PreflightNetwork.Switch.MASTER, 0);
      }));
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         mc.options.hideGui = true;
         Su25Client.throttle = 1.0F;
         since = ticks;
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         Su25Entity e = live();
         double kmh = e.shown() == null ? 0.0 : e.shown().indicatedAirspeed() * 3.6;
         if (kmh < 190.0 && ticks - since < 1200) {
            index--;
            wait = ticks + 2;
         } else {
            Su25Client.throttle = 0.0F;
            log(String.format(Locale.ROOT, "run: %.0f km/h IAS after %.1f s", kmh, (ticks - since) / 20.0));
         }
      });
      SCRIPT.add(mc -> server(s -> {
         Su25Entity a = at(s, aircraft);
         y0 = a.groundSpeed();
         said = Preflight.chute(a);
         log(String.format(Locale.ROOT, "chute key at %.1f m/s ground: %s (on wheels %s)", y0, said, a.standsOnWheels()));
         check(Preflight.state(a).chute.stage() == BrakeChute.Stage.TOWED, "the chute did not come out");
      }));
      SCRIPT.add(mc -> wait = ticks + 20);
      look("chute-towed-behind", new Vec3(8.0, 6.0, -34.0), new Vec3(0.0, 2.5, -20.0));
      look("chute-towed-chase", new Vec3(-9.0, 10.0, -36.0), new Vec3(0.0, 2.0, -17.0));
      look("chute-towed-side", new Vec3(-17.0, 4.5, -19.0), new Vec3(0.0, 2.5, -18.0));
      SCRIPT.add(
         mc -> server(
            s -> {
               Su25Entity a = at(s, aircraft);
               log(
                  String.format(
                     Locale.ROOT,
                     "1 s later: %.1f m/s ground (from %.1f), chute %s, inflation %.2f, drag %.1f kN on the pilot's machine, %.1f kN on the server's",
                     a.groundSpeed(),
                     y0,
                     Preflight.state(a).chute.stage(),
                     Preflight.state(a).chute.inflation(),
                     Preflight.lastClientChuteForce / 1000.0,
                     Preflight.lastServerChuteForce / 1000.0
                  )
               );
            }
         )
      );
      SCRIPT.add(mc -> wait = ticks + 80);
      SCRIPT.add(mc -> server(s -> {
         Su25Entity a = at(s, aircraft);
         log(String.format(Locale.ROOT, "5 s after: %.1f m/s ground", a.groundSpeed()));
         check(a.groundSpeed() < y0 - 2.0, "no deceleration with the chute");
         said = Preflight.chute(a);
         log("chute key again: " + said);
         check(Preflight.state(a).chute.stage() == BrakeChute.Stage.EMPTY, "the chute was not cast off");
      }));
      SCRIPT.add(mc -> wait = ticks + 40);
      SCRIPT.add(mc -> server(s -> {
         ChuteEntity lying = null;

         for (Entity x : s.overworld().getAllEntities()) {
            if (x instanceof ChuteEntity c) {
               lying = c;
            }
         }

         check(lying != null, "no chute on the runway");
         log(String.format(Locale.ROOT, "chute on the runway at (%.1f, %.1f, %.1f)", lying.getX(), lying.getY(), lying.getZ()));
         y0 = lying.getId();
      }));
      SCRIPT.add(mc -> {
         Entity c = mc.level.getEntity((int)y0);
         Su25Entity e = live();
         BodyState root = e.assembly().binding().renderFrame(1.0).snapshot().bodies().get(e.assembly().fuselage().id());
         Vec3 local = root.rotation().conjugate().rotate(new Vec3(c.getX(), c.getY(), c.getZ()).subtract(root.position()));
         view(local.add(new Vec3(6.0, 5.0, -6.0)), local);
      });
      SCRIPT.add(mc -> capture("chute-on-runway", mc));
      SCRIPT.add(mc -> server(s -> {
         Su25Entity a = at(s, aircraft);
         ServerPlayer p = player(s);
         p.stopRiding();
         Entity c = s.overworld().getEntity((int)y0);
         InteractionResult r = c.interact(p, InteractionHand.MAIN_HAND);
         log("pick up: " + r + ", loose chute in hand " + p.getInventory().contains(new ItemStack((ItemLike)PreflightItems.CHUTE_LOOSE.get())));
         ItemStack loose = new ItemStack((ItemLike)PreflightItems.CHUTE_LOOSE.get());
         ItemStack packed = loose.getItem().finishUsingItem(loose, s.overworld(), p);
         log("packed: " + packed.getItem());
         check(packed.is((Item)PreflightItems.CHUTE_PACKED.get()), "not packed");
         p.setItemInHand(InteractionHand.MAIN_HAND, packed);
         BodyState root = a.assembly().fuselagePose();
         Vec3 eye = root.worldPoint(new Vec3(0.0, 2.3, -13.5));
         Vec3 target = root.worldPoint(BrakeChute.CONTAINER);
         Vec3 d = target.subtract(eye);
         float yaw = (float)Math.toDegrees(Math.atan2(-d.x(), d.z()));
         float pitch = (float)(-Math.toDegrees(Math.atan2(d.y(), Math.hypot(d.x(), d.z()))));
         p.teleportTo(s.overworld(), eye.x(), eye.y() - p.getEyeHeight(), eye.z(), yaw, pitch);
         p.setYHeadRot(yaw);
         InteractionResult back = Preflight.interact(a, p);
         log("packed chute on the tail cone: " + back + ", chute " + Preflight.state(a).chute.stage());
         check(Preflight.state(a).chute.stage() == BrakeChute.Stage.PACKED, "the chute is not back in its container");
      }));
      SCRIPT.add(
         mc -> {
            Su25Client.inspect = null;
            finish(
               "PASS: stands with plugs, covers, pins and streamers; a plug off by a click; a hung bomb's pin; the seat's pin held the handles; a plugged start destroyed the engine; the autostart; ГВ and weight on wheels; the brake chute out, towed, decelerating, cast off, lying, picked up, packed and put back",
               mc
            );
         }
      );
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

            if (ticks > 12000) {
               throw new IllegalStateException("preflight smoke timeout stage " + stage + " step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF preflight", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-preflight-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -4; x <= 4; x++) {
                     for (int z = -4; z <= 22; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  level.setDayTime(6000L);
                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);

                  for (int x = -12; x <= 12; x++) {
                     for (int z = -8; z <= 330; z++) {
                        level.setBlock(new BlockPos(x, y - 1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                     }
                  }

                  Su25Entity a = Su25Entity.spawn(level, 0.0, y, 8.0, 0.0F);
                  Su25Entity b = Su25Entity.spawn(level, 24.0, y, 8.0, 0.0F);
                  if (a != null && b != null) {
                     Preflight.parkFromItem(a);
                     Preflight.parkFromItem(b);
                     aircraft = a.getUUID();
                     second = b.getUUID();
                     ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
                     p.connection.teleport(0.0, y + 2, 8.0, 0.0F, 0.0F);
                     if (!a.mount(p)) {
                        throw new IllegalStateException("pilot mount failed");
                     }
                  } else {
                     throw new IllegalStateException("Su-25 spawn failed");
                  }
               });
               mc.options.hideGui = true;
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               Su25Client.gearDown = true;
               Su25Client.throttle = 0.0F;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 80 && live() != null) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && (action == null || action.isDone()) && index < SCRIPT.size()) {
               SCRIPT.get(index++).accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      Su25Client.inspect = null;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF PREFLIGHT SMOKE " + result);
      mc.stop();
   }
}
