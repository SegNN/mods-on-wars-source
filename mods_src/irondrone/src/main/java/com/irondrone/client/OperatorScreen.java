package com.irondrone.client;

import com.irondrone.entity.DroneOperatorEntity;
import com.irondrone.entity.FireRules;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.network.OperatorPayload;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;

public class OperatorScreen extends Screen {
    private static final int MIN_W = 200;
    private static final int HEAD = 21;
    private static final int PAD = 8;
    private static final int BAR_H = 15;
    private static final int UNDER = 12;
    private static final int TILE_H = 22;
    private static final int GAP = 4;
    private static final Strela10Entity.Mode[] MODES = new Strela10Entity.Mode[]{Strela10Entity.Mode.HOSTILE, Strela10Entity.Mode.ALL, Strela10Entity.Mode.OFF};
    private static final String[] STRIKE = new String[]{
        "......#......", ".....###.....", "....#####....", "...#######...", "..#########..", ".###########.", "#############", "##.........##"
    };
    private static final String[] JET = new String[]{
        "......#......", ".....###.....", "....#####....", "...#######...", "..#########..", ".#####.#####.", "......#......", "......#......"
    };
    private static final String[] CRUISE = new String[]{
        "......#......", ".....###.....", ".....###.....", "..#########..", ".....###.....", ".....###.....", "....#####....", ".....#.#....."
    };
    private static final String[] RECON = new String[]{
        "......#......", ".....###.....", "#############", "#############", ".....###.....", ".....###.....", "....#.#.#....", "...#..#..#..."
    };
    private static final String[] AIR = new String[]{
        "......#......", "......#......", ".....###.....", "....#####....", "..#########..", "#####.#.#####", ".....###.....", "...#######..."
    };
    private static final String[] MOBS = new String[]{
        "..########...", "..########...", "..#..##..#...", "..#..##..#...", "..###..###...", "..##....##...", "..##....##...", "..##.##.##..."
    };
    private final DroneOperatorEntity man;
    private int w;
    private int left;
    private int top;
    private int h;
    private int modeY;
    private int kindsY;
    private int tiles;

    public OperatorScreen(DroneOperatorEntity man) {
        super(man.getDisplayName());
        this.man = man;
    }

    private Component weapon() {
        return Component.translatable(this.man.launches());
    }

    private Component bold() {
        return this.title.copy().withStyle(st -> st.withBold(true));
    }

    protected void init() {
        FireRules.Category[] kinds = this.man.kinds();
        this.tiles = kinds.length + (this.man.mobsOffered() ? 1 : 0);
        int rows = (this.tiles + 2) / 2;
        this.w = Math.max(200, 16 + this.font.width(this.bold()) + 10 + (int)Math.ceil(Ui.smallWidth(this.font, this.weapon())));
        this.w = this.w + (this.w & 1);
        this.h = 76 + rows * 22 + (rows - 1) * 4 + 8;
        this.left = (this.width - this.w) / 2;
        this.top = (this.height - this.h) / 2;
        this.modeY = this.top + 21 + 8;
        int inner = this.w - 16;

        for (int i = 0; i < MODES.length; i++) {
            int a = this.left + 8 + Math.round((float)(inner * i) / MODES.length);
            int b = this.left + 8 + Math.round((float)(inner * (i + 1)) / MODES.length);
            this.addRenderableWidget(new OperatorScreen.Seg(a, this.modeY + 12, b - a, 15, MODES[i]));
        }

        this.kindsY = this.modeY + 12 + 15 + 8;
        int tw = (inner - 4) / 2;

        for (int i = 0; i <= this.tiles; i++) {
            int x = this.left + 8 + i % 2 * (inner - tw);
            int y = this.kindsY + 12 + i / 2 * 26;
            if (i == this.tiles) {
                this.addRenderableWidget(new OperatorScreen.AllTile(x, y, tw, 22));
            } else if (i < kinds.length) {
                FireRules.Category kind = kinds[i];
                this.addRenderableWidget(
                    new OperatorScreen.Tile(
                        x,
                        y,
                        tw,
                        22,
                        Component.translatable("screen.irondrone.console.category_short." + kind.name().toLowerCase(Locale.ROOT)),
                        1 << kind.ordinal(),
                        icon(kind)
                    )
                );
            } else {
                this.addRenderableWidget(new OperatorScreen.Tile(x, y, tw, 22, Component.translatable("screen.irondrone.operator.mobs_short"), 128, MOBS));
            }
        }
    }

    private static String[] icon(FireRules.Category kind) {
        return switch (kind) {
            case STRIKE -> STRIKE;
            case JET -> JET;
            case CRUISE -> CRUISE;
            case RECON -> RECON;
            case AIR -> AIR;
        };
    }

    private void send(int mode, int targets) {
        PacketDistributor.sendToServer(new OperatorPayload(this.man.getId(), (byte)mode, (byte)targets), new CustomPacketPayload[0]);
    }

