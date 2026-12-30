package ivf.forge.aircraft.frame.client;

import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.mi8.Mi8Geometry;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.ah1z.client.Ah1zModel;
import ivf.forge.aircraft.client.Su25Model;
import ivf.forge.aircraft.f16.client.F16Model;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.client.Mi8Model;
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
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.Util;
import net.minecraft.world.entity.Entity;

public final class AircraftWreckLook {
   private static final double FAR = 1.0E9;
   private static final Map<Su25Debris.Kind, List<MeshCut.Plane>> REGIONS = new EnumMap<>(
      Map.of(
         Su25Debris.Kind.SU25_NOSE,
         MeshCut.box(new Vec3(-1.0E9, -1.0E9, 6.07), new Vec3(1.0E9, 1.0E9, 1.0E9)),
         Su25Debris.Kind.SU25_ENGINE_LEFT,
         MeshCut.box(new Vec3(0.45, 0.45, -5.4), new Vec3(1.6, 2.4, -2.3)),
         Su25Debris.Kind.SU25_ENGINE_RIGHT,
         MeshCut.box(new Vec3(-1.6, 0.45, -5.4), new Vec3(-0.45, 2.4, -2.3)),
         Su25Debris.Kind.F16_NOSE,
         MeshCut.box(new Vec3(-1.0E9, -1.0E9, 7.88), new Vec3(1.0E9, 1.0E9, 1.0E9)),
         Su25Debris.Kind.MI8_TANK_LEFT,
         MeshCut.box(new Vec3(1.58, 0.6, -3.5), new Vec3(1.0E9, 1.8, 1.2))
      )
   );
   private static final Map<Su25Debris.Kind, Set<String>> OBJECTS = new EnumMap<>(
      Map.of(
         Su25Debris.Kind.F16_NOZZLE,
         Set.of("nozzle"),
         Su25Debris.Kind.MI8_DOOR_LEFT,
         Set.of("zaddoor"),
         Su25Debris.Kind.MI8_DOOR_RIGHT,
         Set.of("zaddoor2"),
         Su25Debris.Kind.MI8_TANK_RIGHT,
         Set.of("MI8FUEL2"),
         Su25Debris.Kind.MI8_TAIL_ROTOR,
         Set.of("vint2#hub", "vint2#blades"),
         Su25Debris.Kind.AH1Z_TAIL_ROTOR,
         Set.of("vint#hub", "vint#blades"),
         Su25Debris.Kind.AH1Z_DOOR_FRONT,
         Set.of("hatch1"),
         Su25Debris.Kind.AH1Z_DOOR_REAR,
         Set.of("hatch2"),
         Su25Debris.Kind.AH1Z_GUN,
         Set.of("gun", "gun_tur", "gun_turret")
      )
   );
   private static final double MI8_STUB = 5.6;
   private static final double AH1Z_STUB = 3.5;
   private static final Map<Entity, AircraftWreckLook.Look> LOOKS = new WeakHashMap<>();
   private static final Map<ObjModel.Mesh, Map<Integer, Optional<ObjModel>>> REST = new IdentityHashMap<>();
   private static final Map<Su25Debris.Kind, List<AircraftWreckLook.Part>> PIECES = new EnumMap<>(Su25Debris.Kind.class);
   private static long generation = Long.MIN_VALUE;
   private static long polled;

   private AircraftWreckLook() {
   }

   public static ForgePhysicsModelRenderer.View view(AircraftEntity entity, ForgePhysicsModelRenderer.View whole) {
      int soot = entity.soot();
      int lost = entity.lost();
      if (soot == 0 && lost == 0) {
         return whole;
      } else {
         begin();
         AircraftWreckLook.Look look = LOOKS.get(entity);
         if (look == null
            || look.source != whole.assembly()
            || look.soot != soot
            || look.lost != lost
            || look.version != CharredSheets.version
            || !drawn(look.sheets)) {
            look = build(whole.assembly(), soot, lost);
            LOOKS.put(entity, look);
         }

         return new ForgePhysicsModelRenderer.View(look.render, whole.frame());
      }
   }

