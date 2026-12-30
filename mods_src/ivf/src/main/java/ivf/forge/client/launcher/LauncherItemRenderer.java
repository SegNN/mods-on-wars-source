package ivf.forge.client.launcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import ivf.forge.client.ForgeModelResources;
import ivf.forge.launcher.LauncherItem;
import ivf.forge.launcher.LauncherSpec;
import ivf.physics.math.Vec3;
import ivf.render.QmpHandheldPose;
import ivf.render.model.ObjModel;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix3f;

public final class LauncherItemRenderer extends BlockEntityWithoutLevelRenderer {
   public static final float SCALE = 1.05F;
   public static final float FIRST_PERSON = 1.05F;
   public static final float THIRD_PERSON = 1.05F;
   private static LauncherItemRenderer instance;
   private static final Map<String, List<ObjModel.Mesh>> MESHES = new HashMap<>();
   private static final Map<LauncherSpec, RenderType> MATERIALS = new EnumMap<>(LauncherSpec.class);
   private static final Map<LauncherSpec, String> MODELS = new EnumMap<>(LauncherSpec.class);
   private static long generation = -1L;
   public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
      public BlockEntityWithoutLevelRenderer getCustomRenderer() {
         if (LauncherItemRenderer.instance == null) {
            LauncherItemRenderer.instance = new LauncherItemRenderer();
         }

         return LauncherItemRenderer.instance;
      }

      public ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
         return hand == InteractionHand.MAIN_HAND ? ArmPose.EMPTY : null;
      }

      public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partial, float equip, float swing) {
         return true;
      }
   };

   private LauncherItemRenderer() {
      super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
   }

   public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
      if (stack.getItem() instanceof LauncherItem item) {
         if (context != ItemDisplayContext.FIRST_PERSON_LEFT_HAND && context != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
            || Minecraft.getInstance().getCameraEntity() == Minecraft.getInstance().player) {
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            switch (context) {
               case FIRST_PERSON_RIGHT_HAND:
               case FIRST_PERSON_LEFT_HAND:
                  LauncherPoseClient.firstPerson(
                     item.spec, pose, buffers, light, LauncherClient.aim(Minecraft.getInstance().getFrameTime()), context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                  );
                  pose.popPose();
                  return;
               case THIRD_PERSON_RIGHT_HAND:
               case THIRD_PERSON_LEFT_HAND:
                  pose.mulPose(Axis.YP.rotationDegrees(180.0F));
                  pose.translate(0.0, 0.16, 0.25);
                  pose.scale(1.05F, 1.05F, 1.05F);
                  break;
               case HEAD:
                  pose.translate(0.0, 0.3, 0.0);
                  pose.scale(0.35F, 0.35F, 0.35F);
                  break;
               case GROUND:
                  pose.translate(0.0, -0.1, 0.0);
                  pose.scale(0.4F, 0.4F, 0.4F);
                  break;
               default:
                  pose.mulPose(Axis.YP.rotationDegrees(90.0F));
                  pose.scale(0.28F, 0.28F, 0.28F);
            }

            weapon(item.spec, pose, buffers, light, -1.0, LauncherItem.ready(stack));
            pose.popPose();
         }
      }
   }

   static void weapon(LauncherSpec spec, PoseStack pose, MultiBufferSource buffers, int light, double shotTicks, boolean loaded) {
      String model = MODELS.computeIfAbsent(spec, s -> "ivf:objmodels/launchers/" + s.model() + ".obj");
      RenderType material = MATERIALS.computeIfAbsent(
         spec, s -> RenderType.entityCutout(new ResourceLocation("ivf", "textures/launchers/" + s.model() + ".png"))
      );
      VertexConsumer buffer = buffers.getBuffer(material);
      Pose base = pose.last();
      Matrix3f normals = normalMatrix(base);
      boolean mirrored = base.pose().determinant() < 0.0F;
      double recoil = QmpHandheldPose.recoil(shotTicks);
      boolean cap = spec == LauncherSpec.JAVELIN || spec == LauncherSpec.RPO_A;

      for (ObjModel.Mesh mesh : meshes(model)) {
         if (!mesh.name().equals("rocka") && (!cap || !mesh.name().equals("kris") || loaded)) {
            if (recoil == 0.0 || !mesh.name().equals("maintube") && (!cap || !mesh.name().equals("kris"))) {
               drawMesh(mesh, base, normals, mirrored, buffer, light);
            } else {
               pose.pushPose();
               pose.translate(0.0, 0.0, recoil);
               drawMesh(mesh, pose.last(), normals, mirrored, buffer, light);
               pose.popPose();
            }
         }
      }
   }

   static List<ObjModel.Mesh> meshes(String resource) {
      ForgeModelResources resources = ForgeModelResources.get();
      if (generation != resources.generation()) {
         generation = resources.generation();
         MESHES.clear();
      }

      return MESHES.computeIfAbsent(resource, key -> {
         try {
            return resources.model(key).meshes().stream().filter(m -> !m.name().startsWith("flame")).toList();
         } catch (Exception var3) {
            return List.of();
         }
      });
   }

   static void draw(List<ObjModel.Mesh> meshes, PoseStack pose, VertexConsumer buffer, int light) {
      Pose matrix = pose.last();
      boolean mirrored = matrix.pose().determinant() < 0.0F;
      Matrix3f normals = normalMatrix(matrix);

      for (ObjModel.Mesh mesh : meshes) {
         drawMesh(mesh, matrix, normals, mirrored, buffer, light);
      }
   }

   private static void drawMesh(ObjModel.Mesh mesh, Pose matrix, Matrix3f normals, boolean mirrored, VertexConsumer buffer, int light) {
      List<ObjModel.Vertex> vertices = mesh.vertices();

      for (int i = 0; i + 2 < vertices.size(); i += 3) {
         for (int corner = 0; corner < 4; corner++) {
            int index = Math.min(corner, 2);
            if (mirrored) {
               index = index == 1 ? 2 : (index == 2 ? 1 : 0);
            }

            ObjModel.Vertex v = vertices.get(i + index);
            Vec3 p = v.position();
            Vec3 n = v.normal();
            buffer.vertex(matrix.pose(), (float)p.x(), (float)p.y(), (float)p.z())
               .color(255, 255, 255, 255)
               .uv((float)v.u(), (float)v.v())
               .overlayCoords(OverlayTexture.NO_OVERLAY)
               .uv2(light)
               .normal(normals, (float)n.x(), (float)n.y(), (float)n.z())
               .endVertex();
         }
      }
   }

   static Matrix3f normalMatrix(Pose pose) {
      return new Matrix3f(pose.pose()).invert().transpose().scale((float)Math.cbrt(Math.abs(pose.pose().determinant())));
   }
}
