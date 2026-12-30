package ivf.forge.aircraft.mi8.client;

import ivf.aircraft.mi8.Mi8Airframe;
import ivf.aircraft.mi8.Mi8DamageModel;
import ivf.aircraft.mi8.Mi8Drive;
import ivf.aircraft.mi8.Mi8Flight;
import ivf.aircraft.mi8.Mi8Geometry;
import ivf.aircraft.mi8.Mi8Loadout;
import ivf.aircraft.mi8.Mi8Part;
import ivf.aircraft.mi8.Mi8Points;
import ivf.aircraft.mi8.Mi8Stores;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.client.Su25Model;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.aircraft.frame.client.AircraftWreckLook;
import ivf.forge.aircraft.mi8.Mi8Assembly;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.aircraft.mi8.Mi8Network;
import ivf.forge.client.ForgeModelResources;
import ivf.forge.client.ForgePhysicsModelRenderer;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;

public final class Mi8Model {
   static final String STORE_MESHES = "ivf:objmodels/mi8/stores/";
   static final String STORE_SHEET = "ivf:textures/aircraft/stores_all.png";
   public static final String MODEL = "ivf:objmodels/mi8/mi8.obj";
   public static final String FACTORY_TEXTURE = "ivf:textures/mi8/mi8_camo.png";
   public static final String DISC_TEXTURE = "ivf:textures/qmp/ah1z/rotor_disc.png";
   public static final String LIGHT_TEXTURE = "ivf:textures/mi8/fx/lights.png";
   private static final double HUB_RADIUS = 1.2;
   private static final double TAIL_HUB_RADIUS = 0.3;
   private static final int BLADES = 5;
   private static final Set<String> CUT = Set.of("body", "MI_8", "anchors", "heattraps", "headlights", "headlights2", "headlights3");
   static final Vec3 NOSE_AXLE = new Vec3(0.0, 0.286, 2.748);
   private static final double MAIN_AXLE_Y = 0.415;
   private static final double MAIN_AXLE_Z = -2.447;
   private static final double MAIN_RADIUS = 0.511;
   private static final double NOSE_RADIUS = 0.347;
   private static final Vec3[] PEDAL_BOXES = new Vec3[]{
      new Vec3(0.7915, 1.519, 4.795), new Vec3(0.5445, 1.5205, 4.8165), new Vec3(0.7175, 1.47, 4.805), new Vec3(0.6185, 1.4705, 4.814)
   };
   private static final double[] TUBE_UV = new double[]{0.8374, 0.65088};
   private static final double[] GRIP_UV = new double[]{0.84229, 0.65088};
   private static final double[] FITTING_UV = new double[]{0.84717, 0.65088};
   private static final double[] RED_UV = new double[]{0.25, 0.5};
   private static final double[] WHITE_UV = new double[]{0.75, 0.5};
   private static final int CONING_LOW = -4;
   private static final int CONING_HIGH = 8;
   private static final RenderAssembly.LocalPose IN_PLACE = new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY);
   private static final RenderAssembly.LocalPose HIDDEN = new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY, false);
   private static final Map<Mi8Entity, Mi8Model.Cached> CACHE = new WeakHashMap<>();
   private static final Map<Mi8Entity, Mi8Model.Spin> SPIN = new WeakHashMap<>();
   private static ObjModel disc;
   private static final Map<String, ObjModel> SPLIT = new HashMap<>();
   private static long splitGeneration = -1L;
   private static final Vec3[] BLADE_DIRECTION = new Vec3[5];
   private static final Vec3[] OLEO_TOP = new Vec3[2];
   private static final Vec3[] OLEO_BOTTOM = new Vec3[2];
   private static final double[] BLADE_HEIGHT = new double[5];
   static volatile boolean steadyBeacon;
   private static final Quat MODELLED = shaft(Mi8Geometry.ROTOR_AXIS);
   private static final Quat SHAFT = shaft(new Vec3(0.0, Math.cos(Mi8Flight.DATA.rotor().shaftTilt()), Math.sin(Mi8Flight.DATA.rotor().shaftTilt())));
   private static final RenderAssembly.LocalPose TO_SHAFT = new RenderAssembly.LocalPose(
      MODELLED.conjugate().rotate(Mi8Geometry.ROTOR_HUB.multiply(-1.0)), MODELLED.conjugate()
   );
   private static final RenderAssembly.LocalPose FROM_SHAFT = new RenderAssembly.LocalPose(Mi8Geometry.ROTOR_HUB, SHAFT);
   private static final double TAIL_DISC_SCALE = 0.18332046332046334;
   private static final RenderAssembly.LocalPose TAIL_DISC = new RenderAssembly.LocalPose(
      new Vec3(0.85, Mi8Geometry.TAIL_ROTOR_HUB.y(), Mi8Geometry.TAIL_ROTOR_HUB.z()), Quat.axisAngle(Vec3.Z, -Math.PI / 2)
   );

   private Mi8Model() {
   }

   static void clear() {
      CACHE.clear();
      SPIN.clear();
      Mi8Animation.clear();
   }

   static ForgePhysicsModelRenderer.View view(Mi8Entity entity, float partial) {
      RenderAssembly.Frame frame = entity.assembly().binding().renderFrame(partial);
      spin(entity, frame.snapshot().bodies().get(entity.assembly().fuselage().id()));
      return AircraftWreckLook.view(entity, new ForgePhysicsModelRenderer.View(assembly(entity), frame));
   }

   private static void spin(Mi8Entity e, BodyState root) {
      Mi8Model.Spin s = SPIN.computeIfAbsent(e, k -> new Mi8Model.Spin());
      long now = System.nanoTime();
      double dt = s.nanos != 0L && !Minecraft.getInstance().isPaused() ? Math.max(0.0, Math.min(0.1, (now - s.nanos) * 1.0E-9)) : 0.0;
      s.nanos = now;
      Mi8Drive d = e.drive();
      s.main = (s.main + d.rotorRpm() * 2.0 * Math.PI / 60.0 * dt) % (Math.PI * 2);
      s.tail = (s.tail + d.tailRpm() * 2.0 * Math.PI / 60.0 * dt) % (Math.PI * 2);
      boolean ground = root != null && e.standsOnWheels();
      Mi8Animation.update(e, root, dt, ground);
      if (ground && dt > 0.0) {
         double roll = root.linearVelocity().dot(root.rotation().rotate(Vec3.Z));
         s.mainWheels = (s.mainWheels + roll / 0.511 * dt) % (Math.PI * 2);
         s.noseWheels = (s.noseWheels + Mi8Animation.noseRoll(e) / 0.347 * dt) % (Math.PI * 2);
      }
   }

   private static RenderAssembly.LocalPose castorPose(Mi8Entity e) {
      double c = Mi8Animation.castor(e);
      return c == 0.0 ? IN_PLACE : Mi8Animation.about(Mi8Animation.CASTOR_PIVOT, Quat.axisAngle(Vec3.Y, c));
   }

   private static RenderAssembly.LocalPose wheelPose(Mi8Entity e, Mi8Part leg) {
      Mi8Model.Spin s = SPIN.get(e);
      double a = s == null ? 0.0 : (leg == Mi8Part.GEAR_NOSE ? s.noseWheels : s.mainWheels);
      RenderAssembly.LocalPose turn = Mi8Animation.about(leg == Mi8Part.GEAR_NOSE ? NOSE_AXLE : new Vec3(0.0, 0.415, -2.447), Quat.axisAngle(Vec3.X, a));
      return leg == Mi8Part.GEAR_NOSE ? Mi8Animation.then(castorPose(e), turn) : turn;
   }

   private static RenderAssembly.LocalPose oleoPose(Mi8Entity e, Mi8Part leg, RenderAssembly.Frame frame) {
      int i = leg == Mi8Part.GEAR_LEFT ? 0 : 1;
      Vec3 top = OLEO_TOP[i];
      Vec3 bottom = OLEO_BOTTOM[i];
      Mi8Assembly a = e.assembly();
      if (top != null && a.airframe().attached(leg)) {
         Map<String, BodyState> bodies = frame.snapshot().bodies();
         BodyState fuselage = bodies.get(a.fuselage().id());
         BodyState foot = bodies.get(a.airframe().body(leg).id());
         if (fuselage != null && foot != null) {
            Vec3 now = fuselage.rotation().conjugate().rotate(foot.worldPoint(bottom).subtract(fuselage.position()));
            Vec3 from = bottom.subtract(top).normalized();
            Vec3 to = now.subtract(top).normalized();
            Vec3 axis = from.cross(to);
            double sine = axis.length();
            return sine < 1.0E-9 ? IN_PLACE : Mi8Animation.about(top, Quat.axisAngle(axis.multiply(1.0 / sine), Math.atan2(sine, from.dot(to))));
         } else {
            return IN_PLACE;
         }
      } else {
         return HIDDEN;
      }
   }

   public static double rotorAngle(Mi8Entity e) {
      Mi8Model.Spin s = SPIN.get(e);
      return s == null ? 0.0 : s.main;
   }

   public static double tailAngle(Mi8Entity e) {
      Mi8Model.Spin s = SPIN.get(e);
      return s == null ? 0.0 : s.tail;
   }

   static boolean lit(Mi8Entity e) {
      Mi8Network.State s = e.shown();
      if (s == null) {
         return false;
      } else {
         for (int phase : s.engines()) {
            if (phase == Mi8Drive.Phase.RUNNING.ordinal() || phase == Mi8Drive.Phase.STARTING.ordinal()) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean flash(Mi8Entity e) {
      return steadyBeacon || Math.floorMod(System.currentTimeMillis() + e.getId() * 137L, 1000L) < 150L;
   }

   static RenderAssembly assembly(Mi8Entity entity) {
      ForgeModelResources resources = ForgeModelResources.get();
      Mi8Assembly physics = entity.assembly();
      Mi8Model.Cached cached = CACHE.get(entity);
      String texture = entity.texture();
      String path = entity.variant().model;
      Mi8Loadout loadout = entity.loadout();
      ArrayList<String> stores = new ArrayList<>();

      for (int i = 0; i < loadout.stations(); i++) {
         Loadout.Slot s = loadout.slot(i);
         stores.add(s.empty() ? "" : s.type().id());
      }

      if (cached != null
         && cached.generation == resources.generation()
         && cached.assembly == physics
         && cached.texture.equals(texture)
         && cached.model.equals(path)
         && cached.stores.equals(stores)) {
         return cached.render;
      } else {
         try {
            ObjModel model = body(resources, path);
            Mi8Airframe airframe = physics.airframe();
            BodyHandle fuselage = physics.fuselage();
            RenderAssembly.Material material = new RenderAssembly.Material(texture, RenderAssembly.Pass.CUTOUT, false, true);
            RenderAssembly.Material light = new RenderAssembly.Material("ivf:textures/mi8/fx/lights.png", RenderAssembly.Pass.CUTOUT, true, true);
            ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();

            for (ObjModel.Mesh mesh : model.meshes()) {
               String name = mesh.name();
               if (name.startsWith("body#")) {
                  bindings.add(
                     new RenderAssembly.Binding(model, mesh.id(), airframe.body(Mi8Part.valueOf(name.substring(5))), Vec3.ZERO, Quat.IDENTITY, 1.0, material)
                  );
               } else if (name.startsWith("wheel#")) {
                  Mi8Part leg = Mi8Part.valueOf(name.substring(6));
                  bindings.add(
                     new RenderAssembly.Binding(model, mesh.id(), airframe.body(leg), Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> wheelPose(entity, leg))
                  );
               } else if (name.startsWith("castor#")) {
                  bindings.add(
                     new RenderAssembly.Binding(
                        model, mesh.id(), airframe.body(Mi8Part.GEAR_NOSE), Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> castorPose(entity)
                     )
                  );
               } else if (name.startsWith("oleo#")) {
                  Mi8Part leg = Mi8Part.valueOf(name.substring(5));
                  bindings.add(
                     new RenderAssembly.Binding(model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> oleoPose(entity, leg, frame))
                  );
                  bindings.add(
                     new RenderAssembly.Binding(
                        model, mesh.id(), airframe.body(leg), Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> airframe.attached(leg) ? HIDDEN : IN_PLACE
                     )
                  );
               } else if (name.startsWith("pedal#")) {
                  int k = Integer.parseInt(name.substring(6));
                  boolean left = k % 2 == 0;
                  bindings.add(
                     new RenderAssembly.Binding(model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> Mi8Animation.pedal(entity, left))
                  );
               } else if (name.startsWith("collective#")) {
                  boolean commander = name.endsWith("0");
                  bindings.add(
                     new RenderAssembly.Binding(
                        model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> Mi8Animation.collective(entity, commander)
                     )
                  );
               } else if (name.startsWith("twist#")) {
                  boolean commander = name.endsWith("0");
                  bindings.add(
                     new RenderAssembly.Binding(
                        model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> Mi8Animation.twist(entity, commander)
                     )
                  );
               } else if (name.startsWith("vint#blade")) {
                  int blade = Integer.parseInt(name.substring("vint#blade".length()));
                  bindings.add(
                     new RenderAssembly.Binding(
                        model,
                        mesh.id(),
                        fuselage,
                        Vec3.ZERO,
                        Quat.IDENTITY,
                        1.0,
                        material,
                        frame -> (!entity.damage().failed(Mi8DamageModel.System.ROTOR) || entity.lost(Su25Debris.Kind.MI8_BLADE))
                              && Mi8Drive.blur(entity.drive().rotor()) < 1.0
                           ? bladePose(entity, blade)
                           : HIDDEN
                     )
                  );
               } else {
                  switch (name) {
                     case "vint#hub":
                        bindings.add(new RenderAssembly.Binding(model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> hubPose(entity)));
                        break;
                     case "vint2#hub":
                        bindings.add(
                           new RenderAssembly.Binding(
                              model, mesh.id(), airframe.body(Mi8Part.TAIL_BOOM), Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> tailRotor(entity)
                           )
                        );
                        break;
                     case "vint2#blades":
                        bindings.add(
                           new RenderAssembly.Binding(
                              model,
                              mesh.id(),
                              airframe.body(Mi8Part.TAIL_BOOM),
                              Vec3.ZERO,
                              Quat.IDENTITY,
                              1.0,
                              material,
                              frame -> !entity.damage().failed(Mi8DamageModel.System.TAIL_ROTOR) && Mi8Drive.blur(entity.drive().rotor()) < 1.0
                                 ? tailRotor(entity)
                                 : HIDDEN
                           )
                        );
                        break;
                     case "lever2":
                        bindings.add(
                           new RenderAssembly.Binding(
                              model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> Mi8Animation.stick(entity, true)
                           )
                        );
                        break;
                     case "lever":
                        bindings.add(
                           new RenderAssembly.Binding(
                              model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> Mi8Animation.stick(entity, false)
                           )
                        );
                        break;
                     case "light#beacon":
                        bindings.add(
                           new RenderAssembly.Binding(
                              model,
                              mesh.id(),
                              airframe.body(Mi8Part.TAIL_BOOM),
                              Vec3.ZERO,
                              Quat.IDENTITY,
                              1.0,
                              light,
                              frame -> lit(entity) && flash(entity) && !airframe.broken(Mi8Part.TAIL_BOOM) ? IN_PLACE : HIDDEN
                           )
                        );
                        break;
                     case "light#tail":
                        bindings.add(
                           new RenderAssembly.Binding(
                              model,
                              mesh.id(),
                              airframe.body(Mi8Part.TAIL_BOOM),
                              Vec3.ZERO,
                              Quat.IDENTITY,
                              1.0,
                              light,
                              frame -> lit(entity) && !airframe.broken(Mi8Part.TAIL_BOOM) ? IN_PLACE : HIDDEN
                           )
                        );
                        break;
                     case "door":
                     case "door2":
                     case "zaddoor":
                     case "zaddoor2":
                        bindings.add(
                           new RenderAssembly.Binding(
                              model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> AircraftClient.pose(entity, name)
                           )
                        );
                        break;
                     default:
                        bindings.add(new RenderAssembly.Binding(model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material));
                  }
               }
            }

            ObjModel discModel = disc();
            RenderAssembly.Material discMaterial = new RenderAssembly.Material(
               "ivf:textures/qmp/ah1z/rotor_disc.png", RenderAssembly.Pass.TRANSLUCENT, false, true
            );

            for (int step = -4; step <= 8; step++) {
               int degrees = step;
               bindings.add(
                  new RenderAssembly.Binding(
                     discModel,
                     step - -4,
                     fuselage,
                     Vec3.ZERO,
                     Quat.IDENTITY,
                     1.0,
                     discMaterial,
                     frame -> !entity.damage().failed(Mi8DamageModel.System.ROTOR)
                           && Mi8Drive.blur(entity.drive().rotor()) > 0.0
                           && coningStep(entity) == degrees
                        ? discPose(entity)
                        : HIDDEN
                  )
               );
            }

            bindings.add(
               new RenderAssembly.Binding(
                  discModel,
                  4,
                  airframe.body(Mi8Part.TAIL_BOOM),
                  Vec3.ZERO,
                  Quat.IDENTITY,
                  0.18332046332046334,
                  discMaterial,
                  frame -> !entity.damage().failed(Mi8DamageModel.System.TAIL_ROTOR) && Mi8Drive.blur(entity.drive().rotor()) > 0.0 ? TAIL_DISC : HIDDEN
               )
            );

            for (int i = 0; i < stores.size(); i++) {
               if (!stores.get(i).isEmpty()) {
                  StoreType type = loadout.slot(i).type();
                  Vec3 pylon = Mi8Points.PYLONS.get(i);
                  Mi8Stores.Drawn own = Mi8Stores.DRAWN.get(type.id());
                  if (own != null || type.packPart() != null) {
                     ObjModel store = resources.model(own != null ? "ivf:objmodels/mi8/stores/" + own.mesh() + ".obj" : Su25Model.storeModel(type.packPart()));
                     RenderAssembly.Material look = new RenderAssembly.Material(
                        own != null ? "ivf:textures/aircraft/stores_all.png" : Su25Model.storeTexture(type.packPart()),
                        RenderAssembly.Pass.CUTOUT,
                        false,
                        false
                     );

                     for (ObjModel.Mesh meshx : store.meshes()) {
                        bindings.add(new RenderAssembly.Binding(store, meshx.id(), fuselage, pylon, Quat.IDENTITY, 1.0, look));
                     }
                  }
               }
            }

            RenderAssembly render = new RenderAssembly(bindings);
            CACHE.put(entity, new Mi8Model.Cached(resources.generation(), physics, texture, path, List.copyOf(stores), render));
            return render;
         } catch (IOException var24) {
            throw new IllegalStateException("Mi-8 model resources", var24);
         }
      }
   }

   private static int coningStep(Mi8Entity e) {
      return (int)Math.max(-4L, Math.min(8L, Math.round(Math.toDegrees(Mi8Animation.coning(e)))));
   }

   public static ObjModel body(ForgeModelResources resources) throws IOException {
      return body(resources, "ivf:objmodels/mi8/mi8.obj");
   }

   static ObjModel body(ForgeModelResources resources, String path) throws IOException {
      if (splitGeneration != resources.generation()) {
         SPLIT.clear();
         splitGeneration = resources.generation();
      }

      ObjModel known = SPLIT.get(path);
      if (known != null) {
         return known;
      } else {
         ObjModel source = resources.model(path);
         ArrayList<ObjModel.Mesh> meshes = new ArrayList<>();
         ArrayList<ObjModel.Vertex> cut = new ArrayList<>();
         String material = null;

         for (ObjModel.Mesh mesh : source.meshes()) {
            String name = mesh.name();
            if (name.equals("headlights3")) {
               add(meshes, "light#beacon", mesh.material(), lens(mesh.vertices(), RED_UV));
            }

            if (name.equals("headlights")) {
               add(meshes, "light#tail", mesh.material(), lens(mesh.vertices(), WHITE_UV));
            }

            if (CUT.contains(name)) {
               cut.addAll(mesh.vertices());
               material = mesh.material();
            } else if (name.equals("vint")) {
               rotor(meshes, mesh);
            } else if (!name.equals("vint2")) {
               meshes.add(new ObjModel.Mesh(meshes.size(), name, mesh.material(), mesh.vertices(), mesh.bounds()));
            } else {
               ArrayList<ObjModel.Vertex> hub = new ArrayList<>();
               ArrayList<ObjModel.Vertex> blades = new ArrayList<>();
               List<ObjModel.Vertex> v = mesh.vertices();
               Vec3 c = Mi8Geometry.TAIL_ROTOR_HUB;
               Vec3 axis = Mi8Geometry.TAIL_ROTOR_AXIS;

               for (int t = 0; t < v.size(); t += 3) {
                  Vec3 m = centroid(v, t).subtract(c);
                  double r = m.subtract(axis.multiply(m.dot(axis))).length();
                  ArrayList<ObjModel.Vertex> list = r < 0.3 ? hub : blades;
                  list.add(v.get(t));
                  list.add(v.get(t + 1));
                  list.add(v.get(t + 2));
               }

               add(meshes, name + "#hub", mesh.material(), hub);
               add(meshes, name + "#blades", mesh.material(), blades);
            }
         }

         List<Vec3> positions = cut.stream().map(ObjModel.Vertex::position).toList();
         Mi8Part.Region[] regions = Mi8Part.regionsOfTriangles(positions);
         int[] box = boxes(positions);
         HashMap<Integer, Vec3> low = new HashMap<>();
         HashMap<Integer, Vec3> high = new HashMap<>();

         for (int i = 0; i < positions.size(); i++) {
            int b = box[i / 3];
            Vec3 p = positions.get(i);
            low.merge(b, p, Mi8Model::min);
            high.merge(b, p, Mi8Model::max);
         }

         LinkedHashMap<String, List<ObjModel.Vertex>> byPart = new LinkedHashMap<>();

         for (int t = 0; t < regions.length; t++) {
            Mi8Part.Region r = regions[t];
            String key = "body#" + r.part().name();
            Vec3 lo = low.get(box[t]);
            Vec3 hi = high.get(box[t]);
            int pedal = pedal(lo.add(hi).multiply(0.5));
            if (pedal >= 0) {
               key = "pedal#" + pedal;
            } else if (r.name().startsWith("wheel-")) {
               key = "wheel#" + r.part().name();
            } else if (r.part() == Mi8Part.GEAR_NOSE && hi.y() < 1.0) {
               key = !(lo.x() > 0.075) && !(hi.x() < -0.075) ? "castor#GEAR_NOSE" : "wheel#GEAR_NOSE";
            } else if ((r.part() == Mi8Part.GEAR_LEFT || r.part() == Mi8Part.GEAR_RIGHT) && hi.y() > 2.5) {
               key = "oleo#" + r.part().name();
            }

            List<ObjModel.Vertex> list = byPart.computeIfAbsent(key, k -> new ArrayList<>());
            list.add(cut.get(3 * t));
            list.add(cut.get(3 * t + 1));
            list.add(cut.get(3 * t + 2));
         }

         for (Entry<String, List<ObjModel.Vertex>> e : byPart.entrySet()) {
            add(meshes, e.getKey(), material, e.getValue());
         }

         for (int i = 0; i < 2; i++) {
            List<ObjModel.Vertex> strut = byPart.get("oleo#" + (i == 0 ? Mi8Part.GEAR_LEFT : Mi8Part.GEAR_RIGHT).name());
            if (strut == null) {
               OLEO_TOP[i] = OLEO_BOTTOM[i] = null;
            } else {
               ObjModel.Bounds lo = ObjModel.boundsOf(strut.stream().map(ObjModel.Vertex::position).toList());
               OLEO_TOP[i] = mean(strut, p -> p.y() > lo.max().y() - 0.1);
               OLEO_BOTTOM[i] = mean(strut, p -> p.y() < lo.min().y() + 0.1);
            }
         }

         for (int k = 0; k < 2; k++) {
            Vec3 hinge = Mi8Animation.collectiveHinge(k == 0);
            Vec3 along = Mi8Animation.COLLECTIVE_DIRECTION;
            Vec3 across = Vec3.X;
            Vec3 up = along.cross(across);
            ArrayList<ObjModel.Vertex> lever = new ArrayList<>();
            ArrayList<ObjModel.Vertex> bracket = new ArrayList<>();
            double tall = hinge.y() - 1.43 + 0.02;
            box(bracket, new Vec3(hinge.x(), 1.43 + tall / 2.0, hinge.z()), Vec3.X, Vec3.Y, Vec3.Z, 0.04, tall / 2.0, 0.07, FITTING_UV);
            add(meshes, "collective-bracket#" + k, "mi8", bracket);
            box(lever, hinge.add(along.multiply(0.29)), across, up, along, 0.022, 0.022, 0.31, TUBE_UV);
            box(lever, hinge.add(along.multiply(0.72)), across, up, along, 0.04, 0.036, 0.03, FITTING_UV);
            add(meshes, "collective#" + k, "mi8", lever);
            ArrayList<ObjModel.Vertex> grip = new ArrayList<>();
            Vec3 g = hinge.add(along.multiply(0.64));
            box(grip, g, across, up, along, 0.032, 0.032, 0.08, GRIP_UV);
            box(grip, g.add(up.multiply(0.036)), across, up, along, 0.008, 0.01, 0.035, TUBE_UV);
            add(meshes, "twist#" + k, "mi8", grip);
         }

         ObjModel split = new ObjModel(meshes, source.materialLibraries(), source.diagnostics());
         SPLIT.put(path, split);
         return split;
      }
   }

   private static void rotor(List<ObjModel.Mesh> meshes, ObjModel.Mesh mesh) {
      List<ObjModel.Vertex> v = mesh.vertices();
      ArrayList<ObjModel.Vertex> hub = new ArrayList<>();
      Quat inverse = MODELLED.conjugate();
      Vec3 c = Mi8Geometry.ROTOR_HUB;
      ArrayList<List<ObjModel.Vertex>> blades = new ArrayList<>();
      Vec3[] sum = new Vec3[5];
      double[] height = new double[5];
      int[] count = new int[5];
      double first = Double.NaN;

      for (int i = 0; i < 5; i++) {
         blades.add(new ArrayList<>());
         sum[i] = Vec3.ZERO;
      }

      for (int t = 0; t < v.size(); t += 3) {
         Vec3 local = inverse.rotate(centroid(v, t).subtract(c));
         if (Math.hypot(local.x(), local.z()) < 1.2) {
            hub.add(v.get(t));
            hub.add(v.get(t + 1));
            hub.add(v.get(t + 2));
         } else {
            double azimuth = Math.atan2(local.x(), local.z());
            if (Double.isNaN(first)) {
               first = azimuth;
            }

            int k = Math.floorMod((int)Math.round((azimuth - first) / (Math.PI * 2.0 / 5.0)), 5);
            List<ObjModel.Vertex> list = blades.get(k);
            list.add(v.get(t));
            list.add(v.get(t + 1));
            list.add(v.get(t + 2));
            sum[k] = sum[k].add(new Vec3(local.x(), 0.0, local.z()));
            height[k] += local.y();
            count[k]++;
         }
      }

      add(meshes, mesh.name() + "#hub", mesh.material(), hub);

      for (int k = 0; k < 5; k++) {
         if (count[k] == 0) {
            BLADE_DIRECTION[k] = Vec3.Z;
            BLADE_HEIGHT[k] = 0.0;
         } else {
            BLADE_DIRECTION[k] = sum[k].normalized();
            BLADE_HEIGHT[k] = height[k] / count[k];
            add(meshes, mesh.name() + "#blade" + k, mesh.material(), blades.get(k));
         }
      }
   }

   private static void add(List<ObjModel.Mesh> meshes, String name, String material, List<ObjModel.Vertex> v) {
      if (!v.isEmpty()) {
         meshes.add(new ObjModel.Mesh(meshes.size(), name, material, v, ObjModel.boundsOf(v.stream().map(ObjModel.Vertex::position).toList())));
      }
   }

   private static Vec3 centroid(List<ObjModel.Vertex> v, int t) {
      return v.get(t).position().add(v.get(t + 1).position()).add(v.get(t + 2).position()).multiply(0.3333333333333333);
   }

   private static Vec3 min(Vec3 a, Vec3 b) {
      return new Vec3(Math.min(a.x(), b.x()), Math.min(a.y(), b.y()), Math.min(a.z(), b.z()));
   }

   private static Vec3 max(Vec3 a, Vec3 b) {
      return new Vec3(Math.max(a.x(), b.x()), Math.max(a.y(), b.y()), Math.max(a.z(), b.z()));
   }

   private static Vec3 mean(List<ObjModel.Vertex> v, Predicate<Vec3> which) {
      Vec3 sum = Vec3.ZERO;
      int n = 0;

      for (ObjModel.Vertex p : v) {
         if (which.test(p.position())) {
            sum = sum.add(p.position());
            n++;
         }
      }

      return n == 0 ? null : sum.multiply(1.0 / n);
   }

   private static int[] boxes(List<Vec3> positions) {
      HashMap<List<Long>, Integer> keys = new HashMap<>();
      int[] vertex = new int[positions.size()];

      for (int i = 0; i < positions.size(); i++) {
         Vec3 p = positions.get(i);
         vertex[i] = keys.computeIfAbsent(List.of(Math.round(p.x() * 10000.0), Math.round(p.y() * 10000.0), Math.round(p.z() * 10000.0)), k -> keys.size());
      }

      int[] parent = new int[keys.size()];
      int i = 0;

      while (i < parent.length) {
         parent[i] = i++;
      }

      for (int t = 0; t < positions.size() / 3; t++) {
         for (int k = 1; k < 3; k++) {
            int a = root(parent, vertex[3 * t]);
            int b = root(parent, vertex[3 * t + k]);
            if (a != b) {
               parent[a] = b;
            }
         }
      }

      int[] out = new int[positions.size() / 3];

      for (int t = 0; t < out.length; t++) {
         out[t] = root(parent, vertex[3 * t]);
      }

      return out;
   }

   private static int root(int[] parent, int i) {
      while (parent[i] != i) {
         parent[i] = parent[parent[i]];
         i = parent[i];
      }

      return i;
   }

   private static int pedal(Vec3 centre) {
      for (int i = 0; i < PEDAL_BOXES.length; i++) {
         for (int pilot = 0; pilot < 2; pilot++) {
            Vec3 p = PEDAL_BOXES[i];
            if (pilot == 1) {
               p = new Vec3(-p.x(), p.y(), p.z());
            }

            if (centre.subtract(p).length() < 0.01) {
               boolean outer = i % 2 == 0;
               return 2 * pilot + (outer == (pilot == 0) ? 0 : 1);
            }
         }
      }

      return -1;
   }

   private static void box(List<ObjModel.Vertex> out, Vec3 centre, Vec3 a, Vec3 b, Vec3 c, double ha, double hb, double hc, double[] uv) {
      Vec3[] axes = new Vec3[]{a.multiply(ha), b.multiply(hb), c.multiply(hc)};

      for (int k = 0; k < 3; k++) {
         for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 normal = axes[k].normalized().multiply(sign);
            Vec3 face = centre.add(axes[k].multiply(sign));
            Vec3 i = axes[(k + 1) % 3];
            Vec3 j = axes[(k + 2) % 3];
            Vec3[] q = new Vec3[]{face.subtract(i).subtract(j), face.add(i).subtract(j), face.add(i).add(j), face.subtract(i).add(j)};

            for (int n : new int[]{0, 1, 2, 0, 2, 3}) {
               out.add(new ObjModel.Vertex(q[n], normal, uv[0], uv[1]));
            }
         }
      }
   }

   private static List<ObjModel.Vertex> lens(List<ObjModel.Vertex> v, double[] uv) {
      Vec3 centre = ObjModel.boundsOf(v.stream().map(ObjModel.Vertex::position).toList()).center();
      ArrayList<ObjModel.Vertex> out = new ArrayList<>();

      for (ObjModel.Vertex p : v) {
         out.add(new ObjModel.Vertex(centre.add(p.position().subtract(centre).multiply(1.12)), p.normal(), uv[0], uv[1]));
      }

      return out;
   }

   private static ObjModel disc() {
      if (disc != null) {
         return disc;
      } else {
         int n = 48;
         double r = 12.95;
         double y = 5.0655 - Mi8Geometry.ROTOR_HUB.y();
         Vec3 up = Vec3.Y;
         ArrayList<ObjModel.Mesh> meshes = new ArrayList<>();

         for (int step = -4; step <= 8; step++) {
            double rim = y + (r - 1.2) * Math.tan(Math.toRadians(step));
            ArrayList<ObjModel.Vertex> v = new ArrayList<>();

            for (int i = 0; i < n; i++) {
               double a0 = (Math.PI * 2) * i / n;
               double a1 = (Math.PI * 2) * (i + 1) / n;
               Vec3 p0 = new Vec3(r * Math.cos(a0), rim, r * Math.sin(a0));
               Vec3 p1 = new Vec3(r * Math.cos(a1), rim, r * Math.sin(a1));
               v.add(new ObjModel.Vertex(new Vec3(0.0, y, 0.0), up, 0.5, 0.5));
               v.add(new ObjModel.Vertex(p1, up, 0.5 + p1.x() / (2.0 * r), 0.5 + p1.z() / (2.0 * r)));
               v.add(new ObjModel.Vertex(p0, up, 0.5 + p0.x() / (2.0 * r), 0.5 + p0.z() / (2.0 * r)));
            }

            meshes.add(
               new ObjModel.Mesh(meshes.size(), "rotor_disc" + step, "rotor_disc", v, ObjModel.boundsOf(v.stream().map(ObjModel.Vertex::position).toList()))
            );
         }

         disc = new ObjModel(meshes, List.of());
         return disc;
      }
   }

   private static Quat shaft(Vec3 to) {
      Vec3 a = to.normalized();
      double angle = Math.acos(Math.max(-1.0, Math.min(1.0, a.y())));
      Vec3 axis = Vec3.Y.cross(a);
      return axis.length() < 1.0E-9 ? Quat.IDENTITY : Quat.axisAngle(axis.normalized(), angle);
   }

   private static Quat tilt(Mi8Entity e) {
      Mi8Drive d = e.drive();
      return SHAFT.multiply(Quat.axisAngle(Vec3.X, -d.flapLongitudinal())).multiply(Quat.axisAngle(Vec3.Z, d.flapLateral()));
   }

   private static RenderAssembly.LocalPose hubPose(Mi8Entity e) {
      return Mi8Animation.then(FROM_SHAFT, Mi8Animation.then(new RenderAssembly.LocalPose(Vec3.ZERO, Quat.axisAngle(Vec3.Y, -rotorAngle(e))), TO_SHAFT));
   }

   private static RenderAssembly.LocalPose bladePose(Mi8Entity e, int blade) {
      Mi8Drive d = e.drive();
      Quat turn = Quat.axisAngle(Vec3.Y, -rotorAngle(e));
      Vec3 direction = turn.rotate(BLADE_DIRECTION[blade]);
      double beta = Mi8Animation.coning(e) + d.flapLongitudinal() * direction.z() + d.flapLateral() * direction.x();
      Vec3 hinge = direction.multiply(1.2).add(new Vec3(0.0, BLADE_HEIGHT[blade], 0.0));
      RenderAssembly.LocalPose flap = Mi8Animation.about(hinge, Quat.axisAngle(direction.cross(Vec3.Y), beta));
      return Mi8Animation.then(FROM_SHAFT, Mi8Animation.then(flap, Mi8Animation.then(new RenderAssembly.LocalPose(Vec3.ZERO, turn), TO_SHAFT)));
   }

   private static RenderAssembly.LocalPose discPose(Mi8Entity e) {
      return new RenderAssembly.LocalPose(Mi8Geometry.ROTOR_HUB, tilt(e).multiply(Quat.axisAngle(Vec3.Y, -rotorAngle(e) * 0.05)));
   }

   private static RenderAssembly.LocalPose tailRotor(Mi8Entity e) {
      double a = tailAngle(e);
      if (a == 0.0) {
         return IN_PLACE;
      } else {
         Vec3 hub = Mi8Geometry.TAIL_ROTOR_HUB;
         Quat q = Quat.axisAngle(Mi8Geometry.TAIL_ROTOR_AXIS, a);
         return new RenderAssembly.LocalPose(hub.subtract(q.rotate(hub)), q);
      }
   }

   private record Cached(long generation, Object assembly, String texture, String model, List<String> stores, RenderAssembly render) {
   }

   private static final class Spin {
      double main;
      double tail;
      double mainWheels;
      double noseWheels;
      long nanos;
   }
}
