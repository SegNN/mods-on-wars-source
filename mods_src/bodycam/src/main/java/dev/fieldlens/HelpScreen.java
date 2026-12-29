package dev.fieldlens;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

public final class HelpScreen extends Screen {
    private final Screen parent;
    private final String extra;
    private final int extraCount;
    private int topic;
    private int page;
    private int left;
    private int textLeft;
    private int textTop;
    private int textBottom;
    private int panel;
    private int nav;
    private int capacity;
    private final List<FormattedCharSequence> lines = new ArrayList<>();
    private static final int[] COUNTS = new int[]{5, 8, 7, 6, 4};
    private Button previousArrow;
    private Button nextArrow;
    private static String addonGuide;
    private static int addonGuideCount;

    public static void registerAddonGuide(String prefix, int count) {
        addonGuide = prefix;
        addonGuideCount = count;
    }

    public HelpScreen(Screen parent, int topic) {
        this(parent, topic, addonGuide, addonGuideCount);
    }

    public HelpScreen(Screen parent, int topic, String extra, int extraCount) {
        super(Component.translatable("fieldlens.help"));
        this.parent = parent;
        this.extra = extra;
        this.extraCount = extraCount;
        this.topic = Compat.clamp(topic, 0, extra == null ? 4 : 5);
    }

    public static Button button(Screen parent, int topic, int x, int y, int width) {
        return Button.builder(Component.translatable("fieldlens.help"), b -> Minecraft.getInstance().setScreen(new HelpScreen(parent, topic)))
            .bounds(x, y, width, 20)
            .build();
    }

    protected void init() {
        this.panel = Math.min(760, this.width - 16);
        this.left = (this.width - this.panel) / 2;
        this.nav = Compat.clamp(this.panel / 4, 84, 144);
        this.textLeft = this.left + this.nav + 12;
        this.textTop = 34;
        this.textBottom = this.height - 36;
        this.capacity = Math.max(1, (this.textBottom - this.textTop) / 11);
        String[] titles = new String[]{"fieldlens.help.basics", "fieldlens.tab.0", "fieldlens.tab.1", "fieldlens.tab.2", "fieldlens.tab.3"};
        int topics = this.extra == null ? 5 : 6;
        int tabHeight = Compat.clamp((this.textBottom - 28 - 4 * topics) / (topics + 1), 12, 44);

        for (int i = 0; i < topics; i++) {
            int selected = i;
            Component label = Component.translatable(i < 5 ? titles[i] : this.extra + ".title");
            if (i == 5) {
                label = label.copy().withStyle(s -> s.withColor(8636927).withUnderlined(true));
            }

            Button button = Button.builder(label, b -> {
                this.topic = selected;
                this.page = 0;
                this.rebuildWidgets();
            }).bounds(this.left, 28 + i * (tabHeight + 4), this.nav, tabHeight).build();
            button.active = this.topic != i;
            this.addRenderableWidget(button);
        }

        this.lines.clear();
        int count = this.topic < 5 ? COUNTS[this.topic] : this.extraCount;
        String prefix = this.topic < 5 ? "fieldlens.help." + this.topic : this.extra;

        for (int i = 0; i < count; i++) {
            this.lines.addAll(this.font.split(HelpText.format(Component.translatable(prefix + "." + i).getString()), this.panel - this.nav - 30));
            if (i + 1 < count) {
                this.lines.add(FormattedCharSequence.EMPTY);
            }
        }

        if (this.extra != null && (this.topic == 0 || this.topic == 4)) {
            this.lines.add(FormattedCharSequence.EMPTY);
            this.lines
                .addAll(
                    this.font.split(HelpText.format(Component.translatable("fieldlens.help.addon." + this.topic).getString()), this.panel - this.nav - 30)
                );
        }

        this.page = Compat.clamp(this.page, 0, this.pages() - 1);
        this.previousArrow = this.nextArrow = null;
        int center = (this.textLeft - 6 + this.left + this.panel) / 2;
        int bottom = this.height - 22 + (9 - 2) / 2 - 7;
        int labelWidth = this.font.width(Component.translatable("fieldlens.help.page", new Object[]{this.page + 1, this.pages()}));
        if (this.page > 0) {
            this.previousArrow = (Button)this.addWidget(
                Button.builder(Component.translatable("fieldlens.help.previous"), b -> this.turn(-1))
                    .bounds(center - labelWidth / 2 - 17, bottom, 15, 15)
                    .build()
            );
        }

        if (this.page + 1 < this.pages()) {
            this.nextArrow = (Button)this.addWidget(
                Button.builder(Component.translatable("fieldlens.help.next"), b -> this.turn(1))
                    .bounds(center + labelWidth / 2 + 3, bottom, 15, 15)
                    .build()
            );
        }

        this.addRenderableWidget(
            Button.builder(Component.translatable("gui.back"), b -> this.onClose())
                .bounds(this.left, this.textBottom - tabHeight, this.nav, tabHeight)
                .build()
        );
    }

