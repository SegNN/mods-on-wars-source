package com.irondrone.client;

import com.irondrone.IronDrone;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener.PreparationBarrier;
import net.minecraft.util.profiling.ProfilerFiller;

final class ModelPreload implements PreparableReloadListener {
    private final Runnable forget;

    ModelPreload(Runnable forget) {
        this.forget = forget;
    }

    public CompletableFuture<Void> reload(
        PreparationBarrier barrier, ResourceManager manager, ProfilerFiller preparing, ProfilerFiller applying, Executor background, Executor game
    ) {
        CompletableFuture<Runnable> meshes = MeshLayer.readAhead(manager, background);
        CompletableFuture<Runnable> lamps = LampLayers.readAhead(manager, background);
        return CompletableFuture.allOf(meshes, lamps).thenCompose(barrier::wait).thenRunAsync(() -> {
            this.forget.run();
            meshes.join().run();
            lamps.join().run();
        }, game);
    }

    static <V> CompletableFuture<Map<ResourceLocation, V>> each(
        ResourceManager manager, String folder, Predicate<String> wanted, BiFunction<ResourceLocation, Resource, V> read, Executor background
    ) {
        Map<ResourceLocation, V> out = new ConcurrentHashMap<>();
        return CompletableFuture.<Map<ResourceLocation, Resource>>supplyAsync(
                () -> manager.listResources(folder, at -> at.getNamespace().equals("irondrone") && wanted.test(at.getPath())), background
            )
            .thenCompose(files -> CompletableFuture.allOf(files.entrySet().stream().map(file -> CompletableFuture.runAsync(() -> {
                try {
                    out.put(file.getKey(), read.apply(file.getKey(), file.getValue()));
                } catch (RuntimeException var4x) {
                    IronDrone.LOGGER.warn("Could not read {} ahead", file.getKey(), var4x);
                }
            }, background)).toArray(CompletableFuture[]::new)))
            .thenApply(done -> out);
    }
}
