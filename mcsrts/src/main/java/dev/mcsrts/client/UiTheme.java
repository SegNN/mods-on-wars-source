package dev.mcsrts.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.mcsrts.McsRts;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import org.joml.Matrix4f;

final class UiTheme {
    private static final String NAMESPACE = "affordance_mcsp";

    static int INK;
    static int CARD;
    static int EDGE;
    static int GREY;
    static int PALE;
    static int RULE;
    static int LIP_D;
    static int TAB_OFF;
    static int SPENT;
    static final int GREEN_ACCENT = -14702352;
    static final int WHITE = -1;
    static int HUD_COMPASS;
    static int HUD_WHEEL_RIM;
    static int HUD_WHEEL_LEAK;
    static int HUD_WHEEL_FLAT;

    private static final Map<Integer, Glyph> GLYPHS = new HashMap<>();
    private static final Map<String, int[]> CURSOR_HOTSPOTS = new HashMap<>();
    private static int spaceAdvance = 4;
    private static String activeTheme = "light";

    private UiTheme() {
    }

    static void ensureLoaded() {
        if (CARD == 0) {
            reload();
        }
    }

    static void reload() {
        activeTheme = "light";
        try {
            Path settingsPath = FMLPaths.CONFIGDIR.get().resolve("mcs/affordance/settings.json");
            if (Files.exists(settingsPath)) {
                JsonObject obj = JsonParser.parseString(Files.readString(settingsPath)).getAsJsonObject();
                if (obj.has("theme") && "dark".equals(obj.get("theme").getAsString())) {
                    activeTheme = "dark";
                }
            }
        } catch (Exception ex) {
            McsRts.LOGGER.warn("Could not read the MCS theme setting", ex);
        }

        JsonObject palette = readJson("kit/palettes/" + activeTheme + ".json");
        JsonObject colors = palette == null ? null : palette.getAsJsonObject("colors");
        INK = readColor(colors, "INK", -14671840);
        CARD = readColor(colors, "CARD", -986896);
        EDGE = readColor(colors, "EDGE", -4144960);
        GREY = readColor(colors, "GREY", -10461088);
        PALE = readColor(colors, "PALE", -5197648);
        RULE = readColor(colors, "RULE", -3092272);
        LIP_D = readColor(colors, "LIP_D", -15724528);
        TAB_OFF = readColor(colors, "TAB_OFF", -2565928);
        SPENT = readColor(colors, "SPENT", -2565928);
        HUD_COMPASS = readColor(colors, "HUD_COMPASS", -6240016);
        HUD_WHEEL_RIM = readColor(colors, "HUD_WHEEL_RIM", -49088);
        HUD_WHEEL_LEAK = readColor(colors, "HUD_WHEEL_LEAK", -10176);
        HUD_WHEEL_FLAT = readColor(colors, "HUD_WHEEL_FLAT", -28624);

        if (GLYPHS.isEmpty()) {
            JsonObject glyphsJson = readJson("kit/glyphs.json");
            if (glyphsJson != null) {
                spaceAdvance = glyphsJson.get("space_adv").getAsInt();
                for (Map.Entry<String, JsonElement> entry : glyphsJson.getAsJsonObject("glyphs").entrySet()) {
                    JsonObject gObj = entry.getValue().getAsJsonObject();
                    String[] rows = gObj.getAsJsonArray("rows").asList().stream()
                            .map(JsonElement::getAsString)
                            .toArray(String[]::new);
                    GLYPHS.put(
                            entry.getKey().codePointAt(0),
                            new Glyph(gObj.get("adv").getAsInt(), gObj.get("yoff").getAsInt(), rows));
                }
            }
        }

        if (CURSOR_HOTSPOTS.isEmpty()) {
            JsonObject cursorsJson = readJson("cursors/cursors.json");
            if (cursorsJson != null) {
                for (Map.Entry<String, JsonElement> entry : cursorsJson.getAsJsonObject("hotspots").entrySet()) {
                    JsonArray arr = entry.getValue().getAsJsonArray();
                    CURSOR_HOTSPOTS.put(
                            entry.getKey(),
                            new int[]{arr.get(0).getAsInt(), arr.get(1).getAsInt()});
                }
            }
        }
    }