    public void tick() {
        if (this.man.isRemoved()
            || !this.man.isAlive()
            || this.minecraft == null
            || this.minecraft.player == null
            || this.minecraft.player.distanceToSqr(this.man) > 64.0) {
            this.onClose();
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        this.pane(g);
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.bar(g);
    }

    private void pane(GuiGraphics g) {
        Ui.pane(g, this.left, this.top, this.left + this.w, this.top + this.h);
        Ui.paneHead(g, this.left, this.top, this.left + this.w, 21);
        g.drawString(this.font, this.bold(), this.left + 8, this.top + 7, -1, false);
        Component weapon = this.weapon();
        Ui.small(g, this.font, weapon, this.left + this.w - 8 - Ui.smallWidth(this.font, weapon), this.top + 8, -6381922);
        Ui.section(g, this.font, this.left + 8, this.modeY, this.w - 16, 1, Component.translatable(this.man.modeKey()), null);
        Component count = Component.translatable(
            "screen.irondrone.operator.count", new Object[]{Integer.bitCount(this.man.targets()), Integer.bitCount(this.man.everyKind())}
        );
        Ui.section(g, this.font, this.left + 8, this.kindsY, this.w - 16, 2, Component.translatable("screen.irondrone.operator.targets"), count);
    }

    private void bar(GuiGraphics g) {
        int y = this.modeY + 12;
        int inner = this.w - 16;

        for (int i = 1; i < MODES.length; i++) {
            if (this.man.mode() != MODES[i - 1] && this.man.mode() != MODES[i]) {
                int x = this.left + 8 + Math.round((float)(inner * i) / MODES.length);
                Ui.rect(g, x, y, x + 0.5F, y + 15, -11579569, 0);
            }
        }

        Ui.rect(g, this.left + 8, y, this.left + this.w - 8, y + 15, 0, -11579569);
    }

    private static void dashed(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        for (int x = x0; x < x1; x += 2) {
            Ui.rect(g, x, y0, x + 1, y0 + 0.5F, color, 0);
            Ui.rect(g, x, y1 - 0.5F, x + 1, y1, color, 0);
        }

        for (int y = y0 + 2; y < y1 - 1; y += 2) {
            Ui.rect(g, x0, y, x0 + 0.5F, y + 1, color, 0);
            Ui.rect(g, x1 - 0.5F, y, x1, y + 1, color, 0);
        }
    }

    private final class AllTile extends AbstractButton {
        AllTile(int x, int y, int w, int h) {
            super(x, y, w, h, Component.empty());
        }

        private boolean all() {
            return OperatorScreen.this.man.targets() == OperatorScreen.this.man.everyKind();
        }

        public void onPress() {
            OperatorScreen.this.send(OperatorScreen.this.man.mode().ordinal(), this.all() ? 0 : OperatorScreen.this.man.everyKind());
        }

        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            this.setMessage(Component.translatable(this.all() ? "screen.irondrone.operator.none" : "screen.irondrone.operator.all"));
            float hover = Anim.toward(List.of(this, "hover"), this.isHoveredOrFocused() ? 1.0F : 0.0F, 18.0F);
            OperatorScreen.dashed(g, this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, Anim.mix(-11579569, -7566196, hover));
            g.drawString(
                OperatorScreen.this.font,
                this.getMessage(),
                this.getX() + (this.width - OperatorScreen.this.font.width(this.getMessage())) / 2,
                this.getY() + (this.height - 8) / 2 + 1,
                Anim.mix(-6381922, -1, hover),
                false
            );
        }

        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private final class Seg extends AbstractButton {
        private final Strela10Entity.Mode mode;

        Seg(int x, int y, int w, int h, Strela10Entity.Mode mode) {
            super(x, y, w, h, Component.translatable("screen.irondrone.console.mode." + mode.name().toLowerCase(Locale.ROOT)));
            this.mode = mode;
        }

        public void onPress() {
            OperatorScreen.this.send(this.mode.ordinal(), OperatorScreen.this.man.targets());
        }

        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean sel = OperatorScreen.this.man.mode() == this.mode;
            float hover = Anim.toward(List.of(this, "hover"), this.isHoveredOrFocused() && !sel ? 1.0F : 0.0F, 18.0F);
            float picked = Anim.toward(List.of(this, "sel"), sel ? 1.0F : 0.0F, 18.0F);
            Ui.rect(g, this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, Anim.mix(Ui.alpha(-1, 0.06F * hover), -1, picked), 0);
            int ink = Anim.mix(Anim.mix(-6381922, -1, hover), -16777216, picked);
            g.drawString(
                OperatorScreen.this.font,
                this.getMessage(),
                this.getX() + (this.width - OperatorScreen.this.font.width(this.getMessage())) / 2,
                this.getY() + (this.height - 8) / 2 + 1,
                ink,
                false
            );
        }

        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private final class Tile extends AbstractButton {
        private final int bit;
        private final String[] icon;

        Tile(int x, int y, int w, int h, Component name, int bit, String[] icon) {
            super(x, y, w, h, name);
            this.bit = bit;
            this.icon = icon;
        }

        public void onPress() {
            OperatorScreen.this.send(OperatorScreen.this.man.mode().ordinal(), OperatorScreen.this.man.targets() ^ this.bit);
        }

        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean on = (OperatorScreen.this.man.targets() & this.bit) != 0;
            boolean off = OperatorScreen.this.man.mode() == Strela10Entity.Mode.OFF;
            float hover = Anim.toward(List.of(this, "hover"), this.isHoveredOrFocused() && !on ? 1.0F : 0.0F, 18.0F);
            float picked = Anim.toward(List.of(this, "sel"), on ? 1.0F : 0.0F, 18.0F);
            int lit = off ? -6381922 : -1;
            int x = this.getX();
            int y = this.getY();
            Ui.rect(
                g,
                x,
                y,
                x + this.width,
                y + this.height,
                Anim.mix(Ui.alpha(-1, 0.06F * hover), lit, picked),
                Anim.mix(Anim.mix(-11579569, -1, hover), lit, picked)
            );
            int ink = picked > 0.5F ? -16777216 : (off ? -10921639 : Anim.mix(-6381922, -1, hover));
            Ui.glyph(g, x + 6, y + (this.height - this.icon.length) / 2, this.icon, ink);
            g.drawString(OperatorScreen.this.font, this.getMessage(), x + 25, y + (this.height - 8) / 2 + 1, ink, false);
        }

        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}
