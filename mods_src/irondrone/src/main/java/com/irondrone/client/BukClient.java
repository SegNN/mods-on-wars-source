package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import com.irondrone.entity.SamVehicle;
import com.irondrone.network.SamContactsPayload;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

public final class BukClient {
    private static int operating = -1;
    private static final long STALE_MILLIS = 2500L;
    private static final float CARRIED = 8.0F;
    private static SamContactsPayload last;
    private static long lastAt;

    public static void told(SamContactsPayload payload) {
        last = payload;
        lastAt = System.currentTimeMillis();
    }

    @Nullable
    static List<BukClient.Contact> contacts(int sam) {
        long since = System.currentTimeMillis() - lastAt;
        if (last != null && last.sam() == sam && since <= 2500L) {
            float t = Math.min(8.0F, (float)since / 50.0F);
            return last.contacts()
                .stream()
                .map(
                    c -> new BukClient.Contact(
                        c.id(),
                        (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.byId(c.entity()),
                        c.type(),
                        c.x() + c.vx() * t,
                        c.y() + c.vy() * t,
                        c.z() + c.vz() * t,
                        new Vec3(c.vx(), c.vy(), c.vz()),
                        c.yaw()
                    )
                )
                .toList();
        } else {
            return null;
        }
    }

    private BukClient() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.getVehicle() instanceof SamVehicle buk && buk.hasConsole() && !buk.isWreck() && buk.atConsole(mc.player)) {
                boolean boarded = operating != buk.getId() && buk.operator() == mc.player;
                operating = buk.operator() == mc.player ? buk.getId() : -1;
                if (mc.screen == null) {
                    if (boarded) {
                        mc.setScreen(new BukConsoleScreen(buk));
                    }
                }
            } else {
                operating = -1;
            }
        });
    }

    record Contact(int id, EntityType<?> entity, String type, double x, double y, double z, Vec3 motion, float yaw) {
    }
}
