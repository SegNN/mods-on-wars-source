package ru.liko.tacz_mechanics.data.manager;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import ru.liko.tacz_mechanics.data.BulletParticles;

public class BulletParticlesManager extends BaseDataManager<BulletParticles> {
    private static final Comparator<BulletParticles> COMPARATOR = Comparator.comparingInt(BulletParticles::getPriority)
        .thenComparing(p -> !p.getTarget().isEmpty() ? 0 : 1);
    public static final BulletParticlesManager INSTANCE = new BulletParticlesManager();
    private final List<BulletParticlesManager.ParticleEmitter> emitters = new ArrayList<>();

    private BulletParticlesManager() {
        super("bullet_particles", COMPARATOR, BulletParticles.CODEC);
    }

    public void onLevelTick(ServerLevel level) {
        ResourceKey<Level> dimension = level.dimension();
        Iterator<BulletParticlesManager.ParticleEmitter> iterator = this.emitters.iterator();

        while (iterator.hasNext()) {
            BulletParticlesManager.ParticleEmitter emitter = iterator.next();
            if (emitter.dimension.equals(dimension)) {
                emitter.remainingDuration--;

                try {
                    level.sendParticles(
                        emitter.options, emitter.x, emitter.y, emitter.z, emitter.count, emitter.deltaX, emitter.deltaY, emitter.deltaZ, emitter.speed
                    );
                } catch (Exception var6) {
                    this.logger.warn("Failed to send particles", var6);
                }

                if (emitter.remainingDuration <= 0) {
                    iterator.remove();
                }
            }
        }
    }

    public void handleBlockParticle(
        BulletParticlesManager.BlockParticleType type,
        ServerLevel level,
        ResourceLocation weaponId,
        ResourceLocation ammoId,
        float damage,
        BlockHitResult result,
        BlockState state
    ) {
        Map<ResourceLocation, BulletParticles.BlockParticles> particles = this.byType(BulletParticles.BlockParticles.class);
        Iterator var9 = particles.entrySet().iterator();

        ResourceLocation id;
        BulletParticles.BlockParticles blockParticles;
        while (true) {
            if (!var9.hasNext()) {
                return;
            }

            Entry<ResourceLocation, BulletParticles.BlockParticles> entry = (Entry<ResourceLocation, BulletParticles.BlockParticles>)var9.next();
            id = entry.getKey();
            blockParticles = entry.getValue();
            if (matchesTarget(blockParticles.target(), weaponId, ammoId, damage)) {
                if (blockParticles.blocks().isEmpty()) {
                    break;
                }

                boolean matches = blockParticles.blocks().stream().anyMatch(b -> b.test(level, result.getBlockPos(), state));
                if (matches) {
                    break;
                }
            }
        }

        this.logger.debug("Using block bullet particles: {}", id);

        for (BulletParticles.BlockParticleEntry particleEntry : type.getParticles(blockParticles)) {
            if (matchesTarget(particleEntry.target(), weaponId, ammoId, damage)) {
                if (!particleEntry.blocks().isEmpty()) {
                    boolean matches = particleEntry.blocks().stream().anyMatch(b -> b.test(level, result.getBlockPos(), state));
                    if (!matches) {
                        continue;
                    }
                }

                String particleString = particleEntry.particle();
                ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                particleString = particleString.replace("{block}", blockId.toString());
                particleString = particleString.replace("%s", blockId.toString());
                if (particleString.equals("minecraft:block")) {
                    particleString = "minecraft:block " + blockId;
                }

                this.summonParticle(
                    level,
                    result.getLocation(),
                    particleEntry.position(),
                    particleEntry.delta(),
                    particleEntry.speed(),
                    particleEntry.count(),
                    particleEntry.duration(),
                    particleString
                );
            }
        }
    }

    public void handleEntityParticle(
        BulletParticlesManager.EntityParticleType type,
        ServerLevel level,
        ResourceLocation weaponId,
        ResourceLocation ammoId,
        float damage,
        Vec3 location,
        Entity target
    ) {
        Map<ResourceLocation, BulletParticles.EntityParticles> particles = this.byType(BulletParticles.EntityParticles.class);
        Iterator var9 = particles.entrySet().iterator();

        ResourceLocation id;
        BulletParticles.EntityParticles entityParticles;
        while (true) {
            if (!var9.hasNext()) {
                return;
            }

            Entry<ResourceLocation, BulletParticles.EntityParticles> entry = (Entry<ResourceLocation, BulletParticles.EntityParticles>)var9.next();
            id = entry.getKey();
            entityParticles = entry.getValue();
            if (matchesTarget(entityParticles.target(), weaponId, ammoId, damage)) {
                if (entityParticles.entities().isEmpty()) {
                    break;
                }

                boolean matches = entityParticles.entities().stream().anyMatch(e -> e.test(target));
                if (matches) {
                    break;
                }
            }
        }

        this.logger.debug("Using entity bullet particles: {}", id);

        for (BulletParticles.EntityParticleEntry particleEntry : type.getParticles(entityParticles)) {
            if (matchesTarget(particleEntry.target(), weaponId, ammoId, damage)) {
                if (!particleEntry.entities().isEmpty()) {
                    boolean matches = particleEntry.entities().stream().anyMatch(e -> e.test(target));
                    if (!matches) {
                        continue;
                    }
                }

                this.summonParticle(
                    level,
                    location,
                    particleEntry.position(),
                    particleEntry.delta(),
                    particleEntry.speed(),
                    particleEntry.count(),
                    particleEntry.duration(),
                    particleEntry.particle()
                );
            }
        }
    }

