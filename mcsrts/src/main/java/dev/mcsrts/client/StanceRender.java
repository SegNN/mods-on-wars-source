package dev.mcsrts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.mcsrts.McsRts;
import dev.mcsrts.Stances;
import dev.mcsrts.net.RtsNetwork;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = McsRts.MOD_ID, value = Dist.CLIENT)
public final class StanceRender {
    private static final float BLEND_STEP = 0.13F;
    private static final Map<Integer, AnimState> ANIMS = new HashMap<>();
    private static final Set<Integer> MODIFIED_ENTITIES = new HashSet<>();
    private static final Map<Integer, ItemStack> STASHED_MAINHAND = new HashMap<>();
    private static boolean layersAttached;

    private StanceRender() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        for (Map.Entry<Integer, Stances.Stance> entry : RtsNetwork.stances.entrySet()) {
            Entity entity = mc.level.getEntity(entry.getKey());
            if (entity != null && Stances.isSquadMember(entity)) {
                Stances.Stance stance = entry.getValue();
                Stances.setStance(entity, stance);
                float targetKneel = stance == Stances.Stance.KNEEL ? 1.0F : 0.0F;
                float targetProne = stance == Stances.Stance.PRONE ? 1.0F : 0.0F;
                Stances.Pose pose = RtsNetwork.poses.getOrDefault(entry.getKey(), Stances.Pose.NONE);
                boolean leaning = pose == Stances.Pose.LEAN;
                float targetDuck = stance == Stances.Stance.STAND && (leaning || pose == Stances.Pose.DUCK) ? 1.0F : 0.0F;

                AnimState anim = ANIMS.get(entry.getKey());
                if (anim == null) {
                    anim = new AnimState();
                    anim.kneel = targetKneel;
                    anim.prone = targetProne;
                    ANIMS.put(entry.getKey(), anim);
                }
                anim.prevKneel = anim.kneel;
                anim.prevProne = anim.prone;
                anim.prevDuck = anim.duck;
                anim.prevLean = anim.lean;
                anim.duck = Mth.approach(anim.duck, targetDuck, BLEND_STEP);
                anim.lean = Mth.approach(anim.lean, leaning ? 1.0F : 0.0F, BLEND_STEP);
                anim.kneel = Mth.approach(anim.kneel, targetKneel, BLEND_STEP);
                anim.prone = Mth.approach(anim.prone, targetProne, BLEND_STEP);
            } else {
                ANIMS.remove(entry.getKey());
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        RtsNetwork.stances.clear();
        RtsNetwork.poses.clear();
        ANIMS.clear();
        MODIFIED_ENTITIES.clear();
    }

    static float kneelBlend(Entity entity, float partialTick) {
        AnimState anim = ANIMS.get(entity.getId());
        return anim != null && Stances.isSquadMember(entity)
                ? smoothstep(Mth.lerp(partialTick, anim.prevKneel, anim.kneel))
                : 0.0F;
    }

    static float duckBlend(Entity entity, float partialTick) {
        AnimState anim = ANIMS.get(entity.getId());
        return anim != null && Stances.isSquadMember(entity) && kneelBlend(entity, partialTick) <= 0.0F && proneBlend(entity, partialTick) <= 0.0F
                ? smoothstep(Mth.lerp(partialTick, anim.prevDuck, anim.duck))
                : 0.0F;
    }

    private static float leanBlend(Entity entity, float partialTick) {
        AnimState anim = ANIMS.get(entity.getId());
        return anim == null ? 0.0F : smoothstep(Mth.lerp(partialTick, anim.prevLean, anim.lean));
    }

    static boolean isCarryOrDig(Stances.Pose pose) {
        return pose == Stances.Pose.CARRY || pose == Stances.Pose.DIG;
    }

    static Stances.Pose activePose(Entity entity) {
        if (Stances.isSquadMember(entity) && Stances.getStance(entity) != Stances.Stance.PRONE) {
            Stances.Pose pose = RtsNetwork.poses.getOrDefault(entity.getId(), Stances.Pose.NONE);
            return isCarryOrDig(pose) && !layersAttached ? Stances.Pose.NONE : pose;
        }
        return Stances.Pose.NONE;
    }

    private static float proneBlend(Entity entity, float partialTick) {
        AnimState anim = ANIMS.get(entity.getId());
        return anim == null ? 0.0F : smoothstep(Mth.lerp(partialTick, anim.prevProne, anim.prone));
    }

    private static float smoothstep(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!Stances.isSquadMember(entity)) {
            return;
        }
        float pt = event.getPartialTick();
        float kneel = kneelBlend(entity, pt);
        float prone = proneBlend(entity, pt);
        float duck = duckBlend(entity, pt);
        float lean = leanBlend(entity, pt);
        Stances.Pose pose = activePose(entity);

        if (kneel <= 0.0F && prone <= 0.0F && duck <= 0.0F && pose == Stances.Pose.NONE) {
            return;
        }

        MODIFIED_ENTITIES.add(entity.getId());
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        if (kneel > 0.0F) {
            ps.translate(0.0F, -KneelLegLayer.KNEEL_DROP * kneel, 0.0F);
        }
        if (duck > 0.0F) {
            ps.translate(0.0F, -KneelLegLayer.DUCK_DROP * duck, 0.0F);
        }

        float tilt = prone > 0.0F
                ? 90.0F * prone
                : (pose == Stances.Pose.DIG ? 12.0F * (1.0F - CarryDigLayer.digProgress(entity, pt)) : duck * Mth.lerp(lean, 17.0F, -9.0F));
        if (tilt != 0.0F) {
            float bodyYaw = Mth.rotLerp(pt, entity.yBodyRotO, entity.yBodyRot);
            ps.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
            ps.translate(0.0, 0.18 * prone, -0.9 * prone - 0.12 * lean * duck);
            ps.mulPose(Axis.XP.rotationDegrees(tilt));
            ps.mulPose(Axis.YP.rotationDegrees(bodyYaw));
        }

        if (isCarryOrDig(pose)) {
            STASHED_MAINHAND.put(entity.getId(), entity.getMainHandItem());
            entity.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }

        EntityModel<?> model = event.getRenderer().getModel();
        if (model instanceof HumanoidModel<?> human) {
            human.crouching = pose == Stances.Pose.SNEAK && kneel <= 0.0F && prone <= 0.0F;
            if (human.crouching) {
                ps.translate(0.0, -0.125, 0.0);
            }
            if (kneel > 0.0F || duck > 0.0F) {
                setLegsVisible(human, false);
            }
            if (isCarryOrDig(pose)) {
                setArmsVisible(human, false);
            }
            if (pose == Stances.Pose.LEAN) {
                human.rightArmPose = ArmPose.CROSSBOW_CHARGE;
            } else if (pose == Stances.Pose.DUCK) {
                human.leftArmPose = ArmPose.BLOCK;
            } else if (pose == Stances.Pose.SIGNAL) {
                human.leftArmPose = ArmPose.THROW_SPEAR;
            }
            if (prone > 0.5F) {
                human.rightArmPose = ArmPose.THROW_SPEAR;
                human.leftArmPose = ArmPose.THROW_SPEAR;
            }
        }
    }

