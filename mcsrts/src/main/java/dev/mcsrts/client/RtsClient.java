package dev.mcsrts.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.mcsrts.McsRts;
import dev.mcsrts.SquadType;
import dev.mcsrts.fort.FortType;
import dev.mcsrts.net.RtsNetwork;
import dev.mcsrts.net.UnitView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = McsRts.MOD_ID, value = Dist.CLIENT)
public final class RtsClient {
    static final KeyMapping TOGGLE_KEY = new KeyMapping("key.mcsrts.toggle", Type.KEYSYM, 96, "key.categories.mcsrts");
    static final CommanderCamera camera = new CommanderCamera();
    static final Set<Integer> selectedIds = new LinkedHashSet<>();

    static ToolMode toolMode = ToolMode.SELECT;
    static FortType buildType = FortType.TRENCH;
    static int buildRotation;

    private static boolean active;
    private static CameraType prevCameraType;
    private static double prevEntityDistScale;

    private RtsClient() {
    }

    static List<SquadGroup> squads() {
        Map<Integer, SquadGroup> grouped = new TreeMap<>();
        for (UnitView unit : allUnits()) {
            if (unit.ally()) {
                grouped.computeIfAbsent(
                        unit.squadId(),
                        id -> new SquadGroup(id, unit.squadType(), new ArrayList<>()))
                        .members()
                        .add(unit);
            }
        }
        for (SquadGroup sq : grouped.values()) {
            sq.members().sort(Comparator
                    .comparingInt((UnitView u) -> u.role().ordinal())
                    .thenComparingInt(UnitView::entityId));
        }
        return new ArrayList<>(grouped.values());
    }

    static boolean toggleSquad(int squadId, boolean additive) {
        List<Integer> memberIds = allUnits().stream()
                .filter(u -> u.ally() && !u.incapacitated() && u.squadId() == squadId)
                .map(UnitView::entityId)
                .toList();
        boolean allAlreadySelected = !memberIds.isEmpty() && selectedIds.containsAll(memberIds);
        if (!additive) {
            selectedIds.clear();
        }
        if (additive && allAlreadySelected) {
            selectedIds.removeAll(memberIds);
        } else {
            selectedIds.addAll(memberIds);
        }
        return !memberIds.isEmpty();
    }

    static int[] selectedArray() {
        return selectedIds.stream().mapToInt(Integer::intValue).toArray();
    }

    static double entityHeight(UnitView unit) {
        if (unit.incapacitated()) {
            return 0.7;
        }
        return switch (unit.stance()) {
            case STAND -> 1.9;
            case KNEEL -> 1.35;
            case PRONE -> 0.7;
        };
    }

    static boolean isActive() {
        return active;
    }

    static List<UnitView> allUnits() {
        return RtsNetwork.units;
    }

    static Vec3 interpPos(UnitView unit) {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.level.getEntity(unit.entityId());
        return entity != null ? entity.getPosition(mc.getFrameTime()) : unit.pos();
    }

    static void enter() {
        Minecraft mc = Minecraft.getInstance();
        if (active || mc.player == null) {
            return;
        }
        if (!mc.player.hasPermissions(2)) {
            mc.player.displayClientMessage(Component.translatable("mcsrts.hud.no_permission"), true);
            return;
        }
        UiTheme.reload();
        active = true;
        selectedIds.clear();
        toolMode = ToolMode.SELECT;
        RtsNetwork.units = List.of();
        RtsNetwork.plans = List.of();

        prevCameraType = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        prevEntityDistScale = mc.options.entityDistanceScaling().get();
        mc.options.entityDistanceScaling().set(Math.max(prevEntityDistScale, 3.0));

        Vec3 look = Vec3.directionFromRotation(0.0F, mc.player.getYRot());
        camera.init(mc.player.position().add(look.scale(12.0)), mc.player.getYRot());
        WallCut.reset();
        RtsNetwork.sendToServer(new RtsNetwork.ToggleRtsPacket(true));
        mc.setScreen(new RtsScreen());
        UiTheme.playSound("card_open", 1.0F);
    }

    static void exit() {
        Minecraft mc = Minecraft.getInstance();
        if (!active) {
            return;
        }
        deactivate();
        if (mc.player != null && mc.getConnection() != null) {
            RtsNetwork.sendToServer(new RtsNetwork.ToggleRtsPacket(false));
        }
        if (mc.screen instanceof RtsScreen) {
            mc.setScreen(null);
        }
        UiTheme.playSound("card_close", 1.0F);
    }

    private static void deactivate() {
        Minecraft mc = Minecraft.getInstance();
        active = false;
        selectedIds.clear();
        WallCut.clear();
        mc.options.setCameraType(prevCameraType);
        mc.options.entityDistanceScaling().set(prevEntityDistScale);
        if (mc.player != null) {
            mc.setCameraEntity(mc.player);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        while (TOGGLE_KEY.consumeClick()) {
            if (!active && mc.screen == null) {
                enter();
            }
        }
        if (!active) {
            return;
        }
        if (mc.player == null
                || mc.level == null
                || mc.player.isDeadOrDying()
                || camera.marker().level() != mc.level) {
            exit();
            return;
        }
        if (mc.screen == null) {
            mc.setScreen(new RtsScreen());
        }
        List<UnitView> currentUnits = allUnits();
        if (!currentUnits.isEmpty()) {
            selectedIds.removeIf(id -> currentUnits.stream().noneMatch(u -> u.entityId() == id && !u.incapacitated()));
        }
        WallCut.tick();
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !active) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (mc.getCameraEntity() != camera.marker()) {
            mc.setCameraEntity(camera.marker());
        }
        camera.update(mc.screen instanceof RtsScreen && mc.isWindowActive());
    }

    @SubscribeEvent
    public static void onLevelStage(RenderLevelStageEvent event) {
        if (!active) {
            return;
        }
        Matrix4f mv = event.getPoseStack().last().pose();
        Vec3 camPos = event.getCamera().getPosition();
        if (event.getStage() == Stage.AFTER_SKY) {
            WallCut.applyClipPlane(mv, event.getProjectionMatrix(), camPos);
        } else if (event.getStage() == Stage.AFTER_PARTICLES) {
            camera.updateMatrices(mv, WallCut.unclippedProjection(event.getProjectionMatrix()), camPos);
            WallCut.renderOverlay(mv, camPos);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (active) {
            event.setFOV(CommanderCamera.FOV);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFog(ViewportEvent.RenderFog event) {
        if (active) {
            event.setNearPlaneDistance(600.0F);
            event.setFarPlaneDistance(800.0F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (active && !event.getOverlay().id().equals(VanillaGuiOverlay.CHAT_PANEL.id())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onChat(CustomizeGuiOverlayEvent.Chat event) {
        if (active) {
            event.setPosY(event.getPosY() - 20);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (active) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHighlight(RenderHighlightEvent.Block event) {
        if (active) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (active) {
            deactivate();
        }
        RtsNetwork.units = List.of();
        RtsNetwork.plans = List.of();
        RtsNetwork.pveState = RtsNetwork.EMPTY_PVE;
    }

    enum ToolMode {
        SELECT,
        BUILD,
        CANCEL
    }

    record SquadGroup(int squadId, SquadType type, List<UnitView> members) {
    }

    @EventBusSubscriber(modid = McsRts.MOD_ID, value = Dist.CLIENT, bus = Bus.MOD)
    public static final class Keys {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(TOGGLE_KEY);
        }
    }
}
