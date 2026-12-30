package ivf.forge.aircraft.client;

import ivf.aircraft.Su25Airframe;
import ivf.aircraft.Su25Points;
import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.gear.GearLegSpec;
import ivf.aircraft.gear.LandingGear;
import ivf.aircraft.gear.Su25Gear;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.forge.aircraft.Su25Assembly;
import ivf.forge.aircraft.Su25DroppedStores;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.aircraft.frame.client.AircraftWreckLook;
import ivf.forge.aircraft.preflight.client.PreflightModel;
import ivf.forge.client.ForgeModelResources;
import ivf.forge.client.ForgePhysicsModelRenderer;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.WorldSnapshot;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;

public final class Su25Model {
   static final String MODEL = "ivf:objmodels/qmp/su25/su25.obj";
   static final String MAIN_WHEEL = "ivf:objmodels/qmp/su25/big_wheel_su.obj";
   static final String NOSE_WHEEL = "ivf:objmodels/qmp/su25/wheel_su.obj";
   public static final String TEXTURE = "ivf:textures/qmp/su25/su25_green.png";
   private static final String STORES = "ivf:objmodels/qmp/su25/stores/";
   private static final String STORE_TEXTURES = "ivf:textures/qmp/su25/stores/";
   private static final double MAIN_DRAWN = 0.482;
   private static final double NOSE_DRAWN = 0.436;
   private static final double NOSE_PAIR = 0.05588;
   private static final Map<String, Su25Model.Hinge> DOORS = Map.ofEntries(
      Map.entry("l1", new Su25Model.Hinge(new Vec3(1.58685, 0.50404, 0.0534), new Vec3(0.0, 0.0, -100.0))),
      Map.entry("l2", new Su25Model.Hinge(new Vec3(1.57985, 0.48779, -0.79099), new Vec3(0.0, 0.0, -100.0))),
      Map.entry("l3", new Su25Model.Hinge(new Vec3(0.6242, 0.06046, 0.10552), new Vec3(0.0, 0.0, 90.0))),
      Map.entry("l4", new Su25Model.Hinge(new Vec3(0.6242, 0.06046, -0.69624), new Vec3(0.0, 0.0, 90.0))),
      Map.entry("l1r", new Su25Model.Hinge(new Vec3(-1.58685, 0.50404, 0.0534), new Vec3(0.0, 0.0, 100.0))),
      Map.entry("l2r", new Su25Model.Hinge(new Vec3(-1.57985, 0.48779, -0.79099), new Vec3(0.0, 0.0, 98.5))),
      Map.entry("l3r", new Su25Model.Hinge(new Vec3(-0.6242, 0.06046, 0.10552), new Vec3(0.0, 0.0, -90.0))),
      Map.entry("l4r", new Su25Model.Hinge(new Vec3(-0.6242, 0.06046, -0.69624), new Vec3(0.0, 0.0, -90.0))),
      Map.entry("l5", new Su25Model.Hinge(new Vec3(0.31282, 0.01857, 2.17469), new Vec3(1.0, 2.0, -90.0))),
      Map.entry("l6", new Su25Model.Hinge(new Vec3(0.31936, -0.00773, 3.44621), new Vec3(1.0, 2.0, -90.0)))
   );
   private static final Vec3 STICK = new Vec3(0.0, 1.0088, 4.3377);
   private static final Vec3 THROTTLE_LOW = new Vec3(0.3, 1.18, 4.07);
   private static final Vec3 THROTTLE_HIGH = new Vec3(0.586, 1.45, 4.185);
   private static final Vec3 THROTTLE_PIVOT = new Vec3(0.45, 0.75, 4.13);
   private static final double THROTTLE_SWING = 0.25;
   private static final Vec3 THROTTLE_GRIP = new Vec3(0.359, 1.394, 4.132);
   static volatile boolean openCanopy;
   private static final RenderAssembly.LocalPose IN_PLACE = new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY);
   private static final RenderAssembly.LocalPose AWAY = new RenderAssembly.LocalPose(new Vec3(0.0, -500.0, 0.0), Quat.IDENTITY);
   private static final Map<Su25Entity, Su25Model.Cached> CACHE = new WeakHashMap<>();
   private static ObjModel split;
   private static long splitGeneration = -1L;
   private static final Vec3 GRIP = new Vec3(0.0, 1.334, 4.33);

   private Su25Model() {
   }

   static void clear() {
      CACHE.clear();
   }

   static ForgePhysicsModelRenderer.View view(Su25Entity entity, float partial) {
      return AircraftWreckLook.view(entity, whole(entity, partial));
   }

   private static ForgePhysicsModelRenderer.View whole(Su25Entity entity, float partial) {
      RenderAssembly.Frame frame = entity.assembly().binding().renderFrame(partial);
      RenderAssembly render = assembly(entity);
      Su25DroppedStores falling = entity.droppedStores();
      if (falling.isEmpty()) {
         return new ForgePhysicsModelRenderer.View(render, frame);
      } else {
         List<Su25DroppedStores.Shown> shown = falling.sample(frame.snapshot().time());
         if (shown.isEmpty()) {
            return new ForgePhysicsModelRenderer.View(render, frame);
         } else {
            LinkedHashMap<String, BodyState> bodies = new LinkedHashMap<>(frame.snapshot().bodies());
            HashSet<BodyHandle> live = new HashSet<>(frame.liveBodies());
            ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>(render.bindings());
            ForgeModelResources resources = ForgeModelResources.get();
            UUID world = frame.snapshot().worldId();

            for (Su25DroppedStores.Shown s : shown) {
               StoreType type = StoreCatalog.exists(s.store()) ? StoreCatalog.byId(s.store()) : null;
               if (type != null && type.packPart() != null) {
                  BodyHandle handle = new BodyHandle(world, entity.physicsId() + "/shown-drop/" + s.id(), 0L);
                  bodies.put(handle.id(), new BodyState(s.position(), s.rotation(), s.position(), Vec3.ZERO, Vec3.ZERO, true));
                  live.add(handle);

                  try {
                     ObjModel model = resources.model("ivf:objmodels/qmp/su25/stores/" + type.packPart() + ".obj");

                     for (ObjModel.Mesh mesh : model.meshes()) {
                        bindings.add(new RenderAssembly.Binding(model, mesh.id(), handle, Vec3.ZERO, Quat.IDENTITY, 1.0, storeMaterial(type.packPart())));
                     }
                  } catch (IOException var18) {
                     throw new IllegalStateException("Su-25 store model " + type.packPart(), var18);
                  }
               }
            }

            WorldSnapshot snapshot = frame.snapshot();
            return new ForgePhysicsModelRenderer.View(
               new RenderAssembly(bindings),
               new RenderAssembly.Frame(new WorldSnapshot(snapshot.worldId(), snapshot.topologyRevision(), snapshot.step(), snapshot.time(), bodies), live)
            );
         }
      }
   }

   private static RenderAssembly.Material storeMaterial(String part) {
      return new RenderAssembly.Material(storeTexture(part), RenderAssembly.Pass.CUTOUT, false, false);
   }

   public static String storeModel(String part) {
      return "ivf:objmodels/qmp/su25/stores/" + part + ".obj";
   }

   public static String storeTexture(String part) {
      return "ivf:textures/qmp/su25/stores/stores_all.png";
   }

   static RenderAssembly assembly(Su25Entity entity) {
      ForgeModelResources resources = ForgeModelResources.get();
      Su25Assembly physics = entity.assembly();
      Su25Model.Cached cached = CACHE.get(entity);
      Loadout loadout = entity.loadout();
      ArrayList<String> stores = new ArrayList<>(10);

      for (int i = 0; i < 10; i++) {
         Loadout.Slot s = loadout.slot(i);
         stores.add(!s.empty() && s.type().packPart() != null ? s.type().packPart() : "");
      }

      if (cached != null && cached.generation == resources.generation() && cached.assembly == physics && cached.stores.equals(stores)) {
         return cached.render;
      } else {
         try {
            ObjModel model = body(resources);
            ObjModel mainWheel = resources.model("ivf:objmodels/qmp/su25/big_wheel_su.obj");
            ObjModel noseWheel = resources.model("ivf:objmodels/qmp/su25/wheel_su.obj");
            RenderAssembly.Material material = new RenderAssembly.Material("ivf:textures/qmp/su25/su25_green.png", RenderAssembly.Pass.CUTOUT, false, false);
            RenderAssembly.Material thin = new RenderAssembly.Material("ivf:textures/qmp/su25/su25_green.png", RenderAssembly.Pass.CUTOUT, false, true);
            Su25Airframe airframe = physics.aircraft().airframe();
            BodyHandle fuselage = physics.fuselage();
            List<LandingGear.Leg> legs = physics.gear().legs();
            ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();

            for (ObjModel.Mesh mesh : model.meshes()) {
               String name = mesh.name();
               if (!name.startsWith("#") && !name.equals("pricel")) {
                  int cut = name.indexOf(35);
                  LandingGear.Leg var10000;
                  if (cut < 0) {
                     var10000 = null;
                  } else {
                     String pylon = name.substring(0, cut);
                     switch (pylon) {
                        case "h1":
                           var10000 = legs.get(0);
                           break;
                        case "h2":
                           var10000 = legs.get(1);
                           break;
                        case "h3":
                           var10000 = legs.get(2);
                           break;
                        default:
                           var10000 = null;
                     }
                  }

                  LandingGear.Leg leg = var10000;
                  if (leg != null) {
                     GearLegSpec spec = leg.spec();
                     String piece = name.substring(cut + 1);

                     Vec3 origin = switch (piece) {
                        case "fork" -> spec.collar();
                        case "lever" -> spec.leverPivot();
                        default -> spec.pivot();
                     };

                     BodyHandle body = switch (piece) {
                        case "fork" -> leg.fork();
                        case "lever" -> leg.lever();
                        default -> leg.strut();
                     };
                     if (spec.side() != 0) {
                        origin = origin.subtract(Su25Gear.MAIN_SHIFT);
                     }

                     Vec3 offset = origin.multiply(-1.0);
                     bindings.add(
                        new RenderAssembly.Binding(
                           model, mesh.id(), body, offset, Quat.IDENTITY, 1.0, material, frame -> gearPose(entity, leg, frame, offset, Quat.IDENTITY)
                        )
                     );
                  } else {
                     Su25Model.Hinge door = DOORS.get(name);
                     if (door != null) {
                        bindings.add(
                           new RenderAssembly.Binding(
                              model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> turned(door, doorTravel(entity))
                           )
                        );
                     } else if (name.startsWith("body#")) {
                        bindings.add(
                           new RenderAssembly.Binding(
                              model, mesh.id(), airframe.body(Su25Part.valueOf(name.substring(5))), Vec3.ZERO, Quat.IDENTITY, 1.0, material
                           )
                        );
                     } else {
                        Su25Geometry.Control control = control(name);
                        if (control != null) {
                           bindings.add(
                              new RenderAssembly.Binding(
                                 model, mesh.id(), airframe.body(control.part()), Vec3.ZERO, Quat.IDENTITY, 1.0, thin, frame -> surface(entity, control)
                              )
                           );
                        } else {
                           Su25Part part = Su25Part.forObject(name);
                           RenderAssembly.Animation animation = name.equals("rul")
                              ? frame -> stick(entity)
                              : (
                                 name.equals("throttle")
                                    ? frame -> throttle(entity)
                                    : (
                                       name.equals("kabina")
                                          ? frame -> openCanopy ? AWAY : AircraftClient.pose(entity, name)
                                          : (name.equals("seat") ? frame -> entity.ejection() >= 2 ? AWAY : IN_PLACE : null)
                                    )
                              );
                           bindings.add(
                              new RenderAssembly.Binding(
                                 model,
                                 mesh.id(),
                                 airframe.body(part == null ? Su25Part.FUSELAGE : part),
                                 Vec3.ZERO,
                                 Quat.IDENTITY,
                                 1.0,
                                 name.equals("rul") ? thin : material,
                                 animation
                              )
                           );
                        }
                     }
                  }
               }
            }

            for (int i = 0; i < 2; i++) {
               LandingGear.Leg leg = legs.get(i);
               Quat turn = leg.spec().side() < 0 ? Quat.axisAngle(Vec3.Y, Math.PI) : Quat.IDENTITY;

               for (ObjModel.Mesh meshx : mainWheel.meshes()) {
                  bindings.add(
                     new RenderAssembly.Binding(
                        mainWheel,
                        meshx.id(),
                        leg.wheel(),
                        Vec3.ZERO,
                        turn,
                        leg.spec().wheelRadius() / 0.482,
                        material,
                        frame -> gearPose(entity, leg, frame, Vec3.ZERO, turn)
                     )
                  );
               }
            }

            LandingGear.Leg nose = legs.get(2);
            double scale = nose.spec().wheelRadius() / 0.436;

            for (ObjModel.Mesh meshx : noseWheel.meshes()) {
               Vec3 left = new Vec3(0.05588, 0.0, 0.0);
               Vec3 right = new Vec3(-0.05588, 0.0, 0.0);
               Quat turn = Quat.axisAngle(Vec3.Y, Math.PI);
               bindings.add(
                  new RenderAssembly.Binding(
                     noseWheel, meshx.id(), nose.wheel(), left, Quat.IDENTITY, scale, material, frame -> gearPose(entity, nose, frame, left, Quat.IDENTITY)
                  )
               );
               bindings.add(
                  new RenderAssembly.Binding(
                     noseWheel, meshx.id(), nose.wheel(), right, turn, scale, material, frame -> gearPose(entity, nose, frame, right, turn)
                  )
               );
            }

            for (int i = 0; i < 10; i++) {
               String part = stores.get(i);
               if (!part.isEmpty()) {
                  Vec3 pylon = Su25Points.PYLONS.get(i);
                  ObjModel store = resources.model("ivf:objmodels/qmp/su25/stores/" + part + ".obj");

                  for (ObjModel.Mesh meshx : store.meshes()) {
                     bindings.add(new RenderAssembly.Binding(store, meshx.id(), airframe.carrier(pylon), pylon, Quat.IDENTITY, 1.0, storeMaterial(part)));
                  }
               }
            }

            PreflightModel.add(bindings, entity, airframe, resources);
            RenderAssembly render = new RenderAssembly(bindings);
            CACHE.put(entity, new Su25Model.Cached(resources.generation(), physics, List.copyOf(stores), render));
            return render;
         } catch (IOException var26) {
            throw new IllegalStateException("Su-25 model resources", var26);
         }
      }
   }

   public static ObjModel body(ForgeModelResources resources) throws IOException {
      if (split != null && splitGeneration == resources.generation()) {
         return split;
      } else {
         ObjModel source = resources.model("ivf:objmodels/qmp/su25/su25.obj");
         ArrayList<ObjModel.Mesh> meshes = new ArrayList<>();

         for (ObjModel.Mesh mesh : source.meshes()) {
            String parts = mesh.name();

            GearLegSpec spec = switch (parts) {
               case "h1" -> Su25Gear.MAIN_LEFT;
               case "h2" -> Su25Gear.MAIN_RIGHT;
               case "h3" -> Su25Gear.NOSE;
               default -> null;
            };
            if (spec != null) {
               LinkedHashMap<String, List<ObjModel.Vertex>> pieces = new LinkedHashMap<>();
               List<ObjModel.Vertex> v = mesh.vertices();

               for (int t = 0; t < v.size(); t += 3) {
                  Vec3 a = v.get(t).position();
                  Vec3 b = v.get(t + 1).position();
                  Vec3 c = v.get(t + 2).position();
                  Vec3 centroid = new Vec3((a.x() + b.x() + c.x()) / 3.0, (a.y() + b.y() + c.y()) / 3.0, (a.z() + b.z() + c.z()) / 3.0);
                  List<ObjModel.Vertex> list = pieces.computeIfAbsent(
                     legPiece(spec, spec.side() != 0 ? centroid.add(Su25Gear.MAIN_SHIFT) : centroid), k -> new ArrayList<>()
                  );
                  list.add(v.get(t));
                  list.add(v.get(t + 1));
                  list.add(v.get(t + 2));
               }

               for (Entry<String, List<ObjModel.Vertex>> e : pieces.entrySet()) {
                  meshes.add(
                     new ObjModel.Mesh(
                        meshes.size(),
                        mesh.name() + "#" + e.getKey(),
                        mesh.material(),
                        e.getValue(),
                        ObjModel.boundsOf(e.getValue().stream().map(ObjModel.Vertex::position).toList())
                     )
                  );
               }
            } else if (!mesh.name().equals("body")) {
               meshes.add(new ObjModel.Mesh(meshes.size(), mesh.name(), mesh.material(), mesh.vertices(), mesh.bounds()));
            } else {
               EnumMap<Su25Part, List<ObjModel.Vertex>> partMap = new EnumMap<>(Su25Part.class);
               List<ObjModel.Vertex> v = mesh.vertices();
               ArrayList<ObjModel.Vertex> throttle = new ArrayList<>();
               ArrayList<ObjModel.Vertex> seat = new ArrayList<>();

               for (int t = 0; t < v.size(); t += 3) {
                  Vec3 a = v.get(t).position();
                  Vec3 b = v.get(t + 1).position();
                  Vec3 c = v.get(t + 2).position();
                  if (throttle(a) && throttle(b) && throttle(c)) {
                     throttle.add(v.get(t));
                     throttle.add(v.get(t + 1));
                     throttle.add(v.get(t + 2));
                  } else if (Su25SeatMesh.seat(a) && Su25SeatMesh.seat(b) && Su25SeatMesh.seat(c)) {
                     seat.add(v.get(t));
                     seat.add(v.get(t + 1));
                     seat.add(v.get(t + 2));
                  } else {
                     Su25Part part = Su25Part.ofTriangle(
                        (a.x() + b.x() + c.x()) / 3.0,
                        (a.y() + b.y() + c.y()) / 3.0,
                        (a.z() + b.z() + c.z()) / 3.0,
                        Math.max(a.y(), Math.max(b.y(), c.y())) - Math.min(a.y(), Math.min(b.y(), c.y()))
                     );
                     List<ObjModel.Vertex> list = partMap.computeIfAbsent(part, k -> new ArrayList<>());
                     list.add(v.get(t));
                     list.add(v.get(t + 1));
                     list.add(v.get(t + 2));
                  }
               }

               for (Entry<Su25Part, List<ObjModel.Vertex>> e : partMap.entrySet()) {
                  meshes.add(
                     new ObjModel.Mesh(
                        meshes.size(),
                        "body#" + e.getKey().name(),
                        mesh.material(),
                        e.getValue(),
                        ObjModel.boundsOf(e.getValue().stream().map(ObjModel.Vertex::position).toList())
                     )
                  );
               }

               if (!throttle.isEmpty()) {
                  meshes.add(
                     new ObjModel.Mesh(
                        meshes.size(), "throttle", mesh.material(), throttle, ObjModel.boundsOf(throttle.stream().map(ObjModel.Vertex::position).toList())
                     )
                  );
               }

               if (!seat.isEmpty()) {
                  meshes.add(
                     new ObjModel.Mesh(meshes.size(), "seat", mesh.material(), seat, ObjModel.boundsOf(seat.stream().map(ObjModel.Vertex::position).toList()))
                  );
               }
            }
         }

         split = new ObjModel(meshes, source.materialLibraries(), source.diagnostics());
         splitGeneration = resources.generation();
         return split;
      }
   }

   private static String legPiece(GearLegSpec spec, Vec3 point) {
      Vec3 k = spec.leverPivot();
      Vec3 u = spec.pivot().subtract(k).normalized();
      Vec3 d = point.subtract(k);
      double s = d.dot(u);
      if (!spec.steerable()) {
         return s > 0.03 ? "strut" : "lever";
      } else if (s > spec.collar().subtract(k).length()) {
         return "strut";
      } else {
         return s > -0.03 && d.subtract(u.multiply(s)).length() < 0.12 ? "fork" : "lever";
      }
   }

   private static Su25Geometry.Control control(String object) {
      for (Su25Geometry.Control c : Su25Geometry.CONTROLS) {
         if (c.object().equals(object)) {
            return c;
         }
      }

      return null;
   }

   private static RenderAssembly.LocalPose surface(Su25Entity entity, Su25Geometry.Control control) {
      Su25Network.State s = entity.shown();
      double degrees = s == null ? 0.0 : s.surface(control.object());
      if (degrees == 0.0) {
         return new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY);
      } else {
         Quat q = Quat.axisAngle(control.axis(), Math.toRadians(degrees));
         return new RenderAssembly.LocalPose(control.pivot().subtract(q.rotate(control.pivot())), q);
      }
   }

   private static RenderAssembly.LocalPose turned(Su25Model.Hinge hinge, double amount) {
      double degrees = hinge.axis().length() * amount;
      if (degrees == 0.0) {
         return new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY);
      } else {
         Quat q = Quat.axisAngle(hinge.axis(), Math.toRadians(degrees));
         return new RenderAssembly.LocalPose(hinge.center().subtract(q.rotate(hinge.center())), q);
      }
   }

   private static double doorTravel(Su25Entity entity) {
      Su25Network.State s = entity.shown();
      return s == null ? 0.0 : Math.max(0.0F, Math.min(1.0F, s.gearProgress()));
   }

   private static RenderAssembly.LocalPose gearPose(Su25Entity entity, LandingGear.Leg leg, RenderAssembly.Frame frame, Vec3 offset, Quat rotation) {
      Su25Network.State shown = entity.shown();
      boolean stowed = false;
      if (shown != null && shown.gearPhase() == LandingGear.Phase.UP.ordinal() && shown.gearProgress() >= 0.999) {
         GearLegSpec spec = leg.spec();
         int index = spec.side() > 0 ? 0 : (spec.side() < 0 ? 1 : 2);
         if ((entity.damageFlags() & 1 << 5 + index) == 0) {
            BodyState root = frame.snapshot().bodies().get(entity.assembly().fuselage().id());
            BodyState strut = frame.snapshot().bodies().get(leg.strut().id());
            Quat actual = root.rotation().conjugate().multiply(strut.rotation());
            Quat wanted = Quat.axisAngle(spec.retractAxis(), spec.stowedAngle());
            double dot = Math.abs(actual.x() * wanted.x() + actual.y() * wanted.y() + actual.z() * wanted.z() + actual.w() * wanted.w());
            stowed = dot > Math.cos(Math.toRadians(1.5) / 2.0) && strut.position().subtract(root.worldPoint(spec.pivot())).length() < 0.05;
         }
      }

      return new RenderAssembly.LocalPose(offset, rotation, !stowed);
   }

   private static RenderAssembly.LocalPose stick(Su25Entity entity) {
      Su25Network.State s = entity.shown();
      if (s == null) {
         return new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY);
      } else {
         double elevator = (s.surface("w5") + s.surface("w6")) / 2.0F;
         double aileron = (s.surface("w1") - s.surface("w2")) / 2.0F;
         Quat q = Quat.axisAngle(Vec3.X, Math.toRadians(0.8 * elevator)).multiply(Quat.axisAngle(Vec3.Z, Math.toRadians(0.8 * aileron)));
         return new RenderAssembly.LocalPose(STICK.subtract(q.rotate(STICK)), q);
      }
   }

   private static boolean throttle(Vec3 p) {
      return p.x() >= THROTTLE_LOW.x()
         && p.x() <= THROTTLE_HIGH.x()
         && p.y() >= THROTTLE_LOW.y()
         && p.y() <= THROTTLE_HIGH.y()
         && p.z() >= THROTTLE_LOW.z()
         && p.z() <= THROTTLE_HIGH.z();
   }

   private static RenderAssembly.LocalPose throttle(Su25Entity entity) {
      Su25Network.State s = entity.shown();
      double amount = s == null ? 0.0 : Math.max(0.0F, Math.min(1.0F, s.throttle()));
      if (amount == 0.0) {
         return IN_PLACE;
      } else {
         Quat q = Quat.axisAngle(Vec3.X, 0.25 * amount);
         return new RenderAssembly.LocalPose(THROTTLE_PIVOT.subtract(q.rotate(THROTTLE_PIVOT)), q);
      }
   }

   static Vec3 throttleGrip(Su25Entity entity) {
      RenderAssembly.LocalPose pose = throttle(entity);
      return pose.offset().add(pose.rotation().rotate(THROTTLE_GRIP));
   }

   static Vec3 stickGrip(Su25Entity entity) {
      RenderAssembly.LocalPose pose = stick(entity);
      return pose.offset().add(pose.rotation().rotate(GRIP));
   }

   private record Cached(long generation, Object assembly, List<String> stores, RenderAssembly render) {
   }

   private record Hinge(Vec3 center, Vec3 axis) {
   }
}