    @SubscribeEvent
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        if (!MODIFIED_ENTITIES.remove(event.getEntity().getId())) {
            return;
        }
        ItemStack stashed = STASHED_MAINHAND.remove(event.getEntity().getId());
        if (stashed != null) {
            event.getEntity().setItemSlot(EquipmentSlot.MAINHAND, stashed);
        }
        EntityModel<?> model = event.getRenderer().getModel();
        if (model instanceof HumanoidModel<?> human) {
            human.crouching = false;
            setLegsVisible(human, true);
            setArmsVisible(human, true);
            human.rightArmPose = ArmPose.EMPTY;
            human.leftArmPose = ArmPose.EMPTY;
        }
        event.getPoseStack().popPose();
    }

    private static void setArmsVisible(HumanoidModel<?> model, boolean visible) {
        model.rightArm.visible = visible;
        model.leftArm.visible = visible;
        if (model instanceof PlayerModel<?> player) {
            player.rightSleeve.visible = visible;
            player.leftSleeve.visible = visible;
        }
    }

    private static void setLegsVisible(HumanoidModel<?> model, boolean visible) {
        model.rightLeg.visible = visible;
        model.leftLeg.visible = visible;
        if (model instanceof PlayerModel<?> player) {
            player.rightPants.visible = visible;
            player.leftPants.visible = visible;
        }
    }

    private static final class AnimState {
        float kneel;
        float prevKneel;
        float prone;
        float prevProne;
        float duck;
        float prevDuck;
        float lean;
        float prevLean;
    }

    @EventBusSubscriber(modid = McsRts.MOD_ID, value = Dist.CLIENT, bus = Bus.MOD)
    public static final class StanceLayers {
        @SubscribeEvent
        public static void add(EntityRenderersEvent.AddLayers event) {
            EntityType<?> squadType = BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation("mcs", "squad_member"));
            attachToRenderer(event, squadType);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static <T extends LivingEntity> void attachToRenderer(
                EntityRenderersEvent.AddLayers event, EntityType<?> rawType) {
            LivingEntityRenderer renderer = event.getRenderer((EntityType<T>) rawType);
            if (renderer != null && renderer.getModel() instanceof HumanoidModel) {
                renderer.addLayer(new KneelLegLayer(renderer));
                renderer.addLayer(new CarryDigLayer(renderer));
                layersAttached = true;
                return;
            }
            McsRts.LOGGER.warn("The bot renderer is not the expected one; kneeling will be drawn with straight legs");
        }
    }
}