   private static void begin() {
      long resources = ForgeModelResources.get().generation();
      if (generation != resources) {
         generation = resources;
         REST.clear();
         PIECES.clear();
         LOOKS.clear();
      }

      long now = Util.getMillis();
      if (now - polled >= 8L) {
         polled = now;
         CharredSheets.poll(resources);
      }
   }

   private static boolean drawn(List<CharredSheets.Sheet> sheets) {
      long now = Util.getMillis();

      for (CharredSheets.Sheet s : sheets) {
         if (!s.ready()) {
            return false;
         }

         s.used = now;
      }

      return true;
   }

   private static AircraftWreckLook.Look build(RenderAssembly source, int soot, int lost) {
      HashMap<String, CharredSheets.Sheet> sheets = new HashMap<>();
      BodyHandle hull = null;

      for (RenderAssembly.Binding b : source.bindings()) {
         if (name(b).endsWith("#FUSELAGE")) {
            hull = b.body();
            break;
         }
      }

      ArrayList<RenderAssembly.Binding> out = new ArrayList<>(source.bindings().size());

      for (RenderAssembly.Binding bx : source.bindings()) {
         ObjModel model = bx.model();
         int mesh = bx.mesh();
         RenderAssembly.Material m = bx.material();
         String name = name(bx);
         boolean disc = m.pass() == RenderAssembly.Pass.TRANSLUCENT;
         boolean onHull = bx.body().equals(hull);
         if (lost != 0) {
            if (gone(name, disc, onHull, lost)) {
               continue;
            }

            int cut = onHull && !disc ? cuts(bx, name, lost) : 0;
            if (cut != 0) {
               Optional<ObjModel> rest = rest(model.meshes().get(mesh), name, cut);
               if (rest.isEmpty()) {
                  continue;
               }

               if (rest.get() != model) {
                  model = rest.get();
                  mesh = 0;
                  m = new RenderAssembly.Material(m.texture(), m.pass(), m.emissive(), true);
               }
            }
         }

         if (soot > 0 && !disc) {
            if (m.emissive()) {
               continue;
            }

            CharredSheets.Sheet sheet = sheets.computeIfAbsent(m.texture(), t -> CharredSheets.of(t, soot));
            m = new RenderAssembly.Material(
               sheet == null ? m.texture() : sheet.location, m.pass(), false, m.doubleSided() || name.startsWith("body#") || name.startsWith("fuselage#")
            );
         }

         out.add(
            m == bx.material() && model == bx.model()
               ? bx
               : new RenderAssembly.Binding(model, mesh, bx.body(), bx.offset(), bx.rotation(), bx.scale(), m, bx.animation())
         );
      }

      sheets.values().removeIf(Objects::isNull);
      return new AircraftWreckLook.Look(
         source, soot, lost, CharredSheets.version, out.isEmpty() ? source : new RenderAssembly(out), List.copyOf(sheets.values())
      );
   }

   private static String name(RenderAssembly.Binding b) {
      return b.model().meshes().get(b.mesh()).name();
   }

   private static boolean has(int lost, Su25Debris.Kind kind) {
      return (lost & kind.bit()) != 0;
   }

   private static boolean gone(String name, boolean disc, boolean onHull, int lost) {
      if (!disc) {
         for (Entry<Su25Debris.Kind, Set<String>> e : OBJECTS.entrySet()) {
            if (has(lost, e.getKey()) && e.getValue().contains(name)) {
               return true;
            }
         }

         return false;
      } else {
         return onHull
            ? has(lost, Su25Debris.Kind.MI8_BLADE) || has(lost, Su25Debris.Kind.AH1Z_BLADE)
            : has(lost, Su25Debris.Kind.MI8_TAIL_ROTOR) || has(lost, Su25Debris.Kind.AH1Z_TAIL_ROTOR);
      }
   }

