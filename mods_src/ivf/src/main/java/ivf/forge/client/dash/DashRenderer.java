package ivf.forge.client.dash;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.aircraft.ah1z.Ah1zDrive;
import ivf.aircraft.fuel.FuelTankSpec;
import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.aircraft.mi8.Mi8Drive;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.Ah1zNetwork;
import ivf.forge.aircraft.ah1z.client.Ah1zThermal;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.helictl.client.HelicopterClient;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.aircraft.mi8.Mi8Network;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.preflight.PreflightState;
import ivf.forge.client.IrisCompat;
import ivf.forge.client.RadioClient;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSteeringVisual;
import ivf.humvee.PitBikeSpec;
import ivf.humvee.bike.BikeVisual;
import ivf.humvee.dash.CabinDash;
import ivf.humvee.dash.DashPainter;
import ivf.humvee.dash.RadioPanel;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;

public final class DashRenderer {
   private static final ResourceLocation TEXTURE = new ResourceLocation("ivf", "textures/dash/dash.png");
   private static final RenderType LAYER = RenderType.entityCutoutNoCull(TEXTURE);
   static final double REACH = 12.0;
   private static final boolean OFF = Boolean.getBoolean("ivf.dash.off");
   private static final float SU25_FUEL = (float)(
      FuelTankSpec.FUSELAGE_FORWARD.capacity()
         + FuelTankSpec.FUSELAGE_CONSUMABLE.capacity()
         + FuelTankSpec.WING_LEFT.capacity()
         + FuelTankSpec.WING_RIGHT.capacity()
   );
   private static final Map<Entity, DashRenderer.State> STATES = new WeakHashMap<>();
   private static final DashPainter PAINTER = new DashPainter();
   private static final DashPainter.Readings READ = new DashPainter.Readings();
   private static final Matrix4f HULL = new Matrix4f();
   private static final Quaternionf ROTATION = new Quaternionf();
   private static final Quaternionf BACK = new Quaternionf();
   private static final Vector3f EYE = new Vector3f();
   private static final Vector3f SIDE = new Vector3f();
   private static final Vector3f UP = new Vector3f();
   private static final DashPainter.Sink SINK = DashRenderer::vertex;
   private static VertexConsumer out;
   private static Pose pose;
   private static int light;
   private static int panelLight;
   private static float sideX;
   private static float sideY;
   private static float sideZ;
   private static boolean broken;
   private static int drawn;
   private static CabinDash.Cluster last;
   private static final double RADIO_REACH = 1.9;

   private DashRenderer() {
   }

   public static void invalidate() {
      STATES.clear();
      broken = false;
      last = null;
   }

   static int quads() {
      return drawn;
   }

   public static boolean works() {
      return !OFF && !broken;
   }

   public static boolean speedometer(Entity entity) {
      if (!works()) {
         return false;
      } else {
         DashRenderer.State state = state(entity);
         return state != null && state.speed;
      }
   }

   static double[] look(int face) {
      if (last != null && drawn != 0 && face < last.faces().size()) {
         Vec3 c = last.faces().get(face).centre();
         double x = c.x() - EYE.x;
         double y = c.y() - EYE.y;
         double z = c.z() - EYE.z;
         return new double[]{Math.toDegrees(Math.atan2(x, z)), Math.toDegrees(Math.atan2(y, Math.hypot(x, z)))};
      } else {
         return null;
      }
   }

   static String lastReadings() {
      DashPainter.Readings r = READ;
      return String.format(
         Locale.ROOT,
         "power %b running %b lit %b speed %.1f revs %.2f gear %s fuel %.2f temp %.2f ias %.0f alt %.0f heading %.0f pitch %.0f roll %.0f rotor %.2f engines %.2f %.2f lamps %s",
         r.power,
         r.running,
         r.lit,
         r.speed,
         r.revs,
         r.gear,
         r.fuel,
         r.temp,
         r.airspeed,
         r.altitude,
         r.heading,
         r.pitch,
         r.roll,
         r.rotor,
         r.left,
         r.right,
         Integer.toBinaryString(r.lamps)
      );
   }

