package dev.mcsrts.client;

import dev.mcsrts.radio.RadioState;
import dev.mcsrts.radio.Radios;
import dev.mcsrts.radio.YouTubeLinks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

final class RadioScreen extends Screen {
    private static final int CARD_W = 236;
    private static final int CARD_H = 128;
    private static final int TOOLS_EXTRA_H = 40;

    private static final String[] PLAY_GLYPH = {
            "1......",
            "111....",
            "11111..",
            "1111111",
            "11111..",
            "111....",
            "1......"
    };
    private static final String[] PAUSE_GLYPH = {
            "11...11",
            "11...11",
            "11...11",
            "11...11",
            "11...11",
            "11...11",
            "11...11"
    };
    private static final String[] STOP_GLYPH = {
            "1111111",
            "1111111",
            "1111111",
            "1111111",
            "1111111",
            "1111111",
            "1111111"
    };
    private static final String[] CLOSE_GLYPH = {
            "1...1",
            ".1.1.",
            "..1..",
            ".1.1.",
            "1...1"
    };

    private final int entityId;
    private final List<ButtonHit> buttons = new ArrayList<>();
    private EditBox urlBox;
    private String errorText = "";
    private int cardX;
    private int cardY;

    RadioScreen(int entityId) {
        super(Component.translatable("mcsrts.radio.title"));
        this.entityId = entityId;
    }

    @Override
    protected void init() {
        UiTheme.reload();
        this.cardX = (this.width - CARD_W) / 2;
        this.cardY = (this.height - CARD_H - TOOLS_EXTRA_H) / 2;
        String savedText = this.urlBox == null ? "" : this.urlBox.getValue();
        this.urlBox = new EditBox(
                this.font,
                this.cardX + 12,
                this.cardY + 26,
                212,
                10,
                Component.translatable("mcsrts.radio.link"));
        this.urlBox.setBordered(false);
        this.urlBox.setMaxLength(300);
        this.urlBox.setTextColor(0xFFFFFF);
        this.urlBox.setValue(savedText);
        this.addRenderableWidget(this.urlBox);
        this.setInitialFocus(this.urlBox);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        this.urlBox.tick();
        Entity entity = this.entityId < 0 ? null : this.minecraft.level.getEntity(this.entityId);
        if (RadioClient.getState(this.entityId) == null
                || (this.entityId >= 0 && entity.distanceTo(this.minecraft.player) > 7.0F)) {
            this.onClose();
        }
    }

    private void submitLink() {
        String text = this.urlBox.getValue().isBlank()
                ? this.minecraft.keyboardHandler.getClipboard().trim()
                : this.urlBox.getValue().trim();
        String videoId = YouTubeLinks.extractVideoId(text);
        if (videoId == null) {
            this.errorText = RadioClient.tr("mcsrts.radio.bad_link");
            UiTheme.playSound("refuse", 1.0F);
        } else {
            this.errorText = "";
            RadioResolver.clearFailed(videoId);
            RadioClient.sendAction(this.entityId, Radios.Action.LINK, text, 0);
            this.urlBox.setValue("");
            UiTheme.playSound("confirm", 1.0F);
        }
    }

    private void drawButton(
            GuiGraphics g, int x, int y, int w, int h, int mx, int my, boolean enabled, Runnable onClick) {
        boolean hovered = enabled && mx >= x && mx < x + w && my >= y && my < y + h;
        UiTheme.fillRounded(g, x, y, w, h, UiTheme.EDGE);
        UiTheme.fillRounded(g, x + 1, y + 1, w - 2, h - 2, hovered ? UiTheme.TAB_OFF : UiTheme.CARD);
        if (enabled) {
            this.buttons.add(new ButtonHit(x, y, w, h, onClick));
        }
    }

