package ivf.forge.client.launcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import ivf.forge.launcher.LauncherItem;
import ivf.forge.launcher.LauncherSpec;
import ivf.forge.launcher.TowedGunEntity;
import ivf.forge.launcher.Zu23Entity;
import ivf.physics.math.Vec3;
import ivf.render.QmpHandheldPose;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class LauncherPoseClient {
   private static final LauncherPoseClient.Context INACTIVE = new LauncherPoseClient.Context(null, 0.0F);
   private static final ThreadLocal<ArrayDeque<LauncherPoseClient.Context>> CONTEXT = ThreadLocal.withInitial(ArrayDeque::new);
   private static final Vec3 PGO_EYE = new Vec3(0.147, 0.334, 0.0375);
   private static final Vec3 SMAW_EYE = new Vec3(0.147, 0.35, 0.0375);
   private static final Vec3 CLU_EYE = new Vec3(0.2875, 0.206, -0.075);

   private LauncherPoseClient() {
   }

   public static void begin(AbstractClientPlayer player, float partial) {
      CONTEXT.get().push(spec(player) == null ? INACTIVE : new LauncherPoseClient.Context(player, partial));
   }

   public static void end() {
      ArrayDeque<LauncherPoseClient.Context> stack = CONTEXT.get();
      if (!stack.isEmpty()) {
         stack.pop();
      }
   }

   private static LauncherPoseClient.Context current() {
      LauncherPoseClient.Context c = CONTEXT.get().peek();
      return c == INACTIVE ? null : c;
   }

   private static LauncherSpec spec(LivingEntity entity) {
      return !entity.isSpectator() && entity.getMainHandItem().getItem() instanceof LauncherItem item ? item.spec : null;
   }

   private static float aim(LivingEntity entity, float partial) {
      return entity == Minecraft.getInstance().player ? LauncherClient.aim(partial) : (entity.isUsingItem() ? 1.0F : 0.0F);
   }

   public static void bind(HumanoidModel<?> model, LivingEntity entity) {
      LauncherSpec held = spec(entity);
      if (held != null) {
         LauncherPoseClient.Context c = current();
         float partial = c != null && c.player == entity ? c.partial : Minecraft.getInstance().getFrameTime();
         boolean left = entity.getMainArm() == HumanoidArm.LEFT;
         QmpHandheldPose.Arms angles = QmpHandheldPose.of(held.id).arms(aim(entity, partial), model.head.xRot, model.head.yRot, left);
         ModelPart main = left ? model.leftArm : model.rightArm;
         ModelPart off = left ? model.rightArm : model.leftArm;
         main.xRot = (float)angles.mainPitch();
         main.yRot = (float)angles.mainYaw();
         main.zRot = 0.0F;
         off.xRot = (float)angles.offPitch();
         off.yRot = (float)angles.offYaw();
         off.zRot = 0.0F;
         if (model instanceof PlayerModel<?> player) {
            player.leftSleeve.copyFrom(model.leftArm);
            player.rightSleeve.copyFrom(model.rightArm);
         }
      }
   }

   public static void copied(HumanoidModel<?> model) {
      LauncherPoseClient.Context c = current();
      if (c != null) {
         bind(model, c.player);
      }
   }

   @SubscribeEvent
   public static void arm(RenderArmEvent event) {
      if (spec(event.getPlayer()) != null) {
         event.setCanceled(true);
      }
   }

   private static boolean onMount() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null
         && mc.options.getCameraType().isFirstPerson()
         && (mc.player.getVehicle() instanceof Zu23Entity || mc.player.getVehicle() instanceof TowedGunEntity);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void mountHand(RenderHandEvent event) {
      if (onMount()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void mountArm(RenderArmEvent event) {
      if (onMount()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void offHand(RenderHandEvent event) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && spec(player) != null && event.getHand() == InteractionHand.OFF_HAND) {
         event.setCanceled(true);
      }
   }

   public static boolean held(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity entity) {
      LauncherSpec held = spec(entity);
      if (held == null) {
         return false;
      } else {
         LauncherPoseClient.Context c = current();
         float partial = c != null && c.player == entity ? c.partial : Minecraft.getInstance().getFrameTime();
         float pitch = entity.getViewXRot(partial) * (float) (Math.PI / 180.0);
         float headYaw = Mth.wrapDegrees(Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot) - Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot))
            * (float) (Math.PI / 180.0);
         Vec3 origin = QmpHandheldPose.of(held.id).bodyOrigin(aim(entity, partial), pitch, headYaw, entity.getMainArm() == HumanoidArm.LEFT, entity.getEyeHeight());
         stack.pushPose();
         stack.translate(origin.x() / 16.0, origin.y() / 16.0, origin.z() / 16.0);
         stack.mulPose(Axis.YP.rotation(headYaw));
         stack.mulPose(Axis.XP.rotation(pitch));
         float scale = 1.12F;
         stack.scale(scale, -scale, -scale);
         LauncherItemRenderer.weapon(held, stack, buffers, light, LauncherClient.shotTicks(entity, partial), LauncherItem.ready(entity.getMainHandItem()));
         stack.popPose();
         return true;
      }
   }

   static void firstPerson(LauncherSpec spec, PoseStack stack, MultiBufferSource buffers, int light, float aim, boolean left) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         boolean optic = spec.sight() == LauncherSpec.Sight.PGO || spec.sight() == LauncherSpec.Sight.CLU;
         if (!optic || !(aim > 0.9F)) {
            float partial = mc.getFrameTime();
            double pitch = mc.player.getViewXRot(partial) * (float) (Math.PI / 180.0);
            Vec3 irons = LauncherIrons.eye(spec);
            Vec3 origin = QmpHandheldPose.of(spec.id).viewOrigin(!optic && irons == null ? aim : 0.0, pitch, left);
            double x = origin.x();
            double y = origin.y();
            double z = origin.z();
            float grow = 1.0F;
            if (optic) {
               float k = Mth.clamp((aim - 0.25F) / 0.65F, 0.0F, 1.0F);
               k = k * k * (3.0F - 2.0F * k);
               Vec3 eye = spec.sight() == LauncherSpec.Sight.CLU ? CLU_EYE : (spec == LauncherSpec.MK153 ? SMAW_EYE : PGO_EYE);
               grow = 1.0F + 0.7F * k;
               double s = 1.05F * grow;
               x = Mth.lerp(k, x, eye.x() * s);
               y = Mth.lerp(k, y, -eye.y() * s);
               z = Mth.lerp(k, z, eye.z() * s);
            } else if (irons != null) {
               double s = 1.05F;
               x = Mth.lerp(aim, x, irons.x() * s);
               y = Mth.lerp(aim, y, -irons.y() * s);
               z = Mth.lerp(aim, z, irons.z() * s);
            } else {
               x += (left ? -1 : 1) * 0.05F * aim;
               y -= 0.06F * aim;
            }

            stack.pushPose();
            float shot = LauncherClient.shotTicks(mc.player, partial);
            if (irons != null && aim > 0.0F) {
               stack.mulPose(
                  Axis.YP.rotationDegrees(-aim * 0.1F * (mc.player.getViewYRot(partial) - Mth.lerp(partial, mc.player.yBobO, mc.player.yBob)))
               );
               stack.mulPose(
                  Axis.XP.rotationDegrees(-aim * 0.1F * (mc.player.getViewXRot(partial) - Mth.lerp(partial, mc.player.xBobO, mc.player.xBob)))
               );
               stack.mulPose(Axis.XP.rotation(-aim * (float)LauncherIrons.lowered(spec)));
               if (aim > 0.5F) {
                  z += LauncherClient.recoil(partial) * spec.kick().back() * 0.35;
                  shot = -1.0F;
               }
            }

            stack.translate(x, y, z);
            stack.mulPose(Axis.YP.rotationDegrees(180.0F));
            stack.scale(1.05F * grow, 1.05F * grow, 1.05F * grow);
            LauncherItemRenderer.weapon(spec, stack, buffers, light, shot, LauncherItem.ready(mc.player.getMainHandItem()));
            stack.popPose();
         }
      }
   }

   private record Context(AbstractClientPlayer player, float partial) {
   }
}
