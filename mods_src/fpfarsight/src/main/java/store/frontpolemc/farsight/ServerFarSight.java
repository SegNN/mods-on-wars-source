package store.frontpolemc.farsight;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class ServerFarSight {
    private static volatile boolean enabled = true;
    private static volatile int range = 384;
    private static volatile List<String> configuredTypeIds = List.of("minecraft:player");
    private static volatile Set<EntityType<?>> trackedTypes;

    private ServerFarSight() {
    }

    public static int getTrackingRange(Entity entity, int defaultRange) {
        return enabled && entity != null && isTrackedType(entity) ? Math.max(defaultRange, range) : defaultRange;
    }

    private static boolean isTrackedType(Entity entity) {
        Set<EntityType<?>> resolved = trackedTypes;
        if (resolved == null) {
            resolved = new HashSet<>();
            for (String typeId : configuredTypeIds) {
                EntityType<?> entityType = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(typeId));
                if (entityType != null) {
                    resolved.add(entityType);
                }
            }
            trackedTypes = resolved;
        }
        return resolved.contains(entity.getType());
    }

    static void init() {
        Properties props = FarSightConfig.load(
            "fpfarsight-server.properties",
            "# fpfarsight (сервер): до скольких блоков присылать игрокам объекты этих типов, не глядя на обзор.\n# Дальше 2 × дальность симуляции (у нас 12 чанков = 384 блока) пули TACZ сами не долетают —\n# их довозит часть «bullets» ниже.\nenabled=true\nrange=384\ntypes=minecraft:player\n# Пули TACZ, вылетевшие из зоны игроков, летят дальше, если впереди на пути есть игрок\n# (не дальше bulletMargin блоков от линии полёта), но не дальше bulletRange блоков от выстрела.\n# Чанки впереди грузятся временно (на 2 с, ничего в них не тикает): не больше bulletChunksPerTick\n# за тик и bulletChunksMax сразу на мир; пуля ждёт загрузки до bulletWait тиков, потом исчезает.\nbullets=true\nbulletRange=1024\nbulletMargin=64\nbulletChunksPerTick=32\nbulletChunksMax=512\nbulletLookahead=3\nbulletWait=10\n"
        );
        enabled = FarSightConfig.readBoolean(props, "enabled");
        range = FarSightConfig.readInt(props, "range", 64, 1024, 384);
        configuredTypeIds = List.of(props.getProperty("types", "minecraft:player").replace(" ", "").split(","));
        trackedTypes = null;
        FarSightConfig.LOG.info("[fpfarsight] сервер: {} — {} до {} блоков", enabled ? "вкл" : "выкл", configuredTypeIds, range);
        BulletFarLoader.init(props);
        MinecraftForge.EVENT_BUS.addListener(ServerFarSight::onRegisterCommands);
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher()
            .register(
                Commands.literal("fpfarsight")
                    .requires(source -> source.hasPermission(3))
                    .executes(ctx -> {
                        String summary = "[fpfarsight] игроки: "
                            + (enabled ? "вкл, до " + range + " блоков" : "выкл")
                            + "; пули: "
                            + (BulletFarLoader.isTaczLoaded() ? BulletFarLoader.statusText() : "TACZ нет");
                        ctx.getSource().sendSuccess(() -> Component.literal(summary), false);
                        return 1;
                    })
                    .then(
                        Commands.literal("bullets")
                            .then(Commands.literal("on").executes(ctx -> toggleBullets(ctx.getSource(), true)))
                            .then(Commands.literal("off").executes(ctx -> toggleBullets(ctx.getSource(), false)))
                    )
            );
    }

    private static int toggleBullets(CommandSourceStack source, boolean turnOn) {
        if (!BulletFarLoader.isTaczLoaded()) {
            source.sendFailure(Component.literal("[fpfarsight] TACZ на сервере нет — включать нечего"));
            return 0;
        }
        BulletFarLoader.enabled = turnOn;
        FarSightConfig.LOG.info("[fpfarsight] пули: {} командой (до перезапуска)", turnOn ? "вкл" : "выкл");
        source.sendSuccess(
            () -> Component.literal(
                "[fpfarsight] пули: " + (turnOn ? "вкл" : "выкл") + " до перезапуска (насовсем — bullets= в config/fpfarsight-server.properties)"
            ),
            true
        );
        return 1;
    }
}
