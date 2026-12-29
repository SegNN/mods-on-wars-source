package dev.mcsrts.client;

import dev.mcsrts.Stances;
import dev.mcsrts.Tactic;
import dev.mcsrts.fort.FortType;
import dev.mcsrts.net.RtsNetwork;
import dev.mcsrts.net.UnitView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.phys.Vec3;

final class RtsHud {
    private static final int EDGE_PAD = 8;
    private static final int BAR_HEIGHT = 13;
    private static final int PANEL_WIDTH = 164;
    private static final int SQUAD_CARD_W = 31;
    private static final int SQUAD_CARD_H = 32;
    private static final int BUILD_BTN_W = 44;
    private static final int BUILD_BTN_H = 28;
    private static final int CUT_MARGIN = 3;
    private static final int TOOL_HEIGHT = 14;

    private static final String[] COMPASS_KEYS = {"sw", "nw", "ne", "se"};

    private static final String[] ICON_TRENCH = {
            "................",
            "................",
            "###.......###...",
            "..###...###.###.",
            "....#####.....##",
            "................",
            "###.......###...",
            "..###...###.###.",
            "....#####.....##",
            "................"
    };
    private static final String[] ICON_DUGOUT = {
            "................",
            ".....######.....",
            "...##########...",
            "..############..",
            ".##############.",
            "################",
            "..##.##..##.##..",
            "..##.#....#.##..",
            "..##.#....#.##..",
            "################"
    };
    private static final String[] ICON_COMM = {
            "################",
            "................",
            "................",
            "....#....#......",
            ".....#....#.....",
            "......#....#....",
            ".....#....#.....",
            "....#....#......",
            "................",
            "################"
    };
    private static final String[] ICON_SANDBAGS = {
            "................",
            "................",
            "....####.####...",
            "...#####.#####..",
            "................",
            ".####.####.####.",
            "#####.####.#####",
            "................",
            "##.####.####.###",
            "##.####.####.###"
    };
    private static final String[] ICON_WIRE = {
            "................",
            ".#....#....#....",
            "################",
            ".#....#....#....",
            "................",
            "................",
            "...#....#....#..",
            "################",
            "...#....#....#..",
            "................"
    };
    private static final String[] ICON_NEST = {
            "................",
            "....########....",
            "..###......###..",
            ".##....##....##.",
            ".##....##....##.",
            ".##..######..##.",
            ".##..........##.",
            ".###........###.",
            "................",
            "................"
    };
    private static final String[] ICON_DZOT = {
            "................",
            ".....######.....",
            "...##########...",
            ".##############.",
            "################",
            "###..........###",
            "###..........###",
            "################",
            "################",
            "................"
    };
    private static final String[] ICON_TOWER = {
            "....########....",
            "....#......#....",
            "....########....",
            ".....#....#.....",
            ".....##..##.....",
            ".....#.##.#.....",
            ".....##..##.....",
            ".....#....#.....",
            "....##....##....",
            "................"
    };
    private static final String[] ICON_MEDPOST = {
            "......####......",
            "......####......",
            "......####......",
            "...##########...",
            "...##########...",
            "......####......",
            "......####......",
            "......####......",
            "................",
            "................"
    };
    private static final String[] ICON_OUTPOST = {
            "....#...#...#...",
            "...###.###.###..",
            "...###.###.###..",
            "..############..",
            "..#..........#..",
            "..#..######..#..",
            "..#..........#..",
            "..############..",
            "................",
            "................"
    };

    private static final BuildButton[] BUILD_BUTTONS = {
            new BuildButton(FortType.TRENCH, Binds.Bind.TRENCH, ICON_TRENCH),
            new BuildButton(FortType.COMM, Binds.Bind.COMM, ICON_COMM),
            new BuildButton(FortType.SANDBAGS, Binds.Bind.SANDBAGS, ICON_SANDBAGS),
            new BuildButton(FortType.WIRE, Binds.Bind.WIRE, ICON_WIRE),
            new BuildButton(FortType.DUGOUT, Binds.Bind.DUGOUT, ICON_DUGOUT),
            new BuildButton(FortType.NEST, Binds.Bind.NEST, ICON_NEST),
            new BuildButton(FortType.DZOT, Binds.Bind.DZOT, ICON_DZOT),
            new BuildButton(FortType.TOWER, Binds.Bind.TOWER, ICON_TOWER),
            new BuildButton(FortType.MEDPOST, Binds.Bind.MEDPOST, ICON_MEDPOST),
            new BuildButton(FortType.OUTPOST, Binds.Bind.OUTPOST, ICON_OUTPOST)
    };

    private static final String[] BUILD_TABS = {"title", "base"};
    private static int activeBuildTab;

    private static final String[] GEAR_ICON = {
            "...##....",
            ".#.##.#..",
            "..####...",
            "###..###.",
            "###..###.",
            "..####...",
            ".#.##.#..",
            "...##...."
    };

