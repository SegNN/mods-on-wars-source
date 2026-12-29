package com.irondrone.client;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

final class JamNoise {
    private static final int SHADOW = -1073741824;
    private static final int WARN = -22016;
    private static final int LOST = -43691;

    private JamNoise() {
    }

    static void draw(GuiGraphics g, Font font, float jam) {
        if (!(jam <= 0.05F)) {
            int w = g.guiWidth();
            int h = g.guiHeight();
            RandomSource r = RandomSource.create(Util.getMillis() / 50L);
            g.drawManaged(() -> {
                if (jam >= 0.7F) {
                    g.fill(0, 0, w, h, -802147272);
                }

                int specks = (int)(jam * jam * w * h / 40.0F);

                for (int i = 0; i < specks; i++) {
                    int xx = r.nextInt(w);
                    int yxx = r.nextInt(h);
                    int s = 1 + r.nextInt(2);
                    int v = 90 + r.nextInt(166);
                    g.fill(xx, yxx, xx + s, yxx + s, 100 + r.nextInt(140) << 24 | v << 16 | v << 8 | v);
                }

                int lines = (int)(jam * 10.0F);

                for (int i = 0; i < lines; i++) {
                    int yx = r.nextInt(h);
                    int t = 1 + r.nextInt(3);
                    int v = 140 + r.nextInt(116);
                    g.fill(0, yx, w, yx + t, 40 + (int)(jam * 120.0F) << 24 | v << 16 | v << 8 | v);
                }
            });
            Component text = Component.translatable(jam >= 0.7F ? "hud.irondrone.jam.lost" : "hud.irondrone.jam.interference");
            int colour = jam >= 0.7F ? -43691 : -22016;
            int tw = font.width(text);
            int x = (w - tw) / 2;
            int y = jam >= 0.7F ? h / 2 - 4 : 22;
            g.fill(x - 4, y - 3, x + tw + 4, y + 11, -1073741824);
            if (jam < 0.7F || Util.getMillis() / 400L % 2L == 0L) {
                g.drawString(font, text, x, y, colour, false);
            }
        }
    }
}
