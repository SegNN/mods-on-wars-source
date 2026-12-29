package dev.mcsrts.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mcsrts.ArmorLevel;
import dev.mcsrts.SquadType;
import dev.mcsrts.net.RtsNetwork;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.settings.KeyModifier;

final class RtsSettingsScreen extends Screen {
    private static final int CARD_W = 274;
    private static final int ROW_H = 14;
    private static final int TABS_H = 20;
    private static final int FOOTER_H = 18;

    private static Tab currentTab = Tab.LOOK;
    private static SquadType spawnSquadType = SquadType.RIFLE;

    private final Screen parentScreen;
    private final List<ButtonHit> buttons = new ArrayList<>();
    private final List<KeyRow> keyRows = new ArrayList<>();
    private int mouseX;
    private int mouseY;
    private String hoveredHint;
    private int scrollOffset;
    private int visibleKeyRows = 10;
    private KeyMapping capturingKey;
    private KeyMapping hoveredKey;
    private boolean confirmClear;

    RtsSettingsScreen(Screen parentScreen) {
        super(Component.translatable("mcsrts.settings.title"));
        this.parentScreen = parentScreen;
        UiTheme.reload();
    }

    @Override
    protected void init() {
        this.keyRows.clear();
        this.keyRows.add(new KeyRow(I18n.get("mcsrts.keys.general"), null));
        this.addKeyRow(RtsClient.TOGGLE_KEY);
        this.addKeyRow(RadioClient.PLAY_KEY);

        for (Binds.Group group : Binds.Group.values()) {
            this.keyRows.add(new KeyRow(I18n.get("mcsrts.keys." + group.name().toLowerCase(Locale.ROOT)), null));
            for (Binds.Bind bind : Binds.Bind.values()) {
                if (bind.group == group) {
                    this.addKeyRow(bind.key);
                }
            }
        }

        this.visibleKeyRows = Math.max(5, Math.min(12, (this.height - 90) / ROW_H));
        this.scrollOffset = Math.max(0, Math.min(this.scrollOffset, this.keyRows.size() - this.visibleKeyRows));
    }

    private void addKeyRow(KeyMapping mapping) {
        this.keyRows.add(new KeyRow(I18n.get(mapping.getName()), mapping));
    }

    @Override
    public boolean isPauseScreen() {
        return this.parentScreen instanceof PauseScreen;
    }

    @Override
    public void onClose() {
        ClientConfig.save();
        this.minecraft.setScreen(this.parentScreen);
        UiTheme.playSound("card_close", 1.0F);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.buttons.clear();
        this.hoveredHint = null;
        this.hoveredKey = null;

        g.fill(0, 0, this.width, this.height, 0x66000000);
        int bodyH = switch (currentTab) {
            case LOOK -> 124;
            case PVE -> 207;
            case KEYS -> this.visibleKeyRows * ROW_H;
        };
        int cardH = TABS_H + bodyH + FOOTER_H;
        int cardX = (this.width - CARD_W) / 2;
        int cardY = Math.max(2, (this.height - cardH) / 2);

        UiTheme.drawCard(g, cardX, cardY, CARD_W, cardH);
        this.drawTabs(g, cardX, cardY);

        int contentY = cardY + TABS_H;
        switch (currentTab) {
            case LOOK -> this.drawLookTab(g, cardX, contentY);
            case PVE -> this.drawPveTab(g, cardX, contentY);
            case KEYS -> this.drawKeysTab(g, cardX, contentY);
        }
        this.drawFooter(g, cardX, cardY + cardH - FOOTER_H);
    }