    private static final String[][] TACTIC_ICONS = {
            {
                    ".....##.....", "....####....", "...######...", "..########..",
                    ".##########.", "....####....", "....####....", "....####....",
                    "....####....", "....####....", "....####....", "............"
            },
            {
                    ".###..#...#", "#...#.#...#", "#####.#...#", "#...#.#...#",
                    "#...#..###.", "...........", "#####..###.", "..#...#...#",
                    "..#...#...#", "..#...#...#", "..#....###."
            },
            {
                    "......#.....", ".....###....", "....#####...", "...#####....",
                    "..#.###..#..", "..#..#....#.", ".#........#.", ".#........#.",
                    ".#.......#..", "..#....#.#..", "...#....##..", "....###.###."
            },
            {
                    "....#..#....", "..###..###..", "..###..###..", "..#.#..#.#..",
                    "....#..#....", "...#....#...", "..#......#..", ".#........#.",
                    ".#........#.", "#..........#", "#..........#", "............"
            },
            {
                    "############", "############", "............", ".#...##...#.",
                    "###.####.###", "#.#.#..#.#.#", ".#...##...#.", ".#...##...#.",
                    ".#...##...#.", ".#...##...#.", ".#...##...#.", "............"
            },
            {
                    "############", "############", "............", ".#...##...#.",
                    "###.####.###", "............", ".#...##...#.", ".#...##...#.",
                    "............", ".#...##...#.", ".#...##...#.", "............"
            },
            {
                    ".........#..", "........###.", ".......#.#.#", ".........#..",
                    ".....#####..", ".....#......", ".....#......", ".#####......",
                    ".#..........", ".#..........", "##..........", "............"
            },
            {
                    ".....##.....", "...##..##...", ".##......##.", "#....##....#",
                    "#...####...#", "#..######..#", "#....##....#", "#....##....#",
                    "#....##....#", "#..........#", "############", "............"
            },
            {
                    "....#####...", "...#.....#..", "...#.....#..", "...#.....#..",
                    "...#.....#..", "...#.....#..", "#######..#..", ".#####...#..",
                    "..###....#..", "...#.....#..", ".........#..", "............"
            },
            {
                    ".....##.....", "....####....", "...##..##...", "..##....##..",
                    "............", ".....##.....", ".....##.....", "............",
                    ".....##.....", ".....##.....", "............", ".....##....."
            },
            {
                    ".....##.....", "....####....", "...######...", "..########..",
                    ".....##.....", "####.##.####", "####.##.####", ".....##.....",
                    ".....##.....", ".....##.....", ".....##.....", "............"
            },
            {
                    "####....####", "##........##", "#.#......#.#", "#..#....#..#",
                    "............", "............", "............", "............",
                    "#..#....#..#", "#.#......#.#", "##........##", "####....####"
            }
    };

    private static final String[] SUPPLY_KEYS = {"smoke", "grenade", "rocket"};
    private static final String[][] SUPPLY_ICONS = {
            {
                    "...###...", "..#####..", ".###.###.", "####.####",
                    "#########", "#########", ".#######.", ".........", "..##.##.."
            },
            {
                    "....###..", "...#...#.", "...###...", "..#####..",
                    ".#######.", ".#######.", ".#######.", "..#####..", "........."
            },
            {
                    ".......##", ".....####", "....#####", "..#.####.",
                    "..#####..", "...###...", "..####...", ".##..#...", "##......."
            }
    };

    private String[] tooltipLines;
    private final List<HitBox> panelBoxes = new ArrayList<>();
    private final List<Clickable> clickables = new ArrayList<>();
    private final MinimapWidget minimap = new MinimapWidget();
    private HitBox minimapBox = new HitBox(0, 0, 0, 0);

    private static int buildTabFor(FortType type) {
        return type != FortType.MEDPOST && type != FortType.OUTPOST ? 0 : 1;
    }

    static FortType fortFromKey(Binds.Bind bind) {
        for (BuildButton btn : BUILD_BUTTONS) {
            if (btn.bind == bind) {
                return btn.type;
            }
        }
        return null;
    }

    boolean isOverPanel(double mx, double my) {
        return this.panelBoxes.stream().anyMatch(box -> box.contains(mx, my));
    }

    boolean isOverClickable(double mx, double my) {
        return this.clickables.stream().anyMatch(c -> c.box.contains(mx, my));
    }

    boolean handleClick(double mx, double my, boolean shiftDown) {
        for (Clickable item : this.clickables) {
            if (item.box.contains(mx, my)) {
                item.onClick.accept(shiftDown);
                return true;
            }
        }
        return false;
    }

    Vec3 minimapScreenToWorld(double mx, double my) {
        return this.minimapBox.contains(mx, my) ? this.minimap.screenToWorld(mx, my) : null;
    }

    void render(GuiGraphics g, int screenW, int screenH, UnitView hovered, int mouseX, int mouseY) {
        this.panelBoxes.clear();
        this.clickables.clear();
        this.tooltipLines = null;

        this.drawTopBar(g, screenW);
        this.drawCutControls(g, screenW, mouseX, mouseY);
        if (RtsNetwork.pveState.active()) {
            int pveY = 63;
            int pveX = PveHud.drawScoreboard(g, screenW, pveY);
            this.panelBoxes.add(new HitBox(pveX, pveY, PveHud.panelWidth(), PveHud.PANEL_HEIGHT));
        }

        int squadBottomY = this.drawSquadBar(g, mouseX, mouseY);
        this.drawSelectionPanel(g, squadBottomY, mouseX, mouseY);

        int minimapX = screenW - EDGE_PAD - MinimapWidget.WIDTH;
        this.minimap.draw(g, minimapX, EDGE_PAD, screenW, screenH);
        this.minimapBox = new HitBox(minimapX, EDGE_PAD, MinimapWidget.WIDTH, MinimapWidget.HEIGHT);
        this.panelBoxes.add(this.minimapBox);

        int buildBottomY = this.drawBuildMenu(g, minimapX, 93, mouseX, mouseY);
        int centerAvailW = buildBottomY > screenH - 56 ? minimapX - 4 : screenW;
        int bottomY = ClientConfig.get().hints ? this.drawKeyHints(g, centerAvailW, screenH) : screenH - EDGE_PAD;
        int tacticTopY = this.drawTacticBar(g, centerAvailW, bottomY, mouseX, mouseY);
        if (RtsClient.toolMode != RtsClient.ToolMode.SELECT) {
            this.drawActiveToolBanner(g, centerAvailW, tacticTopY);
        }

        if (this.tooltipLines != null) {
            this.drawTooltip(g, screenW, mouseX, mouseY);
        } else if (hovered != null) {
            this.drawUnitHoverCard(g, hovered, screenW, screenH, mouseX, mouseY);
        }
    }

