package ivf.forge.aircraft.f16.client;

import ivf.aircraft.f16.F16Aircraft;
import ivf.aircraft.f16.F16Geometry;
import ivf.aircraft.f16.F16Loadout;
import ivf.aircraft.f16.F16Part;
import ivf.aircraft.f16.F16Points;
import ivf.aircraft.f16.F16Stores;
import ivf.aircraft.gear.GearLegSpec;
import ivf.aircraft.gear.LandingGear;
import ivf.aircraft.stores.Loadout;
import ivf.forge.aircraft.f16.F16Assembly;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.aircraft.frame.client.AircraftWreckLook;
import ivf.forge.aircraft.preflight.client.PreflightModel;
import ivf.forge.client.ForgeModelResources;
import ivf.forge.client.ForgePhysicsModelRenderer;
import ivf.physics.body.BodyHandle;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;

public final class F16Model {
   public static final String MODEL = "ivf:objmodels/f16/f16.obj";
   public static final String TEXTURE = "ivf:textures/f16/f16_grey.png";
   private static final Map<String, F16Model.Hinge> HINGES = hinges();
   private static final Map<String, F16Model.Door> DOORS = Map.of(
      "main_left_door",
      new F16Model.Door(new Vec3(0.775, 1.755, 1.12), Vec3.Z, -62.0),
      "main_right_door",
      new F16Model.Door(new Vec3(-0.775, 1.755, 1.12), Vec3.Z, 62.0),
      "nose_door",
      new F16Model.Door(new Vec3(-0.235, 1.4, 4.13), Vec3.Z, 90.0)
   );
   public static final RenderAssembly.Material MATERIAL = new RenderAssembly.Material("ivf:textures/f16/f16_grey.png", RenderAssembly.Pass.CUTOUT, false, false);
   public static final RenderAssembly.Material THIN = new RenderAssembly.Material("ivf:textures/f16/f16_grey.png", RenderAssembly.Pass.CUTOUT, false, true);
   private static final RenderAssembly.LocalPose IN_PLACE = new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY);
   private static final RenderAssembly.LocalPose AWAY = new RenderAssembly.LocalPose(new Vec3(0.0, -500.0, 0.0), Quat.IDENTITY, false);
   private static final Map<F16Entity, F16Model.Cached> CACHE = new WeakHashMap<>();
   private static ObjModel split;
   private static long splitGeneration = -1L;
   private static final Map<String, ObjModel> STORE_MODELS = new HashMap<>();
   private static long storeGeneration = -1L;
   private static final Set<String> OUTSIDE_ONLY = Set.of("glass", "hud");

   private static Map<String, F16Model.Hinge> hinges() {
      HashMap<String, F16Model.Hinge> out = new HashMap<>();

      for (F16Geometry.Control c : F16Geometry.CONTROLS) {
         out.put(c.object(), new F16Model.Hinge(c.pivot(), c.axis().normalized()));
      }

      return Map.copyOf(out);
   }

   private F16Model() {
   }

   static void clear() {
      CACHE.clear();
   }

   static ForgePhysicsModelRenderer.View view(F16Entity entity, float partial) {
      return AircraftWreckLook.view(entity, new ForgePhysicsModelRenderer.View(assembly(entity), entity.assembly().binding().renderFrame(partial)));
   }

   static RenderAssembly assembly(F16Entity entity) {
      ForgeModelResources resources = ForgeModelResources.get();
      F16Assembly physics = entity.assembly();
      F16Model.Cached cached = CACHE.get(entity);
      F16Loadout loadout = entity.loadout();
      ArrayList<String> stores = new ArrayList<>(9);

      for (int i = 0; i < 9; i++) {
         Loadout.Slot s = loadout.slot(i);
         stores.add(!s.empty() && (s.type().rounds() < 1 || s.rounds() != 0) ? s.type().id() : "");
      }

      if (cached != null && cached.generation == resources.generation() && cached.assembly == physics && cached.stores.equals(stores)) {
         return cached.render;
      } else {
         try {
            ObjModel model = body(resources);
            RenderAssembly.Material material = new RenderAssembly.Material("ivf:textures/f16/f16_grey.png", RenderAssembly.Pass.CUTOUT, false, false);
            RenderAssembly.Material thin = new RenderAssembly.Material("ivf:textures/f16/f16_grey.png", RenderAssembly.Pass.CUTOUT, false, true);
            F16Aircraft aircraft = physics.aircraft();
            List<LandingGear.Leg> legs = physics.gear().legs();
            ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();

            for (ObjModel.Mesh mesh : model.meshes()) {
               String name = mesh.name();
               if (name.startsWith("fuselage#")) {
                  bindings.add(
                     new RenderAssembly.Binding(model, mesh.id(), aircraft.body(F16Part.valueOf(name.substring(9))), Vec3.ZERO, Quat.IDENTITY, 1.0, material)
                  );
               } else {
                  LandingGear.Leg leg = switch (name) {
                     case "main_left_strut", "main_left_wheel" -> (LandingGear.Leg)legs.get(0);
                     case "main_right_strut", "main_right_wheel" -> (LandingGear.Leg)legs.get(1);
                     case "nose_strut", "nose_wheel" -> (LandingGear.Leg)legs.get(2);
                     default -> null;
                  };
                  if (leg != null) {
                     boolean wheel = name.endsWith("_wheel");
                     GearLegSpec spec = leg.spec();
                     Vec3 offset = (wheel ? spec.wheel() : spec.pivot()).multiply(-1.0);
                     bindings.add(
                        new RenderAssembly.Binding(
                           model, mesh.id(), wheel ? leg.wheel() : leg.strut(), offset, Quat.IDENTITY, 1.0, material, frame -> gearPose(entity, leg, offset)
                        )
                     );
                  } else {
                     F16Model.Door door = DOORS.get(name);
                     if (door != null) {
                        bindings.add(
                           new RenderAssembly.Binding(
                              model,
                              mesh.id(),
                              physics.fuselage(),
                              Vec3.ZERO,
                              Quat.IDENTITY,
                              1.0,
                              thin,
                              frame -> turned(door.pivot(), door.axis(), Math.toRadians(door.degrees() * doorTravel(entity)))
                           )
                        );
                     } else {
                        F16Model.Hinge hinge = HINGES.get(name);
                        F16Part part = F16Part.forObject(name);
                        BodyHandle body = aircraft.body(part == null ? F16Part.FUSELAGE : part);
                        if (hinge != null) {
                           bindings.add(
                              new RenderAssembly.Binding(model, mesh.id(), body, Vec3.ZERO, Quat.IDENTITY, 1.0, thin, frame -> surface(entity, name, hinge))
                           );
                        } else {
                           RenderAssembly.Animation animation = name.equals("canopy")
                              ? frame -> AircraftClient.pose(entity, name)
                              : (name.equals("seat") ? frame -> entity.ejection() >= 2 ? AWAY : IN_PLACE : null);
                           if (OUTSIDE_ONLY.contains(mesh.material())) {
                              RenderAssembly.Animation baseAnim = animation;
                              boolean glass = "glass".equals(mesh.material());
                              animation = frame -> {
                                 RenderAssembly.LocalPose pose = baseAnim == null ? IN_PLACE : baseAnim.sample(frame);
                                 // CockpitRain supplies the tinted glass under shader packs.
                                 // Keep the frame geometry, but do not paint a second glass skin.
                                 if (glass && ivf.forge.client.IrisCompat.shaderPackInUse())
                                    return new RenderAssembly.LocalPose(pose.offset(), pose.rotation(), false);
                                 return outsideOnly(entity, pose);
                              };
                           }

                           bindings.add(
                              new RenderAssembly.Binding(
                                 model,
                                 mesh.id(),
                                 body,
                                 Vec3.ZERO,
                                 Quat.IDENTITY,
                                 1.0,
                                 !name.equals("canopy") && !name.equals("lights") ? material : thin,
                                 animation
                              )
                           );
                        }
                     }
                  }
               }
            }

            for (int i = 0; i < 9; i++) {
               if (!stores.get(i).isEmpty()) {
                  Vec3 point = F16Points.PYLONS.get(i);
                  F16Stores.Drawn drawn = F16Stores.model(loadout.slot(i).type(), i + 1);
                  if (drawn != null) {
                     ObjModel storeModel = store(resources, drawn.model(), drawn.mirror() && point.x() < 0.0);
                     BodyHandle body = aircraft.airframe().carrier(point);
                     RenderAssembly.Material look = drawn.texture().equals("ivf:textures/f16/f16_grey.png")
                        ? material
                        : new RenderAssembly.Material(drawn.texture(), RenderAssembly.Pass.CUTOUT, false, false);

                     for (ObjModel.Mesh meshx : storeModel.meshes()) {
                        bindings.add(new RenderAssembly.Binding(storeModel, meshx.id(), body, point, Quat.IDENTITY, 1.0, look));
                     }
                  }
               }
            }

            PreflightModel.add(bindings, entity, aircraft.airframe(), resources);
            RenderAssembly render = new RenderAssembly(bindings);
            CACHE.put(entity, new F16Model.Cached(resources.generation(), physics, List.copyOf(stores), render));
            return render;
         } catch (IOException var22) {
            throw new IllegalStateException("F-16 model resources", var22);
         }
      }
   }

   public static ObjModel body(ForgeModelResources resources) throws IOException {
      if (split != null && splitGeneration == resources.generation()) {
         return split;
      } else {
         ObjModel source = resources.model("ivf:objmodels/f16/f16.obj");
         ArrayList<ObjModel.Mesh> meshes = new ArrayList<>();

         for (ObjModel.Mesh mesh : source.meshes()) {
            if (!mesh.name().equals("fuselage")) {
               meshes.add(new ObjModel.Mesh(meshes.size(), mesh.name(), mesh.material(), mesh.vertices(), mesh.bounds()));
            } else {
               EnumMap<F16Part, List<ObjModel.Vertex>> parts = new EnumMap<>(F16Part.class);
               List<ObjModel.Vertex> v = mesh.vertices();

               for (int t = 0; t < v.size(); t += 3) {
                  double z = (v.get(t).position().z() + v.get(t + 1).position().z() + v.get(t + 2).position().z()) / 3.0;
                  List<ObjModel.Vertex> list = parts.computeIfAbsent(F16Part.ofFuselage(z), k -> new ArrayList<>());
                  list.add(v.get(t));
                  list.add(v.get(t + 1));
                  list.add(v.get(t + 2));
               }

               for (Entry<F16Part, List<ObjModel.Vertex>> e : parts.entrySet()) {
                  meshes.add(
                     new ObjModel.Mesh(
                        meshes.size(),
                        "fuselage#" + e.getKey().name(),
                        mesh.material(),
                        e.getValue(),
                        ObjModel.boundsOf(e.getValue().stream().map(ObjModel.Vertex::position).toList())
                     )
                  );
               }
            }
         }

         split = new ObjModel(meshes, source.materialLibraries(), source.diagnostics());
         splitGeneration = resources.generation();
         return split;
      }
   }

   static ObjModel store(ForgeModelResources resources, String name, boolean mirrored) throws IOException {
      if (storeGeneration != resources.generation()) {
         STORE_MODELS.clear();
         storeGeneration = resources.generation();
      }

      String key = name + (mirrored ? "#mirrored" : "");
      ObjModel cached = STORE_MODELS.get(key);
      if (cached != null) {
         return cached;
      } else {
         ObjModel source = resources.model(name);
         ObjModel out = source;
         if (mirrored) {
            ArrayList<ObjModel.Mesh> meshes = new ArrayList<>();

            for (ObjModel.Mesh mesh : source.meshes()) {
               List<ObjModel.Vertex> v = mesh.vertices();
               ArrayList<ObjModel.Vertex> flipped = new ArrayList<>(v.size());

               for (int t = 0; t + 2 < v.size(); t += 3) {
                  for (int k : new int[]{0, 2, 1}) {
                     ObjModel.Vertex a = v.get(t + k);
                     flipped.add(
                        new ObjModel.Vertex(
                           new Vec3(-a.position().x(), a.position().y(), a.position().z()),
                           a.normal() == null ? null : new Vec3(-a.normal().x(), a.normal().y(), a.normal().z()),
                           a.u(),
                           a.v()
                        )
                     );
                  }
               }

               meshes.add(
                  new ObjModel.Mesh(
                     meshes.size(), mesh.name(), mesh.material(), flipped, ObjModel.boundsOf(flipped.stream().map(ObjModel.Vertex::position).toList())
                  )
               );
            }

            out = new ObjModel(meshes, source.materialLibraries(), source.diagnostics());
         }

         STORE_MODELS.put(key, out);
         return out;
      }
   }

   static boolean fromCockpit(F16Entity entity) {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() == entity && mc.options.getCameraType().isFirstPerson();
   }

   private static RenderAssembly.LocalPose outsideOnly(F16Entity entity, RenderAssembly.LocalPose pose) {
      return pose.visible() && fromCockpit(entity) ? new RenderAssembly.LocalPose(pose.offset(), pose.rotation(), false) : pose;
   }

   private static RenderAssembly.LocalPose turned(Vec3 pivot, Vec3 axis, double radians) {
      if (radians == 0.0) {
         return IN_PLACE;
      } else {
         Quat q = Quat.axisAngle(axis, radians);
         return new RenderAssembly.LocalPose(pivot.subtract(q.rotate(pivot)), q);
      }
   }

   private static RenderAssembly.LocalPose surface(F16Entity entity, String name, F16Model.Hinge hinge) {
      F16Network.State s = entity.shown();
      return turned(hinge.pivot(), hinge.axis(), s == null ? 0.0 : Math.toRadians(s.surface(name)));
   }

   private static double doorTravel(F16Entity entity) {
      F16Network.State s = entity.shown();
      return s == null ? 0.0 : Math.max(0.0F, Math.min(1.0F, s.gearProgress()));
   }

   private static RenderAssembly.LocalPose gearPose(F16Entity entity, LandingGear.Leg leg, Vec3 offset) {
      F16Network.State s = entity.shown();
      boolean stowed = s != null && s.gearPhase() == LandingGear.Phase.UP.ordinal() && s.gearProgress() >= 0.999;
      return new RenderAssembly.LocalPose(offset, Quat.IDENTITY, !stowed);
   }

   private record Cached(long generation, Object assembly, List<String> stores, RenderAssembly render) {
   }

   private record Door(Vec3 pivot, Vec3 axis, double degrees) {
   }

   private record Hinge(Vec3 pivot, Vec3 axis) {
   }
}
