package com.irondrone.client;

import com.irondrone.entity.MunitionTypes;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

final class MunitionPicker {
    static final int W = 214;
    private static final int PAD = 6;
    private static final int BAR = 14;
    private static final int TILE_H = 34;
    private static final int GAP = 3;
    private static final int HEAD = 13;
    private static final int MIN_TILE = 62;
    private static final int MAX_QUERY = 24;
    private static boolean onlyHave;
    private static final Map<MunitionTypes, ItemStack> ICONS = new EnumMap<>(MunitionTypes.class);
    private final Supplier<String> picked;
    private final Consumer<MunitionTypes> pick;
    private final ToIntFunction<MunitionTypes> have;
    private final BooleanSupplier creative;
    private final List<MunitionPicker.Tile> tiles = new ArrayList<>();
    @Nullable
    private Supplier<List<MunitionTypes>> only;
    private Supplier<Component> onlyHead = Component::empty;
    private boolean open;
    private String query = "";
    private double scroll;
    private int x0;
    private int y0;
    private int x1;
    private int y1;
    private float k = 1.0F;
    private final int[] haveBox = new int[4];
    private final int[] closeBox = new int[4];
    private float lightX;
    private float lightY;
    private float lightW;
    private float lightH;
    private float lightOn;
    private float lightHov;
    private long lightAt;
    private boolean snapLight = true;

    MunitionPicker(Supplier<String> picked, Consumer<MunitionTypes> pick, ToIntFunction<MunitionTypes> have, BooleanSupplier creative) {
        this.picked = picked;
        this.pick = pick;
        this.have = have;
        this.creative = creative;
    }

    MunitionPicker only(Supplier<List<MunitionTypes>> kinds, Supplier<Component> head) {
        this.only = kinds;
        this.onlyHead = head;
        return this;
    }

    static ItemStack icon(MunitionTypes type) {
        return ICONS.computeIfAbsent(type, t -> new ItemStack(t.item()));
    }

    boolean isOpen() {
        return this.open;
    }

    void toggle() {
        if (this.open) {
            this.close();
        } else {
            this.open = true;
            this.reset();
        }
    }

    void reset() {
        this.query = "";
        this.scroll = 0.0;
        this.snapLight = true;
    }

    void close() {
        this.open = false;
    }

    void setBounds(int x0, int y0, int x1, int y1, float k) {
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
        this.k = k;
    }

    @Nullable
    float[] tileCenter(MunitionTypes type) {
        for (MunitionPicker.Tile t : this.tiles) {
            if (t.type == type) {
                return new float[]{t.x + t.w / 2.0F, t.y + t.h / 2.0F};
            }
        }

        return null;
    }

    boolean contains(double mx, double my) {
        return this.open && mx >= this.x0 && mx < this.x1 && my >= this.y0 && my < this.y1;
    }

    private List<MunitionPicker.Section> shown() {
        String q = this.query.trim().toLowerCase(Locale.ROOT);
        boolean all = !onlyHave || this.creative.getAsBoolean();
        List<MunitionPicker.Section> out = new ArrayList<>();
        if (this.only != null) {
            List<MunitionTypes> list = new ArrayList<>();
            if (q.isEmpty()) {
                list.add(null);
            }

            for (MunitionTypes t : this.only.get()) {
                if ((all || this.have.applyAsInt(t) > 0) && (q.isEmpty() || matches(t, q))) {
                    list.add(t);
                }
            }

            if (!list.isEmpty()) {
                out.add(new MunitionPicker.Section(this.onlyHead.get(), list));
            }

            return out;
        } else {
            Map<MunitionTypes.Group, List<MunitionTypes>> by = new EnumMap<>(MunitionTypes.Group.class);
            List<MunitionTypes> offered = new ArrayList<>(MunitionTypes.ALL);

            for (MunitionTypes tx : MunitionTypes.EXTRA) {
                offered.add(tx == MunitionTypes.FP1 ? offered.indexOf(MunitionTypes.FP2) : offered.size(), tx);
            }

            for (MunitionTypes tx : offered) {
                if ((all || this.have.applyAsInt(tx) > 0) && (q.isEmpty() || matches(tx, q))) {
                    by.computeIfAbsent(tx.group(), g -> new ArrayList<>()).add(tx);
                }
            }

            by.forEach(
                (g, listx) -> out.add(new MunitionPicker.Section(Component.translatable("screen.irondrone.tablet.group." + g.id), (List<MunitionTypes>)listx))
            );
            return out;
        }
    }

