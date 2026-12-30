package ivf.forge.aircraft.airfield;

import ivf.aircraft.Su25Airframe;
import ivf.aircraft.airfield.AirfieldWind;
import ivf.aircraft.airfield.LandingGrade;
import ivf.aircraft.airfield.Runway;
import ivf.aircraft.airfield.TouchdownWatch;
import ivf.aircraft.f16.F16Airframe;
import ivf.aircraft.gear.LandingGear;
import ivf.forge.aircraft.Su25Assembly;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.f16.F16Assembly;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.LoggerFactory;

public final class AircraftAirfield {
   public static final int KEPT = 20;
   public static final String TAG = "IvfLandings";
   public static final List<String> GIVEN = Collections.synchronizedList(new ArrayList<>());
   private static final Map<AircraftEntity, AircraftAirfield.Watch> WATCHES = new WeakHashMap<>();

   private AircraftAirfield() {
   }

   private static AircraftAirfield.Subject subject(AircraftEntity e) {
      if (e instanceof Su25Entity s) {
         if (s.wreckStage().destroyed()) {
            return null;
         } else {
            Su25Assembly a = s.assembly();
            Su25Airframe airframe = a.aircraft().airframe();
            return new AircraftAirfield.Subject(
               a.gear(), a.fuselagePose(), a.owner().physics(), 4.0, e.level().isClientSide ? 0.0 : s.mass(), LandingGrade.SU25, airframe::setWind
            );
         }
      } else if (e instanceof F16Entity f) {
         if (f.wreckStage().destroyed()) {
            return null;
         } else {
            F16Assembly a = f.assembly();
            F16Airframe airframe = a.aircraft().airframe();
            return new AircraftAirfield.Subject(
               a.gear(), a.fuselagePose(), a.owner().physics(), 4.0, e.level().isClientSide ? 0.0 : a.aircraft().totalMass(), LandingGrade.F16, airframe::setWind
            );
         }
      } else {
         return null;
      }
   }

   public static void tick(AircraftEntity e) {
      AircraftAirfield.Subject s;
      try {
         s = subject(e);
      } catch (RuntimeException var8) {
         return;
      }

      if (s != null) {
         Vec3 p = s.root().position();
         AirfieldWind.Sample wind = AirfieldWeather.windAt(e.level(), p.x(), p.y(), p.z());
         double share = 1.0;
         if (e.standsOnWheels()) {
            double g = e.groundSpeed();
            share = g <= 1.0 ? 0.0 : (g >= 3.0 ? 1.0 : (g - 1.0) / 2.0);
         }

         s.wind().accept(AirfieldWind.forAirframe(wind, s.scale()).multiply(share));
         if (!e.level().isClientSide && e.level() instanceof ServerLevel level) {
            watch(e, s, wind, level);
         }
      }
   }

