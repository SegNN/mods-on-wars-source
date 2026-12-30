package ivf.render.scene;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.PhysicsTickClock;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.WorldSnapshot;
import ivf.render.model.ObjModel;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record RenderAssembly(List<RenderAssembly.Binding> bindings) {
   public RenderAssembly(List<RenderAssembly.Binding> bindings) {
      bindings = List.copyOf(bindings);
      if (bindings.isEmpty()) {
         throw new IllegalArgumentException("Empty render assembly");
      } else {
         this.bindings = bindings;
      }
   }

   @Override
   public boolean equals(Object other) {
      return this == other;
   }

   @Override
   public int hashCode() {
      return System.identityHashCode(this);
   }

   public List<RenderAssembly.Draw> draws(RenderAssembly.Frame frame, Vec3 camera) {
      return this.draws(frame, camera, true);
   }

   public List<RenderAssembly.Draw> drawsForRendering(RenderAssembly.Frame frame, Vec3 camera) {
      return this.draws(frame, camera, false);
   }

   private List<RenderAssembly.Draw> draws(RenderAssembly.Frame frame, Vec3 camera, boolean allBounds) {
      ArrayList<RenderAssembly.Draw> result = new ArrayList<>();
      boolean transparent = false;
      BodyState previousState = null;
      Vec3 previousOffset = null;
      Vec3 previousPosition = null;
      Quat previousLocalRotation = null;
      Quat previousRotation = null;

      for (RenderAssembly.Binding b : this.bindings) {
         if (!frame.liveBodies().contains(b.body())) {
            throw new IllegalArgumentException("Removed/replaced render body: " + b.body());
         }

         BodyState state = frame.snapshot().bodies().get(b.body().id());
         Vec3 offset = b.offset();
         Quat localRotation = b.rotation();
         if (b.animation() != null) {
            RenderAssembly.LocalPose local = Objects.requireNonNull(b.animation().sample(frame));
            if (!local.visible()) {
               continue;
            }

            offset = local.offset();
            localRotation = local.rotation();
         }

         Quat rotation;
         Vec3 position;
         if (state == previousState && offset.equals(previousOffset) && localRotation.equals(previousLocalRotation)) {
            position = previousPosition;
            rotation = previousRotation;
         } else {
            position = state.worldPoint(offset);
            rotation = state.rotation().multiply(localRotation);
            previousState = state;
            previousOffset = offset;
            previousLocalRotation = localRotation;
            previousPosition = position;
            previousRotation = rotation;
         }

         ObjModel.Bounds worldBounds = null;
         transparent |= b.material().pass() == RenderAssembly.Pass.TRANSLUCENT;
         if (allBounds || b.material().pass() == RenderAssembly.Pass.TRANSLUCENT) {
            ObjModel.Bounds bounds = b.model().meshes().get(b.mesh()).bounds();
            Vec3 center = position.add(rotation.rotate(bounds.center().multiply(b.scale())));
            Vec3 h = bounds.max().subtract(bounds.min()).multiply(b.scale() / 2.0);
            Mat3 r = rotation.matrix();
            Vec3 extent = new Vec3(
               Math.abs(r.xx()) * h.x() + Math.abs(r.xy()) * h.y() + Math.abs(r.xz()) * h.z(),
               Math.abs(r.yx()) * h.x() + Math.abs(r.yy()) * h.y() + Math.abs(r.yz()) * h.z(),
               Math.abs(r.zx()) * h.x() + Math.abs(r.zy()) * h.y() + Math.abs(r.zz()) * h.z()
            );
            worldBounds = new ObjModel.Bounds(center.subtract(extent), center.add(extent));
         }

         result.add(new RenderAssembly.Draw(b, position, rotation, worldBounds));
      }

      if (!allBounds && !transparent) {
         if (result.stream().anyMatch(d -> d.binding().material().pass() != result.get(0).binding().material().pass())) {
            result.sort(Comparator.comparingInt(d -> d.binding().material().pass().ordinal()));
         }
      } else {
         result.sort(
            Comparator.<RenderAssembly.Draw>comparingInt(d -> d.binding().material().pass().ordinal())
               .thenComparingDouble(
                  d -> d.binding().material().pass() == RenderAssembly.Pass.TRANSLUCENT ? -d.worldBounds().center().subtract(camera).lengthSquared() : 0.0
               )
         );
      }

      return List.copyOf(result);
   }

   @FunctionalInterface
   public interface Animation {
      RenderAssembly.LocalPose sample(RenderAssembly.Frame var1);
   }

   public record Binding(
      ObjModel model, int mesh, BodyHandle body, Vec3 offset, Quat rotation, double scale, RenderAssembly.Material material, RenderAssembly.Animation animation
   ) {
      public Binding(ObjModel model, int mesh, BodyHandle body, Vec3 offset, Quat rotation, double scale, RenderAssembly.Material material) {
         this(model, mesh, body, offset, rotation, scale, material, null);
      }

      public Binding(
         ObjModel model,
         int mesh,
         BodyHandle body,
         Vec3 offset,
         Quat rotation,
         double scale,
         RenderAssembly.Material material,
         RenderAssembly.Animation animation
      ) {
         Objects.requireNonNull(model);
         Objects.requireNonNull(body);
         Objects.requireNonNull(offset);
         Objects.requireNonNull(rotation);
         Objects.requireNonNull(material);
         if (mesh >= 0 && mesh < model.meshes().size() && Double.isFinite(scale) && !(scale <= 0.0)) {
            this.model = model;
            this.mesh = mesh;
            this.body = body;
            this.offset = offset;
            this.rotation = rotation;
            this.scale = scale;
            this.material = material;
            this.animation = animation;
         } else {
            throw new IllegalArgumentException("Mesh binding");
         }
      }
   }

   public record Draw(RenderAssembly.Binding binding, Vec3 position, Quat rotation, ObjModel.Bounds worldBounds) {
      public Vec3 point(Vec3 local) {
         return this.position.add(this.rotation.rotate(local.multiply(this.binding.scale())));
      }

      public Vec3 normal(Vec3 local) {
         return this.rotation.rotate(local);
      }

      public Vec3 relativePosition(Vec3 camera) {
         return this.position.subtract(camera);
      }
   }

   public record Frame(WorldSnapshot snapshot, Set<BodyHandle> liveBodies) {
      public Frame(WorldSnapshot snapshot, Set<BodyHandle> liveBodies) {
         Objects.requireNonNull(snapshot);
         liveBodies = Set.copyOf(liveBodies);
         HashSet<String> ids = new HashSet<>();

         for (BodyHandle handle : liveBodies) {
            if (!handle.worldId().equals(snapshot.worldId()) || !snapshot.bodies().containsKey(handle.id()) || !ids.add(handle.id())) {
               throw new IllegalArgumentException("Frame body identity");
            }
         }

         this.snapshot = snapshot;
         this.liveBodies = liveBodies;
      }

      public static RenderAssembly.Frame interpolate(PhysicsTickClock.Frame frame, double alpha, Collection<BodyHandle> validatedBodies) {
         return new RenderAssembly.Frame(frame.interpolated(alpha), Set.copyOf(validatedBodies));
      }
   }

   public record LocalPose(Vec3 offset, Quat rotation, boolean visible) {
      public LocalPose(Vec3 offset, Quat rotation) {
         this(offset, rotation, true);
      }

      public LocalPose(Vec3 offset, Quat rotation, boolean visible) {
         Objects.requireNonNull(offset);
         Objects.requireNonNull(rotation);
         this.offset = offset;
         this.rotation = rotation;
         this.visible = visible;
      }
   }

   public record Material(String texture, RenderAssembly.Pass pass, boolean emissive, boolean doubleSided) {
      public Material(String texture, RenderAssembly.Pass pass, boolean emissive, boolean doubleSided) {
         if (texture != null && texture.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") && !texture.contains("..")) {
            Objects.requireNonNull(pass);
            this.texture = texture;
            this.pass = pass;
            this.emissive = emissive;
            this.doubleSided = doubleSided;
         } else {
            throw new IllegalArgumentException("Texture resource");
         }
      }
   }

   public static enum Pass {
      OPAQUE,
      CUTOUT,
      TRANSLUCENT;
   }
}