    private void drawActiveToolBanner(GuiGraphics g, int areaW, int bottomY) {
        String title;
        String hint;
        if (RtsClient.toolMode == RtsClient.ToolMode.CANCEL) {
            title = null;
            hint = I18n.get("mcsrts.tool.cancel");
        } else {
            title = I18n.get("mcsrts.about." + RtsClient.buildType.key);
            hint = RtsClient.buildType.line
                    ? I18n.get("mcsrts.tool.line")
                    : I18n.get("mcsrts.tool.point", Binds.Bind.TURN_PLAN.label());
        }
        int w = Math.min(areaW - 8, Math.max(UiTheme.textWidth(hint), title == null ? 0 : UiTheme.textWidth(title)) + 14);
        int h = title == null ? 18 : 30;
        int x = (areaW - w) / 2;
        int y = bottomY - h - 4;
        this.addPanel(g, x, y, w, h);
        if (title != null) {
            UiTheme.drawTextElided(g, title, x + 7, y + 5, w - 14, UiTheme.INK);
        }
        UiTheme.drawTextElided(g, hint, x + 7, y + h - 13, w - 14, title == null ? UiTheme.INK : UiTheme.GREY);
    }

    private HitBox addPanel(GuiGraphics g, int x, int y, int w, int h) {
        UiTheme.drawCard(g, x, y, w, h);
        HitBox box = new HitBox(x, y, w, h);
        this.panelBoxes.add(box);
        return box;
    }

    private void drawTopBar(GuiGraphics g, int screenW) {
        long allyCount = RtsClient.allUnits().stream().filter(u -> u.ally() && !u.incapacitated()).count();
        long enemyCount = RtsClient.allUnits().stream().filter(u -> !u.ally() && !u.incapacitated()).count();
        Vec3 camPos = RtsClient.camera.pos();
        int compassIdx = Math.floorMod(Math.round((RtsClient.camera.targetYaw() - 45.0F) / 90.0F), 4);

        String oursText = I18n.get("mcsrts.hud.ours", allyCount);
        String enemyText = I18n.get("mcsrts.hud.enemy", enemyCount);
        String coordsText = I18n.get("mcsrts.hud.coords", (int) Math.floor(camPos.x), (int) Math.floor(camPos.z))
                + "  "
                + I18n.get("mcsrts.compass." + COMPASS_KEYS[compassIdx]);
        int w = Math.max(UiTheme.textWidth(oursText) + UiTheme.textWidth(enemyText) + 52, UiTheme.textWidth(coordsText) + 14);
        int x = (screenW - w) / 2;

        this.addPanel(g, x, EDGE_PAD, w, 30);
        UiTheme.fillRounded(g, x + 6, 12, 9, 9, UiTheme.HUD_COMPASS);
        UiTheme.drawText(g, oursText, x + 19, 13, UiTheme.INK);
        UiTheme.fillRounded(g, x + w - 15, 12, 9, 9, UiTheme.HUD_WHEEL_RIM);
        UiTheme.drawText(g, enemyText, x + w - 19 - UiTheme.textWidth(enemyText), 13, UiTheme.INK);
        g.fill(x + 4, 24, x + w - 4, 25, UiTheme.RULE);
        UiTheme.drawText(g, coordsText, x + (w - UiTheme.textWidth(coordsText)) / 2, 27, UiTheme.GREY);
    }

