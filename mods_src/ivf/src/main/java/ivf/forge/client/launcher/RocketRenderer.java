package ivf.forge.client.launcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import ivf.forge.client.AtgmClient;
import ivf.forge.launcher.LauncherSpec;
import ivf.forge.launcher.RocketEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class RocketRenderer extends EntityRenderer<RocketEntity> {
   public RocketRenderer(Context context) {
      super(context);
   }

   public void render(RocketEntity rocket, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      LauncherSpec spec = rocket.spec();
      String model = spec.rocketModel;
      pose.pushPose();
      pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partial, rocket.yRotO, rocket.getYRot())));
      pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, rocket.xRotO, rocket.getXRot())));
      float scale = "bulletrocket".equals(model) ? 0.6F : ("javelin_rocket".equals(model) ? 0.75F : 0.6F);
      pose.scale(scale, scale, scale);
      LauncherItemRenderer.draw(
         LauncherItemRenderer.meshes("ivf:objmodels/rockets/" + model + ".obj"),
         pose,
         buffers.getBuffer(RenderType.entityCutoutNoCull(this.getTextureLocation(rocket))),
         rocket.motor() ? 15728880 : light
      );
      pose.popPose();
      if (spec.guidance == LauncherSpec.Guidance.TOP_ATTACK && rocket.motor()) {
         double yawRad = Math.toRadians(Mth.rotLerp(partial, rocket.yRotO, rocket.getYRot()));
         double pitchRad = Math.toRadians(Mth.lerp(partial, rocket.xRotO, rocket.getXRot()));
         double tail = -0.55;
         double cos = Math.cos(pitchRad);
         Vec3 camera = this.entityRenderDispatcher.camera.getPosition();
         AtgmClient.entityGlow(
            pose,
            buffers,
            Mth.lerp(partial, rocket.xo, rocket.getX()) - camera.x,
            Mth.lerp(partial, rocket.yo, rocket.getY()) - camera.y,
            Mth.lerp(partial, rocket.zo, rocket.getZ()) - camera.z,
            Math.sin(yawRad) * cos * tail,
            Math.sin(pitchRad) * tail,
            Math.cos(yawRad) * cos * tail,
            rocket.getId()
         );
      }

      super.render(rocket, yaw, partial, pose, buffers, light);
   }

   public ResourceLocation getTextureLocation(RocketEntity rocket) {
      String model = rocket.spec().rocketModel;
      return new ResourceLocation("ivf", "textures/rockets/" + model + ".png");
   }
}