    private static boolean matches(MunitionTypes t, String q) {
        return t.id.contains(q)
            || Component.translatable("screen.irondrone.tablet.short." + t.id).getString().toLowerCase(Locale.ROOT).contains(q)
            || t.item().getDescription().getString().toLowerCase(Locale.ROOT).contains(q);
    }

    private int listTop() {
        return this.y0 + 6 + 14 + 5;
    }

    private int listBottom() {
        return this.y1 - 6;
    }

    private int columns() {
        return Math.max(2, (this.x1 - this.x0 - 12 + 3) / 65);
    }

    private int tileW(int cols) {
        return (this.x1 - this.x0 - 12 - 3 * (cols - 1)) / cols;
    }

    private static int sectionH(int n, int cols) {
        return 13 + (n + cols - 1) / cols * 37 + 2;
    }

    private static void tileBox(GuiGraphics g, int x, int y, int w, int h, boolean selected) {
        Ui.rect(g, x, y, x + w, y + h, selected ? -15658735 : -15658735, selected ? 989855743 : 385875967);
    }

    private void slidingLight(GuiGraphics g, @Nullable MunitionPicker.Tile hovered, int scrolled) {
        MunitionPicker.Tile at = hovered;
        if (hovered == null) {
            String p = this.picked.get();

            for (MunitionPicker.Tile t : this.tiles) {
                if (t.type == null ? p.isEmpty() : t.type.id.equals(p)) {
                    at = t;
                    break;
                }
            }
        }

        long now = Util.getMillis();
        float dt = this.snapLight ? 1.0F : Math.min(0.1F, (float)(now - this.lightAt) / 1000.0F);
        this.lightAt = now;
        float fade = 1.0F - (float)Math.exp(-dt * 16.0F);
        float slide = 1.0F - (float)Math.exp(-dt * 20.0F);
        if (at != null) {
            if (!this.snapLight && !(this.lightOn < 0.02F)) {
                this.lightX = this.lightX + (at.x - this.lightX) * slide;
                this.lightY = this.lightY + (at.y + scrolled - this.lightY) * slide;
                this.lightW = this.lightW + (at.w - this.lightW) * slide;
                this.lightH = this.lightH + (at.h - this.lightH) * slide;
            } else {
                this.lightX = at.x;
                this.lightY = at.y + scrolled;
                this.lightW = at.w;
                this.lightH = at.h;
            }
        }

        this.snapLight = false;
        this.lightOn = this.lightOn + ((at == null ? 0 : 1) - this.lightOn) * fade;
        this.lightHov = this.lightHov + ((hovered != null ? 1 : 0) - this.lightHov) * fade;
        if (!(this.lightOn < 0.02F)) {
            float ly = this.lightY - scrolled;
            Ui.rect(
                g,
                this.lightX,
                ly,
                this.lightX + this.lightW,
                ly + this.lightH,
                Ui.alpha(16777215, (0.04F + 0.06F * this.lightHov) * this.lightOn),
                Ui.alpha(16777215, (0.22F + 0.3F * this.lightHov) * this.lightOn)
            );
        }
    }

