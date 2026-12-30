package ivf.forge.aircraft.preflight;

import ivf.aircraft.AirframeMounts;
import ivf.aircraft.Su25Airframe;
import ivf.aircraft.aero.Atmosphere;
import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.f16.F110;
import ivf.aircraft.f16.F16Airframe;
import ivf.aircraft.f16.F16Part;
import ivf.aircraft.f16.F16Points;
import ivf.aircraft.preflight.BrakeChute;
import ivf.aircraft.preflight.CoverSpot;
import ivf.aircraft.preflight.F16Startup;
import ivf.aircraft.preflight.F16StoresCategory;
import ivf.aircraft.preflight.Su25Startup;
import ivf.aircraft.stores.Loadout;
import ivf.forge.ForgeGeometry;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Preflight {
   static final Logger LOG = LoggerFactory.getLogger("ivf-preflight");
   private static final Map<AircraftEntity, PreflightState> SERVER_STATES = Collections.synchronizedMap(new WeakHashMap<>());
   private static final Map<AircraftEntity, PreflightState> CLIENT_STATES = Collections.synchronizedMap(new WeakHashMap<>());
   private static final Map<AircraftEntity, Preflight.Runtime> SERVER_RUNTIME = Collections.synchronizedMap(new WeakHashMap<>());
   private static final Map<AircraftEntity, Preflight.Runtime> CLIENT_RUNTIME = Collections.synchronizedMap(new WeakHashMap<>());
   public static volatile double lastClientChuteForce;
   public static volatile double lastServerChuteForce;
   public static final double QUICK_START = 3.0;

   private Preflight() {
   }

   private static Map<AircraftEntity, PreflightState> states(AircraftEntity e) {
      return e.level().isClientSide ? CLIENT_STATES : SERVER_STATES;
   }

   private static Preflight.Runtime runtime(AircraftEntity e) {
      return (e.level().isClientSide ? CLIENT_RUNTIME : SERVER_RUNTIME).computeIfAbsent(e, k -> new Preflight.Runtime());
   }

   public static PreflightState state(AircraftEntity e) {
      return !(e instanceof Su25Entity) && !(e instanceof F16Entity) ? null : states(e).computeIfAbsent(e, k -> {
         PreflightState s = new PreflightState(e instanceof Su25Entity ? PreflightState.Type.SU25 : PreflightState.Type.F16);
         CompoundTag data = e.getPersistentData();
         if (!e.level().isClientSide && data.contains("IvfPreflight")) {
            s.load(data.getCompound("IvfPreflight"));
         }

         return s;
      });
   }

   public static boolean procedure(AircraftEntity e) {
      PreflightState s = state(e);
      return s != null && s.procedure;
   }

   public static void parkFromItem(AircraftEntity e) {
      PreflightState s = state(e);
      if (s != null && !e.level().isClientSide) {
         s.parked(loaded(e));
         runtime(e).loaded = loadedMask(e);
         store(e, s);
         LOG.info("PREFLIGHT {} parked from its item: {} covers and pins in", e.getUUID(), s.covers.count());
      }
   }

   private static boolean[] loaded(AircraftEntity e) {
      int n = e.definition().stations().size();
      boolean[] out = new boolean[n];

      for (int i = 0; i < n; i++) {
         out[i] = !e.storeSlot(i).empty();
      }

      return out;
   }

   private static int loadedMask(AircraftEntity e) {
      int m = 0;
      boolean[] l = loaded(e);

      for (int i = 0; i < l.length; i++) {
         if (l[i]) {
            m |= 1 << i;
         }
      }

      return m;
   }

   public static double airspeed(AircraftEntity e, double indicated) {
      PreflightState s = state(e);
      return s != null && s.covers.pitotCovered() ? 0.0 : indicated;
   }

   public static boolean weaponsLive(AircraftEntity e) {
      PreflightState s = state(e);
      if (s != null && s.procedure) {
         boolean armed = s.su25 != null ? s.su25.master() && s.su25.powered() : s.f16.arm() == F16Startup.Arm.ARM && s.f16.powered();
         return armed && !e.standsOnWheels();
      } else {
         return true;
      }
   }

   public static String armLabel(AircraftEntity e) {
      PreflightState s = state(e);
      if (s == null || !s.procedure) {
         return "";
      } else if (s.su25 != null) {
         return !s.su25.master() ? "OFF" : "ARM";
      } else {
         return switch (s.f16.arm()) {
            case OFF -> "OFF";
            case SIMULATE -> "SIM";
            case ARM -> "ARM";
         };
      }
   }

   public static boolean pinned(AircraftEntity e, int station) {
      PreflightState s = state(e);
      return s != null && s.covers.pylonPinned(station);
   }

   public static boolean seatPinned(AircraftEntity e, Player pilot) {
      PreflightState s = state(e);
      if (s != null && s.covers.seatPinned()) {
         if (pilot != null) {
            pilot.displayClientMessage(Component.translatable("preflight.ivf.seat_pinned"), true);
         }

         LOG.info("PREFLIGHT {} ejection handle pulled with the seat's pin in: nothing happens", e.getUUID());
         return true;
      } else {
         return false;
      }
   }

   public static boolean fireAllowed(AircraftEntity e) {
      if (weaponsLive(e)) {
         return true;
      } else {
         PreflightState s = state(e);
         long now = e.level().getGameTime();
         Preflight.Runtime r = runtime(e);
         if (now - r.toldAt >= 20L) {
            r.toldAt = now;
            String var10000;
            if (s.su25 != null) {
               var10000 = s.su25.master() && s.su25.powered() ? "preflight.ivf.weapons_wow" : "preflight.ivf.weapons_safe";
            } else {
               switch (s.f16.arm()) {
                  case OFF:
                     var10000 = "preflight.ivf.weapons_safe";
                     break;
                  case SIMULATE:
                     var10000 = "preflight.ivf.weapons_simulate";
                     break;
                  default:
                     var10000 = s.f16.powered() ? "preflight.ivf.weapons_wow" : "preflight.ivf.weapons_safe";
               }
            }

            String key = var10000;
            tell(e, key);
         }

         return false;
      }
   }

   public static boolean pinned(AircraftEntity e, int station, boolean tell) {
      if (!pinned(e, station)) {
         return false;
      } else {
         if (tell) {
            Preflight.Runtime r = runtime(e);
            long now = e.level().getGameTime();
            if (now - r.toldAt >= 20L) {
               r.toldAt = now;
               if (e.getControllingPassenger() instanceof Player p) {
                  p.displayClientMessage(Component.translatable("preflight.ivf.pylon_pinned", new Object[]{station + 1}), true);
               }
            }
         }

         return true;
      }
   }

   public static boolean catIII(AircraftEntity e) {
      PreflightState s = state(e);
      return s != null && s.f16 != null && s.f16.catIII();
   }

   public static void tick(AircraftEntity e) {
      PreflightState s = state(e);
      if (s != null) {
         if (e.level().isClientSide) {
            clientTick(e, s);
         } else {
            try {
               if (e instanceof Su25Entity su) {
                  su25(su, s);
               } else if (e instanceof F16Entity f) {
                  f16(f, s);
               }

               pins(e, s);
               chute(e, s);
               hook(e, s);
               sync(e, s);
            } catch (RuntimeException var4) {
               LOG.error("PREFLIGHT {} tick", e.getUUID(), var4);
            }
         }
      }
   }

   private static void clientTick(AircraftEntity e, PreflightState s) {
      try {
         if (e instanceof Su25Entity su) {
            Su25Airframe a = su.assembly().aircraft().airframe();
            a.engineFuel(s.procedure ? s.fuelMask : -1);

            for (int i = 0; i < 2; i++) {
               a.engine(i).startTime(startTime(s, 9.0));
            }
         } else if (e instanceof F16Entity f) {
            F16Airframe a = f.assembly().aircraft().airframe();
            a.engineFuel(!s.procedure || s.fuelMask != 0);
            a.engine().startTime(startTime(s, 45.0));
            a.flcs().catIII = s.f16.catIII();
            a.flcs().standbyGains = s.covers.pitotCovered();
            a.strength(F16Part.WING_LEFT, Math.min(a.strength(F16Part.WING_LEFT), (double)s.wingLeft));
            a.strength(F16Part.WING_RIGHT, Math.min(a.strength(F16Part.WING_RIGHT), (double)s.wingRight));
         }

         if (s.chute.stage() == BrakeChute.Stage.TOWED) {
            s.chuteClock += 0.05;
            s.chute.step(0.05, 0.0);
         } else {
            s.chuteClock = 0.0;
         }

         hook(e, s);
      } catch (RuntimeException var6) {
         LOG.error("PREFLIGHT {} client tick", e.getUUID(), var6);
      }
   }

   private static void tell(AircraftEntity e, String key) {
      if (key != null && e.getControllingPassenger() instanceof Player p) {
         p.displayClientMessage(Component.translatable(key), true);
      }
   }

   private static void su25(Su25Entity e, PreflightState s) {
      Su25Airframe a = e.assembly().aircraft().airframe();

      for (int i = 0; i < 2; i++) {
         a.engine(i).startTime(startTime(s, 9.0));
      }

      boolean[] run = new boolean[]{a.engine(0).running(), a.engine(1).running()};
      boolean[] st = new boolean[]{a.engine(0).starting(), a.engine(1).starting()};
      s.running = (run[0] ? 1 : 0) | (run[1] ? 2 : 0);
      s.starting = (st[0] ? 1 : 0) | (st[1] ? 2 : 0);
      s.spool = (float)Math.round(Math.max(a.engine(0).spool(), a.engine(1).spool()) * 100.0) / 100.0F;
      if (!s.procedure) {
         s.fuelMask = -1;
         a.engineFuel(-1);
      } else {
         Su25Startup su = s.su25;
         if (!e.controls().enginesOn() && (su.engineSwitch(0) || su.engineSwitch(1))) {
            su.shutDown();
            if (su.autostarting()) {
               su.autostart();
            }
         }

         tell(e, su.tick(0.05, run, st));
         int mask = (su.fuel(0) ? 1 : 0) | (su.fuel(1) ? 2 : 0);
         s.fuelMask = mask;
         a.engineFuel(mask);
         if (mask != 0 && !e.controls().enginesOn()) {
            e.preflightFuel(true);
         }

         for (int i = 0; i < 2; i++) {
            if (s.covers.intakePlugged(i) && (st[i] || run[i]) && a.engine(i).spool() > 0.03) {
               ingest(e, s, i);
            }
         }
      }
   }

   private static void f16(F16Entity e, PreflightState s) {
      F16Airframe a = e.assembly().aircraft().airframe();
      F110 eng = a.engine();
      eng.startTime(startTime(s, 45.0));
      s.running = eng.running() ? 1 : 0;
      s.starting = eng.starting() ? 1 : 0;
      s.spool = (float)Math.round(eng.spool() * 100.0) / 100.0F;
      F16Startup f = s.f16;
      a.flcs().catIII = f.catIII();
      a.flcs().standbyGains = s.covers.pitotCovered();
      if (s.procedure) {
         if (!e.controls().engineOn() && f.throttleIdle()) {
            f.shutDown();
            if (f.autostarting()) {
               f.autostart();
            }
         }

         tell(e, f.tick(0.05, eng.running(), eng.starting(), eng.spool(), e.groundSpeed()));
         s.fuelMask = f.fuel() ? 1 : 0;
         a.engineFuel(f.fuel());
         if (f.fuel() && !e.controls().engineOn()) {
            e.preflightFuel(true);
         }

         if (s.covers.intakePlugged(0) && (eng.starting() || eng.running()) && eng.spool() > 0.03) {
            ingest(e, s, 0);
         }
      } else {
         s.fuelMask = -1;
         a.engineFuel(true);
      }

      Preflight.Runtime r = runtime(e);
      r.heavy = F16StoresCategory.catIII(e.loadout());
      BodyState root = e.assembly().fuselagePose();
      Vec3 omega = root.rotation().conjugate().rotate(root.angularVelocity());
      boolean air = !e.standsOnWheels();
      if (air && r.overstress.step(0.05, r.heavy, a.loadFactor(), Math.toDegrees(omega.z()))) {
         int station = F16StoresCategory.weakest(e.loadout());
         if (station >= 0) {
            Loadout.Slot lost = e.assembly().aircraft().rack().unload(station);
            F16Part part = F16Points.PYLONS.get(station).x() > 0.0 ? F16Part.WING_LEFT : F16Part.WING_RIGHT;
            float left = (float)(a.strength(part) * 0.8);
            a.strength(part, left);
            if (part == F16Part.WING_LEFT) {
               s.wingLeft = left;
            } else {
               s.wingRight = left;
            }

            tell(e, f.catIII() ? "cat.ivf.f16.pylon_failed" : "cat.ivf.f16.pylon_failed_cat1");
            if (e.level() instanceof ServerLevel level) {
               Vec3 p = a.toWorld(F16Points.PYLONS.get(station));
               level.sendParticles(ParticleTypes.LARGE_SMOKE, p.x(), p.y(), p.z(), 12, 0.3, 0.2, 0.3, 0.02);
               level.playSound(null, p.x(), p.y(), p.z(), SoundEvents.ANVIL_BREAK, SoundSource.NEUTRAL, 1.5F, 0.6F);
            }

            LOG.info(
               "PREFLIGHT {} station {} pylon overloaded ({} in {}, {} g, {} deg/s): {} lost, wing at {} of its strength",
               new Object[]{
                  e.getUUID(),
                  station + 1,
                  r.heavy ? "CAT III load" : "load",
                  f.catIII() ? "CAT III" : "CAT I",
                  String.format(Locale.ROOT, "%.1f", a.loadFactor()),
                  Math.round(Math.toDegrees(omega.z())),
                  lost.empty() ? "nothing" : lost.type().id(),
                  String.format(Locale.ROOT, "%.2f", left)
               }
            );
         }
      }
   }

   private static void ingest(AircraftEntity e, PreflightState s, int engine) {
      s.covers.remove(s.covers.find(CoverSpot.Kind.INTAKE, engine));
      DamageSource source = e.damageSources().generic();
      Vec3 intake;
      Vec3 nozzle;
      if (e instanceof Su25Entity su) {
         su.damage().engineHit(engine, source);
         Su25Airframe a = su.assembly().aircraft().airframe();
         Su25Geometry.Engine geo = engine == 0 ? Su25Geometry.ENGINE_LEFT : Su25Geometry.ENGINE_RIGHT;
         intake = a.toWorld(geo.intake());
         nozzle = a.toWorld(geo.nozzle());
      } else {
         F16Entity f = (F16Entity)e;
         f.damage().engineHit(source);
         F16Airframe a = f.assembly().aircraft().airframe();
         intake = a.toWorld(F16Points.INTAKE);
         nozzle = a.toWorld(F16Points.NOZZLE_EXIT);
      }

      tell(e, "preflight.ivf.fod");
      if (e.level() instanceof ServerLevel level) {
         level.sendParticles(
            new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.RED_WOOL)), nozzle.x(), nozzle.y(), nozzle.z(), 40, 0.3, 0.3, 0.3, 0.25
         );
         level.sendParticles(
            new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.IRON_NUGGET)), nozzle.x(), nozzle.y(), nozzle.z(), 25, 0.3, 0.3, 0.3, 0.3
         );
         level.sendParticles(ParticleTypes.LARGE_SMOKE, nozzle.x(), nozzle.y(), nozzle.z(), 30, 0.4, 0.4, 0.4, 0.05);
         level.sendParticles(ParticleTypes.SMOKE, intake.x(), intake.y(), intake.z(), 15, 0.3, 0.3, 0.3, 0.02);
         level.playSound(null, nozzle.x(), nozzle.y(), nozzle.z(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 1.2F, 1.6F);
         level.playSound(null, intake.x(), intake.y(), intake.z(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 1.0F, 0.5F);
      }

      LOG.info("PREFLIGHT {} engine {} started with its intake plugged: foreign object damage, engine destroyed", e.getUUID(), engine);
   }

   private static void pins(AircraftEntity e, PreflightState s) {
      Preflight.Runtime r = runtime(e);
      int now = loadedMask(e);
      if (r.loaded < 0) {
         r.loaded = now;
      } else if (now != r.loaded) {
         if (s.procedure) {
            for (int i = 0; i < e.definition().stations().size(); i++) {
               int spot = s.covers.find(CoverSpot.Kind.PYLON_PIN, i);
               boolean was = (r.loaded >> i & 1) != 0;
               boolean is = (now >> i & 1) != 0;
               if (is && !was && e.standsOnWheels()) {
                  s.covers.install(spot);
               }

               if (!is && was) {
                  s.covers.remove(spot);
               }
            }
         }

         r.loaded = now;
      }
   }

   private static void chute(AircraftEntity e, PreflightState s) {
      if (e instanceof Su25Entity su && s.chute.stage() == BrakeChute.Stage.TOWED) {
         s.chuteClock += 0.05;
         double kmh = su.assembly().aircraft().airframe().indicatedAirspeed() * 3.6;
         if (s.chute.step(0.05, kmh)) {
            tell(e, "chute.ivf.torn");
            dropCanopy(su, s, true);
            LOG.info("PREFLIGHT {} brake chute's weak link broke at {} km/h", e.getUUID(), Math.round(kmh));
         }
      } else {
         s.chuteClock = 0.0;
      }
   }

   static Vec3 canopyPoint(Su25Entity e) {
      Su25Airframe a = e.assembly().aircraft().airframe();
      BodyHandle body = a.carrier(BrakeChute.CONTAINER);
      BodyState state = a.world().state(body);
      Vec3 at = state.worldPoint(BrakeChute.CONTAINER);
      Vec3 v = state.linearVelocity();
      Vec3 back = v.length() > 1.0 ? v.multiply(-1.0 / v.length()) : state.rotation().rotate(new Vec3(0.0, 0.0, -1.0));
      return at.add(new Vec3(back.x(), 0.0, back.z()).normalized().multiply(9.0));
   }

   private static void dropCanopy(Su25Entity e, PreflightState s, boolean torn) {
      Vec3 p = canopyPoint(e);
      BodyState root = e.assembly().fuselagePose();
      Vec3 fwd = root.rotation().rotate(Vec3.Z);
      ChuteEntity.spawn(e.level(), p.x(), p.y(), p.z(), (float)Math.toDegrees(Math.atan2(-fwd.x(), fwd.z())));
   }

   private static void hook(AircraftEntity e, PreflightState s) {
      Preflight.Runtime r = runtime(e);
      boolean chute = e instanceof Su25Entity && s.chute.stage() == BrakeChute.Stage.TOWED;
      boolean departure = e instanceof F16Entity f && !s.f16.catIII() && (e.level().isClientSide ? F16StoresCategory.catIII(f.loadout()) : r.heavy);
      Object assembly = e.assembly();
      PhysicsWorld world = VehicleWorld.get(e.level()).physics();
      boolean want = chute || departure;
      if (r.hook != null && (!want || r.assembly != assembly || r.world != world)) {
         try {
            r.world.removeSliceHook(r.hook);
         } catch (RuntimeException var13) {
         }

         r.hook = null;
         r.world = null;
         r.assembly = null;
      }

      if (want && r.hook == null) {
         r.world = world;
         r.assembly = assembly;
         r.hook = (w, dt) -> slice(e, w);
         Object tag = world.tagHooks(e);

         try {
            world.addSliceHook(r.hook);
         } finally {
            world.tagHooks(tag);
         }
      }
   }

   private static void slice(AircraftEntity e, PhysicsWorld w) {
      PreflightState s = states(e).get(e);
      if (s != null) {
         if (e instanceof Su25Entity su && s.chute.stage() == BrakeChute.Stage.TOWED) {
            Su25Airframe a = su.assembly().aircraft().airframe();
            BodyHandle body = a.carrier(BrakeChute.CONTAINER);
            BodyState state = w.state(body);
            Vec3 at = state.worldPoint(BrakeChute.CONTAINER);
            Vec3 v = state.pointVelocity(at).multiply(4.0);
            double density = Atmosphere.density(at.y() - 63.0);
            Vec3 force = s.chute.drag(v, density);
            if (force.length() > 1.0) {
               w.addForceAtPoint(body, force, at);
            }

            if (e.level().isClientSide) {
               lastClientChuteForce = force.length();
            } else {
               lastServerChuteForce = force.length();
            }
         }

         if (e instanceof F16Entity f) {
            F16Airframe ax = f.assembly().aircraft().airframe();
            double loss = F16StoresCategory.yawStabilityLoss(true, s.f16.catIII(), Math.toDegrees(ax.angleOfAttack()));
            if (loss <= 0.0) {
               return;
            }

            BodyHandle bodyx = ax.body(F16Part.FUSELAGE);
            BodyState statex = w.state(bodyx);
            Vec3 local = statex.rotation().conjugate().rotate(statex.linearVelocity());
            double speed = local.length();
            if (speed < 1.0) {
               return;
            }

            double k = 4.0 * speed;
            double q = 0.5 * Atmosphere.density(statex.position().y() - 63.0) * k * k;
            double torque = -loss * (local.x() / speed) * q * 27.87 * 9.144;
            w.addTorque(bodyx, statex.rotation().rotate(new Vec3(0.0, torque, 0.0)));
         }
      }
   }

   public static void action(ServerPlayer player, AircraftEntity e, PreflightNetwork.Switch which, int arg) {
      if (player.getVehicle() == e && e.getControllingPassenger() == player && e.canActFromSeat(player)) {
         PreflightState s = state(e);
         if (s != null) {
            String said = switch (which) {
               case CHUTE -> chuteKey(e, s);
               case CAT -> s.f16 == null ? null : s.f16.toggleCat();
               case QUICK -> quick(player, e, s);
               default -> {
                  if (!s.procedure) {
                     yield "startup.ivf.not_needed";
                  } else {
                     boolean auto = s.su25 != null ? s.su25.autostarting() : s.f16.autostarting();
                     if (which == PreflightNetwork.Switch.AUTOSTART && !auto && !s.covers.clear()) {
                        yield "startup.ivf.autostart_covers";
                     } else {
                        s.quick = false;
                        yield s.su25 != null ? su25Switch(e, s, which) : f16Switch(e, s, which, arg);
                     }
                  }
               }
            };
            if (said != null) {
               player.displayClientMessage(Component.translatable(said), true);
            }

            LOG.info("PREFLIGHT {} {} {}: {}", new Object[]{e.getUUID(), which, arg, said});
            sync(e, s);
         }
      }
   }

   private static String quick(ServerPlayer player, AircraftEntity e, PreflightState s) {
      if (e.standsOnWheels() && !(e instanceof Su25Entity su && su.wreckStage().destroyed()) && !(e instanceof F16Entity f && f.wreckStage().destroyed())) {
         boolean covers = !s.covers.clear();
         if (covers) {
            removeAll(e, player);
         }

         if (s.su25 != null) {
            s.su25.ready();
         }

         if (s.f16 != null) {
            s.f16.ready();
         }

         s.quick = true;
         if (e instanceof Su25Entity sux) {
            sux.preflightFuel(true);
         } else if (e instanceof F16Entity fx) {
            fx.preflightFuel(true);
         }

         return covers ? "startup.ivf.quick_covers" : "startup.ivf.quick";
      } else {
         return null;
      }
   }

   private static double startTime(PreflightState s, double real) {
      return s.quick ? 3.0 : real;
   }

   private static String su25Switch(AircraftEntity e, PreflightState s, PreflightNetwork.Switch which) {
      Su25Startup su = s.su25;

      Su25Startup.Result r = switch (which) {
         case BATTERY -> su.toggleBattery();
         case PUMPS -> su.togglePumps();
         case GENERATORS -> su.toggleGenerators();
         case MASTER -> su.toggleMaster();
         case ENGINE_LEFT -> su.toggleEngine(0);
         case ENGINE_RIGHT -> su.toggleEngine(1);
         case AUTOSTART -> su.autostart();
         default -> null;
      };
      if (r == null) {
         return null;
      } else {
         if (r.moved()
            && (which == PreflightNetwork.Switch.ENGINE_LEFT || which == PreflightNetwork.Switch.ENGINE_RIGHT)
            && e instanceof Su25Entity su25e
            && (su.engineSwitch(0) || su.engineSwitch(1))) {
            su25e.preflightFuel(true);
         }

         return r.key();
      }
   }

   private static String f16Switch(AircraftEntity e, PreflightState s, PreflightNetwork.Switch which, int arg) {
      F16Startup f = s.f16;

      String key = switch (which) {
         case BATTERY -> f.cyclePower();
         default -> null;
         case MASTER -> f.cycleArm();
         case AUTOSTART -> f.autostart();
         case JFS -> f.jfsStart();
         case THROTTLE -> f.toggleThrottle();
         case INS -> f.ins(arg != 0);
      };
      if (f.fuel() && e instanceof F16Entity f16e) {
         f16e.preflightFuel(true);
      }

      return key;
   }

   private static String chuteKey(AircraftEntity e, PreflightState s) {
      if (e instanceof Su25Entity su) {
         if (s.chute.stage() == BrakeChute.Stage.TOWED) {
            s.chute.release();
            dropCanopy(su, s, false);
            return "chute.ivf.released";
         } else {
            double kmh = su.assembly().aircraft().airframe().indicatedAirspeed() * 3.6;
            BrakeChute.Deploy r = s.chute.deploy(e.standsOnWheels(), kmh);
            if (e.level() instanceof ServerLevel level && (r == BrakeChute.Deploy.OUT || r == BrakeChute.Deploy.TORN)) {
               Vec3 p = su.assembly().aircraft().airframe().toWorld(BrakeChute.CONTAINER);
               level.playSound(null, p.x(), p.y(), p.z(), SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 2.0F, 0.6F);
               level.sendParticles(ParticleTypes.POOF, p.x(), p.y(), p.z(), 6, 0.2, 0.2, 0.2, 0.02);
            }

            if (r == BrakeChute.Deploy.TORN) {
               dropCanopy(su, s, true);
            }

            LOG.info("PREFLIGHT {} brake chute key at {} km/h: {}", new Object[]{e.getUUID(), Math.round(kmh), r});

            return switch (r) {
               case OUT -> "chute.ivf.out";
               case NOT_PACKED -> "chute.ivf.not_packed";
               case NOT_ON_WHEELS -> "chute.ivf.not_on_wheels";
               case TORN -> "chute.ivf.torn";
            };
         }
      } else {
         return null;
      }
   }

   public static InteractionResult interact(AircraftEntity e, Player player) {
      if (!e.level().isClientSide && player.getVehicle() != e) {
         PreflightState s = state(e);
         if (s == null) {
            return null;
         } else {
            ItemStack held = player.getMainHandItem();
            if (held.getItem() instanceof PreflightItems.KitItem) {
               return install(e, s, player, held);
            } else if (held.is((Item)PreflightItems.CHUTE_PACKED.get())) {
               return packChute(e, s, player, held);
            } else if (held.isEmpty() && !player.isShiftKeyDown()) {
               int spot = aimedCover(e, s, player, true);
               if (spot < 0) {
                  return null;
               } else {
                  CoverSpot cover = s.covers.spots().get(spot);
                  s.covers.remove(spot);
                  PreflightItems.KitItem.add(player, s.type, spot);
                  player.displayClientMessage(
                     Component.translatable("preflight.ivf.removed." + cover.kind().name().toLowerCase(Locale.ROOT), new Object[]{s.covers.count()}), true
                  );
                  if (e.level() instanceof ServerLevel level) {
                     net.minecraft.world.phys.Vec3 p = player.getEyePosition();
                     level.playSound(null, p.x, p.y, p.z, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1.0F, 1.2F);
                  }

                  LOG.info("PREFLIGHT {} {} removed by {}, {} left", new Object[]{e.getUUID(), cover.id(), player.getGameProfile().getName(), s.covers.count()});
                  store(e, s);
                  sync(e, s);
                  return InteractionResult.CONSUME;
               }
            } else {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   private static InteractionResult install(AircraftEntity e, PreflightState s, Player player, ItemStack kit) {
      if (!e.standsOnWheels()) {
         player.displayClientMessage(Component.translatable("preflight.ivf.kit.not_on_ground"), true);
         return InteractionResult.FAIL;
      } else if (enginesTurning(e, s)) {
         player.displayClientMessage(Component.translatable("preflight.ivf.kit.engines_running"), true);
         return InteractionResult.FAIL;
      } else if (!PreflightItems.KitItem.fits(kit, s.type)) {
         player.displayClientMessage(Component.translatable("preflight.ivf.kit.other_type"), true);
         return InteractionResult.FAIL;
      } else {
         boolean[] loaded = loaded(e);
         int put = 0;

         for (int i = 0; i < s.covers.spots().size(); i++) {
            CoverSpot c = s.covers.spots().get(i);
            if (!s.covers.installed(i)
               && PreflightItems.KitItem.holds(kit, i)
               && (c.kind() != CoverSpot.Kind.PYLON_PIN || c.index() < loaded.length && loaded[c.index()])) {
               s.covers.install(i);
               PreflightItems.KitItem.take(kit, i);
               put++;
            }
         }

         if (PreflightItems.KitItem.empty(kit) && !player.getAbilities().instabuild) {
            kit.shrink(1);
         }

         if (put == 0) {
            player.displayClientMessage(Component.translatable("preflight.ivf.kit.nothing"), true);
            return InteractionResult.FAIL;
         } else {
            s.procedure = true;
            player.displayClientMessage(Component.translatable("preflight.ivf.kit.installed", new Object[]{put}), true);
            LOG.info("PREFLIGHT {} {} covers and pins put back by {}", new Object[]{e.getUUID(), put, player.getGameProfile().getName()});
            store(e, s);
            sync(e, s);
            return InteractionResult.CONSUME;
         }
      }
   }

   private static boolean enginesTurning(AircraftEntity e, PreflightState s) {
      if (!(e instanceof Su25Entity su)) {
         return ((F16Entity)e).assembly().aircraft().airframe().engine().spool() > 0.02;
      } else {
         Su25Airframe a = su.assembly().aircraft().airframe();
         return a.engine(0).spool() > 0.02 || a.engine(1).spool() > 0.02;
      }
   }

   private static InteractionResult packChute(AircraftEntity e, PreflightState s, Player player, ItemStack held) {
      if (!(e instanceof Su25Entity)) {
         player.displayClientMessage(Component.translatable("chute.ivf.no_container"), true);
         return InteractionResult.FAIL;
      } else if (!aimedContainer(e, player)) {
         player.displayClientMessage(Component.translatable("chute.ivf.aim_container"), true);
         return InteractionResult.FAIL;
      } else if (!s.chute.pack()) {
         player.displayClientMessage(Component.translatable("chute.ivf.container_full"), true);
         return InteractionResult.FAIL;
      } else {
         if (!player.getAbilities().instabuild) {
            held.shrink(1);
         }

         player.displayClientMessage(Component.translatable("chute.ivf.packed_in"), true);
         LOG.info("PREFLIGHT {} brake chute put back in its container by {}", e.getUUID(), player.getGameProfile().getName());
         store(e, s);
         sync(e, s);
         return InteractionResult.CONSUME;
      }
   }

   static int aimedCover(AircraftEntity e, PreflightState s, Player player, boolean present) {
      Preflight.Ray ray = ray(player);
      if (ray == null) {
         return -1;
      } else {
         int best = -1;
         double bestT = ray.reach;
         AirframeMounts mounts = mounts(e);
         PhysicsWorld world = VehicleWorld.get(e.level()).physics();

         for (int i = 0; i < s.covers.spots().size(); i++) {
            if (!present || s.covers.installed(i)) {
               CoverSpot c = s.covers.spots().get(i);
               BodyState state = world.state(mounts.carrier(c.point()));
               Vec3 from = state.rotation().conjugate().rotate(ray.from.subtract(state.position()));
               Vec3 dir = state.rotation().conjugate().rotate(ray.dir);
               double t = c.cast(from, dir);
               if (!Double.isNaN(t) && t < bestT) {
                  bestT = t;
                  best = i;
               }
            }
         }

         return best >= 0 && !blocked(e, ray, bestT) ? best : -1;
      }
   }

   private static boolean aimedContainer(AircraftEntity e, Player player) {
      Preflight.Ray ray = ray(player);
      if (ray == null) {
         return false;
      } else {
         AirframeMounts mounts = mounts(e);
         PhysicsWorld world = VehicleWorld.get(e.level()).physics();
         BodyState state = world.state(mounts.carrier(BrakeChute.CONTAINER));
         CoverSpot c = new CoverSpot("chute", CoverSpot.Kind.PITOT, 0, BrakeChute.CONTAINER, new Vec3(0.5, 0.6, 0.6));
         double t = c.cast(state.rotation().conjugate().rotate(ray.from.subtract(state.position())), state.rotation().conjugate().rotate(ray.dir));
         return !Double.isNaN(t) && t < ray.reach;
      }
   }

   private static Preflight.Ray ray(Player player) {
      double reach = player.getEntityReach();
      if (Double.isFinite(reach) && !(reach <= 0.0)) {
         net.minecraft.world.phys.Vec3 look = player.getLookAngle();
         return new Preflight.Ray(ForgeGeometry.physics(player.getEyePosition()), new Vec3(look.x, look.y, look.z).normalized(), reach);
      } else {
         return null;
      }
   }

   private static boolean blocked(AircraftEntity e, Preflight.Ray ray, double t) {
      Vec3 end = ray.from.add(ray.dir.multiply(ray.reach));
      AircraftHitboxes.Hit hit = AircraftHitboxes.cast(e, VehicleWorld.get(e.level()).physics().snapshot().bodies(), 1.0, ray.from, end, r -> {
         return switch (r.kind()) {
            case STRUCTURE, CONTROL, ENGINE, CANOPY, GEAR -> true;
            default -> false;
         };
      });
      return hit != null && hit.fraction() * ray.reach < t - 0.3;
   }

   private static AirframeMounts mounts(AircraftEntity e) {
      return (AirframeMounts)(e instanceof Su25Entity su ? su.assembly().aircraft().airframe() : ((F16Entity)e).assembly().aircraft().airframe());
   }

   static void store(AircraftEntity e, PreflightState s) {
      Preflight.Runtime r = runtime(e);
      CompoundTag t = s.save();
      if (!t.equals(r.saved)) {
         r.saved = t;
         e.getPersistentData().put("IvfPreflight", t.copy());
      }
   }

   static void sync(AircraftEntity e, PreflightState s) {
      store(e, s);
      Preflight.Runtime r = runtime(e);
      CompoundTag t = s.packet();
      t.remove("ChuteClock");
      if (!t.equals(r.sent)) {
         r.sent = t;
         PreflightNetwork.send(e, s.packet());
      }
   }

   static void tracked(AircraftEntity e, ServerPlayer player) {
      PreflightState s = state(e);
      if (s != null) {
         PreflightNetwork.sendTo(player, e, s.packet());
      }
   }

   static void receive(AircraftEntity e, CompoundTag tag) {
      PreflightState s = state(e);
      if (s != null) {
         s.receive(tag);
      }
   }

   public static void removeAll(AircraftEntity e, Player player) {
      PreflightState s = state(e);
      if (s != null) {
         for (int i = 0; i < s.covers.spots().size(); i++) {
            if (s.covers.installed(i)) {
               s.covers.remove(i);
               PreflightItems.KitItem.add(player, s.type, i);
            }
         }

         store(e, s);
         sync(e, s);
      }
   }

   public static boolean remove(AircraftEntity e, Player player, CoverSpot.Kind kind, int index) {
      PreflightState s = state(e);
      if (s == null) {
         return false;
      } else {
         int i = s.covers.find(kind, index);
         if (!s.covers.installed(i)) {
            return false;
         } else {
            s.covers.remove(i);
            if (player != null) {
               PreflightItems.KitItem.add(player, s.type, i);
            }

            store(e, s);
            sync(e, s);
            return true;
         }
      }
   }

   public static String chute(AircraftEntity e) {
      PreflightState s = state(e);
      String said = chuteKey(e, s);
      sync(e, s);
      return said;
   }

   public static String press(AircraftEntity e, PreflightNetwork.Switch which, int arg) {
      PreflightState s = state(e);

      String said = switch (which) {
         case CHUTE -> chuteKey(e, s);
         case CAT -> s.f16 == null ? null : s.f16.toggleCat();
         default -> s.su25 != null ? su25Switch(e, s, which) : f16Switch(e, s, which, arg);
      };
      sync(e, s);
      return said;
   }

   private record Ray(Vec3 from, Vec3 dir, double reach) {
   }

   private static final class Runtime {
      CompoundTag sent;
      CompoundTag saved;
      int loaded = -1;
      PhysicsWorld world;
      PhysicsWorld.SliceHook hook;
      Object assembly;
      final F16StoresCategory.Overstress overstress = new F16StoresCategory.Overstress();
      boolean heavy;
      double departureLoss;
      long toldAt = -100L;
   }
}