   public static void draw(
      Entity entity, float partial, RenderAssembly.Frame frame, PoseStack stack, Vec3 anchor, Vec3 camera, MultiBufferSource buffers, int packed
   ) {
      if (!OFF && !broken && !IrisCompat.shadowPass() && !Ah1zThermal.maskPass()) {
         double ax = anchor.x() - camera.x();
         double ay = anchor.y() - camera.y();
         double az = anchor.z() - camera.z();
         if (!(ax * ax + ay * ay + az * az > 576.0)) {
            try {
               String body = body(entity);
               if (body == null) {
                  return;
               }

               DashRenderer.State state = state(entity);
               if (state == null) {
                  return;
               }

               BodyState hull = frame.snapshot().bodies().get(body);
               if (hull == null) {
                  return;
               }

               Quat q = hull.rotation();
               Vec3 p = hull.position();
               ROTATION.set((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w());
               EYE.set((float)(camera.x() - p.x()), (float)(camera.y() - p.y()), (float)(camera.z() - p.z())).rotate(ROTATION.conjugate(BACK));
               Vec3 c = state.cluster.faces().get(0).centre();
               double dx = EYE.x - c.x();
               double dy = EYE.y - c.y();
               double dz = EYE.z - c.z();
               if (!(dx * dx + dy * dy + dz * dz > 144.0)) {
                  READ.clear();
                  read(entity, hull, dark(entity, partial, packed));
                  if (state.radio) {
                     point(entity, state.cluster);
                     RadioClient.panel(entity, READ);
                  }

                  long now = System.nanoTime();
                  float dt = state.nanos == 0L ? 0.0F : Math.min(0.1F, (float)(now - state.nanos) * 1.0E-9F);
                  state.nanos = now;
                  float hot = READ.temp;
                  if (state.heat < 0.0F) {
                     state.heat = hot;
                  }

                  state.heat = state.heat + (hot - state.heat) * (1.0F - (float)Math.exp(-dt * (hot > state.heat ? 0.5F : 0.12F)));
                  READ.temp = state.heat;
                  state.live.step(state.cluster, READ, dt);
                  Quat turn = null;
                  Vec3 shift = null;
                  if (entity instanceof HumveeEntity h && state.cluster.faces().get(0).steered() && steered(h, state, body, frame.snapshot().bodies())) {
                     if (h.variant().family().equals("pitbike")) {
                        turn = BikeVisual.forkRotation(frame.snapshot().bodies(), body, state.knuckles.get(0).body());
                        shift = PitBikeSpec.STEERING_PIVOT.subtract(turn.rotate(PitBikeSpec.STEERING_PIVOT));
                     } else {
                        RenderAssembly.LocalPose bars = HumveeSteeringVisual.pose(HumveeSteeringVisual.of(h.variant()), frame.snapshot(), body, state.knuckles);
                        turn = bars.rotation();
                        shift = bars.offset();
                     }
                  }

                  pose = stack.last();
                  HULL.set(pose.pose()).translate((float)(p.x() - anchor.x()), (float)(p.y() - anchor.y()), (float)(p.z() - anchor.z())).rotate(ROTATION);
                  pose.normal().transform(UP.set(0.0F, 1.0F, 0.0F)).normalize();
                  sideZ = 9.0F;
                  sideY = 9.0F;
                  sideX = 9.0F;
                  light = packed;
                  panelLight = LightTexture.pack(Math.max(12, LightTexture.block(packed)), LightTexture.sky(packed));
                  out = buffers.getBuffer(LAYER);
                  last = state.cluster;
                  drawn = PAINTER.draw(state.cluster, state.live, READ, turn, shift, EYE.x, EYE.y, EYE.z, SINK);
                  return;
               }
            } catch (RuntimeException var37) {
               broken = true;
               LoggerFactory.getLogger(DashRenderer.class).error("IVF dash: drawing failed, off until the next reload", var37);
               return;
            } finally {
               out = null;
               pose = null;
            }
         }
      }
   }

   private static void point(Entity entity, CabinDash.Cluster cluster) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.player.getVehicle() == entity && mc.options.getCameraType().isFirstPerson()) {
         Vector3f l = mc.gameRenderer.getMainCamera().getLookVector();
         SIDE.set(l.x(), l.y(), l.z()).rotate(BACK.set(ROTATION).conjugate());
         RadioClient.pointed(RadioPanel.hit(cluster, new Vec3(EYE.x, EYE.y, EYE.z), new Vec3(SIDE.x, SIDE.y, SIDE.z), 1.9));
      }
   }

   private static void vertex(float x, float y, float z, float u, float v, int rgb, float glow, float nx, float ny, float nz) {
      int l = glow >= 1.05F
         ? 15728880
         : (
            glow <= 0.01F
               ? light
               : (
                  glow >= 0.95F
                     ? panelLight
                     : LightTexture.pack(Math.max(LightTexture.block(light), Math.round(12.0F * glow)), LightTexture.sky(light))
               )
         );
      Vector3f n = UP;
      if (glow < 1.05F) {
         if (nx != sideX || ny != sideY || nz != sideZ) {
            sideX = nx;
            sideY = ny;
            sideZ = nz;
            pose.normal().transform(SIDE.set(nx, ny, nz).rotate(ROTATION)).normalize();
         }

         n = SIDE;
      }

      Matrix4f m = HULL;
      out.vertex(
         m.m00() * x + m.m10() * y + m.m20() * z + m.m30(),
         m.m01() * x + m.m11() * y + m.m21() * z + m.m31(),
         m.m02() * x + m.m12() * y + m.m22() * z + m.m32(),
         (rgb >> 16 & 0xFF) / 255.0F,
         (rgb >> 8 & 0xFF) / 255.0F,
         (rgb & 0xFF) / 255.0F,
         1.0F,
         u,
         v,
         OverlayTexture.NO_OVERLAY,
         l,
         n.x(),
         n.y(),
         n.z()
      );
   }

   private static String body(Entity entity) {
      if (entity instanceof HumveeEntity h) {
         return h.rig().car().chassis().id();
      } else if (entity instanceof Bmp2Entity b) {
         return b.rig().hull().id();
      } else if (entity instanceof Su25Entity s) {
         return s.assembly().fuselage().id();
      } else if (entity instanceof F16Entity f) {
         return f.assembly().fuselage().id();
      } else if (entity instanceof Mi8Entity m) {
         return m.assembly().fuselage().id();
      } else {
         return entity instanceof Ah1zEntity a ? a.assembly().fuselage().id() : null;
      }
   }

   private static DashRenderer.State state(Entity entity) {
      DashRenderer.State state = STATES.get(entity);
      if (state != null) {
         return state;
      } else {
         String key = entity instanceof HumveeEntity h
            ? h.variant().family()
            : (
               entity instanceof Bmp2Entity b
                  ? "track:" + family(b.spec().modelId())
                  : (
                     entity instanceof Su25Entity
                        ? "air:su25"
                        : (entity instanceof F16Entity ? "air:f16" : (entity instanceof Mi8Entity ? "air:mi8" : "air:ah1z"))
                  )
            );
         CabinDash.Cluster cluster = CabinDash.of(key);
         if (cluster == null) {
            return null;
         } else {
            state = new DashRenderer.State(cluster);
            STATES.put(entity, state);
            return state;
         }
      }
   }

   private static boolean steered(HumveeEntity h, DashRenderer.State state, String root, Map<String, BodyState> bodies) {
      if (!root.equals(state.root)) {
         state.root = root;
         state.knuckles = h.rig()
            .car()
            .wheels()
            .stream()
            .filter(w -> w.steering() != null)
            .map(w -> new HumveeSteeringVisual.Knuckle(w.steering().knuckle().id(), w.definition().hub().x()))
            .toList();
      }

      for (int i = 0; i < state.knuckles.size(); i++) {
         if (!bodies.containsKey(state.knuckles.get(i).body())) {
            return false;
         }
      }

      return !state.knuckles.isEmpty();
   }

   private static String family(String model) {
      int colon = model.indexOf(58);
      return colon < 0 ? model : model.substring(0, colon);
   }

   private static boolean dark(Entity entity, float partial, int packed) {
      float sky = entity.level() instanceof ClientLevel level ? Math.max(0.0F, (level.getSkyDarken(partial) - 0.2F) / 0.8F) : 1.0F;
      return Math.max(LightTexture.block(packed) / 15.0F * 0.8F, LightTexture.sky(packed) / 15.0F * sky) < 0.5F;
   }

   private static void read(Entity entity, BodyState hull, boolean dark) {
      if (entity instanceof HumveeEntity h) {
         wheeled(h, dark);
      } else if (entity instanceof Bmp2Entity b) {
         tracked(b, dark);
         Vec3 ahead = hull.rotation().rotate(Vec3.Z);
         READ.heading = (float)Math.toDegrees(Math.atan2(ahead.x(), -ahead.z()));
      } else if (entity instanceof AircraftEntity e) {
         aircraft(e, hull, dark);
      }
   }

   private static void engine(boolean running, double revs, double warmth, boolean failed, float fuel, double capacity, boolean parking) {
      DashPainter.Readings r = READ;
      r.running = running;
      r.revs = running ? (float)revs : 0.0F;
      r.fuel = (float)(fuel / Math.max(1.0, capacity));
      r.temp = failed ? 0.97F : (running ? (float)(0.1 + 0.4 * warmth + 0.1 * revs) : 0.08F);
      r.volt = running ? 0.6F + 0.06F * Math.min(1.0F, r.revs * 2.0F) : 0.42F;
      r.oil = running ? 0.34F + 0.38F * r.revs : 0.0F;
      r.air = running ? 0.72F : 0.55F;
      r.lamp(CabinDash.Lamp.ENGINE, failed);
      r.lamp(CabinDash.Lamp.CHARGE, !running);
      r.lamp(CabinDash.Lamp.PARK, parking);
      r.lamp(CabinDash.Lamp.FUEL, r.fuel < 0.15F);
   }

   private static void wheeled(HumveeEntity h, boolean dark) {
      VehicleNetwork.State s = h.telemetry;
      DashPainter.Readings r = READ;
      boolean lights = h.lightMode().on();
      if (s == null) {
         r.power = lights;
         r.lit = lights;
      } else {
         boolean own = h.ownGearbox();
         HumveeRig rig = h.rig();
         boolean reverse = own ? rig.engine().reverse() : s.reverse();
         boolean low = own ? rig.engine().lowRange() : s.lowRange();
         int gear = own ? rig.output().gear() : s.gear();
         engine(
            s.running(),
            (own ? rig.output().rpm() : s.rpm()) / h.variant().profile().powertrain().limitRpm(),
            h.engineWarmth(),
            (s.broken() & HumveeDamage.Part.ENGINE.bit()) != 0 || h.hydrolocked(),
            h.fuelLevel(),
            h.variant().fuel().capacity(),
            s.parking()
         );
         r.power = s.running() || lights;
         r.lit = lights || dark;
         r.speed = (float)Math.abs((own ? rig.speed() : s.speed()) * 3.6);
         r.gear = !s.running() ? 78 : (reverse ? 82 : (char)(48 + Math.max(1, Math.min(9, gear))));
         r.lamp(CabinDash.Lamp.LIGHTS, lights);
         r.lamp(CabinDash.Lamp.LOW, low);
      }
   }

   private static void tracked(Bmp2Entity b, boolean dark) {
      double speed = b.rig().speed();
      engine(b.running(), b.rpm(speed) / b.maxRpm(), b.engineWarmth(), b.driveLost(), b.fuelLevel(), b.spec().drive().fuel().capacity(), b.parking());
      DashPainter.Readings r = READ;
      r.power = b.running();
      r.lit = dark;
      r.speed = (float)Math.abs(speed * 3.6);
      r.gear = (char)(!b.running() ? 78 : (speed < -0.35 ? 82 : 68));
      r.lamp(CabinDash.Lamp.LIGHTS, dark);
   }

   private static void aircraft(AircraftEntity e, BodyState hull, boolean dark) {
      DashPainter.Readings r = READ;
      Quat q = hull.rotation();
      Vec3 ahead = q.rotate(Vec3.Z);
      Vec3 left = q.rotate(Vec3.X);
      Vec3 up = q.rotate(Vec3.Y);
      r.heading = (float)Math.toDegrees(Math.atan2(ahead.x(), -ahead.z()));
      r.pitch = (float)Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, ahead.y()))));
      r.roll = (float)Math.toDegrees(Math.atan2(left.y(), up.y()));
      r.volt = 0.62F;
      r.lit = dark;
      if (e instanceof Su25Entity a) {
         Su25Network.State s = a.shown();
         r.dead = a.wreckStage().destroyed();
         r.altitude = (float)(hull.centerOfMass().y() - 63.0);
         if (s == null) {
            return;
         }

         float fuel = 0.0F;

         for (float tank : s.fuel()) {
            fuel += tank;
         }

         PreflightState before = Preflight.state(a);
         r.running = s.enginesOn();
         r.power = s.enginesOn() || before != null && before.procedure && before.su25.powered();
         r.airspeed = s.indicatedAirspeed() * 3.6F;
         r.climb = (float)(hull.linearVelocity().y() * 4.0);
         r.left = s.spoolLeft();
         r.right = s.spoolRight();
         r.fuel = fuel / SU25_FUEL;
         r.temp = 0.12F + 0.55F * Math.max(r.left, r.right);
         r.oil = 0.7F * Math.max(r.left, r.right);
         if (!r.running) {
            r.volt = 0.42F;
         }

         int f = a.damageFlags();
         r.lamp(CabinDash.Lamp.FIRE, (f >> 22 & 3) != 0);
         r.lamp(CabinDash.Lamp.ENGINE, (f >> 24 & 3) != 0 || !s.enginesOn());
         r.lamp(CabinDash.Lamp.READY, s.gearPhase() == 0);
         r.lamp(CabinDash.Lamp.FUEL, r.fuel < 0.17F);
         r.lamp(CabinDash.Lamp.CHARGE, !s.enginesOn());
      } else if (e instanceof F16Entity a) {
         F16Network.State sx = a.shown();
         r.dead = a.wreckStage().destroyed();
         r.altitude = (float)(hull.centerOfMass().y() - 63.0);
         if (sx == null) {
            return;
         }

         PreflightState before = Preflight.state(a);
         r.running = sx.engineOn();
         r.power = sx.engineOn() || before != null && before.procedure && before.f16.powered();
         r.airspeed = sx.indicatedAirspeed() * 3.6F;
         r.climb = (float)(hull.linearVelocity().y() * 4.0);
         r.left = sx.rpm();
         r.right = Float.NaN;
         r.fuel = (float)(sx.fuel() / 3175.0);
         r.temp = 0.12F + 0.5F * sx.rpm() + 0.2F * sx.afterburner();
         r.oil = 0.7F * sx.rpm();
         if (!r.running) {
            r.volt = 0.42F;
         }

         int f = a.damageFlags();
         r.lamp(CabinDash.Lamp.FIRE, (f >> 22 & 1) != 0);
         r.lamp(CabinDash.Lamp.ENGINE, (f >> 23 & 1) != 0 || !sx.engineOn());
         r.lamp(CabinDash.Lamp.READY, sx.gearPhase() == 0);
         r.lamp(CabinDash.Lamp.FUEL, r.fuel < 0.12F);
         r.lamp(CabinDash.Lamp.PARK, sx.brakes() > 0.1F);
      } else if (e instanceof Mi8Entity a) {
         Mi8Network.State sxx = a.shown();
         r.dead = a.wrecked();
         if (sxx != null) {
            helicopter(e, hull, sxx.rotorRpm() / (float)Mi8Drive.ROTOR_RPM, sxx.engines(), sxx.gas(), sxx.fuel() / 2025.0F);
         }
      } else if (e instanceof Ah1zEntity ax) {
         Ah1zNetwork.State sxx = ax.shown();
         r.dead = ax.wrecked();
         if (sxx != null) {
            helicopter(e, hull, sxx.rotorRpm() / (float)Ah1zDrive.ROTOR_RPM, sxx.engines(), sxx.gas(), sxx.fuel() / 1250.0F);
         }
      }
   }

   private static void helicopter(AircraftEntity e, BodyState hull, float rotor, int[] engines, float[] gas, float fuel) {
      DashPainter.Readings r = READ;
      HelicopterInstruments i = HelicopterClient.instruments(e);
      Vec3 v = hull.linearVelocity();
      r.power = engines[0] != 0 || engines[1] != 0 || rotor > 0.15F;
      r.running = engines[0] == 2 || engines[1] == 2;
      r.rotor = rotor;
      r.left = gas[0];
      r.right = gas[1];
      r.fuel = fuel;
      r.airspeed = (float)Math.hypot(v.x(), v.z()) * 3.6F;
      r.altitude = (float)(hull.centerOfMass().y() - 63.0);
      r.climb = (float)v.y();
      r.temp = 0.1F + 0.55F * Math.max(gas[0], gas[1]);
      r.oil = 0.7F * Math.max(gas[0], gas[1]);
      if (!r.running) {
         r.volt = 0.42F;
      }

      boolean fire = false;
      if (i != null) {
         r.airspeed = Math.max(0.0F, i.indicatedAirspeed() * 3.6F);
         r.altitude = Float.isNaN(i.radarAltitude()) ? i.baroAltitude() : i.radarAltitude();
         r.climb = i.verticalSpeed();
         r.fuel = i.fuel() / Math.max(1.0F, i.fuelCapacity());
         r.temp = Math.max(i.turbineTemp(0), i.engineCount() > 1 ? i.turbineTemp(1) : 0.0F) / 1000.0F;
         fire = i.engineFires() != 0;
      }

      r.lamp(CabinDash.Lamp.FIRE, fire);
      r.lamp(CabinDash.Lamp.ENGINE, engines[0] != 2 || engines[1] != 2);
      r.lamp(CabinDash.Lamp.READY, engines[0] == 2 && engines[1] == 2 && rotor > 0.9F);
      r.lamp(CabinDash.Lamp.FUEL, r.fuel < 0.12F);
      r.lamp(CabinDash.Lamp.CHARGE, !r.running);
   }

   private static final class State {
      final CabinDash.Cluster cluster;
      final DashPainter.Live live;
      final boolean radio;
      final boolean speed;
      long nanos;
      float heat = -1.0F;
      String root;
      List<HumveeSteeringVisual.Knuckle> knuckles;

      State(CabinDash.Cluster cluster) {
         this.cluster = cluster;
         this.live = new DashPainter.Live(cluster);
         this.radio = RadioPanel.item(cluster) != null;
         this.speed = cluster.faces().stream().flatMap(f -> f.items().stream()).anyMatch(i -> i.gauge() == CabinDash.Gauge.SPEED);
      }
   }
}
