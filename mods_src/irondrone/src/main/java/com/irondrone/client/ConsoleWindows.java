package com.irondrone.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.irondrone.IronDrone;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

final class ConsoleWindows {
    static final String PANEL = "panel";
    static final String RULES = "rules";
    static final String ALERTS = "alerts";
    static final String REPORT = "report";
    static final String LOG = "log";
    private final Path file = Minecraft.getInstance().gameDirectory.toPath().resolve("config/irondrone-kp.json");
    final List<ConsoleWindows.Win> stack = new ArrayList<>();
    final ConsoleWindows.Win panel = new ConsoleWindows.Win("panel", 260.0F, 221.0F, 215.0F);
    private boolean failed;

    ConsoleWindows() {
        this.panel.open = true;
        this.stack.add(this.panel);
        this.stack.add(new ConsoleWindows.Win("rules", 456.0F, 350.0F, 150.0F));
        this.stack.add(new ConsoleWindows.Win("alerts", 273.0F, 215.0F, 150.0F));
        this.stack.add(new ConsoleWindows.Win("report", 273.0F, 195.0F, 130.0F));
        this.stack.add(new ConsoleWindows.Win("log", 300.0F, 208.0F, 110.0F));
        if (Files.isRegularFile(this.file)) {
            try {
                JsonObject json = JsonParser.parseString(Files.readString(this.file)).getAsJsonObject();
                List<ConsoleWindows.Win> order = new ArrayList<>();

                for (JsonElement e : json.getAsJsonArray("windows")) {
                    JsonObject o = e.getAsJsonObject();
                    ConsoleWindows.Win win = this.get(o.get("key").getAsString());
                    if (win != null && !order.contains(win)) {
                        win.x = number(o, "x");
                        win.y = number(o, "y");
                        win.w = number(o, "w");
                        win.h = number(o, "h");
                        win.rolled = o.has("rolled") && o.get("rolled").getAsBoolean();
                        win.open = win == this.panel || o.has("open") && o.get("open").getAsBoolean();
                        order.add(win);
                    }
                }

                this.stack.removeAll(order);
                this.stack.addAll(order);
            } catch (RuntimeException | IOException var7) {
                this.failed = true;
                IronDrone.LOGGER.warn("Cannot read the command post windows {}", this.file, var7);
            }
        }
    }

    private static float number(JsonObject o, String key) {
        return o.has(key) ? o.get(key).getAsFloat() : Float.NaN;
    }

    ConsoleWindows.Win get(String key) {
        for (ConsoleWindows.Win win : this.stack) {
            if (win.key.equals(key)) {
                return win;
            }
        }

        return null;
    }

    ConsoleWindows.Win at(double x, double y) {
        for (int i = this.stack.size() - 1; i >= 0; i--) {
            if (this.stack.get(i).has(x, y)) {
                return this.stack.get(i);
            }
        }

        return null;
    }

    void front(ConsoleWindows.Win win) {
        if (this.stack.remove(win)) {
            this.stack.add(win);
        }
    }

    ConsoleWindows.Win frontSheet() {
        for (int i = this.stack.size() - 1; i >= 0; i--) {
            if (this.stack.get(i) != this.panel && this.stack.get(i).open) {
                return this.stack.get(i);
            }
        }

        return null;
    }

    boolean anySheet() {
        return this.frontSheet() != null;
    }

    void reset() {
        for (ConsoleWindows.Win win : this.stack) {
            win.forget();
            win.open = win == this.panel;
        }

        this.store();
    }

    void store() {
        if (!this.failed) {
            try {
                JsonObject json = new JsonObject();
                JsonArray list = new JsonArray();

                for (ConsoleWindows.Win win : this.stack) {
                    JsonObject o = new JsonObject();
                    o.addProperty("key", win.key);
                    put(o, "x", win.x);
                    put(o, "y", win.y);
                    put(o, "w", win.w);
                    put(o, "h", win.h);
                    o.addProperty("rolled", win.rolled);
                    o.addProperty("open", win.open);
                    list.add(o);
                }

                json.add("windows", list);
                Files.createDirectories(this.file.getParent());
                Path tmp = Files.createTempFile(this.file.getParent(), "kp-", ".tmp");
                Files.writeString(tmp, json.toString());
                Files.move(tmp, this.file, StandardCopyOption.REPLACE_EXISTING);
            } catch (RuntimeException | IOException var6) {
                IronDrone.LOGGER.warn("Cannot save the command post windows {}", this.file, var6);
            }
        }
    }

    private static void put(JsonObject o, String key, float value) {
        if (!Float.isNaN(value)) {
            o.addProperty(key, value);
        }
    }

    static final class Win {
        final String key;
        final float defW;
        final float minW;
        final float minH;
        float x = Float.NaN;
        float y = Float.NaN;
        float w = Float.NaN;
        float h = Float.NaN;
        boolean open;
        boolean rolled;
        float ax;
        float ay;
        float aw;
        float ah;
        float scroll;
        float room;
        float content = -1.0F;

        Win(String key, float defW, float minW, float minH) {
            this.key = key;
            this.defW = defW;
            this.minW = minW;
            this.minH = minH;
        }

        boolean has(double px, double py) {
            return this.open && px >= this.ax && px < this.ax + this.aw && py >= this.ay && py < this.ay + this.ah;
        }

        void forget() {
            this.x = this.y = this.w = this.h = Float.NaN;
            this.rolled = false;
            this.scroll = 0.0F;
            this.content = -1.0F;
        }
    }
}
