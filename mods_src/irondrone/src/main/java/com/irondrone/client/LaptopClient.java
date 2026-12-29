package com.irondrone.client;


import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import com.irondrone.IronDrone;
import com.irondrone.item.ControlTabletItem;
import com.irondrone.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent.Post;
import net.neoforged.neoforge.client.event.RenderLivingEvent.Pre;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public final class LaptopClient {
    private static final float SCALE = 0.26F;
    private static final float PX = 0.01625F;
    private static final float TILT_AHEAD = 5.0F;
    private static final float TILT_DOWN = 28.0F;
    private static final Vec3 AHEAD = new Vec3(0.0, -0.68, -0.72);
    private static final Vec3 DOWN = new Vec3(0.0, -0.36, -0.72);
    private static final Vec3 GRIP = new Vec3(0.0, 1.5, 3.0);
    private static final float LID_FROM = 0.25F;
    private static final float LID_TO = 0.9F;
    private static final float SCREEN_FROM = 0.75F;
    private static final float SCREEN_TO = 1.15F;
    private static final float BACK = 1.4F;
    private static final float LINE = 0.35F;
    private static final float LINE_H = 0.04F;
    private static final float LINE_OFF = 0.47F;
    private static final Map<Integer, Long> TAKEN = new HashMap<>();
    @Nullable
    private static LivingEntity holder;
    private static GeoItemRenderer<ControlTabletItem> renderer;

    private LaptopClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return LaptopClient.renderer();
            }
        }, new Item[]{(Item)ModItems.CONTROL_TABLET.get()}));
        NeoForge.EVENT_BUS.addListener(LaptopClient::renderHand);
        NeoForge.EVENT_BUS.addListener(LaptopClient::tick);
        NeoForge.EVENT_BUS.addListener(LaptopClient::beforeLiving);
        NeoForge.EVENT_BUS.addListener(LaptopClient::afterLiving);
    }

    private static GeoItemRenderer<ControlTabletItem> renderer() {
        if (renderer == null) {
            renderer = new GeoItemRenderer<ControlTabletItem>(new LaptopClient.Model()) {
                public void preRender(
                    PoseStack poseStack,
                    ControlTabletItem animatable,
                    BakedGeoModel model,
                    @Nullable MultiBufferSource bufferSource,
                    @Nullable VertexConsumer buffer,
                    boolean isReRender,
                    float partialTick,
                    int packedLight,
                    int packedOverlay,
                    int colour
                ) {
                    super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
                    LaptopClient.pose(model::getBone, partialTick);
                }
            };
            renderer.addRenderLayer(new AutoGlowingGeoLayer(renderer));
        }

        return renderer;
    }

    private static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            TAKEN.clear();
        } else {
            long now = mc.level.getGameTime();
            Set<Integer> holding = new HashSet<>();

            for (Player player : mc.level.players()) {
                if (ControlTabletItem.held(player)) {
                    holding.add(player.getId());
                    TAKEN.computeIfAbsent(player.getId(), id -> now);
                }
            }

            TAKEN.keySet().retainAll(holding);
        }
    }

    private static void beforeLiving(Pre<?, ?> event) {
        holder = event.getEntity();
    }

    private static void afterLiving(Post<?, ?> event) {
        holder = null;
    }

    private static float openFor(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (holder != null && mc.level != null) {
            Long since = TAKEN.get(holder.getId());
            return since == null ? 10.0F : ((float)(mc.level.getGameTime() - since) + partialTick) / 20.0F;
        } else {
            return -1.0F;
        }
    }

    private static float unit(float t, float from, float to) {
        return Mth.clamp((t - from) / (to - from), 0.0F, 1.0F);
    }

    static float lidOpen(float t) {
        float u = unit(t, 0.25F, 0.9F) - 1.0F;
        return 1.0F + 2.4F * u * u * u + 1.4F * u * u;
    }

    static float screenOn(float t) {
        float x = unit(t, 0.75F, 1.15F);
        if (x < 0.35F) {
            return 0.0F;
        } else {
            float v = 1.0F - (x - 0.35F) / 0.65F;
            return 0.04F + 0.96F * (1.0F - v * v * v);
        }
    }

    static float lineOn(float t) {
        float x = unit(t, 0.75F, 1.15F);
        if (!(x <= 0.0F) && !(x >= 0.47F)) {
            float v = 1.0F - Math.min(1.0F, x / 0.35F);
            return 1.0F - v * v;
        } else {
            return 0.0F;
        }
    }

    private static void pose(Function<String, Optional<GeoBone>> bones, float partialTick) {
        float t = openFor(partialTick);
        float lid = t < 0.0F ? 0.0F : lidOpen(t);
        float screen = t < 0.0F ? 0.0F : screenOn(t);
        float line = t < 0.0F ? 0.0F : lineOn(t);
        bones.apply("lid").ifPresent(b -> b.setRotX(b.getInitialSnapshot().getRotX() * lid));
        bones.apply("screen").ifPresent(b -> {
            b.setHidden(screen <= 0.0F);
            b.setScaleZ(Math.max(screen, 0.001F));
        });
        bones.apply("screen_line").ifPresent(b -> {
            b.setHidden(line <= 0.0F);
            b.setScaleX(Math.max(line, 0.001F));
        });
    }

    private static float ahead(float pitch) {
        float f = Mth.clamp(1.0F - pitch / 45.0F + 0.1F, 0.0F, 1.0F);
        return -Mth.cos(f * (float) Math.PI) * 0.5F + 0.5F;
    }

    private static void renderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer hand = mc.player;
        if (hand instanceof AbstractClientPlayer && ControlTabletItem.held(hand)) {
            event.setCanceled(true);
            InteractionHand handx = hand.getMainHandItem().getItem() instanceof ControlTabletItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            if (event.getHand() == handx) {
                ItemStack stack = hand.getItemInHand(handx);
                PoseStack pose = event.getPoseStack();
                pose.pushPose();
                float t = ahead(hand.getViewXRot(event.getPartialTick()));
                Vec3 held = DOWN.lerp(AHEAD, t);
                pose.translate(held.x, held.y - event.getEquipProgress() * 0.6, held.z);
                pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(t, 28.0F, 5.0F)));
                hands(pose, event, hand);
                pose.translate(-GRIP.x * 0.01625F, -GRIP.y * 0.01625F, -GRIP.z * 0.01625F);
                pose.scale(0.26F, 0.26F, 0.26F);
                pose.translate(-0.5, -0.51, -0.5);
                holder = hand;
                renderer()
                    .renderByItem(
                        stack,
                        ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                        pose,
                        event.getMultiBufferSource(),
                        event.getPackedLight(),
                        OverlayTexture.NO_OVERLAY
                    );
                holder = null;
                pose.popPose();
            }
        }
    }

    private static void hands(PoseStack pose, RenderHandEvent event, AbstractClientPlayer player) {
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer playerRenderer) {
            PlayerModel var7 = (PlayerModel)playerRenderer.getModel();
            VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
            float side = 0.30374998F;
            ManpadsClient.arm(
                pose, buffer, event.getPackedLight(), var7.rightArm, var7.rightSleeve, new Vector3f(side, 0.0F, 0.0F), new Vector3f(-0.25F, 0.4F, -0.88F)
            );
            ManpadsClient.arm(
                pose, buffer, event.getPackedLight(), var7.leftArm, var7.leftSleeve, new Vector3f(-side, 0.0F, 0.0F), new Vector3f(0.25F, 0.4F, -0.88F)
            );
        }
    }

    private static class Model extends DefaultedItemGeoModel<ControlTabletItem> {
        Model() {
            super(IronDrone.id("field_laptop"));
        }

        public void setCustomAnimations(ControlTabletItem item, long instanceId, AnimationState<ControlTabletItem> state) {
            super.setCustomAnimations(item, instanceId, state);
            LaptopClient.pose(this::getBone, state.getPartialTick());
        }
    }
}
