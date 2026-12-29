package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import com.irondrone.item.FpvControllerItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class FpvHold {
    static final float ARM_FORWARD = -0.9F;
    static final float ARM_INWARD = 0.14F;
    private static final float TILT = 0.55F;
    private static final float UP = 0.5F;
    private static final float OUT = 1.0F;
    private static final float RAISE = 7.0F;
    private static final float LOWER = 4.0F;
    private static final float THROW = 0.45F;
    private static final float TURN = 9.0F;
    private static final float NOD = 6.0F;
    private static final float THROTTLE = 0.35F;
    private static final float FOLLOW = 0.5F;
    private static final float GIVE = 0.035F;
    private static final int THROTTLE_BEAT = 6;
    private static final float SIZE = 0.7F;
    private static final float TILT_AHEAD = 30.0F;
    private static final float TILT_DOWN = 44.0F;
    private static final Vector3f AHEAD = new Vector3f(0.0F, -0.34F, -0.62F);
    private static final Vector3f DOWN = new Vector3f(0.0F, -0.26F, -0.6F);
    private static final Map<Integer, FpvHold.Hold> HOLDS = new HashMap<>();
    private static final float[] STILL = new float[4];
    @Nullable
    private static ModelPart controller;
    @Nullable
    private static ModelPart stickRight;
    @Nullable
    private static ModelPart stickLeft;

    private FpvHold() {
    }

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener(FpvHold::renderHand);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            HOLDS.clear();
        } else {
            for (Player player : mc.level.players()) {
                boolean held = FpvControllerItem.held(player);
                FpvHold.Hold hold = HOLDS.get(player.getId());
                if (hold == null) {
                    if (!held) {
                        continue;
                    }

                    HOLDS.put(player.getId(), hold = new FpvHold.Hold());
                }

                hold.raiseO = hold.raise;
                hold.raise = Mth.clamp(hold.raise + (held ? 0.14285715F : -0.25F), 0.0F, 1.0F);
                work(hold, player);
            }

            Iterator<Entry<Integer, FpvHold.Hold>> it = HOLDS.entrySet().iterator();

            while (it.hasNext()) {
                Entry<Integer, FpvHold.Hold> e = it.next();
                if (e.getValue().raise <= 0.0F && e.getValue().raiseO <= 0.0F || !(mc.level.getEntity(e.getKey()) instanceof Player)) {
                    it.remove();
                }
            }
        }
    }

    private static void work(FpvHold.Hold hold, Player player) {
        float[] to = new float[4];
        Minecraft mc = Minecraft.getInstance();
        if (player == mc.player ? HornetFpvView.active() : player.isSpectator()) {
            int beat = player.tickCount / 6;
            int who = player.getId() * 7;
            to[0] = Mth.clamp(Mth.wrapDegrees(player.getYRot() - player.yRotO) / 9.0F, -1.0F, 1.0F);
            to[1] = Mth.clamp((player.getXRot() - player.xRotO) / 6.0F, -1.0F, 1.0F);
            to[2] = 0.35F * place(beat, who + 1);
            to[3] = 0.35F * place(beat, who + 2);
        }

        for (int i = 0; i < 4; i++) {
            hold.stickO[i] = hold.stick[i];
            hold.stick[i] = hold.stick[i] + (to[i] - hold.stick[i]) * 0.5F;
        }
    }

    private static float place(int beat, int seed) {
        float n = Mth.sin(beat * 12.9898F + seed * 78.233F) * 43758.547F;
        return (n - Mth.floor(n)) * 2.0F - 1.0F;
    }

    private static float ease(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    static float raised(LivingEntity entity, float partialTick) {
        FpvHold.Hold hold = HOLDS.get(entity.getId());
        return hold != null ? ease(Mth.lerp(partialTick, hold.raiseO, hold.raise)) : (FpvControllerItem.held(entity) ? 1.0F : 0.0F);
    }

    private static float[] sticks(LivingEntity entity, float partialTick) {
        FpvHold.Hold hold = HOLDS.get(entity.getId());
        if (hold == null) {
            return STILL;
        } else {
            float[] s = new float[4];

            for (int i = 0; i < 4; i++) {
                s[i] = Mth.lerp(partialTick, hold.stickO[i], hold.stick[i]);
            }

            return s;
        }
    }

    public static void arms(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        float partialTick = Mth.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);
        float up = raised(entity, partialTick);
        if (!(up <= 0.0F)) {
            float[] s = sticks(entity, partialTick);
            float pitch = -0.9F + (model.crouching ? 0.4F : 0.0F) + Mth.sin(ageInTicks * 0.07F) * 0.015F;
            arm(model.rightArm, up, pitch - s[1] * 0.035F, -0.14F - s[0] * 0.035F);
            arm(model.leftArm, up, pitch - s[3] * 0.035F, 0.14F - s[2] * 0.035F);
        }
    }

    private static void arm(ModelPart arm, float up, float pitch, float yaw) {
        arm.xRot = Mth.lerp(up, arm.xRot, pitch);
        arm.yRot = Mth.lerp(up, arm.yRot, yaw);
        arm.zRot = Mth.lerp(up, arm.zRot, 0.0F);
    }

    private static ModelPart controller() {
        if (controller == null) {
            ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(DroneOperatorModel.LAYER);
            DroneOperatorGear.scale(root.getChild("head"), root.getChild("body"));
            controller = root.getChild("body").getChild("controller");
            controller.setPos(0.0F, 0.0F, 0.0F);
            controller.setRotation(0.0F, 0.0F, 0.0F);
            stickRight = controller.getChild("stick_r");
            stickLeft = controller.getChild("stick_l");
        }

        return controller;
    }

    private static void controller(PoseStack pose, VertexConsumer buffer, int light, float[] s) {
        ModelPart part = controller();
        stickRight.xRot = s[1] * 0.45F;
        stickRight.zRot = -s[0] * 0.45F;
        stickLeft.xRot = s[3] * 0.45F;
        stickLeft.zRot = -s[2] * 0.45F;
        part.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
    }

    private static Vector3f fist(ModelPart arm, float across) {
        return new Vector3f(across, 10.0F, 0.0F).rotate(new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot)).add(arm.x, arm.y, arm.z);
    }

    static void between(HumanoidModel<?> model, LivingEntity entity, float partialTick, PoseStack pose, VertexConsumer buffer, int light) {
        Vector3f right = fist(model.rightArm, -1.0F);
        Vector3f left = fist(model.leftArm, 1.0F);
        float grown = Mth.clamp(raised(entity, partialTick) * 3.0F, 0.0F, 1.0F);
        pose.pushPose();
        pose.translate((right.x + left.x) / 32.0F, (right.y + left.y) / 32.0F, (right.z + left.z) / 32.0F);
        pose.mulPose(Axis.YP.rotation((float)Math.atan2(right.z - left.z, left.x - right.x)));
        pose.mulPose(Axis.XP.rotation((model.rightArm.xRot + model.leftArm.xRot) / 2.0F + 0.55F));
        pose.translate(0.0F, -0.03125F, -0.0625F);
        pose.scale(grown, grown, grown);
        controller(pose, buffer, light, sticks(entity, partialTick));
        pose.popPose();
    }

    private static void renderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer player = mc.player;
        if (player != null && FpvControllerItem.held(player)) {
            event.setCanceled(true);
            InteractionHand hand = player.getMainHandItem().getItem() instanceof FpvControllerItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            if (event.getHand() == hand) {
                float pt = event.getPartialTick();
                float age = player.tickCount + pt;
                float equip = event.getEquipProgress();
                float[] s = sticks(player, pt);
                float down = Mth.clamp(player.getViewXRot(pt) / 50.0F, 0.0F, 1.0F);
                float press = Mth.sin(event.getSwingProgress() * (float) Math.PI);
                PoseStack pose = event.getPoseStack();
                pose.pushPose();
                pose.translate(
                    Mth.lerp(down, AHEAD.x, DOWN.x) + s[0] * 0.012F,
                    Mth.lerp(down, AHEAD.y, DOWN.y) - equip * 0.55F + Mth.sin(age * 0.08F) * 0.004F - press * 0.02F,
                    Mth.lerp(down, AHEAD.z, DOWN.z)
                );
                pose.mulPose(Axis.ZP.rotationDegrees(-s[0] * 3.0F - s[2] * 2.0F + Mth.sin(age * 0.05F) * 0.6F));
                pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(down, 30.0F, 44.0F) - equip * 25.0F + s[3] * 1.5F - press * 4.0F));
                hands(pose, event, player, s);
                pose.scale(-0.7F, -0.7F, 0.7F);
                controller(pose, event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(FpvGearLayer.TEXTURE)), event.getPackedLight(), s);
                pose.popPose();
            }
        }
    }

    private static void hands(PoseStack pose, RenderHandEvent event, AbstractClientPlayer player, float[] s) {
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            PlayerModel var10 = (PlayerModel)renderer.getModel();
            VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
            float side = 0.2F;
            float under = -0.04F;
            float back = 0.03F;
            ManpadsClient.arm(
                pose,
                buffer,
                event.getPackedLight(),
                var10.rightArm,
                var10.rightSleeve,
                new Vector3f(side + s[0] * 0.004F, under, back - s[1] * 0.004F),
                new Vector3f(-0.3F, 0.14F, -0.94F)
            );
            ManpadsClient.arm(
                pose,
                buffer,
                event.getPackedLight(),
                var10.leftArm,
                var10.leftSleeve,
                new Vector3f(-side + s[2] * 0.004F, under, back - s[3] * 0.004F),
                new Vector3f(0.3F, 0.14F, -0.94F)
            );
        }
    }

    private static final class Hold {
        float raise;
        float raiseO;
        final float[] stick = new float[4];
        final float[] stickO = new float[4];
    }
}