   private static int cuts(RenderAssembly.Binding b, String name, int lost) {
      if (name.startsWith("vint#blade")) {
         return lost & Su25Debris.Kind.MI8_BLADE.bit();
      } else if (name.equals("base_vint#blades")) {
         return lost & Su25Debris.Kind.AH1Z_BLADE.bit();
      } else if (b.animation() == null && b.scale() == 1.0 && !(b.offset().length() > 1.0E-9)) {
         int out = 0;

         for (Su25Debris.Kind kind : REGIONS.keySet()) {
            out |= lost & kind.bit();
         }

         return out;
      } else {
         return 0;
      }
   }

   private static Optional<ObjModel> rest(ObjModel.Mesh mesh, String name, int cut) {
      return REST.computeIfAbsent(mesh, k -> new HashMap<>()).computeIfAbsent(cut, k -> {
         List<ObjModel.Vertex> v = mesh.vertices();
         if (cut == Su25Debris.Kind.MI8_BLADE.bit()) {
            v = MeshCut.inside(v, List.of(mi8Break(mesh)));
         } else if (cut == Su25Debris.Kind.AH1Z_BLADE.bit()) {
            v = MeshCut.inside(v, MeshCut.box(new Vec3(-3.5, -3.5, -1.0E9), new Vec3(3.5, 3.5, 1.0E9)));
         } else {
            for (Entry<Su25Debris.Kind, List<MeshCut.Plane>> e : REGIONS.entrySet()) {
               if (has(cut, e.getKey())) {
                  v = MeshCut.outside(v, e.getValue());
               }
            }
         }

         return Optional.ofNullable(MeshCut.model(mesh, v));
      });
   }

   private static MeshCut.Plane mi8Break(ObjModel.Mesh blade) {
      Vec3 way = span(blade);
      return new MeshCut.Plane(way, way.dot(Mi8Geometry.ROTOR_HUB) + 5.6);
   }

   private static Vec3 span(ObjModel.Mesh blade) {
      Vec3 hub = Mi8Geometry.ROTOR_HUB;
      Vec3 up = Mi8Geometry.ROTOR_AXIS.normalized();
      Vec3 far = Vec3.X;
      double most = 0.0;

      for (ObjModel.Vertex v : blade.vertices()) {
         Vec3 d = v.position().subtract(hub);
         d = d.subtract(up.multiply(d.dot(up)));
         if (d.length() > most) {
            most = d.length();
            far = d;
         }
      }

      return far.normalized();
   }

   public static RenderAssembly piece(Su25Debris e, BodyHandle handle) throws IOException {
      Su25Debris.Kind kind = e.kind();
      if (!kind.broken()) {
         return null;
      } else {
         begin();
         List<AircraftWreckLook.Part> parts = PIECES.get(kind);
         if (parts == null) {
            PIECES.put(kind, parts = parts(kind));
         }

         ArrayList<RenderAssembly.Binding> out = new ArrayList<>(parts.size());

         for (AircraftWreckLook.Part p : parts) {
            out.add(new RenderAssembly.Binding(p.model, p.mesh, handle, p.offset, Quat.IDENTITY, 1.0, material(p.texture, p.doubleSided, e.soot())));
         }

         return new RenderAssembly(out);
      }
   }

   public static RenderAssembly.Material charred(RenderAssembly.Material clean, int soot) {
      begin();
      return material(clean.texture(), clean.doubleSided(), soot);
   }

   private static RenderAssembly.Material material(String texture, boolean doubleSided, int soot) {
      CharredSheets.Sheet sheet = CharredSheets.of(texture, soot);
      return new RenderAssembly.Material(sheet == null ? texture : sheet.location, RenderAssembly.Pass.CUTOUT, false, doubleSided);
   }

