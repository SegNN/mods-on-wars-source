package ivf.forge.aircraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.aircraft.Su25Points;
import ivf.aircraft.escape.CanopyShape;
import ivf.aircraft.escape.K36Ejection;
import ivf.aircraft.f16.F16Points;
import ivf.forge.aircraft.Su25Ejection;
import ivf.forge.aircraft.Su25FreeBody;
import ivf.forge.aircraft.f16.client.F16Model;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

final class Su25EjectionRenderer extends EntityRenderer<Su25Ejection> {
   static final ResourceLocation CANOPY_TEXTURE = new ResourceLocation("ivf:textures/su25/parachute.png");
   private static final float FABRIC = 0.5F;
   private static final float PLAIN = 0.75F;
   private static final double SHOULDER_HEIGHT = 1.4;
   private static final double SHOULDER = 0.2;
   private static final double LINK_SIDE = 0.33;
   private static final double LINK_FORE = 0.07;
   private static final double LINE_WIDTH = 0.02;
   private static final double RISER_WIDTH = 0.035;
   private static final double PIXELS = 0.0013;
   private static final int ACROSS = 2;
   private static final int[] ORANGE = new int[]{236, 104, 28};
   private static final int[] WHITE = new int[]{238, 236, 228};
   private static final int[] LINE = new int[]{216, 214, 204};
   private static final int[] RISER = new int[]{104, 100, 70};
   private final ForgePhysicsModelRenderer<Su25Ejection> seat;

   Su25EjectionRenderer(Context context) {
      super(context);
      this.seat = new ForgePhysicsModelRenderer<>(context, new ResourceLocation("ivf:textures/qmp/su25/su25_green.png"), Su25EjectionRenderer::seatView);
   }

   public ResourceLocation getTextureLocation(Su25Ejection entity) {
      return CANOPY_TEXTURE;
   }

   public void render(Su25Ejection e, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
      Su25FreeBody.Sample s = e.shown(partial);
      if (s.phase() <= K36Ejection.Phase.SEAT.ordinal() && e.phase().ordinal() >= K36Ejection.Phase.RAILS.ordinal()) {
         this.seat.render(e, yaw, partial, stack, buffers, light);
      }

      if (s.phase() >= K36Ejection.Phase.MAN.ordinal() && s.deploy() > 0.001) {
         this.canopy(e, s, partial, stack, buffers);
      }
   }

   private static ForgePhysicsModelRenderer.View seatView(Su25Ejection e, Float partial) {
      Su25FreeBody.Sample s = e.shown(partial.floatValue());
      BodyHandle handle = new BodyHandle(e.getUUID(), "su25-seat/" + e.getId(), 0L);
      if (e.seat() == 1) {
         try {
            ObjModel model = F16Model.body(ForgeModelResources.get());
            int mesh = -1;

            for (ObjModel.Mesh m : model.meshes()) {
               if (m.name().equals("seat")) {
                  mesh = m.id();
               }
            }

            RenderAssembly render = new RenderAssembly(
               List.of(new RenderAssembly.Binding(model, mesh, handle, F16Points.SEAT.multiply(-1.0), Quat.IDENTITY, 1.0, F16Model.MATERIAL))
            );
            LinkedHashMap<String, BodyState> bodies = new LinkedHashMap<>();
            bodies.put(handle.id(), new BodyState(s.position(), s.rotation(), s.position(), Vec3.ZERO, Vec3.ZERO, true));
            return new ForgePhysicsModelRenderer.View(
               render, new RenderAssembly.Frame(new WorldSnapshot(handle.worldId(), 0L, 0L, 0.0, bodies), Set.of(handle))
            );
         } catch (IOException var8) {
            throw new IllegalStateException("F-16 seat model", var8);
         }
      } else {
         try {
            ObjModel model = Su25SeatMesh.model(ForgeModelResources.get());
            RenderAssembly render = new RenderAssembly(
               List.of(
                  new RenderAssembly.Binding(
                     model, Su25SeatMesh.mesh(model, "seat"), handle, Su25Points.SEAT.multiply(-1.0), Quat.IDENTITY, 1.0, Su25SeatMesh.MATERIAL
                  )
               )
            );
            LinkedHashMap<String, BodyState> bodies = new LinkedHashMap<>();
            bodies.put(handle.id(), new BodyState(s.position(), s.rotation(), s.position(), Vec3.ZERO, Vec3.ZERO, true));
            return new ForgePhysicsModelRenderer.View(
               render, new RenderAssembly.Frame(new WorldSnapshot(handle.worldId(), 0L, 0L, 0.0, bodies), Set.of(handle))
            );
         } catch (IOException var9) {
            throw new IllegalStateException("Su-25 seat model", var9);
         }
      }
   }