    private void drawTabs(GuiGraphics g, int cardX, int cardY) {
        int tx = cardX + 4;
        for (Tab tab : Tab.values()) {
            String label = I18n.get("mcsrts.settings.tab." + tab.name().toLowerCase(Locale.ROOT));
            Rect box = new Rect(tx, cardY + 3, UiTheme.textWidth(label) + 10, 13);
            boolean active = tab == currentTab;
            if (active) {
                UiTheme.fillRounded(g, box.x, box.y, box.w, box.h, UiTheme.INK);
            } else if (box.contains(this.mouseX, this.mouseY)) {
                UiTheme.fillRounded(g, box.x, box.y, box.w, box.h, UiTheme.TAB_OFF);
            }
            UiTheme.drawText(g, label, tx + 5, cardY + 6, active ? UiTheme.CARD : UiTheme.GREY);
            this.buttons.add(new ButtonHit(box, () -> {
                currentTab = tab;
                this.capturingKey = null;
                this.confirmClear = false;
                UiTheme.playSound("select_row", 1.0F);
            }));
            tx += box.w + 2;
        }
        g.fill(cardX + 4, cardY + 17, cardX + CARD_W - 4, cardY + 18, UiTheme.RULE);
    }

    private void drawLookTab(GuiGraphics g, int cardX, int y) {
        ClientConfig.Data cfg = ClientConfig.get();
        y = this.drawSegmented(
                g,
                cardX,
                y,
                I18n.get("mcsrts.settings.particles"),
                "mcsrts.settings.particles.hint",
                ClientConfig.ParticleDensity.values().length,
                cfg.particles.ordinal(),
                i -> I18n.get("mcsrts.settings.particles." + ClientConfig.ParticleDensity.values()[i].name().toLowerCase(Locale.ROOT)),
                i -> cfg.particles = ClientConfig.ParticleDensity.values()[i]);
        y = this.drawToggle(g, cardX, y, "edge", cfg.edgeLight, () -> cfg.edgeLight = !cfg.edgeLight);
        y = this.drawToggle(g, cardX, y, "lamps", cfg.lamps, () -> cfg.lamps = !cfg.lamps);
        y = this.drawToggle(g, cardX, y, "bubbles", cfg.bubbles, () -> cfg.bubbles = !cfg.bubbles);
        y = this.drawToggle(g, cardX, y, "hints", cfg.hints, () -> cfg.hints = !cfg.hints);
        this.drawSegmented(
                g,
                cardX,
                y + 4,
                I18n.get("mcsrts.settings.camera"),
                "mcsrts.settings.camera.hint",
                ClientConfig.CameraSpeed.values().length,
                cfg.camera.ordinal(),
                i -> I18n.get("mcsrts.settings.camera." + ClientConfig.CameraSpeed.values()[i].name().toLowerCase(Locale.ROOT)),
                i -> cfg.camera = ClientConfig.CameraSpeed.values()[i]);
    }