    private void summonParticle(
        ServerLevel level,
        Vec3 position,
        BulletParticles.Coordinates posCoords,
        BulletParticles.Coordinates deltaCoords,
        double speed,
        int count,
        int duration,
        String particleString
    ) {
        try {
            ParticleOptions options = this.parseParticle(particleString, level);
            if (options == null) {
                return;
            }

            Vec3 coords = this.calculateCoordinates(position, posCoords);
            Vec3 delta = this.calculateDelta(deltaCoords);
            this.emitters
                .add(
                    new BulletParticlesManager.ParticleEmitter(
                        level.dimension(),
                        options,
                        coords.x,
                        coords.y,
                        coords.z,
                        delta.x,
                        delta.y,
                        delta.z,
                        speed,
                        count,
                        duration
                    )
                );
        } catch (Exception var13) {
            this.logger.warn("Failed to parse particle: {}", particleString, var13);
        }
    }

    private ParticleOptions parseParticle(String particleString, ServerLevel level) {
        String blockPrefix = "minecraft:block ";
        if (particleString.startsWith(blockPrefix)) {
            String blockIdStr = particleString.substring(blockPrefix.length()).trim();
            if (!blockIdStr.isEmpty()) {
                ResourceLocation blockId = ResourceLocation.tryParse(blockIdStr);
                if (blockId != null) {
                    Block block = (Block)BuiltInRegistries.BLOCK.get(blockId);
                    if (block != null && block != Blocks.AIR) {
                        BlockState state = block.defaultBlockState();
                        return new BlockParticleOption(ParticleTypes.BLOCK, state);
                    }
                }
            }
        }

        try {
            return ParticleArgument.readParticle(
                new StringReader(particleString), (HolderLookup)level.registryAccess().lookup(BuiltInRegistries.PARTICLE_TYPE.key()).orElseThrow()
            );
        } catch (CommandSyntaxException var8) {
            this.logger.warn("Failed to parse particle string: {}", particleString, var8);
            return null;
        }
    }

    private Vec3 calculateCoordinates(Vec3 base, BulletParticles.Coordinates coords) {
        return switch (coords.type()) {
            case ABSOLUTE -> new Vec3(coords.x(), coords.y(), coords.z());
            case RELATIVE -> new Vec3(base.x + coords.x(), base.y + coords.y(), base.z + coords.z());
            case LOCAL -> new Vec3(base.x + coords.x(), base.y + coords.y(), base.z + coords.z());
        };
    }

    private Vec3 calculateDelta(BulletParticles.Coordinates coords) {
        return new Vec3(coords.x(), coords.y(), coords.z());
    }

    public static enum BlockParticleType {
        HIT(BulletParticles.BlockParticles::hit),
        PIERCE(BulletParticles.BlockParticles::pierce),
        BREAK(BulletParticles.BlockParticles::breakParticle),
        RICOCHET(BulletParticles.BlockParticles::ricochet);

        private final Function<BulletParticles.BlockParticles, List<BulletParticles.BlockParticleEntry>> getter;

        private BlockParticleType(Function<BulletParticles.BlockParticles, List<BulletParticles.BlockParticleEntry>> getter) {
            this.getter = getter;
        }

        public List<BulletParticles.BlockParticleEntry> getParticles(BulletParticles.BlockParticles particles) {
            return this.getter.apply(particles);
        }
    }

    public static enum EntityParticleType {
        HIT(BulletParticles.EntityParticles::hit),
        PIERCE(BulletParticles.EntityParticles::pierce),
        KILL(BulletParticles.EntityParticles::kill);

        private final Function<BulletParticles.EntityParticles, List<BulletParticles.EntityParticleEntry>> getter;

        private EntityParticleType(Function<BulletParticles.EntityParticles, List<BulletParticles.EntityParticleEntry>> getter) {
            this.getter = getter;
        }

        public List<BulletParticles.EntityParticleEntry> getParticles(BulletParticles.EntityParticles particles) {
            return this.getter.apply(particles);
        }
    }

    private static class ParticleEmitter {
        final ResourceKey<Level> dimension;
        final ParticleOptions options;
        final double x;
        final double y;
        final double z;
        final double deltaX;
        final double deltaY;
        final double deltaZ;
        final double speed;
        final int count;
        int remainingDuration;

        ParticleEmitter(
            ResourceKey<Level> dimension,
            ParticleOptions options,
            double x,
            double y,
            double z,
            double deltaX,
            double deltaY,
            double deltaZ,
            double speed,
            int count,
            int duration
        ) {
            this.dimension = dimension;
            this.options = options;
            this.x = x;
            this.y = y;
            this.z = z;
            this.deltaX = deltaX;
            this.deltaY = deltaY;
            this.deltaZ = deltaZ;
            this.speed = speed;
            this.count = count;
            this.remainingDuration = duration;
        }
    }
}
