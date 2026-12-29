package com.raiiiden.taczadditions.server;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber
public class ServerMuzzleFlashManager {
    private static final Map<ServerLevel, Map<BlockPos, Long>> activeFlashes = new HashMap<>();
    private static final long FLASH_DURATION_MS = 5L;

    public static void placeFlash(ServerLevel level, BlockPos pos, int lightLevel) {
        BlockPos targetPos = findValidPosition(level, pos);
        if (targetPos != null) {
            try {
                IntegerProperty lightProp = (IntegerProperty)Blocks.LIGHT.getStateDefinition().getProperty("level");
                level.setBlock(targetPos, (BlockState)Blocks.LIGHT.defaultBlockState().setValue(lightProp, lightLevel), 3);
                activeFlashes.computeIfAbsent(level, l -> new HashMap<>()).put(targetPos, System.currentTimeMillis());
            } catch (Exception var5) {
                var5.printStackTrace();
            }
        }
    }

    private static BlockPos findValidPosition(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).isAir()) {
            return pos;
        } else {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos nearby = pos.offset(dx, dy, dz);
                        if (level.getBlockState(nearby).isAir()) {
                            return nearby;
                        }
                    }
                }
            }

            return null;
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent event) {
        if (event.phase == Phase.END) {
            long now = System.currentTimeMillis();
            Iterator<Entry<ServerLevel, Map<BlockPos, Long>>> it = activeFlashes.entrySet().iterator();

            while (it.hasNext()) {
                Entry<ServerLevel, Map<BlockPos, Long>> levelEntry = it.next();
                Map<BlockPos, Long> map = levelEntry.getValue();
                ServerLevel level = levelEntry.getKey();
                map.entrySet().removeIf(entry -> {
                    if (now - entry.getValue() >= 5L) {
                        if (level.getBlockState(entry.getKey()).getBlock() == Blocks.LIGHT) {
                            level.setBlock(entry.getKey(), Blocks.AIR.defaultBlockState(), 3);
                        }

                        return true;
                    } else {
                        return false;
                    }
                });
                if (map.isEmpty()) {
                    it.remove();
                }
            }
        }
    }
}