    private void drawPveTab(GuiGraphics g, int cardX, int y) {
        ClientConfig.Data cfg = ClientConfig.get();
        boolean isOp = this.minecraft.player != null && this.minecraft.player.hasPermissions(2);
        RtsNetwork.PveStatePacket pve = RtsNetwork.pveState;
        String statusLine = pve.active()
                ? I18n.get("mcsrts.settings.pve.running", pve.blueScore(), pve.redScore(), pve.targetScore())
                : I18n.get("mcsrts.settings.pve.idle");
        UiTheme.drawText(g, statusLine, cardX + 8, y + 3, UiTheme.GREY);
        y += ROW_H;

        y = this.drawSegmented(
                g,
                cardX,
                y,
                I18n.get("mcsrts.settings.pve.squads"),
                "mcsrts.settings.pve.squads.hint",
                4,
                cfg.pveSquads - 1,
                i -> Integer.toString(i + 1),
                i -> cfg.pveSquads = i + 1);

        Rect scoreRow = new Rect(cardX + 3, y, 268, ROW_H);
        if (scoreRow.contains(this.mouseX, this.mouseY)) {
            UiTheme.fillRounded(g, scoreRow.x, scoreRow.y, scoreRow.w, scoreRow.h, UiTheme.TAB_OFF);
            this.hoveredHint = I18n.get("mcsrts.settings.pve.score.hint");
        }
        UiTheme.drawText(g, I18n.get("mcsrts.settings.pve.score"), cardX + 8, y + 3, UiTheme.INK);
        this.drawScoreStepButton(g, new Rect(cardX + CARD_W - 22, y, ROW_H, ROW_H), "+", 1);
        String scoreText = Integer.toString(cfg.pveScore);
        UiTheme.drawText(g, scoreText, cardX + CARD_W - 22 - 4 - 22 - UiTheme.textWidth(scoreText) / 2, y + 3, UiTheme.INK);
        this.drawScoreStepButton(g, new Rect(cardX + CARD_W - 22 - 52, y, ROW_H, ROW_H), "-", -1);
        y += ROW_H;

        y = this.drawToggle(g, cardX, y, "pve.fortify", cfg.pveFortify, () -> cfg.pveFortify = !cfg.pveFortify);
        y = this.drawToggle(g, cardX, y, "pve.ammo", cfg.ammoLimit, () -> cfg.ammoLimit = !cfg.ammoLimit);
        y = this.drawCycleRow(
                g,
                cardX,
                y,
                "pve.armor.ally",
                I18n.get("mcsrts.armor." + cfg.armourAlly.key),
                () -> cfg.armourAlly = ArmorLevel.values()[(cfg.armourAlly.ordinal() + 1) % ArmorLevel.values().length]);
        y = this.drawCycleRow(
                g,
                cardX,
                y,
                "pve.armor.enemy",
                I18n.get("mcsrts.armor." + cfg.armourEnemy.key),
                () -> cfg.armourEnemy = ArmorLevel.values()[(cfg.armourEnemy.ordinal() + 1) % ArmorLevel.values().length]);

        y = this.drawActionButton(
                g,
                cardX + 6,
                y + 2,
                262,
                I18n.get(pve.active() ? "mcsrts.settings.pve.restart" : "mcsrts.settings.pve.start"),
                true,
                isOp,
                "mcsrts.settings.pve.start.hint",
                () -> this.sendCommand("rts pve start " + cfg.pveSquads + " " + cfg.pveScore + " " + cfg.pveFortify));

        String quickTitle = I18n.get("mcsrts.settings.pve.quick");
        UiTheme.drawText(g, quickTitle, cardX + 8, y + 3, UiTheme.GREY);
        int ruleX = cardX + ROW_H + UiTheme.textWidth(quickTitle);
        g.fill(ruleX, y + 6, cardX + CARD_W - 8, y + 7, UiTheme.RULE);
        y += ROW_H;

        y = this.drawCycleRow(
                g,
                cardX,
                y,
                "pve.type",
                I18n.get("mcsrts.squad." + spawnSquadType.key),
                () -> spawnSquadType = SquadType.values()[(spawnSquadType.ordinal() + 1) % SquadType.values().length]) + 2;

        int halfW = 129;
        this.drawActionButton(
                g,
                cardX + 6,
                y,
                halfW,
                I18n.get("mcsrts.settings.pve.ally"),
                false,
                isOp,
                "mcsrts.settings.pve.spawn.hint",
                () -> this.sendCommand("rts spawn ally " + spawnSquadType.key));
        y = this.drawActionButton(
                g,
                cardX + 9 + halfW,
                y,
                halfW,
                I18n.get("mcsrts.settings.pve.enemy"),
                false,
                isOp,
                "mcsrts.settings.pve.spawn.hint",
                () -> this.sendCommand("rts spawn enemy " + spawnSquadType.key));

        this.drawActionButton(
                g,
                cardX + 6,
                y,
                halfW,
                I18n.get("mcsrts.settings.pve.stop"),
                false,
                isOp && pve.active(),
                "mcsrts.settings.pve.stop.hint",
                () -> this.sendCommand("rts pve stop"));
        this.drawActionButton(
                g,
                cardX + 9 + halfW,
                y,
                halfW,
                I18n.get(this.confirmClear ? "mcsrts.settings.pve.sure" : "mcsrts.settings.pve.clear"),
                this.confirmClear,
                isOp,
                "mcsrts.settings.pve.clear.hint",
                () -> {
                    if (this.confirmClear) {
                        this.sendCommand("rts clear");
                    } else {
                        this.confirmClear = true;
                        UiTheme.playSound("click", 0.8F);
                    }
                });

        if (!isOp) {
            this.hoveredHint = I18n.get("mcsrts.hud.no_permission");
        }
    }