   private static List<AircraftWreckLook.Part> parts(Su25Debris.Kind kind) throws IOException {
      ForgeModelResources resources = ForgeModelResources.get();
      String type = kind.name().substring(0, kind.name().indexOf(95));
      boolean gun = kind == Su25Debris.Kind.AH1Z_GUN;

      ObjModel model = switch (type) {
         case "SU25" -> Su25Model.body(resources);
         case "F16" -> F16Model.body(resources);
         case "MI8" -> Mi8Model.body(resources);
         default -> gun ? resources.model("ivf:objmodels/qmp/ah1z/ah1z_turr.obj") : Ah1zModel.body(resources);
      };

      String texture = switch (type) {
         case "SU25" -> "ivf:textures/qmp/su25/su25_green.png";
         case "F16" -> "ivf:textures/f16/f16_grey.png";
         case "MI8" -> "ivf:textures/mi8/mi8_camo.png";
         default -> "ivf:textures/qmp/ah1z/ah1z_marine.png";
      };
      ArrayList<AircraftWreckLook.Part> out = new ArrayList<>();
      Vec3 middle = kind.center.multiply(-1.0);
      if (kind != Su25Debris.Kind.MI8_BLADE && kind != Su25Debris.Kind.AH1Z_BLADE) {
         if (OBJECTS.containsKey(kind)) {
            Vec3 offset = gun ? Ah1zPoints.TURRET.subtract(kind.center) : middle;

            for (ObjModel.Mesh mesh : model.meshes()) {
               if (OBJECTS.get(kind).contains(mesh.name())) {
                  out.add(new AircraftWreckLook.Part(model, mesh.id(), offset, texture, true));
               }
            }
         } else {
            for (ObjModel.Mesh meshx : model.meshes()) {
               if (!meshx.name().startsWith("#") && !meshx.name().equals("pricel")) {
                  ObjModel cut = MeshCut.model(meshx, MeshCut.inside(meshx.vertices(), REGIONS.get(kind)));
                  if (cut != null && (meshx.name().endsWith("#FUSELAGE") || cut.triangleCount() == meshx.triangleCount())) {
                     out.add(new AircraftWreckLook.Part(cut, 0, middle, texture, true));
                  }
               }
            }
         }
      } else {
         boolean mi8 = kind == Su25Debris.Kind.MI8_BLADE;

         for (ObjModel.Mesh meshxx : (mi8 ? model : Ah1zModel.rotor(resources)).meshes()) {
            if (meshxx.name().equals(mi8 ? "vint#blade0" : "base_vint#blades")) {
               List<ObjModel.Vertex> cut = mi8
                  ? MeshCut.inside(meshxx.vertices(), List.of(mi8Break(meshxx).other()))
                  : MeshCut.inside(meshxx.vertices(), MeshCut.box(new Vec3(3.5, -1.0, -1.0E9), new Vec3(1.0E9, 1.0, 1.0E9)));
               ObjModel laid = MeshCut.model(meshxx, laid(cut, mi8 ? span(meshxx) : Vec3.X, mi8 ? Mi8Geometry.ROTOR_AXIS.normalized() : Vec3.Z));
               if (laid != null) {
                  out.add(new AircraftWreckLook.Part(laid, 0, Vec3.ZERO, texture, true));
               }
            }
         }
      }

      if (out.isEmpty()) {
         throw new IOException("nothing of the model is " + kind);
      } else {
         return List.copyOf(out);
      }
   }

   private static List<ObjModel.Vertex> laid(List<ObjModel.Vertex> v, Vec3 span, Vec3 up) {
      if (v.isEmpty()) {
         return v;
      } else {
         Vec3 side = up.cross(span).normalized();
         Vec3 middle = ObjModel.boundsOf(v.stream().map(x -> in(x.position(), side, up, span)).toList()).center();
         return v.stream()
            .map(x -> new ObjModel.Vertex(in(x.position(), side, up, span).subtract(middle), in(x.normal(), side, up, span).normalized(), x.u(), x.v()))
            .toList();
      }
   }

   private static Vec3 in(Vec3 p, Vec3 side, Vec3 up, Vec3 span) {
      return new Vec3(p.dot(side), p.dot(up), p.dot(span));
   }

   private record Look(RenderAssembly source, int soot, int lost, int version, RenderAssembly render, List<CharredSheets.Sheet> sheets) {
   }

   private record Part(ObjModel model, int mesh, Vec3 offset, String texture, boolean doubleSided) {
   }
}