    private void drawCutControls(GuiGraphics g, int screenW, int mouseX, int mouseY) {
        String cutTitle = I18n.get("mcsrts.cut.title");
        String autoText = I18n.get("mcsrts.cut.auto");
        String offText = I18n.get("mcsrts.cut.off");
        String modeLabel = switch (WallCut.mode) {
            case AUTO -> WallCut.isActive() ? autoText + " " + WallCut.heightOffset : autoText;
            case ON -> Integer.toString(WallCut.heightOffset);
            case OFF -> offText;
        };

        String cutKey = Binds.Bind.CUT.label();
        String lightKey = Binds.Bind.LIGHT.label();
        int toggleBlockW = UiTheme.keycapWidth(cutKey) + 4 + UiTheme.textWidth(cutTitle);
        int valueBlockW = Math.max(UiTheme.textWidth(offText), UiTheme.textWidth(autoText + " 12")) + 6;
        String lightTitle = I18n.get("mcsrts.cut.light");
        int lightBlockW = UiTheme.keycapWidth(lightKey) + 4 + UiTheme.textWidth(lightTitle) + 6;
        int totalW = toggleBlockW + valueBlockW + 40 + lightBlockW + 4 + 18;
        int panelX = (screenW - totalW) / 2;
        int panelY = 41;
        this.addPanel(g, panelX, panelY, totalW, 18);

        HitBox toggleHit = new HitBox(panelX + 2, panelY + 2, toggleBlockW + 6, 14);
        if (toggleHit.contains(mouseX, mouseY)) {
            UiTheme.fillRounded(g, toggleHit.x, toggleHit.y, toggleHit.w, toggleHit.h, UiTheme.TAB_OFF);
        }
        int cutCapW = UiTheme.drawKeycap(g, cutKey, panelX + 4, panelY + 2);
        UiTheme.drawText(g, cutTitle, panelX + 4 + cutCapW + 4, panelY + 5, UiTheme.INK);
        this.clickables.add(new Clickable(toggleHit, s -> cycleCut()));

        int stepX = panelX + toggleBlockW + 10;
        this.addCutStepButton(g, new HitBox(stepX, panelY + 2, TOOL_HEIGHT, TOOL_HEIGHT), "-", -1, mouseX, mouseY);
        UiTheme.drawText(
                g,
                modeLabel,
                stepX + TOOL_HEIGHT + (valueBlockW - UiTheme.textWidth(modeLabel)) / 2,
                panelY + 5,
                WallCut.isActive() ? UiTheme.INK : UiTheme.GREY);
        this.addCutStepButton(g, new HitBox(stepX + TOOL_HEIGHT + valueBlockW, panelY + 2, TOOL_HEIGHT, TOOL_HEIGHT), "+", 1, mouseX, mouseY);

        HitBox lightHit = new HitBox(stepX + 28 + valueBlockW + 4, panelY + 2, lightBlockW, TOOL_HEIGHT);
        boolean lightOn = WallCut.nightVisionEnabled;
        if (lightOn || lightHit.contains(mouseX, mouseY)) {
            UiTheme.fillRounded(g, lightHit.x, lightHit.y, lightHit.w, lightHit.h, lightOn ? UiTheme.INK : UiTheme.TAB_OFF);
        }
        int lightCapW = UiTheme.drawKeycap(g, lightKey, lightHit.x + 3, panelY + 2);
        UiTheme.drawText(g, lightTitle, lightHit.x + 3 + lightCapW + 4, panelY + 5, lightOn ? UiTheme.CARD : UiTheme.INK);
        this.clickables.add(new Clickable(lightHit, s -> toggleLight()));

        HitBox settingsHit = new HitBox(lightHit.x + lightHit.w + 4, panelY + 2, TOOL_HEIGHT, TOOL_HEIGHT);
        UiTheme.fillRounded(
                g,
                settingsHit.x,
                settingsHit.y,
                settingsHit.w,
                settingsHit.h,
                settingsHit.contains(mouseX, mouseY) ? UiTheme.PALE : UiTheme.TAB_OFF);
        UiTheme.drawBitmap(g, GEAR_ICON, settingsHit.x + 3, settingsHit.y + 3, UiTheme.INK);
        this.clickables.add(new Clickable(settingsHit, s -> RtsScreen.openSettings()));
    }

    private void addCutStepButton(GuiGraphics g, HitBox box, String label, int delta, int mouseX, int mouseY) {
        UiTheme.fillRounded(g, box.x, box.y, box.w, box.h, box.contains(mouseX, mouseY) ? UiTheme.PALE : UiTheme.TAB_OFF);
        UiTheme.drawText(g, label, box.x + (box.w - UiTheme.textWidth(label) + 1) / 2, box.y + 3, UiTheme.INK);
        this.clickables.add(new Clickable(box, s -> {
            WallCut.adjustHeight(delta);
            UiTheme.playSound("click", delta > 0 ? 1.1F : 0.9F);
        }));
    }

    static void toggleLight() {
        WallCut.toggleLight();
        UiTheme.playSound(WallCut.nightVisionEnabled ? "click" : "back", 1.0F);
    }

    static void cycleCut() {
        WallCut.cycleMode();
        UiTheme.playSound(WallCut.mode == WallCut.CutMode.OFF ? "back" : "click", 1.0F);
    }

    private int drawSquadBar(GuiGraphics g, int mouseX, int mouseY) {
        List<RtsClient.SquadGroup> squads = RtsClient.squads();
        if (squads.isEmpty()) {
            String title = I18n.get("mcsrts.hud.none");
            String body = I18n.get(RtsNetwork.pveState.active() ? "mcsrts.hud.reinforce" : "mcsrts.hud.none_body");
            this.addPanel(g, EDGE_PAD, EDGE_PAD, Math.max(UiTheme.textWidth(title), UiTheme.textWidth(body)) + 12, SQUAD_CARD_W);
            UiTheme.drawText(g, title, 14, 14, UiTheme.INK);
            UiTheme.drawText(g, body, 14, 27, UiTheme.GREY);
            return BUILD_BTN_W;
        }

        for (int i = 0; i < squads.size() && i < 9; ++i) {
            RtsClient.SquadGroup sq = squads.get(i);
            int x = EDGE_PAD + (i % 5) * 33;
            int y = EDGE_PAD + (i / 5) * 35;
            long readyCount = sq.members().stream().filter(u -> !u.incapacitated()).count();
            boolean anySelected = sq.members().stream().anyMatch(u -> RtsClient.selectedIds.contains(u.entityId()));
            HitBox box = this.addPanel(g, x, y, SQUAD_CARD_W, SQUAD_CARD_H);
            if (anySelected) {
                UiTheme.fillRounded(g, x, y, SQUAD_CARD_W, SQUAD_CARD_W, UiTheme.INK);
            } else if (box.contains(mouseX, mouseY)) {
                UiTheme.fillRounded(g, x, y, SQUAD_CARD_W, SQUAD_CARD_W, UiTheme.TAB_OFF);
            }

            int fgColor = anySelected ? UiTheme.CARD : UiTheme.INK;
            UiTheme.drawText(g, Integer.toString(i + 1), x + 3, y + 3, anySelected ? UiTheme.CARD : UiTheme.GREY);
            UiTheme.drawBitmap(g, UnitOverlayRenderer.roleIcon(sq.type().emblem), x + SQUAD_CARD_W - 13, y + 3, fgColor);
            String countText = readyCount + "/" + sq.members().size();
            UiTheme.drawText(g, countText, x + (SQUAD_CARD_W - UiTheme.textWidth(countText)) / 2, y + 16, fgColor);

            double avgHp = sq.members().stream().mapToDouble(u -> u.health() / u.maxHealth()).average().orElse(0.0);
            g.fill(x + 3, y + SQUAD_CARD_H - 6, x + SQUAD_CARD_W - 3, y + SQUAD_CARD_H - 4, anySelected ? UiTheme.GREY : UiTheme.SPENT);
            g.fill(x + 3, y + SQUAD_CARD_H - 6, x + 3 + (int) Math.round(25.0 * avgHp), y + SQUAD_CARD_H - 4, UiTheme.HUD_COMPASS);

            double avgAmmo = sq.members().stream().mapToInt(UnitView::ammoPercent).average().orElse(100.0);
            if (avgAmmo < 100.0) {
                g.fill(
                        x + 3,
                        y + SQUAD_CARD_H - 3,
                        x + 3 + (int) Math.round(25.0 * avgAmmo / 100.0),
                        y + SQUAD_CARD_H - 2,
                        avgAmmo < 25.0 ? UiTheme.HUD_WHEEL_FLAT : UiTheme.HUD_WHEEL_LEAK);
            }

            int squadId = sq.squadId();
            this.clickables.add(new Clickable(box, shift ->
                    UiTheme.playSound(RtsClient.toggleSquad(squadId, shift) ? "select_row" : "refuse", 1.0F)));
        }
        return EDGE_PAD + ((Math.min(9, squads.size()) - 1) / 5 + 1) * 35 + 2;
    }