    private void drawCenteredText(GuiGraphics g, String text, int x, int y, int w, int color) {
        UiTheme.drawText(g, text, x + (w - UiTheme.textWidth(text)) / 2, y, color);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        RadioState state = RadioClient.getState(this.entityId);
        if (state == null) {
            return;
        }
        this.buttons.clear();
        boolean needsTools = !RadioToolsDownloader.getTools().ready();
        g.fill(0, 0, this.width, this.height, 0x50000000);
        UiTheme.drawCard(g, this.cardX, this.cardY, CARD_W, needsTools ? CARD_H + TOOLS_EXTRA_H : CARD_H);
        UiTheme.drawText(g, RadioClient.tr("mcsrts.radio.title"), this.cardX + 8, this.cardY + 8, UiTheme.INK);

        this.drawButton(g, this.cardX + CARD_W - 21, this.cardY + 4, 15, 14, mouseX, mouseY, true, this::onClose);
        UiTheme.drawBitmap(g, CLOSE_GLYPH, this.cardX + CARD_W - 16, this.cardY + 9, UiTheme.GREY);

        UiTheme.fillRounded(g, this.cardX + 8, this.cardY + 22, 220, 16, UiTheme.LIP_D);
        super.render(g, mouseX, mouseY, partialTick);
        if (this.urlBox.getValue().isEmpty()) {
            UiTheme.drawText(g, RadioClient.tr("mcsrts.radio.link"), this.cardX + 18, this.cardY + 26, -7697782);
        }

        this.drawButton(g, this.cardX + 8, this.cardY + 42, 220, 16, mouseX, mouseY, true, this::submitLink);
        this.drawCenteredText(
                g,
                RadioClient.tr(this.urlBox.getValue().isBlank() ? "mcsrts.radio.paste_play" : "mcsrts.radio.play_link"),
                this.cardX + 8,
                this.cardY + 46,
                220,
                UiTheme.INK);

        if (!this.errorText.isEmpty()) {
            this.drawCenteredText(g, this.errorText, this.cardX, this.cardY + 61, CARD_W, UiTheme.HUD_WHEEL_RIM);
        } else {
            g.fill(this.cardX + 8, this.cardY + 64, this.cardX + CARD_W - 8, this.cardY + 65, UiTheme.RULE);
        }

        RadioClient.renderStatusBlock(g, state, this.cardX + 8, this.cardY + 72, 220);

        int barY = this.cardY + 104;
        boolean hasTrack = !state.videoId().isEmpty();
        boolean activePlay = RadioClient.isActivePlay(state);
        this.drawButton(
                g, this.cardX + 8, barY, 22, 18, mouseX, mouseY, hasTrack, () -> RadioClient.togglePlay(this.entityId));
        UiTheme.drawBitmap(g, activePlay ? PAUSE_GLYPH : PLAY_GLYPH, this.cardX + 16, barY + 6, hasTrack ? UiTheme.INK : UiTheme.PALE);

        this.drawButton(g, this.cardX + 33, barY, 22, 18, mouseX, mouseY, hasTrack, () -> {
            RadioClient.sendAction(this.entityId, Radios.Action.STOP, "", 0);
            UiTheme.playSound("back", 1.0F);
        });
        UiTheme.drawBitmap(g, STOP_GLYPH, this.cardX + 41, barY + 6, hasTrack ? UiTheme.INK : UiTheme.PALE);

        String repeatLabel = RadioClient.tr("mcsrts.radio.repeat");
        int repeatW = UiTheme.textWidth(repeatLabel) + 14;
        this.drawButton(g, this.cardX + 60, barY, repeatW, 18, mouseX, mouseY, true, () -> {
            RadioClient.sendAction(this.entityId, Radios.Action.LOOP, "", state.loop() ? 0 : 1);
            UiTheme.playSound("select_row", 1.0F);
        });
        if (state.loop()) {
            UiTheme.fillRounded(g, this.cardX + 62, barY + 2, repeatW - 4, 14, UiTheme.withAlpha(UiTheme.GREEN_ACCENT, 144));
        }
        this.drawCenteredText(g, repeatLabel, this.cardX + 60, barY + 5, repeatW, UiTheme.INK);

        int rightX = this.cardX + CARD_W - 8;
        this.drawButton(g, rightX - 70, barY, 18, 18, mouseX, mouseY, state.volume() > 0, () -> this.adjustVolume(state, -10));
        this.drawCenteredText(g, "-", rightX - 70, barY + 5, 18, UiTheme.INK);
        this.drawCenteredText(g, state.volume() + "%", rightX - 52, barY + 5, 34, UiTheme.GREY);
        this.drawButton(g, rightX - 18, barY, 18, 18, mouseX, mouseY, state.volume() < 100, () -> this.adjustVolume(state, 10));
        this.drawCenteredText(g, "+", rightX - 18, barY + 5, 18, UiTheme.INK);

        if (needsTools) {
            this.renderToolsInstaller(g, mouseX, mouseY);
        }
        if (UiTheme.hasCursors()) {
            UiTheme.drawCursor(g, "arrow", mouseX, mouseY);
        }
    }

