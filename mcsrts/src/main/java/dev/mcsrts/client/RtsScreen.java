package dev.mcsrts.client;

import dev.mcsrts.Stances;
import dev.mcsrts.fort.FortType;
import dev.mcsrts.fort.LineRasterizer;
import dev.mcsrts.net.FortPlanView;
import dev.mcsrts.net.RtsNetwork;
import dev.mcsrts.net.UnitView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

final class RtsScreen extends Screen {
    private static final int BOX_DRAG_THRESHOLD = 4;
    private static final int DOUBLE_CLICK_MS = 300;
    private static final double MIN_LINE_POINT_STEP = 1.5;

    private final RtsHud hud = new RtsHud();
    private double dragStartX;
    private double dragStartY;
    private boolean mouseDownSelect;
    private boolean boxDragging;
    private boolean middleDragging;
    private boolean minimapDragging;
    private Vec3 middleAnchorWorld;
    private long lastClickMs;
    private int lastClickedEntityId = -1;
    private List<Vec3> draftLinePoints;
    private double draftLineLength;
    private String pendingChatPrefix;

    RtsScreen() {
        super(Component.translatable("key.mcsrts.toggle"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean overPanel = this.hud.isOverPanel(mouseX, mouseY);
        boolean selectMode = RtsClient.toolMode == RtsClient.ToolMode.SELECT;
        UnitView hovered = !overPanel && selectMode ? this.findUnitUnderCursor(mouseX, mouseY) : null;

        g.drawManaged(() -> {
            UnitOverlayRenderer.renderWorldOverlays(g, hovered);
            Vec3 worldCursor = !overPanel && !selectMode ? this.pickGround(mouseX, mouseY) : null;
            if (this.draftLinePoints != null) {
                List<Vec3> preview = new ArrayList<>(this.draftLinePoints);
                if (worldCursor != null && this.draftLineLength < LineRasterizer.MAX_LENGTH) {
                    preview.add(worldCursor);
                }
                FortPlanRenderer.drawLinePreview(g, RtsClient.buildType, preview);
            } else if (RtsClient.toolMode == RtsClient.ToolMode.BUILD
                    && !RtsClient.buildType.line
                    && worldCursor != null) {
                FortPlanRenderer.drawPointPreview(g, RtsClient.buildType, worldCursor, RtsClient.buildRotation);
            }

            if (this.boxDragging) {
                int x0 = (int) Math.min(this.dragStartX, mouseX);
                int x1 = (int) Math.max(this.dragStartX, mouseX);
                int y0 = (int) Math.min(this.dragStartY, mouseY);
                int y1 = (int) Math.max(this.dragStartY, mouseY);
                g.fill(x0, y0, x1, y1, UiTheme.withAlpha(UiTheme.HUD_COMPASS, 40));
                g.renderOutline(x0, y0, x1 - x0 + 1, y1 - y0 + 1, UiTheme.WHITE);
            }

            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 10.0F);
            this.hud.render(g, this.width, this.height, hovered, mouseX, mouseY);
            g.pose().popPose();
        });

        if (UiTheme.hasCursors()) {
            GLFW.glfwSetInputMode(this.minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
            String cursorName;
            if (this.middleDragging) {
                cursorName = "grab";
            } else if (this.hud.isOverClickable(mouseX, mouseY) || (hovered != null && hovered.ally())) {
                cursorName = "point";
            } else if (!overPanel && RtsClient.toolMode == RtsClient.ToolMode.CANCEL) {
                cursorName = "remove";
            } else if (!overPanel && !selectMode) {
                cursorName = "add";
            } else if (hovered != null && !hovered.ally() && !RtsClient.selectedIds.isEmpty()) {
                cursorName = "cross";
            } else {
                cursorName = "arrow";
            }
            UiTheme.drawCursor(g, cursorName, mouseX, mouseY);
        }
    }

    @Override
    public void tick() {
        if (this.pendingChatPrefix != null) {
            this.minecraft.setScreen(new ChatScreen(this.pendingChatPrefix));
        }
    }

    @Override
    public void removed() {
        GLFW.glfwSetInputMode(this.minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            Vec3 minimapTarget = this.hud.minimapScreenToWorld(mouseX, mouseY);
            if (minimapTarget != null) {
                this.minimapDragging = true;
                RtsClient.camera.moveTo(minimapTarget);
            } else if (!this.hud.handleClick(mouseX, mouseY, hasShiftDown()) && !this.hud.isOverPanel(mouseX, mouseY)) {
                this.handleWorldLeftClick(mouseX, mouseY);
            }
        } else if (button == 1) {
            if (RtsClient.toolMode != RtsClient.ToolMode.SELECT) {
                this.cancelTool();
            } else {
                Vec3 minimapPos = this.hud.minimapScreenToWorld(mouseX, mouseY);
                if (minimapPos != null) {
                    this.issueMoveOrder(minimapPos);
                } else if (!this.hud.isOverPanel(mouseX, mouseY)) {
                    this.handleWorldRightClick(mouseX, mouseY);
                }
            }
        } else if (button == 2) {
            this.middleDragging = true;
            this.middleAnchorWorld = RtsClient.camera.screenToGround(mouseX, mouseY);
        }
        return true;
    }

    private void handleWorldLeftClick(double mouseX, double mouseY) {
        switch (RtsClient.toolMode) {
            case SELECT -> {
                this.mouseDownSelect = true;
                this.boxDragging = false;
                this.dragStartX = mouseX;
                this.dragStartY = mouseY;
            }
            case BUILD -> {
                Vec3 groundPos = this.pickGround(mouseX, mouseY);
                if (groundPos == null) {
                    return;
                }
                if (RtsClient.buildType.line) {
                    this.draftLinePoints = new ArrayList<>(List.of(groundPos));
                    this.draftLineLength = 0.0;
                    return;
                }
                RtsNetwork.sendToServer(new RtsNetwork.PlacePlanPacket(
                        RtsClient.buildType, RtsClient.selectedArray(), List.of(groundPos), RtsClient.buildRotation));
                UiTheme.playSound("confirm", 1.0F);
                if (!hasShiftDown()) {
                    RtsClient.toolMode = RtsClient.ToolMode.SELECT;
                }
            }
            case CANCEL -> this.tryCancelPlanAt(this.pickGround(mouseX, mouseY));
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0) {
            if (this.minimapDragging) {
                Vec3 minimapPos = this.hud.minimapScreenToWorld(mouseX, mouseY);
                if (minimapPos != null) {
                    RtsClient.camera.moveTo(minimapPos);
                }
            } else if (this.mouseDownSelect) {
                this.boxDragging |= Math.abs(mouseX - this.dragStartX) > BOX_DRAG_THRESHOLD
                        || Math.abs(mouseY - this.dragStartY) > BOX_DRAG_THRESHOLD;
            } else if (this.draftLinePoints != null) {
                this.appendLinePoint(this.pickGround(mouseX, mouseY));
            }
        } else if (button == 2 && this.middleDragging && this.middleAnchorWorld != null) {
            Vec3 currentGround = RtsClient.camera.screenToGround(mouseX, mouseY);
            if (currentGround != null) {
                RtsClient.camera.moveTo(RtsClient.camera.pos().add(this.middleAnchorWorld.subtract(currentGround)));
            }
        }
        return true;
    }

    private void appendLinePoint(Vec3 point) {
        if (point == null
                || this.draftLinePoints.size() >= LineRasterizer.MAX_POINTS - 1
                || this.draftLineLength >= LineRasterizer.MAX_LENGTH) {
            return;
        }
        Vec3 last = this.draftLinePoints.get(this.draftLinePoints.size() - 1);
        double dist = Math.hypot(point.x - last.x, point.z - last.z);
        if (dist >= MIN_LINE_POINT_STEP) {
            this.draftLinePoints.add(point);
            this.draftLineLength += dist;
        }
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 2) {
            this.middleDragging = false;
        } else if (button == 0) {
            if (this.mouseDownSelect) {
                if (this.boxDragging) {
                    this.selectInBox(mouseX, mouseY);
                } else {
                    this.selectAtPoint(mouseX, mouseY);
                }
            } else if (this.draftLinePoints != null) {
                this.finishLineDraft(this.pickGround(mouseX, mouseY));
            }
            this.mouseDownSelect = false;
            this.boxDragging = false;
            this.minimapDragging = false;
        }
        return true;
    }

    private void finishLineDraft(Vec3 endPoint) {
        if (endPoint != null
                && this.draftLineLength < LineRasterizer.MAX_LENGTH
                && this.draftLinePoints.size() < LineRasterizer.MAX_POINTS) {
            this.draftLinePoints.add(endPoint);
        }
        if (FortPlanRenderer.previewCells(RtsClient.buildType, this.draftLinePoints).isEmpty()) {
            UiTheme.playSound("refuse", 1.0F);
        } else {
            RtsNetwork.sendToServer(new RtsNetwork.PlacePlanPacket(
                    RtsClient.buildType, RtsClient.selectedArray(), List.copyOf(this.draftLinePoints), 0));
            UiTheme.playSound("confirm", 1.0F);
            if (!hasShiftDown()) {
                RtsClient.toolMode = RtsClient.ToolMode.SELECT;
            }
        }
        this.draftLinePoints = null;
    }

    private void tryCancelPlanAt(Vec3 worldPos) {
        if (worldPos != null) {
            int bx = (int) Math.floor(worldPos.x);
            int bz = (int) Math.floor(worldPos.z);
            for (FortPlanView plan : RtsNetwork.plans) {
                if (!plan.isComplete()) {
                    for (BlockPos fp : plan.footprints()) {
                        if (fp.getX() == bx && fp.getZ() == bz) {
                            RtsNetwork.sendToServer(new RtsNetwork.CancelPlanPacket(plan.id()));
                            UiTheme.playSound("back", 1.0F);
                            return;
                        }
                    }
                }
            }
        }
        UiTheme.playSound("refuse", 1.0F);
    }

    private void cancelTool() {
        RtsClient.toolMode = RtsClient.ToolMode.SELECT;
        this.draftLinePoints = null;
        UiTheme.playSound("back", 1.0F);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (hasControlDown()) {
            WallCut.adjustHeight(delta > 0.0 ? 1 : -1);
            UiTheme.playSound("click", delta > 0.0 ? 1.1F : 0.9F);
        } else {
            RtsClient.camera.zoom(delta);
        }
        return true;
    }

    private void selectAtPoint(double mouseX, double mouseY) {
        UnitView hit = this.findUnitUnderCursor(mouseX, mouseY);
        if (hit == null || !hit.ally() || hit.incapacitated()) {
            if (!hasShiftDown()) {
                RtsClient.selectedIds.clear();
            }
            return;
        }
        long now = System.currentTimeMillis();
        boolean doubleClick = this.lastClickedEntityId == hit.entityId() && now - this.lastClickMs < DOUBLE_CLICK_MS;
        this.lastClickedEntityId = hit.entityId();
        this.lastClickMs = now;

        if (hasControlDown()) {
            if (!hasShiftDown()) {
                RtsClient.selectedIds.clear();
            }
            if (!RtsClient.selectedIds.remove(hit.entityId())) {
                RtsClient.selectedIds.add(hit.entityId());
            }
        } else {
            RtsClient.toggleSquad(hit.squadId(), hasShiftDown());
            if (doubleClick) {
                this.focusSelection();
            }
        }
        UiTheme.playSound("select_row", 1.0F);
    }

    private void selectInBox(double mouseX, double mouseY) {
        if (!hasShiftDown()) {
            RtsClient.selectedIds.clear();
        }
        double x0 = Math.min(this.dragStartX, mouseX);
        double x1 = Math.max(this.dragStartX, mouseX);
        double y0 = Math.min(this.dragStartY, mouseY);
        double y1 = Math.max(this.dragStartY, mouseY);

        List<Integer> matchedSquads = new ArrayList<>();
        for (UnitView unit : RtsClient.allUnits()) {
            if (!unit.ally() || unit.incapacitated()) {
                continue;
            }
            float[] proj = RtsClient.camera.worldToScreen(
                    RtsClient.interpPos(unit).add(0.0, RtsClient.entityHeight(unit) / 2.0, 0.0));
            if (proj != null && proj[0] >= x0 && proj[0] <= x1 && proj[1] >= y0 && proj[1] <= y1) {
                if (hasControlDown()) {
                    RtsClient.selectedIds.add(unit.entityId());
                } else {
                    matchedSquads.add(unit.squadId());
                }
            }
        }
        for (int squadId : matchedSquads) {
            for (UnitView unit : RtsClient.allUnits()) {
                if (unit.ally() && !unit.incapacitated() && unit.squadId() == squadId) {
                    RtsClient.selectedIds.add(unit.entityId());
                }
            }
        }
        if (!RtsClient.selectedIds.isEmpty()) {
            UiTheme.playSound("select_row", 1.1F);
        }
    }

    private UnitView findUnitUnderCursor(double mouseX, double mouseY) {
        UnitView best = null;
        double bestDist = Double.MAX_VALUE;
        for (UnitView unit : RtsClient.allUnits()) {
            Vec3 pos = RtsClient.interpPos(unit);
            float[] feet = RtsClient.camera.worldToScreen(pos);
            float[] head = RtsClient.camera.worldToScreen(pos.add(0.0, RtsClient.entityHeight(unit), 0.0));
            if (feet == null || head == null) {
                continue;
            }
            double pxHeight = Math.abs(feet[1] - head[1]);
            double halfW = Math.max(unit.stance() == Stances.Stance.PRONE ? 12.0 : 6.0, pxHeight * 0.35);
            double bodyCenterX = (feet[0] + head[0]) / 2.0F;
            boolean onBody = Math.abs(mouseX - bodyCenterX) <= halfW
                    && mouseY >= Math.min(head[1], feet[1]) - 3.0F
                    && mouseY <= Math.max(head[1], feet[1]) + 4.0F;
            boolean onBadge = Math.abs(mouseX - head[0]) <= 7.5
                    && mouseY >= head[1] - UnitOverlayRenderer.BADGE_OFFSET_Y - 1.0F
                    && mouseY <= head[1] - UnitOverlayRenderer.BADGE_OFFSET_Y + UnitOverlayRenderer.BADGE_SIZE + 1.0F;
            if (onBody || onBadge) {
                double dist = Math.hypot(mouseX - bodyCenterX, onBadge ? 0.0 : mouseY - (feet[1] + head[1]) / 2.0F);
                if (dist < bestDist) {
                    best = unit;
                    bestDist = dist;
                }
            }
        }
        return best;
    }

    private Vec3 pickGround(double mouseX, double mouseY) {
        Vec3[] ray = RtsClient.camera.screenRay(mouseX, mouseY);
        if (ray == null) {
            return null;
        }
        Vec3 start = ray[0];
        Double cutY = WallCut.cutY();
        if (cutY != null && start.y > cutY && ray[1].y < 0.0) {
            start = start.add(ray[1].scale((cutY - 0.01 - start.y) / ray[1].y));
        }
        BlockHitResult hit = this.minecraft.level.clip(
                new ClipContext(start, start.add(ray[1].scale(400.0)), Block.COLLIDER, Fluid.ANY, this.minecraft.player));
        if (hit.getType() == Type.MISS) {
            return null;
        }
        if (cutY != null && hit.isInside()) {
            return WallCut.snapToCutLevel(hit.getLocation());
        }
        return hit.getDirection().getAxis().isHorizontal()
                ? hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.5))
                : hit.getLocation();
    }

    private void handleWorldRightClick(double mouseX, double mouseY) {
        UnitView target = this.findUnitUnderCursor(mouseX, mouseY);
        if (target != null && !target.ally()) {
            if (!RtsClient.selectedIds.isEmpty() && !target.incapacitated()) {
                RtsNetwork.sendToServer(new RtsNetwork.UnitOrderPacket(
                        RtsNetwork.OrderKind.ATTACK,
                        RtsClient.selectedArray(),
                        Vec3.ZERO,
                        target.entityId(),
                        RtsHud.currentTactic().ordinal()));
                UnitOverlayRenderer.addClickPulse(RtsClient.interpPos(target), true);
                UiTheme.playSound("confirm", 0.9F);
            } else {
                UiTheme.playSound("refuse", 1.0F);
            }
        } else {
            this.issueMoveOrder(this.pickGround(mouseX, mouseY));
        }
    }

    private void issueMoveOrder(Vec3 worldPos) {
        if (worldPos != null && !RtsClient.selectedIds.isEmpty()) {
            RtsNetwork.sendToServer(new RtsNetwork.UnitOrderPacket(
                    RtsNetwork.OrderKind.MOVE,
                    RtsClient.selectedArray(),
                    worldPos,
                    -1,
                    RtsHud.currentTactic().ordinal()));
            UnitOverlayRenderer.addClickPulse(worldPos, false);
            UiTheme.playSound("confirm", 1.0F);
        } else {
            UiTheme.playSound("refuse", 1.0F);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (RtsClient.TOGGLE_KEY.matches(keyCode, scanCode)) {
            RtsClient.exit();
            return true;
        }
        if (this.minecraft.options.keyChat.matches(keyCode, scanCode)) {
            this.pendingChatPrefix = "";
            return true;
        }
        if (this.minecraft.options.keyCommand.matches(keyCode, scanCode)) {
            this.pendingChatPrefix = "/";
            return true;
        }
        if (keyCode == 256) {
            if (RtsClient.toolMode != RtsClient.ToolMode.SELECT) {
                this.cancelTool();
            } else if (!RtsClient.selectedIds.isEmpty()) {
                RtsClient.selectedIds.clear();
                UiTheme.playSound("back", 1.0F);
            } else {
                RtsClient.exit();
            }
            return true;
        }

        Binds.Bind bind = Binds.findMatch(keyCode, scanCode);
        if (bind != null) {
            this.handleBind(bind);
        } else if (keyCode >= '1' && keyCode <= '9') {
            this.selectSquadHotkey(keyCode - '1');
        }
        return true;
    }

    private void handleBind(Binds.Bind bind) {
        switch (bind) {
            case ROTATE_LEFT -> {
                RtsClient.camera.rotateSteps(-1);
                UiTheme.playSound("click", 0.9F);
            }
            case ROTATE_RIGHT -> {
                RtsClient.camera.rotateSteps(1);
                UiTheme.playSound("click", 1.1F);
            }
            case FOCUS -> this.focusSelection();
            case CUT -> RtsHud.cycleCut();
            case CUT_UP -> {
                WallCut.adjustHeight(1);
                UiTheme.playSound("click", 1.1F);
            }
            case CUT_DOWN -> {
                WallCut.adjustHeight(-1);
                UiTheme.playSound("click", 0.9F);
            }
            case LIGHT -> RtsHud.toggleLight();
            case SETTINGS -> openSettings();
            case STOP -> this.sendStopOrder();
            case STANCE_AUTO -> RtsHud.sendStance(Stances.StanceOrder.AUTO);
            case STAND -> RtsHud.sendStance(Stances.StanceOrder.STAND);
            case KNEEL -> RtsHud.sendStance(Stances.StanceOrder.KNEEL);
            case PRONE -> RtsHud.sendStance(Stances.StanceOrder.PRONE);
            case NEXT_TACTIC -> RtsHud.cycleTactic();
            case SELECT_ALL -> this.selectAllUnits();
            case TURN_PLAN -> {
                RtsClient.buildRotation = (RtsClient.buildRotation + 1) % 4;
                UiTheme.playSound("click", 1.0F);
            }
            case REMOVE_PLAN -> {
                this.draftLinePoints = null;
                RtsHud.toggleCancelMode();
            }
            default -> {
                FortType fort = RtsHud.fortFromKey(bind);
                if (fort != null) {
                    this.draftLinePoints = null;
                    RtsHud.selectBuildType(fort);
                }
            }
        }
    }

    static void openSettings() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new RtsSettingsScreen(mc.screen));
        UiTheme.playSound("card_open", 1.0F);
    }

    private void selectSquadHotkey(int index) {
        List<RtsClient.SquadGroup> squads = RtsClient.squads();
        boolean matched = index < squads.size() && RtsClient.toggleSquad(squads.get(index).squadId(), hasShiftDown());
        UiTheme.playSound(matched ? "select_row" : "refuse", 1.0F);
    }

    private void selectAllUnits() {
        for (UnitView unit : RtsClient.allUnits()) {
            if (unit.ally() && !unit.incapacitated()) {
                RtsClient.selectedIds.add(unit.entityId());
            }
        }
        UiTheme.playSound(RtsClient.selectedIds.isEmpty() ? "refuse" : "select_row", 1.1F);
    }

    private void sendStopOrder() {
        if (RtsClient.selectedIds.isEmpty()) {
            UiTheme.playSound("refuse", 1.0F);
            return;
        }
        RtsNetwork.sendToServer(new RtsNetwork.UnitOrderPacket(
                RtsNetwork.OrderKind.STOP, RtsClient.selectedArray(), Vec3.ZERO, -1));
        UiTheme.playSound("back", 1.0F);
    }

    private void focusSelection() {
        List<UnitView> targets = RtsClient.allUnits().stream()
                .filter(u -> u.ally() && (RtsClient.selectedIds.isEmpty() || RtsClient.selectedIds.contains(u.entityId())))
                .toList();
        if (targets.isEmpty()) {
            RtsClient.camera.moveTo(this.minecraft.player.position());
            return;
        }
        Vec3 sum = Vec3.ZERO;
        for (UnitView unit : targets) {
            sum = sum.add(RtsClient.interpPos(unit));
        }
        RtsClient.camera.moveTo(sum.scale(1.0 / targets.size()));
    }
}
