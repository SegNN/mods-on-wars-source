package ivf.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveePicker;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Boarding;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.world.PhysicsWorld;
import ivf.render.scene.ShapeWireframe;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class VehicleHitboxes {
   private static final Map<HumveeEntity, List<VehicleHitboxes.Outline>> CACHE = new WeakHashMap<>();
   private static final Map<Bmp2Entity, VehicleHitboxes.TrackedCache> TRACKED = new WeakHashMap<>();
   private static final boolean SMOKE = Boolean.getBoolean("ivf.hitboxSmoke");
   private static long smokeDraws;
   private static long smokeCompilations;
   private static long trackedDraws;

   static long trackedDraws() {
      return trackedDraws;
   }

   private VehicleHitboxes() {
   }

   static long smokeDraws() {
      return smokeDraws;
   }

   static long smokeCompilations() {
      return smokeCompilations;
   }

   public static void draw(PoseStack stack, VertexConsumer vertices, HumveeEntity vehicle, float partial) {
      VehicleWorld manager = VehicleWorld.get(vehicle.level());
      List<VehicleHitboxes.Outline> outlines = CACHE.computeIfAbsent(vehicle, v -> {
         if (SMOKE) {
            smokeCompilations++;
         }

         return manager.ensure(v).picker().regions().stream().map(r -> new VehicleHitboxes.Outline(r, ShapeWireframe.compile(r.shapes()))).toList();
      });
      Map<String, BodyState> poses = manager.rendered(vehicle, partial).snapshot().bodies();
      Vec3 anchor = new Vec3(
         Mth.lerp(partial, vehicle.xOld, vehicle.getX()),
         Mth.lerp(partial, vehicle.yOld, vehicle.getY()),
         Mth.lerp(partial, vehicle.zOld, vehicle.getZ())
      );
      LocalPlayer player = Minecraft.getInstance().player;
      boolean seats = player != null && player.getVehicle() != vehicle && !VehicleRegistry.isWrench(player.getMainHandItem());
      VehiclePicking.Selection selected = VehiclePicking.selected();
      Pose pose = stack.last();

      for (VehicleHitboxes.Outline outline : outlines) {
         HumveePicker.Region region = outline.region();
         if (region.kind() != HumveePicker.Kind.SEAT || seats) {
            BodyState body = poses.get(region.body().id());
            if (body != null) {
               boolean hovered = selected != null
                  && selected.vehicle() == vehicle
                  && selected.hit().kind() == region.kind()
                  && selected.hit().part().equals(region.part())
                  && selected.hit().seat() == region.seat();
               int var10000;
               if (hovered) {
                  var10000 = 16728128;
               } else {
                  switch (region.kind()) {
                     case BODY:
                        var10000 = 13684944;
                        break;
                     case PANEL:
                        var10000 = 4259680;
                        break;
                     case SEAT:
                        var10000 = 16777024;
                        break;
                     case WHEEL:
                        var10000 = 4247551;
                        break;
                     default:
                        throw new IncompatibleClassChangeError();
                  }
               }

               int color = var10000;
               Vec3 offset = body.position().subtract(anchor);
               Quat rotation = body.rotation();

               for (ShapeWireframe.Edge edge : outline.edges()) {
                  Vec3 a = offset.add(rotation.rotate(edge.start()));
                  Vec3 b = offset.add(rotation.rotate(edge.end()));
                  Vec3 normal = b.subtract(a).normalized();
                  vertex(vertices, pose, a, normal, color);
                  vertex(vertices, pose, b, normal, color);
               }
            }
         }
      }

      if (SMOKE) {
         smokeDraws++;
      }
   }

   public static void draw(PoseStack stack, VertexConsumer vertices, Bmp2Entity vehicle, float partial) {
      if (Boolean.getBoolean("ivf.trackedSmoke")) {
         trackedDraws++;
      }

      Bmp2Rig rig = vehicle.rig();
      VehicleHitboxes.TrackedCache cached = TRACKED.get(vehicle);
      if (cached == null || !cached.root().equals(rig.hull())) {
         ArrayList<VehicleHitboxes.TrackedOutline> outlines = new ArrayList<>();
         PhysicsWorld world = vehicle.assembly().owner().physics();
         Set<BodyHandle> panels = rig.hatches().stream().map(Bmp2Rig.Hatch::body).collect(Collectors.toSet());
         Set<BodyHandle> wheels = rig.rollers().stream().map(Bmp2Rig.Roller::body).collect(Collectors.toSet());

         for (BodyHandle body : rig.bodies()) {
            outlines.add(
               new VehicleHitboxes.TrackedOutline(
                  body,
                  panels.contains(body) ? 4259680 : (!wheels.contains(body) && !body.id().contains("/link/") ? 13684944 : 4247551),
                  ShapeWireframe.compile(world.definition(body).shapes())
               )
            );
         }

         for (Bmp2Boarding.Portal portal : Bmp2Boarding.portals(vehicle.spec())) {
            BodyHandle body = vehicle.spec().hatches().get(portal.hatch()).turret() ? rig.turret() : rig.hull();
            outlines.add(
               new VehicleHitboxes.TrackedOutline(
                  body,
                  16777024,
                  ShapeWireframe.compile(List.of(new ShapeChild("entry/" + portal.hatch(), portal.center(), Quat.IDENTITY, new ShapeSpec.Box(portal.half()))))
               )
            );
         }

         cached = new VehicleHitboxes.TrackedCache(rig.hull(), List.copyOf(outlines));
         TRACKED.put(vehicle, cached);
      }

      Map<String, BodyState> poses = vehicle.assembly().binding().renderFrame(partial).snapshot().bodies();
      VehiclePicking.TrackedSelection selected = VehiclePicking.trackedSelected();
      BodyHandle hovered = selected != null && selected.vehicle() == vehicle && selected.hit().hatch() >= 0
         ? rig.hatches().get(selected.hit().hatch()).body()
         : null;
      Vec3 anchor = new Vec3(
         Mth.lerp(partial, vehicle.xOld, vehicle.getX()),
         Mth.lerp(partial, vehicle.yOld, vehicle.getY()),
         Mth.lerp(partial, vehicle.zOld, vehicle.getZ())
      );

      for (VehicleHitboxes.TrackedOutline outline : cached.outlines()) {
         BodyState body = poses.get(outline.body().id());
         if (body != null) {
            Vec3 offset = body.position().subtract(anchor);

            for (ShapeWireframe.Edge edge : outline.edges()) {
               Vec3 a = offset.add(body.rotation().rotate(edge.start()));
               Vec3 b = offset.add(body.rotation().rotate(edge.end()));
               Vec3 normal = b.subtract(a).normalized();
               int color = outline.body().equals(hovered) ? 16728128 : outline.color();
               vertex(vertices, stack.last(), a, normal, color);
               vertex(vertices, stack.last(), b, normal, color);
            }
         }
      }
   }

   private static void vertex(VertexConsumer vertices, Pose pose, Vec3 p, Vec3 normal, int color) {
      vertices.vertex(pose.pose(), (float)p.x(), (float)p.y(), (float)p.z())
         .color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, 255)
         .normal(pose.normal(), (float)normal.x(), (float)normal.y(), (float)normal.z())
         .endVertex();
   }

   private record Outline(HumveePicker.Region region, List<ShapeWireframe.Edge> edges) {
   }

   private record TrackedCache(BodyHandle root, List<VehicleHitboxes.TrackedOutline> outlines) {
   }

   private record TrackedOutline(BodyHandle body, int color, List<ShapeWireframe.Edge> edges) {
   }
}
