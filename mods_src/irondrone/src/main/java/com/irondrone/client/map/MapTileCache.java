package com.irondrone.client.map;

import com.irondrone.IronDrone;
import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

public final class MapTileCache {
    public static final int REGION_BLOCKS = 512;
    private static final int REGION_SHIFT = 5;
    private static final long BUDGET = 2500000L;
    private static final long BUDGET_OPEN = 9000000L;
    private static final int LEAST_PER_TICK = 6;
    private static final int MOST_PER_TICK = 400;
    private static final int RESCAN_RADIUS = 3;
    private static final int RESCAN_INTERVAL = 100;
    private static final int SAVE_INTERVAL = 1200;
    private static final int MOST_HELD = 200;
    private static final int TRIM_INTERVAL = 40;
    private static final int IDLE = 160;
    private static final int UPLOAD_INTERVAL = 4;
    private static final int UNEXPLORED = 0;
    private static final Long2ObjectOpenHashMap<MapTileCache.Region> regions = new Long2ObjectOpenHashMap();
    private static final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
    private static final LongOpenHashSet queued = new LongOpenHashSet();
    @Nullable
    private static Path folder;
    @Nullable
    private static ClientLevel level;
    private static int ticks;
    private static boolean fill;
    private static final ExecutorService WRITER = thread("Iron Drone map saver", 1);
    private static final ExecutorService READER = thread("Iron Drone map reader", 5);
    private static final Queue<MapTileCache.Read> ARRIVED = new ConcurrentLinkedQueue<>();
    private static final long TAKE_BUDGET = 2000000L;
    private static volatile int visit;
    private static final Long2ObjectOpenHashMap<LongArrayList> waiting = new Long2ObjectOpenHashMap();
    private static final Map<Path, int[]> PENDING = new ConcurrentHashMap<>();
    private static final double LIGHT_X = -0.55;
    private static final double LIGHT_Y = 0.75;
    private static final double LIGHT_Z = -0.55;
    private static final double RELIEF = 0.9;
    private static final int CONTOUR = 8;
    private static final int INDEX_CONTOUR = 32;
    private static final int[] SHALLOW = new int[]{92, 156, 196};
    private static final int[] DEEP = new int[]{30, 70, 116};

    private MapTileCache() {
    }

