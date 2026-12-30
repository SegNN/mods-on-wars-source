package ivf.forge.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.aircraft.ah1z.Ah1zGeometry;
import ivf.aircraft.mi8.Mi8Flight;
import ivf.aircraft.mi8.Mi8Geometry;
import ivf.aircraft.mi8.Mi8Variant;
import ivf.forge.aircraft.Su25Registry;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.Ah1zRegistry;
import ivf.forge.aircraft.ah1z.client.Ah1zModel;
import ivf.forge.aircraft.f16.F16Registry;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.aircraft.mi8.Mi8Registry;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.FarVehicles;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleCatalog;
import ivf.humvee.VehicleKit;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.TrackedSpec;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class FarModels {
   private static final Logger LOG = LoggerFactory.getLogger(FarModels.class);
   static final int HULL = 0;
   static final int TURRET = 1;
   static final int ROTOR = 2;
   static final int TAIL = 3;
   private static final double LEAST = 0.3;
   private static final long IDLE = 60000L;
   private static final long BYTES = 100663296L;
   private static final Map<FarVehicles.Look, FarModels.Model> MODELS = new HashMap<>();
   private static final Map<String, List<FarModels.Shape>> SHAPES = new HashMap<>();
   private static final Set<FarVehicles.Look> FAILED = new HashSet<>();
   private static long generation = -1L;
   private static long held;
   private static long swept;
   private static boolean made;
   private static int number = -28100000;

   private FarModels() {
   }

   static FarModels.Model known(FarVehicles.Look look) {
      return MODELS.get(look);
   }

   static boolean failed(FarVehicles.Look look) {
      return FAILED.contains(look);
   }

   static void frame() {
      made = false;
      ForgeModelResources resources = ForgeModelResources.get();
      if (resources.generation() != generation) {
         clear();
         generation = resources.generation();
      }

      long now = System.currentTimeMillis();
      if (now - swept >= 2000L) {
         swept = now;

         for (List<FarModels.Shape> shapes : SHAPES.values()) {
            for (FarModels.Shape s : shapes) {
               if (s.bytes > 0L && now - s.used > 60000L) {
                  s.close();
               }
            }
         }
      }
   }

   private static void clear() {
      SHAPES.values().forEach(l -> l.forEach(FarModels.Shape::close));
      SHAPES.clear();
      MODELS.clear();
      FAILED.clear();
   }

   static void make(ClientLevel level, FarVehicles.Look look, double x, double y, double z) {
      if (ForgeModelResources.get().generation() == generation) {
         long started = System.nanoTime();
         Entity vehicle = null;

         try {
            vehicle = vehicle(level, look);
            if (vehicle != null) {
               vehicle.setPos(x, y, z);
               vehicle.setOldPosAndRot();
               FarModels.Model model = picture(vehicle, look);
               MODELS.put(look, model);
               LOG.info(
                  "IVF: the distant picture of {} ({} parts) in {} ms",
                  new Object[]{look.model(), model.parts().size(), (System.nanoTime() - started) / 1000000L}
               );
               return;
            }

            FAILED.add(look);
         } catch (LinkageError | RuntimeException var21) {
            FAILED.add(look);
            LOG.warn("IVF: no distant picture of {}", look, var21);
            return;
         } finally {
            if (vehicle != null) {
               try {
                  vehicle.setRemoved(RemovalReason.DISCARDED);
                  vehicle.onClientRemoval();
               } catch (RuntimeException var20) {
                  LOG.warn("IVF: the vehicle of a distant picture was not let go", var20);
               }
            }
         }
      }
   }

   private static <T extends Entity> T made(EntityType<T> type, ClientLevel level) {
      T e = (T)Objects.requireNonNull((T)type.create(level));
      e.setId(--number);
      return e;
   }

   private static Entity vehicle(ClientLevel level, FarVehicles.Look look) {
      String id = look.model();
      if (id == null) {
         return null;
      } else if (id.equals("su25:su25")) {
         return made(Su25Registry.SU25.get(), level);
      } else if (id.equals("f16:f16")) {
         return made(F16Registry.F16.get(), level);
      } else if (id.equals("ah1z:ah1z")) {
         return made(Ah1zRegistry.AH1Z.get(), level);
      } else if (!id.equals("mi8:mi8") && !id.equals("mi8:mi8amtsh")) {
         List<VehicleKit> kits = VehicleKit.fromMask(look.kits());
         TrackedSpec tracked = TrackedSpec.byModelId(id).orElse(null);
         if (tracked != null) {
            Bmp2Entity e = made(VehicleRegistry.tracked(tracked), level);
            HumveeLivery.parse(look.paint()).ifPresent(e::setPaint);
            e.setKits(kits);
            return e;
         } else {
            HumveeVariant variant = VehicleCatalog.variant(id).orElse(null);
            if (variant == null) {
               return null;
            } else {
               HumveeEntity e = made((EntityType<HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
               CompoundTag tag = new CompoundTag();
               tag.putString("IvfVariant", variant.id());
               tag.putString("IvfLivery", look.paint());
               e.load(tag);
               e.setKits(kits);
               return e;
            }
         }
      } else {
         Mi8Entity e = made((EntityType<Mi8Entity>)Mi8Registry.MI8.get(), level);
         if (id.equals("mi8:mi8amtsh")) {
            e.variant(Mi8Variant.AMTSH);
         }

         return e;
      }
   }

   private static FarModels.Model picture(Entity vehicle, FarVehicles.Look look) {
      if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(vehicle) instanceof ForgePhysicsModelRenderer<?> renderer)) {
         throw new IllegalStateException("No IVF renderer");
      } else {
         HashSet turning = new HashSet();
         BodyHandle turret = null;
         BodyHandle hull;
         if (vehicle instanceof HumveeEntity h) {
            hull = h.rig().car().chassis();
         } else if (vehicle instanceof Bmp2Entity b) {
            Bmp2Rig rig = b.rig();
            hull = rig.hull();
            turret = rig.turret();
            turning.addAll(List.of(rig.turret(), rig.gun(), rig.barrel()));

            for (Bmp2Rig.Hatch hatch : rig.hatches()) {
               if (hatch.spec().turret()) {
                  turning.add(hatch.body());
               }
            }
         } else {
            hull = ((AircraftEntity)vehicle).assembly().binding().root();
         }

         ForgePhysicsModelRenderer.View view = ((ForgePhysicsModelRenderer<Entity>)renderer).view(vehicle, 1.0F);
         Map<String, BodyState> bodies = view.frame().snapshot().bodies();
         BodyState root = bodies.get(hull.id());
         Quat back = root.rotation().conjugate();
         ObjModel rotor = null;
         if (vehicle instanceof Ah1zEntity) {
            try {
               rotor = Ah1zModel.rotor(ForgeModelResources.get());
            } catch (IOException var44) {
               throw new IllegalStateException(var44);
            }
         }

         LinkedHashMap<String, List<FarModels.Piece>> pieces = new LinkedHashMap<>();
         HashMap<String, RenderAssembly.Material> materials = new HashMap<>();
         HashMap<String, Integer> groups = new HashMap<>();
         double ax = 1.0E9;
         double ay = 1.0E9;
         double az = 1.0E9;
         double bx = -1.0E9;
         double by = -1.0E9;
         double bz = -1.0E9;

         for (RenderAssembly.Draw draw : view.assembly().drawsForRendering(view.frame(), root.position())) {
            RenderAssembly.Binding binding = draw.binding();
            RenderAssembly.Material material = binding.material();
            if (material.pass() != RenderAssembly.Pass.TRANSLUCENT && !material.emissive()) {
               ObjModel.Mesh mesh = binding.model().meshes().get(binding.mesh());
               double scale = binding.scale();
               Vec3 size = mesh.bounds().size().multiply(scale);
               if (!(size.length() < 0.3)) {
                  Vec3 at = back.rotate(draw.position().subtract(root.position()));
                  if (!(at.length() > 60.0)) {
                     Quat q = back.multiply(draw.rotation());
                     Quaternionf rotation = new Quaternionf((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w());
                     int group = turning.contains(binding.body()) ? 1 : 0;
                     String name = mesh.name();
                     if (vehicle instanceof Mi8Entity) {
                        group = name.startsWith("vint2#") ? 3 : (name.startsWith("vint#") ? 2 : 0);
                     } else if (rotor != null) {
                        group = binding.model() == rotor ? 2 : (name.startsWith("vint") ? 3 : 0);
                     }

                     String key = group + "|" + material.texture() + "|" + material.doubleSided();
                     materials.putIfAbsent(key, material);
                     groups.putIfAbsent(key, group);
                     pieces.computeIfAbsent(key, k -> new ArrayList<>())
                        .add(
                           new FarModels.Piece(
                              mesh,
                              new Matrix4f().translation((float)at.x(), (float)at.y(), (float)at.z()).rotate(rotation).scale((float)scale),
                              new Matrix3f().rotation(rotation)
                           )
                        );
                     if (group != 2 && group != 3) {
                        Vec3 lo = mesh.bounds().min();
                        Vec3 hi = mesh.bounds().max();

                        for (int i = 0; i < 8; i++) {
                           Vec3 p = at.add(
                              q.rotate(new Vec3((i & 1) == 0 ? lo.x() : hi.x(), (i & 2) == 0 ? lo.y() : hi.y(), (i & 4) == 0 ? lo.z() : hi.z()).multiply(scale))
                           );
                           ax = Math.min(ax, p.x());
                           ay = Math.min(ay, p.y());
                           az = Math.min(az, p.z());
                           bx = Math.max(bx, p.x());
                           by = Math.max(by, p.y());
                           bz = Math.max(bz, p.z());
                        }
                     }
                  }
               }
            }
         }

         if (!pieces.isEmpty() && !(ax > bx)) {
            String form = look.model() + "|" + look.kits();
            List<FarModels.Shape> shapes = SHAPES.get(form);
            boolean fresh = shapes == null || shapes.size() != pieces.size();
            if (fresh) {
               if (shapes != null) {
                  shapes.forEach(FarModels.Shape::close);
               }

               shapes = new ArrayList<>();
            }

            ArrayList<FarModels.Part> parts = new ArrayList<>();
            int index = 0;

            for (Entry<String, List<FarModels.Piece>> e : pieces.entrySet()) {
               FarModels.Shape shape;
               if (fresh) {
                  shape = new FarModels.Shape();
                  shape.pieces.addAll(e.getValue());
                  shapes.add(shape);
               } else {
                  shape = shapes.get(index);
               }

               index++;
               parts.add(new FarModels.Part(shape, materials.get(e.getKey()), groups.get(e.getKey())));
            }

            SHAPES.put(form, shapes);
            Vec3 pivot = Vec3.ZERO;
            float bearing = 0.0F;
            if (turret != null) {
               BodyState t = bodies.get(turret.id());
               pivot = back.rotate(t.position().subtract(root.position()));
               Quat r = back.multiply(t.rotation());
               bearing = (float)(2.0 * Math.atan2(r.y(), r.w()));
            }

            double tilt = Mi8Flight.DATA.rotor().shaftTilt();
            boolean mi8 = vehicle instanceof Mi8Entity;
            boolean ah = rotor != null;
            Vec3 min = new Vec3(ax, ay, az);
            Vec3 max = new Vec3(bx, by, bz);
            return new FarModels.Model(
               List.copyOf(parts),
               min,
               max,
               pivot,
               bearing,
               mi8 ? Mi8Geometry.ROTOR_HUB : (ah ? Ah1zGeometry.ROTOR_HUB : Vec3.ZERO),
               mi8 ? new Vec3(0.0, Math.cos(tilt), Math.sin(tilt)) : Vec3.Y,
               mi8 ? Mi8Geometry.TAIL_ROTOR_HUB : (ah ? Ah1zGeometry.TAIL_ROTOR_HUB : Vec3.ZERO),
               Math.max(max.subtract(min).length(), !mi8 && !ah ? 0.0 : 24.0)
            );
         } else {
            throw new IllegalStateException("Nothing is drawn of " + look.model());
         }
      }
   }

   private static void write(BufferBuilder builder, FarModels.Piece piece) {
      for (ObjModel.Vertex v : piece.mesh().vertices()) {
         Vec3 p = v.position();
         Vec3 n = v.normal();
         builder.vertex(piece.place(), (float)p.x(), (float)p.y(), (float)p.z())
            .uv((float)v.u(), (float)v.v())
            .color(255, 255, 255, 255)
            .normal(piece.turn(), (float)n.x(), (float)n.y(), (float)n.z())
            .endVertex();
      }
   }

   record Model(List<FarModels.Part> parts, Vec3 min, Vec3 max, Vec3 turret, float bearing, Vec3 rotor, Vec3 shaft, Vec3 tail, double size) {
   }

   record Part(FarModels.Shape shape, RenderAssembly.Material material, int group) {
   }

   private record Piece(ObjModel.Mesh mesh, Matrix4f place, Matrix3f turn) {
   }

   static final class Shape {
      private final List<FarModels.Piece> pieces = new ArrayList<>();
      private VertexBuffer plain;
      private VertexBuffer packed;
      private long bytes;
      private long used;

      VertexBuffer buffer(boolean pack) {
         this.used = System.currentTimeMillis();
         VertexBuffer known = pack ? this.packed : this.plain;
         if (known != null) {
            return known;
         } else if (!FarModels.made && FarModels.held <= 100663296L) {
            FarModels.made = true;
            long started = System.nanoTime();
            BufferBuilder builder = IrisModelDraw.builder();
            int count = 0;
            if (pack) {
               builder.begin(Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);

               for (FarModels.Piece p : this.pieces) {
                  IrisModelDraw.write(builder, p.mesh(), p.place(), p.turn());
                  count += p.mesh().vertices().size();
               }

               RenderedBuffer rendered = builder.end();
               if (rendered.drawState().format() == DefaultVertexFormat.NEW_ENTITY) {
                  rendered.release();
                  return null;
               }

               this.take(rendered);
               this.packed = IrisModelDraw.upload(rendered);
            } else {
               builder.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);

               for (FarModels.Piece p : this.pieces) {
                  FarModels.write(builder, p);
                  count += p.mesh().vertices().size();
               }

               RenderedBuffer rendered = builder.end();
               this.take(rendered);
               VertexBuffer buffer = new VertexBuffer(Usage.STATIC);

               try {
                  buffer.bind();
                  buffer.upload(rendered);
                  this.plain = buffer;
               } catch (Error | RuntimeException var13) {
                  buffer.close();
                  throw var13;
               } finally {
                  VertexBuffer.unbind();
               }
            }

            FarModels.LOG
               .debug(
                  "IVF distant picture: {} vertices of {} pieces in {} ms", new Object[]{count, this.pieces.size(), (System.nanoTime() - started) / 1000000L}
               );
            return pack ? this.packed : this.plain;
         } else {
            return null;
         }
      }

      private void take(RenderedBuffer rendered) {
         long size = rendered.vertexBuffer().remaining();
         this.bytes += size;
         FarModels.held += size;
      }

      private void close() {
         if (this.plain != null) {
            this.plain.close();
         }

         if (this.packed != null) {
            this.packed.close();
         }

         this.plain = this.packed = null;
         FarModels.held = FarModels.held - this.bytes;
         this.bytes = 0L;
      }
   }
}
