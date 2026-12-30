package ivf.forge.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.client.track.FallenTracks;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.GunLaying;
import ivf.humvee.HumveeLivery;
import ivf.humvee.RocketFlight;
import ivf.humvee.SightClearance;
import ivf.humvee.VehicleKit;
import ivf.humvee.VehiclePaints;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.QmpTread;
import ivf.physics.tracks.TosPackage;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.WorldSnapshot;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderLivingEvent.Post;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class Bmp2Client {
   static final KeyMapping HATCH = new SeatKeyMapping("key.ivf.bmp2_hatch", VehicleKeyContext.TRACKED, Type.KEYSYM, 72, "key.categories.ivf");
   static final KeyMapping OPTICS_KEY = new SeatKeyMapping("key.ivf.bmp2_optics", VehicleKeyContext.TRACKED, Type.KEYSYM, 79, "key.categories.ivf");
   private static final Map<LivingEntity, Bmp2Client.PassengerYaw> PASSENGER_YAWS = new IdentityHashMap<>();
   static boolean optics;
   private static final float PERISCOPE_YAW = 40.0F;
   private static final float PERISCOPE_UP = 12.0F;
   private static final float PERISCOPE_DOWN = 10.0F;
   private static final double[] OPTICS_FOV = new double[]{62.0, 12.0, 16.0};
   private static final Map<Bmp2Entity, Bmp2Client.Cached> MODELS = new WeakHashMap<>();
   private static final Map<Bmp2Entity, Bmp2Client.Cached> SIGHTS = new WeakHashMap<>();
   private static final Map<UUID, TrackedNetwork.State> PENDING = new LinkedHashMap<>();
   private static Bmp2Entity active;
   private static ClientLevel level;
   private static long sequence;
   private static boolean engineDown;
   private static boolean seatDown;
   private static float sentThrottle;
   private static float sentSteer;
   private static float sentYaw;
   private static float sentElevation;
   private static boolean sentBrake;
   private static boolean sentTrigger;
   private static Vec3 sentTarget;
   private static float lookYaw;
   private static float lockedYaw;
   private static int previousSeat = -1;
   private static final GunLaying.Lay STATION_LAY = new GunLaying.Lay();
   private static final int[] MARK = new int[2];
   private static final GunLaying.Lay SIGHT_LAY = new GunLaying.Lay();
   private static boolean markStop;
   private static Vec3 rocketHit;
   private static double rocketRange = Double.NaN;
   private static long rocketTick = -4611686018427387904L;
   private static final RocketFlight.Solution ROCKET_FCS = new RocketFlight.Solution();
   static final boolean TANK_WHEELS_STILL = true;
   private static final Set<String> BARREL_KIT_MESHES = Set.of("#Mstvol", "#stvolzagl", "#foliage_barrel", "#mangal_barrel");
   static final double CREW_SCALE = 0.8;

   @SubscribeEvent
   public static void keys(RegisterKeyMappingsEvent event) {
      event.register(HATCH);
      event.register(OPTICS_KEY);
   }

   public static KeyMapping hatchKey() {
      return HATCH;
   }

   public static void seated(LivingEntity person, float yaw, float partial) {
      PASSENGER_YAWS.put(person, new Bmp2Client.PassengerYaw(yaw, partial));
   }

   public static float bodyYaw(LivingEntity person, float original) {
      Bmp2Client.PassengerYaw p = PASSENGER_YAWS.get(person);
      return p == null ? original : p.yaw();
   }

   public static float headYaw(LivingEntity person, float original) {
      Bmp2Client.PassengerYaw p = PASSENGER_YAWS.get(person);
      return p != null && !BoardingClient.climbs(person)
         ? Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(p.partial(), person.yHeadRotO, person.yHeadRot) - p.yaw()), -85.0F, 85.0F)
         : original;
   }

   static boolean inSight(Bmp2Entity e, int seat) {
      return optics || e.seatLift(seat, e.assembly().binding().renderFrame(Minecraft.getInstance().getFrameTime()).snapshot()) < 0.5;
   }

   static void sight(GuiGraphics g, int width, int height) {
      Minecraft mc = Minecraft.getInstance();
      if (!mc.options.hideGui && mc.screen == null && mc.player != null && mc.player.getVehicle() instanceof Bmp2Entity e) {
         int var11 = e.seat(mc.player);
         TrackedSpec.RoofGun roof = e.spec().roofGun(var11);
         if (var11 == e.gunnerSeat() || roof != null) {
            int mode = Bmp2Optics.mode();
            if (mode != 1 && mode != 2) {
               GunSight.aimMark(g, width, height);
            }

            boolean marked = mark(width, height, MARK);
            Bmp2Weapons.Ammo load = roof == null ? e.weapons().selected() : null;
            if (load != null && load.group == Bmp2Weapons.Group.ROCKET) {
               if (marked) {
                  GunSight.gunMark(g, MARK[0], MARK[1], markStop);
               }

               rocketText(g, width, height);
            } else if (marked) {
               boolean guided = load != null && load.group == Bmp2Weapons.Group.MISSILE;
               if (guided && AtgmScope.shown() && !GunScope.ENABLED) {
                  AtgmScope.draw(g, width, height);
               }

               if (roof == null) {
                  AtgmClient.sight(g, width, height, e.getUUID(), guided ? MARK[0] : width / 2, guided ? MARK[1] : height / 2);
               }

               GunSight.gunMark(g, MARK[0], MARK[1], markStop);
            }
         }
      }
   }

   static boolean markStop() {
      return markStop;
   }

   static boolean mark(int width, int height, int[] out) {
      Minecraft mc = Minecraft.getInstance();
      markStop = false;
      if (mc.player != null && mc.player.getVehicle() instanceof Bmp2Entity e) {
         TrackedSpec.RoofGun var24 = e.spec().roofGun(e.seat(mc.player));
         Map bodies = e.assembly().binding().renderFrame(mc.getFrameTime()).snapshot().bodies();
         double vx = (e.getX() - e.xo) * 20.0;
         double vy = (e.getY() - e.yo) * 20.0;
         double vz = (e.getZ() - e.zo) * 20.0;
         boolean guided = false;
         Vec3 aim = GunSight.aimFresh() ? new Vec3(GunSight.aimX(), GunSight.aimY(), GunSight.aimZ()) : null;
         Vec3 muzzle;
         Vec3 direction;
         double speed;
         if (var24 == null) {
            Bmp2Weapons.Ammo ammo = e.weapons().selected();
            if (ammo == Bmp2Weapons.Ammo.SMOKE || (e.damageMask() & 24) != 0) {
               return false;
            }

            BodyState gun = (BodyState)bodies.get(e.rig().gun().id());
            BodyState hull = (BodyState)bodies.get(e.rig().hull().id());
            TrackedSpec.Turret t = e.spec().turret();
            muzzle = e.turretMuzzle(ammo)
               ? ((BodyState)bodies.get(e.rig().turret().id())).worldPoint(e.boreMuzzle(ammo))
               : gun.worldPoint(e.boreMuzzle(ammo).subtract(t.pivot()));
            direction = gun.rotation().rotate(Vec3.Z);
            if (ammo.group == Bmp2Weapons.Group.ROCKET) {
               return rocketMark(width, height, out, gun.worldPoint(e.layMuzzle(ammo).subtract(t.pivot())), direction, aim, vx, vy, vz);
            }

            speed = MountedWeapons.trackedSpeed(ammo);
            guided = ammo.group == Bmp2Weapons.Group.MISSILE;
            if (aim != null) {
               GunLaying.solveWorld(t.pivot(), e.boreMuzzle(ammo), hull.worldPoint(t.ring()), hull.rotation(), aim, SIGHT_LAY);
               markStop = SIGHT_LAY.elevation > t.elevation() + 0.05 || SIGHT_LAY.elevation < t.depression() - 0.05;
            }
         } else {
            BodyState turret = (BodyState)bodies.get(e.rig().turret().id());
            Vec3 pivot = turret.worldPoint(var24.pivot());
            if (aim == null) {
               return false;
            }

            GunLaying.solveWorld(Vec3.ZERO, Vec3.Z, pivot, turret.rotation(), aim, SIGHT_LAY);
            double elevation = Math.max(var24.depression(), Math.min(var24.elevation(), SIGHT_LAY.elevation));
            markStop = elevation != SIGHT_LAY.elevation;
            double[] d = GunLaying.worldDirection(turret.rotation(), SIGHT_LAY.yaw, elevation, new double[3]);
            direction = new Vec3(d[0], d[1], d[2]);
            muzzle = pivot.add(direction.multiply(var24.muzzle().subtract(var24.pivot()).length()));
            speed = MountedWeapons.trackedSpeed(e.weapons().roof().get(e.spec().roofGuns().indexOf(var24)));
         }

         GunSight.impact(
            mc.level, e, muzzle.x(), muzzle.y(), muzzle.z(), direction.x() * speed + vx, direction.y() * speed + vy, direction.z() * speed + vz, guided
         );
         return GunSight.project(mc.gameRenderer.getMainCamera(), GunSight.fov(), width, height, GunSight.impactX(), GunSight.impactY(), GunSight.impactZ(), out);
      } else {
         return false;
      }
   }

   static boolean atgmScope() {
      Minecraft mc = Minecraft.getInstance();
      return AtgmScope.shown()
         && mc.player != null
         && mc.player.getVehicle() instanceof Bmp2Entity e
         && e.seat(mc.player) == e.gunnerSeat()
         && e.weapons().selected().group == Bmp2Weapons.Group.MISSILE;
   }

   static double opticsMouseScale() {
      int mode = Bmp2Optics.mode();
      if (mode >= 0 && !GunScope.active()) {
         double base = ((Integer)Minecraft.getInstance().options.fov().get()).intValue();
         return Math.tan(Math.toRadians(opticsFov(mode)) / 2.0) / Math.tan(Math.toRadians(base) / 2.0);
      } else {
         return 1.0;
      }
   }

   static double opticsFov(int mode) {
      return OPTICS_FOV[mode];
   }

   private Bmp2Client() {
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         IEventBus bus = MinecraftForge.EVENT_BUS;
         bus.addListener(Bmp2Client.Events::tick);
         bus.addListener(Bmp2Client.Events::frame);
         bus.addListener(Bmp2Client.Events::camera);
         bus.addListener(EventPriority.LOWEST, Bmp2Client.Events::passenger);
         bus.addListener(EventPriority.LOWEST, Bmp2Client.Events::passengerPost);
         bus.addListener(Bmp2Client.Events::hand);
         bus.addListener(Bmp2Client.Events::interaction);
         bus.addListener(Bmp2Client.Events::fov);
      });
   }

   @SubscribeEvent
   public static void renderers(RegisterRenderers event) {
      for (Entry<TrackedSpec, RegistryObject<EntityType<Bmp2Entity>>> entry : VehicleRegistry.trackedTypes().entrySet()) {
         TrackedSpec spec = entry.getKey();
         event.<Bmp2Entity>registerEntityRenderer(
            entry.getValue().get(),
            c -> new ForgePhysicsModelRenderer<>(
               c,
               new ResourceLocation(VehiclePaints.of(spec.paintFamily()).get(0).texture()),
               (vehicle, partial) -> new ForgePhysicsModelRenderer.View(assembly(vehicle), vehicle.assembly().binding().renderFrame(partial.floatValue()))
            )
         );
      }

      TrackedNetwork.clientReceiver = state -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            if (mc.level.getEntity(state.entity()) instanceof Bmp2Entity e && e.getUUID().equals(state.uuid())) {
               e.assembly().receive(state);
            } else {
               PENDING.put(state.uuid(), state);

               while (PENDING.size() > 128) {
                  PENDING.remove(PENDING.keySet().iterator().next());
               }
            }
         }
      };
      TrackedNetwork.effectsReceiver = e -> ProjectileClient.schedule(e.effect(), x -> {
         BarrelHeat.shot(x);
         RoofGunVisual.shot(x);
         VehicleParticleClient.trackedEffect(x);
      });
      TrackedNetwork.projectileReceiver = ProjectileClient::receiveTracked;
      TrackedNetwork.lateReceiver = l -> VehicleParticleClient.trackedLate(l.effect(), l.elapsed());
   }

   private static RenderAssembly.Animation rocket(Bmp2Entity entity, int tube, Vec3 offset) {
      RenderAssembly.LocalPose shown = new RenderAssembly.LocalPose(offset, Quat.IDENTITY, true);
      RenderAssembly.LocalPose gone = new RenderAssembly.LocalPose(offset, Quat.IDENTITY, false);
      return frame -> entity.weapons().rounds(Bmp2Weapons.Ammo.TOS_220) >= tube ? shown : gone;
   }

   private static RenderAssembly.Animation ownGun(Bmp2Entity entity, Vec3 offset) {
      RenderAssembly.LocalPose shown = new RenderAssembly.LocalPose(offset, Quat.IDENTITY, true);
      RenderAssembly.LocalPose gone = new RenderAssembly.LocalPose(offset, Quat.IDENTITY, false);
      return frame -> Bmp2Optics.mode() == 1 && GunScope.ENABLED && Minecraft.getInstance().player.getVehicle() == entity ? gone : shown;
   }

   private static boolean rocketMark(int width, int height, int[] out, Vec3 muzzle, Vec3 axis, Vec3 aim, double vx, double vy, double vz) {
      Minecraft mc = Minecraft.getInstance();
      long tick = mc.level.getGameTime();
      if (tick - rocketTick >= 3L || tick < rocketTick) {
         rocketTick = tick;
         rocketHit = rocketImpact(mc.level, muzzle, axis, vx, vy, vz);
         if (aim != null) {
            double dx = aim.x() - muzzle.x();
            double dz = aim.z() - muzzle.z();
            rocketRange = Math.sqrt(dx * dx + dz * dz);
            RocketFlight.TOS.solve(rocketRange, aim.y() - muzzle.y(), RocketFlight.TOS.minElevation, ROCKET_FCS);
         } else {
            rocketRange = Double.NaN;
         }
      }

      markStop = !Double.isNaN(rocketRange) && !ROCKET_FCS.reachable;
      return rocketHit != null && GunSight.project(mc.gameRenderer.getMainCamera(), GunSight.fov(), width, height, rocketHit.x(), rocketHit.y(), rocketHit.z(), out);
   }

   static double rocketRange() {
      return rocketRange;
   }

   static String rocketTime() {
      return Double.isNaN(rocketRange) ? "" : String.format(Locale.ROOT, "%.1f С", ROCKET_FCS.time);
   }

   private static void rocketText(GuiGraphics g, int width, int height) {
      Minecraft mc = Minecraft.getInstance();
      boolean stop = markStop;
      if (!Double.isNaN(rocketRange)) {
         String text = stop
            ? I18n.get("hud.ivf.tos.out_of_range", new Object[]{(int)Math.round(rocketRange), (int)Math.round(RocketFlight.TOS.maxRange())})
            : I18n.get(
               "hud.ivf.tos.range",
               new Object[]{
                  (int)Math.round(rocketRange), String.format(Locale.ROOT, "%.1f", ROCKET_FCS.time), String.format(Locale.ROOT, "%.1f", ROCKET_FCS.elevation)
               }
            );
         g.drawString(mc.font, text, width / 2 - mc.font.width(text) / 2, height / 2 + 22, stop ? -20416 : -1638440, true);
      }
   }

   private static Vec3 rocketImpact(Level level, Vec3 muzzle, Vec3 axis, double vx, double vy, double vz) {
      RocketFlight flight = RocketFlight.TOS;
      Vec3 p = muzzle;
      double[] v = new double[]{axis.x() * flight.launchSpeed + vx, axis.y() * flight.launchSpeed + vy, axis.z() * flight.launchSpeed + vz};

      for (int age = 1; age <= 700; age++) {
         flight.step(age, v, 0);
         Vec3 next = p.add(new Vec3(v[0] / 20.0, v[1] / 20.0, v[2] / 20.0));
         BlockHitResult hit = level.clip(
            new ClipContext(
               new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z()),
               new net.minecraft.world.phys.Vec3(next.x(), next.y(), next.z()),
               Block.COLLIDER,
               Fluid.NONE,
               null
            )
         );
         if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
            net.minecraft.world.phys.Vec3 l = hit.getLocation();
            return new Vec3(l.x, l.y, l.z);
         }

         if (next.y() < level.getMinBuildHeight()) {
            return null;
         }

         p = next;
      }

      return null;
   }

   private static RenderAssembly.Animation lid(Bmp2Entity entity, Bmp2Rig.Hatch hatch) {
      return lid(hatch.spec().pivot().multiply(-1.0), Quat.IDENTITY);
   }

   private static RenderAssembly.Animation lid(Vec3 offset, Quat rotation) {
      RenderAssembly.LocalPose pose = new RenderAssembly.LocalPose(offset, rotation);
      return frame -> pose;
   }

   private static RenderAssembly.Animation spin(Bmp2Entity entity, Bmp2Rig.Roller roller, Vec3 local) {
      Bmp2Rig rig = entity.rig();
      int side = roller.side();
      int broken = side == 0 ? 1 : 2;
      double radius = entity.spec().gear().tread().radius()[roller.index()];
      RenderAssembly.LocalPose own = new RenderAssembly.LocalPose(local, Quat.IDENTITY);
      return "MBT".equals(entity.spec().role()) ? frame -> {
         Map<String, BodyState> bodies = frame.snapshot().bodies();
         BodyState hull = bodies.get(rig.hull().id());
         BodyState wheel = bodies.get(roller.body().id());
         if (hull != null && wheel != null) {
            Quat turn = wheel.rotation().conjugate().multiply(hull.rotation());
            return new RenderAssembly.LocalPose(turn.rotate(local), turn);
         } else {
            return own;
         }
      } : frame -> {
         if ((entity.damageMask() & broken) == 0 && radius > 0.01) {
            Map<String, BodyState> bodies = frame.snapshot().bodies();
            BodyState hull = bodies.get(rig.hull().id());
            BodyState wheel = bodies.get(roller.body().id());
            if (hull != null && wheel != null) {
               rig.tread().advance(frame.snapshot());
               Quat turn = wheel.rotation().conjugate().multiply(hull.rotation()).multiply(Quat.axisAngle(Vec3.X, rig.tread().travel(side) / radius));
               return new RenderAssembly.LocalPose(turn.rotate(local), turn);
            } else {
               return own;
            }
         } else {
            return own;
         }
      };
   }

   public static RenderAssembly assembly(Bmp2Entity entity) {
      ForgeModelResources resources = ForgeModelResources.get();
      Bmp2Rig rig = entity.rig();
      SightClearance sight = GunScope.clearance(entity);
      Map<Bmp2Entity, Bmp2Client.Cached> models = sight == SightClearance.WHOLE ? MODELS : SIGHTS;
      Bmp2Client.Cached cached = models.get(entity);
      if (cached != null
         && cached.sight == sight
         && cached.generation == resources.generation()
         && cached.rig == rig
         && cached.livery == entity.livery()
         && cached.kits == entity.kitMask()) {
         return cached.assembly;
      } else {
         try {
            TrackedSpec spec = entity.spec();
            TrackedSpec.Model model = spec.model();
            TrackedSpec.Turret turretSpec = spec.turret();
            ObjModel body = resources.model(model.body());
            ObjModel turret = resources.model(model.turret());
            ObjModel qmpLink = resources.model(model.link());
            ArrayList<ObjModel> links = new ArrayList<>();
            if (model.chainPads() != null) {
               for (String pad : model.chainPads()) {
                  links.add(resources.model(pad));
               }
            }

            VehiclePaints.Paint paint = VehiclePaints.paint(spec.paintFamily(), entity.livery()).orElse(VehiclePaints.of(spec.paintFamily()).get(0));
            RenderAssembly.Material material = new RenderAssembly.Material(paint.texture(), RenderAssembly.Pass.CUTOUT, false, false);
            RenderAssembly.Material panelMaterial = new RenderAssembly.Material(material.texture(), material.pass(), false, true);
            RenderAssembly.Material trackMaterial = new RenderAssembly.Material(model.linkTexture(), RenderAssembly.Pass.CUTOUT, false, false);
            ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();
            HashMap<String, Bmp2Rig.Roller> wheels = new HashMap<>();

            for (Bmp2Rig.Roller r : rig.rollers()) {
               String name = spec.wheelMesh(r.index(), r.side());
               if (name != null) {
                  for (String part : name.split("\\|")) {
                     wheels.put(part, r);
                  }
               }
            }

            Set<String> barrels = Set.of(turretSpec.barrelMesh().split("\\|"));
            Set<String> cradles = Set.of(turretSpec.cradleMesh().split("\\|"));
            RenderAssembly.Material turretMaterial = spec.turretTexture() == null
               ? material
               : new RenderAssembly.Material(spec.turretTexture(paint.slot() == HumveeLivery.SNOW), RenderAssembly.Pass.CUTOUT, false, false);
            RenderAssembly.Material turretPanel = spec.turretTexture() == null
               ? panelMaterial
               : new RenderAssembly.Material(spec.turretTexture(paint.slot() == HumveeLivery.SNOW), RenderAssembly.Pass.CUTOUT, false, true);
            boolean rockets = entity.weapons().carries(Bmp2Weapons.Ammo.TOS_220);
            Vec3 shift = model.bodyOffset();
            HashSet<String> kitMeshes = new HashSet<>();

            for (VehicleKit kit : entity.kits()) {
               kit.fit(entity.kitKey()).ifPresent(f -> kitMeshes.addAll(f.meshes()));
            }

            for (ObjModel.Mesh mesh : body.meshes()) {
               String name = mesh.name();
               if ((!hidden(model, name) || kitMeshes.contains(name))
                  && sight.draws(
                     name, false, kitMeshes.contains(name), rig.hatches().stream().anyMatch(h -> !h.spec().turret() && h.spec().mesh().equals(name))
                  )) {
                  if (kitMeshes.contains(name)) {
                     Optional<Bmp2Rig.Hatch> lid = rig.hatches().stream().filter(h -> !h.spec().turret() && h.spec().mesh().equals(kitHatch(name))).findFirst();
                     if (lid.isPresent()) {
                        Vec3 offset = shift.subtract(lid.get().spec().pivot());
                        bindings.add(
                           new RenderAssembly.Binding(body, mesh.id(), lid.get().body(), offset, Quat.IDENTITY, 1.0, panelMaterial, lid(offset, Quat.IDENTITY))
                        );
                     } else {
                        bindings.add(new RenderAssembly.Binding(body, mesh.id(), rig.hull(), shift, Quat.IDENTITY, 1.0, material));
                     }
                  } else {
                     Optional<Bmp2Rig.Hatch> hatch = rig.hatches().stream().filter(h -> !h.spec().turret() && h.spec().mesh().equals(name)).findFirst();
                     if (hatch.isPresent()) {
                        Bmp2Rig.Hatch h = hatch.get();
                        Vec3 offset = shift.subtract(h.spec().pivot());
                        bindings.add(
                           new RenderAssembly.Binding(body, mesh.id(), h.body(), offset, Quat.IDENTITY, 1.0, panelMaterial, lid(offset, Quat.IDENTITY))
                        );
                     } else {
                        String wheelName = name.endsWith("_1") && wheels.containsKey(name.substring(0, name.length() - 2))
                           ? name.substring(0, name.length() - 2)
                           : name;
                        Optional<Bmp2Rig.Roller> roller = Optional.ofNullable(wheels.get(wheelName));
                        if (roller.isPresent() && rig.lightweight()) {
                           Bmp2Rig.Roller rx = roller.get();
                           Vec3 local = shift.subtract(spec.visualWheel(rx.index(), rx.side()));
                           bindings.add(new RenderAssembly.Binding(body, mesh.id(), rx.body(), local, Quat.IDENTITY, 1.0, material, spin(entity, rx, local)));
                        } else {
                           bindings.add(
                              new RenderAssembly.Binding(
                                 body,
                                 mesh.id(),
                                 roller.map(Bmp2Rig.Roller::body).orElse(rig.hull()),
                                 roller.<Vec3>map(rx -> shift.subtract(spec.visualWheel(rx.index(), rx.side()))).orElse(shift),
                                 Quat.IDENTITY,
                                 1.0,
                                 material
                              )
                           );
                        }
                     }
                  }
               }
            }

            for (ObjModel.Mesh meshx : turret.meshes()) {
               if ((!hidden(model, meshx.name()) || kitMeshes.contains(meshx.name()))
                  && sight.draws(meshx.name(), true, kitMeshes.contains(meshx.name()), false)) {
                  Optional<Bmp2Rig.Hatch> hatch = rig.hatches().stream().filter(h -> h.spec().turret() && h.spec().mesh().equals(meshx.name())).findFirst();
                  boolean barrel = barrels.contains(meshx.name()) || BARREL_KIT_MESHES.contains(meshx.name());
                  boolean cradle = cradles.contains(meshx.name());
                  bindings.add(
                     new RenderAssembly.Binding(
                        turret,
                        meshx.id(),
                        hatch.isPresent() ? hatch.get().body() : (barrel ? rig.barrel() : (cradle ? rig.gun() : rig.turret())),
                        hatch.isPresent() ? hatch.get().spec().pivot().multiply(-1.0) : (!barrel && !cradle ? Vec3.ZERO : turretSpec.pivot().multiply(-1.0)),
                        Quat.IDENTITY,
                        1.0,
                        hatch.isPresent() ? turretPanel : turretMaterial,
                        hatch.isPresent()
                           ? lid(entity, hatch.get())
                           : (
                              rockets && barrel && TosPackage.tube(meshx.name()) > 0
                                 ? rocket(entity, TosPackage.tube(meshx.name()), turretSpec.pivot().multiply(-1.0))
                                 : (
                                    !barrel && !cradle
                                       ? RoofGunVisual.animation(entity, meshx.name(), Vec3.ZERO, Quat.IDENTITY)
                                       : ownGun(entity, turretSpec.pivot().multiply(-1.0))
                                 )
                           )
                     )
                  );
               }
            }

            for (TrackedSpec.Extra extra : model.extras()) {
               ObjModel part = resources.model(extra.model());

               for (ObjModel.Mesh meshxx : part.meshes()) {
                  if (!hidden(model, meshxx.name()) && sight.draws(meshxx.name(), true, false, false)) {
                     String name = extra.prefix() + meshxx.name();
                     Optional<Bmp2Rig.Hatch> hatch = rig.hatches().stream().filter(h -> h.spec().turret() && h.spec().mesh().equals(name)).findFirst();
                     if (extra.prefix().equals("tow_")) {
                        bindings.add(
                           new RenderAssembly.Binding(
                              part,
                              meshxx.id(),
                              rig.turret(),
                              extra.offset(),
                              Quat.IDENTITY,
                              1.0,
                              material,
                              Bmp2Client.TowLauncher.animation(entity, meshxx.name(), extra.offset())
                           )
                        );
                     } else {
                        Vec3 offset = hatch.isPresent() ? extra.offset().subtract(hatch.get().spec().pivot()) : extra.offset();
                        bindings.add(
                           new RenderAssembly.Binding(
                              part,
                              meshxx.id(),
                              hatch.isPresent() ? hatch.get().body() : rig.turret(),
                              offset,
                              extra.rotation(),
                              1.0,
                              hatch.isPresent() ? panelMaterial : material,
                              hatch.isPresent() ? lid(offset, extra.rotation()) : RoofGunVisual.animation(entity, name, offset, extra.rotation())
                           )
                        );
                     }
                  }
               }
            }

            for (VehicleKit kit : entity.kits()) {
               VehicleKit.Part part = kit.fit(entity.kitKey()).map(VehicleKit.Fit::part).orElse(null);
               if (part != null && sight.draws("", part.turret(), true, false)) {
                  ObjModel cage = resources.model(part.model());
                  RenderAssembly.Material cageMaterial = new RenderAssembly.Material(part.texture(entity.livery()), RenderAssembly.Pass.CUTOUT, false, false);

                  for (ObjModel.Mesh meshxxx : cage.meshes()) {
                     bindings.add(
                        new RenderAssembly.Binding(
                           cage,
                           meshxxx.id(),
                           part.turret() ? rig.turret() : rig.hull(),
                           part.turret() ? part.offset() : shift.add(part.offset()),
                           Quat.IDENTITY,
                           1.0,
                           cageMaterial
                        )
                     );
                  }
               }
            }

            for (Bmp2Rig.Shoe shoe : rig.shoes()) {
               ObjModel link = links.get(shoe.side());

               for (ObjModel.Mesh meshxxx : link.meshes()) {
                  if (!hidden(model, meshxxx.name())) {
                     bindings.add(new RenderAssembly.Binding(link, meshxxx.id(), shoe.body(), Vec3.ZERO, Quat.IDENTITY, 1.0, trackMaterial, frame -> {
                        var local=rig.padOffset(frame.snapshot(),shoe);
                        return new RenderAssembly.LocalPose(local.position(),local.rotation());
                     }));
                  }
               }
            }

            if (rig.lightweight()) {
               for (int side = 0; side < 2; side++) {
                  for (int index = 0; index < rig.tread().links(); index++) {
                     int lane = side;
                     int pad = index;
                     int broken = lane == 0 ? 1 : 2;

                     for (ObjModel.Mesh meshxxxx : qmpLink.meshes()) {
                        if (!hidden(model, meshxxxx.name())) {
                           bindings.add(new RenderAssembly.Binding(qmpLink, meshxxxx.id(), rig.hull(), Vec3.ZERO, Quat.IDENTITY, 1.0, trackMaterial, frame -> {
                              QmpTread.Pose pose;
                              if ((entity.damageMask() & broken) != 0) {
                                 pose = FallenTracks.link(entity, frame.snapshot(), lane, pad);
                              } else {
                                 pose = rig.tread().pose(frame.snapshot(), lane, pad);
                              }

                              return new RenderAssembly.LocalPose(pose.position(), pose.rotation());
                           }));
                        }
                     }
                  }
               }
            }

            RenderAssembly result = new RenderAssembly(bindings);
            models.put(entity, new Bmp2Client.Cached(resources.generation(), rig, entity.livery(), entity.kitMask(), sight, result));
            return result;
         } catch (IOException var34) {
            throw new IllegalStateException("Tracked vehicle resource of " + entity.spec(), var34);
         }
      }
   }

   static String kitHatch(String name) {
      String base = name.startsWith("#") ? name.substring(1) : name;
      if (base.endsWith("_mask")) {
         return base.substring(0, base.length() - 5);
      } else {
         return base.startsWith("M") && base.length() > 1 ? base.substring(1) : "";
      }
   }

   private static boolean hidden(TrackedSpec.Model model, String name) {
      return model.hides(name);
   }

   static Vec3 riderOrigin(Bmp2Entity e, Entity person, double partial) {
      BoardingClient.Place climbing = BoardingClient.place(person, partial);
      return climbing != null ? climbing.origin() : seatedOrigin(e, person, partial);
   }

   static Vec3 seatedOrigin(Bmp2Entity e, Entity person, double partial) {
      int index = e.seat(person);
      if (index < 0) {
         return null;
      } else {
         RenderAssembly.Frame frame = e.assembly().binding().renderFrame(partial);
         BodyState parent = frame.snapshot().bodies().get(e.turretSeat(index) ? e.rig().turret().id() : e.rig().hull().id());
         return seat(e, frame, index).add(parent.rotation().rotate(new Vec3(0.0, -0.6000000000000001, 0.0)));
      }
   }

   private static Vec3 seat(Bmp2Entity e, RenderAssembly.Frame frame, int index) {
      Bmp2Rig rig = e.rig();
      return e.turretSeat(index)
         ? frame.snapshot().bodies().get(rig.turret().id()).worldPoint(e.seatAnchor(index, frame.snapshot()).subtract(e.spec().turret().ring()))
         : frame.snapshot().bodies().get(rig.hull().id()).worldPoint(e.seatAnchor(index, frame.snapshot()));
   }

   static Bmp2Client.RiderFrame riderFrame(Bmp2Entity e, Entity person, double partial) {
      int index = e.seat(person);
      if (index < 0) {
         return null;
      } else {
         RenderAssembly.Frame frame = e.assembly().binding().renderFrame(partial);
         BodyState parent = frame.snapshot().bodies().get(e.turretSeat(index) ? e.rig().turret().id() : e.rig().hull().id());
         Quat orientation = parent.rotation().multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(e.spec().seat(index).yaw())));
         Vec3 forward = orientation.rotate(Vec3.Z);
         double yaw = -Math.atan2(forward.x(), forward.z());
         return new Bmp2Client.RiderFrame(riderOrigin(e, person, partial), orientation.multiply(Quat.axisAngle(Vec3.Y, yaw)), (float)Math.toDegrees(yaw));
      }
   }

   private record Cached(long generation, Bmp2Rig rig, HumveeLivery livery, int kits, SightClearance sight, RenderAssembly assembly) {
   }

   private static final class Events {
      private static long stationNanos;
      private static final GunLaying.Lay CAMERA_LAY = new GunLaying.Lay();

      static void tick(ClientTickEvent event) {
         if (event.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            if (Bmp2Client.level != mc.level) {
               Bmp2Client.MODELS.clear();
               Bmp2Client.SIGHTS.clear();
               Bmp2Client.PENDING.clear();
               Bmp2Client.PASSENGER_YAWS.clear();
               Bmp2Client.level = mc.level;
               Bmp2Client.active = null;
            }

            if (mc.level != null) {
               Bmp2Client.MODELS.keySet().removeIf(e -> e.isRemoved() || e.level() != mc.level);
               Bmp2Client.SIGHTS.keySet().removeIf(e -> e.isRemoved() || e.level() != mc.level);
               Iterator<Entry<UUID, TrackedNetwork.State>> it = Bmp2Client.PENDING.entrySet().iterator();

               while (it.hasNext()) {
                  TrackedNetwork.State state = it.next().getValue();
                  if (mc.level.getEntity(state.entity()) instanceof Bmp2Entity e && e.getUUID().equals(state.uuid())) {
                     e.assembly().receive(state);
                     it.remove();
                  }
               }

               Bmp2Entity current = mc.player != null && mc.player.getVehicle() instanceof Bmp2Entity e ? e : null;

               while (Bmp2Client.OPTICS_KEY.consumeClick()) {
                  if (current != null && mc.screen == null) {
                     Bmp2Client.optics = !Bmp2Client.optics;
                  }
               }

               while (Bmp2Client.HATCH.consumeClick()) {
                  if (current != null && mc.screen == null) {
                     TrackedNetwork.CHANNEL.sendToServer(new TrackedNetwork.HatchControl(current.getId()));
                  }
               }

               boolean eng = HumveeClient.engineKey().isDown();
               boolean cycle = WeaponClient.seatKey().isDown();
               if (current != Bmp2Client.active) {
                  Bmp2Client.active = current;
                  Bmp2Client.previousSeat = -1;
                  Bmp2Client.engineDown = eng;
                  Bmp2Client.seatDown = cycle;
               }

               if (current != null && current.seat(mc.player) != Bmp2Client.previousSeat) {
                  Bmp2Client.previousSeat = current.seat(mc.player);
                  Bmp2Client.lookYaw = 0.0F;
                  if (Bmp2Client.previousSeat == current.gunnerSeat()) {
                     WorldSnapshot snapshot = current.assembly().binding().renderFrame(1.0).snapshot();
                     BodyState root = snapshot.bodies().get(current.rig().hull().id());
                     BodyState gun = snapshot.bodies().get(current.rig().gun().id());
                     Vec3 f = root.rotation().conjugate().multiply(gun.rotation()).rotate(Vec3.Z);
                     Bmp2Client.lookYaw = (float)(-Math.toDegrees(Math.atan2(f.x(), f.z())));
                     mc.player.setXRot((float)(-Math.toDegrees(Math.asin(Mth.clamp(f.y(), -1.0, 1.0)))));
                  } else {
                     mc.player.setXRot(0.0F);
                     if (Bmp2Client.previousSeat >= 0) {
                        Bmp2Client.lookYaw = (float)current.spec().seat(Bmp2Client.previousSeat).yaw();
                     }
                  }

                  Bmp2Client.lockedYaw = current.getYRot() + Bmp2Client.lookYaw;
                  mc.player.setYRot(Bmp2Client.lockedYaw);
                  mc.player.yRotO = Bmp2Client.lockedYaw;
               }

               if (current == null) {
                  Bmp2Client.engineDown = eng;
                  Bmp2Client.seatDown = cycle;
               } else {
                  boolean station = current.seat(mc.player) == current.gunnerSeat() || current.spec().roofGun(current.seat(mc.player)) != null;
                  if (!station) {
                     Bmp2Client.lookYaw = Mth.wrapDegrees(Bmp2Client.lookYaw + Mth.wrapDegrees(mc.player.getYRot() - Bmp2Client.lockedYaw));
                     float yaw = Mth.wrapDegrees(current.getYRot() + Bmp2Client.lookYaw);
                     mc.player.yRotO = Mth.wrapDegrees(current.yRotO + Bmp2Client.lookYaw);
                     mc.player.setYRot(yaw);
                     mc.player.setYHeadRot(yaw);
                     Bmp2Client.lockedYaw = yaw;
                  }

                  boolean menu = mc.screen != null;
                  float throttle = menu ? 0.0F : (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
                  float steer = menu ? 0.0F : (mc.options.keyRight.isDown() ? 1 : 0) - (mc.options.keyLeft.isDown() ? 1 : 0);
                  TrackedSpec.Turret laying = current.spec().turret();
                  TrackedSpec.RoofGun roof = current.spec().roofGun(current.seat(mc.player));
                  Vec3 target = station ? VehicleAim.target() : null;
                  float aimYaw = Mth.wrapDegrees(-Bmp2Client.lookYaw);
                  float elevation = -mc.player.getXRot();
                  if (station && VehicleAim.mountLocal(mc.player, mc.player.getYRot(), mc.player.getXRot(), Bmp2Client.STATION_LAY)) {
                     aimYaw = (float)Bmp2Client.STATION_LAY.yaw;
                     elevation = (float)Bmp2Client.STATION_LAY.elevation;
                  }

                  elevation = Mth.clamp(
                     elevation, (float)(roof != null ? roof.depression() : laying.depression()), (float)(roof != null ? roof.elevation() : laying.elevation())
                  );
                  send(
                     current,
                     throttle,
                     steer,
                     menu || mc.options.keyJump.isDown(),
                     eng && !Bmp2Client.engineDown,
                     cycle && !Bmp2Client.seatDown,
                     Mth.wrapDegrees(aimYaw),
                     Mth.clamp(elevation, -20.0F, 80.0F),
                     !menu && mc.options.keyAttack.isDown(),
                     Bmp2Gunner.request(),
                     Bmp2Gunner.takeReload(),
                     target
                  );
                  Bmp2Client.engineDown = eng;
                  Bmp2Client.seatDown = cycle;
               }
            }
         }
      }

      static void frame(RenderTickEvent event) {
         if (event.phase == Phase.START) {
            Minecraft mc = Minecraft.getInstance();
            if (Bmp2Client.active != null && mc.level != null && mc.player != null && !mc.isPaused() && mc.player.getVehicle() == Bmp2Client.active) {
               boolean menu = mc.screen != null;
               float throttle = menu ? 0.0F : (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
               float steer = menu ? 0.0F : (mc.options.keyRight.isDown() ? 1 : 0) - (mc.options.keyLeft.isDown() ? 1 : 0);
               boolean brake = menu || mc.options.keyJump.isDown();
               boolean trigger = !menu && mc.options.keyAttack.isDown();
               if (throttle != Bmp2Client.sentThrottle || steer != Bmp2Client.sentSteer || brake != Bmp2Client.sentBrake || trigger != Bmp2Client.sentTrigger) {
                  send(
                     Bmp2Client.active,
                     throttle,
                     steer,
                     brake,
                     false,
                     false,
                     Bmp2Client.sentYaw,
                     Bmp2Client.sentElevation,
                     trigger,
                     Bmp2Gunner.request(),
                     false,
                     Bmp2Client.sentTarget
                  );
               }
            }
         }
      }

      private static void send(
         Bmp2Entity current,
         float throttle,
         float steer,
         boolean brake,
         boolean toggleEngine,
         boolean cycleSeat,
         float yaw,
         float elevation,
         boolean trigger,
         int ammo,
         boolean reload,
         Vec3 target
      ) {
         Bmp2Client.sentThrottle = throttle;
         Bmp2Client.sentSteer = steer;
         Bmp2Client.sentBrake = brake;
         Bmp2Client.sentYaw = yaw;
         Bmp2Client.sentElevation = elevation;
         Bmp2Client.sentTrigger = trigger;
         Bmp2Client.sentTarget = target;
         TrackedNetwork.CHANNEL
            .sendToServer(
               new TrackedNetwork.Controls(
                  current.getId(), Bmp2Client.sequence++, throttle, steer, brake, toggleEngine, cycleSeat, yaw, elevation, trigger, ammo, reload, target
               )
            );
      }

      static void camera(ComputeCameraAngles event) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.player.getVehicle() instanceof Bmp2Entity e && e.seat(mc.player) >= 0) {
            RenderAssembly.Frame frame = e.assembly().binding().renderFrame(event.getPartialTick());
            BodyState root = frame.snapshot().bodies().get(e.rig().hull().id());
            int seatIndex = e.seat(mc.player);
            if (seatIndex != e.gunnerSeat() && e.spec().roofGun(seatIndex) == null) {
               float offset = Mth.wrapDegrees(Bmp2Client.lookYaw + Mth.wrapDegrees(mc.player.getYRot() - Bmp2Client.lockedYaw));
               Quat view = root.rotation()
                  .multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(offset)))
                  .multiply(Quat.axisAngle(Vec3.X, Math.toRadians(mc.player.getXRot())));
               int index = e.seat(mc.player);
               BodyState parent = frame.snapshot().bodies().get(e.turretSeat(index) ? e.rig().turret().id() : e.rig().hull().id());
               TrackedSpec.Optics instruments = e.spec().optics();
               Vec3 anchor = Bmp2Client.seat(e, frame, index)
                  .add(parent.rotation().rotate(new Vec3(0.0, mc.player.getEyeHeight() * 0.8 + -0.6000000000000001, 0.0)));
               double lift = e.seatLift(index, frame.snapshot());
               boolean scope = Bmp2Client.optics && !event.getCamera().isDetached();
               if (scope && instruments.periscopes().containsKey(index)) {
                  float yaw = Mth.clamp(offset, -40.0F, 40.0F);
                  float tilt = Mth.clamp(mc.player.getXRot(), -12.0F, 10.0F);
                  view = root.rotation().multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(yaw))).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(tilt)));
                  anchor = root.worldPoint(instruments.periscopes().get(index));
               }

               if (e.turretSeat(index) && index != e.gunnerSeat()) {
                  view = parent.rotation()
                     .multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(offset)))
                     .multiply(Quat.axisAngle(Vec3.X, Math.toRadians(mc.player.getXRot())));
                  if (scope) {
                     anchor = parent.worldPoint(instruments.commanderEye());
                  }
               }

               if (index == e.gunnerSeat() && !event.getCamera().isDetached()) {
                  BodyState gun = frame.snapshot().bodies().get(e.rig().gun().id());
                  BodyState turret = frame.snapshot().bodies().get(e.rig().turret().id());
                  if (scope) {
                     Vec3 pivot = instruments.gunnerPivot();
                     Quat relative = turret.rotation().conjugate().multiply(gun.rotation());
                     view = gun.rotation();
                     anchor = turret.worldPoint(pivot.add(relative.rotate(instruments.gunnerEye().subtract(pivot))));
                  } else {
                     view = gun.rotation().slerp(view, lift);
                  }
               }

               ChaseCamera.Frame chase = event.getCamera().isDetached() && !mc.options.getCameraType().isMirrored()
                  ? ChaseCamera.update(e, root, offset, mc.player.getXRot())
                  : null;
               if (chase != null) {
                  view = chase.view();
                  anchor = chase.pivot();
               }

               Vec3 forward = view.rotate(Vec3.Z);
               if (event.getCamera().isDetached()) {
                  Vec3 delta = forward.multiply(
                     mc.options.getCameraType().isMirrored() ? 8.0 * ChaseCamera.zoom() : -(chase != null ? chase.distance() : 8.0 * ChaseCamera.zoom())
                  );
                  net.minecraft.world.phys.Vec3 start = new net.minecraft.world.phys.Vec3(anchor.x(), anchor.y(), anchor.z());
                  net.minecraft.world.phys.Vec3 end = start.add(delta.x(), delta.y(), delta.z());
                  BlockHitResult hit = mc.level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, mc.player));
                  net.minecraft.world.phys.Vec3 p = hit.getLocation();
                  anchor = new Vec3(p.x, p.y, p.z);
                  if (mc.options.getCameraType().isMirrored()) {
                     view = view.multiply(Quat.axisAngle(Vec3.Y, Math.PI));
                  }
               }

               forward = view.rotate(Vec3.Z);
               Vec3 up = view.rotate(Vec3.Y);
               double yaw = Math.atan2(-forward.x(), forward.z());
               double pitch = Math.asin(Mth.clamp(-forward.y(), -1.0, 1.0));
               Vec3 right = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
               double roll = Math.atan2(-up.dot(right), up.y() * Math.cos(pitch) - (up.x() * Math.sin(yaw) - up.z() * Math.cos(yaw)) * Math.sin(pitch));
               event.setYaw((float)Math.toDegrees(yaw));
               event.setPitch((float)Math.toDegrees(pitch));
               event.setRoll((float)Math.toDegrees(roll));
               Camera camera = event.getCamera();
               camera.rotation().set((float)view.x(), (float)view.y(), (float)view.z(), (float)view.w());
               camera.getLookVector().set((float)forward.x(), (float)forward.y(), (float)forward.z());
               camera.getUpVector().set((float)up.x(), (float)up.y(), (float)up.z());
               Vec3 left = view.rotate(Vec3.X);
               camera.getLeftVector().set((float)left.x(), (float)left.y(), (float)left.z());
               ((CameraPositionAccess)camera).ivfPosition(anchor.x(), anchor.y(), anchor.z());
            } else {
               stationCamera(event, mc, e, frame, seatIndex);
            }
         }
      }

      private static void stationCamera(ComputeCameraAngles event, Minecraft mc, Bmp2Entity e, RenderAssembly.Frame frame, int index) {
         Map<String, BodyState> bodies = frame.snapshot().bodies();
         BodyState hull = bodies.get(e.rig().hull().id());
         BodyState turret = bodies.get(e.rig().turret().id());
         TrackedSpec.Turret t = e.spec().turret();
         TrackedSpec.RoofGun roof = e.spec().roofGun(index);
         boolean gunner = roof == null;
         BodyState mount = gunner ? hull : turret;
         double low = gunner ? t.depression() : roof.depression();
         double high = gunner ? t.elevation() : roof.elevation();
         Camera camera = event.getCamera();
         boolean detached = camera.isDetached();
         boolean mirrored = detached && mc.options.getCameraType().isMirrored();
         long now = System.nanoTime();
         double dt = stationNanos == 0L ? 0.0 : Math.min(0.1, (now - stationNanos) / 1.0E9);
         stationNanos = now;
         VehicleAim.mount(e, mount.rotation(), low, high);
         if (!detached && !mc.isPaused()) {
            VehicleAim.ease(mc.player, dt);
         }

         float partial = (float)event.getPartialTick();
         float yaw = VehicleAim.lookYaw(mc.player, partial);
         float pitch = VehicleAim.lookPitch(mc.player, partial);
         Quat look = VehicleAim.view(yaw, pitch);
         Vec3 forward = look.rotate(Vec3.Z);
         TrackedSpec.Optics instruments = e.spec().optics();
         BodyState parent = e.turretSeat(index) ? turret : hull;
         Vec3 eye = Bmp2Client.seat(e, frame, index).add(parent.rotation().rotate(new Vec3(0.0, mc.player.getEyeHeight() * 0.8 + -0.6000000000000001, 0.0)));
         Vec3 sight;
         if (gunner) {
            GunLaying.Lay lay = VehicleAim.local(hull.rotation(), yaw, pitch, CAMERA_LAY);
            double elevation = Math.max(low, Math.min(high, lay.elevation));
            Quat laid = hull.rotation().multiply(Quat.axisAngle(Vec3.Y, Math.toRadians(lay.yaw)));
            Vec3 pivot = instruments.gunnerPivot();
            Vec3 inSight = hull.worldPoint(t.ring())
               .add(laid.rotate(pivot.add(Quat.axisAngle(Vec3.X, -Math.toRadians(elevation)).rotate(instruments.gunnerEye().subtract(pivot)))));
            sight = !Bmp2Client.optics && !(e.seatLift(index, frame.snapshot()) < 0.5) ? eye : inSight;
         } else {
            sight = Bmp2Client.optics ? turret.worldPoint(instruments.commanderEye()) : eye;
         }

         Vec3 anchor = sight;
         Vec3 rayOrigin = sight;
         Quat view = look;
         double skip = 0.0;
         if (detached) {
            Vec3 delta;
            Vec3 pivot;
            if (mirrored) {
               pivot = sight;
               delta = forward.multiply(8.0 * ChaseCamera.zoom());
               view = look.multiply(Quat.axisAngle(Vec3.Y, Math.PI));
            } else {
               ChaseCamera.Frame chase = ChaseCamera.gunner(e, hull, look);
               pivot = chase.pivot();
               delta = forward.multiply(-chase.distance());
            }

            net.minecraft.world.phys.Vec3 start = new net.minecraft.world.phys.Vec3(pivot.x(), pivot.y(), pivot.z());
            BlockHitResult hit = mc.level
               .clip(new ClipContext(start, start.add(delta.x(), delta.y(), delta.z()), Block.COLLIDER, Fluid.NONE, mc.player));
            net.minecraft.world.phys.Vec3 p = hit.getLocation();
            anchor = new Vec3(p.x, p.y, p.z).subtract(delta.normalized().multiply(0.1));
            if (!mirrored) {
               rayOrigin = anchor;
               skip = Math.max(0.0, pivot.subtract(anchor).dot(forward));
            }
         }

         Vec3 viewForward = view.rotate(Vec3.Z);
         Vec3 up = view.rotate(Vec3.Y);
         double viewYaw = Math.atan2(-viewForward.x(), viewForward.z());
         double viewPitch = Math.asin(Mth.clamp(-viewForward.y(), -1.0, 1.0));
         Vec3 right = new Vec3(Math.cos(viewYaw), 0.0, Math.sin(viewYaw));
         double roll = Math.atan2(
            -up.dot(right), up.y() * Math.cos(viewPitch) - (up.x() * Math.sin(viewYaw) - up.z() * Math.cos(viewYaw)) * Math.sin(viewPitch)
         );
         event.setYaw((float)Math.toDegrees(viewYaw));
         event.setPitch((float)Math.toDegrees(viewPitch));
         event.setRoll((float)Math.toDegrees(roll));
         camera.rotation().set((float)view.x(), (float)view.y(), (float)view.z(), (float)view.w());
         camera.getLookVector().set((float)viewForward.x(), (float)viewForward.y(), (float)viewForward.z());
         camera.getUpVector().set((float)up.x(), (float)up.y(), (float)up.z());
         Vec3 left = view.rotate(Vec3.X);
         camera.getLeftVector().set((float)left.x(), (float)left.y(), (float)left.z());
         ((CameraPositionAccess)camera).ivfPosition(anchor.x(), anchor.y(), anchor.z());
         GunSight.aim(mc.level, e, rayOrigin.x(), rayOrigin.y(), rayOrigin.z(), forward.x(), forward.y(), forward.z(), skip);
      }

      static void passenger(Pre<?, ?> event) {
         if (event.getEntity().getVehicle() instanceof Bmp2Entity e && e.seat(event.getEntity()) >= 0) {
            int index = e.seat(event.getEntity());
            RenderAssembly.Frame frame = e.assembly().binding().renderFrame(event.getPartialTick());
            BodyState parent = frame.snapshot().bodies().get(e.turretSeat(index) ? e.rig().turret().id() : e.rig().hull().id());
            Quat orientation = parent.rotation().multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(e.spec().seat(index).yaw())));
            Vec3 forward = orientation.rotate(Vec3.Z);
            float bodyYaw = (float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z())));
            Quat yaw = Quat.axisAngle(Vec3.Y, -Math.toRadians(bodyYaw));
            Quat tilt = orientation.multiply(yaw.conjugate());
            LivingEntity person = event.getEntity();
            double a = event.getPartialTick();
            BoardingClient.Place climbing = BoardingClient.place(person, a);
            if (climbing != null) {
               tilt = climbing.tilt();
               bodyYaw = climbing.yaw();
            }

            Vec3 actual = Bmp2Client.riderOrigin(e, person, a);
            Vec3 old = new Vec3(
               Mth.lerp(a, person.xOld, person.getX()),
               Mth.lerp(a, person.yOld, person.getY()),
               Mth.lerp(a, person.zOld, person.getZ())
            );
            Vec3 delta = actual.subtract(old);
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(delta.x(), delta.y(), delta.z());
            pose.mulPose(new Quaternionf((float)tilt.x(), (float)tilt.y(), (float)tilt.z(), (float)tilt.w()));
            float s = climbing == null ? 0.8F : (float)climbing.scale();
            pose.scale(s, s, s);
            Bmp2Client.PASSENGER_YAWS.put(person, new Bmp2Client.PassengerYaw(bodyYaw, event.getPartialTick()));
         }
      }

      static void passengerPost(Post<?, ?> event) {
         if (Bmp2Client.PASSENGER_YAWS.remove(event.getEntity()) != null) {
            event.getPoseStack().popPose();
         }
      }

      static void interaction(InteractionKeyMappingTriggered event) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null
            && mc.player.getVehicle() instanceof Bmp2Entity e
            && (e.seat(mc.player) == e.gunnerSeat() || e.spec().roofGun(e.seat(mc.player)) != null)
            && event.isAttack()) {
            event.setCanceled(true);
            event.setSwingHand(false);
         }
      }

      static void fov(ComputeFov event) {
         int mode = Bmp2Optics.mode();
         if (mode >= 0 && !event.getCamera().isDetached() && !GunScope.active()) {
            event.setFOV(Bmp2Client.opticsFov(mode));
         }
      }

      static void hand(RenderHandEvent event) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.player.getVehicle() instanceof Bmp2Entity e && (e.seat(mc.player) == e.gunnerSeat() || Bmp2Optics.mode() >= 0)) {
            event.setCanceled(true);
         }
      }

      static {
         VehicleWorld.localInput(Bmp2Entity.class, entity -> {
            Minecraft mc = Minecraft.getInstance();
            if (entity instanceof Bmp2Entity tracked && mc.player != null && mc.player.getVehicle() == tracked && tracked.seat(mc.player) == 0) {
               boolean menu = mc.screen != null;
               float throttle = menu ? 0.0F : (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
               float steer = menu ? 0.0F : (mc.options.keyRight.isDown() ? 1 : 0) - (mc.options.keyLeft.isDown() ? 1 : 0);
               return new Bmp2Entity.PredictInput(throttle, steer, menu || mc.options.keyJump.isDown());
            } else {
               return null;
            }
         });
      }
   }

   private record PassengerYaw(float yaw, float partial) {
   }

   record RiderFrame(Vec3 origin, Quat tilt, float yaw) {
   }

   static final class TowLauncher {
      static final String PREFIX = "tow_";
      private static final Vec3 PIVOT = new Vec3(0.07114, -0.30545, 0.0);
      private static final Vec3 SHIELD = new Vec3(0.11679, 0.0506, 0.37654);

      static RenderAssembly.Animation animation(Bmp2Entity entity, String mesh, Vec3 place) {
         return frame -> {
            Map<String, BodyState> bodies = frame.snapshot().bodies();
            Bmp2Rig rig = entity.rig();
            Quat pitch = bodies.get(rig.turret().id()).rotation().conjugate().multiply(bodies.get(rig.gun().id()).rotation());
            Quat raise = Quat.axisAngle(Vec3.Z, Math.toRadians(90.0F * entity.launcherRaise(Minecraft.getInstance().getFrameTime())));
            Vec3 base = place.add(PIVOT).subtract(pitch.rotate(PIVOT));

            return switch (mesh) {
               case "turret" -> new RenderAssembly.LocalPose(base, pitch);
               case "shit_bgm" -> new RenderAssembly.LocalPose(place.add(PIVOT).add(pitch.rotate(raise.rotate(SHIELD).subtract(SHIELD).subtract(PIVOT))), pitch);
               case "tow" -> new RenderAssembly.LocalPose(base, pitch.multiply(raise), entity.weapons().towsInLauncher() >= 1);
               case "tow2" -> new RenderAssembly.LocalPose(base, pitch.multiply(raise), entity.weapons().towsInLauncher() >= 2);
               default -> new RenderAssembly.LocalPose(base, pitch.multiply(raise));
            };
         };
      }
   }
}