    private void sendCommand(String command) {
        ClientConfig.save();
        if (command.startsWith("rts spawn") || command.startsWith("rts pve start")) {
            ClientConfig.Data cfg = ClientConfig.get();
            this.minecraft.player.connection.sendCommand("rts armor " + cfg.armourAlly.key + " " + cfg.armourEnemy.key);
            this.minecraft.player.connection.sendCommand("rts ammo " + (cfg.ammoLimit ? "on" : "off"));
        }
        this.minecraft.player.connection.sendCommand(command);
        this.minecraft.setScreen(this.parentScreen instanceof RtsScreen ? this.parentScreen : null);
        UiTheme.playSound("confirm", 1.0F);
    }

    private void drawKeysTab(GuiGraphics g, int cardX, int y) {
        for (int i = 0; i < this.visibleKeyRows && this.scrollOffset + i < this.keyRows.size(); ++i) {
            KeyRow row = this.keyRows.get(this.scrollOffset + i);
            int rowY = y + i * ROW_H;
            if (row.mapping == null) {
                UiTheme.drawText(g, row.label, cardX + 8, rowY + 3, UiTheme.GREY);
                g.fill(cardX + ROW_H + UiTheme.textWidth(row.label), rowY + 6, cardX + CARD_W - 12, rowY + 7, UiTheme.RULE);
                continue;
            }

            Rect rowBox = new Rect(cardX + 3, rowY, 262, ROW_H);
            boolean capturing = this.capturingKey == row.mapping;
            boolean highlight = capturing || (this.capturingKey == null && rowBox.contains(this.mouseX, this.mouseY));
            if (highlight) {
                UiTheme.fillRounded(g, rowBox.x, rowBox.y, rowBox.w, rowBox.h, UiTheme.INK);
                this.hoveredKey = row.mapping;
            }

            UiTheme.drawTextElided(
                    g, row.label, cardX + 8, rowY + 3, 184, highlight ? UiTheme.CARD : UiTheme.INK);
            String keyLabel = capturing ? "..." : Binds.formatKey(row.mapping);
            int capW = UiTheme.keycapWidth(keyLabel);
            int capX = cardX + CARD_W - 12 - capW;
            if (highlight) {
                UiTheme.fillRounded(g, capX, rowY + 1, capW, 12, UiTheme.CARD);
                UiTheme.drawText(g, keyLabel, capX + (capW - UiTheme.textWidth(keyLabel)) / 2, rowY + 3, UiTheme.INK);
            } else {
                UiTheme.drawKeycap(g, keyLabel, capX, rowY + 1);
            }

            this.buttons.add(new ButtonHit(rowBox, () -> {
                this.capturingKey = row.mapping;
                UiTheme.playSound("select_row", 1.0F);
            }));
        }

        if (this.keyRows.size() > this.visibleKeyRows) {
            int trackH = this.visibleKeyRows * ROW_H;
            int thumbH = Math.max(10, trackH * this.visibleKeyRows / this.keyRows.size());
            int thumbY = y + (trackH - thumbH) * this.scrollOffset / (this.keyRows.size() - this.visibleKeyRows);
            g.fill(cardX + CARD_W - 6, y, cardX + CARD_W - 5, y + trackH, UiTheme.RULE);
            g.fill(cardX + CARD_W - 7, thumbY, cardX + CARD_W - 4, thumbY + thumbH, UiTheme.INK);
        }
    }

    private void drawFooter(GuiGraphics g, int cardX, int y) {
        if (currentTab != Tab.KEYS) {
            if (this.hoveredHint != null) {
                UiTheme.drawTextElided(g, this.hoveredHint, cardX + 8, y + 5, 258, UiTheme.GREY);
            }
            return;
        }
        if (this.capturingKey != null) {
            UiTheme.drawTextElided(g, I18n.get("mcsrts.keys.listening"), cardX + 8, y + 5, 258, UiTheme.GREY);
            return;
        }
        int cx = cardX + 8;
        cx += UiTheme.drawKeycap(g, "R", cx, y + 2) + 4;
        String resetLabel = I18n.get("mcsrts.keys.reset");
        UiTheme.drawText(g, resetLabel, cx, y + 5, UiTheme.INK);
        cx += UiTheme.textWidth(resetLabel) + 10;
        cx += UiTheme.drawKeycap(g, "Del", cx, y + 2) + 4;
        UiTheme.drawText(g, I18n.get("mcsrts.keys.unbind"), cx, y + 5, UiTheme.INK);
    }

