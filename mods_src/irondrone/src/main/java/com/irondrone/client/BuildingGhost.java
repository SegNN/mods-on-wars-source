package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.Building;
import com.irondrone.item.BuildingItem;
import com.irondrone.network.BuildingTurnPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.util.Color;

public final class BuildingGhost {
    private static final Color FITS = Color.ofARGB(140, 160, 255, 170);
    private static final Color BLOCKED = Color.ofARGB(140, 255, 100, 90);
    private static final int STEP = 5;
    private static final int FINE_STEP = 1;
    private static int turn;
    private static double scrolled;
    private static final Map<BuildingItem<?>, Entity> ghosts = new HashMap<>();
    @Nullable
    private static ClientLevel ghostsLevel;
    @Nullable
    private static Entity shown;
    private static boolean fits;
    @Nullable
    private static String refusal;
    @Nullable
    private static BuildingItem<?> shownItem;
    private static boolean drawing;

    private BuildingGhost() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.SELECTED_ITEM_NAME, IronDrone.id("building_hint"), BuildingGhost::hint));
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent event) -> {
            if (shown != null && Minecraft.getInstance().screen == null) {
                turn(event.getScrollDeltaY());
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_ENTITIES) {
                draw(event.getCamera().getPosition(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> {
            turn = 0;
            ghosts.clear();
        });
    }

    public static void debugTurn(int degrees) {
        turn = Math.floorMod(degrees, 360);
        PacketDistributor.sendToServer(new BuildingTurnPayload(turn), new CustomPacketPayload[0]);
    }

    public static boolean drawing() {
        return drawing;
    }

    public static Color tint() {
        return fits ? FITS : BLOCKED;
    }

    @Nullable
    private static BuildingItem<?> held(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).getItem() instanceof BuildingItem<?> item) {
                return item;
            }
        }

        return null;
    }

    private static void turn(double delta) {
        scrolled += delta;
        int notches = (int)scrolled;
        if (notches != 0) {
            scrolled -= notches;
            turn = Math.floorMod(turn + notches * (Screen.hasShiftDown() ? 1 : 5), 360);
            PacketDistributor.sendToServer(new BuildingTurnPayload(turn), new CustomPacketPayload[0]);
        }
    }

    private static void draw(Vec3 cam, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        shown = null;
        Player player = mc.player;
        if (player != null && mc.level != null && !player.isSpectator() && mc.hitResult instanceof BlockHitResult hit && hit.getType() == Type.BLOCK) {
            BuildingItem<?> item = held(player);
            if (item != null) {
                if (ghostsLevel != mc.level) {
                    ghosts.clear();
                    ghostsLevel = mc.level;
                }

                Entity ghost = ghosts.computeIfAbsent(item, i -> i.create(mc.level));
                if (ghost != null) {
                    item.place(ghost, hit.getBlockPos().relative(hit.getDirection()), player.getYRot(), turn);
                    refusal = ((Building)ghost).refusal();
                    fits = refusal == null;
                    shown = ghost;
                    shownItem = item;
                    BufferSource buffers = mc.renderBuffers().bufferSource();
                    drawing = true;

                    try {
                        mc.getEntityRenderDispatcher()
                            .render(
                                ghost,
                                ghost.getX() - cam.x,
                                ghost.getY() - cam.y,
                                ghost.getZ() - cam.z,
                                ghost.getYRot(),
                                partialTick,
                                new PoseStack(),
                                buffers,
                                15728880
                            );
                        buffers.endBatch();
                    } finally {
                        drawing = false;
                    }
                }
            }
        }
    }

    private static void hint(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (shown != null && !mc.options.hideGui && mc.screen == null) {
            Component text = Component.translatable("hud.irondrone.building.turn", new Object[]{turn});
            if (!fits && refusal != null && shownItem != null) {
                text = text.copy()
                    .append(" В· ")
                    .append(
                        (Component)("no_room".equals(refusal) ? Component.translatable("hud.irondrone.building.no_room") : shownItem.refusalMessage(refusal))
                    );
            }

            String key = Component.translatable("hud.irondrone.building.wheel").getString();
            RadialMenu.prompt(g, key, text.getString(), g.guiHeight() - 86, fits, false);
        }
    }
}
