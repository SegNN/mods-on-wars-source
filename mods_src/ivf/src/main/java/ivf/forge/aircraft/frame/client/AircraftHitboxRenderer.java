package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.aircraft.frame.HitboxSpec;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.aircraft.frame.AircraftInteraction;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.ShapeWireframe;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class AircraftHitboxRenderer {
   private static long draws;

   private AircraftHitboxRenderer() {
   }

   public static long draws() {
      return draws;
   }

   public static int color(HitboxSpec.Kind kind) {
      return switch (kind) {
         case STRUCTURE -> 13684944;
         case CONTROL -> 11567359;
         case ENGINE -> 16740560;
         case CANOPY -> 4259680;
         case SEAT -> 16777024;
         case GEAR -> 4247551;
         case STATION, STORE -> 16752672;
         case ROTOR -> 4259808;
      };
   }

   public static void draw(PoseStack stack, VertexConsumer vertices, AircraftEntity aircraft, float partial) {
      draws++;
      Map<String, BodyState> poses = aircraft.assembly().binding().renderFrame(partial).snapshot().bodies();
      Vec3 anchor = new Vec3(
         Mth.lerp(partial, aircraft.xOld, aircraft.getX()),
         Mth.lerp(partial, aircraft.yOld, aircraft.getY()),
         Mth.lerp(partial, aircraft.zOld, aircraft.getZ())
      );
      LocalPlayer player = Minecraft.getInstance().player;
      AircraftPicking.Selection selected = AircraftPicking.selected();
      Pose pose = stack.last();

      for (AircraftHitboxes.Region region : AircraftHitboxes.regions(aircraft)) {
         if (AircraftHitboxes.live(aircraft, region, partial) && (player == null || AircraftInteraction.usable(aircraft, player, region))) {
            BodyState body = AircraftHitboxes.place(aircraft, region, poses.get(region.body().id()), partial);
            if (body != null) {
               boolean hovered = selected != null && selected.aircraft() == aircraft && selected.hit().region().id().equals(region.id());
               int color = hovered ? 16728128 : color(region.kind());
               Vec3 offset = body.position().subtract(anchor);
               Quat rotation = body.rotation();

               for (ShapeWireframe.Edge edge : region.edges()) {
                  Vec3 a = offset.add(rotation.rotate(edge.start()));
                  Vec3 b = offset.add(rotation.rotate(edge.end()));
                  Vec3 normal = b.subtract(a).normalized();
                  vertex(vertices, pose, a, normal, color);
                  vertex(vertices, pose, b, normal, color);
               }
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
}