    private int drawSegmented(
            GuiGraphics g,
            int cardX,
            int y,
            String title,
            String hintKey,
            int count,
            int selectedIndex,
            IntFunction<String> labelFn,
            IntConsumer selectFn) {
        UiTheme.drawText(g, title, cardX + 8, y + 3, UiTheme.INK);
        int optW = (262 - (count - 1) * 4) / count;
        for (int i = 0; i < count; ++i) {
            Rect box = new Rect(cardX + 6 + i * (optW + 4), y + 13, optW, 15);
            boolean selected = i == selectedIndex;
            boolean hovered = box.contains(this.mouseX, this.mouseY);
            if (hovered) {
                this.hoveredHint = I18n.get(hintKey);
            }
            UiTheme.fillRounded(
                    g, box.x, box.y, box.w, box.h, selected ? UiTheme.INK : (hovered ? UiTheme.PALE : UiTheme.TAB_OFF));
            String label = labelFn.apply(i);
            UiTheme.drawText(
                    g,
                    label,
                    box.x + (optW - UiTheme.textWidth(label)) / 2,
                    box.y + 4,
                    selected ? UiTheme.CARD : UiTheme.GREY);
            int idx = i;
            this.buttons.add(new ButtonHit(box, () -> {
                selectFn.accept(idx);
                UiTheme.playSound("click", 1.0F);
            }));
        }
        return y + 32;
    }

    private int drawCycleRow(GuiGraphics g, int cardX, int y, String key, String valueLabel, Runnable onClick) {
        Rect row = new Rect(cardX + 3, y, 268, ROW_H);
        if (row.contains(this.mouseX, this.mouseY)) {
            UiTheme.fillRounded(g, row.x, row.y, row.w, row.h, UiTheme.TAB_OFF);
            this.hoveredHint = I18n.get("mcsrts.settings." + key + ".hint");
        }
        UiTheme.drawText(g, I18n.get("mcsrts.settings." + key), cardX + 8, y + 3, UiTheme.INK);
        String rightText = valueLabel + " >";
        UiTheme.drawText(g, rightText, cardX + CARD_W - 8 - UiTheme.textWidth(rightText), y + 3, UiTheme.GREY);
        this.buttons.add(new ButtonHit(row, () -> {
            onClick.run();
            UiTheme.playSound("click", 1.0F);
        }));
        return y + ROW_H;
    }

    private int drawToggle(GuiGraphics g, int cardX, int y, String key, boolean enabled, Runnable onToggle) {
        Rect row = new Rect(cardX + 3, y, 268, ROW_H);
        if (row.contains(this.mouseX, this.mouseY)) {
            UiTheme.fillRounded(g, row.x, row.y, row.w, row.h, UiTheme.TAB_OFF);
            this.hoveredHint = I18n.get("mcsrts.settings." + key + ".hint");
        }
        UiTheme.drawText(g, I18n.get("mcsrts.settings." + key), cardX + 8, y + 3, UiTheme.INK);
        int boxX = cardX + CARD_W - 16;
        g.fill(boxX + 1, y + 3, boxX + 7, y + 11, UiTheme.INK);
        g.fill(boxX, y + 4, boxX + 8, y + 10, UiTheme.INK);
        g.fill(boxX + 1, y + 4, boxX + 7, y + 10, UiTheme.CARD);
        if (enabled) {
            g.fill(boxX + 2, y + 5, boxX + 6, y + 9, UiTheme.INK);
        }
        this.buttons.add(new ButtonHit(row, () -> {
            onToggle.run();
            UiTheme.playSound("click", enabled ? 0.9F : 1.1F);
        }));
        return y + ROW_H;
    }

