package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.entity.Su24mEntity;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.NeoForge;

final class ShellFlight {
    private static final Map<Entity, Integer> FLYING = new WeakHashMap<>();

    private ShellFlight() {
    }

    static void add(Entity round) {
        FLYING.put(round, null);
    }

    static void register() {
        NeoForge.EVENT_BUS
            .addListener(
                (ClientTickEvent.Post event) -> {
                    Minecraft mc = Minecraft.getInstance();
                    ClientLevel level = mc.level;
                    if (level == null) {
                        FLYING.clear();
                    } else {
                        for (Entity e : level.entitiesForRendering()) {
                            if ((e instanceof GuidedMunition || e instanceof StrelaMissileEntity || e instanceof Su24mEntity) && !FLYING.containsKey(e)) {
                                FLYING.put(e, null);
                            }
                        }

                        if (!FLYING.isEmpty()) {
                            if (!mc.isPaused() && level.tickRateManager().runsNormally()) {
                                for (Entity s : List.copyOf(FLYING.keySet())) {
                                    if (!s.isRemoved() && s.level() == level) {
                                        Integer seen = FLYING.get(s);
                                        if (seen != null
                                            && seen == s.tickCount
                                            && !s.isPassenger()
                                            && (!(s instanceof Su24mEntity) || !s.isControlledByLocalInstance())) {
                                            level.tickNonPassenger(s);
                                        }

                                        FLYING.put(s, s.tickCount);
                                    } else {
                                        FLYING.remove(s);
                                    }
                                }
                            }
                        }
                    }
                }
            );
    }
}
