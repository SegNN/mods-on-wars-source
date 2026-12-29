package com.irondrone.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.irondrone.IronDrone;
import com.irondrone.item.StrikePlan;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

final class TabletLibrary {
    private final Path file = Minecraft.getInstance().gameDirectory.toPath().resolve("config/irondrone-tablet.json");
    final Map<String, StrikePlan> plans = new LinkedHashMap<>();
    boolean motion = true;
    int brightness = 92;
    private boolean failed;

    TabletLibrary() {
        if (Files.isRegularFile(this.file)) {
            try {
                JsonObject json = JsonParser.parseString(Files.readString(this.file)).getAsJsonObject();
                if (json.has("motion")) {
                    this.motion = json.get("motion").getAsBoolean();
                }

                if (json.has("brightness")) {
                    this.brightness = Mth.clamp(json.get("brightness").getAsInt(), 55, 140);
                }

                if (json.has("plans")) {
                    json.getAsJsonObject("plans")
                        .entrySet()
                        .forEach(e -> StrikePlan.CODEC.parse(JsonOps.INSTANCE, (JsonElement)e.getValue()).result().ifPresent(p -> {
                            if (!p.groups().isEmpty()) {
                                this.plans.put((String)e.getKey(), p);
                            }
                        }));
                }
            } catch (RuntimeException | IOException var2) {
                this.failed = true;
                IronDrone.LOGGER.warn("Cannot read tablet library {}", this.file, var2);
            }
        }
    }

    boolean store() {
        if (this.failed) {
            return false;
        } else {
            try {
                JsonObject json = new JsonObject();
                JsonObject entries = new JsonObject();
                json.addProperty("motion", this.motion);
                json.addProperty("brightness", this.brightness);
                this.plans.forEach((key, value) -> StrikePlan.CODEC.encodeStart(JsonOps.INSTANCE, value).result().ifPresent(j -> entries.add(key, j)));
                json.add("plans", entries);
                Files.createDirectories(this.file.getParent());
                Path tmp = Files.createTempFile(this.file.getParent(), "tablet-", ".tmp");
                Files.writeString(tmp, json.toString());
                Files.move(tmp, this.file, StandardCopyOption.REPLACE_EXISTING);
                return true;
            } catch (RuntimeException | IOException var4) {
                IronDrone.LOGGER.warn("Cannot save tablet library {}", this.file, var4);
                return false;
            }
        }
    }
}