    private void drawScoreStepButton(GuiGraphics g, Rect box, String label, int dir) {
        UiTheme.fillRounded(
                g, box.x, box.y, box.w, box.h, box.contains(this.mouseX, this.mouseY) ? UiTheme.PALE : UiTheme.TAB_OFF);
        UiTheme.drawText(g, label, box.x + (box.w - UiTheme.textWidth(label) + 1) / 2, box.y + 3, UiTheme.INK);
        this.buttons.add(new ButtonHit(box, () -> {
            this.stepScore(dir);
            UiTheme.playSound("click", dir > 0 ? 1.1F : 0.9F);
        }));
    }

    private void stepScore(int dir) {
        ClientConfig.Data cfg = ClientConfig.get();
        int[] presets = ClientConfig.SCORE_PRESETS;
        if (dir > 0) {
            for (int v : presets) {
                if (v > cfg.pveScore) {
                    cfg.pveScore = v;
                    return;
                }
            }
        } else {
            for (int i = presets.length - 1; i >= 0; --i) {
                if (presets[i] < cfg.pveScore) {
                    cfg.pveScore = presets[i];
                    return;
                }
            }
        }
    }

    private int drawActionButton(
            GuiGraphics g,
            int x,
            int y,
            int w,
            String label,
            boolean primary,
            boolean enabled,
            String hintKey,
            Runnable action) {
        Rect box = new Rect(x, y, w, 15);
        boolean hovered = box.contains(this.mouseX, this.mouseY);
        if (hovered) {
            this.hoveredHint = I18n.get(hintKey);
        }
        int bg = !enabled ? UiTheme.SPENT : (primary ? UiTheme.INK : (hovered ? UiTheme.PALE : UiTheme.TAB_OFF));
        UiTheme.fillRounded(g, x, y, w, box.h, bg);
        if (primary && enabled && hovered) {
            UiTheme.fillRounded(g, x + 1, y + 1, w - 2, box.h - 2, UiTheme.LIP_D);
        }
        int fg = !enabled ? UiTheme.PALE : (primary ? UiTheme.CARD : UiTheme.INK);
        UiTheme.drawText(g, label, x + (w - UiTheme.textWidth(label)) / 2, y + 4, fg);
        if (enabled) {
            this.buttons.add(new ButtonHit(box, action));
        }
        return y + 17;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return true;
        }
        for (ButtonHit hit : this.buttons) {
            if (hit.box.contains(mouseX, mouseY)) {
                hit.action.run();
                ClientConfig.save();
                return true;
            }
        }
        this.capturingKey = null;
        this.confirmClear = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (currentTab == Tab.KEYS) {
            this.scrollOffset = Math.max(
                    0, Math.min(this.keyRows.size() - this.visibleKeyRows, this.scrollOffset - (int) Math.signum(delta) * 2));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.capturingKey != null) {
            if (keyCode == 256) {
                this.capturingKey = null;
                UiTheme.playSound("back", 1.0F);
                return true;
            }
            if (keyCode >= 340 && keyCode <= 347) {
                return true;
            }
            this.applyBinding(this.capturingKey, KeyModifier.getActiveModifier(), InputConstants.getKey(keyCode, scanCode));
            this.capturingKey = null;
            UiTheme.playSound("confirm", 1.0F);
            return true;
        }

        if (currentTab == Tab.KEYS && this.hoveredKey != null) {
            if (keyCode == 'R') {
                this.applyBinding(this.hoveredKey, this.hoveredKey.getDefaultKeyModifier(), this.hoveredKey.getDefaultKey());
                UiTheme.playSound("click", 1.0F);
                return true;
            }
            if (keyCode == 261) {
                this.applyBinding(this.hoveredKey, KeyModifier.NONE, InputConstants.UNKNOWN);
                UiTheme.playSound("back", 1.0F);
                return true;
            }
        }

        if (keyCode == 256 || this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return true;
    }

    private void applyBinding(KeyMapping mapping, KeyModifier modifier, InputConstants.Key key) {
        mapping.setKeyModifierAndCode(modifier, key);
        KeyMapping.resetMapping();
        this.minecraft.options.save();
    }

    private enum Tab {
        LOOK,
        PVE,
        KEYS
    }

    private record Rect(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
        }
    }

    private record ButtonHit(Rect box, Runnable action) {
    }

    private record KeyRow(String label, KeyMapping mapping) {
    }
}
