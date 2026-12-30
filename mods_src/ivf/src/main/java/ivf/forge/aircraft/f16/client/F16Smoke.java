package ivf.forge.aircraft.f16.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.f16.F110;
import ivf.aircraft.f16.F16Flcs;
import ivf.aircraft.f16.F16FuelSystem;
import ivf.aircraft.f16.F16Loadout;
import ivf.aircraft.f16.F16StoreRack;
import ivf.aircraft.f16.F16Stores;
import ivf.aircraft.gear.LandingGear;
import ivf.aircraft.preflight.F16Startup;
import ivf.aircraft.preflight.F16StoresCategory;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.Su25Ejection;
import ivf.forge.aircraft.Su25FreeBody;
import ivf.forge.aircraft.client.Su25EjectionClient;
import ivf.forge.aircraft.f16.F16Commands;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16GroundStores;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.preflight.PreflightNetwork;
import ivf.forge.aircraft.preflight.PreflightState;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.forge.client.IvfClientEvents;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec2;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class F16Smoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.f16Smoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static boolean done;
   private static CompletableFuture<Void> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static volatile boolean frozen;
   private static volatile long flight = -1L;
   private static volatile UUID target;
   private static int polls;
   private static volatile UUID parked;
   private static int startedAt;

   private F16Smoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("f16");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static F16Entity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof F16Entity s && s.getUUID().equals(aircraft)) {
               return s;
            }
         }

         return null;
      }
   }

   private static F16Entity serverAircraft(MinecraftServer s) {
      return (F16Entity)s.overworld().getEntity(aircraft);
   }

   @SubscribeEvent
   public static void suspend(ServerTickEvent event) {
      if (ENABLED && !done && frozen && aircraft != null && event.phase == Phase.START) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         F16Entity e = server == null ? null : serverAircraft(server);
         if (e != null) {
            e.assembly().owner().physics().freeze(e.assembly().aircraft().airframe().bodies());
         }
      }
   }

   private static void view(Vec3 eye, Vec3 at) {
      F16Client.inspect = new Vec3[]{eye, at};
      wait = ticks + 12;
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
      System.out.println("IVF F16 SMOKE " + line);
   }

   private static void state(String what) {
      F16Entity e = live();
      F16Network.State s = e == null ? null : e.shown();
      log(
         what
            + ": "
            + (
               s == null
                  ? "no state"
                  : String.format(
                     Locale.ROOT,
                     "gear %d %.2f rpm %.2f ab %.2f IAS %.1f m/s AoA %.1f G %.2f M %.2f canopy %.2f ejection %d pilot %s",
                     s.gearPhase(),
                     s.gearProgress(),
                     s.rpm(),
                     s.afterburner(),
                     s.indicatedAirspeed(),
                     s.angleOfAttack(),
                     s.loadFactor(),
                     s.mach(),
                     e.animationAmount("canopy", 1.0),
                     e.ejection(),
                     s.pilot()
                  )
            )
      );
   }

   private static int pieces(Minecraft mc, Su25Debris.Kind kind) {
      int n = 0;

      for (Entity x : mc.level.entitiesForRendering()) {
         if (x instanceof Su25Debris d && d.kind() == kind) {
            n++;
         }
      }

      return n;
   }

   private static void views(String prefix) {
      SCRIPT.add(mc -> view(new Vec3(9.0, 4.0, 14.0), new Vec3(0.0, 2.0, 3.0)));
      SCRIPT.add(mc -> capture(prefix + "-front-left", mc));
      SCRIPT.add(mc -> view(new Vec3(-14.0, 3.0, 0.0), new Vec3(0.0, 2.0, 0.0)));
      SCRIPT.add(mc -> capture(prefix + "-right", mc));
      SCRIPT.add(mc -> view(new Vec3(5.0, 5.0, -16.0), new Vec3(0.0, 2.0, -2.0)));
      SCRIPT.add(mc -> capture(prefix + "-rear", mc));
      SCRIPT.add(mc -> view(new Vec3(2.5, 4.5, 9.0), new Vec3(0.0, 3.0, 6.0)));
      SCRIPT.add(mc -> capture(prefix + "-cockpit-close", mc));
      SCRIPT.add(mc -> {
         F16Client.inspect = null;
         wait = ticks + 5;
      });
   }

   private static AircraftWeaponNetwork.Status status() {
      F16Entity e = live();
      return e == null ? null : AircraftWeaponsClient.status(e.getId());
   }

   private static void expect(Object got, Object want, String what) {
      if (!Objects.equals(got, want)) {
         throw new IllegalStateException(what + ": " + got + " (expected " + want + ")");
      }
   }

   private static void groundStores() {
      SCRIPT.add(
         mc -> server(
            s -> {
               F16Entity e = serverAircraft(s);
               Function<StoreType, Loadout.Slot> full = Loadout.Slot::full;
               expect(F16GroundStores.install(e, 0, full.apply(F16Stores.MK82)), F16GroundStores.Outcome.NOT_CLEARED, "a Mk 82 on the wingtip");
               expect(F16GroundStores.install(e, 3, full.apply(F16Stores.TANK370)), F16GroundStores.Outcome.OCCUPIED, "a tank over the AIM-120 on 4");
               Loadout.Slot[] removed = new Loadout.Slot[1];
               expect(F16GroundStores.remove(e, 3, removed), F16GroundStores.Outcome.REMOVED, "the AIM-120 off 4");
               expect(removed[0].type(), F16Stores.AIM120C, "what came off 4");
               expect(F16GroundStores.remove(e, 5, removed), F16GroundStores.Outcome.REMOVED, "the AIM-120 off 6");
               expect(F16GroundStores.remove(e, 2, removed), F16GroundStores.Outcome.REMOVED, "the AIM-120 off 3");
               expect(F16GroundStores.remove(e, 6, removed), F16GroundStores.Outcome.REMOVED, "the AIM-120 off 7");
               expect(F16GroundStores.remove(e, 4, removed), F16GroundStores.Outcome.EMPTY, "nothing on 5");

               for (int i : new int[]{3, 4, 5}) {
                  expect(
                     F16GroundStores.install(e, i, full.apply(i == 4 ? F16Stores.TANK300 : F16Stores.TANK370)),
                     F16GroundStores.Outcome.HUNG,
                     "a tank on " + (i + 1)
                  );
               }

               for (int i : new int[]{2, 6}) {
                  expect(F16GroundStores.install(e, i, full.apply(F16Stores.MK82)), F16GroundStores.Outcome.HUNG, "a Mk 82 on " + (i + 1));
               }

               F16Loadout.Report r = e.loadout().report(e.baseMass(), Vec3.ZERO);
               log(
                  String.format(
                     Locale.ROOT,
                     "ground stores: AIM-9M on 1/2/8/9, Mk 82 on 3/7, tanks on 4/5/6; %.0f kg of %.0f, external fuel %.0f kg, asymmetry %s, drag area %.3f m^2",
                     r.totalMass(),
                     19187.0,
                     r.externalFuel(),
                     r.asymmetry(),
                     e.assembly().aircraft().rack().dragArea()
                  )
               );
               F16GroundStores.Outcome heavy = F16GroundStores.install(e, 2, full.apply(F16Stores.GBU12));
               expect(heavy, F16GroundStores.Outcome.OCCUPIED, "a GBU-12 over the Mk 82");
            }
         )
      );
      SCRIPT.add(mc -> wait = ticks + 20);
      SCRIPT.add(mc -> {
         F16Entity e = live();
         expect(e.loadout().slot(4).type(), F16Stores.TANK300, "the replica's station 5");
         expect(e.loadout().slot(2).type(), F16Stores.MK82, "the replica's station 3");
         log(String.format(Locale.ROOT, "replica: stores %.0f kg, total %.0f kg", e.loadout().storesMass(), e.assembly().aircraft().totalMass()));
      });
      views("stores");
      SCRIPT.add(mc -> {
         mc.options.hideGui = false;
         mc.setScreen(new F16LoadoutScreen(live()));
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> capture("loadout-screen", mc));
      SCRIPT.add(mc -> {
         mc.setScreen(null);
         mc.options.hideGui = true;
         wait = ticks + 2;
      });
   }

   private static void fuelLog(String when) {
      SCRIPT.add(
         mc -> server(
            s -> {
               F16Entity e = serverAircraft(s);
               F16FuelSystem fs = e.assembly().aircraft().fuelSystem();
               log(
                  String.format(
                     Locale.ROOT,
                     "fuel %s: internal %.1f kg, centreline tank %.1f kg, left tank %.1f kg, right tank %.1f kg",
                     when,
                     fs.internal(),
                     fs.dropTank(4),
                     fs.dropTank(3),
                     fs.dropTank(5)
                  )
               );
            }
         )
      );
   }

   private static void target(double ahead) {
      SCRIPT.add(mc -> server(s -> {
         F16Entity e = serverAircraft(s);
         BodyState root = e.assembly().fuselagePose();
         Vec3 nose = root.rotation().rotate(Vec3.Z);
         Vec3 flat = new Vec3(nose.x(), 0.0, nose.z()).normalized();
         float yaw = (float)Math.toDegrees(Math.atan2(-flat.x(), flat.z()));
         Vec3 at = root.position().add(nose.multiply(ahead));
         F16Entity t = F16Entity.spawn(s.overworld(), at.x(), at.y(), at.z(), yaw);
         if (t == null) {
            throw new IllegalStateException("no room for the target");
         } else {
            F16Commands.launch(t, yaw);
            target = t.getUUID();
            log(String.format(Locale.ROOT, "target F-16 %.0f m ahead at (%.0f, %.0f, %.0f)", ahead, at.x(), at.y(), at.z()));
         }
      }));
      SCRIPT.add(mc -> wait = ticks + 10);
   }

   private static void fate(String what, double seconds) {
      SCRIPT.add(mc -> {
         polls = 0;
         server(s -> flight = serverAircraft(s).weapons().lastLaunch());
      });
      SCRIPT.add(
         mc -> {
            LaunchedWeapons.Fate f = LaunchedWeapons.fate(flight);
            if ((f == null || f == LaunchedWeapons.Fate.FLYING) && polls++ < seconds * 2.0) {
               index--;
               wait = ticks + 10;
            } else {
               Vec3 end = LaunchedWeapons.end(flight);
               log(
                  what
                     + " flight "
                     + flight
                     + ": "
                     + f
                     + (end == null ? "" : String.format(Locale.ROOT, " at (%.0f, %.0f, %.0f)", end.x(), end.y(), end.z()))
                     + ", decoyed "
                     + LaunchedWeapons.decoyed(flight)
                     + " after "
                     + polls / 2.0
                     + " s"
               );
            }
         }
      );
   }

   private static void weapons() {
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.hideGui = false;
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         AircraftWeaponNetwork.Status st = status();
         log("weapons at the start: " + st);
         if (st == null) {
            throw new IllegalStateException("no weapon status");
         } else {
            expect(st.gunRounds(), 511, "rounds before");
            capture("gun-hud", mc);
            F16WeaponsClient.scriptedGun = true;
            wait = ticks + 10;
         }
      });
      SCRIPT.add(mc -> capture("gun-firing", mc));
      SCRIPT.add(mc -> wait = ticks + 10);
      SCRIPT.add(mc -> {
         F16WeaponsClient.scriptedGun = false;
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         AircraftWeaponNetwork.Status st = status();
         log("after a one-second burst: " + st.gunRounds() + " rounds, HUD " + F16WeaponsHud.last);
         if (st.gunRounds() >= 491) {
            throw new IllegalStateException("the gun did not fire: " + st.gunRounds());
         }
      });
      target(900.0);
      SCRIPT.add(mc -> {
         F16WeaponsClient.scriptedSelect = 1;
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> {
         expect(status().selected(), F16Stores.AIM9M.id(), "selected");
         capture("srm-search-hud", mc);
         F16WeaponsClient.scriptedLock = 1;
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         AircraftWeaponNetwork.Status st = status();
         log("AIM-9 lock: " + st + " HUD " + F16WeaponsHud.last);
         expect(st.lockKind(), 3, "the AIM-9's lock");
         capture("srm-lock-hud", mc);
         F16WeaponsClient.scriptedRelease = true;
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> {
         F16WeaponsClient.scriptedRelease = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 12;
      });
      SCRIPT.add(mc -> {
         log("after the AIM-9's launch: " + status());
         capture("srm-away", mc);
      });
      fate("AIM-9M", 12.0);
      SCRIPT.add(
         mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server(
               s -> {
                  F16Entity e = serverAircraft(s);
                  e.weapons().lock(null);
                  Entity t = s.overworld().getEntity(target);
                  log(
                     "the AIM-9's target: "
                        + (t instanceof F16Entity f ? "damage flags " + Integer.toHexString(f.damageFlags()) + ", wreck " + f.wreckStage() : "gone")
                  );
                  if (t != null) {
                     t.discard();
                  }
               }
            );
            wait = ticks + 5;
         }
      );
      target(2500.0);
      SCRIPT.add(mc -> {
         F16WeaponsClient.scriptedSelect = 1;
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> {
         expect(status().selected(), F16Stores.AIM120C.id(), "selected");
         F16WeaponsClient.scriptedLock = 1;
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         AircraftWeaponNetwork.Status st = status();
         log("AIM-120 lock: " + st + " HUD " + F16WeaponsHud.last);
         expect(st.lockKind(), 3, "the AIM-120's lock");
         capture("mrm-lock-hud", mc);
         F16WeaponsClient.scriptedRelease = true;
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> {
         F16WeaponsClient.scriptedRelease = false;
         wait = ticks + 5;
      });
      fate("AIM-120C", 25.0);
      SCRIPT.add(
         mc -> server(
            s -> {
               F16Entity e = serverAircraft(s);
               e.weapons().lock(null);
               Entity t = s.overworld().getEntity(target);
               log(
                  "the AIM-120's target: "
                     + (t instanceof F16Entity f ? "damage flags " + Integer.toHexString(f.damageFlags()) + ", wreck " + f.wreckStage() : "gone")
               );
               if (t != null) {
                  t.discard();
               }
            }
         )
      );
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         F16WeaponsClient.scriptedFlares = 1;
         wait = ticks + 6;
      });
      SCRIPT.add(mc -> {
         view(new Vec3(8.0, 1.0, -14.0), new Vec3(0.0, 1.0, -5.0));
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         AircraftWeaponNetwork.Status st = status();
         log("flares left: " + st.flares());
         if (st.flares() >= 60) {
            throw new IllegalStateException("no flares went");
         } else {
            capture("flares", mc);
            F16Client.inspect = null;
         }
      });
      SCRIPT.add(mc -> server(s -> {
         F16Entity e = serverAircraft(s);
         F16StoreRack rack = e.assembly().aircraft().rack();
         rack.unload(2);
         rack.hang(2, Loadout.Slot.full(F16Stores.MK82));
         e.weapons().select(F16Stores.MK82);
      }));
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         log("CCIP: " + status() + " HUD " + F16WeaponsHud.last);
         capture("ccip-hud", mc);
         server(s -> {
            int n = serverAircraft(s).weapons().release();
            if (n != 1) {
               throw new IllegalStateException("the Mk 82 did not go: " + n);
            }
         });
      });
      fate("Mk 82", 20.0);
      SCRIPT.add(mc -> {
         expect(live().loadout().slot(2).empty(), true, "station 3 after the bomb");
         mc.options.hideGui = true;
      });
   }

   private static void lookParked(String name, Vec3 eye, Vec3 at) {
      SCRIPT.add(mc -> view(eye.add(new Vec3(16.0, 0.0, 0.0)), at.add(new Vec3(16.0, 0.0, 0.0))));
      SCRIPT.add(mc -> capture(name, mc));
   }

   private static void preflight() {
      SCRIPT.add(
         mc -> server(
            s -> {
               ServerLevel level = s.overworld();
               int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 16, 8);
               F16Entity b = F16Entity.spawn(level, 16.0, y, 8.0, 0.0F);
               if (b == null) {
                  throw new IllegalStateException("second F-16 spawn failed");
               } else {
                  Preflight.parkFromItem(b);
                  parked = b.getUUID();
                  PreflightState st = Preflight.state(b);
                  log(
                     "preflight: F-16 from its item, covers "
                        + st.covers.count()
                        + " (intake "
                        + st.covers.intakePlugged(0)
                        + ", pitot "
                        + st.covers.pitotCovered()
                        + ", seat pin "
                        + st.covers.seatPinned()
                        + ")"
                  );
                  if (!st.covers.intakePlugged(0) || !st.covers.pitotCovered() || !st.covers.seatPinned()) {
                     throw new IllegalStateException("the F-16's stand has no covers");
                  }
               }
            }
         )
      );
      SCRIPT.add(mc -> wait = ticks + 20);
      SCRIPT.add(mc -> server(s -> {
         F16Entity b = (F16Entity)s.overworld().getEntity(parked);
         F16Flcs flcs = b.assembly().aircraft().airframe().flcs();
         log("preflight: pitot covered, FLCS standby gains " + flcs.standbyGains + ", IAS sent " + Preflight.airspeed(b, 50.0));
         if (!flcs.standbyGains) {
            throw new IllegalStateException("the covered pitot left the FLCS on its air data");
         }
      }));
      lookParked("preflight-f16-front", new Vec3(6.0, 3.0, 16.0), new Vec3(0.0, 2.0, 6.0));
      lookParked("preflight-f16-intake", new Vec3(2.5, 1.8, 8.2), new Vec3(0.0, 1.6, 5.8));
      lookParked("preflight-f16-pitot", new Vec3(1.8, 2.6, 12.6), new Vec3(0.0, 2.16, 11.1));
      SCRIPT.add(mc -> server(s -> {
         F16Entity b = (F16Entity)s.overworld().getEntity(parked);
         Preflight.removeAll(b, (Player)s.getPlayerList().getPlayers().get(0));
         log("preflight: covers off; autostart " + Preflight.press(b, PreflightNetwork.Switch.AUTOSTART, 0));
         startedAt = ticks;
      }));
      SCRIPT.add(mc -> wait = ticks + 280);
      SCRIPT.add(
         mc -> server(
            s -> {
               PreflightState st = Preflight.state(s.overworld().getEntity(parked) instanceof F16Entity f ? f : null);
               log(
                  String.format(
                     Locale.ROOT,
                     "preflight: 14 s into the autostart: power %s, JFS %s, accumulators %d, throttle idle %s",
                     st.f16.power(),
                     st.f16.jfs(),
                     st.f16.accumulators(),
                     st.f16.throttleIdle()
                  )
               );
            }
         )
      );
      lookParked("preflight-f16-jfs", new Vec3(-7.0, 3.0, -8.0), new Vec3(0.0, 2.0, -2.0));
      SCRIPT.add(
         mc -> server(
            s -> {
               F16Entity b = (F16Entity)s.overworld().getEntity(parked);
               PreflightState st = Preflight.state(b);
               if (st.f16.autostarting() && ticks - startedAt < 4000) {
                  index--;
               } else {
                  F110 eng = b.assembly().aircraft().airframe().engine();
                  log(
                     String.format(
                        Locale.ROOT,
                        "preflight: autostart over after %.0f s: engine running %s spool %.2f, MAIN %s, JFS %s, accumulators %d, INS %s quality %.2f error %.1f mrad, arm %s",
                        (ticks - startedAt) / 20.0,
                        eng.running(),
                        eng.spool(),
                        st.f16.mainGenerator(),
                        st.f16.jfs(),
                        st.f16.accumulators(),
                        st.f16.ins(),
                        st.f16.quality(),
                        st.f16.error(),
                        st.f16.arm()
                     )
                  );
                  if (eng.running() && st.f16.ins() == F16Startup.Ins.NAV) {
                     s.overworld().getEntity(parked).discard();
                  } else {
                     throw new IllegalStateException("the F-16's autostart did not finish");
                  }
               }
            }
         )
      );
      SCRIPT.add(mc -> {
         F16Client.inspect = null;
         wait = ticks + 5;
      });
      SCRIPT.add(
         mc -> server(
            s -> {
               F16Entity e = serverAircraft(s);
               String said = Preflight.press(e, PreflightNetwork.Switch.CAT, 0);
               log(
                  "preflight: "
                     + said
                     + ", load needs CAT III "
                     + F16StoresCategory.catIII(e.loadout())
                     + ", FLCS catIII "
                     + e.assembly().aircraft().airframe().flcs().catIII
               );
            }
         )
      );
      SCRIPT.add(mc -> wait = ticks + 5);
      SCRIPT.add(mc -> server(s -> {
         F16Entity e = serverAircraft(s);
         if (!e.assembly().aircraft().airframe().flcs().catIII) {
            throw new IllegalStateException("CAT III did not reach the FLCS");
         }
      }));
   }

   private static void build() {
      SCRIPT.add(mc -> state("parked, pilot aboard"));
      views("parked");
      groundStores();
      preflight();
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.hideGui = false;
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         state("cockpit");
         if (live().animationAmount("canopy", 1.0) > 0.05) {
            throw new IllegalStateException("canopy did not shut over the pilot");
         } else {
            capture("cockpit-hud", mc);
         }
      });
      SCRIPT.add(mc -> {
         F16Client.engineToggle = true;
         wait = ticks + 1000;
      });
      SCRIPT.add(mc -> {
         state("engine started");
         if (live().shown().rpm() < 0.6) {
            throw new IllegalStateException("engine did not start");
         } else {
            F16Client.throttle = 1.0F;
            wait = ticks + 60;
         }
      });
      SCRIPT.add(mc -> {
         F16Client.afterburner = 1.0F;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         state("afterburner");
         if (live().shown().afterburner() < 0.5) {
            throw new IllegalStateException("afterburner did not light");
         } else {
            view(new Vec3(4.0, 3.0, -18.0), new Vec3(0.0, 2.4, -6.0));
         }
      });
      SCRIPT.add(mc -> capture("afterburner-rear", mc));
      SCRIPT.add(mc -> {
         F16Afterburner.forced = 0.1;
         view(new Vec3(-9.0, 2.6, -10.0), new Vec3(0.0, 2.4, -9.0));
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> capture("afterburner-zone1", mc));
      SCRIPT.add(mc -> {
         F16Afterburner.forced = 1.0;
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> capture("afterburner-zone5", mc));
      SCRIPT.add(mc -> server(s -> s.overworld().setDayTime(18000L)));
      SCRIPT.add(mc -> {
         view(new Vec3(-9.0, 2.6, -10.0), new Vec3(0.0, 2.4, -9.0));
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> capture("afterburner-night-zone5", mc));
      SCRIPT.add(mc -> {
         F16Afterburner.forced = 0.1;
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> capture("afterburner-night-zone1", mc));
      SCRIPT.add(mc -> {
         F16Afterburner.forced = Double.NaN;
         F16Client.afterburner = 0.0F;
         wait = ticks + 60;
      });
      fuelLog("after the afterburner run");
      SCRIPT.add(mc -> {
         state("military power");
         view(new Vec3(-9.0, 2.6, -10.0), new Vec3(0.0, 2.4, -9.0));
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> capture("military-night", mc));
      SCRIPT.add(mc -> server(s -> s.overworld().setDayTime(6000L)));
      SCRIPT.add(mc -> wait = ticks + 50);
      SCRIPT.add(mc -> capture("military-haze", mc));
      SCRIPT.add(mc -> {
         F16Client.afterburner = 0.0F;
         F16Client.throttle = 0.0F;
         F16Client.inspect = null;
         wait = ticks + 20;
      });
      SCRIPT.add(
         mc -> server(
            s -> {
               ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
               ServerLevel level = s.overworld();
               p.stopRiding();
               s.getCommands()
                  .performPrefixedCommand(
                     p.createCommandSourceStack().withPermission(4).withPosition(new net.minecraft.world.phys.Vec3(0.0, p.getY(), 60.0)).withRotation(new Vec2(0.0F, 0.0F)),
                     "ivf f16 air"
                  );
               F16Entity found = null;

               for (Entity x : level.getAllEntities()) {
                  if (x instanceof F16Entity f && !f.getUUID().equals(aircraft)) {
                     found = f;
                  }
               }

               if (found == null) {
                  throw new IllegalStateException("/ivf f16 air made no aircraft");
               } else {
                  aircraft = found.getUUID();
               }
            }
         )
      );
      SCRIPT.add(mc -> wait = ticks + 20);
      SCRIPT.add(mc -> server(s -> {
         ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
         F16Entity found = serverAircraft(s);
         p.teleportTo(found.getX(), found.getY() + 4.0, found.getZ());
         if (!found.mount(p)) {
            throw new IllegalStateException("air mount failed");
         }
      }));
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         state("flying");
         F16Network.State s = live().shown();
         if (s == null || s.indicatedAirspeed() < 80.0F) {
            throw new IllegalStateException("not flying");
         } else if (s.rpm() < 0.95) {
            throw new IllegalStateException("the air launch's engine is not at military power");
         } else {
            capture("flight-hud", mc);
         }
      });
      SCRIPT.add(mc -> {
         frozen = true;
         F16Client.gearDown = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 160;
      });
      SCRIPT.add(mc -> {
         state("gear up");
         if (live().shown().gearPhase() != LandingGear.Phase.UP.ordinal()) {
            throw new IllegalStateException("gear not up");
         } else {
            capture("flight-chase-gear-up", mc);
            view(new Vec3(3.0, -9.0, 4.0), new Vec3(0.0, 1.5, 2.0));
         }
      });
      SCRIPT.add(mc -> capture("flight-below-gear-up", mc));
      SCRIPT.add(mc -> {
         F16Client.inspect = null;
         F16Client.gearDown = true;
         wait = ticks + 160;
      });
      SCRIPT.add(mc -> {
         state("gear down");
         if (live().shown().gearPhase() != LandingGear.Phase.DOWN.ordinal()) {
            throw new IllegalStateException("gear not down");
         } else {
            view(new Vec3(4.0, -6.0, 8.0), new Vec3(0.0, 1.0, 2.0));
         }
      });
      SCRIPT.add(mc -> capture("flight-below-gear-down", mc));
      SCRIPT.add(mc -> {
         F16Client.inspect = null;
         wait = ticks + 5;
      });
      weapons();
      SCRIPT.add(mc -> {
         F16Client.inspect = null;
         frozen = false;
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> server(s -> {
         F16Entity e = (F16Entity)s.overworld().getEntity(aircraft);
         DamageSource src = s.overworld().damageSources().generic();
         e.damage().strike("engine", 50.0, src);
         e.damage().strike("stab_left", 50.0, src);
         e.damage().strike("rudder", 25.0, src);
      }));
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         state("damaged");
         F16Entity e = live();
         int f = e.damageFlags();
         log(String.format(Locale.ROOT, "damage flags %x, wreck stage %s", f, e.wreckStage()));
         if ((f & 4194304) == 0 || (f & 1) == 0) {
            throw new IllegalStateException("engine not burning: " + Integer.toHexString(f));
         } else if ((f & 2080768) == 0) {
            throw new IllegalStateException("stabilator not shot off: " + Integer.toHexString(f));
         } else if ((f & 16256) == 0) {
            throw new IllegalStateException("rudder not jammed: " + Integer.toHexString(f));
         } else if (e.wreckStage().destroyed()) {
            throw new IllegalStateException("the parts' damage wrecked the aircraft: " + e.wreckStage());
         } else {
            view(new Vec3(-7.0, 2.0, -14.0), new Vec3(0.0, 2.4, -5.0));
         }
      });
      SCRIPT.add(mc -> capture("damage-engine-fire", mc));
      SCRIPT.add(mc -> {
         F16Client.inspect = null;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> capture("damage-hud", mc));
      SCRIPT.add(mc -> {
         F16Client.inspect = null;
         F16Client.eject = true;
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         state("ejected");
         F16Entity e = live();
         if (e.ejection() < 2) {
            throw new IllegalStateException("seat did not fire: " + e.ejection());
         } else if (mc.player.getVehicle() instanceof Su25Ejection seat) {
            if (seat.seat() != 1) {
               throw new IllegalStateException("not the ACES II: " + seat.seat());
            } else {
               capture("ejection", mc);
            }
         } else {
            throw new IllegalStateException("pilot not in the seat: " + mc.player.getVehicle());
         }
      });
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         if (pieces(mc, Su25Debris.Kind.F16_CANOPY) == 0) {
            throw new IllegalStateException("the canopy did not fly off");
         } else {
            log("canopy pieces " + pieces(mc, Su25Debris.Kind.F16_CANOPY));
            wait = ticks + 60;
         }
      });
      SCRIPT.add(mc -> {
         state("separated");
         log("seat pieces " + pieces(mc, Su25Debris.Kind.F16_SEAT));
         if (pieces(mc, Su25Debris.Kind.F16_SEAT) == 0) {
            throw new IllegalStateException("the seat did not fall away from its pilot");
         } else {
            wait = ticks + 260;
         }
      });
      SCRIPT.add(mc -> {
         state("under the parachute");
         capture("ejection-parachute", mc);
         Su25EjectionClient.watch = () -> {
            Minecraft m = Minecraft.getInstance();
            if (m.player != null && m.player.getVehicle() instanceof Su25Ejection j) {
               Su25FreeBody.Sample s = j.shown(m.getFrameTime());
               Vec3 middle = Su25Ejection.feet(s).add(s.axis().multiply(0.5));
               return new Vec3[]{middle.add(new Vec3(12.0, -4.0, -9.0)), middle};
            } else {
               return null;
            }
         };
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> {
         capture("ejection-canopy", mc);
         Su25EjectionClient.watch = null;
      });
      SCRIPT.add(
         mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            finish(
               "PASS: parked round, stores hung and taken off, loadout screen, canopy shut over the pilot, engine to the afterburner (zones 1 and 5, night, military haze), flight with the gear cycled, the gun, AIM-9M, AIM-120C, flares and a Mk 82, damage (engine fire, stabilator off, rudder jammed), ACES II fired (canopy and seat away)",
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

            if (ticks > 14000) {
               throw new IllegalStateException("F-16 smoke timeout stage " + stage + " step " + index);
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
                  "IVF F-16", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-f16-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -2; z <= 14; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  level.setDayTime(6000L);
                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  F16Entity vehicle = F16Entity.spawn(level, 0.0, y, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("F-16 spawn failed");
                  } else {
                     aircraft = vehicle.getUUID();
                     ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
                     p.connection.teleport(3.0, y + 1, 8.0, 0.0F, 0.0F);
                     if (!vehicle.mount(p)) {
                        throw new IllegalStateException("pilot mount failed");
                     }
                  }
               });
               mc.options.hideGui = true;
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               F16Client.gearDown = true;
               F16Client.throttle = 0.0F;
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
      F16Client.inspect = null;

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

      System.out.println("IVF F16 SMOKE " + result);
      mc.stop();
   }
}