    private static ExecutorService thread(String name, int priority) {
        return Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, name);
            t.setDaemon(true);
            t.setPriority(priority);
            return t;
        });
    }

    public static void onChunkLoaded(LevelChunk chunk) {
        enqueue(chunk.getPos().toLong());
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            switchLevel(mc.level);
        }

        if (level != null && mc.player != null) {
            if (fill) {
                fill = false;
                queueLoaded(mc.player.chunkPosition(), mc.options.getEffectiveRenderDistance() + 1);
            }

            ticks++;
            if (ticks % 100 == 0) {
                ChunkPos c = mc.player.chunkPosition();

                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        enqueue(ChunkPos.asLong(c.x + dx, c.z + dz));
                    }
                }
            }

            long until = System.nanoTime() + (mc.screen != null ? 9000000L : 2500000L);

            for (int i = 0; i < 400 && !queue.isEmpty() && (i < 6 || System.nanoTime() < until); i++) {
                long key = queue.dequeueLong();
                queued.remove(key);
                LevelChunk chunk = level.getChunkSource().getChunk(ChunkPos.getX(key), ChunkPos.getZ(key), false);
                if (chunk != null) {
                    int rx = ChunkPos.getX(key) >> 5;
                    int rz = ChunkPos.getZ(key) >> 5;
                    MapTileCache.Region region = writable(rx, rz);
                    if (region != null) {
                        scan(chunk, region);
                    } else {
                        ((LongArrayList)waiting.computeIfAbsent(ChunkPos.asLong(rx, rz), k -> new LongArrayList())).add(key);
                    }
                }
            }

            if (ticks % 1200 == 0) {
                saveAll();
            }

            if (ticks % 40 == 0 && regions.size() > 200) {
                trim(mc.player.chunkPosition(), mc.options.getEffectiveRenderDistance() + 1);
            }
        }
    }

    private static void trim(ChunkPos at, int radius) {
        int held = 0;
        List<MapTileCache.Region> idle = new ArrayList<>();
        ObjectIterator i = regions.values().iterator();

        while (i.hasNext()) {
            MapTileCache.Region r = (MapTileCache.Region)i.next();
            if (r.id != null) {
                held++;
                boolean round = r.x >= at.x - radius >> 5 && r.x <= at.x + radius >> 5 && r.z >= at.z - radius >> 5 && r.z <= at.z + radius >> 5;
                if (!round && !r.unsaved && ticks - r.used > 160) {
                    idle.add(r);
                }
            }
        }

        idle.sort(Comparator.comparingInt(rx -> rx.used));

        for (int ix = 0; ix < idle.size() && held > 200; held--) {
            MapTileCache.Region r = idle.get(ix);
            regions.remove(ChunkPos.asLong(r.x, r.z));
            r.close();
            ix++;
        }
    }

    public static void onFrame() {
        if (!ARRIVED.isEmpty()) {
            long until = System.nanoTime() + 2000000L;

            do {
                MapTileCache.Read read = ARRIVED.poll();
                if (read == null) {
                    return;
                }

                take(read);
            } while (System.nanoTime() < until);
        }
    }

    private static void take(MapTileCache.Read read) {
        long key = ChunkPos.asLong(read.x, read.z);
        if (read.visit == visit && regions.get(key) == MapTileCache.Region.READING) {
            regions.put(key, read.image == null ? MapTileCache.Region.MISSING : new MapTileCache.Region(read.x, read.z, read.image));
            LongArrayList chunks = (LongArrayList)waiting.remove(key);
            if (chunks != null) {
                for (int i = 0; i < chunks.size(); i++) {
                    enqueue(chunks.getLong(i));
                }
            }
        } else {
            if (read.image != null) {
                read.image.close();
            }
        }
    }

    public static void onLoggingOut() {
        switchLevel(null);

        try {
            WRITER.submit(() -> {}).get(5L, TimeUnit.SECONDS);
        } catch (InterruptedException var1) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException var2) {
            IronDrone.LOGGER.warn("Map regions still being saved on logging out", var2);
        }
    }

    private static void queueLoaded(ChunkPos c, int radius) {
        for (int r = 0; r <= radius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if ((Math.abs(dx) == r || Math.abs(dz) == r) && level.getChunkSource().getChunk(c.x + dx, c.z + dz, false) != null) {
                        enqueue(ChunkPos.asLong(c.x + dx, c.z + dz));
                    }
                }
            }
        }
    }

    private static void enqueue(long chunk) {
        if (queued.add(chunk)) {
            queue.enqueue(chunk);
        }
    }

    private static void switchLevel(@Nullable ClientLevel next) {
        saveAll();
        regions.values().forEach(MapTileCache.Region::close);
        regions.clear();
        queue.clear();
        queued.clear();
        waiting.clear();
        visit++;
        if (next != null) {
            MapIcons.warm();
        }

        level = next;
        fill = next != null;
        folder = next == null ? null : folderFor(next);
        TabletMapView.forgetView();
    }

    private static Path folderFor(ClientLevel level) {
        Minecraft mc = Minecraft.getInstance();
        String world;
        if (mc.getSingleplayerServer() != null) {
            IntegratedServer server = mc.getSingleplayerServer();
            Path save = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            String name = save.getFileName() == null ? "world" : save.getFileName().toString();
            world = "sp_" + name + "_" + Integer.toHexString(name.hashCode()) + "_" + Long.toHexString(server.getWorldData().worldGenOptions().seed());
        } else if (mc.getCurrentServer() != null) {
            world = "mp_" + mc.getCurrentServer().ip;
        } else {
            world = "unknown";
        }

        String dim = level.dimension().location().toString();
        return mc.gameDirectory
            .toPath()
            .resolve("irondrone")
            .resolve("map_topo")
            .resolve(world.replaceAll("[^A-Za-z0-9._-]", "_"))
            .resolve(dim.replaceAll("[^A-Za-z0-9._-]", "_"));
    }

    private static void scan(LevelChunk chunk, MapTileCache.Region region) {
        ChunkPos cp = chunk.getPos();
        int ox = (cp.x & 31) * 16;
        int oz = (cp.z & 31) * 16;
        int[] heights = new int[324];

        for (int dz = -1; dz <= 16; dz++) {
            for (int dx = -1; dx <= 16; dx++) {
                heights[(dz + 1) * 18 + dx + 1] = surface(chunk, dx, dz);
            }
        }

        MutableBlockPos pos = new MutableBlockPos();
        boolean changed = false;

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int color = columnColor(chunk, pos, x, z, heights);
                if (region.image.getPixelRGBA(ox + x, oz + z) != color) {
                    region.image.setPixelRGBA(ox + x, oz + z, color);
                    changed = true;
                }
            }
        }

        if (changed) {
            region.markDirty(ox, oz, ox + 16, oz + 16);
            region.unsaved = true;
        }
    }

    private static int surface(LevelChunk chunk, int dx, int dz) {
        if (dx >= 0 && dx < 16 && dz >= 0 && dz < 16) {
            return chunk.getHeight(Types.WORLD_SURFACE, dx, dz);
        } else {
            int wx = chunk.getPos().getMinBlockX() + dx;
            int wz = chunk.getPos().getMinBlockZ() + dz;
            return level != null && level.getChunkSource().getChunk(wx >> 4, wz >> 4, false) != null
                ? level.getHeight(Types.WORLD_SURFACE, wx, wz)
                : chunk.getHeight(Types.WORLD_SURFACE, Mth.clamp(dx, 0, 15), Mth.clamp(dz, 0, 15));
        }
    }

    private static int columnColor(LevelChunk chunk, MutableBlockPos pos, int x, int z, int[] heights) {
        int top = heights[(z + 1) * 18 + x + 1];
        int minY = chunk.getMinBuildHeight();
        int y = top;

        BlockState state;
        do {
            pos.set(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z);
            state = chunk.getBlockState(pos);
        } while (--y > minY && state.getMapColor(chunk, pos) == MapColor.NONE);

        MapColor color = state.getMapColor(chunk, pos);
        if (color == MapColor.NONE) {
            return abgr(16, 20, 16);
        } else if (!state.getFluidState().isEmpty()) {
            int depth = 0;

            while (depth < 12 && !chunk.getBlockState(pos.move(0, -1, 0)).getFluidState().isEmpty()) {
                depth++;
            }

            if (color != MapColor.WATER) {
                return shade(color.col, 1.0F);
            } else {
                float k = Math.min(1.0F, depth / 9.0F);
                return abgr((int)Mth.lerp(k, SHALLOW[0], DEEP[0]), (int)Mth.lerp(k, SHALLOW[1], DEEP[1]), (int)Mth.lerp(k, SHALLOW[2], DEEP[2]));
            }
        } else {
            int w = heights[(z + 1) * 18 + x];
            int e = heights[(z + 1) * 18 + x + 2];
            int n = heights[z * 18 + x + 1];
            int s = heights[(z + 2) * 18 + x + 1];
            double gx = (e - w) / 2.0 * 0.9;
            double gz = (s - n) / 2.0 * 0.9;
            double len = Math.sqrt(gx * gx + 1.0 + gz * gz);
            double lit = (-gx * -0.55 + 0.75 - gz * -0.55) / len / 0.75;
            float light = (float)Mth.clamp(0.78 + 0.32 * lit, 0.55, 1.22);
            int band = Math.floorDiv(top, 8);
            boolean contour = band > Math.floorDiv(w, 8) || band > Math.floorDiv(n, 8);
            boolean index = contour && (Math.floorDiv(top, 32) > Math.floorDiv(w, 32) || Math.floorDiv(top, 32) > Math.floorDiv(n, 32));
            if (contour && Math.abs(top - w) < 8 && Math.abs(top - n) < 8) {
                light *= index ? 0.66F : 0.82F;
            }

            return shade(color.col, light);
        }
    }

    private static int shade(int rgb, float light) {
        float r = rgb >> 16 & 0xFF;
        float g = rgb >> 8 & 0xFF;
        float b = rgb & 0xFF;
        float lum = 0.3F * r + 0.59F * g + 0.11F * b;
        r = Mth.lerp(0.25F, r, lum) * 0.96F + 6.0F;
        g = Mth.lerp(0.25F, g, lum) * 0.98F + 6.0F;
        b = Mth.lerp(0.25F, b, lum) * 0.92F + 2.0F;
        return abgr((int)Mth.clamp(r * light, 0.0F, 255.0F), (int)Mth.clamp(g * light, 0.0F, 255.0F), (int)Mth.clamp(b * light, 0.0F, 255.0F));
    }

    private static int abgr(int r, int g, int b) {
        return 0xFF000000 | b << 16 | g << 8 | r;
    }

    @Nullable
    public static ResourceLocation texture(int regionX, int regionZ) {
        MapTileCache.Region r = (MapTileCache.Region)regions.get(ChunkPos.asLong(regionX, regionZ));
        if (r == null) {
            ask(regionX, regionZ);
            return null;
        } else if (r.id == null) {
            return null;
        } else {
            r.used = ticks;
            r.uploadIfDue();
            return r.id;
        }
    }

    @Nullable
    private static MapTileCache.Region writable(int rx, int rz) {
        long key = ChunkPos.asLong(rx, rz);
        MapTileCache.Region r = (MapTileCache.Region)regions.get(key);
        if (r == null) {
            ask(rx, rz);
            return null;
        } else if (r == MapTileCache.Region.READING) {
            return null;
        } else {
            if (r == MapTileCache.Region.MISSING) {
                r = new MapTileCache.Region(rx, rz, null);
                regions.put(key, r);
            }

            r.used = ticks;
            return r;
        }
    }

    private static void ask(int rx, int rz) {
        Path from = folder;
        if (from != null) {
            regions.put(ChunkPos.asLong(rx, rz), MapTileCache.Region.READING);
            int asked = visit;
            READER.execute(() -> {
                if (asked == visit) {
                    NativeImage image = null;

                    try {
                        image = load(from, rx, rz);
                    } catch (RuntimeException var6) {
                        IronDrone.LOGGER.warn("Could not read map region {} {}", new Object[]{rx, rz, var6});
                    }

                    ARRIVED.add(new MapTileCache.Read(asked, rx, rz, image));
                }
            });
        }
    }

    @Nullable
    private static NativeImage load(Path folder, int rx, int rz) {
        Path file = folder.resolve("r." + rx + "." + rz + ".png");
        int[] pending = PENDING.get(file);
        if (pending != null) {
            NativeImage img = new NativeImage(512, 512, false);

            for (int y = 0; y < 512; y++) {
                for (int x = 0; x < 512; x++) {
                    img.setPixelRGBA(x, y, pending[y * 512 + x]);
                }
            }

            return img;
        } else {
            if (!Files.exists(file)) {
                Path world = folder.getParent();
                file = world.getParent()
                    .resolveSibling("map")
                    .resolve(world.getFileName())
                    .resolve(folder.getFileName())
                    .resolve("r." + rx + "." + rz + ".png");
                if (!Files.exists(file)) {
                    return null;
                }
            }

            try {
                NativeImage x;
                try (InputStream in = Files.newInputStream(file)) {
                    NativeImage img = NativeImage.read(in);
                    if (img.getWidth() != 512 || img.getHeight() != 512) {
                        img.close();
                        return null;
                    }

                    x = img;
                }

                return x;
            } catch (IOException var10) {
                IronDrone.LOGGER.warn("Could not read map region {}", file, var10);
                return null;
            }
        }
    }

    private static void saveAll() {
        if (folder != null) {
            ObjectIterator var0 = regions.values().iterator();

            while (var0.hasNext()) {
                MapTileCache.Region r = (MapTileCache.Region)var0.next();
                if (r.unsaved) {
                    r.unsaved = false;
                    Path file = folder.resolve("r." + r.x + "." + r.z + ".png");
                    int[] pixels = r.copyPixels();
                    PENDING.put(file, pixels);
                    WRITER.execute(() -> write(file, pixels));
                }
            }
        }
    }

    private static void write(Path file, int[] pixels) {
        try {
            PngWriter.write(file, pixels, 512, 512);
        } catch (RuntimeException | IOException var6) {
            IronDrone.LOGGER.warn("Could not save map region {}", file, var6);
        } finally {
            PENDING.remove(file, pixels);
        }
    }

    private record Read(int visit, int x, int z, @Nullable NativeImage image) {
    }

    private static final class Region {
        static final MapTileCache.Region MISSING = new MapTileCache.Region();
        static final MapTileCache.Region READING = new MapTileCache.Region();
        final int x;
        final int z;
        final NativeImage image;
        final DynamicTexture texture;
        final ResourceLocation id;
        boolean unsaved;
        int used = MapTileCache.ticks;
        int dirtyX0 = -1;
        int dirtyZ0;
        int dirtyX1;
        int dirtyZ1;
        long lastUpload = Long.MIN_VALUE;

        private Region() {
            this.x = this.z = 0;
            this.image = null;
            this.texture = null;
            this.id = null;
        }

        Region(int x, int z, @Nullable NativeImage loaded) {
            this.x = x;
            this.z = z;
            this.image = loaded != null ? loaded : blank();
            this.texture = new DynamicTexture(this.image);
            this.id = IronDrone.id("map_region/" + (x + "_" + z).replace('-', 'm'));
            Minecraft.getInstance().getTextureManager().register(this.id, this.texture);
        }

        void markDirty(int x0, int z0, int x1, int z1) {
            if (this.dirtyX0 < 0) {
                this.dirtyX0 = x0;
                this.dirtyZ0 = z0;
                this.dirtyX1 = x1;
                this.dirtyZ1 = z1;
            } else {
                this.dirtyX0 = Math.min(this.dirtyX0, x0);
                this.dirtyZ0 = Math.min(this.dirtyZ0, z0);
                this.dirtyX1 = Math.max(this.dirtyX1, x1);
                this.dirtyZ1 = Math.max(this.dirtyZ1, z1);
            }
        }

        void uploadIfDue() {
            if (this.dirtyX0 >= 0 && (MapTileCache.ticks - this.lastUpload >= 4L || this.lastUpload == Long.MIN_VALUE)) {
                this.texture.bind();
                this.image
                    .upload(
                        0,
                        this.dirtyX0,
                        this.dirtyZ0,
                        this.dirtyX0,
                        this.dirtyZ0,
                        this.dirtyX1 - this.dirtyX0,
                        this.dirtyZ1 - this.dirtyZ0,
                        false,
                        false,
                        false,
                        false
                    );
                this.dirtyX0 = -1;
                this.lastUpload = MapTileCache.ticks;
            }
        }

        int[] copyPixels() {
            return this.image.getPixelsRGBA();
        }

        private static NativeImage blank() {
            NativeImage img = new NativeImage(512, 512, true);
            img.fillRect(0, 0, 512, 512, 0);
            return img;
        }

        void close() {
            if (this.texture != null) {
                this.texture.close();
            }
        }
    }
}
