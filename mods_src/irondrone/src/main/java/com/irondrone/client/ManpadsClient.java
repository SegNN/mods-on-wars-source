package com.irondrone.client;


import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.YolkaOperatorPose;
import com.irondrone.item.ManpadsItem;
import com.irondrone.network.ManpadsPayload;
import com.irondrone.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredItem;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class ManpadsClient {
    private static final float SCALE = 0.42F;
    private static final float PX = 0.02625F;
    private static final float ARM = 0.7F;
    private static final float HELD = 0.55F;
    private static final float RAISE_TICKS = 6.0F;
    private static final float ZOOM = 0.8F;
    private static final float AIM_WALK = 0.5F;
    private static final Vec3 HIP = new Vec3(0.3, -0.26, -0.16);
    private static final float YOLKA_SCALE = 0.6F;
    private static final float YOLKA_PX = 0.0375F;
    private static final Vector3f YOLKA_MID = new Vector3f(0.0F, 7.5F, -1.0F);
    private static final Vector3f YOLKA_LOW = new Vector3f(0.43F, -0.17F, -1.05F);
    private static final Vector3f YOLKA_UP = new Vector3f(0.34F, 0.06F, -1.0F);
    private static final Vector3f YOLKA_GRIP = new Vector3f(0.0F, 0.71F, 9.55F);
    private static final Vector3f YOLKA_SUPPORT = new Vector3f(0.0F, 1.25F, 4.88F);
    private static final Vector3f RIGHT_SHOULDER = new Vector3f(0.62F, -0.95F, -0.1F);
    private static final Vector3f LEFT_SHOULDER = new Vector3f(-0.45F, -0.95F, -0.35F);
    private static final float YOLKA_LOW_PITCH = 20.0F;
    private static final float YOLKA_UP_PITCH = 34.0F;
    private static final float YOLKA_LOW_YAW = 26.0F;
    private static final float YOLKA_UP_YAW = 18.0F;
    private static final Map<ManpadsItem.Kind, GeoItemRenderer<ManpadsItem>> RENDERERS = new EnumMap<>(ManpadsItem.Kind.class);
    private static boolean aiming;
    private static boolean attackWas;
    private static YolkaSpinSound spin;
    private static float raise;
    private static float raiseO;
    private static float kick;
    private static float kickO;
    private static ManpadsItem.Seeker seeker = ManpadsItem.Seeker.NONE;
    private static BlockEntityWithoutLevelRenderer yolkaItem;
    private static final Map<Integer, ManpadsClient.Other> OTHERS = new HashMap<>();
    private static ModelPart yolkaLauncher;

    private ManpadsClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(
            (RegisterClientExtensionsEvent event) -> {
                for (final DeferredItem<? extends ManpadsItem> item : List.of(ModItems.IGLA, ModItems.STINGER, ModItems.YOLKA)) {
                    event.registerItem(
                        new IClientItemExtensions() {
                            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                                return (BlockEntityWithoutLevelRenderer)(((ManpadsItem)item.get()).kind == ManpadsItem.Kind.YOLKA
                                    ? ManpadsClient.yolkaItem()
                                    : ManpadsClient.renderer(((ManpadsItem)item.get()).kind));
                            }

                            public ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                                return ArmPose.CROSSBOW_HOLD;
                            }
                        },
                        new Item[]{(Item)item.get()}
                    );
                }
            }
        );
        NeoForge.EVENT_BUS.addListener(ManpadsClient::tick);
        NeoForge.EVENT_BUS.addListener(ManpadsClient::input);
        NeoForge.EVENT_BUS.addListener(ManpadsClient::renderHand);
        NeoForge.EVENT_BUS.addListener((ComputeFovModifierEvent event) -> {
            float up = ease(raise);
            if (up > 0.0F) {
                event.setNewFovModifier(event.getNewFovModifier() * Mth.lerp(up, 1.0F, 0.8F));
            }
        });
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent event) -> {
            if (aiming) {
                event.getInput().forwardImpulse *= 0.5F;
                event.getInput().leftImpulse *= 0.5F;
                event.getEntity().setSprinting(false);
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre event) -> {
            Player player = Minecraft.getInstance().player;
            if (event.getName().equals(VanillaGuiLayers.CROSSHAIR) && player != null && ManpadsItem.held(player) != null) {
                event.setCanceled(true);
            }
        });
    }

    static GeoItemRenderer<ManpadsItem> renderer(ManpadsItem.Kind kind) {
        return RENDERERS.computeIfAbsent(kind, k -> {
            GeoItemRenderer<ManpadsItem> r = new GeoItemRenderer(new DefaultedItemGeoModel(IronDrone.id(k.model)));
            r.addRenderLayer(new MeshLayer(r, k.model));
            return r;
        });
    }

    private static BlockEntityWithoutLevelRenderer yolkaItem() {
        if (yolkaItem == null) {
            Minecraft mc = Minecraft.getInstance();
            yolkaItem = new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()) {
                public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
                    if (context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
                        ManpadsClient.renderer(ManpadsItem.Kind.YOLKA).renderByItem(stack, context, pose, buffers, light, overlay);
                    }
                }
            };
        }

        return yolkaItem;
    }

    static void others(int player, byte state) {
        if (state != 0 || OTHERS.containsKey(player)) {
            ManpadsClient.Other o = OTHERS.computeIfAbsent(player, k -> new ManpadsClient.Other());
            o.up = state == 1;
            if (state == 2) {
                o.kick = 1.0F;
            }
        }
    }

    static float raised(LivingEntity holder, float partialTick) {
        if (holder == Minecraft.getInstance().player) {
            return raised(partialTick);
        } else {
            ManpadsClient.Other o = OTHERS.get(holder.getId());
            return o == null ? 0.0F : ease(Mth.lerp(partialTick, o.raiseO, o.raise));
        }
    }

    static float kicked(LivingEntity holder, float partialTick) {
        if (holder == Minecraft.getInstance().player) {
            return Mth.lerp(partialTick, kickO, kick);
        } else {
            ManpadsClient.Other o = OTHERS.get(holder.getId());
            return o == null ? 0.0F : Mth.lerp(partialTick, o.kickO, o.kick);
        }
    }

    public static float raised(float partialTick) {
        return ease(Mth.lerp(partialTick, raiseO, raise));
    }

    public static ManpadsItem.Seeker seeker() {
        return aiming ? seeker : null;
    }

    private static float ease(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    private static void input(InteractionKeyMappingTriggered event) {
        Player player = Minecraft.getInstance().player;
        if (player != null && ManpadsItem.held(player) != null && (event.isAttack() || event.isUseItem())) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    private static void tick(Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        raiseO = raise;
        kickO = kick;
        kick *= 0.7F;
        OTHERS.entrySet().removeIf(ex -> mc.level == null || mc.level.getEntity((Integer)ex.getKey()) == null || !((ManpadsClient.Other)ex.getValue()).tick());
        if (player == null) {
            aiming = false;
        } else {
            ManpadsItem item = ManpadsItem.held(player);
            boolean want = item != null
                && !ManpadsItem.busy(player)
                && mc.screen == null
                && !player.isSpectator()
                && mc.options.keyUse.isDown()
                && !player.getCooldowns().isOnCooldown(item);
            if (want != aiming) {
                aiming = want;
                seeker = ManpadsItem.Seeker.NONE;
                PacketDistributor.sendToServer(new ManpadsPayload((byte)(want ? 0 : 1)), new CustomPacketPayload[0]);
            }

            raise = Mth.approach(raise, aiming ? 1.0F : 0.0F, 0.16666667F);
            if (aiming && item.kind == ManpadsItem.Kind.YOLKA && (spin == null || !spin.goesOn()) && !LoopingSound.muted(SoundSource.NEUTRAL)) {
                spin = new YolkaSpinSound(player, () -> {
                    ManpadsItem held = ManpadsItem.held(player);
                    return aiming && held != null && held.kind == ManpadsItem.Kind.YOLKA;
                });
                mc.getSoundManager().play(spin);
            }

            if (aiming) {
                List<Entity> flying = new ArrayList<>(FarDrones.drones());

                for (Entity e : mc.level.entitiesForRendering()) {
                    if (e instanceof GuidedMunition m && m.isFlying() || e instanceof Su24mEntity jet && jet.targetable() && mc.player.getVehicle() != jet) {
                        flying.add(e);
                    }
                }

                seeker = seeker.next(raise >= 1.0F ? ManpadsItem.seek(mc.level, player, item.kind, flying) : null);
                tone(player);
            }

            boolean attack = mc.options.keyAttack.isDown() && mc.screen == null;
            if (attack && !attackWas && item != null && aiming) {
                PacketDistributor.sendToServer(new ManpadsPayload((byte)2), new CustomPacketPayload[0]);
                if (seeker.ticks() >= 35) {
                    kick = 1.0F;
                    aiming = false;
                    seeker = ManpadsItem.Seeker.NONE;
                }
            }

            attackWas = attack;
        }
    }

    private static void tone(Player player) {
        if (seeker.target() >= 0 && seeker.lost() <= 0 && player.tickCount % (seeker.locked() ? 2 : 4) == 0) {
            player.level()
                .playLocalSound(
                    player.getX(),
                    player.getEyeY(),
                    player.getZ(),
                    (SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(),
                    SoundSource.PLAYERS,
                    seeker.locked() ? 0.45F : 0.3F,
                    seeker.locked() ? 1.8F : 0.7F,
                    false
                );
        }
    }

    private static void renderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer item = mc.player;
        if (item instanceof AbstractClientPlayer) {
            ManpadsItem itemx = ManpadsItem.held(item);
            if (itemx != null) {
                event.setCanceled(true);
                if (event.getHand() == InteractionHand.MAIN_HAND) {
                    float pt = event.getPartialTick();
                    float up = raised(pt);
                    float recoil = Mth.lerp(pt, kickO, kick);
                    float equip = event.getEquipProgress();
                    if (itemx.kind == ManpadsItem.Kind.YOLKA) {
                        yolka(event, item, up, recoil, equip);
                    } else {
                        Vec3 sight = itemx.kind.sight;
                        PoseStack pose = event.getPoseStack();
                        pose.pushPose();
                        pose.translate(HIP.x * (1.0F - up), HIP.y * (1.0F - up) - equip * 0.6, HIP.z * (1.0F - up) + recoil * 0.1);
                        pose.mulPose(Axis.YP.rotationDegrees((1.0F - up) * 4.0F));
                        pose.mulPose(Axis.ZP.rotationDegrees((1.0F - up) * -6.0F));
                        pose.mulPose(Axis.XP.rotationDegrees(up * itemx.kind.tilt + recoil * 7.0F));
                        float px = 0.034375F;
                        pose.translate(sight.x * -px, sight.y * -px, sight.z * -px);
                        arms(pose, event.getMultiBufferSource(), event.getPackedLight(), item, itemx.kind, px);
                        pose.scale(0.55F, 0.55F, 0.55F);
                        pose.translate(-0.5, -0.51, -0.5);
                        renderer(itemx.kind)
                            .renderByItem(
                                item.getMainHandItem(),
                                ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                                pose,
                                event.getMultiBufferSource(),
                                event.getPackedLight(),
                                OverlayTexture.NO_OVERLAY
                            );
                        pose.popPose();
                    }
                }
            }
        }
    }

    private static void arms(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, ManpadsItem.Kind kind, float px) {
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            PlayerModel var11 = (PlayerModel)renderer.getModel();
            RenderType type = RenderType.entityTranslucent(player.getSkin().texture());
            Vector3f support = kind == ManpadsItem.Kind.STINGER
                ? new Vector3f(-0.01F, -6.5F * px, -13.0F * px)
                : new Vector3f(-0.01F, -2.75F * px, -13.25F * px);
            Vector3f grip = new Vector3f(0.01F, -4.5F * px, 0.02F);
            arm(pose, buffers.getBuffer(type), light, var11.rightArm, var11.rightSleeve, grip, new Vector3f(-0.25F, 0.3F, -0.92F));
            arm(pose, buffers.getBuffer(type), light, var11.leftArm, var11.leftSleeve, support, new Vector3f(0.55F, 0.5F, -0.67F));
        }
    }

    private static ModelPart yolkaLauncher() {
        if (yolkaLauncher == null) {
            ModelPart body = Minecraft.getInstance().getEntityModels().bakeLayer(YolkaOperatorModel.LAYER).getChild("body");
            YolkaOperatorGear.scale(body);
            yolkaLauncher = body.getChild("launcher");
        }

        return yolkaLauncher;
    }

    static boolean yolkaLoaded(Player player) {
        return !player.getCooldowns().isOnCooldown((Item)ModItems.YOLKA.get());
    }

    private static void yolka(RenderHandEvent event, AbstractClientPlayer player, float up, float recoil, float equip) {
        PoseStack pose = event.getPoseStack();
        Matrix4f view = new Matrix4f(pose.last().pose()).invert();
        pose.pushPose();
        pose.translate(
            Mth.lerp(up, YOLKA_LOW.x, YOLKA_UP.x),
            Mth.lerp(up, YOLKA_LOW.y, YOLKA_UP.y) - equip * 0.6F + recoil * 0.3F,
            Mth.lerp(up, YOLKA_LOW.z, YOLKA_UP.z) - recoil * 0.2F
        );
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(up, 26.0F, 18.0F)));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(up, 20.0F, 34.0F) + recoil * 20.0F));
        pose.translate(-YOLKA_MID.x * 0.0375F, -YOLKA_MID.y * 0.0375F, -YOLKA_MID.z * 0.0375F);
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            PlayerModel<AbstractClientPlayer> model = (PlayerModel<AbstractClientPlayer>)renderer.getModel();
            VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
            Vector3f grip = new Vector3f(YOLKA_GRIP).mul(0.0375F);
            Vector3f support = new Vector3f(YOLKA_SUPPORT).mul(0.0375F);
            arm(pose, buffer, event.getPackedLight(), model.rightArm, model.rightSleeve, grip, reach(pose, view, grip, RIGHT_SHOULDER));
            arm(pose, buffer, event.getPackedLight(), model.leftArm, model.leftSleeve, support, reach(pose, view, support, LEFT_SHOULDER));
        }

        pose.scale(0.6F, 0.6F, 0.6F);
        float[] mount = YolkaOperatorPose.MOUNT;
        pose.pushPose();
        pose.translate(mount[0] / 16.0F, mount[1] / 16.0F, mount[2] / 16.0F);
        pose.mulPose(Axis.ZP.rotation((float) Math.PI));
        yolkaLauncher()
            .render(
                pose,
                event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(YolkaPlayerLayer.TEXTURE)),
                event.getPackedLight(),
                OverlayTexture.NO_OVERLAY
            );
        pose.popPose();
        if (yolkaLoaded(player)) {
            pose.translate(-0.5, -0.51, -0.5);
            renderer(ManpadsItem.Kind.YOLKA)
                .renderByItem(
                    player.getMainHandItem(),
                    ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                    pose,
                    event.getMultiBufferSource(),
                    event.getPackedLight(),
                    OverlayTexture.NO_OVERLAY
                );
        }

        pose.popPose();
    }

    private static Vector3f reach(PoseStack pose, Matrix4f view, Vector3f hand, Vector3f shoulder) {
        Matrix4f local = new Matrix4f(view).mul(pose.last().pose());
        Vector3f d = local.transformPosition(hand, new Vector3f()).sub(shoulder);
        return new Matrix3f(local).invert().transform(d);
    }

    static void arm(PoseStack pose, VertexConsumer buffer, int light, ModelPart arm, ModelPart sleeve, Vector3f hand, Vector3f direction) {
        Vector3f d = new Vector3f(direction).normalize();
        PartPose armPose = arm.storePose();
        PartPose sleevePose = sleeve.storePose();
        pose.pushPose();
        float length = 0.525F;
        pose.translate(hand.x - d.x * length, hand.y - d.y * length, hand.z - d.z * length);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), d));
        pose.scale(0.7F, 0.7F, 0.7F);
        pose.translate(0.0F, 0.125F, 0.0F);

        for (ModelPart part : new ModelPart[]{arm, sleeve}) {
            part.setPos(0.0F, 0.0F, 0.0F);
            part.setRotation(0.0F, 0.0F, 0.0F);
            part.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        }

        pose.popPose();
        arm.loadPose(armPose);
        sleeve.loadPose(sleevePose);
    }

    private static final class Other {
        private boolean up;
        private float raise;
        private float raiseO;
        private float kick;
        private float kickO;

        private boolean tick() {
            this.raiseO = this.raise;
            this.kickO = this.kick;
            this.kick *= 0.7F;
            this.raise = Mth.approach(this.raise, this.up ? 1.0F : 0.0F, 0.16666667F);
            return this.up || this.raiseO > 0.0F || this.kickO > 0.01F;
        }
    }
}
