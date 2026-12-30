package ivf.forge.aircraft.ah1z.client;

import ivf.aircraft.ah1z.Ah1zAirframe;
import ivf.aircraft.ah1z.Ah1zDamageModel;
import ivf.aircraft.ah1z.Ah1zDrive;
import ivf.aircraft.ah1z.Ah1zGeometry;
import ivf.aircraft.ah1z.Ah1zLoadout;
import ivf.aircraft.ah1z.Ah1zPart;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.ah1z.Ah1zTss;
import ivf.aircraft.stores.Loadout;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.ah1z.Ah1zAssembly;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.Ah1zWeaponNetwork;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.aircraft.frame.client.AircraftWreckLook;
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
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;

public final class Ah1zModel {
   public static final String MODEL = "ivf:objmodels/qmp/ah1z/ah1z.obj";
   public static final String ROTOR = "ivf:objmodels/qmp/ah1z/ah_rotor.obj";
   public static final String TURRET = "ivf:objmodels/qmp/ah1z/ah1z_turr.obj";
   public static final String TEXTURE = "ivf:textures/qmp/ah1z/ah1z_marine.png";
   public static final String DISC_TEXTURE = "ivf:textures/qmp/ah1z/rotor_disc.png";
   public static final String STORES = "ivf:objmodels/qmp/ah1z/stores/";
   public static final String STORE_TEXTURE = "ivf:textures/aircraft/stores_all.png";
   private static final double HUB_RADIUS = 0.9;
   private static final Quat ROTOR_LAID = Quat.axisAngle(Vec3.X, -Math.PI / 2);
   private static final RenderAssembly.LocalPose IN_PLACE = new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY);
   private static final RenderAssembly.LocalPose HIDDEN = new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY, false);
   private static final Map<Ah1zEntity, Ah1zModel.Cached> CACHE = new WeakHashMap<>();
   private static final Map<Ah1zEntity, Ah1zModel.Spin> SPIN = new WeakHashMap<>();
   private static ObjModel split;
   private static ObjModel rotor;
   private static ObjModel disc;
   private static long splitGeneration = -1L;
   private static final double TAIL_DISC_SCALE = 0.2097680828494626;
   private static final RenderAssembly.LocalPose TAIL_DISC = new RenderAssembly.LocalPose(
      new Vec3(0.6825, Ah1zGeometry.TAIL_ROTOR_HUB.y(), Ah1zGeometry.TAIL_ROTOR_HUB.z()), Quat.axisAngle(Vec3.Z, -Math.PI / 2)
   );

   private Ah1zModel() {
   }

   static void clear() {
      CACHE.clear();
      SPIN.clear();
   }

   static ForgePhysicsModelRenderer.View view(Ah1zEntity entity, float partial) {
      spin(entity);
      return AircraftWreckLook.view(entity, new ForgePhysicsModelRenderer.View(assembly(entity), entity.assembly().binding().renderFrame(partial)));
   }

   private static void spin(Ah1zEntity e) {
      Ah1zModel.Spin s = SPIN.computeIfAbsent(e, k -> new Ah1zModel.Spin());
      long now = System.nanoTime();
      double dt = s.nanos != 0L && !Minecraft.getInstance().isPaused() ? Math.max(0.0, Math.min(0.1, (now - s.nanos) * 1.0E-9)) : 0.0;
      s.nanos = now;
      Ah1zDrive d = e.drive();
      s.main = (s.main + d.rotorRpm() * 2.0 * Math.PI / 60.0 * dt) % (Math.PI * 2);
      s.tail = (s.tail + d.tailRpm() * 2.0 * Math.PI / 60.0 * dt) % (Math.PI * 2);
      Ah1zWeaponNetwork.State weapons = Ah1zTssClient.state(e);
      if (weapons != null) {
         if (s.rounds >= 0 && weapons.gun() < s.rounds) {
            s.firing = now;
         }

         s.rounds = weapons.gun();
         if (now - s.firing < 250000000L) {
            s.gun = (s.gun + 22.689280275926283 * dt) % (Math.PI * 2);
         }
      }
   }

   public static double rotorAngle(Ah1zEntity e) {
      Ah1zModel.Spin s = SPIN.get(e);
      return s == null ? 0.0 : s.main;
   }

   public static double tailAngle(Ah1zEntity e) {
      Ah1zModel.Spin s = SPIN.get(e);
      return s == null ? 0.0 : s.tail;
   }

   static RenderAssembly assembly(Ah1zEntity entity) {
      ForgeModelResources resources = ForgeModelResources.get();
      Ah1zAssembly physics = entity.assembly();
      Ah1zModel.Cached cached = CACHE.get(entity);
      ArrayList<String> stores = new ArrayList<>();

      for (int i = 0; i < Ah1zLoadout.STATIONS; i++) {
         Loadout.Slot s = entity.loadout().slot(i);
         stores.add(s.empty() ? "" : s.type().packPart() + ":" + s.rounds());
      }

      if (cached != null && cached.generation == resources.generation() && cached.assembly == physics && cached.stores.equals(stores)) {
         return cached.render;
      } else {
         try {
            ObjModel model = body(resources);
            Ah1zAirframe airframe = physics.airframe();
            BodyHandle fuselage = physics.fuselage();
            RenderAssembly.Material material = new RenderAssembly.Material("ivf:textures/qmp/ah1z/ah1z_marine.png", RenderAssembly.Pass.CUTOUT, false, false);
            RenderAssembly.Material thin = new RenderAssembly.Material("ivf:textures/qmp/ah1z/ah1z_marine.png", RenderAssembly.Pass.CUTOUT, false, true);
            ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();

            for (ObjModel.Mesh mesh : model.meshes()) {
               String name = mesh.name();
               if (name.startsWith("body#")) {
                  bindings.add(
                     new RenderAssembly.Binding(model, mesh.id(), airframe.body(Ah1zPart.valueOf(name.substring(5))), Vec3.ZERO, Quat.IDENTITY, 1.0, material)
                  );
               } else {
                  switch (name) {
                     case "camera":
                     case "base_camera":
                        bindings.add(new RenderAssembly.Binding(model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> {
                           Ah1zWeaponNetwork.State s = Ah1zTssClient.state(entity);
                           Quat q = s == null ? Quat.IDENTITY : Ah1zTss.rotation(s.azimuth(), name.equals("base_camera") ? 0.0 : s.elevation());
                           return new RenderAssembly.LocalPose(Ah1zTss.SENSOR.subtract(q.rotate(Ah1zTss.SENSOR)), q);
                        }));
                        break;
                     case "hatch1":
                     case "hatch2":
                        bindings.add(
                           new RenderAssembly.Binding(
                              model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> AircraftClient.pose(entity, name)
                           )
                        );
                        break;
                     case "vint#hub":
                        bindings.add(
                           new RenderAssembly.Binding(
                              model, mesh.id(), airframe.body(Ah1zPart.TAIL_BOOM), Vec3.ZERO, Quat.IDENTITY, 1.0, thin, frame -> tailRotor(entity)
                           )
                        );
                        break;
                     case "vint#blades":
                        bindings.add(
                           new RenderAssembly.Binding(
                              model,
                              mesh.id(),
                              airframe.body(Ah1zPart.TAIL_BOOM),
                              Vec3.ZERO,
                              Quat.IDENTITY,
                              1.0,
                              thin,
                              frame -> !entity.damage().failed(Ah1zDamageModel.System.TAIL_ROTOR) && Ah1zDrive.blur(entity.drive().rotor()) < 1.0
                                 ? tailRotor(entity)
                                 : HIDDEN
                           )
                        );
                        break;
                     default:
                        bindings.add(new RenderAssembly.Binding(model, mesh.id(), fuselage, Vec3.ZERO, Quat.IDENTITY, 1.0, material));
                  }
               }
            }

            ObjModel rotorModel = rotor(resources);

            for (ObjModel.Mesh meshx : rotorModel.meshes()) {
               boolean hub = meshx.name().endsWith("#hub");
               bindings.add(
                  new RenderAssembly.Binding(
                     rotorModel,
                     meshx.id(),
                     fuselage,
                     Vec3.ZERO,
                     Quat.IDENTITY,
                     1.0,
                     thin,
                     frame -> !hub
                           && (
                              entity.damage().failed(Ah1zDamageModel.System.ROTOR) && !entity.lost(Su25Debris.Kind.AH1Z_BLADE)
                                 || !(Ah1zDrive.blur(entity.drive().rotor()) < 1.0)
                           )
                        ? HIDDEN
                        : rotorPose(entity)
                  )
               );
            }

            ObjModel discModel = disc();
            RenderAssembly.Material discMaterial = new RenderAssembly.Material(
               "ivf:textures/qmp/ah1z/rotor_disc.png", RenderAssembly.Pass.TRANSLUCENT, false, true
            );
            bindings.add(
               new RenderAssembly.Binding(
                  discModel,
                  0,
                  fuselage,
                  Vec3.ZERO,
                  Quat.IDENTITY,
                  1.0,
                  discMaterial,
                  frame -> !entity.damage().failed(Ah1zDamageModel.System.ROTOR) && Ah1zDrive.blur(entity.drive().rotor()) > 0.0 ? discPose(entity) : HIDDEN
               )
            );
            bindings.add(
               new RenderAssembly.Binding(
                  discModel,
                  0,
                  airframe.body(Ah1zPart.TAIL_BOOM),
                  Vec3.ZERO,
                  Quat.IDENTITY,
                  0.2097680828494626,
                  discMaterial,
                  frame -> !entity.damage().failed(Ah1zDamageModel.System.TAIL_ROTOR) && Ah1zDrive.blur(entity.drive().rotor()) > 0.0 ? TAIL_DISC : HIDDEN
               )
            );
            ObjModel turret = resources.model("ivf:objmodels/qmp/ah1z/ah1z_turr.obj");

            for (ObjModel.Mesh meshx : turret.meshes()) {
               boolean cradle = !meshx.name().equals("gun");
               boolean barrels = meshx.name().equals("gun_turret");
               bindings.add(
                  new RenderAssembly.Binding(
                     turret,
                     meshx.id(),
                     fuselage,
                     Vec3.ZERO,
                     Quat.IDENTITY,
                     1.0,
                     material,
                     frame -> {
                        RenderAssembly.LocalPose base = turret(entity, cradle);
                        if (!barrels) {
                           return base;
                        } else {
                           Ah1zModel.Spin spin = SPIN.get(entity);
                           Quat q = Quat.axisAngle(Vec3.Z, spin == null ? 0.0 : spin.gun);
                           Vec3 centre = Ah1zPoints.TURRET_MUZZLE.subtract(Ah1zPoints.TURRET);
                           return new RenderAssembly.LocalPose(
                              base.offset().add(base.rotation().rotate(centre.subtract(q.rotate(centre)))), base.rotation().multiply(q)
                           );
                        }
                     }
                  )
               );
            }

            RenderAssembly.Material storeMaterial = new RenderAssembly.Material(
               "ivf:textures/aircraft/stores_all.png", RenderAssembly.Pass.CUTOUT, false, false
            );

            label109:
            for (int i = 0; i < Ah1zLoadout.STATIONS; i++) {
               Loadout.Slot slot = entity.loadout().slot(i);
               if (!slot.empty()) {
                  Vec3 pylon = Ah1zPoints.PYLONS.get(i);
                  ObjModel store = resources.model("ivf:objmodels/qmp/ah1z/stores/" + slot.type().packPart() + ".obj");
                  Iterator var20 = store.meshes().iterator();

                  while (true) {
                     ObjModel.Mesh meshx;
                     String name;
                     while (true) {
                        if (!var20.hasNext()) {
                           continue label109;
                        }

                        meshx = (ObjModel.Mesh)var20.next();
                        name = meshx.name();
                        int fired = slot.type().rounds() - slot.rounds();
                        if (!name.startsWith("$r")) {
                           break;
                        }

                        try {
                           if (Integer.parseInt(name.substring(2)) <= fired) {
                              continue;
                           }
                        } catch (NumberFormatException var25) {
                        }
                        break;
                     }

                     if (!name.equals("$1") || slot.rounds() != 0) {
                        bindings.add(new RenderAssembly.Binding(store, meshx.id(), airframe.carrier(pylon), pylon, Ah1zLoadout.rotation(i), 1.0, storeMaterial));
                     }
                  }
               }
            }

            RenderAssembly render = new RenderAssembly(bindings);
            CACHE.put(entity, new Ah1zModel.Cached(resources.generation(), physics, List.copyOf(stores), render));
            return render;
         } catch (IOException var26) {
            throw new IllegalStateException("AH-1Z model resources", var26);
         }
      }
   }

   public static ObjModel body(ForgeModelResources resources) throws IOException {
      if (split != null && splitGeneration == resources.generation()) {
         return split;
      } else {
         ObjModel source = resources.model("ivf:objmodels/qmp/ah1z/ah1z.obj");
         ArrayList<ObjModel.Mesh> meshes = new ArrayList<>();

         for (ObjModel.Mesh mesh : source.meshes()) {
            if (mesh.name().equals("vint")) {
               ArrayList<ObjModel.Vertex> hub = new ArrayList<>();
               ArrayList<ObjModel.Vertex> blades = new ArrayList<>();
               List<ObjModel.Vertex> v = mesh.vertices();
               Vec3 c = Ah1zGeometry.TAIL_ROTOR_HUB;

               for (int t = 0; t < v.size(); t += 3) {
                  Vec3 a = v.get(t).position();
                  Vec3 b = v.get(t + 1).position();
                  Vec3 d = v.get(t + 2).position();
                  double r = Math.hypot((a.y() + b.y() + d.y()) / 3.0 - c.y(), (a.z() + b.z() + d.z()) / 3.0 - c.z());
                  ArrayList<ObjModel.Vertex> list = r < 0.35 ? hub : blades;
                  list.add(v.get(t));
                  list.add(v.get(t + 1));
                  list.add(v.get(t + 2));
               }

               for (Entry<String, ArrayList<ObjModel.Vertex>> part : List.of(Map.entry("#hub", hub), Map.entry("#blades", blades))) {
                  if (!part.getValue().isEmpty()) {
                     meshes.add(
                        new ObjModel.Mesh(
                           meshes.size(),
                           mesh.name() + part.getKey(),
                           mesh.material(),
                           part.getValue(),
                           ObjModel.boundsOf(part.getValue().stream().map(ObjModel.Vertex::position).toList())
                        )
                     );
                  }
               }
            } else if (!mesh.name().equals("body")) {
               meshes.add(new ObjModel.Mesh(meshes.size(), mesh.name(), mesh.material(), mesh.vertices(), mesh.bounds()));
            } else {
               List<ObjModel.Vertex> v = mesh.vertices();
               Ah1zPart[] parts = Ah1zPart.ofTriangles(v.stream().map(ObjModel.Vertex::position).toList());
               EnumMap<Ah1zPart, List<ObjModel.Vertex>> byPart = new EnumMap<>(Ah1zPart.class);

               for (int t = 0; t < parts.length; t++) {
                  List<ObjModel.Vertex> list = byPart.computeIfAbsent(parts[t], k -> new ArrayList<>());
                  list.add(v.get(3 * t));
                  list.add(v.get(3 * t + 1));
                  list.add(v.get(3 * t + 2));
               }

               for (Entry<Ah1zPart, List<ObjModel.Vertex>> e : byPart.entrySet()) {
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
            }
         }

         split = new ObjModel(meshes, source.materialLibraries(), source.diagnostics());
         rotor = null;
         splitGeneration = resources.generation();
         return split;
      }
   }

   public static ObjModel rotor(ForgeModelResources resources) throws IOException {
      if (rotor != null) {
         return rotor;
      } else {
         ObjModel source = resources.model("ivf:objmodels/qmp/ah1z/ah_rotor.obj");
         ArrayList<ObjModel.Mesh> meshes = new ArrayList<>();

         for (ObjModel.Mesh mesh : source.meshes()) {
            ArrayList<ObjModel.Vertex> hub = new ArrayList<>();
            ArrayList<ObjModel.Vertex> blades = new ArrayList<>();
            List<ObjModel.Vertex> v = mesh.vertices();

            for (int t = 0; t < v.size(); t += 3) {
               Vec3 a = v.get(t).position();
               Vec3 b = v.get(t + 1).position();
               Vec3 c = v.get(t + 2).position();
               double r = Math.hypot((a.x() + b.x() + c.x()) / 3.0, (a.y() + b.y() + c.y()) / 3.0);
               ArrayList<ObjModel.Vertex> list = r < 0.9 ? hub : blades;
               list.add(v.get(t));
               list.add(v.get(t + 1));
               list.add(v.get(t + 2));
            }

            for (Entry<String, ArrayList<ObjModel.Vertex>> part : List.of(Map.entry("#hub", hub), Map.entry("#blades", blades))) {
               if (!part.getValue().isEmpty()) {
                  meshes.add(
                     new ObjModel.Mesh(
                        meshes.size(),
                        mesh.name() + part.getKey(),
                        mesh.material(),
                        part.getValue(),
                        ObjModel.boundsOf(part.getValue().stream().map(ObjModel.Vertex::position).toList())
                     )
                  );
               }
            }
         }

         rotor = new ObjModel(meshes, source.materialLibraries(), source.diagnostics());
         return rotor;
      }
   }

   private static ObjModel disc() {
      if (disc != null) {
         return disc;
      } else {
         int n = 48;
         double r = 9.38956;
         double y = 5.143000000000001 - Ah1zGeometry.ROTOR_HUB.y();
         Vec3 up = Vec3.Y;
         ArrayList<ObjModel.Vertex> v = new ArrayList<>();

         for (int i = 0; i < n; i++) {
            double a0 = (Math.PI * 2) * i / n;
            double a1 = (Math.PI * 2) * (i + 1) / n;
            Vec3 p0 = new Vec3(r * Math.cos(a0), y, r * Math.sin(a0));
            Vec3 p1 = new Vec3(r * Math.cos(a1), y, r * Math.sin(a1));
            v.add(new ObjModel.Vertex(new Vec3(0.0, y, 0.0), up, 0.5, 0.5));
            v.add(new ObjModel.Vertex(p1, up, 0.5 + p1.x() / (2.0 * r), 0.5 + p1.z() / (2.0 * r)));
            v.add(new ObjModel.Vertex(p0, up, 0.5 + p0.x() / (2.0 * r), 0.5 + p0.z() / (2.0 * r)));
         }

         disc = new ObjModel(
            List.of(new ObjModel.Mesh(0, "rotor_disc", "rotor_disc", v, ObjModel.boundsOf(v.stream().map(ObjModel.Vertex::position).toList()))), List.of()
         );
         return disc;
      }
   }

   private static Quat tilt(Ah1zEntity e) {
      Ah1zDrive d = e.drive();
      return Quat.axisAngle(Vec3.X, -d.flapLongitudinal()).multiply(Quat.axisAngle(Vec3.Z, d.flapLateral()));
   }

   private static RenderAssembly.LocalPose rotorPose(Ah1zEntity e) {
      Quat q = tilt(e).multiply(Quat.axisAngle(Vec3.Y, rotorAngle(e))).multiply(ROTOR_LAID);
      return new RenderAssembly.LocalPose(Ah1zGeometry.ROTOR_HUB, q);
   }

   private static RenderAssembly.LocalPose discPose(Ah1zEntity e) {
      return new RenderAssembly.LocalPose(Ah1zGeometry.ROTOR_HUB, tilt(e).multiply(Quat.axisAngle(Vec3.Y, rotorAngle(e) * 0.05)));
   }

   private static RenderAssembly.LocalPose tailRotor(Ah1zEntity e) {
      double a = tailAngle(e);
      if (a == 0.0) {
         return IN_PLACE;
      } else {
         Vec3 hub = Ah1zGeometry.TAIL_ROTOR_HUB;
         Quat q = Quat.axisAngle(Ah1zGeometry.TAIL_ROTOR_AXIS, a);
         return new RenderAssembly.LocalPose(hub.subtract(q.rotate(hub)), q);
      }
   }

   private static RenderAssembly.LocalPose turret(Ah1zEntity e, boolean cradle) {
      Ah1zAssembly a = e.assembly();
      Quat yaw = Quat.axisAngle(Vec3.Y, Math.toRadians(a.turretAzimuth()));
      if (!cradle) {
         return new RenderAssembly.LocalPose(Ah1zPoints.TURRET, yaw);
      } else {
         Vec3 hinge = Ah1zPoints.TURRET_PITCH_PIVOT.subtract(Ah1zPoints.TURRET);
         Quat pitch = Quat.axisAngle(Vec3.X, -Math.toRadians(a.turretElevation()));
         Vec3 offset = Ah1zPoints.TURRET.add(yaw.rotate(hinge.subtract(pitch.rotate(hinge))));
         return new RenderAssembly.LocalPose(offset, yaw.multiply(pitch));
      }
   }

   private record Cached(long generation, Object assembly, List<String> stores, RenderAssembly render) {
   }

   private static final class Spin {
      double main;
      double tail;
      double gun;
      long nanos;
      long firing;
      int rounds = -1;
   }
}