    private void drawSelectionPanel(GuiGraphics g, int topY, int mouseX, int mouseY) {
        List<UnitView> selected = RtsClient.squads().stream()
                .flatMap(sq -> sq.members().stream())
                .filter(u -> RtsClient.selectedIds.contains(u.entityId()))
                .toList();
        if (selected.isEmpty()) {
            return;
        }
        int maxRows = Math.max(1, (g.guiHeight() - topY - 165) / BAR_HEIGHT);
        int shown = Math.min(selected.size(), maxRows);
        int hidden = selected.size() - shown;
        int panelH = 18 + shown * BAR_HEIGHT + (hidden > 0 ? BAR_HEIGHT : 0) + 37;
        this.addPanel(g, EDGE_PAD, topY, PANEL_WIDTH, panelH);

        UiTheme.drawText(g, I18n.get("mcsrts.hud.selected", selected.size()), 14, topY + 5, UiTheme.INK);
        g.fill(12, topY + 15, 168, topY + 16, UiTheme.RULE);

        int rowY = topY + 18;
        for (int i = 0; i < shown; ++i) {
            UnitView unit = selected.get(i);
            HitBox rowHit = new HitBox(11, rowY, 158, BAR_HEIGHT);
            if (rowHit.contains(mouseX, mouseY)) {
                UiTheme.fillRounded(g, rowHit.x, rowHit.y, rowHit.w, BAR_HEIGHT, UiTheme.TAB_OFF);
            }
            UiTheme.drawBitmap(g, UnitOverlayRenderer.roleIcon(unit.role()), rowHit.x + 3, rowY + 2, UiTheme.INK);
            UiTheme.drawText(g, I18n.get("mcsrts.role." + unit.role().key), rowHit.x + 15, rowY + 3, UiTheme.INK);

            String orderGlyph = unit.incapacitated() ? "!" : switch (unit.order()) {
                case MOVE -> ">";
                case ATTACK -> "x";
                case HOLD -> "=";
                case BUILD -> "+";
                case FREE -> "";
            };
            UiTheme.drawText(g, orderGlyph, rowHit.x + rowHit.w - 42, rowY + 3, unit.incapacitated() ? UiTheme.HUD_WHEEL_FLAT : UiTheme.INK);

            int hpSegs = (int) Math.ceil(10.0F * unit.health() / unit.maxHealth());
            for (int seg = 0; seg < 10; ++seg) {
                int segColor = seg < hpSegs ? (unit.incapacitated() ? UiTheme.HUD_WHEEL_FLAT : UiTheme.INK) : UiTheme.SPENT;
                g.fill(rowHit.x + rowHit.w - 32 + seg * 3, rowY + 4, rowHit.x + rowHit.w - 30 + seg * 3, rowY + 9, segColor);
            }
            if (unit.ammoPercent() < 100) {
                int ammoW = unit.ammoPercent() == 0 ? 29 : Math.max(1, 29 * unit.ammoPercent() / 100);
                g.fill(
                        rowHit.x + rowHit.w - 32,
                        rowY + 10,
                        rowHit.x + rowHit.w - 32 + ammoW,
                        rowY + 11,
                        unit.ammoPercent() < 25 ? UiTheme.HUD_WHEEL_FLAT : UiTheme.HUD_WHEEL_LEAK);
            }
            int entityId = unit.entityId();
            this.clickables.add(new Clickable(rowHit, s -> {
                RtsClient.selectedIds.clear();
                RtsClient.selectedIds.add(entityId);
                UiTheme.playSound("select_row", 1.0F);
            }));
            rowY += BAR_HEIGHT;
        }

        if (hidden > 0) {
            UiTheme.drawText(g, "+" + hidden, 26, rowY + 3, UiTheme.GREY);
            rowY += BAR_HEIGHT;
        }

        Stances.StanceOrder commonStance = selected.get(0).stanceOrder();
        for (UnitView unit : selected) {
            if (unit.stanceOrder() != commonStance) {
                commonStance = null;
            }
        }
        g.fill(12, rowY + 1, 168, rowY + 2, UiTheme.RULE);

        String[] stanceKeys = {
                Binds.Bind.STANCE_AUTO.label(),
                Binds.Bind.STAND.label(),
                Binds.Bind.KNEEL.label(),
                Binds.Bind.PRONE.label()
        };
        int btnW = 78;
        for (Stances.StanceOrder stance : Stances.StanceOrder.values()) {
            int bx = 12 + (stance.ordinal() % 2) * btnW;
            int by = rowY + 5 + (stance.ordinal() / 2) * 15;
            HitBox btnBox = new HitBox(bx, by, btnW - 2, TOOL_HEIGHT);
            boolean active = stance == commonStance;
            UiTheme.fillRounded(
                    g, bx, by, btnBox.w, btnBox.h, active ? UiTheme.INK : (btnBox.contains(mouseX, mouseY) ? UiTheme.TAB_OFF : UiTheme.CARD));
            int capW = UiTheme.drawKeycap(g, stanceKeys[stance.ordinal()], bx + 1, by + 1);
            UiTheme.drawText(
                    g,
                    I18n.get("mcsrts.stance." + stance.name().toLowerCase(Locale.ROOT)),
                    bx + capW + 5,
                    by + 4,
                    active ? UiTheme.CARD : UiTheme.INK);
            this.clickables.add(new Clickable(btnBox, s -> sendStance(stance)));
        }
    }