    private int pages() {
        return Math.max(1, (this.lines.size() + this.capacity - 1) / this.capacity);
    }

    private void turn(int amount) {
        int next = Compat.clamp(this.page + amount, 0, this.pages() - 1);
        if (next != this.page) {
            this.page = next;
            this.rebuildWidgets();
        }
    }

    public Component getNarrationMessage() {
        MutableComponent message = this.title.copy();
        int count = this.topic < 5 ? COUNTS[this.topic] : this.extraCount;
        String prefix = this.topic < 5 ? "fieldlens.help." + this.topic : this.extra;

        for (int i = 0; i < count; i++) {
            message.append(". ").append(HelpText.format(Component.translatable(prefix + "." + i).getString()));
        }

        if (this.extra != null && (this.topic == 0 || this.topic == 4)) {
            message.append(". ").append(HelpText.format(Component.translatable("fieldlens.help.addon." + this.topic).getString()));
        }

        return message;
    }

    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.pose().pushPose();

        try {
            g.pose().translate(0.0F, 0.0F, 500.0F);
            g.fill(0, 0, this.width, this.height, -804252904);
            super.render(g, mx, my, partial);
            g.drawCenteredString(this.font, this.title, this.width / 2, 9, -1);
            g.fill(this.textLeft - 6, this.textTop - 5, this.left + this.panel, this.textBottom, -15328220);
            int end = Math.min(this.lines.size(), (this.page + 1) * this.capacity);

            for (int i = this.page * this.capacity; i < end; i++) {
                g.drawString(this.font, this.lines.get(i), this.textLeft, this.textTop + (i - this.page * this.capacity) * 11, -2038809);
            }

            this.arrow(g, this.previousArrow, -1);
            this.arrow(g, this.nextArrow, 1);
            if (this.pages() > 1) {
                g.drawCenteredString(
                    this.font,
                    Component.translatable("fieldlens.help.page", new Object[]{this.page + 1, this.pages()}),
                    (this.textLeft - 6 + this.left + this.panel) / 2,
                    this.height - 22,
                    -3092272
                );
            }
        } finally {
            g.pose().popPose();
        }
    }

    private void arrow(GuiGraphics g, Button button, int direction) {
        if (button != null) {
            int cx = button.getX() + button.getWidth() / 2;
            int y = this.height - 22;
            g.drawCenteredString(this.font, Component.literal(direction < 0 ? "<" : ">"), cx, y, -5392186);
        }
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 263 || key == 266) {
            this.turn(-1);
            return true;
        } else if (key == 262 || key == 267) {
            this.turn(1);
            return true;
        } else if (FieldLens.OPEN.matches(key, scan)) {
            this.onClose();
            return true;
        } else {
            return super.keyPressed(key, scan, modifiers);
        }
    }

    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }
}