    void render(GuiGraphics g, int mx, int my) {
        this.tiles.clear();
        if (this.open) {
            Font font = TabletWidgets.font();
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 200.0F);
            Ui.pane(g, this.x0, this.y0, this.x1, this.y1);
            int bx = this.x0 + 6;
            int by = this.y0 + 6;
            set(this.closeBox, this.x1 - 6 - 14, by, this.x1 - 6, by + 14);
            Component haveLabel = Component.translatable("screen.irondrone.tablet.pick.have");
            int haveW = font.width(haveLabel) + 10;
            set(this.haveBox, this.closeBox[0] - 3 - haveW, by, this.closeBox[0] - 3, by + 14);
            int fieldW = this.haveBox[0] - 3 - bx;
            Ui.well(g, bx, by, bx + fieldW, by + 14, -11579569);
            if (this.query.isEmpty()) {
                g.drawString(font, Component.translatable("screen.irondrone.tablet.pick.search"), bx + 4, by + 3, -6381922, false);
            } else {
                String text = this.query + (System.currentTimeMillis() / 500L % 2L == 0L ? "_" : "");

                while (text.length() > 1 && font.width(text) > fieldW - 8) {
                    text = text.substring(1);
                }

                g.drawString(font, text, bx + 4, by + 3, -1, false);
            }

            boolean overHave = in(this.haveBox, mx, my);
            boolean overClose = in(this.closeBox, mx, my);
            Ui.button(g, font, this.haveBox[0], this.haveBox[1], haveW, 14, haveLabel, overHave, onlyHave, true);
            Ui.rect(
                g,
                this.closeBox[0],
                this.closeBox[1],
                this.closeBox[2],
                this.closeBox[3],
                overClose ? Ui.alpha(16777215, 0.12F) : -15658735,
                overClose ? -7566196 : -11579569
            );
            Ui.glyphAt(g, this.closeBox[0] + 7, by + 7, Ui.CROSS, overClose ? -1 : -1);
            List<MunitionPicker.Section> shown = this.shown();
            int cols = this.columns();
            int tw = this.tileW(cols);
            int top = this.listTop();
            int bottom = this.listBottom();
            int content = 0;

            for (MunitionPicker.Section s : shown) {
                content += sectionH(s.types().size(), cols);
            }

            double most = Math.max(0, content - (bottom - top));
            this.scroll = Mth.clamp(this.scroll, 0.0, most);
            boolean inList = mx >= this.x0 && mx < this.x1 && my >= top && my < bottom;
            MunitionPicker.Tile hovered = null;
            g.enableScissor(Math.round((this.x0 + 1) * this.k), Math.round(top * this.k), Math.round((this.x1 - 1) * this.k), Math.round(bottom * this.k));
            int y = top - (int)Math.round(this.scroll);

            for (MunitionPicker.Section s : shown) {
                Component head = s.head();
                g.drawString(font, head, this.x0 + 6, y + 2, -6381922, false);
                g.fill(this.x0 + 6 + font.width(head) + 4, y + 6, this.x1 - 6, y + 7, -13750738);
                List<MunitionTypes> list = s.types();

                for (int i = 0; i < list.size(); i++) {
                    MunitionPicker.Tile tile = new MunitionPicker.Tile(this.x0 + 6 + i % cols * (tw + 3), y + 13 + i / cols * 37, tw, 34, list.get(i));
                    if (tile.y + 34 >= top && tile.y <= bottom) {
                        if (inList && hovered == null && tile.near(mx, my)) {
                            hovered = tile;
                        }

                        boolean sel = tile.type == null ? this.picked.get().isEmpty() : tile.type.id.equals(this.picked.get());
                        tileBox(g, tile.x, tile.y, tile.w, tile.h, sel);
                        this.tiles.add(tile);
                    }
                }

                y += sectionH(list.size(), cols);
            }

            this.slidingLight(g, hovered, (int)Math.round(this.scroll));

            for (MunitionPicker.Tile tile : this.tiles) {
                this.drawTile(g, font, tile, tile == hovered);
            }

            if (shown.isEmpty()) {
                g.drawCenteredString(font, Component.translatable("screen.irondrone.tablet.pick.none"), (this.x0 + this.x1) / 2, top + 12, -6381922);
            }

            g.disableScissor();
            if (most > 0.0) {
                int track = bottom - top;
                int thumb = Math.max(12, (int)((double)track * track / content));
                int ty = top + (int)Math.round((track - thumb) * this.scroll / most);
                g.fill(this.x1 - 4, top, this.x1 - 2, bottom, -16777216);
                g.fill(this.x1 - 4, ty, this.x1 - 2, ty + thumb, -1);
            }

            if (hovered != null) {
                Component text = hovered.type == null
                    ? Component.translatable("screen.irondrone.tablet.pylon.empty")
                    : (hovered.type == MunitionTypes.NEPTUNE
                            ? Component.translatable("screen.irondrone.tablet.pick.neptune")
                            : hovered.type.item().getDescription().copy())
                        .append(Component.literal(this.creative.getAsBoolean() ? "  ∞" : "  ×" + this.have.applyAsInt(hovered.type)));
                int w = font.width(text) + 8;
                int hx = Math.min(mx + 10, this.x1 - w);
                int hy = my + 12;
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 300.0F);
                Ui.rect(g, hx, hy, hx + w, hy + 14, -301989888, -11579569);
                g.drawString(font, text, hx + 4, hy + 3, -1, false);
                g.pose().popPose();
            }

