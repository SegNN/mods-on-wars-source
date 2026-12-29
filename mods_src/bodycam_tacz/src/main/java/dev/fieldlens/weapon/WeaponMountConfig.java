package dev.fieldlens.weapon;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.fieldlens.FieldLens;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraftforge.fml.loading.FMLPaths;
import org.joml.Vector3f;

public final class WeaponMountConfig {
    public int schemaVersion = 2;
    public final Map<String, WeaponMountConfig.Adjustment> types = new LinkedHashMap<>();
    public final Map<String, WeaponMountConfig.Adjustment> guns = new LinkedHashMap<>();
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static WeaponMountConfig cached;

    public static WeaponMountConfig get() {
        if (cached == null) {
            cached = load();
        }

        return cached;
    }

    private static WeaponMountConfig load() {
        return load(
            FMLPaths.CONFIGDIR.get().resolve("bodycam-tacz-mounts.json"),
            ex -> FieldLens.LOG.warn("Cannot apply or save TaCZ mounting overrides; retaining loaded profiles", ex)
        );
    }

    private static WeaponMountConfig bundled(String resource) throws IOException {
        WeaponMountConfig var3;
        try (InputStream in = WeaponMountConfig.class.getResourceAsStream("/assets/bodycam_weapon_dynamics/" + resource)) {
            if (in == null) {
                throw new IOException("Missing bundled mounting profiles: " + resource);
            }

            WeaponMountConfig result = (WeaponMountConfig)JSON.fromJson(new String(in.readAllBytes(), StandardCharsets.UTF_8), WeaponMountConfig.class);
            if (result == null || result.types == null || result.guns == null) {
                throw new IOException("Invalid bundled mounting profiles: " + resource);
            }

            var3 = result;
        }

        return var3;
    }

    static WeaponMountConfig load(Path file, Consumer<Exception> problem) {
        WeaponMountConfig defaults;
        try {
            defaults = bundled("mounts.json");
        } catch (Exception var10) {
            problem.accept(var10);
            return new WeaponMountConfig();
        }

        boolean save = false;

        try {
            if (Files.exists(file)) {
                String original = Files.readString(file);
                JsonObject document = JsonParser.parseString(original).getAsJsonObject();
                WeaponMountConfig overrides = (WeaponMountConfig)JSON.fromJson(document, WeaponMountConfig.class);
                boolean legacy = !document.has("schemaVersion") || document.get("schemaVersion").getAsInt() < 2;
                if (overrides != null) {
                    if (legacy) {
                        WeaponMountConfig old = bundled("mounts-v1.json");
                        removeInherited(overrides.types, old.types);
                        removeInherited(overrides.guns, old.guns);
                    }

                    if (overrides.types != null) {
                        overrides.types.forEach((id, value) -> {
                            if (value != null) {
                                defaults.types.put(id, value);
                            }
                        });
                    }

                    if (overrides.guns != null) {
                        overrides.guns.forEach((id, value) -> {
                            if (value != null) {
                                defaults.guns.put(id, value);
                            }
                        });
                    }

                    if (legacy) {
                        Path backup = file.resolveSibling(file.getFileName() + ".pre-native.bak");
                        if (!Files.exists(backup)) {
                            Files.writeString(backup, original);
                        }

                        save = true;
                    }
                }
            } else {
                save = true;
            }
        } catch (Exception var11) {
            problem.accept(var11);
        }

        defaults.types.values().removeIf(Objects::isNull);
        defaults.guns.values().removeIf(Objects::isNull);
        defaults.types.values().forEach(WeaponMountConfig.Adjustment::sanitize);
        defaults.guns.values().forEach(WeaponMountConfig.Adjustment::sanitize);
        if (save) {
            try {
                AtomicConfigFile.write(file, JSON.toJson(defaults));
            } catch (Exception var9) {
                problem.accept(var9);
            }
        }

        return defaults;
    }

    public static Vector3f offset(WeaponHandlingProfile type, String id) {
        return get().offsetFor(type, id);
    }

    public Vector3f offsetFor(WeaponHandlingProfile type, String id) {
        Vector3f result = new Vector3f();
        add(result, this.types.get(type.name()));
        add(result, this.guns.get(id));
        return result;
    }

    public static float rearFraction(WeaponHandlingProfile type, String id) {
        return get().fractionFor(type, id);
    }

    public float fractionFor(WeaponHandlingProfile type, String id) {
        WeaponMountConfig.Adjustment a = this.guns.get(id);
        if (a == null || a.rearFraction == null) {
            a = this.types.get(type.name());
        }

        return a != null && a.rearFraction != null ? a.rearFraction : 1.0F;
    }

    public static void removeInherited(Map<String, WeaponMountConfig.Adjustment> user, Map<String, WeaponMountConfig.Adjustment> old) {
        if (user != null && old != null) {
            user.entrySet().removeIf(e -> {
                WeaponMountConfig.Adjustment a = e.getValue();
                WeaponMountConfig.Adjustment b = old.get(e.getKey());
                return a != null && b != null && a.x == b.x && a.y == b.y && a.z == b.z && Objects.equals(a.rearFraction, b.rearFraction);
            });
        }
    }

    private static void add(Vector3f v, WeaponMountConfig.Adjustment a) {
        if (a != null) {
            v.add(a.x, a.y, a.z);
        }
    }

    private static float finite(float n, float lo, float hi, float fallback) {
        return Float.isFinite(n) ? Math.max(lo, Math.min(hi, n)) : fallback;
    }

    public static final class Adjustment {
        public float x;
        public float y;
        public float z;
        public Float rearFraction;

        public void sanitize() {
            this.x = WeaponMountConfig.finite(this.x, -0.4F, 0.4F, 0.0F);
            this.y = WeaponMountConfig.finite(this.y, -0.4F, 0.4F, 0.0F);
            this.z = WeaponMountConfig.finite(this.z, -0.6F, 0.6F, 0.0F);
            if (this.rearFraction != null) {
                this.rearFraction = WeaponMountConfig.finite(this.rearFraction, 0.25F, 1.0F, 1.0F);
            }
        }
    }
}
