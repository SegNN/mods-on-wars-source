package ivf.forge.client.launcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import ivf.forge.launcher.TowedGunEntity;
import ivf.render.model.ObjModel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class TowedGunRenderer extends EntityRenderer<TowedGunEntity> {
   private static final ResourceLocation TOW_TEXTURE = new ResourceLocation("ivf", "textures/towed/bgmtow.png");
   private static final ResourceLocation PODNOS_TEXTURE = new ResourceLocation("ivf", "textures/towed/2b14.png");
   private static final ResourceLocation SANI_TEXTURE = new ResourceLocation("ivf", "textures/towed/2b11.png");
   private static final String TOW_BASE = "ivf:objmodels/towed/towbase.obj";
   private static final String TOW = "ivf:objmodels/towed/tow.obj";
   private static final String PODNOS = "ivf:objmodels/towed/2b14.obj";
   private static final String SANI = "ivf:objmodels/towed/2b11.obj";
   private static final Map<String, TowedGunRenderer.Parts> PARTS = new HashMap<>();
   private static final Matrix4f SHEAR = new Matrix4f();

   private static TowedGunRenderer.Parts parts(String model) {
      List<ObjModel.Mesh> meshes = LauncherItemRenderer.meshes(model);
      TowedGunRenderer.Parts parts = PARTS.computeIfAbsent(model, m -> new TowedGunRenderer.Parts());
      if (parts.source != meshes) {
         parts.source = meshes;
         parts.fixed.clear();
         parts.gun.clear();
         parts.bipod.clear();
         parts.ammo.clear();

         for (ObjModel.Mesh mesh : meshes) {
            String var5 = mesh.name();
            switch (var5) {
               case "gun":
               case "tubus":
                  parts.gun.add(mesh);
                  break;
               case "elevation":
               case "elevator":
                  parts.bipod.add(mesh);
                  break;
               case "#ammo":
                  parts.ammo.add(mesh);
               case "#shell":
                  break;
               default:
                  parts.fixed.add(mesh);
            }
         }
      }

      return parts;
   }

   public TowedGunRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.6F;
   }

   public void render(TowedGunEntity gun, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      TowedGunEntity.Kind kind = gun.kind();
      VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(this.getTextureLocation(gun)));
      float elevation = gun.pitchAt(partial);
      if (kind == TowedGunEntity.Kind.TOW) {
         pose.pushPose();
         pose.mulPose(Axis.YP.rotationDegrees(-gun.getYRot()));
         LauncherItemRenderer.draw(parts("ivf:objmodels/towed/towbase.obj").fixed, pose, buffer, light);
         pose.popPose();
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.player.getVehicle() == gun && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson()) {
            super.render(gun, yaw, partial, pose, buffers, light);
            return;
         }

         TowedGunRenderer.Parts launcher = parts("ivf:objmodels/towed/tow.obj");
         pose.pushPose();
         pose.mulPose(Axis.YP.rotationDegrees(-gun.turretYawAt(partial)));
         pose.translate(TowedGunEntity.TOW_ON_BASE.x, TowedGunEntity.TOW_ON_BASE.y, TowedGunEntity.TOW_ON_BASE.z);
         LauncherItemRenderer.draw(launcher.fixed, pose, buffer, light);
         Vec3 t = TowedGunEntity.TOW_PIVOT;
         pose.translate(t.x, t.y, t.z);
         pose.mulPose(Axis.XP.rotationDegrees(-elevation));
         pose.translate(-t.x, -t.y, -t.z);
         LauncherItemRenderer.draw(launcher.gun, pose, buffer, light);
         if (gun.ammo() > 0) {
            LauncherItemRenderer.draw(launcher.ammo, pose, buffer, light);
         }

         pose.popPose();
      } else {
         TowedGunRenderer.Parts mortar = parts(kind == TowedGunEntity.Kind.MORTAR_82 ? "ivf:objmodels/towed/2b14.obj" : "ivf:objmodels/towed/2b11.obj");
         Vec3 pivot = kind.pivot();
         double turn = Math.toRadians(elevation - kind.restPitch());
         pose.pushPose();
         pose.mulPose(Axis.YP.rotationDegrees(-gun.turretYawAt(partial)));
         LauncherItemRenderer.draw(mortar.fixed, pose, buffer, light);
         pose.pushPose();
         pose.translate(pivot.x, pivot.y, pivot.z);
         pose.mulPose(Axis.XP.rotationDegrees(-(elevation - kind.restPitch())));
         pose.translate(-pivot.x, -pivot.y, -pivot.z);
         float kick = gun.kick(partial);
         if (kick > 0.0F) {
            Vec3 axis = kind.muzzle().subtract(pivot).normalize().scale(-0.06F * kick);
            pose.translate(axis.x, axis.y, axis.z);
         }

         LauncherItemRenderer.draw(mortar.gun, pose, buffer, light);
         pose.popPose();
         Vec3 collar = kind.collar();
         double cy = collar.y - pivot.y;
         double cz = collar.z - pivot.z;
         double ny = pivot.y + cy * Math.cos(turn) + cz * Math.sin(turn);
         double nz = pivot.z - cy * Math.sin(turn) + cz * Math.cos(turn);
         double fy = kind.feetY();
         double fz = kind.feetZ();
         double rise = collar.y - fy;
         pose.pushPose();
         pose.translate(0.0, fy, fz);
         SHEAR.identity().m11((float)((ny - fy) / rise)).m12((float)((nz - collar.z) / rise));
         pose.mulPoseMatrix(SHEAR);
         pose.translate(0.0, -fy, -fz);
         LauncherItemRenderer.draw(mortar.bipod, pose, buffer, light);
         pose.popPose();
         pose.popPose();
      }

      super.render(gun, yaw, partial, pose, buffers, light);
   }

   public ResourceLocation getTextureLocation(TowedGunEntity gun) {
      return switch (gun.kind()) {
         case TOW -> TOW_TEXTURE;
         case MORTAR_82 -> PODNOS_TEXTURE;
         case MORTAR_120 -> SANI_TEXTURE;
      };
   }

   private static final class Parts {
      List<ObjModel.Mesh> source;
      final List<ObjModel.Mesh> fixed = new ArrayList<>();
      final List<ObjModel.Mesh> gun = new ArrayList<>();
      final List<ObjModel.Mesh> bipod = new ArrayList<>();
      final List<ObjModel.Mesh> ammo = new ArrayList<>();
   }
}
