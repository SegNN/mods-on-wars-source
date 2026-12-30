package ivf.forge.aircraft.airfield;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import ivf.aircraft.airfield.AirfieldWind;
import ivf.aircraft.airfield.LandingGrade;
import ivf.aircraft.airfield.Papi;
import ivf.aircraft.airfield.Runway;
import ivf.aircraft.airfield.Windsock;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.f16.F16Commands;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.world.PhysicsWorld;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class AirfieldCommands {
   public static final double SU25_ALPHA = 7.0;
   public static final double F16_ALPHA = 11.0;

   private AirfieldCommands() {
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent e) {
      e.getDispatcher()
         .register(
            (LiteralArgumentBuilder)Commands.literal("ivf")
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("airfield")
                           .then(Commands.literal("wind").executes(c -> wind((CommandSourceStack)c.getSource()))))
                        .then(Commands.literal("landings").executes(c -> landings((CommandSourceStack)c.getSource()))))
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("approach").requires(s -> s.hasPermission(2)))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("su25").executes(c -> approach((CommandSourceStack)c.getSource(), false, 400)))
                                    .then(
                                       Commands.argument("distance", IntegerArgumentType.integer(60, 3000))
                                          .executes(c -> approach((CommandSourceStack)c.getSource(), false, IntegerArgumentType.getInteger(c, "distance")))
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("f16").executes(c -> approach((CommandSourceStack)c.getSource(), true, 400)))
                                 .then(
                                    Commands.argument("distance", IntegerArgumentType.integer(60, 3000))
                                       .executes(c -> approach((CommandSourceStack)c.getSource(), true, IntegerArgumentType.getInteger(c, "distance")))
                                 )
                           )
                     )
               )
         );
   }

   private static String f(String format, Object... args) {
      return String.format(Locale.ROOT, format, args);
   }

   private static int wind(CommandSourceStack source) {
      Vec3 p = source.getPosition();
      ServerLevel level = source.getLevel();
      if (!AirfieldWeather.windOn(level)) {
         source.sendSuccess(() -> Component.translatable("airfield.ivf.wind.calm_rule"), false);
         return 1;
      } else {
         AirfieldWind.Sample w = AirfieldWeather.windAt(level, p.x, p.y + 10.0, p.z);
         double gust = 0.0;

         for (int i = 0; i < 400; i += 4) {
            AirfieldWind.Conditions c = AirfieldWeather.conditions(level);
            gust = Math.max(
               gust,
               AirfieldWind.at(new AirfieldWind.Conditions(c.dayTime(), c.gameTime() + i, c.rain(), c.thunder(), false), p.x, p.z, 10.0).knots()
            );
         }

         double g = gust;
         source.sendSuccess(
            () -> Component.translatable(
               "airfield.ivf.wind.report",
               new Object[]{
                  f("%03.0f", w.fromDegrees()), f("%.0f", w.knots()), f("%.0f", g), f("%.1f", w.speed()), f("%.0f", 100.0 * Windsock.extension(w.knots()))
               }
            ),
            false
         );
         return 1;
      }
   }

   private static int landings(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      ListTag list = AircraftAirfield.landings(player);
      if (list.isEmpty()) {
         source.sendSuccess(() -> Component.translatable("landing.ivf.none"), false);
         return 0;
      } else {
         for (int i = Math.max(0, list.size() - 10); i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            source.sendSuccess(
               () -> Component.translatable(
                  "landing.ivf.entry",
                  new Object[]{
                     Component.translatable("landing.ivf.type." + c.getString("type")),
                     Component.translatable("landing.ivf.grade." + c.getString("grade")),
                     f("%.1f", c.getFloat("sink")),
                     f("%.0f", c.getFloat("speed") * 3.6),
                     c.contains("along") ? f("%.0f", c.getFloat("along")) : "—"
                  }
               ),
               false
            );
         }

         return list.size();
      }
   }

   private static int approach(CommandSourceStack source, boolean f16, int distance) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      ServerLevel level = source.getLevel();
      AircraftEntity e = approach(level, player.getX(), player.getZ(), -Math.toRadians(player.getYRot()), f16, distance);
      if (e == null) {
         throw new SimpleCommandExceptionType(Component.translatable("command.ivf_f16.no_room")).create();
      } else {
         source.sendSuccess(
            () -> Component.translatable("airfield.ivf.approach.placed", new Object[]{Component.translatable("landing.ivf.type." + (f16 ? "f16" : "su25")), distance}),
            false
         );
         return 1;
      }
   }

   public static AirfieldCommands.Final finalNear(ServerLevel level, double x, double z, double course) {
      AirfieldSites.Site best = null;
      double nearest = 3000.0;

      for (AirfieldSites.Site s : AirfieldSites.get(level).near(x, z, 3000.0, AirfieldSites.Kind.THRESHOLD)) {
         double d = Math.hypot(s.x() - x, s.z() - z);
         if (d < nearest) {
            nearest = d;
            best = s;
         }
      }

      double aim = 75.0;
      double c;
      double tx;
      double tz;
      if (best != null) {
         tx = best.x();
         tz = best.z();
         c = best.course();
         Runway.Threshold t = new Runway.Threshold(tx, tz, c);
         double sum = 0.0;
         int n = 0;

         for (AirfieldSites.Site sx : AirfieldSites.get(level).near(tx, tz, 1600.0, AirfieldSites.Kind.PAPI)) {
            double a = t.along(sx.x(), sx.z());
            if (a > 0.0 && a < 1500.0 && Math.abs(t.lateral(sx.x(), sx.z())) < 80.0 && Runway.angle(sx.course() + Math.PI, c) < 0.7) {
               sum += a;
               n++;
            }
         }

         if (n > 0) {
            aim = sum / n;
         }
      } else {
         tx = x;
         tz = z;
         c = course;
      }

      double ax = tx + Math.sin(c) * aim;
      double az = tz + Math.cos(c) * aim;
      int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(ax), (int)Math.floor(az));
      return new AirfieldCommands.Final(ax, ground, az, c);
   }

   public static AircraftEntity approach(ServerLevel level, double x, double z, double course, boolean f16, double distance) {
      AirfieldCommands.Final fin = finalNear(level, x, z, course);
      double c = fin.course();
      double gamma = Papi.SLOPE;
      double sx = fin.x() - Math.sin(c) * distance;
      double sz = fin.z() - Math.cos(c) * distance;
      double sy = fin.groundY() + distance * Math.tan(gamma);
      float yaw = (float)(-Math.toDegrees(c));
      AircraftEntity e;
      double scale;
      double reference;
      double alpha;
      if (f16) {
         F16Entity a = F16Entity.spawn(level, sx, sy, sz, yaw);
         if (a == null) {
            return null;
         }

         F16Commands.launch(a, yaw);
         e = a;
         scale = 4.0;
         reference = LandingGrade.F16.reference(a.assembly().aircraft().totalMass());
         alpha = 11.0;
      } else {
         Su25Entity a = Su25Entity.spawn(level, sx, sy, sz, yaw);
         if (a == null) {
            return null;
         }

         e = a;
         scale = 4.0;
         reference = LandingGrade.SU25.reference(a.mass());
         alpha = 7.0;
      }

      double speed = reference * 1.05 / scale;
      ivf.physics.math.Vec3 v = new ivf.physics.math.Vec3(
         Math.sin(c) * Math.cos(gamma) * speed, -Math.sin(gamma) * speed, Math.cos(c) * Math.cos(gamma) * speed
      );
      if (e instanceof Su25Entity s) {
         s.assembly().launchAlong(v);
      }

      VehicleWorld.Airborne assembly = e.assembly();
      PhysicsWorld world = (e instanceof Su25Entity s ? s.assembly().owner() : ((F16Entity)e).assembly().owner()).physics();
      BodyHandle rootHandle = e instanceof Su25Entity sxx ? sxx.assembly().fuselage() : ((F16Entity)e).assembly().fuselage();
      BodyState root = world.state(rootHandle);
      Quat target = Quat.axisAngle(ivf.physics.math.Vec3.Y, c)
         .multiply(Quat.axisAngle(new ivf.physics.math.Vec3(1.0, 0.0, 0.0), -Math.toRadians(alpha) + gamma));
      Quat turn = target.multiply(root.rotation().conjugate());

      for (BodyHandle b : assembly.bodies()) {
         BodyState st = world.state(b);
         ivf.physics.math.Vec3 p = root.position().add(turn.rotate(st.position().subtract(root.position())));
         Quat r = turn.multiply(st.rotation());
         world.restoreLoosePose(b, new BodyState(p, r, p.add(r.rotate(world.definition(b).mass().center())), v, ivf.physics.math.Vec3.ZERO, true));
      }

      return e;
   }

   public record Final(double x, double groundY, double z, double course) {
   }
}
