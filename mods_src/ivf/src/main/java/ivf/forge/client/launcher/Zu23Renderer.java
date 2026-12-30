package ivf.forge.client.launcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import ivf.forge.client.rope.TowRopeRenderer;
import ivf.forge.launcher.Zu23Entity;
import ivf.physics.math.Quat;
import ivf.render.model.ObjModel;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Zu23Renderer extends EntityRenderer<Zu23Entity> {
   private static final ResourceLocation TEXTURE = new ResourceLocation("ivf", "textures/zu23/zu23.png");
   private static final Set<String> ELEVATING = Set.of("gun", "ggg", "krutilka");
   private static final Vector3f HUB = new Vector3f(1.354F, 0.251F, 0.095F);
   private static final Vector3f FACE = new Vector3f(0.17F, -0.94F, 0.29F).normalize();
   private static final Vector3f HINGE = new Vector3f(0.5F, 0.25F, -0.27F);
   private static final Vector3f ROAD = new Vector3f(1.15F, 0.205F, 0.0F);

   public Zu23Renderer(Context context) {
      super(context);
      this.shadowRadius = 1.0F;
   }

   public void render(Zu23Entity gun, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
      List<ObjModel.Mesh> base = LauncherItemRenderer.meshes("ivf:objmodels/zu23/zu23_base.obj");
      List<ObjModel.Mesh> turret = LauncherItemRenderer.meshes("ivf:objmodels/zu23/zu23_turret.obj");
      if (gun.wrecked()) {
         buffer = new Zu23Renderer.Burnt(buffer);
      }

      float stow = gun.stowAt(partial);
      stow = stow * stow * (3.0F - 2.0F * stow);
      pose.pushPose();
      pose.translate(0.0F, gun.dipAt(partial), 0.0F);
      Quat lean = gun.leanAt(partial);
      pose.mulPose(new Quaternionf((float)lean.x(), (float)lean.y(), (float)lean.z(), (float)lean.w()));
      float rock = gun.rockAt(partial);
      if (Math.abs(rock) > 1.0E-4F) {
         float to = -gun.turretYawAt(partial);
         pose.mulPose(Axis.YP.rotationDegrees(to));
         pose.translate(0.0F, 0.0F, -0.72F);
         pose.mulPose(Axis.XP.rotation(-rock));
         pose.translate(0.0F, 0.0F, 0.72F);
         pose.mulPose(Axis.YP.rotationDegrees(-to));
      }

      pose.translate(0.0, 0.22 * stow, 0.0);
      pose.pushPose();
      pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, gun.yRotO, gun.getYRot())));
      if (stow <= 0.0F) {
         LauncherItemRenderer.draw(base, pose, buffer, light);
      } else {
         LauncherItemRenderer.draw(base.stream().filter(m -> !m.name().startsWith("w")).toList(), pose, buffer, light);

         for (int side = -1; side <= 1; side += 2) {
            String wheel = side > 0 ? "w2" : "w1";
            String arm = side > 0 ? "ww" : "ww2";
            Vector3f from = side(HUB, side);
            Vector3f to = new Vector3f(from).lerp(side(ROAD, side), stow);
            Vector3f hinge = side(HINGE, side);
            Quaternionf down = new Quaternionf().slerp(new Quaternionf().rotationTo(side(FACE, side), new Vector3f(side, 0.0F, 0.0F)), stow);
            pose.pushPose();
            pose.translate(to.x, to.y, to.z);
            if (stow >= 1.0F) {
               pose.mulPose(Axis.XP.rotation(gun.rolledAt(partial)));
            }

            pose.mulPose(down);
            pose.translate(-from.x, -from.y, -from.z);
            LauncherItemRenderer.draw(base.stream().filter(m -> m.name().equals(wheel)).toList(), pose, buffer, light);
            pose.popPose();
            Vector3f was = new Vector3f(from).sub(hinge);
            Vector3f now = new Vector3f(to).sub(hinge);
            float shorter = now.length() / was.length();
            pose.pushPose();
            pose.translate(hinge.x, hinge.y, hinge.z);
            pose.mulPose(new Quaternionf().rotationTo(was, now));
            pose.scale(shorter, shorter, shorter);
            pose.translate(-hinge.x, -hinge.y, -hinge.z);
            LauncherItemRenderer.draw(base.stream().filter(m -> m.name().equals(arm)).toList(), pose, buffer, light);
            pose.popPose();
         }
      }

      pose.popPose();
      pose.pushPose();
      pose.mulPose(Axis.YP.rotationDegrees(-gun.turretYawAt(partial)));
      pose.translate(Zu23Entity.TURRET_ON_BASE.x, Zu23Entity.TURRET_ON_BASE.y, Zu23Entity.TURRET_ON_BASE.z);
      LauncherItemRenderer.draw(
         turret.stream()
            .filter(m -> !ELEVATING.contains(m.name()) && !m.name().equals("#shield") || m.name().equals("#shield") && gun.health() > 40.0F)
            .toList(),
         pose,
         buffer,
         light
      );
      pose.pushPose();
      Vec3 t = Zu23Entity.TRUNNION;
      pose.translate(t.x, t.y, t.z);
      pose.mulPose(Axis.XP.rotationDegrees(-gun.pitchAt(partial)));
      pose.translate(-t.x, -t.y, -t.z);
      LauncherItemRenderer.draw(turret.stream().filter(m -> ELEVATING.contains(m.name()) && !m.name().equals("gun")).toList(), pose, buffer, light);
      float kick = Math.max(gun.kick(0, partial), gun.kick(1, partial));
      if (kick > 0.0F) {
         pose.translate(0.0F, 0.0F, -0.09F * kick);
      }

      LauncherItemRenderer.draw(turret.stream().filter(m -> m.name().equals("gun")).toList(), pose, buffer, light);
      pose.popPose();
      pose.popPose();
      pose.popPose();
      if (gun.tow().lead() != null) {
         TowRopeRenderer.gun(gun, gun.tow().lead(), gun.tow().hook(), partial, pose, buffers, light);
      }

      super.render(gun, yaw, partial, pose, buffers, light);
   }

   private static Vector3f side(Vector3f left, int side) {
      return new Vector3f(left.x * side, left.y, left.z);
   }

   public ResourceLocation getTextureLocation(Zu23Entity gun) {
      return TEXTURE;
   }

   private record Burnt(VertexConsumer to) implements VertexConsumer {
      public VertexConsumer vertex(double x, double y, double z) {
         this.to.vertex(x, y, z);
         return this;
      }

      public VertexConsumer color(int r, int g, int b, int a) {
         this.to.color(r * 26 / 100, g * 24 / 100, b * 23 / 100, a);
         return this;
      }

      public VertexConsumer uv(float u, float v) {
         this.to.uv(u, v);
         return this;
      }

      public VertexConsumer overlayCoords(int u, int v) {
         this.to.overlayCoords(u, v);
         return this;
      }

      public VertexConsumer uv2(int u, int v) {
         this.to.uv2(u, v);
         return this;
      }

      public VertexConsumer normal(float x, float y, float z) {
         this.to.normal(x, y, z);
         return this;
      }

      public void endVertex() {
         this.to.endVertex();
      }

      public void defaultColor(int r, int g, int b, int a) {
         this.to.defaultColor(r, g, b, a);
      }

      public void unsetDefaultColor() {
         this.to.unsetDefaultColor();
      }
   }
}