   private static void watch(AircraftEntity e, AircraftAirfield.Subject s, AirfieldWind.Sample wind, ServerLevel level) {
      AircraftAirfield.Watch w = WATCHES.computeIfAbsent(e, x -> new AircraftAirfield.Watch());
      BodyState root = s.root();
      List<LandingGear.Leg> legs = s.gear().legs();
      Vec3 mid = Vec3.ZERO;
      int mains = 0;
      double gap = Double.POSITIVE_INFINITY;

      for (LandingGear.Leg leg : legs) {
         if (leg.spec().side() != 0) {
            mid = mid.add(leg.spec().wheel());
            mains++;
            Vec3 hub = s.world().state(leg.wheel()).centerOfMass();
            gap = Math.min(gap, hub.y() - leg.spec().wheelRadius() - groundTop(level, hub.x(), hub.y(), hub.z()));
         }
      }

      if (mains != 0) {
         Vec3 gear = root.worldPoint(mid.multiply(1.0 / mains));
         double vy = w.lastGear == null ? 0.0 : (gear.y() - w.lastGear.y()) * 20.0;
         Vec3 v = w.lastRoot == null ? Vec3.ZERO : root.position().subtract(w.lastRoot).multiply(20.0);
         w.lastGear = gear;
         w.lastRoot = root.position();
         double air = Math.hypot(Math.hypot(v.x() * s.scale() - wind.x(), v.z() * s.scale() - wind.z()), v.y() * s.scale());
         System.arraycopy(w.speeds, 0, w.speeds, 1, w.speeds.length - 1);
         w.speeds[0] = air;
         w.speedCount = Math.min(w.speeds.length, w.speedCount + 1);
         boolean contact = s.gear().weightOnWheels() || gap < 0.05;
         TouchdownWatch.Event event = w.touchdown.update(level.getGameTime() / 20.0, contact, Math.max(0.0, gap), vy);
         if (event == TouchdownWatch.Event.TOUCHDOWN) {
            double ias = 0.0;

            for (int i = 0; i < w.speedCount; i++) {
               ias += w.speeds[i];
            }

            ias /= Math.max(1, w.speedCount);
            double track = Math.atan2(v.x(), v.z());
            List<AirfieldSites.Site> sites = AirfieldSites.get(level).near(gear.x(), gear.z(), 3500.0, AirfieldSites.Kind.THRESHOLD, AirfieldSites.Kind.PAPI);
            ArrayList<Runway.Threshold> thresholds = new ArrayList<>();
            ArrayList<Runway.Light> papis = new ArrayList<>();

            for (AirfieldSites.Site site : sites) {
               if (site.kind() == AirfieldSites.Kind.THRESHOLD) {
                  thresholds.add(new Runway.Threshold(site.x(), site.z(), site.course()));
               } else {
                  papis.add(new Runway.Light(site.x(), site.z(), site.course()));
               }
            }

            LandingGrade.Position position = Runway.measure(gear.x(), gear.z(), track, thresholds, papis);
            w.pending = new LandingGrade.Touchdown(w.touchdown.sink(), s.type().sinkLimit(), ias, s.type().reference(s.mass()), position, false);
            LivingEntity pilot = e.getControllingPassenger();
            w.pilot = pilot == null ? null : pilot.getUUID();
            w.type = s.type().id();
         } else if (event == TouchdownWatch.Event.LANDED && w.pending != null) {
            LandingGrade.Touchdown t = w.pending;
            w.pending = null;
            LandingGrade.Result result = LandingGrade.grade(
               new LandingGrade.Touchdown(t.sink(), t.sinkLimit(), t.airspeed(), t.reference(), t.position(), w.touchdown.bounced())
            );
            report(level, w.pilot == null ? null : level.getServer().getPlayerList().getPlayer(w.pilot), w.type, result);
         }
      }
   }

   static double groundTop(Level level, double x, double y, double z) {
      MutableBlockPos pos = new MutableBlockPos(Math.floor(x), Math.floor(y), Math.floor(z));
      int i = 0;

      while (i < 5) {
         if (!level.isLoaded(pos)) {
            return Double.NEGATIVE_INFINITY;
         }

         VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
         if (!shape.isEmpty()) {
            double top = pos.getY() + shape.max(Axis.Y);
            if (top <= y + 0.05) {
               return top;
            }
         }

         i++;
         pos.move(Direction.DOWN);
      }

      return Double.NEGATIVE_INFINITY;
   }

   private static String f(String format, Object... args) {
      return String.format(Locale.ROOT, format, args);
   }