    private void renderToolsInstaller(GuiGraphics g, int mouseX, int mouseY) {
        int sectionY = this.cardY + CARD_H;
        g.fill(this.cardX + 8, sectionY - 1, this.cardX + CARD_W - 8, sectionY, UiTheme.RULE);
        float progress = RadioToolsDownloader.progress();
        String err = RadioToolsDownloader.error();
        if (!RadioToolsDownloader.isWindows()) {
            this.drawCenteredText(g, RadioClient.tr("mcsrts.radio.manual"), this.cardX, sectionY + 10, CARD_W, UiTheme.HUD_WHEEL_RIM);
            return;
        }
        boolean showError = err != null && progress < 0.0F;
        UiTheme.drawTextElided(
                g,
                showError ? err : RadioClient.tr("mcsrts.radio.programs"),
                this.cardX + 8,
                sectionY + 6,
                220,
                showError ? UiTheme.HUD_WHEEL_RIM : UiTheme.GREY);
        if (progress >= 0.0F) {
            g.fill(this.cardX + 8, sectionY + 18, this.cardX + CARD_W - 8, sectionY + 32, UiTheme.RULE);
            g.fill(
                    this.cardX + 8,
                    sectionY + 18,
                    this.cardX + 8 + Math.round(220.0F * progress),
                    sectionY + 32,
                    UiTheme.withAlpha(UiTheme.GREEN_ACCENT, 144));
            this.drawCenteredText(
                    g,
                    RadioClient.tr("mcsrts.radio.downloading", Math.round(progress * 100.0F)),
                    this.cardX + 8,
                    sectionY + 21,
                    220,
                    UiTheme.INK);
        } else {
            this.drawButton(g, this.cardX + 8, sectionY + 18, 220, 16, mouseX, mouseY, true, () -> {
                RadioToolsDownloader.startDownload();
                UiTheme.playSound("confirm", 1.0F);
            });
            this.drawCenteredText(
                    g,
                    RadioClient.tr("mcsrts.radio.download", RadioToolsDownloader.estimatedDownloadMb()),
                    this.cardX + 8,
                    sectionY + 22,
                    220,
                    UiTheme.INK);
        }
    }

    private void adjustVolume(RadioState state, int delta) {
        RadioClient.sendAction(this.entityId, Radios.Action.VOLUME, "", Math.max(0, Math.min(100, state.volume() + delta)));
        UiTheme.playSound("click", 1.2F);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (ButtonHit hit : this.buttons) {
                if (mouseX >= hit.x && mouseX < hit.x + hit.w && mouseY >= hit.y && mouseY < hit.y + hit.h) {
                    hit.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            this.submitLink();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private record ButtonHit(int x, int y, int w, int h, Runnable action) {
    }
}