   static Quat body(Su25FreeBody.Sample s, float yaw) {
      Vec3 up = s.rotation().rotate(Vec3.Y);
      return between(Vec3.Y, up).multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(yaw)));
   }

   static Quat between(Vec3 from, Vec3 to) {
      Vec3 axis = from.cross(to);
      double s = axis.length();
      double c = from.dot(to);
      if (s < 1.0E-9) {
         return c > 0.0 ? Quat.IDENTITY : Quat.axisAngle(Math.abs(from.x()) < 0.9 ? Vec3.X : Vec3.Z, Math.PI);
      } else {
         return Quat.axisAngle(axis.multiply(1.0 / s), Math.atan2(s, c));
      }
   }

   static float hangingYaw(Su25Ejection e, Su25FreeBody.Sample s, float partial) {
      for (Entity p : e.getPassengers()) {
         if (p instanceof LivingEntity l) {
            return Mth.rotLerp(partial, l.yBodyRotO, l.yBodyRot);
         }
      }

      Vec3 f = s.rotation().rotate(Vec3.Z);
      return (float)(-Math.toDegrees(Math.atan2(f.x(), f.z())));
   }

   private void canopy(Su25Ejection e, Su25FreeBody.Sample s, float partial, PoseStack stack, MultiBufferSource buffers) {
      double reach = s.axis().length();
      Vec3 axis = reach > 1.0E-6 ? s.axis().multiply(1.0 / reach) : Vec3.Y;
      boolean landed = s.phase() == K36Ejection.Phase.LANDED.ordinal();
      float yaw = hangingYaw(e, s, partial);
      Quat body = body(s, yaw);
      Vec3 up = body.rotate(Vec3.Y);
      Quat frame = between(Vec3.Y, axis).multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(yaw)));
      Vec3 pull = s.phase() == K36Ejection.Phase.CANOPY.ordinal() ? frame.conjugate().rotate(e.trim()) : Vec3.ZERO;
      CanopyShape shape = new CanopyShape(s.deploy(), reach, pull.x(), pull.z());
      Vec3 feet = Su25Ejection.feet(s);
      Vec3 leftShoulder = feet.add(body.rotate(new Vec3(0.2, 1.4, 0.0)));
      Vec3 rightShoulder = feet.add(body.rotate(new Vec3(-0.2, 1.4, 0.0)));
      Vec3 confluence = landed && e.getPassengers().isEmpty()
         ? feet.add(new Vec3(0.0, 0.15, 0.0))
         : leftShoulder.add(rightShoulder).multiply(0.5).add(up.multiply(0.55));
      double ground = landed ? feet.y() + 0.05 : Double.NEGATIVE_INFINITY;
      Vec3 anchor = new Vec3(
         Mth.lerp(partial, e.xOld, e.getX()), Mth.lerp(partial, e.yOld, e.getY()), Mth.lerp(partial, e.zOld, e.getZ())
      );
      net.minecraft.world.phys.Vec3 c = this.entityRenderDispatcher.camera.getPosition();
      Vec3 camera = new Vec3(c.x, c.y, c.z);
      Vec3 middle = confluence.add(frame.rotate(shape.middle()));
      if (landed) {
         middle = new Vec3(middle.x(), Math.max(middle.y(), ground + 0.5), middle.z());
      }

      int light = LevelRenderer.getLightColor(e.level(), BlockPos.containing(middle.x(), middle.y(), middle.z()));
      VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(CANOPY_TEXTURE));
      Pose pose = stack.last();
      int columns = 48;
      Vec3[][] grid = new Vec3[columns + 1][11];

      for (int k = 0; k <= columns; k++) {
         for (int j = 0; j <= 10; j++) {
            Vec3 p = confluence.add(frame.rotate(shape.point(k / 2.0, j)));
            grid[k][j] = new Vec3(p.x(), Math.max(ground, p.y()), p.z()).subtract(anchor);
         }
      }

      for (int k = 0; k < columns; k++) {
         int gore = k / 2;
         int[] colour = gore % 2 == 0 ? ORANGE : WHITE;
         float u0 = 0.5F * (k % 2) / 2.0F;
         float u1 = 0.5F * (k % 2 + 1) / 2.0F;

         for (int j = 0; j < 10; j++) {
            Vec3 a = grid[k][j];
            Vec3 b = grid[k + 1][j];
            Vec3 d = grid[k + 1][j + 1];
            Vec3 f = grid[k][j + 1];
            Vec3 n = d.subtract(a).cross(f.subtract(b));
            n = n.length() > 1.0E-9 ? n.normalized() : up;
            float v0 = j / 10.0F;
            float v1 = (j + 1) / 10.0F;
            quad(buffer, pose, a, b, d, f, u0, u1, v0, v1, n, colour, light);
         }
      }

      if (!landed || !e.getPassengers().isEmpty() || !(s.deploy() < 1.05)) {
         Vec3[] links = new Vec3[4];

         for (int q = 0; q < 4; q++) {
            double side = q < 2 ? 0.33 : -0.33;
            double fore = q % 2 == 0 ? 0.07 : -0.07;
            double n = Math.hypot(pull.x(), pull.z());
            double share = n < 1.0E-6 ? 0.0 : Math.min(1.0, Math.max(0.0, Math.signum(side) * pull.x() / n) + Math.max(0.0, Math.signum(fore) * pull.z() / n));
            links[q] = confluence.add(frame.rotate(new Vec3(side, -shape.drop() * share, fore)));
         }

         for (int l = 0; l < 24; l++) {
            Vec3 skirt = shape.skirt(l);
            int q = (skirt.x() >= 0.0 ? 0 : 2) + (skirt.z() >= 0.0 ? 0 : 1);
            Vec3 p = confluence.add(frame.rotate(skirt));
            p = new Vec3(p.x(), Math.max(ground, p.y()), p.z());
            ribbon(buffer, pose, links[q].subtract(anchor), p.subtract(anchor), camera.subtract(anchor), 0.02, LINE, light);
         }

         if (!landed || !e.getPassengers().isEmpty()) {
            for (int q = 0; q < 4; q++) {
               Vec3 shoulder = (q < 2 ? leftShoulder : rightShoulder).add(body.rotate(new Vec3(0.0, 0.0, q % 2 == 0 ? 0.05 : -0.05)));
               ribbon(buffer, pose, shoulder.subtract(anchor), links[q].subtract(anchor), camera.subtract(anchor), 0.035, RISER, light);
            }
         }
      }
   }

   private static void quad(
      VertexConsumer b, Pose pose, Vec3 a, Vec3 c, Vec3 d, Vec3 f, float u0, float u1, float v0, float v1, Vec3 n, int[] colour, int light
   ) {
      vertex(b, pose, a, u0, v0, n, colour, light);
      vertex(b, pose, c, u1, v0, n, colour, light);
      vertex(b, pose, d, u1, v1, n, colour, light);
      vertex(b, pose, f, u0, v1, n, colour, light);
   }

   private static void ribbon(VertexConsumer buffer, Pose pose, Vec3 a, Vec3 b, Vec3 camera, double width, int[] colour, int light) {
      Vec3 dir = b.subtract(a);
      Vec3 mid = a.add(b).multiply(0.5);
      Vec3 view = camera.subtract(mid);
      double distance = view.length();
      Vec3 side = dir.cross(view);
      if (!(side.length() < 1.0E-9)) {
         side = side.normalized().multiply(Math.max(width, distance * 0.0013) / 2.0);
         Vec3 n = distance > 1.0E-6 ? view.multiply(1.0 / distance) : Vec3.Y;
         quad(buffer, pose, a.add(side), a.subtract(side), b.subtract(side), b.add(side), 0.75F, 0.75F, 0.25F, 0.25F, n, colour, light);
      }
   }

   private static void vertex(VertexConsumer b, Pose pose, Vec3 p, float u, float v, Vec3 n, int[] colour, int light) {
      b.vertex(pose.pose(), (float)p.x(), (float)p.y(), (float)p.z())
         .color(colour[0], colour[1], colour[2], 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(pose.normal(), (float)n.x(), (float)n.y(), (float)n.z())
         .endVertex();
   }
}
