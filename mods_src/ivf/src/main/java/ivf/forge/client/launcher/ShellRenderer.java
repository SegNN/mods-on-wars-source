package ivf.forge.client.launcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.launcher.ShellEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class ShellRenderer extends EntityRenderer<ShellEntity> {
   public ShellRenderer(Context context) {
      super(context);
   }

   public void render(ShellEntity shell, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      Vec3 v = shell.getDeltaMovement();
      if (!(v.lengthSqr() < 1.0E-6)) {
         Vec3 dir = v.normalize();
         double length = Math.min(8.0, v.length() * 0.35);
         Vec3 shellAt = new Vec3(
            Mth.lerp(partial, shell.xo, shell.getX()),
            Mth.lerp(partial, shell.yo, shell.getY()),
            Mth.lerp(partial, shell.zo, shell.getZ())
         );
         Vec3 toCamera = this.entityRenderDispatcher.camera.getPosition().subtract(shellAt);
         Vec3 side = dir.cross(toCamera);
         if (!(side.lengthSqr() < 1.0E-8)) {
            double width = shell.he() ? 0.04 : 0.06;
            side = side.normalize().scale(width);
            Vec3 tail = dir.scale(-length);
            VertexConsumer consumer = buffers.getBuffer(RenderType.lightning());
            Matrix4f m = pose.last().pose();
            int r = 255;
            int g = shell.he() ? 200 : 120;
            int b = shell.he() ? 120 : 60;
            int a = shell.he() ? 150 : 230;
            consumer.vertex(m, (float)side.x, (float)side.y, (float)side.z).color(r, g, b, a).endVertex();
            consumer.vertex(m, (float)(-side.x), (float)(-side.y), (float)(-side.z)).color(r, g, b, a).endVertex();
            consumer.vertex(m, (float)(tail.x - side.x), (float)(tail.y - side.y), (float)(tail.z - side.z))
               .color(r, g, b, 0)
               .endVertex();
            consumer.vertex(m, (float)(tail.x + side.x), (float)(tail.y + side.y), (float)(tail.z + side.z))
               .color(r, g, b, 0)
               .endVertex();
         }
      }
   }

   public ResourceLocation getTextureLocation(ShellEntity shell) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