    static void sendStance(Stances.StanceOrder stance) {
        if (RtsClient.selectedIds.isEmpty()) {
            UiTheme.playSound("refuse", 1.0F);
            return;
        }
        RtsNetwork.sendToServer(new RtsNetwork.UnitOrderPacket(
                RtsNetwork.OrderKind.STANCE, RtsClient.selectedArray(), Vec3.ZERO, stance.ordinal()));
        UiTheme.playSound("click", 1.0F);
    }

    private int drawBuildMenu(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int panelW = MinimapWidget.WIDTH;
        long fieldCount = Arrays.stream(BUILD_BUTTONS).filter(b -> buildTabFor(b.type) == 0).count();
        int rows = (int) (fieldCount + 2L) / 3;
        int panelH = 18 + rows * 29 + TOOL_HEIGHT + 4;
        this.addPanel(g, x, y, panelW, panelH);

        int tabW = (panelW - 6) / 2;
        for (int i = 0; i < BUILD_TABS.length; ++i) {
            HitBox tabBox = new HitBox(x + 2 + i * (tabW + 2), y + 2, tabW, BAR_HEIGHT);
            boolean active = i == activeBuildTab;
            if (active) {
                UiTheme.fillRounded(g, tabBox.x, tabBox.y, tabBox.w, tabBox.h, UiTheme.INK);
            } else if (tabBox.contains(mouseX, mouseY)) {
                UiTheme.fillRounded(g, tabBox.x, tabBox.y, tabBox.w, tabBox.h, UiTheme.TAB_OFF);
            }
            String label = I18n.get("mcsrts.menu." + BUILD_TABS[i]);
            UiTheme.drawTextElided(
                    g, label, tabBox.x + Math.max(1, (tabW - UiTheme.textWidth(label)) / 2), tabBox.y + 3, tabW - 2, active ? UiTheme.CARD : UiTheme.GREY);
            int tabIdx = i;
            this.clickables.add(new Clickable(tabBox, s -> {
                activeBuildTab = tabIdx;
                UiTheme.playSound("select_row", 1.0F);
            }));
        }

        g.fill(x + 4, y + 16, x + panelW - 4, y + 17, UiTheme.RULE);

        int itemIdx = 0;
        int cols = activeBuildTab == 0 ? 3 : 2;
        int colW = cols == 3 ? BUILD_BTN_W : 138 / cols - 2;
        for (BuildButton btn : BUILD_BUTTONS) {
            if (buildTabFor(btn.type) != activeBuildTab) {
                continue;
            }
            HitBox btnBox = new HitBox(x + 2 + (itemIdx % cols) * (colW + 2), y + 18 + (itemIdx / cols) * 29, colW, BUILD_BTN_H);
            ++itemIdx;
            boolean active = RtsClient.toolMode == RtsClient.ToolMode.BUILD && RtsClient.buildType == btn.type;
            UiTheme.fillRounded(
                    g, btnBox.x, btnBox.y, btnBox.w, btnBox.h, active ? UiTheme.INK : (btnBox.contains(mouseX, mouseY) ? UiTheme.PALE : UiTheme.TAB_OFF));
            int fg = active ? UiTheme.CARD : UiTheme.INK;
            UiTheme.drawText(g, btn.bind.label(), btnBox.x + 3, btnBox.y + 3, active ? UiTheme.CARD : UiTheme.GREY);
            UiTheme.drawBitmap(g, btn.icon, btnBox.x + (btnBox.w - 16) / 2 + 3, btnBox.y + 4, fg);
            String label = I18n.get("mcsrts.menu." + btn.type.key);
            int maxLabelW = colW - 2;
            UiTheme.drawTextElided(
                    g, label, btnBox.x + 1 + Math.max(0, (maxLabelW - UiTheme.textWidth(label)) / 2), btnBox.y + 18, maxLabelW, fg);
            this.clickables.add(new Clickable(btnBox, s -> selectBuildType(btn.type)));
        }

        HitBox cancelBox = new HitBox(x + 2, y + 18 + rows * 29, panelW - 4, TOOL_HEIGHT);
        boolean cancelActive = RtsClient.toolMode == RtsClient.ToolMode.CANCEL;
        UiTheme.fillRounded(
                g, cancelBox.x, cancelBox.y, cancelBox.w, cancelBox.h, cancelActive ? UiTheme.INK : (cancelBox.contains(mouseX, mouseY) ? UiTheme.PALE : UiTheme.TAB_OFF));
        UiTheme.drawText(g, Binds.Bind.REMOVE_PLAN.label(), cancelBox.x + 3, cancelBox.y + 4, cancelActive ? UiTheme.CARD : UiTheme.GREY);
        String cancelText = I18n.get("mcsrts.menu.cancel");
        UiTheme.drawText(g, cancelText, cancelBox.x + (cancelBox.w - UiTheme.textWidth(cancelText)) / 2, cancelBox.y + 4, cancelActive ? UiTheme.CARD : UiTheme.INK);
        this.clickables.add(new Clickable(cancelBox, s -> toggleCancelMode()));

        return y + panelH;
    }