   static void report(ServerLevel level, ServerPlayer pilot, String type, LandingGrade.Result r) {
      LandingGrade.Touchdown t = r.touchdown();
      LandingGrade.Position p = t.position();

      MutableComponent line = Component.translatable("landing.ivf.grade." + r.grade().key()).withStyle(switch (r.grade()) {
         case EXCELLENT -> ChatFormatting.GREEN;
         case GOOD -> ChatFormatting.AQUA;
         case FIRM -> ChatFormatting.YELLOW;
         case HARD -> ChatFormatting.RED;
         case WAVE_OFF -> ChatFormatting.GOLD;
      });
      MutableComponent head = Component.translatable("landing.ivf.head", new Object[]{Component.translatable("landing.ivf.type." + type), line});
      List<LandingGrade.Remark> faults = LandingGrade.faults(r);
      if (!faults.isEmpty()) {
         MutableComponent why = Component.empty();

         for (int i = 0; i < faults.size(); i++) {
            if (i > 0) {
               why.append(", ");
            }

            why.append(Component.translatable("landing.ivf.remark." + faults.get(i).key()));
         }

         head.append(Component.literal(" — ")).append(why);
      }

      MutableComponent numbers = Component.translatable(
            "landing.ivf.numbers.sink", new Object[]{f("%.1f", t.sink()), f("%.0f", 100.0 * t.sink() / t.sinkLimit()), f("%.2f", t.sinkLimit())}
         )
         .append(" · ")
         .append(
            Component.translatable(
               "landing.ivf.numbers.speed", new Object[]{f("%.0f", t.airspeed() * 3.6), f("%.0f", t.reference() * 3.6), f("%+.0f", 100.0 * r.speedError())}
            )
         );
      if (p == null) {
         numbers.append(" · ").append(Component.translatable("landing.ivf.numbers.no_runway"));
      } else {
         numbers.append(" · ")
            .append(
               p.along() < 0.0
                  ? Component.translatable("landing.ivf.numbers.short", new Object[]{f("%.0f", -p.along())})
                  : Component.translatable("landing.ivf.numbers.along", new Object[]{f("%.0f", p.along()), f("%.0f", p.aim())})
            );
         if (Double.isFinite(p.lateral())) {
            numbers.append(" · ")
               .append(
                  Component.translatable(
                     "landing.ivf.numbers.lateral",
                     new Object[]{
                        f("%.1f", Math.abs(p.lateral())), Component.translatable(p.lateral() >= 0.0 ? "landing.ivf.side.right" : "landing.ivf.side.left")
                     }
                  )
               );
         }
      }

      String log = f(
         "%s %s: sink %.2f m/s (limit %.2f), IAS %.1f km/h (ref %.1f), %s, bounce %b",
         type,
         r.grade(),
         t.sink(),
         t.sinkLimit(),
         t.airspeed() * 3.6,
         t.reference() * 3.6,
         p == null ? "no runway" : f("along %.1f m (aim %.0f), lateral %.1f m", p.along(), p.aim(), p.lateral()),
         t.bounced()
      );
      GIVEN.add(log);
      LoggerFactory.getLogger("ivf").info("IVF landing: {}{}", pilot == null ? "(no pilot) " : pilot.getGameProfile().getName() + " ", log);
      if (pilot != null) {
         pilot.sendSystemMessage(head);
         pilot.sendSystemMessage(numbers.withStyle(ChatFormatting.GRAY));
         keep(pilot, type, r, level.getGameTime());
      }
   }

   static void keep(Player pilot, String type, LandingGrade.Result r, long time) {
      CompoundTag persisted = pilot.getPersistentData().getCompound("PlayerPersisted");
      ListTag list = persisted.getList("IvfLandings", 10);
      LandingGrade.Touchdown t = r.touchdown();
      LandingGrade.Position p = t.position();
      CompoundTag c = new CompoundTag();
      c.putLong("time", time);
      c.putLong("date", System.currentTimeMillis());
      c.putString("type", type);
      c.putString("grade", r.grade().key());
      c.putFloat("sink", (float)t.sink());
      c.putFloat("sinkLimit", (float)t.sinkLimit());
      c.putFloat("speed", (float)t.airspeed());
      c.putFloat("reference", (float)t.reference());
      c.putBoolean("bounce", t.bounced());
      if (p != null) {
         c.putFloat("along", (float)p.along());
         c.putFloat("aim", (float)p.aim());
         if (Double.isFinite(p.lateral())) {
            c.putFloat("lateral", (float)p.lateral());
         }
      }

      c.putString("remarks", String.join(",", r.remarks().stream().map(LandingGrade.Remark::key).toList()));
      list.add(c);

      while (list.size() > 20) {
         list.remove(0);
      }

      persisted.put("IvfLandings", list);
      pilot.getPersistentData().put("PlayerPersisted", persisted);
   }

   public static ListTag landings(Player player) {
      return player.getPersistentData().getCompound("PlayerPersisted").getList("IvfLandings", 10);
   }

   private record Subject(LandingGear gear, BodyState root, PhysicsWorld world, double scale, double mass, LandingGrade.Type type, Consumer<Vec3> wind) {
   }

   private static final class Watch {
      final TouchdownWatch touchdown = new TouchdownWatch();
      Vec3 lastGear;
      Vec3 lastRoot;
      double[] speeds = new double[3];
      int speedCount;
      LandingGrade.Touchdown pending;
      UUID pilot;
      String type;
   }
}