            g.pose().popPose();
        }
    }

    private void drawTile(GuiGraphics g, Font font, MunitionPicker.Tile t, boolean hover) {
        if (t.type == null) {
            boolean sel = this.picked.get().isEmpty();
            Ui.glyphAt(g, t.x + t.w / 2, t.y + 11, Ui.MINUS, sel ? -1 : -6381922);
            label(g, font, Component.translatable("screen.irondrone.tablet.pylon.empty"), t, "picker.under.empty", sel, false);
        } else {
            boolean sel = t.type.id.equals(this.picked.get());
            boolean inf = this.creative.getAsBoolean();
            int n = this.have.applyAsInt(t.type);
            boolean none = n == 0 && !inf;
            g.renderItem(icon(t.type), t.x + (t.w - 16) / 2, t.y + 4);
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 200.0F);
            if (none && !sel) {
                g.fill(t.x + 1, t.y + 1, t.x + t.w - 1, t.y + t.h - 1, Ui.alpha(-16777216, hover ? 0.25F : 0.5F));
            }

            String count = inf ? "∞" : "×" + n;
            g.drawString(font, count, t.x + t.w - 3 - font.width(count), t.y + 3, none ? -10921639 : (sel ? -1 : -6381922), true);
            g.pose().popPose();
            label(g, font, Component.translatable("screen.irondrone.tablet.short." + t.type.id), t, "picker.under." + t.type.id, sel, none);
        }
    }

    private static void label(GuiGraphics g, Font font, Component name, MunitionPicker.Tile t, String key, boolean sel, boolean none) {
        int nw = font.width(name);
        float s = Math.min(1.0F, (float)(t.w - 4) / nw);
        float under = Anim.toward(key, sel ? 1.0F : 0.0F, 14.0F);
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        g.pose().translate(t.x + t.w / 2.0F, t.y + t.h - 12 + (1.0F - s) * 4.0F, 0.0F);
        g.pose().scale(s, s, 1.0F);
        g.drawString(font, name, -nw / 2, 0, Anim.mix(none ? -10921639 : -6381922, -1, under), false);
        g.pose().popPose();
        if (under > 0.02F) {
            int half = Math.round(nw * s / 2.0F * under);
            int cx = t.x + t.w / 2;
            int uy = t.y + t.h - 3;
            g.fill(cx - half, uy, cx + half, uy + 1, Ui.alpha(-1, under));
        }
    }

    private static void set(int[] box, int a, int b, int c, int d) {
        box[0] = a;
        box[1] = b;
        box[2] = c;
        box[3] = d;
    }

    private static boolean in(int[] box, double mx, double my) {
        return mx >= box[0] && mx < box[2] && my >= box[1] && my < box[3];
    }

    boolean mouseClicked(double mx, double my, int button) {
        if (!this.contains(mx, my)) {
            return false;
        } else if (button != 0) {
            return true;
        } else {
            if (in(this.closeBox, mx, my)) {
                click();
                this.close();
            } else if (in(this.haveBox, mx, my)) {
                click();
                onlyHave = !onlyHave;
                this.scroll = 0.0;
            } else if (my >= this.listTop() && my < this.listBottom()) {
                for (MunitionPicker.Tile t : this.tiles) {
                    if (t.near(mx, my)) {
                        click();
                        this.choose(t.type);
                        break;
                    }
                }
            }

            return true;
        }
    }

    boolean mouseScrolled(double mx, double my, double dy) {
        if (!this.contains(mx, my)) {
            return false;
        } else {
            this.scroll -= dy * 37.0;
            return true;
        }
    }

    boolean charTyped(char c) {
        if (!this.open) {
            return false;
        } else {
            if (c >= ' ' && c != 127 && c != 167 && this.query.length() < 24) {
                this.query = this.query + c;
                this.scroll = 0.0;
            }

            return true;
        }
    }

    boolean keyPressed(int key) {
        if (!this.open) {
            return false;
        } else {
            switch (key) {
                case 256:
                    this.close();
                    break;
                case 257:
                case 335:
                    this.shown().stream().findFirst().ifPresent(s -> this.choose(s.types().get(0)));
                    break;
                case 259:
                    this.query = !Screen.hasControlDown() && !this.query.isEmpty() ? this.query.substring(0, this.query.length() - 1) : "";
                    this.scroll = 0.0;
                    break;
                default:
                    return false;
            }

            return true;
        }
    }

    private void choose(@Nullable MunitionTypes type) {
        this.pick.accept(type);
        this.close();
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private record Section(Component head, List<MunitionTypes> types) {
    }

    private record Tile(int x, int y, int w, int h, @Nullable MunitionTypes type) {
        boolean has(double mx, double my) {
            return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
        }

        boolean near(double mx, double my) {
            int e = 2;
            return mx >= this.x - e && mx < this.x + this.w + e && my >= this.y - e && my < this.y + this.h + e;
        }
    }
}