    static void selectBuildType(FortType type) {
        boolean turningOff = RtsClient.toolMode == RtsClient.ToolMode.BUILD && RtsClient.buildType == type;
        RtsClient.toolMode = turningOff ? RtsClient.ToolMode.SELECT : RtsClient.ToolMode.BUILD;
        RtsClient.buildType = type;
        activeBuildTab = buildTabFor(type);
        UiTheme.playSound(turningOff ? "back" : "click", 1.0F);
    }

    static void toggleCancelMode() {
        boolean turningOff = RtsClient.toolMode == RtsClient.ToolMode.CANCEL;
        RtsClient.toolMode = turningOff ? RtsClient.ToolMode.SELECT : RtsClient.ToolMode.CANCEL;
        UiTheme.playSound(turningOff ? "back" : "click", 1.0F);
    }

    static Tactic currentTactic() {
        return Tactic.named(ClientConfig.get().tactic, Tactic.AUTO);
    }

    static void selectTactic(Tactic tactic) {
        ClientConfig.get().tactic = tactic.name();
        ClientConfig.save();
        UiTheme.playSound("select_row", 1.0F);
    }

    static void cycleTactic() {
        Tactic[] all = Tactic.values();
        selectTactic(all[(currentTactic().ordinal() + 1) % all.length]);
    }

    private int drawTacticBar(GuiGraphics g, int areaW, int bottomY, int mouseX, int mouseY) {
        String title = I18n.get("mcsrts.tactic.title");
        Tactic[] tactics = Tactic.values();
        int btnSize = Math.max(TOOL_HEIGHT, Math.min(20, (areaW - 16 - UiTheme.textWidth(title) - 20) / tactics.length - 2));
        int tacticsRowW = UiTheme.textWidth(title) + 8 + tactics.length * (btnSize + 2) - 2;
        int supplyRowW = 0;
        for (String key : SUPPLY_KEYS) {
            supplyRowW += UiTheme.textWidth(I18n.get("mcsrts.supply." + key)) + 22;
        }
        int barW = Math.max(tacticsRowW, supplyRowW - CUT_MARGIN) + 12;
        int barH = 17 + btnSize + 8;
        int barX = (areaW - barW) / 2;
        int barY = bottomY - barH - CUT_MARGIN;
        this.addPanel(g, barX, barY, barW, barH);

        int cursorX = barX + 6;
        for (int i = 0; i < SUPPLY_KEYS.length; ++i) {
            String supplyName = I18n.get("mcsrts.supply." + SUPPLY_KEYS[i]);
            HitBox supplyHit = new HitBox(cursorX, barY + 4, UiTheme.textWidth(supplyName) + 19, TOOL_HEIGHT);
            UiTheme.fillRounded(g, supplyHit.x, supplyHit.y, supplyHit.w, supplyHit.h, UiTheme.SPENT);
            UiTheme.drawBitmap(g, SUPPLY_ICONS[i], supplyHit.x + 3, supplyHit.y + 2, UiTheme.GREY);
            UiTheme.drawText(g, supplyName, supplyHit.x + 15, supplyHit.y + 3, UiTheme.GREY);
            if (supplyHit.contains(mouseX, mouseY)) {
                this.tooltipLines = new String[]{I18n.get("mcsrts.supply.soon")};
            }
            cursorX += supplyHit.w + 3;
        }

        int rowY = barY + 4 + TOOL_HEIGHT + 3;
        UiTheme.drawText(g, title, barX + 6, rowY + (btnSize - 7) / 2, UiTheme.INK);
        cursorX = barX + 6 + UiTheme.textWidth(title) + 8;
        for (Tactic tactic : tactics) {
            HitBox hit = new HitBox(cursorX, rowY, btnSize, btnSize);
            boolean active = tactic == currentTactic();
            boolean hovered = hit.contains(mouseX, mouseY);
            UiTheme.fillRounded(
                    g, hit.x, hit.y, hit.w, hit.h, active ? UiTheme.INK : (hovered ? UiTheme.PALE : UiTheme.TAB_OFF));
            String[] icon = TACTIC_ICONS[tactic.ordinal()];
            UiTheme.drawBitmap(
                    g,
                    icon,
                    hit.x + (btnSize - icon[0].length() + 1) / 2,
                    hit.y + (btnSize - icon.length + 1) / 2,
                    active ? UiTheme.CARD : UiTheme.INK);
            if (hovered) {
                this.tooltipLines = new String[]{
                        I18n.get("mcsrts.tactic." + tactic.key),
                        I18n.get("mcsrts.tactic." + tactic.key + ".about")
                };
            }
            this.clickables.add(new Clickable(hit, s -> selectTactic(tactic)));
            cursorX += btnSize + 2;
        }
        return barY;
    }

    private void drawTooltip(GuiGraphics g, int screenW, int mouseX, int mouseY) {
        int w = 0;
        for (String line : this.tooltipLines) {
            w = Math.max(w, UiTheme.textWidth(line));
        }
        w += 12;
        int h = this.tooltipLines.length * 12 + 7;
        int x = Math.max(4, Math.min(mouseX - w / 2, screenW - w - 4));
        int y = mouseY - h - EDGE_PAD;

        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        UiTheme.drawCard(g, x, y, w, h);
        for (int i = 0; i < this.tooltipLines.length; ++i) {
            UiTheme.drawText(g, this.tooltipLines[i], x + 6, y + 6 + i * 12, i == 0 ? UiTheme.INK : UiTheme.GREY);
        }
        g.pose().popPose();
    }