    private static JsonObject readJson(String path) {
        try {
            Optional<Resource> res = Minecraft.getInstance().getResourceManager()
                    .getResource(new ResourceLocation(NAMESPACE, path));
            if (res.isEmpty()) {
                return null;
            }
            try (Reader reader = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        } catch (Exception ex) {
            McsRts.LOGGER.warn("Could not read {}:{}", NAMESPACE, path, ex);
            return null;
        }
    }

    private static int readColor(JsonObject colors, String key, int fallback) {
        if (colors != null && colors.has(key)) {
            JsonArray arr = colors.getAsJsonArray(key);
            return (arr.get(3).getAsInt() << 24)
                    | (arr.get(0).getAsInt() << 16)
                    | (arr.get(1).getAsInt() << 8)
                    | arr.get(2).getAsInt();
        }
        return fallback;
    }

    static int withAlpha(int argb, int alpha) {
        return (alpha << 24) | (argb & 0x00FFFFFF);
    }

    static int textWidth(String text) {
        if (GLYPHS.isEmpty()) {
            return Minecraft.getInstance().font.width(text);
        }
        int width = 0;
        for (int cp : text.codePoints().toArray()) {
            Glyph g = GLYPHS.get(cp);
            width += g == null ? spaceAdvance : g.advance;
        }
        return Math.max(0, width - 1);
    }

    static void drawText(GuiGraphics g, String text, int x, int y, int color) {
        if (GLYPHS.isEmpty()) {
            g.drawString(Minecraft.getInstance().font, text, x, y, color, false);
            return;
        }
        int cursorX = x;
        for (int cp : text.codePoints().toArray()) {
            Glyph glyph = GLYPHS.get(cp);
            if (glyph == null) {
                cursorX += spaceAdvance;
            } else {
                drawBitmap(g, glyph.rows, cursorX, y + glyph.yOffset, color);
                cursorX += glyph.advance;
            }
        }
    }

    private static boolean hasCustomGlyphsForAll(String text) {
        return !GLYPHS.isEmpty() && text.codePoints().allMatch(cp -> cp == ' ' || GLYPHS.containsKey(cp));
    }

    static void drawTextElided(GuiGraphics g, String text, int x, int y, int maxWidth, int color) {
        boolean customFont = hasCustomGlyphsForAll(text);
        Font mcFont = Minecraft.getInstance().font;
        ToIntFunction<String> widthFn = customFont ? UiTheme::textWidth : mcFont::width;
        String shown = text;
        if (widthFn.applyAsInt(text) > maxWidth) {
            int end = text.length();
            do {
                end = text.offsetByCodePoints(end, -1);
                shown = text.substring(0, end) + "..";
            } while (end > 0 && widthFn.applyAsInt(shown) > maxWidth);
        }
        if (customFont) {
            drawText(g, shown, x, y, color);
        } else {
            g.drawString(mcFont, shown, x, y, color, false);
        }
    }

    static void drawBitmap(GuiGraphics g, String[] rows, int x, int y, int color) {
        for (int r = 0; r < rows.length; ++r) {
            String row = rows[r];
            for (int c = 0; c < row.length(); ++c) {
                if (isSolidPixel(row.charAt(c))) {
                    int end = c + 1;
                    while (end < row.length() && isSolidPixel(row.charAt(end))) {
                        ++end;
                    }
                    g.fill(x + c, y + r, x + end, y + r + 1, color);
                    c = end;
                }
            }
        }
    }

    private static boolean isSolidPixel(char ch) {
        return ch == '1' || ch == '#';
    }

    static void fillRounded(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    static void drawCard(GuiGraphics g, int x, int y, int w, int h) {
        fillRounded(g, x + 1, y + 2, w, h, 0x3C000000);
        fillRounded(g, x, y, w, h, EDGE);
        fillRounded(g, x, y, w, h - 1, CARD);
    }

    static int drawKeycap(GuiGraphics g, String label, int x, int y) {
        int w = keycapWidth(label);
        fillRounded(g, x, y, w, 13, LIP_D);
        fillRounded(g, x, y, w, 11, INK);
        drawText(g, label, x + (w - textWidth(label)) / 2, y + 2, CARD);
        return w;
    }

    static int keycapWidth(String label) {
        return Math.max(13, textWidth(label) + 8);
    }

    private static void vertex(VertexConsumer vc, Matrix4f mat, float x, float y, int color) {
        vc.vertex(mat, x, y, 0.0F).color(color).endVertex();
    }

    static void drawLine(GuiGraphics g, float x1, float y1, float x2, float y2, float thickness, int color) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01F) {
            return;
        }
        float nx = -dy / len * thickness / 2.0F;
        float ny = dx / len * thickness / 2.0F;
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f mat = g.pose().last().pose();
        vertex(vc, mat, x1 - nx, y1 - ny, color);
        vertex(vc, mat, x1 + nx, y1 + ny, color);
        vertex(vc, mat, x2 + nx, y2 + ny, color);
        vertex(vc, mat, x2 - nx, y2 - ny, color);
    }

    static void drawQuad(GuiGraphics g, float[] p0, float[] p1, float[] p2, float[] p3, int color) {
        float[][] pts = {p0, p1, p2, p3};
        float signedArea = 0.0F;
        for (int i = 0; i < 4; ++i) {
            signedArea += pts[i][0] * pts[(i + 1) % 4][1] - pts[(i + 1) % 4][0] * pts[i][1];
        }
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f mat = g.pose().last().pose();
        for (int i = 0; i < 4; ++i) {
            float[] p = pts[signedArea < 0.0F ? i : 3 - i];
            vertex(vc, mat, p[0], p[1], color);
        }
    }

    static void drawCursor(GuiGraphics g, String name, int x, int y) {
        int[] hotspot = CURSOR_HOTSPOTS.getOrDefault(name, new int[]{1, 1});
        ResourceLocation texture = new ResourceLocation(NAMESPACE, "cursors/" + activeTheme + "/cursor-" + name + ".png");
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 400.0F);
        g.blit(texture, x - hotspot[0], y - hotspot[1], 0.0F, 0.0F, 20, 20, 20, 20);
        g.pose().popPose();
    }

    static boolean hasCursors() {
        return !CURSOR_HOTSPOTS.isEmpty();
    }

    static void playSound(String uiSoundName, float pitch) {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(
                        SoundEvent.createVariableRangeEvent(new ResourceLocation(NAMESPACE, "ui." + uiSoundName)),
                        pitch,
                        0.5F));
    }

    private record Glyph(int advance, int yOffset, String[] rows) {
    }
}