    private int drawKeyHints(GuiGraphics g, int areaW, int screenH) {
        Options opts = Minecraft.getInstance().options;
        String wasd = Binds.formatKey(opts.keyUp)
                + Binds.formatKey(opts.keyLeft)
                + Binds.formatKey(opts.keyDown)
                + Binds.formatKey(opts.keyRight);
        HintKey[] hints = {
                new HintKey(I18n.get("mcsrts.key.lmb"), "squad"),
                new HintKey("Ctrl", "single"),
                new HintKey(I18n.get("mcsrts.key.rmb"), "order"),
                new HintKey(wasd, "pan"),
                new HintKey(I18n.get("mcsrts.key.wheel"), "zoom"),
                new HintKey(Binds.Bind.ROTATE_LEFT.label(), null),
                new HintKey(Binds.Bind.ROTATE_RIGHT.label(), "rotate"),
                new HintKey(Binds.Bind.CUT.label(), "cut"),
                new HintKey("1-9", "squads"),
                new HintKey(Binds.Bind.SELECT_ALL.label(), "all"),
                new HintKey(Binds.Bind.STOP.label(), "stop"),
                new HintKey(Binds.Bind.FOCUS.label(), "focus"),
                new HintKey(Binds.formatKey(RtsClient.TOGGLE_KEY), "exit")
        };

        List<List<HintKey>> lines = new ArrayList<>();
        List<HintKey> currentLine = new ArrayList<>();
        int currentW = 0;
        int maxLineW = 0;
        for (HintKey hk : hints) {
            int itemW = hintItemWidth(hk);
            if (!currentLine.isEmpty() && currentW + itemW > areaW - 16 - 12) {
                lines.add(currentLine);
                currentLine = new ArrayList<>();
                currentW = 0;
            }
            currentLine.add(hk);
            currentW += itemW;
            maxLineW = Math.max(maxLineW, currentW);
        }
        lines.add(currentLine);

        int boxW = maxLineW + 6;
        int boxH = lines.size() * 16 + 6;
        int boxX = (areaW - boxW) / 2;
        int boxY = screenH - EDGE_PAD - boxH;
        this.addPanel(g, boxX, boxY, boxW, boxH);

        int lineY = boxY + 4;
        for (List<HintKey> line : lines) {
            int cx = boxX + 6;
            for (HintKey hk : line) {
                cx += UiTheme.drawKeycap(g, hk.keyLabel, cx, lineY) + 3;
                if (hk.hintKey != null) {
                    String desc = I18n.get("mcsrts.hint." + hk.hintKey);
                    UiTheme.drawText(g, desc, cx, lineY + 3, UiTheme.INK);
                    cx += UiTheme.textWidth(desc) + 8;
                }
            }
            lineY += 16;
        }
        return boxY;
    }

    private static int hintItemWidth(HintKey hk) {
        int keyW = UiTheme.keycapWidth(hk.keyLabel) + 3;
        return hk.hintKey == null ? keyW : keyW + UiTheme.textWidth(I18n.get("mcsrts.hint." + hk.hintKey)) + 8;
    }

    private void drawUnitHoverCard(
            GuiGraphics g, UnitView unit, int screenW, int screenH, int mouseX, int mouseY) {
        String roleName = I18n.get("mcsrts.role." + unit.role().key);
        String title = unit.ally() ? roleName : I18n.get("mcsrts.hud.enemy_unit", roleName);
        String stats = I18n.get("mcsrts.hud.hp", (int) Math.ceil(unit.health()), (int) unit.maxHealth());
        String sub = unit.incapacitated()
                ? I18n.get("mcsrts.order.down")
                : (unit.ally() ? I18n.get("mcsrts.order." + unit.order().name().toLowerCase(Locale.ROOT)) : null);
        if (!unit.incapacitated() && unit.stance() != Stances.Stance.STAND) {
            String stanceStr = I18n.get("mcsrts.stance." + unit.stance().name().toLowerCase(Locale.ROOT));
            sub = sub == null ? stanceStr : sub + ", " + stanceStr.toLowerCase(Locale.ROOT);
        }
        if (unit.ammoPercent() == 0) {
            stats = stats + "  " + I18n.get("mcsrts.hud.dry");
        } else if (unit.ammoPercent() < 100) {
            stats = stats + "  " + I18n.get("mcsrts.hud.ammo", unit.ammoPercent());
        }

        int w = Math.max(UiTheme.textWidth(title), UiTheme.textWidth(stats));
        if (sub != null) {
            w = Math.max(w, UiTheme.textWidth(sub));
        }
        w += 12;
        int h = sub == null ? SQUAD_CARD_W : 43;
        int x = Math.min(mouseX + TOOL_HEIGHT, screenW - w - 4);
        int y = Math.min(mouseY + 10, screenH - h - 4);

        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        UiTheme.drawCard(g, x, y, w, h);
        UiTheme.drawText(g, title, x + 6, y + 6, UiTheme.INK);
        UiTheme.drawText(g, stats, x + 6, y + 19, UiTheme.GREY);
        if (sub != null) {
            UiTheme.drawText(g, sub, x + 6, y + 31, unit.incapacitated() ? UiTheme.HUD_WHEEL_FLAT : UiTheme.GREY);
        }
        g.pose().popPose();
    }

    private record BuildButton(FortType type, Binds.Bind bind, String[] icon) {
    }

    private record HitBox(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
        }
    }

    private record Clickable(HitBox box, Consumer<Boolean> onClick) {
    }

    private record HintKey(String keyLabel, String hintKey) {
    }
}
